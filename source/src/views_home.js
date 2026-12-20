/* =====================================================================
   Selectors (shared)
   ===================================================================== */
function txNet(){ return S.transactions.reduce((s, t) => s + (t.type === 'income' ? +t.amount : t.type === 'expense' ? -t.amount : 0), 0); }
function assetsTotal(){ return Math.round((S.profile.assetBaseTWD || 0) + txNet()); }
function weekStart(){ const d = new Date(); d.setHours(0, 0, 0, 0); const k = (d.getDay() + 6) % 7; d.setDate(d.getDate() - k); return d; }
function weekSpend(){ const ws = weekStart(); return S.transactions.filter(t => t.type === 'expense' && new Date(t.at) >= ws).reduce((s, t) => s + +t.amount, 0); }
function weekRatio(){ return S.settings.weeklySpendLimitTWD > 0 ? weekSpend() / S.settings.weeklySpendLimitTWD : 0; }
function domainById(id){ return S.realityDomains.find(d => d.id === id); }
function ovById(id){ return S.realityOverrides.find(o => o.id === id); }
function allAffirmations(){ return S.affirmationFolders.flatMap(f => f.items.map(i => ({...i, folderId: f.id, folder: f.name}))); }
function eventsOn(ymdStr){ return S.calendarEvents.filter(e => occurs(e, ymdStr)).sort((a, b) => (a.allDay ? '00' : a.start).localeCompare(b.allDay ? '00' : b.start)); }
function occurs(ev, d){
  if (ev.date === d) return true;
  if (!ev.repeat || ev.repeat === 'none' || d < ev.date) return false;
  if (ev.until && d > ev.until) return false;
  const diff = daysBetween(ev.date, d);
  switch (ev.repeat){
    case 'daily': return true;
    case 'weekly': return diff % 7 === 0;
    case 'monthly': return parseYMD(ev.date).getDate() === parseYMD(d).getDate();
    case 'everyN': return diff % Math.max(1, ev.repeatN | 0) === 0;
  }
  return false;
}
function ringSVG(frac, size = 58, stroke = 7, color = 'var(--c-mint)'){
  const r = (size - stroke) / 2, c = 2 * Math.PI * r;
  return `<svg viewBox="0 0 ${size} ${size}"><circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="var(--c-line)" stroke-width="${stroke}"/><circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="${color}" stroke-width="${stroke}" stroke-linecap="round" stroke-dasharray="${c}" stroke-dashoffset="${c * (1 - clamp(frac, 0, 1))}"/></svg>`;
}
function avatarHTML(){ const p = S.profile; const img = safeImg(p.avatar); return img ? `<img src="${img}" alt="">` : esc((p.nickname || 'E').slice(0, 1).toUpperCase()); }

/* =====================================================================
   Status bar · Button guide · Tool ring
   ===================================================================== */
function renderTop(){
  const p = S.profile, em = ENERGY[p.energyMode] || ENERGY.steady;
  const gi = p.genderImages.find(g => g.id === p.genderImage) || p.genderImages[0] || {name:'今日的我', color:'#9DFFB0'};
  patchHTML(TOP, `<button class="me press" data-a="push" data-p="passport" aria-label="我的護照">
      <span class="ava" style="--ava:${safeColor(p.avatarColor)}">${avatarHTML()}</span>
      <span class="me-txt"><b>${esc(p.nickname)}</b><span class="me-tags"><i class="gtag" style="--g:${safeColor(gi.color)}" title="今日心理性別形象">${esc(gi.name)}</i><i class="etag e-${p.energyMode}">${ic(em.icon)}${esc(em.short)}</i></span></span></button>
    <div class="top-r">
      <span class="cur tnum" title="鈴錢餘額">${ic('bells')}<span data-num="${p.bells}">${num(p.bells)}</span></span>
      <span class="cur tk tnum" title="扭蛋券">${ic('ticket')}<span data-num="${p.tickets}">${p.tickets}</span></span>
      <button class="btn icon sm" data-a="toggleSound" aria-label="${S.settings.sound ? '關閉音效' : '開啟音效'}">${ic(S.settings.sound ? 'sound' : 'mute')}</button>
      <button class="btn icon sm escape" data-a="escape" aria-label="逃離現實 3 分鐘">${ic('umbrella')}</button>
    </div>`);
}
function renderNav(){
  const inApp = UI.stack.length > 0;
  const ready = S.coolingVault.filter(v => v.status === 'cooling' && new Date(v.unlockAt) <= new Date()).length;
  patchHTML(NAV, `${inApp ? `<button class="gbtn" data-a="back" aria-label="返回"><span class="k">B</span>返回</button>` : `<span class="gbtn hint" aria-hidden="true"><span class="k">A</span>開啟</span>`}
    <div class="g-r"><button class="gbtn" data-a="ring" aria-label="開啟工具輪"><span class="k">Y</span>工具輪</button>
    ${inApp ? `<button class="gbtn" data-a="home" aria-label="回到手機首頁"><span class="k">${ic('home')}</span>首頁${ready ? `<span class="bd tnum">${ready}</span>` : ''}</button>` : `<button class="gbtn" data-a="escape" aria-label="逃離現實 3 分鐘"><span class="k">X</span>避難</button>`}</div>`);
}
function renderFab(){}
const RING = [
  {k:'override', l:'立即覆寫', i:'wand', ib:'var(--c-indigo)', ic:'#fff', fn:() => A.fabOverride()},
  {k:'starter', l:'5 分鐘起步', i:'bolt', ib:'var(--c-star)', ic:'#5A4300', fn:() => A.fabStarter()},
  {k:'tx', l:'快速記一筆', i:'wallet', ib:'var(--c-wood)', ic:'#fff', fn:() => A.fabTx()},
  {k:'escape', l:'逃離現實', i:'umbrella', ib:'var(--c-ice)', ic:'#0B4C52', fn:() => openEscape()},
  {k:'guild', l:'任務公會', i:'flag', ib:'var(--c-mint)', ic:'#fff', fn:() => openApp('guild')},
  {k:'gacha', l:'扭蛋機', i:'gacha', ib:'var(--c-sakura)', ic:'#5A2232', fn:() => openApp('gacha')},
  {k:'aff', l:'接收暗示', i:'bubble', ib:'var(--c-orange)', ic:'#fff', fn:() => pushAffirmation()},
  {k:'mood', l:'安全屋', i:'shield', ib:'var(--c-leaf)', ic:'#fff', fn:() => openApp('sanctuary')}
];
let RING_OV = null, RING_SEL = 0;
A.ring = () => {
  if (RING_OV) return closeRing();
  sfx('ring'); buzz(10);
  const R = 105;
  RING_OV = document.createElement('div'); RING_OV.className = 'ring-ov';
  RING_OV.innerHTML = `<div class="tring" role="menu" aria-label="工具輪">${RING.map((r, i) => { const a = -Math.PI / 2 + i * 2 * Math.PI / RING.length; return `<button class="ri ${i === RING_SEL ? 'on' : ''}" role="menuitem" style="left:${150 + R * Math.cos(a)}px;top:${150 + R * Math.sin(a)}px;--ib:${r.ib};--ic:${r.ic}" data-a="ringPick" data-i="${i}" aria-label="${r.l}">${ic(r.i)}</button>`; }).join('')}
    <button class="rc" data-a="ringPick" data-i="-1"><span id="ringLbl">${RING[RING_SEL].l}</span><small>點選項目 · 點中間關閉</small></button></div>`;
  RING_OV.addEventListener('pointerover', e => { const b = e.target.closest('.ri'); if (b) ringSel(+b.dataset.i); });
  RING_OV.addEventListener('click', e => { if (e.target === RING_OV) closeRing(); });
  PHONE.appendChild(RING_OV); requestAnimationFrame(() => RING_OV.classList.add('open'));
};
function ringSel(i){ if (!RING_OV || i === RING_SEL) return; RING_SEL = i; $$('.ri', RING_OV).forEach((b, k) => b.classList.toggle('on', k === i)); $('#ringLbl').textContent = RING[i].l; sfx('cursor'); }
function closeRing(){ if (!RING_OV) return; const o = RING_OV; RING_OV = null; o.classList.remove('open'); setTimeout(() => o.remove(), 260); }
A.ringPick = el => { const i = +el.dataset.i; closeRing(); if (i < 0) return; RING_SEL = i; setTimeout(() => RING[i].fn(), 120); };
A.home = () => go('home');

/* =====================================================================
   Phone home
   ===================================================================== */
const APPS = [
  {id:'guild', name:'任務公會', icon:'flag', color:'#3CC7B5'},
  {id:'timers', name:'計時器', icon:'timer', color:'#F5A44C'},
  {id:'override', name:'現實覆寫', icon:'wand', color:'#A58BE8'},
  {id:'calendar', name:'日曆', icon:'calendar', color:'#5EB9E8'},
  {id:'wallet', name:'記帳本', icon:'wallet', color:'#E3B52E'},
  {id:'affirm', name:'肯定語', icon:'bubble', color:'#F48C7F'},
  {id:'shop', name:'現實商城', icon:'bag', color:'#77C35B'},
  {id:'gacha', name:'扭蛋機', icon:'gacha', color:'#F49AB5'},
  {id:'pockets', name:'口袋', icon:'gift', color:'#D9A55A'},
  {id:'sanctuary', name:'安全屋', icon:'shield', color:'#5FBF8F'},
  {id:'passport', name:'護照', icon:'stamp', color:'#C98F4E'},
  {id:'escape', name:'避難小島', icon:'umbrella', color:'#4CC4C9'},
  {id:'vault', name:'冷靜箱', icon:'hourglass', color:'#66CFE0'},
  {id:'shifting', name:'Shifting', icon:'swirl', color:'#6FA3E8'},
  {id:'telekinesis', name:'念力', icon:'pinwheel', color:'#4FCBD0'},
  {id:'tarot', name:'塔羅巫術', icon:'cards', color:'#7F8CE0'},
  {id:'tulpa', name:'Tulpa', icon:'companion', color:'#F2A3BE'},
  {id:'oc', name:'OC 靈感', icon:'bulb', color:'#F7A27C'},
  {id:'crystals', name:'水晶圖鑑', icon:'gem', color:'#B39CE6'},
  {id:'settings', name:'設定', icon:'sliders', color:'#A89B86'}
];
const SUB_PAGE_PARENT = {manifestLog:'override', gachaPool:'gacha', moodHistory:'sanctuary'};
function applyAppMeta(){
  APPS.forEach(a => { if (PAGES[a.id]){ PAGES[a.id].app = a.color; PAGES[a.id].title = PAGES[a.id].title || a.name; } });
  Object.entries(SUB_PAGE_PARENT).forEach(([k, par]) => { if (PAGES[k]) PAGES[k].app = (APPS.find(a => a.id === par) || {}).color; });
}
function appBadge(id){
  switch (id){
    case 'calendar': return eventsOn(todayYMD()).length;
    case 'affirm': return UI.unreadAff;
    case 'passport': return S.meta.unseenStamps;
    case 'wallet': return S.commissions.filter(c => c.stage === '已交稿' && !c.finalPaid).length;
    case 'sanctuary': return S.profile.socialBattery < 20 ? '!' : 0;
    case 'guild': return S.profile.energyMode === 'low' ? S.quests.filter(q => q.tier === 'low' && q.status === 'todo').length : 0;
    case 'vault': return S.coolingVault.filter(v => v.status === 'cooling' && new Date(v.unlockAt) <= new Date()).length;
    case 'pockets': return S.redemptions.filter(r => !r.usedAt).length;
  }
  return 0;
}
function pickAff(){ const all = allAffirmations(); return all.length ? pick(all).text : '我已經被好好地接住了。'; }
function restoreHomePage(nav){
  const pg = $('#pager'); if (!pg) return;
  if (nav || !pg._bound) pg.scrollLeft = UI.homePage * pg.clientWidth;
  if (pg._bound) return; pg._bound = true;
  pg.addEventListener('scroll', () => { const i = Math.round(pg.scrollLeft / Math.max(1, pg.clientWidth)); if (i !== UI.homePage){ UI.homePage = i; sfx('cursor'); } $$('.pdots i').forEach((d, k) => d.classList.toggle('on', k === i)); }, {passive:true});
}
A.homePage = el => { const pg = $('#pager'); if (pg) pg.scrollTo({left: +el.dataset.i * pg.clientWidth, behavior:'smooth'}); };

function heroScene(){
  const n = new Date(), hr = n.getHours() + n.getMinutes() / 60;
  const day = hr >= 6 && hr < 18, ph = day ? (hr < 8.5 ? 'dawn' : hr < 16 ? 'day' : 'dusk') : 'night';
  const sky = {dawn:'#FFD9B0', day:'#9FE1F8', dusk:'#FFB48F', night:'#2F3573'}[ph];
  const tt = day ? (hr - 6) / 12 : ((hr >= 18 ? hr - 18 : hr + 6) / 12);
  const x = 36 + tt * 286, y = Math.min(86, 108 - Math.sin(Math.PI * tt) * 84);
  const far = {dawn:'#F2B89A', day:'#8FD9A0', dusk:'#E7967A', night:'#3C4A8C'}[ph], near = {dawn:'#7FCB6B', day:'#5CC24E', dusk:'#6BB45A', night:'#2E5C5E'}[ph], tree = {dawn:'#4FA85A', day:'#3FA84B', dusk:'#4A9A52', night:'#244C4C'}[ph];
  const cloud = (cx, cy, k, t, dl) => `<g class="cl" style="--t:${t}s;--dl:${dl}s"><g transform="translate(${cx} ${cy}) scale(${k})" fill="${ph === 'night' ? '#5A60A8' : '#fff'}" opacity="${ph === 'night' ? .7 : .95}"><rect x="-26" y="0" width="52" height="16" rx="8"/><circle cx="-6" cy="2" r="11"/><circle cx="10" cy="4" r="8"/></g></g>`;
  const stars = ph === 'night' ? [[40,24],[98,12],[160,34],[230,16],[300,30],[330,60],[70,58]].map(([a, b], i) => `<circle class="tw" cx="${a}" cy="${b}" r="1.8" fill="#FFF6C8" style="animation-delay:${i * .37}s;transform-box:fill-box;transform-origin:center"/>`).join('') : '';
  const orb = day
    ? `<g transform="translate(${x.toFixed(1)} ${y.toFixed(1)})"><circle r="30" fill="#FFE27A" opacity=".28"/><circle class="sunb" r="17" fill="#FFC93C"/></g>`
    : `<g transform="translate(${x.toFixed(1)} ${y.toFixed(1)})"><circle r="26" fill="#FFF6C8" opacity=".16"/><circle r="15" fill="#FFF3C0"/><circle cx="6" cy="-4" r="13" fill="${sky}"/></g>`;
  const bird = (dl, yy) => `<g class="bd" style="--dl:${dl}s" transform="translate(0 ${yy})"><path d="M0 0q5 -7 10 0q5 -7 10 0" fill="none" stroke="${ph === 'night' ? '#C9CCF5' : '#4A4468'}" stroke-width="2.2" stroke-linecap="round"/></g>`;
  return `<div class="hero" style="--sk:${sky}" data-ph="${ph}"><svg aria-hidden="true" viewBox="0 0 358 122" preserveAspectRatio="xMidYMid slice">
    ${stars}${orb}${cloud(40, 30, 1, 42, -8)}${cloud(220, 52, .75, 58, -30)}${ph === 'night' ? '' : bird(-4, 40) + bird(-9, 62)}
    <path d="M-10 92 Q50 52 120 82 T250 74 T380 90 V130 H-10Z" fill="${far}"/>
    <path d="M-10 108 Q70 80 150 104 T290 98 T380 106 V130 H-10Z" fill="${near}"/>
    <g transform="translate(46 98)"><rect x="-2" y="-2" width="4" height="12" rx="2" fill="#9A6B3E"/><circle cy="-10" r="12" fill="${tree}"/></g>
    <g transform="translate(312 100) scale(.85)"><rect x="-2" y="-2" width="4" height="12" rx="2" fill="#9A6B3E"/><circle cy="-10" r="12" fill="${tree}"/></g>
    <g transform="translate(262 92)"><rect x="-13" y="0" width="26" height="18" rx="2" fill="${ph === 'night' ? '#4A4E96' : '#FFF3D6'}"/><path d="M-17 1L0 -13L17 1Z" fill="#FF7366"/><rect class="win" x="-4" y="5" width="8" height="8" rx="1.5" fill="${ph === 'night' ? '#FFD25A' : '#9FD8EE'}"/></g>
  </svg>${heroOverlay(ph)}</div>`;
}
TABS.home = () => {
  const p = S.profile, h = new Date().getHours();
  if (!UI.homeAff) UI.homeAff = pickAff();
  const main = S.quests.find(q => q.id === p.mainQuestId) || S.quests.find(q => q.tier === 'main');
  const mainDone = main ? main.subtasks.filter(s => s.done).length : 0, mainTot = main ? Math.max(1, main.subtasks.length) : 1;
  const assets = assetsTotal(), goal = Math.max(1, p.savingsGoalTWD);
  const doneToday = S.quests.filter(q => q.status === 'done' && q.doneAt && q.doneAt.slice(0, 10) === new Date().toISOString().slice(0, 10)).length;
  const nextEv = eventsOn(todayYMD()).find(e => e.allDay || e.start >= `${pad2(h)}:${pad2(new Date().getMinutes())}`);
  const rec = recommendedQuests().slice(0, 3);
  const fc = i => `class="fcard ${UI.focusCard === i ? 'sel' : ''}" tabindex="0" data-a="focusCard" data-i="${i}"`;
  const pages = []; for (let i = 0; i < APPS.length; i += 12) pages.push(APPS.slice(i, i + 12));
  return `
  ${heroScene()}
  <div class="clockbox"><div class="t tnum" data-clock="time">--:--</div><div class="d" data-clock="date"></div></div>
  <button class="aff-card press" data-a="nextAff" aria-label="換一句肯定語"><span class="who">Lifa</span>${ic('sparkle')}<span><p>${esc(UI.homeAff)}</p><span class="hint">${h < 5 ? '夜深了' : h < 11 ? '早安' : h < 18 ? '午安' : '晚安'}，${esc(p.nickname)}。點一下換一句</span></span><span class="nx"></span></button>
  ${rpgStrip()}

  <div class="pager mt3" id="pager">${pages.map(pg => `<div class="pg"><div class="app-grid">${pg.map(a => { const b = appBadge(a.id); return `<button class="app" data-a="openApp" data-p="${a.id}"><span class="tile" style="--tb:${a.color}">${ic(a.icon)}</span>${esc(a.name)}${b ? `<span class="dot tnum">${b}</span>` : ''}</button>`; }).join('')}</div></div>`).join('')}</div>
  <div class="pdots">${pages.map((_, i) => `<button class="sr-only" data-a="homePage" data-i="${i}">第 ${i + 1} 頁</button><i class="${i === UI.homePage ? 'on' : ''}"></i>`).join('')}</div>

  <div class="sec"><h2>今日焦點</h2><span class="xs faint">左右滑動</span></div>
  <div class="hscroll">
    <div ${fc(0)}>
      <div class="fhead">${ic('flag')}進行中的主線目標</div>
      ${main ? `<div class="b wrap" style="font-size:17px;line-height:1.4">${esc(main.title)}</div>
      <div class="bar mt3" style="--bc:var(--c-orange)"><i style="width:${mainDone / mainTot * 100}%"></i></div>
      <div class="row between xs muted mt2"><span>${mainDone}/${main.subtasks.length || 0} 個里程碑</span><span class="price">${ic('bells')}+${num(main.rewardBells)}</span></div>
      <div class="btn-row mt3"><button class="btn sm soft" data-a="gotoQuest" data-tier="main">${ic('chev')}查看</button><button class="btn sm ghost" data-a="pickMain">${ic('refresh')}換一個</button></div>`
      : `<p class="muted sm">還沒有主線目標。</p><button class="btn sm primary mt3" data-a="crud" data-s="quest" data-preset='{"tier":"main"}'>${ic('plus')}設定主線</button>`}
    </div>
    <div ${fc(1)}>
      <div class="fhead">${ic('bolt')}今日能量檔位</div>
      <div class="energy-btns">${Object.entries(ENERGY).map(([k, e]) => `<button class="${k} ${p.energyMode === k ? 'on' : ''}" data-a="energy" data-k="${k}">${ic(e.icon)}${esc(e.short)}</button>`).join('')}</div>
      <p class="xs muted mt3">${esc(ENERGY[p.energyMode].tip)}</p>
    </div>
    <div ${fc(2)}>
      <div class="fhead">${ic('bells')}存款里程碑</div>
      <div class="row between"><span class="tnum b" style="font-size:28px;color:var(--c-wood-ink);font-family:Fredoka,var(--font)">${money(assets)}</span><span class="xs muted tnum">目標 ${money(goal)}</span></div>
      <div class="bar mt2 striped" style="--bc:var(--c-leaf);height:14px"><i style="width:${clamp(assets / goal * 100, 0, 100)}%"></i>${[.2, .5, .8].map(m => `<span class="mark" style="left:${m * 100}%"></span>`).join('')}</div>
      <p class="xs muted mt2">${assets >= goal ? '已經達標了！飯店券的存款門檻亮起來了。' : `再 ${money(goal - assets)} 就到了，每一塊都算數。`}</p>
      <div class="btn-row mt2"><button class="btn sm soft" data-a="editSavings">${ic('edit')}修改存款與目標</button></div>
    </div>
    <div ${fc(3)}>
      <div class="fhead">${ic('sun')}今日小結</div>
      <div class="row gap4"><div class="mini-ring">${ringSVG(Math.min(1, doneToday / 5), 58, 7, 'var(--c-orange)')}<b class="tnum">${doneToday}</b></div>
        <div class="col" style="gap:2px"><span class="b">今天完成 ${doneToday} 個任務</span><span class="xs muted">沒完成的都在「改天再試」，不扣分。</span></div></div>
      <div class="divider"></div>
      <div class="xs muted">下一個行程</div>
      <div class="b sm wrap">${nextEv ? `${esc(nextEv.allDay ? '整天' : nextEv.start)} · ${esc(nextEv.title)}` : '今天剩下的時間都是你的'}</div>
    </div>
  </div>

  ${rec.length ? `<div class="sec"><h2>${p.energyMode === 'low' ? '1～5 分鐘就好' : p.energyMode === 'surge' ? '適合導流的創作任務' : '推薦給現在的你'}</h2><button class="btn sm ghost" data-a="openApp" data-p="guild">全部 ${ic('chev')}</button></div>
  <div class="list">${rec.map(q => `<div class="li"><button class="qcheck" data-a="questDone" data-id="${q.id}" aria-label="完成 ${esc(q.title)}">${ic('check')}</button><div class="grow"><div class="t wrap">${esc(q.title)}</div><div class="s">${q.durationMin ? q.durationMin + ' 分鐘 · ' : ''}+${q.rewardBells} 鈴錢${q.rewardTickets ? ` · +${q.rewardTickets} 券` : ''}</div></div></div>`).join('')}</div>` : ''}`;
};
A.openApp = el => openApp(el.dataset.p);
A.focusCard = el => { UI.focusCard = +el.dataset.i; $$('.fcard').forEach((c, i) => c.classList.toggle('sel', i === UI.focusCard)); };
A.nextAff = () => { const all = allAffirmations(); if (all.length > 1){ let n; do { n = pick(all).text; } while (n === UI.homeAff); UI.homeAff = n; } sfx('pop'); render(); const p_ = $('.aff-card p'); if (p_) anim(p_, [{opacity: 0, transform: 'translateY(10px) scale(.96)'}, {opacity: 1, transform: 'none'}], {duration: 520, easing: E_POP}); };
A.energy = el => { S.profile.energyMode = el.dataset.k; sfx('xylo'); commit(); toast(ENERGY[el.dataset.k].tip, ENERGY[el.dataset.k].name); };
A.pickMain = () => {
  const mains = S.quests.filter(q => q.tier === 'main' && q.status !== 'done'); if (!mains.length) return toast('目前沒有其他主線目標。');
  const i = mains.findIndex(q => q.id === S.profile.mainQuestId); S.profile.mainQuestId = mains[(i + 1) % mains.length].id; commit();
};
A.gotoQuest = el => { UI.questTier = el.dataset.tier; openApp('guild'); };
A.editSavings = () => openForm({title:'存款里程碑', icon:'bells', note:'修改「目前存款」會同步校正記帳本的可用資產，收支紀錄不受影響。',
  fields:[{k:'cur', label:'目前存款（NT$）', type:'number', min:0}, {k:'goal', label:'目標值（NT$）', type:'number', min:1}],
  value:{cur: assetsTotal(), goal: S.profile.savingsGoalTWD},
  onSave: v => { S.profile.assetBaseTWD = v.cur - txNet(); S.profile.savingsGoalTWD = Math.max(1, v.goal); commit(); }});

/* =====================================================================
   Quests guild
   ===================================================================== */
const TIERS = [['daily','今日任務','sun'], ['weekly','每週挑戰','calendar'], ['main','主線目標','flag'], ['low','低能量微任務','battery']];
function recommendedQuests(){
  const m = S.profile.energyMode;
  let qs = S.quests.filter(q => q.status === 'todo' && (q.energyFit || []).includes(m));
  if (m === 'low') qs = qs.filter(q => q.tier === 'low' || q.durationMin <= 5);
  return qs.sort((a, b) => (a.durationMin || 99) - (b.durationMin || 99));
}
PAGES.guild = {title:'任務公會', icon:'flag', render:() => viewGuild()};
PAGES.timers = {title:'番茄與計時', icon:'timer', render:() => viewTimers()};
function viewGuild(){
  const m = S.profile.energyMode, e = ENERGY[m];
  const recIds = new Set(recommendedQuests().map(q => q.id));
  const tierQs = S.quests.filter(q => q.tier === UI.questTier);
  const order = q => (q.status === 'todo' ? (recIds.has(q.id) ? 0 : 1) : q.status === 'done' ? 2 : 3);
  const list = tierQs.filter(q => q.status !== 'later').sort((a, b) => order(a) - order(b));
  const later = tierQs.filter(q => q.status === 'later');
  return `
  <div class="card ${m === 'low' ? 'ice' : m === 'surge' ? 'indigo' : 'leaf'} tight">
    <div class="row"><span class="ico" style="width:42px;height:42px;border-radius:14px;display:grid;place-items:center;background:var(--c-surface)">${ic(e.icon)}</span>
      <div class="grow"><div class="b">${esc(e.name)}</div><div class="xs muted">${esc(e.tip)}</div></div></div>
    <div class="chips mt3">${Object.entries(ENERGY).map(([k, x]) => `<button class="chip ${m === k ? 'on' : ''}" data-a="energy" data-k="${k}">${ic(x.icon)}${esc(x.short)}</button>`).join('')}</div>
  </div>
  <div class="chips scroll mt3">${TIERS.map(([k, l, i]) => { const n = S.quests.filter(q => q.tier === k && q.status === 'todo').length; return `<button class="chip ${UI.questTier === k ? 'on' : ''}" data-a="qtier" data-k="${k}">${ic(i)}${l}<span class="cnt tnum">${n}</span></button>`; }).join('')}</div>
  <div class="mt2">${list.length ? list.map(q => questCard(q, recIds.has(q.id))).join('') : `<div class="empty">${ic('leaf')}這一區目前空空的，很適合休息。</div>`}</div>
  <button class="add-tile" data-a="crud" data-s="quest" data-preset='${esc(JSON.stringify({tier: UI.questTier}))}'>${ic('plus')}新增${esc(TIERS.find(t => t[0] === UI.questTier)[1])}</button>
  ${later.length ? `<div class="sec"><h2>改天再試籃</h2><span class="xs faint">零懲罰 · 想做再拿回來</span></div>${later.map(q => questCard(q, false)).join('')}` : ''}`;
}
function questCard(q, rec){
  const ov = q.linkedOverrideId ? ovById(q.linkedOverrideId) : null;
  const dm = ov ? domainById(ov.domainId) : null;
  const recLabel = S.profile.energyMode === 'low' ? '低門檻推薦' : S.profile.energyMode === 'surge' ? '導流推薦' : '推薦';
  return `<article class="quest ${q.status} ${rec && q.status === 'todo' ? 'rec' : ''}" data-rec="${recLabel}">
    <button class="qcheck" data-a="${q.status === 'done' ? 'questUndo' : 'questDone'}" data-id="${q.id}" aria-label="${q.status === 'done' ? '取消完成' : '完成'}：${esc(q.title)}">${ic('check')}</button>
    <div class="grow">
      <div class="qtitle">${esc(q.title)}</div>
      <div class="qmeta">${q.durationMin ? `<span class="tag">${ic('clock')}${q.durationMin} 分</span>` : ''}<span class="tag wood">${ic('bells')}+${num(q.rewardBells)}</span>${q.rewardTickets ? `<span class="tag indigo">${ic('ticket')}+${q.rewardTickets}</span>` : ''}${q.category ? `<span class="tag">${esc(q.category)}</span>` : ''}${ov ? `<span class="tag mint" title="完成會為這個顯化參數加成">${ic('sparkle')}${esc(ov.label.slice(0, 8))}</span>` : ''}</div>
      ${q.subtasks && q.subtasks.length ? `<div class="subs">${q.subtasks.map(s => `<button class="sub ${s.done ? 'on' : ''}" data-a="subToggle" data-id="${q.id}" data-sid="${s.id}"><span class="mc">${ic('check')}</span><span class="wrap">${esc(s.text)}</span></button>`).join('')}</div>` : ''}
      ${q.note ? `<p class="qnote">${esc(q.note)}</p>` : ''}
      <div class="qact">
        ${q.status === 'todo' ? `<button class="btn sm soft" data-a="startStarter" data-qid="${q.id}">${ic('bolt')}5 分鐘起步</button><button class="btn sm ghost" data-a="questLater" data-id="${q.id}">${ic('leaf')}改天再試</button>` : ''}
        ${q.status === 'later' ? `<button class="btn sm soft" data-a="questBack" data-id="${q.id}">${ic('refresh')}放回清單</button>` : ''}
        <button class="btn sm ghost" data-a="crud" data-s="quest" data-id="${q.id}">${ic('edit')}編輯</button>
      </div>
    </div>
    ${q.status === 'done' ? `<span class="stamp-done">完成 ${esc(fmtDT(q.doneAt, false))}</span>` : ''}
  </article>`;
}
A.qtier = el => { UI.questTier = el.dataset.k; render(); };
A.questDone = el => {
  const q = S.quests.find(x => x.id === el.dataset.id); if (!q || q.status === 'done') return;
  q.status = 'done'; q.doneAt = nowISO(); (q.subtasks || []).forEach(s => s.done = true);
  S.stats.questsDone++; if (q.tier === 'low') S.stats.lowDone++;
  const bonus = S.profile.energyMode === 'low' && q.tier === 'low' ? Math.round(q.rewardBells * .25) : 0;
  award(q.rewardBells + bonus, q.rewardTickets);
  const ov = q.linkedOverrideId ? ovById(q.linkedOverrideId) : null;
  if (ov){ const step = ov.unit === '%' ? 1 : (ov.step || 1); ov.currentValue = clamp(+(ov.currentValue + (ov.targetValue >= ov.currentValue ? step : -step)).toFixed(2), Math.min(ov.min, ov.max), Math.max(ov.min, ov.max)); ov.updatedAt = nowISO(); }
  commit();
  banner(`「${q.title}」完成！+${q.rewardBells + bonus} 鈴錢${q.rewardTickets ? `、+${q.rewardTickets} 券` : ''}`, '任務公會', 'flag'); if (bonus || ov) nook({who:'任務公會', text:`${bonus ? `低電量也做到了，額外加碼 ${bonus} 鈴錢。` : ''}${ov ? `「${ov.label}」+${ov.unit === '%' ? '1%' : ov.step || 1}。` : ''}`, icon:'sparkle'});
};
A.questUndo = el => { const q = S.quests.find(x => x.id === el.dataset.id); if (!q) return; q.status = 'todo'; q.doneAt = ''; S.profile.bells = Math.max(0, S.profile.bells - q.rewardBells); S.profile.tickets = Math.max(0, S.profile.tickets - q.rewardTickets); S.stats.questsDone = Math.max(0, S.stats.questsDone - 1); commit(); };
A.questLater = el => { const q = S.quests.find(x => x.id === el.dataset.id); q.status = 'later'; commit(); toast('放進改天再試籃了。沒關係，今天的你已經很努力。'); };
A.questBack = el => { const q = S.quests.find(x => x.id === el.dataset.id); q.status = 'todo'; commit(); };
A.subToggle = el => {
  const q = S.quests.find(x => x.id === el.dataset.id); const s = q && q.subtasks.find(x => x.id === el.dataset.sid); if (!s) return;
  s.done = !s.done; if (s.done){ award(10, 0); } sfx('pop');
  if (q.subtasks.every(x => x.done) && q.status === 'todo'){ save(); render(); nook({text:'子任務都勾完了！要把整個任務蓋上完成章嗎？', actions:[{label:'蓋章完成', fn:() => A.questDone({dataset:{id:q.id}})}, {label:'等等', cls:'ghost', fn:() => {}}]}); return; }
  commit();
};
SCHEMA.quest = {
  name:'任務', prefix:'q', icon:'flag', list:() => S.quests,
  defaults:() => ({tier:'daily', category:'自我照顧', durationMin:5, rewardBells:100, rewardTickets:0, linkedOverrideId:'', status:'todo', subtasks:[], note:'', energyFit:['steady'], doneAt:''}),
  fields:() => [
    {k:'title', label:'任務名稱', required:true, ph:'例如：把桌上一個杯子拿去洗'},
    {k:'tier', label:'分類', type:'pick', options:TIERS.map(t => ({v:t[0], l:t[1]}))},
    {k:'energyFit', label:'適合的能量檔位', type:'chips', options:Object.entries(ENERGY).map(([k, e]) => ({v:k, l:e.short}))},
    {k:'category', label:'類別標籤', ph:'自我照顧 / 畫畫 / 毛孩…'},
    {k:'durationMin', label:'預估分鐘', type:'number', min:0, step:1},
    {k:'rewardBells', label:'獎勵鈴錢', type:'number', min:0, step:10},
    {k:'rewardTickets', label:'獎勵扭蛋券', type:'number', min:0, step:1},
    {k:'linkedOverrideId', label:'綁定顯化參數加成', type:'select', options:() => [{v:'', l:'（不綁定）'}, ...S.realityOverrides.map(o => ({v:o.id, l:`${domainById(o.domainId)?.name || ''}｜${o.label}`}))]},
    {k:'subtasks', label:'子任務（拆成 1～5 分鐘）', type:'sublist'},
    {k:'note', label:'溫柔備註', type:'textarea'}
  ],
  onDeleted:item => { if (S.profile.mainQuestId === item.id) S.profile.mainQuestId = ''; }
};

/* =====================================================================
   Timers hub
   ===================================================================== */
function phaseTotal(p){ return (p.phase === 'work' ? p.work : p.brk) * 60000; }
function tLeft(t, total){ return t.endAt ? Math.max(0, new Date(t.endAt) - Date.now()) : (t.pausedLeft ?? total); }
function cdInfo(key){
  const T = S.timers;
  if (key === 'pomo'){ const p = T.pomodoro, tot = phaseTotal(p); return {left: tLeft(p, tot), total: tot, run: !!p.endAt}; }
  if (key === 'starter'){ const tot = 300000; return {left: T.starter.endAt ? tLeft(T.starter, tot) : tot, total: tot, run: !!T.starter.endAt}; }
  if (key.startsWith('life:')){ const t = T.life.find(x => x.id === key.slice(5)); if (!t) return null; const tot = t.minutes * 60000; return {left: tLeft(t, tot), total: tot, run: !!t.endAt}; }
  if (key === 'sw:forcing'){ const f = T.forcing; return {elapsed: f.startAt ? Date.now() - new Date(f.startAt) : 0, run: !!f.startAt}; }
  if (key === 'sw:tk'){ const f = T.tk; return {elapsed: f.startAt ? Date.now() - new Date(f.startAt) : 0, run: !!f.startAt}; }
  if (key.startsWith('cool:')){ const v = S.coolingVault.find(x => x.id === key.slice(5)); if (!v) return null; const tot = new Date(v.unlockAt) - new Date(v.lockedAt); return {left: Math.max(0, new Date(v.unlockAt) - Date.now()), total: tot, run: true}; }
  return null;
}
function viewTimers(){
  const T = S.timers, p = T.pomodoro, st = T.starter;
  const R = 92, C = 2 * Math.PI * R;
  const presets = [[25, 5], [45, 15], [50, 10]];
  const isPreset = presets.some(([w, b]) => w === p.work && b === p.brk);
  const idle = !p.endAt && p.pausedLeft == null && p.phase === 'work' && p.cycle === 1;
  const q = p.questId ? S.quests.find(x => x.id === p.questId) : null;
  return `
  <div class="card note starter">
    <div class="eyebrow">ADHD 起步鐘</div>
    ${st.endAt ? `<button class="starter-btn" data-a="stopStarter" aria-label="停止起步鐘"><span class="big tnum" data-cd="starter">05:00</span><span class="sm">做得很好，繼續就好</span></button>
      <button class="btn sm ghost" data-a="stopStarter">${ic('stop')}現在就停也完全沒問題</button>`
    : `<button class="starter-btn" data-a="startStarter">${ic('bolt')}<span class="big tnum">5</span><span class="sm">分鐘啟動鐘</span></button>
      <p class="sm muted">只要開始 5 分鐘。時間到想停就停，開始本身就值得獎勵。</p>`}
  </div>

  <div class="sec"><h2>番茄鐘</h2><span class="tag ${p.phase === 'work' ? 'sakura' : 'leaf'}">${p.phase === 'work' ? '專注中' : '休息中'} · 第 ${p.cycle}/${p.cycles} 輪</span></div>
  <div class="card">
    <div class="ring-wrap"><svg viewBox="0 0 210 210"><circle class="ring-bg" cx="105" cy="105" r="${R}"/><circle class="ring-fg" cx="105" cy="105" r="${R}" stroke-dasharray="${C}" data-ring="pomo" data-c="${C}" style="--rc:${p.phase === 'work' ? 'var(--c-mint)' : 'var(--c-leaf)'}"/></svg>
      <div class="ring-c"><span class="t tnum" data-cd="pomo">${pad2(p.work)}:00</span><span class="xs muted mt2">${q ? esc(q.title.slice(0, 14)) : (p.phase === 'work' ? '專注一下下' : '喝口水、伸個懶腰')}</span></div></div>
    <div class="chips" style="justify-content:center">${presets.map(([w, b]) => `<button class="chip ${p.work === w && p.brk === b ? 'on' : ''}" data-a="pomoPreset" data-w="${w}" data-b="${b}" ${idle ? '' : 'disabled'}>${w}/${b}</button>`).join('')}<button class="chip ${!isPreset ? 'on' : ''}" data-a="pomoCustom" ${idle ? '' : 'disabled'}>${ic('sliders')}自訂</button></div>
    ${!isPreset && idle ? `<div class="row between mt3 wrapr"><div class="stepper"><button data-a="pomoStep" data-k="work" data-d="-5" aria-label="減少專注分鐘">−</button><b class="tnum">${p.work}</b><button data-a="pomoStep" data-k="work" data-d="5" aria-label="增加專注分鐘">+</button><span class="xs muted">專注</span></div>
      <div class="stepper"><button data-a="pomoStep" data-k="brk" data-d="-1" aria-label="減少休息分鐘">−</button><b class="tnum">${p.brk}</b><button data-a="pomoStep" data-k="brk" data-d="1" aria-label="增加休息分鐘">+</button><span class="xs muted">休息</span></div></div>` : ''}
    <div class="row between mt3"><span class="sm b">循環數</span><div class="stepper"><button data-a="pomoStep" data-k="cycles" data-d="-1" aria-label="減少循環">−</button><b class="tnum">${p.cycles}</b><button data-a="pomoStep" data-k="cycles" data-d="1" aria-label="增加循環">+</button></div></div>
    <label class="field mt3"><span>綁定任務（結算時一起發獎勵）</span><select data-ch="pomoQuest"><option value="">（不綁定）</option>${S.quests.filter(x => x.status === 'todo').map(x => `<option value="${x.id}" ${x.id === p.questId ? 'selected' : ''}>${esc(x.title)}</option>`).join('')}</select></label>
    <div class="btn-row mt4">
      ${p.endAt ? `<button class="btn" data-a="pomoPause">${ic('pause')}暫停</button>` : `<button class="btn primary big" data-a="pomoStart">${ic('play')}${idle ? '開始專注' : '繼續'}</button>`}
      ${!idle ? `<button class="btn ghost" data-a="pomoSkip">${ic('chev')}跳過這段</button><button class="btn ghost" data-a="pomoReset">${ic('refresh')}重設</button>` : ''}
    </div>
  </div>

  <div class="sec"><h2>生活計時卡</h2><span class="xs faint">可同時倒數</span></div>
  <div class="tgrid">${T.life.map(t => { const info = cdInfo('life:' + t.id); return `<div class="tcardx ${t.endAt ? 'run' : ''}" style="--tcc:${safeColor(t.color)}">
      <div class="nm"><i></i><span class="ellipsis grow">${esc(t.name)}</span><button class="btn icon sm ghost" data-a="crud" data-s="lifeTimer" data-id="${t.id}" aria-label="編輯 ${esc(t.name)}">${ic('edit')}</button></div>
      <div class="tt tnum" data-cd="life:${t.id}">${mmss(info.left)}</div>
      <div class="bar thin" style="--bc:${safeColor(t.color)}"><i data-barcd="life:${t.id}" style="width:${(1 - info.left / info.total) * 100}%"></i></div>
      <div class="row">${t.endAt ? `<button class="btn sm grow" data-a="lifePause" data-id="${t.id}">${ic('pause')}暫停</button>` : `<button class="btn sm primary grow" data-a="lifeStart" data-id="${t.id}">${ic('play')}${t.pausedLeft != null ? '繼續' : '開始'}</button>`}<button class="btn icon sm ghost" data-a="lifeReset" data-id="${t.id}" aria-label="重設">${ic('refresh')}</button></div>
    </div>`; }).join('')}</div>
  <button class="add-tile" data-a="crud" data-s="lifeTimer">${ic('plus')}新增生活計時卡</button>`;
}
A.startStarter = el => {
  S.timers.starter.endAt = new Date(Date.now() + 300000).toISOString(); S.timers.starter.questId = el?.dataset?.qid || '';
  save(); sfx('xylo'); if (curApp() !== 'timers') openApp('timers'); else render();
  toast('5 分鐘啟動鐘開始了。只要開始，就已經贏了。');
};
A.stopStarter = () => { const el = S.timers.starter.endAt ? Date.now() - (new Date(S.timers.starter.endAt) - 300000) : 0; S.timers.starter.endAt = null; if (el > 60000){ award(30, 0); toast('有開始就有獎勵，辛苦了。'); } commit(); };
A.pomoPreset = el => { const p = S.timers.pomodoro; p.work = +el.dataset.w; p.brk = +el.dataset.b; commit(); };
A.pomoCustom = () => { const p = S.timers.pomodoro; if ([25, 45, 50].includes(p.work)) p.work = 30; commit(); };
A.pomoStep = el => { const p = S.timers.pomodoro, k = el.dataset.k, d = +el.dataset.d; const lim = {work:[5, 180], brk:[1, 60], cycles:[1, 12]}[k]; p[k] = clamp(p[k] + d, lim[0], lim[1]); if (p.cycle > p.cycles) p.cycle = p.cycles; commit(); };
CH.pomoQuest = el => { S.timers.pomodoro.questId = el.value; save(); };
A.pomoStart = () => { const p = S.timers.pomodoro; p.endAt = new Date(Date.now() + (p.pausedLeft ?? phaseTotal(p))).toISOString(); p.pausedLeft = null; sfx('xylo'); commit(); };
A.pomoPause = () => { const p = S.timers.pomodoro; p.pausedLeft = tLeft(p, phaseTotal(p)); p.endAt = null; commit(); };
A.pomoReset = () => { Object.assign(S.timers.pomodoro, {phase:'work', cycle:1, endAt:null, pausedLeft:null}); commit(); };
A.pomoSkip = () => pomoAdvance(true);
function pomoAdvance(skipped){
  const p = S.timers.pomodoro;
  if (p.phase === 'work'){
    if (!skipped){
      S.stats.pomodoros++; const q = p.questId ? S.quests.find(x => x.id === p.questId) : null; award(100, 0);
      nook({who:'番茄鐘結算', text:`第 ${p.cycle} 輪專注完成！+100 鈴錢。${q && q.status === 'todo' ? `要順便把「${q.title}」蓋上完成章嗎？` : '去喝口水、看看遠方吧。'}`,
        actions: q && q.status === 'todo' ? [{label:'完成任務', fn:() => A.questDone({dataset:{id:q.id}})}, {label:'還沒', cls:'ghost', fn:() => {}}] : [{label:'好的', fn:() => {}}]});
    }
    p.phase = 'break'; p.endAt = skipped ? null : new Date(Date.now() + p.brk * 60000).toISOString(); p.pausedLeft = null;
  } else {
    if (p.cycle >= p.cycles){ Object.assign(p, {phase:'work', cycle:1, endAt:null, pausedLeft:null}); if (!skipped){ award(0, 1); nook({who:'番茄鐘結算', text:'全部循環完成了！送你一張扭蛋券。'}); } }
    else { p.cycle++; p.phase = 'work'; p.endAt = skipped ? null : new Date(Date.now() + p.work * 60000).toISOString(); p.pausedLeft = null; if (!skipped) toast('休息結束，下一輪專注開始。'); }
  }
  commit();
}
A.lifeStart = el => { const t = S.timers.life.find(x => x.id === el.dataset.id); t.endAt = new Date(Date.now() + (t.pausedLeft ?? t.minutes * 60000)).toISOString(); t.pausedLeft = null; sfx('xylo'); commit(); };
A.lifePause = el => { const t = S.timers.life.find(x => x.id === el.dataset.id); t.pausedLeft = tLeft(t, t.minutes * 60000); t.endAt = null; commit(); };
A.lifeReset = el => { const t = S.timers.life.find(x => x.id === el.dataset.id); t.endAt = null; t.pausedLeft = null; commit(); };
SCHEMA.lifeTimer = {
  name:'生活計時卡', prefix:'tm', icon:'timer', list:() => S.timers.life,
  defaults:() => ({name:'', minutes:10, color:'#0CC6B8', endAt:null, pausedLeft:null}),
  fields:() => [{k:'name', label:'名稱', required:true, ph:'例如：敷面膜'}, {k:'minutes', label:'分鐘', type:'number', min:1, step:1}, {k:'color', label:'顏色', type:'color'}],
  onSaved:item => { if (item){ item.endAt = null; item.pausedLeft = null; } }
};
