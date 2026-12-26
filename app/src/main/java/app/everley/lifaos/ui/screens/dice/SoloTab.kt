// File: app/src/main/java/app/everley/lifaos/ui/screens/dice/SoloTab.kt
package app.everley.lifaos.ui.screens.dice

import app.everley.lifaos.data.content.TrpgMore
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import app.everley.lifaos.data.content.TrpgBook
import app.everley.lifaos.ui.screens.daily.LeadCard
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import kotlin.random.Random

/** 一個人也能玩：問神諭、抽隨機表、用一張塔羅當下一件事。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SoloTab(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors
    var ask by rememberSaveable { mutableStateOf("") }; var odds by rememberSaveable { mutableIntStateOf(3) }; var stage by remember { mutableStateOf(false) }
    var ans by remember { mutableStateOf<Pair<String, String>?>(null) }
    var got by remember { mutableStateOf<Pair<String, String>?>(null) }; var edit by remember { mutableStateOf<RecordEntity?>(null) }
    val mine = vm.recs(DiceRec.TABLE); val cards = vm.rows("tarotCards") { it.tarotCardDao().observeAll() }
    val log = vm.recs("dice_solo").sortedByDescending { it.at }
    fun note(t: String, b: String) = vm.save(RecordEntity(TimeUtil.newId("ds"), "dice_solo", t, b, at = TimeUtil.nowIso()))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LifaCard(accent = p.indigo) {
            Text("問神諭", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("沒有主持人的時候，用「是或不是」把故事往前推。問一個能回答是或不是的問題。")
            TeaField(ask, { ask = it }, "例如：門後面有人嗎？", Modifier.fillMaxWidth().padding(top = 10.dp))
            SegTabs(listOf("1" to "不太可能", "2" to "可能不會", "3" to "一半一半", "4" to "應該會", "5" to "幾乎會").map { ChipOption(it.first, it.second) }, "$odds", { odds = it.toInt() }, Modifier.padding(top = 10.dp))
            NookButton("丟下去", { stage = true; ans = null }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.STAR, icon = "swirl")
            ans?.let { (a, b) -> Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(p.surface2).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(a, style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(b, style = MaterialTheme.typography.bodyMedium, color = p.ink2) } }
        }
        LifaCard(accent = p.sakura) {
            Text("抽一個出來", style = MaterialTheme.typography.titleLarge, color = p.ink)
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TrpgBook.tables.forEach { (n, l) -> Chip(n, got?.first == n, { SoundFx.play(Cue.SHUFFLE); got = n to TrpgBook.pick(l); note(n, got!!.second) }) }
                mine.forEach { t -> Box(Modifier.quickHold(t.title, listOf(QuickItem("改這張表", "edit") { edit = t }))) { Chip(t.title, got?.first == t.title, { val l = t.body.split("\n").filter { it.isNotBlank() }; if (l.isNotEmpty()) { SoundFx.play(Cue.SHUFFLE); got = t.title to l.random(); note(t.title, got!!.second) } }, icon = "star") } }
                Chip("一張塔羅", got?.first == "一張塔羅", { cards.randomOrNull()?.let { c -> val r = Random.nextBoolean(); SoundFx.play(Cue.FLIP); got = "一張塔羅" to "${c.name}（${if (r) "逆位" else "正位"}）：${(if (r) c.reversed else c.upright)}"; note("一張塔羅", got!!.second) } }, icon = "cards")
                Chip("自己的表", false, { edit = RecordEntity(TimeUtil.newId("tt"), DiceRec.TABLE, at = TimeUtil.nowIso()) }, icon = "plus")
            }
            AnimatedContent(got, label = "got", transitionSpec = { (scaleIn(spring(0.6f, 500f), 0.8f) + fadeIn()) togetherWith fadeOut(tween(80)) }) { g -> if (g != null) Text(g.second, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(22.dp)).background(p.surface2).padding(16.dp)) else Spacer(Modifier.height(1.dp)) }
        }
        LifaCard {
            Text("一口氣給我一個場景", style = MaterialTheme.typography.titleMedium, color = p.ink)
            NookButton("開始", { val t = TrpgBook.tables; val s = "${TrpgBook.pick(t.getValue("天氣"))}。你走到一個地方：${TrpgBook.pick(t.getValue("地城房間"))}。那裡有一個人，叫${TrpgBook.pick(t.getValue("人物名字"))}，${TrpgBook.pick(t.getValue("人物怪癖"))}。他${TrpgBook.pick(t.getValue("人物想要")).removePrefix("想")}……問題是，${TrpgBook.pick(t.getValue("麻煩"))}。"; got = "場景" to s; note("場景", s); SoundFx.play(Cue.PAGE) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "compass")
        }
        SectionHeader("這趟冒險發生了什麼") { if (log.isNotEmpty()) NookButton("寫成日誌", { val t = log.take(30).asReversed().joinToString("\n") { "・${it.title}：${it.body}" }; vm.save(RecordEntity(TimeUtil.newId("tb"), DiceRec.CAMP, "一個人的冒險 ${TimeUtil.today().toString().takeLast(5).replace("-", "/")}", t, at = TimeUtil.nowIso())); vm.undoable("收進戰役裡了", "scroll") { log.forEach { delete(it) } } }, kind = ButtonKind.GHOST, icon = "scroll", small = true) }
        if (log.isEmpty()) Hint("問過的、抽到的都會排在這裡，之後可以收成一段故事。") else LifaCard { log.take(14).forEach { r -> Column(Modifier.padding(vertical = 5.dp)) { Text(r.title, style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(r.body, style = MaterialTheme.typography.bodyMedium, color = p.ink) } } }
    }
    if (stage) RollStage(vm, "d%+d6", ask.ifBlank { "神諭" }, "神諭", { stage = false }) { o ->
        val a = o.terms[0].second.sumOf { it.value }; val b = o.terms[1].second.sumOf { it.value }; val r = TrpgBook.oracle(odds, a, b); ans = r; note(ask.ifBlank { "神諭" }, "${r.first}。${r.second}") ; LifaMessenger.banner(r.second, r.first, "sparkle")
    }
    edit?.let { t -> CrudSheet("自己的隨機表", listOf(FieldSpec.Text("title", "叫什麼", required = true), FieldSpec.Lines("l", "裡面有什麼")), mapOf("title" to t.title, "l" to t.body.split("\n").filter { it.isNotBlank() }), { edit = null }, { v -> vm.save(t.copy(title = v.str("title").trim(), body = v.list("l").joinToString("\n"))); null }, icon = "list", isNew = mine.none { it.id == t.id }, onDelete = if (mine.any { it.id == t.id }) ({ vm.delete(t) }) else null) }
}

/** 霖蘅當主持人：十二個小故事，每一關自己選怎麼做，骰子決定結果。 */
@Composable
internal fun TaleTab(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors
    val pcs = vm.recs(DiceRec.PC).filter { it.tag == "d20" }
    var id by rememberSaveable { mutableIntStateOf(-1) }; var at by rememberSaveable { mutableIntStateOf(0) }; var good by rememberSaveable { mutableIntStateOf(0) }; var story by rememberSaveable { mutableStateOf("") }; var picked by rememberSaveable { mutableIntStateOf(-1) }; var after by rememberSaveable { mutableStateOf("") }; var who by rememberSaveable { mutableStateOf("") }
    var roll by remember { mutableStateOf(false) }; var hold by remember { mutableStateOf("") }
    val pc = pcs.firstOrNull { it.id == who } ?: pcs.firstOrNull()
    fun her(t: String) { story += (if (story.isBlank()) "" else "\n\n") + t }
    val tale = TrpgMore.tales.getOrNull(id)
    if (tale == null) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LeadCard("teacup", "今天換我說故事", "一個故事大概十分鐘。你選怎麼做，骰子決定會怎麼樣。沒有輸，只有不一樣的結尾。", p.sakura)
        if (pcs.size > 1) Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { pcs.forEach { x -> Chip(x.title, pc?.id == x.id, { who = x.id }) } } else if (pcs.isEmpty()) Hint("有「d20 冒險」的角色卡，就會用那張卡的屬性來擲；沒有也可以直接玩。")
        TrpgMore.tales.forEachIndexed { i, t -> LifaCard(onClick = { SoundFx.play(Cue.PAGE); id = i; at = 0; good = 0; picked = -1; after = ""; story = t.open }) { Text(t.title, style = MaterialTheme.typography.titleLarge, color = p.ink); Text(t.open, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 2, overflow = TextOverflow.Ellipsis) } }
    } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "先停在這裡", { id = -1 }, size = 46.dp); Text(tale.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(start = 12.dp)) }
        LifaCard(accent = p.sakura) { story.split("\n\n").forEach { Text(it, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(vertical = 6.dp)) } }
        val sc = tale.scenes.getOrNull(at)
        if (sc != null) LifaCard {
            Text(sc.say, style = MaterialTheme.typography.bodyLarge, color = p.ink)
            if (after.isBlank()) sc.ways.forEachIndexed { i, w -> val m = pc?.let { TrpgBook.mod("d20", it.d("s_${w.stat}").toIntOrNull() ?: 10) } ?: 1
                NookButton("${w.text}（${w.stat} ${signed(m)}）", { picked = i; roll = true }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = if (i == 0) ButtonKind.PRIMARY else ButtonKind.SOFT) }
            else { Text(after, style = MaterialTheme.typography.bodyLarge, color = p.inkOf(p.leaf), modifier = Modifier.padding(top = 10.dp)); NookButton("然後呢？", { her(sc.say); her(after); after = ""; picked = -1; at++; SoundFx.play(Cue.PAGE); if (at >= tale.scenes.size) her(if (good >= tale.scenes.size) tale.end else tale.sad) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "play") }
        } else LifaCard(accent = p.star) {
            Text("故事說完了", style = MaterialTheme.typography.titleLarge, color = p.ink)
            NookButton("收進戰役裡", { vm.save(RecordEntity(TimeUtil.newId("cp"), DiceRec.CAMP, "霖蘅說的：${tale.title}", story, at = TimeUtil.nowIso(), data = mapOf("color" to "#F49AB5")), "這個故事"); id = -1 }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "scroll")
            NookButton("再聽一個", { id = -1 }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT)
        }
        if (roll && sc != null && picked >= 0) { val w = sc.ways[picked]; val m = pc?.let { TrpgBook.mod("d20", it.d("s_${w.stat}").toIntOrNull() ?: 10) } ?: 1
            RollStage(vm, "1d20${if (m >= 0) "+$m" else "$m"}>=${w.dc}", w.text, pc?.title ?: "你", { roll = false; if (hold.isNotBlank()) { after = hold; hold = "" } }) { o -> hold = if (o.nat == 20 || o.total >= w.dc + 5) { good++; sc.great } else if (o.ok == true) { good++; sc.good } else sc.cost }
        }
    }
}
