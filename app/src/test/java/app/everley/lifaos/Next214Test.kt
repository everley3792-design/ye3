package app.everley.lifaos

import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

/** 21.1–21.4：同一群人、同一本書、同一張地圖，三十七個入口收成十五個 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next214Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n214")) }
    private val ctx0 get() = org.robolectric.RuntimeEnvironment.getApplication()
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun ok() { var k = 0; while (p.has("收下") && k++ < 4) p.tap("收下", 700) }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); ok(); p.shot(name) }
    private fun down(n: Int) { repeat(n) { p.swipe(200f, 760f, 200f, 380f, 200) }; p.pass(500) }
    private fun L(s: String) = LocalDate.parse(s)
    private suspend fun LifaRepository.enroll() { save(RecordEntity(Ac.ME, Ac.ME, "Everley").with("since" to "2026-12-01", "load" to "4", "elA" to "chardes", "elB" to "wonder", "club" to "film", "club2" to "occult", "lv_alg2" to "1", "enrolled" to "x")); fullDay() }

    @Test fun data() {
        p.start(); calm(8); val c = LifaApp.container(ctx0); val r = c.repository; val db = c.database; val dao = db.recordDao(); val d = TimeUtil.today(); val z = TimeUtil.nowIso()
        runBlocking {
            r.enroll(); Ac.sync(dao.getById(Ac.ME)!!)
            app.everley.lifaos.ui.navigation.Hubs.all.forEach { h -> println("→ 入口 ${h.name} ${app.everley.lifaos.ui.navigation.AppRegistry.spots(h.id)} ${app.everley.lifaos.ui.navigation.AppRegistry.hubApps(h.id).size}") }
            println("→ 路 ${listOf("genesis", "gacha", "stamps", "income", "help", "batch", "moodHistory", "tiny", "music").map { app.everley.lifaos.ui.navigation.Routes.resolve(it) }}")
            println("→ 同學 ${ClassBook.posts.size} ${ClassBook.comments.size} ${ClassBook.replies.size} 缺 ${(ClassBook.posts + ClassBook.comments + ClassBook.replies).map { it.who }.distinct().filter { w -> School.people.none { it.id == w } }} 沒貼文 ${School.mates.map { it.id }.filter { m -> ClassBook.posts.none { it.who == m } }}")
            val days = (0L..150L).map { L("2027-01-04").plusDays(it) }; days.forEach { r.classTick(it.atTime(22, 30)) }; val mp = db.socialPostDao().getAll().filter { ClassBook.isMate(it.author) }.sortedBy { it.at }; println("→ 貼文 ${mp.size} 重複 ${mp.size - mp.map { it.text }.toSet().size} 連著同一人 ${mp.zipWithNext().count { (a, b) -> a.author == b.author }} 人 ${mp.groupingBy { it.author }.eachCount()}")
            println("→ 日子 ${listOf("2027-01-04", "2027-01-15", "2027-02-26", "2027-03-08", "2027-02-13").map { it + r.schoolMood(L(it)) }}")
            val post = SocialPostEntity("me1", text = "今天寫了一段英文，讀書", at = z); db.socialPostDao().upsert(post); repeat(30) { r.mateComment(post, teaKind(post)) }; println("→ 留言 ${db.socialCommentDao().getAll().filter { ClassBook.isMate(it.author) }.map { it.author + it.text.take(12) }.take(5)}"); r.mateReply(mp.last().id); println("→ 回話 ${db.socialCommentDao().getAll().lastOrNull { it.postId == mp.last().id }?.text}")
            println("→ 參加 2/14 ${r.joinDay("alm", L("2027-02-14"), "一起做卡片")} 記錄 ${dao.getKind(Ac.CLUB).map { it.id }}"); println("→ 參加 1/6 ${r.joinDay("alm", L("2027-01-06"))}"); println("→ 島上 2/6 ${r.joinDay("isle", L("2027-02-06"))}")
            listOf("2027-01-13T15:00", "2027-01-15T15:00", "2027-02-26T15:00", "2027-01-20T21:30").forEach { t -> r.herSet("schoolDay" to ""); println("→ 她說 $t ${r.schoolTalk(LocalDateTime.parse(t), emptySet(), emptyList())}") }
            println("→ 主題 ${listOf("減數分裂好難", "論點寫不出來", "對數是什麼", "明天要交作業", "委託客戶一直改稿", "米洛今天很好笑", "我今天請假沒去上課", "發售好緊張").map { it + "=" + HerTalk.hear(it).firstOrNull()?.topic?.k }}"); println("→ 句數 ${HerTalk.count}")
            println("→ 信 ${db.mailLetterDao().getAll().size} 她的 ${r.herLetterIds()}")
            r.save(dao.getById(Ac.ME)!!.with("wd_bio" to "1")); Ac.sync(dao.getById(Ac.ME)!!); println("→ 停修 ${days.take(14).map { x -> r.campusPeriods(x).count { it.course == "bio" } }.sum()} 成績 ${r.gradebook(L("2027-02-01")).map { it.course.id }}"); r.save(dao.getById(Ac.ME)!!.with("wd_bio" to ""))
            School.CORE.plus(School.ELECT).forEach { id -> val k = Academy.course(id)!!; k.lessons.forEach { l -> l.all.forEach { a -> check(a.picks.toSet().size == a.picks.size) { l.id + a.q } } } }; println("→ 課 ${School.CORE.plus(School.ELECT).map { it + Academy.course(it)!!.lessons.size }}")
            println("→ 人在哪 ${School.places.flatMap { it.who }.filter { w -> School.people.none { it.id == w } }} 沒地方 ${School.people.map { it.id }.filter { w -> School.places.none { w in it.who } }}")
        }
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }

    @Test fun screens() {
        p.start(); calm(22); val c = LifaApp.container(ctx0); val r = c.repository; val db = c.database; val z = TimeUtil.nowIso(); val d = TimeUtil.today()
        runBlocking { r.enroll(); val her = db.mailNpcDao().getAll().firstOrNull { isHerNpc(it) }; r.save(MailLetterEntity("lt1", her?.id ?: "np_rainne", "霖蘅", "letter", "窗邊的那張紙", "今天的光落在你的椅子上，我就多坐了一下。\n你不用回，我只是想讓你知道椅子是暖的。", z)); r.save(MailLetterEntity("lt2", her?.id ?: "np_rainne", "霖蘅", "letter", "關於薄荷", "牠又跑出來了。我把它放回去，但是留了一片葉子給你。", z, true))
            r.save(RecordEntity("alm_2027-01-01", Alm.KIND, "新年第一杯茶", "她挑了缺角的那個杯子", at = z, state = "done", updatedAt = z)); r.classTick(LocalDateTime.of(2027, 1, 13, 22, 30)); r.answered("bio-1", Academy.lesson("bio-1")!!.all[0], false); db.recordDao().getKind(Miss.KIND).forEach { r.save(it.copy(at = d.minusDays(1).atTime(18, 0).atZone(TimeUtil.zone).toOffsetDateTime().toString())) }; r.askKeep("bio-1", "生物", listOf("粒線體在做什麼？" to "把糖變成細胞用的能量")); db.recordDao().getKind(Desk.ASK).forEach { r.save(it.copy(at = d.minusDays(1).atTime(18, 0).atZone(TimeUtil.zone).toOffsetDateTime().toString())) } }
        see("growth", "h1"); see("haven", "h2"); see("workshop", "h3"); see("manifest", "h4"); see("dex", "a1"); see("skills", "a2"); down(2); p.shot("a2b"); see("shop", "a3"); see("atelier", "a4"); see("safety", "a5"); see("genesis", "a6"); p.back()
        see("tea", "t1"); down(1); p.shot("t2"); see("tea/ours", "t3"); see("tea/ours/mail", "t4"); p.tap("拆開 3 封信", 1500); p.shot("t5"); p.tap("收好", 900); listOf("duo" to "t6", "album" to "t7", "month" to "t8", "memory" to "t9").forEach { (n, k) -> see("tea/ours/$n", k, 1500) }
        see("tea/map", "m1"); p.tap("學校", 1200); p.shot("m2"); p.tap("溫室", 1200); p.shot("m3"); p.back(); p.tap("仙境", 1000); p.shot("m4"); see("tea/set", "m5")
        see("mailbox", "l1"); p.tap("居民", 1200); p.shot("l2"); down(3); p.shot("l3"); see("tulpa", "l4")
        see("academy/review", "r1"); p.tap("開始", 1200); p.shot("r2"); see("academy/oral-eng11", "r3"); p.tap("II", 900); p.shot("r4"); down(2); p.shot("r5"); see("academy", "r6"); down(3); p.shot("r7")
        see("garden", "g1"); see("sanctuary", "g2"); see("dreamhome", "g3"); down(2); p.shot("g4"); see("room", "g5"); see("home", "g6"); see("today", "g7")
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }

    @Test fun english() {
        p.start(); calm(20); app.everley.lifaos.ui.i18n.Lang.set(ctx0, true); val r = LifaApp.container(ctx0).repository; runBlocking { r.enroll(); r.classTick(LocalDateTime.of(2027, 1, 13, 22, 30)) }
        see("growth", "e1"); see("workshop", "e2"); see("tea", "e3"); see("tea/ours", "e4"); see("tea/map", "e5"); see("academy/review", "e6"); see("today", "e7"); see("academy/life", "e8"); see("skills", "e9"); see("mailbox", "ea")
        app.everley.lifaos.ui.i18n.Lang.set(ctx0, false); println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }
}
