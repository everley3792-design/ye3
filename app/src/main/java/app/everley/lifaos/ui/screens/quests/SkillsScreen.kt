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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.LifeSkillEntity
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.data.repository.practiceSkill
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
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
import app.everley.lifaos.ui.theme.calmer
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
    val logs = vm.rows("skillLogs") { it.skillLogDao().observeAll() }
    val overrides = vm.rows("overrides") { it.realityOverrideDao().observeAll() }
    var editing by remember { mutableStateOf<LifeSkillEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var expanded by rememberSaveable(scope.sub) { mutableStateOf(scope.sub) }
    var picked by rememberSaveable(scope.sub) { mutableStateOf(scope.sub) }

    // 從課程或工作室點過來，直接停在那一張
    val ls = androidx.compose.foundation.lazy.rememberLazyListState(); androidx.compose.runtime.LaunchedEffect(scope.sub, skills.size >= 3) { if (scope.sub.isNotBlank() && skills.size >= 3) { kotlinx.coroutines.delay(350); ls.animateScrollToItem(3) } }
    ScreenList(state = ls) {
        if (skills.size >= 3) item {
            LifaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${skills.size} 大生活技能", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                    app.everley.lifaos.ui.components.TagChip("總等級 ${skills.sumOf { it.level }}", accent = p.star)
                }
                val now = TimeUtil.todayKey()
                app.everley.lifaos.ui.art.SkillGrove(skills, { GameMath.skillNeed(it.level, rules) }, remember(logs, now) { logs.filter { it.at.startsWith(now) }.map { it.skillId }.toSet() }, Modifier.padding(top = 4.dp)) { s -> app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.FOLD_OPEN); picked = s.id; expanded = s.id }
                Text("點一顆果子看它的被動。外圈是這一級走到哪裡；3、5、8、10 級各打開一個新的被動。", style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = p.ink2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
        item { SectionHeader("生活技能 ${skills.size}") { Text("點開看被動、記練習", style = MaterialTheme.typography.labelSmall, color = p.ink3) } }
        item { Text("蓋章時依任務標籤分經驗：主技能全額，相關技能也會分到一點。點卡片看被動。", style = MaterialTheme.typography.bodySmall, color = p.ink2) }
        if (skills.isEmpty()) item { EmptyState("還沒有技能，新增一個你想慢慢養大的能力。", icon = "tree", action = { NookButton("種第一根枝", { creating = true }, icon = "plus") }) }
        // 在樹上點了哪一根枝，那張卡就排到最上面
        skills.sortedBy { if (it.id == picked) 0 else 1 }.forEach { s ->
            item(key = s.id) {
                val c = hexColor(s.colorHex).calmer()
                val need = GameMath.skillNeed(s.level, rules)
                val open = expanded == s.id
                LifaCard(accent = if (open) c else null, onClick = { expanded = if (open) "" else s.id }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(54.dp)) {
                            Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(p.mix(c, 0.35f)), contentAlignment = Alignment.Center) { LifaIcon(s.icon, null, size = 26.dp, tint = p.inkOf(c)) }
                            Box(Modifier.align(Alignment.BottomEnd).size(24.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c), contentAlignment = Alignment.Center) {
                                Text("${s.level}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = androidx.compose.ui.graphics.Color.White)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                            LifaProgressBar(if (s.level >= rules.skillMax) 1f else s.exp.toFloat() / need.coerceAtLeast(1), Modifier.padding(vertical = 5.dp), color = c, height = 8.dp)
                            Text(if (s.level >= rules.skillMax) "已達上限" else "${s.exp}/$need EXP", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                        }
                        Spacer(Modifier.width(6.dp))
                        LifaIcon(if (open) "down" else "chev", null, size = 18.dp, tint = p.ink3)
                    }
                    if (open && s.tags.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { s.tags.forEach { TagPill(it) } }
                    }
                    if (open) {
                        if (s.desc.isNotBlank()) Text(s.desc, style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 8.dp))
                        val ov = overrides.firstOrNull { it.id == s.linkedOverrideId }
                        if (s.perk.isNotBlank() || ov != null) Text("升級加成：${s.perk.ifBlank { "推進綁定的現實覆寫參數" }}" + (ov?.let { "（連動：${it.label}）" } ?: ""), style = MaterialTheme.typography.bodySmall, color = p.ink, modifier = Modifier.padding(top = 6.dp))
                        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            NookButton("記一次練習 +10", { vm.act(s.name, s.icon) { practiceSkill(s.id, 10, "自己記的練習") } }, kind = ButtonKind.LEAF, icon = "plus", small = true, cue = app.everley.lifaos.audio.Cue.STEP)
                            NookButton("長練習 +30", { vm.act(s.name, s.icon) { practiceSkill(s.id, 30, "自己記的練習") } }, kind = ButtonKind.SOFT, icon = "plus", small = true, cue = app.everley.lifaos.audio.Cue.STEP)
                            NookButton("編輯", { editing = s }, kind = ButtonKind.GHOST, icon = "edit", small = true)
                        }
                        FeedRow(scope, s.id)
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
                        val all = logs.filter { it.skillId == s.id }
                        app.everley.lifaos.data.content.Fit.next(s.id, TimeUtil.today().toEpochDay())?.let { (to, what) -> app.everley.lifaos.ui.components.ListRow(what, subtitle = "下一個小練習", icon = "compass", onClick = { scope.open(to) }, modifier = Modifier.padding(top = 6.dp)) }
                        val from = remember(all) { all.take(120).groupBy { it.why.substringBefore('：').substringBefore(' ').ifBlank { "練習" } }.mapValues { (_, v) -> v.sumOf { it.exp } }.entries.sortedByDescending { it.value }.take(4) }
                        if (from.size > 1) { val sum = from.sumOf { it.value }.coerceAtLeast(1); Text("經驗從哪裡來", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)); from.forEach { (n, v) -> Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) { Text(n, style = MaterialTheme.typography.bodySmall, color = p.ink, maxLines = 1, modifier = Modifier.width(110.dp)); LifaProgressBar(v / sum.toFloat(), Modifier.weight(1f), color = c, height = 7.dp) } } }
                        val log = all.take(5)
                        if (log.isNotEmpty()) {
                            Text("最近的練習", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
                            log.forEach { l ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("+${l.exp}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.inkOf(c), modifier = Modifier.width(46.dp))
                                    Text(l.why.ifBlank { "練習" }, style = MaterialTheme.typography.bodySmall, color = p.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                    Text(TimeUtil.friendly(l.at), style = MaterialTheme.typography.labelSmall, color = p.ink3)
                                }
                            }
                        }
                    }
                }
            }
        }
        item { app.everley.lifaos.ui.components.AddTile("新增自訂技能", { creating = true }) }
    }

    if (creating || editing != null) SkillEditor(vm, editing) { creating = false; editing = null }
}

@Composable
private fun SkillEditor(vm: LifaViewModel, s: LifeSkillEntity?, onClose: () -> Unit) {
    val overrides = vm.rows("overrides") { it.realityOverrideDao().observeAll() }
    val base = s ?: LifeSkillEntity(id = TimeUtil.newId("sk"), name = "")
    CrudSheet(
        title = if (s == null) "新增技能" else "編輯技能",
        fields = listOf(
            FieldSpec.Text("name", "技能名稱", required = true),
            FieldSpec.Pick("icon", "圖示", Opts.icons),
            FieldSpec.ColorPick("colorHex", "顏色"),
            FieldSpec.Text("desc", "說明", multiline = true),
            FieldSpec.Number("level", "等級", min = 1.0, max = 200.0),
            FieldSpec.Number("exp", "目前經驗", max = 100_000.0),
            FieldSpec.Text("perk", "升級加成說明"),
            FieldSpec.Pick("linkedOverrideId", "綁定現實覆寫參數（升級自動前進一步）", listOf(Option("", "（不綁定）")) + overrides.map { Option(it.id, it.label) }),
            FieldSpec.Chips("tags", "連動標籤", Opts.tags, hint = "有這些標籤的任務會給這個技能經驗"),
            FieldSpec.Lines("keywords", "關鍵字", hint = "任務名稱含這些字時也會算進來，一行一個"),
        ),
        initial = mapOf("name" to base.name, "icon" to base.icon, "colorHex" to base.colorHex, "desc" to base.desc, "level" to base.level, "exp" to base.exp, "perk" to base.perk, "linkedOverrideId" to base.linkedOverrideId, "tags" to base.tags, "keywords" to base.keywords),
        onDismiss = onClose, icon = "tree", isNew = s == null,
        onSave = { v ->
            vm.save(base.copy(name = v.str("name").trim(), icon = v.str("icon").ifBlank { "star" }, colorHex = v.str("colorHex").ifBlank { base.colorHex }, desc = v.str("desc"), level = v.int("level").coerceAtLeast(1), exp = v.int("exp"), perk = v.str("perk"), linkedOverrideId = v.str("linkedOverrideId"), tags = v.list("tags"), keywords = v.list("keywords")), v.str("name").trim())
            null
        },
        onDelete = s?.let { { vm.delete(it) } },
    )
}
