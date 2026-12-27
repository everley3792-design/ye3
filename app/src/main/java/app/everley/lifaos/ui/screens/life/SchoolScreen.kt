// File: app/src/main/java/app/everley/lifaos/ui/screens/life/SchoolScreen.kt
package app.everley.lifaos.ui.screens.life

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.SchoolMat
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.schoolBuild
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.rememberPhotoPick
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 三層樓的擺法：最上面是鐘樓，校門在一樓正中間。 */
private val FLOORS = listOf(listOf("bell", "deck", "studio"), listOf("library", "class", "tea"), listOf("kitchen", "gate", "green"))
private const val HERS = "綠蔭禮儀學堂"

private fun progress(r: RecordEntity): Float {
    val need = SchoolMat.parse(r.d("need")); val put = SchoolMat.parse(r.d("put"))
    val total = need.values.sum()
    return if (total == 0) 0f else need.entries.sumOf { (m, n) -> minOf(n, put[m] ?: 0) }.toFloat() / total
}

/** 這間房間現在手上的材料夠不夠再放一點。 */
private fun usable(r: RecordEntity, bag: RecordEntity?): Int {
    val put = SchoolMat.parse(r.d("put"))
    return SchoolMat.parse(r.d("need")).entries.sumOf { (m, n) -> minOf(bag?.d(m)?.toIntOrNull() ?: 0, (n - (put[m] ?: 0)).coerceAtLeast(0)) }
}

/** 學堂重建：生活裡的小事會變成材料，一間一間把霖蘅的學堂修回來。沒有期限。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchoolScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val all = vm.rows("rec_school") { it.recordDao().observeKind(Rec.SCHOOL) }
    val bag = all.firstOrNull { it.tag == "bag" }
    val rooms = all.filter { it.tag == "room" }.sortedBy { it.sortOrder }
    val built = rooms.count { it.state == "built" }
    var open by rememberSaveable { mutableStateOf("") }
    val next = rooms.firstOrNull { it.state != "built" }
    val day = TimeUtil.today().toEpochDay().toInt()

    ScreenList {
        item(key = "head") {
            LifaCard(accent = p.leaf) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("school", null, size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(HERS, style = MaterialTheme.typography.titleLarge, color = p.ink)
                        Hint(if (built >= rooms.size && rooms.isNotEmpty()) "全部修好了，每天都有課" else "修好 $built 間，還有 ${rooms.size - built} 間。沒有期限")
                    }
                }
                val daily = rooms.filter { it.state == "built" }.flatMap { r -> r.d("daily").split('|').filter { it.isNotBlank() }.map { r.title to it } }
                if (daily.isNotEmpty()) daily[(day % daily.size + daily.size) % daily.size].let { (n, t) ->
                    Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(p.surface.copy(alpha = 0.75f)).padding(12.dp)) {
                        Text("霖蘅老師的今日紀錄・$n", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                        Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
        item(key = "bag") {
            LifaCard {
                Text("手上的材料", style = MaterialTheme.typography.titleMedium, color = p.ink)
                FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 3) {
                    SchoolMat.all.forEach { m ->
                        val n = bag?.d(m.id)?.toIntOrNull() ?: 0
                        Row(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(p.mix(hexColor(m.colorHex), if (n > 0) 0.26f else 0.10f)).clickable(role = Role.Button) { LifaMessenger.banner("${m.from}會變成${m.name}", HERS, m.icon) }.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            LifaIcon(m.icon, null, size = 24.dp)
                            Spacer(Modifier.width(6.dp))
                            Column { Text(m.name, style = MaterialTheme.typography.labelSmall, color = p.ink2); Text("$n", style = MaterialTheme.typography.titleMedium, color = p.ink) }
                        }
                    }
                }
                Hint("做完任務、照顧毛孩、清潔、畫畫，都會自動變成材料。點一下看哪些事會變成它。", Modifier.padding(top = 8.dp))
            }
        }
        item(key = "house") {
            Column(Modifier.fillMaxWidth()) {
                Pic(if (built >= 5) "art:school/roof" else "art:school/roof_old", Modifier.fillMaxWidth().aspectRatio(1440f / 418f), edge = 1080, contentScale = ContentScale.FillWidth, background = Color.Transparent)
                Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp).background(hexColor("#A87B4E")).padding(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    FLOORS.forEach { f -> Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { f.forEach { id -> rooms.firstOrNull { it.refId == id }?.let { r -> RoomWindow(r, usable(r, bag) > 0, r.id == next?.id, Modifier.weight(1f)) { SoundFx.play(Cue.OPEN); open = r.id } } } } }
                }
                Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(9.dp)).background(hexColor("#8CC772")))
            }
        }
        item { Hint("修好五間，屋頂會換新；九間都好了，就開學。", Modifier.padding(horizontal = 6.dp)) }
    }
    rooms.firstOrNull { it.id == open }?.let { RoomSheet(vm, it, bag) { open = "" } }
}

@Composable
private fun RoomWindow(r: RecordEntity, can: Boolean, next: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val done = r.state == "built"
    val f = progress(r)
    Box(modifier.aspectRatio(4f / 3f).clip(RoundedCornerShape(8.dp)).then(if (can && !done) Modifier.border(3.dp, p.sel, RoundedCornerShape(8.dp)) else Modifier).clickable(role = Role.Button, onClick = onClick)) {
        Crossfade(done, animationSpec = tween(if (LifaTheme.motion.enabled) 700 else 0), label = "room") { d -> Pic(if (d) "art:school/${r.refId}" else "art:school/${r.refId}_old", Modifier.fillMaxWidth().aspectRatio(4f / 3f), edge = 480, description = r.title + if (d) "" else "，還沒修") }
        if (!done) Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0x99FFFDF4)).padding(horizontal = 6.dp, vertical = 4.dp)) {
            Text(r.title, style = MaterialTheme.typography.labelSmall, color = Color(0xFF5B4636), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            if (f > 0f) LifaProgressBar(f, Modifier.padding(top = 2.dp), color = p.leaf, height = 5.dp)
        }
        if (can && !done) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).clip(RoundedCornerShape(50)).background(p.sel).padding(5.dp)) { LifaIcon("hammer", "可以放材料", size = 16.dp) }
        else if (next && f == 0f) Box(Modifier.align(Alignment.TopStart).padding(4.dp)) { TagChip("先修這間", accent = p.star) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomSheet(vm: LifaViewModel, r: RecordEntity, bag: RecordEntity?, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val done = r.state == "built"
    val need = SchoolMat.parse(r.d("need"))
    val put = SchoolMat.parse(r.d("put"))
    val can = usable(r, bag)
    val pick = rememberPhotoPick(1.3f) { ref -> vm.save(r.copy(images = listOf(ref)), r.title) }
    TeaSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))) {
                Crossfade(done, animationSpec = tween(if (LifaTheme.motion.enabled) 900 else 0), label = "big") { d -> Pic(if (d) "art:school/${r.refId}" else "art:school/${r.refId}_old", Modifier.fillMaxWidth().aspectRatio(4f / 3f), edge = 820) }
                // 你掛上去的畫
                r.images.firstOrNull()?.takeIf { done }?.let { i -> Pic(i, Modifier.align(Alignment.TopEnd).padding(18.dp).size(96.dp, 74.dp).border(5.dp, Color(0xFFA87B4E), RoundedCornerShape(8.dp)).padding(5.dp), edge = 480, description = "你掛的畫") }
            }
            Text(r.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = 12.dp))
            Text(r.body, style = MaterialTheme.typography.bodyLarge, color = p.ink2)
            if (!done) {
                FlowRow(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    need.forEach { (m, n) ->
                        val mat = SchoolMat.get(m) ?: return@forEach
                        val have = minOf(n, put[m] ?: 0)
                        Row(Modifier.clip(RoundedCornerShape(50)).background(p.mix(hexColor(mat.colorHex), if (have >= n) 0.40f else 0.16f)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            LifaIcon(mat.icon, null, size = 22.dp)
                            Text(" ${mat.name} $have/$n", style = MaterialTheme.typography.labelLarge, color = p.ink)
                            if (have >= n) LifaIcon("check", null, Modifier.padding(start = 4.dp), size = 16.dp, tint = p.leaf)
                        }
                    }
                }
                NookButton(if (can > 0) "把 $can 份材料放上去" else "材料還在路上", {
                    vm.exec {
                        val w = schoolBuild(r.id) ?: return@exec
                        if (w.built) {
                            SoundFx.play(Cue.FANFARE)
                            vm.popup(RewardPopup("${r.title}修好了", "", "stk:" + (w.gain.stickers.lastOrNull() ?: "school_1"), "#7CCABB", w.gain, HERS))
                            LifaMessenger.say(*r.d("done").split('|').filter { it.isNotBlank() }.toTypedArray(), who = "霖蘅")
                            if (w.all) LifaMessenger.say("九間都亮了。今天開學，沒有典禮，因為蘑菇站久會累。", "點名簿的第一格寫的是你。你隨時可以來，也隨時可以請假，不用寫原因。", who = "霖蘅")
                        } else if (w.placed > 0) { SoundFx.play(Cue.STAMP); LifaMessenger.banner("放上 ${w.placed} 份，${r.title}又完整一點了", HERS, "hammer") }
                    }
                }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.LEAF, icon = "hammer", big = true, enabled = can > 0)
                if (can == 0) Hint("缺的材料：" + need.filter { (m, n) -> (put[m] ?: 0) < n }.keys.mapNotNull { SchoolMat.get(it) }.joinToString("；") { "${it.name}來自${it.from}" }, Modifier.padding(top = 8.dp))
            } else {
                val daily = r.d("daily").split('|').filter { it.isNotBlank() }
                var i by rememberSaveable(r.id) { mutableStateOf(0) }
                TagChip("${TimeUtil.friendly(r.at)} 修好", Modifier.padding(top = 10.dp), icon = "check", accent = p.leaf)
                if (daily.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(24.dp)).background(p.mix(hexColor("#7CCABB"), 0.20f)).clickable(role = Role.Button) { SoundFx.play(Cue.POP); i++ }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("fan", null, size = 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) { Text("霖蘅", style = MaterialTheme.typography.labelMedium, color = p.ink2); Text(daily[i % daily.size], style = MaterialTheme.typography.bodyLarge, color = p.ink) }
                }
                NookButton(if (r.images.isEmpty()) "在牆上掛一張畫" else "換一張畫", { pick() }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.SOFT, icon = "image")
                if (r.images.isNotEmpty()) NookButton("把畫拿下來", { vm.save(r.copy(images = emptyList()), r.title) }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "x")
            }
        }
    }
}
