package app.everley.lifaos.physics

import kotlin.math.*

/** Spherical pendulum under gravity with damping. Unit direction from pivot to bob,
 * and velocity tangent to the sphere. Symplectic update + geometric projection prevents
 * energy from accumulating through a variable display frame rate. */
class PendulumMotion(private val length:Double=0.36, private val damping:Double=0.42) {
    data class Pose(val x:Double,val y:Double,val z:Double,val speed:Double)
    private var x=0.0; private var y=0.0; private var z=1.0
    private var vx=0.0;private var vy=0.0;private var vz=0.0
    fun pose()=Pose(x,y,z,sqrt(vx*vx+vy*vy+vz*vz))
    fun reset(){x=0.0;y=0.0;z=1.0;vx=0.0;vy=0.0;vz=0.0}
    private fun tangent(){val radial=vx*x+vy*y+vz*z;vx-=radial*x;vy-=radial*y;vz-=radial*z}
    fun impulse(dx:Double,dy:Double){
        if(!dx.isFinite()||!dy.isFinite())return
        vx+=dx.coerceIn(-3.0,3.0);vy+=dy.coerceIn(-3.0,3.0);tangent()
        val speed=pose().speed;if(speed>4.0){val k=4.0/speed;vx*=k;vy*=k;vz*=k}
    }
    /** Forces in m/s² at pivot; called with nonnegative frame delta seconds. */
    fun update(seconds:Double,fx:Double=0.0,fy:Double=0.0){
        if(!seconds.isFinite()||seconds<=0.0)return
        val t=seconds.coerceAtMost(0.05)
        val n=ceil(t/(1.0/240)).toInt().coerceAtLeast(1);val dt=t/n
        val ax=fx.takeIf{it.isFinite()}?.coerceIn(-5.0,5.0)?:0.0
        val ay=fy.takeIf{it.isFinite()}?.coerceIn(-5.0,5.0)?:0.0
        repeat(n){
            val gravity=9.81/length
            val radial=ax*x+ay*y+gravity*z
            vx+=(ax-radial*x-damping*vx)*dt
            vy+=(ay-radial*y-damping*vy)*dt
            vz+=(gravity-radial*z-damping*vz)*dt
            tangent()
            x+=vx*dt;y+=vy*dt;z+=vz*dt
            val norm=sqrt(x*x+y*y+z*z)
            if(!norm.isFinite()||norm<1e-8){reset();return}
            x/=norm;y/=norm;z/=norm;tangent()
        }
    }
}
