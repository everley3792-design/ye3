// 階段 2～6 驗收：島嶼導覽、App 說明、去個資匯出、清空紀錄、系統深度、v4 遷移、白噪音、字級、
// 低刺激模式、Android 通知（模擬橋接）、無障礙名稱、全頁面版面
const {chromium} = require('playwright');
const path = require('path'), fs = require('fs');
const URL = 'file://' + path.resolve(__dirname, 'Lifa-OS.html');
fs.mkdirSync(path.join(__dirname, 'shots'), {recursive:true});
const wait = ms => new Promise(r => setTimeout(r, ms));
let fails = 0;
const ok = (n, c, x = '') => { console.log((c ? 'PASS ' : 'FAIL ') + n + (x ? '  ' + x : '')); if (!c) fails++; };
const dismiss = p => p.evaluate(() => { while (DLG.cur && !DLG.cur.choices){ const d = DLG.cur; d.typing = false; clearTimeout(d.timer); d.res(null); dlgNext(); } document.querySelectorAll('.overlay,.sheet').forEach(o => o.remove()); });
async function open(b, {width = 390, init} = {}){
  const ctx = await b.newContext({viewport:{width, height:844}, timezoneId:'Asia/Taipei'});
  if (init) await ctx.addInitScript(init);
  const p = await ctx.newPage(); const errs = [];
  p.on('pageerror', e => errs.push(e.message));
  await p.goto(URL); await wait(1500); await dismiss(p);
  return {ctx, p, errs};
}
(async () => {
  const b = await chromium.launch({args:['--autoplay-policy=no-user-gesture-required']});

  /* 階段 2：島嶼導覽、App 說明、分享匯出、清空紀錄 */
  {
    const {ctx, p, errs} = await open(b);
    ok('guide: card on home for new install', await p.evaluate(() => !!document.querySelector('.guide-card') && S.guide.active && !!S.guide.base));
    const steps = await p.evaluate(async () => {
      const out = [], w = ms => new Promise(r => setTimeout(r, ms));
      const q = S.quests.find(x => x.tier === 'low' && x.status === 'todo'); A.questDone({dataset:{id:q.id}}); out.push(S.guide.step);
      await w(50); A.chestOpen(); A.chestPick({dataset:{i:'0'}}); out.push(S.guide.step);
      UI.gacha = 'universe_hint'; GACHA_BUSY = false; A.pull({dataset:{n:'1'}}); commit(); out.push(S.guide.step);
      const o = S.realityOverrides[0]; doOverride(o, o.affirmation, o.targetValue); commit(); out.push(S.guide.step);
      openApp('pass'); out.push(S.guide.step);
      return {out, done:S.guide.done, title:S.titleParts.prefixes.some(x => x.text === '初來乍到的' && !x.locked)};
    });
    ok('guide: five steps advance in order and finish with rewards', steps.out.join() === '1,2,3,4,5' && steps.done && steps.title, JSON.stringify(steps));
    await wait(2300); await dismiss(p);
    await p.evaluate(() => openApp('boss')); await wait(500);
    ok('hint: one-line intro on first visit', await p.evaluate(() => !!document.querySelector('.hint-card')));
    await p.click('[data-a=hintOk]'); await wait(300);
    ok('hint: dismissed for good', await p.evaluate(() => { openApp('boss'); return !document.querySelector('.hint-card'); }));
    const red = await p.evaluate(() => { const d = redactedState(); return {nick:d.profile.nickname, diary:d.privateDiary.length, mood:d.moodLogs.length, tx:d.transactions.length, quests:d.quests.length, shop:d.shopItems.length, pin:d.settings.pin}; });
    ok('share export: private records removed, templates kept', red.nick === '旅人' && !red.diary && !red.mood && !red.tx && red.quests > 20 && red.shop > 10 && red.pin === '0000', JSON.stringify(red));
    await p.evaluate(() => clearRecords()); await wait(900); await dismiss(p);
    const cl = await p.evaluate(() => ({nick:S.profile.nickname, bells:S.profile.bells, tx:S.transactions.length, done:S.quests.filter(q => q.status === 'done').length, guide:S.guide.active && !!S.guide.base, snap:PERSIST.metas.some(m => m.reason === 'reset')}));
    ok('clear records: fresh start keeps name, snapshot taken, guide restarts', cl.nick === 'Everley' && cl.bells === 500 && !cl.tx && !cl.done && cl.guide && cl.snap, JSON.stringify(cl));
    ok('stage 2: no page errors', !errs.length, errs.slice(0, 3).join(' | '));
    await ctx.close();
  }

  /* 階段 3：系統深度與 v4 遷移 */
  {
    const {ctx, p, errs} = await open(b, {width:360});
    for (const id of ['tarot', 'crystals', 'oc', 'shifting', 'telekinesis', 'tulpa'])
      ok(`dex card on ${id}`, await p.evaluate(i => { openApp(i); return !!document.querySelector('#main .dex-card'); }, id));
    const r = await p.evaluate(() => {
      const o = {};
      S.tarotDex = []; for (let i = 0; i < 1200; i++) drawCard(); o.dex = S.tarotDex.filter(n => n < 22).length; o.all = S.tarotDex.length; checkAchievements(); o.tarotStamp = S.achievements.some(a => a.id === 'ach_dex_tarot11' && a.unlockedAt);
      const b = targetBoss(); const hp0 = b.hp; const q = S.quests.find(x => x.category === '畫畫' && x.status === 'todo' && ['low', 'daily', 'weekly'].includes(x.tier)); A.questDone({dataset:{id:q.id}}); o.weak = hp0 - b.hp;
      const q2 = S.quests.find(x => x.category === '毛孩' && x.status === 'todo'); const hp1 = b.hp; A.questDone({dataset:{id:q2.id}}); o.notWeak = hp1 - b.hp;
      b.hp = Math.floor(b.hpMax / 2) + 2; b.phase2 = false; onFocus(5, 'test'); o.phase2 = b.phase2;
      const rc = S.craftingRecipes.find(x => x.id === 'cr_scrollfix'); rc.inputs.forEach(i => grantFragment(i.fragmentId, i.qty)); const s0 = fragById('fr_scroll').count; A.craft({dataset:{id:rc.id}}); o.frag = fragById('fr_scroll').count - s0;
      S.timers.forcing = S.timers.forcing || {}; S.timers.forcing.startAt = new Date(Date.now() - 6 * 60000).toISOString(); S.timers.forcing.tulpaId = S.tulpas[0].id; const t0 = S.stats.tulpaSessions; A.forceStop(); o.tulpa = S.stats.tulpaSessions - t0;
      return o;
    });
    ok('tarot dex fills all 22 majors (78 in total) and stamps unlock', r.dex === 22 && r.all === 78 && r.tarotStamp, JSON.stringify(r));
    ok('boss: weak-category quest deals damage, others do not', r.weak >= 3 && r.notWeak === 0);
    ok('boss: phase two at half HP', r.phase2 === true);
    ok('craft: fragment recipe outputs a fragment', r.frag === 1);
    ok('tulpa: a session counts', r.tulpa === 1);
    await wait(2500); await dismiss(p);
    await p.evaluate(() => {
      const d = JSON.parse(JSON.stringify(S)); d.meta.schemaVersion = 3; delete d.guide; delete d.tarotDex;
      d.craftingRecipes = d.craftingRecipes.slice(0, 7); d.expeditions = d.expeditions.slice(0, 3); d.fates = d.fates.slice(0, 8);
      d.quests = d.quests.filter(q => !['q_se_06', 'q_se_07', 'q_se_08', 'q_se_09'].includes(q.id)); d.achievements = d.achievements.filter(a => !a.id.startsWith('ach_dex'));
      d.bosses.forEach(b => { delete b.weak; delete b.phaseLine; }); d.bosses[1].weak = '自訂'; d.fortuneWheel.wheels[0].items[1] = '飯糰＋味噌湯';
      d.tarotHistory = [{id:'x', spread:'daily', date:'2026-12-01', cards:[{n:3, rev:false}, {n:7, rev:true}], at:new Date().toISOString()}];
      localStorage.setItem(LS_KEY, JSON.stringify(d));
    });
    await p.reload(); await wait(1500);
    const m = await p.evaluate(() => ({v:S.meta.schemaVersion, sv:SCHEMA_VERSION, rec:S.craftingRecipes.length, exp:S.expeditions.length, fates:S.fates.length, ach:S.achievements.filter(a => a.id.startsWith('ach_dex')).length, w0:S.bosses[0].weak, w1:S.bosses[1].weak, wheel:S.fortuneWheel.wheels[0].items[1], dex:S.tarotDex.join(), guide:S.guide.active}));
    ok('migrate v4: new content added once, custom boss weakness kept', m.v === m.sv && m.rec === 40 && m.exp === 16 && m.fates === 60 && m.ach === 8 && m.w0 && m.w1 === '自訂', JSON.stringify(m));
    ok('migrate v4: miso swapped out, tarot dex rebuilt from history, no guide nag', m.wheel === '飯糰＋玉米濃湯' && m.dex === '3,7' && m.guide === false);
    ok('stage 3: no page errors', !errs.length, errs.slice(0, 3).join(' | '));
    await ctx.close();
  }

  /* 階段 4：白噪音、低刺激、字級 */
  {
    const {ctx, p, errs} = await open(b, {width:360});
    const amb = await p.evaluate(async () => { const out = []; for (const k of ['rain', 'wind', 'stream', 'forest', 'fire', 'brown']){ startAmbient(k); await new Promise(r => setTimeout(r, 250)); out.push(AU.ambKind === k); stopAmbient(); } return out.every(Boolean) && !AU.amb; });
    ok('ambient: six soundscapes start and stop', amb);
    await p.evaluate(() => { S.settings.theme = 'calm'; render(true); }); await wait(1500);
    for (const id of ['home', 'boss', 'gacha', 'pass']){
      if (id !== 'home') await p.evaluate(i => openApp(i), id); await wait(1000);
      ok(`calm: no running animations on ${id}`, await p.evaluate(() => document.getAnimations().filter(a => a.playState === 'running').length === 0));
    }
    await p.evaluate(() => { S.settings.theme = 'morning'; S.settings.fontScale = 'xl'; render(true); });
    const ids = await p.evaluate(() => ['home', ...Object.keys(PAGES)]);
    const over = [];
    for (const id of ids){
      const o = await p.evaluate(id => { document.querySelectorAll('.overlay,.sheet').forEach(x => x.remove()); UI.stack = id === 'home' ? [] : [id]; render(true); const m = document.querySelector('#main'); return m.scrollWidth > m.clientWidth + 1; }, id);
      if (o) over.push(id);
    }
    ok(`font size XL at 360px: all ${ids.length} pages fit`, !over.length, over.join(','));
    ok('stage 4: no page errors', !errs.length, errs.slice(0, 3).join(' | '));
    await ctx.close();
  }

  /* 階段 5：Android 通知（模擬橋接） */
  {
    const init = () => {
      const snaps = {}; window.__sync = []; window.__st = {granted:false, exact:false};
      window.LifaAndroid = {snapPut:(i, m, d) => { snaps[i] = {meta:JSON.parse(m), d}; return true; }, snapGet:i => snaps[i] && snaps[i].d, snapDel:i => { delete snaps[i]; return true; }, snapList:() => JSON.stringify(Object.values(snaps).map(s => s.meta)),
        folderInfo:() => '{"set":false}', folderWrite:() => false, folderClear:() => {}, pickFolder:() => {}, saveFile:() => {}, copyText:() => {}, vibrate:() => {},
        alarmSync:j => window.__sync.push(JSON.parse(j)), notifyStatus:() => JSON.stringify(window.__st), requestNotify:() => { window.__st.granted = true; setTimeout(() => window.lifaResumed(), 10); }, openExactSettings:() => {}};
    };
    const {ctx, p, errs} = await open(b, {init, width:360});
    const r = await p.evaluate(() => {
      const o = {}, last = () => window.__sync[window.__sync.length - 1] || [];
      A.startStarter(); o.starter = last().some(x => x.id === 'starter');
      S.timers.life[0].endAt = new Date(Date.now() + 15 * 60000).toISOString(); save(); o.life = last().some(x => x.id === 'life_' + S.timers.life[0].id);
      const n0 = window.__sync.length; save(); o.dedupe = window.__sync.length === n0;
      S.settings.notify = {affirm:true, affirmTime:'09:00', pets:true, petsTime:'20:00'}; save();
      const a = last().find(x => x.id === 'aff_daily'); o.daily = !!a && a.repeat && new Date(a.at).getHours() === 9 && last().some(x => x.id === 'pets_daily');
      S.timers.starter.endAt = null; save(); o.cancel = !last().some(x => x.id === 'starter');
      return o;
    });
    ok('notify: timers scheduled, duplicates skipped, stopped timers cancelled', r.starter && r.life && r.dedupe && r.cancel, JSON.stringify(r));
    ok('notify: daily reminders repeat at the chosen time', r.daily);
    await p.evaluate(() => openApp('settings')); await wait(500);
    ok('notify: permission card when notifications are off', await p.evaluate(() => !!document.querySelector('[data-a=notifyAsk]')));
    await p.click('[data-a=notifyAsk]'); await wait(400);
    ok('notify: card goes away after permission granted', await p.evaluate(() => !document.querySelector('[data-a=notifyAsk]')));
    ok('stage 5: no page errors', !errs.length, errs.slice(0, 3).join(' | '));
    await ctx.close();
  }

  /* 階段 6：無障礙名稱、對比、全頁面 390px */
  {
    const {ctx, p, errs} = await open(b);
    const ids = await p.evaluate(() => ['home', ...Object.keys(PAGES)]);
    const miss = {}, over = [];
    for (const id of ids){
      const r = await p.evaluate(id => {
        document.querySelectorAll('.overlay,.sheet').forEach(x => x.remove()); UI.stack = id === 'home' ? [] : [id]; render(true);
        const nm = e => (e.getAttribute('aria-label') || e.getAttribute('title') || e.textContent || '').trim() || (e.labels && e.labels.length ? 'l' : '') || (e.closest('label') && e.closest('label').textContent.trim()) || e.getAttribute('placeholder') || '';
        const els = [...document.querySelectorAll('#main button, #main a, #main input, #main select, #main textarea, #topbar button, #nav button')].filter(e => e.offsetParent !== null && !nm(e));
        const m = document.querySelector('#main');
        return {miss:els.map(e => e.tagName + '[' + (e.dataset.a || e.dataset.ch || '') + ']'), over:m.scrollWidth > m.clientWidth + 1};
      }, id);
      if (r.miss.length) miss[id] = [...new Set(r.miss)]; if (r.over) over.push(id);
    }
    ok(`a11y: every control on ${ids.length} pages has a name`, !Object.keys(miss).length, JSON.stringify(miss));
    ok(`layout 390px: all ${ids.length} pages fit`, !over.length, over.join(','));
    const cr = await p.evaluate(() => {
      const L = h => { const c = document.createElement('canvas').getContext('2d'); c.fillStyle = h; const x = c.fillStyle; const v = [1, 3, 5].map(i => parseInt(x.slice(i, i + 2), 16) / 255).map(v => v <= .03928 ? v / 12.92 : Math.pow((v + .055) / 1.055, 2.4)); return .2126 * v[0] + .7152 * v[1] + .0722 * v[2]; };
      const ratio = (a, b) => { const x = L(a), y = L(b); return (Math.max(x, y) + .05) / (Math.min(x, y) + .05); };
      let worst = 99;
      for (const th of ['morning', 'dusk', 'calm']){ document.documentElement.dataset.theme = th; const cs = getComputedStyle(document.documentElement), t = k => cs.getPropertyValue(k).trim();
        for (const fg of ['--c-ink', '--c-ink-2', '--c-ink-3']) for (const bg of ['--c-surface', '--c-paper', '--c-note']) worst = Math.min(worst, ratio(t(fg), t(bg))); }
      document.documentElement.dataset.theme = S.settings.theme; return +worst.toFixed(2);
    });
    ok('a11y: text tokens meet WCAG AA 4.5:1 in all three themes', cr >= 4.5, 'worst ' + cr);
    ok('stage 6: no page errors', !errs.length, errs.slice(0, 3).join(' | '));
    await ctx.close();
  }

  await b.close();
  console.log(fails ? `\n${fails} FAILED` : '\nALL PASSED'); process.exit(fails ? 1 : 0);
})();
