// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/OutingScreen.kt
package app.everley.lifaos.ui.screens.daily

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.LivingBook
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.KitRec
import app.everley.lifaos.data.repository.kitDone
import app.everley.lifaos.ui.components.AddTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.rememberSnapper
import app.everley.lifaos.ui.components.snap
import app.everley.lifaos.ui.components.squish
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import java.time.DayOfWeek
import kotlinx.coroutines.launch

/** 去哪裡：不花錢、有冷氣、可以坐著的地方；不想出門就在自己家住一晚飯店。 */
@Composable
fun OutingScreen(scope: AppScope) {
    var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.ifBlank { "go" }) }
    val tabs: @Composable () -> Unit = { SegTabs(listOf(ChipOption("go", "要出門", "door"), ChipOption("out", "去哪裡", "pin"), ChipOption("stay", "在家住飯店", "hotel")), tab, { tab = it }) }
    when (tab) { "stay" -> StayTab(scope, tabs); "out" -> PlaceTab(scope, tabs); else -> GoOutTab(scope, tabs) }
}

private fun tagsOf(r: RecordEntity) = r.d("tags").split('、', ',', '，').map { it.trim() }.filter { it.isNotEmpty() }
private val DAYS = listOf(DayOfWeek.MONDAY to "週一", DayOfWeek.TUESDAY to "週二", DayOfWeek.WEDNESDAY to "週三", DayOfWeek.THURSDAY to "週四", DayOfWeek.FRIDAY to "週五", DayOfWeek.SATURDAY to "週六", DayOfWeek.SUNDAY to "週日")
/** 時間裡寫著「週一休」而今天剛好是週一，就先提醒。 */
private fun maybeClosed(hours: String): Boolean {
    val w = DAYS.first { it.first == TimeUtil.today().dayOfWeek }.second
    return hours.split('，', '；', ',').any { "休" in it && w in it }
}

@Composable
private fun PlaceTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val all = vm.recs(KitRec.PLACE)
    val tags = remember(all) { all.flatMap { tagsOf(it) }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }.take(8) }
    var tag by rememberSaveable { mutableStateOf("") }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    var went by remember { mutableStateOf<RecordEntity?>(null) }
    val list = all.filter { tag.isBlank() || tag in tagsOf(it) }.sortedWith(compareByDescending<RecordEntity> { it.fav }.thenBy { it.sortOrder })
    fun start(i: Intent, none: String) { runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { LifaMessenger.banner(none, "去哪裡", "pin") } }
    ScreenList {
        item { tabs() }
        item(key = "lead") {
            Box {
                Pic("art:outing", Modifier.fillMaxWidth().aspectRatio(1.9f).clip(RoundedCornerShape(34.dp)), edge = 820)
                Column(Modifier.align(Alignment.BottomStart).padding(12.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xE6FFFDF4)).padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text("我會喜歡的地方", style = MaterialTheme.typography.titleLarge, color = Color(0xFF4A3A2C)); Text("坐十分鐘就算去過了", style = MaterialTheme.typography.bodySmall, color = Color(0xFF7A6552))
                }
            }
        }
        if (tags.isNotEmpty()) item { ChoiceChipRow(listOf(ChipOption("", "全部")) + tags.map { ChipOption(it, it) }, tag, { tag = it }) }
        if (list.isEmpty()) item { EmptyState("這裡還沒有地方。", icon = "pin", starter = "place") }
        list.forEach { r ->
            item(key = r.id) {
                val n = r.d("times").toIntOrNull() ?: 0
                LifaCard(onClick = { edit = r }) {
                    if (r.images.isNotEmpty()) Pic(r.images.first(), Modifier.fillMaxWidth().aspectRatio(1.9f).clip(RoundedCornerShape(24.dp)), edge = 820)
                    Row(Modifier.padding(top = if (r.images.isEmpty()) 0.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(r.title + if (r.fav) " ★" else "", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f))
                        if (maybeClosed(r.d("hours"))) TagChip("今天可能休息", icon = "moon", accent = p.coral) else if (n > 0) TagChip("去過 $n 次", icon = "check", accent = p.leaf)
                    }
                    if (r.body.isNotBlank()) Text(r.body, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
                    if (r.d("addr").isNotBlank()) Line("pin", r.d("addr"))
                    if (r.d("hours").isNotBlank()) Line("clock", r.d("hours"))
                    TagRow(tagsOf(r))
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("地圖", { start(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(r.d("addr").ifBlank { r.title }))), "這台手機沒有地圖 App，地址可以複製") }, kind = ButtonKind.SOFT, icon = "compass", small = true)
                        if (r.d("tel").isNotBlank()) NookButton("打電話問", { start(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + r.d("tel").filter { it.isDigit() })), "這台裝置不能打電話") }, kind = ButtonKind.SOFT, icon = "phone", small = true)
                        NookButton("去過了", { went = r }, kind = ButtonKind.LEAF, icon = "check", small = true)
                    }
                    if (r.d("checked").isNotBlank()) Hint("時間是 ${r.d("checked")}查的，出門前再看一次官網。", Modifier.padding(top = 8.dp))
                }
            }
        }
        item { AddTile("加一個自己喜歡的地方", { edit = RecordEntity(TimeUtil.newId("place"), KitRec.PLACE, sortOrder = 90 + all.size, at = TimeUtil.nowIso()) }) }
    }
    edit?.let { r ->
        val isNew = all.none { it.id == r.id }
        CrudSheet(
            if (isNew) "加一個地方" else "編輯${r.title}",
            listOf(
                FieldSpec.Text("title", "叫什麼", required = true), FieldSpec.Text("addr", "在哪裡"), FieldSpec.Text("hours", "什麼時候開", hint = "寫到「週一休館」的話，週一會先提醒"), FieldSpec.Text("tel", "電話"),
                FieldSpec.Text("tags", "有什麼", hint = "用頓號分開，例如：不用錢、有冷氣、人少"), FieldSpec.Text("body", "想記的事", multiline = true), FieldSpec.Picture("img", "照片", round = false), FieldSpec.Toggle("fav", "排在最前面"),
            ),
            mapOf("title" to r.title, "addr" to r.d("addr"), "hours" to r.d("hours"), "tel" to r.d("tel"), "tags" to r.d("tags"), "body" to r.body, "img" to r.images.firstOrNull().orEmpty(), "fav" to r.fav), onDismiss = { edit = null }, icon = "pin", isNew = isNew, form = "place", recall = setOf("tags"),
            onSave = { v ->
                val same = v.str("hours") == r.d("hours")
                vm.save(r.copy(title = v.str("title").trim(), body = v.str("body").trim(), images = listOf(v.str("img")).filter { it.isNotBlank() }, fav = v.bool("fav")).with("addr" to v.str("addr").trim(), "hours" to v.str("hours").trim(), "tel" to v.str("tel").trim(), "tags" to v.str("tags").trim(), "checked" to if (same) r.d("checked") else "")); null
            },
            onDelete = if (isNew) null else ({ vm.delete(r) }),
        )
    }
    went?.let { r ->
        var quiet by remember { mutableStateOf(r.d("quiet")) }
        app.everley.lifaos.ui.screens.tea.TeaSheet({ went = null }) {
            Text("你去過${r.title}了", style = MaterialTheme.typography.titleLarge, color = p.ink)
            Text("那裡的聲音怎麼樣？", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("很安靜", "剛剛好", "有點吵").forEach { q -> Chip(q, q == quiet, { quiet = q }) } }
            NookButton("記下來", {
                val t = (tagsOf(r) - setOf("很安靜", "剛剛好", "有點吵")) + listOf(quiet).filter { it.isNotBlank() && it != "剛剛好" }
                vm.act("去過${r.title}", "pin") { save(r.copy(until = TimeUtil.todayKey()).with("times" to "${(r.d("times").toIntOrNull() ?: 0) + 1}", "quiet" to quiet, "tags" to t.joinToString("、"))); kitDone("place", 120, "sk_body", 12, "body", r.title) }
                went = null
            }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.LEAF, icon = "stamp", big = true)
        }
    }
}

@Composable
private fun Line(icon: String, text: String) = Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    LifaIcon(icon, null, size = 18.dp); Text(text, style = MaterialTheme.typography.bodySmall, color = LifaTheme.colors.ink2, modifier = Modifier.padding(start = 8.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagRow(tags: List<String>) { if (tags.isNotEmpty()) FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { tags.forEach { TagChip(it) } } }

// ───────────────────────────── 在家住飯店 ─────────────────────────────

/** 不花錢的飯店感：做三樣就能入住，拿到一張房卡。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StayTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val all = vm.recs(KitRec.STAY).sortedByDescending { it.at }
    val now = all.firstOrNull { it.state == "in" && !stayOver(it) }
    val past = all.filter { it.state == "out" || (it.state == "in" && it.id != now?.id) }
    var own by rememberSaveable { mutableStateOf("") }
    var did by rememberSaveable { mutableStateOf(setOf<String>()) }
    val shot = app.everley.lifaos.ui.components.rememberPhotoShot(1.5f) { ref -> now?.let { vm.save(it.copy(images = it.images + ref)) } }
    val snapper = rememberSnapper()
    ScreenList {
        item { tabs() }
        if (now == null) {
            item(key = "check") {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(p.surface).padding(12.dp)) {
                    Pic("art:hotel_room", Modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(28.dp)), edge = 820)
                    Text("今晚住自己家", style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = 12.dp, start = 6.dp))
                    Text("挑三樣做，就可以拿房卡。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(start = 6.dp))
                }
            }
            LivingBook.stay.chunked(2).forEachIndexed { i, r ->
                item(key = "s$i") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        r.forEach { (t, ic) ->
                            val on = t in did
                            val src = remember { MutableInteractionSource() }
                            Row(Modifier.weight(1f).height(66.dp).squish(src, 0.95f).clip(RoundedCornerShape(24.dp)).background(if (on) p.mix(p.star, 0.42f) else p.surface).clickable(src, null, role = Role.Checkbox) { SoundFx.step(did.size); Haptics.tick(ctx); did = if (on) did - t else did + t }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                LifaIcon(if (on) "check" else ic, null, size = 26.dp); Text(t, style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.padding(start = 8.dp), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            item(key = "own") { app.everley.lifaos.ui.screens.tea.TeaField(own, { own = it.take(24) }, "自己加一樣", Modifier.fillMaxWidth(), onSend = { if (own.isNotBlank()) { did = did + own.trim(); own = "" } }) }
            item(key = "in") {
                NookButton(if (did.size < 3) "再做 ${3 - did.size} 樣就能入住" else "辦理入住", {
                    val r = RecordEntity(TimeUtil.newId("stay"), KitRec.STAY, title = LivingBook.rooms.random(), body = LivingBook.keepers.random(), state = "in", at = TimeUtil.nowIso()).with("did" to did.joinToString("、"))
                    vm.act("入住成功", "key", popup = true, title = "房卡給你") { save(r); kitDone("stay", 120, "sk_home", 12, "home", "在家住飯店") }
                    did = emptySet()
                }, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = "hotel", big = true, enabled = did.size >= 3)
            }
        } else {
            item(key = "card") {
                Column(Modifier.fillMaxWidth().snap(snapper).clip(RoundedCornerShape(34.dp)).background(Color(0xFF7D6A8E)).padding(14.dp)) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).border(2.dp, Color(0x80FFE9B8), RoundedCornerShape(24.dp)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("房卡", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFFE9B8))
                        Text(now.title, style = MaterialTheme.typography.headlineSmall, color = Color(0xFFFFFDF4), textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        Pic(now.images.lastOrNull() ?: "art:hotel_room", Modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(20.dp)), edge = 820)
                        Text(now.body, style = MaterialTheme.typography.titleMedium, color = Color(0xFFFFE9B8), modifier = Modifier.padding(top = 12.dp), textAlign = TextAlign.Center)
                        Text("入住：${TimeUtil.friendly(now.at)}", style = MaterialTheme.typography.labelMedium, color = Color(0xCCFFFDF4), modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("拍房間", { shot() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "camera")
                    NookButton("存房卡", { co.launch { snapper.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "房卡"), "image/png", "房卡") } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "send")
                    NookButton("退房", { vm.save(now.copy(state = "out", until = TimeUtil.nowIso())); SoundFx.play(Cue.KEY); LifaMessenger.banner("謝謝入住，歡迎再來", now.title, "hotel") }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "door")
                }
            }
            item { Hint("做了：${now.d("did")}") }
        }
        if (past.isNotEmpty()) item { Hint("住過的房間 ${past.size}", Modifier.padding(top = 6.dp, start = 6.dp)) }
        past.forEach { r ->
            item(key = r.id) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pic(r.images.lastOrNull() ?: "art:hotel_room", Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)), edge = 220); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(r.title, style = MaterialTheme.typography.titleSmall, color = p.ink); Text(TimeUtil.friendly(r.at), style = MaterialTheme.typography.labelSmall, color = p.ink2) }
                    LifaIcon("x", "拿掉", Modifier.clip(CircleShape).clickable { vm.delete(r) }.padding(10.dp), size = 13.dp, tint = p.ink3)
                }
            }
        }
    }
}
