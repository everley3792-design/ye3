/* =====================================================================
   Core: utils · icons · store · audio · router · universal CRUD form
   ===================================================================== */
const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => [...r.querySelectorAll(s)];
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const uid = p => `${p}_${Date.now().toString(36)}${Math.random().toString(36).slice(2, 7)}`;
const nowISO = () => new Date().toISOString();
const todayYMD = () => toYMD(new Date());
const parseYMD = s => { const [y, m, d] = String(s).split('-').map(Number); return new Date(y, (m || 1) - 1, d || 1); };
const clamp = (v, a, b) => Math.min(b, Math.max(a, v));
const num = n => Number(n || 0).toLocaleString('en-US', {maximumFractionDigits: 1});
const money = n => 'NT$' + Math.round(Number(n) || 0).toLocaleString('en-US');
const clone = o => JSON.parse(JSON.stringify(o));
const safeImg = u => (typeof u === 'string' && /^data:image\/(png|jpe?g|webp|gif);base64,[A-Za-z0-9+/=]+$/.test(u)) ? u : '';
const safeColor = c => (typeof c === 'string' && /^#[0-9a-fA-F]{3,8}$/.test(c)) ? c : '#0CC6B8';
const pick = arr => arr[Math.floor(Math.random() * arr.length)];
const WEEK = ['日','一','二','三','四','五','六'];
function fmtDT(iso, withDate = true){
  if (!iso) return '';
  const d = new Date(iso); if (isNaN(d)) return '';
  const t = `${pad2(d.getHours())}:${pad2(d.getMinutes())}`;
  return withDate ? `${d.getMonth() + 1}/${d.getDate()} ${t}` : t;
}
function fmtDate(ymdStr){ const d = parseYMD(ymdStr); return `${d.getMonth() + 1}月${d.getDate()}日（${WEEK[d.getDay()]}）`; }
function mmss(ms){ const s = Math.max(0, Math.ceil(ms / 1000)); const h = Math.floor(s / 3600); const m = Math.floor((s % 3600) / 60); return (h ? h + ':' + pad2(m) : pad2(m)) + ':' + pad2(s % 60); }
function daysBetween(a, b){ return Math.round((parseYMD(b) - parseYMD(a)) / 864e5); }
function rel(iso){ if (!iso) return ''; const diff = (Date.now() - new Date(iso)) / 1000; if (diff < 60) return '剛剛'; if (diff < 3600) return Math.floor(diff / 60) + ' 分鐘前'; if (diff < 86400) return Math.floor(diff / 3600) + ' 小時前'; return Math.floor(diff / 86400) + ' 天前'; }

/* ---------------- Inline SVG icon system (24×24, round caps) ---------------- */
const ICONS = {
  home:'<path d="M4 11.5 12 5l8 6.5"/><path d="M6.5 10v8.5a1 1 0 0 0 1 1h3v-5h3v5h3a1 1 0 0 0 1-1V10"/>',
  flag:'<path d="M6 20.5V4.5"/><path d="M6 5h11l-2.2 3.8L17 12.5H6"/>',
  timer:'<circle cx="12" cy="13.5" r="7"/><path d="M12 13.5V10M10 3h4M18.5 6.5 20 5"/>',
  sparkle:'<path d="M11 3c.8 4.2 2.8 6.2 7 7-4.2.8-6.2 2.8-7 7-.8-4.2-2.8-6.2-7-7 4.2-.8 6.2-2.8 7-7z"/><path d="M19 15.5c.3 1.3.9 1.9 2.2 2.2-1.3.3-1.9.9-2.2 2.2-.3-1.3-.9-1.9-2.2-2.2 1.3-.3 1.9-.9 2.2-2.2z"/>',
  bag:'<path d="M5 8h14l-1.2 11a1.5 1.5 0 0 1-1.5 1.3H7.7A1.5 1.5 0 0 1 6.2 19L5 8z"/><path d="M9 10V7a3 3 0 0 1 6 0v3"/>',
  gacha:'<circle cx="12" cy="9" r="6"/><path d="M6 9h12M8 15v4.5a1 1 0 0 0 1 1h6a1 1 0 0 0 1-1V15"/><circle cx="12" cy="18" r="1"/>',
  calendar:'<rect x="4" y="5.5" width="16" height="14.5" rx="3"/><path d="M4 10h16M8.5 3.5v4M15.5 3.5v4"/>',
  wallet:'<path d="M4 8.5A2.5 2.5 0 0 1 6.5 6H18a2 2 0 0 1 2 2v9.5a2 2 0 0 1-2 2H6.5A2.5 2.5 0 0 1 4 17V8.5z"/><path d="M4 9.5h12M15.5 14h4.5"/>',
  companion:'<path d="M11 19.5s-6.5-3.8-6.5-8.5A3.5 3.5 0 0 1 11 9.1a3.5 3.5 0 0 1 6.5 1.9c0 4.7-6.5 8.5-6.5 8.5z"/><path d="M18 3l.6 1.4 1.4.6-1.4.6L18 7l-.6-1.4L16 5l1.4-.6z"/>',
  bubble:'<path d="M5 6.5A2.5 2.5 0 0 1 7.5 4h9A2.5 2.5 0 0 1 19 6.5v6a2.5 2.5 0 0 1-2.5 2.5H11l-4 3.5V15a2.5 2.5 0 0 1-2-2.5z"/><path d="M9 8.5h6M9 11.5h3.5"/>',
  shield:'<path d="M12 3.5 19 6v5.5c0 4.3-3 7.4-7 9-4-1.6-7-4.7-7-9V6z"/><path d="M9.5 12.5 12 10l2.5 2.5V15h-5z"/>',
  bulb:'<path d="M9.5 17.5h5M10.5 20.5h3"/><path d="M12 3.5a5.5 5.5 0 0 0-3.3 9.9c.6.5 1 1.2 1 2v.1h4.6v-.1c0-.8.4-1.5 1-2A5.5 5.5 0 0 0 12 3.5z"/>',
  gem:'<path d="M7 4h10l3.5 5L12 20.5 3.5 9z"/><path d="M3.5 9h17M9.5 4 8 9l4 11.5L16 9l-1.5-5"/>',
  cards:'<rect x="3.5" y="6.5" width="10" height="14" rx="2" transform="rotate(-10 8.5 13.5)"/><rect x="10" y="3.5" width="10" height="14" rx="2"/><path d="M15 7.5l.8 1.7 1.7.8-1.7.8-.8 1.7-.8-1.7-1.7-.8 1.7-.8z"/>',
  stamp:'<path d="M10 12V8.5a2 2 0 1 1 4 0V12"/><rect x="5" y="12" width="14" height="4.5" rx="1.5"/><path d="M6.5 20h11"/>',
  sliders:'<path d="M4 7h9M17 7h3M4 17h3M11 17h9M4 12h3.5M11.5 12H20"/><circle cx="15" cy="7" r="2"/><circle cx="9" cy="17" r="2"/><circle cx="9.5" cy="12" r="2"/>',
  back:'<path d="M14.5 5.5 8 12l6.5 6.5"/>',
  chev:'<path d="M9.5 5.5 16 12l-6.5 6.5"/>',
  down:'<path d="M5.5 9.5 12 16l6.5-6.5"/>',
  plus:'<path d="M12 5v14M5 12h14"/>',
  minus:'<path d="M5 12h14"/>',
  edit:'<path d="M5 19h3.5L18.5 9a2.1 2.1 0 0 0-3-3L5.5 16z"/><path d="M14 7.5 16.5 10"/>',
  trash:'<path d="M5 7h14M10 7V5h4v2M7 7l1 12a1.5 1.5 0 0 0 1.5 1.3h5A1.5 1.5 0 0 0 16 19l1-12"/>',
  check:'<path d="M5 12.5 10 17.5 19 7"/>',
  x:'<path d="M6.5 6.5l11 11M17.5 6.5l-11 11"/>',
  sound:'<path d="M4.5 9.5h3l4-3.5v12l-4-3.5h-3z"/><path d="M15.5 9a4 4 0 0 1 0 6M18 6.5a7.5 7.5 0 0 1 0 11"/>',
  mute:'<path d="M4.5 9.5h3l4-3.5v12l-4-3.5h-3z"/><path d="M16 9.5l5 5M21 9.5l-5 5"/>',
  door:'<path d="M6.5 20.5V5A1.5 1.5 0 0 1 8 3.5h8A1.5 1.5 0 0 1 17.5 5v15.5"/><path d="M4 20.5h16"/><circle cx="14.5" cy="12.5" r=".9"/><path d="M10 8.5c1.2-1.5 3-1.5 4 0" />',
  umbrella:'<path d="M12 4.5a8 8 0 0 1 8 7.5H4a8 8 0 0 1 8-7.5z"/><path d="M12 12v5.5a2 2 0 0 0 4 0M12 3v1.5"/>',
  leaf:'<path d="M5 19c0-8 5-13.5 14-14 0 9-5.5 14-14 14z"/><path d="M5 19c3-3 6-5.5 9.5-7.5"/>',
  bells:'<path d="M9.5 3.5h5l-1.4 3h-2.2z"/><path d="M10.5 6.5C6.5 8 5 12 5 15c0 3.2 2.8 5.5 7 5.5s7-2.3 7-5.5c0-3-1.5-7-5.5-8.5"/><path d="M12 10.5c-1.8 1.2-2.5 3-2 5 2-.1 3.6-1.3 4.2-3.5"/>',
  ticket:'<path d="M4 8a1.5 1.5 0 0 1 1.5-1.5h13A1.5 1.5 0 0 1 20 8v2a2 2 0 0 0 0 4v2a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 16v-2a2 2 0 0 0 0-4z"/><path d="M14 7v1.5M14 11v2M14 15.5V17"/>',
  moon:'<path d="M19 14.5A7.5 7.5 0 1 1 9.5 5a6 6 0 0 0 9.5 9.5z"/>',
  sun:'<circle cx="12" cy="12" r="4"/><path d="M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6 7 7M17 17l1.4 1.4M5.6 18.4 7 17M17 7l1.4-1.4"/>',
  cloud:'<path d="M7 18.5a4 4 0 0 1-.5-8A5.5 5.5 0 0 1 17 9a4.5 4.5 0 0 1 .5 9.5z"/>',
  rain:'<path d="M7 14.5a3.5 3.5 0 0 1-.4-7A5 5 0 0 1 16 6.5a4 4 0 0 1 .5 8z"/><path d="M8.5 17.5l-1 2.5M12.5 17.5l-1 2.5M16.5 17.5l-1 2.5"/>',
  rainbow:'<path d="M3.5 17a8.5 8.5 0 0 1 17 0M6.5 17a5.5 5.5 0 0 1 11 0M9.5 17a2.5 2.5 0 0 1 5 0"/>',
  storm:'<path d="M7 14a3.5 3.5 0 0 1-.4-7A5 5 0 0 1 16 6a4 4 0 0 1 .5 8"/><path d="M12.5 12 10 16.5h3.5L11 21"/>',
  star:'<path d="M12 4l2.3 4.8 5.2.7-3.8 3.6.9 5.2L12 15.8l-4.6 2.5.9-5.2-3.8-3.6 5.2-.7z"/>',
  heart:'<path d="M12 19.5s-7-4.2-7-9.2A3.8 3.8 0 0 1 12 8a3.8 3.8 0 0 1 7 2.3c0 5-7 9.2-7 9.2z"/>',
  drop:'<path d="M12 4s6 6.5 6 10.5a6 6 0 0 1-12 0C6 10.5 12 4 12 4z"/><path d="M9.5 14.5a2.5 2.5 0 0 0 2.5 2.5"/>',
  flame:'<path d="M12 21c-3.6 0-6-2.4-6-5.6 0-4 4-5.7 4-9.9 2.6 1.4 4 3.6 4 6 1-.5 1.7-1.6 1.9-2.8 1.6 1.5 2.1 3.6 2.1 5.6 0 3.6-2.4 6.7-6 6.7z"/>',
  battery:'<rect x="3" y="7.5" width="15.5" height="9" rx="2.5"/><path d="M21 10.5v3M6.5 10.5v3"/>',
  lock:'<rect x="5" y="10.5" width="14" height="10" rx="2.5"/><path d="M8 10.5V8a4 4 0 0 1 8 0v2.5M12 14.5v2"/>',
  unlock:'<rect x="5" y="10.5" width="14" height="10" rx="2.5"/><path d="M8 10.5V8a4 4 0 0 1 7.7-1.6M12 14.5v2"/>',
  clock:'<circle cx="12" cy="12" r="8"/><path d="M12 7.5V12l3 2"/>',
  play:'<path d="M8 5.5v13l10.5-6.5z"/>',
  pause:'<path d="M8.5 5.5v13M15.5 5.5v13"/>',
  stop:'<rect x="6.5" y="6.5" width="11" height="11" rx="2.5"/>',
  refresh:'<path d="M19 12a7 7 0 1 1-2.1-5"/><path d="M19 4.5v4h-4"/>',
  search:'<circle cx="11" cy="11" r="6"/><path d="M15.5 15.5 20 20"/>',
  folder:'<path d="M4 7.5A1.5 1.5 0 0 1 5.5 6h4l2 2h7A1.5 1.5 0 0 1 20 9.5v8a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 17.5z"/>',
  download:'<path d="M12 4v11M7.5 10.5 12 15l4.5-4.5M5 19.5h14"/>',
  upload:'<path d="M12 15V4M7.5 8.5 12 4l4.5 4.5M5 19.5h14"/>',
  copy:'<rect x="8.5" y="8.5" width="11" height="11.5" rx="2"/><path d="M15.5 8.5V6a2 2 0 0 0-2-2h-7a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h2"/>',
  swirl:'<path d="M12 12.5c0-1 .8-1.5 1.5-1.2.9.4 1.1 1.7.4 2.6-1 1.2-3 1.2-4.1 0-1.4-1.6-1-4.1.8-5.2 2.2-1.3 5.2-.6 6.4 1.7 1.4 2.7.3 6.1-2.5 7.4-3.2 1.5-7.1.2-8.5-3"/>',
  pinwheel:'<path d="M12 12V4a4 4 0 0 1 0 8zM12 12h8a4 4 0 0 1-8 0zM12 12v8a4 4 0 0 1 0-8zM12 12H4a4 4 0 0 1 8 0z"/>',
  paw:'<circle cx="7" cy="10" r="1.6"/><circle cx="10.2" cy="6.8" r="1.6"/><circle cx="13.8" cy="6.8" r="1.6"/><circle cx="17" cy="10" r="1.6"/><path d="M12 11.5c-2.5 0-5 3.2-5 5.3 0 1.5 1.2 2.2 2.5 2.2 1 0 1.6-.5 2.5-.5s1.5.5 2.5.5c1.3 0 2.5-.7 2.5-2.2 0-2.1-2.5-5.3-5-5.3z"/>',
  brush:'<path d="M18.5 4.5 11 12l1.5 1.5L20 6z"/><path d="M10 13c-2.2 0-3.5 1.5-3.5 3.5 0 1.3-.7 2.3-2 3 3.5.6 8-.4 7-5z"/>',
  book:'<path d="M4.5 5.5c2.5-.8 5-.8 7.5.8v13c-2.5-1.6-5-1.6-7.5-.8zM19.5 5.5c-2.5-.8-5-.8-7.5.8v13c2.5-1.6 5-1.6 7.5-.8z"/>',
  chart:'<path d="M5 19.5V11M10 19.5V6M15 19.5v-6M20 19.5v-10"/>',
  dots:'<circle cx="6" cy="12" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="18" cy="12" r="1"/>',
  image:'<rect x="4" y="5" width="16" height="14" rx="3"/><circle cx="9" cy="10" r="1.5"/><path d="M20 15.5 15.5 11 7 19"/>',
  wand:'<path d="M5 19 15.5 8.5"/><path d="M17 3.5v2M20.5 7h-2M19.5 4.5l-1.3 1.3M13.5 4.5l1 1M14 10l-1.5-1.5"/>',
  bolt:'<path d="M13 3.5 6 13h5l-1 7.5L17 11h-5z"/>',
  eye:'<path d="M3 12s3.3-6 9-6 9 6 9 6-3.3 6-9 6-9-6-9-6z"/><circle cx="12" cy="12" r="2.5"/>',
  wind:'<path d="M4 9h10a2.5 2.5 0 1 0-2.5-2.5M4 13h14a2.5 2.5 0 1 1-2.5 2.5M4 17h6"/>',
  gift:'<rect x="4" y="9" width="16" height="4" rx="1"/><path d="M5.5 13v6a1 1 0 0 0 1 1h11a1 1 0 0 0 1-1v-6M12 9v11M12 9c-1.5-3-5-3.5-5-1.5S10 9 12 9zm0 0c1.5-3 5-3.5 5-1.5S14 9 12 9z"/>',
  person:'<circle cx="12" cy="9" r="3.5"/><path d="M5.5 19.5a6.5 6.5 0 0 1 13 0"/>',
  target:'<circle cx="12" cy="12" r="8"/><circle cx="12" cy="12" r="4"/><circle cx="12" cy="12" r=".8"/>',
  list:'<path d="M9 7h10M9 12h10M9 17h10M5 7h.01M5 12h.01M5 17h.01"/>',
  hourglass:'<path d="M7 4h10M7 20h10"/><path d="M8 4c0 4.5 8 4 8 8s-8 3.5-8 8M16 4c0 4.5-8 4-8 8s8 3.5 8 8"/>',
  bell:'<path d="M6.5 16.5h11l-1.5-2V11a4 4 0 0 0-8 0v3.5z"/><path d="M10.5 19a1.5 1.5 0 0 0 3 0"/>',
  globe:'<circle cx="12" cy="12" r="8"/><path d="M4 12h16M12 4c2.5 2.5 3.5 5 3.5 8s-1 5.5-3.5 8c-2.5-2.5-3.5-5-3.5-8s1-5.5 3.5-8z"/>',
  chat:'<path d="M4.5 6.5a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2H10l-3 2.5v-2.5a2 2 0 0 1-2.5-2z"/><path d="M16.5 9h1a2 2 0 0 1 2 2v4a2 2 0 0 1-2 2v2l-2.5-2h-3.5a2 2 0 0 1-2-1.5"/>',
  send:'<path d="M4.5 12 19.5 5l-4 14-3.5-5.5z"/><path d="M12 13.5 19.5 5"/>',
  filter:'<path d="M4.5 6h15l-6 7v5l-3 1.5V13z"/>',
  feather:'<path d="M19 5c-6 0-11 4-11 11v3.5"/><path d="M8 16c5 0 10-3 11-11"/><path d="M11 12h4"/>',
  coffee:'<path d="M5 9.5h11v4a5 5 0 0 1-5 5h-1a5 5 0 0 1-5-5z"/><path d="M16 10.5h1.5a2 2 0 0 1 0 4H16M8 3.5c-.8 1 .8 2-.1 3M11.5 3.5c-.8 1 .8 2-.1 3"/>',
  bed:'<path d="M3.5 18.5V8M3.5 14h17v4.5M20.5 14v-2.5a2.5 2.5 0 0 0-2.5-2.5h-7v5"/><circle cx="7" cy="11.5" r="1.8"/>',
  hotel:'<rect x="5" y="4" width="14" height="16.5" rx="2"/><path d="M9 8h2M13 8h2M9 11.5h2M13 11.5h2M10 20.5v-4h4v4"/>',
  noodle:'<path d="M4 11.5h16a8 8 0 0 1-16 0z"/><path d="M8 11.5V5M11 11.5V4M14.5 5.5 20 3"/>',
  gamepad:'<path d="M7 8h10a4 4 0 0 1 3.9 4.9l-.8 3.6a2.2 2.2 0 0 1-3.8 1L14.6 16H9.4l-1.7 1.5a2.2 2.2 0 0 1-3.8-1L3.1 13A4 4 0 0 1 7 8z"/><path d="M8 11v3M6.5 12.5h3M15.5 12h.01M17.5 13.5h.01"/>',
  ear:'<path d="M8 15c0-4 1-8 5-8a4 4 0 0 1 4 4c0 2.5-2.5 3-2.5 5.5a3 3 0 0 1-5.5 1.5"/><path d="M11 11.5a2 2 0 0 1 3 1.5"/>'
};
function ic(name, cls = ''){
  return `<svg class="${cls}" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${ICONS[name] || ICONS.sparkle}</svg>`;
}

/* ---------------- Store ---------------- */
/* 讀檔、存檔、遷移、快照都在 persist.js */
let S = loadState();
function commit(){ save(); checkAchievements(); render(); }

/* Daily rollover: 不扣分、不歸零，只把每日項目溫柔地放回清單 */
function dailyRollover(){
  const today = todayYMD();
  if (S.meta.lastDay === today) return;
  S.quests.forEach(q => {
    if ((q.tier === 'daily' || q.tier === 'low') && q.status !== 'todo'){ q.status = 'todo'; (q.subtasks || []).forEach(s => s.done = false); }
  });
  S.selfCareTiers.forEach(t => { if (t.lastDoneDate !== today) t.steps.forEach(s => s.done = false); });
  S.meta.lastDay = today;
  save();
}

/* ---------------- Audio (Web Audio synth, zero files) ---------------- */
const AU = { ctx:null, master:null, amb:null, ambKind:'' };
function ac(){
  if (!AU.ctx){
    const C = window.AudioContext || window.webkitAudioContext; if (!C) return null;
    AU.ctx = new C(); AU.master = AU.ctx.createGain(); AU.master.gain.value = .55; AU.master.connect(AU.ctx.destination);
  }
  if (AU.ctx.state === 'suspended') AU.ctx.resume();
  return AU.ctx;
}
function tone(f, t, dur, {type = 'sine', vol = .15, attack = .004, to = null} = {}){
  const c = AU.ctx, o = c.createOscillator(), g = c.createGain();
  o.type = type; o.frequency.setValueAtTime(f, t); if (to) o.frequency.exponentialRampToValueAtTime(to, t + dur * .8);
  g.gain.setValueAtTime(0.0001, t); g.gain.exponentialRampToValueAtTime(vol, t + attack); g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
  o.connect(g); g.connect(AU.master); o.start(t); o.stop(t + dur + .05);
}
function xylo(f, t, vol = .16){ tone(f, t, .45, {vol}); tone(f * 4, t, .09, {vol: vol * .35}); tone(f * 2.01, t, .2, {vol: vol * .2, type:'triangle'}); }
function noiseBurst(t, dur, vol = .08, freq = 1200){
  const c = AU.ctx, len = Math.floor(c.sampleRate * dur), b = c.createBuffer(1, len, c.sampleRate), d = b.getChannelData(0);
  for (let i = 0; i < len; i++) d[i] = (Math.random() * 2 - 1) * (1 - i / len);
  const s = c.createBufferSource(), f = c.createBiquadFilter(), g = c.createGain();
  f.type = 'bandpass'; f.frequency.value = freq; g.gain.value = vol; s.buffer = b; s.connect(f); f.connect(g); g.connect(AU.master); s.start(t);
}
function sfx(name){
  if (!S.settings.sound) return; const c = ac(); if (!c) return; const t = c.currentTime;
  switch (name){
    case 'tap': tone(1320, t, .07, {vol:.05}); break;
    case 'pop': tone(320, t, .14, {vol:.12, to:980}); break;
    case 'coin': xylo(1318.5, t); xylo(1760, t + .09); break;
    case 'xylo': [1046.5, 1318.5, 1568].forEach((f, i) => xylo(f, t + i * .09, .12)); break;
    case 'chord': [523.25, 659.25, 783.99, 1046.5].forEach((f, i) => tone(f, t + i * .05, 1.6, {type:'triangle', vol:.06, attack:.15})); break;
    case 'stamp': noiseBurst(t, .12, .18, 220); xylo(784, t + .06, .14); break;
    case 'gacha': for (let i = 0; i < 6; i++) noiseBurst(t + i * .08, .05, .06, 2400 + i * 200); break;
    case 'open': [784, 988, 1175, 1568, 1976].forEach((f, i) => xylo(f, t + i * .07, .1)); break;
    case 'soft': xylo(880, t, .1); xylo(1174.7, t + .14, .09); break;
    case 'drop': tone(900, t, .2, {vol:.1, to:300}); break;
    case 'cursor': tone(1760, t, .045, {vol:.035, type:'triangle'}); break;
    case 'appopen': tone(520, t, .12, {vol:.1, to:1040}); xylo(1568, t + .08, .08); break;
    case 'back': tone(700, t, .12, {vol:.09, to:330}); break;
    case 'ring': [659, 880, 1175].forEach((f, i) => xylo(f, t + i * .05, .08)); break;
    case 'fanfare': [784, 988, 1175, 1568].forEach((f, i) => xylo(f, t + i * .11, .13)); [523.25, 659.25, 783.99].forEach(f => tone(f, t + .45, 1.2, {type:'triangle', vol:.06, attack:.05})); break;
  }
}
/* Babble voice：每個字一個短促的母音音節，音高依字元雜湊，聽起來像小動物說話 */
function babble(ch, base = 260){
  if (!S.settings.sound || !S.settings.voice || /[\s，。、！？…「」『』（）：；,.!?()~—\-]/.test(ch)) return;
  const c = ac(); if (!c) return; const t = c.currentTime;
  const code = ch.codePointAt(0); const f = base * Math.pow(2, ((code * 7) % 9) / 12);
  const o = c.createOscillator(), bp = c.createBiquadFilter(), g = c.createGain();
  o.type = 'square'; o.frequency.setValueAtTime(f * 1.15, t); o.frequency.exponentialRampToValueAtTime(f, t + .05);
  bp.type = 'bandpass'; bp.frequency.value = 900 + (code % 5) * 260; bp.Q.value = 2.2;
  g.gain.setValueAtTime(0.0001, t); g.gain.exponentialRampToValueAtTime(.06, t + .008); g.gain.exponentialRampToValueAtTime(0.0001, t + .07);
  o.connect(bp); bp.connect(g); g.connect(AU.master); o.start(t); o.stop(t + .09);
}
function buzz(ms = 8){ if (S.settings.haptics && navigator.vibrate) try { navigator.vibrate(ms); } catch (e) {} }
function startAmbient(kind){
  stopAmbient(); const c = ac(); if (!c || !kind || kind === 'off') return;
  const len = c.sampleRate * 3, buf = c.createBuffer(1, len, c.sampleRate), d = buf.getChannelData(0);
  let last = 0;
  const brownish = kind === 'wind' || kind === 'brown' || kind === 'fire' || kind === 'forest';
  for (let i = 0; i < len; i++){ const w = Math.random() * 2 - 1; if (brownish){ last = (last + .02 * w) / 1.02; d[i] = last * 3.5; } else d[i] = w; }
  const src = c.createBufferSource(); src.buffer = buf; src.loop = true;
  const g = c.createGain(); const nodes = [src, g];
  if (kind === 'brown' || kind === 'fire'){
    const lp = c.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = kind === 'fire' ? 900 : 380;
    g.gain.value = kind === 'fire' ? .22 : .38; src.connect(lp); lp.connect(g); nodes.push(lp);
  } else if (kind === 'stream'){
    const bp = c.createBiquadFilter(); bp.type = 'bandpass'; bp.frequency.value = 1400; bp.Q.value = .7;
    const lfo = c.createOscillator(), lg = c.createGain(); lfo.frequency.value = .35; lg.gain.value = 500; lfo.connect(lg); lg.connect(bp.frequency); lfo.start();
    g.gain.value = .16; src.connect(bp); bp.connect(g); nodes.push(bp, lfo, lg);
  } else if (kind === 'forest'){
    const lp = c.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 700;
    g.gain.value = .14; src.connect(lp); lp.connect(g); nodes.push(lp);
  } else if (kind === 'rain'){
    const hp = c.createBiquadFilter(); hp.type = 'highpass'; hp.frequency.value = 900;
    const lp = c.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 6500;
    g.gain.value = .09; src.connect(hp); hp.connect(lp); lp.connect(g); nodes.push(hp, lp);
  } else {
    const lp = c.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 500;
    const lfo = c.createOscillator(), lg = c.createGain(); lfo.frequency.value = .07; lg.gain.value = 260; lfo.connect(lg); lg.connect(lp.frequency); lfo.start();
    g.gain.value = .32; src.connect(lp); lp.connect(g); nodes.push(lp, lfo, lg);
  }
  g.connect(AU.master); src.start();
  let drip = null;
  if (kind === 'rain') drip = setInterval(() => { if (Math.random() < .5) tone(1800 + Math.random() * 1600, c.currentTime, .06, {vol:.015, to:600}); }, 260);
  if (kind === 'fire') drip = setInterval(() => { if (Math.random() < .55){ const t = c.currentTime; tone(160 + Math.random() * 500, t, .03, {vol:.03, to:80}); if (Math.random() < .3) tone(900 + Math.random() * 900, t + .02, .02, {vol:.012, to:300}); } }, 140);
  if (kind === 'forest') drip = setInterval(() => { if (Math.random() < .18){ const t = c.currentTime, f = 2600 + Math.random() * 1400, n = 2 + Math.floor(Math.random() * 3); for (let i = 0; i < n; i++) tone(f + Math.random() * 300, t + i * .11, .08, {vol:.02, to:f * 1.25}); } }, 700);
  AU.amb = {nodes, drip}; AU.ambKind = kind;
}
function stopAmbient(){
  if (!AU.amb) return;
  AU.amb.nodes.forEach(n => { try { n.stop && n.stop(); } catch (e) {} try { n.disconnect(); } catch (e) {} });
  clearInterval(AU.amb.drip); AU.amb = null; AU.ambKind = '';
}

/* ---------------- UI state (session only) ---------------- */
const UI = {
  tab:'home', stack:[], seg:{quests:'guild', manifest:'override', shop:'shop'},
  focusCard:0, homeAff:'', questTier:'daily', domain:'all', view3D:null, homePage:0,
  cal:{view:'month', cursor:todayYMD(), sel:todayYMD()},
  wallet:{seg:'tx', q:'', type:'all', mood:'all'},
  gacha:'universe_hint', affFolder:'all', affFav:false,
  shiftSeg:'scripts', shiftFolder:'all', tarotSeg:'daily', three:null,
  tulpaSel:'', pinOk:false, pinBuf:'', ocRoll:null, passEdit:false, unreadAff:0, lastKey:'', anim:''
};
const ENERGY = {
  low:{name:'低電量求生模式', short:'低電量', icon:'battery', tip:'今天只要活著、喝水、做一件 1 分鐘小事，就已經是滿分。'},
  steady:{name:'穩定推進模式', short:'平穩', icon:'leaf', tip:'照著自己的節奏，一步一步就好。'},
  surge:{name:'躁期能量導流模式', short:'能量導流', icon:'flame', tip:'把滿出來的能量導進創作，花錢的念頭先交給冷靜箱。'}
};

/* ---------------- Sheets & overlays ---------------- */
const SHEETS = [];
let PHONE, MAIN, TOP, NAV, HAND;
function sheet(html, {cls = '', onClose} = {}){
  const w = document.createElement('div'); w.className = 'sheet-wrap';
  w.innerHTML = `<div class="scrim" data-a="closeSheet"></div><div class="sheet ${cls}" role="dialog" aria-modal="true"><div class="grabber"></div>${html}</div>`;
  PHONE.appendChild(w); requestAnimationFrame(() => w.classList.add('open'));
  SHEETS.push({w, onClose}); return w;
}
function closeSheet(){
  const s = SHEETS.pop(); if (!s) return;
  s.w.classList.remove('open'); setTimeout(() => s.w.remove(), 300); s.onClose && s.onClose();
}
function overlay(html, cls){
  const o = document.createElement('div'); o.className = 'overlay ' + cls; o.innerHTML = html;
  PHONE.appendChild(o); requestAnimationFrame(() => o.classList.add('open')); return o;
}
function closeOverlay(o){ if (!o) return; o.classList.remove('open'); setTimeout(() => o.remove(), 350); }

/* =====================================================================
   Dialogue system：打字機逐字出現 + 小動物語音 + ▼ 點擊繼續 + 右側選項
   ===================================================================== */
const DLG = {q:[], cur:null};
const WHO_COLOR = {'Lifa':'#F5A951','宇宙暗示':'#A9A0EC','任務公會':'#3CC7B5','番茄鐘結算':'#F5A951','起步鐘':'#F8D74A','冷靜願望箱':'#8EDCF0','安全屋':'#7BC560','印章護照':'#C99A5B','接案帳本':'#EDC23A','計時器':'#F5A951','冷靜小幫手':'#8EDCF0','安全底線':'#7BC560','避難空間':'#4CC4C9','兌換成功':'#F7B6C6'};
function say(text, {who = 'Lifa', choices = null, color, voice = 260} = {}){
  return new Promise(res => { DLG.q.push({pages: Array.isArray(text) ? text : [text], who, choices, color, voice, res}); if (!DLG.cur) dlgNext(); });
}
function dlgNext(){
  const L = $('#dlg');
  const d = DLG.q.shift(); DLG.cur = d || null;
  if (!d){ L.classList.remove('on'); L.innerHTML = ''; return; }
  d.page = 0; L.classList.add('on'); dlgPage();
}
function dlgPage(){
  const d = DLG.cur, L = $('#dlg'); const txt = String(d.pages[d.page]); const last = d.page === d.pages.length - 1;
  L.innerHTML = `<div class="dlg-scrim" data-a="dlgTap"></div>${d.who ? `<div class="dlg ${last && d.choices ? 'ask' : ''}" data-a="dlgTap" role="dialog" aria-live="polite"><span class="who" style="--nc:${safeColor(d.color || WHO_COLOR[d.who] || '#F5A951')}">${esc(d.who)}</span>` : `<div class="dlg ${last && d.choices ? 'ask' : ''}" data-a="dlgTap" role="dialog" aria-live="polite">`}<p></p><span class="nx"></span></div>`;
  const p = $('.dlg p', L); d.typing = true; let i = 0; const chars = [...txt];
  const step = () => {
    if (!d.typing) return;
    if (i >= chars.length){ d.typing = false; dlgDone(); return; }
    p.textContent += chars[i]; if (i % 1 === 0) babble(chars[i], d.voice); i++;
    d.timer = setTimeout(step, /[，。！？…]/.test(chars[i - 1]) ? 140 : 32);
  };
  d.full = txt; step();
}
function dlgDone(){
  const d = DLG.cur, L = $('#dlg'); if (!d) return;
  $('.dlg', L).classList.add('done'); $('.dlg p', L).textContent = d.full;
  if (d.page === d.pages.length - 1 && d.choices){
    if (!$('.choices', L)){
      const box = document.createElement('div'); box.className = 'choices'; box.setAttribute('role', 'menu');
      box.innerHTML = d.choices.map((c, i) => `<button role="menuitem" class="${i === 0 ? 'on' : ''}" data-a="dlgPick" data-i="${i}">${esc(c)}</button>`).join('');
      L.appendChild(box); d.sel = 0; setTimeout(() => box.querySelector('button')?.focus({preventScroll:true}), 30);
    }
  }
}
function dlgAdvance(){
  const d = DLG.cur; if (!d) return;
  if (d.typing){ d.typing = false; clearTimeout(d.timer); dlgDone(); return; }
  if (d.page < d.pages.length - 1){ d.page++; sfx('cursor'); dlgPage(); return; }
  if (d.choices) return;
  d.res(null); sfx('cursor'); dlgNext();
}
function dlgPick(i){ const d = DLG.cur; if (!d) return; sfx('pop'); buzz(); const r = d.res; dlgNext(); r(i); }
function dlgMove(dir){ const L = $('#dlg .choices'); if (!L) return false; const bs = $$('button', L); const d = DLG.cur; d.sel = (d.sel + dir + bs.length) % bs.length; bs.forEach((b, i) => b.classList.toggle('on', i === d.sel)); bs[d.sel].focus({preventScroll:true}); sfx('cursor'); moveHand(bs[d.sel]); return true; }

/* 對話相容層：有選項 → 對話泡泡＋選項；沒有選項 → 頂部小橫幅 */
function nook({text, who = 'Lifa', actions = [], icon}){
  if (actions && actions.length){
    const labels = actions.map(a => a.label); if (actions.length === 1) labels.push('先這樣就好');
    say(text, {who, choices: labels}).then(i => { const a = actions[i]; a && a.fn && a.fn(); });
    return;
  }
  banner(text, who, icon);
}
function banner(text, who = '', icon = 'leaf'){
  const L = $('#banners'); if (!L) return;
  const el = document.createElement('div'); el.className = 'banner'; el.setAttribute('role', 'status');
  el.innerHTML = `<span class="bi">${ic(icon)}</span><span class="bt">${who ? `<span class="bw">${esc(who)}</span>` : ''}${esc(text)}</span>`;
  L.appendChild(el); while (L.children.length > 2) L.firstChild.remove();
  setTimeout(() => { el.classList.add('out'); setTimeout(() => el.remove(), 320); }, 3400);
}
const toast = (text, who) => banner(text, who);

/* 「你得到了…！」展示 */
function itemGet({icon = 'gift', color = '#FCE56B', title, sub = '', who = 'Lifa'}){
  const o = overlay(`<div class="rays"></div>${sparkles(16)}<div class="orb" style="--ig:${safeColor(color)}">${ic(icon)}</div><div class="cap">${esc(title)}</div>`, 'itemget');
  sfx('fanfare'); buzz(20);
  return new Promise(res => setTimeout(() => say([`你得到了「${title}」！${sub ? '\n' + sub : ''}`], {who}).then(() => { closeOverlay(o); res(); }), 650));
}

/* Gentle confirm → 對話選項 */
function confirmSoft(text, okLabel, fn){ say(text, {who:'Lifa', choices:[okLabel, '再想想']}).then(i => { if (i === 0) fn(); }); }
let CONFIRM_FN = null;

/* Floating reward FX */
let lastPt = {x:195, y:420};
function floatFx(html, cls = ''){
  for (let i = 0; i < 1; i++){
    const f = document.createElement('div'); f.className = 'floater ' + cls; f.innerHTML = html;
    f.style.left = lastPt.x + 'px'; f.style.top = (lastPt.y - 20) + 'px'; f.style.setProperty('--dx', ((Math.random() * 40) - 20) + 'px');
    PHONE.appendChild(f); setTimeout(() => f.remove(), 1300);
  }
}
function award(bells = 0, tickets = 0){
  S.profile.bells += bells; S.profile.tickets += tickets;
  if (bells) floatFx(`${ic('bells')}+${bells}`); buzz(12);
  if (tickets) setTimeout(() => floatFx(`${ic('ticket')}+${tickets}`, 'star'), 160);
  for (let i = 0; i < 3; i++) setTimeout(() => floatFx(ic('star'), 'star'), 80 + i * 90);
  sfx('coin'); burst(lastPt.x, lastPt.y, bells >= 50 || tickets ? 22 : 12);
}


/* ---------------- Image compression (keeps localStorage healthy) ---------------- */
function compressImage(file, max = 360, q = .82){
  return new Promise((res, rej) => {
    if (!file || !/^image\//.test(file.type)) return rej(new Error('type'));
    if (file.size > 12 * 1024 * 1024) return rej(new Error('size'));
    const r = new FileReader();
    r.onload = () => { const img = new Image(); img.onload = () => {
      const s = Math.min(1, max / Math.max(img.width, img.height)); const cv = document.createElement('canvas');
      cv.width = Math.round(img.width * s); cv.height = Math.round(img.height * s);
      const cx = cv.getContext('2d'); cx.fillStyle = '#fff'; cx.fillRect(0, 0, cv.width, cv.height); cx.drawImage(img, 0, 0, cv.width, cv.height);
      res(cv.toDataURL('image/jpeg', q)); }; img.onerror = rej; img.src = r.result; };
    r.onerror = rej; r.readAsDataURL(file);
  });
}

/* =====================================================================
   Universal CRUD form generator
   field types: text textarea number range select pick chips toggle date time datetime color lines sublist image
   ===================================================================== */
function optList(o){ return (typeof o === 'function' ? o() : o).map(x => typeof x === 'object' ? x : {v:x, l:x}); }
function isoToLocal(iso){ if (!iso) return ''; const d = new Date(iso); if (isNaN(d)) return ''; return `${toYMD(d)}T${pad2(d.getHours())}:${pad2(d.getMinutes())}`; }
function fieldHTML(f, v){
  const id = 'f_' + f.k, lab = `<span>${esc(f.label)}</span>`, hint = f.hint ? `<small>${esc(f.hint)}</small>` : '';
  const ph = f.ph ? ` placeholder="${esc(f.ph)}"` : '';
  if (v === undefined || v === null) v = f.def ?? '';
  switch (f.type){
    case 'textarea': return `<label class="field" data-f="${f.k}">${lab}<textarea id="${id}" name="${f.k}" maxlength="${f.max || 2000}"${ph}>${esc(v)}</textarea>${hint}</label>`;
    case 'number': return `<label class="field" data-f="${f.k}">${lab}<input id="${id}" name="${f.k}" type="number" inputmode="decimal" step="${f.step ?? 'any'}" ${f.min !== undefined ? `min="${f.min}"` : ''} ${f.maxv !== undefined ? `max="${f.maxv}"` : ''} value="${esc(v)}"${ph}>${hint}</label>`;
    case 'range': { const p = ((v - f.min) / (f.maxv - f.min)) * 100; return `<label class="field" data-f="${f.k}"><span class="row between">${esc(f.label)}<b class="tnum" data-out="${f.k}">${esc(v)}</b></span><input id="${id}" name="${f.k}" type="range" min="${f.min}" max="${f.maxv}" step="${f.step || 1}" value="${esc(v)}" style="--p:${p}%">${hint}</label>`; }
    case 'select': return `<label class="field" data-f="${f.k}">${lab}<select id="${id}" name="${f.k}">${optList(f.options).map(o => `<option value="${esc(o.v)}" ${String(o.v) === String(v) ? 'selected' : ''}>${esc(o.l)}</option>`).join('')}</select>${hint}</label>`;
    case 'pick': case 'chips': {
      const vals = f.type === 'chips' ? (Array.isArray(v) ? v : []) : [v];
      return `<div class="field" data-f="${f.k}">${lab}<div class="chips" data-chips="${f.k}" data-mode="${f.type}">${optList(f.options).map(o => `<button type="button" class="chip ${vals.map(String).includes(String(o.v)) ? 'on' : ''}" data-fchip="${esc(o.v)}">${o.c ? `<i class="cdot" style="--cc:${safeColor(o.c)}"></i>` : ''}${esc(o.l)}</button>`).join('')}</div>${hint}</div>`;
    }
    case 'toggle': return `<div class="field" data-f="${f.k}"><div class="toggle-row"><span class="b sm">${esc(f.label)}</span><label class="switch"><input type="checkbox" name="${f.k}" ${v ? 'checked' : ''} aria-label="${esc(f.label)}"><i></i></label></div>${hint}</div>`;
    case 'date': return `<label class="field" data-f="${f.k}">${lab}<input id="${id}" name="${f.k}" type="date" value="${esc(v)}">${hint}</label>`;
    case 'time': return `<label class="field" data-f="${f.k}">${lab}<input id="${id}" name="${f.k}" type="time" value="${esc(v)}">${hint}</label>`;
    case 'datetime': return `<label class="field" data-f="${f.k}">${lab}<input id="${id}" name="${f.k}" type="datetime-local" value="${esc(isoToLocal(v))}">${hint}</label>`;
    case 'color': { const c = safeColor(v || PALETTE[0]); return `<div class="field" data-f="${f.k}">${lab}<div class="color-pick" data-color="${f.k}">${PALETTE.map(p => `<button type="button" class="${p.toLowerCase() === c.toLowerCase() ? 'on' : ''}" style="--sw:${p}" data-sw="${p}" aria-label="顏色 ${p}"></button>`).join('')}<input type="color" name="${f.k}" value="${c.length === 7 ? c : '#0cc6b8'}" aria-label="自訂顏色"></div></div>`; }
    case 'lines': return `<label class="field" data-f="${f.k}">${lab}<textarea id="${id}" name="${f.k}" rows="4"${ph}>${esc((v || []).join('\n'))}</textarea><small>${esc(f.hint || '一行一項')}</small></label>`;
    case 'sublist': return `<label class="field" data-f="${f.k}">${lab}<textarea id="${id}" name="${f.k}" rows="4"${ph}>${esc((v || []).map(s => s.text).join('\n'))}</textarea><small>${esc(f.hint || '一行一個步驟，1～5 分鐘的小步驟最好')}</small></label>`;
    case 'image': { const src = safeImg(v); return `<div class="field" data-f="${f.k}">${lab}<div class="img-field"><div class="img-prev" data-imgprev="${f.k}">${src ? `<img src="${src}" alt="">` : ic('image')}</div><div class="col"><span class="btn sm filebtn">${ic('upload')}選擇圖片<input type="file" accept="image/*" name="${f.k}"></span><button type="button" class="btn sm ghost" data-clearimg="${f.k}">${ic('trash')}移除</button></div></div><small>會自動壓縮成小尺寸，只存在這台裝置。</small></div>`; }
    default: return `<label class="field" data-f="${f.k}">${lab}<input id="${id}" name="${f.k}" type="text" maxlength="${f.max || 200}" value="${esc(v)}"${ph}>${hint}</label>`;
  }
}
function readField(form, f, imgs, orig){
  const el = form.elements[f.k];
  switch (f.type){
    case 'number': { const n = parseFloat(el.value); return isNaN(n) ? (f.def ?? 0) : n; }
    case 'range': return parseFloat(el.value);
    case 'toggle': return !!el.checked;
    case 'pick': { const on = form.querySelector(`[data-chips="${f.k}"] .chip.on`); return on ? on.dataset.fchip : (f.def ?? ''); }
    case 'chips': return $$(`[data-chips="${f.k}"] .chip.on`, form).map(c => c.dataset.fchip);
    case 'datetime': return el.value ? new Date(el.value).toISOString() : nowISO();
    case 'color': return safeColor(el.value);
    case 'lines': return el.value.split('\n').map(s => s.trim()).filter(Boolean);
    case 'sublist': { const prev = orig || []; return el.value.split('\n').map(s => s.trim()).filter(Boolean).map(t => { const p = prev.find(x => x.text === t); return p ? p : {id: uid('st'), text: t, done: false}; }); }
    case 'image': return f.k in imgs ? imgs[f.k] : (orig || '');
    default: return el.value.trim();
  }
}
function openForm({title, icon = 'edit', fields, value = {}, onSave, onDelete, saveLabel = '儲存', note = ''}){
  const imgs = {};
  const w = sheet(`<div class="sheet-head"><h3>${ic(icon)}<span class="ellipsis">${esc(title)}</span></h3><button class="btn icon sm ghost" data-a="closeSheet" aria-label="關閉">${ic('x')}</button></div>
    ${note ? `<p class="sm muted" style="margin:-4px 0 12px">${esc(note)}</p>` : ''}
    <form class="form" novalidate>${fields.map(f => fieldHTML(f, value[f.k])).join('')}
    <div class="form-actions">${onDelete ? `<button type="button" class="btn ghost" data-role="del">${ic('trash')}刪除</button>` : ''}<button type="submit" class="btn primary grow">${ic('check')}${esc(saveLabel)}</button></div></form>`, {cls:'form-sheet'});
  const form = $('form', w);
  form.addEventListener('input', e => {
    const t = e.target;
    if (t.type === 'range'){ const o = form.querySelector(`[data-out="${t.name}"]`); if (o) o.textContent = t.value; t.style.setProperty('--p', ((t.value - t.min) / (t.max - t.min) * 100) + '%'); }
    if (t.type === 'color'){ $$(`[data-color="${t.name}"] button`, form).forEach(b => b.classList.remove('on')); }
  });
  form.addEventListener('change', async e => {
    const t = e.target; if (t.type !== 'file') return;
    try { const url = await compressImage(t.files[0]); imgs[t.name] = url; form.querySelector(`[data-imgprev="${t.name}"]`).innerHTML = `<img src="${url}" alt="">`; }
    catch (err) { toast(err.message === 'size' ? '這張圖太大了，換一張 12MB 以下的吧。' : '這個檔案好像不是圖片喔。'); }
  });
  form.addEventListener('click', e => {
    const chip = e.target.closest('[data-fchip]');
    if (chip){ e.preventDefault(); const box = chip.parentElement; if (box.dataset.mode === 'pick') $$('.chip', box).forEach(c => c.classList.toggle('on', c === chip)); else chip.classList.toggle('on'); sfx('tap'); return; }
    const sw = e.target.closest('[data-sw]');
    if (sw){ e.preventDefault(); const box = sw.parentElement; $$('button', box).forEach(b => b.classList.toggle('on', b === sw)); box.querySelector('input[type=color]').value = sw.dataset.sw.toLowerCase(); return; }
    const cl = e.target.closest('[data-clearimg]');
    if (cl){ e.preventDefault(); imgs[cl.dataset.clearimg] = ''; form.querySelector(`[data-imgprev="${cl.dataset.clearimg}"]`).innerHTML = ic('image'); return; }
    if (e.target.closest('[data-role="del"]')){ e.preventDefault(); confirmSoft('刪除後就不會出現在清單裡了（備份檔中仍可還原）。', '刪除', () => { onDelete(); closeSheet(); }); }
  });
  form.addEventListener('submit', e => {
    e.preventDefault(); const out = {}; let bad = null;
    for (const f of fields){ out[f.k] = readField(form, f, imgs, value[f.k]); if (f.required && (out[f.k] === '' || (Array.isArray(out[f.k]) && !out[f.k].length))) bad = bad || f.k; }
    if (bad){ const fe = form.querySelector(`[data-f="${bad}"]`); fe.classList.remove('err'); void fe.offsetWidth; fe.classList.add('err'); fe.scrollIntoView({block:'center', behavior:'smooth'}); return; }
    if (onSave(out) !== false){ closeSheet(); sfx('xylo'); }
  });
  setTimeout(() => { const first = form.querySelector('input[type=text],textarea'); if (first && !first.value && window.matchMedia('(pointer:fine)').matches) first.focus(); }, 320);
  return w;
}

/* Schema-driven CRUD: SCHEMA[key] = {name, prefix, list(pid), fields(pid,item), defaults(pid), onSaved?, onDeleted?} */
const SCHEMA = {};
function crud(key, id, pid, preset = {}){
  const sc = SCHEMA[key]; if (!sc) return;
  const list = sc.list(pid); const item = id ? list.find(x => x.id === id) : null;
  if (id && !item) return;
  const value = item ? item : {...(sc.defaults ? sc.defaults(pid) : {}), ...preset};
  openForm({
    title: (item ? '編輯' : '新增') + sc.name, icon: sc.icon || 'edit', note: sc.note || '',
    fields: sc.fields(pid, item), value,
    onSave: v => {
      if (sc.validate){ const msg = sc.validate(v, item, pid); if (msg){ toast(msg); return false; } }
      if (item) Object.assign(item, v, {updatedAt: nowISO()});
      else { const n = {id: uid(sc.prefix), ...(sc.defaults ? sc.defaults(pid) : {}), ...preset, ...v, createdAt: nowISO(), updatedAt: nowISO()}; list.push(n); sc.onCreated && sc.onCreated(n, pid); }
      sc.onSaved && sc.onSaved(item, pid);
      commit(); toast(item ? '更新好了。' : '新增完成，歡迎加入！');
    },
    onDelete: item && !sc.noDelete ? () => { const i = list.indexOf(item); if (i > -1) list.splice(i, 1); sc.onDeleted && sc.onDeleted(item, pid); commit(); toast('已經溫柔地放下了。'); } : null
  });
}

/* =====================================================================
   Router & render
   ===================================================================== */
const PAGES = {};   // id -> {title, icon, tb, tc, render}
const TABS = {};    // tab -> render
const A = {};       // click actions
const IN = {};      // input handlers
const CH = {};      // change handlers
const SEG_APP = {quests:{guild:'guild', timers:'timers'}, shop:{shop:'shop', vault:'vault', gacha:'gacha', tickets:'pockets'}, manifest:{override:'override', shifting:'shifting', telekinesis:'telekinesis', tarot:'tarot', tulpa:'tulpa'}};
function go(tab){ if (tab === 'home'){ UI.stack = []; UI.anim = 'home'; render(true); return; } openApp((SEG_APP[tab] || {})[UI.seg[tab]] || tab); }
function openApp(id){ if (id === 'escape'){ openEscape(); return; } if (!PAGES[id]) return; UI.stack = [id]; UI.anim = 'open'; sfx('appopen'); render(true); }
function push(page){ if (!PAGES[page]) return; UI.stack.push(page); UI.anim = UI.stack.length > 1 ? 'push' : 'open'; sfx('appopen'); render(true); }
function back(){ if (!UI.stack.length) return; UI.stack.pop(); UI.anim = UI.stack.length ? 'back' : 'home'; sfx('back'); render(true); }
function curKey(){ return UI.stack.length ? 'p:' + UI.stack.join('/') : 'home'; }
function curApp(){ return UI.stack.length ? UI.stack[UI.stack.length - 1] : 'home'; }
function render(reset = false){
  document.documentElement.dataset.theme = S.settings.theme;
  document.documentElement.dataset.fs = S.settings.fontScale || 'm';
  document.documentElement.style.setProperty('--c-case', safeColor(S.settings.caseColor || '#3CC7B5'));
  const pid = curApp(); const meta = PAGES[pid] || {};
  PHONE.style.setProperty('--app', meta.app || (pid === 'home' ? safeColor(S.settings.caseColor || '#3CC7B5') : '#3CC7B5'));
  renderTop(); renderNav();
  const key = curKey(); const navigating = reset || key !== UI.lastKey;
  let html;
  if (UI.stack.length){
    html = `<div class="page-head"><button class="bk" data-a="back" aria-label="返回（B）">${ic('back')}</button><h1><span class="pi">${ic(meta.icon)}</span><span class="ellipsis">${esc(meta.title)}</span></h1></div>` + (typeof hubBar === 'function' ? hubBar(pid) : '') + meta.render();
  } else html = TABS.home();
  const kind = UI.anim || (key !== UI.lastKey ? 'view' : '');
  const wrap = MAIN.firstElementChild;
  if (!navigating && wrap && wrap.classList.contains('pgw')){ const t = document.createElement('template'); t.innerHTML = html; const ent = morph(wrap, t.content, []); if (!noMotion()) ent.slice(0, 14).forEach(el => { if (el.classList && !el.classList.contains('keep')) anim(el, [{opacity: 0, transform: 'translateY(14px) scale(.94)'}, {opacity: 1, transform: 'none'}], {duration: 520, easing: E_POP}); }); }
  else swapPage(html, kind || 'view');
  UI.lastKey = key; UI.anim = '';
  const edge = $('#edge'); if (edge) edge.classList.toggle('on', UI.stack.length > 0);
  if (!UI.stack.length) restoreHomePage(navigating);
  tickDisplays(); hideHandSoon();
}
function segBar(){ return ''; }

/* ---------------- Achievements ---------------- */
function statVal(k){ return k === 'assets' ? assetsTotal() : (S.stats[k] || 0); }
function checkAchievements(){
  let got = [];
  S.achievements.forEach(a => { if (!a.unlockedAt && a.rule && statVal(a.rule.stat) >= a.rule.gte){ a.unlockedAt = nowISO(); got.push(a); } });
  if (got.length){
    S.meta.unseenStamps += got.length; save();
    got.forEach(a => setTimeout(() => { sfx('stamp'); itemGet({icon: a.icon in ICONS ? a.icon : 'stamp', color: a.color, title:`${a.title}印章`, sub: a.desc, who:'印章護照'}); }, 700));
  }
}

/* ---------------- Ritual overlay（立即覆寫至現實） ---------------- */
function sealSVG(){
  return `<svg class="seal" viewBox="0 0 120 120" aria-hidden="true"><g fill="none" stroke="#2E7A32" stroke-width="4"><circle cx="60" cy="60" r="52" fill="rgba(157,255,176,.55)"/><circle cx="60" cy="60" r="42" stroke-dasharray="3 5"/></g>
  <text x="60" y="52" text-anchor="middle" font-size="20" font-weight="700" fill="#2E7A32" font-family="Zen Maru Gothic, sans-serif">4D</text>
  <text x="60" y="74" text-anchor="middle" font-size="15" font-weight="700" fill="#2E7A32" font-family="Noto Sans TC, sans-serif">已實現</text>
  <path d="M42 84l6 6 12-12" stroke="#2E7A32" stroke-width="4" fill="none" stroke-linecap="round" stroke-linejoin="round" transform="translate(9 0)"/></svg>`;
}
function sparkles(n = 14){ let s = ''; for (let i = 0; i < n; i++) s += `<i style="left:${Math.random() * 100}%;top:${Math.random() * 100}%;animation-delay:${(Math.random() * 2).toFixed(2)}s;transform:scale(${.5 + Math.random()})"></i>`; return `<div class="sparkles">${s}</div>`; }
function ritual(item, statement){
  const o = overlay(`<div class="rays"></div>${sparkles(18)}<div class="ritual-card">${sealSVG()}
    <div class="eyebrow">Reality Override · 寫入完成</div>
    <h2 class="h1 mt2">${esc(item.label)}</h2>
    <div class="tnum b lg mt2" style="color:var(--c-leaf-ink)">${esc(num(item.currentValue))} <small>${esc(item.unit)}</small></div>
    <blockquote>${esc(item.assumed4D)}</blockquote>
    <p class="mt3 b" style="color:var(--c-indigo-ink)">${esc(statement || item.affirmation)}</p>
    <p class="xs faint mt2 tnum">${esc(new Date().toLocaleString('zh-TW', {hour12:false}))}</p>
    <button class="btn leaf block mt4 big" data-a="closeRitual">${ic('check')}收下這個現實</button></div>`, 'ritual-ov');
  RITUAL_OV = o; sfx('chord'); setTimeout(() => sfx('stamp'), 520);
}
let RITUAL_OV = null;
function doOverride(item, statement, value){
  const prev = item.currentValue;
  item.currentValue = value ?? item.targetValue; item.view = '4D'; item.updatedAt = nowISO();
  S.manifestLogs.unshift({id: uid('ml'), overrideId: item.id, label: item.label, value: item.currentValue, prevValue: prev, unit: item.unit, statement: statement || item.affirmation, at: nowISO()});
  S.stats.overrides++; award(50, 0); save(); ritual(item, statement); setTimeout(() => { checkAchievements(); render(); }, 50);
}

/* ---------------- Escape room（逃離現實 3 分鐘） ---------------- */
let ESC = null;
function dreamRoomSVG(){
  return `<svg class="room" viewBox="0 0 340 230" role="img" aria-label="涼爽乾淨的夢想房間">
  <rect width="340" height="230" fill="#EAFBFB"/><rect y="168" width="340" height="62" fill="#E8DCC6"/>
  <g stroke="#D7C9AE" stroke-width="1.5">${[0,1,2,3,4,5,6].map(i => `<path d="M${i * 56} 168 L${i * 56 - 30} 230"/>`).join('')}</g>
  <rect x="34" y="24" width="120" height="96" rx="14" fill="#BDEFF6" stroke="#fff" stroke-width="6"/>
  <g class="cloud-drift"><ellipse cx="80" cy="60" rx="22" ry="10" fill="#fff"/><ellipse cx="96" cy="54" rx="14" ry="10" fill="#fff"/><ellipse cx="120" cy="86" rx="16" ry="7" fill="#fff" opacity=".8"/></g>
  <path d="M94 24v96M34 72h120" stroke="#fff" stroke-width="5"/>
  <rect x="196" y="22" width="112" height="30" rx="10" fill="#fff" stroke="#CFE7E9" stroke-width="2"/><path d="M208 44h88" stroke="#CFE7E9" stroke-width="2"/>
  <circle cx="296" cy="31" r="2.5" fill="#56BA5A"/><text x="212" y="36" font-size="10" fill="#6AA" font-family="Zen Maru Gothic,sans-serif">23°C</text>
  <g class="breeze" fill="none" stroke="#81F1F7" stroke-width="3" stroke-linecap="round"><path d="M212 62c8 10 0 20 8 30"/><path d="M252 62c8 10 0 20 8 30"/><path d="M292 62c8 10 0 20 8 30"/></g>
  <rect x="184" y="120" width="136" height="44" rx="12" fill="#FFFFFA" stroke="#E2D5BA" stroke-width="2"/><rect x="184" y="108" width="40" height="24" rx="10" fill="#fff" stroke="#E2D5BA" stroke-width="2"/>
  <rect x="226" y="114" width="94" height="22" rx="8" fill="#D6F5EF"/><rect x="184" y="164" width="8" height="12" fill="#C48D3F"/><rect x="312" y="164" width="8" height="12" fill="#C48D3F"/>
  <rect x="26" y="136" width="96" height="10" rx="4" fill="#C48D3F"/><rect x="34" y="146" width="6" height="30" fill="#A87634"/><rect x="108" y="146" width="6" height="30" fill="#A87634"/>
  <rect x="44" y="112" width="44" height="24" rx="4" fill="#fff" stroke="#E2D5BA" stroke-width="2"/><path d="M98 136v-16l10-6" stroke="#4B3F35" stroke-width="2.5" fill="none" stroke-linecap="round"/><circle cx="110" cy="112" r="5" fill="#FFF563"/>
  <path d="M146 176c-4-18 2-30 10-36M156 176c2-16 10-24 18-26M150 176c-8-12-14-14-20-14" stroke="#56BA5A" stroke-width="4" fill="none" stroke-linecap="round"/><rect x="138" y="170" width="30" height="20" rx="6" fill="#C48D3F"/>
  </svg>`;
}
function iris(cb){
  if (S.settings.theme === 'calm'){ cb(); return; }
  const r = PHONE.getBoundingClientRect(); const el = document.createElement('div'); el.className = 'iris';
  el.style.setProperty('--ix', lastPt.x + 'px'); el.style.setProperty('--iy', lastPt.y + 'px'); PHONE.appendChild(el);
  requestAnimationFrame(() => requestAnimationFrame(() => el.classList.add('shut')));
  setTimeout(() => { cb(); el.style.setProperty('--ix', '50%'); el.style.setProperty('--iy', '45%'); el.classList.remove('shut'); setTimeout(() => el.remove(), 600); }, 620);
}
function openEscape(){ if (ESC) return; sfx('back'); iris(openEscapeNow); }
function openEscapeNow(){
  if (ESC) return;
  const o = overlay(`<div class="row between" style="width:100%;max-width:340px"><span class="b">逃離現實 3 分鐘</span><button class="btn icon sm ghost" data-a="closeEscape" aria-label="離開避難空間">${ic('x')}</button></div>
    <div class="mt3">${dreamRoomSVG()}</div>
    <div class="breath"><div class="ringb"></div><span id="breathTxt">吸氣</span></div>
    <div class="tnum b" style="font-size:28px" id="escTime">03:00</div>
    <p class="sm center mt2" style="max-width:300px;opacity:.85">這裡永遠是 23°C、乾淨又安靜。<br>跟著光圈呼吸就好，什麼都不用做。</p>
    <div class="chips mt3" style="justify-content:center">${[['rain','輕雨聲','rain'],['wind','微風','wind'],['stream','小溪','drop'],['forest','森林','leaf'],['fire','暖爐','flame'],['brown','深沉白噪','sound'],['off','安靜','mute']].map(([k, l, i]) => `<button class="chip ${(AU.ambKind || 'off') === k ? 'on' : ''}" data-a="ambient" data-k="${k}">${ic(i)}${l}</button>`).join('')}</div>`, 'escape-ov');
  ESC = {o, start: Date.now(), done: false};
  if (S.settings.ambient && S.settings.ambient !== 'off' && S.settings.sound) startAmbient(S.settings.ambient);
  $$('.chip[data-a=ambient]', o).forEach(c => c.classList.toggle('on', c.dataset.k === (AU.ambKind || 'off')));
}
function closeEscape(){ if (!ESC) return; const e = ESC; ESC = null; iris(() => { stopAmbient(); e.o.remove(); }); }
function tickEscape(){
  if (!ESC) return; const el = Date.now() - ESC.start; const left = 180000 - el;
  const t = $('#escTime', ESC.o), b = $('#breathTxt', ESC.o);
  if (t) t.textContent = left > 0 ? mmss(left) : '00:00';
  const c = (el / 1000) % 12; if (b) b.textContent = c < 4 ? '吸氣…' : c < 6 ? '停一下' : '慢慢吐氣…';
  if (left <= 0 && !ESC.done){ ESC.done = true; S.stats.escapes++; award(50, 0); save(); checkAchievements(); say('歡迎回來。剛剛那 3 分鐘的涼爽，也是你的現實。', {who:'避難空間'}); }
}
