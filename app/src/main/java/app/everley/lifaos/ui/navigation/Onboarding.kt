// File: app/src/main/java/app/everley/lifaos/ui/navigation/Onboarding.kt
package app.everley.lifaos.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme

private data class GuidePage(val icon: String, val title: String, val body: String)

private val PAGES = listOf(
    GuidePage("home", "歡迎回到 Lifa 島", "這座島只為你存在。這裡沒有扣分、沒有斷簽、沒有過期，做到的每一件小事都會被好好蓋章。"),
    GuidePage("flag", "八個區域", "冒險、市集、工坊、成長、顯化、生活、信箱回憶、安心。底部膠囊列放了最常用的四區，其他從島嶼首頁進。每一區都會記得你上次停在哪裡。"),
    GuidePage("tree", "一切都是連動的", "任務的標籤會讓相關技能成長；技能升級解鎖被動，影響扭蛋、合成、遠征和 Boss。塔羅與道具會決定今天的共鳴，讓某類任務加成。"),
    GuidePage("lock", "花錢的保護", "每週真實獎勵額度 NT$500。快到上限時，想要的東西會先放進冷靜箱，下週一再亮起來。放下也會得到一點鈴錢。"),
    GuidePage("umbrella", "累的時候", "首頁切到低電量模式，只留下最小的任務；不想做的放進「改天再試」。右上角的雨傘是避難小島，安全屋可以上 PIN。"),
)

/** 第一次打開（或在設定裡選「重看一次」）時的五頁導覽。 */
@Composable
fun OnboardingHost(vm: LifaViewModel) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    var need by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(0) }
    LaunchedEffect(prefs.onboarded) { need = !vm.prefsStore.current().onboarded; page = 0 }
    if (!need) return
    val p = LifaTheme.colors
    val g = PAGES[page]
    val finish = { need = false; vm.exec { vm.prefsStore.setOnboarded(true) } }
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnClickOutside = false)) {
        Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().clip(LifaShape.card).background(p.paper).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(72.dp).clip(CircleShape).background(p.tint(p.mint, 0.5f)), contentAlignment = Alignment.Center) { LifaIcon(g.icon, null, size = 36.dp, tint = p.inkOf(p.mint)) }
            Spacer(Modifier.height(12.dp))
            Text(g.title, style = MaterialTheme.typography.titleLarge, color = p.ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(g.body, style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PAGES.indices.forEach { i -> Box(Modifier.size(if (i == page) 10.dp else 8.dp).clip(CircleShape).background(if (i == page) p.mint else p.line)) }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth()) {
                if (page < PAGES.lastIndex) NookButton("跳過", finish, Modifier.weight(1f), kind = ButtonKind.GHOST)
                else Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                NookButton(if (page < PAGES.lastIndex) "下一步" else "開始吧", { if (page < PAGES.lastIndex) page++ else finish() }, Modifier.weight(1f), kind = ButtonKind.PRIMARY, icon = if (page < PAGES.lastIndex) "chev" else "check")
            }
        }
    }
}
