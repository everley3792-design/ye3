package app.everley.lifaos.ui.screens.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.OfficialExam
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.Ac
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

private const val OFFICIAL_PRACTICE="official_paper_practice"
@Composable
internal fun OfficialExamCard(vm:LifaViewModel,onLesson:(String)->Unit){
    val p=LifaTheme.colors;val uri=LocalUriHandler.current
    var subject by rememberSaveable{mutableStateOf("chinese")}
    var values by remember(subject){mutableStateOf<Map<String,String>>(emptyMap())}
    var minutes by rememberSaveable(subject){mutableStateOf("")}
    var weak by rememberSaveable(subject){mutableStateOf("")}
    var feedback by remember(subject){mutableStateOf("")}
    var topic by rememberSaveable(subject){mutableIntStateOf(-1)}
    val s=OfficialExam.subjects.first{it.id==subject}
    val read=Ac.done(vm.recs(Ac.LESSON));val history=vm.recs(OFFICIAL_PRACTICE).filter{it.refId==subject}.sortedByDescending{it.at}
    val score=OfficialExam.score(s,values)
    LifaCard(accent=p.ice){
        Text("台灣普通型高中學力鑑定",style=MaterialTheme.typography.titleLarge,color=p.ink)
        Hint("備考範圍以國教署當年度公告為準。這裡對照115年度官方實際題型；下一年度尚須確認新簡章。")
        Row(Modifier.fillMaxWidth().padding(top=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            NookButton("官方歷屆試題",{uri.openUri(OfficialExam.INDEX)},Modifier.weight(1f),kind=ButtonKind.LEAF,icon="book")
            NookButton("115 年卷與解答",{uri.openUri(OfficialExam.PAPER115)},Modifier.weight(1f),kind=ButtonKind.SOFT,icon="scroll")
        }
        ChoiceChipRow(OfficialExam.subjects.map{ChipOption(it.id,it.name)},subject,{subject=it})
        Text("考點對照與課程入口",style=MaterialTheme.typography.titleMedium,color=p.ink,modifier=Modifier.padding(top=12.dp))
        s.topics.forEachIndexed{i,t->
            val available=t.lessons.mapNotNull(Academy::lesson)
            val done=available.count{it.id in read}
            NookButton("${t.name} · 已讀 $done/${available.size}",{topic=if(topic==i)-1 else i},Modifier.fillMaxWidth().padding(top=5.dp),kind=ButtonKind.SOFT,small=true)
            if(topic==i)available.forEach{l->NookButton(l.zh,{onLesson(l.id)},Modifier.fillMaxWidth().padding(top=3.dp),kind=ButtonKind.GHOST,icon="book",small=true)}
        }
        Hint("已讀不等於掌握；用練習與實際考古題確認。數學要練填充、國文要練作文，自然以物理化學生物及生活科技為主。進階英文和其他興趣課另有路線。",Modifier.padding(top=8.dp))
        Text("記錄 115 年歷屆卷練習",style=MaterialTheme.typography.titleMedium,color=p.ink,modifier=Modifier.padding(top=16.dp))
        s.sections.forEach{section->
            Text(section.title,style=MaterialTheme.typography.labelLarge,color=p.ink2,modifier=Modifier.padding(top=8.dp))
            TeaField(values[section.key].orEmpty(),{v->values=values+(section.key to v.take(6))},"輸入 0–${section.max}",Modifier.fillMaxWidth(),number=true)
        }
        if(subject=="chinese")Hint("作文應由人工依評閱標準給分；不確定就留空，不會自動算滿分。")
        TeaField(minutes,{minutes=it.take(4)},"實際用了幾分鐘（選填）",Modifier.fillMaxWidth().padding(top=8.dp),number=true)
        TeaField(weak,{weak=it},"哪一部分下次要再練？（選填）",Modifier.fillMaxWidth().padding(top=8.dp),lines=2)
        Text(score?.let{"這次練習分數：%.1f / 100".format(it)}?:"各部分填妥後才計算總分。",style=MaterialTheme.typography.titleMedium,color=p.ink,modifier=Modifier.padding(top=10.dp))
        NookButton("保存本次練習",{
            val actual=score?:return@NookButton;val breakdown=values;val note=weak;val mins=minutes.toIntOrNull()?.coerceIn(0,600)?:0
            vm.exec{val now=TimeUtil.nowIso();database.recordDao().upsert(RecordEntity(TimeUtil.newId("op"),OFFICIAL_PRACTICE,s.name,body=note,refId=s.id,tag="115",num=actual,num2=mins.toDouble(),at=now,updatedAt=now,data=breakdown));feedback="已保存練習分數";values=emptyMap();minutes="";weak=""}
        },Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.SOFT,icon="check",enabled=score!=null)
        if(feedback.isNotBlank())Hint(feedback,Modifier.padding(top=5.dp))
        history.take(3).forEach{r->Hint("${TimeUtil.friendly(r.at)}：%.1f 分".format(r.num)+if(r.body.isNotBlank())"・${r.body.take(60)}" else "",Modifier.padding(top=6.dp))}
        Hint("這裡記錄的是私人練習結果，並非正式考試成績或證書。",Modifier.padding(top=8.dp))
    }
}
