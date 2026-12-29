import app.everley.lifaos.data.content.*;
import java.time.LocalDate;
import java.util.*;
public class Kumo26_1Smoke {
 static int checks=0;
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);checks++;}
 static DayLook day(LocalDate d,Double sleep,String mood,double spent,Map<String,Integer> did){return new DayLook(d,sleep,null,mood,"",spent,0,false,0,0,did,Map.of(),0,0);}
 public static void main(String[] args){
  for(int mins:new int[]{5,15,30,45,60}) for(boolean due:new boolean[]{false,true}) for(boolean fresh:new boolean[]{false,true}){
   var bl=StudySessionPlan.INSTANCE.blocks(mins,due,fresh);
   check(bl.stream().allMatch(b->b.getMinutes()>0),"positive"); check(bl.stream().mapToInt(b->b.getMinutes()).sum()<=mins,"budget");
   if(due)check(bl.get(0).getKind().equals("recall"),"recall first");
   if(!fresh)check(bl.stream().noneMatch(b->b.getKind().equals("learn")),"no invented course");
  }
  var d=LocalDate.of(2026,12,30);
  var x=WeekOverview.INSTANCE.of(List.of(day(d,6.0,"平穩",0,Map.of("CLASS",3,"PET",2)),day(d.minusDays(1),8.0,"",15,Map.of("ART",1)),day(d.minusDays(2),null,"",0,Map.of()),day(d.minusDays(8),12.0,"",999,Map.of())),d);
  check(x.getRecordedDays()==2,"recorded days");check(x.getMeanSleep()==7.0,"sleep mean");check(x.getStudyDays()==1,"study days");check(x.getPetDays()==1,"pet days");check(x.getWorkDays()==1,"work days");check(x.getSpent()==15.0,"recorded expenses");
  var blank=WeekOverview.INSTANCE.of(List.of(),d);check(blank.getMeanSleep()==null&&blank.getRecordedDays()==0,"missing remains unknown");
  check(Insight2.INSTANCE.battery(List.of(),d,0)==null,"insufficient data");
  System.out.println("PASS "+checks+" checks on 26.1 release classes");
 }
}
