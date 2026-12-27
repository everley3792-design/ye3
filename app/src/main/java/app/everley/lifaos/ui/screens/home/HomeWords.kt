// File: app/src/main/java/app/everley/lifaos/ui/screens/home/HomeWords.kt
package app.everley.lifaos.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.data.content.Word1
import app.everley.lifaos.ui.screens.tea.TeaSheet

/** 上一次看到的樣子：回到首頁直接擺好，不會先空一格再把下面推開 */
private object Last { var words: List<Word1> = emptyList(); var pick: Pick1? = null }

/** 首頁的小紙條：值得提起的一兩件事。點了去那裡；長按看為什麼，或叫它少說一點。 */
@Composable
fun SmartNotes(scope: AppScope, max: Int = 2) {
    val vm = scope.vm; val b by Brain.now.collectAsStateWithLifecycle(); var skip by rememberSaveable { mutableStateOf(listOf<String>()) }
    val l by produceState(Last.words, b, skip) { value = runCatching { vm.repo.homeWords() }.getOrDefault(emptyList()); Last.words = value }
    var why by remember { mutableStateOf<Word1?>(null) }; val p = LifaTheme.colors
    val show = l.filter { it.id !in skip }.take(max)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        show.forEach { w ->
            key(w.id) {
                Row(
                    Modifier.fillMaxWidth().quickHold(w.text, listOf(QuickItem("為什麼跟我說這個", "bulb", p.star) { why = w }, QuickItem("知道了，收起來", "check", p.leaf) { skip = skip + w.id; vm.exec { museSaid(w) } }, QuickItem("這類少一點", "mute", p.ice) { skip = skip + w.id; vm.exec { museMute(w.topic) }; LifaMessenger.banner("以後不提這類了。想放回來在「洞察」", "小紙條", "mute") }))
                        .clip(RoundedCornerShape(24.dp)).background(p.mix(if (w.topic == "heed") p.sakura else p.star, 0.26f)).clickable(role = Role.Button) { vm.exec { museSaid(w) }; scope.open(w.route.ifBlank { "insight" }) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LifaIcon(w.icon, null, size = 28.dp); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) { Text(w.text, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 3, overflow = TextOverflow.Ellipsis); if (w.sub.isNotBlank()) Hint(if (w.topic == "heed") w.sub.take(38) + "……" else w.sub) }
                    LifaIcon("chev", null, size = 16.dp, tint = p.ink3)
                }
            }
        }
    }
    why?.let { w -> TeaSheet({ why = null }) { Text("為什麼會說這個", style = MaterialTheme.typography.titleLarge, color = p.ink); Text(w.why, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)); Hint("全部在手機裡比對，沒有送出去。", Modifier.padding(top = 6.dp)) } }
}

/** 現在最適合的一件事：說得出理由，可以換，也可以不要。 */
@Composable
fun BestPick(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val b by Brain.now.collectAsStateWithLifecycle(); val quests by vm.quests.collectAsStateWithLifecycle()
    var skip by rememberSaveable { mutableStateOf(listOf<String>()) }; var hide by rememberSaveable { mutableStateOf("") }
    val x by produceState(Last.pick, b, skip, quests) { value = runCatching { vm.repo.bestQuest(skip.toSet()) }.getOrNull(); Last.pick = value }
    val q = x ?: return; if (hide == TimeUtil.todayKey()) return
    LifaCard(accent = p.leaf, menu = listOf(QuickItem("今天不用建議", "eye", p.ice) { hide = TimeUtil.todayKey() })) {
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("compass", null, size = 22.dp); Text("現在適合的一件", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.weight(1f).padding(start = 8.dp)); NookButton("換一件", { skip = skip + q.quest.id; SoundFx.play(Cue.FLIP) }, kind = ButtonKind.GHOST, small = true) }
        AnimatedContent(q, transitionSpec = { (slideInHorizontally { it / 4 } + fadeIn()).togetherWith(slideOutHorizontally { -it / 4 } + fadeOut(tween(90))) }, label = "pick") { v ->
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                QCheck(false) { vm.completeQuest(v.quest.id); skip = skip + v.quest.id }
                Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(v.quest.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(v.why); if (v.small.isNotBlank()) Text(v.small, style = MaterialTheme.typography.labelMedium, color = p.inkOf(p.leaf), modifier = Modifier.padding(top = 2.dp)) }
            }
        }
    }
}
