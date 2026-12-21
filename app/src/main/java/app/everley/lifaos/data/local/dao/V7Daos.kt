// File: app/src/main/java/app/everley/lifaos/data/local/dao/V7Daos.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import app.everley.lifaos.data.local.entity.AchievementEntity
import app.everley.lifaos.data.local.entity.MailRuleEntity
import app.everley.lifaos.data.local.entity.CalCategoryEntity
import app.everley.lifaos.data.local.entity.CalTemplateEntity
import app.everley.lifaos.data.local.entity.OcTraitPoolEntity
import app.everley.lifaos.data.local.entity.GenderImageEntity
import app.everley.lifaos.data.local.entity.ShiftAnchorEntity
import app.everley.lifaos.data.local.entity.RitualTemplateEntity
import app.everley.lifaos.data.local.entity.LedgerCategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AchievementDao : BaseDao<AchievementEntity> {
    @Query("SELECT * FROM achievements ORDER BY sortOrder, id") fun observeAll(): Flow<List<AchievementEntity>>
    @Query("SELECT * FROM achievements ORDER BY sortOrder, id") suspend fun getAll(): List<AchievementEntity>
    @Query("SELECT * FROM achievements WHERE id = :id LIMIT 1") suspend fun getById(id: String): AchievementEntity?
    @Query("DELETE FROM achievements") suspend fun clear()
}

@Dao
interface MailRuleDao : BaseDao<MailRuleEntity> {
    @Query("SELECT * FROM mail_rules ORDER BY gte, id") fun observeAll(): Flow<List<MailRuleEntity>>
    @Query("SELECT * FROM mail_rules ORDER BY gte, id") suspend fun getAll(): List<MailRuleEntity>
    @Query("SELECT * FROM mail_rules WHERE id = :id LIMIT 1") suspend fun getById(id: String): MailRuleEntity?
    @Query("DELETE FROM mail_rules") suspend fun clear()
}

@Dao
interface CalCategoryDao : BaseDao<CalCategoryEntity> {
    @Query("SELECT * FROM cal_categories ORDER BY sortOrder, name") fun observeAll(): Flow<List<CalCategoryEntity>>
    @Query("SELECT * FROM cal_categories ORDER BY sortOrder, name") suspend fun getAll(): List<CalCategoryEntity>
    @Query("SELECT * FROM cal_categories WHERE id = :id LIMIT 1") suspend fun getById(id: String): CalCategoryEntity?
    @Query("DELETE FROM cal_categories") suspend fun clear()
}

@Dao
interface CalTemplateDao : BaseDao<CalTemplateEntity> {
    @Query("SELECT * FROM cal_templates ORDER BY sortOrder, name") fun observeAll(): Flow<List<CalTemplateEntity>>
    @Query("SELECT * FROM cal_templates ORDER BY sortOrder, name") suspend fun getAll(): List<CalTemplateEntity>
    @Query("SELECT * FROM cal_templates WHERE id = :id LIMIT 1") suspend fun getById(id: String): CalTemplateEntity?
    @Query("DELETE FROM cal_templates") suspend fun clear()
}

@Dao
interface OcTraitPoolDao : BaseDao<OcTraitPoolEntity> {
    @Query("SELECT * FROM oc_trait_pools ORDER BY sortOrder, id") fun observeAll(): Flow<List<OcTraitPoolEntity>>
    @Query("SELECT * FROM oc_trait_pools ORDER BY sortOrder, id") suspend fun getAll(): List<OcTraitPoolEntity>
    @Query("SELECT * FROM oc_trait_pools WHERE id = :id LIMIT 1") suspend fun getById(id: String): OcTraitPoolEntity?
    @Query("DELETE FROM oc_trait_pools") suspend fun clear()
}

@Dao
interface GenderImageDao : BaseDao<GenderImageEntity> {
    @Query("SELECT * FROM gender_images ORDER BY sortOrder, name") fun observeAll(): Flow<List<GenderImageEntity>>
    @Query("SELECT * FROM gender_images ORDER BY sortOrder, name") suspend fun getAll(): List<GenderImageEntity>
    @Query("SELECT * FROM gender_images WHERE id = :id LIMIT 1") suspend fun getById(id: String): GenderImageEntity?
    @Query("DELETE FROM gender_images") suspend fun clear()
}

@Dao
interface ShiftAnchorDao : BaseDao<ShiftAnchorEntity> {
    @Query("SELECT * FROM shift_anchors ORDER BY title") fun observeAll(): Flow<List<ShiftAnchorEntity>>
    @Query("SELECT * FROM shift_anchors ORDER BY title") suspend fun getAll(): List<ShiftAnchorEntity>
    @Query("SELECT * FROM shift_anchors WHERE id = :id LIMIT 1") suspend fun getById(id: String): ShiftAnchorEntity?
    @Query("DELETE FROM shift_anchors") suspend fun clear()
}

@Dao
interface RitualTemplateDao : BaseDao<RitualTemplateEntity> {
    @Query("SELECT * FROM ritual_templates ORDER BY id") fun observeAll(): Flow<List<RitualTemplateEntity>>
    @Query("SELECT * FROM ritual_templates ORDER BY id") suspend fun getAll(): List<RitualTemplateEntity>
    @Query("SELECT * FROM ritual_templates WHERE id = :id LIMIT 1") suspend fun getById(id: String): RitualTemplateEntity?
    @Query("DELETE FROM ritual_templates") suspend fun clear()
}

@Dao
interface LedgerCategoryDao : BaseDao<LedgerCategoryEntity> {
    @Query("SELECT * FROM ledger_categories ORDER BY kind, sortOrder, name") fun observeAll(): Flow<List<LedgerCategoryEntity>>
    @Query("SELECT * FROM ledger_categories ORDER BY kind, sortOrder, name") suspend fun getAll(): List<LedgerCategoryEntity>
    @Query("SELECT * FROM ledger_categories WHERE id = :id LIMIT 1") suspend fun getById(id: String): LedgerCategoryEntity?
    @Query("DELETE FROM ledger_categories") suspend fun clear()
}
