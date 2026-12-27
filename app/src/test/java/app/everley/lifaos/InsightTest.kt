package app.everley.lifaos

import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 18.0：自由發問、跟平常比、預測、一週實驗、Gemini 前的清洗。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class InsightTest {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "ins")) }
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); p.shot(name) }
    @Test fun insight() {
        val d = java.time.LocalDate.of(2026, 12, 27)
        fun sp(q: String) = AskBook.span(q, d).let { "${it.from}~${it.to}" }
        assertEquals("2026-11-01~2026-11-30", sp("上個月哪種設計賣最好")); assertEquals("2026-12-21~2026-12-27", sp("這週睡了多久")); assertEquals("2026-11-28~2026-12-27", sp("最近三十天上了幾節課")); assertEquals("2026-12-14~2026-12-20", sp("上週花多少"))
        assertEquals(AskBook.Subject.DESIGN, AskBook.subject("上個月哪種設計賣最好")); assertEquals(AskBook.Subject.SPEND, AskBook.subject("這個月花最多在哪裡") ?: AskBook.Subject.SPEND); assertEquals(AskBook.Subject.DRAW, AskBook.subject("我都什麼時候畫畫")); assertEquals(AskBook.Subject.POST, AskBook.subject("哪個平台帶來最多詢問")); assertEquals(AskBook.Subject.SLEEP, AskBook.subject("這週睡了多久"))
        assertEquals("買家：（名字）\n（信箱） （號碼）", app.everley.lifaos.net.Gem.clean("買家：小雨\na.b@mail.com 0912-345-678"))
        p.start(); calm(26); val r = LifaApp.container(org.robolectric.RuntimeEnvironment.getApplication()).repository; val rnd = kotlin.random.Random(7); val t = app.everley.lifaos.util.TimeUtil.today()
        runBlocking { for (i in 45L downTo 0L) { val x = t.minusDays(i); val at = x.atTime(9 + (i % 8).toInt(), 0).atZone(app.everley.lifaos.util.TimeUtil.zone).toOffsetDateTime().toString(); val sl = if (i < 3) 4.8 else 6.5 + rnd.nextDouble() * 1.6
            r.save(RecordEntity("sl_$x", Rec.SLEEP, num = sl, num2 = 3.0, tag = "$x", at = at)); r.save(app.everley.lifaos.data.local.entity.JournalEntity(id = "j$x", at = at, mood = if (sl > 7) "平穩" else if (i % 3 == 0L) "鬱期" else "平穩", moodLevel = 2, updatedAt = at)); r.save(RecordEntity("en_$x", "energy_day", tag = "$x", title = if (sl < 6.8) "LOW" else "STEADY", at = at))
            if (i % 2 == 0L) r.save(RecordEntity("aw$x", Rec.ARTWORK, "練習 $i", at = at)); if (i % 6 == 0L) r.save(RecordEntity("dz$x", Rec.DESIGN, "孩子 $i", state = "賣出", num2 = 700.0 + i * 20, num = 4.0, at = at, updatedAt = at).with("sp" to if (i % 12 == 0L) "puff" else "shell", "soldAt" to at, "flow" to "sent", "buyer" to "小雨")); if (i % 3 == 0L) r.save(RecordEntity("st$x", St.POST, "貼文", tag = if (i % 2 == 0L) "Threads" else "Facebook", num = 300.0 + i, num2 = (i % 5).toDouble(), at = at)) }
            listOf("今年哪種設計賣最好", "這週睡了多久", "我都什麼時候畫畫", "哪個平台帶來最多詢問", "今年賺多少", "黑洞是什麼").forEach { q -> val a = r.askFree(q); println("→ $q｜${a.title}｜${a.lines}｜${a.bars.take(3)}｜${a.based}") }
            val b = r.think(true); val h = r.ahead(b); println("→ 看得出來 ${b.finds.map { it.text }}"); println("→ 偏移 ${h.drift.map { "${it.name} ${it.say(it.usual)}→${it.say(it.now)} z${"%.1f".format(it.z)}" }} ${h.shift}"); println("→ 預測 ${h.guess.map { it.title + it.big + it.range }}") }
        see("insight", "c0_in", 4000); p.tap("上個月哪種設計賣最好", 1500); p.shot("c0_in"); repeat(6) { p.swipe(540f, 1700f, 540f, 500f, 260); p.pass(600); p.shot("c${it + 1}_in") }
        println("errors ${p.errors.size}"); File(p.out, "errors.txt").writeText(p.errors.joinToString("\n\n")); assertTrue(p.errors.isEmpty())
    }
}
