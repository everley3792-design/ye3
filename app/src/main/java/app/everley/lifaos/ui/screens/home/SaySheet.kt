// File: app/src/main/java/app/everley/lifaos/ui/screens/home/SaySheet.kt
package app.everley.lifaos.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.TeaBook
import app.everley.lifaos.data.repository.saidIcon
import app.everley.lifaos.data.repository.saidQuest
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.rememberDraft
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.screens.care.remindSaid
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.screens.tea.careAsk
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.QuickInputParser
import app.everley.lifaos.util.Said
import app.everley.lifaos.util.SaidKind
import app.everley.lifaos.util.SayIt
import app.everley.lifaos.util.TimeUtil
import app.everley.lifaos.worker.LifaNotifications
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate
import java.time.LocalTime

/** 從哪裡打開「記一下」：首頁什麼都收；日曆只放那一天的行程；任務公會放進那一階。 */
class SayAsk(val mode: String = "any", val day: LocalDate? = null, /** 按住哪個時間叫出來的 */ val time: java.time.LocalTime? = null, val tier: String = QuestTier.DAILY, /** 完整的表單（把聽懂的帶過去） */ val onMore: ((Said) -> Unit)? = null)

object SayBox {
    val now = MutableStateFlow<SayAsk?>(null)
    fun open(ask: SayAsk = SayAsk()) { now.value = ask }
    fun close() { now.value = null }
}

private val EXAMPLES = mapOf(
    "any" to listOf("奶茶 65", "明天下午三點交稿", "晚上十點提醒我吃藥", "買貓砂", "每週五倒垃圾", "完成 洗碗"),
    "event" to listOf("下午三點交稿", "晚上七點跟朋友吃飯", "每個月 5 號驅蟲", "三點到五點畫圖"),
    "quest" to listOf("畫三條線 5 分鐘", "每天喝水", "每週整理書桌", "寫完一頁設定"),
)

/** 換一種放法：缺時間的補上，錢的那種留著原本整句話。 */
private fun shape(h: Said, raw: String, ask: SayAsk, forced: SaidKind?): Said {
    val today = TimeUtil.today()
    var s = h
    val kind = forced ?: if (ask.mode == "event" && h.kind in setOf(SaidKind.TODO, SaidKind.SPEND, SaidKind.EARN, SaidKind.DONE)) SaidKind.EVENT else h.kind
    if (kind != h.kind) s = s.copy(kind = kind, title = if (h.amount > 0 && kind != SaidKind.SPEND && kind != SaidKind.EARN) raw.trim() else h.title)
    if (kind == SaidKind.EVENT || kind == SaidKind.VISIT) s = s.copy(date = s.date ?: ask.day ?: today, time = s.time ?: ask.time)
    if (kind == SaidKind.REMIND || kind == SaidKind.MED) {
        val t = s.time ?: LocalTime.now().plusHours(1).withSecond(0).withNano(0)
        s = s.copy(time = t, date = s.date ?: if (s.repeat != 0) null else if (t.isAfter(LocalTime.now())) today else today.plusDays(1))
    }
    return s
}

private fun lineOf(s: Said): String = when (s.kind) {
    SaidKind.SPEND -> "${GameMath.formatNt(s.amount)}・${QuickInputParser.categoryOf(s.title)}"
    SaidKind.EARN -> "${GameMath.formatNt(s.amount)}・照比例分到三個帳戶"
    SaidKind.DONE -> "直接打勾"
    SaidKind.TODO -> s.whenText(TimeUtil.today()).ifBlank { "今天" }
    else -> s.whenText(TimeUtil.today())
}

/**
 * 記一下：打一句就好，下面馬上看得到會放去哪裡，不對就點一下換。
 * 放下去之後五秒內可以復原，所以不用想太久。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SayHost(vm: LifaViewModel, open: (String) -> Unit) {
    val now by SayBox.now.collectAsStateWithLifecycle()
    val ask = now ?: return
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    var text by rememberDraft("say:${ask.mode}")
    var forced by remember { mutableStateOf<SaidKind?>(null) }
    val said = remember(text, forced) { if (text.isBlank()) null else shape(SayIt.parse(text), text, ask, forced) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(220); runCatching { focus.requestFocus() } }

    fun send() {
        val s = said ?: return
        if (ask.mode == "quest") { val q = saidQuest(s, ask.tier); vm.put(q, "放進${QuestTier.label(q.tier)}：${q.title}", "flag") }
        else {
            vm.say(s)
            val rings = s.kind == SaidKind.REMIND || s.kind == SaidKind.MED || s.kind == SaidKind.VISIT || s.kind == SaidKind.EVENT && s.time != null
            if (rings && !LifaNotifications.canPost(ctx)) remindSaid(ctx, "提醒", "")
        }
        if (TeaBook.needsCare(text)) careAsk(ctx, open)
        text = ""; SayBox.close()
    }

    TeaSheet({ SayBox.close() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(when (ask.mode) { "event" -> "放進 ${(ask.day ?: TimeUtil.today()).let { "${it.monthValue}/${it.dayOfMonth}" }}${ask.time?.let { " $it" }.orEmpty()}"; "quest" -> "放進任務公會"; else -> "記一下" }, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f))
            ask.onMore?.let { more -> NookButton("寫詳細一點", { val s = said ?: Said("", if (ask.mode == "event") SaidKind.EVENT else SaidKind.TODO, ask.day); text = ""; SayBox.close(); more(s) }, kind = ButtonKind.GHOST, icon = "edit", small = true) }
        }
        TeaField(text, { text = it; forced = null }, if (ask.mode == "quest") "想做什麼，打一句就好" else "打一句就好，日期、時間、錢都聽得懂", Modifier.fillMaxWidth().padding(top = 12.dp).focusRequester(focus), onSend = { send() })
        if (said == null) {
            FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EXAMPLES[ask.mode].orEmpty().forEach { e ->
                    Text(e, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.clip(RoundedCornerShape(50)).background(p.surface.copy(alpha = 0.7f)).clickable(role = Role.Button) { text = e }.padding(horizontal = 15.dp, vertical = 11.dp))
                }
            }
        } else {
            val q = if (ask.mode == "quest") saidQuest(said, ask.tier) else null
            Row(Modifier.fillMaxWidth().padding(top = 14.dp).defaultMinSize(minHeight = 72.dp).clip(RoundedCornerShape(30.dp)).background(p.mix(p.star, 0.24f)).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(50.dp).clip(CircleShape).background(p.surface), contentAlignment = Alignment.Center) { LifaIcon(if (q != null) "flag" else if (said.kind == SaidKind.TODO) saidIcon(said.title) else said.kind.icon, null, size = 32.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(said.title, style = MaterialTheme.typography.titleLarge, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(if (q != null) "${QuestTier.label(q.tier)}・${q.durationMin} 分鐘・+${q.rewardBells}" else lineOf(said), style = MaterialTheme.typography.bodyMedium, color = p.ink2)
                }
            }
            if (q == null) Row(Modifier.padding(top = 12.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val kinds = if (ask.mode == "event") listOf(SaidKind.EVENT, SaidKind.REMIND, SaidKind.VISIT, SaidKind.MED) else listOfNotNull(SaidKind.TODO, SaidKind.EVENT, SaidKind.REMIND, SaidKind.MED, SaidKind.VISIT) + (if (said.amount > 0) listOf(SaidKind.SPEND, SaidKind.EARN) else emptyList()) + SaidKind.DONE
                // 現在聽成哪一種就排最前面
                kinds.sortedBy { it != said.kind }.forEach { k -> PillToggle(k.label, k == said.kind, { SoundFx.play(Cue.PICK); forced = k }, icon = k.icon) }
            }
        }
        NookButton(if (ask.mode == "quest") "放進公會" else "放好", { send() }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.LEAF, icon = "check", big = true, enabled = said != null)
    }
}
