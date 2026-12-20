# Lifa OS（網頁版 APK 分支）

這個分支把 Lifa OS v4 網頁原型（含 MMORPG 擴充）包成完全離線的 Android App。
推送到 `lifa-os-webview` 分支時，GitHub Actions 會自動編譯 `LifaOS-web.apk`。

- 套件名稱 `app.everley.lifaos.web`，和之後的原生版不衝突，可同時安裝。
- 使用固定的 debug 金鑰（`app/lifa-debug.keystore`，密碼 android），之後的新版可直接覆蓋安裝，資料保留。
- 資料存在 App 內的 localStorage；設定頁的「匯出 JSON」會開啟系統存檔視窗。
