// File: app/src/main/java/app/everley/lifaos/ui/screens/life/WeatherScreen.kt
package app.everley.lifaos.ui.screens.life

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
import app.everley.lifaos.ui.i18n.Text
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
import app.everley.lifaos.data.repository.wetPlans
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import app.everley.lifaos.net.*
import app.everley.lifaos.ui.art.SkyScene
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import java.time.LocalDateTime
import kotlin.math.roundToInt

/** 現在的天氣；順便在需要的時候更新 */
@Composable
fun rememberSky(): SkyNow? {
    val c = LocalContext.current
    val now by SkyStore.now.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SkyStore.refresh(c) }
    return now
}

private fun wk(d: java.time.LocalDate): String = if (d == TimeUtil.today()) "今天" else "週" + "一二三四五六日"[d.dayOfWeek.value - 1]
private fun ago(at: Long): String { val m = (System.currentTimeMillis() - at) / 60_000; return if (m < 2) "剛剛更新" else if (m < 60) "$m 分鐘前" else if (m < 1440) "${m / 60} 小時前" else "${m / 1440} 天前" }

/** 天氣：大片會動的天空、接下來一天的曲線、十天，和用得到的一兩句。 */
@Composable
fun WeatherScreen(scope: AppScope) {
    val p = LifaTheme.colors
    val c = LocalContext.current
    val co = rememberCoroutineScope()
    val s = rememberSky()
    val busy by SkyStore.busy.collectAsStateWithLifecycle()
    var pick by remember { mutableStateOf(false) }
    val on = Online.on(c, Wire.WEATHER)
    val clock = rememberMinute()
    if (pick) PlaceSheet { pick = false }
    val wet by produceState(emptyList<app.everley.lifaos.data.repository.WetPlan>(), s?.at) { value = scope.vm.repo.wetPlans(s) }
    ScreenList {
        if (!on) item { EmptyState("天氣的連網關著。打開才會去問今天的雲在哪裡。", icon = "cloud", action = { NookButton("打開", { Online.set(c, Wire.WEATHER, true); co.launch { SkyStore.refresh(c, true) } }, icon = "check") }) }
        item(key = "now") {
            Box(Modifier.fillMaxWidth().height(248.dp).clip(RoundedCornerShape(36.dp))) {
                SkyScene(s?.kind ?: SkyKind.PARTLY, s?.day ?: (clock.hour in 6..17), Modifier.fillMaxSize(), (s?.wind ?: 8.0).toFloat())
                Row(Modifier.padding(14.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.9f)).clickable(role = Role.Button, onClickLabel = "換地方") { pick = true }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("pin", null, size = 18.dp); Spacer(Modifier.width(6.dp))
                    Text(s?.place ?: SkyStore.place(c).name, style = MaterialTheme.typography.labelLarge, color = Color(0xFF5B4636))
                }
                if (s != null) Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 16.dp)) {
                    Text("${s.temp.roundToInt()}°", style = MaterialTheme.typography.displayLarge.copy(fontFamily = Fredoka, fontSize = 68.sp, shadow = Shadow(Color(0x55304050), Offset(0f, 4f), 10f)), color = Color.White)
                    Text("${s.kind.label}・體感 ${s.feels.roundToInt()}°", style = MaterialTheme.typography.titleMedium.copy(shadow = Shadow(Color(0x66304050), Offset(0f, 2f), 8f)), color = Color.White)
                }
                IconCircleButton("refresh", "更新天氣", { co.launch { SkyStore.refresh(c, true); if (!Online.connected(c)) LifaMessenger.banner("現在沒有網路，先看上次的", "天氣", "cloud") } }, Modifier.align(Alignment.TopEnd).padding(12.dp), background = Color.White.copy(alpha = 0.9f), tint = Color(0xFF5B4636))
            }
        }
        if (s == null) { if (busy || on) item { EmptyState(if (busy) "正在抬頭看……" else "還沒拿到天氣，等有網路再試一次。", icon = "cloud", action = if (busy) null else ({ NookButton("再看一次", { co.launch { SkyStore.refresh(c, true) } }, kind = ButtonKind.SOFT, icon = "refresh") })) }; return@ScreenList }
        val tips = Sky.tips(s, s.local())
        if (tips.isNotEmpty()) item(key = "tips") {
            LifaCard(accent = p.star) { tips.forEach { (ic, t) -> Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(ic, null, size = 24.dp); Spacer(Modifier.width(10.dp)); Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink) } } }
        }
        item(key = "hours") {
            val list = s.hours.filter { it.at >= s.local().minusMinutes(50) }.take(24)
            LifaCard {
                Text("接下來一天", style = MaterialTheme.typography.titleMedium, color = p.ink)
                if (list.size > 2) HourCurve(list, Modifier.padding(top = 10.dp))
            }
        }
        item(key = "facts") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Fact("drop", "濕度", "${s.humid}%", Modifier.weight(1f)); Fact("wind", "風", "${s.wind.roundToInt()} km/h", Modifier.weight(1f)); Fact("sun", "日落", s.today?.sunset ?: "", Modifier.weight(1f))
            }
        }
        if (s.aqi != null) item(key = "air") {
            val (w, col) = when { s.aqi <= 50 -> "很乾淨" to p.leaf; s.aqi <= 100 -> "普通" to p.star; s.aqi <= 150 -> "敏感的人留意" to p.orange; else -> "不太好" to p.coral }
            ListRow("空氣 $w", subtitle = "AQI ${s.aqi}" + (s.pm25?.let { "・PM2.5 ${it.roundToInt()} µg/m³" } ?: ""), icon = "wind", iconTint = col)
        }
        item(key = "days") {
            val lo = s.days.minOf { it.lo }; val hi = s.days.maxOf { it.hi }; val span = (hi - lo).coerceAtLeast(1.0)
            LifaCard {
                Text("十天", style = MaterialTheme.typography.titleMedium, color = p.ink)
                s.days.forEach { d ->
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.width(48.dp)) { Text(wk(d.date), style = MaterialTheme.typography.labelLarge, color = if (d.date.dayOfWeek.value >= 6) p.inkOf(p.coral) else p.ink); Text("${d.date.monthValue}/${d.date.dayOfMonth}", style = MaterialTheme.typography.labelSmall, color = p.ink3) }
                        LifaIcon(d.kind.icon, d.kind.label, size = 26.dp)
                        Text(if (d.rain >= 20) "${d.rain}%" else "", style = MaterialTheme.typography.labelSmall, color = p.inkOf(p.ice), modifier = Modifier.width(44.dp), textAlign = TextAlign.Center)
                        Text("${d.lo.roundToInt()}°", style = MaterialTheme.typography.labelLarge.copy(fontFamily = Fredoka), color = p.ink3, modifier = Modifier.width(34.dp))
                        Canvas(Modifier.weight(1f).height(10.dp)) {
                            drawRoundRect(p.surface2, cornerRadius = CornerRadius(size.height))
                            val a = ((d.lo - lo) / span).toFloat() * size.width; val b = ((d.hi - lo) / span).toFloat() * size.width
                            drawRoundRect(Brush.horizontalGradient(listOf(p.ice, p.star, p.orange), startX = 0f, endX = size.width), Offset(a, 0f), Size((b - a).coerceAtLeast(size.height), size.height), CornerRadius(size.height))
                        }
                        Text("${d.hi.roundToInt()}°", style = MaterialTheme.typography.labelLarge.copy(fontFamily = Fredoka), color = p.ink, modifier = Modifier.width(38.dp), textAlign = TextAlign.End)
                    }
                }
            }
        }
        if (wet.isNotEmpty()) item(key = "wet") { LifaCard(accent = p.ice) { Text("下雨那天換室內版", style = MaterialTheme.typography.titleMedium, color = p.ink); wet.take(6).forEach { w -> Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(20.dp)).background(p.surface).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("umbrella", null, size = 28.dp); Column(Modifier.weight(1f).padding(start = 12.dp)) { Hint(wk(w.day) + "・" + w.title + "・${w.rain}%"); Text(w.instead, style = MaterialTheme.typography.bodyLarge, color = p.ink) } } }; Hint("只是建議，行程不會自己改。", Modifier.padding(top = 8.dp)) } }
        item(key = "src") {
            Hint("${ago(s.at)}・天氣資料來自 Open-Meteo.com（CC BY 4.0）")
        }
    }
}

@Composable
private fun Fact(icon: String, name: String, value: String, modifier: Modifier) {
    val p = LifaTheme.colors
    Column(modifier.clip(RoundedCornerShape(26.dp)).background(p.surface).padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        LifaIcon(icon, null, size = 26.dp); Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = Fredoka), color = p.ink, modifier = Modifier.padding(top = 4.dp)); Text(name, style = MaterialTheme.typography.labelSmall, color = p.ink3)
    }
}

/** 溫度畫成一條軟軟的線，下面的藍色小柱是降雨機率。 */
@Composable
private fun HourCurve(list: List<HourSky>, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val cell = 54.dp
    val lo = list.minOf { it.temp }; val hi = list.maxOf { it.temp }; val span = (hi - lo).coerceAtLeast(2.0)
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
    Box(modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        Box(Modifier.width(cell * list.size).height(168.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val cw = cell.toPx(); val y0 = 34.dp.toPx(); val y1 = 86.dp.toPx(); val base = 128.dp.toPx()
                val pts = list.mapIndexed { i, h -> Offset(cw * (i + 0.5f), y1 - ((h.temp - lo) / span).toFloat() * (y1 - y0) * grow.value) }
                list.forEachIndexed { i, h -> val hh = h.rain / 100f * 30.dp.toPx() * grow.value; if (h.rain >= 10) drawRoundRect(p.ice.copy(alpha = 0.55f), Offset(cw * (i + 0.5f) - 7.dp.toPx(), base - hh), Size(14.dp.toPx(), hh), CornerRadius(6.dp.toPx())) }
                val line = Path().apply { moveTo(pts[0].x, pts[0].y); for (i in 1 until pts.size) { val m = (pts[i - 1].x + pts[i].x) / 2; cubicTo(m, pts[i - 1].y, m, pts[i].y, pts[i].x, pts[i].y) } }
                drawPath(line, p.orange, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                pts.forEachIndexed { i, o -> if (i % 3 == 0) { drawCircle(p.surface, 6.dp.toPx(), o); drawCircle(p.orange, 4.dp.toPx(), o) } }
            }
            list.forEachIndexed { i, h ->
                Column(Modifier.offset(x = cell * i).width(cell).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${h.temp.roundToInt()}°", style = MaterialTheme.typography.labelLarge.copy(fontFamily = Fredoka), color = p.ink)
                    Spacer(Modifier.weight(1f))
                    if (h.rain >= 20) Text("${h.rain}%", style = MaterialTheme.typography.labelSmall, color = p.inkOf(p.ice))
                    LifaIcon(h.kind.icon, h.kind.label, size = 20.dp)
                    Text(if (i == 0) "現在" else "${h.at.hour} 時", style = MaterialTheme.typography.labelSmall, color = p.ink3)
                }
            }
        }
    }
}

@Composable
private fun PlaceSheet(onClose: () -> Unit) {
    val p = LifaTheme.colors
    val c = LocalContext.current
    val co = rememberCoroutineScope()
    var kw by remember { mutableStateOf("") }
    fun go(s: Spot) { SkyStore.setPlace(c, s); co.launch { SkyStore.refresh(c, true) } }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { SkyStore.setFollow(c, true); co.launch { SkyStore.refresh(c, true) } } else { SkyStore.setFollow(c, false); LifaMessenger.banner("沒關係，選一個地方就好", "天氣", "pin") }
    }
    TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth()) {
            Text("看哪裡的天空", style = MaterialTheme.typography.titleLarge, color = p.ink)
            ToggleRow("跟著我走", SkyStore.follow(c), { v -> if (v) ask.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION) else SkyStore.setFollow(c, false) }, subtitle = "只看大概在哪一區，不開 GPS，也不會記下你去過哪裡", icon = "compass")
            TeaField(kw, { kw = it }, "找地方", Modifier.fillMaxWidth().padding(vertical = 8.dp))
            val list = Sky.SPOTS.filter { kw.isBlank() || it.name.contains(kw.trim(), true) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 380.dp).then(Modifier.verticalScrollX())) {
                list.forEach { s -> Chip(s.name, s.name == SkyStore.place(c).name, { SkyStore.setFollow(c, false); go(s); onClose() }) }
            }
        }
    }
}

@Composable
private fun Modifier.verticalScrollX(): Modifier = this.verticalScroll(rememberScrollState())
