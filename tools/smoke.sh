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

# 用無障礙標籤找按鈕（只有圖示、沒有字的那種）
tap_desc() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml "$OUT/ui.xml" >/dev/null 2>&1
  local b
  b=$(grep -o "content-desc=\"$1\"[^>]*bounds=\"\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]\"" "$OUT/ui.xml" | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]*' | tr '\n' ' ')
  if [ -n "$b" ]; then set -- $b; adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); return 0; fi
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
  OK=0; for k in 1 2 3 4 5 6 7 8 9 10; do if tap_text "記下來"; then OK=1; break; fi; adb shell input swipe 540 1600 540 1150 250; sleep 1; done
  echo "logged forcing in 10.0.0: $OK"
  sleep 3
  adb exec-out screencap -p > "$OUT/00_before_tulpa_logged.png"
  adb shell am force-stop $PKG
fi
# 再經過 10.1.0（資料庫版本 3），寫一篇雙人日記，確認會搬進茶話
if [ -f LifaOS-native-10.1.0.apk ]; then
  adb install -r LifaOS-native-10.1.0.apk
  adb shell am start -n $PKG/.MainActivity
  sleep 25
  for k in $(seq 1 14); do adb shell input tap 540 640; sleep 0.7; done
  for k in 1 2 3; do tap_text "收下" && sleep 2; done
  adb shell am start -n $PKG/.MainActivity --es app.everley.lifaos.extra.ROUTE tulpa >/dev/null
  sleep 5
  adb exec-out screencap -p > "$OUT/00_before11_tulpa.png"
  adb shell am start -n $PKG/.MainActivity --es app.everley.lifaos.extra.ROUTE wallet >/dev/null
  sleep 4
  adb exec-out screencap -p > "$OUT/00_before11_wallet.png"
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
         sanctuary moodHistory escape garden room genesis settings safety weekly remind boat help practice art batch desk; do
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

# 11：茶話、個人檔案、低電量、錢
go tea; sleep 3; shot 100_tea_feed
go tea/feed+drafts; sleep 2; shot 101_drafts
tap_text "貼出去" || echo "MISS approve"; sleep 3; tap_text "貼出去"; sleep 3; tap_text "貼出去"; sleep 3; shot 101_drafts_b
tap_text "改一下"; sleep 2; shot 101_drafts_edit; adb shell input keyevent 4; sleep 1
go tea; sleep 2; shot 102_feed; adb shell input swipe 540 1700 540 700 300; sleep 2; shot 102_feed_b
go tea/compose/post; sleep 2; shot 103_compose
tap_text "插畫" || echo "MISS art"; sleep 3; shot 103_compose_art; adb shell input tap 220 1500; sleep 3; shot 103_compose_pic
adb shell input swipe 540 1700 540 1000 300; sleep 1; shot 103_compose_more
go tea/compose/post; sleep 1; tap_text "今天發生了什麼？也可以只寫一個字。" || echo "MISS field"; sleep 1; adb shell input text "tea"; sleep 1; shot 104_word; adb shell input keyevent 4; sleep 1; tap_text "貼出去" || echo "MISS post"; sleep 4; shot 104_posted
adb shell input swipe 540 1700 540 1000 300; sleep 1; shot 104_posted_b; tap_text "讓她說" || echo "MISS let her"; sleep 2; shot 104_said
go tea/chat; sleep 2; shot 105_chat; tap_text "說點什麼" || echo "MISS chat field"; sleep 1; adb shell input text "hello"; sleep 1; tap_desc "送出" || echo "MISS send"; sleep 3; shot 105_chat_reply; adb shell input keyevent 4; sleep 1; shot 105_chat_c
for r in her me explore saved notif forms voices book set; do go "tea/$r"; sleep 2; shot "106_tea_$r"; done
go tea/together; sleep 1; shot 107_together; tap_text "坐下來" || echo "MISS sit"; sleep 4; shot 107_sitting; tap_text "先到這裡"; sleep 2; shot 107_finish; tap_text "貼在牆上"; sleep 3; shot 107_wall
go tea/compose/story; sleep 1; shot 108_story_compose; tap_text "投票"; sleep 1; shot 108_story_poll; tap_text "貼出去"; sleep 3; go tea/story/me; sleep 2; shot 108_story_view
go passport; sleep 1; shot 110_me; adb shell input swipe 540 1700 540 800 300; sleep 1; shot 110_me_b
go passport/avatar; sleep 2; shot 111_avatar; adb shell input keyevent 4; sleep 1
go passport/card; sleep 2; shot 112_card; tap_text "給別人看"; sleep 1; shot 112_card_pub; adb shell input keyevent 4; sleep 1
go home; sleep 1; for _ in 1 2 3; do adb shell input swipe 540 1700 540 1100 300; sleep 1; tap_desc "搜尋" && break; done; sleep 2; shot 113_search; adb shell input text "tarot"; sleep 1; adb shell input keyevent 4; sleep 1; shot 113_search_b; adb shell input keyevent 4; sleep 1
tap_desc "整理 App" || echo "MISS arrange"; sleep 2; shot 114_arrange; adb shell input keyevent 4; sleep 1
go vault; tap_text "想買的東西，先放進來" || echo "MISS slow"; sleep 2; shot 115_slow; adb shell input keyevent 4; sleep 1
go weekly; adb shell input swipe 540 1700 540 700 300; sleep 1; shot 116_weekly_b; for _ in 1 2 3; do tap_text "排成一頁給醫師" && break; adb shell input swipe 540 1700 540 900 300; sleep 1; done; sleep 2; shot 116_doctor; adb shell input keyevent 4; sleep 1
go boat; for _ in 1 2 3; do tap_text "上船，坐十五分鐘" && break; adb shell input swipe 540 1600 540 1200 300; sleep 1; done; sleep 4; go boat; shot 117_boat
adb shell pidof $PKG >/dev/null || { echo "CRASH in 11 interactions"; adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 6; }

# 11.3：作品、三條線、設計批次、接案桌、委託流程
go practice; shot 120_practice; adb shell input swipe 300 900 700 1100 400; adb shell input swipe 320 1000 720 960 400; adb shell input swipe 420 860 460 1180 400; sleep 1; shot 120_practice_drawn; for _ in 1 2 3; do tap_text "畫好了" && break; adb shell input swipe 1040 1700 1040 1300 300; sleep 1; done; sleep 3; shot 120_practice_done; tap_text "收下"; sleep 1
go art; shot 121_art; tap_text "放一張作品進來" || echo "MISS art add"; sleep 2; shot 121_art_add; adb shell input keyevent 4; sleep 1
go batch; shot 122_batch; tap_text "開新的一批" || echo "MISS batch"; sleep 2; shot 122_batch_new; adb shell input keyevent 4; sleep 1
go desk; shot 123_desk; adb shell input swipe 540 1700 540 800 300; sleep 1; shot 123_desk_b
for t in 句庫 貼文 作品集 海外; do go desk; tap_text "$t" || echo "MISS desk $t"; sleep 2; shot "124_desk_$t"; adb shell input swipe 540 1700 540 800 300; sleep 1; shot "124_desk_${t}_b"; done
go bounty; tap_text "揭榜" || { adb shell input swipe 540 1700 540 1000 300; sleep 1; tap_text "揭榜" || echo "MISS take"; }; sleep 3; tap_text "收下"; sleep 1; shot 125_bounty; for _ in 1 2 3; do adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/ui.xml" >/dev/null 2>&1; T=$(grep -o 'text="[^"]*看下一步"' "$OUT/ui.xml" | head -1 | cut -d'"' -f2); [ -n "$T" ] && tap_text "$T" && break; adb shell input swipe 540 1700 540 1100 300; sleep 1; done; sleep 2; shot 125_flow; adb shell input keyevent 4; sleep 1
go tea/compose/post; tap_text "手寫" || echo "MISS doodle"; sleep 2; shot 126_doodle; adb shell input keyevent 4; sleep 1; tap_text "從生活裡拿" || echo "MISS bring"; sleep 2; shot 126_bring; adb shell input keyevent 4; sleep 1
adb shell pidof $PKG >/dev/null || { echo "CRASH in 11.3 interactions"; adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 6; }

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
# 低電量首頁：按住三秒 → 倒數 → 兩分鐘；今天先這樣
adb shell input swipe 540 1700 540 1250 300; sleep 1; shot 118_one_thing
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/ui.xml" >/dev/null 2>&1
B=$(grep -o 'content-desc="按住三秒開始"[^>]*bounds="\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]"' "$OUT/ui.xml" | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]*' | tr '\n' ' ')
if [ -n "$B" ]; then set -- $B; X=$(( ($1+$3)/2 )); Y=$(( ($2+$4)/2 )); adb shell input swipe $X $Y $X $Y 3500; shot 118_countdown; sleep 5; shot 118_two_min; adb shell input keyevent 4; else echo "MISS hold"; fi
sleep 1; tap_text "今天先這樣" || echo "MISS daydone"; sleep 4; shot 118_daydone; adb shell input tap 540 300; sleep 2; shot 118_after; tap_text "今天有電了"; sleep 2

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
