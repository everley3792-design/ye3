// File: app/src/main/java/app/everley/lifaos/ui/screens/home/NewsCard.kt
package app.everley.lifaos.ui.screens.home

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.theme.LifaTheme

private class New(val icon: String, val title: String, val sub: String, val route: String)

/** 更新之後多了什麼：一次只介紹一個，看過就換下一個，隨時可以全部收起來。 */
object News {
    /** 內容換新的時候加一 */
    const val EDITION = 220
    private val list = listOf(
        New("leaf", "秋季的課都寫好了", "九月換五門新的核心課：化學、預備微積分、公民、英文 12 和國文。選修多了心理學、動物行為、個體經濟和創業，八月中就能選。", "academy/course"),
        New("crown", "學力鑑定照簡章補齊", "自然多了生活科技，模擬考不再出地球科學；國文補了十五篇古文，社會和數學也補了洞。", "academy/ged"),
        New("sparkle", "字放大也不會被切掉", "標題會自己縮小，技能樹排得整齊，開關整列都能點，朗讀螢幕也說得出名字。", "settings"),
        New("flag", "做完的事，任務自己打勾", "上完一課、交了作業、工作室收工，公會裡對得上的任務會自己往前。每週還有一張學院和工作的看板。", "guild/week"),
        New("book", "閱讀器更順手", "頁尾寫著這章還剩幾分鐘。跳走之後可以回到剛才的地方，也能用音量鍵翻頁。", "books"),
        New("jar", "小籤筒會教你怎麼做", "每一張都有兩三步，也有帶你去的地方。聚餐那張附了三十張話題卡。", "tiny"),
        New("sparkle", "整個 App 打磨過一次", "卡片會慢慢長大，清單上下柔柔淡出，文字換行不再剩一個字。任務只留時間和獎勵，其他按「更多」。", "guild"),
        New("school", "學院換成真的高中", "五門核心、八門選修，整整十六週的課。作業、週小考、期中期末都有日期，第一學期只分過與不過。", "academy"),
        New("calendar", "全部排在同一條時間線", "課、作業、考試、委託、發售、繳費和年曆，日曆、首頁和「今天」看到的是同一份。", "calendar"),
        New("teacup", "茶話裡多了同學", "霖蘅會問你今天的課，同學也會貼文。信件、相簿和一起走過的紀錄都收進「我們的書」。", "tea/ours"),
        New("compass", "島、學校和仙境變成同一張地圖", "霖蘅在哪裡、誰在旁邊，點一下就走過去。", "tea"),
        New("sun", "今天先看三件", "現在這一件、要緊的三件，其他收成一行。星期日會多一張「下週先看這裡」。", "today"),
        New("refresh", "複習只有一輪", "錯題、舊課、自己問的和單字排在一起，做完就沒有了。", "academy/review"),
        New("companion", "年曆排到十二月", "一百二十一件事，十月和十二月各有一個仙境週。", "almanac"),
        New("compass", "第一次會有人帶路", "選課、接案、考試週和發售，一次只講一步，做到了自己往下走。", "bounty"),
        New("door", "學校有一條走廊", "先分宿舍，再看公布欄、每週一期的鐘樓報、導師的信，還有置物櫃裡同學留的紙條。", "academy/hall"),
        New("person", "學生證和年鑑", "換上照片，翻過來看背面。學期最後兩週，同學會來簽名。", "academy/keep"),
        New("gear", "找得到的地方變少了", "每一區最多五個入口，其他收在裡面一層。用過的都還在，搜尋也找得到。", "settings"),
    )
    val size get() = list.size
    internal fun iconAt(i: Int) = list[i].icon
    internal fun titleAt(i: Int) = list[i].title
    internal fun subAt(i: Int) = list[i].sub
    internal fun routeAt(i: Int) = list[i].route

    private fun prefs(c: Context) = c.getSharedPreferences("lifa_news", Context.MODE_PRIVATE)
    /** 看到第幾個；第一次安裝的人不用看「多了什麼」。 */
    fun at(c: Context): Int {
        val p = prefs(c)
        if (p.getInt("edition", 0) != EDITION) {
            val fresh = runCatching { c.packageManager.getPackageInfo(c.packageName, 0).let { it.firstInstallTime == it.lastUpdateTime } }.getOrDefault(true)
            p.edit().putInt("edition", EDITION).putInt("at", if (fresh) list.size else 0).apply()
        }
        return p.getInt("at", 0)
    }
    fun put(c: Context, i: Int) { at(c); prefs(c).edit().putInt("at", i.coerceIn(0, list.size)).apply() }
}

@Composable
fun NewsCard(scope: AppScope) {
    val ctx = LocalContext.current
    val p = LifaTheme.colors
    val motion = LifaTheme.motion.enabled
    var i by remember { mutableIntStateOf(News.at(ctx)) }
    if (i >= News.size) return
    fun to(n: Int) { News.put(ctx, n); i = n }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(p.mix(p.star, 0.3f)).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("新來的東西", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.weight(1f))
            Text("${i + 1}/${News.size}", style = MaterialTheme.typography.labelMedium, color = p.ink2)
            LifaIcon("x", "全部收起來", Modifier.padding(start = 6.dp).clip(CircleShape).clickable(role = Role.Button) { SoundFx.play(Cue.SHEET_DOWN); to(News.size) }.padding(10.dp), size = 13.dp, tint = p.ink3)
        }
        AnimatedContent(i, transitionSpec = { if (!motion) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None else (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut()) }, label = "news") { k ->
            if (k < News.size) Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(62.dp).clip(RoundedCornerShape(22.dp)).background(p.surface), contentAlignment = Alignment.Center) { LifaIcon(News.iconAt(k), null, size = 40.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(News.titleAt(k), style = MaterialTheme.typography.titleLarge, color = p.ink); Text(News.subAt(k), style = MaterialTheme.typography.bodySmall, color = p.ink2) }
            }
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val route = News.routeAt(i)
            if (route.isNotBlank()) NookButton("去看看", { val r = route; to(i + 1); scope.open(r) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "chev")
            NookButton(if (i == News.size - 1) "都看完了" else "下一個", { to(i + 1) }, Modifier.weight(1f), kind = ButtonKind.SOFT)
        }
    }
}
