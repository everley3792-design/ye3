// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/AcheTab.kt
package app.everley.lifaos.ui.screens.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PhotoStrip
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

private val WHERE = listOf("頭", "眼睛", "喉嚨", "胸口", "肚子", "背", "關節", "皮膚", "牙齒", "全身", "說不上來")
private val HOW = listOf("有一點", "很明顯", "很不舒服")

/** 「頭・很明顯」 */
fun acheLine(r: RecordEntity): String = listOf(r.d("where"), r.d("how")).filter { it.isNotBlank() }.joinToString("・")

/** 不舒服的紀錄：哪裡、多明顯，點兩下就記好。看診的時候會排進給醫師的那一頁。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcheTab(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val all = vm.recs(Rec.ACHE).sortedByDescending { it.at }
    var where by rememberSaveable { mutableStateOf(listOf<String>()) }
    var how by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LifaCard(accent = p.sakura) {
            Text("哪裡不舒服", style = MaterialTheme.typography.titleLarge, color = p.ink)
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { WHERE.forEach { w -> Chip(w, w in where, { where = if (w in where) where - w else where + w }) } }
            Text("多明顯", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { HOW.forEach { h -> Chip(h, h == how, { how = h }) } }
            TeaField(note, { note = it }, "什麼時候開始、像什麼感覺（可以不寫）", Modifier.fillMaxWidth().padding(top = 12.dp), lines = 2)
            NookButton("記下來", {
                vm.put(RecordEntity(TimeUtil.newId("ac"), Rec.ACHE, title = "不舒服", body = note.trim(), at = TimeUtil.nowIso(), data = mapOf("where" to where.joinToString("、"), "how" to how)), "記好了", "heart"); where = emptyList(); how = ""; note = ""
            }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "check", enabled = where.isNotEmpty())
            Hint("突然胸口很痛、喘不過氣、半邊沒力或說話不清楚，先打 119，不用先記。", Modifier.padding(top = 10.dp))
        }
        NookButton("看看附近能打給誰", { scope.open("help") }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "phone", small = true)
        if (all.isNotEmpty()) SectionHeader("記過的 ${all.size}") { NookButton("給醫師的一頁", { scope.open("weekly") }, kind = ButtonKind.GHOST, icon = "scroll", small = true) }
        all.take(40).forEach { r ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.surface).clickable(role = Role.Button) { edit = r }.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("heart", null, size = 26.dp); Spacer(Modifier.width(10.dp)); Text(acheLine(r).ifBlank { "不舒服" }, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); Hint(TimeUtil.friendly(r.at)) }
                if (r.body.isNotBlank()) Text(r.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp))
                if (r.images.isNotEmpty() || edit?.id == r.id) PhotoStrip(r.images, { vm.save(r.copy(images = it)) }, Modifier.padding(top = 10.dp), size = 78.dp)
            }
        }
    }
    edit?.let { r -> AcheEditor(vm, r) { edit = null } }
}

@Composable
private fun AcheEditor(vm: LifaViewModel, r: RecordEntity, onClose: () -> Unit) = CrudSheet(
    "這一次", listOf(FieldSpec.Chips("w", "哪裡", WHERE.map { Option(it, it) }), FieldSpec.Pick("h", "多明顯", HOW.map { Option(it, it) }), FieldSpec.Text("b", "什麼感覺", multiline = true), FieldSpec.Picture("pic", "照片（例如皮膚）", round = false)),
    mapOf("w" to r.d("where").split('、').filter { it.isNotBlank() }, "h" to r.d("how"), "b" to r.body, "pic" to r.images.firstOrNull().orEmpty()), onDismiss = onClose, icon = "heart", isNew = false,
    onSave = { v ->
        @Suppress("UNCHECKED_CAST") val w = (v["w"] as? List<String>).orEmpty(); val pic = v.str("pic")
        vm.save(r.with("where" to w.joinToString("、"), "how" to v.str("h")).copy(body = v.str("b").trim(), images = if (pic.isBlank()) r.images.drop(1) else (listOf(pic) + r.images).distinct(), updatedAt = TimeUtil.nowIso())); null
    }, onDelete = { vm.delete(r) },
)
