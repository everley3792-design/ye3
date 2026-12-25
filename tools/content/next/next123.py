"""12.3 點子庫：吃什麼、去哪裡、隱藏的印章、幾件小任務。"""
from build_next import rows

def dishes():
    return [dict(id=f'dish_{i:02d}', kind='dish', title=n, body=note, tag=where, num=float(cost), num2=float(eff), sortOrder=i,
                 data=dict(need=need, icon=ic)) for i, (n, where, cost, eff, need, ic, note) in enumerate(rows('dishes.txt'), 1)]

def places():
    return [dict(id=f'place_{k}', kind='place', title=n, body=line, sortOrder=i, data=dict(addr=a, hours=h, tel=t, tags=tg, checked='2026 年 12 月'))
            for i, (k, n, a, h, t, tg, line) in enumerate(rows('places.txt'), 1)]

# 隱藏的印章：蓋上之前只看得到「？？？」
HIDDEN = [
 ('still3', '你還在', '連續三天什麼都沒做，但你還在。這樣就夠了。', 'leaf', '#6CC97A', 'still3', 1),
 ('door14', '門沒有鎖', '離開了很多天，又走回來。', 'door', '#C98F4E', 'backAgain', 1),
 ('lamp3', '凌晨的燈', '凌晨三點到五點之間打開過。水在手邊嗎？', 'lamp', '#F2B23A', 'deepNight', 1),
 ('early', '太陽還在就收工', '下午六點以前按了「今天先這樣」。', 'sun', '#F7B267', 'earlyDone', 1),
 ('same', '整整齊齊', '鈴錢剛好是同一個數字排成一排。', 'bells', '#E0A048', 'sameDigits', 1),
 ('call', '接起來了', '接了霖蘅的電話。', 'phone', '#4FB3A5', 'kit_call', 1),
 ('tea10', '茶葉認得你', '在十個不同的日子和霖蘅泡茶。', 'teapot', '#4FB3A5', 'kit_brew', 10),
 ('letgo3', '它可以不屬於我', '放下過三樣原本很想要的東西。', 'box', '#7F8CE0', 'coolingReleased', 3),
 ('isle5', '這裡一直都在', '去過五次避難小島。', 'umbrella', '#4CC4C9', 'escapes', 5),
 ('roll10', '點名完畢', '毛孩卡寫了十隻。', 'paw', '#77C35B', 'petCards', 10),
 ('author', '你也是圖鑑作者', '自己在手札裡加了一種。', 'feather', '#5EB9E8', 'dexOwn', 1),
 ('mush10', '床邊的森林', '睡眠小燈長出十種蘑菇。', 'mushroom', '#F08FA8', 'mushKinds', 10),
 ('comic', '四格就是一個故事', '畫完一張四格漫畫。', 'grid', '#F2A3BE', 'kit_comic', 1),
 ('stay', '房客一號', '在自己家入住了一次。', 'hotel', '#8B9DF2', 'kit_stay', 1),
]
def hidden():
    return [dict(id=f'hd_{k}', title=t, desc=d, icon=ic, colorHex=c, stat=s, gte=g, sortOrder=1300 + i) for i, (k, t, d, ic, c, s, g) in enumerate(HIDDEN)]

def quests():
    Q = [('low','把腦袋裡的一件事丟進「先丟進來」','整理',1,60,0,['mind'],'錄一句話也可以，之後再分類。'),
         ('low','打開冰箱看一眼，記下最快到期的那樣','飲食',1,60,0,['home'],'看到就好，不用今天吃掉。'),
         ('low','讓「吃什麼」幫你抽三個，選一個吃','飲食',2,70,0,['care'],'選不出來就再抽一次。'),
         ('daily','抽一組配色，用它塗三個色塊','畫畫',5,90,0,['art'],'塗在便條紙上也算。'),
         ('daily','拍下今天的一張收據','金錢',1,70,0,['money'],'金額可以之後再補。'),
         ('weekly','畫一張四格，火柴人也可以','畫畫',30,220,2,['art'],'第四格最重要，其他三格是在等它。'),
         ('weekly','在家住一晚飯店：換枕套、關大燈、放一首歌','自我照顧',20,200,1,['care','home'],'房卡在「去哪裡」裡面拿。'),
         ('weekly','去一個有冷氣又不用錢的地方坐十分鐘','外出',40,220,2,['body','mind'],'坐下就算完成。帶水。')]
    return [dict(id=f'q123_{i:02d}', tier=t, title=ti, category=c, durationMin=m, rewardBells=b, rewardTickets=k, tags=tg, note=n, sortOrder=1230 + i) for i, (t, ti, c, m, b, k, tg, n) in enumerate(Q, 1)]

def pack4():
    return {'records': dishes() + places(), 'achievements': hidden(), 'quests': quests()}
