// File: app/src/main/java/app/everley/lifaos/ui/screens/care/SafetyScreens.kt
package app.everley.lifaos.ui.screens.care

import app.everley.lifaos.ui.components.viewable
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.NoisePlayer
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.preferences.NoiseKind
import app.everley.lifaos.data.repository.boatLand
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.rememberLoop
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

const val SAFETY_ID = "safety_card"
private const val BOAT_ID = "boat_now"

private fun RecordEntity.lines(k: String) = d(k).lines().map { it.trim() }.filter { it.isNotBlank() }
private fun person(s: String): Pair<String, String> { val num = Regex("[0-9+][0-9\\-\\s()+]{2,}").find(s)?.value.orEmpty().trim(); return s.replace(num, "").trim(' ', '|', '｜', ':', '：', ',', '，').ifBlank { num } to num.filter { it.isDigit() || it == '+' } }

private fun sms(ctx: Context, num: String, body: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$num")).putExtra("sms_body", body).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { ShareOut.copy(ctx, body, "訊息") }
}

private class SafePart(val key: String, val title: String, val icon: String, val hint: String, val ideas: List<String>)

private val PARTS = listOf(
    SafePart("signs", "我開始不對勁的樣子", "eye", "一行一個。寫給還沒發現的自己看", listOf("不回任何人訊息", "睡不著，或一直睡", "東西吃不下", "一直想到以前的事", "覺得大家沒有我比較好")),
    SafePart("helps", "先做這個", "leaf", "不用很厲害，試過有一點用的就好", listOf("換到有人的房間", "洗把臉", "抱著 Momo 或 Lingo", "放一首熟的歌", "開斯普拉遁打一場", "跟霖蘅待十分鐘")),
    SafePart("places", "可以去的地方", "compass", "有光、有人、進得去的地方", listOf("便利商店坐著", "客廳", "圖書館", "朋友家", "急診室")),
    SafePart("safe", "讓身邊安全一點", "shield", "會讓自己更危險的東西，請信任的人先保管", listOf("請家人先幫我收著", "把那個東西拿出房間", "不要一個人待著", "今天先不喝酒")),
    SafePart("reasons", "想留下來的理由", "heart", "很小的也算", listOf("二十隻毛孩等我回家", "想看霖蘅畫的翠鳥變成鳥", "故事還沒寫完", "下一次新水彩", "住一次漂亮的飯店")),
)

/** 平安卡：狀態好的時候先寫好；情緒很低的時候，從上往下照著走。 */
@Composable
fun SafetyScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val rows = vm.rows("rec_safety") { it.recordDao().observeKind(Rec.SAFETY) }
    val c = rows.firstOrNull { it.id == SAFETY_ID } ?: RecordEntity(SAFETY_ID, Rec.SAFETY, title = "平安卡")
    var edit by remember { mutableStateOf<SafePart?>(null) }
    var people by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) co.launch { withContext(Dispatchers.IO) { PicStore.save(ctx, u) }?.let { vm.save(c.copy(images = c.images + it)) } } }
    val friends = c.lines("people").map { person(it) }
    val pros = c.lines("pros").map { person(it) }
    ScreenList {
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(p.mix(p.leaf, 0.22f)).padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("buoy", null, size = 50.dp); Spacer(Modifier.width(14.dp))
                    Column { Text("先不要一個人撐", style = MaterialTheme.typography.titleLarge, color = p.ink); Text("現在有危險，打 119 或 110，或去最近的急診。", style = MaterialTheme.typography.bodyMedium, color = p.ink2) }
                }
                NookButton("撥 1925（24 小時，免費）", { ShareOut.dial(ctx, "1925") }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "phone", big = true)
                (friends + pros).filter { it.second.isNotBlank() }.take(4).forEach { (n, num) ->
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("打給$n", { ShareOut.dial(ctx, num) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "phone")
                        NookButton("傳訊息", {
                            LifaMessenger.ask("要傳哪一句給$n？打開之後還可以改。", listOf("我現在很危險，有傷害自己的念頭，請打給我或過來陪我", "我今天狀態很差，可以陪我說說話嗎", "先不用"), who = "平安卡") { i -> if (i < 2) sms(ctx, num, if (i == 0) "我現在很危險，有傷害自己的念頭，請打給我或過來陪我。" else "我今天狀態很差，可以陪我說說話嗎？不用特別做什麼，在就好。") }
                        }, kind = ButtonKind.SOFT, icon = "send")
                    }
                }
            }
        }
        item { Hint(if (c.data.isEmpty()) "趁狀態好的時候，一格一格慢慢寫。只寫一行也有用。" else "照順序往下做。做一件就好，不用全部。") }
        PARTS.forEach { x ->
            item(key = x.key) {
                val l = c.lines(x.key)
                LifaCard(onClick = { edit = x }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon(x.icon, null, size = 28.dp); Spacer(Modifier.width(10.dp))
                        Text(x.title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                        LifaIcon("edit", "編輯", size = 18.dp, tint = p.ink3)
                    }
                    if (l.isEmpty()) Hint(x.hint, Modifier.padding(top = 4.dp)) else l.forEach { Text("・$it", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 5.dp)) }
                }
            }
            if (x.key == "helps") item(key = "people") {
                LifaCard(onClick = { people = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("two", null, size = 28.dp); Spacer(Modifier.width(10.dp)); Text("可以找的人", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); LifaIcon("edit", "編輯", size = 18.dp, tint = p.ink3) }
                    if (friends.isEmpty() && pros.isEmpty()) Hint("名字和電話，寫好之後上面會多出撥打鈕。", Modifier.padding(top = 4.dp)) else (friends + pros).forEach { Text("・${it.first}　${it.second}", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 5.dp)) }
                }
            }
        }
        item {
            Column {
                SectionHeader("看著他們") { NookButton("加照片", { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, kind = ButtonKind.GHOST, icon = "image", small = true) }
                if (c.images.isEmpty()) Hint("放幾張會讓你想留下來的照片。") else Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    c.images.forEach { ref -> Box { Pic(ref, Modifier.size(150.dp).clip(RoundedCornerShape(24.dp)).viewable(c.images, c.images.indexOf(ref)), edge = 480); IconCircleButton("x", "拿掉", { vm.save(c.copy(images = c.images - ref)) }, Modifier.align(Alignment.TopEnd).padding(6.dp), size = 32.dp) } }
                }
            }
        }
        item { NookButton("更多可以打的電話與資源", { scope.open("help") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "phone") }
        item { NookButton("去避難小島呼吸三分鐘", { scope.open("escape") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "umbrella") }
    }
    edit?.let { x -> PartSheet(x, c.lines(x.key), { edit = null }) { l -> vm.save(c.with(x.key to l.joinToString("\n")).copy(at = c.at.ifBlank { TimeUtil.nowIso() }), x.title); edit = null } }
    if (people) CrudSheet(
        "可以找的人", listOf(FieldSpec.Lines("people", "朋友、家人", hint = "一行一個，例如：阿姨 0912345678"), FieldSpec.Lines("pros", "醫師、診所、諮商所", hint = "一行一個，例如：回診的醫院 04-22334455")),
        mapOf("people" to c.lines("people"), "pros" to c.lines("pros")), onDismiss = { people = false }, icon = "two", isNew = false, note = "只存在這支手機和你自己的備份裡。",
        onSave = { v -> vm.save(c.with("people" to v.list("people").joinToString("\n"), "pros" to v.list("pros").joinToString("\n"))); null },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartSheet(x: SafePart, initial: List<String>, onDismiss: () -> Unit, onSave: (List<String>) -> Unit) {
    val p = LifaTheme.colors
    val dk = "safe:${x.title}"
    var t by app.everley.lifaos.ui.components.rememberDraft(dk, initial.joinToString("\n"))
    app.everley.lifaos.ui.screens.tea.TeaSheet(onDismiss) {
        Text(x.title, style = MaterialTheme.typography.titleLarge, color = p.ink)
        Hint(x.hint, Modifier.padding(top = 4.dp))
        app.everley.lifaos.ui.screens.tea.TeaField(t, { t = it }, "一行一個", Modifier.fillMaxWidth().padding(vertical = 12.dp), lines = 4)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { x.ideas.forEach { i -> Chip(i, i in t.lines(), { t = if (i in t.lines()) t.lines().filter { it != i }.joinToString("\n") else (t.trimEnd() + "\n" + i).trim() }) } }
        NookButton("收好", { app.everley.lifaos.ui.components.Drafts.clear(dk); onSave(t.lines().map { it.trim() }.filter { it.isNotBlank() }) }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check")
    }
}

// ───────────────────────────── 小船 ─────────────────────────────

private val WAVE_LINES = listOf(
    "那股感覺像浪。會變高，然後會退。", "現在不用決定今天要不要喝。只要先坐到對岸。", "手邊有沒有冰的東西？先喝那個。", "肩膀放下來。船會自己走。",
    "浪最高的時候，通常已經過了一半。", "你可以不說話。船上還有一個位子，霖蘅坐著。", "聽一下水聲。它沒有在催你。", "快到了。對岸的燈看得見了。",
)
private val SWAPS = listOf("無糖紅茶", "巧克力冰砂", "汽水", "冰開水", "酸梅汁", "優格飲")

/** 想喝一杯的時候：十五分鐘的小船。喝了也可以記，不歸零。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoatScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val metas = vm.rows("rec_meta") { it.recordDao().observeKind("meta") }
    val rides = vm.rows("rec_crave") { it.recordDao().observeKind(Rec.CRAVE) }
    val cfg = vm.rows("rec_safety") { it.recordDao().observeKind(Rec.SAFETY) }.firstOrNull { it.id == SAFETY_ID }
    val swaps = cfg?.lines("swaps").orEmpty().ifEmpty { SWAPS }
    val b = metas.firstOrNull { it.id == BOAT_ID }
    val t0 = b?.d("start")?.let { TimeUtil.parse(it)?.toEpochMilli() } ?: 0L
    var level by rememberSaveable { mutableFloatStateOf(6f) }
    var trigger by rememberSaveable { mutableStateOf("") }
    var end by rememberSaveable { mutableFloatStateOf(3f) }
    var early by rememberSaveable { mutableStateOf(false) }
    var editSwap by remember { mutableStateOf(false) }
    val now = rememberNow(t0 > 0, 1000)
    val f = if (t0 == 0L) 0f else ((now - t0) / (15 * 60_000f)).coerceIn(0f, 1f)
    // 手機放著也會叫你一聲；人在這裡看著就不用
    val ctx = LocalContext.current
    fun bell() = app.everley.lifaos.worker.PingReceiver.at(ctx, "boat", System.currentTimeMillis() + 15 * 60_000L, "靠岸了", "十五分鐘到了。浪現在多高？", "boat")
    androidx.compose.runtime.LaunchedEffect(f >= 1f, early) { if (f >= 1f || early) app.everley.lifaos.worker.PingReceiver.cancel(ctx, "boat") }
    fun land(result: String) {
        NoisePlayer.stop()
        val s = b?.num?.toInt() ?: level.toInt(); val e = end.toInt(); val tr = b?.title.orEmpty()
        vm.act("小船", "boat") { save(RecordEntity(BOAT_ID, "meta")); boatLand(s, e, result, tr, "") }
        early = false
        LifaMessenger.say(when (result) { "passed" -> "到岸了。浪退了，你還在。"; "still" -> "還在也沒關係，浪有時候一波接一波。再坐一趟，或去平安卡找個人說話。"; else -> "謝謝你記下來。沒有什麼要歸零的，之前坐過的船都還算數。先喝一大杯水，今天早點休息。" }, who = "小船")
        if (result == "still") bell() else app.everley.lifaos.worker.PingReceiver.cancel(ctx, "boat")
        if (result == "still") vm.exec { save(RecordEntity(BOAT_ID, "meta", title = tr, num = e.toDouble()).with("start" to TimeUtil.nowIso())) }
    }
    ScreenList {
        item(key = "sea") { SeaScene(f, t0 > 0, Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(36.dp))) }
        if (t0 == 0L) {
            item {
                LifaCard {
                    Text("現在有多想喝？", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Slider(level, { level = it; app.everley.lifaos.audio.SoundFx.slide(it / 10f) }, valueRange = 0f..10f, steps = 9, colors = SliderDefaults.colors(thumbColor = p.ice, activeTrackColor = p.ice))
                    Row { Text("一點點", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.weight(1f)); Text("${level.toInt()}", style = MaterialTheme.typography.titleMedium, color = p.ink); Text("很想很想", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End) }
                    Text("剛剛發生了什麼？（可以不選）", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { listOf("無聊", "難過", "焦慮", "生氣", "睡不著", "身邊有酒", "想慶祝", "說不上來").forEach { x -> Chip(x, trigger == x, { trigger = if (trigger == x) "" else x }) } }
                    NookButton("上船，坐十五分鐘", {
                        SoundFx.play(Cue.OPEN); NoisePlayer.play(NoiseKind.STREAM); bell()
                        vm.exec { save(RecordEntity(BOAT_ID, "meta", title = trigger, num = level.toDouble()).with("start" to TimeUtil.nowIso())) }
                    }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.PRIMARY, icon = "boat", big = true)
                }
            }
        } else if (f < 1f && !early) {
            item {
                LifaCard(accent = p.ice) {
                    Text(WAVE_LINES[(f * WAVE_LINES.size).toInt().coerceIn(0, WAVE_LINES.lastIndex)], style = MaterialTheme.typography.titleLarge, color = p.ink)
                    Text("離對岸還有 ${TimeUtil.mmss((15 * 60_000L - (now - t0)).coerceAtLeast(0))}", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 8.dp))
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("跟霖蘅說話", { scope.open("tea/chat") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "chat")
                        NookButton("已經退了", { early = true; end = 1f }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "check")
                    }
                }
            }
        } else item {
            LifaCard(accent = p.leaf) {
                Text("靠岸了。浪現在多高？", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Slider(end, { end = it; app.everley.lifaos.audio.SoundFx.slide(it / 10f) }, valueRange = 0f..10f, steps = 9, colors = SliderDefaults.colors(thumbColor = p.leaf, activeTrackColor = p.leaf))
                Text("上船時 ${b?.num?.toInt() ?: 0}，現在 ${end.toInt()}", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
                NookButton("退了，下船", { land("passed") }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "check")
                NookButton("還在，再坐一趟", { land("still") }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "boat")
                NookButton("我喝了", { land("drank") }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST)
            }
        }
        item {
            LifaCard {
                Row(verticalAlignment = Alignment.CenterVertically) { Text("先喝這個", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton("改清單", { editSwap = true }, kind = ButtonKind.GHOST, icon = "edit", small = true) }
                FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { swaps.forEach { s -> Chip(s, false, { SoundFx.play(Cue.POP); LifaMessenger.banner("$s，慢慢喝", "小船", "cup") }) } }
            }
        }
        if (rides.isNotEmpty()) {
            item { SectionHeader("坐過 ${rides.size} 趟・${rides.count { it.state == "passed" }} 次浪自己退了") }
            rides.take(12).forEach { r -> item(key = r.id) { ListRow(when (r.state) { "passed" -> "浪退了"; "still" -> "再坐了一趟"; else -> "喝了，也記下來" }, subtitle = TimeUtil.friendly(r.at) + (if (r.title.isNotBlank()) "・${r.title}" else "") + "・${r.num.toInt()} → ${r.num2.toInt()}", icon = if (r.state == "passed") "boat" else if (r.state == "still") "swirl" else "drop", trailing = { IconCircleButton("x", "拿掉", { vm.delete(r) }, size = 34.dp, background = Color.Transparent, tint = p.ink3) }) } }
        }
        item {
            LifaCard {
                Text("要知道的一件事", style = MaterialTheme.typography.titleSmall, color = p.ink)
                Text("如果最近幾乎每天都喝，突然全部停掉，身體可能會發抖、冒汗、心跳很快、噁心，嚴重時會抽搐或意識不清。有這些狀況請馬上就醫；想減量也先跟醫師討論步驟。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
                NookButton("酒癮治療補助", { scope.open("help") }, Modifier.padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "phone", small = true)
            }
        }
    }
    if (editSwap) CrudSheet("替代清單", listOf(FieldSpec.Lines("l", "想喝酒的時候，可以先喝", hint = "一行一個")), mapOf("l" to swaps), onDismiss = { editSwap = false }, icon = "cup", isNew = false,
        onSave = { v -> val c = cfg ?: RecordEntity(SAFETY_ID, Rec.SAFETY, title = "平安卡"); vm.save(c.with("swaps" to v.list("l").joinToString("\n"))); null })
}

/** 海面：天色隨著進度從傍晚變亮，小船從左岸慢慢漂到右岸。 */
@Composable
private fun SeaScene(f: Float, going: Boolean, modifier: Modifier) {
    val w1 = rememberLoop(0f, 1f, 5200, reverse = false, linear = true)
    val p = LifaTheme.colors
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val a = Color(0xFF6F7FC4); val b = Color(0xFFF7B79A); val c = Color(0xFF9ADCEB); val d = Color(0xFFFFF1C4)
        fun lerp(x: Color, y: Color, t: Float) = androidx.compose.ui.graphics.lerp(x, y, t)
        drawRect(Brush.verticalGradient(listOf(lerp(a, c, f), lerp(b, d, f))))
        drawCircle(Color(0xFFFFE9A8), h * 0.09f, Offset(w * 0.78f, h * (0.5f - 0.26f * f)))
        // 兩岸
        drawOval(Color(0xFF8DBB74), Offset(-w * 0.16f, h * 0.5f), Size(w * 0.3f, h * 0.26f))
        drawOval(Color(0xFF7FB06B), Offset(w * 0.86f, h * 0.48f), Size(w * 0.34f, h * 0.3f))
        drawRect(Color(0xFFFFFDF4), Offset(w * 0.93f, h * 0.36f), Size(w * 0.045f, h * 0.16f)); drawCircle(Color(0xFFFFD65E), h * 0.026f, Offset(w * 0.952f, h * 0.34f))
        fun wave(y: Float, amp: Float, k: Int, sp: Float, col: Color) {
            val path = Path().apply { moveTo(0f, h); lineTo(0f, y); for (i in 0..48) { val x = w * i / 48f; lineTo(x, y + sin((i / 48f * k + w1.value * sp) * 2 * PI).toFloat() * amp) }; lineTo(w, h); close() }
            drawPath(path, col)
        }
        val high = 1f - f * 0.72f
        wave(h * 0.60f, h * 0.026f * high, 3, 1f, Color(0xFF7CC4DE))
        val bx = w * (0.13f + 0.72f * f); val by = h * 0.665f + sin((w1.value * 2 + f * 3) * 2 * PI).toFloat() * h * 0.018f * high
        translate(bx, by) {
            rotate(sin(w1.value * 4 * PI).toFloat() * 5f * high, Offset.Zero) {
                val s = h * 0.0042f
                drawPath(Path().apply { moveTo(-30 * s, 0f); lineTo(30 * s, 0f); lineTo(21 * s, 15 * s); lineTo(-20 * s, 15 * s); close() }, Color(0xFFB9824A))
                drawRect(Color(0xFF8A5C32), Offset(-1.2f * s, -38 * s), Size(2.4f * s, 38 * s))
                drawPath(Path().apply { moveTo(2 * s, -36 * s); lineTo(24 * s, -8 * s); lineTo(2 * s, -8 * s); close() }, Color(0xFFFFFDF4))
                drawPath(Path().apply { moveTo(-3 * s, -30 * s); lineTo(-17 * s, -8 * s); lineTo(-3 * s, -8 * s); close() }, Color(0xFF9ED9CE))
            }
        }
        wave(h * 0.74f, h * 0.034f * high, 2, 1f, Color(0xFF5FB0D2))
        wave(h * 0.87f, h * 0.03f * high, 3, 2f, Color(0xFF4A9CC4))
        if (!going) drawRect(p.surface.copy(alpha = 0.06f))
    }
}

// ───────────────────────────── 資源 ─────────────────────────────

private class HelpCard(val title: String, val tel: String, val gives: String, val know: String, val hours: String, val checked: String = "2026-12-25", val icon: String = "phone")

private val HELP = listOf(
    HelpCard("1925 安心專線", "1925", "很難受的時候，有人聽。", "衛福部的專線，免費。不用準備要說什麼，沉默也可以。", "24 小時", icon = "heart"),
    HelpCard("1995 生命線", "1995", "想說話、想有人陪的時候。", "打不進去就先打 1925，或隔幾分鐘再打一次。", "24 小時", icon = "chat"),
    HelpCard("1980 張老師", "1980", "家庭、感情、對未來的煩惱。", "中午和傍晚會休息。", "週一到週六 9:00–21:30，週日 9:00–17:00", icon = "chat"),
    HelpCard("113 保護專線", "113", "家裡有人讓你害怕、受傷，或你擔心家人的安全。", "免付費，可以匿名。正在發生危險就打 110。", "24 小時", icon = "shield"),
    HelpCard("1957 福利諮詢專線", "1957", "急難紓困、低收與中低收、各種補助怎麼申請。", "家裡主要賺錢的人失蹤或沒辦法工作、生活陷入困境，就在急難紓困的範圍，核定後是 1 到 3 萬元。可以直接說：「家裡的收入中斷了，想問急難紓困怎麼申請。」", "每天 8:00–22:00", icon = "wallet"),
    HelpCard("15–45 歲心理健康支持方案", "", "每年 3 次免費的心理諮商。", "直接跟合作的醫院、診所或諮商所預約，帶健保卡和身分證。衛福部 2026 年 12 月說 2027 年打算繼續，年齡還會往下放寬到 12 歲，開始的日子要等公告。合作名單到衛福部心理健康司網站搜尋「心理健康支持方案」。", "照各機構時間", checked = "2026-12-26", icon = "leaf"),
    HelpCard("酒癮治療費用補助", "", "健保沒有給付的酒癮治療費用。", "2026 年每人最高 4 萬元，要有低收、中低收或經濟困難的證明，由治療機構幫忙申請。先掛身心科或成癮科，跟醫師說想減酒，問有沒有這個補助。", "照各醫院門診", icon = "cup"),
    HelpCard("高中學力鑑定考試", "", "不用回學校，也能拿到高中同等學力。", "滿 20 歲可以報考普通型，免報名費，一次考不完可以分科累積。2026 年是 8 月報名、10 月考試，2027 年的日期要等教育部公告。", "一年一次", icon = "school"),
)

/** 真的能用的資源：每張卡都能撥打，或先抄下來。 */
@Composable
fun HelpScreen(scope: AppScope) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    ScreenList {
        item { Hint("有危險的時候：119（救護）、110（報案）。這裡的內容查證於 2026 年 12 月下旬，日期和金額可能會變，打電話時再問一次最準。") }
        HELP.forEach { h ->
            item(key = h.title) {
                LifaCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon(h.icon, null, size = 38.dp); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Text(h.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(h.hours, style = MaterialTheme.typography.labelMedium, color = p.inkOf(p.leaf)) }
                    }
                    Text(h.gives, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp))
                    Text(h.know, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
                    Text("${h.checked.replace('-', '/')} 查的", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.padding(top = 6.dp))
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (h.tel.isNotBlank()) NookButton("撥打 ${h.tel}", { ShareOut.dial(ctx, h.tel) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "phone")
                        NookButton("先抄下來", { ShareOut.copy(ctx, listOf(h.title, h.tel, h.hours, h.gives, h.know).filter { it.isNotBlank() }.joinToString("\n"), "資源") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "memo")
                    }
                }
            }
        }
        item { NookButton("打開我的平安卡", { scope.open("safety") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "buoy") }
    }
}
