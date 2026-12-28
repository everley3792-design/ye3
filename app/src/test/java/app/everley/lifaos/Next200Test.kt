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

/** 20.0：質感、年曆、專注、專業 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next200Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n200")) }
    private val ctx0 get() = org.robolectric.RuntimeEnvironment.getApplication()
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun ok() { var k = 0; while (p.has("收下") && k++ < 4) p.tap("收下", 700) }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); ok(); p.shot(name) }
    private fun down(n: Int) { repeat(n) { p.swipe(200f, 760f, 200f, 380f, 200) }; p.pass(500) }

    @Test fun look() {
        p.start(); calm(22); val r = LifaApp.container(ctx0).repository
        see("home", "l0"); see("atelier", "l1"); see("calendar", "l2"); see("academy", "l3"); p.tap("接受錄取", 2500); ok(); calm(6); see("academy", "l4"); see("academy/class-x-math", "l5"); see("life", "l6"); see("wallet", "l7"); see("settings", "l8")
        runBlocking { listOf("小狐狸", "星星兔", "月光貓").forEachIndexed { i, n -> r.save(BountyEntity("bj$i", n, "客人$i", priceTwd = 1200, stage = BountyStage.DRAWING, acceptedAt = TimeUtil.nowIso(), depositPaid = true, depositTwd = 600)) } }
        see("atelier", "l9"); p.tap("打卡上班", 2500); ok(); if (p.has("散會，開始工作")) p.back(); p.pass(900); p.shot("l10")
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }

    @Test fun data() {
        p.start(); calm(8); val r = LifaApp.container(ctx0).repository; val dao = r.database.recordDao()
        runBlocking {
            val l = Almanac.all; val dues = Almanac.dues(l, Alm.load(emptyList())); println("→ 年曆 ${l.size} 科目 ${l.groupBy { it.cat.id }.map { it.key + it.value.size }}")
            println("→ 早於活動 ${l.filter { dues[it.key]!!.day <= it.to }.map { it.key }} 超出範圍 ${l.filter { dues[it.key]!!.day !in it.window }.map { it.key }} 往前挪 ${dues.count { it.value.early }} 同一天 ${dues.values.groupBy { it.day }.filter { it.value.size > 1 }.keys}")
            println("→ 三月 ${l.filter { it.from.monthValue == 3 }.map { "${it.from.dayOfMonth}→${dues[it.key]!!.day.toString().drop(5)}" }}")
            println("→ 缺欄 ${l.filter { it.act.isBlank() || it.actEn.isBlank() || it.say.isBlank() || it.task.isBlank() || it.taskEn.isBlank() || it.exam && it.asks.size < 2 }.map { it.key }}");
            r.save(RecordEntity(Alm.SET, Alm.KIND, state = "set", data = mapOf("her" to "05-02"))); println("→ 1/9 ${r.almanacToday(LocalDate.of(2027, 1, 9)).map { it.title }} 5/2 ${r.almanacToday(LocalDate.of(2027, 5, 2)).map { it.title }}"); dao.deleteById(Alm.SET); r.almanacToday(LocalDate.of(2027, 1, 9))
            println("→ 月曆 ${Agenda.build(LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 31), mapOf(Alm.KIND to emptyList()), emptyList()).count { it.id.startsWith("ag:alm_") }}")
            r.deskStart("on:art", "畫畫", "線稿的頭"); println("→ 開工 ${dao.getKind(Desk.LINE).map { it.state + it.d("goal") }}"); r.deskEnd(Desk.key("on:art", "畫畫"), "左手"); println("→ 收工 ${dao.getKind(Desk.LINE).map { it.state + it.d("next") }}")
            println("→ 題目 ${r.askKeep("math-1", "正負數", listOf(Desk.question("負數是比零小的數", listOf("負數")) to "比零小", Desk.question("這一段沒有關鍵詞可是很長很長", listOf("負數")) to "x"))} ${dao.getKind(Desk.ASK).map { it.title }} 明天 ${Desk.due(dao.getKind(Desk.ASK), TimeUtil.today().plusDays(1)).size} 今天 ${Desk.due(dao.getKind(Desk.ASK), TimeUtil.today()).size}")
            r.tinySeed(); r.tinySeed(); println("→ 籤 ${dao.getKind(Desk.TINY).groupBy { it.tag }.map { it.key + it.value.size }}")
            val s = Brief.slip(30_000); println("→ 代扣 ${s.tax} ${s.nhi} ${s.net} 小額 ${Brief.slip(5000).net}"); println("→ 新課 ${listOf("study", "money", "business").map { c -> c + Academy.course(c)!!.lessons.size + "/" + Academy.course(c)!!.lessons.minOf { it.asks.size } }}")
        }
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }

    @Test fun screens() {
        p.start(); calm(22); val r = LifaApp.container(ctx0).repository
        see("almanac", "a0"); down(2); p.shot("a1"); see("almanac/2027-03-09", "a2"); down(3); p.shot("a3"); see("almanac/2027-03-22", "a4"); down(3); p.shot("a5")
        see("timers", "b0"); down(1); p.shot("b1"); runBlocking { r.deskStart("", "", "線稿的頭和手") }; p.pass(400); p.go("home", 600)
        see("tiny", "b2"); p.tap("抽一張", 1500); p.shot("b3")
        see("timers", "b4"); if (p.has("整件做完了")) p.shot("b5")
        see("academy", "c0"); p.tap("接受錄取", 2500); ok(); calm(6); see("academy/class-x-study", "c1"); see("academy/lesson-study-1", "c2"); see("academy/recall-study-1", "c3"); see("academy/stuck", "c4"); see("academy/course", "c5"); p.tap("讀書的方法", 1500); p.tap("課程大綱", 1200); p.shot("c6")
        runBlocking { r.save(BountyEntity("bj1", "小狐狸半身", "小雨", priceTwd = 24000, stage = BountyStage.DRAWING, acceptedAt = TimeUtil.nowIso(), due = TimeUtil.today().plusDays(12).toString(), depositPaid = true, depositTwd = 12000)); r.save(RecordEntity("cf_bj1", "of_case", refId = "bj1", data = mapOf("who" to "小狐狸，左耳有缺角", "use" to "社群頭像", "est" to "8"))); r.save(RecordEntity("cx_bj1", Rec.COMMX, num = 6.5)); r.save(RecordEntity("rv1", "of_rev", "尾巴想要再蓬一點", "加大一圈，換了筆刷", refId = "bj1", state = "done", tag = "in", at = TimeUtil.nowIso())) }
        see("atelier", "d0"); see("atelier/case", "d1"); see("atelier/job:bj1", "d2"); p.tap("進度", 1200); p.shot("d3"); down(3); p.shot("d4"); p.tap("交件", 1200); down(0); see("atelier/job:bj1", "d5"); p.tap("結案", 1200); p.shot("d6"); see("atelier/book", "d7")
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }

    @Test fun more() {
        p.start(); calm(22); val c = LifaApp.container(ctx0); val r = c.repository
        see("timers", "e0"); down(4); p.shot("e1"); val vm = c; app.everley.lifaos.worker.TimerController.startPomodoro(ctx0, 25, 5, 2, "", "畫線稿"); runBlocking { r.deskStart("", "畫線稿", "線稿的頭和手") }; see("timers", "e2"); down(2); p.shot("e3"); app.everley.lifaos.worker.TimerController.skip(ctx0); see("timers", "e4"); app.everley.lifaos.worker.TimerController.stop(ctx0)
        see("academy", "f0"); p.tap("接受錄取", 2500); ok(); calm(6); see("academy", "f1"); down(2); p.shot("f2")
        runBlocking { r.save(BountyEntity("bj1", "小狐狸半身", "小雨", priceTwd = 24000, stage = BountyStage.DRAWING, acceptedAt = TimeUtil.nowIso(), depositPaid = true, depositTwd = 12000)); c.prefs.setTheme(app.everley.lifaos.data.preferences.ThemeMode.TWILIGHT); r.stStart("normal") }; p.pass(1500)
        see("home", "g0"); see("atelier", "g1"); see("almanac", "g2"); see("academy/class-x-money", "g3")
        runBlocking { c.prefs.setTheme(app.everley.lifaos.data.preferences.ThemeMode.entries.first()) }; app.everley.lifaos.ui.i18n.Lang.set(ctx0, true); p.pass(1500); see("almanac", "h0"); see("almanac/2027-04-15", "h1"); see("atelier/job:bj1", "h2"); see("tiny", "h3"); see("academy/class-x-study", "h4"); see("atelier", "h5"); app.everley.lifaos.ui.i18n.Lang.set(ctx0, false)
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }
}
