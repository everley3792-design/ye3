// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/InboxScreen.kt
package app.everley.lifaos.ui.screens.daily

import app.everley.lifaos.ui.components.viewable
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.audio.VoiceNotes
import app.everley.lifaos.data.local.entity.OcIdeaEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.KitRec
import app.everley.lifaos.data.repository.createMicroQuest
import app.everley.lifaos.data.repository.kitDone
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.ui.components.squish
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.studio.fiveColors
import app.everley.lifaos.ui.screens.tea.RecordBar
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaShare
import app.everley.lifaos.ui.screens.tea.VoicePill
import app.everley.lifaos.ui.screens.tea.rememberMic
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import app.everley.lifaos.worker.Reminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

private fun label(r: RecordEntity) = r.body.ifBlank { when { r.d("audio").isNotBlank() -> "一段聲音"; r.images.isNotEmpty() -> "一張圖"; else -> "一件事" } }

/** 先丟進來：說一句、打一行、放照片都可以。分類是之後的事，也可以永遠不分類。 */
@Composable
fun InboxScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val all = vm.recs(KitRec.INBOX).sortedByDescending { it.at }
    val open = all.filter { it.state.isBlank() }
    val done = all.filter { it.state.isNotBlank() }
    var text by app.everley.lifaos.ui.components.rememberDraft("inbox:new")
    var sorting by rememberSaveable { mutableStateOf(scope.sub == "sort") }
    val recording by VoiceNotes.recording.collectAsStateWithLifecycle()
    val mic = rememberMic()
    fun put(r: RecordEntity) {
        vm.act("丟進來了", "tray") { save(r); kitDone("inbox", 20, "", 0, "", "先丟進來") }
        if (app.everley.lifaos.data.repository.TeaBook.needsCare(r.body)) app.everley.lifaos.ui.screens.tea.careAsk(ctx, scope.open)
    }
    fun fresh() = RecordEntity(TimeUtil.newId("in"), KitRec.INBOX, at = TimeUtil.nowIso())
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { l ->
        if (l.isNotEmpty()) co.launch {
            val got = withContext(Dispatchers.IO) { l.mapNotNull { u: Uri -> PicStore.load(ctx, u, PicStore.maxEdge)?.let { PicStore.saveBitmap(it) } } }
            got.forEachIndexed { i, ref -> vm.save(fresh().copy(id = TimeUtil.newId("in") + i, images = listOf(ref))) }
            LifaMessenger.banner("收進 ${got.size} 張，想到再分類", "先丟進來", "image"); SoundFx.play(Cue.SAVE)
        }
    }
    if (sorting && open.isNotEmpty()) { Sorter(scope, open) { sorting = false }; return }

    ScreenList {
        item(key = "drop") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(p.surface).padding(10.dp)) {
                Pic("art:basket_in", Modifier.fillMaxWidth().aspectRatio(2.1f).clip(RoundedCornerShape(28.dp)), edge = 820)
                if (recording) RecordBar(Modifier.padding(top = 8.dp)) { got -> if (got != null) put(fresh().with("audio" to got.first, "sec" to "${got.second}")) }
                else {
                    TeaField(text, { text = it }, "腦袋裡的一件事", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 2, background = p.surface2)
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("說一句", { mic() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "mic")
                        NookButton("放照片", { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image")
                        NookButton("丟進來", { if (text.isNotBlank()) { put(fresh().copy(body = text.trim())); text = "" } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "tray", enabled = text.isNotBlank())
                    }
                }
            }
        }
        if (open.isNotEmpty()) item(key = "go") {
            LifaCard(accent = p.star) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("籃子裡有 ${open.size} 件", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("一次看一件。不想分的可以一直放著。") }
                    NookButton("來分類", { SoundFx.play(Cue.PAGE); sorting = true }, kind = ButtonKind.LEAF, icon = "box")
                }
            }
        } else item { EmptyState(if (done.isEmpty()) "想到什麼就丟進來，現在不用決定它是什麼。" else "籃子空了。", icon = "basket") }
        open.forEach { r -> item(key = r.id) { InboxRow(r) { vm.delete(r) } } }
        if (done.isNotEmpty()) item { Hint("放好的 ${done.size} 件", Modifier.padding(top = 8.dp, start = 6.dp)) }
        done.take(20).forEach { r -> item(key = r.id) { ListRow(label(r), subtitle = r.tag, icon = "check", trailing = { LifaIcon("x", "拿掉紀錄", Modifier.clip(CircleShape).clickable { vm.delete(r) }.padding(10.dp), size = 13.dp, tint = p.ink3) }) } }
        item { Hint("在別的 App 按「分享」，選 Lifa OS，也會直接掉進這個籃子。") }
    }
}

@Composable
private fun InboxRow(r: RecordEntity, onDrop: () -> Unit) {
    val p = LifaTheme.colors
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (r.images.isNotEmpty()) { Pic(r.images.first(), Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)), edge = 220); Spacer(Modifier.width(10.dp)) }
        Column(Modifier.weight(1f)) {
            if (r.d("audio").isNotBlank()) VoicePill(r.d("audio"), r.d("sec").toIntOrNull() ?: 0, p.coral) else Text(label(r), style = MaterialTheme.typography.bodyLarge, color = p.ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(TimeUtil.friendly(r.at), style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.padding(top = 2.dp))
        }
        LifaIcon("x", "不要了", Modifier.clip(CircleShape).clickable { onDrop() }.padding(10.dp), size = 14.dp, tint = p.ink3)
    }
}

private class Spot(val id: String, val name: String, val icon: String, val hint: String)
private val SPOTS = listOf(
    Spot("quest", "任務", "flag", "放進任務公會"), Spot("remind", "提醒", "bell", "到時候叫你"), Spot("idea", "靈感", "bulb", "圖會自動取色"), Spot("eye", "眼睛圖書館", "eye", "好看的，畫圖時抽"), Spot("want", "想買", "hourglass", "先冷靜一下"),
    Spot("reply", "要回", "chat", "放到慢慢回"), Spot("tea", "茶話", "teacup", "貼給霖蘅看"), Spot("keep", "就放著", "folder", "留在這裡"), Spot("drop", "不用了", "x", "拿掉"),
)

/** 一次一件：看、聽、選一個地方，它就飛過去。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sorter(scope: AppScope, open: List<RecordEntity>, onClose: () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val motion = LifaTheme.motion.enabled
    var skip by rememberSaveable { mutableStateOf(listOf<String>()) }
    val queue = open.sortedBy { it.at }.let { l -> l.filter { it.id !in skip } + l.filter { it.id in skip } }
    val now = queue.first()
    var word by rememberSaveable(now.id) { mutableStateOf(now.body) }
    var whenAsk by rememberSaveable(now.id) { mutableStateOf(false) }
    val title = word.trim().ifBlank { label(now) }
    fun close(tag: String) = vm.save(now.copy(body = word.trim(), state = "done", tag = tag))
    fun go(s: Spot) {
        // 只有圖或聲音的，先寫幾個字，不然任務會叫做「一張圖」
        if (word.isBlank() && s.id in setOf("quest", "remind", "reply")) { SoundFx.play(Cue.NOPE); LifaMessenger.banner("先在上面補幾個字，之後才認得出來", s.name, "edit"); return }
        SoundFx.play(Cue.DROP); Haptics.tap(ctx)
        when (s.id) {
            "quest" -> { vm.exec { createMicroQuest(title.take(40)) }; close("變成任務") }
            "remind" -> whenAsk = true
            "idea" -> {
                if (now.images.isEmpty()) { val t = TimeUtil.nowIso(); vm.save(OcIdeaEntity(TimeUtil.newId("oi"), title.take(40), source = "manual", note = if (title.length > 40) title else "", at = t, updatedAt = t)) }
                else vm.exec { val b = withContext(Dispatchers.IO) { PicStore.decode(now.images.first(), 480) }; if (b != null) save(RecordEntity(TimeUtil.newId("pl"), KitRec.PALETTE, title = word.trim().ifBlank { "從截圖來的" }, body = fiveColors(b.asSoft()).mapIndexed { i, h -> "第 ${i + 1} 多的顏色|$h" }.joinToString("\n"), images = now.images, at = TimeUtil.nowIso())) }
                close(if (now.images.isEmpty()) "放進靈感匣" else "放進配色")
            }
            "eye" -> { val n = TimeUtil.nowIso(); if (now.images.isEmpty()) vm.save(OcIdeaEntity(TimeUtil.newId("oi"), title.take(40), source = "manual", at = n, updatedAt = n)) else vm.exec { now.images.forEach { save(RecordEntity(TimeUtil.newId("ey"), app.everley.lifaos.ui.screens.studio.Eye.KIND, word.trim(), images = listOf(it), at = n, updatedAt = n)) } }; close(if (now.images.isEmpty()) "放進靈感匣" else "放進眼睛圖書館") }
            "want" -> { vm.putSlow(word.trim().ifBlank { "想買的那個" }.take(30), 0, now.images.firstOrNull().orEmpty(), ""); close("放進冷靜箱") }
            "reply" -> { vm.save(RecordEntity(TimeUtil.newId("rl"), Rec.REPLYLATER, title = title.take(20), body = app.everley.lifaos.data.content.PeopleBook.openers.random(), images = now.images, at = TimeUtil.nowIso()).with("what" to if (title.length > 20) title else "")); close("放到慢慢回") }
            "tea" -> { close("貼到茶話"); TeaShare.put(word.trim(), now.images); scope.open("tea/compose/share") }
            "keep" -> close("留在這裡")
            else -> vm.delete(now)
        }
    }
    androidx.activity.compose.BackHandler { onClose() }
    ScreenList {
        item { Row(verticalAlignment = Alignment.CenterVertically) { NookButton("先到這裡", onClose, kind = ButtonKind.GHOST, icon = "back", small = true); Text("還有 ${open.size} 件", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.weight(1f).padding(start = 10.dp)); NookButton("等一下再看", { skip = skip - now.id + now.id; SoundFx.play(Cue.PAGE) }, kind = ButtonKind.SOFT, small = true, enabled = open.size > 1) } }
        item(key = "card") {
            AnimatedContent(now, transitionSpec = { if (!motion) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None else (slideInVertically { it / 5 } + fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith (slideOutHorizontally { it / 2 } + fadeOut() + scaleOut(targetScale = 0.8f)) }, contentKey = { it.id }, label = "sort") { r ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(p.note).padding(14.dp)) {
                    if (r.images.isNotEmpty()) Pic(r.images.first(), Modifier.fillMaxWidth().heightIn(max = 380.dp).aspectRatio(1f).clip(RoundedCornerShape(26.dp)).viewable(r.images), edge = 820, contentScale = ContentScale.Fit)
                    if (r.d("audio").isNotBlank()) VoicePill(r.d("audio"), r.d("sec").toIntOrNull() ?: 0, p.coral, Modifier.fillMaxWidth())
                    TeaField(word, { word = it }, if (r.d("audio").isNotBlank()) "聽一下，寫幾個字（可以不寫）" else "補幾個字（可以不寫）", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 2)
                    Text(TimeUtil.friendly(r.at), style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.padding(top = 6.dp, start = 6.dp))
                }
            }
        }
        if (whenAsk) item(key = "when") {
            LifaCard(accent = p.star) {
                Text("什麼時候叫你？", style = MaterialTheme.typography.titleMedium, color = p.ink)
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    times().forEach { (l, m) -> Chip(l, false, { remind(ctx, vm, title, m); close("$l 提醒") ; whenAsk = false }) }
                    Chip("先不要", false, { whenAsk = false })
                }
            }
        }
        item(key = "spots") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 4) {
                SPOTS.forEach { s ->
                    val src = remember { MutableInteractionSource() }
                    Column(Modifier.weight(1f).squish(src, 0.92f).clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(src, null, role = Role.Button) { go(s) }.semantics { contentDescription = "${s.name}，${s.hint}" }.padding(vertical = 12.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(52.dp).clip(CircleShape).background(p.mix(LifaTheme.app, 0.16f)), contentAlignment = Alignment.Center) { LifaIcon(s.icon, null, size = 32.dp, tint = if (s.id == "drop") p.ink3 else p.ink) }
                        Text(s.name, style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
    }
}

/** 今晚八點、明早十點，換算成幾分鐘後。 */
private fun times(): List<Pair<String, Int>> {
    val now = LocalDateTime.now()
    fun until(t: LocalDateTime) = Duration.between(now, t).toMinutes().toInt().coerceAtLeast(1)
    val eight = now.toLocalDate().atTime(LocalTime.of(20, 0))
    val dawn = TimeUtil.nextMorning()
    return listOfNotNull("一小時後" to 60, if (now.isBefore(eight.minusMinutes(30))) "今晚八點" to until(eight) else null, "${dawn.first}十點" to until(dawn.second), "三天後" to until(now.toLocalDate().plusDays(3).atTime(14, 0)))
}
private fun remind(ctx: android.content.Context, vm: LifaViewModel, title: String, minutes: Int) { vm.save(Reminders.once(title, minutes)); app.everley.lifaos.ui.screens.care.remindSaid(ctx, title, "到時候叫你") }

internal fun androidx.compose.ui.graphics.ImageBitmap.asSoft(): android.graphics.Bitmap { val b = asAndroidBitmap(); return if (b.config == android.graphics.Bitmap.Config.ARGB_8888) b else b.copy(android.graphics.Bitmap.Config.ARGB_8888, false) }
