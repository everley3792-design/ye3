// File: app/src/main/java/app/everley/lifaos/data/repository/RepoStudy.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.Videos
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** 影片課的紀錄。影片在原本的平台播，這裡只記看到哪裡、寫了什麼。 */
object Vi {
    const val SEEN = "vid_seen"   // id vs_平台-代號：num 看到第幾秒，num2 總長，data：ix 合集第幾支
    const val NOTE = "vid_note"   // refId 平台-代號，num 第幾秒，tag 哪一課
    const val DEAD = "vid_dead"   // id vd_平台-代號：打不開的，自動跳過
    const val OWN = "vid_own"     // 自己貼的：title 標題，refId 哪一課或哪一門自己加的課，data：site code by
    const val COURSE = "own_course" // 自己加的課：title 名字，body 想學會什麼，data：icon color day from
    fun clip(r: RecordEntity) = Videos.Clip(r.refId, r.d("site"), r.d("code"), r.title, r.d("by").ifBlank { "自己加的" }, own = r.id)
    fun dead(l: List<RecordEntity>): Set<String> = l.map { it.id.removePrefix("vd_") }.toSet()
    fun of(lesson: String, own: List<RecordEntity>, dead: List<RecordEntity>): List<Videos.Clip> = own.filter { it.refId == lesson }.sortedBy { it.at }.map(::clip) + Videos.of(lesson, dead(dead))
    /** 停下來問的時間點：短片停兩次，長片每五分鐘一次，十五分鐘就下課 */
    fun stops(len: Int, from: Int): List<Int> = if (len <= 0) emptyList() else if (len <= 1200) listOf(len / 3, len * 2 / 3).filter { it > from + 20 } else listOf(from + 300, from + 600, from + 900).filter { it < len - 30 }
}

/** 複習：上完後隔天、一週、三週、六週各回來一次，一次三題。 */
object Rev {
    val GAP = listOf(1L, 7L, 21L, 42L)
    fun at(r: RecordEntity): LocalDate? {
        r.d("rvnext").takeIf { it.isNotBlank() }?.let { return runCatching { LocalDate.parse(it) }.getOrNull() }
        val n = r.d("rv").toIntOrNull() ?: 0
        val base = TimeUtil.dateOf(r.d("rvb").ifBlank { r.at }) ?: return null
        return GAP.getOrNull(n)?.let(base::plusDays)
    }
    /** 每天最多五課；不到期的課不提前推進。 */
    fun due(l: List<RecordEntity>, d: LocalDate): List<RecordEntity> =
        l.filter { r -> r.state == "done" && at(r)?.let { it <= d } == true && r.d("rvd") != "$d" }
            .sortedWith(compareBy<RecordEntity> { at(it) }.thenBy { it.at }).take(5)
    /** 答不出來，隔天再練；答得出來則從今天起拉長間隔。 */
    fun next(r: RecordEntity, d: LocalDate, correct: Boolean = true): RecordEntity {
        if (r.d("rvd") == "$d") return r
        val stage = (r.d("rv").toIntOrNull() ?: 0).coerceIn(0, GAP.size - 1)
        val newStage = if (correct) (stage + 1).coerceAtMost(GAP.size - 1) else (stage - 1).coerceAtLeast(0)
        val gap = if (correct) GAP[newStage] else 1L
        return r.with("rv" to "$newStage", "rvd" to "$d", "rvnext" to d.plusDays(gap).toString(),
            "rvCorrect" to if (correct) "1" else "0",
            "rvAttempts" to ((r.d("rvAttempts").toIntOrNull() ?: 0) + 1).toString(),
            "rvHits" to ((r.d("rvHits").toIntOrNull() ?: 0) + if (correct) 1 else 0).toString())
            .copy(updatedAt = TimeUtil.nowIso())
    }
}
suspend fun LifaRepository.reviewedGrades(grades: Map<String, Boolean>): Gain? {
    val dao = db.recordDao(); val d = TimeUtil.today()
    var n = 0
    for ((id, correct) in grades) {
        val old = dao.getById("al_$id") ?: continue
        if (old.d("rvd") == "$d") continue
        dao.upsert(Rev.next(old, d, correct))
        deed(app.everley.lifaos.data.content.DeedKind.CLASS,
            "複習：" + old.title + if (correct) "（記得）" else "（明天再練）",
            "academy/lesson-$id", "review:$id")
        n++
    }
    return if (n == 0) null else practiceSkill("sk_write", 4 + n * 3, "複習：$n 課", "review")
}
suspend fun LifaRepository.reviewed(ids: List<String>): Gain? = reviewedGrades(ids.distinct().associateWith { true })

/** 會了、快會了、還沒學到。照這一課考過的分數和複習的次數。 */
enum class Know(val zh: String, val en: String) { YES("會了", "Got it"), NEAR("快會了", "Nearly"), NOT("還沒學到", "Not yet") }
fun know(r: RecordEntity?): Know = when { r == null || r.state != "done" -> Know.NOT; r.num >= 0.8 && (r.d("rv").toIntOrNull() ?: 0) >= 1 || r.num >= 0.95 -> Know.YES; else -> Know.NEAR }

/** 學分：一門課上滿十八節算一學分，只是收藏。 */
const val CREDIT = 18
fun credits(att: List<RecordEntity>): Map<String, Int> = att.filter { it.state == "done" }.groupingBy { it.refId.ifBlank { it.tag } }.eachCount().filterKeys { Academy.course(it) != null }

/** 看電影、打遊戲、讀漫畫也算一節：先拿一個問題，看完交一件小東西。 */
object Media {
    const val KIND = "ac_media"  // title 名字，tag 類型，state now done，body 心得，data：q give
    class Type(val id: String, val zh: String, val en: String, val icon: String, val ask: String, val give: String, val staff: String, val list: List<String>)
    val types = listOf(
        Type("show", "影集", "Series", "play", "光從哪裡來？主色怎麼跟著心情變？", "截一個鏡頭，畫成三個色塊", "art", listOf("奧術 Arcane", "Abstract：設計的藝術")),
        Type("film", "電影", "Films", "image", "這個世界第一次出現時，先給你看什麼？", "畫一格小分鏡", "art", listOf("哈利波特：神秘的魔法石", "魔戒首部曲：魔戒現身", "神隱少女", "狼行者 Wolfwalkers")),
        Type("comic", "漫畫", "Comics", "book", "這一頁的眼睛怎麼走？", "照同樣的格子，換成自己的角色", "art", listOf("藍色時期", "魔法帽的工作室", "葬送的芙莉蓮", "爆漫王。")),
        Type("game", "遊戲", "Games", "gamepad", "它怎麼不用文字教你規則？", "五個新單字，或一條自己的規則", "write", listOf("寶可夢（英文版）", "Stardew Valley（英文版）", "A Short Hike", "Chants of Sennaar", "Pentiment")),
        Type("book", "書", "Books", "scroll", "作者怎麼讓你想翻下一頁？", "一頁筆記，加一個可以偷學的手法", "write", listOf("冰與火之歌", "Color and Light", "Framed Ink", "Understanding Comics")),
        Type("eye", "審美", "Taste", "eye", "為什麼我覺得好看？", "標三個原因：形狀、顏色、情緒各一個", "art", listOf("一件文物", "一張海報", "一個包裝", "一套衣服")),
    )
    fun type(id: String) = types.firstOrNull { it.id == id } ?: types[0]
}

/** 每學期一個大專題：一次用到好幾門課。 */
object Project {
    const val KIND = "ac_proj"   // id pj_學期開始，title，data：第幾步 → 1
    class Plan(val zh: String, val en: String, val steps: List<Pair<String, String>>)
    val plans = listOf(
        Plan("一個完整的原創物種", "One complete original species", listOf("博物學" to "選一種真的動物，列三個為了活下來才有的特徵", "自然" to "決定牠吃什麼、怎麼保暖、怎麼睡", "社會" to "畫出牠住的地方：地形、天氣、鄰居", "角色設計" to "三個剪影，選一個畫成設計圖", "神話學" to "寫一則當地人講的傳說，三句到十句", "英文寫作" to "寫一頁英文設定，給第一次認識牠的人看", "商業" to "定價、授權範圍、一則發售貼文", "放映課" to "三格分鏡：牠第一次出場")),
        Plan("一本自己的小書", "A small book of your own", listOf("英文閱讀" to "選一本喜歡的書，拆開它的第一頁", "國文" to "寫大綱：誰、想要什麼、什麼擋住了", "藝術史" to "選一個畫風當參考，寫下三個特徵", "放映課" to "全書縮圖，一頁一格", "角色設計" to "主角的表情表，六個", "神秘學與巫術" to "一個有出處的符號，藏在畫面裡", "英文寫作" to "每頁一到兩句英文", "會計" to "算出印一本要多少錢，賣多少才打平")),
    )
    fun of(term: app.everley.lifaos.data.content.Campus.Term): Plan = plans[if (term.en == "Second Term" || term.from.monthValue in 4..9) 1 else 0]
}
