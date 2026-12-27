package app.everley.lifaos

import app.everley.lifaos.data.content.HerTalk
import app.everley.lifaos.data.content.HerTalk.Line
import app.everley.lifaos.data.content.HerTalk.Mem
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlin.random.Random

/** 霖蘅聽不聽得懂：整段對話、否定、記得、兔子急症。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TalkTest {
    private val d = LocalDate.of(2026, 12, 27)
    private fun w(past: List<Line> = emptyList(), mems: List<Mem> = emptyList(), facts: Map<String, Map<String, String>> = emptyMap(), tp: String = "", word: String = "", ago: Long = 9999) = HerTalk.World(past, mems, facts, tp, word, ago, emptySet(), past.filter { !it.mine }.map { it.text }, d, 21)
    private fun ask(t: String, w: World0 = w(), n: Int = 1) = HerTalk.reply(t, w, Random(n)).also { println("「$t」→ [${it.kind}] ${it.lines.joinToString(" / ")}${if (it.route.isNotBlank()) "  〔${it.label}〕" else ""}") }

    @Test fun hears() {
        println("句子共 ${HerTalk.count}"); assertTrue(HerTalk.count > 1150)
        fun k(t: String) = ask(t).kind
        val bad = ArrayList<String>(); fun eq(a: String, b: String) { if (a != b) bad += "$a≠$b" }
        eq("tired", k("我不難過，只是有點累")); k("我沒有難過啦"); eq("rabbit", k("Momo 今天一直黏著我")); eq("vet", k("兔子今天都沒吃東西")); eq("vet", k("Lingo 一直喘")); k("今天線稿終於畫完了"); eq("stuckart", k("我畫不出來"))
        eq("sold", k("剛剛那隻賣出去了，有人收編！")); eq("launch", k("明天三點要開標好緊張").let { if (it == "anxious") "launch" else it }); eq("exam", k("期中考快到了，書都沒念")); eq("selfblame", k("我好爛，什麼都做不好")); eq("brother", k("我弟弟今天加班到很晚")); eq("dream", k("昨天夢到在海邊飛")); eq("game", k("斯普拉遁打到上分了"))
        eq("script", k("你是真的還是AI？")); eq("clarify", k("那個量子糾纏的東西")); eq("high", k("我今天精神超好，停不下來，不用睡")); eq("dropout", k("我國中畢業而已，學歷很低")); eq("move", k("好想搬家")); eq("tired", k("今天上班好累"))
        listOf("今天吃了拉麵", "我想喝酒", "有人掉粉好難過", "睡不著", "今天天氣好好", "客人又要改圖，煩死", "我想你", "哈哈哈哈", "謝謝你", "你喜歡什麼顏色", "房間又漏水了", "剛下課", "我不想出門", "我不餓", "好無聊", "明年想去日本", "這週都沒有人出價", "我最近在看迷宮飯", "同學都比我厲害", "會計好難", "今天有點冷", "我愛你", "I'm so tired today", "someone bought my design!", "隨便", "測試", "我覺得自己好沒用", "弟弟買了炸雞回來", "藥忘記吃了", "想剪頭髮", "我最近想學做陶藝", "我喜歡薄荷巧克力", "我討厭香菜", "剛剛吃飽了", "今天好熱", "我想去看醫生", "作文寫不出來", "我又買了週邊", "Kuma 一直叫", "他罵我", "今天賣掉兩隻！好開心", "我在圖書館", "生日快到了", "月亮好圓").forEach { ask(it) }; println("不對的：$bad"); assertTrue("$bad", bad.isEmpty())
    }
    @Test fun follows() {
        val p = listOf(Line(true, "我想搬家，這裡一直漏水", 7 * 1440L), Line(false, "窗戶想朝哪一邊？", 7 * 1440L - 1), Line(true, "今天那隻狐狸的委託又被退稿", 6), Line(false, "哪一天要交？", 5))
        fun eq(a: String, b: String) = assertEquals(a, b)
        eq("recall", ask("你還記得我上禮拜說想搬家嗎", w(p)).kind); assertTrue("搬家" in ask("你還記得我上禮拜說想搬家嗎", w(p)).lines[0]); eq("recall_miss", ask("你記得我說的那台腳踏車嗎", w(p)).kind)
        ask("明天", w(p, tp = "commission", word = "委託", ago = 5)); ask("不知道", w(p, tp = "commission", word = "委託", ago = 5)); ask("對啊", w(p, tp = "commission", word = "委託", ago = 5)); ask("那件事我還在想", w(p, tp = "commission", word = "委託", ago = 5)); ask("他說尾巴太短了", w(p, tp = "commission", word = "委託", ago = 5))
        ask("我今天做了什麼", w(facts = mapOf("day" to mapOf("x" to "上了 2 節課、工作了 4 小時")))); ask("上課好累喔", w(facts = mapOf("class" to mapOf("know_class" to "兩節課")))); (1..4).forEach { ask("剛下課", w(facts = mapOf("class" to mapOf("know_class" to "兩節課"))), it) }
        fun n(t: String) = HerTalk.notes(t)?.let { "${it.type}:${it.title}${if (it.tender) "（要問）" else ""}" }
        listOf("我最近想學做陶藝", "我最喜歡薄荷巧克力", "我討厭香菜", "明天要去看牙醫", "我想睡覺", "我想問你", "我怕我爸", "下週要去美術館看展").forEach { println("記：「$it」→ ${n(it)}") }
        assertNull(n("我想睡覺")); assertEquals("like:薄荷巧克力", n("我最喜歡薄荷巧克力")); assertTrue(n("我怕我爸")?.endsWith("（要問）") != false)
    }
}
private typealias World0 = HerTalk.World
