// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/OcScreen.kt
package app.everley.lifaos.ui.screens.manifest

import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.OcEntity
import app.everley.lifaos.data.local.entity.OcIdeaEntity
import app.everley.lifaos.data.local.entity.SpeciesEntity
import app.everley.lifaos.data.repository.rollOcTraits
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.DexProgress
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 連到這個角色（或物種）的作品，點一下打開那一張。圖只要在「作品」放一次。 */
@Composable
private fun WorkStrip(works: List<app.everley.lifaos.data.local.entity.RecordEntity>, open: (String) -> Unit) {
    if (works.isEmpty()) return
    androidx.compose.foundation.layout.Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        works.take(12).forEach { w -> app.everley.lifaos.ui.components.Pic(w.images.first(), Modifier.size(74.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)).clickable { open(w.id) }, edge = 220, description = w.title.ifBlank { "作品" }) }
    }
}

/** OC 工作室：角色、關係圖、世界觀百科、物種與靈感題（扭蛋與遠征帶回來的也會出現在這裡）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OcScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val personalRefs = vm.recs("meta").filter { it.id.startsWith("kumo_ref_") && it.d("url").startsWith("https://docs.google.com/") }
    val species = vm.rows("species") { it.speciesDao().observeAll() }
    val ocs = vm.rows("ocs") { it.ocDao().observeAll() }
    val ideas = vm.rows("ocIdeas") { it.ocIdeaDao().observeAll() }
    // 哪一張卡是我自己：護照裡的身份對到的那張
    val who by vm.who.collectAsStateWithLifecycle()
    val self = who.all.map { it.oc }.filter { it.isNotBlank() }.toSet()
    val works = vm.rows("rec_artwork") { it.recordDao().observeKind(app.everley.lifaos.data.local.entity.Rec.ARTWORK) }.filter { it.images.isNotEmpty() }
    var tab by rememberSaveable(scope.sub) { mutableStateOf(when { scope.sub == "map" -> "map"; scope.sub == "world" || scope.sub.startsWith("w/") -> "world"; scope.sub.startsWith("pass") || scope.sub == "species" -> "species"; scope.sub == "ideas" -> "ideas"; else -> "oc" }) }
    var pass by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.substringAfter("pass/", "")) }
    val passport = species.firstOrNull { it.id == pass }
    if (passport != null) { SpeciesPassport(scope, passport) { pass = "" }; return }
    var one by rememberSaveable(scope.sub) { mutableStateOf(if (scope.sub.startsWith("c/")) scope.sub.substringAfter("c/") else "") }
    var term by rememberSaveable(scope.sub) { mutableStateOf(if (scope.sub.startsWith("w/")) scope.sub.substringAfter("w/") else "") }
    var world by rememberSaveable { mutableStateOf("") }
    val worlds = vm.recs(OcRec.WORLD).sortedBy { it.sortOrder }; val wiki = vm.recs(OcRec.WIKI)
    var idea by app.everley.lifaos.ui.components.rememberDraft("oc:idea")
    var editOc by remember { mutableStateOf<OcEntity?>(null) }
    var newOc by remember { mutableStateOf(false) }
    var editSp by remember { mutableStateOf<SpeciesEntity?>(null) }
    var newSp by remember { mutableStateOf(false) }
    val pools = vm.rows("ocPools") { it.ocTraitPoolDao().observeAll() }
    var rolled by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var editPool by remember { mutableStateOf<app.everley.lifaos.data.local.entity.OcTraitPoolEntity?>(null) }

    val single = ocs.firstOrNull { it.id == one }; val entry = wiki.firstOrNull { it.id == term }
    if (entry == null && single == null && tab == "oc") app.everley.lifaos.ui.components.Thumb("新角色") { newOc = true }
    if (entry != null) WikiPage(scope, entry, wiki, ocs, { term = it }) { term = "" }
    else if (single != null) OcPage(scope, single, ocs, species, works.filter { it.d("oc") == single.id }, single.id in self, { editOc = single }) { one = "" }
    else ScreenList {
        if (tab == "ideas") item(key = "dex_progress") { DexProgress(vm, "OC 靈感收藏", "張", ideas.size, "sk_art", listOf(5, 10, 30), "扭蛋、遠征、骰子抽到的靈感都算。") }
        item { ChoiceChipRow(listOf(ChipOption("oc", "角色", "brush", ocs.size), ChipOption("map", "關係圖", "yarn"), ChipOption("world", "世界觀", "globe", wiki.size), ChipOption("species", "物種", "leaf", species.size), ChipOption("ideas", "靈感題", "bulb", ideas.count { !it.fav })), tab, { tab = it }) }
        when (tab) {
            "oc" -> {
                item { AddHeader("角色", { newOc = true }) }
                if (personalRefs.isNotEmpty()) item(key = "reference_docs") { LifaCard(accent = p.leaf) {
                    Text("我的角色原始設定", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Hint("私人參考資料；點開才會連到 Google 文件。")
                    personalRefs.forEach { ref -> ListRow(ref.title, subtitle = ref.body, icon = "book", onClick = { app.everley.lifaos.net.Online.open(context, ref.d("url")) }) }
                } }
                if (ocs.isEmpty()) item { EmptyState("還沒有角色。", icon = "brush", action = { NookButton("想一個角色", { newOc = true }, icon = "plus") }) }
                ocs.sortedWith(compareBy({ it.id !in self }, { !it.fav })).forEach { o ->
                    item(key = o.id) {
                        LifaCard(onClick = { app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.PAGE); one = o.id }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val oc = o.palette.firstOrNull()?.let { hexColor(it) } ?: p.sakura
                                app.everley.lifaos.ui.components.Portrait(o.imageUri, Modifier.padding(end = 10.dp), size = 56.dp, background = p.mix(oc, 0.4f)) { Text(app.everley.lifaos.ui.i18n.Lang.t(o.name).take(1), style = MaterialTheme.typography.titleLarge, color = p.inkOf(oc)) }
                                Column(Modifier.weight(1f)) {
                                    Text(o.name + if (o.fav) " ★" else "", style = MaterialTheme.typography.titleMedium, color = p.ink)
                                    if (o.id in self) TagChip("我", Modifier.padding(top = 4.dp), icon = "person", accent = p.star)
                                }
                                o.palette.take(5).forEach { hx -> Box(Modifier.padding(start = 3.dp).size(16.dp).clip(CircleShape).background(hexColor(hx))) }
                            }
                            val line = listOf(species.firstOrNull { it.id == o.speciesId }?.name.orEmpty(), o.pronouns).filter { it.isNotBlank() }.joinToString("・")
                            if (line.isNotBlank()) Text(line, style = MaterialTheme.typography.bodySmall, color = p.ink2)
                            if (o.personality.isNotBlank()) Text(o.personality, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            WorkStrip(works.filter { it.d("oc") == o.id }) { id -> scope.open("art/$id") }
                        }
                    }
                }
            }
            "map" -> item(key = "map") { OcBoard(vm, ocs, self) { newOc = true } }
            "world" -> worldTab(scope, worlds, wiki, world, { world = it }) { term = it }
            "species" -> {
                item { AddHeader("物種", { newSp = true }) }
                if (species.isEmpty()) item { EmptyState("還沒有物種。", icon = "leaf", action = { NookButton("想一個物種", { newSp = true }, icon = "plus") }) }
                species.forEach { s ->
                    item(key = s.id) {
                        LifaCard(accent = hexColor(s.colorHex), onClick = { editSp = s }) {
                            Text(s.name + if (s.closedSpecies) "（封閉物種）" else "", style = MaterialTheme.typography.titleMedium, color = p.ink)
                            if (s.description.isNotBlank()) Text(s.description, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 4, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            if (s.traits.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) { s.traits.forEach { TagChip(it) } }
                            WorkStrip(works.filter { it.d("species") == s.id }) { id -> scope.open("art/$id") }
                            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Hint("${ocs.count { it.speciesId == s.id }} 個角色", Modifier.weight(1f))
                                NookButton("護照和公開規則", { pass = s.id }, kind = ButtonKind.SOFT, icon = "passport", small = true)
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    LifaCard(accent = p.sakura) {
                        Text("隨機特徵組合", style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Hint("從特徵池各抽一個，靈感卡不喜歡就再抽。")
                        rolled.forEach { (k, v) -> Text("$k：$v", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp)) }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NookButton(if (rolled.isEmpty()) "抽一組" else "再抽一次", { vm.exec { rolled = rollOcTraits() } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "sparkle")
                            if (rolled.isNotEmpty()) NookButton("收進靈感匣", {
                                val now = TimeUtil.nowIso()
                                val title = listOfNotNull(rolled["場景"], rolled["髮型"], rolled["物種"]).joinToString("的").ifBlank { "隨機 OC" }
                                vm.save(OcIdeaEntity(id = TimeUtil.newId("oi"), title = title, source = "roll", note = rolled.entries.joinToString("／") { "${it.key}：${it.value}" }, at = now, updatedAt = now), "靈感卡")
                                rolled = emptyMap()
                            }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "bulb")
                        }
                        if (pools.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                pools.forEach { pl -> app.everley.lifaos.ui.components.PillToggle("${pl.name} ${pl.items.size}", false, { editPool = pl }, icon = "edit") }
                            }
                        }
                    }
                }
                item {
                    LifaCard {
                        OutlinedTextField(idea, { app.everley.lifaos.audio.SoundFx.type(); idea = it }, Modifier.fillMaxWidth(), label = { Text("突然想到的點子") })
                        Spacer(Modifier.height(8.dp))
                        NookButton("收進靈感匣", {
                            if (idea.isNotBlank()) { val now = TimeUtil.nowIso(); vm.save(OcIdeaEntity(id = TimeUtil.newId("oi"), title = idea.trim(), source = "manual", at = now, updatedAt = now)); idea = "" }
                        }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "bulb")
                    }
                }
                if (ideas.isEmpty()) item { EmptyState("靈感匣是空的。扭蛋和遠征會帶回靈感題。", icon = "bulb") }
                ideas.sortedWith(compareByDescending<OcIdeaEntity> { it.fav }.thenByDescending { it.at }).forEach { i ->
                    item(key = i.id) {
                        ListRow(
                            i.title, subtitle = when (i.source) { "gacha" -> "扭蛋"; "expedition" -> "遠征"; else -> "自己想到的" } + if (i.note.isNotBlank()) "・${i.note}" else "",
                            icon = "bulb", iconTint = if (i.fav) p.star else p.line,
                            trailing = {
                                Row {
                                    IconCircleButton(if (i.fav) "star" else "heart", if (i.fav) "取消收藏" else "收藏", { vm.save(i.copy(fav = !i.fav)) }, size = 40.dp, background = p.surface2)
                                    Spacer(Modifier.width(6.dp))
                                    IconCircleButton("trash", "放下這個點子", { vm.delete(i) }, size = 40.dp, background = p.surface2)
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (newOc || editOc != null) {
        val base = editOc ?: OcEntity(id = TimeUtil.newId("oc"), name = "")
        CrudSheet(
            title = if (editOc == null) "新增角色" else "編輯角色",
            fields = listOf(
                FieldSpec.Picture("imageUri", "立繪"), FieldSpec.Text("name", "名字", required = true), FieldSpec.Pick("speciesId", "物種", listOf(Option("", "（未指定）")) + species.map { Option(it.id, it.name) }),
                FieldSpec.Text("pronouns", "代稱"), FieldSpec.Text("personality", "個性", multiline = true), FieldSpec.Text("appearance", "外貌", multiline = true),
                FieldSpec.Lines("palette", "配色", hint = "一行一個色碼，例如 #F7A48B"), FieldSpec.Text("note", "備註", multiline = true), FieldSpec.Toggle("fav", "收藏"),
            ),
            initial = mapOf("imageUri" to base.imageUri, "name" to base.name, "speciesId" to base.speciesId, "pronouns" to base.pronouns, "personality" to base.personality, "appearance" to base.appearance, "palette" to base.palette, "note" to base.note, "fav" to base.fav),
            onDismiss = { newOc = false; editOc = null }, icon = "brush", isNew = editOc == null,
            onSave = { v ->
                val pal = v.list("palette").map { if (it.startsWith("#")) it else "#$it" }.filter { Regex("^#[0-9A-Fa-f]{6}$").matches(it) }
                vm.save(base.copy(imageUri = v.str("imageUri"), name = v.str("name").trim(), speciesId = v.str("speciesId"), pronouns = v.str("pronouns"), personality = v.str("personality"), appearance = v.str("appearance"), palette = pal, note = v.str("note"), fav = v.bool("fav")), v.str("name").trim())
                null
            },
            onDelete = editOc?.let { e -> { vm.delete(e); one = "" } },
        )
    }
    editPool?.let { pl ->
        CrudSheet(
            title = "特徵池：${pl.name}", fields = listOf(FieldSpec.Text("name", "名稱", required = true), FieldSpec.Lines("items", "內容", hint = "一行一個")),
            initial = mapOf("name" to pl.name, "items" to pl.items), onDismiss = { editPool = null }, icon = "sparkle", isNew = false,
            onSave = { v -> vm.save(pl.copy(name = v.str("name").trim(), items = v.list("items"))); null },
            onDelete = { vm.delete(pl) },
        )
    }
    if (newSp || editSp != null) {
        val base = editSp ?: SpeciesEntity(id = TimeUtil.newId("sp"), name = "")
        CrudSheet(
            title = if (editSp == null) "新增物種" else "編輯物種",
            fields = listOf(FieldSpec.Text("name", "物種名稱", required = true), FieldSpec.Text("description", "介紹", multiline = true), FieldSpec.Lines("traits", "特徵"), FieldSpec.Toggle("closedSpecies", "封閉物種"), FieldSpec.ColorPick("colorHex", "代表色")),
            initial = mapOf("name" to base.name, "description" to base.description, "traits" to base.traits, "closedSpecies" to base.closedSpecies, "colorHex" to base.colorHex),
            onDismiss = { newSp = false; editSp = null }, icon = "leaf", isNew = editSp == null,
            onSave = { v -> vm.save(base.copy(name = v.str("name").trim(), description = v.str("description"), traits = v.list("traits"), closedSpecies = v.bool("closedSpecies"), colorHex = v.str("colorHex").ifBlank { base.colorHex }), v.str("name").trim()); null },
            onDelete = editSp?.let { e -> { vm.delete(e) } },
        )
    }
}
