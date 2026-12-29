import app.everley.lifaos.data.content.*;
import java.nio.file.*;import java.time.LocalDate;import java.util.*;
public class Kumo26_7Smoke{
 static int n;
 static void c(boolean p,String s){if(!p)throw new AssertionError(s);n++;}
 static DayLook day(LocalDate d,Double sleep,double spent){return new DayLook(d,sleep,null,"","",spent,0,false,0,0,Map.of(),Map.of(),0,0);}
 public static void main(String[]a)throws Exception{
  var d=LocalDate.of(2027,1,11);var f=FoodAvailability.INSTANCE;
  c(f.names("米飯、豆腐，便當\n 水").equals(Set.of("米飯","豆腐","便當","水")),"parse names");
  c(f.usable("2027-01-11",d)&&f.usable("2027-01-12",d),"known current date");c(!f.usable("2027-01-10",d)&&!f.usable("nonsense",d),"exclude expired/invalid");
  c(f.usable("",d),"unknown date handled");
  c(f.eligible("便當",false,List.of(),Set.of("便當"),Set.of(),true),"explicit meal");
  c(f.eligible("豆腐飯",true,List.of("豆腐","米飯"),Set.of("豆腐"),Set.of("米飯"),true),"known all ingredients");
  c(!f.eligible("豆腐飯",true,List.of("豆腐","米飯"),Set.of("豆腐"),Set.of(),true),"missing ingredient");
  c(!f.eligible("未知餐點",true,List.of(),Set.of(),Set.of(),true),"cannot assert availability");
  c(f.eligible("未知餐點",true,List.of(),Set.of(),Set.of(),false),"flexible mode");
  c(f.withinBudget(false,100,100.)&&!f.withinBudget(false,101,100.),"budget boundary");
  c(!f.withinBudget(false,0,100.)&&!f.withinBudget(false,Double.NaN,100.),"unknown price excluded with cap");
  c(f.withinBudget(true,0,0.)&&f.withinBudget(false,0,null),"available home or unlimited");
  c(!f.withinBudget(false,1,-1.),"invalid max");
  c(day(d,null,20).getSeen(),"spending only record seen");
  c(Insight.INSTANCE.load(day(d,6.,0),"SURGE",false)==1,"no aggressive escalation");
  c(Insight.INSTANCE.reviews(2)==25,"review cap");
  var w=new NextSmallStep.WeekOverviewSummaryInput(1,0,0);
  var e=Set.of(Side1.BODY,Side1.STUDY,Side1.MAKE,Side1.PEOPLE);
  var steps=NextSmallStep.INSTANCE.choose(day(d,4.,0),w,4,0,e);
  c(steps.size()==2&&steps.get(0).getKey().equals("rest")&&steps.get(1).getKey().equals("learn"),"low energy prioritization");
  c(NextSmallStep.INSTANCE.choose(null,w,0,1,Set.of()).isEmpty(),"disabled domains honored");
  c(NextSmallStep.INSTANCE.choose(null,w,0,1,Set.of(Side1.STUDY)).isEmpty(),"no invented due cards");
  c(NextSmallStep.INSTANCE.choose(null,w,0,1,Set.of(Side1.BODY)).get(0).getReason().contains("不知道"),"missing meal unknown");
  int lessons=0,questions=0;var ids=new HashSet<String>();
  for(var id:List.of("eng11plus","eng12plus")){var course=Academy.INSTANCE.parse(Files.readString(Path.of("app/src/main/assets/academy/"+id+".txt")));var ls=course.getLessons();for(var l:ls.subList(id.equals("eng11plus")?4:0,ls.size())){c(l.getAsks().size()==3&&!l.getTask().isBlank()&&l.getText().size()>=2,"real teaching");ids.add(l.getId());for(var q:l.getAsks()){c(q.getRight()>=0&&q.getRight()<3&&new HashSet<>(q.getPicks()).size()==3&&!q.getWhy().isBlank(),"quiz");questions++;}lessons++;}}
  c(lessons==12&&questions==36,"advanced lessons");
  var bank=OpenQuestions.INSTANCE.parse(Files.readString(Path.of("app/src/main/assets/academy/open_bank.txt")));
  var newq=bank.stream().filter(x->x.getId().startsWith("engadv")).toList();c(newq.size()==12&&newq.stream().allMatch(x->ids.contains(x.getLesson())),"open English linked");
  System.out.println("PASS "+n+" compiled 26.7 assertions");
 }
}
