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
# 升級路徑：先裝 7.0.0（資料庫版本 1）跑一次，再覆蓋安裝新版，確認資料庫升級不會當機
if [ -f LifaOS-native-7.0.0.apk ]; then
  adb install -r LifaOS-native-7.0.0.apk
  adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
  adb shell am start -n $PKG/.MainActivity
  sleep 25
  adb shell am force-stop $PKG
fi
adb install -r LifaOS-native.apk
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
adb logcat -c
adb shell am start -n $PKG/.MainActivity
sleep 25
adb exec-out screencap -p > "$OUT/00_onboarding.png"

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

# 導覽對話框的「跳過」（pixel_6 1080×2400；uiautomator 遇到無限動畫會等不到 idle，所以直接點座標）
for k in 1 2 3 4 5 6; do
  if adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 && adb pull /sdcard/ui.xml "$OUT/ui.xml" >/dev/null 2>&1 && ! grep -q 'text="跳過"\|text="收下"' "$OUT/ui.xml"; then
    break
  fi
  tap_text "收下" || tap_text "跳過" || adb shell input tap 354 1518
  sleep 4
done
adb exec-out screencap -p > "$OUT/01_home.png"
adb shell input swipe 540 1800 540 600 300
sleep 2
adb exec-out screencap -p > "$OUT/02_home_scrolled.png"

i=10
for r in guild timers bounty boss shop gacha vault pockets fortune craft bag expedition skills pass dex stamps titles vocab books \
         override shifting telekinesis tarot tulpa crystals oc calendar wallet pets affirm mailbox chronicle passport slipList \
         sanctuary moodHistory escape settings; do
  adb shell am start -n $PKG/.MainActivity --es app.everley.lifaos.extra.ROUTE "$r" >/dev/null
  sleep 4
  adb exec-out screencap -p > "$OUT/${i}_$r.png"
  adb shell input swipe 540 1900 540 900 300
  sleep 2
  adb exec-out screencap -p > "$OUT/${i}_${r}_b.png"
  if ! adb shell pidof $PKG >/dev/null; then echo "CRASH after opening $r"; adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 8; fi
  i=$((i+1))
done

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

adb logcat -d > "$OUT/logcat.txt"
grep -n "FATAL EXCEPTION" -A40 "$OUT/logcat.txt" > "$OUT/crashes.txt" || true
grep -n "AndroidRuntime\|E LifaOS\|lifaos" "$OUT/logcat.txt" | grep -iE "exception|error" | head -100 > "$OUT/errors.txt" || true
echo "crash lines: $(wc -l < "$OUT/crashes.txt")"
cat "$OUT/crashes.txt" | head -120
rm -f "$OUT/ui.xml"
zip -qr smoke.zip "$OUT"
