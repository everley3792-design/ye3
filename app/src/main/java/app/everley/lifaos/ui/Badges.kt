// File: app/src/main/java/app/everley/lifaos/ui/Badges.kt
package app.everley.lifaos.ui

import app.everley.lifaos.data.content.GardenCatalog
import app.everley.lifaos.data.local.entity.BountyStage
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.local.entity.RunState
import app.everley.lifaos.data.local.entity.VaultStatus
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.preferences.UserPrefs
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.LifaRepository
import app.everley.lifaos.data.repository.Links
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * 每個 App 圖示上的小數字（網頁版 appBadge）：只在「有好事等你拿」時出現，
 * 從來不用來催促沒做完的事。
 */
internal fun badgeFlow(repo: LifaRepository, prefs: Flow<UserPrefs>): Flow<Map<String, Int>> {
    val db = repo.db
    // 她的信算在茶話，信箱只算島上居民和未來的自己
    val post = combine(db.mailLetterDao().observeAll(), db.mailNpcDao().observeAll()) { l, n -> val h = n.filter { app.everley.lifaos.data.repository.isHerNpc(it) }.map { it.id }.toSet(); val x = l.filter { !it.read }; val m = x.count { app.everley.lifaos.data.repository.isHerLetter(it, h) }; (x.size - m) to m }
    val a = combine(repo.player, repo.quests, post, db.expeditionRunDao().observeAll(), prefs) { p, q, letters, runs, pr ->
        mapOf(
            "guild" to (if (p.chestState == "ready") 1 else 0) + (if (pr.energy == EnergyMode.LOW) q.count { it.tier == QuestTier.LOW && it.status == QuestStatus.OPEN } else 0),
            "mailbox" to letters.first, "tea_mail" to letters.second,
            "expedition" to runs.count { it.state == RunState.READY || (it.state == RunState.AWAY && TimeUtil.isPast(it.endAt)) },
            "fortune" to if (p.omikujiDate != TimeUtil.todayKey()) 1 else 0,
            "passport" to p.unseenStamps,
        )
    }
    val b = combine(db.coolingVaultDao().observeAll(), db.redemptionDao().observeAll(), db.calendarEventDao().observeAll(), db.bountyDao().observeAll(), db.gardenPlotDao().observeAll()) { vault, tickets, events, bounties, plots ->
        val today = TimeUtil.today()
        mapOf(
            "vault" to vault.count { it.status == VaultStatus.COOLING && TimeUtil.isPast(it.unlockAt) },
            "pockets" to tickets.count { it.usedAt.isBlank() },
            "calendar" to events.count { GameMath.isDueOn(it, today) && it.lastDoneDate != today.toString() },
            "bounty" to bounties.count { it.sealedAt.isBlank() && it.stage != BountyStage.POSTED },
            "garden" to plots.count { pl -> GardenCatalog.seed(pl.seedId)?.let { pl.growth >= it.need } == true },
        )
    }
    val c = combine(db.craftRecipeDao().observeAll(), db.fragmentDao().observeAll(), db.lifeSkillDao().observeAll(), repo.passInfo, combine(db.stampMilestoneDao().observeAll(), db.loginStampDao().observeAll()) { m, s -> m.count { !it.claimed && s.size >= it.atDays } }) { recipes, frs, skills, pass, ms ->
        val have = frs.associate { it.id to it.count }
        mapOf(
            "craft" to recipes.count { rc -> rc.inputs.isNotEmpty() && rc.inputs.all { (have[it.fragmentId] ?: 0) >= it.qty } && Links.skillGateOk(rc.needSkill, skills) },
            "pass" to pass.claimable,
            "stamps" to ms,
        )
    }
    val tea = combine(db.socialPostDao().observeDrafts(), db.socialCommentDao().observeDrafts()) { x, y -> mapOf("tea" to (x + y).coerceAtMost(9)) }
    return combine(a, b, c, tea) { x, y, z, t -> (x + y + z + t).let { m -> m + ("tea" to ((m["tea"] ?: 0) + (m["tea_mail"] ?: 0)).coerceAtMost(9)) } }.distinctUntilChanged()
}
