// File: app/src/main/java/app/everley/lifaos/data/local/TableRegistry.kt
package app.everley.lifaos.data.local

import app.everley.lifaos.data.local.dao.BaseDao
import app.everley.lifaos.data.local.entity.*
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlin.reflect.KClass

/**
 * 一張資料表的通用讀寫器：Universal CRUD、JSON 備份匯出／匯入都透過它，
 * 新增資料表時只要在 [TableRegistry.build] 加一行。
 */
class TableIo<T : Any>(
    val name: String,
    val kClass: KClass<T>,
    private val serializer: KSerializer<T>,
    private val dao: BaseDao<T>,
    private val readAll: suspend () -> List<T>,
    private val clearAll: suspend () -> Unit,
    private val touch: (T, String) -> T,
) {
    fun accepts(item: Any): Boolean = kClass.isInstance(item)

    suspend fun exportJson(): JsonElement = LifaJson.encodeToJsonElement(ListSerializer(serializer), readAll())

    /** @return 匯入的筆數 */
    suspend fun importJson(element: JsonElement, replace: Boolean): Int {
        val items = LifaJson.decodeFromJsonElement(ListSerializer(serializer), element)
        if (replace) clearAll()
        if (items.isNotEmpty()) dao.upsertAll(items)
        return items.size
    }

    suspend fun upsertAny(item: Any, nowIso: String) {
        dao.upsert(touch(kClass.java.cast(item)!!, nowIso))
    }

    suspend fun deleteAny(item: Any) {
        dao.delete(kClass.java.cast(item)!!)
    }

    suspend fun size(): Int = readAll().size

    /** 這筆資料叫什麼（給「復原」那條小紙條用）。 */
    fun titleOf(item: Any): String = runCatching {
        val o = LifaJson.encodeToJsonElement(serializer, kClass.java.cast(item)!!).jsonObject
        listOf("title", "name", "label", "subject", "text", "body", "word").firstNotNullOfOrNull { k -> (o[k] as? JsonPrimitive)?.contentOrNull?.lineSequence()?.firstOrNull()?.trim()?.ifBlank { null } }
    }.getOrNull().orEmpty()
}

object TableRegistry {
    private inline fun <reified T : Any> table(
        name: String,
        serializer: KSerializer<T>,
        dao: BaseDao<T>,
        noinline readAll: suspend () -> List<T>,
        noinline clearAll: suspend () -> Unit,
        noinline touch: (T, String) -> T,
    ): TableIo<T> = TableIo(name, T::class, serializer, dao, readAll, clearAll, touch)

    fun build(db: LifaDatabase): List<TableIo<*>> = listOf(
        table("player_state", PlayerStateEntity.serializer(), db.playerStateDao(), { db.playerStateDao().getAll() }, { db.playerStateDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("game_rules", GameRulesEntity.serializer(), db.gameRulesDao(), { db.gameRulesDao().getAll() }, { db.gameRulesDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("chest_rewards", ChestRewardEntity.serializer(), db.chestRewardDao(), { db.chestRewardDao().getAll() }, { db.chestRewardDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("quests", QuestEntity.serializer(), db.questDao(), { db.questDao().getAll() }, { db.questDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("fates", FateEntity.serializer(), db.fateDao(), { db.fateDao().getAll() }, { db.fateDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("pass_levels", PassLevelEntity.serializer(), db.passLevelDao(), { db.passLevelDao().getAll() }, { db.passLevelDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("festivals", FestivalEntity.serializer(), db.festivalDao(), { db.festivalDao().getAll() }, { db.festivalDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("season_history", SeasonHistoryEntity.serializer(), db.seasonHistoryDao(), { db.seasonHistoryDao().getAll() }, { db.seasonHistoryDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("bosses", BossEntity.serializer(), db.bossDao(), { db.bossDao().getAll() }, { db.bossDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("boss_hits", BossHitEntity.serializer(), db.bossHitDao(), { db.bossHitDao().getAll() }, { db.bossHitDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("life_skills", LifeSkillEntity.serializer(), db.lifeSkillDao(), { db.lifeSkillDao().getAll() }, { db.lifeSkillDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("skill_logs", SkillLogEntity.serializer(), db.skillLogDao(), { db.skillLogDao().getAll() }, { db.skillLogDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("timer_presets", TimerPresetEntity.serializer(), db.timerPresetDao(), { db.timerPresetDao().getAll() }, { db.timerPresetDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("focus_logs", FocusLogEntity.serializer(), db.focusLogDao(), { db.focusLogDao().getAll() }, { db.focusLogDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("fragments", FragmentEntity.serializer(), db.fragmentDao(), { db.fragmentDao().getAll() }, { db.fragmentDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("craft_recipes", CraftRecipeEntity.serializer(), db.craftRecipeDao(), { db.craftRecipeDao().getAll() }, { db.craftRecipeDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("shop_items", ShopItemEntity.serializer(), db.shopItemDao(), { db.shopItemDao().getAll() }, { db.shopItemDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("cooling_vault", CoolingVaultEntity.serializer(), db.coolingVaultDao(), { db.coolingVaultDao().getAll() }, { db.coolingVaultDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("redemptions", RedemptionEntity.serializer(), db.redemptionDao(), { db.redemptionDao().getAll() }, { db.redemptionDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("gacha_machines", GachaMachineEntity.serializer(), db.gachaMachineDao(), { db.gachaMachineDao().getAll() }, { db.gachaMachineDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("gacha_prizes", GachaPrizeEntity.serializer(), db.gachaPrizeDao(), { db.gachaPrizeDao().getAll() }, { db.gachaPrizeDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("gacha_pulls", GachaPullEntity.serializer(), db.gachaPullDao(), { db.gachaPullDao().getAll() }, { db.gachaPullDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("wheels", WheelEntity.serializer(), db.wheelDao(), { db.wheelDao().getAll() }, { db.wheelDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("wheel_spins", WheelSpinEntity.serializer(), db.wheelSpinDao(), { db.wheelSpinDao().getAll() }, { db.wheelSpinDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("omikuji_slips", OmikujiSlipEntity.serializer(), db.omikujiSlipDao(), { db.omikujiSlipDao().getAll() }, { db.omikujiSlipDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("omikuji_draws", OmikujiDrawEntity.serializer(), db.omikujiDrawDao(), { db.omikujiDrawDao().getAll() }, { db.omikujiDrawDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("excluded_foods", ExcludedFoodEntity.serializer(), db.excludedFoodDao(), { db.excludedFoodDao().getAll() }, { db.excludedFoodDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("reality_domains", RealityDomainEntity.serializer(), db.realityDomainDao(), { db.realityDomainDao().getAll() }, { db.realityDomainDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("reality_overrides", RealityOverrideEntity.serializer(), db.realityOverrideDao(), { db.realityOverrideDao().getAll() }, { db.realityOverrideDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("manifest_logs", ManifestLogEntity.serializer(), db.manifestLogDao(), { db.manifestLogDao().getAll() }, { db.manifestLogDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("affirmation_folders", AffirmationFolderEntity.serializer(), db.affirmationFolderDao(), { db.affirmationFolderDao().getAll() }, { db.affirmationFolderDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("affirmations", AffirmationEntity.serializer(), db.affirmationDao(), { db.affirmationDao().getAll() }, { db.affirmationDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("tulpas", TulpaEntity.serializer(), db.tulpaDao(), { db.tulpaDao().getAll() }, { db.tulpaDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("forcing_sessions", ForcingSessionEntity.serializer(), db.forcingSessionDao(), { db.forcingSessionDao().getAll() }, { db.forcingSessionDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("wonderland_cards", WonderlandCardEntity.serializer(), db.wonderlandCardDao(), { db.wonderlandCardDao().getAll() }, { db.wonderlandCardDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("duo_journal", DuoJournalEntity.serializer(), db.duoJournalDao(), { db.duoJournalDao().getAll() }, { db.duoJournalDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("shift_scripts", ShiftScriptEntity.serializer(), db.shiftScriptDao(), { db.shiftScriptDao().getAll() }, { db.shiftScriptDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("shift_methods", ShiftMethodEntity.serializer(), db.shiftMethodDao(), { db.shiftMethodDao().getAll() }, { db.shiftMethodDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("shift_logs", ShiftLogEntity.serializer(), db.shiftLogDao(), { db.shiftLogDao().getAll() }, { db.shiftLogDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("tk_logs", TkLogEntity.serializer(), db.tkLogDao(), { db.tkLogDao().getAll() }, { db.tkLogDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("tarot_decks", TarotDeckEntity.serializer(), db.tarotDeckDao(), { db.tarotDeckDao().getAll() }, { db.tarotDeckDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("tarot_cards", TarotCardEntity.serializer(), db.tarotCardDao(), { db.tarotCardDao().getAll() }, { db.tarotCardDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("tarot_readings", TarotReadingEntity.serializer(), db.tarotReadingDao(), { db.tarotReadingDao().getAll() }, { db.tarotReadingDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("crystals", CrystalEntity.serializer(), db.crystalDao(), { db.crystalDao().getAll() }, { db.crystalDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("moon_rituals", MoonRitualEntity.serializer(), db.moonRitualDao(), { db.moonRitualDao().getAll() }, { db.moonRitualDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("species", SpeciesEntity.serializer(), db.speciesDao(), { db.speciesDao().getAll() }, { db.speciesDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("ocs", OcEntity.serializer(), db.ocDao(), { db.ocDao().getAll() }, { db.ocDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("oc_ideas", OcIdeaEntity.serializer(), db.ocIdeaDao(), { db.ocIdeaDao().getAll() }, { db.ocIdeaDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("expedition_locations", ExpeditionLocationEntity.serializer(), db.expeditionLocationDao(), { db.expeditionLocationDao().getAll() }, { db.expeditionLocationDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("expedition_runs", ExpeditionRunEntity.serializer(), db.expeditionRunDao(), { db.expeditionRunDao().getAll() }, { db.expeditionRunDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("mail_npcs", MailNpcEntity.serializer(), db.mailNpcDao(), { db.mailNpcDao().getAll() }, { db.mailNpcDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("theater_lines", TheaterLineEntity.serializer(), db.theaterLineDao(), { db.theaterLineDao().getAll() }, { db.theaterLineDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("mail_letters", MailLetterEntity.serializer(), db.mailLetterDao(), { db.mailLetterDao().getAll() }, { db.mailLetterDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("accounts", AccountEntity.serializer(), db.accountDao(), { db.accountDao().getAll() }, { db.accountDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("transactions", TransactionEntity.serializer(), db.transactionDao(), { db.transactionDao().getAll() }, { db.transactionDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("bounties", BountyEntity.serializer(), db.bountyDao(), { db.bountyDao().getAll() }, { db.bountyDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("calendar_events", CalendarEventEntity.serializer(), db.calendarEventDao(), { db.calendarEventDao().getAll() }, { db.calendarEventDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("mood_stickers", MoodStickerEntity.serializer(), db.moodStickerDao(), { db.moodStickerDao().getAll() }, { db.moodStickerDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("pets", PetEntity.serializer(), db.petDao(), { db.petDao().getAll() }, { db.petDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("vocab_cards", VocabCardEntity.serializer(), db.vocabCardDao(), { db.vocabCardDao().getAll() }, { db.vocabCardDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("books", BookEntity.serializer(), db.bookDao(), { db.bookDao().getAll() }, { db.bookDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("self_care_items", SelfCareItemEntity.serializer(), db.selfCareItemDao(), { db.selfCareItemDao().getAll() }, { db.selfCareItemDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("self_care_logs", SelfCareLogEntity.serializer(), db.selfCareLogDao(), { db.selfCareLogDao().getAll() }, { db.selfCareLogDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("journal", JournalEntity.serializer(), db.journalDao(), { db.journalDao().getAll() }, { db.journalDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("login_stamps", LoginStampEntity.serializer(), db.loginStampDao(), { db.loginStampDao().getAll() }, { db.loginStampDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("stamp_milestones", StampMilestoneEntity.serializer(), db.stampMilestoneDao(), { db.stampMilestoneDao().getAll() }, { db.stampMilestoneDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("title_parts", TitlePartEntity.serializer(), db.titlePartDao(), { db.titlePartDao().getAll() }, { db.titlePartDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("chronicles", ChronicleEntity.serializer(), db.chronicleDao(), { db.chronicleDao().getAll() }, { db.chronicleDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("item_defs", ItemDefEntity.serializer(), db.itemDefDao(), { db.itemDefDao().getAll() }, { db.itemDefDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("bag", BagEntity.serializer(), db.bagDao(), { db.bagDao().getAll() }, { db.bagDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("buffs", BuffEntity.serializer(), db.buffDao(), { db.buffDao().getAll() }, { db.buffDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("quest_chains", QuestChainEntity.serializer(), db.questChainDao(), { db.questChainDao().getAll() }, { db.questChainDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("pet_care_logs", PetCareLogEntity.serializer(), db.petCareLogDao(), { db.petCareLogDao().getAll() }, { db.petCareLogDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("achievements", AchievementEntity.serializer(), db.achievementDao(), { db.achievementDao().getAll() }, { db.achievementDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("mail_rules", MailRuleEntity.serializer(), db.mailRuleDao(), { db.mailRuleDao().getAll() }, { db.mailRuleDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("cal_categories", CalCategoryEntity.serializer(), db.calCategoryDao(), { db.calCategoryDao().getAll() }, { db.calCategoryDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("cal_templates", CalTemplateEntity.serializer(), db.calTemplateDao(), { db.calTemplateDao().getAll() }, { db.calTemplateDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("oc_trait_pools", OcTraitPoolEntity.serializer(), db.ocTraitPoolDao(), { db.ocTraitPoolDao().getAll() }, { db.ocTraitPoolDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("gender_images", GenderImageEntity.serializer(), db.genderImageDao(), { db.genderImageDao().getAll() }, { db.genderImageDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("shift_anchors", ShiftAnchorEntity.serializer(), db.shiftAnchorDao(), { db.shiftAnchorDao().getAll() }, { db.shiftAnchorDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("ritual_templates", RitualTemplateEntity.serializer(), db.ritualTemplateDao(), { db.ritualTemplateDao().getAll() }, { db.ritualTemplateDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("ledger_categories", LedgerCategoryEntity.serializer(), db.ledgerCategoryDao(), { db.ledgerCategoryDao().getAll() }, { db.ledgerCategoryDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("garden_plots", GardenPlotEntity.serializer(), db.gardenPlotDao(), { db.gardenPlotDao().getAll() }, { db.gardenPlotDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("room_items", RoomItemEntity.serializer(), db.roomItemDao(), { db.roomItemDao().getAll() }, { db.roomItemDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("records", RecordEntity.serializer(), db.recordDao(), { db.recordDao().getAll() }, { db.recordDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("social_posts", SocialPostEntity.serializer(), db.socialPostDao(), { db.socialPostDao().getAll() }, { db.socialPostDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("social_comments", SocialCommentEntity.serializer(), db.socialCommentDao(), { db.socialCommentDao().getAll() }, { db.socialCommentDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
        table("social_messages", SocialMessageEntity.serializer(), db.socialMessageDao(), { db.socialMessageDao().getAll() }, { db.socialMessageDao().clear() }) { e, ts -> e.copy(updatedAt = ts) },
    )
}
