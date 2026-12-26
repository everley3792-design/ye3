// File: app/src/main/java/app/everley/lifaos/physics/Cards.kt
package app.everley.lifaos.physics

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** 桌上的一張紙牌。a 是轉了幾度。 */
class CardBody(@JvmField val id: Int) {
    @JvmField var x = 0f; @JvmField var y = 0f; @JvmField var a = 0f
    @JvmField var vx = 0f; @JvmField var vy = 0f; @JvmField var va = 0f
    /** 要回去的地方；home 為 true 時會用彈簧拉回去 */
    @JvmField var hx = 0f; @JvmField var hy = 0f; @JvmField var ha = 0f; @JvmField var home = false; @JvmField var wait = 0f
}

/**
 * 抹牌用的牌桌：手指壓在牌上推，壓得到的牌跟著走，碰到邊緣的牌會被帶著轉；放手之後靠紙和桌布的摩擦慢慢停下來。
 * 單位是像素，w、h 是桌面大小，cw、ch 是一張牌的大小。
 */
class CardTable(val n: Int, seed: Long = System.nanoTime()) {
    val r = Random(seed)
    val cards = List(n) { CardBody(it) }
    /** 由下往上的疊放順序 */
    val order = ArrayList(cards)
    var w = 1000f; var h = 1400f; var cw = 200f; var ch = 300f
    /** 這一格裡有多少牌在動（用來決定沙沙聲多大） */
    var rustle = 0f

    fun pile(x: Float = w / 2, y: Float = h / 2) { order.forEachIndexed { i, c -> c.x = x - i * cw * 0.0016f; c.y = y - i * cw * 0.0022f; c.a = 0f; c.vx = 0f; c.vy = 0f; c.va = 0f; c.home = false } }

    /** 收成一疊：每張牌晚一點點出發，聽起來像在整理 */
    fun gather(x: Float = w / 2, y: Float = h / 2) { order.forEachIndexed { i, c -> c.hx = x - i * cw * 0.0016f; c.hy = y - i * cw * 0.0022f; c.ha = Math.round(c.a / 180f) * 180f; c.home = true; c.wait = (n - i) * 0.003f } }

    /** 手指在 (px, py)，速度 (fx, fy) 像素／秒。壓在上面的牌被推得最多，下面的只被帶到一點。 */
    fun push(px: Float, py: Float, fx: Float, fy: Float, dt: Float) {
        val reach = cw * 0.62f; var seen = 0
        for (i in order.indices.reversed()) {
            val c = order[i]; val dx = px - c.x; val dy = py - c.y
            val q = Math.toRadians(c.a.toDouble()); val co = cos(q).toFloat(); val si = sin(q).toFloat()
            // 換到牌自己的座標，看手指離牌面多遠
            val lx = dx * co + dy * si; val ly = -dx * si + dy * co
            val ox = (abs(lx) - cw / 2).coerceAtLeast(0f); val oy = (abs(ly) - ch / 2).coerceAtLeast(0f); val d = sqrt(ox * ox + oy * oy)
            if (d > reach) continue
            val press = exp(-(d * d) / (reach * reach * 0.25f)) * exp(-seen * 0.028f); seen++
            c.home = false
            val g = 1 - exp(-press * 26f * dt); val slip = 0.72f + r.nextFloat() * 0.45f
            c.vx += (fx * slip - c.vx) * g; c.vy += (fy * slip - c.vy) * g
            // 推在旁邊就會轉：力臂叉乘速度
            val torque = (dx * fy - dy * fx) / (cw * cw + ch * ch) * 130f
            c.va += (torque - c.va * 0.25f) * g * (0.7f + r.nextFloat() * 0.6f)
        }
    }

    /** 牌被抹到別人上面去：偶爾換一下上下順序 */
    fun mixOrder(k: Int = 3) { repeat(k) { val i = r.nextInt(n); val c = order.removeAt(i); order.add(r.nextInt(n), c) } }

    fun step(dt: Float) {
        rustle = 0f
        for (c in cards) {
            if (c.home) {
                if (c.wait > 0f) { c.wait -= dt; continue }
                val k = 190f; val z = 23f
                c.vx += ((c.hx - c.x) * k - c.vx * z) * dt; c.vy += ((c.hy - c.y) * k - c.vy * z) * dt; c.va += ((c.ha - c.a) * k - c.va * z) * dt
            } else {
                val v = sqrt(c.vx * c.vx + c.vy * c.vy)
                if (v > 0f) { val drop = (cw * 5.2f + v * 2.1f) * dt; val s = ((v - drop) / v).coerceAtLeast(0f); c.vx *= s; c.vy *= s }
                val w0 = abs(c.va); if (w0 > 0f) { val s = ((w0 - (260f + w0 * 2.4f) * dt) / w0).coerceAtLeast(0f); c.va *= s }
            }
            c.x += c.vx * dt; c.y += c.vy * dt; c.a += c.va * dt
            if (!c.home) {
                val m = cw * 0.42f
                if (c.x < m) { c.x = m; c.vx = abs(c.vx) * 0.25f }; if (c.x > w - m) { c.x = w - m; c.vx = -abs(c.vx) * 0.25f }
                if (c.y < m) { c.y = m; c.vy = abs(c.vy) * 0.25f }; if (c.y > h - m) { c.y = h - m; c.vy = -abs(c.vy) * 0.25f }
            }
            rustle += minOf(1f, sqrt(c.vx * c.vx + c.vy * c.vy) / (cw * 8))
        }
        rustle /= n
    }
    val calm: Boolean get() = cards.all { abs(it.vx) + abs(it.vy) < cw * 0.03f && abs(it.va) < 3f && (!it.home || abs(it.x - it.hx) + abs(it.y - it.hy) < cw * 0.02f) }
}

/** 一疊牌的順序。每種洗法真的改變順序，抽到哪一張就是哪一張。 */
class Deck(ids: List<String>, seed: Long = System.nanoTime(), private val turn: Double = 0.3) {
    private val r = Random(seed)
    class Card(val id: String, var rev: Boolean)
    val cards = ids.map { Card(it, false) }.toMutableList()
    init { cards.shuffle(r); cards.forEach { it.rev = r.nextDouble() < turn } }
    /** 鴿尾：分兩半，一張一張交錯落下（Gilbert–Shannon–Reeds 模型，跟真人洗的分布一樣） */
    fun riffle(): List<Boolean> {
        var cut = 0; repeat(cards.size) { if (r.nextBoolean()) cut++ }
        val a = ArrayDeque(cards.take(cut)); val b = ArrayDeque(cards.drop(cut)); val out = ArrayList<Card>(); val from = ArrayList<Boolean>()
        while (a.isNotEmpty() || b.isNotEmpty()) { val left = r.nextInt(a.size + b.size) < a.size; out += if (left) a.removeFirst() else b.removeFirst(); from += left }
        cards.clear(); cards += out; return from
    }
    /** 抹牌：全部打散，也會有牌轉了頭 */
    fun smear() { cards.shuffle(r); if (turn <= 0) return; cards.forEach { if (r.nextInt(5) == 0) it.rev = !it.rev }; val n = cards.count { it.rev }; val want = (cards.size * turn).toInt(); if (n > want * 1.6) cards.filter { it.rev }.shuffled(r).take(n - want).forEach { it.rev = false } }
    /** 過手洗：一小疊一小疊搬到前面 */
    fun overhand() { val out = ArrayList<Card>(); var l: List<Card> = cards.toList(); while (l.isNotEmpty()) { val k = minOf(l.size, 3 + r.nextInt(9)); out.addAll(0, l.take(k)); l = l.drop(k) }; cards.clear(); cards += out }
    fun cut(at: Float) { val k = (cards.size * at.coerceIn(0.05f, 0.95f)).toInt(); val t = cards.take(k); val b = cards.drop(k); cards.clear(); cards += b; cards += t }
    /** 自動洗的時候，停在哪裡也是隨機的 */
    fun stopAt(): Int = (cards.size * (0.2 + r.nextDouble() * 0.6)).toInt()
    fun take(i: Int): Card = cards.removeAt(i.coerceIn(0, cards.size - 1))
}
