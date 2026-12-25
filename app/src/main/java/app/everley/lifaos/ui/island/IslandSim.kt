package app.everley.lifaos.ui.island

import androidx.compose.ui.geometry.Offset
import app.everley.lifaos.data.content.CritterCatalog
import app.everley.lifaos.data.content.CritterDef
import java.time.LocalDateTime
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class Actor(val id: String, val name: String, val sheet: Sheet, var x: Float, var y: Float, val npcId: String = "", val pet: Boolean = false) {
    val route = ArrayDeque<Offset>()
    var face = 1f
    var back = false
    var step = 0f
    var wait = Random.nextFloat() * 4f
    var happy = 0f
    var speed = if (pet) 55f else 42f
    val moving get() = route.isNotEmpty()
    private val blinkAt = Random.nextFloat() * 4f

    fun frame(t: Float): Int = when {
        moving -> { val k = (step / 16f).toInt() % 4; if (pet) (if (k % 2 == 0) 2 else 3) else listOf(2, 0, 3, 0)[k].let { if (back) (if (it == 0) 5 else it + 3) else it } }
        happy > 0 && !pet -> 4
        (t + blinkAt) % 4f < 0.14f -> 1
        else -> 0
    }
}

/** 花叢上的蟲。 */
class Bug(val def: CritterDef, var x: Float, var y: Float, val seed: Float)

/** 往上飄、會淡掉的小粒子（葉子、星星、水花）。 */
class Bit(var x: Float, var y: Float, val vx: Float, var vy: Float, val color: Long, val size: Float, var life: Float)

/**
 * 島嶼模擬：居民散步、玩家走路、蟲飛來飛去、鏡頭跟隨。座標是世界單位（2400×1000）。
 * 只有純計算，不碰 Compose；畫面每一格呼叫 update() 後重畫。
 */
class IslandSim {
    var cam = 940f
    var follow = 0f
    var t = 0f
    var player: Actor? = null
    val actors = ArrayList<Actor>()
    val bugs = ArrayList<Bug>()
    val bits = ArrayList<Bit>()
    var shakeId = ""
    var shakeT = 0f
    private var onArrive: (() -> Unit)? = null
    private var bugWait = 0f

    companion object {
        /** 河中心線 */
        private val river = listOf(470f to 985f, 540f to 965f, 620f to 1000f, 700f to 1060f, 780f to 1050f, 860f to 1090f, 1000f to 1140f)
        fun riverX(y: Float): Float {
            if (y <= river.first().first) return river.first().second
            for (i in 1 until river.size) { val (y1, x1) = river[i]; if (y <= y1) { val (y0, x0) = river[i - 1]; return x0 + (x1 - x0) * (y - y0) / (y1 - y0) } }
            return river.last().second
        }
        private const val UP = 0; private const val LEFT = 1; private const val RIGHT = 2
        private fun zone(p: Offset) = if (p.y < 480f && p.x < 930f) UP else if (p.x < riverX(p.y)) LEFT else RIGHT

        fun isSea(p: Offset) = p.y > 948f
        fun isRiver(p: Offset) = p.y > 480f && abs(p.x - riverX(p.y)) < 46f && !(p.y in 590f..700f)

        /** 把任意一點拉回走得到的地方。 */
        fun walkable(p: Offset): Offset {
            if (p.y < 470f && p.x < 900f) return Offset(p.x.coerceIn(40f, 850f), p.y.coerceIn(424f, 436f))
            var x = p.x.coerceIn(30f, 2350f); val y = p.y.coerceIn(if (p.x < 940f) 560f else 510f, 934f)
            if (y !in 600f..690f) { val r = riverX(y); if (abs(x - r) < 78f) x = if (x < r) r - 78f else r + 78f }
            return Offset(x, y)
        }

        /** 高地走樓梯、過河走橋，其他就直直走。 */
        fun path(a: Offset, b: Offset): List<Offset> {
            val za = zone(a); val zb = zone(b)
            val out = ArrayList<Offset>()
            if (za == zb) { out += b; return out }
            val stairs = listOf(Offset(604f, 430f), Offset(602f, 552f)); val bridge = listOf(Offset(900f, 668f), Offset(1024f, 648f), Offset(1150f, 668f))
            when (za) { UP -> out += stairs; RIGHT -> out += bridge.reversed(); else -> Unit }
            when { za == UP && zb == RIGHT -> out += bridge; zb == UP -> out += stairs.reversed(); za == LEFT && zb == RIGHT -> out += bridge }
            out += b
            return out
        }

        private val spots = listOf(
            Offset(250f, 432f), Offset(420f, 430f), Offset(735f, 432f), Offset(330f, 724f), Offset(560f, 752f), Offset(720f, 738f), Offset(440f, 800f), Offset(260f, 860f), Offset(860f, 850f), Offset(1240f, 700f),
            Offset(1400f, 690f), Offset(1500f, 660f), Offset(1330f, 790f), Offset(1755f, 650f), Offset(1650f, 780f), Offset(1950f, 790f), Offset(2040f, 710f), Offset(2220f, 600f), Offset(1420f, 900f), Offset(1860f, 910f), Offset(600f, 905f),
        )
        private val flowersAt = listOf(Offset(470f, 676f), Offset(210f, 682f), Offset(820f, 716f), Offset(1580f, 676f), Offset(1230f, 626f), Offset(1880f, 666f), Offset(2140f, 656f), Offset(640f, 800f), Offset(1700f, 830f), Offset(120f, 740f), Offset(1320f, 850f))
    }

    fun walkTo(target: Offset, fast: Boolean = false, arrive: (() -> Unit)? = null) {
        val p = player ?: run { arrive?.invoke(); return }
        val to = walkable(target)
        val pts = path(Offset(p.x, p.y), to)
        p.route.clear(); p.route.addAll(pts)
        var len = 0f; var c = Offset(p.x, p.y)
        pts.forEach { len += (it - c).getDistance(); c = it }
        p.speed = if (fast) maxOf(300f, len / 0.8f) else maxOf(230f, len / 2.2f)
        onArrive = arrive
        follow = 3f
        if (len < 2f) { p.route.clear(); val f = onArrive; onArrive = null; f?.invoke() }
    }

    fun shake(id: String) { shakeId = id; shakeT = 0.6f }

    fun burst(x: Float, y: Float, colors: List<Long>, n: Int = 12, up: Float = 120f) {
        repeat(n) { val (dx, _) = Folk.ring(it, n, 1f); bits += Bit(x, y, dx * (40f + Random.nextFloat() * 60f), -up * (0.5f + Random.nextFloat() * 0.7f), colors[it % colors.size], 5f + Random.nextFloat() * 5f, 1f) }
    }

    fun update(dt: Float, viewW: Float, dragging: Boolean, now: LocalDateTime) {
        t += dt
        if (shakeT > 0) shakeT -= dt
        player?.let { p ->
            val was = p.moving
            move(p, dt)
            if (was && !p.moving) { val f = onArrive; onArrive = null; f?.invoke() }
            if (dragging) follow = 0f
            if (p.moving) follow = 1.2f
            if (follow > 0) { follow -= dt; cam += ((p.x - viewW / 2) - cam) * minOf(1f, dt * 5f) }
        }
        actors.forEach { a ->
            if (a.happy > 0) a.happy -= dt
            if (a.moving) move(a, dt) else {
                a.wait -= dt
                if (a.wait <= 0f) {
                    a.wait = 3f + Random.nextFloat() * 9f
                    val near = spots.filter { hypot(it.x - a.x, it.y - a.y) in 40f..620f }
                    (near.ifEmpty { spots }).random().let { s -> a.route.addAll(path(Offset(a.x, a.y), walkable(Offset(s.x + Random.nextInt(-50, 50), s.y + Random.nextInt(-16, 20))))) }
                }
            }
        }
        player?.let { if (it.happy > 0) it.happy -= dt }
        bugWait -= dt
        if (bugs.size < 3 && bugWait <= 0f) {
            bugWait = 6f
            val at = flowersAt.filter { f -> bugs.none { abs(it.x - f.x) < 60f } }.random()
            bugs += Bug(CritterCatalog.pick("bug", "", now, Random), at.x, at.y, Random.nextFloat() * 10f)
        }
        val it = bits.iterator()
        while (it.hasNext()) { val b = it.next(); b.life -= dt * 1.1f; b.x += b.vx * dt; b.y += b.vy * dt; b.vy += 220f * dt; if (b.life <= 0) it.remove() }
        cam = cam.coerceIn(0f, (IslandArt.W - viewW).coerceAtLeast(0f))
    }

    private fun move(a: Actor, dt: Float) {
        val to = a.route.firstOrNull() ?: return
        val dx = to.x - a.x; val dy = to.y - a.y
        val d = hypot(dx, dy)
        val s = a.speed * dt
        a.step += minOf(s, 9f * 30f * dt + s * 0.2f)
        if (abs(dx) > 3f) a.face = if (dx > 0) 1f else -1f
        a.back = dy < -abs(dx) * 1.1f
        if (d <= s) { a.x = to.x; a.y = to.y; a.route.removeFirst(); if (a.route.isEmpty()) a.back = false } else { a.x += dx / d * s; a.y += dy / d * s }
    }

    fun bugPos(b: Bug): Offset = if (b.def.id in setOf("b_snail", "b_stick", "b_rhino", "b_stag", "b_longarm", "b_mantis", "b_cricket", "b_lady", "b_longhorn")) Offset(b.x + sin(t * 0.3f + b.seed) * 14f, b.y + 20f)
    else Offset(b.x + sin(t * 0.7f + b.seed) * 46f, b.y - 26f + sin(t * 1.9f + b.seed) * 18f)
}
