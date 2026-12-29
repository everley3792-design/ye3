// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/DailyParts.kt
package app.everley.lifaos.ui.screens.daily

import app.everley.lifaos.ui.components.NookButton
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

/** 某一種通用紀錄的即時清單。 */
@Composable
fun LifaViewModel.recs(kind: String): List<RecordEntity> = rows("rec_$kind") { it.recordDao().observeKind(kind) }

/** 一個大圖示、標題、說明的頁首卡。 */
@Composable
fun LeadCard(icon: String, title: String, sub: String, accent: Color, content: @Composable ColumnScope.() -> Unit = {}) {
    val p = LifaTheme.colors
    LifaCard(accent = accent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(20.dp)).background(p.surface.copy(alpha = 0.8f)), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 36.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(sub) }
        }
        content()
    }
}

/** 一步一步的小圓點編號。 */
@Composable
fun StepLine(n: Int, text: String, done: Boolean = false, onClick: (() -> Unit)? = null) {
    val p = LifaTheme.colors
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).then(if (onClick != null) Modifier.clickable(role = Role.Checkbox, onClick = onClick) else Modifier).padding(vertical = 6.dp, horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(if (done) p.leaf else p.mix(LifaTheme.app, 0.22f)), contentAlignment = Alignment.Center) {
            if (done) LifaIcon("check", null, size = 16.dp, tint = Color.White) else Text("$n", style = MaterialTheme.typography.labelLarge, color = p.ink)
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = if (done) p.ink3 else p.ink, modifier = Modifier.weight(1f))
    }
}

/** 溫和的提醒框：安全相關的話放這裡，不藏在說明小字裡。 */
@Composable
fun CareNote(text: String, icon: String = "shield") {
    val p = LifaTheme.colors
    Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(20.dp)).background(p.mix(p.coral, 0.16f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon(icon, null, size = 24.dp)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f))
    }
}

fun agoText(iso: String): String {
    val d = TimeUtil.dateOf(iso) ?: return "還沒記過"
    return when (val n = TimeUtil.daysBetween(d, TimeUtil.today())) { 0L -> "今天"; 1L -> "昨天"; else -> "$n 天前" }
}

/** 在家住飯店：退房時間是隔天中午，過了就自動算退房，不用記得按。 */
fun stayOver(r: app.everley.lifaos.data.local.entity.RecordEntity): Boolean {
    val at = TimeUtil.parse(r.at)?.atZone(TimeUtil.zone)?.toLocalDateTime() ?: return true
    val out = (if (at.hour < 5) at.toLocalDate() else at.toLocalDate().plusDays(1)).atTime(12, 0)
    return java.time.LocalDateTime.now().isAfter(out)
}

/** 首頁的小紙條：熱天模式、今天的節氣、快吃完的飼料。沒有事情就什麼都不顯示。 */
@Composable
fun HomeNotes(scope: app.everley.lifaos.ui.navigation.AppScope) {
    val vm = scope.vm
    val ctx=androidx.compose.ui.platform.LocalContext.current;val sealed=app.everley.lifaos.ui.screens.safe.sealedNow(vm);val locked=app.everley.lifaos.ui.navigation.LockBook.all(ctx)
    fun canPreview(id:String)=app.everley.lifaos.ui.navigation.NavigationPolicy.previewAllowed(id,sealed,locked)
    val today = TimeUtil.todayKey()
    val heat = vm.recs("meta").any { it.id == "heat" && it.d("day") == TimeUtil.nightDay().toString() }
    val low = vm.recs(app.everley.lifaos.data.local.entity.Rec.FEED).mapNotNull { f -> app.everley.lifaos.data.repository.feedDays(f)?.takeIf { it <= 5 }?.let { f to it } }
    val meta = vm.recs("meta")
    val shrooms = meta.firstOrNull { it.id == app.everley.lifaos.data.repository.LAMP_NOW && it.state == "on" }?.let { app.everley.lifaos.data.repository.lampCount(app.everley.lifaos.data.repository.lampMinutes(it)) } ?: 0
    val soon = vm.recs(app.everley.lifaos.data.repository.KitRec.FRIDGE).filter { (daysLeft(it) ?: 9L) in 0L..1L }.minByOrNull { daysLeft(it) ?: 9L }
    val stay = vm.recs(app.everley.lifaos.data.repository.KitRec.STAY).firstOrNull { it.state == "in" && !stayOver(it) }
    val term = androidx.compose.runtime.remember(today) { app.everley.lifaos.data.content.SolarTerms.on(TimeUtil.today()) }
    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        BackupNote(scope)
        if (heat&&!sealed&&canPreview("body")) LyingCard(vm)
        if (shrooms > 0&&canPreview("sats")) NoteRow("mushroom", "床邊長了 $shrooms 朵蘑菇", "起床的話來收") { scope.open("sats/lamp") }
        soon?.takeIf{canPreview("food")}?.let { f -> NoteRow("fridge", "${f.title}${if (f.d("guess") == "1") "大概" else ""}${if (daysLeft(f) == 0L) "今天" else "明天"}到期", "可以先吃它") { scope.open("food/fridge") } }
        stay?.takeIf{canPreview("outing")}?.let { r -> NoteRow("key", r.title.substringBefore('，').let { "你住在" + (if (it.firstOrNull()?.isDigit() == true) " " else "") + it }, r.body) { scope.open("outing/stay") } }
        term?.let { t -> NoteRow("leaf", "今天是${t.name}", "${t.line}配一杯${t.tea}。") { scope.open("crystals") } }
        if(canPreview("pets"))low.forEach { (f, d) -> NoteRow("bag", "${f.title}還能吃 $d 天", "可以準備買了") { scope.open("pets/feed") } }
    }
}

/** 還沒選備份資料夾：只提醒這一次，點了或關掉就不再出現 */
@Composable
private fun BackupNote(scope: app.everley.lifaos.ui.navigation.AppScope) {
    val c = androidx.compose.ui.platform.LocalContext.current; val sp = c.getSharedPreferences("lifa_nav", 0); val prefs by scope.vm.prefs.collectAsStateWithLifecycle(); var told by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(sp.getBoolean("told_backup", false)) }
    if (told || prefs.backupTree.isNotBlank() || !prefs.onboarded) return
    fun done() { told = true; sp.edit().putBoolean("told_backup", true).apply() }
    LifaCard(accent = LifaTheme.colors.leaf) { Text("幫你的紀錄找一個家", style = MaterialTheme.typography.titleMedium, color = LifaTheme.colors.ink); Hint("選一個資料夾，每天第一次打開就自己放一份備份。換手機、手機掉了都救得回來。這句只說一次。", Modifier.padding(top = 2.dp)); Row(Modifier.padding(top = 10.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) { NookButton("去選", { done(); scope.open("settings/backup") }, Modifier.weight(1f), kind = app.everley.lifaos.ui.components.ButtonKind.LEAF, icon = "folder"); NookButton("先不要", { done() }, Modifier.weight(1f), kind = app.everley.lifaos.ui.components.ButtonKind.GHOST) } }
}

/** 順手的：到期的單字、讀到一半的書、快要開的團。低電量只留一件。 */
@Composable
fun LooseEnds(scope: app.everley.lifaos.ui.navigation.AppScope) {
    val vm = scope.vm; val prefs by vm.prefs.collectAsStateWithLifecycle(); app.everley.lifaos.data.repository.Joins.tick.intValue; if (!app.everley.lifaos.data.repository.Joins.on("home_words")) return
    val today = TimeUtil.todayKey(); val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }; val books = vm.rows("books") { it.bookDao().observeAll() }; val xs = vm.recs(app.everley.lifaos.data.local.entity.Rec.BOOKX).associateBy { it.refId }; val camps = vm.recs("trpg_camp"); val logs = vm.recs("trpg_log")
    val out = ArrayList<Triple<String, Pair<String, String>, String>>()
    val due = cards.count { it.nextReview.isNotBlank() && it.nextReview.take(10) <= today }; if (due > 0) out += Triple("cards", "$due 個單字到期了" to "先看十個就好，大約三分鐘", "vocab/cards")
    books.filter { it.status == "reading" }.maxByOrNull { xs[it.id]?.updatedAt.orEmpty() }?.let { b -> val k = (app.everley.lifaos.data.repository.ShelfMath.part(b, xs[b.id]) * 100).toInt(); out += Triple("book", "《${b.title}》" to if (k > 0) "讀到 $k%，下一頁在等你" else "翻開第一頁", "books/${b.id}") }
    camps.filter { it.state != "over" && it.d("next").isNotBlank() }.minByOrNull { it.d("next") }?.takeIf { it.d("next").take(5) >= today.takeLast(5).replace("-", "/") }?.let { c -> out += Triple("dice", c.title to "下次 ${c.d("next")}", "dice/camp") }
    if (out.isEmpty()) return
    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) { out.take(if (prefs.energy == app.everley.lifaos.data.preferences.EnergyMode.LOW) 1 else 3).forEach { (i, t, r) -> NoteRow(i, t.first, t.second) { scope.open(r) } } }
}

@Composable
private fun NoteRow(icon: String, title: String, sub: String, onClick: () -> Unit) {
    val p = LifaTheme.colors
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.mix(p.star, 0.26f)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon(icon, null, size = 28.dp); Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(sub) }
        LifaIcon("chev", null, size = 16.dp, tint = p.ink3)
    }
}
