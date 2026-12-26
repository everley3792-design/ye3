// File: app/src/main/java/app/everley/lifaos/util/QuickInputParser.kt
package app.everley.lifaos.util

/** 一筆花費最像哪一類。一句話的部分在 [SayIt]。 */
object QuickInputParser {
    private val categoryKeywords: List<Pair<String, List<String>>> = listOf(
        "毛孩飼料" to listOf("飼料", "牧草", "罐罐", "貓糧", "狗糧", "零食條", "提摩西"),
        "貓砂墊料" to listOf("貓砂", "墊料", "尿布墊"),
        "毛孩醫療" to listOf("獸醫", "驅蟲", "疫苗", "心絲蟲", "藥"),
        "繪畫材料" to listOf("筆", "紙", "繪圖", "顏料", "繪板", "素材"),
        "水晶週邊" to listOf("水晶", "週邊", "周邊", "壓克力", "吊飾"),
        "快樂零食" to listOf("奶茶", "冰砂", "巧克力", "餅乾", "零食", "汽水", "冰淇淋", "紅茶", "飲料", "雪藏"),
        "餐飲" to listOf("拉麵", "便當", "火鍋", "披薩", "麥當勞", "肯德基", "鹹酥雞", "吐司", "湯包", "生魚片", "泡麵", "午餐", "晚餐", "早餐"),
        "交通" to listOf("公車", "捷運", "火車", "高鐵", "計程車", "油錢"),
        "生活用品" to listOf("洗髮", "沐浴", "衛生紙", "濕紙巾", "牙膏", "乾洗髮", "漱口水"),
    )

    /** 這筆花費最像哪一類。 */
    fun categoryOf(note: String): String = categoryKeywords.firstOrNull { (_, kws) -> kws.any { note.contains(it, ignoreCase = true) } }?.first ?: "其他支出"
}
