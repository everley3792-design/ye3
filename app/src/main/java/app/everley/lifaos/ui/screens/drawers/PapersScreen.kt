// File: app/src/main/java/app/everley/lifaos/ui/screens/drawers/PapersScreen.kt
package app.everley.lifaos.ui.screens.drawers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.Drawers
import app.everley.lifaos.ui.components.AddTile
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
import app.everley.lifaos.ui.components.PhotoStrip
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.safe.PinGate
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

private val KINDS = listOf("證件" to "passport", "合約" to "scroll", "保固" to "wrench", "收據" to "wallet", "健康" to "syringe", "其他" to "folder")
private fun iconOf(k: String) = when (k) { "證件" -> "passport"; "合約" -> "scroll"; "保固" -> "wrench"; "收據" -> "wallet"; "健康" -> "syringe"; else -> "folder" }

/** 重要的東西：證件、合約、保固、收據拍一張放在這裡，跟安全屋用同一把鎖。到期前三十天會說一聲，但外面看不到是哪一份。 */
@Composable
fun PapersScreen(scope: AppScope) = PinGate(scope.vm) { Papers(scope) }

@Composable
private fun Papers(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val all = vm.recs(Rec.PAPER)
    val today = TimeUtil.today()
    var kind by rememberSaveable { mutableStateOf("") }
    var open by remember { mutableStateOf("") }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    fun fresh() = RecordEntity(TimeUtil.newId("pa"), Rec.PAPER, tag = kind.ifBlank { "證件" }, at = TimeUtil.nowIso())
    if (all.isNotEmpty()) app.everley.lifaos.ui.components.Thumb("放一份", "camera") { edit = fresh() }
    ScreenList {
        if (!prefs.lockEnabled || !prefs.hasPin) item(key = "lock") {
            LifaCard(accent = p.star) {
                Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("lock", null, size = 34.dp); Column(Modifier.weight(1f).padding(start = 12.dp)) { Text("還沒有上鎖", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("設一組 PIN，這裡和安全屋就會一起鎖起來。") } }
                NookButton("去設定 PIN", { scope.open("sanctuary") }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "lock")
            }
        }
        if (all.isNotEmpty()) item { ChoiceChipRow(listOf(ChipOption("", "全部 ${all.size}")) + KINDS.map { it.first }.filter { k -> all.any { it.tag == k } }.map { k -> ChipOption(k, k, iconOf(k)) }, kind, { kind = it }) }
        val list = all.filter { kind.isBlank() || it.tag == kind }.sortedWith(compareBy({ Drawers.left(it, today)?.takeIf { n -> n >= 0 } ?: 99_999L }, { it.title }))
        if (list.isEmpty()) item { EmptyState("護照、租約、保固卡。拍一張放進來，寫上哪天到期，前三十天會先告訴你。", icon = "passport", starter = "paper", action = { NookButton("放第一份", { edit = fresh() }, icon = "camera") }) }
        list.chunked(2).forEach { row ->
            item(key = row.first().id) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { r ->
                        val n = Drawers.left(r, today)
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(30.dp)).background(if (n != null && n in 0..Drawers.PAPER_AHEAD) p.mix(p.star, 0.3f) else p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.PAGE); open = r.id }.padding(9.dp)) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1.3f).clip(RoundedCornerShape(23.dp)).background(p.cream2), contentAlignment = Alignment.Center) { if (r.images.isNotEmpty()) Pic(r.images.first(), Modifier.fillMaxSize(), edge = 480) else LifaIcon(iconOf(r.tag), null, size = 50.dp) }
                            Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 5.dp, top = 7.dp))
                            Hint(when { n == null -> r.tag; n < 0 -> "過期 ${-n} 天"; n == 0L -> "今天到期"; n <= 365 -> "還有 $n 天"; else -> "${r.d("until").take(4)} 年到期" }, Modifier.padding(start = 5.dp, bottom = 3.dp))
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (all.isNotEmpty()) item { AddTile("再放一份", { edit = fresh() }) }
        item { Hint("只存在這支手機裡。密碼、提款卡密碼不要放，放在手機內建的密碼管理就好。", Modifier.padding(horizontal = 8.dp)) }
    }
    all.firstOrNull { it.id == open }?.let { r ->
        TeaSheet({ open = "" }) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(iconOf(r.tag), null, size = 36.dp); Text(r.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f).padding(start = 12.dp)); TagChip(r.tag) }
                listOf("到期" to r.d("until"), "正本在" to r.d("where"), "備註" to r.body).filter { it.second.isNotBlank() }.forEach { (k, v) -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(p.surface).padding(14.dp)) { Text(k, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.width(66.dp)); Text(v, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)) } }
                PhotoStrip(r.images, { vm.save(r.copy(images = it)) }, Modifier.padding(top = 12.dp), size = 112.dp)
                NookButton("編輯", { edit = r; open = "" }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.SOFT, icon = "edit")
            }
        }
    }
    edit?.let { r ->
        val new = all.none { it.id == r.id }
        CrudSheet(
            if (new) "放一份" else "編輯", listOf(
                FieldSpec.Picture("pic", "照片", round = false), FieldSpec.Text("t", "這是什麼", required = true, placeholder = "例如：護照"), FieldSpec.Pick("k", "哪一種", KINDS.map { Option(it.first, it.first) }),
                FieldSpec.Date("until", "哪天到期（沒有就空著）", hint = "前三十天會出現在「今天」，不會寫是哪一份"), FieldSpec.Text("where", "正本放在哪裡"), FieldSpec.Text("b", "備註", multiline = true, hint = "不要寫密碼"),
            ),
            mapOf("pic" to r.images.firstOrNull().orEmpty(), "t" to r.title, "k" to r.tag, "until" to r.d("until"), "where" to r.d("where"), "b" to r.body), onDismiss = { edit = null }, icon = "passport", isNew = new, keep = false,
            onSave = { v ->
                val pic = v.str("pic")
                vm.save(r.with("until" to v.str("until"), "where" to v.str("where").trim()).copy(title = v.str("t").trim(), tag = v.str("k").ifBlank { "其他" }, body = v.str("b").trim(), images = if (pic.isBlank()) r.images.drop(1) else (listOf(pic) + r.images).distinct(), updatedAt = TimeUtil.nowIso()), v.str("t").trim()); null
            },
            onDelete = if (new) null else ({ vm.delete(r) }),
        )
    }
}
