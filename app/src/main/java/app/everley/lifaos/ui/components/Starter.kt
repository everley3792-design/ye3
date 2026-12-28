// File: app/src/main/java/app/everley/lifaos/ui/components/Starter.kt
package app.everley.lifaos.ui.components

import androidx.compose.runtime.compositionLocalOf
import app.everley.lifaos.data.local.entity.BossEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.KitRec
import app.everley.lifaos.data.repository.Of
import app.everley.lifaos.data.repository.Wk
import app.everley.lifaos.util.TimeUtil

/** 空白頁的範例：放進一份真的可以改的，名字前面都有「例：」，改掉或丟掉都行。 */
val LocalStarter = compositionLocalOf<((String) -> Unit)?> { null }

object Starter {
    /** 每一頁各放什麼。全部是一般的資料，和自己新增的一模一樣 */
    fun of(id: String): List<Any> {
        val now = TimeUtil.nowIso(); val d = TimeUtil.today(); fun n(p: String) = TimeUtil.newId(p)
        fun r(p: String, kind: String, title: String, body: String = "", tag: String = "", vararg kv: Pair<String, String>) = RecordEntity(n(p), kind, "例：$title", body, tag = tag, at = now, updatedAt = now, data = mapOf(*kv))
        return when (id) {
            "paper" -> listOf(r("pa", Rec.PAPER, "冷氣保固卡", "師傅的電話寫在背面", "保固", "until" to d.plusDays(300).toString(), "where" to "書桌第二格抽屜"))
            "goal" -> listOf(r("gl", Rec.GOAL, "第一本作品集", "翻開就知道我喜歡畫什麼，二十頁，薄薄的。", "target", "step" to "選出三張最喜歡的圖", "queue" to "決定紙的大小\n排一次順序\n寫一頁自我介紹"))
            "stash" -> listOf(r("sh", Rec.STASH, "備用鑰匙", "玄關第二格抽屜，鐵盒裡"))
            "list" -> { val l = r("ls", Rec.LIST, "出門畫圖要帶的", tag = "bag"); listOf<Any>(l) + listOf("平板和充電線", "水", "薄外套", "耳機").mapIndexed { i, t -> RecordEntity(n("li"), Rec.LISTITEM, t, refId = l.id, sortOrder = i, at = now, updatedAt = now) } }
            "friend" -> listOf(r("fd", Rec.FRIEND, "一起畫畫的朋友", "喜歡貓和安靜的店，不喜歡臨時改時間", "", "last" to "上次聊到想去看一個展", "ask" to "後來有去嗎？", "line" to "見面最多兩小時"))
            "cloth" -> listOf(r("cl", Rec.OUTFIT, "最常穿的黑外套", "口袋很深", "item", "type" to "外套", "vibes" to "中性、帥", "warm" to "涼"))
            "client" -> listOf(r("cl", "client", "買過一隻的客人", "喜歡冷色和有角的角色", "", "where" to "賣貨便", "pay" to "轉帳", "care" to "通常晚上回訊息"))
            "novel" -> listOf(r("nv", KitRec.NOVEL, "燈塔的故事", "第一句：燈塔的燈壞掉那天，海反而亮了起來。"))
            "asset" -> listOf(r("as", Of.ASSET, "水彩感的筆刷", "作者的網站，買的那天收過一封信", "筆刷", "use" to "可以商用"))
            "nature" -> listOf(r("nn", Wk.NOTE, "像是酢漿草", "三片心形的葉子，傍晚會合起來。\n旁邊有兩隻螞蟻。", "", "guess" to "為什麼太陽下山就合起來？", "size" to "大約 2 公分", "weather" to "陰、24 度"))
            "herb" -> listOf(RecordEntity(n("hb"), Wk.HERB, "薄荷", at = now, until = now, updatedAt = now, data = mapOf("days" to "2")))
            "boss" -> listOf(BossEntity(id = n("bs"), name = "例：整理舊檔案的泥怪", desc = "一次專注十分鐘，慢慢磨", hpMax = 60, hp = 60))
            "place" -> listOf(r("place", KitRec.PLACE, "離家最近的圖書館", "靠窗那排最安靜", "", "tags" to "不用錢、有冷氣、可以坐著", "hours" to "週一休館"))
            else -> emptyList()
        }
    }
}
