import app.everley.lifaos.physics.RuneCastMotion;
public class Kumo26_11Smoke {
  private static int checks;
  private static void ck(boolean check,String label){checks++;if(!check)throw new AssertionError(label);}
  public static void main(String[] args){
    int settled=0,up=0,count=0;
    for(long seed=0;seed<100;seed++){
      double dx=(seed%11-5)/5.0,strength=0.7+(seed%7)*.1;
      RuneCastMotion a=new RuneCastMotion(seed,9,dx,strength),b=new RuneCastMotion(seed,9,dx,strength);
      a.advance(Double.NaN);ck(a.getElapsed()==0,"NaN rejected");
      for(int i=0;i<720 && !a.getSettled()&&!a.getExpired();i++)a.advance(1.0/60);
      for(int i=0;i<1200 && !b.getSettled()&&!b.getExpired();i++)b.advance(1.0/120);
      ck(a.getSettled()||a.getExpired(),"terminal state");
      ck(a.getElapsed()<=9.01,"bounded time");
      ck(a.getSettled()==b.getSettled(),"frame-independent settled");
      if(a.getSettled())settled++;
      for(int i=0;i<9;i++){
        RuneCastMotion.Stone s=a.getStones().get(i),t=b.getStones().get(i);
        ck(Double.isFinite(s.getX())&&Double.isFinite(s.getY())&&s.getX()>=.08&&s.getX()<=.92&&s.getY()>=.08&&s.getY()<=.92,"bounds");
        ck(Math.abs(s.getX()-t.getX())<1e-7&&Math.abs(s.getY()-t.getY())<1e-7,"deterministic location");
        if(a.getSettled()){
          ck(s.getZ()==0.0&&Math.abs(Math.abs(Math.cos(s.getFlip()))-1)<1e-8,"flat settled");
          ck(s.getUp()==t.getUp()&&s.getReversed()==t.getReversed(),"frame-independent result");
          if(s.getUp())up++;count++;
        }
      }
      final double then=a.getElapsed();a.advance(20.0);ck(then==a.getElapsed(),"terminal stable");
    }
    ck(settled>=97,"settle rate "+settled);
    ck(up>count*.3 && up<count*.7,"both faces represented "+up+"/"+count);
    System.out.println("26.11 rune physics checks "+checks+" PASS, "+settled+"/100 settled; "+up+"/"+count+" face up");
  }
}
