import app.everley.lifaos.data.content.*;
import app.everley.lifaos.data.local.entity.RecordEntity;
import app.everley.lifaos.data.repository.ConceptCards;
import java.time.LocalDate;
import java.nio.file.*;
import java.util.*;
public class Kumo26_3Smoke {
 static int n;
 static void c(boolean p,String s){if(!p)throw new AssertionError(s);n++;}
 static RecordEntity card(String id,String state,String due,Map<String,String> data){return new RecordEntity(id,"concept_card","Question","Answer",List.of(),"m","",state,0,0,"2027-01-01",due,false,0,data,"");}
 public static void main(String[]a)throws Exception{
 var day=LocalDate.of(2027,1,11);var rows=new ArrayList<RecordEntity>();
 for(int i=0;i<30;i++)rows.add(card(""+i,"",day.toString(),Map.of()));
 c(ConceptCards.INSTANCE.due(rows,day).size()==25,"cap");
 rows.add(card("graded","",day.toString(),Map.of("last",day.toString())));
 c(ConceptCards.INSTANCE.due(rows,day).size()==24,"cap includes graded");
 c(ConceptCards.INSTANCE.due(List.of(card("off","off",day.toString(),Map.of()),card("future","",day.plusDays(1).toString(),Map.of()),card("bad","","bad",Map.of())),day).isEmpty(),"exclude archived, future, invalid");
 for(var g:Fsrs.Grade.values()){var r=ConceptCards.INSTANCE.next(rows.get(0),day,g,day.toString());c(r.getNum()>0&&r.getNum2()>=1&&r.getNum2()<=10,"valid FSRS");c(LocalDate.parse(r.getUntil()).isAfter(day),"future");c(r.d("reps").equals("1"),"attempt");c(r.equals(ConceptCards.INSTANCE.next(r,day,g,"now")),"idempotent");if(g==Fsrs.Grade.AGAIN)c(r.getUntil().equals(day.plusDays(1).toString()),"tomorrow");}
 var all=new ArrayList<OpenQuestions.Prompt>();for(var f:List.of("open_bank","open_bridge"))all.addAll(OpenQuestions.INSTANCE.parse(Files.readString(Path.of("app/src/main/assets/academy/"+f+".txt"))));
 c(all.size()>=102,"at least original 102 prompts");c(all.stream().filter(x->!x.getId().startsWith("engadv")&&!x.getId().startsWith("zhbridge")&&!x.getId().startsWith("socbridge")&&!x.getId().startsWith("zool-")).count()==102,"prior prompts retained");c(all.stream().map(x->x.getId()).distinct().count()==all.size(),"unique ids");c(all.stream().map(x->x.getQuestion()).distinct().count()==all.size(),"distinct text");
 var counts=new HashMap<String,Integer>();for(int i=0;i<5;i++)for(int slot=0;slot<2;slot++)counts.merge(Campus.INSTANCE.cell(day.plusDays(i),slot),1,Integer::sum);
 c(counts.size()==5&&counts.values().stream().allMatch(x->x==2),"core balance");
 int lessons=0,questions=0;
 for(var id:List.of("science","social")){var course=Academy.INSTANCE.parse(Files.readString(Path.of("app/src/main/assets/academy/"+id+".txt")));var ls=course.getLessons();for(var l:ls.stream().filter(l->id.equals("science")?Set.of("science-22","science-23","science-24","science-25","science-26","science-27").contains(l.getId()):Set.of("social-17","social-18","social-19").contains(l.getId())).toList()){c(l.getAsks().size()==2,"2 questions "+l.getId());c(l.getText().size()>=2&&!l.getTask().isBlank(),"actual lesson");for(var q:l.getAsks()){c(q.getRight()>=0&&q.getRight()<3&&q.getPicks().size()==3&&!q.getWhy().isBlank(),"valid question");questions++;}lessons++;}}
 c(lessons==9&&questions==18,"nine lessons and eighteen tests");
 System.out.println("PASS "+n+" compiled 26.3 checks");
 }
}
