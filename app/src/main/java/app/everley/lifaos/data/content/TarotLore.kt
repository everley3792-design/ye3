// File: app/src/main/java/app/everley/lifaos/data/content/TarotLore.kt
package app.everley.lifaos.data.content

import java.time.LocalDateTime

/** 每張牌完整的一頁：象徵、正逆位、五個面向、建議、可以寫的題目 */
class Lore(val symbol: String, val up: String, val rev: String, val loveRev: String, val workRev: String, val selfRev: String, val moneyRev: String, val bodyUp: String, val bodyRev: String, val advice: String, val asks: List<String>) {
    fun side(s: TarotBook.Side): String = when (s) { TarotBook.Side.LOVE -> loveRev; TarotBook.Side.WORK -> workRev; TarotBook.Side.SELF -> selfRev; TarotBook.Side.MONEY -> moneyRev }
}

object TarotLore {
    @Volatile var source: () -> String = { "" }
    private val all: Map<String, Lore> by lazy { source().lineSequence().filter { it.isNotBlank() && it[0] != '#' }.mapNotNull { l -> val a = l.split('|'); if (a.size < 12) null else a[0] to Lore(a[1], a[2], a[3], a[4], a[5], a[6], a[7], a[8], a[9], a[10], a[11].split('/').map { it.trim() }) }.toMap() }
    fun of(en: String): Lore? = all[en]
    fun ask(en: String, seed: Int): String = of(en)?.asks?.let { it[Math.floorMod(seed, it.size)] }.orEmpty()

    // ── 組合：同一個主題的牌碰在一起 ──
    private val THEMES = listOf(
        Triple("放下", setOf("Death", "Eight of Cups", "Six of Swords", "Ten of Swords", "The Tower", "Five of Cups"), "這幾張都在說「離開」。不用一次搬完，先決定第一箱是什麼。"),
        Triple("休息", setOf("Four of Swords", "The Hanged Man", "The Hermit", "Four of Cups", "The Star", "Temperance"), "好幾張都把椅子拉開了。這一桌的答案可能是：先睡。"),
        Triple("開始", setOf("The Fool", "Ace of Wands", "Ace of Cups", "Ace of Swords", "Ace of Pentacles", "Page of Wands", "Page of Pentacles"), "種子不只一顆。挑最小、最近的那顆先種。"),
        Triple("負擔", setOf("Ten of Wands", "Nine of Wands", "Nine of Swords", "The Devil", "Five of Pentacles", "Eight of Swords"), "這桌有點重。先問：哪一樣可以今天就放下或請人拿？"),
        Triple("一起", setOf("Three of Cups", "Two of Cups", "Ten of Cups", "Three of Pentacles", "Four of Wands", "The Lovers"), "人是這一桌的關鍵字。想到的第一個人，傳個貼圖給他。"),
        Triple("手藝", setOf("Eight of Pentacles", "Three of Pentacles", "The Magician", "Seven of Pentacles", "Knight of Pentacles", "The Empress"), "你的手知道怎麼做。今天做一點，比想清楚更有用。"),
        Triple("說清楚", setOf("Justice", "Ace of Swords", "Queen of Swords", "King of Swords", "The Emperor", "Seven of Wands"), "界線和句子是這一桌的工具。寫下一句你想說的話，唸一次。"),
    )
    fun themes(names: List<String>): List<String> = THEMES.filter { t -> names.count { it in t.second } >= 2 }.map { "${it.first}：${it.third}" }
    /** 這張牌常常和誰一起出現時，意思會加重 */
    fun mates(en: String): List<String> = THEMES.filter { en in it.second }.flatMap { it.second }.filter { it != en }.distinct().take(4)

    // ── 和最近的生活有關的地方 ──
    private val MAP = mapOf(
        TarotBook.Suit.WANDS to listOf(DeedKind.ART, DeedKind.OC, DeedKind.TRPG, DeedKind.QUEST), TarotBook.Suit.CUPS to listOf(DeedKind.PEOPLE, DeedKind.TULPA, DeedKind.PET, DeedKind.TEA),
        TarotBook.Suit.SWORDS to listOf(DeedKind.READ, DeedKind.WORD, DeedKind.NOTE, DeedKind.JOB), TarotBook.Suit.COINS to listOf(DeedKind.HOME, DeedKind.JOB, DeedKind.MONEY, DeedKind.GARDEN),
    )
    private val BIG = mapOf("The Magician" to DeedKind.ART, "The Empress" to DeedKind.GARDEN, "The Emperor" to DeedKind.QUEST, "The Hierophant" to DeedKind.READ, "The Lovers" to DeedKind.PEOPLE, "The Chariot" to DeedKind.OUT, "Strength" to DeedKind.PET, "The Hermit" to DeedKind.NOTE, "Justice" to DeedKind.MONEY, "The Moon" to DeedKind.TAROT, "The Star" to DeedKind.MAGIC, "The Sun" to DeedKind.OUT, "The World" to DeedKind.QUEST, "The High Priestess" to DeedKind.SPELL, "Temperance" to DeedKind.HOME, "Wheel of Fortune" to DeedKind.TRPG)
    /** 只挑平常的生活來對照，不拿身體和心情的紀錄出來解牌 */
    fun near(en: String, deeds: List<Deed>, now: LocalDateTime): Deed? {
        val kinds = TarotBook.suit(en)?.let { MAP.getValue(it) } ?: listOfNotNull(BIG[en]); val from = now.minusDays(6)
        val l = deeds.filter { !it.kind.private && it.at.isAfter(from) && it.kind in kinds && it.title.isNotBlank() }; return l.minWithOrNull(compareBy({ kinds.indexOf(it.kind) }, { -it.at.toEpochSecond(java.time.ZoneOffset.UTC) }))
    }
}
