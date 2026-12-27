// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/MealTab.kt
package app.everley.lifaos.ui.screens.daily

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.content.MealBook
import app.everley.lifaos.data.content.Rhythm
import app.everley.lifaos.data.repository.MEAL
import app.everley.lifaos.data.repository.Ry
import app.everley.lifaos.data.repository.mealAdd
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.QuickItem
import app.everley.lifaos.ui.components.ToggleRow
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rememberMinute
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.FoodFilter
import app.everley.lifaos.util.TimeUtil

/** 這一餐：手邊有什麼就配什麼，順便看今天的八小時到幾點。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MealTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val t = rememberMinute(); val ry = Ry.of(vm.recs("meta")); val fasting = ry.d("fast") != "0"
    val today = vm.recs(MEAL).filter { TimeUtil.dateOf(it.at) == t.toLocalDate() }.sortedBy { it.at }; val mins = today.mapNotNull { r -> TimeUtil.parse(r.at)?.atZone(TimeUtil.zone)?.let { it.hour * 60 + it.minute } }; val w = Rhythm.fast(mins, t.hour * 60 + t.minute)
    val foods = vm.rows("excludedFoods") { it.excludedFoodDao().observeAll() }; val filter = remember(foods) { FoodFilter(foods) }
    var id by rememberSaveable { mutableStateOf("") }; var has by remember(id) { mutableStateOf(MealBook.have.firstOrNull { it.id == id }?.has.orEmpty()) }; var turn by rememberSaveable { mutableIntStateOf(0) }; val h = MealBook.have.firstOrNull { it.id == id }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "win") {
            LifaCard(accent = if (!fasting || w.off) p.leaf else p.star) {
                Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("clock", null, size = 34.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(if (!fasting) "照三餐吃" else if (w.off) "今天不斷食" else "今天的八小時", style = MaterialTheme.typography.titleLarge, color = p.ink); Text(if (fasting) w.say else "早餐、午餐、晚餐都可以吃。想回到 168 再打開。", style = MaterialTheme.typography.bodyMedium, color = p.ink2) } }
                ToggleRow("168 斷食", fasting, { v -> vm.save(ry.with("fast" to if (v) "1" else "0", "stage" to "${Ry.stage(ry)}")) }, Modifier.padding(top = 6.dp), subtitle = "忍一整天、然後一次吃很多的話，先關掉，照三餐吃", icon = "clock")
                if (fasting && ry.d("fastok") != "1") { Text("要隨餐或睡前吃的藥，照開藥醫師說的吃，不用配合斷食。開始之前先跟醫師說一聲。", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp)); NookButton("知道了", { vm.save(ry.with("fastok" to "1", "stage" to "${Ry.stage(ry)}")) }, Modifier.padding(top = 6.dp), kind = ButtonKind.GHOST, small = true) }
            }
        }
        item(key = "have") {
            LifaCard {
                Text("現在有什麼？", style = MaterialTheme.typography.titleLarge, color = p.ink)
                FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { MealBook.have.forEach { x -> Chip(x.zh, x.id == id, { id = if (x.id == id) "" else x.id; turn = 0 }, icon = x.icon) } }
                if (h != null) {
                    Text(h.say, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 14.dp))
                    Hint("這一餐已經有的，點亮它", Modifier.padding(top = 12.dp, bottom = 6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { MealBook.Part.entries.forEach { k -> Chip(k.zh, k in has, { has = if (k in has) has - k else has + k }, icon = k.icon) } }
                    val lack = MealBook.fill(has, filter, turn)
                    if (lack.isEmpty()) Text("三樣都有了，這樣就很好。", style = MaterialTheme.typography.bodyLarge, color = p.inkOf(p.leaf), modifier = Modifier.padding(top = 12.dp))
                    else Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { lack.forEach { (k, l) -> Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(k.icon, null, size = 24.dp); Text("${k.zh}：${l.joinToString("，或")}", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } } }
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("吃了", { val n = h.zh; val k = has.map { it.zh }; vm.act("吃飯了", "rice") { mealAdd(n, k) }; id = "" }, Modifier.weight(1.4f), kind = ButtonKind.LEAF, icon = "check"); if (lack.isNotEmpty()) NookButton("換個補法", { turn++ }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh") }
                }
                Hint(MealBook.drink[t.toLocalDate().dayOfYear % MealBook.drink.size], Modifier.padding(top = 12.dp))
            }
        }
        if (today.isNotEmpty()) item(key = "ate") { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { today.forEach { r -> ListRow(r.title, subtitle = TimeUtil.hm(r.at) + r.tag.split(',').filter { it.isNotBlank() }.joinToString("、").let { if (it.isBlank()) "" else "　$it" }, icon = "rice", menu = listOf(QuickItem("拿掉這一餐", "x") { vm.delete(r) })) } } }
        item(key = "why") { Hint("這裡不記體重，也不算熱量。想追體重的話，和醫師一起追。", Modifier.padding(horizontal = 6.dp)) }
    }
}
