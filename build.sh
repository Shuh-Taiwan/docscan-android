#!/bin/bash
# Manual build without Gradle: javac -> d8 -> aapt2 -> zipalign -> apksigner.
# Expects the toolchain at ../.android-toolchain (JDK 17 + SDK platform 33 + build-tools 34).
set -euo pipefail
# Project folder name starts with a CJK character; the JVM needs a UTF-8
# locale or javac mangles the path (POSIX locale -> "???-docscan-android").
export LANG=C.UTF-8 LC_ALL=C.UTF-8
cd "$(dirname "$0")"

TC="$(cd ../.android-toolchain && pwd)"
export JAVA_HOME="$TC/jdk"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$TC/sdk/build-tools/34.0.0"
ANDROID_JAR="$TC/sdk/platforms/android-33/android.jar"
OUT=build
rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex"

"$JAVA_HOME/bin/javac" -source 8 -target 8 -encoding UTF-8 \
    -bootclasspath "$ANDROID_JAR" \
    -d "$OUT/classes" \
    src/com/js/docscan/*.java

"$BT/d8" --min-api 26 --lib "$ANDROID_JAR" \
    --output "$OUT/dex" \
    $(find "$OUT/classes" -name '*.class')

"$BT/aapt2" link -I "$ANDROID_JAR" \
    --manifest AndroidManifest.xml \
    -o "$OUT/unsigned.apk"

(cd "$OUT/dex" && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

if [ ! -f debug.keystore ]; then
    "$JAVA_HOME/bin/keytool" -genkeypair -keystore debug.keystore \
        -storepass android -keypass android -alias debug \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=DocScan Debug" >/dev/null 2>&1
fi

"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android \
    --key-pass pass:android --out DocScan.apk "$OUT/aligned.apk"
"$BT/apksigner" verify DocScan.apk
"$BT/aapt2" dump badging DocScan.apk | sed -n "1,5p"
"$BT/aapt2" dump permissions DocScan.apk
ls -lh DocScan.apk
sha256sum DocScan.apk
