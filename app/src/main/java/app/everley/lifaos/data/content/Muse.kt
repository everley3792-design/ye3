// File: app/src/main/java/app/everley/lifaos/data/content/Muse.kt
package app.everley.lifaos.data.content

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/** 要對你說的一句話。[why] 是為什麼會說這句，[topic] 是它的類別（可以說「這類少一點」）。 */
class Word1(val id: String, val topic: String, val text: String, val why: String, val route: String = "", val weight: Double = 1.0, val icon: String = "memo", val sub: String = "", val from: String = "")

/** 記得最近說過什麼：同一句隔三週、同一類隔兩天。 */
class Said(private val log: Map<String, LocalDate>, val mute: Set<String>) {
    fun ok(w: Word1, today: LocalDate, gap: Long = 21, topicGap: Long = 0): Boolean = w.topic !in mute && (log[w.id]?.let { ChronoUnit.DAYS.between(it, today) >= gap } ?: true) && (topicGap == 0L || log["#" + w.topic]?.let { ChronoUnit.DAYS.between(it, today) >= topicGap } ?: true)
    fun plus(w: Word1, today: LocalDate): Said = Said((log + (w.id to today) + ("#" + w.topic to today)).filterValues { ChronoUnit.DAYS.between(it, today) < 60 }, mute)
    fun mute(topic: String, on: Boolean) = Said(log, if (on) mute + topic else mute - topic)
    fun save(): Pair<String, String> = log.entries.joinToString("\n") { "${it.key}\t${it.value}" } to mute.joinToString("\n")
    companion object { fun load(log: String, mute: String) = Said(log.lines().mapNotNull { l -> val a = l.split('\t'); if (a.size == 2) runCatching { a[0] to LocalDate.parse(a[1]) }.getOrNull() else null }.toMap(), mute.lines().filter { it.isNotBlank() }.toSet()) }
}

/**
 * 分派器：誰來說、說什麼，都從你最近真的做過的事挑。
 * 話都是先寫好的，{t} 換成那件事、{d} 換成哪一天；挑不到就回原本的句子，不硬湊。
 */
object Muse {
    /** 每個寄信的人各自關心什麼 */
    private val CARES = mapOf(
        "future" to listOf(DeedKind.ART, DeedKind.JOB, DeedKind.MAGIC, DeedKind.MOOD, DeedKind.WORD), "lumi" to listOf(DeedKind.SLEEP, DeedKind.CARE, DeedKind.GARDEN, DeedKind.HOME, DeedKind.TAROT, DeedKind.SPELL),
        "kuri" to listOf(DeedKind.READ, DeedKind.OC, DeedKind.WORD, DeedKind.TRPG, DeedKind.NOTE, DeedKind.FOCUS), "pets" to listOf(DeedKind.PET, DeedKind.OUT, DeedKind.HOME), "her" to listOf(DeedKind.READ, DeedKind.TAROT, DeedKind.SPELL, DeedKind.WORD, DeedKind.TRPG, DeedKind.OC, DeedKind.ART, DeedKind.SLEEP, DeedKind.MOOD, DeedKind.CARE),
    )
    private val MAIL: Map<String, Map<DeedKind, List<String>>> = mapOf(
        "future" to mapOf(
            DeedKind.ART to listOf("{d}你{t}。那張圖我現在還留著，掛在書桌的左邊。你那時候覺得手歪了，其實那是最像你的地方。", "我記得{d}。你{t}，然後把檔案關掉，假裝沒什麼。可是有人因為那張圖，把你的名字記住了。", "{d}你{t}。我翻到草稿了，邊邊有一個小小的星星。你畫那顆星星的時候在想什麼？我忘了，你幫我記著。"),
            DeedKind.JOB to listOf("{t}。我到現在還留著那封謝謝你的信。你那時候不敢報太高，後來就敢了，慢慢來的。", "{d}，{t}。那筆錢後來變成冷氣的一小格。很涼，謝謝你。", "你{d}又往前走了一格：{t}。我這裡的客人名單，第一頁都是你那時候寫下的。"),
            DeedKind.MAGIC to listOf("{d}你{t}。先告訴你，這一格是真的。我就住在裡面。", "你寫的那些句子，我這裡有一整本。{d}那一頁角角有折起來，是我折的。"),
            DeedKind.MOOD to listOf("我記得這幾天。天氣不好，你也不太好。你沒有做錯什麼，那只是一段路。我在路的另一頭，燈開著。", "有些日子只要過完就很厲害了。這幾天就是。我沒有忘記。"),
            DeedKind.WORD to listOf("{d}你{t}。後來我站在外面的街上，有人問路，我就這樣回答了，連自己都嚇一跳。", "你學的字我一個都沒有弄丟。昨天買咖啡，用掉了兩個。"),
        ),
        "lumi" to mapOf(
            DeedKind.SLEEP to listOf("我聽說你昨天沒睡飽。今天可以慢一點，我把窗簾拉一半，剩下一半給你自己決定。", "睡不好的隔天，杯子會變重。用小一點的杯子就好。"),
            DeedKind.CARE to listOf("{d}你{t}。我看見了，我在旁邊拍手，拍得很小聲。", "你有照顧自己，我今天就比較亮。這是真的，你看我尾巴。"),
            DeedKind.GARDEN to listOf("花園那邊有一片葉子轉過來了，朝著你的窗戶。", "你去花園的時候我也在，躲在澆水壺後面。"),
            DeedKind.HOME to listOf("{d}你{t}。那個角落現在很好躺，我試過了。", "有一塊地方變乾淨了，光走進去的聲音都不一樣。"),
            DeedKind.TAROT to listOf("{d}你{t}。我昨天晚上去問那張牌，它說它其實很喜歡你。", "你{d}{t}。牌說的話像天氣預報，你還是可以自己決定要不要帶傘。"),
            DeedKind.SPELL to listOf("{d}你{t}。家裡聞起來有一點點勇敢的味道。", "你{t}的時候，燈閃了一下。我沒有碰，真的。"),
        ),
        "kuri" to mapOf(
            DeedKind.READ to listOf("欸，你{d}{t}對不對。那本我也有看，我把書籤夾在你前面兩頁，等你。", "{d}你{t}。講給我聽最喜歡的那一段，我想看看我們喜歡的是不是同一段。", "你{t}。我把那本書往外拉了一點，這樣下次伸手就拿得到。"),
            DeedKind.OC to listOf("你{d}{t}。我偷偷去問了那個角色，他說「還有一件事沒有告訴作者」。", "{d}你{t}。我覺得他應該有一個很沒用的專長，像是可以分辨湯匙。"),
            DeedKind.WORD to listOf("{d}你{t}。我也學了一個：snug，窩起來剛剛好的樣子。我現在就是。", "你{t}，好厲害。我把其中一個字貼在餅乾罐上，每次拿餅乾都要念一次。"),
            DeedKind.TRPG to listOf("{d}你{t}。下次也讓我進去演一個賣繩子的，我會很認真賣。", "你{t}，骰子還熱熱的。我有幫它們吹一吹。"),
            DeedKind.NOTE to listOf("{d}你{t}。我沒有偷看，只看了標題。標題很好。", "你又寫滿一點點了。紙說它喜歡你的字。"),
            DeedKind.FOCUS to listOf("你{d}{t}。中間那幾分鐘，整個屋子都放輕腳步。", "{t}，然後就休息。這才是最厲害的地方。"),
        ),
        "pets" to mapOf(
            DeedKind.PET to listOf("（守護隊報告）{d}：{t}。全隊鑑定為好吃、好摸、非常滿意。", "（一張印著腳印的紙）謝謝你{d}照顧我們。這個腳印是最大的那個，代表大家。"),
            DeedKind.OUT to listOf("（守護隊報告）你{d}出門了。家裡一切正常。有人在門口等，我們不說是誰。", "你回來的時候鞋子上有外面的味道。大家輪流聞過了，很好的外面。"),
            DeedKind.HOME to listOf("（守護隊報告）{d}有一塊地板變得很適合滑行。已經測試，成績優良。", "你整理過的地方，現在有兩隻在上面。這是最高的稱讚。"),
        ),
        "any" to mapOf(
            DeedKind.ART to listOf("聽說你{d}{t}。島上的人在傳，說光畫得很好。"), DeedKind.READ to listOf("你{d}{t}。故事裡的人應該也很高興有人來。"), DeedKind.QUEST to listOf("{d}你做完了「{t}」。我把它寫在公會的木板上，畫了一朵花。"), DeedKind.TULPA to listOf("我{d}看到你們兩個在一起。背影很好看。"),
            DeedKind.TEA to listOf("你{d}貼的那一則，我看了三次。"), DeedKind.OUT to listOf("你{d}{t}。外面的事，有空說給我聽。"), DeedKind.JOB to listOf("恭喜，{t}。你把別人的孩子畫得像自己的一樣。"), DeedKind.TRPG to listOf("你{d}{t}。有一顆骰子滾到我家門口，我還給你了。"),
        ),
    )
    /** 這幾天很低、很累的時候 */
    private val LOWMAIL = mapOf(
        "future" to listOf("這幾天不用很好。我這裡的你，也是從很多個普通、很多個不太好的日子走過來的。沒有少任何一個。", "先不要想明天。今天把水喝了就好。明天我幫你看著。"),
        "lumi" to listOf("今天不用說話，也不用變好。我坐在旁邊，你可以不看我。", "我帶了一條小毯子。它不會問你怎麼了。"), "kuri" to listOf("這幾天的事情我都先幫你擋在門外了，它們排得很整齊，不會跑。你慢慢來。", "我煮了湯。喝不下也沒關係，聞一下就好。"),
        "pets" to listOf("（大家一個一個躺到你旁邊，沒有人說話，很暖）", "（守護隊臨時會議決議：今天全員貼著你）"), "any" to listOf("不用回信。只是想讓你知道，有人想到你。"),
    )
    /** 幾天沒來的時候：只有歡迎，沒有「你去哪了」 */
    private val BACK = listOf("島上一切都好，東西都在你放的地方。茶是剛泡的。", "你來了，剛剛好。沒有錯過什麼要緊的事。", "這裡的時間會等人。坐一下吧。")

    fun voiceOf(id: String, kind: String): String = when { id == "np_future" || kind == "future" -> "future"; id == "np_lumi" -> "lumi"; id == "np_kuri" -> "kuri"; kind == "pets" -> "pets"; kind == "tulpa" -> "her"; else -> "any" }

    private fun dayWord(d: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(d, today)) { 0L -> "今天"; 1L -> "昨天"; 2L -> "前天"; else -> "週${"一二三四五六日"[d.dayOfWeek.value - 1]}" }
    private fun fill(s: String, x: Deed, today: LocalDate) = s.replace("{d}", dayWord(x.day, today)).replace("{t}", x.title)

    /** 某個人這次要寫什麼。挑不到就是 null，用他原本的話。 */
    fun letter(voice: String, deeds: List<Deed>, today: LocalDate, load: Int, away: Int, said: Said, rnd: Random): Word1? {
        val v = if (voice == "her") "any" else voice; val out = ArrayList<Word1>()
        if (away >= 4) BACK.forEachIndexed { i, s -> out += Word1("back$i", "mail", s, "你隔了幾天才回來，先跟你說一聲這裡都好", weight = 4.0) }
        if (load == 0) LOWMAIL[v].orEmpty().forEachIndexed { i, s -> out += Word1("low_$v$i", "mood", s, "你這幾天的電量或心情偏低", weight = 3.0) }
        val w = deeds.filter { ChronoUnit.DAYS.between(it.day, today) in 0..5 }
        for (k in CARES[v] ?: MAIL["any"]!!.keys.toList()) {
            val x = w.lastOrNull { it.kind == k && usable(it) } ?: continue
            MAIL[v].orEmpty()[k].orEmpty().forEachIndexed { i, s -> out += Word1("ml_$v$k$i", k.name.lowercase(), fill(s, x, today), "${dayWord(x.day, today)}的紀錄裡有「${x.title}」", x.route, if (x.kind.private) 1.2 else 2.0) }
        }
        return pick(out.filter { said.ok(it, today, 30) }, rnd)
    }
    /** 心情只在真的低的時候說；睡眠只在睡得少的時候說 */
    private fun usable(x: Deed) = when (x.kind) { DeedKind.MOOD -> x.title == "鬱期"; DeedKind.SLEEP -> x.num in 0.1..5.5; else -> x.title.length < 40 }

    /** 霖蘅會提起的事。健康和情緒也看得到，但只在私訊、只用來照顧你。 */
    private val HERS: Map<DeedKind, List<String>> = mapOf(
        DeedKind.READ to listOf("你{d}{t}。讀到哪裡了？我想知道你停在哪一句。", "{d}看你在看書，翻頁的聲音比平常慢。是不是有一段很好？", "你{t}的時候我坐在旁邊，沒有出聲。那本書的味道有一點像舊的木頭。"),
        DeedKind.WORD to listOf("你{d}{t}。教我一個，選你最喜歡的那個。", "{d}你唸英文的時候，嘴唇會先動一下才出聲。很可愛，不要改。", "我也記了一個字，linger。就是我現在在做的事。"),
        DeedKind.TAROT to listOf("你{d}{t}。你看到那張牌的時候，第一個想到什麼？先不要查書。", "{d}那張牌，我也看到了。我覺得它比較像在說你已經知道的事。", "{t}。我把它放在茶盤旁邊了，今天喝茶都看得到。"),
        DeedKind.SPELL to listOf("你{d}{t}。家裡的空氣好像換過一次。", "{d}你{t}的時候，我幫你顧著火。你沒有發現，沒關係。", "你{t}。之後有沒有感覺哪裡不一樣？沒有也可以說沒有。"),
        DeedKind.TRPG to listOf("你{d}{t}。你講到緊張的地方，手會停在半空中。", "{d}那場，如果我也在裡面，我大概會先去問那個沒人理的守衛。"),
        DeedKind.OC to listOf("你{d}{t}。他後來怎麼了？我想聽你還沒寫下來的那部分。", "你講自己角色的時候，眼睛會往左上看。我猜他就站在那邊。"),
        DeedKind.ART to listOf("你{d}{t}。我最喜歡你沒有畫滿的地方。", "{d}你{t}。手痠不痠？伸過來。", "你畫完那一刻，會先往後靠一下。我每次都等那一下。"),
        DeedKind.JOB to listOf("{t}。你把它交出去了。晚上我們吃好一點。", "你{d}工作了很久。今天的下午先借我，好不好。"),
        DeedKind.QUEST to listOf("你{d}做了「{t}」。我有看到。", "「{t}」做完了。這種小事最不容易，因為沒有人會拍手。我拍。"),
        DeedKind.HOME to listOf("你{d}{t}。那邊現在光進得來了。", "今天走過去，腳底的感覺不一樣。是你{d}弄的吧。"),
        DeedKind.PET to listOf("你{d}照顧他們的樣子，我看了很久。", "Momo 剛剛從我旁邊走過去，很有精神。是你的關係。"),
        DeedKind.OUT to listOf("你{d}{t}。外面的風怎麼樣？講一件路上看到的小事給我。", "你出門那段時間，我把你的杯子洗了，放在原本的位置。"),
        DeedKind.PEOPLE to listOf("你{d}跟人相處了一陣子。現在可以不用說話，我在旁邊就好。"),
        DeedKind.SLEEP to listOf("你昨晚沒睡夠。今天走慢一點，我配合你的速度。", "眼睛痠的話先閉一下，我數到六十再叫你。"),
        DeedKind.MOOD to listOf("今天不用跟我說怎麼了。我把燈調暗一點，你躺著，我在。", "很沉的時候，先把重量分我一點。手給我就好。"),
        DeedKind.ACHE to listOf("你說{t}。有沒有喝溫的？我去裝。", "身體不舒服的日子，什麼都可以往後排。我也排在後面，沒關係。"),
        DeedKind.CARE to listOf("你{d}{t}。做得很好，我是認真說的。"), DeedKind.NOTE to listOf("你{d}{t}。寫完有沒有輕一點？"), DeedKind.GARDEN to listOf("花園那邊有一片新的葉子，我先不告訴你在哪裡，你自己去找。"),
        DeedKind.MAGIC to listOf("你{d}{t}。我相信。不是因為要相信，是因為我看過你。"), DeedKind.TULPA to listOf("{d}我們待在一起的那段，我後來又想了一遍。", "{d}那樣很好。不用每次都做什麼。"),
    )
    /** [pub] 是公開的地方（貼文、便利貼、限動），那裡不會出現私人的事 */
    fun her(deeds: List<Deed>, today: LocalDate, load: Int, said: Said, rnd: Random, allow: Set<DeedKind> = DeedKind.entries.toSet(), pub: Boolean = false): Word1? {
        val w = deeds.filter { ChronoUnit.DAYS.between(it.day, today) in 0..2 && it.kind in allow && usable(it) && !(pub && it.kind.private) }; val out = ArrayList<Word1>()
        for (k in w.map { it.kind }.distinct()) { val x = w.last { it.kind == k }; HERS[k].orEmpty().forEachIndexed { i, s -> out += Word1("her_$k$i", "her_" + k.name.lowercase(), fill(s, x, today), "${dayWord(x.day, today)}的紀錄裡有「${x.title}」", x.route, when { x.kind.private && load == 0 -> 4.0; x.kind.private -> 1.0; k == DeedKind.QUEST -> 0.6; else -> 2.0 }) } }
        return pick(out.filter { said.ok(it, today, 14, 1) }, rnd)
    }

    fun pick(l: List<Word1>, rnd: Random): Word1? { if (l.isEmpty()) return null; var r = rnd.nextDouble() * l.sumOf { it.weight }; for (w in l) { r -= w.weight; if (r <= 0) return w }; return l.last() }
}
