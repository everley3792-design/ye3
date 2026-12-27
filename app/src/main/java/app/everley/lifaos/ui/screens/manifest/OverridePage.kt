// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/OverridePage.kt
package app.everley.lifaos.ui.screens.manifest

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.audio.VoiceNotes
import app.everley.lifaos.data.local.entity.OverrideMode
import app.everley.lifaos.data.local.entity.RealityOverrideEntity
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.OverrideMath
import app.everley.lifaos.data.repository.overrideChoose
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.HoldOrb
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.LifaSlider
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.num
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.RecordBar
import app.everley.lifaos.ui.screens.tea.VoicePill
import app.everley.lifaos.ui.screens.tea.rememberMic
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

internal fun fmt(v: Double): String = if (v % 1.0 == 0.0) "%,d".format(v.toLong()) else "%.1f".format(v)
/** 錢的單位放前面，其他的放後面。 */
internal fun withUnit(v: Double, unit: String): String = when { unit.startsWith("NT") -> "NT\$${fmt(v)}"; unit.isBlank() || unit == "%" || unit == "×" || unit == "°C" -> fmt(v) + unit; else -> "${fmt(v)} $unit" }

/** 接了真資料的那一格：現在真的有多少、是從哪裡來的。 */
internal class RealNow(val now: Double, val from: String, val route: String)

@Composable
internal fun realNow(room: OverrideRoom, link: String): RealNow? = when (link) {
    "jar" -> {
        val acc = room.vm.rows("accounts") { it.accountDao().observeAll() }
        val tx = room.vm.rows("transactions") { it.transactionDao().observeAll() }
        val sum = remember(acc, tx) { GameMath.ledger(acc, tx).total.toDouble() }
        RealNow(sum, "三個帳戶加起來", "wallet")
    }
    "books" -> RealNow(room.vm.rows("books") { it.bookDao().observeAll() }.count { it.status == "done" }.toDouble(), "書架上讀完的", "books")
    "orders" -> {
        val month = TimeUtil.todayKey().take(7)
        RealNow(room.vm.rows("bounties") { it.bountyDao().observeAll() }.count { it.kind == "commission" && TimeUtil.dateOf(it.acceptedAt)?.toString()?.startsWith(month) == true }.toDouble(), "這個月接下的委託", "desk")
    }
    "sats" -> RealNow(room.vm.recs("sats").size.toDouble(), "睡前走過的晚上", "sats")
    else -> null
}

/** 一格的整頁：那句話、自己錄的聲音、走進去看得到什麼、小事、數字、舊故事，還有這一格收到的證據。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OverridePage(room: OverrideRoom, o: RealityOverrideEntity, onEdit: () -> Unit, onBack: () -> Unit) {
    val vm = room.vm
    val p = LifaTheme.colors
    val t = room.track(o.id)
    val done = room.written(o)
    var just by remember(o.id) { mutableStateOf(false) }
    var numbers by remember { mutableStateOf(false) }
    var old by rememberSaveable(o.id) { mutableStateOf(false) }
    var line by remember { mutableStateOf<ProofLine?>(null) }
    val recording by VoiceNotes.recording.collectAsStateWithLifecycle()
    val mic = rememberMic()
    val book = rememberProofBook(room, o.id)
    if (numbers) NumberEditor(room, o) { numbers = false }
    line?.let { l -> ProofEditor(room, l) { line = null } }

    ScreenList {
        item(key = "bar") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                NookButton("全部", onBack, kind = ButtonKind.SOFT, icon = "back", small = true, cue = Cue.BACK)
                Spacer(Modifier.weight(1f))
                IconCircleButton("pin", if (o.pinned) "不釘了" else "釘在最上面", { vm.save(o.copy(pinned = !o.pinned)) }, background = if (o.pinned) p.mix(p.star, 0.5f) else p.surface)
                IconCircleButton("edit", "改一改", onEdit)
            }
        }
        item(key = "main") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(dawn()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                GlassPill(o.label, room.icon(o))
                BigLine(OverrideMath.headline(o), Modifier.padding(top = 14.dp, start = 6.dp, end = 6.dp))
                AnimatedContent(done, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) }, label = "sealed", modifier = Modifier.padding(top = 16.dp)) { on ->
                    if (on) SealedMark(t.days.size, just, size = 108) else HoldOrb(if (app.everley.lifaos.ui.i18n.Lang.en) "Hold to\nmake it real" else "按住\n寫進現實", { just = true; vm.writeDown(o) }, size = 172.dp)
                }
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tally("${t.days.size}", "天寫過"); Tally("${t.proofs}", "件證據"); Tally("${t.acts}", "件小事")
                }
            }
        }
        item(key = "voice") {
            LifaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("mic", null, size = 32.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text("自己說一次", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(if (o.voiceRef.isBlank()) "用已經實現的語氣，睡前會輕輕放給你聽。" else "睡前流程走到這句話的時候，會放這一段。") }
                }
                when {
                    recording -> RecordBar(Modifier.padding(top = 8.dp)) { got ->
                        if (got != null) { if (o.voiceRef.isNotBlank()) VoiceNotes.file(o.voiceRef).delete(); vm.save(o.copy(voice = "${got.first}#${got.second}", updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.SAVE) }
                    }
                    o.voiceRef.isBlank() -> NookButton("錄這一句", mic, Modifier.padding(top = 12.dp), kind = ButtonKind.INDIGO, icon = "mic")
                    else -> Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        VoicePill(o.voiceRef, o.voiceSec, p.indigo, Modifier.clip(RoundedCornerShape(50)).background(p.surface2))
                        NookButton("重錄", mic, kind = ButtonKind.GHOST, icon = "refresh", small = true)
                    }
                }
            }
        }
        if (o.story4d.isNotBlank()) item(key = "scene") {
            LifaCard(accent = p.indigo) {
                Text("走進去看得到什麼", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text(o.story4d, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp), color = p.ink, modifier = Modifier.padding(top = 8.dp))
                NookButton("今晚睡前走這裡", { vm.exec { overrideChoose(o.id) }; room.scope.open("sats") }, Modifier.padding(top = 12.dp), kind = ButtonKind.INDIGO, icon = "moon")
            }
        }
        item(key = "acts") { ActsCard(room, o) }
        item(key = "number") { NumberCard(room, o) { numbers = true } }
        if (o.story3d.isNotBlank()) item(key = "old") {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface.copy(alpha = 0.6f)).clickable(role = Role.Button) { SoundFx.play(Cue.FLIP); old = !old }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                LifaIcon("folder", null, size = 26.dp); Spacer(Modifier.width(12.dp))
                Text(if (old) o.story3d else "舊故事收在這裡，點一下看", style = MaterialTheme.typography.bodyMedium, color = p.ink3, modifier = Modifier.weight(1f))
                LifaIcon(if (old) "down" else "chev", null, size = 15.dp, tint = p.ink3)
            }
        }
        item(key = "proofs") { SectionHeader("這一格收到的") { NookButton("收一件", { val r = freshProof(o); line = ProofLine(r.id, "", ProofKind.PROOF, "", rec = r) }, kind = ButtonKind.STAR, icon = "plus", small = true) } }
        if (book.isEmpty()) item(key = "none") { Hint("還沒有。一句剛好的話、一個剛好的折扣，都可以收進來。", Modifier.padding(horizontal = 6.dp)) }
        proofDays(room, book, limit = 14) { line = it }
        if (book.size > 14) item(key = "older") { NookButton("整本證據簿", { room.scope.open("evidence") }, kind = ButtonKind.GHOST, icon = "book", small = true) }
        item(key = "end") {
            NookButton(if (o.archived) "放回來" else "收起來", { vm.save(o.copy(archived = !o.archived, pinned = false)); if (!o.archived) onBack() }, Modifier.padding(top = 6.dp), kind = ButtonKind.GHOST, icon = "box")
        }
    }
}

@Composable
private fun RowScope.Tally(n: String, word: String) {
    val p = LifaTheme.colors
    Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(p.surface.copy(alpha = if (p.isDark) 0.4f else 0.58f)).padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(n, style = MaterialTheme.typography.titleLarge, color = p.ink); Text(word, style = MaterialTheme.typography.labelMedium, color = p.ink2)
    }
}

/** 數字只放在這裡：接了真資料的看真的，沒接的自己拉。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NumberCard(room: OverrideRoom, o: RealityOverrideEntity, onEdit: () -> Unit) {
    val vm = room.vm
    val p = LifaTheme.colors
    val real = realNow(room, o.link)
    LifaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (o.mode == OverrideMode.CHOICE) "今天是哪一種" else "想看數字的時候", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
            NookButton("改", onEdit, kind = ButtonKind.GHOST, icon = "edit", small = true)
        }
        if (o.mode == OverrideMode.CHOICE) {
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                o.options.forEach { opt -> PillToggle(opt, opt == o.choiceCurrent, { vm.save(o.copy(choiceCurrent = opt, updatedAt = TimeUtil.nowIso())) }, accent = p.indigo) }
            }
        } else if (real != null) {
            val k = if (o.target > 0) (real.now / o.target).toFloat().coerceIn(0f, 1f) else 0f
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) { Hint(real.from); Text(withUnit(real.now, o.unit), style = MaterialTheme.typography.headlineSmall, color = p.ink) }
                Column(horizontalAlignment = Alignment.End) { Hint("已經實現的"); Text(withUnit(o.target, o.unit), style = MaterialTheme.typography.titleLarge, color = p.inkOf(p.indigo)) }
            }
            LifaProgressBar(k, Modifier.padding(top = 8.dp), color = p.indigo)
            NookButton("去看看", { room.scope.open(real.route) }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "chev", small = true)
        } else {
            val lo = minOf(o.min, o.max, o.target); val hi = maxOf(o.min, o.max, o.target).let { if (it <= lo) lo + 1 else it }
            fun at(v: Double) = ((v - lo) / (hi - lo)).toFloat().coerceIn(0f, 1f)
            var pos by remember(o.id, o.current) { mutableFloatStateOf(at(o.current)) }
            val step = o.step.takeIf { it > 0 } ?: 1.0
            val value = (Math.round((lo + pos * (hi - lo)) / step) * step).coerceIn(lo, hi)
            LifaSlider(pos, { pos = it; SoundFx.slide(it) }, p.indigo, "現在的感覺", Modifier.padding(top = 6.dp)) { vm.save(o.copy(current = value, updatedAt = TimeUtil.nowIso())) }
            Row(Modifier.fillMaxWidth()) {
                Text("現在 ${withUnit(value, o.unit)}", style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.weight(1f))
                Text("已經實現的 ${withUnit(o.target, o.unit)}", style = MaterialTheme.typography.labelLarge, color = p.inkOf(p.indigo), textAlign = TextAlign.End)
            }
        }
        if (o.anchorDate.isNotBlank()) TagChip("放在 ${o.anchorDate}", Modifier.padding(top = 8.dp), icon = "calendar", accent = p.indigo)
    }
}

@Composable
private fun NumberEditor(room: OverrideRoom, o: RealityOverrideEntity, onClose: () -> Unit) {
    CrudSheet(
        title = "數字怎麼看", icon = "sliders", isNew = false, onDismiss = onClose,
        fields = listOf(
            FieldSpec.Pick("mode", "形式", listOf(Option(OverrideMode.SLIDER, "數字"), Option(OverrideMode.CHOICE, "幾種選一種"))),
            FieldSpec.Pick("link", "數字從哪裡來", listOf(Option("", "自己拉"), Option("jar", "三個帳戶"), Option("books", "讀完的書"), Option("orders", "這個月的委託"), Option("sats", "睡前走過幾次"))),
            FieldSpec.Text("unit", "單位", placeholder = "%、本、張……"), FieldSpec.Number("target", "已經實現的數字", min = -1_000_000_000.0, decimals = 1), FieldSpec.Number("current", "現在的數字", min = -1_000_000_000.0, decimals = 1),
            FieldSpec.Number("min", "滑桿最左邊", min = -1_000_000_000.0, decimals = 1), FieldSpec.Number("max", "滑桿最右邊", min = -1_000_000_000.0, decimals = 1), FieldSpec.Number("step", "一格多少", decimals = 1),
            FieldSpec.Lines("options", "幾種選一種的時候，有哪些"), FieldSpec.Text("choiceTarget", "已經實現的是哪一種"), FieldSpec.Date("anchorDate", "想放一個日期的話"),
        ),
        initial = mapOf("mode" to o.mode, "link" to o.link, "unit" to o.unit, "target" to o.target, "current" to o.current, "min" to o.min, "max" to o.max, "step" to o.step, "options" to o.options, "choiceTarget" to o.choiceTarget, "anchorDate" to o.anchorDate),
        onSave = { v ->
            val opts = v.list("options")
            if (v.str("mode") == OverrideMode.CHOICE && opts.size < 2) return@CrudSheet "至少要寫兩種，一行一種"
            if (v.str("mode") != OverrideMode.CHOICE && v.num("min") >= v.num("max")) return@CrudSheet "最右邊要比最左邊大"
            room.vm.save(
                o.copy(
                    mode = v.str("mode").ifBlank { OverrideMode.SLIDER }, link = v.str("link"), unit = v.str("unit").trim(), target = v.num("target"), current = v.num("current"), min = v.num("min"), max = v.num("max"), step = v.num("step").takeIf { it > 0 } ?: 1.0,
                    options = opts, choiceTarget = v.str("choiceTarget").trim(), choiceCurrent = o.choiceCurrent.takeIf { it in opts } ?: opts.firstOrNull().orEmpty(), anchorDate = v.str("anchorDate"), updatedAt = TimeUtil.nowIso(),
                ), o.label,
            )
            null
        },
    )
}

/** 點「收一件證據」帶過來的那一格。 */
internal fun freshProof(cell: RealityOverrideEntity?): RecordEntity = RecordEntity(TimeUtil.newId("ev"), app.everley.lifaos.data.local.entity.Rec.EVIDENCE, tag = PROOF_OF[cell?.domainId] ?: "小事", refId = cell?.id.orEmpty())
private val PROOF_OF = mapOf("d_look" to "身體", "d_wealth" to "錢", "d_home" to "家", "d_mind" to "作品", "d_love" to "人", "d_super" to "小事")
