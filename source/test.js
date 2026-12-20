const { chromium } = require('playwright');
(async () => {
  const W = +(process.env.W || 390);
  const browser = await chromium.launch();
  const ctx = await browser.newContext({ viewport: { width: W, height: 844 }, deviceScaleFactor: 1, acceptDownloads: true });
  const page = await ctx.newPage();
  const errors = [];
  page.on('pageerror', e => errors.push('pageerror: ' + e.message));
  page.on('console', m => { if (m.type() === 'error' && !/fonts\.g/.test(m.text()) && !/ERR_/.test(m.text())) errors.push('console: ' + m.text()); });
  await page.route(/fonts\.(googleapis|gstatic)\.com/, r => r.abort());
  await page.goto('file://' + __dirname + '/Lifa-OS.html', { waitUntil: 'domcontentloaded' });
  await page.waitForTimeout(900);
  const clearDlg = () => page.evaluate(() => { DLG.q = []; if (DLG.cur){ DLG.cur.typing = false; clearTimeout(DLG.cur.timer); } DLG.cur = null; const L = document.getElementById('dlg'); L.classList.remove('on'); L.innerHTML = ''; document.getElementById('banners').innerHTML = ''; document.querySelectorAll('.overlay.itemget').forEach(o => o.remove()); });
  const settle = async () => { for (let i = 0; i < 10; i++){ const busy = await page.evaluate(() => !!(DLG.cur && !DLG.cur.choices) || document.querySelectorAll('.overlay.itemget').length > 0); if (!busy) return; await clearDlg(); await page.waitForTimeout(250); } };
  const pickChoice = async i => { await page.waitForSelector(`#dlg [data-a=dlgPick][data-i="${i}"]`, { timeout: 6000 }); await page.click(`#dlg [data-a=dlgPick][data-i="${i}"]`); await page.waitForTimeout(300); };
  const overflow = async (label) => {
    const r = await page.evaluate(() => {
      const m = document.getElementById('main'); const bad = [];
      const pw = document.getElementById('phone').getBoundingClientRect().right;
      m.querySelectorAll('*').forEach(el => { const b = el.getBoundingClientRect(); if (b.width && b.right > pw + 1 && !el.closest('.hscroll,.chips.scroll,.pager,.rays,.sparkles,.hero,.npc-row')) bad.push(el.tagName + '.' + el.className + ' ' + Math.round(b.right)); });
      return { doc: document.documentElement.scrollWidth > window.innerWidth, main: m.scrollWidth > m.clientWidth, bad: bad.slice(0, 5) };
    });
    if (r.doc || r.main || r.bad.length) console.log('OVERFLOW', label, JSON.stringify(r));
  };
  const shot = async (n, keep) => { if (!keep) await clearDlg(); await page.waitForTimeout(450); await page.screenshot({ path: `${__dirname}/shots/${n}.png` }); };
  await shot('boot_dialog', true);
  await clearDlg(); await overflow('home'); await shot('home');
  const apps = await page.evaluate(() => APPS.map(a => a.id).filter(id => id !== 'escape'));
  for (const a of apps) { await page.evaluate(a => openApp(a), a); await page.waitForTimeout(150); await overflow('app ' + a); await shot('a_' + a); }
  for (const p of ['manifestLog', 'gachaPool', 'moodHistory']) { await page.evaluate(p => { UI.stack = ['home']; UI.stack = []; push(p); }, p); await page.waitForTimeout(120); await overflow('page ' + p); }
  for (const qt of ['daily', 'weekly', 'main', 'low']) { await page.evaluate(q => { UI.questTier = q; openApp('guild'); }, qt); await overflow('quest ' + qt); }
  for (const s of ['scripts', 'anchors', 'methods', 'logs']) { await page.evaluate(s => { UI.shiftSeg = s; openApp('shifting'); }, s); await overflow('shift ' + s); }
  for (const s of ['daily', 'three', 'notes', 'ritual', 'history']) { await page.evaluate(s => { UI.tarotSeg = s; openApp('tarot'); }, s); await overflow('tarot ' + s); if (s === 'notes') await shot('tarot_notes'); }
  for (const s of ['tx', 'charts', 'comm', 'cats']) { await page.evaluate(s => { UI.wallet.seg = s; openApp('wallet'); }, s); await overflow('wallet ' + s); }
  for (const v of ['month', 'week', 'day']) { await page.evaluate(v => { UI.cal.view = v; openApp('calendar'); }, v); await overflow('cal ' + v); }

  // Generic create for every schema (skip ones that only make sense with id)
  const keys = await page.evaluate(() => Object.keys(SCHEMA).filter(k => !['manifestLog', 'gachaMachine', 'selfCare'].includes(k)));
  const res = {};
  for (const k of keys) {
    const before = await page.evaluate(k => SCHEMA[k].list(undefined).length, k);
    await page.evaluate(k => { go('home'); crud(k); }, k);
    await page.waitForTimeout(450);
    await page.evaluate(() => {
      const f = document.querySelector('.sheet-wrap:last-child form'); if (!f) return;
      f.querySelectorAll('input[type=text], textarea').forEach(i => { if (!i.value) i.value = '測試 ' + i.name; });
      f.querySelectorAll('input[type=number]').forEach(i => { if (!i.value || i.value === '0') i.value = '5'; });
      const mx = f.querySelector('input[name=max]'); if (mx) mx.value = '100';
      const mn = f.querySelector('input[name=min]'); if (mn) mn.value = '0';
      const dp = f.querySelector('input[name=depositTWD]'); if (dp) dp.value = '1';
      f.requestSubmit();
    });
    await page.waitForTimeout(420);
    res[k] = `${before}->${await page.evaluate(k => SCHEMA[k].list(undefined).length, k)}`;
    await page.evaluate(() => { while (SHEETS.length) closeSheet(); }); await clearDlg();
    await page.waitForTimeout(250);
  }
  console.log('CREATE', JSON.stringify(res));
  // Edit + delete a quest through UI (delete confirmation is now a dialogue choice)
  await page.evaluate(() => { UI.questTier = 'low'; openApp('guild'); });
  await settle(); await page.click('[data-a=crud][data-s=quest][data-id=q_low_02]'); await page.waitForTimeout(450);
  await page.fill('.sheet form input[name=title]', '喝兩口水（已編輯）'); await settle(); await page.click('.sheet form button[type=submit]'); await page.waitForTimeout(450);
  console.log('edited', await page.evaluate(() => S.quests.find(q => q.id === 'q_low_02').title));
  await clearDlg();
  await settle(); await page.click('[data-a=crud][data-s=quest][data-id=q_low_03]'); await page.waitForTimeout(450);
  await page.click('.sheet [data-role=del]'); await shot('confirm_dialog', true); await pickChoice(0); await page.waitForTimeout(300);
  console.log('deleted', await page.evaluate(() => !S.quests.some(q => q.id === 'q_low_03')));
  const b0 = await page.evaluate(() => S.profile.bells);
  await settle(); await page.click('[data-a=questDone][data-id=q_low_01]'); await page.waitForTimeout(500);
  console.log('bells', b0, '->', await page.evaluate(() => S.profile.bells));
  await page.waitForTimeout(1600); await shot('after_quest', true); await clearDlg(); await page.evaluate(() => document.querySelectorAll('.overlay').forEach(o => o.remove()));
  // Override ritual
  await page.evaluate(() => { UI.domain = 'all'; openApp('override'); });
  await settle(); await page.click('[data-a=overrideNow][data-id=ro_home_ac_01]'); await page.waitForTimeout(1300); await shot('ritual');
  await page.click('[data-a=closeRitual]', {force:true}).catch(()=>{}); await page.waitForTimeout(1600); await clearDlg(); await page.evaluate(() => document.querySelectorAll('.overlay').forEach(o => o.remove()));
  // gacha
  await page.evaluate(() => openApp('gacha'));
  await settle(); await page.click('[data-a=pull][data-n="1"]'); await page.waitForTimeout(2600); await shot('gacha_itemget', true);
  await page.click('#dlg .dlg'); await page.waitForTimeout(300); await page.click('#dlg .dlg').catch(() => {}); await page.waitForTimeout(600); await clearDlg();
  await page.evaluate(() => { S.profile.tickets = 20; render(); });
  await page.waitForTimeout(900); await clearDlg();
  await settle(); await page.click('[data-a=pull][data-n="10"]'); await page.waitForTimeout(2300); await shot('gacha_ten');
  await page.click('[data-a=closePrize]'); await page.waitForTimeout(400);
  console.log('gacha hist', await page.evaluate(() => S.gachaHistory.length));
  // shop + pockets
  await page.evaluate(() => { S.profile.bells = 6000; openApp('shop'); });
  await settle(); await page.click('[data-a=buy][data-id=shop_soda_01]'); await page.waitForTimeout(1500); await shot('shop_itemget', true); await clearDlg();
  await page.evaluate(() => { document.querySelectorAll('.overlay').forEach(o => o.remove()); });
  await settle(); await page.click('[data-a=buy][data-id=shop_ramen_01]'); await page.waitForTimeout(300); await clearDlg();
  console.log('vault', await page.evaluate(() => S.coolingVault.length), 'redemptions', await page.evaluate(() => S.redemptions.length));
  await page.evaluate(() => openApp('pockets')); await shot('pockets');
  await settle(); await page.click('.pockets [data-a=useTicket]'); await shot('pocket_use', true);
  await pickChoice(0); console.log('used', await page.evaluate(() => S.redemptions.filter(r => r.usedAt).length));
  // tool ring
  await clearDlg(); await page.evaluate(() => go('home'));
  await settle(); await page.click('[data-a=ring]'); await page.waitForTimeout(500); await shot('ring', true);
  await page.click('.ri[data-i="1"]'); await page.waitForTimeout(800);
  console.log('starter running', await page.evaluate(() => !!S.timers.starter.endAt && curApp()));
  // keyboard spatial nav
  await clearDlg(); await page.evaluate(() => go('home')); await page.waitForTimeout(300);
  await page.keyboard.press('ArrowDown'); await page.waitForTimeout(250); await page.keyboard.press('ArrowRight'); await page.waitForTimeout(300);
  const focused = await page.evaluate(() => document.activeElement && (document.activeElement.dataset.p || document.activeElement.className));
  await shot('keyboard_focus', true);
  await page.keyboard.press('Enter'); await page.waitForTimeout(500);
  console.log('keyboard focused', focused, '->', await page.evaluate(() => curApp()));
  await page.keyboard.press('Escape'); await page.waitForTimeout(400);
  console.log('after B', await page.evaluate(() => curApp()));
  // escape with iris
  await page.evaluate(() => openEscape()); await page.waitForTimeout(2600); await shot('escape', true);
  await page.evaluate(() => closeEscape()); await page.waitForTimeout(1400);
  // sanctuary pin
  await page.evaluate(() => { S.settings.pinEnabled = true; UI.pinOk = false; openApp('sanctuary'); });
  for (const k of ['0', '0', '0', '0']) await page.click(`.pin-pad [data-k="${k}"]`);
  await page.waitForTimeout(300); await overflow('sanctuary'); await shot('sanctuary');
  // export / persistence / import
  await page.evaluate(() => openApp('settings'));
  const [dl] = await Promise.all([page.waitForEvent('download'), page.click('[data-a=exportJSON]')]);
  const p = await dl.path(); const json = JSON.parse(require('fs').readFileSync(p, 'utf8'));
  console.log('export ok', !!json.profile);
  for (const th of ['dusk', 'calm']) { await page.evaluate(t => { S.settings.theme = t; go('home'); }, th); await shot('theme_' + th); }
  await page.evaluate(() => { S.settings.theme = 'morning'; save(); });
  const snap = () => page.evaluate(() => JSON.stringify({b:S.profile.bells, q:S.quests.length, gh:S.gachaHistory.length, ml:S.manifestLogs.length, rd:S.redemptions.length}));
  const s1 = await snap(); await page.reload({ waitUntil: 'domcontentloaded' }); await page.waitForTimeout(700); const s2 = await snap();
  console.log('persist', s1 === s2, s1);
  await clearDlg(); await page.evaluate(() => openApp('settings'));
  await page.setInputFiles('input[data-ch=importJSON]', p); await pickChoice(0);
  console.log('import bells', await page.evaluate(() => S.profile.bells), json.profile.bells);
  console.log('ERRORS', errors.length ? errors.join('\n') : 'none');
  await browser.close();
})();
