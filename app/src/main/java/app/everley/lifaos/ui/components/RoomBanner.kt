package app.everley.lifaos.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.theme.LifaTheme
import kotlin.math.min

/** Original contextual illustration, deliberately static for low-motion / busy schedules.
 * It is decoration only; the title, actual status and actions remain accessible controls. */
@Composable
fun RoomBanner(kind:String,title:String,detail:String,modifier:Modifier=Modifier){
    val p=LifaTheme.colors;val studio=kind=="studio"
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(p.surface)){
        Canvas(Modifier.fillMaxWidth().height(148.dp)){
            val sx=size.width/400f;val sy=size.height/174f;val k=min(sx,sy)
            fun o(x:Float,y:Float)=Offset(x*sx,y*sy)
            fun s(w:Float,h:Float)=Size(w*sx,h*sy)
            fun rect(x:Float,y:Float,w:Float,h:Float,c:Color,r:Float=5f)=drawRoundRect(c,o(x,y),s(w,h),CornerRadius(r*k,r*k))
            fun line(x:Float,y:Float,x2:Float,y2:Float,c:Color,thick:Float=2f)=drawLine(c,o(x,y),o(x2,y2),thick*k,StrokeCap.Round)
            val wall=if(studio)Color(0xFFF1DCC8) else Color(0xFFE4E7CF)
            val floor=if(studio)Color(0xFFD4AE89) else Color(0xFFD3B68B)
            val wood=Color(0xFFAA825E);val edge=Color(0xFF795F4B)
            drawRect(Brush.verticalGradient(listOf(wall,Color(0xFFF7ECD7))))
            rect(0f,126f,400f,48f,floor,0f)
            for(i in 0..5)line(i*94f-25f,126f,i*94f+4f,174f,Color(0x44A58465),1.2f)
            // Window, light and layered landscape, drawn as original simple vector shapes.
            rect(25f,17f,107f,91f,wood,13f);rect(30f,22f,97f,80f,Color(0xFFB3D9E0),8f)
            drawCircle(Color(0xFFFFE3A0),10f*k,o(102f,43f))
            drawPath(Path().apply{moveTo(30*sx,85*sy);quadraticTo(55*sx,48*sy,79*sx,78*sy);quadraticTo(108*sx,55*sy,127*sx,82*sy);lineTo(127*sx,102*sy);lineTo(30*sx,102*sy);close()},Color(0xFF86B79B))
            drawPath(Path().apply{moveTo(30*sx,96*sy);quadraticTo(68*sx,73*sy,91*sx,96*sy);quadraticTo(113*sx,83*sy,127*sx,91*sy);lineTo(127*sx,102*sy);lineTo(30*sx,102*sy);close()},Color(0xFF64967F))
            line(78f,24f,78f,100f,Color(0xFFF8E8CE),4f);line(32f,64f,125f,64f,Color(0xFFF8E8CE),4f)
            rect(19f,103f,119f,9f,Color(0xFFD7B793),4f)
            // Blackboard or pinboard
            rect(152f,18f,205f,83f,wood,10f)
            rect(157f,23f,195f,73f,if(studio)Color(0xFFCCA984) else Color(0xFF577F71),6f)
            if(studio){
                listOf(0,1,2).forEach { i -> val x=167f+i*59f;rect(x,35f,48f,48f,Color(0xFFF6EBD7),3f);drawCircle(listOf(Color(0xFFCF85A1),Color(0xFF86A98D),Color(0xFF94ABD0))[i],10f*k,o(x+24,51f));line(x+9,70f,x+39,70f,Color(0xFFB39880),2f) }
            }else{
                for(i in 0..2)line(176f,40f+i*16f,230f+16*i,40f+i*16f,Color(0xA8F3F4D8),3f)
                drawCircle(Color(0xFFD5DEC7),21f*k,o(309f,59f),style=Stroke(2.5f*k))
                line(289f,64f,313f,45f,Color(0xFFE8B768),3f);line(313f,45f,328f,67f,Color(0xFFE8B768),3f)
            }
            // Two distinct room arrangements, broad silhouettes and simple tactile details.
            if(studio){
                rect(160f,119f,169f,12f,wood,5f);rect(175f,131f,10f,36f,edge,3f);rect(310f,131f,10f,36f,edge,3f)
                rect(221f,105f,62f,13f,Color(0xFFF7F3E8),4f);line(228f,110f,276f,110f,Color(0xFF9D8AB6),2f)
                rect(188f,94f,18f,25f,Color(0xFF8C9CB9),5f);line(195f,82f,195f,97f,Color(0xFFB17859),3f);line(201f,85f,201f,97f,Color(0xFF7D9778),3f)
                rect(270f,92f,41f,25f,Color(0xFF6A786F),5f);rect(274f,96f,33f,17f,Color(0xFFE5DFC9),3f)
                rect(233f,141f,54f,9f,Color(0xFF9BADC2),5f);rect(243f,151f,6f,18f,edge);rect(272f,151f,6f,18f,edge)
            }else{
                listOf(172f,265f).forEach{x->rect(x,119f,72f,10f,wood,4f);rect(x+8,129f,7f,34f,edge,2f);rect(x+57,129f,7f,34f,edge,2f);rect(x+12,108f,42f,11f,Color(0xFFF3E8D2),2f);line(x+32,109f,x+32,118f,Color(0xFFC7B29A),1f);rect(x+15,139f,41f,9f,Color(0xFF90B5A5),5f);rect(x+20,148f,5f,19f,edge,2f);rect(x+47,148f,5f,19f,edge,2f)}
            }
            // Potted plant.
            rect(58f,142f,34f,28f,Color(0xFFBC8064),6f)
            line(75f,144f,75f,116f,Color(0xFF617D61),3f)
            drawOval(Color(0xFF80A481),o(51f,116f),s(26f,13f));drawOval(Color(0xFF73966D),o(74f,108f),s(23f,15f))
            drawOval(Color(0xFF91B18A),o(63f,104f),s(16f,18f))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Column(Modifier.weight(1f)){
                Text(title,style=MaterialTheme.typography.titleLarge,color=p.ink)
                Text(detail,style=MaterialTheme.typography.bodyMedium,color=p.ink2,modifier=Modifier.padding(top=3.dp))
            }
        }
    }
}
