// File: app/src/main/java/app/everley/lifaos/ui/screens/safe/JournalPage.kt
package app.everley.lifaos.ui.screens.safe

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.audio.VoiceNotes
import app.everley.lifaos.data.local.entity.JournalEntity
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.TeaBook
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.BarsTone
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.PhotoStrip
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.RecordBar
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.VoicePill
import app.everley.lifaos.ui.screens.tea.careAsk
import app.everley.lifaos.ui.screens.tea.rememberMic
import app.everley.lifaos.ui.screens.today.MOODS
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay

private const val EXTRA = "jnx"

/**
 * 私密日記的一整頁。邊寫邊存：停筆一秒就收好了，往下滑、按返回、切去別的 App 都不會掉字。
 * 可以放照片和一段聲音；以前的今天寫過什麼，會夾在最上面。
 */
@Composable
fun JournalPage(vm: LifaViewModel, j: JournalEntity?, gender: String, open: (String) -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val base = remember { j ?: JournalEntity(id = TimeUtil.newId("jn"), at = TimeUtil.nowIso(), genderFlow = gender) }
    val extra = vm.recs(EXTRA).firstOrNull { it.refId == base.id }
    val all = vm.rows("journals") { it.journalDao().observeAll() }
    var text by remember { mutableStateOf(base.text) }
    var mood by remember { mutableStateOf(base.mood) }
    var kind by remember { mutableStateOf(base.bodyKindness) }
    var dirty by remember { mutableIntStateOf(0) }
    var kept by remember { mutableStateOf(false) }
    var sure by remember { mutableStateOf(false) }
    val real = j != null || kept
    fun keepNow() {
        if (dirty == 0) return
        val blank = text.isBlank() && kind.isBlank() && extra?.images.isNullOrEmpty() && extra?.d("voice").isNullOrBlank()
        if (blank && !real) return
        kept = true
        vm.exec { save(base.copy(text = text, mood = mood, moodLevel = MOODS.firstOrNull { it[0] == mood }?.get(3)?.toInt() ?: 2, bodyKindness = kind, updatedAt = TimeUtil.nowIso())) }
    }
    fun more(f: (RecordEntity) -> RecordEntity) { dirty++; vm.exec { save(f(database.recordDao().getById("jnx_${base.id}") ?: RecordEntity("jnx_${base.id}", EXTRA, refId = base.id, at = base.at))) } }
    LaunchedEffect(dirty) { if (dirty > 0) { delay(1000); keepNow() } }
    val last by rememberUpdatedState { keepNow() }
    DisposableEffect(Unit) { onDispose { last(); VoiceNotes.stopPlay() } }
    fun leave() { SoundFx.play(Cue.PAGE); if (dirty > 0 && TeaBook.needsCare(text)) careAsk(ctx, open); onClose() }
    val recording by VoiceNotes.recording.collectAsStateWithLifecycle()
    val day = TimeUtil.dateOf(base.at) ?: TimeUtil.today()

    Dialog({ leave() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(p.isDark)
        app.everley.lifaos.ui.components.HoldPopups()
        val mic = rememberMic()
        Column(Modifier.fillMaxSize().background(p.paper).statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("back", "合起來", { leave() }, size = 48.dp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("${day.monthValue} 月 ${day.dayOfMonth} 日・週${"一二三四五六日"[day.dayOfWeek.value - 1]}", style = MaterialTheme.typography.titleLarge, color = p.ink)
                    Hint(if (dirty == 0) "只有你看得到" else if (kept || j != null) "寫的都收著了" else "寫了就會自己收好")
                }
                if (real) IconCircleButton(if (sure) "check" else "trash", if (sure) "真的丟掉" else "丟掉這一篇", { if (sure) { dirty = 0; extra?.let { vm.exec { delete(it) } }; vm.delete(base); onClose() } else sure = true }, size = 44.dp, tint = if (sure) p.coral else p.ink3)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
                if (j == null) Memory(all, day, base.id)
                Row(Modifier.sideScroll(edge = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MOODS.forEach { m ->
                        val on = mood == m[0]
                        Row(Modifier.clip(RoundedCornerShape(50)).background(if (on) p.mix(hexColor(m[2]), 0.45f) else p.surface).clickable(role = Role.RadioButton) { SoundFx.play(Cue.PICK); mood = m[0]; dirty++ }.padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            LifaIcon(m[1], null, size = 24.dp); Text(app.everley.lifaos.data.repository.moodName(m[0]), style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
                val rule = p.line2
                BasicTextField(
                    text, { SoundFx.type(); text = it; dirty++ }, textStyle = MaterialTheme.typography.bodyLarge.copy(color = p.ink, lineHeight = 34.sp), cursorBrush = SolidColor(p.ink),
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp).defaultMinSize(minHeight = 340.dp).drawBehind { val h = 34.sp.toPx(); var y = h; while (y <= size.height + 1f) { drawLine(rule, Offset(0f, y - 2.dp.toPx()), Offset(size.width, y - 2.dp.toPx()), 1.5.dp.toPx()); y += h } },
                    decorationBox = { inner -> Box { if (text.isEmpty()) Text("想寫什麼都可以", style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 34.sp), color = p.ink3); inner() } },
                )
                TeaField(kind, { kind = it; dirty++ }, "今天對身體溫柔的一件事", Modifier.fillMaxWidth().padding(top = 14.dp))
                PhotoStrip(extra?.images.orEmpty(), { l -> more { it.copy(images = l) } }, Modifier.padding(top = 14.dp), size = 96.dp)
                val v = extra?.d("voice").orEmpty()
                Spacer(Modifier.height(12.dp))
                when {
                    recording -> RecordBar { got -> if (got != null) { SoundFx.play(Cue.SAVE); more { it.with("voice" to "${got.first}#${got.second}") } } }
                    v.isBlank() -> NookButton("說一段話", mic, kind = ButtonKind.SOFT, icon = "mic")
                    else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoicePill(v.substringBefore('#'), v.substringAfter('#').toIntOrNull() ?: 0, p.indigo, Modifier.clip(RoundedCornerShape(50)).background(p.surface))
                        NookButton("拿掉", { more { it.with("voice" to "") } }, kind = ButtonKind.GHOST, small = true)
                    }
                }
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}

/** 去年今天；沒有的話看一個月前、一週前的今天。 */
@Composable
private fun Memory(all: List<JournalEntity>, day: java.time.LocalDate, me: String) {
    val p = LifaTheme.colors
    val hit = remember(all, day) {
        val said = all.filter { it.id != me && it.text.isNotBlank() }.groupBy { TimeUtil.dateOf(it.at) }
        ((1L..10L).map { day.minusYears(it) to if (it == 1L) "去年今天" else "$it 年前的今天" } + listOf(day.minusMonths(1) to "一個月前", day.minusWeeks(1) to "上禮拜的今天")).firstNotNullOfOrNull { (d, w) -> said[d]?.maxByOrNull { it.text.length }?.let { w to it } }
    } ?: return
    var full by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(28.dp)).background(p.mix(p.star, 0.24f)).clickable(role = Role.Button) { full = !full }.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("book", null, Modifier.size(24.dp), size = 24.dp); Text(hit.first, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.weight(1f).padding(start = 8.dp)); Text(hit.second.mood, style = MaterialTheme.typography.labelMedium, color = p.ink2, textAlign = TextAlign.End) }
        Text(hit.second.text, style = MaterialTheme.typography.bodyLarge, color = p.ink, maxLines = if (full) Int.MAX_VALUE else 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
    }
}
