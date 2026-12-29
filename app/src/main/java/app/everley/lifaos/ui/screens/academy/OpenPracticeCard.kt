package app.everley.lifaos.ui.screens.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.addConceptCard
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

private const val OPEN_ATTEMPT="open_attempt"
@Composable
internal fun OpenPracticeCard(vm:LifaViewModel,lesson:Academy.Lesson){
    val p=LifaTheme.colors;val prompts=remember(lesson.id){OpenQuestions.of(lesson.id)}
    if(prompts.isEmpty())return
    var expanded by rememberSaveable(lesson.id){mutableStateOf(false)}
    var index by rememberSaveable(lesson.id){mutableIntStateOf(0)}
    val q=prompts[index.coerceIn(0,prompts.lastIndex)]
    var input by rememberSaveable(q.id){mutableStateOf("")};var revealed by rememberSaveable(q.id){mutableStateOf(false)}
    var marked by rememberSaveable(q.id){mutableStateOf("retry")};var msg by remember(q.id){mutableStateOf("")};var saving by remember(q.id){mutableStateOf(false)}
    val record=vm.recs(OPEN_ATTEMPT).filter{it.refId==q.id}.maxByOrNull{it.at}
    LifaCard(accent=p.ice){
        Text("不看選項，自己試",style=MaterialTheme.typography.titleLarge,color=p.ink)
        Hint("簡答、除錯和實作題。用參考指引自己核對，不會由程式亂猜分數。")
        NookButton(if(expanded)"收起" else "做一題",{expanded=!expanded},Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.SOFT,icon="feather")
        if(expanded){
            Text("${index+1}/${prompts.size} ・${q.level} ・${q.track}",style=MaterialTheme.typography.labelMedium,color=p.ink2,modifier=Modifier.padding(top=10.dp))
            Text(q.question,style=MaterialTheme.typography.bodyLarge,color=p.ink,modifier=Modifier.padding(top=6.dp))
            TeaField(input,{input=it},"先寫自己的答案，錄音練習也可寫下心得",Modifier.fillMaxWidth().padding(top=12.dp),lines=4)
            NookButton(if(revealed)"收起指引" else "對照參考指引",{revealed=!revealed},Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.SOFT,icon="eye")
            if(revealed){
                Text(q.guide,style=MaterialTheme.typography.bodyMedium,color=p.ink,modifier=Modifier.padding(top=8.dp))
                Text("核對這幾項：${q.rubric}",style=MaterialTheme.typography.bodyMedium,color=p.ink2,modifier=Modifier.padding(top=8.dp))
                ChoiceChipRow(listOf(ChipOption("retry","還想再練"),ChipOption("independent","獨立完成"),ChipOption("help","需要提示")),marked,{marked=it})
                NookButton("存這次作答",{
                    val body=input.trim();val m=marked;saving=true;vm.exec{
                        val now=TimeUtil.nowIso();database.recordDao().upsert(RecordEntity(TimeUtil.newId("oa"),OPEN_ATTEMPT,q.question,body=body,refId=q.id,tag=lesson.id,state=m,at=now,updatedAt=now))
                        msg="已保存作答";input="";saving=false
                    }
                },Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.LEAF,icon="check",enabled=input.isNotBlank()&&!saving)
                NookButton("把這題做成複習卡",{vm.exec{msg=if(addConceptCard(lesson.id,q.question,q.guide,q.rubric))"已加入複習卡。" else "這張複習卡已經存在。"}},Modifier.fillMaxWidth().padding(top=6.dp),kind=ButtonKind.GHOST,icon="cards")
            }
            if(msg.isNotBlank())Hint(msg,Modifier.padding(top=8.dp))
            record?.let{Hint("上次練習：${TimeUtil.friendly(it.at)}")}
            if(prompts.size>1)NookButton("換下一題",{index=(index+1)%prompts.size},Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.GHOST,icon="chev")
        }
    }
}
