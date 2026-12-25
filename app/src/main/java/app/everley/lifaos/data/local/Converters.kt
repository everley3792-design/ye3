// File: app/src/main/java/app/everley/lifaos/data/local/Converters.kt
package app.everley.lifaos.data.local

import androidx.room.TypeConverter
import app.everley.lifaos.data.local.entity.BossStep
import app.everley.lifaos.data.local.entity.PerkSpec
import app.everley.lifaos.data.local.entity.RecipeInput
import app.everley.lifaos.data.local.entity.RewardSpec
import app.everley.lifaos.data.local.entity.Subtask
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

/** Room 型別轉換：清單與小物件以 JSON 字串存放在單一欄位。 */
class Converters {
    private fun <T> enc(s: KSerializer<T>, v: T): String = LifaJson.encodeToString(s, v)
    private fun <T> dec(s: KSerializer<T>, v: String, fallback: T): T =
        if (v.isBlank()) fallback else runCatching { LifaJson.decodeFromString(s, v) }.getOrDefault(fallback)

    private val stringList: KSerializer<List<String>> = ListSerializer(String.serializer())
    private val subtaskList: KSerializer<List<Subtask>> = ListSerializer(Subtask.serializer())
    private val bossStepList: KSerializer<List<BossStep>> = ListSerializer(BossStep.serializer())
    private val recipeInputList: KSerializer<List<RecipeInput>> = ListSerializer(RecipeInput.serializer())
    private val rewardList: KSerializer<List<RewardSpec>> = ListSerializer(RewardSpec.serializer())
    private val perkList: KSerializer<List<PerkSpec>> = ListSerializer(PerkSpec.serializer())
    private val intMap: KSerializer<Map<String, Int>> = MapSerializer(String.serializer(), Int.serializer())
    private val doubleMap: KSerializer<Map<String, Double>> = MapSerializer(String.serializer(), Double.serializer())
    private val stringMap: KSerializer<Map<String, String>> = MapSerializer(String.serializer(), String.serializer())

    @TypeConverter fun fromStringList(v: List<String>): String = enc(stringList, v)
    @TypeConverter fun toStringList(v: String): List<String> = dec(stringList, v, emptyList())

    @TypeConverter fun fromSubtasks(v: List<Subtask>): String = enc(subtaskList, v)
    @TypeConverter fun toSubtasks(v: String): List<Subtask> = dec(subtaskList, v, emptyList())

    @TypeConverter fun fromBossSteps(v: List<BossStep>): String = enc(bossStepList, v)
    @TypeConverter fun toBossSteps(v: String): List<BossStep> = dec(bossStepList, v, emptyList())

    @TypeConverter fun fromRecipeInputs(v: List<RecipeInput>): String = enc(recipeInputList, v)
    @TypeConverter fun toRecipeInputs(v: String): List<RecipeInput> = dec(recipeInputList, v, emptyList())

    @TypeConverter fun fromRewards(v: List<RewardSpec>): String = enc(rewardList, v)
    @TypeConverter fun toRewards(v: String): List<RewardSpec> = dec(rewardList, v, emptyList())
    @TypeConverter fun fromPerks(v: List<PerkSpec>): String = enc(perkList, v)
    @TypeConverter fun toPerks(v: String): List<PerkSpec> = dec(perkList, v, emptyList())

    @TypeConverter fun fromIntMap(v: Map<String, Int>): String = enc(intMap, v)
    @TypeConverter fun toIntMap(v: String): Map<String, Int> = dec(intMap, v, emptyMap())

    @TypeConverter fun fromStringMap(v: Map<String, String>): String = enc(stringMap, v)
    @TypeConverter fun toStringMap(v: String): Map<String, String> = dec(stringMap, v, emptyMap())

    @TypeConverter fun fromDoubleMap(v: Map<String, Double>): String = enc(doubleMap, v)
    @TypeConverter fun toDoubleMap(v: String): Map<String, Double> = dec(doubleMap, v, emptyMap())
}
