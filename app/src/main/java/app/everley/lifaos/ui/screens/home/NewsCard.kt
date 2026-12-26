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
import androidx.compose.material3.Text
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
    const val EDITION = 130
    private val list = listOf(
        New("sound", "聽得到了", "點下去都有聲音，每個人說話的聲音也不一樣。音量和音色在這裡調，聽不到會幫你找原因。", "settings/sound"),
        New("person", "你的每一個名字", "平常一個名字，在茶話裡你是艾洛。都是同一個你，護照裡隨時能換、能再加。", "passport"),
        New("teacup", "你可以回的話", "霖蘅的貼文下面放了三句，點一下就是你回的。想自己打也行。", "tea"),
        New("feather", "寫到一半也不怕", "表單、日記、留言滑掉了也會留著，下次打開接著寫。", ""),
        New("compass", "返回真的是返回", "從哪一頁跳過來，按返回就回到哪一頁，停在剛剛看的地方。", ""),
        New("wrench", "哪裡怪怪的", "長按任何一頁最上面的標題，就能把那一頁的狀況傳出去。", "settings"),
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
