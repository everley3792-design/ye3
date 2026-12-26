// File: app/src/main/java/app/everley/lifaos/net/SkyStore.kt
package app.everley.lifaos.net

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/** 天氣的快取：半小時內不重抓；沒網路就用上次的，並說清楚是幾點的。 */
object SkyStore {
    val now = MutableStateFlow<SkyNow?>(null)
    val busy = MutableStateFlow(false)
    private val gate = Mutex()
    private fun file(c: Context, n: String) = File(c.filesDir, "sky_$n.json")

    fun place(c: Context): Spot {
        val t = Online.text(c, "spot").split('|')
        return if (t.size == 3) Spot(t[0], t[1].toDoubleOrNull() ?: Sky.HOME.lat, t[2].toDoubleOrNull() ?: Sky.HOME.lon) else Sky.HOME
    }
    fun setPlace(c: Context, s: Spot) { Online.put(c, "spot", "${s.name}|${s.lat}|${s.lon}"); file(c, "now").delete(); now.value = null }
    fun follow(c: Context): Boolean = Online.text(c, "follow") == "1"
    fun setFollow(c: Context, v: Boolean) = Online.put(c, "follow", if (v) "1" else "")

    /** 手機最近一次知道的大概位置（不開 GPS、不在背景查） */
    @SuppressLint("MissingPermission")
    private fun here(c: Context): Spot? = runCatching {
        if (androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) return null
        val m = c.getSystemService(LocationManager::class.java)
        val l = m.getProviders(true).mapNotNull { runCatching { m.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time } ?: return null
        Sky.nearest(l.latitude, l.longitude)
    }.getOrNull()

    suspend fun refresh(c: Context, force: Boolean = false) = gate.withLock {
        val f = file(c, "now"); val a = file(c, "air")
        if (now.value == null && f.exists()) now.value = Sky.parse(f.readText(), a.takeIf { it.exists() }?.readText(), place(c).name, f.lastModified())
        if (!Online.on(c, Wire.WEATHER)) return@withLock
        val old = System.currentTimeMillis() - (now.value?.at ?: 0L)
        if (!force && old < 30 * 60_000L || !Online.connected(c)) return@withLock
        busy.value = true
        try {
            if (follow(c)) here(c)?.let { s -> if (s.name != place(c).name) Online.put(c, "spot", "${s.name}|${s.lat}|${s.lon}") }
            val s = place(c)
            val j = Online.get(Sky.url(s)) ?: return@withLock
            val air = Online.get(Sky.airUrl(s))
            val at = System.currentTimeMillis()
            Sky.parse(j, air, s.name, at)?.let { n -> now.value = n; f.writeText(j); if (air != null) a.writeText(air) else a.delete() }
        } finally { busy.value = false }
    }
}
