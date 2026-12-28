// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/QuoteSheet.kt
package app.everley.lifaos.ui.screens.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.ui.screens.care.pdfOf
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField

/** 一行：名稱、數量、單價（台幣） */
class QLine(val name: String, val n: Int, val price: Long) { fun raw() = "${name.replace("|", " ")}|$n|$price" }
fun qLines(s: String) = s.lines().mapNotNull { l -> val a = l.split('|'); if (a.size == 3) QLine(a[0], a[1].toIntOrNull() ?: 1, a[2].toLongOrNull() ?: 0) else null }

private class Cur(val id: String, val sign: String, val name: String, val dec: Int)
private val CURS = listOf(Cur("TWD", "NT$", "台幣", 0), Cur("USD", "US$", "美元", 2), Cur("GBP", "£", "英鎊", 2))
private val READY = listOf("頭像" to 600L, "半身" to 1200L, "全身" to 2200L, "Q 版" to 800L, "角色設計" to 3500L, "多一個角色" to 1200L, "簡單背景" to 500L, "完整背景" to 1500L, "商用授權" to 1500L, "趕件" to 800L)
private val USES = listOf("個人收藏與頭像使用", "小量商用（500 份以內）", "完整商用授權", "買斷")
private val USES_EN = listOf("Personal use and icons", "Small commercial use (up to 500 copies)", "Full commercial licence", "Full buyout")

/** 報價單／收款單：勾項目就算好，排成一張可以傳出去的單子。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuoteSheet(vm: LifaViewModel, b: BountyEntity, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val snap = rememberSnapper(); val player by vm.player.collectAsStateWithLifecycle()
    val r = vm.recs("quote").firstOrNull { it.refId == b.id } ?: RecordEntity("qt_${b.id}", "quote", b.title, if (b.priceTwd > 0) QLine(b.title, 1, b.priceTwd).raw() else "", refId = b.id, at = TimeUtil.nowIso(), data = remember { FormMemory.get("quote").mapValues { "${it.value ?: ""}" } })
    val desk = vm.recs("meta").firstOrNull { it.id == "desk" } ?: RecordEntity("desk", "meta")
    var lines by remember(r.id) { mutableStateOf(qLines(r.body)) }; var cur by remember(r.id) { mutableStateOf(r.d("cur").ifBlank { "TWD" }) }; var bill by remember(r.id) { mutableStateOf(r.state == "bill") }; var use by remember(r.id) { mutableIntStateOf(r.d("use").toIntOrNull() ?: 0) }; var rev by remember(r.id) { mutableIntStateOf(r.d("rev").toIntOrNull() ?: 2) }; var half by remember(r.id) { mutableStateOf(r.d("half") != "0") }; var en by remember(r.id) { mutableStateOf(r.d("en") == "1") }; var off by remember(r.id) { mutableIntStateOf(r.d("off").toIntOrNull() ?: 0) }; var note by remember(r.id) { mutableStateOf(r.d("note")) }
    var name by remember { mutableStateOf("") }; var price by remember { mutableStateOf("") }; var pay by remember(desk.d("pay")) { mutableStateOf(desk.d("pay")) }
    val c = CURS.first { it.id == cur }; val rate = desk.d("rate_$cur").toDoubleOrNull() ?: if (cur == "USD") 32.0 else if (cur == "GBP") 42.0 else 1.0
    val sum = lines.sumOf { it.n * it.price }; val total = (sum - off).coerceAtLeast(0); val dep = if (half) (total / 2) else 0
    fun m(v: Long): String = if (c.id == "TWD") GameMath.formatNt(v) else c.sign + "%,.2f".format(v / rate)
    fun keep() { FormMemory.put("quote", mapOf("cur" to cur, "use" to "$use", "rev" to "$rev", "half" to if (half) "1" else "0", "en" to if (en) "1" else "0")); vm.save(r.copy(body = lines.joinToString("\n") { it.raw() }, num = total.toDouble(), state = if (bill) "bill" else "", updatedAt = TimeUtil.nowIso()).with("cur" to cur, "use" to "$use", "rev" to "$rev", "half" to if (half) "1" else "0", "en" to if (en) "1" else "", "off" to "$off", "note" to note)) }
    val ink = Color(0xFF4A3A2C); val soft = Color(0xFF86725E); fun t(zh: String, e: String) = if (en) e else zh
    Dialog({ keep(); onClose() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(p.isDark)
        Column(Modifier.fillMaxSize().background(p.paper).statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "返回", { keep(); onClose() }); Text(if (bill) "收款單" else "報價單", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp)) }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SegTabs(listOf(ChipOption("q", "報價單", "scroll"), ChipOption("b", "收款單", "wallet")), if (bill) "b" else "q", { bill = it == "b" })
                Column(Modifier.clip(RoundedCornerShape(18.dp)).snap(snap).fillMaxWidth().background(Color(0xFFFFFDF4)).padding(22.dp)) {
                    Row { Column(Modifier.weight(1f)) { Text(t(if (bill) "收款單" else "報價單", if (bill) "Invoice" else "Quotation"), style = MaterialTheme.typography.headlineMedium, color = ink); Text(player.signature.ifBlank { player.nickname }, style = MaterialTheme.typography.titleMedium, color = soft) }; Column(horizontalAlignment = Alignment.End) { Text("No. ${b.id.takeLast(6).uppercase()}", style = MaterialTheme.typography.labelMedium, color = soft); Text(TimeUtil.todayKey(), style = MaterialTheme.typography.labelMedium, color = soft) } }
                    Text(t("給 ", "For ") + b.client.ifBlank { t("委託人", "the client") }, style = MaterialTheme.typography.bodyLarge, color = ink, modifier = Modifier.padding(top = 14.dp)); Text(b.title, style = MaterialTheme.typography.titleMedium, color = ink)
                    Spacer(Modifier.height(10.dp))
                    lines.forEach { l -> Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { Text(l.name + if (l.n > 1) " × ${l.n}" else "", style = MaterialTheme.typography.bodyLarge, color = ink, modifier = Modifier.weight(1f)); Text(m(l.n * l.price), style = MaterialTheme.typography.bodyLarge, color = ink) }; Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE7DCC6))) }
                    @Composable fun row(a: String, v: String, big: Boolean = false) = Row(Modifier.fillMaxWidth().padding(top = 8.dp)) { Text(a, style = if (big) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, color = if (big) ink else soft, modifier = Modifier.weight(1f)); Text(v, style = if (big) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyMedium, color = ink) }
                    if (off > 0) row(t("折讓", "Discount"), "−" + m(off.toLong()))
                    row(t("總計", "Total"), m(total), true)
                    if (half) { row(t("訂金（開始前）", "Deposit (before start)"), m(dep) + if (b.depositPaid) t("　已收", "  paid") else ""); row(t("尾款（交件前）", "Balance (before delivery)"), m(total - dep)) }
                    Text(t("說明", "Terms"), style = MaterialTheme.typography.titleSmall, color = ink, modifier = Modifier.padding(top = 16.dp))
                    (listOf(t("使用範圍：${USES[use]}", "Usage: ${USES_EN[use]}"), t("包含 $rev 次修改，之後每次另計", "Includes $rev round(s) of changes; further changes are charged separately"), if (b.due.isNotBlank()) t("預計交件：${b.due}", "Estimated delivery: ${b.due}") else "", t("開始後取消，訂金不退；草稿完成後取消，另收已完成的部分", "Deposits are non-refundable once work begins; work completed after the sketch stage is billed"), t("作品著作權屬於作者，不可用於 AI 訓練", "The artist keeps the copyright; the artwork may not be used for AI training")) + note.lines()).filter { it.isNotBlank() }.forEach { Text("・$it", style = MaterialTheme.typography.bodySmall, color = ink, modifier = Modifier.padding(top = 3.dp)) }
                    if (bill && pay.isNotBlank()) { Text(t("付款方式", "Payment"), style = MaterialTheme.typography.titleSmall, color = ink, modifier = Modifier.padding(top = 14.dp)); Text(pay, style = MaterialTheme.typography.bodyMedium, color = ink) }
                }
                LifaCard {
                    Text("項目", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("點一下加進去，金額可以改", Modifier.padding(bottom = 8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { READY.forEach { (n, v) -> val mine = desk.d("qp_$n").toLongOrNull() ?: v; Chip("$n $mine", false, { SoundFx.play(Cue.BASKET); val i = lines.indexOfFirst { it.name == n }; lines = if (i >= 0) lines.mapIndexed { k, l -> if (k == i) QLine(l.name, l.n + 1, l.price) else l } else lines + QLine(n, 1, mine) }) } }
                    lines.forEachIndexed { i, l ->
                        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(l.name, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f)); TeaField(if (l.price == 0L) "" else "${l.price}", { v -> val n = v.filter { it.isDigit() }.take(8).toLongOrNull() ?: 0; lines = lines.mapIndexed { k, x -> if (k == i) QLine(x.name, x.n, n) else x }; if (READY.any { it.first == l.name }) vm.save(desk.with("qp_${l.name}" to "$n")) }, "金額", Modifier.width(96.dp))
                            IconCircleButton("minus", "少一個", { lines = if (l.n > 1) lines.mapIndexed { k, x -> if (k == i) QLine(x.name, x.n - 1, x.price) else x } else lines.filterIndexed { k, _ -> k != i } }, size = 38.dp, background = p.surface2); Text("${l.n}", style = MaterialTheme.typography.titleSmall, color = p.ink)
                        }
                    }
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { TeaField(name, { name = it }, "自己寫一項", Modifier.weight(1f)); TeaField(price, { price = it.filter { c -> c.isDigit() } }, "金額", Modifier.width(90.dp)); IconCircleButton("plus", "加進去", { if (name.isNotBlank()) { lines = lines + QLine(name.trim(), 1, price.toLongOrNull() ?: 0); name = ""; price = "" } }, size = 42.dp) }
                    Stepper(off, { off = it }, Modifier.fillMaxWidth().padding(top = 10.dp), max = 99_999, step = 50, label = "折讓")
                }
                LifaCard {
                    SegTabs(CURS.map { ChipOption(it.id, it.name) }, cur, { cur = it }); if (cur != "TWD") { var rt by remember(cur) { mutableStateOf("%.2f".format(rate)) }; Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text("1 ${c.name}等於幾元台幣", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f)); TeaField(rt, { rt = it.filter { x -> x.isDigit() || x == '.' }.take(7); rt.toDoubleOrNull()?.takeIf { it > 0 }?.let { v -> vm.save(desk.with("rate_$cur" to "$v")) } }, "匯率", Modifier.width(96.dp)) }; Hint("匯率自己填，今天的牌價看銀行。") }
                    ToggleRow("英文版", en, { en = it }, icon = "globe"); ToggleRow("分訂金和尾款", half, { half = it }, icon = "wallet"); Stepper(rev, { rev = it }, Modifier.fillMaxWidth(), max = 10, label = "包含修改次數")
                    Text("使用範圍", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)); FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { USES.forEachIndexed { i, n -> Chip(n, use == i, { use = i }) } }
                    TeaField(note, { note = it }, "想補充的說明（一行一條）", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 2)
                    if (bill) { TeaField(pay, { pay = it; vm.save(desk.with("pay" to it)) }, "怎麼付款，例如：賣貨便連結、duidui 帳號", Modifier.fillMaxWidth().padding(top = 8.dp), lines = 2); Hint("這段會記在手機裡，下次自動帶出來。帳號請只傳給信得過的人。") }
                }
                NookButton("把總價寫回委託", { vm.save(b.copy(priceTwd = total, depositTwd = if (b.depositPaid) b.depositTwd else dep, updatedAt = TimeUtil.nowIso())); keep(); LifaMessenger.banner("委託的價錢改成 ${GameMath.formatNt(total)}", "接案", "wallet") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "check", enabled = total > 0 && total != b.priceTwd)
                Spacer(Modifier.height(6.dp))
            }
            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val nm = "${if (bill) "收款單" else "報價單"}_${b.title}"
                NookButton("圖片", { keep(); co.launch { snap.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, nm), "image/png", nm) } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image")
                NookButton("PDF", { keep(); co.launch { snap.bitmap()?.let { ShareOut.send(ctx, pdfOf(ctx, listOf(it), "$nm.pdf"), "application/pdf", nm) } } }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "scroll")
            }
        }
    }
}
