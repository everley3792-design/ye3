// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/PeopleScreen.kt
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.PeopleBook
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.SocialMath
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.AddTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Portrait
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

/** 人際：社交電量、慢慢回、退一步的句子、朋友小卡。 */
@Composable
fun PeopleScreen(scope: AppScope) {
    val vm = scope.vm
    var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.ifBlank { "battery" }) }
    val costs = vm.recs(Rec.SOCIALCOST)
    val later = vm.recs(Rec.REPLYLATER)
    val friends = vm.recs(Rec.FRIEND)
    var friend by remember { mutableStateOf<RecordEntity?>(null) }
    var reply by remember { mutableStateOf<RecordEntity?>(null) }
    ScreenList {
        item { SegTabs(listOf(ChipOption("battery", "電量", "battery"), ChipOption("later", "慢慢回", "mail"), ChipOption("away", "退一步", "shield"), ChipOption("friends", "朋友", "heart")), tab, { tab = it }) }
        when (tab) {
            "later" -> {
                item(key = "llead") { LeadCard("mail", "慢慢回", "想回但沒力氣的訊息放這裡。放多久都不會變紅，也不會催你。", LifaTheme.colors.ice) }
                val open = later.filter { it.state != "done" }
                if (open.isEmpty()) item { EmptyState("這裡是空的，很安靜。", icon = "mail") }
                open.sortedBy { it.at }.forEach { r -> item(key = r.id) { ReplyCard(vm, r) { reply = r } } }
                item { AddTile("放一則進來", { reply = RecordEntity(TimeUtil.newId("rl"), Rec.REPLYLATER, body = PeopleBook.openers.random()) }) }
                val done = later.count { it.state == "done" }
                if (done > 0) item { Hint("回過 $done 則，慢慢回也是有回。", Modifier.padding(start = 6.dp)) }
            }
            "away" -> away()
            "friends" -> {
                item(key = "flead") { LeadCard("heart", "朋友小卡", "他們喜歡什麼、上次聊到哪裡。下次開口就不用從頭想。", LifaTheme.colors.sakura) }
                if (friends.isEmpty()) item { EmptyState("先寫一個最近有聊天的人。", icon = "heart", action = { NookButton("寫一個人", { friend = RecordEntity(TimeUtil.newId("fd"), Rec.FRIEND) }, icon = "plus") }) }
                friends.sortedByDescending { it.fav }.forEach { f -> item(key = f.id) { FriendCard(vm, f) { friend = f } } }
                item { AddTile("加一張朋友小卡", { friend = RecordEntity(TimeUtil.newId("fd"), Rec.FRIEND) }) }
            }
            else -> battery(vm, costs)
        }
    }
    friend?.let { f ->
        val new = friends.none { it.id == f.id }
        CrudSheet(
            if (new) "朋友小卡" else "編輯", listOf(FieldSpec.Picture("pic", "照片或圖"), FieldSpec.Text("title", "怎麼叫他們", required = true), FieldSpec.Text("body", "喜歡什麼、不喜歡什麼", multiline = true), FieldSpec.Text("last", "上次聊到哪裡", multiline = true), FieldSpec.Text("how", "怎麼聯絡比較好", placeholder = "例如：打字就好，不要打電話"), FieldSpec.Text("bday", "生日", placeholder = "例如：3/14"), FieldSpec.Toggle("fav", "難過的時候可以找")),
            mapOf("pic" to f.images.firstOrNull().orEmpty(), "title" to f.title, "body" to f.body, "last" to f.d("last"), "how" to f.d("how"), "bday" to f.d("bday"), "fav" to f.fav), onDismiss = { friend = null }, icon = "heart", isNew = new,
            onSave = { v -> vm.save(f.with("last" to v.str("last"), "how" to v.str("how"), "bday" to v.str("bday")).copy(title = v.str("title").trim(), body = v.str("body"), images = listOf(v.str("pic")).filter { it.isNotBlank() }, fav = v["fav"] == true, at = TimeUtil.nowIso()), v.str("title").trim()); null },
            onDelete = if (new) null else ({ vm.delete(f) }),
        )
    }
    reply?.let { r ->
        val new = later.none { it.id == r.id }
        CrudSheet(
            if (new) "慢慢回一則" else "編輯", listOf(FieldSpec.Text("title", "要回誰", required = true), FieldSpec.Text("what", "他說了什麼（可以不寫）", multiline = true), FieldSpec.Text("body", "想回的話", multiline = true, hint = "先放一句現成的開頭，之後再改")),
            mapOf("title" to r.title, "what" to r.d("what"), "body" to r.body), onDismiss = { reply = null }, icon = "mail", isNew = new,
            onSave = { v -> vm.save(r.with("what" to v.str("what")).copy(title = v.str("title").trim(), body = v.str("body"), at = r.at.ifBlank { TimeUtil.nowIso() }), v.str("title").trim()); null },
            onDelete = if (new) null else ({ vm.delete(r) }),
        )
    }
}

/** 一排小電池，點第幾格就是幾格。 */
@Composable
private fun Cells(n: Int, onPick: ((Int) -> Unit)? = null) {
    val p = LifaTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        (1..5).forEach { i -> Box(Modifier.size(34.dp, 26.dp).clip(RoundedCornerShape(9.dp)).background(if (i <= n) p.mix(p.leaf, 0.75f) else p.surface2).then(if (onPick != null) Modifier.clickable(role = Role.Button) { SoundFx.play(Cue.PICK); onPick(i) } else Modifier)) }
    }
}

private fun LazyListScope.battery(vm: LifaViewModel, list: List<RecordEntity>) {
    item(key = "blead") {
        val p = LifaTheme.colors
        var what by rememberSaveable { mutableStateOf("") }
        var n by rememberSaveable { mutableIntStateOf(2) }
        LeadCard("battery", "社交電量", "出門或回訊息之前先估一下，回來再補實際花掉多少。", p.leaf) {
            TeaField(what, { what = it }, "等一下要做什麼？例如：跟朋友吃飯", Modifier.fillMaxWidth().padding(top = 12.dp))
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { Text("估 $n 格", style = MaterialTheme.typography.labelLarge, color = p.ink); Spacer(Modifier.width(12.dp)); Cells(n) { n = it } }
            NookButton("先記下來", { vm.save(RecordEntity(TimeUtil.newId("sb"), Rec.SOCIALCOST, title = what.trim(), num = n.toDouble(), state = "plan", at = TimeUtil.nowIso()), what.trim()); what = "" }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "check", enabled = what.isNotBlank())
        }
    }
    list.filter { it.state == "plan" }.forEach { r ->
        item(key = r.id) {
            val p = LifaTheme.colors
            LifaCard(accent = p.star) {
                Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("估了 ${r.num.toInt()} 格・${TimeUtil.friendly(r.at)}") }; NookButton("沒去", { vm.delete(r) }, kind = ButtonKind.GHOST, small = true) }
                Text("實際花了多少？", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                Cells(0) { k -> vm.save(r.copy(num2 = k.toDouble(), state = "done", until = TimeUtil.nowIso())); LifaMessenger.banner(if (k > 3) "辛苦了。接下來什麼都不用做。" else "回來就好。", "霖蘅", "fan") }
            }
        }
    }
    val done = list.filter { it.state == "done" }
    if (done.isNotEmpty()) {
        item(key = "bsum") { val p = LifaTheme.colors; LifaCard { Text(SocialMath.summary(list), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("記了 ${done.size} 次") } }
        done.sortedByDescending { it.until }.take(20).forEach { r ->
            item(key = r.id) {
                val p = LifaTheme.colors
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(r.title, style = MaterialTheme.typography.titleSmall, color = p.ink); Hint("估 ${r.num.toInt()}・實際 ${r.num2.toInt()}・${TimeUtil.friendly(r.until)}") }
                    Cells(r.num2.toInt())
                }
            }
        }
    }
}

@Composable
private fun ReplyCard(vm: LifaViewModel, r: RecordEntity, onEdit: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    LifaCard(onClick = onEdit) {
        Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
        if (r.d("what").isNotBlank()) Hint("「${r.d("what").take(60)}」")
        if (r.images.isNotEmpty()) app.everley.lifaos.ui.components.Pic(r.images.first(), Modifier.padding(top = 8.dp).fillMaxWidth().aspectRatio(1.8f).clip(RoundedCornerShape(20.dp)), edge = 820)
        Text(r.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("複製", { ShareOut.copy(ctx, r.body, "慢慢回") }, kind = ButtonKind.SOFT, icon = "copy", small = true)
            NookButton("換一個開頭", { val first = PeopleBook.openers.firstOrNull { r.body.startsWith(it) }; val next = PeopleBook.openers.filter { it != first }.random(); vm.save(r.copy(body = if (first != null) next + r.body.removePrefix(first) else if (r.body.isBlank()) next else "$next\n${r.body}")) }, kind = ButtonKind.GHOST, small = true)
            NookButton("回了", { vm.save(r.copy(state = "done", until = TimeUtil.nowIso())); SoundFx.play(Cue.MSG_OUT); LifaMessenger.banner("回得剛剛好。", "霖蘅", "fan") }, kind = ButtonKind.LEAF, icon = "check", small = true)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.away() {
    item(key = "alead") { LeadCard("shield", "退一步的句子", "先傳一句，整段關係就不用斷掉。每個情況有三種語氣，點一下就複製。", LifaTheme.colors.indigo) }
    PeopleBook.away.forEach { a ->
        item(key = "aw_" + a.when_) {
            val p = LifaTheme.colors
            val ctx = LocalContext.current
            LifaCard {
                Text(a.when_, style = MaterialTheme.typography.titleMedium, color = p.ink)
                listOf("溫和" to a.soft, "很短" to a.short, "清楚" to a.firm).forEach { (k, t) ->
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(p.surface2).clickable(role = Role.Button) { ShareOut.copy(ctx, t, a.when_) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TagChip(k, accent = when (k) { "溫和" -> p.leaf; "很短" -> p.star; else -> p.indigo })
                        Spacer(Modifier.width(10.dp))
                        Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f))
                        LifaIcon("copy", null, size = 18.dp, tint = p.ink3)
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendCard(vm: LifaViewModel, f: RecordEntity, onEdit: () -> Unit) {
    val p = LifaTheme.colors
    LifaCard(onClick = onEdit, accent = if (f.fav) p.sakura else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Portrait(f.images.firstOrNull().orEmpty(), size = 58.dp, background = p.surface2) { Text(f.title.take(1), style = MaterialTheme.typography.titleLarge, color = p.ink) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(f.title, style = MaterialTheme.typography.titleLarge, color = p.ink)
                Hint(listOf(f.d("bday").takeIf { it.isNotBlank() }?.let { "生日 $it" }, f.d("how").takeIf { it.isNotBlank() }).filterNotNull().joinToString("・").ifBlank { "點一下補上" })
            }
            if (f.fav) TagChip("可以找", icon = "heart", accent = p.sakura)
        }
        if (f.body.isNotBlank()) Text(f.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp))
        val gifts = vm.recs(Rec.GIFT).filter { it.refId == f.id }.sortedByDescending { it.at }
        var gift by remember { mutableStateOf<RecordEntity?>(null) }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("gift", null, size = 24.dp)
            Text(if (gifts.isEmpty()) "還沒記過送什麼" else "送過 " + gifts.take(3).joinToString("、") { it.title }, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            NookButton("記一樣", { gift = RecordEntity(TimeUtil.newId("gf"), Rec.GIFT, refId = f.id, at = TimeUtil.nowIso()) }, kind = ButtonKind.SOFT, small = true)
        }
        if (gifts.size > 3) Hint(gifts.drop(3).take(6).joinToString("　") { it.title })
        gift?.let { g -> CrudSheet("送給${f.title}", listOf(FieldSpec.Text("t", "送了什麼", required = true), FieldSpec.Text("b", "他們的反應"), FieldSpec.Number("n", "多少錢", max = 999_999.0)), mapOf("t" to "", "b" to "", "n" to 0), onDismiss = { gift = null }, icon = "gift", isNew = true, onSave = { v -> vm.save(g.copy(title = v.str("t").trim(), body = v.str("b").trim(), num = (v["n"] as? Number)?.toDouble() ?: 0.0), v.str("t").trim()); null }) }
        if (f.d("last").isNotBlank()) Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(p.surface2).padding(12.dp)) { Text("上次聊到　${f.d("last")}", style = MaterialTheme.typography.bodyMedium, color = p.ink) }
    }
}
