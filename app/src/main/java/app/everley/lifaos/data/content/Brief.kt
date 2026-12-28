// File: app/src/main/java/app/everley/lifaos/data/content/Brief.kt
package app.everley.lifaos.data.content

/** 一件委託的專案夾：需求單、修改紀錄、交件檢查、結案。 */
object Brief {
    class Q(val id: String, val zh: String, val en: String, val ask: String, val askEn: String, val hint: String)
    val qs = listOf(
        Q("who", "角色", "Character", "要畫的角色是誰？有設定圖或照片嗎？", "Who is the character? Do you have a reference sheet or photos?", "名字、物種、一定要畫對的特徵"),
        Q("use", "用途", "Use", "圖會用在哪裡？頭像、桌布、印刷，還是商品？", "Where will the piece be used: icon, wallpaper, print or merchandise?", "頭像、社群、印刷、商品"),
        Q("size", "尺寸和格式", "Size and format", "需要多大、什麼格式？不確定的話告訴我用途，我來建議。", "What size and format do you need? If you're not sure, tell me the use and I'll suggest one.", "例如 3000×3000 px，PNG"),
        Q("mood", "感覺", "Mood", "想要什麼感覺？給我三個詞，再加一到三張參考圖最好。", "What mood would you like? Three words and one to three references work best.", "三個詞，附參考"),
        Q("must", "一定要有", "Must have", "有沒有一定要出現的東西？", "Is there anything that has to be in it?", "動作、道具、顏色"),
        Q("avoid", "不要有", "Please avoid", "有沒有不想看到的東西？", "Is there anything you'd rather not see?", "不喜歡的顏色、元素"),
        Q("date", "希望的日期", "Date needed", "最晚什麼時候需要？是有活動，還是不急？", "When do you need it by? Is it for an event, or is there no rush?", "日期和原因"),
        Q("budget", "預算", "Budget", "大概的預算是多少？我可以照預算建議做法。", "What budget do you have in mind? I can suggest an approach that fits.", "一個範圍也可以"),
        Q("right", "授權", "Licence", "只有自己用，還是會拿來販售或商業使用？", "Is it for personal use only, or will it be sold or used commercially?", "個人、商用、買斷"),
        Q("show", "可不可以公開", "Showing it", "完成後我可以放進作品集嗎？", "May I show the finished piece in my portfolio?", "可以、不行、過一陣子再放"),
    )
    fun askAll(l: List<Q>, en: Boolean) = if (en) "Thank you for getting in touch! To give you an accurate quote, could you tell me:\n" + l.mapIndexed { i, q -> "${i + 1}. ${q.askEn}" }.joinToString("\n") + "\nShort answers are fine." else "謝謝你來找我！為了報準一點，想先請教你幾件事：\n" + l.mapIndexed { i, q -> "${i + 1}. ${q.ask}" }.joinToString("\n") + "\n簡單回就可以。"
    fun confirm(title: String, l: List<Pair<Q, String>>, en: Boolean) = if (en) "Let me check I've understood “$title” correctly:\n" + l.joinToString("\n") { "${it.first.en}: ${it.second}" } + "\nIf that's right, just say yes and I'll begin. If anything is off, tell me now; changes are easiest at this stage." else "我整理一下「$title」的內容，請你看看對不對：\n" + l.joinToString("\n") { "${it.first.zh}：${it.second}" } + "\n沒問題的話回我一聲「可以」，我就開始。有要改的現在說最方便。"

    /** 交件前檢查：auto 是看紀錄自己勾的 */
    val checks = listOf("open" to "檔案自己打開看過一次", "bg" to "背景圖檔、透明圖檔都有", "dpi" to "尺寸和格式跟需求單一樣", "mark" to "浮水印拿掉了，簽名還在", "small" to "縮小到手機大小看過", "layer" to "圖層原始檔存好兩份")
    fun send(name: String, right: String, en: Boolean) = if (en) "“$name” is finished! The files are here: (link)\n\nInside you'll find a version with background, a transparent version, and a note on usage" + (if (right.isBlank()) "." else " ($right).") + "\nPlease open them and let me know if anything doesn't look right. The link stays up for 30 days, so do save a copy." else "「$name」完成了！檔案在這裡：（連結）\n\n裡面有含背景和透明背景兩個版本，還有一份使用說明" + (if (right.isBlank()) "。" else "（$right）。") + "\n麻煩你打開看看，有不對的地方告訴我。連結會保留三十天，記得先存一份。"
    fun survey(en: Boolean) = if (en) "It's been lovely working with you. Three quick questions, if you have a minute:\n1. Which part do you like best?\n2. Was anything unclear along the way?\n3. May I share your words on my portfolio page? It's fine to say no." else "很開心能和你合作。有空的話，想問你三個小問題：\n1. 最喜歡哪個部分？\n2. 過程中有沒有哪裡不清楚？\n3. 可以把你的話放進我的作品頁嗎？不方便也沒關係。"
    val retro = listOf("時間估得準嗎？差在哪一步？", "如果重來，會先問對方哪一句？", "下次想留下來的做法")

    /** 公司付款常見的代扣：超過兩萬扣 10% 所得稅，兩萬以上扣 2.11% 補充保費。以當年公告為準 */
    class Slip(val gross: Long, val tax: Long, val nhi: Long) { val net: Long get() = gross - tax - nhi }
    fun slip(g: Long) = Slip(g, if (g > 20_000) Math.round(g * 0.10) else 0, if (g >= 20_000) Math.round(g * 0.0211) else 0)
}
