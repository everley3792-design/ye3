"""12.0 雪夜茶會：五本手札、學堂、Boss、通行證 31–60、印章、任務。"""
from build_next import rows

ICON = {'bird': 'bird', 'feather': 'feather', 'leaf': 'leaf', 'tea': 'teacup', 'sky': 'cloud'}
def dex():
    out = []
    for i, (book, id_, name, icon, color, desc, where, line) in enumerate(rows('field.txt'), 1):
        out.append(dict(id=f'dex_{id_}', kind='dex', title=name, body=desc, refId=book, tag=icon, sortOrder=i,
                        data=dict(color=color, where=where, line=line, art=id_)))
    return out

ROOMS = [
 ('gate', '校門玄關', '門打得開，人才進得來。先從這裡開始。', dict(wood=4, brick=3),
  ['門開了，沒有聲音，我上過油。', '門口的牌子我重新寫過，這次沒有寫歪。', '第一個走進來的人是你。簽到簿上只有一個名字，看起來很氣派。'],
  ['今天門口有三雙鞋。兩雙是我的。', '傘架上多了一把傘，沒有人來認。先讓它住下來。', '門口的燈籠亮得比較早。它可能也想下課。']),
 ('class', '教室', '三張課桌，一塊黑板。學生到的時候會自己坐好。', dict(wood=6, paper=4),
  ['黑板擦乾淨了。上面寫著：一枚硬幣不等於一片葉子。', '這是第一課，也是最難的一課。', '三位學生都到了。他們是蘑菇，很準時。'],
  ['今天教「人類打招呼方式」。蘑菇沒有手，他們用搖的。', '有學生問，錢為什麼不能是松果。我說，因為松果會發芽。', '小考成績出來了。大家都一百分，題目是「你今天來了嗎」。', '考試延期。理由是天氣很好。']),
 ('tea', '茶室', '一張矮桌、一盞燈、一扇紙窗。坐下來就不急了。', dict(wood=5, light=4, paper=3),
  ['茶室好了。我先試坐了一個下午，榻榻米沒有意見。', '你的杯子放在右邊，有粉紅色的那個。'],
  ['今天的水滾得比較慢，我們多聊了兩句。', '艾洛來借茶葉，拿走的時候說這叫「交稅」。', '兩個杯子都溫過了。你晚點來也可以，杯子會等。']),
 ('kitchen', '廚房', '有灶、有碗、有一扇小窗。學生餓了會自己走過來。', dict(brick=6, glass=4, wood=3),
  ['灶點起來了。第一鍋是壽喜燒。', '碗有四種顏色，吃飯的時候不會拿錯。你可以拿錯。'],
  ['今天煮湯。蘑菇學生看到鍋子有點緊張，我跟他們說，這鍋是蘿蔔湯。', '茶泡飯，三分鐘。今天的力氣剛好夠三分鐘。', '蛋打了四顆，三顆進碗，一顆進桌子。']),
 ('library', '圖書室', '書散了一地，等著回到自己的位置。', dict(paper=8, wood=4, light=2),
  ['書都回家了，每一本都有自己的位置。有一本站在窗邊，它說要看風景。', '最上面那層放我的羽毛標本。梯子你爬，我在下面扶。我怕高。'],
  ['有人把一片葉子夾在第四十二頁。是我夾的，忘記為什麼了。', '今天讀到「人類會對植物說話」。我試過了，它聽得很專心。', '圖書室裡小聲笑可以，大聲笑去觀鳥台。']),
 ('studio', '畫室', '光最好的一間。畫架、顏料，還有一排晾畫的繩子。', dict(paint=9, paper=4, wood=3),
  ['畫架擺在光最好的地方。上面那張是我畫的白鷺，學生說像雲。我很滿意。', '顏料照彩虹的順序排。多出來的三罐放在最後面，它們自己組一隊。'],
  ['今天只畫了三條線。線很直，我們都很驚訝。', '畫壞的紙拿去折鳥。現在窗邊有十一隻。', '有一罐藍色用得特別快。我知道是誰，我不說。']),
 ('green', '溫室', '玻璃碎了一半，桂花還活著。', dict(glass=10, brick=4, paint=2),
  ['玻璃一片一片裝好了，光進來的時候會轉彎。', '種了桂花，還有杜蘅。杜蘅是我的名字，所以我每天先跟它打招呼。'],
  ['澆水的時候說了早安，它們今天站得比較直。', '有一株的葉子捲起來。我把它搬到陰涼的地方，等它。', '溫室裡二十六度。學生說想住到冬天結束。']),
 ('deck', '觀鳥台', '欄杆鬆了，鳥還是每天來。', dict(wood=9, glass=4, paint=2),
  ['觀鳥台有欄杆，我檢查過三次，這樣我就敢站上去了。', '望遠鏡對準湖邊。遠遠那隻白的是別人，我在這裡。'],
  ['今天來了兩隻。牠們也在看我們，像拿著自己的小本子。', '綠繡眼來過，待了九秒。九秒裡面牠很忙。', '風大，先不上去。我在門口數鳥，數到五。']),
 ('bell', '鐘樓', '最高的一間，鐘已經很久沒有響了。', dict(brick=9, light=6, paint=4),
  ['鐘聲響了。湖邊聽得到，王國也聽得到，國王說他被嚇到一點點。', '學堂修好了。每一根木頭都是你搬來的。', '你可能不記得是哪一天，鐘會記得。'],
  ['今天敲了三下。第三下是給你的。', '鐘不趕人。它只告訴你，現在是這個時候。', '上面風很大。我站在樓梯下面，請你替我看一眼遠方。']),
]
def school():
    out = []
    for i, (id_, name, desc, need, done, daily) in enumerate(ROOMS, 1):
        out.append(dict(id=f'sch_{id_}', kind='school', title=name, body=desc, refId=id_, tag='room', sortOrder=i,
                        data=dict(need=','.join(f'{k}:{v}' for k, v in need.items()), done='|'.join(done), daily='|'.join(daily))))
    return out

def steps(id_, *t): return [dict(id=f'{id_}_{i}', text=x) for i, x in enumerate(t, 1)]
def bosses():
    b = lambda id_, name, shape, color, desc, unit, hp, st, bells, tickets, seals, drop, real, weak, phase: dict(
        id=id_, name=name, shape=shape, colorHex=color, desc=desc, unit=unit, hpMax=hp, hp=hp, steps=st, rewardBells=bells, rewardTickets=tickets, rewardSeals=seals,
        dropFragmentId=drop, dropQty=2, realReward=real, weak=weak, phaseLine=phase)
    s1 = steps('b12m', '打開訊息列表，看一眼就關掉', '挑一個最好回的，回一個貼圖', '回一封短的：「收到，我晚點看」', '把不用回的滑掉三則', '回一封放最久的，一句就好', '剩下的先收著，今天到這裡')
    s2 = steps('b12f', '把要申請的東西叫什麼名字寫下來', '找到要用的證件，放在一起', '問一個問題：打電話、傳訊息或問人', '填第一格', '再填三格', '送出去，或約好送出去的日子')
    s3 = steps('b12p', '寫下要講的第一句話', '寫下要問的一件事', '選一個時間，白天比較好', '撥出去，沒人接也算打中', '把聽到的記成一行')
    s4 = steps('b12h', '拍一張照片，日期也拍進去', '量一下大概多大', '先用現有的東西擋著', '寫一句話給可以幫忙的人', '約一個日子')
    return [
        b('bs12_giant', '交稿巨人', 'cloud', '#F2B23A', '站起來比房子還高。你每畫一會兒，牠就矮一點。', 'min', 120, [], 800, 2, 2, 'fr_ink', '交稿那天，整晚玩想玩的遊戲', '接案,畫畫', '牠蹲下來了。原來只是站得太高。'),
        b('bs12_msgs', '堆積如山的訊息', 'ghost', '#8B9DF2', '每一封都在小聲說話，全部加起來就很大聲。', 'step', len(s1), s1, 500, 1, 1, 'fr_thread', '關掉通知兩小時', '社交邊界', ''),
        b('bs12_form', '申請表石像', 'maze', '#A9B4BE', '站著不動，身上都是格子。填一格，牠就掉一塊。', 'step', len(s2), s2, 600, 2, 1, 'fr_page', '躺著看一集想看的', '金錢', ''),
        b('bs12_phone', '鈴聲蟲', 'fog', '#EF8C62', '電話一響牠就變大。寫好第一句話，牠會縮一半。', 'step', len(s3), s3, 450, 1, 1, 'fr_shell', '講完之後，一個人安靜半小時', '社交邊界', ''),
        b('bs12_hole', '房間的破洞怪', 'slime', '#B98A5A', '躲在牆角、門板和水管旁邊。拍了照，牠就跑不掉了。', 'step', len(s4), s4, 450, 1, 1, 'fr_moss', '把弄好的那個角落拍一張，只給自己看', '家園', ''),
    ]

def passes():
    T = [
     (31,'bells',120,'',''),(32,'sticker',1,'season','四季貼紙'),(33,'tickets',1,'',''),(34,'fragment',2,'fr_mint',''),(35,'real',0,'泡一壺好茶，整壺都是你的',''),
     (36,'bells',150,'',''),(37,'sticker',1,'school','學堂貼紙'),(38,'fragment',2,'fr_moon',''),(39,'seals',1,'',''),(40,'room',1,'rm12_screen','家具：白鷺屏風'),
     (41,'bells',180,'',''),(42,'tickets',2,'',''),(43,'sticker',1,'calm','冷靜貼紙'),(44,'fragment',3,'fr_page',''),(45,'title',0,'雪夜的',''),
     (46,'bells',200,'',''),(47,'real',0,'一整晚只開一盞小燈，其他都關掉',''),(48,'fragment',3,'fr_feather',''),(49,'seals',2,'',''),(50,'room',1,'rm12_stove','家具：小火爐'),
     (51,'bells',250,'',''),(52,'sticker',1,'bubble','泡泡貼紙'),(53,'tickets',2,'',''),(54,'real',0,'睡到自然醒，幾點起來都不用交代',''),(55,'title',0,'茶會主人',''),
     (56,'bells',300,'',''),(57,'fragment',3,'fr_stardust',''),(58,'tickets',3,'',''),(59,'seals',3,'',''),(60,'room',1,'rm12_table','終章：雪夜茶席，和霖蘅坐一個晚上'),
    ]
    out = []
    for lv, t, n, x, lab in T:
        e = dict(id=f'pl_{lv}', lv=lv, type=t, amount=n, label=lab)
        if t == 'fragment': e['fragmentId'] = x
        elif x: e['text'] = x
        if t == 'title': e['partKind'] = 'suffix' if lv == 55 else 'prefix'
        out.append(e)
    return out

def achievements():
    A = [('dex1','手札的第一行','收進第一個看見的東西','feather','#6CC97A','dexSeen',1),('dex20','口袋裡的二十種','五本手札一共收進 20 種','leaf','#6CC97A','dexSeen',20),('dex50','走路會停下來的人','五本手札一共收進 50 種','bird','#5EB9E8','dexSeen',50),('dex98','五本都寫滿了','五本手札一共收進 98 種','book','#F2B23A','dexSeen',98),
         ('st10','貼紙入門','收到 10 種貼紙','sticker','#F49AB5','stickersGot',10),('st40','貼紙小盒','收到 40 種貼紙','sticker','#F2A3BE','stickersGot',40),('st120','貼紙博物館','收到 120 種貼紙','sticker','#8E7BEF','stickersGot',120),
         ('sch1','門開了','修好學堂的第一間','door','#4FB3A5','schoolRooms',1),('sch5','上課鐘','修好學堂的五間','school','#4FB3A5','schoolRooms',5),('sch9','開學典禮','整座學堂都修好了','bell','#F2B23A','schoolRooms',9),
         ('rest7','休息也會前進','在休息之路走了 7 格','moon','#7F8CE0','restSteps',7),('rest30','很會休息的人','在休息之路走了 30 格','bed','#7F8CE0','restSteps',30),
         ('ally5','有人站在前面','請霖蘅或艾洛幫忙 5 次','shield','#5FBF8F','allyHelps',5),('calm5','水面很靜','忍過 5 次想買的衝動','leaf','#5FBF8F','coolingReleased',5)]
    return [dict(id=f'ach12_{i}', title=t, desc=d, icon=ic, colorHex=c, stat=s, gte=g, sortOrder=1200 + k) for k, (i, t, d, ic, c, s, g) in enumerate(A)]

def quests():
    Q = [('low','看窗外十秒，找一個東西收進手札','身心',1,70,1,['mind'],'天空、鳥、葉子都算。窗簾也可以先拉開一點點。'),
         ('low','聽見一種聲音，寫下它像什麼','身心',1,60,0,['mind'],'鳥叫、冷氣、鄰居的電視都算。'),
         ('low','泡一杯熱的，或倒一杯冰的，看它十秒再喝','自我照顧',3,70,0,['care'],'喝什麼都可以，沒有咖啡因的比較好睡。'),
         ('daily','走到門口再回來，路上看到的一樣東西收進手札','身體',5,90,1,['body','mind'],'走到門口就算完成，出去是加分。'),
         ('daily','畫一片葉子，三條線就好','畫畫',5,90,0,['art'],'葉脈一條、輪廓兩條。'),
         ('daily','把一個角落的東西放回它的位置','環境',5,90,0,['home'],'學堂會收到一份木料。'),
         ('daily','用英文說出今天的天氣，一句','英文',2,80,0,['english'],'例如：It is cloudy, and I like it.'),
         ('daily','替霖蘅想一個今天的課名','創作',3,80,0,['write'],'例如「人類為什麼要排隊」。'),
         ('weekly','認識一種新的鳥，知道牠叫什麼名字','學習',15,160,1,['study'],'用聽的、用看的、用查的都可以。'),
         ('weekly','把這週收進手札的東西畫成一小頁','畫畫',30,220,2,['art'],'一個圖示配一行字，畫壞了也貼上去。'),
         ('weekly','給一件還沒修的東西拍照，記在 App 裡','環境',10,150,1,['home'],'先記下來就好，修是之後的事。'),
         ('weekly','整理一次杯子或茶葉，挑出最常用的','環境',15,150,1,['home'],'其他的收起來，不用丟。')]
    return [dict(id=f'q12_{i:02d}', tier=t, title=ti, category=c, durationMin=m, rewardBells=b, rewardTickets=k, tags=tg, note=n, sortOrder=1200 + i) for i, (t, ti, c, m, b, k, tg, n) in enumerate(Q, 1)]

def pack2():
    return {'records': dex() + school(), 'bosses': bosses(), 'pass_levels': passes(), 'achievements': achievements(), 'quests': quests()}

def pack3():
    words = [dict(id=f'vg_{i:03d}', word=w, partOfSpeech=pos, zh=zh, examples=[f'{ex}　{ez}'], imagery=im, source='game', createdAt=f'2026-12-25T00:{i//60:02d}:{i%60:02d}Z') for i, (w, pos, zh, ex, ez, im) in enumerate(rows('game_words.txt'), 1)]
    chores = [dict(id=f'ch_{k}', kind='petrec', title=t, tag='chore', sortOrder=i, data=dict(icon=ic)) for i, (k, t, ic) in enumerate((('water', '換水', 'drop'), ('food', '倒飼料', 'bowl'), ('litter', '清貓砂', 'broom'), ('hay', '補提摩西草、看兔兔', 'rabbit'), ('look', '每一隻都看一眼', 'eye')), 1)]
    return {'vocab_cards': words, 'records': chores}
