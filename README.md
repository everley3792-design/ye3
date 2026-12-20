# Lifa OS（網頁版 APK 分支）

這個分支把 Lifa OS 網頁版（目前 v5.0）包成完全離線的 Android App。更新內容見 `CHANGELOG.md`；每個版本也會自動出現在 GitHub 的 Releases。
推送到 `lifa-os-webview` 分支時，GitHub Actions 會自動編譯 `LifaOS-web.apk`。

- 套件名稱 `app.everley.lifaos.web`，和之後的原生版不衝突，可同時安裝。
- 使用固定的 debug 金鑰（`app/lifa-debug.keystore`，密碼 android），之後的新版可直接覆蓋安裝，資料保留。
- 資料存在 App 內的 localStorage；設定頁的「匯出 JSON」會開啟系統存檔視窗。

## 存檔保護（v4.1 起）

- 每次升級前、匯入前、還原前、重設前，都會自動存一份快照；另外每天第一次打開時存一份，保留 7 天。快照放在 App 私有空間（`files/snapshots/`），不需要任何權限。
- 設定 →「存檔與備份」可以選一個**手機備份資料夾**。App 每天自動放一份 `lifa-os-auto-YYYYMMDD.json` 進去，保留最近 14 份。這個資料夾在解除安裝 App 之後還在，重裝後匯入即可。
- 存檔讀不出來時不會用示範資料蓋掉原檔：原檔先收進快照，再讓你選擇還原、下載或重新開始。

## 原始碼（v4.2 起）

`source/` 是網頁版的原始碼：`python3 source/build.py` 會產生 `Lifa-OS.html`，再複製成 `app/src/main/assets/index.html`。
`source/sim/sim.js` 是經濟模擬器（用真實遊戲程式快轉一整季），`persisttest.js`、`econtest.js`、`rpgtest*.js`、`test.js` 是自動測試。

## 數值平衡（v4.2）

- 商城價格約 13 鈴錢 = NT$1：穩定期一週的鈴錢約可換 NT$500 的現實獎勵。
- 每週獎勵預算（預設 NT$500，設定 → 財務保護可改）：超過後的兌換放進冷靜箱，等到下週一。
- 能量導流模式下，花台幣的獎勵與現實驚喜機的獎品都先冷靜 24 小時。
- 賽季 EXP：每日第一個章固定給 EXP；日常來源每天前 6 點全額、之後 5%；里程碑不受限；沒打開的日子存進休息存摺，之後 EXP 加倍。

## 系統通知（v5.0 起）

設定 →「通知」可以開關：計時器結束、冷靜箱解鎖、遠征歸來、每日肯定語、毛孩提醒。
Android 13 以上第一次要按「打開通知」允許；Android 12 以上若沒有「精準鬧鐘」權限，提醒可能晚幾分鐘，設定裡有按鈕可以開。

## 自動測試

推送 `source/` 的變更時，`Test Lifa OS (web)` 工作流程會跑 `source/run-tests.sh`（存檔、數值、各階段、冒險系統、完整介面）。
