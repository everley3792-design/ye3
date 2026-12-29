import app.everley.lifaos.data.content.*;
import java.time.LocalDate;import java.util.*;import java.nio.file.*;
public class Kumo26_8Smoke{
 static int n;
 static void c(boolean p,String s){if(!p)throw new AssertionError(s);n++;}
 public static void main(String[]a)throws Exception{
 var r=RewardCycle.INSTANCE;var d=LocalDate.of(2027,1,11);
 c(!r.key("q","daily",d).equals(r.key("q","daily",d.plusDays(1))),"daily recurrence");
 c(r.key("q","weekly",d).equals(r.key("q","weekly",d.plusDays(6))),"weekly stable");
 c(!r.key("q","weekly",d).equals(r.key("q","weekly",d.plusDays(7))),"new week");
 c(r.key("q","monthly",d).equals(r.key("q","monthly",d.plusDays(10))),"month stable");
 c(!r.key("q","monthly",d).equals(r.key("q","monthly",d.plusMonths(1))),"new month");
 c(r.key("q","main",d).equals(r.key("q","main",d.plusYears(2))),"one-off");
 c(!r.key("q","yearly",d).equals(r.key("q","yearly",d.plusYears(1))),"yearly");
 c(r.cost(Integer.MAX_VALUE,10)>Integer.MAX_VALUE,"no overflow");
 c(r.cost(-1,10)==0&&r.cost(100,-1)==0,"negative safe");
 c(r.remaining(500,450)==50&&r.remaining(500,600)==0,"budget remaining");
 c(r.remaining(-1,500)==Long.MAX_VALUE,"uncapped");
 c(r.prizeFits(0,0,0)&&r.prizeFits(50,50,100),"free or exact");
 c(!r.prizeFits(51,50,100)&&!r.prizeFits(50,100,49),"budget and funds");
 int lessons=0,questions=0;var ids=new HashSet<String>();
 for(var id:List.of("chinese","social")){var course=Academy.INSTANCE.parse(Files.readString(Path.of("app/src/main/assets/academy/"+id+".txt")));var ls=course.getLessons();for(var l:ls.subList(ls.size()-4,ls.size())){c(l.getAsks().size()==3&&l.getText().size()>=2&&!l.getTask().isBlank(),"lesson "+l.getId());ids.add(l.getId());for(var p:l.getAsks()){c(new HashSet<>(p.getPicks()).size()==3&&p.getRight()>=0&&p.getRight()<3&&!p.getWhy().isBlank(),"question");questions++;}lessons++;}}
 c(lessons==8&&questions==24,"eight lessons");
 var bank=OpenQuestions.INSTANCE.parse(Files.readString(Path.of("app/src/main/assets/academy/open_bank.txt")));
 var x=bank.stream().filter(p->p.getId().startsWith("zhbridge")||p.getId().startsWith("socbridge")).toList();
 c(x.size()==16&&x.stream().allMatch(p->ids.contains(p.getLesson())),"16 linked prompts");
 var lines=Files.readAllLines(Path.of("app/src/main/assets/tea_dm_natural.txt"));
 int topics=0,translations=0;for(String l:lines){if(l.isBlank())continue;if(l.startsWith("="))topics++;else{c(l.contains("^")&&l.split("\\^",-1).length==2,"paired chat line");translations++;}}
 c(topics>=15&&translations>=40,"substantive natural templates");
 System.out.println("PASS "+n+" compiled 26.8 checks; "+topics+" chat topics "+translations+" bilingual lines; 8 lessons 24 MC 16 open tasks.");
 }
}
