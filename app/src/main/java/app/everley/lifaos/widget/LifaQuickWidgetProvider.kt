// File: app/src/main/java/app/everley/lifaos/widget/LifaQuickWidgetProvider.kt
package app.everley.lifaos.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.everley.lifaos.LifaApp
import app.everley.lifaos.R
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.ledgerNow
import app.everley.lifaos.data.repository.randomPushAffirmation
import app.everley.lifaos.worker.LifaNotifications
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 4×2 掌機風桌面小工具（標準 AppWidgetProvider + RemoteViews，不依賴 Glance）。
 * 顯示：今日肯定語（點一下換句）、鈴錢與星輝印章、新家基金進度；
 * 按鈕：5 分鐘起步鐘、低電量求生清單（都會打開 App 並直接帶到該動作）。
 */
class LifaQuickWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        val app = context.applicationContext
        LifaApp.container(app).appScope.launch {
            try { render(app, manager, appWidgetIds, next = false) } finally { pending.finish() }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_NEXT_AFFIRMATION) {
            val pending = goAsync()
            val app = context.applicationContext
            LifaApp.container(app).appScope.launch {
                try {
                    val mgr = AppWidgetManager.getInstance(app)
                    render(app, mgr, mgr.getAppWidgetIds(ComponentName(app, LifaQuickWidgetProvider::class.java)), next = true)
                } finally { pending.finish() }
            }
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_NEXT_AFFIRMATION = "app.everley.lifaos.widget.NEXT_AFFIRMATION"

        /** 資料變動時（打卡、收到肯定語、記帳）呼叫，讓桌面上的數字跟著更新。 */
        fun refreshAll(context: Context) {
            val app = context.applicationContext
            val mgr = AppWidgetManager.getInstance(app)
            val ids = mgr.getAppWidgetIds(ComponentName(app, LifaQuickWidgetProvider::class.java))
            if (ids.isEmpty()) return
            app.sendBroadcast(Intent(app, LifaQuickWidgetProvider::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids))
        }

        private suspend fun render(context: Context, manager: AppWidgetManager, ids: IntArray, next: Boolean) {
            if (ids.isEmpty()) return
            val c = LifaApp.container(context)
            val repo = c.repository
            val prefs = c.prefs.current()

            val affText = run {
                val chosen = if (next || prefs.widgetAffirmationId.isBlank()) repo.randomPushAffirmation()
                    else repo.database.affirmationDao().getById(prefs.widgetAffirmationId) ?: repo.randomPushAffirmation()
                if (chosen != null && chosen.id != prefs.widgetAffirmationId) c.prefs.setWidgetAffirmation(chosen.id)
                chosen?.text ?: "我已經被好好地接住了。"
            }
            val player = repo.player.first()
            val ledger = repo.ledgerNow()
            val hotel = repo.database.accountDao().getAll().firstOrNull { it.kind == "hotel" }
            val saved = hotel?.let { ledger.balances[it.id] } ?: ledger.total
            val goal = hotel?.goalTwd?.takeIf { it > 0 } ?: 0L
            val pct = if (goal > 0) ((saved.coerceAtLeast(0) * 100) / goal).toInt().coerceIn(0, 100) else 0

            val views = RemoteViews(context.packageName, R.layout.widget_lifa_quick).apply {
                setTextViewText(R.id.widget_affirmation, affText)
                setTextViewText(R.id.widget_bells, "%,d".format(player.bells))
                setTextViewText(R.id.widget_seals, player.starSeals.toString())
                setTextViewText(R.id.widget_savings, if (goal > 0) "${GameMath.formatNt(saved)} / ${GameMath.formatNt(goal)}" else GameMath.formatNt(saved))
                setProgressBar(R.id.widget_savings_bar, 100, pct, false)
                setOnClickPendingIntent(R.id.widget_affirmation, nextIntent(context))
                setOnClickPendingIntent(R.id.widget_root, LifaNotifications.openApp(context, requestCode = 31))
                setOnClickPendingIntent(R.id.widget_btn_starter, LifaNotifications.openApp(context, LifaNotifications.ACTION_STARTER, requestCode = 32))
                setOnClickPendingIntent(R.id.widget_btn_low, LifaNotifications.openApp(context, LifaNotifications.ACTION_LOW_ENERGY, requestCode = 33))
                setOnClickPendingIntent(R.id.widget_btn_ledger, LifaNotifications.openApp(context, LifaNotifications.ACTION_QUICK_LEDGER, requestCode = 34))
            }
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun nextIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context, 35,
                Intent(context, LifaQuickWidgetProvider::class.java).setAction(ACTION_NEXT_AFFIRMATION),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}
