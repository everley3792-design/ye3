# Lifa OS 18：現在的狀態（給接手的對話看）
分支 v150 是完整原始碼，**已經編譯、打包、在電腦上測過**（沒有真的手機也沒有模擬器）。計畫文件的六版（15.1、16.0、16.1、16.2、16.3、17.0）都在裡面。
- 打包：`gradle assembleRelease`（Gradle 9.3.1、JDK 21、SDK 37、簽章是專案裡的 debug keystore，跟 14.4.3、15.0.0 同一把，可以直接蓋過去裝）。`res/font` 的兩個字型不在 git 裡，CI 會自己抓。
- 測試：`SHOTS=… OLDDATA=… gradle :app:testDebugUnitTest --tests '*WalkTest*'`（每一頁）、`'*EnglishTest*'`（英文模式每一頁，沒翻到的字寫進 en/han.txt）、`'*CampusTest*'`（學院）、`'*TeaEnTest*'`（英文打字、小心的字）、`'*DoTest.use*'`、`'*DoTest.touch*'`、`'*DoTest.look*'`、`'*UpgradeTest*'`（14.4.3 的資料升級）。一次跑一個。
- versionCode 37／18.5.0，資料庫 7（沒有改，新東西都在 records）。
- 18 的測試：`Next17Test`（接線、售設、資料夾）、`TalkTest`＋`Next18Test`（私訊）、`InsightTest`（自由發問、預測）、`WorkTest`（案件、經營、貼文、三十天、連接中心）、`SchoolTest`（一節課、題庫、課綱、成績單）、`HutTest`（魔女小屋）、`LinkTest`（交接包、待回、日曆橋、拼貼、排程）。
- GitHub Actions 額度用完的時候 CI 不會跑；額度回來可以推 `lifa-os-native`（提交訊息加 `[smoke:v150]`）。

## 英文模式
程式裡寫的都是中文，畫面用 `ui/i18n/Lang.kt` 的 `Text`，顯示時去 `assets/en/ui.tsv` 找英文（中文⇥英文，`{0}` 是會變的地方，越長的句型越優先）。新增中文字的時候在這個檔多寫一行就好。使用者自己寫的字不在表裡，維持原樣。會先剪短再顯示的字用 `String.cut(n)`。英文打字給霖蘅看的關鍵字在 `data/content/TeaEn.kt`。
刻意留中文的：搜尋關鍵字、取名產生器的字、英文單字卡的中文解釋、國文課的課文。

手機上才看得準的：塔羅手感、骰子手感、聲音、語音輸入、霖蘅來電、桌面小工具、鍵盤、下載中心、Gemini 金鑰。

## 18 新增的檔案
- 分析：`Insight2`（延遲、偏移、預測、一週實驗）、`RepoAsk`（自由發問）、`InsightMore`（畫面）、`net/Gem`（Gemini 模式：私密的種類沒有開關，也沒有路可以送出去）。
- 工作：`RepoCase`（委託和售設同一條線、經營數字、內容行事曆、三十天）、`content/Thirty`、`CaseTab`、`SocialTab`、`RepoSocial`、`net/Meta`（Threads／IG，權杖在 `net/Safe` 用 Keystore 加密）。
- 學院：`RepoClass`（錯題本、課綱、聯絡簿、成績）、`ClassPage`（五步一節課）、`TermBook`（PDF）、題庫 `assets/academy/bank1.txt`、`bank2.txt`（`=課的 id`，下面一行一題）、`content/Hooks`（應用題）。
- 小屋：`HutRoom`（盧恩袋、撒石頭、占星骰、安全線）、`content/HutBook`。
- 手機：`LinksScreen`＋`LinkSheets`（連接中心、日曆橋、交接包）、`Reminders.digests`（早晚合成一則）。
沒有在真的帳號上試過的：Threads／IG 發文與抓數據、Gemini 模式、日曆橋寫入、語音轉文字。

## 18.5 改了什麼
- 長按選字：`growth/Look.kt`（`WordLook.unit` 找手指底下的字；`HoldText` 是可以按住查字的一般文字；`LookHost` 掛在 NavHost 最外層）。閱讀器不再左右對齊：對齊後 `StaticLayout` 算的字位置會偏掉，按這個字會選到旁邊。
- `Dict`：片語用底線存檔，`tries` 還原第一個字，中英文一起問。
- 日曆：`Agenda.build` 多了待辦、貼文、結標、決算日；`Agenda.bands` 把作息墊在日、週底下（圖層 `DAILY`）。`Agenda.moved` 讓待辦和貼文可以直接拖。
- `fullDay()`：第一次開 18.5 把作息排到第三階段，只做一次。第三階段 17:00 下班、17:00–17:30 留白。
- 測試：`Next185Test`。

## 18.6 改了什麼
- `RepoRhythm.kt`：作息可以改（`Tweak`、`RyPlan`），一天可以套「減半／發售日／出門日」，也能另存一套。改動存在 `rhythm` 這筆紀錄的 `edits`，套在哪一天存在 `ryday`（id `ryd_日期`）。
- `RhythmEdit.kt` 是編輯畫面；`Agenda.bands` 要傳 `RyPlan.In` 進去才會照改過的作息畫。
- 三天檢視是 `WeekBoardGrid(span = 3)`。

## 19.0 改了什麼（開學）
- 新科目：`nature`、`myth`、`film`、`game`（assets/academy/*.txt）。一週課表在 `Campus.WEEK`，總複習那段換成 `REVIEW`，週六選修在 `Campus.elective`。
- 2027 的學期寫死在 `Campus.Y27`，考試週跟著 `events(2027)`。學力鑑定的日期公告後改這兩個地方。
- 影片：`assets/academy/videos.txt` → `Videos.kt`；`VideoPage.kt` 是播放器（YouTube iframe、Bilibili player）。播放器上不要蓋任何東西，不下載影片。打不開的會記成 `vid_dead` 自動跳過。
- `RepoStudy.kt`：影片紀錄 `Vi`、複習 `Rev`（1、7、21、42 天）、會了／快會了 `know`、學分 `credits`、看片打遊戲 `Media`、學期專題 `Project`。
- 作業交兩次：`HandIn(old = …)`，第一次 `round` 是 1，改完 `state` 是 `final`，舊的留在 `body1`、`back1`。
- `GedPage.kt`：完整長度模擬考，一次存一筆 `ac_ged`，寫到一半會留著。
- 測試：`Next190Test`（data 和 screens 要分開跑，兩個一起跑第二個畫面會是空的）。

## 19.1 改了什麼（上班）
- `Office.kt`（內容：部門、一週節奏、六步、職稱、擺設、文件範本、說法）＋ `RepoOffice.kt`（紀錄 `Of.*`）。
- 工作室「今天」在 `OfficeTab.kt`：辦公室畫面、打卡、晨會（`standup` 會寫成 `meet_日期_0..2` 的待辦）、收工日報、請假（`leaveTake` 會推交件日）。
- 「製作」和「公司」在 `CompanyTab.kt`；季報 PDF 在 `QuarterBook.kt`（不放買家名字，收入預設不放）。
- 同時最多三件：`Of.line`。候補的旗標是 `of_step` 的 `wait`：1 候補、0 先做、空白照順序。
- 上架日改成週四，`St.nextOpen` 找週四 15:00。月結日是每個月最後一個工作天（`Of.monthEnd`）。
- 測試：`Next191Test`。

## 19.2 改了什麼（閱讀、字典、大百科）
- 離線字典：`net/OffDict.kt` 讀 `assets/dict/en.bin`（ECDICT，MIT，77 萬筆）和 `zh.bin`（CC-CEDICT，CC BY-SA 4.0）。檔案一塊一塊壓縮，`noCompress += "bin"` 讓它能直接跳著讀。重做字典的腳本在 `tools/mkdict.py`。
- `Dict.quick` 只查離線，`Dict.look` 先離線再補網路。真人發音是 `audio/WordVoice.kt`（`audio/Ear.kt` 是語音辨識，別搞混）。
- `WordSheet` 可以查中文、看查過的字（`wlook`）；`WordLook.open("")` 會直接打開打字查。
- 閱讀器：雙語對照、朗讀速度、點句子從那裡唸、`ReadTools.kt`（這章的字、三題、筆記整理）。
- PDF 選字：`ink/PdfWords.kt`，Android 15 或 Android 12 以上有 S 擴充 13 才有。漫畫模式和找格子：`PdfReader.ComicPages`、`ink/Panels.kt`。CBZ 由 `Docs` 直接讀。
- 大百科：`assets/wiki/*.txt`（九欄，用 | 隔開）→ `Wiki.kt` → `WikiScreens.kt`，紀錄在 `RepoWiki.kt`。安全欄：P 對貓有毒、N 對貓沒有毒（都照 ASPCA 清單）、U 不確定、H 對人有毒。
- 測試：`Next192Test`（dict、screens、reader 三個要分開跑）。

## 19.3 改了什麼（打磨）
- 最近刪除：`data/local/Trash.kt`。`repo.bin(名字) { … }` 刪東西會留一份「怎麼放回去」的 SQL 在 `files/trash/`，三十天後自己清；畫面在 `settings/trash`。刪東西一律用 `vm.delete` 或 `vm.bin`，不要用 `vm.exec { delete() }`。
- 復原從五秒改成十秒（`Undo.STAY`）。
- 表單記得上次填的：`CrudSheet(recall = setOf("price"…), form = "design")`，存在 `FormMemory`。
- 空白頁範例：`EmptyState(starter = "paper")` → `Starter.of`。
- 請幫我試這幾個：`TryScreen.kt`（`TryBook.all`），`TryPill` 是試的時候下面那條；每一頁順不順由 `util/Pace.kt` 記。
- 眼睛圖書館：`studio/EyeTab.kt`（`kit/eye`）。看片台詞練口說：`academy/LinePractice.kt`。
- 專題週：`RepoMore.kt` 的 `ThemeWeek`，畫面 `academy/WeekPage.kt`。今日一頁：`dayPage()` 和 `today/DayPageScreen.kt`，每次都從紀錄算出來。
- 下雨換室內版：`data/content/Rain.kt`；下課後霖蘅問一句：`classAsk`。都可以在「連動」裡關。
- 季節佈置：`ui/art/Dress.kt`，設定 → 外觀可以關。
- 測試：`Next193Test`（data、screens、big、half 要分開跑）。`big` 會列出大字體下被擠到的字。

## 20.0 改了什麼
- 設計決定寫在 `DESIGN.md`，做新畫面之前先讀。App 裡面不再有頭像和錢包那一排，返回只在畫面下面（`LocalGuide`）。外層分頁是安靜的樣子（`ChoiceChipRow(quiet = true)`、`SegTabs(quiet = true)`）。
- 場景：`assets/art/*.svg` ＋ `ui/art/Rooms.kt`（辦公室、教室、一到六月）。`$名字` 是會換的地方。
- 半年曆：`assets/almanac.txt`（格式寫在檔頭）→ `content/Almanac.kt` → `RepoAlmanac.kt` → `life/AlmanacScreen.kt`。交作業的日子由 `Almanac.dues` 算：從範圍最後一天往前找比較空的一天。兩個生日存在 `alm_set`，畫面上可以改。意識伴侶、神秘學、節日、考試的作業只留在手機裡，不接教授。
- 專注桌：`RepoDesk.kt`（`fo_line`、`fo_slip`）＋ `timers/FocusDesk.kt`；小籤筒 `content/Tiny.kt`、App `tiny`。
- 合上課本、提問箱、我的題目：`academy/RecallPage.kt`（`recall`、`rq`、`stuck`）。間隔沿用 `Miss.step`。
- 專案夾：`content/Brief.kt` ＋ `studio/CaseFile.kt`（`of_case`、`of_rev`），路徑 `atelier/job:<委託 id>`；工作手冊 `atelier/book`。
- 新課：`study.txt` 八課，`money.txt`、`business.txt` 各加五課（只能加在最後面，課的 id 是順序）。
- 稅的費率寫在 `Brief.slip`，每年看一次公告。測試：`Next200Test`。

## 21.0 改了什麼（新學院、同一條時間線、同一個霖蘅）
- 學校這一層是 `content/School.kt`：核心課 `School.CORE`、選修 `School.ELECT`、作業、申論、老師同學、社團。課文還是 `Academy.Course`，所以上課、複習、錯題本共用。課程檔多三種行：`@週|中|英` 每週主題、`%週|類型|中|英|說明|標準;標準` 作業、`&題目|範文|標準;標準` 申論（跟著上面那一課）。題目開頭 `?` 標準、`??` 榮譽、`???` 大學先修。課只能加在檔案最後面（id 是順序），選修一週一課、核心一週兩課。
- 校曆在 `Campus`：`weeks(term)` 只算真的有上課的週；`holiday` 含溫書假、新生週、國定假日；考試週 `Campus.day` 只回傳一節 `exam-<課>`。`Campus.school(d)` 是放假時該看的學期。
- 作業箱、延期券、成績簿、考卷：`RepoSchool.kt`。頁面 `academy/SchoolPages.kt`，路徑 `academy/enroll｜work｜hw-<id>｜paper-<課>｜wq-<課>-<週>｜ut-<課>-<單元>｜clubs｜life｜transcript`。
- 時間線：要知道某天有什麼，一律用 `repo.timeline(from, to)`（`Agenda.kt`），不要直接讀 `calendarEventDao`。新的有日期的東西加在 `Agenda.build`，種類加進 `KINDS`。
- 事件簿：沒有自己紀錄的小事用 `deed()` 留一筆。
- 減量只有一個入口：`lighter("half"|"one"|"off"|"")`。國定假日不排班，要排就把那天的作息換成「照常上班」。
- 霖蘅：在哪裡一律問 `HerClock`（大日子、遠征、上課都在裡面）；距離一個數字 `oneBond()`；生日一律用 `setBirthday`。
- 測試：`Next210Test`（data、screens）。

## 21.1–21.7 改了什麼
- 她的話：`assets/tea_dm4.txt`、同學 `assets/tea_class.txt`（`ClassBook`，作者前綴 `p:`）。學校的話題都在 `RepoOne.kt`：`schoolMood`、`schoolTalk`、`classTick`。她的信用 `isHerLetter` 分到茶話 `tea/ours/mail`，信箱不顯示。
- 參加活動一律用 `joinDay(from, d, text)`，年曆、學院、島上三邊一起算。
- 地圖的三層（島上、學校、仙境）在 `TeaAlbum.kt`；學校的地方是 `School.places`，加人要讓每個人至少有一個地方。
- 複習只有一頁 `academy/review`；口試 `academy/oral-<課>`；退選、停修、未完成是 `Registrar`（學生證上的 `wd_`、`inc_`）。
- 入口三十七變十五：`AppRegistry` 的 suite。路徑都沒變，舊捷徑照樣能開；換 suite 的時候看 `NavMemory.moveUp`。
- 年曆是一整年（121 件），封面 `assets/art/m1`–`m12.svg`。明年要用的話，改 `Almanac.YEAR` 和 `almanac.txt` 的日期，節氣、滿月、流星雨要重查。
- 帶路：`ui/screens/common/FirstSteps.kt`。每一步的 `done` 從真的資料看，不另外記；放進列表前先問 `walkOn`，不然會多一格空白。`WeekAhead` 只在星期日出現。
- 學生證與年鑑：`academy/SchoolKeep.kt`（`academy/keep`），學期最後兩週才有簽名。
- 新來的東西：改 `News.list` 之後 `EDITION` 加一；小燈泡的橘點改 `AppIntro.NEWS` 和 `VER`。
- 測試：`Next214Test`、`Next217Test`（data、screens、english 分開跑）。`LIFAD` 這個日期開關只在測試副本裡有，主程式沒有。
- 走廊（宿舍、公布欄、鐘樓報、導師信、置物櫃）：`assets/academy/campus.txt` → `SchoolDaily.kt` → `academy/HallPage.kt`，路徑 `academy/hall`。秋季的寫在 `F|`（校刊）和 `M|`（導師信）兩種行。
- 上課時間茶話不響：`HerAlarm.tell`，學生證上的 `hush` 可以關。

## 21.9 改了什麼（做事和任務、技能接起來）
- `RepoEcho.kt`：做完一件事呼叫 `echo("lesson")` 之類，或直接 `practiceSkill(技能, 經驗, 來源, 哪件事)`。任務的 `trackStat` 是 `do:<id>` 就綁定，`none` 是不要自動。沒綁的看名字猜，一天一次。
- 技能紀錄的來源寫「學院：」「工作室：」「閱讀：」「小籤：」這種開頭，技能頁用冒號前面分組。`vm.act`／`vm.did` 會用自己的標題當預設（`Why`）。
- 每週看板 `weekBoard`、`weekClaim`，數字都從原本的紀錄算。路徑 `guild/week`；技能 `skills/<id>`；課程 `academy/course-<課>`。
- 小籤的做法在 `content/TinyHow.kt`，用籤的文字對應，改字要兩邊一起改。
- 閱讀器：前後一章先排好（`shelf`）；所有跳頁走 `jump`；`readAway` 扣掉離開 App 的時間。測試：`Next219Test`（data、reader、screens 分開跑）。

## 22.0 改了什麼（秋季學期、學力鑑定、稽核）
- 一年兩學期：`School.core(d)`、`School.elect(d)`、`Campus.electives(d)`、`SchoolDaily.papers(d)`／`letters(d)` 都要給日期。`School.CORE` 是今天那學期的五門，判斷「是不是核心課」一律用 `School.CORES`。6 月 7 日之後算秋季。
- 秋季選修存在學生證的 `elA2`、`elB2`，春季的 `elA`、`elB` 不動。
- 秋季只有十三週左右的上課週，課綱是十六週：`Campus.step` 把上課週換成課綱的週，`Campus.monday(t, n)` 是反過來。
- 成績沒有 F。不到六成是 NC，不進平均；一次都沒來的時候「參與」那一格不算。
- 學力鑑定：範圍依 114 年簡章（自然含生活科技、不含地球科學；數學是高一加高二數 B；約四成參考歷屆試題）。`Ged.pick` 會跳過「地球科學」這個單元。
- 稽核：`AuditTest`（small、big、eng）列出切掉的字、沒名字的按鈕、沒翻到的字，結果在 `$SHOTS/audit_*.txt`。
- 還沒做：2028 年的校曆和年曆（2027 年底前補）。測試：`Next220Test`（data、fall）。
