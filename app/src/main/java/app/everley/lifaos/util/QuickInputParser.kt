// File: app/src/main/java/app/everley/lifaos/util/QuickInputParser.kt
package app.everley.lifaos.util

/** 全域快速輸入解析結果。 */
sealed interface QuickIntent {
    data class Expense(val note: String, val amount: Long, val category: String, val mood: String) : QuickIntent
    data class Income(val note: String, val amount: Long, val platform: String) : QuickIntent
    data class CompleteQuest(val keyword: String) : QuickIntent
    data class NewMicroQuest(val title: String) : QuickIntent
    data class Search(val text: String) : QuickIntent
}

/**
 * 「奶茶 65」→ 記一筆支出；「+1500 OC 委託」「賣貨便 800」→ 收入；
 * 「完成 喝水」→ 完成（或新增後完成）一個微任務；「任務 洗臉」→ 新增微任務；其餘 → 全域搜尋。
 */
object QuickInputParser {
    private val numberRegex = Regex("""(?<![\d.])(\d{1,7})(?:\s*(?:元|塊|nt\$?|NT\$?))?(?![\d.])""", RegexOption.IGNORE_CASE)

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

    private val incomeHints = listOf("收入", "入帳", "委託", "賣貨便", "duidui", "接案", "定金", "尾款")

    fun parse(raw: String): QuickIntent {
        val text = raw.trim()
        if (text.isEmpty()) return QuickIntent.Search("")

        listOf("完成", "做完", "done ", "✓").firstOrNull { text.startsWith(it, ignoreCase = true) }?.let {
            return QuickIntent.CompleteQuest(text.removePrefix(it).trim().ifEmpty { "小任務" })
        }
        listOf("任務", "待辦", "＋任務", "+任務").firstOrNull { text.startsWith(it, ignoreCase = true) }?.let {
            return QuickIntent.NewMicroQuest(text.removePrefix(it).trim().ifEmpty { "一件小小的事" })
        }

        val m = numberRegex.find(text) ?: return QuickIntent.Search(text)
        val amount = m.groupValues[1].toLongOrNull() ?: return QuickIntent.Search(text)
        val note = text.removeRange(m.range).replace("+", "").trim().ifEmpty { "快速記帳" }
        val isIncome = text.startsWith("+") || incomeHints.any { text.contains(it, ignoreCase = true) }
        if (isIncome) {
            val platform = when {
                text.contains("賣貨便") -> "賣貨便"
                text.contains("duidui", ignoreCase = true) -> "duidui"
                else -> ""
            }
            return QuickIntent.Income(note, amount, platform)
        }
        val category = categoryKeywords.firstOrNull { (_, kws) -> kws.any { note.contains(it) } }?.first ?: "其他支出"
        return QuickIntent.Expense(note, amount, category, "平穩")
    }
}
