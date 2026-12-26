// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/GoOut.kt
package app.everley.lifaos.ui.screens.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.kitDone
import app.everley.lifaos.data.repository.setSocialBattery
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.screens.tea.TextEditSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

private const val BAG = "gobag"
private val BASE = listOf("鑰匙", "手機", "錢包和卡", "藥", "水", "耳機", "行動電源", "衛生紙", "雨傘")

/** 去一趟大概會用掉多少社交電量：看那裡安不安靜、去過幾次。 */
private fun costOf(place: RecordEntity?): Int {
    if (place == null) return 10
    val t = place.d("tags") + place.d("quiet")
    val base = when { "很安靜" in t || "人少" in t -> 12; "有點吵" in t -> 30; else -> 20 }
    return (base - (place.d("times").toIntOrNull() ?: 0).coerceAtMost(4)).coerceAtLeast(6)
}

/** 要出門：去哪裡、穿什麼、包包帶什麼、電量夠不夠，從上看到下就能走。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoOutTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val today = TimeUtil.todayKey()
    val places = vm.recs(app.everley.lifaos.data.repository.KitRec.PLACE).sortedWith(compareByDescending<RecordEntity> { it.fav }.thenByDescending { it.d("times").toIntOrNull() ?: 0 }.thenBy { it.sortOrder })
    val wear = vm.recs(Rec.OUTFIT)
    val clothes = wear.filter { it.tag == "item" }; val sets = wear.filter { it.tag == "set" }
    val player by vm.player.collectAsStateWithLifecycle()
    // 包包清單一直是同一份；勾了什麼、去哪裡，隔天自己清空
    val bag = vm.recs(BAG).firstOrNull() ?: RecordEntity(BAG, BAG, body = BASE.joinToString("\n"))
    val live = bag.d("day") == today
    val items = bag.body.lines().filter { it.isNotBlank() }
    val packed = if (live) bag.d("in").split('\n').filter { it.isNotBlank() }.toSet() else emptySet()
    val place = if (live) places.firstOrNull { it.id == bag.d("place") } else null
    val out = live && bag.d("out") == "1"
    var seed by rememberSaveable { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    var drop by remember { mutableStateOf("") }
    fun set(vararg kv: Pair<String, String>) { val b = if (live) bag else bag.with("in" to "", "place" to "", "out" to ""); vm.save(b.with("day" to today, *kv).copy(updatedAt = TimeUtil.nowIso())) }
    if (adding) TextEditSheet("還要帶什麼", "", "放進清單", { adding = false }, lines = 1) { t -> vm.save(bag.copy(body = (items + t.trim()).distinct().joinToString("\n"))); adding = false }
    if (drop.isNotBlank()) TeaSheet({ drop = "" }) {
        Column {
            Text("「$drop」", style = MaterialTheme.typography.titleLarge, color = p.ink)
            NookButton("以後都不用帶", { vm.save(bag.copy(body = (items - drop).joinToString("\n"))); drop = "" }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.SOFT, icon = "x")
        }
    }
    val cost = costOf(place)
    val bat = player.socialBattery
    ScreenList {
        item { tabs() }
        item(key = "power") {
            LifaCard(accent = if (bat - cost < 15) p.ice else p.leaf) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("battery", null, size = 34.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(when { bat - cost >= 30 -> "電量夠，可以慢慢晃"; bat - cost >= 10 -> "夠去一趟，待短一點就好"; else -> "電量不多，去最近的就好，不去也可以" }, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Hint("現在 $bat%，${place?.title ?: "下樓一趟"}大概用 $cost%")
                    }
                }
                LifaProgressBar(bat / 100f, Modifier.padding(top = 10.dp), color = p.leaf, height = 10.dp, marks = listOf(((bat - cost).coerceAtLeast(0)) / 100f))
            }
        }
        item(key = "where") {
            LifaCard {
                Text("去哪裡", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Row(Modifier.sideScroll(edge = 16.dp).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("樓下走走", place == null, { SoundFx.play(Cue.PICK); set("place" to "") })
                    places.take(14).forEach { r -> Chip(r.title, r.id == place?.id, { SoundFx.play(Cue.PICK); set("place" to r.id) }) }
                }
                place?.let { r -> Hint(listOf(r.d("hours"), r.d("addr")).filter { it.isNotBlank() }.joinToString("\n").ifBlank { r.body }, Modifier.padding(top = 10.dp)) }
                NookButton("看全部的地方", { scope.open("outing/out") }, Modifier.padding(top = 10.dp), kind = ButtonKind.GHOST, icon = "pin", small = true)
            }
        }
        item(key = "wear") {
            if (sets.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val l = sets.sortedWith(compareByDescending<RecordEntity> { it.fav }.thenBy { it.at })
                SetCard(vm, l[seed % l.size], clothes) { scope.open("closet/sets") }
                if (l.size > 1) NookButton("換一套", { seed++; SoundFx.play(Cue.HANGER) }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "refresh")
            } else LifaCard(onClick = { scope.open("closet") }) {
                Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("shirt", null, size = 34.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text("穿什麼", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("在衣櫃記一套穿起來開心的，這裡就會直接拿出來。") } }
            }
        }
        item(key = "bag") {
            LifaCard(accent = p.star) {
                Row(verticalAlignment = Alignment.CenterVertically) { Text("包包", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); Text("${packed.count { it in items }}/${items.size}", style = MaterialTheme.typography.titleMedium, color = p.ink2) }
                FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { x ->
                        val on = x in packed
                        Row(Modifier.clip(RoundedCornerShape(24.dp)).background(if (on) p.mix(p.leaf, 0.42f) else p.surface).clickable(role = Role.Checkbox) { SoundFx.play(if (on) Cue.UNCHECK else Cue.BASKET); set("in" to (if (on) packed - x else packed + x).joinToString("\n")) }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (on) LifaIcon("check", null, Modifier.padding(end = 6.dp), size = 16.dp, tint = p.ink); Text(x, style = MaterialTheme.typography.titleSmall, color = p.ink)
                        }
                    }
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("加一樣", { adding = true }, kind = ButtonKind.SOFT, icon = "plus", small = true)
                    if (packed.isNotEmpty()) NookButton("拿掉「${packed.last().take(5)}」", { drop = packed.last() }, kind = ButtonKind.GHOST, small = true)
                }
            }
        }
        item(key = "go") {
            if (!out) NookButton(if (items.all { it in packed }) "都帶了，出門" else "就這樣，出門", { SoundFx.play(Cue.DOOR); set("out" to "1") }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "door", big = true, cue = Cue.DOOR)
            else NookButton("我回來了", {
                val r = place; val c = cost
                vm.act(if (r == null) "出門走了一趟" else "去過${r.title}", "door") {
                    r?.let { save(it.copy(until = today).with("times" to "${(it.d("times").toIntOrNull() ?: 0) + 1}")) }
                    setSocialBattery((bat - c).coerceAtLeast(0)); kitDone("place", 120, "sk_body", 12, "body", r?.title ?: "樓下走走")
                }
                set("out" to "", "in" to "", "place" to "")
            }, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = "home", big = true)
        }
        item(key = "links") { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { NookButton("衣櫃", { scope.open("closet") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "shirt"); NookButton("人際", { scope.open("people") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "chat") } }
    }
}
