package app.everley.lifaos.physics

import kotlin.math.*
import kotlin.random.Random

/** Small rigid stone approximation on a square cloth. Fixed 240 Hz, restitution,
 * roll damping, independent spin/flip. Outcome is a simulation, not a prediction. */
class RuneCastMotion(seed:Long,count:Int=9,dx:Double=0.0,strength:Double=1.0){
    class Stone(var x:Double,var y:Double,var z:Double,var vx:Double,var vy:Double,var vz:Double,var flip:Double,var flipV:Double,var angle:Double,var spin:Double){
        val up:Boolean get()=cos(flip)>0
        val reversed:Boolean get()=cos(angle)<-.35
    }
    private val random=Random(seed)
    private val step=1.0/240.0
    private var carry=0.0
    private var quiet=0.0
    var elapsed=0.0;private set
    var settled=false;private set
    var expired=false;private set
    var impacts=0;private set
    private fun random(a:Double,b:Double)=a+random.nextDouble()*(b-a)
    val stones=List(count.coerceIn(1,12)){
        Stone(random(.32,.68),random(.74,.91),random(.12,.28),
            dx.coerceIn(-1.0,1.0)*.4+random(-.44,.44),-random(.65,1.3)*strength.coerceIn(.6,1.4),random(.65,1.4),
            random(0.0,2*PI),random(-15.0,15.0),random(0.0,2*PI),random(-8.0,8.0))
    }
    fun advance(seconds:Double){
        if(settled||expired||!seconds.isFinite()||seconds<=0)return
        carry+=seconds.coerceAtMost(.25)
        while(carry>=step&&!settled&&!expired){carry-=step;integrate()}
    }
    private fun integrate(){
        val h=step;elapsed+=h
        for(s in stones){
            if(s.z>0||s.vz>0){
                s.vz-=5.8*h;s.z+=s.vz*h
                if(s.z<=0){
                    s.z=0.0;val hit=-s.vz
                    if(hit>.24){s.vz=hit*.39;s.flipV=s.flipV*.6+random(-4.0,4.0)*hit;s.vx*=.74;s.vy*=.74;if(hit>.4)impacts++}
                    else s.vz=0.0
                }
            }else{
                val k=exp(-5.3*h);s.vx*=k;s.vy*=k;s.spin*=k
                val flat=round(s.flip/PI)*PI;s.flipV+=(flat-s.flip)*170*h;s.flipV*=exp(-14*h)
            }
            s.x+=s.vx*h;s.y+=s.vy*h;s.flip+=s.flipV*h;s.angle+=s.spin*h
            if(s.x<.08){s.x=.08;s.vx=abs(s.vx)*.45}
            if(s.x>.92){s.x=.92;s.vx=-abs(s.vx)*.45}
            if(s.y<.08){s.y=.08;s.vy=abs(s.vy)*.45}
            if(s.y>.92){s.y=.92;s.vy=-abs(s.vy)*.45}
        }
        for(i in stones.indices)for(j in i+1 until stones.size){
            val a=stones[i];val b=stones[j];if(abs(a.z-b.z)>.055)continue
            val x=b.x-a.x;val y=b.y-a.y;val dist=hypot(x,y);if(dist>=.13)continue
            val nx=if(dist<1e-6)1.0 else x/dist;val ny=if(dist<1e-6)0.0 else y/dist
            val correction=(.13-dist)*.52
            a.x=(a.x-nx*correction).coerceIn(.08,.92);a.y=(a.y-ny*correction).coerceIn(.08,.92)
            b.x=(b.x+nx*correction).coerceIn(.08,.92);b.y=(b.y+ny*correction).coerceIn(.08,.92)
            val rel=(b.vx-a.vx)*nx+(b.vy-a.vy)*ny
            if(rel<0){val impulse=-rel*.68;a.vx-=nx*impulse;a.vy-=ny*impulse;b.vx+=nx*impulse;b.vy+=ny*impulse;a.spin-=impulse*2;b.spin+=impulse*2;if(impulse>.25)impacts++}
        }
        val calm=stones.all{it.z<=0&&it.vz==0.0&&hypot(it.vx,it.vy)<.012&&abs(it.flipV)<.05&&abs(it.spin)<.05&&abs(it.flip-round(it.flip/PI)*PI)<.035}
        quiet=if(calm)quiet+h else 0.0
        if(quiet>=.3){settled=true;stones.forEach{it.flip=round(it.flip/PI)*PI;it.flipV=0.0;it.spin=0.0;it.vx=0.0;it.vy=0.0}}
        if(elapsed>9.0&&!settled)expired=true
    }
}
