<!-- File: README.md -->
# Lifa OS（Everley 專屬版）· 原生 Android

假設法則個人生活管理 × 個人 MMORPG。Kotlin + Jetpack Compose + Material 3，完全離線（不宣告 INTERNET 權限），資料只存在手機裡。

## 安裝到手機

每次推到 `lifa-os-native` 分支，GitHub Actions 會自動編譯，並把 `LifaOS-native.apk` 放到 Release「**native-latest**」。

1. 用手機瀏覽器登入 GitHub，打開 ye3 倉庫 → 右側「Releases」→「Lifa OS 原生版（最新）」。
2. 在 Assets 點 **LifaOS-native.apk** 下載。
3. 下載完成後點通知（或到「檔案 → 下載」）打開它。第一次會問「允許這個來源安裝未知的應用程式」：到設定把瀏覽器（或檔案 App）打開「允許」，按返回再點一次 APK。
4. 按「安裝」。Play Protect 可能提醒「未知的開發人員」：選「仍要安裝」（這是你自己編譯的 App）。
5. 打開 Lifa OS，第一次會有 5 頁導覽，並問一次通知權限（計時器、肯定語、毛孩提醒會用到）。

**更新**：之後的新版一樣從同一個 Release 下載、直接安裝覆蓋，資料會保留（所有版本都用同一把簽章金鑰 `app/lifa-debug.keystore`，這把是可公開的拋棄式 debug 金鑰）。
**和網頁版並存**：網頁版 APK 的套件名是 `app.everley.lifaos.web`，原生版是 `app.everley.lifaos`，兩個可以同時裝。要把網頁版的資料搬過來：網頁版「設定 → 匯出」，原生版「設定 → 備份 → 匯入」。
**備用下載**：Actions 頁面每次執行也會附一個未壓縮的 `app-debug.apk`（保留 30 天）。
**SDK**：Compose BOM 2026.12 與 Navigation 2.10 需要 `compileSdk 37`，workflow 會自動安裝 `platforms;android-37.0`；`targetSdk` 維持 36。

## 建置環境

| 項目 | 版本 |
|---|---|
| Gradle Wrapper | 9.3.1（已附 `gradle-wrapper.jar`；缺檔時 workflow 會自動重建） |
| JDK | 17 |
| AGP | 9.1.1（內建 Kotlin，不套用 `kotlin-android`／`kotlin-kapt`） |
| Kotlin（KGP） | **2.4.10**（見下方說明） |
| KSP | 2.3.4（Room 2.8.5） |
| Compose BOM | 2026.12.00（Material 3 1.5.0） |
| compileSdk／targetSdk／minSdk | 37／36／24（versionName 7.0.0） |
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
- **內容包**：`assets/content_v6.json` 由 `tools/gen_content_v6.py` 從網頁版 v6 轉出，第一次啟動依 id 合併進資料庫，不覆蓋玩家改過的資料。

## 資料層重點（Batch 1）

- **73 張 Room 資料表**（v6 新增道具定義、道具袋、Buff、主線鏈、毛孩照護紀錄），每張都有穩定字串 `id` 與 ISO-8601 `updatedAt`；`TableRegistry` 讓 Universal CRUD（`repository.save(任何資料)`／`delete`）與 JSON 備份共用同一份清單。
- **交易式遊戲規則**（`LifaRepository`）：完成任務 → 鈴錢／賽季 EXP／技能 EXP／蓋章／碎片掉落；專注 → 扣 Boss HP（可爆擊、永不回血）；兌換 → 鈴錢、星輝印章、存款門檻、記帳本可用餘額、冷靜鎖依序核對；交件蓋蠟印 → 記帳入帳。
- **零懲罰**：集章只增不減；月度任務沒做完原封不動繼承；換季時沒領的通行證獎勵自動領走；奇遇沒接就安靜飄走；取消完成只退該任務的鈴錢。
- **忌口黑名單**（含酒精）自動套用在吃什麼轉盤與現實驚喜扭蛋。
- **備份**：SAF 匯出／匯入完整 JSON；也能直接匯入階段一網頁原型的資料。
