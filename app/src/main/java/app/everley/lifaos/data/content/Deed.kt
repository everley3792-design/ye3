// File: app/src/main/java/app/everley/lifaos/data/content/Deed.kt
package app.everley.lifaos.data.content

import java.time.LocalDate
import java.time.LocalDateTime

/** 事件簿裡的種類。[life] 是平常的生活；身體和心情另外標記，只在私下用。 */
enum class DeedKind(val label: String, val icon: String, val color: String, val route: String, val private: Boolean = false) {
    READ("閱讀", "book", "#C48D3F", "books"), WORD("英文", "feather", "#5EB9E8", "vocab"), TAROT("塔羅", "cards", "#7F8CE0", "tarot/log"), SPELL("巫術", "wand", "#8E7BEF", "witch/book"),
    TULPA("陪伴", "companion", "#F2A3BE", "tulpa"), TEA("茶話", "teacup", "#4FB3A5", "tea"), TRPG("跑團", "wheel", "#8C8AF0", "dice"), OC("OC", "bulb", "#F7A27C", "oc"),
    ART("畫畫", "palette", "#F08FA8", "art"), JOB("接案", "desk", "#C98F4E", "bounty"), QUEST("任務", "flag", "#3CC7B5", "guild"), FOCUS("專注", "timer", "#F5A44C", "timers"),
    HOME("家裡", "home", "#C98F4E", "house"), PET("毛孩", "paw", "#77C35B", "pets"), OUT("出門", "train", "#6FA3E8", "outing"), PEOPLE("人際", "chat", "#F2A3BE", "people"),
    MONEY("花費", "wallet", "#E3B52E", "wallet"), MAGIC("顯化", "sparkle", "#F2B23A", "override"), GARDEN("花園", "flower", "#6CC97A", "garden"), NOTE("筆記", "memo", "#6FC3C0", "notes"),
    CLASS("上課", "school", "#6FAE9C", "academy"), STUDIO("工作室", "desk", "#D98F3E", "atelier"),
    CARE("照顧自己", "soap", "#4FCBD0", "body", true), SLEEP("睡眠", "sleep", "#8B9DF2", "insight", true), MOOD("心情", "heart", "#5FBF8F", "sanctuary", true), ACHE("不舒服", "drop", "#EF8F9A", "body", true), BOAT("小船", "boat", "#5EB9E8", "boat", true),
}

/** 發生過的一件事 */
class Deed(val at: LocalDateTime, val kind: DeedKind, val title: String, val route: String = kind.route, val ref: String = "", val num: Double = 0.0) { val day: LocalDate get() = at.toLocalDate() }
