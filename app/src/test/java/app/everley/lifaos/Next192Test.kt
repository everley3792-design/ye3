package app.everley.lifaos

import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.net.OffDict
import app.everley.lifaos.ui.screens.growth.WordLook
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 19.2 閱讀、字典、大百科 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next192Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n192")) }
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun ok() { var k = 0; while (p.has("收下") && k++ < 4) p.tap("收下", 700) }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); ok(); p.shot(name) }
    private fun down(n: Int) { repeat(n) { p.swipe(200f, 760f, 200f, 380f, 200) }; p.pass(500) }

    @Test fun dict() {
        val c = org.robolectric.RuntimeEnvironment.getApplication(); var t = System.nanoTime()
        listOf("ran", "sisters", "take", "take off", "Polish", "serendipity", "zzzzq", "children", "better", "went", "'tween", "zymurgy").forEach { w -> val e = OffDict.find(c, w); println("→ $w ${e?.word} ${e?.phon} ${e?.common} ${e?.level} ${e?.exams} | ${e?.lines?.joinToString { it.pos + ":" + it.zh.take(30) }}") }
        println("→ took 是 ${OffDict.get(c, "took")?.how} ${OffDict.get(c, "took")?.base}"); println("→ 片語 ${OffDict.phrases(c, "take").joinToString { it.word + "=" + it.short }}"); println("→ 提示 ${OffDict.hint(c, "seren").map { it.word }}")
        println("→ 中翻英 ${OffDict.zh(c, "兔子").map { it.word + " " + it.pinyin + " " + it.en }}"); println("→ 查 12 次共 ${(System.nanoTime() - t) / 1_000_000} ms"); t = System.nanoTime(); repeat(300) { OffDict.get(c, listOf("moon", "witch", "rabbit", "studio", "zebra", "apple")[it % 6] ) }; println("→ 300 次 ${(System.nanoTime() - t) / 1_000_000} ms")
        println("→ 猜詞性 ${OffDict.guess("I want to polish the table", "polish")} ${OffDict.guess("The polish is dry", "polish")}")
        println("→ 大百科 ${Wiki.pages.size} ${Wiki.vols.map { v -> v.zh + Wiki.pages.count { it.vol.id == v.id } }} 斷掉的連結 ${Wiki.pages.flatMap { x -> x.to.filter { Wiki.page(it) == null } }} 沒有連結 ${Wiki.pages.filter { Wiki.links(it).isEmpty() }.map { it.name }}"); println("→ 季節桌 ${Wiki.table.filter { Wiki.page(it.value.page) == null }.keys} 香草 ${Wiki.herbs.filter { Wiki.page(it.name) == null }.map { it.name }} 節氣 ${Wiki.table.keys == Lunar.TERMS.toSet()}")
        println("→ ${Wiki.guesses(5).map { it.page.name + (if (it.real) "真" else "傳") + it.line }}")
    }

    @Test fun screens() {
        p.start(); calm(22); val c = LifaApp.container(org.robolectric.RuntimeEnvironment.getApplication()); val r = c.repository; val dao = c.database.recordDao()
        see("dex", "a"); down(2); p.shot("a2"); see("dex/w:毒茄參", "b"); down(3); p.shot("b2"); see("dex/w:烏鴉", "c"); down(2); p.tap("渡渡鳥", 200); p.tap("金烏", 1200); p.shot("c2"); p.tap("后羿", 1200); p.shot("c3"); see("dex/v:plant", "d"); see("dex/game", "e"); p.tap("真的", 900); p.shot("e2")
        see("dex/v:god", "d2"); see("dex/mix", "f"); p.tap("再抽一次", 1500); p.shot("f2"); see("dex/walk", "g"); see("dex/herbs", "h"); p.tap("種一種", 1000); p.shot("h1"); p.tap("迷迭香", 1200); p.shot("h2"); p.tap("迷迭香", 900); p.shot("h3"); see("dex/table", "i"); see("dex/notes", "j")
        WordLook.open("ran", "She ran down the hill and took off her shoes.", "測試"); p.pass(2500); p.shot("k"); down(2); p.shot("k1"); WordLook.now.value = null; p.pass(800); WordLook.open(""); p.pass(900); p.type("wit", 0); p.pass(900); p.shot("k2"); WordLook.now.value = null; p.pass(700); WordLook.open("圖鑑"); p.pass(1500); p.shot("k3"); WordLook.now.value = null; p.pass(700)
        println("→ 查過 ${runBlocking { dao.getKind("wlook").map { it.title + it.num } }}")
        see("today", "l"); println("→ 今天 ${runBlocking { r.wikiToday(app.everley.lifaos.util.TimeUtil.today()) }.map { it.title + it.done }}")
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }

    @Test fun reader() {
        p.start(); calm(22); val c = LifaApp.container(org.robolectric.RuntimeEnvironment.getApplication()); val r = c.repository
        val txt = File(app.everley.lifaos.ink.Docs.dir, "dtest.txt"); txt.writeText((1..6).joinToString("\n\n") { "CHAPTER $it\n\n" + "The melancholy lighthouse keeper wandered along the desolate shoreline, contemplating the turbulent waves. She had inherited the lantern from her grandmother, a formidable woman who despised idleness. Every evening the beacon flickered reluctantly, illuminating the jagged rocks below. A mischievous fox observed her from the thicket, waiting for scraps. \"You are persistent,\" she murmured, and the creature tilted its head with an inquisitive expression. " })
        val cbz = File(app.everley.lifaos.ink.Docs.dir, "dcomic.cbz"); java.util.zip.ZipOutputStream(cbz.outputStream()).use { z -> (1..12).forEach { i -> val b = android.graphics.Bitmap.createBitmap(700, 1000, android.graphics.Bitmap.Config.ARGB_8888); val k = android.graphics.Canvas(b); k.drawColor(-1); val q = android.graphics.Paint().apply { textSize = 90f }; listOf(floatArrayOf(30f, 30f, 330f, 460f), floatArrayOf(370f, 30f, 670f, 460f), floatArrayOf(30f, 500f, 670f, 970f)).forEachIndexed { n, f -> q.color = intArrayOf(0xFFE7B7A0.toInt(), 0xFFA0C7E7.toInt(), 0xFFB9E7A0.toInt())[n]; k.drawRect(f[0], f[1], f[2], f[3], q); q.color = -0x1000000; k.drawText("$i-${n + 1}", f[0] + 60, f[1] + 200, q) }; z.putNextEntry(java.util.zip.ZipEntry("page$i.png")); b.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, z); z.closeEntry() } }
        val (a, m) = runBlocking { app.everley.lifaos.reader.BookIn.adopt(c.database, "doc:dtest.txt", "txt", "燈塔") to app.everley.lifaos.reader.BookIn.adopt(c.database, "doc:dcomic.cbz", "cbz", "小漫畫") }; println("→ 書 ${a.id} ${a.why} 漫畫 ${m.id} ${m.why} 頁 ${app.everley.lifaos.ink.Docs.pages("doc:dcomic.cbz")}")
        println("→ 格子 ${app.everley.lifaos.ink.Panels.find(app.everley.lifaos.ink.Docs.page("doc:dcomic.cbz", 0, 700)!!, true).map { it.map { v -> "%.2f".format(v) } }}")
        see("books/${a.id}", "r"); p.tap("翻開來讀", 2500); ok(); p.shot("r1"); val v = p.windows().last(); fun tapAt(x: Float, y: Float) { val s = android.os.SystemClock.uptimeMillis(); listOf(0, 1).forEach { k -> val e = android.view.MotionEvent.obtain(s, s + k * 40, k, x, y, 0); p.windows().last().dispatchTouchEvent(e); e.recycle(); p.pass(60) }; p.pass(700) }
        tapAt(540f, 1100f); p.shot("r2"); p.tap("這章的字", 2500); p.shot("r3"); p.back(); p.pass(500); see("home", "x"); see("books/${a.id}", "x1"); p.tap("讀", 2000); tapAt(540f, 1100f); p.tap("三題", 2500); p.shot("r4")
        see("home", "x"); see("books/${m.id}", "s"); p.tap("翻開來讀", 2500); p.shot("s1"); tapAt(100f, 1100f); p.pass(900); p.shot("s2")
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }
}
