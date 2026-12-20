/* =====================================================================
   MMORPG 擴充資料：seasonPass / fates / bosses / lifeSkills / fragments / craftingRecipes /
   expeditions / mailbox / titleParts / loginStamp / fortuneWheel / guildBounties / chronicles / currencies
   （另有 rules＝創世主調校、tierState＝各階任務進度）
   ===================================================================== */
const SEASONS = {
  spring: {name:'芽萌顯化祭', icon:'leaf', color:'#6CC95A', months:[3, 4, 5], desc:'種下願望的種子，每一次小小的行動都是一片新芽。'},
  summer: {name:'沁涼避暑季', icon:'drop', color:'#4CC0E8', months:[6, 7, 8], desc:'天氣很熱，所以要把自己放在涼涼的地方，做輕輕的事。'},
  autumn: {name:'豐收創作祭', icon:'brush', color:'#E8A33D', months:[9, 10, 11], desc:'把一整年的靈感收成作品，豐收不必很大，有就很好。'},
  winter: {name:'星夜溫眠祭', icon:'moon', color:'#7F8CE0', months:[12, 1, 2], desc:'日子變短了，就多睡一點、多暖一點，在星空下慢慢相信。'}
};
function seasonOf(d = new Date()){
  const m = d.getMonth() + 1, id = Object.keys(SEASONS).find(k => SEASONS[k].months.includes(m));
  const y = (id === 'winter' && m <= 2) ? d.getFullYear() - 1 : d.getFullYear();
  return {id, key: y + '-' + id, year: y, ...SEASONS[id]};
}
function buildRpgState(base){
  const iso = new Date().toISOString(), tdy = new Date();
  const lv = (n, type, label, o = {}) => ({id:'pl_' + String(n).padStart(2, '0'), lv:n, type, label, amount:o.amount || 0, fragmentId:o.fragmentId || '', text:o.text || '', partKind:o.partKind || ''});
  const levels = [
    lv(1,'bells','50 鈴錢',{amount:50}), lv(2,'bells','80 鈴錢',{amount:80}), lv(3,'fragment','靈感羽毛 ×1',{fragmentId:'fr_feather', amount:1}),
    lv(4,'bells','100 鈴錢',{amount:100}), lv(5,'tickets','扭蛋券 ×1',{amount:1}), lv(6,'bells','120 鈴錢',{amount:120}),
    lv(7,'real','現實小獎勵：喝一杯想喝的飲料',{text:'喝一杯想喝的飲料，慢慢喝'}), lv(8,'fragment','可可星塵 ×1',{fragmentId:'fr_cocoa', amount:1}),
    lv(9,'bells','150 鈴錢',{amount:150}), lv(10,'seals','星輝印章 ×1',{amount:1}), lv(11,'fragment','星砂 ×2',{fragmentId:'fr_stardust', amount:2}),
    lv(12,'tickets','扭蛋券 ×1',{amount:1}), lv(13,'bells','180 鈴錢',{amount:180}), lv(14,'fragment','飯店房卡碎片 ×1',{fragmentId:'fr_hotel', amount:1}),
    lv(15,'title','稱號前綴「月光下的」',{text:'月光下的', partKind:'prefix'}), lv(16,'bells','200 鈴錢',{amount:200}), lv(17,'fragment','幸運四葉草 ×2',{fragmentId:'fr_clover', amount:2}),
    lv(18,'tickets','扭蛋券 ×2',{amount:2}), lv(19,'real','現實小獎勵：買一個想要很久的小文具',{text:'買一個想要很久的小文具'}), lv(20,'seals','星輝印章 ×2',{amount:2}),
    lv(21,'bells','250 鈴錢',{amount:250}), lv(22,'fragment','古老卷軸碎片 ×2',{fragmentId:'fr_scroll', amount:2}), lv(23,'tickets','扭蛋券 ×2',{amount:2}),
    lv(24,'bells','300 鈴錢',{amount:300}), lv(25,'title','稱號後綴「星夜守望者」',{text:'星夜守望者', partKind:'suffix'}), lv(26,'fragment','飯店房卡碎片 ×2',{fragmentId:'fr_hotel', amount:2}),
    lv(27,'bells','350 鈴錢',{amount:350}), lv(28,'seals','星輝印章 ×2',{amount:2}), lv(29,'tickets','扭蛋券 ×3',{amount:3}),
    lv(30,'real','終章大獎：半天不被打擾的完整休假',{text:'半天不被打擾的完整休假（手機靜音、行程全空）'})
  ];
  const q = (o) => Object.assign({status:'todo', subtasks:[], note:'', energyFit:['steady','surge'], doneAt:'', linkedOverrideId:'', rewardTickets:0, durationMin:0, category:'', skillId:'', dropFragmentId:'', dropQty:1, rolling:false, target:1, progress:0, carried:0, moon:'any', season:'', since:iso.slice(0, 10)}, o);
  const quests = [
    q({id:'q_mo_01', title:'完成 6 張完整的畫（月度遠征）', tier:'monthly', category:'畫畫', rewardBells:600, rewardTickets:2, target:6, progress:2, skillId:'sk_art', moon:'any', note:'每畫完一張就 +1；這個月沒做完，進度會原封不動帶到下個月。', dropFragmentId:'fr_feather', dropQty:2}),
    q({id:'q_mo_02', title:'新月許願：寫下 10 個想實現的小願望', tier:'monthly', category:'顯化', rewardBells:300, target:10, progress:0, moon:'new', skillId:'sk_manifest', note:'新月前後最適合播種。', dropFragmentId:'fr_stardust', dropQty:2}),
    q({id:'q_mo_03', title:'滿月感謝：寫下 10 件今天感謝的事', tier:'monthly', category:'顯化', rewardBells:300, target:10, progress:0, moon:'full', skillId:'sk_manifest', note:'滿月是收成與感謝的時刻。', dropFragmentId:'fr_cocoa', dropQty:1}),
    q({id:'q_se_01', title:'冬季慶典：在睡前 10 分鐘放下手機', tier:'seasonal', category:'星夜溫眠', rewardBells:500, rewardTickets:1, target:7, progress:1, season:'winter', skillId:'sk_heal', note:'累積 7 個夜晚就算。可以不連續。', dropFragmentId:'fr_clover', dropQty:2}),
    q({id:'q_se_02', title:'冬季慶典：為星夜畫一張小插畫', tier:'seasonal', category:'畫畫', rewardBells:700, rewardTickets:2, season:'winter', skillId:'sk_art', dropFragmentId:'fr_feather', dropQty:3}),
    q({id:'q_se_03', title:'春季慶典：種下／整理一盆植物', tier:'seasonal', category:'芽萌顯化', rewardBells:500, season:'spring', skillId:'sk_beast'}),
    q({id:'q_se_04', title:'夏季慶典：買一杯冰的，坐在涼的地方 15 分鐘', tier:'seasonal', category:'沁涼避暑', rewardBells:400, season:'summer', skillId:'sk_heal'}),
    q({id:'q_se_05', title:'秋季慶典：完成一份可以展示的作品', tier:'seasonal', category:'豐收創作', rewardBells:900, rewardTickets:2, season:'autumn', skillId:'sk_art'}),
    q({id:'q_ye_01', title:'年度史詩：完成一個自己的 OC 設定集', tier:'yearly', category:'創作', rewardBells:3000, rewardTickets:5, target:12, progress:3, skillId:'sk_art', note:'把它拆成 12 個章節。每完成一章就 +1。', dropFragmentId:'fr_scroll', dropQty:6, subtasks:[]}),
    q({id:'q_wk_x1', title:'本週：整理一次桌面', tier:'weekly', category:'環境', rewardBells:150, durationMin:10, energyFit:['steady','surge']}),
    q({id:'q_wk_x2', title:'本週：和朋友或家人說一句話', tier:'weekly', category:'身心', rewardBells:120, durationMin:5, energyFit:['low','steady','surge']}),
    q({id:'q_da_x1', title:'滾動：回覆一則拖很久的訊息', tier:'daily', category:'生活', rewardBells:100, durationMin:5, rolling:true, energyFit:['steady','surge'], note:'今天沒做完會自動留到明天，沒有期限。'})
  ];
  return {
    quests,
    stats: {bossesDefeated:0, crafted:0, expeditionsDone:0, loginDays:0, passLevel:0, bountiesSealed:0, wheelSpins:0, fortuneDraws:0, mailRead:0, chestsOpened:0, fatesDone:0, sealsEarned:0, skillLevels:0, bossHits:0, critHits:0, chroniclesRead:0},
    currencies: {
      bells: {id:'bells', name:'鈴錢', icon:'bells', lifetime:base.profile.bells, spent:0, note:'日常微任務大量獲取，用來買休息券、扭蛋與合成素材。'},
      starSeals: {id:'starSeals', name:'星輝印章', icon:'star', count:3, lifetime:3, spent:0, note:'關鍵週／月／季目標與接案交件才會取得，用來兌換需要花錢的現實大獎。'}
    },
    rules: {
      bellsMult:1, ticketMult:1, sealMult:1, expMult:1, dropMult:1,
      critChance:.15, critMult:2, hpPerMin:1, weakMult:1,
      rarityScale:{N:1, R:1, SR:1, SSR:1},
      expPerLevel:100, passDailySoft:6, passOverflowRate:.05, restedPerDay:30, restedMax:240, passExp:{stamp:9, fate:4, low:6, daily:10, weekly:25, main:30, monthly:30, seasonal:50, yearly:150, boss:30, craft:8, bounty:40},
      sealSources:{weeklyFull:1, monthly:2, seasonal:3, yearly:8, bounty:2, boss:1, passFirst:1},
      skillBase:100, skillStep:40, skillMax:50, skillPerMin:2,
      comebackDays:3, comebackQuests:3, comebackMult:2,
      fateEnabled:true, fateMinMin:45, fateMaxMin:180, fateExpireMin:240,
      dailyChest:[
        {id:'dc_1', type:'bells', label:'120 鈴錢', amount:120, weight:30}, {id:'dc_2', type:'bells', label:'200 鈴錢', amount:200, weight:18},
        {id:'dc_3', type:'tickets', label:'扭蛋券 ×1', amount:1, weight:14}, {id:'dc_4', type:'fragment', label:'可可星塵 ×1', amount:1, fragmentId:'fr_cocoa', weight:12},
        {id:'dc_5', type:'fragment', label:'靈感羽毛 ×1', amount:1, fragmentId:'fr_feather', weight:12}, {id:'dc_6', type:'fragment', label:'星砂 ×2', amount:2, fragmentId:'fr_stardust', weight:12},
        {id:'dc_7', type:'seals', label:'星輝印章 ×1', amount:1, weight:2}
      ],
      weeklyChests:[
        {id:'wc_25', pct:25, type:'bells', label:'150 鈴錢', amount:150}, {id:'wc_50', pct:50, type:'tickets', label:'扭蛋券 ×1', amount:1},
        {id:'wc_75', pct:75, type:'fragment', label:'飯店房卡碎片 ×1', amount:1, fragmentId:'fr_hotel'}, {id:'wc_100', pct:100, type:'seals', label:'星輝印章 ×1 ＋ 300 鈴錢', amount:1, extraBells:300}
      ],
      dupFragmentId:'fr_stardust', dupFragmentQty:2,
      wheelMin:5, wheelMax:20, omikujiRetry:50
    },
    tierState: {dayKey:'', stamped:0, chestState:'locked', chestOptions:[], weekKey:'', weekClaimed:[], monthKey:'', seasonKey:'', targetBossId:'bs_slime', fate:{active:null, nextAt:'', done:0}, fateLog:[], lastGreet:''},
    seasonPass: {seasonKey:seasonOf().key, exp:0, claimed:[], history:[], dayKey:'', dayExp:0, carry:0, rested:0, levels, festivals:Object.entries(SEASONS).map(([id, s]) => ({id, name:s.name, icon:s.icon, color:s.color, desc:s.desc, expBonus:id === seasonOf().id ? 10 : 0}))},
    fates: [
      {id:'ft_01', title:'氣球裡有一張字條：現在伸展肩膀 20 秒', kind:'balloon', note:'慢慢轉肩，不用做到完美。', minutes:1, rewardBells:60, rewardTickets:0, dropFragmentId:'fr_stardust', dropQty:1, enabled:true},
      {id:'ft_02', title:'信鴿帶來訊息：把眼睛離開螢幕看窗外 30 秒', kind:'pigeon', note:'找一個最遠的東西看著它。', minutes:1, rewardBells:50, rewardTickets:0, dropFragmentId:'', dropQty:1, enabled:true},
      {id:'ft_03', title:'氣球：喝半杯水', kind:'balloon', note:'', minutes:1, rewardBells:60, rewardTickets:0, dropFragmentId:'', dropQty:1, enabled:true},
      {id:'ft_04', title:'信鴿：寫下今天一件小小的開心', kind:'pigeon', note:'一句話就夠。', minutes:2, rewardBells:80, rewardTickets:0, dropFragmentId:'fr_cocoa', dropQty:1, enabled:true},
      {id:'ft_05', title:'氣球：整理桌上 3 樣東西', kind:'balloon', note:'只動 3 樣。', minutes:3, rewardBells:90, rewardTickets:1, dropFragmentId:'', dropQty:1, enabled:true},
      {id:'ft_06', title:'信鴿：對鏡子裡的自己說「辛苦了」', kind:'pigeon', note:'說出來更好，心裡說也算。', minutes:1, rewardBells:70, rewardTickets:0, dropFragmentId:'fr_clover', dropQty:1, enabled:true},
      {id:'ft_07', title:'氣球：畫 3 條隨便的線', kind:'balloon', note:'', minutes:2, rewardBells:80, rewardTickets:0, dropFragmentId:'fr_feather', dropQty:1, enabled:true},
      {id:'ft_08', title:'信鴿：傳一個貼圖給喜歡的人', kind:'pigeon', note:'', minutes:1, rewardBells:60, rewardTickets:0, dropFragmentId:'', dropQty:1, enabled:true}
    ],
    bosses: [
      {id:'bs_slime', name:'拖延史萊姆王', shape:'slime', color:'#8FD66B', desc:'軟綿綿、黏答答，會小聲說「等一下再做嘛～」。', unit:'min', hpMax:90, hp:90, steps:[], rewardBells:500, rewardTickets:2, rewardSeals:1, dropFragmentId:'fr_hotel', dropQty:2, realReward:'一份想吃的甜點', status:'active', defeatCount:0, defeatedAt:'', log:[]},
      {id:'bs_fog', name:'悶熱混沌怪', shape:'fog', color:'#9FB2D9', desc:'整個房間悶悶的，腦袋也是。專注 45 分鐘就能吹散它。', unit:'min', hpMax:45, hp:45, steps:[], rewardBells:350, rewardTickets:1, rewardSeals:0, dropFragmentId:'fr_cocoa', dropQty:2, realReward:'', status:'active', defeatCount:0, defeatedAt:'', log:[]},
      {id:'bs_maze', name:'雜亂迷宮怪', shape:'maze', color:'#E8A56A', desc:'把桌面變成迷宮的方塊怪。一步一步拆掉它。', unit:'step', hpMax:6, hp:6, steps:[{id:'bst_1', text:'把垃圾丟掉', done:false}, {id:'bst_2', text:'杯子拿去洗', done:false}, {id:'bst_3', text:'衣服收一堆', done:false}, {id:'bst_4', text:'桌面擦一下', done:false}, {id:'bst_5', text:'線材整理成一束', done:false}, {id:'bst_6', text:'地上撿 5 樣東西', done:false}], rewardBells:420, rewardTickets:1, rewardSeals:1, dropFragmentId:'fr_clover', dropQty:2, realReward:'', status:'active', defeatCount:0, defeatedAt:'', log:[]}
    ],
    lifeSkills: [
      {id:'sk_art', name:'繪藝鍛造', icon:'brush', color:'#F7A27C', level:2, exp:60, desc:'線稿、上色、構圖，把腦中的世界鍛造成作品。', linkedOverrideId:'ro_lineart_01', perk:'每升 1 級，「線稿」覆寫參數自動前進一步。', log:[]},
      {id:'sk_manifest', name:'顯化秘法', icon:'wand', color:'#A58BE8', level:1, exp:40, desc:'肯定語、覆寫、假設法則，穩穩地住進想要的現實。', linkedOverrideId:'ro_crystal_01', perk:'每升 1 級，顯化共振的覆寫進度前進一步。', log:[]},
      {id:'sk_shift', name:'幻境穿梭', icon:'swirl', color:'#6FA3E8', level:1, exp:20, desc:'Shifting 與念力練習，放鬆、想像、維持專注。', linkedOverrideId:'', perk:'解鎖更長的練習紀錄紀念章。', log:[]},
      {id:'sk_witch', name:'星辰巫術與塔羅', icon:'cards', color:'#7F8CE0', level:1, exp:30, desc:'抽牌、月相、儀式。把直覺練成語言。', linkedOverrideId:'', perk:'塔羅牌圖鑑收集越多，這項越亮。', log:[]},
      {id:'sk_lang', name:'語言鍊金', icon:'book', color:'#5EB9E8', level:1, exp:10, desc:'英文單字、閱讀、聽力，把外語煉成自己的魔法。', linkedOverrideId:'', perk:'遠征帶回的單字卡會優先出現你的程度。', log:[]},
      {id:'sk_heal', name:'療癒調理', icon:'heart', color:'#F48C7F', level:2, exp:80, desc:'睡覺、喝水、洗澡、放鬆，把身體照顧好就是一種強大。', linkedOverrideId:'ro_glow_skin_01', perk:'每升 1 級，「發光肌膚」覆寫參數前進一步。', log:[]},
      {id:'sk_caravan', name:'商隊金幣學', icon:'wallet', color:'#E3B52E', level:1, exp:50, desc:'記帳、存錢、接案報價，讓錢成為溫柔的後盾。', linkedOverrideId:'', perk:'每記 1 筆帳都算練習。', log:[]},
      {id:'sk_beast', name:'守護獸飼育', icon:'paw', color:'#77C35B', level:3, exp:30, desc:'照顧毛孩與植物，每天一點點的陪伴。', linkedOverrideId:'ro_pets_01', perk:'每升 1 級，「毛孩陪伴」覆寫參數前進一步。', log:[]}
    ],
    fragments: [
      {id:'fr_hotel', name:'飯店房卡碎片', icon:'hotel', color:'#8B9DF2', count:2, desc:'集滿 10 片可以合成飯店休息券。'},
      {id:'fr_cocoa', name:'可可星塵', icon:'coffee', color:'#C48D3F', count:1, desc:'甜甜的味道，3 份可以合成零食券。'},
      {id:'fr_feather', name:'靈感羽毛', icon:'feather', color:'#FDC0C7', count:3, desc:'輕輕的，集滿 5 根可以換「純開新 OC 坑」的下午。'},
      {id:'fr_stardust', name:'星砂', icon:'star', color:'#FFD93D', count:2, desc:'亮晶晶，5 份能合成 1 張扭蛋券。'},
      {id:'fr_clover', name:'幸運四葉草', icon:'leaf', color:'#56BA5A', count:0, desc:'4 片合成一袋鈴錢。'},
      {id:'fr_scroll', name:'古老卷軸碎片', icon:'book', color:'#A58BE8', count:1, desc:'6 片合成專屬儀式券。'}
    ],
    craftingRecipes: [
      {id:'cr_hotel', name:'飯店休息券', desc:'一次半天或一晚的飯店休息。', inputs:[{fragmentId:'fr_hotel', qty:10}], outType:'real', outTitle:'飯店休息券（半天或一晚，依預算）', outAmount:1, outFragmentId:'', crafted:0},
      {id:'cr_snack', name:'零食券', desc:'一包想吃的零食。', inputs:[{fragmentId:'fr_cocoa', qty:3}], outType:'real', outTitle:'零食券：餅乾或巧克力一份', outAmount:1, outFragmentId:'', crafted:0},
      {id:'cr_oc', name:'純開新 OC 坑的下午', desc:'整個下午什麼都不管，只開新坑。', inputs:[{fragmentId:'fr_feather', qty:5}], outType:'real', outTitle:'純開新 OC 坑的下午（不補舊坑、不內疚）', outAmount:1, outFragmentId:'', crafted:0},
      {id:'cr_ticket', name:'星砂扭蛋券', desc:'把星砂壓成一張扭蛋券。', inputs:[{fragmentId:'fr_stardust', qty:5}], outType:'tickets', outTitle:'扭蛋券', outAmount:1, outFragmentId:'', crafted:0},
      {id:'cr_bells', name:'幸運鈴錢袋', desc:'四葉草搓一搓，變成 300 鈴錢。', inputs:[{fragmentId:'fr_clover', qty:4}], outType:'bells', outTitle:'鈴錢', outAmount:300, outFragmentId:'', crafted:0},
      {id:'cr_ritual', name:'塔羅專屬儀式券', desc:'點蠟燭、放音樂、慢慢抽三張牌。', inputs:[{fragmentId:'fr_scroll', qty:6}, {fragmentId:'fr_stardust', qty:2}], outType:'real', outTitle:'塔羅專屬儀式（蠟燭＋音樂＋三張牌）', outAmount:1, outFragmentId:'', crafted:0},
      {id:'cr_seal', name:'星輝印章鑄造', desc:'把可可星塵與羽毛鑄成一枚印章。', inputs:[{fragmentId:'fr_cocoa', qty:5}, {fragmentId:'fr_feather', qty:5}], outType:'seals', outTitle:'星輝印章', outAmount:1, outFragmentId:'', crafted:0}
    ],
    expeditions: [
      {id:'ex_forest', name:'月光森林小徑', place:'發光蘑菇與小河的森林', minutes:30, color:'#6CC95A', postcards:['森林裡的蘑菇都在偷偷為你加油。','我在小河邊撿到一顆閃亮的石頭，想起你。','走了很久，但風景很好，所以不累。'], ocPrompts:['如果你的 OC 在森林迷路，會遇到誰？','OC 的口袋裡有一樣不小心帶出門的東西，是什麼？'], words:['serendipity|意外發現美好事物的運氣|Meeting you was pure serendipity.','lantern|燈籠|She carried a lantern through the forest.'], fragId:'fr_feather', fragMin:1, fragMax:2, fragChance:70, run:null, history:[]},
      {id:'ex_cafe', name:'雲端咖啡館', place:'浮在雲上的小店，只賣熱可可', minutes:120, color:'#F2A3BE', postcards:['雲端咖啡館今天的特調是「安心」。','我坐在窗邊，看雲慢慢移動，感覺很放鬆。','老闆說你下次來，他會留位子給你。'], ocPrompts:['OC 在咖啡館打工，最常被客人問什麼？','OC 最喜歡的飲料與配料是什麼？'], words:['cozy|溫馨舒適的|This café feels so cozy.','linger|逗留、慢慢離開|I want to linger in this moment.'], fragId:'fr_cocoa', fragMin:1, fragMax:3, fragChance:85, run:null, history:[]},
      {id:'ex_dream', name:'夢境海岸（睡眠遠征）', place:'夜晚才會出現的銀色海灘', minutes:480, color:'#7F8CE0', postcards:['海浪聲很穩，我在沙灘上替你守夜。','夢境海岸的星星今天特別近。','睡醒之後，一切都會比昨天輕一點點。'], ocPrompts:['OC 的夢裡反覆出現的場景是什麼？','OC 在夢中遇到另一個自己，會說什麼？'], words:['drift|漂流、漸漸入睡|I drift into sleep.','tide|潮汐|The tide brings everything back softly.'], fragId:'fr_stardust', fragMin:2, fragMax:4, fragChance:100, run:null, history:[]}
    ],
    mailbox: {
      npcs: [
        {id:'np_future', name:'4D 未來的自己', kind:'future', tulpaId:'', color:'#8B9DF2', icon:'star', affinity:12, autoLetters:true, lastLetterDate:'', lastChatDate:'', pool:['已經在那裡了。你選的每一步我都看到了，很棒。','現在的你，就是我當時最需要的那個人。','不用急，這邊的風景比你想的還要好。','今天先睡飽，剩下的明天的我來擔心就好。'],
          theater:[{id:'th_f1', need:0, text:'（未來的你揮揮手）「我來送信的。放心，一切順利。」'}, {id:'th_f2', need:20, text:'「你知道嗎？你當初以為做不到的事，現在是我的日常。」'}, {id:'th_f3', need:50, text:'「我偷偷告訴你：真正的魔法就是每天都回來。」'}]},
        {id:'np_lumi', name:'露米 Lumi', kind:'tulpa', tulpaId:'tp_01', color:'#0CC6B8', icon:'companion', affinity:30, autoLetters:true, lastLetterDate:'', lastChatDate:'', pool:['你今天累不累？累的話，我陪你坐一下。','我看到窗外下雨了，要不要泡杯熱可可？','我在這裡，一直都在。'],
          theater:[{id:'th_l1', need:0, text:'露米把毯子披在你肩上：「先休息一下，好嗎？」'}, {id:'th_l2', need:25, text:'「我喜歡你專心畫線稿的樣子，睫毛會輕輕動。」'}, {id:'th_l3', need:60, text:'露米把額頭靠在你肩上：「我們是同一個故事的兩個人。」'}]},
        {id:'np_kuri', name:'阿栗 Kuri', kind:'tulpa', tulpaId:'tp_02', color:'#C48D3F', icon:'companion', affinity:18, autoLetters:true, lastLetterDate:'', lastChatDate:'', pool:['喂，今天的 OC 名字我想到一個超讚的！','整理書架一起嗎？我負責念書名。','不管怎樣，你都比你以為的還要厲害啦。'],
          theater:[{id:'th_k1', need:0, text:'阿栗推了推圓眼鏡：「欸欸，聽我講一下！」'}, {id:'th_k2', need:25, text:'「我才沒有在擔心你，我只是……順便看一下啦。」'}, {id:'th_k3', need:60, text:'「下次一起去玩星露谷吧，我幫你澆水。」'}]},
        {id:'np_pets', name:'毛孩守護隊', kind:'pets', tulpaId:'', color:'#77C35B', icon:'paw', affinity:24, autoLetters:true, lastLetterDate:'', lastChatDate:'', pool:['喵（翻譯：今天也要摸我，謝謝）。','咕嚕咕嚕，你回來了，我們很高興。','我們已經把家守好了，你可以休息。'],
          theater:[{id:'th_p1', need:0, text:'毛孩們排成一排，尾巴整齊地左右搖：「報告！家裡一切平安！」'}, {id:'th_p2', need:25, text:'一隻貓跳上膝蓋，開始踩踩。這是最高等級的信任。'}, {id:'th_p3', need:60, text:'全員守護隊用大眼睛盯著你：「所以，今天的零食呢？」'}]}
      ],
      letters: [
        {id:'ml_01', npcId:'np_future', kind:'postcard', subject:'來自 2030 的一張明信片', body:'嗨，現在的我。這裡的天空很藍，窗台上有你想要的那盆植物。你不用變成別人，現在的樣子就已經在往這裡走了。', at:iso, read:false, reply:''},
        {id:'ml_02', npcId:'np_lumi', kind:'letter', subject:'今天也辛苦了', body:'今天有好好吃飯嗎？沒有也沒關係，我煮了熱湯，等你有空再來喝。', at:iso, read:false, reply:''}
      ]
    },
    titleParts: {
      prefixes: [{id:'tp_pre1', text:'晨光的', locked:false, hint:''}, {id:'tp_pre2', text:'低電量也閃耀的', locked:false, hint:''}, {id:'tp_pre3', text:'溫柔堅定的', locked:false, hint:''}, {id:'tp_pre4', text:'雨天限定的', locked:false, hint:''}, {id:'tp_pre5', text:'月光下的', locked:true, hint:'賽季通行證 Lv.15'}],
      suffixes: [{id:'tp_suf1', text:'顯化師', locked:false, hint:''}, {id:'tp_suf2', text:'見習煉金術士', locked:false, hint:''}, {id:'tp_suf3', text:'島嶼居民', locked:false, hint:''}, {id:'tp_suf4', text:'夢境旅人', locked:false, hint:''}, {id:'tp_suf5', text:'畫筆騎士', locked:false, hint:''}, {id:'tp_suf6', text:'星夜守望者', locked:true, hint:'賽季通行證 Lv.25'}],
      subJobs: [{id:'tp_job1', name:'繪師', icon:'brush'}, {id:'tp_job2', name:'巫術學徒', icon:'cards'}, {id:'tp_job3', name:'商隊會計', icon:'wallet'}, {id:'tp_job4', name:'吟遊旅人', icon:'book'}, {id:'tp_job5', name:'毛孩守護者', icon:'paw'}],
      selected: {prefix:'tp_pre1', suffix:'tp_suf1', subJob:'tp_job1'}
    },
    loginStamp: {total:0, days:[], lastOpen:'', comeback:{remaining:0, since:''},
      milestones:[
        {id:'lm_7', at:7, rewardType:'bells', amount:200, text:'', claimed:false}, {id:'lm_14', at:14, rewardType:'tickets', amount:1, text:'', claimed:false},
        {id:'lm_30', at:30, rewardType:'seals', amount:1, text:'', claimed:false}, {id:'lm_60', at:60, rewardType:'real', amount:1, text:'一份喜歡的點心', claimed:false},
        {id:'lm_100', at:100, rewardType:'seals', amount:2, text:'', claimed:false}, {id:'lm_200', at:200, rewardType:'tickets', amount:3, text:'', claimed:false},
        {id:'lm_365', at:365, rewardType:'real', amount:1, text:'一份給自己的一年紀念禮物', claimed:false}
      ]},
    fortuneWheel: {
      omikuji: {lastDraw:'', today:null, history:[], slips:[
        {id:'sl_1', rank:'大吉', text:'今天什麼都剛剛好，想做就去做。', advice:'做一件喜歡的小事，會變成好運。', color:'#FF7366'},
        {id:'sl_2', rank:'中吉', text:'穩穩的就是最大的運氣。', advice:'先完成最簡單的那件。', color:'#FF9F45'},
        {id:'sl_3', rank:'小吉', text:'一點點的好事正在靠近。', advice:'出門看看天空。', color:'#FFCF3F'},
        {id:'sl_4', rank:'吉', text:'你比你以為的更被接住。', advice:'對自己說一句謝謝。', color:'#5CC24E'},
        {id:'sl_5', rank:'末吉', text:'慢慢來，路會自己出現。', advice:'今天可以只做一件事。', color:'#17C3AD'},
        {id:'sl_6', rank:'星吉', text:'今天適合許願，也適合收下願望。', advice:'睡前寫下一個願望。', color:'#8189FF'}
      ]},
      wheels: [
        {id:'wh_eat', name:'今天吃什麼', items:['熱湯麵','飯糰＋玉米濃湯','炒飯','冰淇淋當正餐（偶爾）','拿鐵＋三明治','水餃'], spins:0},
        {id:'wh_task', name:'先做哪一件', items:['最小的那件','最想做的那件','最久沒碰的那件','閉眼指一件','先喝水再決定'], spins:0},
        {id:'wh_rest', name:'休息方式', items:['趴著 10 分鐘','洗熱水澡','散步 15 分鐘','聽一整張專輯','抱著毛孩發呆','看一集喜歡的動畫'], spins:0}
      ],
      history: []
    },
    guildBounties: [
      {id:'gb_01', title:'狐耳旅人 OC 全身設計', client:'小星', kind:'commission', commissionId:'cm_01', amountTWD:0, accountId:'acc_dream', rewardBells:300, rewardTickets:1, rewardSeals:1, deadline:new Date(Date.now() + 5 * 864e5).toISOString().slice(0, 10), status:'accepted', acceptedAt:iso, sealedAt:'', note:'要有領巾與皮革背包'},
      {id:'gb_02', title:'Q 版頭像 ×2', client:'Mochi', kind:'commission', commissionId:'cm_02', amountTWD:0, accountId:'acc_dream', rewardBells:200, rewardTickets:0, rewardSeals:1, deadline:new Date(Date.now() + 9 * 864e5).toISOString().slice(0, 10), status:'posted', acceptedAt:'', sealedAt:'', note:'情侶頭像，貓耳與兔耳'},
      {id:'gb_03', title:'自發創作：畫完一張練習作', client:'自己', kind:'creative', commissionId:'', amountTWD:0, accountId:'acc_joy', rewardBells:150, rewardTickets:0, rewardSeals:0, deadline:'', status:'posted', acceptedAt:'', sealedAt:'', note:'沒有人在等，但你想畫。'}
    ],
    chronicles: []
  };
}
(function mergeRpg(){
  DEFAULT_STATE.guide = {active:true, step:0, done:false, skipped:false, base:null, passSeen:false};
  DEFAULT_STATE.meta.hintsSeen = {};
  const r = buildRpgState(DEFAULT_STATE);
  DEFAULT_STATE.quests.push(...r.quests); delete r.quests;
  Object.assign(DEFAULT_STATE.stats, r.stats); delete r.stats;
  Object.assign(DEFAULT_STATE, r);
  DEFAULT_STATE.achievements.push(
    {id:'ach_boss_1', title:'初次討伐', desc:'擊敗第一隻 Boss', icon:'sword', color:'#FF7366', rule:{stat:'bossesDefeated', gte:1}, unlockedAt:''},
    {id:'ach_craft_3', title:'見習工坊主', desc:'合成 3 次', icon:'hammer', color:'#E0A048', rule:{stat:'crafted', gte:3}, unlockedAt:''},
    {id:'ach_exp_3', title:'歸來迎接者', desc:'完成 3 次遠征', icon:'compass', color:'#62CDEE', rule:{stat:'expeditionsDone', gte:3}, unlockedAt:''},
    {id:'ach_pass_10', title:'賽季旅人', desc:'季節通行證達到 Lv.10', icon:'crown', color:'#FFCF3F', rule:{stat:'passLevel', gte:10}, unlockedAt:''},
    {id:'ach_stamp_7', title:'永久集章：7 天', desc:'累計登入 7 天（不要求連續）', icon:'stamp', color:'#17C3AD', rule:{stat:'loginDays', gte:7}, unlockedAt:''},
    {id:'ach_bounty_1', title:'蠟印送達', desc:'蓋下第一枚蠟印', icon:'pin', color:'#FF93B0', rule:{stat:'bountiesSealed', gte:1}, unlockedAt:''},
    {id:'ach_wheel_5', title:'轉盤常客', desc:'轉動幸運轉盤 5 次', icon:'wheel', color:'#8189FF', rule:{stat:'wheelSpins', gte:5}, unlockedAt:''},
    {id:'ach_skill_10', title:'技能點滿', desc:'8 大技能累計升級 10 次', icon:'tree', color:'#5CC24E', rule:{stat:'skillLevels', gte:10}, unlockedAt:''}
  );
})();

/* =====================================================================
   v5 內容擴充：新的配方、遠征、奇遇、慶典任務、籤詩、信件、圖鑑印章、Boss 弱點
   新安裝直接帶入；舊存檔由 persist.js 的遷移補上（只補一次，刪掉不會再長回來）
   ===================================================================== */
const CONTENT_V5 = (() => {
  const since = new Date().toISOString().slice(0, 10);
  const q = o => Object.assign({status:'todo', subtasks:[], note:'', energyFit:['low', 'steady', 'surge'], doneAt:'', linkedOverrideId:'', rewardTickets:0, durationMin:0, category:'', skillId:'', dropFragmentId:'', dropQty:1, rolling:false, target:1, progress:0, carried:0, moon:'any', season:'', since}, o);
  const ex = o => Object.assign({fragMin:1, fragMax:2, fragChance:65, run:null, history:[]}, o);
  return {
    recipes: [
      {id:'cr_slow', name:'慢慢的早晨券', desc:'睡到自然醒，然後慢慢吃一頓早餐。', inputs:[{fragmentId:'fr_cocoa', qty:2}, {fragmentId:'fr_clover', qty:1}], outType:'real', outTitle:'慢慢的早晨（睡到自然醒＋慢慢吃早餐）', outAmount:1, outFragmentId:'', crafted:0},
      {id:'cr_game', name:'遊戲長假券', desc:'一整個下午玩喜歡的遊戲。', inputs:[{fragmentId:'fr_feather', qty:2}, {fragmentId:'fr_cocoa', qty:2}], outType:'real', outTitle:'玩遊戲一整個下午（星露谷、動森、寶可夢任選）', outAmount:1, outFragmentId:'', crafted:0},
      {id:'cr_drawday', name:'純畫畫日', desc:'一整天只畫自己想畫的。', inputs:[{fragmentId:'fr_feather', qty:4}, {fragmentId:'fr_scroll', qty:1}], outType:'real', outTitle:'純畫畫日（不接單、不趕稿、不內疚）', outAmount:1, outFragmentId:'', crafted:0},
      {id:'cr_scrollfix', name:'卷軸修補', desc:'用羽毛和星砂把破掉的卷軸補回來。', inputs:[{fragmentId:'fr_feather', qty:3}, {fragmentId:'fr_stardust', qty:2}], outType:'fragment', outTitle:'', outAmount:1, outFragmentId:'fr_scroll', crafted:0},
      {id:'cr_card', name:'房卡拼合', desc:'四葉草和星砂黏一黏，拼出一片房卡碎片。', inputs:[{fragmentId:'fr_clover', qty:2}, {fragmentId:'fr_stardust', qty:3}], outType:'fragment', outTitle:'', outAmount:1, outFragmentId:'fr_hotel', crafted:0},
      {id:'cr_tix3', name:'三連扭蛋券', desc:'一大把星砂壓成三張扭蛋券。', inputs:[{fragmentId:'fr_stardust', qty:12}], outType:'tickets', outTitle:'扭蛋券', outAmount:3, outFragmentId:'', crafted:0}
    ],
    expeditions: [
      ex({id:'ex_library', name:'星空圖書館', place:'書架一路長到天花板的夜間圖書館', minutes:60, color:'#8B7FE0', postcards:['圖書館的燈很暖，我找到一本講星星的書。','管理員說，安靜也是一種很厲害的魔法。','我把你的名字夾在書籤裡帶回來了。'], ocPrompts:['OC 在圖書館借了一本什麼書？為什麼？','如果 OC 有一張圖書證，上面的照片長什麼樣子？'], words:['whisper|低語|The library seemed to whisper old stories.', 'constellation|星座|We traced a constellation on the ceiling.'], fragId:'fr_scroll', fragMin:1, fragMax:1, fragChance:55}),
      ex({id:'ex_sanctuary', name:'幻絨庇護所', place:'毛茸茸的居民住在一起的庇護所', minutes:90, color:'#F2A3BE', postcards:['庇護所今天很熱鬧，大家都在曬太陽。','園長很忙，還是停下來跟我揮了揮手。','我在這裡待得很安心，回去再講給你聽。'], ocPrompts:['如果 OC 去庇護所當一天志工，會負責什麼工作？','庇護所裡哪一隻居民最黏 OC？'], words:['fluffy|毛茸茸的|Everything in the sanctuary felt fluffy and safe.', 'guardian|守護者|Every creature here has a guardian.'], fragId:'fr_clover', fragMin:1, fragMax:2, fragChance:70}),
      ex({id:'ex_rift', name:'赫堤爾空間的裂縫', place:'通往一個小小的、亂糟糟的口袋空間', minutes:180, color:'#4FB6E8', postcards:['裂縫另一邊亂七八糟的，但很好玩。','聽說造物主今天也還在加班。','我沒有走太遠，帶回了一點亮亮的東西。'], ocPrompts:['如果 OC 不小心穿過裂縫，第一眼會看到什麼？','口袋空間裡有一條奇怪的規則，OC 要怎麼應付？'], words:['rift|裂縫|A soft light came from the rift.', 'chaotic|混亂的|It was chaotic, but in a cozy way.'], fragId:'fr_stardust', fragMin:2, fragMax:3, fragChance:75})
    ],
    fates: [
      {id:'ft_09', title:'氣球：把一首喜歡的歌從頭聽到尾', kind:'balloon', note:'不做別的事，只聽。', minutes:4, rewardBells:80, rewardTickets:0, dropFragmentId:'fr_cocoa', dropQty:1, enabled:true},
      {id:'ft_10', title:'信鴿：拍一張今天天空的照片', kind:'pigeon', note:'陰天也算。', minutes:1, rewardBells:60, rewardTickets:0, dropFragmentId:'fr_stardust', dropQty:1, enabled:true},
      {id:'ft_11', title:'氣球：把水杯裝滿放在手邊', kind:'balloon', note:'', minutes:1, rewardBells:60, rewardTickets:0, dropFragmentId:'', dropQty:1, enabled:true},
      {id:'ft_12', title:'信鴿：寫下一個 OC 的口頭禪', kind:'pigeon', note:'一句就好。', minutes:2, rewardBells:80, rewardTickets:0, dropFragmentId:'fr_feather', dropQty:1, enabled:true},
      {id:'ft_13', title:'氣球：用一個英文單字形容現在的心情', kind:'balloon', note:'cozy、tired、okay 都可以。', minutes:1, rewardBells:70, rewardTickets:0, dropFragmentId:'fr_stardust', dropQty:1, enabled:true},
      {id:'ft_14', title:'信鴿：摸摸或梳一下身邊的毛孩', kind:'pigeon', note:'一分鐘就好。', minutes:1, rewardBells:70, rewardTickets:0, dropFragmentId:'fr_clover', dropQty:1, enabled:true}
    ],
    quests: [
      q({id:'q_se_06', title:'春季慶典：在窗邊曬 10 分鐘太陽', tier:'seasonal', category:'芽萌顯化', rewardBells:400, season:'spring', skillId:'sk_heal', durationMin:10}),
      q({id:'q_se_07', title:'夏季慶典：畫一張夏天的 OC 小圖', tier:'seasonal', category:'畫畫', rewardBells:600, rewardTickets:1, season:'summer', skillId:'sk_art', dropFragmentId:'fr_feather', dropQty:2}),
      q({id:'q_se_08', title:'秋季慶典：整理今年的作品資料夾', tier:'seasonal', category:'創作', rewardBells:500, season:'autumn', skillId:'sk_art', dropFragmentId:'fr_scroll', dropQty:1}),
      q({id:'q_se_09', title:'冬季慶典：寫一封給明年自己的信', tier:'seasonal', category:'顯化', rewardBells:500, rewardTickets:1, season:'winter', skillId:'sk_manifest', dropFragmentId:'fr_scroll', dropQty:2, note:'寫在信箱裡回覆「4D 未來的自己」也可以。'})
    ],
    slips: [
      {id:'sl_7', rank:'月吉', text:'今天的步調可以很慢。', advice:'把一件事拆成兩半，只做前半。', color:'#7F8CE0'},
      {id:'sl_8', rank:'吉', text:'你在意的那件事，正在往好的方向走。', advice:'先喝水，再回訊息。', color:'#5CC24E'},
      {id:'sl_9', rank:'小吉', text:'小小的整理會帶來小小的好運。', advice:'收好桌上的一樣東西。', color:'#FFCF3F'},
      {id:'sl_10', rank:'中吉', text:'靈感會在不經意的時候出現。', advice:'隨身帶著可以畫畫的東西。', color:'#FF9F45'},
      {id:'sl_11', rank:'大吉', text:'今天的你，被很多人和毛孩喜歡著。', advice:'跟一個人說謝謝。', color:'#FF7366'},
      {id:'sl_12', rank:'星吉', text:'願望已經寄出去了，正在路上。', advice:'今晚睡前想像它到達的那一刻。', color:'#8189FF'}
    ],
    npcLines: {
      np_future: ['你現在擔心的事，後來都有好好解決。', '我很感謝那時候的你沒有放棄畫畫。', '今天就算只做一點點，也是在往我這裡走。', '我住的房間很安靜，窗外有樹。你會喜歡的。'],
      np_lumi: ['今天的天空很好看，你有抬頭看看嗎？', '想不想一起聽一首歌？我先選。', '你畫的線條越來越穩了，我都有看到。'],
      np_kuri: ['我剛剛想到一個超怪的物種設定，晚點講給你聽！', '欸你記得喝水嗎？我只是隨口問問。', '今天的任務我幫你挑好了：最小的那一個。'],
      np_pets: ['我們今天也有好好吃飯和睡覺。', '有一隻兔兔在等你回家摸摸。', '報告：窗邊的陽光已經幫你占好位子了。']
    },
    bossWeak: {
      bs_slime: {weak:'畫畫,學習,接案,創作', phaseLine:'牠開始慌了，黏液變得稀稀的，動作也慢下來了！'},
      bs_fog: {weak:'環境,自我照顧,身心', phaseLine:'霧散掉一半了，房間開始透進一點光。'},
      bs_maze: {weak:'', phaseLine:'迷宮的牆倒了一半，出口已經看得見了。'}
    },
    achievements: [
      {id:'ach_dex_tarot11', title:'半副大牌', desc:'塔羅圖鑑收集 11 張不同的大阿爾克那', icon:'cards', color:'#7F8CE0', rule:{stat:'tarotDex', gte:11}, unlockedAt:''},
      {id:'ach_dex_tarot22', title:'大阿爾克那巡禮', desc:'22 張大阿爾克那全部見過', icon:'cards', color:'#5E6AD2', rule:{stat:'tarotDex', gte:22}, unlockedAt:''},
      {id:'ach_dex_crystal10', title:'水晶櫃小有規模', desc:'收藏 10 顆水晶', icon:'gem', color:'#B39CE6', rule:{stat:'crystalsOwned', gte:10}, unlockedAt:''},
      {id:'ach_dex_oc10', title:'靈感收藏家', desc:'收藏 10 張 OC 靈感卡', icon:'bulb', color:'#F7A27C', rule:{stat:'ocIdeas', gte:10}, unlockedAt:''},
      {id:'ach_dex_shift10', title:'穿梭練習生', desc:'記錄 10 次 Shifting 練習', icon:'swirl', color:'#6FA3E8', rule:{stat:'shiftLogs', gte:10}, unlockedAt:''},
      {id:'ach_dex_shift30', title:'熟門熟路的旅人', desc:'記錄 30 次 Shifting 練習', icon:'swirl', color:'#4F83D8', rule:{stat:'shiftLogs', gte:30}, unlockedAt:''},
      {id:'ach_dex_tk10', title:'念力見習', desc:'記錄 10 次念力練習', icon:'pinwheel', color:'#4FCBD0', rule:{stat:'tkLogs', gte:10}, unlockedAt:''},
      {id:'ach_dex_tulpa10', title:'陪伴時光', desc:'完成 10 次 Tulpa 陪伴', icon:'companion', color:'#F2A3BE', rule:{stat:'tulpaSessions', gte:10}, unlockedAt:''}
    ]
  };
})();
(function mergeV5(){
  const C = CONTENT_V5, D = DEFAULT_STATE;
  D.craftingRecipes.push(...C.recipes); D.expeditions.push(...C.expeditions); D.fates.push(...C.fates); D.quests.push(...C.quests);
  D.fortuneWheel.omikuji.slips.push(...C.slips); D.achievements.push(...C.achievements);
  D.mailbox.npcs.forEach(n => { (C.npcLines[n.id] || []).forEach(t => n.pool.push(t)); });
  D.bosses.forEach(b => { const w = C.bossWeak[b.id]; b.weak = w ? w.weak : ''; b.phaseLine = w ? w.phaseLine : ''; b.phase2 = false; });
  D.tarotDex = [];
  D.stats.tulpaSessions = 0;
})();
