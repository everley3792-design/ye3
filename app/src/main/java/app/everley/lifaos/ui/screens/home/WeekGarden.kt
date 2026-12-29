package app.everley.lifaos.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.repository.Brain
import app.everley.lifaos.data.content.DeedKind
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import kotlin.math.*

/** Garden overview uses real activity records, never creates fake progress or punishes missed days. */
@Composable
internal fun WeekGarden(scope: AppScope) {
    val p = LifaTheme.colors
    val b by Brain.now.collectAsStateWithLifecycle()
    if (!b.on) return
    val today = TimeUtil.today()
    val dates = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
    val byDay = remember(b.deeds, today) { b.deeds.filter { it.day in dates && !it.kind.private }.groupBy { it.day } }
    var selected by rememberSaveable { mutableStateOf(today.toString()) }
    val chosen = runCatching { LocalDate.parse(selected) }.getOrDefault(today)
    val kinds = byDay[chosen].orEmpty().groupBy { it.kind }
    var open by rememberSaveable { mutableStateOf(false) }
    LifaCard(accent = p.leaf) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("七日花園", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Hint("你做過的事會留下花朵，空白只是還沒記錄。")
            }
            LifaIcon("flower", null, size = 34.dp)
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            dates.forEach { day ->
                val n = byDay[day].orEmpty().size
                val on = day == chosen
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                    .background(if (on) p.mix(p.leaf, .26f) else p.surface2)
                    .clickable(role = Role.Button, onClickLabel = day.toString() + "，" + n + " 件紀錄") { selected = day.toString(); open = true }
                    .padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(("一二三四五六日")[day.dayOfWeek.value - 1].toString(), style = MaterialTheme.typography.labelSmall, color = p.ink2)
                    Canvas(Modifier.fillMaxWidth().height(39.dp)) {
                        val x = size.width / 2; val y = size.height * .61f
                        val stem = p.inkOf(p.leaf)
                        drawLine(stem, Offset(x, size.height * .92f), Offset(x, y - size.height*.28f), 3.dp.toPx())
                        drawOval(p.leaf, Offset(x - size.width*.31f, y), Size(size.width*.30f, size.height*.18f))
                        drawOval(p.leaf, Offset(x, y + size.height*.13f), Size(size.width*.29f, size.height*.16f))
                        if (n > 0) {
                            val r = minOf(size.width, size.height) * .105f
                            val cy = y - size.height*.29f
                            val flower = if (n > 3) p.sakura else p.star
                            repeat(5) { i -> val t = i * 2.0 * PI / 5; drawCircle(flower, r*1.27f, Offset(x + cos(t).toFloat()*r*1.55f, cy + sin(t).toFloat()*r*1.55f)) }
                            drawCircle(p.inkOf(p.star), r*.72f, Offset(x, cy))
                        }
                    }
                    Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium, color = p.ink, textAlign = TextAlign.Center)
                }
            }
        }
        if (open) {
            val day = if (chosen == today) "今天" else chosen.toString()
            Text(day + "・" + if (kinds.isEmpty()) "沒有可顯示的紀錄" else "已記錄 " + kinds.values.sumOf { it.size } + " 件事", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp))
            if (kinds.isEmpty()) Hint("休息或沒有記錄都沒關係。")
            kinds.entries.sortedByDescending { it.value.size }.forEach { (kind, list) ->
                ListRow(kind.label, subtitle = list.size.toString() + " 筆紀錄", icon = kind.icon, onClick = { scope.open(kind.route) })
            }
            NookButton("收起", { open = false }, Modifier.fillMaxWidth().padding(top = 5.dp), kind = ButtonKind.GHOST, small = true)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("學習", { scope.open("academy") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "school", small = true)
            NookButton("兔子照顧", { scope.open("pets") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "rabbit", small = true)
        }
    }
}
