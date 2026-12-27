// File: app/src/main/java/app/everley/lifaos/ui/screens/life/MoneyPad.kt
package app.everley.lifaos.ui.screens.life

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.AccountEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.TransactionEntity
import app.everley.lifaos.data.local.entity.TxType
import app.everley.lifaos.data.repository.BillMath
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.addExpense
import app.everley.lifaos.data.repository.addIncome
import app.everley.lifaos.data.repository.billPay
import app.everley.lifaos.data.repository.moveTx
import app.everley.lifaos.data.repository.transfer
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.DatePick
import app.everley.lifaos.ui.components.RoundKey
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.ToggleRow
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.manifest.TickRing
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** 每一類一個圖示，不用讀字也找得到。 */
fun catIcon(c: String): String = when {
    Regex("毛孩|貓|狗|兔").containsMatchIn(c) -> "paw"; Regex("飲|食|餐").containsMatchIn(c) -> "bowl"; Regex("交通|車").containsMatchIn(c) -> "compass"
    Regex("生活").containsMatchIn(c) -> "basket"; Regex("創作|美術|繪|畫").containsMatchIn(c) -> "brush"; Regex("娛樂|遊戲").containsMatchIn(c) -> "gamepad"
    Regex("醫|藥").containsMatchIn(c) -> "pill"; Regex("帳單|固定|房租|電信").containsMatchIn(c) -> "mail"; Regex("委託|賣貨便|duidui|收入").containsMatchIn(c) -> "bells"; Regex("水晶|週邊").containsMatchIn(c) -> "gem"; else -> "wallet"
}

/** 「65+30」→ 95；最後多出來的加號不算。 */
internal fun sumOf(s: String): Long = s.split('+').sumOf { it.toLongOrNull() ?: 0L }

/**
 * 數字盤：打數字、點一類，就記好了。
 * 昨天的、家裡的、想寫備註的，都在同一張卡上，不用另外打開表單；記錯了五秒內可以復原。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoneyPad(vm: LifaViewModel, accounts: List<AccountEntity>, expenseCats: List<String>, incomeCats: List<String>, txs: List<TransactionEntity>) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    var type by rememberSaveable { mutableStateOf(TxType.EXPENSE) }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var ago by rememberSaveable { mutableStateOf(0L) }
    var picked by rememberSaveable { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }
    var more by rememberSaveable { mutableStateOf(false) }
    var home by rememberSaveable { mutableStateOf(false) }
    var acc by rememberSaveable { mutableStateOf("") }
    var mood by rememberSaveable { mutableStateOf("平穩") }
    var split by rememberSaveable { mutableStateOf(true) }
    val today = TimeUtil.today()
    val day = if (picked.isNotBlank()) runCatching { LocalDate.parse(picked) }.getOrDefault(today) else today.minusDays(ago)
    val n = sumOf(amount)
    // 最近常記的排前面；不常用的照原本的順序跟在後面
    val cats = remember(txs, type, expenseCats, incomeCats) {
        val used = txs.sortedByDescending { it.at }.take(60).filter { it.type == type }.groupingBy { it.category }.eachCount()
        (if (type == TxType.INCOME) incomeCats else expenseCats).sortedByDescending { used[it] ?: 0 }
    }

    fun clear() { amount = ""; note = ""; ago = 0; picked = ""; more = false; home = false; acc = ""; mood = "平穩" }
    fun put(c: String) {
        if (n <= 0) { SoundFx.play(Cue.NOPE); LifaMessenger.banner("先打金額，再點一類", "記帳本", "wallet"); return }
        val t = type; val nt = note.trim(); val h = home; val a = acc; val md = mood; val sp = split; val d = day
        SoundFx.play(if (t == TxType.INCOME) Cue.COIN_IN else Cue.RECEIPT)
        vm.undoable("${nt.ifBlank { c }} ${GameMath.formatNt(n)}" + if (d != today) "，${d.monthValue}/${d.dayOfMonth}" else "", catIcon(c)) {
            when {
                h -> save(TransactionEntity(TimeUtil.newId("tx"), t, n, c, note = nt, at = if (d == today) TimeUtil.nowIso() else TimeUtil.startOfDayIso(d, 12), scope = "home"))
                t == TxType.INCOME -> addIncome(n, nt.ifBlank { c }, c, split = sp, accountId = if (sp) "" else a).forEach { moveTx(it, d) }
                else -> moveTx(addExpense(n, nt, c, a, md), d)
            }
        }
        val from = accounts.firstOrNull { it.id == a }
        if (t == TxType.EXPENSE && !h && from?.protectedFloor == true) LifaMessenger.say("這筆從「${from.name}」支出。這個帳戶是毛孩和生活的底線，確定是必要的就好。", who = "安全底線")
        else if (t == TxType.EXPENSE && md == "躁期衝動") LifaMessenger.ask("看到你標記了衝動時買的，誠實記下來就很好。要不要把接下來的獎勵先放進冷靜箱？", listOf("開啟冷靜鎖", "先不用"), who = "Lifa") { if (it == 0) vm.exec { vm.prefsStore.setCoolingLock(true); LifaMessenger.banner("冷靜鎖開啟了，它會陪你守住想要的未來", "冷靜箱", "lock") } }
        clear()
    }

    if (picking) DatePick(day, { picking = false }, "哪一天的？", max = today) { picked = if (it == today) "" else it.toString() }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(p.surface).padding(12.dp)) {
        SegTabs(listOf(ChipOption(TxType.EXPENSE, "花掉"), ChipOption(TxType.INCOME, "收到"), ChipOption(TxType.TRANSFER, "搬罐子")), type, { type = it })
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).defaultMinSize(minHeight = 62.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("NT\$", style = MaterialTheme.typography.titleLarge, color = p.ink3)
            Text(amount.ifBlank { "0" }, style = MaterialTheme.typography.displayMedium, color = if (amount.isBlank()) p.ink3 else p.ink, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.weight(1f).semantics { contentDescription = "金額 $n 元" })
        }
        if ('+' in amount) Text("= ${GameMath.formatNt(n)}", style = MaterialTheme.typography.titleMedium, color = p.ink2, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp))
        fun key(k: String) {
            SoundFx.play(if (k == "⌫") Cue.UNCHECK else Cue.TYPE); Haptics.tick(ctx)
            amount = when (k) {
                "⌫" -> amount.dropLast(1)
                "+" -> if (amount.isBlank() || amount.endsWith("+")) amount else "$amount+"
                else -> { val last = amount.substringAfterLast('+'); if (last.length + k.length > 7 || last.isEmpty() && k == "00") amount else if (last == "0") amount.dropLast(1) + k.trimStart('0').ifEmpty { "0" } else amount + k }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(listOf("1", "2", "3", "⌫"), listOf("4", "5", "6", "+"), listOf("7", "8", "9", "00")).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { row.forEach { k -> RoundKey(k, Modifier.weight(1f), bg = p.cream2, tall = 48) { key(k) } } } }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                RoundKey("0", Modifier.weight(1f), bg = p.cream2, tall = 48) { key("0") }
                RoundKey(when { picked.isNotBlank() -> "${day.monthValue}/${day.dayOfMonth}"; ago == 1L -> "昨天"; else -> "今天" }, Modifier.weight(1.5f), small = true, on = day != today, tall = 48) {
                    // 今天 → 昨天 → 選一天 → 今天
                    SoundFx.play(Cue.TURN)
                    if (picked.isNotBlank()) { picked = ""; ago = 0 } else if (ago == 0L) ago = 1 else { ago = 0; picking = true }
                }
                RoundKey(if (more) "收起來" else "備註…", Modifier.weight(1.5f), small = true, on = more, tall = 48) { SoundFx.play(Cue.TURN); more = !more }
            }
        }
        if (more) Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TeaField(note, { note = it }, "買了什麼", Modifier.fillMaxWidth(), background = p.cream2)
            if (type != TxType.TRANSFER) SegTabs(listOf(ChipOption("me", "我的"), ChipOption("home", "家裡的")), if (home) "home" else "me", { home = it == "home" })
            if (home && type != TxType.TRANSFER) Hint("只記下來，不會動到你的罐子，也不算進這週花的。")
            if (type == TxType.EXPENSE && !home) {
                ChoiceChipRow(listOf(ChipOption("", "平常那一罐")) + accounts.map { ChipOption(it.id, it.name) }, acc, { acc = it })
                ChoiceChipRow(listOf("平穩", "鬱期買快樂", "躁期衝動").map { ChipOption(it, spendMood(it)) }, mood, { mood = it })
            }
            if (type == TxType.INCOME && !home) {
                ToggleRow("照比例分到三個罐子", split, { split = it }, subtitle = accounts.joinToString("・") { "${it.name} ${it.ratio}%" })
                if (!split) ChoiceChipRow(accounts.map { ChipOption(it.id, it.name) }, acc, { acc = it })
            }
        }
        Spacer(Modifier.height(9.dp))
        if (type == TxType.TRANSFER) MoveRow(vm, accounts, n) { clear() }
        else {
            Hint(if (n > 0) "點一類就記好了" else "先打金額，再點一類", Modifier.padding(start = 6.dp, bottom = 7.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                cats.forEach { c ->
                    Row(
                        Modifier.defaultMinSize(minHeight = 50.dp).clip(RoundedCornerShape(25.dp)).background(if (n > 0) p.mix(p.star, 0.34f) else p.cream2).clickable(role = Role.Button) { put(c) }.padding(start = 11.dp, end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) { LifaIcon(catIcon(c), null, size = 26.dp); Spacer(Modifier.width(8.dp)); Text(c, style = MaterialTheme.typography.titleMedium, color = if (n > 0) p.ink else p.ink2) }
                }
            }
        }
    }
}

@Composable
private fun MoveRow(vm: LifaViewModel, accounts: List<AccountEntity>, n: Long, onDone: () -> Unit) {
    var from by rememberSaveable { mutableStateOf("") }
    var to by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Hint("從"); ChoiceChipRow(accounts.map { ChipOption(it.id, it.name) }, from, { from = it })
        Hint("到"); ChoiceChipRow(accounts.map { ChipOption(it.id, it.name) }, to, { to = it })
        NookButton("搬過去", {
            val a = from; val b = to
            SoundFx.play(Cue.JAR)
            vm.undoable("搬了 ${GameMath.formatNt(n)} 到${accounts.firstOrNull { it.id == b }?.name.orEmpty()}", "jar") { transfer(a, b, n, "搬罐子") }
            from = ""; to = ""; onDone()
        }, Modifier.fillMaxWidth().padding(top = 6.dp), kind = ButtonKind.LEAF, icon = "check", enabled = n > 0 && from.isNotBlank() && to.isNotBlank() && from != to)
    }
}

// ───────────────────────────── 固定支出 ─────────────────────────────

/** 固定支出一筆一筆列：幾號、多少錢、這個月繳了沒。三天前會出現在「今天」。 */
@Composable
fun BillsCard(vm: LifaViewModel, accounts: List<AccountEntity>, cats: List<String>) {
    val p = LifaTheme.colors
    val today = TimeUtil.today()
    val bills = vm.recs(Rec.BILL).sortedBy { BillMath.next(it, today) }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    Column {
        SectionHeader("固定支出") {
            NookButton("加一筆", { edit = RecordEntity(TimeUtil.newId("bl"), Rec.BILL, at = TimeUtil.nowIso()).with("day" to "5", "cat" to (cats.firstOrNull { "帳單" in it } ?: "帳單")) }, kind = ButtonKind.GHOST, icon = "plus", small = true)
        }
        if (bills.isEmpty()) Hint("手機費、房租、訂閱，一筆一筆列出來。要繳的前三天會出現在「今天」，「這週還能花」也會算得準。", Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
        else Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(34.dp)).background(p.surface).padding(8.dp)) {
            bills.forEach { b ->
                val done = BillMath.paid(b, today)
                val left = BillMath.days(b, today)
                Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 60.dp).clip(RoundedCornerShape(28.dp)).clickable(role = Role.Button) { edit = b }.padding(start = 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon(b.tag.ifBlank { "mail" }, null, size = 30.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(b.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Hint("每月 ${BillMath.dayOf(b)} 號・" + when { b.state == "off" -> "先停著"; done -> BillMath.next(b, today).let { "下一次 ${it.monthValue}/${it.dayOfMonth}" }; left < 0 -> "過了 ${-left} 天，有空再繳"; left == 0L -> "今天"; else -> "還有 $left 天" })
                    }
                    Text(GameMath.formatNt(b.num.toLong()), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(end = 10.dp))
                    if (b.state != "off") TickRing(done && left > BillMath.AHEAD, b.title) { SoundFx.play(if (done) Cue.UNCHECK else Cue.RECEIPT); vm.undoable(if (done) "「${b.title}」還沒繳" else "繳了「${b.title}」", "mail") { billPay(b.id) } }
                }
            }
            val sum = bills.filter { it.state != "off" }.sumOf { it.num.toLong() }
            Text("一個月 ${GameMath.formatNt(sum)}，這個月還有 ${GameMath.formatNt(BillMath.left(bills, today))} 沒繳", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
        }
    }
    edit?.let { b ->
        val new = bills.none { it.id == b.id }
        CrudSheet(
            if (new) "加一筆固定支出" else "改這一筆",
            listOf(
                FieldSpec.Text("title", "是什麼", required = true, placeholder = "例如：手機費"), FieldSpec.Number("num", "多少錢", max = 9_999_999.0), FieldSpec.Number("day", "每月幾號", min = 1.0, max = 31.0, hint = "寫 31 的話，小月會算最後一天"),
                FieldSpec.Pick("cat", "記在哪一類", cats.map { Option(it, it) }), FieldSpec.Pick("acc", "從哪一罐出", listOf(Option("", "平常那一罐")) + accounts.map { Option(it.id, it.name) }), FieldSpec.Toggle("off", "先停著"),
            ),
            mapOf("title" to b.title, "num" to b.num, "day" to BillMath.dayOf(b), "cat" to b.d("cat"), "acc" to b.refId, "off" to (b.state == "off")), onDismiss = { edit = null }, icon = "mail", isNew = new,
            onSave = { v ->
                val t = v.str("title").trim()
                // 新加的、這個月的日子已經過了，就從下個月開始算
                val from = if (new && v.int("day") < today.dayOfMonth) BillMath.ym(today) else b.d("last")
                vm.save(b.with("day" to v.int("day").coerceIn(1, 31).toString(), "cat" to v.str("cat"), "last" to from).copy(title = t, num = v.int("num").toDouble(), refId = v.str("acc"), tag = catIcon(t).takeIf { it != "wallet" } ?: catIcon(v.str("cat")), state = if (v["off"] == true) "off" else "", updatedAt = TimeUtil.nowIso()), t); null
            },
            onDelete = if (new) null else ({ vm.delete(b) }),
        )
    }
}
