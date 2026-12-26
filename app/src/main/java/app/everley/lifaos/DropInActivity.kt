// File: app/src/main/java/app/everley/lifaos/DropInActivity.kt
package app.everley.lifaos

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.IntentCompat
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.KitRec
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 從別的 App 按「分享」過來：文字和圖片直接掉進「先丟進來」的籃子，不會打開整個 Lifa OS。 */
class DropInActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) { finish(); return }
        val c = LifaApp.container(this)
        val text = listOf(intent.getStringExtra(Intent.EXTRA_SUBJECT), intent.getStringExtra(Intent.EXTRA_TEXT)).mapNotNull { it?.trim()?.takeIf { t -> t.isNotEmpty() } }.distinct().joinToString("\n").take(4000)
        val uris: List<Uri> = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            Intent.ACTION_VIEW -> listOfNotNull(intent.data)
            else -> emptyList()
        }.filter { it.scheme == "content" && it.authority != "$packageName.files" }.take(20)
        // 電子書：直接上架，再打開書架
        val books = uris.filter { app.everley.lifaos.reader.BookIn.kind(this, it, app.everley.lifaos.ink.Docs.name(this, it)) in setOf("epub", "pdf") }
        if (books.isNotEmpty()) {
            Toast.makeText(applicationContext, "正在把書放上書架……", Toast.LENGTH_SHORT).show()
            c.appScope.launch {
                val got = withContext(Dispatchers.IO) { books.map { app.everley.lifaos.reader.BookIn.take(applicationContext, c.database, it) } }; val ok = got.filter { it.id.isNotBlank() }
                withContext(Dispatchers.Main) {
                    if (ok.isEmpty()) Toast.makeText(applicationContext, got.first().why, Toast.LENGTH_LONG).show()
                    else startActivity(Intent(this@DropInActivity, MainActivity::class.java).putExtra(app.everley.lifaos.worker.LifaNotifications.EXTRA_ROUTE, if (ok.size == 1) "books/${ok[0].id}" else "books").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
                    finish()
                }
            }
            return
        }
        c.appScope.launch {
            // 圖片要在這個畫面關掉之前讀完，不然就沒有權限了
            val pics = withContext(Dispatchers.IO) { uris.mapNotNull { u -> runCatching { PicStore.load(applicationContext, u, PicStore.maxEdge)?.let { PicStore.saveBitmap(it) } }.getOrNull() } }
            val dao = c.database.recordDao()
            // 分享來的是一個英文單字就進單字卡，其他的先放籃子
            val word = text.trim().takeIf { pics.isEmpty() && Regex("[A-Za-z][A-Za-z' -]{1,30}").matches(it) && it.count { ch -> ch == ' ' } <= 2 }
            if (word != null) {
                dao.upsert(RecordEntity(TimeUtil.newId("wd"), "wordin", word, at = TimeUtil.nowIso()))
                withContext(Dispatchers.Main) { Toast.makeText(applicationContext, "放進單字卡了", Toast.LENGTH_SHORT).show(); finish() }
                return@launch
            }
            // 從聊天 App 分享過來的一段話，多半是想晚點回的訊息：直接放到「慢慢回」
            val chat = referrer?.host.orEmpty().let { h -> when { "line" in h && "naver" in h -> "LINE"; "instagram" in h -> "Instagram"; "messenger" in h || "orca" in h -> "Messenger"; "discord" in h -> "Discord"; else -> "" } }
            if (chat.isNotBlank() && pics.isEmpty() && text.isNotEmpty() && !text.trim().startsWith("http")) {
                val who = dao.getKind(app.everley.lifaos.data.local.entity.Rec.FRIEND).firstOrNull { it.title.length > 1 && it.title in text }
                dao.upsert(RecordEntity(TimeUtil.newId("rl"), app.everley.lifaos.data.local.entity.Rec.REPLYLATER, who?.title ?: "$chat 上的", app.everley.lifaos.data.content.PeopleBook.openers.random(), refId = who?.id.orEmpty(), at = TimeUtil.nowIso(), data = mapOf("what" to text.take(800))))
                withContext(Dispatchers.Main) { Toast.makeText(applicationContext, "放到「慢慢回」了，不急", Toast.LENGTH_SHORT).show(); finish() }
                return@launch
            }
            if (pics.isEmpty() && text.isNotEmpty()) dao.upsert(RecordEntity(TimeUtil.newId("in"), KitRec.INBOX, body = text, at = TimeUtil.nowIso()))
            pics.forEachIndexed { i, ref -> dao.upsert(RecordEntity(TimeUtil.newId("in") + i, KitRec.INBOX, body = if (i == 0) text else "", images = listOf(ref), at = TimeUtil.nowIso())) }
            val got = maxOf(pics.size, if (text.isNotEmpty()) 1 else 0)
            withContext(Dispatchers.Main) {
                Toast.makeText(applicationContext, if (got == 0) "這個讀不到，換一個試試" else "丟進籃子了，想到再分類", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}
