package app.everley.lifaos.ui.screens.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.Fsrs
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

@Composable
internal fun ConceptCardEditor(vm:LifaViewModel,lesson:Academy.Lesson){
    val p=LifaTheme.colors;var open by rememberSaveable(lesson.id){mutableStateOf(false)}
    var q by rememberSaveable(lesson.id){mutableStateOf("")};var a by rememberSaveable(lesson.id){mutableStateOf("")};var h by rememberSaveable(lesson.id){mutableStateOf("")}
    var msg by remember(lesson.id){mutableStateOf("")}
    val rows=vm.recs(CONCEPT_CARD).filter{it.refId==lesson.id}
    val active=rows.count{it.state!="off"}
    LifaCard{
        Text("我的概念卡 · $active",style=MaterialTheme.typography.titleMedium,color=p.ink)
        Hint("一張只問一個概念。先用自己的話寫答案，之後回想再評分。")
        NookButton(if(open)"收起" else "做一張卡",{open=!open},Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.SOFT,icon="cards")
        if(open){
            TeaField(q,{q=it},"問題（例如：為何要先比較兩端點？）",Modifier.fillMaxWidth().padding(top=8.dp),lines=2)
            TeaField(a,{a=it},"參考答案",Modifier.fillMaxWidth().padding(top=8.dp),lines=3)
            TeaField(h,{h=it},"易錯點或提示（可空白）",Modifier.fillMaxWidth().padding(top=8.dp),lines=2)
            NookButton("存入概念卡",{
                val question=q;val answer=a;val hint=h
                vm.exec { val ok=addConceptCard(lesson.id,question,answer,hint); msg=if(ok)"已存入複習卡。" else "已經有這張卡，沒有重複新增。"; if(ok){q="";a="";h="";open=false} }
            },Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.LEAF,icon="check",enabled=q.isNotBlank()&&a.isNotBlank())
        }
        if(open)rows.take(12).forEach{row->
            Row(Modifier.fillMaxWidth().padding(top=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Text(row.title,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium,color=p.ink)
                NookButton(if(row.state=="off")"重新加入" else "先收起",{vm.exec{archiveConceptCard(row.id,row.state!="off")}},kind=ButtonKind.GHOST,small=true)
            }
        }
        if(msg.isNotBlank())Hint(msg,Modifier.padding(top=6.dp))
    }
}

@Composable
internal fun ConceptReviewPage(vm:LifaViewModel,onBack:()->Unit) {
    val p=LifaTheme.colors;val today=TimeUtil.today();val all=vm.recs(CONCEPT_CARD);val due=remember(all,today){ConceptCards.due(all,today)}
    val graded=all.count{it.d("last")==today.toString()};val card=due.firstOrNull()
    var input by rememberSaveable(card?.id){mutableStateOf("")};var shown by rememberSaveable(card?.id){mutableStateOf(false)}
    var hint by rememberSaveable(card?.id){mutableStateOf(false)};var busy by remember(card?.id){mutableStateOf(false)}
    ScreenList{
        item(key="head"){BackHead("概念卡複習",onBack)}
        item(key="summary"){LifaCard(accent=p.ice){
            Text("今天已評量 $graded 張",style=MaterialTheme.typography.titleLarge,color=p.ink)
            Hint("每次先回想，再看答案。每天最多 ${ConceptCards.DAILY_LIMIT} 張，任何時候都可以停下來。")
        }}
        if(card==null)item(key="empty"){EmptyState(if(all.isEmpty())"還沒有自己的概念卡，可以在課文裡把一個重點做成卡。" else "今天就到這裡。下一次只要照到期順序慢慢來。",icon="cards")}
        else item(key=card.id){LifaCard{
            Hint(Academy.lesson(card.refId)?.zh.orEmpty())
            Text(card.title,style=MaterialTheme.typography.titleLarge,color=p.ink,modifier=Modifier.padding(top=8.dp))
            TeaField(input,{input=it},"先寫下你記得的內容，也可以在心裡回想",Modifier.fillMaxWidth().padding(top=10.dp),lines=4)
            if(card.d("hint").isNotBlank()){
                NookButton(if(hint)"收起提示" else "想看一點提示",{hint=!hint},Modifier.fillMaxWidth().padding(top=6.dp),kind=ButtonKind.GHOST,icon="bulb")
                if(hint)Hint(card.d("hint"))
            }
            if(!shown)NookButton("查看參考答案",{shown=true},Modifier.fillMaxWidth().padding(top=10.dp),kind=ButtonKind.LEAF,icon="eye")
            else {
                Text(card.body,style=MaterialTheme.typography.bodyLarge,color=p.ink,modifier=Modifier.padding(top=10.dp))
                Hint("依你在看答案前真正記得的程度選擇；看過提示也請誠實評量。")
                Fsrs.Grade.entries.chunked(2).forEach{row->Row(Modifier.fillMaxWidth().padding(top=7.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    row.forEach{g->NookButton(g.label,{if(!busy){busy=true;vm.exec{gradeConceptCard(card.id,g);busy=false} }},Modifier.weight(1f),enabled=!busy,kind=if(g==Fsrs.Grade.GOOD)ButtonKind.LEAF else ButtonKind.SOFT,small=true)}
                }}
            }
        }}
    }
}
