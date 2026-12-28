// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/CompanyTab.kt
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
import java.time.LocalDate
import kotlinx.coroutines.launch

private fun nt(v: Double): String = GameMath.formatNt(Math.round(v))
private fun md(d: LocalDate) = "${d.monthValue}/${d.dayOfMonth}"

/** 公司：部門、文件櫃、素材庫、檔案室、工作證、薪資單、季報。 */
@Composable
internal fun OfficePage(scope: AppScope, tabs: @Composable () -> Unit, page: String, go: (String) -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val desk = Of.desk(vm.recs(Of.DESK)); val jobs = vm.rows("bounties") { it.bountyDao().observeAll() }; val ds = vm.recs(Rec.DESIGN); val fin = Of.finished(jobs, ds); val d = TimeUtil.today(); val name = desk.title.ifBlank { "Everley 的工作室" }
    if (page.isNotBlank()) { androidx.activity.compose.BackHandler { go("") }; val back = { go("") }; when { page.startsWith("doc:") -> DocPage(vm, page.drop(4), name, back); page.startsWith("job:") -> CaseFilePage(vm, page.drop(4), back); page == "book" -> HandbookPage(vm, back) { go("job:$it") }; page == "asset" -> AssetPage(vm, back); page == "file" -> FilePage(vm, ds, jobs, back); page == "pay" -> PayPage(vm, back); page == "quarter" -> QuarterPage(vm, name, back); page == "card" -> CardPage(vm, desk, name, fin, back); else -> back() }; return }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "t") { LifaCard(accent = p.leaf, onClick = { go("card") }) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("home", null, size = 44.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(name, style = MaterialTheme.typography.titleLarge, color = p.ink); Text(Office.title(maxOf(fin, desk.num.toInt())), style = MaterialTheme.typography.bodyLarge, color = p.ink2) }; LifaIcon("chev", null, size = 20.dp) }; Office.next(fin)?.let { (n, t) -> LifaProgressBar(fin / n.toFloat(), Modifier.padding(top = 10.dp), color = p.leaf); Hint("完成 $fin 件。到 $n 件是「$t」", Modifier.padding(top = 4.dp)) } } }
        item(key = "dh") { SectionHeader("文件櫃") }
        item(key = "docs") { LifaCard { Office.docs.filter { !it.steps }.forEach { x -> DocRow(x.icon, x.zh, x.say) { go("doc:${x.key}") } } } }
        item(key = "sh") { SectionHeader("照著勾的流程") }
        item(key = "sops") { LifaCard { Office.docs.filter { it.steps }.forEach { x -> DocRow(x.icon, x.zh, x.say) { go("doc:${x.key}") } } } }
        item(key = "oh") { SectionHeader("公司的東西") }
        item(key = "oth") { LifaCard { DocRow("bulb", "一季計畫", "哪個月賣什麼、要準備幾隻") { go("quarter") }; DocRow("wallet", "薪資單", "這個月的錢怎麼分") { go("pay") }; DocRow("palette", "品牌設定", "標誌、顏色、字體、語氣、常用標籤") { go("card") }; DocRow("image", "素材庫", "筆刷、參考、底圖，能不能商用") { go("asset") }; DocRow("book", "工作手冊", "每一件結案留下的三行") { go("book") }; DocRow("folder", "作品檔案室", "原始檔放哪裡、賣給誰、可以怎麼用") { go("file") } } }
    }
}
@Composable private fun DocRow(icon: String, t: String, s: String, go: () -> Unit) { val p = LifaTheme.colors; Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); go() }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(icon, null, size = 28.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(t, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(s) }; LifaIcon("chev", null, size = 18.dp) } }
@Composable private fun Top(t: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回上一頁", onBack, size = 46.dp); Text(t, style = MaterialTheme.typography.headlineSmall, color = LifaTheme.colors.ink, modifier = Modifier.weight(1f).padding(start = 12.dp)); trailing() } }

/** 一份文件，或一張照著勾的流程。 */
@Composable
private fun DocPage(vm: LifaViewModel, key: String, name: String, onBack: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val x = Office.doc(key) ?: return onBack(); val recs = vm.recs(Of.DOC); val r = recs.firstOrNull { it.id == "doc_$key" }; val price = recs.firstOrNull { it.id == "doc_price" }?.body?.ifBlank { null } ?: Office.doc("price")!!.body; var en by rememberSaveable { mutableStateOf(false) }; var edit by rememberSaveable { mutableStateOf(false) }
    val raw = if (en) r?.d("en").orEmpty().ifBlank { x.en } else r?.body.orEmpty().ifBlank { x.body }; var t by rememberDraft("doc:$key:$en", raw); val d = TimeUtil.today(); val runs = vm.recs(Of.RUN)
    ScreenList {
        item(key = "h") { Top(x.zh, onBack) { IconCircleButton(if (edit) "check" else "edit", if (edit) "存好" else "改內容", { if (edit) { val now = TimeUtil.nowIso(); val o = r ?: RecordEntity("doc_$key", Of.DOC, x.zh, at = now); vm.save(if (en) o.with("en" to t).copy(updatedAt = now) else o.copy(body = t, updatedAt = now), x.zh); Drafts.clear("doc:$key:$en") } else if (Drafts.get("doc:$key:$en")["t"] == null) t = raw; edit = !edit }, size = 46.dp, background = if (edit) p.leaf else p.surface, tint = if (edit) Color.White else p.ink) } }
        if (x.en.isNotBlank()) item(key = "l") { SegTabs(listOf(ChipOption("zh", "中文"), ChipOption("en", "English")), if (en) "en" else "zh", { en = it == "en"; edit = false }) }
        if (edit) { item(key = "e") { TeaField(t, { t = it }, "", Modifier.fillMaxWidth(), lines = 12, background = p.surface) }; item(key = "eh") { Column { if (key == "price") Hint("一行一種，名字和價錢中間用「｜」隔開。委託須知裡的價目會一起換。") else if (!x.steps) Hint("{價目} 會換成價目表，{名} 會換成工作室的名字。"); NookButton("換回原本的範本", { t = if (en) x.en else x.body }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "refresh", small = true) } } }
        else if (x.steps) { val id = "run_${key}_$d"; val run = runs.firstOrNull { it.id == id } ?: RecordEntity(id, Of.RUN, x.zh, refId = key, at = TimeUtil.nowIso()); val l = raw.lines().filter { it.isNotBlank() }; val n = l.indices.count { run.d("c$it") == "1" }
            item(key = "b") { LifaProgressBar(n / l.size.coerceAtLeast(1).toFloat(), color = p.leaf) }
            item(key = "c") { LifaCard { l.forEachIndexed { i, s -> val on = run.d("c$i") == "1"; Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(18.dp)).background(if (on) p.mix(p.leaf, 0.3f) else p.surface2).clickable(role = Role.Checkbox) { vm.save(run.with("c$i" to if (on) "" else "1").copy(state = if (!on && n + 1 == l.size) "done" else "", updatedAt = TimeUtil.nowIso())); SoundFx.play(if (on) Cue.TAP else Cue.CHECK) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("check", null, size = 22.dp, tint = if (on) p.ink else p.ink3.copy(alpha = 0.35f)); Text(s, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 12.dp)) } } } }
            item(key = "n") { Hint(if (n == l.size) "都做完了。" else "今天勾的留在今天，明天打開是新的一張。", Modifier.padding(horizontal = 8.dp)) }
            if (key == "sop_bail" || key == "sop_close") item(key = "s") { Hint("要說的話在「句庫」裡，改兩個字就能傳。", Modifier.padding(horizontal = 8.dp)) }
        } else if (key == "price") item(key = "p") { LifaCard { raw.lines().filter { it.isNotBlank() }.forEach { l -> val a = l.split('｜', '|'); Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Text(a[0].trim(), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); Text(a.getOrNull(1)?.trim()?.toDoubleOrNull()?.let { nt(it) } ?: a.getOrElse(1) { "" }, style = MaterialTheme.typography.titleMedium, color = p.ink) } } } }
        else item(key = "v") { LifaCard { Text(Of.fill(raw, price, name), style = MaterialTheme.typography.bodyLarge, color = p.ink) } }
        if (!edit && !x.steps) item(key = "o") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("複製", { ShareOut.copy(ctx, if (key == "price") Of.fill("{價目}", raw, name) else Of.fill(raw, price, name), x.zh) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "copy"); NookButton("傳出去", { ShareOut.text(ctx, if (key == "price") Of.fill("{價目}", raw, name) else Of.fill(raw, price, name), x.zh) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "send") } }
        if (!edit && !x.steps && key != "price") item(key = "w") { Hint("這是起草用的範本。金額大或商用的案子，簽名前找懂法律的人看一次。", Modifier.padding(horizontal = 8.dp)) }
    }
}

/** 素材庫：每一樣都標來源和能不能商用。 */
@Composable
private fun AssetPage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val all = vm.recs(Of.ASSET).sortedByDescending { it.at }; val types = listOf("筆刷", "參考圖", "底圖", "字體", "簽名", "其他"); var f by rememberSaveable { mutableStateOf("") }; var edit by remember { mutableStateOf<RecordEntity?>(null) }; val l = all.filter { f.isBlank() || it.tag == f || f == "可商用" && it.d("use") == "可以商用" }
    ScreenList {
        item(key = "h") { Top("素材庫", onBack) { IconCircleButton("plus", "加素材", { edit = RecordEntity(TimeUtil.newId("as"), Of.ASSET, tag = "筆刷", at = TimeUtil.nowIso()) }, size = 46.dp, background = p.leaf, tint = Color.White) } }
        item(key = "f") { ChoiceChipRow(listOf(ChipOption("", "全部")) + ChipOption("可商用", "可商用") + types.map { ChipOption(it, it) }, f, { f = it }) }
        if (l.isEmpty()) item(key = "no") { EmptyState("買過、下載過的筆刷和底圖放這裡，寫一句能不能商用。\n接商用案的時候就不用再翻收據。", icon = "image", starter = "asset", action = { NookButton("放第一樣", { edit = RecordEntity(TimeUtil.newId("as"), Of.ASSET, tag = "筆刷", at = TimeUtil.nowIso()) }, icon = "plus") }) }
        l.forEach { r -> item(key = r.id) { LifaCard(onClick = { edit = r }, menu = listOf(QuickItem("刪掉", "trash") { vm.delete(r) })) { Row(verticalAlignment = Alignment.CenterVertically) { if (r.images.isNotEmpty()) Pic(r.images.first(), Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)), edge = 200) else LifaIcon("image", null, size = 40.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(listOf(r.tag, r.body).filter { it.isNotBlank() }.joinToString("・")) }; TagChip(r.d("use").ifBlank { "還沒查" }, icon = when (r.d("use")) { "可以商用" -> "check"; "只能個人用" -> "person"; else -> "search" }, accent = when (r.d("use")) { "可以商用" -> p.leaf; "只能個人用" -> p.orange; else -> p.ice }) } } } }
    }
    edit?.let { r -> CrudSheet(if (r.title.isBlank()) "新的素材" else "改素材", listOf(FieldSpec.Text("title", "叫什麼", required = true), FieldSpec.Pick("tag", "哪一種", types.map { Option(it, it) }), FieldSpec.Picture("pic", "圖", round = false), FieldSpec.Text("body", "從哪裡來", placeholder = "網址、作者、哪天買的"), FieldSpec.Pick("use", "可以怎麼用", listOf("可以商用", "只能個人用", "要標作者", "還沒查").map { Option(it, it) })), mapOf("title" to r.title, "tag" to r.tag, "pic" to r.images.firstOrNull().orEmpty(), "body" to r.body, "use" to r.d("use").ifBlank { "還沒查" }), { edit = null }, recall = setOf("tag", "use"), form = "asset", onSave =
        { v -> vm.save(r.copy(title = v.str("title").trim(), tag = v.str("tag"), images = listOf(v.str("pic")).filter { it.isNotBlank() }, body = v.str("body").trim(), updatedAt = TimeUtil.nowIso()).with("use" to v.str("use"))); null }, onDelete = if (r.title.isBlank()) null else ({ vm.delete(r) }), icon = "image", isNew = r.title.isBlank()) }
}

/** 作品檔案室：賣出去的每一件，原始檔在哪、給了誰、可以怎麼用。 */
@Composable
private fun FilePage(vm: LifaViewModel, ds: List<RecordEntity>, jobs: List<BountyEntity>, onBack: () -> Unit) {
    val p = LifaTheme.colors; val files = vm.recs(Of.FILE); var q by rememberSaveable { mutableStateOf("") }; var edit by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    val l = (ds.filter { it.state in setOf("上架", "保留", "賣出") }.map { Triple(it.id, Adopt.name(it).ifBlank { "還沒取名" }, it.d("buyer")) } + jobs.filter { it.real && it.sealedAt.isNotBlank() }.map { Triple(it.id, it.title, it.client) }).filter { q.isBlank() || q in it.second || q in it.third }; val miss = l.count { x -> files.none { it.refId == x.first && it.d("where").isNotBlank() } }
    ScreenList {
        item(key = "h") { Top("作品檔案室", onBack) }; item(key = "q") { TeaField(q, { q = it }, "找名字或買家", Modifier.fillMaxWidth()) }
        if (miss > 0) item(key = "m") { Hint("$miss 件還沒寫原始檔放在哪裡。想到再補就好。", Modifier.padding(horizontal = 8.dp)) }
        if (l.isEmpty()) item(key = "no") { EmptyState("上架或交件之後，作品會自己出現在這裡。", icon = "folder") }
        l.take(80).forEach { x -> item(key = x.first) { val f = files.firstOrNull { it.refId == x.first }; ListRow(x.second, subtitle = listOf(f?.d("where").orEmpty().ifBlank { "還沒寫放在哪" }, f?.d("ver").orEmpty(), x.third, f?.d("lic").orEmpty()).filter { it.isNotBlank() }.joinToString("・"), icon = if (f?.d("where").isNullOrBlank()) "folder" else "check", onClick = { edit = x }) } }
    }
    edit?.let { x -> val r = files.firstOrNull { it.refId == x.first } ?: RecordEntity("of_${x.first}", Of.FILE, x.second, refId = x.first, at = TimeUtil.nowIso()); CrudSheet(x.second, listOf(FieldSpec.Text("where", "原始檔在哪裡", placeholder = "外接硬碟／2027／物種／…"), FieldSpec.Text("ver", "版本", placeholder = "v3"), FieldSpec.Pick("lic", "授權", listOf("個人使用", "買斷", "商用", "只授權一次").map { Option(it, it) }), FieldSpec.Text("body", "備註", multiline = true)), mapOf("where" to r.d("where").ifBlank { files.maxByOrNull { it.updatedAt }?.d("where").orEmpty() }, "ver" to r.d("ver"), "lic" to r.d("lic").ifBlank { "個人使用" }, "body" to r.body), { edit = null }, { v -> vm.save(r.copy(title = x.second, body = v.str("body"), updatedAt = TimeUtil.nowIso()).with("where" to v.str("where").trim(), "ver" to v.str("ver").trim(), "lic" to v.str("lic"))); null }, icon = "folder", isNew = false) }
}

/** 薪資單：公司留的、存的、你可以花的。 */
@Composable
private fun PayPage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val all = vm.recs(Of.PAY).sortedByDescending { it.id }; val end = Of.monthEnd(d); var back by rememberSaveable { mutableIntStateOf(if (d < end && d.dayOfMonth < 8) 1 else 0) }; val m = d.withDayOfMonth(1).minusMonths(back.toLong()); val r = all.firstOrNull { it.id == "pay_${m.toString().take(7)}" }
    ScreenList {
        item(key = "h") { Top("薪資單", onBack) }
        item(key = "nav") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "上個月", { back++ }, size = 44.dp); Text("${m.year} 年 ${m.monthValue} 月", style = MaterialTheme.typography.titleLarge, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)); IconCircleButton("chev", "下個月", { if (back > 0) back-- }, size = 44.dp) } }
        if (r != null) item(key = "s") { fun g(k: String): Double { return r.d(k).toDoubleOrNull() ?: 0.0 }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0xFFFFFBEF)).padding(22.dp)) { val ink = Color(0xFF4A3A2C); val soft = Color(0xFF86725E)
                Text("薪資單", style = MaterialTheme.typography.headlineSmall, color = ink); Text("${m.year} 年 ${m.monthValue} 月・${"%.0f".format(r.num2)} 小時・賣出 ${r.d("sold")} 件", style = MaterialTheme.typography.bodyMedium, color = soft); Text(nt(r.num), style = MaterialTheme.typography.displaySmall, color = ink, modifier = Modifier.padding(top = 10.dp))
                val rows = listOf(Triple("公司留的", g("run"), "#D98F3E"), Triple("存的", g("save") + g("fund"), "#5FA9DE"), Triple("你可以花的", g("live") + g("free"), "#77C35B")); Row(Modifier.fillMaxWidth().padding(top = 14.dp).height(18.dp).clip(CircleShape)) { rows.filter { it.second > 0 }.forEach { (_, v, c) -> Box(Modifier.weight(v.toFloat().coerceAtLeast(1f)).fillMaxHeight().background(hexColor(c))) } }
                rows.forEach { (n, v, c) -> Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(14.dp).clip(CircleShape).background(hexColor(c))); Text(n, style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.weight(1f).padding(start = 10.dp)); Text(nt(v), style = MaterialTheme.typography.titleMedium, color = ink) } }
                Text("「你可以花的」裡，${nt(g("live"))} 是生活費，${nt(g("free"))} 隨你。", style = MaterialTheme.typography.bodyMedium, color = soft, modifier = Modifier.padding(top = 14.dp)) } }
        item(key = "go") { NookButton(if (r == null) "發這個月的薪資單" else "照最新的帳重算", { vm.act("月結", "wallet") { payslip(m); if (r == null) practiceSkill("sk_caravan", 30) else null }; SoundFx.play(Cue.RECEIPT) }, Modifier.fillMaxWidth(), kind = if (r == null) ButtonKind.LEAF else ButtonKind.SOFT, icon = "scroll") }
        item(key = "n") { Hint("怎麼分照「經營 → 試算」裡的設定：先留 7% 給公司（最多 3,000），再補生活費，然後存起來，剩下的隨你花。月結日是 ${md(end)}。", Modifier.padding(horizontal = 8.dp)) }
        val old = all.filter { it.id != r?.id }; if (old.isNotEmpty()) { item(key = "oh") { SectionHeader("以前的") }; old.take(12).forEach { x -> item(key = x.id) { ListRow(x.title, subtitle = "可以花的 ${nt((x.d("live").toDoubleOrNull() ?: 0.0) + (x.d("free").toDoubleOrNull() ?: 0.0))}", icon = "scroll", trailing = { Text(nt(x.num), style = MaterialTheme.typography.titleMedium, color = p.ink) }) } } }
    }
}

/** 一季計畫和季報。 */
@Composable
private fun QuarterPage(vm: LifaViewModel, name: String, onBack: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val d = TimeUtil.today(); var off by rememberSaveable { mutableIntStateOf(0) }; val base = Of.quarter(d).first.plusMonths(off * 3L); val (a, b) = Of.quarter(base); val id = Of.qid(base); val r = vm.recs(Of.QUARTER).firstOrNull { it.id == id } ?: RecordEntity(id, Of.QUARTER, at = TimeUtil.nowIso()); val s by produceState<StSum?>(null, id) { value = vm.repo.stSum(a, b) }; var money by rememberSaveable { mutableStateOf(false) }; val la = vm.recs(St.LAUNCH)
    ScreenList {
        item(key = "h") { Top("一季計畫", onBack) }
        item(key = "nav") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "上一季", { off-- }, size = 44.dp); Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Text("${a.year} 年第 ${(a.monthValue - 1) / 3 + 1} 季", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("${md(a)} – ${md(b)}") }; IconCircleButton("chev", "下一季", { off++ }, size = 44.dp) } }
        (0..2).forEach { i -> val m = a.plusMonths(i.toLong()); item(key = "m$i$id") { var t by rememberDraft("$id:t$i", r.d("t$i")); val n = r.d("n$i").toIntOrNull() ?: 0; LifaCard(accent = if (m.monthValue == d.monthValue && m.year == d.year) p.star else null) { Row(verticalAlignment = Alignment.CenterVertically) { Text("${m.monthValue} 月", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f)); la.filter { St.iso(it.at)?.toLocalDate()?.let { x -> x.year == m.year && x.monthValue == m.monthValue } == true }.take(2).forEach { TagChip(it.title.take(8), icon = "flag", accent = p.leaf) } }
            TeaField(t, { t = it.take(40); vm.save(r.with("t$i" to t)) }, listOf("這個月賣什麼主題", "例如：花店裡的小動物", "例如：下雨天的物種")[i], Modifier.fillMaxWidth().padding(top = 8.dp), background = p.surface2); Stepper(n, { vm.save(r.with("n$i" to "$it")) }, Modifier.fillMaxWidth().padding(top = 8.dp), label = "準備幾隻", max = 99) } } }
        item(key = "tot") { val n = (0..2).sumOf { r.d("n$it").toIntOrNull() ?: 0 }; if (n > 0) Hint("這一季要準備 $n 隻，一週大約 ${"%.1f".format(n / 13.0)} 隻。", Modifier.padding(horizontal = 8.dp)) }
        item(key = "rh") { SectionHeader("季報") }
        s?.let { x -> item(key = "num") { LifaCard(accent = p.leaf) { Text("上班 ${x.days} 天，${"%.0f".format(x.hours)} 小時", style = MaterialTheme.typography.titleMedium, color = p.ink); Text("做好 ${x.made} 隻，賣出 ${x.sold} 件，發了 ${x.posts} 則貼文，上完 ${x.lessons} 課", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)); if (x.income > 0) Hint("收入 ${nt(x.income)}") } } }
        item(key = "say$id") { val q = listOf("這一季最喜歡的一件", "學到什麼", "下一季想試什麼"); val f = List(3) { i -> rememberDraft("$id:a$i", r.d("a$i")) }; LifaCard { q.forEachIndexed { i, t -> Text(t, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = if (i == 0) 0.dp else 12.dp, bottom = 6.dp)); TeaField(f[i].value, { v -> f[i].value = v }, "一句就好", Modifier.fillMaxWidth(), lines = 2, background = p.surface2) }; ToggleRow("放收入數字", money, { money = it }, icon = "wallet")
            NookButton("存成 PDF 季報", { val rr = r.with("a0" to f[0].value, "a1" to f[1].value, "a2" to f[2].value).copy(updatedAt = TimeUtil.nowIso()); vm.save(rr); vm.exec { ShareOut.send(ctx, QuarterBook.make(ctx, vm.repo, name, rr, a, b, money), "application/pdf", "季報") } }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.STAR, icon = "scroll") } }
    }
}

/** 工作證、名片、品牌、桌面。 */
@Composable
private fun CardPage(vm: LifaViewModel, desk: RecordEntity, name: String, fin: Int, onBack: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val snap = rememberSnapper(); var side by rememberSaveable { mutableStateOf("id") }; val cols = desk.d("colors").ifBlank { "#3BB8A4,#FFD96B,#F08FA8" }.split(','); val have = Office.bits.filter { it.at <= fin }; val on = desk.d("bits").split(',').filter { it.isNotBlank() }.ifEmpty { have.takeLast(7).map { it.id } }; val top = maxOf(fin, desk.num.toInt())
    LaunchedEffect(fin) { if (fin > desk.num.toInt()) vm.save(desk.copy(num = fin.toDouble(), updatedAt = TimeUtil.nowIso())) }
    val nm = rememberDraft("desk:name", desk.title); val line = rememberDraft("desk:line", desk.body); val tone = rememberDraft("desk:tone", desk.d("tone")); val tags = rememberDraft("desk:tags", desk.d("tags")); val font = rememberDraft("desk:font", desk.d("font")); val link = rememberDraft("desk:link", desk.d("link")); val shot = rememberPhotoPick(1f) { vm.save(desk.copy(images = listOf(it), updatedAt = TimeUtil.nowIso())) }
    ScreenList {
        item(key = "h") { Top("工作證與品牌", onBack) }
        item(key = "seg") { SegTabs(listOf(ChipOption("id", "工作證"), ChipOption("card", "名片")), side, { side = it }) }
        item(key = "card") { val ink = Color(0xFF4A3A2C); val c0 = hexColor(cols[0]); Box(Modifier.fillMaxWidth().snap(snap).clip(RoundedCornerShape(26.dp)).background(Color(0xFFFFFBEF))) { Column { Box(Modifier.fillMaxWidth().height(18.dp).background(c0)); Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(84.dp).clip(RoundedCornerShape(24.dp)).background(c0.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) { if (desk.images.isNotEmpty()) Pic(desk.images.first(), Modifier.fillMaxSize(), edge = 300) else LifaIcon("brush", null, size = 46.dp) }; Column(Modifier.weight(1f).padding(start = 16.dp)) { Text(name, style = MaterialTheme.typography.titleLarge, color = ink); if (side == "id") { Text(Office.title(top), style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.7f)); Text("員工 001　Everley", style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.padding(top = 8.dp)); Text("負責人、畫圖的人、寄包裹的人", style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.7f)) } else { Text(desk.body.ifBlank { "原創物種與角色設計" }, style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.8f)); if (desk.d("link").isNotBlank()) Text(desk.d("link"), style = MaterialTheme.typography.titleSmall, color = ink, modifier = Modifier.padding(top = 8.dp)) } } }; Row(Modifier.fillMaxWidth().height(10.dp)) { cols.forEach { Box(Modifier.weight(1f).fillMaxHeight().background(hexColor(it))) } } } } }
        item(key = "sh") { NookButton("存成圖片", { co.launch { snap.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, if (side == "id") "工作證" else "名片"), "image/png", name) } } }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "download") }
        item(key = "dh") { SectionHeader("桌上擺什麼") }
        item(key = "bits") { LifaCard { Hint("完成的案子會變成小擺設，已經有 ${have.size} 樣。最多擺七樣。"); Office.bits.chunked(5).forEach { row -> Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { b -> val got = b.at <= fin; val sel = b.id in on; Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (sel && got) p.mix(p.star, 0.4f) else p.surface2).clickable(role = Role.Checkbox, enabled = got) { vm.save(desk.with("bits" to (if (sel) on - b.id else (on + b.id).takeLast(7)).joinToString(",").ifBlank { "none" }).copy(updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.POP) }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon(b.icon, null, Modifier.graphicsLayer { alpha = if (got) 1f else 0.22f }, size = 30.dp); Text(if (got) b.zh else "${b.at} 件", style = MaterialTheme.typography.labelSmall, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) } }; repeat(5 - row.size) { Spacer(Modifier.weight(1f)) } } } } }
        item(key = "bh") { SectionHeader("品牌設定") }
        item(key = "brand") { LifaCard { Hint("做圖和寫文的時候直接帶進去。"); listOf(Triple("工作室的名字", nm, "Everley 的工作室"), Triple("一句話介紹", line, "原創物種與角色設計"), Triple("頁面或帳號", link, "@…"), Triple("說話的語氣", tone, "像在跟朋友介紹，不催人"), Triple("常用的標籤", tags, "#原創物種 #adoptables"), Triple("用的字體", font, "例如：源泉圓體")).forEach { (t, s, h) -> Text(t, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)); TeaField(s.value, { s.value = it.take(80) }, h, Modifier.fillMaxWidth(), background = p.surface2) }
            Text("三個代表色", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)); val sets = listOf("#3BB8A4,#FFD96B,#F08FA8", "#8B9DF2,#C9B7F5,#FFE3B8", "#77C35B,#F2E6B8,#D98F3E", "#5FA9DE,#CFEFFA,#F7A6A0", "#4A3A2C,#E9D8B4,#C96F4A"); Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { sets.forEach { s -> Row(Modifier.clip(CircleShape).background(if (desk.d("colors").ifBlank { sets[0] } == s) p.ink else p.surface2).clickable(role = Role.RadioButton) { vm.save(desk.with("colors" to s).copy(updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.TAP) }.padding(6.dp)) { s.split(',').forEach { Box(Modifier.size(30.dp).background(hexColor(it))) } } } }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("換標誌", { shot() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image"); NookButton("存好", { vm.save(desk.copy(title = nm.value.trim(), body = line.value.trim(), updatedAt = TimeUtil.nowIso()).with("tone" to tone.value.trim(), "tags" to tags.value.trim(), "font" to font.value.trim(), "link" to link.value.trim()), "品牌設定"); listOf("name", "line", "tone", "tags", "font", "link").forEach { Drafts.clear("desk:$it") } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check") } } }
    }
}

/** 製作：正在畫的最多三件，每件六步，其他在候補。 */
@Composable
internal fun MakeTab(scope: AppScope, tabs: @Composable () -> Unit, first: String) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; val d = TimeUtil.today(); val jobs = vm.rows("bounties") { it.bountyDao().observeAll() }; val ds = vm.recs(Rec.DESIGN); val ex = vm.recs(Rec.COMMX); val la = vm.recs(St.LAUNCH); val steps = vm.recs(Of.STEP); val cyc = remember(jobs, ds) { Of.cycles(jobs, ds) }; val all = remember(jobs, ds, ex, la) { Cases.of(jobs, ds, ex, la) }; val line = Of.line(all, steps, cyc, d); val p80 = Of.p80(cyc); var open by rememberSaveable { mutableStateOf(first) }; var tell by remember { mutableStateOf<Pair<Case, Pair<Int, LocalDate>>?>(null) }; var extra by remember { mutableStateOf<Case?>(null) }; var stuck by remember { mutableStateOf<Case?>(null) }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "sum") { LifaCard(accent = p.star) { Text("手上 ${line.doing.size}／${Of.LIMIT} 件", style = MaterialTheme.typography.titleLarge, color = p.ink); Text(if (line.doing.size < Of.LIMIT) "還有 ${Of.LIMIT - line.doing.size} 個空位" else "滿了。畫完一件才開新的", style = MaterialTheme.typography.bodyLarge, color = p.ink2); Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { repeat(Of.LIMIT) { i -> Box(Modifier.weight(1f).height(12.dp).clip(CircleShape).background(if (i < line.doing.size) p.star else p.surface)) } }; Hint(if (p80 != null) "你八成的案子在 $p80 天內完成。報價時可以這樣說。" else "再完成 ${(4 - cyc.size).coerceAtLeast(1)} 件，就能算出你通常要幾天。", Modifier.padding(top = 8.dp)) } }
        if (all.none { it.lane == Lane.LINE || it.lane == Lane.COLOR || it.lane == Lane.PAY1 }) item(key = "no") { EmptyState("現在沒有在畫的。到「售設」開一隻新的，或到「案件」記一則詢問。", icon = "brush") }
        line.doing.forEach { c -> item(key = "d${c.id}") { val r = Of.step(steps, c.id); val at = Of.at(r); val s = Of.stuck(c, cyc, d); val big = open == c.id || line.doing.size == 1
            LifaCard(accent = if (s != null) p.orange else null, onClick = { open = if (open == c.id) "" else c.id; SoundFx.play(Cue.PAGE) }) {
                Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(p.surface2), contentAlignment = Alignment.Center) { if (c.pic.isNotBlank()) Pic(c.pic, Modifier.fillMaxSize(), edge = 200) else LifaIcon(c.lane.icon, null, size = 28.dp) }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(c.title, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis); Hint(listOf(c.who, Office.steps.getOrNull(at)?.first ?: "六步都做完了", c.due?.let { "${md(it)} 交" }.orEmpty(), Of.min(r).let { if (it >= 1) "${"%.1f".format(it / 60)} 小時" else "" }).filter { it.isNotBlank() }.joinToString("・")) }; if (r.d("on").isNotBlank()) TagChip("計時中", icon = "timer", accent = p.leaf) }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) { Office.steps.forEachIndexed { i, (n, _) -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(if (r.d("s$i").isNotBlank()) p.leaf else if (i == at) p.star else p.surface2)); Text(n, style = MaterialTheme.typography.labelSmall, color = if (i == at) p.ink else p.ink3, modifier = Modifier.padding(top = 3.dp)) } } }
                if (s != null) Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(18.dp)).background(p.surface).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Text("停在這裡 $s 天了", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)); NookButton("怎麼辦", { stuck = c }, kind = ButtonKind.SOFT, small = true) }
                if (big) { if (at == 0) Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("看三次需求", "畫三張小草圖", "選一張").forEachIndexed { i, t -> val on = r.d("p$i") == "1"; Chip(t, on, { vm.exec { stepSet(c.id, c.title, "p$i" to if (on) "" else "1") }; SoundFx.play(Cue.CHECK) }, icon = if (on) "check" else null) } }
                    Office.steps.forEachIndexed { i, (n, say) -> val done = r.d("s$i").isNotBlank(); val run = r.d("on") == "$i"; Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(if (done) p.mix(p.leaf, 0.22f) else p.surface2).padding(8.dp), verticalAlignment = Alignment.CenterVertically) { IconCircleButton("check", if (done) "還沒做完" else "做完$n", { vm.exec { stepTap(c.id, c.title, i, true) }; SoundFx.play(if (done) Cue.TAP else Cue.CHECK); if (!done) vm.act("${c.title}：$n", "brush") { practiceSkill("sk_art", 8) } }, size = 40.dp, background = if (done) p.leaf else p.surface, tint = if (done) Color.White else p.ink3); Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(n, style = MaterialTheme.typography.titleSmall, color = p.ink); Hint((r.d("m$i").toDoubleOrNull() ?: 0.0).let { if (it >= 1) "${it.toInt()} 分鐘" else say }) }; if (!done) IconCircleButton(if (run) "pause" else "play", if (run) "停" else "開始計時", { vm.exec { stepTap(c.id, c.title, i, false) }; SoundFx.play(Cue.CLOCK) }, size = 40.dp, background = if (run) p.star else p.surface) } }
                    if (c.job) { Text("給對方確認", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp)); Row(Modifier.padding(top = 6.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("縮圖選好了", "草稿確認了", "完稿看過了").forEachIndexed { i, t -> val on = r.d("ok${i + 1}").isNotBlank(); Chip(t, on, { vm.exec { stepSet(c.id, c.title, "ok${i + 1}" to if (on) "" else TimeUtil.nowIso()) }; SoundFx.play(Cue.STAMP) }, icon = if (on) "check" else null) } }; if (r.d("ok2").isNotBlank()) NookButton("對方還要大改？", { extra = c }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "chat", small = true) }
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("打開", { scope.open(c.route) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "folder", small = true); NookButton("先放下", { vm.exec { stepSet(c.id, c.title, "wait" to "1") }; SoundFx.play(Cue.POP) }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "hourglass", small = true) } } } } }
        if (line.waiting.isNotEmpty()) { item(key = "wh") { SectionHeader("候補 ${line.waiting.size}") }; line.waiting.forEachIndexed { i, (c, at) -> item(key = "w${c.id}") { ListRow(c.title, subtitle = listOf("第 ${i + 1} 位", "大約 ${md(at)} 輪到", c.who).filter { it.isNotBlank() }.joinToString("・"), icon = "hourglass", onClick = { if (c.job) tell = c to (i + 1 to at) else vm.exec { stepSet(c.id, c.title, "wait" to "0") } }, trailing = { NookButton("先做這件", { vm.exec { stepSet(c.id, c.title, "wait" to "0"); if (line.doing.size >= Of.LIMIT) line.doing.lastOrNull()?.let { stepSet(it.id, it.title, "wait" to "1") } }; SoundFx.play(Cue.POP) }, kind = ButtonKind.SOFT, small = true) }) } } }
    }
    tell?.let { (c, w) -> Say("告訴${c.who.ifBlank { "對方" }}", Office.WAIT.replace("{位}", " ${w.first} ").replace("{日}", md(w.second)), Office.WAIT_EN.replace("{位}", "${w.first}").replace("{日}", w.second.format(java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.UK)))) { tell = null } }
    extra?.let { c -> var fee by rememberSaveable { mutableIntStateOf((c.sum * 0.3 / 50).toInt().coerceAtLeast(4) * 50) }; var day by rememberSaveable { mutableIntStateOf(3) }; Say("追加費用怎麼說", Office.EXTRA.replace("{加}", nt(fee.toDouble())).replace("{天}", "$day"), Office.EXTRA_EN.replace("{加}", nt(fee.toDouble())).replace("{天}", "$day"), { Stepper(fee, { fee = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = "追加", max = 99_999, step = 50); Stepper(day, { day = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = "延後幾天", max = 60) }) { extra = null } }
    stuck?.let { c -> TeaSheet({ stuck = null }) { Text("「${c.title}」停了一陣子", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("選一個就好。哪一個都可以。", Modifier.padding(vertical = 8.dp)); listOf(Triple("拆小", "今天只做十五分鐘的一小塊", "timer"), Triple("問客人", "把卡住的地方變成一個問題", "chat"), Triple("先放下", "移到候補，換一件做", "hourglass")).forEachIndexed { i, (a, b, ic) -> ListRow(a, subtitle = b, icon = ic, modifier = Modifier.padding(top = 8.dp), onClick = { stuck = null; when (i) { 0 -> vm.exec { todoAdd("${c.title}：只畫 15 分鐘", "brush", d) }.also { LifaMessenger.banner("放進今天了：只畫 15 分鐘", "製作部", "brush") }; 1 -> scope.open("desk"); else -> vm.exec { stepSet(c.id, c.title, "wait" to "1") } } }) } } }
}
@Composable
private fun Say(title: String, zh: String, e: String, more: @Composable () -> Unit = {}, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var en by rememberSaveable { mutableStateOf(false) }; val base = if (en) e else zh; var t by remember(base) { mutableStateOf(base) }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) { Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink); SegTabs(listOf(ChipOption("zh", "中文"), ChipOption("en", "English")), if (en) "en" else "zh", { en = it == "en" }, Modifier.padding(top = 10.dp)); more(); TeaField(t, { t = it }, "", Modifier.fillMaxWidth().padding(top = 12.dp), lines = 6, background = p.surface2); NookButton("複製", { ShareOut.copy(ctx, t, title); onClose() }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "copy", big = true) } }
}
