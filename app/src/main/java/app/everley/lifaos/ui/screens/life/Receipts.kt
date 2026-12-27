// File: app/src/main/java/app/everley/lifaos/ui/screens/life/Receipts.kt
package app.everley.lifaos.ui.screens.life

import app.everley.lifaos.ui.components.viewable
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.KitRec
import app.everley.lifaos.data.repository.kitDone
import app.everley.lifaos.data.repository.receiptDone
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.screens.tea.shotUri
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 拍照記帳：先拍起來，金額和分類之後有力氣再補。補完就變成帳本裡的一筆。 */
@Composable
internal fun ReceiptCard(vm: LifaViewModel, cats: List<String>) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val todo = vm.recs(KitRec.RECEIPT).filter { it.state != "done" }.sortedByDescending { it.at }
    var open by remember { mutableStateOf<RecordEntity?>(null) }
    var shot by rememberSaveable { mutableStateOf<Uri?>(null) }
    fun keep(u: Uri) = co.launch {
        val ref = withContext(Dispatchers.IO) { PicStore.load(ctx, u, 1600)?.let { PicStore.saveBitmap(it) } }
        if (ref == null) LifaMessenger.banner("這張讀不到，再拍一次", "收據", "camera")
        else { SoundFx.play(Cue.STAMP); vm.act("收據收好了", "camera") { save(RecordEntity(TimeUtil.newId("rc"), KitRec.RECEIPT, images = listOf(ref), at = TimeUtil.nowIso())); kitDone("receipt", 30, "sk_caravan", 4, "money", "拍收據") } }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) shot?.let { keep(it) } }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) keep(it) }
    LifaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("camera", null, size = 34.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("先拍，金額晚點補", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Hint(if (todo.isEmpty()) "收據、發票、菜單上的價格都可以" else "有 ${todo.size} 張等你補，放多久都沒關係")
            }
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("拍一張", { runCatching { shotUri(ctx).also { shot = it; camera.launch(it) } }.onFailure { LifaMessenger.banner("這台手機沒有可以用的相機", "收據", "camera") } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "camera")
            NookButton("從相簿選", { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image")
        }
        if (todo.isNotEmpty()) Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            todo.forEach { r ->
                Box(Modifier.size(86.dp).clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button, onClickLabel = "補金額") { open = r }) {
                    Pic(r.images.firstOrNull().orEmpty(), Modifier.size(86.dp), edge = 220)
                    Text(TimeUtil.dateOf(r.at)?.let { "${it.monthValue}/${it.dayOfMonth}" }.orEmpty(), style = MaterialTheme.typography.labelMedium, color = p.ink, modifier = Modifier.align(Alignment.BottomStart).padding(5.dp).clip(RoundedCornerShape(50)).background(p.surface.copy(alpha = 0.9f)).padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
        }
    }
    open?.let { r -> FillReceipt(vm, r, cats) { open = null } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FillReceipt(vm: LifaViewModel, r: RecordEntity, cats: List<String>, onClose: () -> Unit) {
    val p = LifaTheme.colors
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf(r.title) }
    var cat by remember { mutableStateOf(cats.firstOrNull().orEmpty()) }
    TeaSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Pic(r.images.firstOrNull().orEmpty(), Modifier.fillMaxWidth().heightIn(max = 340.dp).aspectRatio(1f).clip(RoundedCornerShape(26.dp)).viewable(r.images), edge = 1200, contentScale = ContentScale.Fit)
            OutlinedTextField(amount, { v -> amount = v.filter { it.isDigit() }.take(8) }, Modifier.fillMaxWidth().padding(top = 10.dp), label = { Text("金額（台幣）") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(note, { app.everley.lifaos.audio.SoundFx.type(); note = it.take(40) }, Modifier.fillMaxWidth(), label = { Text("買了什麼（可以不寫）") }, singleLine = true)
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { cats.forEach { c -> Chip(c, c == cat, { cat = c }) } }
            NookButton("記進帳本", {
                val n = amount.toLongOrNull() ?: 0L
                if (n <= 0) LifaMessenger.banner("先填金額", "收據", "wallet")
                else { vm.exec { receiptDone(r, n, cat, note.trim()) }; LifaMessenger.banner("記下 ${GameMath.formatNt(n)}・$cat", "記帳本", "wallet"); onClose() }
            }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("晚點再說", onClose, Modifier.weight(1f), kind = ButtonKind.GHOST)
                NookButton("不用記這張", { vm.delete(r); onClose() }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "x")
            }
        }
    }
}
