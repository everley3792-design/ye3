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
    var still = 0f; var locked = false; var held = false; var age = 0f
    private val m = FloatArray(9)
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
    /** 哪一面朝上：四面骰看壓在下面的那一面 */
    fun topFace(): Int { val m = mat(); var best = 0; var bz = -9f; for (i in shape.normals.indices) { val n = shape.normals[i]; val z = (m[6] * n.x + m[7] * n.y + m[8] * n.z) * (if (shape.sides == 4) -1 else 1); if (z > bz) { bz = z; best = i } }; return best }
    fun flat(): Float { val n = shape.normals[topFace()]; val m = mat(); return abs(m[6] * n.x + m[7] * n.y + m[8] * n.z) }
    /** 點數；百分骰的十位數是 0～90 */
    val value: Int get() = shape.values[topFace()].let { if (shape.sides == 10) (if (tens) it * 10 else it) else it }
}

/** 骰子撞到東西：多大力、在哪裡、是撞桌子還是互撞 */
class Clack(val power: Float, val dice: Boolean)

/**
 * 有邊的骰盤。z 往上，桌面是 z = 0，單位大約是骰子的半徑。
 * 每顆骰子用自己真正的頂點去碰桌面和盤邊，所以會用角站一下、翻過去、滾幾圈才停；停下來朝上的那一面就是結果，沒有偷偷決定好的數字。
 */
class DiceTray(var halfW: Float, var halfH: Float, seed: Long = System.nanoTime()) {
    val dice = ArrayList<Die>()
    val hits = ArrayList<Clack>()
    private val rnd = Random(seed)
    var gx = 0f; var gy = 0f
    private val inv = 1f / 0.42f

    fun add(sides: Int, tens: Boolean = false, tone: Int = 0): Die = Die(DieShape.of(sides), tens, tone).also { dice += it }

    /** 丟出去：從一邊往另一邊，帶著隨機的轉；dx、dy 是手指甩的方向（沒有就隨便挑） */
    fun throwAll(list: List<Die> = dice, dx: Float = 0f, dy: Float = 0f, power: Float = 1f) {
        val a = if (abs(dx) + abs(dy) < 0.01f) rnd.nextFloat() * 2 * PI.toFloat() else kotlin.math.atan2(dy, dx)
        val ux = cos(a); val uy = sin(a); val n = list.size
        list.forEachIndexed { i, d ->
            val k = i - (n - 1) / 2f
            d.p.set((-ux * halfW * 0.45f - uy * k * 1.3f).coerceIn(-halfW + 1.2f, halfW - 1.2f), (-uy * halfH * 0.45f + ux * k * 1.3f).coerceIn(-halfH + 1.2f, halfH - 1.2f), 2.2f + (i % 3) * 1.7f + rnd.nextFloat())
            val s = (7f + rnd.nextFloat() * 6f) * power
            d.v.set(ux * s + rnd.nextFloat() * 3 - 1.5f, uy * s + rnd.nextFloat() * 3 - 1.5f, 1f + rnd.nextFloat() * 3f)
            d.w.set(-uy * s * 1.3f + rnd.nextFloat() * 16 - 8, ux * s * 1.3f + rnd.nextFloat() * 16 - 8, rnd.nextFloat() * 14 - 7)
            // 起手的方向完全隨機，每一面的機會才會一樣
            val q = FloatArray(4) { val u = rnd.nextFloat().coerceAtLeast(1e-6f); sqrt(-2 * kotlin.math.ln(u)) * cos(2 * PI.toFloat() * rnd.nextFloat()) }; val l = 1 / sqrt(q.sumOf { (it * it).toDouble() }).toFloat()
            d.qw = q[0] * l; d.qx = q[1] * l; d.qy = q[2] * l; d.qz = q[3] * l
            d.still = 0f; d.locked = false; d.held = false; d.age = 0f
        }
    }

    val rest: Boolean get() = dice.all { it.locked || it.held }

    fun step(dt: Float) {
        val n = 4; val h = dt / n
        repeat(n) { sub(h) }
        // 站在角上或靠著別人停住的，輕輕推一下
        for (d in dice) if (!d.locked && !d.held) {
            d.age += dt
            val e = d.v.dot(d.v) + d.w.dot(d.w) * 0.4f
            if (e < 0.06f) d.still += dt else d.still = 0f
            if (d.still > 0.22f) { if (d.flat() > 0.985f) lock(d) else { d.w.x += rnd.nextFloat() * 5 - 2.5f; d.w.y += rnd.nextFloat() * 5 - 2.5f; d.v.z += 1.6f; d.still = 0f } }
            if (d.age > 9f) lock(d)
        }
    }
    /** 停了：把那一面轉到完全水平 */
    private fun lock(d: Die) {
        val i = d.topFace(); var n = d.turn(d.shape.normals[i]); if (d.shape.sides == 4) n = n * -1f
        val a = V3(n.y, -n.x, 0f); val l = a.len()
        if (l > 1e-4f) { val t = kotlin.math.atan2(l, n.z) / 2; val k = sin(t) / l; val c = cos(t); val x = a.x * k; val y = a.y * k; val w = c * d.qw - x * d.qx - y * d.qy; val b = c * d.qx + x * d.qw + y * d.qz; val e = c * d.qy + y * d.qw - x * d.qz; val z = c * d.qz + x * d.qy - y * d.qx; d.qw = w; d.qx = b; d.qy = e; d.qz = z }
        d.locked = true; d.v.set(0f, 0f, 0f); d.w.set(0f, 0f, 0f)
        if (d.p.z < d.shape.inner * 1.25f) d.p.z = d.shape.inner
    }

    private fun sub(h: Float) {
        for (d in dice) {
            if (d.locked || d.held) continue
            d.v.x += gx * 14f * h; d.v.y += gy * 14f * h; d.v.z -= 26f * h
            d.p.x += d.v.x * h; d.p.y += d.v.y * h; d.p.z += d.v.z * h; d.spin(h)
            val m = d.mat()
            plane(d, m, 0f, 0f, 1f, 0f, 0.36f, 0.42f)
            plane(d, m, 1f, 0f, 0f, -halfW, 0.45f, 0.16f); plane(d, m, -1f, 0f, 0f, -halfW, 0.45f, 0.16f); plane(d, m, 0f, 1f, 0f, -halfH, 0.45f, 0.16f); plane(d, m, 0f, -1f, 0f, -halfH, 0.45f, 0.16f)
            val k = 1 - 0.25f * h; d.v.x *= k; d.v.y *= k; val r = 1 - 0.6f * h; d.w.x *= r; d.w.y *= r; d.w.z *= r
        }
        for (i in dice.indices) for (j in i + 1 until dice.size) pair(dice[i], dice[j])
    }

    /** 頂點碰到平面：找最深的幾個點，各給一次衝量（含摩擦），再把穿進去的推出來 */
    private fun plane(d: Die, m: FloatArray, nx: Float, ny: Float, nz: Float, off: Float, bounce: Float, mu: Float) {
        var deep = 0f
        val near = d.p.x * nx + d.p.y * ny + d.p.z * nz - off
        if (near > 1.3f) return
        for (a in d.shape.verts) {
            val rx = m[0] * a.x + m[1] * a.y + m[2] * a.z; val ry = m[3] * a.x + m[4] * a.y + m[5] * a.z; val rz = m[6] * a.x + m[7] * a.y + m[8] * a.z
            val pen = -(near + rx * nx + ry * ny + rz * nz); if (pen <= 0f) continue
            if (pen > deep) deep = pen
            val ux = d.v.x + d.w.y * rz - d.w.z * ry; val uy = d.v.y + d.w.z * rx - d.w.x * rz; val uz = d.v.z + d.w.x * ry - d.w.y * rx
            val vn = ux * nx + uy * ny + uz * nz; if (vn >= 0f) continue
            val cx = ry * nz - rz * ny; val cy = rz * nx - rx * nz; val cz = rx * ny - ry * nx
            val e = if (vn < -1.6f) bounce else 0f
            val jn = -(1 + e) * vn / (1 + (cx * cx + cy * cy + cz * cz) * inv)
            if (-vn > 2.4f) hits += Clack(-vn, false)
            push(d, nx * jn, ny * jn, nz * jn, rx, ry, rz)
            // 摩擦
            var tx = ux - vn * nx; var ty = uy - vn * ny; var tz = uz - vn * nz; val tl = sqrt(tx * tx + ty * ty + tz * tz); if (tl < 1e-4f) continue
            tx /= tl; ty /= tl; tz /= tl
            val kx = ry * tz - rz * ty; val ky = rz * tx - rx * tz; val kz = rx * ty - ry * tx
            val jt = minOf(tl / (1 + (kx * kx + ky * ky + kz * kz) * inv), mu * jn)
            push(d, -tx * jt, -ty * jt, -tz * jt, rx, ry, rz)
        }
        if (deep > 0f) { val o = deep * 0.8f; d.p.x += nx * o; d.p.y += ny * o; d.p.z += nz * o }
    }
    private fun push(d: Die, jx: Float, jy: Float, jz: Float, rx: Float, ry: Float, rz: Float) {
        d.v.x += jx; d.v.y += jy; d.v.z += jz
        d.w.x += (ry * jz - rz * jy) * inv; d.w.y += (rz * jx - rx * jz) * inv; d.w.z += (rx * jy - ry * jx) * inv
    }

    /** 骰子互撞：用沿著連線方向的真正厚度，角碰角會早一點碰到 */
    private fun pair(a: Die, b: Die) {
        if (a.held || b.held) return
        val dx = b.p.x - a.p.x; val dy = b.p.y - a.p.y; val dz = b.p.z - a.p.z; val d2 = dx * dx + dy * dy + dz * dz
        if (d2 > 6f || d2 < 1e-6f) return
        val l = sqrt(d2); val n = V3(dx / l, dy / l, dz / l)
        val ra = reach(a, n); val rb = reach(b, n * -1f); val pen = ra + rb - l; if (pen <= 0f) return
        val r1 = n * ra; val r2 = n * -rb
        val va = V3(a.v.x + a.w.y * r1.z - a.w.z * r1.y, a.v.y + a.w.z * r1.x - a.w.x * r1.z, a.v.z + a.w.x * r1.y - a.w.y * r1.x); val vb = V3(b.v.x + b.w.y * r2.z - b.w.z * r2.y, b.v.y + b.w.z * r2.x - b.w.x * r2.z, b.v.z + b.w.x * r2.y - b.w.y * r2.x)
        val u = vb - va; val vn = u.dot(n)
        val wake = vn < -1.2f || pen > 0.06f
        if (wake) { if (a.locked) { a.locked = false; a.still = 0f }; if (b.locked) { b.locked = false; b.still = 0f } }
        val ma = if (a.locked) 0f else 1f; val mb = if (b.locked) 0f else 1f; if (ma + mb == 0f) return
        if (vn < 0) {
            val j = -(1 + 0.4f) * vn / (ma + mb); if (-vn > 2f) hits += Clack(-vn, true)
            if (ma > 0) push(a, -n.x * j, -n.y * j, -n.z * j, r1.x, r1.y, r1.z); if (mb > 0) push(b, n.x * j, n.y * j, n.z * j, r2.x, r2.y, r2.z)
            val t = u - n * vn; val tl = t.len(); if (tl > 0.05f) { val f = minOf(tl * 0.2f, 0.25f * j) / tl; if (ma > 0) push(a, t.x * f, t.y * f, t.z * f, r1.x, r1.y, r1.z); if (mb > 0) push(b, -t.x * f, -t.y * f, -t.z * f, r2.x, r2.y, r2.z) }
        }
        val o = pen * 0.6f / (ma + mb); a.p.x -= n.x * o * ma; a.p.y -= n.y * o * ma; a.p.z -= n.z * o * ma; b.p.x += n.x * o * mb; b.p.y += n.y * o * mb; b.p.z += n.z * o * mb
    }
    /** 從中心往某個方向，走多遠會碰到自己的面 */
    private fun reach(d: Die, dir: V3): Float { val m = d.mat(); val x = m[0] * dir.x + m[3] * dir.y + m[6] * dir.z; val y = m[1] * dir.x + m[4] * dir.y + m[7] * dir.z; val z = m[2] * dir.x + m[5] * dir.y + m[8] * dir.z; var best = 9f; for (n in d.shape.normals) { val c = n.x * x + n.y * y + n.z * z; if (c > 1e-3f) { val r = d.shape.inner / c; if (r < best) best = r } }; return best }
}
