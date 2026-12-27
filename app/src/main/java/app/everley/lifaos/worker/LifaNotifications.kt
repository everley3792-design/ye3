// File: app/src/main/java/app/everley/lifaos/worker/LifaNotifications.kt
package app.everley.lifaos.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.everley.lifaos.R
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.audio.Soundscape
import app.everley.lifaos.data.local.entity.AffirmationEntity
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.ui.components.LifaMessenger

/**
 * 通知頻道與所有通知的建立。
 * 打開 App 一律用「隱式 Intent + setPackage」指向 AndroidManifest 裡宣告的自訂 action，
 * 不直接引用 Activity 類別，讓 worker 套件和畫面層彼此獨立。
 */
object LifaNotifications {
    const val CH_AFFIRMATION = "lifa_affirmation2"
    const val CH_TIMER = "lifa_timer"
    const val CH_TIMER_DONE = "lifa_timer_done2"
    const val CH_CARE = "lifa_care2"
    const val CH_BACKUP = "lifa_backup"

    const val ID_TIMER = 1001
    const val ID_TIMER_DONE = 1002
    const val ID_BACKUP = 4001
    private const val ID_AFFIRMATION_BASE = 2000
    private const val ID_CARE_BASE = 3000
    private const val ID_EXPEDITION_BASE = 5000

    /** 給 MainActivity 讀的 Intent extra：要打開哪一個畫面或動作 */
    const val EXTRA_ROUTE = "app.everley.lifaos.extra.ROUTE"
    const val ACTION_OPEN = "android.intent.action.MAIN"
    const val ACTION_STARTER = "app.everley.lifaos.action.STARTER"
    const val ACTION_LOW_ENERGY = "app.everley.lifaos.action.LOW_ENERGY"
    const val ACTION_AFFIRMATION = "app.everley.lifaos.action.AFFIRMATION"
    const val ACTION_QUICK_LEDGER = "app.everley.lifaos.action.QUICK_LEDGER"
    const val ACTION_ESCAPE = "app.everley.lifaos.action.ESCAPE"
    const val ACTION_TAROT = "app.everley.lifaos.action.TAROT"

    /** 每一種提醒的鈴聲和震動；不看手機也分得出來是哪一種。 */
    private class Tone(val ring: Cue, val file: String, val buzz: LongArray?)
    private val tones = listOf(
        Tone(Cue.R_PILL, "n_pill", longArrayOf(0, 90, 130, 90)),
        Tone(Cue.R_EVENT, "n_event", longArrayOf(0, 110)),
        Tone(Cue.R_TIMER, "n_timer", longArrayOf(0, 60, 90, 60, 90, 130)),
        Tone(Cue.R_HER, "n_her", longArrayOf(0, 40, 90, 40)),
        Tone(Cue.R_SOFT, "n_soft", null),
    ).associateBy { it.ring }

    // 用名字找檔案，不用編號：編號每一版都可能變，頻道的鈴聲設定好就不會再改
    private fun sound(c: Context, t: Tone): Uri = Uri.parse("android.resource://${c.packageName}/raw/${t.file}")

    /**
     * 頻道的聲音一旦建立就改不了，所以有鈴聲的都換成新的一組；
     * 舊的那組如果被你關掉或調成靜音，新的也照著關。
     */
    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        fun ringing(id: String, name: String, desc: String, ring: Cue, old: String, oldDefault: Int = NotificationManager.IMPORTANCE_DEFAULT) {
            val was = nm.getNotificationChannel(old)
            val level = if (was != null && was.importance < oldDefault) was.importance else NotificationManager.IMPORTANCE_DEFAULT
            val t = tones.getValue(ring)
            nm.createNotificationChannel(NotificationChannel(id, name, level).apply {
                description = desc
                setSound(sound(context, t), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                t.buzz?.let { enableVibration(true); vibrationPattern = it }
            })
            if (was != null) nm.deleteNotificationChannel(old)
        }
        ringing(Reminders.CH, "吃藥與回診", "你自己設定的提醒", Cue.R_PILL, "lifa_remind")
        ringing(CH_CARE, "行程與毛孩", "日曆、毛孩的照顧、遠征回來", Cue.R_EVENT, "lifa_care")
        ringing(CH_TIMER_DONE, context.getString(R.string.channel_timer_done), context.getString(R.string.channel_timer_done_desc), Cue.R_TIMER, "lifa_timer_done")
        ringing(Reminders.CH_TEA, "霖蘅來訊", "她傳來的訊息和電話；安靜時段不會響", Cue.R_HER, "lifa_tea", NotificationManager.IMPORTANCE_LOW)
        ringing(CH_AFFIRMATION, context.getString(R.string.channel_affirmation), context.getString(R.string.channel_affirmation_desc), Cue.R_SOFT, "lifa_affirmation")
        nm.createNotificationChannels(listOf(
            NotificationChannel(CH_TIMER, context.getString(R.string.channel_timer), NotificationManager.IMPORTANCE_LOW).apply {
                description = context.getString(R.string.channel_timer_desc)
                setShowBadge(false)
            },
            NotificationChannel(CH_BACKUP, context.getString(R.string.channel_backup), NotificationManager.IMPORTANCE_LOW).apply {
                description = context.getString(R.string.channel_backup_desc)
            },
        ))
    }

    /** Android 13 以上需要使用者同意通知權限；沒同意就安靜地什麼都不發。 */
    fun canPost(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return true
    }

    private fun flags(): Int = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    /** 打開 App；action 為 null 時就是一般啟動。 */
    fun openApp(context: Context, action: String? = null, route: String = "", requestCode: Int = 0): PendingIntent {
        val intent = if (action == null) {
            context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent(ACTION_OPEN).setPackage(context.packageName)
        } else {
            Intent(action).setPackage(context.packageName).addCategory(Intent.CATEGORY_DEFAULT)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (route.isNotEmpty()) intent.putExtra(EXTRA_ROUTE, route)
        return PendingIntent.getActivity(context, requestCode, intent, flags())
    }

    /** 通知按鈕：交給 NotificationActionReceiver 處理，不必打開 App。 */
    fun actionIntent(context: Context, action: String, requestCode: Int, extras: Map<String, String> = emptyMap(), notifId: Int = 0): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).setAction(action)
        extras.forEach { (k, v) -> intent.putExtra(k, v) }
        intent.putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, notifId)
        return PendingIntent.getBroadcast(context, requestCode, intent, flags())
    }

    /** 開了「通知不顯示內容」就只說有新消息，按了進來才看得到。 */
    fun quiet(context: Context, b: NotificationCompat.Builder): NotificationCompat.Builder {
        val on = runCatching { kotlinx.coroutines.runBlocking { app.everley.lifaos.LifaApp.container(context).prefs.current().quietNotify } }.getOrDefault(false)
        if (!on) return b
        return b.setContentTitle(app.everley.lifaos.ui.i18n.Lang.t("Lifa")).setContentText(app.everley.lifaos.ui.i18n.Lang.t("有新消息")).setStyle(null).clearActions().setVisibility(NotificationCompat.VISIBILITY_SECRET)
    }

    /**
     * 發通知。App 開在前面的時候由 App 自己響（跟著「提醒」那條音量），通知就不重複叫；
     * App 靜音或媒體音量是零，就還是交給手機的鈴聲，提醒不會漏掉。
     */
    internal fun notify(context: Context, id: Int, builder: NotificationCompat.Builder, ring: Cue? = null, say: Pair<String, String>? = null, urgent: Boolean = ring == Cue.R_PILL || ring == Cue.R_TIMER || id == ID_TIMER) {
        val here = ring != null && Soundscape.inFront
        val mine = here && SoundFx.canRing()
        if (mine) SoundFx.play(ring!!)
        if (here && say != null) LifaMessenger.banner(say.second, say.first, "bell")
        if (!canPost(context)) return
        if (!urgent) { val e = builder.build().extras; if (NightBox.hold(context, e.getCharSequence("android.title")?.toString().orEmpty(), e.getCharSequence("android.text")?.toString().orEmpty())) return }
        quiet(context, builder)
        if (ring != null) {
            if (mine) builder.setSilent(true)
            else if (Build.VERSION.SDK_INT < 26) tones[ring]?.let { builder.setSound(sound(context, it)); it.buzz?.let { z -> builder.setVibrate(z) } }
        }
        try {
            val n = builder.build()
            NotificationManagerCompat.from(context).notify(id, n)
            if (id != ID_TIMER) app.everley.lifaos.util.NoticeLog.add(context, n.extras.getCharSequence("android.title")?.toString().orEmpty(), n.extras.getCharSequence("android.text")?.toString().orEmpty())
        } catch (_: SecurityException) {
            // 權限在背景被撤銷時，不讓任何流程因此中斷
        }
    }

    fun cancel(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)

    // ───────────────────────────── 肯定語 ─────────────────────────────

    fun postAffirmation(context: Context, aff: AffirmationEntity) {
        val id = ID_AFFIRMATION_BASE + (aff.id.hashCode() and 0x3FF)
        val receive = actionIntent(
            context, NotificationActionReceiver.ACTION_AFF_RECEIVE, id,
            mapOf(NotificationActionReceiver.EXTRA_ID to aff.id), id
        )
        val b = NotificationCompat.Builder(context, CH_AFFIRMATION)
            .setSmallIcon(R.drawable.ic_stat_lifa)
            .setContentTitle(app.everley.lifaos.ui.i18n.Lang.t("宇宙暗示"))
            .setContentText(app.everley.lifaos.ui.i18n.Lang.t(aff.text))
            .setStyle(NotificationCompat.BigTextStyle().bigText(aff.text))
            .setContentIntent(openApp(context, ACTION_AFFIRMATION, requestCode = id))
            .addAction(0, "已接收暗示 +20 鈴錢", receive)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        notify(context, id, b, Cue.R_SOFT)
    }

    // ───────────────────────────── 毛孩照護與行程 ─────────────────────────────

    fun postCare(context: Context, ev: CalendarEventEntity) {
        val id = ID_CARE_BASE + (ev.id.hashCode() and 0x3FF)
        val done = actionIntent(
            context, NotificationActionReceiver.ACTION_CARE_DONE, id,
            mapOf(NotificationActionReceiver.EXTRA_ID to ev.id), id
        )
        val text = buildString {
            append(if (ev.time.isNotBlank()) "${ev.time} · " else "今天 · ")
            append(ev.title)
        }
        val b = NotificationCompat.Builder(context, CH_CARE)
            .setSmallIcon(R.drawable.ic_stat_lifa)
            .setContentTitle(app.everley.lifaos.ui.i18n.Lang.t(if (ev.kind == "pet") "毛孩照護提醒" else "今天的行程"))
            .setContentText(app.everley.lifaos.ui.i18n.Lang.t(text))
            .setStyle(NotificationCompat.BigTextStyle().bigText(if (ev.note.isNotBlank()) "$text\n${ev.note}" else text))
            .setContentIntent(openApp(context, route = "calendar", requestCode = id))
            .addAction(0, "做完了", done)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
        notify(context, id, b, Cue.R_EVENT, (if (ev.kind == "pet") "毛孩照護提醒" else "今天的行程") to text, urgent = ev.time.isNotBlank())
    }

    // ───────────────────────────── 遠征歸來 ─────────────────────────────

    fun postExpeditionReturn(context: Context, runId: String, unitName: String) {
        val id = ID_EXPEDITION_BASE + (runId.hashCode() and 0x3FF)
        val b = NotificationCompat.Builder(context, CH_CARE)
            .setSmallIcon(R.drawable.ic_stat_lifa)
            .setContentTitle(app.everley.lifaos.ui.i18n.Lang.t("遠征隊回來了"))
            .setContentText(app.everley.lifaos.ui.i18n.Lang.t("$unitName 揉著眼睛回來了，帶了伴手禮。"))
            .setContentIntent(openApp(context, route = "expedition", requestCode = id))
            .setAutoCancel(true)
        notify(context, id, b, Cue.R_EVENT)
    }

    // ───────────────────────────── 備份 ─────────────────────────────

    fun postBackupReminder(context: Context) {
        val later = actionIntent(context, NotificationActionReceiver.ACTION_BACKUP_LATER, ID_BACKUP, notifId = ID_BACKUP)
        val b = NotificationCompat.Builder(context, CH_BACKUP)
            .setSmallIcon(R.drawable.ic_stat_lifa)
            .setContentTitle(app.everley.lifaos.ui.i18n.Lang.t("該幫小島拍一張快照了"))
            .setContentText(app.everley.lifaos.ui.i18n.Lang.t("匯出一份備份檔，資料就多一層保護。點這裡打開設定。"))
            .setContentIntent(openApp(context, route = "settings/backup", requestCode = ID_BACKUP))
            .addAction(0, "過幾天再說", later)
            .setAutoCancel(true)
        notify(context, ID_BACKUP, b)
    }

    // ───────────────────────────── 計時器 ─────────────────────────────

    /** 常駐控制通知：倒數用系統計時器顯示，不需要每秒重畫。 */
    fun timerOngoing(context: Context, snap: TimerSnapshot): NotificationCompat.Builder {
        val running = snap.running
        val left = snap.leftMs()
        val toggle = if (running)
            actionIntent(context, NotificationActionReceiver.ACTION_TIMER_PAUSE, 11, notifId = ID_TIMER)
        else actionIntent(context, NotificationActionReceiver.ACTION_TIMER_RESUME, 12, notifId = ID_TIMER)
        // 睡眠遠征直接打開遠征頁（Android 12 起不允許從廣播接收器再轉開畫面）
        val complete = if (snap.kind == TimerSnapshot.KIND_EXPEDITION) openApp(context, route = "expedition", requestCode = 13)
            else actionIntent(context, NotificationActionReceiver.ACTION_TIMER_COMPLETE, 13, notifId = ID_TIMER)
        val stop = actionIntent(context, NotificationActionReceiver.ACTION_TIMER_STOP, 14, notifId = ID_TIMER)
        val b = NotificationCompat.Builder(context, CH_TIMER)
            .setSmallIcon(R.drawable.ic_stat_lifa)
            .setContentTitle(app.everley.lifaos.ui.i18n.Lang.t(snap.title()))
            .setContentText(app.everley.lifaos.ui.i18n.Lang.t(if (running) snap.subtitle() else "已暫停 · 剩 ${TimerSnapshot.mmss(left)}，想繼續再按"))
            .setContentIntent(openApp(context, route = snap.route(), requestCode = 10))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, if (running) "暫停" else "繼續", toggle)
            .addAction(0, if (snap.kind == TimerSnapshot.KIND_EXPEDITION) "打開遠征" else "完成領獎", complete)
            .addAction(0, "停下來", stop)
        if (running) {
            b.setWhen(System.currentTimeMillis() + left)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        } else {
            b.setShowWhen(false)
        }
        return b
    }

    fun postTimerDone(context: Context, title: String, text: String, route: String) {
        val b = NotificationCompat.Builder(context, CH_TIMER_DONE)
            .setSmallIcon(R.drawable.ic_stat_lifa)
            .setContentTitle(app.everley.lifaos.ui.i18n.Lang.t(title))
            .setContentText(app.everley.lifaos.ui.i18n.Lang.t(text))
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp(context, route = route, requestCode = ID_TIMER_DONE))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
        notify(context, ID_TIMER_DONE, b, Cue.R_TIMER)
    }
}
