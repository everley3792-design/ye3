#!/usr/bin/env bash
# 在 CI 模擬器上安裝 APK、逐一打開每個 App 截圖，並收集當機紀錄。
# 提交訊息寫 [smoke] 跑全部；寫 [smoke:new] 只跑升級、首頁和最近一版的新東西（省時間）；
# 寫 [smoke:all] 會開三台模擬器同時跑：old 舊頁面、new 新東西、aged 舊手機（Android 9）。
# 寫 [smoke:last] 只看上一輪沒過的和剛改的（備份、清空、還原、手把、看大圖、全新安裝）。
set -u
PKG=app.everley.lifaos
OUT=smoke
mkdir -p "$OUT"
W113=; W121=; ZIPS=0
MODE=${SMOKE_PART:-full}
echo "smoke mode: $MODE"
adb wait-for-device
adb logcat -G 16M 2>/dev/null || true   # 跑很久，紀錄留多一點
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
# CI 模擬器的 System UI 常常 ANR，把系統錯誤對話框藏起來，免得蓋住畫面
adb shell settings put global hide_error_dialogs 1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1 || true
sleep 20

dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/ui.xml" >/dev/null 2>&1; }
# $1 屬性名、$2 內容：把中心點放進 X、Y
find_at() {
  local b
  b=$(grep -o "$1=\"$2\"[^>]*bounds=\"\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]\"" "$OUT/ui.xml" | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]*' | tr '\n' ' ')
  [ -n "$b" ] || return 1
  set -- $b; X=$(( ($1 + $3) / 2 )); Y=$(( ($2 + $4) / 2 )); return 0
}
# 同一個字出現好幾次時，找最下面那個
find_last() {
  local b
  b=$(grep -o "$1=\"$2\"[^>]*bounds=\"\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]\"" "$OUT/ui.xml" | tail -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]*' | tr '\n' ' ')
  [ -n "$b" ] || return 1
  set -- $b; X=$(( ($1 + $3) / 2 )); Y=$(( ($2 + $4) / 2 )); return 0
}
tap_text() { dump; find_at text "$1" && adb shell input tap $X $Y; }
# 用無障礙標籤找按鈕（只有圖示、沒有字的那種）
tap_desc() { dump; find_at content-desc "$1" && adb shell input tap $X $Y; }
has() { dump; grep -q "text=\"[^\"]*$1" "$OUT/ui.xml"; }
hold_text() { dump; find_at text "$1" && adb shell input swipe $X $Y $X $Y 900; }
hold_desc() { dump; find_at content-desc "$1" && adb shell input swipe $X $Y $X $Y 900; }
go() { adb shell am start -n $PKG/.MainActivity --es app.everley.lifaos.extra.ROUTE "$1" >/dev/null; sleep "${2:-3}"; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }
act() { go "$2"; [ -n "$3" ] && { tap_text "$3" || echo "MISS $2 $3"; }; sleep "${4:-2}"; shot "$1"; }
up() { adb shell input swipe 540 "${1:-1700}" 540 "${2:-800}" 300; sleep 1; }
back() { adb shell input keyevent 4; sleep 1; }
scroll_tap() { for _ in $(seq 1 "${2:-24}"); do tap_text "$1" && return 0; adb shell input swipe 540 1800 540 800 300; sleep 1; done; echo "MISS scroll $1"; return 1; }
alive() { adb shell pidof $PKG >/dev/null || { echo "CRASH in $1"; adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 8; }; }
# 開機的 Lifa 對話框：點畫面上半部一頁一頁點掉；中間跳出「收下」的獎勵彈窗也一起收掉
# 還有人在說話：點最上面的空白處，不會碰到底下的按鈕
calm() { for _ in $(seq 1 "${1:-6}"); do adb shell input tap 540 140; sleep 0.6; done; }
# 把疊在上面的獎勵一張一張收下
take() { for _ in 1 2 3 4; do tap_text "收下" || break; sleep 2; done; }
hush() { for _ in $(seq 1 "${1:-14}"); do adb shell input tap 540 640; sleep 0.7; done; for _ in 1 2 3; do tap_text "收下" && sleep 2; done; }

# ───────── 升級路徑：一路從舊版裝上來，資料要留著 ─────────
upgrade() {
  if [ "$MODE" != last ] && [ "$MODE" != v131 ] && [ "$MODE" != v132 ] && [ "$MODE" != v133 ] && [ "$MODE" != v144 ] && [ "$MODE" != v150 ] && [ -f LifaOS-native-7.0.0.apk ]; then   # 資料庫版本 1
    adb install -r LifaOS-native-7.0.0.apk
    adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
    adb shell am start -n $PKG/.MainActivity; sleep 25; adb shell am force-stop $PKG
  fi
  if [ "$MODE" != new ] && [ "$MODE" != last ] && [ "$MODE" != v131 ] && [ "$MODE" != v132 ] && [ "$MODE" != v133 ] && [ "$MODE" != v144 ] && [ "$MODE" != v150 ] && [ -f LifaOS-native-10.0.0.apk ]; then   # 內容包第 8 版：打開夥伴頁記一次陪伴
    adb install -r LifaOS-native-10.0.0.apk
    adb shell am start -n $PKG/.MainActivity; sleep 30; hush 20
    go tulpa 6; shot 00_before_tulpa
    OK=0; for _ in 1 2 3 4 5 6 7 8 9 10; do if tap_text "記下來"; then OK=1; break; fi; adb shell input swipe 540 1600 540 1150 250; sleep 1; done
    echo "logged forcing in 10.0.0: $OK"; sleep 3; shot 00_before_tulpa_logged
    adb shell am force-stop $PKG
  fi
  if [ "$MODE" != new ] && [ "$MODE" != last ] && [ "$MODE" != v131 ] && [ "$MODE" != v132 ] && [ "$MODE" != v133 ] && [ "$MODE" != v144 ] && [ "$MODE" != v150 ] && [ -f LifaOS-native-10.1.0.apk ]; then   # 資料庫版本 3
    adb install -r LifaOS-native-10.1.0.apk
    adb shell am start -n $PKG/.MainActivity; sleep 25; hush 14
    go tulpa 5; shot 00_before101_tulpa; go wallet 4; shot 00_before101_wallet
    adb shell am force-stop $PKG
  fi
  if [ "$MODE" != last ] && [ "$MODE" != v131 ] && [ "$MODE" != v132 ] && [ "$MODE" != v133 ] && [ "$MODE" != v144 ] && [ "$MODE" != v150 ] && [ -f LifaOS-native-11.3.0.apk ]; then   # 資料庫版本 4：寫一則貼文，更新後要還在
    adb install -r LifaOS-native-11.3.0.apk
    adb shell am start -n $PKG/.MainActivity; sleep 25; hush 26
    go tea/compose/post 4; calm 10; tap_text "今天發生了什麼？也可以只寫一個字。"; sleep 1; adb shell input text "keepme"; sleep 1; adb shell input keyevent 4; sleep 1; tap_text "貼出去"; sleep 3
    has keepme && { W113=1; echo "11.3.0: post written"; }; shot 00_before113_tea
    go wallet 4; shot 00_before113_wallet
    adb shell am force-stop $PKG
  fi
  if [ "$MODE" != last ] && [ "$MODE" != v131 ] && [ "$MODE" != v132 ] && [ "$MODE" != v133 ] && [ "$MODE" != v144 ] && [ "$MODE" != v150 ] && [ -f LifaOS-native-12.1.0.apk ]; then   # 再寫一則，更新後兩則都要在
    adb install -r LifaOS-native-12.1.0.apk
    adb shell am start -n $PKG/.MainActivity; sleep 25; hush 20
    go tea/compose/post 4; calm 10; tap_text "今天發生了什麼？也可以只寫一個字。"; sleep 1; adb shell input text "stayme"; sleep 1; adb shell input keyevent 4; sleep 1; tap_text "貼出去"; sleep 3
    has stayme && { W121=1; echo "12.1.0: post written"; }; shot 00_before121_tea
    adb shell am force-stop $PKG
  fi
  if [ "$MODE" != v132 ] && [ "$MODE" != v133 ] && [ "$MODE" != v144 ] && [ "$MODE" != v150 ] && [ -f LifaOS-native-12.3.0.apk ]; then   # 上一版：還有「另一個艾洛」的那一版。貼幾則有他留言的，更新後那些要不見、我的要留著
    adb install -r LifaOS-native-12.3.0.apk
    adb shell am start -n $PKG/.MainActivity; sleep 25; hush 24
    if [ -z "$W121" ]; then
      go tea/compose/post 4; calm 10; tap_text "今天發生了什麼？也可以只寫一個字。"; sleep 1; adb shell input text "stayme"; sleep 1; adb shell input keyevent 4; sleep 1; tap_text "貼出去"; sleep 3
      has stayme && { W121=1; echo "12.3.0: post written"; }
    fi
    go tea/feed+drafts 4; calm 6; for _ in 1 2 3; do tap_text "貼出去"; sleep 3; done; shot 00_before123_tea
    go tea/chat 3; tap_text "說點什麼"; sleep 1; adb shell input text "keepchat"; sleep 1; tap_desc "送出"; sleep 3; shot 00_before123_chat; back; back
    go passport 3; shot 00_before123_me; go oc 3; shot 00_before123_oc; db13 before
    adb shell am force-stop $PKG
  fi
  if [ "$MODE" != v132 ] && [ "$MODE" != v133 ] && [ "$MODE" != v144 ] && [ "$MODE" != v150 ] && [ -f LifaOS-native-13.0.0.apk ]; then   # 資料庫版本 5
    adb install -r LifaOS-native-13.0.0.apk; adb shell am start -n $PKG/.MainActivity; sleep 25; hush 14; shot 00_before130_home; go override 3; shot 00_before130_override; go home 2; [ "$MODE" = v131 ] && db131 before
    adb shell am force-stop $PKG
  fi
  if [ "$MODE" = v133 ] && [ -f LifaOS-native-13.2.0.apk ]; then   # 13.3 從 13.2 裝上來
    adb install -r LifaOS-native-13.2.0.apk; adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true; adb shell am start -n $PKG/.MainActivity; sleep 25; hush 24; shot 00_before132_home; adb shell am force-stop $PKG
  fi
  if [ "$MODE" = v144 ] && [ -f LifaOS-native-13.3.0.apk ]; then   # 14.4 從 13.3 裝上來：先寫一則貼文、存一張單字卡
    adb install -r LifaOS-native-13.3.0.apk; adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true; adb shell am start -n $PKG/.MainActivity; sleep 25; hush 24; shot 00_before133_home
    go tea/compose/post 4; calm 10; tap_text "今天發生了什麼？也可以只寫一個字。"; sleep 1; adb shell input text "stayme"; sleep 1; adb shell input keyevent 4; sleep 1; tap_text "貼出去"; sleep 3; has stayme && { W121=1; echo "13.3.0: post written"; }
    go tarot 4; shot 00_before133_tarot; go books 3; shot 00_before133_books; adb shell am force-stop $PKG
  fi
  if [ "$MODE" = v150 ] && [ -f LifaOS-native-14.4.3.apk ]; then   # 15 從 14.4.3 裝上來：貼文、單字卡、筆記本都要在
    adb install -r LifaOS-native-14.4.3.apk; adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true; adb shell am start -n $PKG/.MainActivity; sleep 25; hush 24; shot 00_before144_home
    go tea/compose/post 4; calm 10; tap_text "今天發生了什麼？也可以只寫一個字。"; sleep 1; adb shell input text "stayme"; sleep 1; adb shell input keyevent 4; sleep 1; tap_text "貼出去"; sleep 3; has stayme && { W121=1; echo "14.4.3: post ok"; }
    go vocab 4; tap_text "放十個進來"; sleep 3; shot 00_before144_vocab; go notes 3; shot 00_before144_notes; adb shell am force-stop $PKG
  fi
  if [ "$MODE" = v132 ] && [ -f LifaOS-native-13.1.0.apk ]; then   # 13.2 只從上一版裝上來
    adb install -r LifaOS-native-13.1.0.apk; adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true; adb shell am start -n $PKG/.MainActivity; sleep 25; hush 24; shot 00_before131_home; adb shell am force-stop $PKG
  fi
}

boot() {
  adb install -r LifaOS-native.apk
  adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
  adb logcat -c
  adb shell am start -n $PKG/.MainActivity; sleep 25; shot 00_onboarding
  sleep 3; shot 00_dialogue; hush 14; for _ in 1 2 3 4 5 6; do adb shell input tap 540 640; sleep 0.8; done
  shot 01_home; adb shell input swipe 540 1800 540 600 300; sleep 2; shot 02_home_scrolled
  go tea 4; calm 6; if [ -z "$W121" ]; then echo "KEEP 12.1 post: not written"; elif has stayme || { sleep 3; has stayme; } || { for _ in 1 2 3 4 5 6 7 8; do up 1700 900; has stayme && break; done; has stayme; }; then echo "KEEP 12.1 post: ok"; else echo "KEEP 12.1 post: not on the first screens"; fi
  if [ -z "$W113" ]; then echo "KEEP 11.3 post: not written"; else for _ in 1 2 3 4 5; do has keepme && break; up 1700 700; done; if has keepme; then echo "KEEP 11.3 post: ok"; else echo "KEEP 11.3 post: LOST"; fi; fi; shot 03_kept_post
  go wallet 3; shot 03_kept_wallet
}

# 每個 App 打開、往下捲，各拍一張
apps() {
  i=$1; shift
  for r in "$@"; do
    go "$r" 4; shot "${i}_$r"; adb shell input swipe 540 1900 540 900 300; sleep 2; shot "${i}_${r}_b"
    alive "opening $r"; i=$((i+1))
  done
}

part9() {
  act 70_fate guild "突發奇遇" 2; tap_text "現在放一顆氣球"; sleep 3; shot 70_fate_b
  act 71_pass_fest pass "慶典" 2
  act 72_garden garden "空地" 3; tap_text "幸運草　新" || echo "MISS seed"; sleep 3; shot 72_garden_planted; tap_text "收下"; sleep 2; tap_text "澆水"; sleep 2; shot 72_garden_watered
  act 73_room_edit room "開始佈置" 2; adb shell input swipe 330 1050 560 1150 600; sleep 2; shot 73_room_dragged
  act 74_omikuji fortune "抽今日籤" 2; sleep 1; shot 74_omikuji_b; tap_text "收下籤詩（+10 鈴錢）" || adb shell input tap 540 300; sleep 1
  go gacha; tap_text "免費抽 1 次" || { up; tap_text "免費抽 1 次" || echo "MISS gacha free"; }; sleep 4; shot 75_gacha_b; tap_text "收下"; sleep 2; shot 75_gacha_c; tap_text "收下"; sleep 1
  act 76_week calendar "週" 2; act 77_day calendar "日" 2; act 78_mail mailbox "好感度" 2
  for t in 圖表 接案; do go wallet; for _ in 1 2 3; do tap_text "$t" && break; up 1600 1000; done; sleep 2; shot "79_wallet_$t"; done
  act 81_craft_log craft "合成紀錄" 2; go skills; up; tap_text "繪藝鍛造" || echo "MISS skill"; sleep 2; shot 82_skill
  act 83_chron chronicle "翻開本週的冒險紀" 3
  alive "9.0 interactions"
  go tulpa; up 1700 1000; shot 84_rainne_mid; up 1800 500; up 1800 500; shot 84_rainne_cards
  go tulpa; tap_text "新增"; sleep 2; shot 84_tulpa_add; back
  go mailbox; tap_text "好感度"; sleep 2; up 1800 700; shot 85_mail_folk; up 1800 700; shot 85_mail_folk2
  go oc; shot 86_oc
}

part11() {
  go tea; sleep 3; shot 100_tea_feed
  go tea/feed+drafts; sleep 2; shot 101_drafts; tap_text "貼出去" || echo "MISS approve"; sleep 3; tap_text "貼出去"; sleep 3; tap_text "貼出去"; sleep 3; shot 101_drafts_b
  tap_text "改一下"; sleep 2; shot 101_drafts_edit; back
  go tea; sleep 2; shot 102_feed; up; sleep 1; shot 102_feed_b
  go tea/compose/post; sleep 2; shot 103_compose; tap_text "插畫" || echo "MISS art"; sleep 3; shot 103_compose_art; adb shell input tap 220 1500; sleep 3; shot 103_compose_pic; up 1700 1000; shot 103_compose_more
  go tea/compose/post; sleep 1; tap_text "今天發生了什麼？也可以只寫一個字。" || echo "MISS field"; sleep 1; adb shell input text "tea"; sleep 1; shot 104_word; back; tap_text "貼出去" || echo "MISS post"; sleep 3; shot 104_posted
  up 1700 1000; shot 104_posted_b; tap_text "讓她說" || echo "MISS let her"; sleep 2; shot 104_said
  go tea/chat; sleep 2; shot 105_chat; tap_text "說點什麼" || echo "MISS chat field"; sleep 1; adb shell input text "hello"; sleep 1; tap_desc "送出" || echo "MISS send"; sleep 3; shot 105_chat_reply; back
  for r in her me explore saved notif forms voices book set; do go "tea/$r"; sleep 1; shot "106_tea_$r"; done
  go tea/together; sleep 1; shot 107_together; tap_text "坐下來" || echo "MISS sit"; sleep 4; shot 107_sitting; tap_text "先到這裡"; sleep 2; shot 107_finish; tap_text "貼在牆上"; sleep 3; shot 107_wall
  go tea/compose/story; sleep 1; shot 108_story_compose; tap_text "投票"; sleep 1; shot 108_story_poll; tap_text "貼出去"; sleep 3; go tea/story/me; sleep 2; shot 108_story_view
  go passport; sleep 1; shot 110_me; up; shot 110_me_b
  go passport/avatar; sleep 2; shot 111_avatar; back
  go passport/card; sleep 2; shot 112_card; tap_text "給別人看"; sleep 1; shot 112_card_pub; back
  go home; calm 12; take; for _ in 1 2 3; do up 1700 1100; tap_desc "搜尋" && break; done; sleep 2; shot 113_search; adb shell input text "tarot"; sleep 2; shot 113_search_b; back; back; go home 2
  go vault; calm 12; take; tap_text "想買的東西，先放進來" || echo "MISS slow"; sleep 2; shot 115_slow; back
  go weekly; up 1700 700; shot 116_weekly_b; for _ in 1 2 3; do tap_text "排成一頁給醫師" && break; up 1700 900; done; sleep 2; shot 116_doctor; back
  go boat; for _ in 1 2 3; do tap_text "上船，坐十五分鐘" && break; up 1600 1200; done; sleep 4; go boat; shot 117_boat
  alive "11 interactions"
  go practice; shot 120_practice; adb shell input swipe 300 1400 700 1700 400; adb shell input swipe 320 1500 720 1460 400; adb shell input swipe 420 1360 460 1680 400; sleep 1; shot 120_practice_drawn; tap_text "畫好了" || echo "MISS practice done"; sleep 2; shot 120_practice_done
  go art; shot 121_art; tap_text "放一張作品進來" || echo "MISS art add"; sleep 2; shot 121_art_add; back
  go batch; shot 122_batch; tap_text "開新的一批" || echo "MISS batch"; sleep 2; shot 122_batch_new; back
  for t in price say post folio abroad; do go "desk/$t"; shot "123_desk_$t"; up; shot "123_desk_${t}_b"; done
  go bounty; tap_text "揭榜" || { up 1700 1000; tap_text "揭榜" || echo "MISS take"; }; sleep 3; tap_text "收下"; sleep 1; shot 125_bounty
  go tea/compose/post; tap_text "手寫" || echo "MISS doodle"; sleep 2; shot 126_doodle; back; adb shell input swipe 800 1539 200 1539 300; sleep 1; tap_text "從生活裡拿" || echo "MISS bring"; sleep 2; shot 126_bring; back
  alive "11.3 interactions"
}

# 12.0 雪夜茶會、12.1 日常與學習
part12() {
  go dex; shot 130_dex; go dex/bird; shot 130_dex_bird; up; for _ in 1 2 3; do tap_text "我看到了" && break; up 1700 1100; done; sleep 3; shot 130_dex_seen; tap_text "收下"; sleep 1
  for t in stickers events items; do go "dex/$t"; shot "131_dex_$t"; up; shot "131_dex_${t}_b"; done
  go school; shot 132_school; up 1700 900; shot 132_school_b; adb shell input tap 540 1420; sleep 2; shot 132_school_room; back
  go boss; up; shot 133_boss; for _ in 1 2 3; do tap_text "折一小角" && break; up 1700 1100; done; sleep 2; shot 133_boss_fold; tap_text "換我站前面"; sleep 2; shot 133_boss_guard
  for t in 牆面 窗外 想要; do go room; for _ in 1 2; do tap_text "$t" && break; up 1600 1100; done; sleep 2; shot "134_room_$t"; done
  act 135_pass_rest pass "休息" 2; up; shot 135_pass_rest_b
  for t in today cards feed; do go "pets/$t"; shot "136_pets_$t"; done; go pets/cards; tap_text "加一隻" || echo "MISS add pet"; sleep 2; shot 136_pet_new; back
  for t in cards oc talk; do go "vocab/$t"; shot "137_vocab_$t"; up; shot "137_vocab_${t}_b"; done
  for t in spread spell; do go "tarot/$t"; shot "138_tarot_$t"; up; shot "138_tarot_${t}_b"; done
  act 139_shift_notes shifting "筆記" 2; go crystals; shot 139_solar
  for t in clean water route move heat; do go "body/$t"; shot "140_body_$t"; up; shot "140_body_${t}_b"; done
  for t in today clothes sets mirror; do go "closet/$t"; shot "141_closet_$t"; done; go closet/clothes; scroll_tap "放一件衣服進來" 2; sleep 2; shot 141_closet_new; back
  for t in corner repair home box duo; do go "house/$t"; shot "142_house_$t"; up; shot "142_house_${t}_b"; done
  for t in battery later away friends; do go "people/$t"; shot "143_people_$t"; up; shot "143_people_${t}_b"; done
  for t in evidence sats dreamhome; do go "$t"; shot "144_$t"; up; shot "144_${t}_b"; done
  go evidence; tap_text "收一件" || echo "MISS evidence"; sleep 2; shot 144_evidence_new; back
  alive "12 interactions"
}

top() { for _ in 1 2 3; do adb shell input swipe 540 700 540 2000 200; done; sleep 1; }
A() { adb shell input gamepad keyevent KEYCODE_BUTTON_A; sleep "${1:-2}"; }
dpad() { for k in "$@"; do adb shell input keyevent KEYCODE_DPAD_$k; sleep 0.6; done; }
# 手把：方向鍵移動焦點，A 確認，B 返回，Y 工具輪，R 換分頁
pad() {
  go home 3; calm 6; take; dpad DOWN DOWN DOWN RIGHT; sleep 1; shot 155_pad_focus
  # 工具輪自己接方向鍵；關掉之後，框要回到剛剛那一格
  adb shell input gamepad keyevent KEYCODE_BUTTON_Y; sleep 2; shot 155_pad_ring; dpad RIGHT RIGHT; shot 155_pad_ring_turn; adb shell input gamepad keyevent KEYCODE_BUTTON_B; sleep 2; shot 155_pad_back
  adb shell input gamepad keyevent KEYCODE_BUTTON_B; sleep 2; FOCUS=$(adb shell dumpsys window 2>/dev/null | grep mCurrentFocus || true); case "$FOCUS" in *"$PKG"*) echo "PAD B on home: stays";; *) echo "PAD B on home: LEFT THE APP ($FOCUS)";; esac
  # 有人說話的時候：A 是下一句，上下選、A 決定，框不會跑到後面
  go sanctuary 3; calm 8; tap_text "鬱期" || echo "MISS mood pad"; sleep 1; A 1; A 1; A 1; dpad DOWN; shot 155_pad_talk; A 2; shot 155_pad_talk_done; calm 4; take
  # 按住 A 叫出快速選單
  go guild 3; dpad DOWN DOWN DOWN; adb shell input gamepad keyevent --longpress KEYCODE_BUTTON_A; sleep 2; shot 155_pad_menu; dpad DOWN; shot 155_pad_menu_b; adb shell input gamepad keyevent KEYCODE_BUTTON_B; sleep 2
  adb shell input gamepad keyevent KEYCODE_BUTTON_R1; sleep 2; shot 155_pad_next; dpad DOWN DOWN DOWN DOWN; shot 155_pad_guild; A; shot 155_pad_a
  alive "pad"
}

# 12.2：長按選單、資料夾、橫放、手把、桌面小工具
part122() {
  go home 3; calm 14; take; go guild; calm 4; take; dump; find_at text "今天三件"; adb shell input swipe 540 1500 540 1500 900; sleep 2; shot 150_quick_card; tap_text "等一下提醒我" || echo "MISS quick remind"; sleep 2; shot 150_quick_remind; tap_text "10 分鐘後" || echo "MISS 10min"; sleep 2; shot 150_quick_done
  go remind; shot 150_remind_once
  echo "ALARM: $(adb shell dumpsys alarm | grep -A4 'lifaos/.worker.RemindReceiver' | grep -m1 -oE 'window=[^ ]*|exactAllowReason=[^ ]*' | tr '\n' ' ')"
  # 上船之後離開，十五分鐘後要自己通知
  go boat 3; for _ in 1 2 3; do tap_text "上船，坐十五分鐘" && break; up 1600 1200; done; sleep 2; shot 150_boat_on
  go guild; hold_text "計時器" || echo "MISS hold tab"; sleep 2; shot 151_tab_menu; tap_text "放進首頁的資料夾" || echo "MISS folder pick"; sleep 2; shot 151_folder_pick; tap_text "開一個新的"; sleep 2
  go home; for _ in 1 2 3; do up 1700 1100; tap_desc "整理 App" && break; done; sleep 2; shot 152_arrange; tap_text "資料夾"; sleep 2; shot 152_folders; tap_text "新的資料夾"; sleep 2; shot 152_folder_new; back; back
  go home 2; up 1700 900; shot 153_home_folder; for _ in 1 2; do tap_desc "資料夾 計時器" && break; up 1700 1200; done; sleep 2; shot 153_folder_open; back
  go home 2; OK=; for _ in 1 2 3 4; do hold_desc "冒險：任務、計時、委託與 Boss" && { OK=1; break; }; up 1700 1200; done; [ -n "$OK" ] || echo "MISS hub hold"; sleep 2; shot 154_hub_menu; back
  pad
  # 橫放：左右分欄
  adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 4
  go home 4; shot 156_wide_home; for r in guild tea room wallet dex settings; do go "$r" 4; shot "156_wide_$r"; done; alive "landscape"
  adb shell settings put system user_rotation 0; sleep 4; go home 3; shot 156_portrait_again
  alive "12.2 interactions"
}

# 看大圖：貼一張有圖的，點進貼文，再點一下看整張
viewer() {
  go tea/compose/post 3; calm 3; tap_text "插畫" || echo "MISS art pick"; sleep 3; adb shell input tap 220 1500; sleep 3; tap_text "貼出去" || echo "MISS post with art"; sleep 4; shot 178_pic_feed
  adb shell input tap 540 1400; sleep 3; shot 178_pic_post; adb shell input tap 540 1000; sleep 3; shot 178_pic_view; dump; find_at content-desc "關掉" && echo "VIEWER: opens" || echo "VIEWER: MISS"; back; shot 178_pic_back; alive "viewer"
}

# 12.3 點子庫：霖蘅的角落、創作工具箱、日常
part123() {
  calm 4; take
  viewer
  go tea/corner 4; shot 160_corner; for r in desk brew notes closet book night box call; do go "tea/corner/$r" 3; shot "160_corner_$r"; done
  go tea/corner/desk 3; adb shell input tap 540 900; sleep 2; shot 160_desk_say
  go tea/corner/brew 3; for _ in 1 2; do tap_text "開始，三分鐘" && break; up 1700 1100; done; sleep 6; shot 160_brew_run; back
  go tea/corner/book 3; tap_text "《貨幣制度概論》" || adb shell input tap 540 700; sleep 2; shot 160_book_open; back
  go tea/corner/night 3; adb shell input tap 540 700; sleep 9; shot 160_night_read; back
  go tea/corner/box 3; adb shell input tap 540 700; sleep 3; shot 160_box_play; adb shell input tap 540 700; sleep 1
  go tea/corner/call/night 4; shot 160_call_ring; tap_text "接起來"; tap_desc "接起來"; sleep 5; shot 160_call_in; back; go tea/her 2; up; shot 160_her_page
  alive "corner"
  for r in color comic novel album; do go "kit/$r" 3; shot "161_kit_$r"; up; shot "161_kit_${r}_b"; done
  go kit/color 3; tap_text "抽一組顏色" || { up 1700 1300; tap_text "抽一組顏色" || echo "MISS draw colour"; }; sleep 2; shot 161_color_draw; scroll_tap "收起來" 4; sleep 3; take; up; shot 161_color_saved
  go kit/comic 3; tap_text "開一張新的" || echo "MISS comic"; sleep 2; shot 161_comic_new; tap_text "第一格先交代在哪裡"; sleep 2; shot 161_comic_cell; back; back
  go kit/novel 3; tap_text "開第一篇" || echo "MISS novel"; sleep 2; tap_text "名字"; adb shell input text "story"; sleep 1; back; for _ in 1 2; do tap_text "收好" && break; up 1700 1100; done; sleep 2; tap_text "寫了一段" || echo "MISS paragraph"; sleep 2; shot 161_novel_step; take
  alive "kit"
  go oc/map 3; shot 162_oc_map; tap_desc "Sylvie Winters" || echo "MISS oc one"; sleep 1; shot 162_oc_pick; tap_text "Arlo Wintergreen" || { up 1700 1300; tap_text "Arlo Wintergreen" || echo "MISS oc two"; }; sleep 2; shot 162_oc_tie; tap_text "欠一杯茶" || true; sleep 1; for _ in 1 2; do tap_text "連起來" && break; up 1700 1300; done; sleep 2; shot 162_oc_tied; up 1700 1100; shot 162_oc_map_b
  go oc/species 3; for _ in 1 2 3; do tap_text "護照和公開規則" && break; up 1700 1100; done; sleep 3; shot 162_pass; up; shot 162_pass_b; up; shot 162_pass_c; back
  alive "oc"
  go inbox 3; tap_text "腦袋裡的一件事" || echo "MISS inbox field"; sleep 1; adb shell input text "buytape"; sleep 1; back; tap_text "丟進來" || echo "MISS drop"; sleep 2; shot 163_inbox
  adb shell am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT "shareme" -n $PKG/.DropInActivity >/dev/null; sleep 4; go inbox 3; if has shareme; then echo "SHARE in: ok"; else echo "SHARE in: MISS"; fi; shot 163_shared
  tap_text "來分類" || echo "MISS sort"; sleep 2; shot 163_sort; tap_text "提醒"; sleep 2; shot 163_sort_when; tap_text "一小時後"; sleep 2; shot 163_sort_b; tap_text "任務"; sleep 2; shot 163_sort_done; take
  go remind 2; shot 163_remind
  go food 3; shot 164_food; for _ in 1 2 3; do dump; n=$(grep -o 'text="抽三個"' "$OUT/ui.xml" | wc -l); [ "$n" -gt 1 ] && break; up 1700 1300; done; find_last text "抽三個" && adb shell input tap $X $Y; sleep 3; shot 164_food_three; up 1700 900; shot 164_food_three_b; tap_text "吃這個" || echo "MISS eat"; sleep 2; go food 2; shot 164_food_now
  go food/fridge 3; for t in 蛋 泡麵 白飯; do tap_text "$t" || echo "MISS fridge $t"; sleep 1; done; shot 164_fridge; up; shot 164_fridge_b; go food/menu 2; shot 164_menu
  alive "food"
  go outing 3; shot 165_outing; up; shot 165_outing_b; go outing/stay 3; shot 165_stay; up 1700 700
  for t in 換一個乾淨的枕頭套 桌面清出一本書的大小 關大燈，只留一盞小的 手機轉靜音，放遠一點 放一首慢的歌; do tap_text "$t"; sleep 1; done; shot 165_stay_pick; scroll_tap "辦理入住" 4; sleep 3; shot 165_stay_in; take; go outing/stay 2; shot 165_stay_card
  go sats 2; shot 166_sats; go sats/lamp 3; shot 166_lamp; tap_text "開燈，去睡" || { up 1700 1200; tap_text "開燈，去睡" || echo "MISS lamp"; }; sleep 5; shot 166_lamp_stage; sleep 16; shot 166_lamp_dim; adb shell input tap 540 1200; sleep 1; back; sleep 1; go sats/lamp 2; shot 166_lamp_on; up; shot 166_lamp_book
  go wallet 3; for _ in 1 2 3; do has "先拍，金額晚點補" && break; up 1700 1000; done; shot 167_receipt
  # 相機：打得開、按返回回得來就好
  tap_text "拍一張" || echo "MISS camera"; sleep 7; shot 171_camera; back; sleep 2; back; go wallet 3; shot 171_camera_back; alive "camera"
  go passport/stamps 2; shot 168_stamps; go home 2; shot 168_home_notes
  alive "12.3 interactions"
}

# 桌面小工具：從設定放到桌面，再看桌面長什麼樣子
widgets() {
  k=1
  for t in 霖蘅 今天三件 毛孩清單 快速鍵; do
    go settings 2; scroll_tap "$t" 9; sleep 4; shot "170_pin_$k"
    for b in "Add to home screen" "Add automatically" "Add" "ADD AUTOMATICALLY"; do tap_text "$b" && break; done; sleep 3; k=$((k+1))
  done
  adb shell input keyevent KEYCODE_HOME; sleep 4; shot 170_launcher
  for i in b c d; do adb shell input swipe 900 1200 200 1200 300; sleep 2; shot "170_launcher_$i"; done
  for i in e f; do adb shell input swipe 200 1200 900 1200 300; sleep 2; shot "170_launcher_$i"; done
  go home 3; alive "widgets"
}

# 每天自動備份到資料夾：用系統的畫面選一個資料夾，看檔案有沒有真的進去
folder() {
  for d in LifaTest Documents/LifaTest Download/LifaTest; do adb shell mkdir -p "/sdcard/$d"; done
  go settings 3; scroll_tap "選資料夾" 14 || return 0; sleep 6; shot 173_folder_pick
  for _ in 1 2 3; do tap_text "LifaTest" && break; tap_text "Documents" || { tap_desc "Show roots"; sleep 2; tap_text "sdk_gphone64_x86_64" || tap_text "Android SDK built for x86_64" || true; }; sleep 3; done
  sleep 3; shot 173_folder_in; tap_text "USE THIS FOLDER" || tap_text "Use this folder" || echo "MISS use folder"; sleep 3; tap_text "ALLOW" || tap_text "Allow" || echo "MISS allow"; sleep 14; shot 173_folder_done
  ZIPS=$(adb shell "ls -la /sdcard/LifaTest /sdcard/Documents/LifaTest /sdcard/Download/LifaTest 2>/dev/null" | grep -c "\.zip"); echo "FOLDER backup files: $ZIPS"
  adb shell "ls -la /sdcard/LifaTest /sdcard/Documents/LifaTest /sdcard/Download/LifaTest 2>/dev/null" | grep "\.zip"
}
# 系統的選檔案畫面：找到名字就點，找不到就從側邊欄進下載資料夾
pick_file() {
  sleep 5; for _ in 1 2 3; do dump; find_at text "$1" && { adb shell input tap $X $Y; sleep 4; return 0; }; tap_desc "Show roots"; sleep 2; tap_text "${2:-Downloads}"; sleep 3; tap_text "LifaTest" && sleep 3; done; echo "MISS file $1"; return 1
}
# 帶舊貼文進來：選一個別的社群匯出的檔案，日期和作者要照原本的
intake() {
  printf '%s' '{"ocs":[{"id":"a1","name":"霖蘅"},{"id":"a2","name":"Arlo"}],"posts":[{"ocId":"a1","content":"bringme #tea","createdAt":"2025-12-01T03:00:00.000Z"},{"ocId":"a2","content":"notme","createdAt":"2025-12-02T03:00:00.000Z"}]}' > intake.json
  adb push intake.json /sdcard/Download/ocircle-test.json >/dev/null
  go tea/import 3; shot 175_import; tap_text "選檔案" || echo "MISS choose file"; pick_file "ocircle-test.json"; sleep 3; shot 175_import_found; tap_text "收進 1 則" || echo "MISS bring"; sleep 5; shot 175_import_done
  for _ in 1 2 3; do has bringme && break; up 1700 900; done; if has bringme; then echo "IMPORT posts: ok"; else echo "IMPORT posts: LOST"; fi; alive "intake"
}
# 清空之後，用剛剛那份備份還原，貼文要回來
restore() {
  [ "${ZIPS:-0}" -gt 0 ] || { echo "RESTORE: skipped, no backup file"; return 0; }
  go settings 3; scroll_tap "匯入" 14 || return 0; sleep 6; shot 174_import_pick
  pick_file 'LifaOS-[^"]*zip' "sdk_gphone64_x86_64" || pick_file 'LifaOS-[^"]*zip' "Documents"
  sleep 15; shot 174_import_done; go tea 4; calm 6; shot 174_after_import; db131 restored; kept RESTORE; go home 3; shot 174_after_import_home; alive "restore"
}

# 字級放到最大的時候，按鈕和標題還放不放得下
bigtext() {
  adb shell settings put system font_scale 1.3; sleep 3
  for r in home guild food inbox outing/stay tea tea/corner tea/her kit/color oc/map wallet sats/lamp remind desk/price; do go "$r" 4; shot "177_big_${r//\//_}"; done
  adb shell settings put system font_scale 1.0; sleep 2; go home 3; alive "big text"
}

# 小手機（360×640）：東西會不會超出畫面、按鈕按不按得到
small() {
  adb shell wm size 720x1280; adb shell wm density 320; sleep 5
  for r in home guild food inbox tea tea/compose/post tea/corner/brew tea/corner/box tea/her kit/color kit/comic oc/map wallet sats/lamp safety boat practice; do go "$r" 4; shot "179_small_${r//\//_}"; done
  go tea/compose/post 3; tap_text "手寫" && { sleep 2; shot 179_small_doodle; back; }
  go kit/comic 3; tap_text "開一張新的" && { sleep 2; tap_text "第一格先交代在哪裡"; sleep 2; shot 179_small_comic_cell; back; back; }
  adb shell wm size reset; adb shell wm density reset; sleep 4; go home 3; alive "small screen"
}

# 十分鐘後的提醒、十五分鐘的小船，這時候都應該自己響過了（還沒動過時鐘）
rang() { echo "RANG:"; adb shell dumpsys notification --noredact | grep -oE 'android.title=String \([^)]*\)' | sort | uniq -c; adb shell cmd statusbar expand-notifications; sleep 2; shot 176_rang; adb shell cmd statusbar collapse; sleep 1; }

# 把時間往後調七小時：小燈真的會長蘑菇，日子也真的會換
night() {
  go sats/lamp 3; for _ in 1 2; do tap_text "開燈，去睡" && break; up 1700 1200; done; sleep 3; back; sleep 1; adb shell input keyevent KEYCODE_HOME; sleep 2
  adb root >/dev/null 2>&1; sleep 4; adb wait-for-device; adb shell settings put global auto_time 0
  echo "clock before: $(adb shell date)"; adb shell date "@$(( $(adb shell date +%s | tr -d '\r') + 25200 ))" >/dev/null 2>&1; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null 2>&1; echo "clock after: $(adb shell date)"
  sleep 3; shot 172_launcher_later; go home 5; shot 172_home_later; calm 8; take; go sats/lamp 3; shot 172_lamp_morning; for _ in 1 2; do tap_text "起床，收蘑菇" && break; up 1700 1200; done; sleep 3; shot 172_lamp_got; tap_text "早安"; sleep 2; take; shot 172_lamp_book
  up; shot 172_lamp_book_b; go guild 3; shot 172_guild_later; go tea 3; shot 172_tea_later; go home 2; shot 172_home_later_b
  alive "night"
}

wrap() {
  go guild; tap_text "蓋章" || adb shell input tap 375 1899; sleep 4; shot 90_stamp
  adb shell am start -a app.everley.lifaos.action.STARTER -p $PKG >/dev/null; sleep 6; shot 91_starter
  adb shell cmd statusbar expand-notifications; sleep 2; shot 92_notification; adb shell cmd statusbar collapse; sleep 1
  adb shell am start -a app.everley.lifaos.action.LOW_ENERGY -p $PKG >/dev/null; sleep 4; shot 93_low_energy
  go home; shot 94_home_after
  # 低電量首頁：按住三秒 → 倒數 → 兩分鐘；今天先這樣
  up 1700 1250; shot 118_one_thing; dump
  if find_at content-desc "按住三秒開始"; then adb shell input swipe $X $Y $X $Y 3500; shot 118_countdown; sleep 5; shot 118_two_min; adb shell input keyevent 4; else echo "MISS hold"; fi
  sleep 1; scroll_tap "今天先這樣" 3; sleep 4; shot 118_daydone; adb shell input tap 540 300; sleep 2; shot 118_after; tap_text "今天有電了"; sleep 2
  # 黃昏主題，確認新配色在深色也清楚
  go settings; tap_text "黃昏星空"; sleep 2; go home; sleep 1; shot 69_dusk_home; go guild; shot 69_dusk_guild; go shop; shot 69_dusk_shop; go tea; shot 69_dusk_tea; go settings; tap_text "島嶼晨光"; sleep 1
  # 冷啟動時間（三次）與啟動過程取樣
  for _ in 1 2 3; do adb shell am force-stop $PKG; sleep 2; adb shell am start -S -W -n $PKG/.MainActivity | grep -E "TotalTime|WaitTime"; sleep 8; done > "$OUT/coldstart.txt" 2>&1
  adb shell am force-stop $PKG; sleep 2
  adb shell am start -S -W --start-profiler /data/local/tmp/cold.trace --sampling 1000 -n $PKG/.MainActivity >/dev/null; sleep 9
  adb shell am profile stop $PKG; sleep 4; adb pull /data/local/tmp/cold.trace "$OUT/cold.trace" >/dev/null 2>&1 || true
  up 1700 900; sleep 1; shot 95_home_grid; up 1700 700; sleep 1; shot 96_home_more
  go sanctuary; hush 6; go sanctuary; tap_text "鬱期" || echo "MISS mood"; sleep 4; calm 6; shot 98_mood_ask; tap_text "維持現在" || tap_text "切到低電量"; sleep 2; calm 4; take
  if [ "$MODE" != old ]; then
    folder
    go home 2; calm 4; take; sleep 6; take; go settings; scroll_tap "清空紀錄重新開始"; sleep 2; if has "收下"; then take; scroll_tap "清空紀錄重新開始"; sleep 2; fi; shot 99_wipe_ask; tap_text "清空並重新開始" || echo "MISS wipe"; sleep 6; shot 99_wipe_done
    hush 3; go home; sleep 2; shot 99_wipe_home; go mailbox; shot 99_wipe_mail; go guild; shot 99_wipe_guild; go tea 3; if has stayme; then echo "WIPE: posts still there"; else echo "WIPE: posts cleared"; fi
    restore
  fi
}

# 全新安裝：沒有舊資料的手機，種子和四個內容包都要好好長出來
fresh() {
  adb uninstall $PKG >/dev/null; adb install LifaOS-native.apk; adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
  adb shell am start -n $PKG/.MainActivity; sleep 28; shot 180_fresh; hush 22; take; go home 3; calm 4; shot 180_fresh_home
  for r in guild tea food outing kit school dex; do go "$r" 4; shot "180_fresh_$r"; done; alive "fresh install"
  # 換幾個時區：看白天、傍晚、早上的風景，也順便看換時區會不會出事
  for z in America/Los_Angeles America/New_York Asia/Tokyo; do adb shell cmd alarm set-timezone $z; sleep 4; go home 5; calm 5; take; go home 3; shot "181_${z##*/}"; done; adb shell cmd alarm set-timezone Asia/Taipei; sleep 2; alive "time zones"
}

PAGES="guild timers bounty boss shop gacha vault pockets fortune craft bag expedition skills pass dex stamps titles vocab books \
  override shifting telekinesis tarot tulpa crystals oc calendar wallet pets affirm mailbox chronicle passport slipList \
  sanctuary moodHistory escape garden room genesis settings safety weekly remind boat help practice art batch desk"

# 舊手機：全新安裝，每一頁都打開一次，再做幾件會用到系統功能的事
aged() {
  adb install -r LifaOS-native.apk; adb logcat -c; adb shell am start -n $PKG/.MainActivity; sleep 35; shot 190_aged; hush 24; take; go home 3; shot 190_aged_home
  for r in $PAGES kit inbox food house people closet outing school body evidence sats dreamhome tea tea/her tea/me tea/chat tea/explore tea/voices tea/book tea/set tea/import tea/together tea/corner tea/corner/brew tea/corner/box tea/corner/call/night \
    kit/color kit/comic kit/novel kit/album oc/map oc/species sats/lamp desk/price desk/folio passport/avatar passport/card passport/stamps weekly dex/bird dex/stickers; do go "$r" 3; shot "191_${r//\//_}"; alive "old android: $r"; done
  # 舊系統要等畫面完全靜止才找得到字：低刺激模式會把動畫都停掉（設定頁第一屏，用座標點）
  go settings 3; adb shell input tap 890 1198; sleep 3; shot 192_calm; dump; grep -c "node" "$OUT/ui.xml" 2>/dev/null
  go tea/compose/post 3; tap_text "插畫" || echo "MISS art"; sleep 3; adb shell input tap 220 1500; sleep 3; tap_text "貼出去" || echo "MISS post"; sleep 4; shot 192_feed; adb shell input tap 540 1000; sleep 3; adb shell input tap 540 900; sleep 3; shot 192_view; back; back
  go tea/compose/post 3; tap_text "手寫" || echo "MISS doodle"; sleep 2; adb shell input swipe 300 900 700 1100 400; shot 192_doodle; back
  go guild 3; adb shell input swipe 540 1500 540 1500 900; sleep 2; shot 192_hold; tap_text "等一下提醒我" && { sleep 2; tap_text "10 分鐘後"; sleep 2; }; echo "ALARM: $(adb shell dumpsys alarm | grep -c 'lifaos/.worker.RemindReceiver')"
  go kit/color 3; tap_text "拍一張" && { sleep 6; shot 192_camera; back; sleep 2; back; }; go home 2; alive "old android camera"
  go settings 3; scroll_tap "選資料夾" 14 && { sleep 5; shot 192_folder; back; }; go home 2
  adb shell am start -a app.everley.lifaos.action.STARTER -p $PKG >/dev/null; sleep 6; shot 193_starter; adb shell cmd statusbar expand-notifications; sleep 2; shot 193_notification; adb shell cmd statusbar collapse
  adb shell input keyevent KEYCODE_HOME; sleep 2; adb shell am force-stop $PKG; adb shell am start -W -n $PKG/.MainActivity | grep -E "TotalTime"; sleep 5; go home 2; shot 194_again; alive "old android"
}

# ───────── 13.0：聲音、身份、返回、草稿、哪裡怪怪的 ─────────
snd() { adb logcat -d -s LifaSnd:D 2>/dev/null | grep -E "LifaSnd *:|LifaSnd:" ; }
# 從第 $1 行之後放了哪些聲音
since() { snd | tail -n "+$(( $1 + 1 ))" | sed -E 's/^.*LifaSnd *: *//' | sort | uniq -c | sort -rn | head -"${2:-12}" | sed 's/^/    /'; }
vol() { adb shell cmd media_session volume --stream 3 "$@" 2>&1 | grep -oE "volume is [0-9]+" | tail -1; }
sound13() {
  adb shell setprop log.tag.LifaSnd DEBUG
  adb shell cmd audio set-ringer-mode SILENT 2>&1 | head -2; vol --set 9 >/dev/null
  echo "RINGER: $(adb shell dumpsys audio | grep -m2 -iE 'ringer mode|mRingerMode' | tr '\n' ' ')  MEDIA: $(vol --get)"
  adb shell am force-stop $PKG; sleep 1; adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 14; calm 6; take
  N=$(snd | wc -l); go home 3; adb shell input swipe 540 1700 540 1000 300; sleep 1; go guild 4; tap_text "計時器"; sleep 2; back; sleep 3
  echo "SILENT PHONE, cues since open:"; since "$N"
  echo "LOOPS: $(snd | grep -oE 'loops .*' | tail -3 | tr '\n' '|')  MIX: $(snd | grep -oE 'mix .*' | tail -2 | tr '\n' '|')"
  # 系統那邊看到的：我們的播放器是不是 GAME、有沒有被靜音
  UID13=$(adb shell dumpsys package $PKG | grep -m1 -oE 'userId=[0-9]+' | grep -oE '[0-9]+'); adb shell dumpsys audio | grep -E "AudioPlaybackConfiguration" | grep "$UID13" | cut -c1-330 | sort -u | tail -6
  adb shell dumpsys media.audio_flinger > "$OUT/flinger.txt" 2>/dev/null
  go settings/sound 4; shot 210_sound; dump; find_at content-desc "音樂的音量" && { N=$(snd | wc -l); adb shell input swipe $((X - 150)) $Y $((X + 250)) $Y 500; sleep 2; echo "SLIDER music:"; since "$N" 6; shot 210_sound_slide; }
  find_at content-desc "點按的音量" && { N=$(snd | wc -l); adb shell input swipe $((X - 200)) $Y $((X + 200)) $Y 600; sleep 1; echo "SLIDER tap:"; since "$N" 9; }
  tap_text "玻璃" || echo "MISS tone glass"; sleep 3; shot 210_tone; N=$(snd | wc -l); tap_text "玻璃"; sleep 2; echo "TONE glass:"; since "$N" 4; tap_text "木琴"; sleep 2
  up 1700 900; shot 211_sound_voice; N=$(snd | wc -l); tap_text "小貓" || echo "MISS voice cat"; sleep 3; echo "VOICE cat:"; since "$N" 5; shot 211_voice_cat; tap_text "鈴鐺"; sleep 2
  up 1700 900; shot 212_sound_tunes; N=$(snd | wc -l); tap_text "晨光" || echo "MISS tune"; sleep 5; echo "TRIAL:"; since "$N" 4; shot 212_tune_trial; tap_text "晨光"; sleep 1
  up 1700 700; shot 213_sound_more; up 1700 700; shot 213_sound_all
  for t in 點按 做完 遊戲 生活 顯化 茶話 提醒; do scroll_tap "$t" 2 >/dev/null; sleep 1; done; shot 213_sound_all_open; up 1700 900; shot 213_sound_all_b
  # 媒體音量是 0：「聽不到？」要說得出原因，一按就修好
  vol --set 0 >/dev/null; go home 2; go settings/sound 3; tap_text "聽不到？" || echo "MISS cannot hear"; sleep 2; shot 214_check_zero; tap_text "幫我調到一半" || echo "MISS fix volume"; sleep 2; shot 214_check_fixed; echo "FIXED MEDIA: $(vol --get)"
  tap_text "放一聲聽聽" || true; sleep 1; shot 214_check_ask; tap_text "沒有" && { sleep 1; shot 214_check_no; }; tap_text "好了" || back; vol --set 9 >/dev/null
  # 關掉 App 喇叭再打開
  go home 2; tap_desc "關掉聲音，按住打開聲音設定" || echo "MISS speaker"; sleep 2; shot 215_speaker_off; go settings/sound 3; shot 215_sound_off; tap_text "打開" || echo "MISS speaker on"; sleep 2
  # 說話聲
  go tulpa 3; N=$(snd | wc -l); go tea/chat 4; tap_text "說點什麼"; sleep 1; adb shell input text "hi"; sleep 1; tap_desc "送出"; sleep 5; echo "CHAT:"; since "$N" 14; back; back
  alive "sound"
}
who13() {
  go home 3; calm 4; shot 220_home; go passport 3; shot 220_me; tap_text "艾洛" || echo "MISS arlo"; sleep 2; shot 220_me_arlo; up 1700 1100; shot 220_me_arlo_b; up 900 1700
  sleep 1; tap_text "平常也用艾洛" || { up 1500 1100; tap_text "平常也用艾洛"; } || echo "MISS app as arlo"; sleep 2; go home 3; shot 221_home_arlo; go passport 3; tap_text "Everley"; sleep 1; tap_text "平常也用Everley" || { up 1500 1100; tap_text "平常也用Everley"; } || echo "MISS app as everley"; sleep 2; go home 2; shot 221_home_everley
  tap_text "Everley" ; go passport/new 3; shot 222_new_ident; back; back; go home 2
  go tea 4; calm 4; shot 223_feed; for _ in 1 2 3 4 5; do dump; grep -q '你可以回的話' "$OUT/ui.xml" && break; up 1700 900; done; shot 223_mine; tap_text "換三句" || echo "MISS other three"; sleep 1; shot 223_mine_b
  # 第一句的位置：在「你可以回的話」下面一點
  dump; find_at text "　你可以回的話" && adb shell input tap $((X + 60)) $((Y + 110)); sleep 2; shot 223_mine_said
  go tea/compose/post 3; tap_text "艾洛" || echo "MISS chip"; sleep 2; shot 224_ident_sheet; tap_text "Everley" || echo "MISS pick everley"; sleep 2; shot 224_as_everley; tap_text "今天發生了什麼？也可以只寫一個字。"; sleep 1; adb shell input text "asever"; sleep 1; back; tap_text "貼出去"; sleep 4; shot 224_posted
  go tea/me 3; shot 225_me; tap_text "Everley" ; sleep 2; shot 225_me_sheet; tap_text "艾洛"; sleep 2; shot 225_me_arlo
  go tea/chat 3; shot 226_chat; back; go tea/set 3; shot 226_set; up 1700 900; shot 226_set_b; go oc 3; shot 227_oc; go oc/map 3; shot 227_oc_map; go boss 3; shot 228_boss; up 1700 1000; shot 228_boss_b
  go tea 3; for _ in 1 2 3 4; do up 1700 700; done; shot 229_feed_old; for _ in 1 2 3; do has keepchat && break; go tea/chat 3; done; if has keepchat; then echo "KEEP chat: ok"; else echo "KEEP chat: LOST"; fi; back
  alive "identity"
}
back13() {
  go home 2; go guild 3; go wallet 3; go skills 3; back; sleep 1; dump; if grep -q '記帳' "$OUT/ui.xml"; then echo "BACK 1: ok (wallet)"; else echo "BACK 1: MISS"; fi; shot 230_back1
  back; sleep 1; if has "今天三件"; then echo "BACK 2: ok (guild)"; else echo "BACK 2: MISS"; fi; shot 230_back2; back; sleep 1; shot 230_back3
  # 同一個 App 裡點連結，返回要回到原本那一頁
  go passport 3; scroll_tap "稱號" 5; sleep 2; shot 231_titles; back; sleep 1; shot 231_back; if has "茶話裡的我"; then echo "BACK in hub: ok, same place"; else echo "BACK in hub: MISS"; fi
  # 換分頁：捲到哪、打到一半的字都要在
  go guild 3; up 1700 700; shot 232_scroll_a; tap_text "計時器"; sleep 2; tap_text "任務"; sleep 2; shot 232_scroll_b
  go inbox 3; tap_text "腦袋裡的一件事"; sleep 1; adb shell input text "halfway"; sleep 1; back; go home 2; go inbox 3; if has halfway; then echo "DRAFT inbox: ok"; else echo "DRAFT inbox: LOST"; fi; shot 233_inbox_draft
  # 表單打到一半滑掉，再打開還在
  go remind 3; tap_text "新增" || echo "MISS new"; sleep 2; tap_text "名字"; adb shell input text "draftme"; sleep 1; back; sleep 1; shot 234_form; back; sleep 2; if has draftme; then echo "form still open"; back; sleep 2; fi
  tap_text "新增"; sleep 2; if has draftme; then echo "DRAFT form: ok"; else echo "DRAFT form: LOST"; fi; shot 234_form_again; tap_text "重新寫" || echo "MISS start over"; sleep 1; shot 234_form_clear; back; sleep 1
  # 寫到一半被系統收走
  go tea/compose/post 3; tap_text "今天發生了什麼？也可以只寫一個字。"; sleep 1; adb shell input text "killme"; sleep 2; adb shell input keyevent KEYCODE_HOME; sleep 2; adb shell am force-stop $PKG; go home 9; calm 5; go tea/compose/post 3; if has killme; then echo "DRAFT after kill: ok"; else echo "DRAFT after kill: LOST"; fi; shot 235_compose_draft; tap_text "重新寫"; sleep 1; back
  go home 3; calm 3; tap_text "穩穩的晴天" || tap_text "低電量休養雨天" || echo "MISS weather"; sleep 2; shot 236_energy; back
  alive "back and drafts"
}
wrong13() {
  go wallet 3; dump; find_at content-desc "返回" && X=$((X + 260)); echo "title at $X $Y"; adb shell input swipe "$X" "$Y" "$X" "$Y" 900; sleep 3; shot 240_wrong; if has "會一起附上"; then echo "WRONG sheet: ok"; else echo "WRONG sheet: MISS"; fi
  adb shell input swipe 400 900 700 1000 300; adb shell input swipe 400 960 700 1060 300; sleep 1; shot 240_wrong_painted; tap_text "傳出去" || echo "MISS send"; sleep 4; shot 240_wrong_share; back; sleep 1; tap_desc "關掉" || back
  # 真的讓它當一次：下次打開要問，紙條上要有頁名
  go wallet 3; adb shell am crash $PKG; sleep 4; adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 12; shot 241_after_crash; calm 3; for _ in 1 2 3 4; do tap_text "看一下" && break; adb shell input tap 540 640; sleep 1; done; sleep 2; shot 241_crash_note; if has "RemoteServiceException" || has "在哪一頁" || has "當掉的紙條"; then echo "CRASH NOTE: ok"; else echo "CRASH NOTE: MISS"; fi; tap_desc "關掉" || back
  adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 2; alive "wrong"
}
channels13() {
  echo "CHANNELS:"; adb shell dumpsys notification --noredact | grep -oE "NotificationChannel\{mId='lifa[^']*'.{0,40}mImportance=[0-9].{0,60}|NotificationChannel\{mId='lifa.*mSound=[^,]*" | sed -E "s/(mId='[^']*').*mImportance=([0-9]).*/\1 importance \2/; s/(mId='[^']*').*(mSound=[^,]*)/\1 \2/" | sort -u | head -40
}
# 直接看手機裡的資料：另一個艾洛收乾淨了沒、身份有沒有種好、更新前的備份在不在
db13() {
  adb root >/dev/null 2>&1; sleep 4; adb wait-for-device
  # 看複本，不直接打開 App 的檔案（免得留下 root 的暫存檔，App 反而打不開）
  adb shell "rm -rf /data/local/tmp/q; mkdir -p /data/local/tmp/q; cp /data/data/$PKG/databases/lifaos.db* /data/local/tmp/q/"
  local d=/data/local/tmp/q/lifaos.db
  q() { adb shell "sqlite3 $d \"$1\"" 2>&1 | tr '\n' ' '; }
  echo "DB $1: version $(q 'pragma user_version')"
  for t in mail_npcs:id mail_rules:npcId theater_lines:npcId mail_letters:npcId social_comments:author; do echo "  ${t%%:*} still by the other one: $(q "select count(*) from ${t%%:*} where ${t##*:}='np_arlo'")"; done
  echo "  identities: $(q "select id, title, data from records where kind='ident'")"
  echo "  now: $(q "select data from records where id='who_now'")"
  echo "  posts $(q 'select count(*) from social_posts'), comments $(q 'select count(*) from social_comments'), messages $(q 'select count(*) from social_messages'), quests $(q 'select count(*) from quests'), txs $(q 'select count(*) from transactions')"
  adb shell "ls -la /data/data/$PKG/files/*/snap-* /data/data/$PKG/files/snap-* 2>/dev/null" | awk '{print "  snapshot:", $5, $NF}'
}
part13() { db13 after; sound13; who13; back13; wrong13; channels13; }

# ───────── 13.1：覆寫重做、今天、一句話、復原、收合、工具輪 ─────────
q131() { adb shell "sqlite3 /data/local/tmp/q/lifaos.db \"$1\"" 2>&1 | tr '\n' ' '; }
db131() {
  adb root >/dev/null 2>&1; sleep 3; adb wait-for-device
  adb shell "rm -rf /data/local/tmp/q; mkdir -p /data/local/tmp/q; cp /data/data/$PKG/databases/lifaos.db* /data/local/tmp/q/"
  echo "DB131 $1: version $(q131 'pragma user_version'), overrides $(q131 'select count(*) from reality_overrides'), shop $(q131 'select count(*) from shop_items'), quests $(q131 'select count(*) from quests'), events $(q131 'select count(*) from calendar_events'), logs $(q131 'select count(*) from manifest_logs')"
  echo "  tidy: $(q131 "select data from records where id='tidy'")  todo: $(q131 "select title,state,data from records where kind='todo'")  combos: $(q131 "select title from records where kind='combo'")"
  echo "  kg left: $(q131 "select label from reality_overrides where unit='kg'")  txs: $(q131 'select title,amount from transactions')"
  mkdir -p "$OUT/db"; adb pull /data/local/tmp/q/lifaos.db "$OUT/db/$1.db" >/dev/null 2>&1; adb pull /data/local/tmp/q/lifaos.db-wal "$OUT/db/$1.db-wal" >/dev/null 2>&1
}
# 那則貼文還在不在，直接問資料庫；版面上它會被新的貼文推到很下面
kept() { local n; n=$(q131 "select count(*) from social_posts where text like '%stayme%'" | tr -dc 0-9); if [ "${n:-0}" -gt 0 ]; then echo "$1: ok, the post is there"; else echo "$1: LOST"; fi; }
press() { adb shell input swipe "$X" "$Y" "$X" "$Y" "${1:-3600}"; }
say() { go home 2; tap_text "記一下" || echo "MISS say"; sleep 2; adb shell input text "$1"; sleep 2; }
# 回到首頁最上面，把話聽完、獎勵收下
top() { go home 3; calm 5; take; calm 2; for _ in 1 2 3 4 5; do adb shell input swipe 540 700 540 1800 200; done; sleep 1; }
# 往下捲到看得見某個字為止
seek() { for _ in 1 2 3 4 5 6 7 8; do has "$1" && return 0; up 1700 1150; done; echo "MISS seek $1"; return 1; }
part131() {
  db131 after; kept "KEEP 12.1 post in the database"
  go home 4; calm 5; take; shot 300_home; up 1700 900; shot 300_home_b; up 1700 700; shot 300_home_c
  # 範例問一次
  top; seek "範例"; tap_text "挑一下" || echo "MISS samples"; sleep 2; shot 301_samples; back; seek "都收走"; tap_text "都收走" || echo "MISS drop samples"; sleep 2; shot 301_ask; tap_text "現在填" || echo "MISS fill"; sleep 2; shot 302_fill1; tap_text "早上那包"; tap_text "下一步"; sleep 1; shot 302_fill2; tap_text "明天"; tap_text "下一步"; sleep 1; tap_text "例如 6000"; adb shell input text "6000"; sleep 1; shot 302_fill3; back; tap_text "下一步"; sleep 1; shot 302_fill4; tap_text "填好了"; sleep 3; shot 302_filled
  # 心情一下、電量一下、睡眠一下
  top; for w in "昨晚睡了幾小時:7" "現在的心情:平穩" "今天有多少電:穩定"; do seek "${w%%:*}" || break; dump; find_last text "${w##*:}" && adb shell input tap $X $Y || echo "MISS feel $w"; sleep 2; done; shot 303_feel_done
  # 現實覆寫
  go override 4; calm 2; shot 310_override; dump; if find_at content-desc "按住寫進現實[^\"]*" || find_at content-desc "按住[^\"]*寫進現實[^\"]*"; then press 900; sleep 1; if has "寫進現實了"; then echo "ORB: too early"; else echo "ORB: short press does nothing"; fi; press 3700; shot 311_sealed; sleep 1; if has "寫進現實"; then echo "ORB: ok"; else echo "ORB: MISS"; fi; else echo "MISS orb"; grep -o 'content-desc="[^"]\{2,\}"' "$OUT/ui.xml" | head -20; fi
  sleep 3; take; shot 311_sealed_b; for _ in 1 2 3; do grep -q "放進今天" "$OUT/ui.xml" && break; up 1700 1300; dump; done; tap_desc "把「[^\"]*」放進今天" || echo "MISS act plus"; sleep 2; shot 312_act; sleep 6; take; tap_text "換三件"; sleep 1; shot 312_acts_b
  up 1700 800; shot 313_sets; tap_text "早上[^\"]*" ; sleep 2; shot 314_combo; back; go override 2; for _ in 1 2 3 4; do up 1700 800; done; shot 313_list; go override 2; dump; tap_text "打開看" || echo "MISS open"; sleep 2; shot 315_page; up 1700 700; shot 315_page_b; up 1700 700; shot 315_page_c; up 1700 700; shot 315_page_d; tap_text "收一件"; sleep 2; shot 316_proof; back; back
  # 今天整頁、左右滑、復原
  go today 3; take; shot 320_today; db131 mid; seek "晚一點"; shot 320_today_b; tap_desc "[^\"]*打勾" || echo "MISS tick"; sleep 1; shot 321_ticked; if tap_text "復原"; then sleep 2; shot 321_undone; echo "UNDO pill: ok"; else echo "UNDO pill: MISS"; fi
  sleep 2; take; dump; find_at content-desc "[^\"]*打勾" && { adb shell input swipe 300 $Y 950 $Y 350; sleep 1; shot 322_swipe_right; sleep 7; take; dump; find_at content-desc "[^\"]*打勾" && adb shell input swipe 800 $Y 120 $Y 350; sleep 1; shot 322_swipe_left; sleep 7; take; }
  go today/close 3; shot 323_close; tap_text "收好，晚安" || echo "MISS goodnight"; sleep 4; shot 324_goodnight; adb shell input tap 540 300; sleep 2
  # 一句話（模擬器只能打英文和數字，中文的部分有 SayTest）
  say "tea%s65"; shot 330_say_spend; tap_text "放好" || echo "MISS put"; sleep 1; shot 330_said; sleep 7; say "draw"; shot 331_say_todo; tap_text "行程"; sleep 1; shot 331_say_event; tap_text "放好"; sleep 8
  top; tap_text "記一下"; sleep 2; shot 332_say_empty; back; back; go guild 3; shot 333_guild; seek "新增"; tap_text "新增"; sleep 2; shot 333_guild_say; back; back; go calendar 3; shot 334_cal; seek "新增"; tap_text "新增"; sleep 2; shot 334_cal_b; back; back
  go guild 2; for _ in 1 2 3 4 5; do adb shell input swipe 540 700 540 1800 200; done; tap_text "低電量"; sleep 2; go home 3; calm 4; take; top; shot 361_low; tap_text "今天先這樣" || { up 1700 1300; tap_text "今天先這樣"; } || echo "MISS enough"; sleep 3; shot 361_low_b; adb shell input tap 540 300; go guild 2; tap_text "穩定"; sleep 2; calm 3
  db131 end; alive "13.1"
}

# ───────── 13.2：八個區逐一打磨 ─────────
part132() {
  # 五分鐘表單：從設定打開（首頁那個問法打字打完才有選項，抓不準）
  go settings 4; calm 3; take; tap_text "換成我的" || echo "MISS open fill"; sleep 2; shot 302_fill1; tap_text "早上那包" || echo "MISS fill med"; tap_text "下一步" || echo "MISS fill next1"; sleep 1; shot 302_fill2; tap_text "明天" || echo "MISS fill pet"; tap_text "下一步"; sleep 1; tap_text "例如 6000" || echo "MISS fill fixed"; adb shell input text "6000"; sleep 1; back; shot 302_fill3; tap_text "下一步"; sleep 1; shot 302_fill4; tap_text "好了" || echo "MISS fill done"; sleep 3; shot 302_filled
  # 記帳：打數字、點一類
  go wallet 4; calm 3; take; shot 400_pad; for k in 6 5; do tap_desc "$k" || echo "MISS pad $k"; done; shot 400_pad_65; tap_text "餐飲" || echo "MISS cat"; sleep 1; shot 400_pad_done; sleep 6; take; tap_text "今天" || echo "MISS yesterday key"; sleep 1; tap_text "昨天" || echo "MISS day key"; sleep 2; shot 401_datepick; back
  seek "固定支出"; tap_text "加一筆" || echo "MISS add bill"; sleep 2; shot 402_bill; tap_text "是什麼"; adb shell input text "phone"; back; sleep 1; tap_text "多少錢" || echo "MISS amount row"; sleep 2; shot 402_numpad; for k in 5 9 9; do tap_text "$k"; done; tap_text "好了" || echo "MISS num ok"; sleep 1; shot 402_bill_filled; for _ in 1 2 3; do tap_text "收好" && break; up 1700 1200; done; sleep 2; shot 402_bills
  # 藥：數一次
  go remind 3; shot 403_remind; tap_text "數一次" && { sleep 2; tap_text "6"; tap_text "好了"; sleep 2; }; shot 403_remind_counted; go today 3; shot 403_today
  tap_text "新增" ; go remind 2; tap_text "加一次" ; sleep 2; tap_text "10:00"; sleep 2; shot 404_timepick; back; back
  # 日曆：長按、拖著改時間
  go calendar 3; shot 405_month; tap_text "日" || true; sleep 2; shot 405_day; dump; if find_at content-desc "[^\"]*按住可以改時間"; then adb shell input swipe $X $Y $X $Y 100; sleep 1; back; dump; find_at content-desc "[^\"]*按住可以改時間"; adb shell input motionevent DOWN $X $Y; sleep 1; for d in 20 40 60 80 100 120 140; do adb shell input motionevent MOVE $X $((Y + d)); done; shot 405_drag; adb shell input motionevent UP $X $((Y + 140)); sleep 1; shot 405_dropped; else echo "MISS day block"; fi
  sleep 5; go pets 3; shot 406_pets; tap_text "今天都做了" || echo "MISS all chores"; sleep 1; shot 406_pets_done; sleep 6; take
  # 冒險、市集、工坊、成長
  go guild 3; calm 2; take; shot 410_guild; go timers 3; shot 411_timers; seek "開始專注"; tap_text "開始專注" || echo "MISS focus"; sleep 3; shot 411_running; adb shell am force-stop $PKG; adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 9; calm 4; go timers 3; shot 411_again
  go shop 3; shot 412_shop; tap_text "找商品" && { adb shell input text "a"; sleep 1; shot 412_find; back; }; go gacha 3; for _ in 1 2 3; do tap_text "抽 1 次" && break; tap_text "免費抽 1 次" && break; up 1700 1100; done; sleep 1.3; shot 413_drop; sleep 0.7; shot 413_shake; sleep 3; shot 413_open; take
  go practice 3; shot 414_practice; tap_text "攤開紙來畫" || echo "MISS paper"; sleep 2; for y in 700 900 1100; do adb shell input swipe 200 $y 850 $((y + 60)) 300; done; sleep 1; shot 414_full; tap_desc "復原一筆"; sleep 1; shot 414_undo; back; shot 414_kept
  go desk 3; shot 415_desk; tap_text "對方答應了，變成委託" || echo "MISS deal"; sleep 2; shot 415_deal; back; back; go skills 3; shot 416_tree; go books 3; shot 417_shelf; tap_text "放一本" || tap_text "新增" || echo "MISS book"; sleep 2; tap_text "書名"; adb shell input text "Momo"; back; for _ in 1 2 3; do tap_text "收好" && break; up 1700 1200; done; sleep 2; shot 417_shelf_b; tap_desc "《Momo》" || echo "MISS open book"; sleep 2; shot 418_book; tap_text "開始讀" || echo "MISS read"; sleep 3; shot 418_reading; tap_text "讀到這裡"; sleep 2; shot 418_page; back
  go vocab 3; shot 419_vocab; tap_text "拼字" || echo "MISS spell"; sleep 1; shot 419_spell; tap_text "聽寫"; sleep 2; shot 419_hear
  # 顯化
  go tarot 3; shot 420_tarot; tap_text "抽一張" || { seek "抽一張" && tap_text "抽一張"; }; sleep 2; adb shell input swipe 300 1000 800 1200 500; sleep 1; shot 420_shuffle; sleep 1; tap_text "好了，切牌" || echo "MISS cut"; sleep 1; shot 421_cut; tap_desc "第 2 疊" || echo "MISS stack"; sleep 1; shot 421_fan; tap_desc "一張牌" || echo "MISS card"; sleep 1; tap_text "翻開" || echo "MISS reveal"; sleep 2; shot 422_back; tap_desc "蓋著的牌，點一下翻開" || echo "MISS flip"; sleep 2; shot 422_face; back
  go dreamhome 3; shot 423_dream; tap_desc "[^\"]*的家[^\"]*" ; adb shell input tap 280 900; sleep 2; shot 423_board; tap_text "東西" || echo "MISS things"; sleep 2; shot 423_things; adb shell input tap 160 1500; sleep 2; shot 423_piece; adb shell input swipe 480 800 800 1300 600; sleep 1; shot 423_moved; back; sleep 1; shot 423_dream_b; tap_text "走進去" && { sleep 3; shot 423_walk; back; }
  go shifting 3; shot 424_shift; tap_text "開始" || echo "MISS shift start"; sleep 3; shot 424_shift_on; tap_text "我回來了"; sleep 1; shot 424_shift_back
  # 信箱、日記、要出門、聲音
  go mailbox 3; shot 425_mail; tap_text "連著讀" || echo "MISS read on"; sleep 2; shot 425_letter; up 1700 700; sleep 1; shot 425_letter_next; back; go sanctuary 3; for _ in 1 2 3 4 5 6; do tap_text "寫一篇" && break; up 1700 900; done; sleep 2; shot 426_journal; adb shell input tap 540 1000; adb shell input text "hello%stoday"; sleep 2; shot 426_journal_typed; back; back; sleep 1; go outing 3; shot 427_goout; up 1700 700; shot 427_goout_b; go settings/sound 3; up 1700 1100; shot 428_sound
  # 首頁往下拉
  top; adb shell input motionevent DOWN 540 700; for d in 60 120 200 280 360 440 520; do adb shell input motionevent MOVE 540 $((700 + d)); done; shot 430_pulled; adb shell input motionevent UP 540 1220; sleep 1; shot 430_back; alive "13.2"
}

# ───────── 13.3：人生管理的抽屜 ─────────
part133() {
  go lists 4; calm 3; take; shot 500_lists; tap_text "過夜打包" || echo "MISS template"; sleep 3; shot 500_pack; dump; find_at text "充電線" && adb shell input tap $X $Y; sleep 1; shot 500_ticked; tap_text "清空勾勾，下次再用" || echo "MISS reset"; sleep 1; shot 500_reset; sleep 6
  go lists/fixed 3; shot 501_fixed; tap_text "換床單" || echo "MISS routine"; sleep 2; shot 501_added; sleep 6; tap_text "換床單"; sleep 2; shot 501_edit; seek "下一次"; dump; find_at text "[0-9]* 年 [0-9]* 月 [0-9]* 日[^\"]*" && adb shell input tap $X $Y; sleep 2; shot 501_date; tap_text "今天" || echo "MISS today key"; sleep 1; for _ in 1 2 3; do tap_text "收好" && break; up 1700 1200; done; sleep 2; shot 501_due
  go lists/stash 3; shot 502_stash; go goals 3; shot 503_goals; tap_text "寫一個" || echo "MISS goal"; sleep 2; tap_text "叫什麼"; adb shell input text "home"; back; sleep 1; seek "現在能做的一小步"; tap_text "現在能做的一小步"; adb shell input text "measure"; back; for _ in 1 2 3 4; do tap_text "收好" && break; up 1700 1200; done; sleep 2; shot 503_goal
  go tarot 3; tap_text "抽一張" || { seek "抽一張" && tap_text "抽一張"; }; sleep 2; tap_text "先洗一下" || echo "MISS shuffle"; sleep 2; tap_text "好了，切牌" || echo "MISS cut"; sleep 1; tap_desc "第 2 疊" || echo "MISS stack"; sleep 1; tap_desc "一張牌" || echo "MISS card"; sleep 1; tap_text "翻開" || echo "MISS reveal"; sleep 3; shot 503_t_back; tap_desc "蓋著的牌，點一下翻開" || echo "MISS flip"; sleep 2; shot 503_t_face; back; sleep 3; shot 503_t_after; take
  go papers 3; shot 504_papers; go body/ache 3; shot 505_ache; tap_text "頭" || echo "MISS where"; tap_text "很明顯"; for _ in 1 2; do tap_text "記下來" && break; up 1700 1300; done; sleep 2; shot 505_ache_done; sleep 5; go remind 3; seek "醫師說了什麼"; shot 506_said; go people/friends 3; shot 507_friends; go wallet 3; tap_text "接案"; sleep 2; shot 508_year; go today 3; shot 509_today; up 1700 900; shot 509_today_b; go weekly 3; seek "排成一頁給醫師"; tap_text "排成一頁給醫師"; sleep 3; shot 510_doctor; back; alive "13.3"
}

olds() { apps 10 $PAGES; part9; part11; }
news() { part12; part122; part123; widgets; intake; bigtext; small; rang; night; }

# 半夜：日曆上寫了時間的事會自己叫；過了十二點才勾的藥算昨晚的，隔天晚上照樣提醒
# settime 幾天後 時 分 秒
settime() {
  local n h m x; n=$(adb shell date +%s | tr -d '\r'); h=$(adb shell date +%H | tr -d '\r'); m=$(adb shell date +%M | tr -d '\r'); x=$(adb shell date +%S | tr -d '\r')
  adb shell date "@$(( n - (10#$h * 3600 + 10#$m * 60 + 10#$x) + $1 * 86400 + 10#$2 * 3600 + 10#$3 * 60 + 10#$4 ))" >/dev/null 2>&1
  adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null 2>&1; sleep 4; echo "clock: $(adb shell date +%Y-%m-%dT%H:%M:%S)"
}
notes() { adb shell dumpsys notification --noredact | grep -oE 'android\.(title|text)=String \([^)]*\)' | sort -u | grep -vE "Serial console|Configure AT|Performance is|Tap to select|ocus" | sed "s/^/  $1 /"; }
late() {
  adb root >/dev/null 2>&1; sleep 4; adb wait-for-device; adb shell settings put global auto_time 0; adb shell cmd alarm set-timezone Asia/Taipei; sleep 2
  settime 0 21 30 0; go home 4; calm 6; take
  go remind 3; calm 2; take; tap_text "新增" || echo "MISS new remind"; sleep 2; tap_text "名字"; adb shell input text "pill"; sleep 1; back; sleep 2; for _ in 1 2 3; do tap_text "收好" && break; up 1700 1100; done; sleep 3; shot 202_remind_new
  adb shell input keyevent KEYCODE_HOME; settime 0 21 59 40; sleep 45; echo "NIGHT 22:00:"; notes a
  settime 0 22 59 40; sleep 45; echo "NIGHT 23:00:"; notes b
  settime 1 0 20 0; go home 4; calm 5; take; tap_text "喝一口茶"; shot 202_home_late; go remind 3; shot 202_remind_late; tap_desc "打勾" || echo "MISS late tick"; sleep 2; shot 202_remind_ticked
  adb shell cmd statusbar expand-notifications; sleep 2; tap_text "Clear all"; sleep 2; adb shell cmd statusbar collapse; adb shell input keyevent KEYCODE_HOME; echo "CLEARED:"; notes c
  settime 0 21 59 40; sleep 45; echo "NEXT NIGHT 22:00:"; notes d; go remind 3; shot 202_remind_next
  alive "late night"
}
# 低電量首頁的大按鈕：碰一下、滑過去都不會開始，按滿三秒才會
hold() {
  adb shell am start -a app.everley.lifaos.action.LOW_ENERGY -p $PKG >/dev/null; sleep 4; go home 3; calm 6; take; up 1700 1250; dump
  if find_at content-desc "按住三秒開始"; then
    adb shell input swipe $X $Y $X $Y 1200; sleep 2; if has "只要兩分鐘"; then echo "HOLD: started too early"; back; else echo "HOLD: a short press does nothing"; fi
    dump; find_at content-desc "按住三秒開始"; adb shell input swipe $X $Y $X $Y 3800; sleep 6; if has "只要兩分鐘"; then echo "HOLD: starts after three seconds"; else echo "HOLD: MISS"; fi; shot 203_hold; back
    dump; find_at content-desc "按住三秒開始"; adb shell input swipe $X $Y $X $((Y - 500)) 300; sleep 3; if has "只要兩分鐘"; then echo "HOLD: a swipe started it"; back; else echo "HOLD: a swipe does nothing"; fi
  else echo "MISS hold"; fi
  go guild 3; tap_text "穩定"; sleep 2; calm 3
}

# 小地方：從不能按變成可以按時底色要在、轉盤轉完按鈕還在、搜尋打英文、大時鐘跟右上角同一分鐘、按過一次的「開始」不會一碰就跑
touchups() {
  go inbox 3; tap_text "腦袋裡的一件事"; sleep 1; adb shell input text "hello"; sleep 1; back; sleep 2; shot 201_button_on; tap_text "丟進來"; sleep 2; shot 201_button_off
  go fortune 3; scroll_tap "轉！" 5; sleep 9; calm 4; shot 201_wheel_after
  go home 3; calm 4; for _ in 1 2 3; do up 1700 1100; tap_desc "搜尋" && break; done; sleep 2; adb shell input text "tarot"; sleep 2; shot 201_search; back; back
  # 剛換分鐘的那一秒，大時鐘也要換
  go home 2; up 900 1900; SS=$(adb shell date +%S | tr -d '\r'); sleep $((61 - 10#$SS)); shot 201_clock; echo "clock shot at $(adb shell date +%H:%M:%S)"
  # 字放大的時候，上面的小標籤只留圖示
  adb shell settings put system font_scale 1.3; sleep 4; go home 4; shot 201_big_home; adb shell settings put system font_scale 1.0; sleep 3
}

# 13.2 補測：上一輪沒按到的、還有這次改到的
part132b() {
  go settings 4; calm 3; take; tap_text "換成我的" || echo "MISS open fill"; sleep 2; tap_text "早上那包" || echo "MISS fill med"; sleep 1; shot 440_fill1; tap_text "下一步"; sleep 1; tap_text "明天" || echo "MISS fill pet"; sleep 1; shot 440_fill2; tap_text "下一步"; sleep 1; tap_text "例如 6000" || echo "MISS fill fixed"; adb shell input text "6000"; sleep 1; back; tap_text "下一步"; sleep 1; tap_text "不想填就空著" || echo "MISS fill jar"; adb shell input text "1200"; sleep 1; back; shot 440_fill4; tap_text "好了" || echo "MISS fill done"; sleep 3; shot 440_filled; sleep 5; take
  go wallet 4; calm 3; take; for k in 6 5; do tap_desc "$k" || echo "MISS pad $k"; done; shot 441_pad; tap_text "餐飲" || echo "MISS cat"; sleep 1; shot 441_done; sleep 6; take
  tap_desc "1" ; tap_desc "2"; tap_desc "0"; tap_desc "今天" || echo "MISS today key"; sleep 1; tap_desc "昨天" || echo "MISS yesterday key"; sleep 2; shot 441_datepick; back; sleep 1; shot 441_after_pick
  seek "固定支出"; up 1500 1200; tap_text "加一筆" || echo "MISS add bill"; sleep 2; tap_text "是什麼" || echo "MISS bill name"; adb shell input text "phone"; sleep 1; back; sleep 1; tap_text "多少錢" || echo "MISS amount row"; sleep 2; for k in 5 9 9; do tap_desc "$k" || echo "MISS num $k"; done; shot 442_num; tap_text "好了" || echo "MISS num ok"; sleep 1; shot 442_bill; for _ in 1 2 3; do tap_text "收好" && break; up 1700 1200; done; sleep 7; seek "phone"; shot 442_bills; tap_desc "phone[^\"]*" || echo "MISS pay"; sleep 1; shot 442_paid; sleep 6; take
  go remind 3; shot 443_remind; { tap_text "數一次" || { seek "數一次" && tap_text "數一次"; }; } || echo "MISS count"; sleep 2; shot 443_count; tap_desc "6"; tap_text "好了"; sleep 3; shot 443_counted; go today 3; shot 443_today; up 1700 900; shot 443_today_b
  go calendar 3; tap_text "日"; sleep 2; shot 444_day; dump; find_at content-desc "[^\"]*按住可以改時間" && { adb shell input motionevent DOWN $X $Y; sleep 1; for d in 20 40 60 80 100 120 140; do adb shell input motionevent MOVE $X $((Y + d)); done; shot 444_drag; adb shell input motionevent UP $X $((Y + 140)); sleep 1; shot 444_drop; }; sleep 6; take
  go tarot 3; tap_text "抽一張" || { seek "抽一張" && tap_text "抽一張"; }; sleep 2; tap_text "好了，切牌" || echo "MISS cut"; sleep 1; tap_desc "第 2 疊" || echo "MISS stack"; sleep 1; tap_desc "一張牌" || echo "MISS card"; sleep 1; tap_text "翻開" || echo "MISS reveal"; sleep 3; tap_desc "蓋著的牌，點一下翻開" || echo "MISS flip"; sleep 2; shot 445_face; back; sleep 3; shot 445_after; take
  go dreamhome 3; tap_text "臥室" || echo "MISS room"; dump; grep -q 'text="貼紙"' "$OUT/ui.xml" || { find_at text "臥室" && adb shell input tap $X $((Y - 250)); }; sleep 2; shot 446_board; tap_text "貼紙" || echo "MISS stickers"; sleep 2; shot 446_stickers; adb shell input tap 160 1700; sleep 2; shot 446_piece; dump; adb shell input swipe 540 1000 760 1300 600; sleep 1; shot 446_moved; tap_text "寫" ; sleep 2; shot 446_word; adb shell input text "home"; sleep 1; back; for w in "貼上" "好了" "放上去"; do tap_text "$w" && break; done; sleep 1; shot 446_word_on; back; sleep 2; shot 446_list; tap_text "走進去" && { sleep 3; shot 446_walk; back; sleep 2; }
  go sanctuary 3; for _ in 1 2 3 4; do tap_text "寫一篇" && break; up 1700 900; done; sleep 2; shot 447_journal; adb shell input tap 540 1000; adb shell input text "hello%stoday"; sleep 2; shot 447_typed; back; sleep 1; back; sleep 2; go sanctuary 3; for _ in 1 2 3; do has "hello" && break; up 1700 900; done; shot 447_kept; for _ in 1 2; do up 1700 700; done; shot 447_care; alive "13.2b"
}

# 13.3 補測：會不會吃字，還有新的五個地方真的存得進去
typed() { sleep "${2:-5}"; dump; echo "TYPED $1: $(grep -o 'text="[^"]*" resource-id="[^"]*" class="android.widget.EditText"' "$OUT/ui.xml" | sed 's/ resource-id.*//' | tr '\n' ' ')"; }
save() { back; sleep 1; for _ in 1 2 3 4 5; do tap_text "收好" && { sleep 3; return 0; }; up 1500 900; done; echo "MISS save $1"; back; back; return 1; }
part133b() {
  # 對照：系統自己的輸入框，用同一種方法打字
  adb shell am start -a android.intent.action.INSERT -t vnd.android.cursor.dir/contact >/dev/null; sleep 8; dump; find_at text "First name" && adb shell input tap $X $Y; sleep 4; adb shell input text "hello%stoday"; typed "control"; shot 520_control; adb shell am force-stop com.google.android.contacts; adb shell am force-stop com.android.contacts
  go home 5; calm 3; take; go sanctuary 4; for _ in 1 2 3 4; do tap_text "寫一篇" && break; up 1700 900; done; sleep 2; adb shell input tap 540 1000; sleep 4; adb shell input text "hello%stoday"; typed "journal"; adb shell input text "%sand"; sleep 3; adb shell input text "%smore"; typed "journal slow"; shot 521_journal; back; sleep 1; back; sleep 2
  # 大目標：寫一個、做完一步、下一步自己補上
  go goals 4; tap_text "寫一個" || echo "MISS goal"; sleep 2; tap_text "叫什麼"; sleep 3; adb shell input text "bighome"; typed "goal name"; back; sleep 1; seek "現在能做的一小步"; tap_text "現在能做的一小步"; sleep 3; adb shell input text "measure"; typed "goal step"; back; sleep 1; seek "再來的幾步"; tap_text "再來的幾步"; sleep 3; adb shell input text "paint"; typed "goal next"; save goal; shot 522_goal; go today 4; shot 522_goal_today; go goals 3; tap_text "做完了" || echo "MISS step done"; sleep 2; shot 522_goal_step; sleep 5; take
  # 重要的東西
  go papers 3; tap_text "放第一份" || echo "MISS paper"; sleep 2; tap_text "這是什麼" || { seek "這是什麼" && tap_text "這是什麼"; }; sleep 2; adb shell input text "passport"; back; sleep 1; shot 523_paper_form; seek "正本放在哪裡"; tap_text "正本放在哪裡"; sleep 2; adb shell input text "drawer"; save paper; shot 523_paper; tap_text "passport" || echo "MISS open paper"; sleep 2; shot 523_paper_open; back
  # 收在哪裡
  go lists/stash 3; tap_text "記一樣" || echo "MISS stash"; sleep 2; tap_text "什麼東西"; sleep 2; adb shell input text "sparekey"; back; sleep 1; tap_text "收在哪裡" ; sleep 2; adb shell input text "shoebox"; typed "stash" 2; save stash; tap_text "找什麼？例如「備用鑰匙」"; sleep 1; adb shell input text "spare"; sleep 2; back; shot 524_stash
  # 清單：打勾、清空、一次加好幾樣
  go lists 3; tap_text "買菜" || echo "MISS list"; sleep 3; shot 525_list; tap_text "加一樣，用頓號可以一次加好幾樣"; sleep 2; adb shell input text "apple,pear"; sleep 1; back; tap_desc "加進去" || tap_desc "加" || adb shell input tap 990 990; sleep 2; shot 525_added; has "apple" && tap_text "apple"; sleep 2; seek "清空勾勾"; tap_text "清空勾勾，下次再用" || echo "MISS reset"; sleep 2; shot 525_reset; sleep 5
  # 醫師說了什麼、朋友的生日
  go remind 3; seek "醫師說了什麼"; tap_text "記一次" || echo "MISS said"; sleep 2; tap_text "說了什麼"; sleep 2; adb shell input text "restmore"; save said; shot 526_said
  go people/friends 3; tap_text "寫一個人" || echo "MISS friend"; sleep 2; tap_text "怎麼叫他們" || { seek "怎麼叫他們" && tap_text "怎麼叫他們"; }; sleep 2; adb shell input text "Mina"; back; sleep 1; seek "生日"; shot 527_friend_form; dump; find_at text "生日[^\"]*" && adb shell input tap $X $Y; sleep 2; adb shell input text "12/27"; save friend; shot 527_friend; go today 4; up 1700 900; shot 528_today; up 1700 900; shot 528_today_b; go body/ache 3; tap_text "肚子"; tap_text "有一點"; tap_text "記下來"; sleep 7; up 1700 700; shot 529_ache; alive "13.3b"
}

# 打字會不會少字：日記、表單、茶話，各打一次；順便數輸入法等不到回應幾次
part133c() {
  go home 5; calm 3; take; adb logcat -c
  go sanctuary 4; for _ in 1 2 3 4; do tap_text "寫一篇" && break; up 1700 900; done; sleep 2; adb shell input tap 540 1000; sleep 4; adb shell input text "hello%stoday"; typed "journal"; adb shell input text "%sand%smore%swords"; typed "journal 2"; shot 530_journal; back; sleep 1; back; sleep 2
  go goals 4; tap_text "寫一個" || echo "MISS goal"; sleep 2; tap_text "叫什麼"; sleep 3; adb shell input text "bighome"; typed "goal name"; back; sleep 1; seek "現在能做的一小步"; tap_text "現在能做的一小步"; sleep 3; adb shell input text "measure"; typed "goal step"; save goal; shot 530_goal
  go lists/stash 3; tap_text "記一樣" || echo "MISS stash"; sleep 3; tap_text "什麼東西"; sleep 3; adb shell input text "sparekey"; typed "stash 1"; back; sleep 1; dump; Y0=$(grep -o 'text="收在哪裡"[^>]*bounds="[^"]*"' "$OUT/ui.xml" | tail -1 | grep -o '[0-9]*' | tail -4 | tr '\n' ' '); set -- $Y0; adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); sleep 3; adb shell input text "shoebox"; typed "stash 2"; save stash; shot 530_stash_saved; tap_text "找什麼？例如「備用鑰匙」"; sleep 2; adb shell input text "spare"; typed "find"; back; shot 530_stash
  go papers 3; tap_text "放第一份" || echo "MISS paper"; sleep 2; tap_text "這是什麼"; sleep 3; adb shell input text "passport"; typed "paper"; save paper; tap_text "passport" || echo "MISS open paper"; sleep 2; shot 530_paper; back
  go lists 3; tap_text "買菜"; sleep 3; tap_text "加一樣，用頓號可以一次加好幾樣"; sleep 2; adb shell input text "apple,pear"; sleep 1; back; tap_desc "加進去"; sleep 2; tap_text "apple"; sleep 2; shot 531_ticked; tap_text "清空勾勾，下次再用" || echo "MISS reset"; sleep 2; shot 531_reset; sleep 6
  adb logcat -d > "$OUT/typing.txt"; echo "IME timeouts: $(grep -c "Failed to get the input connection" "$OUT/typing.txt")、slow frames: $(grep -c "Davey" "$OUT/typing.txt")"; alive "13.3c"
}

# ───────── 14：連網、茶話生活、塔羅、骰桌、筆記本、世界觀、電子書、英文、肯定語 ─────────
# 一頁一頁打開並拍下來；要動手的地方真的點、真的滑
see() { go "$1" "${3:-4}"; calm 2; go "$1" 2; shot "$2"; alive "$1"; }
part144a() {
  adb shell settings put global animator_duration_scale 1; adb shell settings put global transition_animation_scale 1; adb logcat -c; adb shell am force-stop $PKG; go home 9; calm 5; take; shot 600_home; go home 2; shot 600_home2
  see weather 601_weather 7; up; shot 601_weather2; see calendar 602_calendar; up; shot 602_calendar2; see music 603_music; see shop 604_shop; adb shell input swipe 900 1300 200 1300 300; sleep 2; shot 604_shop2
  see gacha 605_gacha; dump; for a in 0 1 2; do adb shell input swipe 620 1500 460 1500 200; sleep 1; done; shot 605_gacha2
  # 茶話：動態、私訊、限動、粉絲、她的一天
  go tea 7; calm 4; shot 610_tea; up; shot 610_tea2; go tea/chat 5; shot 611_chat; tap_text "說點什麼"; sleep 1; adb shell input text "hello"; sleep 1; tap_desc "送出"; sleep 2; shot 611_typing; sleep 9; shot 611_reply; back
  go tea/story/her 4; shot 612_story; go tea/compose/story 4; shot 612_compose; tap_text "音樂"; sleep 1; shot 612_song; go tea/fans/her 4; shot 613_fans; go tea/day 4; shot 614_day; go tea/call 4; shot 615_call; go tea/me 4; shot 616_profile; alive tea
}
part144b() {
  adb shell settings put global animator_duration_scale 1; adb shell settings put global transition_animation_scale 1; go home 4; calm 3
  # 塔羅：抹牌 → 切牌 → 抽 → 翻 → 解讀
  see tarot 620_tarot; adb shell input tap 540 900; sleep 3; shot 621_table; for k in 1 2 3; do adb shell input swipe 250 900 850 1300 350; adb shell input swipe 850 900 250 1300 350; adb shell input swipe 540 700 540 1400 300; done; shot 621_smear; tap_text "洗好了"; sleep 3; shot 622_cut; adb shell input swipe 540 1150 900 800 500; sleep 3; shot 623_fan; tap_text "不用切"; sleep 2; adb shell input tap 540 1750; sleep 3; shot 624_reveal; tap_text "翻開"; sleep 3; shot 624_face; tap_text "看看它在說什麼"; sleep 4; shot 625_reading; up; shot 625_reading2
  see tarot/spread 626_spread; up; shot 626_spread2; see tarot/dex 627_dex; up; shot 627_dex2; see tarot/log 628_log
  # 骰桌
  see dice 630_dice; tap_text "擲"; sleep 1; shot 630_rolling; sleep 4; shot 630_done; for _ in 1 2 3; do tap_desc "d6"; sleep 1; done; adb shell input swipe 300 900 900 500 180; sleep 5; shot 631_many; go dice/pc 3; tap_text "開一張新的角色卡"; sleep 2; shot 632_newpc; tap_text "全新的"; sleep 3; shot 632_pc; up; shot 632_pc2
  go dice/camp 3; tap_text "開一場新的戰役"; sleep 2; tap_text "名字"; sleep 1; adb shell input text "moonlit"; back; for _ in 1 2 3; do tap_text "儲存" && break; tap_text "收好" && break; tap_text "新增" && break; up 1700 1000; done; sleep 2; tap_text "moonlit"; sleep 3; shot 633_camp; tap_text "先攻"; sleep 2; shot 633_turn; scroll_tap "地圖" 2; sleep 2; shot 634_map; tap_text "丟一張地圖出來"; sleep 2; shot 634_map2
  see dice/solo 635_solo; see dice/tale 636_tale; tap_text "湖底的鐘"; sleep 3; shot 636_tale2; alive dice
}
# 從檔案打開電子書：上架、封面、閱讀、選字
ebooks() {
  python3 tools/test/mkbook.py bk; adb push bk/lifa_test.epub /sdcard/Download/ >/dev/null; adb push bk/lifa_test.pdf /sdcard/Download/ >/dev/null
  for f in epub pdf; do
    adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Download/lifa_test.$f >/dev/null 2>&1; adb shell content call --uri content://media --method scan_file --arg /sdcard/Download/lifa_test.$f >/dev/null 2>&1; sleep 3
    go books 4; tap_text "匯入電子書（EPUB、PDF、TXT）"; sleep 4; shot 680_pick_$f; tap_text "lifa_test.$f" || { tap_desc "Show roots"; sleep 2; tap_text "Downloads"; sleep 3; tap_text "lifa_test.$f" || echo "MISS pick $f"; }; sleep 1; tap_text "Select" || tap_text "SELECT" || tap_text "Open" || true; sleep 6; shot 681_added_$f
    tap_text "翻開來讀" || { tap_desc "《貓和傘》"; sleep 2; tap_text "翻開來讀"; }; sleep 5; shot 682_read_$f
    if [ $f = epub ]; then adb shell input swipe 950 1200 150 1200 250; sleep 2; shot 683_page2; adb shell input tap 980 1200; sleep 2; shot 683_page3; adb shell input swipe 500 700 500 700 900; sleep 2; shot 684_select; tap_text "整句"; sleep 1; adb shell input tap 540 300; sleep 1; adb shell input tap 540 1200; sleep 2; shot 685_bar; tap_text "字和紙"; sleep 2; shot 686_look; tap_text "深夜"; sleep 1; back; sleep 1; shot 687_night; tap_text "目錄"; sleep 2; tap_text "Chapter Two"; sleep 3; shot 688_ch2; fi
    back; back; sleep 2
  done
  go books 4; shot 689_shelf; alive ebooks
}
# 第二輪：上一輪沒有真的點到的（塔羅整套、角色頁、單字卡、查字、筆的種類、電子書）
part144d() {
  adb shell settings put global animator_duration_scale 1; adb shell settings put global transition_animation_scale 1; go home 4; calm 3
  see tarot 700_tarot; dump; find_at text "點一下，洗今天的牌" && adb shell input tap $X $((Y-300)); sleep 3; shot 701_table; adb shell input swipe 300 1100 850 1250 350; adb shell input swipe 850 1100 250 1300 350; shot 702_smear; tap_text "洗好了"; sleep 3; shot 704_cut; adb shell input swipe 540 1050 860 760 500; sleep 3; adb shell input swipe 700 1650 300 1650 200; sleep 2; adb shell input tap 540 1750; sleep 4; adb shell input tap 540 1750; sleep 3; tap_text "翻開"; sleep 3; shot 708_face; tap_text "看看它在說什麼"; sleep 4; tap_text "收下"; sleep 2; up; shot 709_read; alive tarot
  go vocab 5; adb shell input tap 540 1560; sleep 3; shot 730_flip; adb shell input swipe 540 1500 1020 1450 160; sleep 3; shot 731_next; go vocab/read 3; tap_text "The Umbrella Shop"; sleep 3; adb shell input tap 300 1410; sleep 9; shot 733_word; back
  go notes 4; tap_text "新的一本"; sleep 2; tap_text "名字"; sleep 1; adb shell input text "4711"; back; for _ in 1 2 3; do tap_text "儲存" && break; tap_text "收好" && break; tap_text "新增" && break; up 1700 1000; done; sleep 2; tap_text "4711"; sleep 3; tap_text "第 1 頁"; sleep 4
  tap_text " 鋼筆"; adb shell input swipe 200 600 850 700 600; tap_text " 麥克筆"; adb shell input swipe 200 900 850 950 600; adb shell input swipe 900 1990 300 1990 200; tap_text " 螢光筆"; adb shell input swipe 200 620 850 720 600; adb shell input swipe 200 880 850 940 600; sleep 1; shot 740_pens; back; back
  ebooks; go home 3; alive "part d"
}
part144c() {
  adb shell settings put global animator_duration_scale 1; go home 4; calm 3
  see notes 640_notes; tap_text "新的一本"; sleep 2; tap_text "名字"; sleep 1; adb shell input text "sketch"; back; for _ in 1 2 3; do tap_text "儲存" && break; tap_text "收好" && break; tap_text "新增" && break; up 1700 1000; done; sleep 2; shot 641_shelf; tap_text "sketch"; sleep 3; shot 642_book; tap_text "第 1 頁"; sleep 4; shot 643_page
  adb shell input swipe 200 700 800 760 500; adb shell input swipe 250 900 500 1200 400; adb shell input swipe 500 1200 800 880 400; sleep 1; shot 644_ink; tap_text "鋼筆"; adb shell input swipe 200 1300 850 1330 700; tap_text "螢光筆"; adb shell input swipe 200 760 800 760 600; sleep 1; shot 645_pens; tap_text "套索"; sleep 1; adb shell input tap 500 740; sleep 1; shot 646_lasso; tap_text "便利貼"; adb shell input tap 300 600; sleep 2; tap_text "寫在這裡"; adb shell input text "todo"; back; tap_text "放上去"; sleep 2; tap_text "放大書寫框"; sleep 2; shot 647_pad; tap_desc "收起來"; sleep 3; shot 648_back; tap_text "第 1 頁"; sleep 4; shot 649_kept; tap_desc "收起來"
  see oc 650_oc; dump; adb shell input tap 540 700; sleep 3; shot 651_oc_page; tap_text "造型"; sleep 2; shot 651_look; tap_text "訪問"; sleep 2; shot 651_talk; go oc/world 4; tap_text "新的世界"; sleep 2; tap_text "世界的名字"; sleep 1; adb shell input text "misty"; back; for _ in 1 2 3; do tap_text "儲存" && break; tap_text "收好" && break; tap_text "新增" && break; up 1700 1000; done; sleep 2; shot 652_world; tap_text "地名"; sleep 2; shot 652_make; tap_text "寫進百科"; sleep 2; shot 652_wiki; see oc/map 653_map
  ebooks
  see books 660_books; see vocab 661_vocab; tap_text "放十個進來"; sleep 3; shot 661_deck; adb shell input tap 540 900; sleep 2; shot 661_flip; adb shell input swipe 540 900 1000 860 160; sleep 2; shot 661_swiped; for t in read hear speak write rule scene; do see "vocab/$t" "662_$t"; done; go vocab/read 3; tap_text "The Umbrella Shop"; sleep 3; shot 663_text; adb shell input tap 500 900; sleep 6; shot 663_word; back
  see affirm 670_affirm; tap_text "開始"; sleep 6; shot 671_player; back; see affirm/do 672_do; see affirm/book 673_book; tap_text "描一次"; sleep 1; go affirm/do 2; scroll_tap "描一次" 3; sleep 2; shot 674_trace; back; see settings 675_settings; alive "part c"
}

ALL15="guild timers boss shop gacha vault pockets fortune art bounty batch desk clients income kit oc craft bag expedition skills pass dex stamps titles genesis vocab books override evidence sats dreamhome shifting telekinesis tarot dice tea tulpa witch crystals today calendar weather notes lists goals papers wallet inbox food pets house people closet outing garden room school affirm mailbox chronicle passport slipList sanctuary body safety insight weekly remind boat help moodHistory escape"
# 15：每一頁都開一次，再把新東西點一遍
part150a() {
  adb shell am force-stop $PKG; adb shell am start -W -n $PKG/.MainActivity | grep -E "TotalTime|WaitTime"; sleep 6; shot 800_cold; calm 4
  for a in $ALL15; do go "$a" 2; shot "801_$a"; alive "$a"; done
}
part150b() {
  adb shell settings put global animator_duration_scale 1; adb shell settings put global transition_animation_scale 1; go home 4; calm 3; shot 810_home; up; shot 810_home2; up; shot 810_home3
  tap_desc "找東西"; sleep 2; adb shell input text "moon"; sleep 2; shot 811_search; back; back
  go guild 3; tap_desc "這一頁能做什麼"; sleep 2; shot 812_help; back; go settings/storage 4; shot 813_storage; go settings 3; shot 813_settings
  go vocab 4; shot 820_en_today; up; shot 820_en_today2; go vocab/read 3; shot 821_read; go vocab/test 3; tap_text "開始"; sleep 3; shot 822_test; go vocab/use 3; adb shell input tap 540 1150; sleep 1; adb shell input text "She%shave%stwo%sadvices"; back; shot 823_use; go vocab/hear 3; tap_text "跟讀"; sleep 7; shot 824_shadow; go vocab/cards 4; shot 825_cards; alive english
  go tulpa 4; shot 830_her; tap_text "練習"; sleep 2; shot 831_do; tap_text "開始"; sleep 4; shot 832_stage; for _ in 1 2 3 4 5 6; do tap_text "下一步"; sleep 1; done; shot 833_heard; tap_text "有點像"; tap_text "記下來"; sleep 3; take; tap_text "仙境"; sleep 2; shot 834_land; tap_text "回憶"; sleep 2; shot 835_past; alive tulpa
  go tea 4; shot 840_tea; go tea/album 3; shot 841_album; go tea/map 4; shot 842_map; go tea/call 3; shot 843_calls; go tea/chat 4; shot 844_chat; go tea/together 3; shot 845_together; alive tea
  go dice 5; shot 850_dice; adb shell input swipe 540 900 700 500 180; sleep 4; shot 851_thrown; go dice/solo 3; shot 852_solo; go dice/camp 3; shot 853_camp; alive dice
  go tarot 4; shot 860_tarot; adb shell input swipe 300 1100 850 1250 350; sleep 4; shot 861_table; go witch 4; shot 862_witch; go witch/book 3; shot 862_book; alive tarot
  go calendar 4; shot 870_month; tap_text "週"; sleep 2; shot 871_week; tap_text "日"; sleep 2; shot 872_day; go notes 4; shot 873_notes; go books 4; shot 874_books; alive calendar
  go outing 3; shot 880_out; go people 3; shot 881_people; go insight 4; shot 882_insight; go skills 3; shot 883_skills; go kit/album 3; shot 884_album; go bounty 3; shot 885_jobs; go oc 3; shot 886_oc; alive life
  # 暗色和大字
  go settings 3; tap_text "特大"; sleep 2; go home 3; shot 890_big; go vocab 3; shot 890_big_en; go settings 3; tap_text "標準"; sleep 1; go home 3; alive end
}
case "$MODE" in
  v150) upgrade; boot; part150a; part150b;;
  v150b) adb install -r LifaOS-native.apk; boot; part150b;;
  v144) upgrade; boot; part144a; part144b; part144c; part144d;;
  v144d) adb install -r LifaOS-native.apk; boot; part144d;;
  v144a) adb install -r LifaOS-native.apk; boot; part144a;;
  v144b) adb install -r LifaOS-native.apk; boot; part144b;;
  v144c) adb install -r LifaOS-native.apk; boot; part144c;;
  old)  upgrade; boot; olds; wrap;;
  new)  upgrade; boot; news; wrap; fresh;;
  aged) aged;;
  # 上一輪沒過的、還有這次改到的，快速再看一遍
  last) upgrade; boot; part13; hold; wrap; fresh;;
  v131) upgrade; boot; part131; hold; wrap; fresh;;
  v132b) adb install -r LifaOS-native.apk; boot; part132b;;
  v132) upgrade; boot; part132; hold; wrap; fresh;;
  v133c) adb install -r LifaOS-native.apk; boot; part133c;;
  v133b) adb install -r LifaOS-native.apk; boot; part133b;;
  v133) upgrade; boot; part133; wrap; fresh;;
  *)    upgrade; boot; olds; news; wrap; fresh;;
esac

adb logcat -d > "$OUT/logcat.txt"
# 自己故意弄當的那一次（am crash）不算
grep -n "FATAL EXCEPTION" -A40 "$OUT/logcat.txt" > "$OUT/crashes.txt" || true
grep -q "CrashedByAdbException" "$OUT/crashes.txt" && echo "(one of these crashes is our own test)"
# 沒有回應（ANR）和當機一樣嚴重，一起算
grep -nE "ANR in (Window|app\.everley)" "$OUT/logcat.txt" | grep "$PKG" | cut -c1-260 >> "$OUT/crashes.txt" || true
grep -q "ANR in" "$OUT/crashes.txt" && adb shell dumpsys dropbox --print data_app_anr | head -400 > "$OUT/anr.txt"
grep -nE "Choreographer: Skipped|Davey!|Displayed $PKG" "$OUT/logcat.txt" | cut -c1-170 > "$OUT/jank.txt" || true
grep -n "AndroidRuntime\|E LifaOS\|lifaos" "$OUT/logcat.txt" | grep -v AccessibilityNodeInfoDumper | grep -iE "exception|error" | cut -c1-400 | head -100 > "$OUT/errors.txt" || true
# uiautomator 自己偶爾會跌倒，那不算 App 的
echo "app crashes: $(grep -c "Process: $PKG" "$OUT/logcat.txt")、沒有回應: $(grep -cE "ANR in (Window|app\.everley)" "$OUT/crashes.txt")、crash lines: $(wc -l < "$OUT/crashes.txt")"
cat "$OUT/crashes.txt" | head -120
rm -f "$OUT/ui.xml"
zip -qr "${SMOKE_ZIP:-smoke.zip}" "$OUT"
