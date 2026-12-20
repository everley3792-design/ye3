// 階段 0 驗收：存檔遷移、損毀救援、快照、匯入/重設、Android 橋接（模擬）、設定頁版面
const {chromium} = require('playwright');
const URL = 'file://' + require('path').resolve(__dirname, 'Lifa-OS.html');
const wait = ms => new Promise(r => setTimeout(r, ms));
let fails = 0;
const ok = (name, cond, extra = '') => { console.log((cond ? 'PASS ' : 'FAIL ') + name + (extra ? '  ' + extra : '')); if (!cond) fails++; };

async function open(b, {init, width = 390} = {}){
  const ctx = await b.newContext({viewport:{width, height:844}});
  if (init) await ctx.addInitScript(init);
  const p = await ctx.newPage(); const errs = [];
  p.on('pageerror', e => errs.push('PE ' + e.message));
  p.on('console', m => { if (m.type() === 'error' && !/ERR_TUNNEL|Failed to load|net::/.test(m.text())) errs.push('CE ' + m.text()); });
  await p.goto(URL); await wait(1500);
  return {ctx, p, errs};
}
const dismiss = p => p.evaluate(() => { while (DLG.cur && !DLG.cur.choices){ const d = DLG.cur; d.typing = false; clearTimeout(d.timer); d.res(null); dlgNext(); } document.querySelectorAll('.overlay').forEach(o => o.remove()); });

(async () => {
  const b = await chromium.launch();

  /* 1. 全新安裝 */
  {
    const {ctx, p, errs} = await open(b);
    const r = await p.evaluate(() => ({sv:SCHEMA_VERSION, backend:PERSIST.backend && PERSIST.backend.name, ready:PERSIST.ready, v:S.meta.schemaVersion, snaps:PERSIST.metas.map(m => m.reason), lock:PERSIST.lock, ls:JSON.parse(localStorage.getItem(LS_KEY)).meta.schemaVersion}));
    ok('fresh: IndexedDB backend', r.backend === 'idb', JSON.stringify(r));
    ok('fresh: current schema saved', r.v === r.sv && r.ls === r.sv && r.sv >= 3);
    ok('fresh: one daily snapshot', r.snaps.length === 1 && r.snaps[0] === 'daily');
    await p.reload(); await wait(1200);
    ok('fresh: no duplicate daily snapshot after reload', await p.evaluate(() => PERSIST.metas.filter(m => m.reason === 'daily').length === 1));
    ok('fresh: no errors', !errs.length, errs.join(' | '));
    await ctx.close();
  }

  /* 2. v1～v3 舊存檔升級（沒有冒險系統）＋使用者的自訂修改 */
  {
    const {ctx, p, errs} = await open(b);
    const seed = await p.evaluate(() => {
      const d = buildDefaultState(); d.meta.schemaVersion = 1;
      delete d.settings.voice; delete d.settings.haptics; delete d.settings.caseColor;   // v1 的設定形狀
      d.profile.bells = 4321; d.profile.nickname = '舊存檔測試';
      d.quests.push({id:'q_custom_old', title:'我自己加的任務', tier:'daily', category:'自訂', durationMin:5, rewardBells:10, rewardTickets:0, linkedOverrideId:'', status:'todo', subtasks:[], note:'', energyFit:['steady'], doneAt:''});
      const removedAch = d.achievements.shift().id;
      d.transactions.push({id:'tx_old_1', type:'expense', amount:123, category:'測試', accountId:'acc_safe', at:new Date().toISOString(), note:'舊帳', tags:[], mood:''});
      localStorage.setItem(LS_KEY, JSON.stringify(d));
      const pre = new Set(d.quests.map(q => q.id));
      return {removedAch, baseQuests:d.quests.length, rpgQuests:DEFAULT_STATE.quests.filter(q => !pre.has(q.id)).length, baseAch:d.achievements.length, rpgAch:DEFAULT_STATE.achievements.filter(a => !buildDefaultState().achievements.some(x => x.id === a.id)).length, raw:localStorage.getItem(LS_KEY).length};
    });
    await p.reload(); await wait(1500);
    const r = await p.evaluate(rm => ({
      sv:SCHEMA_VERSION, v:S.meta.schemaVersion, bells:S.profile.bells, nick:S.profile.nickname, custom:!!S.quests.find(q => q.id === 'q_custom_old'),
      quests:S.quests.length, ach:S.achievements.length, removedBack:S.achievements.some(a => a.id === rm), tx:!!S.transactions.find(t => t.id === 'tx_old_1'),
      voice:S.settings.voice, season:!!S.seasonPass, snaps:PERSIST.metas.map(m => m.reason + ':' + m.size), lsV:JSON.parse(localStorage.getItem(LS_KEY)).meta.schemaVersion
    }), seed.removedAch);
    ok('v1-3: schema upgraded to current', r.v === r.sv && r.lsV === r.sv);
    ok('v1-3: user data kept (bells, nickname, custom quest, transaction)', r.bells === 4321 && r.nick === '舊存檔測試' && r.custom && r.tx, JSON.stringify(r));
    ok('v1-3: adventure quests added once', r.quests === seed.baseQuests + seed.rpgQuests, `${r.quests} vs ${seed.baseQuests}+${seed.rpgQuests}`);
    ok('v1-3: adventure stamps added, deleted stamp not revived', r.ach === seed.baseAch + seed.rpgAch && !r.removedBack, `${r.ach} vs ${seed.baseAch}+${seed.rpgAch}`);
    ok('v1-3: missing settings filled', r.voice === true && r.season);
    ok('v1-3: pre-upgrade snapshot holds the raw original', r.snaps.some(s => s === 'upgrade:' + seed.raw), r.snaps.join(','));
    // 升級後刪掉一個冒險任務 → 重新開啟不會長回來
    const gone = await p.evaluate(() => { const q = S.quests.find(x => x.tier === 'yearly' || x.tier === 'seasonal'); S.quests = S.quests.filter(x => x !== q); save(); return q.id; });
    await p.reload(); await wait(1200);
    ok('v1-3: deleted adventure quest stays deleted', await p.evaluate(id => !S.quests.some(q => q.id === id), gone));
    ok('v1-3: no errors', !errs.length, errs.join(' | '));
    await ctx.close();
  }

  /* 3. v4 存檔（schemaVersion 1、已有冒險系統）：除了版本號，什麼都不能變 */
  {
    const {ctx, p, errs} = await open(b);
    await p.evaluate(() => {
      const d = JSON.parse(JSON.stringify(S)); d.meta.schemaVersion = 1;
      d.achievements = d.achievements.filter(a => a.id !== 'ach_boss_1'); d.profile.bells = 999; d.quests[0].status = 'done';
      localStorage.setItem('v4copy', JSON.stringify(d)); localStorage.setItem(LS_KEY, JSON.stringify(d));
    });
    await p.reload(); await wait(1500);
    const r = await p.evaluate(() => {
      const a = JSON.parse(localStorage.getItem('v4copy')), s = JSON.parse(JSON.stringify(S));
      const strip = o => { delete o.meta; return o; };
      // 啟動時的每日滾動／tick 會改動的欄位另外比
      const A1 = strip(a), B1 = strip(s);
      const diff = Object.keys(A1).filter(k => JSON.stringify(A1[k]) !== JSON.stringify(B1[k]));
      return {sv:SCHEMA_VERSION, v:S.meta.schemaVersion, boss:S.achievements.some(x => x.id === 'ach_boss_1'), diff, bells:S.profile.bells};
    });
    ok('v4: schema upgraded to current', r.v === r.sv);
    ok('v4: deleted adventure stamp not revived', !r.boss);
    ok('v4: no top-level data changed by migration', r.diff.every(k => ['quests', 'loginStamp', 'stats', 'tierState', 'mailbox', 'achievements', 'seasonPass', 'currencies', 'profile', 'chronicles', 'shopItems', 'gachaMachines', 'rules'].includes(k)) && r.bells >= 999, 'changed by boot ticks only: ' + r.diff.join(','));
    ok('v4: no errors', !errs.length, errs.join(' | '));
    await ctx.close();
  }

  /* 4. 存檔損毀：有快照可還原 */
  {
    const {ctx, p, errs} = await open(b);
    await p.evaluate(() => { S.profile.bells = 777; save(); return snapshot('manual'); });
    const broken = '{"profile":{"nickname":"x"},"quests":[{"id":';
    await p.evaluate(t => localStorage.setItem(LS_KEY, t), broken);
    await p.reload(); await wait(900);
    const r1 = await p.evaluate(() => ({lock:PERSIST.lock, ls:localStorage.getItem(LS_KEY), who:document.querySelector('.dlg .who') && document.querySelector('.dlg .who').textContent, snaps:PERSIST.metas.map(m => m.reason)}));
    ok('corrupt: original not overwritten while asking', r1.ls === broken && r1.lock, JSON.stringify(r1).slice(0, 160));
    ok('corrupt: rescue snapshot kept', r1.snaps.includes('rescue'));
    ok('corrupt: guardian dialog shown', r1.who === '存檔守護');
    // 讓對話打完字再選第一個選項（還原快照）
    await p.evaluate(() => { const d = DLG.cur; d.typing = false; clearTimeout(d.timer); dlgDone(); d.page = d.pages.length - 1; dlgPage(); d.typing = false; clearTimeout(d.timer); dlgDone(); });
    await p.click('.choices button[data-i="0"]'); await wait(800);
    const r2 = await p.evaluate(() => ({bells:S.profile.bells, lock:PERSIST.lock, ls:JSON.parse(localStorage.getItem(LS_KEY)).profile.bells}));
    ok('corrupt: restored from last good snapshot', r2.bells === 777 && !r2.lock && r2.ls === 777, JSON.stringify(r2));
    ok('corrupt: no errors', !errs.length, errs.join(' | '));
    await ctx.close();
  }

  /* 5. 存檔損毀＋沒有任何快照後端：保持上鎖，設定頁可以解鎖 */
  {
    const {ctx, p, errs} = await open(b, {init:() => { try { Object.defineProperty(window, 'indexedDB', {value:undefined}); } catch (e) {} }});
    await p.evaluate(() => localStorage.setItem(LS_KEY, 'not json at all'));
    await p.reload(); await wait(900);
    await p.evaluate(() => { const d = DLG.cur; d.typing = false; clearTimeout(d.timer); d.page = d.pages.length - 1; dlgPage(); d.typing = false; clearTimeout(d.timer); dlgDone(); });
    await p.click('.choices button[data-i="2"]'); await wait(300);   // 先保持上鎖
    await p.evaluate(() => { S.profile.bells = 5; commit(); });
    ok('no-backend: still locked, raw untouched after edits', await p.evaluate(() => PERSIST.lock && localStorage.getItem(LS_KEY) === 'not json at all'));
    await p.evaluate(() => openApp('settings')); await wait(500);
    ok('no-backend: lock card on settings', await p.evaluate(() => !!document.querySelector('.warn-card [data-a=rescueUnlock]')));
    ok('no-backend: snapshot unsupported note', await p.evaluate(() => document.querySelector('#main').textContent.includes('不支援自動快照')));
    await p.click('[data-a=rescueUnlock]'); await wait(200);
    await p.evaluate(() => { const d = DLG.cur; d.typing = false; clearTimeout(d.timer); dlgDone(); });
    await p.click('.choices button[data-i="0"]'); await wait(300);
    ok('no-backend: unlock writes current state', await p.evaluate(() => !PERSIST.lock && JSON.parse(localStorage.getItem(LS_KEY)).profile.bells === 5));
    ok('no-backend: no errors', !errs.length, errs.join(' | '));
    await ctx.close();
  }

  /* 6. 匯入 / 重設 / 還原 */
  {
    const {ctx, p, errs} = await open(b);
    const r = await p.evaluate(async () => {
      S.profile.bells = 111; save();
      const other = clone(DEFAULT_STATE); other.profile.bells = 222; other.meta.schemaVersion = 1; delete other.seasonPass;
      await importState(other);
      const afterImport = {bells:S.profile.bells, season:!!S.seasonPass, v:S.meta.schemaVersion, sv:SCHEMA_VERSION};
      const imp = PERSIST.metas.find(m => m.reason === 'import');
      await resetState();
      const afterReset = {season:!!S.seasonPass, bosses:Array.isArray(S.bosses) && S.bosses.length, pass:!!S.seasonPass};
      await restoreSnap(imp.id);
      return {afterImport, afterReset, restored:S.profile.bells, reasons:PERSIST.metas.map(m => m.reason)};
    });
    ok('import: data replaced and migrated', r.afterImport.bells === 222 && r.afterImport.season && r.afterImport.v === r.afterImport.sv, JSON.stringify(r.afterImport));
    ok('reset: demo state includes adventure systems (bug fix)', r.afterReset.season && r.afterReset.bosses > 0, JSON.stringify(r.afterReset));
    ok('restore: pre-import snapshot brings back old data', r.restored === 111);
    ok('snapshots: import, reset, restore all recorded', ['import', 'reset', 'restore'].every(x => r.reasons.includes(x)), r.reasons.join(','));
    // 修剪：手動快照只留 5 份
    const n = await p.evaluate(async () => { for (let i = 0; i < 8; i++) await snapshot('manual'); return PERSIST.metas.filter(m => !['daily', 'rescue'].includes(m.reason)).length; });
    ok('prune: event snapshots capped at 5', n === 5, String(n));
    ok('prune: backend matches memory', await p.evaluate(async () => (await PERSIST.backend.list()).length === PERSIST.metas.length));
    // 容量警示
    await p.evaluate(() => { S.profile.avatar = 'x'.repeat(2100000); save(); });
    await wait(300);
    ok('quota: 80% warning shown', await p.evaluate(() => PERSIST.warned));
    await p.evaluate(() => { S.profile.avatar = ''; save(); document.querySelectorAll('.overlay').forEach(o => o.remove()); while (DLG.cur){ const d = DLG.cur; d.typing = false; clearTimeout(d.timer); d.res(null); dlgNext(); } });
    ok('import/reset: no errors', !errs.length, errs.join(' | '));
    await ctx.close();
  }

  /* 7. Android 外殼（模擬 LifaAndroid）：原生快照＋備份資料夾 */
  {
    const init = () => {
      const snaps = {}, folder = {set:false, name:'', files:{}};
      window.__mock = {snaps, folder, saved:[]};
      window.LifaAndroid = {
        snapPut:(id, meta, data) => { snaps[id] = {meta:JSON.parse(meta), data}; return true; },
        snapGet:id => snaps[id] ? snaps[id].data : null,
        snapDel:id => { delete snaps[id]; return true; },
        snapList:() => JSON.stringify(Object.values(snaps).map(s => s.meta)),
        pickFolder:() => { folder.set = true; folder.name = 'Documents'; setTimeout(() => window.lifaFolderPicked(true, 'Documents'), 10); },
        folderInfo:() => JSON.stringify({set:folder.set, name:folder.name}),
        folderWrite:(name, text, keep) => { if (!folder.set) return false; folder.files[name] = text.length; return true; },
        folderClear:() => { folder.set = false; },
        saveFile:(name, text) => window.__mock.saved.push(name), copyText:() => {}, vibrate:() => {}
      };
    };
    const {ctx, p, errs} = await open(b, {init});
    const r1 = await p.evaluate(() => ({backend:PERSIST.backend.name, snaps:Object.keys(__mock.snaps).length, android:document.documentElement.classList.contains('in-android')}));
    ok('android: native snapshot backend', r1.backend === 'native' && r1.snaps === 1 && r1.android, JSON.stringify(r1));
    await dismiss(p); await p.evaluate(() => openApp('settings')); await wait(500);
    ok('android: folder card shown', await p.evaluate(() => !!document.querySelector('[data-a=folderPick]')));
    await p.click('[data-a=folderPick]'); await wait(400);
    const r2 = await p.evaluate(() => ({files:Object.keys(__mock.folder.files), day:S.meta.folderBackupDay, today:todayYMD(), card:document.querySelector('#main').textContent.includes('Documents')}));
    ok('android: folder backup written on pick', r2.files.length === 1 && /^lifa-os-auto-\d{8}\.json$/.test(r2.files[0]) && r2.day === r2.today && r2.card, JSON.stringify(r2));
    await p.click('[data-a=exportJSON]'); await wait(100);
    ok('android: export goes through native save dialog', await p.evaluate(() => __mock.saved.length === 1 && /^lifa-os-backup-\d{8}-\d{4}\.json$/.test(__mock.saved[0])));
    ok('android: back handler pops app', await p.evaluate(() => window.lifaBack() === true));
    ok('android: no errors', !errs.length, errs.join(' | '));
    await ctx.close();
  }

  /* 8. 設定頁版面：390 / 360，有快照與上鎖卡片 */
  for (const width of [390, 360]){
    const {ctx, p, errs} = await open(b, {width});
    await dismiss(p); await p.evaluate(async () => { await snapshot('manual'); await snapshot('import'); openApp('settings'); });
    await wait(600);
    await p.evaluate(() => { const el = [...document.querySelectorAll('.sec h2')].find(h => h.textContent === '存檔與備份'); el.scrollIntoView(); });
    await wait(300);
    const r = await p.evaluate(() => { const m = document.querySelector('#main'); const right = document.querySelector('#phone').getBoundingClientRect().right; const bad = []; m.querySelectorAll('*').forEach(e => { if (e.closest('svg')) return; const rc = e.getBoundingClientRect(); if (rc.width && rc.right > right + 1) bad.push(e.className + ':' + Math.round(rc.right)); }); return {sw:m.scrollWidth, cw:m.clientWidth, bad:bad.slice(0, 4)}; });
    ok(`layout ${width}: no overflow`, r.sw <= r.cw + 1 && !r.bad.length, r.bad.join('|'));
    await p.screenshot({path:`shots/s0_backup_${width}.png`});
    ok(`layout ${width}: no errors`, !errs.length, errs.join(' | '));
    await ctx.close();
  }

  await b.close();
  console.log(fails ? `\n${fails} FAILED` : '\nALL PASSED');
  process.exit(fails ? 1 : 0);
})();
