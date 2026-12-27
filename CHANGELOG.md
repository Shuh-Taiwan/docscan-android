# Changelog

本專案所有重要變更記錄於此。格式參考 [Keep a Changelog](https://keepachangelog.com/)，版本號遵循 [Semantic Versioning](https://semver.org/)。

All notable changes to this project are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/), and version numbers follow [Semantic Versioning](https://semver.org/).

## [Unreleased]

## [1.1.9] - 2026-12-27

### Changed / 變更

- 公開文字與使用說明改用通用說法「圓盤／rotary wheel」，不再使用他人商標詞；功能與介面不變。
  Public text and the user guide now use the generic wording "rotary wheel" instead of a trademark term; features and UI are unchanged.

## [1.1.8] - 2026-12-25

### Added / 新增

- 播放清單長按單曲可上下拖曳換順序：長按住一首歌上下拖，列跟著手指移動、其他列讓位，放開落在新位置；限同一資料夾內（散檔在散檔區內），不跨資料夾。順序會記住，播放中曲目跟著歌走不跟位置。長按不動直接放開維持原行為：確認後移除單曲；長按資料夾標題移除整夾不變。使用說明八語同步更新。
  Long-press a playlist track and drag it up or down to reorder it: the row follows your finger, other rows shift aside, and releasing drops it in place. Reordering stays within the track's own folder (loose tracks among loose tracks) and never crosses into another folder. The new order is remembered, and the playing track follows the song, not the position. Long-pressing and releasing without moving keeps the old behaviour (remove the track after confirmation); long-pressing a folder header still removes the folder. User guide updated in all 8 languages.

## [1.1.7] - 2026-12-25

### Changed / 變更

- 版號更新，用來驗證線上更新流程：1.1.6 正式版按「檢查更新」應抓到此版並完成下載安裝。設定頁新增打賞連結按鈕（使用說明下方，八語），點了用瀏覽器開啟 Ko-fi 頁面；使用說明八語同步加一行。
  Version bump to verify the online update flow: the 1.1.6 release should find this version via Check for updates and complete the download and install. Settings gains a support button below the User guide (8 languages) that opens the Ko-fi page in the browser; the user guide gains a matching line in all 8 languages.

## [1.1.6] - 2026-12-25

### Changed / 變更

- 橫版卡帶右上「C-60」改為「8964」，透明度 60%（位置、字體大小不變，下方小圓點與 NORMAL POSITION 不動）。等化器頁與音效頁上方加可見「← 返回」按鈕（八語，直橫版都有，版面不擠壓滑桿／預設區），回到進入該頁前的播放／清單頁，與系統返回一致（設定頁返回鍵同步改用同一邏輯）。
  The landscape cassette's top-right "C-60" mark becomes "8964" at 60% opacity (same position and size; the dot below and NORMAL POSITION are unchanged). The Equalizer and Effects pages gain a visible back button at the top (8 languages, both orientations, without squeezing the sliders/presets) returning to the Play/Playlist page they were entered from, same as system back (the Settings back button now shares the same logic).

## [1.1.5] - 2026-12-25

### Changed / 變更

- 使用說明排版修正：一項一行、標題與段落斷行分開（八種語言），不再擠成一整段（換行改用字串跳脫，之前字面換行被 Android 資源壓掉）；對話框可捲動看完。設定頁上方加可見返回鍵（直橫版都有），回到進入設定前的播放／清單頁。換色按鈕 icon 改十二色色環（12 個扇形色塊圍成圓、白分隔線，程式繪製；直版面板與橫版卡帶左下都換）。app icon 換乾淨 play 鍵：粉紫強漸層底（hot pink→deep purple 對角）＋白色 play 三角，adaptive icon（漸層背景＋三角前景，vector/gradient 重繪，無生成圖原檔）。右下 BYPASS 圓鈕：效果開時與面板同色、原聲時用轉盤的灰（文字維持面板文字色可讀，語意不變）。左邊重複模式指示改灰色，所有模式（含「關」）文字與圖示都不再是綠色。
  User guide formatting fixed: one item per line with headings and paragraphs broken apart in all 8 languages, no longer one dense block (newlines now use string escapes; literal newlines were collapsed by Android resources); the dialog scrolls. Settings gains a visible back button at the top (both orientations) returning to the Play/Playlist page it was entered from. The colour button icon is now a twelve-colour wheel (12 wedge segments with white separators, drawn in code; both portrait panel and landscape cassette lower-left). The app icon is a clean play button: strong pink-to-purple diagonal gradient (hot pink to deep purple) with a centred white play triangle, as an adaptive icon (gradient background + triangle foreground, redrawn as vector/gradient, no generated artwork file). The round Bypass button is panel-coloured when effects are on and click-wheel grey for original sound (panel text colour stays readable, semantics unchanged). The repeat indicator is grey in every mode, including Off -- no more green text or icon.

## [1.1.4] - 2026-12-25

### Added / 新增

- 清單頁右下「語言」改為「設定」（橫版長按選單同步改為設定），新增設定頁：語言（原選擇器搬入，自動＋8 種語言，換完回到設定頁）、線上更新、使用說明（8 種語言全文，可捲動：匯入與落點、直版圓盤、橫版卡帶手勢、EQ／音效／Bypass、重複與隨機、換色、設定與更新）。線上更新預設手動更新：不按「檢查更新」就不連網；可切換為開啟時自動檢查，只在有新版時提示，絕不自行下載或安裝。檢查走 GitHub Shuh-Taiwan/DfxWheel 最新 Release，版本比較後有新版才提示下載 APK（顯示進度、可取消），下載完跳系統安裝確認；未允許安裝未知來源時引導到系統設定，授權後回 app 自動接續安裝。倉庫私人或尚無公開 Release 時顯示找不到公開版本，不閃退。為此新增 INTERNET 與 REQUEST_INSTALL_PACKAGES 權限；播放本身維持離線。設定頁不參與左右滑，系統返回回進入前的播放／清單頁，播放⇄清單滑動規則不變。
  The Playlist page's lower-right Language button becomes Settings (the landscape long-press menu matches), with a new Settings page: Language (the existing picker, Auto + 8 languages, returning to Settings after a change), Online update, and a User guide in all 8 languages (scrollable: import & landing rules, portrait rotary wheel, landscape cassette gestures, EQ/effects/Bypass, repeat/shuffle, colour picking, settings & updates). Online update defaults to manual: no network use until Check for updates is tapped; auto-check on launch is opt-in and only prompts when a newer version exists, never downloading or installing by itself. Checking uses the latest GitHub Release of Shuh-Taiwan/DfxWheel; a newer version prompts to download the APK (progress shown, cancellable), then opens the system install confirmation; if installs from this app are not allowed yet it directs to the system setting and resumes installation on return. While the repository is private or has no public Release it reports that no public release was found instead of failing. This adds the INTERNET and REQUEST_INSTALL_PACKAGES permissions; playback itself stays offline. Settings never takes part in edge swiping, system back returns to the Play/Playlist page it was entered from, and the Play⇄Playlist swipe rules are unchanged.

## [1.1.3] - 2026-12-24

### Fixed / 修復

- 卡帶殼色不再染到 cover：1.1.2 選紅色殼時 cover 整片被染紅——畫殼留下的半透 seam 色（alpha 0x66）沒重置，cover 以 40% 不透明畫上去，殼色透出來罩住標籤＋透明窗整片圖。cover 改明確以不透明 100% 全彩繪製，窗框填色與玻璃漸層在有 cover 時整段不畫（窗框邊線可為殼色衍生，但不罩圖面）；殼色只套外殼本體（外框、底部梯形、孔洞、bevel），無 cover 的奶油標籤維持原樣不染殼色。
  Cassette shell colour no longer dyes the cover: with a red shell in 1.1.2 the whole artwork turned red -- the translucent seam colour (alpha 0x66) left in the paint by the shell drawing was never reset, so the cover was drawn at 40% opacity and the shell bled through over the label+window picture. The cover is now drawn explicitly opaque at 100% full colour, and the window frame fill / glass gradient are not drawn at all when cover art is present (frame edge strokes may derive from the shell colour but never cover the picture); shell colour applies to the shell body only (outer frame, bottom trapezoid, holes, bevels), and the no-cover cream label stays untinted.

## [1.1.2] - 2026-12-24

### Added / 新增

- 橫版卡帶左下也多一個改色色盤鈕：小調色盤圖示（半透底保可見），點開同一個 HSV 選色器（色相環＋三角形、拖曳即時預覽、確定保存／取消還原、「自動」回預設深色殼），改的是卡帶殼體顏色（主色與衍生深淺／邊框，文字與邊框對比依殼色明度推導），cover 全彩填滿、標籤文字、捲帶輪維持不變；自訂殼色持久化，與直版面板色各自獨立儲存。按鈕觸控優先，不觸發卡帶手勢（點按播放暫停／雙擊上下首／拖曳 seek／長按選單／邊緣滑切頁維持）。
  The landscape cassette gets a shell-colour palette button in its lower-left corner too: a small palette icon on a translucent backing opens the same HSV picker (hue ring plus triangle, live preview while dragging, OK saves / Cancel reverts / Auto returns to the default dark shell) and recolours the cassette shell (main colour plus derived shades/borders, with print/border contrast derived from shell luminance); the full-colour cover, label print and reels are unchanged. The custom shell colour is persisted independently from the portrait panel colour. The button owns its touches, so cassette gestures (tap play/pause, double-tap previous/next, drag seek, long-press menu, edge-swipe paging) are unaffected.

## [1.1.1] - 2026-12-24

### Changed / 變更

- app 改名 DfxWheel（原暫定名稱 DfxPlay；顯示名稱、README、APK 檔名 DfxWheel.apk，套件名稱維持 com.js.dfxplay 可覆蓋安裝）。整個 app 全螢幕滿板：所有頁面（直/橫、播放/清單/等化/音效）沉浸式藏狀態列與導航列，標題列與 ⋮ 選單全拿掉，上下無黑邊，邊緣滑暫時叫出系統列；入口靠圓盤 MENU 與邊緣滑進清單、清單頁六按鈕進等化/音效/語言、橫版長按選單，返回鍵邏輯不變。直版重複/隨機移離圓盤（圓盤縮小留間距，不再重疊邊緣）。拿掉直版右側上下滑調音量（含滿版 cover 模式），右邊緣只留左右滑切頁，音量靠圓盤旋轉與音效頁滑桿。左下色盤鈕縮小為小調色盤圖示，點開 HSV 選色器（外圈色相環＋中間飽和度/明度三角形，三角形隨色相轉，拖曳即時預覽面板色；確定保存、取消還原、「自動」回手機系統設定），取代舊的循環切色，舊選擇自動遷移為對應顏色值；面板色預設仍抓手機本身設定。清單可取消選取：再點一次已選取項目或點清單空白處取消，取消後匯入落最外層同級（解決全變子資料夾、無法同級匯入）；匯入按鈕上方加落點提示行（「匯入到：X 裡面」／「匯入到：與檔案同層」／「匯入到：最外層」）隨選取即時更新，八語系。匯入瀏覽器記住位置改往上一層：下次打開停在上次目錄的上一層，同級資料夾直接可見，根目錄停根目錄，不存在逐層退回。
  Renamed to DfxWheel (from the provisional DfxPlay; display name, README and APK file name DfxWheel.apk, package name stays com.js.dfxplay so it installs over the old version). The whole app is now full-panel: every page (portrait/landscape, Play/Playlist/EQ/Effects) hides the status and navigation bars immersively, the title bar and overflow menu are gone, no black bars top or bottom, an edge swipe shows the system bars transiently; entry points are wheel MENU and edge swipe to the playlist, the six playlist buttons to EQ/Effects/Language, and the landscape long-press menu, with back behaviour unchanged. Portrait repeat/shuffle moved away from the wheel (wheel shrunk for a clear gap, no rim overlap). The portrait right-side vertical volume swipe is removed (including in fullscreen cover); the right edge only pages, volume is wheel rotation plus the Effects slider. The lower-left colour button is now a small palette icon opening an HSV picker (hue ring plus saturation/value triangle rotating with the hue, live panel preview while dragging; OK saves, Cancel reverts, Auto returns to the phone's own setting), replacing the old colour cycling, with the old choice migrated to its colour value; panel colour still follows the phone by default. Playlist selection can be cleared: tapping the selected item again or tapping the list's empty area deselects, so imports land at the outermost level again (fixing everything becoming subfolders with no same-level import); a landing hint line above the import buttons ("Import to: inside X" / "same level as the selected track" / "outermost level") follows the selection in eight languages. The import browser now reopens one level above its last directory so sibling folders are visible at once; the root stays the root and vanished directories fall back upward.

## [1.1.0] - 2026-12-24

### Added / 新增

- 直版播放頁改 rotary wheel 介面（程式繪製，無任何品牌字樣/商標，只借圓盤操作形式）：上半螢幕區放 cover、曲名、歌手名、專輯名與一條細進度條（含時間，可拖 seek，不再顯示取樣率）；下半大圓盤飛梭真的有作用，手指畫圓旋轉調音量（順時針大、逆時針小，每 15 度一格、段落震動、顯示音量 %，與音效頁滑桿和右側上下滑同步），點按四區為 MENU 進清單／左上一首／右下一首／下播放暫停，中央鈕播放暫停，旋轉與點按有仲裁（輕點不改音量）。重複與隨機小圖示在圓盤兩側，右下圓形 Bypass、左下圓形色盤鈕。面板色彩預設抓手機本身設定（Android 12+ 系統 dynamic color、深淺色跟隨系統），按左下色盤鈕才切自訂色（白/黑/銀/紅/藍/粉，持久化），長按回系統預設；面板色只套直版播放頁，螢幕區維持深色。cover 漸變與雙擊滿畫面維持。
  Portrait play page is now a click-wheel layout (programmatically drawn, no brand wording or marks -- only the generic wheel interaction form): the upper screen shows cover, title, artist, album and one thin seek bar with times (sample-rate line removed); the large wheel below really works -- circling a finger rotates volume (clockwise louder, counter-clockwise quieter, one detent per 15 degrees with haptic ticks and a % indicator, synced with the Effects slider and right-strip swipe), ring taps are MENU to playlist / left previous / right next / bottom play-pause, centre is play-pause, and rotation vs tap is arbitrated (a light tap never changes volume). Repeat and shuffle flank the wheel, round Bypass lower right, round colour button lower left. Panel colour follows the phone's own setting by default (system dynamic colour on Android 12+, dark/light following the system); the colour button cycles custom colours (white/black/silver/red/blue/pink, persisted) and long-press returns to system. Panel colour applies to the portrait play page only; the screen stays dark. Cover crossfade and double-tap fullscreen are unchanged.

### Changed / 變更

- 子資料夾判定修正（依實例：選取資料夾 A 匯入資料夾 B，B 應巢狀進 A 成子資料夾）：選取資料夾→匯入進它裡面成為子資料夾；選取檔案→匯入到跟檔案同層（散檔→最外層）；無選取→最外層。資料夾與單檔同一套。匯入瀏覽器記住上次停留目錄（持久化），下次打開回該目錄，目錄不存在退回最近存在的上層。清單頁六顆按鈕與歌曲清單上下對調：清單在上捲動、按鈕兩列固定下方。橫版 cover 一律填滿標籤＋透明窗區域（明確裁切填滿、烘焙黑邊修剪、焦點中間偏上、全彩不壓暗），左右不再留黑邊。
  Subfolder placement corrected (per a worked example: select folder A and import folder B, and B must nest inside A): selected folder -> import goes inside it as a subfolder; selected track -> import lands at the track's own level (loose track -> outermost); no selection -> outermost; same rule for folders and single files. The import browser remembers its last directory (persisted) and reopens there, falling back to the nearest existing ancestor. Playlist-page buttons and song list swapped: list scrolls on top, two button rows fixed below. Landscape cover always fills the label+window area (explicit fill crop, baked-in black bars trimmed, upper-third focal point, full colour), with no black side bands.

## [1.0.9] - 2026-12-24

### Added / 新增

- 匯入只問第一次：匯入資料夾改申請一次音樂權限（API 33+ READ_MEDIA_AUDIO、API ≤32 READ_EXTERNAL_STORAGE），之後用 app 內資料夾瀏覽器（MediaStore 建樹、可進子資料夾、顯示遞迴曲數、「匯入此資料夾」含子資料夾全部音檔）直接匯，不再跳系統授權框；權限被拒退回 SAF 選資料夾。加入單檔維持 SAF。Manifest 從零權限變一個媒體權限（仍無 INTERNET）。MediaStore 掃不到的檔（.nomedia 等）瀏覽器看不到，可用加入單檔。
  Folder import asks only the first time: a one-time music permission (READ_MEDIA_AUDIO on API 33+, READ_EXTERNAL_STORAGE on API ≤32) powers an in-app MediaStore folder browser (enter subfolders, recursive counts, "Import this folder" takes everything under it) with no more system dialog; denying falls back to the SAF tree picker. Single files still use SAF. The manifest goes from zero permissions to one media permission (still no INTERNET). Files missing from MediaStore (.nomedia etc.) are invisible to the browser and can be added as single files.
- 直版雙擊 cover 進滿畫面只剩 cover 圖（immersive 藏狀態列/導航列/標題/控制），再雙擊或系統返回退出，換歌圖跟著換；滿畫面時右側上下滑仍控音量、左右滑切頁停用。直版換歌 cover 約 0.6 秒漸變切換（手動與自動都一樣，無 cover 佔位圖也漸變）。
  Double-tap the portrait cover for a fullscreen cover-only view (immersive, bars/title/controls hidden); double-tap again or system back exits, artwork follows track changes; right-side volume swipe still works there, page swipe is disabled. Portrait artwork crossfades over ~0.6 s on track change (manual and auto alike, placeholder included).

### Changed / 變更

- 匯入落點改看選取狀態，取代 1.0.8 的路徑判定跳框：單擊清單選取資料夾或檔案（選取高亮與正在播高亮分得出來），匯入時選資料夾新項目與它同層、選檔案落在上一層、無選取落在最外層，單檔與資料夾同一套判定，不跳對話框、不用路徑猜；資料夾內部子結構照樣巢狀，同落點相同檔案去重。清單的歌改快點兩下才播（單擊只選取，捲動不誤觸）；資料夾標題單擊選取＋收合/展開。長按單一檔案改跳確認對話框（八語系），跟資料夾一致，不直接刪。
  Import landing now follows the selection, replacing 1.0.8's path-guessing dialog: single-tap selects a folder or track (selection highlight distinct from the playing highlight); imports land at the selected folder's level, one level above a selected track, or outermost with no selection -- same rule for files and folders, no dialog, no path guessing; imported subfolder structure stays nested and the same file at the same landing dedupes. Playlist tracks now play on double-tap (single tap only selects, scrolling never misfires); folder headers select + collapse/expand on single tap. Long-pressing a track asks for confirmation (eight languages), like folders, instead of deleting immediately.
- 橫版 cover 全彩 100%：拿掉所有壓暗 wash/tint/玻璃半透層，裁切焦點改中間偏上（約圖高 1/3），檔名/歌手名靠陰影。所有提示改 app 內小提示條，顯示 0.5 秒自動消失（連續觸發重置計時）。
  Landscape cover is full-colour 100%: all wash/tint/glass layers removed, crop focal point moved to the upper third, title/artist carried by shadow. All hints are now an in-app pill shown for 0.5 s (re-triggering resets the timer).

## [1.0.8] - 2026-12-24

### Added / 新增

- 子資料夾匯入判定：再匯入的資料夾若位在已匯入資料夾底下，跳對話框選「併入成為子資料夾」（巢狀呈現、同一棵樹重複範圍）或「獨立同層資料夾」；多個候選母資料夾取最深的；重複匯入完全相同的資料夾直接併入並以 documentId 去重，不跳框、不重複加歌。清單頁按系統返回回主播放頁（等化/音效返回來源頁維持）。
  Subfolder import detection: importing a folder that sits inside an already-imported folder asks whether to merge it in as a subfolder (nested, same repeat-scope tree) or keep it independent at the same level; the deepest candidate parent wins; re-importing the exact same folder merges silently and dedupes by documentId. System back on the Playlist page returns to Play (EQ/Effects origin back unchanged).
- 手動切歌 1 秒交叉淡化：上下首、清單點選另一首、橫版雙擊上下首時，舊歌漸弱與新歌漸入真重疊混音（雙解碼、PCM 混音後進 DSP 一次，bypass 時混音後直通；取樣率不同以 cubic 重採樣對齊輸出率）。自動接歌、單曲重複、seek、暫停恢復不淡化；淡化中再按切歌排入下一段淡化（最新指令優先）；目標檔開不起來則舊歌繼續播不中斷。音量/平衡增益仍套在混音後。
  One-second crossfade on manual track switches (prev/next, playlist tap, landscape double-tap): true overlapping mix of two decoders, mixed PCM fed through the DSP once (bypass passes the mix through; differing sample rates cubic-resampled to the output rate). Auto-advance, repeat-one, seek and pause/resume do not fade; a switch requested during a fade queues as the next fade (latest wins); an unopenable target leaves the old track playing. Volume/balance gain still applies after the mix.
- 直版播放頁右側上下滑控音量：右側約 15% 觸發區先判方向（位移逾約 24dp 才判定，先判左右：明顯水平＝邊緣滑切頁，明顯垂直＝音量，斜拖曖昧繼續等、鎖定後不變卦）；上滑變大、下滑變小，相對拖動不跳變，顯示 % 指示，與音效頁音量滑桿同步；seek bar 與左邊緣滑不受影響。
  Vertical volume swipe on the right side of the portrait play page: the right ~15% strip arbitrates direction first (judged after ~24dp; clearly horizontal pages, clearly vertical is volume, ambiguous diagonals keep waiting and the lock never flips); swipe up/down for louder/quieter with relative drag and a % indicator, synced with the Effects-page slider; seek bar and left-edge swipe unaffected.

### Changed / 變更

- 橫版播放頁全畫面 immersive：狀態列與導航列藏起（邊緣滑暫時叫出、自動再藏），離開橫版播放頁恢復；cover 壓暗上限再降到 10%，至少原圖 90% 呈現。隨機鈕改圖形分辨不變色：關＝直雙箭頭、開＝交叉亂數箭頭（程式繪製，不靠 emoji 字型）。
  Landscape play page is now immersive full-screen (status/navigation bars hidden, transient on edge swipe, restored when leaving); cover wash capped at 10% alpha so artwork shows at at least 90%. Shuffle button state is by shape, not colour: straight arrows = off, crossed arrows = on (drawn programmatically, no emoji font).

## [1.0.7] - 2026-12-24

### Added / 新增

- 資料夾管理：匯入的資料夾在清單中以資料夾形式呈現（📁 名稱＋曲數、點標題收合/展開、子資料夾巢狀縮排各自收合、散檔直接列；收合時正在播該夾的歌標題呈 teal；長按資料夾標題確認後移除整夾）。重複播放改四段循環：關 → 資料夾重複 → 全部重複 → 單曲重複；資料夾重複範圍是目前歌所屬的整棵匯入資料夾樹（含所有子資料夾），散檔自成一組，全部重複含資料夾內的歌；自動/手動上一下首與隨機都遵守範圍。直版重複鈕顯示圖示＋小字標籤（關/資料夾/全部/單曲）。舊清單（無資料夾資訊）自動遷移為散檔、舊重複設定對應遷移。
  Folder management: imported folders appear as folders in the playlist (📁 name + track count, tap header to collapse/expand, subfolders nested and individually collapsible, loose tracks listed directly; a collapsed header holding the current track reads teal; long-press a header to remove the whole folder after confirmation). Repeat is now a four-step cycle: off -> folder -> all -> one; folder repeat covers the current track's whole imported folder tree (all subfolders included), loose tracks form their own group, and repeat-all includes folder tracks; auto/manual next/previous and shuffle all stay in scope. The portrait repeat button shows icon + short label (Off/Folder/All/One). Old playlists migrate to loose tracks and old repeat settings map over.
- 橫版卡帶標籤加歌手名（metadata artist，沒有就不顯示），在檔名下方小一號。
  Artist name added to the landscape cassette label under the file name, a size smaller (hidden when the file has no artist metadata).

### Changed / 變更

- 橫版 cover 不再被壓暗：壓暗層 alpha 上限 20%（標籤區也不例外），cover 至少以原圖 80% 呈現，檔名/歌手名改靠文字陰影保可讀。拿掉兩捲帶輪之間意義不明的棕色磁帶線。
  Landscape cover no longer washed out: the dark wash is capped at 20% alpha (label area included), so artwork shows at at least 80% strength and title/artist rely on text shadow for readability. The meaningless brown tape strand between the reels is removed.

## [1.0.6] - 2026-12-24

### Added / 新增

- 清單頁上方按鈕改為兩列三顆等寬填滿：加入音檔／匯入資料夾／清空，以及等化器／音效／語言（⋮ 選單項目不變，兩條路都可進）。等化器／音效頁按系統返回會回到進入前的來源頁（從播放首頁進回播放、從清單進回清單；等化器與音效互切保留最初來源），不退出 app。
  Playlist-page buttons are now two equal-width rows of three filling the width: Add audio files / Add folder / Clear, then Equalizer / Effects / Language (the ⋮ menu keeps the same entries; both routes work). System back on the EQ/Effects pages returns to the page they were entered from (Play home or Playlist; switching EQ <-> Effects keeps the original origin) instead of exiting the app.

### Fixed / 修復

- Bypass 顯示反了：圓形 Bypass 鈕與音效頁按鈕改為亮起＝效果開（效果音）、暗＝效果關（原聲／Bypass），音效頁文字同步改為「效果開啟：效果音」／「效果關閉：原聲（Bypass）」（八語系）；音訊邏輯不變。
  Bypass display was inverted: the round Bypass button and the Effects-page button now read lit = effects on (processed sound), dark = effects off (original sound / Bypass), with the Effects-page label updated to "Effects on: processed sound" / "Effects off: original sound (Bypass)" in all eight languages; audio logic unchanged.

## [1.0.4] - 2026-12-24

### Changed / 變更

- 橫版卡帶 cover 延伸：有內嵌封面時，一張 cover 圖連續貫穿標籤區與透明窗區（center-crop 一次、無拼接錯位），捲帶輪/磁帶/NORMAL POSITION 與檔名/C-60 疊在 cover 上（深色襯底確保可讀，窗框與玻璃反光保留薄層）；無封面維持奶油標籤+深色窗。
  Landscape cassette cover extended: with embedded artwork, one cover image runs continuously behind both the label and the clear window (single centre-crop, no seam); reels/tape/NORMAL POSITION and file name/C-60 overlay it (dark wash for readability, thin window frame and glare kept); cream label + dark window when there is no cover.
- 左右滑改為只在播放 ⇄ 清單兩頁循環相連（同方向再滑繞回另一頁）；等化器與音效頁完全不參與左右滑（邊緣滑不切頁、拉 bar 不誤觸），只從 ⋮ 或橫版長按選單進入，從那兩頁切回播放/清單後滑動恢復。等化器/音效頁也不再宣告系統手勢排除區，系統返回滑動在那兩頁恢復正常。
  Edge swipe now cycles between Play ⇄ Playlist only (swiping the same way again wraps back); EQ and Effects never take part in swiping (no paging, no slider misfires) and are menu-only (⋮ or landscape long-press), with swiping resuming back on Play/Playlist. The system gesture-exclusion strips are also dropped on EQ/Effects, so system back-swipe works normally there.

### Added / 新增

- Bypass 主打圓鈕：直版播放頁 play 那一行最右邊新增圓形 Bypass 按鈕（與重複播放鈕同級大小，六鈕完整不裁、play 仍居中），亮起 teal＝Bypass 開（原聲直通）、暗＝效果音；與音效頁 Bypass 按鈕雙向同步、即時生效。
  Headline Bypass round button: a circular Bypass button at the right end of the portrait play row (same size class as the repeat button, all six controls fully on screen, play still centred); lit teal = Bypass on (original sound), dark = processed sound; synced both ways with the Effects-page Bypass button, effective immediately.

## [1.0.3] - 2026-12-24

### Fixed / 修復

- 有拉 bar 的頁面（等化器/音效）左右滑會誤觸切頁：改為邊緣滑動，只有從螢幕左右邊緣（約 28dp）往內滑才切頁，畫面中間的拖動完全不攔截；並以系統手勢排除區宣告邊緣條，避免系統返回手勢搶先吃掉滑動（代價：app 前景時邊緣條的系統返回滑動不作用）。
  Slider pages (EQ/Effects) paged by accident while dragging bars: paging is now edge-swipe only -- only a drag starting within ~28dp of the left/right screen edge and moving inward switches page; centre-screen drags are never intercepted. System gesture-exclusion rects claim the edge strips so the system back gesture does not steal the swipe (trade-off: system back-swipe does not work from those strips while the app is in the foreground).

### Changed / 變更

- 橫版播放頁改純展示頁面：不要標題列（DfxPlay 與 ⋮ 都不顯示）、不要浮動控制列，卡帶全螢幕滿板；其他頁與直版維持系統 ActionBar+⋮，離開橫版播放頁自動恢復，播放不中斷。
  Landscape play page is now a pure display page: no title bar (no DfxPlay, no ⋮), no floating control bar, cassette full-screen; other pages and portrait keep the system ActionBar + ⋮, restored when leaving the landscape play page, playback uninterrupted.
- 橫版手勢：點一下播放/暫停（中央 ▶/⏸ 提示淡出）、點兩下左半上一首/右半下一首（⏮/⏭ 提示）、畫面中間橫向拖動 seek（顯示目標時間，放開跳轉）、長按叫出選單（切頁/語言，與 ⋮ 同內容）、邊緣滑切頁。
  Landscape gestures: tap for play/pause (centre ▶/⏸ hint fades out), double-tap left/right half for previous/next (⏮/⏭ hint), centre horizontal drag to seek (target time shown, release to jump), long-press for the menu (pages/language, same as ⋮), edge swipe to page.
- 卡帶標籤區抓 cover 來填：有內嵌封面時標籤區以 cover 填滿（center-crop、半透明深色襯底、檔名手寫字疊上），無封面維持奶油標籤。
  Cassette label filled with cover art: embedded artwork centre-crops to fill the label (dark translucent wash, handwritten file name overlaid); cream label when there is no cover.
- ⋮ 選單拿掉「音量」和「停止」，只留切頁與語言；音量/平衡滑桿移到音效頁下方，停止入口移除（暫停足夠）。
  "Volume" and "Stop" removed from the ⋮ menu (pages + language only); volume/balance sliders moved to the bottom of the Effects page, stop entry removed (pause is enough).

## [1.0.2] - 2026-12-24

### Fixed / 修復

- 左右滑動切頁在播放頁完全沒作用：卡帶/overlay 不消費觸控，事件繞過 `onInterceptTouchEvent` 直接落到 pager 的 `onTouchEvent`，舊攔截邏輯沒被呼叫。手勢判斷改為攔截與直接觸控兩條路徑共用，只排除起點在 seek/滑桿上的拖動。
  Swipe paging did nothing on the play page: the cassette/overlay do not consume touches, so events bypassed `onInterceptTouchEvent` and landed in the pager's `onTouchEvent`, where the old interception logic never ran. The gesture state machine now runs on both paths, excluding only drags that start on a seek bar/slider.
- 直版播放按鈕被裁掉。
  Portrait transport buttons were clipped off-screen.

### Changed / 變更

- 右上角改用 Android 系統 ActionBar 的原生 overflow ⋮（移除自製大按鈕與頁面圓點）；選單含切頁、語言、音量/平衡、停止。
  Top-right now uses Android's own ActionBar overflow ⋮ (custom button and page dots removed); the menu holds page switching, language, volume/balance and stop.
- 橫版控制列改為圓角半透明浮動條（底板約 50% 不透明、按鈕約 45%，與卡帶邊緣留間距，卡帶透得出來），seek 與控制分兩列。
  Landscape controls are now a rounded translucent floating bar (~50% plate, ~45% buttons, margins from the cassette edges, cassette visible through it) with separate seek and transport rows.
- 橫版卡帶再往預覽圖靠：大捲帶輪幾乎填滿透明窗、白色齒輪 hub、棕色磁帶同心紋理、手寫感標籤＋C-60 與 teal 圓點、NORMAL POSITION、殼身斜面、金屬螺絲、底部梯形孔位。
  Landscape cassette moved closer to the preview: large packs nearly filling the window, white gear hubs, brown wound-tape rings, handwritten label with C-60 and teal dot, NORMAL POSITION print, bevelled shell, metal screws, trapezoid holes.
- 直版改精簡 cover 版面（不要卡帶）：內嵌封面大圖圓角、曲名/藝人（metadata，無則檔名）、seek 兩邊時間、控制一列（重複/上一首/大圓播放-暫停/下一首/隨機），背景依封面主色深色漸層；直橫切換即時換版面、播放不中斷。
  Portrait is now a minimal cover layout (no cassette): large rounded embedded artwork, title/artist from metadata (file name fallback), seek with times on both sides, one control row (repeat / previous / big round play-pause / next / shuffle), background tinted by the cover colour; rotating swaps layout instantly without interrupting playback.

## [1.0.1] - 2026-12-24

### Changed / 變更

- 播放介面美化：深色卡帶殼、奶油色標籤、標籤下 teal 條、透明窗（玻璃反光）、捲帶輪與磁帶紋理、底部梯形與螺絲，程式繪製無外部圖檔；橫版卡帶幾乎滿板，播放按鈕半透明浮在卡帶下緣一列。
  Beautified player: dark cassette shell, cream label, teal stripe, clear window with glare, reel/tape texture, bottom trapezoid and screws, all program-drawn; cassette nearly full-bleed in landscape with semi-transparent transport buttons floating over its lower edge.
- 取消橫版鎖定，改自動旋轉（直/橫都支援）；旋轉不重建 activity、播放不中斷。
  Landscape lock removed; auto-rotation (portrait + landscape) without recreating the activity, so playback continues across rotation.
- 移除底部四分頁列與右上角地球按鈕；主畫面只留播放，清單 / 等化器 / 音效靠左右滑動切頁或右上角 ⋮ 選單（語言、音量/平衡也在 ⋮ 裡）。
  Bottom tab bar and globe button removed; main screen is playback only, Playlist / EQ / Effects via horizontal swipe or the top-right ⋮ menu (language and volume/balance there too).
- 修復首裝閃退：libc++ 改靜態連結（`-static-libstdc++`），APK 不再缺 `libc++_shared.so`。
  Fixed launch crash: libc++ statically linked (`-static-libstdc++`); the APK no longer misses `libc++_shared.so`.

### Added / 新增

- 匯入整個資料夾：SAF `ACTION_OPEN_DOCUMENT_TREE` 遞迴掃描子資料夾音檔，依路徑排序加入清單，背景掃描，完成顯示加入首數；清單持久化可還原。
  Whole-folder import: SAF `ACTION_OPEN_DOCUMENT_TREE`, recursive scan sorted by path, background scanning with an added-count toast; playlist persistence restores folder-imported tracks.

## [1.0.0] - 2026-12-24（草稿 / Draft）

> ⚠️ 草稿：此條目為 v1.0.0 發布前的草稿，日期與內容待正式發布時確認。
> Draft: this entry is a pre-release draft for v1.0.0; the date and contents are to be confirmed at release time.

首個版本。Android 音檔播放 app，DSP 引擎直接移植 FxSound 的 DfxDsp（`dsp/` 模組，上游 commit `576eb5d38895af236d7cc6e7fc8fd3f79a3be012`），整個專案 AGPL-3.0。名稱 DfxPlay 為暫定名稱。

First release. An Android audio player whose DSP engine is a direct port of FxSound's DfxDsp (`dsp/` module, upstream commit `576eb5d38895af236d7cc6e7fc8fd3f79a3be012`); the whole project is AGPL-3.0. "DfxPlay" is a provisional name.

### Added / 新增

- SAF 多選音檔播放清單：點選播放、移除單曲、清空、記住上次清單。
  Playlist via SAF multi-select: tap to play, remove single track, clear, remember last playlist.
- 播放控制：上一首 / 下一首 / 播放 / 暫停 / 停止、播完自動下一首、隨機、重複（關 / 全部 / 單曲）、seek 進度與時間。
  Playback controls: previous / next / play / pause / stop, auto-advance, shuffle, repeat (off / all / one), seek with time display.
- 音量（app 內增益，不動系統音量）與平衡，彈出面板調整。
  Volume (in-app gain, does not touch system volume) and balance in a pop-up panel.
- 曲目資訊：檔名 / 取樣率 / 聲道，位元率拿得到才顯示。
  Track info: file name / sample rate / channels; bitrate shown only when available.
- 10 段 EQ（±12 dB）；五效果 Fidelity / Ambience / Surround / Dynamic Boost / Bass（0–10）。
  10-band EQ (±12 dB); five effects — Fidelity / Ambience / Surround / Dynamic Boost / Bass (0–10).
- 預設 Flat / Music / Movies / 人聲 / Bass + 一組自訂預設；Bypass A/B。
  Presets Flat / Music / Movies / Vocal / Bass plus one custom preset; Bypass A/B.
- UI：極簡深灰底、單一青綠強調色、底部四分頁（播放 / 清單 / 等化器 / 音效）、播放頁程式繪製卡帶（標籤寫檔名、捲帶輪轉動、磁帶量隨進度增減）、計數器風格時間、機械式按鍵；全 app 橫版鎖定。
  UI: minimal dark gray with a single teal accent, four bottom tabs (Player / Playlist / EQ / Effects), programmatically drawn cassette on the player page (file-name label, rotating reels, tape amount follows progress), counter-style time, mechanical keys; landscape locked throughout.
- 解碼 MediaExtractor + MediaCodec（mp3 / m4a / aac / wav / flac / ogg，依手機解碼器支援）；PCM 轉 float 立體聲（單聲道複製、>2 聲道取前兩聲道）；AudioTrack 串流輸出。
  Decoding via MediaExtractor + MediaCodec (mp3 / m4a / aac / wav / flac / ogg, subject to device codecs); PCM converted to float stereo (mono duplicated, >2 channels use first two); AudioTrack streaming output.
- 離線運作，無 INTERNET 權限；SAF 選檔不要求儲存權限。
  Fully offline, no INTERNET permission; SAF picking requires no storage permission.
- 多語系 8 種（繁體中文、英文、日本語、Português (Brasil)、한국어、Español、Français、Deutsch），語言選單帶國旗 emoji，預設自動跟隨手機、可手動選並記住；自動模式下，不在支援清單內的系統語言 fallback 英文。
  8 UI languages (Traditional Chinese, English, Japanese, Brazilian Portuguese, Korean, Spanish, French, German) with flag emoji in the language menu; follows the system language by default, manual choice remembered. In automatic mode, system languages outside the supported list fall back to English.
- 目標 Android 13 / arm64-v8a；minSdk 26、targetSdk 33；package `com.js.dfxplay`。
  Target: Android 13 / arm64-v8a; minSdk 26, targetSdk 33; package `com.js.dfxplay`.

### Known limitations / 已知限制

- 未在實機驗證（開發者尚未安裝測試）。
  Not yet verified on a real device (developer has not installed/tested on hardware).
- 聲音不宣稱與 Windows 版逐 sample 相同。
  Sound is not claimed to be sample-identical to the Windows version.
- Flat（全零）因引擎 optimizer 永遠在鏈上（含 lookahead delay）不是逐 sample 直通；Bypass 才是原聲。
  Flat (all zeros) is not sample-identical passthrough because the engine optimizer is always in the chain (including lookahead delay); Bypass gives the original sound.
- 預設值為等效參數表，非直接解析上游 `.fac`。
  Presets are an equivalent parameter table, not parsed from upstream `.fac` files.
- 部分上游缺失輔助函數（mth nice-number 等）為重新實作，邊界情況可能與上游略有差異。
  Some helpers missing upstream (e.g. mth nice-number) are reimplemented; edge cases may differ slightly.
- debug 簽名 APK 僅供測試，正式發布需 release keystore。
  Debug-signed APKs are for testing only; official releases need a release keystore.
