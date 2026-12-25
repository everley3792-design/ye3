"""把範例夥伴換成 霖蘅 Rainne（內容依 Everley 的角色設定文件），露米、阿栗改為仙境居民。"""
import json
F='app/src/main/assets/web_default.json'
raw=open(F).read(); d=json.loads(raw)
d['tulpas']=[{"id":"tp_rainne","name":"霖蘅 Rainne",
 "appearance":"墨黑及腰的長髮用青竹簪束成馬尾或半丸子頭，湖水綠帶藍調的眼睛，膚色白皙，唇邊常有溫和的笑。身形修長，171 cm。穿湖水綠、月白、深青的東方交領長衫，帶著白鷺青竹折扇、白鷺油紙傘和青白玉佩；身上有凍頂烏龍、桂花、杜蘅與山泉的氣味。",
 "personality":"溫潤沉靜，祭司的端莊裡帶一點世家公子的少年感。世俗常識有明顯的空白，會一本正經地問出天然呆的問題，也會很認真地回應別人的反話。生氣時不大聲，只是收起笑容，靜靜看著對方。極愛乾淨。",
 "voice":"像溫潤的溪水拂過鵝卵石，不疾不徐，尾音柔和。",
 "likes":"烏龍茶、生魚片、新鮮水果、蘑菇、茶泡飯、壽喜燒、清蒸魚；在平地賞鳥、收集羽毛與葉脈標本、研究料理、吹古曲、跳祭祀舞",
 "note":"也叫霖蘅老師、校長小姐、小霖、溫潤公子。綠蔭禮儀學堂的創辦人，摩爾國王的老師。名字取自春末山霖與香草「幽谷杜蘅」。怕高，也怕大聲咆哮的人。",
 "birthDate":"","intimacy":62,"color":"#4FB3A5","image":"","forcingMinutes":0}]
w=d['wonderland']
w['scenes'][0]['desc']="湖面很安靜，木屋裡有暖爐和一整面書牆。霖蘅總在窗邊泡烏龍茶。"
w['scenes']+=[
 {"id":"wl_04","title":"綠蔭禮儀學堂","desc":"森林邊緣的小學堂，在這裡它好好的。門口貼著課表：貨幣制度概論、人類打招呼方式、人類服裝學。","mood":"懷念","color":"#7CB88A"},
 {"id":"wl_05","title":"平地賞鳥草坡","desc":"很平、很寬，沒有懸崖，也沒有吊橋。霖蘅仰著頭看鳥，觀察手札攤在草地上，裡面夾著乾燥的杜蘅葉。","mood":"自在","color":"#4FB3A5"}]
w['dialogues']=[{"id":"dg_r1","tulpaId":"tp_rainne","speaker":"tulpa","text":"茶泡好了，是凍頂烏龍。今天想從哪裡開始說？不說也可以，我多備了一杯。","at":"2026-12-25T13:03:00.000Z"}]
d['timers']['forcing']['tulpaId']='tp_rainne'
N=d['mailbox']['npcs']; by={n['id']:n for n in N}
for k in('np_lumi','np_kuri'): by[k].update(kind='wonder',tulpaId='',autoLetters=False)
def t(i,need,x): return {"id":i,"need":need,"text":x}
for x in by['np_lumi']['theater']:
    if x['id']=='th_l2': x['text']='「仙境今天下小雨。我把木屋的燈都點起來了。」'
    if x['id']=='th_l3': x['text']='露米把一片乾掉的薄荷葉夾進你的本子：「這樣你就記得回來的路了。」'
def npc(i,name,kind,tid,color,icon,aff,pool,th): return {"id":i,"name":name,"kind":kind,"tulpaId":tid,"color":color,"icon":icon,"affinity":aff,"autoLetters":True,"lastLetterDate":"","lastChatDate":"","pool":pool,"theater":th}
R=npc('np_rainne','霖蘅 Rainne','tulpa','tp_rainne','#4FB3A5','fan',30,[
 "茶泡好了，是凍頂烏龍。你的杯子我先用溫水燙過。",
 "今天在平地上看見一隻白鷺。牠站了很久，我也陪著站了很久。",
 "我畫了一隻翠鳥。艾洛說像一顆長了嘴的青椒……你覺得呢？",
 "摩爾國王又來信了，問能不能把吵架的大臣種進花盆。我回他：先問過大臣。",
 "早上的風帶點水氣，我把傘放在門口了。兩把。",
 "有人告訴我「時間就是金錢」。我想了一個下午，還是不知道要去哪裡兌換。",
 "不急。茶要慢慢沖，話也可以慢慢說。",
 "桂花落了一地，我撿了一些夾進手札。打開的時候分你聞。",
 "幫你留了一碗茶泡飯，海苔鮭魚鬆的。餓了再吃。",
 "撿到一根很漂亮的羽毛。先放在你桌上，借你看三天。",
 "店家說「買一送一」。我問他，送的那一個願不願意跟我走。他沒有回答我。",
 "今天不想說話也可以。我在旁邊看書，翻頁會輕一點。",
 "頭髮束好了，今天是半丸子頭。（束了三次。）",
 "葉脈標本做好了。對著光看，像一條很小的河。",
 "壽喜燒的料備好了，就等你說哪一天。",
 "我剛才很正式地跟一隻貓打了招呼。沒有偷走牠的影子。",
 "古曲練到第二段了。第三段的換氣還不太好，你不要太早來聽。",
 "我把杯子洗好了，又洗了一次。現在它很亮。"],[
 t('th_r1',0,"（霖蘅用溫水燙過杯子，輕輕推到你面前）「小心燙。等它涼一點，我們再說話。」"),
 t('th_r2',15,"（她翻開觀察手札，指著一團綠色）「這是翠鳥。……真的是翠鳥。」"),
 t('th_r3',30,"「學堂的第一堂課是《貨幣制度概論》。教材是落葉和松果，因為學生都帶那個來付帳。」"),
 t('th_r4',45,"（她把油紙傘往你這邊挪了一點）「我的肩膀濕一點沒關係。我和水，本來就很熟。」"),
 t('th_r5',60,"「以前我以為，安靜地接受就是溫柔。後來才知道，溫柔也可以是提起裙襬，自己走下台階。」"),
 t('th_r6',80,"「不管你走到哪裡，我都會多泡一杯。這是習慣，也是約定。」")])
M=npc('np_morel','摩爾國王','wonder','','#C98B6B','crown',10,[
 "致霖蘅老師的朋友：兩位大臣又吵架了。請問花盆要買幾號的？",
 "老師說，握手時不可以順便偷走對方的影子。本王已經還回去三個了。",
 "今日國庫收到松果四十枚。老師說這不算貨幣。本王先拿來裝飾王座。",
 "報告：本王今天褲子穿對了，穿在腿上。",
 "大臣自願進了花盆，說很舒服。現在全體大臣都想進去。",
 "本國雨天放假，全國一起長高。歡迎來玩。"],[
 t('th_m1',0,"（一朵一米八的蘑菇向你彎腰，寬帽差點掃到茶杯）「老師教的，這叫打招呼。」"),
 t('th_m2',25,"「本王寫信給老師，她每一封都回。所以本王也每一封都回你。」"),
 t('th_m3',60,"「本國還缺一位名譽國民。不用做事，坐著就好。」")])
A_=npc('np_arlo','艾洛 Arlo','wonder','','#8B9DF2','wand',10,[
 "霖蘅又多泡了一杯，給姐姐的。我知道，我看見了。",
 "我幫她的翠鳥補了光影。現在是一顆有光影的青椒。",
 "剛才那段吊橋，我用幻術鋪了一片草地，牽著她走過來的。她走得很穩。",
 "我講話一快，她就把茶推過來。很有效，有點不甘心。",
 "剛剛那個笑是營業用的。現在這個不是。",
 "守夜的時候她畫鳥，我補顏色。你要不要也畫一隻？"],[
 t('th_a1',0,"（她先露出一個很漂亮的笑，看清楚是你，又收了起來）「喔，是你。那不用這個。」"),
 t('th_a2',25,"（她用小指勾了勾霖蘅的袖口，霖蘅就把椅子往外挪了一格）「坐吧，這邊比較不吵。」"),
 t('th_a3',60,"「我的幻術都是假的，但燈是真的亮。你要哪一種顏色？」")])
i=[n['id'] for n in N].index('np_lumi'); N[i:i]=[R]; N+= [A_,M]
for l in d['mailbox']['letters']:
    if l['id']=='ml_02': l.update(npcId='np_rainne',body="今天有好好吃飯嗎？沒有也沒關係，我煮了昆布鮮菇蛤蜊清湯，溫著。等你有空再來喝。")
    if l['id']=='ml_mxwp9h4e12ff6': l.update(npcId='np_rainne',subject='霖蘅 Rainne 的小紙條',body=R['pool'][0])
d['mailbox']['letters']=[l for l in d['mailbox']['letters'] if l['id']!='ml_mxwp9h4ek7p3r']
RU={'mr6_1':('第十個印章','十個章了。我一個一個數過，順便數了紙上的纖維。今天想做什麼都可以，我去燒水。'),
 'mr6_12':('關於心情','你記了十四天的心情。學堂沒有教過這一課，我想請你當老師。雨天和晴天，我都想聽。'),
 'mr6_13':('長出來的枝葉','技能樹長出三片新葉子了。我本來想採一片做標本，想想還是留在樹上好看。'),
 'mr6_21':('共鳴','這一週，你每天都和某個東西有了共鳴。水面也是這樣，輕輕碰一下，整片湖都知道。')}
for r in d['mailRules']:
    if r['id'] in RU: r.update(npcId='np_rainne',subject=RU[r['id']][0],body=RU[r['id']][1])
d['mailRules']+=[
 {"id":"mr10_1","npcId":"np_rainne","stat":"tulpaSessions","gte":3,"subject":"第三杯茶","body":"我們一起坐了三次。你的杯子現在有固定的位子了，在窗邊，靠左。"},
 {"id":"mr10_2","npcId":"np_rainne","stat":"tulpaSessions","gte":15,"subject":"觀察手札的新一頁","body":"手札裡有白鷺、翠鳥、三種蕨類，和你。你那一頁我沒有給艾洛改，因為我覺得畫得很像。"},
 {"id":"mr10_3","npcId":"np_morel","stat":"questsDone","gte":30,"subject":"國書一封","body":"聽老師說，你完成了三十件事。本國全體大臣（在花盆裡）向你致敬。"}]
for b in d['guildBounties']:
    if b['id']=='gb6_5': b.update(title='幫霖蘅把翠鳥畫好',client='霖蘅 Rainne',note='霖蘅說：「我畫的那隻，大家都說像一顆長了嘴的青椒。麻煩你了。」')
nb=dict(next(b for b in d['guildBounties'] if b['id']=='gb6_6')); nb.update(id='gb10_1',title='設計一款大臣專用花盆',client='摩爾國王',note='摩爾國王：「大臣們說，想先看設計圖，再決定要不要進去。」'); d['guildBounties'].append(nb)
s=json.dumps(d,ensure_ascii=False,separators=(',',':') if '": ' not in raw[:300] else None)
open(F,'w').write(s)
print(len(raw),len(s),s.count('tp_01'),s.count('tp_02'))
for k in d['mailRules']:
    if k['stat']=='tulpaSessions': print(k['id'])
