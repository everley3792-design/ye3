// File: app/src/main/java/app/everley/lifaos/ui/screens/common/Common.kt
package app.everley.lifaos.ui.screens.common

import app.everley.lifaos.data.repository.Currency
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.local.entity.FragmentEntity
import app.everley.lifaos.data.local.entity.ItemDefEntity
import app.everley.lifaos.data.local.entity.LifeSkillEntity
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.local.entity.RewardSpec
import app.everley.lifaos.data.local.entity.RewardType
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.repository.LifaTags
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.TabularNumbers
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** 上下兩邊慢慢淡進紙裡，卡片不會被一刀切平。到底、到頂就不蓋。只多畫兩塊漸層，不多開圖層 */
fun Modifier.softEdges(state: androidx.compose.foundation.lazy.LazyListState, paper: androidx.compose.ui.graphics.Color): Modifier = this.drawWithContent {
    drawContent(); val h = 26.dp.toPx(); val t = 12.dp.toPx(); val none = paper.copy(alpha = 0f)
    if (state.canScrollForward) drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(none, paper), size.height - h, size.height), androidx.compose.ui.geometry.Offset(0f, size.height - h), androidx.compose.ui.geometry.Size(size.width, h))
    if (state.canScrollBackward) drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(paper, none), 0f, t), androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Size(size.width, t))
}

/** 每個 App 共用的捲動容器：左右留白、底部讓出膠囊列與快捷鈕。 */
@Composable
fun ScreenList(modifier: Modifier = Modifier, state: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(), content: LazyListScope.() -> Unit) {
    val born = remember { android.os.SystemClock.uptimeMillis() }
    val motion = LifaTheme.motion.enabled
    val paper = app.everley.lifaos.ui.components.paperColor()
    LazyColumn(
        modifier.fillMaxSize().softEdges(state, paper), state = state,
        contentPadding = PaddingValues(start = LifaTheme.sizes.gutter, end = LifaTheme.sizes.gutter, top = 6.dp, bottom = if (app.everley.lifaos.ui.components.ThumbSpot.now != null) 92.dp else 48.dp),
        verticalArrangement = Arrangement.spacedBy(LifaTheme.sizes.gap),
        content = { app.everley.lifaos.ui.components.StaggerScope(this, born, motion).content() },
    )
}

/** 每秒（或暫停時不動）更新一次的「現在」毫秒數，給倒數用。離開 App 就不動，一回來馬上對準。 */
@Composable
fun rememberNow(ticking: Boolean = true, periodMs: Long = 1000): Long {
    val owner = LocalLifecycleOwner.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(owner, ticking, periodMs) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            now = System.currentTimeMillis()
            while (ticking) { delay(periodMs); now = System.currentTimeMillis() }
        }
    }
    return now
}

/** 時鐘用的「幾點幾分」：跟手機右上角同一秒換分鐘。睡一晚醒來、換時區、改時間，也不會停在舊的那一分鐘。 */
@Composable
fun rememberMinute(): LocalDateTime {
    val owner = LocalLifecycleOwner.current
    var at by remember { mutableStateOf(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)) }
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                at = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
                delay((60_000L - System.currentTimeMillis() % 60_000L + 10L).coerceAtMost(5_000L))
            }
        }
    }
    return at
}

/** 一排小小的「花費／獎勵」數字：鈴錢、扭蛋券、星輝印章、台幣。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CostRow(bells: Int = 0, tickets: Int = 0, seals: Int = 0, twd: Int = 0, modifier: Modifier = Modifier, plus: Boolean = false) {
    val p = LifaTheme.colors
    val sign = if (plus) "+" else ""
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (bells != 0) MiniStat("bells", "$sign$bells", p.star)
        if (tickets != 0) MiniStat("ticket", "$sign$tickets", p.sakura)
        if (seals != 0) MiniStat("seal", "$sign$seals", p.indigo)
        if (twd != 0) MiniStat("wallet", "NT\$$twd", p.wood)
    }
}

@Composable
fun MiniStat(icon: String, text: String, color: Color, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(p.tint(color, 0.45f)), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 14.dp, tint = p.inkOf(color)) }
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelLarge.merge(TabularNumbers), color = p.ink)
    }
}

/** 市集頂端固定的「本週真實獎勵額度」條：超過就自動進冷靜箱，下週一再亮。 */
@Composable
fun MarketBudgetStrip(used: Int, bud: app.everley.lifaos.data.repository.RewardBudget, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    if (bud.limit < 0) return
    if (bud.freeOnly) {
        Row(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.mix(p.leaf, 0.2f)).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("leaf", null, size = 28.dp); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("這週是免費獎勵週", style = MaterialTheme.typography.labelLarge, color = p.ink)
                Text("扭蛋只會出不用錢的。有收入入帳之後，會自動撥一成當獎勵額度。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
            }
        }
        return
    }
    val budget = bud.limit
    val frac = if (budget <= 0) 0f else used.toFloat() / budget
    val color = if (frac >= 1f) p.indigo else if (frac >= 0.8f) p.orange else p.leaf
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("wallet", null, size = 18.dp, tint = p.inkOf(color))
            Spacer(Modifier.width(6.dp))
            Text("本週真實獎勵", style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.weight(1f))
            Text("NT\$$used / $budget", style = MaterialTheme.typography.labelLarge.merge(TabularNumbers), color = p.ink2)
        }
        Spacer(Modifier.height(6.dp))
        LifaProgressBar(frac.coerceIn(0f, 1f), color = color, height = 8.dp)
        if (frac >= 1f) {
            Spacer(Modifier.height(4.dp))
            Text("這週的額度用完了。想要的東西會先放進冷靜箱，下週一就能兌換。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
        }
    }
}

/** 一個標籤（任務、技能、奇遇共用）。 */
@Composable
fun TagPill(tagId: String, modifier: Modifier = Modifier, glow: Boolean = false) {
    val p = LifaTheme.colors
    val t = LifaTags.get(tagId)
    val c = t?.colorHex?.let { app.everley.lifaos.ui.theme.hexColor(it) } ?: p.mint
    Row(
        modifier.clip(RoundedCornerShape(50)).background(p.tint(c, if (glow) 0.55f else 0.25f)).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LifaIcon(t?.icon ?: "tag", null, size = 12.dp, tint = p.inkOf(c))
        Spacer(Modifier.width(3.dp))
        Text(t?.name ?: tagId, style = MaterialTheme.typography.labelSmall, color = p.inkOf(c))
    }
}

/** 共用的下拉選項。 */
object Opts {
    val tiers: List<Option> = QuestTier.pyramid.map { Option(it, QuestTier.label(it)) }
    val energy: List<Option> = listOf(Option("any", "都可以")) + EnergyMode.entries.map { Option(it.name.lowercase(), it.label) }
    val tags: List<Option> = LifaTags.all.map { Option(it.id, it.name) }
    val rewardTypes: List<Option> get() = listOf(
        Option(RewardType.BELLS, Currency.bells), Option(RewardType.TICKETS, Currency.tickets), Option(RewardType.SEALS, Currency.seals),
        Option(RewardType.FRAGMENT, "碎片"), Option(RewardType.REAL, "真實獎勵"), Option(RewardType.TITLE, "稱號詞彙"), Option(RewardType.ITEM, "道具"),
        Option(RewardType.STICKER, "貼紙"), Option(RewardType.ROOM, "家具"),
    )
    val rarities: List<Option> = listOf("N", "R", "SR", "SSR").map { Option(it, it) }
    val icons: List<Option> = listOf(
        "star", "flag", "leaf", "heart", "drop", "moon", "sun", "book", "brush", "feather", "wand", "gem", "cards", "paw", "home", "coffee",
        "noodle", "bed", "gamepad", "timer", "bells", "gift", "tree", "chat", "bulb", "swirl", "sword", "hammer", "compass", "scroll",
    ).map { Option(it, it) }

    fun skills(list: List<LifeSkillEntity>): List<Option> = listOf(Option("", "（自動判斷）")) + list.map { Option(it.id, it.name) }
    fun fragments(list: List<FragmentEntity>): List<Option> = listOf(Option("", "（不掉落）")) + list.map { Option(it.id, it.name) }
    fun items(list: List<ItemDefEntity>): List<Option> = listOf(Option("", "（無）")) + list.map { Option(it.id, it.name) }
}

/** 獎勵描述（通行證、寶箱、扭蛋獎品共用）。 */
fun rewardText(r: RewardSpec, fragments: List<FragmentEntity>, items: List<ItemDefEntity> = emptyList()): String = when (r.type) {
    RewardType.BELLS -> "${Currency.bells} ×${r.amount}"
    RewardType.TICKETS -> "${Currency.tickets} ×${r.amount}"
    RewardType.SEALS -> "${Currency.seals} ×${r.amount}"
    RewardType.FRAGMENT -> "${fragments.firstOrNull { it.id == r.fragmentId }?.name ?: "碎片"} ×${r.amount.coerceAtLeast(1)}"
    RewardType.REAL -> r.text.ifBlank { r.label.ifBlank { "真實獎勵" } }
    RewardType.TITLE -> "稱號詞彙：${r.text}"
    RewardType.STICKER -> "${app.everley.lifaos.data.content.StickerBook.setOf(r.text)?.name.orEmpty()}貼紙"
    RewardType.ROOM -> "家具：${app.everley.lifaos.data.content.RoomCatalog.nameOf(r.text)}"
    RewardType.ITEM -> "${items.firstOrNull { it.id == r.itemId }?.name ?: "道具"} ×${r.amount.coerceAtLeast(1)}"
    else -> r.label.ifBlank { r.text }
}.let { if (r.label.isNotBlank() && r.type != RewardType.REAL) r.label else it }

fun rewardIcon(type: String): String = when (type) {
    RewardType.BELLS -> "bells"; RewardType.TICKETS -> "ticket"; RewardType.SEALS -> "seal"; RewardType.FRAGMENT -> "gem"
    RewardType.REAL -> "gift"; RewardType.TITLE -> "crown"; RewardType.ITEM -> "chest"; RewardType.STICKER -> "sticker"; RewardType.ROOM -> "sofa"; else -> "star"
}

fun rarityColorHex(r: String): String = when (r) { "SSR" -> "#FFB84D"; "SR" -> "#B39CE6"; "R" -> "#7FCBEA"; else -> "#C9BFA8" }

/** 文字表單裡「一行一項」轉成清單。 */
fun String.lines2(): List<String> = lines().map { it.trim() }.filter { it.isNotEmpty() }

/** 讀一張資料表（Batch 4 畫面共用）。key 要全域唯一。 */
@Composable
fun <T> app.everley.lifaos.ui.LifaViewModel.rows(
    key: String,
    source: (app.everley.lifaos.data.local.LifaDatabase) -> kotlinx.coroutines.flow.Flow<List<T>>,
): List<T> {
    val list by table(key, source).collectAsStateWithLifecycle()
    return list
}

/** 區塊標題＋右邊「新增」。 */
@Composable
fun AddHeader(title: String, onAdd: (() -> Unit)?, addText: String = "新增") {
    app.everley.lifaos.ui.components.SectionHeader(title) {
        if (onAdd != null) app.everley.lifaos.ui.components.NookButton(addText, onAdd, kind = app.everley.lifaos.ui.components.ButtonKind.GHOST, icon = "plus", small = true)
    }
}

/** 一段說明小字。 */
@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = LifaTheme.colors.ink2, modifier = modifier)
}

/** 分鐘數 ↔「HH:mm」。 */
fun minToHm(m: Int): String = "%02d:%02d".format((m / 60).coerceIn(0, 23), (m % 60).coerceIn(0, 59))
fun hmToMin(s: String, fallback: Int): Int {
    val parts = s.trim().split(':')
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return fallback
    val mm = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return (h.coerceIn(0, 23) * 60 + mm.coerceIn(0, 59))
}
