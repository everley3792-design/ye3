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
    const val EDITION = 123
    private val list = listOf(
        New("fan", "霖蘅的角落", "她的書桌會慢慢變滿。還有泡茶、共筆手札、課本、八音盒和來電。", "tea/corner"),
        New("tray", "先丟進來", "說一句、打一行、放截圖，之後再分類。別的 App 也能分享進來。", "inbox"),
        New("rice", "今天吃什麼", "照你的力氣、想花的錢和冰箱裡的東西，抽三個給你選。", "food"),
        New("mushroom", "睡眠小燈", "開燈、放下手機，床邊會長蘑菇。中途拿起來也不會少。", "sats/lamp"),
        New("comic", "創作工具箱", "抽配色、四格漫畫框、小說火車、一年的畫冊。", "kit"),
        New("yarn", "OC 關係圖", "拖一條線把兩個人連起來，寫上誰欠誰一杯茶。", "oc/map"),
        New("passport", "物種護照", "選好別人可以做什麼，存成一張公開版給人看。", "oc/species"),
        New("train", "去哪裡", "不用錢又能坐著的地方，還有在自己家住一晚飯店。", "outing"),
        New("camera", "拍照記帳", "收據先拍起來，金額有力氣再補。", "wallet"),
        New("basket", "帶舊貼文進來", "OCircle 或別的社群匯出的檔案，照原本的日期排進茶話。貼上文字也可以。", "tea/import"),
        New("folder", "長按看看", "長按任何一張卡片或 App，會跳出選單，也能放進首頁的資料夾。", ""),
        New("gamepad", "手把和橫放", "接上藍牙手把，方向鍵移動、A 確認、B 返回；把手機轉橫會變成左右兩欄。", "settings"),
        New("grid", "桌面小工具", "霖蘅、今天三件、毛孩清單，在設定裡可以直接放到桌面。", "settings"),
        New("calendar", "日曆會準時叫", "寫了時間的事：毛孩和照顧自己準時叫，其他行程提早一小時。不想要的，在設定關掉。", "calendar"),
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
