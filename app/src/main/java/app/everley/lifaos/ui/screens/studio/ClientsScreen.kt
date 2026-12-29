// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/ClientsScreen.kt
package app.everley.lifaos.ui.screens.studio

import app.everley.lifaos.data.repository.real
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
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField

private class Client(val name: String, val card: RecordEntity?, val jobs: List<BountyEntity>, val buys: List<RecordEntity>) { val sum: Double get() = jobs.filter { it.sealedAt.isNotBlank() }.sumOf { it.priceTwd }.toDouble() + buys.sumOf { app.everley.lifaos.data.content.Adopt.total(it) }; val last: String get() = (jobs.map { it.updatedAt } + buys.map { it.updatedAt.ifBlank { it.at } }).maxOrNull().orEmpty() }

/** 客戶：從委託和賣出的設計自己長出來，再補上喜好和怎麼付款。 */
@Composable
fun ClientsScreen(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val jobs = vm.rows("bounties") { it.bountyDao().observeAll() }.filter { it.real }; val cards = vm.recs("client"); val designs = vm.recs(Rec.DESIGN).filter { it.state == "賣出" && it.d("buyer").isNotBlank() }
    var q by rememberSaveable { mutableStateOf("") }; var open by rememberSaveable { mutableStateOf("") }; var edit by remember { mutableStateOf<RecordEntity?>(null) }
    val all = remember(jobs, cards, designs) { (cards.map { it.title } + jobs.map { it.client.trim() } + designs.map { it.d("buyer").trim() }).filter { it.isNotBlank() && it != "自己" }.distinctBy { it.lowercase() }.map { n -> Client(n, cards.firstOrNull { it.title.equals(n, true) }, jobs.filter { it.client.trim().equals(n, true) }, designs.filter { it.d("buyer").trim().equals(n, true) }) }.sortedWith(compareByDescending<Client> { it.card?.fav == true }.thenByDescending { it.last }) }
    val l = all.filter { q.isBlank() || q.trim().lowercase() in (it.name + it.card?.body.orEmpty() + it.card?.d("where").orEmpty()).lowercase() }
    ScreenList {
        item(key = "q") { TeaField(q, { q = it }, "找客戶、喜好、平台", Modifier.fillMaxWidth()) }
        if (l.isEmpty()) item(key = "none") { EmptyState(if (q.isBlank()) "委託寫上委託人，這裡就會自己長出名片。" else "沒有找到。", icon = "person", starter = "client", action = { NookButton("先寫一位", { edit = RecordEntity(TimeUtil.newId("cl"), "client", at = TimeUtil.nowIso()) }, kind = ButtonKind.SOFT, icon = "plus") }) }
        l.forEach { c ->
            item(key = "c_" + c.name) {
                val on = open == c.name; val k = c.card
                LifaCard(onClick = { open = if (on) "" else c.name; SoundFx.play(if (on) Cue.FOLD_CLOSE else Cue.FOLD_OPEN) }, menu = listOf(QuickItem("編輯名片", "edit", p.star) { edit = k ?: RecordEntity(TimeUtil.newId("cl"), "client", c.name, at = TimeUtil.nowIso()) })) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).clip(CircleShape).background(p.mix(p.wood, 0.4f)), contentAlignment = Alignment.Center) { Text(app.everley.lifaos.ui.i18n.Lang.t(c.name).take(1).uppercase(), style = MaterialTheme.typography.titleLarge, color = p.ink) }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(c.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(listOf(k?.d("where").orEmpty(), if (c.jobs.isNotEmpty()) "委託 ${c.jobs.size} 件" else "", if (c.buys.isNotEmpty()) "買過 ${c.buys.size} 隻設計" else "").filter { it.isNotBlank() }.joinToString("・")) }
                        if (c.sum > 0) Text(GameMath.formatNt(c.sum.toLong()), style = MaterialTheme.typography.titleSmall, color = p.inkOf(p.leaf))
                    }
                    AnimatedVisibility(on) {
                        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("喜歡" to k?.body.orEmpty(), "付款" to k?.d("pay").orEmpty(), "聯絡" to k?.d("contact").orEmpty(), "要注意" to k?.d("care").orEmpty()).filter { it.second.isNotBlank() }.forEach { (a, b) -> Row { Text(a, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.width(56.dp)); Text(b, style = MaterialTheme.typography.bodyMedium, color = p.ink) } }
                            val given = k?.d("gift")?.toIntOrNull() ?: 0; val reach = (c.buys.size + c.jobs.count { it.sealedAt.isNotBlank() }) / 3
                            if (reach > given) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.mix(p.sakura, 0.3f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("gift", null, size = 26.dp); Text("第 ${reach * 3} 件了，可以送一張小贈圖。不送也沒關係。", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 10.dp)); NookButton("送了", { vm.save((k ?: RecordEntity(TimeUtil.newId("cl"), "client", c.name, at = TimeUtil.nowIso())).with("gift" to "$reach").copy(updatedAt = TimeUtil.nowIso())) }, kind = ButtonKind.SOFT, small = true) }
                            c.jobs.sortedByDescending { it.updatedAt }.take(6).forEach { b -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.surface2).clickable { scope.open("bounty/${b.id}") }.padding(12.dp)) { Text(b.title, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f)); Text(if (b.sealedAt.isNotBlank()) "結案" else BountyStage.label(b.stage), style = MaterialTheme.typography.labelMedium, color = p.ink2) } }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(if (k == null) "補名片" else "編輯", { edit = k ?: RecordEntity(TimeUtil.newId("cl"), "client", c.name, at = TimeUtil.nowIso()) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "edit", small = true); NookButton("新的委託", { vm.save(BountyEntity(TimeUtil.newId("bt"), "給${c.name}的新委託", c.name, platform = k?.d("where").orEmpty(), updatedAt = TimeUtil.nowIso())); scope.open("bounty") }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "plus", small = true) }
                        }
                    }
                }
            }
        }
        if (l.isNotEmpty()) item(key = "add") { AddTile("加一位客戶", { edit = RecordEntity(TimeUtil.newId("cl"), "client", at = TimeUtil.nowIso()) }) }
    }
    edit?.let { c -> val new = cards.none { it.id == c.id }
        CrudSheet(if (new) "客戶名片" else "編輯名片", listOf(FieldSpec.Text("title", "怎麼稱呼", required = true), FieldSpec.Text("where", "從哪裡來", placeholder = "賣貨便、duidui、Instagram……"), FieldSpec.Text("contact", "聯絡方式"), FieldSpec.Text("pay", "怎麼付款"), FieldSpec.Text("body", "喜歡什麼", multiline = true, placeholder = "顏色、題材、之前說過的話"), FieldSpec.Text("care", "要注意的", multiline = true, placeholder = "例如：回覆比較慢、要先給草稿"), FieldSpec.Toggle("fav", "常合作")),
            mapOf("title" to c.title, "where" to c.d("where"), "contact" to c.d("contact"), "pay" to c.d("pay"), "body" to c.body, "care" to c.d("care"), "fav" to c.fav), { edit = null },
            { v -> val n = v.str("title").trim(); if (cards.any { it.id != c.id && it.title.equals(n, true) }) "已經有這位了" else { if (!new && c.title != n) jobs.filter { it.client.trim().equals(c.title, true) }.forEach { b -> vm.save(b.copy(client = n)) }; vm.save(c.copy(title = n, body = v.str("body"), fav = v.bool("fav"), updatedAt = TimeUtil.nowIso()).with("where" to v.str("where"), "contact" to v.str("contact"), "pay" to v.str("pay"), "care" to v.str("care"))); null } }, icon = "person", form = "client", recall = setOf("where", "pay"), isNew = new, onDelete = if (new) null else ({ vm.delete(c) })) }
}

/** 收入：從結案的委託和賣出的設計算，不用另外記。 */
@Composable
fun IncomeScreen(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; val jobs = vm.rows("bounties") { it.bountyDao().observeAll() }.filter { it.real }; val extras = vm.recs(Rec.COMMX).associateBy { it.id }; val designs = vm.recs(Rec.DESIGN).filter { it.state == "賣出" && it.num2 > 0 && app.everley.lifaos.data.repository.Sell.step(it) in setOf(app.everley.lifaos.data.repository.Sell.PAID, app.everley.lifaos.data.repository.Sell.SENT) }
    class In(val day: java.time.LocalDate, val name: String, val kind: String, val from: String, val who: String, val sum: Double, val hours: Double)
    val all = remember(jobs, designs, extras) { (jobs.filter { it.sealedAt.isNotBlank() && it.priceTwd > 0 }.mapNotNull { b -> TimeUtil.dateOf(b.sealedAt)?.let { d -> In(d, b.title, when (b.kind) { "adopt" -> "設計"; "species" -> "物種"; "creative" -> "創作"; else -> "委託" }, b.platform, b.client, b.priceTwd.toDouble(), extras["cx_${b.id}"]?.num ?: 0.0) } } + designs.mapNotNull { d -> TimeUtil.dateOf(d.d("paidAt").ifBlank { d.d("soldAt") }.ifBlank { d.updatedAt.ifBlank { d.at } })?.let { t -> In(t, app.everley.lifaos.data.content.Adopt.name(d), "設計", d.d("pay"), d.d("buyer"), app.everley.lifaos.data.content.Adopt.total(d), d.num) } }).sortedByDescending { it.day } }
    val now = TimeUtil.today(); var year by rememberSaveable { mutableIntStateOf(now.year) }; val l = all.filter { it.day.year == year }; val years = (all.map { it.day.year } + now.year).distinct().sortedDescending(); val owed = jobs.filter { it.sealedAt.isBlank() && it.stage != BountyStage.POSTED }.sumOf { (it.priceTwd - if (it.depositPaid) it.depositTwd else 0).coerceAtLeast(0) }
    ScreenList {
        if (years.size > 1) item(key = "y") { ChoiceChipRow(years.map { ChipOption("$it", "$it 年") }, "$year", { year = it.toInt() }) }
        item(key = "sum") {
            LifaCard(accent = p.leaf) {
                Text("$year 年收入", style = MaterialTheme.typography.labelLarge, color = p.ink2); BigNumber(GameMath.formatNt(l.sumOf { it.sum }.toLong()))
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { TagChip("${l.size} 件", icon = "seal", accent = p.wood); val h = l.filter { it.hours > 0 }; if (h.isNotEmpty()) TagChip("每小時約 ${GameMath.formatNt((h.sumOf { it.sum } / h.sumOf { it.hours }).toLong())}", icon = "timer", accent = p.star); if (owed > 0) TagChip("還會進來 ${GameMath.formatNt(owed)}", icon = "hourglass", accent = p.ice) }
            }
        }
        if (l.isEmpty()) item(key = "none") { EmptyState("結案的委託和賣出的設計會自己排在這裡。", icon = "chart") }
        else {
            item(key = "bars") { LifaCard { Text("每個月", style = MaterialTheme.typography.titleMedium, color = p.ink); BarChart((1..12).map { m -> BarDatum("$m", l.filter { it.day.monthValue == m }.sumOf { it.sum }) }, Modifier.padding(top = 10.dp), color = p.leaf) } }
            fun group(t: String, key: (In) -> String) = l.groupBy { key(it).ifBlank { "沒寫" } }.map { (k, v) -> Triple(k, v.sumOf { it.sum }, v) }.sortedByDescending { it.second }.take(6).let { t to it }
            listOf(group("哪一種") { it.kind }, group("從哪裡來") { it.from }).forEach { (t, g) -> if (g.size > 1 || t == "哪一種") item(key = t) { LifaCard { Text(t, style = MaterialTheme.typography.titleMedium, color = p.ink); g.forEach { (k, s, v) -> val h = v.filter { it.hours > 0 }; Column(Modifier.padding(top = 10.dp)) { Row { Text(k, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f)); Text(GameMath.formatNt(s.toLong()) + if (h.isNotEmpty()) "・時薪 ${(h.sumOf { it.sum } / h.sumOf { it.hours }).toInt()}" else "", style = MaterialTheme.typography.labelMedium, color = p.ink2) }; LifaProgressBar((s / g.first().second).toFloat(), Modifier.padding(top = 4.dp), color = p.leaf, height = 8.dp) } } } } }
            item(key = "csv") { NookButton("匯出成表格（CSV）", { val f = ShareOut.file(ctx, "收入_$year.csv"); f.writeText("\uFEFF日期,名稱,類型,來源,客戶,金額,時數\n" + l.joinToString("\n") { i -> listOf("${i.day}", i.name, i.kind, i.from, i.who, "${i.sum.toLong()}", "%.1f".format(i.hours)).joinToString(",") { c -> "\"" + c.replace("\"", "\"\"") + "\"" } }); ShareOut.send(ctx, f, "text/csv", "收入表") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "scroll") }
            item(key = "lh") { SectionHeader("明細") }
            l.take(60).forEachIndexed { i, x -> item(key = "i$i") { ListRow(x.name, subtitle = listOf("${x.day.monthValue}/${x.day.dayOfMonth}", x.kind, x.who).filter { it.isNotBlank() }.joinToString("・"), icon = "seal", iconTint = p.wood, trailing = { Text(GameMath.formatNt(x.sum.toLong()), style = MaterialTheme.typography.titleSmall, color = p.inkOf(p.leaf)) }) } }
        }
    }
}
