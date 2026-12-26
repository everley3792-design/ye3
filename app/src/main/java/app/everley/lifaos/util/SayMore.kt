// File: app/src/main/java/app/everley/lifaos/util/SayMore.kt
package app.everley.lifaos.util

import java.time.LocalDateTime

/** 聽得懂的名字：毛孩、書、牌，和以前改過的分類 */
class SayWorld(val pets: Map<String, String> = emptyMap(), val books: Map<String, String> = emptyMap(), val cards: Map<String, String> = emptyMap(), val learned: Map<String, SaidKind> = emptyMap())

/** 「記一下」聽得懂的另外十種，還有一句話裡好幾件事。 */
object SayMore {
    private val HARD = Regex("[\\n；;]+|(?:[，,。]\\s*)?(?:然後|還有|另外|順便|再來)(?:要|是)?[，,]?\\s*")
    private val SOFT = Regex("[，,。]\\s*")
    private val LIST = Regex("[、，,]\\s*|\\s+(?:和|跟)\\s*|和|跟")

    /** 一句話裡有幾件事就拆成幾件；分不清楚的時候不拆 */
    fun many(raw: String, w: SayWorld = SayWorld(), now: LocalDateTime = LocalDateTime.now()): List<Said> {
        val t = raw.trim(); if (t.isEmpty()) return emptyList()
        // 夢、霖蘅說的話、想法：整段都是它的內容
        one(t, w, now).let { if (it.kind in setOf(SaidKind.DREAM, SaidKind.HER, SaidKind.IDEA, SaidKind.ART)) return listOf(it) }
        val hard = t.split(HARD).map { it.trim().trim('，', ',', '。') }.filter { it.isNotBlank() }
        val out = hard.flatMap { h -> val soft = h.split(SOFT).filter { it.isNotBlank() }; if (soft.size < 2) listOf(h) else { val l = soft.map { one(it, w, now) }; if (l.all { it.kind != SaidKind.TODO && it.kind != SaidKind.BOX } || l.all { it.kind == SaidKind.SPEND || it.kind == SaidKind.EARN }) soft else listOf(h) } }
        return out.take(8).flatMap { x -> val s = one(x, w, now); if (s.kind == SaidKind.BUY) s.title.split(LIST).map { it.trim() }.filter { it.isNotBlank() }.map { s.copy(title = it) } else listOf(s) }
    }

    fun one(raw: String, w: SayWorld = SayWorld(), now: LocalDateTime = LocalDateTime.now()): Said {
        val t = raw.trim(); val base = SayIt.parse(t, now); fun g(p: String) = Regex(p).find(t)
        g("^(?:想法|點子|想到)[：:，,\\s]\\s*(.+)$")?.let { return Said(it.groupValues[1], SaidKind.IDEA) }
        g("^(?:靈感|想畫|畫一張|可以畫|作品靈感)[：:，,\\s]?\\s*(.{2,})$")?.let { if (base.date == null && base.time == null) return Said(it.groupValues[1], SaidKind.ART) }
        g("^(?:我)?(?:昨晚|昨天|剛剛|今天)?(?:做了?一?個?夢|夢到了?|夢見了?)[：:，,]?\\s*(.*)$")?.let { return Said(it.groupValues[1].ifBlank { t }, SaidKind.DREAM) }
        g("^(?:霖蘅|她|Rainne|rainne)\\s*(?:剛剛|今天)?(?:說|回|告訴我|跟我說)(?:了)?[：:，,「]?\\s*(.+?)」?$")?.let { return Said(it.groupValues[1], SaidKind.HER) }
        g("^(?:心情|感覺)[：:，,\\s]\\s*(.+)$")?.let { return Said(it.groupValues[1], SaidKind.MOOD, extra = moodOf(it.groupValues[1])) }
        if (g("^(?:我|今天|現在|剛剛|突然)*(?:有點|好|很|超|非常|真的)*(?:累|煩|開心|難過|焦慮|緊張|生氣|害怕|孤單|平靜|低落|想哭|興奮|放鬆|悶|不安|幸福|滿足|空空的)(?:了|喔|啊|的|！|!|。)*$") != null) return Said(t, SaidKind.MOOD, extra = moodOf(t))
        g("^(?:單字|英文|記單字)[：:\\s]\\s*([A-Za-z][A-Za-z' -]*)[：:=＝\\s]*(.*)$")?.let { return Said(it.groupValues[1].trim().lowercase(), SaidKind.WORD, extra = it.groupValues[2].trim()) }
        g("^([A-Za-z][A-Za-z'-]{2,})\\s*[=＝：:]\\s*(\\S.*)$")?.let { return Said(it.groupValues[1].lowercase(), SaidKind.WORD, extra = it.groupValues[2].trim()) }
        g("^([a-z][a-z'-]{3,})$")?.let { return Said(it.groupValues[1], SaidKind.WORD) }
        if (g("抽到|抽了|今日牌|今天的牌") != null) w.cards.entries.filter { it.key in t }.maxByOrNull { it.key.length }?.let { c -> return Said(c.key, SaidKind.CARD, extra = if (g("逆位|倒|逆") != null) "1" else "", ref = c.value) }
        g("(?:讀到|看到|讀了|看了)\\s*(?:第)?\\s*(\\d{1,4})\\s*(頁|%|％)")?.let { m -> val b = w.books.entries.filter { it.key in t }.maxByOrNull { it.key.length } ?: w.books.entries.firstOrNull { b -> val k = t.replace(m.value, "").replace(Regex("[《》「」\\s]"), ""); k.length >= 2 && k in b.key } ?: w.books.entries.firstOrNull(); if (b != null) return Said(b.key, SaidKind.READ, extra = m.groupValues[1] + if (m.groupValues[2] == "頁") "p" else "%", ref = b.value) }
        if (t.length > 26 && t.none { it.isDigit() } && Regex("提醒|點|買|交稿|每天|每週").find(t) == null) return Said(t, SaidKind.BOX)
        val pet = w.pets.entries.firstOrNull { it.key.length > 1 && it.key.lowercase() in t.lowercase() }
        if (pet != null && base.time == null && (base.date == null || base.date == now.toLocalDate()) && base.repeat == 0 && base.amount == 0L && base.kind != SaidKind.DONE) return Said(t, SaidKind.PET, ref = pet.value, extra = pet.key)
        if (base.kind == SaidKind.TODO && base.date == null) {
            g("^(?:要|記得|得|去)?(?:買|補貨?|補)(?:一?下|點|些)?[：:]?\\s*(.+)$")?.let { return Said(it.groupValues[1], SaidKind.BUY) }
            g("^(.+?)(?:快)?(?:用完了?|沒了|吃完了?|喝完了?)$")?.let { if (it.groupValues[1].length in 1..10) return Said(it.groupValues[1], SaidKind.BUY) }
        }
        learned(t, base, w)?.let { return it }
        // 聽不太懂的長句子，不硬塞成任務
        if (base.kind == SaidKind.TODO && base.date == null && (t.length > 26 || t.endsWith("？") || t.endsWith("?"))) return Said(t, SaidKind.BOX)
        return base
    }

    /** 只從明顯的字判斷；看不出來就空著讓人自己選 */
    fun moodOf(t: String): String = when { Regex("低落|難過|想哭|空空|沒力|提不起勁").containsMatchIn(t) -> "鬱期"; Regex("平靜|放鬆|平穩|還好|滿足").containsMatchIn(t) -> "平穩"; else -> "" }

    /** 改過分類的句子：留下最像關鍵字的那一段（去掉數字和時間），下次遇到就照那樣放 */
    fun key(raw: String): String = SayIt.parse(raw).title.replace(Regex("[\\d\\s，。！？,.!?]"), "").take(8)
    private fun learned(t: String, base: Said, w: SayWorld): Said? {
        if (w.learned.isEmpty() || base.amount > 0) return null; val k = key(t); if (k.length < 2) return null
        val hit = w.learned.entries.filter { (x, _) -> x.length >= 2 && (x in k || k in x || common(x, k) >= maxOf(2, (minOf(x.length, k.length) * 0.6).toInt() + 1)) }.maxByOrNull { common(it.key, k) } ?: return null
        return if (hit.value == base.kind) null else base.copy(kind = hit.value)
    }
    private fun common(a: String, b: String): Int { var best = 0; for (i in a.indices) for (j in b.indices) { var n = 0; while (i + n < a.length && j + n < b.length && a[i + n] == b[j + n]) n++; if (n > best) best = n }; return best }
}
