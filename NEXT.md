# Lifa OS 15：還沒做完的（給接手的對話看）
分支 v150 是完整原始碼。內容和功能都寫完了，**但「記一下」之後的東西還沒在真的 Android 編譯器上編過**（GitHub Actions 額度用完，12/27 03:03 再試一次仍然被擋）。
1. 額度回來：`git push -f origin v150:lifa-os-dev`（只編譯，約 4 分鐘），把錯誤修到綠燈。
2. 推 `lifa-os-native`，提交訊息加 `[smoke:v150]`：打包＋模擬器從 14.4.3 升級，看 smoke-v150.zip 每一頁。
3. 只有測過的 APK 才交給 Everley。versionCode 29／15.0.0，資料庫 7。
純邏輯測試（已過）：tools/test/*.kt，用 tools/test/kt.sh 編譯。
手機上才看得準的：塔羅手感、骰子手感、聲音、語音輸入、霖蘅來電。
