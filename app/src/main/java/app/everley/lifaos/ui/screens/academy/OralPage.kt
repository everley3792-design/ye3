// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/OralPage.kt
package app.everley.lifaos.ui.screens.academy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Lang
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 口頭發表與口試：抽題、準備、說三分鐘、照評分表自己打勾。可以錄音，也可以只寫重點。 */
@Composable
internal fun OralPage(vm: LifaViewModel, course: String, onBack: () -> Unit) {
    val c = Academy.course(course); if (c == null) { LaunchedEffect(course) { onBack() }; return }
    val p = LifaTheme.colors; val d = TimeUtil.today(); val term = Campus.school(d); val key = "or_${c.id}_${term.from}"; val old = vm.recs("ac_oral").firstOrNull { it.id == key }; val host = School.teacher(c.id); val color = hexColor(c.color)
    val en = c.id in setOf("eng11", "compmyth", "wonder", "cwrite", "filmst") || Lang.campus
    // 題目從這學期的課來，抽三題選一題
    val done = Ac.done(vm.recs(Ac.LESSON)); val asks = remember(c.id, term.from) { val l = c.lessons.map { x -> if (en) "Explain “${x.en}” to someone who has never taken this class. Give one example." else "把「${x.zh}」講給沒修過這門課的人聽，舉一個例子。" }; l.shuffled(kotlin.random.Random(key.hashCode())).take(3) }
    var pick by rememberSaveable(key) { mutableStateOf(old?.title.orEmpty()) }; var note by rememberDraft("oral:$key", old?.body.orEmpty()); var voice by rememberSaveable(key) { mutableStateOf(old?.d("voice").orEmpty()) }; var sec by rememberSaveable(key) { mutableIntStateOf(old?.d("sec")?.toIntOrNull() ?: 0) }; var tick by rememberSaveable(key) { mutableStateOf(old?.d("tick").orEmpty()) }
    val rub = listOf("開頭十秒內說出主張" to "States the claim within ten seconds", "有一個具體的例子或畫面" to "Gives one concrete example", "用自己的話，不是唸稿" to "Speaks in own words, not reading", "有停頓，聽得出段落" to "Pauses; the structure can be heard", "最後一句收得回來" to "The last line returns to the claim")
    val ticks = tick.split(',').filter { it.isNotBlank() }.toSet()
    ScreenList {
        item(key = "h") { BackHead(cz("口頭發表・${c.zh}", "Oral · ${c.en}"), onBack) }
        if (host != null) item(key = "t") { PersonRow(host, cz("坐在第一排聽", "Listening from the front row")) }
        if (pick.isBlank()) { item(key = "s") { SectionHeader(cz("抽到三題，選一題", "Three cards; choose one")) }
            asks.forEachIndexed { i, q -> item(key = "a$i") { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.mix(color, 0.2f)).clickable(role = Role.Button) { SoundFx.play(Cue.TURN); pick = q }.padding(18.dp), verticalAlignment = Alignment.CenterVertically) { Text(listOf("I", "II", "III")[i], style = MaterialTheme.typography.headlineSmall, color = p.inkOf(color)); Text(q, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f).padding(start = 14.dp)) } } }
            item(key = "own") { NookButton(cz("講這學期自己的作品", "Present my own project"), { pick = cz("介紹這學期自己做的一件作品：它想做到什麼、改過哪一次、現在還差什麼。", "Present one piece you made this term: what it wanted, what changed, what's missing.") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "palette") }
            if (done.none { it.startsWith(c.id) }) item(key = "early") { Hint(cz("還沒上過這門課也可以先看題目，之後再回來講。", "You can look now and speak later."), Modifier.padding(horizontal = 8.dp)) }
        } else {
            item(key = "q") { LifaCard(accent = color) { Text(pick, style = MaterialTheme.typography.titleLarge, color = p.ink); NookButton(cz("換一題", "Another card"), { pick = "" }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, small = true, icon = "refresh") } }
            item(key = "n") { LifaCard { Text(cz("先準備兩分鐘", "Two minutes to prepare"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cz("只寫三個關鍵詞：主張、例子、最後一句。", "Three keywords only: claim, example, last line.")); app.everley.lifaos.ui.screens.tea.TeaField(note, { note = it }, cz("三個關鍵詞", "Three keywords"), Modifier.fillMaxWidth().padding(top = 10.dp), lines = 3, background = p.surface2) } }
            item(key = "r") { LifaCard { Text(cz("說兩到三分鐘", "Speak for two to three minutes"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cz("錄音只留在手機裡。不想錄也可以，對著窗戶說一遍就算。", "Recordings stay on your phone. Or just tell it to the window; that counts.")); Spacer(Modifier.height(10.dp)); RecordRow(voice, sec) { v, s -> voice = v; sec = s } } }
            item(key = "u") { LifaCard { Text(cz("照評分表看自己", "Mark yourself"), style = MaterialTheme.typography.titleMedium, color = p.ink); rub.forEachIndexed { i, (z, e) -> val on = "$i" in ticks; Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(if (on) p.mix(p.leaf, 0.28f) else p.surface2).clickable(role = Role.Checkbox) { SoundFx.play(if (on) Cue.UNCHECK else Cue.CHECK); tick = (if (on) ticks - "$i" else ticks + "$i").joinToString(",") }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (on) "check" else "plus", null, size = 20.dp, tint = p.ink2); Text(cz(z, e), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } } } }
            item(key = "go") { NookButton(if (old == null) cz("發表完了", "Finished") else cz("更新這次發表", "Update"), { val v = 0.7 + 0.3 * ticks.size / rub.size; val first = old == null; vm.exec { val now = TimeUtil.nowIso(); save(RecordEntity(key, "ac_oral", pick, note.trim(), refId = c.id, tag = "oral", num = v, at = now, updatedAt = now, data = mapOf("voice" to voice, "sec" to "$sec", "tick" to tick)))
                save(RecordEntity("ex_$key", Ac.EXAM, c.zh + "・口頭發表", refId = c.id, tag = "oral", num = v, at = now, updatedAt = now, data = mapOf("part" to "oral"))) }; SoundFx.play(Cue.STAMP); if (first) vm.act(cz("口頭發表", "Oral presentation"), "mic") { practiceSkill("sk_social", 24) }; onBack() }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, big = true, icon = "check", enabled = ticks.isNotEmpty() || voice.isNotBlank()) }
        }
    }
}

/** 註冊組：退選、停修、申請晚一點再完成。每一個都能反悔，也不用寫理由。 */
@Composable
internal fun Registrar(vm: LifaViewModel, me: RecordEntity, c: Academy.Course) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val term = Campus.school(d); val out = me.d("wd_${c.id}") == "1"; val inc = me.d("inc_${c.id}"); val wk = Campus.week(d); val early = !term.en.startsWith("Spring") && d < term.from || wk <= 2; var open by rememberSaveable(c.id) { mutableStateOf(false) }
    fun put(vararg kv: Pair<String, String>) = vm.exec { val r = database.recordDao().getById(Ac.ME) ?: me; save(r.with(*kv)); Ac.sync(r) }
    LifaCard(accent = if (out || inc.isNotBlank()) p.ice else null) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }, verticalAlignment = Alignment.CenterVertically) { LifaIcon("folder", null, size = 30.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(cz("註冊組", "Registrar"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(when { out -> cz("這一科停修了，不算進成績", "Withdrawn; not in your GPA"); inc.isNotBlank() -> cz("可以慢慢補到 ${inc.drop(5).replace("-", "/")}", "Incomplete until ${inc.drop(5).replace("-", "/")}"); else -> cz("退選、停修、晚一點完成", "Drop, withdraw, incomplete") }) }; LifaIcon(if (open) "down" else "chev", null, size = 16.dp, tint = p.ink3) }
        if (open || out || inc.isNotBlank()) Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (out) NookButton(cz("回來修這一科", "Rejoin this course"), { put("wd_${c.id}" to ""); LifaMessenger.banner(cz("位子還在，下一節見", "Your seat is still here"), c.zh, "school") }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF)
            else {
                Hint(if (early) cz("前兩週退選不會留下紀錄。", "Dropping in the first two weeks leaves no record.") else cz("現在停修會記成 W，不算進平均，也不影響其他科。", "A withdrawal now shows as W. It doesn't touch your average."))
                NookButton(if (early) cz("退選這一科", "Drop this course") else cz("停修這一科", "Withdraw"), { put("wd_${c.id}" to "1", "wdAt_${c.id}" to if (early) "" else "$d"); LifaMessenger.banner(cz("課表空出來了，隨時可以回來", "Those periods are free now"), c.zh, "leaf") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT)
                if (inc.isBlank()) NookButton(cz("申請晚六週完成（I）", "Ask for an Incomplete (six weeks)"), { put("inc_${c.id}" to "${term.to.plusWeeks(6)}"); LifaMessenger.banner(cz("導師簽好了，六週內補完就好", "Signed. You have six more weeks"), c.zh, "calendar") }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST)
                else NookButton(cz("不用延了", "Cancel the Incomplete"), { put("inc_${c.id}" to "") }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST)
            }
        }
    }
}
