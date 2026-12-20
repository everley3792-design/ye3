/* =====================================================================
   Sanctuary · OC · Crystals · Passport · Settings
   ===================================================================== */
const BODY_PEACE = ['我的身體今天也很努力，我謝謝它。','我不需要先變成某個樣子，才值得被溫柔對待。','此刻的我，就是完整的我。','我的性別表達是流動的，每一種都屬於我。','我允許自己今天只做最低限度的照顧。'];
PAGES.sanctuary = {title:'身心安全屋', icon:'shield', tb:'var(--c-leaf-bg)', tc:'var(--c-leaf-ink)', render:() => {
  const st = S.settings;
  if (st.pinEnabled && !UI.pinOk){
    return `<div class="card center" style="padding:28px 16px"><div class="h1">${ic('lock').replace('<svg', '<svg style="width:40px;height:40px;margin:0 auto 8px;color:var(--c-leaf-ink)"')}這裡是你的私密空間</div>
      <p class="sm muted mt2">輸入 4 位數 PIN 碼${st.pin === '0000' ? '（示範密碼 0000）' : ''}</p>
      <div class="pin-dots" id="pinDots">${[0,1,2,3].map(i => `<i class="${UI.pinBuf.length > i ? 'on' : ''}"></i>`).join('')}</div>
      <div class="pin-pad">${[1,2,3,4,5,6,7,8,9,'',0,'⌫'].map(k => k === '' ? '<span></span>' : `<button data-a="pin" data-k="${k}" aria-label="${k === '⌫' ? '刪除' : k}" class="tnum">${k}</button>`).join('')}</div></div>`;
  }
  const p = S.profile, bat = p.socialBattery;
  const batColor = bat < 20 ? 'var(--c-indigo)' : bat < 50 ? 'var(--c-ice)' : 'var(--c-leaf)';
  const today = todayYMD(); const todayMood = [...S.moodLogs].reverse().find(m => m.date === today && m.state);
  const gi = p.genderImages.find(g => g.id === p.genderImage);
  UI.bodyPeace = UI.bodyPeace || pick(BODY_PEACE);
  return `
  <div class="card ${bat < 20 ? 'indigo' : 'leaf'}">
    <div class="row between"><span class="b">社交電量計</span>${bat < 20 ? `<span class="retreat">${ic('moon')}宇宙核准閉關中</span>` : `<span class="tag tnum">${bat}%</span>`}</div>
    <div class="battery mt3" style="--bc:${batColor}"><i style="width:${bat}%"></i></div>
    <input type="range" class="mt2" min="0" max="100" value="${bat}" data-in="batSlide" data-ch="batSave" style="--p:${bat}%;--rc:${batColor}" aria-label="社交電量">
    <p class="xs muted mt2">${bat < 20 ? '電量很低的時候，不回訊息、不出門、不解釋，都是被允許的。' : bat < 50 ? '留一點電給自己就好，邀約可以溫柔地延後。' : '電量還不錯，想見誰就去見，累了隨時回來。'}</p>
  </div>

  <div class="sec"><h2>情緒波動紀錄</h2></div>
  <div class="card">
    <div class="mood-btns">${MOODS.map(([k, i, c]) => `<button class="${todayMood && todayMood.state === k ? 'on' : ''}" style="--mc:${c}" data-a="moodLog" data-k="${k}">${ic(i)}${k}</button>`).join('')}</div>
    <div class="row mt3" style="gap:4px;align-items:flex-end;height:46px">${S.moodLogs.filter(m => m.state).slice(-14).map(m => { const mm = MOODS.find(x => x[0] === m.state) || MOODS[1]; const h = {'鬱期':14, '平穩':26, '輕躁':38, '高張力':46}[m.state] || 20; return `<span title="${esc(m.date)} ${esc(m.state)}" style="flex:1;max-width:22px;height:${h}px;border-radius:6px;background:${mm[2]}"></span>`; }).join('') || '<span class="xs faint">紀錄幾天之後，這裡會出現你的情緒小山脈。</span>'}</div>
    <button class="btn sm ghost mt2" data-a="push" data-p="moodHistory">${ic('list')}全部紀錄</button>
  </div>

  <div class="sec"><h2>心理性別流動光譜</h2></div>
  <div class="card sakura">
    <div class="row between"><span class="b sm">今天的我：${esc(gi ? gi.name : '流動中')}</span><span class="tag tnum">${p.genderSpectrum}</span></div>
    <input type="range" class="spectrum-range mt2" min="0" max="100" value="${p.genderSpectrum}" data-in="genderSlide" data-ch="genderSave" aria-label="心理性別光譜">
    <div class="row between xs muted"><span>柔和陰性</span><span>中性流動</span><span>俐落陽性</span></div>
    <div class="chips mt3">${p.genderImages.map(g => `<button class="chip ${p.genderImage === g.id ? 'on' : ''}" data-a="genderImg" data-id="${g.id}"><i class="cdot" style="--cc:${safeColor(g.color)}"></i>${esc(g.name)}</button>`).join('')}</div>
    <button class="aff-card press mt3" data-a="bodyPeace">${ic('heart')}<span><p>${esc(UI.bodyPeace)}</p><span class="hint">今日身體和解肯定語 · 點一下換一句</span></span></button>
  </div>

  <div class="sec"><h2>環境再差也能完成</h2></div>
  ${S.selfCareTiers.map(t => { const done = t.steps.filter(s => s.done).length, all = t.steps.length; const fin = t.lastDoneDate === today; return `<div class="card ${t.level === 1 ? 'ice' : ''}">
    <div class="row between"><div><div class="b">${esc(t.name)}</div><div class="xs muted tnum">${done}/${all} · 完成 +${t.rewardBells} 鈴錢</div></div><button class="btn icon sm ghost" data-a="crud" data-s="selfCare" data-id="${t.id}" aria-label="編輯步驟">${ic('edit')}</button></div>
    <div class="mt3">${t.steps.map(s => `<button class="step ${s.done ? 'on' : ''}" data-a="careStep" data-id="${t.id}" data-sid="${s.id}"><span class="mc">${ic('check')}</span><span class="sm wrap">${esc(s.text)}</span></button>`).join('')}</div>
    ${fin ? `<p class="sm b mt3" style="color:var(--c-leaf-ink)">${ic('check').replace('<svg', '<svg style="display:inline;width:16px;height:16px;vertical-align:-3px"')} 今天已經完成了，真的很棒。</p>` : `<button class="btn ${t.level === 1 ? 'primary' : 'leaf'} block mt3" data-a="careDone" data-id="${t.id}">${ic('check')}${done < all ? `做到這樣就算完成（${done}/${all}）` : '完成！領取獎勵'}</button>`}
    ${t.level === 1 ? '<p class="xs muted mt2">Lv.1 和 Lv.2 一樣算數、一樣有獎勵。</p>' : ''}
  </div>`; }).join('')}

  <div class="sec"><h2>私密日記本</h2><button class="btn sm primary" data-a="crud" data-s="diary">${ic('plus')}寫一篇</button></div>
  <div class="list">${[...S.privateDiary].sort((a, b) => b.at.localeCompare(a.at)).map(d => `<button class="li" data-a="crud" data-s="diary" data-id="${d.id}" style="align-items:flex-start"><span class="ico" style="--ib:var(--c-note);--ic:var(--c-wood-ink)">${ic('book')}</span><span class="grow"><span class="t" style="display:block">${esc(d.title)}</span><span class="s wrap" style="display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden">${esc(d.body)}</span><span class="s tnum">${esc(fmtDT(d.at))} · ${esc(d.mood)}</span></span></button>`).join('') || `<div class="empty">${ic('book')}這裡只屬於你。</div>`}</div>

  <button class="btn block big mt4 escape" style="background:var(--c-ice-bg)" data-a="escape">${ic('umbrella')}逃離現實 3 分鐘</button>
  ${st.pinEnabled ? `<button class="btn ghost block mt2" data-a="lockSanctuary">${ic('lock')}重新上鎖</button>` : ''}`;
}};
PAGES.moodHistory = {title:'情緒紀錄', icon:'leaf', tb:'var(--c-leaf-bg)', tc:'var(--c-leaf-ink)', render:() => `<div class="list">${[...S.moodLogs].sort((a, b) => b.at.localeCompare(a.at)).map(m => { const mm = MOODS.find(x => x[0] === m.state); const stk = STICKERS.find(s => s[0] === m.weather); return `<button class="li" data-a="crud" data-s="mood" data-id="${m.id}"><span class="ico" style="--ib:${mm ? mm[2] : 'var(--c-line)'};--ic:var(--c-ink)">${ic(mm ? mm[1] : (stk ? stk[0] : 'leaf'))}</span><span class="grow"><span class="t" style="display:block">${esc(m.state || '天氣貼紙')} ${stk ? '· ' + stk[1] : ''}</span><span class="s tnum">${esc(m.date)}</span>${m.note ? `<span class="s wrap" style="display:block">${esc(m.note)}</span>` : ''}</span></button>`; }).join('') || `<div class="empty">${ic('leaf')}還沒有紀錄。</div>`}</div>
  <button class="add-tile" data-a="crud" data-s="mood">${ic('plus')}補一筆紀錄</button>`};
A.pin = el => {
  const k = el.dataset.k;
  if (k === '⌫') UI.pinBuf = UI.pinBuf.slice(0, -1); else if (UI.pinBuf.length < 4) UI.pinBuf += k;
  sfx('tap');
  if (UI.pinBuf.length === 4){
    if (UI.pinBuf === S.settings.pin){ UI.pinOk = true; UI.pinBuf = ''; sfx('xylo'); render(); return; }
    UI.pinBuf = ''; render(); const d = $('#pinDots'); if (d) d.classList.add('err'); toast('密碼不太對，慢慢來。'); return;
  }
  $$('#pinDots i').forEach((x, i) => x.classList.toggle('on', i < UI.pinBuf.length));
};
A.lockSanctuary = () => { UI.pinOk = false; back(); };
IN.batSlide = el => { S.profile.socialBattery = +el.value; el.style.setProperty('--p', el.value + '%'); };
CH.batSave = () => { commit(); };
IN.genderSlide = el => { S.profile.genderSpectrum = +el.value; const o = S.realityOverrides.find(x => x.kind === 'spectrum'); if (o) o.currentValue = +el.value; };
CH.genderSave = () => { commit(); };
A.bodyPeace = () => { let n; do { n = pick(BODY_PEACE); } while (n === UI.bodyPeace && BODY_PEACE.length > 1); UI.bodyPeace = n; sfx('pop'); render(); };
A.moodLog = el => {
  const today = todayYMD(); let m = [...S.moodLogs].reverse().find(x => x.date === today && x.state);
  if (m) m.state = el.dataset.k; else { m = S.moodLogs.find(x => x.date === today && !x.state); if (m) m.state = el.dataset.k; else S.moodLogs.push({id: uid('md'), date: today, at: nowISO(), state: el.dataset.k, weather:'', note:''}); }
  award(20, 0); commit();
  const tips = {'鬱期':'記下來了。今天只要照顧最基本的就好，Lv.1 清潔也是滿分。', '平穩':'平穩的一天，很珍貴。', '輕躁':'能量多的日子，記得喝水，花錢的念頭先放冷靜箱。', '高張力':'先深呼吸三次。要不要去避難空間待 3 分鐘？'};
  nook({who:'安全屋', text: tips[el.dataset.k], actions: el.dataset.k === '高張力' ? [{label:'去避難空間', fn:openEscape}] : el.dataset.k === '輕躁' && !S.settings.coolingProtect ? [{label:'開啟冷靜鎖', fn:() => { S.settings.coolingProtect = true; commit(); }}] : []});
};
A.careStep = el => { const t = S.selfCareTiers.find(x => x.id === el.dataset.id); const s = t && t.steps.find(x => x.id === el.dataset.sid); if (!s) return; s.done = !s.done; if (s.done) award(10, 0); else sfx('pop'); commit(); };
A.careDone = el => {
  const t = S.selfCareTiers.find(x => x.id === el.dataset.id); if (!t || t.lastDoneDate === todayYMD()) return;
  t.lastDoneDate = todayYMD(); if (t.level === 1) S.stats.lv1Done++;
  award(t.rewardBells, t.level === 1 ? 1 : 0);
  const o = ovById('ro_glow_skin_01'); if (o) o.currentValue = clamp(o.currentValue + 1, o.min, o.max);
  commit(); nook({who:'安全屋', text: t.level === 1 ? '極簡版完成！在這樣的環境下還照顧了自己，真的很了不起。' : '完整洗護完成！整個人被重置了吧。'});
};
SCHEMA.selfCare = {name:'清潔清單', prefix:'sc', icon:'drop', noDelete:true, list:() => S.selfCareTiers,
  fields:() => [{k:'name', label:'名稱', required:true}, {k:'steps', label:'步驟', type:'sublist'}, {k:'rewardBells', label:'完成獎勵鈴錢', type:'number', min:0, step:10}]};
SCHEMA.diary = {name:'日記', prefix:'dy', icon:'book', list:() => S.privateDiary, defaults:() => ({title:'', body:'', mood:'平穩', at: nowISO()}),
  fields:() => [{k:'title', label:'標題', required:true}, {k:'body', label:'內容', type:'textarea', max:20000}, {k:'mood', label:'心情', type:'pick', options:MOODS.map(m => m[0])}, {k:'at', label:'時間', type:'datetime'}]};
SCHEMA.mood = {name:'情緒紀錄', prefix:'md', icon:'leaf', list:() => S.moodLogs, defaults:() => ({date: todayYMD(), at: nowISO(), state:'平穩', weather:'', note:''}),
  fields:() => [{k:'date', label:'日期', type:'date'}, {k:'state', label:'狀態', type:'pick', options:[{v:'', l:'（只有天氣）'}, ...MOODS.map(m => ({v:m[0], l:m[0]}))]}, {k:'weather', label:'天氣貼紙', type:'pick', options:[{v:'', l:'無'}, ...STICKERS.map(s => ({v:s[0], l:s[1]}))]}, {k:'note', label:'筆記', type:'textarea'}]};

/* ---------------- OC inspiration ---------------- */
PAGES.oc = {title:'OC 靈感產生器', icon:'bulb', tb:'#FDE6DD', tc:'#8A3B1E', render:() => {
  const r = UI.ocRoll;
  return `<div class="card note">
    <div class="row between"><span class="b">隨機特徵組合</span><button class="btn sm ghost" data-a="ocPools">${ic('sliders')}編輯詞庫</button></div>
    ${r ? `<div class="oc-roll mt3">
      <div><div class="xs muted">髮型髮色</div><div class="b sm wrap">${esc(r.hair)}</div></div>
      <div><div class="xs muted">種族</div><div class="b sm wrap">${esc(r.species)}</div></div>
      <div style="grid-column:1/-1"><div class="xs muted">反差個性</div><div class="b sm wrap">${esc(r.contrast)}</div></div>
      <div><div class="xs muted">配件</div><div class="b sm wrap">${esc(r.accessory)}</div></div>
      <div><div class="xs muted">場景</div><div class="b sm wrap">${esc(r.scene)}</div></div>
      <div style="grid-column:1/-1"><div class="xs muted">配色</div><div class="row mt2">${r.palette.map(c => `<span class="swatch" style="--sw:${safeColor(c)}"></span><span class="xs tnum">${esc(c)}</span>`).join('')}</div></div></div>
      <p class="xs muted mt3">挑戰：只畫眼睛和${esc(r.accessory)}，3 分鐘就好。</p>` : `<p class="sm muted mt2">按一下骰子，宇宙會丟給你一組角色靈感。</p>`}
    <div class="btn-row mt3"><button class="btn star big" data-a="ocRoll">${ic('sparkle')}骰一組</button>${r ? `<button class="btn primary" data-a="ocSave">${ic('heart')}存成靈感卡</button>` : ''}</div>
  </div>
  <div class="sec"><h2>靈感卡清單</h2><span class="xs faint tnum">${S.ocIdeas.length} 張</span></div>
  ${[...S.ocIdeas].sort((a, b) => (b.fav - a.fav) || String(b.at).localeCompare(String(a.at))).map(o => `<button class="card tight" style="display:block;width:100%;text-align:left;margin-top:10px" data-a="crud" data-s="ocIdea" data-id="${o.id}"><div class="row between"><span class="b wrap grow">${o.fav ? ic('heart').replace('<svg', '<svg style="display:inline;width:14px;height:14px;color:var(--c-sakura-ink);vertical-align:-2px"') + ' ' : ''}${esc(o.title)}</span><span class="row" style="gap:4px">${(o.palette || []).map(c => `<span class="swatch" style="--sw:${safeColor(c)};width:20px;height:20px"></span>`).join('')}</span></div>
    <div class="qmeta">${[o.hair, o.species, o.accessory].filter(Boolean).map(x => `<span class="tag">${esc(x)}</span>`).join('')}</div>${o.contrast ? `<p class="xs muted mt2 wrap">反差：${esc(o.contrast)}</p>` : ''}${o.note ? `<p class="xs mt2 wrap">${esc(o.note)}</p>` : ''}</button>`).join('') || `<div class="empty">${ic('bulb')}還沒有靈感卡。</div>`}
  <button class="add-tile" data-a="crud" data-s="ocIdea">${ic('plus')}手動新增靈感卡</button>`;
}};
A.ocRoll = () => { const P = S.ocTraitPools; const g = k => (P[k] && P[k].length ? pick(P[k]) : '—'); UI.ocRoll = {hair:g('hair'), species:g('species'), contrast:g('contrast'), accessory:g('accessory'), scene:g('scene'), palette:String(g('palette')).split('|').map(s => s.trim()).filter(Boolean)}; sfx('gacha'); render(); };
A.ocSave = () => { const r = UI.ocRoll; if (!r) return; S.ocIdeas.unshift({id: uid('oc'), title:`${r.scene}的${r.species}`, hair:r.hair, species:r.species, contrast:r.contrast, accessory:r.accessory, palette:r.palette, note:'', fav:false, at: nowISO()}); award(30, 0); UI.ocRoll = null; commit(); toast('存進靈感卡了！'); };
A.ocPools = () => { const P = S.ocTraitPools; openForm({title:'OC 詞庫', icon:'sliders', note:'配色格式：#色碼|#色碼，一行一組。', value: P,
  fields:[['hair','髮型髮色'], ['species','種族'], ['contrast','反差個性'], ['accessory','配件'], ['scene','場景'], ['palette','配色組']].map(([k, l]) => ({k, label:l, type:'lines'})),
  onSave:v => { S.ocTraitPools = v; commit(); }}); };
SCHEMA.ocIdea = {name:'OC 靈感卡', prefix:'oc', icon:'bulb', list:() => S.ocIdeas, defaults:() => ({title:'', hair:'', species:'', contrast:'', accessory:'', palette:['#0CC6B8','#FFFFFA'], note:'', fav:false, at: nowISO()}),
  fields:() => [{k:'title', label:'名稱', required:true}, {k:'hair', label:'髮型髮色'}, {k:'species', label:'種族'}, {k:'contrast', label:'反差個性'}, {k:'accessory', label:'配件'}, {k:'palette', label:'配色（一行一個色碼）', type:'lines'}, {k:'note', label:'設定筆記', type:'textarea'}, {k:'fav', label:'收藏', type:'toggle'}],
  validate:v => { v.palette = v.palette.map(safeColor); return ''; }};

/* ---------------- Crystals ---------------- */
function gemSVG(c){ const col = safeColor(c); return `<svg viewBox="0 0 52 52" aria-hidden="true"><path d="M15 8h22l9 12-20 26L6 20z" fill="${col}" stroke="var(--c-ink)" stroke-width="2.5" stroke-linejoin="round"/><path d="M6 20h40M20 8l-4 12 10 26 10-26-4-12" fill="none" stroke="var(--c-ink)" stroke-width="2" stroke-linejoin="round" opacity=".55"/><path d="M14 16l3-5" stroke="#fff" stroke-width="3" stroke-linecap="round" opacity=".8"/></svg>`; }
PAGES.crystals = {title:'水晶收藏櫃', icon:'gem', tb:'#EEE9FB', tc:'#4A3A8A', render:() => `
  <div class="card indigo tight"><div class="row"><div class="grow"><div class="b">${S.crystals.length} 顆水晶</div><div class="xs muted">每一顆都對應一個你正在顯化的領域。</div></div><div class="row" style="gap:3px">${S.crystals.slice(0, 6).map(c => `<span class="swatch" style="--sw:${safeColor(c.color)};width:18px;height:18px;border-radius:6px"></span>`).join('')}</div></div></div>
  <div class="gem-grid mt3">${S.crystals.map(c => { const d = domainById(c.linkedDomainId); return `<button class="gem" style="--gc:${safeColor(c.color)}" data-a="crud" data-s="crystal" data-id="${c.id}">${gemSVG(c.color)}<span class="b">${esc(c.name)}</span><span class="xs wrap">${esc(c.meaning)}</span><span class="xs muted">${esc(c.size)}${d ? ' · ' + esc(d.name.slice(0, 6)) : ''}</span></button>`; }).join('')}
  <button class="gem" style="--gc:var(--c-line-2);align-items:center;justify-content:center;border-style:dashed;min-height:150px" data-a="crud" data-s="crystal">${ic('plus','addp')}<span class="sm b">新水晶</span></button></div>`};
SCHEMA.crystal = {name:'水晶', prefix:'cr', icon:'gem', list:() => S.crystals, defaults:() => ({name:'', color:'#B8A7E8', meaning:'', linkedDomainId:'', size:'', note:'', acquiredAt: todayYMD()}),
  fields:() => [{k:'name', label:'名稱', required:true}, {k:'color', label:'色塊', type:'color'}, {k:'meaning', label:'能量對應'}, {k:'linkedDomainId', label:'連結顯化領域', type:'select', options:() => [{v:'', l:'（無）'}, ...S.realityDomains.map(d => ({v:d.id, l:d.name}))]}, {k:'size', label:'形狀／大小'}, {k:'acquiredAt', label:'入手日', type:'date'}, {k:'note', label:'筆記', type:'textarea'}]};

/* ---------------- Passport ---------------- */
PAGES.passport = {title:'成就印章護照', icon:'stamp', tb:'var(--c-wood-bg)', tc:'var(--c-wood-ink)', render:() => {
  S.meta.unseenStamps = 0; save();
  const got = S.achievements.filter(a => a.unlockedAt).length;
  return `<div class="card wood"><div class="row"><span class="ava" style="--ava:${safeColor(S.profile.avatarColor)};width:56px;height:56px;border-radius:18px">${avatarHTML()}</span><div class="grow"><div class="eyebrow">Passport</div><div class="h1">${esc(S.profile.nickname)}</div><div class="xs muted tnum">已蓋章 ${got}/${S.achievements.length}</div></div></div>
    <div class="bar mt3" style="--bc:var(--c-wood)"><i style="width:${got / Math.max(1, S.achievements.length) * 100}%"></i></div></div>
  <div class="row between mt3"><span class="xs muted">${UI.passEdit ? '編輯模式：點印章修改' : '點未解鎖的手動印章，可以親自蓋上'}</span><button class="chip ${UI.passEdit ? 'on' : ''}" data-a="passEdit">${ic('edit')}管理</button></div>
  <div class="stamp-grid mt3">${S.achievements.map(a => `<button class="stampx ${a.unlockedAt ? 'on' : ''}" style="--sc:${safeColor(a.color)}" data-a="${UI.passEdit ? 'crud' : 'stampTap'}" data-s="achievement" data-id="${a.id}"><span class="sc">${ic(a.icon in ICONS ? a.icon : 'star')}</span><span class="wrap">${esc(a.title)}</span><span class="xs faint wrap" style="font-weight:500">${a.unlockedAt ? esc(fmtDT(a.unlockedAt)) : esc(a.desc)}</span></button>`).join('')}</div>
  <button class="add-tile" data-a="crud" data-s="achievement">${ic('plus')}新增自訂印章</button>`;
}};
A.passEdit = () => { UI.passEdit = !UI.passEdit; render(); };
A.stampTap = el => {
  const a = S.achievements.find(x => x.id === el.dataset.id); if (!a) return;
  if (a.unlockedAt) return toast(`「${a.title}」蓋章於 ${fmtDT(a.unlockedAt)}。`);
  if (a.rule) return toast(`條件：${a.desc}。正在前往的路上。`);
  confirmSoft(`在現實中完成「${a.title}」了嗎？`, '蓋章！', () => { a.unlockedAt = nowISO(); sfx('stamp'); award(200, 2); commit(); }, {cls:'leaf'});
};
SCHEMA.achievement = {name:'印章', prefix:'ach', icon:'stamp', list:() => S.achievements, defaults:() => ({title:'', desc:'', icon:'star', color:'#C48D3F', rule:null, unlockedAt:''}),
  note:'自訂印章為手動蓋章；內建印章的自動條件會保留。',
  fields:() => [{k:'title', label:'印章名稱', required:true}, {k:'desc', label:'說明'}, {k:'icon', label:'圖示', type:'pick', options:['star','heart','home','hotel','gem','brush','paw','sun','moon','gift','flag','leaf'].map(i => ({v:i, l:i}))}, {k:'color', label:'印泥顏色', type:'color'}]};

/* ---------------- Settings & backup ---------------- */
PAGES.settings = {title:'備份與設定', icon:'sliders', tb:'var(--c-line)', tc:'var(--c-ink)', render:() => {
  const st = S.settings, p = S.profile;
  const tokens = ['--c-paper','--c-surface','--c-note','--c-mint-bg','--c-mint','--c-leaf','--c-sprout','--c-ice','--c-wood','--c-sakura','--c-star','--c-indigo','--c-ink','--c-ink-2','--c-line','--c-mint-ink'];
  const cs = getComputedStyle(document.documentElement);
  return `<div class="card"><div class="row"><span class="ava" style="--ava:${safeColor(p.avatarColor)};width:56px;height:56px;border-radius:18px">${avatarHTML()}</span><div class="grow"><div class="b lg">${esc(p.nickname)}</div><div class="xs muted">頭像只存在這台裝置</div></div><button class="btn sm soft" data-a="editProfile">${ic('edit')}編輯</button></div></div>
  <div class="sec"><h2>護眼顯示</h2></div>
  <div class="theme-cards">${[['morning','晨光 Nook','#FFFFFA','#0CC6B8','#F8F4C7'], ['dusk','柔和暮色','#23212C','#3CCFC3','#3A3628'], ['calm','低刺激低動態','#FBFAF5','#7CC3BC','#F6F3DD']].map(([k, l, a, b, c]) => `<button class="theme-card ${st.theme === k ? 'on' : ''}" data-a="theme" data-k="${k}"><span class="pv" style="background:${a};border:1.5px solid var(--c-line-2)"><i style="height:60%;background:${b}"></i><i style="height:90%;background:${c}"></i><i style="height:40%;background:${b};opacity:.5"></i></span>${l}</button>`).join('')}</div>
  <p class="xs muted mt2">低刺激模式會關閉動畫、降低飽和度，並把點擊熱區放大到 48px。</p>
  <div class="card tight mt3"><div class="toggle-row"><span class="b sm">字級</span><div class="chips">${[['m','標準'], ['l','大'], ['xl','特大']].map(([k, l]) => `<button class="chip ${(st.fontScale || 'm') === k ? 'on' : ''}" data-a="fontScale" data-k="${k}">${l}</button>`).join('')}</div></div></div>
  <div class="sec"><h2>聲音</h2></div>
  <div class="card tight"><div class="toggle-row"><span class="b sm">音效（木琴、水滴、和弦）</span><label class="switch"><input type="checkbox" data-ch="soundToggle" ${st.sound ? 'checked' : ''} aria-label="音效"><i></i></label></div>
    <div class="toggle-row"><span class="b sm">避難空間白噪音</span><div class="chips">${[['rain','輕雨'], ['wind','微風'], ['stream','小溪'], ['forest','森林'], ['fire','暖爐'], ['brown','深沉'], ['off','關']].map(([k, l]) => `<button class="chip ${st.ambient === k ? 'on' : ''}" data-a="setAmbient" data-k="${k}">${l}</button>`).join('')}</div></div>
    <button class="btn sm soft mt2" data-a="previewAmbient">${ic(AU.ambKind ? 'stop' : 'play')}${AU.ambKind ? '停止試聽' : '試聽白噪音'}</button></div>
  <div class="sec"><h2>財務保護</h2></div>
  <div class="card tight"><div class="toggle-row"><span class="b sm">躁期冷靜鎖</span><label class="switch"><input type="checkbox" data-ch="coolToggle" ${st.coolingProtect ? 'checked' : ''} aria-label="冷靜鎖"><i></i></label></div>
    <div class="toggle-row"><span class="sm">每週獎勵預算</span><b class="tnum">${st.rewardBudgetWeekTWD ? money(st.rewardBudgetWeekTWD) : '不限制'}</b></div>
    <div class="toggle-row"><span class="sm">每週支出警戒線</span><b class="tnum">${money(st.weeklySpendLimitTWD)}</b></div><button class="btn sm soft" data-a="editLimit">${ic('sliders')}調整</button></div>
  <div class="sec"><h2>安全屋隱私鎖</h2></div>
  <div class="card tight"><div class="toggle-row"><div><div class="b sm">4 位數 PIN 碼</div><div class="xs muted">${st.pin === '0000' ? '目前是示範密碼 0000' : '已設定自訂密碼'}</div></div><label class="switch"><input type="checkbox" data-ch="pinToggle" ${st.pinEnabled ? 'checked' : ''} aria-label="PIN 鎖"><i></i></label></div>
    <button class="btn sm soft mt2" data-a="setPin">${ic('lock')}設定 PIN 碼</button></div>
  <div class="sec"><h2>冒險與經濟</h2></div>
  <div class="list"><button class="li" data-a="openApp" data-p="genesis"><span class="ico">${ic('sliders')}</span><span class="grow"><span class="t">創世調校</span><span class="s">掉落倍率、機率、賽季 EXP、寶箱獎池</span></span>${ic('chev')}</button>
  <button class="li" data-a="openApp" data-p="titles"><span class="ico">${ic('tag')}</span><span class="grow"><span class="t">稱號機</span><span class="s">前綴＋後綴＋副職業，天氣與 Buff</span></span>${ic('chev')}</button>
  <button class="li" data-a="openApp" data-p="stamps"><span class="ico">${ic('stamp')}</span><span class="grow"><span class="t">永久集章</span><span class="s">累計登入與里程碑</span></span>${ic('chev')}</button></div>
  ${notifySection()}
  ${backupSection()}
  <div class="sec"><h2>Design Tokens</h2><span class="xs faint">Stage 2 對照用</span></div>
  <div class="card tight"><div class="token-grid">${tokens.map(t => `<span class="token"><i style="--tk:var(${t})"></i><span class="col" style="gap:0;min-width:0"><code>${t}</code><code class="faint">${esc(cs.getPropertyValue(t).trim())}</code></span></span>`).join('')}</div></div>
  <p class="xs faint center mt4">Lifa OS v${APP_VERSION} · 假設法則個人生活管理與現實覆寫系統 · 存檔格式 v${SCHEMA_VERSION}</p>`;
}};
A.fontScale = el => { S.settings.fontScale = el.dataset.k; sfx('xylo'); commit(); };
A.theme = el => { S.settings.theme = el.dataset.k; sfx('xylo'); commit(); };
CH.soundToggle = el => { S.settings.sound = el.checked; if (!el.checked) stopAmbient(); commit(); if (el.checked) sfx('xylo'); };
A.setAmbient = el => { S.settings.ambient = el.dataset.k; if (AU.ambKind) startAmbient(el.dataset.k); commit(); };
A.previewAmbient = () => { if (AU.ambKind) stopAmbient(); else startAmbient(S.settings.ambient === 'off' ? 'rain' : S.settings.ambient); render(); };
CH.pinToggle = el => { S.settings.pinEnabled = el.checked; UI.pinOk = false; commit(); toast(el.checked ? `安全屋上鎖了${S.settings.pin === '0000' ? '，示範密碼是 0000，可以到「設定 PIN 碼」改掉。' : '。'}` : '安全屋解除上鎖。'); };
A.setPin = () => openForm({title:'設定 PIN 碼', icon:'lock', fields:[{k:'pin', label:'新的 4 位數字', ph:'例如 2580'}, {k:'pin2', label:'再輸入一次'}], value:{},
  onSave:v => { if (!/^\d{4}$/.test(v.pin)){ toast('要剛好 4 個數字喔。'); return false; } if (v.pin !== v.pin2){ toast('兩次輸入不一樣，再試一次。'); return false; } S.settings.pin = v.pin; S.settings.pinEnabled = true; UI.pinOk = false; commit(); toast('PIN 碼設定好了。'); }});
A.editProfile = () => openForm({title:'個人資料', icon:'person', value:{nickname: S.profile.nickname, avatar: S.profile.avatar, avatarColor: S.profile.avatarColor},
  fields:[{k:'avatar', label:'頭像', type:'image'}, {k:'nickname', label:'暱稱', required:true, max:20}, {k:'avatarColor', label:'頭像底色', type:'color'}],
  onSave:v => { Object.assign(S.profile, v); commit(); }});
/* ---------------- 存檔與備份 ---------------- */
const fmtSize = n => n >= 1048576 ? (n / 1048576).toFixed(1) + ' MB' : Math.max(1, Math.round(n / 1024)) + ' KB';
const safetyNote = () => PERSIST.backend ? '目前的資料會先自動存成一份快照，之後還能還原。' : '建議先匯出一份備份。';
function snapRow(m){
  const icon = m.reason === 'rescue' ? 'shield' : m.reason === 'daily' ? 'calendar' : 'hourglass';
  return `<div class="li snap-row"><span class="ico">${ic(icon)}</span><span class="grow"><span class="t tnum">${esc(fmtDT(m.at))}</span><span class="s">${esc(SNAP_REASON[m.reason] || m.reason)} · ${fmtSize(m.size)}${m.summary ? ` · ${m.summary.quests} 任務 · ${m.summary.tx} 筆帳` : ''}</span></span>
    <span class="snap-act">${m.summary ? `<button class="btn sm soft" data-a="snapRestore" data-id="${esc(m.id)}">還原</button>` : ''}<button class="btn sm ghost" data-a="snapDownload" data-id="${esc(m.id)}" aria-label="下載這份快照">${ic('download')}</button></span></div>`;
}
function folderCard(){
  const f = PERSIST.folder || folderInfo() || {set:false};
  return `<div class="card tight"><div class="b sm">手機備份資料夾</div><div class="xs muted">每天自動放一份備份進去，保留最近 ${FOLDER_KEEP} 天。這個資料夾在解除安裝 App 之後也還在。</div>
    ${f.set ? `<p class="sm mt2 row" style="gap:6px">${ic('folder')}<b>${esc(f.name || '已選擇的資料夾')}</b></p>
      <p class="xs ${f.err ? '' : 'faint'} tnum">${S.meta.folderBackupAt ? '上次備份 ' + esc(fmtDT(S.meta.folderBackupAt)) : '尚未備份'}${f.err ? ' · 上次寫入失敗，請重新選擇資料夾' : ''}</p>
      <div class="btn-row mt2"><button class="btn sm primary" data-a="folderNow">${ic('download')}立即備份</button><button class="btn sm soft" data-a="folderPick">更換</button><button class="btn sm ghost" data-a="folderClear">停用</button></div>`
    : `<button class="btn sm primary mt2" data-a="folderPick">${ic('folder')}選擇備份資料夾</button>`}</div>`;
}
function backupSection(){
  const used = lsUsage(), pct = Math.min(100, Math.round(used / LS_BUDGET * 100));
  const locked = PERSIST.lock && PERSIST.boot.rescueRaw != null;
  const snaps = PERSIST.metas;
  return `<div class="sec"><h2>存檔與備份</h2></div>
  ${locked ? `<div class="card tight warn-card"><div class="b sm">${ic('lock')} 存檔目前上鎖中</div><p class="xs muted mt2">上次的存檔讀不出來。原檔還留著、沒有被覆蓋；解鎖之前，新的變動不會寫入。</p>
    <div class="btn-row mt2"><button class="btn sm primary" data-a="rescueDownload">${ic('download')}下載原始檔案</button><button class="btn sm ghost" data-a="rescueUnlock">${ic('unlock')}解鎖並從示範資料開始</button></div></div>` : ''}
  <div class="card tight"><div class="toggle-row"><span class="b sm">存檔大小</span><b class="tnum">${fmtSize(used * 2)}</b></div>
    <div class="bar thin" style="--bc:${pct >= 80 ? 'var(--c-sakura)' : 'var(--c-mint)'}"><i style="width:${Math.max(2, pct)}%"></i></div>
    <p class="xs muted mt2">約佔保守上限（5 MB）的 ${pct}%。圖片最佔空間，超過 80% 時會提醒你。</p>
    <p class="xs faint tnum">上次儲存 ${esc(fmtDT(S.meta.updatedAt))} · 存檔格式 v${esc(S.meta.schemaVersion)}</p></div>
  <div class="card tight"><div class="b sm">自動快照</div><div class="xs muted">每天第一次打開時存一份，保留 7 天；匯入、還原、重設、升級之前也會各存一份。</div>
    ${!PERSIST.ready ? '<p class="xs muted mt2">快照讀取中……</p>' : !PERSIST.backend ? '<p class="xs muted mt2">這個瀏覽器不支援自動快照，請定期手動匯出 JSON。</p>'
      : snaps.length ? `<div class="list mt2">${snaps.map(snapRow).join('')}</div>` : '<p class="xs muted mt2">還沒有快照。</p>'}
    ${PERSIST.backend ? `<button class="btn sm soft mt2" data-a="snapNow">${ic('plus')}立即存一份快照</button>` : ''}</div>
  ${folderOK() ? folderCard() : ''}
  <div class="card tight"><div class="b sm">匯出與匯入</div><p class="xs muted">匯出的 JSON 可以在換手機、或之後改用原生版 App 時直接匯入。</p>
    <div class="btn-row mt3"><button class="btn primary" data-a="exportJSON">${ic('download')}匯出 JSON</button><button class="btn" data-a="copyJSON">${ic('copy')}複製</button></div>
    <div class="btn-row mt2"><span class="btn filebtn">${ic('upload')}匯入 JSON<input type="file" accept="application/json,.json" data-ch="importJSON" aria-label="匯入備份檔"></span><button class="btn" data-a="exportShare">${ic('eye')}分享用匯出</button></div>
    <p class="xs muted mt2">「分享用匯出」只留下任務、商城、扭蛋、規則這些模板，日記、心情、帳本、對話等私人紀錄都會拿掉。</p></div>
  <div class="card tight"><div class="b sm">重新開始</div>
    <div class="btn-row mt2"><button class="btn soft" data-a="clearRecords">${ic('leaf')}清空紀錄重新開始</button><button class="btn ghost" data-a="resetDemo">${ic('refresh')}重設示範資料</button></div>
    <p class="xs muted mt2">清空紀錄會保留你的任務與商城模板；重設示範資料會回到最初的示範內容。兩者都會先自動存一份快照。</p></div>
  <div class="sec"><h2>新手與說明</h2></div>
  <div class="card tight"><div class="btn-row"><button class="btn soft" data-a="guideRestart">${ic('compass')}重新開始島嶼導覽</button><button class="btn ghost" data-a="hintsReset">${ic('bulb')}重新顯示 App 說明</button></div></div>`;
}
A.exportJSON = () => { downloadText(stampName('lifa-os-backup'), JSON.stringify(S, null, 2)); if (!window.LifaAndroid) toast('備份檔下載好了。'); };
A.snapNow = async () => { toast(await snapshot('manual') ? '快照存好了。' : '這次沒有存成功。'); render(); };
A.snapRestore = el => {
  const m = PERSIST.metas.find(x => x.id === el.dataset.id); if (!m) return;
  confirmSoft(`要還原到 ${fmtDT(m.at)} 的快照嗎？目前的資料會先自動存成一份快照，隨時能換回來。`, '還原', () => restoreSnap(m.id));
};
A.snapDownload = async el => {
  const m = PERSIST.metas.find(x => x.id === el.dataset.id); if (!m) return;
  let t = null; try { t = await PERSIST.backend.get(m.id); } catch (e) {}
  if (!t){ toast('這份快照讀不到。'); return; }
  downloadText(stampName(m.reason === 'rescue' ? 'lifa-os-rescue' : 'lifa-os-snapshot', new Date(m.at)), t);
  if (!window.LifaAndroid) toast('快照下載好了。');
};
A.folderPick = () => LifaAndroid.pickFolder();
A.folderNow = () => { toast(folderAutoBackup(true) ? '已備份到資料夾。' : '寫入失敗，請重新選擇資料夾。'); render(); };
A.folderClear = () => confirmSoft('停用後不會再自動備份到資料夾，已經放進去的檔案不會被刪除。', '停用', () => { LifaAndroid.folderClear(); PERSIST.folder = null; render(); toast('已停用資料夾備份。'); });
A.rescueDownload = () => downloadText(stampName('lifa-os-rescue'), PERSIST.boot.rescueRaw || '');
A.rescueUnlock = () => confirmUnlockRescue();
A.copyJSON = async () => { try { await navigator.clipboard.writeText(JSON.stringify(S)); toast('JSON 已複製到剪貼簿。'); } catch (e) { toast('這個環境不能直接複製，請改用匯出 JSON。'); } };
CH.importJSON = el => {
  const f = el.files[0]; if (!f) return;
  const r = new FileReader(); r.onload = () => {
    try { const data = JSON.parse(r.result); if (!data || typeof data !== 'object' || !data.profile || !Array.isArray(data.quests)) throw new Error('shape');
      confirmSoft(`匯入會取代目前裝置上的資料。${safetyNote()}`, '匯入', () => importState(data).then(() => toast(PERSIST.boot.newer ? '匯入完成。這份備份來自較新的版本，建議更新 App。' : '匯入完成，歡迎回來。')));
    } catch (e) { toast('這個檔案看起來不是 Lifa OS 的備份檔。'); }
    el.value = '';
  }; r.readAsText(f);
};
A.resetDemo = () => confirmSoft(`會把所有資料換成示範內容。${safetyNote()}`, '重設', () => resetState().then(() => toast('已恢復示範資料。')));
