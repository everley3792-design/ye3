/* =====================================================================
   Shop · Cooling vault · Redemptions · Gacha
   ===================================================================== */
const SHOP_CATS = ['日常快樂券', '美食與收藏券', '終極自由體驗券'];
const GAMES = ['斯普拉遁 3', '寶可夢', 'Toram Online', '星露谷物語'];
function shopIcon(it){
  const t = it.title;
  if (it.category === '終極自由體驗券' || /飯店|旅行/.test(t)) return ['hotel', 'var(--c-indigo-bg)', 'var(--c-indigo-ink)'];
  if (/遊戲/.test(t)) return ['gamepad', 'var(--c-ice-bg)', 'var(--c-ice-ink)'];
  if (/水晶/.test(t)) return ['gem', 'var(--c-indigo-bg)', 'var(--c-indigo-ink)'];
  if (/週邊|收藏/.test(t)) return ['gift', 'var(--c-sakura-bg)', 'var(--c-sakura-ink)'];
  if (/麵|湯包|火鍋|料理|定食|丼|披薩|海鮮/.test(t)) return ['noodle', 'var(--c-wood-bg)', 'var(--c-wood-ink)'];
  if (/奶茶|汽水|水|飲/.test(t)) return ['coffee', 'var(--c-mint-bg)', 'var(--c-mint-ink)'];
  return ['heart', 'var(--c-sakura-bg)', 'var(--c-sakura-ink)'];
}
/* 獎勵週預算：本週（週一起）兌換的獎勵券面額合計。超過預算的兌換會等到下週一。
   單一大獎比預算還大時，只要這週還沒兌換別的就可以（照常先冷靜）。 */
function nextMonday(){ const d = weekStart(); d.setDate(d.getDate() + 7); return d; }
function rewardBudget(){ return Math.max(0, +S.settings.rewardBudgetWeekTWD || 0); }
function rewardWeek(){ const ws = weekStart(); return S.redemptions.filter(r => +r.realMoneyCostTWD > 0 && new Date(r.redeemedAt) >= ws).reduce((s, r) => s + +r.realMoneyCostTWD, 0); }
function rewardOver(cost = 0){ const b = rewardBudget(), w = rewardWeek(); return b > 0 && (w >= b || (w > 0 && w + cost > b)); }
function rewardNear(){ const b = rewardBudget(); return b > 0 && rewardWeek() >= b * S.settings.coolingWarnRatio; }
function coolingActive(){ return S.settings.coolingProtect || S.profile.energyMode === 'surge' || weekRatio() >= S.settings.coolingWarnRatio || rewardNear(); }
function coolingReason(){ return S.settings.coolingProtect ? '冷靜鎖' : S.profile.energyMode === 'surge' ? '能量導流模式' : rewardNear() ? '接近本週獎勵預算' : weekRatio() >= S.settings.coolingWarnRatio ? '接近每週支出警戒線' : '大額獎勵'; }
function coolUntil(cost){ return rewardOver(cost) ? nextMonday() : new Date(Date.now() + (S.settings.defaultCoolingHours || 24) * 3600000); }
PAGES.shop = {title:'現實商城', icon:'bag', render:() => viewShop()};
PAGES.vault = {title:'冷靜願望箱', icon:'hourglass', render:() => viewVault()};
PAGES.gacha = {title:'扭蛋機', icon:'gacha', render:() => viewGacha()};
PAGES.pockets = {title:'口袋', icon:'gift', render:() => viewTickets()};
function budgetCard(){
  const ws = weekSpend(), lim = S.settings.weeklySpendLimitTWD, r = weekRatio();
  return `<div class="card tight"><div class="row between"><span class="b sm">本週安全預算</span><span class="tnum sm ${r >= 1 ? '' : 'muted'}">${money(ws)} / ${money(lim)}</span></div>
    <div class="bar mt2" style="--bc:${r >= S.settings.coolingWarnRatio ? 'var(--c-ice)' : 'var(--c-leaf)'}"><i style="width:${clamp(r * 100, 0, 100)}%"></i><span class="mark" style="left:${S.settings.coolingWarnRatio * 100}%"></span></div>
    <p class="xs muted mt2">${r >= S.settings.coolingWarnRatio ? '已接近警戒線，需要花台幣的獎勵會先進冷靜箱，幫你守住存款。' : '還在安全範圍內，放心享受。'}</p>
    ${rewardBudget() ? (() => { const rw = rewardWeek(), rb = rewardBudget(), rr = rw / rb; return `<div class="row between mt3"><span class="b sm">本週獎勵額度</span><span class="tnum sm ${rr >= 1 ? '' : 'muted'}">${money(rw)} / ${money(rb)}</span></div>
    <div class="bar thin mt2" style="--bc:${rr >= 1 ? 'var(--c-sakura)' : rr >= S.settings.coolingWarnRatio ? 'var(--c-ice)' : 'var(--c-star)'}"><i style="width:${clamp(rr * 100, 0, 100)}%"></i></div>
    <p class="xs muted mt2">${rr >= 1 ? '這週的獎勵額度用完了，新的兌換會在下週一亮起來。願望都會好好留著。' : S.profile.energyMode === 'surge' ? '能量導流中：花台幣的獎勵會先進冷靜箱 24 小時。' : '兌換券的面額會算進這裡，每週一重新開始。'}</p>`; })() : ''}</div>`;
}
function viewShop(){
  const assets = assetsTotal();
  return `
  <div class="lock-banner">${ic(S.settings.coolingProtect ? 'lock' : 'unlock')}<div class="grow"><div class="b sm">躁期防衝動冷靜鎖</div><div class="xs muted">開啟後，所有要花台幣的獎勵都先冷靜 ${S.settings.defaultCoolingHours} 小時。</div></div>
    <label class="switch"><input type="checkbox" data-ch="coolToggle" ${S.settings.coolingProtect ? 'checked' : ''} aria-label="冷靜鎖"><i></i></label></div>
  <div class="mt3">${budgetCard()}</div>
  ${SHOP_CATS.concat([...new Set(S.shopItems.map(i => i.category))].filter(c => !SHOP_CATS.includes(c))).map(cat => {
    const items = S.shopItems.filter(i => i.category === cat); if (!items.length) return '';
    return `<div class="sec"><h2>${esc(cat)}</h2></div>${items.map(it => shopCard(it, assets)).join('')}`;
  }).join('')}
  <button class="add-tile" data-a="crud" data-s="shopItem">${ic('plus')}新增現實獎勵</button>
  <p class="xs faint center mt3">商城只販售現實世界的獎勵：食物、收藏、休息與體驗。</p>`;
}
function shopCard(it, assets){
  const [icon, ib, icc] = shopIcon(it);
  const bellOk = S.profile.bells >= it.costBells, depOk = !it.requiresDepositGoalTWD || assets >= it.requiresDepositGoalTWD;
  const willCool = it.realMoneyCostTWD > 0 && (it.needsCoolingLock || coolingActive());
  const dual = it.requiresDepositGoalTWD > 0;
  return `<div class="shop-item ${dual ? 'hotel' : ''}">
    <span class="shop-ico" style="--ib:${ib};--ic:${icc}">${ic(icon)}</span>
    <div class="grow">
      <div class="row between top"><div class="b wrap grow">${esc(it.title)}</div><button class="btn icon sm ghost" data-a="crud" data-s="shopItem" data-id="${it.id}" aria-label="編輯 ${esc(it.title)}">${ic('edit')}</button></div>
      <p class="xs muted wrap">${esc(it.description)}</p>
      <div class="qmeta"><span class="price tnum">${ic('bells')}${num(it.costBells)}</span>${it.costSeals ? `<span class="price tnum">${ic('star')}${it.costSeals}</span>` : ''}${it.realMoneyCostTWD ? `<span class="tag tnum">預算 ${money(it.realMoneyCostTWD)}</span>` : `<span class="tag leaf">免花錢</span>`}${willCool ? `<span class="tag ice">${ic('hourglass')}冷靜 ${it.coolingHours || 24}h</span>` : ''}${it.gameTag ? `<span class="tag indigo">${ic('gamepad')}${esc(it.gameTag)}</span>` : ''}</div>
      ${dual ? `<div class="mt3 col" style="gap:6px">
        <div class="xs b row between"><span>鈴錢門檻</span><span class="tnum">${num(Math.min(S.profile.bells, it.costBells))}/${num(it.costBells)}</span></div><div class="bar thin" style="--bc:var(--c-wood)"><i style="width:${clamp(S.profile.bells / it.costBells * 100, 0, 100)}%"></i></div>
        <div class="xs b row between"><span>實際存款門檻</span><span class="tnum">${money(Math.min(assets, it.requiresDepositGoalTWD))}/${money(it.requiresDepositGoalTWD)}</span></div><div class="bar thin" style="--bc:var(--c-leaf)"><i style="width:${clamp(assets / it.requiresDepositGoalTWD * 100, 0, 100)}%"></i></div></div>` : ''}
      <div class="row mt3"><button class="btn sm ${bellOk && depOk ? 'primary' : ''} grow" data-a="buy" data-id="${it.id}" ${bellOk && depOk ? '' : 'aria-disabled="true"'}>${!depOk ? ic('lock') + '存款達標後解鎖' : !bellOk ? `還差 ${num(it.costBells - S.profile.bells)} 鈴錢` : willCool ? ic('hourglass') + '放進冷靜箱' : ic('gift') + '兌換'}</button></div>
    </div></div>`;
}
CH.coolToggle = el => { S.settings.coolingProtect = el.checked; commit(); toast(el.checked ? '冷靜鎖開啟了。不是限制你，是陪你守住想要的未來。' : '冷靜鎖關閉了。'); };
A.buy = el => {
  const it = S.shopItems.find(x => x.id === el.dataset.id); if (!it) return;
  if (it.requiresDepositGoalTWD && assetsTotal() < it.requiresDepositGoalTWD) return toast(`存款到 ${money(it.requiresDepositGoalTWD)} 就會亮起來。你正在靠近。`);
  if (S.profile.bells < it.costBells) return nook({text:`鈴錢還差 ${num(it.costBells - S.profile.bells)}。去完成一個 1 分鐘微任務就會慢慢補上。`, actions:[{label:'看微任務', fn:() => { UI.questTier = 'low'; openApp('guild'); }}]});
  const cost = +it.realMoneyCostTWD || 0, over = cost > 0 && rewardOver(cost);
  const willCool = cost > 0 && (it.needsCoolingLock || coolingActive() || over);
  if (willCool){
    if (S.coolingVault.some(v => v.itemId === it.id && v.status === 'cooling')) return toast('這個願望已經在冷靜箱裡囉。');
    const hrs = it.coolingHours || S.settings.defaultCoolingHours;
    const until = over ? nextMonday() : new Date(Date.now() + hrs * 3600000);
    S.coolingVault.unshift({id: uid('cv'), itemId: it.id, title: it.title, costBells: it.costBells, realMoneyCostTWD: cost, lockedAt: nowISO(), unlockAt: until.toISOString(), status:'cooling', reason: over ? '本週獎勵預算用完了' : coolingReason(), resolvedAt:''});
    sfx('soft'); commit();
    nook({who:'冷靜願望箱', text: over ? `「${it.title}」放進冷靜箱了。這週的獎勵預算已經用完，下週一就能兌換，願望會好好留著。` : `「${it.title}」放進冷靜箱了。${hrs} 小時後如果還想要，就直接兌換，一點都不需要內疚。`, actions:[{label:'去看冷靜箱', fn:() => openApp('vault')}]});
    return;
  }
  redeem(it, 'shop');
};
function redeem(it, source){
  S.profile.bells -= it.costBells;
  S.redemptions.unshift({id: uid('rd'), itemId: it.id, title: it.title, source, costBells: it.costBells, realMoneyCostTWD: it.realMoneyCostTWD || 0, redeemedAt: nowISO(), usedAt:''});
  commit();
  const [icon, , icc] = shopIcon(it);
  itemGet({icon, color: '#FCE56B', title: it.title + ' 兌換券', sub:'已經放進口袋了，什麼時候使用都可以。', who:'兌換成功'});
}
function viewVault(){
  const list = S.coolingVault;
  const cooling = list.filter(v => v.status === 'cooling'), done = list.filter(v => v.status !== 'cooling').slice(0, 20);
  return `<div class="card ice"><div class="row">${ic('hourglass')}<div class="grow"><div class="b">24 小時冷靜願望箱</div><div class="xs muted">想要是很正常的。給它一點時間，如果明天的你還是想要，就是真的想要。</div></div></div></div>
  <div class="mt3">${cooling.map(v => { const info = cdInfo('cool:' + v.id); const ready = info.left <= 0; return `<div class="card tight"><div class="row between top"><div class="grow"><div class="b wrap">${esc(v.title)}</div><div class="xs muted">${esc(v.reason)} · ${num(v.costBells)} 鈴錢 · 預算 ${money(v.realMoneyCostTWD)}</div></div><span class="tag ${ready ? 'leaf' : 'ice'} tnum" data-cd="cool:${v.id}">${mmss(info.left)}</span></div>
      <div class="bar thin mt2" style="--bc:var(--c-ice)"><i data-barcd="cool:${v.id}" style="width:${(1 - info.left / info.total) * 100}%"></i></div>
      <div class="btn-row mt3"><button class="btn sm ${ready ? 'leaf' : ''}" data-a="vaultRedeem" data-id="${v.id}" ${ready ? '' : 'aria-disabled="true"'}>${ready ? ic('gift') + '冷靜完了，兌換' : ic('lock') + '冷靜中'}</button><button class="btn sm ghost" data-a="vaultRelease" data-id="${v.id}">${ic('leaf')}放回願望清單</button></div></div>`; }).join('') || `<div class="empty">${ic('hourglass')}冷靜箱是空的。現在的你很穩。</div>`}</div>
  ${done.length ? `<div class="sec"><h2>冷靜紀錄</h2></div><div class="list">${done.map(v => `<div class="li"><span class="ico" style="--ib:${v.status === 'redeemed' ? 'var(--c-leaf-bg)' : 'var(--c-line)'};--ic:${v.status === 'redeemed' ? 'var(--c-leaf-ink)' : 'var(--c-ink-2)'}">${ic(v.status === 'redeemed' ? 'gift' : 'leaf')}</span><span class="grow"><span class="t wrap" style="display:block">${esc(v.title)}</span><span class="s tnum">${v.status === 'redeemed' ? '冷靜後兌換' : '決定先不要，存款守住了'} · ${esc(fmtDT(v.resolvedAt))}</span></span></div>`).join('')}</div>` : ''}`;
}
A.vaultRedeem = el => {
  const v = S.coolingVault.find(x => x.id === el.dataset.id); if (!v) return;
  if (new Date(v.unlockAt) > new Date()) return toast('還在冷靜中，再陪它一下下。');
  if (S.profile.bells < v.costBells) return toast(`鈴錢還差 ${num(v.costBells - S.profile.bells)}。`);
  if (+v.realMoneyCostTWD > 0 && rewardOver(+v.realMoneyCostTWD)){ v.unlockAt = nextMonday().toISOString(); v.reason = '本週獎勵預算用完了'; commit(); return toast('這週的獎勵預算已經用完了，下週一就能兌換。'); }
  const it = S.shopItems.find(x => x.id === v.itemId) || {id: v.itemId, title: v.title, costBells: v.costBells, realMoneyCostTWD: v.realMoneyCostTWD};
  v.status = 'redeemed'; v.resolvedAt = nowISO(); S.stats.coolingDone++; redeem(it, 'vault');
};
A.vaultRelease = el => { const v = S.coolingVault.find(x => x.id === el.dataset.id); if (!v) return; v.status = 'released'; v.resolvedAt = nowISO(); if (new Date(v.unlockAt) <= new Date()) S.stats.coolingDone++; award(30, 0); commit(); toast('放回願望清單了。這也是照顧未來的自己。'); };
function ticketIcon(r){ const it = S.shopItems.find(x => x.id === r.itemId) || {title: r.title, category:''}; return shopIcon(it); }
function viewTickets(){
  const unused = S.redemptions.filter(r => !r.usedAt), used = S.redemptions.filter(r => r.usedAt).slice(0, 30);
  const slots = Math.max(20, Math.ceil(unused.length / 5) * 5);
  return `<p class="sm muted">兌換來的現實獎勵都會收進口袋。點一下就能使用，會留下時間戳記。</p>
  <div class="pockets mt3">${Array.from({length: slots}, (_, i) => { const r = unused[i]; if (!r) return `<span class="slot" aria-hidden="true"></span>`; const [icon, , icc] = ticketIcon(r); return `<button class="slot has" style="--sc:${icc}" data-a="useTicket" data-id="${r.id}" aria-label="${esc(r.title)}" title="${esc(r.title)}">${ic(icon)}</button>`; }).join('')}</div>
  <p class="xs faint center mt2 tnum">${unused.length} 張可使用 · ${S.redemptions.filter(r => r.usedAt).length} 張已使用</p>
  ${unused.length ? `<div class="sec"><h2>口袋清單</h2></div><div class="list">${unused.map(r => { const [icon, ib, icc] = ticketIcon(r); return `<button class="li" data-a="useTicket" data-id="${r.id}"><span class="ico" style="--ib:${ib};--ic:${icc}">${ic(icon)}</span><span class="grow"><span class="t wrap" style="display:block">${esc(r.title)}</span><span class="s tnum">${r.source === 'gacha' ? '扭蛋獲得' : '商城兌換'} · ${esc(fmtDT(r.redeemedAt))}${r.realMoneyCostTWD ? ' · 預算 ' + money(r.realMoneyCostTWD) : ''}</span></span>${ic('chev')}</button>`; }).join('')}</div>` : `<div class="empty mt3">${ic('gift')}口袋空空的，去商城或扭蛋機看看吧。</div>`}
  ${used.length ? `<div class="sec"><h2>使用紀錄</h2></div><div class="list">${used.map(r => `<div class="li"><span class="ico" style="--ib:var(--c-leaf-bg);--ic:var(--c-leaf-ink)">${ic('check')}</span><span class="grow"><span class="t wrap" style="display:block">${esc(r.title)}</span><span class="s tnum">使用於 ${esc(fmtDT(r.usedAt))}</span></span><button class="btn icon sm ghost" data-a="delTicket" data-id="${r.id}" aria-label="刪除紀錄">${ic('trash')}</button></div>`).join('')}</div>` : ''}`;
}
A.useTicket = el => {
  const r = S.redemptions.find(x => x.id === el.dataset.id); if (!r) return;
  const choices = r.realMoneyCostTWD ? ['使用並記帳', '只標記使用', '先留著'] : ['現在使用', '先留著'];
  say(`要使用「${r.title}」嗎？${r.realMoneyCostTWD ? `\n可以順手把 ${money(r.realMoneyCostTWD)} 記到「美食與快樂零用金」。` : ''}`, {who:'口袋', choices}).then(i => {
    const keep = choices[i] === '先留著'; if (keep || i == null) return;
    r.usedAt = nowISO();
    if (choices[i] === '使用並記帳') S.transactions.push({id: uid('tx'), type:'expense', amount: r.realMoneyCostTWD, category: /水晶|週邊/.test(r.title) ? '水晶週邊' : '快樂零食', accountId:'acc_joy', at: nowISO(), note:`獎勵券：${r.title}`, tags:['獎勵'], mood:'平穩'});
    sfx('chord'); commit(); banner('好好享受吧，這是你應得的。', '口袋', 'heart');
  });
};
A.useTicketGo = () => {};
A.delTicket = el => { S.redemptions = S.redemptions.filter(r => r.id !== el.dataset.id); commit(); };
SCHEMA.shopItem = {name:'現實獎勵', prefix:'shop', icon:'gift', list:() => S.shopItems,
  defaults:() => ({title:'', category:'日常快樂券', costBells:300, realMoneyCostTWD:0, requiresDepositGoalTWD:0, needsCoolingLock:false, coolingHours:24, description:'', gameTag:'', costSeals:0}),
  note:'只放現實世界的獎勵：食物、收藏、休息時間與體驗。',
  fields:() => [{k:'title', label:'獎勵名稱', required:true}, {k:'category', label:'分類', type:'pick', options:SHOP_CATS}, {k:'description', label:'描述', type:'textarea'},
    {k:'costBells', label:'鈴錢價格', type:'number', min:0, step:10}, {k:'costSeals', label:'星輝印章價格（大獎用，0＝不需要）', type:'number', min:0, step:1}, {k:'realMoneyCostTWD', label:'台幣預算上限（0＝免花錢）', type:'number', min:0, step:10},
    {k:'requiresDepositGoalTWD', label:'實際存款門檻 NT$（0＝無）', type:'number', min:0, step:100},
    {k:'needsCoolingLock', label:'一律需要冷靜期', type:'toggle'}, {k:'coolingHours', label:'冷靜小時數', type:'number', min:1, step:1},
    {k:'gameTag', label:'遊戲標記（選填）', type:'select', options:[{v:'', l:'（無）'}, ...GAMES]}]};

/* ---------------- Gacha ---------------- */
const RAR = ['N', 'R', 'SR', 'SSR'];
const RAR_COLOR = {N:'#E9E1CF', R:'#81F1F7', SR:'#8B9DF2', SSR:'#FFF563'};
function machine(){ return S.gachaMachines.find(m => m.id === UI.gacha) || S.gachaMachines[0]; }
const pityOf = m => Math.max(3, (+m.pityEvery || 10) - (typeof perkSum === 'function' ? perkSum('pity') : 0));
const freeDailyOf = m => (+m.freeDaily || 0) + (m.id === 'universe_hint' && typeof perkSum === 'function' ? perkSum('freePull') : 0);
function freeLeft(m){ const fd = freeDailyOf(m); if (!fd) return 0; return m.freeUsedDate === todayYMD() ? Math.max(0, fd - m.freeUsedCount) : fd; }
function gachaSVG(m){
  const caps = [[70,70,'#FDC0C7'],[100,58,'#FFF563'],[132,72,'#81F1F7'],[84,96,'#9DFFB0'],[118,98,'#8B9DF2'],[58,100,'#F7A48B'],[146,100,'#FDC0C7'],[100,118,'#0CC6B8']];
  const body = safeColor(m.color);
  return `<svg class="gm" id="gm" viewBox="0 0 220 264" role="img" aria-label="${esc(m.name)} 扭蛋機">
    <ellipse cx="110" cy="252" rx="80" ry="8" fill="rgba(120,96,60,.15)"/>
    <g class="body">
      <rect x="64" y="130" width="92" height="16" rx="6" fill="${body}" stroke="var(--c-ink)" stroke-width="3"/>
      <circle cx="110" cy="84" r="70" fill="rgba(235,251,248,.85)" stroke="var(--c-ink)" stroke-width="3"/>
      <clipPath id="domeClip"><circle cx="110" cy="84" r="66"/></clipPath>
      <g clip-path="url(#domeClip)">${caps.map(([x, y, c]) => `<g class="float-cap"><circle cx="${x}" cy="${y}" r="15" fill="${c}" stroke="var(--c-ink)" stroke-width="2.5"/><path d="M${x - 15} ${y}h30" stroke="var(--c-ink)" stroke-width="2"/><path d="M${x - 15} ${y}a15 15 0 0 0 30 0z" fill="#fff" stroke="var(--c-ink)" stroke-width="2.5"/></g>`).join('')}</g>
      <path d="M62 50a58 58 0 0 1 40-28" stroke="#fff" stroke-width="7" stroke-linecap="round" fill="none" opacity=".9"/>
      <rect x="44" y="142" width="132" height="98" rx="24" fill="${body}" stroke="var(--c-ink)" stroke-width="3"/>
      <rect x="58" y="152" width="40" height="18" rx="9" fill="var(--c-surface)" stroke="var(--c-ink)" stroke-width="2.5"/>
      <text x="78" y="165" text-anchor="middle" font-size="11" font-weight="700" fill="var(--c-ink)" font-family="Zen Maru Gothic, sans-serif">${m.costType === 'bells' ? m.cost : m.cost + '券'}</text>
      <g class="knob"><circle cx="110" cy="194" r="20" fill="var(--c-surface)" stroke="var(--c-ink)" stroke-width="3"/><rect x="96" y="189" width="28" height="10" rx="5" fill="${body}" stroke="var(--c-ink)" stroke-width="2.5"/></g>
      <rect x="138" y="196" width="30" height="30" rx="10" fill="#4B3F35" stroke="var(--c-ink)" stroke-width="3"/>
      <circle cx="66" cy="222" r="5" fill="var(--c-star)" stroke="var(--c-ink)" stroke-width="2"/><circle cx="82" cy="222" r="5" fill="var(--c-sakura)" stroke="var(--c-ink)" stroke-width="2"/>
    </g>
    <g class="drop"><circle cx="153" cy="200" r="11" fill="var(--c-star)" stroke="var(--c-ink)" stroke-width="2.5"/><path d="M142 200h22" stroke="var(--c-ink)" stroke-width="2"/></g>
  </svg>`;
}
function viewGacha(){
  const m = machine(); const tot = m.pool.reduce((s, p) => s + (+p.weight || 0), 0) || 1;
  const fl = freeLeft(m);
  const byR = RAR.map(r => [r, m.pool.filter(p => p.rarity === r).reduce((s, p) => s + +p.weight, 0) / tot * 100]);
  const hist = S.gachaHistory.filter(h => h.machineId === m.id).slice(0, 12);
  const costTxt = c => m.costType === 'bells' ? `${num(m.cost * c)} 鈴錢` : m.costType === 'ticket' ? `${m.cost * c} 券` : '免費';
  return `<div class="chips scroll">${S.gachaMachines.map(x => `<button class="chip ${x.id === m.id ? 'on' : ''}" data-a="gachaSel" data-id="${x.id}">${ic(x.icon || (x.costType === 'bells' ? 'gift' : 'sparkle'))}${esc(x.short || x.name.slice(0, 6))}</button>`).join('')}</div>
  <div class="card mt3" style="padding-top:8px">
    <div class="row between"><div class="grow"><div class="b">${esc(m.name)}</div><div class="xs muted">${esc(m.desc || (m.costType === 'bells' ? '消耗鈴錢，獎品是你親自設定的現實驚喜' : `每天免費 ${m.freeDaily} 次，之後用扭蛋券`))}</div></div><button class="btn icon sm ghost" data-a="crud" data-s="gachaMachine" data-id="${m.id}" aria-label="機台設定">${ic('sliders')}</button></div>
    <div class="gacha-stage">${gachaSVG(m)}</div>
    <div class="pity mt2"><span>保底</span><div class="bar thin grow" style="--bc:var(--c-indigo)"><i style="width:${m.pityCounter / pityOf(m) * 100}%"></i></div><span class="tnum">${m.pityCounter}/${pityOf(m)}</span></div>
    <p class="xs muted mt2">再 ${Math.max(1, pityOf(m) - m.pityCounter)} 抽內必出 <span class="rar rar-${m.pityRarity}">${m.pityRarity}</span> 以上${fl ? ` · 今日免費剩 ${fl} 次` : ''}</p>
    <div class="btn-row mt3"><button class="btn primary big" data-a="pull" data-n="1">${ic('gacha')}單抽 · ${fl ? '免費' : costTxt(1)}</button><button class="btn star big" data-a="pull" data-n="10">十連抽 · ${costTxt(10)}</button></div>
  </div>
  <div class="card tight mt3"><div class="row between"><span class="b sm">機率一覽</span><button class="btn sm soft" data-a="push" data-p="gachaPool">${ic('edit')}獎池編輯器</button></div>
    <div class="bar mt2" style="height:14px;display:flex">${byR.map(([r, p]) => `<i style="width:${p}%;background:${RAR_COLOR[r]};border-radius:0"></i>`).join('')}</div>
    <div class="row between mt2 wrapr">${byR.map(([r, p]) => `<span class="row" style="gap:4px"><span class="rar rar-${r}">${r}</span><span class="xs tnum">${p.toFixed(1)}%</span></span>`).join('')}</div></div>
  <div class="sec"><h2>最近抽到</h2></div>
  <div class="list">${hist.map(h => `<div class="li"><span class="rar rar-${h.rarity}">${h.rarity}</span><span class="grow"><span class="t wrap" style="display:block;font-size:14px">${esc(h.title)}</span><span class="s tnum">${esc(fmtDT(h.at))}</span></span></div>`).join('') || `<div class="empty">${ic('gacha')}轉第一顆膠囊吧！</div>`}</div>`;
}
A.gachaSel = el => { UI.gacha = el.dataset.id; render(); };
function rollOne(m){
  const forcePity = m.pityCounter + 1 >= pityOf(m);
  const minIdx = RAR.indexOf(m.pityRarity);
  let pool = m.pool.filter(p => ew(p) > 0);
  if (forcePity){ const hi = pool.filter(p => RAR.indexOf(p.rarity) >= minIdx); if (hi.length) pool = hi; }
  const tot = pool.reduce((s, p) => s + ew(p), 0); let r = Math.random() * tot, got = pool[pool.length - 1];
  for (const p of pool){ r -= ew(p); if (r <= 0){ got = p; break; } }
  if (RAR.indexOf(got.rarity) >= minIdx) m.pityCounter = 0; else m.pityCounter++;
  return got;
}
let GACHA_BUSY = false;
A.pull = el => {
  if (GACHA_BUSY) return;
  const m = machine(), n = +el.dataset.n;
  if (!m.pool.some(p => +p.weight > 0)) return toast('獎池是空的，先到獎池編輯器新增獎項吧。');
  if (m.costType === 'bells' && m.pool.some(p => +p.budgetTWD > 0) && rewardOver(0)) return nook({who:m.name, text:'這週的獎勵預算已經用完了，現實驚喜機下週一再開。', actions:[{label:'好', fn:() => {}}]});
  let freeUse = 0; const fl = freeLeft(m);
  if (n === 1 && fl > 0) freeUse = 1;
  else {
    const need = m.cost * n;
    if (m.costType === 'bells' && S.profile.bells < need) return toast(`鈴錢還差 ${num(need - S.profile.bells)}。`);
    if (m.costType === 'ticket' && S.profile.tickets < need) return nook({text:`扭蛋券還差 ${need - S.profile.tickets} 張。完成任務或番茄鐘都能拿到券喔。`});
  }
  if (freeUse){ if (m.freeUsedDate !== todayYMD()){ m.freeUsedDate = todayYMD(); m.freeUsedCount = 0; } m.freeUsedCount++; }
  else if (m.costType === 'bells') S.profile.bells -= m.cost * n;
  else if (m.costType === 'ticket') S.profile.tickets -= m.cost * n;
  const results = []; for (let i = 0; i < n; i++) results.push({...rollOne(m)});
  results.forEach(p => {
    resolvePrize(p, m);
    if (!p.noDup && S.gachaHistory.some(h => h.itemId === p.id)){ const df = grantFragment(RR().dupFragmentId, RR().dupFragmentQty); if (df) toast(`重複的「${p.title}」變成了 ${df.name} ×${RR().dupFragmentQty}`); }
    S.gachaHistory.unshift({id: uid('gh'), machineId: m.id, itemId: p.id, title: p.title, rarity: p.rarity, at: nowISO()});
    S.stats.gachaPulls++; if (p.rarity === 'SSR') S.stats.ssrPulls++;
    const twd = +p.budgetTWD || 0;
    if ((m.costType === 'bells' || p.kind === 'reward') && twd > 0 && (coolingActive() || rewardOver(twd))){
      p.cooled = true;
      S.coolingVault.unshift({id: uid('cv'), itemId: p.id, title: p.title, costBells: 0, realMoneyCostTWD: twd, lockedAt: nowISO(), unlockAt: coolUntil(twd).toISOString(), status:'cooling', reason: rewardOver(twd) ? '本週獎勵預算用完了' : '扭蛋獎勵先冷靜一下', resolvedAt:''});
    } else if (m.costType === 'bells' || p.kind === 'reward') S.redemptions.unshift({id: uid('rd'), itemId: p.id, title: p.title, source:'gacha', costBells:0, realMoneyCostTWD: +p.budgetTWD || 0, redeemedAt: nowISO(), usedAt:''});
  });
  S.gachaHistory = S.gachaHistory.slice(0, 300);
  save(); renderTop();
  GACHA_BUSY = true;
  const svg = $('#gm'); sfx('gacha');
  if (svg){ svg.classList.add('shake', 'turn'); setTimeout(() => { svg.classList.add('dropping'); sfx('drop'); }, 650); }
  setTimeout(() => { GACHA_BUSY = false; showPrizes(m, results); }, svg ? 1450 : 50);
};
const KIND_ICON = {hint:'sparkle', oc_spark:'bulb', tarot:'cards', english:'book', reward:'gift'};
function showPrizes(m, res){
  const best = res.reduce((b, p) => RAR.indexOf(p.rarity) > RAR.indexOf(b.rarity) ? p : b, res[0]);
  if (res.length === 1){
    itemGet({icon: KIND_ICON[best.kind] || 'gift', color: RAR_COLOR[best.rarity], title: `${best.rarity}・${best.title}`, sub: best.detail + (best.cooled ? '\n（先放進冷靜箱，時間到就能兌換）' : m.costType === 'bells' || best.kind === 'reward' ? '\n（已放進口袋）' : ''), who: m.name}).then(() => { checkAchievements(); render(); });
    return;
  }
  const html = res.length === 1
    ? `${sparkles(best.rarity === 'SSR' ? 24 : 10)}<div class="col" style="align-items:center;width:100%">
        <div class="capsule-open" style="--cap:${RAR_COLOR[best.rarity]}"><div class="glow"></div><div class="half top"></div><div class="half bot"></div></div>
        <div class="prize-card"><span class="rar rar-${best.rarity}">${best.rarity}</span><h3 class="h1 mt2 wrap">${esc(best.title)}</h3><p class="sm mt2 wrap">${esc(best.detail)}</p>
        ${best.cooled ? `<p class="xs muted mt2">先放進冷靜箱，時間到就能兌換。</p>` : m.costType === 'bells' || best.kind === 'reward' ? `<p class="xs muted mt2">已放進「兌換券」，隨時可以使用${best.budgetTWD ? ` · 預算 ${money(best.budgetTWD)}` : ''}。</p>` : ''}
        <button class="btn primary block mt4" data-a="closePrize">${ic('check')}收下</button></div></div>`
    : `${sparkles(16)}<div class="col" style="align-items:center;width:100%;max-width:340px"><div class="b lg" style="text-shadow:0 2px 0 var(--c-surface)">十連抽結果</div>
        <div class="ten-grid mt3">${res.map((p, i) => `<div class="pc ${p.rarity}" style="animation-delay:${i * .08}s"><span class="rar rar-${p.rarity}">${p.rarity}</span><div class="sm b mt2 wrap">${esc(p.title)}</div></div>`).join('')}</div>
        <button class="btn primary block mt4" data-a="closePrize">${ic('check')}全部收下</button></div>`;
  PRIZE_OV = overlay(html, 'reveal');
  setTimeout(() => sfx(best.rarity === 'SSR' || best.rarity === 'SR' ? 'chord' : 'open'), 300);
  checkAchievements();
}
let PRIZE_OV = null;
A.closePrize = () => { closeOverlay(PRIZE_OV); PRIZE_OV = null; render(); };
PAGES.gachaPool = {title:'獎池編輯器', icon:'gacha', tb:'var(--c-indigo-bg)', tc:'var(--c-indigo-ink)', render:() => {
  const m = machine(); const tot = m.pool.reduce((s, p) => s + (+p.weight || 0), 0) || 1;
  return `<div class="chips scroll">${S.gachaMachines.map(x => `<button class="chip ${x.id === m.id ? 'on' : ''}" data-a="gachaSel" data-id="${x.id}">${esc(x.short || x.name.slice(0, 7))}</button>`).join('')}</div>
  <div class="card tight mt3"><div class="row between"><div><div class="b">${esc(m.name)}</div><div class="xs muted tnum">${m.pool.length} 個獎項 · 總權重 ${num(tot)} · 每 ${m.pityEvery} 抽保底 ${m.pityRarity}</div></div><button class="btn sm soft" data-a="crud" data-s="gachaMachine" data-id="${m.id}">${ic('sliders')}機台設定</button></div></div>
  ${RAR.slice().reverse().map(r => { const items = m.pool.filter(p => p.rarity === r); return `<div class="sec"><h2><span class="rar rar-${r}">${r}</span></h2><span class="xs muted tnum">${(items.reduce((s, p) => s + +p.weight, 0) / tot * 100).toFixed(1)}%</span></div>
    <div class="list">${items.map(p => `<button class="li" data-a="crud" data-s="gachaItem" data-id="${p.id}" data-pid="${m.id}"><span class="grow"><span class="t wrap" style="display:block;font-size:14px">${esc(p.title)}</span><span class="s wrap">${esc(p.detail)}</span><span class="bar thin mt2" style="display:block;--bc:${RAR_COLOR[r]}"><i style="width:${+p.weight / tot * 100 * 3}%;max-width:100%"></i></span></span><span class="col" style="align-items:flex-end;gap:2px"><b class="tnum sm">${(+p.weight / tot * 100).toFixed(1)}%</b><span class="xs faint tnum">權重 ${p.weight}</span>${p.budgetTWD ? `<span class="xs faint tnum">${money(p.budgetTWD)}</span>` : ''}</span></button>`).join('') || `<p class="xs faint">（這個稀有度還沒有獎項）</p>`}</div>`; }).join('')}
  <button class="add-tile" data-a="crud" data-s="gachaItem" data-pid="${m.id}">${ic('plus')}新增獎項</button>`;
}};
SCHEMA.gachaItem = {name:'獎項', prefix:'gc', icon:'gacha', list:pid => (S.gachaMachines.find(m => m.id === pid) || machine()).pool,
  defaults:pid => ({machineId: pid || UI.gacha, rarity:'N', weight:10, title:'', detail:'', kind: (pid || UI.gacha) === 'reality_reward' ? 'reward' : 'hint', budgetTWD:0}),
  fields:() => [{k:'title', label:'獎項名稱', required:true}, {k:'detail', label:'說明', type:'textarea'}, {k:'rarity', label:'稀有度', type:'pick', options:RAR},
    {k:'weight', label:'權重（越大越容易抽到）', type:'number', min:0, step:1},
    {k:'kind', label:'類型', type:'select', options:[{v:'hint', l:'假設法則提示'}, {v:'oc_spark', l:'OC 靈感'}, {v:'tarot', l:'塔羅微提示'}, {v:'english', l:'英文微挑戰'}, {v:'reward', l:'現實獎勵（會產生兌換券）'}]},
    {k:'budgetTWD', label:'台幣預算上限（現實獎勵用）', type:'number', min:0, step:10}],
  validate:v => v.weight < 0 ? '權重不能是負數。' : ''};
SCHEMA.gachaMachine = {name:'機台設定', prefix:'gm', icon:'sliders', noDelete:true, list:() => S.gachaMachines,
  fields:() => [{k:'name', label:'機台名稱', required:true}, {k:'costType', label:'消耗', type:'pick', options:[{v:'ticket', l:'扭蛋券'}, {v:'bells', l:'鈴錢'}, {v:'free', l:'完全免費'}]},
    {k:'cost', label:'每抽消耗量', type:'number', min:0, step:1}, {k:'freeDaily', label:'每日免費次數', type:'number', min:0, step:1},
    {k:'pityEvery', label:'保底抽數', type:'number', min:1, step:1}, {k:'pityRarity', label:'保底稀有度', type:'pick', options:RAR.slice(1)}, {k:'color', label:'機台顏色', type:'color'}],
  validate:v => { v.pityEvery = Math.max(1, Math.round(v.pityEvery)); return ''; }};
