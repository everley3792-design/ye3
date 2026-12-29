package app.everley.lifaos.data.content
import app.everley.lifaos.data.local.entity.RecordEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit
object SocialEvidence {
 val windows=listOf("24h","7d")
 fun number(raw:String):Long?{val s=raw.trim();if(!s.matches(Regex("[0-9]+|[0-9]{1,3}(,[0-9]{3})+")))return null;return s.replace(",","").toLongOrNull()}
 fun rate(n:Long?,d:Long?):Double?=if(n!=null&&d!=null&&d>0)n.toDouble()*100.0/d else null
 fun metric(r:RecordEntity,window:String,field:String)=number(r.d("${window}_$field"))
 fun due(r:RecordEntity,posted:LocalDate,today:LocalDate):String?{val age=ChronoUnit.DAYS.between(posted,today);return when{age in 7..14&&r.d("7d_recorded").isBlank()->"7d";age in 1..6&&r.d("24h_recorded").isBlank()->"24h";else->null}}
 fun actualRecorded(r:RecordEntity)=r.d("24h_recorded").isNotBlank()||r.d("7d_recorded").isNotBlank()||r.d("reachKnown")=="1"||r.num>0
 fun actualReach(r:RecordEntity):Double?=metric(r,"7d","reach")?.toDouble()?:metric(r,"24h","reach")?.toDouble()?:r.num.takeIf{r.d("reachKnown")=="1"||it>0}
 fun confirmedPlatforms(r:RecordEntity)=r.d("publishedPlatforms").split(',').filter{it.isNotBlank()}.toSet()
 fun completePlatforms(r:RecordEntity,confirmed:Set<String>):Boolean{val targets=r.tag.split(',').filter{it.isNotBlank()}.toSet();return targets.isNotEmpty()&&confirmed.containsAll(targets)}
 fun approvalFingerprint(r:RecordEntity):String{val data=listOf(r.title,r.body,r.tag,r.d("tags"),r.d("kind"),r.at).joinToString(""){"${it.length}:$it"};return java.security.MessageDigest.getInstance("SHA-256").digest(data.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}}
 fun approved(r:RecordEntity)=r.body.isNotBlank()&&r.d("approvedFingerprint")==approvalFingerprint(r)
}
