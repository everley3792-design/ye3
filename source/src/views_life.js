/* =====================================================================
   Affirmations · Calendar · Wallet & Ledger
   ===================================================================== */

/* ---------------- Affirmations push engine ---------------- */
PAGES.affirm = {title:'肯定語推送中心', icon:'bubble', tb:'color-mix(in srgb,var(--c-star) 45%,var(--c-surface))', tc:'var(--c-star-ink)', render:() => {
  UI.unreadAff = 0;
  const c = S.affirmationConfig;
  const folders = S.affirmationFolders;
  let items = UI.affFolder === 'all' ? allAffirmations() : (folders.find(f => f.id === UI.affFolder)?.items || []).map(i => ({...i, folderId: UI.affFolder}));
  if (UI.affFav) items = items.filter(i => i.fav);
  const curF = folders.find(f => f.id === UI.affFolder);
  const perm = 'Notification' in window ? Notification.permission : 'unsupported';
  return `<div class="card note">
    <div class="toggle-row"><div><div class="b">頁面內定時推送</div><div class="xs muted">${c.enabled ? `每 ${c.intervalMin} 分鐘一則 · ${c.lastPushAt ? '上次 ' + rel(c.lastPushAt) : '等待第一則'}` : '開啟後，App 開著時會定時跳出暗示泡泡'}</div></div><label class="switch"><input type="checkbox" data-ch="affEnable" ${c.enabled ? 'checked' : ''} aria-label="定時推送"><i></i></label></div>
    <div class="btn-row mt3"><button class="btn star" data-a="affTest">${ic('bell')}立即試看推送</button><button class="btn" data-a="affConfig">${ic('sliders')}排程設定</button></div>
    <div class="toggle-row mt2"><div><div class="b sm">瀏覽器通知</div><div class="xs muted">${perm === 'unsupported' ? '這個瀏覽器不支援，會改用站內泡泡' : perm === 'denied' ? '已被封鎖，會優雅地改用站內泡泡' : perm === 'granted' ? '已授權' : '需要授權一次'}</div></div><label class="switch"><input type="checkbox" data-ch="affBrowser" ${c.browserNotify ? 'checked' : ''} aria-label="瀏覽器通知"><i></i></label></div>
  </div>
  <div class="chips scroll mt3">
    <button class="chip ${UI.affFolder === 'all' ? 'on' : ''}" data-a="affFolder" data-k="all">${ic('folder')}全部</button>
    ${folders.map(f => `<button class="chip ${UI.affFolder === f.id ? 'on' : ''}" data-a="affFolder" data-k="${f.id}"><i class="cdot" style="--cc:${safeColor(f.color)}"></i>${esc(f.name)}<span class="cnt tnum">${f.items.length}</span></button>`).join('')}
    <button class="chip" data-a="crud" data-s="affFolder">${ic('plus')}資料夾</button>
  </div>
  <div class="row between mt2"><button class="chip ${UI.affFav ? 'on' : ''}" data-a="affFav">${ic('heart')}只看收藏</button>${curF ? `<button class="btn sm ghost" data-a="crud" data-s="affFolder" data-id="${curF.id}">${ic('edit')}編輯資料夾</button>` : ''}</div>
  <div class="list mt3">${items.map(i => `<div class="li"><button class="btn icon sm ghost" data-a="affFavToggle" data-id="${i.id}" data-fid="${i.folderId}" aria-label="${i.fav ? '取消收藏' : '收藏'}" style="color:${i.fav ? 'var(--c-sakura-ink)' : 'var(--c-ink-3)'}">${i.fav ? '<svg viewBox="0 0 24 24" fill="currentColor" stroke="currentColor" stroke-width="2" stroke-linejoin="round" aria-hidden="true">' + ICONS.heart + '</svg>' : ic('heart')}</button><span class="grow"><span class="t wrap" style="display:block;font-size:14px">${esc(i.text)}</span>${UI.affFolder === 'all' ? `<span class="s">${esc(i.folder)}</span>` : ''}</span><button class="btn icon sm ghost" data-a="crud" data-s="affirmation" data-id="${i.id}" data-pid="${i.folderId}" aria-label="編輯">${ic('edit')}</button></div>`).join('') || `<div class="empty">${ic('bubble')}這裡還沒有肯定語。</div>`}</div>
  ${folders.length ? `<button class="add-tile" data-a="crud" data-s="affirmation" data-pid="${curF ? curF.id : folders[0].id}">${ic('plus')}新增肯定語${curF ? '到「' + esc(curF.name) + '」' : ''}</button>` : ''}
  <p class="xs faint center mt3">已接收 ${S.stats.affReceived} 則暗示</p>`;
}};
A.affFolder = el => { UI.affFolder = el.dataset.k; render(); };
A.affFav = () => { UI.affFav = !UI.affFav; render(); };
A.affFavToggle = el => { const f = S.affirmationFolders.find(x => x.id === el.dataset.fid); const i = f && f.items.find(x => x.id === el.dataset.id); if (i){ i.fav = !i.fav; sfx('pop'); commit(); } };
CH.affEnable = el => { const c = S.affirmationConfig; c.enabled = el.checked; if (el.checked) c.lastPushAt = nowISO(); commit(); toast(el.checked ? `好的，每 ${c.intervalMin} 分鐘我會輕輕提醒你一次。` : '定時推送暫停了。'); };
CH.affBrowser = async el => {
  const c = S.affirmationConfig;
  if (el.checked){
    if (!('Notification' in window)){ el.checked = false; c.browserNotify = false; save(); return toast('這個瀏覽器不支援系統通知，會改用站內泡泡。'); }
    try { const p = Notification.permission === 'default' ? await Notification.requestPermission() : Notification.permission;
      if (p !== 'granted'){ el.checked = false; c.browserNotify = false; save(); render(); return toast('沒有拿到通知權限，沒關係，會用站內泡泡陪你。'); } }
    catch (e){ el.checked = false; c.browserNotify = false; save(); return toast('通知權限無法取得，改用站內泡泡。'); }
  }
  c.browserNotify = el.checked; commit();
};
A.affConfig = () => {
  const c = S.affirmationConfig;
  openForm({title:'推送排程設定', icon:'bell', value:{...c, interval: [10, 30, 60, 120].includes(c.intervalMin) ? String(c.intervalMin) : 'custom', custom: c.intervalMin},
    fields:[{k:'interval', label:'推送間隔', type:'pick', options:[{v:'10', l:'10 分鐘'}, {v:'30', l:'30 分鐘'}, {v:'60', l:'1 小時'}, {v:'120', l:'2 小時'}, {v:'custom', l:'自訂'}]},
      {k:'custom', label:'自訂分鐘（選「自訂」時使用）', type:'number', min:1, step:1},
      {k:'wakeStart', label:'清醒推送開始', type:'time'}, {k:'wakeEnd', label:'清醒推送結束', type:'time'},
      {k:'dndEnabled', label:'啟用勿擾時段', type:'toggle'}, {k:'dndStart', label:'勿擾開始', type:'time'}, {k:'dndEnd', label:'勿擾結束', type:'time'},
      {k:'order', label:'輪播方式', type:'pick', options:[{v:'random', l:'隨機'}, {v:'seq', l:'依序'}]},
      {k:'folderIds', label:'推送哪些資料夾（不選＝全部）', type:'chips', options:() => S.affirmationFolders.map(f => ({v:f.id, l:f.name, c:f.color}))},
      {k:'rewardBells', label:'每則接收獎勵鈴錢', type:'number', min:0, step:5}],
    onSave:v => { const iv = v.interval === 'custom' ? Math.max(1, Math.round(v.custom)) : +v.interval; Object.assign(c, {intervalMin: iv, wakeStart: v.wakeStart || '08:00', wakeEnd: v.wakeEnd || '23:00', dndEnabled: v.dndEnabled, dndStart: v.dndStart, dndEnd: v.dndEnd, order: v.order, folderIds: v.folderIds, rewardBells: v.rewardBells}); commit(); }});
};
function inWindow(now, a, b){ if (!a || !b) return true; const m = now.getHours() * 60 + now.getMinutes(); const [ah, am] = a.split(':').map(Number), [bh, bm] = b.split(':').map(Number); const s = ah * 60 + am, e = bh * 60 + bm; return s <= e ? (m >= s && m < e) : (m >= s || m < e); }
function nextAffirmation(){
  const c = S.affirmationConfig;
  let pool = S.affirmationFolders.filter(f => !c.folderIds.length || c.folderIds.includes(f.id)).flatMap(f => f.items);
  if (!pool.length) pool = allAffirmations(); if (!pool.length) return '我已經被好好地接住了。';
  if (c.order === 'seq'){ c.seqIndex = (c.seqIndex || 0) % pool.length; const t = pool[c.seqIndex].text; c.seqIndex++; return t; }
  return pick(pool).text;
}
function pushAffirmation(){
  const c = S.affirmationConfig, text = nextAffirmation(); c.lastPushAt = nowISO(); UI.unreadAff++; save(); sfx('soft');
  if (c.browserNotify && 'Notification' in window && Notification.permission === 'granted'){ try { new Notification('Lifa OS · 宇宙暗示', {body: text, tag:'lifa-aff'}); } catch (e) {} }
  nook({who:'宇宙暗示', text, actions:[{label:`已接收暗示 +${c.rewardBells}`, cls:'star', fn:() => { S.stats.affReceived++; UI.unreadAff = Math.max(0, UI.unreadAff - 1); award(c.rewardBells, 0); commit(); }}], timeout: 20000});
  if (UI.tab === 'home' && !UI.stack.length) render();
}
A.affTest = () => pushAffirmation();
function affTick(){
  const c = S.affirmationConfig; if (!c.enabled) return; const now = new Date();
  if (!inWindow(now, c.wakeStart, c.wakeEnd)) return; if (c.dndEnabled && inWindow(now, c.dndStart, c.dndEnd)) return;
  const last = c.lastPushAt ? new Date(c.lastPushAt).getTime() : 0;
  if (Date.now() - last >= c.intervalMin * 60000) pushAffirmation();
}
SCHEMA.affFolder = {name:'肯定語資料夾', prefix:'af', icon:'folder', list:() => S.affirmationFolders, defaults:() => ({name:'', color:'#FFF563', items:[]}),
  fields:() => [{k:'name', label:'資料夾名稱', required:true}, {k:'color', label:'顏色', type:'color'}],
  onCreated:n => { UI.affFolder = n.id; }, onDeleted:() => { UI.affFolder = 'all'; }, note:'刪除資料夾會一起刪除裡面的肯定語。'};
SCHEMA.affirmation = {name:'肯定語', prefix:'a', icon:'bubble', list:pid => (S.affirmationFolders.find(f => f.id === pid) || S.affirmationFolders[0]).items,
  defaults:() => ({text:'', fav:false}), fields:() => [{k:'text', label:'肯定語（第一人稱現在式）', type:'textarea', required:true, ph:'我已經…'}, {k:'fav', label:'收藏', type:'toggle'}]};

/* ---------------- Calendar ---------------- */
const STICKERS = [['sun','晴朗','#E8B800'], ['cloud','多雲','#8AA0A8'], ['rain','下雨','#3E9BC4'], ['storm','暴風','#7A6CC0'], ['rainbow','彩虹','#D9728A'], ['star','星光','#C9A800']];
const MOODS = [['鬱期','rain','#81F1F7'], ['平穩','leaf','#56BA5A'], ['輕躁','sun','#FFF563'], ['高張力','bolt','#FDC0C7']];
PAGES.calendar = {title:'日曆與行程', icon:'calendar', tb:'var(--c-mint-bg)', tc:'var(--c-mint-ink)', render:() => {
  const cal = UI.cal, sel = cal.sel, cur = parseYMD(cal.cursor);
  let body = '';
  if (cal.view === 'month'){
    const y = cur.getFullYear(), m = cur.getMonth(); const first = new Date(y, m, 1); const startPad = first.getDay();
    const start = new Date(y, m, 1 - startPad); const cells = [];
    for (let i = 0; i < 42; i++){ const d = new Date(start); d.setDate(start.getDate() + i); cells.push(d); }
    const today = todayYMD();
    body = `<div class="row between"><button class="btn icon sm" data-a="calMove" data-d="-1" aria-label="上個月">${ic('back')}</button><b class="tnum">${y} 年 ${m + 1} 月</b><button class="btn icon sm" data-a="calMove" data-d="1" aria-label="下個月">${ic('chev')}</button></div>
      <div class="cal-grid mt3">${WEEK.map(w => `<div class="dow">${w}</div>`).join('')}${cells.map(d => { const k = toYMD(d); const evs = eventsOn(k); const age = moonAgeOf(d); const mk = age < 1 ? 'new' : (age >= 14.765 && age < 15.765) ? 'full' : ''; const st = S.moodLogs.find(x => x.date === k && x.weather); const stk = st && STICKERS.find(s => s[0] === st.weather);
        return `<button class="cal-day ${d.getMonth() !== m ? 'out' : ''} ${k === today ? 'today' : ''} ${k === sel ? 'sel' : ''}" data-a="calSel" data-k="${k}" aria-label="${k}，${evs.length} 個行程"><span class="tnum">${d.getDate()}</span>${mk ? `<span class="moon">${moonSVG(age, 12)}</span>` : ''}<span class="dots">${evs.slice(0, 4).map(e => `<i style="--dc:${safeColor((S.calendarCategories.find(c => c.id === e.categoryId) || {}).color)}"></i>`).join('')}</span>${stk ? `<span class="stk" style="color:${stk[2]}">${ic(stk[0])}</span>` : ''}</button>`; }).join('')}</div>`;
  } else if (cal.view === 'week'){
    const s = parseYMD(sel); s.setDate(s.getDate() - s.getDay());
    const days = [...Array(7)].map((_, i) => { const d = new Date(s); d.setDate(s.getDate() + i); return toYMD(d); });
    body = `<div class="row between"><button class="btn icon sm" data-a="calWeek" data-d="-7" aria-label="上一週">${ic('back')}</button><b class="tnum">${days[0].slice(5)} – ${days[6].slice(5)}</b><button class="btn icon sm" data-a="calWeek" data-d="7" aria-label="下一週">${ic('chev')}</button></div>
      <div class="mt3">${days.map(k => { const evs = eventsOn(k); return `<button class="li ${k === sel ? '' : ''}" data-a="calSelDay" data-k="${k}" style="margin-top:6px;align-items:flex-start;${k === sel ? 'border-color:var(--c-mint);background:var(--c-mint-bg)' : ''}"><span class="col" style="width:44px;align-items:center;gap:0"><span class="xs muted">週${WEEK[parseYMD(k).getDay()]}</span><b class="tnum lg">${parseYMD(k).getDate()}</b></span><span class="grow">${evs.length ? evs.map(e => `<span class="row xs" style="gap:6px;margin:2px 0"><i style="width:8px;height:8px;border-radius:50%;background:${safeColor((S.calendarCategories.find(c => c.id === e.categoryId) || {}).color)};flex:none"></i><span class="tnum faint">${e.allDay ? '整天' : esc(e.start)}</span><span class="ellipsis">${esc(e.title)}</span></span>`).join('') : '<span class="xs faint">留白的一天</span>'}</span></button>`; }).join('')}</div>`;
  } else {
    const evs = eventsOn(sel), now = new Date(), isToday = sel === todayYMD();
    const toMin = t => { const [h, m] = (t || '0:0').split(':').map(Number); return h * 60 + m; };
    const startH = 6;
    body = `<div class="row between"><button class="btn icon sm" data-a="calDay" data-d="-1" aria-label="前一天">${ic('back')}</button><b>${fmtDate(sel)}</b><button class="btn icon sm" data-a="calDay" data-d="1" aria-label="後一天">${ic('chev')}</button></div>
      ${evs.filter(e => e.allDay).map(e => evRow(e)).join('')}
      <div class="timeline mt3">${[...Array(18)].map((_, i) => `<div class="hr"><span class="tnum">${pad2(i + startH)}:00</span></div>`).join('')}
      ${evs.filter(e => !e.allDay).map(e => { const s = toMin(e.start), en = Math.max(s + 20, toMin(e.end || e.start)); const top = Math.max(0, (s - startH * 60) / 60 * 48), h = Math.max(28, (en - s) / 60 * 48); const c = safeColor((S.calendarCategories.find(x => x.id === e.categoryId) || {}).color); return `<button class="tev" style="top:${top}px;height:${h}px;--dc:${c}" data-a="crud" data-s="event" data-id="${e.id}"><span class="tnum">${esc(e.start)}</span> ${esc(e.title)}</button>`; }).join('')}
      ${isToday && now.getHours() >= startH ? `<div class="now" style="top:${((now.getHours() - startH) * 60 + now.getMinutes()) / 60 * 48}px"></div>` : ''}</div>`;
  }
  const selEvs = eventsOn(sel); const sticker = S.moodLogs.find(x => x.date === sel && x.weather);
  return `<div class="seg">${[['month','月'], ['week','週'], ['day','每日時間軸']].map(([k, l]) => `<button class="${cal.view === k ? 'on' : ''}" data-a="calView" data-k="${k}">${l}</button>`).join('')}</div>
    <div class="card mt3 tight">${body}</div>
    ${cal.view !== 'day' ? `<div class="sec"><h2>${fmtDate(sel)}</h2><button class="btn sm primary" data-a="crud" data-s="event" data-preset='${esc(JSON.stringify({date: sel}))}'>${ic('plus')}新增</button></div>
      <div>${selEvs.map(evRow).join('') || `<div class="empty">${ic('leaf')}這天沒有安排，是自由的一天。</div>`}</div>` : `<button class="add-tile" data-a="crud" data-s="event" data-preset='${esc(JSON.stringify({date: sel}))}'>${ic('plus')}新增這天的行程</button>`}
    <div class="sec"><h2>心情天氣貼紙</h2></div>
    <div class="card tight"><div class="sticker-row">${STICKERS.map(([k, l, c]) => `<button class="sticker ${sticker && sticker.weather === k ? 'on' : ''}" style="color:${c}" data-a="sticker" data-k="${k}" aria-label="${l}">${ic(k)}</button>`).join('')}</div>
      ${sticker ? `<p class="xs muted mt2">${esc(sticker.state || '')} ${esc(sticker.note || '')}</p>` : '<p class="xs muted mt2">幫這一天貼一張天氣，回頭看會很有感覺。</p>'}</div>
    <div class="sec"><h2>分類</h2><button class="btn sm ghost" data-a="crud" data-s="calCat">${ic('plus')}新增分類</button></div>
    <div class="chips">${S.calendarCategories.map(c => `<button class="chip" data-a="crud" data-s="calCat" data-id="${c.id}"><i class="cdot" style="--cc:${safeColor(c.color)}"></i>${esc(c.name)}</button>`).join('')}</div>
    <p class="xs faint mt3">${moonSVG(0, 12).replace('<svg', '<svg style="display:inline;vertical-align:-2px"')} 小月亮＝新月／滿月（簡易計算）</p>`;
}};
function evRow(e){
  const c = S.calendarCategories.find(x => x.id === e.categoryId) || {color:'#0CC6B8', name:'未分類'};
  const rep = {daily:'每天', weekly:'每週', monthly:'每月', everyN:`每 ${e.repeatN} 天`}[e.repeat];
  return `<button class="ev" data-a="crud" data-s="event" data-id="${e.id}" style="--dc:${safeColor(c.color)}"><span class="bar-v"></span><span class="grow"><span class="b sm wrap" style="display:block">${esc(e.title)}</span><span class="xs muted tnum">${e.allDay ? '整天' : `${esc(e.start)}–${esc(e.end)}`} · ${esc(c.name)}${rep ? ` · ${rep}` : ''}</span>${e.note ? `<span class="xs faint wrap" style="display:block">${esc(e.note)}</span>` : ''}</span></button>`;
}
A.calView = el => { UI.cal.view = el.dataset.k; render(); };
A.calSel = el => { UI.cal.sel = el.dataset.k; render(); };
A.calSelDay = el => { UI.cal.sel = el.dataset.k; UI.cal.view = 'day'; render(); };
A.calMove = el => { const d = parseYMD(UI.cal.cursor); d.setDate(1); d.setMonth(d.getMonth() + +el.dataset.d); UI.cal.cursor = toYMD(d); render(); };
A.calWeek = el => { const d = parseYMD(UI.cal.sel); d.setDate(d.getDate() + +el.dataset.d); UI.cal.sel = toYMD(d); UI.cal.cursor = UI.cal.sel; render(); };
A.calDay = el => { const d = parseYMD(UI.cal.sel); d.setDate(d.getDate() + +el.dataset.d); UI.cal.sel = toYMD(d); UI.cal.cursor = UI.cal.sel; render(); };
A.sticker = el => {
  const d = UI.cal.sel; let m = S.moodLogs.find(x => x.date === d && x.weather);
  if (m && m.weather === el.dataset.k){ m.weather = ''; }
  else if (m) m.weather = el.dataset.k;
  else S.moodLogs.push({id: uid('md'), date: d, at: nowISO(), state:'', weather: el.dataset.k, note:''});
  sfx('pop'); commit();
};
SCHEMA.event = {name:'行程', prefix:'ev', icon:'calendar', list:() => S.calendarEvents,
  defaults:() => ({title:'', categoryId: S.calendarCategories[0]?.id || '', date: UI.cal.sel, start:'09:00', end:'10:00', allDay:false, repeat:'none', repeatN:7, until:'', note:''}),
  fields:() => [{k:'title', label:'行程名稱', required:true, ph:'例如：貓咪除蚤滴劑'},
    {k:'categoryId', label:'分類', type:'pick', options:() => S.calendarCategories.map(c => ({v:c.id, l:c.name, c:c.color}))},
    {k:'date', label:'日期', type:'date'}, {k:'allDay', label:'整天', type:'toggle'}, {k:'start', label:'開始', type:'time'}, {k:'end', label:'結束', type:'time'},
    {k:'repeat', label:'重複', type:'select', options:[{v:'none', l:'不重複'}, {v:'daily', l:'每天'}, {v:'weekly', l:'每週'}, {v:'monthly', l:'每月同一天'}, {v:'everyN', l:'每 N 天（餵藥／補貨週期）'}]},
    {k:'repeatN', label:'N（天）', type:'number', min:1, step:1}, {k:'until', label:'重複到（選填）', type:'date'}, {k:'note', label:'備註', type:'textarea'}],
  validate:v => { if (!v.date) return '請選一個日期。'; if (!v.allDay && v.end && v.start && v.end < v.start) v.end = v.start; return ''; }};
SCHEMA.calCat = {name:'日曆分類', prefix:'cc', icon:'calendar', list:() => S.calendarCategories, defaults:() => ({name:'', color:'#0CC6B8'}),
  fields:() => [{k:'name', label:'分類名稱', required:true}, {k:'color', label:'顏色', type:'color'}]};

/* ---------------- Wallet & ledger ---------------- */
const CAT_COLORS = ['#0CC6B8','#C48D3F','#FDC0C7','#8B9DF2','#56BA5A','#81F1F7','#F7A48B','#E8C27A','#B8A7E8','#9DFFB0'];
PAGES.wallet = {title:'記帳與接案帳本', icon:'wallet', tb:'var(--c-wood-bg)', tc:'var(--c-wood-ink)', render:() => {
  const total = assetsTotal(), w = UI.wallet;
  const pct = S.accounts.reduce((s, a) => s + (+a.percent || 0), 0);
  const monthStart = new Date(); monthStart.setDate(1); monthStart.setHours(0, 0, 0, 0);
  const spentBy = id => S.transactions.filter(t => t.type === 'expense' && t.accountId === id && new Date(t.at) >= monthStart).reduce((s, t) => s + +t.amount, 0);
  return `<div class="card asset-hero">
    <div class="row between"><span class="eyebrow">目前可用資產</span><button class="btn sm ghost" data-a="editSavings">${ic('edit')}校正</button></div>
    <div class="amt tnum">${money(total)}</div>
    <div class="xs muted mt2">本月收入 <b class="tnum">${money(S.transactions.filter(t => t.type === 'income' && new Date(t.at) >= monthStart).reduce((s, t) => s + +t.amount, 0))}</b> · 支出 <b class="tnum">${money(S.transactions.filter(t => t.type === 'expense' && new Date(t.at) >= monthStart).reduce((s, t) => s + +t.amount, 0))}</b></div>
  </div>
  <div class="sec"><h2>三帳戶隔離牆</h2><span class="xs ${pct === 100 ? 'faint' : ''} tnum" style="${pct !== 100 ? 'color:var(--c-sakura-ink)' : ''}">分配 ${pct}%</span></div>
  <div class="hscroll">${S.accounts.map(a => `<button class="acct" style="--ac:${safeColor(a.color)};text-align:left" data-a="crud" data-s="account" data-id="${a.id}">${a.locked ? `<span class="lk">${ic('lock')}</span>` : ''}<div class="xs b muted" style="padding-right:22px">${esc(a.name)}</div><div class="amt tnum mt2">${money(total * (+a.percent || 0) / 100)}</div><div class="xs muted tnum">${a.percent}% · 本月已用 ${money(spentBy(a.id))}</div></button>`).join('')}
    <button class="acct" style="--ac:var(--c-line-2);display:grid;place-items:center;border-style:dashed" data-a="crud" data-s="account" aria-label="新增帳戶">${ic('plus')}</button></div>
  ${budgetCard()}
  <div class="seg mt3">${[['tx','收支明細'], ['charts','圖表'], ['comm','接案帳本'], ['cats','分類']].map(([k, l]) => `<button class="${w.seg === k ? 'on' : ''}" data-a="walletSeg" data-k="${k}">${l}</button>`).join('')}</div>
  <div class="mt3">${w.seg === 'charts' ? walletCharts() : w.seg === 'comm' ? walletComm() : w.seg === 'cats' ? walletCats() : walletTx()}</div>`;
}};
A.walletSeg = el => { UI.wallet.seg = el.dataset.k; render(); };
function walletTx(){
  const w = UI.wallet;
  return `<div class="search">${ic('search')}<input type="search" placeholder="搜尋備註、分類、標籤…" value="${esc(w.q)}" data-in="txSearch" aria-label="搜尋收支"></div>
    <div class="chips scroll mt2">${[['all','全部'], ['expense','支出'], ['income','收入'], ['transfer','轉帳']].map(([k, l]) => `<button class="chip ${w.type === k ? 'on' : ''}" data-a="txType" data-k="${k}">${l}</button>`).join('')}<span style="width:6px;flex:none"></span>${[['all','所有情緒'], ['平穩','平穩'], ['鬱期買快樂','鬱期買快樂'], ['躁期衝動','躁期衝動']].map(([k, l]) => `<button class="chip ${w.mood === k ? 'on' : ''}" data-a="txMood" data-k="${k}">${l}</button>`).join('')}</div>
    <div id="txList" class="mt2">${txListHTML()}</div>
    <button class="add-tile" data-a="crud" data-s="tx">${ic('plus')}記一筆</button>`;
}
function txListHTML(){
  const w = UI.wallet, q = w.q.trim().toLowerCase();
  const list = S.transactions.filter(t => (w.type === 'all' || t.type === w.type) && (w.mood === 'all' || t.mood === w.mood) && (!q || [t.note, t.category, (t.tags || []).join(' ')].join(' ').toLowerCase().includes(q))).sort((a, b) => b.at.localeCompare(a.at));
  if (!list.length) return `<div class="empty">${ic('search')}沒有符合的紀錄。</div>`;
  let last = '', out = '';
  list.forEach(t => {
    const d = toYMD(new Date(t.at)); if (d !== last){ out += `<div class="xs b muted" style="margin:12px 4px 6px">${fmtDate(d)}</div>`; last = d; }
    const acc = S.accounts.find(a => a.id === t.accountId);
    const moodTag = t.type === 'expense' && t.mood && t.mood !== '平穩' ? `<span class="tag ${t.mood === '躁期衝動' ? 'indigo' : 'ice'}">${esc(t.mood)}</span>` : '';
    out += `<button class="tx" data-a="crud" data-s="tx" data-id="${t.id}"><span class="ico" style="width:38px;height:38px;border-radius:12px;display:grid;place-items:center;flex:none;background:${t.type === 'income' ? 'var(--c-leaf-bg)' : t.type === 'transfer' ? 'var(--c-indigo-bg)' : 'var(--c-wood-bg)'};color:${t.type === 'income' ? 'var(--c-leaf-ink)' : t.type === 'transfer' ? 'var(--c-indigo-ink)' : 'var(--c-wood-ink)'}">${ic(t.type === 'income' ? 'download' : t.type === 'transfer' ? 'refresh' : /毛孩|貓砂/.test(t.category) ? 'paw' : 'bag')}</span>
      <span class="grow" style="min-width:0"><span class="b sm ellipsis" style="display:block">${esc(t.note || t.category)}</span><span class="row" style="gap:4px;flex-wrap:wrap"><span class="xs muted">${esc(t.category)}${acc ? ' · ' + esc(acc.name.slice(0, 6)) : ''} · ${esc(fmtDT(t.at, false))}</span>${moodTag}</span></span>
      <span class="amt tnum ${t.type === 'income' ? 'in' : t.type === 'transfer' ? 'tr' : ''}">${t.type === 'income' ? '+' : t.type === 'transfer' ? '⇄' : '−'}${money(t.amount)}</span></button>`;
  });
  return out;
}
IN.txSearch = el => { UI.wallet.q = el.value; const box = $('#txList'); if (box) box.innerHTML = txListHTML(); };
A.txType = el => { UI.wallet.type = el.dataset.k; render(); };
A.txMood = el => { UI.wallet.mood = el.dataset.k; render(); };
function walletCharts(){
  const ms = new Date(); ms.setDate(1); ms.setHours(0, 0, 0, 0);
  const byCat = {}; S.transactions.filter(t => t.type === 'expense' && new Date(t.at) >= ms).forEach(t => byCat[t.category] = (byCat[t.category] || 0) + +t.amount);
  const cats = Object.entries(byCat).sort((a, b) => b[1] - a[1]); const tot = cats.reduce((s, c) => s + c[1], 0);
  const R = 42, C = 2 * Math.PI * R; let off = 0;
  const donut = cats.map(([k, v], i) => { const len = v / tot * C; const seg = `<circle cx="60" cy="60" r="${R}" fill="none" stroke="${CAT_COLORS[i % CAT_COLORS.length]}" stroke-width="18" stroke-dasharray="${Math.max(0, len - 2)} ${C}" stroke-dashoffset="${-off}" transform="rotate(-90 60 60)"><title>${esc(k)} ${money(v)}</title></circle>`; off += len; return seg; }).join('');
  const days = [...Array(14)].map((_, i) => { const d = new Date(); d.setDate(d.getDate() - 13 + i); return toYMD(d); });
  const daySum = days.map(k => S.transactions.filter(t => t.type === 'expense' && toYMD(new Date(t.at)) === k).reduce((s, t) => s + +t.amount, 0));
  const daily = S.settings.weeklySpendLimitTWD / 7; const max = Math.max(daily * 1.3, ...daySum, 1);
  const bw = 300 / 14;
  return `<div class="card chart-card"><div class="b sm">本月支出分類</div>
    ${tot ? `<div class="row gap4 mt3"><svg viewBox="0 0 120 120" style="width:130px;flex:none" role="img" aria-label="支出分類甜甜圈圖"><circle cx="60" cy="60" r="${R}" fill="none" stroke="var(--c-line)" stroke-width="18"/>${donut}<text x="60" y="56" text-anchor="middle" font-size="10" fill="var(--c-ink-2)">本月支出</text><text x="60" y="72" text-anchor="middle" font-size="14" font-weight="700" fill="var(--c-ink)" style="font-variant-numeric:tabular-nums">${money(tot)}</text></svg>
      <div class="legend grow" style="grid-template-columns:1fr">${cats.map(([k, v], i) => `<span><i style="--lc:${CAT_COLORS[i % CAT_COLORS.length]}"></i><span class="ellipsis grow">${esc(k)}</span><b class="tnum">${Math.round(v / tot * 100)}%</b></span>`).join('')}</div></div>` : `<div class="empty mt3">${ic('chart')}本月還沒有支出。</div>`}
  </div>
  <div class="card chart-card"><div class="row between"><span class="b sm">近 14 天每日支出</span><span class="xs muted tnum">虛線＝每日安全額 ${money(daily)}</span></div>
    <svg viewBox="0 0 300 120" class="mt3" role="img" aria-label="每日支出趨勢長條圖">${daySum.map((v, i) => { const h = v / max * 92; const over = v > daily; return `<rect x="${i * bw + 3}" y="${100 - h}" width="${bw - 6}" height="${Math.max(h, v ? 2 : 0)}" rx="4" fill="${over ? 'var(--c-sakura)' : 'var(--c-mint)'}"><title>${days[i]} ${money(v)}</title></rect>${i % 2 === 1 || i === 13 ? `<text x="${i * bw + bw / 2}" y="114" text-anchor="middle" font-size="8.5" fill="var(--c-ink-3)">${days[i].slice(8)}</text>` : ''}`; }).join('')}
      <line x1="0" x2="300" y1="${100 - daily / max * 92}" y2="${100 - daily / max * 92}" stroke="var(--c-wood)" stroke-dasharray="4 4" stroke-width="1.5"/><line x1="0" x2="300" y1="100.5" y2="100.5" stroke="var(--c-line-2)"/></svg>
  </div>
  <div class="card chart-card"><div class="b sm">情緒消費觀察</div>
    ${['平穩','鬱期買快樂','躁期衝動'].map(md => { const v = S.transactions.filter(t => t.type === 'expense' && t.mood === md && new Date(t.at) >= ms).reduce((s, t) => s + +t.amount, 0); return `<div class="row mt2"><span class="xs" style="width:76px">${md}</span><div class="bar thin grow" style="--bc:${md === '平穩' ? 'var(--c-leaf)' : md === '躁期衝動' ? 'var(--c-indigo)' : 'var(--c-ice)'}"><i style="width:${tot ? v / tot * 100 : 0}%"></i></div><span class="xs tnum" style="width:60px;text-align:right">${money(v)}</span></div>`; }).join('')}
    <p class="xs muted mt2">只是觀察，不是評分。看見了，就已經在照顧自己。</p></div>`;
}
function walletComm(){
  const stages = ['草稿','線稿','上色','完稿','已交稿'];
  const pending = S.commissions.reduce((s, c) => s + (c.depositPaid ? 0 : +c.depositTWD) + (c.finalPaid ? 0 : +c.priceTWD - +c.depositTWD), 0);
  return `<div class="card wood tight"><div class="row between"><span class="b sm">待收款</span><b class="tnum" style="color:var(--c-wood-ink)">${money(pending)}</b></div></div>
  <div class="mt3">${S.commissions.map(c => { const si = stages.indexOf(c.stage); return `<div class="comm"><div class="row between top"><div class="grow"><div class="b wrap">${esc(c.title)}</div><div class="xs muted">${esc(c.client)} · ${esc(c.kind)} · 交稿 ${esc(c.due || '未定')}</div></div><button class="btn icon sm ghost" data-a="crud" data-s="commission" data-id="${c.id}" aria-label="編輯">${ic('edit')}</button></div>
    <div class="stage-dots">${stages.map((s, i) => `<i class="${i <= si ? 'on' : ''}" title="${s}"></i>`).join('')}</div>
    <div class="row between xs muted mt2"><span>${esc(c.stage)}</span><span class="tnum">總價 ${money(c.priceTWD)}</span></div>
    <div class="row wrapr mt2" style="gap:6px"><span class="tag ${c.depositPaid ? 'leaf' : ''} tnum">定金 ${money(c.depositTWD)} ${c.depositPaid ? '已收' : '未收'}</span><span class="tag ${c.finalPaid ? 'leaf' : ''} tnum">尾款 ${money(c.priceTWD - c.depositTWD)} ${c.finalPaid ? '已收' : '未收'}</span></div>
    <div class="btn-row mt3">${!c.depositPaid && c.depositTWD > 0 ? `<button class="btn sm leaf" data-a="commPay" data-id="${c.id}" data-k="deposit">${ic('download')}定金一鍵入帳</button>` : ''}${!c.finalPaid ? `<button class="btn sm ${c.stage === '已交稿' ? 'leaf' : ''}" data-a="commPay" data-id="${c.id}" data-k="final">${ic('download')}尾款一鍵入帳</button>` : ''}${si < stages.length - 1 ? `<button class="btn sm ghost" data-a="commNext" data-id="${c.id}">${ic('chev')}推進到「${stages[si + 1]}」</button>` : ''}</div></div>`; }).join('') || `<div class="empty">${ic('brush')}還沒有委託。</div>`}</div>
  <button class="add-tile" data-a="crud" data-s="commission">${ic('plus')}新增委託 / OC 販售</button>`;
}
A.commPay = el => {
  const c = S.commissions.find(x => x.id === el.dataset.id); if (!c) return; const dep = el.dataset.k === 'deposit';
  const amt = dep ? +c.depositTWD : +c.priceTWD - (c.depositPaid ? +c.depositTWD : 0);
  if (!dep && !c.depositPaid) c.depositPaid = true;
  if (dep) c.depositPaid = true; else c.finalPaid = true;
  S.transactions.push({id: uid('tx'), type:'income', amount: amt, category: c.kind === 'OC 販售' ? 'OC 販售' : '委託收入', accountId:'acc_dream', at: nowISO(), note:`${c.title}｜${dep ? '定金' : '尾款'}（${c.client}）`, tags:['接案'], mood:'平穩'});
  award(Math.min(300, Math.round(amt / 10)), 0); commit(); nook({who:'接案帳本', text:`${money(amt)} 入帳了！你的作品正在養活你和毛孩們。`});
};
A.commNext = el => { const stages = ['草稿','線稿','上色','完稿','已交稿']; const c = S.commissions.find(x => x.id === el.dataset.id); const i = stages.indexOf(c.stage); c.stage = stages[Math.min(stages.length - 1, i + 1)]; award(40, 0); commit(); };
function walletCats(){
  const L = S.ledgerCategories;
  return `<div class="card tight"><div class="row between"><span class="b sm">支出分類</span><button class="btn sm soft" data-a="editCats">${ic('edit')}編輯</button></div><div class="chips mt2">${L.expense.map(c => `<span class="tag">${esc(c)}</span>`).join('')}</div></div>
  <div class="card tight"><div class="b sm">收入分類</div><div class="chips mt2">${L.income.map(c => `<span class="tag leaf">${esc(c)}</span>`).join('')}</div></div>
  <div class="card tight"><div class="toggle-row"><span class="b sm">每週支出警戒線</span><b class="tnum">${money(S.settings.weeklySpendLimitTWD)}</b></div><button class="btn sm soft mt2" data-a="editLimit">${ic('sliders')}調整警戒線</button></div>`;
}
A.editCats = () => openForm({title:'記帳分類', icon:'list', fields:[{k:'expense', label:'支出分類', type:'lines'}, {k:'income', label:'收入分類', type:'lines'}], value: S.ledgerCategories, onSave:v => { if (!v.expense.length || !v.income.length){ toast('每一邊至少留一個分類喔。'); return false; } S.ledgerCategories = v; commit(); }});
A.editLimit = () => openForm({title:'財務保護設定', icon:'shield', fields:[{k:'rewardBudgetWeekTWD', label:'每週獎勵預算 NT$（0 = 不限制）', type:'number', min:0, step:50}, {k:'weeklySpendLimitTWD', label:'每週支出警戒線 NT$', type:'number', min:0, step:50}, {k:'coolingWarnRatio', label:'達到幾 % 自動啟動冷靜提醒', type:'range', min:50, maxv:100, step:5}, {k:'defaultCoolingHours', label:'預設冷靜小時數', type:'number', min:1, step:1}],
  value:{...S.settings, coolingWarnRatio: Math.round(S.settings.coolingWarnRatio * 100)}, onSave:v => { S.settings.rewardBudgetWeekTWD = Math.max(0, +v.rewardBudgetWeekTWD || 0); S.settings.weeklySpendLimitTWD = Math.max(0, v.weeklySpendLimitTWD); S.settings.coolingWarnRatio = v.coolingWarnRatio / 100; S.settings.defaultCoolingHours = Math.max(1, v.defaultCoolingHours); commit(); }});
SCHEMA.tx = {name:'收支', prefix:'tx', icon:'wallet', list:() => S.transactions,
  defaults:() => ({type:'expense', amount:0, category: S.ledgerCategories.expense[0], accountId:'acc_joy', toAccountId:'', at: nowISO(), note:'', tags:[], mood:'平穩'}),
  fields:() => [{k:'type', label:'類型', type:'pick', options:[{v:'expense', l:'支出'}, {v:'income', l:'收入'}, {v:'transfer', l:'帳戶轉帳'}]},
    {k:'amount', label:'金額 NT$', type:'number', min:0, step:1, required:true},
    {k:'category', label:'分類', type:'select', options:() => [...S.ledgerCategories.expense, ...S.ledgerCategories.income, '帳戶轉帳']},
    {k:'accountId', label:'帳戶', type:'select', options:() => S.accounts.map(a => ({v:a.id, l:a.name + (a.locked ? '（上鎖）' : '')}))},
    {k:'toAccountId', label:'轉入帳戶（轉帳用）', type:'select', options:() => [{v:'', l:'（無）'}, ...S.accounts.map(a => ({v:a.id, l:a.name}))]},
    {k:'mood', label:'當下情緒（支出時）', type:'pick', options:['平穩','鬱期買快樂','躁期衝動']},
    {k:'at', label:'日期時間', type:'datetime'}, {k:'note', label:'備註', ph:'買了什麼？'}, {k:'tags', label:'標籤', type:'lines', hint:'一行一個標籤'}],
  validate:(v, item) => {
    if (!(v.amount > 0)) return '金額要大於 0 喔。';
    if (v.type === 'income' && !S.ledgerCategories.income.includes(v.category)) v.category = S.ledgerCategories.income[0];
    if (v.type === 'expense' && !S.ledgerCategories.expense.includes(v.category)) v.category = S.ledgerCategories.expense[0];
    if (v.type === 'transfer') v.category = '帳戶轉帳';
    return '';
  },
  onCreated:n => {
    const acc = S.accounts.find(a => a.id === n.accountId);
    if (n.type === 'expense' && acc && acc.locked) setTimeout(() => nook({who:'安全底線', text:`這筆從「${acc.name}」支出。這個帳戶是毛孩和生活的底線，確定是必要的就好，不用自責。`}), 400);
    if (n.type === 'expense' && n.mood === '躁期衝動') setTimeout(() => nook({who:'冷靜小幫手', text:'看到你標記了躁期衝動。沒關係，誠實記下來就很棒。要不要把接下來的獎勵先放進冷靜箱？', actions:[{label:'開啟冷靜鎖', fn:() => { S.settings.coolingProtect = true; commit(); }}, {label:'先不用', cls:'ghost', fn:() => {}}]}), 600);
    if (n.type === 'expense' && weekRatio() >= S.settings.coolingWarnRatio) setTimeout(() => toast('本週支出接近警戒線了，商城的台幣獎勵會先進冷靜箱，幫你守住存款。'), 900);
  }};
SCHEMA.account = {name:'帳戶', prefix:'acc', icon:'wallet', list:() => S.accounts, defaults:() => ({name:'', percent:10, locked:false, color:'#81F1F7'}),
  note:'三帳戶的百分比加起來是 100% 最剛好。', fields:() => [{k:'name', label:'帳戶名稱', required:true}, {k:'percent', label:'分帳百分比 %', type:'number', min:0, step:1}, {k:'locked', label:'上鎖（支出時溫柔提醒）', type:'toggle'}, {k:'color', label:'顏色', type:'color'}]};
SCHEMA.commission = {name:'委託', prefix:'cm', icon:'brush', list:() => S.commissions,
  defaults:() => ({title:'', client:'', kind:'委託', priceTWD:800, depositTWD:300, depositPaid:false, finalPaid:false, stage:'草稿', due: todayYMD(), note:''}),
  fields:() => [{k:'title', label:'案名', required:true}, {k:'client', label:'買家'}, {k:'kind', label:'類型', type:'pick', options:['委託','OC 設計','OC 販售']},
    {k:'priceTWD', label:'總價 NT$', type:'number', min:0, step:50}, {k:'depositTWD', label:'定金 NT$', type:'number', min:0, step:50},
    {k:'depositPaid', label:'定金已收', type:'toggle'}, {k:'finalPaid', label:'尾款已收', type:'toggle'},
    {k:'stage', label:'交稿進度', type:'pick', options:['草稿','線稿','上色','完稿','已交稿']}, {k:'due', label:'交稿日', type:'date'}, {k:'note', label:'需求備註', type:'textarea'}],
  validate:v => v.depositTWD > v.priceTWD ? '定金不能比總價高喔。' : ''};
A.fabTx = () => crud('tx');
A.fabStarter = () => A.startStarter();
