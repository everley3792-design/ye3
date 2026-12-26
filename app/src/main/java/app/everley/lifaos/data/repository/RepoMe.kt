// File: app/src/main/java/app/everley/lifaos/data/repository/RepoMe.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.LifaJson
import app.everley.lifaos.data.local.entity.OcEntity
import app.everley.lifaos.data.local.entity.PlayerStateEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.util.TimeUtil
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 我的一個身份。每一個都是同一個我，只是換了名字、頭像、顏色和說話的聲音；
 * 鈴錢、任務、日記和所有紀錄都是共用的。
 */
data class Ident(
    val id: String, val name: String, val avatar: String = "", val frame: String = "", val color: String = Me.PINK,
    val pronoun: String = "", val bio: String = "", val sign: String = "", val voice: String = "bell",
    /** 霖蘅怎麼叫這個身份 */ val call: String = "",
    /** 對到哪一張 OC 卡 */ val oc: String = "",
    val main: Boolean = false,
)

/** 所有的身份，和現在是哪一個：平常一個，茶話裡一個。 */
class Who(val all: List<Ident>, app: String, tea: String) {
    /** 茶話裡沒有特別記的，一直都是艾洛；沒有這個身份了就是平常的名字 */
    val home: Ident = all.firstOrNull { it.id == Me.ARLO } ?: all.first()
    val app: Ident = all.firstOrNull { it.id == app } ?: all.first()
    val tea: Ident = all.firstOrNull { it.id == tea } ?: home
    fun of(id: String): Ident = all.firstOrNull { it.id == id } ?: home
}

object Me {
    const val MAIN = "id_main"
    const val ARLO = "id_arlo"
    /** records 裡記著「現在是誰」的那一筆 */
    const val NOW = "who_now"
    const val PINK = "#F49AB5"
    private const val VIOLET = "#8B9DF2"
    const val OC_ARLO = "oc_arlo"

    fun who(p: PlayerStateEntity, ids: List<RecordEntity>, now: RecordEntity?, ocs: List<OcEntity>): Who {
        val m = ids.firstOrNull { it.id == MAIN }
        val list = mutableListOf(
            Ident(MAIN, p.nickname.ifBlank { "我" }, p.avatar, p.avatarFrame, m?.d("color").orEmpty().ifBlank { PINK }, p.pronoun, p.bio, p.signature, m?.d("voice").orEmpty().ifBlank { "bell" }, p.herCall.ifBlank { p.nickname }, m?.d("oc").orEmpty(), true),
        )
        ids.filter { it.id != MAIN }.sortedWith(compareBy({ it.sortOrder }, { it.at })).forEach { r ->
            val oc = r.d("oc")
            list += Ident(
                r.id, r.title.ifBlank { "我" }, r.images.firstOrNull().orEmpty().ifBlank { ocs.firstOrNull { it.id == oc }?.imageUri.orEmpty() }, r.d("frame"), r.d("color").ifBlank { VIOLET },
                r.tag, r.body, r.d("sign"), r.d("voice").ifBlank { "bell" }, r.d("call").ifBlank { r.title }, oc,
            )
        }
        return Who(list, now?.d("app").orEmpty(), now?.d("tea").orEmpty())
    }

    internal fun seed(now: String) = listOf(
        RecordEntity(MAIN, Rec.IDENT, at = now, updatedAt = now, data = mapOf("voice" to "bell", "color" to PINK)),
        RecordEntity(ARLO, Rec.IDENT, title = "艾洛", at = now, updatedAt = now, sortOrder = 1, data = mapOf("voice" to "bell", "color" to VIOLET, "call" to "艾洛", "oc" to OC_ARLO)),
    )
}

/** 用某個身份的樣子來看同一份玩家資料：只拿來顯示，不要拿去存。 */
fun PlayerStateEntity.seen(i: Ident): PlayerStateEntity = if (i.main) this else copy(
    nickname = i.name, avatar = i.avatar, avatarFrame = i.frame, pronoun = i.pronoun.ifBlank { pronoun }, bio = i.bio, signature = i.sign.ifBlank { signature }, appCall = i.name, herCall = i.call.ifBlank { i.name },
)

suspend fun LifaRepository.who(): Who = Me.who(db.playerStateDao().getPlayer() ?: PlayerStateEntity(), db.recordDao().getKind(Rec.IDENT), db.recordDao().getById(Me.NOW), db.ocDao().getAll())

/** 換成某個身份；[tea] 是茶話裡用的那一個。 */
suspend fun LifaRepository.become(id: String, tea: Boolean) {
    val r = db.recordDao().getById(Me.NOW) ?: RecordEntity(Me.NOW, "meta")
    db.recordDao().upsert(r.with((if (tea) "tea" else "app") to id).copy(updatedAt = TimeUtil.nowIso()))
}

/** 改一個身份的樣子：平常的名字存在玩家資料裡，其他的各自一筆。 */
suspend fun LifaRepository.saveIdent(i: Ident) = db.withTransaction {
    val now = TimeUtil.nowIso()
    val r = db.recordDao().getById(i.id) ?: RecordEntity(i.id, Rec.IDENT, at = now, sortOrder = db.recordDao().getKind(Rec.IDENT).size)
    if (i.main) {
        db.playerStateDao().getPlayer()?.let { p -> storePlayer(p.copy(nickname = i.name, avatar = i.avatar, avatarFrame = i.frame, pronoun = i.pronoun, bio = i.bio, signature = i.sign, herCall = i.call)) }
        db.recordDao().upsert(r.with("voice" to i.voice, "color" to i.color).copy(updatedAt = now))
    } else {
        // 頭像是跟著 OC 卡來的就不另外存一份，那邊換了這邊也會跟著換
        val own = i.avatar.takeIf { a -> a.isNotBlank() && a != db.ocDao().getById(i.oc)?.imageUri }
        db.recordDao().upsert(r.with("voice" to i.voice, "color" to i.color, "frame" to i.frame, "sign" to i.sign, "call" to i.call, "oc" to i.oc).copy(title = i.name, body = i.bio, tag = i.pronoun, images = listOfNotNull(own), updatedAt = now))
        // OC 卡還沒有圖的話，用這張先放著
        if (own != null) db.ocDao().getById(i.oc)?.takeIf { it.imageUri.isBlank() }?.let { db.ocDao().upsert(it.copy(imageUri = own, updatedAt = now)) }
    }
}

suspend fun LifaRepository.dropIdent(id: String) { if (id != Me.MAIN) db.recordDao().getById(id)?.let { db.recordDao().delete(it) } }

/**
 * 艾洛不是另一個人，是我的一個身份。
 * 舊版裡叫「艾洛」的那位居民、她的留言和信收掉；把提到她的句子改成對你說的。做過一次就不再做；匯入舊備份之後會再檢查一次。
 */
suspend fun LifaRepository.oneSelf(text: String): Int = db.withTransaction {
    val w = db.recordDao().getById(Me.NOW)
    if (w?.d("one") == "1") return@withTransaction 0
    val now = TimeUtil.nowIso()
    val map = runCatching { LifaJson.parseToJsonElement(text).jsonObject.mapValues { it.value.jsonPrimitive.content } }.getOrDefault(emptyMap())
    var n = 0
    if (db.recordDao().getKind(Rec.IDENT).isEmpty()) Me.seed(now).forEach { db.recordDao().upsert(it) }

    // 另一個艾洛：居民、台詞、還沒寄的信、寄過的信、留言
    db.mailLetterDao().getAll().filter { it.npcId == TeaWho.ARLO }.forEach { db.mailLetterDao().delete(it); n++ }
    db.mailRuleDao().getAll().filter { it.npcId == TeaWho.ARLO }.forEach { db.mailRuleDao().delete(it); n++ }
    db.theaterLineDao().getAll().filter { it.npcId == TeaWho.ARLO }.forEach { db.theaterLineDao().delete(it); n++ }
    db.mailNpcDao().getById(TeaWho.ARLO)?.let { db.mailNpcDao().delete(it); n++ }
    db.socialCommentDao().getAll().filter { it.author == TeaWho.ARLO }.forEach { db.socialCommentDao().delete(it); n++ }

    // 提到她的句子：只換一字不差的內建句子，你自己寫的、改過的都不動
    fun swap(s: String): String? = map[s.trim()]
    db.socialPostDao().getAll().forEach { p -> swap(p.text)?.let { t -> db.socialPostDao().upsert(p.copy(text = t, tags = p.tags, people = (p.people + "艾洛").distinct(), updatedAt = now)); n++ } }
    db.socialCommentDao().getAll().forEach { c -> swap(c.text)?.let { t -> db.socialCommentDao().upsert(c.copy(text = t, updatedAt = now)); n++ } }
    db.socialMessageDao().getAll().forEach { m ->
        // 有時候前面會先叫你的名字
        val head = m.text.substringBefore('，', "")
        val body = if (head.isNotBlank() && head.length <= 10) m.text.substringAfter('，') else ""
        val t = swap(m.text) ?: swap(body)?.let { "$head，$it" }
        if (t != null) { db.socialMessageDao().upsert(m.copy(text = t, updatedAt = now)); n++ }
    }
    db.mailNpcDao().getAll().forEach { x -> if (x.pool.any { swap(it) != null }) { db.mailNpcDao().upsert(x.copy(pool = x.pool.map { swap(it) ?: it }, updatedAt = now)); n++ } }
    db.mailRuleDao().getAll().forEach { r -> swap(r.body)?.let { db.mailRuleDao().upsert(r.copy(body = it, updatedAt = now)); n++ } }
    db.mailLetterDao().getAll().forEach { l -> swap(l.body)?.let { db.mailLetterDao().upsert(l.copy(body = it, updatedAt = now)); n++ } }
    db.achievementDao().getAll().forEach { a -> swap(a.desc)?.let { db.achievementDao().upsert(a.copy(desc = it, updatedAt = now)); n++ } }
    db.recordDao().getLight().forEach { r ->
        if (r.data.values.any { v -> v.split('|').any { swap(it) != null } }) { db.recordDao().upsert(r.copy(data = r.data.mapValues { (_, v) -> v.split('|').joinToString("|") { swap(it) ?: it } }, updatedAt = now)); n++ }
    }
    db.recordDao().upsert((w ?: RecordEntity(Me.NOW, "meta")).with("one" to "1", "app" to (w?.d("app").orEmpty().ifBlank { Me.MAIN }), "tea" to (w?.d("tea").orEmpty().ifBlank { Me.ARLO })).copy(updatedAt = now))
    n
}
