// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/SchoolKeep.kt
package app.everley.lifaos.ui.screens.academy

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch

private val KEEP_INK = Color(0xFF4A3A2C); private val KEEP_SOFT = Color(0xFF7D6B58); private val KEEP_GREEN = Color(0xFF6FAE9C); private val KEEP_PAPER = Color(0xFFFFFDF4)

/** 同學簽名的那幾句。學期末才會簽上去。 */
private val SIGNS = listOf(
    Triple("juno", "你反駁我的那一次，是我這學期最好的一場。明年再來。", "The time you argued back was my best debate all term. Again next year."),
    Triple("milo", "溫室裡那盆活下來了。我跟它說是你救的。", "The one in the greenhouse made it. I told it you were the reason."),
    Triple("priya", "你問的問題比我的答案好。留給你一頁空白，寫下一題。", "Your questions were better than my answers. I left you a blank page for the next one."),
    Triple("emil", "我拍了三十六張，只有一張對到焦。你在裡面。", "Thirty-six shots, one in focus. You're in it."),
    Triple("noor", "表格上你那一格我塗了綠色。不解釋。", "I coloured your cell green in the spreadsheet. No explanation."),
    Triple("theo", "忘詞那天謝謝你在台下看著我。我假裝那是停頓。", "Thanks for looking up at me the day I forgot my line. I pretended it was a pause."),
    Triple("ivy", "我替你抽了一張，沒有看。放在這一頁後面。", "I drew a card for you and didn't look. It's behind this page."),
    Triple("kai", "你這學期的分數：不計分。這是最難的模式。", "Your score this term: unscored. That's the hardest mode."),
    Triple("rosalind", "你的退稿信我寫了三次，最後改成錄取通知。", "I wrote your rejection letter three times and it kept turning into an acceptance."),
    Triple("benji", "外套上那根毛是你家兔子的吧？我留著了。", "That hair on my coat is from your rabbit, isn't it? I kept it."),
    Triple("lucia", "本學期投資報酬率最高的事：坐你旁邊。", "Best return this term: sitting next to you."),
    Triple("arthur", "這句不會登在校刊上：很高興認識你。", "Off the record: I'm glad I met you."),
)

/** 學生證和年鑑。 */
@Composable
internal fun KeepPage(vm: LifaViewModel, me: RecordEntity, onBack: () -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val term = Campus.school(d); val ctx = LocalContext.current; val co = rememberCoroutineScope(); val snap = rememberSnapper(); var back by rememberSaveable { mutableStateOf(false) }
    val less = vm.recs(Ac.LESSON).filter { it.state == "done" && TimeUtil.dateOf(it.at)?.let { x -> x in term.from..term.to } == true }; val att = vm.recs(Ac.ATTEND).count { it.state == "done" && TimeUtil.dateOf(it.at)?.let { x -> x in term.from..term.to } == true }
    val work = vm.recs(Ac.WORK).filter { TimeUtil.dateOf(it.at)?.let { x -> x in term.from..term.to } == true }; val arts = vm.recs(Rec.ARTWORK).filter { it.images.isNotEmpty() && TimeUtil.dateOf(it.at)?.let { x -> x in term.from..term.to } == true }.sortedByDescending { it.fav }
    val pick = rememberPhotoPick { ref -> vm.save(me.with("face" to ref)) }
    val ready = d >= term.to.minusDays(13)
    val moves = LifaTheme.motion.enabled
    val turn by animateFloatAsState(if (back) 180f else 0f, spring(dampingRatio = 0.72f, stiffness = 220f), label = "card")
    ScreenList {
        item(key = "h") { BackHead(cz("學生證與年鑑", "Student ID & yearbook"), onBack) }
        item(key = "card") {
            Box(Modifier.fillMaxWidth().aspectRatio(1.586f).graphicsLayer { rotationY = if (moves) turn else if (back) 180f else 0f; cameraDistance = 14f * density }.clickable(role = Role.Button, onClickLabel = if (back) "翻回正面" else "翻到背面") { back = !back; SoundFx.play(Cue.TURN) }) {
                if (if (moves) turn <= 90f else !back) CardFront(me, Modifier.fillMaxSize().snap(snap)) else CardBack(me, Modifier.fillMaxSize().graphicsLayer { rotationY = 180f })
            }
        }
        item(key = "acts") { Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            NookButton(cz("換照片", "Photo"), { pick() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image")
            NookButton(cz("存成圖片", "Save"), { back = false; co.launch { kotlinx.coroutines.delay(500); snap.bitmap()?.let { b -> ShareOut.send(ctx, ShareOut.png(ctx, b, "student_id"), "image/png", "學生證") } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "copy")
        } }
        item(key = "yh") { SectionHeader(cz("年鑑", "Yearbook")) }
        item(key = "cover") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Brush.verticalGradient(listOf(KEEP_GREEN, Color(0xFF4E8A7A)))).padding(vertical = 30.dp, horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                LifaIcon("school", null, size = 64.dp); Text(cz(term.zh, term.en), style = MaterialTheme.typography.headlineSmall, color = KEEP_PAPER, modifier = Modifier.padding(top = 12.dp)); Text(me.title.ifBlank { "Everley" }, fontFamily = Fredoka, style = MaterialTheme.typography.titleLarge, color = KEEP_PAPER)
                Text(cz("上了 $att 堂課，讀完 ${less.size} 課，交了 ${work.size} 份作業", "$att classes, ${less.size} lessons, ${work.size} assignments"), style = MaterialTheme.typography.bodyLarge, color = KEEP_PAPER, modifier = Modifier.padding(top = 10.dp))
            }
        }
        if (arts.isNotEmpty()) item(key = "arts") { LifaCard { Text(cz("這學期的作品", "Made this term"), style = MaterialTheme.typography.titleMedium, color = p.ink); Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { arts.take(3).forEach { a -> Pic(a.images.first(), Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(18.dp))) } } } }
        if (!ready) item(key = "wait") { LifaCard(accent = p.star) { Text(cz("簽名頁還是空的", "The signature pages are still blank"), style = MaterialTheme.typography.titleMedium, color = p.ink); Text(cz("學期最後兩週，年鑑會傳下去給大家簽。${term.to.minusDays(13).let { "${it.monthValue}/${it.dayOfMonth}" }} 開始收得到。", "In the last two weeks everyone passes it round. Signatures start on ${term.to.minusDays(13).let { "${it.dayOfMonth}/${it.monthValue}" }}."), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 4.dp)) } }
        else {
            item(key = "her") { Sign("霖蘅", "Rainne", "#F2A3BE", cz("你走進來的那一天，我就把旁邊的位子留好了。下一頁也留給你。", "I saved the seat beside me the day you walked in. The next page is yours too.")) }
            SIGNS.forEach { (id, z, e) -> School.mates.firstOrNull { it.id == id }?.let { m -> item(key = "s$id") { Sign(m.short, m.en, m.color, cz(z, e)) } } }
        }
        item(key = "mine") { var t by rememberDraft("yb_${term.from}", me.d("yb_${term.from}")); LifaCard { Text(cz("我自己寫一句", "A line of my own"), style = MaterialTheme.typography.titleMedium, color = p.ink); app.everley.lifaos.ui.screens.tea.TeaField(t, { t = it }, cz("這學期的我……", "This term, I…"), Modifier.fillMaxWidth().padding(top = 8.dp), lines = 2, background = p.surface2); NookButton(cz("簽名", "Sign"), { vm.save(me.with("yb_${term.from}" to t.trim()), cz("簽好了", "Signed")) }, Modifier.padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "feather") } }
    }
}

@Composable
private fun CardFront(me: RecordEntity, modifier: Modifier) {
    val clubs = listOf(me.d("club"), me.d("club2")).distinct().mapNotNull { Campus.club(it) }
    Column(modifier.clip(RoundedCornerShape(26.dp)).background(KEEP_PAPER)) {
        Row(Modifier.fillMaxWidth().background(KEEP_GREEN).padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("school", null, size = 26.dp); Spacer(Modifier.width(9.dp)); Text("International Division", fontFamily = Fredoka, style = MaterialTheme.typography.titleMedium, color = KEEP_PAPER, modifier = Modifier.weight(1f)); Text("STUDENT", fontFamily = Fredoka, style = MaterialTheme.typography.labelMedium, color = KEEP_PAPER) }
        Row(Modifier.fillMaxWidth().weight(1f).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Portrait(me.d("face"), size = 92.dp, shape = RoundedCornerShape(24.dp), background = Color(0xFFFFE9A8)) { LifaIcon("person", null, size = 54.dp) }; Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(me.title.ifBlank { "Everley" }, fontFamily = Fredoka, style = MaterialTheme.typography.headlineSmall, color = KEEP_INK)
                Text("No. ${me.d("since").filter { it.isDigit() }.drop(2).ifBlank { "270104" }}-01", fontFamily = Fredoka, style = MaterialTheme.typography.bodyMedium, color = KEEP_SOFT)
                Text(Campus.elective.toList().joinToString(cz("、", ", ")) { Campus.name(it).let { n -> cz(n.first, n.second) } }, style = MaterialTheme.typography.bodyMedium, color = KEEP_INK, modifier = Modifier.padding(top = 6.dp))
                if (clubs.isNotEmpty()) Text(clubs.joinToString("、") { it.zh }, style = MaterialTheme.typography.bodyMedium, color = KEEP_SOFT)
            }
        }
    }
}

@Composable
private fun CardBack(me: RecordEntity, modifier: Modifier) = Column(modifier.clip(RoundedCornerShape(26.dp)).background(KEEP_PAPER).padding(18.dp)) {
    Text("撿到這張卡，請交給宿舍大廳，或直接交給霖蘅。", style = MaterialTheme.typography.bodyMedium, color = KEEP_INK)
    Text("圖書館、暗房、溫室和屋頂天文台都用這張開門。", style = MaterialTheme.typography.bodyMedium, color = KEEP_SOFT, modifier = Modifier.padding(top = 4.dp)); Spacer(Modifier.weight(1f))
    val seed = (me.d("since") + me.title).hashCode(); Canvas(Modifier.fillMaxWidth().height(46.dp)) { val r = kotlin.random.Random(seed); var x = 0f; while (x < size.width) { val w = (1 + r.nextInt(4)) * 1.4f * density; drawRect(KEEP_INK, Offset(x, 0f), Size(minOf(w, size.width - x), size.height)); x += w + (1 + r.nextInt(3)) * 1.6f * density } }
    Text(me.d("since").ifBlank { "2027" } + "  EV", fontFamily = Fredoka, style = MaterialTheme.typography.labelMedium, color = KEEP_SOFT, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun Sign(name: String, en: String, color: String, line: String) { val p = LifaTheme.colors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 26.dp, bottomEnd = 8.dp)).background(p.mix(hexColor(color), 0.24f)).padding(18.dp)) { Text(line, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(cz(name, en), style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.align(Alignment.End).padding(top = 8.dp)) } }
