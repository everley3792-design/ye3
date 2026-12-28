// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/LinePractice.kt
package app.everley.lifaos.ui.screens.academy

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.*
import app.everley.lifaos.net.*
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Lang
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.growth.SayButton
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

private val EN_LINE = Regex("[A-Za-z]+[^A-Za-z]+[A-Za-z]+")
/** 這一則看片筆記裡有沒有英文台詞可以練 */
internal fun hasLine(n: RecordEntity): Boolean = EN_LINE.containsMatchIn(n.body)
/** 只留英文那一段：中文的註解不唸 */
internal fun lineOf(n: RecordEntity): String = n.body.lines().map { it.replace(Regex("[\\u3000-\\u303f\\u4e00-\\u9fff\\uff00-\\uffef]+"), " ").trim() }.filter { EN_LINE.containsMatchIn(it) }.joinToString(" ").ifBlank { n.body }

/** 影片裡聽到的一句台詞：先聽、跟著說、錄起來比一比。 */
@Composable
internal fun LinePractice(vm: LifaViewModel, n: RecordEntity, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val line = remember(n.id, n.body) { lineOf(n) }; var hide by rememberSaveable(n.id) { mutableStateOf(false) }; val times = n.d("said").toIntOrNull() ?: 0
    DisposableEffect(Unit) { onDispose { Speak.stop() } }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) {
        Hint(n.title); Text(if (hide) cz("先不看字，用耳朵", "Ears only") else line, style = MaterialTheme.typography.headlineSmall, color = if (hide) p.ink3 else p.ink, modifier = Modifier.padding(vertical = 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(0.7f to cz("慢慢唸", "Slow"), 1f to cz("平常速度", "Normal")).forEach { (v, z) -> NookButton(z, { Speak.read(ctx, listOf(line), v, onFail = { LifaMessenger.banner("這支手機還沒有英文語音", "設定的語言裡可以下載", "sound") }) {} }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "sound", small = true) }; Chip(cz("遮起來", "Hide"), hide, { hide = !hide }, icon = "eye") }
        Text(cz("換你說", "Your turn"), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)); Hint(cz("先跟語氣，再跟速度。錄音只留在手機裡。", "Copy the tone first, then the speed. Recordings stay on this phone."), Modifier.padding(bottom = 8.dp))
        RecordRow(n.d("voice"), n.d("sec").toIntOrNull() ?: 0) { v, s -> vm.save(n.with("voice" to v, "sec" to "$s", "said" to "${times + 1}").copy(updatedAt = TimeUtil.nowIso())); vm.act("跟著說", "mic") { practiceSkill("sk_lang", 6) } }
        if (times > 0) Hint(cz("練過 $times 次", "Practised $times times"), Modifier.padding(top = 10.dp))
    } }
}

/** 練習室裡的一格：看片時記下來的英文台詞 */
@Composable
internal fun MovieLines(vm: LifaViewModel) {
    val p = LifaTheme.colors; val l = vm.recs(Vi.NOTE).filter(::hasLine).sortedWith(compareBy<RecordEntity> { it.d("said").toIntOrNull() ?: 0 }.thenByDescending { it.at }); var open by remember { mutableStateOf("") }; if (l.isEmpty()) return
    l.firstOrNull { it.id == open }?.let { LinePractice(vm, it) { open = "" } }
    LifaCard { Text(cz("看片記下來的台詞", "Lines you kept"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cz("聽到喜歡的句子記在影片筆記，就會出現在這裡。", "English lines from your video notes land here.")); l.take(4).forEach { n -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(p.surface2).clickable(role = Role.Button) { open = n.id; SoundFx.play(Cue.OPEN) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("mic", null, size = 24.dp); Text(lineOf(n), style = MaterialTheme.typography.bodyLarge, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp)); (n.d("said").toIntOrNull() ?: 0).let { if (it > 0) Hint("$it 次") } } } }
}
