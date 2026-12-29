import app.everley.lifaos.data.content.*;
public class Kumo26_14Smoke{
 static int n; static void ck(boolean a,String b){if(!a)throw new AssertionError(b);n++;}
 public static void main(String[] args){
  var p=ReviewPolicy.INSTANCE;var redact=TutorPrivacy.INSTANCE;
  int s=0;for(int i=1;i<=4;i++){s=p.nextFailure(s,Fsrs.Grade.AGAIN);ck(s==i,"consecutive lapse");ck(p.needsStudy(s)==(i==4),"pause threshold");}
  ck(p.nextFailure(Integer.MAX_VALUE,Fsrs.Grade.AGAIN)==4,"overflow safe");
  ck(p.nextFailure(s,Fsrs.Grade.GOOD)==0,"success resets streak");
  ck(!p.canSchedule("study")&&!p.canSchedule("off")&&p.canSchedule(""),"excluded state");
  for(var grade:Fsrs.Grade.values()){
   ck(p.gradedChoice(grade,false,false)==grade,"ordinary grade");
   ck(p.gradedChoice(grade,false,true)==Fsrs.Grade.AGAIN,"guess conservative");
   ck(p.gradedChoice(grade,true,false)==(grade==Fsrs.Grade.AGAIN?grade:Fsrs.Grade.HARD),"hint conservative");
  }
  ck(redact.redact("email learner@example.test and 0912-345-678").equals("email [已隱藏] and [已隱藏]"),"mask examples");
  ck(redact.redact("密碼：synthetic-example").equals("[已隱藏]"),"credential line");
  ck(redact.redact("Solve x^2+2x=12 at 20:30. 0.85").equals("Solve x^2+2x=12 at 20:30. 0.85"),"preserve lesson");
  ck(redact.redact("+886 912 345 678").equals("[已隱藏]"),"international test");
  System.out.println("PASS "+n+" study recovery and tutor redaction policy checks");
 }
}
