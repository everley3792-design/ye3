package app.everley.lifaos.ui.screens.life

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.content.CalendarPresentation as CP
import app.everley.lifaos.data.content.Rhythm
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.repository.Agenda
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.minToHm
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.PhoneEvent
import java.time.LocalDate

@Composable
internal fun CalendarDateHeader(day:LocalDate,view:String,today:LocalDate,onChange:(LocalDate)->Unit){
    val p=LifaTheme.colors
    LifaCard {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            IconCircleButton("back","上一個日期範圍",{onChange(CP.shift(day,view,-1))},size=44.dp,background=p.surface2)
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                Text(if(view=="month")"${day.year} 年 ${day.monthValue} 月" else "${day.monthValue} 月 ${day.dayOfMonth} 日",style=MaterialTheme.typography.titleLarge,color=p.ink,textAlign=TextAlign.Center)
                val range=CP.week(day)
                Text(if(view=="weeklist"||view=="week")"${range.first().monthValue}/${range.first().dayOfMonth}–${range.last().monthValue}/${range.last().dayOfMonth}" else if(view=="month")"${day.dayOfMonth} 日・週${CP.weekday(day)}" else "${day.year}・週${CP.weekday(day)}",style=MaterialTheme.typography.bodySmall,color=p.ink2,textAlign=TextAlign.Center)
            }
            IconCircleButton("chev","下一個日期範圍",{onChange(CP.shift(day,view,1))},size=44.dp,background=p.surface2)
        }
        NookButton(if(day==today)"今天" else "回到今天",{onChange(today)},Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.GHOST,icon="sun",small=true)
    }
}

@Composable
internal fun CalendarDaySummary(day:LocalDate,events:List<CalendarEventEntity>,phoneCount:Int,bands:List<Rhythm.Block>,restLabel:String,showRoutine:Boolean,onRoutine:()->Unit,onOpen:(String)->Unit){
    val p=LifaTheme.colors
    LifaCard {
        Text("${day.monthValue}/${day.dayOfMonth}・週${CP.weekday(day)}",style=MaterialTheme.typography.titleMedium,color=p.ink)
        Campus.holiday(day)?.let{h->Hint("校曆："+h.zh,Modifier.padding(top=4.dp))}
        if(restLabel.isNotBlank())Hint(restLabel,Modifier.padding(top=4.dp))
        val distinct=events.distinctBy{it.id}
        val scheduled=distinct.filterNot{CP.optional(it.id)}
        val optional=distinct.size-scheduled.size
        val cnt=scheduled.size+phoneCount
        val groups=scheduled.groupBy{Agenda.layer(it)}
        Text(if(cnt==0)"沒有固定行程" else "行程 $cnt 件",style=MaterialTheme.typography.headlineSmall,color=p.ink)
        if(optional>0)Text("另有 $optional 件可選活動",style=MaterialTheme.typography.bodySmall,color=p.ink2)
        val labels=groups.entries.sortedBy{it.key.ordinal}.map{"${it.key.zh} ${it.value.size}"}+(if(phoneCount>0)listOf("手機日曆 $phoneCount") else emptyList())
        if(labels.isNotEmpty())Hint(labels.joinToString("・"),Modifier.padding(top=4.dp))
        if(bands.isNotEmpty()){
            val work=bands.filter{it.kind=="work"}.sumOf{(it.to-it.from).coerceAtLeast(0)}
            val workText=if(work>0)"・工作預計 ${work/60} 小時 ${work%60} 分" else ""
            Text("作息安排 ${bands.size} 段$workText",style=MaterialTheme.typography.bodyMedium,color=p.ink2,modifier=Modifier.padding(top=9.dp))
            NookButton(if(showRoutine)"收起作息" else "查看作息",onRoutine,Modifier.fillMaxWidth().padding(top=6.dp),kind=ButtonKind.SOFT,icon="clock",small=true)
            if(showRoutine)bands.sortedBy{it.from}.forEach{b->
                Row(Modifier.fillMaxWidth().padding(top=8.dp).clip(RoundedCornerShape(12.dp)).then(if(b.route.isNotBlank())Modifier.clickable(role=Role.Button){onOpen(b.route)} else Modifier).padding(vertical=5.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
                    LifaIcon(b.icon,null,size=22.dp)
                    Column(Modifier.weight(1f)){
                        Text(b.zh,style=MaterialTheme.typography.bodyMedium,color=p.ink)
                        Text("${minToHm(b.from)}–${minToHm(b.to)}",style=MaterialTheme.typography.bodySmall,color=p.ink2)
                    }
                }
            }
        }else if(cnt==0)Hint("這裡只顯示已開啟的分類。",Modifier.padding(top=4.dp))
    }
}

@Composable
internal fun CalendarWeekSummary(day:LocalDate,events:List<CalendarEventEntity>,phone:Map<LocalDate,List<PhoneEvent>>,bands:(LocalDate)->List<Rhythm.Block>,restOf:(LocalDate)->String,onPick:(LocalDate)->Unit){
    val p=LifaTheme.colors
    LifaCard {
        Text("一週行程",style=MaterialTheme.typography.titleMedium,color=p.ink)
        CP.week(day).forEach{d->
            val own=events.filter{GameMath.isDueOn(it,d)}.distinctBy{it.id}
            val imports=phone[d].orEmpty().size
            val ordinary=own.filterNot{CP.optional(it.id)}
            val optional=own.size-ordinary.size
            val cnt=ordinary.size+imports
            val labels=ordinary.groupBy{Agenda.layer(it)}.entries.sortedBy{it.key.ordinal}.map{"${it.key.zh} ${it.value.size}"}+(if(imports>0)listOf("手機 $imports") else emptyList())
            val routine=bands(d)
            val work=routine.any{it.kind=="work"}
            Row(Modifier.fillMaxWidth().padding(top=6.dp).clip(RoundedCornerShape(16.dp)).background(if(d==day)p.mix(p.leaf,0.18f) else p.surface2).clickable(role=Role.Button){onPick(d)}.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.widthIn(min=45.dp)){
                    Text("週${CP.weekday(d)}",style=MaterialTheme.typography.labelMedium,color=p.ink2)
                    Text("${d.monthValue}/${d.dayOfMonth}",style=MaterialTheme.typography.titleMedium,color=p.ink)
                }
                Column(Modifier.weight(1f)){
                    Text(if(cnt==0)"無額外行程" else "$cnt 件行程",style=MaterialTheme.typography.titleMedium,color=p.ink)
                    if(labels.isNotEmpty())Text(labels.joinToString("・"),style=MaterialTheme.typography.bodySmall,color=p.ink2)
                    if(optional>0)Text("可選活動 $optional 件",style=MaterialTheme.typography.bodySmall,color=p.ink2)
                    Campus.holiday(d)?.let{Text("校曆："+it.zh,style=MaterialTheme.typography.bodySmall,color=p.ink2)}
                    restOf(d).takeIf{it.isNotBlank()}?.let{Text(it,style=MaterialTheme.typography.bodySmall,color=p.ink2)}
                    if(routine.isNotEmpty())Text(if(work)"另有預計工作與作息" else "另有日常作息",style=MaterialTheme.typography.bodySmall,color=p.ink2)
                }
                LifaIcon(if(d==day)"check" else "chev",if(d==day)"目前選擇" else "查看當日",size=20.dp,tint=p.ink2)
            }
        }
        Hint("選一天即可展開詳細行程；作息不會算成已完成的任務。",Modifier.padding(top=7.dp))
    }
}

@Composable
internal fun CalendarMonthSummary(month:LocalDate,day:LocalDate,today:LocalDate,events:List<CalendarEventEntity>,phone:Map<LocalDate,List<PhoneEvent>>,onPick:(LocalDate)->Unit){
    val p=LifaTheme.colors
    LifaCard {
        Row(Modifier.fillMaxWidth()){ listOf("一","二","三","四","五","六","日").forEach{w->Text(w,Modifier.weight(1f),style=MaterialTheme.typography.labelMedium,color=p.ink2,textAlign=TextAlign.Center)} }
        CP.month(month).chunked(7).forEach{week->
            Row(Modifier.fillMaxWidth().padding(top=4.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)){
                week.forEach{d->
                    val rows=events.asSequence().filter{GameMath.isDueOn(it,d)}.distinctBy{it.id}.toList()
                    val optional=rows.count{CP.optional(it.id)}
                    val n=rows.size-optional+phone[d].orEmpty().size
                    val selected=d==day
                    Column(Modifier.weight(1f).heightIn(min=55.dp).clip(RoundedCornerShape(13.dp)).background(if(selected)p.mix(p.leaf,0.3f) else if(d==today)p.mix(p.mint,0.22f) else p.surface2).then(if(selected)Modifier.border(2.dp,p.sel2,RoundedCornerShape(13.dp)) else Modifier).clickable(role=Role.Button){onPick(d)}.padding(vertical=5.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                        Text("${d.dayOfMonth}",style=MaterialTheme.typography.titleMedium,color=if(d.monthValue==month.monthValue)p.ink else p.ink3)
                        if(n>0)Text("$n",style=MaterialTheme.typography.labelSmall,color=p.inkOf(p.leaf),maxLines=1,overflow=TextOverflow.Ellipsis)
                        else if(d==today)Text("今",style=MaterialTheme.typography.labelSmall,color=p.ink2)
                        if(optional>0)Text("○$optional",style=MaterialTheme.typography.labelSmall,color=p.ink2,maxLines=1)
                    }
                }
            }
        }
        Hint("數字是固定行程；○ 表示可選活動。選日期看詳細內容。",Modifier.padding(top=7.dp))
    }
}
