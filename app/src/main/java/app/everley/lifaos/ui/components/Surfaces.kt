// File: app/src/main/java/app/everley/lifaos/ui/components/Surfaces.kt
package app.everley.lifaos.ui.components

import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import app.everley.lifaos.ui.theme.lifted
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.TabularNumbers

/**
 * 奶油紙背景：帶一點點目前區域的顏色，上面印著那一區的小圖案（葉子、星月、信封……）。
 * 圖案先烤成一小塊、整片只錄一次，之後只移動圖層，所以一直在飄也不吃效能。低刺激模式靜止。
 */
@Composable
fun paperColor(): Color { val p = LifaTheme.colors; return p.mix(LifaTheme.app, if (p.isDark) 0.14f else 0.07f, p.appBase) }

@Composable
fun PaperBackground(modifier: Modifier = Modifier, motif: String = "growth", content: @Composable BoxScope.() -> Unit) {
    val p = LifaTheme.colors
    val app = LifaTheme.app
    val bg = p.mix(app, if (p.isDark) 0.14f else 0.07f, p.appBase)
    val pat = p.mix(app, if (p.isDark) 0.06f else 0.095f, bg)
    val loop = rememberLoop(0f, 1f, 30_000, reverse = false, linear = true)
    // 底紋一秒只走幾個像素：位置沒有變就不重畫
    val cellPx = with(androidx.compose.ui.platform.LocalDensity.current) { 76.dp.toPx() }.toInt()
    val shift = remember(cellPx, loop) { androidx.compose.runtime.derivedStateOf { (loop.value * cellPx).toInt() - cellPx } }
    Box(modifier.fillMaxSize().background(bg).clipToBounds()) {
        androidx.compose.foundation.layout.Spacer(
            Modifier.fillMaxSize()
                .graphicsLayer { translationX = shift.value.toFloat(); translationY = shift.value.toFloat() }
                .drawWithCache {
                    val cell = 76.dp.toPx()
                    val one = androidx.compose.ui.graphics.vector.PathParser().parsePathString(Motifs.path(motif)).toPath()
                    val k = density * 1.02f
                    // 一格圖案畫成一小張貼圖，再用重複貼圖鋪滿：飄動時顯示卡只是平移貼圖
                    val px = cell.toInt().coerceAtLeast(1)
                    val tile = androidx.compose.ui.graphics.ImageBitmap(px, px)
                    val paint = androidx.compose.ui.graphics.Paint().apply { color = pat; isAntiAlias = true }
                    val c = androidx.compose.ui.graphics.Canvas(tile)
                    fun put(x: Float, y: Float, deg: Float) {
                        val m = androidx.compose.ui.graphics.Matrix().apply { translate(x, y); rotateZ(deg); scale(k, k); translate(-12f, -12f) }
                        c.drawPath(androidx.compose.ui.graphics.Path().apply { addPath(one); transform(m) }, paint)
                    }
                    put(cell * 0.25f, cell * 0.25f, -14f); put(cell * 0.75f, cell * 0.75f, 20f)
                    c.drawCircle(Offset(cell * 0.76f, cell * 0.25f), 3.6.dp.toPx(), paint)
                    c.drawCircle(Offset(cell * 0.25f, cell * 0.76f), 3.6.dp.toPx(), paint)
                    tile.prepareToDraw()
                    val brush = androidx.compose.ui.graphics.ShaderBrush(androidx.compose.ui.graphics.ImageShader(tile, androidx.compose.ui.graphics.TileMode.Repeated, androidx.compose.ui.graphics.TileMode.Repeated))
                    onDrawBehind { drawRect(brush, size = Size(size.width + cell * 2, size.height + cell * 2)) }
                },
        )
        content()
    }
}

/**
 * 卡片（網頁版 .card）：純白色塊、圓角 26dp、沒有框線也沒有陰影，
 * 右上角一塊淡淡的 App 色四分之一圓。accent 會換成該色的淺底（mint-bg、sakura-bg…）。
 */
@Composable
fun LifaCard(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    /** 長按時，選單最上面放這張卡自己的動作 */
    menu: List<QuickItem> = emptyList(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LifaTheme.colors
    val quick = rememberQuick(items = menu)
    val app = LifaTheme.app
    val bg = accent?.let { p.mix(it.lifted(), if (p.isDark) 0.26f else 0.20f) } ?: p.surface
    val corner = (accent ?: app).copy(alpha = 0.13f)
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .quickDraw(quick)
            .then(if (onClick != null) Modifier.squish(source, 0.965f).focusRing(source, 26.dp, 1.dp) else Modifier)
            .growSoft()
            .clip(LifaShape.card)
            .background(bg)
            .drawBehind {
                // 右上角一枝小葉子（原創花樣）
                val u = density
                fun leaf(cx: Float, cy: Float, len: Float, deg: Float) = rotate(deg, Offset(cx, cy)) {
                    drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(cx, cy); quadraticTo(cx + len * 0.5f, cy - len * 0.42f, cx + len, cy); quadraticTo(cx + len * 0.5f, cy + len * 0.42f, cx, cy); close() }, corner)
                }
                val x0 = size.width - 16f * u; val y0 = 14f * u
                leaf(x0, y0, 34f * u, 128f); leaf(x0 - 4f * u, y0, 28f * u, 172f); leaf(x0, y0 + 3f * u, 28f * u, 84f)
            }
            .then(if (onClick != null) Modifier.clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick) else Modifier)
            .quickTouch(quick)
            .padding(padding),
    ) { CompositionLocalProvider(LocalOnWhite provides (accent == null)) { content() } }
}

/** 是不是放在白色卡片上：是的話，沒選中的小膠囊要換成淡色底，才看得出是按鈕。 */
val LocalOnWhite = compositionLocalOf { false }

/** 區塊標題（網頁版 .sec h2）：18sp 粗體，前面一片 App 色的小葉子。 */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    val p = LifaTheme.colors
    val app = LifaTheme.app
    Row(modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(13.dp).rotate(-20f).clip(RoundedCornerShape(topStartPercent = 50, bottomEndPercent = 50)).background(app))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** 小標籤（分類、時間、獎勵）。 */
@Composable
fun TagChip(text: String, modifier: Modifier = Modifier, icon: String? = null, accent: Color? = null) {
    val p = LifaTheme.colors
    val bg = accent?.let { p.mix(it, if (p.isDark) 0.35f else 0.22f) } ?: p.cream2
    val fg = accent?.let { p.inkOf(it) } ?: p.ink2
    Row(
        modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 9.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { LifaIcon(icon, null, size = 14.dp, tint = fg); Spacer(Modifier.width(4.dp)) }
        Text(text, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * 橫著滑的一排：還有東西的那一邊淡出去，不會硬切一刀。
 * 上下各多留 8dp 給按鈕的影子，排版的高度不變。
 */
@Composable
fun Modifier.sideScroll(state: androidx.compose.foundation.ScrollState = rememberScrollState(), edge: Dp = 20.dp): Modifier = this
    .layout { m, c ->
        val e = 8.dp.roundToPx()
        val body = m.measure(c.offset(vertical = 2 * e))
        layout(body.width, (body.height - 2 * e).coerceAtLeast(0)) { body.place(0, -e) }
    }
    .graphicsLayer { compositingStrategy = if (state.maxValue in 1 until Int.MAX_VALUE) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
    .drawWithContent {
        drawContent()
        val more = state.maxValue
        if (more !in 1 until Int.MAX_VALUE) return@drawWithContent
        val w = edge.toPx().coerceAtMost(size.width / 3)
        val left = (state.value / w).coerceIn(0f, 1f)
        val right = ((more - state.value) / w).coerceIn(0f, 1f)
        if (left > 0f) drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 1f - left), Color.Black), 0f, w), Offset.Zero, Size(w, size.height), blendMode = BlendMode.DstIn)
        if (right > 0f) drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.Black.copy(alpha = 1f - right)), size.width - w, size.width), Offset(size.width - w, 0f), Size(w, size.height), blendMode = BlendMode.DstIn)
    }
    .padding(vertical = 8.dp).horizontalScroll(state)

data class ChipOption(val value: String, val label: String, val icon: String? = null, val count: Int = 0)

/** 可橫向捲動的選擇列（分頁、篩選）。永遠不需要橫向捲動整個畫面。 */
@Composable
fun ChoiceChipRow(
    options: List<ChipOption>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LifaTheme.colors.mint,
    /** 長按某一格要出現的選單 */
    menu: ((String) -> List<QuickItem>)? = null,
    /** 外層的分頁用安靜的樣子：淡色的軌道、白色的膠囊。一個畫面只留一個搶眼的「選中」 */
    quiet: Boolean = false,
) {
    val scroll = rememberScrollState()
    val spots = remember { androidx.compose.runtime.mutableStateMapOf<String, Pair<Int, Int>>() }
    val spot = spots[selected]
    val seen = remember { booleanArrayOf(false) }
    // 選中的那一格如果在畫面外、或碰到兩端淡出的地方，自動捲到中間
    val rim = with(androidx.compose.ui.platform.LocalDensity.current) { 26.dp.roundToPx() }
    LaunchedEffect(selected) { androidx.compose.runtime.snapshotFlow { Triple(spots[selected], scroll.maxValue, scroll.viewportSize) }.collect { (at, _, view) ->
        val (x, w) = at ?: return@collect
        if (view <= 0 || scroll.maxValue == Int.MAX_VALUE) return@collect
        if ((scroll.value > 0 && x - rim < scroll.value) || (scroll.value < scroll.maxValue && x + w + rim > scroll.value + view)) {
            val to = (x + w / 2 - view / 2).coerceIn(0, scroll.maxValue)
            if (seen[0]) scroll.animateScrollTo(to) else scroll.scrollTo(to)
        }
        seen[0] = true
    } }
    val pill = rememberPill(spot)
    val p = LifaTheme.colors
    val pillColor = if (quiet) p.surface else chipOnColor()
    val idle = if (quiet) Color.Transparent else if (LocalOnWhite.current) p.mix(LifaTheme.app, if (p.isDark) 0.20f else 0.13f) else p.surface
    Row(
        (if (quiet) modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 6.dp).clip(RoundedCornerShape(50)).background(p.mix(LifaTheme.app, if (p.isDark) 0.22f else 0.17f, p.appBase)).sideScroll(scroll).padding(4.dp) else modifier.fillMaxWidth().sideScroll(scroll).padding(top = 4.dp, bottom = 6.dp)).drawWithContent {
            // 沒選中的底色先畫，再畫滑動的膠囊，最後才是文字
            spots.forEach { (k, v) -> if (k != selected) drawRoundRect(idle, Offset(v.first.toFloat(), 0f), Size(v.second.toFloat(), size.height), CornerRadius(size.height / 2)) }
            // 膠囊還沒就位的第一格，先直接畫在該在的地方，不會閃一下白的
            val at = spots[selected]; val go = pill.ready && spot != null
            if (at != null) { val l = if (go) pill.left.value else at.first.toFloat(); val r = if (go) pill.right.value else (at.first + at.second).toFloat(); drawRoundRect(pillColor, Offset(l, 0f), Size((r - l).coerceAtLeast(size.height), size.height), CornerRadius(size.height / 2)) }
            drawContent()
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Spacer(Modifier.width(2.dp))
        options.forEach { o ->
            Chip(
                o.label, o.value == selected, { app.everley.lifaos.audio.SoundFx.step(options.indexOf(o)); onSelect(o.value) },
                Modifier.onPlaced { c -> val at = c.positionInParent().x.toInt() to c.size.width; if (spots[o.value] != at) spots[o.value] = at },
                icon = o.icon, count = o.count, bare = true, quiet = quiet, menu = menu?.invoke(o.value).orEmpty(),
            )
        }
        Spacer(Modifier.width(2.dp))
    }
}

/** 圓角進度條；低刺激模式不跑動畫。 */
@Composable
fun LifaProgressBar(fraction: Float, modifier: Modifier = Modifier, color: Color = LifaTheme.colors.mint, height: Dp = 12.dp, marks: List<Float> = emptyList()) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(motion.ms(600)), label = "bar")
    Canvas(modifier.fillMaxWidth().height(height).semantics { stateDescription = "${(fraction.coerceIn(0f, 1f) * 100).toInt()}%" }) {
        val r = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(p.mix(p.ink, if (p.isDark) 0.18f else 0.09f), cornerRadius = r)
        if (f > 0f) drawRoundRect(color, size = Size((size.width * f).coerceAtLeast(size.height), size.height), cornerRadius = r)
        marks.forEach { m -> val x = size.width * m; drawLine(p.wood, Offset(x, 0f), Offset(x, size.height), strokeWidth = 3.dp.toPx()) }
    }
}

/** 大數字（等寬）：鈴錢、倒數。 */
@Composable
fun BigNumber(text: String, modifier: Modifier = Modifier, color: Color = LifaTheme.colors.ink) {
    Text(text, modifier = modifier, color = color, style = MaterialTheme.typography.displaySmall.merge(TabularNumbers), maxLines = 1)
}

/** − 數字 + 步進器（番茄鐘分鐘、循環數）。按鈕熱區 48dp。 */
@Composable
fun Stepper(value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier, min: Int = 0, max: Int = 999, step: Int = 1, label: String = "") {
    val p = LifaTheme.colors
    Row(modifier.clip(RoundedCornerShape(50)).background(p.mix(LifaTheme.app, 0.16f)), verticalAlignment = Alignment.CenterVertically) {
        if (label.isNotEmpty()) Text(label, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.weight(1f).padding(start = 16.dp), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        IconCircleButton("minus", "減少$label", { onChange((value - step).coerceAtLeast(min)) }, background = Color.Transparent)
        Text(value.toString(), style = MaterialTheme.typography.titleMedium.merge(TabularNumbers), color = p.ink, modifier = Modifier.defaultMinSize(minWidth = 36.dp), textAlign = TextAlign.Center)
        IconCircleButton("plus", "增加$label", { onChange((value + step).coerceAtMost(max)) }, background = Color.Transparent)
    }
}

/** 開關列：整列都可以點。 */
@Composable
fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, subtitle: String = "", icon: String? = null) {
    val p = LifaTheme.colors
    Row(
        modifier.fillMaxWidth().defaultMinSize(minHeight = LifaTheme.sizes.minTouch).clip(RoundedCornerShape(18.dp))
            .toggleable(checked, role = Role.Switch) { v -> SoundFx.tap(if (v) Cue.ON else Cue.OFF) { onChange(v) } }.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { LifaIcon(icon, null, tint = p.ink2); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = p.ink)
            if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.ink2)
        }
        Switch(
            checked = checked, onCheckedChange = null, // 整列就是開關
            colors = SwitchDefaults.colors(checkedTrackColor = p.mint, checkedThumbColor = p.surface, uncheckedTrackColor = p.surface2, uncheckedThumbColor = p.ink3, uncheckedBorderColor = p.line),
        )
    }
}

/** 空狀態：溫柔地說「這裡很適合休息」，而不是「你什麼都沒做」。 */
@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier, icon: String = "leaf", /** 可以先放哪一份範例（Starter） */ starter: String = "", action: (@Composable () -> Unit)? = null) {
    val p = LifaTheme.colors
    Column(
        modifier.fillMaxWidth().clip(LifaShape.card).background(p.surface.copy(alpha = 0.6f)).dashedBorder(p.line2, 26.dp)
            .padding(horizontal = 16.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyScene(icon)
        Spacer(Modifier.height(10.dp))
        val say = app.everley.lifaos.ui.i18n.Lang.t(text); val style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val room = with(androidx.compose.ui.platform.LocalDensity.current) { (maxWidth.toPx() / style.fontSize.toPx()).toInt() }
            Text(remember(say, room) { phrases(say, room) }, style = style, color = p.ink2, textAlign = TextAlign.Center)
        }
        if (action != null) { Spacer(Modifier.height(12.dp)); action() }
        val put = LocalStarter.current; if (starter.isNotBlank() && put != null) { Spacer(Modifier.height(8.dp)); NookButton("先放一份範例來改", { put(starter) }, kind = ButtonKind.GHOST, icon = "copy", small = true) }
    }
}

/** 一行放得下 [room] 個字；放不下就在標點後面換行，不把一個詞拆成兩半。英文照平常換 */
internal fun phrases(t: String, room: Int): String {
    if (t.length <= room || '\n' in t || t.count { it.code > 0x2E7F } < t.length / 2) return t
    val parts = Regex("[^，。；！？、]*[，。；！？、]+[」』）]*|[^，。；！？、]+$").findAll(t).map { it.value }.toList(); if (parts.any { it.length > room }) return t
    val lines = ArrayList<String>(); parts.forEach { x -> if (lines.isNotEmpty() && lines.last().length + x.length <= room && (lines.last().last() == '、' || lines.last().length + x.length <= room * 0.86f)) lines[lines.lastIndex] = lines.last() + x else lines += x }
    return lines.joinToString("\n")
}

/** 空頁面的小圖：那一頁的東西坐在一塊小草地上，後面有雲，旁邊長兩片葉子。每一頁的顏色跟著那一區。 */
@Composable
private fun EmptyScene(icon: String) {
    val p = LifaTheme.colors
    val c = LifaTheme.app
    val bob = rememberLoop(0f, 1f, 2600)
    Box(Modifier.size(196.dp, 124.dp), contentAlignment = Alignment.BottomCenter) {
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            val w = size.width; val h = size.height
            fun o(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(w * x, h * y)
            drawCircle(p.mix(p.star, 0.42f).copy(alpha = 0.7f), h * 0.17f, o(0.80f, 0.26f + 0.02f * bob.value))
            val cloud = p.surface.copy(alpha = if (p.isDark) 0.16f else 0.95f)
            val dx = 0.02f * bob.value
            listOf(Triple(0.18f, 0.34f, 0.10f), Triple(0.26f, 0.29f, 0.13f), Triple(0.35f, 0.35f, 0.09f)).forEach { (x, y, r) -> drawCircle(cloud, h * r, o(x + dx, y)) }
            drawRoundRect(cloud, o(0.13f + dx, 0.34f), androidx.compose.ui.geometry.Size(w * 0.27f, h * 0.11f), androidx.compose.ui.geometry.CornerRadius(h * 0.06f))
            drawOval(p.mix(c, 0.34f), o(0.10f, 0.76f), androidx.compose.ui.geometry.Size(w * 0.80f, h * 0.22f))
            drawOval(p.mix(p.leaf, 0.5f), o(0.13f, 0.74f), androidx.compose.ui.geometry.Size(w * 0.74f, h * 0.18f))
            listOf(0.24f to -24f, 0.75f to 22f).forEach { (x, r) -> val at = o(x, 0.80f); rotateBy(r + 4f * bob.value, at) { drawOval(p.mix(p.leaf, 0.85f), androidx.compose.ui.geometry.Offset(at.x - h * 0.045f, at.y - h * 0.24f), androidx.compose.ui.geometry.Size(h * 0.09f, h * 0.24f)) } }
        }
        LifaIcon(icon, null, Modifier.padding(bottom = 20.dp).graphicsLayer { translationY = -bob.value * 3.dp.toPx() }, size = 66.dp)
    }
}

private inline fun androidx.compose.ui.graphics.drawscope.DrawScope.rotateBy(deg: Float, at: androidx.compose.ui.geometry.Offset, draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) = withTransform({ rotate(deg, at) }, draw)

/** 紅點徽章（未讀、可領取）。顏色是溫和的珊瑚色，不是警告紅。 */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    val p = LifaTheme.colors
    Box(
        modifier.defaultMinSize(minWidth = 22.dp, minHeight = 22.dp).clip(CircleShape).background(p.dot).border(3.dp, p.surface, CircleShape)
            .padding(horizontal = 6.dp).semantics { contentDescription = "$count 個新項目" },
        contentAlignment = Alignment.Center,
    ) {
        Text(if (count > 99) "99+" else count.toString(), color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
    }
}

/** 清單項目（網頁版 .li）：白色膠囊、42dp 圓形圖示、整列可點，按下會輕輕縮一下。 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    icon: String? = null,
    iconTint: Color = LifaTheme.colors.mint,
    onClick: (() -> Unit)? = null,
    menu: List<QuickItem> = emptyList(),
    trailing: (@Composable () -> Unit)? = null,
) {
    // 選單裡有「刪」的往左滑就是刪，有「完成」的往右滑就是完成；都能復原
    val del = menu.firstOrNull { it.icon == "trash" }; val ok = menu.firstOrNull { it.icon == "check" }
    if (del == null && ok == null) ListRowBody(title, modifier, subtitle, icon, iconTint, onClick, menu, trailing)
    else SlideRow(ok?.action, del?.action, modifier, rightText = ok?.label ?: "完成", leftText = del?.label ?: "拿掉") { ListRowBody(title, Modifier, subtitle, icon, iconTint, onClick, menu, trailing) }
}

@Composable
private fun ListRowBody(title: String, modifier: Modifier, subtitle: String, icon: String?, iconTint: Color, onClick: (() -> Unit)?, menu: List<QuickItem>, trailing: (@Composable () -> Unit)?) {
    val p = LifaTheme.colors
    val quick = rememberQuick(title, menu)
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Row(
        modifier.fillMaxWidth().quickDraw(quick).then(if (onClick != null) Modifier.squish(source, 0.965f).focusRing(source, 29.dp, 1.dp) else Modifier).defaultMinSize(minHeight = 58.dp).clip(RoundedCornerShape(29.dp)).background(p.surface)
            .then(if (onClick != null) Modifier.clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick) else Modifier)
            .quickTouch(quick)
            .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(p.mix(iconTint, if (p.isDark) 0.3f else 0.2f)), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 27.dp, tint = p.inkOf(iconTint)) }
            Spacer(Modifier.width(12.dp))
        } else Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink)
            if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2)
        }
        if (trailing != null) trailing() else if (onClick != null) LifaIcon("chev", null, size = 18.dp, tint = p.ink3)
    }
}

/** 虛線外框（空狀態、新增方塊）。 */
fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 3.dp): Modifier = drawBehind {
    val w = width.toPx()
    drawRoundRect(
        color, topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w), cornerRadius = CornerRadius(radius.toPx()),
        style = androidx.compose.ui.graphics.drawscope.Stroke(w, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(w * 2.2f, w * 1.6f))),
    )
}

/** 縫線：膠囊裡面一圈細細的虛線，像布標。 */
fun Modifier.dashedInner(color: Color, inset: Dp = 4.dp): Modifier = drawBehind {
    val i = inset.toPx(); val w = 1.6.dp.toPx()
    drawRoundRect(
        color, topLeft = Offset(i, i), size = Size(size.width - i * 2, size.height - i * 2), cornerRadius = CornerRadius((size.height - i * 2) / 2),
        style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))),
    )
}

/** 新增方塊（網頁版 .add-tile）：虛線膠囊，「＋ 新增 xxx」。 */
@Composable
fun AddTile(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val feedback = rememberTapFeedback()
    Row(
        modifier.fillMaxWidth().padding(top = 12.dp).defaultMinSize(minHeight = 54.dp).clip(RoundedCornerShape(27.dp))
            .background(p.surface.copy(alpha = 0.55f)).dashedBorder(p.mix(LifaTheme.app, 0.45f, p.line2), 27.dp)
            .clickable(role = Role.Button) { feedback(); onClick() },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        LifaIcon("plus", null, size = 18.dp, tint = p.ink2)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = p.ink2)
    }
}

/** 背景小圖案（24×24，全部原創的簡單形狀）。 */
object Motifs {
    fun path(id: String): String = when (id) {
        "adventure" -> "M5 3h2.6v18H5zM8.6 4c4-2 6 2 11 0v8.5c-5 2-7-2-11 0z"
        "market" -> "M12 5c-5-3-9 1-8 7s5 9 8 7c3 2 7-1 8-7s-3-10-8-7zM12 5c0-2 1.5-3.5 3.5-3.5c0 2-1.5 3.5-3.5 3.5z"
        "workshop" -> "M4 4h12a3 3 0 0 1 3 3v3H4zM8.5 11h4V21h-4z"
        "manifest" -> "M15 3a9.5 9.5 0 1 0 6 13a8 8 0 0 1-6-13zM19.5 2.5l1 2.8 2.8 1-2.8 1-1 2.8-1-2.8-2.8-1 2.8-1z"
        "letters" -> "M3 5h18l-9 7.5zM2 7l10 8 10-8v12H2z"
        "tea" -> "M4 8h12v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5zM16 9.500h2a2.600 2.600 0 0 1 0 5.200h-2zM8 6c-1-1.300 1-1.800 0-3.200M12 6c-1-1.300 1-1.800 0-3.200"
        "campus" -> "M12 4L1 9.500l11 5.500 11-5.500zM5.500 13.500V18c3.500 3 9.500 3 13 0v-4.500L12 17zM21 11h1.600v6H21z"
        "nest" -> "M12 3L2 12h3v9h5v-6h4v6h5v-9h3z"
        "life" -> "M5 4h2V2h2v2h6V2h2v2h2v17H5zM7 9v10h10V9z"
        "outer" -> "M12 7a5 5 0 1 0 0 10a5 5 0 0 0 0-10zM11 1h2v4h-2zM11 19h2v4h-2zM1 11h4v2H1zM19 11h4v2h-4z"
        "haven" -> "M12 4C5 4 2 10 3 14c2 4 6 6 9 7c3-1 7-3 9-7C22 10 19 4 12 4zM12 8v9M7 9l3 8M17 9l-3 8"
        else -> "M4 20C2 10 8 3 21 3C21 15 15 22 6 19L12 11L4.5 21z"
    }
}
