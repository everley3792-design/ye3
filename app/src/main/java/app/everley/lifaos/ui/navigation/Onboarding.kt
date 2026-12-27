// File: app/src/main/java/app/everley/lifaos/ui/navigation/Onboarding.kt
package app.everley.lifaos.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.LifaMessenger
import kotlinx.coroutines.delay
import java.time.LocalTime

/**
 * 開機招呼（與網頁版相同）：第一次打開由 Lifa 用對話框講四句教學；之後每次打開依時段打個招呼。
 * 在設定裡按「重看一次新手導覽」會再講一次教學。
 */
@Composable
fun OnboardingHost(vm: LifaViewModel) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    var greeted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(prefs.onboarded) {
        delay(600)
        val cur = vm.prefsStore.current()
        val name = vm.face.value.nickname.ifBlank { "你" }
        val h = LocalTime.now().hour
        val hi = when { h < 5 -> "夜深了，$name。"; h < 11 -> "早安，$name！"; h < 18 -> "$name，回來啦！"; else -> "晚安，$name。" }
        if (!cur.onboarded) {
            greeted = true
            LifaMessenger.say(
                "${hi}歡迎來到你的島嶼手機。",
                "點一下區域圖示就能打開；左下角的「返回」可以回到上一層，手機本來的返回手勢也可以。",
                "下面的「工具輪」收著最常用的捷徑：5 分鐘起步鐘、先丟一件、逃離現實……右上角的燈泡會說那一頁能做什麼。",
                "今天不用做很多。做到哪裡，都算數。",
            )
            vm.prefsStore.setOnboarded(true)
        } else if (!greeted) {
            greeted = true
            LifaMessenger.say(hi + when { h < 11 -> "今天也已經被好好接住了。"; h < 18 -> "先喝一口水吧。"; else -> "今天辛苦了，做到哪裡都算數。" })
        }
    }
}
