/* =====================================================================
   入口整合：8 個區域，每區一個 App，內部用分頁切換。
   原本的 App 編號全部保留：openApp('shop') 依然有效，只是會落在「市集」區的「商城」分頁。
   通知、導覽、舊測試、手把操作的跳轉都不受影響。
   ===================================================================== */
const HUBS = [
  {id:'adventure', name:'冒險', icon:'flag', color:'#3CC7B5', desc:'任務、計時、委託與 Boss', apps:['guild', 'timers', 'bounty', 'boss']},
  {id:'market', name:'市集', icon:'bag', color:'#77C35B', desc:'商城、扭蛋、冷靜箱與口袋', apps:['shop', 'gacha', 'vault', 'pockets', 'fortune']},
  {id:'workshop', name:'工坊', icon:'hammer', color:'#D98F3E', desc:'合成、道具與遠征', apps:['craft', 'bag', 'expedition']},
  {id:'growth', name:'成長', icon:'tree', color:'#5CC24E', desc:'技能、通行證、圖鑑與稱號', apps:['skills', 'pass', 'dex', 'stamps', 'titles']},
  {id:'manifest', name:'顯化', icon:'wand', color:'#A58BE8', desc:'覆寫、穿梭、塔羅與夥伴', apps:['override', 'shifting', 'telekinesis', 'tarot', 'tulpa', 'crystals', 'oc']},
  {id:'life', name:'生活', icon:'calendar', color:'#5EB9E8', desc:'日曆、記帳、毛孩與肯定語', apps:['calendar', 'wallet', 'pets', 'affirm']},
  {id:'letters', name:'信箱回憶', icon:'mail', color:'#F28FB0', desc:'信件、詩篇、護照與籤詩', apps:['mailbox', 'chronicle', 'passport', 'slipList']},
  {id:'haven', name:'安心', icon:'shield', color:'#5FBF8F', desc:'安全屋、心情與避難小島', apps:['sanctuary', 'moodHistory', 'escape']}
];
const HUB_EXTRA = {
  pets:{name:'毛孩', icon:'paw', color:'#77C35B'}, bag:{name:'道具袋', icon:'gift', color:'#E0A048'}, dex:{name:'圖鑑', icon:'book', color:'#17C3AD'},
  moodHistory:{name:'心情紀錄', icon:'heart', color:'#5FBF8F'}, slipList:{name:'籤詩', icon:'list', color:'#8E7BEF'}, escape:{name:'避難小島', icon:'umbrella', color:'#4CC4C9'}
};
const HUB_OF = {}; HUBS.forEach(h => h.apps.forEach(a => { if (!HUB_OF[a]) HUB_OF[a] = h.id; }));
const hubById = id => HUBS.find(h => h.id === id);
function appMeta(id){
  const a = APPS.find(x => x.id === id), x = HUB_EXTRA[id] || {}, pg = PAGES[id] || {};
  return {id, name: x.name || (a && a.name) || pg.title || id, icon: x.icon || (a && a.icon) || pg.icon || 'star', color: x.color || (a && a.color) || '#3CC7B5'};
}
function hubBadge(h){
  let n = 0; h.apps.forEach(a => { const b = appBadge(a); if (b === '!') n = n || '!'; else if (typeof n === 'number') n += (+b || 0); });
  return n;
}
function noteRecent(id){
  if (!PAGES[id] || id === 'settings' || id === 'genesis') return;
  const m = S.meta; m.recentApps = [id, ...(m.recentApps || []).filter(x => x !== id)].slice(0, 4);
  const h = HUB_OF[id]; if (h){ m.hubLast = m.hubLast || {}; m.hubLast[h] = id; }
}

/* ---------- 首頁：8 區 + 最近用過 + 設定 ---------- */
function hubGrid(){
  const rec = (S.meta.recentApps || []).filter(id => PAGES[id]).slice(0, 4);
  return `<div class="app-grid hub-grid mt3">${HUBS.map(h => { const b = hubBadge(h); return `<button class="app hub" data-a="openHub" data-p="${h.id}" aria-label="${esc(h.name)}：${esc(h.desc)}"><span class="tile" style="--tb:${h.color}">${ic(h.icon)}</span>${esc(h.name)}${b ? `<span class="dot tnum">${b}</span>` : ''}</button>`; }).join('')}</div>
  <div class="recent-row mt3">${rec.length ? `<span class="xs faint">最近用過</span>${rec.map(id => { const m = appMeta(id); return `<button class="rchip press" data-a="openApp" data-p="${id}" style="--rc:${m.color}">${ic(m.icon)}<span>${esc(m.name)}</span></button>`; }).join('')}` : '<span class="xs faint">打開過的 App 會出現在這裡，方便直接回去。</span>'}
    <span class="grow"></span><button class="btn icon sm ghost" data-a="openApp" data-p="genesis" aria-label="創世調校">${ic('sliders')}</button><button class="btn icon sm ghost" data-a="openApp" data-p="settings" aria-label="設定">${ic('dots')}</button></div>`;
}
A.openHub = el => {
  const h = hubById(el.dataset.p); if (!h) return;
  const last = (S.meta.hubLast || {})[h.id];
  openApp(last && PAGES[last] && h.apps.includes(last) ? last : h.apps[0]);
};

/* ---------- 區域內的分頁列（市集多一條釘在最上面的預算條） ---------- */
function marketBudgetStrip(){
  const rb = rewardBudget(); if (!rb) return '';
  const rw = rewardWeek(), rr = rw / rb;
  return `<div class="budget-pin"><span class="xs b">本週獎勵額度</span>${barHTML(rr * 100, rr >= 1 ? 'var(--c-sakura)' : rr >= S.settings.coolingWarnRatio ? 'var(--c-ice)' : 'var(--c-star)', 'thin grow')}<span class="xs tnum b">${money(rw)} / ${money(rb)}</span></div>
    ${rr >= 1 ? '<p class="xs muted budget-note">這週的額度用完了，新的兌換下週一亮起來。</p>' : ''}${typeof perkSum === 'function' && perkSum('insight') ? budgetInsight() : ''}`;
}
function hubBar(id){
  if (UI.stack.length !== 1) return '';
  const h = hubById(HUB_OF[id]); if (!h) return '';
  return `<nav class="hubbar" aria-label="${esc(h.name)}分頁"><div class="chips scroll">${h.apps.map(a => { const m = appMeta(a), b = a === 'escape' ? 0 : appBadge(a); return `<button class="chip ${a === id ? 'on' : ''}" data-a="hubTab" data-p="${a}" ${a === id ? 'aria-current="page"' : ''}>${ic(m.icon)}${esc(m.name)}${b ? `<span class="cnt tnum">${b}</span>` : ''}</button>`; }).join('')}</div></nav>
    ${h.id === 'market' ? marketBudgetStrip() : ''}`;
}
A.hubTab = el => {
  const id = el.dataset.p; if (id === 'escape') return openEscape();
  if (!PAGES[id] || curApp() === id) return;
  UI.stack = [id]; noteRecent(id); sfx('cursor'); render(true);
};
(function(){
  const _open = openApp; openApp = function(id){ _open(id); if (PAGES[id]){ noteRecent(id); save(); } };
  APPS.forEach(a => { if (HUB_EXTRA[a.id]) Object.assign(a, HUB_EXTRA[a.id]); });
  Object.entries(HUB_EXTRA).forEach(([id, x]) => { if (PAGES[id] && !PAGES[id].app) PAGES[id].app = x.color; });
})();
