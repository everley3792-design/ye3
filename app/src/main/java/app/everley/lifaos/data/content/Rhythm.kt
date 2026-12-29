// File: app/src/main/java/app/everley/lifaos/data/content/Rhythm.kt
package app.everley.lifaos.data.content

/**
 * 一天的作息，分三階段慢慢爬：工作 4 → 6 → 7 小時，晚課 2 → 3 → 4 節。
 * 時間都是分鐘（從零點算）。純計算，不碰資料庫。
 */
object Rhythm {
    /** 階段：上班幾小時、晚課幾節、下班時間 */
    class Stage(val n: Int, val zh: String, val hours: Int, val load: Int, val from: Int, val to: Int, val say: String)
    val stages = listOf(
        Stage(1, "第一階段", 4, 2, 9 * 60 + 30, 14 * 60 + 30, "先把上午和兩節課站穩"),
        Stage(2, "第二階段", 6, 3, 9 * 60 + 30, 16 * 60 + 30, "加上營業時段，課到九點"),
        Stage(3, "第三階段", 7, 4, 9 * 60, 17 * 60, "完整的一天，五點下班後留半小時空白"),
    )
    fun stage(n: Int): Stage = stages[(n - 1).coerceIn(0, 2)]

    /** [kind]：work 工作、class 上課、eat 吃飯、care 照顧、rest 休息。[focus] 是番茄鐘的長度（專注 to 休息）。[key] 是計時器要記到哪裡 */
    class Block(val from: Int, val to: Int, val id: String, val zh: String, val icon: String, val kind: String, val route: String = "", val note: String = "", val focus: Pair<Int, Int>? = null, val key: String = "")

    private fun h(a: Int, m: Int = 0) = a * 60 + m

    /** 那一天的作息。[work] 今天排不排工作；[low] 低電量；[classes] 今天真的要上的課 */
    fun day(stage: Int, work: Boolean, low: Boolean, classes: List<Period>): List<Block> {
        val s = stage(stage); val o = ArrayList<Block>()
        o += Block(h(8), h(8, 20), "wake", "起床、拉開窗簾、喝水", "sun", "care", "body", "早上的藥也在這時候")
        o += Block(h(8, 20), h(8, 45), "bun_am", "兔子：水、牧草、便盆", "rabbit", "care", "pets/today", "看一下食慾和便便")
        o += Block(h(8, 45), if (work && s.n == 3) h(9) else h(9, 30), "breakfast", "早餐", "rice", "eat", "food", "看看現在有什麼")
        if (work && low) o += Block(h(9, 30), h(10, 30), "work_low", "今天只做一件最小的", "leaf", "work", "atelier", "做完就收工", 25 to 5, "art")
        else if (work) {
            if (s.n == 3) o += Block(h(9), h(9, 30), "standup", "晨會：回訊息、定三件事", "chat", "work", "atelier", "訊息只在這裡和營業時段回", 25 to 5, "biz")
            o += Block(h(9, 30), h(12), "make1", "創作一：構思、草稿", "brush", "work", "atelier", "好起步的短番茄", 25 to 5, "art")
        }
        o += Block(h(12), h(12, 30), "walk", "出門走 20 分鐘", "leaf", "rest", "outing", "太熱就在家伸展")
        if (work && !low) {
            o += Block(h(12, 30), h(14, 30), "make2", "創作二：上色、精修", "palette", "work", "atelier", "長一點的專注", 50 to 10, "art")
            if (s.n >= 2) o += Block(h(14, 30), h(16), "open", "營業時段：貼文、回覆、結標、收款", "flag", "work", "atelier/launch", "時間到就關訊息", 25 to 5, "biz")
        }
        o += Block(h(16), h(16, 30), "lunch", "午餐", "rice", "eat", "food", "16:45 前吃完")
        if (work && !low && s.n >= 2) o += Block(h(16, 30), if (s.n == 3) h(17) else h(16, 45), "wrap", "收尾：圖鑑、備份、記帳", "folder", "work", "atelier", if (s.n == 3) "半小時就好" else "十五分鐘就好", if (s.n == 3) 25 to 5 else null, "biz")
        if (work && !low && s.n == 3) o += Block(h(17), h(17, 30), "blank", "留白：什麼都不用做", "cup", "rest")
        o += Block(h(17, 30), h(17, 45), "bun_pm", "兔子放風", "rabbit", "care", "pets/today", "洗澡日順便洗澡")
        if (classes.isNotEmpty()) {
            o += Block(h(17, 45), classes.first().from, "bell", "預備鈴：開書包", "bell", "class", "academy")
            classes.forEach { c -> o += Block(c.from, c.to, "c${c.slot}", c.zh, Campus.icon(c.course), "class", "academy", "第 ${c.slot + 1} 節", 50 to 10, "class:${c.course}") }
            val end = classes.last().to; o += Block(end, end + 10, "book", "放學：聯絡簿三行", "memo", "class", "academy")
        }
        o += Block(h(22, 10), h(22, 30), "bun_night", "兔子：葉菜和清理", "rabbit", "care", "pets/today")
        o += Block(h(22, 30), h(23, 30), "bed", "睡前流程", "moon", "care", "sats", "睡前的藥、關大燈、看 20 分鐘英文書")
        o += Block(h(23, 30), h(24), "sleep", "熄燈", "sleep", "rest", "sats")
        return o.sortedBy { it.from }
    }

    /** 格子小的時候用的短名字 */
    fun short(b: Block): String = when (b.id) { "walk" -> "散步"; "open" -> "營業"; "bed" -> "睡前"; else -> b.zh.split('：', '、').first() }

    /** 現在在哪一段；兩段中間的空檔是 null */
    fun now(l: List<Block>, m: Int): Block? = l.lastOrNull { m in it.from until it.to }
    fun next(l: List<Block>, m: Int): Block? = l.firstOrNull { it.from > m }

    /** 第幾階段待了幾天、最近睡得怎麼樣 → 要不要換。1 升、-1 退、0 不動。睡眠沒記到四天就不建議升。 */
    fun move(stage: Int, days: Int, sleep: List<Double>, lowDays: Int, heed: Boolean): Int = when {
        stage > 1 && (heed || lowDays >= 4) -> -1
        stage < 3 && days >= 14 && !heed && lowDays <= 2 && sleep.size >= 4 && sleep.average() >= 8.0 && sleep.all{it>=7.0} -> 1
        else -> 0
    }

    /** 168：第一餐之後八小時內吃完。過了傍晚才第一次有東西吃，那天就不斷食。 */
    class Fast(val first: Int?, val until: Int?, val off: Boolean, val say: String)
    fun fast(meals: List<Int>, now: Int): Fast {
        val a = meals.minOrNull() ?: return if (now >= h(17)) Fast(null, null, true, "今天到現在還沒吃。不用管斷食，有得吃就先吃。") else if (now >= h(12)) Fast(null, null, false, "還沒吃第一餐。先吃一點，八小時從那一口開始算。") else Fast(null, null, false, "第一餐吃了再開始算八小時。")
        if (a >= h(15)) return Fast(a, null, true, "今天比較晚才吃到，這天不斷食。餓了就吃，明天再照平常的來。")
        val u = (a + 8 * 60).coerceAtMost(h(24)); val left = u - now
        return Fast(a, u, false, when { left > 0 -> "%d:%02d 前可以吃，還有 %s。".format(u / 60, u % 60, if (left >= 60) "${left / 60} 小時 ${left % 60} 分" else "$left 分"); meals.size < 2 -> "今天只吃了一餐，餓的話就吃，不用等到明天。"; else -> "今天的兩餐吃完了。很餓、頭暈或手抖的時候，先吃再說。" })
    }
}
