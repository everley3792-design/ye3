// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/EnglishScreens.kt
package app.everley.lifaos.ui.screens.growth

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.EnglishBook
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.VocabCardEntity
import app.everley.lifaos.data.repository.practiceSkill
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Portrait
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.LeadCard
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 英文：單字、閱讀、聽力、口說、寫作、文法、情境、OC。程度抓在 B2 往 C1。 */
@Composable
fun VocabScreen(scope: AppScope) {
    var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.ifBlank { "hub" }) }; var ref by rememberSaveable { mutableStateOf("") }; var scene by rememberSaveable { mutableIntStateOf(-1) }
    val tabs: @Composable () -> Unit = { ChoiceChipRow(listOf(ChipOption("hub", "路線", "book"), ChipOption("today", "今天", "sun"), ChipOption("cards", "單字", "cards"), ChipOption("read", "閱讀", "book"), ChipOption("hear", "聽力", "ear"), ChipOption("speak", "口說", "mic"), ChipOption("write", "寫作", "feather"), ChipOption("rule", "文法", "list"), ChipOption("scene", "對話", "teacup"), ChipOption("talk", "情境句", "chat"), ChipOption("oc", "OC 英文", "heart")), tab, { app.everley.lifaos.audio.Speak.stop(); ref = ""; tab = it }) }
    val go: (String, String) -> Unit = { k, r -> ref = r; when (k) { "words" -> tab = "cards"; "shadow" -> { ref = "shadow"; tab = "hear" }; "hear" -> { ref = "write"; tab = "hear" }; "talk" -> tab = "speak"; "scene" -> scene = app.everley.lifaos.data.content.EnglishPack.pack.scenes.indexOfFirst { it.title == r }.coerceAtLeast(0); else -> tab = k } }
    if (scene >= 0) { ScenePage(scope.vm, { scene = -1 }, scene); return }
    if (tab !in setOf("hub", "test", "use")) androidx.activity.compose.BackHandler { app.everley.lifaos.audio.Speak.stop(); ref = ""; tab = "hub" }
    when (tab) {
        "hub" -> EnglishHub(scope,tabs){tab=it}
        "today" -> TodayPage(scope.vm, tabs, go); "use" -> UsePage(scope.vm, ref) { tab = "today" }; "test" -> TestPage(scope.vm, { tab = "today" }, go)
        "oc" -> OcEnglish(scope, tabs); "talk" -> TalkPage(scope.vm, tabs); "read" -> ReadPage(scope.vm, tabs, ref); "hear" -> HearPage(scope.vm, tabs, ref); "speak" -> SpeakPage(scope.vm, tabs); "write" -> WritePage(scope.vm, tabs, ref); "rule" -> RulePage(scope.vm, tabs)
        "scene" -> ScreenList { item { tabs() }; app.everley.lifaos.data.content.EnglishPack.pack.scenes.forEachIndexed { i, s -> item(key = "sc$i") { app.everley.lifaos.ui.components.ListRow(s.title, subtitle = s.about, icon = if (i == 4) "teacup" else "chat", onClick = { SoundFx.play(Cue.OPEN); scene = i }) } } }
        else -> VocabCards(scope, tabs)
    }
}

/** 唸給我聽。按住會慢慢唸。 */
@Composable
internal fun SayButton(text: String, size: androidx.compose.ui.unit.Dp = 44.dp) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    fun go(slow: Boolean) = app.everley.lifaos.audio.Speak.say(ctx, text, slow) { LifaMessenger.banner("這支手機還沒有英文語音，到系統設定搜尋「文字轉語音」就能下載", "英文", "sound") }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(50)).background(p.mix(p.ice, 0.4f)).combinedClickable(role = Role.Button, onClickLabel = "唸給我聽", onLongClickLabel = "慢慢唸", onLongClick = { go(true) }) { go(false) },
        contentAlignment = Alignment.Center,
    ) { LifaIcon("sound", "唸給我聽，按住會唸慢一點", size = size * 0.52f) }
}

@Composable
private fun TalkPage(vm: LifaViewModel, tabs: @Composable () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    var id by rememberSaveable { mutableStateOf("work") }
    val s = EnglishBook.scenes.first { it.id == id }
    val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }
    var show by rememberSaveable(id) { mutableStateOf(listOf<Int>()) }
    var ear by rememberSaveable { mutableStateOf(false) }
    ScreenList {
        item { tabs() }
        item { ChoiceChipRow(EnglishBook.scenes.map { ChipOption(it.id, it.name, it.icon) }, id, { id = it }) }
        item { ChoiceChipRow(listOf(ChipOption("zh", "先看中文", "eye"), ChipOption("ear", "先聽英文", "ear")), if (ear) "ear" else "zh", { ear = it == "ear"; show = emptyList() }) }
        item { Hint(if (ear) "先聽，猜猜看在說什麼，再點開對答案。按住喇叭會唸慢一點。" else "先看中文想一下，點一下看英文。照著唸出聲音，唸錯也算。", Modifier.padding(horizontal = 6.dp)) }
        s.lines.forEachIndexed { i, l ->
            item(key = "${s.id}_$i") {
                val open = i in show
                LifaCard(accent = hexColor(s.colorHex), onClick = { SoundFx.play(if (open) Cue.FOLD_CLOSE else Cue.FOLD_OPEN); show = if (open) show - i else show + i }) {
                    if (ear) Row(verticalAlignment = Alignment.CenterVertically) {
                        SayButton(l.en, 52.dp); Spacer(Modifier.width(14.dp))
                        Text(if (open) l.zh else "第 ${i + 1} 句", style = MaterialTheme.typography.titleMedium, color = if (open) p.ink else p.ink2)
                    } else Text(l.zh, style = MaterialTheme.typography.titleMedium, color = p.ink)
                    if (open) {
                        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(l.en, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f))
                            if (!ear) { Spacer(Modifier.width(8.dp)); SayButton(l.en) }
                        }
                        if (l.tip.isNotBlank()) Hint(l.tip, Modifier.padding(top = 4.dp))
                        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NookButton("複製", { ShareOut.copy(ctx, l.en, "情境英文") }, kind = ButtonKind.SOFT, icon = "copy", small = true)
                            if (cards.any { it.word == l.en }) TagChip("在卡片裡了", icon = "check", accent = p.leaf)
                            else NookButton("變成卡片", { vm.save(VocabCardEntity(id = TimeUtil.newId("vc"), word = l.en, zh = l.zh, partOfSpeech = s.name, enDef = l.tip, source = "talk", createdAt = TimeUtil.nowIso()), "單字卡") }, kind = ButtonKind.LEAF, icon = "plus", small = true)
                        }
                    }
                }
            }
        }
    }
}

/** 每天一句介紹自己的 OC，填空就好，慢慢疊成一張英文角色卡。 */
@Composable
private fun OcEnglish(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val ocs = vm.rows("ocs") { it.ocDao().observeAll() }
    val all = vm.recs(Rec.OCEN)
    var who by rememberSaveable { mutableStateOf("") }
    val oc = ocs.firstOrNull { it.id == who } ?: ocs.firstOrNull()
    val mine = all.filter { it.refId == oc?.id }.sortedBy { it.sortOrder }
    val used = mine.map { it.sortOrder }.toSet()
    var i by rememberSaveable(oc?.id) { mutableIntStateOf(-1) }
    val idx = if (i >= 0) i else (EnglishBook.oc.indices.firstOrNull { it !in used } ?: 0)
    val name = oc?.name?.let { n -> Regex("[A-Za-z][A-Za-z'’ -]*").find(n)?.value?.trim() ?: n } ?: "Moss"
    val (en, zh) = EnglishBook.oc[idx]
    val first = en.replace("{n}", name).replaceFirstChar { it.uppercase() }
    var t by app.everley.lifaos.ui.components.rememberDraft("ocen:${oc?.id}:$idx", first)
    ScreenList {
        item { tabs() }
        if (oc == null) item { EmptyState("先到「OC」放一個角色，就能開始寫英文介紹。", icon = "heart", action = { NookButton("去放角色", { scope.open("oc") }, icon = "plus") }) }
        else {
            if (ocs.size > 1) item { ChoiceChipRow(ocs.take(30).map { ChipOption(it.id, it.name) }, oc.id, { who = it }) }
            item(key = "write") {
                LeadCard("feather", "今天介紹 ${oc.name}", "把底線換成你想的字，一句就好", p.sakura) {
                    Text(zh.replace("{n}", oc.name), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp))
                    TeaField(t, { t = it }, first, Modifier.fillMaxWidth().padding(top = 8.dp), lines = 2)
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("換一句", { i = (idx + 1) % EnglishBook.oc.size; SoundFx.play(Cue.PAGE) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh")
                        NookButton("寫好了", {
                            if ("___" in t) LifaMessenger.banner("還有底線沒換掉，寫中文也可以先放著", "OC 英文", "feather")
                            else {
                                vm.save(RecordEntity("ocen_${oc.id}_$idx", Rec.OCEN, title = t.trim(), body = zh, refId = oc.id, sortOrder = idx, at = TimeUtil.nowIso()))
                                app.everley.lifaos.ui.components.Drafts.clear("ocen:${oc.id}:$idx")
                                vm.act("OC 英文", "feather") { practiceSkill("sk_lang", 12) }
                                i = EnglishBook.oc.indices.firstOrNull { it !in used && it != idx } ?: 0
                            }
                        }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check")
                    }
                }
            }
            if (mine.isNotEmpty()) item(key = "sheet") {
                LifaCard(accent = p.star) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Portrait(oc.imageUri, size = 56.dp, background = p.surface2) { Text(app.everley.lifaos.ui.i18n.Lang.t(oc.name).take(1), style = MaterialTheme.typography.titleLarge, color = p.ink) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Text("$name's sheet", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("${mine.size} 句") }
                        NookButton("全部複製", { ShareOut.copy(ctx, mine.joinToString("\n") { it.title }, "OC 英文") }, kind = ButtonKind.SOFT, icon = "copy", small = true)
                    }
                    mine.forEach { r ->
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(r.title, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f))
                            SayButton(r.title, 36.dp); Spacer(Modifier.width(4.dp))
                            Box(Modifier.size(34.dp).clip(RoundedCornerShape(50)).clickable(role = Role.Button) { vm.delete(r) }, contentAlignment = Alignment.Center) { LifaIcon("x", "刪掉這句", size = 14.dp, tint = p.ink3) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnglishHub(scope:AppScope,tabs:@Composable ()->Unit,choose:(String)->Unit){
    val p=LifaTheme.colors
    ScreenList{
        item { tabs() }
        item(key="intro"){ LifaCard(accent=p.ice){
            Text("英文學習",style=MaterialTheme.typography.headlineSmall,color=p.ink)
            Hint("從目前的程度開始。課程、複習和各種練習都在這裡；課程進度沿用學院原本的紀錄。")
            NookButton("今天的練習",{choose("today")},Modifier.fillMaxWidth().padding(top=10.dp),kind=ButtonKind.LEAF,big=true,icon="sun")
        }}
        item(key="class"){LifaCard{
            Text("學院課程",style=MaterialTheme.typography.titleMedium,color=p.ink)
            Hint("B2–C1 起點可再依診斷調整；課程有固定進度，其他練習可以自由安排。")
            NookButton("English 11 · 春季",{scope.open("academy/course-eng11")},Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.SOFT,icon="book")
            NookButton("English 12 · 秋季",{scope.open("academy/course-eng12")},Modifier.fillMaxWidth().padding(top=6.dp),kind=ButtonKind.SOFT,icon="book")
            NookButton("進階 11：聽說、語塊與三軌基礎",{scope.open("academy/course-eng11plus")},Modifier.fillMaxWidth().padding(top=6.dp),kind=ButtonKind.SOFT,icon="feather")
            NookButton("進階 12：高階考試與國際實戰",{scope.open("academy/course-eng12plus")},Modifier.fillMaxWidth().padding(top=6.dp),kind=ButtonKind.SOFT,icon="feather")
            NookButton("高中學力鑑定・英文",{scope.open("academy/ged")},Modifier.fillMaxWidth().padding(top=6.dp),kind=ButtonKind.GHOST,icon="scroll")
        }}
        item(key="practice"){LifaCard{
            Text("獨立練習",style=MaterialTheme.typography.titleMedium,color=p.ink)
            listOf(Triple("cards","單字與複習","cards"),Triple("hear","聽力與發音","ear"),Triple("speak","口說","mic"),Triple("read","閱讀","book"),Triple("write","寫作","feather"),Triple("scene","日常對話","chat"),Triple("talk","情境與接案","teacup"),Triple("oc","OC 與世界觀英文","heart"),Triple("rule","文法工具","list")).forEach{(id,label,icon)->
                NookButton(label,{choose(id)},Modifier.fillMaxWidth().padding(top=5.dp),kind=ButtonKind.GHOST,icon=icon,small=true)
            }
        }}
    }
}
