// File: app/src/main/java/app/everley/lifaos/ui/components/Wrong.kt
package app.everley.lifaos.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.PixelCopy
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.CrashNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 「哪裡怪怪的」：長按任何一頁的標題就叫得出來。附上頁名、版本、手機型號和一張可以塗掉的截圖，再由你按分享。 */
object Wrong {
    class Shot(val page: String, val pic: Bitmap? = null, val crash: String = "")

    val now = MutableStateFlow<Shot?>(null)

    private tailrec fun act(c: Context?): Activity? = when (c) { is Activity -> c; is ContextWrapper -> act(c.baseContext); else -> null }

    /** 先把現在的畫面拍下來，再打開紙條。拍不到也照樣能寫。 */
    fun ask(view: View, page: String) {
        val w = act(view.context)?.window
        val d = w?.decorView
        if (d == null || d.width < 10) { now.value = Shot(page); return }
        val b = Bitmap.createBitmap(d.width, d.height, Bitmap.Config.ARGB_8888)
        fun soft(): Bitmap? = runCatching { d.draw(android.graphics.Canvas(b)); b }.getOrNull()
        if (Build.VERSION.SDK_INT >= 26) runCatching { PixelCopy.request(w, b, { r -> now.value = Shot(page, if (r == PixelCopy.SUCCESS) b else soft()) }, Handler(Looper.getMainLooper())) }.onFailure { now.value = Shot(page, soft()) }
        else now.value = Shot(page, soft())
    }
}

/** 放在每一頁的標題上：長按叫出「哪裡怪怪的」。 */
fun Modifier.wrongOnLong(page: String): Modifier = composed {
    val view = LocalView.current
    val ctx = LocalContext.current
    val go = { SoundFx.play(Cue.HOLD); Haptics.stamp(ctx); Wrong.ask(view, page) }
    pointerInput(page) { detectTapGestures(onLongPress = { go() }) }.semantics { customActions = listOf(CustomAccessibilityAction("哪裡怪怪的") { go(); true }) }
}

@Composable
fun WrongHost() {
    val shot by Wrong.now.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    // 上次突然關掉的話，打開之後問一次；不傳也沒關係，問過就收掉
    LaunchedEffect(Unit) {
        val note = CrashNote.read(ctx) ?: return@LaunchedEffect
        delay(2200)
        LifaMessenger.ask("剛剛 App 突然關掉了，你寫的東西都還在。\n我把當下的狀況記成一張紙條，要看一下再傳出去嗎？", listOf("看一下", "不用了")) { i -> CrashNote.clear(ctx); if (i == 0) Wrong.now.value = Wrong.Shot("當掉的紙條", crash = note) }
    }
    shot?.let { s -> WrongSheet(s) { Wrong.now.value = null } }
}

@Composable
private fun WrongSheet(s: Wrong.Shot, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val pen = remember(s) { SketchState().apply { color = Color(0xFF5B4636); width = 0.055f } }
    var note by rememberSaveable(s.page) { mutableStateOf("") }
    var pic by rememberSaveable(s.page) { mutableStateOf(s.pic != null) }
    var busy by remember { mutableStateOf(false) }
    val facts = remember(s) { listOf("頁面：${s.page}") + CrashNote.facts(ctx) + listOf("走過：${CrashNote.walked()}") }
    fun send() {
        if (busy) return
        busy = true
        co.launch {
            val body = (listOf("哪裡怪怪的", note.trim().ifBlank { "（沒有寫）" }, "") + facts + if (s.crash.isNotBlank()) listOf("", s.crash) else emptyList()).joinToString("\n")
            val b = s.pic
            if (pic && b != null) {
                val f = withContext(Dispatchers.IO) { ShareOut.png(ctx, page(pen.render(1080, b, Color.White), note.trim(), facts), "哪裡怪怪的_${s.page}") }
                val u = ShareOut.uri(ctx, f)
                val i = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u).putExtra(Intent.EXTRA_TEXT, body).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = ClipData.newRawUri("哪裡怪怪的", u) }
                runCatching { ctx.startActivity(Intent.createChooser(i, "哪裡怪怪的").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)) }.onFailure { ShareOut.copy(ctx, body, "哪裡怪怪的") }
            } else ShareOut.text(ctx, body, "哪裡怪怪的")
            busy = false
        }
    }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(p.isDark)
        Column(Modifier.fillMaxSize().background(p.paper).statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 16.dp)) {
            Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("x", "關掉", onClose)
                Text(if (s.crash.isBlank()) "哪裡怪怪的" else "當掉的紙條", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 12.dp))
                NookButton(if (busy) "等一下" else "傳出去", { send() }, kind = ButtonKind.STAR, icon = "send")
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                app.everley.lifaos.ui.screens.tea.TeaField(note, { note = it }, if (s.crash.isBlank()) "發生了什麼？也可以不寫，只傳圖。" else "關掉之前正在做什麼？（可以不寫）", Modifier.fillMaxWidth(), lines = 2)
                val b = s.pic
                if (b != null) {
                    ToggleRow("附上這張截圖", pic, { pic = it }, Modifier.clip(RoundedCornerShape(24.dp)).background(p.surface), subtitle = "不想給人看的地方，用手指塗掉", icon = "image")
                    if (pic) {
                        Box(Modifier.widthIn(max = 300.dp).fillMaxWidth(0.78f).aspectRatio(b.width.toFloat() / b.height).clip(RoundedCornerShape(22.dp)).border(3.dp, p.line2, RoundedCornerShape(22.dp))) {
                            Image(remember(b) { b.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                            SketchCanvas(pen, Modifier.fillMaxSize()) { SoundFx.play(Cue.PENCIL, gain = 0.7f) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NookButton("復原一筆", { pen.undo() }, kind = ButtonKind.SOFT, icon = "back", small = true, enabled = pen.count > 0)
                            NookButton("全部擦掉", { pen.clear() }, kind = ButtonKind.GHOST, icon = "x", small = true, enabled = pen.count > 0)
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface).padding(16.dp)) {
                    Text("會一起附上", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                    facts.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = p.ink, modifier = Modifier.padding(top = 4.dp)) }
                    if (s.crash.isNotBlank()) SelectionContainer { Text(s.crash.substringAfter("\n\n").take(3000), style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 14.sp), color = p.ink2, modifier = Modifier.padding(top = 10.dp)) }
                }
                Text("App 不連網，不會自己送出去。按「傳出去」之後，由你選要給誰。", style = MaterialTheme.typography.bodySmall, color = p.ink3)
            }
        }
    }
}

/** 截圖下面接一塊紙，把寫的話和版本印上去；有些 App 只收圖不收字，這樣也看得到。 */
private fun page(shot: Bitmap, note: String, facts: List<String>): Bitmap {
    val w = shot.width; val pad = 40
    val ink = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5B4636.toInt(); textSize = 40f; isFakeBoldText = true }
    val small = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF86725E.toInt(); textSize = 30f }
    fun lay(t: String, tp: TextPaint) = StaticLayout.Builder.obtain(t, 0, t.length, tp, w - pad * 2).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(8f, 1f).build()
    val a = lay(note.ifBlank { "哪裡怪怪的" }, ink); val b = lay(facts.joinToString("\n"), small)
    val out = Bitmap.createBitmap(w, shot.height + pad * 3 + a.height + b.height, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(out)
    c.drawColor(0xFFFFF8E4.toInt()); c.drawBitmap(shot, 0f, 0f, null)
    c.translate(pad.toFloat(), shot.height + pad.toFloat()); a.draw(c)
    c.translate(0f, a.height + pad / 2f); b.draw(c)
    return out
}
