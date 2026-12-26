// File: app/src/main/java/app/everley/lifaos/data/repository/RepoSay.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.local.entity.QuestEntity
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.QuickInputParser
import app.everley.lifaos.util.Said
import app.everley.lifaos.util.SaidKind
import app.everley.lifaos.util.TimeUtil
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/** 放好之後要說的那一句，和可以去看的地方。 */
class SaidDone(val text: String, val icon: String, val route: String, val gain: Gain? = null)

/** 從做什麼猜是哪一類（決定圖示、顏色和提醒的方式）。 */
fun saidEventKind(title: String): String = when {
    Regex("交稿|客人|委託|接案|草稿|線稿|完稿|報價|排單|上架").containsMatchIn(title) -> "commission"
    Regex("毛孩|貓|狗|兔|驅蟲|打針|疫苗|飼料|牧草|墊料|Momo|Lingo", RegexOption.IGNORE_CASE).containsMatchIn(title) -> "pet"
    Regex("滿月|新月|塔羅|許願|水晶|儀式").containsMatchIn(title) -> "moon"
    Regex("朋友|約|聚|見面|生日|一起|弟弟|爸爸|媽媽").containsMatchIn(title) -> "social"
    Regex("洗|澡|運動|睡|曬|保養|散步|休息|剪髮|看牙").containsMatchIn(title) -> "care"
    else -> "custom"
}

/** 順手的小事配一個圖示。 */
fun saidIcon(title: String): String = when {
    Regex("買|補貨|超市|家樂福|全聯").containsMatchIn(title) -> "cart"
    Regex("貓|狗|兔|毛孩|飼料|牧草|Momo|Lingo", RegexOption.IGNORE_CASE).containsMatchIn(title) -> "paw"
    Regex("垃圾|掃|拖|整理|收拾|洗碗|擦|倒").containsMatchIn(title) -> "broom"
    Regex("洗|澡|刷牙").containsMatchIn(title) -> "soap"
    Regex("畫|稿|上色|設計").containsMatchIn(title) -> "brush"
    Regex("信|訊息|回覆|寄|打給|電話").containsMatchIn(title) -> "mail"
    Regex("繳|付|錢|帳|存").containsMatchIn(title) -> "wallet"
    Regex("書|讀|英文|單字").containsMatchIn(title) -> "book"
    Regex("吃|煮|喝|飯").containsMatchIn(title) -> "bowl"
    Regex("衣|穿|摺").containsMatchIn(title) -> "shirt"
    else -> "check"
}

private fun hm(t: LocalTime?) = t?.let { "%02d:%02d".format(it.hour, it.minute) }.orEmpty()

/** 把聽懂的那一句放到該放的地方。 */
suspend fun LifaRepository.applySaid(s: Said): SaidDone = db.withTransaction {
    val now = TimeUtil.nowIso()
    val today = TimeUtil.today()
    val spoken = s.whenText(today)
    when (s.kind) {
        SaidKind.TODO -> { todoAdd(s.title, saidIcon(s.title), s.date ?: TimeUtil.nightDay(), hm(s.time)); SaidDone("${s.title}${if (s.date != null && s.date != today) "，$spoken" else "，今天"}", saidIcon(s.title), "home") }
        SaidKind.EVENT -> { saidEvents(s).forEach { db.calendarEventDao().upsert(it) }; SaidDone("${s.title}，$spoken", "calendar", "calendar") }
        SaidKind.VISIT -> {
            db.recordDao().upsert(RecordEntity(TimeUtil.newId("rm"), Rec.REMIND, title = s.title, tag = "visit", at = now, updatedAt = now).with("date" to (s.date ?: today).toString(), "times" to hm(s.time ?: LocalTime.of(10, 0))))
            SaidDone("${s.title}，$spoken。前一天晚上會先提醒", "calendar", "remind")
        }
        SaidKind.REMIND, SaidKind.MED -> {
            val times = (listOfNotNull(s.time) + s.more).ifEmpty { listOf(LocalTime.of(9, 0)) }.sorted().joinToString(",") { hm(it) }
            val base = RecordEntity(TimeUtil.newId("rm"), Rec.REMIND, title = s.title, at = now, updatedAt = now)
            when {
                // 每兩週、每個月、每 n 天：提醒那邊沒有這種週期，放日曆，一樣會叫
                s.repeat !in setOf(0, 1, 7) -> { saidEvents(s).forEach { db.calendarEventDao().upsert(it.copy(remind = true, kind = "care")) }; SaidDone("${s.title}，$spoken", "calendar", "calendar") }
                s.repeat == 0 -> { db.recordDao().upsert(base.copy(tag = "once").with("date" to (s.date ?: today).toString(), "times" to times)); SaidDone("${s.title}，$spoken 會叫你", "bell", "remind") }
                else -> {
                    val days = s.days.ifEmpty { if (s.repeat == 7) setOf((s.date ?: today).dayOfWeek.value) else emptySet() }
                    db.recordDao().upsert(base.copy(tag = if (s.kind == SaidKind.MED) "med" else "other").with("times" to times, "days" to days.sorted().joinToString(",")))
                    SaidDone("${s.title}，$spoken 會叫你", if (s.kind == SaidKind.MED) "pill" else "bell", "remind")
                }
            }
        }
        SaidKind.SPEND -> { val c = QuickInputParser.categoryOf(s.title); addExpense(s.amount, s.title, c, mood = "平穩"); SaidDone("${s.title} ${GameMath.formatNt(s.amount)}（$c）", "wallet", "wallet") }
        SaidKind.EARN -> {
            addIncome(s.amount, s.title, "委託收入", if ("賣貨便" in s.title) "賣貨便" else if ("duidui" in s.title.lowercase()) "duidui" else "", split = true)
            SaidDone("入帳 ${GameMath.formatNt(s.amount)}，照比例分到三個帳戶了", "bells", "wallet")
        }
        SaidKind.DONE -> {
            // 今天清單上有的就打勾；沒有就直接記成做完的一件小事，不會每天又跑出來
            val hit = db.questDao().getAll().firstOrNull { it.status == app.everley.lifaos.data.local.entity.QuestStatus.OPEN && s.title in it.title && (it.tier == QuestTier.LOW || it.tier == QuestTier.DAILY) }
            val g = if (hit != null) when (val o = completeQuest(hit.id)) { is QuestOutcome.Completed -> o.gain; is QuestOutcome.Progressed -> o.gain; else -> Gain() } else todoDone(todoAdd(s.title, saidIcon(s.title)).id)
            SaidDone("做完了「${hit?.title ?: s.title}」", "stamp", "home", g)
        }
    }
}

/** 一句話變成行程；一週好幾天的，一天一筆。 */
suspend fun LifaRepository.saidEvents(s: Said): List<CalendarEventEntity> {
    val today = TimeUtil.today()
    val kind = saidEventKind(s.title)
    val cats = db.calCategoryDao().getAll()
    val words = when (kind) { "pet" -> listOf("毛孩"); "commission" -> listOf("接案", "委託"); "social" -> listOf("社交", "朋友"); "moon" -> listOf("巫", "月"); "care" -> listOf("照顧", "身心"); else -> emptyList() }
    val cat = cats.firstOrNull { c -> words.any { it in c.name } }
    val days: List<LocalDate> = if (s.days.isNotEmpty()) s.days.sorted().map { today.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(it))) } else listOf(s.date ?: today)
    return days.map { d ->
        CalendarEventEntity(
            TimeUtil.newId("ev"), s.title, kind, d.toString(), hm(s.time), repeatDays = if (s.days.isNotEmpty()) 7 else s.repeat, remind = s.time != null, colorHex = cat?.colorHex ?: "#0CC6B8", updatedAt = TimeUtil.nowIso(),
            categoryId = cat?.id.orEmpty(), endTime = hm(s.end), allDay = s.time == null,
        )
    }
}

/** 一句話變成任務：每天、每週、每個月會放進那一階；其他的用現在這一階。 */
fun saidQuest(s: Said, tier: String): QuestEntity {
    val now = TimeUtil.nowIso()
    val t = when (s.repeat) { 1 -> QuestTier.DAILY; 7, 14 -> QuestTier.WEEKLY; -1 -> QuestTier.MONTHLY; else -> tier }
    val min = Regex("(\\d{1,3})\\s*分鐘").find(s.title)?.groupValues?.get(1)?.toIntOrNull() ?: when (t) { QuestTier.LOW -> 2; QuestTier.DAILY -> 10; QuestTier.WEEKLY -> 30; else -> 30 }
    val bells = when (t) { QuestTier.LOW -> 60; QuestTier.DAILY -> 100; QuestTier.WEEKLY -> 220; QuestTier.MONTHLY -> 450; else -> 600 }
    return QuestEntity(TimeUtil.newId("q"), s.title, t, durationMin = min, rewardBells = bells, energy = if (t == QuestTier.LOW) "low" else "any", createdAt = now, updatedAt = now)
}
