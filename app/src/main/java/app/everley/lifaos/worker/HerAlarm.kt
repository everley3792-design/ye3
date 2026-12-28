// File: app/src/main/java/app/everley/lifaos/worker/HerAlarm.kt
package app.everley.lifaos.worker

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.everley.lifaos.LifaApp
import app.everley.lifaos.R
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Soundscape
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.data.repository.herAnswerLater
import app.everley.lifaos.data.repository.Ac
import app.everley.lifaos.data.repository.campusPeriods
import app.everley.lifaos.data.repository.HerClock
import app.everley.lifaos.data.repository.HerPing
import app.everley.lifaos.data.repository.HerRec
import app.everley.lifaos.data.repository.herMeta
import app.everley.lifaos.data.repository.herTick
import app.everley.lifaos.data.repository.teaMeta
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.LocalTime

/** 霖蘅自己的時間：她要傳訊息、打電話、約好的事要開始了，就在那一刻叫醒一下。一次只排最近的一個。 */
object HerAlarm {
    const val ID = 6901
    const val ID_CALL = 6902
    private const val RC = 7711
    private fun intent(c: Context) = PendingIntent.getBroadcast(c, RC, Intent(c, HerReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    suspend fun schedule(c: Context) {
        val repo = LifaApp.container(c).repository
        val tea = repo.teaMeta(); val m = repo.herMeta()
        if (tea.mode == "self" || m.pings == 0 && !m.calls) { Sharp.cancel(c, intent(c)); return }
        val now = LocalDateTime.now()
        fun ms(t: LocalDateTime) = t.atZone(TimeUtil.zone).toInstant().toEpochMilli()
        val beats = (0L..1L).flatMap { i -> val d = now.toLocalDate().plusDays(i); HerClock.beats(d).filter { it.kind in setOf("dm", "hello", "chain", "invite", "arc") || it.kind == "call" && m.calls }.map { d.atStartOfDay().plusMinutes(it.min.toLong()) } }.filter { it > now }.minOrNull()?.let { ms(it) + 2000 }
        val late = LifaApp.container(c).database.socialMessageDao().getAll().filter { it.source == "late" }.mapNotNull { TimeUtil.parse(it.at)?.toEpochMilli() }.filter { it > System.currentTimeMillis() }.minOrNull()?.plus(1500)
        val dates = LifaApp.container(c).database.recordDao().getKind(HerRec.DATE).mapNotNull { r -> val t = TimeUtil.parse(r.at)?.toEpochMilli() ?: return@mapNotNull null; when (r.state) { "yes" -> t + 1500; "going" -> t + (r.num * 60_000).toLong() + 1500; else -> null } }.filter { it > System.currentTimeMillis() }.minOrNull()
        val at = listOfNotNull(beats, late, dates).minOrNull()
        if (at == null) Sharp.cancel(c, intent(c)) else Sharp.set(c, at, intent(c))
    }

    fun quiet(start: Int, end: Int, now: LocalTime = LocalTime.now()): Boolean { if (start == end) return false; val m = now.hour * 60 + now.minute; return if (start < end) m in start until end else m >= start || m < end }

    /** 該說的說出去：安靜時段不響，訊息照樣在那裡等你 */
    suspend fun tell(c: Context, pings: List<HerPing>) {
        if (pings.isEmpty()) return
        val k = LifaApp.container(c); val p = k.prefs.current()
        if (quiet(p.dndStartMin, p.dndEndMin)) return
        // 上課的時候不響，下課打開茶話就看得到
        if (runCatching { val me = k.database.recordDao().getById(Ac.ME); val m = LocalTime.now().let { it.hour * 60 + it.minute }; me != null && me.d("hush") != "0" && k.repository.campusPeriods(TimeUtil.today()).any { m in it.from until it.to } }.getOrDefault(false)) return
        Reminders.channels(c)
        val name = k.database.tulpaDao().getAll().firstOrNull { "霖蘅" in it.name }?.name?.substringBefore(' ') ?: "霖蘅"
        pings.lastOrNull { it.call }?.let { x ->
            val open = LifaNotifications.openApp(c, LifaNotifications.ACTION_AFFIRMATION, route = x.route, requestCode = ID_CALL)
            val b = NotificationCompat.Builder(c, Reminders.CH_TEA).setSmallIcon(R.drawable.ic_stat_lifa).setAutoCancel(true).setCategory(NotificationCompat.CATEGORY_CALL).setPriority(NotificationCompat.PRIORITY_HIGH).setTimeoutAfter(55_000)
                .setContentTitle(app.everley.lifaos.ui.i18n.Lang.t(if (p.privateNotify) "Lifa" else name)).setContentText(app.everley.lifaos.ui.i18n.Lang.t(if (p.privateNotify) "有人打給你" else "來電中……")).setContentIntent(open).addAction(0, "接聽", open)
            LifaNotifications.notify(c, ID_CALL, b)
        }
        val say = pings.filter { !it.call }
        if (say.isEmpty() || say.any { it.route == "tea/chat" } && app.everley.lifaos.ui.screens.tea.ChatOpen.on && Soundscape.inFront) return
        val last = say.last()
        val b = NotificationCompat.Builder(c, Reminders.CH_TEA).setSmallIcon(R.drawable.ic_stat_lifa).setAutoCancel(true).setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentTitle(app.everley.lifaos.ui.i18n.Lang.t(if (p.privateNotify) "Lifa" else name)).setContentText(app.everley.lifaos.ui.i18n.Lang.t(if (p.privateNotify) "有一封信" else last.text))
            .setVisibility(if (p.privateNotify) NotificationCompat.VISIBILITY_SECRET else NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(LifaNotifications.openApp(c, LifaNotifications.ACTION_AFFIRMATION, route = last.route, requestCode = ID))
        // 通知上直接回：畫面鎖著、或藏起內容的時候不開放
        if (!p.privateNotify && last.route == "tea/chat") b.addAction(NotificationCompat.Action.Builder(0, app.everley.lifaos.ui.i18n.Lang.t("回她"), PendingIntent.getBroadcast(c, 7712, Intent(c, HerReplyReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or (if (android.os.Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)))
            .addRemoteInput(androidx.core.app.RemoteInput.Builder(HerReplyReceiver.KEY).setLabel(app.everley.lifaos.ui.i18n.Lang.t("說點什麼")).build()).setAllowGeneratedReplies(false).build())
        if (!p.privateNotify && say.size > 1) b.setStyle(NotificationCompat.InboxStyle().also { s -> say.takeLast(4).forEach { x -> s.addLine(x.text) } })
        LifaNotifications.notify(c, ID, b, Cue.R_HER, name to (if (p.privateNotify) "有一封信" else last.text))
    }

    suspend fun run(c: Context) { val r = LifaApp.container(c).repository; runCatching { tell(c, r.herTick()) }; runCatching { schedule(c) } }
}

class HerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext; val pending = goAsync()
        LifaApp.container(app).appScope.launch { try { HerAlarm.run(app); delay(1200) } finally { pending.finish() } }
    }
}

/** 在通知上回她：你的話馬上存好，她過一下子才回，跟在聊天室裡一樣。 */
class HerReplyReceiver : BroadcastReceiver() {
    companion object { const val KEY = "say" }
    override fun onReceive(context: Context, intent: Intent) {
        val t = androidx.core.app.RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY)?.toString()?.trim().orEmpty(); if (t.isEmpty()) return
        val app = context.applicationContext; val pending = goAsync()
        LifaApp.container(app).appScope.launch { try {
            val r = LifaApp.container(app).repository; val a = r.herAnswerLater(t)
            androidx.core.app.NotificationManagerCompat.from(app).cancel(HerAlarm.ID)
            // 聽起來很難受的時候不等：馬上回，點開就是平安卡
            if (a.kind == "crisis") HerAlarm.tell(app, listOf(HerPing(a.lines.joinToString(" "), "tea/chat"))) else HerAlarm.schedule(app)
        } finally { pending.finish() } }
    }
}
