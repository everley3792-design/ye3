// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/BunCard.kt
package app.everley.lifaos.ui.screens.daily

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.net.Online
import app.everley.lifaos.net.SkyStore
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme

private class Sign(val zh: String, val icon: String, val now: Boolean, val act: List<String>)
/** 依據：Merck/MSD 獸醫手冊的兔子中暑與急救；消化停滯是急症，不等到隔天 */
private val SIGNS = listOf(
    Sign("喘很快、癱著、流口水", "flame", true, listOf("移到最涼、有風的地方", "耳朵用涼水沾濕，不要用冰水，也不要整隻泡水", "馬上打給獸醫，說可能中暑")),
    Sign("不吃東西、便便明顯減少或停止", "bowl", true, listOf("立即聯絡熟悉兔子的獸醫，不要等到半天或明天", "不要硬灌食物，等獸醫說", "帶一張便便和籠子的照片去")),
    Sign("歪頭、站不穩、後腳沒力", "swirl", true, listOf("周圍墊軟的東西，別讓牠撞到", "立即聯絡熟悉兔子的獸醫")),
    Sign("流鼻水、眼睛有分泌物、一直抓耳朵", "drop", false, listOf("聯絡獸醫評估，若呼吸困難、不吃或狀態惡化須立即就醫", "先不要自己點人用的藥")),
)

/** 兔子：今天熱不熱、哪裡不對勁要怎麼做、健檢。 */
@Composable
internal fun BunCard(vm: LifaViewModel, onVet: () -> Unit) {
    val p = LifaTheme.colors; val c = LocalContext.current; val sky by SkyStore.now.collectAsStateWithLifecycle(); var sick by remember { mutableStateOf(false) }; val hot = sky?.let { maxOf(it.temp, it.today?.hi ?: it.temp) }
    LifaCard(accent = if ((hot ?: 0.0) >= 27) p.coral else p.leaf) {
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("rabbit", null, size = 46.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) {
            Text("兔子的生活環境", style = MaterialTheme.typography.titleLarge, color = p.ink)
            Text(when { hot == null -> "沒有天氣資料。實際室溫可能不同，請留意陰涼處、飲水和通風。"; hot >= 27 -> "戶外預報最高 ${hot.toInt()}°C。請實際確認兔子的室內環境，提供陰涼處、涼墊和足夠清水；風扇不能取代降溫。"; else -> "戶外預報最高 ${hot.toInt()}°C，不等於房間溫度。仍要確認牠們的飲水和通風。" }, style = MaterialTheme.typography.bodyMedium, color = p.ink2) } }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("牠怪怪的", { sick = true }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "heart"); NookButton("健檢與結紮", onVet, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "syringe") }
        Hint("若母兔尚未絕育，可請熟悉兔子的獸醫依年齡和健康狀況評估。可以另存一筆醫療預備金。", Modifier.padding(top = 10.dp))
    }
    if (sick) TeaSheet({ sick = false }) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("哪裡不對勁？", style = MaterialTheme.typography.headlineSmall, color = p.ink)
            SIGNS.forEach { s -> LifaCard(Modifier.padding(top = 10.dp), accent = if (s.now) p.coral else p.star) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(s.icon, null, size = 28.dp); Text(s.zh, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 10.dp)) }; s.act.forEach { Text("・$it", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 5.dp)) } } }
            NookButton("找附近看兔子的獸醫", { Online.open(c, "https://www.google.com/maps/search/" + android.net.Uri.encode("兔子 特寵 動物醫院")) }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "pin", big = true)
            Hint("不是每一家都看兔子，出發前先打電話問。", Modifier.padding(top = 8.dp))
            NookButton("兔子照護與急症參考", { Online.open(c, "https://rabbitwelfare.co.uk/welfare-need/recognising-emergencies/") }, Modifier.fillMaxWidth().padding(top = 6.dp), kind = ButtonKind.GHOST, icon = "book")
        }
    }
}
