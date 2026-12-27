// File: app/src/main/java/app/everley/lifaos/util/PhoneCal.kt
package app.everley.lifaos.util

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.content.ContextCompat
import app.everley.lifaos.net.Online
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

data class PhoneEvent(val id: Long, val title: String, val day: LocalDate, val from: String, val to: String, val colorHex: String, val place: String, val calendar: String, val begin: Long, val end: Long)
data class PhoneCalendar(val id: Long, val name: String, val account: String, val colorHex: String)

/** 手機裡的日曆（Google 日曆同步在這裡）。只讀不寫，也不會連網。 */
object PhoneCal {
    val tick = mutableIntStateOf(0)
    fun allowed(c: Context): Boolean = ContextCompat.checkSelfPermission(c, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    fun on(c: Context): Boolean { tick.intValue; return allowed(c) && Online.text(c, "phonecal", "1") == "1" }
    fun set(c: Context, v: Boolean) { Online.put(c, "phonecal", if (v) "1" else "0"); tick.intValue++ }
    fun hidden(c: Context): Set<String> = Online.text(c, "calhide").split(',').filter { it.isNotBlank() }.toSet()
    fun hide(c: Context, id: Long, v: Boolean) { val s = hidden(c); Online.put(c, "calhide", (if (v) s + "$id" else s - "$id").joinToString(",")); tick.intValue++ }
    private fun hex(v: Int) = "#%06X".format(java.util.Locale.US, v and 0xFFFFFF)

    suspend fun calendars(c: Context): List<PhoneCalendar> = withContext(Dispatchers.IO) {
        if (!allowed(c)) return@withContext emptyList()
        runCatching {
            c.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, CalendarContract.Calendars.ACCOUNT_NAME, CalendarContract.Calendars.CALENDAR_COLOR), null, null, null)?.use { q ->
                buildList { while (q.moveToNext()) add(PhoneCalendar(q.getLong(0), q.getString(1).orEmpty(), q.getString(2).orEmpty(), hex(q.getInt(3)))) }
            }
        }.getOrNull().orEmpty()
    }

    /** 這段日子裡的事；跨好幾天的每天都放一份 */
    suspend fun range(c: Context, from: LocalDate, to: LocalDate): List<PhoneEvent> = withContext(Dispatchers.IO) {
        if (!on(c)) return@withContext emptyList()
        val z = TimeUtil.zone; val hide = hidden(c)
        val a = from.minusDays(1).atStartOfDay(z).toInstant().toEpochMilli(); val b = to.plusDays(2).atStartOfDay(z).toInstant().toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().let { ContentUris.appendId(it, a); ContentUris.appendId(it, b); it.build() }
        val i = CalendarContract.Instances.EVENT_ID
        runCatching {
            c.contentResolver.query(uri, arrayOf(i, "title", "begin", "end", "allDay", "displayColor", "eventLocation", "calendar_displayName", "calendar_id"), null, null, "begin ASC")?.use { q ->
                buildList {
                    while (q.moveToNext()) {
                        if ("${q.getLong(8)}" in hide) continue
                        val all = q.getInt(4) == 1; val s = q.getLong(2); val e = q.getLong(3)
                        val zone = if (all) ZoneOffset.UTC else z
                        val d0 = Instant.ofEpochMilli(s).atZone(zone); val d1 = Instant.ofEpochMilli((e - 1).coerceAtLeast(s)).atZone(zone)
                        var d = d0.toLocalDate()
                        while (d <= d1.toLocalDate()) {
                            if (d in from..to) add(PhoneEvent(q.getLong(0), q.getString(1).orEmpty().ifBlank { "（沒有標題）" }, d, if (all || d != d0.toLocalDate()) "" else "%02d:%02d".format(d0.hour, d0.minute), if (all || d != d1.toLocalDate()) "" else Instant.ofEpochMilli(e).atZone(z).let { "%02d:%02d".format(it.hour, it.minute) }, hex(q.getInt(5)), q.getString(6).orEmpty(), q.getString(7).orEmpty(), s, e))
                            d = d.plusDays(1)
                        }
                    }
                }
            }
        }.getOrNull().orEmpty()
    }

    fun open(c: Context, e: PhoneEvent) { runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, e.id)).putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, e.begin).putExtra(CalendarContract.EXTRA_EVENT_END_TIME, e.end).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

    /** 把 Lifa 裡的一件事放進手機日曆：打開手機日曆的新增畫面，存不存由你按 */
    fun send(c: Context, title: String, day: LocalDate, from: String, to: String, note: String) {
        val z = TimeUtil.zone; val t = runCatching { java.time.LocalTime.parse(from) }.getOrNull(); val u = runCatching { java.time.LocalTime.parse(to) }.getOrNull()
        val i = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).putExtra("title", title).putExtra("description", note).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (t == null) i.putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true).putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        else { val a = day.atTime(t).atZone(z); i.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, a.toInstant().toEpochMilli()).putExtra(CalendarContract.EXTRA_EVENT_END_TIME, (if (u != null && u > t) day.atTime(u).atZone(z) else a.plusHours(1)).toInstant().toEpochMilli()) }
        runCatching { c.startActivity(i) }
    }

    // ───────── 日曆橋：把勾選的行程寫進你選的那一本（通常是 Google 日曆裡新開的「Lifa」） ─────────
    class Item(val key: String, val title: String, val from: java.time.LocalDateTime, val to: java.time.LocalDateTime)
    private const val MARK = "lifa-os:"
    fun canWrite(c: Context): Boolean = allowed(c) && ContextCompat.checkSelfPermission(c, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
    fun bridge(c: Context): Long = Online.text(c, "calbridge").toLongOrNull() ?: 0L
    fun setBridge(c: Context, id: Long) { Online.put(c, "calbridge", if (id == 0L) "" else "$id"); tick.intValue++ }
    suspend fun writable(c: Context): List<PhoneCalendar> = withContext(Dispatchers.IO) { if (!allowed(c)) emptyList() else runCatching { c.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, arrayOf("_id", "calendar_displayName", "account_name", "calendar_color"), "calendar_access_level>=500", null, null)?.use { q -> buildList { while (q.moveToNext()) add(PhoneCalendar(q.getLong(0), q.getString(1).orEmpty(), q.getString(2).orEmpty(), hex(q.getInt(3)))) } } }.getOrNull().orEmpty() }
    /** 只動自己放進去的（說明裡有記號的那幾筆），別的行程一筆都不碰。@return 放了幾筆，-1 是不能寫 */
    suspend fun push(c: Context, items: List<Item>): Int = withContext(Dispatchers.IO) {
        val cal = bridge(c); if (cal == 0L || !canWrite(c)) return@withContext -1; val cr = c.contentResolver; val z = TimeUtil.zone; val now = TimeUtil.today().atStartOfDay(z).toInstant().toEpochMilli()
        runCatching {
            val old = HashMap<String, Pair<Long, String>>(); cr.query(CalendarContract.Events.CONTENT_URI, arrayOf("_id", "description", "title", "dtstart", "dtend"), "calendar_id=? AND deleted=0 AND dtstart>=? AND description LIKE ?", arrayOf("$cal", "$now", "$MARK%"), null)?.use { q -> while (q.moveToNext()) old[q.getString(1).lineSequence().first().removePrefix(MARK)] = q.getLong(0) to "${q.getString(2)}|${q.getLong(3)}|${q.getLong(4)}" }
            items.forEach { x -> val a = x.from.atZone(z).toInstant().toEpochMilli(); val b = x.to.atZone(z).toInstant().toEpochMilli(); val o = old.remove(x.key); if (o?.second != "${x.title}|$a|$b") { val v = android.content.ContentValues().apply { put("title", x.title); put("dtstart", a); put("dtend", b); put("eventTimezone", z.id); put("description", "$MARK${x.key}\n由 Lifa OS 放進來，改了會在下次同步時換回來。") }; if (o == null) cr.insert(CalendarContract.Events.CONTENT_URI, v.apply { put("calendar_id", cal) }) else cr.update(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, o.first), v, null, null) } }
            old.values.forEach { cr.delete(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, it.first), null, null) }; items.size
        }.getOrDefault(-1)
    }
}
