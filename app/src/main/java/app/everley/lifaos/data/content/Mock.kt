// File: app/src/main/java/app/everley/lifaos/data/content/Mock.kt
package app.everley.lifaos.data.content

/** 模擬考（assets/academy/mock.txt）。題型照 2026 年的托福與雅思，題目自己寫的，分數是估計。 */
object Mock {
    /** kind：words daily passage resp conv talk build email disc repeat inter tfng form chart task2 part1 part2 part3 */
    class Item(val kind: String, val head: String, val body: String, val asks: List<Academy.Ask> = emptyList(), val blanks: List<Pair<String, List<String>>> = emptyList())
    class Section(val id: String, val minutes: Int, val items: List<Item>)
    class Paper(val id: String, val title: String, val exam: String, val sections: List<Section>)
    @Volatile var source: (() -> String)? = null
    val papers: List<Paper> by lazy { runCatching { parse(source!!()) }.getOrDefault(emptyList()) }

    fun parse(raw: String): List<Paper> {
        val out = ArrayList<Paper>(); var head: List<String>? = null; var secs = ArrayList<Section>(); var sid = ""; var min = 0; var items = ArrayList<Item>()
        var cur: Item? = null; var asks = ArrayList<Academy.Ask>(); var bl = ArrayList<Pair<String, List<String>>>()
        fun item() { cur?.let { items += Item(it.kind, it.head, it.body, it.asks + asks, bl.toList()) }; cur = null; asks = ArrayList(); bl = ArrayList() }
        fun sec() { item(); if (sid.isNotEmpty()) secs += Section(sid, min, items); sid = ""; items = ArrayList() }
        fun paper() { sec(); head?.let { out += Paper(it[0], it[1], it[2], secs) }; head = null; secs = ArrayList() }
        raw.lines().forEach { l ->
            if (l.isBlank()) return@forEach
            when (l[0]) {
                '#' -> { paper(); head = l.drop(1).split('|') }
                '@' -> { sec(); l.drop(1).split('|').let { sid = it[0]; min = it[1].toInt() } }
                '?' -> Academy.ask(l)?.let { asks += it }
                else -> { val a = l.split('|'); when (a[0]) {
                    "blank" -> bl += a[1] to a[2].split(';')
                    "resp" -> { item(); cur = Item("resp", "", a[1], listOfNotNull(Academy.ask("?" + a.drop(2).let { x -> "選最自然的回答|" + x.joinToString("|") }))) }
                    "tfng" -> { item(); cur = Item("tfng", "", a[1], listOf(Academy.Ask(a[1], listOf("True", "False", "Not Given"), a[2].toInt(), a[3]))) }
                    "passage", "form", "chart" -> { item(); cur = Item(a[0], a[1], a.drop(2).joinToString("|")) }
                    "email", "disc", "part2" -> { item(); cur = Item(a[0], a.drop(2).joinToString("|"), a[1]) }
                    else -> { item(); cur = Item(a[0], "", a.drop(1).joinToString("|")) }
                } }
            }
        }
        paper(); return out
    }
    /** Complete the Words：{word} 露出前半，讓人補後半 */
    fun gaps(body: String): Pair<List<String>, List<Pair<String, String>>> { val r = Regex("\\{(\\w+)\\}"); val g = r.findAll(body).map { m -> val w = m.groupValues[1]; val k = (w.length + 1) / 2; w.take(k) to w.drop(k) }.toList(); return body.split(r) to g }
    /** 答對的比例換成大概的級分 */
    fun band(exam: String, share: Float): String { val s = share.coerceIn(0f, 1f); return if (exam == "ielts") { val steps = listOf(0.975f to 9.0, 0.925f to 8.5, 0.875f to 8.0, 0.825f to 7.5, 0.75f to 7.0, 0.675f to 6.5, 0.575f to 6.0, 0.475f to 5.5, 0.375f to 5.0, 0.3f to 4.5, 0.2f to 4.0); "%.1f".format(java.util.Locale.US, steps.firstOrNull { s >= it.first }?.second ?: 3.5) } else "%.1f".format(java.util.Locale.US, Math.round((1 + s * 5) * 2) / 2.0) }
}
