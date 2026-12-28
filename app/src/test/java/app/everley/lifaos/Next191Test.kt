package app.everley.lifaos

import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** 19.1 上班 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next191Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n191")) }
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun ok() { var k = 0; while (p.has("收下") && k++ < 4) p.tap("收下", 700) }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); ok(); p.shot(name) }
    private fun down(n: Int) { repeat(n) { p.swipe(200f, 760f, 200f, 380f, 200) }; p.pass(500) }

    @Test fun office() {
        p.start(); calm(22); val c = LifaApp.container(org.robolectric.RuntimeEnvironment.getApplication()); val r = c.repository; val dao = c.database.recordDao(); val t = app.everley.lifaos.util.TimeUtil.today(); val z = app.everley.lifaos.util.TimeUtil.zone
        fun at(d: Long) = t.minusDays(d).atTime(14, 0).atZone(z).toOffsetDateTime().toString()
        runBlocking {
            listOf("posted", "deposit", "drawing", "confirm", "final", "drawing").forEachIndexed { i, s -> r.save(BountyEntity("tb$i", "委託 ${i + 1} 號的頭像", "小雨$i", platform = "Threads", priceTwd = 1200L + i * 300, depositTwd = 500, depositPaid = true, stage = s, due = "${t.plusDays(i * 2L + 1)}", updatedAt = at(if (i == 2) 12 else 1))) }
            (1..6).forEach { r.save(BountyEntity("tz$it", "交過的 $it", "阿月", priceTwd = 2000, stage = "delivered", acceptedAt = at(20L + it), sealedAt = at(20L - it), updatedAt = at(15))) }
            (1..3).forEach { r.save(RecordEntity("td$it", Rec.DESIGN, "孩子 $it", state = if (it == 3) "賣出" else "草稿", num2 = 900.0, at = at(9), updatedAt = at(2)).with("sp" to "shell", "soldAt" to if (it == 3) at(0) else "")) }
            val jobs = c.database.bountyDao().getAll(); val ds = dao.getKind(Rec.DESIGN); val cy = Of.cycles(jobs, ds); println("→ 天數 $cy 八成 ${Of.p80(cy)}"); val l = Of.line(Cases.of(jobs, ds, emptyList(), emptyList()), emptyList(), cy, t); println("→ 在做 ${l.doing.map { it.title }} 候補 ${l.waiting.map { it.first.title + it.second }}")
            println("→ 月結日 ${(1..6).map { Of.monthEnd(LocalDate.of(2027, it, 1)) }} 季 ${Of.quarter(t)} ${Of.qid(t)}")
        }
        see("atelier", "a"); down(2); p.shot("a2"); see("home", "x"); see("atelier", "a3"); p.tap("打卡上班", 1500); p.shot("b"); if (!p.has("散會")) p.tap("開晨會", 1200); p.shot("b1"); p.tap("最重要的一件", 300); p.type("畫完第一隻的線稿", 0); p.tap("散會", 1500); ok(); p.shot("b2"); println("→ 晨會 ${runBlocking { dao.getKind(Rec.TODO).filter { it.id.startsWith("meet") }.map { it.title + it.d("time") } }}")
        p.tap("打卡下班", 1200); p.shot("c"); p.tap("關燈，打卡下班", 1500); ok(); p.shot("c1")
        runBlocking { c.database.bountyDao().getById("tb2")?.let { c.database.bountyDao().upsert(it.copy(updatedAt = at(14))) } }; see("atelier/make:tb2", "d"); down(1); p.shot("d1"); p.tap("怎麼辦", 900); p.shot("d2"); see("home", "x"); see("atelier/make:tb1", "d3"); down(1); p.tap("草稿確認了", 900); p.shot("d4"); p.tap("對方還要大改", 900); p.shot("d5")
        see("atelier/office", "e"); down(2); p.shot("e1"); see("atelier/doc:terms", "f"); see("atelier/doc:price", "f1"); see("atelier/doc:sop_close", "f2"); p.tap("截圖最後的出價", 700); p.shot("f3")
        see("atelier/card", "g"); down(2); p.shot("g1"); see("atelier/pay", "h"); p.tap("發這個月的薪資單", 1500); ok(); p.shot("h1"); see("atelier/quarter", "i"); down(2); p.shot("i1"); see("atelier/asset", "j"); see("atelier/file", "k"); see("atelier/plan", "l"); p.tap("一張圖做成四種貼文", 1000); p.shot("l1")
        see("home", "x"); see("atelier", "m"); p.tap("請假", 1000); p.shot("m1"); p.tap("3 個工作天", 700); p.shot("m2"); down(1); p.tap("請假", 400)
        runBlocking { val b = java.time.LocalDate.of(2026, 10, 1); val pages = app.everley.lifaos.ui.screens.studio.quarterPages(r, b); pages.forEachIndexed { i, d -> val bm = android.graphics.Bitmap.createBitmap(595, 842, android.graphics.Bitmap.Config.ARGB_8888); d(android.graphics.Canvas(bm)); File(p.out, "q$i.png").outputStream().use { bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) } } }
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }
}
