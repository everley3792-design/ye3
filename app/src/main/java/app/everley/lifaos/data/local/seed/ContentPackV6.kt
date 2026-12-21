// File: app/src/main/java/app/everley/lifaos/data/local/seed/ContentPackV6.kt
package app.everley.lifaos.data.local.seed

import android.content.Context
import androidx.room.withTransaction
import app.everley.lifaos.data.local.LifaDatabase
import app.everley.lifaos.data.local.LifaJson
import app.everley.lifaos.data.local.entity.AffirmationEntity
import app.everley.lifaos.data.local.entity.AffirmationFolderEntity
import app.everley.lifaos.data.local.entity.BossEntity
import app.everley.lifaos.data.local.entity.ChestRewardEntity
import app.everley.lifaos.data.local.entity.CraftRecipeEntity
import app.everley.lifaos.data.local.entity.ExpeditionLocationEntity
import app.everley.lifaos.data.local.entity.FateEntity
import app.everley.lifaos.data.local.entity.FragmentEntity
import app.everley.lifaos.data.local.entity.GachaMachineEntity
import app.everley.lifaos.data.local.entity.GachaPrizeEntity
import app.everley.lifaos.data.local.entity.ItemDefEntity
import app.everley.lifaos.data.local.entity.LifeSkillEntity
import app.everley.lifaos.data.local.entity.PerkSpec
import app.everley.lifaos.data.local.entity.QuestChainEntity
import app.everley.lifaos.data.local.entity.QuestEntity
import app.everley.lifaos.data.local.entity.ShopItemEntity
import app.everley.lifaos.data.local.entity.TitlePartEntity
import app.everley.lifaos.data.local.entity.WheelEntity
import app.everley.lifaos.util.TimeUtil
import kotlinx.serialization.Serializable

/**
 * 網頁版 v6 內容包（任務、技能被動、主線鏈、道具、扭蛋、商城、配方、遠征、奇遇、Boss、轉盤、稱號、肯定語）。
 * 由 tools/gen_content_v6.py 從網頁版產生，打包在 assets/content_v6.json。
 * 合併規則和網頁版的存檔遷移一樣：只按 id 補上沒有的；你改過、刪過的不會被蓋回來；每個版本只套用一次。
 */
object ContentPackV6 {
    const val VERSION = 6
    private const val PREFS = "lifa_content"
    private const val KEY = "pack_version"

    @Serializable
    data class SkillPatch(val tags: List<String> = emptyList(), val perks: List<PerkSpec> = emptyList())

    @Serializable
    data class MachinePatch(val shortName: String = "", val icon: String = "", val desc: String = "")

    @Serializable
    data class Pack(
        val fragments: List<FragmentEntity> = emptyList(),
        val items: List<ItemDefEntity> = emptyList(),
        val skillPatch: Map<String, SkillPatch> = emptyMap(),
        val skills: List<LifeSkillEntity> = emptyList(),
        val chains: List<QuestChainEntity> = emptyList(),
        val quests: List<QuestEntity> = emptyList(),
        val shop: List<ShopItemEntity> = emptyList(),
        val machines: List<GachaMachineEntity> = emptyList(),
        val prizes: List<GachaPrizeEntity> = emptyList(),
        val machinePatch: Map<String, MachinePatch> = emptyMap(),
        val recipes: List<CraftRecipeEntity> = emptyList(),
        val expeditions: List<ExpeditionLocationEntity> = emptyList(),
        val fates: List<FateEntity> = emptyList(),
        val bosses: List<BossEntity> = emptyList(),
        val wheels: List<WheelEntity> = emptyList(),
        val titles: List<TitlePartEntity> = emptyList(),
        val affFolders: List<AffirmationFolderEntity> = emptyList(),
        val affirmations: List<AffirmationEntity> = emptyList(),
        val chest: List<ChestRewardEntity> = emptyList(),
    )

    fun applied(context: Context): Int = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, 0)

    /** 啟動時呼叫；已經套用過就什麼都不做。回傳這次新增的筆數。 */
    suspend fun apply(context: Context, db: LifaDatabase): Int {
        if (applied(context) >= VERSION) return 0
        val raw = context.assets.open("content_v6.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val pack = LifaJson.decodeFromString(Pack.serializer(), raw)
        val now = TimeUtil.nowIso()
        var added = 0
        db.withTransaction {
            suspend fun <T> merge(items: List<T>, existing: Set<String>, id: (T) -> String, put: suspend (T) -> Unit) {
                items.filter { id(it) !in existing }.forEach { put(it); added++ }
            }
            merge(pack.fragments, db.fragmentDao().getAll().map { it.id }.toSet(), { it.id }) { db.fragmentDao().upsert(it.copy(updatedAt = now)) }
            merge(pack.items, db.itemDefDao().getAll().map { it.id }.toSet(), { it.id }) { db.itemDefDao().upsert(it.copy(updatedAt = now)) }
            db.lifeSkillDao().getAll().forEach { s ->
                val p = pack.skillPatch[s.id] ?: return@forEach
                if (s.tags.isEmpty() || s.perks.isEmpty()) db.lifeSkillDao().upsert(s.copy(tags = s.tags.ifEmpty { p.tags }, perks = s.perks.ifEmpty { p.perks }, updatedAt = now))
            }
            merge(pack.skills, db.lifeSkillDao().getAll().map { it.id }.toSet(), { it.id }) { db.lifeSkillDao().upsert(it.copy(updatedAt = now)) }
            merge(pack.chains, db.questChainDao().getAll().map { it.id }.toSet(), { it.id }) { db.questChainDao().upsert(it.copy(updatedAt = now)) }
            merge(pack.quests, db.questDao().getAll().map { it.id }.toSet(), { it.id }) { db.questDao().upsert(it.copy(createdAt = now, updatedAt = now)) }
            merge(pack.shop, db.shopItemDao().getAll().map { it.id }.toSet(), { it.id }) { db.shopItemDao().upsert(it.copy(updatedAt = now)) }
            db.gachaMachineDao().getAll().forEach { m ->
                val p = pack.machinePatch[m.id] ?: return@forEach
                db.gachaMachineDao().upsert(m.copy(shortName = m.shortName.ifBlank { p.shortName }, icon = if (m.icon == "gacha" && p.icon.isNotBlank()) p.icon else m.icon, desc = m.desc.ifBlank { p.desc }, updatedAt = now))
            }
            merge(pack.machines, db.gachaMachineDao().getAll().map { it.id }.toSet(), { it.id }) { db.gachaMachineDao().upsert(it.copy(updatedAt = now)) }
            merge(pack.prizes, db.gachaPrizeDao().getAll().map { it.id }.toSet(), { it.id }) { db.gachaPrizeDao().upsert(it.copy(updatedAt = now)) }
            merge(pack.recipes, db.craftRecipeDao().getAll().map { it.id }.toSet(), { it.id }) { db.craftRecipeDao().upsert(it.copy(updatedAt = now)) }
            merge(pack.expeditions, db.expeditionLocationDao().getAll().map { it.id }.toSet(), { it.id }) { db.expeditionLocationDao().upsert(it.copy(updatedAt = now)) }
            merge(pack.fates, db.fateDao().getAll().map { it.id }.toSet(), { it.id }) { db.fateDao().upsert(it.copy(updatedAt = now)) }
            merge(pack.bosses, db.bossDao().getAll().map { it.id }.toSet(), { it.id }) { db.bossDao().upsert(it.copy(updatedAt = now)) }
            merge(pack.wheels, db.wheelDao().getAll().map { it.id }.toSet(), { it.id }) { db.wheelDao().upsert(it.copy(updatedAt = now)) }
            val texts = db.titlePartDao().getAll().map { it.kind + ":" + it.text }.toSet()
            pack.titles.filter { (it.kind + ":" + it.text) !in texts }.forEach { db.titlePartDao().upsert(it.copy(updatedAt = now)); added++ }
            merge(pack.affFolders, db.affirmationFolderDao().getAll().map { it.id }.toSet(), { it.id }) { db.affirmationFolderDao().upsert(it.copy(updatedAt = now)) }
            merge(pack.affirmations, db.affirmationDao().getAll().map { it.id }.toSet(), { it.id }) { db.affirmationDao().upsert(it.copy(updatedAt = now)) }
            merge(pack.chest, db.chestRewardDao().getAll().map { it.id }.toSet(), { it.id }) { db.chestRewardDao().upsert(it.copy(updatedAt = now)) }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, VERSION).apply()
        return added
    }
}
