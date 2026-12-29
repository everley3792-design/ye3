package app.everley.lifaos.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

/** The same records as Pets, Food and Academy; shortcuts never award or mark an activity. */
@Composable
internal fun HomeDailyDock(scope: AppScope, low: Boolean) {
    val vm = scope.vm; val p = LifaTheme.colors; val today = TimeUtil.today()
    val pets = vm.rows("pets") { it.petDao().observeAll() }
    val logs = vm.rows("petCare_$today") { it.petCareLogDao().observeDay(today.toString()) }
    val rabbits = remember(pets) {
        pets.filter { it.species == "rabbit" }.filterNot { g ->
            g.id == "pet_rabbits" && g.isGroup && pets.any { it.id == "pet_momo" } && pets.any { it.id == "pet_lingo" }
        }
    }
    val summaries = remember(rabbits, logs) {
        rabbits.map { pet ->
            val done = logs.filter { it.petId == pet.id }.map { it.act }.toSet()
            val essential = pet.careActs.filter { it in setOf("feed","water","hay","appetite","litter","check") }.toSet()
            pet.name to if (essential.isEmpty()) "去看看" else "${essential.count { it in done }}/${essential.size} 項已記"
        }
    }
    val meals = vm.recs(MEAL)
    val mealCount = remember(meals, today) { meals.count { TimeUtil.dateOf(it.at) == today } }
    val study = vm.recs(Ac.LESSON)
    val reviewDue = remember(study, today) { study.count { it.state == "done" && Rev.at(it)?.let { d -> d <= today } == true && it.d("rvd") != today.toString() } }
    data class Tile(val title: String,val sub: String,val icon: String,val route: String,val color: Color)
    val list = listOf(
        Tile("兔子照護", if (summaries.isEmpty()) "個別照護紀錄" else summaries.joinToString(" ・ ") { "${it.first} ${it.second}" }, "rabbit", "pets", p.leaf),
        Tile("找點東西吃", if (mealCount == 0) "可用食物與預算" else "今天已記 $mealCount 餐", "rice", "food", p.orange),
        Tile("學院", if (reviewDue == 0) "選一小段來讀" else "$reviewDue 課可以複習", "school", if (reviewDue > 0) "academy/review" else "academy", p.ice),
        Tile("工作室", "接案、作品與帳本", "palette", "atelier", p.sakura),
        Tile("出門走走", "看看可以做的事", "train", "outing", p.indigo),
        Tile("看看這七天", "自己的生活紀錄", "chart", "insight", p.wood)
    )
    LifaCard {
        Text(if(low) "先照顧眼前的事" else "今天想做什麼？", style = MaterialTheme.typography.titleLarge, color = p.ink)
        Hint(if(low) "照顧兔子和自己就好，其他可以晚一點。" else "直接打開常用功能，不用從選單裡找。", Modifier.padding(top=4.dp))
        (if(low)list.take(2) else list.take(4)).chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(top=9.dp), horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                row.forEach { tile ->
                    Column(Modifier.weight(1f).heightIn(min=100.dp).clip(RoundedCornerShape(19.dp)).background(p.tint(tile.color, if(p.isDark) .24f else .14f)).clickable { scope.open(tile.route) }.padding(12.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Box(Modifier.size(31.dp).clip(RoundedCornerShape(11.dp)).background(p.surface), contentAlignment=Alignment.Center) { LifaIcon(tile.icon,null,size=21.dp,tint=p.inkOf(tile.color)) }
                            Spacer(Modifier.width(7.dp))
                            Text(tile.title, style=MaterialTheme.typography.titleSmall,color=p.ink)
                        }
                        Text(tile.sub, style=MaterialTheme.typography.bodySmall,color=p.ink2,modifier=Modifier.padding(top=7.dp))
                    }
                }
            }
        }
    }
}
