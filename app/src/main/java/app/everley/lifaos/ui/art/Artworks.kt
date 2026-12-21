package app.everley.lifaos.ui.art

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.theme.hexColor

/**
 * Lifa OS 的原創插畫（與網頁版同一套，全部原創、扁平 Q 版）。
 * 每張都是一段 SVG，交給 [SvgArt] 畫；動畫由 class 決定，低刺激模式自動停下。
 */
object Art {
    private const val INK = "#2b2640"

    private fun hex(c: Color): String = "#%02X%02X%02X".format((c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt())
    private fun mix(a: String, b: String, f: Float) = hex(lerp(hexColor(b), hexColor(a), f))

    /** Boss 怪物：slime／fog／maze／ghost／其他（雲朵）。mood = idle｜hit｜dead */
    fun monster(shape: String, color: String, mood: String = "idle"): String {
        val c = hex(hexColor(color, Color(0xFF8FD66B)))
        val dark = mix(c, INK, 0.62f)
        val light = mix(c, "#FFFFFF", 0.55f)
        val eyes = when (mood) {
            "hit" -> """<path d="M-14 -4l8 6M-6 -4l-8 6M6 -4l8 6M14 -4l-8 6" stroke="$INK" stroke-width="3" stroke-linecap="round" fill="none"/>"""
            "dead" -> """<path d="M-15 0h10M5 0h10" stroke="$INK" stroke-width="3" stroke-linecap="round" fill="none"/>"""
            else -> """<g class="eyes"><ellipse cx="-11" cy="0" rx="4.5" ry="6" fill="$INK"/><ellipse cx="11" cy="0" rx="4.5" ry="6" fill="$INK"/><circle cx="-9.5" cy="-2" r="1.6" fill="#fff"/><circle cx="12.5" cy="-2" r="1.6" fill="#fff"/></g>"""
        }
        val mouth = if (mood == "hit") """<ellipse cx="0" cy="14" rx="6" ry="5" fill="$INK"/>""" else """<path d="M-8 12q8 8 16 0" stroke="$INK" stroke-width="3" fill="none" stroke-linecap="round"/>"""
        val cheeks = """<ellipse cx="-22" cy="9" rx="5" ry="3" fill="#FF93B0" opacity=".7"/><ellipse cx="22" cy="9" rx="5" ry="3" fill="#FF93B0" opacity=".7"/>"""
        val face = eyes + cheeks + mouth
        val body = when (shape) {
            "slime" -> """<g class="mb"><path d="M-50 32c-6-30 10-62 50-62s56 32 50 62c-8 8-100 8-100 0z" fill="$c"/><ellipse cx="-24" cy="-14" rx="14" ry="7" fill="$light" opacity=".7" transform="rotate(-24 -24 -14)"/><path d="M-14 -34l6-14 6 14z M10 -34l6-14 6 14z" fill="$dark"/><g transform="translate(0 -2)">$face</g></g>"""
            "fog" -> """<g class="mb"><g fill="$c"><circle cx="-34" cy="8" r="26"/><circle cx="0" cy="-12" r="34"/><circle cx="34" cy="8" r="26"/><rect x="-52" y="8" width="104" height="26" rx="13"/></g><circle cx="-14" cy="-24" r="9" fill="$light" opacity=".6"/><g transform="translate(0 4)">$face</g><g class="steam" fill="none" stroke="$dark" stroke-width="3" stroke-linecap="round"><path d="M-30 -48q-6 -8 0 -14"/><path d="M0 -52q-6 -8 0 -14"/><path d="M30 -48q-6 -8 0 -14"/></g></g>"""
            "maze" -> """<g class="mb"><rect x="-46" y="-42" width="92" height="84" rx="14" fill="$c"/><path d="M-34 -30h56v20h-40v18h50v18h-66" fill="none" stroke="$dark" stroke-width="5" stroke-linecap="round" stroke-linejoin="round" opacity=".5"/><rect x="-60" y="14" width="18" height="10" rx="5" fill="$dark"/><rect x="42" y="-8" width="18" height="10" rx="5" fill="$dark"/><g>$face</g></g>"""
            "ghost" -> """<g class="mb"><path d="M-44 40V-4c0-26 20-40 44-40s44 14 44 40v44l-14-10-15 10-15-10-15 10-15-10z" fill="$c"/><ellipse cx="-20" cy="-22" rx="12" ry="6" fill="$light" opacity=".6"/><g transform="translate(0 -2)">$face</g></g>"""
            else -> """<g class="mb"><path d="M0 -50c14 0 20 12 20 24 10-6 24 0 24 14 0 10-8 14-14 16 6 4 10 12 4 22-6 8-18 8-34 8s-28 0-34-8c-6-10-2-18 4-22-6-2-14-6-14-16 0-14 14-20 24-14 0-12 6-24 20-24z" fill="$c"/><g>$face</g></g>"""
        }
        return """<svg viewBox="-70 -70 140 120"><ellipse cx="0" cy="44" rx="46" ry="6" fill="rgba(0,0,0,.14)"/>$body</svg>"""
    }

    val chest = """<svg viewBox="0 0 160 130"><ellipse cx="80" cy="120" rx="58" ry="8" fill="rgba(0,0,0,.12)"/>
<rect x="26" y="62" width="108" height="54" rx="10" fill="#C98A3F"/><rect x="26" y="84" width="108" height="8" fill="#A66E2B"/><rect x="72" y="78" width="16" height="20" rx="4" fill="#FFCF3F"/>
<g class="lid" transform-origin="26 62"><path d="M26 62c0-24 24-38 54-38s54 14 54 38z" fill="#E0A048"/><rect x="26" y="56" width="108" height="8" fill="#A66E2B"/></g></svg>"""

    /** 扭蛋機：機身色＋投幣口上的價格。 */
    fun gacha(bodyColor: String, costLabel: String): String {
        val body = hex(hexColor(bodyColor, Color(0xFF8B9DF2)))
        val caps = listOf(Triple(70, 70, "#FDC0C7"), Triple(100, 58, "#FFF563"), Triple(132, 72, "#81F1F7"), Triple(84, 96, "#9DFFB0"), Triple(118, 98, "#8B9DF2"), Triple(58, 100, "#F7A48B"), Triple(146, 100, "#FDC0C7"), Triple(100, 118, "#0CC6B8"))
        val capSvg = caps.joinToString("") { (x, y, c) ->
            """<g class="float-cap"><circle cx="$x" cy="$y" r="15" fill="$c" stroke="var(--c-ink)" stroke-width="2.5"/><path d="M${x - 15} ${y}h30" stroke="var(--c-ink)" stroke-width="2" fill="none"/><path d="M${x - 15} ${y}a15 15 0 0 0 30 0z" fill="#fff" stroke="var(--c-ink)" stroke-width="2.5"/></g>"""
        }
        val label = costLabel.replace("&", "").replace("<", "").replace(">", "")
        return """<svg viewBox="0 0 220 264">
<ellipse cx="110" cy="252" rx="80" ry="8" fill="rgba(120,96,60,.15)"/>
<g class="body">
<rect x="64" y="130" width="92" height="16" rx="6" fill="$body" stroke="var(--c-ink)" stroke-width="3"/>
<circle cx="110" cy="84" r="70" fill="rgba(235,251,248,.85)" stroke="var(--c-ink)" stroke-width="3"/>
<clipPath id="domeClip"><circle cx="110" cy="84" r="66"/></clipPath>
<g clip-path="url(#domeClip)">$capSvg</g>
<path d="M62 50a58 58 0 0 1 40-28" stroke="#fff" stroke-width="7" stroke-linecap="round" fill="none" opacity=".9"/>
<rect x="44" y="142" width="132" height="98" rx="24" fill="$body" stroke="var(--c-ink)" stroke-width="3"/>
<rect x="58" y="152" width="40" height="18" rx="9" fill="var(--c-surface)" stroke="var(--c-ink)" stroke-width="2.5"/>
<text x="78" y="165" text-anchor="middle" font-size="11" font-weight="700" fill="var(--c-ink)">$label</text>
<g class="knob"><circle cx="110" cy="194" r="20" fill="var(--c-surface)" stroke="var(--c-ink)" stroke-width="3"/><rect x="96" y="189" width="28" height="10" rx="5" fill="$body" stroke="var(--c-ink)" stroke-width="2.5"/></g>
<rect x="138" y="196" width="30" height="30" rx="10" fill="#4B3F35" stroke="var(--c-ink)" stroke-width="3"/>
<circle cx="66" cy="222" r="5" fill="var(--c-star)" stroke="var(--c-ink)" stroke-width="2"/><circle cx="82" cy="222" r="5" fill="var(--c-sakura)" stroke="var(--c-ink)" stroke-width="2"/>
</g>
<g class="drop"><circle cx="153" cy="200" r="11" fill="var(--c-star)" stroke="var(--c-ink)" stroke-width="2.5"/><path d="M142 200h22" stroke="var(--c-ink)" stroke-width="2" fill="none"/></g>
</svg>"""
    }

    val balloon = """<svg viewBox="0 0 40 60"><g class="bob"><path d="M20 3c-9 0-15 7-15 15 0 9 7 16 15 19 8-3 15-10 15-19 0-8-6-15-15-15z" fill="#FF7366"/><path d="M13 12c2-4 5-5 8-5" stroke="#fff" stroke-width="3" fill="none" stroke-linecap="round" opacity=".6"/><path d="M17 37l3 4 3-4z" fill="#E55A4E"/><path d="M20 41c-4 4 4 8 0 17" stroke="#8A6A4A" stroke-width="2" fill="none" stroke-linecap="round"/></g></svg>"""

    val pigeon = """<svg viewBox="0 0 60 44"><g class="bob"><ellipse cx="30" cy="26" rx="17" ry="11" fill="#fff" stroke="#CFE7F5" stroke-width="1"/><circle cx="46" cy="18" r="8" fill="#fff" stroke="#CFE7F5" stroke-width="1"/><path d="M53 18l7 2-7 3z" fill="#FFCF3F"/><circle cx="48" cy="16" r="1.6" fill="$INK"/><path class="wing" d="M24 22c-6-14-16-14-22-8 8 0 12 4 16 12z" fill="#CFE7F5"/><rect x="26" y="30" width="14" height="10" rx="2" fill="#FFE6A8" stroke="#E0A048" stroke-width="1.5"/><path d="M26 31l7 5 7-5" stroke="#E0A048" stroke-width="1.5" fill="none"/></g></svg>"""

    val seal = """<svg viewBox="0 0 120 120"><g fill="none" stroke="#2E7A32" stroke-width="4"><circle cx="60" cy="60" r="52" fill="rgba(157,255,176,.55)"/><circle cx="60" cy="60" r="42" stroke-dasharray="3 5"/></g>
<text x="60" y="52" text-anchor="middle" font-size="20" font-weight="700" fill="#2E7A32">4D</text>
<text x="60" y="74" text-anchor="middle" font-size="15" font-weight="700" fill="#2E7A32">已實現</text>
<path d="M42 84l6 6 12-12" stroke="#2E7A32" stroke-width="4" fill="none" stroke-linecap="round" stroke-linejoin="round" transform="translate(9 0)"/></svg>"""

    fun gem(color: String): String {
        val col = hex(hexColor(color, Color(0xFFB39CE6)))
        return """<svg viewBox="0 0 52 52"><g class="twinkle-none"><path d="M15 8h22l9 12-20 26L6 20z" fill="$col" stroke="var(--c-ink)" stroke-width="2.5" stroke-linejoin="round"/><path d="M6 20h40M20 8l-4 12 10 26 10-26-4-12" fill="none" stroke="var(--c-ink)" stroke-width="2" stroke-linejoin="round" opacity=".55"/><path d="M14 16l3-5" stroke="#fff" stroke-width="3" stroke-linecap="round" opacity=".8"/></g></svg>"""
    }

    val dreamRoom: String = buildString {
        append("""<svg viewBox="0 0 340 230">""")
        append("""<rect width="340" height="230" fill="#EAFBFB"/><rect y="168" width="340" height="62" fill="#E8DCC6"/>""")
        append("""<g stroke="#D7C9AE" stroke-width="1.5" fill="none">""")
        for (i in 0..6) append("""<path d="M${i * 56} 168 L${i * 56 - 30} 230"/>""")
        append("</g>")
        append("""<rect x="34" y="24" width="120" height="96" rx="14" fill="#BDEFF6" stroke="#fff" stroke-width="6"/>""")
        append("""<g class="cloud-drift"><ellipse cx="80" cy="60" rx="22" ry="10" fill="#fff"/><ellipse cx="96" cy="54" rx="14" ry="10" fill="#fff"/><ellipse cx="120" cy="86" rx="16" ry="7" fill="#fff" opacity=".8"/></g>""")
        append("""<path d="M94 24v96M34 72h120" stroke="#fff" stroke-width="5" fill="none"/>""")
        append("""<rect x="196" y="22" width="112" height="30" rx="10" fill="#fff" stroke="#CFE7E9" stroke-width="2"/><path d="M208 44h88" stroke="#CFE7E9" stroke-width="2" fill="none"/>""")
        append("""<circle cx="296" cy="31" r="2.5" fill="#56BA5A"/><text x="212" y="36" font-size="10" fill="#66AAAA">23°C</text>""")
        append("""<g class="breeze" fill="none" stroke="#81F1F7" stroke-width="3" stroke-linecap="round"><path d="M212 62c8 10 0 20 8 30"/><path d="M252 62c8 10 0 20 8 30"/><path d="M292 62c8 10 0 20 8 30"/></g>""")
        append("""<rect x="184" y="120" width="136" height="44" rx="12" fill="#FFFFFA" stroke="#E2D5BA" stroke-width="2"/><rect x="184" y="108" width="40" height="24" rx="10" fill="#fff" stroke="#E2D5BA" stroke-width="2"/>""")
        append("""<rect x="226" y="114" width="94" height="22" rx="8" fill="#D6F5EF"/><rect x="184" y="164" width="8" height="12" fill="#C48D3F"/><rect x="312" y="164" width="8" height="12" fill="#C48D3F"/>""")
        append("""<rect x="26" y="136" width="96" height="10" rx="4" fill="#C48D3F"/><rect x="34" y="146" width="6" height="30" fill="#A87634"/><rect x="108" y="146" width="6" height="30" fill="#A87634"/>""")
        append("""<rect x="44" y="112" width="44" height="24" rx="4" fill="#fff" stroke="#E2D5BA" stroke-width="2"/><path d="M98 136v-16l10-6" stroke="#4B3F35" stroke-width="2.5" fill="none" stroke-linecap="round"/><circle cx="110" cy="112" r="5" fill="#FFF563"/>""")
        append("""<path d="M146 176c-4-18 2-30 10-36M156 176c2-16 10-24 18-26M150 176c-8-12-14-14-20-14" stroke="#56BA5A" stroke-width="4" fill="none" stroke-linecap="round"/><rect x="138" y="170" width="30" height="20" rx="6" fill="#C48D3F"/>""")
        append("</svg>")
    }
}

/** 常用尺寸的捷徑。 */
@Composable
fun MonsterArt(shape: String, color: String, mood: String = "idle", size: Dp = 150.dp, modifier: Modifier = Modifier) {
    val svg = remember(shape, color, mood) { Art.monster(shape, color, mood) }
    SvgArt(svg, modifier.size(size), animated = mood == "idle", periodMs = 4000)
}

@Composable
fun ChestArt(size: Dp = 96.dp, modifier: Modifier = Modifier, animated: Boolean = true) = SvgArt(Art.chest, modifier.size(size, size * 0.81f), animated = animated, periodMs = 2000)

@Composable
fun GachaArt(color: String, costLabel: String, modifier: Modifier = Modifier, size: Dp = 200.dp) {
    val svg = remember(color, costLabel) { Art.gacha(color, costLabel) }
    SvgArt(svg, modifier.size(size, size * 1.2f), description = "扭蛋機", periodMs = 4000)
}

@Composable
fun BalloonArt(size: Dp = 40.dp, modifier: Modifier = Modifier) = SvgArt(Art.balloon, modifier.size(size * 0.67f, size), periodMs = 3000)

@Composable
fun PigeonArt(size: Dp = 60.dp, modifier: Modifier = Modifier) = SvgArt(Art.pigeon, modifier.size(size, size * 0.73f), periodMs = 3000)

@Composable
fun SealArt(size: Dp = 120.dp, modifier: Modifier = Modifier) = SvgArt(Art.seal, modifier.size(size), animated = false)

@Composable
fun GemArt(color: String, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val svg = remember(color) { Art.gem(color) }
    SvgArt(svg, modifier.size(size), animated = false)
}

@Composable
fun DreamRoomArt(modifier: Modifier = Modifier) = SvgArt(Art.dreamRoom, modifier, description = "涼爽乾淨的夢想房間", periodMs = 8000)
