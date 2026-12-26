import app.everley.lifaos.data.content.*
import java.io.File
fun main() {
    val a = "app/src/main/assets/"; val p = EnglishPack.parse(File(a + "english.txt").readText() + "\n" + File(a + "english2.txt").readText())
    println("字 ${p.words.size} 短文 ${p.reads.size} 聽寫 ${p.hear.size} 口說 ${p.talk.size} 寫作 ${p.write.size} 文法 ${p.rules.size} 對話 ${p.scenes.size}")
    require(p.words.map { it.word }.toSet().size == p.words.size); require(p.reads.map { it.title }.toSet().size == p.reads.size)
    p.reads.forEach { r -> require(r.quiz.size == 3) { r.title }; require(r.words in 90..220) { "${r.title} ${r.words}" } }; p.rules.forEach { require(it.quiz.size == 3) { it.title } }; p.scenes.forEach { require(it.turns.size >= 3 && it.turns.all { t -> t.picks.size == 3 }) { it.title } }
    println("三題答案位置 " + (p.reads.flatMap { it.quiz } + p.rules.flatMap { it.quiz }).groupingBy { it.right }.eachCount())
    println("挖不了空的 " + p.words.filter { EnglishPack.hole(it.line, it.word) == null }.map { it.word })
    val learn = p.words.shuffled(kotlin.random.Random(3)).take(40).map { it.word }.toSet()
    listOf(3, 10, 25).forEach { z -> (0L..3L).forEach { d -> val l = EnglishRoute.plan(20000 + d, z, p, learn, emptySet()); require(l.size == 3); println("$z 分 " + l.joinToString("｜") { "${it.kind}:${it.title}（${it.sub.take(40)}）" }) } }
    val t = EnglishRoute.test(24324, p); require(t.size == 25); t.forEach { require(it.picks.toSet().size == it.picks.size && it.right in it.picks.indices) { it.ask + it.picks } }; t.filter { it.say.isNotBlank() }.take(2).forEach { println(it.picks) }
    val bad = "Yesterday i went to a old shop. she have many furnitures and I am agree with the the price. Although it was cold, but we didn't went home. I look forward to see you in Monday. My cat hurt its paw. It's an useful thing, an hour of rest, a university"
    EnglishRoute.check(bad).forEach { println("  ${it.found} → ${it.better}（${it.why}）") }
    val clean = p.reads.flatMap { r -> EnglishRoute.check(r.text).map { r.title to it } } + p.hear.flatMap { s -> EnglishRoute.check(s).map { s to it } } + p.words.flatMap { s -> EnglishRoute.check(s.line).map { x -> s.line to x } }
    println("好句子誤報 ${clean.size}"); clean.take(25).forEach { println("  ${it.second.found}｜${it.second.why}｜${it.first.take(50)}") }
}
