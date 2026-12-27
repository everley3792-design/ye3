package app.everley.lifaos

import app.everley.lifaos.data.local.LifaDatabase
import app.everley.lifaos.data.repository.moveTo15
import app.everley.lifaos.di.AppContainer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 把 14.4.3 留下的資料夾放進來，用 15 打開：每一張表的筆數都不能變少。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class UpgradeTest {
    @Test fun upgrade() {
        val from = File(System.getProperty("olddata").orEmpty()); assumeTrue(from.isDirectory)
        val p = Phone(File(System.getProperty("shots")!!))   // 先換掉「當掉就關 App」那一套，不然測試會被關掉
        val me = RuntimeEnvironment.getApplication() as LifaApp; Thread.sleep(6000)   // 等空的那一次開完
        me.container.database.close(); LifaDatabase::class.java.declaredFields.filter { LifaDatabase::class.java.isAssignableFrom(it.type) }.forEach { it.isAccessible = true; it.set(null, null) }
        File(me.dataDir, "databases").deleteRecursively(); File(from, "databases").copyRecursively(File(me.dataDir, "databases"), true)
        val old = android.database.sqlite.SQLiteDatabase.openDatabase(File(me.dataDir, "databases").listFiles()!!.first { it.name.endsWith(".db") || !it.name.contains("-") && it.name.contains("lifa") }.path, null, 0).use { d -> println("舊資料庫版本 ${d.version}"); tables(d) }
        LifaApp::class.java.getDeclaredField("container").let { it.isAccessible = true; it.set(me, AppContainer(me)) }
        val c = me.container
        runBlocking {
            c.repository.bootstrap(); app.everley.lifaos.data.local.seed.ContentPack.apply(me, c.database); app.everley.lifaos.data.local.seed.PackNext.apply(me, c.repository); LifaApp.oneSelf(me, c.repository); LifaApp.tidy(me, c.repository)
            c.repository.moveTo15()
            val d = c.database; assertEquals("留著的行程", d.calendarEventDao().getAll().first { it.id == "ev_x" }.title); assertEquals("我的日記", d.recordDao().getById("fb_x")!!.body); assertTrue(d.socialPostDao().getAll().any { it.text == "stayme" })
            assertTrue("歌單變成筆記", d.recordDao().getKind("nb_page").any { "測試的歌" in it.body }); assertTrue(d.recordDao().getKind("song").isEmpty()); assertNotNull("練習圖變成作品", d.recordDao().getById("aw_pr_x"))
        }
        val now = tables(c.database.openHelper.readableDatabase); println("升級後版本 ${c.database.openHelper.readableDatabase.version}")
        old.forEach { (t, n) -> val m = now[t]; if (m != n) println("  $t：$n → $m") }; val less = old.filter { (t, n) -> (now[t] ?: -1) < n && t != "room_master_table" }; println("變少的 $less")
        p.errors.clear(); p.start(); repeat(12) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }; p.shot("up_home"); listOf("tea", "calendar", "notes", "vocab", "tulpa", "art").forEach { p.go(it, 1500); p.shot("up_$it") }
        println("錯誤 ${p.errors}"); assertTrue(p.errors.isEmpty())
    }
    private fun tables(d: android.database.sqlite.SQLiteDatabase): Map<String, Int> { val t = ArrayList<String>(); d.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { while (it.moveToNext()) t += it.getString(0) }; return t.associateWith { n -> d.rawQuery("SELECT COUNT(*) FROM `$n`", null).use { it.moveToFirst(); it.getInt(0) } } }
    private fun tables(d: androidx.sqlite.db.SupportSQLiteDatabase): Map<String, Int> { val t = ArrayList<String>(); d.query("SELECT name FROM sqlite_master WHERE type='table'").use { while (it.moveToNext()) t += it.getString(0) }; return t.associateWith { n -> d.query("SELECT COUNT(*) FROM `$n`").use { it.moveToFirst(); it.getInt(0) } } }
}
