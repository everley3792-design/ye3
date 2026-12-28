// File: app/src/main/java/app/everley/lifaos/ui/art/Scenes.kt
package app.everley.lifaos.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.everley.lifaos.data.content.TeaMore
import app.everley.lifaos.data.local.entity.LifeSkillEntity
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.squish
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.i18n.contentDescription
import app.everley.lifaos.ui.screens.island.WindowScene
import app.everley.lifaos.ui.screens.island.roomWeather
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.calmer
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 現在外面的天氣和季節，每一個場景都用同一份 */
@Composable
fun skyNow(): Pair<String, String> {
    val season = TeaMore.season(TimeUtil.today()); val s = app.everley.lifaos.net.SkyStore.now.value
    val w = when (s?.kind?.name) { null -> roomWeather("", "", season); "CLEAR" -> "sun"; "PARTLY", "CLOUDY" -> "cloud"; "FOG" -> "fog"; "DRIZZLE", "RAIN", "POUR" -> "rain"; "STORM" -> "storm"; "SNOW" -> "snow"; else -> "cloud" }
    return w to season
}

/** 技能樹：一棵寬寬的樹，每一項是一顆果子。外圈是這一級走到哪裡，右下角是等級，今天練過的會亮。 */
@Composable
fun SkillGrove(skills: List<LifeSkillEntity>, need: (LifeSkillEntity) -> Int, today: Set<String>, modifier: Modifier = Modifier, onPick: (LifeSkillEntity) -> Unit) {
    val p = LifaTheme.colors; val season = TeaMore.season(TimeUtil.today())
    val rows = remember(skills) { val n = skills.size; val r = when { n <= 4 -> listOf(n); n <= 7 -> listOf(3, n - 3); n <= 10 -> listOf(3, 4, n - 7); n <= 14 -> listOf(3, 4, 4, n - 11); else -> listOf(3) + List((n - 3 + 3) / 4) { i -> minOf(4, n - 3 - i * 4) } }.filter { it > 0 }; var i = 0; r.map { k -> skills.subList(i, minOf(n, i + k)).also { i += k } } }
    val leaf = if (p.isDark) Color(0xFF4E6B55) else when (season) { "spring" -> Color(0xFFF6CFD6); "summer" -> Color(0xFFA9D69A); "autumn" -> Color(0xFFF0C083); else -> Color(0xFFBFDCCB) }
    val leaf2 = lerp(leaf, if (p.isDark) Color.Black else Color.White, 0.24f); val bark = if (p.isDark) Color(0xFF7A6250) else Color(0xFFB58A62)
    Box(modifier.fillMaxWidth()) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width; val h = size.height; val foot = h - 14.dp.toPx(); val top = h - 96.dp.toPx(); val cx = w / 2
            // 樹幹先畫，樹冠蓋在上面
            drawPath(Path().apply { moveTo(cx - w * 0.055f, top - h * 0.1f); cubicTo(cx - w * 0.05f, top + 40.dp.toPx(), cx - w * 0.07f, foot - 16.dp.toPx(), cx - w * 0.16f, foot); lineTo(cx + w * 0.16f, foot); cubicTo(cx + w * 0.07f, foot - 16.dp.toPx(), cx + w * 0.05f, top + 40.dp.toPx(), cx + w * 0.055f, top - h * 0.1f); close() }, bark)
            listOf(-0.3f to 0.72f, 0.3f to 0.72f, -0.18f to 0.5f, 0.18f to 0.5f).forEach { (dx, y) -> drawPath(Path().apply { moveTo(cx, top - 10.dp.toPx()); quadraticTo(cx + w * dx * 0.3f, h * y + 26.dp.toPx(), cx + w * dx, h * y) }, bark, style = Stroke(w * 0.022f, cap = StrokeCap.Round)) }
            drawOval(Color(0x22000000), Offset(cx - w * 0.3f, foot - 7.dp.toPx()), Size(w * 0.6f, 16.dp.toPx()))
            val ch = top + 6.dp.toPx()
            listOf(Triple(0.22f, 0.70f, 0.24f), Triple(0.78f, 0.70f, 0.24f), Triple(0.5f, 0.76f, 0.26f), Triple(0.14f, 0.44f, 0.19f), Triple(0.86f, 0.44f, 0.19f)).forEach { (x, y, r) -> drawCircle(leaf, w * r, Offset(w * x, ch * y)) }
            listOf(Triple(0.32f, 0.27f, 0.23f), Triple(0.68f, 0.27f, 0.23f), Triple(0.5f, 0.2f, 0.2f), Triple(0.5f, 0.5f, 0.32f)).forEach { (x, y, r) -> drawCircle(leaf2, w * r, Offset(w * x, ch * y)) }
        }
        Column(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 92.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { r -> Row(Modifier.fillMaxWidth().padding(horizontal = if (r.size < 4) 26.dp else 0.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                r.forEach { s -> val c = hexColor(s.colorHex).calmer(); val src = remember(s.id) { MutableInteractionSource() }; val on = s.id in today; val f = (s.exp.toFloat() / need(s).coerceAtLeast(1)).coerceIn(0f, 1f)
                    Column(Modifier.width(84.dp).squish(src, 0.9f).clickable(src, null, role = Role.Button) { onPick(s) }.semantics(mergeDescendants = true) { contentDescription = "${s.name}，${s.level} 級" }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(66.dp)) {
                            Canvas(Modifier.fillMaxSize()) { val st = 5.dp.toPx(); if (on) drawCircle(p.star.copy(alpha = 0.55f), size.minDimension / 2 + 5.dp.toPx()); drawCircle(p.surface, size.minDimension / 2 - 1f); val o = Offset(st / 2 + 1.dp.toPx(), st / 2 + 1.dp.toPx()); val z = Size(size.width - st - 2.dp.toPx(), size.height - st - 2.dp.toPx()); drawArc(p.mix(c, 0.25f), 0f, 360f, false, o, z, style = Stroke(st)); drawArc(c, -90f, 360f * f, false, o, z, style = Stroke(st, cap = StrokeCap.Round)) }
                            LifaIcon(s.icon, null, Modifier.align(Alignment.Center), size = 36.dp)
                            Box(Modifier.align(Alignment.BottomEnd).size(25.dp).clip(CircleShape).background(p.surface).padding(2.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) { Text("${s.level}", style = MaterialTheme.typography.labelMedium, fontFamily = Fredoka, color = Color.White) }
                        }
                        Text(s.name, style = MaterialTheme.typography.labelMedium.copy(lineHeight = 15.sp), color = p.ink, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(10.dp)).background(p.surface.copy(alpha = 0.72f)).padding(horizontal = 6.dp, vertical = 1.dp))
                    } }
            } }
        }
    }
}

/** 花園的背景：真的天空、遠山和鐘樓，下面是草地和白籬笆。 */
@Composable
fun GardenField(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = LifaTheme.colors; val (w, s) = skyNow(); val grass = if (p.isDark) Color(0xFF48654F) else when (s) { "autumn" -> Color(0xFFD7CE8E); "winter" -> Color(0xFFBEDCB6); else -> Color(0xFFAFDB9B) }; val grass2 = lerp(grass, Color.Black, 0.06f)
    Box(modifier.clip(RoundedCornerShape(34.dp)).background(grass)) {
        WindowScene(w, s, Modifier.fillMaxWidth().height(150.dp))
        Canvas(Modifier.matchParentSize()) {
            val y = 132.dp.toPx(); val u = 1.dp.toPx(); drawPath(Path().apply { moveTo(0f, y + 8 * u); quadraticTo(size.width * 0.3f, y - 10 * u, size.width * 0.62f, y + 4 * u); quadraticTo(size.width * 0.84f, y + 12 * u, size.width, y); lineTo(size.width, size.height); lineTo(0f, size.height); close() }, grass)
            // 一條一條割過的草
            for (i in 0..7) if (i % 2 == 0) drawRect(grass2, Offset(0f, y + (26 + i * 52) * u), Size(size.width, 52 * u), alpha = 0.55f)
            val fence = if (p.isDark) Color(0xFFCBBfA8) else Color(0xFFFFFBF0); val n = (size.width / (24 * u)).toInt(); val gap = size.width / n
            drawRoundRect(fence, Offset(0f, y + 2 * u), Size(size.width, 5 * u), CornerRadius(2 * u)); drawRoundRect(fence, Offset(0f, y + 15 * u), Size(size.width, 5 * u), CornerRadius(2 * u))
            for (i in 0..n) { val x = i * gap - 5 * u; drawPath(Path().apply { moveTo(x, y + 26 * u); lineTo(x, y - 6 * u); lineTo(x + 5 * u, y - 12 * u); lineTo(x + 10 * u, y - 6 * u); lineTo(x + 10 * u, y + 26 * u); close() }, fence) }
        }
        content()
    }
}

/** 還沒佈置的房間：牆、地板、一扇窗和一件家具的輪廓，看得出來會是什麼。 */
@Composable
fun EmptyRoom(icon: String, seed: Int, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors; val walls = listOf(0xFFF9DCD3, 0xFFDDEBD9, 0xFFDCE6F3, 0xFFF6E6C4, 0xFFE8DDF2, 0xFFD8ECEB); val wall = Color(walls[Math.floorMod(seed, walls.size)]).let { if (p.isDark) lerp(it, Color.Black, 0.55f) else it }; val floor = if (p.isDark) Color(0xFF5F4C3D) else Color(0xFFDDB98E); val hr = java.time.LocalTime.now().hour; val night = hr !in 6..17
    Box(modifier.clip(RoundedCornerShape(28.dp)).background(wall)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val fy = h * 0.68f; for (i in 0..8) drawRect(Color.White.copy(alpha = 0.12f), Offset(w * i / 8f, 0f), Size(w / 20f, fy))
            drawRect(floor, Offset(0f, fy), Size(w, h - fy)); drawRect(lerp(floor, Color.White, 0.45f), Offset(0f, fy - 5.dp.toPx()), Size(w, 7.dp.toPx())); for (i in 1..2) drawLine(lerp(floor, Color.Black, 0.1f), Offset(0f, fy + (h - fy) * i / 3f), Offset(w, fy + (h - fy) * i / 3f), 1.5.dp.toPx())
            // 窗和落在地上的光
            val a = Offset(w * 0.56f, h * 0.13f); val z = Size(w * 0.3f, h * 0.27f); drawRoundRect(Color(0xFFFFFBF0), Offset(a.x - 5.dp.toPx(), a.y - 5.dp.toPx()), Size(z.width + 10.dp.toPx(), z.height + 10.dp.toPx()), CornerRadius(12.dp.toPx())); drawRoundRect(Brush.verticalGradient(if (night) listOf(Color(0xFF39427A), Color(0xFF7078B0)) else listOf(Color(0xFFA5DDEF), Color(0xFFE6F6EF)), a.y, a.y + z.height), a, z, CornerRadius(8.dp.toPx()))
            drawLine(Color(0xFFFFFBF0), Offset(a.x + z.width / 2, a.y), Offset(a.x + z.width / 2, a.y + z.height), 4.dp.toPx()); drawLine(Color(0xFFFFFBF0), Offset(a.x, a.y + z.height / 2), Offset(a.x + z.width, a.y + z.height / 2), 4.dp.toPx())
            if (!night) drawPath(Path().apply { moveTo(w * 0.42f, fy + 6.dp.toPx()); lineTo(w * 0.72f, fy + 6.dp.toPx()); lineTo(w * 0.60f, h); lineTo(w * 0.24f, h); close() }, Color.White.copy(alpha = 0.2f)); drawOval(Color.White.copy(alpha = 0.3f), Offset(w * 0.12f, h * 0.76f), Size(w * 0.62f, h * 0.15f))
        }
        LifaIcon(icon, null, Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 30.dp), size = 76.dp)
        Box(Modifier.align(Alignment.TopStart).padding(12.dp).size(34.dp).clip(CircleShape).background(p.surface.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) { LifaIcon("plus", null, size = 18.dp, tint = p.ink2) }
    }
}

/** 一間屋子的屋頂，蓋在房間上面 */
@Composable
fun HouseRoof(modifier: Modifier = Modifier) = Canvas(modifier.fillMaxWidth().height(96.dp)) {
    val w = size.width; val h = size.height; val u = 1.dp.toPx(); val c = Color(0xFFDE8C76); drawRoundRect(Color(0xFFC97B66), Offset(w * 0.74f, h * 0.08f), Size(w * 0.08f, h * 0.5f), CornerRadius(4 * u))
    val roof = Path().apply { moveTo(w * 0.02f, h); quadraticTo(0f, h * 0.9f, w * 0.05f, h * 0.84f); lineTo(w * 0.44f, h * 0.12f); quadraticTo(w * 0.5f, 0f, w * 0.56f, h * 0.12f); lineTo(w * 0.95f, h * 0.84f); quadraticTo(w, h * 0.9f, w * 0.98f, h); close() }; drawPath(roof, c)
    for (r in 1..4) { val y = h * (0.2f + r * 0.18f); val half = w * (0.05f + r * 0.1f); var x = w / 2 - half; while (x < w / 2 + half) { drawArc(Color(0x22000000), 0f, 180f, false, Offset(x, y - 7 * u), Size(18 * u, 14 * u), style = Stroke(2 * u)); x += 18 * u } }
    drawCircle(Color(0xFFFFFBF0), h * 0.17f, Offset(w / 2, h * 0.52f)); drawCircle(Color(0xFFFFD98A), h * 0.12f, Offset(w / 2, h * 0.52f)); drawLine(Color(0xFFFFFBF0), Offset(w / 2, h * 0.4f), Offset(w / 2, h * 0.64f), 3 * u); drawLine(Color(0xFFFFFBF0), Offset(w / 2 - h * 0.12f, h * 0.52f), Offset(w / 2 + h * 0.12f, h * 0.52f), 3 * u)
}

/** 安全屋的門口：一扇看得到外面的窗、一盞燈、一張毯子。外面下雨，裡面是乾的。 */
@Composable
fun HavenNook(line: String, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors; val (w, s) = skyNow(); val wall = if (p.isDark) Color(0xFF5B5146) else Color(0xFFF4E3C6)
    Box(modifier.fillMaxWidth().height(188.dp).clip(RoundedCornerShape(34.dp)).background(wall)) {
        Canvas(Modifier.fillMaxSize()) { val h = size.height; drawRect(if (p.isDark) Color(0xFF6E5742) else Color(0xFFD9B286), Offset(0f, h * 0.8f), Size(size.width, h * 0.2f)); drawCircle(Color(0x66FFE2A0), 92.dp.toPx(), Offset(size.width * 0.80f, h * 0.40f)) }
        Box(Modifier.padding(start = 22.dp, top = 20.dp).size(150.dp, 104.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFFFFFBF0)).padding(6.dp)) { WindowScene(w, s, Modifier.fillMaxSize().clip(RoundedCornerShape(15.dp))) }
        Canvas(Modifier.fillMaxSize()) {
            val u = 1.dp.toPx(); val h = size.height; val x = size.width * 0.80f; val f = h * 0.84f
            drawLine(Color(0xFF8E6A4A), Offset(x, f), Offset(x, h * 0.36f), 5 * u, StrokeCap.Round); drawOval(Color(0xFF8E6A4A), Offset(x - 22 * u, f - 4 * u), Size(44 * u, 10 * u)); drawPath(Path().apply { moveTo(x - 20 * u, h * 0.22f); lineTo(x + 20 * u, h * 0.22f); lineTo(x + 32 * u, h * 0.42f); lineTo(x - 32 * u, h * 0.42f); close() }, Color(0xFFFFD98A))
            // 扶手椅和毯子
            val c = size.width * 0.60f; val sofa = Color(0xFF8FB9A0); drawRoundRect(sofa, Offset(c - 46 * u, f - 66 * u), Size(92 * u, 60 * u), CornerRadius(24 * u)); drawRoundRect(lerp(sofa, Color.Black, 0.1f), Offset(c - 54 * u, f - 36 * u), Size(24 * u, 36 * u), CornerRadius(12 * u)); drawRoundRect(lerp(sofa, Color.Black, 0.1f), Offset(c + 30 * u, f - 36 * u), Size(24 * u, 36 * u), CornerRadius(12 * u)); drawRoundRect(lerp(sofa, Color.White, 0.2f), Offset(c - 32 * u, f - 28 * u), Size(64 * u, 22 * u), CornerRadius(10 * u))
            drawPath(Path().apply { moveTo(c - 6 * u, f - 64 * u); quadraticTo(c + 30 * u, f - 70 * u, c + 38 * u, f - 44 * u); lineTo(c + 30 * u, f + 2 * u); lineTo(c - 2 * u, f - 2 * u); close() }, Color(0xFFF2A3BE)); for (i in 1..3) drawLine(Color(0x66FFFFFF), Offset(c - 5 * u, f - (60 - i * 14) * u), Offset(c + (36 - i) * u, f - (54 - i * 14) * u), 3 * u, StrokeCap.Round)
        }
        Text(line, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 12.dp).widthIn(max = 190.dp))
    }
}
