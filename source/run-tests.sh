#!/usr/bin/env bash
# 跑完全部自動測試；任何一組失敗就回傳非零。用法：bash run-tests.sh
set -u
cd "$(dirname "$0")"
python3 build.py > /dev/null || exit 1
mkdir -p shots
fail=0
run(){ local name="$1"; shift; local out; out=$("$@" 2>&1); local code=$?
  if [ $code -ne 0 ] || echo "$out" | grep -qE "OVERFLOW|^FAIL|PE |ERRORS [^n]|FAILED"; then echo "✗ $name"; echo "$out" | grep -E "OVERFLOW|FAIL|ERRORS|Error|PE " | head -20; fail=1; else echo "✓ $name"; fi; }
run "存檔與備份（persisttest）" node persisttest.js
run "數值平衡（econtest）" node econtest.js
run "階段 2～6（stagetest）" node stagetest.js
run "冒險系統 390px（rpgtest）" node rpgtest.js 390
run "冒險系統 360px（rpgtest）" node rpgtest.js 360
run "冒險系統補充（rpgtest2）" node rpgtest2.js
run "完整介面（test.js）" node test.js
run "v6 連動與內容（v6test）" node v6test.js
exit $fail
