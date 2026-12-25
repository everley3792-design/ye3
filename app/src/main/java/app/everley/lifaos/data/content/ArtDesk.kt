// File: app/src/main/java/app/everley/lifaos/data/content/ArtDesk.kt
package app.everley.lifaos.data.content

import app.everley.lifaos.data.local.entity.BountyStage

/** 畫畫與接案會用到的現成內容：委託每一步的訊息、開不了口句庫、練習題目、貼文草稿、海外接案。 */
object ArtDesk {
    // ───────────────────────────── 委託流程 ─────────────────────────────

    class Step(val stage: String, val todo: String, val zh: List<String>, val en: List<String>)

    /** {稿}名稱 {價}總價 {訂}訂金 {尾}尾款 {期}交件日 */
    val STEPS = listOf(
        Step(BountyStage.POSTED, "先問清楚四件事：畫誰、畫多少、拿來做什麼、什麼時候要。", listOf(
            "你好，謝謝你喜歡我的畫！想先確認幾件事：\n1. 想畫的角色（有設定圖更好）\n2. 頭像、半身還是全身\n3. 個人收藏，還是會公開或販售\n4. 希望什麼時候拿到\n收到之後，我會在兩天內回覆報價。",
        ), listOf("Hi, thank you for your interest in my art! Could you tell me:\n1. The character(s), with references if you have them\n2. Headshot, half body or full body\n3. Personal or commercial use\n4. Your deadline, if any\nI'll get back to you with a quote within two days.")),
        Step(BountyStage.ACCEPTED, "報價一次講完：價錢、包含什麼、幾次修改、什麼時候好。", listOf(
            "「{稿}」的報價是 {價}，包含草稿確認和兩次小修改，預計 {期} 前完成。確認的話，先付訂金 {訂}，我就排進行程。",
        ), listOf("The quote for \"{稿}\" is {價}. It includes a sketch for approval and two rounds of small changes. I expect to finish by {期}. If that works for you, a {訂} deposit will reserve your spot.")),
        Step(BountyStage.DEPOSIT, "收到訂金才開始畫。沒收到就還不用動筆。", listOf(
            "訂金 {訂} 的付款方式在這裡：（貼上連結）。付款後跟我說一聲，我就開始畫。",
            "收到訂金了，謝謝你！已經排進行程，草稿好了會先給你看。",
        ), listOf("Here's the payment link for the {訂} deposit: (link). Let me know once it's done and I'll get started.", "I've received your deposit, thank you! You're on my schedule, and I'll send you a sketch first.")),
        Step(BountyStage.DRAWING, "草稿階段最好改，請對方一次說完。", listOf(
            "草稿好了，請看看動作、表情和構圖。現在是最好改的時候，有想調整的地方，一次告訴我就可以。",
        ), listOf("The sketch is ready! Please check the pose, expression and composition. This is the best time for changes, so feel free to send everything at once.")),
        Step(BountyStage.CONFIRM, "對方說可以，再往下上色。這一句可以保護你。", listOf(
            "收到，我會照你說的調整。確認之後就會上色，上色後只能做小修改，先跟你說一聲。",
        ), listOf("Got it, I'll make those changes. Once you approve the sketch, I'll move on to colours. After that only small edits are possible, just so you know.")),
        Step(BountyStage.FINAL, "先給有浮水印的預覽，收到尾款再給原檔。", listOf(
            "「{稿}」完成了！這是有浮水印的預覽圖。沒問題的話，付清尾款 {尾} 之後，我會傳原檔給你。",
        ), listOf("\"{稿}\" is finished! Here's a watermarked preview. If everything looks good, I'll send the full-size files once the remaining {尾} is paid.")),
        Step(BountyStage.PAID, "收到尾款，傳原檔，提醒備份。", listOf(
            "收到尾款了，謝謝你！原檔在這裡：（貼上連結），建議一週內下載備份。",
        ), listOf("I've received the final payment, thank you! Here are your files: (link). Please download and back them up within a week.")),
        Step(BountyStage.DELIVERED, "結案。想要感想就問一句，不問也可以。", listOf(
            "謝謝你找我畫「{稿}」，過程很開心。如果願意，可以留一句感想給我，我會放在委託頁。之後有新的想法，隨時跟我說。",
        ), listOf("Thank you for commissioning \"{稿}\", I really enjoyed working on it. If you'd like to leave a short comment for my page, I'd be very happy. Feel free to come back anytime!")),
    )

    fun fill(t: String, title: String, price: String, deposit: String, rest: String, due: String): String =
        t.replace("{稿}", title).replace("{價}", price).replace("{訂}", deposit).replace("{尾}", rest).replace("{期}", due)

    // ───────────────────────────── 開不了口句庫 ─────────────────────────────

    class Say(val kind: String, val tone: String, val zh: String, val en: String)

    val TONES = listOf("溫和", "直接", "堅定")
    val SAYS = listOf(
        Say("催款", "溫和", "你好，想跟你確認「{稿}」的尾款 {尾}。方便的時候處理就好，付款後跟我說一聲，我馬上傳原檔。", "Hi! Just checking in about the remaining {尾} for \"{稿}\". Whenever it's convenient for you. I'll send the files as soon as it's paid."),
        Say("催款", "直接", "你好，「{稿}」的尾款 {尾} 還沒收到。可以在 {期} 前付款嗎？收到後我會傳原檔。", "Hi, I haven't received the remaining {尾} for \"{稿}\" yet. Could you pay it by {期}? I'll send the files right after."),
        Say("催款", "堅定", "你好，「{稿}」的尾款已經超過約定的日期。請在 {期} 前完成付款；超過的話，這張圖會保留在我這裡，訂金不退。謝謝。", "Hi, the final payment for \"{稿}\" is now past the agreed date. Please complete it by {期}. After that I'll keep the artwork and the deposit won't be refunded. Thank you."),
        Say("加價", "溫和", "這次新增的內容比原本多一些，需要再加（金額）。如果預算有限，照原本的範圍畫也沒問題，兩種我都可以。", "The new additions go a little beyond the original plan, so there would be an extra (amount). If that's over budget, I'm happy to stick with the original scope."),
        Say("加價", "直接", "新增的部分不在原本的報價裡，要加（金額）。你確認之後，我再往下畫。", "The new parts aren't covered by the original quote, so they'd be an extra (amount). I'll continue once you confirm."),
        Say("加價", "堅定", "原本的報價包含兩次小修改。這次是重畫，費用是（金額），付款後我才會開始。", "The original quote includes two small revisions. This would be a redraw, which costs (amount). I'll start after the payment."),
        Say("婉拒", "溫和", "謝謝你來問我！這個題材我畫得不夠好，怕畫不出你想要的樣子，這次先不接。祝你找到適合的繪師。", "Thank you for asking! I don't think I could do this subject justice, so I'll pass this time. I hope you find the right artist for it."),
        Say("婉拒", "直接", "謝謝你的邀請。目前的委託已經排滿了，這張沒辦法接。", "Thank you for the offer. My schedule is full right now, so I can't take this one."),
        Say("婉拒", "堅定", "這個內容不在我接的範圍，我不會畫。謝謝你的理解。", "This isn't something I draw, so I won't be taking it. Thank you for understanding."),
        Say("延期", "溫和", "跟你說一聲，「{稿}」會比原本晚幾天，新的時間是 {期}。我想把它畫好再給你，謝謝你等我。", "A quick heads-up: \"{稿}\" will take a few more days. The new date is {期}. I want to get it right for you. Thank you for waiting."),
        Say("延期", "直接", "「{稿}」的交件日要延到 {期}。目前畫到（草稿／上色），我會在這天前給你。", "I need to move the deadline for \"{稿}\" to {期}. I'm currently at the (sketch / colour) stage and will deliver by then."),
        Say("延期", "堅定", "我這陣子沒辦法在原本的時間完成，新的交件日是 {期}。如果你不想等，我可以退還訂金。", "I can't finish by the original date. The new deadline is {期}. If you'd rather not wait, I can refund your deposit."),
        Say("道歉", "溫和", "不好意思讓你等這麼久。我現在看到訊息了，今天會把進度整理給你。", "I'm sorry for the long wait. I've seen your message now and will send you an update today."),
        Say("道歉", "直接", "這次是我的疏忽，有一個地方畫錯了。我會在 {期} 前改好，不另外收費。", "That was my mistake. I'll fix it by {期} at no extra cost."),
        Say("道歉", "堅定", "這件事我沒有處理好。我能做的有兩個：重畫一張，或退款。請選一個，我今天就處理。", "I didn't handle this well. I can offer two things: redraw it or refund you. Please choose one and I'll take care of it today."),
        Say("說明規則", "溫和", "跟你說一下我的委託規則：先付一半訂金，草稿階段可以改兩次，完稿後付清尾款再給原檔。有不清楚的都可以問我。", "Here's how my commissions work: half as a deposit, two rounds of changes at the sketch stage, and full-size files after the final payment. Feel free to ask me anything."),
        Say("說明規則", "直接", "圖的著作權在我這裡。你可以當頭像、收藏、貼在個人頁並標註作者；要印出來販售，需要另外談商用授權。", "I keep the copyright. You can use the art as an icon, keep it, or post it with credit. Printing or selling it needs a separate commercial licence."),
        Say("說明規則", "堅定", "這張圖不能拿去做 AI 訓練、轉賣，或去掉署名。這是接受委託時就說好的條件。", "This artwork may not be used for AI training, resold, or have the signature removed. These are the terms agreed when the commission was accepted."),
    )
    val SAY_KINDS get() = SAYS.map { it.kind }.distinct()

    // ───────────────────────────── 三條線練習 ─────────────────────────────

    class Prompt(val name: String, val icon: String, val lines: List<String>, val more: String)

    val PROMPTS = listOf(
        Prompt("手", "person", listOf("一條，畫手掌的方塊", "一條，畫四根手指的弧", "一條，畫拇指"), "拿一個杯子的手"),
        Prompt("表情", "smile", listOf("眉毛一條", "眼睛一條", "嘴巴一條"), "同一張臉，換三種嘴巴"),
        Prompt("布料", "shirt", listOf("往下垂的一條", "被拉住的一條", "堆在下面的一條"), "袖口捲起來的樣子"),
        Prompt("耳朵", "rabbit", listOf("外面的輪廓一條", "裡面的凹一條", "最蓬的那撮毛一條"), "垂下來和豎起來各一次"),
        Prompt("尾巴", "cat", listOf("一條 S", "左邊補一條", "右邊補一條"), "開心的尾巴和生氣的尾巴"),
        Prompt("鱗片", "gem", listOf("一條當邊緣", "一條斜的", "一條反方向的，圍出一片"), "一小塊鱗片加上反光"),
        Prompt("配色", "palette", listOf("粗粗的一條，最大面積的顏色", "一條配角的顏色", "細細的一條，最亮的顏色"), "把三個顏色放進一件衣服"),
        Prompt("頭髮", "wind", listOf("頭頂往外的一條", "最長的那束一條", "跑出來的那根一條"), "風從左邊吹過來"),
        Prompt("眼睛", "eye", listOf("上眼皮一條", "下眼皮短短一條", "瞳孔一條"), "裡面加一個窗戶的反光"),
        Prompt("翅膀", "feather", listOf("骨架一條", "最長的羽毛一條", "靠近身體的羽毛一條"), "收起來的翅膀"),
        Prompt("水晶", "gem", listOf("最亮的面一條", "旁邊的稜線一條", "底下的影子一條"), "一整簇，三大兩小"),
        Prompt("裙襬", "flower", listOf("腰一條", "最外面的弧一條", "一道褶子"), "轉圈的那一秒"),
        Prompt("側臉", "person", listOf("額頭到鼻子一條", "嘴巴到下巴一條", "耳朵的位置一條"), "同一個人抬頭和低頭"),
        Prompt("姿勢", "wand", listOf("脊椎一條", "肩膀一條", "骨盆一條"), "重心換到另一隻腳"),
        Prompt("鞋子", "bag", listOf("鞋底一條", "腳背一條", "鞋口一條"), "髒掉的那種"),
        Prompt("羽毛", "feather", listOf("中間的軸一條", "一邊的弧一條", "一道裂縫"), "三根放在一起"),
        Prompt("葉子", "leaf", listOf("葉脈一條", "左邊一條", "右邊一條"), "被蟲咬過一口的葉子"),
        Prompt("雲", "cloud", listOf("平平的底一條", "鼓起來的一條", "散掉的一條"), "雲後面有光"),
        Prompt("茶杯", "teacup", listOf("杯口的橢圓一條", "杯身一條", "把手一條"), "加上熱氣和倒影"),
        Prompt("貓的背影", "cat", listOf("頭到背一條", "屁股一條", "尾巴一條"), "加兩隻耳朵就好"),
        Prompt("火", "flame", listOf("最外面的火舌一條", "裡面一條", "飛走的火星一條"), "只用三個顏色"),
        Prompt("水", "drop", listOf("水面一條", "反光一條", "滴下來的一條"), "玻璃杯裡的水"),
        Prompt("樹", "tree", listOf("樹幹一條", "樹冠一條", "一根往外長的枝條"), "窗外看得到的那棵"),
        Prompt("飾品", "crown", listOf("鍊子一條", "墜子一條", "亮點一條"), "戴在 OC 身上"),
    )
    fun prompt(day: Long, skip: Int = 0): Prompt = PROMPTS[(((day * 7 + skip) % PROMPTS.size + PROMPTS.size) % PROMPTS.size).toInt()]

    // ───────────────────────────── 貼文小幫手 ─────────────────────────────

    class Caption(val kind: String, val title: String, val zh: String, val en: String)

    /** {名}作品或角色名 {字}想補充的一句 */
    val CAPTIONS = listOf(
        Caption("OC", "介紹角色", "這是 {名}。\n{字}\n很久沒有好好介紹自己的孩子了，今天想讓你們認識一下。", "Meet {名}!\n{字}\nIt's been a while since I introduced one of my characters."),
        Caption("OC", "角色的一天", "{名} 今天的樣子。\n{字}\n如果你的 OC 遇到 {名}，會先說什麼？", "A little moment from {名}'s day.\n{字}\nWhat would your OC say to {名}?"),
        Caption("OC", "一句設定", "關於 {名} 的一件小事：{字}", "One small fact about {名}: {字}"),
        Caption("完成", "畫完了", "畫完了！\n{字}\n這次最喜歡的地方是光。", "Finished!\n{字}\nMy favourite part is the light."),
        Caption("完成", "安靜版", "{名}\n{字}", "{名}\n{字}"),
        Caption("完成", "過程", "從三條線開始，畫到這裡。\n{字}\n右滑看草稿。", "From three lines to this.\n{字}\nSwipe for the sketch."),
        Caption("委託", "開放委託", "委託開放中，這次開（數量）格。\n{字}\n價目和規則在個人頁，想問的都可以私訊，我會慢慢回。", "Commissions are open! (number) slots this time.\n{字}\nPrices and terms are on my page. Feel free to DM me, I'll reply as soon as I can."),
        Caption("委託", "委託成品", "替客人畫的 {名}，謝謝你讓我畫這麼可愛的孩子。\n{字}", "Commission of {名}. Thank you for letting me draw such a lovely character!\n{字}"),
        Caption("販售", "角色設計上架", "新的角色設計找主人。\n{字}\n每隻只有一份，先留言先保留，付款後給完整檔案。", "New character designs looking for a home!\n{字}\nOne of each. First to comment gets the hold, full files after payment."),
        Caption("販售", "最後幾隻", "還有幾隻在等主人。\n{字}\n想看細節圖可以跟我說。", "A few of them are still looking for a home.\n{字}\nLet me know if you'd like to see close-ups."),
        Caption("練習", "今天的練習", "今天的練習：{名}。\n{字}\n三條線開始，畫到這裡就停。", "Today's practice: {名}.\n{字}\nStarted with three lines and stopped here."),
        Caption("草稿", "草稿也想給你看", "還沒畫完，先給你們看草稿。\n{字}", "Not finished yet, but here's the sketch.\n{字}"),
    )
    val TAGS = mapOf(
        "OC" to "#OC #原創角色 #原創 #角色設計 #繪圖 #originalcharacter #characterdesign #ocart",
        "完成" to "#插畫 #繪圖 #原創 #digitalart #illustration #artistsoninstagram",
        "委託" to "#委託開放 #繪圖委託 #接案 #commissionsopen #artcommission #commissionart",
        "販售" to "#角色設計 #角色販售 #領養 #adopt #adoptable #characterdesign",
        "練習" to "#練習 #速寫 #繪圖日常 #sketch #artpractice #dailydrawing",
        "草稿" to "#草稿 #繪圖過程 #wip #workinprogress #sketch",
    )

    // ───────────────────────────── 定價 ─────────────────────────────

    /** 2027 年 1 月 1 日起的基本工資時薪（勞動部）。只當作提醒用的底線。 */
    const val MIN_HOUR = 205

    class Quote(val low: Int, val high: Int, val steps: List<String>)

    fun quote(hours: Double, level: Int, use: Int, rate: Int, extra: Int, bg: Boolean, rush: Boolean): Quote {
        val k = listOf(0.9, 1.0, 1.15, 1.35, 1.6)[(level - 1).coerceIn(0, 4)]
        val u = listOf(1.0, 1.6, 3.0)[use.coerceIn(0, 2)]
        val base = hours * rate
        val a = base * k; val b = a + a * 0.6 * extra + if (bg) a * 0.3 else 0.0
        val c = b * u * if (rush) 1.3 else 1.0
        fun r(x: Double) = (Math.round(x / 50.0) * 50).toInt().coerceAtLeast(50)
        return Quote(r(c), r(c * 1.25), buildList {
            add("${"%.1f".format(hours)} 小時 × 時薪 $rate ＝ ${base.toInt()}")
            add("複雜度 ×$k"); if (extra > 0) add("多 $extra 個角色，每個加六成"); if (bg) add("有背景，加三成")
            if (use == 1) add("小量商用 ×1.6") else if (use == 2) add("買斷 ×3"); if (rush) add("趕件 ×1.3")
        })
    }

    // ───────────────────────────── 海外 ─────────────────────────────

    class Zone(val city: String, val id: String)
    val ZONES = listOf(Zone("台北", "Asia/Taipei"), Zone("東京", "Asia/Tokyo"), Zone("倫敦", "Europe/London"), Zone("紐約", "America/New_York"), Zone("洛杉磯", "America/Los_Angeles"))
    val PRICE_ROWS = listOf("Headshot" to "頭像", "Half body" to "半身", "Full body" to "全身", "Reference sheet" to "設定圖", "Character design (adopt)" to "角色設計", "Extra character" to "多一個角色")
    val TERMS_EN = listOf(
        "50% deposit up front, the rest before I send the full-size files.", "Two rounds of small changes at the sketch stage.", "Usually finished within 2 to 4 weeks.",
        "Personal use only. Please ask about commercial use.", "Please credit me when you post it. No AI training, no NFTs.",
    )
    val TERMS_ZH = listOf("先付一半訂金，完稿付清後給原檔", "草稿階段可以小改兩次", "大約二到四週完成", "僅限個人使用，商用請另外詢問", "張貼時請標註作者，不可用於 AI 訓練")
}
