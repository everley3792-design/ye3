# Lifa OS（網頁版 APK 分支）

這個分支把 Lifa OS v4 網頁原型（含 MMORPG 擴充）包成完全離線的 Android App。
推送到 `lifa-os-webview` 分支時，GitHub Actions 會自動編譯 `LifaOS-web.apk`。

- 套件名稱 `app.everley.lifaos.web`，和之後的原生版不衝突，可同時安裝。
- 使用固定的 debug 金鑰（`app/lifa-debug.keystore`，密碼 android），之後的新版可直接覆蓋安裝，資料保留。
- 資料存在 App 內的 localStorage；設定頁的「匯出 JSON」會開啟系統存檔視窗。

## 存檔保護（v4.1 起）

- 每次升級前、匯入前、還原前、重設前，都會自動存一份快照；另外每天第一次打開時存一份，保留 7 天。快照放在 App 私有空間（`files/snapshots/`），不需要任何權限。
- 設定 →「存檔與備份」可以選一個**手機備份資料夾**。App 每天自動放一份 `lifa-os-auto-YYYYMMDD.json` 進去，保留最近 14 份。這個資料夾在解除安裝 App 之後還在，重裝後匯入即可。
- 存檔讀不出來時不會用示範資料蓋掉原檔：原檔先收進快照，再讓你選擇還原、下載或重新開始。
