<!-- File: README.md -->
# Lifa OS（Everley 專屬版）· 原生 Android

假設法則個人生活管理 × 個人 MMORPG。Kotlin + Jetpack Compose + Material 3，離線也能用，資料只存在手機裡。只有天氣、字典、圖書館下載和你自己放金鑰的 AI 教授會連網。

## 安裝到手機

每次推到 `lifa-os-native` 分支，GitHub Actions 會自動編譯，並把 `LifaOS-native.apk` 放到 Release「**native-latest**」。

1. 用手機瀏覽器登入 GitHub，打開 ye3 倉庫 → 右側「Releases」→「Lifa OS 原生版（最新）」。
2. 在 Assets 點 **LifaOS-native.apk** 下載。
3. 下載完成後點通知（或到「檔案 → 下載」）打開它。第一次會問「允許這個來源安裝未知的應用程式」：到設定把瀏覽器（或檔案 App）打開「允許」，按返回再點一次 APK。
4. 按「安裝」。Play Protect 可能提醒「未知的開發人員」：選「仍要安裝」（這是你自己編譯的 App）。
5. 打開 Lifa OS，第一次會有 5 頁導覽，並問一次通知權限（計時器、肯定語、毛孩提醒會用到）。

**更新**：之後的新版一樣從同一個 Release 下載、直接安裝覆蓋，資料會保留（所有版本都用同一把簽章金鑰 `app/lifa-debug.keystore`，這把是可公開的拋棄式 debug 金鑰）。
**和網頁版並存**：網頁版 APK 的套件名是 `app.everley.lifaos.web`，原生版是 `app.everley.lifaos`，兩個可以同時裝。要把網頁版的資料搬過來：網頁版「設定 → 匯出」，原生版「設定 → 備份 → 匯入」。
**備用下載**：Actions 頁面每次執行也會附一個未壓縮的 `app-release.apk`（保留 30 天）。從 7.3.0 起發布的是 R8 縮減過的正式版，同一把金鑰簽章，可以直接覆蓋舊版。
**SDK**：Compose BOM 2026.12 與 Navigation 2.10 需要 `compileSdk 37`，workflow 會自動安裝 `platforms;android-37.0`；`targetSdk` 維持 36。

## 19.3：打磨
- 刪掉的東西有十秒可以復原，之後三十天都在「最近刪除」。
- 表單記得上次填的價格、尺寸和授權；空白頁可以先放一份範例來改。
- 眼睛圖書館、今日一頁、專題週、看片台詞練口說、下雨天的室內版、跟著日子換的季節佈置。
- 大字體、半螢幕和色弱都檢查過一輪；設定裡有「請幫我試這幾個」。

## 19.2：閱讀、字典、大百科
- 完整離線字典：英翻中 77 萬筆、中翻英 12 萬筆，不用網路。
- 讀書可以雙語對照、調朗讀速度、先看這章的生字、讀完做三題；PDF 能選字；漫畫能一格一格看。
- 大百科 380 頁：動物、植物、神話生物、神祇、巫術與符號，真的和傳說分開寫。還有散步任務、女巫的花園、季節桌、自然筆記。

## 19.1：上班
- 打卡、晨會、三件事、收工日報；六個部門，每個只露出今天要處理的一件。
- 同時最多三件，其他候補；用自己的紀錄算交期；草稿確認後的追加費用寫好給你。
- 請假會自動重算交件日。文件櫃、素材庫、檔案室、薪資單、工作證、季報 PDF。

## 19.0：開學
- 四門新課：博物學、神話學、放映課、遊戲課；一週五天、一天四節，週六早上是選修館。
- 每一課有影片課，直接在裡面播，邊看邊記，中間停兩次問剛剛講了什麼。也能貼自己的連結開一門課。
- 上過的課隔天、一週、三週、六週回來三題；作業交兩次；累的時候有 10 分鐘版。
- 照真實時間的學力鑑定模擬考，五科一天考完。

## 18.6：行程
- 三天檢視、作息可以自己改、今天減半、排不下會提議移到哪一天。

## 18.5：查字和日曆
- 按住一個英文字，意思直接出現；手指晃一下也不會選到一大段。書、課文、小文章都用同一個手勢。
- 日曆打開就是今天：左邊是作息，右邊是行程。待辦、貼文、結標、決算日都在裡面，待辦和貼文可以直接拖。
- 點空白就能加一件；週表看得到上班、吃飯、兔子和上課。

## 18.4：茶話、分析、工作、學院、小屋、連接
私訊看得懂前後文，有記憶本；洞察可以打字問，會跟平常的你比、會猜明天的電量；委託和售設排在同一條線，有經營數字、內容行事曆、三十天主線；一節課五步，1,087 題題庫、錯題本、課綱、成績單 PDF；魔女小屋的盧恩、茶葉、占星骰都有物理效果；Threads／Instagram 用自己的權杖連，交接包和日曆橋給外面的助理用。

## 17.0：學院、工作室、雙語

- **Lifa 學院**（`ui/screens/academy`、`data/content/Academy.kt`）：課表、九門學科、考試、圖書館下載、AI 教授（`net/Professor.kt`）。
- **工作室**（`ui/screens/studio/AtelierScreen.kt`）：今天、發售、試算、貼文數據、檢討。
- **英文模式**（`ui/i18n/Lang.kt`、`assets/en/ui.tsv`）：設定 → 外觀 → 語言。
- **做完回流小卡**（`Undo.done`、`vm.did`）：說記到哪裡、可以去看、可以復原。

## 13.3：人生管理的抽屜

- **清單、固定的事、收在哪裡**（`ui/screens/drawers/ListsScreen.kt`）、**大目標**（`GoalsScreen.kt`）、**重要的東西**（`PapersScreen.kt`，和安全屋同一把鎖）。資料都在 `Rec.LIST`～`Rec.GOALSTEP`，排進「今天」的規則在 `RepoDrawers.kt`。
- **不舒服的紀錄**（`AcheTab.kt`）和**醫師說了什麼**（`Rec.DOCSAID`）會進「給醫師的一頁」。
- 朋友的生日進「今天」、送過什麼；接案一年賺了多少。

## 13.2：八個區逐一打磨

- **記帳數字盤**（`ui/screens/life/MoneyPad.kt`、`RepoBills.kt`）：打數字、點一類就記好；固定支出一筆一筆列（`Rec.BILL`），三天內要繳的進「今天」。
- **藥量**（`RepoMeds.kt`）：吃藥提醒上的 `stock`／`stockAt`／`per`，之後每記一次扣一次，剩七天提醒。
- **自己畫的選擇器**（`ui/components/Pickers.kt`）：日期、時間滾輪、數字盤、滑桿；系統的對話框都不用了。
- **日曆**（`DayBoard.kt`）：按住拖著改時間，長按日期或空白處新增。
- **任務公會／計時器／商城／扭蛋**：三件搬到最上面、可以左右滑；上次那一組排第一；商城說明收成一條、搜尋、釘選（`Rec.PIN`）；越稀有的蛋搖得越久。
- **三條線全螢幕**（`SketchPad.kt` 的 `FullSketch`）、**報價變委託**（`SPLIT_JARS`：訂金尾款照比例進罐子）、**技能樹**（`SkillTree.kt`）。
- **書架**（`BookShelf.kt`、`RepoBooks.kt`）、**聽寫和拼字**（`WordPlay.kt`）、**塔羅抽牌**（`TarotStage.kt`）、**夢想家拼貼**（`DreamBoard.kt`，板子存在 `data["board"]`）、**信箱連讀**、**日記整頁**（`JournalPage.kt`）、**要出門**（`GoOut.kt`）。
- **音樂**：八段＋下雨、茶話、計時、Boss 各一段，市集、工坊、安全屋、冬夜的環境音。全部在 `tools/sound/synth.js`。

## 13.1：今天一格、今天一條線、打一句就好

- **現實覆寫**（`ui/screens/manifest/Override*.kt`、`data/repository/RepoOverride.kt`、`assets/override.json`）：打開是今天這一格，按住三秒寫進現實，再挑一件小事放進「今天」。42 格各有六件小事和一段場景，原稿在 `tools/content/override.py`。可以接真的數字（帳戶、讀完的書、委託、睡前次數），可以錄自己的聲音，睡前流程會用同一格。
- **證據簿**（`ProofBook.kt`）：證據、寫進現實的每一天、做完的小事放在同一本。
- **今天**（`RepoToday.kt`、`ui/screens/today/`）：行程、藥、毛孩、三件任務、交稿、霖蘅的草稿排成一條；首頁、整頁和桌面小工具用同一份 `dayItems()`。心情、電量、睡眠一次問一件。
- **一句話**（`util/SayIt.kt`、`RepoSay.kt`、`ui/screens/home/SaySheet.kt`）：聽得懂日期、時間、重複、金額、提醒。改規則之後跑 `tools/test/kt.sh` 和 `tools/test/SayTest.kt`。
- **復原**（`data/local/UndoLog.kt`）：用 SQLite 的 TEMP trigger 記反向 SQL，包在 `repo.undoable { }` 裡的動作五秒內都能復原。
- **收合的頂欄**（`ui/components/FoldBars.kt`）、**工具輪**（`ui/navigation/ToolRing.kt`）。
- **整理重複**（`RepoTidy.kt`）：兩份內建內容裡同一件事合成一件，更新前會先存快照；一開始放的範例只問一次。
- 資料庫升到 6。

## 13.0：聲音、身份、草稿

- **聲音全部接在媒體音量**（`USAGE_GAME`）：手機開靜音或震動時，照媒體音量出聲，跟遊戲一樣；要跟著安靜可以在「設定 → 聲音」打開。
  - `audio/SoundFx.kt`：一百多種點按、做完、遊戲、提醒的聲音，全部走同一個 SoundPool（最多同時 12 聲）。清單在 `audio/Cue.kt`，聲音檔在 `assets/snd`，是 `tools/sound/` 自己算出來的（三種音色：木琴、玻璃、毛氈）。
  - `audio/Voices.kt`：Lifa、霖蘅、摩爾國王、信箱居民各有自己的說話聲；自己的聲音六選一，每個身份分開選。
  - `audio/LoopMixer.kt`＋`Soundscape.kt`：早上、午後、晚上三段音樂和雨聲、鳥鳴、蟲鳴混在同一條輸出，用淡入淡出換；聽歌、錄音、通話、白噪音、安全屋、睡前會自己讓開。
  - 「設定 → 聲音」（`SoundScreen.kt`）：五條音量、音色、試聽，和一顆「聽不到？」，一項一項檢查卡在哪裡、能修的直接修。
  - 提醒的聲音改用 `res/raw` 的檔案，通知頻道換成新的代號；舊頻道刪掉前會把你關掉或調小的設定帶過去。
  - 看現在放了什麼：`adb shell setprop log.tag.LifaSnd DEBUG`，再 `adb logcat -s LifaSnd`。
- **身份**（`data/repository/RepoMe.kt`、`tea/TeaMe.kt`）：Everley 是主要的那一個，艾洛是其中一個身份，不是另一個人。App 預設叫 Everley，茶話預設用艾洛，都可以換、可以再加。貼文、留言、私訊用 `asId` 記是哪一個身份說的（資料庫版本 5）。
  - `LifaApp.oneSelf()` 會先留一份備份，再把舊版「另一個艾洛」自動留的言和信收掉，把 38 句舊句子換成對你說的說法（對照表在 `assets/oneself.json`）；匯入舊備份之後也會跑一次。
- **返回、分頁、草稿**（`LifaNavHost.kt`、`ui/components/Drafts.kt`）：返回回到上一個看的地方；換分頁記得捲到哪；打到一半的字滑掉、被系統收走都還在，只放在手機裡，不進備份檔。
- **哪裡怪怪的**（`ui/components/Wrong.kt`）：長按任何一頁的標題，附上頁名、版本和可以塗掉的截圖再分享。App 突然關掉時會留一張紙條（`util/CrashNote.kt`），下次打開問要不要傳出去；不會自己送出。

## 11.0–12.3：茶話、照顧、接案、雪夜茶會、點子庫

- **茶話**（`ui/screens/tea/`）：只有你（用任何一個身份）和霖蘅的社群。貼文、限時、私訊、聲音筆記、一起待著、形象卡、回憶月冊。她的話只有兩種來源：代寫（proxy）與草稿（先看過才貼）。內容在 `assets/tea.json`，原稿是 `tools/content/tea_*.txt`，改完跑 `python3 tools/content/build_tea.py`。
- **霖蘅的角落**（`HerCorner.kt`）：書桌、泡茶、共筆手札、衣櫃、課本、睡前一頁、八音盒（`audio/MusicBox.kt`，五首自製小曲）、來電。
- **帶舊貼文進來**（`TeaImport.kt`、`data/content/TeaIntake.kt`）：貼上的文字，或 OCircle 等社群匯出的 .json／.txt／.zip。只認「有內文，而且有日期或作者」的東西，作者可以挑，匯入的能一次拿掉。
- **上鎖時不外露**（`sealedNow`／`SealedNote`）：茶話、日記、安全屋鎖著的時候，首頁、搜尋和 Tulpa 頁都不顯示裡面的字。
- **照顧**（`ui/screens/care/`）：一件事模式、兩分鐘、平安卡、週報與給醫師的一頁、回診吃藥提醒、小船、資源卡（每張附查證日期）。
- **接案與畫畫**（`ui/screens/studio/`）：作品、三條線、設計批次、接案桌、創作工具箱（配色抽籤與照片取色、四格漫畫、小說進度、年度畫冊）。
- **日常**（`ui/screens/daily/`）：身體小站、衣櫃、家、人際、毛孩卡、先丟進來（`DropInActivity` 接系統分享）、吃什麼與冰箱、去哪裡與在家住飯店。
- **睡前**（`ui/screens/manifest/`）：睡前流程、睡眠小燈（`NightLamp.kt`，蘑菇用 Canvas 畫）、夢想家、證據簿、OC 關係圖與物種護照（`OcMap.kt`）。
- **看大圖**（`ui/components/PhotoViewer.kt`）：照片加上 `.viewable(images)` 就能點開看整張、放大、換頁、傳出去；重新上鎖時會自己關掉。
- **準時**（`worker/Sharp.kt`）：吃藥、回診、「等一下提醒我」、番茄鐘、生活計時卡、小船、一起待著都用準時鬧鐘。Android 12 以後一般鬧鐘可能晚一個小時；宣告 `USE_EXACT_ALARM`，不給權限的機型會退回一般鬧鐘。
- **手感**：長按選單（`QuickMenu.kt`）、手把選取框（`ui/pad/PadFocus.kt`）、橫放左右分欄（`Shell.kt`）、首頁資料夾、四種桌面小工具（`widget/LifaWidgets.kt`，RemoteViews）。

**加內容的方法**

- 新的預設內容：在 `tools/content/next/` 寫一個 `packN()`，跑 `python3 tools/content/next/build_next.py` 產生 `assets/next/N.json`。每份只套用一次，只補沒有的 id。
- 新的紀錄種類：用通用表 `records`（`RecordEntity`），在 `Rec` 或 `KitRec` 加一個 kind 就好，備份、還原、刪除、搜尋都自動支援；屬於「紀錄」的記得加進 `BackupManager.RESET_KINDS`。
- 新的圖示：填色版寫在 `tools/art/iconsN.py`，跑完再跑 `tools/art/sheet.py`；線條版的路徑加進 `LifaIcons.kt`，每一段都要用大寫 `M` 開頭。
- 更新介紹：改 `ui/screens/home/NewsCard.kt` 的清單，並把 `EDITION` 加一。

**測試**：提交訊息寫 `[smoke]` 會在模擬器從 7.0.0 一路升級到新版、打開每個 App 截圖並檢查當機與沒有回應；`[smoke:new]` 只測最近幾版的新東西；`[smoke:all]` 開三台模擬器同時跑（舊頁面、新東西、Android 9 的舊手機）；`[smoke:last]` 只從上一版升級、測最近這一版。開發分支的提交訊息寫 `[lint]` 會查舊手機相容和權限。腳本是 `tools/smoke.sh`。

## 10.0：新風格與手感（版面、功能不變）
- 配色換成奶油紙＋木頭棕，中文字體 jf open 粉圓 2.1（OFL），81 個原創填色圖示（`assets/icons.json`，產生器在 `tools/art/`）。
- `ui/components/Feel.kt`：按壓回彈、黃色選取框、兩端不同速的滑動膠囊、清單依序浮現、從圖示長出來的開啟動畫。
- 圖示與背景先烤成點陣圖、裝飾動畫只動圖層；要求螢幕最高更新率；內建 baseline profile。

## 9.0 有什麼

- 每一頁都和網頁版逐項對過：公會（奇遇卡池、即將解鎖、其他季節）、通行證三分頁、討伐名單與打擊紀錄、技能練習、工坊配方式子、公會木板揭榜／蠟印動畫、神社籤筒、依權重分格的轉盤、信紙與好感度、冒險紀週／月／年報、帳戶隔離牆與圖表、日曆月／週／日、創世調校整頁。
- 新系統：**小花園**（13 種花草）、**我的小屋**（41 件家具、13 種壁紙地板，拖曳佈置）、**節日活動**（8 種，限定家具）、季節天氣、立繪與頭像。
- 休息存摺與日常 EXP 軟上限（都在創世調校裡可改）。
- 內容包 v8：任務 239、奇遇 89、Boss 15、配方 53、遠征 22、扭蛋獎品 170、印章 147。

## 建置環境

| 項目 | 版本 |
|---|---|
| Gradle Wrapper | 9.3.1（已附 `gradle-wrapper.jar`；缺檔時 workflow 會自動重建） |
| JDK | 17 |
| AGP | 9.1.1（內建 Kotlin，不套用 `kotlin-android`／`kotlin-kapt`） |
| Kotlin（KGP） | **2.4.10**（見下方說明） |
| KSP | 2.3.4（Room 2.8.5） |
| Compose BOM | 2026.12.00（Material 3 1.5.0） |
| compileSdk／targetSdk／minSdk | 37／36／24（versionName 19.3.0，資料庫版本 7） |
| Navigation | 2.10.2（型別安全路由） |
| DataStore／WorkManager／Biometric | 1.3.0／2.12.0／1.4.0 |
| kotlinx-serialization-json | 1.13.0 |

**為什麼 Kotlin 是 2.4.10 而不是 AGP 預設的 2.2.10？** kotlinx-serialization 1.12 起以 Kotlin 2.4 系列編譯，1.13.0 也一樣；Kotlin 2.2 編譯器讀不懂它的中繼資料，第一次編譯就會失敗。官方〈Migrate to built-in Kotlin〉允許用 `buildscript` classpath 釘選較新的 KGP，所以根目錄 `build.gradle.kts` 這樣做。Compose 編譯器外掛與 Serialization 外掛也同步用 2.4.10。

**為什麼 debug 版沒有 `.debug` 後綴？** `res/xml/shortcuts.xml` 的 `targetPackage` 必須和實際套件名完全一致，加後綴會讓長按圖示捷徑失效。

## 檔案樹

```
LifaOS/
├─ settings.gradle.kts · build.gradle.kts · gradle.properties · gradlew · gradlew.bat · .gitignore · README.md
├─ gradle/libs.versions.toml · gradle/wrapper/{gradle-wrapper.jar, gradle-wrapper.properties}
├─ .github/workflows/build-apk.yml
└─ app/
   ├─ build.gradle.kts · proguard-rules.pro
   └─ src/main/
      ├─ AndroidManifest.xml
      ├─ res/
      │  ├─ values/{strings, colors, themes}.xml · values-night/themes.xml
      │  ├─ xml/shortcuts.xml ·（Batch 2）xml/lifa_quick_widget_info.xml
      │  ├─ drawable/{ic_launcher, ic_launcher_foreground, ic_shortcut_*}.xml · drawable-anydpi-v26/ic_launcher.xml
      │  └─（Batch 2）layout/widget_lifa_quick.xml · drawable/widget_*.xml
      └─ java/app/everley/lifaos/
         ├─ LifaApp.kt · di/AppContainer.kt                                  ← Batch 1
         ├─ util/{TimeUtil, FoodFilter, QuickInputParser}.kt                 ← Batch 1
         ├─ data/
         │  ├─ local/{LifaDatabase, LifaJson, Converters, TableRegistry}.kt  ← Batch 1
         │  ├─ local/entity/{Embedded, PlayerEntities, QuestEntities, EconomyEntities,
         │  │               ManifestEntities, SpiritEntities, WorldEntities, LifeEntities, SafeEntities}.kt
         │  ├─ local/dao/{BaseDao, PlayerDaos, QuestDaos, EconomyDaos, ManifestDaos,
         │  │            SpiritDaos, WorldDaos, LifeDaos, SafeDaos}.kt
         │  ├─ local/seed/{EverleySeed, SeedCore, SeedEconomy, SeedManifest, SeedSpirit, SeedWorld, SeedLife}.kt
         │  ├─ preferences/UserPrefsDataStore.kt
         │  ├─ local/entity/V6Entities.kt · local/dao/V6Daos.kt · local/seed/ContentPackV6.kt   ← Batch 3（道具、Buff、主線鏈、毛孩照護）
         │  ├─ repository/{LifaRepository, RepoEconomy, RepoWorld, GameMath, GameResults}.kt
         │  ├─ repository/RepoLinks.kt（標籤、技能被動、門檻、共鳴、道具）                   ← Batch 3
         │  └─ backup/{BackupManager, Stage1Importer}.kt
         ├─ worker/   （Batch 2）LifaNotifications · Workers（AffirmationWorker · PetReminderWorker · ExpeditionWorker · WorkScheduler · AlarmChainReceiver · BootReceiver）·
         │            TimerController · TimerForegroundService · NotificationActionReceiver · CareMemo
         ├─ widget/   （Batch 2）LifaQuickWidgetProvider
         ├─ audio/    （Batch 2）SoundFx（AudioTrack 合成音效）· NoisePlayer（6 種白噪音）· Haptics
         ├─ ui/theme/ （Batch 2）Color · Type · Shape · Theme（三主題＋低刺激令牌）
         ├─ ui/components/（Batch 2）LifaIcons · Buttons · Surfaces · Tiles（AppTile／FocusCard）· CrudSheet ·
         │                           Feedback（橫幅／獲得物品／對話氣泡）· Charts（含呼吸光環、月相）· Navigation
         ├─ MainActivity.kt · ui/LifaViewModel.kt · ui/navigation/{Routes, AppRegistry, LifaNavHost}.kt ← Batch 3
         ├─ ui/navigation/Onboarding.kt · data/repository/RepoHaven.kt                     ← Batch 4
         └─ ui/screens/
            ├─ common/Common · home/HomeScreen · quests/{Guild, Boss, Pass, Skills} · timers/TimersScreen ·
            │  shop/{Shop（含冷靜箱、口袋）, Gacha, Fortune, Craft（含道具袋）}                ← Batch 3
            └─ adventure/Bounty · tulpa/{Expedition, Tulpa} · growth/GrowthScreens（圖鑑、集章、稱號、單字卡、書架）·
               manifest/{Override, Oc} · spirit/SpiritScreens（穿梭、念力、塔羅、水晶月相）·
               life/{LifeScreens（日曆、毛孩、肯定語）, Ledger} · letters/LettersScreens（信箱、吟遊詩人、護照、籤詩紀錄）·
               safe/HavenScreens（PIN 鎖、安全屋、心情紀錄、避難小島）· settings/SettingsScreen（含創世調校、備份） ← Batch 4
```

## 畫面與連動（Batch 3–4）

- **8 個收納區、37 個 App**，與網頁版 v6 相同：冒險（任務公會、計時器、委託、Boss）、市集（商城、扭蛋、冷靜箱、口袋、轉盤籤詩）、工坊（鍊金工坊、道具袋、遠征）、成長（技能樹、通行證、圖鑑、集章、稱號、單字卡、書架）、顯化（現實覆寫、穿梭、念力、塔羅、夥伴、水晶月相、OC 工作室）、生活（日曆、記帳本、毛孩、肯定語）、信箱回憶（信箱、吟遊詩人、護照、籤詩紀錄）、安心（安全屋、心情紀錄、避難小島）。每區記得上次停在哪個 App，首頁有「最近用過」；右上角是避難小島與設定。
- **塔羅共鳴**：抽到的牌決定今日共鳴（大阿爾克那對應各標籤），當天相關任務加成。
- **安全屋**：可設 4–8 位數 PIN（PBKDF2 雜湊，不存明文），可加指紋／臉部解鎖。
- **系統連動**：任務標籤分技能經驗（主技能全額、相關技能 40%）；技能被動影響扭蛋免費次數、保底、合成退料、遠征、Boss 傷害；有門檻的任務寫清楚差什麼；今日共鳴讓某類任務加成；Boss 弱點標籤的任務也會扣血；主線鏈完成會跳出慶祝。
- **預算**：每週真實獎勵額度 NT$500（市集頂端固定顯示）；超過就自動進冷靜箱，下週一亮起。花錢的扭蛋獎品也算在內。
- **內容包**：`assets/web_default.json` 是網頁版 v6 的完整預設存檔（169 任務、123 枚印章、78 張塔羅、60 奇遇、42 覆寫面板、40 配方、24 籤、24 封信件規則、20 委託、16 遠征地點、8 個日曆範本、6 組 OC 特徵池……），交給 `WebStateConverter` 轉成原生資料表，依 id 與名稱合併，不覆蓋玩家改過的資料。匯入網頁版存檔也走同一個轉換器。

## 資料層重點（Batch 1）

- **73 張 Room 資料表**（v6 新增道具定義、道具袋、Buff、主線鏈、毛孩照護紀錄），每張都有穩定字串 `id` 與 ISO-8601 `updatedAt`；`TableRegistry` 讓 Universal CRUD（`repository.save(任何資料)`／`delete`）與 JSON 備份共用同一份清單。
- **交易式遊戲規則**（`LifaRepository`）：完成任務 → 鈴錢／賽季 EXP／技能 EXP／蓋章／碎片掉落；專注 → 扣 Boss HP（可爆擊、永不回血）；兌換 → 鈴錢、星輝印章、存款門檻、記帳本可用餘額、冷靜鎖依序核對；交件蓋蠟印 → 記帳入帳。
- **零懲罰**：集章只增不減；月度任務沒做完原封不動繼承；換季時沒領的通行證獎勵自動領走；奇遇沒接就安靜飄走；取消完成只退該任務的鈴錢。
- **忌口黑名單**（含酒精）自動套用在吃什麼轉盤與現實驚喜扭蛋。
- **備份**：SAF 匯出／匯入完整 JSON；也能直接匯入階段一網頁原型的資料。

## 7.1–7.3：與網頁版對齊、擴充、美術

- **內容對齊**：網頁版的全部預設內容都在（見上方內容包）；印章護照用網頁版的 123 枚成就，統計值到了自動蓋章，每枚附鈴錢；信件規則自動寄信。資料庫 1 → 2 的升級在模擬器上實測（7.0.0 → 新版覆蓋安裝，零當機）。
- **首頁**：島嶼導覽（導覽員小汐，打字機對話＋說話聲，5 步帶完送扭蛋券、星輝印章、稱號前綴「初來乍到的」）、主線焦點卡、肯定語卡、存款目標卡。
- **功能補齊**：生活計時卡（多個同時跑、時間到通知）、Boss 手動補記、日曆範本／分類／「變成任務」、塔羅三張牌陣與 78 張圖鑑、今天帶哪顆水晶、夥伴聊天泡泡與強化計時、OC 隨機特徵組合與特徵池編輯、安全屋性別光譜滑桿與自訂形象、念力風車計時（方向、手感）、穿梭資料夾／世界觀／錨點、寫信與信件分類、試推一則肯定語、記帳分類表、顯化日誌（可編輯）與 3D／4D 翻牌、任務公會每一階的看板（保底印章、週寶箱、月相、季節、年度）。
- **創世調校**：貨幣改名（鈴錢／扭蛋券／星輝印章的名字全 App 同步）、每枚印章的獎勵、寶箱獎池編輯、數值一鍵回到預設。
- **設定**：字級（標準／大／特大）、每天自動快照（保留 7 天，可還原，還原前會另存現況）、每個 App 的一句話說明可以重新顯示。
- **美術**：`ui/art/SvgArt.kt` 是迷你 SVG 繪製器，網頁版的原創插畫原樣搬過來——五種 Q 版 Boss（受傷會皺眉、晃一下）、寶箱、扭蛋機（抽的時候旋鈕會轉）、奇遇氣球、信鴿、4D 印章儀式、寶石、夢想房間、念力風車。低刺激模式全部靜止。
- **最佳化**：正式版開 R8 縮減與資源壓縮；切換 App 有淡入；獎勵彈窗會等歡迎導覽結束再出現。

## 8.0：改成網頁版的島嶼手機外觀

- 配色、字體（Fredoka＋手機內建思源黑體）、圓角與按鈕全部照網頁版 flat.css；每個 App 有自己的代表色，背景、卡片角落、柔和按鈕和區塊小葉子都跟著換色，背景的點點和漂浮色塊會慢慢動。
- 每個畫面都有頂欄（我的膠囊、鈴錢、扭蛋券、音效、逃離現實）和底部按鍵指引（B 返回／Y 工具輪／首頁），工具輪收著八個捷徑。
- 首頁：時間風景（天色、太陽月亮、雲和鳥）、大時鐘、Lifa 的肯定語泡泡（點一下換、長按接收）、島嶼導覽、印章／寶箱／通行證／星輝印章、Boss、八個區域、最近用過、今日焦點（左右滑）、推薦給現在的你。
- Lifa 對話框：開機招呼、第一次的教學、寶箱三選一、奇遇、接收暗示都用底部的奶油黃對話框，逐字出現、會「說話」，點一下繼續。
- 任務卡、起步鐘、番茄鐘、覆寫面板、表單（底部抽屜）都改成網頁版的樣子。
- Fredoka 字型（SIL OFL 1.1）在 CI 編譯時從 Google Fonts 官方倉庫取得並打包，授權說明在 `assets/licenses/Fredoka-OFL.txt`。
