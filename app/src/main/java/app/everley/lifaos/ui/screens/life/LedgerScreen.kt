// File: app/src/main/java/app/everley/lifaos/ui/screens/life/LedgerScreen.kt
package app.everley.lifaos.ui.screens.life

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
    var editCat by remember { mutableStateOf<LedgerCategoryEntity?>(null) }
    LaunchedEffect(expenseCats, incomeCats, type) { if (type != TxType.TRANSFER && cat !in (if (type == TxType.INCOME) incomeCats else expenseCats)) cat = (if (type == TxType.INCOME) incomeCats else expenseCats).first() }

    ScreenList {
        item {
            LifaCard(accent = p.leaf) {
                Text("可用餘額（不含生存底線）", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                BigNumber(GameMath.formatNt(ledger.available))
                Text("總資產 ${GameMath.formatNt(ledger.total)}・本週支出 ${GameMath.formatNt(ledger.weekExpense)}", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                Text("本月收入 ${GameMath.formatNt(ledger.monthIncome)}・本月支出 ${GameMath.formatNt(ledger.monthExpense)}", style = MaterialTheme.typography.bodySmall, color = p.ink2)
            }
        }
        item { ChoiceChipRow(listOf(ChipOption("log", "記一筆", "edit"), ChipOption("accounts", "帳戶與分類", "wallet"), ChipOption("detail", "明細與分析", "chart")), seg, { seg = it }) }
        if (seg == "log") item {
            LifaCard {
                ChoiceChipRow(listOf(ChipOption(TxType.EXPENSE, "支出", "wallet"), ChipOption(TxType.INCOME, "收入", "bells"), ChipOption(TxType.TRANSFER, "轉帳", "refresh")), type, {
                    type = it; cat = if (it == TxType.INCOME) incomeCats.first() else expenseCats.first()
                })
                OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() }.take(9) }, Modifier.fillMaxWidth(), label = { Text("金額（台幣）") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("備註") }, singleLine = true)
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
                    if (n <= 0) { LifaMessenger.banner("先填金額", "記帳本", "wallet"); return@NookButton }
                    val t = type; val c = cat; val a = acc; val to = toAcc; val md = mood; val sp = split; val nt = note.trim()
                    when (t) {
                        TxType.TRANSFER -> if (a.isBlank() || to.isBlank() || a == to) { LifaMessenger.banner("選好「從」和「到」兩個不同的帳戶", "記帳本", "wallet"); return@NookButton }
                            else vm.exec { transfer(a, to, n, nt.ifBlank { "轉帳" }); LifaMessenger.banner("轉帳 ${GameMath.formatNt(n)}", "記帳本", "refresh") }
                        TxType.INCOME -> vm.exec { addIncome(n, nt.ifBlank { c }, c, split = sp, accountId = if (sp) "" else a); LifaMessenger.banner("收入 ${GameMath.formatNt(n)} 入帳", "記帳本", "bells") }
                        else -> vm.exec { addExpense(n, nt, c, a, md); LifaMessenger.banner("記下 ${GameMath.formatNt(n)}・$c", "記帳本", "wallet") }
                    }
                    amount = ""; note = ""
                }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check")
            }
        }
        if (seg == "accounts") item { AddHeader("帳戶", { newAcc = true }) }
        if (seg == "accounts") accounts.forEach { a ->
            item(key = a.id) {
                val bal = ledger.balances[a.id] ?: 0L
                Column {
                ListRow(
                    a.name + if (a.protectedFloor) "（生存底線）" else "", subtitle = "分配 ${a.ratio}%" + if (a.goalTwd > 0) "・目標 ${GameMath.formatNt(a.goalTwd)}" else "",
                    icon = "wallet", iconTint = hexColor(a.colorHex), onClick = { editAcc = a },
                    trailing = { Text(GameMath.formatNt(bal), style = MaterialTheme.typography.titleMedium, color = p.ink) },
                )
                if (a.goalTwd > 0) LifaProgressBar((bal.toFloat() / a.goalTwd).coerceIn(0f, 1f), Modifier.padding(horizontal = 14.dp, vertical = 4.dp), color = hexColor(a.colorHex), height = 6.dp)
                }
            }
        }
        if (seg == "accounts") {
            item { AddHeader("支出分類 ${expenseCats.size}", { editCat = LedgerCategoryEntity(id = TimeUtil.newId("lc"), kind = "expense", name = "", sortOrder = cats.size) }) }
            item { CatChips(cats.filter { it.kind == "expense" }) { editCat = it } }
            item { AddHeader("收入分類 ${incomeCats.size}", { editCat = LedgerCategoryEntity(id = TimeUtil.newId("lc"), kind = "income", name = "", sortOrder = cats.size) }) }
            item { CatChips(cats.filter { it.kind == "income" }) { editCat = it } }
            if (cats.isEmpty()) item { Hint("目前用內建分類。新增一個就會改用你自己的清單。") }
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
        val month = txs.filter { (TimeUtil.dateOf(it.at) ?: monthStart.minusDays(1)) >= monthStart }.sortedByDescending { it.at }
        item { SectionHeader("本月明細 ${month.size}") }
        if (month.isEmpty()) item { Hint("這個月還沒有紀錄。也可以在首頁快速輸入「奶茶 65」。") }
        month.take(if (seg == "detail") 200 else 8).forEach { t ->
            item(key = t.id) {
                val sign = when (t.type) { TxType.INCOME -> "+"; TxType.EXPENSE -> "−"; else -> "⇄" }
                ListRow(
                    t.note.ifBlank { t.category }, subtitle = "${TimeUtil.friendly(t.at)}・${t.category}・${accName[t.accountId] ?: "未指定"}" + if (t.type == TxType.TRANSFER) " → ${accName[t.toAccountId] ?: ""}" else "",
                    icon = when (t.type) { TxType.INCOME -> "bells"; TxType.EXPENSE -> "wallet"; else -> "refresh" }, iconTint = if (t.type == TxType.INCOME) p.leaf else p.wood,
                    onClick = { editTx = t },
                    trailing = { Text("$sign${GameMath.formatNt(t.amount)}", style = MaterialTheme.typography.labelLarge, color = if (t.type == TxType.INCOME) p.inkOf(p.leaf) else p.ink) },
                )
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
                FieldSpec.Date("date", "日期"),
            ),
            initial = mapOf("amount" to t.amount, "note" to t.note, "category" to t.category, "accountId" to t.accountId, "date" to (TimeUtil.dateOf(t.at)?.toString() ?: TimeUtil.todayKey())),
            onDismiss = { editTx = null }, icon = "wallet", isNew = false,
            onSave = { v ->
                val d = runCatching { java.time.LocalDate.parse(v.str("date")) }.getOrNull()
                val at = if (d != null && d != TimeUtil.dateOf(t.at)) TimeUtil.startOfDayIso(d) else t.at
                vm.save(t.copy(amount = v.long("amount").coerceAtLeast(0), note = v.str("note"), category = v.str("category"), accountId = v.str("accountId"), at = at)); null
            },
            onDelete = { vm.delete(t) },
        )
    }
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
