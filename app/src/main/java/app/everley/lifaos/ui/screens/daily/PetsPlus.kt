// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/PetsPlus.kt
package app.everley.lifaos.ui.screens.daily

import app.everley.lifaos.ui.components.viewable
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.feedDays
import app.everley.lifaos.data.repository.petChore
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.AddTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PhotoStrip
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.num
import app.everley.lifaos.ui.screens.care.pdfOf
import app.everley.lifaos.ui.components.rememberSnapper
import app.everley.lifaos.ui.components.snap
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch

private val SPECIES = listOf("貓", "兔子", "狗", "其他")
private val WHO = listOf("我", "弟弟", "家人")
private fun speciesIcon(s: String) = when (s) { "貓" -> "cat"; "兔子" -> "rabbit"; else -> "paw" }
/** 打開每一隻的卡片：聽得出來是誰。 */
private fun speciesCue(s: String) = when (s) { "貓" -> Cue.CAT; "狗" -> Cue.DOG; "兔子" -> Cue.RABBIT; else -> Cue.OPEN }
private fun choreCue(t: String) = when {
    "水" in t -> Cue.WATER
    "砂" in t || "便" in t || "尿" in t -> Cue.LITTER
    "飼料" in t || "草" in t || "飯" in t || "罐" in t || "餵" in t -> Cue.KIBBLE
    "掃" in t || "清" in t -> Cue.BROOM
    else -> Cue.CHECK
}

/** 一次照顧全部：水、飼料、貓砂共用一張清單，全家誰做都可以勾。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedChores(vm: LifaViewModel, list: List<RecordEntity>) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    var who by rememberSaveable { mutableStateOf("我") }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    val today = TimeUtil.nightDay().toString()
    LifaCard(accent = p.leaf) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("一次照顧全部", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("做了就勾，誰做都算。明天會自己清空。") }
            Text("${list.count { it.d("day") == today }}/${list.size}", style = MaterialTheme.typography.titleLarge, color = p.ink)
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Text("現在是", style = MaterialTheme.typography.labelMedium, color = p.ink2); WHO.forEach { w -> Chip(w, who == w, { who = w }) } }
        list.sortedBy { it.sortOrder }.forEach { c ->
            val on = c.d("day") == today
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(if (on) p.mix(p.leaf, 0.28f) else p.surface).clickable(role = Role.Checkbox) {
                vm.exec { val g = petChore(c.id, who,!on,today); SoundFx.play(if (!on) choreCue(c.title) else Cue.UNCHECK); if (g != null && !g.isEmpty) { LifaMessenger.banner(g.lines().take(3).joinToString("、"), c.title, "paw"); g.stickers.lastOrNull()?.let { LifaMessenger.banner("新貼紙，收進貼紙簿了", "貼紙簿", "stk:$it") } } }
            }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                LifaIcon(c.d("icon").ifBlank { "paw" }, null, size = 26.dp); Spacer(Modifier.width(10.dp))
                Text(c.title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                if (on) TagChip("${c.d("who")}・${TimeUtil.hm(c.d("at"))}", icon = "check", accent = p.leaf)
                Box(Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button) { edit = c }.padding(6.dp)) { LifaIcon("dots", "編輯 ${c.title}", size = 18.dp, tint = p.ink3) }
            }
        }
        val left = list.count { it.d("day") != today }
        if (left > 0) NookButton("今天都做了", {
            SoundFx.play(Cue.KIBBLE); app.everley.lifaos.audio.Haptics.stamp(ctx)
            vm.undoable("毛孩的 $left 件都做好了", "paw") { list.filter { it.d("day") != today }.forEach { petChore(it.id, who,true,today) } }
        }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
        NookButton("加一件", { edit = RecordEntity(TimeUtil.newId("ch"), Rec.PETREC, tag = "chore", sortOrder = list.size + 1) }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "plus", small = true)
    }
    edit?.let { c ->
        val new = list.none { it.id == c.id }
        CrudSheet(if (new) "加一件每天要做的" else "編輯", listOf(FieldSpec.Text("title", "要做什麼", required = true, placeholder = "例如：補提摩西草")), mapOf("title" to c.title), onDismiss = { edit = null }, icon = "paw", isNew = new, onSave = { v -> vm.save(c.copy(title = v.str("title").trim()), v.str("title").trim()); null }, onDelete = if (new) null else ({ vm.delete(c) }))
    }
}

/** 飼料倒數：照每天的用量估還能吃幾天，剩五天以內會放到最上面。 */
@Composable
fun FeedCard(vm: LifaViewModel, list: List<RecordEntity>) {
    val p = LifaTheme.colors
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    LifaCard {
        Text("飼料還有多少", style = MaterialTheme.typography.titleLarge, color = p.ink)
        if (list.isEmpty()) Hint("填剩幾公斤和一天吃多少，就會算還能吃幾天。", Modifier.padding(top = 4.dp))
        list.sortedBy { feedDays(it) ?: 999 }.forEach { f ->
            val d = feedDays(f)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(if (d != null && d <= 5) p.mix(p.star, 0.40f) else p.surface2).clickable(role = Role.Button) { edit = f }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                LifaIcon("bag", null, size = 28.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { Text(f.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(if (d == null) "點一下填數字" else if (d <= 5) "可以準備買了" else "一天 ${f.num2.toInt()} 公克") }
                if (d != null) Text("$d 天", style = MaterialTheme.typography.titleLarge, color = p.ink)
            }
        }
        NookButton("加一種", { edit = RecordEntity(TimeUtil.newId("fe"), Rec.FEED) }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "plus", small = true)
    }
    edit?.let { f ->
        val new = list.none { it.id == f.id }
        CrudSheet(
            if (new) "一種飼料" else "更新剩下多少", listOf(FieldSpec.Text("title", "名稱", required = true, placeholder = "例如：貓飼料、提摩西草"), FieldSpec.Number("kg", "現在剩幾公斤", max = 999.0, hint = "例如 3 或 1.5"), FieldSpec.Number("g", "全部一天吃幾公克", max = 99_999.0)),
            mapOf("title" to f.title, "kg" to f.num, "g" to f.num2), onDismiss = { edit = null }, icon = "bag", isNew = new,
            onSave = { v -> vm.save(f.copy(title = v.str("title").trim(), num = v.num("kg"), num2 = v.num("g"), at = TimeUtil.nowIso()), v.str("title").trim()); null }, onDelete = if (new) null else ({ vm.delete(f) }),
        )
    }
}

/** 每一隻的卡片：照片、體重、疫苗、結紮、飲食、個性，還有霖蘅的觀察。 */
fun LazyListScope.petCards(vm: LifaViewModel, all: List<RecordEntity>, onOpen: (String) -> Unit, onAdd: () -> Unit, onMany: () -> Unit) {
    val cards = all.filter { it.tag == "card" }
    item(key = "plead") {
        LeadCard("paw", "每一隻", if (cards.isEmpty()) "一次把名字都打進來，之後再慢慢補照片" else "${cards.size} 隻都在這裡", LifaTheme.colors.leaf) {
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("加一隻", onAdd, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "plus"); NookButton("一次加很多隻", onMany, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "list") }
        }
    }
    cards.sortedWith(compareBy({ SPECIES.indexOf(it.d("species")) }, { it.sortOrder })).chunked(3).forEach { row ->
        item(key = "pr_" + row.first().id) {
            val p = LifaTheme.colors
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { c ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(speciesCue(c.d("species"))); onOpen(c.id) }.padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(21.dp)).background(p.mix(p.leaf, 0.18f)), contentAlignment = Alignment.Center) { if (c.images.isNotEmpty()) Pic(c.images.first(), Modifier.fillMaxSize(), edge = 480, description = c.title) else LifaIcon(speciesIcon(c.d("species")), null, size = 52.dp) }
                        Text(c.title, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun PetCardSheet(vm: LifaViewModel, c: RecordEntity, all: List<RecordEntity>, onVet: (RecordEntity) -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors
    var edit by remember { mutableStateOf(false) }
    var weigh by remember { mutableStateOf(false) }
    val weights = all.filter { it.tag == "weight" && it.refId == c.id }.sortedByDescending { it.at }
    val vets = all.filter { it.tag == "vet" && it.refId == c.id }.sortedByDescending { it.at }
    if (edit) { PetCardEditor(vm, c, false) { edit = false }; return }
    if (weigh) { CrudSheet("${c.title}的體重", listOf(FieldSpec.Number("kg", "公斤", max = 200.0, hint = "例如 4.2")), mapOf("kg" to (weights.firstOrNull()?.num ?: 0.0)), onDismiss = { weigh = false }, icon = "scale", isNew = true, onSave = { v -> vm.save(RecordEntity(TimeUtil.newId("pw"), Rec.PETREC, refId = c.id, tag = "weight", num = v.num("kg"), at = TimeUtil.nowIso()), "體重"); null }); return }
    TeaSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(112.dp).clip(RoundedCornerShape(34.dp)).background(p.mix(p.leaf, 0.2f)), contentAlignment = Alignment.Center) { if (c.images.isNotEmpty()) Pic(c.images.first(), Modifier.fillMaxSize().viewable(c.images, 0, c.title), edge = 480) else LifaIcon(speciesIcon(c.d("species")), null, size = 64.dp) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.title, style = MaterialTheme.typography.headlineSmall, color = p.ink)
                    Hint(listOf(c.d("species"), c.d("sex"), c.d("born").takeIf { it.isNotBlank() }?.let { "生日 $it" }.orEmpty()).filter { it.isNotBlank() }.joinToString("・"))
                    NookButton("編輯", { edit = true }, Modifier.padding(top = 6.dp), kind = ButtonKind.SOFT, icon = "edit", small = true)
                }
            }
            listOf("結紮" to c.d("neuter"), "疫苗" to c.d("vaccine"), "吃什麼" to c.d("diet"), "個性" to c.body, "要注意" to c.d("care")).filter { it.second.isNotBlank() }.forEach { (k, v) ->
                Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(p.surface).padding(12.dp)) { Text(k, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.width(64.dp)); Text(v, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)) }
            }
            if (c.d("her").isNotBlank()) Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(22.dp)).background(p.mix(Color(0xFF7CCABB), 0.22f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("fan", null, size = 28.dp); Spacer(Modifier.width(10.dp)); Column { Text("霖蘅的觀察", style = MaterialTheme.typography.labelMedium, color = p.ink2); Text(c.d("her"), style = MaterialTheme.typography.bodyLarge, color = p.ink) } }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("體重", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(weights.take(3).joinToString("　") { "%.1f 公斤（%s）".format(it.num, TimeUtil.friendly(it.at)) }.ifBlank { "還沒量過" }) }
                NookButton("記一次", { weigh = true }, kind = ButtonKind.SOFT, icon = "scale", small = true)
            }
            if (c.images.size > 1 || c.images.isNotEmpty()) PhotoStrip(c.images, { vm.save(c.copy(images = it)) }, Modifier.padding(top = 12.dp)) else NookButton("放照片", { edit = true }, Modifier.padding(top = 10.dp), kind = ButtonKind.GHOST, icon = "camera", small = true)
            NookButton("看醫生包", { onVet(RecordEntity(TimeUtil.newId("ve"), Rec.PETREC, refId = c.id, tag = "vet", at = TimeUtil.nowIso())) }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.STAR, icon = "syringe", big = true)
            vets.forEach { v -> Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(18.dp)).background(p.surface).clickable(role = Role.Button) { onVet(v) }.padding(12.dp)) { Text(v.title.ifBlank { "一次紀錄" }, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)); Hint(TimeUtil.friendly(v.at)) } }
        }
    }
}

@Composable
fun PetCardEditor(vm: LifaViewModel, c: RecordEntity, isNew: Boolean, onClose: () -> Unit) {
    CrudSheet(
        if (isNew) "新的一隻" else "編輯 ${c.title}", listOf(
            FieldSpec.Picture("pic", "照片"), FieldSpec.Text("title", "名字", required = true), FieldSpec.Pick("species", "種類", SPECIES.map { Option(it, it) }), FieldSpec.Text("sex", "性別"), FieldSpec.Text("born", "生日或大概幾歲"),
            FieldSpec.Text("neuter", "結紮", placeholder = "例如：已結紮、還沒"), FieldSpec.Text("vaccine", "疫苗", placeholder = "例如：2026/3 三合一"), FieldSpec.Date("vnext", "下次打疫苗", hint = "選好會放進日曆，到了會出現在「今天」"), FieldSpec.Text("diet", "吃什麼", multiline = true), FieldSpec.Text("body", "個性", multiline = true),
            FieldSpec.Text("care", "要注意的事", multiline = true), FieldSpec.Text("her", "霖蘅的觀察", multiline = true, placeholder = "例如：牠每天下午三點巡視一次窗台。"),
        ),
        mapOf("pic" to c.images.firstOrNull().orEmpty(), "title" to c.title, "species" to c.d("species").ifBlank { "貓" }, "sex" to c.d("sex"), "born" to c.d("born"), "neuter" to c.d("neuter"), "vaccine" to c.d("vaccine"), "vnext" to c.d("vnext"), "diet" to c.d("diet"), "body" to c.body, "care" to c.d("care"), "her" to c.d("her")),
        onDismiss = onClose, icon = "paw", isNew = isNew,
        onSave = { v ->
            val pic = v.str("pic")
            vm.save(c.with(*listOf("species", "sex", "born", "neuter", "vaccine", "vnext", "diet", "care", "her").map { it to v.str(it) }.toTypedArray()).copy(title = v.str("title").trim(), body = v.str("body"), images = if (pic.isBlank()) c.images.drop(1) else (listOf(pic) + c.images).distinct(), at = c.at.ifBlank { TimeUtil.nowIso() }), v.str("title").trim())
            // 下次打疫苗的日子跟日曆是同一件
            if (v.str("vnext") != c.d("vnext")) vm.exec {
                val id = "ev_vax_${c.id}"
                val old = database.calendarEventDao().getById(id)
                if (v.str("vnext").isBlank()) old?.let { delete(it) }
                else save((old ?: app.everley.lifaos.data.local.entity.CalendarEventEntity(id, "", "pet", v.str("vnext"), allDay = true, colorHex = "#F7B267")).copy(title = "${v.str("title").trim()}打疫苗", date = v.str("vnext"), lastDoneDate = "", updatedAt = TimeUtil.nowIso()))
            }
            null
        },
        onDelete = if (isNew) null else ({ vm.delete(c) }),
    )
}

@Composable
fun ManyPets(vm: LifaViewModel, n: Int, onClose: () -> Unit) = CrudSheet(
    "一次加很多隻", listOf(FieldSpec.Pick("species", "種類", SPECIES.map { Option(it, it) }), FieldSpec.Lines("names", "名字", hint = "一行一隻")), mapOf("species" to "貓", "names" to emptyList<String>()), onDismiss = onClose, icon = "paw", isNew = true,
    onSave = { v ->
        val names = v.list("names").map { it.trim() }.filter { it.isNotEmpty() }
        if (names.isEmpty()) "至少寫一個名字" else {
            vm.exec { names.forEachIndexed { i, x -> save(RecordEntity(TimeUtil.newId("pt") + i, Rec.PETREC, title = x, tag = "card", sortOrder = n + i, at = TimeUtil.nowIso(), data = mapOf("species" to v.str("species")))) }; LifaMessenger.banner("${names.size} 隻都住進來了", "毛孩", "paw") }
            null
        }
    },
)

private val VET_Q = listOf("eat" to "吃喝", "poop" to "大小便", "act" to "活動力", "since" to "從什麼時候開始", "med" to "正在吃的藥", "ask" to "想問醫生的事")

/** 看醫生包：症狀、日期、照片整理成一頁，帶去給獸醫看。 */
@Composable
fun VetSheet(vm: LifaViewModel, v0: RecordEntity, pet: RecordEntity?, all: List<RecordEntity>, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val snapper = rememberSnapper()
    val v = all.firstOrNull { it.id == v0.id } ?: v0
    val saved = all.any { it.id == v0.id }
    var edit by remember { mutableStateOf(!saved) }
    val weight = all.filter { it.tag == "weight" && it.refId == v.refId }.maxByOrNull { it.at }
    if (edit) {
        CrudSheet(
            "${pet?.title.orEmpty()}看醫生", listOf(FieldSpec.Text("title", "怎麼了", required = true, placeholder = "例如：兩天沒什麼吃")) + VET_Q.map { FieldSpec.Text(it.first, it.second, multiline = it.first == "ask") },
            mapOf<String, Any?>("title" to v.title) + VET_Q.associate { it.first to v.d(it.first) }, onDismiss = { if (saved) edit = false else onClose() }, icon = "syringe", isNew = !saved,
            onSave = { x -> vm.save(v.with(*VET_Q.map { it.first to x.str(it.first) }.toTypedArray()).copy(title = x.str("title").trim()), "看醫生包"); edit = false; null }, onDelete = if (saved) ({ vm.delete(v); onClose() }) else null,
        )
        return
    }
    TeaSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Column(Modifier.snap(snapper).clip(RoundedCornerShape(22.dp)).background(Color(0xFFFFFDF6)).padding(18.dp)) {
                val ink = Color(0xFF4A3A2C); val ink2 = Color(0xFF7A6650)
                Text(pet?.title.orEmpty(), style = MaterialTheme.typography.headlineSmall, color = ink)
                Text(listOf(pet?.d("species"), pet?.d("sex"), pet?.d("born"), weight?.let { "%.1f 公斤（%s）".format(it.num, TimeUtil.dateOf(it.at)) }, pet?.d("neuter"), pet?.d("vaccine")?.takeIf { it.isNotBlank() }?.let { "疫苗：$it" }).filterNotNull().filter { it.isNotBlank() }.joinToString("・"), style = MaterialTheme.typography.bodyMedium, color = ink2)
                Text(v.title, style = MaterialTheme.typography.titleLarge, color = ink, modifier = Modifier.padding(top = 12.dp))
                Text("記錄日期　${TimeUtil.dateOf(v.at) ?: TimeUtil.today()}", style = MaterialTheme.typography.bodyMedium, color = ink2)
                VET_Q.filter { v.d(it.first).isNotBlank() }.forEach { (k, n) -> Row(Modifier.padding(top = 8.dp)) { Text(n, style = MaterialTheme.typography.labelLarge, color = ink2, modifier = Modifier.width(112.dp)); Text(v.d(k), style = MaterialTheme.typography.bodyLarge, color = ink, modifier = Modifier.weight(1f)) } }
                v.images.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { Pic(it, Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(14.dp)).viewable(v.images, v.images.indexOf(it), v.title), edge = 820) }; if (row.size == 1) Spacer(Modifier.weight(1f)) } }
            }
            PhotoStrip(v.images, { vm.save(v.copy(images = it)) }, Modifier.padding(top = 12.dp))
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("改內容", { edit = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "edit")
                NookButton("傳成圖片", { co.launch { snapper.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "看醫生_${pet?.title}"), "image/png", "看醫生包") } } }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "image")
                NookButton("PDF", { co.launch { snapper.bitmap()?.let { ShareOut.send(ctx, pdfOf(ctx, listOf(it), "看醫生_${pet?.title}.pdf"), "application/pdf", "看醫生包") } } }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "scroll")
            }
            CareNote("兔子半天不吃不便、貓一整天不吃、喘或站不起來，都不要等明天，現在就打電話問醫院。", "paw")
        }
    }
}
