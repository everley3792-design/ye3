// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/ProofBook.kt
package app.everley.lifaos.ui.screens.manifest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.ManifestLogEntity
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.practiceSkill
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.viewable
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.daily.LeadCard
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

private val DOMAINS = listOf("錢" to "bells", "作品" to "palette", "身體" to "leaf", "家" to "home", "人" to "heart", "毛孩" to "paw", "小事" to "sparkle")

internal enum class ProofKind { PROOF, WRITE, ACT }

/** 證據簿的一筆：收到的證據、寫進現實的那一下、順手做完的小事，都在同一本裡。 */
internal class ProofLine(val key: String, val at: String, val kind: ProofKind, val title: String, val cell: String = "", val rec: RecordEntity? = null, val log: ManifestLogEntity? = null)

@Composable
internal fun rememberProofBook(room: OverrideRoom, cellId: String = ""): List<ProofLine> = remember(room.proofs, room.logs, room.todos, room.all, cellId) {
    val name = room.all.associate { it.id to it.label }
    fun mine(id: String) = cellId.isBlank() || id == cellId
    val a = room.proofs.filter { mine(it.refId) }.map { ProofLine(it.id, it.at, ProofKind.PROOF, it.title, name[it.refId].orEmpty(), rec = it) }
    val b = room.logs.filter { mine(it.overrideId) }.map { ProofLine(it.id, it.at, ProofKind.WRITE, it.label.ifBlank { name[it.overrideId] ?: "寫進現實" }, log = it) }
    val c = room.todos.filter { it.state == "done" && it.refId.isNotBlank() && mine(it.refId) }.map { ProofLine(it.id, it.until, ProofKind.ACT, it.title, name[it.refId].orEmpty(), rec = it) }
    (a + b + c).sortedByDescending { it.at }
}

/** 一天一段：證據是有照片的小卡，寫過的和做過的收成一張。 */
internal fun LazyListScope.proofDays(room: OverrideRoom, book: List<ProofLine>, limit: Int, onEdit: (ProofLine) -> Unit) {
    book.take(limit).groupBy { TimeUtil.nightOf(it.at) ?: room.night }.forEach { (day, list) ->
        item(key = "day_$day") {
            val p = LifaTheme.colors
            val ago = TimeUtil.daysBetween(day, room.night)
            Text(when (ago) { 0L -> "今天"; 1L -> "昨天"; else -> "${day.monthValue} 月 ${day.dayOfMonth} 日" }, style = MaterialTheme.typography.titleMedium, color = p.ink2, modifier = Modifier.padding(start = 8.dp, top = 8.dp))
        }
        list.filter { it.kind == ProofKind.PROOF }.forEachIndexed { i, l -> item(key = l.key) { l.rec?.let { ProofCard(it, l.cell, if (i % 2 == 0) -0.6f else 0.6f) { onEdit(l) } } } }
        val rest = list.filter { it.kind != ProofKind.PROOF }
        if (rest.isNotEmpty()) item(key = "did_$day") { DidCard(rest, onEdit) }
    }
}

@Composable
private fun ProofCard(e: RecordEntity, cell: String, tilt: Float, onClick: () -> Unit) {
    val p = LifaTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp).rotate(tilt).clip(RoundedCornerShape(22.dp)).background(p.surface).clickable(role = Role.Button, onClick = onClick).padding(12.dp)) {
        if (e.images.isNotEmpty()) Pic(e.images.first(), Modifier.fillMaxWidth().padding(bottom = 10.dp).aspectRatio(1.6f).clip(RoundedCornerShape(14.dp)).viewable(e.images, 0, e.title), edge = 1080, description = e.title)
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon(DOMAINS.firstOrNull { it.first == e.tag }?.second ?: "sparkle", null, size = 30.dp); Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(e.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                val from = cell.ifBlank { e.d("from") }
                if (from.isNotBlank()) Hint(from)
            }
        }
        if (e.body.isNotBlank()) Text(e.body, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DidCard(list: List<ProofLine>, onEdit: (ProofLine) -> Unit) {
    val p = LifaTheme.colors
    val wrote = list.filter { it.kind == ProofKind.WRITE }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface.copy(alpha = 0.72f)).padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (wrote.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("stamp", "寫進現實", size = 26.dp); Spacer(Modifier.width(10.dp))
            FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                wrote.forEach { l ->
                    val g = l.log
                    // 數字真的有變才寫出來
                    val change = if (g != null && g.toValue.isNotBlank() && g.fromValue != g.toValue) "　${g.fromValue.ifBlank { "0" }} → ${g.toValue}" else ""
                    Text(l.title + change, style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.clip(RoundedCornerShape(50)).background(p.mix(p.indigo, 0.18f)).clickable(role = Role.Button) { onEdit(l) }.padding(horizontal = 13.dp, vertical = 8.dp))
                }
            }
        }
        list.filter { it.kind == ProofKind.ACT }.forEach { l ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                LifaIcon(l.rec?.tag.orEmpty().ifBlank { "check" }, null, size = 26.dp); Spacer(Modifier.width(10.dp))
                Text(l.title, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f))
                LifaIcon("check", "做好了", size = 17.dp, tint = p.inkOf(p.leaf))
            }
        }
    }
}

/** 收一件、改一件；寫進現實的那一筆也可以改日期、補一句話，或自己補記。 */
@Composable
internal fun ProofEditor(room: OverrideRoom, l: ProofLine, onClose: () -> Unit) {
    val vm = room.vm
    val e = l.rec
    val g = l.log
    if (g != null) {
        val new = room.logs.none { it.id == g.id }
        CrudSheet(
            if (new) "補記一筆" else "改這一筆", listOf(FieldSpec.Text("label", "哪一件事", required = true), FieldSpec.Text("note", "那句話", multiline = true), FieldSpec.Text("fromValue", "原本"), FieldSpec.Text("toValue", "現在"), FieldSpec.Date("date", "哪一天")),
            mapOf("label" to g.label, "note" to g.note, "fromValue" to g.fromValue, "toValue" to g.toValue, "date" to (TimeUtil.nightOf(g.at) ?: room.night).toString()), onDismiss = onClose, icon = "stamp", isNew = new,
            onSave = { v ->
                val d = runCatching { java.time.LocalDate.parse(v.str("date")) }.getOrNull()
                val at = if (d != null && d != TimeUtil.nightOf(g.at)) TimeUtil.startOfDayIso(d, 12) else g.at.ifBlank { TimeUtil.nowIso() }
                vm.save(g.copy(label = v.str("label").trim(), fromValue = v.str("fromValue"), toValue = v.str("toValue"), note = v.str("note"), at = at, updatedAt = TimeUtil.nowIso()), v.str("label").trim()); null
            },
            onDelete = if (new) null else ({ vm.delete(g) }),
        )
        return
    }
    if (e == null) return
    val new = room.proofs.none { it.id == e.id }
    val cells = listOf(Option("", "哪一格都不是")) + room.all.filter { !it.archived || it.id == e.refId }.sortedBy { it.id != e.refId }.map { Option(it.id, it.label) }
    CrudSheet(
        if (new) "收一件證據" else "改這一件",
        listOf(FieldSpec.Text("title", "發生了什麼", required = true, placeholder = "例如：想喝的那杯剛好第二件半價"), FieldSpec.Pick("tag", "哪一類", DOMAINS.map { Option(it.first, it.first) }), FieldSpec.Picture("pic", "照片（可以不放）", round = false), FieldSpec.Pick("ref", "是哪一格的", cells), FieldSpec.Text("body", "想多寫一點的話", multiline = true)),
        mapOf("title" to e.title, "tag" to e.tag, "ref" to e.refId, "pic" to e.images.firstOrNull().orEmpty(), "body" to e.body), onDismiss = onClose, icon = "sparkle", isNew = new,
        onSave = { v ->
            SoundFx.play(Cue.PROOF)
            val pics = (listOf(v.str("pic")) + e.images.drop(1)).filter { it.isNotBlank() }
            vm.save(e.copy(title = v.str("title").trim(), tag = v.str("tag").ifBlank { "小事" }, refId = v.str("ref"), body = v.str("body"), images = pics, at = e.at.ifBlank { TimeUtil.nowIso() }, updatedAt = TimeUtil.nowIso()), if (new) "" else v.str("title").trim())
            if (new) vm.act("證據簿", "sparkle") { practiceSkill("sk_manifest", 12) }
            null
        },
        onDelete = if (new) null else ({ vm.delete(e) }),
    )
}

/** 證據簿：成真的事、寫進現實的每一天、順手做過的小事，照日子排成一本。 */
@Composable
fun EvidenceScreen(scope: AppScope) {
    val room = rememberOverrideRoom(scope)
    val p = LifaTheme.colors
    val book = rememberProofBook(room)
    var kind by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf("") }
    var limit by rememberSaveable { mutableIntStateOf(50) }
    var edit by remember { mutableStateOf<ProofLine?>(null) }
    var flip by remember { mutableStateOf<RecordEntity?>(null) }
    fun fresh(cell: String = ""): ProofLine { val r = freshProof(room.all.firstOrNull { it.id == cell }).let { if (tag.isNotBlank()) it.copy(tag = tag) else it }; return ProofLine(r.id, r.at, ProofKind.PROOF, "", rec = r) }
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(room.all.isEmpty()) { if (!asked && scope.sub.startsWith("new") && room.all.isNotEmpty()) { asked = true; edit = fresh(scope.sub.substringAfter(':', "")) } }

    val list = book.filter { l -> (kind.isBlank() || l.kind.name == kind) && (tag.isBlank() || l.rec?.tag == tag && l.kind == ProofKind.PROOF) }
    fun n(k: ProofKind) = book.count { it.kind == k }
    ScreenList {
        item(key = "lead") {
            LeadCard("sparkle", "證據簿", "記錄願望、生活中實際發生的事，以及自己做過的行動。不必為每件事找意義。", p.star) {
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("收一件", { edit = fresh() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "plus")
                    if (room.proofs.isNotEmpty()) NookButton("翻一件給我看", { flip = room.proofs.filter { it.id != flip?.id }.randomOrNull() ?: room.proofs.first(); SoundFx.play(Cue.FLIP) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh")
                }
            }
        }
        flip?.let { f ->
            item(key = "flip") {
                LifaCard(accent = p.sakura) {
                    if (f.images.isNotEmpty()) Pic(f.images.first(), Modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(22.dp)).viewable(f.images, 0, f.title), edge = 1080)
                    Text(f.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = if (f.images.isEmpty()) 0.dp else 10.dp))
                    Hint(TimeUtil.friendly(f.at) + if (f.body.isNotBlank()) "・${f.body}" else "")
                }
            }
        }
        item(key = "kinds") {
            ChoiceChipRow(listOf(ChipOption("", "全部", count = book.size), ChipOption(ProofKind.PROOF.name, "證據", "sparkle", n(ProofKind.PROOF)), ChipOption(ProofKind.WRITE.name, "寫進現實", "stamp", n(ProofKind.WRITE)), ChipOption(ProofKind.ACT.name, "順手做的", "check", n(ProofKind.ACT))), kind, { kind = it; if (it != ProofKind.PROOF.name) tag = "" })
        }
        if (kind == ProofKind.PROOF.name) item(key = "tags") { ChoiceChipRow(listOf(ChipOption("", "每一類")) + DOMAINS.map { ChipOption(it.first, it.first, it.second) }, tag, { tag = it }) }
        if (list.isEmpty()) item(key = "none") { EmptyState(when (kind) { ProofKind.WRITE.name -> "還沒有寫過。到現實覆寫，按住三秒就有第一筆。"; ProofKind.ACT.name -> "還沒有。在現實覆寫按「＋」，做完打勾就會來這裡。"; else -> "還沒有紀錄。可以從生活中的一件小事開始。" }, icon = "sparkle") }
        proofDays(room, list, limit) { edit = it }
        if (list.size > limit) item(key = "older") { NookButton("再往前翻", { SoundFx.play(Cue.PAGE); limit += 60 }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "book") }
        if (kind == ProofKind.WRITE.name) item(key = "add") {
            NookButton("自己補記一筆", { val g = ManifestLogEntity(TimeUtil.newId("mlg"), "", at = TimeUtil.nowIso()); edit = ProofLine(g.id, g.at, ProofKind.WRITE, "", log = g) }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "plus")
        }
    }
    edit?.let { l -> ProofEditor(room, l) { edit = null } }
}
