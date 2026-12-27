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
class Next185Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n5")) }
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); p.shot(name) }

    private fun press(x: Float, y: Float, dx: Float, dy: Float, hold: Long = 650) { val v = p.windows().last(); val s = android.os.SystemClock.uptimeMillis(); fun ev(a: Int, x: Float, y: Float) { val e = android.view.MotionEvent.obtain(s, android.os.SystemClock.uptimeMillis(), a, x, y, 0); v.dispatchTouchEvent(e); e.recycle() }
        ev(0, x, y); p.pass(hold); for (i in 1..4) { ev(2, x + dx * i / 4, y + dy * i / 4); p.pass(48) }; ev(1, x + dx, y + dy); p.pass(500) }
    @Test fun audit() {
        p.start(); calm(22); val cx = org.robolectric.RuntimeEnvironment.getApplication(); val r = LifaApp.container(cx).repository; val t = app.everley.lifaos.util.TimeUtil.today(); val z = app.everley.lifaos.util.TimeUtil.zone; fun iso(d: java.time.LocalDate, h: Int, m: Int = 0) = d.atTime(h, m).atZone(z).toOffsetDateTime().toString()
        val f = app.everley.lifaos.ink.Docs.file("doc:audit.txt"); f.parentFile!!.mkdirs(); f.writeText(("Alice was beginning to get very tired of sitting by her sister on the bank, and of having nothing to do. Once or twice she had peeped into the book her sister was reading, but it had no pictures or conversations in it.\n\n").repeat(12))
        runBlocking { r.save(BookEntity("bk", "Audit Book", author = "x", status = "reading")); r.save(RecordEntity("bx_bk", Rec.BOOKX, "Audit Book", refId = "bk", at = iso(t, 9)).with("file" to "doc:audit.txt", "fmt" to "txt"))
            r.save(RecordEntity(Ac.ME, Ac.ME, "Everley").with("since" to "2026-12-01", "load" to "4")); val w = t.plusDays(8); r.save(RecordEntity("la", St.LAUNCH, "冬天的孩子", at = iso(w.plusDays(2), 15), until = iso(w.plusDays(3), 15), state = "on"))
            r.save(BountyEntity("tb1", "半身委託", "小雨", priceTwd = 2400, stage = "drawing", due = "${w.plusDays(1)}")); r.save(app.everley.lifaos.data.local.entity.CalendarEventEntity("e1", "看牙", date = "${w}", time = "11:00", endTime = "12:00")); r.save(app.everley.lifaos.data.local.entity.CalendarEventEntity("e2", "跟弟弟吃飯", date = "${w.plusDays(4)}", time = "12:30")) }
        runBlocking { r.save(RecordEntity("td1", Rec.TODO, "買牧草", at = iso(t, 9), data = mapOf("day" to "${t.plusDays(7)}", "time" to "10:30"))); r.save(RecordEntity("pp1", "st_plan", "上色過程", at = iso(t, 15), tag = "Threads")); r.save(RecordEntity("ds1", Rec.DESIGN, "霜葉", state = "上架", at = iso(t, 9)).with("end" to iso(t, 21))); r.save(app.everley.lifaos.data.local.entity.CalendarEventEntity("e9", "跟弟弟吃飯", date = "$t", time = "12:30", endTime = "13:30")) }
        see("home", "a_home"); see("today", "a_today"); see("calendar", "b_month"); p.tap("週", 900); p.shot("b_week"); println("→ 週 作息 ${p.has("創作一")}"); p.swipe(540f, 1500f, 540f, 700f, 260); p.pass(500); p.shot("b_week2"); see("calendar", "b_x"); p.tap("下一週", 900); p.shot("b_next"); p.tap("月", 900); p.shot("b_mon"); p.tap("日", 900); p.shot("b_day")
        run { val v2 = p.windows().last(); fun find(q: String) = Regex("Offset\\(([0-9.]+), ([0-9.]+)\\)").find(p.at(q))?.let { it.groupValues[1].toFloat() to it.groupValues[2].toFloat() }
            var t0 = 0L; fun e2(a: Int, x: Float, y: Float) { val e = android.view.MotionEvent.obtain(t0, android.os.SystemClock.uptimeMillis(), a, x, y, 0); v2.dispatchTouchEvent(e); e.recycle() }; fun rl(ms: Long) { val e = System.currentTimeMillis() + ms; while (System.currentTimeMillis() < e) p.pass(48) }
            val b = find("買牧草"); println("→ 牧草在 $b"); if (b != null) { val (x, y) = b; val x1 = x + 60; val y1 = y + 20; t0 = android.os.SystemClock.uptimeMillis(); e2(0, x1, y1); rl(700); for (i in 1..6) { e2(2, x1, y1 + 30f * i); rl(40) }; e2(1, x1, y1 + 180f); rl(900); println("→ 拖完 " + runBlocking { LifaApp.container(cx).database.recordDao().getById("td1") }?.data); p.shot("b_drag") }
            t0 = android.os.SystemClock.uptimeMillis(); val z = find("起床"); if (z != null) { e2(0, 800f, z.second + 10); rl(50); e2(1, 800f, z.second + 10); rl(900); println("→ 點空白 ${p.windows().size} ${p.texts().take(8)}"); p.shot("b_add"); p.back() } }
        p.pass(500); println("→ 日 創作=${p.has("創作一")} 兔子=${p.has("兔子")} 貼文=${p.has("貼文：上色過程")} 待辦=${p.has("買牧草")} 結標=${p.texts().any { it.startsWith("結標") }} ${p.has("午餐")}"); p.swipe(540f, 1700f, 540f, 500f, 300); p.pass(600); p.shot("b_day2"); p.swipe(540f, 1700f, 540f, 500f, 300); p.pass(600); p.shot("b_day3")
        see("books/bk", "c_book"); listOf("翻開來讀").firstOrNull { p.has(it) }?.let { p.tap(it, 2500) }; p.shot("c_open"); println("→ 視窗 ${p.windows().size} ${p.texts().take(30)}")
        p.pass(3000); p.shot("c_open2"); 
        fun st(n: String) { println("→ $n 查字=${p.has("完整字典")} 整句=${p.has("筆記")} 工具列=${p.has("目錄")}") }
        val v = p.windows().last(); var s0 = 0L; fun ev(a: Int, x: Float, y: Float) { val e = android.view.MotionEvent.obtain(s0, android.os.SystemClock.uptimeMillis(), a, x, y, 0); v.dispatchTouchEvent(e); e.recycle() }
        println("view ${v.width}x${v.height} 長按時間 ${android.view.ViewConfiguration.getLongPressTimeout()}")

        fun real(ms: Long) { val e = System.currentTimeMillis() + ms; while (System.currentTimeMillis() < e) p.pass(48) }
        fun case(n: String, x: Float, y: Float, hold: Long, mv: List<Pair<Float, Float>>) { s0 = android.os.SystemClock.uptimeMillis(); ev(0, x, y); real(hold); st("$n 按住"); mv.forEach { (a, b) -> ev(2, x + a, y + b); real(60) }; if (mv.isNotEmpty()) st("$n 移動後"); p.shot("d_${n}_hold"); val l = mv.lastOrNull() ?: (0f to 0f); ev(1, x + l.first, y + l.second); real(500); st("$n 放開"); p.shot("d_${n}_up"); if (p.has("筆記") || p.has("目錄")) { s0 = android.os.SystemClock.uptimeMillis(); ev(0, 540f, 300f); real(40); ev(1, 540f, 300f); real(600); st("$n 點空白收掉") } }
        case("A不動", 500f, 700f, 700, emptyList())
        case("B放開前抖", 500f, 700f, 700, listOf(6f to 4f, 10f to 12f))
        // 按下去的瞬間手指就有點滑（真的手指常這樣）
        fun early(n: String, d: Float) { s0 = android.os.SystemClock.uptimeMillis(); ev(0, 500f, 700f); real(80); ev(2, 500f + d / 2, 700f); real(80); ev(2, 500f + d, 700f); real(560); st("$n 按住"); ev(1, 500f + d, 700f); real(500); st("$n 放開"); p.shot("d_$n"); if (p.has("筆記") || p.has("目錄")) { s0 = android.os.SystemClock.uptimeMillis(); ev(0, 540f, 300f); real(40); ev(1, 540f, 300f); real(600) } }
        early("C一開始滑10px", 10f); early("D一開始滑24px", 24f); early("E一開始滑40px", 40f)
        s0 = android.os.SystemClock.uptimeMillis(); ev(0, 480f, 700f); real(700); ev(1, 480f, 700f); real(400); println("→ 按 sister 的位置 ${p.texts().filter { it in setOf("sister", "on", "her", "the") }}"); s0 = android.os.SystemClock.uptimeMillis(); ev(0, 600f, 1100f); real(700); ev(1, 600f, 1100f); real(400); p.shot("d_second"); println("→ 換選另一個字 ${p.has("完整字典")} ${p.texts().take(4)}"); println("slop ${android.view.ViewConfiguration.get(cx).scaledTouchSlop} 密度 ${cx.resources.displayMetrics.density}")
        // 課文裡按住英文字
        p.back(); p.back(); p.go("academy/lesson-lit-1", 2500); p.shot("e_lesson"); val at = p.at("narrator says one thing"); println("→ 課 $at / ${p.texts().filter { it.any { c -> c in (Char(97)..Char(122)) } }.take(12)}")
        run { val v2 = p.windows().last(); val m = Regex("Offset\\(([0-9.]+), ([0-9.]+)\\)").find(at); if (m != null) { val x = m.groupValues[1].toFloat() + 120f; val y = m.groupValues[2].toFloat() + 40f; val t0 = android.os.SystemClock.uptimeMillis(); fun e2(a: Int) { val e = android.view.MotionEvent.obtain(t0, android.os.SystemClock.uptimeMillis(), a, x, y, 0); v2.dispatchTouchEvent(e); e.recycle() }; e2(0); real(700); e2(1); real(600); p.shot("e_word"); println("→ 課文長按 字典=${p.has("劍橋")} ${p.texts().takeLast(12)}") } }
        println("errors ${p.errors.size} ${p.errors.firstOrNull()?.take(300)}")
    }
}
