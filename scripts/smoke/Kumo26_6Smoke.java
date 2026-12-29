import app.everley.lifaos.data.content.*;
import app.everley.lifaos.physics.*;
import kotlin.Pair;
import java.util.*;
public class Kumo26_6Smoke{
 static int n=0;static void c(boolean b,String s){if(!b)throw new AssertionError(s);n++;}
 public static void main(String[]a){
  var m=AssessmentMath.INSTANCE;
  c(m.fraction(0,0)==null,"unknown");c(m.fraction(0,4)==0,"real zero");c(m.fraction(3,4)==.75,"ratio");c(m.fraction(7,4)==1,"bounded correct");
  c(m.recorded(.6,"0")==null,"unassessed excluded");c(m.recorded(0,"1")==0,"assessed zero retained");c(m.recorded(.8,"")==.8,"legacy preserved");
  c(m.valid(Double.NaN)==null&&m.valid(-.1)==null&&m.valid(1.1)==null,"invalid reject");
  c(m.weighted(List.of(new Pair<Double,Integer>(null,50)))==null,"missing not fabricated");
  c(m.weighted(List.of(new Pair<Double,Integer>(.8,30),new Pair<Double,Integer>(null,70)))==.8,"known weight only");
  c(Math.abs(m.weighted(List.of(new Pair<Double,Integer>(0.,25),new Pair<Double,Integer>(1.,75)))-.75)<1e-8,"valid zero included");
  c(!m.sufficient(List.of(new Pair<Double,Integer>(1.,10)),60),"attendance only no credit");
  c(m.sufficient(List.of(new Pair<Double,Integer>(0.,20),new Pair<Double,Integer>(.5,40)),60),"valid sufficient");
  var sc=StudioClock.INSTANCE;
  c(sc.elapsedMillis(1000,61000)==1,"one minute");
  c(sc.elapsedMillis(1000,1000)==0,"same time");
  c(sc.elapsedMillis(1000,100)==0,"clock rollback");
  c(sc.elapsedMillis(1000,360000000)==600,"forgotten max");
  c(sc.addConfirmed(20,15)==35,"prior actual time preserved");
  c(sc.addConfirmed(20,-5)==20,"no negative");
  c(sc.addConfirmed(20,0)==20,"stop without adding");
  c(sc.addConfirmed(Double.NaN,25)==25,"legacy invalid");
  int settled=0,attempts=0;var observed=new HashSet<Integer>();
  for(int sides:new int[]{4,6,8,10,12,20})for(int j=0;j<4;j++){
    var tray=new DiceTray(5f,6f,100L+sides*20+j);var die=tray.add(sides,false,0);tray.throwAll(List.of(die),0f,0f,1f);
    int steps=0;while(!tray.getRest()&&steps++<1500){tray.step(1/60f);tray.getHits().clear();}
    attempts++;if(tray.getRest()&&!die.getCocked()){settled++;c(die.getValue()>= (sides==10?0:1)&&die.getValue()<=sides,"settled valid face");observed.add(die.getValue());}
    c(Float.isFinite(die.getP().x)&&Float.isFinite(die.getP().y)&&Float.isFinite(die.getP().z),"finite");
  }
  c(settled>=attempts/2,"most rolls settle");c(observed.size()>3,"varied faces");
  System.out.println("PASS "+n+" compiled 26.6 checks; dice "+settled+"/"+attempts+" settled, invalid cases must not be reported by UI.");
 }
}
