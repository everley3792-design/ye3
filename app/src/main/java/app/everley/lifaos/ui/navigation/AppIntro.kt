package app.everley.lifaos.ui.navigation

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.theme.LifaTheme

/** 每個 App 第一次打開時的一句話說明（與網頁版相同），按「知道了」就收起。 */
object AppIntro {
    val text = mapOf(
        "guild" to "所有任務都在這裡，從 1 分鐘的微任務到年度史詩。做不完的會留著，沒有任何懲罰。",
        "timers" to "番茄鐘、5 分鐘起步鐘和生活計時器。專注的每一分鐘都會打到 Boss。",
        "override" to "把想要的現實寫成一個個面板，按「立即覆寫」確認它已經是真的。每一次都會留在顯化日誌裡。",
        "shifting" to "Shifting 的劇本、定錨與方法，練習完記一筆，技能樹會跟著成長。",
        "telekinesis" to "念力練習的計時與紀錄。重點是放鬆和專注，不是結果。",
        "tarot" to "每日一牌、三張牌陣與牌組筆記。抽過的牌會收進塔羅圖鑑。",
        "tulpa" to "和夥伴的對話、強化練習與共同的仙境。",
        "calendar" to "行程、月相與重要日子都在這裡。行程也能一鍵變成任務。",
        "wallet" to "記帳、帳戶與分類。記一筆也算練習「商隊金幣學」。",
        "affirm" to "肯定語資料夾與推送設定。首頁那句話就是從這裡來的。",
        "shop" to "用鈴錢換現實獎勵。花台幣的獎勵會先看本週額度，必要時先進冷靜箱。",
        "vault" to "想要的東西先在這裡冷靜一下。時間到了還想要，就放心兌換。",
        "gacha" to "扭蛋機：暗示、現實驚喜、小確幸、素材、稱號、回憶與幻想盲盒。花錢的獎勵都算進每週額度。",
        "pockets" to "兌換到的獎勵券都在口袋裡，什麼時候用都可以。",
        "sanctuary" to "情緒、身心照顧與私密日記。可以上 PIN 鎖。",
        "moodHistory" to "心情紀錄的歷史。只是看見，不用評分。",
        "oc" to "OC 靈感產生器與點子收藏。點子越多，圖鑑越亮。",
        "crystals" to "水晶收藏櫃與月相儀式，記下每一顆的對應與故事。",
        "passport" to "所有印章都在這本護照裡。很多印章只要回來就會慢慢蓋滿。",
        "pass" to "這一季的通行證。做什麼都會累積賽季 EXP。",
        "boss" to "把拖延、雜亂變成可愛的怪。專注和相關的任務都能造成傷害，牠們不會回血。",
        "skills" to "生活技能。任務會依標籤同時餵好幾項；Lv.3、5、8、10 會解鎖真的有效果的被動。",
        "craft" to "把任務掉落的素材合成道具、獎勵券、扭蛋券或印章。有些配方要技能等級才會解鎖。",
        "bag" to "合成或抽到的道具在這裡使用：打 Boss、加速遠征、提高掉落、自選今日共鳴。",
        "garden" to "種下種子，蓋章和專注會讓它們長大。不會枯、不會過期，收成會給碎片與鈴錢。",
        "room" to "用鈴錢佈置你想要的房間。拖曳擺放、翻面，買錯了隨時全額退回；節日活動會送限定家具。",
        "museum" to "釣到的魚、遇見的蟲、撿到的貝殼都住在這裡。每一種都有一句小知識，錯過的明年還會來。",
        "wardrobe" to "鏡子裡是島上的你。髮型、衣服、頭飾隨時換，沒有任何一件是鎖住的。",
        "genesis" to "你是這座島的創世主：倍率、機率、經驗曲線都能按加減直接調，隨時可以一鍵恢復。",
        "pets" to "每天的毛孩照護打卡。每組毛孩可以自己設定要打卡哪些照護。",
        "dex" to "所有收集一次看完：塔羅、扭蛋、配方、遠征、Boss、印章、稱號、被動與主線鏈。",
        "expedition" to "派 OC 或夥伴出門旅行，回來會帶明信片和碎片。",
        "mailbox" to "來自未來的自己、夥伴和島上居民的信。好感度越高，小劇場越多。",
        "bounty" to "把接案變成公會委託。交件就能蓋下蠟印。",
        "fortune" to "每日御神籤和自訂轉盤。選不出來的時候交給轉盤。",
        "slipList" to "籤詩都能自己編輯。",
        "chronicle" to "吟遊詩人只寫高光：這一週、這個月、這一年你做到的事。",
        "stamps" to "累計登入就會前進，不需要連續。斷掉也不會歸零。",
        "titles" to "前綴、後綴和副職業組成你的稱號。",
        "escape" to "永遠 23°C、乾淨又安靜的小房間。待 3 分鐘就好。",
    )
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("lifa_appintro", Context.MODE_PRIVATE)
    fun seen(ctx: Context, id: String) = prefs(ctx).getBoolean(id, false)
    fun markSeen(ctx: Context, id: String) = prefs(ctx).edit().putBoolean(id, true).apply()
    fun reset(ctx: Context) = prefs(ctx).edit().clear().apply()
}

@Composable
fun AppIntroCard(appId: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val msg = AppIntro.text[appId] ?: return
    var visible by remember(appId) { mutableStateOf(!AppIntro.seen(ctx, appId)) }
    val p = LifaTheme.colors
    AnimatedVisibility(visible, exit = fadeOut() + shrinkVertically()) {
        Row(
            modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp).clip(RoundedCornerShape(26.dp)).background(p.mix(p.sel, 0.2f))
                .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LifaIcon("bulb", null, size = 20.dp, tint = p.orange)
            Spacer(Modifier.width(10.dp))
            Text(msg, style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, lineHeight = 17.sp), color = p.ink, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(6.dp))
            Text(
                "知道了", style = MaterialTheme.typography.labelSmall, color = p.ink,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(p.mix(p.sel, 0.45f)).clickable { AppIntro.markSeen(ctx, appId); visible = false }.padding(horizontal = 12.dp, vertical = 9.dp),
            )
        }
    }
}
