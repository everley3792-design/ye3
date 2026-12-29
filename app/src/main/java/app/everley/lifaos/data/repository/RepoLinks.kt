// File: app/src/main/java/app/everley/lifaos/data/repository/RepoLinks.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.BagEntity
import app.everley.lifaos.data.local.entity.BossUnit
import app.everley.lifaos.data.local.entity.BuffEntity
import app.everley.lifaos.data.local.entity.FateEntity
import app.everley.lifaos.data.local.entity.GachaPrizeEntity
import app.everley.lifaos.data.local.entity.GameRulesEntity
import app.everley.lifaos.data.local.entity.ItemDefEntity
import app.everley.lifaos.data.local.entity.LifeSkillEntity
import app.everley.lifaos.data.local.entity.PetCareLogEntity
import app.everley.lifaos.data.local.entity.PlayerStateEntity
import app.everley.lifaos.data.local.entity.QuestEntity
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.local.entity.RunState
import app.everley.lifaos.data.local.entity.ShiftScriptEntity
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.util.TimeUtil
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * v6 連動引擎（和網頁版同一套規則）：
 * 任務標籤 → 多技能；技能被動 → 真的改變其他系統；任務門檻與主線鏈；今日共鳴；依標籤掉素材；
 * 道具與增益；毛孩照護打卡；每週獎勵額度（超過就等到下週一）。全部零懲罰：門檻只會打開，不會關上。
 */
object LinkRules {
    const val TAG_DROP = 20.0
    const val RESONANCE_EXP = 50.0
    const val RESONANCE_BELLS = 20.0
    const val SECONDARY_RATE = 0.4
    const val PET_BELLS = 15
    const val WEAK_MULT = 0.6
}

data class LifaTag(val id: String, val name: String, val icon: String, val colorHex: String)

object LifaTags {
    val all: List<LifaTag> = listOf(
        LifaTag("art", "畫畫", "brush", "#F7A27C"), LifaTag("commission", "接案", "wallet", "#C48D3F"), LifaTag("write", "文字", "feather", "#E59BB5"),
        LifaTag("english", "英文", "book", "#5EB9E8"), LifaTag("study", "學習", "bulb", "#62A8E0"), LifaTag("manifest", "顯化", "wand", "#A58BE8"),
        LifaTag("shift", "穿梭", "swirl", "#6FA3E8"), LifaTag("tarot", "塔羅", "cards", "#7F8CE0"), LifaTag("crystal", "水晶月相", "gem", "#B39CE6"),
        LifaTag("care", "自我照顧", "drop", "#4FCBD0"), LifaTag("body", "身體", "leaf", "#6CC95A"), LifaTag("mind", "心情", "heart", "#F48C7F"),
        LifaTag("dream", "睡眠夢境", "moon", "#7F8CE0"), LifaTag("money", "金錢", "bells", "#E3B52E"), LifaTag("pets", "毛孩", "paw", "#77C35B"),
        LifaTag("home", "家園", "home", "#D9A55A"), LifaTag("social", "社交邊界", "chat", "#F2A3BE"),
    )
    private val byId = all.associateBy { it.id }
    fun get(id: String): LifaTag? = byId[id]
    fun name(id: String): String = byId[id]?.name ?: id

    val CATEGORY: Map<String, List<String>> = mapOf(
        "自我照顧" to listOf("care"), "毛孩" to listOf("pets"), "畫畫" to listOf("art"), "創作" to listOf("art", "write"), "環境" to listOf("home"),
        "身心" to listOf("mind", "care"), "學習" to listOf("study", "english"), "閱讀" to listOf("study"), "英文" to listOf("english"), "顯化" to listOf("manifest"),
        "財務" to listOf("money"), "接案" to listOf("commission", "art"), "社交" to listOf("social"), "身體" to listOf("body"), "睡眠" to listOf("dream"),
        "塔羅" to listOf("tarot"), "水晶" to listOf("crystal"), "穿梭" to listOf("shift"), "寫作" to listOf("write"), "家園" to listOf("home"), "心情" to listOf("mind"),
    )
    val KEYWORDS: List<Pair<Regex, String>> = listOf(
        Regex("畫|繪|線稿|上色|速寫|草稿|插畫") to "art", Regex("委託|接案|報價|交稿|排單") to "commission", Regex("英文|單字|english", RegexOption.IGNORE_CASE) to "english",
        Regex("讀|書|課|學") to "study", Regex("毛孩|貓|狗|兔|飼料|墊料|Momo|Lingo") to "pets", Regex("桌|房間|整理|洗碗|衣服|垃圾|打掃|收納") to "home",
        Regex("伸展|散步|走路|吃|喝水|運動|瑜珈|曬太陽") to "body", Regex("洗|漱口|擦臉|保濕|刷牙") to "care", Regex("存|記帳|錢|預算") to "money",
        Regex("顯化|覆寫|肯定|許願|感謝|SATS|假設") to "manifest", Regex("shift|穿梭|DR|念力|tulpa", RegexOption.IGNORE_CASE) to "shift", Regex("塔羅|牌陣|抽牌") to "tarot",
        Regex("水晶|月相|新月|滿月") to "crystal", Regex("寫|日記|故事|設定集") to "write", Regex("訊息|朋友|家人|說一句|拒絕") to "social",
        Regex("夢|睡前|入睡|睡覺") to "dream", Regex("呼吸|心情|情緒|冥想") to "mind",
    )
    /** 每種標籤掉的素材 */
    val DROP: Map<String, String> = mapOf(
        "art" to "fr_ink", "commission" to "fr_coin", "money" to "fr_coin", "english" to "fr_page", "study" to "fr_page", "write" to "fr_page",
        "pets" to "fr_moss", "home" to "fr_moss", "body" to "fr_mint", "care" to "fr_mint", "mind" to "fr_mint", "manifest" to "fr_stardust",
        "tarot" to "fr_moon", "crystal" to "fr_moon", "dream" to "fr_shell", "shift" to "fr_shell", "social" to "fr_thread",
    )
    val TIER_DROP_QTY = mapOf(QuestTier.LOW to 1, QuestTier.DAILY to 1, QuestTier.WEEKLY to 2, QuestTier.MAIN to 3, QuestTier.MONTHLY to 2, QuestTier.SEASONAL to 3, QuestTier.YEARLY to 5)
    /** 22 張大阿爾克那的共鳴類別（0 愚者 … 21 世界） */
    val MAJOR: List<String> = listOf("shift", "manifest", "tarot", "care", "home", "study", "social", "commission", "body", "write", "money",
        "money", "dream", "home", "body", "mind", "shift", "manifest", "dream", "art", "write", "crystal")
}

data class SkillPlan(val tags: List<String>, val prim: String, val sec: List<String>)

object Links {
    fun questTags(q: QuestEntity, skills: List<LifeSkillEntity>): List<String> {
        if (q.tags.isNotEmpty()) return q.tags.filter { LifaTags.get(it) != null }
        val s = LinkedHashSet<String>(LifaTags.CATEGORY[q.category].orEmpty())
        LifaTags.KEYWORDS.forEach { (re, tag) -> if (s.size < 3 && re.containsMatchIn(q.title)) s += tag }
        if (s.isEmpty() && q.skillId.isNotBlank()) skills.firstOrNull { it.id == q.skillId }?.tags?.firstOrNull()?.let { s += it }
        return s.take(3)
    }

    fun skillPlan(q: QuestEntity, skills: List<LifeSkillEntity>): SkillPlan {
        val tags = questTags(q, skills)
        var prim = if (q.skillId.isNotBlank() && skills.any { it.id == q.skillId }) q.skillId else
            tags.firstNotNullOfOrNull { t -> skills.firstOrNull { t in it.tags }?.id } ?: ""
        if (prim.isBlank()) {
            val text = q.title + " " + q.category + " " + q.note
            prim = skills.firstOrNull { s -> s.keywords.any { k -> k.isNotBlank() && text.contains(k, ignoreCase = true) } }?.id ?: ""
        }
        val sec = tags.flatMap { t -> skills.filter { t in it.tags }.map { it.id } }.distinct().filter { it != prim }.take(2)
        return SkillPlan(tags, prim, sec)
    }

    /** 被動加總；tags 不為空時，只算「不限標籤」或標籤符合的被動。 */
    fun perkSum(skills: List<LifeSkillEntity>, fx: String, tags: List<String>? = null): Double =
        skills.sumOf { s -> s.perks.filter { p -> p.fx == fx && s.level >= p.lv && (tags == null || p.tag.isBlank() || p.tag in tags) }.sumOf { it.v } }

    fun fateOk(f: FateEntity, skills: List<LifeSkillEntity>, energy: EnergyMode): Boolean {
        if (!f.enabled) return false
        if (f.season.isNotBlank() && f.season != TimeUtil.seasonOf().id) return false
        if (f.energy.isNotEmpty() && energy.name.lowercase() !in f.energy) return false
        return skillGateOk(f.needSkill, skills)
    }

    fun skillGateOk(need: String, skills: List<LifeSkillEntity>): Boolean {
        if (need.isBlank()) return true
        val (id, lv) = need.split(':').let { it[0] to (it.getOrNull(1)?.toIntOrNull() ?: 1) }
        val s = skills.firstOrNull { it.id == id } ?: return true
        return s.level >= lv
    }

    fun skillGateText(need: String, skills: List<LifeSkillEntity>): String {
        val (id, lv) = need.split(':').let { it[0] to (it.getOrNull(1)?.toIntOrNull() ?: 1) }
        val s = skills.firstOrNull { it.id == id } ?: return ""
        return "${s.name} Lv.$lv"
    }
}

fun PlayerStateEntity.resonanceToday(): String? = if (resonanceDay == TimeUtil.todayKey() && LifaTags.get(resonanceTag) != null) resonanceTag else null

/** 統計值：印章、任務門檻、自動進度共用。 */
internal class StatReader(private val repo: LifaRepository, private val p: PlayerStateEntity) {
    private val memo = HashMap<String, Int>()
    suspend fun get(key: String): Int = memo[key] ?: compute(key).also { memo[key] = it }
    private suspend fun compute(key: String): Int {
        val db = repo.db
        return when (key) {
            "lowDone" -> p.stats["done_low"] ?: 0
            "loginDays" -> p.loginTotal
            "petCares" -> db.petCareLogDao().count()
            "petCareDays" -> db.petCareLogDao().dayCount()
            "practiceLogs" -> db.shiftLogDao().getAll().size + db.tkLogDao().getAll().size
            "txCount" -> db.transactionDao().getAll().size
            "affCount" -> db.affirmationDao().getAll().size
            "crafted" -> p.stats["crafted"] ?: db.craftRecipeDao().getAll().sumOf { it.crafted }
            "tarotDexAll" -> db.tarotReadingDao().getAll().map { it.cardId }.distinct().size
            "tarotDex" -> db.tarotCardDao().getAll().filter { !it.minor }.map { it.id }.toSet().let { majors -> db.tarotReadingDao().getAll().map { it.cardId }.distinct().count { it in majors } }
            "affReceived" -> maxOf(p.stats["affReceived"] ?: 0, p.stats["affirmationsReceived"] ?: 0)
            "assets", "savingsTWD" -> GameMath.ledger(db.accountDao().getAll(), db.transactionDao().getAll()).total.toInt()
            "bossKinds" -> db.bossDao().getAll().count { it.defeatCount > 0 }
            "careDone" -> db.selfCareLogDao().getAll().size
            "lv1Done" -> db.selfCareLogDao().getAll().count { it.level <= 1 }
            "commissionsDelivered" -> maxOf(p.stats["commissionsDelivered"] ?: 0, p.stats["bountiesSealed"] ?: 0)
            "crystalsOwned" -> db.crystalDao().getAll().size
            "diaryCount" -> db.journalDao().getAll().count { it.text.isNotBlank() }
            "moodCount", "moodLogs" -> db.journalDao().getAll().size
            "forcingMin" -> db.forcingSessionDao().getAll().sumOf { it.minutes }
            "tulpaSessions" -> db.forcingSessionDao().getAll().size
            "gachaUnique" -> db.gachaPullDao().getAll().map { it.prizeId }.distinct().size
            "itemsGot" -> maxOf(p.stats["itemsGot"] ?: 0, db.bagDao().getAll().sumOf { it.count })
            "lettersGot" -> db.mailLetterDao().getAll().size
            "npcMaxAff" -> db.mailNpcDao().getAll().maxOfOrNull { it.affinity } ?: 0
            "ocCount", "ocIdeas" -> db.ocIdeaDao().getAll().size
            "passLevel" -> GameMath.passLevel(p.passExp, repo.loadRules().expPerLevel, db.passLevelDao().getAll().maxOfOrNull { it.lv } ?: 30)
            "placesVisited" -> db.expeditionRunDao().getAll().filter { it.state == RunState.CLAIMED }.map { it.locationId }.distinct().size
            "pomodoros" -> db.focusLogDao().getAll().count { it.source == "pomodoro" }
            "starters" -> db.focusLogDao().getAll().count { it.source == "starter" }
            "recipesTried" -> db.craftRecipeDao().getAll().count { it.crafted > 0 }
            "shiftLogs" -> db.shiftLogDao().getAll().size
            "tkLogs" -> db.tkLogDao().getAll().size
            // 「累計升級幾次」不把一開始的 Lv.1 算進去；「等級加總」才是全部加起來
            "skillLevels" -> db.lifeSkillDao().getAll().sumOf { (it.level - 1).coerceAtLeast(0) }
            "skillTotal" -> db.lifeSkillDao().getAll().sumOf { it.level }
            "skillMax" -> db.lifeSkillDao().getAll().maxOfOrNull { it.level } ?: 0
            "titlesUnlocked" -> db.titlePartDao().getAll().count { !it.locked && it.kind != "subjob" }
            "questsDone" -> maxOf(p.stats["questsDone"] ?: 0, db.questDao().getAll().sumOf { maxOf(it.doneCount, if (it.status == QuestStatus.DONE) 1 else 0) })
            // 17.1：學院、語言、閱讀、出門、工作室
            "lessonsDone" -> db.recordDao().getKind(Ac.LESSON).count { it.state == "done" }
            "classDays" -> db.recordDao().getKind(Ac.ATTEND).filter { it.state == "done" }.map { it.at.take(10) }.distinct().size
            "classFull" -> db.recordDao().getKind(Ac.ATTEND).filter { it.state == "done" }.groupBy { it.at.take(10) }.count { it.value.size >= 4 }
            "examsTaken" -> db.recordDao().getKind(Ac.EXAM).size
            "worksIn" -> db.recordDao().getKind(Ac.WORK).size
            "examBosses" -> db.bossDao().getAll().count { it.id.startsWith("boss_exam_") && it.defeatCount > 0 }
            "wordsKnown" -> repo.knownWords()
            "chaptersRead" -> db.recordDao().getKind("bk_ch").count { it.state == "done" }
            "booksDone" -> db.bookDao().getAll().count { it.status == "done" }
            "tripsOut" -> db.recordDao().getKind("trip").size
            "designsSold" -> db.recordDao().getKind(app.everley.lifaos.data.local.entity.Rec.DESIGN).count { it.state == "賣出" }
            "designsMade" -> db.recordDao().getKind(app.everley.lifaos.data.local.entity.Rec.DESIGN).count { it.state in setOf("上架", "保留", "賣出") }
            "launchesDone" -> db.recordDao().getKind(St.LAUNCH).count { it.state == "over" }
            "workDays" -> db.recordDao().getKind(St.DAY).count { it.num >= 60 }
            "stickersGot" -> db.recordDao().getKind(app.everley.lifaos.data.local.entity.Rec.STICKER).size
            "dexSeen" -> db.recordDao().getKind(app.everley.lifaos.data.local.entity.Rec.DEX).count { it.state == "seen" }
            "schoolRooms" -> db.recordDao().getKind(app.everley.lifaos.data.local.entity.Rec.SCHOOL).count { it.tag == "room" && it.state == "built" }
            "stampsGot" -> db.achievementDao().getAll().count { it.unlockedAt.isNotBlank() }
            "petCards" -> db.recordDao().getKind(app.everley.lifaos.data.local.entity.Rec.PETREC).count { it.tag == "card" }
            "dexOwn" -> db.recordDao().getKind(app.everley.lifaos.data.local.entity.Rec.DEX).count { it.d("mine") == "1" }
            "mushKinds" -> db.recordDao().getKind(KitRec.LAMP).flatMap { it.d("kinds").split(',') }.filter { it.isNotBlank() }.distinct().size
            "sameDigits" -> if (p.bells >= 111 && p.bells.toString().toSet().size == 1) 1 else 0
            else -> p.stats[key] ?: 0
        }
    }
}

/** 任務還鎖著的原因；null 代表已經打開。 */
internal suspend fun LifaRepository.questLockReason(q: QuestEntity, all: List<QuestEntity>, skills: List<LifeSkillEntity>, stats: StatReader): String? {
    if (q.needSkill.isNotBlank() && !Links.skillGateOk(q.needSkill, skills)) {
        val (id, lv) = q.needSkill.split(':').let { it[0] to (it.getOrNull(1)?.toIntOrNull() ?: 1) }
        val s = skills.first { it.id == id }
        return "${s.name} Lv.$lv 解鎖（現在 Lv.${s.level}）"
    }
    if (q.afterId.isNotBlank()) {
        val pre = all.firstOrNull { it.id == q.afterId }
        if (pre != null && pre.doneCount == 0 && pre.status != QuestStatus.DONE) return "先完成「${pre.title}」"
    }
    if (q.revealStat.isNotBlank() && stats.get(q.revealStat) < q.revealGte) return q.revealHint.ifBlank { "某個時刻會自己出現" }
    return null
}

/** 所有有門檻的任務目前的鎖定狀態（畫面用來顯示「即將解鎖」，也用來判斷剛剛解鎖了哪些）。 */
suspend fun LifaRepository.questLocks(): Map<String, String> {
    val all = db.questDao().getAll()
    val skills = db.lifeSkillDao().getAll()
    val stats = StatReader(this, loadPlayer())
    val out = LinkedHashMap<String, String>()
    all.filter { it.needSkill.isNotBlank() || it.afterId.isNotBlank() || it.revealStat.isNotBlank() }.forEach { q ->
        questLockReason(q, all, skills, stats)?.let { out[q.id] = it }
    }
    return out
}

/** 主技能全額、副技能按比例；今日共鳴、被動、靈感羽毛筆都會加成。 */
internal suspend fun LifaRepository.linkedSkillGain(q: QuestEntity, base: Int, p: PlayerStateEntity, g: Gain) {
    val skills = db.lifeSkillDao().getAll()
    val plan = Links.skillPlan(q, skills)
    if (plan.prim.isBlank()) return
    var mult = 1.0 + Links.perkSum(skills, "expTag", plan.tags) / 100.0
    val res = p.resonanceToday()
    if (res != null && res in plan.tags) mult += LinkRules.RESONANCE_EXP / 100.0 + Links.perkSum(skills, "resonanceUp") / 100.0
    if (buffUse("skillUp") > 0) mult *= 2.0
    skillGain(plan.prim, (base * mult).roundToInt(), q.title, g)
    plan.sec.forEach { skillGain(it, max(1, (base * LinkRules.SECONDARY_RATE * mult).roundToInt()), q.title, g) }
}

/** 任務完成後的連動：被動與共鳴加成、依標籤掉素材、Boss 弱點傷害、主線鏈結算。 */
internal suspend fun LifaRepository.afterQuestLinks(p0: PlayerStateEntity, r: GameRulesEntity, q: QuestEntity, g: Gain): PlayerStateEntity {
    var p = p0
    val skills = db.lifeSkillDao().getAll()
    val tags = Links.questTags(q, skills)
    val res = p.resonanceToday()
    var pct = Links.perkSum(skills, "bellsTag", tags)
    if (res != null && res in tags) pct += LinkRules.RESONANCE_BELLS
    val extra = (q.rewardBells * pct / 100.0).roundToInt()
    if (extra > 0) { p = award(p, r, extra, 0, g, raw = true); g.notes += if (res != null && res in tags) "今日共鳴加成 +$extra 鈴錢" else "技能被動加成 +$extra 鈴錢" }
    // 依標籤掉素材
    val tag = tags.firstOrNull { LifaTags.DROP[it] != null }
    if (tag != null) {
        val chance = LinkRules.TAG_DROP + Links.perkSum(skills, "dropTag", tags) + buffUse("drop")
        if (random.nextDouble() * 100 < chance * r.dropMult) {
            val qty = LifaTags.TIER_DROP_QTY[q.tier] ?: 1
            if (grantFragment(LifaTags.DROP.getValue(tag), qty, g) != null) p = p.bump("materialsGot", qty)
        }
    }
    // 學堂的材料與貼紙
    tags.firstOrNull()?.let { schoolGain(it, LifaTags.TIER_DROP_QTY[q.tier] ?: 1, g) }
    listOf("care" to "bubble", "pets" to "paw", "art" to "paint").firstOrNull { it.first in tags }?.let { giveSticker(it.second, g, daily = true) }
    // Boss 弱點：完成相關分類的任務也會扣血
    val target = db.bossDao().getById(p.targetBossId)
    if (target != null && target.status == "active" && target.unit == BossUnit.MINUTES && target.weak.isNotBlank() && bossLinks()[target.id].isNullOrBlank()) {
        val weak = target.weak.split(',', '，').map { it.trim() }.filter { it.isNotEmpty() }
        if (q.category in weak || tags.any { LifaTags.name(it) in weak }) {
            val mins = max(1, (max(5, q.durationMin) * LinkRules.WEAK_MULT).roundToInt())
            p = bossHitLocked(p, r, mins, "弱點：${q.title}", g).first
        }
    }
    // 主線鏈
    if (q.chainId.isNotBlank()) {
        val chain = db.questChainDao().getById(q.chainId)
        if (chain != null && chain.completedAt.isBlank()) {
            val steps = db.questDao().getAll().filter { it.chainId == q.chainId }
            val done = steps.all { it.id == q.id || it.doneCount > 0 || it.status == QuestStatus.DONE }
            if (steps.isNotEmpty() && done) {
                chain.rewards.forEach { p = applyReward(p, r, it, "chain", g) }
                db.questChainDao().upsert(chain.copy(completedAt = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()))
                p = p.bump("chainsDone")
                g.notes += "主線鏈完成：${chain.name}"
            }
        }
    }
    return p
}

/** 自動進度：綁定統計值的任務，解鎖後每增加 trackPer 就 +1（停在最後一格，等你親手蓋章）。回傳「只差一步」的任務標題。 */
suspend fun LifaRepository.trackSweep(): List<String> = db.withTransaction {
    val all = db.questDao().getAll()
    val skills = db.lifeSkillDao().getAll()
    val stats = StatReader(this, loadPlayer())
    val ready = mutableListOf<String>()
    all.filter { it.trackStat.isNotBlank() && it.trackStat != "none" && Echo.of(it.trackStat) == null && it.status == QuestStatus.OPEN && it.target > 1 }.forEach { q ->
        if (questLockReason(q, all, skills, stats) != null) return@forEach
        val cur = stats.get(q.trackStat)
        if (q.trackBase < 0) { db.questDao().upsert(q.copy(trackBase = cur - q.progress * q.trackPer.coerceAtLeast(1), updatedAt = TimeUtil.nowIso())); return@forEach }
        val prog = minOf(q.target - 1, (cur - q.trackBase) / q.trackPer.coerceAtLeast(1))
        if (prog > q.progress) {
            db.questDao().upsert(q.copy(progress = prog, updatedAt = TimeUtil.nowIso()))
            if (prog == q.target - 1) ready += q.title
        }
    }
    ready
}

// ───────────────────────────── 今日共鳴 ─────────────────────────────

suspend fun LifaRepository.setResonance(tag: String, source: String) = db.withTransaction {
    if (LifaTags.get(tag) == null) return@withTransaction
    val p = loadPlayer()
    val first = p.resonanceDay != TimeUtil.todayKey()
    val np = p.copy(resonanceTag = tag, resonanceDay = TimeUtil.todayKey(), resonanceSrc = source)
    storePlayer(if (first) np.bump("resonanceDays") else np)
}

/** 塔羅第 n 張（0–21 大牌，22 以後小牌用花色）對應的共鳴類別。 */
fun tarotResonance(arcanaIndex: Int, suit: String = ""): String = when {
    arcanaIndex in 0..21 -> LifaTags.MAJOR[arcanaIndex]
    suit.contains("權杖") || suit.contains("wand", true) -> "art"
    suit.contains("聖杯") || suit.contains("cup", true) -> "mind"
    suit.contains("寶劍") || suit.contains("sword", true) -> "study"
    else -> "money"
}

// ───────────────────────────── 道具與增益 ─────────────────────────────

internal suspend fun LifaRepository.activeBuffs(): List<BuffEntity> {
    val all = db.buffDao().getAll()
    val (alive, dead) = all.partition { (it.until.isBlank() || !TimeUtil.isPast(it.until)) && it.uses != 0 }
    dead.forEach { db.buffDao().deleteById(it.id) }
    return alive
}

internal suspend fun LifaRepository.buffVal(fx: String): Double = activeBuffs().filter { it.fx == fx }.sumOf { it.v }

/** 消耗一次「次數型」增益；回傳它的數值（沒有就回 0）。 */
internal suspend fun LifaRepository.buffUse(fx: String): Double {
    val b = activeBuffs().firstOrNull { it.fx == fx && it.uses > 0 } ?: return 0.0
    if (b.uses - 1 <= 0) db.buffDao().deleteById(b.id) else db.buffDao().upsert(b.copy(uses = b.uses - 1, updatedAt = TimeUtil.nowIso()))
    return if (b.v > 0) b.v else 1.0
}

internal suspend fun LifaRepository.bagAdd(itemId: String, n: Int, g: Gain?) {
    val def = db.itemDefDao().getById(itemId) ?: return
    val cur = db.bagDao().getById(itemId)?.count ?: 0
    db.bagDao().upsert(BagEntity(itemId, cur + n, TimeUtil.nowIso()))
    g?.notes?.add("${def.name} ×$n 放進道具袋")
}

sealed interface ItemUseOutcome {
    data class Used(val item: ItemDefEntity, val gain: Gain) : ItemUseOutcome
    data class NeedTag(val item: ItemDefEntity) : ItemUseOutcome
    data object Empty : ItemUseOutcome
}

/** 使用道具；「共鳴線香」要先選類別（chosenTag）。 */
suspend fun LifaRepository.useItem(itemId: String, chosenTag: String = ""): ItemUseOutcome = db.withTransaction {
    val def = db.itemDefDao().getById(itemId) ?: return@withTransaction ItemUseOutcome.Empty
    val bag = db.bagDao().getById(itemId)
    if (bag == null || bag.count <= 0) return@withTransaction ItemUseOutcome.Empty
    if (def.fx == "resonance" && LifaTags.get(chosenTag) == null) return@withTransaction ItemUseOutcome.NeedTag(def)
    db.bagDao().upsert(bag.copy(count = bag.count - 1, updatedAt = TimeUtil.nowIso()))
    var p = loadPlayer().bump("buffsUsed")
    val r = loadRules()
    val g = Gain()
    val now = TimeUtil.nowIso()
    when (def.fx) {
        "resonance" -> p = p.copy(resonanceTag = chosenTag, resonanceDay = TimeUtil.todayKey(), resonanceSrc = def.name).let { if (p.resonanceDay != TimeUtil.todayKey()) it.bump("resonanceDays") else it }
        "rested" -> {
            val cap = r.restedMax + Links.perkSum(db.lifeSkillDao().getAll(), "restedMax").roundToInt()
            p = p.copy(restedExp = kotlin.math.max(p.restedExp, kotlin.math.min(cap, p.restedExp + def.v.roundToInt())))
            g.notes += "休息存摺現在有 ${p.restedExp} 點"
        }
        "bells" -> p = award(p, r, def.v.roundToInt(), 0, g, raw = true)
        "affinity" -> {
            val npc = db.mailNpcDao().getAll().let { list -> list.firstOrNull { it.id == def.npcId } ?: list.firstOrNull { it.kind == "pets" } ?: list.firstOrNull() }
            if (npc != null) { db.mailNpcDao().upsert(npc.copy(affinity = (npc.affinity + def.v.roundToInt()).coerceAtMost(100), updatedAt = now)); g.notes += "${npc.name} 好感 +${def.v.roundToInt()}" }
        }
        else -> db.buffDao().upsert(
            BuffEntity(TimeUtil.newId("bf"), def.id, def.fx, def.v, if (def.hours > 0) TimeUtil.isoPlusHours(def.hours.toLong()) else "", if (def.uses > 0) def.uses else -1, now, now),
        )
    }
    storePlayer(p)
    ItemUseOutcome.Used(def, g)
}

// ───────────────────────────── 毛孩照護打卡 ─────────────────────────────

data class PetCareOutcome(val done: Boolean, val gain: Gain, val fullSet: Boolean,val changed:Boolean=true)

/** 打卡一個照護動作；同一天再點一次就是取消（不會扣回任何東西）。 */
suspend fun LifaRepository.togglePetCare(petId: String, act: String,desired:Boolean?=null,expectedDay:String?=null): PetCareOutcome = db.withTransaction {
    val day = TimeUtil.todayKey()
    val pet = db.petDao().getById(petId) ?: return@withTransaction PetCareOutcome(false, Gain(), false)
    val today = db.petCareLogDao().getDay(day)
    val g = Gain()
    val rewardId = "pet_reward_${day}_${petId}_${act}"
    val fullId = "pet_reward_full_${day}_${petId}"
    val rec = db.recordDao()
    val assigned = pet.careActs.toSet()
    if (act !in assigned) return@withTransaction PetCareOutcome(false, g, false,false)
    val existing=today.filter{it.petId==petId}.map{it.act}.toSet()
    val has=act in existing
    val target=CareActionPolicy.target(has,desired,true,day,expectedDay)?:return@withTransaction PetCareOutcome(has,g,assigned.isNotEmpty()&&existing.containsAll(assigned),false)
    if (!target) {
        // Existing checked items already earned their reward. Undo the actual record, not the reward marker.
        val now = TimeUtil.nowIso()
        if (rec.getById(rewardId) == null) rec.upsert(RecordEntity(rewardId, "pet_reward", refId = petId, tag = day, at = now))
        val before = today.filter { it.petId == petId }.map { it.act }.toSet()
        if (assigned.isNotEmpty() && before.containsAll(assigned) && rec.getById(fullId) == null)
            rec.upsert(RecordEntity(fullId, "pet_reward", refId = petId, tag = day, at = now))

        db.petCareLogDao().remove(petId, day, act)
        return@withTransaction PetCareOutcome(false, g, false)
    }
    val now = TimeUtil.nowIso()
    db.petCareLogDao().upsert(PetCareLogEntity(TimeUtil.newId("pc"), petId, day, act, now, now))
    val mine = today.filter { it.petId == petId }.map { it.act }.toSet() + act
    val full = assigned.isNotEmpty() && mine.containsAll(assigned)
    if (rec.getById(rewardId) != null) {
        if (full && rec.getById(fullId) == null) {
            rec.upsert(RecordEntity(fullId, "pet_reward", refId = petId, tag = day, at = now))
            storePlayer(loadPlayer().bump("petFullDays"))
        }
        return@withTransaction PetCareOutcome(true, g, full)
    }
    rec.upsert(RecordEntity(rewardId, "pet_reward", refId = petId, tag = day, at = now))
    var p = loadPlayer().bump("petCares")
    val r = loadRules()
    val skills = db.lifeSkillDao().getAll()
    p = award(p, r, (LinkRules.PET_BELLS * (1 + Links.perkSum(skills, "petBonus") / 100.0)).roundToInt(), 0, g, raw = true)
    p = addPassExp(p, r, 2, g)
    skillGain("sk_beast", 6, "${pet.name}：${petActLabel(act)}", g)
    if (full && rec.getById(fullId) == null) {
        rec.upsert(RecordEntity(fullId, "pet_reward", refId = petId, tag = day, at = now))
        p = p.bump("petFullDays"); g.notes += "${pet.name} 今天的照護都做完了"
    }
    storePlayer(p)
    schoolGain("pets", 1, g)
    giveSticker("paw", g, daily = true)
    petPostcard(pet, act, g)
    PetCareOutcome(true, g, full)
}

val PET_ACTS: List<Triple<String, String, String>> = listOf(
    Triple("feed", "餵飯", "cup"), Triple("water", "換水", "drop"), Triple("clean", "清理", "leaf"),
    Triple("play", "陪玩", "heart"), Triple("brush", "梳毛", "feather"), Triple("check", "健康檢查", "eye"),
)
fun petActLabel(act: String): String = PET_ACTS.firstOrNull { it.first == act }?.second ?: act

// ───────────────────────────── 每週獎勵額度 ─────────────────────────────

/** 這週（週一起算）已兌換的真實獎勵金額。 */
suspend fun LifaRepository.rewardWeekTwd(): Int {
    val start = TimeUtil.weekStart()
    return db.redemptionDao().getAll().filter { r -> r.realMoneyTwd > 0 && (TimeUtil.dateOf(r.redeemedAt)?.let { it>=start&&it<=TimeUtil.today() } ?: false) }.sumOf { it.realMoneyTwd.toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
}

/** 下週一 00:00（額度用完時，冷靜箱裡的願望會在這個時間亮起來）。 */
fun nextMondayIso(): String = TimeUtil.startOfDayIso(TimeUtil.today().with(TemporalAdjusters.next(DayOfWeek.MONDAY)))

// ───────────────────────────── 扭蛋 v6 獎項 ─────────────────────────────

/** 回憶膠囊：從你自己的紀錄裡挑一段；沒有紀錄時給一句溫柔的話。 */
internal suspend fun LifaRepository.memoryText(src: String): Pair<String, String> {
    val quests: suspend () -> Pair<String, String>? = { db.questDao().getAll().filter { it.doneAt.isNotBlank() }.randomOrNull(random)?.let { "${it.doneAt.take(10)} 的你" to "完成了「${it.title}」。那一天你有好好出現。" } }
    val letters: suspend () -> Pair<String, String>? = { db.mailLetterDao().getAll().randomOrNull(random)?.let { "${it.at.take(10)} 的信" to "${it.subject}\n${it.body.take(80)}" } }
    val moods: suspend () -> Pair<String, String>? = { db.moodStickerDao().getAll().filter { it.note.isNotBlank() }.randomOrNull(random)?.let { "${it.id} 的心情" to "${it.note}\n那天也過去了，你還在這裡。" } }
    val order = when (src) { "mail" -> listOf(letters, quests, moods); "mood" -> listOf(moods, quests, letters); else -> listOf(quests, letters, moods) }
    for (f in order) f()?.let { return it }
    return "還沒有回憶" to "等你多走幾天，這台機器就會吐出你自己的故事。"
}

/** v6 獎項的額外效果：直接發放遊戲內獎勵、回憶膠囊、Shifting 場景。回傳（新的玩家狀態, 顯示用獎項）。 */
internal suspend fun LifaRepository.applyPrizeV6(got: GachaPrizeEntity, p0: PlayerStateEntity, r: GameRulesEntity, g: Gain): Pair<PlayerStateEntity, GachaPrizeEntity> {
    var p = p0
    var shown = got
    got.rewards.forEach { p = applyReward(p, r, it, "gacha", g) }
    when (got.kind) {
        "memory" -> { val (t, d) = memoryText(got.memorySrc); shown = got.copy(title = "回憶：$t", detail = d) }
        "shift_new" -> db.shiftScriptDao().upsert(ShiftScriptEntity(TimeUtil.newId("ss"), "DR", got.title, got.detail, emptyList(), "", false, TimeUtil.nowIso()))
    }
    return p to shown
}
