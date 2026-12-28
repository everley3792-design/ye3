// File: app/src/main/java/app/everley/lifaos/ui/screens/island/RoomView.kt
package app.everley.lifaos.ui.screens.island

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.RoomCatalog
import app.everley.lifaos.data.content.WindowLines
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.roomSet
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.art.SvgArt
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

val ROOM_WEATHER = listOf(
    ChipOption("auto", "照今天", "calendar"), ChipOption("sun", "晴天", "sun"), ChipOption("cloud", "多雲", "cloud"), ChipOption("rain", "下雨", "rain"),
    ChipOption("storm", "雷雨", "storm"), ChipOption("snow", "下雪", "snow"), ChipOption("fog", "起霧", "wind"), ChipOption("star", "星空", "star"),
)
val ROOM_SEASON = listOf(ChipOption("auto", "照現在", "calendar"), ChipOption("spring", "春", "flower"), ChipOption("summer", "夏", "popsicle"), ChipOption("autumn", "秋", "leaf"), ChipOption("winter", "冬", "snow"))

/** 「照今天」：先看你在日曆貼的心情天氣，沒貼就照季節。 */
fun roomWeather(set: String, mood: String, season: String): String = when {
    set.isNotBlank() && set != "auto" -> set
    mood == "sunny" || mood == "rainbow" -> "sun"; mood == "cloudy" -> "cloud"; mood == "rainy" -> "rain"; mood == "storm" -> "storm"; mood == "moon" -> "star"
    else -> when ((TimeUtil.today().toEpochDay() % 5).toInt()) { 0 -> "cloud"; 1 -> if (season == "winter") "snow" else "sun"; 2 -> if (season == "summer") "sun" else "cloud"; 3 -> if (season == "spring") "rain" else "sun"; else -> "sun" }
}

private fun h(i: Int, k: Int): Float { val x = sin(i * 12.9898f + k * 78.233f) * 43758.547f; return abs(x - x.toInt()) }

/** 窗外：依時間換天色，依季節換樹和草地，依天氣下雨下雪。裝飾動畫走共用時鐘，低刺激時靜止。 */
@Composable
fun WindowScene(weather: String, season: String, modifier: Modifier = Modifier) {
    val now = remember { LocalTime.now() }
    val hr = now.hour + now.minute / 60f
    val anim = LifaTheme.motion.enabled
    val clock = app.everley.lifaos.ui.components.idleTime()
    Canvas(modifier) {
        val t = if (anim) (clock.longValue % 3_600_000L) / 1000f else 0f
        view(weather, season, hr, t)
    }
}

private fun DrawScope.view(weather: String, season: String, hr: Float, t: Float) {
    val w = size.width; val hh = size.height
    val night = hr < 5f || hr >= 18.6f || weather == "star"
    val (a0, b0) = when {
        night -> Color(0xFF26305A) to Color(0xFF6A72A8)
        hr < 7f -> Color(0xFFFFCFB2) to Color(0xFFFFEFD2)
        hr >= 17f -> Color(0xFFF39C86) to Color(0xFFFFDBA6)
        else -> Color(0xFF8FD8F1) to Color(0xFFE2F6F4)
    }
    val grey = when (weather) { "rain", "storm", "fog" -> 0.62f; "cloud" -> 0.28f; "snow" -> 0.45f; else -> 0f }
    val g1 = if (night) Color(0xFF3B4460) else if (weather == "storm") Color(0xFF7C8DA2) else Color(0xFFB4C7D0)
    val g2 = if (night) Color(0xFF6E7793) else Color(0xFFE6EDEC)
    drawRect(Brush.verticalGradient(listOf(lerp(a0, g1, grey), lerp(b0, g2, grey))))
    // 日月星
    if (night && weather !in setOf("rain", "storm", "fog", "cloud")) {
        for (i in 0 until if (weather == "star") 46 else 20) { val tw = 0.55f + 0.45f * sin(t * (0.6f + h(i, 3)) + i); drawCircle(Color.White.copy(alpha = tw), w * (0.004f + 0.006f * h(i, 2)), Offset(w * h(i, 0), hh * 0.62f * h(i, 1))) }
        drawCircle(Color(0x44FFF1C2), w * 0.13f, Offset(w * 0.74f, hh * 0.24f)); drawCircle(Color(0xFFFFF1C2), w * 0.075f, Offset(w * 0.74f, hh * 0.24f))
    } else if (!night && weather in setOf("sun", "cloud", "snow")) {
        val f = ((hr - 5f) / 13.6f).coerceIn(0f, 1f)
        val o = Offset(w * (0.12f + 0.76f * f), hh * (0.46f - 0.32f * sin(f * PI).toFloat()))
        drawCircle(Color(0x55FFF3B8), w * 0.16f, o); drawCircle(Color(0xFFFFD96A), w * 0.075f, o)
    }
    // 雲
    val clouds = when (weather) { "cloud", "rain", "storm" -> 4; "sun", "snow" -> 2; else -> 0 }
    val cc = if (night) Color(0xFF8A92B8) else if (weather == "storm") Color(0xFF6F7F94) else Color.White
    for (i in 0 until clouds) {
        val sp = 0.006f + 0.004f * h(i, 7)
        val x = ((h(i, 5) + t * sp) % 1.3f - 0.15f) * w; val y = hh * (0.10f + 0.22f * h(i, 6)); val r = w * (0.055f + 0.03f * h(i, 8))
        val c = cc.copy(alpha = if (weather == "sun") 0.85f else 0.94f)
        drawCircle(c, r, Offset(x, y)); drawCircle(c, r * 0.8f, Offset(x + r * 1.1f, y + r * 0.2f)); drawCircle(c, r * 0.7f, Offset(x - r * 1.05f, y + r * 0.25f)); drawRoundRect(c, Offset(x - r * 1.7f, y + r * 0.15f), Size(r * 3.5f, r * 0.85f), CornerRadius(r))
    }
    // 遠山、湖、草地
    val dim = if (night) 0.45f else 0f
    fun n(c: Color) = lerp(c, Color(0xFF2B3360), dim)
    val far = n(when (season) { "winter" -> Color(0xFFD5E2EA); "autumn" -> Color(0xFFD9B98A); "spring" -> Color(0xFFB9DDB0); else -> Color(0xFF9CCB88) })
    val near = n(when (season) { "winter" -> Color(0xFFF2F7F9); "autumn" -> Color(0xFFE3B565); "spring" -> Color(0xFFA5D68A); else -> Color(0xFF7FBF6C) })
    drawPath(Path().apply { moveTo(0f, hh * 0.66f); quadraticTo(w * 0.22f, hh * 0.46f, w * 0.48f, hh * 0.62f); quadraticTo(w * 0.74f, hh * 0.48f, w, hh * 0.6f); lineTo(w, hh); lineTo(0f, hh); close() }, far)
    // 學校的鐘樓：在山坡上，時針分針照真的時間走，晚上鐘面和小窗會亮
    val bx = w * 0.63f; val by = hh * 0.63f; val bw = w * 0.07f; val stone = n(if (season == "winter") Color(0xFFE4DED6) else Color(0xFFD9C3A5)); val roof = n(Color(0xFF6E8F86)); val lit = if (night) Color(0xFFFFE2A0) else Color(0xFFFFFBF0)
    drawRect(stone, Offset(bx - bw * 2.4f, by - hh * 0.07f), Size(bw * 1.95f, hh * 0.09f)); drawPath(Path().apply { moveTo(bx - bw * 2.6f, by - hh * 0.068f); lineTo(bx - bw * 1.4f, by - hh * 0.115f); lineTo(bx - bw * 0.4f, by - hh * 0.068f); close() }, roof)
    for (i in 0 until 3) drawRoundRect(if (night && i != 1) lit else n(Color(0xFF8AA0A6)), Offset(bx - bw * (2.15f - 0.55f * i), by - hh * 0.045f), Size(bw * 0.28f, hh * 0.035f), CornerRadius(bw * 0.14f))
    drawRect(stone, Offset(bx - bw / 2, by - hh * 0.22f), Size(bw, hh * 0.24f)); drawPath(Path().apply { moveTo(bx - bw * 0.68f, by - hh * 0.217f); lineTo(bx, by - hh * 0.32f); lineTo(bx + bw * 0.68f, by - hh * 0.217f); close() }, roof)
    val dial = Offset(bx, by - hh * 0.165f); val dr = bw * 0.36f; if (night) drawCircle(Color(0x44FFE2A0), dr * 1.9f, dial); drawCircle(n(Color(0xFF7A6248)), dr * 1.16f, dial); drawCircle(lit, dr, dial)
    fun hand(turn: Float, len: Float, wide: Float) { val a = (turn * 2f - 0.5f) * PI.toFloat(); drawLine(Color(0xFF4A3B28), dial, Offset(dial.x + kotlin.math.cos(a) * dr * len, dial.y + sin(a) * dr * len), dr * wide, StrokeCap.Round) }
    hand((hr % 12f) / 12f, 0.5f, 0.17f); hand(hr % 1f, 0.78f, 0.12f)
    drawRoundRect(if (night) lit else n(Color(0xFF8AA0A6)), Offset(bx - bw * 0.14f, by - hh * 0.08f), Size(bw * 0.28f, hh * 0.05f), CornerRadius(bw * 0.14f))
    drawRect(n(if (season == "winter") Color(0xFFCFE3EE) else Color(0xFF8CCBDB)), Offset(0f, hh * 0.68f), Size(w, hh * 0.12f))
    for (i in 0 until 5) { val x = ((h(i, 11) + t * 0.012f) % 1f) * w; drawLine(Color.White.copy(alpha = 0.65f), Offset(x, hh * (0.70f + 0.02f * i)), Offset(x + w * 0.09f, hh * (0.70f + 0.02f * i)), hh * 0.007f, StrokeCap.Round) }
    // 湖邊那隻白的
    if (weather != "storm") { val hx = w * 0.30f; val hy = hh * 0.72f; val s = hh * 0.055f
        drawLine(Color(0xFF5A6A70), Offset(hx, hy), Offset(hx, hy + s * 1.1f), s * 0.13f); drawLine(Color(0xFF5A6A70), Offset(hx + s * 0.35f, hy), Offset(hx + s * 0.35f, hy + s * 1.1f), s * 0.13f)
        drawOval(Color.White, Offset(hx - s * 0.8f, hy - s * 0.55f), Size(s * 1.7f, s * 0.85f))
        drawPath(Path().apply { moveTo(hx + s * 0.6f, hy - s * 0.2f); quadraticTo(hx + s * 1.3f, hy - s * 0.9f, hx + s * 0.8f, hy - s * 1.5f) }, Color.White, style = Stroke(s * 0.24f, cap = StrokeCap.Round))
        drawCircle(Color.White, s * 0.24f, Offset(hx + s * 0.86f, hy - s * 1.55f)); drawLine(Color(0xFFF0B552), Offset(hx + s * 1.0f, hy - s * 1.55f), Offset(hx + s * 1.5f, hy - s * 1.45f), s * 0.12f, StrokeCap.Round) }
    drawPath(Path().apply { moveTo(0f, hh * 0.82f); quadraticTo(w * 0.3f, hh * 0.74f, w * 0.6f, hh * 0.82f); quadraticTo(w * 0.84f, hh * 0.87f, w, hh * 0.80f); lineTo(w, hh); lineTo(0f, hh); close() }, near)
    // 一棵會跟著季節換衣服的樹
    val sway = sin(t * 0.8f) * w * 0.006f
    val tx = w * 0.82f; val ty = hh * 0.86f
    drawLine(n(Color(0xFF8E6240)), Offset(tx, ty), Offset(tx + sway * 0.4f, ty - hh * 0.26f), w * 0.026f, StrokeCap.Round)
    val leaf = n(when (season) { "winter" -> Color(0xFFE9F1F5); "autumn" -> Color(0xFFE58A4E); "spring" -> Color(0xFFF7B9CB); else -> Color(0xFF5FA85A) })
    val leaf2 = n(when (season) { "winter" -> Color.White; "autumn" -> Color(0xFFF2B05A); "spring" -> Color(0xFFFBD3DE); else -> Color(0xFF7CC274) })
    listOf(Triple(0f, -0.36f, 0.105f), Triple(-0.075f, -0.27f, 0.085f), Triple(0.08f, -0.27f, 0.085f)).forEachIndexed { i, (dx, dy, r) -> drawCircle(if (i == 0) leaf2 else leaf, w * r, Offset(tx + w * dx + sway, ty + hh * dy)) }
    if (season == "spring" || season == "autumn") for (i in 0 until 7) { val f = (h(i, 20) + t * (0.05f + 0.03f * h(i, 21))) % 1f; drawCircle(leaf, w * 0.009f, Offset(tx - w * (0.05f + 0.55f * f * h(i, 22)) + sin(t + i) * w * 0.02f, ty - hh * 0.26f + hh * 0.34f * f)) }
    // 天氣
    when (weather) {
        "rain", "storm" -> for (i in 0 until if (weather == "storm") 46 else 30) { val f = (h(i, 30) + t * (0.9f + 0.4f * h(i, 31))) % 1f; val x = w * h(i, 32); val y = hh * f * 1.1f - hh * 0.05f; drawLine(Color(0xCCD9EDF6), Offset(x, y), Offset(x - w * 0.012f, y + hh * 0.055f), w * 0.006f, StrokeCap.Round) }
        "snow" -> for (i in 0 until 34) { val f = (h(i, 40) + t * (0.05f + 0.05f * h(i, 41))) % 1f; drawCircle(Color.White.copy(alpha = 0.95f), w * (0.006f + 0.008f * h(i, 42)), Offset(w * h(i, 43) + sin(t * 0.7f + i) * w * 0.02f, hh * f)) }
        "fog" -> for (i in 0 until 5) { val x = sin(t * 0.08f + i * 1.7f) * w * 0.12f; drawRoundRect(Color.White.copy(alpha = 0.42f), Offset(x - w * 0.15f, hh * (0.30f + i * 0.13f)), Size(w * 1.3f, hh * 0.11f), CornerRadius(hh * 0.06f)) }
    }
    // 遠處的閃電只是慢慢亮一下，不會閃爍
    if (weather == "storm" && t > 0f) { val c = t % 14f; if (c < 1.2f) drawRect(Color.White.copy(alpha = 0.14f * sin(c / 1.2f * PI).toFloat())) }
}

/** 房間牆上的大窗：木框、窗台、兩片窗簾。 */
@Composable
fun BigWindow(weather: String, season: String, curtain: Color, modifier: Modifier = Modifier) {
    Box(modifier) {
        WindowScene(weather, season, Modifier.fillMaxSize().padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 12.dp).clip(RoundedCornerShape(12.dp)))
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val b = 7.dp.toPx(); val sill = 12.dp.toPx()
            val wood = Color(0xFFB9824A)
            drawRoundRect(wood, Offset(b / 2, b / 2), Size(w - b, h - sill - b / 2), CornerRadius(14.dp.toPx()), style = Stroke(b))
            drawLine(wood, Offset(w / 2, b), Offset(w / 2, h - sill), b * 0.62f); drawLine(wood, Offset(b, h * 0.44f), Offset(w - b, h * 0.44f), b * 0.62f)
            for (s in listOf(-1f, 1f)) {
                val x0 = if (s < 0) 0f else w
                val pth = Path().apply { moveTo(x0, 0f); lineTo(x0 - s * w * 0.20f, 0f); quadraticTo(x0 - s * w * 0.17f, h * 0.42f, x0 - s * w * 0.05f, h * 0.62f); lineTo(x0 - s * w * 0.09f, h * 0.92f); lineTo(x0, h * 0.92f); close() }
                clipPath(pth) { drawRect(curtain.copy(alpha = 0.94f)); for (i in 1..3) drawLine(Color.White.copy(alpha = 0.35f), Offset(x0 - s * w * 0.05f * i, 0f), Offset(x0 - s * w * 0.028f * i, h), 2.dp.toPx()) }
            }
            drawRoundRect(Color(0xFF8E6240), Offset(-w * 0.03f, -3.dp.toPx()), Size(w * 1.06f, 7.dp.toPx()), CornerRadius(4.dp.toPx()))
            drawRoundRect(Color(0xFFD9A56A), Offset(-w * 0.02f, h - sill), Size(w * 1.04f, sill * 0.8f), CornerRadius(5.dp.toPx()))
        }
    }
}

/** 霖蘅今天會不會坐在窗邊：一天分成幾段，大約四成的時間在。 */
fun herHere(set: String): Boolean = when (set) { "0" -> false; else -> if (!app.everley.lifaos.data.repository.HerClock.free()) false else if (set == "2") true else { val k = TimeUtil.today().toEpochDay() * 8 + LocalTime.now().hour / 3; kotlin.random.Random(k).nextInt(100) < 42 } }

@Composable
fun HerAtWindow(pic: String, weather: String, season: String, talk: Boolean, modifier: Modifier = Modifier) {
    val breathe = rememberLoop(0f, 1f, 3800, rest = 0f)
    val src = remember { MutableInteractionSource() }
    Pic(
        pic.ifBlank { "art:school/sit" },
        modifier.then(if (talk) Modifier.clickable(src, null, role = Role.Button) {
            SoundFx.play(Cue.DROP)
            val h = LocalTime.now().hour
            val pool = WindowLines.any + when (weather) { "rain", "storm" -> WindowLines.rain + WindowLines.rain; "snow" -> WindowLines.snow + WindowLines.snow; else -> emptyList() } + (if (h >= 19 || h < 5) WindowLines.night else emptyList()) + (if (season == "summer") WindowLines.hot else emptyList())
            LifaMessenger.say(pool.random(), who = "霖蘅")
        } else Modifier).bobY(breathe, -1.6f),
        edge = 480, contentScale = ContentScale.Fit, description = "霖蘅坐在窗邊", background = Color.Transparent,
    )
}

/** 窗外的天氣、季節和霖蘅。 */
@Composable
fun WindowSettings(vm: LifaViewModel, meta: RecordEntity?) {
    val p = LifaTheme.colors
    val pick = rememberPhotoPick(0.95f) { ref -> vm.exec { roomSet("herPic" to ref) } }
    val on = meta?.d("win") != "0"
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LifaCard {
            ToggleRow("牆上有一扇大窗", on, { v -> vm.exec { roomSet("win" to if (v) "1" else "0") } }, icon = "window")
            if (on) {
                Text("天氣", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
                ChoiceChipRow(ROOM_WEATHER, meta?.d("weather").orEmpty().ifBlank { "auto" }, { k -> vm.exec { roomSet("weather" to k) } })
                Text("季節", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                ChoiceChipRow(ROOM_SEASON, meta?.d("season").orEmpty().ifBlank { "auto" }, { k -> vm.exec { roomSet("season" to k) } })
                Hint("「照今天」會看你在日曆貼的心情天氣，沒貼就照季節。", Modifier.padding(top = 8.dp))
            }
        }
        LifaCard {
            Text("霖蘅會坐在窗邊", style = MaterialTheme.typography.titleMedium, color = p.ink)
            Hint("點她一下，她會說一句話。")
            ChoiceChipRow(listOf(ChipOption("1", "偶爾", "clock"), ChipOption("2", "一直都在", "heart"), ChipOption("0", "先不要", "moon")), meta?.d("her").orEmpty().ifBlank { "1" }, { k -> vm.exec { roomSet("her" to k) } }, Modifier.padding(top = 8.dp))
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("換成我畫的她", { pick() }, kind = ButtonKind.SOFT, icon = "image", small = true)
                if (!meta?.d("herPic").isNullOrBlank()) NookButton("換回背影", { vm.exec { roomSet("herPic" to "") } }, kind = ButtonKind.GHOST, small = true)
            }
        }
    }
}

// ───────────────────────────── 現實裡也想要 ─────────────────────────────

@Composable
fun WishEditor(vm: LifaViewModel, w: RecordEntity, isNew: Boolean, onClose: () -> Unit) {
    CrudSheet(
        if (isNew) "現實裡也想要" else "編輯", listOf(
            FieldSpec.Text("title", "想要的東西", required = true, placeholder = "例如：一張好躺的床"), FieldSpec.Number("price", "大概多少錢（可以先空著）", max = 9_999_999.0),
            FieldSpec.Text("body", "想要它長什麼樣子", multiline = true), FieldSpec.Picture("pic", "照片", round = false),
        ),
        mapOf("title" to w.title, "price" to w.num, "body" to w.body, "pic" to w.images.firstOrNull().orEmpty()),
        onDismiss = onClose, icon = "heart", isNew = isNew,
        onSave = { v -> vm.save(w.copy(title = v.str("title").trim(), num = v.num("price"), body = v.str("body"), images = listOf(v.str("pic")).filter { it.isNotBlank() }, at = w.at.ifBlank { TimeUtil.nowIso() }), v.str("title").trim()); null },
        onDelete = if (isNew) null else ({ vm.delete(w) }),
    )
}

/** 房間裡有、現實裡也想要的東西：旁邊寫著夢想罐存到哪裡了。 */
@Composable
fun WishList(scope: AppScope, list: List<RecordEntity>, onEdit: (RecordEntity) -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val led by vm.ledger.collectAsStateWithLifecycle()
    val accounts = vm.rows("accounts") { it.accountDao().observeAll() }
    val jar = accounts.firstOrNull { "夢想" in it.name } ?: accounts.firstOrNull { it.kind == "hotel" }
    val saved = jar?.let { led.balances[it.id] } ?: 0L
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (jar != null) LifaCard(accent = p.star) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LifaIcon("jar", null, size = 34.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { Text("${jar.name}罐子裡有 ${GameMath.formatNt(saved)}", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("這裡只是對照用，不會動到錢。") }
                NookButton("看罐子", { scope.open("wallet") }, kind = ButtonKind.SOFT, small = true)
            }
        }
        if (list.isEmpty()) EmptyState("佈置房間的時候選一件家具，按「現實裡也想要」，它就會住到這裡。", icon = "heart")
        list.sortedBy { it.state }.forEach { w ->
            val def = RoomCatalog.item(w.refId)
            LifaCard(onClick = { onEdit(w) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(p.surface2), contentAlignment = Alignment.Center) {
                        val img = w.images.firstOrNull()
                        if (img != null) Pic(img, Modifier.fillMaxSize(), edge = 220) else if (def != null) SvgArt(def.svg, Modifier.size(56.dp), description = def.name, animated = false) else LifaIcon("heart", null, size = 30.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(w.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        if (w.state == "done") TagChip("已經在家裡了", icon = "check", accent = p.leaf)
                        else if (w.num > 0) {
                            Text("${GameMath.formatNt(saved.coerceAtMost(w.num.toLong()))} / ${GameMath.formatNt(w.num.toLong())}", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                            LifaProgressBar((saved / w.num).toFloat().coerceIn(0f, 1f), Modifier.padding(top = 4.dp), color = p.star, height = 8.dp)
                        } else Hint(w.body.ifBlank { "還沒查價錢，也沒關係" })
                    }
                }
                if (w.state != "done") Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (w.num > 0) NookButton("放進慢慢買", { vm.putSlow(w.title, w.num.toInt(), w.images.firstOrNull().orEmpty(), w.body); LifaMessenger.banner("放進冷靜箱了，時間到再問你一次", "慢慢買", "hourglass") }, kind = ButtonKind.SOFT, icon = "hourglass", small = true)
                    NookButton("已經有了", { vm.save(w.copy(state = "done"), w.title); SoundFx.play(Cue.FANFARE) }, kind = ButtonKind.LEAF, icon = "check", small = true)
                }
            }
        }
        AddTile("加一樣想要的", { onEdit(RecordEntity(TimeUtil.newId("wi"), Rec.WISH)) })
    }
}
