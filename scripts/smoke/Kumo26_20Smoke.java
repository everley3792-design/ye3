import app.everley.lifaos.data.content.CalendarPresentation;
import app.everley.lifaos.data.content.NotePersistence;
import app.everley.lifaos.data.content.ReaderSafety;
import app.everley.lifaos.data.repository.CareActionPolicy;
import app.everley.lifaos.data.repository.RedemptionPolicy;
import app.everley.lifaos.ui.navigation.NavigationPolicy;
import java.time.LocalDate;
import java.util.*;

/** Pure JVM checks from the actual compiled app classes, not an Android UI/Room test. */
public class Kumo26_20Smoke {
    static int n=0;
    static void check(boolean yes,String label){if(!yes)throw new AssertionError(label);n++;}
    public static void main(String[] args){
        var c=CalendarPresentation.INSTANCE;
        for(int y=2024;y<=2032;y++)for(int m=1;m<=12;m++){
            var d=LocalDate.of(y,m,1);var grid=c.month(d);
            check(Set.of(28,35,42).contains(grid.size()),"grid length");
            check(grid.get(0).getDayOfWeek().getValue()==1&&grid.get(grid.size()-1).getDayOfWeek().getValue()==7,"week alignment");
            check(grid.stream().filter(x->x.getYear()==d.getYear()&&x.getMonth()==d.getMonth()).count()==d.lengthOfMonth(),"all dates");
            for(int i=1;i<grid.size();i++) check(grid.get(i-1).plusDays(1).equals(grid.get(i)),"continuous dates");
            for(var x:grid){var week=c.week(x);check(week.contains(x)&&week.size()==7&&week.get(0).getDayOfWeek().getValue()==1,"week selection");}
        }
        check(c.shift(LocalDate.of(2027,1,31),"month",1).equals(LocalDate.of(2027,2,28)),"clamped month");
        check(c.shift(LocalDate.of(2028,1,31),"month",1).equals(LocalDate.of(2028,2,29)),"leap date");
        check(c.timeText(false,"","12:00").equals("未定時間"),"no false timing");
        check(c.timeText(false,"9:00","10:00").equals("09:00–10:00"),"timed");
        check(c.timeText(true,"9:00","10:00").equals("全天"),"all day");
        var r=ReaderSafety.INSTANCE;
        for(int count=0;count<=30;count++)for(int raw=-40;raw<=80;raw++)check(r.chapter(raw,count)==(count<=0?0:Math.max(0,Math.min(raw,count-1))),"chapter");
        for(int len=0;len<=50;len++)for(int raw=-20;raw<=70;raw++)check(r.offset(raw,len)==Math.max(0,Math.min(raw,len)),"offset");
        for(long i=-10;i<=50;i++)for(long j=-10;j<=50;j++)check(r.accept(i,j)==(i>j),"reader receipt");
        for(String v:List.of("","NaN","Infinity","-Infinity","abc","-5","1000","27.5")){
            float x=r.safeFloat(v,19f,12f,40f);check(Float.isFinite(x)&&x>=12&&x<=40,"font bounds");
        }
        var care=CareActionPolicy.INSTANCE;
        for(boolean already:new boolean[]{false,true})for(Boolean desired:new Boolean[]{null,false,true})for(boolean active:new boolean[]{false,true})for(String exp:new String[]{null,"old","today"}){
            boolean next=desired==null?!already:desired;Boolean want=active&&!"old".equals(exp)&&next!=already?next:null;
            check(Objects.equals(care.target(already,desired,active,"today",exp),want),"care expected state");
        }
        check(care.widgetDesired("row:old","today")==null,"old widget");
        check(Boolean.TRUE.equals(care.widgetDesired("row:today","today")),"widget completion");
        check(Boolean.FALSE.equals(care.widgetDesired("undo:today","today")),"widget undo");
        check(care.incrementForCompletion(true)==0,"duplicate reward");
        var navi=NavigationPolicy.INSTANCE;
        for(var e:navi.getAliases().entrySet()){
            String old=e.getKey(), fresh=e.getValue();
            for(String lock:List.of(old,fresh))for(String route:List.of(old,fresh,old+"/detail",fresh+"/detail")){
                check(!navi.previewAllowed(route,true,Set.of(lock)),"alias privacy");
                check(navi.previewAllowed(route,false,Set.of(lock)),"unsealed alias");
            }
            check(navi.representatives(List.of(old,fresh,"today"),Set.of(old),Map.of()).equals(List.of("today")),"alias hidden");
        }
        var p=RedemptionPolicy.INSTANCE;
        for(boolean exists:new boolean[]{false,true})for(boolean already:new boolean[]{false,true})for(boolean expected:new boolean[]{false,true})for(boolean desired:new boolean[]{false,true})for(Long paid:new Long[]{null,-1L,0L,1L,125L,1000000001L})for(boolean linked:new boolean[]{false,true}){
            var a=p.decision(exists,already,expected,desired,paid,linked);
            boolean valid=exists&&already==expected&&already!=desired&&(paid==null||(desired&&paid>0&&paid<=1000000000L));
            check(a.getChange()==valid,"coupon state");check(a.getCreateExpense()==(valid&&paid!=null&&!linked&&desired),"expense once");
        }
        check(p.amount(" 125 ")==125L&&p.amount("1.5")==null,"amount validation");
        var note=NotePersistence.INSTANCE;
        for(String raw:List.of("","\n","a\nb\n","中文🙂英語🐇","筆記📕\n".repeat(1000),"x".repeat(179999)+"🙂"+"y".repeat(10)))for(int size:new int[]{2,3,5,12,180000}){
            var chunks=note.chunks(raw,size);
            check(chunks.stream().allMatch(x->x.length()<=size),"bounded chunks");
            check(chunks.stream().allMatch(x->x.isEmpty()||!Character.isHighSurrogate(x.charAt(x.length()-1))),"unicode boundary");
            var h=note.digest(raw);check(raw.equals(note.join(chunks,chunks.size(),h)),"round trip");
            check(note.join(chunks.subList(0,chunks.size()-1),chunks.size(),h)==null,"missing part");
            var bad=new ArrayList<>(chunks);bad.set(0,bad.get(0)+"x");check(note.join(bad,bad.size(),h)==null,"checksum");
        }
        for(long i=0;i<=40;i++)for(long j=0;j<=40;j++)check(note.accept(i,j)==(i>j),"note receipt");
        for(String h:List.of("NaN","Infinity","-20","1414","9000","20000")){
            float height=note.pageHeight(h);int w=note.renderWidth(2000,height,12000000L);
            check(Float.isFinite(height)&&w>=1&&(double)w*w*height/1000<=12000000.0,"export bounds");
        }
        check(note.voices("a,,b,a","b").equals("a,b"),"audio dedupe");
        System.out.println("PASS "+n+" compiled 26.14–26.20 calendar, care, rewards, reader and note policy checks");
    }
}
