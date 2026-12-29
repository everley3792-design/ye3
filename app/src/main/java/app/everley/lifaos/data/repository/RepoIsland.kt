// File: app/src/main/java/app/everley/lifaos/data/repository/RepoIsland.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.local.entity.RecordEntity
import androidx.room.withTransaction
import app.everley.lifaos.data.content.GardenCatalog
import app.everley.lifaos.data.content.IslandEvents
import app.everley.lifaos.data.content.RoomCatalog
import app.everley.lifaos.data.content.SeedDef
import app.everley.lifaos.data.local.entity.GardenPlotEntity
import app.everley.lifaos.data.local.entity.PlayerStateEntity
import app.everley.lifaos.data.local.entity.RoomItemEntity
import app.everley.lifaos.util.TimeUtil

// ───────────────────────────── 技能練習、完整通行證 ─────────────────────────────

/** 技能樹「記一次練習」：手動加經驗，也有一點賽季 EXP。 */
suspend fun LifaRepository.practiceSkill(skillId: String, exp: Int, why: String = "", act: String = ""): Gain { val say = why.ifBlank { kotlin.coroutines.coroutineContext[Why]?.text.orEmpty() }.ifBlank { "練習" }; return db.withTransaction {
    val g = Gain()
    skillGain(skillId, exp, say, g)
    storePlayer(addPassExp(loadPlayer(), loadRules(), (exp / 5).coerceAtLeast(1), g).bump("skillPractices"))
    if (act.isNotBlank()) echo(act, g)
    g
} }

/** 圖鑑頁的收藏總覽：（名稱、已收集、總數）。 */
suspend fun LifaRepository.collectionOverview(): List<Triple<String, Int, Int>> {
    val p = loadPlayer()
    val pulls = db.gachaPullDao().getAll().map { it.prizeId }.toSet()
    val prizes = db.gachaPrizeDao().getAll()
    val cards = db.tarotCardDao().getAll()
    val read = db.tarotReadingDao().getAll().map { it.cardId }.toSet()
    val places = db.expeditionLocationDao().getAll()
    val visited = db.expeditionRunDao().getAll().filter { it.state == app.everley.lifaos.data.local.entity.RunState.CLAIMED }.map { it.locationId }.toSet()
    val bosses = db.bossDao().getAll()
    val recipes = db.craftRecipeDao().getAll()
    val stamps = db.achievementDao().getAll()
    val slips = db.omikujiSlipDao().getAll()
    val drawn = db.omikujiDrawDao().getAll().map { it.slipId }.toSet()
    val furniture = db.roomItemDao().getAll().map { it.defId }.toSet()
    val rec = db.recordDao().getLight()
    return listOf(
        Triple("扭蛋獎項", prizes.count { it.id in pulls }, prizes.size),
        Triple("合成過的配方", recipes.count { it.crafted > 0 }, recipes.size),
        Triple("去過的遠征地點", places.count { it.id in visited }, places.size),
        Triple("擊敗過的 Boss", bosses.count { it.defeatCount > 0 }, bosses.size),
        Triple("塔羅牌", cards.count { it.id in read }, cards.size),
        Triple("花草", GardenCatalog.seeds.count { (p.stats["harvest_${it.id}"] ?: 0) > 0 }, GardenCatalog.seeds.size),
        Triple("家具", RoomCatalog.items.count { it.id in furniture }, RoomCatalog.items.size),
        Triple("籤詩", slips.count { it.id in drawn }, slips.size),
        Triple("五本手札", rec.count { it.kind == app.everley.lifaos.data.local.entity.Rec.DEX && it.state == "seen" }, rec.count { it.kind == app.everley.lifaos.data.local.entity.Rec.DEX }),
        Triple("貼紙", rec.count { it.kind == app.everley.lifaos.data.local.entity.Rec.STICKER }, app.everley.lifaos.data.content.StickerBook.total),
        Triple("學堂的房間", rec.count { it.kind == app.everley.lifaos.data.local.entity.Rec.SCHOOL && it.state == "built" }, rec.count { it.kind == app.everley.lifaos.data.local.entity.Rec.SCHOOL && it.tag == "room" }),
        Triple("印章", stamps.count { it.unlockedAt.isNotBlank() }, stamps.size),
    )
}

// ───────────────────────────── 花園 ─────────────────────────────

/** 第一次打開花園時整理出四塊地。 */
suspend fun LifaRepository.gardenEnsure() = db.withTransaction {
    if (db.gardenPlotDao().getAll().isEmpty()) {
        val now = TimeUtil.nowIso()
        db.gardenPlotDao().upsertAll((1..GardenCatalog.START_PLOTS).map { GardenPlotEntity("gp_$it", sortOrder = it, updatedAt = now) })
    }
}

/** 種下一顆種子；鈴錢不夠時回傳還差多少（0＝種好了，-1＝這塊地正在長）。 */
suspend fun LifaRepository.plantSeed(plotId: String, seedId: String): Int = db.withTransaction {
    val plot = db.gardenPlotDao().getById(plotId) ?: return@withTransaction -1
    if (plot.seedId.isNotBlank()) return@withTransaction -1
    val s = GardenCatalog.seed(seedId) ?: return@withTransaction -1
    val p = loadPlayer()
    if (p.bells < s.price) return@withTransaction s.price - p.bells
    storePlayer(p.copy(bells = p.bells - s.price).bump("seedsPlanted"))
    db.gardenPlotDao().upsert(plot.copy(seedId = s.id, growth = 0, plantedAt = TimeUtil.nowIso(), wateredDay = "", updatedAt = TimeUtil.nowIso()))
    0
}

/** 幫所有還沒澆的地澆水，回傳澆了幾塊。每天一次、每塊 +1；忘記澆完全沒有影響。 */
suspend fun LifaRepository.waterGarden(): Int = db.withTransaction {
    val today = TimeUtil.todayKey()
    val todo = db.gardenPlotDao().getAll().filter { it.seedId.isNotBlank() && it.wateredDay != today && it.growth < (GardenCatalog.seed(it.seedId)?.need ?: 0) }
    if (todo.isNotEmpty()) {
        db.gardenPlotDao().upsertAll(todo.map { it.copy(growth = it.growth + 1, wateredDay = today, updatedAt = TimeUtil.nowIso()) })
        storePlayer(loadPlayer().bump("gardenWaters"))
    }
    todo.size
}

data class Harvest(val seed: SeedDef, val shiny: Boolean, val first: Boolean, val gain: Gain, /** 放進巫術素材櫃的有幾樣 */ val herbs: Int = 0)

/** 收成。8% 會開出閃亮的那一朵，獎勵加倍，再多一枚星輝印章。 */
suspend fun LifaRepository.harvest(plotId: String): Harvest? = db.withTransaction {
    val plot = db.gardenPlotDao().getById(plotId) ?: return@withTransaction null
    val s = GardenCatalog.seed(plot.seedId) ?: return@withTransaction null
    if (plot.growth < s.need) return@withTransaction null
    val g = Gain()
    val shiny = kotlin.random.Random.nextInt(100) < 8
    val m = if (shiny) 2 else 1
    var p = loadPlayer()
    val r = loadRules()
    val first = (p.stats["harvest_${s.id}"] ?: 0) == 0
    p = award(p, r, s.bells * m, 0, g, raw = true)
    if (shiny) p = addSeals(p, r, 1, g, raw = true).bump("harvestShiny_${s.id}").bump("harvestShiny")
    grantFragment(s.fragmentId, s.fragmentQty * m, g)
    p = addPassExp(p, r, 3, g)
    if (first) p = p.bump("harvestKinds")
    storePlayer(p.bump("harvests").bump("harvest_${s.id}"))
    db.gardenPlotDao().upsert(plot.copy(seedId = "", growth = 0, plantedAt = "", wateredDay = "", harvests = plot.harvests + 1, updatedAt = TimeUtil.nowIso()))
    // 香草和花瓣直接進素材櫃
    val herb = app.everley.lifaos.data.content.Fit.HERB[s.id].orEmpty()
    if (herb.isNotEmpty()) {
        val r0 = db.recordDao().getById("witchhave") ?: RecordEntity("witchhave", "meta")
        fun set(k: String): Set<String> = r0.d(k).split(',').filter { it.isNotBlank() }.toSet()
        db.recordDao().upsert(r0.with("have" to (set("have") + herb).joinToString(","), "low" to (set("low") - herb.toSet()).joinToString(",")).copy(updatedAt = TimeUtil.nowIso()))
    }
    Harvest(s, shiny, first, g, herb.size)
}

/** 挖起來：種子錢原封不動退回。 */
suspend fun LifaRepository.digUp(plotId: String): Int = db.withTransaction {
    val plot = db.gardenPlotDao().getById(plotId) ?: return@withTransaction 0
    val s = GardenCatalog.seed(plot.seedId) ?: return@withTransaction 0
    val p = loadPlayer()
    storePlayer(p.copy(bells = p.bells + s.price))
    db.gardenPlotDao().upsert(plot.copy(seedId = "", growth = 0, plantedAt = "", wateredDay = "", updatedAt = TimeUtil.nowIso()))
    s.price
}

/** 多開一塊地；鈴錢不夠時回傳還差多少（0＝開好了，-1＝已經滿了）。 */
suspend fun LifaRepository.expandGarden(): Int = db.withTransaction {
    val plots = db.gardenPlotDao().getAll()
    if (plots.size >= GardenCatalog.MAX_PLOTS) return@withTransaction -1
    val price = GardenCatalog.plotPrice(plots.size)
    val p = loadPlayer()
    if (p.bells < price) return@withTransaction price - p.bells
    storePlayer(p.copy(bells = p.bells - price))
    val n = (plots.maxOfOrNull { it.sortOrder } ?: 0) + 1
    db.gardenPlotDao().upsert(GardenPlotEntity(TimeUtil.newId("gp"), sortOrder = n, updatedAt = TimeUtil.nowIso()))
    0
}

// ───────────────────────────── 小屋 ─────────────────────────────

private fun isWall(id: String) = RoomCatalog.walls.any { it.id == id }
private fun isFloor(id: String) = RoomCatalog.floors.any { it.id == id }

/** 免費的起手家具：床、一盞燈、一株植物、奶油牆和木地板。 */
suspend fun LifaRepository.roomEnsure() = db.withTransaction {
    if (db.roomItemDao().getAll().isEmpty()) {
        val now = TimeUtil.nowIso()
        db.roomItemDao().upsertAll(
            listOf(
                RoomItemEntity("ri_wall", "wl_cream", true, obtainedAt = now, updatedAt = now),
                RoomItemEntity("ri_floor", "fl_wood", true, obtainedAt = now, updatedAt = now),
                RoomItemEntity("ri_bed", "rm_bed", true, 0.30, 0.74, false, 1, now, now),
                RoomItemEntity("ri_lamp", "rm_moonlamp", true, 0.62, 0.66, false, 2, now, now),
                RoomItemEntity("ri_plant", "rm_monstera", true, 0.84, 0.72, false, 3, now, now),
            ),
        )
    }
}

/** 買家具：回傳還差多少鈴錢（0＝買到了，-1＝買不了或已經有這款壁紙地板）。 */
suspend fun LifaRepository.buyRoomItem(defId: String): Int = db.withTransaction {
    val def = RoomCatalog.item(defId)
    val style = RoomCatalog.style(defId)
    if (def == null && style == null) return@withTransaction -1
    if (def?.cat == "節日") return@withTransaction -1
    if (style != null && db.roomItemDao().countOf(defId) > 0) return@withTransaction -1
    val price = RoomCatalog.price(defId)
    val p = loadPlayer()
    if (p.bells < price) return@withTransaction price - p.bells
    storePlayer(p.copy(bells = p.bells - price).bump("roomBought"))
    grantRoomItem(defId)
    if (style != null) useStyleLocked(defId)
    0
}

internal suspend fun LifaRepository.grantRoomItem(defId: String) {
    val now = TimeUtil.nowIso()
    val z = (db.roomItemDao().getAll().maxOfOrNull { it.z } ?: 0) + 1
    val wall = RoomCatalog.item(defId)?.cat == "牆面" || defId == "rm_ac" || defId == "rm_string" || defId == "rm_hanging" || defId == "ev_lantern"
    db.roomItemDao().upsert(RoomItemEntity(TimeUtil.newId("ri"), defId, true, 0.5, if (wall) 0.24 else 0.78, false, z, now, now))
}

private suspend fun LifaRepository.useStyleLocked(defId: String) {
    val all = db.roomItemDao().getAll()
    val same: (String) -> Boolean = if (isWall(defId)) ::isWall else ::isFloor
    db.roomItemDao().upsertAll(all.filter { same(it.defId) }.map { it.copy(placed = it.defId == defId, updatedAt = TimeUtil.nowIso()) })
}

/** 換上已經擁有的壁紙或地板。 */
suspend fun LifaRepository.useRoomStyle(defId: String) = db.withTransaction { useStyleLocked(defId) }

/** 不喜歡就全額退回，沒有折價。 */
suspend fun LifaRepository.returnRoomItem(id: String): Int = db.withTransaction {
    val it0 = db.roomItemDao().getById(id) ?: return@withTransaction 0
    if (isWall(it0.defId) || isFloor(it0.defId) || it0.id in setOf("ri_bed", "ri_lamp", "ri_plant")) return@withTransaction 0
    val price = RoomCatalog.price(it0.defId)
    if (price <= 0) return@withTransaction 0
    val p = loadPlayer()
    storePlayer(p.copy(bells = p.bells + price))
    db.roomItemDao().delete(it0)
    price
}

// ───────────────────────────── 節日活動 ─────────────────────────────

fun PlayerStateEntity.flags(): Set<String> = eventFlags.split(',').filter { it.isNotBlank() }.toSet()

/** 完成一件活動小事；三件都做完就收到限定家具。回傳（獲得、是否全部完成）。 */
suspend fun LifaRepository.doEventTask(key: String, index: Int): Pair<Gain, Boolean>? = db.withTransaction {
    rolloverLocked()
    var p = loadPlayer()
    val flags = p.flags()
    val ev = IslandEvents.running(TimeUtil.today(), p.loginTotal, flags).firstOrNull { it.key == key }?.event ?: return@withTransaction null
    if ("$key:$index" in flags || index !in ev.tasks.indices) return@withTransaction null
    val r = loadRules()
    val g = Gain()
    val nf = flags + "$key:$index"
    p = award(p, r, 60, 0, g, raw = true)
    p = addPassExp(p, r, 6, g)
    p = stamp(p, g).bump("eventTasks")
    val all = ev.tasks.indices.all { "$key:$it" in nf }
    if (all) {
        p = award(p, r, ev.bells, ev.tickets, g, raw = true).bump("eventsDone")
        g.notes += "收到限定家具：${RoomCatalog.nameOf(ev.giftId)}"
        giveSticker("season", g)
    }
    storePlayer(p.copy(eventFlags = (if (all) nf + "$key:done" else nf).joinToString(",")))
    if (all) { roomEnsureLocked(); grantRoomItem(ev.giftId) }
    g to all
}

private suspend fun LifaRepository.roomEnsureLocked() = roomEnsure()
