// File: app/src/main/java/app/everley/lifaos/data/local/entity/V11Entities.kt
package app.everley.lifaos.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** 通用紀錄的種類。每一種都在同一張表，靠 kind 分開；備份、還原、刪除全部自動支援。 */
object Rec {
    // 個人檔案
    const val LOOK = "look"             // 今天的我：一組樣子
    const val PAST = "past"             // 以前的頭像與名字
    const val IDENT = "ident"           // 我的每一個身份
    // 茶話
    const val FORM = "form"             // 形象卡的回答
    const val VOICE = "voice"           // 聲音筆記
    const val HIGHLIGHT = "highlight"   // 精選動態的封面
    const val TEALINE = "tealine"       // 內容庫某一則用過／被退回
    // 照顧自己
    const val SLEEP = "sleep"
    const val ENERGY = "energy"         // 每天的能量檔位（週報用）
    const val LAMP = "lamp"             // 高能量小燈問過的日子
    const val SAFETY = "safety"         // 平安卡
    const val REMIND = "remind"         // 回診與吃藥提醒
    const val CRAVE = "crave"           // 想喝一杯的小船
    const val JAR = "jar"               // 三個小罐子
    const val DAYDONE = "daydone"       // 今天先這樣
    // 畫畫與接案
    const val ARTWORK = "artwork"
    const val BATCH = "batch"
    const val DESIGN = "design"
    const val PHRASE = "phrase"         // 自己存的句子
    const val SOCIALPOST = "socialpost" // 每週一則的發文紀錄
    const val PRACTICE = "practice"     // 三條線練習
    const val COMMX = "commx"           // 委託的時數、語言
    // 遊戲
    const val SCHOOL = "school"         // 學堂重建的房間
    const val DEX = "dex"               // 五本圖鑑
    const val STICKER = "sticker"
    const val ALLY = "ally"             // 共鬥：霖蘅與國王的招式
    const val WISH = "wish"             // 現實裡也想要的家具
    // 學習與日常
    const val EVIDENCE = "evidence"
    const val DREAMHOME = "dreamhome"
    const val SPREAD = "spread"
    const val OUTFIT = "outfit"
    const val MIRROR = "mirror"
    const val CARE = "care"             // 清潔與照顧打卡
    const val CORNER = "corner"         // 五分鐘角落
    const val REPAIR = "repair"
    const val MOMBOX = "mombox"
    const val DUOTASK = "duotask"       // 和弟弟的合作任務
    const val PETREC = "petrec"
    const val FEED = "feed"
    const val REPLYLATER = "replylater"
    const val FRIEND = "friend"
    const val SOCIALCOST = "socialcost"
    const val OCEN = "ocen"             // OC 英文
    const val CAPTURE = "capture"       // 先丟進來
    // 13.1 今天和現實覆寫
    const val TODO = "todo"             // 今天要順手做的小事（data：day 哪一天、time 幾點）
    const val COMBO = "combo"           // 覆寫的組合（data：ids）
    // 13.3 人生管理的抽屜
    const val LIST = "list"             // 一份清單
    const val LISTITEM = "listitem"     // 清單裡的一樣（refId 是清單，state on 是勾了）
    const val ROUTINE = "routine"       // 固定的事（data：every 或 mday、next、last、times）
    const val PAPER = "paper"           // 證件、合約、保固、收據（data：until 到期日、where 放哪裡）
    const val STASH = "stash"           // 東西收在哪裡（body 是哪裡）
    const val GOAL = "goal"             // 大目標（body 一年後的樣子、refId 哪個罐子，data：step 現在的一小步、queue 之後的）
    const val GOALSTEP = "goalstep"     // 走過的一小步
    const val ACHE = "ache"             // 不舒服的紀錄（data：where、how、since）
    const val DOCSAID = "docsaid"       // 醫師說了什麼
    const val GIFT = "gift"             // 送過什麼（refId 是朋友）
    // 13.2 書架
    const val BOOKX = "bookx"           // 一本書讀到第幾頁（id 是 bx_書，data：page、pages、start、done）
    const val READ = "read"             // 讀了一次（refId 書，num 分鐘，num2 頁數）
    const val QUOTE = "quote"           // 抄下來的一句（refId 書，data：page）
    const val PIN = "pin"               // 釘選（refId 是商品 id）
    const val BILL = "bill"             // 固定支出，一筆一筆
    const val PLAN = "plan"             // 前一晚先放好的三件（id 是 plan_日期，data：q 是任務 id）
}

/** 一筆通用紀錄。欄位盡量用得到就用，少見的欄位放在 data。 */
@Serializable
@Entity(tableName = "records")
data class RecordEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val title: String = "",
    val body: String = "",
    val images: List<String> = emptyList(),
    val refId: String = "",
    val tag: String = "",
    val state: String = "",
    val num: Double = 0.0,
    val num2: Double = 0.0,
    val at: String = "",
    val until: String = "",
    val fav: Boolean = false,
    val sortOrder: Int = 0,
    val data: Map<String, String> = emptyMap(),
    val updatedAt: String = "",
) {
    fun d(key: String): String = data[key].orEmpty()
    fun with(vararg pairs: Pair<String, String>): RecordEntity = copy(data = data + pairs)
}

object TeaWho {
    const val ME = "me"; const val HER = "her"; const val MOREL = "np_morel"
    /** 舊版把艾洛當成另一個人時用的代號，只剩清理舊資料會用到 */
    const val ARLO = "np_arlo"
}
object TeaState { const val DRAFT = "draft"; const val LIVE = "live"; const val ARCHIVED = "archived"; const val REJECTED = "rejected" }

/** 茶話的貼文、限時動態與「一起待著」。 */
@Serializable
@Entity(tableName = "social_posts")
data class SocialPostEntity(
    @PrimaryKey val id: String,
    val author: String = TeaWho.ME,
    /** post｜story｜live */
    val kind: String = "post",
    val text: String = "",
    /** pic:檔名｜data:image…｜art:內建插畫 */
    val images: List<String> = emptyList(),
    val place: String = "",
    val mood: String = "",
    val tags: List<String> = emptyList(),
    /** 被標記的 OC、NPC、毛孩名字 */
    val people: List<String> = emptyList(),
    /** 只有文字時的底色 */
    val bg: String = "",
    /** 附帶小卡：種類|標題|內文（塔羅、任務、作品……） */
    val card: String = "",
    /** 投票／問答：第一格是問題，後面是選項 */
    val poll: List<String> = emptyList(),
    val pollMine: Int = -1,
    val pollHers: Int = -1,
    val stickers: List<String> = emptyList(),
    val likedMe: Boolean = false,
    val likedHer: Boolean = false,
    val saved: String = "",
    val highlight: String = "",
    val state: String = TeaState.LIVE,
    /** me｜proxy（代她寫）｜draft（App 擬稿，你點頭） */
    val source: String = "me",
    val lineId: String = "",
    val pinned: Boolean = false,
    val seen: Boolean = true,
    val minutes: Int = 0,
    val at: String = "",
    val expireAt: String = "",
    val updatedAt: String = "",
    /** 我的哪一個身份說的；空白就是艾洛（舊的都是） */
    val asId: String = "",
)

@Serializable
@Entity(tableName = "social_comments")
data class SocialCommentEntity(
    @PrimaryKey val id: String,
    val postId: String,
    val author: String = TeaWho.ME,
    val text: String = "",
    val sticker: String = "",
    val replyTo: String = "",
    val liked: Boolean = false,
    val state: String = TeaState.LIVE,
    val source: String = "me",
    val lineId: String = "",
    val at: String = "",
    val updatedAt: String = "",
    /** 我的哪一個身份說的；空白就是艾洛（舊的都是） */
    val asId: String = "",
)

@Serializable
@Entity(tableName = "social_messages")
data class SocialMessageEntity(
    @PrimaryKey val id: String,
    val author: String = TeaWho.ME,
    val text: String = "",
    val image: String = "",
    val sticker: String = "",
    /** 錄音檔名（voice:xxx） */
    val audio: String = "",
    val seconds: Int = 0,
    /** 分享的貼文 */
    val postId: String = "",
    val reaction: String = "",
    val source: String = "me",
    val seen: Boolean = true,
    val at: String = "",
    val updatedAt: String = "",
    /** 我的哪一個身份說的；空白就是艾洛（舊的都是） */
    val asId: String = "",
)
