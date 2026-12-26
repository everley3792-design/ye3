// File: app/src/main/java/app/everley/lifaos/ui/screens/tulpa/TulpaScreen.kt
package app.everley.lifaos.ui.screens.tulpa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.local.entity.DuoJournalEntity
import app.everley.lifaos.data.local.entity.TulpaEntity
import app.everley.lifaos.data.local.entity.WonderlandCardEntity
import app.everley.lifaos.data.repository.logForcing
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.Stepper
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.DexProgress
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.safe.SealedNote
import app.everley.lifaos.ui.screens.safe.sealedNow
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 夥伴（Tulpa）：Forcing 練習、雙人日記與仙境卡。親密度只會慢慢長，不會掉。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TulpaScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val tulpas = vm.rows("tulpas") { it.tulpaDao().observeAll() }
    val sessions = vm.rows("forcing") { it.forcingSessionDao().observeAll() }
    val duo = vm.rows("duo") { it.duoJournalDao().observeAll() }
    val sealed = sealedNow(vm)
    val cards = vm.rows("wonderland") { it.wonderlandCardDao().observeAll() }
    var sel by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf("active") }
    var minutes by rememberSaveable { mutableIntStateOf(10) }
    var note by app.everley.lifaos.ui.components.rememberDraft("tulpa:note")
    var duoText by app.everley.lifaos.ui.components.rememberDraft("tulpa:duo")
    var duoAuthor by rememberSaveable { mutableStateOf("me") }
    var forceStart by rememberSaveable { androidx.compose.runtime.mutableLongStateOf(0L) }
    var editTulpa by remember { mutableStateOf<TulpaEntity?>(null) }
    var newTulpa by remember { mutableStateOf(false) }
    var editCard by remember { mutableStateOf<WonderlandCardEntity?>(null) }
    var newCard by remember { mutableStateOf(false) }
    val t = tulpas.firstOrNull { it.id == sel } ?: tulpas.firstOrNull()

    ScreenList {
        item(key = "dex_progress") { DexProgress(vm, "陪伴時光", "次", sessions.size, "sk_shift", listOf(10, 30, 100), "陪伴超過 1 分鐘就算一次，會帶來好感度與技能 EXP。") }
        item { AddHeader(if (tulpas.size > 1) "夥伴 ${tulpas.size}" else "夥伴", { newTulpa = true }) }
        if (t == null) item { EmptyState("還沒有夥伴。新增一位一起生活的朋友吧。", icon = "companion") }
        else {
            if (tulpas.size > 1) item { ChoiceChipRow(tulpas.map { ChipOption(it.id, it.name, "companion") }, t.id, { sel = it }) }
            item(key = "tulpa_" + t.id) {
                val c = hexColor(t.colorHex)
                LifaCard(accent = c) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        app.everley.lifaos.ui.components.Portrait(t.imageUri, Modifier.padding(end = 14.dp), size = 88.dp, background = if (t.imageUri.isBlank() && RainneDay.isRainne(t.name)) p.tint(c, 0.25f) else c) {
                            if (RainneDay.isRainne(t.name)) LifaIcon("fan", null, size = 66.dp) else LifaIcon("companion", null, size = 44.dp, tint = androidx.compose.ui.graphics.Color.White)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.titleLarge, color = p.ink)
                            if (t.birthDate.isNotBlank()) Text("相遇於 ${t.birthDate}" + (runCatching { java.time.LocalDate.parse(t.birthDate) }.getOrNull()?.let { "・第 ${TimeUtil.daysBetween(it, TimeUtil.today()) + 1} 天" } ?: ""), style = MaterialTheme.typography.bodySmall, color = p.ink2)
                        }
                        IconCircleButton("edit", "編輯 ${t.name}", { editTulpa = t }, size = 40.dp, background = p.surface)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("親密度 ${t.intimacy}/100", style = MaterialTheme.typography.labelLarge, color = p.ink)
                    LifaProgressBar(t.intimacy / 100f, color = c, height = 8.dp)
                    listOf("外貌" to t.appearance, "個性" to t.personality, "聲音" to t.voice, "喜歡" to t.likes, "關於" to t.note).filter { it.second.isNotBlank() }.forEach { (k, v) ->
                        Text("$k：$v", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            if (RainneDay.isRainne(t.name)) item(key = "rainne_now") {
                val hour = remember { java.time.LocalTime.now().hour }
                val (title, text) = remember(hour) { RainneDay.now(hour, TimeUtil.today().toEpochDay()) }
                LifaCard(accent = hexColor(t.colorHex)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon(RainneDay.icon(hour), null, size = 28.dp, modifier = Modifier.padding(end = 10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("此刻的霖蘅・$title", style = MaterialTheme.typography.titleSmall, color = p.ink)
                            Text(text, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            }
            item {
                LifaCard {
                    Text("Forcing 陪伴時光", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    val nowMs = app.everley.lifaos.ui.screens.common.rememberNow(forceStart > 0, 1000)
                    if (forceStart > 0) {
                        Text("一起待了 ${TimeUtil.mmss(nowMs - forceStart)}", style = MaterialTheme.typography.headlineSmall, color = p.inkOf(hexColor(t.colorHex)))
                        NookButton("結束並記下", {
                            val id = t.id; val m = mode; val min = (((System.currentTimeMillis() - forceStart) / 60_000L).toInt()).coerceAtLeast(1); val n = note
                            vm.act("和 ${t.name} 相處 $min 分鐘", "companion") { logForcing(id, m, min, n) }
                            forceStart = 0L; note = ""
                        }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check")
                    } else NookButton("開始計時", { forceStart = System.currentTimeMillis() }, Modifier.fillMaxWidth(), kind = ButtonKind.PRIMARY, icon = "timer")
                    Hint("也可以直接填分鐘記一次：", Modifier.padding(top = 6.dp))
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillToggle("主動", mode == "active", { mode = "active" }, Modifier.weight(1f))
                        PillToggle("被動陪伴", mode == "passive", { mode = "passive" }, Modifier.weight(1f))
                    }
                    Stepper(minutes, { minutes = it }, Modifier.fillMaxWidth(), min = 1, max = 180, step = 5, label = "分鐘")
                    OutlinedTextField(note, { app.everley.lifaos.audio.SoundFx.type(); note = it }, Modifier.fillMaxWidth(), label = { Text("想記下的話（可空白）") })
                    Spacer(Modifier.height(8.dp))
                    NookButton("記下來", {
                        val id = t.id; val m = mode; val min = minutes; val n = note
                        vm.act("和 ${t.name} 相處 $min 分鐘", "companion") { logForcing(id, m, min, n) }
                        note = ""
                    }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check")
                    val mine = sessions.filter { it.tulpaId == t.id }.sortedByDescending { it.at }
                    if (mine.isNotEmpty()) Hint("累計 ${mine.sumOf { it.minutes }} 分鐘・${mine.size} 次・最近 ${TimeUtil.friendly(mine.first().at)}", Modifier.padding(top = 6.dp))
                }
            }
            item {
                LifaCard {
                    Text("雙人對話日記", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                        PillToggle("我寫", duoAuthor == "me", { duoAuthor = "me" }, Modifier.weight(1f))
                        PillToggle("${t.name} 說", duoAuthor == "tulpa", { duoAuthor = "tulpa" }, Modifier.weight(1f))
                    }
                    OutlinedTextField(duoText, { app.everley.lifaos.audio.SoundFx.type(); duoText = it }, Modifier.fillMaxWidth(), minLines = 2, label = { Text("今天想說什麼") })
                    Spacer(Modifier.height(8.dp))
                    NookButton("寫進日記", {
                        if (duoText.isNotBlank()) {
                            val now = TimeUtil.nowIso()
                            vm.save(DuoJournalEntity(id = TimeUtil.newId("dj"), tulpaId = t.id, author = duoAuthor, text = duoText.trim(), at = now, updatedAt = now))
                            duoText = ""
                        }
                    }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "feather")
                    val lines = duo.filter { it.tulpaId == t.id }
                    if (sealed && lines.isNotEmpty()) SealedNote(vm, "以前寫的 ${lines.size} 則鎖著")
                    if (!sealed) lines.sortedBy { it.at }.takeLast(20).forEach { d ->
                        val mine = d.author == "me"
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                            Column(
                                Modifier.fillMaxWidth(0.82f).clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = if (mine) 18.dp else 4.dp, bottomEnd = if (mine) 4.dp else 18.dp))
                                    .background(if (mine) p.tint(p.mint, 0.35f) else p.tint(hexColor(t.colorHex), 0.35f)).padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text((if (mine) "我" else t.name) + "・" + TimeUtil.friendly(d.at), style = MaterialTheme.typography.labelSmall, color = p.ink3)
                                Text(d.text, style = MaterialTheme.typography.bodyMedium, color = p.ink)
                            }
                        }
                    }
                }
            }
        }
        item { AddHeader("仙境卡 ${cards.size}", { newCard = true }) }
        item { Hint("在內心仙境裡的地方與細節，Forcing 時可以拿出來看。") }
        cards.forEach { c ->
            item(key = c.id) {
                LifaCard(accent = hexColor(c.colorHex), onClick = { editCard = c }) {
                    Text(c.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                    if (c.description.isNotBlank()) Text(c.description, style = MaterialTheme.typography.bodySmall, color = p.ink2)
                    if (c.senses.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) { c.senses.forEach { TagChip(it) } }
                }
            }
        }
    }

    if (newTulpa || editTulpa != null) {
        val base = editTulpa ?: TulpaEntity(id = TimeUtil.newId("tp"), name = "", birthDate = TimeUtil.todayKey())
        CrudSheet(
            title = if (editTulpa == null) "新增夥伴" else "編輯夥伴",
            fields = listOf(
                FieldSpec.Picture("imageUri", "立繪"), FieldSpec.Text("name", "名字", required = true), FieldSpec.Text("appearance", "外貌", multiline = true),
                FieldSpec.Text("personality", "個性", multiline = true), FieldSpec.Text("voice", "聲音"), FieldSpec.Text("likes", "喜歡的東西"),
                FieldSpec.ColorPick("colorHex", "代表色"), FieldSpec.Date("birthDate", "相遇的日子"), FieldSpec.Number("intimacy", "親密度（0～100）", max = 100.0), FieldSpec.Text("note", "關於", multiline = true),
            ),
            initial = mapOf("imageUri" to base.imageUri, "name" to base.name, "appearance" to base.appearance, "personality" to base.personality, "voice" to base.voice, "likes" to base.likes, "colorHex" to base.colorHex, "birthDate" to base.birthDate, "intimacy" to base.intimacy, "note" to base.note),
            onDismiss = { newTulpa = false; editTulpa = null }, icon = "companion", isNew = editTulpa == null,
            note = "放下夥伴會一併清掉他的 Forcing 紀錄。",
            onSave = { v -> vm.save(base.copy(imageUri = v.str("imageUri"), name = v.str("name").trim(), appearance = v.str("appearance"), personality = v.str("personality"), voice = v.str("voice"), likes = v.str("likes"), colorHex = v.str("colorHex").ifBlank { base.colorHex }, birthDate = v.str("birthDate"), intimacy = v.int("intimacy").coerceIn(0, 100), note = v.str("note")), v.str("name").trim()); null },
            onDelete = editTulpa?.let { e -> { vm.delete(e) } },
        )
    }
    if (newCard || editCard != null) {
        val base = editCard ?: WonderlandCardEntity(id = TimeUtil.newId("wl"), title = "")
        CrudSheet(
            title = if (editCard == null) "新增仙境卡" else "編輯仙境卡",
            fields = listOf(FieldSpec.Text("title", "地點", required = true), FieldSpec.Text("description", "描述", multiline = true), FieldSpec.Lines("senses", "感官細節", hint = "聞到、聽到、摸到的東西，一行一個"), FieldSpec.ColorPick("colorHex", "顏色")),
            initial = mapOf("title" to base.title, "description" to base.description, "senses" to base.senses, "colorHex" to base.colorHex),
            onDismiss = { newCard = false; editCard = null }, icon = "leaf", isNew = editCard == null,
            onSave = { v -> vm.save(base.copy(title = v.str("title").trim(), description = v.str("description"), senses = v.list("senses"), colorHex = v.str("colorHex").ifBlank { base.colorHex }), v.str("title").trim()); null },
            onDelete = editCard?.let { e -> { vm.delete(e) } },
        )
    }
}
