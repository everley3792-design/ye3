// File: app/src/main/java/app/everley/lifaos/data/repository/RepoGame.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.IslandEvents
import app.everley.lifaos.data.content.PetPostcards
import app.everley.lifaos.data.content.SchoolMat
import app.everley.lifaos.data.content.StickerBook
import app.everley.lifaos.data.content.TinySteps
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.util.TimeUtil

/*
 * 12 版的連動：貼紙、五本手札、學堂重建、共鬥、窗邊、休息之路、補玩活動。
 * 生活裡做的事，都會在至少兩個地方看得到結果；全部只加不減。
 */

const val SCHOOL_BAG = "school_bag"
const val ROOM_META = "room_meta"

// ───────────────────────────── 貼紙 ─────────────────────────────

/** 給一張貼紙。what 是貼紙編號，或一整套的名字（沒有的優先）。daily = true 時同一套一天最多一張。 */
internal suspend fun LifaRepository.giveSticker(what: String, g: Gain?, daily: Boolean = false): String? {
    val now = TimeUtil.nowIso()
    val have = db.recordDao().getKind(Rec.STICKER).associateBy { it.refId }
    val set = StickerBook.setOf(what)
    if (daily && set != null && have.values.any { it.tag == set.id && TimeUtil.dateOf(it.until) == TimeUtil.today() }) return null
    val def = if (set == null) StickerBook.def(what) else {
        val all = StickerBook.ofSet(set.id)
        val fresh = all.filter { it.id !in have }
        (fresh.ifEmpty { if (set.id == "lucky") StickerBook.extra.filter { it.id !in have }.ifEmpty { all } else all }).randomOrNull(random)
    } ?: return null
    val old = have[def.id]
    db.recordDao().upsert(RecordEntity("stk_${def.id}", Rec.STICKER, title = def.word, refId = def.id, tag = def.set, num = (old?.num ?: 0.0) + 1, at = old?.at ?: now, until = now, updatedAt = now))
    g?.stickers?.add(def.id)
    return def.id
}

// ───────────────────────────── 五本手札 ─────────────────────────────

/** 看見了。第一次收進手札會有貼紙和霖蘅的一行字；之後每次都記一筆次數。 */
suspend fun LifaRepository.seeDex(id: String, how: String, note: String = "", photo: String = ""): Gain? = db.withTransaction {
    val r0 = db.recordDao().getById(id) ?: return@withTransaction null
    val now = TimeUtil.nowIso()
    val first = r0.state != "seen"
    var r = r0.copy(state = "seen", num = r0.num + 1, at = if (first) now else r0.at, until = now, images = if (photo.isBlank()) r0.images else listOf(photo) + r0.images, updatedAt = now)
    if (how.isNotBlank()) r = r.with("how" to how)
    if (note.isNotBlank()) r = r.with("note" to note)
    db.recordDao().upsert(r)
    val g = Gain()
    if (first) {
        storePlayer(award(loadPlayer(), loadRules(), 40, 0, g, raw = true))
        val art = r.d("art")
        if (art.isNotBlank()) giveSticker("dex:$art", g)
        skillGain(if (r.refId == "bird" || r.refId == "feather") "sk_beast" else "sk_heal", 8, "手札：${r.title}", g)
        val book = db.recordDao().getKind(Rec.DEX).filter { it.refId == r.refId && it.d("mine") != "1" }
        if (book.isNotEmpty() && book.all { it.state == "seen" } && r.d("mine") != "1") {
            storePlayer(addSeals(loadPlayer(), loadRules(), 2, g, raw = true))
            g.notes += "這一本都收齊了"
        }
    } else storePlayer(award(loadPlayer(), loadRules(), 10, 0, g, raw = true))
    g
}

// ───────────────────────────── 學堂 ─────────────────────────────

/** 生活小事變成材料。 */
internal suspend fun LifaRepository.schoolGain(tag: String, qty: Int, g: Gain?) {
    val m = SchoolMat.ofTag(tag)
    val r = db.recordDao().getById(SCHOOL_BAG) ?: RecordEntity(SCHOOL_BAG, Rec.SCHOOL, tag = "bag")
    db.recordDao().upsert(r.with(m to ((r.d(m).toIntOrNull() ?: 0) + qty).toString()).copy(updatedAt = TimeUtil.nowIso()))
    g?.notes?.add("學堂收到${SchoolMat.get(m)?.name} ×$qty")
}

class SchoolWork(val placed: Int, val built: Boolean, val all: Boolean, val gain: Gain)

/** 把手上的材料放上去。放滿就修好一間；多的材料留著。 */
suspend fun LifaRepository.schoolBuild(id: String): SchoolWork? = db.withTransaction {
    val room = db.recordDao().getById(id) ?: return@withTransaction null
    if (room.state == "built") return@withTransaction null
    var bag = db.recordDao().getById(SCHOOL_BAG) ?: return@withTransaction SchoolWork(0, false, false, Gain())
    val need = SchoolMat.parse(room.d("need"))
    val put = SchoolMat.parse(room.d("put")).toMutableMap()
    var placed = 0
    need.forEach { (m, n) ->
        val have = bag.d(m).toIntOrNull() ?: 0
        val use = minOf(have, (n - (put[m] ?: 0)).coerceAtLeast(0))
        if (use > 0) { put[m] = (put[m] ?: 0) + use; bag = bag.with(m to (have - use).toString()); placed += use }
    }
    val now = TimeUtil.nowIso()
    val done = need.isNotEmpty() && need.all { (m, n) -> (put[m] ?: 0) >= n }
    db.recordDao().upsert(bag.copy(updatedAt = now))
    db.recordDao().upsert(room.with("put" to SchoolMat.text(put)).copy(state = if (done) "built" else room.state, at = if (done) now else room.at, updatedAt = now))
    val g = Gain()
    var all = false
    if (done) {
        var p = award(loadPlayer(), loadRules(), 200, 0, g, raw = true)
        p = addSeals(p, loadRules(), 1, g, raw = true)
        storePlayer(p)
        giveSticker("school", g)
        all = db.recordDao().getKind(Rec.SCHOOL).filter { it.tag == "room" }.all { it.state == "built" }
        if (all) { unlockTitle("學堂的客座老師", "suffix", g); storePlayer(award(loadPlayer(), loadRules(), 500, 3, g, raw = true)) }
    }
    SchoolWork(placed, done, all, g)
}

// ───────────────────────────── 共鬥 ─────────────────────────────

data class AllyState(val tiny: String, val tinyDone: Boolean, val rainneUsed: Boolean, val arloUsed: Boolean, val times: Int)

fun allyOf(r: RecordEntity?): AllyState {
    val t = TimeUtil.todayKey()
    return AllyState(if (r?.d("tinyDay") == t) r.d("tiny") else "", r?.d("tinyDone") == t, r?.d("tinyDay") == t, r?.d("guardDay") == t, r?.num?.toInt() ?: 0)
}

private suspend fun LifaRepository.allyRec(bossId: String) = db.recordDao().getById("ally_$bossId") ?: RecordEntity("ally_$bossId", Rec.ALLY, refId = bossId)

/** 霖蘅「折一小角」：把下一步折成一分鐘以內的大小。一天一次，再點會換一種折法。 */
suspend fun LifaRepository.allyFold(bossId: String): String? = db.withTransaction {
    val b = db.bossDao().getById(bossId) ?: return@withTransaction null
    val r = allyRec(bossId)
    val first = r.d("tinyDay") != TimeUtil.todayKey()
    val pool = b.steps.firstOrNull { !it.done }?.takeIf { b.unit == BossUnit.STEPS }?.let { TinySteps.step(it.text) } ?: TinySteps.minutes
    val t = pool.filter { it != r.d("tiny") }.randomOrNull(random) ?: pool.first()
    db.recordDao().upsert(r.with("tiny" to t, "tinyDay" to TimeUtil.todayKey(), "tinyDone" to if (first) "" else r.d("tinyDone")).copy(num = r.num + if (first) 1 else 0, updatedAt = TimeUtil.nowIso()))
    if (first) storePlayer(loadPlayer().bump("allyHelps"))
    t
}

/** 小角做完了：分鐘型的 Boss 受到 5 點傷害，步驟型的記一次「已經開始」。 */
suspend fun LifaRepository.allyFoldDone(bossId: String): Pair<Gain, HitResult?>? = db.withTransaction {
    val r = allyRec(bossId)
    val today = TimeUtil.todayKey()
    if (r.d("tinyDay") != today || r.d("tinyDone") == today) return@withTransaction null
    val b = db.bossDao().getById(bossId) ?: return@withTransaction null
    db.recordDao().upsert(r.with("tinyDone" to today).copy(updatedAt = TimeUtil.nowIso()))
    val g = Gain()
    val rules = loadRules()
    var p = stamp(award(loadPlayer(), rules, 40, 0, g, raw = true), g)
    var hit: HitResult? = null
    if (b.unit == BossUnit.MINUTES && b.status == "active") {
        if (p.targetBossId != b.id) p = p.copy(targetBossId = b.id)
        val res = bossHitLocked(p, rules, 5, "霖蘅折小的第一步", g); p = res.first; hit = res.second
    } else g.notes += "已經開始了，這一下算數"
    storePlayer(p)
    g to hit
}

/** 艾洛「換我站前面」：把最短的一步排到最前面，再守一晚：下一次專注傷害 +50%。一天一次。 */
suspend fun LifaRepository.allyGuard(bossId: String): String? = db.withTransaction {
    val b = db.bossDao().getById(bossId) ?: return@withTransaction null
    val r = allyRec(bossId)
    if (r.d("guardDay") == TimeUtil.todayKey()) return@withTransaction null
    db.recordDao().upsert(r.with("guardDay" to TimeUtil.todayKey()).copy(num = r.num + 1, updatedAt = TimeUtil.nowIso()))
    storePlayer(loadPlayer().bump("allyHelps"))
    if (b.unit == BossUnit.STEPS) {
        val (done, todo) = b.steps.partition { it.done }
        val short = todo.minByOrNull { it.text.length } ?: return@withTransaction null
        db.bossDao().upsert(b.copy(steps = done + short + (todo - short), updatedAt = TimeUtil.nowIso()))
        "先做「${short.text}」，這個最短。其他的我看著，它們跑不掉。"
    } else {
        db.buffDao().upsert(BuffEntity(TimeUtil.newId("bf"), "it_mint", "focusDmg", 50.0, "", 1, TimeUtil.nowIso(), TimeUtil.nowIso()))
        "今晚我站前面，你去睡。下次你坐下來的時候，牠會少一半力氣。"
    }
}

// ───────────────────────────── 休息之路、毛孩明信片 ─────────────────────────────

/** 休息也會前進。每七格送一枚印章。 */
internal suspend fun LifaRepository.restStep(g: Gain) {
    var p = loadPlayer().bump("restSteps")
    if ((p.stats["restSteps"] ?: 0) % 7 == 0) { p = addSeals(p, loadRules(), 1, g, raw = true); g.notes += "休息之路走完七格" }
    storePlayer(p)
    giveSticker("rest", g)
}

/** 照顧毛孩之後，隔幾天會收到一張牠的明信片。 */
internal suspend fun LifaRepository.petPostcard(pet: PetEntity, act: String, g: Gain) {
    val last = db.recordDao().getById("petmail") ?: RecordEntity("petmail", "meta")
    val d = TimeUtil.parse(last.at)?.toLocalDate()
    if (d != null && d.isAfter(TimeUtil.today().minusDays(3))) return
    val pool = when (act) { "water" -> PetPostcards.water; "feed" -> PetPostcards.feed; else -> PetPostcards.any } + PetPostcards.any
    val text = pool.filter { it != last.body }.random(random)
    val now = TimeUtil.nowIso()
    val npc = db.mailNpcDao().getAll().firstOrNull { it.kind == "pets" }
    db.mailLetterDao().upsert(MailLetterEntity(TimeUtil.newId("ml"), npc?.id.orEmpty(), pet.name, "postcard", "${pet.name}寄來的明信片", text, now, false, "", now))
    db.recordDao().upsert(last.copy(at = now, body = text, updatedAt = now))
    g.notes += "${pet.name}寄了一張明信片"
}

// ───────────────────────────── 小屋的窗 ─────────────────────────────

suspend fun LifaRepository.roomSet(vararg kv: Pair<String, String>) {
    val r = db.recordDao().getById(ROOM_META) ?: RecordEntity(ROOM_META, "meta")
    db.recordDao().upsert(r.with(*kv).copy(updatedAt = TimeUtil.nowIso()))
}

/** 把一張貼紙貼到牆上。 */
suspend fun LifaRepository.stickRoom(stickerId: String) = db.withTransaction {
    val now = TimeUtil.nowIso()
    val z = (db.roomItemDao().getAll().maxOfOrNull { it.z } ?: 0) + 1
    db.roomItemDao().upsert(RoomItemEntity(TimeUtil.newId("ri"), "stk:$stickerId", true, 0.3 + random.nextDouble() * 0.4, 0.3, false, z, now, now))
}

// ───────────────────────────── 紀念屋 ─────────────────────────────

/** 錯過的活動，隨時可以補玩一次。 */
suspend fun LifaRepository.replayEvent(id: String): Boolean = db.withTransaction {
    val p = loadPlayer()
    val f = p.flags()
    if ("play:$id" in f || "$id-replay:done" in f || IslandEvents.all.none { it.id == id }) return@withTransaction false
    storePlayer(p.copy(eventFlags = (f + "play:$id").joinToString(",")))
    true
}

// ───────────────────────────── 舊資料跟上 12 版 ─────────────────────────────

/** 只在套用第 2 份內容時跑一次：小確幸機每天免費一次、已經做過的事補進新的統計。 */
internal suspend fun LifaRepository.upgradeTo12() = db.withTransaction {
    db.gachaMachineDao().getById("small_joys")?.takeIf { it.freeDaily == 0 }?.let { db.gachaMachineDao().upsert(it.copy(freeDaily = 1, updatedAt = TimeUtil.nowIso())) }
    val rest = db.recordDao().getKind(Rec.DAYDONE).size
    val p = loadPlayer()
    if (rest > 0 && (p.stats["restSteps"] ?: 0) == 0) storePlayer(p.copy(stats = p.stats + ("restSteps" to rest)))
}
