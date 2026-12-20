/* =====================================================================
   MMORPG 核心邏輯：雙貨幣 / 賽季 / 技能 / 碎片 / Boss / 奇遇 / 遠征 / 信箱 / 集章 / 天氣 / 吟遊詩人
   所有獎勵都是現實導向，且沒有任何懲罰：沒做完只會「留著」「繼承」或「改天再試」。
   ===================================================================== */
const RR = () => S.rules;
const ymdOf = d => `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;
function wkStart(d = new Date()){ const x = new Date(d); x.setHours(0, 0, 0, 0); x.setDate(x.getDate() - ((x.getDay() + 6) % 7)); return x; }
const wkKey = (d = new Date()) => ymdOf(wkStart(d));
const monthKey = (d = new Date()) => `${d.getFullYear()}-${pad2(d.getMonth() + 1)}`;
const rint = (a, b) => Math.floor(a + Math.random() * (b - a + 1));
function wpick(list){ const tot = list.reduce((s, x) => s + (+x.weight || 1), 0); let r = Math.random() * tot; for (const x of list){ r -= (+x.weight || 1); if (r <= 0) return x; } return list[list.length - 1]; }
const iconOr = (n, d = 'gem') => (n in ICONS ? n : d);
const fragById = id => S.fragments.find(f => f.id === id);
const npcById = id => S.mailbox.npcs.find(n => n.id === id);
const skillById = id => S.lifeSkills.find(s => s.id === id);

/* ---------------- 新圖示 ---------------- */
Object.assign(ICONS, {
  crown:'<path d="M4 18.5h16M5 18.5 3.5 8l5 4L12 5l3.5 7 5-4L19 18.5"/>',
  sword:'<path d="M14.5 4.5H19.5V9.5L9.5 19.5 4.5 14.5Z"/><path d="M6.5 17.5 4 20M9 15l2 2"/>',
  hammer:'<path d="M14 4l6 6-3 3-6-6z"/><path d="M12.5 9.5 4.5 17.5a1.8 1.8 0 0 0 2.5 2.5l8-8"/>',
  compass:'<circle cx="12" cy="12" r="8.5"/><path d="m15.5 8.5-2 5-5 2 2-5z"/>',
  mail:'<rect x="3.5" y="6" width="17" height="12.5" rx="2.5"/><path d="m4 8 8 5.5L20 8"/>',
  pin:'<path d="M12 21v-6.5M8 4h8l-1 6 3 3.5H6L9 10Z"/>',
  wheel:'<circle cx="12" cy="12" r="8.5"/><path d="M12 3.5v17M3.5 12h17M6 6l12 12M18 6 6 18"/><circle cx="12" cy="12" r="2"/>',
  scroll:'<path d="M7 5.5h11a1.5 1.5 0 0 1 1.5 1.5v9a2 2 0 0 1-2 2H8"/><path d="M7 5.5A2 2 0 0 0 5 7.5V16a2.5 2.5 0 0 0 2.5 2.5H8a2 2 0 0 1-2-2V7.5"/><path d="M10 9.5h6M10 13h4"/>',
  tag:'<path d="M3.5 12.5V4.5h8l9 9-8 8z"/><circle cx="8" cy="9" r="1.3"/>',
  tree:'<path d="M12 21v-6M12 15c-4 0-6-2.5-6-5.5 0-2 1.5-3.5 3-4 .5-2 1.7-3 3-3s2.5 1 3 3c1.5.5 3 2 3 4 0 3-2 5.5-6 5.5z"/>',
  balloon:'<path d="M12 3.5c-3.3 0-5.5 2.5-5.5 5.7 0 3.2 2.5 5.8 5.5 6.8 3-1 5.5-3.6 5.5-6.8 0-3.2-2.2-5.7-5.5-5.7z"/><path d="M12 16l-1 2h2zM12 18c0 1.5-1 2-1 3.5"/>',
  seal:'<circle cx="12" cy="11" r="6.5"/><path d="M9 16.5 7.5 21 12 19l4.5 2L15 16.5"/><path d="m12 8 1 2.2 2.3.3-1.7 1.6.4 2.3L12 13.3 10 14.4l.4-2.3L8.7 10.5 11 10.2z"/>',
  cup:'<path d="M5 9h11v5a5 5 0 0 1-5 5h-1a5 5 0 0 1-5-5z"/><path d="M16 10.5h1.5a2.5 2.5 0 0 1 0 5H16M8 3.5c-1 1-1 2 0 3M12 3.5c-1 1-1 2 0 3"/>',
  chest:'<rect x="3.5" y="10" width="17" height="9.5" rx="2"/><path d="M4 10c0-3.5 3.5-6 8-6s8 2.5 8 6M12 13v3"/>',
  skull:'<path d="M12 3.5c-4.2 0-7 2.8-7 6.5 0 2.3 1 3.8 2.5 4.8V18h9v-3.2c1.5-1 2.5-2.5 2.5-4.8 0-3.7-2.8-6.5-7-6.5z"/><circle cx="9.3" cy="10.5" r="1.3"/><circle cx="14.7" cy="10.5" r="1.3"/>'
});

/* ---------------- 貨幣與通用發獎 ---------------- */
function addSeals(n){
  n = Math.round(n * RR().sealMult); if (n <= 0) return 0;
  const c = S.currencies.starSeals; c.count += n; c.lifetime += n; S.stats.sealsEarned += n;
  floatFx(`${ic('star')}+${n}`, 'star'); return n;
}
function grantFragment(id, qty){
  const f = fragById(id); if (!f) return null; qty = Math.max(1, Math.round(qty * 1));
  f.count += qty; setTimeout(() => floatFx(`${ic(iconOr(f.icon))}+${qty}`, 'star'), 120); return f;
}
function grantReal(title, source){
  S.redemptions.unshift({id: uid('rd'), itemId: '', title, source, costBells: 0, realMoneyCostTWD: 0, redeemedAt: nowISO(), usedAt: ''});
}
function unlockTitlePart(kind, text){
  const arr = kind === 'prefix' ? S.titleParts.prefixes : S.titleParts.suffixes;
  const p = arr.find(x => x.text === text); if (p) p.locked = false; else arr.push({id: uid('tp'), text, locked: false, hint: ''});
}
function grantReward(r, src){
  if (!r) return;
  switch (r.type){
    case 'bells': award(r.amount, 0); break;
    case 'tickets': award(0, r.amount); break;
    case 'seals': addSeals(r.amount); if (r.extraBells) award(r.extraBells, 0); break;
    case 'fragment': grantFragment(r.fragmentId, r.amount); break;
    case 'real': grantReal(r.text || r.label, src); break;
    case 'title': unlockTitlePart(r.partKind || 'prefix', r.text); break;
    case 'item': bagAdd(r.itemId, r.amount || 1); break;
  }
}
const REWARD_TYPES = [{v:'bells', l:'鈴錢'}, {v:'tickets', l:'扭蛋券'}, {v:'seals', l:'星輝印章'}, {v:'fragment', l:'素材碎片'}, {v:'real', l:'現實小獎勵'}, {v:'title', l:'稱號詞彙'}, {v:'item', l:'道具'}];
function rewardIcon(r){ return {bells:'bells', tickets:'ticket', seals:'star', fragment: (fragById(r.fragmentId) || {}).icon || 'gem', real:'gift', title:'tag', item:(itemDef(r.itemId) || {}).icon || 'gift'}[r.type] || 'gift'; }
function rewardColor(r){ return {bells:'#E3B52E', tickets:'#8B9DF2', seals:'#FFCF3F', fragment:(fragById(r.fragmentId) || {}).color || '#B39CE6', real:'#FF93B0', title:'#17C3AD', item:(itemDef(r.itemId) || {}).color || '#E0A048'}[r.type] || '#FFCF3F'; }
function rewardText(r){
  if (r.label) return r.label;
  return {bells:`${r.amount} 鈴錢`, tickets:`扭蛋券 ×${r.amount}`, seals:`星輝印章 ×${r.amount}`, fragment:`${(fragById(r.fragmentId) || {name:'碎片'}).name} ×${r.amount}`, real:r.text || '現實小獎勵', title:`稱號「${r.text}」`, item:`${(itemDef(r.itemId) || {name:'道具'}).name} ×${r.amount || 1}`}[r.type] || '神祕獎勵';
}

/* ---------------- 賽季通行證 ---------------- */
function passLevel(){ return Math.min(S.seasonPass.levels.length || 30, Math.floor(S.seasonPass.exp / RR().expPerLevel) + 1); }
function festBonus(){ const f = S.seasonPass.festivals.find(x => x.id === seasonOf().id); return f ? (+f.expBonus || 0) : 0; }
/* 賽季 EXP：日常來源每天前 passDailySoft 點全額，之後按 passOverflowRate 計（大型里程碑不受限）；
   沒打開的日子會存進「休息存摺」，之後獲得的 EXP 會加倍直到用完。做得少的日子不會被甩在後面。 */
const MILESTONE_TIERS = ['main', 'monthly', 'seasonal', 'yearly'];
function passExp(n, milestone = false){
  if (!(n > 0)) return;
  const R_ = RR(), P = S.seasonPass;
  n = Math.max(1, n * R_.expMult * (1 + festBonus() / 100));
  if (!milestone && R_.passDailySoft > 0){
    const d = todayYMD(); if (P.dayKey !== d){ P.dayKey = d; P.dayExp = 0; }
    const full = Math.max(0, Math.min(n, R_.passDailySoft - P.dayExp));
    P.dayExp += n; n = full + (n - full) * R_.passOverflowRate;
  }
  const bonus = Math.min(P.rested || 0, n); if (bonus > 0){ P.rested = Math.max(0, P.rested - bonus); n += bonus; }
  P.carry = (P.carry || 0) + n; const add = Math.floor(P.carry + 1e-9); P.carry -= add;
  if (add <= 0) return;
  const before = passLevel(); S.seasonPass.exp += add; const after = passLevel();
  if (after > before){ S.stats.passLevel = Math.max(S.stats.passLevel, after); sfx('fanfare'); banner(`季節通行證升到 Lv.${after}！去領獎吧`, '通行證', 'crown'); }
}
function passClaim(lvId){
  const L = S.seasonPass.levels.find(x => x.id === lvId); if (!L || S.seasonPass.claimed.includes(L.id) || L.lv > passLevel()) return false;
  S.seasonPass.claimed.push(L.id); grantReward({type: L.type, amount: L.amount, fragmentId: L.fragmentId, text: L.text, label: L.label, partKind: L.partKind}, 'pass'); return L;
}

/* ---------------- 技能 ---------------- */
const skillNeed = sk => RR().skillBase + (sk.level - 1) * RR().skillStep;
function stepOverride(id){
  const ov = id && ovById(id); if (!ov) return null;
  const step = ov.unit === '%' ? 1 : (ov.step || 1);
  ov.currentValue = clamp(+(ov.currentValue + (ov.targetValue >= ov.currentValue ? step : -step)).toFixed(2), Math.min(ov.min, ov.max), Math.max(ov.min, ov.max)); ov.updatedAt = nowISO(); return ov;
}
function skillGain(id, exp, why = ''){
  const sk = skillById(id); if (!sk || sk.level >= RR().skillMax) return 0;
  exp = Math.max(1, Math.round(exp * RR().expMult)); sk.exp += exp;
  sk.log.unshift({at: nowISO(), exp, why}); sk.log = sk.log.slice(0, 12);
  let up = 0; while (sk.exp >= skillNeed(sk) && sk.level < RR().skillMax){ sk.exp -= skillNeed(sk); sk.level++; up++; S.stats.skillLevels++; }
  if (up){ const ov = stepOverride(sk.linkedOverrideId); sfx('fanfare'); setTimeout(() => banner(`${sk.name} 升到 Lv.${sk.level}！${ov ? `「${ov.label}」也前進了一步` : ''}`, '技能樹', sk.icon in ICONS ? sk.icon : 'star'), 300); }
  return up;
}
const SKILL_KW = [[/畫|繪|線稿|上色|OC|創作/, 'sk_art'], [/顯化|覆寫|肯定|許願|感謝/, 'sk_manifest'], [/毛孩|貓|狗|兔|植物|飼/, 'sk_beast'], [/英文|單字|閱讀|語言/, 'sk_lang'], [/記帳|存錢|報價|金/, 'sk_caravan'], [/塔羅|月|巫|水晶/, 'sk_witch'], [/shift|念力|冥想|想像/i, 'sk_shift'], [/身心|自我照顧|睡|水|洗|深呼吸|放鬆|星夜/, 'sk_heal']];
function skillForQuest(q){ if (q.skillId && skillById(q.skillId)) return q.skillId; const t = (q.category || '') + (q.title || ''); const m = SKILL_KW.find(([re]) => re.test(t)); return m ? m[1] : ''; }

/* ---------------- 今日蓋章與寶箱 / 每週里程碑 ---------------- */
function ensureDay(){ const T = S.tierState, d = todayYMD(); if (T.dayKey !== d){ T.dayKey = d; T.stamped = 0; T.chestState = 'locked'; T.chestOptions = []; } }
function rollChest(){
  const pool = RR().dailyChest.slice(), out = [], n = Math.min(3, pool.length);
  while (out.length < n && pool.length){ const x = wpick(pool); out.push({...x}); pool.splice(pool.findIndex(p => p.id === x.id), 1); }
  return out;
}
function weeklyStats(){
  const ws = wkKey(), qs = S.quests.filter(q => q.tier === 'weekly' && questOpen(q));
  const done = qs.filter(q => q.status === 'done' && q.doneAt && ymdOf(new Date(q.doneAt)) >= ws).length, todo = qs.filter(q => q.status === 'todo').length, total = done + todo;
  return {done, total, pct: total ? Math.round(done / total * 100) : 0};
}
function moonMatch(q){
  if (!q.moon || q.moon === 'any') return false;
  const age = moonAgeOf(new Date()); return q.moon === 'new' ? (age < 2 || age > SYNODIC - 2) : Math.abs(age - SYNODIC / 2) < 2;
}
const hasBuff = () => (S.loginStamp.comeback.remaining || 0) > 0;

function onQuestDone(q){
  ensureDay(); const T = S.tierState, R_ = RR(); T.stamped++;
  if (T.stamped === 1){ T.chestState = 'ready'; T.chestOptions = rollChest(); passExp(R_.passExp.stamp || 0, true); setTimeout(() => banner('今日印章蓋好了！每日寶箱可以開囉', '每日日課', 'stamp'), 900); }
  let exp = R_.passExp[q.tier] || 10; if (moonMatch(q)) exp = Math.round(exp * 1.5); passExp(exp, MILESTONE_TIERS.includes(q.tier));
  questSkillGain(q, 8 + Math.round((q.durationMin || 3) * R_.skillPerMin / 2));
  const sealMap = {monthly:'monthly', seasonal:'seasonal', yearly:'yearly'}; if (sealMap[q.tier]) addSeals(R_.sealSources[sealMap[q.tier]]);
  if (q.dropFragmentId && Math.random() < Math.min(1, .85 * R_.dropMult)) grantFragment(q.dropFragmentId, q.dropQty || 1);
  if (hasBuff()){ S.loginStamp.comeback.remaining--; if (!hasBuff()) setTimeout(() => banner('休養歸來 Buff 用完了，謝謝你慢慢回來', '歸來', 'cup'), 1200); }
}

/* ---------------- 奇遇（氣球／信鴿） ---------------- */
function scheduleFate(first){ const R_ = RR(); S.tierState.fate.nextAt = new Date(Date.now() + (first ? rint(1, 3) : rint(R_.fateMinMin, Math.max(R_.fateMinMin, R_.fateMaxMin))) * 60000).toISOString(); }
function spawnFate(){
  const list = S.fates.filter(f => f.enabled); if (!list.length) { scheduleFate(); return; }
  const f = pick(list); S.tierState.fate.active = {id: uid('fa'), fateId: f.id, spawnAt: nowISO(), expireAt: new Date(Date.now() + RR().fateExpireMin * 60000).toISOString(), accepted: false};
}
function activeFate(){ const a = S.tierState.fate.active; if (!a) return null; const f = S.fates.find(x => x.id === a.fateId); return f ? {a, f} : null; }

/* ---------------- Boss ---------------- */
function targetBoss(){ const id = S.tierState.targetBossId; return S.bosses.find(b => b.id === id && b.status === 'active') || S.bosses.find(b => b.status === 'active') || null; }
function bossHit(min, src = ''){
  const b = targetBoss(); if (!b || b.unit !== 'min') return null;
  const R_ = RR(); let dmg = Math.max(1, Math.round(min * R_.hpPerMin)); const crit = Math.random() < R_.critChance;
  if (crit){ dmg = Math.round(dmg * R_.critMult); S.stats.critHits++; }
  dmg = Math.min(dmg, b.hp); b.hp -= dmg; S.stats.bossHits++; b.log.unshift({at: nowISO(), dmg, crit, src}); b.log = b.log.slice(0, 20);
  setTimeout(() => { banner(`${crit ? '靈感爆擊！' : ''}對「${b.name}」造成 ${dmg} 點傷害（剩 ${b.hp}）`, 'Boss 討伐', 'sword'); BOSS_HIT = b.id; }, 500);
  if (b.hp <= 0) setTimeout(() => defeatBoss(b), 1100);
  return {b, dmg, crit};
}
let BOSS_HIT = '';
function bossStepHit(b, sid){
  const s = b.steps.find(x => x.id === sid); if (!s || s.done || b.status !== 'active') return;
  s.done = true; b.hp = Math.max(0, b.hp - 1); S.stats.bossHits++; b.log.unshift({at: nowISO(), dmg: 1, crit: false, src: s.text}); BOSS_HIT = b.id; sfx('stamp'); buzz(18);
  if (b.hp <= 0) setTimeout(() => defeatBoss(b), 700);
}
function defeatBoss(b){
  if (b.status !== 'active') return;
  b.hp = 0; b.status = 'defeated'; b.defeatedAt = nowISO(); b.defeatCount++; S.stats.bossesDefeated++;
  const loot = [];
  award(b.rewardBells, b.rewardTickets); loot.push({icon:'bells', text:`${b.rewardBells} 鈴錢`}); if (b.rewardTickets) loot.push({icon:'ticket', text:`扭蛋券 ×${b.rewardTickets}`});
  const sl = b.rewardSeals ? addSeals(b.rewardSeals) : 0; if (sl) loot.push({icon:'star', text:`星輝印章 ×${sl}`});
  if (b.dropFragmentId){ const f = grantFragment(b.dropFragmentId, b.dropQty || 1); if (f) loot.push({icon:iconOr(f.icon), text:`${f.name} ×${b.dropQty || 1}`}); }
  if (b.realReward){ grantReal(b.realReward, 'boss'); loot.push({icon:'gift', text:b.realReward}); }
  passExp(RR().passExp.boss, true); skillGain('sk_manifest', 15, '擊敗 Boss');
  if (S.tierState.targetBossId === b.id){ const nx = S.bosses.find(x => x.status === 'active'); S.tierState.targetBossId = nx ? nx.id : ''; }
  save(); bossChest(b, loot); checkAchievements(); render();
}
function bossChest(b, loot){
  sfx('fanfare'); buzz(30);
  const o = overlay(`<div class="rays"></div>${sparkles(18)}<div class="chest-stage">${chestSVG()}<div class="loot">${loot.map((l, i) => `<span class="lt" style="--i:${i}">${ic(l.icon)}<b>${esc(l.text)}</b></span>`).join('')}</div></div><div class="cap">擊敗「${esc(b.name)}」！</div><button class="btn star big" data-a="closeBossChest">收下戰利品</button>`, 'itemget bosschest');
  setTimeout(() => burst(PHONE.clientWidth / 2, PHONE.clientHeight / 2, 34), 700); return o;
}
A.closeBossChest = () => { const o = $('.overlay.bosschest'); if (o) closeOverlay(o); };
function chestSVG(){
  return `<svg class="chest" viewBox="0 0 160 130" aria-hidden="true"><ellipse cx="80" cy="120" rx="58" ry="8" fill="rgba(0,0,0,.12)"/>
  <rect x="26" y="62" width="108" height="54" rx="10" fill="#C98A3F"/><rect x="26" y="84" width="108" height="8" fill="#A66E2B"/><rect x="72" y="78" width="16" height="20" rx="4" fill="#FFCF3F"/>
  <g class="lid" style="transform-origin:26px 62px"><path d="M26 62c0-24 24-38 54-38s54 14 54 38z" fill="#E0A048"/><rect x="26" y="56" width="108" height="8" fill="#A66E2B"/></g></svg>`;
}

/* ---------------- 怪物（原創 Q 版） ---------------- */
function monsterSVG(shape, color, mood = 'idle', size = 150){
  const c = safeColor(color), dark = `color-mix(in srgb, ${c} 62%, #2b2640)`, light = `color-mix(in srgb, ${c} 55%, #fff)`;
  const eyes = mood === 'hit' ? `<path d="M-14 -4l8 6M-6 -4l-8 6M6 -4l8 6M14 -4l-8 6" stroke="#2b2640" stroke-width="3" stroke-linecap="round"/>` : mood === 'dead' ? `<path d="M-15 0h10M5 0h10" stroke="#2b2640" stroke-width="3" stroke-linecap="round"/>` : `<g class="eyes"><ellipse cx="-11" cy="0" rx="4.5" ry="6" fill="#2b2640"/><ellipse cx="11" cy="0" rx="4.5" ry="6" fill="#2b2640"/><circle cx="-9.5" cy="-2" r="1.6" fill="#fff"/><circle cx="12.5" cy="-2" r="1.6" fill="#fff"/></g>`;
  const mouth = mood === 'hit' ? `<ellipse cx="0" cy="14" rx="6" ry="5" fill="#2b2640"/>` : `<path d="M-8 12q8 8 16 0" stroke="#2b2640" stroke-width="3" fill="none" stroke-linecap="round"/>`;
  const cheeks = `<ellipse cx="-22" cy="9" rx="5" ry="3" fill="#FF93B0" opacity=".7"/><ellipse cx="22" cy="9" rx="5" ry="3" fill="#FF93B0" opacity=".7"/>`;
  let body = '';
  if (shape === 'slime') body = `<g class="mb"><path d="M-50 32c-6-30 10-62 50-62s56 32 50 62c-8 8-100 8-100 0z" fill="${c}"/><ellipse cx="-24" cy="-14" rx="14" ry="7" fill="${light}" opacity=".7" transform="rotate(-24 -24 -14)"/><path d="M-30 -42l10 -16 10 16z" fill="${dark}" opacity=".0"/><path d="M-14 -34l6-14 6 14z M10 -34l6-14 6 14z" fill="${dark}"/><g transform="translate(0 -2)">${eyes}${cheeks}${mouth}</g></g>`;
  else if (shape === 'fog') body = `<g class="mb"><g fill="${c}"><circle cx="-34" cy="8" r="26"/><circle cx="0" cy="-12" r="34"/><circle cx="34" cy="8" r="26"/><rect x="-52" y="8" width="104" height="26" rx="13"/></g><circle cx="-14" cy="-24" r="9" fill="${light}" opacity=".6"/><g transform="translate(0 4)">${eyes}${cheeks}${mouth}</g><g class="steam" fill="none" stroke="${dark}" stroke-width="3" stroke-linecap="round"><path d="M-30 -48q-6 -8 0 -14"/><path d="M0 -52q-6 -8 0 -14"/><path d="M30 -48q-6 -8 0 -14"/></g></g>`;
  else if (shape === 'maze') body = `<g class="mb"><rect x="-46" y="-42" width="92" height="84" rx="14" fill="${c}"/><path d="M-34 -30h56v20h-40v18h50v18h-66" fill="none" stroke="${dark}" stroke-width="5" stroke-linecap="round" stroke-linejoin="round" opacity=".5"/><rect x="-60" y="14" width="18" height="10" rx="5" fill="${dark}"/><rect x="42" y="-8" width="18" height="10" rx="5" fill="${dark}"/><g transform="translate(0 0)">${eyes}${cheeks}${mouth}</g></g>`;
  else if (shape === 'ghost') body = `<g class="mb"><path d="M-44 40V-4c0-26 20-40 44-40s44 14 44 40v44l-14-10-15 10-15-10-15 10-15-10z" fill="${c}"/><ellipse cx="-20" cy="-22" rx="12" ry="6" fill="${light}" opacity=".6"/><g transform="translate(0 -2)">${eyes}${cheeks}${mouth}</g></g>`;
  else body = `<g class="mb"><path d="M0 -50c14 0 20 12 20 24 10-6 24 0 24 14 0 10-8 14-14 16 6 4 10 12 4 22-6 8-18 8-34 8s-28 0-34-8c-6-10-2-18 4-22-6-2-14-6-14-16 0-14 14-20 24-14 0-12 6-24 20-24z" fill="${c}"/><g transform="translate(0 0)">${eyes}${cheeks}${mouth}</g></g>`;
  return `<svg class="monster ${mood}" width="${size}" height="${size}" viewBox="-70 -70 140 120" aria-hidden="true"><ellipse cx="0" cy="44" rx="46" ry="6" fill="rgba(0,0,0,.14)"/>${body}</svg>`;
}

/* ---------------- 信箱 ---------------- */
function deliverLetter(npcId, subject, body, kind = 'letter', fromName = ''){
  const L = S.mailbox.letters; L.unshift({id: uid('ml'), npcId, kind, subject, body, fromName, at: nowISO(), read: false, reply: ''});
  const readOnes = L.filter(x => x.read); while (L.length > 80 && readOnes.length){ const old = readOnes.pop(); L.splice(L.indexOf(old), 1); }
}
const unreadMail = () => S.mailbox.letters.filter(l => !l.read).length;
function affLevel(n){ return Math.floor(n.affinity / 20); }
function gainAff(n, v){ const b = affLevel(n); n.affinity = clamp(n.affinity + v, 0, 100); if (affLevel(n) > b) setTimeout(() => banner(`和「${n.name}」的好感度升到 Lv.${affLevel(n)}！`, '神秘信箱', 'heart'), 400); }

/* ---------------- 稱號 / 天氣 / 歸來 ---------------- */
function titleText(){
  const t = S.titleParts, p = t.prefixes.find(x => x.id === t.selected.prefix), s = t.suffixes.find(x => x.id === t.selected.suffix), j = t.subJobs.find(x => x.id === t.selected.subJob);
  return {main: `${p ? p.text : ''}${s ? s.text : '旅人'}`, job: j ? j.name : '', jobIcon: j ? j.icon : 'star'};
}
function resonanceAvg(){
  const list = S.realityOverrides.filter(o => isFinite(o.currentValue) && isFinite(o.targetValue) && o.targetValue !== o.min);
  if (!list.length) return 0; return list.reduce((s, o) => s + clamp((o.currentValue - o.min) / ((o.targetValue - o.min) || 1), 0, 1), 0) / list.length;
}
function weatherState(){
  const p = S.profile, buffs = [];
  const main = p.energyMode === 'low' ? {icon:'rain', label:'低電量休養雨天', fx:'rain', color:'#62CDEE'} : p.energyMode === 'surge' ? {icon:'storm', label:'高能閃電風暴', fx:'storm', color:'#8189FF'} : {icon:'sun', label:'穩穩的晴天', fx:'sun', color:'#FFCF3F'};
  if (p.socialBattery <= 25) buffs.push({icon:'shield', label:'閉關結界中', color:'#5FBF8F'});
  if (resonanceAvg() >= .55) buffs.push({icon:'rainbow', label:'顯化共振', color:'#A58BE8'});
  if (S.coolingVault.some(v => v.status === 'cooling')) buffs.push({icon:'lock', label:'冷靜鎖護盾', color:'#66CFE0'});
  if (hasBuff()) buffs.push({icon:'cup', label:`休養歸來 ×${RR().comebackMult}（剩 ${S.loginStamp.comeback.remaining} 件）`, color:'#FF93B0'});
  return {main, buffs};
}
function heroOverlay(ph){
  const w = weatherState(), t = titleText(), fa = activeFate(), unread = unreadMail();
  const fx = w.main.fx === 'rain' ? `<div class="fx-rain">${Array.from({length: 14}, (_, i) => `<i style="left:${4 + i * 7}%;animation-delay:${(i * .13).toFixed(2)}s"></i>`).join('')}</div>` : w.main.fx === 'storm' ? `<div class="fx-storm"><i></i></div>` : '';
  const balloon = fa && !fa.a.accepted ? `<button class="fate ${fa.f.kind}" data-a="fateOpen" aria-label="奇遇：${esc(fa.f.kind === 'pigeon' ? '信鴿' : '氣球')}">${fa.f.kind === 'pigeon' ? pigeonSVG() : balloonSVG()}</button>` : '';
  return `${fx}${balloon}<div class="plaque"><b>${esc(S.profile.nickname)}</b><span>${esc(t.main)}</span></div>
    <button class="wx" data-a="push" data-p="titles" style="--wc:${w.main.color}" aria-label="天氣與 Buff">${ic(w.main.icon)}<span>${esc(w.main.label)}</span></button>
    ${w.buffs.length ? `<div class="buffs">${w.buffs.slice(0, 3).map(b => `<span style="--bc:${b.color}" title="${esc(b.label)}">${ic(b.icon)}</span>`).join('')}</div>` : ''}
    ${unread ? `<button class="mailpin" data-a="openApp" data-p="mailbox" aria-label="未讀信件 ${unread} 封">${ic('mail')}<i>${unread}</i></button>` : ''}`;
}
function balloonSVG(){ return `<svg viewBox="0 0 40 60" width="40" height="60" aria-hidden="true"><path d="M20 3c-9 0-15 7-15 15 0 9 7 16 15 19 8-3 15-10 15-19 0-8-6-15-15-15z" fill="#FF7366"/><path d="M13 12c2-4 5-5 8-5" stroke="#fff" stroke-width="3" fill="none" stroke-linecap="round" opacity=".6"/><path d="M17 37l3 4 3-4z" fill="#E55A4E"/><path d="M20 41c-4 4 4 8 0 17" stroke="#8A6A4A" stroke-width="2" fill="none" stroke-linecap="round"/></svg>`; }
function pigeonSVG(){ return `<svg viewBox="0 0 60 44" width="60" height="44" aria-hidden="true"><ellipse cx="30" cy="26" rx="17" ry="11" fill="#fff"/><circle cx="46" cy="18" r="8" fill="#fff"/><path d="M53 18l7 2-7 3z" fill="#FFCF3F"/><circle cx="48" cy="16" r="1.6" fill="#2b2640"/><path class="wing" d="M24 22c-6-14-16-14-22-8 8 0 12 4 16 12z" fill="#CFE7F5"/><rect x="26" y="30" width="14" height="10" rx="2" fill="#FFE6A8" stroke="#E0A048" stroke-width="1.5"/><path d="M26 31l7 5 7-5" stroke="#E0A048" stroke-width="1.5" fill="none"/></svg>`; }

/* ---------------- 每日／每週／每月／賽季 轉場 ---------------- */
function rpgRollover(){
  const today = todayYMD(), L = S.loginStamp, T = S.tierState, R_ = RR();
  if (L.lastOpen !== today){
    if (L.lastOpen){ const gap = Math.round((new Date(today) - new Date(L.lastOpen)) / 864e5); if (gap > R_.comebackDays){ L.comeback = {remaining: R_.comebackQuests, since: today}; S.meta.pendingComeback = true; } if (gap >= 2 && R_.restedPerDay > 0){ const P = S.seasonPass; P.rested = Math.min(R_.restedMax + perkSum('restedMax'), (P.rested || 0) + (gap - 1) * R_.restedPerDay); } }
    if (!L.days.includes(today)) L.days.push(today);
    L.total = L.days.length; S.stats.loginDays = L.total; L.lastOpen = today;
  }
  ensureDay();
  if (T.weekKey !== wkKey()){
    if (T.weekKey){ S.quests.forEach(q => { if (q.tier === 'weekly' && q.status === 'done'){ q.status = 'todo'; (q.subtasks || []).forEach(s => s.done = false); } }); }
    T.weekKey = wkKey(); T.weekClaimed = [];
  }
  if (T.monthKey !== monthKey()){
    if (T.monthKey){ S.quests.forEach(q => { if (q.tier !== 'monthly') return; if (q.status === 'done'){ q.status = 'todo'; q.progress = 0; q.carried = 0; } else if (q.status === 'todo' || q.status === 'later'){ if (q.progress > 0 || q.carried > 0) q.carried = (q.carried || 0) + 1; if (q.status === 'later') q.status = 'todo'; } }); S.meta.pendingCarry = true; }
    T.monthKey = monthKey();
  }
  const ss = seasonOf(), P = S.seasonPass;
  if (P.seasonKey !== ss.key){
    let auto = 0; P.levels.forEach(l => { if (l.lv <= passLevel() && !P.claimed.includes(l.id)){ passClaim(l.id); auto++; } });
    P.history.unshift({key: P.seasonKey, level: passLevel(), exp: P.exp, at: nowISO()}); P.history = P.history.slice(0, 20);
    P.seasonKey = ss.key; P.exp = 0; P.claimed = []; S.meta.pendingSeason = auto ? `上個賽季沒領的 ${auto} 份獎勵已經幫你收進口袋了。` : '新的賽季開始了。';
    S.quests.forEach(q => { if (q.tier === 'seasonal' && q.season === ss.id && q.status === 'done'){ q.status = 'todo'; q.progress = 0; } });
    P.festivals.forEach(f => f.expBonus = f.id === ss.id ? (f.expBonus || 10) : f.expBonus);
  }
  if (!T.fate.nextAt) scheduleFate(true);
  S.quests.forEach(q => { if (q.rolling && q.status === 'todo' && q.lastRoll !== today){ q.rollDays = (q.rollDays || 0) + (q.lastRoll ? 1 : 0); q.lastRoll = today; } });
  S.mailbox.npcs.forEach(n => {
    if (!n.autoLetters || n.lastLetterDate === today || !n.pool.length) return;
    if (S.mailbox.letters.filter(l => l.npcId === n.id && !l.read).length >= 3) return;
    n.lastLetterDate = today; deliverLetter(n.id, `${n.name} 的小紙條`, pick(n.pool), 'letter');
  });
}
const _dailyRollover = dailyRollover; dailyRollover = function(){ _dailyRollover(); rpgRollover(); save(); };

function rpgTick(now){
  const out = {changed: false, rerender: false}, F = S.tierState.fate, R_ = RR();
  if (R_.fateEnabled){
    if (F.active && !F.active.accepted && new Date(F.active.expireAt) <= now){ F.active = null; scheduleFate(); out.changed = out.rerender = true; }
    else if (!F.active && F.nextAt && new Date(F.nextAt) <= now){ spawnFate(); if (F.active){ sfx('pop'); banner('有一個小小的奇遇飄過來了，在首頁看看吧', '奇遇', 'balloon'); } out.changed = out.rerender = true; }
  }
  S.expeditions.forEach(e => { if (e.run && e.run.state === 'away' && new Date(e.run.endAt) <= now){ e.run.state = 'ready'; sfx('chord'); banner(`${unitName(e.run)} 從「${e.name}」回來了，快去迎接！`, '遠征隊', 'compass'); out.changed = out.rerender = true; } });
  return out;
}
function unitName(run){ if (!run) return ''; if (run.unitType === 'tulpa'){ const t = S.tulpas.find(x => x.id === run.unitId); return t ? t.name : 'Tulpa'; } const o = S.ocIdeas.find(x => x.id === run.unitId); return o ? o.title : 'OC'; }

/* ---------------- 吟遊詩人：只讚美高光 ---------------- */
function genChronicle(kind){
  const now = new Date(), from = kind === 'week' ? wkStart(now) : kind === 'month' ? new Date(now.getFullYear(), now.getMonth(), 1) : new Date(now.getFullYear(), 0, 1);
  const fi = from.toISOString(), inR = iso => iso && iso >= fi;
  const key = kind === 'week' ? wkKey(now) : kind === 'month' ? monthKey(now) : String(now.getFullYear());
  const q = S.quests.filter(x => x.status === 'done' && inR(x.doneAt)).length, ov = S.manifestLogs.filter(x => inR(x.at)).length;
  const days = S.loginStamp.days.filter(d => d >= ymdOf(from)).length, tarot = S.tarotHistory.filter(x => inR(x.at)).length, pulls = S.gachaHistory.filter(x => inR(x.at)).length;
  const bosses = S.bosses.filter(x => x.defeatedAt && inR(x.defeatedAt)).length, exps = S.expeditions.reduce((s, e) => s + e.history.filter(h => inR(h.at)).length, 0);
  const bounties = S.guildBounties.filter(x => x.sealedAt && inR(x.sealedAt)).length, sk = S.lifeSkills.reduce((s, x) => s + x.log.filter(l => inR(l.at)).length, 0);
  const moods = S.moodLogs.filter(x => inR(x.at)).length, tx = S.transactions.filter(x => inR(x.at)).length, mails = S.mailbox.letters.filter(x => inR(x.at)).length, pomos = S.stats.pomodoros;
  const hl = [];
  const add = (n, icon, f) => { if (n > 0) hl.push({icon, text: f(n)}); };
  add(q, 'flag', n => `完成了 ${n} 件任務，每一件都有被好好蓋章`);
  add(days, 'stamp', n => `${n} 天回到這座島，每一天都算數`);
  add(ov, 'wand', n => `做了 ${n} 次現實覆寫，把想要的樣子一次次確認`);
  add(bosses, 'sword', n => `擊敗 ${n} 隻 Boss，而且牠們沒有一次回血`);
  add(exps, 'compass', n => `迎接 ${n} 次遠征歸來，帶回好多明信片`);
  add(bounties, 'pin', n => `送出 ${n} 份蠟印委託，作品被好好交到對方手上`);
  add(sk, 'tree', n => `技能樹累積了 ${n} 次練習，悄悄變強`);
  add(tarot, 'cards', n => `抽了 ${n} 次塔羅，和直覺聊了很久`);
  add(tx, 'wallet', n => `記了 ${n} 筆帳，看清楚錢的去向就是一種溫柔`);
  add(moods, 'heart', n => `${n} 次記下心情，照顧情緒的你很勇敢`);
  add(pulls, 'gacha', n => `轉了 ${n} 次扭蛋，把驚喜帶進生活`);
  add(mails, 'mail', n => `收到 ${n} 封信，被很多人惦記著`);
  const best = hl.length ? hl[0].text : '';
  const title = {week:['這一週的冒險紀', '本週吟遊詩篇'], month:['這個月的冒險紀', '月之詩篇'], year:['這一年的冒險紀', '年度史詩']}[kind];
  const word = {week:'這一週', month:'這個月', year:'這一年'}[kind];
  const poems = [`${word}，你像一盞小燈，沒有很亮，但一直都在。`, `${word}的路不一定直，但你每一步都踩在自己的名字上。`, `吟遊詩人翻到${word}這一頁，只想說：你做得很棒，真的。`, `${word}的風很長，你把自己好好帶到了這裡。`];
  if (!hl.length) hl.push({icon:'leaf', text:`${word}留白了一點，那也是故事的一部分。休息過的人，下一頁會更好寫`});
  const entry = {id: uid('ch'), kind, periodKey: key, title: pick(title), at: nowISO(), highlights: hl.slice(0, 8), poem: pick(poems), best, big: {q, days, ov, bosses}};
  const i = S.chronicles.findIndex(c => c.kind === kind && c.periodKey === key); if (i >= 0) S.chronicles.splice(i, 1);
  S.chronicles.unshift(entry); S.chronicles = S.chronicles.slice(0, 60); return entry;
}

/* ---------------- 掛進既有流程 ---------------- */
/* 1) award：套用創世主倍率 */
(function(){
  const _award = award;
  award = function(bells = 0, tickets = 0, raw = false){
    if (!raw){ if (bells > 0) bells = Math.max(1, Math.round(bells * RR().bellsMult)); if (tickets > 0) tickets = Math.max(1, Math.round(tickets * RR().ticketMult)); }
    S.currencies.bells.lifetime += Math.max(0, bells); _award(bells, tickets);
  };
})();
/* 2) 任務完成：歸來雙倍、月度進度、各階獎勵 */
(function(){
  const _qd = A.questDone;
  A.questDone = el => {
    const q = S.quests.find(x => x.id === el.dataset.id); if (!q || q.status === 'done') return;
    if (q.target > 1 && q.progress < q.target - 1){ q.progress++; sfx('pop'); buzz(10); commit(); banner(`「${q.title}」進度 ${q.progress}/${q.target}`, '進度 +1', 'flag'); return; }
    if (q.target > 1) q.progress = q.target;
    const b = q.rewardBells, t = q.rewardTickets, buff = hasBuff(); if (buff){ q.rewardBells = b * RR().comebackMult; q.rewardTickets = t * RR().comebackMult; }
    _qd(el); q.rewardBells = b; q.rewardTickets = t;
    if (q.status === 'done'){ onQuestDone(q); commit(); checkAchievements(); }
  };
  const _un = A.questUndo; A.questUndo = el => { const q = S.quests.find(x => x.id === el.dataset.id); if (q && q.target > 1) q.progress = Math.max(0, q.target - 1); _un(el); };
})();
/* 3) 專注：起步鐘與番茄鐘都會對 Boss 造成傷害，也給賽季 EXP 與技能 */
function onFocus(min, src, questId){
  const q = questId ? S.quests.find(x => x.id === questId) : null; bossHit(min, src); passExp(Math.max(3, Math.round(min / 3))); const sid = q ? skillForQuest(q) : 'sk_art'; if (sid) skillGain(sid, Math.round(min * RR().skillPerMin / 2) + 3, src === 'pomodoro' ? '番茄鐘專注' : '起步鐘');
}
(function(){
  const _pa = pomoAdvance;
  pomoAdvance = function(skipped){ const p = S.timers.pomodoro, was = p.phase === 'work' && !skipped, w = p.work, qid = p.questId; _pa(skipped); if (was) onFocus(w, 'pomodoro', qid); };
})();
/* 4) 其他練習 → 技能 */
(function(){
  const hook = (obj, key, sid, exp, why) => { const f = obj[key]; if (!f) return; obj[key] = function(...a){ const r = f.apply(this, a); try { skillGain(sid, exp, why); passExp(4); } catch (e) {} return r; }; };
  hook(A, 'drawDaily', 'sk_witch', 12, '每日一牌');
  [['shiftLog', 'sk_shift', '穿梭練習'], ['tkLog', 'sk_shift', '念力練習'], ['tx', 'sk_caravan', '記帳']].forEach(([k, sid, why]) => { const sc = SCHEMA[k]; if (!sc) return; const oc = sc.onCreated; sc.onCreated = n => { oc && oc(n); skillGain(sid, k === 'tx' ? 4 : 12, why); passExp(3); }; });
  const _do = doOverride; doOverride = function(...a){ const r = _do.apply(this, a); skillGain('sk_manifest', 15, '立即覆寫'); passExp(8); return r; };
})();
