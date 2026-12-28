// File: app/src/main/java/app/everley/lifaos/data/content/Hooks.kt
package app.everley.lifaos.data.content

/** 應用題：把課接到你喜歡的東西和白天的工作。只提作品名和觀察的方向，不抄原文。 */
object Hooks {
    private val BOOK = mapOf(
        "math" to listOf("Stardew Valley：一塊田種防風草和種花椰菜，哪一種一天賺比較多？列算式。", "把你一隻設計的時數和價格代進 y ＝ ax ＋ b，a 是時薪，b 是什麼？", "寶可夢遇到異色的機率是 1/4096，遇 100 隻都沒有的機率大約多少？寫出式子就好。", "一次競標從 800 起，每次加 100，第 12 次出價是多少？用數列寫。"),
        "chinese" to listOf("把《冰與火之歌》裡一個家族的家訓，改寫成八個字以內的文言文。", "用一種修辭介紹你今天畫的角色。", "把你的一條售設規則改成最正式的書面語，再改成最口語的一句。", "選一首你常聽的歌，不抄歌詞，用自己的話說它用了什麼意象。"),
        "science" to listOf("魔戒裡的巨鷹載得動人嗎？列出你需要知道的三個數字。", "Arcane 的海克斯水晶把什麼能量變成什麼能量？用今天學的詞說。", "Momo 和 Lingo 的垂耳是怎麼遺傳下來的？畫一個棋盤格。", "替你的一個物種寫一段生態：吃什麼、被誰吃、住在哪。"),
        "social" to listOf("《冰與火之歌》的七大王國，哪一點像歐洲中世紀、哪一點完全不像？", "Stardew Valley 的 Joja 超市進駐，鎮上誰得利、誰受害？", "你的客人來自哪些地方？畫一張小地圖，標出語言和時差。", "霍格華茲的魔法部像行政、立法還是司法？各舉一件事。"),
        "lit" to listOf("Compare a villain you like with the Creature in Frankenstein: who made them that way?", "Pick one scene from Sherlock or The Lord of the Rings. What does the narrator hide from you?", "Describe your own OC in the voice of a Gothic novel. Four sentences.", "Which Hogwarts house would Elizabeth Bennet be in? Give two pieces of evidence."),
        "write" to listOf("把你的一條售設規則翻成自然的英文，海外買家直接看得懂。", "Write a 60-word archive entry for one of your designs.", "Reply in English to a client who wants a third round of free changes.", "Write a five-star review of a game you love: what it is, why it works, who it is for."),
        "speak" to listOf("Explain the plot of Arcane in 30 seconds without names.", "Pretend a buyer asks what a \"MYSTIPUFF\" is. Answer aloud in three sentences.", "Teach a beginner one rule of your favourite game, one minute, recorded.", "Say why your work costs what it costs, politely and without apologising."),
        "drawing" to listOf("用今天的重點畫 Momo 或 Lingo，十分鐘。", "暫停一格喜歡的動畫，只畫它的明度，三個灰階。", "把你一個物種畫成側面、三分之二側面、正面。", "選遊戲裡一個場景，找出它的消失點，畫在旁邊。"),
        "design" to listOf("拆一個你喜歡的寶可夢：形狀、顏色數、記憶點各寫一句。", "替你的販售圖改一個地方：對齊、對比或留白，截圖前後比較。", "把一隻空殼設減掉一個配件，再看剪影。", "替學院設計一枚徽章，只能用兩種顏色。"),
        "arthistory" to listOf("如果 Arcane 是一幅畫，它最像哪一個時期？說三個理由。", "把今天這張畫的構圖借來，畫你的 OC，只用色塊。", "寫一句給這張畫的展牌，三十字以內。", "這位藝術家如果開 Instagram，第一篇會發什麼？"),
        "occult" to listOf("霍格華茲的占卜課，哪一點接近真的歷史，哪一點是編的？", "用今天的主題替你的一隻幻絨寫一句「意念」。", "幫影子書加一頁：這個符號或傳統最早出現在哪裡？", "設計一個五分鐘的開工儀式，要有開始和結束。"),
        "nature" to listOf("用今天學的一個特徵，加到你的一隻原創物種身上，寫出它為什麼需要。", "觀察 Momo 或 Lingo 三分鐘，左邊寫看到的，右邊寫你猜的。", "寶可夢裡哪一隻最像真的動物？列兩個像、一個不像的地方。", "Stardew Valley 的一種作物，真的植物長什麼樣子？比較三點。", "散步時找一片葉子，用今天的詞描述它。"),
        "myth" to listOf("《冰與火之歌》或《魔戒》裡，哪一段像今天的神話？說出相同和不同。", "替你的世界寫一則三句話的神話：一個為什麼、一個原因、一個代價。", "你的塔羅牌裡，哪一張有今天這個主題的影子？", "把今天的神或怪物，改成會在便利商店出現的樣子。", "霍格華茲的哪個生物來自真的傳說？查出原本的版本。"),
        "film" to listOf("找一格你最近看過的畫面，畫成三個色塊。", "把今天的重點用在你下一張販售圖上，改一個地方。", "Arcane 裡，有沒有一幕用了今天學的方法？寫下時間。", "用三格小圖，畫你的角色走進一個房間。"),
        "game" to listOf("你的工作室如果是一款遊戲，第一關會教什麼？", "把今天的規則用在背單字上，改一個地方讓它好玩。", "Stardew Valley 哪個設計讓你想再玩一天？", "寶可夢圖鑑和你的作品集，哪裡可以學？"),
        "money" to listOf("把最近一筆收入照四個位置分一次，寫下數字。", "算出你上一隻設計的利潤：售價減手續費、材料、軟體分攤。", "Stardew Valley 的農場，哪些是資產、哪些是費用？", "列出你這個月的固定成本，加起來除以平均利潤：要賣幾隻打平？"),
        "business" to listOf("畫出你上一場競標的出價曲線：哪個時間點最熱？為什麼？", "寫下你的三種客人，和他們各自在哪裡看到你。", "把你的商品排成價格階梯：最低、中間、最高各一個。", "拆一則你自己最多人詢問的貼文：第一句寫了什麼？"),
    )
    fun of(course: String, seed: Int): String = BOOK[course]?.let { it[Math.floorMod(seed, it.size)] } ?: "用三句話，把今天的重點說給一個朋友聽。"
    fun count(course: String): Int = BOOK[course]?.size ?: 1
}
