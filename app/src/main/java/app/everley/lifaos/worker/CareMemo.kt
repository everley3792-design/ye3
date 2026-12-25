// File: app/src/main/java/app/everley/lifaos/worker/CareMemo.kt
package app.everley.lifaos.worker

import android.content.Context
import app.everley.lifaos.data.preferences.UserPrefs
import java.time.LocalTime

/**
 * 背景工作的小記事本：哪些照護今天提醒過、備份提醒延到什麼時候。
 * 只存在本機 SharedPreferences，避免同一件事一天跳好幾次通知。
 */
object CareMemo {
    private const val PREFS = "lifa_care_memo"

    private fun sp(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun alreadyNotified(context: Context, day: String, id: String): Boolean =
        sp(context).getStringSet("care_$day", emptySet())?.contains(id) == true

    fun markNotified(context: Context, day: String, id: String) {
        val p = sp(context)
        val set = (p.getStringSet("care_$day", emptySet()) ?: emptySet()).toMutableSet().apply { add(id) }
        val editor = p.edit()
        val old = java.time.LocalDate.now().minusDays(1).toString()
        p.all.keys.filter { it.startsWith("care_") && it.removePrefix("care_") < old }.forEach { editor.remove(it) }
        editor.putStringSet("care_$day", set).apply()
    }

    fun snoozeBackup(context: Context, days: Int) {
        sp(context).edit().putLong("backup_snooze_until", System.currentTimeMillis() + days * 86_400_000L).apply()
    }

    fun backupDue(context: Context, lastBackupIso: String): Boolean {
        val p = sp(context)
        val now = System.currentTimeMillis()
        if (now < p.getLong("backup_snooze_until", 0L)) return false
        if (now - p.getLong("backup_last_reminded", 0L) < 3 * 86_400_000L) return false
        val last = runCatching { java.time.OffsetDateTime.parse(lastBackupIso).toInstant().toEpochMilli() }.getOrNull() ?: 0L
        return now - last >= 7 * 86_400_000L
    }

    fun markBackupReminded(context: Context) {
        sp(context).edit().putLong("backup_last_reminded", System.currentTimeMillis()).apply()
    }
}

/** 肯定語的清醒時段與勿擾時段（都支援跨午夜，例如 23:00～07:00）。 */
object AffirmationWindow {
    private fun inRange(minute: Int, start: Int, end: Int): Boolean = when {
        start == end -> false
        start < end -> minute in start until end
        else -> minute >= start || minute < end
    }

    fun allowed(prefs: UserPrefs, now: LocalTime = LocalTime.now()): Boolean {
        val m = now.hour * 60 + now.minute
        val awake = prefs.wakeStartMin == prefs.wakeEndMin || inRange(m, prefs.wakeStartMin, prefs.wakeEndMin)
        val dnd = inRange(m, prefs.dndStartMin, prefs.dndEndMin)
        return awake && !dnd
    }
}
