// File: app/src/main/java/app/everley/lifaos/data/local/seed/RainneSetup.kt
package app.everley.lifaos.data.local.seed

import app.everley.lifaos.data.backup.WebData
import app.everley.lifaos.data.local.LifaDatabase
import app.everley.lifaos.data.local.entity.OcEntity
import app.everley.lifaos.data.local.entity.TulpaEntity
import app.everley.lifaos.util.TimeUtil

/**
 * 唯一的 Tulpa 是霖蘅。
 * 舊版內建的範例夥伴（露米、阿栗）改成仙境居民；和他們累積的 Forcing、日記、遠征與親密度都移到霖蘅名下，一筆都不丟。
 * 只動內建 id 且名字沒改過的項目，自己新增或改寫過的都不碰。可以重複執行。
 */
internal object RainneSetup {
    const val NAME = "霖蘅 Rainne"
    private const val NPC = "np_rainne"
    private val OLD_TULPAS = setOf("tp_lumi", "tp_kuri", "tp_01", "tp_02")
    private val OLD_NPCS = setOf("np_lumi", "np_kuri")
    private val OLD_LINES = setOf("th_l2", "th_l3")
    private val OLD_DUO = setOf("dg_01", "dg_02", "dg_03")
    private val RULES = setOf("mr6_1", "mr6_12", "mr6_13", "mr6_21")

    fun isRainne(name: String) = "霖蘅" in name || name.contains("rainne", ignoreCase = true)
    private fun isSample(t: TulpaEntity) = t.id in OLD_TULPAS && ("露米" in t.name || "阿栗" in t.name)

    /** 第一次套用時一律確保霖蘅在；之後（例如匯入舊備份）只有看到舊範例夥伴才動作。回傳霖蘅的居民 id。 */
    suspend fun apply(db: LifaDatabase, pack: WebData, first: Boolean): String {
        val now = TimeUtil.nowIso()
        val tulpas = db.tulpaDao().getAll()
        val olds = tulpas.filter(::isSample)
        val known = db.mailNpcDao().getAll().firstOrNull { isRainne(it.name) }?.id ?: NPC
        if (olds.isEmpty() && !first) return known
        val seed = pack.tulpas.first { isRainne(it.name) }

        // 1) 夥伴：已經有霖蘅就只補空白，沒有才新增；親密度接續原本累積的
        val mine = tulpas.firstOrNull { isRainne(it.name) && !isSample(it) }
        val warm = olds.maxOfOrNull { it.intimacy }
        val target = if (mine == null) seed.copy(intimacy = warm ?: seed.intimacy, updatedAt = now) else mine.copy(
            appearance = mine.appearance.ifBlank { seed.appearance }, personality = mine.personality.ifBlank { seed.personality },
            voice = mine.voice.ifBlank { seed.voice }, likes = mine.likes.ifBlank { seed.likes }, note = mine.note.ifBlank { seed.note },
            intimacy = maxOf(mine.intimacy, warm ?: 0), updatedAt = now,
        )
        db.tulpaDao().upsert(target)
        val gone = olds.map { it.id }.toSet()
        if (gone.isNotEmpty()) {
            db.forcingSessionDao().upsertAll(db.forcingSessionDao().getAll().filter { it.tulpaId in gone }.map { it.copy(tulpaId = target.id, updatedAt = now) })
            db.duoJournalDao().getAll().filter { it.tulpaId in gone }.forEach { d ->
                if (d.id in OLD_DUO) db.duoJournalDao().delete(d) else db.duoJournalDao().upsert(d.copy(tulpaId = target.id, updatedAt = now))
            }
            db.expeditionRunDao().upsertAll(db.expeditionRunDao().getAll().filter { it.unitType == "tulpa" && it.unitId in gone }.map { it.copy(unitId = target.id, unitName = target.name, updatedAt = now) })
            olds.forEach { db.tulpaDao().delete(it) }
        }

        // 2) 信箱：露米、阿栗成為仙境居民；霖蘅有自己的信與台詞
        val npcs = db.mailNpcDao().getAll()
        val seedNpc = pack.npcs.first { it.id == NPC }
        val oldNpcs = npcs.filter { it.id in OLD_NPCS && it.kind == "tulpa" }
        val npcId = npcs.firstOrNull { isRainne(it.name) }?.id ?: NPC
        if (npcs.none { it.id == npcId }) {
            db.mailNpcDao().upsert(seedNpc.copy(tulpaId = target.id, affinity = maxOf(seedNpc.affinity, oldNpcs.maxOfOrNull { it.affinity } ?: 0), updatedAt = now))
        }
        db.mailNpcDao().upsertAll(oldNpcs.map { it.copy(kind = "wonder", tulpaId = "", autoLetters = false, updatedAt = now) })
        if (oldNpcs.isNotEmpty()) {
            val lines = pack.theater.associateBy { it.id }
            db.theaterLineDao().upsertAll(db.theaterLineDao().getAll().filter { it.id in OLD_LINES && it.npcId == "np_lumi" }.mapNotNull { l -> lines[l.id]?.copy(updatedAt = now) })
            // 還沒寄出的里程碑信改由霖蘅來寄；寄過的保持原樣
            val rules = pack.mailRules.associateBy { it.id }
            db.mailRuleDao().upsertAll(db.mailRuleDao().getAll().filter { it.id in RULES && it.npcId == "np_lumi" && it.sentAt.isBlank() }
                .mapNotNull { r -> rules[r.id]?.copy(npcId = npcId, sentAt = "", gte = r.gte, updatedAt = now) })
        }

        // 3) 其他提到她們的地方
        db.wonderlandCardDao().getAll().filter { "露米總在窗邊泡茶" in it.description }.forEach { db.wonderlandCardDao().upsert(it.copy(description = it.description.replace("露米總在窗邊泡茶", "霖蘅總在窗邊泡烏龍茶"), updatedAt = now)) }
        db.shiftScriptDao().getAll().filter { "Lumi 的聲音" in it.anchors }.forEach { s -> db.shiftScriptDao().upsert(s.copy(anchors = s.anchors.map { if (it == "Lumi 的聲音") "霖蘅的聲音" else it }, updatedAt = now)) }
        pack.bounties.firstOrNull { it.id == "gb6_5" }?.let { nb ->
            db.bountyDao().getById("gb6_5")?.takeIf { it.title == "幫露米畫一張生日卡" && it.stage == nb.stage }?.let { b -> db.bountyDao().upsert(b.copy(title = nb.title, client = nb.client, note = nb.note, updatedAt = now)) }
        }
        mergeOc(db, target, now)
        return npcId
    }

    /** 「Rainne」和「霖蘅」是同一位：內建的兩張空白角色卡合成一張，轉盤上也只留一個。 */
    private suspend fun mergeOc(db: LifaDatabase, t: TulpaEntity, now: String) {
        fun blank(o: OcEntity) = o.speciesId.isBlank() && o.personality.isBlank() && o.appearance.isBlank() && o.note.isBlank() && o.imageUri.isBlank() && o.palette.isEmpty()
        db.ocDao().getById("oc_rainne")?.takeIf { it.name == NAME && blank(it) }?.let { db.ocDao().upsert(it.copy(appearance = t.appearance, personality = t.personality, updatedAt = now)) }
        val a = db.ocDao().getById("oc_rainne")?.takeIf { it.name == "Rainne" }
        val b = db.ocDao().getById("oc_linheng")?.takeIf { it.name == "霖蘅" }
        if (a != null && b != null && (blank(a) || blank(b))) {
            val keep = if (blank(a) && !blank(b)) b else a
            val drop = if (keep.id == a.id) b else a
            db.ocDao().upsert(keep.copy(name = NAME, fav = a.fav || b.fav, appearance = keep.appearance.ifBlank { t.appearance }, personality = keep.personality.ifBlank { t.personality }, updatedAt = now))
            db.ocDao().delete(drop)
        }
        db.wheelDao().getAll().filter { "Rainne" in it.items && "霖蘅" in it.items }.forEach { w ->
            db.wheelDao().upsert(w.copy(items = w.items.filter { it != "霖蘅" }.map { if (it == "Rainne") NAME else it }, updatedAt = now))
        }
    }
}
