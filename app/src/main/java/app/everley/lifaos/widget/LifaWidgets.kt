// File: app/src/main/java/app/everley/lifaos/widget/LifaWidgets.kt
package app.everley.lifaos.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import app.everley.lifaos.LifaApp
import app.everley.lifaos.R
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.repository.DayKind
import app.everley.lifaos.data.repository.LifaRepository
import app.everley.lifaos.data.repository.dayItems
import app.everley.lifaos.data.repository.dayTick
import app.everley.lifaos.data.repository.overrideNext
import app.everley.lifaos.data.repository.overrideToday
import app.everley.lifaos.data.repository.overrideTracks
import app.everley.lifaos.data.repository.petChore
import app.everley.lifaos.data.repository.teaCompany
import app.everley.lifaos.ui.art.IconArt
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.ui.screens.tulpa.RainneDay
import app.everley.lifaos.util.TimeUtil
import app.everley.lifaos.worker.LifaNotifications
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 五種桌面小工具：快速鍵、霖蘅、今天、今天這一格、毛孩清單。資料一變，桌面上的也跟著變。 */
object LifaWidgets {
    val kinds: List<Class<out AppWidgetProvider>> = listOf(LifaQuickWidgetProvider::class.java, HerWidget::class.java, TodayWidget::class.java, OverrideWidget::class.java, PetsWidget::class.java)

    fun ids(c: Context, k: Class<out AppWidgetProvider>): IntArray = runCatching { AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c, k)) }.getOrDefault(IntArray(0))

    fun refreshAll(context: Context) {
        val app = context.applicationContext
        kinds.forEach { k ->
            val mine = ids(app, k)
            if (mine.isNotEmpty()) app.sendBroadcast(Intent(app, k).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, mine))
        }
    }

    /** 設定頁的「放到桌面」：請系統把小工具釘上去。@return 這支手機的桌面支不支援 */
    fun pin(c: Context, k: Class<out AppWidgetProvider>): Boolean {
        if (Build.VERSION.SDK_INT < 26) return false
        val m = AppWidgetManager.getInstance(c)
        return m.isRequestPinAppWidgetSupported && m.requestPinAppWidget(ComponentName(c, k), null, null)
    }

    /** 彩色圖示畫成點陣圖，給 RemoteViews 用。 */
    fun icon(c: Context, name: String, px: Int): Bitmap? = runCatching {
        val p = IconArt.painter(c, name) ?: return null
        val out = ImageBitmap(px, px)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(out), Size(px.toFloat(), px.toFloat())) { with(p) { draw(size) } }
        out.asAndroidBitmap()
    }.getOrNull()

    /** 圓形頭像：有照片就用照片，沒有就用折扇。 */
    fun face(c: Context, uri: String, colorHex: String, px: Int): Bitmap {
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val cv = android.graphics.Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val base = runCatching { android.graphics.Color.parseColor(colorHex) }.getOrDefault(0xFF4FB3A5.toInt())
        paint.color = 0xFFFFFFFF.toInt(); cv.drawCircle(px / 2f, px / 2f, px / 2f, paint)
        val r = px / 2f - px * 0.045f
        val photo = if (uri.isBlank() || uri.startsWith("emblem:")) null else runCatching { PicStore.decode(uri, px)?.asAndroidBitmap() }.getOrNull()
        if (photo != null) {
            val soft = if (Build.VERSION.SDK_INT >= 26 && photo.config == Bitmap.Config.HARDWARE) photo.copy(Bitmap.Config.ARGB_8888, false) else photo
            val k = 2 * r / minOf(soft.width, soft.height)
            paint.shader = BitmapShader(soft, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(android.graphics.Matrix().apply { setScale(k, k); postTranslate(px / 2f - soft.width * k / 2, px / 2f - soft.height * k / 2) })
            }
            cv.drawCircle(px / 2f, px / 2f, r, paint)
        } else {
            paint.color = (base and 0x00FFFFFF) or 0x66000000; cv.drawCircle(px / 2f, px / 2f, r, paint)
            icon(c, if (uri.startsWith("emblem:")) uri.split(':').getOrElse(1) { "fan" } else "fan", (px * 0.66f).toInt())?.let { cv.drawBitmap(it, px * 0.17f, px * 0.17f, null) }
        }
        return out
    }

    fun send(c: Context, k: Class<*>, action: String, id: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(c, code, Intent(c, k).setAction(action).putExtra("id", id), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun open(c: Context, route: String, code: Int): PendingIntent = LifaNotifications.openApp(c, LifaNotifications.ACTION_AFFIRMATION, route = route, requestCode = code)
}

/** 共用的骨架：在背景讀資料、畫好、更新；按鈕的動作也在背景做完再重畫。 */
abstract class LiveWidget : AppWidgetProvider() {
    protected abstract suspend fun build(c: Context, repo: LifaRepository): RemoteViews
    protected open suspend fun onTap(c: Context, repo: LifaRepository, action: String, id: String) = Unit

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) = work(context) { c, repo -> show(c, repo) }

    override fun onReceive(context: Context, intent: Intent) {
        val a = intent.action.orEmpty()
        if (a.startsWith(PREFIX)) work(context) { c, repo -> onTap(c, repo, a.removePrefix(PREFIX), intent.getStringExtra("id").orEmpty()); show(c, repo) }
        else super.onReceive(context, intent)
    }

    private suspend fun show(c: Context, repo: LifaRepository) {
        val ids = LifaWidgets.ids(c, javaClass)
        if (ids.isEmpty()) return
        val v = build(c, repo)
        AppWidgetManager.getInstance(c).updateAppWidget(ids, v)
    }

    private fun work(context: Context, block: suspend (Context, LifaRepository) -> Unit) {
        val pending = goAsync()
        val app = context.applicationContext
        val k = LifaApp.container(app)
        k.appScope.launch { try { runCatching { block(app, k.repository) } } finally { pending.finish() } }
    }

    protected suspend fun toast(c: Context, text: String) = withContext(Dispatchers.Main) { Toast.makeText(c, text, Toast.LENGTH_SHORT).show() }

    companion object { const val PREFIX = "app.everley.lifaos.widget.tap." }
}

/** 霖蘅：她此刻在做什麼。按「倒一杯茶」不用打開 App，她會回一句，也算一點陪伴時間。 */
class HerWidget : LiveWidget() {
    override suspend fun build(c: Context, repo: LifaRepository): RemoteViews {
        val all = repo.database.tulpaDao().getAll()
        val her = all.firstOrNull { RainneDay.isRainne(it.name) } ?: all.firstOrNull()
        val name = her?.name?.substringBefore(' ')?.ifBlank { "霖蘅" } ?: "霖蘅"
        val box = c.getSharedPreferences(BOX, Context.MODE_PRIVATE)
        val poured = System.currentTimeMillis() - box.getLong("pour", 0L) < 45 * 60_000L
        val hn = app.everley.lifaos.data.repository.HerClock.at(java.time.LocalDateTime.now(), repo.database.recordDao().getKind(app.everley.lifaos.data.repository.HerRec.DATE)); val time = if (hn.asleep) "睡著了" else hn.act.name; val line = hn.line
        val drafts = repo.database.socialPostDao().getAll().count { it.state == app.everley.lifaos.data.local.entity.TeaState.DRAFT }
        return RemoteViews(c.packageName, R.layout.widget_her).apply {
            setImageViewBitmap(R.id.her_face, LifaWidgets.face(c, her?.imageUri.orEmpty(), her?.colorHex ?: "#4FB3A5", 186))
            setTextViewText(R.id.her_name, if (her == null || RainneDay.isRainne(her.name)) "$name・$time" else name)
            setTextViewText(R.id.her_line, if (poured) THANKS[box.getInt("line", 0) % THANKS.size] else if (her == null || RainneDay.isRainne(her.name)) line else "在這裡。")
            setTextViewText(R.id.her_open, if (drafts > 0) "茶話 $drafts" else "茶話")
            setTextViewText(R.id.her_pour, if (poured) "再倒一杯" else "倒一杯茶")
            setOnClickPendingIntent(R.id.her_root, LifaWidgets.open(c, "tea/chat", 41))
            setOnClickPendingIntent(R.id.her_open, LifaWidgets.open(c, if (drafts > 0) "tea/feed+drafts" else "tea", 42))
            setOnClickPendingIntent(R.id.her_pour, LifaWidgets.send(c, HerWidget::class.java, PREFIX + "pour", "", 43))
        }
    }

    override suspend fun onTap(c: Context, repo: LifaRepository, action: String, id: String) {
        val box = c.getSharedPreferences(BOX, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        // 陪伴時間一小時最多算一次，茶可以一直倒
        if (now - box.getLong("count", 0L) > 60 * 60_000L) { repo.teaCompany(1); box.edit().putLong("count", now).apply() }
        box.edit().putLong("pour", now).putInt("line", (box.getInt("line", -1) + 1) % THANKS.size).apply()
    }

    private companion object {
        const val BOX = "lifa_widget"
        val THANKS = listOf(
            "接過杯子，先看茶色，再喝一口。她說這個溫度剛好。",
            "把杯子轉了半圈，也替你倒了一杯。",
            "她說這一泡比上一泡甜一點，問你有沒有喝出來。",
            "雙手捧著杯子，沒有說話，看起來很滿意。",
            "把點心推到你這邊，說茶要配一點甜的。",
            "喝完把杯子倒扣在布上。她說下一杯換她來。",
            "聞了一下杯蓋，說今天的桂花放得比較多。",
            "她點點頭，把靠窗的位子讓給你。",
        )
    }
}

/** 今天：和首頁那張卡同一份清單，點圈圈就打勾；要打開看的（交稿、霖蘅寫的）點了會到那一頁。 */
class TodayWidget : LiveWidget() {
    override suspend fun build(c: Context, repo: LifaRepository): RemoteViews {
        val all = repo.dayItems().filter { it.kind != DayKind.HER }
        val open = all.filter { !it.done }
        val rows = (open.take(4) + listOfNotNull(all.lastOrNull { it.done })).take(4).map { i ->
            Row(i.key, i.title, i.at?.let { "%02d:%02d".format(it.hour, it.minute) } ?: i.count, i.done, if (i.tick) "" else i.route)
        }
        return list(c, TodayWidget::class.java, R.layout.widget_list, "sun", "今天", when { all.isEmpty() -> ""; open.isEmpty() -> "都做完了"; else -> "還有 ${open.size} 件" }, rows, "today", "今天沒有排事情，是自由的一天。", 50)
    }

    override suspend fun onTap(c: Context, repo: LifaRepository, action: String, id: String) {
        val i = repo.dayItems().firstOrNull { it.key == id && !it.done && it.tick } ?: return
        val g = repo.dayTick(i)
        toast(c, "做好了「${i.title.take(16)}」" + g?.lines()?.firstOrNull()?.let { "　$it" }.orEmpty())
    }
}

/** 今天這一格：和現實覆寫、首頁 Lifa 說的第一句是同一格。寫進現實要按住三秒，所以按鈕會帶你進去。 */
class OverrideWidget : LiveWidget() {
    override suspend fun build(c: Context, repo: LifaRepository): RemoteViews {
        val o = repo.overrideToday()
        val t = o?.let { repo.overrideTracks()[it.id] }
        val done = t?.last == TimeUtil.nightDay()
        val book = runCatching { app.everley.lifaos.data.content.OverrideBook.load(c) }.getOrNull()
        val icon = o?.icon?.ifBlank { book?.cells?.firstOrNull { it.id == o.id || it.web == o.id }?.icon }?.ifBlank { null } ?: "wand"
        return RemoteViews(c.packageName, R.layout.widget_override).apply {
            LifaWidgets.icon(c, icon, 78)?.let { setImageViewBitmap(R.id.ov_icon, it) }
            setTextViewText(R.id.ov_name, o?.label ?: "今天這一格")
            setTextViewText(R.id.ov_line, o?.let { app.everley.lifaos.data.repository.OverrideMath.headline(it) } ?: "打開 App，寫下第一句「我已經……」。")
            setTextViewText(R.id.ov_go, if (done) "寫進現實了，第 ${t?.days?.size ?: 1} 天" else "去寫進現實")
            setOnClickPendingIntent(R.id.ov_root, LifaWidgets.open(c, "override", 71))
            setOnClickPendingIntent(R.id.ov_go, LifaWidgets.open(c, "override", 71))
            setOnClickPendingIntent(R.id.ov_next, LifaWidgets.send(c, OverrideWidget::class.java, PREFIX + "next", "", 72))
        }
    }

    override suspend fun onTap(c: Context, repo: LifaRepository, action: String, id: String) { repo.overrideNext() }
}

/** 毛孩清單：水、飼料、貓砂，做了就勾；再按一次可以取消。 */
class PetsWidget : LiveWidget() {
    override suspend fun build(c: Context, repo: LifaRepository): RemoteViews {
        val today = TimeUtil.nightDay().toString()
        val all = repo.database.recordDao().getKind(Rec.PETREC).filter { it.tag == "chore" }.sortedBy { it.sortOrder }
        val rows = (all.filter { it.d("day") != today } + all.filter { it.d("day") == today }).take(4)
            .map { Row(it.id, it.title, if (it.d("day") == today) "${it.d("who")} ${TimeUtil.hm(it.d("at"))}" else "", it.d("day") == today) }
        return list(c, PetsWidget::class.java, R.layout.widget_list, "paw", "毛孩", "${all.count { it.d("day") == today }}/${all.size}", rows, "pets", "還沒有清單。打開「毛孩」加幾件每天要做的。", 60)
    }

    override suspend fun onTap(c: Context, repo: LifaRepository, action: String, id: String) { repo.petChore(id, "我") }
}

/** go 有寫的那一列不能打勾，點了是打開那一頁。 */
private class Row(val id: String, val title: String, val tag: String, val done: Boolean, val go: String = "")

private val ROWS = intArrayOf(R.id.list_row1, R.id.list_row2, R.id.list_row3, R.id.list_row4)
private val CHKS = intArrayOf(R.id.list_chk1, R.id.list_chk2, R.id.list_chk3, R.id.list_chk4)
private val TXTS = intArrayOf(R.id.list_txt1, R.id.list_txt2, R.id.list_txt3, R.id.list_txt4)
private val TAGS = intArrayOf(R.id.list_tag1, R.id.list_tag2, R.id.list_tag3, R.id.list_tag4)

private fun list(c: Context, k: Class<*>, layout: Int, icon: String, title: String, note: String, rows: List<Row>, route: String, empty: String, code: Int) = RemoteViews(c.packageName, layout).apply {
    LifaWidgets.icon(c, icon, 72)?.let { setImageViewBitmap(R.id.list_icon, it) }
    setTextViewText(R.id.list_title, title); setTextViewText(R.id.list_note, note)
    setOnClickPendingIntent(R.id.list_root, LifaWidgets.open(c, route, code))
    setViewVisibility(R.id.list_empty, if (rows.isEmpty()) View.VISIBLE else View.GONE); setTextViewText(R.id.list_empty, empty)
    ROWS.indices.forEach { i ->
        val r = rows.getOrNull(i)
        setViewVisibility(ROWS[i], if (r != null) View.VISIBLE else View.GONE)
        if (r != null) {
            setImageViewResource(CHKS[i], if (r.done) R.drawable.ic_widget_check else if (r.go.isNotBlank()) R.drawable.ic_widget_go else R.drawable.widget_chk_off)
            setTextViewText(TXTS[i], r.title); setTextViewText(TAGS[i], r.tag)
            // 圈圈是打勾，字是打開 App；同一種小工具的每一列要有不同的 request code，不然後面的會蓋掉前面的
            val tap = if (r.go.isNotBlank()) LifaWidgets.open(c, r.go, code + 1 + i) else LifaWidgets.send(c, k, LiveWidget.PREFIX + "row", r.id, code + 1 + i)
            setOnClickPendingIntent(CHKS[i], tap)
            setOnClickPendingIntent(ROWS[i], if (r.done && k == TodayWidget::class.java) LifaWidgets.open(c, route, code) else tap)
        }
    }
}
