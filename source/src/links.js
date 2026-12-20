/* =====================================================================
   連動引擎（v6）：所有行為都發出事件，各系統訂閱事件，彼此不寫死呼叫。
   · 標籤：任務帶標籤 → 技能訂閱標籤（一個任務可以餵多個技能）
   · 任務鏈與門檻：技能等級、前置任務、累積條件都能解鎖任務
   · 技能被動：Lv3／5／8／10 解鎖會真的改變其他系統的效果
   · 今日共鳴：每日一牌或攜帶的水晶，讓某類任務當天加成
   · 素材與道具：任務依標籤掉素材，素材合成消耗品，消耗品影響 Boss／遠征／奇遇
   · 記帳、行事曆、毛孩、心情、接案、信件都接進同一條線
   全部零懲罰：門檻只會「打開」東西，不會關掉或扣掉任何東西。
   ===================================================================== */
const BUS = {};
function onEv(ev, fn){ (BUS[ev] = BUS[ev] || []).push(fn); }
function emit(ev, d){ (BUS[ev] || []).forEach(f => { try { f(d); } catch (e) { console.error('[emit]', ev, e); } }); }
const LK = () => S.links;

/* ---------------- 標籤 ---------------- */
const TAGS = {
  art:{name:'畫畫', icon:'brush', color:'#F7A27C'}, commission:{name:'接案', icon:'wallet', color:'#C48D3F'}, write:{name:'文字', icon:'feather', color:'#E59BB5'},
  english:{name:'英文', icon:'book', color:'#5EB9E8'}, study:{name:'學習', icon:'bulb', color:'#62A8E0'}, manifest:{name:'顯化', icon:'wand', color:'#A58BE8'},
  shift:{name:'穿梭', icon:'swirl', color:'#6FA3E8'}, tarot:{name:'塔羅', icon:'cards', color:'#7F8CE0'}, crystal:{name:'水晶月相', icon:'gem', color:'#B39CE6'},
  care:{name:'自我照顧', icon:'drop', color:'#4FCBD0'}, body:{name:'身體', icon:'leaf', color:'#6CC95A'}, mind:{name:'心情', icon:'heart', color:'#F48C7F'},
  dream:{name:'睡眠夢境', icon:'moon', color:'#7F8CE0'}, money:{name:'金錢', icon:'bells', color:'#E3B52E'}, pets:{name:'毛孩', icon:'paw', color:'#77C35B'},
  home:{name:'家園', icon:'home', color:'#D9A55A'}, social:{name:'社交邊界', icon:'chat', color:'#F2A3BE'}
};
const tagName = t => (TAGS[t] || {name:t}).name;
const CAT_TAGS = {'自我照顧':['care'], '毛孩':['pets'], '畫畫':['art'], '環境':['home'], '身心':['mind', 'care'], '學習':['study', 'english'], '顯化':['manifest'], '財務':['money'], '接案':['commission', 'art'],
  '星夜溫眠':['dream', 'care'], '芽萌顯化':['manifest', 'home'], '沁涼避暑':['care', 'body'], '豐收創作':['art'], '創作':['art', 'write'], '生活':['social'], '英文':['english'], '社交':['social'], '身體':['body'],
  '睡眠':['dream'], '塔羅':['tarot'], '水晶':['crystal'], 'Shifting':['shift'], '穿梭':['shift'], '寫作':['write'], '家園':['home'], '心情':['mind'], '金錢':['money']};
const TAG_KW = [[/畫|繪|線稿|上色|速寫|草稿|插畫/, 'art'], [/委託|接案|報價|交稿|排單/, 'commission'], [/英文|單字|english/i, 'english'], [/讀|書|課|學/, 'study'],
  [/毛孩|貓|狗|兔|飼料|墊料/, 'pets'], [/桌|房間|整理|洗碗|衣服|垃圾|打掃|收納/, 'home'], [/伸展|散步|走路|吃|喝水|運動|瑜珈|曬太陽/, 'body'], [/洗|漱口|擦臉|保濕|刷牙/, 'care'],
  [/存|記帳|錢|預算/, 'money'], [/顯化|覆寫|肯定|許願|感謝|SATS|假設/, 'manifest'], [/shift|穿梭|DR|念力|tulpa/i, 'shift'], [/塔羅|牌陣|抽牌/, 'tarot'],
  [/水晶|月相|新月|滿月/, 'crystal'], [/寫|日記|故事|設定集/, 'write'], [/訊息|朋友|家人|說一句|拒絕/, 'social'], [/夢|睡前|入睡|睡覺/, 'dream'], [/呼吸|心情|情緒|冥想/, 'mind']];
function questTags(q){
  if (Array.isArray(q.tags) && q.tags.length) return q.tags.filter(t => TAGS[t]);
  const s = new Set(CAT_TAGS[q.category] || []), t = q.title || '';
  TAG_KW.forEach(([re, k]) => { if (s.size < 3 && re.test(t)) s.add(k); });
  if (!s.size && q.skillId){ const sk = skillById(q.skillId); (sk && sk.tags || []).slice(0, 1).forEach(x => s.add(x)); }
  return [...s].slice(0, 3);
}
const skillsForTag = tag => S.lifeSkills.filter(s => (s.tags || []).includes(tag));
const _skillForQuestV5 = skillForQuest;
function questSkillPlan(q){
  const tags = questTags(q);
  let prim = q.skillId && skillById(q.skillId) ? q.skillId : ((tags.map(t => skillsForTag(t)[0]).find(Boolean)) || {}).id || '';
  if (!prim) prim = _skillForQuestV5(q);
  const sec = []; tags.forEach(t => skillsForTag(t).forEach(s => { if (s.id !== prim && !sec.includes(s.id)) sec.push(s.id); }));
  return {tags, prim, sec: sec.slice(0, 2)};
}
skillForQuest = function(q){ return questSkillPlan(q).prim; };
/* rpg_core 的 onQuestDone 會呼叫這裡：主技能全額、副技能按比例；今日共鳴、被動與道具都會加成 */
function questSkillGain(q, base){
  const P = questSkillPlan(q); if (!P.prim) return;
  let mult = 1 + perkSum('expTag', P.tags) / 100;
  const res = resToday(); if (res && P.tags.includes(res.tag)) mult += (RR().resonanceExp || 0) / 100 + perkSum('resonanceUp') / 100;
  if (buffUse('skillUp')) mult *= 2;
  skillGain(P.prim, Math.round(base * mult), q.title);
  P.sec.forEach(id => skillGain(id, Math.max(1, Math.round(base * (RR().secSkillRate || .4) * mult)), q.title));
}

/* ---------------- 技能被動 ---------------- */
function perkSum(fx, tags){
  let v = 0;
  S.lifeSkills.forEach(s => (s.perks || []).forEach(p => {
    if (p.fx !== fx || s.level < p.lv) return;
    if (tags && p.tag && !(Array.isArray(tags) ? tags.includes(p.tag) : tags === p.tag)) return;
    v += (+p.v || 1);
  }));
  return v;
}
function perkList(){ const out = []; S.lifeSkills.forEach(s => (s.perks || []).forEach(p => { if (s.level >= p.lv) out.push({s, p}); })); return out; }
(function(){
  const _sg = skillGain;
  skillGain = function(id, exp, why = ''){
    const sk = skillById(id), before = sk ? sk.level : 0;
    const up = _sg(id, exp, why);
    if (up && sk){
      (sk.perks || []).filter(p => p.lv > before && p.lv <= sk.level).forEach((p, i) => {
        S.stats.perksUnlocked = (S.stats.perksUnlocked || 0) + 1;
        if (p.reward) grantReward(p.reward, 'perk');
        setTimeout(() => itemGet({icon: iconOr(sk.icon, 'star'), color: safeColor(sk.color), title:`解鎖被動：${p.name}`, sub:`${sk.name} Lv.${p.lv}\n${p.text}${p.reward ? `\n另外得到：${rewardText(p.reward)}` : ''}`, who:'技能樹'}), 1200 + i * 400);
      });
      emit('skill:level', sk);
    }
    return up;
  };
})();

/* ---------------- 任務門檻、任務鏈 ---------------- */
function questLockReason(q){
  if (q.needSkill){ const [id, lv] = String(q.needSkill).split(':'); const sk = skillById(id); if (sk && sk.level < +lv) return `${sk.name} Lv.${lv} 解鎖（現在 Lv.${sk.level}）`; }
  if (q.after){ const p = S.quests.find(x => x.id === q.after); if (p && !(p.doneCount > 0 || p.status === 'done')) return `先完成「${p.title}」`; }
  if (q.reveal && q.reveal.stat && statVal(q.reveal.stat) < q.reveal.gte) return q.revealHint || '某個時刻會自己出現';
  return '';
}
const questOpen = q => !questLockReason(q);
const chainById = id => (S.questChains || []).find(c => c.id === id);
function chainSteps(cid){ return S.quests.filter(q => q.chain === cid).sort((a, b) => (a.chainStep || 0) - (b.chainStep || 0)); }
const stepDone = q => q.doneCount > 0 || q.status === 'done';
function chainCheck(q){
  if (!q.chain) return; const c = chainById(q.chain); if (!c) return;
  const steps = chainSteps(c.id); if (!steps.length || !steps.every(stepDone) || LK().chainsDone.includes(c.id)) return;
  LK().chainsDone.push(c.id); S.stats.chainsDone = (S.stats.chainsDone || 0) + 1;
  const loot = (c.rewards || []); loot.forEach(r => grantReward(r, 'chain'));
  setTimeout(() => itemGet({icon: iconOr(c.icon, 'flag'), color: safeColor(c.color), title:`主線鏈完成：${c.name}`, sub:`${c.done || '這條路走完了，每一步都算數。'}\n${loot.map(rewardText).join('、')}`, who:'任務公會'}), 1500);
}
function checkUnlocks(silent){
  const L = LK(), was = new Set(L.open || []), now = S.quests.filter(q => (q.needSkill || q.after || q.reveal) && questOpen(q)).map(q => q.id);
  if (L.open && !silent){ const fresh = now.filter(id => !was.has(id)).map(id => S.quests.find(q => q.id === id)).filter(Boolean);
    if (fresh.length){ S.stats.questsUnlocked = (S.stats.questsUnlocked || 0) + fresh.length; setTimeout(() => banner(fresh.length === 1 ? `新任務解鎖：「${fresh[0].title}」` : `解鎖了 ${fresh.length} 個新任務`, '任務公會', 'flag'), 1800); } }
  L.open = now;
}

/* ---------------- 今日共鳴 ---------------- */
function resToday(){ const r = LK().res; return r && r.day === todayYMD() && TAGS[r.tag] ? r : null; }
function setResonance(tag, src){
  if (!TAGS[tag]) return; const had = resToday();
  LK().res = {day: todayYMD(), tag, src}; if (!had) S.stats.resonanceDays = (S.stats.resonanceDays || 0) + 1;
  setTimeout(() => banner(`今日共鳴：${tagName(tag)}（${src}）。這類任務今天技能經驗 +${RR().resonanceExp}%、鈴錢 +${RR().resonanceBells}%`, '今日共鳴', TAGS[tag].icon), 700);
}
const DOMAIN_TAG = {d_look:'body', d_money:'money', d_home:'home', d_mind:'study', d_love:'social', d_spirit:'manifest'};
const crystalTag = c => (c && TAGS[c.tag] ? c.tag : DOMAIN_TAG[c && c.linkedDomainId] || 'crystal');
A.carryCrystal = el => { const c = S.crystals.find(x => x.id === el.dataset.id); if (!c) return; LK().carry = c.id; setResonance(crystalTag(c), `攜帶${c.name}`); skillGain('sk_star', 4, `攜帶${c.name}`); sfx('xylo'); commit(); };
(function(){
  const _dd = A.drawDaily; if (!_dd) return;
  A.drawDaily = (...a) => { const r = _dd(...a); const h = S.tarotHistory.find(x => x.spread === 'daily' && x.date === todayYMD()); const c = h && TAROT[h.cards[0].n];
    if (c && c.tag && !(resToday() && resToday().src.startsWith('攜帶'))) { setResonance(c.tag, `每日一牌：${c.zh}`); save(); } return r; };
})();

/* ---------------- 道具袋與增益 ---------------- */
const itemDef = id => (S.itemDefs || []).find(x => x.id === id);
function bagAdd(id, n = 1){ if (!itemDef(id)) return; S.bag[id] = (S.bag[id] || 0) + n; S.stats.itemsGot = (S.stats.itemsGot || 0) + n; }
function buffsActive(){ const now = Date.now(); LK().buffs = (LK().buffs || []).filter(b => (!b.until || new Date(b.until).getTime() > now) && (b.uses == null || b.uses > 0)); return LK().buffs; }
const buffVal = fx => buffsActive().filter(b => b.fx === fx).reduce((s, b) => s + (+b.v || 0), 0);
function buffUse(fx){ const b = buffsActive().find(x => x.fx === fx && x.uses != null); if (!b) return 0; b.uses--; return +b.v || 1; }
A.useItem = el => {
  const it = itemDef(el.dataset.id); if (!it || !(S.bag[it.id] > 0)) return;
  if (it.fx === 'resonance'){
    return sheet(`<div class="sheet-h"><h3>${esc(it.name)}：今天要和什麼共鳴？</h3></div><div class="chips">${Object.entries(TAGS).map(([k, t]) => `<button class="chip" data-a="useResonance" data-k="${k}" data-id="${it.id}">${ic(t.icon)}${esc(t.name)}</button>`).join('')}</div>`);
  }
  S.bag[it.id]--; S.stats.buffsUsed = (S.stats.buffsUsed || 0) + 1;
  if (it.fx === 'rested'){ const P = S.seasonPass; P.rested = Math.min(RR().restedMax + perkSum('restedMax'), (P.rested || 0) + it.v); }
  else if (it.fx === 'affinity'){ const n = npcById(it.npc || 'np_pets'); if (n) gainAff(n, it.v); }
  else if (it.fx === 'bells'){ award(it.v, 0, true); }
  else LK().buffs.push({id: uid('bf'), itemId: it.id, fx: it.fx, v: it.v, until: it.hours ? new Date(Date.now() + it.hours * 3600000).toISOString() : '', uses: it.uses != null ? it.uses : null});
  emit('item:use', it); sfx('chord'); commit();
  itemGet({icon: iconOr(it.icon, 'gift'), color: safeColor(it.color), title:`使用了「${it.name}」`, sub: it.desc, who:'道具袋'});
};
A.useResonance = el => { const it = itemDef(el.dataset.id); if (!it || !(S.bag[it.id] > 0)) return closeSheet(); S.bag[it.id]--; S.stats.buffsUsed = (S.stats.buffsUsed || 0) + 1; closeSheet(); LK().res = null; setResonance(el.dataset.k, it.name); commit(); };
function buffChips(){
  const bs = buffsActive(); if (!bs.length) return '';
  return `<div class="chips">${bs.map(b => { const it = itemDef(b.itemId) || {name:'增益', icon:'sparkle', color:'#FFCF3F'}; const left = b.until ? Math.max(0, Math.round((new Date(b.until) - Date.now()) / 3600000)) : 0;
    return `<span class="tag" style="--tg:${safeColor(it.color)}">${ic(iconOr(it.icon, 'sparkle'))}${esc(it.name)}${b.uses != null ? ` · 剩 ${b.uses} 次` : left ? ` · 約 ${left} 小時` : ' · 不到 1 小時'}</span>`; }).join('')}</div>`;
}

/* ---------------- 素材：依標籤掉落 ---------------- */
const TAG_DROP = {art:'fr_ink', commission:'fr_coin', money:'fr_coin', english:'fr_page', study:'fr_page', write:'fr_page', pets:'fr_moss', home:'fr_moss',
  body:'fr_mint', care:'fr_mint', mind:'fr_mint', manifest:'fr_stardust', tarot:'fr_moon', crystal:'fr_moon', dream:'fr_shell', shift:'fr_shell', social:'fr_thread'};
const TIER_DROP_QTY = {low:1, daily:1, weekly:2, main:3, monthly:2, seasonal:3, yearly:5};
function tagDrop(q){
  const tags = questTags(q), tag = tags.find(t => TAG_DROP[t] && fragById(TAG_DROP[t])); if (!tag) return null;
  const chance = (RR().tagDrop || 0) + perkSum('dropTag', tags) + buffUse('drop');
  if (Math.random() * 100 >= chance * RR().dropMult) return null;
  const n = TIER_DROP_QTY[q.tier] || 1; S.stats.materialsGot = (S.stats.materialsGot || 0) + n; return grantFragment(TAG_DROP[tag], n);
}

/* ---------------- 任務完成：核心連動 ---------------- */
(function(){
  const _qd = A.questDone;
  A.questDone = el => {
    const q = S.quests.find(x => x.id === el.dataset.id); if (!q || q.status === 'done') return;
    if (!questOpen(q)) return banner(`這個任務還鎖著：${questLockReason(q)}`, '任務公會', 'lock');
    _qd(el);
    if (q.status !== 'done') return;
    q.doneCount = (q.doneCount || 0) + 1;
    emit('quest:done', q); commit();
  };
})();
onEv('quest:done', q => {
  const tags = questTags(q), res = resToday();
  let pct = perkSum('bellsTag', tags); if (res && tags.includes(res.tag)) pct += RR().resonanceBells || 0;
  const extra = Math.round((q.rewardBells || 0) * pct / 100); if (extra > 0) award(extra, 0, true);
  const f = tagDrop(q);
  if (extra > 0 || f) setTimeout(() => banner(`${extra ? `加成 +${extra} 鈴錢` : ''}${extra && f ? '、' : ''}${f ? `撿到 ${f.name}` : ''}`, res && tags.includes(res.tag) ? '今日共鳴' : '技能被動', f ? iconOr(f.icon) : 'bells'), 1300);
  chainCheck(q);
});
/* 低電量：被動 & 心情連動的提示卡 */
function moodHintCard(){
  const h = LK().moodHint; if (!h || h.day !== todayYMD() || h.dismissed) return '';
  const want = h.state === '鬱期' ? 'low' : 'surge'; if (S.profile.energyMode === want) return '';
  const e = ENERGY[want];
  return `<div class="card tight mt3 mood-hint"><div class="row">${ic(e.icon)}<div class="grow"><div class="b sm">今天記成「${esc(h.state)}」</div><div class="xs muted">${want === 'low' ? '要切到低電量模式嗎？任務會只推薦 1～5 分鐘的，做到就有加碼。' : '要切到能量導流嗎？推薦會換成創作任務，花台幣的獎勵會先進冷靜箱。'}</div></div></div>
    <div class="btn-row mt2"><button class="btn sm primary" data-a="energy" data-k="${want}">${ic(e.icon)}切到${esc(e.short)}</button><button class="btn sm ghost" data-a="moodHintOff">先不用</button></div></div>`;
}
A.moodHintOff = () => { if (LK().moodHint) LK().moodHint.dismissed = true; commit(); };
(function(){
  const _ml = A.moodLog;
  A.moodLog = el => { _ml(el); const st = el.dataset.k; S.stats.moodCount = (S.stats.moodCount || 0) + 1; skillGain('sk_heal', 5, '記下心情');
    LK().moodHint = (st === '鬱期' || st === '輕躁' || st === '高張力') ? {day: todayYMD(), state: st} : null; emit('mood', st); save(); };
  const _cd = A.careDone; if (_cd) A.careDone = el => { const t = S.selfCareTiers.find(x => x.id === el.dataset.id), before = t && t.lastDoneDate; _cd(el); if (t && t.lastDoneDate && t.lastDoneDate !== before){ skillGain('sk_heal', 8 + t.level * 6, t.name); skillGain('sk_body', 4 + t.level * 2, t.name); S.stats.careDone = (S.stats.careDone || 0) + 1; emit('care', t); commit(); } };
  const hookNew = (key, fn) => { const sc = SCHEMA[key]; if (!sc) return; const oc = sc.onCreated; sc.onCreated = (n, pid) => { oc && oc(n, pid); try { fn(n); } catch (e) { console.error(e); } }; };
  hookNew('diary', () => { skillGain('sk_write', 10, '寫日記'); S.stats.diaryCount = (S.stats.diaryCount || 0) + 1; });
  hookNew('ocIdea', () => skillGain('sk_write', 4, 'OC 設定'));
  hookNew('tx', n => { if (n.type === 'expense' && /毛孩|貓砂|墊料/.test(n.category || '')) skillGain('sk_beast', 3, '毛孩支出'); if (n.type === 'income') S.stats.incomeTx = (S.stats.incomeTx || 0) + 1; emit('tx', n); });
  hookNew('event', () => skillGain('sk_home', 2, '排行程'));
  hookNew('shiftScript', () => skillGain('sk_write', 6, '寫 Shifting 劇本'));
  hookNew('crystal', c => { if (!LK().carry) LK().carry = c.id; });
})();

/* ---------------- 每次存檔前的連動掃描（只會加、不會減） ---------------- */
function diffGain(key, sid, per, why){
  const seen = LK().seen, cur = statVal(key);
  if (seen[key] === undefined){ seen[key] = cur; return; }
  if (cur > seen[key]){ skillGain(sid, Math.min(60, (cur - seen[key]) * per), why); }
  seen[key] = cur;
}
function syncSavings(){
  const a = assetsTotal(); let hit = null;
  S.quests.forEach(q => (q.subtasks || []).forEach(s => { if (s.autoTWD > 0 && !s.done && a >= s.autoTWD){ s.done = true; hit = {q, s}; } }));
  if (hit){ skillGain('sk_caravan', 15, '存款里程碑'); setTimeout(() => banner(`存款到了 ${money(hit.s.autoTWD)}，「${hit.s.text}」自動打勾了`, '商隊金幣學', 'bells'), 900); }
}
function sweepCommissions(){
  const seen = LK().seen;
  S.commissions.forEach(c => { const k = 'cm:' + c.id; if (c.stage === '已交稿' && !seen[k]){ seen[k] = 1; skillGain('sk_art', 25, `交稿：${c.title}`); skillGain('sk_caravan', 12, `交稿：${c.title}`); S.stats.commissionsDelivered = (S.stats.commissionsDelivered || 0) + 1; passExp(10, true); } });
}
function sweepMail(){
  const L = LK(); (S.mailRules || []).forEach(r => {
    if (L.mailSent.includes(r.id) || statVal(r.stat) < r.gte) return;
    L.mailSent.push(r.id); deliverLetter(r.npcId, r.subject, r.body, r.kind || 'letter');
    setTimeout(() => banner(`${(npcById(r.npcId) || {name:'有人'}).name} 寄來一封信：「${r.subject}」`, '神秘信箱', 'mail'), 2200);
  });
}
/* 自動進度：任務綁定一個統計值，解鎖後每增加 per 就 +1（停在最後一格，等你親手蓋章） */
function trackSweep(){
  S.quests.forEach(q => {
    if (!q.track || !q.track.stat || q.status !== 'todo' || !questOpen(q) || !(q.target > 1)) return;
    const cur = statVal(q.track.stat); if (q.trackBase == null){ q.trackBase = cur - (q.progress || 0) * (q.track.per || 1); return; }
    const p = Math.min(q.target - 1, Math.floor((cur - q.trackBase) / (q.track.per || 1)));
    if (p > (q.progress || 0)){ q.progress = p; if (p === q.target - 1) setTimeout(() => banner(`「${q.title}」只差最後一步，去蓋章吧`, '任務公會', 'flag'), 1000); }
  });
}
let LINK_SWEEPING = false;
function linkSweep(){
  if (LINK_SWEEPING || !S.links) return; LINK_SWEEPING = true;
  try {
    syncSavings(); sweepCommissions();
    diffGain('affReceived', 'sk_manifest', 3, '接收暗示'); diffGain('escapes', 'sk_heal', 4, '去避難小島'); diffGain('fortuneDraws', 'sk_witch', 3, '神社籤詩');
    diffGain('mailRead', 'sk_social', 2, '讀信'); diffGain('bountiesSealed', 'sk_caravan', 10, '蓋下蠟印'); diffGain('wheelSpins', 'sk_social', 1, '轉盤決定');
    diffGain('overrides', 'sk_dream', 2, '覆寫'); diffGain('crafted', 'sk_home', 3, '合成');
    trackSweep(); checkUnlocks(); sweepMail();
  } catch (e) { console.error('[linkSweep]', e); }
  LINK_SWEEPING = false;
}
(function(){ const _c = commit; commit = function(){ linkSweep(); _c(); }; })();

/* ---------------- 統計值：可被印章、任務門檻、信件條件使用 ---------------- */
(function(){
  const _sv = statVal;
  const calc = {
    txCount:() => S.transactions.length, moodLogs:() => S.moodLogs.filter(m => m.state).length, diaryCount:() => S.privateDiary.length, crystalsOwned:() => S.crystals.length,
    skillTotal:() => S.lifeSkills.reduce((s, x) => s + x.level, 0), skillMax:() => Math.max(0, ...S.lifeSkills.map(x => x.level)),
    tarotDex:() => (S.tarotDex || []).filter(n => n < 22).length, tarotDexAll:() => (S.tarotDex || []).length,
    fragTotal:() => S.fragments.reduce((s, f) => s + f.count, 0), petCount:() => (S.pets || []).length, ocCount:() => S.ocIdeas.length,
    recipesTried:() => S.craftingRecipes.filter(r => r.crafted > 0).length, placesVisited:() => S.expeditions.filter(e => e.history.length).length,
    bossKinds:() => S.bosses.filter(b => b.defeatCount > 0).length, gachaUnique:() => new Set(S.gachaHistory.map(h => h.itemId)).size,
    titlesUnlocked:() => S.titleParts.prefixes.filter(x => !x.locked).length + S.titleParts.suffixes.filter(x => !x.locked).length,
    npcMaxAff:() => Math.max(0, ...S.mailbox.npcs.map(n => n.affinity)), lettersGot:() => S.mailbox.letters.length,
    questsLater:() => S.quests.filter(q => q.status === 'later').length, practiceLogs:() => S.shiftingLogs.length + S.telekinesisLogs.length,
    affCount:() => S.affirmationFolders.reduce((s, f) => s + f.items.length, 0), chainsDone:() => (S.links ? S.links.chainsDone.length : 0), savingsTWD:() => assetsTotal(), assets:() => assetsTotal()
  };
  statVal = function(k){ return calc[k] ? calc[k]() : _sv(k); };
})();

/* ---------------- 奇遇：季節、能量、技能條件 ---------------- */
function fateOk(f){
  if (!f.enabled) return false;
  if (f.season && f.season !== seasonOf().id) return false;
  if (Array.isArray(f.energy) && f.energy.length && !f.energy.includes(S.profile.energyMode)) return false;
  if (f.needSkill){ const [id, lv] = String(f.needSkill).split(':'); const sk = skillById(id); if (sk && sk.level < +lv) return false; }
  return true;
}
spawnFate = function(){
  const list = S.fates.filter(fateOk); if (!list.length){ scheduleFate(); return; }
  const f = pick(list); S.tierState.fate.active = {id: uid('fa'), fateId: f.id, spawnAt: nowISO(), expireAt: new Date(Date.now() + RR().fateExpireMin * 60000).toISOString(), accepted: false};
};
(function(){
  const _fd = A.fateDone;
  A.fateDone = () => {
    const fa = activeFate(); if (!fa) return; const f = fa.f;
    _fd();
    const pct = perkSum('fateBells'), dbl = buffUse('fateDouble');
    const extra = Math.round(f.rewardBells * pct / 100) + (dbl ? f.rewardBells : 0); if (extra) award(extra, 0, true);
    const sk = (f.tags || []).map(t => skillsForTag(t)[0]).find(Boolean); if (sk) skillGain(sk.id, 6, f.title);
    emit('fate:done', f); commit();
  };
})();

/* ---------------- NPC 好感：社交被動加成 ---------------- */
(function(){ const _ga = gainAff; gainAff = function(n, v){ return _ga(n, v > 0 ? Math.round(v * (1 + perkSum('affinity') / 100)) : v); }; })();

/* ---------------- Boss：被動與道具加成 ---------------- */
(function(){
  const _bh = bossHit;
  bossHit = function(min, src = ''){
    let pct = 0;
    if (String(src).startsWith('弱點')) pct = perkSum('bossWeak') + buffVal('bossWeak');
    else pct = perkSum('focusDmg') + buffVal('focusDmg');
    return _bh(min * (1 + pct / 100), src);
  };
})();

/* ---------------- 每日寶箱：被動可以多一個選項 ---------------- */
(function(){
  const _rc = rollChest;
  rollChest = function(){
    const out = _rc(); const want = 3 + (perkSum('chest4') ? 1 : 0) + (buffUse('chest4') ? 1 : 0);
    const pool = RR().dailyChest.filter(x => !out.some(o => o.id === x.id));
    while (out.length < Math.min(5, want) && pool.length){ const x = wpick(pool); out.push({...x}); pool.splice(pool.indexOf(x), 1); }
    return out;
  };
})();

/* ---------------- 遠征：速度、額外伴手禮、技能 ---------------- */
(function(){
  const _go = A.expGo;
  A.expGo = el => {
    _go(el); const e = S.expeditions.find(x => x.id === el.dataset.id); if (!e || !e.run || e.run.boosted) return;
    const pct = Math.min(60, perkSum('expSpeed') + buffUse('expSpeed'));
    if (pct > 0){ const st = new Date(e.run.startAt).getTime(), en = new Date(e.run.endAt).getTime(); e.run.endAt = new Date(st + (en - st) * (1 - pct / 100)).toISOString(); e.run.boosted = pct; save(); }
  };
  const _cl = A.expClaim;
  A.expClaim = el => {
    const e = S.expeditions.find(x => x.id === el.dataset.id), before = S.stats.expeditionsDone;
    _cl(el);
    if (!e || S.stats.expeditionsDone === before) return;
    const extra = perkSum('expLoot') + buffUse('expLoot');
    if (extra > 0 && e.fragId){ grantFragment(e.fragId, extra); S.stats.materialsGot = (S.stats.materialsGot || 0) + extra; }
    if (e.skillId) skillGain(e.skillId, 15, `遠征：${e.name}`);
    emit('expedition:return', e); commit();
  };
})();

/* ---------------- 合成：技能門檻、返還素材、產出道具 ---------------- */
const recipeLock = r => { if (!r.needSkill) return ''; const [id, lv] = String(r.needSkill).split(':'); const sk = skillById(id); return sk && sk.level < +lv ? `${sk.name} Lv.${lv}` : ''; };
(function(){
  const _cr = A.craft;
  A.craft = el => {
    const r = S.craftingRecipes.find(x => x.id === el.dataset.id); if (!r) return;
    const lock = recipeLock(r); if (lock) return banner(`這個配方需要 ${lock} 才會解鎖`, '鍊金工坊', 'lock');
    const before = r.crafted; _cr(el); if (r.crafted === before) return;
    if (r.skillId) skillGain(r.skillId, 8, `合成：${r.name}`);
    const pct = perkSum('craftRefund');
    if (pct && Math.random() * 100 < pct){ const i = pick(r.inputs); const f = fragById(i.fragmentId); if (f){ f.count += 1; setTimeout(() => banner(`手很巧，${f.name} 退回了 1 份`, '鍊金工坊', iconOr(f.icon)), 1600); } }
    emit('craft', r); commit();
  };
})();

/* ---------------- 扭蛋：遊戲內獎勵、回憶膠囊、幻想盲盒 ---------------- */
Object.assign(KIND_ICON, {loot:'chest', memory:'scroll', oc_new:'bulb', shift_new:'swirl', title:'tag', joy:'heart'});
function memoryPick(src){
  const fmt = iso => (iso || '').slice(0, 10);
  const srcs = {
    quest:() => { const l = S.quests.filter(q => q.doneAt); const q = l.length && pick(l); return q && [`${fmt(q.doneAt)} 的你`, `完成了「${q.title}」。那一天你有好好出現。`]; },
    override:() => { const m = S.manifestLogs.length && pick(S.manifestLogs); return m && [`${fmt(m.at)} 的覆寫`, `「${m.label}」寫成了 ${m.value}${m.unit || ''}。${m.statement || ''}`]; },
    tarot:() => { const h = S.tarotHistory.length && pick(S.tarotHistory); return h && [`${fmt(h.at)} 抽到的牌`, h.cards.map(c => (TAROT[c.n] || {zh:'?'}).zh + (c.rev ? '（逆）' : '')).join('、') + (h.note ? `\n你那時寫：${h.note}` : '')]; },
    mail:() => { const l = S.mailbox.letters.length && pick(S.mailbox.letters); return l && [`${fmt(l.at)} 的信`, `${l.subject}\n${String(l.body).slice(0, 80)}`]; },
    expedition:() => { const all = S.expeditions.flatMap(e => e.history.map(h => ({e, h}))); const x = all.length && pick(all); return x && [`${fmt(x.h.at)} 的遠征`, `${x.h.unit} 從「${x.e.name}」回來，帶著：${x.h.loot.map(l => l.text).join('、')}`]; },
    mood:() => { const l = S.moodLogs.filter(m => m.note); const m = l.length && pick(l); return m && [`${m.date} 的心情`, `${m.state || ''}　${m.note}\n那天也過去了，你還在這裡。`]; },
    chronicle:() => { const c = S.chronicles.length && pick(S.chronicles); return c && [c.title, c.poem]; }
  };
  const order = [src, ...Object.keys(srcs).filter(k => k !== src)];
  for (const k of order){ const r = srcs[k] && srcs[k](); if (r) return r; }
  return ['還沒有回憶', '等你多走幾天，這台機器就會吐出你自己的故事。'];
}
function resolvePrize(p, m){
  if (p.kind === 'memory'){ const [t, d] = memoryPick(p.src); p.title = `回憶：${t}`; p.detail = d; }
  if (p.kind === 'oc_new'){ S.ocIdeas.unshift({id: uid('oc'), title: p.title, hair:'', species:'', contrast:'', accessory:'', palette:[], note:`來自扭蛋「${m.name}」：${p.detail}`, fav:false, at: nowISO()}); skillGain('sk_art', 5, '幻想盲盒'); }
  if (p.kind === 'shift_new'){ S.shiftingScripts.unshift({id: uid('sc'), folder:'扭蛋靈感', title: p.title, world: p.detail, identity:'', details:'', updatedAt: nowISO()}); skillGain('sk_shift', 5, '幻想盲盒'); }
  if (p.reward && p.reward.type === 'pack') ['fr_ink', 'fr_coin', 'fr_page', 'fr_moss', 'fr_mint', 'fr_moon', 'fr_shell', 'fr_thread'].forEach(f => grantFragment(f, p.reward.amount || 2));
  else if (p.reward) grantReward(p.reward, 'gacha');
  emit('gacha:prize', {p, m});
}

/* ---------------- 毛孩照護 ---------------- */
const PET_ACTS = [['feed', '餵飯', 'cup'], ['water', '換水', 'drop'], ['clean', '清理', 'leaf'], ['play', '陪玩', 'heart'], ['brush', '梳毛', 'feather'], ['check', '健康檢查', 'eye']];
function petDay(){ const c = S.petCare; if (c.day !== todayYMD()){ c.day = todayYMD(); c.done = {}; } return c; }
A.petCare = el => {
  const p = S.pets.find(x => x.id === el.dataset.id), act = el.dataset.k; if (!p) return;
  const c = petDay(), list = c.done[p.id] = c.done[p.id] || [];
  if (list.includes(act)){ list.splice(list.indexOf(act), 1); sfx('pop'); return commit(); }
  if (!Object.values(c.done).some(l => l.length)) S.stats.petCareDays = (S.stats.petCareDays || 0) + 1;
  list.push(act); S.stats.petCares = (S.stats.petCares || 0) + 1;
  const bells = Math.round((RR().petBells || 15) * (1 + perkSum('petBonus') / 100)); award(bells, 0);
  skillGain('sk_beast', 6, `${p.name}：${(PET_ACTS.find(a => a[0] === act) || [, act])[1]}`); passExp(2);
  const n = npcById('np_pets'); if (n) gainAff(n, 1);
  if (p.acts.every(a => list.includes(a))){ S.stats.petFullDays = (S.stats.petFullDays || 0) + 1; setTimeout(() => banner(`${p.name} 今天的照護都做完了，毛孩守護隊給你一個大大的蹭蹭`, '毛孩', 'paw'), 400); }
  emit('pet:care', {p, act}); sfx('xylo'); commit();
};
PAGES.pets = {title:'毛孩照護', icon:'paw', render:() => {
  const c = petDay(), evs = eventsOn(todayYMD()).filter(e => e.categoryId === 'cc_pet'), sk = skillById('sk_beast'), n = npcById('np_pets');
  return `<div class="card tight"><div class="row">${ic('paw')}<div class="grow"><div class="b">今天的照護打卡</div><div class="xs muted">每個動作每天第一次打卡 +${RR().petBells || 15} 鈴錢，也會練「守護獸飼育」。點錯了再點一次就取消。</div></div></div>
    <div class="row xs mt2" style="gap:6px;flex-wrap:wrap">${sk ? `<span class="tag">${ic('paw')}${esc(sk.name)} Lv.${sk.level}</span>` : ''}${n ? `<span class="tag">${ic('heart')}${esc(n.name)} 好感 ${n.affinity}</span>` : ''}<span class="tag leaf">累計 ${S.stats.petCares || 0} 次</span></div></div>
  ${evs.length ? `${sec('今天的毛孩行程')}<div>${evs.map(evRow).join('')}</div>` : ''}
  <div class="mt3">${S.pets.map(p => { const d = c.done[p.id] || []; return `<div class="card pet-card" style="--pc:${safeColor(p.color)}"><div class="row between top"><div class="row" style="gap:10px"><span class="pet-ico">${ic(iconOr(p.icon, 'paw'))}</span><div><div class="b">${esc(p.name)}</div><div class="xs muted">${esc(p.kind || '')}${p.note ? ` · ${esc(p.note)}` : ''}</div></div></div><button class="btn icon sm ghost" data-a="crud" data-s="pet" data-id="${p.id}" aria-label="編輯 ${esc(p.name)}">${ic('edit')}</button></div>
    <div class="pet-acts mt2">${p.acts.map(k => { const a = PET_ACTS.find(x => x[0] === k) || [k, k, 'paw'], on = d.includes(k); return `<button class="pa ${on ? 'on' : ''}" data-a="petCare" data-id="${p.id}" data-k="${k}" aria-pressed="${on}">${ic(on ? 'check' : a[2])}<span>${a[1]}</span></button>`; }).join('')}</div></div>`; }).join('') || emptyBox('paw', '還沒有毛孩資料，新增一組吧。')}</div>
  <button class="add-tile" data-a="crud" data-s="pet">${ic('plus')}新增毛孩或一組毛孩</button>`;
}};
SCHEMA.pet = {name:'毛孩', prefix:'pt', icon:'paw', list:() => S.pets, defaults:() => ({name:'', kind:'', color:'#77C35B', icon:'paw', note:'', acts:['feed', 'water', 'clean', 'play']}),
  fields:() => [{k:'name', label:'名字（也可以是一組，例如「兔兔區」）', required:true}, {k:'kind', label:'種類或數量', ph:'例如：兔子 ×7'}, {k:'note', label:'小筆記', ph:'例如：週六剪指甲'}, {k:'color', label:'代表色', type:'color'},
    {k:'acts', label:'每天要打卡的照護', type:'chips', options:PET_ACTS.map(([v, l]) => ({v, l}))}]};

/* ---------------- 道具袋頁 ---------------- */
PAGES.bag = {title:'道具袋', icon:'gift', render:() => {
  const own = (S.itemDefs || []).filter(it => S.bag[it.id] > 0), rest = (S.itemDefs || []).filter(it => !(S.bag[it.id] > 0));
  const res = resToday();
  return `<div class="card tight"><div class="b">正在生效</div>${res ? `<p class="xs mt2">${ic(TAGS[res.tag].icon)} 今日共鳴：<b>${esc(tagName(res.tag))}</b>（${esc(res.src)}）</p>` : '<p class="xs muted mt2">今天還沒有共鳴。抽每日一牌、攜帶一顆水晶，或用「共鳴線香」都可以。</p>'}${buffChips() ? `<div class="mt2">${buffChips()}</div>` : ''}</div>
  ${sec('我的道具', `<span class="xs faint">在鍊金工坊合成，或從扭蛋、寶箱、遠征拿到</span>`)}
  <div class="list">${own.map(it => `<div class="li"><span class="ico" style="--ib:${safeColor(it.color)}33;--ic:${safeColor(it.color)}">${ic(iconOr(it.icon, 'gift'))}</span><span class="grow"><span class="t">${esc(it.name)} <b class="tnum">×${S.bag[it.id]}</b></span><span class="s wrap">${esc(it.desc)}</span></span><button class="btn sm primary" data-a="useItem" data-id="${it.id}">使用</button></div>`).join('') || emptyBox('gift', '道具袋還空空的。去鍊金工坊合成第一個吧。')}</div>
  ${rest.length ? `${sec('道具圖鑑')}<div class="list">${rest.map(it => `<div class="li off"><span class="ico">${ic(iconOr(it.icon, 'gift'))}</span><span class="grow"><span class="t">${esc(it.name)}</span><span class="s wrap">${esc(it.desc)}</span></span></div>`).join('')}</div>` : ''}`;
}};

/* ---------------- 圖鑑頁：所有收集一次看完 ---------------- */
PAGES.dex = {title:'圖鑑', icon:'book', render:() => {
  const rows = [
    ['塔羅牌', 'cards', statVal('tarotDexAll'), TAROT.length], ['水晶', 'gem', S.crystals.length, 0], ['OC 靈感卡', 'bulb', S.ocIdeas.length, 0],
    ['扭蛋獎項', 'gacha', statVal('gachaUnique'), S.gachaMachines.reduce((s, m) => s + m.pool.length, 0)], ['合成過的配方', 'hammer', statVal('recipesTried'), S.craftingRecipes.length],
    ['去過的遠征地點', 'compass', statVal('placesVisited'), S.expeditions.length], ['擊敗過的 Boss', 'sword', statVal('bossKinds'), S.bosses.length],
    ['印章', 'stamp', S.achievements.filter(a => a.unlockedAt).length, S.achievements.length], ['稱號詞彙', 'tag', statVal('titlesUnlocked'), S.titleParts.prefixes.length + S.titleParts.suffixes.length],
    ['技能被動', 'tree', perkList().length, S.lifeSkills.reduce((s, x) => s + (x.perks || []).length, 0)], ['主線鏈', 'flag', LK().chainsDone.length, (S.questChains || []).length],
    ['道具', 'gift', (S.itemDefs || []).filter(it => (S.bag[it.id] || 0) > 0).length, (S.itemDefs || []).length]
  ];
  return `<div class="card tight"><div class="b">收藏總覽</div><p class="xs muted">每一格都只會增加，不會減少。慢慢收就好。</p></div>
  <div class="list mt3">${rows.map(([l, i, n, t]) => `<div class="li"><span class="ico">${ic(i)}</span><span class="grow"><span class="t">${l}</span>${t ? barHTML(Math.min(100, n / t * 100), 'var(--c-star)', 'thin') : ''}</span><b class="tnum sm">${n}${t ? ` / ${t}` : ''}</b></div>`).join('')}</div>
  ${sec('素材')}<div class="frag-grid">${S.fragments.map(f => `<div class="frag" style="--fc:${safeColor(f.color)}"><span class="fi">${ic(iconOr(f.icon))}</span><b class="tnum">${f.count}</b><small class="wrap">${esc(f.name)}</small></div>`).join('')}</div>
  ${sec('練習圖鑑')}${Object.keys(DEX).map(dexCard).join('')}`;
}};

/* ---------------- 技能樹頁（取代 v5 版本）：標籤、被動、相關任務 ---------------- */
viewSkills = function(){
  const total = S.lifeSkills.reduce((s, x) => s + x.level, 0), on = perkList().length;
  return `<div class="card"><div class="row between"><div class="b">${S.lifeSkills.length} 大生活技能</div><span class="tag star tnum">總等級 ${total}</span></div>${radarSVG()}<p class="xs muted center">任務會依標籤同時餵好幾個技能。Lv.3、5、8、10 會解鎖被動，真的改變其他系統。已解鎖 ${on} 個被動。</p></div>
  <div class="list mt3">${S.lifeSkills.map(s => { const need = skillNeed(s), open = UI.skillOpen === s.id, ov = s.linkedOverrideId ? ovById(s.linkedOverrideId) : null;
    const rel = S.quests.filter(q => q.status === 'todo' && questOpen(q) && questSkillPlan(q).prim === s.id).length, next = (s.perks || []).find(p => p.lv > s.level);
    return `<div class="skill-card ${open ? 'open' : ''}" style="--sc:${safeColor(s.color)}"><button class="sk-head" data-a="skillOpen" data-id="${s.id}" aria-expanded="${open}"><span class="sk-ico">${ic(iconOr(s.icon, 'star'))}<i class="tnum">${s.level}</i></span><span class="grow"><span class="b">${esc(s.name)}</span>${barHTML(s.exp / need * 100, safeColor(s.color), 'thin')}<span class="xs muted tnum">${s.exp}/${need} EXP${next ? ` · 下個被動 Lv.${next.lv}` : ''}</span></span>${ic('chev')}</button>
      ${open ? `<div class="sk-body"><p class="xs muted">${esc(s.desc)}</p>
        ${(s.tags || []).length ? `<div class="chips mt2">${s.tags.map(t => `<span class="tag" style="--tg:${(TAGS[t] || {}).color}">${ic((TAGS[t] || {}).icon || 'tag')}${esc(tagName(t))}</span>`).join('')}<span class="xs faint">${rel} 個任務主要練這項</span></div>` : ''}
        ${(s.perks || []).length ? `<div class="perk-list mt2">${s.perks.map(p => `<div class="perk ${s.level >= p.lv ? 'on' : ''}"><span class="plv tnum">Lv.${p.lv}</span><span class="grow"><b>${esc(p.name)}</b><small>${esc(p.text)}</small></span>${ic(s.level >= p.lv ? 'check' : 'lock')}</div>`).join('')}</div>` : `<p class="xs"><b>升級加成：</b>${esc(s.perk || '')}</p>`}
        ${ov ? `<p class="xs mt2">升級時「${esc(ov.label)}」也會前進一步。</p>` : ''}
        <div class="btn-row mt2"><button class="btn sm primary" data-a="skillPractice" data-id="${s.id}" data-n="10">${ic('plus')}記一次練習 +10</button><button class="btn sm soft" data-a="skillPractice" data-id="${s.id}" data-n="30">${ic('plus')}長練習 +30</button><button class="btn sm ghost" data-a="crud" data-s="skill" data-id="${s.id}">${ic('edit')}編輯</button></div>
        ${s.log.length ? `<div class="sk-log">${s.log.slice(0, 5).map(l => `<span><b>+${l.exp}</b> ${esc(l.why || '練習')}<small>${esc(fmtDT(l.at, false))}</small></span>`).join('')}</div>` : ''}</div>` : ''}</div>`; }).join('')}</div>
  <button class="add-tile" data-a="crud" data-s="skill">${ic('plus')}新增自訂技能</button>`;
};
(function(){
  const sc = SCHEMA.skill; if (!sc) return; const fl = sc.fields, df = sc.defaults;
  sc.defaults = () => Object.assign(df(), {tags:[], perks:[]});
  sc.fields = () => { const f = fl(); f.splice(2, 0, {k:'tags', label:'訂閱的標籤（帶這些標籤的任務會餵這項技能）', type:'chips', options:Object.entries(TAGS).map(([v, t]) => ({v, l:t.name}))}); return f; };
  const qs = SCHEMA.quest, qf = qs.fields, qd = qs.defaults;
  qs.defaults = () => Object.assign(qd(), {tags:[], doneCount:0});
  qs.fields = () => { const f = qf(); const at = f.findIndex(x => x.k === 'category'); f.splice(at + 1, 0, {k:'tags', label:'標籤（決定餵哪些技能、掉哪種素材；不選就自動判斷）', type:'chips', options:Object.entries(TAGS).map(([v, t]) => ({v, l:t.name}))}); return f; };
})();

/* ---------------- 行事曆：行程一鍵變任務、快速範本 ---------------- */
const CALCAT_TAGS = {cc_pet:['pets'], cc_work:['commission', 'art'], cc_oc:['art', 'write'], cc_witch:['tarot', 'crystal'], cc_self:['care']};
A.evToQuest = el => {
  const e = S.calendarEvents.find(x => x.id === el.dataset.id); if (!e) return;
  if (S.quests.some(q => q.fromEvent === e.id + '@' + UI.cal.sel && q.status === 'todo')) return toast('這個行程今天已經是任務了。');
  const tags = CALCAT_TAGS[e.categoryId] || [];
  S.quests.push({...SCHEMA.quest.defaults(), id: uid('q'), title: e.title, tier:'daily', tags, category: (TAGS[tags[0]] || {}).name || '生活', durationMin: 15, rewardBells: 100, energyFit:['low', 'steady', 'surge'], note:`來自行事曆 ${UI.cal.sel}${e.start && !e.allDay ? ' ' + e.start : ''}`, fromEvent: e.id + '@' + UI.cal.sel, createdAt: nowISO(), updatedAt: nowISO()});
  S.stats.evQuests = (S.stats.evQuests || 0) + 1; sfx('stamp'); commit(); banner(`「${e.title}」放進今日任務了`, '行事曆', 'calendar');
};
A.calTpl = el => { const t = (S.calTemplates || [])[+el.dataset.i]; if (!t) return; crud('event', null, null, {...t.preset, date: UI.cal.sel}); };
(function(){
  const pg = PAGES.calendar; if (!pg) return; const r = pg.render;
  pg.render = (...a) => {
    const evs = eventsOn(UI.cal.sel);
    return r(...a) + `${evs.length ? `${sec('把行程變成任務', '<span class="xs faint">完成時會照分類餵技能</span>')}<div class="list">${evs.map(e => `<div class="li"><span class="grow"><span class="t wrap">${esc(e.title)}</span><span class="s">${esc(e.allDay ? '整天' : e.start || '')}</span></span><button class="btn sm soft" data-a="evToQuest" data-id="${e.id}">${ic('flag')}變任務</button></div>`).join('')}</div>` : ''}
      ${(S.calTemplates || []).length ? `${sec('快速範本')}<div class="chips">${S.calTemplates.map((t, i) => `<button class="chip" data-a="calTpl" data-i="${i}">${ic(iconOr(t.icon, 'calendar'))}${esc(t.name)}</button>`).join('')}</div>` : ''}`;
  };
})();

/* ---------------- 水晶頁：今天帶哪一顆 ---------------- */
(function(){
  const pg = PAGES.crystals; if (!pg) return; const r = pg.render;
  pg.render = (...a) => {
    const res = resToday(), cur = S.crystals.find(c => c.id === LK().carry);
    return `<div class="card tight"><div class="b">今天帶哪一顆出門？</div><p class="xs muted">選一顆，會設定今天的共鳴類別（依水晶連結的領域）。${res ? `目前共鳴：<b>${esc(tagName(res.tag))}</b>（${esc(res.src)}）` : ''}</p>
      <div class="chips mt2">${S.crystals.map(c => `<button class="chip ${cur && cur.id === c.id && res ? 'on' : ''}" data-a="carryCrystal" data-id="${c.id}"><i class="cdot" style="--cc:${safeColor(c.color)}"></i>${esc(c.name)} · ${esc(tagName(crystalTag(c)))}</button>`).join('') || '<span class="xs faint">先新增一顆水晶吧。</span>'}</div></div>` + r(...a);
  };
  const sc = SCHEMA.crystal; if (sc){ const fl = sc.fields; sc.fields = () => { const f = fl(); f.push({k:'tag', label:'共鳴類別（不選就依連結領域）', type:'select', options:[{v:'', l:'（自動）'}, ...Object.entries(TAGS).map(([v, t]) => ({v, l:t.name}))]}); return f; }; }
})();

/* ---------------- 公會木板：從接案紀錄生成委託單 ---------------- */
A.bountyFromCm = () => {
  let n = 0;
  S.commissions.forEach(c => { if (c.stage === '已交稿' || S.guildBounties.some(b => b.commissionId === c.id)) return;
    S.guildBounties.push({id: uid('gb'), title: c.title, client: c.client, kind:'commission', commissionId: c.id, amountTWD: c.priceTWD || 0, accountId:'acc_dream', rewardBells: 250, rewardTickets: 1, rewardSeals: 1, deadline: c.due || '', status:'posted', acceptedAt:'', sealedAt:'', note: c.note || ''}); n++; });
  commit(); banner(n ? `從接案紀錄生成了 ${n} 張委託單` : '接案紀錄都已經在木板上了', '公會木板', 'pin');
};
(function(){
  const pg = PAGES.bounty; if (!pg) return; const r = pg.render;
  pg.render = (...a) => r(...a) + `<button class="add-tile" data-a="bountyFromCm">${ic('refresh')}從接案紀錄生成委託單</button>`;
})();

/* ---------------- 商隊金幣學被動：冷靜箱與預算預測 ---------------- */
function budgetInsight(){
  const cool = S.coolingVault.filter(v => v.status === 'cooling'), next = cool.map(v => new Date(v.unlockAt)).sort((a, b) => a - b)[0];
  const left = Math.max(0, rewardBudget() - rewardWeek());
  return `<p class="xs muted budget-note">${ic('wallet')} 商隊金幣學：本週還能兌換 ${money(left)}${cool.length ? `；冷靜箱有 ${cool.length} 個願望，最早 ${esc(fmtDT(next.toISOString()))} 亮起來` : ''}。</p>`;
}

/* ---------------- 首頁：共鳴、增益、心情提示 ---------------- */
(function(){
  const _rs = rpgStrip;
  rpgStrip = function(){
    const res = resToday(), bs = buffsActive();
    const strip = (res || bs.length) ? `<div class="link-strip mt3">${res ? `<button class="lchip press" data-a="openApp" data-p="bag" style="--lc:${TAGS[res.tag].color}">${ic(TAGS[res.tag].icon)}<span>今日共鳴：${esc(tagName(res.tag))}</span></button>` : ''}${bs.length ? `<button class="lchip press" data-a="openApp" data-p="bag" style="--lc:#E0A048">${ic('sparkle')}<span>${bs.length} 個增益生效中</span></button>` : ''}</div>` : '';
    return moodHintCard() + _rs() + strip;
  };
  const _ws = weatherState;
  weatherState = function(){ const w = _ws(), res = resToday(); if (res) w.buffs.unshift({icon: TAGS[res.tag].icon, label:`今日共鳴：${tagName(res.tag)}`, color: TAGS[res.tag].color}); return w; };
})();

/* ---------------- 開機：初始化門檻快照（不跳通知） ---------------- */
function linksBoot(){ if (!S.links) return; checkUnlocks(true); ['affReceived', 'escapes', 'fortuneDraws', 'mailRead', 'bountiesSealed', 'wheelSpins', 'overrides', 'crafted'].forEach(k => { if (LK().seen[k] === undefined) LK().seen[k] = statVal(k); }); S.commissions.forEach(c => { if (c.stage === '已交稿') LK().seen['cm:' + c.id] = 1; }); }
