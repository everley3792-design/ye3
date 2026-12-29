package app.everley.lifaos.ui.screens.care

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

@Composable
internal fun WeekOverviewCard(scope: AppScope, b: Now1, set: MuseSet) {
    if (!set.on) return
    val p = LifaTheme.colors
    val today = TimeUtil.today()
    val mealRows = scope.vm.recs(MEAL)
    val meals = remember(mealRows, today) { mealRows.filter { TimeUtil.dateOf(it.at)?.let { d -> d in today.minusDays(6)..today } == true } }
    val summary = remember(b.looks, today) { WeekOverview.of(b.looks, today) }
    val mealDays = remember(meals) { meals.mapNotNull { TimeUtil.dateOf(it.at) }.distinct().size }
    data class RowData(val side: Side1, val name: String, val metric: String, val icon: String, val route: String, val color: Color)
    fun count(n: Int) = if (n > 0) "有紀錄 $n 天" else "尚無紀錄"
    val rows = listOf(
        RowData(Side1.STUDY, "學習", count(summary.studyDays), "book", "academy", p.ice),
        RowData(Side1.MAKE, "創作與工作", count(summary.workDays), "palette", "atelier", p.sakura),
        RowData(Side1.BODY, "飲食", if (meals.isEmpty()) "尚無紀錄" else "${meals.size} 餐・$mealDays 天", "rice", "food", p.orange),
        RowData(Side1.BODY, "睡眠", summary.meanSleep?.let { "%.1f 小時・%d 天".format(it, summary.sleepDays) } ?: "尚無紀錄", "moon", "body", p.indigo),
        RowData(Side1.MIND, "心情", count(summary.moodDays), "heart", "sanctuary", p.sakura),
        RowData(Side1.LIFE, "兔子與其他照護", count(summary.petDays), "paw", "pets", p.leaf),
        RowData(Side1.PEOPLE, "出門與散步", count(summary.outingDays), "train", "outing", p.leaf),
        RowData(Side1.BODY, "日常照顧", count(summary.careDays), "soap", "body", p.ice),
        RowData(Side1.LIFE, "帳本", if (summary.expenseDays == 0) "尚無支出紀錄" else "已記 NT$%,.0f".format(summary.spent), "wallet", "wallet", p.wood)
    ).filter { it.side !in set.off }
    if (rows.isEmpty()) return
    val due=ConceptCards.due(scope.vm.recs(CONCEPT_CARD),today).size
    val steps=NextSmallStep.choose(b.looks.firstOrNull{it.day==today},NextSmallStep.WeekOverviewSummaryInput(summary.workDays,summary.outingDays,mealDays),due,b.load,Side1.entries.toSet()-set.off)
    LifaCard {
        Text("這七天的生活", style = MaterialTheme.typography.titleLarge, color = p.ink)
        Hint("只整理你留下的紀錄；空白不代表沒做。點一項可回到對應功能。", Modifier.padding(top = 5.dp))
        Spacer(Modifier.height(10.dp))
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(15.dp)).clickable { scope.open(row.route) }.padding(vertical = 7.dp, horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(p.tint(row.color)), contentAlignment = Alignment.Center) { LifaIcon(row.icon, null, size = 22.dp, tint = p.inkOf(row.color)) }
                Text(row.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = p.ink)
                Text(row.metric, style = MaterialTheme.typography.labelMedium, color = p.ink2)
                LifaIcon("chev", null, size = 14.dp, tint = p.ink3)
            }
        }
        if(steps.isNotEmpty()){Text("接下來可以做什麼",style=MaterialTheme.typography.titleMedium,color=p.ink,modifier=Modifier.padding(top=12.dp));steps.forEach{s->Column(Modifier.fillMaxWidth().padding(top=10.dp)){Text(s.reason,style=MaterialTheme.typography.bodySmall,color=p.ink2);NookButton(s.title,{scope.open(s.route)},Modifier.fillMaxWidth().padding(top=4.dp),kind=ButtonKind.SOFT,small=true)}}}
        if (Side1.BODY !in set.off && meals.isNotEmpty()) Hint("飲食紀錄不完整也沒有關係，適合的餐點取決於當天能取得什麼和身體感受。", Modifier.padding(top = 8.dp))
    }
}
