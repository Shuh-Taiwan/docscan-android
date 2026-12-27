# DocScan — 文件掃描

DocScan 是一款免費、開源的 Android 離線文件掃描 app（Android 8.0 以上）。相機即時綠框抓文件邊緣，拖動角點修正（附放大鏡），透視拉正並估算真實長寬比，彩色增強／灰階／黑白、銳化，多頁掃描存成 JPG 或 PDF。掃描完全離線：不上傳文件、無帳號、無廣告、無追蹤；網路只用於檢查更新與 Ko-fi 連結。支援八種語言，整體以 AGPL-3.0 授權。純 Java、零第三方依賴、無 Gradle 手工建置。

DocScan is a free, open-source offline document scanner for Android (8.0+). A live green frame detects document edges in the camera preview; drag the corners to correct them (with a magnifier), then perspective-straighten with true aspect-ratio estimation, apply color / grayscale / black-and-white effects and sharpening, and save multi-page scans as JPG or PDF. Scanning is fully offline: documents are never uploaded, and there is no account, no ads, and no tracking; the network is used only for update checks and the Ko-fi link. Eight languages are supported, and the project is licensed under AGPL-3.0. Pure Java, zero third-party dependencies, built by hand without Gradle.

DocScan は、無料・オープンソースの Android 向けオフライン文書スキャナーです（Android 8.0 以上）。カメラプレビューで緑の枠が文書の縁をリアルタイムに検出し、角をドラッグして修正（拡大鏡付き）、真の縦横比を推定して透視補正し、カラー／グレースケール／白黒やシャープネスを適用して、複数ページを JPG または PDF に保存できます。スキャンは完全オフラインで、文書がアップロードされることはなく、アカウントも広告もトラッキングもありません。ネットワークは更新確認と Ko-fi リンクにのみ使います。8 言語に対応し、ライセンスは AGPL-3.0 です。純 Java、サードパーティ依存なし、Gradle を使わない手作業ビルドです。

---

**下載 / Download / ダウンロード:** [GitHub Releases](https://github.com/Shuh-Taiwan/docscan-android/releases/latest)

Support / 支持 / サポート: [Ko-fi](https://ko-fi.com/shuhtaiwan)

<img src="docs/IMG_3184.jpeg" width="320" alt="DocScan 即時邊緣預覽">

---

## 功能 / Features

- **即時邊緣預覽**：拍照前綠框即時顯示文件四邊，拍照後自動抓邊；四角可拖動修正，拖角時有放大鏡。
- **透視拉正**：拉正並估算文件真實長寬比，效果頁可切換「透視／邊長」比例並顯示輸出尺寸。
- **效果**：彩色增強／灰階／黑白、銳化（關／弱／中／強）、旋轉 90°。
- **連拍模式**：加入頁面後直接回相機繼續拍下一頁，適合多頁文件。
- **從相簿選圖**：也可掃描既有圖片，含 EXIF 方向修正。
- **多頁與存檔**：多頁清單、刪單頁、清空；存 JPG 或合成一份 A4 多頁 PDF，存檔位置可自訂並記住。
- **語言**：繁體中文、英文、日文、巴西葡文、韓文、西文、法文、德文，自動跟隨手機或手動選擇；不在清單內的系統語言顯示英文。
- **設定**：語言、使用說明、線上更新（預設手動檢查，只提示、不自行下載安裝）、打賞連結。

- **Live edge preview**: a green frame shows the document edges before you shoot, with automatic detection after; drag the corners to adjust, with a magnifier while dragging.
- **Perspective correction**: straightens the page and estimates its true aspect ratio; switch between perspective and edge-length ratio on the effects page.
- **Effects**: color enhancement / grayscale / black-and-white, sharpening (off / low / medium / high), and 90° rotation.
- **Burst mode**: returns to the camera after adding a page, for multi-page documents.
- **Import from gallery**: scan existing images too, with EXIF orientation correction.
- **Pages & saving**: page list with delete and clear; save as JPG or one A4 multi-page PDF, to a location you choose and the app remembers.
- **Languages**: Traditional Chinese, English, Japanese, Brazilian Portuguese, Korean, Spanish, French, and German, following the system or chosen manually; other system languages fall back to English.
- **Settings**: language, user guide, online updates (manual check by default, prompt-only), and a support link.

## 使用 / Usage

1. 開 app，允許相機權限，看綠框即時抓邊、對準文件後按拍照鈕（或「從相簿選」）。
2. 檢查自動抓的四邊，拖動角點修正（拖時有放大鏡預覽該角），按「下一步：拉正」。
3. 選效果／銳化／比例／旋轉（看輸出尺寸確認），按「加入頁面」。
4. 在頁面清單按「存圖檔 JPG」或「存 PDF」，或「繼續掃描」加頁。

1. Open the app, allow camera permission, frame the document with the live green outline, and tap the shutter (or pick from the gallery).
2. Check the detected corners, drag to adjust (magnifier preview while dragging), then tap Next to straighten.
3. Pick effects, sharpening, ratio, and rotation, then add the page.
4. Save as JPG or PDF from the page list, or keep scanning to add pages.

## 權限 / Permissions

`CAMERA`（掃描拍照）、`INTERNET` 與 `REQUEST_INSTALL_PACKAGES`（線上更新：預設手動檢查，不按檢查不連網）。存檔走 MediaStore（API 29+ 不需儲存權限）。

`CAMERA` for scanning, plus `INTERNET` and `REQUEST_INSTALL_PACKAGES` for online updates (manual check by default; no network until you check). Saving goes through MediaStore (no storage permission needed on API 29+).

## 建置 / Building

需要 JDK 17 與 Android SDK（platform 33、build-tools 34），工具鏈預設放在專案上一層的 `.android-toolchain`。

```sh
./build.sh   # javac -> d8 -> aapt2 -> zipalign -> apksigner，產出 DocScan.apk
```

Host 測試（合成傾斜文件圖，驗邊緣偵測與透視拉正）：

```sh
TC=../.android-toolchain
$TC/jdk/bin/javac -encoding UTF-8 -d host_test/classes src/com/js/docscan/Core.java src/com/js/docscan/Str.java host_test/TestMain.java
$TC/jdk/bin/java -cp host_test/classes TestMain
```

Requires JDK 17 and the Android SDK (platform 33, build-tools 34), with the toolchain in `../.android-toolchain` by default. The commands above build `DocScan.apk` and run the host-side tests.

## 已知限制 / Known Limitations

- 主要在 Android 13 上實測，其他裝置與 Android 版本未廣泛驗證。
- 自動邊緣偵測在背景雜亂、文件與背景對比低時可能抓不準，需手動拖角修正。
- 頁面只存在記憶體，app 被系統回收或關閉後未存的頁面會消失；掃完請儘快存檔。
- Release APK 以 debug keystore 簽名；覆蓋更新需同一簽名，自行建置的 APK 簽名不同，無法直接覆蓋安裝（需先解除安裝）。

- Tested mainly on Android 13; other devices and Android versions are not broadly verified.
- Automatic edge detection can miss on cluttered backgrounds or low contrast; adjust the corners by hand.
- Pages live in memory only; unsaved pages are lost if the app is closed or reclaimed, so save promptly.
- Release APKs are signed with a debug keystore; a self-built APK has a different signature and cannot install over them (uninstall first).

## 授權 / License

本專案以 GNU AGPL-3.0 授權，完整條文見 [LICENSE](LICENSE)。

Licensed under the GNU AGPL-3.0. See [LICENSE](LICENSE) for the full text.

ライセンスは GNU AGPL-3.0 です。全文は [LICENSE](LICENSE) を参照してください。

## 支持 / Support

如果這個 app 幫你省了時間，歡迎請我喝杯咖啡：[Ko-fi](https://ko-fi.com/shuhtaiwan)

If this app saves you time, a coffee is appreciated: [Ko-fi](https://ko-fi.com/shuhtaiwan)
