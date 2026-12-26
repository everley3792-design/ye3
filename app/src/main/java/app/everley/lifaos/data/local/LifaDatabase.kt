// File: app/src/main/java/app/everley/lifaos/data/local/LifaDatabase.kt
package app.everley.lifaos.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import app.everley.lifaos.data.local.dao.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.local.seed.EverleySeed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Lifa OS 本機資料庫（只存在這支手機裡，不連線任何雲端）。
 * 第一次建立時由 [SeedCallback] 寫入 Everley 專屬種子資料；之後所有資料都能在 App 內增刪改。
 */
@Database(
    entities = [
        PlayerStateEntity::class,
        GameRulesEntity::class,
        ChestRewardEntity::class,
        QuestEntity::class,
        FateEntity::class,
        PassLevelEntity::class,
        FestivalEntity::class,
        SeasonHistoryEntity::class,
        BossEntity::class,
        BossHitEntity::class,
        LifeSkillEntity::class,
        SkillLogEntity::class,
        TimerPresetEntity::class,
        FocusLogEntity::class,
        FragmentEntity::class,
        CraftRecipeEntity::class,
        ShopItemEntity::class,
        CoolingVaultEntity::class,
        RedemptionEntity::class,
        GachaMachineEntity::class,
        GachaPrizeEntity::class,
        GachaPullEntity::class,
        WheelEntity::class,
        WheelSpinEntity::class,
        OmikujiSlipEntity::class,
        OmikujiDrawEntity::class,
        ExcludedFoodEntity::class,
        RealityDomainEntity::class,
        RealityOverrideEntity::class,
        ManifestLogEntity::class,
        AffirmationFolderEntity::class,
        AffirmationEntity::class,
        TulpaEntity::class,
        ForcingSessionEntity::class,
        WonderlandCardEntity::class,
        DuoJournalEntity::class,
        ShiftScriptEntity::class,
        ShiftMethodEntity::class,
        ShiftLogEntity::class,
        TkLogEntity::class,
        TarotDeckEntity::class,
        TarotCardEntity::class,
        TarotReadingEntity::class,
        CrystalEntity::class,
        MoonRitualEntity::class,
        SpeciesEntity::class,
        OcEntity::class,
        OcIdeaEntity::class,
        ExpeditionLocationEntity::class,
        ExpeditionRunEntity::class,
        MailNpcEntity::class,
        TheaterLineEntity::class,
        MailLetterEntity::class,
        AccountEntity::class,
        TransactionEntity::class,
        BountyEntity::class,
        CalendarEventEntity::class,
        MoodStickerEntity::class,
        PetEntity::class,
        VocabCardEntity::class,
        BookEntity::class,
        SelfCareItemEntity::class,
        SelfCareLogEntity::class,
        JournalEntity::class,
        LoginStampEntity::class,
        StampMilestoneEntity::class,
        TitlePartEntity::class,
        ChronicleEntity::class,
        ItemDefEntity::class,
        BagEntity::class,
        BuffEntity::class,
        QuestChainEntity::class,
        PetCareLogEntity::class,
        AchievementEntity::class,
        MailRuleEntity::class,
        CalCategoryEntity::class,
        CalTemplateEntity::class,
        OcTraitPoolEntity::class,
        GenderImageEntity::class,
        ShiftAnchorEntity::class,
        RitualTemplateEntity::class,
        LedgerCategoryEntity::class,
        GardenPlotEntity::class,
        RoomItemEntity::class,
        RecordEntity::class,
        SocialPostEntity::class,
        SocialCommentEntity::class,
        SocialMessageEntity::class,
    ],
    version = 7,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class LifaDatabase : RoomDatabase() {
    abstract fun playerStateDao(): PlayerStateDao
    abstract fun gameRulesDao(): GameRulesDao
    abstract fun chestRewardDao(): ChestRewardDao
    abstract fun questDao(): QuestDao
    abstract fun fateDao(): FateDao
    abstract fun passLevelDao(): PassLevelDao
    abstract fun festivalDao(): FestivalDao
    abstract fun seasonHistoryDao(): SeasonHistoryDao
    abstract fun bossDao(): BossDao
    abstract fun bossHitDao(): BossHitDao
    abstract fun lifeSkillDao(): LifeSkillDao
    abstract fun skillLogDao(): SkillLogDao
    abstract fun timerPresetDao(): TimerPresetDao
    abstract fun focusLogDao(): FocusLogDao
    abstract fun fragmentDao(): FragmentDao
    abstract fun craftRecipeDao(): CraftRecipeDao
    abstract fun shopItemDao(): ShopItemDao
    abstract fun coolingVaultDao(): CoolingVaultDao
    abstract fun redemptionDao(): RedemptionDao
    abstract fun gachaMachineDao(): GachaMachineDao
    abstract fun gachaPrizeDao(): GachaPrizeDao
    abstract fun gachaPullDao(): GachaPullDao
    abstract fun wheelDao(): WheelDao
    abstract fun wheelSpinDao(): WheelSpinDao
    abstract fun omikujiSlipDao(): OmikujiSlipDao
    abstract fun omikujiDrawDao(): OmikujiDrawDao
    abstract fun excludedFoodDao(): ExcludedFoodDao
    abstract fun realityDomainDao(): RealityDomainDao
    abstract fun realityOverrideDao(): RealityOverrideDao
    abstract fun manifestLogDao(): ManifestLogDao
    abstract fun affirmationFolderDao(): AffirmationFolderDao
    abstract fun affirmationDao(): AffirmationDao
    abstract fun tulpaDao(): TulpaDao
    abstract fun forcingSessionDao(): ForcingSessionDao
    abstract fun wonderlandCardDao(): WonderlandCardDao
    abstract fun duoJournalDao(): DuoJournalDao
    abstract fun shiftScriptDao(): ShiftScriptDao
    abstract fun shiftMethodDao(): ShiftMethodDao
    abstract fun shiftLogDao(): ShiftLogDao
    abstract fun tkLogDao(): TkLogDao
    abstract fun tarotDeckDao(): TarotDeckDao
    abstract fun tarotCardDao(): TarotCardDao
    abstract fun tarotReadingDao(): TarotReadingDao
    abstract fun crystalDao(): CrystalDao
    abstract fun moonRitualDao(): MoonRitualDao
    abstract fun speciesDao(): SpeciesDao
    abstract fun ocDao(): OcDao
    abstract fun ocIdeaDao(): OcIdeaDao
    abstract fun expeditionLocationDao(): ExpeditionLocationDao
    abstract fun expeditionRunDao(): ExpeditionRunDao
    abstract fun mailNpcDao(): MailNpcDao
    abstract fun theaterLineDao(): TheaterLineDao
    abstract fun mailLetterDao(): MailLetterDao
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun bountyDao(): BountyDao
    abstract fun calendarEventDao(): CalendarEventDao
    abstract fun moodStickerDao(): MoodStickerDao
    abstract fun petDao(): PetDao
    abstract fun itemDefDao(): ItemDefDao
    abstract fun bagDao(): BagDao
    abstract fun buffDao(): BuffDao
    abstract fun questChainDao(): QuestChainDao
    abstract fun petCareLogDao(): PetCareLogDao
    abstract fun achievementDao(): AchievementDao
    abstract fun mailRuleDao(): MailRuleDao
    abstract fun calCategoryDao(): CalCategoryDao
    abstract fun calTemplateDao(): CalTemplateDao
    abstract fun ocTraitPoolDao(): OcTraitPoolDao
    abstract fun genderImageDao(): GenderImageDao
    abstract fun shiftAnchorDao(): ShiftAnchorDao
    abstract fun ritualTemplateDao(): RitualTemplateDao
    abstract fun ledgerCategoryDao(): LedgerCategoryDao
    abstract fun gardenPlotDao(): GardenPlotDao
    abstract fun roomItemDao(): RoomItemDao
    abstract fun recordDao(): RecordDao
    abstract fun socialPostDao(): SocialPostDao
    abstract fun socialCommentDao(): SocialCommentDao
    abstract fun socialMessageDao(): SocialMessageDao
    abstract fun vocabCardDao(): VocabCardDao
    abstract fun bookDao(): BookDao
    abstract fun selfCareItemDao(): SelfCareItemDao
    abstract fun selfCareLogDao(): SelfCareLogDao
    abstract fun journalDao(): JournalDao
    abstract fun loginStampDao(): LoginStampDao
    abstract fun stampMilestoneDao(): StampMilestoneDao
    abstract fun titlePartDao(): TitlePartDao
    abstract fun chronicleDao(): ChronicleDao

    private class SeedCallback(private val appContext: Context) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            seedScope.launch { EverleySeed.seedIfEmpty(get(appContext)) }
        }

        override fun onOpen(db: SupportSQLiteDatabase) { super.onOpen(db); UndoLog.install(db) }
    }

    companion object {
        const val DB_NAME = "lifaos.db"
        private val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        @Volatile private var instance: LifaDatabase? = null

        fun get(context: Context): LifaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, LifaDatabase::class.java, DB_NAME)
                    .addCallback(SeedCallback(context.applicationContext))
                    .addMigrations(Migrations.MIGRATION_1_2, Migrations.MIGRATION_2_3, Migrations.MIGRATION_3_4, Migrations.MIGRATION_4_5, Migrations.MIGRATION_5_6, Migrations.MIGRATION_6_7)
                    .build()
                    .also { instance = it }
            }
    }
}
