// File: app/src/main/java/app/everley/lifaos/ui/screens/home/SaySheet.kt
package app.everley.lifaos.ui.screens.home

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.semantics.semantics
import app.everley.lifaos.ui.i18n.contentDescription
import app.everley.lifaos.data.repository.sayWorld
import app.everley.lifaos.data.repository.sayLearn
import app.everley.lifaos.ui.screens.daily.recs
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
import app.everley.lifaos.ui.i18n.Text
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
    "any" to listOf("奶茶 65，午餐 120", "明天下午三點交稿", "晚上十點提醒我吃藥", "買貓砂、牛奶", "夢到在海邊飛", "serendipity=意外的好運", "今天好累", "霖蘅說：慢慢來", "完成 洗碗"),
    "event" to listOf("下午三點交稿", "晚上七點跟朋友吃飯", "每個月 5 號驅蟲", "三點到五點畫圖"),
    "quest" to listOf("畫草稿 15 分鐘", "每天喝水", "每週整理書桌", "寫完一頁設定"),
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

internal fun lineOf(s: Said): String = when (s.kind) {
    SaidKind.SPEND -> "${GameMath.formatNt(s.amount)}・${QuickInputParser.categoryOf(s.title)}"
    SaidKind.EARN -> "${GameMath.formatNt(s.amount)}・照比例分到三個帳戶"
    SaidKind.DONE -> "直接打勾"
    SaidKind.BUY -> "買菜清單"
    SaidKind.IDEA, SaidKind.ART -> "靈感匣"
    SaidKind.MOOD -> s.extra.ifBlank { "只記這句話，不幫你判斷" }
    SaidKind.DREAM -> "夢的紀錄"
    SaidKind.WORD -> s.extra.ifBlank { "變成單字卡" }
    SaidKind.CARD -> "塔羅日記" + if (s.extra == "1") "・逆位" else ""
    SaidKind.READ -> if (s.extra.endsWith("p")) "第 ${s.extra.dropLast(1)} 頁" else s.extra
    SaidKind.PET -> s.extra.ifBlank { "毛孩的紀錄" }
    SaidKind.HER -> "霖蘅的回應紀錄"
    SaidKind.BOX -> "先放著，之後再分"
    SaidKind.TODO -> s.whenText(TimeUtil.today()).ifBlank { "今天" }
    else -> s.whenText(TimeUtil.today())
}

/**
 * 記一下：打一句、按住說一句，或放一張照片；一句話裡有好幾件事會自己拆開。
 * 下面馬上看得到會放去哪裡，不對就點一下換，它會記住。五秒內可以復原。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SayHost(vm: LifaViewModel, open: (String) -> Unit) {
    val now by SayBox.now.collectAsStateWithLifecycle()
    val ask = now ?: return
    val p = LifaTheme.colors; val ctx = LocalContext.current; val any = ask.mode == "any"
    var text by rememberDraft("say:${ask.mode}")
    val forced = remember { androidx.compose.runtime.mutableStateMapOf<Int, SaidKind>() }; val mood = remember { androidx.compose.runtime.mutableStateMapOf<Int, String>() }; var pick by remember { mutableStateOf(0) }
    var world by remember { mutableStateOf(app.everley.lifaos.util.SayWorld()) }; LaunchedEffect(Unit) { world = vm.repo.sayWorld() }
    val list = remember(text, world, forced.toMap(), mood.toMap()) { if (text.isBlank()) emptyList() else if (any) app.everley.lifaos.util.SayMore.many(text, world).mapIndexed { i, h -> shape(h, text, ask, forced[i]).let { s -> mood[i]?.let { m -> s.copy(extra = m) } ?: s } } else listOf(shape(SayIt.parse(text), text, ask, forced[0])) }
    val at = pick.coerceIn(0, (list.size - 1).coerceAtLeast(0)); val said = list.getOrNull(at)
    val focus = remember { FocusRequester() }; var talk by remember { mutableStateOf<app.everley.lifaos.audio.Ear.Talk?>(null) }; var before by remember { mutableStateOf("") }; val loud by app.everley.lifaos.audio.Ear.level.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { delay(220); runCatching { focus.requestFocus() } }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { talk?.drop() } }
    fun change(t: String) { text = t; forced.clear(); mood.clear(); pick = 0 }

    fun send() {
        val s = said ?: return
        if (ask.mode == "quest") { val q = saidQuest(s, ask.tier); vm.put(q, "放進${QuestTier.label(q.tier)}：${q.title}", "flag") }
        else {
            if (any) forced.forEach { (i, k) -> list.getOrNull(i)?.let { x -> val raw = x.title; vm.exec { sayLearn(raw, k) } } }
            vm.say(list)
            val rings = list.any { it.kind == SaidKind.REMIND || it.kind == SaidKind.MED || it.kind == SaidKind.VISIT || it.kind == SaidKind.EVENT && it.time != null }
            if (rings && !LifaNotifications.canPost(ctx)) remindSaid(ctx, "提醒", "")
        }
        if (TeaBook.needsCare(text)) careAsk(ctx, open)
        text = ""; SayBox.close()
    }
    fun hear() {
        before = text.trim(); fun join(s: String) = if (before.isBlank()) s else "$before；$s"
        talk = app.everley.lifaos.audio.Ear.talk(ctx, { change(join(it)) }, { r -> talk = null; if (r == null) app.everley.lifaos.ui.components.LifaMessenger.banner("現在聽不到，先用打的吧", "記一下", "mic") else if (r.isNotBlank()) change(join(r)) })
        if (talk == null) app.everley.lifaos.ui.components.LifaMessenger.banner("這支手機沒有語音輸入。可以用鍵盤上的麥克風，或到「先丟進來」錄一段聲音", "記一下", "mic") else app.everley.lifaos.audio.Haptics.tap(ctx)
    }
    val mic = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok -> if (!ok) app.everley.lifaos.ui.components.LifaMessenger.banner("沒關係，用打的也可以", "記一下", "mic") }
    val photo = app.everley.lifaos.ui.components.rememberPhotoPick { ref -> val t = text.trim(); vm.save(app.everley.lifaos.data.local.entity.RecordEntity(TimeUtil.newId("in"), app.everley.lifaos.data.repository.KitRec.INBOX, body = t, images = listOf(ref), at = TimeUtil.nowIso()), "先放在籃子裡"); text = ""; SayBox.close() }

    TeaSheet({ SayBox.close() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(when (ask.mode) { "event" -> "放進 ${(ask.day ?: TimeUtil.today()).let { "${it.monthValue}/${it.dayOfMonth}" }}${ask.time?.let { " $it" }.orEmpty()}"; "quest" -> "放進任務公會"; else -> "記一下" }, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f))
            ask.onMore?.let { more -> NookButton("寫詳細一點", { val s = said ?: Said("", if (ask.mode == "event") SaidKind.EVENT else SaidKind.TODO, ask.day); text = ""; SayBox.close(); more(s) }, kind = ButtonKind.GHOST, icon = "edit", small = true) }
        }
        TeaField(text, { change(it) }, if (ask.mode == "quest") "想做什麼，打一句就好" else "打一句就好，好幾件事也可以一起說", Modifier.fillMaxWidth().padding(top = 12.dp).focusRequester(focus), onSend = { send() })
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val on = talk != null
            Row(Modifier.weight(1f).defaultMinSize(minHeight = 50.dp).clip(CircleShape).background(p.mix(p.coral, if (on) 0.35f + loud * 0.4f else 0.16f)).pointerInput(Unit) {
                awaitEachGesture { awaitFirstDown(); if (!app.everley.lifaos.audio.Ear.allowed(ctx)) { mic.launch(android.Manifest.permission.RECORD_AUDIO); return@awaitEachGesture }; hear(); waitForUpOrCancellation(); talk?.done() }
            }.semantics { contentDescription = if (on) "正在聽" else "按住說話" }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) { LifaIcon("mic", null, size = 24.dp); Spacer(Modifier.width(8.dp)); Text(if (on) "在聽，說完放開" else "按住說", style = MaterialTheme.typography.labelLarge, color = p.ink) }
            if (any) NookButton("放照片", { photo() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image")
        }
        if (said == null) {
            val log = vm.recs("saylog").sortedByDescending { it.at }.take(5)
            if (any && log.isNotEmpty()) { Text("剛剛記的", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 16.dp)); log.forEach { r -> Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(22.dp)).background(p.surface.copy(alpha = 0.7f)).clickable(role = Role.Button, onClickLabel = "打開它在的地方") { SayBox.close(); open(r.d("route")) }.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(r.d("icon").ifBlank { "check" }, null, size = 24.dp); Text(r.title, style = MaterialTheme.typography.bodyMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp)); Text(SaidKind.entries.firstOrNull { it.name == r.tag }?.label.orEmpty(), style = MaterialTheme.typography.labelMedium, color = p.ink3) } } }
            FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EXAMPLES[ask.mode].orEmpty().forEach { e -> Text(e, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.clip(RoundedCornerShape(50)).background(p.surface.copy(alpha = 0.7f)).clickable(role = Role.Button) { change(e) }.padding(horizontal = 15.dp, vertical = 11.dp)) }
            }
        } else {
            val q = if (ask.mode == "quest") saidQuest(said, ask.tier) else null
            list.forEachIndexed { i, s -> Row(Modifier.fillMaxWidth().padding(top = if (i == 0) 14.dp else 6.dp).defaultMinSize(minHeight = if (list.size > 1) 56.dp else 72.dp).clip(RoundedCornerShape(30.dp)).background(p.mix(p.star, if (i == at) 0.28f else 0.1f)).clickable(enabled = list.size > 1, role = Role.Button) { pick = i; SoundFx.play(Cue.PICK) }.padding(horizontal = 12.dp, vertical = if (list.size > 1) 6.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
                val big = if (list.size > 1) 40.dp else 50.dp
                Box(Modifier.size(big).clip(CircleShape).background(p.surface), contentAlignment = Alignment.Center) { LifaIcon(if (q != null) "flag" else if (s.kind == SaidKind.TODO) saidIcon(s.title) else s.kind.icon, null, size = big * 0.64f) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.title, style = if (list.size > 1) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(if (q != null) "${QuestTier.label(q.tier)}・${q.durationMin} 分鐘・+${q.rewardBells}" else "${s.kind.label}・${lineOf(s)}", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
                }
            } }
            if (said.kind == SaidKind.MOOD) Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("鬱期", "平穩", "輕躁", "高張力").forEach { m -> PillToggle(app.everley.lifaos.data.repository.moodName(m), said.extra == m, { SoundFx.play(Cue.PICK); mood[at] = if (said.extra == m) "" else m }) } }
            if (q == null) Row(Modifier.padding(top = 12.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val kinds = if (ask.mode == "event") listOf(SaidKind.EVENT, SaidKind.REMIND, SaidKind.VISIT, SaidKind.MED) else listOfNotNull(SaidKind.TODO, SaidKind.EVENT, SaidKind.REMIND, SaidKind.BUY, SaidKind.IDEA, SaidKind.MOOD, SaidKind.DREAM, SaidKind.ART, SaidKind.HER, SaidKind.MED, SaidKind.VISIT, SaidKind.BOX, SaidKind.WORD.takeIf { said.title.any { it in 'a'..'z' } }, said.kind) + (if (said.amount > 0) listOf(SaidKind.SPEND, SaidKind.EARN) else emptyList()) + SaidKind.DONE
                // 現在聽成哪一種就排最前面
                kinds.distinct().sortedBy { it != said.kind }.forEach { k -> PillToggle(k.label, k == said.kind, { SoundFx.play(Cue.PICK); forced[at] = k }, icon = k.icon) }
            }
        }
        NookButton(if (ask.mode == "quest") "放進公會" else if (list.size > 1) "${list.size} 件都放好" else "放好", { send() }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.LEAF, icon = "check", big = true, enabled = said != null)
    }
}
