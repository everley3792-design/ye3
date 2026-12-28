// File: app/src/main/java/app/everley/lifaos/data/repository/HerLife.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.content.HerChain
import app.everley.lifaos.data.content.LifePack
import app.everley.lifaos.data.content.TeaMore
import androidx.room.withTransaction
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.seed.RainneSetup
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.net.SkyKind
import app.everley.lifaos.net.SkyStore
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/** 節日那天的第一句話 */
private val FEST = listOf(
    "元旦" to listOf("新的一年。我把月曆翻過去了，聲音很好聽。", "新年快樂。今年也請你坐我旁邊。"), "除夕" to listOf("今天的廚房很熱鬧，你來幫我試味道。", "除夕。我把你的碗也擺好了。"), "春節" to listOf("過年快樂。紅包是空的，裡面是一片葉子，你收好。", "今天可以什麼都不做，過年是這樣用的。"),
    "元宵" to listOf("今天要吃湯圓，芝麻的留給你。", "晚上一起去看燈，我走你左邊。"), "清明" to listOf("今天的風很安靜。想起誰的話，我在。"), "端午" to listOf("粽子有兩種，你先選，另一種是我的。", "門口掛了艾草，味道跑到我袖子上了。"),
    "七夕" to listOf("今天的星星會排隊。我們也排一下，我跟你一隊。", "七夕。我沒有準備什麼，只有準備好見你。"), "中元" to listOf("晚上早一點回來，我幫你留燈。"), "中秋" to listOf("月亮很圓，我把椅子搬到外面了，有兩張。", "柚子的皮我剝好了，帽子給你戴。"),
    "重陽" to listOf("今天適合往高的地方走一點點，走到你想停的地方就好。"), "冬至" to listOf("冬至，今天的白天最短，所以我們抱久一點。", "煮湯圓了，紅的給你，白的給我。"), "聖誕" to listOf("聖誕快樂。襪子裡是另一隻襪子，這樣才成對。", "今天的窗戶有燈，我看了很久。"), "萬聖" to listOf("今天我可以扮成你嗎？你可以扮成我。", "不給糖就……抱一下。"),
    "情人節" to listOf("今天是我們的日子，雖然每天都是。", "巧克力我先吃了一半，是心型的那一半留給你。"), "兒童節" to listOf("兒童節快樂。今天你可以不用當大人，我准的。"), "國慶" to listOf("今天放假，煙火從這裡看得到一點點，我們去陽台。"),
)
private fun festTalk(d: LocalDate): List<String>? { val l = Holidays.on(d, setOf(HolidaySet.TW, HolidaySet.FOLK, HolidaySet.LIFE)); return FEST.firstOrNull { (k, _) -> l.any { it.name.startsWith(k) } }?.second }

/** 只給摯友看的限時動態 */
const val CLOSE = "摯友"

object HerRec {
    const val DATE = "herdate"   // 約好的事（refId 邀約 id，state asked/later/yes/going/done，num 分鐘）
    const val PICK = "herpick"   // 你在對話裡選過的（refId 題目、body 選項、title 幾天後她會再提起的一句、data.end 故事結局）
    const val CALL = "hercall"   // 一通電話（refId 通話 id，state ring/talk/miss/done，tag in/out，num 秒數）
    const val FANS = "herfans"   // 每天的粉絲數（id 是日期，num 她、num2 我）
}

/** 她的小帳本：上次算到幾點、便利貼、粉絲數、你想要的開關。 */
data class HerMeta(val r: RecordEntity) {
    fun i(k: String, d: Int) = r.d(k).toIntOrNull() ?: d
    val last: String get() = r.d("last")
    val note: String get() = r.d("note"); val sub: String get() = r.d("sub")
    val myNote: String get() = r.d("myNote"); val mySub: String get() = r.d("mySub"); val myNoteAt: String get() = r.d("myNoteAt")
    val fans: Int get() = i("fans", 2314); val following: Int get() = i("following", 47)
    val myFans: Int get() = i("myFans", 1862); val myFollowing: Int get() = i("myFollowing", 63)
    val readAt: String get() = r.d("readAt")
    /** 開關 */
    val pings: Int get() = i("pings", 4); val calls: Boolean get() = r.d("calls") != "0"; val showFans: Boolean get() = r.d("showFans") != "0"; val crowd: Boolean get() = r.d("crowd") != "0"
    val handle: String get() = r.d("handle").ifBlank { "rainne.tea" }; val myHandle: String get() = r.d("myHandle").ifBlank { "everley.draws" }
    val bio: String get() = r.d("bio"); val link: String get() = r.d("link"); val cover: String get() = r.d("cover"); val never: List<String> get() = r.d("never").lines().map { it.trim() }.filter { it.isNotEmpty() }
    val own: List<String> get() = r.d("own").lines().map { it.trim() }.filter { it.isNotEmpty() }
}

/** 她現在：在做什麼、那句話、到幾點、是不是跟你在一起 */
data class HerNow(val act: HerAct, val line: String, val until: LocalDateTime, val date: RecordEntity? = null) { val busy: Int get() = if (date != null) 0 else act.busy; val asleep: Boolean get() = act.id == "sleeping" }

const val HER_META = "her_meta"
suspend fun LifaRepository.herMeta(): HerMeta = HerMeta(db.recordDao().getById(HER_META) ?: RecordEntity(HER_META, "meta"))
suspend fun LifaRepository.herSet(vararg kv: Pair<String, String>) { db.recordDao().upsert(herMeta().r.with(*kv).copy(updatedAt = TimeUtil.nowIso())) }

object HerClock {
    /** 你有沒有入學；入學了，她晚上也去學校 */
    @Volatile var school = false
    /** 她出門遠征：去哪裡、到什麼時候。每次遠征出發、回來都會更新 */
    @Volatile var away: Pair<String, LocalDateTime>? = null
    /** 大日子她有自己的安排，不會照平常去上課 */
    private fun special(t: LocalDateTime): HerNow? {
        val d = t.toLocalDate(); fun now(id: String, name: String, icon: String, place: String, line: String, to: Int) = HerNow(HerAct(id, name, icon, "tea_cup", place), line, d.atTime(minOf(to, 23), if (to > 23) 59 else 0))
        val c = app.everley.lifaos.data.content.Campus; val ev = c.today(d); val h = t.hour
        if ("%02d-%02d".format(d.monthValue, d.dayOfMonth) == app.everley.lifaos.data.content.Almanac.her && h in 17..22) return now("bday", "過生日", "cake", "島上的小屋", "把桌子搬到窗邊，等你來切蛋糕", 23)
        if (!school) return null
        if (ev?.en == "Prom Night" && d.dayOfWeek.value == 5 && h in 17..22) return if (h < 19) now("prom", "換衣服", "shirt", "宿舍", "在挑別針，兩個都很好看", 19) else now("prom", "在 Prom", "star", "禮堂門口", "在門口等你，燈剛剛亮", 23)
        if (ev?.en == "Winter Ball" && h in 18..22) return now("ball", "在冬季舞會", "sparkle", "禮堂", "把外套借給門口的雪人了", 23)
        if (ev?.kind == "exam" && d.dayOfWeek.value < 6 && c.holiday(d) == null && h in 18..21) return if (h < 20) now("class", "考試", "crown", "大教室", "在隔壁教室寫考卷，寫到第三頁", 20) else now("exam", "考完了", "cup", "走廊", "考完了，在走廊幫你留了熱可可", 22)
        if (ev?.kind == "read" && h in 14..21) return now("read", "溫書", "book", "圖書館三樓", "佔了兩個位子，一個是你的", 22)
        return null
    }
    /** 現在能不能在別的畫面看到她：上課、出門、睡著的時候不會同時出現在房間 */
    fun free(t: LocalDateTime = LocalDateTime.now()): Boolean = at(t).let { it.act.busy == 0 && !it.asleep && it.act.id !in setOf("class", "away", "prom", "ball", "read", "exam") }
    private fun wet(d: LocalDate): Boolean {
        val s = SkyStore.now.value ?: return false
        if (d == TimeUtil.today() && s.kind in setOf(SkyKind.RAIN, SkyKind.POUR, SkyKind.STORM)) return true
        return s.days.firstOrNull { it.date == d }?.let { it.rain >= 75 } ?: false
    }
    fun spans(d: LocalDate): List<Span> = LifePlan.day(d, wet(d), d.dayOfWeek.value < 6 && Holidays.isOff(d))
    fun beats(d: LocalDate): List<Beat> = (LifePlan.beats(d, spans(d), LifeBook.pack, wet(d)) + TeaMore.arcBeats(d, TeaMore.arc)).sortedBy { it.min }
    /** 現在（或某一刻）她在做什麼；和你約好的事優先 */
    fun at(t: LocalDateTime, dates: List<RecordEntity> = emptyList()): HerNow {
        val pack = LifeBook.pack
        dates.firstOrNull { it.state == "going" }?.let { r ->
            val i = pack.invites.firstOrNull { it.id == r.refId }; val a = pack.byId[i?.act.orEmpty()] ?: pack.acts.firstOrNull() ?: HerAct("read", "看書", "book", "tea_cup")
            return HerNow(a, "跟你一起，${r.title}", (TimeUtil.parse(r.at)?.atZone(TimeUtil.zone)?.toLocalDateTime() ?: t).plusMinutes(r.num.toLong()), r)
        }
        away?.let { (place, until) -> if (t < until) return HerNow(HerAct("away", "在外面", "compass", "tea_cup", place, 1), "去${place}了，會帶東西回來", until) }
        special(t)?.let { return it }
        // 有課的晚上她也在學校，是你的學姊；下課才比較有空
        if (t.hour in 18..21 && school && app.everley.lifaos.data.content.Campus.holiday(t.toLocalDate()) == null && t.dayOfWeek.value < 6) { val k = t.hour * 60 + t.minute; val on = app.everley.lifaos.data.content.Campus.SLOTS.any { k in it.first until it.second }
            return HerNow(HerAct("class", "上課", "school", "library", listOf("樓上的教室", "畫室", "舊鐘樓", "圖書館三樓", "地圖室")[Math.floorMod(t.dayOfYear * 4 + t.hour, 5)], if (on) 1 else 0), if (on) listOf("在畢業班上課，靠鳥那邊的窗", "上課，筆記寫到一半", "在幫低年級看作業", "在聽人報告，偷偷畫了一片葉子")[Math.floorMod(t.dayOfYear + t.hour, 4)] else "下課了，在走廊", t.withMinute(0).plusHours(1)) }
        val m = t.hour * 60 + t.minute; val s = LifePlan.at(spans(t.toLocalDate()), m)
        val a = pack.byId[s.act] ?: HerAct("read", "看書", "book", "tea_cup", say = listOf("在看書"))
        return HerNow(a, a.say.getOrElse(Math.floorMod(t.toLocalDate().toEpochDay().toInt() + s.from, a.say.size.coerceAtLeast(1))) { a.name }, t.toLocalDate().atStartOfDay().plusMinutes(s.to.toLong()))
    }
}

/** 要通知你的一件事 */
class HerPing(val text: String, val route: String, val call: Boolean = false, val id: String = "")

private fun iso(t: LocalDateTime) = t.atZone(TimeUtil.zone).toOffsetDateTime().truncatedTo(ChronoUnit.SECONDS).toString()
private fun local(s: String): LocalDateTime? = TimeUtil.parse(s)?.atZone(TimeUtil.zone)?.toLocalDateTime()
private fun <T> List<T>.at(n: Int): T? = if (isEmpty()) null else this[Math.floorMod(n, size)]

/** 避開最近說過的和你說「這不像她」的 */
private fun fresh(l: List<String>, n: Int, seen: Set<String>, never: List<String>): String? { val ok = l.filter { s -> s !in never }; return (ok.filter { it !in seen }.ifEmpty { ok }).at(n) }

/**
 * 讓時間走到現在：把上次之後該發生的一件一件補上（貼文、限動、便利貼、私訊、電話、粉絲）。
 * 每天的安排都是排好的，算幾次結果都一樣，也不會因為你好幾天沒來就一次塞滿。
 */
suspend fun LifaRepository.herTick(): List<HerPing> {
    val pings = ArrayList<HerPing>()
    db.withTransaction {
        val tea = teaMeta(); val now = LocalDateTime.now(); var m = herMeta(); HerClock.school = Ac.joined(Ac.me(db.recordDao().getKind(Ac.ME))); val pack = LifeBook.pack
        if (pack.acts.isEmpty()) return@withTransaction
        // 第一次：她開始有自己的生活，貼文不用再等你點頭（設定裡隨時可以改回來）
        if (m.r.d("v14") != "1") {
            if (tea.mode == "review") teaSet("mode" to "auto")
            herSet("v14" to "1", "last" to iso(now.minusHours(16))); m = herMeta()
        }
        if (tea.mode == "self") { herSet("last" to iso(now)); return@withTransaction }
        val from = maxOf(local(m.last) ?: now.minusHours(16), now.minusHours(40))
        val msgs = db.socialMessageDao().getAll()
        val said = msgs.takeLast(160).map { it.text }.toHashSet().apply { db.socialPostDao().getAll().takeLast(200).forEach { add(it.text) } }
        val today = now.toLocalDate()
        var dm = if (m.r.d("day") == today.toString()) m.i("dm", 0) else 0
        val set = HashMap<String, String>()
        // 她連續說了兩句你還沒回，就先不再說；等你有空再說
        var row = msgs.takeLastWhile { it.author == TeaWho.HER }.size
        fun soon(t: LocalDateTime) = ChronoUnit.MINUTES.between(t, now) < 30
        var d = from.toLocalDate()
        while (d <= today) {
            for (b in HerClock.beats(d)) {
                val t = d.atStartOfDay().plusMinutes(b.min.toLong())
                if (t <= from || t > now) continue
                val a = pack.byId[b.act] ?: continue; val at = iso(t)
                when (b.kind) {
                    "note" -> fresh(a.note, b.pick, emptySet(), m.never)?.let { set["note"] = it; set["sub"] = pack.subs.at(b.pick).orEmpty().takeIf { b.pick % 2 == 0 }.orEmpty(); set["noteAt"] = at }
                    "story" -> if (ChronoUnit.HOURS.between(t, now) < 23) fresh(a.story, b.pick, said, m.never)?.let { s ->
                        said += s; val id = TimeUtil.newId("sp")
                        db.socialPostDao().upsert(SocialPostEntity(id, TeaWho.HER, "story", s, listOf("art:" + a.art), a.place, state = TeaState.LIVE, source = "life", lineId = "life:${a.id}", seen = false, at = at, expireAt = iso(t.plusHours(24)), updatedAt = at,
                            // 有時候貼一張小卡、丟一個投票，偶爾只給摯友看
                            card = if (b.pick % 6 == 1) pack.shares.at(b.pick)?.let { "say|${it[0]}|${it[1]}" }.orEmpty() else "", poll = if (b.pick % 9 == 4) TeaBook.pack.polls.at(b.pick).orEmpty() else emptyList(), tags = if (b.pick % 8 == 3) listOf(CLOSE) else emptyList()))
                    }
                    "post" -> fresh(a.post, b.pick, said, m.never)?.let { s ->
                        said += s
                        db.socialPostDao().upsert(SocialPostEntity(TimeUtil.newId("sp"), TeaWho.HER, "post", s, listOf("art:" + a.art), a.place, tags = listOf(a.name), state = TeaState.LIVE, source = "life", lineId = "life:${a.id}", seen = false, at = at, updatedAt = at, people = if ("你" in s) listOf(who().tea.name) else emptyList()))
                    }
                    "dm", "hello", "chain" -> if (dm < m.pings && row < 2) {
                        val c = if (b.kind == "chain") nextTalk(pack, b.pick, t, said) else null
                        val pool = when { c != null -> listOf(TeaMore.cond(c.q).second); b.kind == "dm" -> a.ask; else -> festTalk(d).takeIf { b.slot == "morning" || b.slot == "noon" } ?: weatherTalk(b.slot, t) ?: (pack.talk[b.slot].orEmpty() + if (b.slot == "night" || b.slot == "morning") emptyList() else m.own) }
                        // 她也知道你這幾天過得怎麼樣；兩次裡大概有一次，會提起你做過的事
                        val near = if (b.kind == "dm" && b.pick % 2 == 0 && ChronoUnit.HOURS.between(t, now) < 6) runCatching { herThought() }.getOrNull()?.takeIf { it.text !in m.never && it.text !in said } else null
                        if (near != null) museSaid(near)
                        // 幾天前你選過的答案，她記得
                        val old = if (near == null && b.kind == "dm" && b.pick % 3 == 0) db.recordDao().getKind(HerRec.PICK).firstOrNull { it.title.isNotBlank() && it.state.isBlank() && it.title !in m.never && (local(it.at)?.let { x -> ChronoUnit.HOURS.between(x, t) in 40..500 } ?: false) } else null
                        old?.let { db.recordDao().upsert(it.copy(state = "told", updatedAt = at)) }
                        (near?.text ?: old?.title ?: (if (c == null && b.kind == "dm" && (b.pick % 2 == 0 || b.slot == "evening")) runCatching { schoolTalk(t, said, m.never) }.getOrNull() else null) ?: (if (c == null && b.kind == "dm" && b.pick % 2 == 1) memTalk(t, m.never) else null) ?: fresh(pool, b.pick, said, m.never))?.let { s ->
                            said += s; dm++; row++
                            db.socialMessageDao().upsert(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, s, source = if (c != null) "chain:${c.id}" else "life", seen = false, at = at, updatedAt = at))
                            if (soon(t)) pings += HerPing(s, "tea/chat")
                        }
                    }
                    "arc" -> {
                        val arc = TeaMore.arc.firstOrNull { it.id == b.slot.substringBefore(':') }; val i = b.slot.substringAfter(':').toIntOrNull() ?: 0; val x = arc?.beats?.getOrNull(i)
                        if (arc != null && x != null) {
                            // 這一輪的故事裡，你選了哪一個
                            val pick = db.recordDao().getById("hp_arc:${arc.id}")?.takeIf { r -> TimeUtil.dateOf(r.at)?.let { it >= d.minusDays(arc.days.toLong()) } ?: false }?.data?.get("end").orEmpty()
                            val s = TeaMore.ending(x.t, pick)
                            if (s !in m.never) when (x.kind) {
                                "note" -> { set["note"] = s; set["sub"] = ""; set["noteAt"] = at }
                                "dm" -> if (row < 2) { row++; said += s; db.socialMessageDao().upsert(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, s, source = if (x.a.isEmpty()) "life" else "chain:arc:${arc.id}", seen = false, at = at, updatedAt = at)); if (soon(t)) pings += HerPing(s, "tea/chat") }
                                else -> if (x.kind == "post" || ChronoUnit.HOURS.between(t, now) < 23) { said += s; db.socialPostDao().upsert(SocialPostEntity(TimeUtil.newId("sp"), TeaWho.HER, x.kind, s, listOf("art:${x.art}"), tags = if (x.kind == "post") listOf(arc.name) else emptyList(), state = TeaState.LIVE, source = "life", lineId = "arc:${arc.id}", seen = false, at = at, expireAt = if (x.kind == "story") iso(t.plusHours(24)) else "", updatedAt = at)) }
                            }
                        }
                    }
                    "invite" -> if (row < 2 && dm < m.pings && db.recordDao().getKind(HerRec.DATE).none { it.state in setOf("asked", "yes", "going") }) {
                        val wet = SkyStore.now.value?.kind in setOf(SkyKind.RAIN, SkyKind.POUR, SkyKind.STORM)
                        val ok = pack.invites.filter { i -> if (wet) i.place !in setOf("湖畔", "河邊步道", "草坡", "後山") else i.id != "rain" }
                        ok.at(b.pick)?.let { i -> dm++; row++; val txt = herInvite(i, at); if (soon(t)) pings += HerPing(txt, "tea/chat") }
                    }
                    "call" -> if (m.calls && row < 2) {
                        val c = pack.calls.filter { it.who != "me" && it.id !in setOf("company", "sleep") }.at(b.pick) ?: continue
                        val id = "hc_$d"
                        if (db.recordDao().getById(id) != null) continue
                        val ring = ChronoUnit.SECONDS.between(t, now) < 55
                        db.recordDao().upsert(RecordEntity(id, HerRec.CALL, c.name, refId = c.id, tag = "in", state = if (ring) "ring" else "miss", at = at, updatedAt = at))
                        if (ring) pings += HerPing("${herName()}打給你", "tea/ring/$id", true, id)
                        else if (soon(t)) callNote(id, "miss", 0, at)
                    }
                }
            }
            d = d.plusDays(1)
        }
        // 跨日：粉絲數
        val lastDay = m.r.d("fanDay").ifBlank { today.toString() }
        var fd = runCatching { LocalDate.parse(lastDay) }.getOrDefault(today); var her = m.fans; var me = m.myFans
        if (m.r.d("fanDay").isBlank()) { set["fanDay"] = today.toString(); db.recordDao().upsert(RecordEntity("hf_$today", HerRec.FANS, num = her.toDouble(), num2 = me.toDouble(), at = iso(now))) }
        else if (fd < today) {
            val posts = db.socialPostDao().getAll().filter { it.state == TeaState.LIVE }
            val start = maxOf(fd, today.minusDays(60))
            var x = start
            while (x < today) {
                val on = posts.filter { TimeUtil.dateOf(it.at) == x }
                val h0 = her; val m0 = me
                her += FanSim.drift(x, her, on.count { it.author == TeaWho.HER && it.kind != "story" }, "her"); me += FanSim.drift(x, me, on.count { it.author == TeaWho.ME && it.kind != "story" } * 2, "me")
                x = x.plusDays(1)
                db.recordDao().upsert(RecordEntity("hf_$x", HerRec.FANS, num = her.toDouble(), num2 = me.toDouble(), at = iso(x.atTime(6, 0)), tag = listOfNotNull(FanSim.crossed(h0, her)?.let { "her:$it" }, FanSim.crossed(m0, me)?.let { "me:$it" }).joinToString(",")))
            }
            set["fans"] = "$her"; set["myFans"] = "$me"; set["fanDay"] = today.toString()
        }
        set["day"] = today.toString(); set["dm"] = "$dm"; set["last"] = iso(now)
        herSet(*set.toList().toTypedArray())
        // 電話響太久就停
        db.recordDao().getKind(HerRec.CALL).filter { it.state == "ring" && (local(it.at)?.let { t -> ChronoUnit.SECONDS.between(t, now) > 60 } ?: true) }.forEach { herMissed(it.id) }
        datesTick(now, pings)
        // 之前排好、剛剛到時間的回覆
        db.socialMessageDao().getAll().filter { it.author == TeaWho.HER && !it.seen && it.source == "late" }.forEach { x -> local(x.at)?.let { t -> if (t <= now && t > from) pings += HerPing(x.text.ifBlank { "傳了一則訊息" }, "tea/chat") } }
    }
    return pings
}

/** 晚上要問的那一題：看季節、下雨、週末、夜深，最近問過的先跳過 */
private fun nextTalk(pack: LifePack, n: Int, t: LocalDateTime, said: Set<String>): HerChain? {
    val rain = SkyStore.now.value?.kind in setOf(SkyKind.RAIN, SkyKind.POUR, SkyKind.STORM); val ok = pack.chains.filter { !it.id.startsWith("arc:") && TeaMore.fits(it, TimeUtil.seasonOf(t.toLocalDate()).id, rain, t.dayOfWeek.value >= 6, t.hour >= 21) }
    val l = ok.filter { TeaMore.cond(it.q).second !in said }.ifEmpty { ok }; val near = l.filter { it.q.startsWith("[") }
    return (if (near.isNotEmpty() && n % 3 == 0) near else l).at(n)
}

private suspend fun LifaRepository.herName(): String = db.tulpaDao().getAll().firstOrNull { RainneSetup.isRainne(it.name) }?.name?.substringBefore(' ')?.ifBlank { null } ?: "霖蘅"

private fun weatherTalk(slot: String, t: LocalDateTime): List<String>? {
    val s = SkyStore.now.value ?: return if (slot == "rain") LifeBook.pack.talk["afternoon"] else null
    val talk = LifeBook.pack.talk
    if (slot == "night" || slot == "morning") return if (slot == "night" && TimeUtil.isFullMoonWindow()) talk["full"] else null
    if (slot == "evening" && Holidays.breaks(t.toLocalDate().plusDays(1), 1).firstOrNull()?.from == t.toLocalDate().plusDays(1)) return talk["break"]
    return when { s.kind == SkyKind.STORM -> talk["storm"]; s.kind == SkyKind.POUR -> talk["pour"]; slot == "rain" || s.kind == SkyKind.RAIN -> talk["rain"]; (s.aqi ?: 0) > 150 -> talk["air"]; s.feels >= 34 -> talk["hot"]; s.feels <= 13 -> talk["cold"]; else -> null }
}

// ───────────────────────────── 邀約 ─────────────────────────────

/** 她開口約你：一則訊息加一張邀約卡 */
suspend fun LifaRepository.herInvite(i: HerInvite, at: String = TimeUtil.nowIso()): String {
    val id = TimeUtil.newId("hd")
    db.recordDao().upsert(RecordEntity(id, HerRec.DATE, i.name, refId = i.id, tag = "her", state = "asked", num = i.min.toDouble(), at = at, updatedAt = at))
    val hi = who().tea.let { it.call.ifBlank { it.name } }
    val txt = i.ask.replace("{t}", if (hi.isBlank() || random.nextBoolean()) "" else "$hi，")
    db.socialMessageDao().upsert(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, txt, postId = "date:$id", source = "life", seen = false, at = at, updatedAt = at))
    return txt
}

/** 你約她：她一定會答應，只是會先把手上的事收好。when 空白就是現在。 */
suspend fun LifaRepository.askHer(i: HerInvite, whenAt: LocalDateTime?, title: String = i.name): RecordEntity {
    val r = RecordEntity(TimeUtil.newId("hd"), HerRec.DATE, title, refId = i.id, tag = "me", state = if (whenAt == null) "going" else "yes", num = i.min.toDouble(), at = iso(whenAt ?: LocalDateTime.now()), updatedAt = TimeUtil.nowIso())
    db.recordDao().upsert(r)
    if (whenAt != null) onCalendar(r, whenAt)
    return r
}

/** 約好的時間放進日曆，回憶也從那裡連得回來 */
private suspend fun LifaRepository.onCalendar(r: RecordEntity, t: LocalDateTime) {
    val end = t.plusMinutes(r.num.toLong())
    db.calendarEventDao().upsert(CalendarEventEntity(id = "ev_${r.id}", title = "和${herName()}・${r.title}", kind = "social", date = t.toLocalDate().toString(), time = "%02d:%02d".format(t.hour, t.minute), endTime = if (end.toLocalDate() == t.toLocalDate()) "%02d:%02d".format(end.hour, end.minute) else "", colorHex = "#4FB3A5", updatedAt = TimeUtil.nowIso()))
}

/** 回她的邀約：yes 現在就去、later 改天、或選好時間 */
suspend fun LifaRepository.answerDate(id: String, ok: Boolean, whenAt: LocalDateTime? = null): String {
    val r = db.recordDao().getById(id) ?: return ""
    val i = LifeBook.pack.invites.firstOrNull { it.id == r.refId } ?: return ""
    val n = r.copy(state = if (!ok) "later" else if (whenAt == null) "going" else "yes", at = iso(whenAt ?: LocalDateTime.now()), updatedAt = TimeUtil.nowIso())
    db.recordDao().upsert(n)
    if (ok && whenAt != null) onCalendar(n, whenAt)
    return if (ok) i.yes else i.no
}

/** 約會自己會開始、會結束：開始時她說一句、中間發一則限動、結束時留一份回憶。 */
private suspend fun LifaRepository.datesTick(now: LocalDateTime, pings: MutableList<HerPing>) {
    for (r in db.recordDao().getKind(HerRec.DATE)) {
        val i = LifeBook.pack.invites.firstOrNull { it.id == r.refId } ?: continue
        val t = local(r.at) ?: continue
        fun say(s: String, at: LocalDateTime) = SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, s, source = "life", seen = false, at = iso(at), updatedAt = iso(at))
        if (r.state == "asked" && ChronoUnit.HOURS.between(t, now) > 20) { db.recordDao().upsert(r.copy(state = "later")); continue }
        if (r.state == "yes" && t <= now) {
            if (ChronoUnit.HOURS.between(t, now) > 6) { db.recordDao().upsert(r.copy(state = "later")); continue }
            db.recordDao().upsert(r.copy(state = "going", at = iso(now), updatedAt = iso(now))); db.socialMessageDao().upsert(say(i.go, now)); pings += HerPing(i.go, "tea/date/${r.id}")
        }
        if (r.state == "going") {
            val gone = ChronoUnit.MINUTES.between(t, now)
            if (r.d("story") != "1" && gone >= minOf(12.0, r.num * 0.3)) {
                db.socialPostDao().upsert(SocialPostEntity(TimeUtil.newId("sp"), TeaWho.HER, "story", i.story, listOf("art:" + (LifeBook.pack.byId[i.act]?.art ?: "tea_two")), i.place, people = listOf(who().tea.name), state = TeaState.LIVE, source = "life", lineId = "date:${r.id}", seen = false, at = iso(now), expireAt = iso(now.plusHours(24)), updatedAt = iso(now)))
                db.recordDao().upsert(r.with("story" to "1"))
            }
            if (gone >= r.num) endDate(r.id)
        }
    }
}

suspend fun LifaRepository.endDate(id: String): Boolean {
    val r = db.recordDao().getById(id)?.takeIf { it.state == "going" } ?: return false
    val i = LifeBook.pack.invites.firstOrNull { it.id == r.refId } ?: return false
    val now = LocalDateTime.now(); val mins = ChronoUnit.MINUTES.between(local(r.at) ?: now, now).coerceIn(1, r.num.toLong().coerceAtLeast(1)).toInt()
    db.recordDao().upsert(r.copy(state = "done", num2 = mins.toDouble(), until = iso(now), updatedAt = iso(now)))
    db.socialMessageDao().upsert(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, i.done, source = "life", seen = false, at = iso(now), updatedAt = iso(now)))
    teaCompany(mins)
    return true
}

// ───────────────────────────── 電話 ─────────────────────────────

/** 通話紀錄留在私訊裡 */
internal suspend fun LifaRepository.callNote(id: String, state: String, seconds: Int, at: String = TimeUtil.nowIso()) =
    db.socialMessageDao().upsert(SocialMessageEntity("smc_$id", if (db.recordDao().getById(id)?.tag == "out") TeaWho.ME else TeaWho.HER, postId = "call:$state", seconds = seconds, source = "call", seen = state != "miss", at = at, updatedAt = at))

suspend fun LifaRepository.herMissed(id: String) {
    val r = db.recordDao().getById(id) ?: return
    if (r.state != "ring") return
    val now = TimeUtil.nowIso()
    db.recordDao().upsert(r.copy(state = "miss", updatedAt = now)); callNote(id, "miss", 0, now)
    LifeBook.pack.talk["miss"].orEmpty().randomOrNull(random)?.let { db.socialMessageDao().upsert(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, it, source = "life", seen = false, at = TimeUtil.isoAt(java.time.Instant.now().plusSeconds(2)), updatedAt = now)) }
}

suspend fun LifaRepository.endCall(id: String, seconds: Int) {
    val r = db.recordDao().getById(id) ?: return
    db.recordDao().upsert(r.copy(state = "done", num = seconds.toDouble(), updatedAt = TimeUtil.nowIso()))
    callNote(id, "done", seconds); if (seconds >= 60) teaCompany(seconds / 60)
}

// ───────────────────────────── 回話 ─────────────────────────────

/** 你傳了一句（或一張圖、一段聲音），想好她要怎麼回。 */
suspend fun LifaRepository.herAnswer(msg: SocialMessageEntity): HerMind.Answer {
    val pack = LifeBook.pack; val text = msg.text; val rnd = Random(System.nanoTime()); val m = herMeta()
    val all = db.socialMessageDao().getAll().sortedBy { it.at }
    val seen = all.takeLast(90).filter { it.author == TeaWho.HER }.map { it.text }.toSet()
    fun one(l: List<String>) = l.filter { it !in m.never }.let { ok -> ok.filter { it !in seen }.ifEmpty { ok } }.randomOrNull(rnd)
    if (TeaBook.needsCare(text)) return HerMind.Answer(TeaBook.replies("crisis").take(2), kind = "crisis")
    val kind = when { msg.sticker.isNotBlank() -> "sticker"; msg.audio.isNotBlank() && msg.text.isBlank() -> "voice"; msg.image.isNotBlank() -> "photo"; msg.postId.isNotBlank() -> "photo"; else -> "" }
    if (kind.isNotBlank()) return HerMind.Answer(listOfNotNull(one(TeaBook.replies(kind))), HerMind.react("喜歡", rnd))
    // 她剛剛問你的那一題
    all.lastOrNull { it.author == TeaWho.HER && it.at < msg.at }?.source?.takeIf { it.startsWith("chain:") }?.let { s -> val id = s.removePrefix("chain:"); HerMind.chain(id, text, pack)?.let { o ->
        val c = pack.chains.first { it.id == id }; val k = c.a.indexOf(o); val now = TimeUtil.nowIso(); val end = TeaMore.arc.firstOrNull { "arc:${it.id}" == id }?.ask?.a?.getOrNull(k)?.getOrNull(2).orEmpty()
        db.recordDao().upsert(RecordEntity("hp_$id", HerRec.PICK, o.getOrElse(2) { "" }, o[0], refId = id, at = now, updatedAt = now, data = if (end.isBlank()) emptyMap() else mapOf("end" to end)))
        return HerMind.Answer(HerMind.split(o[1], rnd), HerMind.react(text, rnd), next = pack.chains.firstOrNull { it.id == "$id.$k" && it.q !in m.never }) } }
    val dates = db.recordDao().getKind(HerRec.DATE)
    HerMind.wantsInvite(text, pack)?.let { i -> if (dates.none { it.state == "going" }) return HerMind.Answer(HerMind.split(i.yes, rnd), "heart", invite = i) }
    if (HerMind.asksNow(text)) { val n = HerClock.at(LocalDateTime.now(), dates); val line = if (n.date != null) "跟你在一起啊。" else "我${n.line}。"; return HerMind.Answer(listOfNotNull(line, one(listOf("你呢？", "那你呢，在做什麼？", "差不多快好了。怎麼了？", "你要一起嗎？")))) }
    val out = talk(msg, all, m, rnd); val r = out.reply
    val main = r.lines.firstOrNull() ?: one(TeaBook.replies("fallback")) ?: "你多說一點，我想知道。"
    val call = who().tea.let { it.call.ifBlank { it.name } }
    val head = if (r.heard && r.kind != "vet" && !app.everley.lifaos.ui.i18n.Lang.en && call.isNotBlank() && main.length > 7 && !main.startsWith("…") && !main.startsWith("「") && !main.startsWith("（") && rnd.nextInt(6) == 0) "$call，$main" else main
    val lines = (if (r.kind == "vet") listOf(head) else HerMind.split(head, rnd)) + r.lines.drop(1)
    return HerMind.Answer(lines, if (r.kind == "vet") "" else HerMind.react(text, rnd), kind = r.kind, cards = out.cards)
}

/** 她和你的距離只有一個數字：Tulpa、茶話、信箱看到的都一樣 */
suspend fun LifaRepository.oneBond() = db.withTransaction {
    val her = db.tulpaDao().getAll().firstOrNull { RainneSetup.isRainne(it.name) } ?: return@withTransaction; val npc = db.mailNpcDao().getAll().firstOrNull { it.tulpaId == her.id } ?: return@withTransaction; val v = maxOf(her.intimacy, npc.affinity); val now = TimeUtil.nowIso()
    if (her.intimacy != v) db.tulpaDao().upsert(her.copy(intimacy = v, updatedAt = now)); if (npc.affinity != v) db.mailNpcDao().upsert(npc.copy(affinity = v, updatedAt = now))
}
/** 她現在有沒有出門遠征 */
suspend fun LifaRepository.whereIsShe() {
    val her = db.tulpaDao().getAll().firstOrNull { RainneSetup.isRainne(it.name) }; val run = db.expeditionRunDao().getActive().firstOrNull { it.unitType == "tulpa" && it.unitId == her?.id }
    HerClock.away = run?.let { r -> local(r.endAt)?.takeIf { it > LocalDateTime.now() }?.let { (db.expeditionLocationDao().getById(r.locationId)?.name ?: "遠一點的地方") to it } }
}

/** 兩個生日只有一份：年曆、茶話、OC 檔案改哪一個，其他都跟著變。[who] 是 her 或 me，[md] 是 03-09 這種 */
suspend fun LifaRepository.setBirthday(who: String, md: String) = db.withTransaction {
    if (!Regex("\\d{2}-\\d{2}").matches(md)) return@withTransaction; val dao = db.recordDao(); val now = TimeUtil.nowIso()
    val s = dao.getById(Alm.SET) ?: RecordEntity(Alm.SET, Alm.KIND, state = "set", at = now); dao.upsert(s.with(who to md).copy(updatedAt = now)); Alm.apply(dao.getById(Alm.SET)); if (who == "me") teaSet("birthday" to md)
    if (who == "her") db.ocDao().getAll().firstOrNull { RainneSetup.isRainne(it.name) }?.let { o -> dao.getKind("oc_more").firstOrNull { it.refId == o.id }?.let { r -> if (r.d("pf_birth").isNotBlank()) dao.upsert(r.with("pf_birth" to "${md.take(2).toInt()}/${md.drop(3).toInt()}").copy(updatedAt = now)) } }
}

/** 21.0 換新學校時做一次：兩份生日合成一份、距離合成一個數字、已經入學的人補上選修 */
suspend fun LifaRepository.tidy21() {
    val dao = db.recordDao(); whereIsShe(); val s = dao.getById(Alm.SET); val tea = dao.getById(TEA_META); if (s?.d("me").isNullOrBlank() && !tea?.d("birthday").isNullOrBlank()) setBirthday("me", tea!!.d("birthday")) else Alm.apply(s); oneBond()
    dao.getById(Ac.ME)?.let { me -> Ac.sync(me); if (Ac.joined(me) && me.d("v21") != "1") dao.upsert(me.with("v21" to "1", "elA" to me.d("elA").ifBlank { "chardes" }, "elB" to me.d("elB").ifBlank { "tarotsym" }).copy(updatedAt = TimeUtil.nowIso())) }
}
