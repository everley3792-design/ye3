// File: app/src/main/java/app/everley/lifaos/data/repository/RepoOverride.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.OverrideBook
import app.everley.lifaos.data.local.entity.ManifestLogEntity
import app.everley.lifaos.data.local.entity.OverrideMode
import app.everley.lifaos.data.local.entity.RealityOverrideEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.seed.SeedManifest
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** 一格覆寫的來歷：寫過哪幾天、收了幾件證據、做過幾件小事。 */
class OverrideTrack(val days: Set<LocalDate> = emptySet(), val proofs: Int = 0, val acts: Int = 0) {
    val last: LocalDate? get() = days.maxOrNull()
}

/** 現實覆寫的規則：今天是哪一格、下一格是誰。都是純計算，畫面、小工具、首頁用的是同一套。 */
object OverrideMath {
    /** records 裡記著今天挑了哪一格（data：day、id、seen） */
    const val NOW = "ov_now"

    fun tracks(logs: List<ManifestLogEntity>, records: List<RecordEntity> = emptyList()): Map<String, OverrideTrack> {
        val days = logs.filter { it.overrideId.isNotBlank() }.groupBy { it.overrideId }.mapValues { (_, l) -> l.mapNotNull { TimeUtil.nightOf(it.at) }.toSet() }
        val proof = records.filter { it.kind == Rec.EVIDENCE && it.refId.isNotBlank() }.groupingBy { it.refId }.eachCount()
        val acts = records.filter { it.kind == Rec.TODO && it.state == "done" && it.refId.isNotBlank() }.groupingBy { it.refId }.eachCount()
        return (days.keys + proof.keys + acts.keys).associateWith { OverrideTrack(days[it].orEmpty(), proof[it] ?: 0, acts[it] ?: 0) }
    }

    /** 釘選的先、最久沒寫的先；一樣久的話用日期決定，同一天看到的永遠是同一格。 */
    fun line(list: List<RealityOverrideEntity>, tracks: Map<String, OverrideTrack>, day: LocalDate): List<RealityOverrideEntity> =
        list.filter { !it.archived }.sortedWith(
            compareByDescending<RealityOverrideEntity> { it.pinned }.thenBy { tracks[it.id]?.last?.toEpochDay() ?: 0L }.thenBy { (it.id.hashCode() * 31 + day.toEpochDay().toInt() * 7919) and 0x7FFFFFFF },
        )

    fun today(list: List<RealityOverrideEntity>, tracks: Map<String, OverrideTrack>, now: RecordEntity?, day: LocalDate): RealityOverrideEntity? {
        val live = list.filter { !it.archived }
        if (now?.d("day") == day.toString()) live.firstOrNull { it.id == now.d("id") }?.let { return it }
        // 今天已經寫過的那一格就是今天的，不會寫完又跳掉
        live.firstOrNull { tracks[it.id]?.last == day }?.let { return it }
        return line(list, tracks, day).firstOrNull()
    }

    /** 那一格最大的那句話：自己寫的假設語，沒有就用已經實現的故事。 */
    fun headline(o: RealityOverrideEntity): String = o.affirmation.ifBlank { o.story4d }.ifBlank { "「${o.label}」已經是我的現實。" }.trim()

    /** 今天會順手做的小事：自己加的在前面，再來是寫好的；每次看三件。 */
    fun acts(o: RealityOverrideEntity, cell: OverrideBook.Cell?, turn: Int, day: LocalDate): List<OverrideBook.Act> {
        val all = (o.acts + (cell?.acts ?: OverrideBook.COMMON)).distinct()
        if (all.size <= 3) return all.map(OverrideBook::act)
        val at = Math.floorMod(day.toEpochDay().toInt() * 3 + turn * 3, all.size)
        return (all.drop(at) + all.take(at)).take(3).map(OverrideBook::act)
    }
}

suspend fun LifaRepository.overrideTracks(): Map<String, OverrideTrack> = OverrideMath.tracks(db.manifestLogDao().getAll(), db.recordDao().getKind(Rec.EVIDENCE) + db.recordDao().getKind(Rec.TODO))

suspend fun LifaRepository.overrideToday(): RealityOverrideEntity? = OverrideMath.today(db.realityOverrideDao().getAll(), overrideTracks(), db.recordDao().getById(OverrideMath.NOW), TimeUtil.nightDay())

/** 今天就是這一格。 */
suspend fun LifaRepository.overrideChoose(id: String) = db.withTransaction {
    val day = TimeUtil.nightDay().toString()
    val r = db.recordDao().getById(OverrideMath.NOW) ?: RecordEntity(OverrideMath.NOW, "meta")
    val seen = if (r.d("day") == day) r.d("seen").split(',').filter { it.isNotBlank() } else emptyList()
    db.recordDao().upsert(r.with("day" to day, "id" to id, "seen" to (seen - id + id).takeLast(60).joinToString(",")).copy(updatedAt = TimeUtil.nowIso()))
}

/** 換一格：今天還沒看過的先來，看完一輪再從頭。 */
suspend fun LifaRepository.overrideNext() {
    val day = TimeUtil.nightDay()
    val list = db.realityOverrideDao().getAll()
    val tracks = overrideTracks()
    val r = db.recordDao().getById(OverrideMath.NOW)
    val cur = OverrideMath.today(list, tracks, r, day)?.id.orEmpty()
    val seen = (if (r?.d("day") == day.toString()) r.d("seen").split(',').toSet() else emptySet()) + cur
    val line = OverrideMath.line(list, tracks, day).filter { it.id != cur }
    val next = line.firstOrNull { it.id !in seen } ?: line.firstOrNull() ?: return
    if (line.none { it.id !in seen }) db.recordDao().getById(OverrideMath.NOW)?.let { db.recordDao().upsert(it.with("seen" to "")) }
    overrideChoose(next.id)
}

private fun num(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else "%.1f".format(v)

/**
 * 按住三秒，寫進現實。第一次會把數字移到已經實現的位置（接了真資料的不動數字，等它自己追上來）；
 * 同一格一天只留一筆，再按一次也算數，只是不重複給獎勵。回傳（獎勵、這是第幾天）。
 */
suspend fun LifaRepository.overrideWrite(id: String): Pair<Gain, Int> = db.withTransaction {
    val g = Gain()
    val o = db.realityOverrideDao().getById(id) ?: return@withTransaction g to 0
    val now = TimeUtil.nowIso()
    val day = TimeUtil.nightDay()
    val logs = db.manifestLogDao().getAll().filter { it.overrideId == id }
    val same = logs.firstOrNull { TimeUtil.nightOf(it.at) == day }
    val choice = o.mode == OverrideMode.CHOICE
    val from = if (choice) o.choiceCurrent else num(o.current)
    val to = if (choice) o.choiceTarget else num(o.target)
    val moved = o.link.isBlank() && to.isNotBlank() && from != to
    db.realityOverrideDao().upsert(
        (if (!moved) o else if (choice) o.copy(choiceCurrent = o.choiceTarget) else o.copy(current = o.target)).copy(overriddenAt = now, showSide = "4D", updatedAt = now),
    )
    if (same != null) db.manifestLogDao().upsert(same.copy(at = now, updatedAt = now))
    else {
        // 數字沒有變就不寫「100 → 100」，只留那句話
        db.manifestLogDao().upsert(ManifestLogEntity(TimeUtil.newId("mlg"), o.id, o.label, if (moved) from else "", if (moved) to else "", OverrideMath.headline(o), now, now))
        val r = loadRules()
        storePlayer(award(addPassExp(loadPlayer(), r, 8, g), r, 30, 0, g).bump("overrides"))
        skillGain("sk_manifest", 15, "覆寫：${o.label}", g)
    }
    g to (logs.mapNotNull { TimeUtil.nightOf(it.at) } + day).toSet().size
}

/** 只寫一句「我已經＿＿」就開一格；領域從那句話猜，猜不到就放第一個。 */
suspend fun LifaRepository.overrideAdd(text: String, domain: String): RealityOverrideEntity = db.withTransaction {
    val t = text.trim().trimEnd('。', '.', '！', '!')
    val now = TimeUtil.nowIso()
    val doms = db.realityDomainDao().getAll()
    val d = domain.takeIf { x -> doms.any { it.id == x } } ?: doms.firstOrNull()?.id.orEmpty()
    val name = t.removePrefix("我已經").removePrefix("我").removePrefix("已經").trim().take(12).ifBlank { t.take(12) }
    val o = RealityOverrideEntity(TimeUtil.newId("ro"), d, name, current = 0.0, affirmation = "$t。", sortOrder = (db.realityOverrideDao().getAll().minOfOrNull { it.sortOrder } ?: 0) - 1, updatedAt = now)
    db.realityOverrideDao().upsert(o)
    overrideChoose(o.id)
    o
}

// ───────────────────────────── 整理：64 格變成 42 格 ─────────────────────────────

/** 兩套內建內容各寫過一次同一件事，合成一格：你寫過、改過的留著，紀錄跟著搬過去，字換成新的那一句。 */
internal suspend fun LifaRepository.tidyOverrides(book: OverrideBook.Book, web: List<RealityOverrideEntity>): Int {
    var n = 0
    val now = TimeUtil.nowIso()
    // 領域：財富、超自然各有兩個名字，收成一個
    val doms = db.realityDomainDao().getAll()
    mapOf("d_money" to "d_wealth", "d_spirit" to "d_super").forEach { (a, b) ->
        val old = doms.firstOrNull { it.id == a } ?: return@forEach
        if (doms.none { it.id == b }) return@forEach
        db.realityOverrideDao().getAll().filter { it.domainId == a }.forEach { db.realityOverrideDao().upsert(it.copy(domainId = b)) }
        db.realityDomainDao().delete(old); n++
    }
    val seeds = SeedManifest.overrides(now).associateBy { it.id }
    val webs = web.associateBy { it.id }
    fun same(a: String, vararg b: String?) = a.isBlank() || b.any { it != null && it.trim() == a.trim() }
    /** 這一格的字是不是原封不動（沒有自己改過） */
    fun plain(o: RealityOverrideEntity): Boolean { val s = seeds[o.id] ?: webs[o.id] ?: return false; return same(o.label, s.label) && same(o.affirmation, s.affirmation) && same(o.story4d, s.story4d) && same(o.story3d, s.story3d) }
    /** 留下來的不一定是第一格：組合裡寫的 id 要跟著換 */
    val kept = HashMap<String, String>()
    book.cells.forEach { c ->
        val a = db.realityOverrideDao().getById(c.id)
        val b = if (c.web.isBlank()) null else db.realityOverrideDao().getById(c.web)
        // 兩格都在就留一格：自己改過字的優先；都沒改過就留第一格
        val keep = when { a == null -> b; b == null -> a; !plain(b) && plain(a) -> b; else -> a } ?: return@forEach
        val drop = if (a != null && b != null) (if (keep.id == a.id) b else a) else null
        kept[c.id] = keep.id
        val fresh = plain(keep)
        var k = keep.copy(link = keep.link.ifBlank { c.link }, icon = keep.icon.ifBlank { c.icon })
        if (fresh) k = k.copy(affirmation = c.line, story4d = c.scene)
        // 體重不放公斤數，只留那句話
        if (c.id == "ro_weight" && k.unit == "kg") k = k.copy(label = if (fresh) "身體輕盈、有力氣" else k.label, unit = "%", min = 0.0, max = 100.0, step = 1.0, baseline = 0.0, current = if (k.overriddenAt.isBlank()) 40.0 else 100.0, target = 100.0)
        if (drop != null) {
            k = k.copy(overriddenAt = maxOf(k.overriddenAt, drop.overriddenAt), pinned = k.pinned || drop.pinned, voice = k.voice.ifBlank { drop.voice }, anchorDate = k.anchorDate.ifBlank { drop.anchorDate }, acts = (k.acts + drop.acts).distinct())
            db.manifestLogDao().getAll().filter { it.overrideId == drop.id }.forEach { db.manifestLogDao().upsert(it.copy(overrideId = k.id, updatedAt = now)) }
            db.recordDao().getKind(Rec.EVIDENCE).filter { it.refId == drop.id }.forEach { db.recordDao().upsert(it.copy(refId = k.id)) }
            db.realityOverrideDao().delete(drop); n++
        }
        db.realityOverrideDao().upsert(k.copy(updatedAt = now))
    }
    // 技能升級和任務會推進某一格：指到合掉（或從來沒有放進來）的那一格的，改指到留下來的
    val home = HashMap<String, String>()
    book.cells.forEach { c -> kept[c.id]?.let { k -> if (c.id != k) home[c.id] = k; if (c.web.isNotBlank() && c.web != k) home[c.web] = k } }
    db.lifeSkillDao().getAll().forEach { s -> home[s.linkedOverrideId]?.let { db.lifeSkillDao().upsert(s.copy(linkedOverrideId = it)) } }
    db.questDao().getAll().forEach { q -> home[q.linkedOverrideId]?.let { db.questDao().upsert(q.copy(linkedOverrideId = it)) } }
    // 舊紀錄裡「100 → 100」這種沒有變的數字拿掉
    db.manifestLogDao().getAll().filter { it.fromValue.isNotBlank() && it.fromValue == it.toValue }.forEach { db.manifestLogDao().upsert(it.copy(fromValue = "", toValue = "")) }
    if (db.recordDao().getKind(Rec.COMBO).isEmpty()) book.sets.forEachIndexed { i, s ->
        db.recordDao().upsert(RecordEntity(s.id, Rec.COMBO, title = s.name, tag = s.icon, sortOrder = i, at = now, updatedAt = now, data = mapOf("ids" to s.ids.mapNotNull { kept[it] }.joinToString(","))))
    }
    return n
}
