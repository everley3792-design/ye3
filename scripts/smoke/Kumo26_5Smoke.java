import app.everley.lifaos.data.content.*;
import app.everley.lifaos.data.repository.*;
import app.everley.lifaos.physics.PendulumMotion;
import app.everley.lifaos.data.local.entity.TransactionEntity;
import java.time.LocalDate;
import java.nio.file.*;
import java.util.*;
public class Kumo26_5Smoke{
 static int n=0;static void c(boolean b,String s){if(!b)throw new AssertionError(s);n++;}
 static double norm(PendulumMotion.Pose p){return p.getX()*p.getX()+p.getY()*p.getY()+p.getZ()*p.getZ();}
 static TransactionEntity tx(String id,long amount,String date,String scope,String category){return new TransactionEntity(id,"income",amount,category,"","","","","",List.of(),date+"T12:00:00Z","",scope);}
 public static void main(String[]a)throws Exception{
  var p=new PendulumMotion(.36,.42);
  c(norm(p.pose())==1&&p.pose().getSpeed()==0,"at rest");
  p.impulse(2,0);c(p.pose().getSpeed()>0,"impulse");
  double max=0;
  for(int i=0;i<1200;i++){p.update(1.0/60,0,0);var x=p.pose();if(i%15==0)c(Math.abs(norm(x)-1)<1e-9&&Double.isFinite(x.getSpeed()),"constraint "+i);max=Math.max(max,Math.abs(x.getX()));}
  c(max>.05&&max<1,"reasonable excursion");c(p.pose().getSpeed()<.1,"damping");
  p.reset();c(p.pose().getSpeed()==0&&norm(p.pose())==1,"reset");
  p.impulse(Double.NaN,1);p.update(Double.POSITIVE_INFINITY,0,0);c(norm(p.pose())==1,"bad input safe");
  var x1=new PendulumMotion(.36,.42);var x2=new PendulumMotion(.36,.42);x1.impulse(1,1);x2.impulse(1,1);
  for(int i=0;i<300;i++)x1.update(1.0/60,0,0);
  for(int i=0;i<600;i++)x2.update(1.0/120,0,0);
  c(Math.abs(x1.pose().getX()-x2.pose().getX())<1e-8&&Math.abs(x1.pose().getZ()-x2.pose().getZ())<1e-8,"frame subdivision invariant");
  var b=new RewardBudget(500,0L,false);
  c(!b.over(0,500),"exact cap");c(b.over(0,501),"first above cap");c(!b.over(450,50),"remaining exact");c(b.over(450,51),"remaining exceeded");
  c(b.over(500,0),"at cap");c(new RewardBudget(0,0L,true).over(0,1),"zero cap");c(!new RewardBudget(-1,0L,false).over(0,Integer.MAX_VALUE),"uncapped");
  c(new RewardBudget(1000,0L,false).over(Integer.MAX_VALUE,Integer.MAX_VALUE),"overflow safe");
  c(MoneyMath.INSTANCE.income30(List.of(tx("now",100,"2027-02-01","me","sales"),tx("boundary",200,"2027-01-03","me","sales"),tx("future",9999,"2027-02-02","me","sales"),tx("old",999,"2027-01-02","me","sales"),tx("home",777,"2027-02-01","home","sales"),tx("correction",555,"2027-02-01","me","校正")),LocalDate.of(2027,2,1))==300,"income range");
  int lessons=0,questions=0;
  for(var id:List.of("math","science")){var course=Academy.INSTANCE.parse(Files.readString(Path.of("app/src/main/assets/academy/"+id+".txt")));var ls=course.getLessons();for(var l:ls.subList(ls.size()-(id.equals("math")?4:3),ls.size())){c(l.getAsks().size()==3,"new quiz count");c(l.getText().size()>=2&&!l.getTask().isBlank(),"lesson content");for(var q:l.getAsks()){c(q.getRight()>=0&&q.getRight()<3&&new HashSet<>(q.getPicks()).size()==3&&!q.getWhy().isBlank(),"quiz");questions++;}lessons++;}}
  c(lessons==7&&questions==21,"new content totals");
  System.out.println("PASS "+n+" compiled 26.5 checks; 7 lessons, 21 questions.");
 }
}
