// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaImport.kt
package app.everley.lifaos.ui.screens.tea

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.TeaIntake
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.screens.tulpa.RainneDay
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.util.zip.ZipInputStream

/** 選到的檔案：裡面的文字，和壓縮檔一起帶著的圖（先解到暫存資料夾）。 */
private class Parcel(val texts: List<String>, val pics: Map<String, File>)

private val PIC_EXT = setOf("jpg", "jpeg", "png", "webp")

private fun unpack(ctx: Context, u: Uri): Parcel {
    val dir = File(ctx.cacheDir, "intake").apply { deleteRecursively(); mkdirs() }
    val input = ctx.contentResolver.openInputStream(u) ?: return Parcel(emptyList(), emptyMap())
    return input.buffered().use { s ->
        s.mark(4)
        val zip = s.read() == 'P'.code && s.read() == 'K'.code
        s.reset()
        if (!zip) return@use Parcel(listOf(s.readBytes().toString(Charsets.UTF_8)), emptyMap())
        val texts = ArrayList<String>()
        val pics = HashMap<String, File>()
        val z = ZipInputStream(s)
        while (true) {
            val e = z.nextEntry ?: break
            // 檔名只拿來對照，不會照它的路徑寫檔案
            val name = e.name.substringAfterLast('/').substringAfterLast('\\')
            val ext = name.substringAfterLast('.', "").lowercase()
            if (e.isDirectory || name.isBlank()) continue
            if (ext == "json" || ext == "txt" || ext == "md" || ext == "js") texts += z.readBytes().toString(Charsets.UTF_8)
            else if (ext in PIC_EXT && pics.size < 500) pics[name] = File(dir, "${pics.size}.$ext").also { f -> f.outputStream().use { o -> z.copyTo(o) } }
        }
        Parcel(texts, pics)
    }
}

/** 把一張圖收進 App；檔案裡附的才收得到，網址上的拿不到（App 不連網）。 */
private fun keepPic(ctx: Context, ref: String, parcel: Parcel): String? = runCatching {
    val f = if (ref.startsWith("data:image")) File(File(ctx.cacheDir, "intake").apply { mkdirs() }, "inline").apply { writeBytes(Base64.decode(ref.substringAfter("base64,"), Base64.DEFAULT)) }
    else parcel.pics[ref.substringBefore('?').substringAfterLast('/')] ?: return null
    PicStore.load(ctx, Uri.fromFile(f), PicStore.maxEdge)?.let { PicStore.saveBitmap(it) }
}.getOrNull()

private val TAIL = Regex("(?:[\\s　]*#[^\\s#]{1,20})+[\\s　]*$")
private val TAG = Regex("#([^\\s#]{1,20})")

/** 帶舊貼文進來：貼上文字，或選別的社群匯出的檔案；先看過，再決定收哪些、算誰寫的。 */
@Composable
fun TeaImport(d: TeaData) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    var raw by app.everley.lifaos.ui.components.rememberDraft("tea:import")
    var parcel by remember { mutableStateOf(Parcel(emptyList(), emptyMap())) }
    var found by remember { mutableStateOf<List<TeaIntake.Item>?>(null) }
    var from by remember { mutableStateOf("") }
    var mine by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val known = remember(cast) { listOf(cast.her.name, "霖蘅", "Rainne", cast.me.name, "我") }
    val brought = d.posts.filter { it.lineId.startsWith("import_") }

    fun look(b: Parcel) = co.launch {
        busy = true
        val l = withContext(Dispatchers.Default) { b.texts.flatMap { TeaIntake.read(it, known) } }
        parcel = b; found = l
        from = l.map { it.who }.firstOrNull { it.isNotBlank() && RainneDay.isRainne(it) }.orEmpty()
        mine = l.isNotEmpty() && l.all { it.who.equals(cast.me.name, true) || it.who == "我" }
        busy = false
        SoundFx.play(if (l.isEmpty()) Cue.NOPE else Cue.SAVE)
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) co.launch {
            busy = true
            val b = withContext(Dispatchers.IO) { runCatching { unpack(ctx, u) }.getOrNull() }
            busy = false
            if (b == null) LifaMessenger.banner("這個檔案打不開，換一個試試", "帶舊貼文進來", "folder") else look(b)
        }
    }
    val list = found.orEmpty().filter { from.isBlank() || it.who == from }

    fun take() = co.launch {
        busy = true
        val who = if (mine) TeaWho.ME else TeaWho.HER
        val have = d.posts.filter { it.author == who }.map { it.text }.toHashSet()
        val now = System.currentTimeMillis()
        val rows = withContext(Dispatchers.IO) {
            list.mapIndexedNotNull { i, x ->
                // 最後面一串 #標籤 移到標籤欄，寫在句子裡的留著
                val tail = TAIL.find(x.text)?.value.orEmpty()
                val text = x.text.removeSuffix(tail).trim().ifBlank { x.text }.take(4000)
                if (text in have) return@mapIndexedNotNull null
                SocialPostEntity(
                    TimeUtil.newId("tp"), author = who, text = text, images = x.pics.mapNotNull { keepPic(ctx, it, parcel) }, tags = TAG.findAll(tail).map { it.groupValues[1] }.distinct().take(8).toList(),
                    source = if (mine) "me" else "proxy", lineId = "import_" + TimeUtil.todayKey(), at = x.at.ifBlank { TimeUtil.isoAt(Instant.ofEpochMilli(now - i * 60_000L)) }, updatedAt = TimeUtil.nowIso(), asId = if (mine) d.who.tea.id else "",
                )
            }
        }
        if (rows.isNotEmpty()) d.vm.exec { database.socialPostDao().upsertAll(rows) }
        busy = false; found = null; raw = ""
        LifaMessenger.banner(if (rows.isEmpty()) "這些都已經在這裡了" else "帶進來 ${rows.size} 則，照原本的日期排好了", d.meta.name, "tray")
        if (rows.isNotEmpty()) { SoundFx.play(Cue.FANFARE); d.nav.go(if (mine) "me" else "her") }
    }

    Column(Modifier.fillMaxSize()) {
        TeaTop("帶舊貼文進來", d, icon = "tray")
        LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "from") {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(p.surface).padding(16.dp)) {
                    Text("貼上文字，空一行就是下一則", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Text("第一行寫日期，就會排到那一天。也可以選檔案：OCircle 或其他社群匯出的 .json、.txt、.zip。", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
                    TeaField(raw, { raw = it }, "2026-12-01\n今天把乾桂花裝進小布袋。\n\n下一則寫在這裡", Modifier.fillMaxWidth(), lines = 5, background = p.surface2)
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("讀這些字", { look(Parcel(listOf(raw), emptyMap())) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", enabled = raw.isNotBlank() && !busy)
                        NookButton("選檔案", { pick.launch(arrayOf("application/json", "text/*", "application/zip", "application/octet-stream", "*/*")) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "folder", enabled = !busy)
                    }
                }
            }
            if (busy) item { Text("讀著……", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(horizontal = 8.dp)) }
            val all = found
            if (all != null && all.isEmpty() && !busy) item { TeaEmpty("tray", "沒找到貼文", "每一則要有內文，還有日期或作者。認不出來的話，把文字複製貼上也可以。") }
            if (!all.isNullOrEmpty()) {
                val names = all.groupingBy { it.who }.eachCount().filterKeys { it.isNotBlank() }.entries.sortedByDescending { it.value }.take(20)
                if (names.isNotEmpty()) item(key = "who") { ChoiceChipRow(listOf(ChipOption("", "全部", count = all.size)) + names.map { ChipOption(it.key, it.key, count = it.value) }, from, { from = it }) }
                item(key = "as") {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.surface).padding(14.dp)) {
                        Text("算誰寫的？", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(bottom = 8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillToggle(cast.her.name, !mine, { mine = false }, Modifier.weight(1f)); PillToggle(cast.me.name, mine, { mine = true }, Modifier.weight(1f))
                        }
                        NookButton("收進 ${list.size} 則", { take() }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "tray", big = true, enabled = list.isNotEmpty() && !busy)
                    }
                }
                list.take(12).forEachIndexed { i, x ->
                    item(key = "p$i") {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).padding(14.dp)) {
                            Text(listOf(x.who, TimeUtil.dateOf(x.at)?.let { "${it.year}/${it.monthValue}/${it.dayOfMonth}" } ?: "沒有日期", if (x.pics.isNotEmpty()) "${x.pics.size} 張圖" else "").filter { it.isNotBlank() }.joinToString("・"), style = MaterialTheme.typography.labelSmall, color = p.ink3)
                            Text(x.text, style = MaterialTheme.typography.bodyMedium, color = p.ink, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                        }
                    }
                }
                if (list.size > 12) item { Text("還有 ${list.size - 12} 則，先看這些。", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.padding(horizontal = 8.dp)) }
            }
            if (brought.isNotEmpty() && all == null) item(key = "undo") {
                ListRow("帶進來過 ${brought.size} 則", subtitle = "帶錯了的話，按這裡全部拿掉", icon = "broom", iconTint = p.coral, onClick = {
                    LifaMessenger.ask("要把帶進來的 ${brought.size} 則都拿掉嗎？原本就在這裡的不會動。", listOf("拿掉", "先留著"), d.meta.name) { i ->
                        if (i == 0) d.vm.exec { brought.forEach { x -> database.socialPostDao().delete(x) } }
                    }
                })
            }
        }
    }
}
