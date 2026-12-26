// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/BodyScreen.kt
package app.everley.lifaos.ui.screens.daily

import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.BodyBook
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.careDone
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Stepper
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.ToggleRow
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

private val HER_AFTER = listOf("乾毛巾我摺好了，放在旁邊。", "聞起來像雨停之後。", "頭髮先擦乾，再決定要不要躺下。", "這樣就很好了。茶在桌上。", "水聲停了，我就知道你好了。")

/** 身體小站：不用浴室的清潔、溫水小站、三條路線、動一動、熱天。 */
@Composable
fun BodyScreen(scope: AppScope) {
    val vm = scope.vm
    var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.ifBlank { "clean" }) }
    val logs = vm.recs(Rec.CARE)
    val metas = vm.recs("meta")
    val heatOn = metas.firstOrNull { it.id == "heat" }?.d("day") == TimeUtil.nightDay().toString()
    ScreenList {
        item { ChoiceChipRow(listOf(ChipOption("clean", "不用浴室", "soap"), ChipOption("water", "溫水", "drop"), ChipOption("route", "三條路線", "tooth"), ChipOption("move", "動一動", "wind"), ChipOption("heat", "熱天", "sun"), ChipOption("ache", "不舒服", "heart")), tab, { tab = it }) }
        when (tab) {
            "water" -> item(key = "water") { WaterStation(vm) }
            "route" -> routes(vm, logs, metas)
            "move" -> item(key = "move") { MoveTab(vm, logs) }
            "ache" -> item(key = "ache") { AcheTab(scope) }
            "heat" -> item(key = "heat") { HeatTab(scope, vm, heatOn) }
            else -> cleans(vm, logs)
        }
    }
}

private fun done(vm: LifaViewModel, tag: String, id: String, title: String, feeling: String = "") {
    vm.exec {
        val g = careDone(tag, id, title, feeling)
        SoundFx.play(Cue.STAMP)
        LifaMessenger.banner(if (g.isEmpty) "又記了一次" else g.lines().take(2).joinToString("、"), title, "check")
        if (tag == "clean" && !g.isEmpty) LifaMessenger.banner(HER_AFTER.random(), "霖蘅", "fan")
        g.stickers.lastOrNull()?.let { LifaMessenger.banner("新貼紙，收進貼紙簿了", "貼紙簿", "stk:$it") }
    }
}

private fun LazyListScope.cleans(vm: LifaViewModel, logs: List<RecordEntity>) {
    item(key = "clead") {
        val week = logs.count { it.tag == "clean" && TimeUtil.dateOf(it.at)?.isBefore(TimeUtil.weekStart()) == false }
        LeadCard("soap", "今天做一種就好", "五種都不用進浴室，挑最不費力的那個。", LifaTheme.colors.ice) { if (week > 0) TagChip("這週做了 $week 次", Modifier.padding(top = 10.dp), icon = "check") }
    }
    BodyBook.cleans.forEach { c ->
        item(key = "c_" + c.id) {
            val p = LifaTheme.colors
            var open by rememberSaveable(c.id) { mutableStateOf(false) }
            val last = logs.filter { it.tag == "clean" && it.refId == c.id }.maxByOrNull { it.at }
            LifaCard(accent = hexColor(c.colorHex)) {
                Row(Modifier.clickable(role = Role.Button) { open = !open }, verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon(c.icon, null, size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, style = MaterialTheme.typography.titleLarge, color = p.ink)
                        Hint(if (last == null) "最懶的做法：${c.lazy}" else "上次：${agoText(last.at)}")
                    }
                    LifaIcon(if (open) "down" else "chev", null, size = 18.dp, tint = p.ink3)
                }
                if (open) {
                    c.steps.forEachIndexed { i, s -> StepLine(i + 1, s) }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(18.dp)).background(p.surface.copy(alpha = 0.75f)).padding(12.dp)) { Text("最懶的做法　${c.lazy}", style = MaterialTheme.typography.bodyMedium, color = p.ink) }
                    if (c.warn.isNotBlank()) CareNote(c.warn)
                }
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("做好了", { done(vm, "clean", c.id, c.name) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check")
                    NookButton("做了最懶的", { done(vm, "clean", c.id, c.name) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "sleep")
                }
            }
        }
    }
}

@Composable
private fun WaterStation(vm: LifaViewModel) {
    val p = LifaTheme.colors
    var step by rememberSaveable { mutableIntStateOf(-1) }
    var liters by rememberSaveable { mutableIntStateOf(12) }
    var cold by rememberSaveable { mutableStateOf("22") }
    val s = BodyBook.waterSteps
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LeadCard("drop", "溫水小站", "沒有熱水的時候，照這個順序。", p.ice) {
            val (c, h) = BodyBook.mix(liters, cold.toInt())
            Text("要多少水", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
            Stepper(liters, { liters = it }, Modifier.fillMaxWidth(), min = 4, max = 40, step = 2, label = "公升")
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("16" to "冬天", "22" to "平常", "28" to "夏天").forEach { (k, n) -> Chip(n, cold == k, { cold = k }) } }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Amount("先放冷水", c, "#8CCBDB", Modifier.weight(1f)); Amount("再加滾水", h, "#F2A07E", Modifier.weight(1f))
            }
            Hint("混起來大約 39 度。滾水放涼一點的話，再多加一些。", Modifier.padding(top = 8.dp))
        }
        LifaCard {
            if (step < 0) {
                s.forEachIndexed { i, (t, _) -> StepLine(i + 1, t) }
                NookButton("一步一步帶我做", { step = 0; SoundFx.play(Cue.CLOCK) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "play", big = true)
            } else {
                val (t, d) = s[step]
                LifaProgressBar((step + 1f) / s.size, color = p.ice, height = 8.dp)
                Text("第 ${step + 1} 步", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 14.dp))
                Text(t, style = MaterialTheme.typography.headlineSmall, color = p.ink)
                Text(d, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (step > 0) NookButton("上一步", { step-- }, Modifier.weight(1f), kind = ButtonKind.SOFT)
                    NookButton(if (step == s.lastIndex) "洗好了" else "下一步", { if (step == s.lastIndex) { step = -1; done(vm, "clean", "bath", "溫水洗澡") } else { step++; SoundFx.play(Cue.WASH) } }, Modifier.weight(2f), kind = ButtonKind.LEAF, icon = "check", big = true)
                }
            }
            CareNote("滾水離身體和毛孩遠一點。燙到的話，先用流動的冷水沖 15 到 30 分鐘。")
        }
    }
}

@Composable
private fun Amount(label: String, liters: Double, hex: String, modifier: Modifier) {
    val p = LifaTheme.colors
    Column(modifier.clip(RoundedCornerShape(24.dp)).background(p.mix(hexColor(hex), 0.30f)).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = p.ink2)
        Text("%.1f 公升".format(liters), style = MaterialTheme.typography.titleLarge, color = p.ink)
    }
}

private fun LazyListScope.routes(vm: LifaViewModel, logs: List<RecordEntity>, metas: List<RecordEntity>) {
    BodyBook.routes.forEach { r ->
        item(key = "r_" + r.id) {
            val p = LifaTheme.colors
            var ticked by remember(r.id) { mutableStateOf(setOf<Int>()) }
            val last = logs.filter { it.tag == "route" && it.refId == r.id }.maxByOrNull { it.at }
            LifaCard(accent = hexColor(r.colorHex)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon(r.icon, null, size = 32.dp); Spacer(Modifier.width(10.dp))
                    Text(r.name, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f))
                    TagChip(if (last == null) "還沒記過" else agoText(last.at))
                }
                r.steps.forEachIndexed { i, s -> StepLine(i + 1, s, i in ticked) { SoundFx.play(Cue.CHECK); ticked = if (i in ticked) ticked - i else ticked + i } }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(18.dp)).background(p.surface.copy(alpha = 0.75f)).padding(12.dp)) { Text("最懶版本　${r.lazy}", style = MaterialTheme.typography.bodyMedium, color = p.ink) }
                NookButton(if (ticked.isEmpty()) "做了最懶版本" else "記下來", { ticked = emptySet(); done(vm, "route", r.id, r.name) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "check")
                Hint(r.note, Modifier.padding(top = 8.dp))
                if (r.id == "teeth") Dental(vm, metas.firstOrNull { it.id == "dental" })
            }
        }
    }
}

/** 健保洗牙：記上次的日期，算出下次可以約的日子，要的話放進日曆。 */
@Composable
private fun Dental(vm: LifaViewModel, r: RecordEntity?) {
    val p = LifaTheme.colors
    var pick by remember { mutableStateOf(false) }
    val last = r?.d("last")?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
    val next = last?.plusMonths(6)
    Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(p.surface.copy(alpha = 0.8f)).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("半年一次的洗牙", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Hint(when { next == null -> "記下上次洗牙的日期，我幫你算下一次"; !next.isAfter(TimeUtil.today()) -> "上次 $last，現在可以約了"; else -> "上次 $last，$next 之後可以約" })
            }
            NookButton(if (last == null) "記日期" else "改日期", { pick = true }, kind = ButtonKind.SOFT, small = true)
        }
        if (next != null) NookButton("放進日曆", {
            val d = if (next.isAfter(TimeUtil.today())) next else TimeUtil.today().plusDays(7)
            vm.save(CalendarEventEntity(id = TimeUtil.newId("ev"), title = "約健保洗牙", kind = "care", date = d.toString(), colorHex = "#8CCBDB", updatedAt = TimeUtil.nowIso()), "約健保洗牙")
        }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "calendar", small = true)
    }
    if (pick) app.everley.lifaos.ui.components.CrudSheet(
        "上次洗牙", listOf(app.everley.lifaos.ui.components.FieldSpec.Date("last", "日期")), mapOf("last" to (last ?: TimeUtil.today()).toString()), onDismiss = { pick = false }, icon = "tooth", isNew = false,
        onSave = { v -> vm.save((r ?: RecordEntity("dental", "meta")).with("last" to (v["last"] as? String).orEmpty()), "洗牙日期"); null },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoveTab(vm: LifaViewModel, logs: List<RecordEntity>) {
    val p = LifaTheme.colors
    var pick by rememberSaveable { mutableStateOf("") }
    val mine = logs.filter { it.tag == "move" }
    val week = mine.filter { TimeUtil.dateOf(it.at)?.isBefore(TimeUtil.weekStart()) == false }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LeadCard("wind", "動一動", "只記做了幾次、身體覺得怎麼樣。", p.leaf) {
            if (mine.isNotEmpty()) FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TagChip("這週 ${week.size} 次", icon = "check", accent = p.leaf)
                mine.take(30).groupingBy { it.state }.eachCount().filterKeys { it.isNotBlank() }.entries.sortedByDescending { it.value }.forEach { (k, n) -> TagChip("$k $n", icon = BodyBook.feelings.firstOrNull { it.first == k }?.second) }
            }
        }
        BodyBook.moves.forEach { m ->
            val open = pick == m.id
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(if (open) p.mix(p.leaf, 0.22f) else p.surface).clickable(role = Role.Button) { pick = if (open) "" else m.id }.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon(m.icon, null, size = 32.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(m.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(m.how) }
                }
                if (open) {
                    Text("動完覺得", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { BodyBook.feelings.forEach { (f, ic) -> Chip(f, false, { pick = ""; done(vm, "move", m.id, m.name, f) }, icon = ic) } }
                }
            }
        }
    }
}

@Composable
private fun HeatTab(scope: AppScope, vm: LifaViewModel, on: Boolean) {
    val p = LifaTheme.colors
    var ticked by rememberSaveable { mutableStateOf(listOf<Int>()) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LeadCard("sun", "熱天模式", if (on) "今天開著，首頁只放躺著能做的事" else "房間悶熱的時候打開，明天會自己關掉", p.orange) {
            ToggleRow("今天很熱", on, { v -> vm.save(RecordEntity("heat", "meta", data = mapOf("day" to if (v) TimeUtil.nightDay().toString() else "")), "熱天模式") }, Modifier.padding(top = 6.dp), icon = "sun")
        }
        LifaCard {
            Text("先降溫", style = MaterialTheme.typography.titleMedium, color = p.ink)
            BodyBook.heat.forEachIndexed { i, (t, _) -> StepLine(i + 1, t, i in ticked) { SoundFx.play(Cue.CHECK); ticked = if (i in ticked) ticked - i else ticked + i } }
            CareNote(BodyBook.heatWarn, "sun")
        }
        LyingCard(vm)
        Hint("躺著也算今天有做事。", Modifier.padding(start = 6.dp))
    }
}

/** 躺著能做的三件事，首頁的熱天模式也用這張卡。 */
@Composable
fun LyingCard(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val day = TimeUtil.today().toEpochDay().toInt()
    val list = remember(day) { (0 until 3).map { BodyBook.heatLying[(day * 3 + it) % BodyBook.heatLying.size] } }
    val logs = vm.recs(Rec.CARE)
    LifaCard(accent = p.orange) {
        Text("今天熱，躺著做這三件就好", style = MaterialTheme.typography.titleMedium, color = p.ink)
        list.forEachIndexed { i, t ->
            val ok = logs.any { it.tag == "lying" && it.title == t && TimeUtil.dateOf(it.at) == TimeUtil.today() }
            StepLine(i + 1, t, ok) { if (!ok) done(vm, "lying", "lying$i", t) }
        }
    }
}
