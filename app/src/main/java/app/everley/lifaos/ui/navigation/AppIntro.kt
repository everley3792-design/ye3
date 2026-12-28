package app.everley.lifaos.ui.navigation

import androidx.compose.ui.unit.sp
import app.everley.lifaos.ui.components.clickable
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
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
        "almanac" to "一整年，每週一兩件和霖蘅一起做的事，島上和現實都有。每件附一份作業，交的日子會避開忙的那幾天。",
        "tiny" to "你記下來的那些小習慣都在筒裡。抽一張來做，換一張也可以，沒做不會記。",
        "timers" to "番茄鐘、5 分鐘起步鐘和生活計時器。專注的每一分鐘都會打到 Boss。",
        "override" to "一天看一格就好：唸一次那句話，按住三秒寫進現實，再挑一件順手的小事帶走。",
        "today" to "今天所有的事排成一條線。往右滑是做好了，往左滑是改天，做不完的不會變成紅字。",
        "shifting" to "Shifting 的劇本、定錨與方法，練習完記一筆，技能樹會跟著成長。",
        "telekinesis" to "念力練習的計時與紀錄。重點是放鬆和專注，不是結果。",
        "tarot" to "自己洗牌、切牌、抽牌、翻牌，順序是真的洗出來的。七十八張各有愛情、創作、自己、金錢四個面向，牌陣也能自己設計。洗切抽都可以自動。",
        "tulpa" to "她現在在做什麼、十二種帶著做的練習、你們的仙境，和一起走過的紀錄。",
        "calendar" to "行程、月相與重要日子都在這裡。行程也能一鍵變成任務。",
        "wallet" to "記帳、帳戶與分類。記一筆也算練習「商隊金幣學」。",
        "affirm" to "一句一句放給你聽，霖蘅唸或自己錄都可以。還有 369、描字、呼吸和鏡子，句庫一百二十句。",
        "shop" to "用鈴錢換現實獎勵，照貨架分類，價錢用台中現在的物價。花台幣的會先看本週額度。",
        "vault" to "想要的東西先在這裡冷靜一下。時間到了還想要，就放心兌換。",
        "gacha" to "旋鈕要自己轉。扭蛋會滾、會疊，手機傾斜它們也跟著跑。花錢的獎勵都算進每週額度。",
        "pockets" to "兌換到的獎勵券都在口袋裡，什麼時候用都可以。",
        "sanctuary" to "情緒、身心照顧與私密日記。可以上 PIN 鎖。",
        "moodHistory" to "心情紀錄的歷史。只是看見，不用評分。",
        "oc" to "角色、關係圖、世界觀百科、物種護照和靈感題。詞條裡打 [[名字]] 就會連起來。",
        "crystals" to "水晶收藏櫃與月相儀式，記下每一顆的對應與故事。",
        "passport" to "所有印章都在這本護照裡。很多印章只要回來就會慢慢蓋滿。",
        "pass" to "這一季的通行證。做什麼都會累積賽季 EXP。",
        "boss" to "把拖延、雜亂變成可愛的怪。專注和相關的任務都能造成傷害，牠們不會回血。",
        "skills" to "生活技能。任務會依標籤同時餵好幾項；Lv.3、5、8、10 會解鎖真的有效果的被動。",
        "craft" to "把任務掉落的素材合成道具、獎勵券、扭蛋券或印章。有些配方要技能等級才會解鎖。",
        "bag" to "合成或抽到的道具在這裡使用：打 Boss、加速遠征、提高掉落、自選今日共鳴。",
        "garden" to "種下種子，蓋章和專注會讓它們長大。不會枯、不會過期，收成會給碎片與鈴錢。",
        "room" to "用鈴錢佈置你想要的房間。拖曳擺放、翻面，買錯了隨時全額退回。窗外的天氣和季節可以換，霖蘅偶爾會坐在窗邊。",
        "genesis" to "你是這座島的創世主：倍率、機率、經驗曲線都能按加減直接調，隨時可以一鍵恢復。",
        "pets" to "每天的毛孩照護打卡。每組毛孩可以自己設定要打卡哪些照護。",
        "dex" to "大百科：動物、植物、神話生物、神祇、巫術與符號，每一頁都有真的、傳說、魔法、我的四面。五本手札收你看見的鳥、羽毛、葉子、茶和天氣，窗外的也算。貼紙簿、遊戲收藏和節日紀念屋也在這裡。",
        "academy" to "一所完整的高中：選課、課綱、作業、考試、社團、成績單和年鑑。缺課可以補，考差可以重考，狀態不好就請假。",
        "atelier" to "把接案當成一間小工作室：今天做哪三件、發售排程、出價、試算、分帳和每週檢討。",
        "school" to "霖蘅的學堂等著修。你做的每件生活小事都會變成材料，一間一間放上去，沒有期限。",
        "expedition" to "派 OC 或夥伴出門旅行，回來會帶明信片和碎片。",
        "mailbox" to "島上居民和同學的信，還有寫給未來自己的膠囊。霖蘅的信都在茶話的「我們的書」裡。",
        "bounty" to "一張委託從詢價到收款，拖著卡片往下一欄走。第一次接案會有人一步一步帶路。",
        "clients" to "誰找你畫過什麼、喜歡什麼、怎麼付款，下次不用翻對話。",
        "income" to "每個月收了多少、哪一種案子最划算、實際時薪大概是多少。",
        "desk" to "定價、開不了口的句子、貼文和作品集頁。",
        "batch" to "開一批角色設計，編號、價格、狀態排成一張販售圖。",
        "witch" to "配方、引導、影子書、素材櫃和巫曆。危險的東西會先提醒毛孩。",
        "insight" to "把你記過的事放在一起看。只在手機裡算，只說看得到的，沒有分數。",
        "fortune" to "每日御神籤和自訂轉盤。選不出來的時候交給轉盤。",
        "slipList" to "籤詩都能自己編輯。",
        "chronicle" to "吟遊詩人只寫高光：這一週、這個月、這一年你做到的事。",
        "stamps" to "累計登入就會前進，不需要連續。斷掉也不會歸零。",
        "titles" to "前綴、後綴和副職業組成你的稱號。",
        "inbox" to "想到什麼就丟進來：說一句、打一行、放截圖都可以。分類是之後的事。",
        "food" to "抽三個，選一個。照花費、力氣和冰箱裡的東西挑，你不吃的不會出現。",
        "outing" to "去哪裡、穿什麼、包包帶什麼、電量夠不夠，一頁看完。還有不用錢又能坐著的地方。",
        "lists" to "買菜、打包、搬家：勾完一鍵清空，下次再用。換床單這種固定的事，到了才會出現在「今天」。",
        "goals" to "最多三個。每個只問三件事：一年後的樣子、哪一罐在存、現在能做的一小步。",
        "papers" to "證件、合約、保固拍一張放這裡，跟安全屋同一把鎖。到期前三十天會說一聲。",
        "kit" to "參考板、取色、構圖格線、尺寸換算、浮水印，還有配色抽籤、四格、小說和年度畫冊。",
        "body" to "不想進浴室、沒有熱水、房間很熱的時候來這裡。每一件都有最懶的做法。",
        "closet" to "拍幾件現有的衣服，之後照今天的氣質和溫度幫你挑一套。鏡子小卡寫不出來就跳過。",
        "house" to "五分鐘角落、要修的地方、新家要多少錢，還有留給她們的盒子。",
        "people" to "出門前估電量、慢慢回訊息、需要消失的時候有現成的句子。",
        "evidence" to "成真的事、寫進現實的每一天、順手做過的小事，都在同一本。懷疑的時候翻開來看。",
        "sats" to "呼吸、場景、一句話、關燈，一鍵跑完。白天那一格會自己排在最前面，睡眠小燈會在你睡覺的時候長蘑菇。",
        "dreamhome" to "理想的家一個角落一個角落拼出來，睡前可以直接走進去。",
        "weather" to "現在這裡的天氣、每小時和未來十天。首頁的窗外、花園和霖蘅的一天都會跟著它。",
        "dice" to "真的會滾的骰子、角色卡、戰役、地圖和先攻表。一個人可以問神諭，也可以讓霖蘅說故事。",
        "notes" to "一根手指寫，兩根手指移動和放大。畫完圖形停一下會自己變整齊，也能邊錄音邊寫、在 PDF 上寫。",
        "books" to "匯入 EPUB、PDF 或 TXT，封面和書名自己放好。長按可以查字、畫線、抄一句。",
        "vocab" to "「今天」有三站：複習、輸入、輸出，大約十分鐘。沒走完不會變成明天的。",
        "escape" to "永遠 23°C、乾淨又安靜的小房間。待 3 分鐘就好。",
    )
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("lifa_appintro", Context.MODE_PRIVATE)
    /** 這一版真的改過的頁面才亮小點，看過就熄 */
    val NEWS = setOf("academy", "today", "calendar", "tea", "mailbox", "almanac", "skills", "bounty", "atelier", "garden"); const val VER = "@217"
    fun seen(ctx: Context, id: String) = prefs(ctx).getBoolean(id, false)
    val tick = androidx.compose.runtime.mutableIntStateOf(0)
    fun markSeen(ctx: Context, id: String) { if (!seen(ctx, id)) { prefs(ctx).edit().putBoolean(id, true).apply(); tick.intValue++ } }
    /** 不想看到小點：全部當作看過 */
    fun allSeen(ctx: Context) { prefs(ctx).edit().apply { text.keys.forEach { putBoolean(it, true) }; NEWS.forEach { putBoolean(it + VER, true) } }.apply(); tick.intValue++ }
    fun reset(ctx: Context) { prefs(ctx).edit().clear().apply(); tick.intValue++ }
}

/** 燈泡：這一頁還沒看過說明的話，右上角有一顆小點。 */
@Composable
fun BulbButton(appId: String, onClick: () -> Unit) {
    val ctx = LocalContext.current; val p = LifaTheme.colors; val n = AppIntro.tick.intValue
    val fresh = remember(appId, n) { appId in AppIntro.NEWS && !AppIntro.seen(ctx, appId + AppIntro.VER) }
    Box {
        app.everley.lifaos.ui.components.IconCircleButton("bulb", if (fresh) "這一頁有新東西" else "這一頁能做什麼", { AppIntro.markSeen(ctx, appId); AppIntro.markSeen(ctx, appId + AppIntro.VER); onClick() })
        if (fresh) Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(11.dp).clip(androidx.compose.foundation.shape.CircleShape).background(p.orange))
    }
}
