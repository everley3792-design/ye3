// File: app/src/main/java/app/everley/lifaos/data/local/seed/EverleySeed.kt
package app.everley.lifaos.data.local.seed

import androidx.room.withTransaction
import app.everley.lifaos.data.local.LifaDatabase
import app.everley.lifaos.util.TimeUtil

/**
 * Everley 專屬預設資料。資料庫第一次建立時寫入；之後全部都能在 App 內新增、編輯、刪除。
 * 若使用者清空並匯入了空備份，Repository 啟動時也會呼叫 [seedIfEmpty] 補回最低限度的玩家與規則。
 */
object EverleySeed {

    /** 檢查與寫入在同一個交易裡，避免「資料庫建立回呼」和 App 啟動同時各寫一次。 */
    suspend fun seedIfEmpty(db: LifaDatabase) {
        db.withTransaction {
            if (db.playerStateDao().count() == 0) seedAllLocked(db)
        }
    }

    suspend fun seedAll(db: LifaDatabase) {
        db.withTransaction { seedAllLocked(db) }
    }

    private suspend fun seedAllLocked(db: LifaDatabase) {
        val now = TimeUtil.nowIso()
        val today = TimeUtil.today()
        run {
            db.playerStateDao().upsert(SeedCore.player(now))
            db.gameRulesDao().upsert(SeedCore.rules(now))
            db.chestRewardDao().upsertAll(SeedCore.chests(now))
            db.questDao().upsertAll(SeedCore.quests(now))
            db.fateDao().upsertAll(SeedCore.fates(now))
            db.passLevelDao().upsertAll(SeedCore.passLevels(now))
            db.festivalDao().upsertAll(SeedCore.festivals(now))
            db.bossDao().upsertAll(SeedCore.bosses(now))
            db.lifeSkillDao().upsertAll(SeedCore.skills(now))
            db.timerPresetDao().upsertAll(SeedCore.timers(now))

            db.fragmentDao().upsertAll(SeedEconomy.fragments(now))
            db.craftRecipeDao().upsertAll(SeedEconomy.recipes(now))
            db.shopItemDao().upsertAll(SeedEconomy.shop(now))
            db.gachaMachineDao().upsertAll(SeedEconomy.gachaMachines(now))
            db.gachaPrizeDao().upsertAll(SeedEconomy.gachaPrizes(now))
            db.wheelDao().upsertAll(SeedEconomy.wheels(now))
            db.omikujiSlipDao().upsertAll(SeedEconomy.omikuji(now))
            db.excludedFoodDao().upsertAll(SeedEconomy.excludedFoods(now))

            db.realityDomainDao().upsertAll(SeedManifest.domains(now))
            db.realityOverrideDao().upsertAll(SeedManifest.overrides(now))
            db.affirmationFolderDao().upsertAll(SeedManifest.affirmationFolders(now))
            db.affirmationDao().upsertAll(SeedManifest.affirmations(now))

            db.tulpaDao().upsertAll(SeedSpirit.tulpas(now, today))
            db.wonderlandCardDao().upsertAll(SeedSpirit.wonderland(now))
            db.shiftScriptDao().upsertAll(SeedSpirit.shiftScripts(now))
            db.shiftMethodDao().upsertAll(SeedSpirit.shiftMethods(now))
            db.tarotDeckDao().upsertAll(SeedSpirit.tarotDecks(now))
            db.tarotCardDao().upsertAll(SeedSpirit.tarotCards(now))
            db.crystalDao().upsertAll(SeedSpirit.crystals(now, today))

            db.speciesDao().upsertAll(SeedWorld.species(now))
            db.ocDao().upsertAll(SeedWorld.ocs(now))
            db.expeditionLocationDao().upsertAll(SeedWorld.expeditions(now))
            db.mailNpcDao().upsertAll(SeedWorld.npcs(now))
            db.theaterLineDao().upsertAll(SeedWorld.theater(now))
            db.mailLetterDao().upsertAll(SeedWorld.letters(now))

            db.accountDao().upsertAll(SeedLife.accounts(now))
            db.bountyDao().upsertAll(SeedLife.bounties(now, today))
            db.petDao().upsertAll(SeedLife.pets(now))
            db.calendarEventDao().upsertAll(SeedLife.calendar(now, today))
            db.vocabCardDao().upsertAll(SeedLife.vocab(now, today))
            db.bookDao().upsertAll(SeedLife.books(now))
            db.selfCareItemDao().upsertAll(SeedLife.selfCare(now))
            db.titlePartDao().upsertAll(SeedLife.titles(now))
            db.stampMilestoneDao().upsertAll(SeedLife.milestones(now))
        }
    }

    /** 規則被誤刪或匯入了不完整備份時，補回預設規則。 */
    suspend fun ensureCoreRows(db: LifaDatabase) {
        val now = TimeUtil.nowIso()
        if (db.playerStateDao().getPlayer() == null) db.playerStateDao().upsert(SeedCore.player(now))
        if (db.gameRulesDao().getRules() == null) db.gameRulesDao().upsert(SeedCore.rules(now))
    }
}
