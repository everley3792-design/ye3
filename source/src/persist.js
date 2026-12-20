/* =====================================================================
   Persist：存檔版本與遷移 · 讀檔失敗救援 · 自動快照 · Android 備份資料夾
   原則：使用者的資料絕不被靜默覆蓋。任何會改寫整份存檔的動作之前，先留一份快照。
   （載入順序：data → data_rpg → persist → core；本檔頂層只用 data 層的東西）
   ===================================================================== */
const APP_VERSION = '6.0';
const LS_KEY = 'lifaos.state.v1';
const SCHEMA_VERSION = 5;
const LS_BUDGET = 2500000;            // 以最保守的瀏覽器上限 5 MB（UTF-16 約 250 萬字元）估算
const SNAP_KEEP = {daily:7, event:5, rescue:3};
const FOLDER_KEEP = 14;
const SNAP_REASON = {daily:'每日自動', manual:'手動', import:'匯入前', reset:'重設前', restore:'還原前', upgrade:'升級前', rescue:'讀不出來的原檔'};
const PERSIST = {
  lock:false, dirty:false, ready:false, backend:null, metas:[], warned:false, saveWarned:false, folder:null,
  boot:{rescueRaw:null, upgradeRaw:null, fromVersion:0, newer:false, storageError:false}
};
DEFAULT_STATE.meta.schemaVersion = SCHEMA_VERSION;

function deepMerge(def, val){
  if (Array.isArray(def)) return Array.isArray(val) ? val : def;
  if (def && typeof def === 'object'){
    const o = {...def};
    if (val && typeof val === 'object' && !Array.isArray(val)) for (const k in val) o[k] = (k in def) ? deepMerge(def[k], val[k]) : val[k];
    return o;
  }
  return val === undefined ? def : val;
}
function safeParse(txt){ try { return JSON.parse(txt); } catch (e) { return null; } }
function looksLikeSave(d){ return !!d && typeof d === 'object' && !Array.isArray(d) && !!d.profile && typeof d.profile === 'object' && Array.isArray(d.quests); }
function saveVersion(d){ return Math.max(1, parseInt(d && d.meta && d.meta.schemaVersion, 10) || 1); }

/* ---------------- 遷移：每一版只跑一次，跑完就記下版本號 ---------------- */
const MIGRATIONS = {
  /* 1 → 2：v1～v3 的存檔還沒有冒險系統。補上 v4 的冒險示範任務與 8 枚冒險印章。
     只在升級的這一次補；之後就算刪掉也不會再長回來。v4 存檔本來就有，完全不動。 */
  2(d){
    if (d.seasonPass) return d;
    const base = buildDefaultState();
    const addMissing = key => {
      if (!Array.isArray(d[key])) return;
      const pre = new Set(base[key].map(x => x.id)), have = new Set(d[key].map(x => x && x.id));
      DEFAULT_STATE[key].forEach(x => { if (!pre.has(x.id) && !have.has(x.id)) d[key].push(clone(x)); });
    };
    addMissing('quests'); addMissing('achievements');
    return d;
  },
  /* 2 → 3：數值平衡（v4.2）。只改「還是舊預設值」的地方，你自己調過的數字完全不動。
     商城價格改成約 13 鈴錢 = NT$1（穩定期一週的鈴錢約可換 NT$500 的獎勵）；賽季 EXP 里程碑調降。 */
  3(d){
    const price = {shop_tea_01:[300, 850], shop_soda_01:[150, 400], shop_snack_01:[200, 650], shop_noodle_01:[150, 600], shop_xlb_01:[400, 1550], shop_ramen_01:[800, 3400], shop_sashimi_01:[1000, 4550], shop_pizza_01:[900, 3900], shop_hotpot_01:[1100, 4950], shop_seafood_01:[1300, 6500], shop_korean_01:[900, 3900], shop_japanese_01:[1000, 4550], shop_crystal_01:[1100, 5200], shop_merch_01:[1000, 4550], shop_hotel_01:[3000, 26000]};
    (Array.isArray(d.shopItems) ? d.shopItems : []).forEach(it => { const p = price[it && it.id]; if (p && it.costBells === p[0]) it.costBells = p[1]; });
    (Array.isArray(d.gachaMachines) ? d.gachaMachines : []).forEach(m => { if (m && m.id === 'reality_reward' && m.cost === 300) m.cost = 900; });
    const pe = d.rules && d.rules.passExp;
    if (pe){ [['monthly', 60, 30], ['seasonal', 90, 50], ['boss', 60, 30]].forEach(([k, a, b]) => { if (pe[k] === a) pe[k] = b; }); }
    return d;
  },
  /* 3 → 4：v5 內容擴充與系統深度。新內容按 id 補上一次；Boss 弱點只補沒設定過的；
     塔羅圖鑑從過去的抽牌紀錄算起；已經在用的存檔不再跳新手導覽（設定裡可以重新開始）。 */
  4(d){
    const C = CONTENT_V5;
    const addById = (arr, items) => { if (!Array.isArray(arr)) return; const have = new Set(arr.map(x => x && x.id)); items.forEach(x => { if (!have.has(x.id)) arr.push(clone(x)); }); };
    addById(d.craftingRecipes, C.recipes); addById(d.expeditions, C.expeditions); addById(d.fates, C.fates); addById(d.quests, C.quests); addById(d.achievements, C.achievements);
    if (d.fortuneWheel && d.fortuneWheel.omikuji) addById(d.fortuneWheel.omikuji.slips, C.slips);
    ((d.mailbox && d.mailbox.npcs) || []).forEach(n => { const extra = C.npcLines[n && n.id]; if (extra && Array.isArray(n.pool)) extra.forEach(t => { if (!n.pool.includes(t)) n.pool.push(t); }); });
    (d.bosses || []).forEach(b => { const w = C.bossWeak[b && b.id]; if (b && b.weak == null) b.weak = w ? w.weak : ''; if (b && b.phaseLine == null) b.phaseLine = w ? w.phaseLine : ''; });
    ((d.fortuneWheel && d.fortuneWheel.wheels) || []).forEach(w => { const i = Array.isArray(w.items) ? w.items.indexOf('飯糰＋味噌湯') : -1; if (i >= 0) w.items[i] = '飯糰＋玉米濃湯'; });
    if (!Array.isArray(d.tarotDex)) d.tarotDex = [...new Set((d.tarotHistory || []).flatMap(h => ((h && h.cards) || []).map(c => c && c.n)).filter(n => Number.isInteger(n)))];
    if (!d.guide) d.guide = {active:false, step:0, done:false, skipped:true, base:null, passSeen:false};
    return d;
  },
  /* 4 → 5：v6 連動與大量內容。所有新內容按 id 補一次；你改過、刪過的東西不會被蓋回來。
     舊的 8 項技能只在「還沒有標籤／被動」時補上；主線任務只在還沒有鏈結資訊時接上主線鏈。 */
  5(d){
    const C = CONTENT_V6, arr = x => Array.isArray(x);
    const addById = (list, items) => { if (!arr(list)) return; const have = new Set(list.map(x => x && x.id)); items.forEach(x => { if (!have.has(x.id)) list.push(clone(x)); }); };
    addById(d.fragments, C.fragments);
    (d.lifeSkills || []).forEach(s => { const p = s && C.skillPatch[s.id]; if (!p) return; if (!arr(s.tags) || !s.tags.length) s.tags = clone(p.tags); if (!arr(s.perks) || !s.perks.length) s.perks = clone(p.perks); });
    addById(d.lifeSkills, C.skills);
    (d.quests || []).forEach(q => { const p = q && C.chainPatch[q.id]; if (!p || q.chain) return; Object.assign(q, {chain:p.chain, chainStep:p.chainStep, after:p.after}); if (!arr(q.tags) || !q.tags.length) q.tags = clone(p.tags);
      if (p.autoTWD && arr(q.subtasks)) q.subtasks.forEach((s, i) => { if (s && p.autoTWD[i] && s.autoTWD == null) s.autoTWD = p.autoTWD[i]; }); });
    addById(d.quests, C.quests);
    addById(d.shopItems, C.shop);
    (d.gachaMachines || []).forEach(m => { if (!m) return; const mp = C.machinePatch[m.id] || {}; Object.keys(mp).forEach(k => { if (m[k] == null) m[k] = mp[k]; }); addById(m.pool, m.id === 'universe_hint' ? C.hintAdd : m.id === 'reality_reward' ? C.rewardAdd : []); });
    addById(d.gachaMachines, C.machines);
    const fw = d.fortuneWheel || {};
    (fw.wheels || []).forEach(w => { if (w && arr(w.items)) (C.wheelAdd[w.id] || []).forEach(t => { if (!w.items.includes(t)) w.items.push(t); }); });
    addById(fw.wheels, C.wheels); if (fw.omikuji) addById(fw.omikuji.slips, C.slips);
    addById(d.craftingRecipes, C.recipes); addById(d.expeditions, C.expeditions); addById(d.fates, C.fates); addById(d.bosses, C.bosses); addById(d.guildBounties, C.bounties); addById(d.achievements, C.achievements);
    const tp = d.titleParts || {}; const addText = (list, items) => { if (!arr(list)) return; const have = new Set(list.map(x => x && x.text)); items.forEach(x => { if (!have.has(x.text)) list.push(clone(x)); }); };
    addText(tp.prefixes, C.prefixes); addText(tp.suffixes, C.suffixes); addById(tp.subJobs, C.subJobs);
    const mb = d.mailbox || {}; (mb.npcs || []).forEach(n => { const extra = n && C.npcLines[n.id]; if (extra && arr(n.pool)) extra.forEach(t => { if (!n.pool.includes(t)) n.pool.push(t); }); }); addById(mb.npcs, C.npcs);
    (d.affirmationFolders || []).forEach(f => { if (f) addById(f.items, C.affAdd[f.id] || []); }); addById(d.affirmationFolders, C.affFolders);
    const tr = d.ocTraitPools || {}; Object.entries(C.traits).forEach(([k, a]) => { if (arr(tr[k])) a.forEach(t => { if (!tr[k].includes(t)) tr[k].push(t); }); });
    if (d.rules) addById(d.rules.dailyChest, C.chestAdd);
    if (!arr(d.pets)) d.pets = clone(C.pets);
    (d.achievements || []).forEach(a => { if (a && a.id === 'ach_skill_10' && a.desc === '8 大技能累計升級 10 次') a.desc = '生活技能累計升級 10 次'; });
    return d;
  }
};
function migrate(d){
  d.meta = (d.meta && typeof d.meta === 'object' && !Array.isArray(d.meta)) ? d.meta : {};
  let v = saveVersion(d);
  if (v > SCHEMA_VERSION){ PERSIST.boot.newer = true; return d; }
  while (v < SCHEMA_VERSION){ v++; d = MIGRATIONS[v](d) || d; d.meta.schemaVersion = v; }
  return d;
}
function hydrate(d){ return deepMerge(clone(DEFAULT_STATE), migrate(d)); }

/* ---------------- 讀檔：讀不出來就上鎖，絕不拿示範資料蓋掉原檔 ---------------- */
function loadState(){
  let raw = null;
  try { raw = localStorage.getItem(LS_KEY); } catch (e) { PERSIST.boot.storageError = true; }
  if (!raw) return clone(DEFAULT_STATE);
  const d = safeParse(raw);
  if (!looksLikeSave(d)){ PERSIST.boot.rescueRaw = raw; PERSIST.lock = true; return clone(DEFAULT_STATE); }
  const from = saveVersion(d);
  if (from < SCHEMA_VERSION){ PERSIST.boot.upgradeRaw = raw; PERSIST.boot.fromVersion = from; PERSIST.lock = true; }
  try { return hydrate(d); }
  catch (e){ PERSIST.boot.rescueRaw = raw; PERSIST.boot.upgradeRaw = null; PERSIST.lock = true; return clone(DEFAULT_STATE); }
}
function lsUsage(){
  let n = 0;
  try { for (let i = 0; i < localStorage.length; i++){ const k = localStorage.key(i); n += k.length + (localStorage.getItem(k) || '').length; } } catch (e) {}
  return n;
}
function save(){
  S.meta.updatedAt = nowISO();
  if (PERSIST.lock){ PERSIST.dirty = true; return; }
  let txt;
  try { txt = JSON.stringify(S); } catch (e) { return; }
  try { localStorage.setItem(LS_KEY, txt); PERSIST.saveWarned = false; PERSIST.dirty = false; }
  catch (e){
    if (!PERSIST.saveWarned){ PERSIST.saveWarned = true; nook({who:'存檔守護', text:'存檔空間滿了，這次沒存進去。到「設定 → 存檔與備份」看看，刪掉幾張大圖片或先匯出備份。', actions:[{label:'去看看', fn:() => openApp('settings')}, {label:'等一下', fn:() => {}}]}); }
    return;
  }
  if (!PERSIST.warned && txt.length > LS_BUDGET * 0.8){
    PERSIST.warned = true;
    nook({who:'存檔守護', text:`存檔已經用掉約 ${Math.round(txt.length / LS_BUDGET * 100)}% 的保守上限。大多是圖片佔的，先匯出一份備份會比較安心。`, actions:[{label:'去看看', fn:() => openApp('settings')}, {label:'知道了', fn:() => {}}]});
  }
}
function unlockSave(){ PERSIST.lock = false; if (PERSIST.dirty) save(); }

/* ---------------- 快照後端：Android 外殼用 App 私有檔案；瀏覽器用 IndexedDB ---------------- */
function nativeOK(){ try { return !!(window.LifaAndroid && typeof LifaAndroid.snapList === 'function'); } catch (e) { return false; } }
function folderOK(){ try { return nativeOK() && typeof LifaAndroid.folderWrite === 'function'; } catch (e) { return false; } }
const NativeSnaps = {
  name:'native',
  list: async () => { const a = safeParse(LifaAndroid.snapList() || '[]'); return Array.isArray(a) ? a : []; },
  put: async (meta, data) => { if (!LifaAndroid.snapPut(meta.id, JSON.stringify(meta), data)) throw new Error('snapPut'); return true; },
  get: async id => LifaAndroid.snapGet(id) || null,
  del: async id => LifaAndroid.snapDel(id)
};
function idbOpen(){
  return new Promise((res, rej) => {
    let r; try { r = indexedDB.open('lifaos', 1); } catch (e) { rej(e); return; }
    r.onupgradeneeded = () => { const db = r.result; if (!db.objectStoreNames.contains('snaps')) db.createObjectStore('snaps', {keyPath:'id'}); if (!db.objectStoreNames.contains('metas')) db.createObjectStore('metas', {keyPath:'id'}); };
    r.onsuccess = () => res(r.result); r.onerror = () => rej(r.error); r.onblocked = () => rej(new Error('blocked'));
    setTimeout(() => rej(new Error('timeout')), 3000);
  });
}
function idbBackend(db){
  const req = q => new Promise((res, rej) => { q.onsuccess = () => res(q.result); q.onerror = () => rej(q.error); });
  const done = t => new Promise((res, rej) => { t.oncomplete = () => res(true); t.onerror = t.onabort = () => rej(t.error); });
  return {
    name:'idb',
    list: () => req(db.transaction('metas', 'readonly').objectStore('metas').getAll()),
    put: (meta, data) => { const t = db.transaction(['snaps', 'metas'], 'readwrite'); t.objectStore('snaps').put({id:meta.id, data}); t.objectStore('metas').put(meta); return done(t); },
    get: async id => { const r = await req(db.transaction('snaps', 'readonly').objectStore('snaps').get(id)); return r ? r.data : null; },
    del: id => { const t = db.transaction(['snaps', 'metas'], 'readwrite'); t.objectStore('snaps').delete(id); t.objectStore('metas').delete(id); return done(t); }
  };
}
function snapSummary(d){
  if (!looksLikeSave(d)) return null;
  return {quests:d.quests.length, tx:Array.isArray(d.transactions) ? d.transactions.length : 0, bells:(d.profile && d.profile.bells) || 0};
}
function sortMetas(){ PERSIST.metas.sort((a, b) => String(b.at).localeCompare(String(a.at))); }
async function snapshot(reason, text, parsed){
  if (!PERSIST.backend) return false;
  const data = text != null ? text : JSON.stringify(S);
  const src = text != null ? parsed : S;
  const meta = {id:'snap_' + Date.now().toString(36) + Math.random().toString(36).slice(2, 6), at:nowISO(), day:todayYMD(), reason, size:data.length,
    schema: src ? saveVersion(src) : 0, summary: snapSummary(src)};
  try { await PERSIST.backend.put(meta, data); } catch (e) { return false; }
  PERSIST.metas.push(meta); sortMetas();
  await pruneSnaps();
  return true;
}
async function pruneSnaps(){
  const groups = {daily:[], event:[], rescue:[]};
  PERSIST.metas.forEach(m => groups[m.reason === 'daily' ? 'daily' : m.reason === 'rescue' ? 'rescue' : 'event'].push(m));
  const drop = [];
  Object.entries(groups).forEach(([g, list]) => drop.push(...list.slice(SNAP_KEEP[g])));
  for (const m of drop){ try { await PERSIST.backend.del(m.id); } catch (e) {} }
  const gone = new Set(drop.map(m => m.id));
  PERSIST.metas = PERSIST.metas.filter(m => !gone.has(m.id));
}
async function dailySnapshot(){
  if (!PERSIST.backend || PERSIST.lock) return;
  const today = todayYMD();
  if (PERSIST.metas.some(m => m.reason === 'daily' && m.day === today)) return;
  await snapshot('daily');
}
function lastGoodSnap(){ return PERSIST.metas.find(m => m.reason !== 'rescue' && m.summary); }

/* ---------------- 下載任意文字檔（瀏覽器 / Android 外殼通用） ---------------- */
function downloadText(name, text){
  if (window.LifaAndroid && typeof LifaAndroid.saveFile === 'function'){ LifaAndroid.saveFile(name, text); return; }
  const blob = new Blob([text], {type:'application/json'}); const a = document.createElement('a');
  a.href = URL.createObjectURL(blob); a.download = name; document.body.appendChild(a); a.click();
  setTimeout(() => { URL.revokeObjectURL(a.href); a.remove(); }, 500);
}
function stampName(prefix, d = new Date()){ return `${prefix}-${toYMD(d).replace(/-/g, '')}-${pad2(d.getHours())}${pad2(d.getMinutes())}.json`; }

/* ---------------- 還原 / 匯入 / 重設：都先替目前的資料留一份快照 ---------------- */
function swapState(next){
  S = next; PERSIST.lock = false; PERSIST.boot.rescueRaw = null; save();
  UI.stack = []; UI.tab = 'home'; UI.homeAff = ''; render(true);
}
async function restoreSnap(id){
  let txt = null;
  try { txt = await PERSIST.backend.get(id); } catch (e) {}
  const d = safeParse(txt);
  if (!looksLikeSave(d)){ toast('這份快照讀不出來，可以改用「下載」保存原始檔。'); return false; }
  if (!PERSIST.boot.rescueRaw) await snapshot('restore');
  const m = PERSIST.metas.find(x => x.id === id);
  swapState(hydrate(d));
  toast(`已還原到 ${m ? fmtDT(m.at) : '這份快照'}。原本的資料也存成了快照，隨時能換回來。`);
  return true;
}
async function importState(data){ await snapshot('import'); swapState(hydrate(data)); }
async function resetState(){ await snapshot('reset'); swapState(clone(DEFAULT_STATE)); }

/* ---------------- 開機流程：決定後端 → 保管原檔 → 解鎖 → 每日快照 → 資料夾備份 ---------------- */
async function bootPersist(){
  if (nativeOK()) PERSIST.backend = NativeSnaps;
  else {
    try { if (window.indexedDB) PERSIST.backend = idbBackend(await idbOpen()); } catch (e) { PERSIST.backend = null; }
    try { if (navigator.storage && navigator.storage.persist) navigator.storage.persist().catch(() => {}); } catch (e) {}
  }
  if (PERSIST.backend){ try { PERSIST.metas = (await PERSIST.backend.list()) || []; } catch (e) { PERSIST.metas = []; } sortMetas(); }
  const B = PERSIST.boot;
  if (B.rescueRaw != null) await rescueFlow();
  else {
    if (B.upgradeRaw != null){ await snapshot('upgrade', B.upgradeRaw, safeParse(B.upgradeRaw)); B.upgradeRaw = null; }
    unlockSave();
  }
  PERSIST.ready = true;
  await dailySnapshot();
  folderAutoBackup(false);
  if (B.newer) toast('這份存檔來自較新的版本，已盡量讀取；建議更新 App 後再繼續使用。');
  if (curApp() === 'settings') render();
}
async function rescueFlow(){
  const raw = PERSIST.boot.rescueRaw;
  const kept = await snapshot('rescue', raw, null);
  if (kept){
    const good = lastGoodSnap();
    const choices = good ? [`還原 ${fmtDT(good.at)} 的快照`, '從示範資料重新開始', '下載原始檔案'] : ['從示範資料重新開始', '下載原始檔案'];
    const i = await say(['上次的存檔讀不出來，可能是寫到一半被中斷了。', '原檔我已經完整收進快照，沒有覆蓋、也沒有刪掉。要怎麼做？'], {who:'存檔守護', choices});
    const pick = good ? i : i + 1;
    if (pick === 0 && good && await restoreSnap(good.id)) return;
    if (pick === 2) downloadText(stampName('lifa-os-rescue'), raw);
    PERSIST.boot.rescueRaw = null; unlockSave();
    return;
  }
  const i = await say(['上次的存檔讀不出來。這個環境沒辦法自動保管，所以我先把存檔上鎖，什麼都沒有覆蓋。', '建議先下載原始檔案留著。'], {who:'存檔守護', choices:['下載原始檔案', '從示範資料重新開始', '先保持上鎖']});
  if (i === 0){ downloadText(stampName('lifa-os-rescue'), raw); toast('下載好之後，到「設定 → 存檔與備份」就能解鎖。'); }
  if (i === 1) await confirmUnlockRescue();
}
async function confirmUnlockRescue(){
  const j = await say('這會用示範資料覆蓋那份讀不出來的原檔。確定嗎？', {who:'存檔守護', choices:['覆蓋並開始', '先不要']});
  if (j === 0){ PERSIST.boot.rescueRaw = null; unlockSave(); toast('存檔解鎖了，從現在開始會正常儲存。'); render(); }
}

/* ---------------- Android 備份資料夾：解除安裝 App 也不會消失 ---------------- */
function folderInfo(){
  if (!folderOK()) return null;
  const f = safeParse(LifaAndroid.folderInfo()) || {set:false};
  PERSIST.folder = Object.assign(PERSIST.folder || {}, f);
  return PERSIST.folder;
}
function folderAutoBackup(force){
  const f = folderInfo(); if (!f || !f.set || PERSIST.lock) return false;
  if (!force && S.meta.folderBackupDay === todayYMD()) return true;
  const ok = !!LifaAndroid.folderWrite(`lifa-os-auto-${todayYMD().replace(/-/g, '')}.json`, JSON.stringify(S), FOLDER_KEEP);
  f.err = !ok;
  if (ok){ S.meta.folderBackupDay = todayYMD(); S.meta.folderBackupAt = nowISO(); save(); }
  return ok;
}
window.lifaFolderPicked = (ok, name) => {
  if (ok){ const done = folderAutoBackup(true); toast(done ? `備份資料夾設定為「${name}」，今天的備份已經放進去了。` : `已選擇「${name}」，但寫入失敗，換一個資料夾試試。`); }
  else toast('沒有選擇資料夾。');
  if (curApp() === 'settings') render();
};
