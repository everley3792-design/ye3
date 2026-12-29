package app.everley.lifaos.data.content

import app.everley.lifaos.data.local.entity.BountyEntity
import app.everley.lifaos.data.local.entity.BountyStage
import java.time.LocalDate
object StudioDocket{
    data class Next(val id:String,val title:String,val action:String,val whenText:String)
    fun next(jobs:List<BountyEntity>,today:LocalDate):Next?{
        val active=jobs.filter{it.kind=="commission"&&it.stage!=BountyStage.POSTED&&(it.sealedAt.isBlank()||!it.finalPaid&&it.priceTwd>0)}
        val job=active.minWithOrNull(compareBy<BountyEntity>{if(it.finalPaid||it.stage==BountyStage.DELIVERED)1 else 0}.thenBy{runCatching{LocalDate.parse(it.due.take(10))}.getOrDefault(LocalDate.MAX)})?:return null
        val date=runCatching{LocalDate.parse(job.due.take(10))}.getOrNull()
        val label=when{date==null->"尚未設定交件日";date<today->"約定日已過，確認是否改期";date==today->"約定今天交件";else->"約定 ${date.monthValue}/${date.dayOfMonth} 交件"}
        val action=when(job.stage){
            BountyStage.ACCEPTED->"確認工作範圍、價格及訂金"
            BountyStage.DEPOSIT->"確認訂金紀錄、準備開始"
            BountyStage.DRAWING->"繼續製作或檢查進度"
            BountyStage.CONFIRM->"整理待確認的版本與修改項目"
            BountyStage.FINAL->"檢查最終檔案與剩餘款項"
            BountyStage.PAID->"準備交件檔案與授權資訊"
            BountyStage.DELIVERED->if(!job.finalPaid)"確認剩餘款項是否已收到" else "確認交件是否完整"
            else->"確認目前的下一步"
        }
        return Next(job.id,job.title,action,label)
    }
}
