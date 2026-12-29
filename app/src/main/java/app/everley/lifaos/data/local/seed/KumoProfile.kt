package app.everley.lifaos.data.local.seed

import android.content.Context
import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.Subtask
import app.everley.lifaos.data.repository.LifaRepository
import app.everley.lifaos.data.repository.setRhythmMode
import app.everley.lifaos.data.repository.Ac
import app.everley.lifaos.data.content.DawnPlan
import app.everley.lifaos.util.TimeUtil
import org.json.JSONObject

/** Optional local-only asset. Never include the personalized file in the public repository.
 * These migrations only touch exact seeded values; preserve edited records and historical logs.
 */
object KumoProfile {
    suspend fun apply(context: Context, repo: LifaRepository) {
        val db = repo.database; val dao = db.recordDao(); val now = TimeUtil.nowIso()
        db.withTransaction {
            if (dao.getById("kumo_default_roster_v1") == null) {
                db.questDao().getById("q_da_pets")?.takeIf { it.title == "毛孩早晚巡一圈：飼料、水、兔子牧草" }?.let { q ->
                    db.questDao().upsert(q.copy(title = "兔子早晚巡一圈：牧草、水、食慾與便便",
                        subtasks = listOf(Subtask("bun_hay", "補牧草與換水"), Subtask("bun_check", "分別看每隻兔子的食慾與便便"), Subtask("bun_clean", "清潔便盆")), updatedAt = now))
                }
                dao.upsert(RecordEntity("kumo_default_roster_v1", "meta", at = now))
            }
            val raw = runCatching { context.assets.open("personal/profile.json").bufferedReader().use { it.readText() } }.getOrNull() ?: return@withTransaction
            val j = JSONObject(raw)
            if (dao.getById("kumo_english_suggestion_v2") == null && j.optString("englishLevel") in setOf("A2","B1","B2","C1")) {
                val id = "ac_me"; val student = dao.getById(id) ?: RecordEntity(id, id)
                dao.upsert(student.with("enSuggested" to j.optString("englishLevel")).copy(updatedAt = now))
                dao.upsert(RecordEntity("kumo_english_suggestion_v2", "meta", at = now))
            }

            if(dao.getById("kumo_rhythm_suggestion_v1")==null&&DawnPlan.active(j.optString("rhythmMode"))){
                val student=dao.getById(Ac.ME)
                if(student==null||"rhythmMode" !in student.data)repo.setRhythmMode(j.optString("rhythmMode"))
                dao.upsert(RecordEntity("kumo_rhythm_suggestion_v1","meta",at=now))
            }
            if (dao.getById("kumo_personal_profile_v1") != null) return@withTransaction
            val pets = j.optJSONArray("pets")
            val roster = db.petDao().getAll()
            if (pets != null) for (i in 0 until pets.length()) {
                val x = pets.getJSONObject(i)
                val pet = roster.firstOrNull { it.id == x.optString("id") } ?: continue
                // Apply to untouched seeded values, not a replacement for the pet database.
                if (pet.name != x.optString("previousName") || pet.count != x.optInt("previousCount", 1)) continue
                db.petDao().upsert(pet.copy(name = x.optString("name", pet.name), count = x.optInt("count", pet.count).coerceIn(1, 99), note = if (pet.note.isBlank() || pet.isGroup) x.optString("note", pet.note) else pet.note, updatedAt = now))
            }
            val goals = j.optJSONArray("goals")
            if (goals != null) for (i in 0 until goals.length()) {
                val x = goals.getJSONObject(i); val id = "kumo_goal_" + x.getString("id")
                if (dao.getById(id) == null) dao.upsert(RecordEntity(id, Rec.GOAL, x.getString("title"), x.optString("body"),
                    tag = "target", at = now, updatedAt = now, data = mapOf("step" to x.optString("step"))))
            }
            val species = j.optJSONArray("species")
            if (species != null) for (i in 0 until species.length()) {
                val x = species.getJSONObject(i)
                val id = x.getString("id")
                val old = db.speciesDao().getById(id)
                if (old != null && old.name == x.optString("previousName") && old.description == x.optString("defaultText")) {
                    val traits = x.getJSONArray("traits")
                    db.speciesDao().upsert(old.copy(name = x.getString("name"), description = x.getString("description"),
                        traits = (0 until traits.length()).map { traits.getString(it) }, updatedAt = now))
                }
            }
            val refs = j.optJSONArray("references")
            if (refs != null) for (i in 0 until refs.length()) {
                val x = refs.getJSONObject(i)
                val id = "kumo_ref_" + x.getString("id")
                if (dao.getById(id) == null) dao.upsert(RecordEntity(id, "meta", x.getString("name"), x.optString("note"),
                    at = now, updatedAt = now, data = mapOf("url" to x.getString("url"))))
            }
            // Keep the context summary in a private local record; no telemetry, no external calls.
            dao.upsert(RecordEntity("kumo_personal_context_v1", "meta", "個人化生活設定", j.optString("context"), at = now,
                updatedAt = now))
            dao.upsert(RecordEntity("kumo_personal_profile_v1", "meta", at = now))
        }
    }
}
