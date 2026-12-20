/* =====================================================================
   Shell actions · pointing glove · spatial nav · gamepad · tick · boot
   ===================================================================== */
A.tab = el => go(el.dataset.k);
A.seg = el => { UI.seg[el.dataset.tab] = el.dataset.k; render(true); };
A.push = el => push(el.dataset.p);
A.back = () => back();
A.closeSheet = () => closeSheet();
A.confirmOk = () => {};
A.dlgTap = () => dlgAdvance();
A.dlgPick = el => dlgPick(+el.dataset.i);
A.toggleSound = () => { S.settings.sound = !S.settings.sound; if (!S.settings.sound) stopAmbient(); save(); renderTop(); if (S.settings.sound) sfx('xylo'); };
A.escape = () => { closeRing(); openEscape(); };
A.closeEscape = () => closeEscape();
A.ambient = el => { const k = el.dataset.k; S.settings.ambient = k; save(); if (k === 'off') stopAmbient(); else startAmbient(k); $$('.chip[data-a=ambient]').forEach(c => c.classList.toggle('on', c.dataset.k === k)); };
A.closeRitual = () => { closeOverlay(RITUAL_OV); RITUAL_OV = null; };
A.fab = () => A.ring();
A.crud = el => { let preset = {}; try { preset = el.dataset.preset ? JSON.parse(el.dataset.preset) : {}; } catch (e) {} crud(el.dataset.s, el.dataset.id, el.dataset.pid, preset); };

/* ---------- Pointing glove cursor ---------- */
let handTarget = null, handTimer = null;
const FINE = window.matchMedia('(hover:hover) and (pointer:fine)');
function moveHand(el){ if (el) handTarget = el; }
function hideHandSoon(){ if (handTarget && !document.body.contains(handTarget)) handTarget = null; }
const INTERACTIVE = '[data-a], button, .chip, input[type=range], select, .fcard[tabindex]';

/* ---------- Spatial navigation (D-pad / arrow keys) ---------- */
function layerRoot(){
  if (RING_OV) return RING_OV;
  if (SHEETS.length) return SHEETS[SHEETS.length - 1].w;
  const ov = $$('.overlay', PHONE).pop(); if (ov) return ov;
  return PHONE;
}
function visibleFocusables(root){
  const pr = PHONE.getBoundingClientRect();
  return $$(INTERACTIVE, root).filter(el => {
    if (el.disabled || el.closest('[aria-hidden="true"]') || el.classList.contains('sr-only') || el.classList.contains('hint')) return false;
    if (root === PHONE && el.closest('.overlay,.sheet-wrap,.ring-ov,#dlg')) return false;
    const r = el.getBoundingClientRect(); return r.width > 4 && r.height > 4 && r.bottom > pr.top - 400 && r.top < pr.bottom + 400 && (el.closest('.hscroll,.chips.scroll,.pager') ? (r.right > pr.left - 200 && r.left < pr.right + 200) : (r.right > pr.left + 2 && r.left < pr.right - 2));
  });
}
function spatial(dir){
  if (DLG.cur){ if (dir === 'up') return dlgMove(-1); if (dir === 'down') return dlgMove(1); return; }
  if (RING_OV){ const n = RING.length; ringSel((RING_SEL + (dir === 'right' || dir === 'down' ? 1 : -1) + n) % n); moveHand($$('.ri', RING_OV)[RING_SEL], true); return; }
  const root = layerRoot(); let list = visibleFocusables(root); if (!list.length) return;
  const cur = list.includes(document.activeElement) ? document.activeElement : (handTarget && list.includes(handTarget) ? handTarget : null);
  const pr = PHONE.getBoundingClientRect(), box = cur && cur.closest('.hscroll,.chips.scroll');
  list = list.filter(el => { const r = el.getBoundingClientRect(); return (r.right > pr.left + 2 && r.left < pr.right - 2) || (box && el.closest('.hscroll,.chips.scroll') === box); });
  let next = null;
  if (!cur) next = (!UI.stack.length && list.find(el => el.classList.contains('app'))) || list.find(el => MAIN.contains(el) && el.getBoundingClientRect().top >= MAIN.getBoundingClientRect().top) || list[0];
  else {
    const c = cur.getBoundingClientRect(), cx = c.left + c.width / 2, cy = c.top + c.height / 2; const v = {up:[0, -1], down:[0, 1], left:[-1, 0], right:[1, 0]}[dir];
    let best = Infinity;
    list.forEach(el => { if (el === cur) return; const r = el.getBoundingClientRect(); const dx = r.left + r.width / 2 - cx, dy = r.top + r.height / 2 - cy; const along = dx * v[0] + dy * v[1]; if (along <= 4) return; const perp = Math.abs(dx * v[1] - dy * v[0]); if (perp > along * 1.6 + 40) return; const score = along + perp * 2.2; if (score < best){ best = score; next = el; } });
  }
  if (!next && cur && cur.classList.contains('app') && (dir === 'left' || dir === 'right')){
    const pg = $('#pager'); const pages = $$('.pg', pg).length; const to = UI.homePage + (dir === 'right' ? 1 : -1);
    if (pg && to >= 0 && to < pages){ pg.scrollTo({left: to * pg.clientWidth, behavior:'smooth'}); setTimeout(() => { const tiles = $$('.app', $$('.pg', pg)[to]); const t = dir === 'right' ? tiles[0] : tiles[tiles.length - 1]; if (t){ t.focus({preventScroll:true}); moveHand(t, true); sfx('cursor'); } }, 420); }
    return;
  }
  if (!next) return;
  next.focus({preventScroll:true}); next.scrollIntoView({block:'nearest', inline:'nearest', behavior:'smooth'}); sfx('cursor');
  setTimeout(() => moveHand(next, true), 160);
}
function pressA(){
  if (DLG.cur){ const box = $('#dlg .choices'); if (box && !DLG.cur.typing) return dlgPick(DLG.cur.sel || 0); return dlgAdvance(); }
  const el = document.activeElement; if (el && PHONE.contains(el) && el !== document.body) el.click();
}
function pressB(){
  if (DLG.cur){ const d = DLG.cur; if ($('#dlg .choices')) return dlgPick(d.choices.length - 1); return dlgAdvance(); }
  if (RING_OV) return closeRing();
  if (SHEETS.length) return closeSheet();
  if (ESC) return closeEscape();
  if (RITUAL_OV && PHONE.contains(RITUAL_OV)) return A.closeRitual();
  if (PRIZE_OV && PHONE.contains(PRIZE_OV)) return A.closePrize();
  if (UI.stack.length) return back();
}

/* ---------- Gamepad (Switch-style layout: A=右, B=下, X=上, Y=左) ---------- */
const GP = {prev:[], raf:0, rep:0};
function gpLoop(){
  const pads = navigator.getGamepads ? [...navigator.getGamepads()].filter(Boolean) : []; const g = pads[0];
  if (!g){ GP.raf = 0; return; }
  const b = g.buttons.map(x => x.pressed), was = i => GP.prev[i], hit = i => b[i] && !was(i);
  if (hit(1)) pressA(); if (hit(0)) pressB(); if (hit(2)) A.ring(); if (hit(3)) openEscape();
  const now = performance.now(), ax = g.axes[0] || 0, ay = g.axes[1] || 0;
  const dir = b[12] || ay < -.6 ? 'up' : b[13] || ay > .6 ? 'down' : b[14] || ax < -.6 ? 'left' : b[15] || ax > .6 ? 'right' : '';
  if (dir && now > GP.rep){ spatial(dir); GP.rep = now + (GP.dir === dir ? 140 : 320); GP.dir = dir; } if (!dir) GP.dir = '';
  GP.prev = b; GP.raf = requestAnimationFrame(gpLoop);
}
window.addEventListener('gamepadconnected', () => { if (!GP.raf) GP.raf = requestAnimationFrame(gpLoop); banner('偵測到手把：A 確定 · B 返回 · Y 工具輪 · X 避難', '操作提示', 'gamepad'); });

/* ---------- Delegation ---------- */
function bindEvents(){
  document.addEventListener('pointerdown', e => {
    if (!PHONE) return; const r = PHONE.getBoundingClientRect(); lastPt = {x: e.clientX - r.left, y: e.clientY - r.top}; ac(); ripple(e);
    if (!FINE.matches){ const t = e.target.closest(INTERACTIVE); if (t) moveHand(t, false); }
  }, true);
  PHONE.addEventListener('pointerover', e => { if (!FINE.matches) return; const t = e.target.closest(INTERACTIVE); if (t && t !== handTarget && !t.classList.contains('hint')){ moveHand(t, true); sfx('cursor'); } });
  PHONE.addEventListener('pointerleave', () => { handTarget = null; });
  PHONE.addEventListener('focusin', e => { const t = e.target.closest(INTERACTIVE); if (t && t.matches(':focus-visible')) moveHand(t, true); });
  document.addEventListener('click', e => {
    const t = e.target.closest('[data-a]'); if (!t || t.disabled) return;
    const fn = A[t.dataset.a]; if (!fn) return;
    if (t.tagName === 'A') e.preventDefault();
    const quiet = ['crud','closeSheet','push','back','openApp','dlgTap','dlgPick','ring','ringPick','home'].includes(t.dataset.a);
    if (!quiet) sfx('tap');
    buzz(6); fn(t, e);
  });
  document.addEventListener('input', e => { const t = e.target.closest('[data-in]'); if (t && IN[t.dataset.in]) IN[t.dataset.in](t, e); });
  document.addEventListener('change', e => { const t = e.target.closest('[data-ch]'); if (t && CH[t.dataset.ch]) CH[t.dataset.ch](t, e); });
  document.addEventListener('keydown', e => {
    const t = e.target, typing = /^(INPUT|TEXTAREA|SELECT)$/.test(t.tagName) && t.type !== 'range' && t.type !== 'checkbox';
    if (e.key === 'Enter' && t.dataset && t.dataset.enter && A[t.dataset.enter]){ e.preventDefault(); A[t.dataset.enter](t, e); return; }
    if (DLG.cur){
      if (['Enter',' ','z','a'].includes(e.key)){ e.preventDefault(); pressA(); return; }
      if (['Escape','Backspace','x','b'].includes(e.key)){ e.preventDefault(); pressB(); return; }
      if (e.key === 'ArrowUp' || e.key === 'ArrowDown'){ e.preventDefault(); dlgMove(e.key === 'ArrowUp' ? -1 : 1); return; }
      return;
    }
    if (typing){ if (e.key === 'Escape'){ t.blur(); } return; }
    const arrows = {ArrowUp:'up', ArrowDown:'down', ArrowLeft:'left', ArrowRight:'right'};
    if (arrows[e.key] && t.type !== 'range'){ e.preventDefault(); spatial(arrows[e.key]); return; }
    if (RING_OV && (e.key === 'Enter' || e.key === ' ')){ e.preventDefault(); A.ringPick({dataset:{i: RING_SEL}}); return; }
    if ((e.key === 'Enter' || e.key === ' ') && t.getAttribute && t.getAttribute('role') === 'button' && t.dataset.a){ e.preventDefault(); t.click(); return; }
    if (e.key === 'Escape' || e.key === 'Backspace'){ e.preventDefault(); pressB(); return; }
    if (e.key === 'y' || e.key === 'Y'){ A.ring(); return; }
  });
  document.addEventListener('visibilitychange', () => { if (!document.hidden) tick(); });
}

/* ---------- Tick engine (1s) ---------- */
function tickDisplays(){
  $$('[data-cd]').forEach(el => { const info = cdInfo(el.dataset.cd); if (!info) return; el.textContent = 'elapsed' in info ? mmss(info.elapsed) : mmss(info.left); });
  $$('[data-ring]').forEach(el => { const info = cdInfo(el.dataset.ring); if (!info) return; const C = +el.dataset.c; el.style.strokeDashoffset = C * (info.left / info.total); });
  $$('[data-barcd]').forEach(el => { const info = cdInfo(el.dataset.barcd); if (!info) return; el.style.width = (1 - info.left / info.total) * 100 + '%'; });
  const d = $('[data-clock="date"]'), t = $('[data-clock="time"]');
  if (d || t){
    const n = new Date(), h = n.getHours();
    if (d) d.textContent = `${n.getMonth() + 1} 月 ${n.getDate()} 日 · 星期${WEEK[n.getDay()]}`;
    if (t){ const v = `${h % 12 || 12}:${pad2(n.getMinutes())}<small style="font-size:20px;margin-left:6px">${h < 12 ? 'AM' : 'PM'}</small>`; if (t.innerHTML !== v) t.innerHTML = v; }
  }
}
let lastDayCheck = todayYMD();
function tick(){
  const now = Date.now(), T = S.timers; let changed = false, rerender = false;
  if (T.pomodoro.endAt && new Date(T.pomodoro.endAt) <= now){ sfx('chord'); pomoAdvance(false); return; }
  if (T.starter.endAt && new Date(T.starter.endAt) <= now){
    T.starter.endAt = null; S.stats.starters++; award(60, 1); sfx('chord'); changed = rerender = true; onFocus(5, 'starter', T.starter.questId);
    const q = T.starter.questId ? S.quests.find(x => x.id === T.starter.questId) : null;
    nook({who:'起步鐘', text:'5 分鐘到了！你已經開始了，這是最難的一步。想停就停，想繼續也很棒。', actions: q && q.status === 'todo' ? [{label:'完成任務', fn:() => A.questDone({dataset:{id:q.id}})}, {label:'再 5 分鐘', fn:() => A.startStarter({dataset:{qid:q.id}})}, {label:'休息一下', fn:() => {}}] : [{label:'再 5 分鐘', fn:() => A.startStarter()}, {label:'休息一下', fn:() => {}}]});
  }
  T.life.forEach(t => { if (t.endAt && new Date(t.endAt) <= now){ t.endAt = null; t.pausedLeft = null; changed = rerender = true; sfx('chord'); banner(`「${t.name}」時間到囉！`, '計時器', 'timer'); } });
  S.coolingVault.forEach(v => { if (v.status === 'cooling' && !v.notified && new Date(v.unlockAt) <= now){ v.notified = true; changed = rerender = true; nook({who:'冷靜願望箱', text:`「${v.title}」冷靜期結束了。如果還想要，就去兌換吧。`, actions:[{label:'去看看', fn:() => openApp('vault')}]}); } });
  if (todayYMD() !== lastDayCheck){ lastDayCheck = todayYMD(); dailyRollover(); rerender = true; if (PERSIST.ready){ dailySnapshot(); folderAutoBackup(false); } }
  affTick(); tickEscape();
  { const r = rpgTick(now); if (r.changed) changed = true; if (r.rerender) rerender = true; }
  if (changed){ save(); checkAchievements(); }
  const busy = SHEETS.length || (document.activeElement && /^(INPUT|TEXTAREA)$/.test(document.activeElement.tagName));
  if (rerender && !busy) render(); else { tickDisplays(); if (changed){ renderNav(); renderTop(); } }
}

/* ---------- Boot ---------- */
function boot(){
  PHONE = $('#phone'); MAIN = $('#main'); TOP = $('#topbar'); NAV = $('#nav');
  PHONE.addEventListener('scroll', () => { PHONE.scrollLeft = 0; PHONE.scrollTop = 0; });
  UI.chatAs = 'me';
  bootPersist();
  applyAppMeta(); dailyRollover(); linksBoot(); { const g = guideState(); if (g.active && !g.base) guideStart(); } bindEvents(); initFx(); UI.anim = 'home'; render(true); checkAchievements();
  setInterval(tick, 1000);
  setTimeout(rpgBoot, 1200);
  const h = new Date().getHours(), n = S.profile.nickname;
  const hi = h < 5 ? `夜深了，${n}。` : h < 11 ? `早安，${n}！` : h < 18 ? `${n}，回來啦！` : `晚安，${n}。`;
  setTimeout(() => {
    if (PERSIST.boot.rescueRaw != null) return;   // 存檔救援對話優先，不再疊一段招呼
    if (!S.meta.tutorialSeen){
      say([`${hi}歡迎來到你的島嶼手機。`, '點一下 App 圖示就能打開；右下角的「B 返回」可以回到上一層。', '「Y 工具輪」收著最常用的捷徑：立即覆寫、5 分鐘起步鐘、記一筆、逃離現實……', '今天不用做很多。做到哪裡，都算數。'], {who:'Lifa'}).then(() => { S.meta.tutorialSeen = true; save(); });
    } else say(`${hi}${h < 11 ? '今天也已經被好好接住了。' : h < 18 ? '先喝一口水吧。' : '今天辛苦了，做到哪裡都算數。'}`, {who:'Lifa'});
  }, 500);
}
document.addEventListener('DOMContentLoaded', boot);
