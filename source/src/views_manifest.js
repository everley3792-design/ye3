/* =====================================================================
   Manifest tab · Reality Override / Shifting / 念力 / 塔羅 / Tulpa
   ===================================================================== */
PAGES.override = {title:'現實覆寫面板', icon:'wand', render:() => viewOverride()};

/* ---------------- Reality Override ---------------- */
function ovFrac(o){ const span = o.targetValue - o.min; if (!span) return 1; return clamp((o.currentValue - o.min) / span, 0, 1); }
function ovProgress(o){ if (o.kind === 'spectrum') return 1; const a = o.currentValue, t = o.targetValue; if (t >= o.min && o.targetValue > o.min && t > a) return ovFrac(o); if (t < a){ const startSpan = o.max - t; return startSpan ? clamp(1 - (a - t) / startSpan, 0, 1) : 1; } return 1; }
function viewOverride(){
  const items = S.realityOverrides.filter(o => UI.domain === 'all' || o.domainId === UI.domain);
  const avg = S.realityOverrides.length ? S.realityOverrides.reduce((s, o) => s + ovProgress(o), 0) / S.realityOverrides.length : 0;
  const dom = UI.domain !== 'all' ? domainById(UI.domain) : null;
  const all4D = S.realityOverrides.every(o => o.view === '4D');
  return `
  <div class="card indigo">
    <div class="row between top"><div class="grow"><div class="eyebrow">Law of Assumption</div><h2 class="h1">現實覆寫面板</h2><p class="xs muted mt2">在這裡，數值不是在「追」，而是在「確認」——它已經是我的現實。</p></div>
      <div class="mini-ring" style="width:64px;height:64px">${ringSVG(avg, 64, 8, 'var(--c-indigo)')}<b class="tnum">${Math.round(avg * 100)}%</b></div></div>
    <div class="seg mt3"><button class="${!all4D ? 'on' : ''}" data-a="viewAll" data-k="3D">3D 舊劇本</button><button class="${all4D ? 'on' : ''}" data-a="viewAll" data-k="4D">4D 已實現設定</button></div>
    <div class="btn-row mt3"><button class="btn indigo" data-a="fabOverride">${ic('wand')}立即覆寫</button><button class="btn" data-a="push" data-p="manifestLog">${ic('list')}顯化紀錄 <span class="tnum">${S.manifestLogs.length}</span></button></div>
  </div>
  <div class="chips scroll mt3">
    <button class="chip ${UI.domain === 'all' ? 'on' : ''}" data-a="domain" data-k="all">全部<span class="cnt tnum">${S.realityOverrides.length}</span></button>
    ${S.realityDomains.map(d => `<button class="chip ${UI.domain === d.id ? 'on' : ''}" data-a="domain" data-k="${d.id}"><i class="cdot" style="--cc:${safeColor(d.color)}"></i>${esc(d.name)}<span class="cnt tnum">${S.realityOverrides.filter(o => o.domainId === d.id).length}</span></button>`).join('')}
    <button class="chip" data-a="crud" data-s="domain">${ic('plus')}新領域</button>
  </div>
  ${dom ? `<div class="row between mt2"><span class="sm b">${esc(dom.name)}</span><button class="btn sm ghost" data-a="crud" data-s="domain" data-id="${dom.id}">${ic('edit')}編輯領域</button></div>` : ''}
  <div class="mt2">${items.length ? items.map(ovCard).join('') : `<div class="empty">${ic('sparkle')}這個領域還沒有參數，新增第一個吧。</div>`}</div>
  <button class="add-tile" data-a="crud" data-s="override" data-preset='${esc(JSON.stringify({domainId: dom ? dom.id : (S.realityDomains[0]?.id || '')}))}'>${ic('plus')}新增覆寫參數</button>`;
}
function ovCard(o){
  const d = domainById(o.domainId) || {color:'#0CC6B8', name:''};
  const is4 = o.view !== '3D';
  const p = ((o.currentValue - o.min) / ((o.max - o.min) || 1)) * 100;
  const spectrum = o.kind === 'spectrum';
  const specLabel = v => v < 34 ? '柔和陰性' : v > 66 ? '俐落陽性' : '中性流動';
  const gImgs = S.profile.genderImages;
  return `<article class="ov" style="--dc:${safeColor(d.color)}">
    <div class="row between top"><div class="grow"><div class="xs muted">${esc(d.name)}</div><div class="b wrap">${esc(o.label)}</div></div>
      <button class="btn icon sm ghost" data-a="crud" data-s="override" data-id="${o.id}" aria-label="編輯 ${esc(o.label)}">${ic('edit')}</button></div>
    <div class="row between mt2"><span class="val tnum" data-ovval="${o.id}">${spectrum ? specLabel(o.currentValue) : num(o.currentValue)}${spectrum ? '' : `<small>${esc(o.unit)}</small>`}</span>
      ${spectrum ? '' : `<span class="tag ${ovProgress(o) >= 1 ? 'leaf' : 'mint'} tnum">目標 ${num(o.targetValue)} ${esc(o.unit)}</span>`}</div>
    <input type="range" class="${spectrum ? 'spectrum-range' : ''}" min="${o.min}" max="${o.max}" step="${o.step || 1}" value="${o.currentValue}" data-in="ovSlide" data-ch="ovSave" data-id="${o.id}" style="--p:${p}%;--rc:${safeColor(d.color)}" aria-label="${esc(o.label)} 數值">
    ${spectrum ? `<div class="row between xs muted"><span>柔和陰性</span><span>中性流動</span><span>俐落陽性</span></div>
      <div class="chips mt2">${gImgs.map(g => `<button class="chip ${S.profile.genderImage === g.id ? 'on' : ''}" data-a="genderImg" data-id="${g.id}"><i class="cdot" style="--cc:${safeColor(g.color)}"></i>${esc(g.name)}</button>`).join('')}<button class="chip" data-a="crud" data-s="genderImage" aria-label="新增理想形象">${ic('plus')}</button>${gImgs.length ? `<button class="chip" data-a="crud" data-s="genderImage" data-id="${S.profile.genderImage}" aria-label="編輯目前形象">${ic('edit')}</button>` : ''}</div>`
    : `<div class="bar thin mt2" style="--bc:${safeColor(d.color)}"><i data-ovbar="${o.id}" style="width:${ovProgress(o) * 100}%"></i></div>`}
    ${o.anchorDate ? `<div class="mt2"><span class="tag indigo">${ic('calendar')}時間線錨點 ${esc(o.anchorDate)}</span></div>` : ''}
    <div class="story ${is4 ? 's4' : 's3'}"><span class="lb">${is4 ? `${ic('sparkle')}4D 已實現` : '3D 舊劇本'}</span><div class="wrap">${esc(is4 ? o.assumed4D : o.oldStory3D)}</div></div>
    ${is4 && o.affirmation ? `<p class="aff-q wrap">${esc(o.affirmation)}</p>` : ''}
    <div class="btn-row mt3"><button class="btn sm ghost" data-a="flipOv" data-id="${o.id}">${ic('refresh')}切換 ${is4 ? '3D' : '4D'}</button><button class="btn sm indigo" data-a="overrideNow" data-id="${o.id}">${ic('wand')}立即覆寫至現實</button></div>
  </article>`;
}
IN.ovSlide = el => {
  const o = ovById(el.dataset.id); if (!o) return; o.currentValue = parseFloat(el.value);
  el.style.setProperty('--p', ((o.currentValue - o.min) / ((o.max - o.min) || 1) * 100) + '%');
  const v = $(`[data-ovval="${o.id}"]`); if (v) v.innerHTML = o.kind === 'spectrum' ? (o.currentValue < 34 ? '柔和陰性' : o.currentValue > 66 ? '俐落陽性' : '中性流動') : `${num(o.currentValue)}<small>${esc(o.unit)}</small>`;
  const b = $(`[data-ovbar="${o.id}"]`); if (b) b.style.width = ovProgress(o) * 100 + '%';
  if (o.kind === 'spectrum') S.profile.genderSpectrum = o.currentValue;
};
CH.ovSave = el => { const o = ovById(el.dataset.id); if (o){ o.updatedAt = nowISO(); save(); sfx('pop'); } };
A.domain = el => { UI.domain = el.dataset.k; render(); };
A.viewAll = el => { S.realityOverrides.forEach(o => o.view = el.dataset.k); sfx('pop'); commit(); };
A.flipOv = el => { const o = ovById(el.dataset.id); o.view = o.view === '3D' ? '4D' : '3D'; sfx('pop'); commit(); };
A.overrideNow = el => { const o = ovById(el.dataset.id); if (o) doOverride(o, o.affirmation, o.kind === 'spectrum' ? o.currentValue : o.targetValue); };
A.genderImg = el => { S.profile.genderImage = el.dataset.id; sfx('pop'); commit(); };
A.fabOverride = () => {
  if (!S.realityOverrides.length) return toast('先新增一個覆寫參數吧。');
  openForm({title:'立即顯化覆寫', icon:'wand', saveLabel:'寫入現實', note:'選一個參數，寫下你的假設，它就會被蓋上 4D 已實現印章。',
    fields:[
      {k:'id', label:'覆寫參數', type:'select', options:() => S.realityOverrides.map(o => ({v:o.id, l:`${domainById(o.domainId)?.name || ''}｜${o.label}`}))},
      {k:'value', label:'覆寫後數值（留空＝直接寫入目標值）', type:'text', ph:'例如 100'},
      {k:'statement', label:'我的假設語（選填）', type:'textarea', ph:'用第一人稱現在式：我已經…'}
    ], value:{id: S.realityOverrides[0].id},
    onSave: v => { const o = ovById(v.id); if (!o) return false; const n = parseFloat(v.value); setTimeout(() => doOverride(o, v.statement, isNaN(n) ? (o.kind === 'spectrum' ? o.currentValue : o.targetValue) : clamp(n, Math.min(o.min, o.max), Math.max(o.min, o.max))), 250); }
  });
};
SCHEMA.domain = {
  name:'顯化領域', prefix:'d', icon:'sparkle', list:() => S.realityDomains,
  defaults:() => ({name:'', color:'#8B9DF2', icon:'sparkle'}),
  fields:() => [{k:'name', label:'領域名稱', required:true, ph:'例如：旅行與自由'}, {k:'color', label:'代表色', type:'color'}],
  validate:(v, item) => !item ? '' : '',
  onCreated:n => { UI.domain = n.id; },
  onDeleted:item => { const moveTo = S.realityDomains[0]; S.realityOverrides.forEach(o => { if (o.domainId === item.id) o.domainId = moveTo ? moveTo.id : ''; }); if (!moveTo) S.realityOverrides = S.realityOverrides.filter(o => o.domainId); UI.domain = 'all'; },
  note:'刪除領域時，裡面的參數會移到第一個領域，不會遺失。'
};
SCHEMA.override = {
  name:'覆寫參數', prefix:'ro', icon:'sparkle', list:() => S.realityOverrides,
  defaults:() => ({domainId: S.realityDomains[0]?.id || '', label:'', unit:'%', min:0, max:100, step:1, currentValue:50, targetValue:100, oldStory3D:'', assumed4D:'', affirmation:'', view:'4D', anchorDate:'', kind:''}),
  fields:() => [
    {k:'domainId', label:'所屬領域', type:'select', options:() => S.realityDomains.map(d => ({v:d.id, l:d.name}))},
    {k:'label', label:'參數名稱', required:true, ph:'例如：熱水澡水壓'},
    {k:'unit', label:'單位', ph:'% / cm / kg / NT$ / 次'},
    {k:'min', label:'最小值', type:'number'}, {k:'max', label:'最大值', type:'number'}, {k:'step', label:'滑桿刻度', type:'number', min:0.01},
    {k:'currentValue', label:'目前數值', type:'number'}, {k:'targetValue', label:'目標值（4D 設定）', type:'number'},
    {k:'oldStory3D', label:'3D 舊劇本（只是過去的倒影）', type:'textarea'},
    {k:'assumed4D', label:'4D 已實現設定', type:'textarea', required:true, ph:'用第一人稱現在式描寫細節'},
    {k:'affirmation', label:'專屬假設語', type:'textarea', ph:'我已經…'},
    {k:'anchorDate', label:'時間線錨點日期（選填）', type:'date'}
  ],
  validate:v => { if (v.max <= v.min) return '最大值要比最小值大喔。'; if (!(v.step > 0)) return '滑桿刻度要大於 0。'; v.currentValue = clamp(v.currentValue, v.min, v.max); v.targetValue = clamp(v.targetValue, v.min, v.max); return ''; }
};
SCHEMA.genderImage = {
  name:'理想形象', prefix:'gi', icon:'heart', list:() => S.profile.genderImages,
  defaults:() => ({name:'', color:'#9DFFB0'}),
  fields:() => [{k:'name', label:'形象名稱', required:true, ph:'例如：雨天少年系'}, {k:'color', label:'代表色', type:'color'}],
  onCreated:n => { S.profile.genderImage = n.id; },
  onDeleted:item => { if (S.profile.genderImage === item.id) S.profile.genderImage = S.profile.genderImages[0]?.id || ''; }
};
SCHEMA.manifestLog = {
  name:'顯化紀錄', prefix:'ml', icon:'list', list:() => S.manifestLogs,
  fields:() => [{k:'statement', label:'假設語', type:'textarea'}, {k:'at', label:'時間', type:'datetime'}]
};
PAGES.manifestLog = {title:'顯化歷史紀錄', icon:'list', tb:'var(--c-indigo-bg)', tc:'var(--c-indigo-ink)', render:() => `
  <p class="sm muted">每一次「立即覆寫至現實」都會留在這裡，像一本已實現的日記。</p>
  <div class="list mt3">${S.manifestLogs.length ? S.manifestLogs.map(l => `<button class="li" data-a="crud" data-s="manifestLog" data-id="${l.id}"><span class="ico" style="--ib:var(--c-leaf-bg);--ic:var(--c-leaf-ink)">${ic('check')}</span><span class="grow"><span class="t wrap" style="display:block">${esc(l.label)} → <span class="tnum">${esc(num(l.value))}${esc(l.unit || '')}</span></span><span class="s wrap" style="display:block">${esc(l.statement)}</span><span class="s tnum">${esc(fmtDT(l.at))}</span></span></button>`).join('') : `<div class="empty">${ic('sparkle')}還沒有紀錄。去覆寫面板蓋下第一個章吧。</div>`}</div>`};

/* ---------------- Reality Shifting ---------------- */
const SYMPTOMS = ['耳鳴嗡嗡聲','身體麻麻沉重','漂浮感','聞到 DR 氣味','看到光點','心跳加快','抽動','溫度變化','聽到 DR 聲音'];
PAGES.shifting = {title:'Reality Shifting', icon:'swirl', tb:'#DDF2FA', tc:'#155A72', render:() => viewShifting()};
function viewShifting(){
  const logs = [...S.shiftingLogs].sort((a, b) => b.at.localeCompare(a.at));
  const last = logs.slice(0, 10).reverse();
  const avg = last.length ? Math.round(last.reduce((s, l) => s + +l.closeness, 0) / last.length) : 0;
  const folders = [...new Set(S.shiftingScripts.map(s => s.folder).filter(Boolean))];
  const seg = UI.shiftSeg;
  let body = '';
  if (seg === 'scripts'){
    const list = S.shiftingScripts.filter(s => UI.shiftFolder === 'all' || s.folder === UI.shiftFolder);
    body = `<div class="chips scroll"><button class="chip ${UI.shiftFolder === 'all' ? 'on' : ''}" data-a="shiftFolder" data-k="all">${ic('folder')}全部</button>${folders.map(f => `<button class="chip ${UI.shiftFolder === f ? 'on' : ''}" data-a="shiftFolder" data-k="${esc(f)}">${esc(f)}</button>`).join('')}</div>
      ${list.map(s => `<div class="card tight"><div class="row between top"><div class="grow"><span class="tag indigo">${esc(s.folder || '未分類')}</span><div class="b mt2 wrap">${esc(s.title)}</div></div><button class="btn icon sm ghost" data-a="crud" data-s="shiftScript" data-id="${s.id}" aria-label="編輯劇本">${ic('edit')}</button></div>
        <dl class="kv mt2"><dt>世界</dt><dd>${esc(s.world)}</dd><dt>身分</dt><dd>${esc(s.identity)}</dd></dl>
        <details class="fold mt2"><summary>${ic('chev')}劇本細節</summary><p class="sm wrap mt2" style="white-space:pre-wrap">${esc(s.details)}</p></details></div>`).join('') || `<div class="empty">${ic('book')}還沒有 DR 劇本。</div>`}
      <button class="add-tile" data-a="crud" data-s="shiftScript">${ic('plus')}新增 DR 劇本</button>`;
  } else if (seg === 'anchors'){
    body = `<p class="sm muted">CR（目前現實）錨點：讓你隨時都知道「回家的路」在哪裡。</p>
      <div class="list mt3">${S.shiftingAnchors.map(a => `<button class="li" data-a="crud" data-s="shiftAnchor" data-id="${a.id}"><span class="ico" style="--ib:var(--c-ice-bg);--ic:var(--c-ice-ink)">${ic('target')}</span><span class="grow"><span class="t" style="display:block">${esc(a.title)}</span><span class="s wrap">${esc(a.detail)}</span></span>${ic('edit')}</button>`).join('')}</div>
      <button class="add-tile" data-a="crud" data-s="shiftAnchor">${ic('plus')}新增 CR 錨點</button>`;
  } else if (seg === 'methods'){
    body = S.shiftingMethods.map(m => `<div class="card tight"><div class="row between"><span class="b">${esc(m.name)}</span><button class="btn icon sm ghost" data-a="crud" data-s="shiftMethod" data-id="${m.id}" aria-label="編輯方法">${ic('edit')}</button></div>
      <ol class="sm mt2" style="padding-left:20px;margin:8px 0 0">${m.steps.map(s => `<li class="wrap">${esc(s)}</li>`).join('')}</ol>
      <button class="btn sm indigo mt3" data-a="crud" data-s="shiftLog" data-preset='${esc(JSON.stringify({methodId: m.id}))}'>${ic('edit')}練習後紀錄徵兆</button></div>`).join('') + `<button class="add-tile" data-a="crud" data-s="shiftMethod">${ic('plus')}新增轉移方法</button>`;
  } else {
    body = `<div class="card tight chart-card"><div class="row between"><span class="b sm">最近接近度</span><span class="tag indigo tnum">平均 ${avg}%</span></div>
      <svg viewBox="0 0 300 90" class="mt2" role="img" aria-label="最近練習接近度長條圖">${last.map((l, i) => { const w = 300 / Math.max(10, last.length), h = l.closeness * .7; return `<rect x="${i * w + 4}" y="${80 - h}" width="${w - 8}" height="${h}" rx="5" fill="var(--c-indigo)"/>`; }).join('')}<line x1="0" x2="300" y1="80.5" y2="80.5" stroke="var(--c-line-2)"/></svg></div>
      <div class="list mt3">${logs.map(l => { const m = S.shiftingMethods.find(x => x.id === l.methodId); return `<button class="li" data-a="crud" data-s="shiftLog" data-id="${l.id}" style="align-items:flex-start"><span class="ico" style="--ib:var(--c-indigo-bg);--ic:var(--c-indigo-ink)">${ic('swirl')}</span><span class="grow"><span class="t" style="display:block">${esc(m ? m.name : '自由練習')} · <span class="tnum">${l.closeness}%</span></span><span class="s tnum">${esc(fmtDT(l.at))}</span><span class="chips mt2">${(l.symptoms || []).map(s => `<span class="tag">${esc(s)}</span>`).join('')}</span>${l.note ? `<span class="s wrap" style="display:block;margin-top:4px">${esc(l.note)}</span>` : ''}</span></button>`; }).join('') || `<div class="empty">${ic('swirl')}還沒有練習紀錄。</div>`}</div>
      <button class="add-tile" data-a="crud" data-s="shiftLog">${ic('plus')}新增練習紀錄</button>`;
  }
  return `<div class="card indigo tight"><div class="row"><div class="grow"><div class="eyebrow">Shifting Hub</div><div class="b">${S.shiftingScripts.length} 個劇本 · ${S.shiftingLogs.length} 次練習</div><div class="xs muted">練習不是考試，每一次放鬆都是在靠近。</div></div><div class="mini-ring">${ringSVG(avg / 100, 58, 7, 'var(--c-indigo)')}<b class="tnum">${avg}</b></div></div></div>
    <div class="seg mt3">${[['scripts','DR 劇本'], ['anchors','CR 錨點'], ['methods','方法'], ['logs','紀錄']].map(([k, l]) => `<button class="${seg === k ? 'on' : ''}" data-a="shiftSeg" data-k="${k}">${l}</button>`).join('')}</div>
    <div class="mt3">${body}</div>`;
}
A.shiftSeg = el => { UI.shiftSeg = el.dataset.k; render(); };
A.shiftFolder = el => { UI.shiftFolder = el.dataset.k; render(); };
SCHEMA.shiftScript = {name:'DR 劇本', prefix:'sc', icon:'book', list:() => S.shiftingScripts,
  defaults:() => ({folder:'日常療癒', title:'', world:'', identity:'', details:''}),
  fields:() => [{k:'title', label:'劇本名稱', required:true}, {k:'folder', label:'資料夾', ph:'日常療癒 / 奇幻 / 現實理想'}, {k:'world', label:'世界設定'}, {k:'identity', label:'我在那裡的身分'}, {k:'details', label:'細節（感官、房間、人際、規則）', type:'textarea', max:6000}]};
SCHEMA.shiftAnchor = {name:'CR 錨點', prefix:'ca', icon:'target', list:() => S.shiftingAnchors,
  defaults:() => ({title:'', detail:''}), fields:() => [{k:'title', label:'錨點名稱', required:true}, {k:'detail', label:'說明', type:'textarea'}]};
SCHEMA.shiftMethod = {name:'轉移方法', prefix:'sm', icon:'swirl', list:() => S.shiftingMethods,
  defaults:() => ({name:'', steps:[]}), fields:() => [{k:'name', label:'方法名稱', required:true}, {k:'steps', label:'步驟', type:'lines', hint:'一行一個步驟'}]};
SCHEMA.shiftLog = {name:'練習紀錄', prefix:'sl', icon:'swirl', list:() => S.shiftingLogs,
  defaults:() => ({at: nowISO(), methodId: S.shiftingMethods[0]?.id || '', scriptId: S.shiftingScripts[0]?.id || '', symptoms:[], closeness:30, note:''}),
  fields:() => [{k:'at', label:'時間', type:'datetime'},
    {k:'methodId', label:'方法', type:'select', options:() => [{v:'', l:'自由練習'}, ...S.shiftingMethods.map(m => ({v:m.id, l:m.name}))]},
    {k:'scriptId', label:'DR 劇本', type:'select', options:() => [{v:'', l:'（未指定）'}, ...S.shiftingScripts.map(m => ({v:m.id, l:m.title}))]},
    {k:'symptoms', label:'徵兆 Symptoms', type:'chips', options:SYMPTOMS},
    {k:'closeness', label:'接近度（主觀感受 %）', type:'range', min:0, maxv:100, step:1},
    {k:'note', label:'體感筆記', type:'textarea'}]};

/* ---------------- Telekinesis ---------------- */
PAGES.telekinesis = {title:'念力訓練', icon:'pinwheel', tb:'var(--c-ice-bg)', tc:'var(--c-ice-ink)', render:() => viewTK()};
function pinwheelSVG(run, dir){
  const blades = ['#0CC6B8','#FDC0C7','#FFF563','#8B9DF2'].map((c, i) => `<path d="M75 70V24a23 23 0 0 1 0 46z" fill="${c}" stroke="var(--c-ink)" stroke-width="2.5" stroke-linejoin="round" transform="rotate(${i * 90} 75 70)"/>`).join('');
  return `<svg class="pinwheel ${run ? 'spin' : ''} ${dir === '逆時針' ? 'ccw' : ''}" viewBox="0 0 150 150" role="img" aria-label="紙風車"><path d="M75 72v74" stroke="var(--c-wood)" stroke-width="6" stroke-linecap="round"/><g class="blades">${blades}</g><circle cx="75" cy="70" r="6" fill="var(--c-surface)" stroke="var(--c-ink)" stroke-width="2.5"/></svg>`;
}
function viewTK(){
  const T = S.timers.tk, logs = [...S.telekinesisLogs].sort((a, b) => b.at.localeCompare(a.at));
  const total = S.telekinesisLogs.reduce((s, l) => s + (+l.durationSec || 0), 0);
  const dirs = {}; S.telekinesisLogs.forEach(l => dirs[l.direction] = (dirs[l.direction] || 0) + 1);
  const topDir = Object.entries(dirs).sort((a, b) => b[1] - a[1])[0];
  return `<div class="card ice center">
    ${pinwheelSVG(!!T.startAt, T.direction)}
    <div class="tnum b mt2" style="font-size:34px" data-cd="sw:tk">00:00</div>
    <div class="chips mt2" style="justify-content:center">${['順時針','逆時針','晃動','靜止'].map(d => `<button class="chip ${T.direction === d ? 'on' : ''}" data-a="tkDir" data-k="${d}">${d}</button>`).join('')}</div>
    <div class="btn-row mt3">${T.startAt ? `<button class="btn primary big" data-a="tkStop">${ic('stop')}結束並紀錄</button>` : `<button class="btn primary big" data-a="tkStart">${ic('eye')}開始意念聚焦</button>`}</div>
    <p class="xs muted mt2">放鬆眉心，把注意力輕輕放在葉片邊緣。觀察就好，不需要用力。</p>
  </div>
  <div class="row gap3 mt3"><div class="card tight grow center"><div class="xs muted">練習次數</div><div class="b lg tnum">${S.telekinesisLogs.length}</div></div><div class="card tight grow center" style="margin-top:0"><div class="xs muted">累積時間</div><div class="b lg tnum">${Math.round(total / 60)} 分</div></div><div class="card tight grow center" style="margin-top:0"><div class="xs muted">最常見</div><div class="b lg">${topDir ? esc(topDir[0]) : '—'}</div></div></div>
  <div class="sec"><h2>紙風車紀錄</h2></div>
  <div class="list">${logs.map(l => `<button class="li" data-a="crud" data-s="tkLog" data-id="${l.id}" style="align-items:flex-start"><span class="ico" style="--ib:var(--c-ice-bg);--ic:var(--c-ice-ink)">${ic('pinwheel')}</span><span class="grow"><span class="t" style="display:block">${esc(l.direction)} · <span class="tnum">${mmss(l.durationSec * 1000)}</span></span><span class="s tnum">${esc(fmtDT(l.at))} · ${esc(l.feeling)}</span>${l.note ? `<span class="s wrap" style="display:block">${esc(l.note)}</span>` : ''}</span></button>`).join('') || `<div class="empty">${ic('pinwheel')}還沒有紀錄。</div>`}</div>
  <button class="add-tile" data-a="crud" data-s="tkLog">${ic('plus')}手動新增紀錄</button>`;
}
A.tkDir = el => { S.timers.tk.direction = el.dataset.k; commit(); };
A.tkStart = () => { S.timers.tk.startAt = nowISO(); sfx('soft'); commit(); };
A.tkStop = () => { const T = S.timers.tk; const sec = Math.round((Date.now() - new Date(T.startAt)) / 1000); T.startAt = null; save(); render(); crud('tkLog', null, null, {durationSec: sec, direction: T.direction, at: nowISO()}); };
SCHEMA.tkLog = {name:'念力紀錄', prefix:'tk', icon:'pinwheel', list:() => S.telekinesisLogs,
  defaults:() => ({at: nowISO(), durationSec:300, direction:'順時針', feeling:'', note:''}),
  fields:() => [{k:'at', label:'時間', type:'datetime'}, {k:'durationSec', label:'聚焦秒數', type:'number', min:0, step:1}, {k:'direction', label:'紙風車方向', type:'pick', options:['順時針','逆時針','晃動','靜止']}, {k:'feeling', label:'體感', ph:'掌心溫熱、眉心壓力…'}, {k:'note', label:'筆記', type:'textarea'}],
  onCreated:() => { const o = ovById('ro_tk_01'); if (o) o.currentValue = clamp(o.currentValue + 1, o.min, o.max); award(40, 0); }};

/* ---------------- Tarot & witchcraft ---------------- */
PAGES.tarot = {title:'塔羅與巫術工作台', icon:'cards', tb:'var(--c-indigo-bg)', tc:'var(--c-indigo-ink)', render:() => viewTarot()};
const MOON_NAMES = ['新月','眉月','上弦月','盈凸月','滿月','虧凸月','下弦月','殘月'];
function moonPhaseName(age){ return MOON_NAMES[Math.floor((age / SYNODIC) * 8 + .5) % 8]; }
function moonSVG(age, size = 44){
  const p = age / SYNODIC, r = size / 2 - 2, c = size / 2, k = Math.cos(2 * Math.PI * p), rx = Math.abs(k) * r, wax = p < .5;
  const so = wax ? 1 : 0, si = k > 0 ? (wax ? 0 : 1) : (wax ? 1 : 0);
  return `<svg viewBox="0 0 ${size} ${size}" width="${size}" height="${size}" aria-hidden="true"><circle cx="${c}" cy="${c}" r="${r}" fill="#3E4466"/><path d="M${c} ${c - r}A${r} ${r} 0 0 ${so} ${c} ${c + r}A${rx} ${r} 0 0 ${si} ${c} ${c - r}Z" fill="#FFF7C2"/><circle cx="${c}" cy="${c}" r="${r}" fill="none" stroke="var(--c-indigo)" stroke-width="1.5"/></svg>`;
}
function tarotFace(card, rev){
  return `<div class="face front"><span class="rn">${card.rn || ['0','I','II','III','IV','V','VI','VII','VIII','IX','X','XI','XII','XIII','XIV','XV','XVI','XVII','XVIII','XIX','XX','XXI'][card.n]}</span><span class="art">${ic(card.art in ICONS ? card.art : 'star')}</span><span class="nm">${esc(card.zh)}</span><span class="xs muted">${rev ? '逆位' : '正位'}</span></div><div class="face back">${ic('star')}</div>`;
}
function drawCard(exclude = []){ const pool = TAROT.filter(c => !exclude.includes(c.n)); return {n: pick(pool).n, rev: Math.random() < .35}; }
function viewTarot(){
  const age = moonAgeOf(new Date()), seg = UI.tarotSeg;
  const today = todayYMD();
  const daily = S.tarotHistory.find(h => h.spread === 'daily' && h.date === today);
  let body = '';
  if (seg === 'daily'){
    const c = daily ? TAROT[daily.cards[0].n] : null, rev = daily && daily.cards[0].rev;
    body = `<div class="center"><div class="tc big ${daily ? 'flipped' : ''} ${rev ? 'rev' : ''}" style="margin:0 auto" ${daily ? '' : 'data-a="drawDaily" role="button" tabindex="0" aria-label="翻開今日一牌"'}><div class="in">${daily ? tarotFace(c, rev) : `<div class="face back">${ic('star')}</div>`}</div></div>
      ${daily ? `<div class="card mt4" style="text-align:left"><div class="row between"><span class="b">${esc(c.zh)} ${esc(c.en)}</span><span class="tag ${rev ? 'sakura' : 'leaf'}">${rev ? '逆位' : '正位'}</span></div>
        <p class="sm mt2">${esc(rev ? c.rv : c.up)}</p>
        <p class="aff-q">${rev ? '逆位在假設法則裡，代表舊劇本正在退場：我允許它離開。' : '這張牌正在確認：我已經走在 4D 的時間線上。'}</p>
        ${S.tarotDeckNotes[c.n] ? `<p class="qnote">${esc(S.tarotDeckNotes[c.n])}</p>` : ''}
        <label class="field mt3"><span>今日解讀筆記</span><textarea data-ch="tarotNote" data-id="${daily.id}" placeholder="這張牌想對我說…">${esc(daily.note || '')}</textarea></label></div>` : `<p class="sm muted mt3">點一下翻開今天的牌。每天一張，慢慢收集。</p>`}</div>`;
  } else if (seg === 'three'){
    const t = UI.three;
    const labels = ['3D 舊劇本', '轉換點', '4D 已實現'];
    body = t ? `<div class="tarot-row">${t.cards.map((c, i) => `<div><div class="tc ${t.flipped[i] ? 'flipped' : ''} ${c.rev ? 'rev' : ''}" data-a="flipThree" data-i="${i}" role="button" tabindex="0" aria-label="翻開第 ${i + 1} 張"><div class="in">${tarotFace(TAROT[c.n], c.rev)}</div></div><div class="tc-lab">${labels[i]}</div></div>`).join('')}</div>
      ${t.flipped.every(Boolean) ? `<div class="card mt4">${t.cards.map((c, i) => `<p class="sm ${i ? 'mt2' : ''}"><b>${labels[i]}｜${esc(TAROT[c.n].zh)}${c.rev ? '（逆）' : ''}</b><br>${esc(c.rev ? TAROT[c.n].rv : TAROT[c.n].up)}</p>`).join('')}
        <label class="field mt3"><span>解讀筆記</span><textarea data-ch="threeNote" placeholder="把這組牌寫成一句 4D 假設…">${esc(t.note || '')}</textarea></label></div>` : `<p class="sm muted center mt3">依序翻開三張牌。</p>`}
      <div class="btn-row mt3"><button class="btn" data-a="newThree">${ic('refresh')}重新洗牌</button></div>`
      : `<div class="center"><div class="tarot-row">${[0,1,2].map(i => `<div class="tc"><div class="in"><div class="face back">${ic('star')}</div></div></div>`).join('')}</div><button class="btn indigo big mt4" data-a="newThree">${ic('cards')}開始三牌陣</button></div>`;
  } else if (seg === 'notes'){
    body = `<p class="sm muted">內建完整 78 張：22 張大阿爾克那與 56 張小阿爾克那。點任一張寫下專屬於你的牌義。每一張牌也帶著一個共鳴類別。</p><div class="list mt3">${TAROT.map(c => `<button class="li" data-a="tarotDeckNote" data-n="${c.n}" style="align-items:flex-start"><span class="ico tnum b" style="--ib:var(--c-indigo-bg);--ic:var(--c-indigo-ink)">${c.minor ? ic(c.art) : c.n}</span><span class="grow"><span class="t" style="display:block">${esc(c.zh)} <span class="xs faint">${esc(c.en)}</span></span><span class="s" style="display:block">正：${esc(c.up)}</span><span class="s" style="display:block">逆：${esc(c.rv)}</span>${S.tarotDeckNotes[c.n] ? `<span class="qnote" style="display:block">${esc(S.tarotDeckNotes[c.n])}</span>` : ''}</span></button>`).join('')}</div>`;
  } else if (seg === 'ritual'){
    const recent = [...S.ritualChecks].sort((a, b) => b.at.localeCompare(a.at)).slice(0, 12);
    body = `<div class="list">${S.rituals.map(r => { const doneToday = S.ritualChecks.some(c => c.ritualId === r.id && c.at.slice(0, 10) === new Date().toISOString().slice(0, 10)); return `<div class="li"><span class="ico" style="--ib:var(--c-indigo-bg);--ic:var(--c-indigo-ink)">${ic('moon')}</span><span class="grow"><span class="t wrap" style="display:block">${esc(r.name)}</span><span class="s">建議月相：${esc(r.moon)}</span></span><button class="btn sm ${doneToday ? 'leaf' : 'indigo'}" data-a="ritualCheck" data-id="${r.id}">${doneToday ? ic('check') + '已打卡' : '打卡'}</button><button class="btn icon sm ghost" data-a="crud" data-s="ritual" data-id="${r.id}" aria-label="編輯儀式">${ic('edit')}</button></div>`; }).join('')}</div>
      <button class="add-tile" data-a="crud" data-s="ritual">${ic('plus')}新增儀式</button>
      <div class="sec"><h2>打卡紀錄</h2></div>
      <div class="list">${recent.map(c => `<div class="li"><span class="ico" style="--ib:var(--c-leaf-bg);--ic:var(--c-leaf-ink)">${ic('check')}</span><span class="grow"><span class="t" style="display:block">${esc(c.name)}</span><span class="s tnum">${esc(fmtDT(c.at))} · ${esc(c.moon)}</span></span><button class="btn icon sm ghost" data-a="delRitualCheck" data-id="${c.id}" aria-label="刪除打卡">${ic('trash')}</button></div>`).join('') || `<div class="empty">${ic('moon')}還沒有打卡。</div>`}</div>`;
  } else {
    const hist = S.tarotHistory.slice(0, 30);
    body = `<div class="list">${hist.map(h => `<div class="li" style="align-items:flex-start"><span class="ico" style="--ib:var(--c-indigo-bg);--ic:var(--c-indigo-ink)">${ic('cards')}</span><span class="grow"><span class="t" style="display:block">${h.spread === 'daily' ? '每日一牌' : '三牌陣'} · ${h.cards.map(c => esc(TAROT[c.n].zh) + (c.rev ? '（逆）' : '')).join('、')}</span><span class="s tnum">${esc(fmtDT(h.at))}</span>${h.note ? `<span class="s wrap" style="display:block">${esc(h.note)}</span>` : ''}</span><button class="btn icon sm ghost" data-a="delTarot" data-id="${h.id}" aria-label="刪除紀錄">${ic('trash')}</button></div>`).join('') || `<div class="empty">${ic('cards')}還沒有抽牌紀錄。</div>`}</div>`;
  }
  return `<div class="card indigo tight"><div class="row">${moonSVG(age, 52)}<div class="grow"><div class="b">今天是${moonPhaseName(age)}</div><div class="xs muted tnum">月齡 ${age.toFixed(1)} 天 · 下次新月 ${nextMoonDate(new Date(), 'new').slice(5)} · 滿月 ${nextMoonDate(new Date(), 'full').slice(5)}</div></div></div></div>
  <div class="chips scroll mt3">${[['daily','每日一牌','sun'], ['three','三牌陣','cards'], ['notes','牌義筆記','book'], ['ritual','儀式打卡','moon'], ['history','紀錄','list']].map(([k, l, i]) => `<button class="chip ${seg === k ? 'on' : ''}" data-a="tarotSeg" data-k="${k}">${ic(i)}${l}</button>`).join('')}</div>
  <div class="mt3">${body}</div>`;
}
A.tarotSeg = el => { UI.tarotSeg = el.dataset.k; render(); };
A.drawDaily = el => {
  const c = drawCard(); const h = {id: uid('th'), spread:'daily', date: todayYMD(), cards:[c], note:'', at: nowISO()};
  S.tarotHistory.unshift(h); S.stats.tarotDraws++; save(); sfx('open');
  const card = el.closest('.tc'); card.classList.toggle('rev', c.rev); $('.in', card).innerHTML = tarotFace(TAROT[c.n], c.rev);
  requestAnimationFrame(() => requestAnimationFrame(() => card.classList.add('flipped')));
  setTimeout(() => { checkAchievements(); render(); }, 900);
};
A.newThree = () => { const a = drawCard(), b = drawCard([a.n]), c = drawCard([a.n, b.n]); UI.three = {cards:[a, b, c], flipped:[false, false, false], note:'', saved:''}; sfx('gacha'); render(); };
A.flipThree = el => {
  const t = UI.three, i = +el.dataset.i; if (!t || t.flipped[i]) return;
  if (i > 0 && !t.flipped[i - 1]) return toast('先翻左邊那張喔。');
  t.flipped[i] = true; el.classList.add('flipped'); sfx('open');
  if (t.flipped.every(Boolean)){ const h = {id: uid('th'), spread:'three', date: todayYMD(), cards: t.cards, note:'', at: nowISO()}; S.tarotHistory.unshift(h); t.saved = h.id; S.stats.tarotDraws++; save(); setTimeout(() => { checkAchievements(); render(); }, 850); }
};
CH.tarotNote = el => { const h = S.tarotHistory.find(x => x.id === el.dataset.id); if (h){ h.note = el.value.trim(); save(); toast('筆記存好了。'); } };
CH.threeNote = el => { const t = UI.three; if (!t) return; t.note = el.value.trim(); const h = S.tarotHistory.find(x => x.id === t.saved); if (h){ h.note = t.note; save(); toast('筆記存好了。'); } };
A.tarotDeckNote = el => { const n = +el.dataset.n, c = TAROT[n]; openForm({title:`${c.zh} 的專屬牌義`, icon:'cards', fields:[{k:'note', label:'我的筆記', type:'textarea', ph:'這張牌對我來說代表…'}], value:{note: S.tarotDeckNotes[n] || ''}, onSave:v => { if (v.note) S.tarotDeckNotes[n] = v.note; else delete S.tarotDeckNotes[n]; commit(); }}); };
A.delTarot = el => confirmSoft('刪除這筆抽牌紀錄？', '刪除', () => { S.tarotHistory = S.tarotHistory.filter(h => h.id !== el.dataset.id); commit(); });
A.ritualCheck = el => { const r = S.rituals.find(x => x.id === el.dataset.id); S.ritualChecks.push({id: uid('rc'), ritualId: r.id, name: r.name, moon: moonPhaseName(moonAgeOf(new Date())), at: nowISO()}); award(60, 0); const o = ovById('ro_crystal_01'); if (o) o.currentValue = clamp(o.currentValue + 1, o.min, o.max); commit(); };
A.delRitualCheck = el => { S.ritualChecks = S.ritualChecks.filter(c => c.id !== el.dataset.id); commit(); };
SCHEMA.ritual = {name:'儀式', prefix:'rt', icon:'moon', list:() => S.rituals, defaults:() => ({name:'', moon:'任何月相'}),
  fields:() => [{k:'name', label:'儀式名稱', required:true}, {k:'moon', label:'建議月相', type:'select', options:['任何月相', ...MOON_NAMES]}]};

/* ---------------- Tulpamancy ---------------- */
PAGES.tulpa = {title:'Tulpamancy 空間', icon:'companion', tb:'var(--c-sakura-bg)', tc:'var(--c-sakura-ink)', render:() => viewTulpa()};
function tulpaAva(t, size = 76){ const img = safeImg(t.image); return `<span class="tp-ava" style="width:${size}px;height:${size}px;--tc:${safeColor(t.color)}">${img ? `<img src="${img}" alt="${esc(t.name)} 的立繪">` : `<svg viewBox="0 0 76 76" width="${size * .8}" height="${size * .8}" aria-hidden="true"><circle cx="38" cy="40" r="24" fill="var(--c-surface)"/><circle cx="30" cy="40" r="3" fill="var(--c-ink)"/><circle cx="46" cy="40" r="3" fill="var(--c-ink)"/><path d="M33 48c3 3 7 3 10 0" stroke="var(--c-ink)" stroke-width="2.5" fill="none" stroke-linecap="round"/><circle cx="25" cy="46" r="3.5" fill="#FDC0C7" opacity=".8"/><circle cx="51" cy="46" r="3.5" fill="#FDC0C7" opacity=".8"/><path d="M58 18l1.6 3.4 3.4 1.6-3.4 1.6L58 28l-1.6-3.4-3.4-1.6 3.4-1.6z" fill="#FFF563"/></svg>`}</span>`; }
function sceneArt(color){ return `<svg viewBox="0 0 230 92" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><circle cx="190" cy="24" r="12" fill="#FFF7C2"/><path d="M0 70 Q40 48 80 66 T160 62 T230 58 V92 H0Z" fill="${safeColor(color)}" opacity=".55"/><path d="M0 80 Q60 64 120 78 T230 74 V92 H0Z" fill="${safeColor(color)}" opacity=".85"/><path d="M40 70 l10-20 10 20z M150 66 l8-16 8 16z" fill="#fff" opacity=".7"/></svg>`; }
function viewTulpa(){
  if (!UI.tulpaSel || !S.tulpas.find(t => t.id === UI.tulpaSel)) UI.tulpaSel = S.tulpas[0]?.id || '';
  const t = S.tulpas.find(x => x.id === UI.tulpaSel); const F = S.timers.forcing;
  const days = t && t.birthDate ? Math.max(0, daysBetween(t.birthDate, todayYMD())) : 0;
  const msgs = t ? S.wonderland.dialogues.filter(d => d.tulpaId === t.id).slice(-40) : [];
  return `<div class="hscroll">${S.tulpas.map(x => `<button class="tp ${x.id === UI.tulpaSel ? 'sel' : ''}" style="--tc:${safeColor(x.color)}" data-a="tulpaSel" data-id="${x.id}">${tulpaAva(x)}<span class="b sm ellipsis" style="max-width:120px">${esc(x.name)}</span><span class="bar thin" style="width:100%;--bc:${safeColor(x.color)}"><i style="width:${clamp(x.intimacy, 0, 100)}%"></i></span><span class="xs muted tnum">親密度 ${x.intimacy}</span></button>`).join('')}
    <button class="tp" data-a="crud" data-s="tulpa" style="justify-content:center;border-style:dashed;--tc:var(--c-line-2)"><span class="tp-ava" style="--tc:var(--c-line-2)">${ic('plus')}</span><span class="b sm">新夥伴</span></button></div>
  ${t ? `<div class="card sakura">
    <div class="row between top"><div class="grow"><div class="h1">${esc(t.name)}</div><div class="xs muted tnum">誕生第 ${days} 天 · 陪伴 ${Math.round(t.forcingMinutes)} 分鐘</div></div><button class="btn icon sm ghost" data-a="crud" data-s="tulpa" data-id="${t.id}" aria-label="編輯檔案">${ic('edit')}</button></div>
    <dl class="kv mt3"><dt>外貌</dt><dd>${esc(t.appearance)}</dd><dt>性格</dt><dd>${esc(t.personality)}</dd><dt>聲音</dt><dd>${esc(t.voice)}</dd><dt>喜好</dt><dd>${esc(t.likes)}</dd></dl>
  </div>
  <div class="sec"><h2>Forcing 計時</h2></div>
  <div class="card">
    <div class="seg"><button class="${F.mode === 'active' ? 'on' : ''}" data-a="forceMode" data-k="active" ${F.startAt ? 'disabled' : ''}>${ic('eye')}Active 主動凝視</button><button class="${F.mode === 'passive' ? 'on' : ''}" data-a="forceMode" data-k="passive" ${F.startAt ? 'disabled' : ''}>${ic('coffee')}Passive 掛機陪伴</button></div>
    <div class="center mt3"><div class="tnum b" style="font-size:40px" data-cd="sw:forcing">00:00</div><div class="xs muted">${F.startAt ? `正在和 ${esc((S.tulpas.find(x => x.id === F.tulpaId) || t).name)} 一起` : F.mode === 'active' ? '專心想像對方的樣子、聲音與溫度' : '做自己的事，讓對方在旁邊陪著'}</div></div>
    <div class="btn-row mt3">${F.startAt ? `<button class="btn sakura big" data-a="forceStop">${ic('stop')}結束陪伴</button>` : `<button class="btn sakura big" data-a="forceStart">${ic('play')}開始陪伴</button>`}</div>
  </div>
  <div class="sec"><h2>雙人對話日記</h2></div>
  <div class="card" style="--tc:${safeColor(t.color)}">
    <div class="chat" id="chatBox">${msgs.map(m => `<div class="msg ${m.speaker === 'me' ? 'me' : 'tp'}" data-a="crud" data-s="dialogue" data-id="${m.id}" role="button" tabindex="0">${esc(m.text)}<time class="tnum">${m.speaker === 'me' ? esc(S.profile.nickname) : esc(t.name)} · ${esc(fmtDT(m.at))}</time></div>`).join('') || `<p class="sm muted center">寫下你們的第一句話吧。</p>`}</div>
    <div class="row mt3"><button class="btn sm ${UI.chatAs === 'tulpa' ? 'sakura' : 'soft'}" data-a="chatAs" aria-label="切換發言者">${UI.chatAs === 'tulpa' ? esc(t.name.split(' ')[0]) : '我'}</button><input class="input grow" id="chatInput" maxlength="500" placeholder="${UI.chatAs === 'tulpa' ? '寫下夥伴說的話…' : '想對夥伴說…'}" data-enter="sendChat"><button class="btn icon primary" data-a="sendChat" aria-label="送出">${ic('send')}</button></div>
  </div>` : `<div class="empty mt3">${ic('companion')}還沒有心靈夥伴檔案。</div>`}
  <div class="sec"><h2>Wonderland 幻境</h2><button class="btn sm ghost" data-a="crud" data-s="scene">${ic('plus')}新場景</button></div>
  <div class="hscroll">${S.wonderland.scenes.map(s => `<button class="scene" style="--sc:${safeColor(s.color)}" data-a="crud" data-s="scene" data-id="${s.id}"><div class="art">${sceneArt(s.color)}</div><div style="padding:10px 12px"><div class="b sm">${esc(s.title)}</div><div class="xs muted wrap" style="margin-top:2px">${esc(s.desc)}</div><span class="tag mt2">${esc(s.mood)}</span></div></button>`).join('')}</div>`;
}
A.tulpaSel = el => { UI.tulpaSel = el.dataset.id; render(); };
A.forceMode = el => { S.timers.forcing.mode = el.dataset.k; commit(); };
A.forceStart = () => { const F = S.timers.forcing; F.tulpaId = UI.tulpaSel; F.startAt = nowISO(); sfx('soft'); commit(); };
A.forceStop = () => {
  const F = S.timers.forcing, min = (Date.now() - new Date(F.startAt)) / 60000; const t = S.tulpas.find(x => x.id === F.tulpaId); F.startAt = null;
  if (t){ t.forcingMinutes += min; if (min >= 5) t.intimacy = clamp(t.intimacy + Math.min(5, Math.floor(min / 5)), 0, 100); }
  S.stats.forcingMin += min; if (min >= 1) award(Math.min(200, Math.round(min * 5)), 0);
  commit(); toast(`陪伴了 ${Math.max(1, Math.round(min))} 分鐘。${t ? t.name + ' 很開心。' : ''}`);
};
A.chatAs = () => { UI.chatAs = UI.chatAs === 'tulpa' ? 'me' : 'tulpa'; render(); setTimeout(() => $('#chatInput')?.focus(), 50); };
A.sendChat = () => {
  const inp = $('#chatInput'); const text = inp && inp.value.trim(); if (!text) return;
  S.wonderland.dialogues.push({id: uid('dg'), tulpaId: UI.tulpaSel, speaker: UI.chatAs === 'tulpa' ? 'tulpa' : 'me', text, at: nowISO()});
  if (UI.chatAs === 'tulpa'){ const t = S.tulpas.find(x => x.id === UI.tulpaSel); if (t) t.intimacy = clamp(t.intimacy + 1, 0, 100); }
  sfx('pop'); commit(); const box = $('#chatBox'); if (box) box.scrollTop = box.scrollHeight; setTimeout(() => $('#chatInput')?.focus(), 30);
};
SCHEMA.tulpa = {name:'心靈夥伴', prefix:'tp', icon:'companion', list:() => S.tulpas,
  defaults:() => ({name:'', appearance:'', personality:'', voice:'', likes:'', birthDate: todayYMD(), intimacy:10, color:'#FDC0C7', image:'', forcingMinutes:0}),
  fields:() => [{k:'image', label:'立繪（本機上傳）', type:'image'}, {k:'name', label:'名稱', required:true}, {k:'appearance', label:'外貌', type:'textarea'}, {k:'personality', label:'性格', type:'textarea'}, {k:'voice', label:'聲音聯想'}, {k:'likes', label:'喜好'}, {k:'birthDate', label:'誕生日', type:'date'}, {k:'intimacy', label:'親密度', type:'range', min:0, maxv:100}, {k:'color', label:'代表色', type:'color'}],
  onCreated:n => { UI.tulpaSel = n.id; },
  onDeleted:item => { S.wonderland.dialogues = S.wonderland.dialogues.filter(d => d.tulpaId !== item.id); }};
SCHEMA.scene = {name:'幻境場景', prefix:'wl', icon:'image', list:() => S.wonderland.scenes, defaults:() => ({title:'', desc:'', mood:'安心', color:'#0CC6B8'}),
  fields:() => [{k:'title', label:'場景名稱', required:true}, {k:'desc', label:'描述（感官細節越多越好）', type:'textarea'}, {k:'mood', label:'氛圍', type:'pick', options:['安心','放鬆','好奇','溫暖','清涼','神秘']}, {k:'color', label:'主色', type:'color'}]};
SCHEMA.dialogue = {name:'對話', prefix:'dg', icon:'chat', list:() => S.wonderland.dialogues,
  fields:() => [{k:'speaker', label:'說話的人', type:'pick', options:[{v:'me', l:'我'}, {v:'tulpa', l:'夥伴'}]}, {k:'text', label:'內容', type:'textarea', required:true}, {k:'at', label:'時間', type:'datetime'}]};
