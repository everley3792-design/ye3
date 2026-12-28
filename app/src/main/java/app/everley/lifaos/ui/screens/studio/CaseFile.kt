// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/CaseFile.kt
package app.everley.lifaos.ui.screens.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.*
import app.everley.lifaos.net.*
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Lang
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.growth.SayButton
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.ui.screens.academy.BackHead
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.i18n.cut
import java.time.LocalDate

const val CASEFILE = "of_case"   // id cf_委託：data：需求單的每一格、ok 對方確認的日期、est 估幾小時、檢查 c_、r0～r2 結案、like say show 客人的回答
const val REVISE = "of_rev"      // 一次修改：refId 委託、title 對方要改什麼、body 怎麼處理、state done、tag in 包含 out 另計

@Composable
internal fun CaseFileDialog(vm: LifaViewModel, id: String, onClose: () -> Unit) {
    val p = LifaTheme.colors
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { BarsTone(p.isDark); Box(Modifier.fillMaxSize().background(p.paper).statusBarsPadding().navigationBarsPadding().imePadding()) { CaseFilePage(vm, id, onClose) } }
}

/** 專案夾：一件委託從問清楚到結案，全部放在同一個地方。 */
@Composable
internal fun CaseFilePage(vm: LifaViewModel, id: String, onBack: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val b = vm.rows("bounties") { it.bountyDao().observeAll() }.firstOrNull { it.id == id }; val r = vm.recs(CASEFILE).firstOrNull { it.id == "cf_$id" } ?: RecordEntity("cf_$id", CASEFILE, refId = id, at = TimeUtil.nowIso()); val revs = vm.recs(REVISE).filter { it.refId == id }.sortedBy { it.at }; val x = vm.recs(Rec.COMMX).firstOrNull { it.id == "cx_$id" }; val st = Of.step(vm.recs(Of.STEP), id); var tab by rememberSaveable(id) { mutableStateOf("brief") }; var en by rememberSaveable { mutableStateOf(false) }
    if (b == null) { ScreenList { item(key = "h") { BackHead("專案夾", onBack) } }; return }
    fun keep(vararg kv: Pair<String, String>) { vm.save(r.with(*kv).copy(title = b.title, updatedAt = TimeUtil.nowIso())) }
    fun copy(t: String, what: String) { ShareOut.copy(ctx, t, what); SoundFx.play(Cue.SAVE) }
    val full = Brief.qs.filter { r.d(it.id).isNotBlank() }; val miss = Brief.qs - full.toSet(); val max = x?.d("revMax")?.toIntOrNull() ?: 2; val hours = maxOf(x?.num ?: 0.0, Of.min(st) / 60); val est = r.d("est").toDoubleOrNull() ?: 0.0; val due = runCatching { LocalDate.parse(b.due.take(10)) }.getOrNull()
    val lang: @Composable () -> Unit = { Chip(if (en) "English" else "中文", false, { en = !en; SoundFx.play(Cue.TAP) }, icon = "globe") }
    ScreenList {
        item(key = "h") { BackHead(b.title, onBack) { lang() } }
        item(key = "no") { Hint("案號 ${CaseNo.of(b)}" + (if (b.client.isNotBlank()) "・${b.client}" else "") + (if (b.priceTwd > 0) "・${GameMath.formatNt(b.priceTwd)}" else "") + if (due != null) "・${due.monthValue}/${due.dayOfMonth} 交" else "", Modifier.padding(start = 8.dp)) }
        item(key = "tab") { SegTabs(listOf(ChipOption("brief", "需求", "list", miss.size), ChipOption("run", "進度", "brush"), ChipOption("send", "交件", "gift"), ChipOption("end", "結案", "flag")), tab, { tab = it }) }
        when (tab) {
            "brief" -> {
                item(key = "sum") { LifaCard(accent = if (r.d("ok").isNotBlank()) p.leaf else p.star) { Text(if (r.d("ok").isNotBlank()) "${r.d("ok").drop(5).replace("-", "/")} 對方確認過了" else if (miss.isEmpty()) "都問清楚了，傳給對方確認" else "還有 ${miss.size} 件沒問清楚", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("確認過的需求單，是之後談修改的依據。", Modifier.padding(top = 2.dp))
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (miss.isNotEmpty()) NookButton("複製問題", { copy(Brief.askAll(miss, en), "問題") }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "copy"); if (full.isNotEmpty()) NookButton("複製確認信", { copy(Brief.confirm(b.title, full.map { it to r.d(it.id) }, en), "確認信") }, Modifier.weight(1f), kind = if (miss.isEmpty()) ButtonKind.LEAF else ButtonKind.SOFT, icon = "scroll") }
                    if (full.size >= 5) NookButton(if (r.d("ok").isBlank()) "對方說可以" else "取消確認", { keep("ok" to if (r.d("ok").isBlank()) TimeUtil.todayKey() else ""); SoundFx.play(Cue.STAMP) }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = if (r.d("ok").isBlank()) ButtonKind.STAR else ButtonKind.GHOST, icon = "check", small = r.d("ok").isNotBlank()) } }
                Brief.qs.forEach { q -> item(key = q.id) { var t by rememberDraft("cf:$id:${q.id}", r.d(q.id)); LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { Text(q.zh, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); if (r.d(q.id).isNotBlank() && t.trim() == r.d(q.id)) LifaIcon("check", "寫好了", size = 20.dp, tint = p.leaf) }
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { TeaField(t, { t = it }, q.hint, Modifier.weight(1f), background = p.surface2); if (t.trim() != r.d(q.id)) { Spacer(Modifier.width(8.dp)); IconCircleButton("check", "記下${q.zh}", { keep(q.id to t.trim()); Drafts.clear("cf:$id:${q.id}"); SoundFx.play(Cue.SAVE) }, size = 44.dp, background = p.leaf, tint = Color.White) } } } } }
            }
            "run" -> {
                item(key = "time") { LifaCard(accent = if (est > 0 && hours > est) p.coral else p.leaf) { Row { Column(Modifier.weight(1f)) { Hint("估"); Text(if (est > 0) "%.1f 小時".format(est) else "還沒估", style = MaterialTheme.typography.headlineSmall, fontFamily = Fredoka, color = p.ink) }; Column(Modifier.weight(1f)) { Hint("實際"); Text("%.1f 小時".format(hours), style = MaterialTheme.typography.headlineSmall, fontFamily = Fredoka, color = p.ink) }; Column(Modifier.weight(1f)) { Hint("時薪"); Text(if (hours > 0.2 && b.priceTwd > 0) GameMath.formatNt((b.priceTwd / hours).toLong()) else "—", style = MaterialTheme.typography.headlineSmall, fontFamily = Fredoka, color = p.ink) } }
                    if (est > 0) LifaProgressBar((hours / est).toFloat().coerceIn(0f, 1f), Modifier.padding(top = 12.dp), color = if (hours > est) p.coral else p.leaf); Stepper((est * 2).toInt(), { keep("est" to "${it / 2.0}") }, Modifier.fillMaxWidth().padding(top = 10.dp), min = 0, max = 400, label = "估幾個半小時")
                    if (est > 0 && hours > est) Hint("比估的多了 %.1f 小時。下一件同類型的，從 %.0f 小時開始估。".format(hours - est, hours), Modifier.padding(top = 6.dp)) } }
                if (due != null) item(key = "plan") { val d = TimeUtil.today(); LifaCard { Text("從交件日倒推", style = MaterialTheme.typography.titleMedium, color = p.ink); listOf(Triple(due.minusDays(7), "草稿給對方確認", "ok2"), Triple(due.minusDays(3), "完稿", "ok3"), Triple(due.minusDays(1), "交件前檢查", ""), Triple(due, "交件", "")).forEach { (at, t, k) -> val ok = k.isNotBlank() && st.d(k).isNotBlank(); val left = TimeUtil.daysBetween(d, at).toInt(); Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (ok) "check" else "calendar", null, size = 20.dp, tint = if (ok) p.leaf else p.ink3); Text("${at.monthValue}/${at.dayOfMonth}　$t", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp)); if (!ok) Hint(when { left < 0 -> "可以往後挪"; left == 0 -> "今天"; else -> "還有 $left 天" }) } } } }
                item(key = "steps") { LifaCard { Text("六步各花多久", style = MaterialTheme.typography.titleMedium, color = p.ink); Office.steps.forEachIndexed { i, (n, _) -> val m = st.d("m$i").toDoubleOrNull() ?: 0.0; val top = Office.steps.indices.maxOf { st.d("m$it").toDoubleOrNull() ?: 0.0 }.coerceAtLeast(1.0); Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(n, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.width(52.dp)); LifaProgressBar((m / top).toFloat(), Modifier.weight(1f), color = if (st.d("s$i").isNotBlank()) p.leaf else p.star, height = 10.dp); Text(if (m >= 60) "%.1f 時".format(m / 60) else "${m.toInt()} 分", style = MaterialTheme.typography.labelLarge, color = p.ink2, textAlign = TextAlign.End, modifier = Modifier.width(62.dp)) } }; Hint("在「製作」裡按著做，時間會自己記在這裡。", Modifier.padding(top = 8.dp)) } }
                item(key = "rh") { AddHeader("修改紀錄 ${revs.size}／$max", { tab = "run"; vm.save(RecordEntity(TimeUtil.newId("rv"), REVISE, refId = id, at = TimeUtil.nowIso(), tag = if (revs.size < max) "in" else "out")) }) }
                if (revs.isEmpty()) item(key = "r0") { Hint("對方每提一次修改就記一筆。說好 $max 次，超過的會標成另計。", Modifier.padding(horizontal = 8.dp)) }
                revs.forEachIndexed { i, v -> item(key = v.id) { var t by rememberDraft("rv:${v.id}", v.title); var a by rememberDraft("rva:${v.id}", v.body); LifaCard(accent = if (v.state == "done") p.leaf else if (v.tag == "out") p.coral else null, menu = listOf(QuickItem("刪掉", "trash") { vm.delete(v) })) { Row(verticalAlignment = Alignment.CenterVertically) { Text("第 ${i + 1} 次　${TimeUtil.friendly(v.at)}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); Chip(if (v.tag == "out") "另計" else "包含", false, { vm.save(v.copy(tag = if (v.tag == "out") "in" else "out")) }) }
                    TeaField(t, { t = it }, "對方想改什麼", Modifier.fillMaxWidth().padding(top = 8.dp), lines = 2, background = p.surface2); TeaField(a, { a = it }, "怎麼處理的", Modifier.fillMaxWidth().padding(top = 8.dp), background = p.surface2)
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("記下", { vm.save(v.copy(title = t.trim(), body = a.trim(), updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.SAVE) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "check", small = true, enabled = t.trim() != v.title || a.trim() != v.body); NookButton(if (v.state == "done") "改回處理中" else "改好了", { vm.save(v.copy(title = t.trim(), body = a.trim(), state = if (v.state == "done") "" else "done", updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.STAMP) }, Modifier.weight(1f), kind = if (v.state == "done") ButtonKind.GHOST else ButtonKind.LEAF, icon = "check", small = true) } } } }
            }
            "send" -> {
                val auto = listOf("需求單對方確認過" to r.d("ok").isNotBlank(), "修改都處理完了" to revs.none { it.state != "done" }, "尾款收到了" to (b.finalPaid || b.priceTwd in 1..b.depositTwd && b.depositPaid)); val man = Brief.checks.map { (k, t) -> Triple(k, t, r.d("c_$k") == "1") }; val n = auto.count { it.second } + man.count { it.third }; val all = auto.size + man.size
                item(key = "sum") { LifaCard(accent = if (n == all) p.leaf else p.star) { Text(if (n == all) "可以交了" else "交件前檢查 $n／$all", style = MaterialTheme.typography.titleLarge, color = p.ink); LifaProgressBar(n / all.toFloat(), Modifier.padding(top = 10.dp), color = p.leaf) } }
                item(key = "auto") { LifaCard { Text("看紀錄自己勾的", style = MaterialTheme.typography.titleMedium, color = p.ink); auto.forEach { (t, ok) -> Row(Modifier.padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (ok) "check" else "hourglass", if (ok) "好了" else "還沒", size = 20.dp, tint = if (ok) p.leaf else p.ink3); Text(t, style = MaterialTheme.typography.bodyLarge, color = if (ok) p.ink else p.ink2, modifier = Modifier.padding(start = 10.dp)) } } } }
                item(key = "man") { LifaCard { Text("自己看一遍", style = MaterialTheme.typography.titleMedium, color = p.ink); man.forEach { (k, t, ok) -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(if (ok) p.mix(p.leaf, 0.28f) else p.surface2).clickable(role = Role.Checkbox) { SoundFx.play(if (ok) Cue.UNCHECK else Cue.CHECK); keep("c_$k" to if (ok) "" else "1") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (ok) "check" else "plus", null, size = 20.dp, tint = p.ink2); Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } } } }
                item(key = "name") { val nm = CaseNo.file(b, revs.count { it.state == "done" } + 1); LifaCard { Text("檔名", style = MaterialTheme.typography.titleMedium, color = p.ink); listOf("${nm}_bg.png", "${nm}_alpha.png").forEach { f -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).background(p.surface2).clickable(role = Role.Button, onClickLabel = "複製") { copy(f, "檔名") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Text(f, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)); LifaIcon("copy", null, size = 18.dp, tint = p.ink3) } } } }
                item(key = "msg") { val t = Brief.send(b.title, r.d("right"), en); LifaCard { Text("交件信", style = MaterialTheme.typography.titleMedium, color = p.ink); Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp)); NookButton("複製", { copy(t, "交件信") }, Modifier.padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "copy", small = true) } }
                item(key = "slip") { val s = Brief.slip(b.priceTwd); if (s.gross >= 20_000) LifaCard(accent = p.star) { Text("如果付款的是公司", style = MaterialTheme.typography.titleMedium, color = p.ink); listOf("報價" to s.gross, "先扣所得稅 10%" to -s.tax, "二代健保補充保費 2.11%" to -s.nhi, "實際入帳" to s.net).forEach { (a, v) -> Row(Modifier.fillMaxWidth().padding(top = 7.dp)) { Text(a, style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.weight(1f)); Text(GameMath.formatNt(v), style = MaterialTheme.typography.titleMedium, color = p.ink) } }; Hint("對方會請你填勞務報酬單。扣的稅隔年五月報稅時一起算，費率以當年公告為準。", Modifier.padding(top = 8.dp)) } }
            }
            else -> {
                item(key = "sv") { val t = Brief.survey(en); LifaCard(accent = p.star) { Text("問三個問題", style = MaterialTheme.typography.titleMedium, color = p.ink); Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp)); NookButton("複製", { copy(t, "三個問題") }, Modifier.padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "copy", small = true) } }
                item(key = "say") { var t by rememberDraft("cfs:$id", r.d("say")); LifaCard { Text("對方說的話", style = MaterialTheme.typography.titleMedium, color = p.ink); TeaField(t, { t = it }, "照原文貼上", Modifier.fillMaxWidth().padding(top = 8.dp), lines = 3, background = p.surface2); if (t.trim() != r.d("say")) NookButton("收好", { keep("say" to t.trim()); SoundFx.play(Cue.SAVE) }, Modifier.padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "check", small = true); ToggleRow("對方同意公開", r.d("show2") == "1", { keep("show2" to if (it) "1" else "") }, icon = "eye"); if (r.d("say").isNotBlank() && r.d("show2") == "1") NookButton("排成一則貼文", { val s = r.d("say"); vm.exec { fourPosts(b.title, TimeUtil.today()) }; copy("「$s」\n\n謝謝把「${b.title}」交給我。", "好評貼文") }, Modifier.padding(top = 6.dp), kind = ButtonKind.SOFT, icon = "feather", small = true) } }
                item(key = "rt") { LifaCard { Text("給自己的三行", style = MaterialTheme.typography.titleMedium, color = p.ink); Brief.retro.forEachIndexed { i, q -> var t by rememberDraft("cfr:$id:$i", r.d("r$i")); Text(q, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 12.dp)); Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { TeaField(t, { t = it }, "一句就好", Modifier.weight(1f), background = p.surface2); if (t.trim() != r.d("r$i")) { Spacer(Modifier.width(8.dp)); IconCircleButton("check", "記下來", { keep("r$i" to t.trim()); SoundFx.play(Cue.SAVE) }, size = 44.dp, background = p.leaf, tint = Color.White) } } }; Hint("這三行會收進公司的「工作手冊」。", Modifier.padding(top = 10.dp)) } }
            }
        }
    }
}

/** 案號：年月日加上當天第幾件。檔名、報價單都用同一個。 */
object CaseNo {
    fun of(b: BountyEntity): String { val d = TimeUtil.dateOf(b.acceptedAt.ifBlank { b.updatedAt }) ?: TimeUtil.today(); return "%02d%02d%02d-%s".format(d.year % 100, d.monthValue, d.dayOfMonth, b.id.takeLast(3).uppercase()) }
    fun file(b: BountyEntity, v: Int): String = of(b) + "_" + b.title.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "").take(16) + "_v$v"
}

/** 工作手冊：每一件結案留下的三行，慢慢變成自己的規則。 */
@Composable
internal fun HandbookPage(vm: LifaViewModel, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val p = LifaTheme.colors; val l = vm.recs(CASEFILE).filter { r -> (0..2).any { r.d("r$it").isNotBlank() } }.sortedByDescending { it.updatedAt }
    ScreenList { item(key = "h") { BackHead("工作手冊", onBack) }
        if (l.isEmpty()) item(key = "no") { EmptyState("每做完一件，在專案夾的「結案」留三行。十件之後，這裡就是你自己的工作守則。", icon = "book") }
        Brief.retro.forEachIndexed { i, q -> val a = l.filter { it.d("r$i").isNotBlank() }; if (a.isNotEmpty()) { item(key = "q$i") { SectionHeader(q) }; a.take(30).forEach { r -> item(key = "$i${r.id}") { ListRow(r.d("r$i"), subtitle = r.title, icon = listOf("timer", "chat", "star")[i], onClick = { onOpen(r.refId) }) } } } }
        val say = l.filter { it.d("say").isNotBlank() }; if (say.isNotEmpty()) { item(key = "sh") { SectionHeader("客人說的") }; say.forEach { r -> item(key = "s${r.id}") { LifaCard { Text("「${r.d("say")}」", style = MaterialTheme.typography.bodyLarge, color = p.ink); Hint(r.title + if (r.d("show2") == "1") "・可以公開" else "・只留給自己") } } } }
    }
}
