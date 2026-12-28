// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/ClosetScreen.kt
package app.everley.lifaos.ui.screens.daily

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.BodyBook
import app.everley.lifaos.data.content.ClosetBook
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.AddTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

private fun RecordEntity.vibes() = d("vibes").split('、').filter { it.isNotBlank() }
private fun RecordEntity.warms() = d("warm").split('、').filter { it.isNotBlank() }

/** 衣櫃：拍下現有的衣服、記住穿起來開心的組合，照今天的氣質和溫度挑一套；還有鏡子小卡。 */
@Composable
fun ClosetScreen(scope: AppScope) {
    val vm = scope.vm
    var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.ifBlank { "today" }) }
    val all = vm.recs(Rec.OUTFIT)
    val clothes = all.filter { it.tag == "item" }
    val sets = all.filter { it.tag == "set" }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    var editSet by remember { mutableStateOf<RecordEntity?>(null) }
    var type by rememberSaveable { mutableStateOf("") }
    if (tab == "clothes") app.everley.lifaos.ui.components.Thumb("放一件", "camera") { edit = RecordEntity(TimeUtil.newId("cl"), Rec.OUTFIT, tag = "item", data = mapOf("type" to type.ifBlank { "上衣" })) }
    ScreenList {
        item { SegTabs(listOf(ChipOption("today", "今天", "sun"), ChipOption("clothes", "衣服", "shirt"), ChipOption("sets", "搭配", "heart"), ChipOption("mirror", "鏡子", "mirror")), tab, { tab = it }) }
        when (tab) {
            "clothes" -> {
                item { ChoiceChipRow(listOf(ChipOption("", "全部 ${clothes.size}")) + ClosetBook.types.map { t -> ChipOption(t, "$t ${clothes.count { it.d("type") == t }}") }, type, { type = it }) }
                val list = clothes.filter { type.isBlank() || it.d("type") == type }
                if (list.isEmpty()) item { EmptyState("拍一件最常穿的放進來就好，不用整個衣櫃。", icon = "shirt", starter = "cloth", action = { NookButton("放一件", { edit = RecordEntity(TimeUtil.newId("cl"), Rec.OUTFIT, tag = "item", data = mapOf("type" to type.ifBlank { "上衣" })) }, icon = "camera") }) }
                list.chunked(3).forEach { row -> item(key = row.first().id) { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { c -> ClothTile(c, Modifier.weight(1f)) { edit = c } }; repeat(3 - row.size) { Spacer(Modifier.weight(1f)) } } } }
                item { AddTile("放一件衣服進來", { edit = RecordEntity(TimeUtil.newId("cl"), Rec.OUTFIT, tag = "item", data = mapOf("type" to type.ifBlank { "上衣" })) }) }
            }
            "sets" -> {
                if (sets.isEmpty()) item { EmptyState("穿起來開心的那套，拍一張或勾幾件衣服，下次不用想。", icon = "heart", action = { NookButton("記一套", { editSet = RecordEntity(TimeUtil.newId("st"), Rec.OUTFIT, tag = "set") }, icon = "plus") }) }
                sets.forEach { s -> item(key = s.id) { SetCard(vm, s, clothes) { editSet = s } } }
                item { AddTile("記一套穿起來開心的", { editSet = RecordEntity(TimeUtil.newId("st"), Rec.OUTFIT, tag = "set") }) }
            }
            "mirror" -> mirror(vm)
            else -> today(vm, clothes, sets) { tab = "clothes" }
        }
    }
    edit?.let { c -> ClothEditor(vm, c, clothes.none { it.id == c.id }) { edit = null } }
    editSet?.let { s -> SetEditor(vm, s, sets.none { it.id == s.id }, clothes) { editSet = null } }
}

@Composable
private fun ClothTile(c: RecordEntity, modifier: Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    Column(modifier.clip(RoundedCornerShape(24.dp)).background(p.surface).clickable(role = Role.Button, onClick = onClick).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(19.dp)).background(p.surface2), contentAlignment = Alignment.Center) {
            if (c.images.isNotEmpty()) Pic(c.images.first(), Modifier.fillMaxSize(), edge = 480, description = c.title) else LifaIcon(ClosetBook.icons[c.d("type")] ?: "shirt", null, size = 44.dp)
        }
        Text(c.title.ifBlank { c.d("type") }, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
        if (c.vibes().isNotEmpty()) Hint(c.vibes().take(2).joinToString("・"))
    }
}

@Composable
internal fun SetCard(vm: LifaViewModel, s: RecordEntity, clothes: List<RecordEntity>, onEdit: () -> Unit) {
    val p = LifaTheme.colors
    val parts = s.d("items").split(',').mapNotNull { id -> clothes.firstOrNull { it.id == id } }
    LifaCard(onClick = onEdit) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (s.images.isNotEmpty()) Pic(s.images.first(), Modifier.size(84.dp, 104.dp).clip(RoundedCornerShape(22.dp)), edge = 480, description = s.title)
            else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { parts.take(2).forEach { c -> Box(Modifier.size(62.dp).clip(RoundedCornerShape(18.dp)).background(p.surface2), contentAlignment = Alignment.Center) { if (c.images.isNotEmpty()) Pic(c.images.first(), Modifier.fillMaxSize(), edge = 220) else LifaIcon(ClosetBook.icons[c.d("type")] ?: "shirt", null, size = 32.dp) } } }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.title.ifBlank { "一套" }, style = MaterialTheme.typography.titleMedium, color = p.ink)
                Hint((s.vibes() + s.warms()).joinToString("・").ifBlank { "點一下補上氣質和溫度" })
                if (s.num > 0) TagChip("穿過 ${s.num.toInt()} 次", Modifier.padding(top = 6.dp), icon = "check", accent = p.leaf)
            }
            NookButton("今天穿", { vm.save(s.copy(num = s.num + 1, at = TimeUtil.nowIso()), s.title.ifBlank { "這一套" }); SoundFx.play(Cue.HANGER); LifaMessenger.banner("今天就這套。${listOf("很好看。", "我喜歡這個顏色。", "袖子要捲起來嗎？").random()}", "霖蘅", "fan") }, kind = ButtonKind.LEAF, small = true)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.today(vm: LifaViewModel, clothes: List<RecordEntity>, sets: List<RecordEntity>, onAdd: () -> Unit) {
    item(key = "today") {
        val p = LifaTheme.colors
        val player by vm.player.collectAsStateWithLifecycle()
        val looks = vm.recs(Rec.LOOK)
        val now = looks.firstOrNull { it.id == player.lookId }
        val guess = ClosetBook.vibes.firstOrNull { v -> now != null && (v in now.title || v in now.body || v in now.data.values.joinToString(" ")) }.orEmpty()
        val m = TimeUtil.today().monthValue
        var vibe by rememberSaveable(guess) { mutableStateOf(guess) }
        var warm by rememberSaveable { mutableStateOf(when (m) { 6, 7, 8, 9 -> "熱"; 12, 1, 2 -> "冷"; 3, 11 -> "涼"; else -> "剛好" }) }
        var seed by rememberSaveable { mutableIntStateOf(0) }
        val fitSets = sets.filter { (vibe.isBlank() || it.vibes().isEmpty() || vibe in it.vibes()) && (it.warms().isEmpty() || warm in it.warms()) }.sortedBy { it.at }
        fun pick(vararg t: String): RecordEntity? {
            val pool = clothes.filter { it.d("type") in t && (it.warms().isEmpty() || warm in it.warms()) }
            val best = pool.filter { vibe.isBlank() || vibe in it.vibes() }.ifEmpty { pool }
            return if (best.isEmpty()) null else best[(TimeUtil.today().toEpochDay().toInt() + seed * 7 + t.size) % best.size]
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LeadCard("shirt", "今天想當誰？", if (now != null) "今天的我：${now.title}" else "選一個氣質和溫度，我幫你挑", p.sakura) {
                FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { ClosetBook.vibes.forEach { v -> Chip(v, vibe == v, { vibe = if (vibe == v) "" else v }) } }
                Text("現在的溫度", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { ClosetBook.warm.forEach { w -> Chip(w, warm == w, { warm = w }) } }
            }
            if (fitSets.isNotEmpty()) { SetCard(vm, fitSets[seed % fitSets.size], clothes) {}; if (fitSets.size > 1) NookButton("換一套", { seed++; SoundFx.play(Cue.HANGER) }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "refresh") }
            else {
                val one = listOfNotNull(pick("連身")).takeIf { seed % 2 == 0 && it.isNotEmpty() } ?: listOfNotNull(pick("上衣"), pick("下身")).ifEmpty { listOfNotNull(pick("連身")) }
                val look = one + listOfNotNull(if (warm in setOf("涼", "冷")) pick("外套") else null, pick("鞋子"))
                if (look.isEmpty()) EmptyState("衣櫃還是空的。放兩三件最常穿的，明天就能幫你挑。", icon = "shirt", action = { NookButton("去放衣服", onAdd, icon = "plus") })
                else LifaCard {
                    Text("這樣配看看", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { look.take(4).forEach { c -> ClothTile(c, Modifier.weight(1f)) {} }; repeat((3 - look.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) } }
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("換一套", { seed++; SoundFx.play(Cue.HANGER) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh")
                        NookButton("穿起來開心，記住它", { vm.save(RecordEntity(TimeUtil.newId("st"), Rec.OUTFIT, title = listOf(vibe, warm).filter { it.isNotBlank() }.joinToString("・"), tag = "set", num = 1.0, at = TimeUtil.nowIso(), data = mapOf("items" to look.joinToString(",") { it.id }, "vibes" to vibe, "warm" to warm)), "這一套") }, Modifier.weight(1.4f), kind = ButtonKind.SAKURA, icon = "heart")
                    }
                }
            }
        }
    }
}

private fun LazyListScope.mirror(vm: LifaViewModel) {
    item(key = "mirror") {
        val p = LifaTheme.colors
        val all = vm.recs(Rec.MIRROR)
        var i by rememberSaveable { mutableIntStateOf((TimeUtil.today().toEpochDay() % BodyBook.mirrorAsk.size).toInt()) }
        var t by app.everley.lifaos.ui.components.rememberDraft("mirror")
        var past by remember { mutableStateOf<RecordEntity?>(null) }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LeadCard("mirror", "鏡子小卡", "寫一句中性的描述，或一個喜歡的地方。寫不出來就跳過。", p.ice) {
                Text(BodyBook.mirrorAsk[i % BodyBook.mirrorAsk.size], style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = 14.dp))
                TeaField(t, { t = it }, "寫在這裡", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 2)
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("換一題", { i++; SoundFx.play(Cue.PAGE) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh")
                    NookButton("收起來", {
                        if (t.isNotBlank()) { vm.save(RecordEntity(TimeUtil.newId("mi"), Rec.MIRROR, title = BodyBook.mirrorAsk[i % BodyBook.mirrorAsk.size], body = t.trim(), at = TimeUtil.nowIso()), "鏡子小卡"); t = ""; i++ }
                    }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", enabled = t.isNotBlank())
                }
            }
            if (all.isNotEmpty()) NookButton("翻一張以前寫的", { past = all.filter { it.id != past?.id }.randomOrNull() ?: all.first(); SoundFx.play(Cue.PAGE) }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "sparkle")
            past?.let { r ->
                LifaCard(accent = p.star) {
                    Hint("${r.title}・${TimeUtil.friendly(r.at)}")
                    Text(r.body, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp))
                    NookButton("撕掉這張", { vm.delete(r); past = null }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "x", small = true)
                }
            }
        }
    }
}

@Composable
private fun ClothEditor(vm: LifaViewModel, c: RecordEntity, isNew: Boolean, onClose: () -> Unit) {
    CrudSheet(
        if (isNew) "放一件衣服進來" else "編輯衣服", listOf(
            FieldSpec.Picture("pic", "照片", round = false), FieldSpec.Text("title", "叫它什麼", placeholder = "例如：蘑菇毛衣"), FieldSpec.Pick("type", "種類", ClosetBook.types.map { Option(it, it) }),
            FieldSpec.Chips("vibes", "氣質", ClosetBook.vibes.map { Option(it, it) }), FieldSpec.Chips("warm", "適合的溫度", ClosetBook.warm.map { Option(it, it) }), FieldSpec.Text("body", "想記的事", multiline = true),
        ),
        mapOf("pic" to c.images.firstOrNull().orEmpty(), "title" to c.title, "type" to c.d("type"), "vibes" to c.vibes(), "warm" to c.warms(), "body" to c.body),
        onDismiss = onClose, icon = "shirt", isNew = isNew, form = "cloth", recall = setOf("vibes", "warm"),
        onSave = { v -> vm.save(c.with("type" to v.str("type").ifBlank { "上衣" }, "vibes" to v.list("vibes").joinToString("、"), "warm" to v.list("warm").joinToString("、")).copy(title = v.str("title").trim(), body = v.str("body"), images = listOf(v.str("pic")).filter { it.isNotBlank() }, at = c.at.ifBlank { TimeUtil.nowIso() }), v.str("title").ifBlank { "衣服" }); null },
        onDelete = if (isNew) null else ({ vm.delete(c) }),
    )
}

@Composable
private fun SetEditor(vm: LifaViewModel, s: RecordEntity, isNew: Boolean, clothes: List<RecordEntity>, onClose: () -> Unit) {
    CrudSheet(
        if (isNew) "穿起來開心的一套" else "編輯這一套", listOf(
            FieldSpec.Picture("pic", "照片（可以不放）", round = false), FieldSpec.Text("title", "叫它什麼", placeholder = "例如：去便利商店也很帥的那套"),
            FieldSpec.Chips("items", "有哪幾件", clothes.map { Option(it.id, it.title.ifBlank { it.d("type") }) }), FieldSpec.Chips("vibes", "氣質", ClosetBook.vibes.map { Option(it, it) }), FieldSpec.Chips("warm", "適合的溫度", ClosetBook.warm.map { Option(it, it) }),
        ),
        mapOf("pic" to s.images.firstOrNull().orEmpty(), "title" to s.title, "items" to s.d("items").split(',').filter { it.isNotBlank() }, "vibes" to s.vibes(), "warm" to s.warms()),
        onDismiss = onClose, icon = "heart", isNew = isNew,
        onSave = { v -> vm.save(s.with("items" to v.list("items").joinToString(","), "vibes" to v.list("vibes").joinToString("、"), "warm" to v.list("warm").joinToString("、")).copy(title = v.str("title").trim(), images = listOf(v.str("pic")).filter { it.isNotBlank() }), v.str("title").ifBlank { "這一套" }); null },
        onDelete = if (isNew) null else ({ vm.delete(s) }),
    )
}
