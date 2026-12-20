// Lifa OS 經濟模擬器：在真實遊戲程式上快轉一整季（90 天），用遊戲自己的動作函式遊玩
// 用法：node sim/sim.js [runs=6] [out.json]
const {chromium} = require('playwright');
const path = require('path');
const RUNS = +process.argv[2] || 6;
const OUT = process.argv[3] || path.join(__dirname, 'result.json');
const HTML = 'file://' + path.resolve(__dirname, '..', 'Lifa-OS.html');

// 時間與亂數：在遊戲載入前換掉，讓模擬可重現、可快轉
const INIT = () => {
  const RealDate = Date; let off = 0;
  class SimDate extends RealDate { constructor(...a){ if (a.length === 0) super(RealDate.now() + off); else super(...a); } static now(){ return RealDate.now() + off; } }
  window.Date = SimDate; window.__setNow = t => { off = t - RealDate.now(); };
  let seed = 1; window.__seed = s => { seed = s >>> 0 || 1; };
  Math.random = () => { seed |= 0; seed = seed + 0x6D2B79F5 | 0; let t = Math.imul(seed ^ seed >>> 15, 1 | seed); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; };
};

// 在頁面裡跑一整季；全部同步執行，避免遊戲的 1 秒 tick 插進來
function runSeason({persona, seed, startISO, days, rules, settings}){
  window.__seed(seed);
  const noop = () => {}, dummy = () => { const d = document.createElement('div'); return d; };
  Object.assign(window, {});
  render = noop; renderNav = noop; renderTop = noop; banner = noop; nook = noop; floatFx = noop; burst = noop; sfx = noop; buzz = noop; ritual = noop; save = noop;
  itemGet = () => Promise.resolve(); overlay = dummy; sheet = dummy; closeSheet = noop;
  const realST = window.setTimeout; window.setTimeout = (fn) => { try { fn(); } catch (e) {} return 0; };

  // 乾淨的一季開頭
  S = JSON.parse(JSON.stringify(DEFAULT_STATE));
  const t0 = new Date(startISO).getTime();
  const at = (d, h, m = 0) => { const x = new Date(t0); x.setDate(x.getDate() + d); x.setHours(h, m, 0, 0); return x.getTime(); };
  __setNow(at(0, 8));
  S.meta.lastDay = ''; S.loginStamp.days = []; S.loginStamp.lastOpen = ''; S.loginStamp.total = 0; S.loginStamp.comeback = {remaining:0, since:''};
  S.tierState.dayKey = ''; S.tierState.weekKey = ''; S.tierState.monthKey = '';
  S.seasonPass.seasonKey = seasonOf().key; S.seasonPass.exp = 0; S.seasonPass.claimed = [];
  S.profile.assetBaseTWD = 1e7;              // 不讓帳本餘額擋兌換：量的是「獎勵產生的花費需求」
  S.redemptions = []; S.coolingVault = []; S.transactions = []; S.gachaHistory = [];
  S.settings.sound = false;
  S.seasonPass.rested = 0; S.seasonPass.dayKey = ''; S.seasonPass.dayExp = 0; S.seasonPass.carry = 0;
  if (rules) Object.assign(S.rules, JSON.parse(JSON.stringify(rules)));
  if (settings) Object.assign(S.settings, settings);

  // 能量狀態排程
  const stateOf = d => {
    if (persona === 'steady') return 'steady';
    if (persona === 'low') return 'low';
    if (persona === 'surge') return 'surge';
    const w = Math.floor(d / 7) % 6; return w < 3 ? 'steady' : w < 5 ? 'low' : 'surge';   // 混合週期：穩 3 週 → 低 2 週 → 高 1 週
  };
  const R = Math.random;
  const src = {}; let ctx = 'other';
  const _pe = passExp; passExp = function(n, m){ const e0 = S.seasonPass.exp; _pe(n, m); src[ctx] = (src[ctx] || 0) + (S.seasonPass.exp - e0); };
  const _qd = A.questDone; A.questDone = el => { const q = S.quests.find(x => x.id === el.dataset.id); const c0 = ctx; ctx = 'q:' + (q ? q.tier : '?'); _qd(el); ctx = c0; };
  const wrapCtx = (name, f) => (...a) => { const c0 = ctx; ctx = name; try { return f(...a); } finally { ctx = c0; } };
  const chance = p => R() < p;
  const shuffle = a => a.map(x => [R(), x]).sort((p, q) => p[0] - q[0]).map(x => x[1]);
  const daily = [], weeks = {};
  const lifetime = () => S.currencies.bells.lifetime;
  let lastActive = -1;

  const _A = {};
  const doQuest = id => { const q = S.quests.find(x => x.id === id); if (q && q.status !== 'done') A.questDone({dataset:{id}}); };
  const pomodoro = wrapCtx('focus', () => { const p = S.timers.pomodoro; p.phase = 'work'; p.work = 25; p.questId = ''; pomoAdvance(false); p.phase = 'work'; p.endAt = null; });
  const tarot = wrapCtx('tarot', () => { const c = drawCard(); S.tarotHistory.unshift({id:uid('th'), spread:'daily', date:todayYMD(), cards:[c], note:'', at:nowISO()}); S.stats.tarotDraws++; skillGain('sk_witch', 12, '每日一牌'); passExp(4); });
  const override = wrapCtx('override', () => { const list = S.realityOverrides; const o = list[Math.floor(R() * list.length)]; doOverride(o, o.affirmation, o.kind === 'spectrum' ? o.currentValue : o.targetValue); });
  const chest = () => { if (S.tierState.chestState === 'ready') A.chestPick({dataset:{i:String(Math.floor(R() * S.tierState.chestOptions.length))}}); };
  const weekChests = () => wrapCtx('weekchest', () => RR().weeklyChests.forEach(c => A.weekClaim({dataset:{id:c.id}})))();
  const passAll = () => A.passClaimAll();
  const fateWindow = (d, acceptP) => { for (const h of [10, 12, 14, 16, 18, 20, 22]){ __setNow(at(d, h)); rpgTick(new Date()); const F = S.tierState.fate; if (F.active && chance(acceptP)) wrapCtx('fate', A.fateDone)(); } };
  const bossCheck = () => wrapCtx('boss', () => { if (!targetBoss()){ const b = S.bosses.find(x => x.status === 'defeated' && x.unit === 'min'); if (b) A.bossRematch({dataset:{id:b.id}}); } })();
  const free = (machineId, n) => { UI.gacha = machineId; for (let i = 0; i < n; i++) A.pull({dataset:{n:'1'}}); };
  const shopDaily = S.shopItems.filter(i => i.category === '日常快樂券').map(i => i.id);
  const shopBig = S.shopItems.filter(i => i.category === '美食與收藏券').map(i => i.id);
  const buy = id => { const before = S.redemptions.length, v0 = S.coolingVault.length; A.buy({dataset:{id}}); return S.redemptions.length > before ? 'got' : S.coolingVault.length > v0 ? 'vault' : 'no'; };
  const affordable = (ids, reserve) => ids.filter(id => { const it = S.shopItems.find(x => x.id === id); return it && S.profile.bells >= it.costBells + reserve; });
  const buyAny = (ids, reserve) => { const ok = affordable(ids, reserve); if (ok.length) return buy(ok[Math.floor(R() * ok.length)]); return 'no'; };
  const vaultRedeem = () => S.coolingVault.filter(v => v.status === 'cooling' && new Date(v.unlockAt) <= new Date()).forEach(v => A.vaultRedeem({dataset:{id:v.id}}));
  const useVouchers = (maxAgeDays) => S.redemptions.filter(r => !r.usedAt && (Date.now() - new Date(r.redeemedAt)) / 864e5 >= maxAgeDays).forEach(r => {
    r.usedAt = nowISO();
    if (r.realMoneyCostTWD) S.transactions.push({id:uid('tx'), type:'expense', amount:r.realMoneyCostTWD, category:'快樂零食', accountId:'acc_joy', at:nowISO(), note:'獎勵券：' + r.title, tags:['獎勵'], mood:'平穩'});
  });

  for (let d = 0; d < days; d++){
    const st = stateOf(d);
    // 低電量：一週大約 4 天打開；偶爾連續好幾天不開（觸發歸來 Buff）
    const active = st === 'low' ? (chance(0.6) && !(d % 17 >= 12 && d % 17 <= 15)) : st === 'steady' ? chance(0.93) : true;
    const l0 = lifetime(), t0k = S.profile.tickets, red0 = S.redemptions.filter(r => r.realMoneyCostTWD).reduce((s, r) => s + r.realMoneyCostTWD, 0), q0 = S.stats.questsDone;
    if (active){
      __setNow(at(d, 9)); dailyRollover(); S.profile.energyMode = st;
      const lows = shuffle(S.quests.filter(q => q.tier === 'low').map(q => q.id)), days_ = shuffle(S.quests.filter(q => q.tier === 'daily').map(q => q.id));
      const weeklies = shuffle(S.quests.filter(q => q.tier === 'weekly' && q.status === 'todo').map(q => q.id));
      if (st === 'low'){
        lows.slice(0, 1 + Math.floor(R() * 3)).forEach(doQuest);
        if (chance(0.25)) days_.slice(0, 1).forEach(doQuest);
        chest(); if (chance(0.5)) tarot(); free('universe_hint', 1);
        fateWindow(d, 0.35);
        if (chance(0.15)) doQuest(weeklies[0]);
        if (chance(0.3)) buyAny(shopDaily, 200);
      } else if (st === 'steady'){
        lows.slice(0, 2 + Math.floor(R() * 2)).forEach(doQuest);
        days_.slice(0, 2 + Math.floor(R() * 2)).forEach(doQuest);
        chest(); tarot(); if (chance(0.7)) override(); free('universe_hint', 3);
        if (d % 7 !== 6 && chance(0.75)){ pomodoro(); bossCheck(); }
        if (chance(0.45)) doQuest(weeklies[0]);
        if (d % 5 === 0) doQuest('q_mo_01'); if (chance(0.3)) doQuest('q_mo_02'); if (chance(0.3)) doQuest('q_mo_03');
        if (chance(0.4)) doQuest('q_se_01'); if (d === 45) doQuest('q_se_02'); if (d % 14 === 3) doQuest('q_ye_01'); if (d === 70) doQuest('q_main_03');
        fateWindow(d, 0.6);
        if (S.profile.tickets >= 12) { UI.gacha = 'universe_hint'; A.pull({dataset:{n:'10'}}); }
        if (d % 2 === 0) buyAny(shopDaily, 300);
        free('materials', 1); free('memory', 1); if (d % 3 === 0){ UI.gacha = 'small_joys'; if (S.profile.bells >= 800) A.pull({dataset:{n:'1'}}); }
        if (d % 10 === 7) buyAny(shopBig, 500);
      } else {
        lows.slice(0, 12).forEach(doQuest); days_.slice(0, 10).forEach(doQuest); weeklies.slice(0, 3).forEach(doQuest);   // 人一天做得完的量：v6 任務變多，但人不會變多
        chest(); tarot(); override(); override(); free('universe_hint', 3);
        for (let i = 0; i < 3; i++){ pomodoro(); bossCheck(); }
        doQuest('q_mo_01'); doQuest('q_mo_02'); doQuest('q_mo_03'); doQuest('q_se_01'); if (d % 7 === 2) doQuest('q_ye_01'); if (d === 40) doQuest('q_main_02'); if (d === 30) doQuest('q_se_02');
        fateWindow(d, 0.85);
        if (S.profile.tickets >= 10) { UI.gacha = 'universe_hint'; A.pull({dataset:{n:'10'}}); }
        // 衝動：買到買不起為止（每天最多 4 張日常券＋ 1 個大獎），再拉現實驚喜機
        for (let i = 0; i < 4; i++) buyAny(shopDaily, 0);
        buyAny(shopBig, 0);
        for (let i = 0; i < 3; i++){ UI.gacha = 'reality_reward'; const m = S.gachaMachines.find(x => x.id === 'reality_reward'); if (S.profile.bells >= m.cost) A.pull({dataset:{n:'1'}}); }
        for (const mid of ['small_joys', 'cosmetic']) for (let i = 0; i < 3; i++){ UI.gacha = mid; const m = S.gachaMachines.find(x => x.id === mid); if (m && S.profile.bells >= m.cost) A.pull({dataset:{n:'1'}}); }
        free('materials', 1); free('memory', 1);
      }
      __setNow(at(d, 21)); vaultRedeem(); weekChests(); passAll(); useVouchers(st === 'surge' ? 0 : 1);
      lastActive = d;
    }
    __setNow(at(d, 23));
    const red1 = S.redemptions.filter(r => r.realMoneyCostTWD).reduce((s, r) => s + r.realMoneyCostTWD, 0);
    const wk = wkKey(new Date()); weeks[wk] = weeks[wk] || {key:wk, redeemTWD:0, state:st}; weeks[wk].redeemTWD += red1 - red0;
    daily.push({d, st, active, bells:S.profile.bells, earned:lifetime() - l0, tickets:S.profile.tickets, seals:S.currencies.starSeals.count, lv:passLevel(), exp:S.seasonPass.exp,
      quests:S.stats.questsDone - q0, redeemTWD:red1 - red0, cooling:S.coolingVault.filter(v => v.status === 'cooling').length, coolingActive:coolingActive(), weekSpend:weekSpend(),
      buff:S.loginStamp.comeback.remaining || 0, skill:S.lifeSkills.reduce((s, k) => s + k.level, 0)});
  }
  window.setTimeout = realST;
  const realRewards = S.seasonPass.claimed.filter(id => (S.seasonPass.levels.find(l => l.id === id) || {}).type === 'real').length;
  passExp = _pe; A.questDone = _qd;
  return {persona, seed, src, daily, weeks:Object.values(weeks), final:{lv:passLevel(), exp:S.seasonPass.exp, seals:S.currencies.starSeals.count, sealsEarned:S.stats.sealsEarned, bosses:S.stats.bossesDefeated,
    skill:S.lifeSkills.reduce((s, k) => s + k.level, 0), realRewards, redemptions:S.redemptions.length, vault:S.coolingVault.length, comebacks:daily.filter((x, i) => x.buff && (!i || !daily[i - 1].buff)).length,
    bellsLifetime:lifetime()}};
}

(async () => {
  const b = await chromium.launch();
  const ctx = await b.newContext({timezoneId:'Asia/Taipei'});
  await ctx.addInitScript(INIT);
  const p = await ctx.newPage(); const errs = [];
  p.on('pageerror', e => errs.push(e.message));
  await p.goto(HTML); await p.waitForTimeout(1200);
  const all = [];
  for (const persona of ['steady', 'low', 'surge', 'cycle']){
    for (let i = 0; i < RUNS; i++){
      const r = await p.evaluate(runSeason, {persona, seed:1000 + i * 7919, startISO:'2026-12-01T00:00:00+08:00', days:90, rules:process.env.RULES ? JSON.parse(process.env.RULES) : null, settings:process.env.SETTINGS ? JSON.parse(process.env.SETTINGS) : null});
      all.push(r);
    }
  }
  require('fs').writeFileSync(OUT, JSON.stringify(all));
  // 摘要
  const by = {};
  all.forEach(r => (by[r.persona] = by[r.persona] || []).push(r));
  const avg = a => a.reduce((s, x) => s + x, 0) / a.length;
  for (const [k, rs] of Object.entries(by)){
    const dayLv = lv => avg(rs.map(r => { const x = r.daily.find(z => z.lv >= lv); return x ? x.d + 1 : 99; }));
    const act = rs.map(r => r.daily.filter(z => z.active));
    const earnPerActive = avg(act.map(a => avg(a.map(z => z.earned))));
    const weekTWD = rs.flatMap(r => r.weeks.map(w => w.redeemTWD));
    const wkBells = avg(rs.map(r => r.daily.reduce((s, z) => s + z.earned, 0) / 90 * 7));
    console.log(`${k.padEnd(7)} Lv ${avg(rs.map(r => r.final.lv)).toFixed(1)}  Lv7@${dayLv(7).toFixed(0)} Lv10@${dayLv(10).toFixed(0)} Lv20@${dayLv(20).toFixed(0)} Lv30@${dayLv(30).toFixed(0)}  active ${avg(act.map(a => a.length)).toFixed(0)}d  bells/active ${earnPerActive.toFixed(0)} bells/wk ${wkBells.toFixed(0)}  endBells ${avg(rs.map(r => r.daily[89].bells)).toFixed(0)}  seals+${avg(rs.map(r => r.final.sealsEarned)).toFixed(1)}  bosses ${avg(rs.map(r => r.final.bosses)).toFixed(1)}  skill+${avg(rs.map(r => r.final.skill)).toFixed(0)}  real ${avg(rs.map(r => r.final.realRewards)).toFixed(1)}  TWD/wk avg ${avg(weekTWD).toFixed(0)} max ${Math.max(...weekTWD)}  wk>1200 ${weekTWD.filter(x => x > 1200).length}/${weekTWD.length}  comeback ${avg(rs.map(r => r.final.comebacks)).toFixed(1)}`);
  }
  for (const [k, rs] of Object.entries(by)){ const keys = [...new Set(rs.flatMap(r => Object.keys(r.src)))]; console.log('  src', k, keys.map(x => x + '=' + Math.round(avg(rs.map(r => r.src[x] || 0)))).join(' ')); }
  console.log(errs.length ? 'PAGE ERRORS: ' + [...new Set(errs)].slice(0, 5).join(' | ') : 'no page errors');
  await b.close();
})();
