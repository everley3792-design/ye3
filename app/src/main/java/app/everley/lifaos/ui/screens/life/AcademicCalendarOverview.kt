package app.everley.lifaos.ui.screens.life

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.Almanac
import app.everley.lifaos.data.content.CalendarPresentation as CP
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.content.HolidaySet
import app.everley.lifaos.data.content.Holidays
import app.everley.lifaos.data.repository.Ac
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.LifaTheme
import java.time.LocalDate

/** A school-year overview is built from the same Campus, Almanac and Ac data as lessons and calendar. */
@Composable
internal fun AcademicCalendarOverview(scope:AppScope,month:Int,all:List<Almanac.Event>,onMonth:(Int)->Unit){
    val vm=scope.vm
    val p=LifaTheme.colors
    val year=Almanac.YEAR
    var expandTerms by rememberSaveable{mutableStateOf(true)}
    val first=remember(year,month){LocalDate.of(year,month,1)}
    val last=first.withDayOfMonth(first.lengthOfMonth())
    val start=LocalDate.of(year,1,1)
    val end=LocalDate.of(year,12,31)
    val calendar=remember(year){Campus.events(year).sortedBy{it.from}}
    val terms=remember(year){generateSequence(start){it.plusDays(1)}.takeWhile{it<=end}.map(Campus::term).distinctBy{it.from to it.to}.toList()}
    val holidays=remember(year){Holidays.year(year).filter{it.set==HolidaySet.TW&&it.off}.distinctBy{it.date}}
    val me=Ac.me(vm.recs(Ac.ME));val swaps=vm.recs(Ac.SWAP);val sick=vm.recs(Ac.SICK)
    val locked=app.everley.lifaos.ui.navigation.LockBook.all(androidx.compose.ui.platform.LocalContext.current);val sealed=app.everley.lifaos.ui.screens.safe.sealedNow(vm)
    val showCourses=app.everley.lifaos.ui.navigation.NavigationPolicy.previewAllowed("academy",sealed,locked)
    val periodDays=remember(me,swaps,sick,month,showCourses){
        val enrolled=runCatching{LocalDate.parse(me.d("since"))}.getOrNull()
        if(enrolled==null||!showCourses)emptyList() else generateSequence(first){it.plusDays(1)}.takeWhile{it<=last}.filter{it>=enrolled}.map{d->d to Ac.day(d,me,swaps,sick.any{it.id=="acs_$d"},false)}.toList()
    }
    fun md(d:LocalDate)="${d.monthValue}/${d.dayOfMonth}"
    fun span(a:LocalDate,b:LocalDate)=md(a)+(if(a==b)"" else "–"+md(b))
    LifaCard {
        Text("$year 學年總覽",style=MaterialTheme.typography.headlineSmall,color=p.ink)
        Hint("這是你的自學學院校曆。學力鑑定正式日期仍以主管機關公布為準。")
        if(showCourses&&app.everley.lifaos.data.content.DawnPlan.active(me.d("rhythmMode")))Hint("固定休假：週三、週日。可另行調整個別日期。")
        Spacer(Modifier.height(8.dp))
        NookButton(if(expandTerms)"收起學期與假期" else "展開學期與假期",{expandTerms=!expandTerms},Modifier.fillMaxWidth(),kind=ButtonKind.GHOST,icon="school",small=true)
        if(expandTerms)terms.forEach{t->
            val a=maxOf(start,t.from);val b=minOf(end,t.to)
            if(a<=b){
                val instructional=t.en.contains("Semester")||t.en.contains("Term")&&!t.en.contains("Between")||t.en.contains("Summer Session")
                Row(Modifier.fillMaxWidth().padding(vertical=4.dp).clip(RoundedCornerShape(15.dp)).background(if(CP.intersects(a,b,first,last))p.mix(p.leaf,0.18f) else p.surface2).clickable(role=Role.Button){onMonth(a.monthValue);expandTerms=false}.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    LifaIcon(if(instructional)"school" else "cup",null,size=26.dp)
                    Column(Modifier.weight(1f)){
                        Text(t.zh,style=MaterialTheme.typography.titleMedium,color=p.ink)
                        Text(span(a,b)+(if(instructional)"・${Campus.weeks(t).size} 個教學週" else ""),style=MaterialTheme.typography.bodySmall,color=p.ink2)
                    }
                    LifaIcon("chev",null,size=18.dp,tint=p.ink2)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("選月份",style=MaterialTheme.typography.titleMedium,color=p.ink)
        (1..12).chunked(3).forEach{line->
            Row(Modifier.fillMaxWidth().padding(top=5.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                line.forEach{i->
                    val a=LocalDate.of(year,i,1);val b=a.withDayOfMonth(a.lengthOfMonth())
                    val school=calendar.count{CP.intersects(it.from,it.to,a,b)}
                    val life=all.count{CP.intersects(it.from,it.to,a,b)}
                    Column(Modifier.weight(1f).heightIn(min=78.dp).clip(RoundedCornerShape(14.dp)).background(if(i==month)p.mix(p.leaf,0.3f) else p.surface2).clickable(role=Role.Button){onMonth(i);expandTerms=false}.padding(9.dp)){
                        Text("${i} 月",style=MaterialTheme.typography.titleMedium,color=p.ink)
                        Text("校園 $school",style=MaterialTheme.typography.bodySmall,color=p.ink2)
                        Text("活動 $life",style=MaterialTheme.typography.bodySmall,color=p.ink2)
                    }
                }
            }
        }
    }
    LifaCard {
        Text("${month} 月・校曆",style=MaterialTheme.typography.titleLarge,color=p.ink)
        val periodCount=periodDays.sumOf{it.second.size}
        val teachingDays=periodDays.count{it.second.isNotEmpty()}
        if(!showCourses)Hint("個人課表已上鎖，可到學院解鎖。") else if(periodDays.isNotEmpty()) {
            Hint("依目前已設定課表：$teachingDays 個上課日、$periodCount 個時段。這是排程，不是已出席紀錄。")
            val courses=periodDays.flatMap{it.second}.groupBy{it.course}.entries.sortedByDescending{it.value.size}
            courses.take(8).forEach{(id,periods)->
                ListRow(Campus.name(id).first,subtitle="${periods.size} 個時段",icon=Campus.icon(id),onClick={scope.open(if(Academy.course(id)!=null)"academy/course-$id" else "academy")})
            }
        }else Hint("此月沒有入學後的排程。可在學院調整課表。")
        Spacer(Modifier.height(8.dp))
        calendar.filter{CP.intersects(it.from,it.to,first,last)}.forEach{e->
            val kind=when(e.kind){"exam"->"校內考試";"off"->"假期";"read"->"溫書";"orient"->"新生週";"info"->"學院公告";else->"校園活動"}
            ListRow(e.zh,subtitle="${span(e.from,e.to)}・$kind",icon=e.icon,onClick={scope.open("calendar/${maxOf(first,e.from)}")})
        }
        val daysOff=holidays.filter{it.date in first..last}
        if(daysOff.isNotEmpty()){
            Spacer(Modifier.height(8.dp))
            Text("台灣假日（內建資料）",style=MaterialTheme.typography.titleMedium,color=p.ink)
            daysOff.forEach{h->ListRow(h.name,subtitle=md(h.date),icon=h.icon,onClick={scope.open("calendar/${h.date}")})}
        }
        NookButton("打開本月日曆",{scope.open("calendar/$first")},Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.LEAF,icon="calendar")
        NookButton("前往學院",{scope.open("academy")},Modifier.fillMaxWidth().padding(top=6.dp),kind=ButtonKind.GHOST,icon="school")
    }
}
