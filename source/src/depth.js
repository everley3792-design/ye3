/* =====================================================================
   系統深度：記錄型系統（塔羅、水晶、OC、Shifting、念力、Tulpa）接上技能、通行證、圖鑑與印章；
   Boss 弱點（相關分類的任務也能打）與第二階段
   ===================================================================== */
const DEX = {
  tarot:{label:'塔羅圖鑑', unit:'張', n:() => (S.tarotDex || []).length, total:() => TAROT.length, skill:'sk_witch', marks:[22, 39, 78], tip:'每日一牌和三張牌陣抽到的牌都會收進來。'},
  crystals:{label:'水晶收藏', unit:'顆', n:() => S.crystals.length, skill:'sk_witch', marks:[5, 10, 20], tip:'新增一顆水晶，巫術技能也會一起成長。'},
  oc:{label:'OC 靈感收藏', unit:'張', n:() => S.ocIdeas.length, skill:'sk_art', marks:[5, 10, 30], tip:'每存一張靈感卡，繪藝技能 +10 EXP。'},
  shifting:{label:'穿梭練習', unit:'次', n:() => S.shiftingLogs.length, skill:'sk_shift', marks:[10, 30, 100], tip:'記一次練習就算，不需要成功。'},
  telekinesis:{label:'念力練習', unit:'次', n:() => S.telekinesisLogs.length, skill:'sk_shift', marks:[10, 30, 100], tip:'重點是放鬆和專注，記一次就算一次。'},
  tulpa:{label:'陪伴時光', unit:'次', n:() => S.stats.tulpaSessions || 0, skill:'sk_shift', marks:[10, 30, 100], tip:'陪伴超過 1 分鐘就算一次，會帶來好感度與技能 EXP。'}
};
(function(){
  const map = {tarotDex:'tarot', crystalsOwned:'crystals', ocIdeas:'oc', shiftLogs:'shifting', tkLogs:'telekinesis', tulpaSessions:'tulpa'};
  const _sv = statVal; statVal = function(k){ return map[k] ? DEX[map[k]].n() : _sv(k); };
})();
function dexCard(k){
  const d = DEX[k], n = d.n(), total = d.total ? d.total() : 0;
  const next = d.marks.find(m => m > n), target = next || total || n, sk = skillById(d.skill);
  const pct = target ? Math.min(100, n / target * 100) : 100;
  return `<div class="card tight dex-card mt2"><div class="row between"><span class="b sm">${esc(d.label)}</span><span class="tnum sm">${n}${total ? ` / ${total}` : ''} ${d.unit}</span></div>
    ${barHTML(pct, 'var(--c-star)')}
    <div class="row between mt2"><span class="xs muted">${next ? `再 ${next - n} ${d.unit}，就能蓋下新的印章。` : total && n >= total ? '全部收集完成了！' : '印章都蓋滿了，接下來是純粹的收藏。'}</span>${sk ? `<span class="tag">${ic(sk.icon in ICONS ? sk.icon : 'star')}${esc(sk.name)} Lv.${sk.level}</span>` : ''}</div>
    <p class="xs faint mt2">${esc(d.tip)}</p></div>`;
}
Object.keys(DEX).forEach(k => { const pg = PAGES[k]; if (!pg) return; const r = pg.render; pg.render = (...a) => dexCard(k) + r(...a); });

/* ---------------- 練習 → 技能與賽季 EXP ---------------- */
(function(){
  const _dc = drawCard; drawCard = function(...a){ const c = _dc(...a); if (!Array.isArray(S.tarotDex)) S.tarotDex = []; if (Number.isInteger(c.n) && !S.tarotDex.includes(c.n)) S.tarotDex.push(c.n); return c; };
  const onNew = (key, sid, exp, why) => { const sc = SCHEMA[key]; if (!sc) return; const oc = sc.onCreated; sc.onCreated = n => { oc && oc(n); skillGain(sid, exp, why); passExp(3); }; };
  onNew('ocIdea', 'sk_art', 10, '收藏 OC 靈感');
  onNew('crystal', 'sk_witch', 8, '收藏水晶');
  onNew('mood', 'sk_heal', 6, '記下心情');
  const _fs = A.forceStop; A.forceStop = (...a) => {
    const F = S.timers.forcing, min = F && F.startAt ? (Date.now() - new Date(F.startAt)) / 60000 : 0;
    if (min >= 1){ S.stats.tulpaSessions = (S.stats.tulpaSessions || 0) + 1; skillGain('sk_shift', 8 + Math.min(12, Math.round(min / 2)), 'Tulpa 陪伴'); passExp(4); }
    return _fs(...a);
  };
  const _rc = A.ritualCheck; A.ritualCheck = (...a) => { const r = _rc(...a); skillGain('sk_witch', 8, '月相儀式'); passExp(3); commit(); return r; };
})();

/* ---------------- Boss：弱點與第二階段 ---------------- */
const bossWeakList = b => String((b && b.weak) || '').split(/[,，、\s]+/).map(x => x.trim()).filter(Boolean);
function bossPhaseCheck(b){
  if (!b || b.phase2 || b.hp <= 0 || b.hp > b.hpMax / 2) return;
  b.phase2 = true; const line = b.phaseLine || '牠開始慌了，動作變慢了！';
  setTimeout(() => banner(`「${b.name}」進入第二階段：${line}`, 'Boss 討伐', 'sword'), 900);
}
(function(){
  const _bh = bossHit; bossHit = function(...a){ const r = _bh(...a); if (r && r.b) bossPhaseCheck(r.b); return r; };
  const _bs = bossStepHit; bossStepHit = function(b, sid){ _bs(b, sid); bossPhaseCheck(b); };
  const _oqd = onQuestDone; onQuestDone = function(q){
    _oqd(q);
    const b = targetBoss(); if (!b || b.unit !== 'min') return; const w = bossWeakList(b); if (!w.includes(q.category) && !questTags(q).some(t => w.includes(tagName(t)) || w.includes(CATN[t]))) return;
    bossHit(Math.max(3, Math.round((q.durationMin || 5) * (RR().weakMult || 1))), `弱點：${q.title}`);
  };
  const _rm = A.bossRematch; A.bossRematch = el => { const b = S.bosses.find(x => x.id === el.dataset.id); if (b) b.phase2 = false; return _rm(el); };
})();
function bossExtraHTML(b){
  const w = bossWeakList(b);
  return `<div class="chips mt2" style="justify-content:center">${b.phase2 ? `<span class="tag star">${ic('bolt')}第二階段</span>` : ''}${w.length && b.unit === 'min' ? `<span class="tag">${ic('target')}弱點：${w.map(esc).join('、')}</span>` : ''}</div>
    ${w.length && b.unit === 'min' ? '<p class="xs faint center">完成這些分類的任務，也會對牠造成傷害。</p>' : ''}`;
}
(function(){
  const sc = SCHEMA.boss; if (!sc) return;
  const f = sc.fields; sc.fields = (...a) => { const list = f(...a); const i = list.findIndex(x => x.k === 'steps'); list.splice(i + 1, 0, {k:'weak', label:'弱點：哪些分類的任務也能打牠（用逗號分隔）', ph:'例如：畫畫,學習'}, {k:'phaseLine', label:'血量剩一半時的台詞', ph:'牠開始慌了！'}); return list; };
  const d = sc.defaults; sc.defaults = (...a) => Object.assign(d(...a), {weak:'', phaseLine:'', phase2:false});
})();
