# Lifa OS 17：現在的狀態（給接手的對話看）
分支 v150 是完整原始碼，**已經編譯、打包、在電腦上測過**（沒有真的手機也沒有模擬器）。計畫文件的六版（15.1、16.0、16.1、16.2、16.3、17.0）都在裡面。
- 打包：`gradle assembleRelease`（Gradle 9.3.1、JDK 21、SDK 37、簽章是專案裡的 debug keystore，跟 14.4.3、15.0.0 同一把，可以直接蓋過去裝）。`res/font` 的兩個字型不在 git 裡，CI 會自己抓。
- 測試：`SHOTS=… OLDDATA=… gradle :app:testDebugUnitTest --tests '*WalkTest*'`（每一頁）、`'*EnglishTest*'`（英文模式每一頁，沒翻到的字寫進 en/han.txt）、`'*CampusTest*'`（學院）、`'*TeaEnTest*'`（英文打字、小心的字）、`'*DoTest.use*'`、`'*DoTest.touch*'`、`'*DoTest.look*'`、`'*UpgradeTest*'`（14.4.3 的資料升級）。一次跑一個。
- versionCode 30／17.0.0，資料庫 7（沒有改）。
- GitHub Actions 額度用完的時候 CI 不會跑；額度回來可以推 `lifa-os-native`（提交訊息加 `[smoke:v150]`）。

## 英文模式
程式裡寫的都是中文，畫面用 `ui/i18n/Lang.kt` 的 `Text`，顯示時去 `assets/en/ui.tsv` 找英文（中文⇥英文，`{0}` 是會變的地方，越長的句型越優先）。新增中文字的時候在這個檔多寫一行就好。使用者自己寫的字不在表裡，維持原樣。會先剪短再顯示的字用 `String.cut(n)`。英文打字給霖蘅看的關鍵字在 `data/content/TeaEn.kt`。
刻意留中文的：搜尋關鍵字、取名產生器的字、英文單字卡的中文解釋、國文課的課文。

手機上才看得準的：塔羅手感、骰子手感、聲音、語音輸入、霖蘅來電、桌面小工具、鍵盤、下載中心、Gemini 金鑰。
