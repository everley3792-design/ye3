package app.everley.lifaos.ui.screens.today
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.content.DawnPlan
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.screens.tea.TeaSheet
@Composable
internal fun RhythmModeCard(vm:LifaViewModel){
 val p=LifaTheme.colors;val me=Ac.me(vm.recs(Ac.ME));val mode=me.d("rhythmMode")
 var show by rememberSaveable{mutableStateOf(false)}
 LifaCard(accent=p.leaf){
  Text("半工半讀・日程",style=MaterialTheme.typography.titleMedium,color=p.ink)
  Hint(when(mode){DawnPlan.FULL->"清晨完整｜7 小時工作、最多 4 堂";DawnPlan.BALANCED->"清晨平衡｜最多 6 小時工作、3 堂";else->"目前使用原本的作息"})
  NookButton("選擇日程",{show=true},Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.SOFT,icon="clock")
 }
 if(show)TeaSheet({show=false}){
  Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text("選擇半工半讀的節奏",style=MaterialTheme.typography.headlineSmall,color=p.ink)
   Hint("清晨方案以 20:30–05:00 睡眠為前提。先慢慢調整，睡眠、吃飯和身體狀況優先；不必為補進度延後睡覺。")
   listOf("" to "原本作息",DawnPlan.BALANCED to "清晨平衡：6 小時工作＋3 堂",DawnPlan.FULL to "清晨完整：7 小時工作＋最多 4 堂").forEach{(key,label)->
    NookButton(label,{vm.exec{setRhythmMode(key);vm.reschedule()};show=false},Modifier.fillMaxWidth(),kind=if(mode==key)ButtonKind.LEAF else ButtonKind.SOFT,icon=if(mode==key)"check" else "clock")
   }
   Hint("完整方案是選用的高負荷日程，不是最低標準。週三出門休假、週日在家休息；週一、二、四、五、六上課工作。低電量仍縮減，考試日不補滿四堂。原有紀錄不變。")
   Hint("斷食視情況選用，不用為了時段而少吃、忍餓或延後需配合食物的藥物；開始前請與醫療專業人員確認。")
  }
 }
}
