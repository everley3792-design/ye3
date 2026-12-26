// File: app/src/main/java/app/everley/lifaos/physics/Balls.kt
package app.everley.lifaos.physics

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** 一顆會滾會撞的球（單位隨你，半徑一樣就好算）。 */
class Ball(var x: Float, var y: Float, val r: Float, val tone: Int) { var vx = 0f; var vy = 0f; var a = 0f; var va = 0f }

/**
 * 圓形玻璃罩裡的一堆扭蛋：重力（可以跟著手機傾斜）、互撞、撞玻璃、摩擦讓它們滾。
 * 每一步都把重疊的推開，疊在一起也站得穩。
 */
class BallJar(val cx: Float, val cy: Float, val radius: Float, val floor: Float, n: Int, r: Float, seed: Int = 7) {
    val balls: List<Ball>
    private val px = FloatArray(n); private val py = FloatArray(n); private val wx = FloatArray(n); private val wy = FloatArray(n)
    var gx = 0f; var gy = 1f
    /** 撞得最大力的那一下（給聲音和震動用），讀完自己歸零 */
    var knock = 0f
    init {
        val rnd = Random(seed)
        balls = List(n) { i -> Ball(cx + (rnd.nextFloat() - 0.5f) * radius, cy - radius * 0.6f + (i / 4) * r * 1.5f, r, i) }
        repeat(400) { step(1f / 60f) }
        knock = 0f; balls.forEach { it.vx = 0f; it.vy = 0f; it.va = 0f }
    }
    fun stir(power: Float, spin: Float, rnd: Random = Random.Default) = balls.forEach { b ->
        val a = rnd.nextFloat() * 2 * PI.toFloat()
        b.vx += cos(a) * power * radius * 0.6f + spin * radius * 0.5f; b.vy += sin(a) * power * radius * 0.4f - power * radius * (0.8f + rnd.nextFloat())
    }
    val still: Boolean get() = balls.all { abs(it.vx) + abs(it.vy) < radius * 0.06f }

    /** 先照速度走一步，再把疊到的推開；速度用「真的走了多少」回推，所以疊著的時候會慢慢停下來，不會抖。 */
    fun step(dt: Float) {
        if (dt <= 0f) return
        val g = radius * 7f
        for (i in balls.indices) { val b = balls[i]; px[i] = b.x; py[i] = b.y; wx[i] = b.vx + gx * g * dt; wy[i] = b.vy + gy * g * dt; b.x += wx[i] * dt; b.y += wy[i] * dt }
        repeat(8) {
            for (i in balls.indices) for (j in i + 1 until balls.size) {
                val p = balls[i]; val q = balls[j]
                val dx = q.x - p.x; val dy = q.y - p.y; val d = hypot(dx, dy); val m = p.r + q.r
                if (d >= m || d < 1e-5f) continue
                val o = (m - d) / 2 / d
                p.x -= dx * o; p.y -= dy * o; q.x += dx * o; q.y += dy * o
            }
            for (b in balls) {
                if (b.y > floor - b.r) b.y = floor - b.r
                val dx = b.x - cx; val dy = b.y - cy; val d = hypot(dx, dy); val lim = radius - b.r
                if (d > lim) { b.x = cx + dx / d * lim; b.y = cy + dy / d * lim }
            }
        }
        val low = radius * 0.05f
        for (i in balls.indices) {
            val b = balls[i]
            var vx = (b.x - px[i]) / dt; var vy = (b.y - py[i]) / dt
            // 被擋下來多少：大力撞上就彈回一點，也拿來決定聲音多大
            val lx = wx[i] - vx; val ly = wy[i] - vy; val lost = hypot(lx, ly)
            if (lost > radius * 1.1f) { vx -= lx * 0.22f; vy -= ly * 0.22f; if (lost > knock) knock = lost }
            val drag = 1f - 1.4f * dt; vx *= drag; vy *= drag
            if (hypot(vx, vy) < low) { vx *= 0.8f; vy *= 0.8f }
            b.vx = vx; b.vy = vy; b.va = vx / b.r; b.a += b.va * dt * 0.8f
        }
    }
}
