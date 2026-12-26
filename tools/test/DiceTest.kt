import app.everley.lifaos.physics.*
import kotlin.math.*
fun deepest(t: DiceTray): Float { var m = 0f; for (d in t.dice) { val mm = d.mat(); for (v in d.shape.verts) { val w = d.turn(v, mm); m = max(m, -(d.p.z + w.z)); m = max(m, abs(d.p.x + w.x) - t.halfW); m = max(m, abs(d.p.y + w.y) - t.halfH) } }; return m }
/** 用 GJK 的簡化：沿著面法線的最大分離，全部小於 0 才是真的重疊 */
fun overlap(a: Die, b: Die): Float { var best = -9f; for ((p, q) in listOf(a to b, b to a)) { val m = p.mat().copyOf(); val mq = q.mat().copyOf(); for (i in p.shape.normals.indices) { val n = p.turn(p.shape.normals[i], m); val lo = q.shape.verts.minOf { val w = q.turn(it, mq); (w + q.p - p.p).dot(n) }; best = max(best, lo - p.shape.centers[i].dot(p.shape.normals[i])) } }; return -best }
fun main(a: Array<String>) {
  for (n in listOf(4,6,8,10,12,20)) { val s = DieShape.of(n); println("d$n verts ${s.verts.size} faces ${s.faces.size} edges ${s.edgeA0()} inertia ${"%.3f".format(s.inertia)}") }
  val rolls = a.getOrNull(0)?.toInt() ?: 200
  for (n in listOf(4, 6, 8, 10, 12, 20)) {
    val cnt = IntArray(n); var slow = 0; var cock = 0; var time = 0.0; var worst = 0f; var float = 0; var pen = 0f; var maxT = 0f; val per = 5
    val t = DiceTray(5f, 6f, 7L + n); repeat(per) { t.add(n) }
    repeat(rolls / per) { t.throwAll(); var s = 0; while (!t.rest && s < 1800) { t.step(1 / 60f); s++; if (s % 7 == 0) worst = max(worst, deepest(t)) }; t.hits.clear(); time += s / 60.0; maxT = max(maxT, s / 60f); if (s >= 1800) slow++
      for (d in t.dice) { if (d.cocked) cock++ else cnt[d.topFace()]++
        val mm = d.mat(); val low = d.shape.verts.minOf { d.p.z + d.turn(it, mm).z }; if (low > 0.03f && t.dice.none { o -> o !== d && overlap(o, d) > -0.05f }) float++ }
      for (i in t.dice.indices) for (j in i + 1 until per) pen = max(pen, overlap(t.dice[i], t.dice[j])) }
    val tot = cnt.sum(); val e = tot / n.toDouble(); val chi = cnt.sumOf { (it - e) * (it - e) / e }
    println("d$n 平均 ${"%.2f".format(time / (rolls / per))}s 最久 ${"%.1f".format(maxT)}s 沒停 $slow 歪 $cock 浮 $float 穿盤 ${"%.3f".format(worst)} 互穿 ${"%.3f".format(pen)} 卡方 ${"%.1f".format(chi)}/df${n - 1} ${if (n < 13) cnt.toList() else ""}")
  }
}
fun DieShape.edgeA0() = (verts.size + faces.size - 2)
