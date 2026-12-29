// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/WeekPage.kt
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

/** 專題週：五天，五科，同一隻生物。每天寫一小塊，最後收成一個物種。 */
@Composable
internal fun WeekPage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val mode=Ac.me(vm.recs(Ac.ME)).d("rhythmMode");val live = ThemeWeek.at(d,mode); val m = live ?: ThemeWeek.next(d,mode);val plannedDays=ThemeWeek.dates(m,mode); val id = ThemeWeek.id(m); val all = vm.recs(ThemeWeek.KIND)
    val seeds = remember(m) { Wiki.pages.filter { it.vol.id == "animal" }.shuffled(kotlin.random.Random(m.toEpochDay())).take(3).map { it.name } }
    val r = all.firstOrNull { it.id == id } ?: RecordEntity(id, ThemeWeek.KIND, tag = seeds.firstOrNull().orEmpty(), at = TimeUtil.nowIso()); val n = ThemeWeek.done(r); var name by rememberDraft("tw:$id", r.title); val today = if (live != null) ThemeWeek.index(d,mode) else -1
    var open by rememberSaveable { mutableIntStateOf(if (today >= 0) today else (0..4).firstOrNull { r.d("d$it").isBlank() } ?: 0) }; var hand by remember { mutableStateOf(false) }
    fun keep(x: RecordEntity) = vm.save(x.copy(title = name.trim(), updatedAt = TimeUtil.nowIso()))
    val pic = rememberPhotoPick(1f) { keep(r.copy(images = listOf(it))) }
    fun story() = ThemeWeek.steps.indices.filter { r.d("d$it").isNotBlank() }.joinToString("\n\n") { ThemeWeek.steps[it].zh.substringAfter('：') + "\n" + r.d("d$it") }
    ScreenList {
        item(key = "h") { BackHead(cz("專題週", "Theme Week"), onBack) }
        item(key = "top") { LifaCard(accent = p.star) {
            Hint("${m.monthValue}/${m.dayOfMonth} – ${plannedDays.last().monthValue}/${plannedDays.last().dayOfMonth}" + if (live == null) cz("　還有 ${TimeUtil.daysBetween(d, m)} 天，可以先想", "  ${TimeUtil.daysBetween(d, m)} days to go") else ""); Text(cz("五科一起，做一隻完整的生物", "Five subjects, one creature"), style = MaterialTheme.typography.titleLarge, color = p.ink)
            TeaField(name, { name = it.take(20) }, cz("牠叫什麼？還沒想到也可以", "Its name, if you have one"), Modifier.fillMaxWidth().padding(top = 10.dp), background = p.surface)
            Hint(cz("從哪一種真的動物開始？", "Which real animal does it start from?"), Modifier.padding(top = 10.dp, bottom = 6.dp)); Row(Modifier.sideScroll(edge = 16.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) { (seeds + r.tag).filter { it.isNotBlank() }.distinct().forEach { s -> Chip(s, s == r.tag, { SoundFx.play(Cue.PICK); keep(r.copy(tag = s)) }) }; Chip(cz("抽別的", "Draw another"), false, { SoundFx.play(Cue.PAGE); keep(r.copy(tag = Wiki.pages.filter { it.vol.id == "animal" }.random().name)) }, icon = "refresh") }
            Wiki.page(r.tag)?.let { w -> Text(w.real, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 8.dp)) }
            LifaProgressBar(n / 5f, Modifier.padding(top = 12.dp), color = p.star) } }
        ThemeWeek.steps.forEachIndexed { i, s -> item(key = "s$i") { val mine = r.d("d$i"); val on = open == i; var t by rememberDraft("tw:$id:$i", mine)
            LifaCard(accent = if (i == today) p.leaf else null, onClick = { open = if (on) -1 else i; SoundFx.play(if (on) Cue.FOLD_CLOSE else Cue.FOLD_OPEN) }) {
                Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (mine.isNotBlank()) "check" else s.icon, null, size = 32.dp); Column(Modifier.weight(1f).padding(start = 12.dp)) { Hint(cz("週${"一二三四五六日"[plannedDays[i].dayOfWeek.value-1]}", listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday","Saturday","Sunday")[plannedDays[i].dayOfWeek.value-1]) + if (i == today) cz("・今天", " · today") else ""); Text(cz(s.zh, s.en), style = MaterialTheme.typography.titleMedium, color = p.ink) } }
                if (!on && mine.isNotBlank()) Text(mine, style = MaterialTheme.typography.bodyMedium, color = p.ink2, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                if (on) { Text(s.ask, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 12.dp)); Hint(s.hint, Modifier.padding(top = 2.dp))
                    if (i == 4 && r.images.isNotEmpty()) Pic(r.images.first(), Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(max = 300.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button) { Viewer.show(r.images, 0) }, edge = 900, contentScale = ContentScale.Fit)
                    TeaField(t, { t = it }, cz("三句就夠", "Three lines is plenty"), Modifier.fillMaxWidth().padding(top = 10.dp), lines = 3, background = p.surface2)
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (i == 4) NookButton(cz("放圖", "Add picture"), { pic() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image"); NookButton(cz("寫好了", "Done"), { val first = mine.isBlank(); keep(r.with("d$i" to t.trim())); Drafts.clear("tw:$id:$i"); if (first) vm.act("專題週", s.icon) { practiceSkill(if (i == 4) "sk_art" else "sk_star", 14) }; open = if (i < 4) i + 1 else -1 }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", enabled = t.isNotBlank()) } }
            } } }
        if (n >= 3) item(key = "end") { LifaCard(accent = p.leaf) { Text(cz("一件作品，兩個地方交", "One piece, handed in twice"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cz("收進工坊變成自己的物種，也交成這週的大作業。", "Keep it as a species in the workshop, and hand it in as this week's project."))
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(if (r.state == "kept") cz("已經在工坊", "In the workshop") else cz("收進工坊", "To workshop"), { val nm = name.trim().ifBlank { "專題週的生物" }; vm.exec { save(SpeciesEntity("sp_$id", nm, description = story(), traits = r.d("d0").split('、', '，', '。', '\n').map { it.trim() }.filter { it.length in 2..14 }.take(5), updatedAt = TimeUtil.nowIso())) }; keep(r.copy(state = "kept")); LifaMessenger.banner("收進物種了", nm, "leaf") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "leaf"); NookButton(cz("交作業", "Hand in"), { val task = THEME_TASK; val k = "ho:week-$m:${task.hashCode()}"; if (!Drafts.has(k)) Drafts.put(k, mapOf("t" to story())); hand = true }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "feather") } } }
        val old = all.filter { it.id != id && ThemeWeek.done(it) > 0 }.sortedByDescending { it.at }; if (old.isNotEmpty()) { item(key = "oh") { SectionHeader(cz("以前做過的", "Earlier creatures")) }; old.forEach { x -> item(key = x.id) { ListRow(x.title.ifBlank { "還沒取名字" }, subtitle = x.tag, icon = "leaf") } } }
    }
    if (hand) HandIn(vm, name.trim().ifBlank { "專題週" }, THEME_TASK, "week-$m", "art") { hand = false }
}
private const val THEME_TASK = "專題週：一隻完整的生物。身體、住的地方、大小、傳說、圖。"
