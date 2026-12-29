// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/FoodScreen.kt
package app.everley.lifaos.ui.screens.daily

import app.everley.lifaos.data.repository.LIST_FOOD
import app.everley.lifaos.data.repository.listAdd
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.LivingBook
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.repository.FOOD_NOW
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.KitRec
import app.everley.lifaos.data.repository.ate
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ToggleRow
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.num
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.FoodFilter
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import kotlin.random.Random

/** 今天吃什麼：抽三個、冰箱、菜單。不算熱量，也不評分。 */
@Composable
fun FoodScreen(scope: AppScope) {
    var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.ifBlank { "meal" }) }
    val tabs: @Composable () -> Unit = { SegTabs(listOf(ChipOption("meal", "這一餐", "rice"), ChipOption("draw", "抽三個", "gacha"), ChipOption("fridge", "冰箱", "fridge"), ChipOption("menu", "菜單", "list")), tab, { tab = it }) }
    when (tab) { "meal" -> MealTab(scope, tabs); "fridge" -> FridgeTab(scope, tabs) { tab = "draw" }; "menu" -> MenuTab(scope, tabs); else -> DrawTab(scope, tabs) { tab = "fridge" } }
}

private fun needs(d: RecordEntity) = d.d("need").split('、', ',', '，').map { it.trim() }.filter { it.isNotEmpty() }
private fun match(need: String, stock: RecordEntity) = app.everley.lifaos.data.content.FoodAvailability.match(need,stock.title)
/** 還有幾天到期；沒填日期就是 null。 */
internal fun daysLeft(r: RecordEntity): Long? = runCatching { LocalDate.parse(r.until.take(10)) }.getOrNull()?.let { TimeUtil.daysBetween(TimeUtil.today(), it) }
private fun price(d: RecordEntity) = if (d.tag == "home") "在家" else if (d.num > 0) "約 ${GameMath.formatNt(d.num.toLong())}" else "出門"
private fun effort(d: RecordEntity) = when (d.num2.toInt()) { 1 -> "不太用動"; 2 -> "動一下"; else -> "有力氣再做" }

/** 依花費、力氣、家裡有的東西抽三個；快到期的食材會往前排。 */
private fun draw(all: List<RecordEntity>, fridge: List<RecordEntity>, cost: String, power: Int, filter: FoodFilter, last: Set<String>, strict:Boolean=false, reported:Set<String> = emptySet(), customMax:Double?=null): List<RecordEntity> {
    val stock=fridge.filter{app.everley.lifaos.data.content.FoodAvailability.usable(it.until,TimeUtil.today())};val haveNames=stock.map{it.title}.toSet()
    fun ok(d: RecordEntity) = d.state != "off" && d.num2 <= power && !filter.isBlocked(d.title + " " + d.d("need")) && app.everley.lifaos.data.content.FoodAvailability.eligible(d.title,d.tag=="home",needs(d),reported,haveNames,strict) && app.everley.lifaos.data.content.FoodAvailability.withinBudget(d.tag=="home",d.num,customMax) &&
        when (cost) { "home" -> d.tag == "home"; "100" -> d.tag == "home" || d.num in 1.0..100.0; "250" -> d.tag == "home" || d.num in 1.0..250.0; else -> true }
    // 昨天和今天吃過的先不出現
    val recent = setOf(TimeUtil.todayKey(), TimeUtil.today().minusDays(1).toString())
    val pool = all.filter { ok(it) && it.id !in last && it.until.take(10) !in recent }.ifEmpty { all.filter { ok(it) } }.toMutableList()
    val sky = app.everley.lifaos.net.SkyStore.now.value
    fun weight(d: RecordEntity): Double {
        var w = (if (d.fav) 2.4 else 1.0) * app.everley.lifaos.data.content.Fit.dish(d.title, sky?.feels?.toDouble(), sky?.kind in setOf(app.everley.lifaos.net.SkyKind.RAIN, app.everley.lifaos.net.SkyKind.POUR, app.everley.lifaos.net.SkyKind.STORM))
        if (d.tag == "home") {
            val n = needs(d)
            val have = n.count { x -> stock.any { match(x, it) } || reported.any{app.everley.lifaos.data.content.FoodAvailability.match(x,it)} }
            w += if (n.isNotEmpty()) 2.0 * have / n.size else 0.0
            if (stock.any { f -> (daysLeft(f) ?: 99L) in 0L..3L && n.any { match(it, f) } }) w += 3.0
            if (stock.isNotEmpty() && n.isNotEmpty() && have == 0) w *= 0.35
        }
        return w
    }
    val out = ArrayList<RecordEntity>()
    while (out.size < 3 && pool.isNotEmpty()) {
        // 在家和出門各至少一個，選項才不會太像
        val side = out.map { it.tag }.distinct().singleOrNull()?.takeIf { out.size == 2 }
        val from = pool.filter { side == null || it.tag != side }.ifEmpty { pool }
        val total = from.sumOf { weight(it) }
        var r = Random.nextDouble() * total
        val pick = from.firstOrNull { r -= weight(it); r <= 0 } ?: from.last()
        out += pick; pool.remove(pick)
    }
    return out
}

@Composable
private fun DrawTab(scope: AppScope, tabs: @Composable () -> Unit, onFridge: () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val dishes = vm.recs(KitRec.DISH)
    val fridge = vm.recs(KitRec.FRIDGE)
    val foods = vm.rows("excludedFoods") { it.excludedFoodDao().observeAll() }
    val filter = remember(foods) { FoodFilter(foods) }
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val chosen = vm.recs("meta").firstOrNull { it.id == FOOD_NOW && TimeUtil.dateOf(it.at) == TimeUtil.today() }?.let { m -> dishes.firstOrNull { it.id == m.refId } }
    var cost by rememberSaveable { mutableStateOf("all") };var custom by rememberSaveable{mutableStateOf("")};var available by rememberSaveable{mutableStateOf("")};var strict by rememberSaveable{mutableStateOf(false)}
    val reported=app.everley.lifaos.data.content.FoodAvailability.names(available);val stock=fridge.filter{app.everley.lifaos.data.content.FoodAvailability.usable(it.until,TimeUtil.today())}
    var power by rememberSaveable { mutableIntStateOf(0) }
    val pw = if (power > 0) power else when (prefs.energy) { EnergyMode.LOW -> 1; EnergyMode.SURGE -> 3; else -> 2 }
    var ids by rememberSaveable { mutableStateOf(listOf<String>()) }
    var turn by rememberSaveable { mutableIntStateOf(0) }
    var done by remember { mutableStateOf<RecordEntity?>(null) }
    fun go() { ids = draw(dishes, stock, cost, pw, filter, ids.toSet(), strict, reported, if(cost=="custom")custom.toDoubleOrNull()?:0.0 else null).map { it.id }; turn++; SoundFx.play(Cue.DISH); if (ids.isEmpty()) app.everley.lifaos.ui.components.LifaMessenger.banner("找不到同時符合的餐點；可以直接記錄實際有的食物，或放寬一個條件。", "今天吃什麼", "rice") }
    val soon = fridge.filter { (daysLeft(it) ?: 99L) in 0L..3L }.sortedBy { daysLeft(it) }

    ScreenList {
        item { tabs() }
        if (chosen != null) item(key = "now") {
            LifaCard(accent = p.star) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon(chosen.d("icon").ifBlank { "rice" }, null, size = 46.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text("今天吃：${chosen.title}", style = MaterialTheme.typography.titleLarge, color = p.ink); if (chosen.body.isNotBlank()) Hint(chosen.body) }
                }
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("吃過了", { done = chosen }, Modifier.weight(1.4f), kind = ButtonKind.LEAF, icon = "check")
                    NookButton("換一個", { vm.exec { database.recordDao().deleteById(FOOD_NOW) }; go() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh")
                }
            }
        }
        item(key = "ask") {
            LeadCard("rice", "今天吃什麼", "依預算、力氣與已知食材給三個選擇。實際吃了再記錄；價錢是估計。", p.orange) {
                Text("想花多少", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                Picks(listOf("home" to "在家就好", "100" to "100 以內", "250" to "250 以內","custom" to "自訂", "all" to "都可以"), cost) { cost = it }
                if(cost=="custom")TeaField(custom,{custom=it.filter(Char::isDigit).take(6)},"最多 NT$（估計）",Modifier.fillMaxWidth().padding(top=8.dp),number=true)
                TeaField(available,{available=it.take(240);ids=emptyList()},"現在能吃到什麼？例如：飯、豆腐、便當",Modifier.fillMaxWidth().padding(top=10.dp),lines=2)
                ToggleRow("只從目前有的食物建議",strict,{strict=it;ids=emptyList()},subtitle="依照你輸入或冰箱紀錄，未確認的餐點不列入。")
                Text("現在的力氣", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                Picks(listOf("1" to "不太想動", "2" to "普通", "3" to "可以煮"), "$pw") { power = it.toInt() }
                NookButton(if (ids.isEmpty()) "抽三個" else "再抽三個", { go() }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "gacha", big = true)
            }
        }
        val three = ids.mapNotNull { id -> dishes.firstOrNull { it.id == id } }
        three.forEachIndexed { i, d ->
            item(key = "pick_${turn}_${d.id}") {
                Pop(i, turn) {
                    val have = needs(d).filter { n -> stock.any { match(n, it) } || reported.any{app.everley.lifaos.data.content.FoodAvailability.match(n,it)} }
                    val lack = needs(d) - have.toSet()
                    val urgent = soon.filter { f -> needs(d).any { match(it, f) } }
                    LifaCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(58.dp).clip(CircleShape).background(p.mix(if (d.tag == "home") p.leaf else p.sakura, 0.26f)), contentAlignment = Alignment.Center) { LifaIcon(d.d("icon").ifBlank { "rice" }, null, size = 36.dp) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(d.title, style = MaterialTheme.typography.titleLarge, color = p.ink)
                                Text("${price(d)}・${effort(d)}", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                            }
                            NookButton("吃這個", { SoundFx.play(Cue.DISH); vm.save(RecordEntity(FOOD_NOW, "meta", refId = d.id, at = TimeUtil.nowIso())); ids = emptyList() }, kind = ButtonKind.LEAF, small = true)
                        }
                        val line = when { urgent.isNotEmpty() -> "剛好用掉快到期的${urgent.joinToString("、") { it.title }}"; have.isNotEmpty() && lack.isEmpty() -> "按目前紀錄，所需材料都有（請核對份量與保存狀況）"; have.isNotEmpty() -> "家裡有${have.joinToString("、")}，還差${lack.joinToString("、")}"; else -> d.body }
                        if (line.isNotBlank()) Text(line, style = MaterialTheme.typography.bodySmall, color = if (urgent.isNotEmpty()) p.inkOf(p.coral) else p.ink2, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
                    }
                }
            }
        }
        if (three.isEmpty()&&turn>0)item{LifaCard{Hint("這些條件暫時沒有配對。吃手邊方便的食物也可以，不必等推薦。");NookButton("直接記錄這餐",{scope.open("food/meal")},Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.SOFT,icon="rice")}}
        if (three.isEmpty() && chosen == null && turn==0) item { Pic("art:noodles", Modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(34.dp)), edge = 820) }
        if (soon.isNotEmpty()) item(key = "soon") {
            LifaCard(accent = p.coral, onClick = onFridge) {
                Text("快到期的", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text(soon.joinToString("、") { "${it.title}（${leftText(daysLeft(it))}）" }, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
            }
        }
        if (foods.isNotEmpty()) item { Hint("會避開：${foods.take(12).joinToString("、") { it.name }}。清單在「設定」的忌口清單裡改。") }
    }
    done?.let { d ->
        val used = stock.filter { f -> needs(d).any { match(it, f) } }
        AteSheet(d, used, { done = null }) { gone -> vm.act("吃飽了", "rice") { ate(d, gone) }; done = null }
    }
}

private fun leftText(d: Long?) = when { d == null -> "沒有日期"; d < 0 -> "過了 ${-d} 天"; d == 0L -> "今天"; d == 1L -> "明天"; else -> "還有 $d 天" }

private fun dueText(d: Long?) = when { d == null -> "沒有寫日期"; d < 0 -> "日期過了"; d == 0L -> "今天到期"; d == 1L -> "明天到期"; else -> "再 $d 天到期" }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Picks(list: List<Pair<String, String>>, on: String, onPick: (String) -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { list.forEach { (k, l) -> Chip(l, k == on, { onPick(k) }) } }

/** 一張一張翻出來。 */
@Composable
private fun Pop(i: Int, turn: Int, content: @Composable () -> Unit) {
    val v = remember(turn) { Animatable(0f) }
    val motion = LifaTheme.motion.enabled
    LaunchedEffect(turn) { if (!motion) { v.snapTo(1f); return@LaunchedEffect }; kotlinx.coroutines.delay(i * 130L); SoundFx.step(i + 1); v.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow)) }
    Box(Modifier.graphicsLayer { val x = v.value; alpha = x.coerceIn(0f, 1f); rotationX = (1 - x) * 70f; scaleX = 0.86f + 0.14f * x; scaleY = scaleX; cameraDistance = 14f * density }) { content() }
}

/** 吃過了：順便問哪些食材用完了。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AteSheet(d: RecordEntity, stock: List<RecordEntity>, onClose: () -> Unit, onOk: (List<RecordEntity>) -> Unit) {
    val p = LifaTheme.colors
    var gone by remember { mutableStateOf(setOf<String>()) }
    app.everley.lifaos.ui.screens.tea.TeaSheet(onClose) {
        Text("吃過${d.title}了", style = MaterialTheme.typography.titleLarge, color = p.ink)
        Text(if (stock.isEmpty()) "有吃到東西，這件事完成了。" else "哪些用完了？點一下就會從冰箱拿掉。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
        if (stock.isNotEmpty()) FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { stock.forEach { s -> Chip(s.title, s.id in gone, { gone = if (s.id in gone) gone - s.id else gone + s.id }) } }
        NookButton("記下來", { onOk(stock.filter { it.id in gone }) }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
    }
}

// ───────────────────────────── 冰箱 ─────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FridgeTab(scope: AppScope, tabs: @Composable () -> Unit, onDraw: () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val list = vm.recs(KitRec.FRIDGE).sortedBy { daysLeft(it) ?: 9999L }
    val dishes = vm.recs(KitRec.DISH)
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    var more by rememberSaveable { mutableStateOf(false) }
    val first = list.firstOrNull { (daysLeft(it) ?: 99L) in 0L..4L }
    val with = first?.let { f -> dishes.filter { d -> d.tag == "home" && d.state != "off" && needs(d).any { match(it, f) } }.take(3) }.orEmpty()
    ScreenList {
        item { tabs() }
        item(key = "top") {
            Box {
                Pic("art:fridge", Modifier.fillMaxWidth().aspectRatio(1.9f).clip(RoundedCornerShape(34.dp)), edge = 820)
                Column(Modifier.align(Alignment.BottomStart).padding(12.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xE6FFFDF4)).padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(if (list.isEmpty()) "冰箱裡還有什麼？" else "裡面有 ${list.size} 樣", style = MaterialTheme.typography.titleLarge, color = Color(0xFF4A3A2C))
                    Text(if (first != null) "先吃${first.title}，${dueText(daysLeft(first))}" else "快到期的會自己排前面", style = MaterialTheme.typography.bodySmall, color = Color(0xFF7A6552))
                }
            }
        }
        if (with.isNotEmpty() && first != null) item(key = "use") {
            LifaCard(accent = p.star, onClick = onDraw) {
                Text("用${first.title}可以做", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text(with.joinToString("・") { it.title }, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
            }
        }
        item(key = "quick") {
            LifaCard {
                Text("放進去", style = MaterialTheme.typography.titleMedium, color = p.ink)
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    LivingBook.stocks.take(if (more) 99 else 10).forEach { s ->
                        Chip(s.name, false, { SoundFx.play(Cue.FRIDGE); vm.save(RecordEntity(TimeUtil.newId("fr"), KitRec.FRIDGE, title = s.name, tag = s.where, until = TimeUtil.today().plusDays(s.days.toLong()).toString(), at = TimeUtil.nowIso()).with("icon" to s.icon, "guess" to "1"), s.name) }, icon = s.icon)
                    }
                    Chip(if (more) "收起來" else "更多", false, { more = !more }, icon = "dots")
                    Chip("自己寫", false, { edit = RecordEntity(TimeUtil.newId("fr"), KitRec.FRIDGE, tag = "冷藏", until = TimeUtil.today().plusDays(7).toString(), at = TimeUtil.nowIso()) }, icon = "edit")
                }
                Hint("日期先幫你估，包裝上寫的比較準。點一下可以改。", Modifier.padding(top = 8.dp))
            }
        }
        if (list.isEmpty()) item { EmptyState("放一樣進去，抽的時候就會先想到它。", icon = "fridge") }
        list.forEach { f ->
            item(key = f.id) {
                val d = daysLeft(f)
                val c = when { d == null -> p.ink3; d < 0 -> p.ink3; d <= 1 -> p.coral; d <= 4 -> p.star; else -> p.leaf }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(role = Role.Button) { edit = f }.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (f.images.isNotEmpty()) Pic(f.images.first(), Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)), edge = 220) else LifaIcon(f.d("icon").ifBlank { "jar" }, null, size = 34.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(f.title, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(f.tag + if ((d ?: 0) < 0) "・看一看、聞一聞，不確定就丟掉" else "", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                    }
                    TagChip(leftText(d), accent = c)
                    NookButton("用完", { SoundFx.play(Cue.BASKET); vm.undoable("${f.title}用完了，放進買菜清單", "basket") { delete(f); listAdd(LIST_FOOD, f.title, "fridge") } }, Modifier.padding(start = 8.dp), kind = ButtonKind.SOFT, small = true)
                }
            }
        }
    }
    edit?.let { f ->
        val isNew = list.none { it.id == f.id }
        CrudSheet(
            if (isNew) "放一樣進冰箱" else "編輯${f.title}", listOf(FieldSpec.Text("title", "是什麼", required = true), FieldSpec.Date("until", "什麼時候到期"), FieldSpec.Pick("tag", "放在哪裡", listOf("冷藏", "冷凍", "常溫").map { Option(it, it) }), FieldSpec.Picture("img", "照片", round = false)),
            mapOf("title" to f.title, "until" to f.until.take(10), "tag" to f.tag, "img" to f.images.firstOrNull().orEmpty()), onDismiss = { edit = null }, icon = "fridge", isNew = isNew, form = "fridge", recall = setOf("tag"),
            onSave = { v -> vm.save(f.copy(title = v.str("title").trim(), until = v.str("until"), tag = v.str("tag"), images = listOf(v.str("img")).filter { it.isNotBlank() }).with("guess" to "")); null }, onDelete = if (isNew) null else ({ vm.delete(f) }),
        )
    }
}

// ───────────────────────────── 菜單 ─────────────────────────────

@Composable
private fun MenuTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val all = vm.recs(KitRec.DISH)
    var side by rememberSaveable { mutableStateOf("home") }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    val list = when (side) { "fav" -> all.filter { it.fav }; "ate" -> all.filter { it.until.isNotBlank() }.sortedByDescending { it.until }; else -> all.filter { it.tag == side } }
    ScreenList {
        item { tabs() }
        item { app.everley.lifaos.ui.components.ChoiceChipRow(listOf(ChipOption("home", "在家"), ChipOption("out", "出門或外送"), ChipOption("fav", "愛吃的", "heart"), ChipOption("ate", "最近吃過", "clock")), side, { side = it }) }
        item { AddHeader("${list.size} 道", { edit = RecordEntity(TimeUtil.newId("dish"), KitRec.DISH, tag = if (side == "out") "out" else "home", num2 = 1.0, sortOrder = 900 + all.size) }, "加一道") }
        if (list.isEmpty()) item { EmptyState(if (side == "ate") "吃過之後會記在這裡，連續兩天不會抽到一樣的。" else "這裡還沒有，加一道你常吃的。", icon = "rice") }
        list.forEach { d ->
            item(key = d.id) {
                ListRow(
                    d.title + if (d.state == "off") "（不抽）" else "", subtitle = listOf(price(d), effort(d), d.d("times").takeIf { it.isNotBlank() }?.let { "吃過 $it 次" }.orEmpty()).filter { it.isNotBlank() }.joinToString("・"),
                    icon = d.d("icon").ifBlank { "rice" }, onClick = { edit = d },
                    trailing = { LifaIcon("heart", if (d.fav) "取消愛吃" else "愛吃", Modifier.clip(CircleShape).clickable { SoundFx.play(Cue.LIKE); vm.save(d.copy(fav = !d.fav)) }.padding(9.dp), size = 22.dp, tint = if (d.fav) p.ink else p.ink3) },
                )
            }
        }
    }
    edit?.let { d ->
        val isNew = all.none { it.id == d.id }
        CrudSheet(
            if (isNew) "加一道" else "編輯${d.title}",
            listOf(
                FieldSpec.Text("title", "叫什麼", required = true), FieldSpec.Pick("tag", "在哪裡吃", listOf(Option("home", "在家"), Option("out", "出門或外送"))), FieldSpec.Number("num", "大概多少錢", max = 9999.0),
                FieldSpec.Pick("eff", "要多少力氣", listOf(Option("1", "不太用動"), Option("2", "動一下"), Option("3", "有力氣再做"))), FieldSpec.Text("need", "要用到的東西", hint = "用頓號分開，例如：泡麵、蛋"), FieldSpec.Text("body", "一句提醒"),
                FieldSpec.Toggle("fav", "愛吃的，比較常抽到"), FieldSpec.Toggle("off", "先不要抽到"),
            ),
            mapOf("title" to d.title, "tag" to d.tag, "num" to d.num, "eff" to "${d.num2.toInt().coerceIn(1, 3)}", "need" to d.d("need"), "body" to d.body, "fav" to d.fav, "off" to (d.state == "off")), onDismiss = { edit = null }, icon = "rice", isNew = isNew, form = "dish", recall = setOf("num", "eff"),
            onSave = { v -> vm.save(d.copy(title = v.str("title").trim(), tag = v.str("tag"), num = v.num("num"), num2 = v.str("eff").toDoubleOrNull() ?: 1.0, body = v.str("body").trim(), fav = v.bool("fav"), state = if (v.bool("off")) "off" else "").with("need" to v.str("need").trim())); null },
            onDelete = if (isNew) null else ({ vm.delete(d) }),
        )
    }
}
