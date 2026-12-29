import app.everley.lifaos.data.local.entity.RecordEntity;
import app.everley.lifaos.data.content.Academy;
import app.everley.lifaos.data.repository.Rev;
import java.time.LocalDate;
import java.nio.file.*;
import java.util.*;
public class KumoSmoke {
 static int n=0;
 static void check(boolean b,String label) {if(!b)throw new AssertionError(label);n++;}
 public static void main(String[] args)throws Exception {
   var t=LocalDate.of(2026,12,29);
   var r=new RecordEntity("al_study-1","lesson","主動回想","",List.of(),"study-1","","done",0,0,"2026-12-28T12:00:00+08:00","",false,0,Map.of(),"");
   var v=Rev.INSTANCE;
   var m=v.next(r,t,false);
   check(v.at(m).equals(t.plusDays(1)),"miss tomorrow");
   check(m.d("rvCorrect").equals("0"),"miss tag");
   check(v.due(List.of(m),t).isEmpty(),"not due today");
   check(v.due(List.of(m),t.plusDays(1)).equals(List.of(m)),"due tomorrow");
   var g=v.next(r,t,true);
   check(v.at(g).equals(t.plusDays(7)),"correct spacing");
   check(v.next(g,t,true).equals(g),"same day idempotency");
   check(g.d("rvAttempts").equals("1")&&g.d("rvHits").equals("1"),"attempt counts");
   var late=t.plusDays(9); var l=v.next(g,late,false);
   check(v.at(l).equals(late.plusDays(1))&&l.d("rvAttempts").equals("2")&&l.d("rvHits").equals("1"),"late missed");
   var q=Files.readAllLines(Path.of("app/src/main/assets/academy/bank4.txt")).stream().filter(s->s.startsWith("?")).map(Academy.INSTANCE::ask).toList();
   check(q.size()==18,"18 questions");
   for(var a:q) {check(a!=null&&a.getPicks().size()==3&&new HashSet<>(a.getPicks()).size()==3&&a.getRight()>=0&&a.getRight()<3&&!a.getWhy().isBlank(),"valid question");}
   System.out.println("PASS: "+n+" assertions against compiled release classes");
 }
}
