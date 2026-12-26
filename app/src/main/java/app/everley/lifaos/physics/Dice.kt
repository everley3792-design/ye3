// File: app/src/main/java/app/everley/lifaos/physics/Dice.kt
package app.everley.lifaos.physics

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class V3(@JvmField var x: Float = 0f, @JvmField var y: Float = 0f, @JvmField var z: Float = 0f) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z); operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z); operator fun times(k: Float) = V3(x * k, y * k, z * k)
    fun dot(o: V3) = x * o.x + y * o.y + z * o.z
    fun cross(o: V3) = V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun len() = sqrt(dot(this)); fun unit(): V3 { val l = len(); return if (l < 1e-9f) V3(0f, 0f, 1f) else this * (1 / l) }
    fun set(a: Float, b: Float, c: Float) { x = a; y = b; z = c }
}

/** 一種骰子的形狀：頂點、每一面有哪些頂點（照順序）、朝外的方向、點數。 */
class DieShape(val sides: Int, val verts: List<V3>, val faces: List<IntArray>, val normals: List<V3>, val values: IntArray) {
    val centers: List<V3> = faces.map { f -> f.fold(V3()) { a, i -> a + verts[i] } * (1f / f.size) }
    /** 面心到中心有多遠 */
    val inner: Float = centers[0].dot(normals[0])
    /** 最遠的頂點離中心多遠 */
    val outer: Float = verts.maxOf { it.len() }
    // 解碰撞用的扁平資料
    internal val vx = FloatArray(verts.size) { verts[it].x }; internal val vy = FloatArray(verts.size) { verts[it].y }; internal val vz = FloatArray(verts.size) { verts[it].z }
    internal val off = FloatArray(faces.size) { centers[it].dot(normals[it]) }
    /** 每條邊：兩個頂點、方向編號（平行的邊共用一個方向） */
    internal val edgeA: IntArray; internal val edgeB: IntArray; internal val edgeDir: IntArray; internal val dirs: List<V3>
    /** 轉動慣量（質量是 1，均勻實心）：形狀不同，轉起來的感覺就不同 */
    val inertia: Float
    init {
        val seen = LinkedHashSet<Pair<Int, Int>>(); faces.forEach { f -> for (k in f.indices) { val a = f[k]; val b = f[(k + 1) % f.size]; seen += minOf(a, b) to maxOf(a, b) } }
        val d = ArrayList<V3>(); edgeA = IntArray(seen.size); edgeB = IntArray(seen.size); edgeDir = IntArray(seen.size)
        seen.forEachIndexed { i, (a, b) -> edgeA[i] = a; edgeB[i] = b; val u = (verts[b] - verts[a]).unit(); var j = d.indexOfFirst { abs(it.dot(u)) > 0.999f }; if (j < 0) { d += u; j = d.size - 1 }; edgeDir[i] = j }
        dirs = d
        // 切成一個一個從中心出發的四面體來加總
        var vol = 0f; var tr = 0f
        faces.forEach { f -> for (k in 1 until f.size - 1) { val a = verts[f[0]]; val b = verts[f[k]]; val c = verts[f[k + 1]]; val v = abs(a.dot(b.cross(c))) / 6; vol += v; tr += v / 10 * (a.dot(a) + b.dot(b) + c.dot(c) + a.dot(b) + b.dot(c) + a.dot(c)) } }
        inertia = tr / vol * 2 / 3
    }

    companion object {
        private val cache = HashMap<Int, DieShape>()
        @Synchronized fun of(sides: Int): DieShape = cache.getOrPut(sides) { build(sides) }

        private fun build(n: Int): DieShape {
            val g = (1 + sqrt(5f)) / 2; val s = floatArrayOf(-1f, 1f)
            val raw: List<V3> = when (n) {
                4 -> listOf(V3(1f, 1f, 1f), V3(1f, -1f, -1f), V3(-1f, 1f, -1f), V3(-1f, -1f, 1f))
                6 -> s.flatMap { a -> s.flatMap { b -> s.map { c -> V3(a, b, c) } } }
                8 -> listOf(V3(1f, 0f, 0f), V3(-1f, 0f, 0f), V3(0f, 1f, 0f), V3(0f, -1f, 0f), V3(0f, 0f, 1f), V3(0f, 0f, -1f))
                10 -> { val h = 0.10557f; (0 until 10).map { i -> V3(cos(i * PI.toFloat() / 5), sin(i * PI.toFloat() / 5), if (i % 2 == 0) h else -h) } + V3(0f, 0f, 1f) + V3(0f, 0f, -1f) }
                12 -> s.flatMap { a -> s.flatMap { b -> s.map { c -> V3(a, b, c) } } } + s.flatMap { a -> s.flatMap { b -> listOf(V3(0f, a / g, b * g), V3(a / g, b * g, 0f), V3(a * g, 0f, b / g)) } }
                else -> s.flatMap { a -> s.flatMap { b -> listOf(V3(0f, a, b * g), V3(a, b * g, 0f), V3(a * g, 0f, b)) } }
            }
            val big = raw.maxOf { it.len() }; val size = when (n) { 4 -> 1.18f; 6 -> 1.12f; 8 -> 1.06f; 10 -> 1.06f; 12 -> 1f; else -> 1.04f }
            val v = raw.map { it * (size / big) }
            // 找出所有平面：三個點決定一面，其他點都在同一邊
            val faces = ArrayList<IntArray>(); val normals = ArrayList<V3>()
            for (i in v.indices) for (j in i + 1 until v.size) for (k in j + 1 until v.size) {
                var nn = (v[j] - v[i]).cross(v[k] - v[i]); if (nn.len() < 1e-4f) continue
                nn = nn.unit(); var d = nn.dot(v[i]); if (d < 0) { nn = nn * -1f; d = -d }
                if (v.any { nn.dot(it) > d + 0.02f } || normals.any { it.dot(nn) > 0.999f }) continue
                val on = v.indices.filter { nn.dot(v[it]) > d - 0.02f }
                val c = on.fold(V3()) { a, q -> a + v[q] } * (1f / on.size); val ax = (v[on[0]] - c).unit(); val ay = nn.cross(ax)
                faces += on.sortedBy { q -> val e = v[q] - c; kotlin.math.atan2(e.dot(ay), e.dot(ax)) }.toIntArray(); normals += nn
            }
            return DieShape(n, v, faces, normals, number(n, normals))
        }

        /** 對面兩個加起來是同一個數（跟真的骰子一樣）；四面骰沒有對面，十面骰 0 到 9 */
        private fun number(n: Int, nm: List<V3>): IntArray {
            val out = IntArray(nm.size)
            if (n == 4) return IntArray(4) { it + 1 }
            val lo = if (n == 10) 0 else 1; val sum = if (n == 10) 9 else n + 1
            var next = lo; var flip = false
            // 大小交錯著放，避免大的都擠在同一邊
            for (i in nm.indices) if (out[i] == 0 && (n != 10 || i == nm.indices.first { j -> nm[j].dot(nm[i]) > 0.99f }) && !done(out, i, nm, n)) {
                val op = nm.indices.first { nm[it].dot(nm[i]) < -0.99f }
                if (flip) { out[i] = sum - next + SHIFT; out[op] = next + SHIFT } else { out[i] = next + SHIFT; out[op] = sum - next + SHIFT }
                next++; flip = !flip
            }
            return IntArray(out.size) { out[it] - SHIFT }
        }
        private const val SHIFT = 100
        private fun done(out: IntArray, i: Int, nm: List<V3>, n: Int) = out[i] != 0
    }
}

/** 桌上的一顆骰子 */
class Die(val shape: DieShape, val tens: Boolean = false, val tone: Int = 0) {
    val p = V3(); val v = V3(); val w = V3()
    /** 旋轉（四元數） */
    var qw = 1f; var qx = 0f; var qy = 0f; var qz = 0f
    /** 睡著：停穩了，不再計算；有東西撞過來或底下的被拿走就會醒 */
    var locked = false; var still = 0f; var age = 0f
    /** 拿在手上：跟著手指走，會推開別的骰子 */
    var held = false; val to = V3()
    internal var touch = false; internal var im = 1f; internal var ii = 1f / shape.inertia; internal var press = 0f
    private val m = FloatArray(9)
    internal val wx = FloatArray(shape.verts.size); internal val wy = FloatArray(shape.verts.size); internal val wz = FloatArray(shape.verts.size)
    internal val nx = FloatArray(shape.normals.size); internal val ny = FloatArray(shape.normals.size); internal val nz = FloatArray(shape.normals.size)
    fun mat(): FloatArray {
        val xx = qx * qx; val yy = qy * qy; val zz = qz * qz; val xy = qx * qy; val xz = qx * qz; val yz = qy * qz; val wx = qw * qx; val wy = qw * qy; val wz = qw * qz
        m[0] = 1 - 2 * (yy + zz); m[1] = 2 * (xy - wz); m[2] = 2 * (xz + wy); m[3] = 2 * (xy + wz); m[4] = 1 - 2 * (xx + zz); m[5] = 2 * (yz - wx); m[6] = 2 * (xz - wy); m[7] = 2 * (yz + wx); m[8] = 1 - 2 * (xx + yy); return m
    }
    fun turn(a: V3, m: FloatArray = mat()) = V3(m[0] * a.x + m[1] * a.y + m[2] * a.z, m[3] * a.x + m[4] * a.y + m[5] * a.z, m[6] * a.x + m[7] * a.y + m[8] * a.z)
    fun spin(dt: Float) {
        val hx = w.x * dt / 2; val hy = w.y * dt / 2; val hz = w.z * dt / 2
        val a = qw - hx * qx - hy * qy - hz * qz; val b = qx + hx * qw + hy * qz - hz * qy; val c = qy + hy * qw + hz * qx - hx * qz; val d = qz + hz * qw + hx * qy - hy * qx
        val l = 1 / sqrt(a * a + b * b + c * c + d * d); qw = a * l; qx = b * l; qy = c * l; qz = d * l
    }
    /** 把頂點和面的方向換到桌面座標（相對於自己的中心） */
    internal fun pose() {
        val m = mat(); val s = shape
        for (i in wx.indices) { val x = s.vx[i]; val y = s.vy[i]; val z = s.vz[i]; wx[i] = m[0] * x + m[1] * y + m[2] * z; wy[i] = m[3] * x + m[4] * y + m[5] * z; wz[i] = m[6] * x + m[7] * y + m[8] * z }
        for (i in nx.indices) { val n = s.normals[i]; nx[i] = m[0] * n.x + m[1] * n.y + m[2] * n.z; ny[i] = m[3] * n.x + m[4] * n.y + m[5] * n.z; nz[i] = m[6] * n.x + m[7] * n.y + m[8] * n.z }
    }
    /** 哪一面朝上：四面骰看壓在下面的那一面 */
    fun topFace(): Int { val m = mat(); var best = 0; var bz = -9f; for (i in shape.normals.indices) { val n = shape.normals[i]; val z = (m[6] * n.x + m[7] * n.y + m[8] * n.z) * (if (shape.sides == 4) -1 else 1); if (z > bz) { bz = z; best = i } }; return best }
    fun flat(): Float { val n = shape.normals[topFace()]; val m = mat(); return abs(m[6] * n.x + m[7] * n.y + m[8] * n.z) }
    /** 歪著停：靠在盤邊或別的骰子上，看不出是哪一面 */
    val cocked: Boolean get() = flat() < 0.975f
    /** 點數；百分骰的十位數是 0～90 */
    val value: Int get() = shape.values[topFace()].let { if (shape.sides == 10) (if (tens) it * 10 else it) else it }
}

/** 骰子撞到東西：多大力、是不是互撞、在盤子的哪裡（-1 左 ～ 1 右） */
class Clack(val power: Float, val dice: Boolean, val pan: Float = 0f)

private class Hit { @JvmField var a: Die? = null; @JvmField var b: Die? = null; @JvmField var nx = 0f; @JvmField var ny = 0f; @JvmField var nz = 0f; @JvmField var ax = 0f; @JvmField var ay = 0f; @JvmField var az = 0f; @JvmField var bx = 0f; @JvmField var by = 0f; @JvmField var bz = 0f; @JvmField var pen = 0f; @JvmField var mu = 0f; @JvmField var e = 0f; @JvmField var v0 = 0f; @JvmField var jn = 0f; @JvmField var j1 = 0f; @JvmField var j2 = 0f; @JvmField var mn = 0f; @JvmField var m1 = 0f; @JvmField var m2 = 0f; @JvmField var tx = 0f; @JvmField var ty = 0f; @JvmField var tz = 0f; @JvmField var ux = 0f; @JvmField var uy = 0f; @JvmField var uz = 0f }

/**
 * 有邊的骰盤。z 往上，桌面是 z = 0，單位大約是骰子的半徑。
 * 每顆骰子是真正的多面體：面碰面、邊碰邊都用自己的形狀算接觸點，所以會用角站一下、翻過去、互相頂開、疊起來。
 * 絨布有滾動的阻力，骰子是自己慢下來的，沒有人在幾秒後把它按住；停下來朝上的那一面就是結果。
 */
class DiceTray(var halfW: Float, var halfH: Float, seed: Long = System.nanoTime()) {
    val dice = ArrayList<Die>()
    val hits = ArrayList<Clack>()
    private val rnd = Random(seed)
    var gx = 0f; var gy = 0f
    private val pool = ArrayList<Hit>(); private var used = 0
    private companion object { const val G = 42f; const val SLOP = 0.006f; const val SUBS = 4; const val FELT = 0.38f; const val RAIL = 0.22f; const val CHIP = 0.2f; const val ROLL = 0.034f }

    fun add(sides: Int, tens: Boolean = false, tone: Int = 0): Die = Die(DieShape.of(sides), tens, tone).also { dice += it }
    fun drop(d: Die) { dice.remove(d); wake(d) }

    /** 隨機的方向：每一面的機會才會一樣 */
    private fun shuffle(d: Die) { val q = FloatArray(4) { val u = rnd.nextFloat().coerceAtLeast(1e-6f); sqrt(-2 * kotlin.math.ln(u)) * cos(2 * PI.toFloat() * rnd.nextFloat()) }; val l = 1 / sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3]).coerceAtLeast(1e-6f); d.qw = q[0] * l; d.qx = q[1] * l; d.qy = q[2] * l; d.qz = q[3] * l }

    /** 從盤邊丟出去：從一邊往另一邊，帶著隨機的轉；dx、dy 是手指甩的方向（沒有就隨便挑） */
    fun throwAll(list: List<Die> = dice.toList(), dx: Float = 0f, dy: Float = 0f, power: Float = 1f) {
        val a = if (abs(dx) + abs(dy) < 0.01f) rnd.nextFloat() * 2 * PI.toFloat() else kotlin.math.atan2(dy, dx)
        val ux = cos(a); val uy = sin(a); val wide = (halfW * abs(uy) + halfH * abs(ux)) * 2 - 2.6f; val per = (wide / 2.5f).toInt().coerceIn(1, 6)
        list.forEachIndexed { i, d ->
            val col = i % per - (minOf(per, list.size - i / per * per) - 1) / 2f; val lay = i / per
            // 一把骰子一層一層離手，不會一開始就卡在一起
            d.p.set((-ux * halfW * 0.5f - uy * col * 2.5f).coerceIn(-halfW + 1.25f, halfW - 1.25f), (-uy * halfH * 0.5f + ux * col * 2.5f).coerceIn(-halfH + 1.25f, halfH - 1.25f), 2.4f + lay * 2.5f + rnd.nextFloat() * 0.3f)
            launch(d, ux, uy, (9f + rnd.nextFloat() * 6f) * power); shuffle(d)
        }
    }
    /** 從手上放開：從現在的位置飛出去，不會先跳到別的地方。vx、vy 是手的速度（單位／秒）。 */
    fun toss(list: List<Die>, vx: Float, vy: Float) {
        val s = sqrt(vx * vx + vy * vy); val k = (if (s < 5f) 5f / s.coerceAtLeast(0.5f) else if (s > 26f) 26f / s else 1f)
        list.forEach { d -> d.held = false; val r = s * k; launch(d, if (s < 0.5f) rnd.nextFloat() - 0.5f else vx / s, if (s < 0.5f) rnd.nextFloat() - 0.5f else vy / s, r * (0.88f + rnd.nextFloat() * 0.24f)); shuffle(d) }
    }
    private fun launch(d: Die, ux: Float, uy: Float, s: Float) {
        d.v.set(ux * s + rnd.nextFloat() * 3 - 1.5f, uy * s + rnd.nextFloat() * 3 - 1.5f, 1f + rnd.nextFloat() * 4f)
        d.w.set(-uy * s * 1.2f + rnd.nextFloat() * 18 - 9, ux * s * 1.2f + rnd.nextFloat() * 18 - 9, rnd.nextFloat() * 16 - 8)
        d.still = 0f; d.locked = false; d.held = false; d.age = 0f
    }
    /** 拿起來：底下和旁邊靠著它的會醒 */
    fun hold(d: Die) { wake(d); d.held = true; d.locked = false; d.to.set(d.p.x, d.p.y, 2.6f) }
    /** 沒有要丟，放回桌上 */
    fun release(d: Die) { d.held = false; d.locked = false; d.still = 0f; d.v.set(0f, 0f, 0f); d.w.set(0f, 0f, 0f) }
    fun wake(d: Die) { for (o in dice) if (o !== d && o.locked) { val x = o.p.x - d.p.x; val y = o.p.y - d.p.y; val z = o.p.z - d.p.z; if (x * x + y * y + z * z < 7f) { o.locked = false; o.still = 0f } } }

    val rest: Boolean get() = dice.all { it.locked || it.held }

    fun step(dt: Float) {
        val h = dt / SUBS; repeat(SUBS) { sub(h) }
        for (d in dice) if (!d.locked && !d.held) {
            d.age += dt; val calm = d.touch && d.v.dot(d.v) < 0.012f && d.w.dot(d.w) < 0.03f
            if (calm) d.still += dt else d.still = 0f
            if (d.still > 0.28f) { d.locked = true; d.v.set(0f, 0f, 0f); d.w.set(0f, 0f, 0f) }
        }
    }

    private fun sub(h: Float) {
        used = 0
        for (d in dice) {
            if (d.held) { val k = 22f; d.v.set(((d.to.x - d.p.x) * k).coerceIn(-40f, 40f), ((d.to.y - d.p.y) * k).coerceIn(-40f, 40f), ((d.to.z - d.p.z) * k).coerceIn(-40f, 40f)); val r = 1 - 1.5f * h; d.w.x *= r; d.w.y *= r; d.w.z *= r }
            else if (!d.locked) { d.v.x += gx * 16f * h; d.v.y += gy * 16f * h; d.v.z -= G * h; val k = 1 - 0.05f * h; d.v.x *= k; d.v.y *= k; val r = 1 - 0.18f * h; d.w.x *= r; d.w.y *= r; d.w.z *= r }
            d.im = if (d.held || d.locked) 0f else 1f; d.ii = if (d.held || d.locked) 0f else 1f / d.shape.inertia; d.touch = false; d.press = 0f
            if (!d.locked) d.pose()
        }
        val margin = 0.03f
        for (d in dice) if (d.im > 0f) { plane(d, 0f, 0f, 1f, 0f, 0.34f, FELT, margin); plane(d, 1f, 0f, 0f, -halfW, 0.5f, RAIL, margin); plane(d, -1f, 0f, 0f, -halfW, 0.5f, RAIL, margin); plane(d, 0f, 1f, 0f, -halfH, 0.5f, RAIL, margin); plane(d, 0f, -1f, 0f, -halfH, 0.5f, RAIL, margin) }
        for (i in dice.indices) for (j in i + 1 until dice.size) { val a = dice[i]; val b = dice[j]; if (a.locked && b.locked || a.im == 0f && b.im == 0f && !(a.locked || b.locked)) continue; pair(a, b, margin) }
        for (i in 0 until used) prep(pool[i])
        repeat(8) { for (i in 0 until used) solve(pool[i], h, true) }
        for (d in dice) if (!d.locked) { d.p.x += d.v.x * h; d.p.y += d.v.y * h; d.p.z += d.v.z * h; d.spin(h) }
        // 推開用的速度不留著，不然會越疊越跳
        repeat(2) { for (i in 0 until used) solve(pool[i], h, false) }
        for (i in 0 until used) { val c = pool[i]; if (c.v0 < -1.1f && c.jn > 0f) { bounce(c); if (c.v0 < -2.2f) { val x = c.b!!.p.x; hits += Clack(-c.v0, c.a != null, (x / halfW).coerceIn(-1f, 1f)) } } }
        for (i in 0 until used) { val c = pool[i]; if (c.jn > 0f) { c.a?.let { it.touch = true; it.press += c.jn }; c.b?.let { it.touch = true; it.press += c.jn } } }
        // 絨布的滾動阻力：壓得越重、停得越快
        for (d in dice) if (d.im > 0f && d.press > 0f) { val l = d.w.len(); if (l > 1e-4f) { val k = (1 - ROLL * d.press * d.ii / l).coerceAtLeast(0f); d.w.x *= k; d.w.y *= k; d.w.z *= k } }
    }

    private fun hit(): Hit { if (used == pool.size) pool += Hit(); val c = pool[used++]; c.jn = 0f; c.j1 = 0f; c.j2 = 0f; return c }

    private fun plane(d: Die, nx: Float, ny: Float, nz: Float, off: Float, e: Float, mu: Float, margin: Float) {
        val near = d.p.x * nx + d.p.y * ny + d.p.z * nz - off; if (near > d.shape.outer + margin) return
        for (i in d.wx.indices) { val s = near + d.wx[i] * nx + d.wy[i] * ny + d.wz[i] * nz; if (s > margin) continue
            val c = hit(); c.a = null; c.b = d; c.nx = nx; c.ny = ny; c.nz = nz; c.bx = d.wx[i]; c.by = d.wy[i]; c.bz = d.wz[i]; c.ax = 0f; c.ay = 0f; c.az = 0f; c.pen = -s; c.e = e; c.mu = mu }
    }

    private var fSep = 0f; private var fIdx = 0
    /** a 的每一面當隔板，b 最靠近的頂點離多遠；找分得最開的那一面 */
    private fun faces(a: Die, b: Die, dx: Float, dy: Float, dz: Float) {
        fSep = -1e9f; val s = a.shape
        for (i in a.nx.indices) { val nx = a.nx[i]; val ny = a.ny[i]; val nz = a.nz[i]; var m = 1e9f; for (k in b.wx.indices) { val v = b.wx[k] * nx + b.wy[k] * ny + b.wz[k] * nz; if (v < m) m = v }; val sep = m + dx * nx + dy * ny + dz * nz - s.off[i]; if (sep > fSep) { fSep = sep; fIdx = i; if (sep > 0.04f) return } }
    }

    private fun pair(a: Die, b: Die, margin: Float) {
        val dx = b.p.x - a.p.x; val dy = b.p.y - a.p.y; val dz = b.p.z - a.p.z; val d2 = dx * dx + dy * dy + dz * dz; val reach = a.shape.outer + b.shape.outer + margin; if (d2 > reach * reach) return
        faces(a, b, dx, dy, dz); val sa = fSep; val ia = fIdx; if (sa > margin) return
        faces(b, a, -dx, -dy, -dz); val sb = fSep; val ib = fIdx; if (sb > margin) return
        // 邊對邊
        var es = -1e9f; var ex = 0f; var ey = 0f; var ez = 0f; var ea = 0; var eb = 0; val ma = a.mat(); val mb = b.mat(); val da = a.shape.dirs; val db = b.shape.dirs
        for (i in da.indices) { val u = da[i]; val ux = ma[0] * u.x + ma[1] * u.y + ma[2] * u.z; val uy = ma[3] * u.x + ma[4] * u.y + ma[5] * u.z; val uz = ma[6] * u.x + ma[7] * u.y + ma[8] * u.z
            for (j in db.indices) { val v = db[j]; val vx = mb[0] * v.x + mb[1] * v.y + mb[2] * v.z; val vy = mb[3] * v.x + mb[4] * v.y + mb[5] * v.z; val vz = mb[6] * v.x + mb[7] * v.y + mb[8] * v.z
                var cx = uy * vz - uz * vy; var cy = uz * vx - ux * vz; var cz = ux * vy - uy * vx; val l2 = cx * cx + cy * cy + cz * cz; if (l2 < 0.0025f) continue
                var l = 1 / sqrt(l2); if (cx * dx + cy * dy + cz * dz < 0) l = -l; cx *= l; cy *= l; cz *= l
                var hi = -1e9f; for (k in a.wx.indices) { val t = a.wx[k] * cx + a.wy[k] * cy + a.wz[k] * cz; if (t > hi) hi = t }; var lo = 1e9f; for (k in b.wx.indices) { val t = b.wx[k] * cx + b.wy[k] * cy + b.wz[k] * cz; if (t < lo) lo = t }
                val sep = lo + dx * cx + dy * cy + dz * cz - hi; if (sep > margin) return; if (sep > es) { es = sep; ex = cx; ey = cy; ez = cz; ea = i; eb = j } } }
        val fs = maxOf(sa, sb)
        if (es > fs + 0.012f) edge(a, b, ex, ey, ez, ea, eb, -es, dx, dy, dz) else if (sa >= sb - 0.002f) clip(a, b, ia, dx, dy, dz, false, margin) else clip(b, a, ib, -dx, -dy, -dz, true, margin)
    }
    private fun wakeUp(a: Die, b: Die, nx: Float, ny: Float, nz: Float) {
        val s = if (a.locked) a else if (b.locked) b else return; val o = if (s === a) b else a; val v = abs((o.v.x - s.v.x) * nx + (o.v.y - s.v.y) * ny + (o.v.z - s.v.z) * nz)
        if (v > 0.55f || o.held && o.v.dot(o.v) > 0.5f) { s.locked = false; s.still = 0f; s.im = 1f; s.ii = 1f / s.shape.inertia }
    }
    private fun edge(a: Die, b: Die, nx: Float, ny: Float, nz: Float, da: Int, db: Int, pen: Float, dx: Float, dy: Float, dz: Float) {
        fun best(d: Die, dir: Int, k: Float): Int { var bi = 0; var bv = -1e9f; val s = d.shape; for (i in s.edgeA.indices) if (s.edgeDir[i] == dir) { val p = s.edgeA[i]; val q = s.edgeB[i]; val v = ((d.wx[p] + d.wx[q]) * nx + (d.wy[p] + d.wy[q]) * ny + (d.wz[p] + d.wz[q]) * nz) * k; if (v > bv) { bv = v; bi = i } }; return bi }
        val i = best(a, da, 1f); val j = best(b, db, -1f); val a0 = a.shape.edgeA[i]; val a1 = a.shape.edgeB[i]; val b0 = b.shape.edgeA[j]; val b1 = b.shape.edgeB[j]
        // 兩條線最接近的地方
        val ux = a.wx[a1] - a.wx[a0]; val uy = a.wy[a1] - a.wy[a0]; val uz = a.wz[a1] - a.wz[a0]; val vx = b.wx[b1] - b.wx[b0]; val vy = b.wy[b1] - b.wy[b0]; val vz = b.wz[b1] - b.wz[b0]; val rx = a.wx[a0] - b.wx[b0] - dx; val ry = a.wy[a0] - b.wy[b0] - dy; val rz = a.wz[a0] - b.wz[b0] - dz
        val aa = ux * ux + uy * uy + uz * uz; val ee = vx * vx + vy * vy + vz * vz; val bb = ux * vx + uy * vy + uz * vz; val cc = ux * rx + uy * ry + uz * rz; val ff = vx * rx + vy * ry + vz * rz; val den = aa * ee - bb * bb; if (abs(den) < 1e-6f) return
        val s = ((bb * ff - cc * ee) / den).coerceIn(0f, 1f); val t = ((bb * s + ff) / ee).coerceIn(0f, 1f)
        wakeUp(a, b, nx, ny, nz); val c = hit(); c.a = a; c.b = b; c.nx = nx; c.ny = ny; c.nz = nz; c.pen = pen; c.e = 0.42f; c.mu = CHIP
        val mx = (a.wx[a0] + ux * s + b.wx[b0] + vx * t + dx) / 2; val my = (a.wy[a0] + uy * s + b.wy[b0] + vy * t + dy) / 2; val mz = (a.wz[a0] + uz * s + b.wz[b0] + vz * t + dz) / 2
        c.ax = mx; c.ay = my; c.az = mz; c.bx = mx - dx; c.by = my - dy; c.bz = mz - dz
    }
    private var poly = FloatArray(96); private var next = FloatArray(96)
    /** 面碰面：把對方那一面切進自己的邊界裡，剩下的角就是接觸點 */
    private fun clip(r: Die, o: Die, fi: Int, dx: Float, dy: Float, dz: Float, swap: Boolean, margin: Float) {
        val nx = r.nx[fi]; val ny = r.ny[fi]; val nz = r.nz[fi]; var inc = 0; var low = 9f; for (i in o.nx.indices) { val d = o.nx[i] * nx + o.ny[i] * ny + o.nz[i] * nz; if (d < low) { low = d; inc = i } }
        val f = o.shape.faces[inc]; var n = f.size; for (k in 0 until n) { poly[k * 3] = o.wx[f[k]] + dx; poly[k * 3 + 1] = o.wy[f[k]] + dy; poly[k * 3 + 2] = o.wz[f[k]] + dz }
        val g = r.shape.faces[fi]
        for (k in g.indices) { val p = g[k]; val q = g[(k + 1) % g.size]; val ex = r.wx[q] - r.wx[p]; val ey = r.wy[q] - r.wy[p]; val ez = r.wz[q] - r.wz[p]; var sx = ey * nz - ez * ny; var sy = ez * nx - ex * nz; var sz = ex * ny - ey * nx; if (sx * r.wx[p] + sy * r.wy[p] + sz * r.wz[p] < (sx * nx + sy * ny + sz * nz) * r.shape.off[fi]) { sx = -sx; sy = -sy; sz = -sz }
            val c0 = sx * r.wx[p] + sy * r.wy[p] + sz * r.wz[p]; var m = 0
            for (i in 0 until n) { val j = (i + 1) % n; val ax = poly[i * 3]; val ay = poly[i * 3 + 1]; val az = poly[i * 3 + 2]; val bx = poly[j * 3]; val by = poly[j * 3 + 1]; val bz = poly[j * 3 + 2]; val u = sx * ax + sy * ay + sz * az - c0; val v = sx * bx + sy * by + sz * bz - c0
                if (u <= 0f) { next[m * 3] = ax; next[m * 3 + 1] = ay; next[m * 3 + 2] = az; m++ }; if (u < 0f && v > 0f || u > 0f && v < 0f) { val t = u / (u - v); next[m * 3] = ax + (bx - ax) * t; next[m * 3 + 1] = ay + (by - ay) * t; next[m * 3 + 2] = az + (bz - az) * t; m++ } }
            val tmp = poly; poly = next; next = tmp; n = m; if (n == 0) return }
        var woke = false
        for (i in 0 until n) { val x = poly[i * 3]; val y = poly[i * 3 + 1]; val z = poly[i * 3 + 2]; val s = x * nx + y * ny + z * nz - r.shape.off[fi]; if (s > margin) continue
            if (!woke) { woke = true; wakeUp(r, o, nx, ny, nz) }
            val c = hit(); c.pen = -s; c.e = 0.42f; c.mu = CHIP; val hx = x - nx * s / 2; val hy = y - ny * s / 2; val hz = z - nz * s / 2
            if (!swap) { c.a = r; c.b = o; c.nx = nx; c.ny = ny; c.nz = nz; c.ax = hx; c.ay = hy; c.az = hz; c.bx = hx - dx; c.by = hy - dy; c.bz = hz - dz } else { c.a = o; c.b = r; c.nx = -nx; c.ny = -ny; c.nz = -nz; c.bx = hx; c.by = hy; c.bz = hz; c.ax = hx - dx; c.ay = hy - dy; c.az = hz - dz } }
    }

    private fun mass(c: Hit, x: Float, y: Float, z: Float): Float {
        var k = 0f; c.a?.let { val p = c.ay * z - c.az * y; val q = c.az * x - c.ax * z; val r = c.ax * y - c.ay * x; k += it.im + (p * p + q * q + r * r) * it.ii }; c.b?.let { val p = c.by * z - c.bz * y; val q = c.bz * x - c.bx * z; val r = c.bx * y - c.by * x; k += it.im + (p * p + q * q + r * r) * it.ii }; return if (k > 0f) 1 / k else 0f
    }
    private fun rel(c: Hit, x: Float, y: Float, z: Float): Float {
        val b = c.b!!; var r = (b.v.x + b.w.y * c.bz - b.w.z * c.by) * x + (b.v.y + b.w.z * c.bx - b.w.x * c.bz) * y + (b.v.z + b.w.x * c.by - b.w.y * c.bx) * z
        val a = c.a; if (a != null) r -= (a.v.x + a.w.y * c.az - a.w.z * c.ay) * x + (a.v.y + a.w.z * c.ax - a.w.x * c.az) * y + (a.v.z + a.w.x * c.ay - a.w.y * c.ax) * z; return r
    }
    private fun push(c: Hit, x: Float, y: Float, z: Float) {
        val b = c.b!!; if (b.im > 0f) { b.v.x += x; b.v.y += y; b.v.z += z; b.w.x += (c.by * z - c.bz * y) * b.ii; b.w.y += (c.bz * x - c.bx * z) * b.ii; b.w.z += (c.bx * y - c.by * x) * b.ii }
        val a = c.a; if (a != null && a.im > 0f) { a.v.x -= x; a.v.y -= y; a.v.z -= z; a.w.x -= (c.ay * z - c.az * y) * a.ii; a.w.y -= (c.az * x - c.ax * z) * a.ii; a.w.z -= (c.ax * y - c.ay * x) * a.ii }
    }
    private fun prep(c: Hit) {
        if (abs(c.nz) < 0.8f) { val l = 1 / sqrt(c.nx * c.nx + c.ny * c.ny); c.tx = -c.ny * l; c.ty = c.nx * l; c.tz = 0f } else { val l = 1 / sqrt(c.ny * c.ny + c.nz * c.nz); c.tx = 0f; c.ty = -c.nz * l; c.tz = c.ny * l }
        c.ux = c.ny * c.tz - c.nz * c.ty; c.uy = c.nz * c.tx - c.nx * c.tz; c.uz = c.nx * c.ty - c.ny * c.tx
        c.mn = mass(c, c.nx, c.ny, c.nz); c.m1 = mass(c, c.tx, c.ty, c.tz); c.m2 = mass(c, c.ux, c.uy, c.uz); c.v0 = rel(c, c.nx, c.ny, c.nz)
    }
    private fun solve(c: Hit, h: Float, bias: Boolean) {
        // 兩個方向的摩擦合起來不超過壓力乘上摩擦係數
        val g1 = -rel(c, c.tx, c.ty, c.tz) * c.m1; val g2 = -rel(c, c.ux, c.uy, c.uz) * c.m2; var n1 = c.j1 + g1; var n2 = c.j2 + g2; val lim = c.mu * c.jn; val l = sqrt(n1 * n1 + n2 * n2); if (l > lim) { val k = if (l > 0f) lim / l else 0f; n1 *= k; n2 *= k }
        val d1 = n1 - c.j1; val d2 = n2 - c.j2; c.j1 = n1; c.j2 = n2; if (d1 != 0f || d2 != 0f) push(c, c.tx * d1 + c.ux * d2, c.ty * d1 + c.uy * d2, c.tz * d1 + c.uz * d2)
        val want = if (c.pen < 0f) c.pen / h else if (bias) minOf(0.18f / h * maxOf(c.pen - SLOP, 0f), 4f) else 0f
        val n = maxOf(0f, c.jn - (rel(c, c.nx, c.ny, c.nz) - want) * c.mn); val d = n - c.jn; c.jn = n; if (d != 0f) push(c, c.nx * d, c.ny * d, c.nz * d)
    }
    private fun bounce(c: Hit) { val n = maxOf(0f, c.jn - (rel(c, c.nx, c.ny, c.nz) + c.e * c.v0) * c.mn); val d = n - c.jn; c.jn = n; if (d != 0f) push(c, c.nx * d, c.ny * d, c.nz * d) }
}
