// File: app/src/main/java/app/everley/lifaos/data/repository/RepoMore.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.content.Deed
import app.everley.lifaos.data.content.DeedKind
import app.everley.lifaos.data.content.Rain
import app.everley.lifaos.data.content.Wiki
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.SocialMessageEntity
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.net.SkyNow
import app.everley.lifaos.util.TimeUtil
import java.time.DayOfWeek
import java.time.LocalDate

// ───────────────────────────── 專題週 ─────────────────────────────

/** 每學期一週，五科都圍著同一個物種轉：一天做一小塊，週五就有一隻完整的。 */
object ThemeWeek {
    const val KIND = "ac_week"   // id wk5_週一：title 牠的名字，body 介紹，tag 從哪一種真的動物開始，data：d0～d4 每天寫的，pic
    class Step(val zh: String, val en: String, val icon: String, val course: String, val ask: String, val hint: String)
    val steps = listOf(
        Step("生物：牠的身體", "Biology: its body", "leaf", "science", "牠靠身體的哪三個地方活下來？", "一個用來吃、一個用來躲、一個用來找同伴。從真的動物借，再改一點。"),
        Step("地理：牠住的地方", "Geography: where it lives", "globe", "social", "那裡是什麼地形、什麼天氣？鄰居是誰？", "先決定冷熱和乾濕，毛和顏色就會跟著出來。"),
        Step("數學：牠有多大", "Maths: how big it is", "calc", "math", "牠站起來幾公分？和一隻貓比是幾倍？", "把身高、頭、腳各寫一個數字，畫圖時就不會每張都不一樣。"),
        Step("國文和英文：牠的傳說", "Language: its legend", "book", "chinese", "以前的人怎麼說牠？", "寫三句中文，再挑一句寫成英文。傳說可以是錯的，錯得有原因更好。"),
        Step("美術：把牠畫出來", "Art: draw it", "palette", "design", "照前四天寫的，畫牠一張正面。", "一張就好。畫完可以當美術作業，也可以收進工坊的物種。"),
    )
    /** 這一年的專題週：避開考試和放假，都放在學期後半 */
    fun mondays(y: Int): List<LocalDate> = (if (y == 2027) listOf(LocalDate.of(y, 4, 12), LocalDate.of(y, 11, 1)) else listOf(LocalDate.of(y, 3, 30), LocalDate.of(y, 5, 12), LocalDate.of(y, 11, 16))).map { it.with(DayOfWeek.MONDAY) }
    fun dates(m:LocalDate,mode:String="")=app.everley.lifaos.data.content.DawnPlan.displayDays(mode).map{m.plusDays(it.toLong())}
    fun at(d: LocalDate,mode:String=""): LocalDate? = mondays(d.year).firstOrNull { d in it..dates(it,mode).last() }
    fun index(d:LocalDate,mode:String=""):Int=at(d,mode)?.let{dates(it,mode).indexOf(d)}?:-1
    fun next(d: LocalDate,mode:String=""): LocalDate = (mondays(d.year) + mondays(d.year + 1)).first { dates(it,mode).last() >= d }
    fun id(monday: LocalDate) = "wk5_$monday"
    fun done(r: RecordEntity?): Int = steps.indices.count { r?.d("d$it").orEmpty().isNotBlank() }
}
/** 專題週的那五天，排一件在「今天」 */
internal suspend fun LifaRepository.themeToday(d: LocalDate): List<DayItem> {
    if (!Joins.on("theme_week")) return emptyList(); val mode=db.recordDao().getById(Ac.ME)?.d("rhythmMode").orEmpty();val m = ThemeWeek.at(d,mode) ?: return emptyList(); val i=ThemeWeek.index(d,mode);if(i<0||app.everley.lifaos.data.content.DawnPlan.holiday(d,mode))return emptyList(); val s = ThemeWeek.steps[i]; val r = db.recordDao().getById(ThemeWeek.id(m)); val ok = r?.d("d$i").orEmpty().isNotBlank()
    return listOf(DayItem("tw:$d", DayKind.CLASS, "", s.icon, "專題週・${s.zh}", s.ask, done = ok, act = if (ok) "" else "寫", route = "academy/week"))
}

// ───────────────────────────── 下課後的一句 ─────────────────────────────

object ClassTalk {
    /** 上課前：一句就好，不催 */
    val before = listOf(
        "我先到了。你慢慢來，水記得帶。", "今天這一課我以前聽了兩次才懂，所以不急。", "坐下來就算贏一半了，另一半慢慢來。", "我幫你把桌子擦過了，可以直接放手。", "先想一個你最想知道的問題，其他的就會跟著來。",
        "如果中間想發呆，發完再回來就好。", "今天只要帶走一句。多的都是送的。", "我在隔壁那間。下課聽你說。",
    )
    /** 下課後：問一個問題。{t} 是那一課的名字。不回答也沒關係，不會再問第二次 */
    val after = listOf(
        "今天的「{t}」，哪一句你想留著？", "「{t}」裡面，有沒有哪裡和你在畫的東西很像？", "如果要把「{t}」講給貓聽，你會先說哪一句？", "剛剛那節「{t}」，最奇怪的地方是什麼？",
        "「{t}」上完了。你覺得它是什麼顏色？", "我也想聽「{t}」。你挑一個你覺得最好玩的地方告訴我就好。",
    )
    fun hello(d: LocalDate, slot: Int): String = before[Math.floorMod(d.toEpochDay() * 3 + slot, before.size.toLong()).toInt()]
}
/** 下課後她在茶話問一個問題：一天最多一次，之前那則還沒看的話就不再傳。 */
suspend fun LifaRepository.classAsk(d: LocalDate, lesson: String) {
    if (!Joins.on("class_tea")) return; val dao = db.socialMessageDao(); val id = "ck_$d"; val all = dao.getAll(); if (all.any { it.id == id } || all.any { it.id.startsWith("ck_") && !it.seen }) return
    val t = Academy.lesson(lesson)?.zh ?: return; val now = TimeUtil.nowIso(); val s = ClassTalk.after[Math.floorMod(d.toEpochDay(), ClassTalk.after.size.toLong()).toInt()].replace("{t}", t)
    dao.upsert(SocialMessageEntity(id, TeaWho.HER, s, source = "life", seen = false, at = now, updatedAt = now))
}

// ───────────────────────────── 今日一頁 ─────────────────────────────

/** 今天一整天，自己排成一頁：上了什麼、做了什麼、吃了什麼、兔子怎麼樣。每次都從紀錄讀出來，不另外存。 */
class DayPage(val day: LocalDate, val parts: List<Part>, val pics: List<String>, val line: String) {
    class Part(val name: String, val icon: String, val color: String, val lines: List<String>)
    val empty: Boolean get() = parts.isEmpty() && pics.isEmpty()
    fun text(): String = "${day.monthValue} 月 ${day.dayOfMonth} 日\n" + parts.joinToString("\n") { "\n${it.name}\n" + it.lines.joinToString("\n") { l -> "・$l" } } + if (line.isBlank()) "" else "\n\n$line"
}
const val DAYLINE = "daypage"   // id dp_日期：body 自己寫的那一句
suspend fun LifaRepository.dayPage(d: LocalDate): DayPage {
    val dao = db.recordDao(); val l = dayBook(d, d); fun on(s: String) = TimeUtil.dateOf(s) == d
    fun pick(vararg k: DeedKind): List<String> = l.filter { it.kind in k }.map(Deed::title).filter { it.isNotBlank() }.distinct().let { x -> if (x.size > 6) x.take(6) + "還有 ${x.size - 6} 件" else x }
    val meals = dao.getKind(MEAL).filter { on(it.at) }.sortedBy { it.at }.map { (if ((TimeUtil.parse(it.at)?.atZone(TimeUtil.zone)?.hour ?: 12) < 11) "早餐：" else "午餐：") + it.title }
    val pets = pick(DeedKind.PET); val sleep = l.firstOrNull { it.kind == DeedKind.SLEEP }?.title
    val eyes = dao.getKind("eyepic").count { on(it.at) }; val walks = dao.getKind(Wk.WALK).filter { on(it.at) }.map { "散步任務：" + it.title } + dao.getKind(Wk.NOTE).filter { on(it.at) }.map { "自然筆記：" + it.title.ifBlank { "還不知道是什麼" } }
    val parts = listOf(
        DayPage.Part("上了什麼", "school", "#6FAE9C", pick(DeedKind.CLASS, DeedKind.WORD, DeedKind.READ)), DayPage.Part("做了什麼", "palette", "#F08FA8", pick(DeedKind.ART, DeedKind.JOB, DeedKind.STUDIO, DeedKind.OC, DeedKind.QUEST, DeedKind.FOCUS)),
        DayPage.Part("吃了什麼", "rice", "#F2A07E", meals), DayPage.Part("毛孩", "rabbit", "#77C35B", pets), DayPage.Part("家裡和自己", "home", "#C98F4E", listOfNotNull(sleep) + pick(DeedKind.HOME, DeedKind.CARE)),
        DayPage.Part("去了哪裡、和誰", "train", "#6FA3E8", pick(DeedKind.OUT, DeedKind.PEOPLE)), DayPage.Part("喜歡的事", "sparkle", "#8E7BEF", pick(DeedKind.MAGIC, DeedKind.TAROT, DeedKind.SPELL, DeedKind.TULPA, DeedKind.TRPG, DeedKind.GARDEN, DeedKind.NOTE) + walks + listOfNotNull(if (eyes > 0) "收了 $eyes 張好看的圖" else null)),
    ).filter { it.lines.isNotEmpty() }
    val pics = dao.getLight().filter { on(it.at) && it.images.isNotEmpty() && it.kind in setOf(Rec.ARTWORK, Wk.WALK, Wk.NOTE, Wk.TABLE, "eyepic", "ac_work", MEAL, "trip") }.flatMap { it.images.take(1) }.filter { it.isNotBlank() }.distinct().take(6)
    return DayPage(d, parts, pics, dao.getById("dp_$d")?.body.orEmpty())
}

// ───────────────────────────── 下雨的那天 ─────────────────────────────

class WetPlan(val day: LocalDate, val rain: Int, val title: String, val instead: String)
/** 這一週會下雨、又排了要在外面做的事 */
suspend fun LifaRepository.wetPlans(s: SkyNow?, from: LocalDate = TimeUtil.today()): List<WetPlan> {
    if (s == null || !Joins.on("rain_plan")) return emptyList(); val ev = db.calendarEventDao().getAll(); val todo = db.recordDao().getKind(Rec.TODO)
    return s.days.filter { it.date in from..from.plusDays(6) && Rain.wet(it) }.flatMap { x ->
        val l = ev.filter { GameMath.isDueOn(it, x.date) && Rain.outside(it.title) }.map { it.title } + todo.filter { it.state.isBlank() && it.d("day") == x.date.toString() && Rain.outside(it.title) }.map { it.title } + listOfNotNull(if (Campus.elective(x.date) == "drawing") "週六選修：戶外寫生" else null)
        l.distinct().map { WetPlan(x.date, x.rain, it, Rain.indoor(it)) }
    }
}
/** 「今天」裡要在外面做的事，下雨天多一行室內版 */
internal fun wetNote(l: List<DayItem>, s: SkyNow?, d: LocalDate): List<DayItem> = if (!Joins.on("rain_plan") || !Rain.wetOn(s, d)) l else l.map { i -> if (!i.done && (i.kind == DayKind.EVENT || i.kind == DayKind.TODO || i.kind == DayKind.QUEST) && Rain.outside(i.title)) i.copy(sub = "今天會下雨：" + Rain.indoor(i.title)) else i }
