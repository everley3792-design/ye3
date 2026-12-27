# Lifa OS 15：現在的狀態（給接手的對話看）
分支 v150 是完整原始碼，**已經編譯、打包、測過**（在電腦上，沒有真的手機也沒有模擬器）。
- 打包：`gradle assembleRelease`（Gradle 9.3.1、JDK 21、SDK 37、簽章是專案裡的 debug keystore，跟 14.4.3 同一把）。`res/font` 的兩個字型不在 git 裡，CI 會自己抓。
- 測試：`SHOTS=… OLDDATA=… gradle :app:testDebugUnitTest --tests '*WalkTest*'`（每一頁）、`'*DoTest.use*'`（真的去點）、`'*DoTest.touch*'`（骰子、塔羅）、`'*DoTest.look*'`（特大字）、`'*UpgradeTest*'`（14.4.3 的資料升級，OLDDATA 要先用舊版產生）。一次跑一個方法，同一個 JVM 裡跑兩個會互相干擾。
- 純邏輯測試：tools/test/*.kt，用 tools/test/kt.sh 編譯。
- GitHub Actions 額度用完的時候 CI 不會跑；額度回來可以推 `lifa-os-native`（提交訊息加 `[smoke:v150]`）。
- versionCode 29／15.0.0，資料庫 7。
手機上才看得準的：塔羅手感、骰子手感、聲音、語音輸入、霖蘅來電、桌面小工具、鍵盤。
