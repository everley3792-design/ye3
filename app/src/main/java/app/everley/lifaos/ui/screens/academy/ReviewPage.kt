// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/ReviewPage.kt
package app.everley.lifaos.ui.screens.academy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.growth.SayButton
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 一輪裡的一張：錯過的題目、上過的課、自己問的題目、單字 */
private class Turn(val kind: String, val tag: String, val ask: Academy.Ask? = null, val lesson: String = "", val own: RecordEntity? = null, val card: CardNow? = null)

/** 今天的複習：該回來的東西全部排成一輪，不用跑四個地方。 */
@Composable
internal fun ReviewPage(vm: LifaViewModel, onBack: () -> Unit, onPage: (String) -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val miss = vm.recs(Miss.KIND); val own = vm.recs(Desk.ASK); val les = vm.recs(Ac.LESSON); val brain by Brain.now.collectAsStateWithLifecycle()
    val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }; val fs = vm.recs("fsrs"); val meta = vm.recs("meta")
    val dm = Miss.due(miss, d); val dr = Rev.due(les, d); val da = Desk.due(own, d); val key = TimeUtil.todayKey()
    val words = remember(cards, fs, meta) { val t0 = Today1.load(meta.firstOrNull { it.id == "srs" }?.data ?: emptyMap(), key); val pool = drillCards(cards, fs.associateBy { it.id }).filter { it.slot.way == Way.READ }; val l = ArrayList<CardNow>(); var x = t0
        repeat(8) { Drill.next(pool.filter { c -> l.none { it.slot == c.slot } }, x, key, 0, brain.newWords, brain.reviews, 0).card?.let { n -> l += n; x = Drill.done(x, n, false, 0) } }; l }
    var run by remember { mutableStateOf<List<Turn>?>(null) }; var at by remember { mutableIntStateOf(0) }; var got by remember { mutableIntStateOf(-1) }; var see by remember { mutableStateOf(false) }; var good by remember { mutableIntStateOf(0) }; var over by remember { mutableStateOf(false) }
    val total = minOf(6, dm.size) + minOf(4, dr.size) + minOf(5, da.size) + words.size
    fun start(short: Boolean) { val r = kotlin.random.Random(d.toEpochDay())
        val a = dm.take(if (short) 3 else 6).mapNotNull { m -> Miss.ask(m)?.let { Turn("miss", m.tag, it, m.refId) } }; val b = dr.take(if (short) 1 else 4).mapNotNull { l -> Academy.lesson(l.refId)?.let { x -> x.all.randomOrNull(r)?.let { Turn("les", x.course, it, x.id) } } }
        val c = da.take(if (short) 2 else 5).map { Turn("own", "", own = it) }; val w = words.take(if (short) 4 else 8).map { Turn("word", "", card = it) }
        // 四種交錯著來，同一種不會連著三張
        val q = listOf(a, w, b, c).map { ArrayDeque(it) }; val out = ArrayList<Turn>(); while (q.any { it.isNotEmpty() }) q.forEach { x -> x.removeFirstOrNull()?.let { out += it } }
        run = out; at = 0; got = -1; see = false; good = 0; over = false; SoundFx.play(Cue.OPEN) }
    fun next() { got = -1; see = false; at++; if (at >= (run?.size ?: 0)) { over = true; val ids = run.orEmpty().filter { it.kind == "les" }.map { it.lesson }; val n = good; run = null; vm.act(cz("今天的複習", "Today's review"), "cards") { if (ids.isNotEmpty()) reviewed(ids); practiceSkill("sk_write", 6 + n, "複習：$n 題", if (ids.isEmpty()) "review" else "") } } }
    ScreenList {
        item(key = "h") { BackHead(cz("今天的複習", "Today's review"), onBack) }
        val t = run?.getOrNull(at)
        if (t != null) {
            item(key = "bar") { LifaProgressBar(at / run!!.size.toFloat(), color = p.star) }
            item(key = "q$at") { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (t.kind) { "miss" -> TagChip(cz("錯過的・${Campus.name(t.tag).first}", "Missed · ${Campus.name(t.tag).second}"), icon = Campus.icon(t.tag), accent = hexColor(Campus.color(t.tag))); "les" -> TagChip(cz("上過的・${Campus.name(t.tag).first}", "Learned · ${Campus.name(t.tag).second}"), icon = Campus.icon(t.tag), accent = hexColor(Campus.color(t.tag))); "own" -> TagChip(cz("你自己問的", "Your question"), icon = "bulb", accent = p.ice); else -> TagChip(cz("單字", "Word"), icon = "feather", accent = p.mint) }
                if (t.ask != null) { val seed = d.dayOfYear + at; AskCard(t.ask, seed, got) { k -> if (got < 0) { got = k; val ok = Academy.mixed(t.ask, seed)[k].second; if (ok) good++; SoundFx.play(if (ok) Cue.CHECK else Cue.TURN); vm.exec { answered(t.lesson, t.ask, ok) } } } }
                t.own?.let { q -> LifaCard { Hint(q.d("from")); Text(q.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(vertical = 12.dp)); if (see) Text(q.body.ifBlank { cz("你沒有寫答案，照自己的理解判斷就好。", "No answer was written; judge by your own sense.") }, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface2).padding(14.dp)) } }
                t.card?.let { c -> LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { Text(c.word, style = MaterialTheme.typography.displaySmall, color = p.ink, modifier = Modifier.weight(1f).padding(vertical = 10.dp)); SayButton(c.word) }; if (see) Text(c.zh, style = MaterialTheme.typography.titleLarge, color = p.ink2) } }
            } }
            item(key = "go") {
                if (t.ask != null) NookButton(if (at < run!!.size - 1) cz("下一張", "Next") else cz("複習完了", "Finish"), { next() }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, big = true, icon = "chev", enabled = got >= 0)
                else if (!see) NookButton(cz("想好了，翻開", "Show the answer"), { see = true; SoundFx.play(Cue.PAGE) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, big = true)
                else { fun mark(ok: Boolean) { if (ok) good++; SoundFx.play(if (ok) Cue.CHECK else Cue.PAGE); t.own?.let { q -> vm.exec { askGrade(q, ok) } }; t.card?.let { c -> vm.exec { gradeSlot(c.slot, c.fresh, if (ok) Fsrs.Grade.GOOD else Fsrs.Grade.AGAIN, setOf(Way.READ)) } }; next() }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { NookButton(cz("還不熟", "Not yet"), { mark(false) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh", big = true); NookButton(cz("記得", "Got it"), { mark(true) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", big = true) } }
            }
            item(key = "stop") { NookButton(cz("先到這裡", "Stop here"), { run = null; over = true }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, small = true) }
        } else {
            item(key = "sum") { LifaCard(accent = p.star) {
                Text(if (over) cz("這一輪記得 $good 張", "$good remembered this round") else if (total == 0) cz("今天沒有要回來的", "Nothing due today") else cz("今天有 $total 張回來找你", "$total are back today"), style = MaterialTheme.typography.titleLarge, color = p.ink)
                Hint(cz("錯過的題目、上過的課、自己問的、單字，排成一輪。沒做完的明天會再來，不會愈積愈多。", "Missed questions, past lessons, your own questions and words in one round. What's left returns tomorrow and never piles up."), Modifier.padding(top = 4.dp))
                if (total > 0) Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { NookButton(cz("短一點", "Short round"), { start(true) }, Modifier.weight(1f), kind = ButtonKind.SOFT); NookButton(cz("開始", "Start"), { start(false) }, Modifier.weight(1.3f), kind = ButtonKind.LEAF, icon = "play") } } }
            item(key = "r1") { ListRow(cz("錯題本", "Mistakes"), subtitle = cz("今天 ${dm.size} 題", "${dm.size} today"), icon = "cards", onClick = { onPage("miss") }) }
            item(key = "r2") { ListRow(cz("上過的課", "Past lessons"), subtitle = cz("今天 ${dr.size} 課", "${dr.size} today"), icon = "refresh", onClick = { onPage("test-rev") }) }
            item(key = "r3") { ListRow(cz("我的題目", "My questions"), subtitle = cz("今天 ${da.size} 題", "${da.size} today"), icon = "bulb", onClick = { onPage("mine") }) }
            item(key = "r4") { ListRow(cz("單字卡", "Word cards"), subtitle = cz("這一輪 ${words.size} 張", "${words.size} in this round"), icon = "feather", onClick = { onPage("app:vocab") }) }
        }
    }
}
