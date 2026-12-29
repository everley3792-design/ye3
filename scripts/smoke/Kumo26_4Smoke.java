import app.everley.lifaos.data.content.*;
import java.nio.file.*;
import java.util.*;
public class Kumo26_4Smoke {
 static int n;
 static void c(boolean b,String s){if(!b)throw new AssertionError(s);n++;}
 public static void main(String[]args)throws Exception {
 var ids=new HashSet<String>();for(var f:List.of("chinese","math","science","social","speak","lit","eng11plus").stream().map(f->Path.of("app/src/main/assets/academy/"+f+".txt")).toList()){var r=Academy.INSTANCE.parse(Files.readString(f));if(r!=null)r.getLessons().forEach(l->ids.add(l.getId()));}
 for(var s:OfficialExam.INSTANCE.getSubjects()){
  var zero=new HashMap<String,String>();var max=new HashMap<String,String>();
  for(var p:s.getSections()){zero.put(p.getKey(),"0");max.put(p.getKey(),""+p.getMax());var bad=new HashMap<>(max);bad.put(p.getKey(),""+(p.getMax()+1));c(OfficialExam.INSTANCE.score(s,bad)==null,"invalid range");}
  c(OfficialExam.INSTANCE.score(s,max)==100,"max "+s.getId());c(OfficialExam.INSTANCE.score(s,zero)==0,"zero");c(OfficialExam.INSTANCE.score(s,Map.of())==null,"unknown"); 
  for(var topic:s.getTopics())for(var id:topic.getLessons())c(ids.contains(id),"missing lesson "+id);
 }
 var ss=OfficialExam.INSTANCE.getSubjects();c(OfficialExam.INSTANCE.score(ss.get(0),Map.of("mc","24","essay","31.5"))==79.5,"Chinese");
 c(OfficialExam.INSTANCE.score(ss.get(1),Map.of("mc","8","fill","5"))==60,"math");
 c(OfficialExam.INSTANCE.score(ss.get(2),Map.of("vocab","18","mixed","16"))==86,"English");
 c(OfficialExam.INSTANCE.score(ss.get(3),Map.of("mc","21"))==52.5,"science");
 c(OfficialExam.INSTANCE.score(ss.get(4),Map.of("mc","24"))==60,"social");
 c(OfficialExam.INSTANCE.score(ss.get(0),Map.of("mc","23.5","essay","30"))==null,"fractional questions");
 c(OfficialExam.INSTANCE.score(ss.get(0),Map.of("mc","20","essay","NaN"))==null,"invalid score");
 System.out.println("PASS "+n+" compiled 26.4 checks.");
 }
}
