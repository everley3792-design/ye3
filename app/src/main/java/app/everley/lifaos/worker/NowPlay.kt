// File: app/src/main/java/app/everley/lifaos/worker/NowPlay.kt
package app.everley.lifaos.worker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import app.everley.lifaos.MainActivity
import app.everley.lifaos.R

/** 鎖屏和耳機的播放控制：Podcast、肯定語、有聲課文共用一張卡。 */
object NowPlay {
    class Card(val title: String, val sub: String, val playing: Boolean, val route: String, val toggle: () -> Unit, val next: (() -> Unit)? = null, val prev: (() -> Unit)? = null, val stop: () -> Unit)
    @Volatile var card: Card? = null; private set
    fun show(c: Context, k: Card) {
        card = k; val i = Intent(c, NowPlayService::class.java)
        // 在背景不能開前景服務：這時候聲音照播，只是鎖屏上沒有卡
        runCatching { if (NowPlayService.live != null) NowPlayService.live?.draw() else if (k.playing) { if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i) } }
    }
    fun stop(c: Context) { card = null; runCatching { c.stopService(Intent(c, NowPlayService::class.java)) } }
}

class NowPlayService : Service() {
    private var session: MediaSession? = null
    override fun onBind(i: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate(); live = this
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CH, "正在播放", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        session = MediaSession(this, "Lifa").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() { NowPlay.card?.let { if (!it.playing) it.toggle() } }
                override fun onPause() { NowPlay.card?.let { if (it.playing) it.toggle() } }
                override fun onSkipToNext() { NowPlay.card?.next?.invoke() }
                override fun onSkipToPrevious() { NowPlay.card?.prev?.invoke() }
                override fun onStop() { NowPlay.card?.stop?.invoke() }
            }); isActive = true
        }
    }
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        when (i?.action) { "toggle" -> NowPlay.card?.toggle?.invoke(); "next" -> NowPlay.card?.next?.invoke(); "prev" -> NowPlay.card?.prev?.invoke(); "stop" -> NowPlay.card?.stop?.invoke() }
        draw(); if (NowPlay.card == null) stopSelf(); return START_NOT_STICKY
    }
    private fun act(a: String, n: Int): PendingIntent = PendingIntent.getService(this, 7100 + n, Intent(this, NowPlayService::class.java).setAction(a), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    fun draw() {
        val k = NowPlay.card; val s = session ?: return
        val flags = PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_STOP or (if (k?.next != null) PlaybackState.ACTION_SKIP_TO_NEXT else 0L) or (if (k?.prev != null) PlaybackState.ACTION_SKIP_TO_PREVIOUS else 0L)
        s.setPlaybackState(PlaybackState.Builder().setActions(flags).setState(if (k?.playing == true) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f).build())
        s.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, k?.title.orEmpty()).putString(MediaMetadata.METADATA_KEY_ARTIST, k?.sub.orEmpty()).build())
        @Suppress("DEPRECATION") val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CH) else Notification.Builder(this)
        fun btn(icon: Int, t: String, a: String, n: Int) = Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, icon), t, act(a, n)).build()
        val open = PendingIntent.getActivity(this, 7100, Intent(this, MainActivity::class.java).putExtra(LifaNotifications.EXTRA_ROUTE, k?.route ?: "home").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        b.setSmallIcon(R.drawable.ic_stat_lifa).setContentTitle(app.everley.lifaos.ui.i18n.Lang.t((k?.title ?: "Lifa").orEmpty())).setContentText(app.everley.lifaos.ui.i18n.Lang.t((k?.sub).orEmpty())).setContentIntent(open).setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(k?.playing == true).setShowWhen(false)
        val n = ArrayList<Notification.Action>(); if (k?.prev != null) n += btn(android.R.drawable.ic_media_previous, "上一個", "prev", 1); n += btn(if (k?.playing == true) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play, if (k?.playing == true) "暫停" else "播放", "toggle", 2); if (k?.next != null) n += btn(android.R.drawable.ic_media_next, "下一個", "next", 3); n += btn(android.R.drawable.ic_menu_close_clear_cancel, "關掉", "stop", 4)
        n.forEach { b.addAction(it) }; b.setStyle(Notification.MediaStyle().setMediaSession(s.sessionToken).setShowActionsInCompactView(*(0 until minOf(3, n.size)).toList().toIntArray()))
        val x = b.build(); runCatching { if (Build.VERSION.SDK_INT >= 29) startForeground(7100, x, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(7100, x) }
    }
    override fun onDestroy() { live = null; session?.release(); session = null; super.onDestroy() }
    companion object { const val CH = "lifa_play"; @Volatile var live: NowPlayService? = null }
}
