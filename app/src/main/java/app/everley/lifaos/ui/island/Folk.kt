package app.everley.lifaos.ui.island

import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 島上的居民、玩家與毛孩（全部原創；居民以台灣的野生動物為靈感）。
 * 每個角色都是一段 SVG：frame 0 站、1 眨眼、2／3 走路、4 開心、5／6 背面走。
 * 畫布 116×156（原點 -8,-26），腳底中心在 (50,122)。
 */
data class Look(
    val skin: Int = 1, val hair: Int = 1, val hairColor: Int = 0, val outfit: Int = 1, val outfitColor: Int = 0, val hat: Int = 0, val hatColor: Int = 0,
) {
    companion object {
        val skins = listOf("#FFF0E2", "#FFE3CC", "#F6CDA6", "#E0AC7E", "#B98058", "#8A5A40")
        val hairs = listOf("short" to "短髮", "bob" to "鮑伯", "long" to "長髮", "twin" to "雙馬尾", "bun" to "丸子頭", "curly" to "捲捲")
        val hairColors = listOf("#6B4A3A", "#3A3340", "#D9A55A", "#A65A3A", "#E9E3F2", "#F2A3BE", "#8FD8C8", "#5B6BC0", "#C9A9E8", "#7CB86A")
        val outfits = listOf("overall" to "吊帶褲", "dress" to "洋裝", "sweater" to "條紋毛衣", "hoodie" to "帽T", "cape" to "斗篷", "shirt" to "襯衫", "vest" to "背心", "apron" to "圍裙")
        val colors = listOf("#5FB7E8", "#FF9CB6", "#45C6B2", "#FFB84D", "#B9A6F2", "#7CC86A", "#EF6F61", "#5E6B8E", "#8E5F3A", "#F2E6D2")
        val hats = listOf("none" to "不戴", "leaf" to "小芽", "catear" to "貓耳", "bunny" to "兔耳", "straw" to "草帽", "beret" to "貝雷帽", "witch" to "巫師帽", "flower" to "花圈", "phone" to "耳機")

        fun of(stats: Map<String, Int>) = Look(
            (stats["look_skin"] ?: 1).coerceIn(skins.indices), (stats["look_hair"] ?: 1).coerceIn(hairs.indices), (stats["look_hairc"] ?: 0).coerceIn(hairColors.indices),
            (stats["look_fit"] ?: 0).coerceIn(outfits.indices), (stats["look_fitc"] ?: 0).coerceIn(colors.indices), (stats["look_hat"] ?: 1).coerceIn(hats.indices), (stats["look_hatc"] ?: 1).coerceIn(colors.indices),
        )
    }

    fun toStats() = mapOf("look_skin" to skin, "look_hair" to hair, "look_hairc" to hairColor, "look_fit" to outfit, "look_fitc" to outfitColor, "look_hat" to hat, "look_hatc" to hatColor)
}

object Folk {
    const val W = 116f
    const val H = 156f
    const val OX = -8f
    const val OY = -26f
    private const val INK = "#4A382E"

    private fun n(v: Double): String { val r = (v * 10).roundToInt() / 10.0; return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString() }
    private fun el(x: Double, y: Double, rx: Double, ry: Double, f: String, o: Double = 1.0, rot: Int = 0) =
        """<ellipse cx="${n(x)}" cy="${n(y)}" rx="${n(rx)}" ry="${n(ry)}" fill="$f"${if (o != 1.0) " opacity=\"$o\"" else ""}${if (rot != 0) " transform=\"rotate($rot ${n(x)} ${n(y)})\"" else ""}/>"""
    private fun el(x: Int, y: Int, rx: Double, ry: Double, f: String, o: Double = 1.0, rot: Int = 0) = el(x.toDouble(), y.toDouble(), rx, ry, f, o, rot)
    private fun ci(x: Double, y: Double, r: Double, f: String, o: Double = 1.0) = """<circle cx="${n(x)}" cy="${n(y)}" r="${n(r)}" fill="$f"${if (o != 1.0) " opacity=\"$o\"" else ""}/>"""
    private fun ci(x: Int, y: Int, r: Double, f: String, o: Double = 1.0) = ci(x.toDouble(), y.toDouble(), r, f, o)
    private fun rc(x: Double, y: Double, w: Double, h: Double, f: String, r: Double = 0.0) = """<rect x="${n(x)}" y="${n(y)}" width="${n(w)}" height="${n(h)}" rx="${n(r)}" fill="$f"/>"""
    private fun rc(x: Int, y: Int, w: Int, h: Int, f: String, r: Double = 0.0) = rc(x.toDouble(), y.toDouble(), w.toDouble(), h.toDouble(), f, r)
    private fun pa(d: String, f: String = "none", s: String? = null, w: Double = 0.0, o: Double = 1.0) =
        """<path d="$d" fill="$f"${if (s != null) " stroke=\"$s\" stroke-width=\"${n(w)}\" stroke-linecap=\"round\" stroke-linejoin=\"round\"" else ""}${if (o != 1.0) " opacity=\"$o\"" else ""}/>"""
    private fun g(inner: String, t: String) = """<g transform="$t">$inner</g>"""
    private fun svg(inner: String) = """<svg viewBox="-8 -26 116 156">$inner</svg>"""

    fun shade(hex: String, f: Double): String {
        val h = if (hex.length == 7) hex else "#FFFFFF"
        val c = listOf(1, 3, 5).map { h.substring(it, it + 2).toInt(16) }
        val t = if (f > 0) listOf(255, 255, 255) else listOf(60, 40, 60)
        val a = kotlin.math.abs(f)
        return "#%02X%02X%02X".format(*Array(3) { (c[it] + (t[it] - c[it]) * a).roundToInt() })
    }

    private val SHADOW = el(50, 121, 25.0, 5.5, "#3B4A2A", 0.2)

    private fun legs(fr: Int, col: String, shoe: String): String {
        val (dl, dr) = when (fr) { 2, 5 -> -5 to 3; 3, 6 -> 3 to -5; else -> 0 to 0 }
        return listOf(41 to dl, 59 to dr).joinToString("") { (x, d) -> rc(x - 4.5, 98.0 + minOf(0, d), 9.0, 20.0, col, 4.0) + el(x, 118 + d, 8.0, 5.5, shoe) }
    }

    private fun arm(x: Int, col: String, hand: String, rot: Int) = g(rc(-5, -3, 10, 20, col, 5.0) + ci(0, 19, 5.0, hand), "translate($x 78) rotate($rot)")
    private fun arms(fr: Int, col: String, hand: String): String {
        val (a, b) = when (fr) { 2, 5 -> 38 to 8; 3, 6 -> -8 to -38; 4 -> 150 to -150; else -> 14 to -14 }
        return arm(35, col, hand, a) + arm(65, col, hand, b)
    }

    private fun face(fr: Int, dx: Int = 3, mouth: Boolean = true): String = buildString {
        for (x in listOf(38, 62)) {
            if (fr == 1 || fr == 4) append(pa("M${x + dx - 5} 50q5 ${if (fr == 4) -5 else 5} 10 0", s = INK, w = 2.8))
            else append(el(x + dx, 50, 3.7, 5.4, INK) + ci(x + dx + 1.2, 48.0, 1.6, "#ffffff"))
        }
        append(el(30 + dx, 59, 5.4, 3.4, "#FF9FA8", 0.75) + el(70 + dx, 59, 5.4, 3.4, "#FF9FA8", 0.75))
        if (mouth) append(if (fr == 4) pa("M${45 + dx} 58q5 7 10 0z", "#C4524F") else pa("M${46 + dx} 58q4 4 8 0", s = INK, w = 2.4))
    }

    private fun muzzle(dx: Int, c: String, fr: Int) = el(50 + dx, 58, 13.0, 9.5, c) + el(50 + dx, 54, 4.0, 3.0, INK) +
        if (fr == 4) pa("M${44 + dx} 60q6 8 12 0z", "#C4524F") else pa("M${45 + dx} 60q2.5 3 5 0q2.5 3 5 0", s = INK, w = 2.0)

    private const val CREAM = "#FFF6E4"
    private const val BODY = "M36 74q14-6 28 0l5 30q-19 8-38 0z"
    private fun outfit(kind: String, c: String, back: Boolean): String {
        val d = shade(c, -.18); val l = shade(c, .45)
        val base = pa(BODY, c)
        return when (kind) {
            "dress" -> pa("M37 74q13-6 26 0l11 34q-24 9-48 0z", c) + pa("M27 104q23 8 46 0l1 4q-24 9-48 0z", l) + pa("M38 88q12 5 24 0", s = d, w = 3.0)
            "overall" -> pa(BODY, CREAM) + pa("M38 86h24l6 19q-18 7-36 0z", c) + pa("M41 74v14M59 74v14", s = c, w = 5.0) + ci(41, 87, 2.0, "#FFE07A") + ci(59, 87, 2.0, "#FFE07A")
            "sweater" -> base + pa("M34 84q16 6 32 0M32 93q18 7 36 0", s = l, w = 4.0) + pa("M38 74q12 6 24 0", s = d, w = 5.0)
            "cape" -> pa("M34 74q16-8 32 0l12 34q-28 10-56 0z", d) + pa("M38 76q12-5 24 0l5 28q-17 7-34 0z", c) + if (back) "" else ci(50, 79, 4.0, "#FFE07A")
            "shirt" -> base + pa("M42 73l8 9 8-9", s = "#ffffff", w = 4.0) + pa("M50 84v18", s = d, w = 2.0) + ci(50, 90, 1.8, "#ffffff") + ci(50, 98, 1.8, "#ffffff")
            "apron" -> pa(BODY, CREAM) + pa("M41 80h18l5 25q-14 5-28 0z", c) + pa("M42 80l-3-7M58 80l3-7", s = c, w = 3.5) + rc(45, 91, 10, 8, l, 3.0)
            "vest" -> pa(BODY, CREAM) + pa("M36 74q4-3 8-3l1 35q-8 0-14-2zM64 74q-4-3-8-3l-1 35q8 0 14-2z", c)
            "hoodie" -> base + pa("M34 74q16 12 32 0q-4 12-16 12t-16-12z", l) + pa("M42 92h16l3 9h-22z", d, o = 0.5)
            else -> base
        }
    }
    private fun sleeve(kind: String, c: String) = if (kind == "overall" || kind == "apron" || kind == "vest") CREAM else c

    /** 回傳（頭後面的頭髮、頭前面的頭髮）。 */
    private fun hair(kind: String, c: String, back: Boolean): Pair<String, String> {
        val d = shade(c, -.2); val l = shade(c, .35)
        val shine = pa("M34 24q12-6 24-2", s = l, w = 4.0, o = 0.8)
        val cap = pa("M19 48Q16 16 50 15Q84 16 81 48Q76 36 64 33Q50 40 34 33Q24 38 19 48z", c) + shine
        val full = el(50, 43, 32.0, 29.0, c)
        return when (kind) {
            "bob" -> (pa("M17 46Q16 13 50 13T83 46V64Q80 72 72 70V46H28V70Q20 72 17 64z", c) + el(50, 56, 30.0, 16.0, d)) to
                (if (back) full + pa("M18 44h64v20q-32 12-64 0z", c) + shine else pa("M19 50Q17 15 50 15T81 50Q80 38 72 33Q48 42 28 33Q20 38 19 50z", c) + shine)
            "long" -> (pa("M16 46Q14 12 50 12T84 46V88Q80 98 70 92H30Q20 98 16 88z", c) + pa("M28 60h44v32H28z", d)) to
                (if (back) full + pa("M17 44h66v46q-10 8-16 2q-8 6-17 1q-8 5-17-1q-8 5-16-2z", c) + shine else cap)
            "twin" -> (ci(14, 56, 11.0, c) + ci(86, 56, 11.0, c) + el(12, 68, 8.0, 12.0, c) + el(88, 68, 8.0, 12.0, c)) to ((if (back) full + shine else cap) + ci(20, 46, 4.0, "#FF9CB6") + ci(80, 46, 4.0, "#FF9CB6"))
            "bun" -> (ci(50, 12, 12.0, c) + ci(47, 9, 3.0, l, 0.8)) to (if (back) full else cap)
            "curly" -> {
                val bl = listOf(22 to 34, 32 to 21, 46 to 15, 60 to 16, 72 to 24, 80 to 38).joinToString("") { (x, y) -> ci(x, y, 11.0, c) }
                (ci(20, 52, 11.0, c) + ci(80, 52, 11.0, c) + ci(24, 64, 9.0, c) + ci(76, 64, 9.0, c)) to
                    (if (back) full + bl + ci(34, 60, 11.0, c) + ci(50, 63, 11.0, c) + ci(66, 60, 11.0, c) else bl + ci(36, 29, 8.0, c) + ci(52, 28, 8.0, c) + ci(66, 31, 7.0, c) + ci(38, 18, 3.0, l, 0.8))
            }
            else -> "" to (if (back) full + shine else cap)
        }
    }

    private fun hat(kind: String, c: String): String {
        val d = shade(c, -.2); val pink = "#FFC2CE"
        return when (kind) {
            "catear" -> pa("M22 26L20 2L42 16zM78 26L80 2L58 16z", c) + pa("M25 20L24 8L35 15zM75 20L76 8L65 15z", pink)
            "bunny" -> el(36, 4, 7.0, 20.0, c, 1.0, -10) + el(64, 4, 7.0, 20.0, c, 1.0, 10) + el(36, 5, 3.4, 14.0, pink, 1.0, -10) + el(64, 5, 3.4, 14.0, pink, 1.0, 10)
            "straw" -> el(50, 26, 42.0, 9.0, "#D9AE5F") + el(50, 24, 42.0, 8.5, "#F0CB7E") + pa("M28 23q0-22 22-22t22 22q-22 8-44 0z", "#F0CB7E") + pa("M28 20q22 8 44 0v5q-22 8-44 0z", c)
            "beret" -> pa("M18 26Q18 4 50 5T84 24Q80 32 50 30T18 26z", c) + rc(48, 0, 5, 8, d, 2.0) + pa("M24 27q26 8 54-1", s = d, w = 4.0)
            "witch" -> el(50, 25, 42.0, 8.0, d) + pa("M30 24Q38 2 62-18Q58 0 70 24Q50 32 30 24z", c) + pa("M31 20q19 8 38 0l1 5q-20 8-40 0z", "#FFE07A")
            "flower" -> listOf(Triple(24, 28, "#FF9CB6"), Triple(37, 20, "#FFFFFF"), Triple(50, 17, "#FFD84D"), Triple(63, 20, "#FFFFFF"), Triple(76, 28, "#FF9CB6")).joinToString("") { (x, y, k) -> ci(x, y, 6.5, k) + ci(x, y, 2.4, "#FFE48A") } +
                pa("M30 25l-3-5M44 18l0-6M57 18l2-6M70 24l4-5", s = "#6DB653", w = 3.0)
            "phone" -> pa("M18 48Q16 10 50 10T82 48", s = d, w = 5.0) + rc(11, 40, 13, 22, c, 6.0) + rc(76, 40, 13, 22, c, 6.0)
            "leaf" -> pa("M50 16V4", s = "#6DB653", w = 4.0) + pa("M50 6Q34 4 32-10Q50-12 50 6zM50 6Q66 2 70-10Q52-14 50 6z", "#7CCB5E")
            else -> ""
        }
    }

    private fun person(fr: Int, skin: String, hk: String, hc: String, ok: String, oc: String, hatK: String, hatC: String): String {
        val back = fr >= 5
        val (bh, fh) = hair(hk, hc, back)
        return svg(
            SHADOW + (if (back) "" else bh) + legs(fr, CREAM, "#B9784B") + outfit(ok, oc, back) + arms(fr, sleeve(ok, oc), skin) + el(50, 48, 31.0, 28.0, skin) +
                (if (back) "" else el(20, 52, 4.0, 6.0, skin) + el(80, 52, 4.0, 6.0, skin) + face(fr)) + (if (back && (hk == "twin" || hk == "bun")) bh else "") + fh + hat(hatK, hatC),
        )
    }

    fun player(l: Look, fr: Int) = person(fr, Look.skins[l.skin], Look.hairs[l.hair].first, Look.hairColors[l.hairColor], Look.outfits[l.outfit].first, Look.colors[l.outfitColor], Look.hats[l.hat].first, Look.colors[l.hatColor])

    private fun animal(fr: Int, kind: String, c: String, c2: String, ok: String, oc: String, acc: String = ""): String {
        val back = fr >= 5; val d = shade(c, -.18); val dx = if (back) 0 else 3; val pink = "#FFC9C9"
        val bird = kind == "bird"
        val tail = when (kind) {
            "cat" -> pa("M66 100q24 2 20-24", s = d, w = 9.0); "bear" -> ci(72, 100, 6.0, d); "deer" -> el(70, 98, 7.0, 5.0, "#ffffff")
            "bird" -> pa("M58 96Q84 104 88 122Q66 122 52 106z", c2); "pango" -> pa("M62 98Q90 98 92 118Q70 122 54 108z", d); "civet" -> pa("M66 100q28 0 24-28", s = c2, w = 10.0); else -> ""
        }
        val ears = when (kind) {
            "cat" -> pa("M22 34L18 6L44 20zM78 34L82 6L56 20z", c) + pa("M26 27L24 14L36 21zM74 27L76 14L64 21z", pink)
            "bear" -> ci(24, 24, 11.0, c) + ci(76, 24, 11.0, c) + ci(24, 25, 5.5, c2) + ci(76, 25, 5.5, c2)
            "deer" -> pa("M34 20Q28 6 18 2M28 9Q20 12 15 10M66 20Q72 6 82 2M72 9Q80 12 85 10", s = "#A87B4F", w = 5.0) + el(17, 38, 12.0, 7.0, c, 1.0, 20) + el(83, 38, 12.0, 7.0, c, 1.0, -20) + el(17, 38, 7.0, 4.0, pink, 1.0, 20) + el(83, 38, 7.0, 4.0, pink, 1.0, -20)
            "bird" -> pa("M50 22Q44 4 34 4Q42 10 40 22zM52 22Q56 2 66 4Q58 10 60 22z", c)
            "pango" -> el(22, 34, 6.0, 8.0, c) + el(78, 34, 6.0, 8.0, c)
            "civet" -> ci(24, 24, 9.0, c) + ci(76, 24, 9.0, c) + ci(24, 25, 4.5, pink) + ci(76, 25, 4.5, pink)
            else -> pa("M38 22Q20 14 18-6Q42-4 44 20zM62 22Q80 14 82-6Q58-4 56 20z", c2) + pa("M40 20Q30 10 24 2M60 20Q70 10 76 2", s = shade(c2, -.2), w = 3.0)
        }
        var s = SHADOW + tail + legs(fr, if (bird) "#F2A24B" else c, if (bird) "#E08A34" else d) + outfit(ok, oc, back) + arms(fr, sleeve(ok, oc), c) + ears + el(50, 48, 32.0, 28.0, c)
        if (kind == "pango") s += listOf(30 to 24, 44 to 20, 58 to 24, 36 to 32, 51 to 32).joinToString("") { (x, y) -> pa("M$x ${y}q7 8 14 0", s = d, w = 3.0) }
        if (back) return svg(s + acc)
        s += when (kind) {
            "cat" -> pa("M40 21q-2 8 1 14M60 21q2 8-1 14", s = "#ffffff", w = 5.0) + pa("M50 20v13", s = d, w = 5.0) + pa("M19 44q7 1 9 4M81 44q-7 1-9 4M20 55q7-1 9 0M80 55q-7-1-9 0", s = d, w = 3.0)
            "civet" -> pa("M${44 + dx} 22h12l3 32h-18z", "#ffffff") + el(38 + dx, 49, 9.0, 9.0, c2, 0.9) + el(62 + dx, 49, 9.0, 9.0, c2, 0.9)
            "deer" -> listOf(40 to 26, 50 to 23, 60 to 26, 33 to 33, 67 to 33).joinToString("") { (x, y) -> ci(x, y, 2.8, "#FFF3DF") }
            "bear" -> el(38 + dx, 50, 6.5, 8.0, c2) + el(62 + dx, 50, 6.5, 8.0, c2)
            else -> ""
        }
        s += when (kind) {
            "bird" -> el(50 + dx, 60, 20.0, 13.0, "#FFF6E8") + face(fr, dx, false) + pa("M${40 + dx} 57q10-7 20 0q-4 11-10 11t-10-11z", "#EE6A50") + pa("M${41 + dx} 59q9 4 18 0", s = "#C24E38", w = 2.0)
            "spirit" -> face(fr, dx) + pa("M${50 + dx} 27l2.6 5.4 6 .8-4.3 4.2 1 6-5.3-2.9-5.3 2.9 1-6-4.3-4.2 6-.8z", "#FFD75E")
            else -> muzzle(dx, if (kind == "pango") "#F7DFC2" else "#FFF3E2", fr) + face(fr, dx, false)
        }
        return svg(s + acc)
    }

    private fun glasses() = listOf(41, 65).joinToString("") { """<circle cx="$it" cy="50" r="9.5" fill="none" stroke="#7A4F2D" stroke-width="2.6"/>""" } + pa("M50.5 50h5", s = "#7A4F2D", w = 2.6)
    private fun book() = g(rc(-9, -6, 18, 14, "#5FAFD3", 2.0) + rc(-1, -6, 2, 14, "#ffffff"), "translate(36 98) rotate(-10)")
    private fun goggles() = rc(20, 24, 60, 8, "#6E5B4C", 4.0) + listOf(38, 62).joinToString("") { """<circle cx="$it" cy="27" r="9" fill="#9BE0EE" stroke="#C98F4E" stroke-width="4"/>""" }
    private fun bag() = pa("M36 74L68 100", s = "#8E5F3A", w = 4.0) + rc(60, 94, 20, 16, "#C98F5B", 5.0) + pa("M60 98q10 8 20 0", s = "#8E5F3A", w = 2.5)
    private fun scarf(c: String) = pa("M32 72q18 10 36 0l1 8q-19 9-38 0z", c) + pa("M60 78l8 18-9 2-5-17z", shade(c, -.15))

    /** 居民。不認得的名字就交給 Lifa。 */
    fun resident(id: String, fr: Int): String = when (id) {
        "wren" -> animal(fr, "bird", "#A9744B", "#8A5B3C", "vest", "#5E8F6E", if (fr >= 5) "" else glasses() + book())
        "fawn" -> animal(fr, "deer", "#D9985E", "#ffffff", "apron", "#7CC86A")
        "bear" -> animal(fr, "bear", "#5A5060", "#776B7C", "apron", "#E08A4A", if (fr < 5) goggles() else rc(20, 24, 60, 8, "#6E5B4C", 4.0))
        "leopard" -> animal(fr, "cat", "#D8A968", "#9A6D3E", "vest", "#6C8FD6")
        "magpie" -> animal(fr, "bird", "#3F7FD0", "#2D62B0", "shirt", "#F2C14E", if (fr >= 5) "" else bag())
        "pango" -> animal(fr, "pango", "#C49A74", "#ffffff", "apron", "#66BF75")
        "civet" -> animal(fr, "civet", "#8A6A56", "#5A4338", "sweater", "#45C6B2", if (fr < 5) scarf("#FFB84D") else "")
        "lumi" -> animal(fr, "spirit", "#F1EAFF", "#B9A6F2", "cape", "#8189FF")
        "kuri" -> animal(fr, "civet", "#C48D5A", "#8E5F3A", "sweater", "#EF6F61")
        "future" -> person(fr, "#FFE3CC", "long", "#C9A9E8", "cape", "#8189FF", "flower", "#FFD84D")
        else -> animal(fr, "spirit", "#FFF6E2", "#9ADF9C", "cape", "#45C6B2")
    }

    /** 說話的人名 → 哪一位居民。 */
    fun forSpeaker(who: String): String = when {
        who.contains("未來") || who.contains("2028") -> "future"
        who.contains("蒔蒔") || who.contains("花園") -> "fawn"
        who.contains("Wren") || who.contains("圖書") || who.contains("博物館") -> "wren"
        who.contains("Mori") || who.contains("工坊") -> "bear"
        who.contains("阿楠") || who.contains("木工") -> "leopard"
        who.contains("信箱") || who.contains("郵") -> "magpie"
        who.contains("市集") || who.contains("商城") || who.contains("冷靜") || who.contains("帳本") || who.contains("扭蛋") -> "pango"
        who.contains("公會") || who.contains("Boss") -> "civet"
        who.contains("Lumi") || who.contains("露米") || who.contains("宇宙") -> "lumi"
        who.contains("Kuri") || who.contains("阿栗") -> "kuri"
        else -> "lifa"
    }

    /** 毛孩（70×66，原點 0,-10，腳底 (35,50)）。frame 0 站、1 眨眼、2／3 走。 */
    fun pet(kind: String, c: String, fr: Int): String {
        val d = shade(c, -.18); val l = shade(c, .55)
        val a = when (fr) { 2 -> listOf(-3, 2, 2, -3); 3 -> listOf(2, -3, -3, 2); else -> listOf(0, 0, 0, 0) }
        val sb = StringBuilder(el(35, 51, 25.0, 4.0, "#3B4A2A", 0.18))
        when (kind) { "dog" -> sb.append(pa("M13 32Q5 26 9 17", s = c, w = 7.0)); "rabbit" -> sb.append(ci(11, 37, 6.0, "#ffffff")); else -> sb.append(pa("M13 34Q2 28 7 13", s = c, w = 6.0)) }
        listOf(19, 27, 40, 48).forEachIndexed { i, x -> sb.append(rc(x - 3.5 + a[i], 38.0, 7.0, 13.0, if (x == 27 || x == 40) d else c, 3.5)) }
        sb.append(el(32, 35, 21.0, 11.5, c) + el(34, 40, 14.0, 5.5, l, 0.7))
        when (kind) {
            "rabbit" -> sb.append(el(44, 4, 4.4, 12.0, c, 1.0, -8) + el(56, 5, 4.4, 12.0, c, 1.0, 12) + el(44, 4, 2.0, 8.0, "#FFC2CE", 1.0, -8))
            "dog" -> Unit
            else -> sb.append(pa("M36 20L37 4L48 13zM64 20L63 4L52 13z", c))
        }
        sb.append(el(50, 24, 15.5, 13.5, c))
        if (kind == "dog") sb.append(el(36, 25, 5.0, 10.0, d, 1.0, 12) + el(64, 25, 5.0, 10.0, d, 1.0, -12))
        if (kind != "dog" && kind != "rabbit") sb.append(pa("M47 12v6M53 12v6", s = d, w = 2.5))
        sb.append(el(52.0, 29.5, 6.0, 4.0, "#FFF6E8"))
        if (fr == 1) sb.append(pa("M43 24q2.5 2.5 5 0M55 24q2.5 2.5 5 0", s = INK, w = 2.0))
        else sb.append(el(45.5, 24.0, 2.1, 3.0, INK) + el(58.0, 24.0, 2.1, 3.0, INK) + ci(46.1, 23.0, 0.9, "#ffffff") + ci(58.6, 23.0, 0.9, "#ffffff"))
        sb.append(el(52.0, 27.5, 2.0, 1.4, "#E8848E") + el(42.0, 29.0, 2.6, 1.6, "#FF9FA8", 0.7) + el(61.0, 29.0, 2.2, 1.6, "#FF9FA8", 0.7))
        return """<svg viewBox="0 -10 70 66">$sb</svg>"""
    }

    /** 小水花、星星之類的粒子位置。 */
    fun ring(i: Int, n: Int, r: Float): Pair<Float, Float> { val a = i * 2 * Math.PI / n; return (cos(a) * r).toFloat() to (sin(a) * r).toFloat() }
}
