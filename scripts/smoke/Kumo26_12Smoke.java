import app.everley.lifaos.data.content.*;
import app.everley.lifaos.data.local.entity.RecordEntity;
import java.time.LocalDate;
import java.util.*;
import java.nio.file.*;
public class Kumo26_12Smoke {
 static int n;
 static void ck(boolean p,String s){if(!p)throw new AssertionError(s);n++;}
 static RecordEntity rec(String title,String body,String tag,Map<String,String>d,double num){return new RecordEntity("test","st_plan",title,body,List.of(),"",tag,"",num,0.0,"2027-01-11T12:30:00+08:00","",false,0,d,"");}
 public static void main(String[]args)throws Exception{
  var e=SocialEvidence.INSTANCE;var d=LocalDate.of(2027,1,11);
  ck(e.number("")==null,"unknown");ck(e.number("0")==0L,"actual 0");ck(e.number("-1")==null&&e.number("1,2")==null,"invalid");ck(e.number("1,234")==1234L,"formatted");
  ck(e.rate(5L,null)==null&&e.rate(5L,0L)==null,"unknown denominator");ck(e.rate(0L,100L)==0D,"actual zero percent");ck(e.rate(5L,100L)==5D,"rate");
  var x=rec("title","body","Facebook,Instagram",Map.of("kind","成品"),0);
  ck(!e.approved(x),"not initially approved");var a=e.approvalFingerprint(x);var ap=rec("title","body","Facebook,Instagram",Map.of("kind","成品","approvedFingerprint",a),0);
  ck(e.approved(ap),"same draft approved");ck(!e.approved(rec("title","edited","Facebook,Instagram",ap.getData(),0)),"body invalidates");ck(!e.approved(rec("title","body","Facebook",ap.getData(),0)),"platform invalidates");
  ck(!e.completePlatforms(ap,Set.of("Facebook")),"one platform not all");ck(e.completePlatforms(ap,Set.of("Facebook","Instagram")),"both confirmed");ck(!e.completePlatforms(rec("t","b","",Map.of(),0),Set.of()),"no target");
  ck(e.actualReach(x)==null,"missing reach");var zero=rec("t","b","Facebook",Map.of("24h_reach","0","24h_recorded","yes"),0);
  ck(e.actualRecorded(zero)&&e.actualReach(zero)==0,"actual zero observed");ck(e.due(x,d,d)==null,"not yet due");ck(e.due(x,d,d.plusDays(1)).equals("24h"),"24h due");ck(e.due(zero,d,d.plusDays(3))==null,"24h recorded");ck(e.due(zero,d,d.plusDays(7)).equals("7d"),"7d due");ck(e.due(x,d,d.plusDays(20))==null,"no overdue debt");
  var c=Academy.INSTANCE.parse(Files.readString(Path.of("app/src/main/assets/academy/animal.txt")));var ls=c.getLessons();ck(ls.size()==24,"preserve 16 add 8");var ids=new HashSet<String>();int count=0;
  for(var l:ls.subList(16,24)){ids.add(l.getId());ck(l.getAsks().size()==3&&l.getText().size()>=2&&!l.getTask().isBlank(),"content "+l.getId());for(var q:l.getAsks()){ck(q.getPicks().size()==3&&new HashSet<>(q.getPicks()).size()==3&&q.getRight()>=0&&q.getRight()<3&&!q.getWhy().isBlank(),"question");count++;}}
  ck(count==24,"24 questions");var b=OpenQuestions.INSTANCE.parse(Files.readString(Path.of("app/src/main/assets/academy/open_bank.txt"))).stream().filter(p->p.getId().startsWith("zool-")).toList();ck(b.size()==16&&b.stream().allMatch(p->ids.contains(p.getLesson())),"all open prompts linked");
  ck(!Files.readString(Path.of("app/src/main/assets/academy/animal.txt")).contains("超過十二小時"),"no arbitrary wait threshold");System.out.println("PASS "+n+" social evidence/animal lesson checks");
 }
}
