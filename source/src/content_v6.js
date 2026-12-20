/* =====================================================================
   v6 內容包：素材、道具、技能被動、主線鏈、任務、商城、扭蛋、轉盤、配方、遠征、奇遇、Boss、委託、
   印章、稱號、NPC 與條件信件、肯定語、籤詩、小阿爾克那、OC 特質、行事曆範本、毛孩
   新安裝直接帶入；舊存檔由 persist.js 的遷移按 id 補上一次（刪掉不會再長回來，你改過的不會被蓋掉）
   守則：沒有酒精；避開內臟、腥味重肉類、茄子、苦瓜、豆類（含味噌、豆花、豆漿、花生）、青椒甜椒、芋頭、榴槤、燕麥、皮蛋；
   主題永遠免費、不上架；文案不帶罪惡感。
   ===================================================================== */
const CATN = {art:'畫畫', commission:'接案', write:'寫作', english:'學習', study:'學習', manifest:'顯化', shift:'穿梭', tarot:'塔羅', crystal:'水晶',
  care:'自我照顧', body:'身體', mind:'身心', dream:'睡眠', money:'財務', pets:'毛孩', home:'環境', social:'社交'};
const CONTENT_V6 = (() => {
  const since = new Date().toISOString().slice(0, 10);
  const TIER_FIT = {low:['low', 'steady', 'surge'], daily:['steady', 'surge'], weekly:['steady', 'surge'], main:['steady', 'surge'], monthly:['steady', 'surge'], seasonal:['steady', 'surge'], yearly:['steady', 'surge']};
  let stn = 0;
  const q = (id, title, tier, tags, o = {}) => Object.assign({
    id, title, tier, tags, category: CATN[tags[0]] || '生活', status:'todo', subtasks:[], note:'', energyFit: TIER_FIT[tier], doneAt:'', linkedOverrideId:'',
    rewardBells:{low:70, daily:120, weekly:250, main:1500, monthly:400, seasonal:600, yearly:2500}[tier], rewardTickets:{main:3, seasonal:1, yearly:5, monthly:1}[tier] || 0,
    durationMin:{low:2, daily:15, weekly:40, main:0, monthly:0, seasonal:30, yearly:0}[tier], skillId:'', dropFragmentId:'', dropQty:1, rolling:false, target:1, progress:0, carried:0,
    moon:'any', season:'', since, doneCount:0}, o, o.subs ? {subtasks: o.subs.map(t => (typeof t === 'string' ? {id:'st6_' + (++stn), text:t, done:false} : {id:'st6_' + (++stn), done:false, ...t}))} : {});

  /* ---------- 素材（8 種新素材，任務依標籤掉落） ---------- */
  const fragments = [
    {id:'fr_ink', name:'夜墨水', icon:'drop', color:'#5B6BC0', count:2, desc:'畫畫類任務會掉。深藍色，聞起來像下過雨的夜。'},
    {id:'fr_coin', name:'金幣花', icon:'bells', color:'#E3B52E', count:1, desc:'記帳、存錢、接案會掉。花瓣是一枚枚小金幣。'},
    {id:'fr_page', name:'舊書頁', icon:'book', color:'#C9A47A', count:2, desc:'英文、學習、寫作會掉。上面有看不懂但很溫柔的字。'},
    {id:'fr_moss', name:'苔絨球', icon:'leaf', color:'#7CB86A', count:1, desc:'毛孩照護與家園整理會掉。軟軟的，毛孩很喜歡。'},
    {id:'fr_mint', name:'薄荷葉', icon:'leaf', color:'#3FBFB0', count:1, desc:'照顧身體、心情的任務會掉。一片就清爽。'},
    {id:'fr_moon', name:'月光露', icon:'moon', color:'#9C8CE8', count:1, desc:'塔羅、水晶、月相會掉。要在夜裡收集。'},
    {id:'fr_shell', name:'夢貝殼', icon:'sparkle', color:'#F2A3BE', count:0, desc:'睡眠、夢境、Shifting 會掉。貼在耳邊能聽見夢。'},
    {id:'fr_thread', name:'心意絲線', icon:'heart', color:'#F48C7F', count:0, desc:'社交與邊界練習會掉。把關係縫得剛剛好。'}
  ];

  /* ---------- 道具（合成、扭蛋、寶箱都拿得到；在「道具袋」使用） ---------- */
  const items = [
    {id:'it_tea', name:'安神花草茶', icon:'cup', color:'#8FD66B', fx:'bossWeak', v:50, hours:24, desc:'24 小時內，用弱點打 Boss 的傷害 +50%。'},
    {id:'it_mint', name:'專注薄荷糖', icon:'leaf', color:'#3FBFB0', fx:'focusDmg', v:50, hours:12, desc:'12 小時內，番茄鐘與起步鐘對 Boss 的傷害 +50%。'},
    {id:'it_pack', name:'輕便遠行背包', icon:'compass', color:'#4FB6E8', fx:'expSpeed', v:30, uses:1, desc:'下一趟遠征的時間縮短 30%。'},
    {id:'it_cookie', name:'幸運餅乾', icon:'star', color:'#E0A048', fx:'drop', v:25, uses:5, desc:'接下來 5 個任務，掉素材的機率 +25%。'},
    {id:'it_lantern', name:'奇遇小燈籠', icon:'bulb', color:'#FFB84D', fx:'fateDouble', uses:1, desc:'下一次完成奇遇，鈴錢翻倍。'},
    {id:'it_incense', name:'共鳴線香', icon:'sparkle', color:'#A58BE8', fx:'resonance', desc:'自己挑今天的共鳴類別（會取代今天原本的共鳴）。'},
    {id:'it_soup', name:'暖暖湯', icon:'cup', color:'#F48C7F', fx:'rested', v:60, desc:'喝下去，休息存摺立刻多 60 點（之後的賽季 EXP 會加倍）。'},
    {id:'it_key', name:'寶箱備用鑰匙', icon:'chest', color:'#C98A3F', fx:'chest4', uses:1, desc:'下一次每日寶箱多一個選項。'},
    {id:'it_quill', name:'靈感羽毛筆', icon:'feather', color:'#FDC0C7', fx:'skillUp', uses:3, desc:'接下來 3 個任務，技能經驗 ×2。'},
    {id:'it_giftbag', name:'伴手禮袋', icon:'gift', color:'#F28FB0', fx:'expLoot', v:2, uses:1, desc:'下一趟遠征多帶回 2 份素材。'},
    {id:'it_treat', name:'毛孩點心罐', icon:'paw', color:'#77C35B', fx:'affinity', v:5, npc:'np_pets', desc:'毛孩守護隊好感 +5。牠們會記得的。'},
    {id:'it_purse', name:'小金幣袋', icon:'bells', color:'#E3B52E', fx:'bells', v:300, desc:'打開就是 300 鈴錢。'}
  ];

  /* ---------- 技能：舊 8 項補上標籤與被動，另外新增 6 項 ---------- */
  const P = (lv, name, fx, v, text, o = {}) => ({lv, name, fx, v, text, ...o});
  const skillPatch = {
    sk_art:{tags:['art', 'commission'], perks:[P(3, '穩定筆觸', 'bellsTag', 10, '畫畫類任務 +10% 鈴錢。', {tag:'art'}), P(5, '墨水收集者', 'dropTag', 15, '畫畫類任務掉「夜墨水」的機率 +15%。', {tag:'art'}), P(8, '靈感連擊', 'expTag', 20, '畫畫類任務的技能經驗 +20%。', {tag:'art'}), P(10, '工作室之光', 'chest4', 1, '每日寶箱永遠多一個選項。', {reward:{type:'title', partKind:'suffix', text:'畫室之主'}})]},
    sk_manifest:{tags:['manifest'], perks:[P(3, '已經是真的', 'bellsTag', 10, '顯化類任務 +10% 鈴錢。', {tag:'manifest'}), P(5, '共振放大', 'resonanceUp', 20, '今日共鳴的技能加成再 +20%。'), P(8, '願望寄出', 'pity', 2, '所有扭蛋機的保底提前 2 抽。'), P(10, '4D 定錨', 'expTag', 25, '顯化類任務的技能經驗 +25%。', {tag:'manifest', reward:{type:'seals', amount:2}})]},
    sk_shift:{tags:['shift'], perks:[P(3, '輕裝旅人', 'expSpeed', 15, '遠征時間 −15%。'), P(5, '夢境口袋', 'expLoot', 1, '每趟遠征多帶回 1 份素材。'), P(8, '穿梭熟手', 'expTag', 20, '穿梭類任務的技能經驗 +20%。', {tag:'shift'}), P(10, '雙重現實', 'expSpeed', 15, '遠征時間再 −15%。', {reward:{type:'title', partKind:'prefix', text:'跨越時間線的'}})]},
    sk_witch:{tags:['tarot'], perks:[P(3, '牌感', 'freePull', 1, '宇宙暗示機每天多 1 次免費。'), P(5, '月下儀式', 'dropTag', 15, '塔羅類任務掉「月光露」的機率 +15%。', {tag:'tarot'}), P(8, '命運之輪', 'fateBells', 30, '奇遇的鈴錢 +30%。'), P(10, '大祭司', 'pity', 1, '所有扭蛋機的保底再提前 1 抽。', {reward:{type:'title', partKind:'suffix', text:'星辰占卜師'}})]},
    sk_lang:{tags:['english', 'study'], perks:[P(3, '單字口袋', 'dropTag', 15, '英文類任務掉「舊書頁」的機率 +15%。', {tag:'english'}), P(5, '閱讀節奏', 'bellsTag', 10, '英文類任務 +10% 鈴錢。', {tag:'english'}), P(8, '翻譯魔法', 'expTag', 20, '學習類任務的技能經驗 +20%。', {tag:'study'}), P(10, '雙語旅人', 'expLoot', 1, '每趟遠征多帶回 1 份素材。', {reward:{type:'title', partKind:'prefix', text:'雙語的'}})]},
    sk_heal:{tags:['care', 'mind'], perks:[P(3, '溫柔自理', 'bellsTag', 15, '自我照顧類任務 +15% 鈴錢。', {tag:'care'}), P(5, '存摺加厚', 'restedMax', 60, '休息存摺上限 +60。'), P(8, '慢慢來', 'expTag', 25, '心情類任務的技能經驗 +25%。', {tag:'mind'}), P(10, '被好好接住', 'bellsTag', 20, '心情類任務 +20% 鈴錢。', {tag:'mind', reward:{type:'seals', amount:1}})]},
    sk_caravan:{tags:['money', 'commission'], perks:[P(3, '帳本清晰', 'insight', 1, '市集的預算條會顯示本週還能兌換多少、冷靜箱最早何時亮。'), P(5, '金幣花圃', 'dropTag', 20, '金錢類任務掉「金幣花」的機率 +20%。', {tag:'money'}), P(8, '委託行情', 'bellsTag', 15, '接案類任務 +15% 鈴錢。', {tag:'commission'}), P(10, '溫柔後盾', 'bellsTag', 15, '金錢類任務 +15% 鈴錢。', {tag:'money', reward:{type:'seals', amount:2}})]},
    sk_beast:{tags:['pets'], perks:[P(3, '毛孩的信任', 'petBonus', 30, '毛孩照護打卡的鈴錢 +30%。'), P(5, '苔絨收集', 'dropTag', 20, '毛孩類任務掉「苔絨球」的機率 +20%。', {tag:'pets'}), P(8, '守護隊長', 'expTag', 20, '毛孩類任務的技能經驗 +20%。', {tag:'pets'}), P(10, '萬獸之友', 'petBonus', 30, '毛孩照護打卡的鈴錢再 +30%。', {reward:{type:'title', partKind:'suffix', text:'毛孩守護神'}})]}
  };
  const skills = [
    {id:'sk_write', name:'文字編織', icon:'feather', color:'#E59BB5', level:1, exp:0, desc:'日記、OC 小傳、世界觀筆記、劇本。把腦中的世界寫下來。', linkedOverrideId:'', perk:'', log:[], tags:['write'],
      perks:[P(3, '句子的溫度', 'bellsTag', 10, '寫作類任務 +10% 鈴錢。', {tag:'write'}), P(5, '書頁收藏', 'dropTag', 15, '寫作類任務掉「舊書頁」的機率 +15%。', {tag:'write'}), P(8, '設定集作者', 'expTag', 20, '寫作類任務的技能經驗 +20%。', {tag:'write'}), P(10, '故事之心', 'pity', 1, '所有扭蛋機的保底再提前 1 抽。', {reward:{type:'title', partKind:'prefix', text:'書寫世界的'}})]},
    {id:'sk_star', name:'觀星與水晶', icon:'gem', color:'#B39CE6', level:1, exp:0, desc:'水晶、月相、星空。讓直覺和石頭一起慢慢發光。', linkedOverrideId:'ro_crystal_01', perk:'', log:[], tags:['crystal'],
      perks:[P(3, '晶簇共鳴', 'resonanceUp', 15, '今日共鳴的技能加成再 +15%。'), P(5, '月光露', 'dropTag', 20, '水晶月相類任務掉「月光露」的機率 +20%。', {tag:'crystal'}), P(8, '星圖', 'freePull', 1, '宇宙暗示機每天再多 1 次免費。'), P(10, '星辰導航', 'expTag', 25, '水晶月相類任務的技能經驗 +25%。', {tag:'crystal', reward:{type:'title', partKind:'suffix', text:'星圖繪師'}})]},
    {id:'sk_home', name:'家園整理', icon:'home', color:'#D9A55A', level:1, exp:0, desc:'桌面、房間、收納、排行程。讓住的地方站在你這邊。', linkedOverrideId:'ro_floor_01', perk:'', log:[], tags:['home'],
      perks:[P(3, '順手收納', 'bellsTag', 15, '家園類任務 +15% 鈴錢。', {tag:'home'}), P(5, '巧手工匠', 'craftRefund', 15, '合成時有 15% 機率退回 1 份素材。'), P(8, '整潔結界', 'bossWeak', 25, '用弱點打 Boss 的傷害 +25%。'), P(10, '理想家園', 'craftRefund', 10, '合成退回素材的機率再 +10%。', {reward:{type:'title', partKind:'prefix', text:'住在理想家園的'}})]},
    {id:'sk_social', name:'社交與邊界', icon:'chat', color:'#F2A3BE', level:1, exp:0, desc:'回訊息、說不、和同頻的人聊天。關係剛剛好就是最好。', linkedOverrideId:'ro_filter_01', perk:'', log:[], tags:['social'],
      perks:[P(3, '溫柔的拒絕', 'bellsTag', 15, '社交類任務 +15% 鈴錢。', {tag:'social'}), P(5, '心意絲線', 'dropTag', 20, '社交類任務掉「心意絲線」的機率 +20%。', {tag:'social'}), P(8, '同頻信號', 'affinity', 50, '和 NPC 的好感度成長 +50%。'), P(10, '安全距離', 'expTag', 25, '社交類任務的技能經驗 +25%。', {tag:'social', reward:{type:'title', partKind:'suffix', text:'溫柔守界人'}})]},
    {id:'sk_body', name:'身體溫養', icon:'leaf', color:'#6CC95A', level:1, exp:0, desc:'伸展、散步、好好吃飯、喝水。身體是陪你最久的夥伴。', linkedOverrideId:'', perk:'', log:[], tags:['body'],
      perks:[P(3, '小小伸展', 'bellsTag', 15, '身體類任務 +15% 鈴錢。', {tag:'body'}), P(5, '薄荷呼吸', 'dropTag', 15, '身體類任務掉「薄荷葉」的機率 +15%。', {tag:'body'}), P(8, '體力回復', 'focusDmg', 25, '專注對 Boss 的傷害 +25%。'), P(10, '活力循環', 'restedMax', 60, '休息存摺上限再 +60。', {reward:{type:'seals', amount:1}})]},
    {id:'sk_dream', name:'夢境導航', icon:'moon', color:'#7F8CE0', level:1, exp:0, desc:'好好睡覺、記夢、睡前儀式、SATS。夜晚也是練習場。', linkedOverrideId:'ro_sats_01', perk:'', log:[], tags:['dream'],
      perks:[P(3, '好眠', 'bellsTag', 15, '睡眠夢境類任務 +15% 鈴錢。', {tag:'dream'}), P(5, '夢貝殼', 'dropTag', 20, '睡眠夢境類任務掉「夢貝殼」的機率 +20%。', {tag:'dream'}), P(8, '清醒夢', 'expSpeed', 10, '遠征時間 −10%。'), P(10, '夢之守門人', 'fateBells', 30, '奇遇的鈴錢再 +30%。', {reward:{type:'title', partKind:'prefix', text:'在夢裡清醒的'}})]}
  ];

  /* ---------- 主線鏈（12 條） ---------- */
  const chains = [
    {id:'ch_art', name:'繪師之路', icon:'brush', color:'#F7A27C', done:'從一張畫到一整本作品集，你的手記得每一條線。', rewards:[{type:'seals', amount:3}, {type:'title', partKind:'suffix', text:'作品集的主人'}]},
    {id:'ch_comm', name:'接案之路', icon:'wallet', color:'#C48D3F', done:'價目表、第一單、穩定排單。你的作品被好好地交到別人手上。', rewards:[{type:'seals', amount:3}, {type:'title', partKind:'suffix', text:'人氣繪師'}]},
    {id:'ch_money', name:'存款之路', icon:'bells', color:'#E3B52E', done:'錢變成了溫柔的後盾。新家的鑰匙，正在慢慢成形。', rewards:[{type:'seals', amount:4}, {type:'item', itemId:'it_purse', amount:2}]},
    {id:'ch_eng', name:'英文之路', icon:'book', color:'#5EB9E8', done:'從單字到小傳，英文變成你的另一支畫筆。', rewards:[{type:'seals', amount:3}, {type:'title', partKind:'prefix', text:'說著第二種語言的'}]},
    {id:'ch_home', name:'家園之路', icon:'home', color:'#D9A55A', done:'房間開始站在你這邊了。', rewards:[{type:'seals', amount:2}, {type:'item', itemId:'it_key', amount:2}]},
    {id:'ch_pets', name:'毛孩之路', icon:'paw', color:'#77C35B', done:'二十個小生命，都被你好好記得。', rewards:[{type:'seals', amount:3}, {type:'item', itemId:'it_treat', amount:3}]},
    {id:'ch_manifest', name:'顯化之路', icon:'wand', color:'#A58BE8', done:'你已經住在那個現實裡了，只是還在慢慢搬家具。', rewards:[{type:'seals', amount:3}, {type:'title', partKind:'suffix', text:'現實改寫者'}]},
    {id:'ch_shift', name:'穿梭之路', icon:'swirl', color:'#6FA3E8', done:'劇本、練習、專屬入睡法。門一直都在，你知道怎麼走。', rewards:[{type:'seals', amount:3}, {type:'item', itemId:'it_pack', amount:2}]},
    {id:'ch_body', name:'身體之路', icon:'leaf', color:'#6CC95A', done:'身體記得你對它的溫柔。', rewards:[{type:'seals', amount:2}, {type:'item', itemId:'it_soup', amount:2}]},
    {id:'ch_write', name:'文字之路', icon:'feather', color:'#E59BB5', done:'一個世界被你寫出來了。', rewards:[{type:'seals', amount:3}, {type:'title', partKind:'suffix', text:'說書人'}]},
    {id:'ch_social', name:'邊界之路', icon:'chat', color:'#F2A3BE', done:'你學會了剛剛好的距離，留給真正同頻的人。', rewards:[{type:'seals', amount:2}, {type:'title', partKind:'prefix', text:'界線清楚又溫柔的'}]},
    {id:'ch_dream', name:'夢境之路', icon:'moon', color:'#7F8CE0', done:'夜晚不再只是結束，也是另一扇門。', rewards:[{type:'seals', amount:2}, {type:'item', itemId:'it_quill', amount:2}]}
  ];
  const M = (chain, step, id, title, tags, o = {}) => q(id, title, 'main', tags, Object.assign({chain, chainStep: step, rewardBells: 1000 + step * 400, rewardTickets: 2 + step}, o));
  const mainQuests = [
    M('ch_art', 1, 'q6_m_art1', '畫完一張自己滿意的完整插畫', ['art'], {subs:['構圖草稿', '線稿', '上色', '收尾與簽名'], dropFragmentId:'fr_ink', dropQty:2}),
    M('ch_art', 2, 'q6_m_art2', '連續 4 週，每週至少畫完一張', ['art'], {after:'q6_m_art1', target:4, note:'不需要連續的 4 週，任何 4 週都算。'}),
    M('ch_art', 3, 'q6_m_art3', '整理一份 12 張的作品集', ['art'], {after:'q6_m_art2', needSkill:'sk_art:5', target:12}),
    M('ch_art', 4, 'q6_m_art4', '把作品集公開展示一次（社群、比賽或投稿都可以）', ['art', 'social'], {after:'q6_m_art3'}),
    M('ch_comm', 1, 'q6_m_cm1', '寫好委託說明與價目表', ['commission', 'write'], {subs:['列出可接的類型', '定好價格與加價項目', '寫委託須知與流程', '做一張價目表圖']}),
    M('ch_comm', 3, 'q6_m_cm3', '累計完成 5 筆委託交稿', ['commission'], {after:'q_main_02', needSkill:'sk_caravan:3', target:5, track:{stat:'commissionsDelivered', per:1}, note:'記帳本裡把委託改成「已交稿」會自動 +1。'}),
    M('ch_money', 1, 'q6_m_mo1', '讓三個帳戶各司其職，記帳一整週', ['money'], {target:7, track:{stat:'txCount', per:1}, note:'記帳本每記一筆就自動 +1，哪怕只是一杯飲料。'}),
    M('ch_money', 3, 'q6_m_mo3', '存到 NT$10,000 新家基金', ['money'], {after:'q_main_01', subs:[{text:'NT$6,000', autoTWD:6000}, {text:'NT$8,000', autoTWD:8000}, {text:'NT$10,000 達成！', autoTWD:10000}], note:'存款到了會自動打勾。'}),
    M('ch_eng', 1, 'q6_m_en1', '累積背完 100 個生活單字', ['english'], {target:10, note:'每背 10 個就 +1。'}),
    M('ch_eng', 3, 'q6_m_en3', '用英文寫一篇 150 字的 OC 小傳', ['english', 'write'], {after:'q_main_03', needSkill:'sk_lang:5'}),
    M('ch_home', 1, 'q6_m_ho1', '把繪圖桌整理成隨時能畫的狀態', ['home', 'art'], {subs:['清空桌面', '線材收成一束', '常用工具放在伸手可及的地方', '留一個放水杯的位置']}),
    M('ch_home', 2, 'q6_m_ho2', '房間分區：睡覺區、畫畫區、毛孩區', ['home'], {after:'q6_m_ho1'}),
    M('ch_home', 3, 'q6_m_ho3', '累計 7 天讓地面保持清爽', ['home'], {after:'q6_m_ho2', target:7}),
    M('ch_pets', 1, 'q6_m_pe1', '幫每一組毛孩建立照護檔案', ['pets'], {note:'在「生活 → 毛孩」新增或整理每一組，寫下名字、數量與小筆記。'}),
    M('ch_pets', 2, 'q6_m_pe2', '累計 14 天完成毛孩照護打卡', ['pets'], {after:'q6_m_pe1', target:14, track:{stat:'petCareDays', per:1}, note:'有打卡的日子會自動 +1。'}),
    M('ch_pets', 3, 'q6_m_pe3', '幫毛孩們做一次完整的健康檢查紀錄', ['pets'], {after:'q6_m_pe2', needSkill:'sk_beast:5', subs:['牙齒', '指甲', '毛況與皮膚', '體重或食量', '寫下需要回診的']}),
    M('ch_manifest', 1, 'q6_m_ma1', '寫好 10 條屬於自己的核心肯定語', ['manifest', 'write'], {target:10, track:{stat:'affCount', per:1}, note:'在肯定語 App 每新增一條就自動 +1。'}),
    M('ch_manifest', 2, 'q6_m_ma2', '累計 21 個晚上睡前做 SATS', ['manifest', 'dream'], {after:'q6_m_ma1', target:21}),
    M('ch_manifest', 3, 'q6_m_ma3', '寫一封「已經實現了」的感謝信給未來的自己', ['manifest', 'write'], {after:'q6_m_ma2', note:'在信箱回覆「4D 未來的自己」也可以。'}),
    M('ch_shift', 1, 'q6_m_sh1', '完成一份完整的 DR 劇本', ['shift', 'write'], {subs:['世界與場景', '我的身分', '重要的人', '房間的細節', '抵達那一刻的感覺']}),
    M('ch_shift', 2, 'q6_m_sh2', '累計 20 次穿梭練習紀錄', ['shift'], {after:'q6_m_sh1', target:20, track:{stat:'practiceLogs', per:1}, note:'Shifting 或念力記一筆就會自動 +1。'}),
    M('ch_shift', 3, 'q6_m_sh3', '設計一套自己的專屬入睡法', ['shift', 'dream'], {after:'q6_m_sh2', needSkill:'sk_shift:5'}),
    M('ch_body', 1, 'q6_m_bo1', '找出 3 個自己喜歡的伸展動作', ['body'], {target:3}),
    M('ch_body', 2, 'q6_m_bo2', '一個月內累計散步 15 次', ['body'], {after:'q6_m_bo1', target:15}),
    M('ch_body', 3, 'q6_m_bo3', '連續一週固定喝水與吃飯的節奏', ['body', 'care'], {after:'q6_m_bo2', target:7}),
    M('ch_write', 1, 'q6_m_wr1', '幫一個 OC 寫 300 字的小故事', ['write', 'art']),
    M('ch_write', 2, 'q6_m_wr2', '整理一份世界觀設定筆記', ['write'], {after:'q6_m_wr1', subs:['地理與氣候', '物種與居民', '日常與文化', '一條奇怪的規則']}),
    M('ch_write', 3, 'q6_m_wr3', '完成一篇 3,000 字的短篇', ['write'], {after:'q6_m_wr2', needSkill:'sk_write:5', target:6, note:'每寫 500 字就 +1。'}),
    M('ch_social', 1, 'q6_m_so1', '寫下自己的 3 條社交邊界', ['social', 'write'], {target:3}),
    M('ch_social', 2, 'q6_m_so2', '練習一次溫柔地說「不」', ['social'], {after:'q6_m_so1', note:'可以是拒絕一個邀約、晚點回訊息，或告訴對方你需要獨處。'}),
    M('ch_social', 3, 'q6_m_so3', '和一個同頻的人好好聊一次天', ['social'], {after:'q6_m_so2'}),
    M('ch_dream', 1, 'q6_m_dr1', '累計 7 天寫夢境筆記', ['dream', 'write'], {target:7}),
    M('ch_dream', 2, 'q6_m_dr2', '建立一套固定的睡前儀式', ['dream', 'care'], {after:'q6_m_dr1', subs:['關大燈開小燈', '放一首固定的歌', '寫一句今天的感謝', '手機放遠一點']}),
    M('ch_dream', 3, 'q6_m_dr3', '記錄一次清醒夢或印象很深的夢', ['dream', 'shift'], {after:'q6_m_dr2', needSkill:'sk_dream:3'})
  ];
  const chainPatch = {q_main_01:{chain:'ch_money', chainStep:2, after:'q6_m_mo1', tags:['money'], autoTWD:[1000, 2000, 3500, 5000]}, q_main_02:{chain:'ch_comm', chainStep:2, after:'q6_m_cm1', tags:['commission', 'art']}, q_main_03:{chain:'ch_eng', chainStep:2, after:'q6_m_en1', tags:['english']}};

  /* ---------- 最小版（1～3 分鐘） ---------- */
  const L = (id, title, tags, o) => q(id, title, 'low', tags, o);
  const lowQuests = [
    L('q6_l01', '把水杯裝滿放在手邊', ['body'], {durationMin:1}), L('q6_l02', '站起來伸個懶腰 10 秒', ['body'], {durationMin:1}),
    L('q6_l03', '打開窗戶換 1 分鐘的空氣', ['home', 'care']), L('q6_l04', '擦一下眼鏡或手機螢幕', ['care'], {durationMin:1}),
    L('q6_l05', '把一件衣服放回它該在的地方', ['home'], {durationMin:1}), L('q6_l06', '洗一個杯子', ['home']),
    L('q6_l07', '擦一次乳液或護手霜', ['care'], {durationMin:1}), L('q6_l08', '吃一口有營養的東西', ['body'], {durationMin:1, note:'一片吐司、一顆水果、一口飯，都算。'}),
    L('q6_l09', '對自己說一句「我已經做得很好了」', ['manifest', 'mind'], {durationMin:1}), L('q6_l10', '讀一條自己的肯定語', ['manifest'], {durationMin:1}),
    L('q6_l11', '畫一個圓、一個三角形、一條波浪', ['art'], {durationMin:1}), L('q6_l12', '幫腦中的 OC 想一個口頭禪', ['art', 'write']),
    L('q6_l13', '念一個英文單字三次', ['english'], {durationMin:1}), L('q6_l14', '看一眼今天的月相', ['crystal'], {durationMin:1}),
    L('q6_l15', '摸一顆水晶，深呼吸一次', ['crystal', 'mind'], {durationMin:1}), L('q6_l16', '抽一張牌，只看圖不看牌義', ['tarot'], {durationMin:1}),
    L('q6_l17', '幫毛孩的水碗加水', ['pets'], {durationMin:1}), L('q6_l18', '叫一隻毛孩的名字，等牠看你', ['pets'], {durationMin:1}),
    L('q6_l19', '把桌上一張紙丟掉或收好', ['home'], {durationMin:1}), L('q6_l20', '記下一筆今天的花費', ['money'], {durationMin:1}),
    L('q6_l21', '寫下一句今天的心情', ['mind', 'write'], {durationMin:1}), L('q6_l22', '閉眼想像夢想房間 30 秒', ['shift', 'manifest'], {durationMin:1}),
    L('q6_l23', '刷牙（只刷一面也算）', ['care']), L('q6_l24', '用溫水洗手，慢慢搓 20 秒', ['care'], {durationMin:1}),
    L('q6_l25', '把手機放到另一個房間 3 分鐘', ['mind']), L('q6_l26', '看窗外最遠的東西 20 秒', ['body'], {durationMin:1}),
    L('q6_l27', '回一則簡單的訊息（貼圖也算）', ['social'], {durationMin:1}), L('q6_l28', '把明天要穿的衣服拿出來', ['home', 'care']),
    L('q6_l29', '躺下來，把腳抬高靠牆 1 分鐘', ['body', 'mind'], {durationMin:1}), L('q6_l30', '打開喜歡的歌聽一首', ['mind'], {durationMin:3}),
    L('q6_l31', '整理手機裡的 3 張截圖', ['home']), L('q6_l32', '幫植物澆一點水', ['home', 'pets'], {durationMin:1}),
    L('q6_l33', '在便條紙寫下一個想畫的東西', ['art'], {durationMin:1}), L('q6_l34', '關燈前對房間說晚安', ['dream'], {durationMin:1})
  ];

  /* ---------- 日常 ---------- */
  const Dq = (id, title, tags, o) => q(id, title, 'daily', tags, o);
  const dailyQuests = [
    Dq('q6_d01', '畫 10 分鐘的手部或臉部練習', ['art'], {durationMin:10}), Dq('q6_d02', '上色練習：只用 3 個顏色畫一個小物', ['art'], {durationMin:15}),
    Dq('q6_d03', '寫 100 字的 OC 日常小片段', ['write', 'art'], {durationMin:15}), Dq('q6_d04', '聽 10 分鐘英文 podcast 或影片', ['english'], {durationMin:10}),
    Dq('q6_d05', '用英文寫 3 句今天的事', ['english', 'write'], {durationMin:10}), Dq('q6_d06', '每日一牌，寫一句自己的解讀', ['tarot', 'write'], {durationMin:5}),
    Dq('q6_d07', '睡前寫一句感謝', ['manifest', 'dream'], {durationMin:3, energyFit:['low', 'steady', 'surge']}), Dq('q6_d08', '散步 15 分鐘（家附近繞一圈就好）', ['body'], {durationMin:15}),
    Dq('q6_d09', '吃一頓有菜有肉的正餐', ['body', 'care'], {durationMin:20}), Dq('q6_d10', '喝滿 1,500 毫升的水', ['body'], {durationMin:0, rolling:true, energyFit:['low', 'steady', 'surge']}),
    Dq('q6_d11', '洗澡（Lv.2 完整版）', ['care'], {durationMin:20}), Dq('q6_d12', '清一次貓砂或兔兔墊料', ['pets'], {durationMin:15}),
    Dq('q6_d13', '陪毛孩玩 10 分鐘', ['pets', 'mind'], {durationMin:10, energyFit:['low', 'steady', 'surge']}), Dq('q6_d14', '收好一個區域：桌面或床邊', ['home'], {durationMin:10}),
    Dq('q6_d15', '記帳：把今天的收支都記下來', ['money'], {durationMin:5, energyFit:['low', 'steady', 'surge']}), Dq('q6_d16', '查看一次委託進度，回覆客人', ['commission', 'social'], {durationMin:10}),
    Dq('q6_d17', '冥想或呼吸練習 5 分鐘', ['mind', 'shift'], {durationMin:5, energyFit:['low', 'steady', 'surge']}), Dq('q6_d18', '念力練習 5 分鐘', ['shift'], {durationMin:5}),
    Dq('q6_d19', 'Tulpa 陪伴時光 10 分鐘', ['shift', 'social'], {durationMin:10}), Dq('q6_d20', '睡前 30 分鐘不滑手機', ['dream', 'mind'], {durationMin:30, rolling:true}),
    Dq('q6_d21', '寫夢境筆記（記得多少寫多少）', ['dream', 'write'], {durationMin:5, energyFit:['low', 'steady', 'surge']}), Dq('q6_d22', '和家人說一句早安或晚安', ['social'], {durationMin:1, energyFit:['low', 'steady', 'surge']}),
    Dq('q6_d23', '看一眼存款進度，對它說聲謝謝', ['money', 'manifest'], {durationMin:2, energyFit:['low', 'steady', 'surge']})
  ];

  /* ---------- 每週 ---------- */
  const W = (id, title, tags, o) => q(id, title, 'weekly', tags, o);
  const weeklyQuests = [
    W('q6_w01', '畫完一張完整的 OC 半身像', ['art'], {durationMin:120, dropFragmentId:'fr_ink', dropQty:2}), W('q6_w02', '整理本週的作品，挑一張發到社群', ['art', 'social'], {durationMin:20}),
    W('q6_w03', '讀完一篇英文短文或一章英文書', ['english', 'study'], {durationMin:30}), W('q6_w04', '三張牌陣：本週的我、要放下的、要迎接的', ['tarot'], {durationMin:15}),
    W('q6_w05', '清洗一次水晶並放在窗台曬月光', ['crystal'], {durationMin:10}), W('q6_w06', '換一次床單或枕頭套', ['home', 'care'], {durationMin:20}),
    W('q6_w07', '整理一次毛孩用品與飼料存量', ['pets', 'home'], {durationMin:20}), W('q6_w08', '看一次本週的收支，寫一句心得', ['money'], {durationMin:15}),
    W('q6_w09', '更新一次 DR 劇本的細節', ['shift', 'write'], {durationMin:20}), W('q6_w10', '傳一則訊息給很久沒聊的朋友', ['social'], {durationMin:5}),
    W('q6_w11', '洗一次頭並好好吹乾', ['care'], {durationMin:30}), W('q6_w12', '出門曬太陽 20 分鐘', ['body', 'mind'], {durationMin:20}),
    W('q6_w13', '寫一頁世界觀或物種設定', ['write', 'art'], {durationMin:30}), W('q6_w14', '丟掉 5 樣不需要的東西', ['home'], {durationMin:15})
  ];

  /* ---------- 每月、每季、年度 ---------- */
  const monthlyQuests = [
    q('q6_mo01', '這個月畫 4 張 OC 小圖', 'monthly', ['art'], {target:4, dropFragmentId:'fr_ink', dropQty:2}),
    q('q6_mo02', '這個月讀完一本書（中英文都可以）', 'monthly', ['study', 'english'], {target:4, note:'每讀完四分之一就 +1。'}),
    q('q6_mo03', '新月：寫下這個月的 3 個意圖', 'monthly', ['manifest', 'crystal'], {target:3, moon:'new'}),
    q('q6_mo04', '滿月：替水晶淨化、寫下這個月的收成', 'monthly', ['crystal', 'manifest'], {moon:'full', dropFragmentId:'fr_moon', dropQty:2}),
    q('q6_mo05', '這個月存下一筆固定的錢', 'monthly', ['money'], {note:'多少都可以，重點是有存。'}),
    q('q6_mo06', '整理一次衣櫃的一層', 'monthly', ['home']),
    q('q6_mo07', '幫所有毛孩剪一次指甲或梳一次毛', 'monthly', ['pets'], {target:3}),
    q('q6_mo08', '這個月完成 10 次 Shifting 或念力練習', 'monthly', ['shift'], {target:10, track:{stat:'practiceLogs', per:1}}),
    q('q6_mo09', '月底寫一封信給下個月的自己', 'monthly', ['write', 'manifest'])
  ];
  const seasonalQuests = [
    q('q6_se01', '春季慶典：整理房間的一個角落，放一盆植物', 'seasonal', ['home'], {season:'spring'}),
    q('q6_se02', '春季慶典：畫一張櫻花或新芽的小圖', 'seasonal', ['art'], {season:'spring', dropFragmentId:'fr_ink', dropQty:2}),
    q('q6_se03', '夏季慶典：做一杯冰飲，坐在冷氣房畫畫', 'seasonal', ['care', 'art'], {season:'summer'}),
    q('q6_se04', '夏季慶典：幫毛孩們準備涼墊或冰水', 'seasonal', ['pets'], {season:'summer'}),
    q('q6_se05', '秋季慶典：寫一篇 OC 的秋天小故事', 'seasonal', ['write'], {season:'autumn'}),
    q('q6_se06', '秋季慶典：整理一年的收支與存款曲線', 'seasonal', ['money'], {season:'autumn'}),
    q('q6_se07', '冬季慶典：泡一杯熱可可，抽一次年度牌陣', 'seasonal', ['tarot', 'care'], {season:'winter', dropFragmentId:'fr_moon', dropQty:2})
  ];
  const yearlyQuests = [
    q('q6_y01', '年度史詩：完成 50 張作品', 'yearly', ['art'], {target:50, dropFragmentId:'fr_ink', dropQty:6}),
    q('q6_y02', '年度史詩：英文讀完 3 本書', 'yearly', ['english', 'study'], {target:3}),
    q('q6_y03', '年度史詩：存到新家基金的一半', 'yearly', ['money'], {target:12, note:'每月存到計畫的金額就 +1。'}),
    q('q6_y04', '年度史詩：寫完一整本 OC 物種與世界觀設定書', 'yearly', ['write', 'art'], {target:10}),
    q('q6_y05', '年度史詩：一整年都有好好照顧毛孩（累計打卡 200 次）', 'yearly', ['pets'], {target:20, track:{stat:'petCares', per:10}, note:'每打卡 10 次會自動 +1。'})
  ];
  /* ---------- 隱藏任務：條件達成才會出現 ---------- */
  const hiddenQuests = [
    q('q6_h01', '隱藏：給自己辦一場小小的 100 件任務慶祝會', 'main', ['mind', 'care'], {hidden:true, reveal:{stat:'questsDone', gte:100}, revealHint:'累積完成很多任務之後會出現', rewardBells:500, rewardTickets:2}),
    q('q6_h02', '隱藏：寫一封信感謝陪你 30 天的自己', 'main', ['write', 'manifest'], {hidden:true, reveal:{stat:'loginDays', gte:30}, revealHint:'回到島上很多天之後會出現', rewardBells:400}),
    q('q6_h03', '隱藏：為擊敗的 Boss 畫一張 Q 版紀念圖', 'main', ['art'], {hidden:true, reveal:{stat:'bossesDefeated', gte:3}, revealHint:'打倒幾隻 Boss 之後會出現', rewardBells:450, rewardTickets:1}),
    q('q6_h04', '隱藏：用遠征帶回的單字寫一首小詩', 'main', ['english', 'write'], {hidden:true, reveal:{stat:'expeditionsDone', gte:10}, revealHint:'夥伴們出門很多次之後會出現', rewardBells:400}),
    q('q6_h05', '隱藏：把三張最喜歡的塔羅牌畫成自己的版本', 'main', ['tarot', 'art'], {hidden:true, reveal:{stat:'tarotDexAll', gte:30}, revealHint:'塔羅圖鑑收集到一定數量會出現', rewardBells:600, rewardTickets:2}),
    q('q6_h06', '隱藏：幫毛孩守護隊畫一張全員合照', 'main', ['pets', 'art'], {hidden:true, reveal:{stat:'petCares', gte:60}, revealHint:'毛孩照護打卡很多次之後會出現', rewardBells:500, rewardTickets:1}),
    q('q6_h07', '隱藏：用合成出來的道具辦一場「工坊開放日」', 'main', ['home', 'social'], {hidden:true, reveal:{stat:'crafted', gte:15}, revealHint:'合成很多次之後會出現', rewardBells:400}),
    q('q6_h08', '隱藏：休息日也算數——今天什麼都不做，只照顧自己', 'daily', ['care', 'mind'], {hidden:true, reveal:{stat:'lowDone', gte:30}, revealHint:'做了很多最小版任務之後會出現', rewardBells:300, energyFit:['low', 'steady', 'surge']})
  ];

  return {fragments, items, skillPatch, skills, chains, chainPatch,
    quests:[...mainQuests, ...lowQuests, ...dailyQuests, ...weeklyQuests, ...monthlyQuests, ...seasonalQuests, ...yearlyQuests, ...hiddenQuests]};
})();

/* ===================== Part B：市集、工坊、冒險 ===================== */
Object.assign(CONTENT_V6, (() => {
  /* ---------- 商城（+34）：13 鈴錢 ≈ NT$1；NT$200 以上預設先冷靜 ---------- */
  const SI = (id, title, category, twd, desc, o = {}) => Object.assign({id, title, category, costBells: o.bells || Math.max(300, Math.round(twd * 13 / 5) * 5), realMoneyCostTWD: twd, requiresDepositGoalTWD: 0, needsCoolingLock: twd >= 200, coolingHours: 24, description: desc, gameTag: ''}, o);
  const shop = [
    SI('shop6_tea', '無糖紅茶一杯', '日常快樂券', 25, '冰的或熱的都好，慢慢喝。'), SI('shop6_milktea', '雪藏奶茶', '日常快樂券', 70, '那一杯冰冰涼涼的。'),
    SI('shop6_choco', '巧克力冰沙', '日常快樂券', 75, '甜甜的、涼涼的，今天值得。'), SI('shop6_nugget', '麥當勞雞塊（不沾醬）', '日常快樂券', 60, '原味就是最好吃的。'),
    SI('shop6_dessert', '便利商店甜點一個', '日常快樂券', 45, '挑一個看起來最可愛的。'), SI('shop6_cocoa', '熱可可一杯', '日常快樂券', 55, '雙手捧著，暖暖的。'),
    SI('shop6_pudding', '布丁一個', '日常快樂券', 30, '軟軟的，一口一口吃。'), SI('shop6_popsicle', '冰棒一支', '日常快樂券', 25, '熱的時候最需要。'),
    SI('shop6_sushi', '迴轉壽司一餐', '美食與收藏券', 300, '挑自己喜歡的盤子就好。'), SI('shop6_kfc', '韓式炸雞', '美食與收藏券', 350, '配一部喜歡的劇。'),
    SI('shop6_curry', '日式咖哩飯', '美食與收藏券', 220, '濃濃的、暖暖的。'), SI('shop6_unagi', '鰻魚飯', '美食與收藏券', 380, '慢慢吃，好好享受。'),
    SI('shop6_capsule', '一顆實體扭蛋', '美食與收藏券', 120, '轉轉看，現實裡的驚喜。'), SI('shop6_tape', '貼紙或紙膠帶一捲', '美食與收藏券', 80, '貼在手帳或繪圖桌上。'),
    SI('shop6_brush', '新的筆刷或素材包', '創作與學習', 150, '讓下一張畫有新的手感。'), SI('shop6_book', '一本想讀很久的書', '創作與學習', 300, '放在床邊，想讀就讀。'),
    SI('shop6_sketch', '好用的速寫本', '創作與學習', 180, '第一頁可以亂畫。'), SI('shop6_engbook', '英文繪本或小說一本', '創作與學習', 250, '先挑圖多的、字少的。'),
    SI('shop6_pen', '一支新的代針筆', '創作與學習', 60, '線條會變得好穩。'), SI('shop6_drawtime', '純畫畫 2 小時（不接單、不趕稿）', '創作與學習', 0, '只畫自己想畫的。', {bells:600}),
    SI('shop6_sleepin', '睡到自然醒券', '休息與體驗', 0, '不設鬧鐘，醒來就是剛剛好的時間。', {bells:500}), SI('shop6_bath', '泡澡加入浴鹽', '休息與體驗', 50, '水溫剛好，放一首歌。'),
    SI('shop6_anime', '動畫連看 3 集', '休息與體驗', 0, '不用內疚，這也是充電。', {bells:450}), SI('shop6_gametime', '玩動森或星露谷 2 小時', '休息與體驗', 0, '去島上或農場走走。', {bells:500}),
    SI('shop6_cafe', '去咖啡廳畫畫一下午', '休息與體驗', 150, '點一杯喜歡的，坐靠窗的位子。'), SI('shop6_movie', '在家看一部電影', '休息與體驗', 0, '燈關小，零食準備好。', {bells:400}),
    SI('shop6_candle', '香氛蠟燭一個', '休息與體驗', 250, '挑一個森林或木頭的味道。'), SI('shop6_pettoy', '毛孩新玩具', '毛孩與家', 120, '看牠們玩得很開心。'),
    SI('shop6_hay', '兔兔新鮮牧草加量', '毛孩與家', 150, '提摩西草多一包。'), SI('shop6_plant', '一盆小植物', '毛孩與家', 120, '放在窗邊，每天看它長。'),
    SI('shop6_sheet', '新的床單或抱枕套', '毛孩與家', 350, '換上去的那一晚會睡得特別好。'), SI('shop6_spray', '房間香氛噴霧', '毛孩與家', 200, '選毛孩也安全的那種。'),
    SI('shop6_trip', '台中周邊一日小旅行', '終極自由體驗券', 1200, '一個人或和喜歡的人，去一個沒去過的地方。'),
    SI('shop6_game', '一套想玩很久的遊戲', '終極自由體驗券', 1500, '存款到了再買，玩得更安心。', {requiresDepositGoalTWD:8000})
  ];

  /* ---------- 扭蛋：既有兩台加料 + 5 台新機 ---------- */
  let gn = 0; const G = (mid, rarity, weight, title, detail, kind, o = {}) => Object.assign({id:`gc6_${mid.slice(0, 3)}_${++gn}`, machineId: mid, rarity, weight, title, detail, kind, budgetTWD: 0}, o);
  const hintAdd = [
    G('universe_hint', 'N', 28, '假設提示：用過去式說一次願望', '「我很高興我已經……」寫下一句。', 'hint'), G('universe_hint', 'N', 28, '3 分鐘英文：sketch / doodle / outline', '各造一句跟今天畫畫有關的句子。', 'english'),
    G('universe_hint', 'N', 25, '塔羅微提示：權杖王牌', '一個新的點子正在發芽，今天先寫下來就好。', 'tarot'), G('universe_hint', 'N', 25, 'OC 隨機靈感：月光下的郵差黑貓', '配色：夜藍 × 銀灰。只畫剪影。', 'oc_spark'),
    G('universe_hint', 'N', 22, '假設提示：今天的「我已經」清單', '寫 3 條「我已經……」，越小越好。', 'hint'), G('universe_hint', 'R', 14, '3 分鐘英文：I deserve…', '用 I deserve 開頭寫 2 句肯定語。', 'english'),
    G('universe_hint', 'R', 14, '塔羅微提示：聖杯三', '和喜歡的人（或毛孩）分享一件小開心。', 'tarot'), G('universe_hint', 'R', 12, 'OC 隨機靈感：暗夜學院的圖書管理員', '配色：墨綠 × 舊金。手上拿一盞小提燈。', 'oc_spark'),
    G('universe_hint', 'R', 12, 'SATS 小劇本：新房間的第一個早晨', '想像陽光照在新繪圖桌上，空氣涼涼的。', 'hint'), G('universe_hint', 'SR', 7, '宇宙暗示：今天的你剛剛好', '不需要先變成誰，現在就是對的版本。', 'hint'),
    G('universe_hint', 'SR', 6, 'OC 隨機靈感：森林裡開茶館的鹿角少年', '配色：苔綠 × 奶油白。畫他泡茶的手。', 'oc_spark'), G('universe_hint', 'SSR', 2, '宇宙大暗示：門已經開了', '今晚睡前想一次「已經抵達」的畫面，然後安心睡。', 'hint', {reward:{type:'seals', amount:1}})
  ];
  const rewardAdd = [
    G('reality_reward', 'N', 28, '無糖紅茶一杯', '冰的熱的都好。', 'reward', {budgetTWD:25}), G('reality_reward', 'N', 26, '布丁一個', '軟軟的，一口一口。', 'reward', {budgetTWD:30}),
    G('reality_reward', 'N', 24, '20 分鐘看喜歡的影片', '不用內疚，這是充電。', 'reward'), G('reality_reward', 'N', 22, '冰棒一支', '熱的時候最需要。', 'reward', {budgetTWD:25}),
    G('reality_reward', 'R', 14, '雪藏奶茶', '那一杯冰冰涼涼的。', 'reward', {budgetTWD:70}), G('reality_reward', 'R', 14, '麥當勞雞塊（不沾醬）', '原味就好。', 'reward', {budgetTWD:60}),
    G('reality_reward', 'R', 12, '貼紙或紙膠帶一捲', '貼在手帳上。', 'reward', {budgetTWD:80}), G('reality_reward', 'R', 10, '巧克力冰沙', '甜甜的、涼涼的。', 'reward', {budgetTWD:75}),
    G('reality_reward', 'SR', 5, '日式咖哩飯', '濃濃暖暖的一餐。', 'reward', {budgetTWD:220}), G('reality_reward', 'SR', 5, '新的筆刷或素材包', '下一張畫的新手感。', 'reward', {budgetTWD:150}),
    G('reality_reward', 'SSR', 1, '迴轉壽司一餐', '挑自己喜歡的盤子。', 'reward', {budgetTWD:300}), G('reality_reward', 'SSR', 1, '一本想讀很久的書', '宇宙送你的。', 'reward', {budgetTWD:300})
  ];
  const J = (r, w, t, d, twd = 0) => G('small_joys', r, w, t, d, 'reward', {budgetTWD: twd});
  const smallJoys = [
    J('N', 30, '15 分鐘耍廢券', '躺著、滑手機、看毛孩都可以。'), J('N', 30, '睡前多看一集', '今天允許晚一點點。'), J('N', 28, '聽一整張喜歡的專輯', '不做別的事。'),
    J('N', 26, '窩在被子裡 10 分鐘', '什麼都不用想。'), J('N', 26, '換上最舒服的睡衣', '現在就換。'), J('N', 24, '泡一杯熱可可', '家裡有的就好。'),
    J('N', 22, '冰棒一支', '咬一口就涼了。', 25), J('N', 22, '布丁一個', '軟軟的。', 30), J('R', 14, '去便利商店挑一個甜點', '挑最可愛的那個。', 45),
    J('R', 14, '玩遊戲 1 小時', '動森、星露谷、寶可夢任選。'), J('R', 12, '純畫畫 1 小時（不接單）', '只畫想畫的。'), J('R', 12, '無糖紅茶一杯', '慢慢喝。', 25),
    J('R', 10, '抱著毛孩午睡', '這是最高級的充電。'), J('SR', 6, '雪藏奶茶', '那一杯。', 70), J('SR', 6, '動畫連看 3 集', '充電中，請勿打擾。'),
    J('SR', 5, '睡到自然醒券', '不設鬧鐘。'), J('SSR', 2, '一整個下午什麼都不安排', '想做什麼就做什麼。'), J('SSR', 1, '麥當勞雞塊（不沾醬）＋可樂', '原味的快樂。', 90)
  ];
  const MT = (r, w, t, d, reward) => G('materials', r, w, t, d, 'loot', {reward});
  const mats = [
    MT('N', 26, '夜墨水 ×2', '畫畫用的深藍色墨水。', {type:'fragment', fragmentId:'fr_ink', amount:2}), MT('N', 26, '舊書頁 ×2', '有溫柔字跡的書頁。', {type:'fragment', fragmentId:'fr_page', amount:2}),
    MT('N', 24, '苔絨球 ×2', '毛孩很喜歡。', {type:'fragment', fragmentId:'fr_moss', amount:2}), MT('N', 24, '薄荷葉 ×2', '一片就清爽。', {type:'fragment', fragmentId:'fr_mint', amount:2}),
    MT('N', 22, '金幣花 ×2', '花瓣是小金幣。', {type:'fragment', fragmentId:'fr_coin', amount:2}), MT('N', 22, '星砂 ×3', '亮晶晶。', {type:'fragment', fragmentId:'fr_stardust', amount:3}),
    MT('N', 20, '可可星塵 ×2', '甜甜的。', {type:'fragment', fragmentId:'fr_cocoa', amount:2}), MT('N', 20, '靈感羽毛 ×2', '輕輕的。', {type:'fragment', fragmentId:'fr_feather', amount:2}),
    MT('R', 12, '月光露 ×2', '夜裡收集的露水。', {type:'fragment', fragmentId:'fr_moon', amount:2}), MT('R', 12, '夢貝殼 ×2', '貼在耳邊能聽見夢。', {type:'fragment', fragmentId:'fr_shell', amount:2}),
    MT('R', 12, '心意絲線 ×2', '把關係縫得剛剛好。', {type:'fragment', fragmentId:'fr_thread', amount:2}), MT('R', 10, '幸運四葉草 ×2', '搓一搓會變鈴錢。', {type:'fragment', fragmentId:'fr_clover', amount:2}),
    MT('R', 10, '幸運餅乾', '接下來 5 個任務掉素材機率 +25%。', {type:'item', itemId:'it_cookie', amount:1}), MT('R', 10, '專注薄荷糖', '專注打 Boss 的傷害 +50%。', {type:'item', itemId:'it_mint', amount:1}),
    MT('SR', 5, '古老卷軸碎片 ×2', '很難找到的那種。', {type:'fragment', fragmentId:'fr_scroll', amount:2}), MT('SR', 5, '飯店房卡碎片 ×2', '離那一晚又近了一點。', {type:'fragment', fragmentId:'fr_hotel', amount:2}),
    MT('SR', 4, '靈感羽毛筆', '接下來 3 個任務技能經驗 ×2。', {type:'item', itemId:'it_quill', amount:1}), MT('SR', 4, '共鳴線香', '自己挑今天的共鳴。', {type:'item', itemId:'it_incense', amount:1}),
    MT('SSR', 2, '素材大禮包', '每一種新素材各 2 份。', {type:'pack', amount:2, label:'素材大禮包'}), MT('SSR', 1, '星輝印章 ×1', '真的抽到了！', {type:'seals', amount:1})
  ];
  const T = (r, w, kind, text, d) => G('cosmetic', r, w, `${kind === 'prefix' ? '前綴' : '後綴'}「${text}」`, d, 'title', {reward:{type:'title', partKind:kind, text}});
  const cos = [
    T('N', 24, 'prefix', '喝著熱可可的', '暖暖的稱號。'), T('N', 24, 'prefix', '帶著黑貓的', '牠會一直跟著你。'), T('N', 22, 'prefix', '森林深處的', '有樹的地方就是家。'),
    T('N', 22, 'suffix', '見習魔女', '掃帚還不太會飛。'), T('N', 22, 'suffix', '鄉間畫家', '畫風景，也畫毛孩。'), T('N', 20, 'prefix', '慢慢來的', '慢慢來比較快。'),
    T('N', 20, 'suffix', '圖書館常客', '最裡面那個位子是你的。'), T('N', 20, 'prefix', '雨天出門的', '帶著一把好看的傘。'), T('R', 12, 'prefix', '暗夜學院的', '燭光、舊書、羽毛筆。'),
    T('R', 12, 'suffix', '月相觀測員', '每天看一眼月亮。'), T('R', 12, 'prefix', '收集星星的', '口袋裡都是亮晶晶。'), T('R', 10, 'suffix', '茶館老闆', '今天也開門了。'),
    T('R', 10, 'prefix', '苔蘚小屋的', '屋頂長著軟軟的苔。'), T('SR', 5, 'suffix', '森林守護者', '樹們都認得你。'), T('SR', 5, 'prefix', '被宇宙偏愛的', '你本來就是。'),
    T('SR', 4, 'suffix', '幻想生物學家', '每一個物種都有名字。'), T('SSR', 2, 'suffix', '島嶼之主', '這座島是你的。'), T('SSR', 1, 'prefix', '已經抵達的', '不是將要，是已經。')
  ];
  const MEM = (r, w, src, t) => G('memory', r, w, t, '', 'memory', {src, noDup:true});
  const memory = [MEM('N', 30, 'quest', '過去完成的任務'), MEM('N', 22, 'tarot', '過去抽到的牌'), MEM('N', 20, 'mood', '過去的心情'), MEM('R', 14, 'override', '過去的覆寫'),
    MEM('R', 12, 'mail', '過去收到的信'), MEM('SR', 6, 'expedition', '過去的遠征'), MEM('SSR', 2, 'chronicle', '吟遊詩篇')];
  const FB = (r, w, kind, t, d) => G('fantasy_box', r, w, t, d, kind);
  const fbox = [
    FB('N', 24, 'oc_new', '雨天郵局的兔耳郵差', '總是比信件晚一步到，但會帶傘給收件人。'), FB('N', 24, 'oc_new', '會發光的苔蘚精靈', '只在有人難過的晚上亮起來。'),
    FB('N', 22, 'oc_new', '暗夜學院的轉學生', '行李箱裡裝著一整個縮小的森林。'), FB('N', 22, 'oc_new', '黑貓模樣的圖書館守衛', '白天睡覺，晚上替書頁守夜。'),
    FB('N', 20, 'oc_new', '在海邊收集夢的少年', '每個貝殼裡住著一個沒做完的夢。'), FB('N', 20, 'oc_new', '茶館裡的狐狸店長', '會依照客人的心情調一杯茶。'),
    FB('N', 20, 'shift_new', '浮空圖書館小鎮', '書架長在雲上，每天早上會換一次排列。'), FB('N', 18, 'shift_new', '永遠是秋天的森林學院', '宿舍窗外是金色的樹，冷氣永遠剛剛好。'),
    FB('R', 12, 'oc_new', '用星砂畫畫的見習魔女', '畫出來的東西會活十分鐘。'), FB('R', 12, 'oc_new', '只在滿月出現的郵差鹿', '送的都是寄錯時間的信。'),
    FB('R', 12, 'shift_new', '毛孩會說話的山間小屋', '二十隻毛孩輪流跟你報告今天的事。'), FB('R', 10, 'shift_new', '海底的繪本工作室', '窗外有發光的水母游過。'),
    FB('R', 10, 'hint', '世界觀提問：這個世界的貨幣是什麼？', '寫三種可能：一種可愛、一種奇怪、一種很合理。'), FB('R', 10, 'hint', '世界觀提問：居民最怕什麼？', '不一定是怪物，也可能是某種聲音。'),
    FB('SR', 5, 'oc_new', '守護時間裂縫的貓頭鷹管理員', '總是在加班，但會記得每個旅人的名字。'), FB('SR', 5, 'shift_new', '冷氣永遠涼爽的夢想公寓', '大窗戶、大繪圖桌、熱水永遠夠。'),
    FB('SR', 4, 'oc_new', '把影子當寵物養的少女', '影子會在她睡著時去散步。'), FB('SSR', 2, 'oc_new', '你自己的 4D 版本', '畫一張「已經抵達」的自己：穿什麼、在哪裡、手上拿著什麼。', {reward:{type:'seals', amount:1}})
  ];
  const machines = [
    {id:'small_joys', name:'小確幸機', short:'小確幸', icon:'heart', desc:'消耗鈴錢，抽一個今天就能做的小確幸（大多免費，有花錢的會算進每週額度）。', costType:'bells', cost:300, freeDaily:0, freeUsedDate:'', freeUsedCount:0, pityEvery:15, pityRarity:'SR', pityCounter:0, color:'#F48C7F', pool:smallJoys},
    {id:'materials', name:'素材膠囊機', short:'素材', icon:'hammer', desc:'每天免費 1 次，之後用扭蛋券。抽到的素材與道具直接放進背包。', costType:'ticket', cost:1, freeDaily:1, freeUsedDate:'', freeUsedCount:0, pityEvery:10, pityRarity:'SR', pityCounter:0, color:'#D98F3E', pool:mats},
    {id:'cosmetic', name:'稱號裝扮機', short:'稱號', icon:'tag', desc:'消耗鈴錢，抽新的稱號前綴與後綴。重複的會變成星砂。', costType:'bells', cost:500, freeDaily:0, freeUsedDate:'', freeUsedCount:0, pityEvery:12, pityRarity:'SR', pityCounter:0, color:'#7C83FD', pool:cos},
    {id:'memory', name:'回憶膠囊機', short:'回憶', icon:'scroll', desc:'每天免費 1 次。抽出的是你自己的過去：做過的事、抽過的牌、收過的信。', costType:'ticket', cost:1, freeDaily:1, freeUsedDate:'', freeUsedCount:0, pityEvery:10, pityRarity:'R', pityCounter:0, color:'#C9A24A', pool:memory},
    {id:'fantasy_box', name:'幻想盲盒', short:'幻想', icon:'bulb', desc:'兩張券一抽。OC 會直接加進 OC 靈感，場景會加進 Shifting 劇本。', costType:'ticket', cost:2, freeDaily:0, freeUsedDate:'', freeUsedCount:0, pityEvery:8, pityRarity:'SR', pityCounter:0, color:'#F2A3BE', pool:fbox}
  ];
  const machinePatch = {universe_hint:{short:'暗示靈感', icon:'sparkle', desc:'每天免費抽假設提示、塔羅微提示、英文微挑戰和 OC 靈感。'}, reality_reward:{short:'現實驚喜', icon:'gift', desc:'消耗鈴錢，獎品是現實驚喜。花錢的會算進每週額度，超過就先進冷靜箱。'}};

  /* ---------- 轉盤 ---------- */
  const wheels = [
    {id:'wh_drink', name:'喝什麼', items:['無糖紅茶', '溫開水', '氣泡水', '熱可可', '雪藏奶茶（偶爾）', '巧克力冰沙（偶爾）', '蜂蜜檸檬水'], spins:0},
    {id:'wh_draw', name:'畫什麼', items:['一隻黑貓', '自己的 OC 換季服裝', '窗外的樹', '一杯飲料', '毛孩睡覺的樣子', '一把奇怪的鑰匙', '暗夜學院的走廊', '一個新物種的剪影'], spins:0},
    {id:'wh_eng', name:'英文小挑戰', items:['背 5 個單字', '跟讀一句台詞 3 次', '用英文寫一句今天的事', '讀一段英文說明', '幫 OC 寫英文自我介紹', '看一個英文短影片'], spins:0},
    {id:'wh_pet', name:'今天陪哪一組毛孩', items:['貓咪們', '狗狗們', '兔兔區', '全員輪流摸一下'], spins:0},
    {id:'wh_move', name:'動一動', items:['伸展脖子與肩膀', '原地踏步 2 分鐘', '散步一小圈', '跟著一首歌搖擺', '躺著抬腳 1 分鐘', '深蹲 5 下（做不到 1 下也行）'], spins:0}
  ];
  const wheelAdd = {wh_eat:['日式咖哩飯', '韓式炸雞（偶爾）', '壽司', '小籠湯包', '雞塊配飯', '拉麵'], wh_task:['用轉盤再轉一次', '最快做完的那件', '跟毛孩有關的那件'], wh_rest:['泡一杯熱可可', '窩在被子裡聽雨聲白噪音', '畫一張不給人看的塗鴉', '去避難小島待 3 分鐘']};

  /* ---------- 合成配方（+27） ---------- */
  const R = (id, name, desc, inputs, out, o = {}) => Object.assign({id, name, desc, inputs: inputs.map(([f, n]) => ({fragmentId: f, qty: n})), outType: out.type, outTitle: out.title || '', outAmount: out.amount || 1, outFragmentId: out.frag || '', outItemId: out.item || '', crafted: 0}, o);
  const recipes = [
    R('cr6_tea', '安神花草茶', '薄荷葉和月光露慢慢泡。', [['fr_mint', 2], ['fr_moon', 1]], {type:'item', item:'it_tea'}, {skillId:'sk_heal'}),
    R('cr6_mint', '專注薄荷糖', '薄荷葉加一點星砂。', [['fr_mint', 2], ['fr_stardust', 1]], {type:'item', item:'it_mint'}, {skillId:'sk_body'}),
    R('cr6_pack', '輕便遠行背包', '用心意絲線把舊書頁縫成背包。', [['fr_thread', 2], ['fr_page', 1]], {type:'item', item:'it_pack'}, {skillId:'sk_shift'}),
    R('cr6_cookie', '幸運餅乾', '可可星塵加四葉草，烤到香香的。', [['fr_cocoa', 1], ['fr_clover', 1]], {type:'item', item:'it_cookie'}, {skillId:'sk_home'}),
    R('cr6_lantern', '奇遇小燈籠', '夜墨水畫的燈籠，點上月光露。', [['fr_ink', 1], ['fr_moon', 1]], {type:'item', item:'it_lantern'}, {skillId:'sk_witch'}),
    R('cr6_incense', '共鳴線香', '月光露和星砂捲成的香。', [['fr_moon', 2], ['fr_stardust', 2]], {type:'item', item:'it_incense'}, {skillId:'sk_star', needSkill:'sk_star:3'}),
    R('cr6_soup', '暖暖湯', '薄荷葉、苔絨球和一點可可。', [['fr_mint', 1], ['fr_moss', 1], ['fr_cocoa', 1]], {type:'item', item:'it_soup'}, {skillId:'sk_heal'}),
    R('cr6_key', '寶箱備用鑰匙', '金幣花熔成的小鑰匙。', [['fr_coin', 3]], {type:'item', item:'it_key'}, {skillId:'sk_caravan'}),
    R('cr6_quill', '靈感羽毛筆', '羽毛沾上夜墨水。', [['fr_feather', 2], ['fr_ink', 2]], {type:'item', item:'it_quill'}, {skillId:'sk_art', needSkill:'sk_art:3'}),
    R('cr6_giftbag', '伴手禮袋', '心意絲線和苔絨球做的小袋子。', [['fr_thread', 1], ['fr_moss', 2]], {type:'item', item:'it_giftbag'}, {skillId:'sk_social'}),
    R('cr6_treat', '毛孩點心罐', '苔絨球裝滿一罐。', [['fr_moss', 3]], {type:'item', item:'it_treat'}, {skillId:'sk_beast'}),
    R('cr6_purse', '小金幣袋', '金幣花和四葉草，搖一搖就有聲音。', [['fr_coin', 2], ['fr_clover', 1]], {type:'item', item:'it_purse'}, {skillId:'sk_caravan'}),
    R('cr6_r_bath', '泡澡夜券', '薄荷葉加夢貝殼，泡一個安心的澡。', [['fr_mint', 3], ['fr_shell', 1]], {type:'real', title:'泡澡夜：放浴鹽、放音樂、不趕時間'}),
    R('cr6_r_cafe', '咖啡廳畫畫下午券', '夜墨水加金幣花。', [['fr_ink', 3], ['fr_coin', 2]], {type:'real', title:'去咖啡廳畫畫一下午（飲料算進每週額度）'}),
    R('cr6_r_read', '讀書日券', '一整疊舊書頁。', [['fr_page', 5]], {type:'real', title:'讀書日：一整個下午只讀想讀的書'}),
    R('cr6_r_pet', '毛孩陪伴日', '苔絨球加心意絲線。', [['fr_moss', 4], ['fr_thread', 1]], {type:'real', title:'毛孩陪伴日：拍照、梳毛、一起午睡'}),
    R('cr6_r_dream', '早睡夜券', '夢貝殼串成的風鈴。', [['fr_shell', 3]], {type:'real', title:'早睡夜：十點關燈，明天睡到自然醒'}),
    R('cr6_r_walk', '散步探險券', '薄荷葉和四葉草。', [['fr_mint', 2], ['fr_clover', 2]], {type:'real', title:'散步探險：走一條沒走過的路，買一杯喜歡的飲料（算進每週額度）'}),
    R('cr6_r_oc', 'OC 設定日', '舊書頁加靈感羽毛。', [['fr_page', 3], ['fr_feather', 3]], {type:'real', title:'OC 設定日：只寫設定、不畫、不內疚'}, {needSkill:'sk_write:3'}),
    R('cr6_f_ink', '墨水提煉', '星砂溶進夜裡，變成墨水。', [['fr_stardust', 3]], {type:'fragment', frag:'fr_ink', amount:2}),
    R('cr6_f_page', '書頁裝訂', '心意絲線把羽毛縫成書頁。', [['fr_thread', 1], ['fr_feather', 1]], {type:'fragment', frag:'fr_page', amount:2}),
    R('cr6_f_moon', '月光蒸餾', '夢貝殼裝著星砂曬月光。', [['fr_shell', 1], ['fr_stardust', 2]], {type:'fragment', frag:'fr_moon', amount:2}),
    R('cr6_f_shell', '撿貝殼', '月光露滴在沙灘上。', [['fr_moon', 2]], {type:'fragment', frag:'fr_shell', amount:1}),
    R('cr6_f_thread', '紡線', '苔絨球紡成絲線。', [['fr_moss', 2], ['fr_cocoa', 1]], {type:'fragment', frag:'fr_thread', amount:2}),
    R('cr6_f_scroll', '卷軸謄寫', '舊書頁和夜墨水，抄成一片卷軸。', [['fr_page', 3], ['fr_ink', 2]], {type:'fragment', frag:'fr_scroll', amount:1}, {needSkill:'sk_lang:3'}),
    R('cr6_f_hotel', '房卡打磨', '金幣花磨成房卡的形狀。', [['fr_coin', 4], ['fr_stardust', 2]], {type:'fragment', frag:'fr_hotel', amount:1}, {needSkill:'sk_caravan:5'}),
    R('cr6_tix', '五彩扭蛋券', '每種新素材各一份。', [['fr_ink', 1], ['fr_page', 1], ['fr_moss', 1], ['fr_mint', 1]], {type:'tickets', amount:2})
  ];

  /* ---------- 遠征地點（+10） ---------- */
  const E = (id, name, place, minutes, color, fragId, skillId, postcards, ocPrompts, words, o = {}) => Object.assign({id, name, place, minutes, color, postcards, ocPrompts, words, fragId, fragMin:1, fragMax:3, fragChance:80, skillId, run:null, history:[]}, o);
  const expeditions = [
    E('ex_ink', '夜墨湖', '湖水是深藍色墨水的安靜湖泊', 60, '#5B6BC0', 'fr_ink', 'sk_art', ['湖面上倒映著星星，像一張還沒畫完的畫。', '我沾了一點墨水回來，你可以用它畫畫。', '湖邊的蘆葦會跟著筆刷的聲音搖。'], ['如果 OC 的武器是一支筆，它會畫出什麼？', 'OC 最常畫的一樣東西是什麼？'], ['ink|墨水|The lake was as dark as ink.', 'reflect|倒映|The stars reflect on the water.']),
    E('ex_market', '金幣花市集', '只在週末開的小市集，花瓣可以當錢用', 90, '#E3B52E', 'fr_coin', 'sk_caravan', ['市集的老闆說，存下來的錢會長出花。', '我只看不買，看得好開心。', '有一攤在賣會唱歌的存錢筒。'], ['OC 在市集擺攤，會賣什麼？', 'OC 最捨不得花錢買的東西是什麼？'], ['budget|預算|I made a small budget for the market.', 'savings|存款|My savings grow like flowers.']),
    E('ex_attic', '閣樓書房', '屋頂斜斜的小閣樓，堆滿了舊書', 45, '#C9A47A', 'fr_page', 'sk_write', ['閣樓的灰塵在陽光裡跳舞。', '我找到一本寫到一半的故事書。', '這裡很適合寫東西，安靜又溫暖。'], ['OC 的日記第一頁寫了什麼？', 'OC 藏在書裡的祕密是什麼？'], ['attic|閣樓|I found an old diary in the attic.', 'chapter|章節|Every chapter is a new beginning.']),
    E('ex_moss', '苔絨草原', '長滿軟綿綿苔蘚的草原，小動物很多', 120, '#7CB86A', 'fr_moss', 'sk_beast', ['草原上的小兔子們在曬太陽，讓我想起家裡的兔兔。', '我躺在苔蘚上，軟得像床。', '有一隻小鹿跟了我一路。'], ['OC 會養什麼樣的寵物？', 'OC 跟動物溝通的方式是什麼？'], ['meadow|草原|We rested in a soft meadow.', 'gentle|溫柔的|The animals here are gentle.']),
    E('ex_mint', '薄荷溫泉鄉', '山腰上冒著涼涼薄荷香的溫泉小鎮', 180, '#3FBFB0', 'fr_mint', 'sk_body', ['泡完溫泉，整個人輕飄飄的。', '這裡的空氣是涼的，很適合怕熱的你。', '泡完溫泉喝了一瓶冰牛奶，好幸福。'], ['OC 最放鬆的時候在做什麼？', 'OC 泡溫泉時會想什麼？'], ['refresh|讓人清爽|The mint breeze refreshed me.', 'stretch|伸展|I stretched by the hot spring.']),
    E('ex_moon', '月光溫室', '只在夜裡開放的玻璃溫室，種著會發光的植物', 240, '#9C8CE8', 'fr_moon', 'sk_star', ['溫室裡的月光花今天開了。', '水晶在月光下會唱很小聲的歌。', '我替你收集了一點月光露。'], ['OC 有一顆幸運石，它是什麼顏色？', 'OC 在月光下會變得不一樣嗎？'], ['greenhouse|溫室|The greenhouse glowed at night.', 'crystal|水晶|Each crystal hums softly.']),
    E('ex_shell', '夢貝殼灣（睡眠遠征）', '退潮時才會出現的海灣，沙灘上都是會發光的貝殼', 480, '#F2A3BE', 'fr_shell', 'sk_dream', ['我撿了一個貝殼，裡面是你昨晚的夢。', '浪很輕，整晚都在唱搖籃曲。', '早安。夢裡的你很勇敢。'], ['OC 做過最奇怪的夢是什麼？', 'OC 害怕睡覺嗎？為什麼？'], ['seashell|貝殼|I hear dreams inside the seashell.', 'lullaby|搖籃曲|The waves sang a lullaby.']),
    E('ex_post', '星線郵局', '用星星的光當郵票的郵局', 60, '#F48C7F', 'fr_thread', 'sk_social', ['郵局阿姨說，每一封信都會找到對的人。', '我替你寄了一張謝謝卡給過去的自己。', '這裡的郵差是一隻很有禮貌的鳥。'], ['OC 最想寄信給誰？', 'OC 收過最重要的一封信是什麼？'], ['envelope|信封|I sealed the envelope with a star.', 'boundary|界線|A kind boundary keeps us safe.']),
    E('ex_academy', '暗夜學院的舊鐘樓', '藏在學院深處、已經沒在敲的舊鐘樓', 150, '#4A5A7A', 'fr_page', 'sk_lang', ['鐘樓上能看到整座學院的燈。', '我在牆上發現一行用拉丁文寫的字。', '這裡的貓頭鷹會說兩種語言。'], ['OC 在學院裡讀什麼科系？', 'OC 半夜溜去鐘樓做什麼？'], ['library|圖書館|The library never sleeps.', 'whisper|低語|The tower whispered old words.']),
    E('ex_rooftop', '黑貓的屋頂巡禮', '跟著一隻黑貓走遍小鎮的屋頂', 30, '#3A3550', 'fr_moon', 'sk_witch', ['黑貓帶我看了全鎮最漂亮的夕陽。', '屋頂上的風很溫柔。', '黑貓說：「今天的運氣是大吉。」'], ['OC 的使魔是什麼動物？', 'OC 走在屋頂上會遇到誰？'], ['rooftop|屋頂|We walked across the rooftops.', 'familiar|使魔|The black cat is my familiar.'])
  ];

  /* ---------- 奇遇（+46，部分有季節、能量、技能條件） ---------- */
  let fn = 14; const F = (title, kind, minutes, bells, tags, o = {}) => Object.assign({id:'ft6_' + (++fn), title, kind, note:'', minutes, rewardBells: bells, rewardTickets:0, dropFragmentId:'', dropQty:1, enabled:true, tags}, o);
  const fates = [
    F('氣球：轉轉肩膀 10 圈', 'balloon', 1, 60, ['body']), F('信鴿：把腳底踩實，感覺地板 20 秒', 'pigeon', 1, 60, ['mind']),
    F('氣球：去倒一杯水回來', 'balloon', 1, 60, ['body'], {dropFragmentId:'fr_mint'}), F('信鴿：幫一隻毛孩順順毛', 'pigeon', 1, 70, ['pets'], {dropFragmentId:'fr_moss'}),
    F('氣球：在紙上畫一隻 10 秒小貓', 'balloon', 1, 70, ['art'], {dropFragmentId:'fr_ink'}), F('信鴿：寫一個英文單字的例句', 'pigeon', 2, 80, ['english'], {dropFragmentId:'fr_page'}),
    F('氣球：把桌上 1 樣東西歸位', 'balloon', 1, 60, ['home']), F('信鴿：對未來的自己說一句「謝謝你」', 'pigeon', 1, 70, ['manifest']),
    F('氣球：閉上眼睛聽 3 個聲音', 'balloon', 1, 60, ['mind']), F('信鴿：把手機亮度調低一格', 'pigeon', 1, 50, ['care']),
    F('氣球：數 3 件今天看見的藍色東西', 'balloon', 1, 60, ['mind']), F('信鴿：回一則讓你有點拖的訊息（一句就好）', 'pigeon', 2, 90, ['social'], {dropFragmentId:'fr_thread'}),
    F('氣球：幫 OC 想一個討厭的食物', 'balloon', 1, 60, ['art', 'write']), F('信鴿：寫下一筆今天的花費', 'pigeon', 1, 70, ['money'], {dropFragmentId:'fr_coin'}),
    F('氣球：摸一摸今天帶著的水晶', 'balloon', 1, 60, ['crystal'], {dropFragmentId:'fr_moon'}), F('信鴿：抽一張牌，看它的顏色就好', 'pigeon', 1, 60, ['tarot']),
    F('氣球：想像夢想房間的冷氣聲 30 秒', 'balloon', 1, 70, ['shift'], {dropFragmentId:'fr_shell'}), F('信鴿：今晚想夢到什麼？寫一個詞', 'pigeon', 1, 60, ['dream']),
    F('氣球：洗一次臉', 'balloon', 2, 80, ['care']), F('信鴿：吃一小份點心，慢慢吃完', 'pigeon', 3, 80, ['body']),
    F('氣球：把一首歌的副歌哼完', 'balloon', 1, 60, ['mind']), F('信鴿：拍一張毛孩的照片', 'pigeon', 1, 70, ['pets']),
    F('氣球：把一張畫的局部放大看看', 'balloon', 1, 60, ['art']), F('信鴿：寫一句 OC 會說的晚安', 'pigeon', 1, 60, ['write']),
    F('氣球：低電量限定——躺著也算，深呼吸 3 次', 'balloon', 1, 80, ['mind'], {energy:['low']}), F('信鴿：低電量限定——把棉被拉好蓋到肩膀', 'pigeon', 1, 80, ['care'], {energy:['low']}),
    F('氣球：低電量限定——喝一口溫水', 'balloon', 1, 80, ['body'], {energy:['low']}), F('信鴿：能量導流限定——把現在的點子寫成 3 行', 'pigeon', 3, 90, ['write'], {energy:['surge']}),
    F('氣球：能量導流限定——畫 5 分鐘速寫把能量放出來', 'balloon', 5, 100, ['art'], {energy:['surge']}), F('信鴿：能量導流限定——想買的東西先放冷靜箱', 'pigeon', 1, 90, ['money'], {energy:['surge']}),
    F('氣球：春天限定——看一朵花 10 秒', 'balloon', 1, 70, ['mind'], {season:'spring'}), F('信鴿：春天限定——打開窗讓春風進來', 'pigeon', 1, 70, ['home'], {season:'spring'}),
    F('氣球：夏天限定——用涼水沖一下手腕', 'balloon', 1, 70, ['care'], {season:'summer'}), F('信鴿：夏天限定——幫毛孩的水碗加冰塊', 'pigeon', 1, 80, ['pets'], {season:'summer'}),
    F('氣球：秋天限定——畫一片落葉', 'balloon', 2, 80, ['art'], {season:'autumn'}), F('信鴿：秋天限定——寫下今年最想感謝的一件事', 'pigeon', 2, 80, ['manifest'], {season:'autumn'}),
    F('氣球：冬天限定——雙手握一杯熱飲 1 分鐘', 'balloon', 1, 70, ['care'], {season:'winter'}), F('信鴿：冬天限定——穿上襪子', 'pigeon', 1, 60, ['care'], {season:'winter'}),
    F('氣球：繪藝 Lv.3 解鎖——用一條線畫完一隻貓', 'balloon', 2, 100, ['art'], {needSkill:'sk_art:3', dropFragmentId:'fr_ink', dropQty:2}),
    F('信鴿：語言鍊金 Lv.3 解鎖——用英文說今天的天氣', 'pigeon', 1, 100, ['english'], {needSkill:'sk_lang:3', dropFragmentId:'fr_page', dropQty:2}),
    F('氣球：觀星 Lv.3 解鎖——今晚看一眼月亮', 'balloon', 1, 100, ['crystal'], {needSkill:'sk_star:3', dropFragmentId:'fr_moon', dropQty:2}),
    F('信鴿：守護獸 Lv.5 解鎖——今天哪一隻最黏你？', 'pigeon', 1, 110, ['pets'], {needSkill:'sk_beast:5', dropFragmentId:'fr_moss', dropQty:2}),
    F('氣球：一個裝著扭蛋券的氣球！', 'balloon', 1, 30, ['mind'], {rewardTickets:1}), F('信鴿：一封很短的信：「你今天也很好。」', 'pigeon', 1, 50, ['manifest']),
    F('氣球：把背挺直，再放鬆', 'balloon', 1, 50, ['body']), F('信鴿：告訴 Tulpa 一件今天的小事', 'pigeon', 2, 80, ['shift', 'social'], {dropFragmentId:'fr_thread'})
  ];

  /* ---------- Boss（+7） ---------- */
  const B = (id, name, shape, color, desc, unit, hp, weak, phaseLine, o = {}) => Object.assign({id, name, shape, color, desc, unit, hpMax: hp, hp, steps:[], rewardBells: unit === 'min' ? hp * 6 : hp * 70, rewardTickets:1, rewardSeals: hp >= 60 || unit === 'step' && hp >= 6 ? 1 : 0, dropFragmentId:'', dropQty:2, realReward:'', status:'active', defeatCount:0, defeatedAt:'', log:[], weak, phaseLine, phase2:false}, o);
  const st = (...t) => t.map((x, i) => ({id:'bst6_' + i + '_' + x.length, text:x, done:false}));
  const bosses = [
    B('bs_inbox', '未讀訊息山怪', 'fog', '#B7A6E0', '一座由未讀訊息堆成的小山，會一直小聲地「叮」。', 'min', 40, '社交,社交邊界', '小山矮了一半，叮的聲音也變小了！', {dropFragmentId:'fr_thread', elite:true}),
    B('bs_blank', '空白頁幽靈', 'ghost', '#E8E4F5', '盯著空白畫布的時候會出現，喜歡說「你還沒準備好」。', 'min', 60, '畫畫,寫作,文字', '幽靈的身上開始出現線條了，牠有點慌！', {dropFragmentId:'fr_ink', realReward:'一支新的代針筆'}),
    B('bs_doubt', '自我懷疑影子', 'ghost', '#8C86A8', '總在你很努力的時候跟在後面，其實牠很怕光。', 'min', 50, '顯化,身心,心情', '影子變淡了，你的光比牠想的還要亮。', {dropFragmentId:'fr_stardust'}),
    B('bs_owl', '熬夜貓頭鷹', 'blob', '#6E6AA8', '眼睛圓圓的，一直說「再滑一下就好」。', 'min', 45, '睡眠,睡眠夢境,自我照顧', '貓頭鷹打了一個好大的哈欠！', {dropFragmentId:'fr_shell'}),
    B('bs_ledger', '亂帳小精靈', 'maze', '#E3C26A', '把收據藏在各種奇怪的地方，數字一多就躲起來。', 'min', 30, '財務,金錢', '小精靈開始把收據交出來了。', {dropFragmentId:'fr_coin', elite:true}),
    B('bs_laundry', '洗衣籃怪', 'slime', '#9FC8E8', '一個裝滿衣服的籃子，越放越高。一步一步打倒牠。', 'step', 5, '', '籃子見底了，看得到底部的花紋！', {steps: st('把衣服丟進洗衣機', '按下開始', '晾起來或烘乾', '收下來', '摺好放回去'), dropFragmentId:'fr_moss', elite:true}),
    B('bs_dust', '灰塵毛球王', 'blob', '#C8BFB0', '藏在床底和角落的大毛球，打一個噴嚏就會變大。', 'step', 6, '', '毛球王的毛變得稀稀疏疏了！', {steps: st('床底拿出來看看', '桌面擦一次', '窗台擦一次', '地板掃一個區域', '換一次掃具垃圾袋', '開窗通風 10 分鐘'), dropFragmentId:'fr_moss', realReward:'一盆小植物'})
  ];

  /* ---------- 公會委託單（+17，自發創作與 NPC 委託） ---------- */
  let bn = 3; const BT = (title, client, note, bells, tix = 0, seals = 0) => ({id:'gb6_' + (++bn), title, client, kind:'creative', commissionId:'', amountTWD:0, accountId:'acc_joy', rewardBells: bells, rewardTickets: tix, rewardSeals: seals, deadline:'', status:'posted', acceptedAt:'', sealedAt:'', note});
  const bounties = [
    BT('畫一張黑貓與月亮的小圖', '自己', '黑白就好，月亮可以只是一個圓。', 150), BT('幫露米畫一張生日卡', '露米 Lumi', '露米說：「畫得歪歪的也沒關係，我會一直留著。」', 200, 1),
    BT('替阿栗設計一個新物種', '阿栗 Kuri', '阿栗：「要有奇怪的生態習性！越怪越好！」', 250, 1), BT('畫毛孩守護隊的徽章', '毛孩守護隊', '要有爪印，還要有零食。', 200, 1),
    BT('為未來的自己畫一張新家的窗景', '4D 未來的自己', '「畫我現在看出去的樣子，你會畫得很準。」', 300, 1, 1), BT('畫一張暗夜學院的走廊', '自己', '燭台、拱窗、地上的光。', 250),
    BT('幫 OC 畫一張換季服裝設計', '自己', '選一個季節，從配色開始。', 250, 1), BT('畫一套 4 格的毛孩日常漫畫', '自己', '不用好笑，可愛就好。', 300, 1),
    BT('設計一張自己的委託價目表', '自己', '讓客人一看就懂。', 300, 0, 1), BT('畫一張「已經實現」的夢想房間', '自己', '冷氣、大窗、大繪圖桌、熱水穩定的浴室。', 350, 1, 1),
    BT('幫工坊師傅畫一張招牌', '工坊師傅 Mori', 'Mori：「招牌要有鐵鎚，也要有一點點可愛。」', 200, 1), BT('幫圖書館員畫一張書籤', '圖書館員 Wren', 'Wren：「上面寫一句你喜歡的英文吧。」', 180, 1),
    BT('畫一個原創物種的三視圖', '自己', '正面、側面、背面，線稿就好。', 400, 1, 1), BT('畫一張塔羅牌的自己版本', '自己', '挑一張最有感覺的牌。', 350, 1),
    BT('畫一張下雨天的窗邊', '自己', '雨聲白噪音開起來畫。', 200), BT('畫一張「今天的我」的頭像', '自己', '今天的心理性別形象、今天的心情。', 200, 1),
    BT('完成一張可以放進作品集的作品', '自己', '慢慢畫，不設期限。', 500, 2, 1)
  ];
  return {shop, hintAdd, rewardAdd, machines, machinePatch, wheels, wheelAdd, recipes, expeditions, fates, bosses, bounties};
})());

/* ===================== Part C：收藏、信件、肯定語、塔羅、種子資料 ===================== */
Object.assign(CONTENT_V6, (() => {
  /* ---------- 印章（+87） ---------- */
  const out = [];
  const A6 = (stat, icon, color, tiers) => tiers.forEach(([gte, title, desc]) => out.push({id:`ach6_${stat}_${gte}`, title, desc, icon, color, rule:{stat, gte}, unlockedAt:''}));
  A6('questsDone', 'flag', '#3CC7B5', [[50, '公會熟面孔', '累積完成 50 個任務'], [200, '公會的老朋友', '累積完成 200 個任務'], [500, '傳說中的冒險者', '累積完成 500 個任務'], [1000, '島嶼的千日傳說', '累積完成 1,000 個任務']]);
  A6('lowDone', 'battery', '#62CDEE', [[30, '微小的勇氣', '完成 30 個最小版任務'], [100, '低電量也閃耀', '完成 100 個最小版任務'], [300, '一點一點的大師', '完成 300 個最小版任務']]);
  A6('perksUnlocked', 'tree', '#5CC24E', [[1, '第一個被動', '解鎖第一個技能被動'], [5, '開始變強了', '解鎖 5 個技能被動'], [15, '被動大全', '解鎖 15 個技能被動'], [30, '技能樹開花', '解鎖 30 個技能被動']]);
  A6('skillMax', 'tree', '#7BCB5E', [[5, '專精入門', '任一技能達到 Lv.5'], [10, '專精之路', '任一技能達到 Lv.10'], [20, '大師級', '任一技能達到 Lv.20']]);
  A6('skillTotal', 'tree', '#4FA85A', [[40, '十四項都在長', '所有技能等級加總達到 40'], [80, '全面成長', '所有技能等級加總達到 80'], [150, '技能森林', '所有技能等級加總達到 150']]);
  A6('chainsDone', 'flag', '#F2B23A', [[1, '走完一條路', '完成一條主線鏈'], [4, '四通八達', '完成 4 條主線鏈'], [12, '所有的路都走過了', '完成全部 12 條主線鏈']]);
  A6('questsUnlocked', 'unlock', '#A58BE8', [[5, '新的門', '解鎖 5 個有門檻的任務'], [20, '鑰匙收藏家', '解鎖 20 個有門檻的任務']]);
  A6('resonanceDays', 'sparkle', '#B39CE6', [[1, '第一次共鳴', '第一次設定今日共鳴'], [10, '頻率對上了', '累積 10 天有今日共鳴'], [50, '共鳴體質', '累積 50 天有今日共鳴']]);
  A6('buffsUsed', 'gift', '#E0A048', [[1, '開袋使用', '第一次使用道具'], [10, '道具達人', '使用 10 次道具'], [40, '藥師與工匠', '使用 40 次道具']]);
  A6('itemsGot', 'gift', '#F28FB0', [[5, '小小背包', '獲得 5 個道具'], [30, '背包鼓鼓的', '獲得 30 個道具']]);
  A6('materialsGot', 'gem', '#C9A47A', [[20, '撿東西的人', '任務與遠征掉落 20 份素材'], [100, '素材獵人', '任務與遠征掉落 100 份素材'], [300, '倉庫管理員', '任務與遠征掉落 300 份素材']]);
  A6('petCares', 'paw', '#77C35B', [[10, '毛孩的早安', '毛孩照護打卡 10 次'], [100, '照顧得好好的', '毛孩照護打卡 100 次'], [500, '二十個小生命的守護者', '毛孩照護打卡 500 次']]);
  A6('petCareDays', 'paw', '#56BA5A', [[7, '一週的陪伴', '累積 7 天有毛孩照護打卡'], [30, '一個月的陪伴', '累積 30 天有毛孩照護打卡'], [100, '百日守護', '累積 100 天有毛孩照護打卡']]);
  A6('petFullDays', 'heart', '#8FD66B', [[1, '全套照護', '一組毛孩當天的照護全部做完'], [20, '滿分飼主', '累積 20 次全套照護']]);
  A6('moodCount', 'heart', '#F48C7F', [[7, '心情的天氣預報', '記下 7 次心情'], [30, '認識自己的天氣', '記下 30 次心情'], [100, '情緒小山脈', '記下 100 次心情']]);
  A6('careDone', 'drop', '#4FCBD0', [[5, '照顧自己五次', '完成 5 次自我照顧階段'], [30, '身體會記得', '完成 30 次自我照顧階段']]);
  A6('diaryCount', 'book', '#E59BB5', [[5, '有寫下來', '寫 5 篇日記'], [30, '日記本變厚了', '寫 30 篇日記']]);
  A6('txCount', 'wallet', '#E3B52E', [[30, '看得見的錢', '記 30 筆帳'], [150, '商隊會計', '記 150 筆帳'], [500, '金幣學大師', '記 500 筆帳']]);
  A6('commissionsDelivered', 'brush', '#C48D3F', [[1, '第一次交稿', '完成第一筆委託交稿'], [10, '穩定接案', '完成 10 筆委託交稿'], [30, '排單繪師', '完成 30 筆委託交稿']]);
  A6('assets', 'bells', '#C9A24A', [[10000, '一萬元的安心', '存款達到 NT$10,000'], [30000, '三萬元的底氣', '存款達到 NT$30,000'], [100000, '十萬元的自由', '存款達到 NT$100,000']]);
  A6('gachaUnique', 'gacha', '#F49AB5', [[20, '膠囊收藏家', '抽到 20 種不同的扭蛋獎項'], [60, '扭蛋圖鑑', '抽到 60 種不同的扭蛋獎項'], [120, '整台機器都認識你', '抽到 120 種不同的扭蛋獎項']]);
  A6('tarotDexAll', 'cards', '#7F8CE0', [[39, '半副塔羅', '塔羅圖鑑收集 39 張'], [78, '完整的 78 張', '塔羅圖鑑收集全部 78 張']]);
  A6('recipesTried', 'hammer', '#D98F3E', [[5, '配方研究員', '合成過 5 種不同的配方'], [20, '工坊學徒畢業', '合成過 20 種不同的配方'], [40, '全配方大師', '合成過 40 種不同的配方']]);
  A6('placesVisited', 'compass', '#4FB6E8', [[5, '五個地方', '夥伴去過 5 個不同的遠征地點'], [16, '世界地圖', '夥伴去過全部 16 個遠征地點']]);
  A6('bossKinds', 'sword', '#EF6F61', [[3, '怪物圖鑑', '擊敗 3 種不同的 Boss'], [10, '全部都打倒了', '擊敗全部 10 種 Boss']]);
  A6('titlesUnlocked', 'tag', '#7C83FD', [[30, '有很多名字', '解鎖 30 個稱號詞彙'], [45, '稱號收藏家', '解鎖 45 個稱號詞彙']]);
  A6('npcMaxAff', 'heart', '#F28FB0', [[40, '熟起來了', '和任一 NPC 好感度達到 40'], [80, '心有靈犀', '和任一 NPC 好感度達到 80']]);
  A6('fatesDone', 'balloon', '#FF7366', [[10, '接住氣球的人', '完成 10 次奇遇'], [50, '奇遇常客', '完成 50 次奇遇']]);
  A6('practiceLogs', 'swirl', '#6FA3E8', [[50, '穿梭與念力 50 次', '累積 50 次 Shifting 或念力練習'], [150, '門一直都在', '累積 150 次 Shifting 或念力練習']]);
  A6('evQuests', 'calendar', '#5EB9E8', [[5, '行程變任務', '把 5 個行程變成任務']]);
  A6('pomodoros', 'timer', '#F5A44C', [[50, '五十顆番茄', '完成 50 輪番茄鐘'], [200, '番茄農場', '完成 200 輪番茄鐘']]);
  A6('bossHits', 'sword', '#FF9F45', [[100, '百次出擊', '對 Boss 造成 100 次傷害']]);
  A6('loginDays', 'stamp', '#17C3AD', [[60, '兩個月的島民', '累計回到島上 60 天'], [180, '半年的島民', '累計回到島上 180 天'], [365, '一整年的島民', '累計回到島上 365 天']]);
  A6('affCount', 'bubble', '#F48C7F', [[100, '自己的語言', '肯定語累積 100 條'], [150, '肯定語圖書館', '肯定語累積 150 條']]);
  A6('crystalsOwned', 'gem', '#B39CE6', [[20, '水晶礦脈', '收藏 20 顆水晶']]);
  A6('ocCount', 'bulb', '#F7A27C', [[30, '靈感滿溢', '收藏 30 張 OC 靈感卡'], [80, '一整座物種博物館', '收藏 80 張 OC 靈感卡']]);
  A6('lettersGot', 'mail', '#F28FB0', [[30, '信箱滿了', '收到 30 封信']]);
  const achievements = out;

  /* ---------- 稱號（+20 前綴、+20 後綴；有的要靠印章、被動、主線鏈或扭蛋解鎖） ---------- */
  let tn = 0; const TP = (text, locked = false, hint = '') => ({id:'tp6_' + (++tn), text, locked, hint});
  const prefixes = [TP('森林裡的'), TP('喝著無糖紅茶的'), TP('帶著素描本的'), TP('黑貓陪伴的'), TP('暗夜學院的', true, '稱號裝扮機'), TP('慢慢發光的'), TP('不急不徐的'), TP('雨聲裡的'),
    TP('跨越時間線的', true, '幻境穿梭 Lv.10'), TP('雙語的', true, '語言鍊金 Lv.10'), TP('書寫世界的', true, '文字編織 Lv.10'), TP('住在理想家園的', true, '家園整理 Lv.10'), TP('在夢裡清醒的', true, '夢境導航 Lv.10'),
    TP('說著第二種語言的', true, '完成「英文之路」'), TP('界線清楚又溫柔的', true, '完成「邊界之路」'), TP('被宇宙偏愛的', true, '稱號裝扮機'), TP('已經抵達的', true, '稱號裝扮機 SSR'), TP('苔蘚小屋的', true, '稱號裝扮機'),
    TP('收集星星的', true, '稱號裝扮機'), TP('喝著熱可可的', true, '稱號裝扮機')];
  const suffixes = [TP('插畫家'), TP('圖書館員'), TP('茶館常客'), TP('黑貓的室友'), TP('毛孩管家'), TP('月相觀測員', true, '稱號裝扮機'), TP('畫室之主', true, '繪藝鍛造 Lv.10'), TP('星辰占卜師', true, '星辰巫術 Lv.10'),
    TP('毛孩守護神', true, '守護獸飼育 Lv.10'), TP('星圖繪師', true, '觀星與水晶 Lv.10'), TP('溫柔守界人', true, '社交與邊界 Lv.10'), TP('作品集的主人', true, '完成「繪師之路」'), TP('人氣繪師', true, '完成「接案之路」'),
    TP('現實改寫者', true, '完成「顯化之路」'), TP('說書人', true, '完成「文字之路」'), TP('森林守護者', true, '稱號裝扮機'), TP('幻想生物學家', true, '稱號裝扮機'), TP('島嶼之主', true, '稱號裝扮機 SSR'),
    TP('見習魔女', true, '稱號裝扮機'), TP('茶館老闆', true, '稱號裝扮機')];
  const subJobs = [{id:'tp6_job1', name:'寫作者', icon:'feather'}, {id:'tp6_job2', name:'水晶收藏家', icon:'gem'}, {id:'tp6_job3', name:'家園整理師', icon:'home'}, {id:'tp6_job4', name:'夢境旅人', icon:'moon'}];

  /* ---------- NPC：新朋友 2 位、既有 NPC 加台詞 ---------- */
  const npcs = [
    {id:'np_mori', name:'工坊師傅 Mori', kind:'custom', tulpaId:'', color:'#D98F3E', icon:'hammer', affinity:8, autoLetters:true, lastLetterDate:'', lastChatDate:'', pool:['爐子今天很旺，要不要來合成一點東西？', '素材不用一次收齊，慢慢撿就好。', '我把你上次的配方掛在牆上了。', '手巧不是天生的，是做了很多次。'],
      theater:[{id:'th_m1', need:0, text:'Mori 擦了擦額頭的汗：「喔，你來啦。坐，爐子很暖。」'}, {id:'th_m2', need:25, text:'「這把小鐵鎚給你。不是送你，是借你——借很久的那種。」'}, {id:'th_m3', need:60, text:'Mori 難得笑了：「工坊的鑰匙多打了一把，放在你那邊吧。」'}]},
    {id:'np_wren', name:'圖書館員 Wren', kind:'custom', tulpaId:'', color:'#5EB9E8', icon:'book', affinity:8, autoLetters:true, lastLetterDate:'', lastChatDate:'', pool:['今天的單字是 gentle。跟你很像。', '借書不用急著還，書會等你。', '我在你常坐的位子放了一盞小燈。', 'Every page you read is a small door.'],
      theater:[{id:'th_w1', need:0, text:'Wren 推了推眼鏡，小聲地說：「歡迎光臨，這裡可以很安靜。」'}, {id:'th_w2', need:25, text:'「我幫你留了一本書，封面是黑貓。我覺得你會喜歡。」'}, {id:'th_w3', need:60, text:'「你知道嗎？圖書館最好的位置，一直都是留給你的。」'}]}
  ];
  const npcLines = {
    np_future:['我現在住的地方，冷氣很安靜、窗戶很大。', '你擔心的那筆錢，後來沒有問題。', '我還是每天畫畫，而且越畫越喜歡。', '謝謝你在最累的時候，還是選擇照顧自己。'],
    np_lumi:['今天要不要一起整理一個小角落？我幫你遞東西。', '我把你喜歡的歌加進播放清單了。', '你今天的線條很溫柔。', '不管做了多少，我都在這裡。'],
    np_kuri:['我想到一個新物種：會把心事藏在尾巴裡的那種！', '欸，你今天有吃飯嗎？我只是順便問。', '這週的扭蛋運勢：普通，但是很可愛。', '打倒 Boss 了嗎？要我幫你喊加油嗎？'],
    np_pets:['今天的窗邊位置，已經幫你曬暖了。', '報告：兔兔區的草還有，但可以再多一點點。', '我們睡午覺的時候，夢到你了。', '摸摸頭這件事，每天都可以多做一次。']
  };
  /* ---------- 條件信件：達成某件事之後，NPC 會寄信來 ---------- */
  let mn = 0; const ML = (npcId, stat, gte, subject, body) => ({id:'mr6_' + (++mn), npcId, stat, gte, subject, body});
  const mailRules = [
    ML('np_lumi', 'questsDone', 10, '第十個印章', '你已經蓋了十個章了。我數過了，一個都沒少。今天想做什麼都可以，我陪你。'),
    ML('np_future', 'questsDone', 100, '一百件小事', '一百件事。那些你以為不算數的，全部都算。我就是由它們組成的。'),
    ML('np_kuri', 'bossesDefeated', 1, '欸！你打倒牠了！', '我就說吧！牠看起來很大，其實很怕你。下一隻我幫你取綽號。'),
    ML('np_pets', 'petCares', 30, '毛孩守護隊的感謝狀', '經過全員投票（尾巴搖了 20 下），我們決定頒給你「最可靠的人類」獎。附件：一根掉下來的毛。'),
    ML('np_pets', 'petCareDays', 30, '一個月的陪伴', '這個月每一天，我們都有被好好看見。我們會一直在家等你。'),
    ML('np_mori', 'crafted', 5, '工坊來信', '你的手越來越穩了。下次來，我教你一個新配方。'),
    ML('np_mori', 'recipesTried', 15, '工坊的牆', '牆上掛的配方，有一半是你做過的。我很驕傲（但我不會當面說）。'),
    ML('np_wren', 'expeditionsDone', 5, '圖書館的回信', '你的夥伴們帶回來的單字卡，我都幫你收進索引了。英文是慢慢住進身體裡的。'),
    ML('np_wren', 'tarotDexAll', 22, '關於塔羅的一本書', '你已經認識所有大牌了。圖書館的最上層有一本講小牌的書，我放在你的位子上了。'),
    ML('np_future', 'chainsDone', 1, '你走完了一條路', '第一條路走完的感覺，我到現在都還記得。不是因為很難，是因為你沒有放棄。'),
    ML('np_future', 'assets', 10000, '存款的那一天', '一萬元。我記得那天你看著數字，覺得好像真的可以。是真的可以。'),
    ML('np_lumi', 'moodCount', 14, '關於心情', '你這兩週把心情寫下來了。不管是雨天還是晴天，我都喜歡聽。'),
    ML('np_lumi', 'perksUnlocked', 3, '你變強了', '技能樹開始開花了。不是因為你很拼，是因為你每天都回來。'),
    ML('np_kuri', 'gachaPulls', 50, '扭蛋報告', '五十抽！我統計過了，你的運氣是「普通但很可愛」等級。這是稱讚。'),
    ML('np_kuri', 'ocCount', 15, '物種博物館', '你的 OC 已經多到可以開博物館了。我要當館長。不准拒絕。'),
    ML('np_future', 'loginDays', 60, '兩個月', '你回來了六十次。其中有幾次一定很累吧。謝謝你還是回來了。'),
    ML('np_wren', 'diaryCount', 10, '關於書寫', '寫下來的東西，會變成你的地圖。圖書館很樂意替你保管。'),
    ML('np_pets', 'buffsUsed', 5, '我們聞到點心了', '有人在用道具嗎？我們不是在暗示什麼，只是……點心罐的味道很好聞。'),
    ML('np_mori', 'materialsGot', 50, '素材堆成山了', '你撿回來的東西夠我做三個新爐子了。要不要來挑一個配方？'),
    ML('np_future', 'commissionsDelivered', 3, '你的作品被收下了', '三份作品，三個開心的人。你的畫是有人在等的。'),
    ML('np_lumi', 'resonanceDays', 7, '共鳴', '這週你每天都有和某個東西共鳴。我喜歡你相信直覺的樣子。'),
    ML('np_wren', 'questsUnlocked', 5, '新的書架', '你解鎖了好多新的任務。像是圖書館多開了幾個書架。慢慢逛。'),
    ML('np_kuri', 'fatesDone', 20, '氣球專家', '二十顆氣球！你是不是偷偷在收集？剩下的那些我幫你綁在窗邊了。'),
    ML('np_future', 'skillMax', 10, '專精', '有一項技能到 Lv.10 了。我現在還在用它，每天都在用。')
  ];

  /* ---------- 肯定語（既有資料夾各 +4，新資料夾 3 個） ---------- */
  let an = 0; const AF = t => ({id:'a6_' + (++an), text:t, fav:false});
  const affAdd = {
    af_money:['我的錢花在讓我安心的地方。', '委託的訊息一直穩穩地來。', '我可以存錢，也可以享受。', '金錢是我溫柔的後盾。'].map(AF),
    af_look:['我的臉看起來很放鬆、很乾淨。', '我穿著舒服的衣服，自在又好看。', '我喜歡今天的自己的樣子。', '我的身體值得被溫柔對待。'].map(AF),
    af_home:['我的房間涼爽、乾淨、安靜。', '每一個角落都站在我這邊。', '我的毛孩們在家裡都有自己舒服的位置。', '我住的地方讓我想待著。'].map(AF),
    af_family:['我的家人都平平安安的。', '每一隻毛孩都健康、被好好照顧。', '家裡的空氣是溫和的。', '我和家人之間有剛剛好的距離。'].map(AF),
    af_skill:['我每畫一張，手就更穩一點。', 'I am already fluent enough to enjoy English.', '我的作品值得被看見。', '我能把腦中的世界畫出來。'].map(AF),
    af_self:['我不需要證明自己才值得休息。', '低電量的我也是完整的我。', '我允許自己慢慢來。', '我是自己最可靠的夥伴。'].map(AF),
    af_boundary:['我可以晚一點回訊息。', '我的界線是溫柔的，也是清楚的。', '我只把能量給同頻的人。', '獨處是我給自己的禮物。'].map(AF)
  };
  const affFolders = [
    {id:'af6_create', name:'創作與靈感', color:'#F7A27C', items:['靈感一直都在，我只要打開門。', '我畫的世界是獨一無二的。', '完成比完美更重要，而我總是能完成。', '我的 OC 們都很喜歡被我畫出來。', '我每天都在變成更好的創作者。', '我的手知道下一條線要去哪裡。'].map(AF)},
    {id:'af6_rest', name:'身體與休息', color:'#6CC95A', items:['我的身體在休息的時候也在修復。', '睡覺是一件很重要的事，我允許自己好好睡。', '我喝水、吃飯、伸展，是在照顧我的夥伴。', '累了就停下來，這是聰明。', '我的身體一直在保護我，我謝謝它。', '今天的我已經做得夠多了。'].map(AF)},
    {id:'af6_dream', name:'睡眠與夢境', color:'#7F8CE0', items:['我一躺下就能放鬆。', '夜晚是安全的，我可以安心入睡。', '我的夢溫柔又清晰。', '我醒來的時候已經在想要的現實裡。', '每一晚都比前一晚睡得更好。', '我記得我的夢，它們在跟我說話。'].map(AF)}
  ];

  /* ---------- 籤詩（+12） ---------- */
  let sn = 12; const SL = (rank, text, advice, color) => ({id:'sl6_' + (++sn), rank, text, advice, color});
  const slips = [
    SL('大吉', '今天適合開始一件你一直想做的事。', '只做開頭的 5 分鐘。', '#FF7366'), SL('中吉', '有一個好消息正在慢慢走過來。', '先把手邊的一件小事收好。', '#FF9F45'),
    SL('小吉', '今天的運氣藏在毛孩身上。', '摸摸牠們，好運會沾到手上。', '#FFCF3F'), SL('吉', '你今天會被溫柔地對待。', '也溫柔地對待自己一次。', '#5CC24E'),
    SL('末吉', '雨會停，路會乾。', '今天先休息，明天再出發。', '#17C3AD'), SL('星吉', '星星今天站在你這邊。', '睡前看一眼窗外。', '#8189FF'),
    SL('月吉', '月亮說：慢一點沒關係。', '今天只做最重要的一件事。', '#7F8CE0'), SL('貓吉', '一隻黑貓幫你擋掉了今天的壞運氣。', '對牠說謝謝。', '#4A4468'),
    SL('森吉', '森林裡的樹都在替你加油。', '出門看一眼綠色的東西。', '#56BA5A'), SL('大吉', '你畫的下一張圖會很順。', '準備好喜歡的筆。', '#FF7366'),
    SL('中吉', '錢的流動今天很溫和。', '記一筆帳，對它說謝謝。', '#E3B52E'), SL('茶吉', '今天適合泡一杯茶，慢慢想事情。', '無糖紅茶或熱可可都好。', '#C48D3F')
  ];

  /* ---------- 塔羅：大牌補上共鳴類別，另加 56 張小阿爾克那 ---------- */
  const majorTags = ['shift', 'manifest', 'tarot', 'care', 'home', 'study', 'social', 'commission', 'body', 'write', 'money', 'money', 'dream', 'home', 'body', 'mind', 'shift', 'manifest', 'dream', 'art', 'write', 'crystal'];
  const suits = [
    ['權杖', 'Wands', 'flame', [
      ['新點子、創作的火花正在點燃', '靈感暫時卡住，時機還沒到', 'art'], ['規劃、看向更遠的地方', '計畫停在紙上，先選一步', 'study'], ['擴展、等待好消息回來', '進度延遲，回頭檢查一下', 'commission'],
      ['慶祝、安心的家', '過渡期的小小不安', 'home'], ['良性競爭、腦力激盪', '內耗太多，避開不必要的衝突', 'mind'], ['被看見、小小的勝利', '不需要掌聲也很好', 'art'],
      ['守住自己的立場', '累了，可以先休息', 'social'], ['快速推進、訊息正在到來', '放慢腳步，等一等', 'commission'], ['韌性、最後一哩路', '防備太重，允許自己求助', 'body'],
      ['手上的負擔太多', '放下一些、分出去', 'home'], ['好奇、新的嘗試', '三分鐘熱度，也沒關係', 'study'], ['熱情衝刺', '衝動之前先冷靜一下', 'body'],
      ['自信、溫暖的魅力', '自我懷疑，需要充電', 'art'], ['願景、領導自己的事業', '對自己要求太多', 'commission']]],
    ['聖杯', 'Cups', 'cup', [
      ['新的情感、被愛滋養', '先把自己的杯子倒滿', 'mind'], ['同頻的連結', '關係有點失衡，需要溝通', 'social'], ['友誼、一起慶祝', '社交疲勞，需要獨處', 'social'],
      ['沉思、重新評估', '重新打開心，接受邀請', 'mind'], ['失落，但仍有留下的', '走出低谷，看見還在的杯子', 'mind'], ['懷舊、童心', '活在現在這一刻', 'write'],
      ['很多選擇、很多想像', '釐清之後做一個選擇', 'shift'], ['離開不再滋養你的地方', '猶豫要不要離開，也可以再試一次', 'social'], ['願望實現（願望牌）', '真正的滿足來自內在', 'manifest'],
      ['家庭和樂、情感圓滿', '調整期待，就會看見溫暖', 'home'], ['溫柔的訊息、創意直覺', '情緒很敏感，先照顧自己', 'write'], ['浪漫的邀請、追隨心', '先看清楚再出發', 'social'],
      ['同理、直覺', '照顧別人太多，回來照顧自己', 'care'], ['情緒穩定、溫和的力量', '壓抑的情緒需要出口', 'mind']]],
    ['寶劍', 'Swords', 'sword', [
      ['清晰、突破', '想太多，先停一下', 'study'], ['兩難、暫時停下來', '資訊太多，需要做決定', 'mind'], ['心痛、釋放', '正在復原中', 'mind'],
      ['休息、修復', '準備好慢慢回來', 'care'], ['衝突、選擇值得的戰場', '和解的時候到了', 'social'], ['過渡、往平靜移動', '行李太重，放下一些', 'shift'],
      ['策略、另闢蹊徑', '坦誠會讓事情變簡單', 'study'], ['自我設限', '解開束縛，看見出口', 'mind'], ['焦慮、睡不著', '恐懼在縮小，天會亮', 'dream'],
      ['結束、谷底', '復原、重新站起來', 'care'], ['好奇、學習新東西', '分心了，回到一件事', 'english'], ['果斷、快速行動', '衝太快，慢一點', 'study'],
      ['清楚的界線', '太冷或太嚴格了，放軟一點', 'social'], ['理性、清晰的判斷', '有點固執，聽聽別的聲音', 'study']]],
    ['錢幣', 'Pentacles', 'gem', [
      ['新的機會、財富的種子', '機會還沒成熟', 'money'], ['平衡、同時處理很多事', '太忙了，排一下順序', 'money'], ['合作、技藝被肯定', '需要更多協作', 'commission'],
      ['穩定、存錢', '抓得太緊，放鬆一點', 'money'], ['匱乏感、辛苦的時刻', '走出困境，接受幫助', 'care'], ['給予與接受', '平衡付出與收穫', 'social'],
      ['耐心等待收成', '檢討一下、調整方向', 'money'], ['練功、專注技藝', '別被完美主義綁住', 'art'], ['自給自足、享受成果', '工作太多，記得休息', 'care'],
      ['長久的富足、家', '家裡的壓力需要被說出來', 'home'], ['學習新技能', '拖延，從最小的一步開始', 'study'], ['穩定前進', '有點停滯，動一下', 'body'],
      ['豐盛的滋養', '照顧太多人了', 'pets'], ['財務穩健、可靠', '對物質太執著', 'money']]]
  ];
  const rankName = ['王牌', '二', '三', '四', '五', '六', '七', '八', '九', '十', '侍者', '騎士', '皇后', '國王'];
  const rankEn = ['Ace', 'Two', 'Three', 'Four', 'Five', 'Six', 'Seven', 'Eight', 'Nine', 'Ten', 'Page', 'Knight', 'Queen', 'King'];
  const rankShort = ['A', '2', '3', '4', '5', '6', '7', '8', '9', '10', '侍', '騎', '后', '王'];
  const minors = []; let n = 22;
  suits.forEach(([zh, en, art, cards]) => cards.forEach(([up, rv, tag], i) => minors.push({n: n++, zh:`${zh}${rankName[i]}`, en:`${rankEn[i]} of ${en}`, up, rv, art, tag, rn:`${zh} ${rankShort[i]}`, minor:true})));

  /* ---------- OC 特質池（各 +8） ---------- */
  const traits = {
    hair:['墨黑色及腰直髮', '薄荷綠短捲髮', '銀白色長辮子', '夜藍色狼尾', '奶茶色蓬鬆短髮', '苔綠色編髮盤頭', '雪白色鮑伯頭', '紫灰色長捲髮'],
    species:['黑貓獸人', '苔蘚精靈', '貓頭鷹族', '水母人', '森林鹿族', '星砂人偶', '雨蛙族', '月兔族'],
    contrast:['看起來很高冷其實是社恐', '說話很毒但會偷偷餵流浪貓', '戰鬥力很強但怕黑', '學霸但完全不會做家事', '總是在睡覺卻什麼都知道', '超級溫柔但打牌從不放水', '很怕麻煩卻一直在幫別人', '外表可愛但是學院最強魔法師'],
    accessory:['黑貓造型髮夾', '舊式懷錶', '羽毛筆耳飾', '苔蘚小盆栽胸針', '月亮形狀的眼鏡鍊', '皮革書套', '提燈', '小小的水晶吊墜'],
    palette:['#2E2B45|#E8D9B0', '#4E7A5A|#F3EBD8', '#5B6BC0|#F2A3BE', '#3A3550|#B39CE6', '#C48D3F|#4A5A7A', '#7CB86A|#FFF3D6', '#1F2A44|#E3B52E', '#8C86A8|#FDC0C7'],
    scene:['暗夜學院的鐘樓', '苔蘚森林的小屋', '只賣熱可可的雲端咖啡館', '退潮時的夢貝殼灣', '月光溫室', '黑貓走過的屋頂', '舊書堆滿的閣樓', '雨天的星線郵局']
  };
  /* ---------- 行事曆快速範本 ---------- */
  const calTemplates = [
    {name:'兔兔換墊料', icon:'paw', preset:{title:'兔兔區換墊料＋補牧草', categoryId:'cc_pet', allDay:false, start:'18:00', end:'18:40', repeat:'weekly', repeatN:7}},
    {name:'清貓砂', icon:'paw', preset:{title:'清貓砂', categoryId:'cc_pet', allDay:false, start:'09:00', end:'09:20', repeat:'daily', repeatN:1}},
    {name:'交稿日', icon:'brush', preset:{title:'交稿日', categoryId:'cc_work', allDay:true, start:'', end:'', repeat:'none', repeatN:1}},
    {name:'發一張圖', icon:'image', preset:{title:'社群發一張圖', categoryId:'cc_oc', allDay:false, start:'20:00', end:'20:30', repeat:'weekly', repeatN:7}},
    {name:'新月許願', icon:'moon', preset:{title:'新月許願', categoryId:'cc_witch', allDay:false, start:'22:00', end:'22:30', repeat:'none', repeatN:1}},
    {name:'滿月淨化水晶', icon:'gem', preset:{title:'滿月淨化水晶', categoryId:'cc_witch', allDay:false, start:'22:00', end:'22:20', repeat:'none', repeatN:1}},
    {name:'洗頭日', icon:'drop', preset:{title:'洗頭＋吹乾', categoryId:'cc_self', allDay:false, start:'21:00', end:'21:40', repeat:'everyN', repeatN:2}},
    {name:'早點睡', icon:'bed', preset:{title:'關燈睡覺', categoryId:'cc_self', allDay:false, start:'23:30', end:'23:45', repeat:'daily', repeatN:1}}
  ];
  /* ---------- 毛孩（可以自己改名、拆組或合併） ---------- */
  const pets = [
    {id:'pt_cats', name:'貓咪們', kind:'貓', color:'#4A4468', icon:'paw', note:'', acts:['feed', 'water', 'clean', 'play']},
    {id:'pt_dogs', name:'狗狗們', kind:'狗', color:'#C48D3F', icon:'paw', note:'', acts:['feed', 'water', 'play', 'brush']},
    {id:'pt_rabbits', name:'兔兔區', kind:'兔子（Momo、Lingo 和大家）', color:'#F2A3BE', icon:'paw', note:'每週換墊料、補提摩西草', acts:['feed', 'water', 'clean', 'check']}
  ];
  /* ---------- 每日寶箱加料 ---------- */
  const chestAdd = [
    {id:'dc6_ink', type:'fragment', label:'夜墨水 ×2', amount:2, fragmentId:'fr_ink', weight:10}, {id:'dc6_page', type:'fragment', label:'舊書頁 ×2', amount:2, fragmentId:'fr_page', weight:10},
    {id:'dc6_moss', type:'fragment', label:'苔絨球 ×2', amount:2, fragmentId:'fr_moss', weight:10}, {id:'dc6_mint', type:'fragment', label:'薄荷葉 ×2', amount:2, fragmentId:'fr_mint', weight:10},
    {id:'dc6_cookie', type:'item', label:'幸運餅乾', amount:1, itemId:'it_cookie', weight:6}, {id:'dc6_tea', type:'item', label:'安神花草茶', amount:1, itemId:'it_tea', weight:5}
  ];
  return {achievements, prefixes, suffixes, subJobs, npcs, npcLines, mailRules, affAdd, affFolders, slips, majorTags, minors, traits, calTemplates, pets, chestAdd};
})());

/* ===================== 合併進預設存檔（新安裝） ===================== */
(function mergeV6(){
  const C = CONTENT_V6, D = DEFAULT_STATE;
  C.majorTags.forEach((t, i) => { if (TAROT[i]) TAROT[i].tag = t; });
  TAROT.push(...C.minors);
  D.links = {res:null, buffs:[], open:null, chainsDone:[], mailSent:[], seen:{}, moodHint:null, carry:''};
  D.bag = {it_cookie:1, it_tea:1}; D.petCare = {day:'', done:{}};
  D.pets = C.pets; D.itemDefs = C.items; D.questChains = C.chains; D.mailRules = C.mailRules; D.calTemplates = C.calTemplates;
  D.meta.recentApps = []; D.meta.hubLast = {};
  Object.assign(D.rules, {tagDrop:20, resonanceExp:50, resonanceBells:20, secSkillRate:.4, petBells:15});
  D.rules.dailyChest.push(...C.chestAdd);
  D.fragments.push(...C.fragments);
  D.lifeSkills.forEach(s => { const p = C.skillPatch[s.id]; if (p){ s.tags = p.tags; s.perks = p.perks; } });
  D.lifeSkills.push(...C.skills);
  D.quests.forEach(q => { const p = C.chainPatch[q.id]; if (!p) return; Object.assign(q, {chain:p.chain, chainStep:p.chainStep, after:p.after, tags:p.tags}); if (p.autoTWD) q.subtasks.forEach((s, i) => { if (p.autoTWD[i]) s.autoTWD = p.autoTWD[i]; }); });
  D.quests.push(...C.quests);
  D.shopItems.push(...C.shop);
  D.gachaMachines.forEach(m => { Object.assign(m, C.machinePatch[m.id] || {}); m.pool.push(...(m.id === 'universe_hint' ? C.hintAdd : m.id === 'reality_reward' ? C.rewardAdd : [])); });
  D.gachaMachines.push(...C.machines);
  D.fortuneWheel.wheels.forEach(w => (C.wheelAdd[w.id] || []).forEach(t => { if (!w.items.includes(t)) w.items.push(t); }));
  D.fortuneWheel.wheels.push(...C.wheels);
  D.craftingRecipes.push(...C.recipes); D.expeditions.push(...C.expeditions); D.fates.push(...C.fates); D.bosses.push(...C.bosses); D.guildBounties.push(...C.bounties);
  D.achievements.push(...C.achievements);
  D.titleParts.prefixes.push(...C.prefixes); D.titleParts.suffixes.push(...C.suffixes); D.titleParts.subJobs.push(...C.subJobs);
  D.mailbox.npcs.forEach(n => (C.npcLines[n.id] || []).forEach(t => n.pool.push(t))); D.mailbox.npcs.push(...C.npcs);
  D.affirmationFolders.forEach(f => f.items.push(...(C.affAdd[f.id] || []))); D.affirmationFolders.push(...C.affFolders);
  D.fortuneWheel.omikuji.slips.push(...C.slips);
  Object.entries(C.traits).forEach(([k, arr]) => { if (D.ocTraitPools[k]) arr.forEach(t => { if (!D.ocTraitPools[k].includes(t)) D.ocTraitPools[k].push(t); }); });
  D.stats = Object.assign({perksUnlocked:0, questsUnlocked:0, resonanceDays:0, buffsUsed:0, itemsGot:0, materialsGot:0, petCares:0, petCareDays:0, petFullDays:0, moodCount:0, careDone:0, diaryCount:0, incomeTx:0, commissionsDelivered:0, evQuests:0}, D.stats);
})();


