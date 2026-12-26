import app.everley.lifaos.data.content.*
import java.io.File
import java.time.LocalDate
fun main() {
    val a = "app/src/main/assets/"; val talk = TeaMore.talks(File(a + "tea_talk.txt").readText()); val arcs = TeaMore.arcs(File(a + "tea_arcs.txt").readText()); val m = TeaMore.pack(File(a + "tea_more.txt").readText())
    println("題 ${talk.count { '.' !in it.id }}＋第二層 ${talk.count { '.' in it.id }}；故事 ${arcs.size}；貼文 ${m.posts.size} 限動 ${m.stories.size} 口氣 ${m.tone.mapValues { it.value.size }} 對話 ${m.duet.size} 通話 ${m.calls.map { it.name to it.lines.size }} 待著 ${m.sit.mapValues { it.value.size }}")
    talk.forEach { require(it.a.size in 2..4) { it.q }; it.a.forEach { o -> require(o.size == 3 && o[0].isNotBlank() && o[1].isNotBlank()) { it.q } } }
    talk.filter { '.' in it.id }.forEach { c -> val up = talk.first { it.id == c.id.substringBefore('.') }; require(c.id.substringAfter('.').toInt() < up.a.size) }
    println(talk.filter { '.' in it.id }.take(3).map { c -> talk.first { it.id == c.id.substringBefore('.') }.a[c.id.substringAfter('.').toInt()][0] + " → " + c.q })
    require(talk.map { TeaMore.cond(it.q).second }.toSet().size == talk.size); m.calls.forEach { c -> require(c.lines.any { it.q == 1 } || c.id == "nothing"); c.lines.filter { it.q == 1 }.forEach { require(it.r.isNotEmpty()) { it.t } } }
    val d0 = LocalDate.of(2026, 12, 21); val seen = HashMap<String, Int>(); var beats = 0
    for (i in 0 until 730) { val d = d0.plusDays(i.toLong()); TeaMore.arcOn(d, arcs)?.let { (x, n) -> require(n in 0 until x.days); if (n == 0) { seen.merge(x.id, 1, Int::plus); if (x.seasons.isNotEmpty()) require(TeaMore.season(d) in x.seasons) } }; val b = TeaMore.arcBeats(d, arcs); beats += b.size; b.forEach { require(it.min in 1..1439) } }
    println("兩年內演過 ${seen.size}/${arcs.size} 個，次數 ${seen.values.sorted()}，動靜 $beats")
    arcs.forEach { x -> x.beats.forEach { b -> require("{" !in TeaMore.ending(b.t, "")); require("{" !in TeaMore.ending(b.t, "結局。")) } }
    println("OK")
}
