#!/usr/bin/env bash
# 在 CI 模擬器上安裝 APK、逐一打開每個 App 截圖，並收集當機紀錄。
set -u
PKG=app.everley.lifaos
OUT=smoke
mkdir -p "$OUT"
adb wait-for-device
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
# CI 模擬器的 System UI 常常 ANR，把系統錯誤對話框藏起來，免得蓋住畫面
adb shell settings put global hide_error_dialogs 1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1 || true
sleep 20
tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml "$OUT/ui.xml" >/dev/null 2>&1
  local b
  b=$(grep -o "text=\"$1\"[^>]*bounds=\"\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]\"" "$OUT/ui.xml" | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]*' | tr '\n' ' ')
  if [ -n "$b" ]; then
    set -- $b
    adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 ))
    return 0
  fi
  return 1
}

# 升級路徑：先裝 7.0.0（資料庫版本 1）跑一次，再覆蓋安裝新版，確認資料庫升級不會當機
if [ -f LifaOS-native-7.0.0.apk ]; then
  adb install -r LifaOS-native-7.0.0.apk
  adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
  adb shell am start -n $PKG/.MainActivity
  sleep 25
  adb shell am force-stop $PKG
fi
# 再經過 10.0.0（內容包第 8 版），打開夥伴頁記一次陪伴，確認紀錄會跟著換到霖蘅
if [ -f LifaOS-native-10.0.0.apk ]; then
  adb install -r LifaOS-native-10.0.0.apk
  adb shell am start -n $PKG/.MainActivity
  sleep 30
  for k in $(seq 1 20); do adb shell input tap 540 640; sleep 0.8; done
  for k in 1 2 3; do tap_text "收下" && sleep 2; done
  adb shell am start -n $PKG/.MainActivity --es app.everley.lifaos.extra.ROUTE tulpa >/dev/null
  sleep 6
  adb exec-out screencap -p > "$OUT/00_before_tulpa.png"
  for k in 1 2 3 4; do tap_text "記下來" && break; adb shell input swipe 540 1700 540 1100 300; sleep 1; done
  sleep 3
  adb exec-out screencap -p > "$OUT/00_before_tulpa_logged.png"
  adb shell am force-stop $PKG
fi
adb install -r LifaOS-native.apk
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
adb logcat -c
adb shell am start -n $PKG/.MainActivity
sleep 25
adb exec-out screencap -p > "$OUT/00_onboarding.png"


# 開機的 Lifa 對話框：先拍一張，再點畫面上半部（時鐘附近，對話框不在時點了也沒事）把對話一頁一頁點掉；
# 中間如果跳出「收下」的獎勵彈窗也一起收掉。
sleep 3
adb exec-out screencap -p > "$OUT/00_dialogue.png"
for k in $(seq 1 14); do
  adb shell input tap 540 640
  sleep 0.8
done
for k in 1 2 3; do tap_text "收下" && sleep 2; done
for k in $(seq 1 6); do adb shell input tap 540 640; sleep 0.8; done
adb exec-out screencap -p > "$OUT/01_home.png"
adb shell input swipe 540 1800 540 600 300
sleep 2
adb exec-out screencap -p > "$OUT/02_home_scrolled.png"

i=10
for r in guild timers bounty boss shop gacha vault pockets fortune craft bag expedition skills pass dex stamps titles vocab books \
         override shifting telekinesis tarot tulpa crystals oc calendar wallet pets affirm mailbox chronicle passport slipList \
         sanctuary moodHistory escape garden room genesis settings; do
  adb shell am start -n $PKG/.MainActivity --es app.everley.lifaos.extra.ROUTE "$r" >/dev/null
  sleep 4
  adb exec-out screencap -p > "$OUT/${i}_$r.png"
  adb shell input swipe 540 1900 540 900 300
  sleep 2
  adb exec-out screencap -p > "$OUT/${i}_${r}_b.png"
  if ! adb shell pidof $PKG >/dev/null; then echo "CRASH after opening $r"; adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 8; fi
  i=$((i+1))
done

# 9.0 互動：每一步都拍一張
go() { adb shell am start -n $PKG/.MainActivity --es app.everley.lifaos.extra.ROUTE "$1" >/dev/null; sleep 3; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }
act() { go "$2"; [ -n "$3" ] && { tap_text "$3" || echo "MISS $2 $3"; }; sleep "${4:-2}"; shot "$1"; }
act 70_fate guild "突發奇遇" 2
tap_text "現在放一顆氣球"; sleep 3; shot 70_fate_b
act 71_pass_fest pass "慶典" 2
act 72_garden garden "空地" 3
tap_text "幸運草　新" || echo "MISS seed"; sleep 3; shot 72_garden_planted
tap_text "收下"; sleep 2
tap_text "澆水"; sleep 2; shot 72_garden_watered
act 73_room_edit room "開始佈置" 2
adb shell input swipe 330 1050 560 1150 600; sleep 2; shot 73_room_dragged
act 74_omikuji fortune "抽今日籤" 2; sleep 1; shot 74_omikuji_b
tap_text "收下籤詩（+10 鈴錢）" || adb shell input tap 540 300; sleep 1
act 75_gacha gacha "免費抽 1 次" 1; sleep 3; shot 75_gacha_b
tap_text "收下"; sleep 2; shot 75_gacha_c; tap_text "收下"; sleep 1
act 76_week calendar "週" 2
act 77_day calendar "日" 2
act 78_mail mailbox "好感度" 2
act 79_wallet wallet "圖表" 2
act 80_wallet_comm wallet "接案" 2
act 81_craft_log craft "合成紀錄" 2
act 82_skill skills "繪藝鍛造" 2
act 83_chron chronicle "翻開本週的冒險紀" 3
adb shell pidof $PKG >/dev/null || { echo "CRASH in 9.0 interactions"; adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 6; }

# 10.1：霖蘅
go tulpa; adb shell input swipe 540 1700 540 1000 300; sleep 1; shot 84_rainne_mid; adb shell input swipe 540 1800 540 500 300; sleep 1; adb shell input swipe 540 1800 540 500 300; sleep 1; shot 84_rainne_cards
go tulpa; tap_text "新增" ; sleep 2; shot 84_tulpa_add; adb shell input keyevent 4; sleep 1
go mailbox; tap_text "好感度"; sleep 2; adb shell input swipe 540 1800 540 700 300; sleep 1; shot 85_mail_folk; adb shell input swipe 540 1800 540 700 300; sleep 1; shot 85_mail_folk2
go oc; shot 86_oc

# 幾個互動：公會第一張任務蓋章、捷徑動作（起步鐘前景服務、低電量模式）
adb shell am start -n $PKG/.MainActivity --es app.everley.lifaos.extra.ROUTE guild >/dev/null; sleep 3
tap_text "蓋章" || adb shell input tap 375 1899
sleep 4
adb exec-out screencap -p > "$OUT/90_stamp.png"
adb shell am start -a app.everley.lifaos.action.STARTER -p $PKG >/dev/null; sleep 6
adb exec-out screencap -p > "$OUT/91_starter.png"
adb shell cmd statusbar expand-notifications; sleep 2
adb exec-out screencap -p > "$OUT/92_notification.png"
adb shell cmd statusbar collapse; sleep 1
adb shell am start -a app.everley.lifaos.action.LOW_ENERGY -p $PKG >/dev/null; sleep 4
adb exec-out screencap -p > "$OUT/93_low_energy.png"
adb shell am start -n $PKG/.MainActivity --es app.everley.lifaos.extra.ROUTE home >/dev/null; sleep 3
adb exec-out screencap -p > "$OUT/94_home_after.png"

# 黃昏主題與大字，確認新配色在深色也清楚
go settings; tap_text "黃昏星空"; sleep 2; go home; sleep 1; shot 69_dusk_home; go guild; shot 69_dusk_guild; go shop; shot 69_dusk_shop; go settings; tap_text "島嶼晨光"; sleep 1
# 冷啟動時間（三次）與啟動過程取樣
for _ in 1 2 3; do adb shell am force-stop $PKG; sleep 2; adb shell am start -S -W -n $PKG/.MainActivity | grep -E "TotalTime|WaitTime"; sleep 8; done > "$OUT/coldstart.txt" 2>&1
adb shell am force-stop $PKG; sleep 2
adb shell am start -S -W --start-profiler /data/local/tmp/cold.trace --sampling 1000 -n $PKG/.MainActivity >/dev/null; sleep 9
adb shell am profile stop $PKG; sleep 4; adb pull /data/local/tmp/cold.trace "$OUT/cold.trace" >/dev/null 2>&1 || true
# 往下捲到指定文字再點
scroll_tap() { for _ in $(seq 1 24); do tap_text "$1" && return 0; adb shell input swipe 540 1800 540 800 300; sleep 1; done; echo "MISS scroll $1"; return 1; }
adb shell input swipe 540 1700 540 900 300; sleep 2; shot 95_home_grid
adb shell input swipe 540 1700 540 700 300; sleep 2; shot 96_home_more
go dex; shot 97_dex_overview
go sanctuary; for _ in 1 2 3 4 5 6; do adb shell input tap 540 330; sleep 0.7; done; tap_text "收下"; sleep 1; tap_text "鬱期" || echo "MISS mood"; sleep 4; shot 98_mood_ask
tap_text "維持現在"; sleep 2; tap_text "收下"; sleep 1
go settings; scroll_tap "清空紀錄重新開始"; sleep 2; shot 99_wipe_ask
tap_text "清空並重新開始" || echo "MISS wipe"; sleep 6; shot 99_wipe_done
for _ in 1 2 3; do adb shell input tap 540 330; sleep 1; done
go home; sleep 2; shot 99_wipe_home
go mailbox; shot 99_wipe_mail; go guild; shot 99_wipe_guild

adb logcat -d > "$OUT/logcat.txt"
grep -n "FATAL EXCEPTION" -A40 "$OUT/logcat.txt" > "$OUT/crashes.txt" || true
# 沒有回應（ANR）和當機一樣嚴重，一起算
grep -nE "ANR in (Window|app\.everley)" "$OUT/logcat.txt" | grep "$PKG" | cut -c1-260 >> "$OUT/crashes.txt" || true
grep -nE "Choreographer: Skipped|Davey!|Displayed $PKG" "$OUT/logcat.txt" | cut -c1-170 > "$OUT/jank.txt" || true
grep -n "AndroidRuntime\|E LifaOS\|lifaos" "$OUT/logcat.txt" | grep -iE "exception|error" | head -100 > "$OUT/errors.txt" || true
echo "crash lines: $(wc -l < "$OUT/crashes.txt")"
cat "$OUT/crashes.txt" | head -120
rm -f "$OUT/ui.xml"
zip -qr smoke.zip "$OUT"
