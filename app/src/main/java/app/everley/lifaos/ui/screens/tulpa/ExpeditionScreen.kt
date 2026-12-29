// File: app/src/main/java/app/everley/lifaos/ui/screens/tulpa/ExpeditionScreen.kt
package app.everley.lifaos.ui.screens.tulpa

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.calmer
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

private data class Traveler(val type: String, val id: String, val name: String, val colorHex: String)

private fun durText(m: Int): String = if (m >= 60 && m % 30 == 0) (if (m % 60 == 0) "${m / 60} 小時" else "${m / 60}.5 小時") else "$m 分鐘"

/** 心靈遠征（網頁版）：每個地點一張彩色橫幅卡，旅行中看得到倒數，回來時夥伴自己開口說帶了什麼。 */
@Composable
fun ExpeditionScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val locations = vm.rows("expLocations") { it.expeditionLocationDao().observeAll() }
    val runs = vm.rows("expRuns") { it.expeditionRunDao().observeAll() }
    val tulpas = vm.rows("tulpas") { it.tulpaDao().observeAll() }
    val ocs = vm.rows("ocs") { it.ocDao().observeAll() }
    val player by vm.player.collectAsStateWithLifecycle()
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val skills by vm.skills.collectAsStateWithLifecycle()
    val active = runs.filter { it.state == RunState.AWAY || it.state == RunState.READY }
    val now = rememberNow(active.any { it.state == RunState.AWAY }, 1000)
    var sendTo by remember { mutableStateOf<ExpeditionLocationEntity?>(null) }
    var editing by remember { mutableStateOf<ExpeditionLocationEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    val travelers = tulpas.map { Traveler("tulpa", it.id, it.name, it.colorHex) } + ocs.filter { o -> tulpas.none { it.name == o.name } }.map { Traveler("oc", it.id, it.name, it.palette.firstOrNull() ?: "#FDC0C7") }
    val busy = active.map { it.unitType + ":" + it.unitId }.toSet()
    val lastRun = remember(runs) { runs.filter { it.state == RunState.CLAIMED }.groupBy { it.locationId }.mapValues { e -> e.value.maxBy { it.endAt } } }
    fun endMs(r: ExpeditionRunEntity) = TimeUtil.parse(r.endAt)?.toEpochMilli() ?: 0L

    ScreenList {
        item {
            LifaCard(accent = p.ice) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("compass", null, size = 28.dp, tint = p.inkOf(p.ice))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("把夥伴派出去玩", style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Hint("Tulpa 或 OC 會自己去旅行，時間到帶回明信片、OC 靈感題、英文單字卡與素材碎片。你什麼都不用做。")
                    }
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagChip("${active.size} 組在外面", icon = "send")
                    TagChip("累計歸來 ${player.stats["expeditionsDone"] ?: 0} 次", icon = "check", accent = p.leaf)
                }
            }
        }
        if (locations.isEmpty()) item { EmptyState("還沒有遠征地點。", icon = "compass", action = { NookButton("畫一個地點", { creating = true }, icon = "plus") }) }
        // 回來了的排最前面，再來是旅行中的
        locations.sortedBy { l -> active.firstOrNull { it.locationId == l.id }?.let { if (now >= endMs(it)) 0 else 1 } ?: 2 }.forEach { loc ->
            item(key = loc.id) {
                val c = hexColor(loc.colorHex).calmer()
                val run = active.firstOrNull { it.locationId == loc.id }
                val end = run?.let { endMs(it) } ?: 0L
                val ready = run != null && (run.state == RunState.READY || now >= end)
                LifaCard(padding = PaddingValues(0.dp)) {
                    Row(Modifier.fillMaxWidth().background(if (ready) p.leaf else p.mix(c, if (p.isDark) 0.5f else 0.75f)).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        val head = if (ready) p.leaf else p.mix(c, if (p.isDark) 0.5f else 0.75f); val ink = if (head.luminance() < 0.34f) Color(0xFFFFFDF4) else Color(0xFF3B3022)
                        LifaIcon("compass", null, size = 26.dp, tint = ink)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(loc.name, style = MaterialTheme.typography.titleMedium, color = ink)
                            if (loc.place.isNotBlank()) Text(loc.place, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = ink.copy(alpha = 0.8f))
                        }
                        TagChip(durText(loc.minutes))
                    }
                    Column(Modifier.padding(14.dp)) {
                        if (run != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${run.unitName}${if (ready) " 回來了！" else " 旅行中…"}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                                if (!ready) Text(TimeUtil.mmss((end - now).coerceAtLeast(0)), style = MaterialTheme.typography.titleMedium.copy(fontFamily = Fredoka), color = p.ink2)
                            }
                            if (ready) NookButton("迎接歸來", { vm.claimExpedition(run.id) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "gift", big = true)
                            else {
                                val start = TimeUtil.parse(run.startAt)?.toEpochMilli() ?: now
                                LifaProgressBar(if (end <= start) 1f else ((now - start).toFloat() / (end - start)).coerceIn(0f, 1f), Modifier.padding(top = 8.dp), color = c, height = 8.dp)
                                NookButton("提前叫回來（沒有伴手禮也沒關係）", { vm.exec { recallExpedition(run.id) } }, Modifier.padding(top = 6.dp), kind = ButtonKind.GHOST, icon = "refresh", small = true)
                            }
                        } else NookButton("派出夥伴", {
                            if (travelers.all { (it.type + ":" + it.id) in busy }) LifaMessenger.banner("夥伴們都出門了，或是還沒有 Tulpa／OC 可以派", "遠征", "compass") else sendTo = loc
                        }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "send")
                        lastRun[loc.id]?.let { h -> Hint("上次：${TimeUtil.friendly(h.endAt)}・${h.unitName}・${h.loot.joinToString("、").take(40)}", Modifier.padding(top = 8.dp)) }
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            fragments.firstOrNull { it.id == loc.fragmentId }?.let { f -> TagChip("可能帶回 ${f.name}", icon = f.icon, accent = hexColor(f.colorHex)) }
                            Spacer(Modifier.weight(1f))
                            NookButton("編輯地點", { editing = loc }, kind = ButtonKind.GHOST, icon = "edit", small = true)
                        }
                    }
                }
            }
        }
        item { AddTile("新增遠征地點", { creating = true }) }
    }

    sendTo?.let { loc ->
        var sleep by remember(loc.id) { mutableStateOf(loc.minutes >= 120) }
        androidx.compose.ui.window.Dialog(onDismissRequest = { sendTo = null }) {
            Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().clip(LifaShape.card).background(p.paper).padding(18.dp)) {
                Text("派誰去「${loc.name}」？", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Hint("大約 ${durText(loc.minutes)}後回來。", Modifier.padding(top = 2.dp, bottom = 10.dp))
                androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 330.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    travelers.sortedBy { (it.type + ":" + it.id) in busy }.forEach { t ->
                        item(key = t.type + t.id) {
                            val isBusy = (t.type + ":" + t.id) in busy
                            ListRow(
                                t.name, subtitle = (if (t.type == "tulpa") "Tulpa" else "OC") + if (isBusy) "・旅行中" else "", icon = if (t.type == "tulpa") "companion" else "bulb", iconTint = hexColor(t.colorHex),
                                onClick = if (isBusy) null else ({ vm.sendExpedition(loc.id, t.type, t.id, t.name, sleep); sendTo = null }),
                            )
                        }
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
                FieldSpec.Text("name", "地點名稱", required = true), FieldSpec.Text("place", "一句話場景"),
                FieldSpec.Number("minutes", "遠征時間（分鐘；30／120／480 是推薦）", min = 1.0, max = 24 * 60.0), FieldSpec.ColorPick("colorHex", "代表色"),
                FieldSpec.Lines("postcards", "明信片語錄", hint = "一行一則，會隨機寄到神秘信箱"), FieldSpec.Lines("ocPrompts", "OC 靈感題", hint = "一行一題，會自動加進 OC 靈感"),
                FieldSpec.Lines("words", "英文單字卡", hint = "格式：單字|中文|例句"), FieldSpec.Pick("fragmentId", "可能帶回的碎片", Opts.fragments(fragments)),
                FieldSpec.Number("fragChance", "帶回機率（%）", max = 100.0), FieldSpec.Number("fragMin", "最少幾個", min = 1.0, max = 20.0), FieldSpec.Number("fragMax", "最多幾個", min = 1.0, max = 20.0),
                FieldSpec.Pick("skillId", "成長的技能", Opts.skills(skills)),
            ),
            initial = mapOf(
                "name" to base.name, "place" to base.place, "minutes" to base.minutes, "colorHex" to base.colorHex, "postcards" to base.postcards, "ocPrompts" to base.ocPrompts, "words" to base.words,
                "fragmentId" to base.fragmentId, "fragChance" to base.fragChance, "fragMin" to base.fragMin, "fragMax" to base.fragMax, "skillId" to base.skillId,
            ),
            onDismiss = { creating = false; editing = null }, icon = "compass", isNew = editing == null,
            onSave = { v ->
                vm.save(
                    base.copy(
                        name = v.str("name").trim(), place = v.str("place"), minutes = v.int("minutes").coerceAtLeast(1), colorHex = v.str("colorHex").ifBlank { base.colorHex }, postcards = v.list("postcards"),
                        ocPrompts = v.list("ocPrompts"), words = v.list("words"), fragmentId = v.str("fragmentId"), fragChance = v.int("fragChance"), fragMin = v.int("fragMin").coerceAtLeast(1), fragMax = v.int("fragMax").coerceAtLeast(1), skillId = v.str("skillId"),
                    ),
                    v.str("name").trim(),
                )
                null
            },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}
