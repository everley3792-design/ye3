// File: app/src/main/java/app/everley/lifaos/ui/pad/PadFocus.kt
package app.everley.lifaos.ui.pad

import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.view.Choreographer
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.QuickMenu
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.WeakHashMap
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** 手把上除了方向、A、B 以外的按鍵，對應到底部按鍵指引的動作。 */
enum class PadKey { RING, ESCAPE, PREV, NEXT, HOME, SEARCH, LEFT, RIGHT }

/** 蓋在最上面的東西收到的動作：上一個、下一個、確認、返回。 */
enum class PadMove { PREV, NEXT, OK, BACK }

object PadBus {
    private val _keys = MutableSharedFlow<PadKey>(extraBufferCapacity = 8)
    val keys = _keys.asSharedFlow()
    fun send(k: PadKey) { _keys.tryEmit(k) }

    /** 任天堂手把的 A 在右邊：打開之後右邊確認、下面返回。 */
    @Volatile var swapAB = false
    /** 低刺激時選取框直接跳過去，不滑動。 */
    @Volatile var motion = true
    internal var greeted = false

    /** 對話、工具輪、快速選單打開時自己接方向鍵。後面的焦點留在原地，關掉之後剛好回到同一格。 */
    internal val grips = mutableListOf<(PadMove) -> Unit>()
}

/**
 * 掌機的選取框：用手把或鍵盤操作時，一個黃色的框會滑到目前選中的東西外面。
 * 每個視窗（主畫面、對話框、底部紙片）都由系統告訴我們目前的焦點在哪，畫面本身不用改。
 * 手指一碰螢幕，框就收起來，迴圈也跟著停。
 */
class PadFocus(private val act: ComponentActivity) {
    private val decor: View get() = act.window.decorView
    private val density = act.resources.displayMetrics.density
    private val ring = RingDrawable(density)
    private val hooked = WeakHashMap<View, Boolean>()
    private val rect = Rect()
    private val goal = RectF()
    private var host: View? = null
    private var running = false
    private var last = 0L
    private var clock = 0f

    private val touchMode = ViewTreeObserver.OnTouchModeChangeListener { touching -> if (touching) stop() else start() }
    private val frame = Choreographer.FrameCallback { ns -> step(ns) }

    fun attach() { decor.viewTreeObserver.addOnTouchModeChangeListener(touchMode) }

    fun resume() { if (decor.isAttachedToWindow && !decor.isInTouchMode) start() }
    fun pause() = stop()

    private fun start() {
        if (running) return
        running = true; last = 0L
        Choreographer.getInstance().postFrameCallback(frame)
    }

    private fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(frame)
        ring.shown = 0f
        host?.let { h -> h.overlay.remove(ring); h.invalidate() }
        host = null
    }

    /** 現在收得到按鍵的那個視窗。 */
    private fun top(): View {
        if (Build.VERSION.SDK_INT >= 29) {
            val all = runCatching { WindowInspector.getGlobalWindowViews() }.getOrNull().orEmpty()
            all.lastOrNull { it.hasWindowFocus() && it.isShown }?.let { return it }
        }
        return decor
    }

    private fun step(ns: Long) {
        if (!running) return
        val dt = if (last == 0L) 0.016f else ((ns - last) / 1e9f).coerceIn(0.001f, 0.05f)
        last = ns; clock += dt
        val root = top()
        if (root !== decor && Build.VERSION.SDK_INT >= 28 && hooked.put(root, true) == null) root.addOnUnhandledKeyEventListener { v, e -> onKey(v, e) }
        val found = !(root === decor && PadBus.grips.isNotEmpty()) && locate(root)
        if (host !== root) {
            host?.let { it.overlay.remove(ring); it.invalidate() }
            host = root; ring.shown = 0f
            root.overlay.add(ring)
        }
        if (found) {
            val fresh = ring.shown < 0.02f
            val jump = abs(goal.centerX() - ring.at.centerX()) + abs(goal.centerY() - ring.at.centerY())
            if (!fresh && jump > 2f * density && ring.settled) { SoundFx.play(Cue.FOCUS); ring.settled = false }
            val k = if (fresh || !PadBus.motion) 1f else 1f - exp(-dt * 24f)
            ring.at.set(mix(ring.at.left, goal.left, k), mix(ring.at.top, goal.top, k), mix(ring.at.right, goal.right, k), mix(ring.at.bottom, goal.bottom, k))
            if (jump < 1.5f * density) ring.settled = true
        }
        ring.shown = mix(ring.shown, if (found) 1f else 0f, 1f - exp(-dt * 18f))
        ring.beat = if (PadBus.motion) (sin(clock * 4.2f) + 1f) / 2f else 0f
        ring.sync()
        Choreographer.getInstance().postFrameCallback(frame)
    }

    private fun locate(root: View): Boolean {
        val f = root.findFocus() ?: return false
        // 正在打字：輸入框自己有框線和游標，選取框疊上去會蓋到第一個字
        if (f.onCheckIsTextEditor()) return false
        rect.set(0, 0, 0, 0)
        f.getFocusedRect(rect)
        if (rect.left == Int.MIN_VALUE || rect.isEmpty) return false
        // 整個視窗都是「焦點」代表其實什麼都沒選到
        if (rect.width() >= f.width && rect.height() >= f.height) return false
        if (f !== root) runCatching { (root as ViewGroup).offsetDescendantRectToMyCoords(f, rect) }.onFailure { return false }
        goal.set(rect)
        return true
    }

    /** 已經交給蓋在上面的東西的鍵：放開以前都算它的，不會漏到後面再按一次。 */
    private val eaten = HashSet<Int>()

    /** 有東西蓋在上面時，方向、確認、返回先交給它。 */
    fun grab(e: KeyEvent): Boolean {
        val code = e.keyCode
        if (e.action == KeyEvent.ACTION_UP) return eaten.remove(code)
        if (e.action != KeyEvent.ACTION_DOWN) return false
        if (e.repeatCount == 0) eaten.remove(code)
        val to = PadBus.grips.lastOrNull() ?: return code in eaten
        val yes = if (PadBus.swapAB) KeyEvent.KEYCODE_BUTTON_B else KeyEvent.KEYCODE_BUTTON_A
        val no = if (PadBus.swapAB) KeyEvent.KEYCODE_BUTTON_A else KeyEvent.KEYCODE_BUTTON_B
        val m = when (code) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_LEFT -> PadMove.PREV
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT -> PadMove.NEXT
            yes, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> PadMove.OK
            no, KeyEvent.KEYCODE_ESCAPE -> PadMove.BACK
            else -> return false
        }
        eaten += code
        if (e.repeatCount == 0 || (m == PadMove.PREV || m == PadMove.NEXT) && e.repeatCount % 4 == 0) to(m)
        return true
    }

    /** 沒有被畫面吃掉的手把按鍵都到這裡。前面開著紙片或照片時，工具輪、找找看、換分頁不會跑到後面去動。 */
    fun onKey(root: View, e: KeyEvent): Boolean {
        val code = e.keyCode
        if (!KeyEvent.isGamepadButton(code)) return false
        val down = e.action == KeyEvent.ACTION_DOWN
        val first = down && e.repeatCount == 0
        if (first && !PadBus.greeted) {
            PadBus.greeted = true
            LifaMessenger.banner("方向鍵移動，A 確認、按住是選單，B 返回，L／R 換分頁", "手把接上了", "gamepad")
        }
        val yes = if (PadBus.swapAB) KeyEvent.KEYCODE_BUTTON_B else KeyEvent.KEYCODE_BUTTON_A
        val no = if (PadBus.swapAB) KeyEvent.KEYCODE_BUTTON_A else KeyEvent.KEYCODE_BUTTON_B
        // X 和 Y 在任天堂手把上也是左右對調
        val ringKey = if (PadBus.swapAB) KeyEvent.KEYCODE_BUTTON_X else KeyEvent.KEYCODE_BUTTON_Y
        val hideKey = if (PadBus.swapAB) KeyEvent.KEYCODE_BUTTON_Y else KeyEvent.KEYCODE_BUTTON_X
        when (code) {
            yes -> confirm(root, e)
            no -> if (e.action == KeyEvent.ACTION_UP) back(root)
            ringKey -> if (first && root === decor) PadBus.send(PadKey.RING)
            hideKey -> if (first) PadBus.send(PadKey.ESCAPE)
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_L2 -> if (first) PadBus.send(if (root === decor) PadKey.PREV else PadKey.LEFT)
            KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_R2 -> if (first) PadBus.send(if (root === decor) PadKey.NEXT else PadKey.RIGHT)
            KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_BUTTON_MODE -> if (first) PadBus.send(PadKey.HOME)
            KeyEvent.KEYCODE_BUTTON_SELECT -> if (first && root === decor) PadBus.send(PadKey.SEARCH)
            else -> return false
        }
        return true
    }

    private var held = false

    /** 按一下是確認，按住不放是長按（叫出快速選單）。 */
    private fun confirm(root: View, e: KeyEvent) {
        fun send(action: Int) = root.dispatchKeyEvent(KeyEvent(e.downTime, SystemClock.uptimeMillis(), action, KeyEvent.KEYCODE_DPAD_CENTER, 0))
        if (e.action == KeyEvent.ACTION_DOWN) {
            if (e.repeatCount == 0) held = false
            else if (!held) { held = true; if (root === decor && ring.shown > 0.5f) QuickMenu.fireAt(ring.at.centerX(), ring.at.centerY()) }
        } else if (e.action == KeyEvent.ACTION_UP && !held) {
            send(KeyEvent.ACTION_DOWN)
            root.postDelayed({ send(KeyEvent.ACTION_UP) }, 60)
        }
    }

    private fun back(root: View) {
        // 在首頁按 B 不會離開 App，跟掌機一樣
        if (root === decor && !act.onBackPressedDispatcher.hasEnabledCallbacks()) { SoundFx.play(Cue.NOPE); return }
        SoundFx.play(Cue.BACK)
        val owner: OnBackPressedDispatcherOwner = if (root === decor) act else root.findViewTreeOnBackPressedDispatcherOwner() ?: act
        owner.onBackPressedDispatcher.onBackPressed()
    }

    private fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k
}

/** 選取框本人：外面一圈淡光，中間黃色，裡面一條細白線，放在什麼底色上都看得到。 */
private class RingDrawable(private val d: Float) : Drawable() {
    val at = RectF()
    var shown = 0f
    var beat = 0f
    var settled = true
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val r = RectF()

    fun sync() {
        val pad = 14 * d
        setBounds((at.left - pad).toInt(), (at.top - pad).toInt(), (at.right + pad).toInt(), (at.bottom + pad).toInt())
        invalidateSelf()
    }

    private fun line(c: Canvas, gap: Float, width: Float, color: Int, alpha: Float) {
        r.set(at); r.inset(-gap, -gap)
        val round = min(r.height() / 2f, 28 * d + gap)
        paint.color = color; paint.alpha = (255 * alpha * shown).toInt().coerceIn(0, 255); paint.strokeWidth = width
        c.drawRoundRect(r, round, round, paint)
    }

    override fun draw(canvas: Canvas) {
        if (shown < 0.02f) return
        val g = (3.2f + 1.3f * beat) * d + (1f - shown) * 8 * d
        line(canvas, g + 2.4f * d, 5 * d, 0xFFF8B62B.toInt(), 0.22f + 0.16f * beat)
        line(canvas, g, 3.6f * d, 0xFFF8B62B.toInt(), 1f)
        line(canvas, g - 2.3f * d, 1.2f * d, 0xFFFFFFFF.toInt(), 0.9f)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(filter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java") override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** 現在是不是用手把或鍵盤在操作；手指一碰螢幕就不是了。 */
@Composable
fun padMode(): Boolean = LocalInputModeManager.current.inputMode == InputMode.Keyboard

/** 對話、工具輪、快速選單這種一次只選一個的東西：打開的時候自己接方向鍵。 */
@Composable
fun PadGrip(onMove: (PadMove) -> Unit) {
    val go by rememberUpdatedState(onMove)
    DisposableEffect(Unit) {
        val g: (PadMove) -> Unit = { go(it) }
        PadBus.grips += g
        onDispose { PadBus.grips -= g }
    }
}

/** 裡面有很多東西可以選的（資料夾）：打開時把焦點帶進去，也不會跑到後面。 */
@Composable
fun Modifier.padTrap(key: Any? = Unit): Modifier {
    val fr = remember { FocusRequester() }
    val inside = remember { booleanArrayOf(false) }
    val keys = padMode()
    // 剛出現的那一格還沒排好位置，要等畫面畫過一次才接得到焦點
    LaunchedEffect(keys, key) { if (keys) for (i in 0 until 20) { withFrameNanos { }; runCatching { fr.requestFocus() }; if (inside[0]) break } }
    return this.onFocusChanged { inside[0] = it.hasFocus }.focusRequester(fr).focusProperties { onExit = { cancelFocusChange() } }.focusGroup()
}
