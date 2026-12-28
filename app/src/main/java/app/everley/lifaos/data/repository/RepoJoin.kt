// File: app/src/main/java/app/everley/lifaos/data/repository/RepoJoin.kt
package app.everley.lifaos.data.repository

import android.content.Context
import app.everley.lifaos.data.local.LifaJson
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil

/** 不同 App 之間自己連起來的事。每一條都能單獨關掉。 */
object Joins {
    class Join(val id: String, val name: String, val about: String, val icon: String)
    val all = listOf(
        Join("read_quest", "讀完一章，閱讀任務自己打勾", "書架 → 任務公會", "book"),
        Join("read_exp", "讀完一章就長技能", "書架 → 技能樹", "tree"),
        Join("words_read", "每背熟十個字，多一篇新讀物", "單字卡 → 閱讀", "cards"),
        Join("camp_oc", "跑團結團，寫進角色的經歷", "骰桌 → OC", "scroll"),
        Join("class_today", "學院的課排進「今天」", "學院 → 今天", "school"),
        Join("studio_today", "發售的每一步排進「今天」", "工作室 → 今天", "flag"),
        Join("sale_light", "開標和結標那天，晚課自動減成兩節", "工作室 → 學院", "flag"),
        Join("class_review", "上過的課隔天、一週、三週、六週回來三題", "學院 → 今天", "refresh"),
        Join("wiki_today", "大百科每天一頁、香草澆水排進「今天」", "大百科 → 今天", "leaf"),
        Join("class_tea", "下課後，霖蘅在茶話問你一個問題。一天最多一次", "學院 → 茶話", "fan"),
        Join("theme_week", "專題週的五天，每天排一小塊", "學院 → 今天", "leaf"),
        Join("alm_today", "半年曆的活動和作業排進「今天」", "年曆 → 今天", "companion"),
        Join("tiny_today", "抽到的小籤排進「今天」", "小籤筒 → 今天", "jar"),
        Join("ask_today", "昨天的課和自己問的題目，隔天回來一次", "學院 → 今天", "bulb"),
        Join("rain_plan", "下雨那天，要在外面做的事多一行室內版", "天氣 → 今天", "rain"),
        Join("class_words", "上完一課，關鍵詞自動變成單字卡", "學院 → 單字卡", "abc"),
        Join("album_art", "作品收進回憶相簿", "作品 → 回憶相簿", "palette"),
        Join("album_date", "約會收進回憶相簿", "茶話 → 回憶相簿", "heart"),
        Join("album_trpg", "跑團的名場面收進回憶相簿", "骰桌 → 回憶相簿", "dice"),
        Join("home_words", "「今天」列出到期的單字、讀到一半的書、快開的團", "各處 → 今天", "sun"),
    )
    /** 預設關著的：會多出很多卡片的那種 */
    private val quiet = setOf("class_words")
    @Volatile private var app: Context? = null
    fun init(c: Context) { app = c.applicationContext }
    private val sp get() = app?.getSharedPreferences("lifa_join", 0)
    val tick = androidx.compose.runtime.mutableIntStateOf(0)
    fun on(id: String): Boolean = sp?.getBoolean(id, id !in quiet) ?: (id !in quiet)
    fun set(id: String, v: Boolean) { sp?.edit()?.putBoolean(id, v)?.apply(); tick.intValue++ }
}

private val READING = Regex("閱讀|看書|讀書|讀.{0,4}(章|頁|本|書)|[Rr]ead")

/** 讀完一章。同一章只算一次；有今天的閱讀任務就順便打勾。 */
suspend fun LifaRepository.chapterDone(bookId: String, ch: Int, name: String): Gain? {
    val dao = db.recordDao(); val id = "bc_${bookId}_$ch"; if (dao.getById(id) != null) return null
    val b = db.bookDao().getById(bookId) ?: return null
    dao.upsert(RecordEntity(id, "bk_ch", name, refId = bookId, num = ch.toDouble(), at = TimeUtil.nowIso(), state = "done"))
    if (Joins.on("read_quest")) db.questDao().getAll().firstOrNull { it.status == QuestStatus.OPEN && READING.containsMatchIn(it.title) && it.subtasks.isEmpty() }?.let { q -> runCatching { completeQuest(q.id) } }
    return if (Joins.on("read_exp")) practiceSkill(if (Regex("[a-zA-Z]{3}").containsMatchIn(b.title)) "sk_lang" else "sk_write", 12) else null
}

/** 結團：故事收好，每個隊員的 OC 多一段經歷。@return 寫進幾個角色 */
suspend fun LifaRepository.campEnd(campId: String, tale: String): Int {
    val dao = db.recordDao(); val c = dao.getById(campId) ?: return 0; val now = TimeUtil.nowIso()
    dao.upsert(c.with("ended" to TimeUtil.todayKey()).copy(state = "over", updatedAt = now))
    dao.upsert(RecordEntity("ts_$campId", "trpg_story", "${c.title}・完結", tale, refId = campId, at = now))
    if (!Joins.on("camp_oc")) return 0
    val party = c.d("party").split(',').filter { it.isNotBlank() }; var n = 0
    dao.getKind("trpg_pc").filter { it.id in party && it.refId.isNotBlank() }.distinctBy { it.refId }.forEach { pc ->
        val oc = db.ocDao().getAll().firstOrNull { it.id == pc.refId } ?: return@forEach
        val x = dao.getKind("oc_more").firstOrNull { it.refId == oc.id } ?: RecordEntity("ocx_${oc.id}", "oc_more", refId = oc.id)
        val line = "${TimeUtil.todayKey().replace("-", "/")}｜走完了「${c.title}」。" + tale.replace("\n", " ").trim().take(120)
        val past = x.d("past").split("\n").filter { it.isNotBlank() && "「${c.title}」" !in it }
        dao.upsert(x.with("past" to (past + line).joinToString("\n")).copy(updatedAt = now)); n++
    }
    return n
}

/** 一場戰役打包成一個檔：戰役、場次、線索、人物、地圖、日誌、隊員卡。 */
object CampPack {
    const val TAG = "lifa-camp"
    @kotlinx.serialization.Serializable class Box(val app: String = TAG, val v: Int = 1, val list: List<RecordEntity>)
    suspend fun pack(repo: LifaRepository, campId: String): String {
        val dao = repo.database.recordDao(); val all = dao.getLight(); val c = all.first { it.id == campId }; val party = c.d("party").split(',').toSet()
        return LifaJson.encodeToString(Box.serializer(), Box(list = listOf(c) + all.filter { it.refId == campId && it.id != campId } + all.filter { it.id in party }.map { it.copy(refId = "") }))
    }
    /** 讀回來：全部換新的編號，不會蓋掉原本的。@return 新戰役的編號 */
    suspend fun open(repo: LifaRepository, text: String): String {
        val box = LifaJson.decodeFromString(Box.serializer(), text); require(box.app == TAG && box.list.isNotEmpty()) { "這不是戰役檔" }
        val ids = box.list.associate { it.id to TimeUtil.newId("cm") }; fun swap(s: String): String = ids.entries.fold(s) { a, (o, n) -> if (o in a) a.replace(o, n) else a }
        val dao = repo.database.recordDao()
        box.list.forEachIndexed { i, r -> dao.upsert(r.copy(id = ids.getValue(r.id), refId = swap(r.refId), images = r.images.filter { it.startsWith("art:") }, data = r.data.mapValues { swap(it.value) }, title = if (i == 0) r.title + "（帶進來的）" else r.title, updatedAt = TimeUtil.nowIso())) }
        return ids.getValue(box.list[0].id)
    }
}

/** 背熟的字：間隔拉到第三格以上 */
suspend fun LifaRepository.knownWords(): Int = db.vocabCardDao().getAll().count { it.box >= 3 }

/** 回憶相簿的其他來源：作品、約會、跑團 */
class Memory(val ref: String, val at: String, val from: String, val open: String, val title: String)
fun memories(art: List<RecordEntity>, dates: List<RecordEntity>, camps: List<RecordEntity>, bits: List<RecordEntity>): List<Memory> {
    val o = ArrayList<Memory>()
    if (Joins.on("album_art")) art.forEach { w -> w.images.firstOrNull { it.isNotBlank() }?.let { o += Memory(it, w.at, "art", "art/${w.id}", w.title) } }
    if (Joins.on("album_date")) dates.filter { it.state == "done" }.forEach { d -> val b = app.everley.lifaos.data.content.LifeBook.pack; val art = b.invites.firstOrNull { it.id == d.refId }?.let { b.byId[it.act]?.art } ?: "tea_two"; o += Memory("art:$art", d.at, "date", "together", d.title) }
    if (Joins.on("album_trpg")) (camps + bits.filter { it.state in setOf("done", "found", "used") }).forEach { c -> c.images.firstOrNull { it.isNotBlank() }?.let { o += Memory(it, c.at, "trpg", "dice/camp", c.title) } }
    return o
}
