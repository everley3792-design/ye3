package app.everley.lifaos.ui.screens.daily

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.net.Online
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

const val RABBIT_OBSERVATION = "rabbit_observation"

/** Actual observations for each real rabbit; not a task score and never grants game rewards. */
@Composable
internal fun RabbitObservationCard(vm: LifaViewModel) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val day = TimeUtil.todayKey()
    val pets = vm.rows("pets") { it.petDao().observeAll() }
    val rabbits = pets.filter { it.species == "rabbit" && !it.isGroup }
    if (rabbits.isEmpty()) return
    val history = vm.recs(RABBIT_OBSERVATION)
    LifaCard {
        Text("每隻兔子的觀察", style = MaterialTheme.typography.titleLarge, color = p.ink)
        Hint("記錄當下看到的食慾與排便即可。沒記錄不代表正常，也不會扣分。", Modifier.padding(top = 4.dp))
        rabbits.forEach { pet ->
            key(pet.id) {
                val old = history.filter { it.refId == pet.id && it.tag == day }.maxByOrNull { it.at }
                var appetite by remember(day, pet.id) { mutableStateOf("") }
                var litter by remember(day, pet.id) { mutableStateOf("") }
                var note by remember(day, pet.id) { mutableStateOf("") }
                val abnormal = appetite in setOf("減少","沒有在吃") || litter in setOf("減少","沒有便便")
                Text(pet.name, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier=Modifier.padding(top=16.dp))
                old?.let { Hint("最近紀錄 ${TimeUtil.friendly(it.at)}：食慾 ${it.d("appetite").ifBlank { "未記" }}・排便 ${it.d("litter").ifBlank { "未記" }}") }
                Text("食慾", style = MaterialTheme.typography.labelLarge, color=p.ink2, modifier=Modifier.padding(top=8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    listOf("和平常一樣","減少","沒有在吃").forEach { label ->
                        NookButton(label,{ appetite=label },Modifier.weight(1f),kind=if(appetite==label)ButtonKind.LEAF else ButtonKind.SOFT,small=true)
                    }
                }
                Text("排便", style = MaterialTheme.typography.labelLarge, color=p.ink2, modifier=Modifier.padding(top=8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    listOf("和平常一樣","減少","沒有便便").forEach { label ->
                        NookButton(label,{ litter=label },Modifier.weight(1f),kind=if(litter==label)ButtonKind.LEAF else ButtonKind.SOFT,small=true)
                    }
                }
                TeaField(note,{note=it},"其他看到的狀況（可留空）",Modifier.fillMaxWidth().padding(top=8.dp),lines=2)
                if(abnormal) {
                    Text("食慾或排便變少可能是急症，請立即聯絡熟悉兔子的獸醫，不必等完整紀錄。",style=MaterialTheme.typography.bodyMedium,color=p.inkOf(p.coral),modifier=Modifier.padding(top=8.dp))
                    NookButton("找熟悉兔子的獸醫",{Online.open(ctx,"https://www.google.com/maps/search/"+android.net.Uri.encode("兔子 特寵 動物醫院"))},Modifier.fillMaxWidth().padding(top=6.dp),kind=ButtonKind.SOFT,icon="pin")
                }
                NookButton("儲存這次觀察",{
                    val a=appetite; val l=litter; val body=note
                    vm.exec {
                        val now=TimeUtil.nowIso()
                        database.recordDao().upsert(RecordEntity(TimeUtil.newId("bun"), RABBIT_OBSERVATION, pet.name, body=body, refId=pet.id, tag=day, at=now, updatedAt=now, data=mapOf("appetite" to a,"litter" to l)))
                    }
                    appetite="";litter="";note=""
                },Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.SOFT,icon="check",enabled=appetite.isNotBlank()||litter.isNotBlank()||note.isNotBlank())
            }
        }
    }
}
