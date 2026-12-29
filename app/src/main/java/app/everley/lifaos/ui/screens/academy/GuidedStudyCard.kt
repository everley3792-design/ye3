package app.everley.lifaos.ui.screens.academy

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.GuidedStudy
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay

internal const val GUIDED_STUDY = "guided_study"

@Composable
internal fun GuidedStudyCard(vm:LifaViewModel, lesson:Academy.Lesson) {
    val p=LifaTheme.colors
    val history=vm.recs(GUIDED_STUDY).filter { it.refId==lesson.id }.sortedByDescending { it.at }
    var shown by rememberSaveable(lesson.id){mutableStateOf(false)}
    val english=lesson.course.startsWith("eng")||Academy.course(lesson.course)?.track=="eng"
    var preset by rememberSaveable(lesson.id){mutableIntStateOf(if(english)60 else 50)}
    var step by rememberSaveable(lesson.id){mutableIntStateOf(0)}
    var spent by rememberSaveable(lesson.id){mutableLongStateOf(0)}
    var started by rememberSaveable(lesson.id){mutableLongStateOf(0)}
    var total by rememberSaveable(lesson.id){mutableLongStateOf(0)}
    var observed by remember(lesson.id){mutableLongStateOf(0)}
    var target by rememberSaveable(lesson.id){mutableStateOf("")}
    var scratch by rememberSaveable(lesson.id){mutableStateOf("")}
    var hook by rememberSaveable(lesson.id){mutableStateOf("")}
    var error by rememberSaveable(lesson.id){mutableStateOf("")}
    val phases=remember(preset){GuidedStudy.phases(preset)}
    val phase=phases.getOrNull(step)
    fun current()=spent+(if(started>0) (SystemClock.elapsedRealtime()-started).coerceIn(0,10_800_000) else 0)
    fun stop(){spent=current();started=0;observed=spent}
    LaunchedEffect(started,step){ observed=current();while(started>0){delay(250);observed=current()} }
    LifaCard {
        Row(verticalAlignment=Alignment.CenterVertically) {
            LifaIcon("timer",null,size=30.dp,tint=p.inkOf(p.ice))
            Column(Modifier.weight(1f).padding(start=10.dp)){
                Text("自學流程",style=MaterialTheme.typography.titleLarge,color=p.ink)
                Hint("課堂時間由你決定，隨時可以暫停。")
            }
            NookButton(if(shown)"收起" else "打開",{shown=!shown},kind=ButtonKind.GHOST,small=true)
        }
        history.firstOrNull()?.d("hook")?.takeIf{it.isNotBlank()}?.let{Hint("上次留下的開頭：$it",Modifier.padding(top=8.dp))}
        if(shown){
            val options=listOf(0,5,15,50,60,90)
            options.chunked(3).forEach{row->Row(Modifier.fillMaxWidth().padding(top=7.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                row.forEach{m -> NookButton(if(m==0)"休息" else "$m 分",{ stop();total+=spent;spent=0;observed=0;preset=m;step=0 },Modifier.weight(1f),kind=if(m==preset)ButtonKind.LEAF else ButtonKind.SOFT,small=true)}
            }}
            if(phase==null)Hint("今天休息就好。不需要補回來，也不會顯示欠了多少課。",Modifier.padding(top=9.dp))
            else{
                Text("${step+1}/${phases.size}  ${phase.title}",style=MaterialTheme.typography.titleMedium,color=p.ink,modifier=Modifier.padding(top=13.dp))
                Text(phase.instruction,style=MaterialTheme.typography.bodyMedium,color=p.ink2)
                val remain=(phase.minutes*60-observed/1000).coerceAtLeast(0)
                Text("%02d:%02d".format(remain/60,remain%60),style=MaterialTheme.typography.headlineMedium,color=p.ink,modifier=Modifier.padding(top=8.dp))
                LifaProgressBar((observed/1000f/(phase.minutes*60)).coerceIn(0f,1f),Modifier.fillMaxWidth().padding(top=6.dp),color=p.ice,height=8.dp)
                Row(Modifier.fillMaxWidth().padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    NookButton(if(started>0)"暫停" else "開始計時",{if(started>0)stop() else started=SystemClock.elapsedRealtime()},Modifier.weight(1f),kind=ButtonKind.LEAF,icon=if(started>0)"pause" else "play")
                    NookButton(if(step==phases.lastIndex)"回顧" else "下一階段",{stop();total+=spent;spent=0;observed=0;step++},Modifier.weight(1f),kind=ButtonKind.SOFT,icon="chev")
                }
            }
            TeaField(target,{target=it},"今天想完成的事",Modifier.fillMaxWidth().padding(top=12.dp),lines=2)
            TeaField(scratch,{scratch=it},"分心或卡住的地方（可空白）",Modifier.fillMaxWidth().padding(top=8.dp),lines=3)
            Text("如果有錯題，先找可能的原因",style=MaterialTheme.typography.labelLarge,color=p.ink2,modifier=Modifier.padding(top=9.dp))
            ChoiceChipRow(listOf(ChipOption("concept","觀念缺口"),ChipOption("reading","題意誤讀"),ChipOption("slip","運算或粗心"),ChipOption("new","陌生題型")),error,{error=it})
            TeaField(hook,{hook=it},"下次從哪裡接著做？",Modifier.fillMaxWidth().padding(top=8.dp),lines=2)
            NookButton("儲存本次紀錄",{
                stop(); val seconds=((total+spent)/1000).coerceAtLeast(0)
                val data=mapOf("preset" to preset.toString(),"stage" to step.toString(),"target" to target.trim(),"scratch" to scratch.trim(),"hook" to hook.trim(),"error" to error)
                vm.exec { val now=TimeUtil.nowIso(); database.recordDao().upsert(RecordEntity(TimeUtil.newId("gs"),GUIDED_STUDY,lesson.zh,refId=lesson.id,tag=lesson.course,num=seconds.toDouble(),at=now,updatedAt=now,data=data)) }
                total=0;spent=0;observed=0;step=0;started=0;target="";scratch="";error="";hook="";shown=false
            },Modifier.fillMaxWidth().padding(top=12.dp),kind=ButtonKind.SOFT,icon="check",enabled=target.isNotBlank()||scratch.isNotBlank()||hook.isNotBlank()||observed>0||total>0)
            Hint("這是流程紀錄，不會直接算成課程已通過。真正學會的內容仍從練習、作業或測驗確認。",Modifier.padding(top=8.dp))
        }
    }
}
