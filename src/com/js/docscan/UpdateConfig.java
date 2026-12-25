package com.js.docscan;

/** GitHub update route (v1.8, connected).
 *  Online update is manual by default: no network use until the user
 *  taps Check for updates in Settings (or enables auto-check on
 *  launch). The check reads the latest GitHub Release of
 *  Shuh-Taiwan/docscan-android, compares its tag with the installed
 *  versionName, and offers the release APK download. While the repo
 *  is private the API answers 404, reported as "no public release
 *  yet", not a crash. Scanning itself stays fully offline. */
public final class UpdateConfig {
    private UpdateConfig() {}

    public static final String GITHUB_OWNER = "Shuh-Taiwan";
    public static final String GITHUB_REPO = "docscan-android";
    public static final String KOFI_URL = "https://ko-fi.com/shuhtaiwan";

    public static String latestReleaseApiUrl() {
        return "https://api.github.com/repos/" + GITHUB_OWNER + "/"
                + GITHUB_REPO + "/releases/latest";
    }
}
