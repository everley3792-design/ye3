'use strict';
/* =====================================================================
   Lifa OS · Data Model
   ---------------------------------------------------------------------
   所有實體：穩定字串 id + ISO-8601 時間戳記，可直接映射 Room Entity。
   profile            使用者檔案（暱稱、能量檔位、鈴錢、扭蛋券、資產基準、社交電量、心理性別光譜）
   settings           顯示主題 / 音效 / 冷靜鎖 / 每週支出警戒 / 隱私 PIN
   stats              成就判定用的累積計數器
   realityDomains     顯化領域（可 CRUD）           → RealityDomainEntity
   realityOverrides   覆寫參數（domainId 外鍵）      → RealityOverrideEntity
   manifestLogs       每次「立即覆寫至現實」的紀錄
   shiftingScripts / shiftingAnchors / shiftingMethods / shiftingLogs
   telekinesisLogs    念力練習紀錄
   tarotHistory       抽牌紀錄；tarotDeckNotes {cardNo: note}
   rituals / ritualChecks  巫術儀式與打卡
   tulpas / wonderland{scenes, dialogues}
   quests             任務（tier: daily|weekly|main|low；status: todo|done|later）
   timers             番茄鐘 / 5 分鐘啟動鐘 / 生活計時卡（endAt 持久化，重整後仍在倒數）
   shopItems / coolingVault / redemptions
   gachaMachines{pool[]} / gachaHistory
   affirmationFolders{items[]} / affirmationConfig
   calendarCategories / calendarEvents
   accounts / transactions / ledgerCategories / commissions
   selfCareTiers{steps[]} / moodLogs / privateDiary
   ocIdeas / ocTraitPools / crystals / achievements
   ===================================================================== */

const pad2 = n => String(n).padStart(2, '0');
const toYMD = d => `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;
const SYNODIC = 29.530588853;
function moonAgeOf(date){
  const t = new Date(date); t.setHours(12, 0, 0, 0);
  const days = (t.getTime() - Date.UTC(2000, 0, 6, 18, 14)) / 864e5;
  return ((days % SYNODIC) + SYNODIC) % SYNODIC;
}
function nextMoonDate(from, kind){ // kind: 'new' | 'full'
  const d = new Date(from);
  for (let i = 0; i < 40; i++){
    const a = moonAgeOf(d);
    if (kind === 'new' ? a < 1 : (a >= 14.765 && a < 15.765)) return toYMD(d);
    d.setDate(d.getDate() + 1);
  }
  return toYMD(from);
}

/* ---------- 22 張大阿爾克那 ---------- */
const TAROT = [
  {n:0, zh:'愚者', en:'The Fool', up:'新的開始、自由、輕盈地跨出第一步', rv:'猶豫、害怕未知；舊劇本想把你留在原地', art:'leaf'},
  {n:1, zh:'魔術師', en:'The Magician', up:'意志顯化、資源齊備、我說了就算', rv:'能量分散、懷疑自己的力量', art:'wand'},
  {n:2, zh:'女祭司', en:'The High Priestess', up:'直覺、內在知曉、潛意識正在回應', rv:'忽略內在聲音、資訊還在霧裡', art:'moon'},
  {n:3, zh:'皇后', en:'The Empress', up:'豐盛、滋養、美與感官的富足', rv:'過度付出、自我照顧不足', art:'heart'},
  {n:4, zh:'皇帝', en:'The Emperor', up:'秩序、穩定、清楚溫柔的界線', rv:'控制過度、變得僵硬', art:'shield'},
  {n:5, zh:'教皇', en:'The Hierophant', up:'學習、傳承、建立屬於自己的信念體系', rv:'打破框架、改寫規則', art:'book'},
  {n:6, zh:'戀人', en:'The Lovers', up:'同頻連結、價值一致的選擇', rv:'價值拉扯、猶豫不決', art:'heart'},
  {n:7, zh:'戰車', en:'The Chariot', up:'意志前進、掌握方向、勝利', rv:'方向分散、需要重新對焦', art:'star'},
  {n:8, zh:'力量', en:'Strength', up:'溫柔的勇氣、內在的穩定力量', rv:'自我懷疑、壓抑情緒', art:'flame'},
  {n:9, zh:'隱者', en:'The Hermit', up:'獨處內省、靈魂之燈指引', rv:'過度孤立、暫時迷路', art:'bulb'},
  {n:10, zh:'命運之輪', en:'Wheel of Fortune', up:'轉機、好運開始循環', rv:'短暫低潮、抗拒改變', art:'refresh'},
  {n:11, zh:'正義', en:'Justice', up:'平衡、因果、清晰的決定', rv:'失衡、逃避面對', art:'target'},
  {n:12, zh:'吊人', en:'The Hanged Man', up:'換個角度、暫停、臣服', rv:'停滯、無謂的犧牲', art:'drop'},
  {n:13, zh:'死神', en:'Death', up:'舊劇本退場、結束與重生', rv:'抗拒結束、拖延轉變', art:'leaf'},
  {n:14, zh:'節制', en:'Temperance', up:'調和、耐心、溫和療癒', rv:'失衡、過量', art:'drop'},
  {n:15, zh:'惡魔', en:'The Devil', up:'看見執著與慾望，溫柔覺察', rv:'解開束縛、重獲自由', art:'lock'},
  {n:16, zh:'高塔', en:'The Tower', up:'舊結構崩解、突破性頓悟', rv:'害怕改變、延遲重建', art:'bolt'},
  {n:17, zh:'星星', en:'The Star', up:'希望、療癒、願望正在顯化', rv:'失去信心、需要充電', art:'star'},
  {n:18, zh:'月亮', en:'The Moon', up:'潛意識、夢境、直覺訊息', rv:'迷霧散去、恐懼被看清', art:'moon'},
  {n:19, zh:'太陽', en:'The Sun', up:'喜悅、成功、滿滿生命力', rv:'暫時陰天，喜悅延後抵達', art:'sun'},
  {n:20, zh:'審判', en:'Judgement', up:'覺醒、內在召喚、重新開始', rv:'自我批判、遲疑回應', art:'bell'},
  {n:21, zh:'世界', en:'The World', up:'完成、圓滿、進入新階段', rv:'差臨門一腳、尚未收尾', art:'globe'}
];

const PALETTE = ['#0CC6B8','#56BA5A','#9DFFB0','#81F1F7','#C48D3F','#FDC0C7','#FFF563','#8B9DF2','#F7A48B','#B8A7E8','#7FCBEA','#E8C27A'];

function buildDefaultState(){
  const base = new Date();
  const at = (d = 0, h = 9, m = 0) => { const x = new Date(base); x.setDate(x.getDate() + d); x.setHours(h, m, 0, 0); return x.toISOString(); };
  const ymd = (d = 0) => { const x = new Date(base); x.setDate(x.getDate() + d); return toYMD(x); };
  const created = at(0, 6, 0);
  const ro = (id, domainId, label, unit, min, max, step, cur, tgt, oldStory3D, assumed4D, affirmation, extra = {}) =>
    ({ id, domainId, label, unit, min, max, step, currentValue: cur, targetValue: tgt, oldStory3D, assumed4D, affirmation, view: '4D', anchorDate: '', updatedAt: created, ...extra });

  const transactions = [
    {id:'tx_01', type:'income', amount:500, category:'委託收入', accountId:'acc_dream', at:at(-6,20,10), note:'狐耳旅人 OC 定金', tags:['接案'], mood:'平穩'},
    {id:'tx_02', type:'expense', amount:380, category:'毛孩飼料', accountId:'acc_safe', at:at(-5,15,30), note:'貓乾糧 2kg + 兔子提摩西草', tags:['毛孩'], mood:'平穩'},
    {id:'tx_03', type:'expense', amount:260, category:'貓砂墊料', accountId:'acc_safe', at:at(-4,11,0), note:'豆腐砂 3 包', tags:['毛孩'], mood:'平穩'},
    {id:'tx_04', type:'expense', amount:65, category:'快樂零食', accountId:'acc_joy', at:at(-3,16,40), note:'半糖珍奶，那天真的很累', tags:['療癒'], mood:'鬱期買快樂'},
    {id:'tx_05', type:'expense', amount:45, category:'餐飲', accountId:'acc_joy', at:at(-2,22,5), note:'宵夜泡麵加蛋', tags:[], mood:'平穩'},
    {id:'tx_06', type:'income', amount:300, category:'OC 販售', accountId:'acc_dream', at:at(-1,13,20), note:'貼圖風 OC 小頭像', tags:['接案'], mood:'平穩'},
    {id:'tx_07', type:'expense', amount:30, category:'快樂零食', accountId:'acc_joy', at:at(-1,21,15), note:'突然很想喝的柚子氣泡水', tags:[], mood:'躁期衝動'},
    {id:'tx_08', type:'expense', amount:40, category:'繪畫材料', accountId:'acc_safe', at:at(0,8,30), note:'自動筆芯', tags:['畫畫'], mood:'平穩'}
  ];
  const net = transactions.reduce((s, t) => s + (t.type === 'income' ? t.amount : t.type === 'expense' ? -t.amount : 0), 0);
  const nextNew = nextMoonDate(base, 'new'), nextFull = nextMoonDate(base, 'full');

  return {
    meta: { schemaVersion: 1, createdAt: created, updatedAt: created, lastDay: ymd(0), unseenStamps: 0 },
    profile: {
      id: 'me', nickname: 'Everley', avatar: '', avatarColor: '#0CC6B8',
      genderSpectrum: 50, genderImage: 'gi_soft',
      genderImages: [
        {id:'gi_soft', name:'柔和花園系', color:'#FDC0C7'},
        {id:'gi_neutral', name:'中性森林系', color:'#9DFFB0'},
        {id:'gi_sharp', name:'俐落夜空系', color:'#8B9DF2'}
      ],
      energyMode: 'steady', bells: 1280, tickets: 3,
      assetBaseTWD: 1000 - net, savingsGoalTWD: 5000, socialBattery: 64, mainQuestId: 'q_main_01'
    },
    settings: {
      theme: 'morning', sound: true, voice: true, haptics: true, caseColor: '#3CC7B5', ambient: 'rain', notifyBrowser: false,
      weeklySpendLimitTWD: 1200, rewardBudgetWeekTWD: 500, fontScale: 'm', coolingWarnRatio: 0.8, coolingProtect: false, defaultCoolingHours: 24,
      pinEnabled: false, pin: '0000'
    },
    stats: { questsDone:0, lowDone:0, overrides:0, gachaPulls:0, ssrPulls:0, tarotDraws:0, pomodoros:0, starters:0, lv1Done:0, escapes:0, affReceived:0, forcingMin:0, coolingDone:0 },

    realityDomains: [
      {id:'d_look', name:'外貌與身體重塑', color:'#FDC0C7', icon:'heart'},
      {id:'d_money', name:'金錢與繪畫接案', color:'#C48D3F', icon:'bells'},
      {id:'d_home', name:'理想居所與家庭', color:'#0CC6B8', icon:'home'},
      {id:'d_mind', name:'智商學業與技能樹', color:'#81F1F7', icon:'book'},
      {id:'d_love', name:'戀愛人際與防護罩', color:'#F7A48B', icon:'shield'},
      {id:'d_spirit', name:'超自然與靈性天賦', color:'#8B9DF2', icon:'sparkle'}
    ],
    realityOverrides: [
      ro('ro_glow_skin_01','d_look','膚質淨化與光滑度','%',0,100,1,62,100,'毛孔悶塞、摸起來粗粗的','我的皮膚像剛洗完澡一樣乾淨細緻，摸起來柔滑','我的皮膚每天都更清透，這就是我自然的樣子。'),
      ro('ro_acne_01','d_look','粉刺痘痘清空','%',0,100,1,55,100,'下巴和額頭常冒小痘痘','我的臉乾淨平滑，起床照鏡子只看到透亮的皮膚','乾淨無瑕的皮膚是我的日常。'),
      ro('ro_tone_01','d_look','膚色均勻透亮','%',0,100,1,60,100,'膚色暗沉、看起來很疲倦','我的膚色均勻透亮，自帶淡淡好氣色','我天生就有好氣色。'),
      ro('ro_teeth_align_01','d_look','牙齒整齊・嘴凸視覺優化','%',0,100,1,48,100,'在意側臉的嘴型線條','我的側臉線條柔和俐落，笑起來牙齒整齊好看','我喜歡我的側臉與笑容。'),
      ro('ro_teeth_white_01','d_look','齒色亮白','%',0,100,1,58,100,'牙齒有點黃，笑的時候會想遮','我的牙齒乾淨亮白，大笑也很自在','我的笑容明亮又自在。'),
      ro('ro_breath_01','d_look','口氣清新','%',0,100,1,70,100,'擔心靠近別人說話','我的口氣一直清新，像剛喝完薄荷水','我隨時都清新舒服。'),
      ro('ro_nose_01','d_look','鼻翼與鼻樑立體感','%',0,100,1,45,100,'鼻翼有點寬、正面比較平','我的鼻樑線條清秀立體，鼻翼小巧','我的五官和諧又好看。'),
      ro('ro_face_firm_01','d_look','臉部緊緻度','%',0,100,1,57,100,'臉頰鬆鬆的、下顎線不明顯','我的臉部輪廓緊緻，下顎線乾淨','我的臉一天比一天緊緻。'),
      ro('ro_hair_root_01','d_look','髮根蓬鬆控油','%',0,100,1,50,100,'一天下來頭髮就扁塌出油','我的頭髮整天蓬鬆清爽，髮根輕盈','我的頭髮輕盈蓬鬆有空氣感。'),
      ro('ro_scalp_01','d_look','頭皮零屑零癢','%',0,100,1,64,100,'頭皮偶爾發癢、有小屑屑','我的頭皮健康清爽，不癢也沒有屑屑','我的頭皮乾淨舒服。'),
      ro('ro_pear_01','d_look','梨形身材比例協調','%',0,100,1,60,100,'在意下半身比例','我的身體線條柔和協調，穿什麼都好看','我喜歡我身體的曲線與比例。'),
      ro('ro_weight_01','d_look','目標體重','kg',30,120,0.1,60,55,'覺得身體很沉重','我的身體輕盈有力量，我舒服地住在自己身體裡','我的身體正處在讓我最舒服的狀態。'),
      ro('ro_gender_01','d_look','今日心理性別光譜','光譜',0,100,1,50,50,'被別人的期待框住','我今天的樣子完全由我決定，每一種形象都是真實的我','我是流動的、自由的，也是完整的。',{kind:'spectrum'}),

      ro('ro_savings_01','d_money','存款水位（假設）','NT$',0,100000,500,1000,50000,'帳戶常常見底、很沒安全感','我的帳戶穩穩躺著 NT$50,000，安全感非常厚實','錢喜歡我，也一直流向我。'),
      ro('ro_price_01','d_money','委託單價','NT$',0,10000,100,800,3000,'不敢開價、怕沒人買','我的委託單價 NT$3,000 起，客人開心又爽快地付款','我的作品值得好價格。'),
      ro('ro_ocprice_01','d_money','OC 設計單價','NT$',0,15000,100,1200,4500,'覺得自己的設計不夠好','我的 OC 設計一開單就被秒搶','我的創意很有價值。'),
      ro('ro_queue_01','d_money','排單數量','單',0,30,1,2,8,'擔心沒人來排單','我的排單表一直滿著，還有候補名單','委託自然又穩定地來到我身邊。'),
      ro('ro_reach_01','d_money','社群觸及','%',0,100,1,35,100,'發文常常沒什麼人看','每次發文都會被對的人看見與分享','我的作品自帶流量。'),
      ro('ro_fans_01','d_money','粉絲黏著度','%',0,100,1,40,100,'覺得大家很快就會忘記我','我的粉絲溫暖長情，常常期待我的新作','喜歡我的人會一直留下來。'),
      ro('ro_magnet_01','d_money','變現磁場','%',0,100,1,52,100,'喜歡的事情好像賺不了錢','我做喜歡的事，錢就自然流進來','創作就是我的財富管道。'),

      ro('ro_home_ac_01','d_home','房間恆溫冷氣與清爽空氣','%',0,100,1,85,100,'悶熱、沒有冷氣、空氣沉重','我的房間全年維持 23°C 乾爽清涼，帶著乾淨淡淡的木質與棉被香氣','我已經住在涼爽安靜、採光極好的乾淨空間裡。'),
      ro('ro_bath_01','d_home','大水壓穩定熱水浴室','%',0,100,1,60,100,'水壓小、熱水忽冷忽熱','我的浴室熱水穩定、水壓強勁，洗完整個人都被重置','每次洗澡都是一場舒服的充電。'),
      ro('ro_room_01','d_home','乾淨無漏水採光空間','%',0,100,1,55,100,'牆角潮濕、光線昏暗','我的空間乾爽明亮，早晨陽光灑在地板上','我住在明亮乾爽的家。'),
      ro('ro_floor_01','d_home','清爽地面與專屬繪圖桌','%',0,100,1,50,100,'東西堆在地上、沒有好好畫畫的位子','地面清爽好走，我有一張專屬的大繪圖桌和舒服的椅子','我的創作角落安靜又完美。'),
      ro('ro_pets_01','d_home','約 20 隻毛孩分區安全空間','%',0,100,1,58,100,'毛孩們擠在一起、空間不夠','貓、狗、兔各有寬敞安全的分區，乾淨又安心','我的毛孩們健康快樂、空間充足。'),
      ro('ro_petfood_01','d_home','毛孩飼料預算','NT$/月',0,20000,100,3000,8000,'擔心飼料錢不夠','每個月都有充足的飼料與醫療預算，還有餘裕','毛孩的需要總是被輕鬆滿足。'),
      ro('ro_dad_bro_01','d_home','爸爸與弟弟身心平穩','%',0,100,1,50,100,'家裡氣氛緊繃','爸爸和弟弟都平穩放鬆，家裡說話變得溫和','我的家人一天比一天平穩。'),
      ro('ro_mom_aunt_01','d_home','媽媽與阿姨平安順利歸來','%',0,100,1,60,100,'常常擔心她們','我已經在家門口迎接她們回來，大家平安、笑著一起吃飯','她們已經平安地回到我們身邊。',{anchorDate: ymd(90)}),

      ro('ro_focus_01','d_mind','學習專注與理解力','%',0,100,1,46,100,'讀書很快就分心','我一坐下就能專注，理解得又快又深','我的大腦清晰又好用。'),
      ro('ro_english_01','d_mind','英文能力','Lv',1,100,1,18,70,'只有國中基礎，看到英文就緊張','我能輕鬆讀懂英文文章，和外國朋友自在聊天','英文對我來說越來越自然。'),
      ro('ro_reading_01','d_mind','閱讀累積','本',0,100,1,3,24,'很久沒讀完一本書','我每個月都讀完好書，腦袋豐富又安靜','閱讀是我的日常享受。'),
      ro('ro_anatomy_01','d_mind','畫技・人體結構','%',0,100,1,42,100,'人體動態總是畫不對','我畫的人體自然有力量，動態一筆到位','我的手知道怎麼畫。'),
      ro('ro_lineart_01','d_mind','畫技・線稿','%',0,100,1,55,100,'線條抖、要重畫很多次','我的線稿乾淨流暢、粗細有呼吸感','我的線條穩定又好看。'),
      ro('ro_color_01','d_mind','畫技・色彩設計','%',0,100,1,50,100,'配色常常很髒','我的配色清新和諧，一眼就認得出是我','我有很好的色彩直覺。'),
      ro('ro_finish_01','d_mind','作品完成率','%',0,100,1,38,100,'很多草稿畫到一半','我輕鬆把作品畫完，資料夾裡全是完成品','我總是把喜歡的東西完成。'),

      ro('ro_match_01','d_love','吸引同頻且尊重邊界的關係','%',0,100,1,45,100,'害怕靠近的人會越界','我身邊都是同頻、溫柔又尊重邊界的人','我值得被溫柔且有分寸地愛著。'),
      ro('ro_filter_01','d_love','低社交電量過濾器','%',0,100,1,52,100,'不會拒絕、常被耗盡','我自然地只留下讓我舒服的連結，拒絕也很輕鬆','說不是我的權利，也是我的溫柔。'),
      ro('ro_accept_01','d_love','自我接納度','%',0,100,1,48,100,'常常覺得自己不夠好','我完整地接納現在的自己，也喜歡正在變化的自己','我本來就足夠好。'),

      ro('ro_sats_01','d_spirit','SATS 練習次數','次',0,365,1,12,100,'常常睡著前忘記想像','每晚入睡前，我都自然地活在願望實現的場景裡','我在睡前把現實寫好。'),
      ro('ro_noise_01','d_spirit','抗 3D 雜訊值','%',0,100,1,40,100,'被眼前現實影響心情','我清楚知道 3D 只是舊的倒影，我的假設才是真的','我只聽我的內在設定。'),
      ro('ro_tk_01','d_spirit','念力練習熟練度','%',0,100,1,20,100,'不確定自己做不做得到','紙風車在我的專注下穩穩轉動','我的意念清晰而有力量。'),
      ro('ro_crystal_01','d_spirit','巫術與水晶能量對應','%',0,100,1,35,100,'記不住水晶與儀式的對應','我對每一顆水晶的能量都瞭若指掌','我與水晶、月亮自然同頻。')
    ],
    manifestLogs: [
      {id:'ml_01', overrideId:'ro_home_ac_01', label:'房間恆溫冷氣與清爽空氣', value:85, unit:'%', statement:'我已經住在涼爽安靜、採光極好的乾淨空間裡。', at:at(-2,23,10)}
    ],

    shiftingScripts: [
      {id:'sc_01', folder:'日常療癒', title:'海邊小鎮的薄荷色咖啡店', world:'一座四季涼爽的海港小鎮', identity:'我是咖啡店二樓的駐店插畫家，也有自己的工作室', details:'清晨海風很涼，店裡養了三隻貓。我的房間有大窗戶、冷氣和一張超大的繪圖桌。鎮上的人都很溫柔、不會打擾彼此。', updatedAt:at(-10)},
      {id:'sc_02', folder:'奇幻', title:'星辰魔法學院', world:'漂浮在雲海上的魔法學院', identity:'我是植物與幻獸照護科的學生，擁有能聽懂動物心聲的天賦', details:'宿舍是單人房，有恆溫魔法陣。我的使魔是一隻會發光的小兔子。好友們都很尊重我的獨處時間。', updatedAt:at(-6)},
      {id:'sc_03', folder:'現實理想', title:'恆溫公寓與二十隻毛孩的家', world:'和現在相同的世界，只是時間線更好', identity:'我是穩定接案的插畫家，存款充足', details:'一棟有庭院的透天，每個毛孩都有自己的區域。家人身心平穩，媽媽和阿姨都在家。', updatedAt:at(-3)}
    ],
    shiftingAnchors: [
      {id:'ca_01', title:'薄荷色風鈴', detail:'掛在現實房間窗邊，聽到它的聲音就知道回到 CR 了。'},
      {id:'ca_02', title:'左手腕小星星手環', detail:'回來時第一件事：摸摸手環、喝一口水。'}
    ],
    shiftingMethods: [
      {id:'sm_raven', name:'Raven 法', steps:['平躺成海星姿勢','從 1 數到 100，中間穿插肯定語「我正在轉移」','感覺到徵兆時不要興奮，繼續放鬆','想像在 DR 中醒來的第一個畫面']},
      {id:'sm_julia', name:'Julia 法', steps:['躺下並放鬆','反覆默念「我就是 ___，我在 ___」','在腦中想像 DR 的一個小細節','聽見 binaural 或安靜呼吸 15 分鐘']},
      {id:'sm_lucid', name:'清醒夢入口', steps:['睡前寫下 DR 的一句設定','在夢中做現實檢驗（數手指）','意識到是夢時，打開一扇通往 DR 的門']},
      {id:'sm_pillow', name:'枕頭法', steps:['在紙上寫下 DR 劇本重點','把紙放在枕頭下','一邊入睡一邊重播最喜歡的場景']}
    ],
    shiftingLogs: [
      {id:'sl_01', at:at(-4,0,40), methodId:'sm_raven', scriptId:'sc_01', symptoms:['身體麻麻沉重','耳鳴嗡嗡聲'], closeness:42, note:'數到 70 左右開始覺得身體很沉，好像有海風味。'},
      {id:'sl_02', at:at(-1,1,5), methodId:'sm_julia', scriptId:'sc_02', symptoms:['漂浮感','看到光點'], closeness:58, note:'有一瞬間看到宿舍窗外的雲海。'}
    ],
    telekinesisLogs: [
      {id:'tk_01', at:at(-3,22,0), durationSec:300, direction:'順時針', feeling:'掌心溫溫的', note:'第三分鐘時葉片輕輕轉了半圈。'},
      {id:'tk_02', at:at(-1,22,30), durationSec:420, direction:'晃動', feeling:'眉心有壓力感', note:'呼吸放慢後比較穩。'}
    ],
    tarotHistory: [],
    tarotDeckNotes: { 17: '抽到星星的日子，我會多喝一杯水、許一個小願望。' },
    rituals: [
      {id:'rt_01', name:'新月：寫下 10 條「我已經…」', moon:'新月'},
      {id:'rt_02', name:'滿月：感恩清單與水晶淨化', moon:'滿月'},
      {id:'rt_03', name:'睡前 SATS 小儀式（點一盞小燈）', moon:'任何月相'},
      {id:'rt_04', name:'用音叉或月光淨化水晶', moon:'任何月相'}
    ],
    ritualChecks: [],

    tulpas: [
      {id:'tp_01', name:'露米 Lumi', appearance:'奶油白長髮、薄荷色眼睛，身上有淡淡的雨後青草香', personality:'溫柔、話不多、總是先問「你今天累不累」', voice:'像遠處的木琴聲，輕輕的', likes:'雨天、熱可可、陪我畫線稿', birthDate:ymd(-120), intimacy:62, color:'#0CC6B8', image:'', forcingMinutes:340},
      {id:'tp_02', name:'阿栗 Kuri', appearance:'栗子色短髮、圓眼鏡、穿著大一號的毛衣', personality:'開朗愛吐槽，但很會安慰人', voice:'帶笑意的清亮少年音', likes:'整理書架、星露谷、幫我想 OC 名字', birthDate:ymd(-45), intimacy:38, color:'#C48D3F', image:'', forcingMinutes:120}
    ],
    wonderland: {
      scenes: [
        {id:'wl_01', title:'薄荷湖畔小木屋', desc:'湖面很安靜，木屋裡有暖爐和一整面書牆。露米總在窗邊泡茶。', mood:'安心', color:'#0CC6B8'},
        {id:'wl_02', title:'星空圖書館', desc:'天花板是星空，每本書都會發出微光。適合睡前一起散步。', mood:'好奇', color:'#8B9DF2'},
        {id:'wl_03', title:'雨天溫室', desc:'玻璃屋頂上滴滴答答，空氣涼涼的，有很多小盆栽。', mood:'放鬆', color:'#56BA5A'}
      ],
      dialogues: [
        {id:'dg_01', tulpaId:'tp_01', speaker:'me', text:'今天好熱，有點撐不住。', at:at(-1,14,2)},
        {id:'dg_02', tulpaId:'tp_01', speaker:'tulpa', text:'那我們先去湖畔木屋待五分鐘吧，我幫你開窗。', at:at(-1,14,3)},
        {id:'dg_03', tulpaId:'tp_02', speaker:'tulpa', text:'欸，那個狐耳旅人的領巾顏色，要不要試試奶油黃？', at:at(-2,21,0)}
      ]
    },

    quests: [
      {id:'q_low_01', title:'用濕紙巾擦臉或漱口 30 秒', tier:'low', category:'自我照顧', durationMin:1, rewardBells:80, rewardTickets:1, linkedOverrideId:'ro_glow_skin_01', status:'todo', subtasks:[{id:'st_01',text:'拿一張濕紙巾或倒半杯漱口水',done:false},{id:'st_02',text:'完成就大口喝一口水',done:false}], note:'不需要有壓力，做到極簡版就是滿分。', energyFit:['low','steady'], doneAt:''},
      {id:'q_low_02', title:'喝一口水', tier:'low', category:'自我照顧', durationMin:1, rewardBells:60, rewardTickets:0, linkedOverrideId:'', status:'todo', subtasks:[], note:'一口就算數。', energyFit:['low'], doneAt:''},
      {id:'q_low_03', title:'摸摸毛孩 1 分鐘', tier:'low', category:'毛孩', durationMin:1, rewardBells:70, rewardTickets:0, linkedOverrideId:'ro_pets_01', status:'todo', subtasks:[], note:'挑離你最近的那一隻就好。', energyFit:['low','steady'], doneAt:''},
      {id:'q_low_04', title:'只畫 3 條線', tier:'low', category:'畫畫', durationMin:2, rewardBells:90, rewardTickets:1, linkedOverrideId:'ro_lineart_01', status:'todo', subtasks:[], note:'三條線也是作品。', energyFit:['low'], doneAt:''},
      {id:'q_low_05', title:'丟掉身邊一個小垃圾', tier:'low', category:'環境', durationMin:1, rewardBells:60, rewardTickets:0, linkedOverrideId:'ro_floor_01', status:'todo', subtasks:[], note:'', energyFit:['low','steady'], doneAt:''},
      {id:'q_low_06', title:'慢慢深呼吸 3 次', tier:'low', category:'身心', durationMin:1, rewardBells:50, rewardTickets:0, linkedOverrideId:'ro_noise_01', status:'todo', subtasks:[], note:'吸 4 秒、吐 6 秒。', energyFit:['low','surge'], doneAt:''},

      {id:'q_day_01', title:'拉開窗簾讓光進來', tier:'daily', category:'自我照顧', durationMin:2, rewardBells:60, rewardTickets:0, linkedOverrideId:'ro_room_01', status:'todo', subtasks:[], note:'', energyFit:['steady'], doneAt:''},
      {id:'q_day_02', title:'畫 15 分鐘速寫', tier:'daily', category:'畫畫', durationMin:15, rewardBells:150, rewardTickets:1, linkedOverrideId:'ro_anatomy_01', status:'todo', subtasks:[{id:'st_03',text:'找一張參考圖',done:false},{id:'st_04',text:'計時 15 分鐘開始畫',done:false}], note:'', energyFit:['steady','surge'], doneAt:''},
      {id:'q_day_03', title:'背 5 個英文單字', tier:'daily', category:'學習', durationMin:5, rewardBells:100, rewardTickets:0, linkedOverrideId:'ro_english_01', status:'todo', subtasks:[], note:'今天主題：房間與天氣。', energyFit:['steady'], doneAt:''},
      {id:'q_day_04', title:'幫毛孩換新鮮的水', tier:'daily', category:'毛孩', durationMin:5, rewardBells:80, rewardTickets:0, linkedOverrideId:'ro_pets_01', status:'todo', subtasks:[{id:'st_05',text:'貓區',done:false},{id:'st_06',text:'狗區',done:false},{id:'st_07',text:'兔區',done:false}], note:'', energyFit:['low','steady'], doneAt:''},
      {id:'q_day_05', title:'睡前 SATS 10 分鐘', tier:'daily', category:'顯化', durationMin:10, rewardBells:120, rewardTickets:1, linkedOverrideId:'ro_sats_01', status:'todo', subtasks:[], note:'選一個「已實現」的小場景反覆播放。', energyFit:['low','steady','surge'], doneAt:''},
      {id:'q_day_06', title:'寫 DR 劇本 15 分鐘', tier:'daily', category:'顯化', durationMin:15, rewardBells:130, rewardTickets:1, linkedOverrideId:'', status:'todo', subtasks:[], note:'能量很多的時候最適合。', energyFit:['surge'], doneAt:''},

      {id:'q_week_01', title:'完成一張 OC 完整上色', tier:'weekly', category:'畫畫', durationMin:120, rewardBells:500, rewardTickets:3, linkedOverrideId:'ro_finish_01', status:'todo', subtasks:[{id:'st_08',text:'草稿',done:true},{id:'st_09',text:'線稿',done:false},{id:'st_10',text:'上色',done:false},{id:'st_11',text:'簽名發布',done:false}], note:'', energyFit:['steady','surge'], doneAt:''},
      {id:'q_week_02', title:'畫 OC 草稿 ×3', tier:'weekly', category:'畫畫', durationMin:45, rewardBells:300, rewardTickets:2, linkedOverrideId:'ro_ocprice_01', status:'todo', subtasks:[], note:'用扭蛋機抽到的特徵組合來畫。', energyFit:['surge'], doneAt:''},
      {id:'q_week_03', title:'整理繪圖桌的一個角落', tier:'weekly', category:'環境', durationMin:20, rewardBells:250, rewardTickets:1, linkedOverrideId:'ro_floor_01', status:'todo', subtasks:[], note:'', energyFit:['steady','surge'], doneAt:''},
      {id:'q_week_04', title:'整理顯化筆記與水晶對應表', tier:'weekly', category:'顯化', durationMin:30, rewardBells:220, rewardTickets:1, linkedOverrideId:'ro_crystal_01', status:'todo', subtasks:[], note:'', energyFit:['surge'], doneAt:''},

      {id:'q_main_01', title:'存到 NT$5,000 飯店夢想基金', tier:'main', category:'財務', durationMin:0, rewardBells:2000, rewardTickets:5, linkedOverrideId:'ro_savings_01', status:'todo', subtasks:[{id:'st_12',text:'NT$1,000 起步',done:true},{id:'st_13',text:'NT$2,000',done:false},{id:'st_14',text:'NT$3,500',done:false},{id:'st_15',text:'NT$5,000 達成！',done:false}], note:'達成就能解鎖「一人獨享舒適飯店」。', energyFit:['steady'], doneAt:''},
      {id:'q_main_02', title:'開放第一波 OC 委託', tier:'main', category:'接案', durationMin:0, rewardBells:1500, rewardTickets:3, linkedOverrideId:'ro_queue_01', status:'todo', subtasks:[{id:'st_16',text:'整理 6 張作品集',done:false},{id:'st_17',text:'寫好價目表與流程',done:false},{id:'st_18',text:'發布委託公告',done:false}], note:'', energyFit:['steady','surge'], doneAt:''},
      {id:'q_main_03', title:'能讀懂一篇英文短文', tier:'main', category:'學習', durationMin:0, rewardBells:1200, rewardTickets:3, linkedOverrideId:'ro_english_01', status:'todo', subtasks:[{id:'st_19',text:'累積 200 個單字',done:false},{id:'st_20',text:'讀完一本英文繪本',done:false}], note:'', energyFit:['steady'], doneAt:''}
    ],

    timers: {
      pomodoro: { work:25, brk:5, cycles:4, cycle:1, phase:'work', endAt:null, pausedLeft:null, questId:'' },
      starter: { endAt:null },
      life: [
        {id:'tm_sats', name:'SATS 睡前冥想', minutes:15, color:'#8B9DF2', endAt:null, pausedLeft:null},
        {id:'tm_tk', name:'念力聚焦', minutes:5, color:'#81F1F7', endAt:null, pausedLeft:null},
        {id:'tm_tulpa', name:'Tulpa 陪伴', minutes:20, color:'#FDC0C7', endAt:null, pausedLeft:null},
        {id:'tm_care', name:'洗護保養', minutes:10, color:'#56BA5A', endAt:null, pausedLeft:null},
        {id:'tm_noodle', name:'泡麵 3 分鐘', minutes:3, color:'#C48D3F', endAt:null, pausedLeft:null}
      ],
      forcing: { tulpaId:'tp_01', mode:'active', startAt:null },
      tk: { startAt:null, direction:'順時針' }
    },

    shopItems: [
      {id:'shop_tea_01', title:'冰淇淋或手搖奶茶', category:'日常快樂券', costBells:850, realMoneyCostTWD:65, requiresDepositGoalTWD:0, needsCoolingLock:false, coolingHours:24, description:'選一杯半糖的，慢慢喝完。', gameTag:''},
      {id:'shop_soda_01', title:'汽水或氣泡水一瓶', category:'日常快樂券', costBells:400, realMoneyCostTWD:30, requiresDepositGoalTWD:0, needsCoolingLock:false, coolingHours:24, description:'冰冰的，咕嚕咕嚕。', gameTag:''},
      {id:'shop_snack_01', title:'餅乾或巧克力', category:'日常快樂券', costBells:650, realMoneyCostTWD:50, requiresDepositGoalTWD:0, needsCoolingLock:false, coolingHours:24, description:'配一部喜歡的影片。', gameTag:''},
      {id:'shop_noodle_01', title:'泡麵豪華加蛋版', category:'日常快樂券', costBells:600, realMoneyCostTWD:45, requiresDepositGoalTWD:0, needsCoolingLock:false, coolingHours:24, description:'加一顆蛋和青菜，就是豪華宵夜。', gameTag:''},
      {id:'shop_xlb_01', title:'小籠湯包一籠', category:'日常快樂券', costBells:1550, realMoneyCostTWD:120, requiresDepositGoalTWD:0, needsCoolingLock:false, coolingHours:24, description:'小心燙，先咬一小口吸湯。', gameTag:''},
      {id:'shop_game_01', title:'無罪惡感玩遊戲 1.5 小時', category:'日常快樂券', costBells:350, realMoneyCostTWD:0, requiresDepositGoalTWD:0, needsCoolingLock:false, coolingHours:24, description:'這段時間玩遊戲是被允許、被鼓勵的休息。', gameTag:'星露谷物語'},
      {id:'shop_ramen_01', title:'一碗好吃的拉麵', category:'美食與收藏券', costBells:3400, realMoneyCostTWD:260, requiresDepositGoalTWD:0, needsCoolingLock:true, coolingHours:24, description:'濃厚湯頭配溏心蛋。', gameTag:''},
      {id:'shop_sashimi_01', title:'生魚片丼', category:'美食與收藏券', costBells:4550, realMoneyCostTWD:350, requiresDepositGoalTWD:0, needsCoolingLock:true, coolingHours:24, description:'鮭魚和甜蝦多一點。', gameTag:''},
      {id:'shop_pizza_01', title:'披薩之夜', category:'美食與收藏券', costBells:3900, realMoneyCostTWD:300, requiresDepositGoalTWD:0, needsCoolingLock:true, coolingHours:24, description:'配汽水和一部電影。', gameTag:''},
      {id:'shop_hotpot_01', title:'一個人的小火鍋', category:'美食與收藏券', costBells:4950, realMoneyCostTWD:380, requiresDepositGoalTWD:0, needsCoolingLock:true, coolingHours:24, description:'冷氣房裡吃熱熱的鍋，最幸福。', gameTag:''},
      {id:'shop_seafood_01', title:'海鮮料理', category:'美食與收藏券', costBells:6500, realMoneyCostTWD:500, requiresDepositGoalTWD:0, needsCoolingLock:true, coolingHours:24, description:'蝦、干貝、蛤蜊湯。', gameTag:''},
      {id:'shop_korean_01', title:'韓式料理', category:'美食與收藏券', costBells:3900, realMoneyCostTWD:300, requiresDepositGoalTWD:0, needsCoolingLock:true, coolingHours:24, description:'石鍋拌飯配小菜吃到飽。', gameTag:''},
      {id:'shop_japanese_01', title:'日式定食', category:'美食與收藏券', costBells:4550, realMoneyCostTWD:350, requiresDepositGoalTWD:0, needsCoolingLock:true, coolingHours:24, description:'炸豬排或鰻魚飯任選。', gameTag:''},
      {id:'shop_crystal_01', title:'一顆新水晶', category:'美食與收藏券', costBells:5200, realMoneyCostTWD:400, requiresDepositGoalTWD:0, needsCoolingLock:true, coolingHours:24, description:'挑一顆和現在的願望同頻的。', gameTag:''},
      {id:'shop_merch_01', title:'喜歡的週邊一件', category:'美食與收藏券', costBells:4550, realMoneyCostTWD:350, requiresDepositGoalTWD:0, needsCoolingLock:true, coolingHours:24, description:'壓克力立牌、徽章或吊飾。', gameTag:''},
      {id:'shop_hotel_01', title:'一人獨享舒適飯店住一晚', category:'終極自由體驗券', costBells:26000, realMoneyCostTWD:2000, requiresDepositGoalTWD:5000, needsCoolingLock:true, coolingHours:24, description:'超強冷氣、大水壓熱水澡、乾淨軟床與整晚完全的安靜自由。', gameTag:''}
    ],
    coolingVault: [],
    redemptions: [
      {id:'rd_01', itemId:'shop_soda_01', title:'汽水或氣泡水一瓶', source:'shop', costBells:150, realMoneyCostTWD:30, redeemedAt:at(-2,15,0), usedAt:''}
    ],

    gachaMachines: [
      {id:'universe_hint', name:'宇宙暗示與靈感機', costType:'ticket', cost:1, freeDaily:3, freeUsedDate:'', freeUsedCount:0, pityEvery:10, pityRarity:'SR', pityCounter:0, color:'#8B9DF2',
        pool:[
          {id:'gc_i_01', machineId:'universe_hint', rarity:'N', weight:30, title:'假設提示：今天只假設一件小事', detail:'例如「我已經睡得很好」。帶著這個感覺去喝一口水。', kind:'hint', budgetTWD:0},
          {id:'gc_i_02', machineId:'universe_hint', rarity:'N', weight:30, title:'3 分鐘英文：cozy / tidy / breeze', detail:'用這 3 個字各造一句跟夢想房間有關的句子。', kind:'english', budgetTWD:0},
          {id:'gc_i_03', machineId:'universe_hint', rarity:'N', weight:25, title:'塔羅微提示：星星', detail:'今天適合許一個小願望，並當作它已經被聽見。', kind:'tarot', budgetTWD:0},
          {id:'gc_i_04', machineId:'universe_hint', rarity:'N', weight:25, title:'假設提示：把「希望」改成「已經」', detail:'把腦中冒出的一句「希望…」改寫成「我已經…」，寫下來。', kind:'hint', budgetTWD:0},
          {id:'gc_i_05', machineId:'universe_hint', rarity:'R', weight:15, title:'OC 隨機靈感：雨天郵差 × 水母髮飾', detail:'配色：冰水藍 × 奶油黃。只畫側臉剪影就好。', kind:'oc_spark', budgetTWD:0},
          {id:'gc_i_06', machineId:'universe_hint', rarity:'R', weight:15, title:'3 分鐘英文：I am already…', detail:'用 I am already 開頭寫 3 句英文肯定語。', kind:'english', budgetTWD:0},
          {id:'gc_i_07', machineId:'universe_hint', rarity:'R', weight:12, title:'塔羅微提示：魔術師', detail:'你手上的工具已經足夠，選一個 5 分鐘內能開始的。', kind:'tarot', budgetTWD:0},
          {id:'gc_insp_01', machineId:'universe_hint', rarity:'SR', weight:15, title:'OC 隨機靈感：森林圖書館的狐耳旅人', detail:'配色：奶油白 × 薄荷青。試著只畫出眼睛跟領巾的 3 分鐘小草稿吧。', kind:'oc_spark', budgetTWD:0},
          {id:'gc_i_09', machineId:'universe_hint', rarity:'SR', weight:8, title:'SATS 加碼劇本：已實現的那一晚', detail:'今晚入睡前，想像你在飯店大床上傳訊息說「我到了，好舒服」。', kind:'hint', budgetTWD:0},
          {id:'gc_i_10', machineId:'universe_hint', rarity:'SSR', weight:3, title:'宇宙大暗示：你已經被完整接住', detail:'今天任何一個小進展都算數。請把一張想要的現實獎勵升級一級。', kind:'hint', budgetTWD:0}
        ]},
      {id:'reality_reward', name:'現實驚喜獎勵機', costType:'bells', cost:900, freeDaily:0, freeUsedDate:'', freeUsedCount:0, pityEvery:20, pityRarity:'SR', pityCounter:0, color:'#C48D3F',
        pool:[
          {id:'gc_r_01', machineId:'reality_reward', rarity:'N', weight:30, title:'汽水或氣泡水一瓶', detail:'冰的，現在就去拿。', kind:'reward', budgetTWD:30},
          {id:'gc_r_02', machineId:'reality_reward', rarity:'N', weight:30, title:'餅乾小包', detail:'配一杯溫水。', kind:'reward', budgetTWD:40},
          {id:'gc_r_03', machineId:'reality_reward', rarity:'N', weight:25, title:'15 分鐘無罪惡感耍廢', detail:'躺著、滑手機、看毛孩，都可以。', kind:'reward', budgetTWD:0},
          {id:'gc_r_04', machineId:'reality_reward', rarity:'R', weight:15, title:'冰淇淋或奶茶', detail:'半糖少冰剛剛好。', kind:'reward', budgetTWD:70},
          {id:'gc_r_05', machineId:'reality_reward', rarity:'R', weight:12, title:'小籠湯包一籠', detail:'熱騰騰的。', kind:'reward', budgetTWD:120},
          {id:'gc_r_06', machineId:'reality_reward', rarity:'R', weight:12, title:'遊戲 1.5 小時券', detail:'斯普拉遁 3、寶可夢、Toram 或星露谷任選。', kind:'reward', budgetTWD:0},
          {id:'gc_r_07', machineId:'reality_reward', rarity:'SR', weight:6, title:'拉麵日', detail:'挑一家一直想吃的。', kind:'reward', budgetTWD:260},
          {id:'gc_r_08', machineId:'reality_reward', rarity:'SR', weight:5, title:'新水晶小石一顆', detail:'讓直覺幫你挑。', kind:'reward', budgetTWD:300},
          {id:'gc_r_09', machineId:'reality_reward', rarity:'SSR', weight:2, title:'喜歡的週邊一件', detail:'這是宇宙送你的。', kind:'reward', budgetTWD:500},
          {id:'gc_r_10', machineId:'reality_reward', rarity:'SSR', weight:1, title:'一整天完全自由日', detail:'不排任何任務，只做讓你舒服的事。', kind:'reward', budgetTWD:0}
        ]}
    ],
    gachaHistory: [],

    affirmationFolders: [
      {id:'af_money', name:'財富', color:'#C48D3F', items:[
        {id:'a_m1', text:'錢喜歡我，也一直穩穩地流向我。', fav:true},
        {id:'a_m2', text:'我的存款每天都在長大，安全感很厚實。', fav:false},
        {id:'a_m3', text:'我的作品值得好價格，客人開心地付款。', fav:false},
        {id:'a_m4', text:'我已經有能力照顧好自己和所有毛孩。', fav:false}]},
      {id:'af_look', name:'外貌', color:'#FDC0C7', items:[
        {id:'a_l1', text:'我的皮膚清透柔滑，這是我的自然狀態。', fav:false},
        {id:'a_l2', text:'我喜歡鏡子裡的自己。', fav:true},
        {id:'a_l3', text:'我的頭髮蓬鬆輕盈，整天都很清爽。', fav:false}]},
      {id:'af_home', name:'理想居所', color:'#0CC6B8', items:[
        {id:'a_h1', text:'我已經住在涼爽安靜、採光極好的乾淨空間裡。', fav:true},
        {id:'a_h2', text:'熱水穩定、水壓強勁，每次洗澡都在充電。', fav:false},
        {id:'a_h3', text:'我的繪圖桌寬敞乾淨，光線剛剛好。', fav:false}]},
      {id:'af_family', name:'毛孩與家庭', color:'#56BA5A', items:[
        {id:'a_f1', text:'我的毛孩們健康快樂，每一隻都被好好照顧。', fav:false},
        {id:'a_f2', text:'家裡的氣氛平穩溫和，大家都在慢慢變好。', fav:false},
        {id:'a_f3', text:'媽媽和阿姨已經平安回到我們身邊。', fav:true}]},
      {id:'af_skill', name:'英文與畫技', color:'#81F1F7', items:[
        {id:'a_s1', text:'英文對我來說越來越自然。', fav:false},
        {id:'a_s2', text:'我的線條穩定又好看，我的手知道怎麼畫。', fav:false},
        {id:'a_s3', text:'我總是能把喜歡的作品完成。', fav:false}]},
      {id:'af_self', name:'自我接納', color:'#8B9DF2', items:[
        {id:'a_a1', text:'我本來就足夠好，不需要先變得完美。', fav:true},
        {id:'a_a2', text:'今天只做到一點點，也是很棒的一天。', fav:false},
        {id:'a_a3', text:'我的身體一直很努力地照顧我，我謝謝它。', fav:false},
        {id:'a_a4', text:'我可以是任何樣子，每一種都是真實的我。', fav:false}]},
      {id:'af_boundary', name:'情感邊界', color:'#F7A48B', items:[
        {id:'a_b1', text:'說不，是我給自己的溫柔。', fav:false},
        {id:'a_b2', text:'需要獨處的時候，宇宙完全支持我。', fav:true},
        {id:'a_b3', text:'我身邊都是尊重邊界、溫柔同頻的人。', fav:false}]}
    ],
    affirmationConfig: { enabled:false, intervalMin:30, wakeStart:'08:00', wakeEnd:'23:30', dndEnabled:true, dndStart:'13:00', dndEnd:'14:00', order:'random', folderIds:[], lastPushAt:'', seqIndex:0, browserNotify:false, rewardBells:20 },

    calendarCategories: [
      {id:'cc_pet', name:'毛孩照護', color:'#56BA5A'},
      {id:'cc_work', name:'繪畫接案與交稿', color:'#C48D3F'},
      {id:'cc_oc', name:'OC 與社群發文', color:'#FDC0C7'},
      {id:'cc_witch', name:'巫術月相與顯化', color:'#8B9DF2'},
      {id:'cc_self', name:'日常與自我照顧', color:'#0CC6B8'}
    ],
    calendarEvents: [
      {id:'ev_01', title:'兔兔區換墊料＋補提摩西草（7 隻）', categoryId:'cc_pet', date:ymd(0), start:'18:00', end:'18:40', allDay:false, repeat:'weekly', repeatN:7, note:'順便檢查牙齒與指甲', updatedAt:created},
      {id:'ev_02', title:'狗狗心絲蟲預防藥（5 隻）', categoryId:'cc_pet', date:ymd(1), start:'20:00', end:'20:20', allDay:false, repeat:'monthly', repeatN:30, note:'包在肉泥裡', updatedAt:created},
      {id:'ev_03', title:'全體貓咪體內驅蟲（8 隻）', categoryId:'cc_pet', date:ymd(3), start:'10:00', end:'10:40', allDay:false, repeat:'monthly', repeatN:30, note:'記得秤體重', updatedAt:created},
      {id:'ev_04', title:'飼料與貓砂補貨盤點', categoryId:'cc_pet', date:ymd(2), start:'15:00', end:'15:30', allDay:false, repeat:'everyN', repeatN:10, note:'貓乾糧、狗飼料、兔飼料、提摩西草、豆腐砂', updatedAt:created},
      {id:'ev_05', title:'老貓小橘關節保健粉', categoryId:'cc_pet', date:ymd(-10), start:'08:30', end:'08:35', allDay:false, repeat:'daily', repeatN:1, note:'', updatedAt:created},
      {id:'ev_06', title:'狐耳旅人 OC 交稿', categoryId:'cc_work', date:ymd(5), start:'21:00', end:'22:00', allDay:false, repeat:'none', repeatN:1, note:'附上透明背景 PNG 與設定圖', updatedAt:created},
      {id:'ev_07', title:'頭像委託草稿確認', categoryId:'cc_work', date:ymd(2), start:'19:00', end:'19:30', allDay:false, repeat:'none', repeatN:1, note:'', updatedAt:created},
      {id:'ev_08', title:'發布每週 OC 小圖', categoryId:'cc_oc', date:ymd(1), start:'20:30', end:'21:00', allDay:false, repeat:'weekly', repeatN:7, note:'加上 #OC #原創角色', updatedAt:created},
      {id:'ev_09', title:'新月許願：寫下 10 條假設', categoryId:'cc_witch', date:nextNew, start:'22:00', end:'22:30', allDay:false, repeat:'none', repeatN:1, note:'', updatedAt:created},
      {id:'ev_10', title:'滿月感恩與水晶淨化', categoryId:'cc_witch', date:nextFull, start:'22:00', end:'22:30', allDay:false, repeat:'none', repeatN:1, note:'', updatedAt:created},
      {id:'ev_11', title:'SATS 睡前冥想', categoryId:'cc_self', date:ymd(-7), start:'23:00', end:'23:20', allDay:false, repeat:'daily', repeatN:1, note:'', updatedAt:created},
      {id:'ev_12', title:'曬太陽 5 分鐘', categoryId:'cc_self', date:ymd(-7), start:'10:00', end:'10:05', allDay:false, repeat:'daily', repeatN:1, note:'', updatedAt:created}
    ],

    accounts: [
      {id:'acc_safe', name:'毛孩與生存安全底線', percent:50, locked:true, color:'#56BA5A'},
      {id:'acc_dream', name:'飯店與新家夢想基金', percent:30, locked:false, color:'#8B9DF2'},
      {id:'acc_joy', name:'美食與快樂零用金', percent:20, locked:false, color:'#FDC0C7'}
    ],
    transactions,
    ledgerCategories: {
      expense:['毛孩飼料','毛孩醫療','貓砂墊料','餐飲','快樂零食','繪畫材料','生活用品','交通','水晶週邊','其他支出'],
      income:['委託收入','OC 販售','零用補貼','其他收入']
    },
    commissions: [
      {id:'cm_01', title:'狐耳旅人 OC 全身設計', client:'小星', kind:'OC 設計', priceTWD:1500, depositTWD:500, depositPaid:true, finalPaid:false, stage:'上色', due:ymd(5), note:'要有領巾與皮革背包', updatedAt:created},
      {id:'cm_02', title:'Q 版頭像 ×2', client:'Mochi', kind:'委託', priceTWD:800, depositTWD:300, depositPaid:false, finalPaid:false, stage:'草稿', due:ymd(9), note:'情侶頭像，貓耳與兔耳', updatedAt:created},
      {id:'cm_03', title:'貼圖風 OC 小頭像', client:'阿柚', kind:'OC 販售', priceTWD:300, depositTWD:0, depositPaid:true, finalPaid:true, stage:'已交稿', due:ymd(-1), note:'', updatedAt:created}
    ],

    selfCareTiers: [
      {id:'sc_lv1', level:1, name:'Lv.1 極簡救急', rewardBells:120, lastDoneDate:'', steps:[
        {id:'s1_1', text:'濕紙巾擦臉、脖子與耳後', done:false},
        {id:'s1_2', text:'乾洗髮抓一抓髮根', done:false},
        {id:'s1_3', text:'漱口水含 30 秒', done:false},
        {id:'s1_4', text:'局部擦拭腋下與手腳', done:false},
        {id:'s1_5', text:'換一件乾淨的上衣', done:false}]},
      {id:'sc_lv2', level:2, name:'Lv.2 完整洗護', rewardBells:200, lastDoneDate:'', steps:[
        {id:'s2_1', text:'洗澡沖洗全身', done:false},
        {id:'s2_2', text:'洗頭並按摩頭皮 1 分鐘', done:false},
        {id:'s2_3', text:'潔面與保濕', done:false},
        {id:'s2_4', text:'刷牙與牙線', done:false},
        {id:'s2_5', text:'擦乳液、換上乾淨睡衣', done:false}]}
    ],
    moodLogs: [
      {id:'md_01', date:ymd(-3), at:at(-3,22,0), state:'鬱期', weather:'rain', note:'很悶，什麼都不想做。有做 Lv.1。'},
      {id:'md_02', date:ymd(-2), at:at(-2,21,0), state:'平穩', weather:'cloud', note:''},
      {id:'md_03', date:ymd(-1), at:at(-1,21,30), state:'輕躁', weather:'sun', note:'一口氣畫了兩張草稿！'}
    ],
    privateDiary: [
      {id:'dy_01', title:'今天的小小勝利', body:'雖然很熱，但我還是幫兔兔們換了乾淨的墊料，也喝了很多水。露米說我做得很好。', mood:'平穩', at:at(-2,23,0)},
      {id:'dy_02', title:'給 4D 的我', body:'我已經住在有冷氣的房間了。窗外有風，毛孩們都在睡覺。這就是我的現實。', mood:'平穩', at:at(-1,23,20)}
    ],
    ocIdeas: [
      {id:'oc_01', title:'森林圖書館的狐耳旅人', hair:'奶油白長捲髮', species:'狐耳獸人', contrast:'外表冷淡但超怕寂寞', accessory:'薄荷色領巾', palette:['#FFFFFA','#0CC6B8'], note:'背著裝滿書的皮革背包', fav:true, at:at(-8)},
      {id:'oc_02', title:'雨天郵差', hair:'冰藍色鮑伯頭', species:'人魚混血', contrast:'看起來很嚴肅，其實很愛撒嬌', accessory:'水母髮飾', palette:['#81F1F7','#F8F4C7'], note:'', fav:false, at:at(-3)}
    ],
    ocTraitPools: {
      hair:['奶油白長捲髮','薄荷青雙馬尾','冰藍色鮑伯頭','栗子色微捲短髮','星空漸層長髮','櫻粉色狼尾','蜂蜜金編髮','銀灰色挑染'],
      species:['狐耳獸人','人魚混血','月光精靈','小鹿角族','機械人偶','花妖','龍族後裔','雲朵羊族'],
      contrast:['外表冷淡但超怕寂寞','看起來很兇其實很會照顧人','超級優等生但生活白痴','溫柔系但打架很強','天然呆卻是天才煉金師','愛撒嬌的嚴肅騎士'],
      accessory:['薄荷色領巾','水母髮飾','星星耳墜','單邊眼鏡','鈴鐺項圈','草帽與小花','皮革背包','發光的水晶手環'],
      palette:['#0CC6B8|#FFFFFA','#81F1F7|#F8F4C7','#FDC0C7|#8B9DF2','#56BA5A|#C48D3F','#FFF563|#8B9DF2','#9DFFB0|#FDC0C7'],
      scene:['森林圖書館','雨天郵局','漂浮花園','海邊燈塔','星空車站','溫室咖啡店']
    },
    crystals: [
      {id:'cr_01', name:'白水晶', color:'#EAF4F8', meaning:'淨化、放大意念', linkedDomainId:'d_spirit', size:'小簇', note:'放在繪圖桌左側', acquiredAt:ymd(-200)},
      {id:'cr_02', name:'粉晶', color:'#FDC0C7', meaning:'自我接納、溫柔的愛', linkedDomainId:'d_love', size:'掌心滾石', note:'', acquiredAt:ymd(-150)},
      {id:'cr_03', name:'紫水晶', color:'#B8A7E8', meaning:'直覺、睡眠、平靜', linkedDomainId:'d_spirit', size:'晶洞小塊', note:'放在枕頭旁', acquiredAt:ymd(-120)},
      {id:'cr_04', name:'黃水晶', color:'#F5D76E', meaning:'財富、自信、行動力', linkedDomainId:'d_money', size:'柱', note:'', acquiredAt:ymd(-90)},
      {id:'cr_05', name:'海藍寶', color:'#9FE3EC', meaning:'清涼、溝通、勇氣', linkedDomainId:'d_home', size:'手鍊', note:'熱到受不了的時候摸摸它', acquiredAt:ymd(-60)},
      {id:'cr_06', name:'拉長石', color:'#8C9CB0', meaning:'魔法、轉變、保護', linkedDomainId:'d_spirit', size:'片', note:'Shifting 前握在手心', acquiredAt:ymd(-20)}
    ],
    achievements: [
      {id:'ach_first_quest', title:'初次接下委託', desc:'完成第一個任務', icon:'flag', color:'#0CC6B8', rule:{stat:'questsDone', gte:1}, unlockedAt:''},
      {id:'ach_quest_10', title:'公會常客', desc:'累積完成 10 個任務', icon:'star', color:'#C48D3F', rule:{stat:'questsDone', gte:10}, unlockedAt:''},
      {id:'ach_low_hero', title:'低電量英雄', desc:'完成 3 個低能量微任務', icon:'battery', color:'#81F1F7', rule:{stat:'lowDone', gte:3}, unlockedAt:''},
      {id:'ach_override', title:'現實覆寫者', desc:'第一次立即覆寫至現實', icon:'sparkle', color:'#8B9DF2', rule:{stat:'overrides', gte:1}, unlockedAt:''},
      {id:'ach_override_10', title:'4D 常駐居民', desc:'累積覆寫 10 次', icon:'wand', color:'#8B9DF2', rule:{stat:'overrides', gte:10}, unlockedAt:''},
      {id:'ach_gacha', title:'第一顆膠囊', desc:'第一次轉扭蛋', icon:'gacha', color:'#FDC0C7', rule:{stat:'gachaPulls', gte:1}, unlockedAt:''},
      {id:'ach_ssr', title:'星亮大獎', desc:'抽到 SSR', icon:'star', color:'#E5C700', rule:{stat:'ssrPulls', gte:1}, unlockedAt:''},
      {id:'ach_tarot', title:'牌面低語', desc:'第一次翻開塔羅', icon:'cards', color:'#8B9DF2', rule:{stat:'tarotDraws', gte:1}, unlockedAt:''},
      {id:'ach_pomo', title:'番茄農夫', desc:'完成一輪番茄鐘專注', icon:'timer', color:'#F7A48B', rule:{stat:'pomodoros', gte:1}, unlockedAt:''},
      {id:'ach_starter', title:'起步就是勝利', desc:'完成一次 5 分鐘啟動鐘', icon:'bolt', color:'#FFF563', rule:{stat:'starters', gte:1}, unlockedAt:''},
      {id:'ach_lv1', title:'極簡也是滿分', desc:'完成 Lv.1 極簡清潔', icon:'drop', color:'#56BA5A', rule:{stat:'lv1Done', gte:1}, unlockedAt:''},
      {id:'ach_escape', title:'避難空間旅人', desc:'完成一次 3 分鐘逃離現實', icon:'umbrella', color:'#81F1F7', rule:{stat:'escapes', gte:1}, unlockedAt:''},
      {id:'ach_aff', title:'暗示接收器', desc:'接收 10 則肯定語推送', icon:'bubble', color:'#C48D3F', rule:{stat:'affReceived', gte:10}, unlockedAt:''},
      {id:'ach_forcing', title:'心靈陪伴 60 分', desc:'Tulpa forcing 累積 60 分鐘', icon:'companion', color:'#FDC0C7', rule:{stat:'forcingMin', gte:60}, unlockedAt:''},
      {id:'ach_cool', title:'冷靜守護者', desc:'讓一個願望走完 24 小時冷靜期', icon:'hourglass', color:'#81F1F7', rule:{stat:'coolingDone', gte:1}, unlockedAt:''},
      {id:'ach_save2000', title:'存款破 2,000', desc:'可用資產達到 NT$2,000', icon:'bells', color:'#C48D3F', rule:{stat:'assets', gte:2000}, unlockedAt:''},
      {id:'ach_hotel', title:'第一次一個人住飯店', desc:'手動蓋章：現實中完成時', icon:'home', color:'#0CC6B8', rule:null, unlockedAt:''}
    ]
  };
}

const DEFAULT_STATE = buildDefaultState();
