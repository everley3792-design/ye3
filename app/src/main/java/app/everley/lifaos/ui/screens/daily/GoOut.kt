// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/GoOut.kt
package app.everley.lifaos.ui.screens.daily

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
import android.content.Intent
import android.net.Uri
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.addExpense
import app.everley.lifaos.data.repository.kitDone
import app.everley.lifaos.data.repository.setSocialBattery
import app.everley.lifaos.net.SkyKind
import app.everley.lifaos.net.SkyStore
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import java.time.LocalDateTime
import java.time.LocalTime

private const val BAG = "gobag"
private val BASE = listOf("鑰匙", "手機", "錢包和卡", "藥", "水", "耳機", "行動電源", "衛生紙", "雨傘")
/** 去哪一種地方，多帶什麼 */
private val KITS = listOf(
    Triple("", "平常", emptyList()), Triple("visit", "看診", listOf("健保卡", "想問醫生的事", "藥單", "暖的外套")), Triple("friend", "見朋友", listOf("要給他的東西", "口罩", "耳塞")),
    Triple("draw", "畫圖", listOf("平板", "觸控筆", "充電線", "手套")), Triple("pet", "帶毛孩", listOf("外出籠", "尿布墊", "疫苗本", "零食", "擦手巾")), Triple("far", "出遠門", listOf("換洗衣物", "牙刷", "充電器", "全部天數的藥", "身分證", "眼罩")), Triple("sell", "擺攤和面交", listOf("商品", "零錢", "袋子", "名片", "收款碼")),
)
/** 出門前最後看一眼的四件事 */
private val LAST = listOf("pill" to "藥帶了", "key" to "鑰匙在手上", "door" to "窗戶和瓦斯", "paw" to "毛孩的水和飯")
private val FEEL = listOf("很好" to "#6CC97A", "累但開心" to "#F5B971", "平平的" to "#9AC7E8", "有點糟" to "#C7A9E0")

/** 去一趟大概會用掉多少社交電量：看那裡安不安靜、去過幾次。 */
private fun costOf(place: RecordEntity?, people: Int): Int {
    if (place == null) return if (people > 0) 24 else 10
    val t = place.d("tags") + place.d("quiet")
    val base = when { "很安靜" in t || "人少" in t -> 12; "有點吵" in t -> 30; else -> 20 }
    return (base + people * 6 - (place.d("times").toIntOrNull() ?: 0).coerceAtMost(4)).coerceAtLeast(6)
}
private fun kitFor(e: CalendarEventEntity?) = when { e == null -> ""; Regex("回診|看診|門診|醫|牙").containsMatchIn(e.title) -> "visit"; e.kind == "pet" -> "pet"; Regex("面交|擺攤|市集|出貨").containsMatchIn(e.title) -> "sell"; Regex("旅行|住|飯店|高鐵|機場").containsMatchIn(e.title) -> "far"; e.kind == "social" -> "friend"; Regex("畫|速寫").containsMatchIn(e.title) -> "draw"; else -> "" }

/**
 * 要出門：從日曆拿行程，幾點出門、天氣、穿什麼、見誰、帶什麼，一張卡看完。
 * 出門前最後看一眼；回來兩下就記好。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoOutTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; val today = TimeUtil.todayKey()
    val places = vm.recs(app.everley.lifaos.data.repository.KitRec.PLACE).sortedWith(compareByDescending<RecordEntity> { it.fav }.thenByDescending { it.d("times").toIntOrNull() ?: 0 }.thenBy { it.sortOrder })
    val events = vm.rows("events") { it.calendarEventDao().observeAll() }; val friends = vm.recs(Rec.FRIEND); val wear = vm.recs(Rec.OUTFIT); val clothes = wear.filter { it.tag == "item" }; val sets = wear.filter { it.tag == "set" }
    val player by vm.player.collectAsStateWithLifecycle(); val sky by SkyStore.now.collectAsStateWithLifecycle(); LaunchedEffect(Unit) { runCatching { SkyStore.refresh(ctx) } }
    val bags = vm.recs(BAG); val bag = bags.firstOrNull { it.id == BAG } ?: RecordEntity(BAG, BAG, body = BASE.joinToString("\n")); val live = bag.d("day") == today
    fun v(k: String) = if (live) bag.d(k) else ""
    fun set(vararg kv: Pair<String, String>) { val b = if (live) bag else bag.with("in" to "", "place" to "", "out" to "", "ev" to "", "kit" to "", "who" to "", "ride" to "", "last" to ""); vm.save(b.with("day" to today, *kv).copy(updatedAt = TimeUtil.nowIso())) }
    // 今天和明天要出門的行程
    val soon = remember(events, today) { listOf(TimeUtil.today(), TimeUtil.today().plusDays(1)).flatMap { d -> events.filter { GameMath.isDueOn(it, d) && it.time.isNotBlank() && it.kind != "moon" }.map { it to d } }.sortedBy { "${it.second} ${it.first.time}" }.take(6) }
    val ev = soon.firstOrNull { it.first.id == v("ev") }; val place = places.firstOrNull { it.id == v("place") } ?: ev?.let { e -> places.firstOrNull { it.title.isNotBlank() && it.title in e.first.title } }
    val who = v("who").split(",").filter { it.isNotBlank() }.ifEmpty { ev?.let { e -> friends.filter { it.title.length > 1 && it.title in e.first.title + e.first.note }.map { it.id } }.orEmpty() }; val pals = friends.filter { it.id in who }
    val kit = v("kit").ifBlank { kitFor(ev?.first) }; val more = bags.firstOrNull { it.id == "${BAG}_$kit" } ?: RecordEntity("${BAG}_$kit", BAG, KITS.firstOrNull { it.first == kit }?.second.orEmpty(), KITS.firstOrNull { it.first == kit }?.third.orEmpty().joinToString("\n"), tag = "kit")
    val base = bag.body.lines().filter { it.isNotBlank() }; val extra = if (kit.isBlank()) emptyList() else more.body.lines().filter { it.isNotBlank() }; val items = (base + extra).distinct()
    val packed = v("in").split('\n').filter { it.isNotBlank() }.toSet(); val out = v("out") == "1"
    var seed by rememberSaveable { mutableIntStateOf(0) }; var adding by remember { mutableStateOf("") }; var last by remember { mutableStateOf(false) }; var back by remember { mutableStateOf(false) }; var people by remember { mutableStateOf(false) }
    val cost = costOf(place, pals.size); val bat = player.socialBattery; val ride = v("ride").toIntOrNull() ?: 20
    if (adding.isNotBlank()) app.everley.lifaos.ui.screens.tea.TextEditSheet(if (adding == "base") "每次都要帶的" else "「${more.title}」要多帶的", "", "放進清單", { adding = "" }, lines = 1) { t -> val r = if (adding == "base") bag else more; vm.save(r.copy(body = (r.body.lines().filter { it.isNotBlank() } + t.trim()).distinct().joinToString("\n"))); adding = "" }
    val trips = vm.recs("trip").sortedByDescending { it.at }.take(8)
    ScreenList {
        item { tabs() }
        if (out) item(key = "out") { LifaCard(accent = p.leaf) { Text("路上小心", style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint("${v("at")} 出門" + (place?.let { "，去${it.title}" } ?: "")); NookButton("我回來了", { back = true }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.STAR, icon = "home", big = true) } }
        if (soon.isNotEmpty() && !out) item(key = "ev") { Column { Text("日曆上的", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)); Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("只是出去走走", ev == null, { set("ev" to "", "who" to "", "kit" to "") }); soon.forEach { (e, d) -> Chip((if (d == TimeUtil.today()) "" else "明天 ") + "${e.time} ${e.title}", ev?.first?.id == e.id, { SoundFx.play(Cue.PICK); set("ev" to e.id, "who" to "", "kit" to "", "place" to "") }) } } } }
        // 一張卡：幾點走、天氣、電量
        item(key = "card") { LifaCard(accent = if (bat - cost < 15) p.ice else p.leaf) {
            ev?.let { (e, d) -> val t = runCatching { LocalTime.parse(e.time.padStart(5, '0')) }.getOrNull(); if (t != null) { val go = t.minusMinutes(ride + 10L); Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("%02d:%02d".format(go.hour, go.minute), style = MaterialTheme.typography.displaySmall, fontFamily = Fredoka, color = p.ink); val left = java.time.Duration.between(LocalDateTime.now(), LocalDateTime.of(d, go)).toMinutes(); Hint("這時候出門" + if (left in 1..600) "，還有 ${if (left >= 60) "${left / 60} 小時 ${left % 60} 分" else "$left 分"}" else "") }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Hint("路上"); Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("minus", "少五分", { set("ride" to "${(ride - 5).coerceAtLeast(0)}") }, size = 38.dp, background = p.surface2); Text("$ride 分", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(horizontal = 8.dp)); IconCircleButton("plus", "多五分", { set("ride" to "${ride + 5}") }, size = 38.dp, background = p.surface2) } } }
                NookButton("到時候叫我", { val at = LocalDateTime.of(d, go); val m = java.time.Duration.between(LocalDateTime.now(), at).toMinutes().toInt(); if (m > 0) { vm.save(app.everley.lifaos.worker.Reminders.once("該出門了：${e.title}", m)); app.everley.lifaos.ui.screens.care.remindSaid(ctx, "該出門了", "%02d:%02d".format(go.hour, go.minute)) } }, Modifier.padding(top = 8.dp, bottom = 10.dp), kind = ButtonKind.SOFT, icon = "bell", small = true) } }
            sky?.let { s -> val rain = s.rainSoon(LocalDateTime.now()); Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(s.kind.icon, null, size = 34.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text("${s.kind.label}　體感 ${s.feels.toInt()}°", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(listOfNotNull(if (rain >= 40) "八小時內 $rain% 會下雨，傘帶著" else null, if (s.feels < 18) "外套要帶" else if (s.feels > 32) "很熱，水要帶" else null, if ((s.today?.uv ?: 0.0) >= 6 && s.day) "紫外線強" else null).joinToString("。").ifBlank { "天氣剛好" }) } }; Spacer(Modifier.height(12.dp)) }
            Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("battery", null, size = 34.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(when { bat - cost >= 30 -> "電量夠，可以慢慢晃"; bat - cost >= 10 -> "夠去一趟，待短一點就好"; else -> "電量不多，去最近的就好，不去也可以" }, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("現在 $bat%，${place?.title ?: "這一趟"}大概用 $cost%") } }
            LifaProgressBar(bat / 100f, Modifier.padding(top = 10.dp), color = p.leaf, height = 10.dp, marks = listOf(((bat - cost).coerceAtLeast(0)) / 100f))
        } }
        item(key = "where") { LifaCard {
            Text("去哪裡", style = MaterialTheme.typography.titleMedium, color = p.ink)
            Row(Modifier.sideScroll(edge = 16.dp).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("樓下走走", place == null, { SoundFx.play(Cue.PICK); set("place" to "") }); places.take(14).forEach { r -> Chip(r.title, r.id == place?.id, { SoundFx.play(Cue.PICK); set("place" to r.id) }) } }
            place?.let { r -> Hint(listOf(r.d("hours"), r.d("addr")).filter { it.isNotBlank() }.joinToString("\n").ifBlank { r.body }, Modifier.padding(top = 10.dp)) }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (place != null || ev != null) NookButton("導航", { val q = place?.let { it.d("addr").ifBlank { it.title } } ?: ev!!.first.note.ifBlank { ev.first.title }; runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(q))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { LifaMessenger.banner("這台手機沒有地圖 App", "要出門", "pin") } }, kind = ButtonKind.LEAF, icon = "compass", small = true); NookButton("看全部的地方", { scope.open("outing/out") }, kind = ButtonKind.GHOST, icon = "pin", small = true) }
        } }
        item(key = "who") { LifaCard(accent = if (pals.isEmpty()) null else p.sakura) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text(if (pals.isEmpty()) "跟誰？" else "和${pals.joinToString("、") { it.title }}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton(if (pals.isEmpty()) "選一個人" else "改", { people = true }, kind = ButtonKind.GHOST, small = true) }
            pals.forEach { f -> listOf("上次聊到" to f.d("last"), "下次想問" to f.d("ask"), "要注意" to f.d("line")).filter { it.second.isNotBlank() }.forEach { (n, t) -> Row(Modifier.padding(top = 8.dp)) { Text(n, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.width(74.dp)); Text(t, style = MaterialTheme.typography.bodyMedium, color = p.ink) } } }
        } }
        item(key = "wear") {
            // 先挑合今天體感溫度的，再挑最久沒穿的
            val warm = sky?.feels?.let { if (it >= 29) "熱" else if (it >= 23) "剛好" else if (it >= 17) "涼" else "冷" }
            val l = sets.sortedWith(compareBy<RecordEntity> { s -> val w = s.d("warm").split('、').filter { it.isNotBlank() }; if (warm == null || w.isEmpty()) 1 else if (warm in w) 0 else 2 }.thenByDescending { it.fav }.thenBy { it.at })
            if (l.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { SetCard(vm, l[seed % l.size], clothes) { scope.open("closet/sets") }; if (l.size > 1) NookButton("換一套", { seed++; SoundFx.play(Cue.HANGER) }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "refresh") }
            else LifaCard(onClick = { scope.open("closet") }) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("shirt", null, size = 34.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text("穿什麼", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("在衣櫃記一套穿起來開心的，這裡就會直接拿出來。") } } }
        }
        item(key = "bag") { LifaCard(accent = p.star) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("包包", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); Text("${packed.count { it in items }}/${items.size}", style = MaterialTheme.typography.titleMedium, fontFamily = Fredoka, color = p.ink2) }
            Row(Modifier.sideScroll(edge = 16.dp).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { KITS.forEach { (k, n, _) -> Chip(n, kit == k, { SoundFx.play(Cue.PICK); set("kit" to k) }) } }
            DragGrid(items, { it }, { l -> vm.exec { save(bag.copy(body = l.filter { it in base }.joinToString("\n"))); if (kit.isNotBlank()) save(more.copy(body = l.filter { it in extra }.joinToString("\n"))) } }, Modifier.padding(top = 10.dp), columns = 2, gap = 8.dp, menuTitle = { it }, menu = { x -> listOf(QuickItem("以後都不用帶", "x") { if (x in base) vm.save(bag.copy(body = (base - x).joinToString("\n"))) else vm.save(more.copy(body = (extra - x).joinToString("\n"))) }) }) { x, _ ->
                val on = x in packed; Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(if (on) p.mix(p.leaf, 0.42f) else p.surface).clickable { SoundFx.play(if (on) Cue.UNCHECK else Cue.BASKET); set("in" to (if (on) packed - x else packed + x).joinToString("\n")) }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (on) "check" else if (x in extra) "sparkle" else "bag", null, size = 18.dp, tint = if (on) p.ink else p.ink3); Text("  $x", style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("每次都帶", { adding = "base" }, kind = ButtonKind.SOFT, icon = "plus", small = true); if (kit.isNotBlank()) NookButton("只有${more.title}才帶", { adding = "kit" }, kind = ButtonKind.SOFT, icon = "plus", small = true) }
        } }
        if (!out) item(key = "go") { NookButton(if (items.all { it in packed }) "都帶了，出門" else "就這樣，出門", { last = true; SoundFx.play(Cue.OPEN) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "door", big = true, cue = Cue.DOOR) }
        if (trips.isNotEmpty()) { item(key = "th") { SectionHeader("出門過的") }; trips.forEach { t -> item(key = t.id) { ListRow(t.title, subtitle = listOf(TimeUtil.friendly(t.at), t.tag, if (t.num2 > 0) GameMath.formatNt(t.num2.toLong()) else "", t.body).filter { it.isNotBlank() }.joinToString("・"), icon = "door", trailing = { LifaIcon("x", "拿掉", Modifier.clip(CircleShape).clickable { vm.delete(t) }.padding(10.dp), size = 13.dp, tint = p.ink3) }) } } }
        item(key = "links") { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { NookButton("衣櫃", { scope.open("closet") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "shirt"); NookButton("人際", { scope.open("people") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "chat") } }
    }
    if (people) TeaSheet({ people = false }) { Text("跟誰一起？", style = MaterialTheme.typography.titleLarge, color = p.ink); if (friends.isEmpty()) Hint("還沒有朋友小卡。到人際寫一張，這裡就會帶出上次聊到哪裡。"); FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { friends.forEach { f -> Chip(f.title, f.id in who, { set("who" to (if (f.id in who) who - f.id else who + f.id).joinToString(",").ifBlank { "-" }) }) } }; NookButton("好了", { people = false }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF) }
    if (last) TeaSheet({ last = false }) {
        val ok = v("last").split(",").toSet(); Text("最後看一眼", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("看一樣點一樣。都看過了，路上就不用再想。")
        LAST.chunked(2).forEach { r -> Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { r.forEach { (ic, n) -> val on = ic in ok; Column(Modifier.weight(1f).clip(RoundedCornerShape(26.dp)).background(if (on) p.mix(p.leaf, 0.42f) else p.surface).clickable { SoundFx.play(Cue.CHECK); Haptics.tap(ctx); set("last" to (if (on) ok - ic else ok + ic).filter { it.isNotBlank() }.joinToString(",")) }.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon(if (on) "check" else ic, null, size = 40.dp); Text(n, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(top = 6.dp)) } } } }
        val miss = items.filter { it !in packed }; if (miss.isNotEmpty()) Hint("包包裡還沒勾的：" + miss.take(6).joinToString("、"), Modifier.padding(top = 12.dp))
        NookButton("出門了", { last = false; set("out" to "1", "at" to LocalTime.now().let { "%02d:%02d".format(it.hour, it.minute) }); SoundFx.play(Cue.DOOR); Haptics.success(ctx) }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "door", big = true, cue = Cue.DOOR)
    }
    if (back) TeaSheet({ back = false }) {
        var feel by remember { mutableStateOf("") }; var pow by remember { mutableIntStateOf((cost / 14f).toInt().coerceIn(1, 5)) }; var money by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }
        Text("歡迎回家", style = MaterialTheme.typography.titleLarge, color = p.ink); Text("現在覺得", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp)); Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { FEEL.forEach { (n, c) -> Box(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(p.mix(hexColor(c), if (feel == n) 0.6f else 0.2f)).clickable { feel = n; SoundFx.play(Cue.PICK) }.padding(vertical = 14.dp), contentAlignment = Alignment.Center) { Text(n, style = MaterialTheme.typography.labelLarge, color = p.ink) } } }
        Text("花掉幾格電量", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)); Cells(pow) { pow = it }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { TeaField(money, { money = it.filter { c -> c.isDigit() } }, "花了多少（可以空白）", Modifier.weight(1f)) }; TeaField(note, { note = it }, if (pals.isEmpty()) "想記一句嗎" else "聊了什麼（會寫進小卡）", Modifier.fillMaxWidth().padding(top = 8.dp), lines = 2)
        NookButton("收好", {
            val name = place?.title ?: ev?.first?.title ?: "樓下走走"; val now = TimeUtil.nowIso(); val spent = money.toLongOrNull() ?: 0; val r = place; val f = feel; val k = pow; val nt = note.trim(); val l = pals; val e = ev?.first
            vm.act(if (r == null) "出門走了一趟" else "去過${r.title}", "door") {
                r?.let { save(it.copy(until = today).with("times" to "${(it.d("times").toIntOrNull() ?: 0) + 1}")) }
                save(RecordEntity(TimeUtil.newId("tp"), "trip", name, nt, tag = f, num = k.toDouble(), num2 = spent.toDouble(), at = now, data = mapOf("place" to r?.id.orEmpty(), "ev" to e?.id.orEmpty(), "who" to l.joinToString(",") { it.id })))
                l.forEach { x -> save(RecordEntity(TimeUtil.newId("mt") + x.id.takeLast(3), "meet", x.title, nt, refId = x.id, tag = f, num = k.toDouble(), at = now, data = mapOf("where" to name))); if (nt.isNotBlank()) save(x.with("last" to nt, "ask" to "")) }
                if (spent > 0) addExpense(spent, name, "外出")
                setSocialBattery((bat - k * 14).coerceAtLeast(0)); kitDone("place", 120, "sk_body", 12, "body", name)
            }
            set("out" to "", "in" to "", "place" to "", "ev" to "", "who" to "", "kit" to "", "last" to ""); back = false
            LifaMessenger.banner(if (k >= 4) "辛苦了。接下來什麼都不用做。" else "回來就好。", "霖蘅", "fan")
        }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.STAR, icon = "home", big = true)
    }
}
