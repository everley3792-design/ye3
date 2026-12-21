// File: app/src/main/java/app/everley/lifaos/ui/screens/tulpa/ExpeditionScreen.kt
package app.everley.lifaos.ui.screens.tulpa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.everley.lifaos.data.local.entity.ExpeditionLocationEntity
import app.everley.lifaos.data.local.entity.RunState
import app.everley.lifaos.data.repository.recallExpedition
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.ToggleRow
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 一個可以出發的旅伴（夥伴或 OC）。 */
private data class Traveler(val type: String, val id: String, val name: String, val colorHex: String)

/**
 * 遠征：派夥伴或 OC 去一個地方，時間到會帶回明信片、OC 靈感題、單字卡與碎片。
 * 可以選擇把倒數放在鎖定畫面（睡前出發、醒來收）。
 */
@Composable
fun ExpeditionScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val locations = vm.rows("expLocations") { it.expeditionLocationDao().observeAll() }
    val runs = vm.rows("expRuns") { it.expeditionRunDao().observeAll() }
    val tulpas = vm.rows("tulpas") { it.tulpaDao().observeAll() }
    val ocs = vm.rows("ocs") { it.ocDao().observeAll() }
    val fragments = vm.rows("fragmentsAll") { it.fragmentDao().observeAll() }
    val skills = vm.rows("skillsAll") { it.lifeSkillDao().observeAll() }
    val now = rememberNow(true, 15_000)
    var sendTo by remember { mutableStateOf<ExpeditionLocationEntity?>(null) }
    var editing by remember { mutableStateOf<ExpeditionLocationEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    val active = runs.filter { it.state == RunState.AWAY || it.state == RunState.READY }
    val travelers = tulpas.map { Traveler("tulpa", it.id, it.name, it.colorHex) } + ocs.map { Traveler("oc", it.id, it.name, it.palette.firstOrNull() ?: "#FDC0C7") }
    val busy = active.map { it.unitType + ":" + it.unitId }.toSet()

    ScreenList {
        item { SectionHeader("正在旅行 ${active.size}") }
        if (active.isEmpty()) item { Hint("目前大家都在家。挑一個地方送誰出門走走吧。") }
        active.forEach { r ->
            item(key = r.id) {
                val loc = locations.firstOrNull { it.id == r.locationId }
                val start = TimeUtil.parse(r.startAt)?.toEpochMilli() ?: now
                val end = TimeUtil.parse(r.endAt)?.toEpochMilli() ?: now
                val ready = r.state == RunState.READY || now >= end
                LifaCard(accent = if (ready) p.leaf else loc?.colorHex?.let { hexColor(it) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon("compass", null, size = 24.dp, tint = p.ink2)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${r.unitName} → ${loc?.name ?: "某個地方"}", style = MaterialTheme.typography.titleMedium, color = p.ink)
                            Text(if (ready) "回來了！" else "還要 ${TimeUtil.mmss((end - now).coerceAtLeast(0))}", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LifaProgressBar(if (end <= start) 1f else ((now - start).toFloat() / (end - start)).coerceIn(0f, 1f), color = if (ready) p.leaf else p.ice, height = 8.dp)
                    Spacer(Modifier.height(10.dp))
                    if (ready) NookButton("迎接回來", { vm.claimExpedition(r.id) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "gift", big = true)
                    else NookButton("提早叫回來（不帶東西）", { vm.exec { recallExpedition(r.id) } }, kind = ButtonKind.GHOST, icon = "back")
                }
            }
        }
        item { AddHeader("地點 ${locations.size}", { creating = true }) }
        if (locations.isEmpty()) item { EmptyState("還沒有遠征地點。", icon = "compass") }
        locations.forEach { loc ->
            item(key = loc.id) {
                val c = hexColor(loc.colorHex)
                val occupied = active.any { it.locationId == loc.id }
                LifaCard(accent = c) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(loc.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                            Text(
                                listOf(loc.place, "${loc.minutes} 分鐘", fragments.firstOrNull { it.id == loc.fragmentId }?.let { "可能帶回 ${it.name}" } ?: "").filter { it.isNotBlank() }.joinToString("・"),
                                style = MaterialTheme.typography.bodySmall, color = p.ink2,
                            )
                        }
                        IconCircleButton("edit", "編輯 ${loc.name}", { editing = loc }, size = 40.dp, background = p.surface)
                    }
                    Spacer(Modifier.height(8.dp))
                    NookButton(if (occupied) "有人在這裡旅行中" else "派人出發", { sendTo = loc }, kind = ButtonKind.PRIMARY, icon = "compass", enabled = !occupied && travelers.isNotEmpty())
                }
            }
        }
        if (travelers.isEmpty()) item { Hint("先在「夥伴」或「OC 工作室」新增角色，才能派他們出門。") }
    }

    sendTo?.let { loc ->
        var sleep by remember(loc.id) { mutableStateOf(loc.minutes >= 120) }
        Dialog(onDismissRequest = { sendTo = null }) {
            Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().clip(LifaShape.card).background(p.paper).padding(18.dp)) {
                Text("誰要去「${loc.name}」？", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(travelers, key = { it.type + it.id }) { t ->
                        val isBusy = (t.type + ":" + t.id) in busy
                        ListRow(
                            t.name, subtitle = (if (t.type == "tulpa") "夥伴" else "OC") + if (isBusy) "・旅行中" else "",
                            icon = if (t.type == "tulpa") "companion" else "brush", iconTint = hexColor(t.colorHex),
                            onClick = if (isBusy) null else ({ vm.sendExpedition(loc.id, t.type, t.id, t.name, sleep); sendTo = null }),
                        )
                    }
                }
                ToggleRow("倒數放在鎖定畫面", sleep, { sleep = it }, subtitle = "適合睡前出發、醒來迎接")
                NookButton("先不要", { sendTo = null }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT)
            }
        }
    }

    if (creating || editing != null) {
        val base = editing ?: ExpeditionLocationEntity(id = TimeUtil.newId("el"), name = "")
        CrudSheet(
            title = if (editing == null) "新增遠征地點" else "編輯遠征地點",
            fields = listOf(
                FieldSpec.Text("name", "地點名稱", required = true),
                FieldSpec.Text("place", "在哪裡（一句話）"),
                FieldSpec.Number("minutes", "要去多久（分鐘）", min = 1.0, max = 24 * 60.0),
                FieldSpec.ColorPick("colorHex", "顏色"),
                FieldSpec.Lines("postcards", "明信片內容", hint = "一行一張，回來時隨機寄一張"),
                FieldSpec.Lines("ocPrompts", "OC 靈感題"),
                FieldSpec.Lines("words", "單字卡", hint = "格式：word|詞性|中文|例句"),
                FieldSpec.Pick("fragmentId", "可能帶回的碎片", Opts.fragments(fragments)),
                FieldSpec.Number("fragChance", "帶回碎片的機率（%）", max = 100.0),
                FieldSpec.Number("fragMin", "最少幾個", min = 1.0, max = 20.0),
                FieldSpec.Number("fragMax", "最多幾個", min = 1.0, max = 20.0),
                FieldSpec.Pick("skillId", "成長的技能", Opts.skills(skills)),
            ),
            initial = mapOf(
                "name" to base.name, "place" to base.place, "minutes" to base.minutes, "colorHex" to base.colorHex, "postcards" to base.postcards,
                "ocPrompts" to base.ocPrompts, "words" to base.words, "fragmentId" to base.fragmentId, "fragChance" to base.fragChance,
                "fragMin" to base.fragMin, "fragMax" to base.fragMax, "skillId" to base.skillId,
            ),
            onDismiss = { creating = false; editing = null }, icon = "compass", isNew = editing == null,
            onSave = { v ->
                vm.save(
                    base.copy(
                        name = v.str("name").trim(), place = v.str("place"), minutes = v.int("minutes").coerceAtLeast(1), colorHex = v.str("colorHex").ifBlank { base.colorHex },
                        postcards = v.list("postcards"), ocPrompts = v.list("ocPrompts"), words = v.list("words"), fragmentId = v.str("fragmentId"),
                        fragChance = v.int("fragChance"), fragMin = v.int("fragMin").coerceAtLeast(1), fragMax = v.int("fragMax").coerceAtLeast(1), skillId = v.str("skillId"),
                    ),
                    v.str("name").trim(),
                )
                null
            },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}
