// File: app/src/main/java/app/everley/lifaos/ui/screens/today/FirstFillSheet.kt
package app.everley.lifaos.ui.screens.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.repository.CARE_KINDS
import app.everley.lifaos.data.repository.FirstFill
import app.everley.lifaos.data.repository.Samples
import app.everley.lifaos.data.repository.TIDY
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

/** 「換成你自己的」那張紙從首頁和設定都打得開。 */
object FillBox { val open = MutableStateFlow(false) }

/** 上一次數到的範例，回首頁不用再等一下 */
private var lastSamples: Samples? = null

/** 一開始放的範例只問這一次：都收走、挑一下、都留著。 */
@Composable
fun SampleCard(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val mark = vm.recs("meta").firstOrNull { it.id == TIDY } ?: return
    if (mark.d("asked") == "1") return
    var found by remember { mutableStateOf(lastSamples) }
    LaunchedEffect(mark.updatedAt) { found = vm.samples(); lastSamples = found; if (found?.size == 0) vm.samplesDone(emptySet(), quiet = true) }
    val s = found?.takeIf { it.size > 0 } ?: return
    var pick by remember { mutableStateOf(false) }
    val ids = s.events.map { it.id } + s.bounties.map { it.id }
    fun done(drop: Set<String>) {
        vm.samplesDone(drop); pick = false
        LifaMessenger.ask("要不要現在花五分鐘，換成你自己的？\n吃藥時間、毛孩的下一次、固定支出、三個帳戶裡有多少。", listOf("現在填", "改天"), who = "Lifa") { i -> if (i == 0) FillBox.open.value = true else LifaMessenger.banner("想填的時候在「設定」裡找「換成我的」", "Lifa", "leaf") }
    }
    LifaCard(accent = p.star) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("basket", null, size = 44.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text("這 ${s.size} 件是一開始放的範例", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("假的客人、假的日期。只問這一次。") }
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("都收走", { done(ids.toSet()) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "broom")
            NookButton("挑一下", { pick = true }, Modifier.weight(1f), kind = ButtonKind.SOFT)
            NookButton("都留著", { done(emptySet()) }, Modifier.weight(1f), kind = ButtonKind.GHOST)
        }
    }
    if (pick) {
        var keep by remember { mutableStateOf(setOf<String>()) }
        TeaSheet({ pick = false }) {
            Text("想留下哪幾件？", style = MaterialTheme.typography.headlineSmall, color = p.ink)
            Hint("點一下是留著，沒點的會收走。", Modifier.padding(bottom = 10.dp))
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                (s.events.map { Triple(it.id, it.title, "日曆・" + it.date.takeLast(5).replace('-', '/')) } + s.bounties.map { Triple(it.id, it.title, "公會木板" + if (it.client.isNotBlank()) "・${it.client}" else "") }).forEach { (id, t, sub) ->
                    val on = id in keep
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(if (on) p.mix(p.leaf, 0.28f) else p.surface).clickable(role = Role.Checkbox) { keep = if (on) keep - id else keep + id; SoundFx.play(if (on) Cue.UNCHECK else Cue.PICK) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(t, style = MaterialTheme.typography.titleMedium, color = if (on) p.ink else p.ink2); Hint(sub) }
                        LifaIcon(if (on) "check" else "x", if (on) "留著" else "收走", size = 17.dp, tint = if (on) p.ink else p.ink3)
                    }
                }
            }
            NookButton(if (keep.isEmpty()) "都收走" else "留 ${keep.size} 件，其他收走", { done(ids.toSet() - keep) }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
        }
    }
}

private val PACKS = listOf("早上那包" to "08:00", "中午那包" to "12:30", "傍晚那包" to "18:00", "睡前那包" to "22:30")

/** 四小頁，一頁一件事，每一頁都可以跳過。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FillHost(vm: LifaViewModel) {
    val on by FillBox.open.collectAsStateWithLifecycle()
    if (!on) return
    val p = LifaTheme.colors
    var at by remember { mutableIntStateOf(0) }
    val had = vm.recs(Rec.REMIND).filter { it.tag == "med" && it.state != "off" }.flatMap { it.d("times").split(',', '\n') }.map { it.trim() }.toSet()
    var packs by remember { mutableStateOf(setOf<String>()) }
    val care = remember { mutableStateMapOf<String, LocalDate>() }
    val rules by vm.rules.collectAsStateWithLifecycle()
    var fixed by remember(rules.fixedMonthlyTwd) { mutableStateOf(rules.fixedMonthlyTwd.takeIf { it > 0 }?.toString().orEmpty()) }
    val accounts = vm.rows("accounts") { it.accountDao().observeAll() }.sortedBy { it.sortOrder }
    val money = remember { mutableStateMapOf<String, String>() }
    fun close() { FillBox.open.value = false }
    fun save() {
        vm.firstFill(FirstFill(PACKS.filter { it.first in packs }, care.toMap(), fixed.toIntOrNull(), money.mapNotNull { (k, v) -> v.toLongOrNull()?.let { k to it } }.toMap()))
        close()
    }
    TeaSheet({ close() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(listOf("幾點要吃藥？", "毛孩的下一次", "每個月一定要付的", "現在裡面有多少？")[at], style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(4) { i -> Box(Modifier.size(if (i == at) 22.dp else 10.dp, 10.dp).clip(CircleShape).background(if (i <= at) p.leaf else p.line2)) } }
        }
        Column(Modifier.padding(top = 12.dp).heightIn(min = 230.dp, max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (at) {
                0 -> {
                    Hint("點有吃的時段就好，時間之後在「提醒」裡可以微調。")
                    PACKS.forEach { (n, t) ->
                        val has = t in had; val sel = has || n in packs
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(if (sel) p.mix(p.leaf, 0.3f) else p.surface).clickable(enabled = !has, role = Role.Checkbox) { packs = if (n in packs) packs - n else packs + n; SoundFx.play(Cue.PICK) }.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                            LifaIcon("pill", null, size = 30.dp); Spacer(Modifier.width(12.dp))
                            Text(n, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                            Text(if (has) "已經有了" else t, style = MaterialTheme.typography.titleMedium, color = p.ink2)
                            if (sel) LifaIcon("check", null, Modifier.padding(start = 9.dp), size = 17.dp, tint = p.ink)
                        }
                    }
                }
                1 -> CARE_KINDS.forEach { k ->
                    val d = care[k.id]
                    val today = TimeUtil.today()
                    var asking by remember { mutableStateOf(false) }
                    if (asking) app.everley.lifaos.ui.components.DatePick(d ?: today, { asking = false }, k.title) { care[k.id] = it }
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.surface).padding(14.dp)) {
                        Text(k.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf("今天" to today, "明天" to today.plusDays(1), "下週" to today.plusDays(7)).forEach { (n, x) -> PillToggle(n, d == x, { if (d == x) care.remove(k.id) else care[k.id] = x }) }
                            PillToggle(if (d != null && d != today && d != today.plusDays(1) && d != today.plusDays(7)) "${d.monthValue}/${d.dayOfMonth}" else "選日期", d != null && d != today && d != today.plusDays(1) && d != today.plusDays(7), {
                                asking = true
                            }, icon = "calendar")
                        }
                    }
                }
                2 -> {
                    Hint("手機費、房租、飼料這些，加起來大概就好。填了之後，「這週還能花」才會準。")
                    MoneyField(fixed, "例如 6000") { fixed = it }
                }
                else -> {
                    Hint("看一眼帳戶，填現在的數字。之前記過的帳都會留著。")
                    accounts.forEach { a -> Text(a.name, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 6.dp)); MoneyField(money[a.id].orEmpty(), "不想填就空著") { money[a.id] = it } }
                }
            }
        }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (at > 0) NookButton("上一步", { at-- }, kind = ButtonKind.GHOST, icon = "back", cue = Cue.BACK)
            NookButton(if (at < 3) "下一步" else "好了", { if (at < 3) at++ else save() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = if (at < 3) "chev" else "check", big = true)
        }
    }
}

@Composable
private fun MoneyField(value: String, hint: String, onChange: (String) -> Unit) {
    val p = LifaTheme.colors
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.surface).padding(start = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("NT\$", style = MaterialTheme.typography.titleMedium, color = p.ink2)
        TeaField(value, { t -> onChange(t.filter { it.isDigit() }.take(9)) }, hint, Modifier.weight(1f), number = true)
    }
}
