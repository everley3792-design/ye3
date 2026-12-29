import app.everley.lifaos.data.content.*;
import app.everley.lifaos.data.repository.*;
import java.time.LocalDate;
import java.nio.file.*;
import java.util.*;

public class Kumo26_10Smoke{
 static int n; static void c(boolean ok,String message){if(!ok)throw new AssertionError(message);n++;}
 public static void main(String[]args)throws Exception{
  var a=Almanac.INSTANCE;
  a.setSource(()->{try{return Files.readString(Path.of("app/src/main/assets/almanac.txt"));}catch(Exception e){throw new RuntimeException(e);}});
  var all=a.getAll();c(all.size()==121,"full year content");c(all.stream().map(Almanac.Event::getKey).distinct().count()==121,"stable event IDs");
  for(int m=1;m<=12;m++){int month=m;c(all.stream().anyMatch(e->e.getFrom().getMonthValue()==month),"coverage month "+m);}
  var mode="dawn_full";var weights=Alm.INSTANCE.load(List.of(),mode);var due=a.dues(all,weights);
  c(due.size()==121,"date window per event");
  for(var e:all){
   var w=e.getWindow();var pick=due.get(e.getKey()).getDay();c(w.contains(pick),"within window "+e.getKey());
   boolean has=w.stream().anyMatch(x->DawnPlan.INSTANCE.workday(x,mode)&&!DawnPlan.INSTANCE.holiday(x,mode));
   if(has)c(DawnPlan.INSTANCE.workday(pick,mode)&&!DawnPlan.INSTANCE.holiday(pick,mode),"avoid rest when possible "+e.getKey());
  }
  for(var monday:ThemeWeek.INSTANCE.mondays(2027)){
   var dates=ThemeWeek.INSTANCE.dates(monday,mode);c(dates.size()==5,"five stable steps");
   for(int i=0;i<dates.size();i++)c(ThemeWeek.INSTANCE.index(dates.get(i),mode)==i,"step index "+i);
   c(ThemeWeek.INSTANCE.index(monday.plusDays(2),mode)==-1,"no Wed scheduled task");
   c(ThemeWeek.INSTANCE.index(monday.plusDays(6),mode)==-1,"no Sunday task");
   c(dates.get(4).equals(monday.plusDays(5)),"Sat project endpoint");
  }
  for(var sample:Map.of("2027-01-02","newyear","2027-02-06","cny","2027-03-10","blossom","2027-04-11","birdweek","2027-06-09","dragon","2027-07-20","icefest","2027-09-15","moon","2027-10-02","osmanthus","2027-10-28","halloween","2027-12-24","xmas").entrySet()){
   c(IslandEvents.INSTANCE.running(LocalDate.parse(sample.getKey()),0,Set.of()).stream().anyMatch(e->e.getEvent().getId().equals(sample.getValue())),"Island event "+sample.getValue());
  }
  c(IslandEvents.INSTANCE.running(LocalDate.of(2027,1,5),30,Set.of()).stream().anyMatch(e->e.getKey().equals("day30")),"30-login unlock");
  c(IslandEvents.INSTANCE.running(LocalDate.of(2027,1,5),30,Set.of("day30:done")).stream().noneMatch(e->e.getKey().equals("day30")),"completed milestone not repeated");
  var sleeps=DawnPlan.INSTANCE.plan(3,false,false,List.of(),mode,false).stream().filter(b->b.getId().startsWith("sleep")).mapToInt(b->b.getTo()-b.getFrom()).sum();c(sleeps==510,"8.5h date-spanning sleep");
  System.out.println("PASS "+n+" event calendar and schedule checks");
 }
}
