// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/EyeTab.kt
package app.everley.lifaos.ui.screens.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.*
import app.everley.lifaos.net.*
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Lang
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.daily.asSoft
import app.everley.lifaos.ui.screens.growth.SayButton
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 眼睛圖書館：看到好看的就收進來，標形狀、顏色、情緒。畫圖卡住的時候抽三張，各拿一樣。 */
object Eye {
    const val KIND = "eyepic"   // images，title 為什麼好看，data：shape color mood（用頓號分開） hex 主要的顏色
    val shape = listOf("圓圓的", "尖尖的", "長長的", "對稱", "歪歪的", "很多小的", "一個大的", "留白")
    val color = listOf("暖", "冷", "粉粉的", "深", "亮", "只有一兩色", "很多色", "灰灰的")
    val mood = listOf("安靜", "可愛", "神秘", "溫柔", "有點怪", "壯觀", "懷舊", "俐落")
    val axes = listOf(Triple("shape", "形狀", shape), Triple("color", "顏色", color), Triple("mood", "情緒", mood))
    fun tags(r: RecordEntity, k: String) = r.d(k).split('、').filter { it.isNotBlank() }
    /** 抽三張：盡量不要同一張；第一張給形狀、第二張給顏色、第三張給情緒 */
    fun draw(l: List<RecordEntity>, seed: Int): List<RecordEntity> { if (l.isEmpty()) return emptyList(); val r = kotlin.random.Random(seed); val left = l.shuffled(r).toMutableList(); return axes.map { (k, _, _) -> (left.firstOrNull { tags(it, k).isNotEmpty() } ?: left.firstOrNull() ?: l.random(r)).also { left -= it } } }
    val makes = listOf("一隻新的小動物", "一盞燈", "一頂帽子", "一扇門", "一個杯子", "一件外套", "一朵不存在的花", "一間小店", "一把傘", "一張面具", "一封信的邊框", "一雙鞋")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EyeTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val all = vm.recs(Eye.KIND).sortedByDescending { it.at }
    var axis by rememberSaveable { mutableStateOf("") }; var tag by rememberSaveable { mutableStateOf("") }; var open by rememberSaveable { mutableStateOf("") }; var seed by rememberSaveable { mutableIntStateOf(0) }; var hand by remember { mutableStateOf<RecordEntity?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(12)) { u -> co.launch {
        val got = withContext(Dispatchers.IO) { u.mapNotNull { x -> PicStore.save(ctx, x, 1440)?.let { r -> r to (PicStore.decode(r, 240)?.let { fiveColors(it.asSoft()).firstOrNull() }.orEmpty()) } } }; val now = TimeUtil.nowIso()
        val made = got.map { (r, hex) -> RecordEntity(TimeUtil.newId("ey"), Eye.KIND, images = listOf(r), at = now, updatedAt = now, data = mapOf("hex" to hex)) }
        vm.exec { made.forEach { save(it) } }; if (made.isNotEmpty()) { SoundFx.play(Cue.SAVE); open = made.first().id } } }
    fun ask() = pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    val l = all.filter { tag.isBlank() || tag in Eye.tags(it, axis) }
    ScreenList {
        item(key = "tabs") { tabs() }
        if (all.isEmpty()) item(key = "no") { EmptyState("看到好看的東西，先收進來。\n包裝、一片葉子、別人的窗簾都算。", icon = "eye", action = { NookButton("放照片進來", { ask() }, icon = "image") }) }
        if (all.size >= 3) item(key = "draw") { LifaCard(accent = p.star) {
            if (seed == 0) { Text("畫圖卡住了嗎？", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("抽三張，各拿一樣東西來用。", Modifier.padding(top = 2.dp)); NookButton("抽三張", { seed = kotlin.random.Random.nextInt(1, 99_999); SoundFx.play(Cue.FLIP) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.STAR, icon = "cards", big = true) }
            else { val d = remember(seed, all.size) { Eye.draw(all, seed) }; val make = Eye.makes[Math.floorMod(seed, Eye.makes.size)]
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { d.forEachIndexed { i, r -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Pic(r.images.first(), Modifier.fillMaxWidth().aspectRatio(0.82f).clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button) { Viewer.show(d.map { it.images.first() }, i) }, edge = 420); Text(Eye.axes[i].second, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(top = 6.dp)); Eye.tags(r, Eye.axes[i].first).firstOrNull()?.let { Hint(it) } } } }
                Text("用第一張的形狀、第二張的顏色、第三張的情緒，畫$make。", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 12.dp)); Hint("十分鐘就好，畫醜也算。", Modifier.padding(top = 2.dp))
                NookButton("開始十分鐘", { vm.startPomodoro(10, 0, 1, label = "眼睛圖書館：$make"); scope.open("timers") }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "timer")
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("再抽", { seed = kotlin.random.Random.nextInt(1, 99_999); SoundFx.play(Cue.FLIP) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh", small = true); NookButton("放進靈感匣", { val now = TimeUtil.nowIso(); vm.save(OcIdeaEntity(TimeUtil.newId("oi"), make, source = "eye", note = d.mapIndexed { i, r -> Eye.axes[i].second + "：" + Eye.tags(r, Eye.axes[i].first).joinToString("、").ifBlank { r.title.ifBlank { "看圖" } } }.joinToString("\n"), at = now, updatedAt = now), make) }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "bulb", small = true) } }
        } }
        if (all.isNotEmpty()) item(key = "f") { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChipRow(listOf(ChipOption("", "全部", count = all.size)) + Eye.axes.map { ChipOption(it.first, it.second) }, axis, { axis = it; tag = "" })
            Eye.axes.firstOrNull { it.first == axis }?.let { a -> val c = a.third.map { t -> t to all.count { t in Eye.tags(it, a.first) } }.filter { it.second > 0 }; if (c.isEmpty()) Hint("還沒有標${a.second}。點一張圖就能標。", Modifier.padding(horizontal = 8.dp)) else ChoiceChipRow(c.map { ChipOption(it.first, it.first, count = it.second) }, tag, { tag = if (tag == it) "" else it }) }
        } }
        l.chunked(3).forEach { row -> item(key = row.first().id) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { r -> Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(20.dp)).quickHold(r.title.ifBlank { "這一張" }, listOf(QuickItem("看大張", "search") { Viewer.show(l.map { it.images.first() }, l.indexOf(r)) }, QuickItem("丟掉", "trash") { vm.delete(r) }), common = false).clickable(role = Role.Button) { open = r.id; SoundFx.play(Cue.PICK) }) { Pic(r.images.first(), Modifier.matchParentSize(), edge = 360, description = r.title.ifBlank { "收藏的圖" })
            if (r.d("hex").isNotBlank()) Box(Modifier.align(Alignment.BottomEnd).padding(7.dp).size(18.dp).clip(CircleShape).background(hexColor(r.d("hex"))).border(2.dp, Color.White, CircleShape)) } }; repeat(3 - row.size) { Spacer(Modifier.weight(1f)) } } } }
        if (all.isNotEmpty()) item(key = "add") { AddTile("再放幾張", { ask() }) }
    }
    all.firstOrNull { it.id == open }?.let { r -> var t by rememberDraft("eye:${r.id}", r.title)
        TeaSheet({ if (t.trim() != r.title) vm.save(r.copy(title = t.trim(), updatedAt = TimeUtil.nowIso())); Drafts.clear("eye:${r.id}"); open = "" }) { Column(Modifier.verticalScroll(rememberScrollState())) {
            Pic(r.images.first(), Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(RoundedCornerShape(26.dp)).clickable(role = Role.Button) { Viewer.show(r.images, 0) }, edge = 900, contentScale = ContentScale.Fit)
            Text("為什麼覺得好看？", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 14.dp)); Hint("各點一兩個就好。標過的，卡住的時候才抽得準。")
            Eye.axes.forEach { (k, name, opts) -> Text(name, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)); val on = Eye.tags(r, k); FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { opts.forEach { o -> Chip(o, o in on, { SoundFx.play(Cue.PICK); vm.save(r.with(k to (if (o in on) on - o else on + o).joinToString("、")).copy(title = t.trim(), updatedAt = TimeUtil.nowIso())) }) } } }
            TeaField(t, { t = it.take(120) }, "想記一句也可以", Modifier.fillMaxWidth().padding(top = 14.dp), lines = 2)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("交成審美作業", { hand = r.copy(title = t.trim()) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "school", enabled = Eye.axes.count { Eye.tags(r, it.first).isNotEmpty() } == 3); NookButton("好了", { vm.save(r.copy(title = t.trim(), updatedAt = TimeUtil.nowIso())); Drafts.clear("eye:${r.id}"); open = "" }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check") }
        } } }
    hand?.let { r -> LaunchedEffect(r.id) { val key = "ho:eye-${r.id}:${EYE_TASK.hashCode()}"; if (!Drafts.has(key)) Drafts.put(key, mapOf("t" to Eye.axes.joinToString("\n") { (k, n, _) -> "$n：" + Eye.tags(r, k).joinToString("、") } + if (r.title.isBlank()) "" else "\n${r.title}")) }
        app.everley.lifaos.ui.screens.academy.HandIn(vm, "審美：為什麼好看", EYE_TASK, "eye-${r.id}", "art") { hand = null } }
}
private const val EYE_TASK = "標三個原因：形狀、顏色、情緒各一個，再寫一句想偷學哪裡。"
