/* =====================================================================
   系統通知（Android App 版）：每次存檔都把「現在應該存在的提醒」交給原生端對齊。
   計時器、冷靜箱解鎖、遠征歸來、每日肯定語、毛孩提醒。App 關著也會響。
   ===================================================================== */
const notifyOK = () => { try { return !!(window.LifaAndroid && typeof LifaAndroid.alarmSync === 'function'); } catch (e) { return false; } };
function notifyPrefs(){ return Object.assign({timers:true, vault:true, expedition:true, affirm:false, affirmTime:'09:00', pets:false, petsTime:'20:00'}, S.settings.notify || {}); }
function nextAtHM(hm){
  const [h, m] = String(hm || '09:00').split(':').map(n => parseInt(n, 10) || 0), d = new Date();
  d.setHours(h, m, 0, 0); if (d.getTime() <= Date.now() + 30000) d.setDate(d.getDate() + 1); return d.getTime();
}
function alarmPlan(){
  const N = notifyPrefs(), out = [], now = Date.now();
  const add = (id, at, title, body, repeat = false) => { const t = new Date(at).getTime(); if (isFinite(t) && t > now) out.push({id, at:t, title, body, repeat}); };
  if (N.timers){
    const P = S.timers.pomodoro; if (P.endAt) add('pomo', P.endAt, P.phase === 'work' ? '番茄鐘：專注時間到' : '番茄鐘：休息結束', P.phase === 'work' ? '做得很好，起來喝口水、看看遠方吧。' : '準備好了，就開始下一輪。');
    if (S.timers.starter.endAt) add('starter', S.timers.starter.endAt, '起步鐘：5 分鐘到了', '你已經開始了，這是最難的一步。想停就停。');
    S.timers.life.forEach(t => { if (t.endAt) add('life_' + t.id, t.endAt, `${t.name}：時間到`, '計時器結束了。'); });
  }
  if (N.vault) S.coolingVault.forEach(v => { if (v.status === 'cooling' && !v.notified) add('vault_' + v.id, v.unlockAt, '冷靜願望箱', `「${v.title}」冷靜期結束了。如果還想要，就去兌換吧。`); });
  if (N.expedition) S.expeditions.forEach(e => { if (e.run && e.run.state === 'away') add('exp_' + e.id, e.run.endAt, '心靈遠征', `${unitName(e.run)} 從「${e.name}」回來了，去迎接吧。`); });
  if (N.affirm){ const list = allAffirmations(); add('aff_daily', nextAtHM(N.affirmTime), 'Lifa 肯定語', list.length ? pick(list).text : '今天也已經被好好接住了。', true); }
  if (N.pets) add('pets_daily', nextAtHM(N.petsTime), '毛孩守護隊', '換新鮮的水、看看大家，摸摸毛孩們。', true);
  return out;
}
let NOTIFY_LAST = '';
function notifySync(force){
  if (!notifyOK()) return;
  const plan = alarmPlan(), key = JSON.stringify(plan.map(x => [x.id, x.at, x.repeat]));
  if (!force && key === NOTIFY_LAST) return;
  NOTIFY_LAST = key; try { LifaAndroid.alarmSync(JSON.stringify(plan)); } catch (e) {}
}
function notifyStatus(){ if (!notifyOK()) return null; return safeParse(LifaAndroid.notifyStatus()) || {}; }
(function(){ const _save = save; save = function(){ _save(); try { notifySync(false); } catch (e) {} }; })();
window.lifaResumed = () => { notifySync(true); if (curApp() === 'settings') render(); };

function notifySection(){
  if (!notifyOK()) return `<div class="sec"><h2>通知</h2></div><div class="card tight"><p class="xs muted">系統通知只在 Android App 版提供：App 關著的時候，計時器、冷靜箱和遠征也會提醒你。</p></div>`;
  const N = notifyPrefs(), st = notifyStatus() || {};
  const row = (k, label, sub) => `<div class="toggle-row"><div><div class="b sm">${label}</div>${sub ? `<div class="xs muted">${sub}</div>` : ''}</div><label class="switch"><input type="checkbox" data-ch="notifyToggle" data-k="${k}" ${N[k] ? 'checked' : ''} aria-label="${label}"><i></i></label></div>`;
  const time = (k, label) => `<label class="field mt2"><span class="lab">${label}</span><input type="time" value="${esc(N[k])}" data-ch="notifyTime" data-k="${k}"></label>`;
  return `<div class="sec"><h2>通知</h2></div>
  ${st.granted === false ? `<div class="card tight warn-card"><div class="b sm">通知目前是關閉的</div><p class="xs muted mt2">打開之後，App 關著的時候也能提醒你。</p><button class="btn sm primary mt2" data-a="notifyAsk">${ic('bell')}打開通知</button></div>` : ''}
  <div class="card tight">${row('timers', '計時器結束', '番茄鐘、起步鐘、生活計時器')}${row('vault', '冷靜箱解鎖', '冷靜期結束時提醒')}${row('expedition', '遠征歸來', 'OC 或 Tulpa 回來時提醒')}
    ${row('affirm', '每日肯定語', '每天固定時間送一句')}${N.affirm ? time('affirmTime', '肯定語時間') : ''}
    ${row('pets', '毛孩提醒', '每天提醒換水與陪伴')}${N.pets ? time('petsTime', '毛孩提醒時間') : ''}
    ${st.exact === false ? `<p class="xs muted mt2">目前沒有「精準鬧鐘」權限，提醒可能會晚幾分鐘。</p><button class="btn sm soft mt2" data-a="notifyExact">${ic('clock')}允許精準鬧鐘</button>` : ''}</div>`;
}
CH.notifyToggle = el => { S.settings.notify = Object.assign(notifyPrefs(), {[el.dataset.k]: el.checked}); commit(); };
CH.notifyTime = el => { if (!/^\d{2}:\d{2}$/.test(el.value)) return; S.settings.notify = Object.assign(notifyPrefs(), {[el.dataset.k]: el.value}); save(); toast(`提醒時間改成 ${el.value}。`); };
A.notifyAsk = () => LifaAndroid.requestNotify();
A.notifyExact = () => LifaAndroid.openExactSettings();
