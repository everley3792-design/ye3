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

/** 18.0： */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next186Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n6")) }
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); p.shot(name) }

    private fun press(x: Float, y: Float, dx: Float, dy: Float, hold: Long = 650) { val v = p.windows().last(); val s = android.os.SystemClock.uptimeMillis(); fun ev(a: Int, x: Float, y: Float) { val e = android.view.MotionEvent.obtain(s, android.os.SystemClock.uptimeMillis(), a, x, y, 0); v.dispatchTouchEvent(e); e.recycle() }
        ev(0, x, y); p.pass(hold); for (i in 1..4) { ev(2, x + dx * i / 4, y + dy * i / 4); p.pass(48) }; ev(1, x + dx, y + dy); p.pass(500) }
    @Test fun plan() {
        p.start(); calm(22); val cx = org.robolectric.RuntimeEnvironment.getApplication(); val r = LifaApp.container(cx).repository; val dao = LifaApp.container(cx).database.recordDao(); val mon = app.everley.lifaos.util.TimeUtil.weekStart(app.everley.lifaos.util.TimeUtil.today()).plusDays(7); val z = app.everley.lifaos.util.TimeUtil.nowIso()
        runBlocking { r.save(RecordEntity(Ac.ME, Ac.ME, "Everley").with("since" to "2026-12-01", "load" to "4")); (1..18).forEach { r.save(RecordEntity("t$it", Rec.TODO, "小事 $it", at = z, sortOrder = it).with("day" to "$mon")) } }
        see("calendar", "a"); p.tap("三天", 900); p.shot("b_three"); p.tap("週", 900); p.tap("下一週", 900); p.tap("日", 900); p.shot("c_day")
        println("→ 排不下 ${p.texts().filter { it.startsWith("這天排了") || it.startsWith("先把") }}")
        p.tap("好，移過去", 900); println("→ 移完 ${runBlocking { dao.getKind(Rec.TODO).filter { it.id.startsWith("t") }.groupBy { it.d("day") }.mapValues { it.value.size } }}")
        p.tap("減半", 1200); p.shot("d_half"); println("→ 減半 ${runBlocking { dao.getById("acx_$mon")?.data }} ${runBlocking { r.campusPeriods(mon).map { it.zh } }}")
        p.tap("平常", 1200); println("→ 恢復 ${runBlocking { dao.getById("acx_$mon")?.data }} ${runBlocking { r.campusPeriods(mon).size }}")
        p.tap("改作息", 1200); p.shot("e_edit"); p.tap("創作一：構思、草稿", 900); p.shot("f_form"); p.tap("先關掉", 900); println("→ 關掉後 ${runBlocking { dao.getById("rhythm")?.d("edits") }}"); p.tap("加一段自己的", 900); p.shot("g_new"); p.tap("存好", 900); println("→ 加了 ${runBlocking { dao.getById("rhythm")?.d("edits") }}"); p.tap("另存一套", 700); p.tap("存", 900); p.shot("h_set"); println("→ 套組 ${runBlocking { dao.getKind("ryset").map { it.title } }}"); p.back(); p.pass(500); p.shot("i_after")
        see("home", "j"); p.has("現在").let { println("→ 首頁現在卡 $it") }
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(300)}")
    }
}
