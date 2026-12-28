package app.everley.lifaos

import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.Trash
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.net.*
import app.everley.lifaos.ui.components.FormMemory
import app.everley.lifaos.ui.components.Starter
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** 19.3 打磨 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next193Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n193")) }
    private val ctx0 get() = org.robolectric.RuntimeEnvironment.getApplication()
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun ok() { var k = 0; while (p.has("收下") && k++ < 4) p.tap("收下", 700) }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); ok(); p.shot(name) }
    private fun down(n: Int) { repeat(n) { p.swipe(200f, 760f, 200f, 380f, 200) }; p.pass(500) }

    @Test fun data() {
        p.start(); calm(8); val r = LifaApp.container(ctx0).repository; val dao = r.database.recordDao(); val d = TimeUtil.today()
        runBlocking {
            Trash.empty(); val x = RecordEntity("zz1", Rec.STASH, "鑰匙，'盒子'", "第一行\n第二行，有逗號", images = listOf("pic:a.jpg"), data = mapOf("a" to "b,c")); r.save(x); val was = dao.getById("zz1"); val t = r.bin("鑰匙") { delete(dao.getById("zz1")!!) }
            val a = Trash.all(); println("→ 刪了 ${dao.getById("zz1") == null} 袋子 ${a.map { it.name + "/" + it.table + "/" + it.kind + "/" + it.sql.size }}"); println("→ 放回 ${r.unbin(a.first())} 一樣 ${dao.getById("zz1") == was} 袋子剩 ${Trash.all().size}")
            val t2 = r.bin("鑰匙") { delete(dao.getById("zz1")!!) }; println("→ 復原 ${r.undo(t2)} 回來 ${dao.getById("zz1") != null} 袋子剩 ${Trash.all().size}")
            r.save(RecordEntity("zl", Rec.LIST, "清單")); (1..3).forEach { r.save(RecordEntity("zi$it", Rec.LISTITEM, "東西$it", refId = "zl")) }; r.bin("清單") { dao.getKind(Rec.LISTITEM).filter { it.refId == "zl" }.forEach { delete(it) }; delete(dao.getById("zl")!!) }; println("→ 整份 ${Trash.all().first().let { it.sql.size.toString() + it.kind }} 放回 ${r.unbin(Trash.all().first())} ${dao.getKind(Rec.LISTITEM).count { it.refId == "zl" }}")
            r.database.questDao().getAll().first().let { q -> r.bin(q.title) { delete(q) }; r.unbin(Trash.all().first()); println("→ 任務放回 ${r.database.questDao().getById(q.id) == q}") }
            FormMemory.put("t", mapOf("price" to 1200.0, "sp" to "a", "l" to listOf("x", "y"), "b" to true, "no" to "")); println("→ 記得 ${FormMemory.get("t")}")
            listOf("paper", "goal", "stash", "list", "friend", "cloth", "client", "novel", "asset", "nature", "herb", "boss", "place").forEach { k -> Starter.of(k).also { l -> l.forEach { r.save(it) }; print("$k ${l.size}・") } }; println()
            println("→ 專題週 ${listOf(2027, 2028).map { ThemeWeek.mondays(it) }} 撞到 ${listOf(2027, 2028).flatMap { y -> ThemeWeek.mondays(y).filter { m -> (0L..4L).any { Campus.around(m).any { e -> e.on(m.plusDays(it)) && e.kind != "fest" } } } }} 今天 ${r.themeToday(LocalDate.of(2027, 3, 9)).map { it.title }}")
            println("→ 佈置 ${(0L..364L).map { d.plusDays(it) }.groupBy { app.everley.lifaos.ui.art.Dress.of(it) }.map { (k, v) -> k.label + v.first() + "×" + v.size }}")
            r.save(CalendarEventEntity("zw", "去公園散步", date = d.plusDays(1).toString())); val sky = SkyNow("台中", 0, 20.0, 20.0, 70, 1.0, SkyKind.RAIN, true, emptyList(), (0L..6L).map { DaySky(d.plusDays(it), 24.0, 16.0, if (it == 1L) 80 else 10, if (it == 1L) SkyKind.RAIN else SkyKind.CLEAR, "", "", 3.0) }); println("→ 雨天 ${r.wetPlans(sky).map { it.title + "→" + it.instead }}")
            r.classAsk(d, "math-1"); r.classAsk(d, "math-2"); println("→ 茶話 ${r.database.socialMessageDao().getAll().filter { it.id.startsWith("ck_") }.map { it.text }}")
            r.save(RecordEntity("ml1", MEAL, "蛋餅和豆漿", at = TimeUtil.nowIso())); r.save(RecordEntity("aw1", Rec.ARTWORK, "雨天的貓", at = TimeUtil.nowIso())); println("→ 今日一頁 ${r.dayPage(d).text()}")
        }
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }

    @Test fun screens() {
        p.start(); calm(22); val c = LifaApp.container(ctx0); val r = c.repository; val dao = c.database.recordDao()
        see("home", "a"); see("settings/try", "b"); p.tap("去試", 1500); p.shot("b1"); if (p.has("怪怪的")) p.tap("好", 900); see("settings/try", "b2")
        see("papers", "c"); if (p.has("先放一份範例來改")) { p.tap("先放一份範例來改", 1200); p.shot("c1") }; see("kit/eye", "d")
        runBlocking { listOf(0xFFEF7F8E, 0xFF5EB9E8, 0xFFFFE27A, 0xFF77C35B).forEachIndexed { i, col -> val b = android.graphics.Bitmap.createBitmap(400, 500, android.graphics.Bitmap.Config.ARGB_8888); b.eraseColor(col.toInt()); val ref = app.everley.lifaos.ui.components.PicStore.saveBitmap(b)!!; r.save(RecordEntity("ey$i", "eyepic", images = listOf(ref), at = TimeUtil.nowIso(), data = mapOf("shape" to if (i == 0) "圓圓的" else "", "color" to if (i == 1) "冷" else "", "mood" to if (i == 2) "安靜" else "", "hex" to "#%06X".format(col and 0xFFFFFF)))) } }
        see("home", "x"); see("kit/eye", "d1"); p.tap("抽三張", 1200); p.shot("d2"); down(1); p.tap("收藏的圖", 1200); p.shot("d3"); p.back()
        see("academy", "e0"); down(2); p.tap("接受錄取", 2500); ok(); runBlocking { r.save(RecordEntity("vn1", "vid_note", "一支影片", "The sea remembers everything.\n這句好聽", refId = "yt-x", num = 65.0, at = TimeUtil.nowIso())) }; see("academy/class-x-math", "e3"); see("academy/week", "e"); down(2); p.shot("e1"); see("today/page", "f"); see("weather", "g"); see("dex/walk", "h"); see("academy/lab", "i"); calm(3); down(5); p.shot("i0"); p.tap("The sea remembers", 1500); p.shot("i1"); p.back(); see("dreamhome", "j")
        runBlocking { r.save(RecordEntity("st9", Rec.STASH, "例：備用鑰匙", "抽屜")); r.bin("備用鑰匙") { delete(dao.getById("st9")!!) } }; see("settings/trash", "k"); p.tap("放回去", 1500); p.shot("k1"); see("atelier", "l")
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }

    /** 每一個 App 用很大的字走一次，找出被切掉、擠成直的、縮成點點的字 */
    @Test fun big() {
        org.robolectric.RuntimeEnvironment.setFontScale(1.15f); p.start(); calm(20); val c = LifaApp.container(ctx0); runBlocking { c.prefs.setFontScale(1.3f) }; p.pass(1500); p.shot("big_home"); val all = LinkedHashMap<String, MutableSet<String>>()
        (System.getenv("BIG")?.split(",") ?: (listOf("home", "settings") + app.everley.lifaos.ui.navigation.AppRegistry.apps.map { it.id })).forEach { id -> p.go(id, 1500); ok(); p.shot("big_$id"); repeat(2) { k -> p.tight().forEach { (t, w) -> all.getOrPut("$w｜${t.take(24)}") { LinkedHashSet() } += id }; if (k == 0) { down(2) } } }
        all.entries.sortedByDescending { it.value.size }.forEach { (k, v) -> println("→ 擠 $k ${v.take(4)} ${v.size}") }
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }

    /** 上下分割的半個螢幕，和橫著拿 */
    @Test @Config(sdk = [35], qualifiers = "w411dp-h400dp-420dpi") fun half() { p.start(); calm(20); listOf("home", "today", "calendar", "academy", "atelier", "tea", "wallet", "books").forEach { see(it, "half_$it", 1800) }; println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}") }
}
