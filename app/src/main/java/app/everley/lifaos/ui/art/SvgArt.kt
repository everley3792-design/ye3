package app.everley.lifaos.ui.art

import android.util.Xml
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import app.everley.lifaos.ui.theme.LifaPalette
import app.everley.lifaos.ui.theme.LifaTheme
import java.io.StringReader
import org.xmlpull.v1.XmlPullParser

/**
 * 迷你 SVG 繪製器：把網頁版的原創插畫（怪物、寶箱、扭蛋機、夢想房間……）原樣搬到 Compose。
 * 支援 path／circle／ellipse／rect／line／text／g／clipPath、translate／rotate／scale、
 * fill／stroke／opacity／虛線、var(--c-xxx) 主題色。class 可以掛動畫（[SvgAnim]）。
 */
class SvgNode(val tag: String, val attrs: Map<String, String>, val children: List<SvgNode>, val text: String = "") {
    /** 形狀只算一次，之後每一格直接重畫 */
    internal val shape: Path? by lazy(LazyThreadSafetyMode.PUBLICATION) { shapePath(this) }
    internal val classes: List<String> by lazy(LazyThreadSafetyMode.PUBLICATION) { cls.split(' ').filter { it.isNotBlank() } }
    internal val baseAlpha: Float = attrs["opacity"]?.toFloatOrNull() ?: 1f
    internal val hidden: Boolean = attrs["display"] == "none" || attrs["visibility"] == "hidden"
    /** transform 只解析一次 */
    internal val ops: List<Pair<String, List<Float>>> = attrs["transform"]?.let { t -> TF.findAll(t).map { it.groupValues[1] to nums(it.groupValues[2]) }.toList() } ?: emptyList()
    internal val origin: Offset? by lazy(LazyThreadSafetyMode.PUBLICATION) { attrs["transform-origin"]?.let { o -> nums(o).let { l -> Offset(l.getOrElse(0) { 0f }, l.getOrElse(1) { 0f }) } } }
    /** 樣式依上層算一次就記著（上層也是記著的同一個物件），動畫每一格不用重算 */
    private var styleOf: Style? = null
    private var styleMemo: Style? = null
    internal fun style(parent: Style): Style { if (styleOf !== parent) { styleMemo = parent.child(attrs); styleOf = parent }; return styleMemo!! }
    /** 在背景先把形狀都算好 */
    internal fun prepare() { classes; shape; children.forEach { it.prepare() } }
    val cls: String get() = attrs["class"].orEmpty()
}

class SvgDoc(val viewBox: Rect, val root: SvgNode, val clips: Map<String, SvgNode>)

/** 某個 class 在時間 t（秒）時要套的位移／旋轉／縮放／透明度。 */
data class SvgAnim(
    val dx: Float = 0f, val dy: Float = 0f, val rotate: Float = 0f, val pivot: Offset? = null,
    val scaleX: Float = 1f, val scaleY: Float = 1f, val alpha: Float = 1f,
)

object SvgParser {
    private val cache = java.util.concurrent.ConcurrentHashMap<String, SvgDoc>()

    fun cached(svg: String): SvgDoc? = cache[svg]

    /** 可以在任何執行緒呼叫；形狀也一起算好。 */
    fun parse(svg: String): SvgDoc = cache[svg] ?: doParse(svg).also { d -> d.root.prepare(); d.clips.values.forEach { it.prepare() }; cache[svg] = d }

    internal fun doParse(svg: String): SvgDoc {
        val pp = Xml.newPullParser()
        pp.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        pp.setInput(StringReader(svg))
        val stack = ArrayDeque<Triple<String, Map<String, String>, MutableList<SvgNode>>>()
        val text = StringBuilder()
        var root: SvgNode? = null
        val clips = HashMap<String, SvgNode>()
        while (true) {
            when (pp.next()) {
                XmlPullParser.START_TAG -> {
                    val a = HashMap<String, String>()
                    for (i in 0 until pp.attributeCount) a[pp.getAttributeName(i)] = pp.getAttributeValue(i)
                    a["style"]?.split(';')?.forEach { kv -> val k = kv.substringBefore(':').trim(); val v = kv.substringAfter(':', "").trim(); if (k.isNotEmpty() && v.isNotEmpty()) a.putIfAbsent(k, v) }
                    stack.addLast(Triple(pp.name, a, mutableListOf()))
                    text.clear()
                }
                XmlPullParser.TEXT -> text.append(pp.text)
                XmlPullParser.END_TAG -> {
                    val (tag, a, kids) = stack.removeLast()
                    val node = SvgNode(tag, a, kids, if (tag == "text") text.toString().trim() else "")
                    if (tag == "clipPath") a["id"]?.let { clips[it] = node }
                    if (stack.isEmpty()) root = node else if (tag != "clipPath") stack.last().third.add(node)
                }
                XmlPullParser.END_DOCUMENT -> break
            }
        }
        val r = root ?: SvgNode("svg", emptyMap(), emptyList())
        val vb = r.attrs["viewBox"]?.trim()?.split(Regex("[\\s,]+"))?.mapNotNull { it.toFloatOrNull() }
        val box = if (vb != null && vb.size == 4) Rect(vb[0], vb[1], vb[0] + vb[2], vb[1] + vb[3])
        else Rect(0f, 0f, r.attrs["width"]?.toFloatOrNull() ?: 100f, r.attrs["height"]?.toFloatOrNull() ?: 100f)
        return SvgDoc(box, r, clips)
    }
}

private val TF = Regex("(translate|rotate|scale)\\(([^)]*)\\)")
private val CLIP = Regex("#([^)\"']+)")
private val ROOT_STYLE by lazy { Style() }
private val NUM = Regex("-?\\d*\\.?\\d+(?:e-?\\d+)?")
private fun nums(s: String) = NUM.findAll(s).map { it.value.toFloat() }.toList()

/** 主題色：var(--c-ink) 之類的名字對到調色盤。 */
fun themeColor(name: String, p: LifaPalette): Color? = when (name.removePrefix("--c-").substringBefore('-')) {
    "ink" -> if (name.endsWith("ink2")) p.ink2 else p.ink
    "surface" -> p.surface; "paper" -> p.paper; "line" -> p.line
    "mint" -> p.mint; "leaf" -> p.leaf; "ice" -> p.ice; "wood" -> p.wood; "sakura" -> p.sakura
    "star" -> p.star; "indigo" -> p.indigo; "coral" -> p.coral; "orange" -> p.orange; "sprout" -> p.sprout
    else -> null
}

private val colorMemo = HashMap<String, Color?>()
private var colorMemoFor: LifaPalette? = null

/** 繪製時用的版本：同一套主題裡每個顏色字串只解析一次（只在主執行緒用）。 */
private fun svgColor(raw: String?, p: LifaPalette): Color? {
    if (raw == null) return null
    if (colorMemoFor !== p) { colorMemo.clear(); colorMemoFor = p }
    if (raw in colorMemo) return colorMemo[raw]
    return parseSvgColor(raw, p).also { colorMemo[raw] = it }
}

fun parseSvgColor(raw: String?, p: LifaPalette): Color? {
    val v = raw?.trim() ?: return null
    if (v.isEmpty() || v == "none" || v == "transparent") return null
    if (v.startsWith("var(")) return themeColor(v.removePrefix("var(").substringBefore(')').substringBefore(',').trim(), p)
    if (v.startsWith("#")) {
        val h = v.drop(1)
        val full = when (h.length) { 3 -> h.map { "$it$it" }.joinToString(""); 6 -> h; 8 -> h; else -> return null }
        val n = full.toLongOrNull(16) ?: return null
        return if (full.length == 8) Color((n and 0xFF) shl 24 or (n shr 8)) else Color(0xFF000000 or n)
    }
    if (v.startsWith("rgb")) {
        val n = nums(v)
        if (n.size >= 3) return Color(n[0] / 255f, n[1] / 255f, n[2] / 255f, if (n.size >= 4) n[3].coerceIn(0f, 1f) else 1f)
    }
    return when (v) { "white" -> Color.White; "black" -> Color.Black; "currentColor" -> p.ink; else -> null }
}

internal class Style(
    val fill: String? = "#000", val stroke: String? = null, val strokeWidth: Float = 1f, val opacity: Float = 1f,
    val fillOpacity: Float = 1f, val strokeOpacity: Float = 1f, val cap: StrokeCap = StrokeCap.Butt, val join: StrokeJoin = StrokeJoin.Miter,
    val dash: FloatArray? = null, val fontSize: Float = 16f, val bold: Boolean = false, val anchor: String = "start",
) {
    fun child(a: Map<String, String>) = Style(
        fill = a["fill"] ?: fill, stroke = a["stroke"] ?: stroke,
        strokeWidth = a["stroke-width"]?.let { nums(it).firstOrNull() } ?: strokeWidth,
        opacity = 1f,
        fillOpacity = a["fill-opacity"]?.toFloatOrNull() ?: fillOpacity,
        strokeOpacity = a["stroke-opacity"]?.toFloatOrNull() ?: strokeOpacity,
        cap = when (a["stroke-linecap"]) { "round" -> StrokeCap.Round; "square" -> StrokeCap.Square; null -> cap; else -> StrokeCap.Butt },
        join = when (a["stroke-linejoin"]) { "round" -> StrokeJoin.Round; "bevel" -> StrokeJoin.Bevel; null -> join; else -> StrokeJoin.Miter },
        dash = a["stroke-dasharray"]?.let { d -> nums(d).takeIf { it.isNotEmpty() }?.let { l -> (if (l.size % 2 == 1) l + l else l).toFloatArray() } } ?: dash,
        fontSize = a["font-size"]?.let { nums(it).firstOrNull() } ?: fontSize,
        bold = a["font-weight"]?.let { it == "bold" || (it.toIntOrNull() ?: 400) >= 600 } ?: bold,
        anchor = a["text-anchor"] ?: anchor,
    )
}

private fun DrawScope.applyTransform(ops: List<Pair<String, List<Float>>>, block: DrawScope.() -> Unit) {
    if (ops.isEmpty()) { block(); return }
    withTransform({
        ops.forEach { (op, n) ->
            when (op) {
                "translate" -> translate(n.getOrElse(0) { 0f }, n.getOrElse(1) { 0f })
                "rotate" -> rotate(n.getOrElse(0) { 0f }, Offset(n.getOrElse(1) { 0f }, n.getOrElse(2) { 0f }))
                "scale" -> scale(n.getOrElse(0) { 1f }, n.getOrElse(1) { n.getOrElse(0) { 1f } }, Offset.Zero)
            }
        }
    }) { block() }
}

private val pathCache = HashMap<String, Path>()
private fun pathOf(d: String): Path = synchronized(pathCache) { pathCache.getOrPut(d) { runCatching { PathParser().parsePathString(d).toPath() }.getOrElse { Path() } } }

private class Ctx(
    val doc: SvgDoc, val p: LifaPalette, val tm: TextMeasurer?, val t: Float, val anim: (String, Float) -> SvgAnim?,
    val colorOverride: (String) -> String?,
)

private fun DrawScope.drawShape(path: Path, s: Style, alpha: Float, c: Ctx) {
    svgColor(s.fill?.let { c.colorOverride(it) ?: it }, c.p)?.let { col -> drawPath(path, col, alpha = (alpha * s.fillOpacity * col.alpha).coerceIn(0f, 1f), style = Fill) }
    svgColor(s.stroke?.let { c.colorOverride(it) ?: it }, c.p)?.let { col ->
        if (s.strokeWidth > 0f) drawPath(
            path, col.copy(alpha = 1f), alpha = (alpha * s.strokeOpacity * col.alpha).coerceIn(0f, 1f),
            style = Stroke(width = s.strokeWidth, cap = s.cap, join = s.join, pathEffect = s.dash?.let { PathEffect.dashPathEffect(it) }),
        )
    }
}

private fun DrawScope.drawNode(n: SvgNode, parent: Style, parentAlpha: Float, c: Ctx) {
    if (n.hidden) return
    val s = n.style(parent)
    var alpha = parentAlpha * n.baseAlpha
    val anims = if (n.classes.isEmpty()) emptyList() else n.classes.mapNotNull { c.anim(it, c.t) }
    anims.forEach { alpha *= it.alpha }
    if (alpha <= 0.001f) return
    val a = n.attrs
    fun f(k: String, d: Float = 0f) = a[k]?.let { nums(it).firstOrNull() } ?: d
    val body: DrawScope.() -> Unit = {
        when (n.tag) {
            "svg", "g", "a" -> {
                val clipId = a["clip-path"]?.let { CLIP.find(it)?.groupValues?.get(1) }
                val clip = clipId?.let { c.doc.clips[it] }?.children?.firstOrNull()?.shape
                if (clip != null) clipPath(clip) { n.children.forEach { drawNode(it, s, alpha, c) } }
                else n.children.forEach { drawNode(it, s, alpha, c) }
            }
            "text" -> c.tm?.let { tm ->
                val col = parseSvgColor(s.fill?.let { c.colorOverride(it) ?: it }, c.p) ?: c.p.ink
                val layout = tm.measure(n.text, TextStyle(color = col, fontSize = s.fontSize.sp, fontWeight = if (s.bold) FontWeight.Bold else FontWeight.Normal))
                // SVG 的 font-size 是 viewBox 單位：量的時候用 sp，再縮回 viewBox；y 是基線
                val scale = 1f / (density * fontScale)
                val w = layout.size.width * scale
                val x = f("x") - when (s.anchor) { "middle" -> w / 2f; "end" -> w; else -> 0f }
                val y = f("y") - layout.firstBaseline * scale
                withTransform({ translate(x, y); scale(scale, scale, Offset.Zero) }) { drawText(layout, alpha = alpha.coerceIn(0f, 1f)) }
            }
            else -> n.shape?.let { drawShape(it, s, alpha, c) }
        }
    }
    val withAnim: DrawScope.() -> Unit = {
        if (anims.isEmpty()) body() else {
            withTransform({
                anims.forEach { an ->
                    translate(an.dx, an.dy)
                    val pv = an.pivot ?: n.origin ?: Offset.Zero
                    if (an.rotate != 0f) rotate(an.rotate, pv)
                    if (an.scaleX != 1f || an.scaleY != 1f) scale(an.scaleX, an.scaleY, pv)
                }
            }) { body() }
        }
    }
    applyTransform(n.ops, withAnim)
}

private fun shapePath(n: SvgNode): Path? {
    val a = n.attrs
    fun f(k: String, d: Float = 0f) = a[k]?.let { nums(it).firstOrNull() } ?: d
    return when (n.tag) {
        "path" -> a["d"]?.let { pathOf(it) }
        "circle" -> Path().apply { val r = f("r"); addOval(Rect(f("cx") - r, f("cy") - r, f("cx") + r, f("cy") + r)) }
        "ellipse" -> Path().apply { addOval(Rect(f("cx") - f("rx"), f("cy") - f("ry"), f("cx") + f("rx"), f("cy") + f("ry"))) }
        "rect" -> Path().apply {
            val rx = a["rx"]?.let { nums(it).firstOrNull() } ?: a["ry"]?.let { nums(it).firstOrNull() } ?: 0f
            val ry = a["ry"]?.let { nums(it).firstOrNull() } ?: rx
            val w = a["width"]?.let { if (it.endsWith("%")) null else nums(it).firstOrNull() } ?: 10_000f
            val h = a["height"]?.let { if (it.endsWith("%")) null else nums(it).firstOrNull() } ?: 10_000f
            addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(Offset(f("x"), f("y")), Size(w, h)), CornerRadius(rx, ry)))
        }
        "line" -> Path().apply { moveTo(f("x1"), f("y1")); lineTo(f("x2"), f("y2")) }
        "polygon", "polyline" -> a["points"]?.let { pts -> val l = nums(pts); Path().apply { if (l.size >= 2) { moveTo(l[0], l[1]); var i = 2; while (i + 1 < l.size) { lineTo(l[i], l[i + 1]); i += 2 }; if (n.tag == "polygon") close() } } }
        else -> null
    }
}

/**
 * 畫一張 SVG。anim 依 class 給動畫；低刺激模式時間凍結在 0。
 * colorOverride 可以把某個顏色字串換掉（例如扭蛋機機身色）。
 */
@Composable
fun SvgArt(
    svg: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    animated: Boolean = true,
    periodMs: Int = 4000,
    /** true：像 preserveAspectRatio="slice" 一樣鋪滿，多的裁掉 */
    fill: Boolean = false,
    colorOverride: (String) -> String? = { null },
    anim: (cls: String, t: Float) -> SvgAnim? = DefaultAnims::of,
) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    // 看過的圖直接用；沒看過的在背景解析，畫面不會停下來等
    val loaded by androidx.compose.runtime.produceState(SvgParser.cached(svg), svg) { value = SvgParser.cached(svg) ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { SvgParser.parse(svg) } }
    val tm = rememberTextMeasurer()
    val run = animated && motion.enabled
    // 時間只在繪製階段讀：動畫每一格只重畫這張圖，不會讓整個畫面重組
    val time = if (run) {
        rememberInfiniteTransition(label = "svg").animateFloat(0f, periodMs / 1000f, infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart), label = "t")
    } else null
    Canvas((if (run) modifier.graphicsLayer {} else modifier).then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)) {
        val doc = loaded ?: return@Canvas
        val vb = doc.viewBox
        val sc = if (fill) maxOf(size.width / vb.width, size.height / vb.height) else minOf(size.width / vb.width, size.height / vb.height)
        val ox = (size.width - vb.width * sc) / 2f - vb.left * sc
        val oy = (size.height - vb.height * sc) / 2f - vb.top * sc
        withTransform({ translate(ox, oy); scale(sc, sc, Offset.Zero) }) {
            drawNode(doc.root, ROOT_STYLE, 1f, Ctx(doc, p, tm, time?.value ?: 0f, anim, colorOverride))
        }
    }
}

/** 網頁版 CSS 動畫的對應（class 名稱 → 動作）。週期都是 [SvgArt] 的 periodMs 內循環。 */
object DefaultAnims {
    private fun wave(t: Float, period: Float, phase: Float = 0f) = kotlin.math.sin(((t / period) + phase) * 2 * Math.PI).toFloat()
    fun of(cls: String, t: Float): SvgAnim? = when (cls) {
        "mb" -> SvgAnim(dy = wave(t, 2f) * 3f, scaleY = 1f + wave(t, 2f, .25f) * 0.025f, pivot = Offset(0f, 40f))
        "eyes" -> { val ph = (t % 4f); SvgAnim(scaleY = if (ph in 3.7f..3.85f) 0.15f else 1f, pivot = Offset(0f, 0f)) }
        "steam" -> SvgAnim(dy = -((t % 2f) / 2f) * 6f, alpha = 1f - (t % 2f) / 2f * 0.7f)
        "wing" -> SvgAnim(rotate = wave(t, 0.5f) * 14f, pivot = Offset(24f, 22f))
        "float-cap" -> SvgAnim(dy = wave(t, 2f) * 2.5f)
        "cloud-drift" -> SvgAnim(dx = wave(t, 8f) * 10f)
        "breeze" -> SvgAnim(dy = wave(t, 2f) * 3f, alpha = 0.6f + 0.4f * (wave(t, 2f) * 0.5f + 0.5f))
        "lid" -> SvgAnim(rotate = (wave(t, 2f) * 0.5f + 0.5f).let { if (it > 0.85f) -(it - 0.85f) * 40f else 0f })
        "knob" -> null
        "twinkle" -> SvgAnim(alpha = 0.55f + 0.45f * (wave(t, 1.6f) * 0.5f + 0.5f))
        "sway" -> SvgAnim(rotate = wave(t, 4f) * 2.2f, pivot = Offset(40f, 88f))
        "bob" -> SvgAnim(dy = wave(t, 3f) * 2f)
        else -> null
    }
}
