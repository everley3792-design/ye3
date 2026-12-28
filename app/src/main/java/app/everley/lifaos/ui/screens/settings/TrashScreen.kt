// File: app/src/main/java/app/everley/lifaos/ui/screens/settings/TrashScreen.kt
package app.everley.lifaos.ui.screens.settings

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.*
import app.everley.lifaos.net.*
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Lang
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.growth.SayButton
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import androidx.compose.foundation.layout.fillMaxSize

/** 哪一張表的一筆，叫什麼、用什麼圖示。鎖著的地方來的，名字先不寫出來。 */
private class Kind9(val name: String, val icon: String, val lock: Boolean = false)
private val TABLES = mapOf(
    "calendar_events" to Kind9("日曆", "calendar"), "quests" to Kind9("任務", "flag"), "bounties" to Kind9("委託", "brush"), "books" to Kind9("書", "book"), "vocab_cards" to Kind9("單字卡", "cards"), "transactions" to Kind9("一筆帳", "wallet"), "accounts" to Kind9("帳戶", "wallet"),
    "ocs" to Kind9("角色", "bulb"), "species" to Kind9("物種", "leaf"), "oc_ideas" to Kind9("靈感", "bulb"), "pets" to Kind9("毛孩", "paw"), "affirmations" to Kind9("肯定語", "bubble"), "crystals" to Kind9("水晶", "gem"), "mail_letters" to Kind9("一封信", "mail"), "garden_plots" to Kind9("花園", "flower"),
    "journal" to Kind9("安全屋", "umbrella", true), "tarot_readings" to Kind9("塔羅", "cards", true), "social_posts" to Kind9("茶話", "teacup", true), "social_comments" to Kind9("茶話", "teacup", true), "social_messages" to Kind9("茶話", "teacup", true), "duo_journal" to Kind9("雙人日記", "heart", true),
    "life_skills" to Kind9("技能", "tree"), "wheels" to Kind9("轉盤", "wheel"), "shop_items" to Kind9("商品", "bag"), "reality_overrides" to Kind9("現實覆寫", "sparkle"),
)
private val KINDS = mapOf(
    Rec.TODO to Kind9("小事", "check"), Rec.LIST to Kind9("清單", "list"), Rec.LISTITEM to Kind9("清單裡的", "list"), Rec.ROUTINE to Kind9("固定的事", "refresh"), Rec.PAPER to Kind9("重要的東西", "passport", true), Rec.STASH to Kind9("收在哪裡", "box"), Rec.GOAL to Kind9("大目標", "target"), Rec.OUTFIT to Kind9("衣櫃", "shirt"),
    Rec.ARTWORK to Kind9("作品", "palette"), Rec.DESIGN to Kind9("售設", "palette"), Rec.FRIEND to Kind9("朋友", "heart"), Rec.QUOTE to Kind9("抄的句子", "quote"), Rec.REMIND to Kind9("提醒", "bell"), Rec.REPAIR to Kind9("要修的", "wrench"), Rec.BILL to Kind9("固定支出", "mail"), Rec.CAPTURE to Kind9("先丟進來", "basket"),
    Rec.ACHE to Kind9("身體", "heart", true), Rec.SAFETY to Kind9("平安卡", "umbrella", true), Rec.DOCSAID to Kind9("醫師說的", "pill", true), "dream" to Kind9("夢", "moon", true), "refboard" to Kind9("參考板", "pin"), "nb_page" to Kind9("筆記", "book"), "eyepic" to Kind9("眼睛圖書館", "eye"), "client" to Kind9("客戶", "person"),
)
private fun kindOf(i: app.everley.lifaos.data.local.Trash.Item): Kind9 = KINDS[i.kind] ?: TABLES[i.table] ?: Kind9("一筆紀錄", "folder")

/** 最近刪除：留三十天，點一下放回原本的地方。 */
@Composable
internal fun TrashScreen(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val tick = app.everley.lifaos.data.local.Trash.tick.intValue; var ask by remember { mutableStateOf(false) }; var ready by remember { mutableStateOf(false) }
    val l by produceState(emptyList<app.everley.lifaos.data.local.Trash.Item>(), tick) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { app.everley.lifaos.data.local.Trash.all() }; ready = true }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("最近刪除", "trash", onBack = onBack) { if (l.isNotEmpty()) NookButton("全部清空", { ask = true }, kind = ButtonKind.GHOST, small = true) }
        ScreenList {
            if (ready && l.isEmpty()) item(key = "no") { EmptyState("這裡是空的。之後刪掉的東西會在這裡留三十天。", icon = "leaf") }
            l.groupBy { java.time.Instant.ofEpochMilli(it.at).atZone(TimeUtil.zone).toLocalDate() }.forEach { (d, x) ->
                item(key = "h$d") { SectionHeader(TimeUtil.friendly(d.atStartOfDay(TimeUtil.zone).toOffsetDateTime().toString()).substringBefore(' ')) }
                x.forEach { i -> item(key = i.id) { val k = kindOf(i); val left = app.everley.lifaos.data.local.Trash.DAYS - TimeUtil.daysBetween(d, TimeUtil.today()).toInt()
                    ListRow(if (k.lock || i.name.isBlank()) k.name + "的一筆" else i.name, subtitle = listOf(if (k.lock || i.name.isBlank()) "" else k.name, if (i.sql.size > 1) "一起刪的 ${i.sql.size} 筆" else "", "再留 $left 天").filter { it.isNotBlank() }.joinToString("・"), icon = k.icon, trailing = { NookButton("放回去", { vm.unbin(i) }, kind = ButtonKind.LEAF, small = true) }) } }
            }
            if (l.isNotEmpty()) item(key = "n") { Hint("放回去之後，會在原本的那一頁。這裡的東西只在這支手機，不會進備份。", Modifier.padding(horizontal = 8.dp)) }
        }
    }
    if (ask) ConfirmDialog("把這裡清空？", "清掉的 ${l.size} 筆就真的不能放回去了。", "清空", { ask = false }) { app.everley.lifaos.data.local.Trash.empty(); SoundFx.play(Cue.BROOM); ask = false }
}
