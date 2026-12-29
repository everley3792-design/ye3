// File: app/src/main/java/app/everley/lifaos/data/content/Adopt.kt
package app.everley.lifaos.data.content

import app.everley.lifaos.data.local.entity.RecordEntity
import java.time.LocalDateTime

/** 售設文案：作品資料填一次，貼文、留言樓、結標訊息、圖鑑全部長出來。沒填的那一行會自己收起來。 */
object Adopt {
    const val SET = "adopt_set"   // meta：匯款帳號（只留在手機）、DC 連結、社群名
    const val TPL = "adopt_tpl"   // 改過的模板：id = at_<key>，body

    class Kind(val key: String, val zh: String, val head: String, val word: String, val tags: List<String>, val tail: String, val note: String)
    /** [word]：「延伸○○背景與個性」；[tail]：貼文最後那一個標籤 */
    val KINDS = listOf(
        Kind("shell", "獸設", "ADOPTABLES ARCHIVE", "角色", listOf("獸設", "空殼設"), "", "沒有設定的空殼"),
        Kind("puff", "幻絨", "MYSTIPUFF ARCHIVE", "幻絨", listOf("獸設", "小動物", "原創物種"), "幻絨", "有意念和筆記"),
        Kind("plush", "布偶靈", "PLUSHKIN ARCHIVE", "布偶靈", listOf("獸設", "小動物", "原創物種"), "布偶靈", "PLUSHKIN"),
        Kind("cloud", "雲隙遊龍", "CLOUDRIFT ARCHIVE", "雲隙遊龍", listOf("獸設", "原創物種"), "雲隙遊龍", "CLOUDRIFT"),
        Kind("tide", "汐尾茸兔", "TIDEHARE ARCHIVE", "汐尾茸兔", listOf("獸設", "小動物", "原創物種"), "汐尾茸兔", "TIDEHARE"),
        Kind("harf", "HARFISNAKE", "HARFISNAKE ARCHIVE", "HARFISNAKE", listOf("獸設", "原創物種"), "HARFISNAKE", "HARFISNAKE"),
    )
    fun kind(d: RecordEntity): Kind = KINDS.firstOrNull { it.key == d.d("sp") } ?: KINDS[0]

    class Tpl(val key: String, val zh: String, val where: String, val mode: String)
    /** mode：sale 直售、bid 競標、all 都用得到 */
    val TPLS = listOf(
        Tpl("fb_sale", "直售貼文", "Facebook", "sale"), Tpl("fb_bid", "競標貼文", "Facebook", "bid"), Tpl("dc_sale", "直售貼文", "Discord", "sale"), Tpl("dc_bid", "競標貼文", "Discord", "bid"),
        Tpl("floor", "留言樓", "Facebook", "all"), Tpl("win", "感謝與匯款", "私訊", "all"), Tpl("hand", "交件", "私訊", "all"), Tpl("dex", "圖鑑卡", "Discord", "all"),
    )

    // 三段共用的規則。改一個地方，八份一起改
    private const val USE = "- 原價預設含買斷。\n- 商用授權：{底價} ×2。\n- 可自由命名、延伸{角色}背景與個性，亦可自行簡化或修改部分設定、增減配飾及服裝等。"
    private const val USE_BID = "- 成交價預設含買斷。\n- 商用授權：{底價} ×2。\n- 可自由命名、延伸{角色}背景與個性，亦可自行簡化或修改部分設定、增減配飾及服裝等。"
    private const val PAY = "- 付款方式：匯款（台新／郵局／合庫／無卡）、PayPal。\n- 確認收款後會提供含背景圖檔和透明圖檔。"
    private const val SHOW = "保有將該設定圖用於作品集、委託範例、社群媒體、個人網站及其他非冒充持有者的公開展示或宣傳用途之權利。"
    private const val NO_SALE = "- 禁止刪除留言或惡意下單後取消。"
    private const val NO_BID = "- 禁止刪除留言、撤標或惡意出價後取消。"
    private const val BIDS = "- 起標：{價格}\n- 一標：NT$100 或 100 的倍數\n- 攔截：{攔截}\n\n- 開始時間：貼文發布後即可開始喊價。\n- 結束時間：{結標}"
    private const val LAST = "- 出價請標註／回覆上一位競標者。\n- 結標前最後 10 分鐘內有人出價，則自動延長 10 分鐘，無限次延長，直到無人出價為止。"
    private const val SMALL = "## **✦ 小設定**\n\n- 意念：{意念}\n- 筆記：{筆記}\n\n"

    fun original(key: String): String = when (key) {
        "fb_sale" -> "{直售標籤}\n\n🌠 【{物種}｜{名字}】\n\n- 直售：{價格}（含斷）\n\n- 開始時間：貼文發布後即可開始喊單。\n- 於留言區、DC貼文、私訊喊皆可。\n\n✦ 使用權\n\n$USE\n\n✦ 其他事項\n\n- 為原繪師。\n$PAY\n$NO_SALE\n- 我方$SHOW\n- 購買前請確認自身意願及經濟能力，購買即視為同意上述規則。\n- 更多詳細內容在DC群【{社群}】，歡迎於留言區加入噢～\n\n{物種標籤}"
        "fb_bid" -> "{競標標籤}\n\n🌠 【{物種}｜{名字}】\n\n$BIDS\n- 於留言區、DC貼文、私訊喊皆可。\n\n$LAST\n\n✦ 使用權\n\n$USE_BID\n\n✦ 其他事項\n\n- 為原繪師。\n$PAY\n$NO_BID\n- 我方$SHOW\n- 出價前請確認自身意願及經濟能力，出價即視為同意上述規則。\n- 更多詳細內容在DC群【{社群}】，歡迎於留言區加入噢～\n\n{物種標籤}"
        "dc_sale" -> "# **✦ {物種} 【{名字}】**\n\n- 直售：{價格}（含斷）\n- 開始時間：貼文發布後即可購買。\n\n$SMALL## **✦ 使用權**\n\n$USE\n\n## **✦ 其他事項**\n\n$PAY\n$NO_SALE\n- {我}$SHOW\n- 請務必詳閱 {規則}，並確認自身意願及經濟能力，購買即視為同意上述規則。\n- 物種設定請閱 {物種頻道}。\n- 圖鑑：{圖鑑}"
        "dc_bid" -> "# **✦ {物種} 【{名字}】**\n\n$BIDS\n\n$LAST\n\n$SMALL## **✦ 使用權**\n\n$USE_BID\n\n## **✦ 其他事項**\n\n$PAY\n$NO_BID\n- {我}$SHOW\n- 請務必詳閱 {規則}，並確認自身意願及經濟能力，出價即視為同意上述規則。\n- 物種設定請閱 {物種頻道}。\n- 圖鑑：{圖鑑}"
        "floor" -> "【推推樓】\n\n【提問樓】\n\n【更多原創設計在DC群】\n\n【{樓}】\n🌠 【{物種}｜{名字}】{價格}\n[ 結束時間：{結標時刻} ]"
        "win" -> "{問候}！感謝{買家}收編這個孩子！！🥺\n\n**✦ 收編資訊**\n{清單}\n\n總金額：[ {總額} ]（含斷）{商用?}\n\n**✦ 匯款資訊**\n{匯款帳號}\n\n匯款後再麻煩告知哇，確認收到後，\n便會交付含背景圖檔+透明圖檔給您！🫶🏻"
        "hand" -> "{問候}！收到 {總額} 了，謝謝{買家}！\n\n**✦ 交付內容**\n{清單}\n- 含背景圖檔\n- 透明圖檔\n\n**✦ 小提醒**\n- 授權：{授權}\n- 之後想轉讓的話，跟我說一聲就好，我會更新圖鑑上的宿主。\n\n謝謝你帶牠回家！🫶🏻"
        else -> "╭───  **{圖鑑標題}**  ───╮\n\n　**✦ 基本資料**\n　編號：{編號}\n　代號：{代號}\n　定價：{價格}（{授權}）\n　狀態：{收編}\n\n　**✦ 持有紀錄**\n　宿主：{宿主}\n\n　**✦ 個體紀錄**\n　意念：{意念}\n　筆記：{筆記}\n\n╰────────────────────────╯"
    }

    /** 空著的那一行收起來（寫成 {商用?} 的不收，只留空白）；一整段只剩標題，標題也收起來 */
    fun fill(t: String, m: Map<String, String>): String {
        val key = Regex("\\{([^{}]+)\\}")
        val l = t.split("\n").filter { line -> key.findAll(line).none { m[it.groupValues[1]]?.isBlank() == true } }.map { line -> key.replace(line) { x -> m[x.groupValues[1].removeSuffix("?")] ?: x.value } }
        val out = ArrayList<String>()
        l.forEachIndexed { i, s -> val next = l.drop(i + 1).firstOrNull { it.isNotBlank() }; val head = s.trim().let { it.startsWith("## **✦") }
            if (head && (next == null || next.trim().startsWith("## **✦"))) return@forEachIndexed; if (s.isBlank() && out.lastOrNull()?.isBlank() != false) return@forEachIndexed; out += s }
        return out.joinToString("\n").trim('\n')
    }

    private val DEF = mapOf("club" to "幻絨庇護所", "me" to "<@1347607468238438517>", "rule" to "https://discord.com/channels/1494007476637405204/1570618192861339700", "rulesp" to "https://discord.com/channels/1494007476637405204/1522260481379930112", "spch" to "<#1494009956771434566>")
    /** 帳號與連結。匯款帳號沒有預設，只存在手機裡 */
    fun cfg(set: RecordEntity, k: String): String = set.data[k] ?: DEF[k].orEmpty()

    fun nt(v: Double): String = "NT$" + "%,d".format(Math.round(v))
    fun day(t: LocalDateTime): String = "%d/%02d/%02d（%s）%02d:%02d".format(t.year, t.monthValue, t.dayOfMonth, "一二三四五六日"[t.dayOfWeek.value - 1], t.hour, t.minute)
    fun hello(h: Int): String = when (h) { in 5..11 -> "早安"; in 12..17 -> "午安"; else -> "晚安" }
    fun name(d: RecordEntity): String = listOf(d.d("no").trim(), d.title.trim()).filter { it.isNotBlank() }.joinToString(". ").ifBlank { "未命名" }
    /** 商用授權是兩倍 */
    fun total(d: RecordEntity): Double = d.num2 * if (d.d("lic") == "biz") 2 else 1

    /** [group]：同一位買家一起帶走的，結標訊息合成一則 */
    fun values(d: RecordEntity, set: RecordEntity, end: LocalDateTime?, hour: Int, group: List<RecordEntity> = listOf(d)): Map<String, String> {
        val k = kind(d); val sold = d.state == "賣出"; val price = if (d.num2 > 0) nt(d.num2) else "NT$　　"; val biz = group.any { it.d("lic") == "biz" }
        val sum = group.sumOf { total(it) }
        return mapOf(
            "物種" to k.zh, "名字" to name(d), "編號" to if (k.key == "shell") "" else d.d("no"), "代號" to if (k.key == "shell" || d.d("no").isBlank()) name(d) else d.title, "價格" to price, "攔截" to (d.d("cap").toDoubleOrNull()?.takeIf { it > 0 }?.let { nt(it) } ?: ""),
            "底價" to if (d.d("way") == "bid") "成交價" else "售價", "角色" to k.word, "意念" to d.d("idea"), "筆記" to d.body.replace("\n", " "), "結標" to (end?.let { "${day(it)} 結標" } ?: "起標後 24 小時結標。"), "結標時刻" to if (d.d("way") == "bid") end?.let { day(it) } ?: "起標後 24 小時" else "",
            "直售標籤" to (listOf("直售", "售設") + k.tags + "多社同步").joinToString(" ") { "#$it" }, "競標標籤" to (listOf("競標", "售設") + k.tags + "多社競標").joinToString(" ") { "#$it" }, "物種標籤" to if (k.tail.isBlank()) "" else "#${k.tail}",
            "社群" to cfg(set, "club"), "我" to cfg(set, "me").let { if (it.isBlank()) "我方" else "$it " }, "規則" to cfg(set, if (k.key == "shell") "rule" else "rulesp").ifBlank { "置頂規則" }, "物種頻道" to if (k.key == "shell") "" else cfg(set, "spch"), "圖鑑" to d.d("dex"),
            "樓" to if (d.d("way") == "bid") "競標樓" else "喊單樓", "圖鑑標題" to k.head, "收編" to if (sold) "已收編" else "待收編", "宿主" to if (sold) d.d("host").ifBlank { d.d("buyer") }.let { if (it.isBlank()) "＠" else if (it.startsWith("@") || it.startsWith("<")) it else "@$it" } else "＠",
            "授權" to if (d.d("lic") == "biz") "商斷，可以商用" else if (sold) "買斷，非商用" else "買斷／商斷", "商用" to if (biz) "含商用授權 ×2" else "",
            "問候" to hello(hour), "買家" to d.d("buyer").ifBlank { "你" }, "清單" to group.joinToString("\n") { "${kind(it).zh} [ ${name(it)} ]" + if (group.size > 1) "　${nt(total(it))}" else "" }, "總額" to nt(sum), "匯款帳號" to set.d("bank").ifBlank { "（在「帳號與連結」填一次，之後會自己帶入）" },
        )
    }

    fun text(key: String, d: RecordEntity, set: RecordEntity, own: String, end: LocalDateTime?, hour: Int, group: List<RecordEntity> = listOf(d)): String = fill(own.ifBlank { original(key) }, values(d, set, end, hour, group))
}

/** 競標的規矩：一標一百的倍數、攔截價直接結標、最後十分鐘有人出價就往後十分鐘。 */
object Auction {
    const val STEP = 100; const val LAST = 10L
    class State(val end: LocalDateTime?, val over: Boolean, val hit: Boolean, val more: Int, val top: RecordEntity?)
    private fun at(r: RecordEntity): LocalDateTime? = app.everley.lifaos.data.repository.St.iso(r.at)
    /** 有排發售就用排好的結標時間，沒有就從第一個出價算 24 小時 */
    fun state(start: Double, cap: Double, planned: LocalDateTime?, bids: List<RecordEntity>, now: LocalDateTime): State {
        val l = bids.mapNotNull { b -> at(b)?.let { b to it } }.sortedBy { it.second }; var end = planned ?: l.firstOrNull()?.second?.plusHours(app.everley.lifaos.data.repository.St.HOURS); var more = 0; var hit = false
        l.forEach { (b, t) -> val e = end ?: return@forEach; if (hit) return@forEach
            if (cap > 0 && b.num >= cap) { hit = true; end = t } else if (!t.isAfter(e) && !t.isBefore(e.minusMinutes(LAST))) { end = e.plusMinutes(LAST); more++ } }
        return State(end, hit || end?.isBefore(now) == true, hit, more, l.maxByOrNull { it.first.num }?.first)
    }
    /** 這個數字可不可以出；可以就回空字串 */
    fun check(v: Double, start: Double, cap: Double, top: Double?): String = when {
        v <= 0 -> "先寫金額"
        top == null && v < start -> "起標是 ${Adopt.nt(start)}"
        top != null && v < top + STEP -> "至少要 ${Adopt.nt(top + STEP)}"
        cap > 0 && v >= cap -> ""
        ((v - (top ?: start)) % STEP) != 0.0 -> "一標是 100 的倍數，可以寫 ${Adopt.nt((top ?: start) + (((v - (top ?: start)) / STEP).toInt() + 1) * STEP)}"
        else -> ""
    }
}
