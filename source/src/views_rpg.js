/* =====================================================================
   MMORPG 介面：六階任務 · 賽季通行證 · Boss · 技能樹 · 工坊 · 遠征 · 信箱 · 木板 · 轉盤 · 吟遊詩人 · 集章 · 稱號 · 創世調校
   全部都走 Universal CRUD（SCHEMA + crud()），並且零懲罰。
   ===================================================================== */
const ew = p => (+p.weight || 0) * (((RR().rarityScale || {})[p.rarity]) ?? 1);
const sec = (t, right = '') => `<div class="sec"><h2>${t}</h2>${right}</div>`;
const emptyBox = (icon, t) => `<div class="empty">${ic(icon)}${t}</div>`;
const barHTML = (pct, color = 'var(--c-mint)', cls = '') => `<div class="bar ${cls}" style="--bc:${color}"><i style="width:${clamp(pct, 0, 100)}%"></i></div>`;
const seasonDaysLeft = () => { const k = seasonOf().key; let d = new Date(), n = 0; while (seasonOf(d).key === k && n < 120){ d = new Date(d.getTime() + 864e5); n++; } return n; };

/* ---------- 新 App 註冊與排序 ---------- */
APPS.push(
  {id:'pass', name:'季節通行證', icon:'crown', color:'#F2B23A'}, {id:'boss', name:'Boss 討伐', icon:'sword', color:'#EF6F61'},
  {id:'skills', name:'技能樹', icon:'tree', color:'#5CC24E'}, {id:'craft', name:'鍊金工坊', icon:'hammer', color:'#D98F3E'},
  {id:'expedition', name:'心靈遠征', icon:'compass', color:'#4FB6E8'}, {id:'mailbox', name:'神秘信箱', icon:'mail', color:'#F28FB0'},
  {id:'bounty', name:'公會木板', icon:'pin', color:'#B9824A'}, {id:'fortune', name:'神社轉盤', icon:'wheel', color:'#8E7BEF'},
  {id:'chronicle', name:'吟遊詩人', icon:'scroll', color:'#C9A24A'}, {id:'stamps', name:'永久集章', icon:'stamp', color:'#17C3AD'},
  {id:'titles', name:'稱號機', icon:'tag', color:'#7C83FD'}, {id:'genesis', name:'創世調校', icon:'sliders', color:'#9A8FB5'}
);
(function sortApps(){
  const order = ['guild', 'timers', 'override', 'pass', 'boss', 'skills', 'calendar', 'wallet', 'affirm', 'shop', 'gacha', 'pockets',
    'craft', 'expedition', 'mailbox', 'bounty', 'fortune', 'chronicle', 'stamps', 'titles', 'sanctuary', 'passport', 'escape', 'vault',
    'shifting', 'telekinesis', 'tarot', 'tulpa', 'oc', 'crystals', 'genesis', 'settings'];
  APPS.sort((a, b) => (order.indexOf(a.id) + 99) % 99 - (order.indexOf(b.id) + 99) % 99);
})();
Object.assign(SUB_PAGE_PARENT, {});
const _appBadge = appBadge;
appBadge = function(id){
  ensureDay();
  switch (id){
    case 'mailbox': return unreadMail();
    case 'pass': return S.seasonPass.levels.filter(l => l.lv <= passLevel() && !S.seasonPass.claimed.includes(l.id)).length;
    case 'expedition': return S.expeditions.filter(e => e.run && e.run.state === 'ready').length;
    case 'guild': { const t = S.tierState; return (t.chestState === 'ready' ? 1 : 0) + _appBadge(id) * 1 || 0; }
    case 'boss': return targetBoss() ? 0 : 0;
    case 'bounty': return S.guildBounties.filter(b => b.status === 'accepted').length;
    case 'stamps': return S.loginStamp.milestones.filter(m => !m.claimed && S.loginStamp.total >= m.at).length;
    case 'craft': return S.craftingRecipes.filter(canCraft).length;
    case 'fortune': return S.fortuneWheel.omikuji.lastDraw === todayYMD() ? 0 : 1;
  }
  return _appBadge(id);
};
const _cdInfo = cdInfo;
cdInfo = function(key){
  if (key.startsWith('ex:')){ const e = S.expeditions.find(x => x.id === key.slice(3)); if (!e || !e.run) return null; const tot = e.minutes * 60000, left = Math.max(0, new Date(e.run.endAt) - Date.now()); return {left, total: tot, run: true}; }
  return _cdInfo(key);
};

/* =====================================================================
   首頁：今日冒險列（印章、寶箱、通行證、星輝印章、Boss）
   ===================================================================== */
function rpgStrip(){
  ensureDay(); const T = S.tierState, b = targetBoss(), lv = passLevel(), need = RR().expPerLevel, into = S.seasonPass.exp % need, fa = activeFate();
  const chestTxt = {locked:'做 1 件就開', ready:'可以開了！', opened:'今天開過了'}[T.chestState];
  return `<div class="rpg-strip">
    <button class="rs ${T.stamped ? 'on' : ''}" data-a="openApp" data-p="guild" aria-label="今日印章">${ic('stamp')}<span><b>今日印章</b><small>${T.stamped ? `已蓋 ${T.stamped} 枚` : '任意完成 1 件'}</small></span></button>
    <button class="rs chest ${T.chestState}" data-a="chestOpen" aria-label="每日寶箱">${ic('chest')}<span><b>每日寶箱</b><small>${chestTxt}</small></span></button>
    <button class="rs" data-a="openApp" data-p="pass" aria-label="季節通行證">${ic('crown')}<span><b>Lv.${lv}</b><small>${seasonOf().name}</small>${barHTML(into / need * 100, 'var(--c-star)', 'thin')}</span></button>
    <button class="rs" data-a="openApp" data-p="genesis" aria-label="星輝印章">${ic('star')}<span><b class="tnum" data-num="${S.currencies.starSeals.count}">${S.currencies.starSeals.count}</b><small>星輝印章</small></span></button>
  </div>
  ${fa && fa.a.accepted ? `<div class="card tight fate-card mt3"><div class="row">${ic(fa.f.kind === 'pigeon' ? 'send' : 'balloon')}<div class="grow"><div class="b wrap">${esc(fa.f.title)}</div><div class="xs muted">奇遇進行中 · 做完再回來蓋章就好</div></div></div><div class="btn-row mt2"><button class="btn sm primary grow" data-a="fateDone">${ic('check')}做完了</button><button class="btn sm ghost" data-a="fateDrop">放下</button></div></div>` : ''}
  ${b ? `<button class="boss-mini press mt3" data-a="openApp" data-p="boss" aria-label="前往討伐 ${esc(b.name)}"><span class="bm-art">${monsterSVG(b.shape, b.color, 'idle', 54)}</span><span class="grow"><b>${esc(b.name)}</b>${barHTML(b.hp / b.hpMax * 100, 'var(--c-coral)', 'thin')}<small class="tnum">HP ${b.hp}/${b.hpMax}${b.unit === 'min' ? ' 分鐘' : ' 步'} · 永不回血</small></span>${ic('chev')}</button>` : ''}`;
}
A.chestOpen = () => {
  ensureDay(); const T = S.tierState;
  if (T.chestState === 'locked') return banner('任意完成 1 件任務蓋章，每日寶箱就會打開', '每日日課', 'chest');
  if (T.chestState === 'opened') return banner('今天的寶箱已經開過了，明天見！', '每日日課', 'chest');
  sfx('open'); const sh = sheet(`<div class="sheet-h"><h3>每日寶箱 · 3 選 1</h3></div><p class="xs muted center">只能選一個，每一個都是好東西。</p>
    <div class="chest-pick">${T.chestOptions.map((o, i) => `<button class="cp" style="--cc:${rewardColor(o)};--i:${i}" data-a="chestPick" data-i="${i}"><span class="cpi">${ic(rewardIcon(o))}</span><b>${esc(rewardText(o))}</b></button>`).join('')}</div>`);
  return sh;
};
A.chestPick = el => {
  const T = S.tierState, o = T.chestOptions[+el.dataset.i]; if (!o || T.chestState !== 'ready') return;
  T.chestState = 'opened'; S.stats.chestsOpened++; closeSheet(); grantReward(o, 'chest'); commit();
  itemGet({icon: rewardIcon(o), color: rewardColor(o), title: rewardText(o), sub:'今天的寶箱，收好了。', who:'每日寶箱'});
};

/* =====================================================================
   任務公會：六階金字塔
   ===================================================================== */
TIERS.length = 0;
TIERS.push(['fate', '突發奇遇', 'balloon'], ['daily', '每日日課', 'sun'], ['weekly', '每週團本', 'calendar'], ['monthly', '每月遠征', 'moon'], ['seasonal', '每季慶典', 'leaf'], ['yearly', '年度史詩', 'crown'], ['main', '主線目標', 'flag'], ['low', '低能量微任務', 'battery']);
UI.questTier = UI.questTier === 'daily' ? 'daily' : (UI.questTier || 'daily');
const _questCardTags = q => {
  const out = [];
  if (q.tier === 'seasonal' && q.season) out.push(`<span class="tag" style="--tg:${(SEASONS[q.season] || {}).color}">${esc((SEASONS[q.season] || {name: q.season}).name)}</span>`);
  if (q.moon && q.moon !== 'any') out.push(`<span class="tag indigo">${ic('moon')}${q.moon === 'new' ? '新月' : '滿月'}${moonMatch(q) ? ' · 現在就是！' : ''}</span>`);
  if (q.rolling) out.push(`<span class="tag">${ic('refresh')}滾動${q.rollDays ? ` 第 ${q.rollDays + 1} 天` : ''}</span>`);
  if (q.carried) out.push(`<span class="tag leaf">${ic('leaf')}已繼承 ${q.carried} 個月</span>`);
  if (q.chain){ const c = chainById(q.chain); if (c){ const st = chainSteps(c.id); out.push(`<span class="tag star">${ic(iconOr(c.icon, 'flag'))}${esc(c.name)} ${st.indexOf(q) + 1}/${st.length}</span>`); } }
  const P = questSkillPlan(q); [P.prim, ...P.sec].map(skillById).filter(Boolean).forEach((sk, i) => out.push(`<span class="tag ${i ? 'ghost' : ''}">${ic(iconOr(sk.icon, 'star'))}${esc(sk.name.slice(0, 4))}${i ? '' : ''}</span>`));
  const res = resToday(); if (res && P.tags.includes(res.tag)) out.push(`<span class="tag leaf">${ic('sparkle')}共鳴</span>`);
  if (q.dropFragmentId && fragById(q.dropFragmentId)) out.push(`<span class="tag">${ic(iconOr(fragById(q.dropFragmentId).icon))}可能掉落</span>`);
  return out.join('');
};
function questCard(q, rec){
  const ov = q.linkedOverrideId ? ovById(q.linkedOverrideId) : null, multi = q.target > 1;
  const recLabel = S.profile.energyMode === 'low' ? '低門檻推薦' : S.profile.energyMode === 'surge' ? '導流推薦' : '推薦';
  const doneBtn = q.status === 'done' ? 'questUndo' : 'questDone';
  return `<article class="quest ${q.status} ${rec && q.status === 'todo' ? 'rec' : ''} t-${q.tier}" data-id="${q.id}" data-rec="${recLabel}">
    <button class="qcheck" data-a="${doneBtn}" data-id="${q.id}" aria-label="${q.status === 'done' ? '取消完成' : multi ? '進度 +1' : '完成'}：${esc(q.title)}">${multi && q.status !== 'done' ? `<b class="tnum">${q.progress}</b>` : ic('check')}</button>
    <div class="grow">
      <div class="qtitle">${esc(q.title)}</div>
      <div class="qmeta">${q.durationMin ? `<span class="tag">${ic('clock')}${q.durationMin} 分</span>` : ''}<span class="tag wood">${ic('bells')}+${num(q.rewardBells)}</span>${q.rewardTickets ? `<span class="tag indigo">${ic('ticket')}+${q.rewardTickets}</span>` : ''}${q.category ? `<span class="tag">${esc(q.category)}</span>` : ''}${_questCardTags(q)}</div>
      ${multi ? `<div class="row mt2" style="gap:8px">${barHTML(q.progress / q.target * 100, 'var(--c-orange)', 'thin grow')}<span class="xs tnum b">${q.progress}/${q.target}</span></div>` : ''}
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
function tierHeader(k){
  ensureDay(); const T = S.tierState;
  if (k === 'daily'){
    const st = T.stamped > 0;
    return `<div class="card tier-card daily"><div class="row"><div class="stamp-slot ${st ? 'on' : ''}">${ic('stamp')}</div><div class="grow"><div class="b">今日保底印章</div><div class="xs muted">任意完成 1 件任務（任何分類都算）就蓋章，並解鎖每日寶箱。${st ? `今天已蓋 ${T.stamped} 枚。` : ''}</div></div>
      <button class="btn sm ${T.chestState === 'ready' ? 'star' : 'soft'}" data-a="chestOpen">${ic('chest')}${T.chestState === 'ready' ? '開寶箱' : T.chestState === 'opened' ? '已開' : '鎖著'}</button></div>
      <p class="xs faint mt2">${ic('refresh')} 標示「滾動」的任務沒做完會自動留到明天，不用補，也沒有期限。</p></div>`;
  }
  if (k === 'weekly'){
    const w = weeklyStats(), ch = RR().weeklyChests;
    return `<div class="card tier-card weekly"><div class="row between"><div class="b">本週團本進度</div><span class="tnum b">${w.done}/${w.total} · ${w.pct}%</span></div>${barHTML(w.pct, 'var(--c-orange)')}
      <div class="ms-row">${ch.map(c => { const got = T.weekClaimed.includes(c.id), ok = w.pct >= c.pct; return `<button class="ms ${got ? 'got' : ok ? 'ok' : ''}" data-a="weekClaim" data-id="${c.id}" aria-label="${c.pct}% 寶箱"><span class="msi">${ic(got ? 'check' : rewardIcon(c))}</span><b>${c.pct}%</b><small>${esc(rewardText(c))}</small></button>`; }).join('')}</div>
      <p class="xs faint mt2">每週一重新開始，沒領的寶箱不會消失，但每週各領一次。</p></div>`;
  }
  if (k === 'monthly'){
    const age = moonAgeOf(new Date());
    return `<div class="card tier-card monthly"><div class="row">${moonSVG(age, 48)}<div class="grow"><div class="b">${moonPhaseName(age)} · ${new Date().getMonth() + 1} 月遠征</div><div class="xs muted">新月播種、滿月收成。月底沒完成的任務會<b>原封不動繼承</b>到下個月，進度不歸零。</div></div></div></div>`;
  }
  if (k === 'seasonal'){
    const ss = seasonOf();
    return `<div class="card tier-card seasonal" style="--sc:${ss.color}"><div class="row">${ic(ss.icon)}<div class="grow"><div class="b">${esc(ss.name)}</div><div class="xs muted">${esc(ss.desc)}　距離賽季結束還有 ${seasonDaysLeft()} 天。</div></div><button class="btn sm soft" data-a="openApp" data-p="pass">${ic('crown')}通行證</button></div></div>`;
  }
  if (k === 'yearly') return `<div class="card tier-card yearly"><div class="row">${ic('crown')}<div class="grow"><div class="b">年度史詩主線</div><div class="xs muted">把一整年的大夢想拆成章節，每完成一章 +1。完成才會得到星輝印章。</div></div></div></div>`;
  return '';
}
function viewFates(){
  const a = activeFate();
  return `<div class="card tier-card fate"><div class="row">${ic('balloon')}<div class="grow"><div class="b">突發奇遇</div><div class="xs muted">偶爾會有氣球或信鴿飄到首頁。<b>可以忽略，完全沒有損失</b>。接下來的小任務通常只要 1～3 分鐘。</div></div></div>
    <div class="btn-row mt3"><button class="btn sm primary" data-a="fateSpawn">${ic('balloon')}現在放一顆氣球</button><button class="btn sm soft" data-a="crud" data-s="fate">${ic('plus')}新增奇遇</button></div>
    ${a ? `<p class="xs mt2">${a.a.accepted ? '奇遇進行中：' : '首頁有一個正在飄：'}<b>${esc(a.f.title)}</b></p>` : `<p class="xs faint mt2">下一次奇遇約在 ${S.tierState.fate.nextAt ? esc(fmtDT(S.tierState.fate.nextAt)) : '稍後'}。</p>`}</div>
    ${sec('奇遇卡池', `<span class="xs faint">已完成 ${S.stats.fatesDone} 次</span>`)}
    <div class="list">${S.fates.map(f => `<button class="li ${f.enabled ? '' : 'off'}" data-a="crud" data-s="fate" data-id="${f.id}"><span class="ico">${ic(f.kind === 'pigeon' ? 'send' : 'balloon')}</span><span class="grow"><span class="t wrap" style="display:block">${esc(f.title)}</span><span class="s">${f.minutes} 分 · +${f.rewardBells} 鈴錢${f.rewardTickets ? ` · +${f.rewardTickets} 券` : ''}${f.enabled ? '' : ' · 已停用'}</span></span>${ic('chev')}</button>`).join('') || emptyBox('balloon', '還沒有奇遇，新增一個吧。')}</div>`;
}
function viewGuild(){
  const m = S.profile.energyMode, e = ENERGY[m], k = UI.questTier;
  const recIds = new Set(recommendedQuests().map(q => q.id));
  const allTier = S.quests.filter(q => q.tier === k), locked = allTier.filter(q => !questOpen(q) && q.status !== 'done');
  let tierQs = allTier.filter(q => questOpen(q) || q.status === 'done');
  const ss = seasonOf(); let otherSeason = [];
  if (k === 'seasonal'){ otherSeason = tierQs.filter(q => q.season && q.season !== ss.id); tierQs = tierQs.filter(q => !q.season || q.season === ss.id); }
  const order = q => (q.status === 'todo' ? (recIds.has(q.id) ? 0 : 1) : q.status === 'done' ? 2 : 3);
  const list = tierQs.filter(q => q.status !== 'later').sort((a, b) => order(a) - order(b)), later = tierQs.filter(q => q.status === 'later');
  const tl = TIERS.find(t => t[0] === k) || TIERS[1];
  const preset = {tier: k, ...(k === 'seasonal' ? {season: ss.id} : {})};
  return `
  <div class="card ${m === 'low' ? 'ice' : m === 'surge' ? 'indigo' : 'leaf'} tight">
    <div class="row"><span class="ico" style="width:42px;height:42px;border-radius:14px;display:grid;place-items:center;background:var(--c-surface)">${ic(e.icon)}</span>
      <div class="grow"><div class="b">${esc(e.name)}</div><div class="xs muted">${esc(e.tip)}</div></div></div>
    <div class="chips mt3">${Object.entries(ENERGY).map(([kk, x]) => `<button class="chip ${m === kk ? 'on' : ''}" data-a="energy" data-k="${kk}">${ic(x.icon)}${esc(x.short)}</button>`).join('')}</div>
  </div>
  <div class="chips scroll mt3">${TIERS.map(([kk, l, i]) => { const n = kk === 'fate' ? S.fates.filter(f => f.enabled).length : S.quests.filter(q => q.tier === kk && q.status === 'todo' && questOpen(q)).length; return `<button class="chip ${k === kk ? 'on' : ''}" data-a="qtier" data-k="${kk}">${ic(i)}${l}<span class="cnt tnum">${n}</span></button>`; }).join('')}</div>
  <div class="mt2">${k === 'fate' ? viewFates() : `${tierHeader(k)}<div class="mt2">${list.length ? list.map(q => questCard(q, recIds.has(q.id))).join('') : emptyBox('leaf', '這一區目前空空的，很適合休息。')}</div>
  <button class="add-tile" data-a="crud" data-s="quest" data-preset='${esc(JSON.stringify(preset))}'>${ic('plus')}新增${esc(tl[1])}</button>
  ${later.length ? `${sec('改天再試籃', '<span class="xs faint">零懲罰 · 想做再拿回來</span>')}${later.map(q => questCard(q, false)).join('')}` : ''}
  ${locked.length ? `${sec('即將解鎖', `<span class="xs faint">${locked.length} 個 · 只會打開，不會關上</span>`)}<div class="list">${locked.map(q => `<div class="li off"><span class="ico">${ic('lock')}</span><span class="grow"><span class="t wrap" style="display:block">${q.hidden ? '？？？' : esc(q.title)}</span><span class="s wrap">${esc(questLockReason(q))}</span></span></div>`).join('')}</div>` : ''}
  ${otherSeason.length ? `${sec('其他季節的慶典', '<span class="xs faint">輪到那個季節才會亮起來</span>')}${otherSeason.map(q => `<button class="li off" data-a="crud" data-s="quest" data-id="${q.id}"><span class="ico">${ic((SEASONS[q.season] || {}).icon || 'leaf')}</span><span class="grow"><span class="t wrap" style="display:block">${esc(q.title)}</span><span class="s">${esc((SEASONS[q.season] || {}).name || q.season)}</span></span></button>`).join('')}` : ''}`}</div>`;
}
A.weekClaim = el => {
  const T = S.tierState, c = RR().weeklyChests.find(x => x.id === el.dataset.id), w = weeklyStats(); if (!c) return;
  if (T.weekClaimed.includes(c.id)) return banner('這個寶箱本週已經領過了', '每週團本', 'chest');
  if (w.pct < c.pct) return banner(`達到 ${c.pct}% 就能開，現在 ${w.pct}%，慢慢來`, '每週團本', 'chest');
  T.weekClaimed.push(c.id); S.stats.chestsOpened++; grantReward(c, 'weekly');
  if (c.pct >= 100){ addSeals(RR().sealSources.weeklyFull); passExp(RR().passExp.weekly, true); }
  commit(); itemGet({icon: rewardIcon(c), color: rewardColor(c), title: rewardText(c), sub:`每週團本 ${c.pct}% 里程碑`, who:'每週團本'});
};
A.fateOpen = () => {
  const fa = activeFate(); if (!fa) return;
  say(fa.f.kind === 'pigeon' ? `一隻信鴿落在窗邊，腳上綁著小紙條：\n「${fa.f.title}」` : `一顆氣球飄到你身邊，裡面有張字條：\n「${fa.f.title}」${fa.f.note ? '\n' + fa.f.note : ''}`, {who: fa.f.kind === 'pigeon' ? '信鴿' : '氣球', choices: ['接下這個奇遇', '讓它飄走']}).then(i => {
    if (i === 0){ fa.a.accepted = true; commit(); banner('奇遇已接下，做完回首頁按「做完了」', '奇遇', 'balloon'); }
    else { S.tierState.fate.active = null; scheduleFate(); commit(); banner('氣球飄走了，沒關係，下次還有', '奇遇', 'balloon'); }
  });
};
A.fateDone = () => {
  const fa = activeFate(); if (!fa) return; const f = fa.f;
  S.tierState.fate.active = null; S.tierState.fate.done++; S.stats.fatesDone++; scheduleFate();
  S.tierState.fateLog.unshift({at: nowISO(), title: f.title}); S.tierState.fateLog = S.tierState.fateLog.slice(0, 30);
  award(f.rewardBells, f.rewardTickets); passExp(RR().passExp.fate);
  if (f.dropFragmentId) grantFragment(f.dropFragmentId, f.dropQty || 1);
  onQuestStampOnly(); commit(); checkAchievements();
  banner(`奇遇完成！+${f.rewardBells} 鈴錢`, '奇遇', 'balloon');
};
function onQuestStampOnly(){ ensureDay(); const T = S.tierState; T.stamped++; if (T.stamped === 1){ T.chestState = 'ready'; T.chestOptions = rollChest(); passExp(RR().passExp.stamp || 0, true); } }
A.fateDrop = () => { S.tierState.fate.active = null; scheduleFate(); commit(); banner('放下了，完全沒有損失', '奇遇', 'balloon'); };
A.fateSpawn = () => { S.tierState.fate.active = null; spawnFate(); commit(); sfx('pop'); toast('氣球飄到首頁了。'); };
SCHEMA.fate = {name:'奇遇', prefix:'ft', icon:'balloon', list:() => S.fates,
  defaults:() => ({title:'', kind:'balloon', note:'', minutes:1, rewardBells:60, rewardTickets:0, dropFragmentId:'', dropQty:1, enabled:true}),
  fields:() => [{k:'title', label:'奇遇內容', required:true, ph:'氣球：把肩膀轉 5 圈'}, {k:'kind', label:'載具', type:'pick', options:[{v:'balloon', l:'氣球'}, {v:'pigeon', l:'信鴿'}]}, {k:'note', label:'小提示', ph:''},
    {k:'minutes', label:'大約幾分鐘', type:'number', min:1, step:1}, {k:'rewardBells', label:'鈴錢', type:'number', min:0, step:10}, {k:'rewardTickets', label:'扭蛋券', type:'number', min:0, step:1},
    {k:'dropFragmentId', label:'掉落碎片', type:'select', options:() => [{v:'', l:'（不掉）'}, ...S.fragments.map(f => ({v:f.id, l:f.name}))]}, {k:'dropQty', label:'碎片數量', type:'number', min:1, step:1}, {k:'enabled', label:'加入奇遇卡池', type:'toggle'}]};

/* 任務 schema 擴充 */
(function(){
  const sc = SCHEMA.quest, df = sc.defaults, fl = sc.fields;
  sc.defaults = () => Object.assign(df(), {skillId:'', dropFragmentId:'', dropQty:1, rolling:false, target:1, progress:0, carried:0, moon:'any', season:'', since: todayYMD()});
  sc.fields = () => {
    const f = fl(), at = f.findIndex(x => x.k === 'note');
    f.splice(at, 0,
      {k:'target', label:'需要的次數（月／季／年任務可用 1 以上；1＝一次完成）', type:'number', min:1, step:1},
      {k:'progress', label:'目前進度', type:'number', min:0, step:1},
      {k:'rolling', label:'滾動任務（沒做完自動留到明天）', type:'toggle'},
      {k:'moon', label:'月相標記（每月遠征）', type:'pick', options:[{v:'any', l:'不限'}, {v:'new', l:'新月'}, {v:'full', l:'滿月'}]},
      {k:'season', label:'所屬季節（每季慶典）', type:'pick', options:[{v:'', l:'不限'}, ...Object.entries(SEASONS).map(([k, s]) => ({v:k, l:s.name}))]},
      {k:'skillId', label:'獲得經驗的技能', type:'select', options:() => [{v:'', l:'（自動判斷）'}, ...S.lifeSkills.map(s => ({v:s.id, l:s.name}))]},
      {k:'dropFragmentId', label:'完成時可能掉落', type:'select', options:() => [{v:'', l:'（不掉）'}, ...S.fragments.map(x => ({v:x.id, l:x.name}))]},
      {k:'dropQty', label:'掉落數量', type:'number', min:1, step:1});
    return f;
  };
})();

/* =====================================================================
   季節通行證
   ===================================================================== */
PAGES.pass = {title:'季節通行證', icon:'crown', render:() => viewPass()};
function viewPass(){
  const ss = seasonOf(), P = S.seasonPass, lv = passLevel(), need = RR().expPerLevel, into = P.exp % need, max = P.levels.length, tab = UI.passTab || 'track';
  const fest = P.festivals.find(f => f.id === ss.id) || {}, claimable = P.levels.filter(l => l.lv <= lv && !P.claimed.includes(l.id)).length;
  const sq = S.quests.filter(q => q.tier === 'seasonal' && q.season === ss.id);
  return `<div class="card pass-hero" style="--sc:${ss.color}"><div class="ph-art">${ic(ss.icon)}</div><div class="grow"><div class="xs b" style="opacity:.8">本季節 · 剩 ${seasonDaysLeft()} 天</div><div class="ph-name">${esc(fest.name || ss.name)}</div><div class="xs">${esc(fest.desc || ss.desc)}</div></div></div>
  <div class="card tight mt3"><div class="row between"><div><span class="xs muted">目前等級</span><div class="pass-lv tnum">Lv.${lv}<small> / ${max}</small></div></div>
    <div class="right"><span class="xs muted">賽季 EXP</span><div class="b tnum">${P.exp}${fest.expBonus ? `<small class="tag star">慶典 +${fest.expBonus}%</small>` : ''}</div></div></div>
    ${lv >= max ? '<p class="xs mt2">已經滿級了，剩下的 EXP 都是純粹的成就感。</p>' : `${barHTML(into / need * 100, 'var(--c-star)')}<div class="xs muted mt2">再 ${need - into} EXP 升到 Lv.${lv + 1}。完成任務、專注、討伐 Boss 都會累積。</div>`}
    ${(() => { const soft = RR().passDailySoft, used = P.dayKey === todayYMD() ? (P.dayExp || 0) : 0, rest = Math.round(P.rested || 0);
      return `<div class="chips mt2">${soft > 0 ? `<span class="tag ${used >= soft ? 'leaf' : ''} tnum">${ic(used >= soft ? 'check' : 'sun')}今日日常 ${Math.min(Math.round(used), soft)}/${soft}</span>` : ''}${rest ? `<span class="tag star tnum">${ic('cup')}休息存摺 ${rest}：接下來的 EXP 加倍</span>` : ''}</div>`; })()}
    ${claimable ? `<button class="btn star mt3" data-a="passClaimAll">${ic('gift')}一次領取 ${claimable} 份獎勵</button>` : ''}</div>
  <div class="seg mt3"><button class="${tab === 'track' ? 'on' : ''}" data-a="passTab" data-k="track">${ic('crown')}獎勵</button><button class="${tab === 'quests' ? 'on' : ''}" data-a="passTab" data-k="quests">${ic('leaf')}慶典</button><button class="${tab === 'past' ? 'on' : ''}" data-a="passTab" data-k="past">${ic('clock')}往季</button></div>
  ${tab === 'track' ? `<div class="row between mt3"><span class="xs muted">點亮的獎勵可以領取；每一級的獎勵都能自訂</span><button class="btn sm ${UI.passEdit ? 'primary' : 'soft'}" data-a="passEdit">${ic('edit')}${UI.passEdit ? '編輯中' : '編輯獎勵'}</button></div>
    <div class="pass-grid mt2">${P.levels.map(l => { const got = P.claimed.includes(l.id), ok = l.lv <= lv && !got; return `<button class="pl ${got ? 'got' : ok ? 'ok' : ''}" style="--rc:${rewardColor(l)}" data-a="${UI.passEdit ? 'crud' : 'passClaim'}" data-id="${l.id}" data-s="passLevel"><span class="lvn tnum">${l.lv}</span><span class="pli">${ic(got ? 'check' : rewardIcon(l))}</span><small class="wrap">${esc(rewardText(l))}</small></button>`; }).join('')}</div>
    <button class="add-tile" data-a="crud" data-s="passLevel">${ic('plus')}加一級獎勵（Lv.${max + 1}）</button>` : ''}
  ${tab === 'quests' ? `${sec(`${ss.name} 慶典任務`)}${sq.length ? sq.map(q => questCard(q, false)).join('') : emptyBox('leaf', '這個季節還沒有慶典任務。')}<button class="add-tile" data-a="crud" data-s="quest" data-preset='${esc(JSON.stringify({tier:'seasonal', season:ss.id}))}'>${ic('plus')}新增慶典任務</button>
    ${sec('四季慶典（可改名、改說明、改 EXP 加成）')}<div class="list">${P.festivals.map(f => `<button class="li" data-a="crud" data-s="festival" data-id="${f.id}"><span class="ico" style="--ib:${f.color}33;--ic:${f.color}">${ic(f.icon)}</span><span class="grow"><span class="t">${esc(f.name)}</span><span class="s">${f.id === ss.id ? '進行中 · ' : ''}EXP 加成 ${f.expBonus}%</span></span>${ic('edit')}</button>`).join('')}</div>` : ''}
  ${tab === 'past' ? (P.history.length ? `<div class="list">${P.history.map(h => `<div class="li"><span class="ico">${ic('crown')}</span><span class="grow"><span class="t">${esc(h.key)}</span><span class="s">最高到 Lv.${h.level} · ${h.exp} EXP</span></span></div>`).join('')}</div><p class="xs faint mt2">換季時，沒領的獎勵會自動幫你領走，不會浪費。</p>` : emptyBox('clock', '這是第一個賽季，往季紀錄會出現在這裡。')) : ''}`;
}
A.passTab = el => { UI.passTab = el.dataset.k; render(); };
A.passEdit = () => { UI.passEdit = !UI.passEdit; render(); };
A.passClaim = el => {
  const L = S.seasonPass.levels.find(x => x.id === el.dataset.id); if (!L) return;
  if (S.seasonPass.claimed.includes(L.id)) return banner('這份已經領過了', '通行證', 'crown');
  if (L.lv > passLevel()) return banner(`Lv.${L.lv} 才會解鎖，還差 ${(L.lv - 1) * RR().expPerLevel - S.seasonPass.exp} EXP`, '通行證', 'crown');
  passClaim(L.id); commit(); itemGet({icon: rewardIcon(L), color: rewardColor(L), title: rewardText(L), sub:`通行證 Lv.${L.lv}`, who:'季節通行證'});
};
A.passClaimAll = () => { let n = 0; S.seasonPass.levels.forEach(l => { if (l.lv <= passLevel() && !S.seasonPass.claimed.includes(l.id)){ passClaim(l.id); n++; } }); commit(); if (n) itemGet({icon:'gift', color:'#FFCF3F', title:`${n} 份通行證獎勵`, sub:'全部收進口袋、背包與錢包了。', who:'季節通行證'}); };
const _passLvFields = () => [{k:'lv', label:'等級', type:'number', min:1, step:1}, {k:'type', label:'獎勵類型', type:'pick', options:REWARD_TYPES}, {k:'label', label:'顯示名稱（可留空自動產生）', ph:'例如：喝一杯想喝的飲料'}, {k:'amount', label:'數量', type:'number', min:0, step:1},
  {k:'fragmentId', label:'碎片（類型選素材碎片時）', type:'select', options:() => [{v:'', l:'（無）'}, ...S.fragments.map(f => ({v:f.id, l:f.name}))]}, {k:'text', label:'現實獎勵內容／稱號詞彙', ph:'現實小獎勵要做什麼'}, {k:'partKind', label:'稱號詞彙位置', type:'pick', options:[{v:'prefix', l:'前綴'}, {v:'suffix', l:'後綴'}]}];
SCHEMA.passLevel = {name:'通行證獎勵', prefix:'pl', icon:'crown', list:() => S.seasonPass.levels, defaults:() => ({lv: S.seasonPass.levels.length + 1, type:'bells', label:'', amount:100, fragmentId:'', text:'', partKind:'prefix'}), fields:_passLvFields,
  validate:(v) => { v.lv = Math.max(1, Math.round(v.lv)); return ''; }, onSaved:() => S.seasonPass.levels.sort((a, b) => a.lv - b.lv)};
SCHEMA.festival = {name:'季節慶典', prefix:'fs', icon:'leaf', noDelete:true, list:() => S.seasonPass.festivals, defaults:() => ({name:'', icon:'leaf', color:'#6CC95A', desc:'', expBonus:0}),
  fields:() => [{k:'name', label:'慶典名稱', required:true}, {k:'desc', label:'說明', type:'textarea'}, {k:'color', label:'代表色', type:'color'}, {k:'expBonus', label:'賽季 EXP 加成（%）', type:'number', min:0, step:5}]};

/* =====================================================================
   Boss 討伐
   ===================================================================== */
PAGES.boss = {title:'Boss 討伐', icon:'sword', render:() => viewBoss()};
function viewBoss(){
  const b = targetBoss(), act = S.bosses.filter(x => x.status === 'active'), done = S.bosses.filter(x => x.status === 'defeated');
  const hitCls = b && BOSS_HIT === b.id ? 'hit' : ''; if (b && BOSS_HIT === b.id) setTimeout(() => { BOSS_HIT = ''; }, 900);
  return `${b ? `<div class="card boss-stage" style="--bc:${safeColor(b.color)}">
      <div class="boss-top"><span class="tag">永不回血</span><span class="tag wood">${ic('bells')}${b.rewardBells}${b.rewardTickets ? ` · ${ic('ticket')}${b.rewardTickets}` : ''}${b.rewardSeals ? ` · ${ic('star')}${b.rewardSeals}` : ''}</span></div>
      <div class="boss-art ${hitCls}">${monsterSVG(b.shape, b.color, hitCls ? 'hit' : 'idle', 170)}</div>
      <div class="b center" style="font-size:18px">${esc(b.name)}</div><p class="xs muted center">${esc(b.desc)}</p>${bossExtraHTML(b)}
      <div class="hp mt3"><div class="hp-bar"><i style="width:${b.hp / b.hpMax * 100}%"></i></div><div class="row between xs b tnum"><span>HP ${b.hp} / ${b.hpMax} ${b.unit === 'min' ? '專注分鐘' : '個步驟'}</span><span>${Math.round((1 - b.hp / b.hpMax) * 100)}% 已削減</span></div></div>
      ${b.unit === 'min' ? `<div class="btn-row mt3"><button class="btn primary grow" data-a="startStarter">${ic('bolt')}5 分鐘起步鐘（5 傷害）</button></div>
        <div class="btn-row mt2"><button class="btn soft grow" data-a="openApp" data-p="timers">${ic('timer')}番茄鐘（整輪專注）</button><button class="btn soft grow" data-a="bossManual">${ic('edit')}我專注過了</button></div>
        <p class="xs faint mt2">每次專注有 ${Math.round(RR().critChance * 100)}% 機率「靈感爆擊」（傷害 ×${RR().critMult}）。</p>`
        : `<div class="boss-steps mt3">${b.steps.map(s => `<button class="bstep ${s.done ? 'on' : ''}" data-a="bossStep" data-id="${b.id}" data-sid="${s.id}" ${s.done ? 'aria-disabled="true"' : ''}><span class="mc">${ic(s.done ? 'check' : 'sword')}</span><span class="wrap">${esc(s.text)}</span></button>`).join('')}</div>`}
      <div class="log mt3">${b.log.slice(0, 4).map(l => `<span class="logi ${l.crit ? 'crit' : ''}">${l.crit ? '爆擊 ' : ''}-${l.dmg}<small>${esc(fmtDT(l.at, false))}</small></span>`).join('')}</div>
    </div>` : `<div class="card center">${ic('chest')}<div class="b mt2">所有 Boss 都已被擊敗</div><p class="xs muted">召喚下一隻，或重新挑戰以前的 Boss。</p></div>`}
  ${sec('討伐名單', `<button class="btn sm soft" data-a="crud" data-s="boss">${ic('plus')}召喚新 Boss</button>`)}
  <div class="list">${act.map(x => `<div class="li boss-li ${b && b.id === x.id ? 'sel' : ''}"><span class="bm-art">${monsterSVG(x.shape, x.color, 'idle', 46)}</span><span class="grow"><span class="t">${esc(x.name)}</span><span class="s tnum">HP ${x.hp}/${x.hpMax}${x.unit === 'min' ? ' 分' : ' 步'}</span></span>
    ${b && b.id === x.id ? '<span class="tag star">出戰中</span>' : `<button class="btn sm soft" data-a="bossTarget" data-id="${x.id}">設為目標</button>`}<button class="btn sm icon ghost" data-a="crud" data-s="boss" data-id="${x.id}" aria-label="編輯">${ic('edit')}</button></div>`).join('') || emptyBox('sword', '目前沒有討伐中的 Boss。')}</div>
  ${done.length ? `${sec('戰勝紀念', `<span class="xs faint">累計擊敗 ${S.stats.bossesDefeated} 次</span>`)}<div class="list">${done.map(x => `<div class="li"><span class="bm-art gray">${monsterSVG(x.shape, x.color, 'dead', 46)}</span><span class="grow"><span class="t">${esc(x.name)}</span><span class="s">${esc(fmtDT(x.defeatedAt))} · 第 ${x.defeatCount} 次擊敗</span></span><button class="btn sm soft" data-a="bossRematch" data-id="${x.id}">${ic('refresh')}再挑戰</button><button class="btn sm icon ghost" data-a="crud" data-s="boss" data-id="${x.id}" aria-label="編輯">${ic('edit')}</button></div>`).join('')}</div>` : ''}`;
}
A.bossTarget = el => { S.tierState.targetBossId = el.dataset.id; sfx('pop'); commit(); };
A.bossStep = el => { const b = S.bosses.find(x => x.id === el.dataset.id); if (!b) return; bossStepHit(b, el.dataset.sid); commit(); };
A.bossManual = () => {
  const b = targetBoss(); if (!b) return;
  const sh = sheet(`<div class="sheet-h"><h3>記錄一次專注</h3></div><p class="xs muted">剛剛有專心做事但忘了開計時？補記也算數。</p>
    <label class="field"><span class="lab">專注了幾分鐘</span><input id="bossMin" type="number" inputmode="numeric" min="1" max="240" value="15"></label>
    <div class="btn-row mt3"><button class="btn primary grow" data-a="bossManualGo">${ic('sword')}出擊</button></div>`); return sh;
};
A.bossManualGo = () => { const v = clamp(Math.round(+($('#bossMin') || {}).value || 0), 1, 240); closeSheet(); onFocus(v, '手動記錄'); commit(); };
A.bossRematch = el => { const b = S.bosses.find(x => x.id === el.dataset.id); if (!b) return; b.status = 'active'; b.hp = b.hpMax; b.steps.forEach(s => s.done = false); b.log = []; S.tierState.targetBossId = b.id; sfx('open'); commit(); banner(`「${b.name}」又出現了，這次你更強了`, 'Boss 討伐', 'sword'); };
SCHEMA.boss = {name:'Boss', prefix:'bs', icon:'sword', list:() => S.bosses,
  defaults:() => ({name:'', shape:'slime', color:'#8FD66B', desc:'', unit:'min', hpMax:30, hp:30, steps:[], rewardBells:300, rewardTickets:1, rewardSeals:0, dropFragmentId:'', dropQty:1, realReward:'', status:'active', defeatCount:0, defeatedAt:'', log:[]}),
  fields:() => [{k:'name', label:'Boss 名稱', required:true, ph:'例如：拖延史萊姆王'}, {k:'desc', label:'牠是什麼？', type:'textarea', ph:'把拖延、悶熱、雜亂…變成一隻可愛的怪'},
    {k:'shape', label:'外型', type:'pick', options:[{v:'slime', l:'史萊姆'}, {v:'fog', l:'霧團'}, {v:'maze', l:'方塊迷宮'}, {v:'ghost', l:'幽靈'}, {v:'blob', l:'毛團'}]}, {k:'color', label:'顏色', type:'color'},
    {k:'unit', label:'血量單位', type:'pick', options:[{v:'min', l:'專注分鐘'}, {v:'step', l:'步驟數'}]}, {k:'hpMax', label:'總血量（專注分鐘）', type:'number', min:1, step:5},
    {k:'steps', label:'步驟清單（選「步驟數」時，每行一步，血量自動＝步數）', type:'sublist'},
    {k:'rewardBells', label:'擊敗獎勵：鈴錢', type:'number', min:0, step:50}, {k:'rewardTickets', label:'擊敗獎勵：扭蛋券', type:'number', min:0, step:1}, {k:'rewardSeals', label:'擊敗獎勵：星輝印章', type:'number', min:0, step:1},
    {k:'dropFragmentId', label:'掉落碎片', type:'select', options:() => [{v:'', l:'（不掉）'}, ...S.fragments.map(f => ({v:f.id, l:f.name}))]}, {k:'dropQty', label:'碎片數量', type:'number', min:1, step:1}, {k:'realReward', label:'現實獎勵碎片／小獎勵（可留空）', ph:'例如：一份想吃的甜點'}],
  validate:(v, item) => { if (v.unit === 'step'){ if (!v.steps.length) return '步驟數 Boss 至少需要 1 個步驟。'; v.hpMax = v.steps.length; } else { v.steps = []; v.hpMax = Math.max(1, Math.round(v.hpMax)); } return ''; },
  onCreated:n => { n.hp = n.hpMax; n.status = 'active'; if (!S.tierState.targetBossId) S.tierState.targetBossId = n.id; },
  onSaved:item => { if (!item) return; if (item.unit === 'step') item.hp = item.steps.filter(s => !s.done).length; else item.hp = Math.min(item.hp, item.hpMax); if (item.status === 'active' && item.hp <= 0) item.hp = 1; },
  onDeleted:item => { if (S.tierState.targetBossId === item.id) S.tierState.targetBossId = ''; }};

/* =====================================================================
   技能樹
   ===================================================================== */
PAGES.skills = {title:'技能樹', icon:'tree', render:() => viewSkills()};
function radarSVG(){
  const sk = S.lifeSkills, n = sk.length || 1, mx = Math.max(10, ...sk.map(s => s.level)), cx = 130, cy = 120, R_ = 82;
  const pt = (i, r) => { const a = -Math.PI / 2 + i / n * Math.PI * 2; return [cx + Math.cos(a) * r, cy + Math.sin(a) * r]; };
  const ring = k => sk.map((_, i) => pt(i, R_ * k).join(',')).join(' ');
  return `<svg class="radar" viewBox="0 0 260 240" aria-hidden="true">${[.25, .5, .75, 1].map(k => `<polygon points="${ring(k)}" fill="none" stroke="var(--c-line-2)" stroke-width="1.5"/>`).join('')}
  ${sk.map((_, i) => `<line x1="${cx}" y1="${cy}" x2="${pt(i, R_)[0]}" y2="${pt(i, R_)[1]}" stroke="var(--c-line-2)" stroke-width="1.2"/>`).join('')}
  <polygon class="rpoly" points="${sk.map((s, i) => pt(i, R_ * Math.min(1, s.level / mx)).join(',')).join(' ')}" fill="var(--app)" fill-opacity=".35" stroke="var(--app)" stroke-width="3" stroke-linejoin="round"/>
  ${sk.map((s, i) => { const [x, y] = pt(i, R_ + 22); return `<g transform="translate(${x} ${y})"><circle r="12" fill="${safeColor(s.color)}"/><text y="4" text-anchor="middle" font-size="11" font-weight="800" fill="#fff">${s.level}</text></g>`; }).join('')}</svg>`;
}
function viewSkills(){
  const total = S.lifeSkills.reduce((s, x) => s + x.level, 0);
  return `<div class="card"><div class="row between"><div class="b">8 大生活技能</div><span class="tag star tnum">總等級 ${total}</span></div>${radarSVG()}<p class="xs muted center">做事、練習、專注都會累積對應技能的經驗，升級時還會推進綁定的現實覆寫參數。</p></div>
  <div class="list mt3">${S.lifeSkills.map(s => { const need = skillNeed(s), open = UI.skillOpen === s.id, ov = s.linkedOverrideId ? ovById(s.linkedOverrideId) : null;
    return `<div class="skill-card ${open ? 'open' : ''}" style="--sc:${safeColor(s.color)}"><button class="sk-head" data-a="skillOpen" data-id="${s.id}" aria-expanded="${open}"><span class="sk-ico">${ic(iconOr(s.icon, 'star'))}<i class="tnum">${s.level}</i></span><span class="grow"><span class="b">${esc(s.name)}</span>${barHTML(s.exp / need * 100, safeColor(s.color), 'thin')}<span class="xs muted tnum">${s.exp}/${need} EXP</span></span>${ic('chev')}</button>
      ${open ? `<div class="sk-body"><p class="xs muted">${esc(s.desc)}</p><p class="xs"><b>升級加成：</b>${esc(s.perk)}${ov ? `（連動：${esc(ov.label)}）` : ''}</p>
        <div class="btn-row"><button class="btn sm primary" data-a="skillPractice" data-id="${s.id}" data-n="10">${ic('plus')}記一次練習 +10</button><button class="btn sm soft" data-a="skillPractice" data-id="${s.id}" data-n="30">${ic('plus')}長練習 +30</button><button class="btn sm ghost" data-a="crud" data-s="skill" data-id="${s.id}">${ic('edit')}編輯</button></div>
        ${s.log.length ? `<div class="sk-log">${s.log.slice(0, 5).map(l => `<span><b>+${l.exp}</b> ${esc(l.why || '練習')}<small>${esc(fmtDT(l.at, false))}</small></span>`).join('')}</div>` : ''}</div>` : ''}</div>`; }).join('')}</div>
  <button class="add-tile" data-a="crud" data-s="skill">${ic('plus')}新增自訂技能</button>`;
}
A.skillOpen = el => { UI.skillOpen = UI.skillOpen === el.dataset.id ? '' : el.dataset.id; render(); };
A.skillPractice = el => { skillGain(el.dataset.id, +el.dataset.n, '手動記一次練習'); passExp(+el.dataset.n / 5); sfx('xylo'); commit(); checkAchievements(); };
SCHEMA.skill = {name:'技能', prefix:'sk', icon:'tree', list:() => S.lifeSkills, defaults:() => ({name:'', icon:'star', color:'#5CC24E', level:1, exp:0, desc:'', linkedOverrideId:'', perk:'', log:[]}),
  fields:() => [{k:'name', label:'技能名稱', required:true}, {k:'desc', label:'這項技能在練什麼', type:'textarea'}, {k:'color', label:'代表色', type:'color'},
    {k:'icon', label:'圖示', type:'select', options:() => ['brush', 'wand', 'swirl', 'cards', 'book', 'heart', 'wallet', 'paw', 'star', 'bulb', 'gem', 'leaf', 'moon', 'feather', 'coffee', 'bolt'].map(v => ({v, l:v}))},
    {k:'level', label:'等級', type:'number', min:1, step:1}, {k:'exp', label:'目前經驗', type:'number', min:0, step:5}, {k:'perk', label:'升級加成說明', ph:'升級時推進綁定的覆寫參數'},
    {k:'linkedOverrideId', label:'綁定現實覆寫參數（升級自動前進一步）', type:'select', options:() => [{v:'', l:'（不綁定）'}, ...S.realityOverrides.map(o => ({v:o.id, l:`${domainById(o.domainId)?.name || ''}｜${o.label}`}))]}]};

/* =====================================================================
   鍊金工坊
   ===================================================================== */
PAGES.craft = {title:'鍊金工坊', icon:'hammer', render:() => viewCraft()};
const canCraft = r => r.inputs.every(i => (fragById(i.fragmentId) || {count: 0}).count >= i.qty);
function syncRecipeFields(r){ ['A', 'B', 'C'].forEach((k, i) => { const x = r.inputs[i]; r['frag' + k] = x ? x.fragmentId : ''; r['qty' + k] = x ? x.qty : 0; }); }
function viewCraft(){
  S.craftingRecipes.forEach(r => { if (r.fragA === undefined) syncRecipeFields(r); });
  const tab = UI.craftTab || 'recipes';
  return `<div class="card tight"><div class="row between"><div class="b">素材背包</div><span class="xs faint">小任務、Boss、遠征、扭蛋重複物都會掉落</span></div>
    <div class="frag-grid mt2">${S.fragments.map(f => `<button class="frag" style="--fc:${safeColor(f.color)}" data-a="crud" data-s="fragment" data-id="${f.id}" aria-label="${esc(f.name)}"><span class="fi">${ic(iconOr(f.icon))}</span><b class="tnum">${f.count}</b><small class="wrap">${esc(f.name)}</small></button>`).join('')}<button class="frag add" data-a="crud" data-s="fragment" aria-label="新增素材">${ic('plus')}<small>新素材</small></button></div></div>
  <div class="seg mt3"><button class="${tab === 'recipes' ? 'on' : ''}" data-a="craftTab" data-k="recipes">${ic('hammer')}配方</button><button class="${tab === 'log' ? 'on' : ''}" data-a="craftTab" data-k="log">${ic('clock')}合成紀錄</button></div>
  ${tab === 'recipes' ? `<div class="mt3">${S.craftingRecipes.map(r => { const lk = recipeLock(r), ok = canCraft(r) && !lk; return `<div class="card recipe ${ok ? 'ready' : ''} ${lk ? 'locked' : ''}"><div class="row between top"><div class="grow"><div class="b">${esc(r.name)}</div><div class="xs muted">${esc(r.desc)}</div></div><button class="btn sm icon ghost" data-a="crud" data-s="recipe" data-id="${r.id}" aria-label="編輯">${ic('edit')}</button></div>
      <div class="req mt2">${r.inputs.map(i => { const f = fragById(i.fragmentId) || {name:'?', icon:'gem', color:'#999', count:0}; const has = f.count >= i.qty; return `<span class="rq ${has ? 'ok' : ''}" style="--fc:${safeColor(f.color)}">${ic(iconOr(f.icon))}<b class="tnum">${f.count}/${i.qty}</b><small>${esc(f.name)}</small></span>`; }).join('<span class="plus">＋</span>')}<span class="arrow">${ic('chev')}</span><span class="out">${ic(r.outType === 'bells' ? 'bells' : r.outType === 'tickets' ? 'ticket' : r.outType === 'seals' ? 'star' : r.outType === 'item' ? iconOr((itemDef(r.outItemId) || {}).icon, 'gift') : 'gift')}<b>${esc(craftOutText(r))}</b></span></div>
      <button class="btn mt3 ${ok ? 'primary' : ''} grow" data-a="craft" data-id="${r.id}" ${ok ? '' : 'aria-disabled="true"'}>${ic(lk ? 'lock' : 'hammer')}${lk ? `${esc(lk)} 解鎖` : ok ? '合成' : '素材還不夠'}</button></div>`; }).join('') || emptyBox('hammer', '還沒有配方。')}
    <button class="add-tile" data-a="crud" data-s="recipe">${ic('plus')}新增配方</button></div>` : `<div class="list mt3">${S.craftingRecipes.filter(r => r.crafted).map(r => `<div class="li"><span class="ico">${ic('hammer')}</span><span class="grow"><span class="t">${esc(r.name)}</span><span class="s">共合成 ${r.crafted} 次</span></span></div>`).join('') || emptyBox('hammer', '還沒合成過任何東西。')}</div>`}`;
}
const craftOutText = r => ({bells:`${r.outAmount} 鈴錢`, tickets:`扭蛋券 ×${r.outAmount}`, seals:`星輝印章 ×${r.outAmount}`, fragment:`${(fragById(r.outFragmentId) || {name:'碎片'}).name} ×${r.outAmount}`, real:r.outTitle || r.name, item:`${(itemDef(r.outItemId) || {name:'道具'}).name} ×${r.outAmount}`}[r.outType] || r.name);
A.craftTab = el => { UI.craftTab = el.dataset.k; render(); };
A.craft = el => {
  const r = S.craftingRecipes.find(x => x.id === el.dataset.id); if (!r) return;
  if (!canCraft(r)) return banner('素材還不夠，繼續收集吧', '鍊金工坊', 'hammer');
  r.inputs.forEach(i => { fragById(i.fragmentId).count -= i.qty; });
  r.crafted++; S.stats.crafted++; passExp(RR().passExp.craft); skillGain('sk_art', 6, '鍊金合成');
  const out = r.outType === 'real' ? {type:'real', text:r.outTitle || r.name} : {type:r.outType, amount:r.outAmount, fragmentId:r.outFragmentId, itemId:r.outItemId};
  grantReward(out, 'craft'); commit(); checkAchievements();
  itemGet({icon: r.outType === 'bells' ? 'bells' : r.outType === 'tickets' ? 'ticket' : r.outType === 'seals' ? 'star' : r.outType === 'item' ? iconOr((itemDef(r.outItemId) || {}).icon, 'gift') : 'gift', color:'#FFD93D', title: craftOutText(r), sub: r.outType === 'real' ? '現實兌換券已放進口袋。' : r.outType === 'item' ? `放進道具袋了。${(itemDef(r.outItemId) || {}).desc || ''}` : '合成成功！', who:'鍊金工坊'});
};
SCHEMA.fragment = {name:'素材碎片', prefix:'fr', icon:'gem', list:() => S.fragments, defaults:() => ({name:'', icon:'gem', color:'#B39CE6', count:0, desc:''}),
  fields:() => [{k:'name', label:'素材名稱', required:true, ph:'例如：飯店房卡碎片'}, {k:'desc', label:'說明', type:'textarea'}, {k:'color', label:'顏色', type:'color'}, {k:'icon', label:'圖示', type:'select', options:() => ['gem', 'hotel', 'coffee', 'feather', 'star', 'leaf', 'book', 'gift', 'heart', 'bulb', 'moon', 'sparkle'].map(v => ({v, l:v}))}, {k:'count', label:'目前數量', type:'number', min:0, step:1}]};
const _fragOpts = () => [{v:'', l:'（不使用）'}, ...S.fragments.map(f => ({v:f.id, l:f.name}))];
SCHEMA.recipe = {name:'合成配方', prefix:'cr', icon:'hammer', list:() => S.craftingRecipes, defaults:() => ({name:'', desc:'', inputs:[], fragA:'', qtyA:1, fragB:'', qtyB:0, fragC:'', qtyC:0, outType:'real', outTitle:'', outAmount:1, outFragmentId:'', crafted:0}),
  fields:() => [{k:'name', label:'配方名稱', required:true}, {k:'desc', label:'說明', type:'textarea'},
    {k:'fragA', label:'素材 1', type:'select', options:_fragOpts}, {k:'qtyA', label:'數量', type:'number', min:0, step:1}, {k:'fragB', label:'素材 2（可選）', type:'select', options:_fragOpts}, {k:'qtyB', label:'數量', type:'number', min:0, step:1}, {k:'fragC', label:'素材 3（可選）', type:'select', options:_fragOpts}, {k:'qtyC', label:'數量', type:'number', min:0, step:1},
    {k:'outType', label:'合成結果', type:'pick', options:[{v:'real', l:'現實兌換券'}, {v:'tickets', l:'扭蛋券'}, {v:'bells', l:'鈴錢'}, {v:'seals', l:'星輝印章'}, {v:'fragment', l:'另一種碎片'}, {v:'item', l:'道具'}]},
    {k:'outTitle', label:'現實兌換券內容（結果選現實時）', ph:'例如：純開新 OC 坑的下午'}, {k:'outAmount', label:'結果數量', type:'number', min:1, step:1}, {k:'outFragmentId', label:'結果碎片（結果選碎片時）', type:'select', options:_fragOpts}, {k:'outItemId', label:'結果道具（結果選道具時）', type:'select', options:() => [{v:'', l:'（不使用）'}, ...(S.itemDefs || []).map(x => ({v:x.id, l:x.name}))]}],
  validate:v => { v.inputs = ['A', 'B', 'C'].filter(k => v['frag' + k] && v['qty' + k] > 0).map(k => ({fragmentId: v['frag' + k], qty: Math.round(v['qty' + k])})); if (!v.inputs.length) return '至少需要一種素材與數量。'; if (v.outType === 'real' && !v.outTitle) v.outTitle = v.name; return ''; }};

/* =====================================================================
   心靈遠征
   ===================================================================== */
PAGES.expedition = {title:'心靈遠征', icon:'compass', render:() => viewExpedition()};
const unitsAvailable = () => [...S.tulpas.map(t => ({k:'tulpa:' + t.id, name:t.name, color:t.color, sub:'Tulpa', type:'tulpa', id:t.id})), ...S.ocIdeas.map(o => ({k:'oc:' + o.id, name:o.title, color:(o.palette && o.palette[1]) || '#F7A27C', sub:'OC', type:'oc', id:o.id}))].filter(u => !S.expeditions.some(e => e.run && e.run.unitType === u.type && e.run.unitId === u.id));
function viewExpedition(){
  const away = S.expeditions.filter(e => e.run).length;
  return `<div class="card tight"><div class="row">${ic('compass')}<div class="grow"><div class="b">把夥伴派出去玩</div><div class="xs muted">Tulpa 或 OC 會自己去旅行，時間到帶回明信片、OC 靈感題、英文單字卡與素材碎片。你什麼都不用做。</div></div></div><div class="row xs mt2"><span class="tag">${away} 組在外面</span><span class="tag leaf">累計歸來 ${S.stats.expeditionsDone} 次</span></div></div>
  <div class="mt3">${S.expeditions.map(e => { const run = e.run, info = run ? cdInfo('ex:' + e.id) : null, ready = run && run.state === 'ready';
    return `<div class="card ex-card" style="--ec:${safeColor(e.color)}"><div class="ex-banner">${ic('compass')}<div><b>${esc(e.name)}</b><small>${esc(e.place)}</small></div><span class="tag">${e.minutes >= 60 ? (e.minutes / 60) + ' 小時' : e.minutes + ' 分鐘'}</span></div>
      ${run ? `<div class="mt3"><div class="row between"><span class="b">${ready ? `${esc(unitName(run))} 回來了！` : `${esc(unitName(run))} 旅行中…`}</span><span class="tnum xs">${ready ? '' : `<span data-cd="ex:${e.id}">${mmss(info.left)}</span>`}</span></div>${ready ? '' : `<div class="bar thin mt2" style="--bc:${safeColor(e.color)}"><i data-barcd="ex:${e.id}" style="width:${(1 - info.left / info.total) * 100}%"></i></div>`}
        ${ready ? `<button class="btn primary mt3 grow" data-a="expClaim" data-id="${e.id}">${ic('gift')}迎接歸來</button>` : `<button class="btn sm ghost mt2" data-a="expCancel" data-id="${e.id}">${ic('refresh')}提前叫回來（沒有伴手禮也沒關係）</button>`}</div>`
      : `<button class="btn mt3 grow soft" data-a="expSend" data-id="${e.id}">${ic('send')}派出夥伴</button>`}
      ${e.history.length ? `<div class="xs faint mt2">上次：${esc(fmtDT(e.history[0].at))}・${esc(e.history[0].unit)}・${esc(e.history[0].loot.map(l => l.text).join('、').slice(0, 40))}</div>` : ''}
      <div class="row mt2"><button class="btn sm ghost" data-a="crud" data-s="expedition" data-id="${e.id}">${ic('edit')}編輯地點</button></div></div>`; }).join('')}
  <button class="add-tile" data-a="crud" data-s="expedition">${ic('plus')}新增遠征地點</button></div>`;
}
A.expSend = el => {
  const e = S.expeditions.find(x => x.id === el.dataset.id), us = unitsAvailable(); if (!e) return;
  if (!us.length) return banner('夥伴們都出門了，或是還沒有 Tulpa／OC 可以派', '遠征', 'compass');
  sheet(`<div class="sheet-h"><h3>派誰去「${esc(e.name)}」？</h3></div><div class="list">${us.map(u => `<button class="li" data-a="expGo" data-id="${e.id}" data-k="${u.k}"><span class="ico" style="--ib:${safeColor(u.color)}33;--ic:${safeColor(u.color)}">${ic(u.type === 'tulpa' ? 'companion' : 'bulb')}</span><span class="grow"><span class="t">${esc(u.name)}</span><span class="s">${u.sub}</span></span>${ic('chev')}</button>`).join('')}</div>`);
};
A.expGo = el => {
  const e = S.expeditions.find(x => x.id === el.dataset.id), [type, id] = el.dataset.k.split(':'); if (!e || e.run) return;
  closeSheet(); e.run = {unitType:type, unitId:id, startAt:nowISO(), endAt:new Date(Date.now() + e.minutes * 60000).toISOString(), state:'away'}; sfx('xylo'); commit();
  banner(`${unitName(e.run)} 出發去「${e.name}」了，${e.minutes >= 60 ? e.minutes / 60 + ' 小時' : e.minutes + ' 分鐘'}後回來`, '遠征隊', 'compass');
};
A.expCancel = el => { const e = S.expeditions.find(x => x.id === el.dataset.id); if (e) e.run = null; commit(); };
A.expClaim = el => {
  const e = S.expeditions.find(x => x.id === el.dataset.id); if (!e || !e.run || e.run.state !== 'ready') return;
  const name = unitName(e.run), run = e.run, loot = [], npc = run.unitType === 'tulpa' ? S.mailbox.npcs.find(n => n.tulpaId === run.unitId) : null;
  e.run = null; S.stats.expeditionsDone++;
  if (e.postcards.length){ const t = pick(e.postcards); deliverLetter(npc ? npc.id : '', `${name} 的明信片（${e.name}）`, t, 'postcard', npc ? '' : name); loot.push({icon:'mail', text:'一張明信片'}); }
  if (e.ocPrompts.length && Math.random() < .7){ const p = pick(e.ocPrompts); S.ocIdeas.unshift({id: uid('oc'), title:p, hair:'', species:'', contrast:'', accessory:'', palette:[], note:`來自遠征「${e.name}」的靈感題`, fav:false, at: nowISO()}); loot.push({icon:'bulb', text:`OC 靈感題：${p}`}); }
  if (e.words.length && Math.random() < .6){ const [w, mean, ex] = pick(e.words).split('|'); deliverLetter(npc ? npc.id : '', `英文單字卡：${w}`, `${w}\n${mean || ''}\n${ex || ''}`, 'word', npc ? '' : name); skillGain('sk_lang', 10, '遠征單字卡'); loot.push({icon:'book', text:`單字卡：${w}`}); }
  if (e.fragId && Math.random() * 100 < e.fragChance * RR().dropMult){ const n = rint(e.fragMin, Math.max(e.fragMin, e.fragMax)), f = grantFragment(e.fragId, n); if (f) loot.push({icon:iconOr(f.icon), text:`${f.name} ×${n}`}); }
  if (npc) gainAff(npc, 2); if (run.unitType === 'tulpa'){ const t = S.tulpas.find(x => x.id === run.unitId); if (t) t.intimacy = clamp(t.intimacy + 1, 0, 100); }
  e.history.unshift({at: nowISO(), unit:name, loot}); e.history = e.history.slice(0, 10); passExp(10); commit(); checkAchievements();
  say([`${name} 揉著眼睛回來了：「我回來囉！」`, `這趟「${e.name}」帶回了：\n${loot.map(l => '・' + l.text).join('\n')}`], {who:name}).then(() => sfx('chord'));
};
SCHEMA.expedition = {name:'遠征地點', prefix:'ex', icon:'compass', list:() => S.expeditions, defaults:() => ({name:'', place:'', minutes:30, color:'#4FB6E8', postcards:[], ocPrompts:[], words:[], fragId:'fr_feather', fragMin:1, fragMax:2, fragChance:70, run:null, history:[]}),
  fields:() => [{k:'name', label:'地點名稱', required:true}, {k:'place', label:'一句話場景'}, {k:'minutes', label:'遠征時間（分鐘；30／120／480 是推薦）', type:'number', min:1, step:5}, {k:'color', label:'代表色', type:'color'},
    {k:'postcards', label:'明信片語錄', type:'lines', hint:'一行一則，會隨機寄到神秘信箱'}, {k:'ocPrompts', label:'OC 靈感題', type:'lines', hint:'一行一題，會自動加進 OC 靈感'}, {k:'words', label:'英文單字卡', type:'lines', hint:'格式：單字|中文|例句'},
    {k:'fragId', label:'可能帶回的碎片', type:'select', options:_fragOpts}, {k:'fragMin', label:'最少', type:'number', min:1, step:1}, {k:'fragMax', label:'最多', type:'number', min:1, step:1}, {k:'fragChance', label:'帶回機率（%）', type:'number', min:0, max:100, step:5}],
  onSaved:item => { if (item && item.run && new Date(item.run.endAt) - new Date(item.run.startAt) !== item.minutes * 60000) item.run.endAt = new Date(new Date(item.run.startAt).getTime() + item.minutes * 60000).toISOString(); }};

/* =====================================================================
   神秘信箱
   ===================================================================== */
PAGES.mailbox = {title:'神秘信箱', icon:'mail', render:() => viewMailbox()};
function viewMailbox(){
  const tab = UI.mailTab || 'inbox', M = S.mailbox, filter = UI.mailKind || 'all';
  const letters = M.letters.filter(l => filter === 'all' || (filter === 'word' ? l.kind === 'word' : l.kind !== 'word'));
  return `<div class="npc-row">${M.npcs.map(n => `<button class="npc ${UI.mailNpc === n.id ? 'on' : ''}" style="--nc:${safeColor(n.color)}" data-a="npcSel" data-id="${n.id}" aria-label="${esc(n.name)}"><span class="npc-av">${ic(iconOr(n.icon, 'star'))}${M.letters.some(l => l.npcId === n.id && !l.read) ? '<i></i>' : ''}</span><small>${esc(n.name.split(' ')[0])}</small><span class="aff">${Array.from({length: 5}, (_, i) => `<b class="${i < affLevel(n) ? 'on' : ''}"></b>`).join('')}</span></button>`).join('')}<button class="npc add" data-a="crud" data-s="npc" aria-label="新增 NPC"><span class="npc-av">${ic('plus')}</span><small>新增</small></button></div>
  <div class="seg mt3"><button class="${tab === 'inbox' ? 'on' : ''}" data-a="mailTab" data-k="inbox">${ic('mail')}信件${unreadMail() ? ` (${unreadMail()})` : ''}</button><button class="${tab === 'npc' ? 'on' : ''}" data-a="mailTab" data-k="npc">${ic('heart')}好感度</button></div>
  ${tab === 'inbox' ? `<div class="chips mt3"><button class="chip ${filter === 'all' ? 'on' : ''}" data-a="mailKind" data-k="all">全部</button><button class="chip ${filter === 'letter' ? 'on' : ''}" data-a="mailKind" data-k="letter">信與明信片</button><button class="chip ${filter === 'word' ? 'on' : ''}" data-a="mailKind" data-k="word">單字卡</button></div>
    <div class="list mt2">${letters.map(l => { const n = npcById(l.npcId); return `<button class="li mail ${l.read ? '' : 'unread'}" data-a="mailOpen" data-id="${l.id}"><span class="ico" style="--ib:${safeColor(n ? n.color : '#B39CE6')}33;--ic:${safeColor(n ? n.color : '#B39CE6')}">${ic(l.kind === 'word' ? 'book' : l.kind === 'postcard' ? 'image' : 'mail')}</span><span class="grow"><span class="t wrap" style="display:block">${esc(l.subject)}</span><span class="s">${esc(n ? n.name : l.fromName || '夥伴')} · ${esc(fmtDT(l.at))}</span></span>${l.read ? '' : '<span class="dot2"></span>'}</button>`; }).join('') || emptyBox('mail', '信箱空空的，信會慢慢飄來。')}</div>
    <button class="add-tile" data-a="crud" data-s="letter">${ic('plus')}自己寫一張明信片（給自己或夥伴）</button>` : npcPanel()}`;
}
function npcPanel(){
  const n = npcById(UI.mailNpc) || S.mailbox.npcs[0]; if (!n) return emptyBox('heart', '還沒有 NPC。');
  const lv = affLevel(n), canChat = n.lastChatDate !== todayYMD();
  return `<div class="card npc-card mt3" style="--nc:${safeColor(n.color)}"><div class="row"><span class="npc-av big">${ic(iconOr(n.icon, 'star'))}</span><div class="grow"><div class="b" style="font-size:18px">${esc(n.name)}</div><div class="xs muted">${{future:'4D 未來的自己', tulpa:'Tulpa 夥伴', pets:'毛孩守護隊', custom:'自訂 NPC'}[n.kind] || 'NPC'} · 好感度 Lv.${lv}</div></div><button class="btn sm icon ghost" data-a="crud" data-s="npc" data-id="${n.id}" aria-label="編輯">${ic('edit')}</button></div>
    ${barHTML(n.affinity, safeColor(n.color))}<div class="row between xs muted mt2"><span class="tnum">${n.affinity}/100</span><span>回信、聊天、遠征都會增加好感度</span></div>
    <button class="btn mt3 grow ${canChat ? 'primary' : 'soft'}" data-a="npcChat" data-id="${n.id}">${ic('chat')}${canChat ? '聊聊天（今日 +2）' : '今天聊過了，再聽一段小劇場'}</button></div>
  ${sec('小劇場語錄', `<button class="btn sm soft" data-a="crud" data-s="theater" data-pid="${n.id}">${ic('plus')}新增</button>`)}
  <div class="list">${n.theater.slice().sort((a, b) => a.need - b.need).map(t => { const ok = n.affinity >= t.need; return `<button class="li ${ok ? '' : 'off'}" data-a="${ok ? 'theaterPlay' : 'crud'}" data-s="theater" data-pid="${n.id}" data-nid="${n.id}" data-id="${t.id}"><span class="ico">${ic(ok ? 'chat' : 'lock')}</span><span class="grow"><span class="t wrap" style="display:block">${ok ? esc(t.text) : '好感度 ' + t.need + ' 解鎖'}</span><span class="s">需要好感度 ${t.need}</span></span>${ok ? '' : ic('edit')}</button>`; }).join('') || emptyBox('chat', '還沒有小劇場語錄。')}</div>`;
}
A.mailTab = el => { UI.mailTab = el.dataset.k; render(); };
A.mailKind = el => { UI.mailKind = el.dataset.k; render(); };
A.npcSel = el => { UI.mailNpc = el.dataset.id; UI.mailTab = 'npc'; render(); };
A.mailOpen = el => {
  const l = S.mailbox.letters.find(x => x.id === el.dataset.id); if (!l) return; const n = npcById(l.npcId);
  if (!l.read){ l.read = true; S.stats.mailRead++; if (n) gainAff(n, 1); save(); }
  sfx('open');
  sheet(`<div class="letter" style="--nc:${safeColor(n ? n.color : '#B39CE6')}"><div class="xs muted">${esc(n ? n.name : l.fromName || '夥伴')} · ${esc(fmtDT(l.at))}</div><h3>${esc(l.subject)}</h3><p class="letter-body">${esc(l.body).replace(/\n/g, '<br>')}</p>
    ${l.reply ? `<p class="xs"><b>你回了：</b>${esc(l.reply)}</p>` : `<div class="chips mt3">${['謝謝你，我收到了', '我會好好的', '我也想你'].map(t => `<button class="chip" data-a="mailReply" data-id="${l.id}" data-t="${esc(t)}">${esc(t)}</button>`).join('')}</div>`}
    <div class="btn-row mt3"><button class="btn sm ghost" data-a="crud" data-s="letter" data-id="${l.id}">${ic('edit')}編輯</button></div></div>`);
  render();
};
A.mailReply = el => { const l = S.mailbox.letters.find(x => x.id === el.dataset.id); if (!l || l.reply) return; l.reply = el.dataset.t; const n = npcById(l.npcId); if (n) gainAff(n, 2); sfx('pop'); commit(); closeSheet(); banner('回信送出了', '神秘信箱', 'send'); };
A.npcChat = el => {
  const n = npcById(el.dataset.id); if (!n) return; const first = n.lastChatDate !== todayYMD();
  const ok = n.theater.filter(t => n.affinity >= t.need); if (first){ n.lastChatDate = todayYMD(); gainAff(n, 2); S.stats.mailRead += 0; commit(); }
  say(ok.length ? pick(ok).text : `${n.name}對你笑了笑，沒有說話。`, {who:n.name, color:n.color});
};
A.theaterPlay = el => { const n = npcById(el.dataset.nid), t = n && n.theater.find(x => x.id === el.dataset.id); if (t) say(t.text, {who:n.name, color:n.color}); };
SCHEMA.npc = {name:'NPC', prefix:'np', icon:'heart', list:() => S.mailbox.npcs, defaults:() => ({name:'', kind:'custom', tulpaId:'', color:'#B39CE6', icon:'star', affinity:0, autoLetters:true, lastLetterDate:'', lastChatDate:'', pool:[], theater:[]}),
  fields:() => [{k:'name', label:'名字', required:true}, {k:'kind', label:'類型', type:'pick', options:[{v:'future', l:'未來的自己'}, {v:'tulpa', l:'Tulpa'}, {v:'pets', l:'毛孩'}, {v:'custom', l:'自訂'}]},
    {k:'tulpaId', label:'對應 Tulpa（可選）', type:'select', options:() => [{v:'', l:'（無）'}, ...S.tulpas.map(t => ({v:t.id, l:t.name}))]}, {k:'color', label:'代表色', type:'color'}, {k:'icon', label:'圖示', type:'select', options:() => ['star', 'companion', 'paw', 'heart', 'moon', 'sun', 'leaf', 'feather', 'bulb'].map(v => ({v, l:v}))},
    {k:'affinity', label:'好感度（0～100）', type:'number', min:0, max:100, step:1}, {k:'autoLetters', label:'每天自動寄一張小紙條', type:'toggle'}, {k:'pool', label:'小紙條語錄', type:'lines', hint:'一行一則，每天隨機寄一則'}]};
SCHEMA.theater = {name:'小劇場語錄', prefix:'th', icon:'chat', list:pid => (npcById(pid) || {theater: []}).theater, defaults:() => ({need:0, text:''}), fields:() => [{k:'need', label:'解鎖所需好感度', type:'number', min:0, max:100, step:5}, {k:'text', label:'台詞／小劇場', type:'textarea', required:true}]};
SCHEMA.letter = {name:'信件', prefix:'ml', icon:'mail', list:() => S.mailbox.letters, defaults:() => ({npcId:(S.mailbox.npcs[0] || {}).id || '', kind:'postcard', subject:'', body:'', fromName:'', at:nowISO(), read:false, reply:''}),
  fields:() => [{k:'npcId', label:'寄件人', type:'select', options:() => S.mailbox.npcs.map(n => ({v:n.id, l:n.name}))}, {k:'kind', label:'種類', type:'pick', options:[{v:'postcard', l:'明信片'}, {v:'letter', l:'信'}, {v:'word', l:'單字卡'}]}, {k:'subject', label:'標題', required:true}, {k:'body', label:'內容', type:'textarea'}]};

/* =====================================================================
   公會木板：揭榜、蓋蠟印
   ===================================================================== */
PAGES.bounty = {title:'公會木板', icon:'pin', render:() => viewBounty()};
function viewBounty(){
  const st = k => S.guildBounties.filter(b => b.status === k);
  const note = (b, i) => { const cm = b.commissionId ? S.commissions.find(c => c.id === b.commissionId) : null, amt = cm ? cm.priceTWD : b.amountTWD, rot = ((i * 37) % 7 - 3) * .8;
    return `<div class="notice ${b.status}" style="--rot:${rot}deg"><i class="pin-h"></i><div class="nt-k">${b.kind === 'commission' ? '委託' : '創作'}</div><div class="nt-t wrap">${esc(b.title)}</div><div class="nt-m">${esc(b.client)}${b.deadline ? ` · 截止 ${esc(b.deadline.slice(5))}` : ''}</div>
      <div class="nt-r">${amt ? `<span>${ic('wallet')}${money(amt)}</span>` : ''}<span>${ic('bells')}${b.rewardBells}</span>${b.rewardSeals ? `<span>${ic('star')}${b.rewardSeals}</span>` : ''}</div>
      <div class="btn-row mt2">${b.status === 'posted' ? `<button class="btn sm primary grow" data-a="bountyAccept" data-id="${b.id}">${ic('check')}揭榜</button>` : b.status === 'accepted' ? `<button class="btn sm star grow" data-a="bountySeal" data-id="${b.id}">${ic('seal')}交件・蓋蠟印</button>` : `<span class="tag leaf grow center">${ic('check')}已送達 ${esc(fmtDT(b.sealedAt, false))}</span>`}<button class="btn sm icon ghost" data-a="crud" data-s="bounty" data-id="${b.id}" aria-label="編輯">${ic('edit')}</button></div></div>`; };
  return `<div class="card tight"><div class="row">${ic('pin')}<div class="grow"><div class="b">真實接案與創作的木板</div><div class="xs muted">揭榜接下委託，完成後蓋上蠟印，會一鍵同步記帳本收入、更新委託進度，並發放星輝印章。</div></div></div></div>
  ${sec('公告欄（待揭榜）', `<span class="xs faint">${st('posted').length} 張</span>`)}<div class="board">${st('posted').map(note).join('') || '<p class="xs faint center">木板空空的，貼一張新的吧。</p>'}</div>
  ${sec('進行中', `<span class="xs faint">${st('accepted').length} 張</span>`)}<div class="board">${st('accepted').map(note).join('') || '<p class="xs faint center">還沒有接下的委託。</p>'}</div>
  <button class="add-tile" data-a="crud" data-s="bounty">${ic('plus')}貼一張新委託單</button>
  ${st('delivered').length ? `${sec('蠟印存檔', `<span class="xs faint">累計 ${S.stats.bountiesSealed} 件</span>`)}<div class="board small">${st('delivered').slice(0, 8).map(note).join('')}</div>` : ''}`;
}
A.bountyAccept = el => {
  const b = S.guildBounties.find(x => x.id === el.dataset.id); if (!b || b.status !== 'posted') return; sfx('stamp');
  const o = overlay(`<div class="tear-stage"><div class="paper"><div class="half l"><b>${esc(b.title)}</b></div><div class="half r"><b>${esc(b.title)}</b></div></div><div class="cap">揭榜！</div></div>`, 'itemget tear'); buzz(25);
  setTimeout(() => { closeOverlay(o); b.status = 'accepted'; b.acceptedAt = nowISO(); const cm = b.commissionId && S.commissions.find(c => c.id === b.commissionId); if (cm && cm.stage === '草稿'){ } commit(); banner(`接下「${b.title}」，加油，慢慢來`, '公會木板', 'pin'); }, 1500);
};
A.bountySeal = el => {
  const b = S.guildBounties.find(x => x.id === el.dataset.id); if (!b || b.status !== 'accepted') return;
  const o = overlay(`<div class="seal-stage"><div class="env"><div class="flap"></div><div class="body"></div><div class="wax">${ic('seal')}</div></div><div class="cap">蓋下蠟印，交件完成</div></div>`, 'itemget sealing'); sfx('stamp'); buzz(30);
  setTimeout(() => { closeOverlay(o); finishBounty(b); }, 1700);
};
function finishBounty(b){
  const cm = b.commissionId ? S.commissions.find(c => c.id === b.commissionId) : null; let income = 0;
  if (cm){ income = Math.max(0, cm.priceTWD - (cm.depositPaid ? cm.depositTWD : 0)); cm.stage = '已交稿'; cm.depositPaid = true; cm.finalPaid = true; cm.updatedAt = nowISO(); }
  else income = +b.amountTWD || 0;
  if (income > 0){ S.transactions.unshift({id: uid('tx'), type:'income', amount:income, category:'委託收入', accountId: b.accountId || 'acc_dream', at: nowISO(), note:`蠟印交件：${b.title}`, tags:['接案', '木板'], mood:'平穩'}); skillGain('sk_caravan', 12, '接案入帳'); }
  b.status = 'delivered'; b.sealedAt = nowISO(); S.stats.bountiesSealed++;
  award(b.rewardBells, b.rewardTickets); const sl = addSeals((+b.rewardSeals || 0) || RR().sealSources.bounty * 0); if (b.rewardSeals === undefined) addSeals(RR().sealSources.bounty);
  passExp(RR().passExp.bounty, true); skillGain('sk_art', 20, '交件'); onQuestStampOnly(); commit(); checkAchievements();
  itemGet({icon:'seal', color:'#FF93B0', title:`蠟印送達：${b.title}`, sub: income > 0 ? `已同步記帳本收入 ${money(income)}，委託進度更新為「已交稿」。` : '創作完成，星輝印章已入袋。', who:'公會木板'});
}
SCHEMA.bounty = {name:'委託單', prefix:'gb', icon:'pin', list:() => S.guildBounties, defaults:() => ({title:'', client:'', kind:'commission', commissionId:'', amountTWD:0, accountId:'acc_dream', rewardBells:200, rewardTickets:0, rewardSeals:1, deadline:'', status:'posted', acceptedAt:'', sealedAt:'', note:''}),
  fields:() => [{k:'title', label:'委託名稱', required:true}, {k:'client', label:'委託人／來源', ph:'客人名字或「自己」'}, {k:'kind', label:'類型', type:'pick', options:[{v:'commission', l:'接案委託'}, {v:'creative', l:'自發創作'}]},
    {k:'commissionId', label:'連動記帳本的委託（可選，交件時一鍵入帳）', type:'select', options:() => [{v:'', l:'（不連動）'}, ...S.commissions.map(c => ({v:c.id, l:`${c.title}（${money(c.priceTWD)}）`}))]},
    {k:'amountTWD', label:'未連動時的入帳金額 NT$', type:'number', min:0, step:50}, {k:'accountId', label:'入帳帳戶', type:'select', options:() => S.accounts.map(a => ({v:a.id, l:a.name}))},
    {k:'rewardBells', label:'獎勵鈴錢', type:'number', min:0, step:50}, {k:'rewardTickets', label:'獎勵扭蛋券', type:'number', min:0, step:1}, {k:'rewardSeals', label:'獎勵星輝印章', type:'number', min:0, step:1}, {k:'deadline', label:'截止日', type:'date'}, {k:'note', label:'備註', type:'textarea'}]};

/* =====================================================================
   神社抽籤與幸運轉盤
   ===================================================================== */
PAGES.fortune = {title:'神社轉盤', icon:'wheel', render:() => viewFortune()};
const WHEEL_COLORS = ['#FF93B0', '#FFCF3F', '#62CDEE', '#8FD66B', '#A58BE8', '#FF9F45', '#17C3AD'];
const parseWheel = w => (w.items || []).map((t, i) => { const m = String(t).match(/^(.*?)\*(\d+)$/); return {label: m ? m[1].trim() : String(t), weight: m ? +m[2] : 1, color: WHEEL_COLORS[i % WHEEL_COLORS.length]}; });
let WHEEL_ROT = 0, WHEEL_BUSY = false;
function wheelSVG(w){
  const items = parseWheel(w), tot = items.reduce((s, x) => s + x.weight, 0) || 1; let a0 = -90, out = '';
  items.forEach(it => { const a = it.weight / tot * 360, a1 = a0 + a, r = 100, x0 = Math.cos(a0 * Math.PI / 180) * r, y0 = Math.sin(a0 * Math.PI / 180) * r, x1 = Math.cos(a1 * Math.PI / 180) * r, y1 = Math.sin(a1 * Math.PI / 180) * r;
    const mid = (a0 + a1) / 2; out += `<path d="M0 0L${x0.toFixed(2)} ${y0.toFixed(2)}A100 100 0 ${a > 180 ? 1 : 0} 1 ${x1.toFixed(2)} ${y1.toFixed(2)}Z" fill="${it.color}" stroke="#fff" stroke-width="3"/><text transform="rotate(${mid.toFixed(1)}) translate(60 0)" text-anchor="middle" dominant-baseline="middle" font-size="${items.length > 6 ? 9 : 11}" font-weight="800" fill="#352F55" transform-origin="0 0"><tspan transform="rotate(0)">${esc(it.label.slice(0, 8))}</tspan></text>`; a0 = a1; });
  return `<svg class="wheel" viewBox="-110 -112 220 224" aria-label="${esc(w.name)}"><g id="wheelg" style="transform:rotate(${WHEEL_ROT}deg)">${out}<circle r="14" fill="#fff" stroke="#352F55" stroke-width="3"/></g><path d="M-9 -112h18l-9 20z" fill="#FF7366" stroke="#352F55" stroke-width="3" stroke-linejoin="round"/></svg>`;
}
function viewFortune(){
  const F = S.fortuneWheel, o = F.omikuji, drawn = o.lastDraw === todayYMD(), wh = F.wheels.find(x => x.id === UI.wheelId) || F.wheels[0];
  return `<div class="card shrine"><div class="row"><div class="grow"><div class="b">神社抽籤</div><div class="xs muted">每天一次免費。結果只有「好」和「更好」，抽到什麼都是祝福。</div></div><button class="btn ${drawn ? 'soft' : 'primary'}" data-a="omikuji">${ic('sparkle')}${drawn ? `再抽（${RR().omikujiRetry} 鈴錢）` : '抽今日籤'}</button></div>
    ${o.today ? `<div class="slip mt3" style="--rc:${safeColor(o.today.color)}"><b>${esc(o.today.rank)}</b><p>${esc(o.today.text)}</p><small>${esc(o.today.advice)}</small></div>` : ''}
    <div class="row between mt2"><button class="btn sm ghost" data-a="push" data-p="slipList">${ic('list')}籤詩列表</button><span class="xs faint">累計抽籤 ${S.stats.fortuneDraws} 次</span></div></div>
  ${sec('幸運轉盤', `<button class="btn sm soft" data-a="crud" data-s="wheel">${ic('plus')}新轉盤</button>`)}
  <div class="chips scroll">${F.wheels.map(w => `<button class="chip ${wh && wh.id === w.id ? 'on' : ''}" data-a="wheelSel" data-id="${w.id}">${esc(w.name)}</button>`).join('')}</div>
  ${wh ? `<div class="card center mt2">${wheelSVG(wh)}<button class="btn primary big mt2" data-a="wheelSpin" data-id="${wh.id}">${ic('refresh')}轉！</button><p class="xs muted mt2">選擇癱瘓的時候，交給轉盤決定。每次附贈 ${RR().wheelMin}～${RR().wheelMax} 鈴錢。</p><div class="btn-row mt2"><button class="btn sm ghost" data-a="crud" data-s="wheel" data-id="${wh.id}">${ic('edit')}編輯選項</button></div></div>` : ''}
  ${F.history.length ? `${sec('最近的決定')}<div class="list">${F.history.slice(0, 6).map(h => `<div class="li"><span class="ico">${ic('wheel')}</span><span class="grow"><span class="t">${esc(h.result)}</span><span class="s">${esc(h.wheel)} · ${esc(fmtDT(h.at))}</span></span></div>`).join('')}</div>` : ''}`;
}
PAGES.slipList = {title:'籤詩列表', icon:'list', render:() => `<div class="list">${S.fortuneWheel.omikuji.slips.map(s => `<button class="li" data-a="crud" data-s="slip" data-id="${s.id}"><span class="ico" style="--ib:${safeColor(s.color)}33;--ic:${safeColor(s.color)}">${ic('sparkle')}</span><span class="grow"><span class="t">${esc(s.rank)}</span><span class="s wrap">${esc(s.text)}</span></span>${ic('edit')}</button>`).join('')}</div><button class="add-tile" data-a="crud" data-s="slip">${ic('plus')}新增籤詩</button>`};
SUB_PAGE_PARENT.slipList = 'fortune';
A.wheelSel = el => { UI.wheelId = el.dataset.id; WHEEL_ROT = 0; render(); };
A.wheelSpin = el => {
  if (WHEEL_BUSY) return; const w = S.fortuneWheel.wheels.find(x => x.id === el.dataset.id); if (!w) return;
  const items = parseWheel(w); if (items.length < 2) return toast('轉盤至少要有 2 個選項。');
  const tot = items.reduce((s, x) => s + x.weight, 0); let r = Math.random() * tot, idx = 0; for (let i = 0; i < items.length; i++){ r -= items[i].weight; if (r <= 0){ idx = i; break; } }
  let acc = 0; for (let i = 0; i < idx; i++) acc += items[i].weight / tot * 360; const center = acc + items[idx].weight / tot * 180;
  const target = WHEEL_ROT - (WHEEL_ROT % 360) + 360 * 6 + (360 - center); WHEEL_BUSY = true; sfx('gacha');
  const g = $('#wheelg'); const a = anim(g, [{transform:`rotate(${WHEEL_ROT}deg)`}, {transform:`rotate(${target}deg)`}], {duration:4200, easing:'cubic-bezier(.12,.7,.1,1)', fill:'forwards'});
  const end = () => {
    WHEEL_ROT = target % 360 + 360 * 0; WHEEL_BUSY = false; if (g){ g.style.transform = `rotate(${WHEEL_ROT}deg)`; } try { a && a.cancel(); } catch (e) {}
    w.spins++; S.stats.wheelSpins++; S.fortuneWheel.history.unshift({at: nowISO(), wheel: w.name, result: items[idx].label}); S.fortuneWheel.history = S.fortuneWheel.history.slice(0, 30);
    const b = rint(RR().wheelMin, RR().wheelMax); award(b, 0); passExp(2); commit(); checkAchievements(); sfx('chord');
    say(`轉盤停在了：\n「${items[idx].label}」\n就這個吧！（+${b} 鈴錢）`, {who:'幸運轉盤'});
  };
  whenDone(a, end); if (!a) end();
};
A.omikuji = () => {
  const o = S.fortuneWheel.omikuji, drawn = o.lastDraw === todayYMD();
  if (drawn){ if (S.profile.bells < RR().omikujiRetry) return banner('鈴錢不夠再抽，明天會有新的一支籤', '神社', 'sparkle'); S.profile.bells -= RR().omikujiRetry; }
  if (!o.slips.length) return toast('籤筒是空的，先新增籤詩。');
  const slip = pick(o.slips); o.today = {...slip}; o.lastDraw = todayYMD(); o.history.unshift({at: nowISO(), rank: slip.rank}); o.history = o.history.slice(0, 40); S.stats.fortuneDraws++;
  skillGain('sk_witch', 8, '神社抽籤'); sfx('stamp'); buzz(25);
  const ov = overlay(`<div class="omi-stage"><svg class="tube" viewBox="0 0 120 150" aria-hidden="true"><rect x="30" y="40" width="60" height="100" rx="10" fill="#E0A048"/><rect x="30" y="40" width="60" height="16" rx="8" fill="#C98A3F"/><ellipse cx="60" cy="40" rx="30" ry="8" fill="#7A4A1E"/><g class="sticks"><rect x="44" y="10" width="5" height="36" rx="2" fill="#F7E3B2"/><rect x="56" y="4" width="5" height="42" rx="2" fill="#F7E3B2"/><rect x="68" y="12" width="5" height="34" rx="2" fill="#F7E3B2"/></g><text x="60" y="104" text-anchor="middle" font-size="22" font-weight="900" fill="#fff">籤</text></svg>
    <div class="slip big" style="--rc:${safeColor(slip.color)}"><b>${esc(slip.rank)}</b><p>${esc(slip.text)}</p><small>${esc(slip.advice)}</small></div></div><button class="btn star big" data-a="closeOmi">收下籤詩</button>`, 'itemget omikuji');
  const b = rint(10, 30); award(b, 0); commit(); setTimeout(() => burst(PHONE.clientWidth / 2, 250, 22), 1500);
};
A.closeOmi = () => { const o = $('.overlay.omikuji'); if (o) closeOverlay(o); };
SCHEMA.wheel = {name:'轉盤', prefix:'wh', icon:'wheel', list:() => S.fortuneWheel.wheels, defaults:() => ({name:'', items:[], spins:0}), fields:() => [{k:'name', label:'轉盤名稱', required:true, ph:'例如：今天畫什麼'}, {k:'items', label:'選項（一行一個；加「*2」表示兩倍機率，例如：火鍋*2）', type:'lines'}],
  validate:v => v.items.length < 2 ? '至少要 2 個選項。' : ''};
SCHEMA.slip = {name:'籤詩', prefix:'sl', icon:'sparkle', list:() => S.fortuneWheel.omikuji.slips, defaults:() => ({rank:'吉', text:'', advice:'', color:'#FFCF3F'}), fields:() => [{k:'rank', label:'籤等', required:true, ph:'大吉／中吉／星吉'}, {k:'text', label:'籤詩', type:'textarea'}, {k:'advice', label:'今日小建議'}, {k:'color', label:'顏色', type:'color'}]};

/* =====================================================================
   吟遊詩人
   ===================================================================== */
PAGES.chronicle = {title:'吟遊詩人', icon:'scroll', render:() => viewChronicle()};
function viewChronicle(){
  const k = UI.chronKind || 'week', list = S.chronicles.filter(c => c.kind === k), cur = list[0];
  return `<div class="card tight"><div class="row">${ic('scroll')}<div class="grow"><div class="b">冒險紀</div><div class="xs muted">吟遊詩人只記錄你的高光與累積，沒有缺點欄，也沒有「沒做到」。</div></div></div></div>
  <div class="seg mt3">${[['week', '週報'], ['month', '月報'], ['year', '年報']].map(([x, l]) => `<button class="${k === x ? 'on' : ''}" data-a="chronKind" data-k="${x}">${l}</button>`).join('')}</div>
  <button class="btn primary big grow mt3" data-a="chronGen">${ic('scroll')}翻開${{week:'本週', month:'本月', year:'今年'}[k]}的冒險紀</button>
  ${cur ? chronCard(cur, true) : emptyBox('scroll', '還沒有這一類的紀錄，按上面的按鈕讓詩人寫一篇。')}
  ${list.length > 1 ? `${sec('往期', `<span class="xs faint">${list.length - 1} 篇</span>`)}${list.slice(1, 8).map(c => chronCard(c, false)).join('')}` : ''}`;
}
function chronCard(c, open){
  return `<div class="card chron mt3 ${open ? 'open' : ''}"><div class="row between"><div><div class="xs muted">${esc(c.periodKey)}</div><div class="b" style="font-size:17px">${esc(c.title)}</div></div><button class="btn sm icon ghost" data-a="chronDel" data-id="${c.id}" aria-label="刪除">${ic('trash')}</button></div>
    ${c.best ? `<p class="chron-best">「${esc(c.best)}」</p>` : ''}<ul class="chron-list">${c.highlights.map(h => `<li>${ic(iconOr(h.icon, 'star'))}<span>${esc(h.text)}</span></li>`).join('')}</ul><p class="chron-poem">${esc(c.poem)}</p></div>`;
}
A.chronKind = el => { UI.chronKind = el.dataset.k; render(); };
A.chronGen = () => { const c = genChronicle(UI.chronKind || 'week'); S.stats.chroniclesRead++; sfx('open'); commit(); banner('詩人寫好了，你今天也值得被好好記錄', '吟遊詩人', 'scroll'); };
A.chronDel = el => { const i = S.chronicles.findIndex(c => c.id === el.dataset.id); if (i >= 0) S.chronicles.splice(i, 1); commit(); };

/* =====================================================================
   永久集章
   ===================================================================== */
PAGES.stamps = {title:'永久集章', icon:'stamp', render:() => viewStamps()};
function viewStamps(){
  const L = S.loginStamp, today = new Date(), days = []; for (let i = 55; i >= 0; i--){ const d = new Date(today); d.setDate(d.getDate() - i); days.push(ymdOf(d)); }
  const set = new Set(L.days), next = L.milestones.filter(m => L.total < m.at).sort((a, b) => a.at - b.at)[0];
  return `<div class="card stamp-hero"><div class="sh-n tnum">${L.total}</div><div class="grow"><div class="b">累計登入天數</div><div class="xs muted">只增不減。中斷幾天不會歸零，下次回來照樣蓋上今天的章。</div></div>${ic('stamp')}</div>
  ${hasBuff() ? `<div class="card tight mt3 buff-card">${ic('cup')}<div class="grow"><div class="b">休養歸來 Buff</div><div class="xs">接下來 ${L.comeback.remaining} 個任務的鈴錢與扭蛋券 ×${RR().comebackMult}。</div></div></div>` : ''}
  <div class="card tight mt3"><div class="login-grid">${days.map(d => `<i class="${set.has(d) ? 'on' : ''} ${d === todayYMD() ? 'today' : ''}" title="${d}"></i>`).join('')}</div><div class="row between xs muted mt2"><span>最近 8 週</span><span>${next ? `下一個里程碑：第 ${next.at} 天（還差 ${next.at - L.total} 天）` : '所有里程碑都達成了'}</span></div></div>
  ${sec('里程碑獎勵', `<button class="btn sm soft" data-a="crud" data-s="stampMs">${ic('plus')}新增</button>`)}
  <div class="list">${L.milestones.slice().sort((a, b) => a.at - b.at).map(m => { const ok = L.total >= m.at; const r = {type:m.rewardType, amount:m.amount, text:m.text, label:''}; return `<div class="li ${m.claimed ? 'off' : ''}"><span class="ico" style="--ib:${rewardColor(r)}33;--ic:${rewardColor(r)}">${ic(m.claimed ? 'check' : rewardIcon(r))}</span><span class="grow"><span class="t">第 ${m.at} 天</span><span class="s">${esc(rewardText(r))}</span></span>${m.claimed ? '<span class="tag leaf">已領</span>' : `<button class="btn sm ${ok ? 'star' : 'soft'}" data-a="stampClaim" data-id="${m.id}" ${ok ? '' : 'aria-disabled="true"'}>${ok ? '領取' : ic('lock') + '未達'}</button>`}<button class="btn sm icon ghost" data-a="crud" data-s="stampMs" data-id="${m.id}" aria-label="編輯">${ic('edit')}</button></div>`; }).join('')}</div>
  <p class="xs faint mt3">想知道回歸 Buff 怎麼觸發？離開超過 ${RR().comebackDays} 天再打開，就會有一杯溫柔茶飲等你。</p>`;
}
A.stampClaim = el => {
  const m = S.loginStamp.milestones.find(x => x.id === el.dataset.id), L = S.loginStamp; if (!m || m.claimed || L.total < m.at) return;
  m.claimed = true; const r = {type:m.rewardType, amount:m.amount, text:m.text, label:''}; grantReward(r, 'stamp'); commit();
  itemGet({icon:rewardIcon(r), color:rewardColor(r), title:rewardText(r), sub:`累計登入 ${m.at} 天紀念`, who:'永久集章'});
};
SCHEMA.stampMs = {name:'集章里程碑', prefix:'lm', icon:'stamp', list:() => S.loginStamp.milestones, defaults:() => ({at:50, rewardType:'bells', amount:300, text:'', claimed:false}),
  fields:() => [{k:'at', label:'累計登入天數', type:'number', min:1, step:1}, {k:'rewardType', label:'獎勵類型', type:'pick', options:REWARD_TYPES.filter(t => t.v !== 'fragment' && t.v !== 'title')}, {k:'amount', label:'數量', type:'number', min:0, step:1}, {k:'text', label:'現實獎勵內容（類型為現實時）'}]};
function rpgBoot(){
  const L = S.loginStamp;
  if (S.meta.pendingComeback){
    S.meta.pendingComeback = false; save();
    const o = overlay(`<div class="tea-stage"><svg viewBox="0 0 160 150" aria-hidden="true"><ellipse cx="80" cy="132" rx="56" ry="8" fill="rgba(0,0,0,.1)"/><g class="steam"><path d="M62 40q-8 -12 0 -22M80 36q-8 -12 0 -22M98 40q-8 -12 0 -22" fill="none" stroke="#fff" stroke-width="5" stroke-linecap="round"/></g><path d="M34 54h92v40a40 40 0 0 1-40 40h-12a40 40 0 0 1-40-40z" fill="#FF93B0"/><path d="M126 66h8a16 16 0 0 1 0 32h-12" fill="none" stroke="#FF93B0" stroke-width="9" stroke-linecap="round"/><ellipse cx="80" cy="54" rx="46" ry="9" fill="#FFD9A8"/><circle cx="64" cy="92" r="5" fill="#fff" opacity=".5"/></svg><div class="cap">歡迎回來</div></div><button class="btn star big" data-a="closeTea">喝一口茶</button>`, 'itemget tea');
    sfx('chord'); say([`歡迎回來，${S.profile.nickname}。`, `我泡了一杯溫柔的茶。${RR().comebackDays} 天沒見，你不用解釋，也不用補回什麼。`, `接下來的 ${RR().comebackQuests} 個任務，獎勵都會變成 ${RR().comebackMult} 倍，當作我給你的歡迎禮。`], {who:'Lifa'});
  } else if (S.meta.pendingSeason){ const t = S.meta.pendingSeason; S.meta.pendingSeason = ''; save(); setTimeout(() => say([`新的賽季到了：${seasonOf().name}。`, t], {who:'季節通行證'}), 600); }
  else if (S.meta.pendingCarry){ S.meta.pendingCarry = false; save(); setTimeout(() => banner('新的一個月！沒做完的月度任務，進度都原封不動帶過來了', '每月遠征', 'moon'), 900); }
  S.craftingRecipes.forEach(r => { if (r.fragA === undefined) syncRecipeFields(r); });
}
A.closeTea = () => { const o = $('.overlay.tea'); if (o) closeOverlay(o); };

/* =====================================================================
   稱號機（前綴＋後綴＋副職業）與天氣 Buff
   ===================================================================== */
PAGES.titles = {title:'稱號機', icon:'tag', render:() => viewTitles()};
function viewTitles(){
  const T = S.titleParts, t = titleText(), w = weatherState();
  const pickRow = (kind, arr, label, sel) => `${sec(label, `<button class="btn sm soft" data-a="crud" data-s="${kind}">${ic('plus')}新增</button>`)}<div class="chips scroll">${arr.map(p => `<button class="chip ${sel === p.id ? 'on' : ''} ${p.locked ? 'off' : ''}" data-a="${p.locked ? 'titleLocked' : 'titlePick'}" data-k="${kind}" data-id="${p.id}">${p.locked ? ic('lock') : ''}${esc(p.text || p.name)}</button>`).join('')}</div>`;
  return `<div class="card title-card"><div class="tc-main">${esc(t.main)}</div><div class="tc-sub">${ic(iconOr(t.jobIcon, 'star'))}${esc(t.job)}　·　${esc(S.profile.nickname)}</div></div>
  <div class="card tight mt3"><div class="row">${ic(w.main.icon)}<div class="grow"><div class="b">${esc(w.main.label)}</div><div class="xs muted">依你的能量檔位、社交電量與目前狀態自動變化，沒有任何批評。</div></div></div>
    ${w.buffs.length ? `<div class="chips mt2">${w.buffs.map(b => `<span class="chip on" style="--cc:${b.color}">${ic(b.icon)}${esc(b.label)}</span>`).join('')}</div>` : '<p class="xs faint mt2">目前沒有額外 Buff。</p>'}</div>
  ${pickRow('prefix', T.prefixes, '前綴', T.selected.prefix)}${pickRow('suffix', T.suffixes, '後綴', T.selected.suffix)}
  ${sec('副職業', `<button class="btn sm soft" data-a="crud" data-s="subJob">${ic('plus')}新增</button>`)}<div class="chips scroll">${T.subJobs.map(j => `<button class="chip ${T.selected.subJob === j.id ? 'on' : ''}" data-a="titlePick" data-k="subJob" data-id="${j.id}">${ic(iconOr(j.icon, 'star'))}${esc(j.name)}</button>`).join('')}</div>
  <p class="xs faint mt3">長按不好用？點已選的詞再點一次會進入編輯（在手機上請用「編輯」按鈕）。</p>
  <div class="btn-row mt2"><button class="btn sm soft" data-a="titleEdit" data-k="prefix">${ic('edit')}編輯目前前綴</button><button class="btn sm soft" data-a="titleEdit" data-k="suffix">${ic('edit')}編輯目前後綴</button></div>`;
}
A.titlePick = el => { const map = {prefix:'prefix', suffix:'suffix', subJob:'subJob'}; S.titleParts.selected[map[el.dataset.k]] = el.dataset.id; sfx('pop'); commit(); };
A.titleLocked = el => { const arr = el.dataset.k === 'prefix' ? S.titleParts.prefixes : S.titleParts.suffixes, p = arr.find(x => x.id === el.dataset.id); banner(p && p.hint ? `解鎖方式：${p.hint}` : '這個詞彙還沒解鎖', '稱號機', 'tag'); };
A.titleEdit = el => { const id = S.titleParts.selected[el.dataset.k]; crud(el.dataset.k, id); };
SCHEMA.prefix = {name:'稱號前綴', prefix:'tp', icon:'tag', list:() => S.titleParts.prefixes, defaults:() => ({text:'', locked:false, hint:''}), fields:() => [{k:'text', label:'前綴詞（例如：晨光的）', required:true}, {k:'locked', label:'設為上鎖（需要解鎖）', type:'toggle'}, {k:'hint', label:'解鎖方式說明'}]};
SCHEMA.suffix = {name:'稱號後綴', prefix:'tp', icon:'tag', list:() => S.titleParts.suffixes, defaults:() => ({text:'', locked:false, hint:''}), fields:() => [{k:'text', label:'後綴詞（例如：顯化師）', required:true}, {k:'locked', label:'設為上鎖（需要解鎖）', type:'toggle'}, {k:'hint', label:'解鎖方式說明'}]};
SCHEMA.subJob = {name:'副職業', prefix:'tp', icon:'star', list:() => S.titleParts.subJobs, defaults:() => ({name:'', icon:'star'}), fields:() => [{k:'name', label:'副職業名稱', required:true}, {k:'icon', label:'圖示', type:'select', options:() => ['brush', 'cards', 'wallet', 'book', 'paw', 'wand', 'star', 'heart', 'gem', 'leaf'].map(v => ({v, l:v}))}]};

/* =====================================================================
   創世主調校面板
   ===================================================================== */
PAGES.genesis = {title:'創世調校', icon:'sliders', render:() => viewGenesis()};
const ruleGet = k => k.split('.').reduce((o, x) => (o == null ? o : o[x]), RR());
function ruleIn(label, k, {step = 1, min = 0, max = 9999, hint = ''} = {}){ return `<label class="field rule"><span class="lab">${esc(label)}</span><input type="number" inputmode="decimal" data-ch="rule" data-k="${k}" step="${step}" min="${min}" max="${max}" value="${ruleGet(k)}">${hint ? `<small>${esc(hint)}</small>` : ''}</label>`; }
function viewGenesis(){
  const R_ = RR(), c = S.currencies;
  return `<div class="card"><div class="row between"><div class="b">雙貨幣</div><span class="xs faint">不會爆炸的經濟</span></div>
    <div class="coin-row mt2"><div class="coin"><span class="ci" style="--cc:#E3B52E">${ic('bells')}</span><b class="tnum">${num(S.profile.bells)}</b><small>${esc(c.bells.name)} · 累計 ${num(c.bells.lifetime)}</small></div><div class="coin"><span class="ci" style="--cc:#FFCF3F">${ic('star')}</span><b class="tnum">${c.starSeals.count}</b><small>${esc(c.starSeals.name)} · 累計 ${c.starSeals.lifetime}</small></div></div>
    <p class="xs muted mt2">${esc(c.bells.note)}<br>${esc(c.starSeals.note)}　大獎兌換時會同時核對記帳本可用餘額，並支援 24 小時冷靜願望箱鎖定。</p>
    <div class="btn-row mt2"><button class="btn sm soft" data-a="openApp" data-p="shop">${ic('bag')}前往商城</button><button class="btn sm soft" data-a="crud" data-s="currency" data-id="starSeals">${ic('edit')}調整印章</button></div></div>
  ${sec('掉落倍率')}<div class="card tight"><div class="rule-grid">${ruleIn('鈴錢倍率', 'bellsMult', {step:.1, max:20})}${ruleIn('扭蛋券倍率', 'ticketMult', {step:.1, max:20})}${ruleIn('星輝印章倍率', 'sealMult', {step:.1, max:20})}${ruleIn('經驗倍率', 'expMult', {step:.1, max:20})}${ruleIn('碎片掉落倍率', 'dropMult', {step:.1, max:20})}</div></div>
  ${sec('戰鬥與賽季')}<div class="card tight"><div class="rule-grid">${ruleIn('靈感爆擊機率（0～1）', 'critChance', {step:.05, max:1})}${ruleIn('爆擊倍數', 'critMult', {step:.5, min:1, max:20})}${ruleIn('每專注 1 分鐘的傷害', 'hpPerMin', {step:.5, min:.5, max:20})}${ruleIn('弱點任務傷害倍數', 'weakMult', {step:.5, min:0, max:10})}${ruleIn('每級所需賽季 EXP', 'expPerLevel', {step:10, min:10, max:5000})}</div></div>
  ${sec('賽季 EXP 節奏', `<span class="xs faint">做得少的日子也不會被甩在後面</span>`)}<div class="card tight"><div class="rule-grid">${ruleIn('每天全額的日常 EXP', 'passDailySoft', {step:1, min:0, max:500})}${ruleIn('超過後的折算（0～1）', 'passOverflowRate', {step:.05, max:1})}${ruleIn('每個沒打開的日子存入休息 EXP', 'restedPerDay', {step:5, max:500})}${ruleIn('休息存摺上限', 'restedMax', {step:10, max:5000})}</div>
    <p class="xs muted mt2">日常來源（微任務、每日、每週任務、專注、奇遇、塔羅、覆寫）每天前幾點全額，之後按折算計；每日第一個章、月／季／年任務、主線、Boss、每週團本、交件不受限。休息存摺會讓之後獲得的 EXP 加倍，直到用完。</p></div>
  ${sec('技能樹')}<div class="card tight"><div class="rule-grid">${ruleIn('Lv.1 升級所需 EXP', 'skillBase', {step:10, min:10})}${ruleIn('每級增加', 'skillStep', {step:5, min:0})}${ruleIn('等級上限', 'skillMax', {step:1, min:1, max:200})}${ruleIn('每分鐘練習經驗', 'skillPerMin', {step:.5, min:.5})}</div></div>
  ${sec('扭蛋掉落機率', `<span class="xs faint">所有機台的稀有度權重倍率</span>`)}<div class="card tight"><div class="rule-grid">${['N', 'R', 'SR', 'SSR'].map(r => ruleIn(`${r} 權重 ×`, `rarityScale.${r}`, {step:.1, max:50})).join('')}</div>
    <div class="list mt2">${S.gachaMachines.map(m => `<button class="li" data-a="crud" data-s="gachaMachine" data-id="${m.id}"><span class="ico">${ic('gacha')}</span><span class="grow"><span class="t">${esc(m.name)}</span><span class="s">保底 ${m.pityEvery} 抽・${m.costType === 'bells' ? m.cost + ' 鈴錢' : m.costType === 'ticket' ? m.cost + ' 券' : '免費 ' + m.freeDaily + ' 次/日'}</span></span>${ic('edit')}</button>`).join('')}</div></div>
  ${sec('歸來與奇遇')}<div class="card tight"><div class="rule-grid">${ruleIn('幾天沒開算「歸來」', 'comebackDays', {step:1, min:1, max:60})}${ruleIn('Buff 持續任務數', 'comebackQuests', {step:1, min:1, max:20})}${ruleIn('Buff 獎勵倍數', 'comebackMult', {step:.5, min:1, max:10})}${ruleIn('奇遇最短間隔（分）', 'fateMinMin', {step:5, min:1, max:1440})}${ruleIn('奇遇最長間隔（分）', 'fateMaxMin', {step:5, min:1, max:2880})}${ruleIn('奇遇停留時間（分）', 'fateExpireMin', {step:10, min:10, max:4320})}</div>
    <div class="toggle-row mt2"><span class="b sm">啟用氣球／信鴿奇遇</span><label class="switch"><input type="checkbox" data-ch="ruleBool" data-k="fateEnabled" ${R_.fateEnabled ? 'checked' : ''}><i></i></label></div></div>
  ${sec('星輝印章來源')}<div class="card tight"><div class="rule-grid">${ruleIn('每週 100% 團本', 'sealSources.weeklyFull', {max:99})}${ruleIn('完成每月遠征', 'sealSources.monthly', {max:99})}${ruleIn('完成每季慶典', 'sealSources.seasonal', {max:99})}${ruleIn('完成年度史詩', 'sealSources.yearly', {max:99})}${ruleIn('蠟印交件（未指定時）', 'sealSources.bounty', {max:99})}</div></div>
  ${sec('賽季 EXP 對照')}<div class="card tight"><div class="rule-grid">${Object.keys(R_.passExp).map(k => ruleIn({stamp:'每日第一個章', fate:'奇遇', low:'低能量', daily:'每日', weekly:'每週', main:'主線', monthly:'每月', seasonal:'每季', yearly:'年度', boss:'Boss', craft:'合成', bounty:'交件'}[k] || k, `passExp.${k}`, {max:999})).join('')}</div></div>
  ${sec('轉盤與抽籤')}<div class="card tight"><div class="rule-grid">${ruleIn('轉盤獎勵最少', 'wheelMin', {max:999})}${ruleIn('轉盤獎勵最多', 'wheelMax', {max:999})}${ruleIn('再抽一次籤的鈴錢', 'omikujiRetry', {max:999})}${ruleIn('扭蛋重複物 → 碎片數量', 'dupFragmentQty', {max:99})}</div></div>
  ${sec('每日寶箱獎池', `<button class="btn sm soft" data-a="crud" data-s="chestItem">${ic('plus')}新增</button>`)}<div class="list">${R_.dailyChest.map(x => `<button class="li" data-a="crud" data-s="chestItem" data-id="${x.id}"><span class="ico" style="--ib:${rewardColor(x)}33;--ic:${rewardColor(x)}">${ic(rewardIcon(x))}</span><span class="grow"><span class="t">${esc(rewardText(x))}</span><span class="s">權重 ${x.weight}</span></span>${ic('edit')}</button>`).join('')}</div>
  ${sec('每週里程碑寶箱', `<button class="btn sm soft" data-a="crud" data-s="weeklyChest">${ic('plus')}新增</button>`)}<div class="list">${R_.weeklyChests.map(x => `<button class="li" data-a="crud" data-s="weeklyChest" data-id="${x.id}"><span class="ico" style="--ib:${rewardColor(x)}33;--ic:${rewardColor(x)}">${ic(rewardIcon(x))}</span><span class="grow"><span class="t">${x.pct}% · ${esc(rewardText(x))}</span></span>${ic('edit')}</button>`).join('')}</div>
  <div class="btn-row mt3"><button class="btn sm ghost" data-a="rulesReset">${ic('refresh')}全部規則恢復預設</button></div>`;
}
CH.rule = el => { const path = el.dataset.k.split('.'), v = parseFloat(el.value); if (!isFinite(v)) return; let o = RR(); path.slice(0, -1).forEach(k => o = o[k]); o[path[path.length - 1]] = v; save(); sfx('pop'); };
CH.ruleBool = el => { RR()[el.dataset.k] = el.checked; save(); sfx('pop'); };
A.rulesReset = () => say('要把創世主調校面板恢復成預設值嗎？你的資料不會被刪除。', {who:'創世調校', choices:['恢復預設', '先不要']}).then(i => { if (i === 0){ S.rules = JSON.parse(JSON.stringify(buildRpgState(DEFAULT_STATE).rules)); commit(); toast('已恢復預設規則。'); } });
const _rewardFields = (withPct) => [...(withPct ? [{k:'pct', label:'達成百分比', type:'number', min:1, max:100, step:5}] : []), {k:'type', label:'獎勵類型', type:'pick', options:REWARD_TYPES}, {k:'label', label:'顯示名稱（可留空）'}, {k:'amount', label:'數量', type:'number', min:0, step:1}, {k:'fragmentId', label:'碎片（類型選素材碎片時）', type:'select', options:_fragOpts}, {k:'text', label:'現實獎勵／稱號詞彙內容'}, ...(withPct ? [] : [{k:'weight', label:'抽中權重', type:'number', min:1, step:1}])];
SCHEMA.chestItem = {name:'每日寶箱獎項', prefix:'dc', icon:'chest', list:() => RR().dailyChest, defaults:() => ({type:'bells', label:'', amount:100, fragmentId:'', text:'', weight:10}), fields:() => _rewardFields(false)};
SCHEMA.weeklyChest = {name:'每週寶箱', prefix:'wc', icon:'chest', list:() => RR().weeklyChests, defaults:() => ({pct:50, type:'bells', label:'', amount:100, fragmentId:'', text:''}), fields:() => _rewardFields(true)};
SCHEMA.currency = {name:'貨幣', prefix:'cu', icon:'star', noDelete:true, list:() => [{id:'starSeals', name:S.currencies.starSeals.name, count:S.currencies.starSeals.count}], defaults:() => ({}), fields:() => [{k:'count', label:'星輝印章數量', type:'number', min:0, step:1}],
  onSaved:item => { if (item) S.currencies.starSeals.count = Math.max(0, Math.round(+item.count || 0)); }};

/* =====================================================================
   商城：星輝印章 + 帳本餘額核對（大獎）
   ===================================================================== */
const sealGate = (it) => {
  if (!it) return true;
  if ((it.costSeals || 0) > S.currencies.starSeals.count){ nook({who:'商城', text:`這份大獎需要 ${it.costSeals} 枚星輝印章，你現在有 ${S.currencies.starSeals.count} 枚。完成每週團本、每月遠征、蠟印交件都能拿到。`, actions:[{label:'看看任務', fn:() => openApp('guild')}, {label:'晚點再說', fn:() => {}}]}); return false; }
  if ((it.realMoneyCostTWD || 0) > 0 && assetsTotal() < it.realMoneyCostTWD){ nook({who:'商城', text:`這份獎勵預算是 ${money(it.realMoneyCostTWD)}，但帳本目前可用餘額是 ${money(assetsTotal())}。先把想要的心情放著，餘額夠了再來領就好。`, actions:[{label:'查看帳本', fn:() => openApp('wallet')}, {label:'好', fn:() => {}}]}); return false; }
  return true;
};
(function(){
  const _buy = A.buy; A.buy = el => { const it = S.shopItems.find(x => x.id === el.dataset.id); if (it && !it.requiresDepositGoalTWD && S.profile.bells >= it.costBells && !sealGate(it)) return; return _buy(el); };
  const _vr = A.vaultRedeem; A.vaultRedeem = el => { const v = S.coolingVault.find(x => x.id === el.dataset.id), it = v && S.shopItems.find(x => x.id === v.itemId); if (v && new Date(v.unlockAt) <= new Date() && S.profile.bells >= v.costBells && it && !sealGate(it)) return; return _vr(el); };
  const _redeem = redeem; redeem = function(it, source){ const full = S.shopItems.find(x => x.id === it.id) || it, seals = full.costSeals || 0; if (seals){ S.currencies.starSeals.count -= seals; S.currencies.starSeals.spent += seals; } _redeem(it, source); if (seals && S.redemptions[0]) S.redemptions[0].costSeals = seals; };
})();
