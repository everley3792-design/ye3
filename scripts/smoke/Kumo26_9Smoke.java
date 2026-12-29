import app.everley.lifaos.data.content.*;
import app.everley.lifaos.data.repository.*;
import app.everley.lifaos.data.local.entity.*;
import java.time.*;import java.util.*;import java.nio.file.*;
class Kumo26_9Smoke{
 static int n=0; static void c(boolean ok,String s){if(!ok)throw new AssertionError(s);n++;}
 static RecordEntity me(String mode,String load){return new RecordEntity("ac_me","ac_me","","",List.of(),"","","",0,0,"","",false,0,Map.of("rhythmMode",mode,"load",load,"since","2027-01-11"),"");}
 public static void main(String[]args)throws Exception{
  var p=DawnPlan.INSTANCE;var day=LocalDate.of(2027,1,11);
  c(p.active("dawn_full")&&p.active("dawn")&&!p.active(""),"opt-in modes");
  c(p.sourceDay(day.plusDays(5),"dawn_full").equals(day.plusDays(4)),"Saturday Friday mapping");
  for(int i=0;i<7;i++){var d=day.plusDays(i);boolean expected=i!=2&&i!=6;c(p.workday(d,"dawn_full")==expected,"rest schedule "+d);}
  c(!p.holiday(day.plusDays(5),"dawn_full"),"normal Saturday works");
  c(p.holiday(LocalDate.of(2027,2,6),"dawn_full"),"Lunar new year off");
  // academy parsing must be initialized before testing real course IDs
  Academy.INSTANCE.setSource(id->{try{return Files.readString(Path.of("app/src/main/assets/academy/"+id+".txt"));}catch(Exception e){return "";}});
  var profile=me("dawn_full","4");
  c(Ac.INSTANCE.maxLoad(profile)==4&&Ac.INSTANCE.load(profile)==4,"opt-in 4 classes");
  for(int i=0;i<7;i++){
   var d=day.plusDays(i);var periods=Ac.INSTANCE.day(d,profile,List.of(),false,false);
   if(i==2||i==6)c(periods.isEmpty(),"no classes on rest days "+d);
   else{c(periods.size()==4,"four lessons "+d+" "+periods.size());c(periods.get(0).getFrom()==330,"early begins");c(periods.get(3).getFrom()==1110,"last class time");}
   var plan=p.plan(3,i!=2&&i!=6,false,periods,"dawn_full",i==2);
   int mins=0;int last=-1;
   for(var b:plan){c(b.getTo()>b.getFrom(),"positive duration");c(b.getFrom()>=last,"no overlapping blocks "+d+" "+b.getId());last=b.getTo();if(b.getKind().equals("work"))mins+=b.getTo()-b.getFrom();}
   c(mins==(i==2||i==6?0:420),"seven hours or rest");
  }
  c(Ac.INSTANCE.day(day,profile,List.of(),false,true).size()==1,"low-energy reduced");
  c(Ac.INSTANCE.periods(day,profile,4,Map.of(3,"off")).size()==3,"explicit skip retained");
  var bal=p.plan(2,true,false,Ac.INSTANCE.day(day,me("dawn","3"),List.of(),false,false),"dawn",false);
  c(bal.stream().filter(b->b.getKind().equals("work")).mapToInt(b->b.getTo()-b.getFrom()).sum()==360,"six hours balanced");
  var low=p.plan(3,true,true,List.of(),"dawn_full",false);c(low.stream().filter(b->b.getKind().equals("work")).mapToInt(b->b.getTo()-b.getFrom()).sum()==60,"low day one hour");
  var r=ClassResume.INSTANCE;c(r.choices("0,2,invalid,8",4,2).equals(List.of(0,2,-1,-1)),"valid choices restore");c(r.choices("",2,2).equals(List.of(-1,-1)),"empty record");c(r.encode(List.of(0,2,-1)).equals("0,2,-1"),"encoding");
  c(r.stage("99")==4&&r.stage("-1")==0,"stage bounded");
  System.out.println("PASS "+n+" direct dawn schedule and class resume checks");
 }
}
