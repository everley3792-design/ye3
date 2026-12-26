// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/ChatParts.kt
package app.everley.lifaos.ui.screens.tea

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
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.screens.daily.recs
import java.time.LocalDateTime

/** 她現在在做什麼：每分鐘看一次 */
@Composable
internal fun rememberHerNow(vm: LifaViewModel): HerNow {
    val m = rememberMinute(); val dates = vm.recs(HerRec.DATE)
    val sky by app.everley.lifaos.net.SkyStore.now.collectAsStateWithLifecycle()
    return remember(m, dates, sky?.at) { HerClock.at(m, dates) }
}
@Composable
internal fun rememberHerMeta(vm: LifaViewModel): HerMeta { val l = vm.recs("meta"); return remember(l) { HerMeta(l.firstOrNull { it.id == HER_META } ?: RecordEntity(HER_META, "meta")) } }

internal fun HerNow.color(p: app.everley.lifaos.ui.theme.LifaPalette): Color = if (asleep) p.indigo else when (busy) { 0 -> p.leaf; 1 -> p.star; else -> p.coral }
internal fun HerNow.word(): String = if (date != null) "跟你在一起" else if (asleep) "睡著了" else when (busy) { 0 -> "有空"; 1 -> "在外面，回得慢一點"; else -> "手上有事，晚點回" }

/** 邀約卡：約好、進行中、變成回憶，都在同一張上。 */
@Composable
internal fun DateCard(d: TeaData, id: String) {
    val p = LifaTheme.colors
    val r = d.vm.recs(HerRec.DATE).firstOrNull { it.id == id } ?: return
    val i = LifeBook.pack.invites.firstOrNull { it.id == r.refId } ?: return
    val art = LifeBook.pack.byId[i.act]?.art ?: "tea_two"
    val her = LocalCast.current.her
    val c = LocalContext.current
    var pick by remember { mutableStateOf(false) }
    fun reply(ok: Boolean, t: LocalDateTime?) = d.vm.exec {
        save(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.ME, if (!ok) "改天好不好" else if (t == null) "好，現在就去" else "好。${t.monthValue}/${t.dayOfMonth} ${"%02d:%02d".format(t.hour, t.minute)} 見", at = TimeUtil.nowIso(), asId = d.who.tea.id))
        val say = answerDate(id, ok, t); delay(1600)
        save(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, say, source = "life", at = TimeUtil.nowIso())); SoundFx.play(Cue.MSG_IN)
        if (ok && t == null) { delay(2200); save(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, i.go, source = "life", at = TimeUtil.nowIso())) }
        app.everley.lifaos.worker.HerAlarm.schedule(c)
    }
    if (pick) WhenSheet({ pick = false }) { t -> pick = false; reply(true, t) }
    Column(Modifier.width(272.dp).clip(RoundedCornerShape(26.dp)).background(p.surface)) {
        Box { Pic("art:$art", Modifier.fillMaxWidth().height(118.dp), edge = 480); TagChip(when (r.state) { "asked" -> "想約你"; "yes" -> "約好了"; "going" -> "進行中"; "done" -> "回憶"; else -> "改天" }, Modifier.padding(10.dp), icon = i.icon, accent = when (r.state) { "going" -> p.leaf; "done" -> p.sakura; else -> her.color }) }
        Column(Modifier.padding(14.dp)) {
            Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
            Hint(when (r.state) { "yes" -> "${i.place}・${TimeUtil.friendly(r.at)}"; "done" -> "${i.place}・待了 ${r.num2.toInt()} 分鐘"; else -> "${i.place}・大約 ${r.num.toInt()} 分鐘" })
            when (r.state) {
                "asked" -> Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    NookButton("好，現在就去", { reply(true, null) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, small = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { NookButton("選個時間", { pick = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "clock", small = true); NookButton("改天", { reply(false, null) }, Modifier.weight(1f), kind = ButtonKind.GHOST, small = true) }
                }
                "going" -> NookButton("去找她", { d.nav.go("date/$id") }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, small = true)
                "yes" -> NookButton("提早出發", { d.vm.exec { database.recordDao().getById(id)?.let { save(it.copy(state = "going", at = TimeUtil.nowIso())) }; app.everley.lifaos.worker.HerAlarm.schedule(c) }; d.nav.go("date/$id") }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, small = true)
                "done" -> NookButton("翻開這天", { d.nav.go("date/$id") }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.GHOST, small = true)
            }
        }
    }
}

@Composable
internal fun WhenSheet(onClose: () -> Unit, onPick: (LocalDateTime) -> Unit) {
    val now = remember { LocalDateTime.now() }
    var day by remember { mutableStateOf<java.time.LocalDate?>(null) }
    if (day == null) DatePick(now.toLocalDate(), onClose, title = "哪一天", min = now.toLocalDate()) { day = it }
    else TimePick(now.toLocalTime().plusHours(1).withMinute(0), onClose, title = "幾點") { t -> onPick(day!!.atTime(t).let { if (it <= now) it.plusDays(1) else it }) }
}

/** 約她：十六件可以一起做的事，現在或選時間；也可以自己寫一件。 */
@Composable
internal fun InviteSheet(d: TeaData, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val c = LocalContext.current
    var sel by remember { mutableStateOf<HerInvite?>(null) }
    var own by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf(false) }
    fun go(i: HerInvite, t: LocalDateTime?) {
        val title = own.trim().ifBlank { i.name }
        d.vm.exec {
            save(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.ME, if (t == null) "要不要一起${title.removePrefix("一起")}？現在。" else "${t.monthValue}/${t.dayOfMonth} ${"%02d:%02d".format(t.hour, t.minute)}，要不要一起${title.removePrefix("一起")}？", at = TimeUtil.nowIso(), asId = d.who.tea.id))
            delay(2100); save(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, i.yes, source = "life", at = TimeUtil.nowIso())); SoundFx.play(Cue.MSG_IN)
            val r = askHer(i, t, title); delay(900)
            save(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, "", postId = "date:${r.id}", source = "life", at = TimeUtil.nowIso()))
            app.everley.lifaos.worker.HerAlarm.schedule(c)
        }
        onClose()
    }
    if (pick) WhenSheet({ pick = false }) { t -> pick = false; sel?.let { go(it, t) } }
    TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth()) {
            Text("想一起做什麼", style = MaterialTheme.typography.titleLarge, color = p.ink)
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { LifeBook.pack.invites.forEach { i -> Chip(i.name, sel?.id == i.id, { sel = i }, icon = i.icon) } }
            TeaField(own, { own = it }, "或自己寫一件（選一個最像的當地點）", Modifier.fillMaxWidth().padding(vertical = 12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("現在", { sel?.let { go(it, null) } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "leaf", enabled = sel != null)
                NookButton("選時間", { pick = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "calendar", enabled = sel != null)
            }
            Hint("選了時間會放進日曆。到了那個時候，她會先傳訊息給你。", Modifier.padding(top = 8.dp))
        }
    }
}

/** 正在一起／那天的回憶 */
@Composable
internal fun DatePage(d: TeaData, id: String) {
    val p = LifaTheme.colors
    val c = LocalContext.current
    val her = LocalCast.current.her
    val r = d.vm.recs(HerRec.DATE).firstOrNull { it.id == id }
    val i = LifeBook.pack.invites.firstOrNull { it.id == r?.refId }
    if (r == null || i == null) { TeaEmpty("leaf", "找不到這一天", ""); return }
    val a = LifeBook.pack.byId[i.act]
    val going = r.state == "going"
    val now = rememberNow(going, 1000)
    val left = ((TimeUtil.parse(r.at)?.toEpochMilli() ?: now) + (r.num * 60_000).toLong() - now).coerceAtLeast(0)
    LaunchedEffect(going, left == 0L) { if (going && left == 0L) d.vm.exec { endDate(id) } }
    val pics = rememberPhotoShot(4f / 3f) { ref -> d.vm.exec { database.recordDao().getById(id)?.let { save(it.copy(images = it.images + ref)) } } }
    Column(Modifier.fillMaxSize()) {
        TeaTop(r.title, d, icon = i.icon)
        androidx.compose.foundation.lazy.LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(34.dp))) {
                    val z = rememberLoop(1f, 1.07f, 14_000)
                    Pic("art:" + (a?.art ?: "tea_two"), Modifier.fillMaxSize().graphicsLayer { scaleX = z.value; scaleY = z.value }, edge = 900)
                    Row(Modifier.align(Alignment.BottomStart).padding(14.dp).clip(RoundedCornerShape(50)).background(Color(0xE6FFFDF4)).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        FaceDot(her, 38.dp); FaceDot(LocalCast.current.me, 38.dp, Modifier.offset(x = (-8).dp)); Text(if (going) "還有 ${TimeUtil.mmss(left)}" else TimeUtil.friendly(r.at), style = MaterialTheme.typography.titleSmall, color = Color(0xFF5B4636), modifier = Modifier.padding(end = 12.dp))
                    }
                }
            }
            if (going) {
                item {
                    var k by remember { mutableIntStateOf(0) }
                    val say = remember { (listOf(i.go) + a?.say.orEmpty().map { "（$it）" } + a?.story.orEmpty() + a?.post.orEmpty()).distinct() }
                    LaunchedEffect(Unit) { while (true) { delay(45_000); k++ } }
                    LifaCard(accent = her.color, onClick = { k++; SoundFx.play(Cue.SOFT) }) { Crossfade(say[k % say.size], label = "say") { Text(it, style = MaterialTheme.typography.titleMedium.copy(lineHeight = 28.sp), color = p.ink) }; Hint("碰一下，聽她說下一句") }
                }
                item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("拍一張", pics, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "camera"); NookButton("今天到這裡", { d.vm.exec { endDate(id) } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check") } }
                when (i.id) { "draw" -> "art" to "去畫畫"; "study" -> "vocab" to "開單字卡"; "tarot" -> "tarot" to "去抽牌"; "trpg" -> "dice" to "打開骰桌"; "tea" , "cook" -> "food" to "看看吃什麼"; "night" -> "sats" to "睡前流程"; "library" -> "books" to "打開書架"; else -> null }?.let { (app, t) -> item { NookButton(t, { d.openApp(app) }, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = i.icon) } }
            } else {
                if (r.images.isNotEmpty()) item { PhotoStrip(r.images, { l -> d.vm.save(r.copy(images = l)) }, size = 120.dp) }
                item {
                    var t by remember(r.id) { mutableStateOf(r.body) }
                    LifaCard { Text("想記得什麼", style = MaterialTheme.typography.titleMedium, color = p.ink); TeaField(t, { t = it }, "一句話就好", Modifier.fillMaxWidth().padding(vertical = 8.dp), lines = 3, background = p.surface2); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("存起來", { d.vm.save(r.copy(body = t.trim()), "這一天") }, Modifier.weight(1f), kind = ButtonKind.LEAF, small = true); NookButton("加照片", pics, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "camera", small = true) } }
                }
                item { LifaCard(accent = her.color) { Text("${her.name}：${i.done}", style = MaterialTheme.typography.bodyLarge, color = p.ink) } }
            }
        }
    }
}

/** 她的一天：從醒來到睡著，現在這一格亮著。 */
@Composable
internal fun HerDayPage(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    val now = rememberHerNow(d.vm)
    val m = rememberMinute()
    val spans = remember(m.toLocalDate()) { HerClock.spans(m.toLocalDate()) }
    val min = m.hour * 60 + m.minute
    val dates = d.vm.recs(HerRec.DATE).filter { it.state == "yes" && TimeUtil.dateOf(it.at) == m.toLocalDate() }
    fun hm(x: Int) = "%02d:%02d".format(x / 60 % 24, x % 60)
    val list = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = (spans.indexOfFirst { min in it.from until it.to } - 1).coerceAtLeast(0))
    Column(Modifier.fillMaxSize()) {
        TeaTop("${her.name}的一天", d, icon = "clock")
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp).clip(RoundedCornerShape(30.dp)).background(p.mix(her.color, 0.18f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box { FaceDot(her, 56.dp); Box(Modifier.align(Alignment.BottomEnd).size(16.dp).clip(CircleShape).background(p.surface).padding(3.dp).clip(CircleShape).background(now.color(p))) }
            Spacer(Modifier.width(12.dp)); Column { Text(now.line, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(now.word() + if (now.act.place.isNotBlank()) "・${now.act.place}" else "") }
        }
        androidx.compose.foundation.lazy.LazyColumn(state = list, contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 26.dp)) {
            items(spans.size) { i ->
                val s = spans[i]; val a = LifeBook.pack.byId[s.act] ?: return@items
                val on = min in s.from until s.to; val past = min >= s.to
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.Top) {
                    Text(hm(s.from), style = MaterialTheme.typography.labelLarge.copy(fontFamily = Fredoka), color = if (on) p.ink else p.ink3, modifier = Modifier.width(52.dp).padding(top = 12.dp))
                    Column(Modifier.width(26.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.width(4.dp).height(14.dp).background(if (i == 0) Color.Transparent else p.line2)); Box(Modifier.size(if (on) 18.dp else 12.dp).clip(CircleShape).background(if (on) p.sel2 else if (past) p.line2 else her.color)); Box(Modifier.width(4.dp).weight(1f).background(if (i == spans.lastIndex) Color.Transparent else p.line2))
                    }
                    Row(Modifier.weight(1f).padding(start = 8.dp, bottom = 10.dp).clip(RoundedCornerShape(24.dp)).background(if (on) p.mix(p.star, 0.4f) else p.surface).padding(10.dp).graphicsLayer { alpha = if (past) 0.62f else 1f }, verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon(a.icon, null, size = 30.dp); Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) { Text(a.name, style = MaterialTheme.typography.titleSmall, color = p.ink); if (a.place.isNotBlank() || on) Hint(if (on) now.line else a.place) }
                    }
                }
            }
            items(dates.size) { i -> val r = dates[i]; ListRow("和你${r.title}", subtitle = TimeUtil.friendly(r.at), icon = "heart", onClick = { d.nav.go("date/${r.id}") }) }
            item { Hint("天氣和假日會改變她的安排。你約她的事，永遠排在最前面。", Modifier.padding(top = 6.dp)) }
        }
    }
}
