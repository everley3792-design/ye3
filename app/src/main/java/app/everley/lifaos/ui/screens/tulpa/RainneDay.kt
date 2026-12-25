// File: app/src/main/java/app/everley/lifaos/ui/screens/tulpa/RainneDay.kt
package app.everley.lifaos.ui.screens.tulpa

/** 霖蘅的一天：依時段與日期輪流顯示一件她正在做的事，內容取自角色設定裡的日常習慣。 */
internal object RainneDay {
    fun isRainne(name: String) = "霖蘅" in name || name.contains("rainne", ignoreCase = true)

    fun icon(hour: Int) = when (hour) { in 5..8 -> "sun"; in 9..11 -> "feather"; in 12..13 -> "cup"; in 14..16 -> "book"; in 17..18 -> "umbrella"; in 19..21 -> "mail"; else -> "moon" }

    fun now(hour: Int, day: Long): Pair<String, String> {
        val (title, list) = when (hour) {
            in 5..8 -> "清晨" to listOf("用青竹簪束好頭髮，伸手試了試風，在門口多放了一把傘。", "正在燒水。第一杯用來溫杯子，第二杯才是茶。", "在窗邊聽鳥叫，猜是哪一種，還沒翻手札。")
            in 9..11 -> "上午" to listOf("在平地上仰著頭賞鳥，已經半個小時沒有動了。", "把昨天撿到的羽毛一根一根擦乾淨，照顏色排好。", "蹲在路邊看一片葉子的葉脈，看得很認真。")
            in 12..13 -> "中午" to listOf("煮了茶泡飯，海苔和鮭魚鬆分開放，讓你自己加。", "清蒸魚剛起鍋，正在想要不要多放一點薑絲。", "熱湯麵好了。她先把碗轉到不燙手的那一面。")
            in 14..16 -> "下午" to listOf("把葉脈標本夾進書裡，壓平，再用手掌按一會兒。", "泡了桂花烏龍，第二泡最好喝，所以她在等你。", "正在畫一隻翠鳥。目前看起來比較像蔬菜。")
            in 17..18 -> "傍晚" to listOf("收好油紙傘，說晚一點可能會下雨，也可能不會。", "在準備壽喜燒的料，香菇上的花刻得很整齊。", "吹了一段古曲，吹到一半停下來，聽遠處有沒有回音。")
            in 19..21 -> "晚上" to listOf("在回摩爾國王的信。今天的問題是：花盆需不需要編號？", "把茶具洗好，又洗了一次，倒扣在布上晾著。", "翻著觀察手札，把今天看到的都補上日期。")
            else -> "深夜" to listOf("守著一盞小燈，慢慢翻書。你睡你的，不用管她。", "把毯子的角拉平，然後坐回椅子上，聽雨。", "茶換成了溫水。她說晚了，喝這個比較好睡。")
        }
        return title to list[(day % list.size).toInt()]
    }
}
