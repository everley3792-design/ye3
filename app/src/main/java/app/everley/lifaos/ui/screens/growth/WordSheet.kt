// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/WordSheet.kt
package app.everley.lifaos.ui.screens.growth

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
import app.everley.lifaos.audio.Speak
import app.everley.lifaos.data.content.EnglishPack
import app.everley.lifaos.net.*
import app.everley.lifaos.ui.screens.tea.TeaSheet

/** 點一個字就會打開的小字典：發音、中文、英文解釋、例句，一鍵變成卡片，也可以去劍橋看完整的。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordSheet(vm: LifaViewModel, word: String, line: String = "", from: String = "", /** 書:章:位置，之後可以跳回去 */ src: String = "", onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope()
    var w by remember(word) { mutableStateOf(word.trim().trim('.', ',', '"', '“', '”', '!', '?', ';', ':', '(', ')')) }; var i by remember { mutableStateOf<WordInfo?>(null) }; var busy by remember { mutableStateOf(true) }
    val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }; val have = cards.any { it.word.equals(i?.word ?: w, true) }; val own = EnglishPack.pack.words.firstOrNull { it.word == (i?.word ?: w).lowercase() }
    LaunchedEffect(w) { busy = true; i = Dict.look(ctx, w); busy = false }
    val fail = { LifaMessenger.banner("這支手機還沒有英文語音，到系統設定搜尋「文字轉語音」就能下載", "英文", "sound") }
    TeaSheet(onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(i?.word ?: w, style = MaterialTheme.typography.headlineMedium, color = p.ink); if (!i?.phon.isNullOrBlank()) Text(i!!.phon, style = MaterialTheme.typography.bodyMedium, color = p.ink2) }
            listOf("UK" to true, "US" to false).forEach { (n, b) -> Column(Modifier.padding(start = 8.dp).clip(RoundedCornerShape(20.dp)).background(p.mix(p.ice, 0.4f)).clickable(onClickLabel = "$n 發音") { Speak.say(ctx, i?.word ?: w, 0.85f, b, fail) }.padding(horizontal = 14.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon("sound", null, size = 22.dp); Text(n, style = MaterialTheme.typography.labelMedium, color = p.ink) } }
        }
        val x = i
        if (busy) Text("翻字典中……", color = p.ink2, modifier = Modifier.padding(vertical = 18.dp))
        else if (x == null) Hint(if (Online.on(ctx, Wire.DICT)) "字典裡沒有找到。可以自己寫中文，或去劍橋看看。" else "字典的連網開關是關著的，到設定打開就能查。", Modifier.padding(vertical = 14.dp))
        else {
            if (x.zh.isNotBlank()) Text(x.zh, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp))
            x.senses.take(4).forEach { s -> Column(Modifier.padding(top = 10.dp)) { Row { TagChip(s.pos); Text(s.def, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(start = 8.dp).weight(1f)) }; if (s.ex.isNotBlank()) Text(s.ex, style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 3.dp, start = 4.dp)) } }
            if (own != null && own.pairs.isNotEmpty()) { Text("常常一起出現", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp)); FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { own.pairs.forEach { TagChip(it, accent = p.leaf) } } }
            val fam = own?.family.orEmpty() + x.syn.take(4); if (fam.isNotEmpty()) { Text(if (own?.family.isNullOrEmpty()) "意思接近" else "同一家的字", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp)); FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { fam.distinct().forEach { f -> Chip(f, false, { w = f.substringBefore(" ") }) } } }
        }
        if (line.isNotBlank()) Text("「$line」", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 12.dp))
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton(if (have) "已經有這張卡了" else "變成單字卡", {
                val n = TimeUtil.nowIso(); val z = x
                val id = TimeUtil.newId("vc"); if (src.isNotBlank()) vm.exec { save(RecordEntity("ws_$id", "wordsrc", from, line, refId = id, at = n, data = mapOf("src" to src))) }
                vm.save(VocabCardEntity(id, z?.word ?: w, z?.senses?.firstOrNull()?.pos ?: own?.pos.orEmpty(), z?.zh ?: own?.zh.orEmpty(), z?.senses?.firstOrNull()?.def.orEmpty(), z?.syn.orEmpty().take(5), z?.ant.orEmpty().take(4), listOf(line, z?.senses?.firstOrNull { it.ex.isNotBlank() }?.ex ?: own?.line.orEmpty()).filter { it.isNotBlank() }, from, source = if (from.isBlank()) "manual" else "book", createdAt = n, updatedAt = n), z?.word ?: w); SoundFx.play(Cue.STAMP)
            }, Modifier.weight(1.3f), kind = ButtonKind.LEAF, icon = "feather", enabled = !have)
            NookButton("劍橋", { Online.open(ctx, Dict.cambridge(x?.word ?: w)) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "globe")
        }
    }
}

/** 一段英文，點哪個字查哪個字 */
@Composable
fun TapText(text: String, modifier: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge, mark: Set<String> = emptySet(), onWord: (String, String) -> Unit) {
    val p = LifaTheme.colors; var lay by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }; val ctx = LocalContext.current; val go by rememberUpdatedState(onWord)
    Text(androidx.compose.ui.text.buildAnnotatedString { append(text); if (mark.isNotEmpty()) Regex("[A-Za-z']+").findAll(text).forEach { m -> if (EnglishPack.bases(m.value).any { it in mark }) addStyle(androidx.compose.ui.text.SpanStyle(background = p.mix(p.star, 0.45f)), m.range.first, m.range.last + 1) } }, style = style, color = p.ink, onTextLayout = { lay = it }, modifier = modifier.pointerInput(text) { detectTapGestures { o -> val l = lay ?: return@detectTapGestures; val at = l.getOffsetForPosition(o).coerceIn(0, (text.length - 1).coerceAtLeast(0)); val i = listOf(at, at - 1, at + 1).firstOrNull { it in text.indices && text[it].isLetter() } ?: return@detectTapGestures; var a = i; var b = i; while (a > 0 && (text[a - 1].isLetter() || text[a - 1] in "'’-")) a--; while (b < text.length - 1 && (text[b + 1].isLetter() || text[b + 1] in "'’-")) b++; Haptics.tick(ctx); val s = text.lastIndexOfAny(charArrayOf('.', '?', '!', '\n'), a - 1) + 1; val e = text.indexOfAny(charArrayOf('.', '?', '!', '\n'), b).let { if (it < 0) text.length else it + 1 }; go(text.substring(a, b + 1), text.substring(s, e).trim()) } })
}
