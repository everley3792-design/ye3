// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/EnglishToday.kt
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
import androidx.compose.material3.Text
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
import app.everley.lifaos.data.content.EnglishRoute
import app.everley.lifaos.data.content.Fix1
import app.everley.lifaos.data.content.Stop1
import app.everley.lifaos.data.repository.Brain
import app.everley.lifaos.data.repository.practiceSkill
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField

/** 正在學的字：排進複習、還沒很穩的那些 */
@Composable
internal fun learningWords(vm: LifaViewModel): Set<String> { val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }; return remember(cards) { cards.filter { it.box < 5 }.map { it.word.lowercase() }.toSet() } }

/** 今天的三站：複習、輸入、輸出。大約 10 分鐘；沒做完不會累積。 */
@Composable
internal fun TodayPage(vm: LifaViewModel, tabs: @Composable () -> Unit, go: (String, String) -> Unit) {
    val p = LifaTheme.colors; val today = TimeUtil.todayKey(); val meta = vm.recs("meta").firstOrNull { it.id == "enset" } ?: RecordEntity("enset", "meta"); val brain by Brain.now.collectAsStateWithLifecycle(); val size = meta.d("size").toIntOrNull() ?: listOf(3, 10, 10)[brain.load.coerceIn(0, 2)]
    val learn = learningWords(vm); val did = vm.recs("en_done"); val read = remember(did) { did.filter { it.tag == "read" && !it.at.startsWith(today) }.map { it.title }.toSet() }; val now = did.filter { it.at.startsWith(today) }; val words = vm.recs("word_day").firstOrNull { it.tag == today }?.num?.toInt() ?: 0
    val plan = remember(size, learn.isEmpty(), read, today) { EnglishRoute.plan(TimeUtil.today().toEpochDay(), size, EnglishPack.pack, learn, read) }
    fun done(s: Stop1): Boolean = when (s.kind) { "words" -> words >= (s.ref.toIntOrNull() ?: 8); "hear", "shadow" -> now.count { it.tag == s.kind } >= 3; else -> now.any { it.tag == s.kind } }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "top") { LifaCard(accent = p.ice) { Text(if (plan.all { done(it) }) "今天三站都走完了" else "今天的三站", style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(if (plan.all { done(it) }) "明天會換一條路。想多走就挑下面任何一種。" else "大約 $size 分鐘。順序可以自己換，沒走完也不會變成明天的。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp)); SegTabs(listOf(ChipOption("3", "3 分鐘"), ChipOption("10", "10 分鐘"), ChipOption("25", "25 分鐘")), "$size", { vm.save(meta.copy(data = meta.data + ("size" to it))) }, Modifier.padding(top = 12.dp)) } }
        plan.forEachIndexed { i, s -> item(key = "s$i") { val ok = done(s); val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.width(34.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(30.dp).clip(CircleShape).background(if (ok) p.leaf else p.surface2), contentAlignment = Alignment.Center) { if (ok) LifaIcon("check", "走過了", size = 16.dp, tint = Color.White) else Text("${i + 1}", fontFamily = Fredoka, style = MaterialTheme.typography.titleSmall, color = p.ink2) }; if (i < plan.size - 1) Box(Modifier.width(4.dp).height(62.dp).padding(top = 4.dp).clip(CircleShape).background(if (ok) p.leaf else p.surface2)) }
                Row(Modifier.weight(1f).padding(start = 10.dp).squish(src, 0.97f).clip(RoundedCornerShape(28.dp)).background(p.surface).clickable(src, null) { SoundFx.play(Cue.OPEN); go(s.kind, s.ref) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(50.dp).clip(RoundedCornerShape(18.dp)).background(p.mix(listOf(p.star, p.ice, p.sakura)[i % 3], 0.4f)), contentAlignment = Alignment.Center) { LifaIcon(s.icon, null, size = 30.dp) }; Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(listOf("複習", "輸入", "輸出").getOrElse(i) { "" } + "・約 ${s.mins} 分鐘", style = MaterialTheme.typography.labelMedium, color = p.ink3); Text(s.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(s.sub, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 2, overflow = TextOverflow.Ellipsis) }; LifaIcon("chev", null, size = 18.dp, tint = p.ink3) }
            } } }
        item(key = "test") { val old = vm.recs("en_test").sortedByDescending { it.at }; val last = old.firstOrNull(); ListRow("程度小測", subtitle = if (last == null) "一個月一次，25 題，看看單字、聽力、句型哪一塊比較有空間" else "上次是 ${last.at.take(10).replace("-", "/")}。" + if (last.at.take(7) == today.take(7)) "這個月做過了，也可以再做一次" else "這個月還沒做", icon = "star", onClick = { go("test", "") }) }
    }
}

/** 用今天的字寫一句 */
@Composable
internal fun UsePage(vm: LifaViewModel, word: String, onBack: () -> Unit) {
    val p = LifaTheme.colors; val learn = learningWords(vm).toList(); var w by rememberSaveable { mutableStateOf(word) }; var t by rememberDraft("enuse"); val own = EnglishPack.pack.words.firstOrNull { it.word == w }; val card = vm.rows("vocab") { it.vocabCardDao().observeAll() }.firstOrNull { it.word.equals(w, true) }; val fixes = remember(t) { if (t.length > 8) EnglishRoute.check(t) else emptyList() }; val used = w.isBlank() || EnglishPack.hole(t, w) != null; androidx.activity.compose.BackHandler { onBack() }
    ScreenList {
        item(key = "h") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回到今天", onBack, size = 46.dp); Text("寫一句", style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(start = 12.dp)) } }
        item(key = "w") { LifaCard(accent = p.star) { if (w.isBlank()) Text("今天過得怎麼樣？用英文寫一句就好。", style = MaterialTheme.typography.titleMedium, color = p.ink) else { Row(verticalAlignment = Alignment.CenterVertically) { Text(w, style = MaterialTheme.typography.headlineMedium, color = p.ink, modifier = Modifier.weight(1f)); SayButton(w) }; Text(card?.zh?.ifBlank { null } ?: own?.zh.orEmpty(), style = MaterialTheme.typography.bodyLarge, color = p.ink2); own?.pairs?.forEach { Text("・$it", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp)) } }; if (learn.size > 1) NookButton("換一個字", { w = learn.filter { it != w }.random(); SoundFx.play(Cue.PAGE) }, Modifier.padding(top = 10.dp), kind = ButtonKind.GHOST, icon = "refresh", small = true) } }
        item(key = "t") { LifaCard { TeaField(t, { t = it }, "Write one sentence…", Modifier.fillMaxWidth(), lines = 3); if (t.length > 8 && !used) Hint("還沒看到「$w」，變化形也可以。", Modifier.padding(top = 6.dp)); FixList(fixes); NookButton("收好這一句", { val s = t.trim(); vm.save(RecordEntity(TimeUtil.newId("ew"), "en_write", w.ifBlank { "今天的一句" }, s, at = TimeUtil.nowIso())); card?.let { c -> if (used && s !in c.examples) vm.save(c.copy(examples = (listOf(s) + c.examples).take(6))) }; t = ""; vm.exec { save(RecordEntity(TimeUtil.newId("ed"), "en_done", w, tag = "use", at = TimeUtil.nowIso())) }; vm.act("用「${w.ifBlank { "今天" }}」寫了一句", "feather") { practiceSkill("sk_lang", 12) }; onBack() }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "check", enabled = t.trim().length > 5); if (card != null) Hint("這一句會放到這張單字卡的背面。", Modifier.padding(top = 6.dp)) } }
    }
}

/** 規則找到的小地方 */
@Composable
internal fun FixList(l: List<Fix1>) { val p = LifaTheme.colors; if (l.isEmpty()) return; Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { l.take(8).forEach { f -> Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.mix(p.star, 0.24f)).padding(12.dp)) { Row { Text(f.found, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.weight(1f, false)); Text("　→　", style = MaterialTheme.typography.bodyMedium, color = p.ink3); Text(f.better, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f, false)) }; Text(f.why, style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 2.dp)) } }; Text("這是照規則找的，抓不到全部，也可能看錯。", style = MaterialTheme.typography.labelSmall, color = p.ink3) } }

/** 一個月一次的小測 */
@Composable
internal fun TestPage(vm: LifaViewModel, onBack: () -> Unit, go: (String, String) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val month = TimeUtil.today().let { it.year * 12 + it.monthValue }; val l = remember(month) { EnglishRoute.test(month, EnglishPack.pack) }; var at by rememberSaveable { mutableIntStateOf(-1) }; val got = rememberSaveable(saver = androidx.compose.runtime.saveable.listSaver({ it.toList() }, { it.toMutableStateList() })) { mutableStateListOf<Int>() }; val old = vm.recs("en_test").sortedBy { it.at }; androidx.activity.compose.BackHandler { onBack() }
    fun share(): Map<String, Float> = l.indices.groupBy { l[it].part }.mapValues { (_, v) -> v.count { i -> got.getOrNull(i) == l[i].right } / v.size.toFloat() }
    LaunchedEffect(at) { l.getOrNull(at)?.say?.takeIf { it.isNotBlank() }?.let { delay(350); Speak.say(ctx, it, 0.95f, Speak.uk) } }
    ScreenList {
        item(key = "h") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回到今天", { Speak.stop(); onBack() }, size = 46.dp); Text("程度小測", style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f).padding(start = 12.dp)); if (at in l.indices) Text("${at + 1}／${l.size}", fontFamily = Fredoka, style = MaterialTheme.typography.titleMedium, color = p.ink2) } }
        val x = l.getOrNull(at)
        if (at < 0) item(key = "go") { LifaCard(accent = p.star) { Text("25 題，大約 10 分鐘", style = MaterialTheme.typography.titleLarge, color = p.ink); Text("不知道就選「不確定」，猜的話會看不出哪裡需要練。中途離開沒關係。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 6.dp)); NookButton("開始", { got.clear(); at = 0; SoundFx.play(Cue.OPEN) }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, big = true) } }
        else if (x != null) item(key = "q$at") { LifaCard { TagChip(when (x.part) { "字" -> "單字"; "聽" -> "聽力"; else -> "句型" }, accent = p.ice); Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Text(x.ask, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f)); if (x.say.isNotBlank()) IconCircleButton("sound", "再聽一次", { Speak.say(ctx, x.say, 0.95f, Speak.uk) }, size = 54.dp, background = p.mix(p.ice, 0.4f)) else if (x.part == "字") SayButton(x.ask) }
            (x.picks + "不確定").forEachIndexed { k, s -> Text(s, style = MaterialTheme.typography.bodyLarge, color = if (k == x.picks.size) p.ink3 else p.ink, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(p.surface2).clickable { SoundFx.play(Cue.PICK); Haptics.tick(ctx); got += k
                if (at == l.size - 1) { Speak.stop(); val r = share(); vm.save(RecordEntity("et_$month", "en_test", "程度小測", at = TimeUtil.nowIso(), num = (r["字"] ?: 0f).toDouble(), num2 = (r["句型"] ?: 0f).toDouble(), data = r.mapValues { "%.2f".format(java.util.Locale.US, it.value) })); vm.act("做完這個月的小測", "star") { practiceSkill("sk_lang", 40) }; SoundFx.play(Cue.ACHIEVE) }; at++ }.padding(15.dp)) } } }
        else { val r = share(); val (kind, say) = EnglishRoute.advice(r); val before = old.lastOrNull { it.id != "et_$month" }
            item(key = "end") { LifaCard(accent = p.leaf) { Text("看看哪一塊比較有空間", style = MaterialTheme.typography.titleLarge, color = p.ink); listOf("字" to "單字", "聽" to "聽力", "句型" to "句型").forEach { (k, n) -> val v = r[k] ?: 0f; Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Text(n, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.width(52.dp)); Column(Modifier.weight(1f)) { LifaProgressBar(v, color = p.leaf, height = 12.dp); before?.d(k)?.toFloatOrNull()?.let { b -> Text(if (v > b + 0.05f) "比上次穩" else if (v < b - 0.05f) "這次比較難" else "跟上次差不多", style = MaterialTheme.typography.labelSmall, color = p.ink3) } } } }; Text(say, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 14.dp)); if (kind.isNotBlank()) NookButton("去練這一塊", { go(kind, "") }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF) } }
            val miss = l.indices.filter { got.getOrNull(it) != l[it].right }; if (miss.isNotEmpty()) item(key = "m") { SectionHeader("可以再看一眼的") }
            miss.forEach { i -> val q = l[i]; item(key = "m$i") { LifaCard { Text(if (q.say.isNotBlank()) "聽到的是" else q.ask, style = MaterialTheme.typography.titleMedium, color = p.ink); Row(verticalAlignment = Alignment.CenterVertically) { Text(q.picks[q.right], style = MaterialTheme.typography.bodyLarge, color = p.inkOf(p.leaf), modifier = Modifier.weight(1f)); if (q.part != "句型") SayButton(if (q.say.isNotBlank()) q.say else q.ask, 38.dp) } } } } }
    }
}
