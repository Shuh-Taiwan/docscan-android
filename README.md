# DfxWheel

**繁體中文**

DfxWheel 是一款免費、開源的 Android 音檔播放 app，DSP 音效引擎直接移植自 FxSound 的 DfxDsp。10 段等化器，加上 Fidelity、Ambience、Surround、Dynamic Boost、Bass 五個效果與預設，還有 Bypass A/B，讓你隨時切回原聲比較。資料夾可巢狀匯入管理，手動切歌有 1 秒交叉淡化；直版用圓盤旋轉調音量，橫版是動態卡帶展示頁，面板與卡帶殼的顏色都能自己選。

沒有廣告、沒有追蹤，播放完全離線。線上更新預設為手動，不按檢查就不連網。支援八種語言，整體以 AGPL-3.0 授權。本專案與 FxSound 官方無隸屬關係，名稱僅註明引擎來源。

**English**

DfxWheel is a free, open-source Android audio player whose DSP engine is a direct port of FxSound's DfxDsp. It offers a 10-band equalizer, five effects — Fidelity, Ambience, Surround, Dynamic Boost, and Bass — plus presets and a Bypass A/B switch for instant comparison with the original sound. Folders import as a nested playlist, manual track switches crossfade over one second, portrait mode adjusts volume by circling a rotary wheel, and landscape mode becomes an animated cassette display. Panel and cassette-shell colours are yours to pick.

No ads, no tracking, and playback is fully offline. Online updates default to manual: nothing connects until you check. Eight languages are supported, and the project is licensed under AGPL-3.0. DfxWheel is not affiliated with FxSound; the name is mentioned only to credit the engine's origin.

**日本語**

DfxWheel は、DSP 音響エンジンに FxSound の DfxDsp を直接移植した、無料・オープンソースの Android 音声プレーヤーです。10 バンドイコライザーに、Fidelity、Ambience、Surround、Dynamic Boost、Bass の 5 つのエフェクトとプリセットを搭載し、Bypass A/B で原音とすぐに聴き比べられます。フォルダは階層のまま取り込め、手動で曲を切り替えると 1 秒のクロスフェードがかかります。縦画面では回転ホイールを回して音量を調整し、横画面ではアニメーションするカセット表示になります。パネルとカセットシェルの色も自由に選べます。

広告なし、トラッキングなし、再生は完全オフライン。オンライン更新は手動が初期設定で、確認ボタンを押すまで接続しません。8 言語に対応し、ライセンスは AGPL-3.0 です。本プロジェクトは FxSound 公式とは関係がなく、名称はエンジンの出典を示すためだけに記載しています。

---

**下載 / Download / ダウンロード:** [GitHub Releases](https://github.com/Shuh-Taiwan/DfxWheel/releases/latest)

Support / 支持 / サポート: [Ko-fi](https://ko-fi.com/shuhtaiwan)

> 原暫定名稱 DfxPlay，1.1.1 改名為 DfxWheel（套件名稱維持 `com.js.dfxplay`，可覆蓋安裝）。
> Renamed from the provisional name DfxPlay to DfxWheel in 1.1.1 (package name stays `com.js.dfxplay`, so it installs over the old version).

**宣傳片 / Promo video**

[![DfxWheel 宣傳片](https://img.youtube.com/vi/fY5EvH6OlHo/hqdefault.jpg)](https://www.youtube.com/watch?v=fY5EvH6OlHo)

**截圖 / Screenshots**

<img src="docs/screenshots/IMG_3183.jpeg" width="220" alt="DfxWheel screenshot">
<img src="docs/screenshots/IMG_3178.jpeg" width="220" alt="DfxWheel screenshot">
<img src="docs/screenshots/IMG_3175.jpeg" width="220" alt="DfxWheel screenshot">
<img src="docs/screenshots/IMG_3177.jpeg" width="220" alt="DfxWheel screenshot">
<img src="docs/screenshots/effects.svg" width="220" alt="DfxWheel effects">
<img src="docs/screenshots/IMG_3174.jpeg" width="220" alt="DfxWheel screenshot">
<img src="docs/screenshots/IMG_3172.jpeg" width="220" alt="DfxWheel screenshot">

---

## 目錄 / Contents

- [簡介 / About](#簡介--about)
- [功能 / Features](#功能--features)
- [介面 / Interface](#介面--interface)
- [支援格式 / Supported Formats](#支援格式--supported-formats)
- [支援語言 / Supported Languages](#支援語言--supported-languages)
- [用法 / Usage](#用法--usage)
- [建置 / Building](#建置--building)
- [授權與上游致謝 / License & Upstream Credits](#授權與上游致謝--license--upstream-credits)
- [已知限制 / Known Limitations](#已知限制--known-limitations)
- [不做的功能 / Non-goals](#不做的功能--non-goals)
- [支持 / Support](#支持--support)

---

## 簡介 / About

**繁體中文**

DfxWheel 是一款極簡的 Android 音檔播放 app，專注於播放與音效調整：10 段等化器加上 Fidelity、Ambience、Surround、Dynamic Boost、Bass 五個效果，引擎直接移植 FxSound（fxsound2/fxsound-app）的 `dsp/` 模組（DfxDsp），只搬 DSP 核心，不搬 Windows GUI、JUCE 或虛擬驅動。播放本身完全離線；線上更新預設手動，不按「檢查更新」就不連網（也可改成開啟時自動檢查、只提示不自動下載安裝），為此有 INTERNET 與安裝更新權限。音樂媒體權限只有一個，第一次匯入資料夾時問一次，之後用 app 內資料夾瀏覽器（MediaStore）直接匯入、不再跳系統授權框（拒絕則退回 SAF 選資料夾）；加入單檔走系統檔案選擇器（SAF）。

目標為 Android 13 / arm64-v8a；minSdk 26、targetSdk 33。方向自動旋轉（直/橫都支援，旋轉不中斷播放）。套件名稱（package）：`com.js.dfxplay`。

**English**

DfxWheel is a minimal Android audio player focused on playback and sound adjustment: a 10-band equalizer plus five effects — Fidelity, Ambience, Surround, Dynamic Boost, and Bass. The DSP engine is a direct port of the `dsp/` module (DfxDsp) from FxSound (fxsound2/fxsound-app); only the DSP core was ported, not the Windows GUI, JUCE, or the virtual driver. Playback itself is fully offline; online update defaults to manual, so there is no network use until you tap Check for updates (auto-check on launch, prompt-only, is opt-in), which is why the app holds INTERNET and install-update permissions. Its single music-media permission is asked only on the first folder import, after which the in-app MediaStore folder browser imports directly with no system dialog (denying it falls back to the SAF tree picker); single files are picked through the system file picker (SAF).

Targets Android 13 on arm64-v8a; minSdk 26, targetSdk 33. Orientation auto-rotates (portrait and landscape; rotation does not interrupt playback). Package name: `com.js.dfxplay`.

---

## 功能 / Features

**繁體中文**

- **播放清單**：透過 SAF 多選音檔、或整個資料夾一次匯入（含子資料夾，依路徑排序）；匯入的資料夾以資料夾形式呈現（可收合/展開、子資料夾巢狀、長按標題確認後移除整夾），散檔直接列；單擊只選取、快點兩下才播放（捲動不誤觸），長按單曲上下拖曳換順序（限同一資料夾內、散檔在散檔區內，順序會記住），長按不動放開確認後移除，清空清單，並記住上次清單。匯入落點看選取狀態：選取資料夾時新項目匯入進它裡面成為子資料夾，選取檔案時落在跟檔案同層（散檔為最外層），無選取落在最外層；再點一次已選取項目或點清單空白處取消選取（回到最外層同級匯入），匯入按鈕上方有落點提示行（「匯入到：X 裡面」／「匯入到：與檔案同層」／「匯入到：最外層」）隨選取即時更新；匯入瀏覽器記住位置的上一層，下次打開停在那裡（同級資料夾直接可見，單檔與資料夾同一套判定，不跳框猜測）；同落點相同檔案不重複加。
- **播放控制**：上一首 / 下一首 / 播放 / 暫停；手動切歌（上下首、清單雙擊、橫版雙擊）有 1 秒交叉淡化（舊歌漸弱、新歌同時漸入重疊混音後進 DSP，取樣率不同自動重採樣對齊；自動接歌、單曲重複、seek、暫停恢復不淡化）；播完自動下一首；隨機播放（鈕以圖形分辨開關：直雙箭頭＝關、交叉箭頭＝開，不變色）；重複模式四段循環（關 / 資料夾 / 全部 / 單曲），資料夾重複只在目前歌所屬的整棵匯入資料夾樹內循環（散檔自成一組），全部重複含資料夾內的歌。
- **進度與時間**：直版 seek 進度條與播放時間顯示；橫版展示頁橫向拖動 seek（顯示目標時間）。
- **音量與平衡**：app 內增益（不動系統音量）與左右平衡，滑桿在音效頁下方；直版圓盤手指畫圓旋轉調音量，與滑桿同步（右側上下滑調音量已移除，右邊緣只切頁）。
- **曲目資訊**：檔名、取樣率、聲道數；位元率拿得到才顯示。
- **10 段等化器**：每段 ±12 dB。
- **五個效果**：Fidelity、Ambience、Surround、Dynamic Boost、Bass，各 0–10。
- **預設**：Flat、Music、Movies、人聲、Bass，另加一組自訂預設。
- **Bypass A/B**：一鍵切換原聲與處理後聲音，直接對比；直版播放頁右下有圓形 Bypass 鈕（面板色＝效果開、轉盤灰＝原聲直通），音效頁也有，兩邊狀態同步。
- **設定**：清單頁右下（橫版長按選單亦同）進入設定，內含語言（自動＋8 種，換完回設定頁）、線上更新、使用說明（8 種語言全文，一項一行）；頁面上方有返回鍵回進入前的播放／清單頁。線上更新預設手動：不按檢查更新就不連網；可改開啟時自動檢查，只提示、絕不自行下載或安裝。有新版時下載 GitHub Release 的 APK 並跳系統安裝確認。

**English**

- **Playlist**: multi-select audio files via SAF, or import a whole folder at once (subfolders included, sorted by path); imported folders are shown as folders (collapsible, nested subfolders, long-press a header to remove the whole folder after confirmation), loose tracks listed directly; single tap only selects, double-tap plays (scrolling never misfires), long-press a track and drag to reorder it within its folder (loose tracks among loose tracks; the order is remembered), long-press and release without moving to remove it after confirmation, clear the list; the last playlist is remembered. Import landing follows the selection: with a folder selected the new item goes inside it as a subfolder, with a track selected it lands at the track's own level (outermost for a loose track), with no selection at the outermost level; tapping the selected item again or tapping the list's empty area deselects (back to outermost, same-level import), and a landing hint line above the import buttons ("Import to: inside X" / "same level as the selected track" / "outermost level") updates with the selection; the import browser reopens one level above its last directory so sibling folders are visible at once (same rule for files and folders, no dialog guessing); the same file at the same landing is not added twice.
- **Playback controls**: previous / next / play / pause; manual track switches (prev/next, playlist double-tap, landscape double-tap) crossfade over 1 second (old track fades out while the new one fades in, mixed before the DSP, resampled when sample rates differ; auto-advance, repeat-one, seek and pause/resume do not fade); auto-advance to the next track; shuffle (button state by shape: straight arrows = off, crossed arrows = on, same colour); four-step repeat (off / folder / all / one) -- folder repeat stays inside the current track's whole imported folder tree (loose tracks are their own group), repeat-all includes folder tracks.
- **Progress & time**: seek bar with playback time in portrait; horizontal drag to seek (with target-time hint) on the landscape display page.
- **Volume & balance**: in-app gain (does not touch system volume) and left/right balance, sliders at the bottom of the Effects page; circling a finger on the portrait wheel adjusts volume, synced with the slider (the old right-side vertical volume swipe is gone; the right edge only pages).
- **Track info**: file name, sample rate, channel count; bitrate shown only when available.
- **10-band EQ**: ±12 dB per band.
- **Five effects**: Fidelity, Ambience, Surround, Dynamic Boost, Bass, each 0–10.
- **Presets**: Flat, Music, Movies, Vocal（人聲）, Bass, plus one custom preset slot.
- **Bypass A/B**: one-tap switch between original and processed sound for direct comparison; a round Bypass button sits at the lower right of the portrait play page (panel colour = effects on, wheel grey = original sound), mirrored on the Effects page with synced state.
- **Settings**: the lower-right Playlist button (and the landscape long-press menu) opens Settings: Language (Auto + 8 languages, returns to Settings after changing), Online update, and a User guide in all 8 languages (one item per line); a back button at the top returns to the Play/Playlist page it was entered from. Online update defaults to manual -- no network use until you tap Check for updates; auto-check on launch is opt-in and only prompts, never downloading or installing by itself. When a newer version exists it downloads the GitHub Release APK and opens the system install confirmation.

---

## 介面 / Interface

**繁體中文**

極簡深灰底、單一青綠強調色。**整個 app 全螢幕滿板**：所有頁面（直/橫、播放/清單/等化/音效/設定）都沉浸式藏狀態列與導航列，沒有標題列、沒有 ⋮ 選單，上下無黑邊；邊緣滑可暫時叫出系統列。主畫面只留播放。**橫版**是純展示頁面：程式繪製的卡帶（深色殼、手寫感標籤寫檔名與 8964（透明度 60%）、teal 條、透明窗幾乎被大捲帶輪與白色齒輪 hub 填滿、磁帶量隨進度增減、NORMAL POSITION 字樣）全螢幕滿板，沒有控制列；有內嵌封面時，一張 cover 圖連續貫穿標籤區與透明窗區當底圖（全彩 100%，無壓暗/半透層，裁切焦點在圖高上三分之一，捲帶輪、檔名與歌手名靠陰影疊在上面），無封面維持奶油標籤與深色窗。橫版手勢：點一下播放/暫停、點兩下左半上一首/右半下一首、畫面中間橫向拖動 seek、長按叫出選單；左下十二色色環圖示鈕（半透底）點開同一個 HSV 選色器改卡帶殼體顏色（殼體主色與衍生深淺/邊框，cover 全彩、標籤、捲帶輪不變，殼色不染 cover；預設深色殼，「自動」回預設，自訂色記住，與直版面板色各自獨立）。**直版**：rotary wheel 版面（程式繪製，無品牌字樣）——上半螢幕區放 cover（換歌約 0.6 秒漸變；快點兩下進滿畫面只剩 cover，再雙擊或返回退出，滿畫面左右滑停用）、曲名/歌手名/專輯名、一條細進度條；下半大圓盤飛梭手指畫圓旋轉調音量（段落感、顯示 %），點按四區 MENU 進清單/左上一首/右下一首/下播放暫停，中央鈕播放暫停；重複與隨機在圓盤兩側（與圓盤留間距不重疊），右下圓形 Bypass（效果開＝面板色、原聲＝轉盤灰），左下十二色色環圖示鈕點開 HSV 選色器（外圈色相環＋中間飽和度/明度三角形，拖曳即時預覽面板色，附「自動」回手機系統設定；面板色預設抓手機本身設定，選了自訂色才改並記住）。左右邊緣滑只在**播放 ⇄ 清單**兩頁之間循環切換（同方向再滑就繞回來）；**等化器 / 音效 / 設定**不參與左右滑（拉 bar 不誤觸），從清單頁下方的等化器／音效／設定按鈕進入（橫版長按叫出選單）；等化器／音效／設定頁上方有可見返回鍵（系統返回亦可），回到進入前的播放或清單頁，清單頁按返回回主播放頁。沒有底部分頁列。音量與平衡滑桿在音效頁下方，預設與 Bypass 也在音效頁。

**English**

Minimal dark-gray background with a single teal accent color. **The whole app is full-panel**: every page (portrait/landscape, Play/Playlist/EQ/Effects/Settings) hides the status and navigation bars immersively, with no title bar and no overflow menu and no black bars top or bottom; an edge swipe shows the system bars transiently. The main screen is playback only. **Landscape** is a pure display page: a programmatically drawn cassette (dark shell, handwritten-style label with the file name and an 8964 mark at 60% opacity, teal stripe, clear window nearly filled by large tape packs with white gear hubs, tape amount follows progress, NORMAL POSITION print) fills the whole screen, with no control bar; when embedded cover art is present, one cover image runs continuously behind both the label and the window at full colour, 100% (no wash or translucent layer, crop focal point in the upper third; reels, file name and artist overlaid with text shadow); otherwise the label is cream and the window dark. Landscape gestures: tap for play/pause, double-tap left/right half for previous/next, centre horizontal drag to seek, long-press for the menu; a small twelve-colour-wheel icon button in the lower-left corner (translucent backing) opens the same HSV picker to recolour the cassette shell (shell colour plus its derived shades/borders; cover, label and reels unchanged -- shell colour never tints the cover; default dark shell, Auto returns to it, custom colour remembered and stored independently from the portrait panel colour). **Portrait:** a rotary wheel layout (programmatically drawn, no brand wording) -- the upper screen shows the cover (crossfading ~0.6 s on track change; double-tap for fullscreen cover only, double-tap again or back to exit, page swipe disabled there), title/artist/album and one thin seek bar; the large wheel below adjusts volume when a finger circles on it (detents with a % indicator), ring taps are MENU to playlist / left previous / right next / bottom play-pause, centre is play-pause; repeat and shuffle flank the wheel with a clear gap from its rim, round Bypass lower right (panel colour = effects on, wheel grey = original), and a small twelve-colour-wheel icon button lower left opening an HSV colour picker (hue ring plus saturation/value triangle, live panel preview while dragging, Auto returns to the phone's own setting; panel colour follows the phone by default and only changes once a custom colour is picked, which is remembered). Edge swipe cycles between **Play ⇄ Playlist** only (swiping the same way again wraps back); **EQ / Effects / Settings** never take part in swiping (slider drags cannot misfire) and are reached from the Equalizer / Effects / Settings buttons below the Playlist (long-press in landscape shows a menu); a visible back button at the top of EQ/Effects/Settings (system back works too) returns to the Play or Playlist page they were entered from, and back on the Playlist page returns to Play. There is no bottom tab bar. Volume/balance sliders and presets live on the Effects page, which also mirrors the Bypass button.

---

## 支援格式 / Supported Formats

**繁體中文**

解碼使用 MediaExtractor + MediaCodec，支援手機解碼器能解的 mp3 / m4a / aac / wav / flac / ogg。PCM 轉為 float 立體聲處理：單聲道複製成雙聲道，超過 2 聲道取前兩聲道。輸出走 AudioTrack 串流。

**English**

Decoding uses MediaExtractor + MediaCodec, supporting mp3 / m4a / aac / wav / flac / ogg as far as the device's codecs allow. PCM is converted to float stereo for processing: mono is duplicated to both channels, and sources with more than 2 channels use the first two. Output is streamed through AudioTrack.

---

## 支援語言 / Supported Languages

**繁體中文**

介面支援 8 種語言：

| 語言 / Language | 選單顯示 |
| --- | --- |
| 繁體中文 | 🇹🇼 繁體中文 |
| English | 🇺🇸 English |
| 日本語 | 🇯🇵 日本語 |
| Português (Brasil) | 🇧🇷 Português (Brasil) |
| 한국어 | 🇰🇷 한국어 |
| Español | 🇪🇸 Español |
| Français | 🇫🇷 Français |
| Deutsch | 🇩🇪 Deutsch |

語言選單每項帶國旗 emoji；預設「自動跟隨手機」，也可手動選擇並記住。少數裝置的國旗 emoji 可能只顯示字母代碼，屬可接受降級。

自動模式下，系統語言不在上述支援清單內時，顯示英文。

**English**

The UI supports 8 languages: Traditional Chinese, English, Japanese, Brazilian Portuguese, Korean, Spanish, French, and German. Each entry in the language menu carries a flag emoji; the default is "follow system language", and a manual choice is remembered. On a few devices flag emoji may render as letter codes only — an accepted degradation.

In automatic mode, a system language outside the supported list above falls back to English.

---

## 用法 / Usage

**繁體中文**

1. 開啟 app（直/橫皆可），從螢幕邊緣往內滑（或直版點圓盤 MENU）到「清單」頁，透過系統檔案選擇器（SAF）多選音檔，或匯入整個資料夾（第一次會問音樂權限，之後用 app 內瀏覽器直接匯）加入播放清單。匯入落點看清單選取狀態：先單擊選取資料夾或檔案，再匯入。
2. 快點清單中的曲目兩下開始播放（單擊只選取）。直版播放頁上半螢幕 seek、下半圓盤旋轉調音量與點按控制；橫版展示頁點一下播放/暫停、點兩下左右半上一首/下一首、橫拖 seek、長按選單。
3. 音量與左右平衡在「音效」頁下方滑桿調整。
4. 用清單頁下方按鈕到「等化器」頁調整 10 段 EQ；到「音效」頁調整五個效果、套用預設；按系統返回回到進入前的播放／清單頁。Bypass A/B 對比可直接按直版播放頁右邊的圓鈕，或音效頁的 Bypass 鈕。
5. 語言、線上更新與使用說明在清單頁右下「設定」裡（橫版長按選單亦同）；語言預設自動跟隨手機，線上更新預設手動。清單中長按單曲上下拖曳換順序，長按不動放開或長按資料夾，確認後移除。

**English**

1. Open the app (portrait or landscape), swipe inward from a screen edge (or tap MENU on the portrait wheel) to reach the Playlist page, and multi-select audio files through the system picker (SAF), or import a whole folder (the music permission is asked only the first time; afterwards the in-app browser imports directly). Import landing follows the playlist selection: single-tap a folder or track first, then import.
2. Double-tap a track to play it (single tap only selects). Portrait has a control row and seek bar; landscape is a display page -- tap for play/pause, double-tap left/right for previous/next, drag to seek, long-press for the menu.
3. Volume and balance sliders are at the bottom of the Effects page.
4. Use the buttons below the Playlist to reach the EQ page for the 10-band EQ and the Effects page for the five effects and presets; system back returns to the Play/Playlist page you came from. For Bypass A/B, tap the round button on the portrait play page or the Bypass button on the Effects page.
5. Language, online update and the user guide live under Settings (lower-right Playlist button, or the landscape long-press menu); language defaults to following the system, online update defaults to manual. Long-press a playlist track and drag to reorder it; long-press and release without moving, or long-press a folder, to remove after confirmation.

---

## 建置 / Building

**繁體中文**

需求：

- JDK 17
- Android SDK platform 33、build-tools 34
- Android NDK r27c

建置：

```sh
./build.sh
```

環境變數 `ANDROID_SDK_ROOT` / `ANDROID_HOME`、`ANDROID_NDK_ROOT`、`JAVA_HOME` 可覆寫工具鏈位置；未設定時預設找專案旁的 `../.android-toolchain`。

Host 離線測試（不需裝置）：

```sh
./host_test/run_host_test.sh
```

**English**

Requirements:

- JDK 17
- Android SDK platform 33, build-tools 34
- Android NDK r27c

Build:

```sh
./build.sh
```

The environment variables `ANDROID_SDK_ROOT` / `ANDROID_HOME`, `ANDROID_NDK_ROOT`, and `JAVA_HOME` override toolchain locations; when unset, the script defaults to `../.android-toolchain` next to the project.

Host offline tests (no device required):

```sh
./host_test/run_host_test.sh
```

---

## 授權與上游致謝 / License & Upstream Credits

**繁體中文**

本專案整體以 **GNU AGPL-3.0** 授權（見根目錄 [`LICENSE`](LICENSE)）。DSP 引擎直接移植自 FxSound 的 DfxDsp，上游為 AGPL-3.0，衍生作品必須同樣以 AGPL-3.0 發布。移植細節與修改清單見 [`NOTICE`](NOTICE)。

上游致謝：感謝 FxSound 團隊（fxsound2/fxsound-app）以 AGPL-3.0 開源 DfxDsp 引擎。本專案名稱刻意避開 FxSound 商標；「FxSound」為其權利人之商標，本專案與 FxSound 官方無隸屬關係，僅註明引擎來源。

- 上游專案 / Upstream: fxsound2/fxsound-app
- 移植範圍 / Ported scope: `dsp/` 模組（DfxDsp）only
- 上游 commit / Upstream commit: `576eb5d38895af236d7cc6e7fc8fd3f79a3be012`

**English**

This project as a whole is licensed under the **GNU AGPL-3.0** (see [`LICENSE`](LICENSE) in the root). The DSP engine is a direct port of FxSound's DfxDsp; the upstream is AGPL-3.0, so derivative works must also be distributed under AGPL-3.0. Porting details and the list of modifications are in [`NOTICE`](NOTICE).

Credits: thanks to the FxSound team (fxsound2/fxsound-app) for open-sourcing the DfxDsp engine under AGPL-3.0. This project's name deliberately avoids the FxSound trademark; "FxSound" is a trademark of its owner. This project is not affiliated with FxSound — the name is mentioned only to credit the engine's origin.

---

## 已知限制 / Known Limitations

**繁體中文**

- **實機驗證範圍有限**：主要在 Android 13 上迭代實測，其他裝置與 Android 版本未廣泛驗證。
- **聲音不宣稱與 Windows 版逐 sample 相同**：引擎相同，但取樣率、聲道處理與移植 shim 可能造成差異。
- **Flat 不是逐 sample 直通**：Flat（全零）時引擎的 optimizer 永遠在鏈上（含 lookahead delay），所以不是 bit-perfect 直通；要聽原聲請用 Bypass。
- **預設為等效參數表**：預設值是等效參數表，非直接解析上游 `.fac` 檔案。
- **部分輔助函數為重新實作**：上游缺失的輔助函數（mth nice-number 等）為重新實作，邊界情況可能與上游略有差異。
- **簽名**：Release APK 以固定 release 簽名發布；覆蓋更新需同一簽名，自行建置的 debug 版簽名不同，無法直接覆蓋官方版（需先解除安裝）。
- **線上更新**：預設手動檢查，不按就不連網；下載的更新 APK 必須與已安裝版同一簽名才能覆蓋安裝。
- **資料夾瀏覽器看不到未被媒體庫索引的檔案**：`.nomedia` 資料夾或未掃描的檔案不在 MediaStore 裡，瀏覽器看不到；這類檔案可用「加入音檔」（SAF）加入。

**English**

- **Limited on-device verification**: iterated and tested mainly on Android 13; other devices and Android versions have not been broadly verified.
- **Sound is not claimed to be sample-identical to the Windows version**: the engine is the same, but sample-rate handling, channel handling, and the porting shims may cause differences.
- **Flat is not sample-identical passthrough**: with Flat (all zeros) the engine's optimizer is always in the chain (including lookahead delay), so it is not bit-perfect passthrough; use Bypass for the original sound.
- **Presets are an equivalent parameter table**: preset values come from an equivalent parameter table, not from parsing upstream `.fac` files directly.
- **Some helpers are reimplemented**: auxiliary functions missing upstream (e.g. mth nice-number) were reimplemented; edge cases may differ slightly from upstream.
- **Signing**: Release APKs are signed with a fixed release key; an update must carry the same signature to install over the installed build, so a self-built debug APK cannot overwrite the official release (uninstall first).
- **Online update**: manual by default — no network until you check; a downloaded update APK must carry the same signature as the installed build to install over it.
- **The folder browser cannot see files missing from the media store**: files under `.nomedia` or not yet scanned are absent from MediaStore and invisible to the browser; add those via "Add audio files" (SAF).

---

## 不做的功能 / Non-goals

**繁體中文**

刻意不做：換膚、媒體櫃、迷你瀏覽器、影片播放、視覺化外掛、歌詞、標籤編輯、網路電台。背景播放與匯出處理後音檔規劃為 v2。

**English**

Intentionally out of scope: skins, media library, mini browser, video playback, visualization plugins, lyrics, tag editing, internet radio. Background playback and exporting processed audio are planned for v2.

---

## 支持 / Support

**繁體中文**

DfxWheel 免費、開源、沒有廣告。如果它幫你省了一點時間或讓音樂更好聽，歡迎請我喝杯咖啡，支持後續開發與改進：[Ko-fi](https://ko-fi.com/shuhtaiwan)。謝謝你的支持！

**English**

DfxWheel is free, open source, and ad-free. If it saves you a little time or makes your music sound better, a coffee helps me keep building and improving it: [Ko-fi](https://ko-fi.com/shuhtaiwan). Thank you for your support!
