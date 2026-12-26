// File: app/src/main/java/app/everley/lifaos/data/repository/RepoTidy.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.backup.WebData
import app.everley.lifaos.data.content.OverrideBook
import app.everley.lifaos.data.local.entity.BountyEntity
import app.everley.lifaos.data.local.entity.BountyStage
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.local.entity.QuestEntity
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.ShopItemEntity
import app.everley.lifaos.data.local.seed.SeedCore
import app.everley.lifaos.data.local.seed.SeedEconomy
import app.everley.lifaos.data.local.seed.SeedLife
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/*
 * 13.1 的整理：一開始有兩份內建內容，名字差一個字就算不同，同一件事會出現兩次。
 * 這裡把確定重複的合成一件：你改過、做過、買過的留著，紀錄和次數跟著搬；兩件都沒動過才留比較新的那一件。
 * 每一件都是人工對過的，不會用猜的去合。
 */

/** 拿掉的 → 留下來的 */
private val SAME_SHOP = listOf(
    "si_ramen" to "shop_ramen_01", "si_sashimi" to "shop_sashimi_01", "si_pizza" to "shop_pizza_01", "si_hotpot" to "shop_hotpot_01", "si_seafood" to "shop_seafood_01", "si_japanese" to "shop_japanese_01",
    "si_noodle" to "shop_noodle_01", "si_soda" to "shop_soda_01", "si_mcd" to "shop6_nugget", "si_milktea" to "shop6_milktea", "shop_tea_01" to "shop6_milktea", "si_chocoice" to "shop6_choco", "si_blacktea" to "shop6_tea",
    "si_cookie" to "shop_snack_01", "si_choco" to "shop_snack_01", "si_noreply" to "shop9_noreply", "si_crystal" to "shop_crystal_01", "si_merch" to "shop_merch_01",
)
private val SAME_QUEST = listOf(
    "q_wk_desk" to "q_week_03", "q_low_water" to "q_low_02", "q_low_air" to "q6_l03", "q_low_04" to "q_low_line", "q_low_aff" to "q6_l10", "q_day_02" to "q_da_sketch", "q_wk_oc" to "q_week_01",
    "q_wk_ledger" to "q6_w08", "q_mo_newmoon" to "q6_mo03", "q_mo_fullmoon" to "q_mo_03", "q6_mo02" to "q_mo_book", "q_se_03" to "q6_se01",
)
private val SAME_EVENT = listOf("ev_01" to "ev_rabbit_hay", "ev_02" to "ev_dog_heart", "ev_03" to "ev_cat_deworm", "ev_04" to "ev_food_restock", "ev_08" to "ev_post")

/** 一開始放的範例：假的客人、假的交稿日、照著別人家寫的照護時間。 */
private val SAMPLE_EVENTS = setOf("ev_rabbit_hay", "ev_momo_lingo", "ev_dog_heart", "ev_cat_deworm", "ev_litter", "ev_food_restock", "ev_post") + (1..12).map { "ev_%02d".format(it) }
private val SAMPLE_BOUNTIES = setOf("gb_oc", "gb_adopt", "gb_01", "gb_02", "cm_01", "cm_02", "cm_03")

const val TIDY = "tidy"

private fun ShopItemEntity.core() = copy(sortOrder = 0, updatedAt = "", enabled = true)
private fun QuestEntity.core() = listOf(title, note, category, tier, durationMin, rewardBells, target)
private fun CalendarEventEntity.core() = listOf(title, note, time, repeatDays, petId, endTime)

/** 做過一次就不再做；匯入舊備份之後會再檢查一次。回傳合掉了幾件。 */
suspend fun LifaRepository.tidy(book: OverrideBook.Book, web: WebData): Int = db.withTransaction {
    val mark = db.recordDao().getById(TIDY)
    if (mark?.d("v") == "1") return@withTransaction 0
    val now = TimeUtil.nowIso()
    var n = tidyOverrides(book, web.overrides)

    // ── 商城 ──
    val shop0 = (SeedEconomy.shop(now) + web.shop).associateBy { it.id }
    val boxed = db.coolingVaultDao().getAll().map { it.itemId }.toSet()
    fun ShopItemEntity.mine() = shop0[id]?.core() != core() || id in boxed
    SAME_SHOP.forEach { (a, b) ->
        val x = db.shopItemDao().getById(a) ?: return@forEach
        val y = db.shopItemDao().getById(b) ?: return@forEach
        if (x.mine() && y.mine()) return@forEach
        val (drop, keep) = if (x.mine()) y to x else x to y
        db.coolingVaultDao().getAll().filter { it.itemId == drop.id }.forEach { db.coolingVaultDao().upsert(it.copy(itemId = keep.id)) }
        if (keep.foodTags.isEmpty() && drop.foodTags.isNotEmpty() || !keep.isFood && drop.isFood) db.shopItemDao().upsert(keep.copy(foodTags = keep.foodTags.ifEmpty { drop.foodTags }, isFood = keep.isFood || drop.isFood, updatedAt = now))
        db.shopItemDao().delete(drop); n++
    }

    // ── 任務 ──
    val quest0 = (SeedCore.quests(now) + web.quests).associateBy { it.id }
    fun QuestEntity.mine() = quest0[id]?.core() != core()
    val player = loadPlayer()
    SAME_QUEST.forEach { (a, b) ->
        val x = db.questDao().getById(a) ?: return@forEach
        val y = db.questDao().getById(b) ?: return@forEach
        if (x.mine() && y.mine()) return@forEach
        val (drop, keep) = if (x.mine()) y to x else x to y
        db.questDao().upsert(
            keep.copy(
                doneCount = keep.doneCount + drop.doneCount, progress = maxOf(keep.progress, if (drop.target == keep.target) drop.progress else 0),
                status = if (drop.status == QuestStatus.DONE && keep.status == QuestStatus.OPEN) QuestStatus.DONE else keep.status, doneAt = maxOf(keep.doneAt, drop.doneAt), updatedAt = now,
            ),
        )
        if (player.mainQuestId == drop.id) storePlayer(loadPlayer().copy(mainQuestId = keep.id))
        db.questDao().delete(drop); n++
    }

    // ── 行程 ──
    val event0 = (SeedLife.calendar(now, TimeUtil.today()) + web.events).associateBy { it.id }
    fun CalendarEventEntity.mine() = event0[id]?.core() != core()
    SAME_EVENT.forEach { (a, b) ->
        val x = db.calendarEventDao().getById(a) ?: return@forEach
        val y = db.calendarEventDao().getById(b) ?: return@forEach
        if (x.mine() && y.mine()) return@forEach
        val (drop, keep) = if (x.mine()) y to x else x to y
        if (drop.lastDoneDate > keep.lastDoneDate) db.calendarEventDao().upsert(keep.copy(lastDoneDate = drop.lastDoneDate, updatedAt = now))
        db.calendarEventDao().delete(drop); n++
    }
    db.recordDao().upsert((mark ?: RecordEntity(TIDY, "meta")).with("v" to "1", "n" to n.toString()).copy(updatedAt = now))
    n
}

/** 還留著的範例。委託已經往下走過（收過訂金、換過階段）的就算是真的。 */
class Samples(val events: List<CalendarEventEntity>, val bounties: List<BountyEntity>) { val size: Int get() = events.size + bounties.size }

suspend fun LifaRepository.samples(): Samples {
    val seed = SeedLife.bounties("", TimeUtil.today()).associateBy { it.id }
    return Samples(
        db.calendarEventDao().getAll().filter { it.id in SAMPLE_EVENTS },
        db.bountyDao().getAll().filter { b -> b.id in SAMPLE_BOUNTIES && (seed[b.id]?.let { it.title == b.title && b.stage == BountyStage.POSTED } ?: true) },
    )
}

/** 問過了：不要的收走（可以復原），以後不再問。 */
suspend fun LifaRepository.samplesDone(drop: Set<String>) = db.withTransaction {
    db.calendarEventDao().getAll().filter { it.id in drop && it.id in SAMPLE_EVENTS }.forEach { db.calendarEventDao().delete(it) }
    db.bountyDao().getAll().filter { it.id in drop && it.id in SAMPLE_BOUNTIES }.forEach { db.bountyDao().delete(it) }
    val r = db.recordDao().getById(TIDY) ?: RecordEntity(TIDY, "meta", data = mapOf("v" to "1"))
    db.recordDao().upsert(r.with("asked" to "1").copy(updatedAt = TimeUtil.nowIso()))
}

// ───────────────────────────── 換成你自己的：五分鐘填四件 ─────────────────────────────

/** 一次填好：幾點吃藥、毛孩下一次是哪天、固定支出、三個帳戶現在有多少。沒填的就不動。 */
class FirstFill(val meds: List<Pair<String, String>> = emptyList(), val care: Map<String, LocalDate> = emptyMap(), val fixed: Int? = null, val money: Map<String, Long> = emptyMap())

/** 毛孩固定要做的四件：id、名字、多久一次、哪一群。 */
class CareKind(val id: String, val title: String, val every: Int, val pet: String, val color: String)
val CARE_KINDS = listOf(
    CareKind("ev_dog_heart", "狗狗心絲蟲預防藥", 30, "pet_dogs", "#C48D3F"), CareKind("ev_cat_deworm", "貓咪體內外驅蟲", 90, "pet_cats", "#F7B267"),
    CareKind("ev_rabbit_hay", "兔兔換墊料、補牧草", 7, "pet_rabbits", "#FDC0C7"), CareKind("ev_food_restock", "飼料和牧草補貨", 14, "", "#56BA5A"),
)

suspend fun LifaRepository.firstFill(f: FirstFill) = db.withTransaction {
    val now = TimeUtil.nowIso()
    val have = db.recordDao().getKind(app.everley.lifaos.data.local.entity.Rec.REMIND).filter { it.tag == "med" && it.state != "off" }.flatMap { it.d("times").split(',', '\n') }.map { it.trim() }.toSet()
    f.meds.filter { it.second !in have }.forEach { (name, time) -> db.recordDao().upsert(RecordEntity(TimeUtil.newId("rm"), app.everley.lifaos.data.local.entity.Rec.REMIND, title = name, tag = "med", at = now, updatedAt = now, data = mapOf("times" to time))) }
    f.care.forEach { (id, day) ->
        val k = CARE_KINDS.firstOrNull { it.id == id } ?: return@forEach
        val old = db.calendarEventDao().getById(id)
        db.calendarEventDao().upsert(
            old?.copy(title = k.title, date = day.toString(), repeatDays = k.every, lastDoneDate = "", updatedAt = now)
                ?: CalendarEventEntity(id, k.title, "pet", day.toString(), "", k.every, k.pet, true, "", "", k.color, now, allDay = true),
        )
    }
    f.fixed?.let { db.gameRulesDao().upsert(loadRules().copy(fixedMonthlyTwd = it)) }
    // 填的是「現在有多少」：把起始餘額往前推，之前記過的帳都還在
    if (f.money.isNotEmpty()) {
        val acc = db.accountDao().getAll()
        val bal = GameMath.ledger(acc, db.transactionDao().getAll()).balances
        acc.forEach { a -> f.money[a.id]?.let { want -> db.accountDao().upsert(a.copy(openingBalance = a.openingBalance + want - (bal[a.id] ?: 0L), updatedAt = now)) } }
    }
}
