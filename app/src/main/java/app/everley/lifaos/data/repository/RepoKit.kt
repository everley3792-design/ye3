// File: app/src/main/java/app/everley/lifaos/data/repository/RepoKit.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil

/** 12.3 用到的紀錄種類。 */
object KitRec {
    const val CONOTE = "conote"       // 共筆手札：你畫一頁，她寫一行
    const val HERWEAR = "herwear"     // 她的衣櫃
    const val LESSON = "lesson"       // 學堂課本讀完的課
    const val OCLINK = "oclink"       // OC 關係線：誰欠誰一杯茶
    const val OCSPOT = "ocspot"       // OC 在關係圖上的位置
    const val PALETTE = "palette"     // 抽到或拍到的配色
    const val COMIC = "comic"         // 四格漫畫
    const val NOVEL = "novel"         // 小說進度
    const val INBOX = "inbox"         // 先丟進來
    const val FRIDGE = "fridge"       // 冰箱
    const val DISH = "dish"           // 吃過的、自己加的菜
    const val PLACE = "place"         // 我會喜歡的地方
    const val STAY = "stay"           // 一日小旅行
    const val LAMP = "nightlamp"      // 睡眠小燈
    const val RECEIPT = "receipt"     // 拍照記帳，金額晚點補
}

/** 做完一件小事的共同獎勵：鈴錢、技能、學堂材料；同一種一天只算一次，之後照樣記錄。 */
suspend fun LifaRepository.kitDone(key: String, bells: Int, skill: String, exp: Int, mat: String, why: String): Gain = db.withTransaction {
    val g = Gain()
    val id = "kit_${key}_${TimeUtil.todayKey()}"
    if (db.recordDao().getById(id) != null) return@withTransaction g
    db.recordDao().upsert(RecordEntity(id, "kitday", tag = key, at = TimeUtil.nowIso()))
    storePlayer(stamp(award(loadPlayer(), loadRules(), bells, 0, g, raw = true), g).bump("kit_$key"))
    if (skill.isNotBlank()) skillGain(skill, exp, why, g)
    if (mat.isNotBlank()) schoolGain(mat, 1, g)
    g
}

/** 學堂課本讀完一課：第一次讀完有紙張和鈴錢，再讀不重複給。 */
suspend fun LifaRepository.lessonDone(id: String, title: String): Gain? = db.withTransaction {
    if (db.recordDao().getById("ls_$id") != null) return@withTransaction null
    val g = Gain()
    db.recordDao().upsert(RecordEntity("ls_$id", KitRec.LESSON, title = title, state = "done", refId = id, at = TimeUtil.nowIso()))
    storePlayer(award(loadPlayer(), loadRules(), 60, 0, g, raw = true).bump("lessons"))
    skillGain("sk_write", 8, title, g)
    schoolGain("study", 2, g)
    if (db.recordDao().getKind(KitRec.LESSON).size % 5 == 0) giveSticker("school", g)
    g
}
