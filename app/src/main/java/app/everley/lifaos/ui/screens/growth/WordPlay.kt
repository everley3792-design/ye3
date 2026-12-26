// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/WordPlay.kt
package app.everley.lifaos.ui.screens.growth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.audio.Speak
import app.everley.lifaos.data.local.entity.VocabCardEntity
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.launch

/** 答對之後的那一面：意思、例句，再按下一張。 */
@Composable
private fun Right(c: VocabCardEntity, onNext: () -> Unit) {
    val p = LifaTheme.colors
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text(c.word, style = MaterialTheme.typography.headlineMedium, color = p.ink); Spacer(Modifier.size(10.dp)); SayButton(c.word, 38.dp) }
        Text(c.zh, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp))
        c.examples.take(2).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp)) }
        NookButton("下一張", onNext, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.LEAF, icon = "chev", big = true)
    }
}

/** 拼字：看中文，把散掉的字母一顆一顆點回去。太長的片語就用整個字來排。點錯了再點一下拿回來。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpellGame(c: VocabCardEntity, onDone: (Boolean) -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val byWord = c.word.count { it.isLetter() } > 13 && ' ' in c.word.trim()
    val want = remember(c.id) { if (byWord) c.word.trim().split(' ').filter { it.isNotBlank() } else c.word.filter { it.isLetter() }.map { it.toString() } }
    val tiles = remember(c.id) { var s = want.shuffled(); var n = 0; while (s == want && want.toSet().size > 1 && n++ < 6) s = want.shuffled(); s }
    val put = remember(c.id) { mutableStateListOf<Int>() }
    var peek by remember(c.id) { mutableStateOf(false) }
    var ok by remember(c.id) { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    if (ok) { Right(c) { onDone(!peek) }; return }
    fun check() {
        if (put.size < want.size) return
        if (put.map { tiles[it].lowercase() } == want.map { it.lowercase() }) { SoundFx.play(Cue.GLOW); Haptics.success(ctx); Speak.say(ctx, c.word); ok = true }
        else { SoundFx.play(Cue.NOPE); co.launch { shake.snapTo(1f); shake.animateTo(0f, spring(dampingRatio = 0.2f, stiffness = 900f)) } }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(c.zh.ifBlank { c.enDef }, style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = TextAlign.Center)
        if (c.partOfSpeech.isNotBlank()) Hint(c.partOfSpeech)
        FlowRow(Modifier.padding(top = 16.dp).graphicsLayer { translationX = shake.value * 14.dp.toPx() }, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            want.indices.forEach { i ->
                val t = put.getOrNull(i)
                Box(
                    Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 48.dp).clip(RoundedCornerShape(16.dp)).background(if (t != null) p.mix(p.star, 0.5f) else p.cream2)
                        .clickable(enabled = t != null, role = Role.Button, onClickLabel = "拿回來") { SoundFx.play(Cue.UNCHECK); put.removeAt(i) }.padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(t?.let { tiles[it].lowercase() } ?: if (peek) want[i].take(1).lowercase() else "", style = MaterialTheme.typography.titleLarge, color = if (t != null) p.ink else p.ink3) }
            }
        }
        FlowRow(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.forEachIndexed { i, t ->
                val used = i in put
                Box(
                    Modifier.graphicsLayer { alpha = if (used) 0.22f else 1f }.defaultMinSize(minWidth = 48.dp, minHeight = 52.dp).clip(RoundedCornerShape(20.dp)).background(p.mix(p.ice, 0.4f))
                        .clickable(enabled = !used, role = Role.Button) { SoundFx.play(Cue.TYPE); put += i; check() }.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(t.lowercase(), style = MaterialTheme.typography.titleLarge, color = p.ink) }
            }
        }
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("唸一次", { Speak.say(ctx, c.word) }, kind = ButtonKind.SOFT, icon = "sound", small = true)
            NookButton(if (peek) "看答案" else "給一點提示", { if (peek) { ok = true } else peek = true }, kind = ButtonKind.GHOST, icon = "bulb", small = true)
        }
    }
}

/** 聽寫：聽到什麼就打什麼。對不上的時候，對的字母留著，不一樣的地方標出來，再試一次就好。 */
@Composable
fun DictateGame(c: VocabCardEntity, onDone: (Boolean) -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    var text by remember(c.id) { mutableStateOf("") }
    var tried by remember(c.id) { mutableStateOf("") }
    var peek by remember(c.id) { mutableStateOf(false) }
    var ok by remember(c.id) { mutableStateOf(false) }
    LaunchedEffect(c.id) { Speak.say(ctx, c.word) { app.everley.lifaos.ui.components.LifaMessenger.banner("手機還沒有英文語音，先玩拼字吧", "聽寫", "mute") } }
    if (ok) { Right(c) { onDone(!peek) }; return }
    fun norm(s: String) = s.trim().lowercase().replace('’', '\'').replace(Regex("\\s+"), " ")
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(104.dp).clip(CircleShape).background(p.mix(p.ice, 0.45f)).clickable(role = Role.Button, onClickLabel = "再聽一次") { Speak.say(ctx, c.word) }, contentAlignment = Alignment.Center) { LifaIcon("sound", "再聽一次", size = 46.dp) }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("再聽一次", { Speak.say(ctx, c.word) }, kind = ButtonKind.GHOST, small = true)
            NookButton("慢慢唸", { Speak.say(ctx, c.word, slow = true) }, kind = ButtonKind.GHOST, small = true)
        }
        TeaField(text, { text = it }, "聽到什麼就打什麼", Modifier.fillMaxWidth().padding(top = 10.dp), background = p.cream2)
        if (tried.isNotBlank()) {
            val want = norm(c.word)
            Text(buildAnnotatedString { norm(tried).forEachIndexed { i, ch -> withStyle(SpanStyle(color = if (want.getOrNull(i) == ch) p.inkOf(p.leaf) else p.coral)) { append(ch) } } }, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 10.dp))
            Hint("綠色的都對。${want.length} 個字母" + if (peek) "，開頭是 ${want.take(2)}" else "")
        }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton(if (peek) "看答案" else "想不起來", { if (peek) { focus.clearFocus(); ok = true } else { peek = true; if (tried.isBlank()) tried = text.ifBlank { "?" } } }, kind = ButtonKind.SOFT, icon = "bulb")
            NookButton("對一下", {
                if (norm(text) == norm(c.word)) { focus.clearFocus(); SoundFx.play(Cue.GLOW); Haptics.success(ctx); ok = true } else { SoundFx.play(Cue.NOPE); tried = text }
            }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", enabled = text.isNotBlank())
        }
        Spacer(Modifier.height(4.dp))
    }
}
