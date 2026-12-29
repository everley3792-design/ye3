// File: app/src/main/java/app/everley/lifaos/ui/screens/dice/DiceScreen.kt
package app.everley.lifaos.ui.screens.dice

import androidx.compose.ui.zIndex
import androidx.compose.foundation.combinedClickable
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
import app.everley.lifaos.ui.i18n.Text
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
import app.everley.lifaos.ui.i18n.contentDescription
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
import app.everley.lifaos.data.content.*
import app.everley.lifaos.physics.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlin.random.Random

/** 骰桌用到的紀錄種類 */
object DiceRec { const val ROLL = "dice_roll"; const val FAV = "dice_fav"; const val PC = "trpg_pc"; const val CAMP = "trpg_camp"; const val BIT = "trpg_bit"; const val TURN = "trpg_turn"; const val MAP = "trpg_map"; const val TABLE = "trpg_table"; const val META = "dice_meta" }
internal val PHYS = setOf(4, 6, 8, 10, 12, 20, 100)

@Composable
internal fun rememberDiceMeta(vm: LifaViewModel): RecordEntity { val l = vm.recs(DiceRec.META); return remember(l) { l.firstOrNull() ?: RecordEntity(DiceRec.META, DiceRec.META, data = mapOf("skin" to "island")) } }

/**
 * 一張骰桌：把算式變成真的骰子丟出去，停下來之後用骰子朝上的那一面算結果。
 * 四十顆以內都真的丟；再多或是奇怪的面數，就直接給數字。
 */
class DiceDesk {
    val st = TrayState()
    var expr by mutableStateOf<DiceExpr?>(null); var label by mutableStateOf("")
    var out by mutableStateOf<RollOut?>(null)
    var secret by mutableStateOf(false)
    var failed by mutableStateOf(false)
    private var rerolls=0
    private var slots = ArrayList<Pair<DiceTerm, ArrayList<List<Die>>>>()
    private var fresh: List<Pair<ArrayList<List<Die>>, DiceTerm>> = emptyList()

    fun canPhys(e: DiceExpr) = e.terms.all { it.sides in PHYS } && e.terms.sumOf { it.count * if (it.sides == 100) 2 else 1 } <= 40

    fun set(e: DiceExpr, name: String) {
        expr = e; label = name; out = null; failed=false;rerolls=0;st.rolling=false; st.tray.dice.clear(); st.kept.clear(); slots.clear()
        if (!canPhys(e)) { st.frame++; return }
        var tone = 0
        e.terms.forEach { t -> repeat(t.count) { slots.add(t to arrayListOf(make(t, tone))) }; tone++ }
        lay(); st.frame++
    }
    private fun make(t: DiceTerm, tone: Int): List<Die> = if (t.sides == 100) listOf(st.tray.add(10, true, tone), st.tray.add(10, false, tone + 1)) else listOf(st.tray.add(t.sides, tone = tone))
    /** 還沒丟之前，排整齊放在桌上 */
    private fun lay() {
        val d = st.tray.dice; val per = kotlin.math.ceil(kotlin.math.sqrt(d.size.toDouble())).toInt().coerceAtLeast(1); val rows = (d.size + per - 1) / per
        d.forEachIndexed { i, x -> val inRow = minOf(per, d.size - i / per * per); x.p.set((i % per - (inRow - 1) / 2f) * 2.5f, ((rows - 1) / 2f - i / per) * 2.5f, x.shape.inner); x.locked = true; val n = x.shape.normals[(i * 7 + 3) % x.shape.normals.size]; val dir = if (x.shape.sides == 4) n * -1f else n; aim(x, dir); x.pose() }
    }
    private fun aim(x: Die, n: V3) { val a = V3(n.y, -n.x, 0f); val l = a.len(); if (l < 1e-4f) { if (n.z < 0) { x.qw = 0f; x.qx = 1f; x.qy = 0f; x.qz = 0f }; return }; val t = kotlin.math.atan2(l, n.z) / 2; val k = kotlin.math.sin(t) / l; x.qw = kotlin.math.cos(t); x.qx = a.x * k; x.qy = a.y * k; x.qz = 0f }

    /** 擲：留著的不動，其他的丟出去 */
    fun roll(dx: Float = 0f, dy: Float = 0f, power: Float = 1f, instant: Boolean = false, onOut: (RollOut) -> Unit) {
        val e = expr ?: return; if (st.rolling) return
        out = null;failed=false;rerolls=0;st.fast=instant;st.onTimeout={abort()}
        if (!canPhys(e)) { val r = Random(System.nanoTime()); val o = e.eval { r.nextInt(it.sides) + 1 }; out = o; SoundFx.play(Cue.SHUFFLE); onOut(o); return }
        tidy(); val go = st.tray.dice.filter { it !in st.kept }; if (go.isEmpty()) { st.kept.clear(); return roll(dx, dy, power, instant, onOut) }
        fresh = slots.filter { (_, l) -> l.last().any { it in go } }.map { it.second to it.first }; st.onDone = { land(instant, onOut) }
        st.tray.throwAll(go, dx, dy, power); st.go()
    }
    /** 從手上放開幾顆：只有這幾顆重丟，其他的照樣算 */
    fun toss(l: List<Die>, vx: Float, vy: Float, onOut: (RollOut) -> Unit) {
        out = null;failed=false;rerolls=0;st.fast=false;st.onTimeout={abort()}; if (l.size > 1) tidy(); st.kept.removeAll(l.toSet()); val go = l.filter { it in st.tray.dice };if(go.isEmpty())return
        fresh = slots.filter { (_, x) -> x.last().any { it in go } }.map { it.second to it.first }; st.onDone = { land(false, onOut) }; st.tray.toss(go, vx, vy); st.go()
    }
    /** 上一次爆出來的加骰先收走 */
    private fun tidy() { slots.forEach { (_, l) -> while (l.size > 1) l.removeAt(l.size - 1).forEach { st.tray.drop(it) } } }
    /** 拿走這一顆之後的算式 */
    fun without(d: Die): String? {
        val e = expr ?: return null; val t = slots.firstOrNull { (_, l) -> l.any { d in it } }?.first ?: return null; val k = e.terms.indexOfFirst { it === t }
        val l = e.terms.mapIndexedNotNull { i, x -> if (i != k) x else if (x.count > 1) x.copy(count = x.count - 1) else null }; if (l.isEmpty()) return null
        return l.withIndex().joinToString("") { (i, x) -> (if (x.sign < 0) "-" else if (i > 0) "+" else "") + x.text } + (if (e.mod > 0) "+${e.mod}" else if (e.mod < 0) "${e.mod}" else "")
    }
    private fun abort(){val e=expr?:return;val name=label;set(e,name);failed=true;lean=false;st.onDone=null;st.onTimeout=null}
    private fun read(l: List<Die>): Int = if (l.size == 2) (l[0].value + l[1].value).let { if (it == 0) 100 else it } else if (l[0].shape.sides == 10) l[0].value.let { if (it == 0) 10 else it } else l[0].value
    var lean by mutableStateOf(false)
    private fun land(instant: Boolean, onOut: (RollOut) -> Unit) {
        // 靠在盤邊看不清楚的：跟真的跑團一樣，那一顆重丟
        val bad = st.tray.dice.filter { it.cocked }
        if (bad.isNotEmpty()) { if(++rerolls>5){abort();return};lean = true;st.tray.throwAll(bad,power=.8f);st.go();return }
        lean = false
        // 爆骰：丟到最大就再丟一顆，真的丟
        val more = fresh.filter { (l, t) -> t.boom && l.size <= 10 && read(l.last()) == t.sides }
        if (more.isNotEmpty() && st.tray.dice.size < 48) {
            val add = more.map { (l, t) -> val d = make(t, 2); l += d; l to t }; fresh = add
            st.tray.throwAll(add.flatMap { it.first.last() }); SoundFx.play(Cue.GLOW)
            st.go(); return
        }
        val e = expr ?: return
        val line = ArrayDeque(slots.flatMap { (_, l) -> l.map { read(it) } }); val r = Random(System.nanoTime())
        val o = e.eval { t -> line.removeFirstOrNull() ?: (r.nextInt(t.sides) + 1) }; out = o; onOut(o)
    }
}

/** 骰盤加上結果：主畫面、角色卡、冒險都用這一塊。 */
@Composable
internal fun RollPad(desk: DiceDesk, meta: RecordEntity, modifier: Modifier = Modifier, height: Dp = 330.dp, onTake: ((Die) -> Unit)? = null, onHold: ((Die) -> Unit)? = null, onOut: (RollOut) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current
    val felt = meta.d("felt").ifBlank { "#4F9E8B" }.let { hexColor(it) }
    val fast = meta.d("fast") == "1"
    val done: (RollOut) -> Unit = { o -> when { o.nat == 20 -> { SoundFx.play(Cue.GACHA_RARE); Haptics.success(ctx) }; o.nat == 1 -> SoundFx.play(Cue.POP, 0.7f); o.ok == true -> SoundFx.play(Cue.CHECK); else -> SoundFx.play(Cue.SOFT) }; onOut(o) }
    fun go(dx: Float = 0f, dy: Float = 0f, k: Float = 1f) { if (!desk.st.rolling) { Haptics.tap(ctx); desk.roll(dx, dy, k, fast, done) } }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(height)) {
            DiceTrayView(desk.st, { skinFor(meta, it.shape.sides, it.tens) }, felt, Modifier.fillMaxSize(), desk.expr?.let { desk.canPhys(it) } == true, { k -> go(k = k) }, { l, x, y -> desk.toss(l, x, y, done) }, onTake, onHold, shakeEnabled = meta.d("shake") == "1")
            if (desk.lean && desk.st.rolling) Text("有一顆靠著邊邊，重丟它", style = MaterialTheme.typography.labelLarge, color = Color.White, modifier = Modifier.align(Alignment.TopCenter).padding(14.dp).clip(CircleShape).background(Color(0x99000000)).padding(horizontal = 14.dp, vertical = 6.dp))
            val o = desk.out
            androidx.compose.animation.AnimatedVisibility(o != null && !desk.st.rolling, Modifier.align(if (desk.st.tray.dice.isNotEmpty() && desk.st.tray.dice.map { it.p.y }.average() > 0) Alignment.BottomCenter else Alignment.TopCenter).padding(vertical = 14.dp), enter = scaleIn(spring(0.5f, 500f)) + fadeIn(), exit = fadeOut(tween(90))) {
                val r = desk.out ?: return@AnimatedVisibility
                val hide = desk.secret
                Column(Modifier.clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(enabled = hide) { desk.secret = false; SoundFx.play(Cue.FLIP) }.padding(horizontal = 22.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (hide) "？" else "${r.total}", style = MaterialTheme.typography.displaySmall, fontFamily = Fredoka, color = if (hide) p.ink3 else when { r.nat == 20 -> p.inkOf(p.star); r.ok == true -> p.inkOf(p.leaf); else -> p.ink })
                    Text(if (hide) "暗骰，點一下打開" else when { r.nat == 20 -> "自然 20"; r.nat == 1 -> "自然 1"; r.ok == true -> "成功（目標 ${if (r.under) "≤" else "≥"}${r.target}）"; r.ok == false -> "這次沒有（目標 ${if (r.under) "≤" else "≥"}${r.target}）"; else -> desk.label.ifBlank { r.expr } }, style = MaterialTheme.typography.labelLarge, color = p.ink2)
                }
            }
        }
        if (desk.expr != null) {
            if(desk.failed) Hint("骰子沒有穩定停下，這次不計結果。可以再擲。",Modifier.padding(top=8.dp))
            Text(desk.out?.takeIf { !desk.secret }?.detail()?.take(90) ?: if (desk.st.kept.isNotEmpty()) "亮圈的留著，其他的重丟" else if (meta.d("shake") == "1") "滑動、搖手機或按「擲」。點一下保留骰子。" else "滑動或按「擲」。點一下保留骰子。", style = MaterialTheme.typography.bodySmall, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            NookButton(if (desk.st.rolling) "滾啊滾……" else if (desk.st.kept.isNotEmpty()) "擲剩下的 ${(desk.st.tray.dice.size - desk.st.kept.size).coerceAtLeast(0)} 顆" else "擲", { go() }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "swirl", big = true, enabled = !desk.st.rolling)
        }
    }
}

/** 記下這次擲骰（只留最近 200 次） */
internal fun LifaViewModel.logRoll(o: RollOut, label: String, who: String = "", secret: Boolean = false) {
    exec {
        save(RecordEntity(TimeUtil.newId("dr"), DiceRec.ROLL, label.ifBlank { o.expr }, o.detail(), tag = who, state = if (o.nat == 20) "crit" else if (o.nat == 1) "fumble" else when (o.ok) { true -> "ok"; false -> "no"; else -> "" }, num = o.total.toDouble(), at = TimeUtil.nowIso(), data = mapOf("expr" to o.expr) + if (secret) mapOf("secret" to "1") else emptyMap()))
        val all = database.recordDao().getKind(DiceRec.ROLL); if (all.size > 220) all.sortedBy { it.at }.take(all.size - 200).forEach { database.recordDao().deleteById(it.id) }
    }
}

/** 浮在上面的骰桌：從角色卡、神諭或冒險丟一次。 */
@Composable
internal fun RollStage(vm: LifaViewModel, text: String, label: String, who: String = "", onClose: () -> Unit, onOut: (RollOut) -> Unit = {}) {
    val meta = rememberDiceMeta(vm); val p = LifaTheme.colors
    val desk = remember { DiceDesk().apply { DiceExpr.parse(text)?.let { set(it, label) } } }
    StageOverlay(onClose) {
        Text(label, style = MaterialTheme.typography.headlineSmall, color = Color(0xFFFFF6DC)); Text(desk.expr?.text.orEmpty(), style = MaterialTheme.typography.labelLarge, color = Color(0xCCFFF6DC))
        Spacer(Modifier.height(12.dp))
        RollPad(desk, meta, height = 380.dp) { vm.logRoll(it, label, who); onOut(it) }
        NookButton("好了", onClose, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT)
    }
}

/** 骰桌：丟骰子、角色卡、戰役、一個人也能玩的神諭、霖蘅主持的小冒險。 */
@Composable
fun DiceScreen(scope: AppScope) {
    val vm = scope.vm
    var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.substringBefore("/").ifBlank { "roll" }) }
    var pc by rememberSaveable(scope.sub) { mutableStateOf(if (scope.sub.startsWith("pc/")) scope.sub.substringAfter("/") else "") }
    var camp by rememberSaveable(scope.sub) { mutableStateOf(if (scope.sub.startsWith("camp/")) scope.sub.substringAfter("/") else "") }
    val pcs = vm.recs(DiceRec.PC); val camps = vm.recs(DiceRec.CAMP)
    pcs.firstOrNull { it.id == pc }?.let { PcPage(scope, it) { pc = "" }; return }
    camps.firstOrNull { it.id == camp }?.let { CampPage(scope, it, pcs) { camp = "" }; return }
    ScreenList {
        item(key = "tabs") { ChoiceChipRow(listOf(ChipOption("roll", "擲骰", "swirl"), ChipOption("pc", "角色卡", "person", pcs.size), ChipOption("camp", "戰役", "flag", camps.size), ChipOption("solo", "一個人玩", "compass"), ChipOption("tale", "霖蘅主持", "teacup")), tab, { tab = it }) }
        when (tab) {
            "pc" -> pcTab(scope, pcs) { pc = it }
            "camp" -> campTab(scope, camps) { camp = it }
            "solo" -> item(key = "solo") { SoloTab(scope) }
            "tale" -> item(key = "tale") { TaleTab(scope) }
            else -> item(key = "roll") { RollTab(vm) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RollTab(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val meta = rememberDiceMeta(vm)
    val favs = vm.recs(DiceRec.FAV).sortedBy { it.sortOrder }; val hist = vm.recs(DiceRec.ROLL).sortedByDescending { it.at }
    val desk = remember { DiceDesk().apply { set(DiceExpr.parse("d20")!!, "") } }
    var text by rememberSaveable { mutableStateOf("d20") }
    var bad by remember { mutableStateOf(false) }
    var look by remember { mutableStateOf(false) }; var editFav by remember { mutableStateOf<RecordEntity?>(null) }; var all by rememberSaveable { mutableStateOf(false) }
    fun use(t: String, name: String = "") { val e = DiceExpr.parse(t); bad = e == null; text = t; if (e != null && !desk.st.rolling) { desk.set(e, name); SoundFx.play(Cue.PICK) } }
    /** 點骰子：同一種就多一顆 */
    fun more(n: Int) {
        val e = DiceExpr.parse(text); val d = if (n == 100) "%" else "$n"
        if (e == null || text.isBlank()) return use("1d$d")
        val i = e.terms.indexOfFirst { it.sides == n && it.keep == 0 && it.sign > 0 }
        val l = if (i >= 0) e.terms.mapIndexed { k, t -> if (k == i) t.copy(count = (t.count + 1).coerceAtMost(30)) else t } else e.terms + DiceTerm(1, n)
        use(l.withIndex().joinToString("") { (k, t) -> (if (t.sign < 0) "-" else if (k > 0) "+" else "") + t.text } + (if (e.mod > 0) "+${e.mod}" else if (e.mod < 0) "${e.mod}" else ""))
    }
    /** 拿掉一顆 */
    fun less(n: Int) { val d = desk.st.tray.dice.lastOrNull { if (n == 100) it.tens else it.shape.sides == n && !it.tens } ?: return; desk.without(d)?.let { use(it); SoundFx.play(Cue.CUT) } }
    fun mod(k: Int) { val e = DiceExpr.parse(text) ?: return; val m = e.mod + k; use(e.terms.withIndex().joinToString("") { (i, t) -> (if (t.sign < 0) "-" else if (i > 0) "+" else "") + t.text } + (if (m > 0) "+$m" else if (m < 0) "$m" else "")) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        var paint by remember { mutableStateOf<Die?>(null) }; paint?.let { d -> SkinSheet(vm, meta, d.shape.sides, d.tens) { paint = null } }
        RollPad(desk, meta, onTake = { d -> val t = desk.without(d); if (t != null) { use(t); SoundFx.play(Cue.CUT) } else use("d20") }, onHold = { paint = it }) { vm.logRoll(it, desk.label, secret = desk.secret) }
        LifaCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeaField(text, { text = it; bad = false; DiceExpr.parse(it)?.let { e -> if (!desk.st.rolling) desk.set(e, "") } }, "2d6+3、4d6kh3、d20 優勢、d%<=45", Modifier.weight(1f))
                Spacer(Modifier.width(8.dp)); IconCircleButton("undo", "回到一顆二十面", { use("d20") }, size = 46.dp, background = p.surface2)
            }
            if (bad || (text.isNotBlank() && DiceExpr.parse(text) == null)) Hint("這樣寫我看不懂。試試 2d6+3、3d6!（爆骰）、d20+4>=15。", Modifier.padding(top = 6.dp))
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) { listOf(4, 6, 8, 10, 12, 20, 100).forEach { n -> DieButton(n, desk.expr?.terms?.filter { it.sides == n }?.sumOf { it.count } ?: 0, { less(n) }) { more(n) } } }
            Hint("點一下加一顆，往上拖進盤子也可以；按住拿掉一顆。盤子裡的骰子拖出去就收走，按住可以換材質。", Modifier.padding(top = 4.dp))
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Chip("＋1", false, { mod(1) }); Chip("−1", false, { mod(-1) }); Chip("優勢", "kh1" in (desk.expr?.text ?: ""), { use("d20優勢", "優勢") }); Chip("劣勢", "kl1" in (desk.expr?.text ?: ""), { use("d20劣勢", "劣勢") }); Chip("四取三", false, { use("4d6kh3", "四取三") }); Chip("爆骰", false, { use("3d6!", "爆骰") })
                Chip("暗骰", desk.secret, { desk.secret = !desk.secret }, icon = "eye")
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("存成一鍵", { editFav = RecordEntity(TimeUtil.newId("df"), DiceRec.FAV, body = text, sortOrder = favs.size) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "star", small = true)
                NookButton("骰子樣子", { look = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "palette", small = true)
            }
        }
        if (favs.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            favs.forEach { f -> Row(Modifier.quickHold(f.title.ifBlank { f.body }, listOf(QuickItem("改一下", "edit") { editFav = f }, QuickItem("拿掉", "trash") { vm.delete(f) })).clip(RoundedCornerShape(22.dp)).background(p.surface).clickable(onClickLabel = "用這個") { use(f.body, f.title) }.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { Text(f.title.ifBlank { f.body }, style = MaterialTheme.typography.labelLarge, color = p.ink); if (f.title.isNotBlank()) Text("  ${f.body}", style = MaterialTheme.typography.labelMedium, color = p.ink2) } }
        }
        SectionHeader("剛剛丟的") { if (hist.isNotEmpty()) NookButton("清空", { vm.undoable("清空了擲骰紀錄", "swirl") { database.recordDao().getKind(DiceRec.ROLL).forEach { database.recordDao().deleteById(it.id) } } }, kind = ButtonKind.GHOST, small = true) }
        if (hist.isEmpty()) EmptyState("還沒丟過。抓起骰子甩出去看看。", icon = "swirl")
        else {
            val d20 = hist.filter { it.d("expr").startsWith("1d20") && it.d("expr").none { c -> c == '≥' || c == '≤' } }
            LifaCard { hist.take(if (all) 60 else 8).forEach { r -> RollLine(r) }; if (hist.size > 8) NookButton(if (all) "收起來" else "多看一點", { all = !all }, kind = ButtonKind.GHOST, small = true) }
            if (hist.size >= 5) Hint("最近 ${hist.size} 次裡，二十出現 ${hist.count { it.state == "crit" }} 次、一出現 ${hist.count { it.state == "fumble" }} 次${if (d20.size >= 5) "，單丟二十面的平均是 %.1f".format(d20.map { it.num }.average()) else ""}。骰子沒有動過手腳，朝上的那一面就是答案。")
        }
    }
    if (look) LookSheet(vm, meta) { look = false }
    editFav?.let { f -> CrudSheet("一鍵擲骰", listOf(FieldSpec.Text("title", "叫什麼", placeholder = "例如：短劍攻擊"), FieldSpec.Text("body", "算式", required = true)), mapOf("title" to f.title, "body" to f.body), { editFav = null }, { v -> if (DiceExpr.parse(v.str("body")) == null) "這個算式看不懂" else { vm.save(f.copy(title = v.str("title").trim(), body = v.str("body").trim())); null } }, icon = "star", isNew = favs.none { it.id == f.id }, onDelete = if (favs.any { it.id == f.id }) ({ vm.delete(f) }) else null) }
}

@Composable
private fun RollLine(r: RecordEntity) {
    val p = LifaTheme.colors
    var open by remember(r.id) { mutableStateOf(r.d("secret") != "1") }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = !open) { open = true }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (open) "${r.num.toInt()}" else "？", style = MaterialTheme.typography.titleLarge, fontFamily = Fredoka, color = when (r.state) { "crit" -> p.inkOf(p.star); "ok" -> p.inkOf(p.leaf); else -> p.ink }, modifier = Modifier.width(54.dp))
        Column(Modifier.weight(1f)) { Text(r.title + if (r.tag.isNotBlank()) "・${r.tag}" else "", style = MaterialTheme.typography.bodyMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(if (open) r.body else "暗骰，點一下看", style = MaterialTheme.typography.labelMedium, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Text(app.everley.lifaos.ui.screens.daily.agoText(r.at), style = MaterialTheme.typography.labelSmall, color = p.ink3)
    }
}

/** 只換這一種骰子的樣子 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkinSheet(vm: LifaViewModel, meta: RecordEntity, sides: Int, tens: Boolean, onClose: () -> Unit) {
    val p = LifaTheme.colors; val key = "d" + if (tens) 100 else sides; val now = skinFor(meta, sides, tens)
    TeaSheet(onClose) { Text("d${if (tens) "%" else "$sides"} 的樣子", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("只換這一種面數。材質不同，敲起來的聲音也不同。"); FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { DICE_SKINS.forEach { s -> SkinTile(s, s.id == now.id) { SoundFx.play(Cue.DROP, s.stuff.pitch); vm.save(meta.with(key to s.id)) } } }; NookButton("跟大家一樣", { vm.save(meta.with(key to "")) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.GHOST, icon = "undo") }
}
@Composable
private fun SkinTile(s: DiceSkin, on: Boolean, onClick: () -> Unit) {
    val p = LifaTheme.colors; Column(Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) p.sel else p.surface2).clickable(onClick = onClick).padding(10.dp).width(62.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(38.dp).rotate(-12f).clip(RoundedCornerShape(11.dp)).background(Brush.linearGradient(s.body.take(2).map { hexColor(it) })), contentAlignment = Alignment.Center) { Text("20", fontFamily = Fredoka, color = hexColor(s.ink), style = MaterialTheme.typography.titleMedium) }
        Text(s.name, style = MaterialTheme.typography.labelMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp)); Text(s.stuff.label, style = MaterialTheme.typography.labelSmall, color = p.ink3) }
}

/** 骰子形狀的按鈕：點一下加、往上拖丟進盤子、按住拿掉 */
@Composable
private fun DieButton(n: Int, have: Int, onLess: () -> Unit, onClick: () -> Unit) {
    val p = LifaTheme.colors; val c = LifaTheme.app; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val o = remember { Animatable(Offset.Zero, Offset.VectorConverter) }; val add by rememberUpdatedState(onClick)
    val hit = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(Modifier.zIndex(if (o.value != Offset.Zero) 9f else 0f).size(44.dp, 52.dp).graphicsLayer { translationX = o.value.x; translationY = o.value.y; val k = 1f + (o.value.getDistance() / 900f).coerceAtMost(0.25f); scaleX = k; scaleY = k; rotationZ = o.value.x * 0.12f }.pointerInput(Unit) { detectDragGestures(onDragStart = { SoundFx.play(Cue.DRAG, 1.2f); Haptics.tap(ctx) }, onDragCancel = { co.launch { o.animateTo(Offset.Zero, spring(0.6f, 400f)) } }, onDragEnd = { if (o.value.y < -70.dp.toPx()) { add(); SoundFx.play(Cue.DROP, 1.2f); co.launch { o.snapTo(Offset.Zero) } } else co.launch { o.animateTo(Offset.Zero, spring(0.6f, 400f)) } }) { ch, d -> ch.consume(); co.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { o.snapTo(o.value + d) } } }.squish(hit).combinedClickable(hit, null, onClickLabel = "加一顆 d$n", onLongClickLabel = "拿掉一顆 d$n", onLongClick = { Haptics.tap(ctx); onLess() }) { Haptics.tap(ctx); onClick() }.semantics { contentDescription = "d$n" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(42.dp)) {
            val k = when (n) { 4 -> 3; 6 -> 4; 8 -> 4; 10 -> 4; 12 -> 5; else -> 6 }; val r = size.minDimension * 0.47f; val turn = when (n) { 6 -> 45f; else -> 0f }
            val pa = Path(); for (i in 0 until k) { val a = Math.toRadians((-90 + turn + i * 360.0 / k)); val q = if (n == 10 && i % 2 == 1) 0.82f else 1f; val x = center.x + (r * q * kotlin.math.cos(a)).toFloat(); val y = center.y + (r * q * kotlin.math.sin(a)).toFloat() + if (n == 4) r * 0.18f else 0f; if (i == 0) pa.moveTo(x, y) else pa.lineTo(x, y) }; pa.close()
            drawPath(pa, c); drawPath(pa, c, style = Stroke(5.dp.toPx(), join = StrokeJoin.Round)); drawPath(pa, Color.White, alpha = 0.35f, style = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round))
        }
        Text(if (n == 100) "%" else "$n", style = MaterialTheme.typography.labelLarge, fontFamily = Fredoka, color = Color.White, modifier = Modifier.padding(top = if (n == 4) 8.dp else 0.dp))
        if (have > 0) Text("$have", style = MaterialTheme.typography.labelSmall, fontFamily = Fredoka, color = p.ink, modifier = Modifier.align(Alignment.TopEnd).clip(CircleShape).background(p.star).padding(horizontal = 5.dp, vertical = 1.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LookSheet(vm: LifaViewModel, meta: RecordEntity, onClose: () -> Unit) {
    val p = LifaTheme.colors
    TeaSheet(onClose) {
        Text("骰子和桌子的樣子", style = MaterialTheme.typography.titleLarge, color = p.ink)
        FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DICE_SKINS.forEach { s -> SkinTile(s, meta.d("skin").ifBlank { "island" } == s.id) { SoundFx.play(Cue.DROP, s.stuff.pitch); vm.save(meta.with("skin" to s.id)) } }
        }
        Text("桌布", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp))
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { listOf("#4F9E8B", "#7A6BB0", "#C77C8B", "#5E86B8", "#8A6B4F", "#3C4660").forEach { h -> Box(Modifier.size(42.dp).clip(CircleShape).background(hexColor(h)).border(if (meta.d("felt").ifBlank { "#4F9E8B" } == h) 4.dp else 0.dp, p.star, CircleShape).clickable(onClickLabel = "換桌布") { SoundFx.play(Cue.PICK); vm.save(meta.with("felt" to h)) }) } }
        ToggleRow("搖手機擲骰", meta.d("shake") == "1", { vm.save(meta.with("shake" to if (it) "1" else "")) }, Modifier.padding(top = 10.dp), "選用動作感應；關閉時不會因走動誤擲", "swirl")
        ToggleRow("直接看結果", meta.d("fast") == "1", { vm.save(meta.with("fast" to if (it) "1" else "")) }, Modifier.padding(top = 10.dp), "跳過滾動的過程，骰子還是真的丟", "bolt")
    }
}
