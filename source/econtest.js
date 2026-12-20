// 階段 1 驗收：賽季 EXP 節奏、休息存摺、獎勵週預算、能量導流冷靜、扭蛋冷靜、v3 遷移
const {chromium} = require('playwright');
const URL = 'file://' + require('path').resolve(__dirname, 'Lifa-OS.html');
const wait = ms => new Promise(r => setTimeout(r, ms));
let fails = 0;
const ok = (n, c, x = '') => { console.log((c ? 'PASS ' : 'FAIL ') + n + (x ? '  ' + x : '')); if (!c) fails++; };
const quiet = () => { window.__real = {}; ['nook', 'banner', 'itemGet', 'floatFx', 'burst', 'sfx'].forEach(k => { window[k] = k === 'itemGet' ? () => Promise.resolve() : () => {}; }); };
(async () => {
  const b = await chromium.launch();
  const ctx = await b.newContext({viewport:{width:390, height:844}, timezoneId:'Asia/Taipei'});
  const p = await ctx.newPage(); const errs = [];
  p.on('pageerror', e => errs.push(e.message));
  await p.goto(URL); await wait(1500);
  await p.evaluate(quiet);

  // 1. 賽季 EXP：每日第一個章、軟上限、里程碑不受限
  const e = await p.evaluate(() => {
    const P = S.seasonPass; P.exp = 0; P.dayKey = ''; P.dayExp = 0; P.carry = 0; P.rested = 0; S.tierState.dayKey = ''; ensureDay();
    const lows = S.quests.filter(q => q.tier === 'low'); lows.forEach(q => q.status = 'todo');
    A.questDone({dataset:{id:lows[0].id}}); const first = P.exp;
    lows.slice(1, 6).forEach(q => A.questDone({dataset:{id:q.id}})); const afterLows = P.exp;
    const before = P.exp; passExp(30, true); const ms = P.exp - before;
    return {first, afterLows, ms, soft:RR().passDailySoft, stamp:RR().passExp.stamp, fest:festBonus()};
  });
  const k = 1 + e.fest / 100;
  ok('pass: first stamp gives stamp + full daily EXP', e.first >= Math.floor(e.stamp * k) + 6 - 1 && e.first <= Math.ceil((e.stamp + 6) * k), JSON.stringify(e));
  ok('pass: more micro quests the same day are softened', e.afterLows - e.first <= 3, `${e.afterLows - e.first} extra from 5 more quests`);
  ok('pass: milestones skip the daily cap', e.ms >= Math.floor(30 * k));

  // 2. 休息存摺：3 天沒開 → 存入；之後 EXP 加倍
  const r = await p.evaluate(() => {
    const P = S.seasonPass, L = S.loginStamp; P.rested = 0; P.carry = 0;
    const d = new Date(); d.setDate(d.getDate() - 4); L.lastOpen = toYMD(d); S.meta.lastDay = '';
    dailyRollover(); const pool = P.rested;
    P.dayKey = ''; P.dayExp = 0; const e0 = P.exp; passExp(4); return {pool, gain:P.exp - e0, left:P.rested};
  });
  ok('rested: 3 missed days fill the bank', r.pool === 3 * 30, JSON.stringify(r));
  ok('rested: next EXP is doubled and drawn from the bank', r.gain >= 8 && r.left < r.pool);

  // 3. 獎勵週預算
  const g = await p.evaluate(() => {
    S.profile.energyMode = 'steady'; S.settings.coolingProtect = false; S.settings.rewardBudgetWeekTWD = 500; S.transactions = []; S.redemptions = []; S.coolingVault = []; S.profile.bells = 99999;
    const out = {};
    A.buy({dataset:{id:'shop_tea_01'}}); out.first = S.redemptions.length;                 // NT$65，直接兌換
    for (let i = 0; i < 5; i++) A.buy({dataset:{id:'shop_xlb_01'}});                          // NT$120
    out.week = rewardWeek(); out.vault = S.coolingVault.length;
    const v = S.coolingVault[0]; out.vaultMonday = v ? new Date(v.unlockAt).getDay() === 1 && new Date(v.unlockAt).getHours() === 0 : null; out.reason = v && v.reason;
    // 冷靜期過了，但這週已經滿額 → 延到下週一
    if (v){ v.unlockAt = new Date(Date.now() - 1000).toISOString(); const n0 = S.redemptions.length; A.vaultRedeem({dataset:{id:v.id}}); out.blocked = S.redemptions.length === n0 && new Date(v.unlockAt) > new Date(); }
    // 現實驚喜機：滿額時不能轉
    const m = S.gachaMachines.find(x => x.id === 'reality_reward'); UI.gacha = m.id; GACHA_BUSY = false;
    const b0 = S.profile.bells; A.pull({dataset:{n:'1'}}); out.gachaOpenBelow = S.profile.bells === b0 - m.cost;   // 還沒用完：可以轉
    S.settings.rewardBudgetWeekTWD = rewardWeek(); GACHA_BUSY = false; const b1 = S.profile.bells; A.pull({dataset:{n:'1'}}); out.gachaBlocked = S.profile.bells === b1; S.settings.rewardBudgetWeekTWD = 500;
    return out;
  });
  ok('budget: first small reward redeems directly', g.first === 1, JSON.stringify(g));
  ok('budget: week total never passes NT$500', g.week <= 500);
  ok('budget: overflow waits in the vault until next Monday 00:00', g.vault >= 1 && g.vaultMonday === true);
  ok('budget: unlocked vault item is held when the week is full', g.blocked === true);
  ok('budget: reality gacha open below budget, closed once used up', g.gachaOpenBelow === true && g.gachaBlocked === true);
  await wait(1700);

  // 4. 大獎比預算還大：這週還沒兌換別的就可以（照常冷靜）
  const big = await p.evaluate(() => {
    S.redemptions = []; S.coolingVault = []; S.profile.bells = 99999;
    A.buy({dataset:{id:'shop_seafood_01'}}); const v = S.coolingVault[0];
    const monday = new Date(v.unlockAt).getDay() === 1 && new Date(v.unlockAt).getHours() === 0;
    v.unlockAt = new Date(Date.now() - 1000).toISOString(); A.vaultRedeem({dataset:{id:v.id}});
    return {monday, redeemed:S.redemptions.length, cost:S.redemptions[0] && S.redemptions[0].realMoneyCostTWD};
  });
  ok('budget: one big reward allowed in an empty week (24h cooling, not Monday)', !big.monday && big.redeemed === 1 && big.cost === 500, JSON.stringify(big));

  // 5. 能量導流：花台幣的獎勵與扭蛋獎勵都先冷靜
  const s = await p.evaluate(() => {
    S.redemptions = []; S.coolingVault = []; S.profile.bells = 99999; S.profile.energyMode = 'surge';
    A.buy({dataset:{id:'shop_soda_01'}}); const shop = {red:S.redemptions.length, vault:S.coolingVault.length, reason:S.coolingVault[0] && S.coolingVault[0].reason};
    const m = S.gachaMachines.find(x => x.id === 'reality_reward'); m.pool.forEach(x => x.weight = x.budgetTWD > 0 ? 10 : 0); UI.gacha = m.id; GACHA_BUSY = false;
    A.pull({dataset:{n:'1'}});
    const gv = S.coolingVault.filter(v => v.reason === '扭蛋獎勵先冷靜一下').length;
    S.profile.energyMode = 'steady';
    return {shop, gv, red:S.redemptions.length};
  });
  ok('surge: shop reward goes to the vault', s.shop.red === 0 && s.shop.vault === 1 && s.shop.reason === '能量導流模式', JSON.stringify(s));
  ok('surge: reality gacha prize goes to the vault', s.gv === 1 && s.red === 0);
  await wait(1700);

  // 6. 商城頁與通行證頁版面
  for (const id of ['shop', 'pass', 'genesis']){
    await p.evaluate(i => { document.querySelectorAll('.overlay').forEach(o => o.remove()); openApp(i); }, id); await wait(600);
    const o = await p.evaluate(() => { const m = document.querySelector('#main'); return m.scrollWidth > m.clientWidth + 1; });
    ok(`layout: ${id} no overflow`, !o);
    await p.screenshot({path:`shots/s1_${id}.png`});
  }
  ok('shop shows weekly reward bar', await p.evaluate(() => { openApp('shop'); return document.querySelector('#main').textContent.includes('本週獎勵額度'); }));

  // 7. v3 遷移：只改舊預設值
  await p.evaluate(() => {
    const d = JSON.parse(JSON.stringify(S)); d.meta.schemaVersion = 2;
    d.shopItems.find(x => x.id === 'shop_tea_01').costBells = 300;      // 舊預設 → 會更新
    d.shopItems.find(x => x.id === 'shop_soda_01').costBells = 777;     // 自己改過 → 不動
    d.gachaMachines.find(x => x.id === 'reality_reward').cost = 300;
    d.rules.passExp.monthly = 60; d.rules.passExp.boss = 45;
    localStorage.setItem(LS_KEY, JSON.stringify(d));
  });
  await p.reload(); await wait(1500);
  const mg = await p.evaluate(() => ({v:S.meta.schemaVersion, tea:S.shopItems.find(x => x.id === 'shop_tea_01').costBells, soda:S.shopItems.find(x => x.id === 'shop_soda_01').costBells, gacha:S.gachaMachines.find(x => x.id === 'reality_reward').cost, monthly:S.rules.passExp.monthly, boss:S.rules.passExp.boss, budget:S.settings.rewardBudgetWeekTWD, soft:S.rules.passDailySoft}));
  ok('migrate v3: default prices updated, custom prices kept', mg.v >= 3 && mg.tea === 850 && mg.soda === 777 && mg.gacha === 900, JSON.stringify(mg));
  ok('migrate v3: default EXP updated, custom EXP kept, new settings filled', mg.monthly === 30 && mg.boss === 45 && mg.budget === 500 && mg.soft === 6);

  ok('no page errors', !errs.length, errs.slice(0, 3).join(' | '));
  await b.close();
  console.log(fails ? `\n${fails} FAILED` : '\nALL PASSED'); process.exit(fails ? 1 : 0);
})();
