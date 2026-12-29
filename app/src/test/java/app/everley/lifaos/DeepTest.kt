package app.everley.lifaos

import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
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

/** 用過一陣子的資料：每一頁都滑到底，看有沒有當掉。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class DeepTest {
    private val p = Phone(File(System.getProperty("shots")!!, "deep"))
    @Test fun deep() {
        p.start(); repeat(22) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
        val c = LifaApp.container(org.robolectric.RuntimeEnvironment.getApplication()); val r = c.repository; val db = c.database; val z = TimeUtil.nowIso(); val old = TimeUtil.isoPlusHours(-26)
        runBlocking {
            r.save(RecordEntity(Ac.ME, Ac.ME, "Everley").with("since" to "2026-12-01", "load" to "4", "elA" to "chardes", "elB" to "wonder", "club" to "film", "club2" to "occult", "enrolled" to "x", "house" to "bramble")); r.fullDay()
            School.CORE.forEach { id -> Academy.course(id)!!.lessons.take(4).forEach { l -> r.lessonDone(l.id, 0.7f, "記得這一段"); r.save(db.recordDao().getById("al_${l.id}")!!.copy(at = old)); l.all.take(2).forEach { a -> r.answered(l.id, a, false) } } }
            db.recordDao().getKind(Miss.KIND).forEach { r.save(it.copy(at = old)) }
            listOf("第一件", "第二件", "第三件").forEachIndexed { i, n -> db.bountyDao().upsert(BountyEntity("tb$i", n, client = "客人$i", priceTwd = 2400, depositPaid = i > 0, stage = BountyStage.flow[i + 2], due = TimeUtil.today().plusDays(i + 1L).toString(), sealedAt = if (i == 2) z else "", updatedAt = z)) }
            repeat(6) { i -> r.save(RecordEntity("ds$i", Rec.DESIGN, "孩子 $i", state = if (i < 2) "賣出" else "上架", at = z, updatedAt = z).with("price" to "1200", "soldAt" to z, "code" to "A-0$i")) }
            repeat(8) { i -> r.todoAdd("小事 $i") }; repeat(3) { r.classTick(java.time.LocalDateTime.of(2027, 1, 13 + it, 22, 30)) }
        }
        val more = listOf("academy/course", "academy/work", "academy/exam", "academy/life", "academy/library", "academy/lab", "academy/hall", "academy/keep", "academy/transcript", "academy/syllabus", "academy/daybook", "academy/videos", "academy/ged", "academy/week", "academy/mine", "academy/stuck", "academy/review", "academy/clubs", "academy/miss", "academy/enroll", "academy/oral-eng11", "academy/paper-bio", "academy/wq-alg2-1", "academy/lesson-guowen-1", "academy/class-x-bio",
            "atelier/case", "atelier/make", "atelier/office", "atelier/sell", "atelier/launch", "atelier/shop", "atelier/plan", "atelier/job:tb1", "atelier/book", "tea/ours", "tea/ours/duo", "tea/ours/month", "tea/ours/memory", "tea/map", "tea/set", "settings/try", "settings/trash", "settings?sub=genesis", "almanac/2027-10-27", "today/page", "kit/eye")
        (app.everley.lifaos.ui.navigation.AppRegistry.apps.map { it.id } + more).forEach { a ->
            val n = p.errors.size; p.go(a, 1100); var k = 0; while (p.has("收下") && k++ < 3) p.tap("收下", 500); val nm = a.replace(Regex("[/:?=]"), "_"); p.shot("${nm}_1"); repeat(9) { i -> p.swipe(200f, 1700f, 200f, 420f, 90); if (i == 0) { p.pass(400); p.shot("${nm}_2") } }; p.pass(400); p.shot("${nm}_3"); if (p.errors.size > n) { println("!! $a ${p.errors.last().take(500)}"); p.shot(a.replace('/', '_').replace(':', '_').replace('?', '_')) }
        }
        // 夜晚的配色再看一輪主要的頁
        runBlocking { c.prefs.setTheme(app.everley.lifaos.data.preferences.ThemeMode.TWILIGHT) }
        listOf("home", "today", "academy", "academy/hall", "academy/keep", "academy/course", "atelier", "guild", "bounty", "expedition", "affirm", "weather", "books", "shop", "tea", "tea/map", "calendar", "witch", "lists", "almanac").forEach { p.go(it, 1100); p.shot("n_" + it.replace('/', '_')) }
        p.go("affirm", 900); p.tap("更多 17", 900); p.shot("n_affirm_more"); p.go("guild", 900); p.swipe(845f, 865f, 845f, 865f, 40); p.pass(900); p.shot("n_guild_more")
        println("→ 頁 ${app.everley.lifaos.ui.navigation.AppRegistry.apps.size + more.size} errors ${p.errors.size}")
    }
}
