// File: app/src/main/java/app/everley/lifaos/ui/screens/spirit/SpiritPlus.kt
package app.everley.lifaos.ui.screens.spirit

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.SolarTerms
import app.everley.lifaos.data.content.SpellBook
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.ShiftLogEntity
import app.everley.lifaos.data.local.entity.ShiftMethodEntity
import app.everley.lifaos.data.local.entity.ShiftScriptEntity
import app.everley.lifaos.data.local.entity.TarotDeckEntity
import app.everley.lifaos.data.local.entity.TkLogEntity
import app.everley.lifaos.data.repository.TarotDraw
import app.everley.lifaos.data.repository.drawSpread
import app.everley.lifaos.data.repository.practiceSkill
import app.everley.lifaos.data.repository.tarotSerious
import app.everley.lifaos.data.repository.tkConditions
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.AddTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.CareNote
import app.everley.lifaos.ui.screens.daily.LeadCard
import app.everley.lifaos.ui.screens.daily.StepLine
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

// ───────────────────────────── 牌陣與牌組筆記 ─────────────────────────────

private val SPREADS = listOf(
    "今天的三層" to listOf("身體想說", "心想說", "先做的一件小事"), "選擇題" to listOf("現在的位置", "選 A 會遇到", "選 B 會遇到", "還沒看到的"), "一段關係" to listOf("我帶來的", "對方帶來的", "中間那條線", "可以退到哪裡"),
    "作品卡住了" to listOf("它想長成什麼", "卡在哪裡", "可以拿掉的", "下一筆"), "和霖蘅的一天" to listOf("她先注意到的", "我們一起做的", "睡前的一句話"), "新月種子" to listOf("要放下的", "要種下的", "需要的陽光", "發芽的樣子", "提醒"),
)

/** 自訂牌陣：選一個、寫想問的，每個位置一張牌。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpreadTab(vm: LifaViewModel, decks: List<TarotDeckEntity>) {
    val p = LifaTheme.colors
    val mine = vm.recs(Rec.SPREAD)
    val all = SPREADS + mine.map { it.title to it.body.lines().filter { l -> l.isNotBlank() } }
    var name by rememberSaveable { mutableStateOf(SPREADS.first().first) }
    var q by rememberSaveable { mutableStateOf("") }
    var out by remember { mutableStateOf<List<TarotDraw>>(emptyList()) }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    val spots = (all.firstOrNull { it.first == name } ?: all.first()).second
    val readings = vm.rows("tarotReadings") { it.tarotReadingDao().observeAll() }
    var on by remember { mutableStateOf(false) }
    if (on) TarotStage(vm, spots, out, readings, onDraw = { val n = name; val sp = spots; val qq = q.trim(); vm.exec { out = drawSpread(n, sp, qq) } }) { on = false }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LeadCard("cards", "牌陣", "位置可以自己寫。牌只是陪你想，決定還是你的。", p.indigo) {
            FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { all.forEach { (n, l) -> Chip("$n・${l.size}", n == name, { name = n; out = emptyList() }) } }
            TeaField(q, { q = it }, "想問什麼？（可以不寫）", Modifier.fillMaxWidth().padding(top = 12.dp))
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { spots.forEachIndexed { i, s -> TagChip("${i + 1} $s") } }
            NookButton("洗牌，翻開 ${spots.size} 張", { out = emptyList(); on = true }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.INDIGO, icon = "cards", big = true)
        }
        out.forEachIndexed { i, d ->
            LifaCard(accent = if (d.reading.reversed) null else p.star) {
                Text(spots.getOrElse(i) { "" }, style = MaterialTheme.typography.labelMedium, color = p.ink2)
                Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(d.card.art.ifBlank { "cards" }, null, size = 26.dp); Spacer(Modifier.width(8.dp)); Text(d.card.name + if (d.reading.reversed) "（逆位）" else "", style = MaterialTheme.typography.titleLarge, color = p.ink) }
                Text(if (d.reading.reversed) d.card.reversed else d.card.upright, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp))
            }
        }
        if (out.isNotEmpty() && tarotSerious(out.first().reading.question)) CareNote("這是重要的決定，再多問一個人：家人、醫師，或懂這件事的人。", "chat")
        mine.forEach { s -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.surface).clickable(role = Role.Button) { edit = s }.padding(12.dp)) { Text(s.title, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f)); Hint("${s.body.lines().count { it.isNotBlank() }} 張・編輯") } }
        AddTile("自己設計一個牌陣", { edit = RecordEntity(TimeUtil.newId("sp"), Rec.SPREAD) })
        DeckNotes(vm, decks)
    }
    edit?.let { s ->
        val new = mine.none { it.id == s.id }
        CrudSheet(
            if (new) "新的牌陣" else "編輯牌陣", listOf(FieldSpec.Text("title", "名字", required = true), FieldSpec.Lines("spots", "每個位置問什麼", hint = "一行一個，一行就是一張牌")), mapOf("title" to s.title, "spots" to s.body.lines().filter { it.isNotBlank() }), onDismiss = { edit = null }, icon = "cards", isNew = new,
            onSave = { v -> val l = v.list("spots").filter { it.isNotBlank() }.take(12); if (l.isEmpty()) "至少寫一個位置" else { vm.save(s.copy(title = v.str("title").trim(), body = l.joinToString("\n")), v.str("title").trim()); name = v.str("title").trim(); null } }, onDelete = if (new) null else ({ vm.delete(s) }),
        )
    }
}

/** 每一副牌各自的筆記：畫面給你的感覺、常常出現的牌、這副牌的個性。 */
@Composable
private fun DeckNotes(vm: LifaViewModel, decks: List<TarotDeckEntity>) {
    val p = LifaTheme.colors
    val notes = vm.recs("decknote")
    var id by rememberSaveable { mutableStateOf("") }
    val deck = decks.firstOrNull { it.id == id } ?: decks.firstOrNull() ?: return
    var t by app.everley.lifaos.ui.components.rememberDraft("deck:${deck.id}")
    LifaCard(accent = hexColor(deck.colorHex)) {
        Text("每副牌的筆記", style = MaterialTheme.typography.titleLarge, color = p.ink)
        ChoiceChipRow(decks.map { ChipOption(it.id, it.name) }, deck.id, { id = it }, Modifier.padding(top = 8.dp))
        TeaField(t, { t = it }, "這副牌今天的感覺、哪張牌的圖很特別……", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 2)
        NookButton("記在 ${deck.name}", { vm.save(RecordEntity(TimeUtil.newId("dn"), "decknote", body = t.trim(), refId = deck.id, at = TimeUtil.nowIso()), "牌組筆記"); t = "" }, Modifier.padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "edit", small = true, enabled = t.isNotBlank())
        notes.filter { it.refId == deck.id }.sortedByDescending { it.at }.take(12).forEach { n -> Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(n.body, style = MaterialTheme.typography.bodyLarge, color = p.ink); Hint(TimeUtil.friendly(n.at)) }; NookButton("刪", { vm.delete(n) }, kind = ButtonKind.GHOST, small = true) } }
    }
}

// ───────────────────────────── 小魔法 ─────────────────────────────

/** 小魔法配方：家裡有的東西就能做，火、鹽、精油和毛孩要分開。 */
@Composable
fun SpellTab(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val mine = vm.recs("spell")
    val done = vm.recs("spelllog")
    var open by rememberSaveable { mutableStateOf("") }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    val all = SpellBook.all + mine.map { SpellBook.Spell(it.id, it.title, "wand", it.d("need"), it.body.lines().filter { l -> l.isNotBlank() }, it.d("say"), it.d("warn")) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LeadCard("wand", "小魔法", "三分鐘以內，用家裡有的東西。做完就放下它。", p.sakura)
        all.forEach { s ->
            val on = open == s.id
            val n = done.count { it.refId == s.id }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(if (on) p.mix(p.sakura, 0.18f) else p.surface).clickable(role = Role.Button) { open = if (on) "" else s.id; SoundFx.play(if (on) Cue.FOLD_CLOSE else Cue.FOLD_OPEN) }.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon(s.icon, null, size = 32.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(s.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("需要：${s.need}") }
                    if (n > 0) TagChip("做過 $n 次")
                }
                if (on) {
                    s.steps.forEachIndexed { i, x -> StepLine(i + 1, x) }
                    if (s.say.isNotBlank()) Text("最後說：「${s.say}」", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 8.dp))
                    if (s.warn.isNotBlank()) CareNote(s.warn)
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("做好了", { vm.save(RecordEntity(TimeUtil.newId("sl"), "spelllog", title = s.name, refId = s.id, at = TimeUtil.nowIso())); vm.act(s.name, "wand") { practiceSkill("sk_witch", 10) }; open = "" }, kind = ButtonKind.LEAF, icon = "check", small = true)
                        mine.firstOrNull { it.id == s.id }?.let { r -> NookButton("編輯", { edit = r }, kind = ButtonKind.SOFT, icon = "edit", small = true) }
                    }
                }
            }
        }
        AddTile("寫一個自己的配方", { edit = RecordEntity(TimeUtil.newId("sx"), "spell") })
    }
    edit?.let { r ->
        val new = mine.none { it.id == r.id }
        CrudSheet(
            if (new) "自己的配方" else "編輯配方", listOf(FieldSpec.Text("title", "名字", required = true), FieldSpec.Text("need", "需要什麼"), FieldSpec.Lines("steps", "步驟", hint = "一行一步"), FieldSpec.Text("say", "最後說的話"), FieldSpec.Text("warn", "要小心的事", placeholder = "例如：火要熄掉、毛孩先出去")),
            mapOf("title" to r.title, "need" to r.d("need"), "steps" to r.body.lines().filter { it.isNotBlank() }, "say" to r.d("say"), "warn" to r.d("warn")), onDismiss = { edit = null }, icon = "wand", isNew = new,
            onSave = { v -> vm.save(r.with("need" to v.str("need"), "say" to v.str("say"), "warn" to v.str("warn")).copy(title = v.str("title").trim(), body = v.list("steps").joinToString("\n")), v.str("title").trim()); null }, onDelete = if (new) null else ({ vm.delete(r) }),
        )
    }
}

// ───────────────────────────── 節氣 ─────────────────────────────

/** 今天的節氣，或下一個節氣還有幾天；配一顆水晶和一杯茶。 */
@Composable
fun SolarCard() {
    val p = LifaTheme.colors
    val today = TimeUtil.today()
    val on = remember(today) { SolarTerms.on(today) }
    val (d, next) = remember(today) { SolarTerms.next(today) }
    val t = on ?: next
    LifaCard(accent = p.leaf) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (on != null) "今天是" else "下一個節氣", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                Text(t.name, style = MaterialTheme.typography.headlineMedium, color = p.ink)
            }
            if (on == null) TagChip("${d.monthValue}/${d.dayOfMonth}・${TimeUtil.daysBetween(today, d)} 天後", icon = "calendar", accent = p.star)
        }
        Text(t.line, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp))
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { TagChip(t.crystal, icon = "gem", accent = p.indigo); TagChip(t.tea, icon = "teacup", accent = p.leaf) }
    }
}

// ───────────────────────────── 念力的條件 ─────────────────────────────

val TK_MATERIAL = listOf("紙", "鋁箔", "羽毛", "棉線", "木片", "其他")
val TK_WIND = listOf("門窗關好", "冷氣開著", "電扇開著", "窗戶開著")
val TK_DIST = listOf("碰到", "5 公分", "20 公分", "50 公分以上")
val TK_HAND = listOf("手很冰", "一般", "手很熱")

@Composable
fun TkConditions(value: Map<String, String>, onChange: (Map<String, String>) -> Unit) {
    val p = LifaTheme.colors
    listOf(Triple("material", "材質", TK_MATERIAL), Triple("wind", "風", TK_WIND), Triple("dist", "手的距離", TK_DIST), Triple("hand", "手溫", TK_HAND)).forEach { (k, n, l) ->
        Text(n, style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        ChoiceChipRow(l.map { ChipOption(it, it) }, value[k].orEmpty(), { v -> onChange(value + (k to if (value[k] == v) "" else v)) })
    }
}

/** 什麼時候最順：同一個條件下，有動靜的比例。 */
@Composable
fun TkStats(logs: List<TkLogEntity>, conds: List<RecordEntity>) {
    val p = LifaTheme.colors
    if (logs.size < 3) return
    val s = remember(logs, conds) { tkConditions(logs, conds) }
    LifaCard {
        Text("什麼時候最順", style = MaterialTheme.typography.titleLarge, color = p.ink)
        s.forEach { (name, list) ->
            Text(name, style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 12.dp))
            list.take(4).forEach { c -> Row(Modifier.padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) { Text(c.label, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.width(104.dp)); LifaProgressBar(c.rate / 100f, Modifier.weight(1f), color = p.ice, height = 10.dp); Text("　${c.hit}/${c.n}", style = MaterialTheme.typography.labelMedium, color = p.ink2) } }
        }
        Hint("手的熱氣和房間的風也會讓它動。條件記得越清楚，越看得出哪一次不一樣。", Modifier.padding(top = 12.dp))
    }
}

// ───────────────────────────── Shifting 筆記 ─────────────────────────────

private val SENSES = listOf("看到" to "eye", "聽到" to "ear", "聞到" to "flower", "摸到" to "feather", "嚐到" to "bowl")
private val TEMPLATES = listOf(
    Triple("醒來的第一分鐘", "DR", "我睜開眼睛，先看到____。\n手邊是____，摸起來____。\n空氣裡有____的味道。\n我知道這裡是____，因為____。\n第一句話我對____說：「____」。"),
    Triple("一天的流程", "DR", "早上：____\n去的地方：____\n遇到的人：____\n中午吃：____\n下午做：____\n晚上回到：____\n今天最喜歡的一刻：____"),
    Triple("等待室", "WR", "這個房間的牆是____色。\n光從____照進來。\n椅子是____，坐下去____。\n桌上永遠有____。\n要去的門長這樣：____。\n想回來的時候，我就____。"),
)

/** 感官清單、方法比較、劇本模板。睡眠優先，熬夜的方法不排進來。 */
@Composable
fun ShiftNotes(vm: LifaViewModel, logs: List<ShiftLogEntity>, methods: List<ShiftMethodEntity>, scripts: List<ShiftScriptEntity>, onTemplate: (ShiftScriptEntity) -> Unit) {
    val p = LifaTheme.colors
    val senses = vm.recs("sense")
    val sleep = vm.recs(Rec.SLEEP).associateBy { it.tag }
    var sid by rememberSaveable { mutableStateOf("") }
    val script = scripts.firstOrNull { it.id == sid } ?: scripts.firstOrNull()
    var on by rememberSaveable { mutableStateOf("看到") }
    var t by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LifaCard(accent = p.indigo) {
            Text("感官清單", style = MaterialTheme.typography.titleLarge, color = p.ink)
            Hint("越小越好：杯子的缺口、樓梯第三階的聲音。")
            if (scripts.isNotEmpty()) ChoiceChipRow(scripts.take(20).map { ChipOption(it.id, it.title) }, script?.id.orEmpty(), { sid = it }, Modifier.padding(top = 8.dp))
            ChoiceChipRow(SENSES.map { ChipOption(it.first, it.first, it.second) }, on, { on = it }, Modifier.padding(top = 8.dp))
            TeaField(t, { t = it }, "${on}什麼？", Modifier.fillMaxWidth().padding(top = 8.dp), onSend = { if (t.isNotBlank()) { vm.save(RecordEntity(TimeUtil.newId("se"), "sense", title = t.trim(), tag = on, refId = script?.id.orEmpty(), at = TimeUtil.nowIso())); t = "" } })
            NookButton("加進清單", { vm.save(RecordEntity(TimeUtil.newId("se"), "sense", title = t.trim(), tag = on, refId = script?.id.orEmpty(), at = TimeUtil.nowIso())); t = "" }, Modifier.padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "plus", small = true, enabled = t.isNotBlank())
            SENSES.forEach { (s, ic) ->
                val l = senses.filter { it.refId == script?.id.orEmpty() && it.tag == s }
                if (l.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 10.dp)) { LifaIcon(ic, null, size = 22.dp); Spacer(Modifier.width(8.dp)); Column(Modifier.weight(1f)) { l.forEach { x -> Text(x.title, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.fillMaxWidth().clickable { vm.delete(x) }.padding(vertical = 3.dp)) } } }
            }
            if (senses.any { it.refId == script?.id.orEmpty() }) Hint("點一下某一行可以拿掉", Modifier.padding(top = 6.dp))
        }
        LifaCard {
            Text("方法比較", style = MaterialTheme.typography.titleLarge, color = p.ink)
            Hint("左邊是放鬆深度，右邊是那天晚上的睡眠（有記的話）。")
            val by = logs.groupBy { it.methodId }
            if (by.isEmpty()) Hint("練習幾次之後，這裡會排出來。", Modifier.padding(top = 8.dp))
            by.entries.sortedByDescending { it.value.size }.forEach { (id, l) ->
                val slept = l.mapNotNull { x -> TimeUtil.dateOf(x.at)?.let { d -> sleep[d.toString()] ?: sleep[d.plusDays(1).toString()] } }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(18.dp)).background(p.surface2).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(methods.firstOrNull { it.id == id }?.name ?: "沒有指定方法", style = MaterialTheme.typography.titleSmall, color = p.ink); Hint("${l.size} 次") }
                    TagChip("%.1f".format(l.map { it.depth }.average()), icon = "swirl", accent = p.indigo)
                    Spacer(Modifier.width(6.dp))
                    TagChip(if (slept.isEmpty()) "沒記睡眠" else "%.1f 小時".format(slept.map { it.num }.average()), icon = "sleep")
                }
            }
            CareNote("先睡飽。半夜特地醒來或整晚不睡的方法，會讓心情跟著晃，不放在這裡推薦。", "sleep")
        }
        LifaCard {
            Text("劇本模板", style = MaterialTheme.typography.titleLarge, color = p.ink)
            Hint("把底線換掉就是一篇。")
            TEMPLATES.forEach { (n, k, b) -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(p.surface2).clickable(role = Role.Button) { onTemplate(ShiftScriptEntity(id = TimeUtil.newId("ss"), kind = k, title = n, body = b)) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("scroll", null, size = 24.dp); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { Text(n, style = MaterialTheme.typography.titleSmall, color = p.ink); Hint(b.lineSequence().first()) }; LifaIcon("plus", null, size = 18.dp, tint = p.ink3) } }
        }
    }
}
