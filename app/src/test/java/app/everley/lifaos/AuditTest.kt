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

/** 稽核：每一頁量切掉的字、太小或沒名字的按鈕、英文模式沒翻到的字。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-420dpi")
class AuditTest {
    private val p = Phone(File(System.getProperty("shots")!!, "audit"))
    private val HAN = Regex("[\\u4e00-\\u9fff]")
    private fun go(mode: String, scale: Float, en: Boolean) {
        org.robolectric.RuntimeEnvironment.setFontScale(scale)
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
        if (en) app.everley.lifaos.ui.i18n.Lang.set(org.robolectric.RuntimeEnvironment.getApplication(), true)
        val out = File(System.getProperty("shots")!!, "audit_$mode.txt"); out.writeText(""); val seen = HashSet<String>()
        fun look(a: String) { val l = ArrayList<String>(); p.tight().forEach { (t, k) -> l += "字 $k「${t.replace("\n", "/").take(40)}」" }; p.touch(2.625f).forEach { l += "鈕 $it" }; if (en) p.texts().filter { HAN.containsMatchIn(it) }.forEach { l += "英 ${it.replace("\n", "/").take(120)}" }; l.filter { seen.add(it) }.forEach { out.appendText("$a\t$it\n") } }
        (app.everley.lifaos.ui.navigation.AppRegistry.apps.map { it.id } + more).forEach { a ->
            p.go(a, 900); var k = 0; while ((p.has("收下") || p.has("Take it")) && k++ < 3) { if (!p.tap("收下", 400)) break }; p.shot("${mode}_" + a.replace(Regex("[/:?=]"), "_")); look(a); repeat(5) { p.swipe(180f, 1500f, 180f, 300f, 90); p.pass(200); look(a) }
        }
        println("→ $mode ${out.readLines().size} errors ${p.errors.size} ${p.errors.take(2)}")
    }
    @Test fun small() = go("zh", 1f, false)
    @Test fun big() = go("big", 1.3f, false)
    @Test fun eng() = go("en", 1f, true)
}
