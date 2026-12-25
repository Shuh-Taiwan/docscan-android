# DocScan — 文件掃描

**繁體中文**

DocScan 是一款免費、開源的 Android 離線文件掃描 app（Android 8.0 以上）。相機即時綠框抓文件邊緣，拖動角點修正（附放大鏡），透視拉正並估算真實長寬比，彩色增強／灰階／黑白、銳化，多頁掃描存成 JPG 或 PDF。掃描完全離線：不上傳文件、無帳號、無廣告、無追蹤；網路只用於手動檢查更新與 Ko-fi 連結。支援八種語言，整體以 AGPL-3.0 授權。純 Java、零第三方依賴、無 Gradle 手工建置。

**English**

DocScan is a free, open-source offline document scanner for Android (8.0+). A live green frame detects document edges in the camera preview; drag the corners to correct them (with a magnifier), then perspective-straighten with true aspect-ratio estimation, apply color / grayscale / black-and-white effects and sharpening, and save multi-page scans as JPG or PDF. Scanning is fully offline: documents are never uploaded, and there is no account, no ads, and no tracking; the network is used only for manual update checks and the Ko-fi link. Eight languages are supported, and the project is licensed under AGPL-3.0. Pure Java, zero third-party dependencies, built by hand without Gradle.

**日本語**

DocScan は、無料・オープンソースの Android 向けオフライン文書スキャナーです（Android 8.0 以上）。カメラプレビューで緑の枠が文書の縁をリアルタイムに検出し、角をドラッグして修正（拡大鏡付き）、真の縦横比を推定して透視補正し、カラー／グレースケール／白黒やシャープネスを適用して、複数ページを JPG または PDF に保存できます。スキャンは完全オフラインで、文書がアップロードされることはなく、アカウントも広告もトラッキングもありません。ネットワークは手動の更新確認と Ko-fi リンクにのみ使います。8 言語に対応し、ライセンスは AGPL-3.0 です。純 Java、サードパーティ依存なし、Gradle を使わない手作業ビルドです。

**下載 / Download / ダウンロード:** [GitHub Releases](https://github.com/Shuh-Taiwan/docscan-android/releases/latest)

Support / 支持 / サポート: [Ko-fi](https://ko-fi.com/shuhtaiwan)

<img src="docs/IMG_3184.jpeg" width="320" alt="DocScan 即時邊緣預覽">

## 功能
- 相機即時預覽（Camera2）、拍照、閃光燈（手電筒）開關；相機權限被拒時可改從相簿選圖
- 即時邊緣預覽（v1.1）：按下拍照前，綠框即時顯示抓到的文件四邊（YUV 分析串流節流約每秒 5 次、背景執行緒、EMA 平滑；抓不到時綠框隱藏不亂框）。預覽以等比例完整顯示（letterbox），綠框與畫面 1:1 對齊。拍照時以最後即時框為種子，吸附到拍攝圖邊緣後與全圖偵測比分數取較好者
- 邊緣偵測改進（v1.4）：深色/飽和色文件（非白紙）、窄長比例（短/長邊低至約 0.22，如長摺頁/收據）、木條桌面長平行縫線干擾下也能抓邊——評分改看內外顏色差與對比極性一致性（深色文件不扣分）、邊線延伸出角點外要扣分（桌面縫線貫穿全畫面）、Hough 選線加方向多樣性避免背景線佔滿候選、顏色對手通道元件候選；即時預覽與拍後共用同一核心，顏色由 YUV 色度平面/拍攝圖 ARGB 傳入
- 連拍模式（v1.4）：相機畫面有「一般模式／連拍模式」切換（選中綠底粗體，記住上次模式）；與一般模式只差在按下「加入頁面」後回相機預覽繼續拍下一頁（提示已加入第 N 頁），不進已掃頁面清單；一般模式維持加入後進清單。邊緣修正/效果流程不變、無自動拍照
- 從相簿選既有圖片掃描（系統檔案選擇器，含 EXIF 方向修正）
- 邊緣修正（v1.1 收緊）：Hough 直線候選＋中心加權評分（邊緣梯度支撐、內外對比、中心偏好、貼邊扣分）＋門檻元件候選（強梯度像素作屏障切開相鄰頁面）＋邊緣吸附精修並微向內偏，避免把旁邊半頁／上方亮區併入；失敗時退回內縮矩形。四個角可拖動手動修正、重設邊框；拖角時顯示放大鏡（v1.2）：手指上方圓形放大區約 2.8 倍、十字準星標角點位置，靠近畫面邊緣自動翻到手指下方並夾在畫面內，放開手指即消失
- 透視拉正：homography + 雙線性取樣，長邊上限 2480px。比例（v1.5）：效果頁有「比例：透視／邊長」切換（記住選擇，預設透視）並顯示輸出尺寸。透視模式用四角點＋相機焦距反推文件真實長寬比（homography 兩欄經 K^-1 校正後取長度比），斜拍時不被透視壓縮騙短；焦距來源：app 內拍照用 CameraCharacteristics 焦距＋感測器實體尺寸換算，相簿圖用 EXIF（35mm 等效焦距優先，否則焦距＋焦平面解析度）。無焦距、焦距不合理、估算比例超出 0.15–6、四邊在相機空間不正交、或與邊長比例差超過 2.5 倍時，自動退回邊長比例並提示。注意：只能估長寬比、不能得知實際公分數；準確度受角點準確度、焦距準確度、鏡頭變形、照片裁切影響
- 效果：彩色增強／灰階／黑白（自適應門檻），可旋轉 90°。銳化（v1.5）：效果頁「銳化：關／弱／中／強」點按循環（預設關，記住上次等級），unsharp mask（半徑 2、量 0.6/1.2/2.0），在效果處理前套用於拉正後的彩色像素（黑白模式先銳化再二值化，避免二值邊緣出現灰暈），預覽即時更新、存入頁面含銳化
- 多頁：加入頁面、繼續掃下一頁、縮圖清單、刪單頁（確認）、清空全部（確認）
- 存圖檔：每頁一張 JPG 到 `Pictures/DocScan/DocScan_時間_pN.jpg`（MediaStore）
- 存 PDF：全部頁面合成一份 A4 多頁 PDF 到 `Documents/DocScan/DocScan_時間.pdf`
- 介面按鈕（v1.2）：全部膠囊圓角（半徑 28dp，含對話框按鈕），按下有變色＋漣漪回饋，觸控範圍至少 48dp 高
- 語系（v1.2）：自動跟隨手機（預設），支援繁體中文／英文／日文／巴西葡文／韓文／西文／法文／德文；不支援的語言 fallback 英文；無簡體中文，自動模式下簡中手機顯示英文，繁中地區（台／港／澳）才顯示繁中。設定內的「語言」可自訂選擇（第一項自動跟隨手機，其下八種帶國旗、選中打勾），手動選擇記在 SharedPreferences、重開保持、立即切換全部 UI
- 拍照按鈕（v1.6）：正圓大按鈕（一般 88dp、短螢幕自動縮至 80/72dp），白底＋綠色粗外圈、中央只有相機圖示、無文字；左右為閃光燈與從相簿選的膠囊按鈕。按下有變色＋縮小回饋；無障礙標籤為各語系「拍照」
- 設定（v1.6）：相機畫面左下改為「⚙ 設定」。設定內含：語言（顯示目前選擇，點開原語言選擇器，換語言後回到設定頁）、使用說明（掃描流程／即時綠框／邊緣修正與放大鏡／一般與連拍／效果銳化比例／存檔位置／離線權限，八種語言全文）、更新（見 v1.8）
- 存檔路徑（v1.3）：圖檔與 PDF 分開記住最後存檔位置（SharedPreferences，重開記得）；頁面畫面顯示目前位置，按「更改」開選擇器，內建預設位置不經系統選擇器（MediaStore RELATIVE_PATH）：預設（圖檔 Pictures/DocScan、PDF Documents/DocScan）、Download（根目錄）、Download/DocScan、Pictures/DocScan、Documents/DocScan，另有「自訂資料夾…」走系統資料夾選擇器（SAF，persistable 權限）。Android 11+ 系統選擇器不允許選 Download 根目錄／儲存空間根目錄／Android/data／Android/obb，所以 Download 根目錄要用內建預設「Download」（走 MediaStore Downloads collection）；選自訂資料夾前會先跳提示說明。記住的自訂資料夾失效、或某預設被 MediaStore 拒絕時，提示並退回預設位置、成功訊息顯示實際存到的位置。API 26–28 無 RELATIVE_PATH 公共資料夾寫入（app 不要求儲存權限），預設位置在舊版退回 app 專屬外部資料夾的 DocScan 子資料夾；目標裝置 API 33 不受影響
- 系統返回鍵（v1.3）：已掃頁面清單頁按返回回到掃描模式（相機預覽），已掃頁面保留、不清空、不退出 app；邊緣修正頁返回回相機、效果頁返回回邊緣修正、設定頁返回回相機、使用說明／更新頁返回回設定、相機畫面返回才退出
- 掃描離線：不上傳文件、無分析追蹤；網路只用於手動檢查更新（或開啟自動檢查）與 Ko-fi 連結

## 權限
- `CAMERA`（掃描拍照）、`INTERNET` 與 `REQUEST_INSTALL_PACKAGES`（線上更新：預設手動檢查，不按檢查不連網）。存檔走 MediaStore（API 29+ 不需儲存權限）。

## 使用
1. 開 app，允許相機權限，看綠框即時抓邊、對準文件後按正圓拍照鈕（或「從相簿選」）
2. 檢查自動抓的四邊，拖動角點修正（拖時有放大鏡預覽該角），按「下一步：拉正」
3. 選效果／銳化／比例／旋轉（看輸出尺寸確認），按「加入頁面」
4. 在頁面清單按「存圖檔 JPG」或「存 PDF」，或「繼續掃描」加頁

- 線上更新與打賞（v1.8）：設定頁「更新」接上 GitHub Shuh-Taiwan/docscan-android，預設手動（不按檢查不連網）、可切開啟時自動檢查（只提示不自動下載）；有新版可下載 Release APK 並跳系統安裝確認。設定頁新增 Ko-fi 打賞連結。掃描本身維持離線

## 建置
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

## 已知限制
- 主要在 Android 13 上實測，其他裝置與 Android 版本未廣泛驗證；透視比例準確度、銳化觀感、SAF 自訂資料夾等細節仍在實機驗證中
- 自動邊緣偵測是古典影像處理（非 ML）：文件與背景對比低、陰影強、背景雜亂時可能抓不準，需手動拖角修正
- 頁面只存在記憶體，app 被系統回收或關閉後未存的頁面會消失；掃完請儘快存檔
- 無 OCR、無自動連拍、無頁面排序拖放
- 目前 Release APK 以 debug keystore 簽名；覆蓋更新需同一簽名，自行建置的 APK 簽名不同，無法直接覆蓋官方版（需先解除安裝）

## 授權 License
本專案以 GNU AGPL-3.0 授權，完整條文見 [LICENSE](LICENSE)。
Licensed under the GNU AGPL-3.0. See [LICENSE](LICENSE) for the full text.
ライセンスは GNU AGPL-3.0 です。全文は [LICENSE](LICENSE) を参照してください。

## 支持 Support
如果這個 app 幫你省了時間，歡迎請我喝杯咖啡：[Ko-fi](https://ko-fi.com/shuhtaiwan)
If this app saves you time, a coffee is appreciated: [Ko-fi](https://ko-fi.com/shuhtaiwan)
