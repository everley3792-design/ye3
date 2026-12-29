// File: app/src/main/java/app/everley/lifaos/data/content/MealBook.kt
package app.everley.lifaos.data.content

import app.everley.lifaos.util.FoodFilter

/** 手邊有什麼就配什麼：看蛋白質、菜、主食缺哪一樣，補最省事的。不算熱量，不打分數。 */
object MealBook {
    enum class Part(val zh: String, val icon: String) { PROTEIN("蛋白質", "egg"), VEG("菜或水果", "leaf"), CARB("主食", "rice") }
    class Have(val id: String, val zh: String, val icon: String, val has: Set<Part>, val say: String)
    val have = listOf(
        Have("home", "家裡有飯菜", "rice", setOf(Part.VEG, Part.CARB), "先盛菜，再盛飯。"), Have("box", "帶回來的便當", "onigiri", setOf(Part.PROTEIN, Part.CARB), "菜先吃，飯吃到舒服就停。"),
        Have("store", "只能去超商", "bag", emptySet(), "一樣蛋白質加一樣主食，再拿一份水果。"), Have("burger", "麥當勞", "fries", setOf(Part.PROTEIN, Part.CARB), "雞塊可以不沾醬，飲料換無糖茶或牛奶。"),
        Have("noodle", "只有泡麵", "noodle", setOf(Part.CARB), "湯留一點不喝，調味粉放一半就夠味。"), Have("hot", "拉麵、火鍋、日韓料理", "soup", setOf(Part.PROTEIN, Part.CARB), "照吃。多點一份菜，或多一顆蛋。"),
        Have("pizza", "披薩", "pizza", setOf(Part.PROTEIN, Part.CARB), "照吃。旁邊配一份菜或水果。"), Have("snack", "只剩零食", "popsicle", emptySet(), "可以吃。如果手邊也有蛋白質，就一起配；沒有也不必強迫。"),
        Have("other", "手邊有別的", "rice", emptySet(), "先看看你真的拿得到什麼。可以只記一項，不必湊成完整餐點。"),
    )
    private val fix = mapOf(
        Part.PROTEIN to listOf("加一顆蛋", "喝一盒牛奶", "開一罐鮪魚", "超商雞胸或茶葉蛋", "無糖優格"),
        Part.VEG to listOf("燙一把青菜", "一顆番茄", "一根小黃瓜", "一根香蕉", "超商生菜沙拉", "海帶芽加進湯裡"),
        Part.CARB to listOf("半碗飯", "一個飯糰", "一條地瓜", "兩片吐司"),
    )
    /** 缺的那幾樣，各給兩個補法；忌口的不會出現。[turn] 換一批 */
    fun fill(has: Set<Part>, filter: FoodFilter, turn: Int): List<Pair<Part, List<String>>> = Part.entries.filter { it !in has }.map { k -> val l = fix.getValue(k).filter { !filter.isBlocked(it) }; k to if (l.isEmpty()) emptyList() else List(minOf(2, l.size)) { l[(turn * 2 + it) % l.size] } }
    val drink = listOf("想喝奶茶：換小杯，或半糖以下。", "想喝汽水：無糖的可以。", "先喝半杯水，再決定要不要喝甜的。", "熱的無糖茶，加一片檸檬也很好喝。")
}
