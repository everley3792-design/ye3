// File: app/src/main/java/app/everley/lifaos/ui/screens/settings/OnlineCard.kt
package app.everley.lifaos.ui.screens.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import app.everley.lifaos.net.Online
import app.everley.lifaos.net.Wire
import app.everley.lifaos.ui.screens.tea.TeaField

/** 連網：一項一個開關，寫清楚每一項會送出去什麼。 */
@Composable
fun OnlineCard(open: (String) -> Unit) {
    val p = LifaTheme.colors
    val c = LocalContext.current
    LifaCard {
        Hint("沒有網路的時候，Lifa 照樣能用。日記、對話、畫作、帳本，從來不會送出去。")
        Wire.entries.forEach { w -> ToggleRow(w.label, Online.on(c, w), { Online.set(c, w, it) }, subtitle = "${w.note}。${w.sends}", icon = w.icon) }
        var key by remember { mutableStateOf(Online.text(c, "ytkey")) }
        var show by rememberSaveable { mutableStateOf(false) }
        NookButton(if (key.isBlank()) "在 App 裡搜尋 YouTube（選配）" else "YouTube 搜尋已經設定好", { show = !show }, Modifier.fillMaxWidth().padding(top = 6.dp), kind = ButtonKind.GHOST, icon = "search", small = true)
        AnimatedVisibility(show) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Hint("不設定也能放歌：在 YouTube 按「分享 → Lifa」，或把連結貼進來就好。\n想直接在 Lifa 裡搜尋，要一把免費的個人金鑰，每天可以搜 100 次：\n1. 用電腦打開 console.cloud.google.com，建立一個專案\n2. 到「API 和服務」啟用 YouTube Data API v3\n3. 到「憑證」建立 API 金鑰，貼在下面")
                TeaField(key, { key = it.trim() }, "貼上金鑰", Modifier.fillMaxWidth(), background = p.surface2)
                NookButton("存起來", { Online.put(c, "ytkey", key); show = false; LifaMessenger.banner(if (key.isBlank()) "金鑰拿掉了" else "好了，放歌的地方可以直接搜尋", "連網", "check") }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF)
                Hint("金鑰只存在這支手機，備份檔裡不會有。")
            }
        }
    }
}
