import app.everley.lifaos.ui.navigation.NavigationPolicy;
import java.util.*;
public class Kumo26_13Smoke {
 static int n;static void ck(boolean ok,String message){if(!ok)throw new AssertionError(message);n++;}
 public static void main(String[]args){
  var p=NavigationPolicy.INSTANCE;
  var all=List.of("academy","vocab","books","calendar","weather","notes");
  var groups=Map.of("academy","academy","vocab","academy","books","academy","calendar","calendar","weather","calendar","notes","notes");
  for(int mask=0;mask<(1<<all.size());mask++){
   var hidden=new HashSet<String>();for(int i=0;i<all.size();i++)if((mask&(1<<i))!=0)hidden.add(all.get(i));
   var actual=p.representatives(all,hidden,groups);
   ck(actual.stream().noneMatch(hidden::contains),"hidden never representative");
   ck(actual.stream().map(groups::get).distinct().count()==actual.size(),"one visible representative each");
   ck(actual.stream().map(groups::get).collect(java.util.stream.Collectors.toSet()).equals(all.stream().filter(i->!hidden.contains(i)).map(groups::get).collect(java.util.stream.Collectors.toSet())),"no visible suite lost");
  }
  for(String r:List.of("tea/chat","sanctuary","moodHistory","papers","weekly","insight")){ck(!p.previewAllowed(r,true,Set.of()),"private default "+r);ck(p.previewAllowed(r,false,Set.of()),"unlocked "+r);}
  for(var i:List.of("books","vocab","calendar","oc","notes","guild","pets","tarot","bounty","food")){ck(!p.previewAllowed(i+"/sub",true,Set.of(i)),"specific lock "+i);ck(p.previewAllowed(i+"/sub",false,Set.of(i)),"unlock "+i);}
  ck(!p.previewAllowed("atelier/sell",true,Set.of("clients")),"buyer info alias");
  ck(!p.previewAllowed("vocab/cards",true,Set.of("academy")),"suite should not expose review");
  ck(p.previewAllowed("garden",true,Set.of("notes")),"unrelated route unaffected");
  System.out.println("PASS "+n+" navigation/privacy policy checks");
 }
}
