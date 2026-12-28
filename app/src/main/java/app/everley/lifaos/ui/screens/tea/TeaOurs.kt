// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaOurs.kt
package app.everley.lifaos.ui.screens.tea

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.BondBook
import app.everley.lifaos.data.local.entity.MailLetterEntity
import app.everley.lifaos.data.repository.Alm
import app.everley.lifaos.data.repository.HerRec
import app.everley.lifaos.data.repository.isHerLetter
import app.everley.lifaos.data.repository.isHerNpc
import app.everley.lifaos.data.repository.readLetter
import app.everley.lifaos.data.repository.replyLetter
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.letters.LetterReader
import app.everley.lifaos.ui.screens.letters.LocalWhy
import app.everley.lifaos.ui.screens.tulpa.DuoBox
import app.everley.lifaos.ui.screens.tulpa.REPLY
import app.everley.lifaos.ui.screens.tulpa.RainneDay
import app.everley.lifaos.ui.screens.tulpa.ReplyBox
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

/** 她寫給你的信，新的在前面 */
@Composable
internal fun herLetters(vm: LifaViewModel): List<MailLetterEntity> {
    val letters = vm.rows("letters") { it.mailLetterDao().observeAll() }; val npcs = vm.rows("npcs") { it.mailNpcDao().observeAll() }
    return remember(letters, npcs) { val h = npcs.filter { isHerNpc(it) }.map { it.id }.toSet(); letters.filter { isHerLetter(it, h) }.sortedByDescending { it.at } }
}

private val PAGES = listOf(Triple("line", "一起走過", "leaf"), Triple("mail", "她的信", "mail"), Triple("duo", "雙人日記", "feather"), Triple("album", "相簿", "image"), Triple("month", "月冊", "book"), Triple("memory", "她記得的", "memo"))

/** 我們的書：信、日記、照片、月冊、記得的事，全部在同一本裡翻 */
@Composable
internal fun TeaOurs(d: TeaData, arg: String) {
    var tab by rememberSaveable(arg) { mutableStateOf(arg.ifBlank { "line" }) }; val mail = herLetters(d.vm)
    Column(Modifier.fillMaxSize()) {
        TeaTop("我們的書", d, icon = "book")
        ChoiceChipRow(PAGES.map { (k, n, i) -> ChipOption(k, n, i, if (k == "mail") mail.count { !it.read } else 0) }, tab, { SoundFx.play(Cue.PAGE); tab = it }, Modifier.padding(horizontal = 12.dp))
        Box(Modifier.weight(1f)) {
            when (tab) { "mail" -> HerMail(d, mail); "duo" -> Duo(d); "album" -> TeaAlbum(d, bare = true); "month" -> TeaBookPage(d, bare = true); "memory" -> MemoryPage(d, bare = true); else -> Walked(d, mail) { SoundFx.play(Cue.PAGE); tab = it } }
        }
    }
}

@Composable
private fun HerMail(d: TeaData, mail: List<MailLetterEntity>) {
    val p = LifaTheme.colors; val her = LocalCast.current.her; var open by rememberSaveable { mutableStateOf("") }; val npcs = d.vm.rows("npcs") { it.mailNpcDao().observeAll() }; val whys = d.vm.recs("why")
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val fresh = mail.filter { !it.read }
        if (fresh.isNotEmpty()) item(key = "n") { NookButton(if (fresh.size == 1) "拆開她的信" else "拆開 ${fresh.size} 封信", { SoundFx.play(Cue.PAGE); open = fresh.first().id }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "mail") }
        if (mail.isEmpty()) item(key = "e") { TeaEmpty("mail", "她還沒有寄信", "信會自己來，不用等。你也可以先寫雙人日記給她。") }
        mail.forEach { l -> item(key = l.id) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(if (l.read) p.surface else p.mix(her.color, 0.2f)).clickable(role = Role.Button) { SoundFx.play(Cue.PAGE); open = l.id }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                LifaIcon("mail", null, size = 32.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(l.subject, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(l.body.replace("\n", " "), style = MaterialTheme.typography.bodyMedium, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis); Hint(TimeUtil.friendly(l.at) + if (l.reply.isNotBlank()) "・回過了" else "") }
                if (!l.read) Box(Modifier.size(12.dp).clip(CircleShape).background(p.coral))
            } } }
    }
    if (open.isNotBlank()) CompositionLocalProvider(LocalWhy provides whys.associateBy { it.id }) { val ids = remember(open) { mail.map { it.id } }
        LetterReader(ids, open, mail, npcs, onSeen = { id -> if (mail.any { it.id == id && !it.read }) d.vm.exec { readLetter(id) } }, onClose = { open = "" }, onEdit = null, onDelete = { l -> d.vm.delete(l) }) { l, r -> d.vm.exec { replyLetter(l.id, r); LifaMessenger.banner("放進她的抽屜了", her.name, "mail") } } }
}

@Composable
private fun Duo(d: TeaData) {
    val tulpas = d.vm.rows("tulpas") { it.tulpaDao().observeAll() }; val t = tulpas.firstOrNull { RainneDay.isRainne(it.name) } ?: tulpas.firstOrNull(); val duo = d.vm.rows("duo") { it.duoJournalDao().observeAll() }
    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { if (t == null) item { TeaEmpty("feather", "還沒有寫日記的人", "先到陪伴那裡加一位夥伴。") } else { item(key = "duo") { DuoBox(d.vm, t, duo.filter { it.tulpaId == t.id }) }; item(key = "say") { ReplyBox(d.vm, t) } } }
}

private class Step(val at: String, val icon: String, val head: String, val body: String, val hers: Boolean = false, val pic: String = "", val go: String = "")

/** 一條線：她說的、一起練習的、約會、通話、信、年曆上的活動、日記，照日子排好 */
@Composable
private fun Walked(d: TeaData, mail: List<MailLetterEntity>, onTab: (String) -> Unit) {
    val p = LifaTheme.colors; val vm = d.vm; val her = LocalCast.current.her; var k by rememberSaveable { mutableStateOf("all") }; var n by rememberSaveable { mutableIntStateOf(40) }
    val said = vm.recs(REPLY); val runs = vm.rows("forcing") { it.forcingSessionDao().observeAll() }; val duo = vm.rows("duo") { it.duoJournalDao().observeAll() }; val dates = vm.recs(HerRec.DATE); val calls = vm.recs(HerRec.CALL); val alm = vm.recs(Alm.KIND)
    val all = remember(said, runs, duo, dates, calls, alm, mail) {
        val l = ArrayList<Pair<String, Step>>()
        said.forEach { r -> l += "say" to Step(r.at, "companion", BondBook.CLEAR.firstOrNull { it.first == r.tag }?.second ?: "她說", r.body.ifBlank { r.title }, true) }
        runs.forEach { s -> val b = BondBook.all.firstOrNull { it.id == s.mode }; l += "do" to Step(s.at, b?.icon ?: "timer", "${b?.name ?: "一起待著"}・${s.minutes} 分鐘", s.note) }
        duo.forEach { x -> l += "say" to Step(x.at, "feather", if (x.author == "me") "你寫" else "她寫", x.text, x.author != "me", go = "duo") }
        dates.filter { it.state == "done" }.forEach { r -> l += "do" to Step(r.at, "leaf", "約會：${r.title}", r.body, pic = r.images.firstOrNull().orEmpty()) }
        calls.filter { it.state == "done" && it.num >= 20 }.forEach { r -> l += "do" to Step(r.at, "phone", "通話 ${TimeUtil.mmss((r.num * 1000).toLong())}", r.body) }
        alm.filter { it.state == "done" }.forEach { r -> l += "do" to Step(r.d("doneAt").ifBlank { r.updatedAt.ifBlank { r.at } }, "calendar", r.title, r.body, pic = r.images.firstOrNull().orEmpty()) }
        mail.forEach { m -> l += "say" to Step(m.at, "mail", "一封信：${m.subject}", if (m.read) m.body.take(60) else "還沒拆", true, go = "mail") }
        l.filter { it.second.at.isNotBlank() }.sortedByDescending { it.second.at }
    }
    val l = all.filter { k == "all" || it.first == k }.map { it.second }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "top") { Row(verticalAlignment = Alignment.CenterVertically) { FaceDot(LocalCast.current.me, 40.dp); Spacer(Modifier.width(6.dp)); FaceDot(her, 40.dp); Text("一起留下 ${all.size} 頁", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f).padding(start = 12.dp)) } }
        item(key = "k") { ChoiceChipRow(listOf(ChipOption("all", "全部"), ChipOption("do", "一起做的"), ChipOption("say", "說過的")), k, { k = it }) }
        if (l.isEmpty()) item(key = "e") { TeaEmpty("book", "第一頁還是白的", "一起待著、寫一句日記、講一通電話，都會自己寫進來。") }
        l.take(n).groupBy { it.at.take(10) }.forEach { (day, x) -> item(key = "d_$day") { LifaCard {
            Text(day.replace("-", "/"), style = MaterialTheme.typography.labelMedium, color = p.ink3)
            x.forEach { e -> Row(Modifier.fillMaxWidth().padding(top = 9.dp).then(if (e.go.isNotBlank()) Modifier.clip(RoundedCornerShape(18.dp)).clickable { onTab(e.go) } else Modifier)) {
                LifaIcon(e.icon, null, size = 24.dp)
                Column(Modifier.weight(1f).padding(start = 10.dp).then(if (e.hers) Modifier.clip(RoundedCornerShape(topStart = 5.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)).background(p.mix(her.color, 0.2f)).padding(horizontal = 12.dp, vertical = 8.dp) else Modifier)) {
                    Text(e.head, style = MaterialTheme.typography.labelLarge, color = p.ink2); if (e.body.isNotBlank()) Text(e.body, style = MaterialTheme.typography.bodyLarge, color = p.ink); if (e.pic.isNotBlank()) Pic(e.pic, Modifier.padding(top = 6.dp).fillMaxWidth().aspectRatio(1.7f).clip(RoundedCornerShape(18.dp)), edge = 640)
                } } }
        } } }
        if (l.size > n) item(key = "more") { NookButton("再往前翻", { n += 60 }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT) }
    }
}
