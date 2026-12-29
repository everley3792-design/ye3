import app.everley.lifaos.data.content.*;
import java.nio.file.*;
import java.util.*;
public class Kumo26_2Smoke{
 static int checks=0;
 static void c(boolean p,String s){if(!p)throw new AssertionError(s);checks++;}
 public static void main(String[]a)throws Exception{
 for(int mins:new int[]{0,5,15,50,60,90}){
  var list=GuidedStudy.INSTANCE.phases(mins);
  c(list.stream().mapToInt(x->x.getMinutes()).sum()==mins,"exact preset "+mins);
  c(list.stream().allMatch(x->x.getMinutes()>0&&!x.getInstruction().isBlank()),"useful phase");
 }
 int count=0,items=0;
 for(var id:List.of("eng11plus","math","science")){
  var course=Academy.INSTANCE.parse(Files.readString(Path.of("app/src/main/assets/academy/"+id+".txt")));
  var lessons=course.getLessons();var selected=id.equals("eng11plus")?lessons.subList(0,4):lessons.stream().filter(l->id.equals("math")?Set.of("math25","math26").contains(l.getId().replace("-","")):Set.of("science20","science21").contains(l.getId().replace("-",""))).toList();
  for(var l:selected){
    c(!l.getTask().isBlank()&&l.getText().size()>=2,"lesson has text and task "+l.getId());
    c(l.getAsks().size()==3,"three original questions "+l.getId());
    for(var q:l.getAsks()){c(q.getRight()>=0&&q.getRight()<3&&new HashSet<>(q.getPicks()).size()==3&&!q.getWhy().isBlank(),"quiz "+l.getId());items++;}
    count++;
  }
 }
 c(count==8&&items==24,"actual eight lessons and twenty-four questions");
 System.out.println("PASS "+checks+" compiled 26.2 checks, "+count+" new lessons and "+items+" questions");
 }
}
