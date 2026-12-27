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
    const val EDITION = 170
    private val list = listOf(
        New("school", "Lifa 學院開學了", "晚上一節課就好：九門學科、考試週、圖書館，霖蘅是你的學姊。缺課能補，考差能重考。", "academy"),
        New("feather", "英文走到 C2", "閱讀、聽力、口說、寫作，加上雅思、托福和英檢的模擬考。", "academy/exam"),
        New("scroll", "請 AI 當教授", "作文和口說交出去，會照評分面向一項一項回你。沒有金鑰也能複製題目去問。", "academy/lab"),
        New("book", "圖書館下載中心", "公版書、有聲書、OpenStax 課本，按一下就存進手機。每一份都寫著出處。", "academy/library"),
        New("star", "高中學力，從零開始", "國文、數學、社會、自然，先看例題、再跟著做、最後自己做。", "academy/course"),
        New("desk", "工作室開張", "今天三件、發售日曆、營收試算、分帳和每週檢討，都在同一張桌上。", "atelier"),
        New("chat", "整個 App 可以換成英文", "設定的外觀裡切換，隨時換回來。你自己寫的字會維持原樣。", "settings"),
        New("check", "做完會告訴你記到哪裡", "讀完一章、上完一課、走完一團，下面會有一張小卡：可以去看，也可以復原。", "today"),
        New("chart", "洞察多了下一步", "看得出來的事，一按就變成任務，或放進明天。", "insight"),
        New("crown", "結團寫進角色的經歷", "戰役可以單獨打包帶走，讀書畫的線能變成影子書。", "dice/camp"),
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
