// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaDrafts.kt
package app.everley.lifaos.ui.screens.tea

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.repository.teaApprove
import app.everley.lifaos.data.repository.teaLater
import app.everley.lifaos.data.repository.teaMoreDrafts
import app.everley.lifaos.data.repository.teaReject
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/** 草稿匣：一疊紙片，右滑貼出去、左滑「她不會這樣說」，也可以改字。 */
@Composable
fun TeaDrafts(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    val list = d.drafts.sortedBy { it.at }
    var edit by remember { mutableStateOf<SocialPostEntity?>(null) }
    Column(Modifier.fillMaxSize()) {
        TeaTop("${her.name}的草稿匣", d, icon = "tray") { if (list.isNotEmpty()) Text("還有 ${list.size} 則", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(end = 8.dp)) }
        if (list.isEmpty()) {
            TeaEmpty("tray", "都看完了", "她想到新的事情時，會再放進來。你生活裡發生的事，也會變成她想說的話。") {
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NookButton("再想三則", { SoundFx.play(Cue.PENCIL); d.vm.exec { if (teaMoreDrafts() == 0) LifaMessenger.banner("現在這個時間沒有新的了，晚一點再來", d.meta.name, "tray") } }, kind = ButtonKind.SOFT, icon = "feather")
                    NookButton("我替她寫", { d.nav.go("compose/her") }, kind = ButtonKind.LEAF, icon = "edit")
                }
            }
            return@Column
        }
        Text("像她的就貼出去；不像的告訴我，以後會少一點。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(horizontal = 20.dp))
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp), contentAlignment = Alignment.Center) {
            key(list.first().id) { DragPaper(list.first(), d, behind = (list.size - 1).coerceAtMost(2)) { edit = list.first() } }
        }
    }
    edit?.let { x -> TextEditSheet("她會怎麼說？", x.text, "貼出去", { edit = null }, lines = 4) { t -> SoundFx.play(Cue.POST); d.vm.exec { teaApprove(x.id, t) }; edit = null } }
}

@Composable
private fun DragPaper(x: SocialPostEntity, d: TeaData, behind: Int, onEdit: () -> Unit) {
    val scope = rememberCoroutineScope()
    val off = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val p = LifaTheme.colors
    var gone by remember { mutableStateOf(false) }
    fun leave(right: Boolean) {
        if (gone) return
        gone = true
        SoundFx.play(if (right) Cue.POST else Cue.SOFT)
        scope.launch {
            off.animateTo(Offset(if (right) 1500f else -1500f, off.value.y + 120f), tween(260))
            d.vm.exec { if (right) teaApprove(x.id) else teaReject(x.id) }
            if (!right) LifaMessenger.banner("記住了，這句不像她", d.meta.name, "leaf")
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
        // 後面還有幾張：只露出紙邊，不寫字，才不會和下面的按鈕疊在一起
        for (deep in behind downTo 1) Box(
            Modifier.matchParentSize().graphicsLayer { translationY = deep * 12.dp.toPx(); scaleX = 1f - deep * 0.05f; scaleY = 1f - deep * 0.02f; rotationZ = if (deep == 1) 1.8f else -2f }
                .clip(RoundedCornerShape(30.dp)).background(p.mix(LocalCast.current.her.color, if (deep == 1) 0.22f else 0.34f)),
        )
        Box(
            Modifier.graphicsLayer { translationX = off.value.x; translationY = off.value.y; rotationZ = (off.value.x / 40f).coerceIn(-14f, 14f) }
                .pointerInput(x.id) {
                    detectDragGestures(onDragEnd = { if (abs(off.value.x) > size.width * 0.28f) leave(off.value.x > 0) else scope.launch { off.animateTo(Offset.Zero, spring(dampingRatio = 0.55f)) } }) { ch, drag -> ch.consume(); scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { off.snapTo(off.value + Offset(drag.x, drag.y * 0.35f)) } }
                },
        ) {
            Paper(x)
            val v = off.value.x
            if (abs(v) > 40f) Text(
                if (v > 0) "貼出去" else "不像她", Modifier.align(if (v > 0) Alignment.TopStart else Alignment.TopEnd).padding(22.dp).graphicsLayer { rotationZ = if (v > 0) -12f else 12f; alpha = (abs(v) / 260f).coerceIn(0f, 1f) }
                    .clip(RoundedCornerShape(14.dp)).background(if (v > 0) p.leaf else p.coral).padding(horizontal = 14.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleLarge, color = Color.White,
            )
        }
        }
        Row(Modifier.padding(top = 34.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            NookButton("不像她", { leave(false) }, kind = ButtonKind.SOFT, icon = "x")
            NookButton("改一下", onEdit, kind = ButtonKind.SOFT, icon = "edit")
            NookButton("貼出去", { leave(true) }, kind = ButtonKind.LEAF, icon = "check")
        }
        NookButton("先不看這則", { d.vm.exec { teaLater(x.id) } }, Modifier.padding(top = 6.dp), kind = ButtonKind.GHOST, small = true)
    }
}

@Composable
private fun Paper(x: SocialPostEntity) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(p.surface).padding(12.dp)) {
        PostMedia(x, Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)), zoom = true)
        Row(Modifier.padding(start = 6.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            FaceDot(her, 34.dp); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(her.name, style = MaterialTheme.typography.titleSmall, color = p.ink)
                Text(if (x.kind == "story") "限時動態" else x.tags.joinToString(" ") { "#$it" }, style = MaterialTheme.typography.labelSmall, color = p.ink3)
            }
            Box(Modifier.size(1.dp))
        }
        Text(x.text, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp), minLines = 2, maxLines = 5)
    }
}
