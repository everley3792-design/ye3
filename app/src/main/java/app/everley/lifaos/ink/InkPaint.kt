// File: app/src/main/java/app/everley/lifaos/ink/InkPaint.kt
package app.everley.lifaos.ink

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.util.WeakHashMap

/** 紙的樣子。寬固定 1000，高度看是哪一種頁面。 */
enum class Paper(val label: String) { BLANK("空白"), LINE("橫線"), GRID("方格"), DOT("點陣"), CORNELL("康乃爾"), WEEK("週計畫"), TODO("待辦"), COMIC("四格漫畫"), STORY("分鏡"), MUSIC("五線譜"),
    TAROT("塔羅日記"), SHADOW("影子書"), BATTLE("戰役"), WORDS("單字表"), MOON("月相日記"), DESIGN("角色設定"), HABIT("一個月打勾") }

/** 把筆跡畫出來。螢幕、縮圖、PNG、PDF 都走同一條路，看到的就是印出來的。 */
object InkPaint {
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pic = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    /** 貼紙外面那圈白邊 */
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { colorFilter = android.graphics.PorterDuffColorFilter(0xFFFFFDF8.toInt(), PorterDuff.Mode.SRC_IN) }
    private val paths = WeakHashMap<InkStroke, Path>()
    private val texts = WeakHashMap<NbText, StaticLayout>()
    fun rgb(hex: String, a: Float = 1f): Int { val c = runCatching { android.graphics.Color.parseColor(hex) }.getOrDefault(0xFF3A3040.toInt()); return android.graphics.Color.argb((a * 255).toInt(), android.graphics.Color.red(c), android.graphics.Color.green(c), android.graphics.Color.blue(c)) }

    fun paper(c: Canvas, p: Paper, w: Float, h: Float, bg: String = "#FFFDF6") {
        fill.color = rgb(bg); c.drawRect(0f, 0f, w, h, fill)
        val soft = rgb("#B9A98C", 0.38f); val hard = rgb("#D98F8F", 0.5f); val l = Paint().apply { color = soft; strokeWidth = 1.6f; style = Paint.Style.STROKE; isAntiAlias = true }
        val t = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = rgb("#9A8468"); textSize = 26f; typeface = Typeface.DEFAULT_BOLD }
        fun lines(x0: Float, x1: Float, y0: Float, y1: Float, gap: Float = 52f) { var y = y0; while (y < y1) { c.drawLine(x0, y, x1, y, l); y += gap } }
        when (p) {
            Paper.BLANK -> Unit
            Paper.LINE -> { lines(0f, w, 130f, h, 52f); l.color = hard; c.drawLine(92f, 0f, 92f, h, l) }
            Paper.GRID -> { lines(0f, w, 40f, h, 40f); var x = 40f; while (x < w) { c.drawLine(x, 0f, x, h, l); x += 40f } }
            Paper.DOT -> { fill.color = rgb("#A89878", 0.55f); var y = 40f; while (y < h) { var x = 40f; while (x < w) { c.drawCircle(x, y, 2.5f, fill); x += 40f }; y += 40f } }
            Paper.CORNELL -> { l.color = hard; c.drawLine(0f, 130f, w, 130f, l); c.drawLine(290f, 130f, 290f, h - 250f, l); c.drawLine(0f, h - 250f, w, h - 250f, l); l.color = soft; lines(310f, w, 190f, h - 260f, 50f); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("題目"), 30f, 80f, t); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("關鍵字和問題"), 30f, 176f, t); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("用自己的話說一次"), 30f, h - 206f, t) }
            Paper.WEEK -> { val d = listOf("一", "二", "三", "四", "五", "六", "日", "這週最重要的一件"); val hh = (h - 110f) / 4; d.forEachIndexed { i, n -> val x = 30f + (i % 2) * 480f; val y = 90f + (i / 2) * hh; c.drawRoundRect(RectF(x, y, x + 460f, y + hh - 20f), 26f, 26f, l); c.drawText(app.everley.lifaos.ui.i18n.Lang.t(n), x + 24f, y + 42f, t); var k = y + 90f; while (k < y + hh - 40f) { c.drawLine(x + 24f, k, x + 436f, k, l); k += 46f } } }
            Paper.TODO -> { var y = 150f; c.drawText(app.everley.lifaos.ui.i18n.Lang.t("要做的事"), 40f, 86f, t); while (y < h - 40f) { c.drawRoundRect(RectF(44f, y - 32f, 78f, y + 2f), 9f, 9f, l); c.drawLine(100f, y + 6f, w - 40f, y + 6f, l); y += 68f } }
            Paper.COMIC -> { l.strokeWidth = 5f; l.color = rgb("#6B5B4A", 0.8f); val hh = (h - 130f) / 4; for (i in 0 until 4) c.drawRect(70f, 50f + i * (hh + 10f), w - 70f, 50f + i * (hh + 10f) + hh, l) }
            Paper.STORY -> { l.strokeWidth = 3f; val hh = (h - 60f) / 4; for (i in 0 until 4) { val y = 40f + i * hh; c.drawRect(40f, y, 540f, y + 281f.coerceAtMost(hh - 20f), l); var k = y + 40f; while (k < y + hh - 40f) { c.drawLine(570f, k, w - 40f, k, l); k += 46f } } }
            Paper.TAROT -> { c.drawText(app.everley.lifaos.ui.i18n.Lang.t("日期"), 40f, 70f, t); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("我問："), 300f, 70f, t); for (i in 0 until 3) { val x = 60f + i * 305f; c.drawRoundRect(RectF(x, 120f, x + 270f, 525f), 24f, 24f, l); c.drawText(listOf("現在", "擋著的", "往前走")[i], x + 90f, 565f, t) }; c.drawText(app.everley.lifaos.ui.i18n.Lang.t("第一眼看到"), 40f, 640f, t); lines(40f, w - 40f, 690f, 890f, 50f); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("合起來在說"), 40f, 950f, t); lines(40f, w - 40f, 1000f, 1200f, 50f); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("後來呢"), 40f, 1256f, t); lines(40f, w - 40f, 1306f, h - 20f, 50f) }
            Paper.SHADOW -> { l.strokeWidth = 3f; c.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 40f, 40f, l); c.drawRoundRect(RectF(54f, 54f, w - 54f, h - 54f), 32f, 32f, l); l.strokeWidth = 1.6f; c.drawText(app.everley.lifaos.ui.i18n.Lang.t("名字"), 90f, 130f, t); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("月亮"), 700f, 130f, t); for (i in 0 until 5) c.drawCircle(780f + i * 32f, 122f, 11f, l); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("需要的東西"), 90f, 230f, t); lines(90f, 470f, 290f, 640f, 48f); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("畫在這裡"), 520f, 230f, t); c.drawRoundRect(RectF(520f, 256f, w - 90f, 640f), 24f, 24f, l); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("一步一步"), 90f, 710f, t); lines(90f, w - 90f, 770f, 1130f, 50f); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("做完之後"), 90f, 1190f, t); lines(90f, w - 90f, 1246f, h - 80f, 50f) }
            Paper.BATTLE -> { c.drawText(app.everley.lifaos.ui.i18n.Lang.t("第幾場"), 40f, 70f, t); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("地點"), 420f, 70f, t); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("先攻"), 40f, 140f, t); var y = 170f; for (i in 0 until 8) { c.drawRoundRect(RectF(40f, y, 420f, y + 52f), 14f, 14f, l); c.drawLine(300f, y, 300f, y + 52f, l); y += 62f }; c.drawText(app.everley.lifaos.ui.i18n.Lang.t("地圖"), 460f, 140f, t); var gx = 460f; while (gx <= 960f) { c.drawLine(gx, 170f, gx, 670f, l); gx += 50f }; var gy = 170f; while (gy <= 670f) { c.drawLine(460f, gy, 960f, gy, l); gy += 50f }; c.drawText(app.everley.lifaos.ui.i18n.Lang.t("發生了什麼"), 40f, 750f, t); lines(40f, w - 40f, 806f, 1090f, 50f); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("拿到的"), 40f, 1150f, t); lines(40f, 480f, 1206f, h - 20f, 50f); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("下次要記得"), 520f, 1150f, t); lines(520f, w - 40f, 1206f, h - 20f, 50f) }
            Paper.WORDS -> { l.color = hard; c.drawLine(300f, 60f, 300f, h - 30f, l); c.drawLine(560f, 60f, 560f, h - 30f, l); l.color = soft; c.drawText(app.everley.lifaos.ui.i18n.Lang.t("單字"), 40f, 56f, t); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("意思"), 320f, 56f, t); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("自己的句子"), 580f, 56f, t); lines(30f, w - 30f, 80f, h - 20f, 66f) }
            Paper.MOON -> { for (i in 0 until 8) { val x = 100f + i * 114f; c.drawCircle(x, 100f, 38f, l); if (i in 1..3) c.drawArc(RectF(x - 38f, 62f, x + 38f, 138f), -90f, 180f, false, fill.apply { color = rgb("#C9B98C", 0.25f + i * 0.1f) }) else if (i == 4) c.drawCircle(x, 100f, 38f, fill.apply { color = rgb("#E8CF86", 0.6f) }) else if (i > 4) c.drawArc(RectF(x - 38f, 62f, x + 38f, 138f), 90f, 180f, false, fill.apply { color = rgb("#C9B98C", 0.55f - (i - 5) * 0.1f) }) }; listOf("今晚的月亮", "放下什麼", "邀請什麼", "身體想說").forEachIndexed { i, n -> val y = 200f + i * 300f; c.drawText(n, 40f, y + 20f, t); lines(40f, w - 40f, y + 74f, y + 274f, 50f) } }
            Paper.DESIGN -> { c.drawText(app.everley.lifaos.ui.i18n.Lang.t("名字"), 40f, 66f, t); c.drawLine(120f, 72f, 480f, 72f, l); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("種族"), 520f, 66f, t); c.drawLine(600f, 72f, w - 40f, 72f, l); c.drawRoundRect(RectF(40f, 110f, 640f, 960f), 26f, 26f, l); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("全身"), 60f, 150f, t); c.drawRoundRect(RectF(670f, 110f, w - 40f, 400f), 26f, 26f, l); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("表情"), 690f, 150f, t); c.drawRoundRect(RectF(670f, 420f, w - 40f, 690f), 26f, 26f, l); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("配件"), 690f, 460f, t); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("顏色"), 670f, 740f, t); for (i in 0 until 8) c.drawCircle(710f + (i % 4) * 74f, 800f + (i / 4) * 80f, 30f, l); c.drawText(app.everley.lifaos.ui.i18n.Lang.t("設定"), 40f, 1020f, t); lines(40f, w - 40f, 1074f, h - 20f, 50f) }
            Paper.HABIT -> { c.drawText(app.everley.lifaos.ui.i18n.Lang.t("這個月想記得的事"), 40f, 70f, t); for (r in 0 until 14) { val y = 110f + r * 88f; c.drawLine(40f, y + 34f, 250f, y + 34f, l); for (d in 0 until 31) c.drawCircle(276f + (d % 16) * 43f, y + 12f + (d / 16) * 36f, 14f, l) } }
            Paper.MUSIC -> { var y = 120f; while (y < h - 80f) { for (i in 0 until 5) c.drawLine(50f, y + i * 16f, w - 50f, y + i * 16f, l); y += 150f } }
        }
    }

    private fun path(s: InkStroke): Path = paths.getOrPut(s) {
        val p = Path(); val a = s.pts; val n = s.n
        if (s.pen.vary && !s.fill) { val o = s.outline(); if (o.size >= 4) { p.moveTo(o[0], o[1]); var i = 2; while (i + 3 < o.size) { p.quadTo(o[i], o[i + 1], (o[i] + o[i + 2]) / 2, (o[i + 1] + o[i + 3]) / 2); i += 2 }; p.close() }; if (n > 0) { p.addCircle(a[0], a[1], a[2] / 2, Path.Direction.CW); p.addCircle(a[n * 3 - 3], a[n * 3 - 2], a[n * 3 - 1] / 2, Path.Direction.CW) }; p.fillType = Path.FillType.WINDING }
        else if (n > 0) { p.moveTo(a[0], a[1]); for (i in 1 until n) { val k = i * 3; p.quadTo(a[k - 3], a[k - 2], (a[k - 3] + a[k]) / 2, (a[k - 2] + a[k + 1]) / 2) }; p.lineTo(a[n * 3 - 3], a[n * 3 - 2]) }
        p
    }
    /** pale：聽錄音的時候，還沒寫到的那些先淡淡的 */
    fun stroke(c: Canvas, s: InkStroke, pale: Boolean = false) {
        val a = s.pen.alpha * (if (pale) 0.22f else 1f)
        if (s.pen.vary) { fill.color = rgb(s.color, a); c.drawPath(path(s), fill) }
        else { stroke.color = rgb(s.color, a); stroke.strokeWidth = s.pts.getOrElse(2) { 4f }; val hi = s.pen == Pen.HILITE; if (hi) blend(stroke, true); c.drawPath(path(s), stroke); if (hi) blend(stroke, false) }
    }
    // 舊的 PorterDuff MULTIPLY 會連透明度一起乘，把紙塗穿；Android 10 以上用真正的相乘，更早的用變暗
    private val DARK = PorterDuffXfermode(PorterDuff.Mode.DARKEN)
    private fun blend(p: Paint, on: Boolean) { if (android.os.Build.VERSION.SDK_INT >= 29) p.blendMode = if (on) android.graphics.BlendMode.MULTIPLY else null else p.xfermode = if (on) DARK else null }

    fun layout(t: NbText): StaticLayout = texts.getOrPut(t) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = t.size; color = if (t.kind == "note") 0xFF4A3A2C.toInt() else rgb(t.color); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
        val w = (t.w - if (t.kind == "note") 40f else 0f).toInt().coerceAtLeast(20)
        StaticLayout.Builder.obtain(t.text, 0, t.text.length, tp, w).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.22f).setIncludePad(false).build()
    }
    fun text(c: Canvas, t: NbText) {
        when (t.kind) {
            "tape" -> { fill.color = rgb(t.color, if (t.open) 0.16f else 1f); c.drawRoundRect(RectF(t.x, t.y, t.x + t.w, t.y + t.h), 5f, 5f, fill); if (!t.open) { fill.color = rgb("#FFFFFF", 0.28f); var x = t.x + 8f; while (x < t.x + t.w - 8f) { c.drawCircle(x, t.y + t.h / 2, 5f, fill); x += 26f } } }
            else -> {
                if (t.kind == "note") { fill.color = 0x22000000; c.drawRoundRect(RectF(t.x + 5f, t.y + 9f, t.x + t.w + 5f, t.y + t.h + 9f), 18f, 18f, fill); fill.color = rgb(t.color); c.drawRoundRect(RectF(t.x, t.y, t.x + t.w, t.y + t.h), 18f, 18f, fill); fill.color = rgb("#FFFFFF", 0.35f); c.drawRect(t.x + t.w * 0.32f, t.y - 12f, t.x + t.w * 0.68f, t.y + 18f, fill) }
                c.save(); if (t.kind == "note") { c.clipRect(t.x, t.y, t.x + t.w, t.y + t.h); c.translate(t.x + 20f, t.y + 28f) } else c.translate(t.x, t.y); layout(t).draw(c); c.restore()
            }
        }
    }
    fun pic(c: Canvas, p: NbPic, b: Bitmap?) { c.save(); c.rotate(p.rot, p.x + p.w / 2, p.y + p.h / 2); if (b != null) { if (p.ref.startsWith("art:") && '/' in p.ref) for (k in 0 until 8) { val a = k * Math.PI / 4; val e = p.w * 0.022f; val ox = (kotlin.math.cos(a) * e).toFloat(); val oy = (kotlin.math.sin(a) * e).toFloat(); c.drawBitmap(b, null, RectF(p.x + ox, p.y + oy, p.x + p.w + ox, p.y + p.h + oy), rim) }; c.drawBitmap(b, null, RectF(p.x, p.y, p.x + p.w, p.y + p.h), pic) } else { fill.color = 0x22000000; c.drawRoundRect(RectF(p.x, p.y, p.x + p.w, p.y + p.h), 16f, 16f, fill) }; c.restore() }
    fun items(c: Canvas, l: List<NbItem>, now: Pair<String, Int>? = null, skip: Set<String> = emptySet(), pics: (String) -> Bitmap?) {
        fun pale(i: NbItem) = now != null && i.rec == now.first && i.at > now.second
        // 照放上去的順序畫，後來的在上面；膠帶永遠在最上面
        l.forEach { if (it.id !in skip) when (it) { is NbPic -> pic(c, it, pics(it.ref)); is InkStroke -> stroke(c, it, pale(it)); is NbText -> if (it.kind != "tape") text(c, it) } }
        l.forEach { if (it is NbText && it.kind == "tape" && it.id !in skip) text(c, it) }
    }
}
