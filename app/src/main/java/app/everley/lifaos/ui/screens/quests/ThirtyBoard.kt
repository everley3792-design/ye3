// File: app/src/main/java/app/everley/lifaos/ui/screens/quests/ThirtyBoard.kt
package app.everley.lifaos.ui.screens.quests

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 三十天主線：走在小路上的三十顆石頭。下一顆一直都在，停幾天也不會不見。 */
@Composable
fun ThirtyBoard(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val r = vm.recs(MAIN30).firstOrNull(); val nx = thirtyNext(r); var see by rememberSaveable { mutableIntStateOf(0) }
    if (r == null) { LifaCard(accent = p.star) { Text("三十天，把工作室開起來", style = MaterialTheme.typography.titleLarge, color = p.ink); Text("三十件小事，從填好匯款帳號到第一次月底決算。平日一天一件，停下來也不會退回去。", style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(vertical = 8.dp)); NookButton("開始第一件", { SoundFx.play(Cue.STAMP); vm.save(RecordEntity(MAIN30, MAIN30, "三十天主線", state = "on", at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso())) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "flag", big = true) }; return }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (nx != null) LifaCard(accent = p.star) { Text("第 ${nx.n} 件・${Thirty.WEEKS[Thirty.week(nx.n)]}", style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(nx.zh, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = 4.dp)); Hint("${nx.why}・約 ${nx.min} 分")
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("去做", { scope.open(nx.route) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "chev"); NookButton("做好了", { vm.act("主線第 ${nx.n} 件", "flag") { thirtyDone(nx.n) }; SoundFx.play(Cue.STAMP) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check") } }
        else LifaCard(accent = p.leaf) { Text("三十件都做完了", style = MaterialTheme.typography.headlineSmall, color = p.ink); Text("工作室開起來了，接下來照月份走就好。", style = MaterialTheme.typography.bodyLarge, color = p.ink2) }
        LifaCard { Text("走了 ${r.num.toInt()} 件", style = MaterialTheme.typography.titleMedium, color = p.ink)
            Thirty.STEPS.chunked(6).forEach { row -> Row(Modifier.fillMaxWidth().padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { s -> val ok = r.d("s${s.n}").isNotBlank(); Box(Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(if (ok) p.mix(p.leaf, 0.55f) else if (s.n == nx?.n) p.mix(p.star, 0.6f) else p.surface2).clickable(onClickLabel = s.zh) { see = s.n }, contentAlignment = Alignment.Center) { if (ok) LifaIcon("check", null, size = 20.dp) else Text("${s.n}", style = MaterialTheme.typography.titleSmall, color = p.ink2) } } } } }
    }
    Thirty.STEPS.firstOrNull { it.n == see }?.let { s -> val day = r.d("s${s.n}"); TeaSheet({ see = 0 }) { Text("第 ${s.n} 件", style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(s.zh, style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("${s.why}・約 ${s.min} 分", Modifier.padding(vertical = 6.dp)); if (day.isNotBlank()) Hint("${day.drop(5).replace("-", "/")} 做好的"); Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("去看看", { see = 0; scope.open(s.route) }, Modifier.weight(1f), kind = ButtonKind.SOFT); if (day.isBlank()) NookButton("這件已經有了", { see = 0; vm.act("主線第 ${s.n} 件", "flag") { thirtyDone(s.n) } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check") } } }
}
