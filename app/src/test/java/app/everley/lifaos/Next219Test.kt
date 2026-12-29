package app.everley.lifaos

import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ink.Docs
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 21.9：做事和任務、技能接起來；閱讀器；小籤的做法。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next219Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n219")) }
    private val ctx0 get() = org.robolectric.RuntimeEnvironment.getApplication()
    private val r get() = LifaApp.container(ctx0).repository
    private val db get() = LifaApp.container(ctx0).database
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun ok() { var k = 0; while (p.has("收下") && k++ < 4) p.tap("收下", 700) }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); ok(); p.shot(name) }
    private fun down(n: Int) { repeat(n) { p.swipe(200f, 760f, 200f, 380f, 200) }; p.pass(500) }
    private fun end() { System.clearProperty("LIFAD"); println("→ errors ${p.errors.size} ${p.errors.take(2).joinToString { it.take(900) }}") }
    private suspend fun LifaRepository.enroll() { save(RecordEntity(Ac.ME, Ac.ME, "Everley").with("since" to "2026-12-01", "load" to "4", "elA" to "chardes", "elB" to "wonder", "club" to "film", "club2" to "occult", "enrolled" to "x")); fullDay() }
    /** 紀錄的時間是真的現在，這裡改成假的今天 */
    private suspend fun move() { val d = System.getProperty("LIFAD")!!; val real = java.time.LocalDate.now(TimeUtil.zone).toString(); listOf("bk_ch", Ac.LESSON, Ac.WORK, Desk.DRAW, St.POST, CLASSLOG).forEach { k -> db.recordDao().getKind(k).forEach { x -> db.recordDao().upsert(x.copy(at = x.at.replace(real, d), updatedAt = x.updatedAt.replace(real, d), data = x.data.mapValues { it.value.replace(real, d) })) } } }
    private fun check(n: String, a: Any?, b: Any?) = println(if (a == b) "→ 對 $n" else "!! $n 是 $a，應該是 $b")

    @Test fun data() {
        System.setProperty("LIFAD", "2027-02-10"); p.start(); calm(3)
        runBlocking {
            r.enroll(); db.questDao().getAll().filter { it.status == QuestStatus.OPEN }.forEach { db.questDao().upsert(it.copy(status = QuestStatus.LATER)) }
            suspend fun q(id: String, t: String, track: String = "", target: Int = 1, tier: String = QuestTier.DAILY) = r.save(QuestEntity(id, t, tier = tier, trackStat = track, target = target))
            suspend fun st(id: String) = db.questDao().getById(id)!!.let { "${it.status}/${it.progress}" }
            q("a", "這週上三堂課", Echo.key("lesson"), 3, QuestTier.WEEKLY); q("b", "寫作業"); q("c", "讀完一章小說"); q("d", "做一件跟工作室有關的事", "none"); q("e", "上完課泡茶"); q("f", "複習三十個單字"); q("g", "整理作業本")
            val L = Academy.course("eng11")!!.lessons
            r.lessonDone(L[0].id, 0.9f); check("三堂課一格", st("a").substringAfter('/'), "1"); check("泡茶不動", st("e").substringBefore('/'), QuestStatus.OPEN)
            r.lessonDone(L[1].id, 0.9f); r.lessonDone(L[2].id, 0.8f); check("三堂課完成", st("a").substringBefore('/'), QuestStatus.DONE)
            check("技能寫得出來源", db.skillLogDao().getAll().any { it.why == "學院：${L[0].zh}" }, true)
            val g = r.practiceSkill("sk_lang", 12, "作業：小論文", "work"); check("作業打勾", st("b").substringBefore('/'), QuestStatus.DONE); println("→ 說法 ${g.lines()}"); check("作業本不動", st("g").substringBefore('/'), QuestStatus.OPEN)
            r.practiceSkill("sk_art", 5, "工作室", "studio"); check("都自己勾的不動", st("d").substringBefore('/'), QuestStatus.OPEN)
            r.save(BookEntity("bk1", "測試的書", status = "reading")); r.chapterDone("bk1", 0, "一"); check("讀一章打勾", st("c").substringBefore('/'), QuestStatus.DONE); q("c2", "看書"); r.chapterDone("bk1", 1, "二"); check("一天只猜一次", st("c2").substringBefore('/'), QuestStatus.OPEN)
            r.practiceSkill("sk_write", 5, "複習", "review"); check("單字任務不算複習", st("f").substringBefore('/'), QuestStatus.OPEN)
            move(); val w = r.weekBoard(); println("→ 週 " + w.joinToString { "${it.zh}${it.have}/${it.want}${it.unit}" }); check("讀完兩章滿", w.first { it.id == "read" }.full, true)
            val b0 = r.loadPlayer().bells; r.weekClaim("read"); val b1 = r.loadPlayer().bells; r.weekClaim("read"); check("只領一次", r.loadPlayer().bells, b1); check("有領到", b1 > b0, true); check("沒滿不能領", r.weekClaim("studio"), null)
            r.tinySeed(); check("專注籤十一張", db.recordDao().getKind(Desk.TINY).count { it.tag == "f" }, 11); check("每張都有做法", Tiny.sets.flatMap { it.items }.filter { TinyHow.of(it.first) == null }.map { it.first }, emptyList<String>())
            val t = RecordEntity("td_d_2027-02-10", Desk.DRAW, "寫三件感謝的事", tag = "d", at = TimeUtil.nowIso()); r.tinyDone(t, "熱水"); check("小籤養對技能", db.skillLogDao().getAll().any { it.skillId == "sk_heal" && it.why.startsWith("小籤") }, true)
            println("→ 養 " + r.termCourses() + " " + db.lifeSkillDao().getAll().map { s -> s.name + Echo.feeds(s.id, r.termCourses()).size })
            println("→ 日子 " + listOf("2027-03-08", "2027-07-12", "2026-12-29").map { s -> System.setProperty("LIFAD", s); s + r.weekBoard(java.time.LocalDate.parse(s)).map { it.zh + it.want } })
        }
        end()
    }

    private fun book(id: String, title: String, f: File, fmt: String) = runBlocking { val ref = f.name; r.save(BookEntity(id, title, author = "Lifa", status = "reading")); r.save(RecordEntity("bx_$id", Rec.BOOKX, title, refId = id, at = TimeUtil.nowIso()).with("file" to ref, "fmt" to fmt)) }
    private fun epub(f: File) = java.util.zip.ZipOutputStream(f.outputStream()).use { z -> fun e(n: String, s: String) { z.putNextEntry(java.util.zip.ZipEntry(n)); z.write(s.toByteArray()); z.closeEntry() }
        e("mimetype", "application/epub+zip"); e("META-INF/container.xml", "<?xml version=\"1.0\"?><container version=\"1.0\" xmlns=\"urn:oasis:names:tc:opendocument:xmlns:container\"><rootfiles><rootfile full-path=\"c.opf\" media-type=\"application/oebps-package+xml\"/></rootfiles></container>")
        val n = 5; e("c.opf", "<?xml version=\"1.0\"?><package xmlns=\"http://www.idpf.org/2007/opf\" version=\"3.0\"><metadata/><manifest>" + (1..n).joinToString("") { "<item id=\"c$it\" href=\"c$it.xhtml\" media-type=\"application/xhtml+xml\"/>" } + "<item id=\"nav\" href=\"nav.xhtml\" properties=\"nav\" media-type=\"application/xhtml+xml\"/></manifest><spine>" + (1..n).joinToString("") { "<itemref idref=\"c$it\"/>" } + "</spine></package>")
        e("nav.xhtml", "<html xmlns=\"http://www.w3.org/1999/xhtml\" xmlns:epub=\"http://www.idpf.org/2007/ops\"><body><nav epub:type=\"toc\"><ol>" + (1..n).joinToString("") { "<li><a href=\"c$it.xhtml\">Chapter $it</a></li>" } + "</ol></nav></body></html>")
        (1..n).forEach { c -> e("c$c.xhtml", "<html xmlns=\"http://www.w3.org/1999/xhtml\"><body><h1>Chapter $c</h1>" + (1..14).joinToString("") { "<p>The lantern keeper of street $c walked slowly past window number $it, counting the reflections that trembled on the wet stones and wondering which of them belonged to her.</p>" } + "</body></html>") } }

    @Test fun reader() {
        System.setProperty("LIFAD", "2027-02-10"); p.start(); calm(20); runBlocking { r.enroll() }
        val dir = Docs.file("x").parentFile!!; dir.mkdirs(); val e = File(dir, "t1.epub"); epub(e); book("b1", "The Lantern Street", e, "epub"); val t = File(dir, "t2.txt"); t.writeText((1..6).joinToString("\n") { c -> "第${c}章　雨停之後\n" + (1..18).joinToString("\n") { "　　她把窗推開一點，風裡有剛下過雨的味道。第 $it 盞燈還亮著，樓下的貓坐在門口，像在等一個很久以前約好的人。她想了想，決定今天先把這一頁讀完。" } }); book("b2", "雨停之後", t, "txt")
        see("books/b1", "a1"); p.tap("翻開來讀", 3500); p.shot("a2"); fun nx() { p.swipe(1010f, 1000f, 1010f, 1000f, 40); p.pass(1000) }
        nx(); p.shot("a3"); repeat(4) { nx() }; p.shot("a4"); println("→ 位置 " + runBlocking { db.recordDao().getById("bx_b1")!!.d("pos") }); p.swipe(540f, 1000f, 540f, 1000f, 40); p.pass(1200); p.shot("a5"); p.tap("下一章", 1500); p.shot("a6"); p.tap("回到剛才的地方", 1500); p.shot("a7"); println("→ 回來 " + runBlocking { db.recordDao().getById("bx_b1")!!.d("pos") })
        p.swipe(540f, 1000f, 540f, 1000f, 40); p.pass(1200); p.tap("字和紙", 1500); p.shot("a8"); p.tap("放鬆", 900); p.tap("字粗一點", 900); p.shot("a9"); p.swipe(540f, 60f, 540f, 60f, 40); p.pass(1500); p.shot("b1"); if (!p.has("目錄")) { p.swipe(540f, 1000f, 540f, 1000f, 40); p.pass(1200) }; p.tap("目錄", 1500); p.tap("Chapter 5", 1500); p.shot("b2"); var z = 0; while (!p.has("最後一頁了") && z++ < 14) nx(); p.shot("b3"); if (p.has("讀完了，蓋章")) p.tap("讀完了，蓋章", 2500); p.shot("b4"); ok(); p.shot("b5"); println("→ 讀完 " + runBlocking { db.bookDao().getById("b1")!!.let { it.status + it.progress } })
        see("books/b2", "c1"); p.tap("翻開來讀", 3500); nx(); nx(); p.shot("c2"); p.swipe(540f, 2290f, 540f, 2290f, 40); p.pass(900); p.shot("c3"); end()
    }

    @Test fun screens() {
        System.setProperty("LIFAD", "2027-02-10"); p.start(); calm(20); runBlocking { r.enroll(); r.save(BookEntity("x", "x")); r.chapterDone("x", 0, "x"); r.chapterDone("x", 1, "y"); listOf(0, 1).forEach { r.lessonDone(Academy.course("eng11")!!.lessons[it].id, 1f) }; r.save(QuestEntity("a", "這週上三堂課", tier = QuestTier.WEEKLY, trackStat = Echo.key("lesson"), target = 3)); listOf("p1", "p2").forEach { r.save(RecordEntity(it, St.POST, it, at = TimeUtil.nowIso())) }; move() }
        see("guild", "s1"); down(3); p.shot("s2"); see("guild/week", "s3"); p.tap("蓋章", 1500); ok(); p.shot("s4"); down(2); p.shot("s5"); see("skills/sk_lang", "s6"); down(2); p.shot("s7"); see("academy/course-eng11", "s8"); see("atelier/case", "s9")
        see("tiny", "t1"); down(1); p.tap("寫三件感謝的事", 2200); p.shot("t2"); p.tap("做了", 1800); ok(); p.shot("t3"); see("tiny/w", "t4"); down(1); p.tap("用六十秒解釋一件複雜的事", 1500); p.shot("t5"); see("tiny/m", "t6"); p.tap("辦一次有話題卡的聚餐", 1500); p.shot("t7"); p.tap("抽話題卡", 1500); p.shot("t8"); p.swipe(540f, 60f, 540f, 60f, 40); p.pass(1200); p.tap("約個時間", 1500); p.shot("t9"); see("tiny/f", "u1"); down(3); p.shot("u2"); see("timers", "u3"); p.tap("靜坐一分鐘", 900); down(1); p.shot("u4"); down(1); p.shot("u5")
        app.everley.lifaos.ui.i18n.Lang.set(ctx0, true); see("tiny/d", "z1"); see("guild/week", "z2"); see("skills/sk_lang", "z3"); down(2); p.shot("z4"); see("timers", "z5"); app.everley.lifaos.ui.i18n.Lang.set(ctx0, false); end()
    }

    /** 換一張大卡：下面的有沒有跟上 */
    @Test fun grow() { p.start(); calm(20); see("tiny/m", "g0"); p.tap("辦一次有話題卡的聚餐", 300); (1..9).forEach { p.shot("g$it") }; see("tiny/f", "h0"); p.tap("把手機放到別的房間", 1500); p.shot("h1"); p.pass(3000); p.shot("h2"); end() }

    /** 往下捲、深夜、橫放兩頁；鍵盤和音量鍵翻頁 */
    @Test fun modes() {
        p.start(); calm(20); val dir = Docs.file("x").parentFile!!; dir.mkdirs(); val e = File(dir, "t1.epub"); epub(e); book("b1", "The Lantern Street", e, "epub"); runBlocking { r.save(RecordEntity("reader", "meta").with("keys" to "1", "skin" to "night")) }
        fun key(c: Int) { p.windows().last().let { v -> listOf(0, 1).forEach { a -> v.dispatchKeyEvent(android.view.KeyEvent(a, c)) } }; p.pass(1200) }
        p.go("books/b1", 2500); ok(); p.shot("m0"); p.tap("翻開來讀", 3500); key(25); key(25); p.shot("m1")
        fun pos(): String = runBlocking { db.recordDao().getById("bx_b1")!!.d("pos") }
        val a = pos(); key(24); println("→ 音量鍵 " + a + " 再往回 " + pos()); runBlocking { r.save(RecordEntity("reader", "meta").with("keys" to "1", "scroll" to "1", "skin" to "green")) }; p.pass(2500); p.shot("m2"); key(25); key(25); p.shot("m3"); key(25); key(25); println("→ 捲到下一章 ${pos()}"); end()
    }
}
