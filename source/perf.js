const { chromium } = require('playwright');
(async () => {
  const b = await chromium.launch(); const p = await (await b.newContext({ viewport: { width: 390, height: 844 } })).newPage();
  await p.route(/fonts\./, r => r.abort());
  await p.goto('file://' + __dirname + '/Lifa-OS.html'); await p.waitForTimeout(1500);
  await p.evaluate(() => { DLG.q = []; DLG.cur = null; const L = document.getElementById('dlg'); L.classList.remove('on'); L.innerHTML=''; });
  const run = async (label, fn) => {
    await p.evaluate(() => { window.__f = []; window.__lt = []; let last = performance.now(); const loop = t => { window.__f.push(t - last); last = t; window.__raf = requestAnimationFrame(loop); }; window.__raf = requestAnimationFrame(loop); try { new PerformanceObserver(l => l.getEntries().forEach(e => window.__lt.push(Math.round(e.duration)))).observe({entryTypes:['longtask']}); } catch(e){} });
    await fn(); await p.waitForTimeout(1200);
    const r = await p.evaluate(() => { cancelAnimationFrame(window.__raf); const f = window.__f.slice(2); f.sort((a,b)=>a-b); return {n: f.length, med: +f[Math.floor(f.length/2)].toFixed(1), p95: +f[Math.floor(f.length*.95)].toFixed(1), max: +f[f.length-1].toFixed(1), long: window.__lt}; });
    console.log(label, JSON.stringify(r));
  };
  await run('idle home 1.2s', async () => {});
  await run('open guild', async () => { await p.click('[data-p=adventure]'); });
  await run('push passport', async () => { await p.click('.me'); });
  await run('back x2', async () => { await p.click('.gbtn[data-a=back]'); await p.waitForTimeout(500); await p.click('.gbtn[data-a=back]'); });
  await run('quest done+morph', async () => { await p.evaluate(() => openApp('guild')); await p.waitForTimeout(800); await p.evaluate(() => { const q = S.quests.find(q => q.status === 'todo'); A.questDone({dataset:{id:q.id}}); }); });
  await b.close();
})();
