// File: app/src/main/java/app/everley/lifaos/ui/screens/life/LedgerScreen.kt
package app.everley.lifaos.ui.screens.life

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import app.everley.lifaos.data.repository.sealBounty
import app.everley.lifaos.data.repository.acceptBounty
import app.everley.lifaos.data.repository.setBountyStage
import app.everley.lifaos.data.repository.receiveDeposit
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.dashedBorder
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.AddTile
import app.everley.lifaos.ui.components.SegTabs
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.AccountEntity
import app.everley.lifaos.data.local.entity.TransactionEntity
import app.everley.lifaos.data.local.entity.TxType
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.addExpense
import app.everley.lifaos.data.repository.addIncome
import app.everley.lifaos.data.repository.transfer
import app.everley.lifaos.ui.components.BigNumber
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChartLegend
import app.everley.lifaos.ui.components.ChartSlice
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.DonutChart
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.ToggleRow
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.long
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import app.everley.lifaos.data.local.entity.LedgerCategoryEntity

private val EXPENSE_CATS = listOf("飲食", "毛孩", "交通", "生活用品", "創作用品", "娛樂", "醫療", "帳單", "其他支出")
private val INCOME_CATS = listOf("委託收入", "賣貨便", "duidui", "其他收入")
private val MOODS = listOf("平穩", "鬱期買快樂", "躁期衝動")
private val SLICE_COLORS = listOf("#56BA5A", "#8B9DF2", "#FDC0C7", "#F7A48B", "#81F1F7", "#FFD66B", "#B8A7E8", "#C48D3F", "#7FCBEA")

/**
 * 記帳本：三個帳戶（生存底線受保護）、收入自動依比例分配、支出圓餅圖。
 * 商城兌換花的台幣會核對這裡的「可用餘額」。
 */
@Composable
fun LedgerScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    val accounts = vm.rows("accounts") { it.accountDao().observeAll() }
    val txs = vm.rows("transactions") { it.transactionDao().observeAll() }
    var type by rememberSaveable { mutableStateOf(TxType.EXPENSE) }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var cat by rememberSaveable { mutableStateOf(EXPENSE_CATS.first()) }
    var acc by rememberSaveable { mutableStateOf("") }
    var toAcc by rememberSaveable { mutableStateOf("") }
    var mood by rememberSaveable { mutableStateOf(MOODS.first()) }
    var split by rememberSaveable { mutableStateOf(true) }
    var editTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var editAcc by remember { mutableStateOf<AccountEntity?>(null) }
    var newAcc by remember { mutableStateOf(false) }
    val accName = accounts.associate { it.id to it.name }
    val monthStart = TimeUtil.monthStart()
    val cats = vm.rows("ledgerCats") { it.ledgerCategoryDao().observeAll() }
    val expenseCats = cats.filter { it.kind == "expense" }.sortedBy { it.sortOrder }.map { it.name }.ifEmpty { EXPENSE_CATS }
    val incomeCats = cats.filter { it.kind == "income" }.sortedBy { it.sortOrder }.map { it.name }.ifEmpty { INCOME_CATS }
    var seg by rememberSaveable { mutableStateOf("log") }
    var editLimit by remember { mutableStateOf(false) }
    val bounties = vm.rows("bounties") { it.bountyDao().observeAll() }
    var editCat by remember { mutableStateOf<LedgerCategoryEntity?>(null) }
    LaunchedEffect(expenseCats, incomeCats, type) { if (type != TxType.TRANSFER && cat !in (if (type == TxType.INCOME) incomeCats else expenseCats)) cat = (if (type == TxType.INCOME) incomeCats else expenseCats).first() }

    var q by rememberSaveable { mutableStateOf("") }
    var fType by rememberSaveable { mutableStateOf("all") }
    var fMood by rememberSaveable { mutableStateOf("all") }
    var logging by rememberSaveable { mutableStateOf(false) }
    val rules by vm.rules.collectAsStateWithLifecycle()
    val pct = accounts.sumOf { it.ratio }
    val budgetNow by vm.budget.collectAsStateWithLifecycle()
    var home by rememberSaveable { mutableStateOf(false) }
    var fScope by rememberSaveable { mutableStateOf("all") }
    val spentBy = remember(txs) { txs.filter { it.scope != "home" && it.type == TxType.EXPENSE && (TimeUtil.dateOf(it.at) ?: monthStart.minusDays(1)) >= monthStart }.groupBy { it.accountId }.mapValues { e -> e.value.sumOf { it.amount } } }

    ScreenList {
        item {
            LifaCard(accent = p.star) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("目前可用資產", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.weight(1f))
                    NookButton("校正", { accounts.firstOrNull { !it.protectedFloor }?.let { editAcc = it } }, kind = ButtonKind.GHOST, icon = "edit", small = true)
                }
                BigNumber(GameMath.formatNt(ledger.total))
                Text("不含底線帳戶 ${GameMath.formatNt(ledger.available)}　本月收入 ${GameMath.formatNt(ledger.monthIncome)}・支出 ${GameMath.formatNt(ledger.monthExpense)}", style = MaterialTheme.typography.bodySmall, color = p.ink2)
            }
        }
        item(key = "safe") { SafeSpendCard(vm) }
        item(key = "home_money") { HomeMoneyCard(ledger.homeExpense) { seg = "log"; fScope = "home" } }
        item { SectionHeader("我的小罐子") { Text("分配 $pct%", style = MaterialTheme.typography.labelMedium, color = if (pct == 100) p.ink3 else p.coral) } }
        item {
            Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                accounts.forEach { a -> JarTile(a, ledger.balances[a.id] ?: 0L, spentBy[a.id] ?: 0L) { editAcc = a } }
                Box(Modifier.size(84.dp, 168.dp).dashedBorder(p.line2, 26.dp).clip(RoundedCornerShape(26.dp)).clickable { newAcc = true }, contentAlignment = Alignment.Center) { LifaIcon("plus", "新增帳戶", size = 26.dp, tint = p.ink3) }
            }
        }
        item(key = "jars_hint") { JarsHint(vm, accounts) }
        item { app.everley.lifaos.ui.screens.shop.BudgetCard(vm) }
        item { SegTabs(listOf(ChipOption("log", "收支"), ChipOption("detail", "圖表"), ChipOption("comm", "接案"), ChipOption("cats", "分類")), seg, { seg = it }, Modifier.padding(top = 4.dp)) }
        if (seg == "log") item { NookButton(if (logging) "收起記帳卡" else "記一筆", { logging = !logging }, Modifier.fillMaxWidth(), kind = if (logging) ButtonKind.GHOST else ButtonKind.PRIMARY, icon = if (logging) "x" else "plus", big = !logging) }
        if (seg == "log" && !logging) item(key = "receipt") { ReceiptCard(vm, expenseCats) }
        if (seg == "log" && logging) item {
            LifaCard {
                ChoiceChipRow(listOf(ChipOption(TxType.EXPENSE, "支出", "wallet"), ChipOption(TxType.INCOME, "收入", "bells"), ChipOption(TxType.TRANSFER, "轉帳", "refresh")), type, {
                    type = it; cat = if (it == TxType.INCOME) incomeCats.first() else expenseCats.first()
                })
                OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() }.take(9) }, Modifier.fillMaxWidth(), label = { Text("金額（台幣）") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("備註") }, singleLine = true)
                if (type != TxType.TRANSFER) SegTabs(listOf(ChipOption("me", "我的"), ChipOption("home", "家裡的")), if (home) "home" else "me", { home = it == "home" }, Modifier.padding(vertical = 8.dp))
                if (home && type != TxType.TRANSFER) Hint("只記下來，不會動到你的罐子，也不算進這週花的。")
                when (type) {
                    TxType.TRANSFER -> {
                        Hint("從", Modifier.padding(top = 6.dp))
                        ChoiceChipRow(accounts.map { ChipOption(it.id, it.name) }, acc, { acc = it })
                        Hint("到")
                        ChoiceChipRow(accounts.map { ChipOption(it.id, it.name) }, toAcc, { toAcc = it })
                    }
                    TxType.INCOME -> {
                        ChoiceChipRow(incomeCats.map { ChipOption(it, it) }, cat, { cat = it })
                        ToggleRow("依比例分到三個帳戶", split, { split = it }, subtitle = accounts.joinToString("・") { "${it.name} ${it.ratio}%" })
                        if (!split) ChoiceChipRow(accounts.map { ChipOption(it.id, it.name) }, acc, { acc = it })
                    }
                    else -> {
                        ChoiceChipRow(expenseCats.map { ChipOption(it, it) }, cat, { cat = it })
                        ChoiceChipRow(listOf(ChipOption("", "預設帳戶")) + accounts.map { ChipOption(it.id, it.name) }, acc, { acc = it })
                        ChoiceChipRow(MOODS.map { ChipOption(it, it) }, mood, { mood = it })
                        Hint("情緒標籤只是幫你看見模式，沒有對錯。")
                    }
                }
                Spacer(Modifier.height(8.dp))
                NookButton("記下來", {
                    val n = amount.toLongOrNull() ?: 0L
                    if (n <= 0) { app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.NOPE); LifaMessenger.banner("先填金額", "記帳本", "wallet"); return@NookButton }
                    app.everley.lifaos.audio.SoundFx.play(when (type) { TxType.TRANSFER -> app.everley.lifaos.audio.Cue.JAR; TxType.INCOME -> app.everley.lifaos.audio.Cue.COIN_IN; else -> app.everley.lifaos.audio.Cue.RECEIPT })
                    val t = type; val c = cat; val a = acc; val to = toAcc; val md = mood; val sp = split; val nt = note.trim()
                    if (home && t != TxType.TRANSFER) {
                        vm.exec { save(TransactionEntity(TimeUtil.newId("tx"), t, n, c, note = nt, at = TimeUtil.nowIso(), scope = "home")); LifaMessenger.banner("家裡的 ${GameMath.formatNt(n)}・$c", "記帳本", "home") }
                    } else when (t) {
                        TxType.TRANSFER -> if (a.isBlank() || to.isBlank() || a == to) { LifaMessenger.banner("選好「從」和「到」兩個不同的帳戶", "記帳本", "wallet"); return@NookButton }
                            else vm.exec { transfer(a, to, n, nt.ifBlank { "轉帳" }); LifaMessenger.banner("轉帳 ${GameMath.formatNt(n)}", "記帳本", "refresh") }
                        TxType.INCOME -> vm.exec { addIncome(n, nt.ifBlank { c }, c, split = sp, accountId = if (sp) "" else a); LifaMessenger.banner("收入 ${GameMath.formatNt(n)} 入帳", "記帳本", "bells") }
                        else -> vm.exec { addExpense(n, nt, c, a, md); LifaMessenger.banner("記下 ${GameMath.formatNt(n)}・$c", "記帳本", "wallet") }.also {
                            val from = accounts.firstOrNull { x -> x.id == a }
                            if (from?.protectedFloor == true) LifaMessenger.say("這筆從「${from.name}」支出。這個帳戶是毛孩和生活的底線，確定是必要的就好，不用自責。", who = "安全底線")
                            else if (md == "躁期衝動") LifaMessenger.ask("看到你標記了躁期衝動。沒關係，誠實記下來就很棒。要不要把接下來的獎勵先放進冷靜箱？", listOf("開啟冷靜鎖", "先不用"), who = "Lifa") { k -> if (k == 0) vm.exec { vm.prefsStore.setCoolingLock(true); LifaMessenger.banner("冷靜鎖開啟了，它會陪你守住想要的未來", "冷靜箱", "lock") } }
                        }
                    }
                    amount = ""; note = ""; logging = false
                }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check")
            }
        }
        if (seg == "cats") {
            item { AddHeader("支出分類 ${expenseCats.size}", { editCat = LedgerCategoryEntity(id = TimeUtil.newId("lc"), kind = "expense", name = "", sortOrder = cats.size) }) }
            item { CatChips(cats.filter { it.kind == "expense" }) { editCat = it } }
            item { AddHeader("收入分類 ${incomeCats.size}", { editCat = LedgerCategoryEntity(id = TimeUtil.newId("lc"), kind = "income", name = "", sortOrder = cats.size) }) }
            item { CatChips(cats.filter { it.kind == "income" }) { editCat = it } }
            if (cats.isEmpty()) item { Hint("目前用內建分類。新增一個就會改用你自己的清單。") }
            item {
                LifaCard {
                    Row { Text("每週支出警戒線", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); Text(GameMath.formatNt(rules.weeklySpendLimitTwd.toLong()), style = MaterialTheme.typography.titleMedium, color = p.ink) }
                    Row(Modifier.padding(top = 4.dp)) { Text("每週獎勵預算", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); Text(budgetNow.let { b -> if (b.limit < 0) "不限制" else if (b.freeOnly) "免費獎勵週" else GameMath.formatNt(b.limit.toLong()) + if (b.byIncome) "（跟著收入）" else "" }, style = MaterialTheme.typography.titleMedium, color = p.ink) }
                    NookButton("調整警戒線", { editLimit = true }, Modifier.padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "sliders", small = true)
                }
            }
        }
        if (seg == "comm") commissionSection(vm, bounties, onNew = { scope.open("bounty") })
        if (seg == "detail") {
            item { DailyChart(txs.filter { it.scope != "home" }, rules.weeklySpendLimitTwd / 7.0) }
            item { MoodSpendCard(txs.filter { it.scope != "home" }, monthStart) }
        }
        if (seg == "detail" && ledger.expenseByCategory.isNotEmpty()) {
            item { SectionHeader("這個月花在哪裡") }
            item {
                val slices = ledger.expenseByCategory.entries.sortedByDescending { it.value }.mapIndexed { i, e -> ChartSlice(e.key, e.value.toDouble(), hexColor(SLICE_COLORS[i % SLICE_COLORS.size])) }
                LifaCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DonutChart(slices, Modifier.size(140.dp), centerTop = "本月", centerBottom = GameMath.formatNt(ledger.monthExpense))
                        Spacer(Modifier.width(12.dp))
                        ChartLegend(slices, Modifier.weight(1f)) { GameMath.formatNt(it.toLong()) }
                    }
                }
            }
        }
        if (seg == "log") {
            val kw = q.trim()
            val list = txs.filter { t -> (fScope == "all" || t.scope == fScope) && (fType == "all" || t.type == fType) && (fMood == "all" || t.mood == fMood) && (kw.isEmpty() || t.note.contains(kw, true) || t.category.contains(kw, true) || t.tags.any { it.contains(kw, true) }) }.sortedByDescending { it.at }.take(200)
            item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), placeholder = { Text("搜尋備註、分類、標籤…") }, singleLine = true, shape = RoundedCornerShape(28.dp), leadingIcon = { LifaIcon("search", null, size = 20.dp, tint = p.ink3) }) }
            item { ChoiceChipRow(listOf(ChipOption("all", "全部"), ChipOption(TxType.EXPENSE, "支出"), ChipOption(TxType.INCOME, "收入"), ChipOption(TxType.TRANSFER, "轉帳")), fType, { fType = it }) }
            item { ChoiceChipRow(listOf(ChipOption("all", "我的和家裡的"), ChipOption("me", "我的"), ChipOption("home", "家裡的", "home")), fScope, { fScope = it }) }
            item { ChoiceChipRow(listOf(ChipOption("all", "所有情緒")) + MOODS.map { ChipOption(it, it) }, fMood, { fMood = it }) }
            if (list.isEmpty()) item { EmptyState(if (txs.isEmpty()) "還沒有紀錄。也可以在首頁快速輸入「奶茶 65」。" else "沒有符合的紀錄。", icon = "search") }
            list.groupBy { TimeUtil.dateOf(it.at) }.forEach { (d, day) ->
                item(key = "d_$d") {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp)) {
                        Text(d?.let { "${it.monthValue} 月 ${it.dayOfMonth} 日" } ?: "", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.weight(1f))
                        val out = day.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
                        if (out > 0) Text("−${GameMath.formatNt(out)}", style = MaterialTheme.typography.labelMedium, color = p.ink3)
                    }
                }
                day.forEach { t ->
                    item(key = t.id) {
                        val sign = when (t.type) { TxType.INCOME -> "+"; TxType.EXPENSE -> "−"; else -> "⇄" }
                        val moodTag = if (t.type == TxType.EXPENSE && t.mood.isNotBlank() && t.mood != "平穩") "・${t.mood}" else ""
                        ListRow(
                            t.note.ifBlank { t.category }, subtitle = "${t.category}・${if (t.scope == "home") "家裡的錢" else accName[t.accountId] ?: "未指定"}" + (if (t.type == TxType.TRANSFER) " → ${accName[t.toAccountId] ?: ""}" else "") + moodTag,
                            icon = when { t.type == TxType.INCOME -> "download"; t.type == TxType.TRANSFER -> "refresh"; Regex("毛孩|貓砂|飼料").containsMatchIn(t.category + t.note) -> "paw"; Regex("飲|食|餐|茶").containsMatchIn(t.category) -> "coffee"; else -> "bag" },
                            iconTint = when (t.type) { TxType.INCOME -> p.leaf; TxType.TRANSFER -> p.indigo; else -> p.wood }, onClick = { editTx = t },
                            trailing = { Text("$sign${GameMath.formatNt(t.amount)}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = if (t.type == TxType.INCOME) p.inkOf(p.leaf) else p.ink) },
                        )
                    }
                }
            }
        }
        item { Column(Modifier.fillMaxWidth()) { Hint("刪除或修改明細，帳戶餘額會跟著重算。") } }
    }

    editTx?.let { t ->
        CrudSheet(
            title = "編輯明細",
            fields = listOf(
                FieldSpec.Number("amount", "金額", max = 1_000_000_000.0), FieldSpec.Text("note", "備註"),
                FieldSpec.Pick("category", "分類", (if (t.type == TxType.INCOME) incomeCats else expenseCats).let { l -> if (t.category in l || t.category.isBlank()) l else l + t.category }.map { Option(it, it) }), FieldSpec.Pick("accountId", "帳戶", accounts.map { Option(it.id, it.name) }),
                FieldSpec.Date("date", "日期"), FieldSpec.Pick("mood", "當下情緒", MOODS.map { Option(it, it) }), FieldSpec.Lines("tags", "標籤", hint = "一行一個標籤"),
            ),
            initial = mapOf("amount" to t.amount, "note" to t.note, "category" to t.category, "accountId" to t.accountId, "date" to (TimeUtil.dateOf(t.at)?.toString() ?: TimeUtil.todayKey()), "mood" to t.mood, "tags" to t.tags),
            onDismiss = { editTx = null }, icon = "wallet", isNew = false,
            onSave = { v ->
                val d = runCatching { java.time.LocalDate.parse(v.str("date")) }.getOrNull()
                val at = if (d != null && d != TimeUtil.dateOf(t.at)) TimeUtil.startOfDayIso(d) else t.at
                vm.save(t.copy(amount = v.long("amount").coerceAtLeast(0), note = v.str("note"), category = v.str("category"), accountId = v.str("accountId"), at = at, mood = v.str("mood").ifBlank { "平穩" }, tags = v.list("tags"))); null
            },
            onDelete = { vm.delete(t) },
        )
    }
    if (editLimit) CrudSheet(
        title = "財務保護設定",
        fields = listOf(FieldSpec.Number("budget", "每週獎勵預算（台幣，0＝不限制）", max = 100_000.0), FieldSpec.Number("limit", "每週支出警戒線（台幣）", max = 1_000_000.0), FieldSpec.Number("ratio", "達到幾 % 自動啟動冷靜提醒", min = 50.0, max = 100.0), FieldSpec.Number("hours", "預設冷靜小時數", min = 1.0, max = 720.0)),
        initial = mapOf("budget" to rules.weeklyBudgetTwd, "limit" to rules.weeklySpendLimitTwd, "ratio" to (rules.autoCoolRatio * 100).toInt(), "hours" to rules.defaultCoolingHours),
        onDismiss = { editLimit = false }, icon = "shield", isNew = false,
        onSave = { v -> vm.save(rules.copy(weeklyBudgetTwd = v.int("budget"), weeklySpendLimitTwd = v.int("limit"), autoCoolRatio = v.int("ratio") / 100.0, defaultCoolingHours = v.int("hours").coerceAtLeast(1)), "財務保護設定"); null },
    )
    editCat?.let { c ->
        CrudSheet(
            title = if (c.name.isBlank()) "新增分類" else "編輯分類",
            fields = listOf(FieldSpec.Text("name", "分類名稱", required = true), FieldSpec.Pick("kind", "類型", listOf(Option("expense", "支出"), Option("income", "收入")))),
            initial = mapOf("name" to c.name, "kind" to c.kind), onDismiss = { editCat = null }, icon = "tag", isNew = c.name.isBlank(),
            note = "改名不會改到以前的明細。",
            onSave = { v -> vm.save(c.copy(name = v.str("name").trim(), kind = v.str("kind").ifBlank { "expense" }), v.str("name").trim()); null },
            onDelete = if (c.name.isBlank()) null else ({ vm.delete(c) }),
        )
    }
    if (newAcc || editAcc != null) {
        val base = editAcc ?: AccountEntity(id = TimeUtil.newId("acc"), name = "")
        CrudSheet(
            title = if (editAcc == null) "新增帳戶" else "編輯帳戶",
            fields = listOf(
                FieldSpec.Text("name", "帳戶名稱", required = true), FieldSpec.Number("ratio", "收入分配比例（%）", max = 100.0),
                FieldSpec.Number("openingBalance", "起始餘額", min = -1_000_000_000.0, max = 1_000_000_000.0), FieldSpec.Number("goalTwd", "目標金額", max = 1_000_000_000.0),
                FieldSpec.Toggle("protectedFloor", "生存底線（不算進可用餘額）"), FieldSpec.ColorPick("colorHex", "顏色"),
            ),
            initial = mapOf("name" to base.name, "ratio" to base.ratio, "openingBalance" to base.openingBalance, "goalTwd" to base.goalTwd, "protectedFloor" to base.protectedFloor, "colorHex" to base.colorHex),
            onDismiss = { newAcc = false; editAcc = null }, icon = "wallet", isNew = editAcc == null,
            note = "三個帳戶的比例加起來最好是 100%。",
            onSave = { v -> vm.save(base.copy(name = v.str("name").trim(), ratio = v.int("ratio"), openingBalance = v.long("openingBalance"), goalTwd = v.long("goalTwd"), protectedFloor = v.bool("protectedFloor"), colorHex = v.str("colorHex").ifBlank { base.colorHex }), v.str("name").trim()); null },
            onDelete = editAcc?.let { e -> { vm.delete(e) } },
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CatChips(list: List<LedgerCategoryEntity>, onEdit: (LedgerCategoryEntity) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        list.sortedBy { it.sortOrder }.forEach { c -> app.everley.lifaos.ui.components.PillToggle(c.name, false, { onEdit(c) }, icon = "tag") }
    }
}

/** 帳戶卡：名稱、餘額、分配比例與本月已用。底線帳戶多一個小鎖。 */

/** 近 14 天每日支出，虛線是每日安全額。 */
@Composable
private fun DailyChart(txs: List<TransactionEntity>, daily: Double) {
    val p = LifaTheme.colors
    val today = TimeUtil.today()
    val sums = remember(txs) { val m = txs.filter { it.type == TxType.EXPENSE }.groupBy { TimeUtil.dateOf(it.at) }; (13 downTo 0).map { i -> today.minusDays(i.toLong()).let { d -> d to (m[d]?.sumOf { it.amount } ?: 0L) } } }
    val max = maxOf(daily * 1.3, sums.maxOf { it.second }.toDouble(), 1.0)
    LifaCard {
        Row { Text("近 14 天每日支出", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); Hint("虛線＝每日安全額 ${GameMath.formatNt(daily.toLong())}") }
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(120.dp).padding(top = 12.dp)) {
            val bw = size.width / 14
            sums.forEachIndexed { i, (_, v) ->
                val h = (v / max * size.height).toFloat()
                if (v > 0) drawRoundRect(if (v > daily) p.sakura else p.mint, androidx.compose.ui.geometry.Offset(i * bw + bw * 0.15f, size.height - h), androidx.compose.ui.geometry.Size(bw * 0.7f, h), androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()))
            }
            val y = size.height - (daily / max * size.height).toFloat()
            drawLine(p.wood, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), 2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(14f, 12f)))
            drawLine(p.line2, androidx.compose.ui.geometry.Offset(0f, size.height), androidx.compose.ui.geometry.Offset(size.width, size.height), 2.dp.toPx())
        }
        Row(Modifier.fillMaxWidth()) { sums.forEachIndexed { i, (d, _) -> Text(if (i % 2 == 1) "${d.dayOfMonth}" else "", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
    }
}

@Composable
private fun MoodSpendCard(txs: List<TransactionEntity>, monthStart: java.time.LocalDate) {
    val p = LifaTheme.colors
    val month = txs.filter { it.type == TxType.EXPENSE && (TimeUtil.dateOf(it.at) ?: monthStart.minusDays(1)) >= monthStart }
    val total = month.sumOf { it.amount }.coerceAtLeast(1)
    LifaCard {
        Text("情緒消費觀察", style = MaterialTheme.typography.titleMedium, color = p.ink)
        MOODS.forEachIndexed { i, m ->
            val v = month.filter { it.mood == m }.sumOf { it.amount }
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(m, style = MaterialTheme.typography.labelMedium, color = p.ink, modifier = Modifier.width(82.dp))
                LifaProgressBar(v.toFloat() / total, Modifier.weight(1f), color = listOf(p.leaf, p.ice, p.indigo)[i % 3], height = 8.dp)
                Text(GameMath.formatNt(v), style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.width(76.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
        }
        Hint("只是觀察，不是評分。看見了，就已經在照顧自己。", Modifier.padding(top = 8.dp))
    }
}

/** 接案帳本：和公會木板是同一份委託，這裡專注在收款與進度。 */
private fun androidx.compose.foundation.lazy.LazyListScope.commissionSection(vm: app.everley.lifaos.ui.LifaViewModel, list: List<app.everley.lifaos.data.local.entity.BountyEntity>, onNew: () -> Unit) {
    val open = list.filter { it.sealedAt.isBlank() && it.priceTwd > 0 }
    item(key = "comm_sum") {
        val p = LifaTheme.colors
        LifaCard(accent = p.wood) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("待收款", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                Text(GameMath.formatNt(open.sumOf { it.priceTwd - if (it.depositPaid) it.depositTwd else 0L }), style = MaterialTheme.typography.titleLarge.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.inkOf(p.wood))
            }
        }
    }
    if (open.isEmpty()) item(key = "comm_empty") { EmptyState("還沒有進行中的委託。", icon = "brush") }
    open.forEach { b ->
        item(key = "comm_" + b.id) {
            val p = LifaTheme.colors
            val flow = app.everley.lifaos.data.local.entity.BountyStage.flow
            val i = flow.indexOf(b.stage).coerceAtLeast(0)
            LifaCard {
                Text(b.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                Hint(listOf(b.client, b.platform, "交稿 ${b.due.ifBlank { "未定" }}").filter { it.isNotBlank() }.joinToString("・"))
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { flow.indices.forEach { k -> Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(if (k <= i) p.wood else p.line2)) } }
                Row { Text(app.everley.lifaos.data.local.entity.BountyStage.label(b.stage), style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.weight(1f)); Text("總價 ${GameMath.formatNt(b.priceTwd)}", style = MaterialTheme.typography.labelLarge, color = p.ink) }
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (b.depositTwd > 0) TagChip("定金 ${GameMath.formatNt(b.depositTwd)} ${if (b.depositPaid) "已收" else "未收"}", accent = if (b.depositPaid) p.leaf else null)
                    TagChip("尾款 ${GameMath.formatNt(b.priceTwd - b.depositTwd)} 未收")
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (b.depositTwd > 0 && !b.depositPaid) NookButton("定金入帳", { vm.exec { val n = receiveDeposit(b.id); if (n > 0) LifaMessenger.banner("${GameMath.formatNt(n)} 入帳了！你的作品正在養活你和毛孩們。", "接案帳本", "wallet") } }, kind = ButtonKind.LEAF, icon = "download", small = true)
                    if (i < flow.size - 2) NookButton("推進到「${app.everley.lifaos.data.local.entity.BountyStage.label(flow[i + 1])}」", { val next = flow[i + 1]; vm.exec { if (i == 0) acceptBounty(b.id) else setBountyStage(b.id, next) } }, kind = ButtonKind.GHOST, icon = "chev", small = true)
                    if (i >= 1) NookButton("尾款入帳", { vm.act("${b.title} 交件", "seal", popup = true, title = "入帳了！") { sealBounty(b.id) } }, kind = ButtonKind.STAR, icon = "seal", small = true)
                }
            }
        }
    }
    item(key = "comm_add") { AddTile("到公會木板新增委託", onNew) }
}
