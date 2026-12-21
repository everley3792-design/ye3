// File: app/src/main/java/app/everley/lifaos/ui/screens/quests/SkillsScreen.kt
package app.everley.lifaos.ui.screens.quests

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.LifeSkillEntity
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.TagPill
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/**
 * 技能樹：任務依標籤自動分配經驗（主技能全額、相關技能 40%）。
 * 每個技能有 4 個被動，等級到了自動解鎖，影響扭蛋、合成、遠征、Boss……
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkillsScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val skills by vm.skills.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<LifeSkillEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf("") }

    ScreenList {
        if (skills.size >= 3) item {
            LifaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${skills.size} 大生活技能", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                    app.everley.lifaos.ui.components.TagChip("總等級 ${skills.sumOf { it.level }}", accent = p.star)
                }
                app.everley.lifaos.ui.components.RadarChart(
                    skills.map { it.level.toFloat() }, skills.map { app.everley.lifaos.ui.theme.hexColor(it.colorHex) },
                    Modifier.fillMaxWidth().padding(vertical = 6.dp), maxValue = maxOf(10f, skills.maxOf { it.level }.toFloat()),
                )
                Text("任務會依標籤同時餵好幾項技能；Lv.3、5、8、10 會解鎖真的有效果的被動。", style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = p.ink2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
        item { SectionHeader("生活技能 ${skills.size}") { NookButton("新增", { creating = true }, kind = ButtonKind.GHOST, icon = "plus", small = true) } }
        item { Text("蓋章時依任務標籤分經驗：主技能全額，相關技能也會分到一點。點卡片看被動。", style = MaterialTheme.typography.bodySmall, color = p.ink2) }
        if (skills.isEmpty()) item { EmptyState("還沒有技能，新增一個你想慢慢養大的能力。", icon = "tree") }
        skills.forEach { s ->
            item(key = s.id) {
                val c = hexColor(s.colorHex)
                val need = GameMath.skillNeed(s.level, rules)
                val open = expanded == s.id
                LifaCard(accent = if (open) c else null, onClick = { expanded = if (open) "" else s.id }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(p.tint(c, 0.4f)), contentAlignment = Alignment.Center) {
                            LifaIcon(s.icon, null, size = 24.dp, tint = p.inkOf(c))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${s.name}　Lv.${s.level}", style = MaterialTheme.typography.titleMedium, color = p.ink)
                            Text(if (s.level >= rules.skillMax) "已達上限" else "${s.exp}/$need EXP", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                        }
                        IconCircleButton("edit", "編輯 ${s.name}", { editing = s }, size = 40.dp, background = p.surface2)
                    }
                    Spacer(Modifier.height(8.dp))
                    LifaProgressBar(if (s.level >= rules.skillMax) 1f else s.exp.toFloat() / need.coerceAtLeast(1), color = c, height = 8.dp)
                    if (s.tags.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { s.tags.forEach { TagPill(it) } }
                    }
                    if (open) {
                        if (s.desc.isNotBlank()) Text(s.desc, style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 8.dp))
                        Spacer(Modifier.height(8.dp))
                        if (s.perks.isEmpty()) Text(s.perk.ifBlank { "這個技能沒有被動。" }, style = MaterialTheme.typography.bodySmall, color = p.ink3)
                        s.perks.sortedBy { it.lv }.forEach { pk ->
                            val on = s.level >= pk.lv
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                LifaIcon(if (on) "unlock" else "lock", null, size = 18.dp, tint = if (on) p.inkOf(c) else p.ink3)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Lv.${pk.lv}　${pk.name}", style = MaterialTheme.typography.labelLarge, color = if (on) p.ink else p.ink3)
                                    if (pk.text.isNotBlank()) Text(pk.text, style = MaterialTheme.typography.bodySmall, color = if (on) p.ink2 else p.ink3)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) SkillEditor(vm, editing) { creating = false; editing = null }
}

@Composable
private fun SkillEditor(vm: LifaViewModel, s: LifeSkillEntity?, onClose: () -> Unit) {
    val base = s ?: LifeSkillEntity(id = TimeUtil.newId("sk"), name = "")
    CrudSheet(
        title = if (s == null) "新增技能" else "編輯技能",
        fields = listOf(
            FieldSpec.Text("name", "技能名稱", required = true),
            FieldSpec.Pick("icon", "圖示", Opts.icons),
            FieldSpec.ColorPick("colorHex", "顏色"),
            FieldSpec.Text("desc", "說明", multiline = true),
            FieldSpec.Chips("tags", "連動標籤", Opts.tags, hint = "有這些標籤的任務會給這個技能經驗"),
            FieldSpec.Lines("keywords", "關鍵字", hint = "任務名稱含這些字時也會算進來，一行一個"),
        ),
        initial = mapOf("name" to base.name, "icon" to base.icon, "colorHex" to base.colorHex, "desc" to base.desc, "tags" to base.tags, "keywords" to base.keywords),
        onDismiss = onClose, icon = "tree", isNew = s == null,
        onSave = { v ->
            vm.save(base.copy(name = v.str("name").trim(), icon = v.str("icon").ifBlank { "star" }, colorHex = v.str("colorHex").ifBlank { base.colorHex }, desc = v.str("desc"), tags = v.list("tags"), keywords = v.list("keywords")), v.str("name").trim())
            null
        },
        onDelete = s?.let { { vm.delete(it) } },
    )
}
