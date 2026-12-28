// File: app/src/main/java/app/everley/lifaos/ui/screens/drawers/GoalsScreen.kt
package app.everley.lifaos.ui.screens.drawers

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.Drawers
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.goalStep
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.AddTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TextEditSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 大目標：最多三個。每一個只問三件事——一年後的樣子、哪一罐在存、現在能做的一小步。那一步會自己出現在「今天」。 */
@Composable
fun GoalsScreen(scope: AppScope) {
    val vm = scope.vm
    val all = vm.recs(Rec.GOAL)
    val live = all.filter { it.state != "done" && it.state != "off" }.sortedBy { it.at }
    val steps = vm.recs(Rec.GOALSTEP)
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    fun fresh() = RecordEntity(TimeUtil.newId("gl"), Rec.GOAL, tag = "target", at = TimeUtil.nowIso())
    ScreenList {
        if (live.isEmpty()) item { EmptyState("搬進新家、第一本作品集、養好身體。先寫一個就好，最多放三個。", icon = "target", starter = "goal", action = { NookButton("寫一個", { edit = fresh() }, icon = "plus") }) }
        live.forEach { g -> item(key = g.id) { GoalCard(vm, g, steps.filter { it.refId == g.id }) { edit = g } } }
        if (live.isNotEmpty() && live.size < Drawers.MAX_GOALS) item { AddTile("再放一個（最多三個）", { edit = fresh() }) }
        val rest = all.filter { it.state == "done" || it.state == "off" }
        if (rest.isNotEmpty()) { item { SectionHeader("走到了和先放著的") }; rest.forEach { g -> item(key = g.id) { ListRow(g.title, subtitle = if (g.state == "done") "走到了・${steps.count { it.refId == g.id }} 步" else "先放著", icon = if (g.state == "done") "stamp" else "moon", onClick = { edit = g }) } } }
        item { NookButton("把它寫進現實", { scope.open("override") }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "wand") }
    }
    edit?.let { g ->
        val new = all.none { it.id == g.id }
        val accounts = vm.rows("accounts") { it.accountDao().observeAll() }
        CrudSheet(
            if (new) "一個大目標" else "編輯", listOf(
                FieldSpec.Text("t", "叫什麼", required = true, placeholder = "例如：搬進有大窗戶的家"), FieldSpec.Text("b", "一年後是什麼樣子", multiline = true, placeholder = "例如：早上光會照到床尾，貓在窗邊。"),
                FieldSpec.Pick("acc", "哪一個罐子在存", listOf(Option("", "這個不用錢")) + accounts.map { Option(it.id, it.name) }), FieldSpec.Text("step", "現在能做的一小步", placeholder = "例如：量床的尺寸"),
                FieldSpec.Lines("queue", "再來的幾步", hint = "一行一步，前一步做完就自己補上來。想不到就空著"), FieldSpec.Picture("pic", "照片", round = false),
                FieldSpec.Pick("s", "現在", listOf(Option("", "正在走"), Option("off", "先放著"), Option("done", "走到了"))),
            ),
            mapOf("t" to g.title, "b" to g.body, "acc" to g.refId, "step" to g.d("step"), "queue" to g.d("queue").lines().filter { it.isNotBlank() }, "pic" to g.images.firstOrNull().orEmpty(), "s" to g.state), onDismiss = { edit = null }, icon = "target", isNew = new,
            onSave = { v ->
                val s = v.str("s")
                if (s.isBlank() && live.count { it.id != g.id } >= Drawers.MAX_GOALS) "同時走三個就夠了，先把一個放著" else {
                    vm.save(g.with("step" to v.str("step").trim(), "queue" to v.list("queue").joinToString("\n")).copy(title = v.str("t").trim(), body = v.str("b").trim(), refId = v.str("acc"), images = listOf(v.str("pic")).filter { it.isNotBlank() }, state = s, updatedAt = TimeUtil.nowIso()), v.str("t").trim()); null
                }
            },
            onDelete = if (new) null else ({ vm.delete(g) }),
        )
    }
}

@Composable
private fun GoalCard(vm: LifaViewModel, g: RecordEntity, steps: List<RecordEntity>, onEdit: () -> Unit) {
    val p = LifaTheme.colors
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    val acc = vm.rows("accounts") { it.accountDao().observeAll() }.firstOrNull { it.id == g.refId }
    var next by remember { mutableStateOf(false) }
    if (next) TextEditSheet("現在能做的一小步", "", "就這一步", { next = false }, lines = 1) { t -> vm.save(g.with("step" to t.trim())); next = false }
    LifaCard(accent = p.star) {
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(g.tag.ifBlank { "target" }, null, size = 40.dp); Text(g.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f).padding(start = 12.dp)); IconCircleButton("edit", "編輯${g.title}", onEdit) }
        if (g.images.isNotEmpty()) Pic(g.images.first(), Modifier.fillMaxWidth().padding(top = 12.dp).height(168.dp).clip(RoundedCornerShape(28.dp)), edge = 820)
        if (g.body.isNotBlank()) Text(g.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 10.dp))
        acc?.let { a ->
            val has = ledger.balances[a.id] ?: 0L
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("jar", null, size = 24.dp); Text(a.name, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f).padding(start = 8.dp)); Text(GameMath.formatNt(has) + if (a.goalTwd > 0) " / ${GameMath.formatNt(a.goalTwd)}" else "", style = MaterialTheme.typography.titleSmall, color = p.ink2) }
            if (a.goalTwd > 0) LifaProgressBar((has.toFloat() / a.goalTwd).coerceIn(0f, 1f), Modifier.padding(top = 6.dp), color = hexColor(a.colorHex), height = 11.dp)
        }
        Column(Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(28.dp)).background(p.surface).padding(14.dp)) {
            Text("現在的一小步", style = MaterialTheme.typography.labelLarge, color = p.ink2)
            if (g.d("step").isBlank()) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("想一步", { next = true }, kind = ButtonKind.LEAF, icon = "feather"); Hint("小到今天就做得完的那種", Modifier.align(Alignment.CenterVertically)) }
            else { Text(g.d("step"), style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(vertical = 5.dp)); NookButton("做完了", { val last = g.d("queue").isBlank(); vm.act(g.d("step"), "stamp") { goalStep(g.id) }; if (last) next = true }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check") }
            val q = g.d("queue").lines().filter { it.isNotBlank() }
            if (q.isNotEmpty()) Hint("再來：" + q.take(3).joinToString(" → "), Modifier.padding(top = 8.dp))
        }
        Trail(steps.size)
        if (steps.isNotEmpty()) Hint("走了 ${steps.size} 步，最近一步是「${steps.maxBy { it.at }.title}」", Modifier.padding(top = 4.dp))
    }
}

/** 走過的路：一步一個腳印，前面留著還沒走的虛線。 */
@Composable
private fun Trail(n: Int) {
    val p = LifaTheme.colors
    Canvas(Modifier.fillMaxWidth().height(54.dp).padding(top = 10.dp)) {
        val spots = 12; val w = size.width / spots
        fun at(i: Int) = Offset(w * (i + 0.5f), size.height * (0.5f + 0.26f * kotlin.math.sin(i * 1.15f)))
        val path = Path().apply { moveTo(at(0).x, at(0).y); for (i in 1 until spots) { val a = at(i - 1); val b = at(i); cubicTo((a.x + b.x) / 2, a.y, (a.x + b.x) / 2, b.y, b.x, b.y) } }
        drawPath(path, p.line2, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 9.dp.toPx()))))
        val lit = if (n == 0) 0 else (n - 1) % spots + 1
        for (i in 0 until lit) { drawCircle(p.leaf, 8.dp.toPx(), at(i)); drawCircle(Color.White.copy(alpha = 0.7f), 3.dp.toPx(), at(i)) }
        if (lit < spots) drawCircle(p.star, 6.dp.toPx(), at(lit), style = Stroke(3.dp.toPx()))
    }
}
