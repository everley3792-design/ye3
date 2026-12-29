package app.everley.lifaos

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import org.robolectric.Robolectric
import org.robolectric.Shadows
import org.robolectric.android.controller.ActivityController
import java.io.File
import java.time.Duration

/** 電腦裡的一支假手機：真的跑 App 的程式和資料庫，可以點、可以拍照。 */
class Phone(val out: File) {
    val errors = ArrayList<String>()
    init {
        // 一格一格走，不然會一直重畫同一格；背景排程這裡沒有，先手動打開
        org.robolectric.shadows.ShadowChoreographer.setPaused(true); org.robolectric.shadows.ShadowChoreographer.setFrameDelay(Duration.ofMillis(48))
        runCatching { androidx.work.WorkManager.initialize(org.robolectric.RuntimeEnvironment.getApplication(), androidx.work.Configuration.Builder().build()) }
        Thread.setDefaultUncaughtExceptionHandler { t, e -> note("執行緒 ${t.name}", e) }
    }
    lateinit var ctl: ActivityController<MainActivity>
    fun start() { out.mkdirs(); ctl = Robolectric.buildActivity(MainActivity::class.java, Intent(Intent.ACTION_MAIN)).setup(); pass(4000) }
    /** 讓畫面和背景工作一起往前走 */
    fun pass(ms: Long) { var t = 0L; while (t < ms) { Thread.sleep(12); try { Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(48)) } catch (e: Throwable) { note("idle", e) }; t += 48 } }
    fun note(at: String, e: Throwable) { var x: Throwable = e; while (x.cause != null) x = x.cause!!; val w = java.io.StringWriter(); e.printStackTrace(java.io.PrintWriter(w)); val s = w.toString().lines().filter { "everley" in it }.take(6).joinToString(" | ") { it.trim() }; val m = "$at：${x.javaClass.simpleName} ${x.message?.take(200)} $s"; if (errors.none { it.substringAfter('：') == m.substringAfter('：') }) { errors += m; println("!! $m") } }
    fun go(route: String, ms: Long = 1500) = safe("go $route") { ctl.newIntent(Intent().putExtra("app.everley.lifaos.extra.ROUTE", route)); pass(ms) }
    inline fun safe(at: String, f: () -> Unit) { try { f() } catch (e: Throwable) { note(at, e) } }

    @Suppress("UNCHECKED_CAST")
    fun windows(): List<View> { val c = Class.forName("android.view.WindowManagerGlobal"); val g = c.getMethod("getInstance").invoke(null); val f = c.getDeclaredField("mViews"); f.isAccessible = true; return (f.get(g) as List<View>).toList() }
    private fun roots(v: View, o: MutableList<RootForTest>) { if (v is RootForTest) o += v; if (v is ViewGroup) for (i in 0 until v.childCount) roots(v.getChildAt(i), o) }
    private fun nodes(): List<SemanticsNode> { val o = ArrayList<RootForTest>(); windows().reversed().forEach { roots(it, o) }; val l = ArrayList<SemanticsNode>(); fun add(n: SemanticsNode) { l += n; n.children.forEach { add(it) } }; o.forEach { r -> runCatching { add(r.semanticsOwner.unmergedRootSemanticsNode) }.onFailure { println("nodes $it") } }; return l }
    fun texts(): List<String> = nodes().flatMap { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
    /** 字被切掉、變成一個字一行、或縮成「…」的地方：[字, 哪一種] */
    fun tight(): List<Pair<String, String>> = nodes().mapNotNull { n ->
        val a = n.config.getOrNull(SemanticsActions.GetTextLayoutResult) ?: return@mapNotNull null; val l = ArrayList<androidx.compose.ui.text.TextLayoutResult>(); runCatching { a.action?.invoke(l) }; val r = l.firstOrNull() ?: return@mapNotNull null; val t = r.layoutInput.text.text.trim(); if (t.isEmpty()) return@mapNotNull null
        val dots = (0 until r.lineCount).any { r.isLineEllipsized(it) }
        when { r.lineCount >= 3 && t.length <= r.lineCount * 2 -> t to "直的"; dots && t.length <= 12 -> t to "點點"; !dots && ((0 until r.lineCount).any { r.getLineRight(it) > r.size.width + 6 } || r.multiParagraph.height - r.size.height > r.multiParagraph.getLineHeight(0) * 0.4f) -> t to "切掉"; else -> null }
    }
    /** 按得到的東西：太小的、沒有名字的。大小是 dp */
    fun touch(den: Float): List<String> = nodes().mapNotNull { n ->
        n.config.getOrNull(SemanticsActions.OnClick) ?: return@mapNotNull null; val b = n.boundsInRoot; if (b.width <= 1f || b.height <= 1f) return@mapNotNull null
        fun name(x: SemanticsNode): String = (x.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + x.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()).joinToString(" ").ifBlank { x.children.joinToString(" ") { name(it) } }
        val t = name(n).trim(); val label = n.config.getOrNull(SemanticsActions.OnClick)?.label.orEmpty(); val w = n.size.width / den; val h = n.size.height / den
        if (t.isBlank() && label.isBlank()) "沒名字 %.0fx%.0f @%.0f,%.0f".format(w, h, b.left / den, b.top / den) else if (minOf(w, h) < 34f) "太小 %.0fx%.0f %s".format(w, h, t.ifBlank { label }.take(24)) else null
    }
    fun at(t: String): String = nodes().filter { n -> (n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }).any { t in it } }.joinToString { "${it.positionInRoot}" }
    fun has(t: String) = texts().any { t in it }
    private fun find(t: String): SemanticsNode? = nodes().let { l -> l.firstOrNull { n -> (n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()).any { it.trim() == t } } ?: l.firstOrNull { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t in it.text } } }
    fun tap(t: String, ms: Long = 900): Boolean { var n = find(t); var k = 0; while (n == null && k++ < 12) { pass(400); n = find(t) }; if (n == null) { shot("miss_$t"); println("看到的 " + texts().take(40)); println("沒看到「$t」"); return false }; while (n != null) { val a = n.config.getOrNull(SemanticsActions.OnClick); if (a != null) { safe("tap $t") { a.action?.invoke(); pass(ms) }; return true }; n = n.parent }; println("「$t」不能點"); return false }
    fun type(s: String, k: Int = 0): Boolean { val n = nodes().filter { it.config.getOrNull(SemanticsActions.SetText) != null }.getOrNull(k) ?: return false; safe("type") { n.config[SemanticsActions.SetText].action?.invoke(androidx.compose.ui.text.AnnotatedString(s)); pass(400) }; return true }
    fun swipe(x0: Float, y0: Float, x1: Float, y1: Float, ms: Long = 220) = safe("swipe") { val v = windows().last(); val s = android.os.SystemClock.uptimeMillis(); fun ev(a: Int, x: Float, y: Float, t: Long) { val e = android.view.MotionEvent.obtain(s, t, a, x, y, 0); v.dispatchTouchEvent(e); e.recycle() }; ev(0, x0, y0, s); val n = 8; for (i in 1..n) { pass(ms / n); val k = i / n.toFloat(); ev(2, x0 + (x1 - x0) * k, y0 + (y1 - y0) * k, android.os.SystemClock.uptimeMillis()) }; ev(1, x1, y1, android.os.SystemClock.uptimeMillis()); pass(900) }
    fun back() = safe("back") { ctl.get().onBackPressedDispatcher.onBackPressed(); pass(600) }
    /** 先畫一次讓版面排好，再等一下，跟真的手機看到的一樣 */
    private fun warm() = windows().forEach { v -> v.draw(Canvas(Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888))) }
    fun shot(name: String) = safe("shot $name") {
        warm(); pass(500)
        val w = windows(); val base = w.first(); val b = Bitmap.createBitmap(base.width.coerceAtLeast(1), base.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888); val c = Canvas(b)
        w.forEach { v -> val p = v.layoutParams as? WindowManager.LayoutParams; c.save(); if (v !== base && v.width < base.width) c.translate((base.width - v.width) / 2f, (base.height - v.height) / 2f); if (v !== base && p != null && p.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0) c.drawColor(((p.dimAmount * 255).toInt() shl 24)); v.draw(c); c.restore() }
        val s = Bitmap.createScaledBitmap(b, b.width / 2, b.height / 2, true); File(out, "$name.png").outputStream().use { s.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
