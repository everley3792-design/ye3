// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/OcMap.kt
package app.everley.lifaos.ui.screens.manifest

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.CreateBook
import app.everley.lifaos.data.local.entity.OcEntity
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.SpeciesEntity
import app.everley.lifaos.data.repository.KitRec
import app.everley.lifaos.data.repository.kitDone
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.Portrait
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.rememberSnapper
import app.everley.lifaos.ui.components.snap
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.care.pdfOf
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.screens.tea.TextEditSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

// ───────────────────────────── 關係圖 ─────────────────────────────

/** 圖上只放得下短的名字：「Arlo Wintergreen」寫成 Arlo。 */
private fun short(name: String) = name.trim().let { if (it.length > 9) it.substringBefore(' ') else it }

/** 還沒擺過的角色先圍成一圈，不會疊在一起。 */
private fun ringSpot(i: Int, n: Int): Offset {
    if (n <= 1) return Offset(0.5f, 0.5f)
    val a = -Math.PI / 2 + 2 * Math.PI * i / n
    return Offset(0.5f + 0.35f * cos(a).toFloat(), 0.48f + 0.36f * sin(a).toFloat())
}

/**
 * OC 關係圖：拖頭像就搬家；點一下頭像會長出一顆線球，把線球拖到另一個人身上就連起來。
 * 不想拖的話，點完頭像也能直接從下面的名單選人。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OcBoard(vm: LifaViewModel, ocs: List<OcEntity>, self: Set<String> = emptySet(), onNew: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val dens = LocalDensity.current
    val spots = vm.recs(KitRec.OCSPOT).associateBy { it.refId }
    val ties = vm.recs(KitRec.OCLINK)
    val here = ocs.filter { spots[it.id]?.state != "off" }
    val away = ocs.filter { spots[it.id]?.state == "off" }
    var box by remember { mutableStateOf(IntSize.Zero) }
    val moving = remember { mutableStateMapOf<String, Offset>() }
    // 橫放、直放換了大小，就改用存好的比例重新算位置
    androidx.compose.runtime.LaunchedEffect(box) { moving.clear() }
    var on by rememberSaveable { mutableStateOf("") }
    var thread by remember { mutableStateOf<Offset?>(null) }
    var make by remember { mutableStateOf<Pair<String, String>?>(null) }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    val snapper = rememberSnapper()
    val face = 62.dp
    val faceR = with(dens) { face.toPx() } / 2
    fun at(o: OcEntity): Offset {
        moving[o.id]?.let { return it }
        val s = spots[o.id]
        // 我自己站在中間，其他人圍著我
        val mid = here.firstOrNull { it.id in self }?.id
        val round = here.filter { it.id != mid }
        val f = if (s != null && s.num > 0) Offset(s.num.toFloat(), s.num2.toFloat()) else if (o.id == mid && round.isNotEmpty()) Offset(0.5f, 0.48f) else ringSpot(round.indexOfFirst { it.id == o.id }.coerceAtLeast(0), if (mid == null) here.size else maxOf(round.size, 2))
        return Offset(f.x * box.width, f.y * box.height)
    }
    fun hold(v: Offset) = Offset(v.x.coerceIn(faceR + 6, (box.width - faceR - 6).coerceAtLeast(faceR + 7)), v.y.coerceIn(faceR + 6, (box.height - faceR * 1.7f).coerceAtLeast(faceR + 7)))
    fun keep(id: String, v: Offset) { if (box.width > 0) vm.save(RecordEntity("spot_$id", KitRec.OCSPOT, refId = id, num = (v.x / box.width).toDouble(), num2 = (v.y / box.height).toDouble())) }

    var tidy by remember { mutableStateOf(false) }
    // 用彈簧把大家拉開、把有關係的拉近，看著它自己排好
    androidx.compose.runtime.LaunchedEffect(tidy) {
        if (!tidy || box.width == 0) return@LaunchedEffect
        val sp = app.everley.lifaos.data.content.WorldBook.Springs(here.map { it.id }, ties.map { it.refId to it.d("to") }, here.associate { o -> val v = at(o); o.id to (v.x / box.width to v.y / box.height) })
        var n = 0; while (n++ < 260) androidx.compose.runtime.withFrameNanos { sp.step(1 / 60f); sp.ids.forEachIndexed { i, id -> moving[id] = hold(Offset(sp.x[i] * box.width, sp.y[i] * box.height)) } }
        sp.ids.forEach { id -> moving[id]?.let { keep(id, it) } }; tidy = false; SoundFx.play(Cue.STAMP)
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (here.size > 2) NookButton(if (tidy) "正在排……" else "自動排好", { if (!tidy) { tidy = true; SoundFx.play(Cue.PULL) } }, kind = ButtonKind.GHOST, icon = "yarn", small = true)
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.82f).snap(snapper).clip(RoundedCornerShape(34.dp)).background(p.surface).onSizeChanged { box = it }
                .clickable(remember { MutableInteractionSource() }, null) { on = "" },
        ) {
            // 格線像一張舊方格紙
            Canvas(Modifier.fillMaxSize()) { val g = 26.dp.toPx(); var x = g; while (x < size.width) { drawLine(p.line.copy(alpha = 0.35f), Offset(x, 0f), Offset(x, size.height), 1f); x += g }; var y = g; while (y < size.height) { drawLine(p.line.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), 1f); y += g } }
            if (box.width > 0) {
                val seenPair = HashMap<String, Int>()
                val mids = ArrayList<Pair<RecordEntity, Offset>>()
                val lines = ties.mapNotNull { t ->
                    val a = here.firstOrNull { it.id == t.refId } ?: return@mapNotNull null
                    val b = here.firstOrNull { it.id == t.d("to") } ?: return@mapNotNull null
                    val key = listOf(a.id, b.id).sorted().joinToString("|")
                    val k = seenPair.getOrDefault(key, 0); seenPair[key] = k + 1
                    val pa = at(a); val pb = at(b)
                    val len = hypot(pb.x - pa.x, pb.y - pa.y).coerceAtLeast(1f)
                    // 同一對人有好幾條線就往兩側彎開
                    val side = (if (k % 2 == 0) 1 else -1) * (0.13f + 0.17f * (k / 2) + if (k > 0) 0.09f else 0f) * (if (a.id < b.id) 1 else -1)
                    val c = Offset((pa.x + pb.x) / 2 - (pb.y - pa.y) / len * len * side, (pa.y + pb.y) / 2 + (pb.x - pa.x) / len * len * side)
                    mids += t to Offset(pa.x * 0.25f + c.x * 0.5f + pb.x * 0.25f, pa.y * 0.25f + c.y * 0.5f + pb.y * 0.25f)
                    Triple(t, Triple(pa, c, pb), hexColor(t.d("hex").ifBlank { "#4FB3A5" }))
                }
                Canvas(Modifier.fillMaxSize()) {
                    lines.forEach { (t, q, col) ->
                        val (a, c, b) = q
                        val path = Path().apply { moveTo(a.x, a.y); quadraticTo(c.x, c.y, b.x, b.y) }
                        drawPath(path, col.copy(alpha = 0.85f), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                        // 有方向的關係，在快到對方的地方畫一個小箭頭
                        if (t.d("dir") == "1") {
                            val d = Offset(b.x - c.x, b.y - c.y); val l = hypot(d.x, d.y).coerceAtLeast(1f); val u = Offset(d.x / l, d.y / l)
                            val tip = Offset(b.x - u.x * (faceR + 7.dp.toPx()), b.y - u.y * (faceR + 7.dp.toPx())); val w = 9.dp.toPx()
                            drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(tip.x - u.x * w * 1.5f - u.y * w * 0.8f, tip.y - u.y * w * 1.5f + u.x * w * 0.8f); lineTo(tip.x - u.x * w * 1.5f + u.y * w * 0.8f, tip.y - u.y * w * 1.5f - u.x * w * 0.8f); close() }, col)
                        }
                    }
                    val from = here.firstOrNull { it.id == on }
                    val e = thread
                    if (from != null && e != null) { val a = at(from); drawPath(Path().apply { moveTo(a.x, a.y); quadraticTo((a.x + e.x) / 2, (a.y + e.y) / 2 + 30.dp.toPx(), e.x, e.y) }, p.sel2, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round)) }
                }
                here.forEach { o ->
                    // 還沒有配色的角色，各自分到一種底色才認得出來
                    val c = o.palette.firstOrNull()?.let { hexColor(it) } ?: listOf(p.sakura, p.mint, p.star, p.ice, p.leaf, p.indigo)[ocs.indexOf(o).coerceAtLeast(0) % 6]
                    val sel = o.id == on
                    val now by rememberUpdatedState(at(o))
                    Column(
                        Modifier.offset { val v = at(o); IntOffset((v.x - 48.dp.toPx()).roundToInt(), (v.y - faceR).roundToInt()) }.width(96.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(face).shadow(if (sel) 10.dp else 3.dp, CircleShape).clip(CircleShape).background(if (sel) p.sel else Color.White)
                                .pointerInput(o.id, box) {
                                    detectDragGestures(
                                        onDragStart = { moving[o.id] = now; SoundFx.play(Cue.DRAG); Haptics.tick(ctx) },
                                        onDragEnd = { moving[o.id]?.let { keep(o.id, it) }; SoundFx.play(Cue.DROP) },
                                        onDragCancel = { moving.remove(o.id) },
                                    ) { ch, d -> ch.consume(); moving[o.id] = hold((moving[o.id] ?: now) + d) }
                                }
                                .clickable(remember { MutableInteractionSource() }, null, role = Role.Button) { SoundFx.play(Cue.PICK); on = if (sel) "" else o.id }
                                .semantics { contentDescription = o.name }.padding(4.dp),
                        ) { Portrait(o.imageUri, size = face - 8.dp, background = p.mix(c, 0.45f)) { Text(app.everley.lifaos.ui.i18n.Lang.t(o.name).take(1), style = MaterialTheme.typography.titleLarge, color = p.inkOf(c)) } }
                        Text(short(o.name) + if (o.id in self) "・我" else "", style = MaterialTheme.typography.labelMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(50)).background(p.surface.copy(alpha = 0.86f)).padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
                mids.forEach { (t, m) ->
                    val col = hexColor(t.d("hex").ifBlank { "#4FB3A5" })
                    Row(
                        Modifier.offset { IntOffset((m.x - 60.dp.toPx()).roundToInt(), (m.y - 14.dp.toPx()).roundToInt()) }.width(120.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFFFDF4)).border(2.dp, col, RoundedCornerShape(50)).clickable(role = Role.Button) { SoundFx.play(Cue.TAP); edit = t }.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            LifaIcon(t.tag.ifBlank { "heart" }, null, size = 16.dp); Spacer(Modifier.width(4.dp))
                            Text(t.title, style = MaterialTheme.typography.labelSmall, color = Color(0xFF5B4636), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                // 線球：點了誰，就從誰身上長出來
                here.firstOrNull { it.id == on }?.let { o ->
                    val home = at(o) + Offset(faceR * 0.86f, -faceR * 0.86f)
                    val pos by rememberUpdatedState(home)
                    Box(
                        Modifier.offset { val v = thread ?: home; IntOffset((v.x - 20.dp.toPx()).roundToInt(), (v.y - 20.dp.toPx()).roundToInt()) }.size(40.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(p.surface).border(3.dp, p.star, CircleShape)
                            .pointerInput(o.id, box) {
                                detectDragGestures(
                                    onDragStart = { thread = pos; SoundFx.play(Cue.DRAG); Haptics.tick(ctx) },
                                    onDragEnd = {
                                        val e = thread
                                        val hit = here.filter { it.id != o.id }.minByOrNull { x -> val v = at(x); hypot(v.x - (e?.x ?: 0f), v.y - (e?.y ?: 0f)) }?.takeIf { x -> val v = at(x); e != null && hypot(v.x - e.x, v.y - e.y) < faceR * 1.7f }
                                        thread = null
                                        if (hit != null) { SoundFx.play(Cue.STEP); make = o.id to hit.id }
                                    },
                                    onDragCancel = { thread = null },
                                ) { ch, d -> ch.consume(); thread = (thread ?: pos) + d }
                            }.semantics { contentDescription = "拖到另一個人身上連起來" },
                        contentAlignment = Alignment.Center,
                    ) { LifaIcon("yarn", null, size = 28.dp) }
                }
            }
            if (ocs.isEmpty()) Column(Modifier.align(Alignment.Center).padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Pic("art:relation", Modifier.fillMaxWidth(0.8f).aspectRatio(1.2f).clip(RoundedCornerShape(26.dp)), edge = 820)
                Text("還沒有角色可以連", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 12.dp))
                NookButton("新增角色", onNew, Modifier.padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "plus")
            }
        }
        val who = here.firstOrNull { it.id == on }
        if (who != null) LifaCard {
            Text("${who.name}和誰有關係？", style = MaterialTheme.typography.titleMedium, color = p.ink)
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                here.filter { it.id != who.id }.forEach { o -> Chip(o.name, false, { make = who.id to o.id }) }
                Chip("先收起來", false, { val v = at(who); vm.save(RecordEntity("spot_${who.id}", KitRec.OCSPOT, refId = who.id, state = "off", num = (v.x / box.width.coerceAtLeast(1)).toDouble(), num2 = (v.y / box.height.coerceAtLeast(1)).toDouble())); on = "" }, icon = "box")
            }
        } else Hint(if (here.size < 2) "有兩個角色就能連線。" else "拖頭像可以搬位置。點頭像會長出一顆線球，拖到另一個人身上就連起來。")
        if (away.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { away.forEach { o -> Chip("放回 ${o.name}", false, { spots[o.id]?.let { vm.save(it.copy(state = "")) } }, icon = "plus") } }
        if (ocs.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("存成圖", { on = ""; co.launch { kotlinx.coroutines.delay(120); snapper.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "關係圖"), "image/png", "關係圖") } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "send")
            NookButton("重新圍一圈", { LifaMessenger.ask("要把大家排回一圈嗎？線會留著。", listOf("排回去", "先不要")) { if (it == 0) { moving.clear(); here.forEach { o -> spots[o.id]?.let { s -> vm.delete(s) } } } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh")
        }
    }

    make?.let { (a, b) ->
        val oa = ocs.firstOrNull { it.id == a }; val ob = ocs.firstOrNull { it.id == b }
        if (oa != null && ob != null) TieSheet(oa.name, ob.name, null, { make = null }) { r ->
            vm.act("連起來了", "yarn") { save(r.copy(id = TimeUtil.newId("ol"), refId = a, at = TimeUtil.nowIso()).with("to" to b)); kitDone("oclink", 30, "sk_write", 6, "write", "${oa.name}和${ob.name}") }
            make = null; on = ""
        }
    }
    edit?.let { t ->
        val oa = ocs.firstOrNull { it.id == t.refId }; val ob = ocs.firstOrNull { it.id == t.d("to") }
        if (oa != null && ob != null) TieSheet(oa.name, ob.name, t, { edit = null }, onCut = { vm.delete(t); edit = null }) { r -> vm.save(r); edit = null }
    }
}

/** 選一種關係、寫一句。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TieSheet(a: String, b: String, old: RecordEntity?, onClose: () -> Unit, onCut: (() -> Unit)? = null, onDone: (RecordEntity) -> Unit) {
    val p = LifaTheme.colors
    var kind by remember { mutableStateOf(CreateBook.ties.firstOrNull { it.name == old?.title } ?: if (old == null) CreateBook.ties.first() else CreateBook.ties.last()) }
    var own by remember { mutableStateOf(if (old != null && CreateBook.ties.none { it.name == old.title }) old.title else "") }
    var note by remember { mutableStateOf(old?.body.orEmpty()) }
    val owe = kind.name.startsWith("欠") || kind.name == "喜歡"
    TeaSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(if (owe) "$a ${kind.name.replace("欠", "欠 $b ").replace("喜歡", "喜歡 $b")}" else "$a 和 $b", style = MaterialTheme.typography.titleLarge, color = p.ink)
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { CreateBook.ties.forEach { t -> Chip(t.name, t == kind, { kind = t }, icon = t.icon) } }
            if (kind.name == "自己寫") TeaField(own, { own = it.take(8) }, "八個字以內，例如：同一個夢", Modifier.fillMaxWidth().padding(top = 10.dp))
            TeaField(note, { note = it }, "發生過什麼？（可以不寫）", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 3)
            NookButton(if (old == null) "連起來" else "收好", {
                val title = if (kind.name == "自己寫") own.trim().ifBlank { "有關係" } else kind.name
                onDone((old ?: RecordEntity("", KitRec.OCLINK)).copy(title = title, body = note.trim(), tag = kind.icon).with("hex" to kind.hex, "dir" to if (owe) "1" else ""))
            }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
            if (onCut != null) NookButton("剪掉這條線", onCut, Modifier.fillMaxWidth().padding(top = 6.dp), kind = ButtonKind.GHOST, icon = "x")
        }
    }
}

// ───────────────────────────── 物種護照 ─────────────────────────────

/** 公開規則：每一題選「可以／先問我／不可以」，沒選的不會出現在公開版。 */
private val RULES = listOf(
    "fan" to "畫同人圖", "chara" to "做自己的角色", "trade" to "交換、轉讓角色", "sell" to "拿去販售", "edit" to "改動設定", "repost" to "轉貼圖片", "ai" to "拿去餵 AI",
)
private val ANSWERS = listOf("ok" to "可以", "ask" to "先問我", "no" to "不可以")

/**
 * 物種護照：封面、特徵、介紹、住民、規則五頁。
 * 右邊的「公開版」只印你打開的那幾頁，介紹可以另外寫一份給外面看的，不會動到原本的設定。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpeciesPassport(scope: AppScope, s: SpeciesEntity, onClose: () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val rec = vm.recs("sppass").firstOrNull { it.id == "sp_${s.id}" } ?: RecordEntity("sp_${s.id}", "sppass", refId = s.id)
    val ocs = vm.rows("ocs") { it.ocDao().observeAll() }.filter { it.speciesId == s.id }
    val works = vm.rows("rec_artwork") { it.recordDao().observeKind(app.everley.lifaos.data.local.entity.Rec.ARTWORK) }.filter { it.images.isNotEmpty() && it.d("species") == s.id }
    val col = hexColor(s.colorHex)
    val ink = Color(0xFF4A3A2C); val soft = Color(0xFF8A715B); val paper = Color(0xFFFFF9EA)
    var writing by remember { mutableStateOf("") }
    val snapper = rememberSnapper()
    fun shown(k: String) = rec.d("hide_$k") != "1"
    fun flip(k: String) = vm.save(rec.with("hide_$k" to if (shown(k)) "1" else ""))
    val player by vm.player.collectAsStateWithLifecycle()
    val sign = rec.d("sign").ifBlank { player.signature.ifBlank { player.nickname } }
    val pub = rec.d("pub").ifBlank { s.description.replace("（設定可在這裡補完）", "").trim() }
    androidx.activity.compose.BackHandler { onClose() }

    ScreenList {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NookButton("回物種", onClose, kind = ButtonKind.GHOST, icon = "back", small = true)
                Text("${s.name}的護照", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        item(key = "cover") {
            Box(Modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(34.dp)).background(p.mix(col, 0.5f))) {
                Pic(works.firstOrNull { it.fav }?.images?.firstOrNull() ?: works.firstOrNull()?.images?.firstOrNull() ?: "art:passport_book", Modifier.fillMaxSize(), edge = 1200)
                Column(Modifier.align(Alignment.BottomStart).padding(14.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xE6FFFDF4)).padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(s.name, style = MaterialTheme.typography.titleLarge, color = ink)
                    Text(if (s.closedSpecies) "封閉物種" else "開放物種", style = MaterialTheme.typography.labelMedium, color = soft)
                }
            }
        }
        item(key = "rules") {
            LifaCard {
                Text("別人可以拿牠做什麼？", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Hint("沒選的題目不會印在公開版上。", Modifier.padding(bottom = 6.dp))
                RULES.forEach { (k, name) ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(name, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { ANSWERS.forEach { (v, l) -> Chip(l, rec.d("r_$k") == v, { vm.save(rec.with("r_$k" to if (rec.d("r_$k") == v) "" else v)) }) } }
                    }
                }
                NookButton(if (rec.d("more").isBlank()) "補一段自己的規則" else "改自己寫的規則", { writing = "more" }, Modifier.padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "edit", small = true)
            }
        }
        item(key = "pick") {
            LifaCard {
                Text("公開版要放什麼", style = MaterialTheme.typography.titleMedium, color = p.ink)
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("traits" to "特徵", "intro" to "介紹", "people" to "住民", "rules" to "規則", "art" to "圖").forEach { (k, l) -> Chip(l, shown(k), { flip(k) }) }
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("寫給外面看的介紹", { writing = "pub" }, Modifier.weight(1.4f), kind = ButtonKind.SOFT, icon = "edit", small = true)
                    NookButton("署名", { writing = "sign" }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "person", small = true)
                }
            }
        }
        item(key = "page") {
            Column(Modifier.fillMaxWidth().snap(snapper).clip(RoundedCornerShape(30.dp)).background(paper).border(4.dp, col.copy(alpha = 0.6f), RoundedCornerShape(30.dp)).padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("物種護照", style = MaterialTheme.typography.labelLarge, color = soft)
                        Text(s.name, style = MaterialTheme.typography.headlineSmall, color = ink)
                        Text(if (s.closedSpecies) "封閉物種・製作前請先聯絡作者" else "開放物種", style = MaterialTheme.typography.bodySmall, color = soft)
                    }
                    Box(Modifier.size(66.dp).clip(CircleShape).background(col.copy(alpha = 0.35f)).border(3.dp, col, CircleShape), contentAlignment = Alignment.Center) { LifaIcon("paw", null, size = 34.dp) }
                }
                if (shown("art") && works.isNotEmpty()) Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { works.take(3).forEach { w -> Pic(w.images.first(), Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp)), edge = 480) } }
                if (shown("traits") && s.traits.isNotEmpty()) { Head("特徵", col, ink); s.traits.forEach { Text("・$it", style = MaterialTheme.typography.bodyMedium, color = ink, modifier = Modifier.padding(top = 3.dp)) } }
                if (shown("intro") && pub.isNotBlank()) { Head("介紹", col, ink); Text(pub, style = MaterialTheme.typography.bodyMedium, color = ink) }
                if (shown("people") && ocs.isNotEmpty()) {
                    Head("住民", col, ink)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ocs.forEach { o -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(72.dp)) { Portrait(o.imageUri, size = 54.dp, background = col.copy(alpha = 0.35f)) { Text(app.everley.lifaos.ui.i18n.Lang.t(o.name).take(1), style = MaterialTheme.typography.titleMedium, color = ink) }; Text(o.name, style = MaterialTheme.typography.labelSmall, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) } }
                    }
                }
                val rl = RULES.mapNotNull { (k, n) -> ANSWERS.firstOrNull { it.first == rec.d("r_$k") }?.let { Triple(n, it.first, it.second) } }
                if (shown("rules") && (rl.isNotEmpty() || rec.d("more").isNotBlank())) {
                    Head("規則", col, ink)
                    rl.forEach { (n, v, l) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            LifaIcon(when (v) { "ok" -> "check"; "no" -> "x"; else -> "mail" }, null, size = 18.dp, tint = when (v) { "ok" -> Color(0xFF5FAE5A); "no" -> Color(0xFFD9785F); else -> Color(0xFFC98F2E) })
                            Text(n, style = MaterialTheme.typography.bodyMedium, color = ink, modifier = Modifier.weight(1f).padding(start = 10.dp)); Text(l, style = MaterialTheme.typography.labelLarge, color = soft)
                        }
                    }
                    if (rec.d("more").isNotBlank()) Text(rec.d("more"), style = MaterialTheme.typography.bodySmall, color = ink, modifier = Modifier.padding(top = 6.dp))
                }
                Text("設定與圖 © $sign", style = MaterialTheme.typography.labelSmall, color = soft, modifier = Modifier.padding(top = 18.dp).align(Alignment.End))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("存成圖", { co.launch { snapper.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "${s.name}公開版"), "image/png", s.name); vm.act("公開版做好了", "passport") { kitDone("sppass", 40, "sk_write", 8, "write", s.name) } } } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "send")
                NookButton("PDF", { co.launch { snapper.bitmap()?.let { ShareOut.send(ctx, pdfOf(ctx, listOf(it), "${s.name}.pdf"), "application/pdf", s.name) } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "scroll")
                NookButton("複製規則", {
                    val t = RULES.mapNotNull { (k, n) -> ANSWERS.firstOrNull { it.first == rec.d("r_$k") }?.let { "$n：${it.second}" } } + listOf(rec.d("more")).filter { it.isNotBlank() }
                    if (t.isEmpty()) LifaMessenger.banner("規則還沒選", s.name, "book") else ShareOut.copy(ctx, (listOf("${s.name}（${if (s.closedSpecies) "封閉物種" else "開放物種"}）") + t).joinToString("\n"), "物種規則")
                }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "copy")
            }
        }
        if (works.isEmpty()) item { Hint("在「作品」把圖連到${s.name}，封面和公開版就會用那張。") }
    }
    when (writing) {
        "pub" -> TextEditSheet("寫給外面看的介紹", pub, "收好", { writing = "" }, lines = 8) { vm.save(rec.with("pub" to it.trim())); writing = "" }
        "more" -> TextEditSheet("自己的規則", rec.d("more"), "收好", { writing = "" }, lines = 6) { vm.save(rec.with("more" to it.trim())); writing = "" }
        "sign" -> TextEditSheet("署名", sign, "收好", { writing = "" }, lines = 1) { vm.save(rec.with("sign" to it.trim().take(30))); writing = "" }
    }
}

@Composable
private fun Head(t: String, c: Color, ink: Color) = Row(Modifier.padding(top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.width(6.dp).height(18.dp).clip(RoundedCornerShape(50)).background(c)); Text(t, style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.padding(start = 8.dp))
}
