/* =====================================================================
   首次體驗：島嶼導覽（5 步，可略過、可重播）· 每個 App 的一句話說明 · 去個資匯出 · 清空紀錄
   ===================================================================== */
const GUIDE_STEPS = [
  {id:'stamp', title:'蓋下今天的第一個章', hint:'到任務公會挑一個 1 分鐘的微任務，做完按完成。', icon:'flag',
    done: g => S.stats.questsDone > g.base.q, go: () => { UI.questTier = 'low'; openApp('guild'); }},
  {id:'chest', title:'打開每日寶箱', hint:'蓋過章之後，寶箱就會打開。三選一，每一個都是好東西。', icon:'chest',
    done: g => S.stats.chestsOpened > g.base.chests, go: () => { openApp('guild'); setTimeout(() => A.chestOpen(), 350); }},
  {id:'gacha', title:'轉一次免費扭蛋', hint:'宇宙暗示機每天有免費次數，轉出來的是小提示與靈感。', icon:'gacha',
    done: g => S.gachaHistory.length > g.base.gh, go: () => { UI.gacha = 'universe_hint'; openApp('gacha'); }},
  {id:'override', title:'做一次現實覆寫', hint:'挑一個面板，按「立即覆寫」，把想要的樣子確認一次。', icon:'wand',
    done: g => S.stats.overrides > g.base.ov, go: () => openApp('override')},
  {id:'pass', title:'看看季節通行證', hint:'你做的每件事都會累積賽季 EXP。這裡可以看到等級和獎勵。', icon:'crown',
    done: g => !!g.passSeen, go: () => openApp('pass')}
];
function guideState(){ if (!S.guide) S.guide = {active:false, step:0, done:false, skipped:false, base:null, passSeen:false}; return S.guide; }
function guideStart(){
  const g = guideState();
  Object.assign(g, {active:true, step:0, done:false, skipped:false, passSeen:false, base:{q:S.stats.questsDone, chests:S.stats.chestsOpened || 0, gh:S.gachaHistory.length, ov:S.stats.overrides || 0}});
}
function guideCheck(){
  const g = guideState(); if (!g.active || g.done || !g.base) return false;
  let moved = false;
  while (g.step < GUIDE_STEPS.length && GUIDE_STEPS[g.step].done(g)){ g.step++; moved = true; }
  if (g.step >= GUIDE_STEPS.length){
    g.done = true; g.active = false;
    award(0, 3, true); addSeals(1); unlockTitlePart('prefix', '初來乍到的');
    setTimeout(() => itemGet({icon:'compass', color:'#17C3AD', title:'島嶼導覽完成！', sub:'扭蛋券 ×3、星輝印章 ×1，還有稱號前綴「初來乍到的」。之後想重看，設定裡可以再開一次。', who:'島嶼導覽'}), 500);
  } else if (moved){ const msg = `導覽 ${g.step}/${GUIDE_STEPS.length} 完成！下一步：${GUIDE_STEPS[g.step].title}`; setTimeout(() => banner(msg, '島嶼導覽', 'compass'), 600); }
  return moved;
}
function guideCard(){
  const g = guideState(); if (!g.active || g.done) return '';
  const st = GUIDE_STEPS[g.step];
  return `<div class="card tight guide-card mt3"><div class="row between"><span class="b sm row" style="gap:6px">${ic('compass')}島嶼導覽 ${g.step}/${GUIDE_STEPS.length}</span><button class="btn sm ghost" data-a="guideSkip">略過導覽</button></div>
    <div class="guide-dots">${GUIDE_STEPS.map((s, i) => `<i class="${i < g.step ? 'on' : i === g.step ? 'now' : ''}" aria-hidden="true"></i>`).join('')}</div>
    <div class="row mt2" style="gap:10px"><span class="ico">${ic(st.icon in ICONS ? st.icon : 'star')}</span><div class="grow"><div class="b">${esc(st.title)}</div><div class="xs muted">${esc(st.hint)}</div></div></div>
    <button class="btn primary block mt2" data-a="guideGo">${ic('chev')}帶我去</button></div>`;
}
A.guideGo = () => { const g = guideState(); const st = GUIDE_STEPS[g.step]; if (st) st.go(); };
A.guideSkip = () => confirmSoft('略過導覽嗎？之後在「設定」裡隨時可以重新開始。', '略過', () => { const g = guideState(); g.active = false; g.skipped = true; commit(); });
A.guideRestart = () => { guideStart(); commit(); A.home && A.home(); toast('島嶼導覽重新開始了，回首頁就能看到。'); };
(function(){
  const _rs = rpgStrip; rpgStrip = function(){ return guideCard() + _rs(); };
  const _commit = commit; commit = function(){ guideCheck(); _commit(); };
  const _render = render; render = function(reset){ const g = guideState(); if (g.active && !g.passSeen && curApp() === 'pass'){ g.passSeen = true; guideCheck(); save(); } _render(reset); };
})();

/* ---------------- 每個 App 的一句話說明（第一次打開時出現，按「知道了」就收起） ---------------- */
const APP_INFO = {
  guild:'所有任務都在這裡，從 1 分鐘的微任務到年度史詩。做不完的會留著，沒有任何懲罰。',
  timers:'番茄鐘、5 分鐘起步鐘和生活計時器。專注的每一分鐘都會打到 Boss。',
  override:'把想要的現實寫成一個個面板，按「立即覆寫」確認它已經是真的。',
  manifestLog:'每一次覆寫的紀錄，回頭看會發現自己走了多遠。',
  shifting:'Shifting 的劇本、定錨與方法，練習完記一筆，技能樹會跟著成長。',
  telekinesis:'念力練習的計時與紀錄。重點是放鬆和專注，不是結果。',
  tarot:'每日一牌、三張牌陣與牌組筆記。抽過的牌會收進塔羅圖鑑。',
  tulpa:'和 Tulpa 的對話、強化練習與共同的仙境。',
  calendar:'行程、月相與重要日子都在這裡。',
  wallet:'記帳、帳戶與接案。記一筆也算練習「商隊金幣學」。',
  affirm:'肯定語資料夾與推送設定。首頁那句話就是從這裡來的。',
  shop:'用鈴錢換現實獎勵。花台幣的獎勵會先看本週預算，必要時先進冷靜箱。',
  vault:'想要的東西先在這裡冷靜一下。時間到了還想要，就放心兌換。',
  gacha:'七台扭蛋機：暗示、現實驚喜、小確幸、素材、稱號、回憶與幻想盲盒。花錢的獎勵都算進每週額度。',
  pockets:'兌換到的獎勵券都在口袋裡，什麼時候用都可以。',
  gachaPool:'每台扭蛋機的獎池都可以自己編輯。',
  sanctuary:'情緒、身心照顧與私密日記。可以上 PIN 鎖。',
  moodHistory:'心情紀錄的歷史。只是看見，不用評分。',
  oc:'OC 靈感產生器與點子收藏。點子越多，圖鑑越亮。',
  crystals:'水晶收藏櫃，記下每一顆的對應與故事。',
  passport:'所有印章都在這本護照裡。很多印章只要回來就會慢慢蓋滿。',
  settings:'顯示、聲音、財務保護、通知與備份。',
  pass:'這一季的通行證。做什麼都會累積賽季 EXP，休息過的日子也會存進休息存摺。',
  boss:'把拖延、雜亂變成可愛的怪。專注和相關的任務都能造成傷害，牠們不會回血。',
  skills:'十四項生活技能。任務會依標籤同時餵好幾項；Lv.3、5、8、10 會解鎖真的有效果的被動。',
  craft:'把任務掉落的素材合成道具、獎勵券、扭蛋券或印章。有些配方要技能等級才會解鎖。',
  bag:'合成或抽到的道具在這裡使用：打 Boss、加速遠征、提高掉落、自選今日共鳴。',
  pets:'每天的毛孩照護打卡。每組毛孩可以自己設定要打卡哪些照護。',
  dex:'所有收集一次看完：塔羅、扭蛋、配方、遠征、Boss、印章、稱號、被動與主線鏈。',
  expedition:'派 OC 或 Tulpa 出門旅行，回來會帶明信片和碎片。',
  mailbox:'來自未來的自己、Tulpa 和毛孩的信。好感度越高，小劇場越多。',
  bounty:'把接案變成公會委託。交件就能蓋下蠟印。',
  fortune:'每日御神籤和自訂轉盤。選不出來的時候交給轉盤。',
  slipList:'籤詩都能自己編輯。',
  chronicle:'吟遊詩人只寫高光：這一週、這個月、這一年你做到的事。',
  stamps:'累計登入就會前進，不需要連續。斷掉也不會歸零。',
  titles:'前綴、後綴和副職業組成你的稱號。',
  genesis:'所有數值都在這裡調。改壞了可以一鍵恢復預設。'
};
function hintCard(k){
  const seen = S.meta.hintsSeen || {}; if (S.meta.hintsOff || seen[k] || !APP_INFO[k]) return '';
  return `<div class="hint-card mt2"><span class="ico">${ic('bulb')}</span><p class="sm grow">${esc(APP_INFO[k])}</p><button class="btn sm soft" data-a="hintOk" data-k="${k}">知道了</button></div>`;
}
A.hintOk = el => { S.meta.hintsSeen = Object.assign({}, S.meta.hintsSeen, {[el.dataset.k]: true}); commit(); };
A.hintsReset = () => { S.meta.hintsSeen = {}; S.meta.hintsOff = false; commit(); toast('每個 App 的說明會再出現一次。'); };
Object.keys(APP_INFO).forEach(k => { const pg = PAGES[k]; if (!pg || pg.__hint) return; const r = pg.render; pg.render = (...a) => hintCard(k) + r(...a); pg.__hint = true; });

/* ---------------- 分享用匯出：拿掉私人內容 ---------------- */
function redactedState(){
  const d = clone(S);
  Object.assign(d.profile, {nickname:'旅人', avatar:'', assetBaseTWD:0});
  Object.assign(d.settings, {pin:'0000', pinEnabled:false});
  ['privateDiary', 'moodLogs', 'transactions', 'commissions', 'redemptions', 'coolingVault', 'manifestLogs', 'shiftingLogs', 'telekinesisLogs', 'tarotHistory', 'ritualChecks', 'gachaHistory', 'chronicles']
    .forEach(k => { if (Array.isArray(d[k])) d[k] = []; });
  (d.accounts || []).forEach(a => { if ('balance' in a) a.balance = 0; if ('openingBalance' in a) a.openingBalance = 0; });
  (d.guildBounties || []).forEach(b => { b.client = '委託人'; b.note = ''; b.amountTWD = 0; });
  (d.tulpas || []).forEach(t => { if (Array.isArray(t.chat)) t.chat = []; if (Array.isArray(t.messages)) t.messages = []; });
  if (d.mailbox) d.mailbox.letters = [];
  d.calendarEvents = (d.calendarEvents || []).filter(e => e.builtin);
  d.meta.redacted = true;
  return d;
}
A.exportShare = () => { downloadText(stampName('lifa-os-share'), JSON.stringify(redactedState(), null, 2)); if (!window.LifaAndroid) toast('分享用的檔案下載好了：任務、商城、規則等模板都在，私人紀錄都拿掉了。'); };

/* ---------------- 清空紀錄重新開始：保留任務、商城、規則等模板 ---------------- */
async function clearRecords(){
  await snapshot('reset');
  const d = redactedState(); delete d.meta.redacted;
  d.profile.nickname = S.profile.nickname; d.profile.avatar = S.profile.avatar; d.settings.pin = S.settings.pin; d.settings.pinEnabled = S.settings.pinEnabled;
  d.quests.forEach(q => { q.status = 'todo'; q.doneAt = ''; q.progress = 0; q.carried = 0; (q.subtasks || []).forEach(s => s.done = false); });
  d.achievements.forEach(a => a.unlockedAt = '');
  Object.keys(d.stats).forEach(k => { if (typeof d.stats[k] === 'number') d.stats[k] = 0; });
  d.seasonPass.exp = 0; d.seasonPass.claimed = []; d.seasonPass.history = []; d.seasonPass.rested = 0;
  d.loginStamp.days = []; d.loginStamp.total = 0; d.loginStamp.lastOpen = ''; d.loginStamp.milestones.forEach(m => m.claimed = false);
  d.profile.bells = 500; d.profile.tickets = 3; d.currencies.starSeals.count = 0; d.currencies.starSeals.lifetime = 0; d.currencies.bells.lifetime = 500;
  d.fragments.forEach(f => f.count = 0); d.bosses.forEach(b => { b.hp = b.hpMax; b.status = 'active'; b.log = []; b.defeatCount = 0; b.defeatedAt = ''; (b.steps || []).forEach(s => s.done = false); });
  d.guide = {active:true, step:0, done:false, skipped:false, base:null, passSeen:false};
  swapState(hydrate(d)); guideStart(); save(); render(true);
}
A.clearRecords = () => confirmSoft(`會清空所有紀錄、進度與貨幣，只留下任務、商城、扭蛋、規則這些模板，然後從島嶼導覽重新開始。${safetyNote()}`, '清空並重新開始', () => clearRecords().then(() => toast('全新的島嶼準備好了。')));
