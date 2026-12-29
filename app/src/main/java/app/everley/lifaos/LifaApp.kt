// File: app/src/main/java/app/everley/lifaos/LifaApp.kt
package app.everley.lifaos

import app.everley.lifaos.data.repository.examBoss
import app.everley.lifaos.data.repository.moveTo17
import app.everley.lifaos.data.local.seed.ContentPack
import android.app.Application
import android.content.Context
import app.everley.lifaos.data.repository.moveTo15
import app.everley.lifaos.data.repository.oneSelf
import app.everley.lifaos.data.repository.tidy
import app.everley.lifaos.di.AppContainer
import app.everley.lifaos.worker.LifaNotifications
import app.everley.lifaos.worker.WorkScheduler
import kotlinx.coroutines.launch

/**
 * Application：建立依賴容器、通知頻道，啟動時做一次跨日整理並排好背景工作。
 * 第一次啟動（或內容包更新）時，把網頁版 v6 內容包合併進資料庫。
 */
class LifaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        app.everley.lifaos.util.CrashNote.install(this)
        app.everley.lifaos.ui.components.PicStore.init(this)
        app.everley.lifaos.audio.VoiceNotes.init(this)
        app.everley.lifaos.audio.Soundscape.init(this); app.everley.lifaos.audio.RainMix.load(this)
        app.everley.lifaos.ui.components.Drafts.init(this); app.everley.lifaos.data.local.Trash.init(this); app.everley.lifaos.ui.components.FormMemory.init(this)
        app.everley.lifaos.data.repository.TeaBook.init(this)
        app.everley.lifaos.data.content.TeaMore.init { n -> assets.open(n).use { it.readBytes().toString(Charsets.UTF_8) } }
        app.everley.lifaos.data.repository.ClassBook.init { assets.open("tea_class.txt").use { it.readBytes().toString(Charsets.UTF_8) } }
        app.everley.lifaos.data.content.HerTalk.init { n -> assets.open(n).use { it.readBytes().toString(Charsets.UTF_8) } }
        app.everley.lifaos.data.content.Rooms.init { n -> assets.open(n).use { it.readBytes().toString(Charsets.UTF_8) } }
        app.everley.lifaos.data.content.LifeBook.init(this)
        app.everley.lifaos.ink.Docs.init(this)
        app.everley.lifaos.data.content.TrpgMore.foeSrc = { assets.open("foes.txt").bufferedReader().use { it.readText() } }; app.everley.lifaos.data.content.TrpgMore.taleSrc = { assets.open("tales.txt").bufferedReader().use { it.readText() } }
        app.everley.lifaos.data.content.TarotLore.source = { assets.open("tarot_book.txt").bufferedReader().use { it.readText() } }
        app.everley.lifaos.data.content.WitchBook.source = { assets.open("witch.txt").bufferedReader().use { it.readText() } }
        app.everley.lifaos.data.content.EnglishPack.source = { listOf("english.txt", "english2.txt").joinToString("\n") { n -> assets.open(n).bufferedReader().use { it.readText() } } }
        app.everley.lifaos.data.content.Almanac.source = { assets.open("almanac.txt").bufferedReader().use { it.readText() } }
        app.everley.lifaos.data.content.Wiki.source = { n -> assets.open("wiki/$n.txt").bufferedReader().use { it.readText() } }
        app.everley.lifaos.data.content.Academy.source = { n -> assets.open("academy/$n.txt").bufferedReader().use { it.readText() } }; app.everley.lifaos.data.content.Mock.source = { assets.open("academy/mock.txt").bufferedReader().use { it.readText() } }
        app.everley.lifaos.ui.i18n.Lang.init(this); app.everley.lifaos.net.Online.init(this); app.everley.lifaos.data.repository.Joins.init(this)
        app.everley.lifaos.data.content.EnglishPack.extra = { assets.open("english3.txt").bufferedReader().use { it.readText() } }
        container = AppContainer(this)
        LifaNotifications.ensureChannels(this)
        container.appScope.launch {
            container.repository.bootstrap()
            val pack = ContentPack.applied(this@LifaApp)
            if (pack in 1 until ContentPack.VERSION) runCatching { container.backup.snapshotTagged("v$pack") }
            ContentPack.apply(this@LifaApp, container.database)
            runCatching { app.everley.lifaos.data.local.seed.PackNext.apply(this@LifaApp, container.repository) }
            runCatching { oneSelf(this@LifaApp, container.repository) }
            runCatching { tidy(this@LifaApp, container.repository) }
            runCatching { container.repository.moveTo15() }.onFailure { android.util.Log.w("Lifa", "moveTo15", it) }
            runCatching { app.everley.lifaos.data.local.seed.KumoProfile.apply(this@LifaApp, container.repository) }.onFailure { android.util.Log.w("Lifa", "profile", it) }
            runCatching { container.repository.moveTo17() }.onFailure { android.util.Log.w("Lifa", "moveTo17", it) }
            runCatching { container.repository.examBoss() }
            // 排背景工作不急，讓第一個畫面先順順地出來
            kotlinx.coroutines.delay(2500)
            WorkScheduler.scheduleAll(this@LifaApp, container.prefs.current())
            runCatching { app.everley.lifaos.worker.Reminders.reschedule(this@LifaApp) }
        }
    }

    companion object {
        /** 把舊版「另一個艾洛」收掉；開 App 和匯入備份之後都會檢查。 */
        suspend fun oneSelf(context: Context, repo: app.everley.lifaos.data.repository.LifaRepository): Int = repo.oneSelf(context.assets.open("oneself.json").use { it.readBytes().toString(Charsets.UTF_8) })

        /** 兩份內建內容裡重複的合成一件（13.1）。做過一次就不再讀那份原稿；again 是匯入之後再檢查一次。 */
        suspend fun tidy(context: Context, repo: app.everley.lifaos.data.repository.LifaRepository, again: Boolean = false): Int {
            runCatching { tidyCare(repo.database) }
            val rec = repo.database.recordDao()
            val mark = rec.getById(app.everley.lifaos.data.repository.TIDY)
            if (mark?.d("v") == "1") { if (!again) return 0; rec.upsert(mark.with("v" to "")) }
            return repo.tidy(app.everley.lifaos.data.content.OverrideBook.load(context), ContentPack.load(context))
        }

        /** 洗護步驟也有兩份幾乎一樣的（「刷牙＋牙線」和「刷牙與牙線」）。沒有改過字的那一份收掉，改過的都留著。 */
        private suspend fun tidyCare(db: app.everley.lifaos.data.local.LifaDatabase) {
            val dao = db.selfCareItemDao()
            val all = dao.getAll()
            val old = mapOf(
                "sc_1_wipe" to ("用濕紙巾擦臉、脖子和腋下" to "濕紙巾擦臉、脖子與耳後"), "sc_1_dry" to ("乾洗髮抓一抓" to "乾洗髮抓一抓髮根"), "sc_1_shirt" to ("換一件乾淨上衣" to "換一件乾淨的上衣"),
                "sc_2_shower" to ("完整洗澡洗頭" to "洗澡沖洗全身"), "sc_2_face" to ("全臉保養" to "潔面與保濕"), "sc_2_teeth" to ("刷牙＋牙線" to "刷牙與牙線"), "sc_2_lotion" to ("身體乳" to "擦乳液、換上乾淨睡衣"),
            )
            all.forEach { i -> old[i.id]?.let { (mine, other) -> if (i.text == mine && all.any { it.id != i.id && it.level == i.level && it.text == other }) dao.delete(i) } }
        }

        fun container(context: Context): AppContainer = (context.applicationContext as LifaApp).container
    }
}
