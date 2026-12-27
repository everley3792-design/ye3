// File: app/src/main/java/app/everley/lifaos/worker/NightBox.kt
package app.everley.lifaos.worker

import android.content.Context
import androidx.core.app.NotificationCompat
import app.everley.lifaos.LifaApp
import app.everley.lifaos.R
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

/** 安靜時段：不急的通知先收著，時間到了合成一則。藥、回診、計時器和有寫時間的行程照時間響，不受影響。 */
object NightBox {
    private const val ID = 5900
    private fun box(c: Context) = c.getSharedPreferences("lifa_night", Context.MODE_PRIVATE)
    /** @return 現在是安靜時段，已經收起來了 */
    fun hold(c: Context, title: String, text: String): Boolean {
        val p = runCatching { kotlinx.coroutines.runBlocking { LifaApp.container(c).prefs.current() } }.getOrNull() ?: return false
        if (!HerAlarm.quiet(p.dndStartMin, p.dndEndMin)) return false
        val now = LocalDateTime.now(); var end = now.toLocalDate().atStartOfDay().plusMinutes(p.dndEndMin.toLong() + 1); if (!end.isAfter(now)) end = end.plusDays(1)
        val old = box(c).getString("l", "").orEmpty().lines().filter { it.isNotBlank() }; box(c).edit().putString("l", (old + "$title：$text".replace('\n', ' ')).takeLast(12).joinToString("\n")).apply()
        // 借用提醒的鬧鐘：到時間會來敲一次門
        c.getSharedPreferences("lifa_remind", Context.MODE_PRIVATE).edit().putLong("night", end.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()).apply()
        LifaApp.container(c).appScope.launch { runCatching { Reminders.reschedule(c) } }
        return true
    }

    /** 安靜時段過了：收著的合成一則 */
    suspend fun open(c: Context) {
        val p = LifaApp.container(c).prefs.current(); if (HerAlarm.quiet(p.dndStartMin, p.dndEndMin)) return
        val l = box(c).getString("l", "").orEmpty().lines().filter { it.isNotBlank() }; c.getSharedPreferences("lifa_remind", Context.MODE_PRIVATE).edit().remove("night").apply(); if (l.isEmpty()) return
        box(c).edit().remove("l").apply()
        val b = NotificationCompat.Builder(c, LifaNotifications.CH_CARE).setSmallIcon(R.drawable.ic_stat_lifa).setAutoCancel(true).setContentTitle(app.everley.lifaos.ui.i18n.Lang.t("休息的時候收到 ${l.size} 件")).setContentText(app.everley.lifaos.ui.i18n.Lang.t(l.last())).setStyle(NotificationCompat.InboxStyle().also { s -> l.takeLast(6).forEach { x -> s.addLine(x) } }).setContentIntent(LifaNotifications.openApp(c, LifaNotifications.ACTION_AFFIRMATION, route = "today", requestCode = ID))
        LifaNotifications.notify(c, ID, b, urgent = true)
    }
}
