// File: app/src/main/java/app/everley/lifaos/data/content/TarotBook.kt
package app.everley.lifaos.data.content

/** 塔羅的書：78 張牌 × 四個面向、元素、數字、星象、牌和牌之間的關係。全部自己寫的。 */
object TarotBook {
    enum class Side(val label: String, val icon: String) { LOVE("愛情與關係", "heart"), WORK("創作與工作", "brush"), SELF("自己", "leaf"), MONEY("金錢", "gem") }
    enum class Suit(val zh: String, val en: String, val element: String, val about: String, val color: String) {
        WANDS("權杖", "Wands", "火", "行動、熱情、想做的事", "#F0875A"), CUPS("聖杯", "Cups", "水", "感情、直覺、關係", "#5EB9E8"),
        SWORDS("寶劍", "Swords", "風", "想法、語言、決定", "#9AA7C9"), COINS("錢幣", "Pentacles", "土", "身體、金錢、每天的生活", "#C9A24A"),
    }

    // 英文名|愛情|創作工作|自己|金錢
    private const val RAW = """
The Fool|心動不用先寫企劃書。先走過去打個招呼。|畫一張不知道要拿來做什麼的圖，今天它最重要。|你可以不知道終點，還是把鞋子穿上。|小小地試，賠得起的那一種。
The Magician|把想說的話說出口，它就會變成真的事。|工具都在桌上了。挑一樣，從今天這一筆開始。|你一直都有能力，只是忘了把它叫出來。|用已經有的東西，換你想要的東西。
The High Priestess|沒說出來的部分也聽得見。先不追問，坐近一點。|先別急著給別人看，它還在長。|答案比問題早到，它在你安靜的地方等。|合約多看一遍，那個怪怪的感覺是有道理的。
The Empress|被好好疼愛不需要先表現好。|作品像植物，今天只要澆水，不用拔高。|吃一頓熱的，摸一摸軟的東西，那也是正事。|錢會喜歡待在你照顧得好的地方。
The Emperor|說清楚可以和不可以，關係反而會變輕鬆。|訂一個小小的規則：幾點開始，幾點停。|你有權利決定誰可以進來。|給每一筆錢一個位子，它就不會亂跑。
The Hierophant|問問那對你羨慕的伴侶，他們是怎麼吵架的。|拆一張喜歡的作品來學，基本功會接住你。|傳統可以留下喜歡的部分，其他的輕輕放回架上。|老方法先試：記帳、分開放、慢慢存。
The Lovers|選一個能讓你更像自己的人。|選那個想到就會笑的題目。|你的兩個部分今天想牽手，不要只聽一邊。|花在真的重要的地方，心裡就不會空空的。
The Chariot|兩個人往同一邊看，才拉得動這台車。|今天只有一個方向，其他的先停在路邊。|你可以同時害怕和前進。|訂一個數字，然後往那邊開。
Strength|溫柔地說，比大聲說更有力量。|難的那一段用摸的，不要用打的。|你心裡那隻很兇的，其實只是餓了。|看見想衝動買東西的自己，先摸摸頭，再決定。
The Hermit|需要一個人待一下，不代表不愛了。|關掉別人的作品，回來看自己的。|你手上那盞燈，照一步就夠走一步。|安靜地看一次帳，不用告訴任何人。
Wheel of Fortune|緣分轉過來的時候，剛好你在就好。|突然來的機會，先說「我想一下」，再說好。|今天跟昨天不一樣，明天也會不一樣。|有進有出是正常的，在高的時候留一點。
Justice|公平不是一人一半，是兩個人都覺得被看見。|報價寫清楚，修改幾次也寫清楚。|對自己也要用同一把尺，不要用比較硬的那把。|該付的付、該收的收，心裡會很清爽。
The Hanged Man|先不用解決，換到他的位子坐一下。|把畫倒過來看，你會發現哪裡歪了。|停下來不是退步，是換一種看法。|這筆錢先不動，等一等會看得更清楚。
Death|有些相處的方式可以在這裡說再見，人不一定要。|舊的風格謝謝你，新的正在長牙。|你不用帶著全部的自己往前走。|停掉一個早就沒在用的訂閱。
Temperance|一點點你，一點點我，慢慢倒，不會灑出來。|兩種風格混在一起試試，比例多調幾次。|今天剛剛好就好。|花一點，存一點，兩邊都有份。
The Devil|分得清楚嗎：是想念，還是習慣？|完美主義也是一條鍊子，它其實沒有鎖。|你看見它了，它就沒有那麼大了。|那個「再買一個就好」的聲音，今天先請它坐下。
The Tower|真話有時候會弄倒一些東西，留下來的才是真的。|砍掉重練會痛，可是地基會是你的。|垮掉的是殼。你還在。|先確定手上有多少，再看下一步，不用一次處理完。
The Star|經過很多以後，還是可以輕輕地喜歡一個人。|這個作品會遇到懂的人，把它放出去吹吹風。|你正在好起來，用你自己的速度。|慢慢會有的。今天先許一個具體的數字。
The Moon|先不要猜他的訊息，天亮再問。|做夢夢到的畫面，趁沒忘記先畫下來。|看不清楚的時候，走慢一點就好，不用停。|數字糊糊的地方，先不要簽名。
The Sun|一起大笑一次，就會記很久。|這張可以大聲地放出去！|你今天可以什麼都不用證明，曬太陽就好。|好消息可以慶祝，小小一份甜點剛剛好。
Judgement|舊的事情可以重新說一次，用現在的聲音。|過去的作品裡有一張在叫你，去把它畫完。|原諒那時候的你，那時候已經盡力了。|把以前的帳翻出來整理一次，就可以往前走。
The World|走了一大圈，發現你們還在同一張桌子邊。|完成了。先放煙火，再想下一個。|所有的你都到齊了。|這個階段的目標到了，給自己一個紀念品。
Ace of Wands|有一個人，讓你突然很想出門。|火花來了，先畫三十秒，不用找對的紙。|你身體裡有一根火柴，剛剛擦亮了。|新的賺錢點子先小小試一次。
Two of Wands|兩個人的未來長什麼樣？先畫出來給對方看。|在桌上攤開地圖，選兩條路裡比較亮的那條。|往窗戶外面看，你可以去比這裡更遠的地方。|列出三個月的計畫，不用太細。
Three of Wands|距離遠也沒關係，船在路上了。|作品寄出去了，等回信的時候先做下一個。|你已經出發了，回頭看看，岸邊很遠了。|之前的付出正在回來的路上。
Four of Wands|可以把這個人帶回家吃飯。|完成一個階段，辦一個兩個人的派對也算。|你有一個可以回去的地方，也可能就是你自己。|花在家裡的錢，會每天回來謝你。
Five of Wands|在吵的其實是「誰比較累」。先喝水。|很多點子在打架，讓它們一個一個講。|心裡很吵的時候，先請一個聲音留下來。|不用跟別人比誰便宜，先算自己的。
Six of Wands|讓他知道你為他驕傲，要說出來。|有人在看，也有人在鼓掌。收下，不要推。|你做到了，這一次先不要說「還好啦」。|把這次的成績換成下一次的報價。
Seven of Wands|你可以愛一個人，也可以說不。|你的風格不用投票表決。|站穩就好，不用贏過每一個人。|有人殺價的時候，記得你花了幾個小時。
Eight of Wands|訊息來得很快，回得慢也沒關係。|一口氣做完的好日子，手機先放遠一點。|事情一起動起來了，抓最亮的那一支。|款項或消息很快會到，先把資料準備好。
Nine of Wands|你可以不用每次都先把門鎖上。|剩最後一點點了，可以坐著做。|你撐很久了，這一段可以請人陪。|留一點備用的，會讓你睡得比較好。
Ten of Wands|不是所有的事都要你來扛，把一半遞過去。|案子接太多了，先把最重的那個分期。|放下一樣，什麼都不會垮。|把固定支出攤開來，拿掉一根柴。
Page of Wands|像小孩一樣直接：「我喜歡你，要不要一起玩？」|試一種沒用過的筆刷，畫壞也留著。|今天可以對什麼都說「這是什麼！」|花一點點買一個好奇心。
Knight of Wands|熱烈很好，記得明天也要在。|衝得很快的時候，先存檔。|你的熱情是真的，不需要一次用完。|看到就想買？把它放進冷靜箱睡一晚。
Queen of Wands|你發著光走進去，對的人會看過來。|把你的名字大大地簽在作品上。|貓在你腳邊，太陽在你頭上，你很好。|你開的價錢配得上你。
King of Wands|帶路的人也可以問路。|你看得見整個世界觀，一塊一塊蓋就好。|把願景寫成一句話，貼在看得到的地方。|像老闆一樣想，也要像老闆一樣放假。
Ace of Cups|心滿出來了，可以倒一點給別人。|今天的作品從一種感覺開始，不從題目開始。|你值得被溫柔地裝滿。|為心裡真的喜歡的東西花一點點。
Two of Cups|兩個杯子輕輕碰一下，那個聲音就是答案。|合作會很順，先把話說清楚再開始。|跟自己和好，像跟朋友和好那樣。|兩個人的錢，坐下來一起看。
Three of Cups|朋友也是一種很深的愛。|找兩個人一起畫，會笑得很大聲。|今天被一群溫暖的聲音圍著，讓他們圍。|聚會的預算先說好，就可以放心玩。
Four of Cups|有人把杯子遞過來了，你抬頭看看。|沒有靈感的時候，散步也是工作。|無聊是在告訴你，你想要別的了。|先看看已經有的，再看想買的。
Five of Cups|難過就難過一下。還有兩杯站著，等你轉身。|那張畫壞的，教會你的比畫好的多。|你可以哭完再站起來，不急。|過去的損失先到這裡，不用再罰自己一次。
Six of Cups|像小時候那樣，把最喜歡的那顆糖給對方。|回去看看你小學時畫的東西，那裡有寶藏。|小時候的你今天想出來玩。|買一個以前沒買到的小東西給那時候的自己。
Seven of Cups|他是真的那樣，還是你把他想成那樣？|點子太多了，全部寫下來，再閉眼睛選一個。|雲上面的城堡很美，先選一座蓋樓梯。|想要的東西列出來，睡一覺，看哪個還在。
Eight of Cups|離開也可以是很溫柔的動作。|這個案子不適合你了，好好交接，然後往山那邊走。|你聽見心裡在說「不是這裡」，那是真的。|停止往沒有底的杯子倒水。
Nine of Cups|你想要的那種幸福，今天有一點點樣子了。|對自己的作品說一次「我好喜歡」。|坐下來，看看你已經有的這一排。|願望的那筆錢正在成形，繼續放。
Ten of Cups|家不一定是血緣，是一回去就會鬆一口氣的地方。|做出來的東西會讓一家人圍過來看。|彩虹在你家屋頂上，你抬頭就好。|花在一起吃飯的錢，永遠不虧。
Page of Cups|杯子裡跳出一條魚，牠說牠有話要說。聽牠說。|奇怪的點子最可愛，不要先笑它。|你的敏感是一種天線，今天收訊很好。|為一個小小的浪漫留一點預算。
Knight of Cups|有人正帶著一杯心意慢慢走過來。|今天適合畫情書，不管最後寄不寄。|跟著心走，也記得帶水和鑰匙。|漂亮的東西先問一句：我會用它幾次？
Queen of Cups|你聽得懂沒說出口的話。也要有人這樣聽你。|讓感覺先說，技術之後會跟上來。|把照顧別人的那雙手，今天拿來抱自己。|心情不好的時候先不要結帳。
King of Cups|海很大，船很穩。你可以這樣愛一個人。|把強烈的情緒放進作品裡，它裝得下。|你有感覺，但你不是那個感覺。|平靜的時候做的決定，會比較對。
Ace of Swords|一句清楚的真話，比十句猜測溫柔。|想法變得很利，趁現在寫下來。|霧散了一塊，你看見那個字了。|把數字寫下來，就沒有想像中可怕。
Two of Swords|暫時不選也是一種選擇，記得訂一個日期。|兩個版本都存，明天早上再看一次。|先把眼罩拿下來，不用馬上做決定。|多問一個人的意見，再決定這筆錢。
Three of Swords|會痛，因為是真的。今天先被抱一下。|把難過的顏色用掉，它會變成很好的一張。|這個傷口有名字了，就會開始好。|為了止痛買的東西，先放著三天。
Four of Swords|一起安靜地躺著，不用講話。|停一天。作品會在你睡覺的時候想好。|休息是今天的主線任務。|今天不看帳戶，也不下決定。
Five of Swords|吵贏了，可是桌邊沒有人了。值得嗎？|有些留言不用回。|你可以離開一場不需要你贏的仗。|不要為了賭一口氣花錢。
Six of Swords|兩個人一起搬離那片很吵的水。|換一個地方工作，會順很多。|你正在離開，慢慢的，可是真的在離開。|把錢從擔心的地方，移到安穩的地方。
Seven of Swords|藏起來的那件事，說出來會比較輕。|想個聰明的捷徑，記得署名和來源。|你在躲什麼呢？先跟自己老實說就好。|細字條款要看，特別是免費的那種。
Eight of Swords|你以為他不會懂，可是你還沒說。|限制是你自己畫的線，擦掉一條看看。|繩子很鬆，往右走一步就出來了。|不是沒有辦法，是還沒打開那封帳單。
Nine of Swords|半夜想到的壞事，有一半天亮就不見了。|先睡。這張圖明天看會好很多。|你擔心的事還沒有發生。開一盞小燈，喝口水。|睡不著時不要算錢，明天中午再算。
Ten of Swords|這段到這裡就好。天邊已經有一點亮了。|最糟的版本已經過去了，新檔案，重新命名。|已經到底了，所以接下來只會往上。|先停損，再喘一口氣，然後找一個人談。
Page of Swords|問清楚，用好奇的語氣，不是查案的語氣。|今天適合學一個新快捷鍵。|你的腦袋是一隻很機靈的鳥，給牠一根樹枝停。|比較三家價錢，你很會這個。
Knight of Swords|話很快就會衝出去，先在心裡唸一遍。|速度很好，方向再確認一次。|不用今天解決全部，先解決一件。|限時特價？通常下個月還會有。
Queen of Swords|界線說清楚的人，擁抱起來比較安心。|剪掉不需要的，留下來的會更漂亮。|你看得很透，也可以對自己放水一點。|該拒絕的帳，今天就拒絕。
King of Swords|講道理的時候，也牽著他的手。|把流程寫成三步，照著走。|用腦袋做決定，用心收尾。|找懂的人問一次，專業值得付錢。
Ace of Pentacles|一起種一個小盆栽，看它長大。|一個實際的機會放在你手心，它需要今天澆水。|從身體開始：水、飯、睡覺。|第一枚硬幣放進罐子的聲音很好聽。
Two of Pentacles|兩個人都很忙，約一個十分鐘就好。|兩顆球輪流拋，先不要加第三顆。|搖搖晃晃也是一種平衡。|這個月有點擠，把大的往後挪一格。
Three of Pentacles|一起完成一件東西，感情會變厚。|你的手藝被看見了，問問他們最喜歡哪裡。|有人願意跟你一起蓋，讓他幫忙拿磚頭。|專業合作的錢，要先談好怎麼分。
Four of Pentacles|抱太緊的時候，兩個人都不能呼吸。|舊作品不用全部留在手上，放出去。|你守得很好，可以鬆開一根手指。|存錢很棒，也留一點給今天的你。
Five of Pentacles|外面下雪，可是窗戶是亮的，你可以敲門。|沒有案子的時候，先去找認識的人聊聊。|你不用一個人撐，說一句「我需要幫忙」。|先問有哪些資源可以用，那是為你準備的。
Six of Pentacles|給得剛好，收得也剛好，天平會自己平。|教別人一點你會的，會有東西回來。|收下幫忙，也是一種能力。|能給就給一點，不能給也不用抱歉。
Seven of Pentacles|感情像種番茄，今天看起來沒動，根在長。|退兩步看看進度，你已經做很多了。|不用拔起來檢查，相信你種下去的。|這筆投入還要再等等，先記下日期。
Eight of Pentacles|好好相處也是一種每天練習的手藝。|再畫一個。第八個會跟第一個完全不一樣。|你在變厲害，慢到自己看不出來。|手藝會變成錢，先把作品集更新一張。
Nine of Pentacles|你一個人也很完整，所以可以好好選人。|把工作做到自己喜歡的樣子，不用問任何人。|在自己的花園走一圈，這些都是你種的。|享受一樣你自己賺來的東西。
Ten of Pentacles|想跟這個人一起變老，連狗的名字都想好了。|做一個可以留很久的東西。|你正在變成後來的人的祖先。|想五年後的家，每個月放一塊磚。
Page of Pentacles|學著愛一個人，像學一門新手藝。|上一堂課，或跟著影片做完一次。|今天的你是認真的學生，字寫得慢也很好。|從記帳三天開始，三天就好。
Knight of Pentacles|他不會說好聽的，但是每天都在。|每天固定一小段，會比一次熬夜走得遠。|慢，可是一直在動，這就是你的速度。|自動轉帳是你的好朋友。
Queen of Pentacles|把家裡弄得暖暖的，等他回來，也等你自己。|舒服的椅子和一杯茶，今天也是工具。|你把所有人餵飽了。你呢？|會過日子的人，錢包和冰箱都有一點滿。
King of Pentacles|可靠就是最浪漫的事。|把創作當一間小公司，好好經營它。|你站得很穩，因為每一塊地磚都是自己鋪的。|長長久久地看，不急著今天就贏。
"""
    private val book: Map<String, List<String>> by lazy { RAW.trim().lines().associate { l -> val a = l.split("|"); a[0] to a.drop(1) } }
    fun side(en: String, s: Side): String = book[en]?.getOrNull(s.ordinal).orEmpty()
    val size: Int get() = book.size

    fun suit(en: String): Suit? = Suit.entries.firstOrNull { en.endsWith("of ${it.en}") }
    private val RANKS = listOf("Ace", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Page", "Knight", "Queen", "King")
    /** 1～10 是數字牌，11～14 是侍者騎士皇后國王；大牌是 0 */
    fun rank(en: String): Int = if (suit(en) == null) 0 else RANKS.indexOf(en.substringBefore(" of ")) + 1
    private val NUM = listOf("", "開始、種子", "兩邊、選擇", "長出來、合作", "穩定、休息", "變動、考驗", "回到和諧", "停下來想", "力量、前進", "快完成了", "一輪走完", "好奇的學生", "正在路上的人", "成熟地擁有", "負責、帶領")
    fun numberNote(en: String): String = NUM.getOrElse(rank(en)) { "" }

    private val MAJOR = listOf("The Fool" to "天王星・風", "The Magician" to "水星", "The High Priestess" to "月亮", "The Empress" to "金星", "The Emperor" to "牡羊座", "The Hierophant" to "金牛座", "The Lovers" to "雙子座", "The Chariot" to "巨蟹座", "Strength" to "獅子座", "The Hermit" to "處女座", "Wheel of Fortune" to "木星", "Justice" to "天秤座", "The Hanged Man" to "海王星・水", "Death" to "天蠍座", "Temperance" to "射手座", "The Devil" to "摩羯座", "The Tower" to "火星", "The Star" to "水瓶座", "The Moon" to "雙魚座", "The Sun" to "太陽", "Judgement" to "冥王星・火", "The World" to "土星").toMap()
    // 小牌 2～10 各管黃道的十度：權杖是火象星座、聖杯水象、寶劍風象、錢幣土象
    private val DECAN = mapOf(
        Suit.WANDS to listOf("牡羊座・火星", "牡羊座・太陽", "牡羊座・金星", "獅子座・土星", "獅子座・木星", "獅子座・火星", "射手座・水星", "射手座・月亮", "射手座・土星"),
        Suit.CUPS to listOf("巨蟹座・金星", "巨蟹座・水星", "巨蟹座・月亮", "天蠍座・火星", "天蠍座・太陽", "天蠍座・金星", "雙魚座・土星", "雙魚座・木星", "雙魚座・火星"),
        Suit.SWORDS to listOf("天秤座・月亮", "天秤座・土星", "天秤座・木星", "水瓶座・金星", "水瓶座・水星", "水瓶座・月亮", "雙子座・木星", "雙子座・火星", "雙子座・太陽"),
        Suit.COINS to listOf("摩羯座・木星", "摩羯座・火星", "摩羯座・太陽", "金牛座・水星", "金牛座・月亮", "金牛座・土星", "處女座・太陽", "處女座・金星", "處女座・水星"),
    )
    fun star(en: String): String { MAJOR[en]?.let { return it }; val s = suit(en) ?: return ""; val r = rank(en); return if (r in 2..10) DECAN.getValue(s)[r - 2] else if (r == 1) "${s.element}元素的種子" else "${s.element}元素裡的${listOf("土", "風", "水", "火")[r - 11]}" }

    // ───────── 牌和牌之間 ─────────
    private val PAIRS = listOf(
        Triple("The Sun", "The Moon", "太陽和月亮一起來了：清楚的你和感覺的你，今天都有話要說。"), Triple("The Lovers", "Two of Cups", "兩張都在說連結。心裡如果有一個名字，它現在很亮。"), Triple("The Tower", "The Star", "高塔後面跟著星星：先鬆動，然後就看得見天空了。"),
        Triple("Death", "The World", "一個結束和一個圓滿，像把一本書闔上，再打開下一本。"), Triple("The Fool", "The World", "起點和終點碰在一起，你走完一圈，又要出發了。"), Triple("The Magician", "The High Priestess", "手和直覺同時在線：想好的事，可以動手了。"),
        Triple("The Empress", "The Emperor", "柔軟和結構站在一起，家或作品正在成形。"), Triple("The Devil", "Strength", "那個拉著你的東西，和你溫柔的力量，剛好面對面。你比較大。"), Triple("The Hermit", "The Sun", "獨處之後有陽光，先充電，再出門。"),
        Triple("Nine of Cups", "The Star", "許願牌和希望牌，今天的願望可以寫得很具體。"), Triple("Ten of Cups", "Four of Wands", "兩張都是家。你想要的那個地方，正在往你這裡走。"), Triple("Nine of Swords", "Four of Swords", "睡不著的和該休息的一起來：今晚先把腦袋放在枕頭上就好。"), Triple("Three of Swords", "The Star", "痛是真的，正在好也是真的。"),
    )
    /** 這一桌牌合起來在說什麼。en 是英文牌名，rev 是不是逆位。 */
    fun combo(l: List<Pair<String, Boolean>>): List<String> {
        if (l.size < 2) return emptyList()
        val n = l.size; val out = ArrayList<String>(); val names = l.map { it.first }
        PAIRS.filter { it.first in names && it.second in names }.forEach { out += it.third }
        val maj = names.count { suit(it) == null }
        if (n >= 3 && maj * 2 > n) out += "大牌有 $maj 張，超過一半：這件事比平常的日子大一點，慢慢看。" else if (n >= 5 && maj == 0) out += "一張大牌都沒有：這是日常的事，用日常的方法就會動。"
        val by = names.mapNotNull { suit(it) }.groupingBy { it }.eachCount()
        by.maxByOrNull { it.value }?.let { (s, c) -> if (c >= 3 || (c == 2 && n <= 3)) out += "${s.zh}出現 $c 次，${s.element}很多：重點在${s.about}。" }
        if (n >= 4) Suit.entries.filter { it !in by }.let { m -> if (m.size == 1 && by.isNotEmpty()) out += "這一桌沒有${m[0].zh}：可以想想，${m[0].about}是不是被放在旁邊了。" }
        names.filter { rank(it) > 0 }.groupBy { rank(it) }.filter { it.value.size >= 2 }.forEach { (r, g) -> out += "${if (r == 1) "王牌" else if (r <= 10) "數字 $r" else listOf("侍者", "騎士", "皇后", "國王")[r - 11]}出現 ${g.size} 次：${NUM[r]}。${if (r >= 11) "也可能是身邊真的有這幾個人。" else ""}" }
        val rv = l.count { it.second }
        if (n >= 3 && rv * 2 > n) out += "逆位比較多：能量在往裡面走，先照顧自己這一邊，不用急著推。" else if (n >= 3 && rv == 0) out += "全部都是正位：路是通的，可以往前走。"
        return out.take(5)
    }

    // ───────── 牌陣：每個位置放在桌上的哪裡 ─────────
    /** x、y 用「幾張牌寬、幾張牌高」來算；turn 是橫放 */
    class Spot(val name: String, val x: Float, val y: Float, val turn: Boolean = false)
    class Spread(val id: String, val name: String, val note: String, val spots: List<Spot>)
    private fun row(vararg n: String) = n.mapIndexed { i, s -> Spot(s, i.toFloat(), 0f) }
    val spreads = listOf(
        Spread("one", "一張", "今天、這件事、這個人，問一個就好", row("這張牌")),
        Spread("time", "過去・現在・未來", "一件事的來龍去脈", row("過去", "現在", "未來")),
        Spread("choice", "抉擇", "兩條路各走過去看一眼", listOf(Spot("現在的你", 1f, 2.1f), Spot("走左邊", 0f, 1.05f), Spot("左邊的盡頭", 0f, 0f), Spot("走右邊", 2f, 1.05f), Spot("右邊的盡頭", 2f, 0f), Spot("還沒看到的", 1f, 0.5f))),
        Spread("two", "關係", "你、他，和中間那條線", listOf(Spot("你的心", 0f, 0f), Spot("他的心", 2f, 0f), Spot("你帶來的", 0f, 1.05f), Spot("他帶來的", 2f, 1.05f), Spot("中間的線", 1f, 0.5f), Spot("會往哪裡", 1f, 1.55f))),
        Spread("celtic", "凱爾特十字", "想把一件事從頭到尾看清楚", listOf(Spot("現在", 1f, 1.05f), Spot("擋在前面的", 1f, 1.05f, true), Spot("心裡想的", 1f, 0f), Spot("底下的原因", 1f, 2.1f), Spot("正在過去", 0f, 1.05f), Spot("正在過來", 2f, 1.05f), Spot("你自己", 3.15f, 3.15f), Spot("身邊的人", 3.15f, 2.1f), Spot("希望和害怕", 3.15f, 1.05f), Spot("可能的結果", 3.15f, 0f))),
        Spread("year", "年度", "十二個月，一個月一張，中間是整年的主題", (0 until 12).map { i -> Spot("${i + 1} 月", (i % 4).toFloat(), (i / 4) * 1.05f) } + Spot("整年的主題", 1.5f, 3.3f)),
        Spread("moon", "月相", "跟著一輪月亮走", listOf(Spot("新月：種下", 0f, 0.4f), Spot("上弦：推一把", 1f, 0f), Spot("滿月：看見", 2f, 0f), Spot("下弦：放下", 3f, 0.4f))),
    )
    /** 自己設計的：沒有排過位置就自動排好 */
    fun auto(names: List<String>): List<Spot> { val per = when { names.size <= 3 -> 3; names.size <= 8 -> 4; else -> 4 }; return names.mapIndexed { i, s -> val r = i / per; val inRow = minOf(per, names.size - r * per); Spot(s, (i % per) + (minOf(per, names.size) - inRow) / 2f, r * 1.05f) } }

    /** 霖蘅看著你的牌會說的話 */
    fun her(en: String, rev: Boolean, seed: Int): String {
        val s = suit(en)
        val l = when {
            rev -> listOf("牌倒過來了，牠可能只是想看看你的臉。", "逆位沒有不好，像毛衣穿反了，裡面比較暖。", "嗯……這張在說「慢一點」。我也是這樣想。")
            s == null -> listOf("大牌。你坐好，我去倒茶。", "這張我抽過，那天後來下雨了，可是很漂亮。", "它看起來認識你。")
            s == Suit.WANDS -> listOf("手暖暖的，對不對？那就是這張。", "你今天有火。小心頭髮。", "想做的話，我幫你把桌子收乾淨。")
            s == Suit.CUPS -> listOf("這杯是滿的。先喝一口再說話。", "你的心今天聲音比較大，我聽到了。", "是水的牌。想哭也可以，我有手帕。")
            s == Suit.SWORDS -> listOf("腦袋在吵架嗎？叫它們排隊。", "把劍放在門口，進來坐。", "想很多的人，手通常是冰的。給我。")
            else -> listOf("是土的牌。你吃飯了嗎？", "慢慢來，種子也沒有手錶。", "這張很重，可是很穩，像你抱貓的時候。")
        }
        return l[Math.floorMod(seed, l.size)]
    }
}
