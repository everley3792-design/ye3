// File: app/src/main/java/app/everley/lifaos/data/local/seed/SeedSpirit.kt
package app.everley.lifaos.data.local.seed

import app.everley.lifaos.data.local.entity.*
import java.time.LocalDate

/** 超自然工作台種子：Tulpa、幻境卡、Shifting 劇本與方法、塔羅、水晶。 */
internal object SeedSpirit {

    fun tulpas(now: String, today: LocalDate): List<TulpaEntity> = listOf(
        TulpaEntity("tp_lumi", "露米 Lumi", "奶油白長髮、薄荷色眼睛，身上有淡淡的雨後青草香。", "溫柔、話不多，總是先問「你今天累不累」。",
            "像遠處的木琴聲，輕輕的。", "雨天、熱可可、陪你畫線稿。", "#81F1F7", "", 42, today.minusDays(120).toString(), "", now),
        TulpaEntity("tp_kuri", "阿栗 Kuri", "栗子色短髮、圓眼鏡、穿著大一號的毛衣。", "開朗愛吐槽，但很會安慰人。",
            "帶笑意的清亮少年音。", "整理書架、星露谷、幫你想 OC 名字。", "#C48D3F", "", 38, today.minusDays(45).toString(), "", now),
    )

    fun wonderland(now: String): List<WonderlandCardEntity> = listOf(
        WonderlandCardEntity("wl_cabin", "23°C 的森林小屋", "木頭地板、窗外是杉木林。冷氣安靜地吹，桌上有一杯冰紅茶。", "#9DFFB0",
            listOf("涼涼的空氣貼在手臂上", "木頭和雨的味道", "遠處的鳥叫", "軟軟的毛毯"), now),
        WonderlandCardEntity("wl_library", "雨後圖書館", "高高的書架，雨聲打在玻璃天窗上，黑貓在窗台睡覺。", "#8B9DF2",
            listOf("紙頁的味道", "雨聲", "暖黃色的檯燈", "黑貓的呼嚕聲"), now),
        WonderlandCardEntity("wl_meadow", "幻絨庇護所的午睡草地", "一大片柔軟的草地，幻絨們在旁邊打滾，陽光剛好不刺眼。", "#FFF563",
            listOf("草地的觸感", "絨毛蹭過手背", "微風", "遠處的水聲"), now),
    )

    fun shiftScripts(now: String): List<ShiftScriptEntity> = listOf(
        ShiftScriptEntity("ss_hogwarts", "DR", "霍格華茲：入學那一年的秋天",
            "我收到了入學通知。城堡的走廊有烤南瓜的味道，我的寢室窗外看得到湖。我有很合得來的室友，也有一隻黑貓陪著我。",
            listOf("我的魔杖握起來很順手", "黑貓會在早上叫我起床", "圖書館是我最喜歡的地方"), "我想回家", true, now),
        ShiftScriptEntity("ss_hetiel", "DR", "赫堤爾界：幻絨庇護所的實習生",
            "我在幻絨庇護所當實習生，負責照顧剛從赫堤爾界的裂隙穿越過來的小傢伙們，幫園長替牠們找到契約者。",
            listOf("園長會在早上泡茶給我", "汐尾絨兔喜歡躲在我的口袋", "裂隙在夕陽時最亮"), "我想回家", true, now),
        ShiftScriptEntity("ss_home", "DR", "夢想居所：23°C 的森林小屋",
            "我自己一個人住在乾淨的小屋。冷氣恆溫 23°C，熱水澡的水壓很大，繪圖桌靠窗，毛孩們有各自的房間。",
            listOf("早上醒來精神很好", "存款很充足", "家人都平安"), "我想回家", false, now),
        ShiftScriptEntity("ss_cr", "CR", "原現實錨點",
            "這是我回到原現實的方式。在這裡，我一樣被照顧，Momo 和 Lingo 在等我。",
            listOf("Momo 和 Lingo 的體溫", "我的繪圖板", "Lumi 的聲音"), "Lifa 回家", false, now),
    )

    fun shiftMethods(now: String): List<ShiftMethodEntity> = listOf(
        ShiftMethodEntity("sm_raven", "Raven 法", listOf("平躺，四肢張開成海星", "從 100 倒數，每數一個數字接一句肯定語", "感覺身體變輕時，想像 DR 的房間", "在心裡說出自己的名字和 DR 的地點"), 20, now),
        ShiftMethodEntity("sm_alice", "愛麗絲夢遊仙境法", listOf("想像自己坐在樹下", "看見 DR 的人經過並跟上去", "掉進兔子洞，慢慢往下飄", "落地時睜開 DR 的眼睛"), 20, now),
        ShiftMethodEntity("sm_pillow", "枕頭法", listOf("把劇本或肯定語寫在紙上", "放在枕頭下面", "睡前默念 3 次「我在 DR 醒來」", "放鬆睡著就好"), 10, now),
        ShiftMethodEntity("sm_julia", "Julia 法", listOf("聽 Theta 波白噪音", "默念「我是，我是，我是」", "在 1:1 呼吸中想像 DR 的一個細節", "感覺到徵兆時，說出「我已經在了」"), 25, now),
        ShiftMethodEntity("sm_heartbeat", "心跳法", listOf("平躺，把手放在胸口", "專心感受自己的心跳", "想像 DR 的自己也在同一個節奏", "讓兩個心跳合在一起"), 15, now),
    )

    fun tarotDecks(now: String): List<TarotDeckEntity> = listOf(
        TarotDeckEntity("td_exile", "Exile Tarot", "深色調、帶著流浪與歸屬的意象。", "#3B3049", true, now),
        TarotDeckEntity("td_flower", "花影塔羅牌", "花朵與影子交織，溫柔的東方氣息。", "#FDC0C7", false, now),
        TarotDeckEntity("td_cat", "Curious Cat Tarot", "每一張都有貓，適合輕鬆的日常占卜。", "#F7B267", false, now),
    )

    fun tarotCards(now: String): List<TarotCardEntity> {
        data class C(val en: String, val zh: String, val kw: List<String>, val up: String, val rev: String)
        val cards = listOf(
            C("The Fool", "愚者", listOf("新的開始", "自由", "信任"), "放下顧慮，踏出第一步。新的旅程正在打開。", "先停一下也沒關係，確認腳下的路再出發。"),
            C("The Magician", "魔術師", listOf("顯化", "行動", "資源"), "你手上已經有需要的一切，現在就能開始創造。", "能量有點分散，先選一件事專心做。"),
            C("The High Priestess", "女祭司", listOf("直覺", "靜默", "內在知道"), "答案在你心裡，安靜下來就聽得見。", "外面的聲音太吵了，回到自己身上。"),
            C("The Empress", "皇后", listOf("豐盛", "滋養", "美"), "豐盛與美正在流向你，好好照顧自己的身體。", "先餵飽自己，再照顧別人。"),
            C("The Emperor", "皇帝", listOf("秩序", "邊界", "穩定"), "建立一個溫柔的結構，它會保護你。", "規則太硬了，給自己一點彈性。"),
            C("The Hierophant", "教皇", listOf("傳承", "學習", "信念"), "跟著有經驗的人學習，會走得更順。", "你可以用自己的方式相信。"),
            C("The Lovers", "戀人", listOf("選擇", "連結", "價值"), "選擇和你的價值同頻的事物與人。", "先和自己和好，連結就會跟著來。"),
            C("The Chariot", "戰車", listOf("前進", "意志", "方向"), "方向很清楚，穩穩地往前開。", "暫時繞路也是前進的一部分。"),
            C("Strength", "力量", listOf("溫柔的力量", "勇氣", "耐心"), "用溫柔馴服內在的野獸，你比想像中強。", "今天的力量是好好休息。"),
            C("The Hermit", "隱士", listOf("獨處", "內省", "指引"), "安靜不是退縮，是充電。你的燈會照亮路。", "獨處夠了的時候，可以慢慢出來曬太陽。"),
            C("Wheel of Fortune", "命運之輪", listOf("轉機", "循環", "時機"), "輪子正在轉向你這邊，好事接連發生。", "低點只是循環的一段，它會過去。"),
            C("Justice", "正義", listOf("平衡", "真實", "因果"), "誠實面對，事情會回到平衡。", "對自己公平一點，不要太嚴格。"),
            C("The Hanged Man", "吊人", listOf("換個角度", "暫停", "放手"), "暫停一下，換個角度看，答案就出現了。", "卡住的時候，先放手一件事。"),
            C("Death", "死神", listOf("結束", "轉化", "新生"), "舊的篇章溫柔地結束，新的正在發芽。", "放不下也沒關係，轉變會自己發生。"),
            C("Temperance", "節制", listOf("調和", "耐心", "療癒"), "慢慢調和，剛剛好就是最好。", "步調有點亂，先回到呼吸。"),
            C("The Devil", "惡魔", listOf("執著", "誘惑", "覺察"), "看見讓你卡住的習慣，覺察就是鬆綁的開始。", "鎖鏈其實是鬆的，你隨時可以離開。"),
            C("The Tower", "高塔", listOf("突破", "釋放", "重建"), "不穩的東西倒下，是為了蓋更好的。", "改變可以慢慢來，不用一次推倒。"),
            C("The Star", "星星", listOf("希望", "療癒", "願望"), "今天適合許一個很小的願，宇宙聽得見。", "希望還在，只是被雲擋住一下。"),
            C("The Moon", "月亮", listOf("潛意識", "夢", "直覺"), "夢和直覺在跟你說話，記下來。", "霧會散的，不用急著看清楚。"),
            C("The Sun", "太陽", listOf("喜悅", "成功", "活力"), "溫暖的好消息，像曬過太陽的被子。", "快樂還在，只是今天比較安靜。"),
            C("Judgement", "審判", listOf("覺醒", "召喚", "重生"), "聽見內在的呼喚，準備好升級了。", "對過去的自己溫柔一點。"),
            C("The World", "世界", listOf("完成", "圓滿", "整合"), "一個循環完成了，你值得慶祝。", "差最後一步，慢慢走完就好。"),
        )
        return cards.mapIndexed { i, c -> TarotCardEntity("tc_%02d".format(i), i, c.zh, c.en, c.kw, c.up, c.rev, now) }
    }

    fun crystals(now: String, today: LocalDate): List<CrystalEntity> = listOf(
        CrystalEntity("cr_phantom", "綠幽靈", "事業、財富、穩定成長", "#7BC67E", "", "放在繪圖桌旁", today.minusDays(200).toString(), 30, "", now),
        CrystalEntity("cr_amazonite", "天河石", "溝通、勇氣說出真心話", "#6FD3C8", "", "", today.minusDays(160).toString(), 30, "", now),
        CrystalEntity("cr_tourmaline", "黑碧璽", "防護、過濾負能量", "#2F2B33", "", "放在門口附近", today.minusDays(150).toString(), 30, "", now),
        CrystalEntity("cr_labradorite", "湖水綠拉長石", "直覺、轉化、魔法感", "#5FB7B0", "", "", today.minusDays(90).toString(), 30, "", now),
        CrystalEntity("cr_himalaya", "喜馬拉雅白水晶", "淨化、放大意念", "#EAF4F8", "", "可以拿來淨化其他水晶", today.minusDays(80).toString(), 60, "", now),
        CrystalEntity("cr_moonstone", "月光石", "溫柔、情緒平衡、月亮能量", "#E8E6F5", "", "", today.minusDays(60).toString(), 30, "", now),
        CrystalEntity("cr_veracruz", "韋拉克魯斯骸骨紫水晶", "安眠、靈性保護、平靜", "#B39CE6", "", "放在枕頭旁", today.minusDays(30).toString(), 30, "", now),
    )
}
