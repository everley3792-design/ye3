package app.everley.lifaos.ui.screens.academy

import android.content.Context
import app.everley.lifaos.data.content.TutorPrivacy
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ShareOut

/** Only copies to the clipboard. Does not transmit a prompt to any provider. */
internal fun copyTutorPrompt(c:Context,body:String,label:String){
    val masked=TutorPrivacy.redact(body)
    fun copy(){ShareOut.copy(c,masked,label);LifaMessenger.banner("已複製；貼上前再確認沒有私密資料。","ChatGPT","copy")}
    if(masked!=body)LifaMessenger.ask("這段文字含有可能的信箱、電話、證件號碼或密碼。我已先遮蔽常見格式。仍請自行確認姓名、地址及私密紀錄沒有包含在內。",listOf("複製遮蔽版","返回"),who="學院"){i->if(i==0)copy()}
    else copy()
}
