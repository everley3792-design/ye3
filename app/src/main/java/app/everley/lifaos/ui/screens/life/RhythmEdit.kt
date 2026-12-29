// File: app/src/main/java/app/everley/lifaos/ui/screens/life/RhythmEdit.kt
package app.everley.lifaos.ui.screens.life

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 作息可以自己改：每一段的時間、名字、要不要，還能加自己的；存成套組，之後一點就換。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RhythmEdit(vm: LifaViewModel, d: java.time.LocalDate, input: RyPlan.In, onClose: () -> Unit) {
    val p = LifaTheme.colors; val sets = input.sets; var kit by remember { mutableStateOf(input.kit(d).takeIf { k -> sets.any { it.id == k } }.orEmpty()) }
    val rec = sets.firstOrNull { it.id == kit }; val edits = RyPlan.read(if (rec != null) rec.body else input.meta.d(RyPlan.editKey(input.me.d("rhythmMode")))); val by = edits.associateBy { it.id }
    // 編輯的時候看平日完整的樣子，關掉的也列出來，才能再打開
    val base = remember(input.meta,input.me) { val mode=input.me.d("rhythmMode"); if(app.everley.lifaos.data.content.DawnPlan.active(mode))app.everley.lifaos.data.content.DawnPlan.plan(maxOf(2,Ry.stage(input.meta)),true,false,emptyList(),mode) else Rhythm.day(Ry.stage(input.meta), true, false, emptyList()) }
    val rows = base.map { b -> by[b.id] ?: Tweak(b.id, b.from, b.to) } + edits.filter { it.id.startsWith("my_") }
    var open by remember { mutableStateOf<Tweak?>(null) }; var name by remember { mutableStateOf<String?>(null) }
    fun put(t: Tweak) { vm.exec { tweak(t, kit) }; vm.reschedule() }
    TeaSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("改作息", style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint("點一段就能改時間和名字，也可以先關掉。上課的時間照課表走。")
            Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("平常這一套", kit.isBlank(), { kit = "" }, icon = "sun"); sets.forEach { s -> Chip(s.title, kit == s.id, { kit = s.id }, icon = "clock") }
                Chip("另存一套", false, { name = "" }, icon = "plus")
            }
            name?.let { n -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { TeaField(n, { name = it }, "幫這一套取名，例如 看診日", Modifier.weight(1f)); NookButton("存", { val id = TimeUtil.newId("rs"); vm.save(RecordEntity(id, RyPlan.SET, n.trim().ifBlank { "我的一套" }, RyPlan.pack(edits), at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()), "存好了"); kit = id; name = null }, kind = ButtonKind.LEAF) } }
            rows.sortedBy { it.from }.forEach { t -> val b = base.firstOrNull { it.id == t.id }; val zh = t.zh.ifBlank { b?.zh.orEmpty() }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.mix(hexColor(Agenda.tone(b?.kind ?: t.kind)), if (t.off) 0.06f else 0.2f))) {
                    Row(Modifier.fillMaxWidth().clickable(onClickLabel = "改這一段") { open = if (open?.id == t.id) null else t }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon(b?.icon ?: t.icon.ifBlank { "clock" }, null, size = 24.dp); Spacer(Modifier.width(10.dp)); Text(zh, style = MaterialTheme.typography.bodyLarge, color = if (t.off) p.ink3 else p.ink, modifier = Modifier.weight(1f))
                        Text(if (t.off) "關著" else "${minToHm(t.from)}－${minToHm(t.to)}", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                    }
                    if (open?.id == t.id) TweakForm(t, zh, b == null, onSave = { put(it); open = null }, onReset = { vm.exec { untweak(t.id, kit) }; vm.reschedule(); open = null })
                }
            }
            if (open?.id == "new") Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface2)) { TweakForm(open!!, "", true, onSave = { put(it.copy(id = TimeUtil.newId("my_").replace("|", ""))); open = null }, onReset = { open = null }) }
            else NookButton("加一段自己的", { open = Tweak("new", 14 * 60, 15 * 60, icon = "clock", kind = "rest") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "plus")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (edits.isNotEmpty()) NookButton("全部改回原本的", { vm.exec { untweak("*", kit) }; vm.reschedule() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "undo")
                if (rec != null) NookButton("刪掉這一套", { vm.delete(rec); kit = "" }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "broom")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TweakForm(t: Tweak, zh: String, own: Boolean, onSave: (Tweak) -> Unit, onReset: () -> Unit) {
    val p = LifaTheme.colors; var a by remember(t) { mutableStateOf(t.from) }; var b by remember(t) { mutableStateOf(t.to) }; var n by remember(t) { mutableStateOf(zh) }; var kind by remember(t) { mutableStateOf(t.kind) }; var days by remember(t) { mutableStateOf(t.days) }; var pick by remember { mutableStateOf(0) }
    if (pick != 0) TimePick(java.time.LocalTime.of(((if (pick == 1) a else b) / 60).coerceAtMost(23), (if (pick == 1) a else b) % 60), { pick = 0 }, if (pick == 1) "從幾點" else "到幾點") { x -> val m = x.hour * 60 + x.minute; if (pick == 1) { val len = b - a; a = m; b = (m + len).coerceAtMost(1440) } else b = if (m == 0) 1440 else m; pick = 0 }
    Column(Modifier.padding(horizontal = 14.dp).padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TeaField(n, { n = it }, "這一段叫什麼", Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("從 ${minToHm(a)}", false, { pick = 1 }, icon = "clock"); Chip("到 ${minToHm(b)}", false, { pick = 2 }, icon = "clock") }
        if (own) {
            Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("work" to "工作", "care" to "照顧", "eat" to "吃飯", "rest" to "休息").forEach { (k, z) -> Chip(z, kind == k, { kind = k }) } }
            Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { "一二三四五六日".forEachIndexed { i, c -> val k = "${i + 1}"; Chip("$c", days.isBlank() || k in days, { val cur = days.ifBlank { "1234567" }; days = (if (k in cur) cur.replace(k, "") else cur + k).let { if (it.length == 7) "" else it.ifBlank { k } } }) } }
        }
        if (b <= a) Hint("結束要比開始晚。")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("存好", { onSave(t.copy(from = a, to = b, zh = if (!own && n.trim() == zh) t.zh else n.trim().ifBlank { zh.ifBlank { "自己的時間" } }, kind = kind, days = days, off = false)) }, Modifier.weight(1f), kind = ButtonKind.LEAF, enabled = b > a, icon = "check")
            if (!own) NookButton(if (t.off) "打開" else "先關掉", { onSave(t.copy(off = !t.off)) }, Modifier.weight(1f), kind = ButtonKind.SOFT)
            if (own || t.zh.isNotBlank() || t.off || t.from != 0) NookButton(if (own) "拿掉" else "改回來", onReset, Modifier.weight(1f), kind = ButtonKind.SOFT)
        }
    }
}

/** 這一天用哪一套，還有排不排得下 */
@Composable
internal fun DayKitBar(vm: LifaViewModel, d: java.time.LocalDate, input: RyPlan.In, blocks: List<Rhythm.Block>, busy: Int, onEdit: () -> Unit) {
    val p = LifaTheme.colors; val kit = input.kit(d); val now = java.time.LocalTime.now().let { it.hour * 60 + it.minute }.takeIf { d == TimeUtil.today() }
    val fit = DayFit.check(d, vm.recs(Rec.TODO), blocks, busy, now,input.me.d("rhythmMode"))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RyPlan.KITS.forEach { k -> Chip(k.zh, kit == k.id, { SoundFx.play(Cue.STAMP); vm.exec { kitSet(d, k.id) }; vm.reschedule(); LifaMessenger.banner("${d.monthValue}/${d.dayOfMonth} ${k.zh}：${k.say}", "作息", k.icon) }, icon = k.icon) }
            input.sets.forEach { s -> Chip(s.title, kit == s.id, { SoundFx.play(Cue.STAMP); vm.exec { kitSet(d, s.id) }; vm.reschedule() }, icon = "clock") }
            Chip("改作息", false, onEdit, icon = "edit")
        }
        if (fit != null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.mix(p.star, 0.3f)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("這天排了 ${hrs(fit.need)}，放得下 ${hrs(fit.room)}。", style = MaterialTheme.typography.titleMedium, color = p.ink)
            Text("先把「${fit.move.take(3).joinToString("、") { it.title }}」移到 ${fit.to.monthValue}/${fit.to.dayOfMonth} 好嗎？", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
            NookButton("好，移過去", { val l = fit.move; val to = fit.to; vm.undoable("移到 ${to.monthValue}/${to.dayOfMonth}・${l.size} 件", "calendar") { l.forEach { save(it.with("day" to "$to").copy(updatedAt = TimeUtil.nowIso())) } } }, kind = ButtonKind.LEAF, small = true, icon = "check")
        }
    }
}
private fun hrs(m: Int): String = if (m < 60) "$m 分鐘" else if (m % 60 == 0) "${m / 60} 小時" else "${m / 60} 小時 ${m % 60} 分"
