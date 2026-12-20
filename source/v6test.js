// v6 驗收：8 區入口、連動引擎（標籤、被動、門檻、主線鏈、共鳴、素材、道具、毛孩、存款、接案、自動進度、條件信件）、
// 新扭蛋機、行事曆變任務、舊存檔遷移（Schema 4 → 5）、全頁面 360px 版面
const {chromium} = require('playwright');
const path = require('path');
const URL = 'file://' + path.resolve(__dirname, 'Lifa-OS.html');
const wait = ms => new Promise(r => setTimeout(r, ms));
let fails = 0;
const ok = (n, c, x = '') => { console.log((c ? 'PASS ' : 'FAIL ') + n + (x ? '  ' + x : '')); if (!c) fails++; };
const dismiss = p => p.evaluate(() => { while (DLG.cur && !DLG.cur.choices){ const d = DLG.cur; d.typing = false; clearTimeout(d.timer); d.res(null); dlgNext(); } document.querySelectorAll('.overlay,.sheet').forEach(o => o.remove()); });
async function open(b, {width = 390, init} = {}){
  const ctx = await b.newContext({viewport:{width, height:844}, timezoneId:'Asia/Taipei'});
  await ctx.route(/fonts\.(googleapis|gstatic)/, r => r.abort());
  if (init) await ctx.addInitScript(init);
  const p = await ctx.newPage(); const errs = [];
  p.on('pageerror', e => errs.push(e.message));
  await p.goto(URL); await wait(1500); await dismiss(p);
  await p.evaluate(() => { S.guide.active = false; S.meta.tutorialSeen = true; S.meta.hintsOff = true; render(true); }); await wait(900);
  return {ctx, p, errs};
}
(async () => {
  const b = await chromium.launch();

  /* 1. 入口整合 */
  {
    const {ctx, p, errs} = await open(b);
    const home = await p.evaluate(() => ({hubs:[...document.querySelectorAll('.hub-grid .hub')].map(x => x.dataset.p), apps:document.querySelectorAll('.pager').length}));
    ok('hubs: home shows 8 regions, no 3-page pager', home.hubs.length === 8 && home.apps === 0, JSON.stringify(home));
    await p.click('[data-a=openHub][data-p=market]'); await wait(700);
    ok('hubs: market opens on shop with tab bar and pinned budget', await p.evaluate(() => curApp() === 'shop' && !!document.querySelector('.hubbar') && !!document.querySelector('.budget-pin')));
    await p.click('.hubbar [data-p=gacha]'); await wait(700);
    ok('hubs: tab switch to gacha keeps budget pin and no shop items on gacha tab', await p.evaluate(() => curApp() === 'gacha' && !!document.querySelector('.budget-pin') && !document.querySelector('.shop-item')));
    await p.evaluate(() => A.home()); await wait(600);
    await p.click('[data-a=openHub][data-p=market]'); await wait(700);
    ok('hubs: region remembers last tab', await p.evaluate(() => curApp() === 'gacha'));
    ok('hubs: legacy openApp ids land inside their region', await p.evaluate(() => { openApp('vault'); const a = !!document.querySelector('.hubbar [aria-current][data-p=vault]'); openApp('pass'); const b2 = !!document.querySelector('.hubbar [aria-current][data-p=pass]'); return a && b2; }));
    ok('hubs: recent row lists last opened apps', await p.evaluate(() => { A.home(); return S.meta.recentApps[0] === 'pass' && !!document.querySelector('.recent-row [data-p=pass]'); }));
    await p.evaluate(() => { openApp('gacha'); push('gachaPool'); }); await wait(900);
    ok('hubs: pushed sub-page has no tab bar', await p.evaluate(() => !document.querySelector('.hubbar')));
    await p.evaluate(() => { openApp('sanctuary'); }); await wait(900);
    await p.click('.hubbar [data-p=escape]'); await wait(1800);
    ok('hubs: escape chip opens the escape island', await p.evaluate(() => !!ESC));
    await p.evaluate(() => { if (A.closeEscape) A.closeEscape(); }); await wait(1200); await dismiss(p);
    ok('hubs: no page errors', !errs.length, errs.join(' | '));
    await ctx.close();
  }

  /* 2. 連動引擎 */
  {
    const {ctx, p, errs} = await open(b);
    const r = await p.evaluate(async () => {
      const w = ms => new Promise(res => setTimeout(res, ms)), out = {};
      RR().tagDrop = 0;
      // 標籤：一個任務餵多個技能
      const q = S.quests.find(x => x.id === 'q6_d03');   // write + art
      const plan = questSkillPlan(q); const w0 = skillById('sk_write').exp + skillById('sk_write').level * 1000, a0 = skillById('sk_art').exp + skillById('sk_art').level * 1000;
      A.questDone({dataset:{id:q.id}});
      out.multi = plan.prim === 'sk_write' && plan.sec.includes('sk_art') && skillById('sk_write').exp + skillById('sk_write').level * 1000 > w0 && skillById('sk_art').exp + skillById('sk_art').level * 1000 > a0;
      // 被動：繪藝 Lv3 → 畫畫任務 +10% 鈴錢
      const art = skillById('sk_art'); art.level = 2; art.exp = skillNeed(art) - 1; const pu0 = S.stats.perksUnlocked;
      skillGain('sk_art', 5, 'test'); out.perkUnlocked = art.level === 3 && S.stats.perksUnlocked === pu0 + 1 && perkSum('bellsTag', ['art']) === 10;
      const aq = S.quests.find(x => x.id === 'q6_d01'); const b0 = S.profile.bells; A.questDone({dataset:{id:aq.id}});
      out.perkBells = S.profile.bells - b0 === Math.round(aq.rewardBells * RR().bellsMult) + Math.round(aq.rewardBells * .10);
      // 門檻：前置任務
      const s2 = S.quests.find(x => x.id === 'q6_m_art2'); out.lockedBefore = !questOpen(s2);
      A.questDone({dataset:{id:'q6_m_art2'}}); out.lockedBlocks = s2.progress === 0 && s2.status === 'todo';
      openApp('guild'); UI.questTier = 'main'; render(); out.lockSection = [...document.querySelectorAll('.sec h2')].some(h => h.textContent.includes('即將解鎖'));
      const s1 = S.quests.find(x => x.id === 'q6_m_art1'); s1.subtasks.forEach(s => s.done = true); A.questDone({dataset:{id:s1.id}}); out.unlockedAfter = questOpen(s2);
      // 技能門檻
      const s3 = S.quests.find(x => x.id === 'q6_m_art3'); s2.status = 'done'; s2.doneCount = 1; out.skillGate = !questOpen(s3) && /Lv\.5/.test(questLockReason(s3));
      // 主線鏈：邊界之路走完
      const pre0 = S.titleParts.prefixes.find(x => x.text === '界線清楚又溫柔的'); const lockedTitle = pre0 && pre0.locked;
      ['q6_m_so1', 'q6_m_so2', 'q6_m_so3'].forEach(id => { const x = S.quests.find(y => y.id === id); x.progress = Math.max(0, (x.target || 1) - 1); A.questDone({dataset:{id}}); });
      out.chain = S.links.chainsDone.includes('ch_social') && lockedTitle && !S.titleParts.prefixes.find(x => x.text === '界線清楚又溫柔的').locked;
      // 今日共鳴：每日一牌
      openApp('tarot'); UI.tarotSeg = 'daily'; S.tarotHistory = S.tarotHistory.filter(h => !(h.spread === 'daily' && h.date === todayYMD()));
      render(); await w(700); A.drawDaily(document.querySelector('[data-a=drawDaily]')); await w(50); const res = resToday(); out.resonance = !!res && !!TAGS[res.tag];
      const rq = S.quests.find(x => x.status === 'todo' && x.tier === 'daily' && questOpen(x) && questTags(x).includes(res.tag) && !perkSum('bellsTag', questTags(x)));
      if (rq){ const b1 = S.profile.bells; A.questDone({dataset:{id:rq.id}}); out.resBells = S.profile.bells - b1 === Math.round(rq.rewardBells * RR().bellsMult) + Math.round(rq.rewardBells * RR().resonanceBells / 100); } else out.resBells = 'no quest for ' + res.tag;
      // 水晶共鳴
      A.carryCrystal({dataset:{id:S.crystals[0].id}}); out.crystal = resToday().src.startsWith('攜帶');
      // 素材掉落
      RR().tagDrop = 100; const ink0 = fragById('fr_ink').count; A.questDone({dataset:{id:'q6_l11'}}); out.drop = fragById('fr_ink').count > ink0; RR().tagDrop = 0;
      // 合成道具 → 使用 → Boss 弱點傷害加成
      fragById('fr_mint').count += 2; fragById('fr_moon').count += 1; A.craft({dataset:{id:'cr6_tea'}}); out.crafted = S.bag.it_tea >= 1;
      const before = buffVal('bossWeak'); A.useItem({dataset:{id:'it_tea'}}); out.buff = buffVal('bossWeak') === before + 50;
      const bs = targetBoss(); const hp0 = bs.hp; RR().critChance = 0; bossHit(10, '弱點：test'); out.bossBuff = hp0 - bs.hp === Math.min(hp0, Math.round(10 * (1 + (perkSum('bossWeak') + buffVal('bossWeak')) / 100) * RR().hpPerMin));
      // 毛孩照護
      const pet = S.pets[0], pb0 = S.profile.bells, pc0 = S.stats.petCares, pd0 = S.stats.petCareDays;
      A.petCare({dataset:{id:pet.id, k:pet.acts[0]}}); A.petCare({dataset:{id:pet.id, k:pet.acts[1]}});
      out.pet = S.stats.petCares === pc0 + 2 && S.stats.petCareDays === pd0 + 1 && S.profile.bells > pb0;
      A.petCare({dataset:{id:pet.id, k:pet.acts[1]}}); out.petToggle = !(S.petCare.done[pet.id] || []).includes(pet.acts[1]);
      // 存款自動打勾
      S.profile.assetBaseTWD = 4000 - txNet(); commit(); const mq = S.quests.find(x => x.id === 'q_main_01'); out.savings = mq.subtasks.filter(s => s.autoTWD && s.done).length === 3;
      // 接案交稿
      const cm0 = S.stats.commissionsDelivered || 0; S.commissions[0].stage = '已交稿'; commit(); commit(); out.commission = S.stats.commissionsDelivered === cm0 + 1;
      // 自動進度：穿梭練習
      const sh1 = S.quests.find(x => x.id === 'q6_m_sh1'); sh1.subtasks.forEach(s => s.done = true); A.questDone({dataset:{id:sh1.id}});
      const sh2 = S.quests.find(x => x.id === 'q6_m_sh2'); commit(); for (let i = 0; i < 3; i++) S.shiftingLogs.push({id:uid('sl'), at:nowISO(), method:'', minutes:5, note:''}); commit(); out.track = sh2.progress === 3;
      // 條件信件
      const mailN = S.mailbox.letters.length; S.stats.questsDone = Math.max(S.stats.questsDone, 10); commit(); commit(); out.mail = S.mailbox.letters.length === mailN + 1 && S.links.mailSent.includes('mr6_1');
      // 行事曆變任務
      UI.cal.sel = todayYMD(); const ev = S.calendarEvents.find(e => e.categoryId === 'cc_pet'); const qn = S.quests.length; UI.cal.sel = ev.date; A.evToQuest({dataset:{id:ev.id}}); const nq = S.quests[S.quests.length - 1];
      out.evQuest = S.quests.length === qn + 1 && nq.tags.includes('pets') && nq.tier === 'daily';
      // 被動：保底提前
      const man = skillById('sk_manifest'); man.level = 8; out.pity = pityOf(S.gachaMachines[0]) === S.gachaMachines[0].pityEvery - 2;
      // 奇遇條件
      const winterOnly = S.fates.find(f => f.season === 'winter'), summerOnly = S.fates.find(f => f.season === 'summer');
      out.fate = fateOk(winterOnly) === (seasonOf().id === 'winter') && fateOk(summerOnly) === (seasonOf().id === 'summer');
      return out;
    });
    Object.entries(r).forEach(([k, v]) => ok('links: ' + k, v === true, v === true ? '' : JSON.stringify(v)));
    await wait(2500); await dismiss(p);
    ok('links: no page errors', !errs.length, errs.join(' | '));
    await ctx.close();
  }

  /* 3. 新扭蛋機 */
  {
    const {ctx, p, errs} = await open(b);
    const r = await p.evaluate(async () => {
      const w = ms => new Promise(res => setTimeout(res, ms)), out = {};
      const pullAt = async (id, n = '1') => { UI.gacha = id; GACHA_BUSY = false; openApp('gacha'); A.pull({dataset:{n}}); await w(1600); document.querySelectorAll('.overlay').forEach(o => o.remove()); PRIZE_OV = null; GACHA_BUSY = false; };
      S.profile.tickets = 50; S.profile.bells = 20000;
      const f0 = S.fragments.reduce((s, f) => s + f.count, 0), b0 = Object.values(S.bag).reduce((s, n) => s + n, 0);
      await pullAt('materials'); out.materials = S.fragments.reduce((s, f) => s + f.count, 0) > f0 || Object.values(S.bag).reduce((s, n) => s + n, 0) > b0 || S.currencies.starSeals.count > 0;
      await pullAt('memory'); const h = S.gachaHistory[0]; out.memory = h.machineId === 'memory' && h.title.startsWith('回憶：');
      const oc0 = S.ocIdeas.length, sc0 = S.shiftingScripts.length; await pullAt('fantasy_box', '10'); out.fantasy = S.ocIdeas.length + S.shiftingScripts.length > oc0 + sc0;
      const t0 = statVal('titlesUnlocked'); await pullAt('cosmetic', '10'); out.cosmetic = statVal('titlesUnlocked') > t0;
      const r0 = S.redemptions.length; await pullAt('small_joys', '10'); out.joys = S.redemptions.length + S.coolingVault.length > r0;
      S.redemptions.unshift({id:uid('rd'), itemId:'', title:'x', source:'test', costBells:0, realMoneyCostTWD:999, redeemedAt:nowISO(), usedAt:''});
      const g0 = S.gachaHistory.length; await pullAt('small_joys'); out.joysBlockedOverBudget = S.gachaHistory.length === g0;
      return out;
    });
    Object.entries(r).forEach(([k, v]) => ok('gacha: ' + k, v === true, JSON.stringify(v)));
    ok('gacha: no page errors', !errs.length, errs.join(' | '));
    await ctx.close();
  }

  /* 4. 舊存檔遷移（v5.0 存檔 → v6） */
  {
    const {ctx, p} = await open(b);
    const v4 = await p.evaluate(() => {
      const d = JSON.parse(JSON.stringify(S)), C = CONTENT_V6;
      const strip = (arr, items) => { const ids = new Set(items.map(x => x.id)); return arr.filter(x => !ids.has(x.id)); };
      d.meta.schemaVersion = 4; delete d.links; delete d.bag; delete d.pets; delete d.petCare; delete d.itemDefs; delete d.questChains; delete d.mailRules; delete d.calTemplates;
      d.fragments = strip(d.fragments, C.fragments); d.lifeSkills = strip(d.lifeSkills, C.skills).map(s => { delete s.tags; delete s.perks; return s; });
      d.quests = strip(d.quests, C.quests).map(q => { delete q.chain; delete q.chainStep; delete q.after; delete q.tags; (q.subtasks || []).forEach(s => delete s.autoTWD); return q; });
      d.shopItems = strip(d.shopItems, C.shop); d.shopItems[0].title = '我改過的奶茶';
      d.gachaMachines = strip(d.gachaMachines, C.machines).map(m => { m.pool = strip(m.pool, [...C.hintAdd, ...C.rewardAdd]); delete m.short; delete m.icon; delete m.desc; return m; });
      d.craftingRecipes = strip(d.craftingRecipes, C.recipes); d.expeditions = strip(d.expeditions, C.expeditions); d.fates = strip(d.fates, C.fates); d.bosses = strip(d.bosses, C.bosses);
      d.guildBounties = strip(d.guildBounties, C.bounties); d.achievements = strip(d.achievements, C.achievements);
      d.fortuneWheel.wheels = strip(d.fortuneWheel.wheels, C.wheels); d.rules.dailyChest = strip(d.rules.dailyChest, C.chestAdd);
      d.mailbox.npcs = strip(d.mailbox.npcs, C.npcs); d.affirmationFolders = strip(d.affirmationFolders, C.affFolders);
      d.quests = d.quests.filter(q => q.id !== 'q_wk_x1');   // 使用者刪掉的任務
      return JSON.stringify(d);
    });
    await ctx.close();
    const ctx2 = await b.newContext({viewport:{width:390, height:844}, timezoneId:'Asia/Taipei'});
    await ctx2.route(/fonts\.(googleapis|gstatic)/, r => r.abort());
    await ctx2.addInitScript(s => { if (!sessionStorage.getItem('seeded')){ localStorage.setItem('lifaos.state.v1', s); sessionStorage.setItem('seeded', '1'); } }, v4);
    const p2 = await ctx2.newPage(); const errs = []; p2.on('pageerror', e => errs.push(e.message));
    await p2.goto(URL); await wait(2500);
    const m = await p2.evaluate(() => ({ver:S.meta.schemaVersion, skills:S.lifeSkills.length, perks:S.lifeSkills.every(s => (s.perks || []).length === 4), quests:S.quests.length, chain:S.quests.find(q => q.id === 'q_main_01').chain,
      auto:S.quests.find(q => q.id === 'q_main_01').subtasks.filter(s => s.autoTWD).length, machines:S.gachaMachines.length, shop0:S.shopItems[0].title, deleted:!S.quests.some(q => q.id === 'q_wk_x1'),
      pets:S.pets.length, links:!!S.links && Array.isArray(S.links.buffs), items:S.itemDefs.length, frags:S.fragments.length, ach:S.achievements.length, lock:PERSIST.lock}));
    ok('migrate: upgrades to schema ' + 5, m.ver === 5, JSON.stringify(m));
    ok('migrate: 14 skills, all with 4 perks', m.skills === 14 && m.perks);
    ok('migrate: new content added once', m.quests === 168 && m.machines === 7 && m.items === 12 && m.frags === 14 && m.ach === 123, JSON.stringify(m));
    ok('migrate: old main quest joins its chain with savings auto-ticks', m.chain === 'ch_money' && m.auto === 4);
    ok('migrate: user edits kept, deleted quest stays deleted', m.shop0 === '我改過的奶茶' && m.deleted);
    ok('migrate: pets and link state present', m.pets === 3 && m.links);
    ok('migrate: no page errors', !errs.length, errs.join(' | '));
    await ctx2.close();
  }

  /* 5. 全部頁面 360px 版面與錯誤 */
  {
    const {ctx, p, errs} = await open(b, {width:360});
    const ids = await p.evaluate(() => Object.keys(PAGES));
    const bad = [];
    for (const id of ids){
      const r = await p.evaluate(id => { openApp(id); const m = document.querySelector('#main'), pw = document.querySelector('#phone').getBoundingClientRect().right; const out = [];
        m.querySelectorAll('*').forEach(el => { const bx = el.getBoundingClientRect(); if (bx.width && bx.right > pw + 1 && !el.closest('.hscroll,.chips.scroll,.rays,.sparkles,.hero,svg,.npc-row')) out.push(el.tagName + '.' + el.className); }); return out.slice(0, 2); }, id);
      if (r.length) bad.push(id + ':' + r.join(','));
    }
    await p.evaluate(() => A.home()); await wait(500);
    const homeBad = await p.evaluate(() => { const pw = document.querySelector('#phone').getBoundingClientRect().right; return [...document.querySelectorAll('.hub-grid *, .recent-row *')].filter(el => el.getBoundingClientRect().right > pw + 1).length; });
    ok('layout 360: every page fits', !bad.length, bad.join(' | '));
    ok('layout 360: home regions fit', homeBad === 0);
    ok('layout 360: no page errors', !errs.length, errs.join(' | '));
    await ctx.close();
  }

  await b.close();
  console.log(fails ? `FAILED ${fails}` : 'ALL PASS');
  process.exit(fails ? 1 : 0);
})();
