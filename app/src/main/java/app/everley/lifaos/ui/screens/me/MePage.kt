// File: app/src/main/java/app/everley/lifaos/ui/screens/me/MePage.kt
package app.everley.lifaos.ui.screens.me

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.PlayerStateEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.AVATAR_FRAMES
import app.everley.lifaos.ui.components.AvatarFrame
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.CropDialog
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EMBLEMS
import app.everley.lifaos.ui.components.EMBLEM_COLORS
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.MeAvatar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.Portrait
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.StageOverlay
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.rememberSnapper
import app.everley.lifaos.ui.components.snap
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.data.repository.Ident
import app.everley.lifaos.data.repository.Who
import app.everley.lifaos.data.repository.become
import app.everley.lifaos.data.repository.dropIdent
import app.everley.lifaos.data.repository.saveIdent
import app.everley.lifaos.data.repository.seen
import app.everley.lifaos.data.repository.who
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch

private val STATUS_IDEAS = listOf("在畫畫", "休息中，晚點回", "今天不想說話", "可以來找我", "正在吃好吃的", "在月球上", "冷靜箱閉關中", "跟霖蘅喝茶")
const val ME_CARD = "me_card"

fun statusOf(p: PlayerStateEntity): String = if (p.statusText.isNotBlank() && !TimeUtil.isPast(p.statusUntil.ifBlank { "9999-01-01T00:00:00+08:00" })) p.statusText else ""

/** 換頭像：舊的那張會自動收進「以前的樣子」。[id] 是哪一個身份，空白就是平常的那一個。 */
fun LifaViewModel.changeAvatar(ref: String, id: String = "") = exec {
    val i = who().all.firstOrNull { it.id == id } ?: who().all.first()
    if (i.avatar.isNotBlank() && i.avatar != ref) save(RecordEntity(TimeUtil.newId("rc"), Rec.PAST, title = i.name, images = listOf(i.avatar), at = TimeUtil.nowIso(), data = mapOf("frame" to i.frame, "pronoun" to i.pronoun, "who" to i.id)))
    saveIdent(i.copy(avatar = ref))
}

/** 個人檔案：封面、頭像、名字、今天的我、狀態、名片、以前的樣子。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MePage(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val raw by vm.player.collectAsStateWithLifecycle()
    val who by vm.who.collectAsStateWithLifecycle()
    // 正在看哪一個身份；平常就是現在用的那個
    var view by rememberSaveable { mutableStateOf(scope.sub.substringAfter("id:", "")) }
    val ident = who.all.firstOrNull { it.id == view } ?: who.app
    val player = raw.seen(ident)
    var newIdent by rememberSaveable { mutableStateOf(scope.sub == "new") }
    val title by vm.titleText.collectAsStateWithLifecycle()
    val looks = vm.rows("rec_look") { it.recordDao().observeKind(Rec.LOOK) }
    val past = vm.rows("rec_past") { it.recordDao().observeKind(Rec.PAST) }
    val images = vm.rows("genderImages") { it.genderImageDao().observeAll() }
    val ocs = vm.rows("ocs") { it.ocDao().observeAll() }
    var avatar by rememberSaveable { mutableStateOf(false) }
    var names by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(false) }
    var card by rememberSaveable { mutableStateOf(false) }
    var editLook by remember { mutableStateOf<RecordEntity?>(null) }
    var openPast by remember { mutableStateOf<RecordEntity?>(null) }
    var cropCover by remember { mutableStateOf<Uri?>(null) }
    LaunchedEffect(scope.sub) { if (scope.sub == "avatar") avatar = true; if (scope.sub == "card") card = true }
    val coverPick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) cropCover = it }
    val gi = images.firstOrNull { it.id == player.genderImageId }
    val now = statusOf(player)

    ScreenList {
        item { tabs() }
        item(key = "me_who") { IdentRow(who, ident, { i -> view = i.id }, { newIdent = true }) }
        item(key = "me_head") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(p.surface).padding(bottom = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth()) {
                    Pic(player.cover.ifBlank { "art:meadow" }, Modifier.fillMaxWidth().aspectRatio(2.1f).clickable { coverPick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, edge = 1200, description = "封面，點一下可以換")
                    Row(Modifier.align(Alignment.TopEnd).padding(10.dp).clip(RoundedCornerShape(50)).background(Color(0xCCFFFDF4)).clickable { coverPick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("camera", null, size = 18.dp); Text(" 換封面", style = MaterialTheme.typography.labelMedium, color = Color(0xFF5B4636)) }
                    if (now.isNotBlank()) Box(Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 12.dp).clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 5.dp)).background(Color(0xF2FFFDF4)).clickable { status = true }.padding(horizontal = 14.dp, vertical = 8.dp)) { Text(now, style = MaterialTheme.typography.labelLarge, color = Color(0xFF5B4636)) }
                }
                Box(Modifier.offset(y = (-48).dp).clip(CircleShape).background(p.surface).padding(5.dp).clickable { SoundFx.play(Cue.SHEET_UP); avatar = true }) {
                    MeAvatar(player, 112.dp)
                    Box(Modifier.align(Alignment.BottomEnd).size(34.dp).clip(CircleShape).background(p.star), contentAlignment = Alignment.Center) { LifaIcon("camera", "換頭像", size = 21.dp) }
                }
                Column(Modifier.offset(y = (-38).dp).padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(player.nickname, style = MaterialTheme.typography.headlineMedium, color = p.ink)
                    Row(Modifier.padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (ident.id == who.app.id) TagChip("平常用這個", icon = "home", accent = hexColor(ident.color))
                        if (ident.id == who.tea.id) TagChip("茶話用這個", icon = "teacup", accent = hexColor("#4FB3A5"))
                    }
                    if (player.signature.isNotBlank()) Text(player.signature, style = MaterialTheme.typography.titleSmall, color = p.ink2)
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (player.pronoun.isNotBlank()) TagChip(player.pronoun, accent = p.sakura)
                        if (gi != null) TagChip(gi.name, accent = hexColor(gi.colorHex))
                        if (title.isNotBlank()) TagChip(title, icon = "crown", accent = p.star)
                    }
                    Text(player.bio.ifBlank { "點「名字與介紹」寫一句關於自己的話。" }, style = MaterialTheme.typography.bodyMedium, color = if (player.bio.isBlank()) p.ink3 else p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
                }
                if (ident.id != who.app.id || ident.id != who.tea.id) Row(Modifier.fillMaxWidth().offset(y = (-28).dp).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (ident.id != who.app.id) NookButton("平常也用${ident.name}", { SoundFx.play(Cue.GLOW); vm.exec { become(ident.id, tea = false) }; LifaMessenger.banner("之後 App 叫你${ident.name}", "身份", "leaf") }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "home", small = true)
                    if (ident.id != who.tea.id) NookButton("茶話用 ${ident.name}", { SoundFx.play(Cue.GLOW); vm.exec { become(ident.id, tea = true) }; LifaMessenger.banner("在茶話裡，霖蘅會叫你${ident.call.ifBlank { ident.name }}", "身份", "teacup") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "teacup", small = true)
                }
                Row(Modifier.fillMaxWidth().offset(y = (-24).dp).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("名字與介紹", { names = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "edit", small = true)
                    NookButton(if (now.isBlank()) "放個狀態" else "改狀態", { status = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "bubble", small = true)
                    NookButton("名片", { card = true }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "cards", small = true)
                }
            }
        }
        item(key = "me_voice") { VoicePick(vm, ident) }
        // 今天的樣子和以前的頭像跟著平常的那個我
        if (ident.main) {
            item { AddHeader("今天的我", { editLook = RecordEntity(TimeUtil.newId("rc"), Rec.LOOK, at = TimeUtil.nowIso(), sortOrder = looks.size) }, "存一個樣子") }
            item {
                LifaCard {
                    Text("今天比較像哪一種？可以每天換，也可以一天換三次。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                    FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { images.forEach { g -> Chip(g.name, player.genderImageId == g.id, { vm.exec { save(raw.copy(genderImageId = g.id)) } }) } }
                    if (looks.isNotEmpty()) Row(Modifier.padding(top = 12.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        looks.forEach { l ->
                            val on = player.lookId == l.id
                            Column(
                                Modifier.width(126.dp).clip(RoundedCornerShape(26.dp)).background(p.mix(hexColor(l.d("color").ifBlank { "#F6C1D0" }), if (on) 0.6f else 0.24f)).then(if (on) Modifier.border(3.dp, p.sel2, RoundedCornerShape(26.dp)) else Modifier)
                                    .clickable { SoundFx.play(Cue.HANGER); wear(vm, raw, l) }.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Portrait(l.images.firstOrNull().orEmpty(), size = 64.dp, background = p.surface) { LifaIcon("shirt", null, size = 40.dp) }
                                Text(l.title, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(top = 6.dp), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                Text(listOf(l.tag, l.d("temper")).filter { it.isNotBlank() }.joinToString("・"), style = MaterialTheme.typography.labelSmall, color = p.ink2, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                Text("編輯", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.clickable { editLook = l }.padding(6.dp))
                            }
                        }
                    }
                    looks.firstOrNull { it.id == player.lookId }?.let { l ->
                        listOf("頭髮" to l.d("hair"), "穿著" to l.d("outfit"), "氣質" to l.d("temper"), "提醒自己" to l.body).filter { it.second.isNotBlank() }.forEach { (k, v) -> Text("$k：$v", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 6.dp)) }
                    }
                }
            }
            item { AddHeader("以前的樣子", null) }
            item {
                if (past.isEmpty()) Hint("換頭像的時候，舊的那張會自動收在這裡，旁邊記著日期。")
                else Row(Modifier.sideScroll().padding(vertical = 8.dp, horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    past.sortedByDescending { it.at }.forEachIndexed { i, r ->
                        Column(Modifier.rotate(if (i % 2 == 0) -2.4f else 2f).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFFDF4)).clickable { openPast = r }.padding(start = 9.dp, end = 9.dp, top = 9.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Portrait(r.images.firstOrNull().orEmpty(), size = 96.dp, shape = RoundedCornerShape(8.dp), background = p.surface2) { LifaIcon("person", null, size = 50.dp) }
                            Text(r.title, style = MaterialTheme.typography.labelMedium, color = Color(0xFF5B4636), modifier = Modifier.padding(top = 6.dp))
                            TimeUtil.dateOf(r.at)?.let { Text("到 ${it.year}/${it.monthValue}/${it.dayOfMonth}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF86725E)) }
                        }
                    }
                }
            }
        }
        item { AddHeader("其他", null) }
        item {
            LifaCard {
                ListRow("茶話裡的我", subtitle = "貼文、收藏、精選都在那邊", icon = "teacup", onClick = { scope.open("tea/me") })
                ListRow("稱號", subtitle = title.ifBlank { "還沒選" }, icon = "crown", onClick = { scope.open("titles") })
                ListRow("設定", subtitle = "主題、鎖、通知、備份", icon = "sliders", onClick = { scope.open("settings") })
            }
        }
    }

    if (avatar) AvatarSheet(player, onDismiss = { avatar = false }, onPick = { vm.changeAvatar(it, ident.id) }, onFrame = { f -> vm.exec { saveIdent(ident.copy(frame = f)) } })
    if (status) StatusSheet(player, { status = false }) { t, h -> vm.exec { save(raw.copy(statusText = t, statusUntil = if (t.isBlank()) "" else TimeUtil.isoPlusHours(h.toLong()))) }; status = false }
    if (names) CrudSheet(
        "名字與介紹",
        listOfNotNull(
            FieldSpec.Text("nickname", "名字", hint = if (ident.main) "首頁、茶話、名片上的名字" else "這個身份的名字", required = true), FieldSpec.Text("signature", "簽名", hint = if (ident.main) "照你寫的樣子顯示，不會改字" else "空白就和平常的簽名一樣"),
            FieldSpec.Text("herCall", "霖蘅怎麼叫你"), if (ident.main) FieldSpec.Text("appCall", "App 怎麼叫你", hint = "空白就用名字") else null,
            FieldSpec.Text("pronoun", "稱呼", hint = "她、他、TA，或任何你喜歡的字"), FieldSpec.Text("bio", "一句介紹", multiline = true), FieldSpec.ColorPick("color", "代表色", IDENT_COLORS),
        ),
        mapOf("nickname" to ident.name, "signature" to ident.sign, "herCall" to ident.call, "appCall" to raw.appCall, "pronoun" to ident.pronoun, "bio" to ident.bio, "color" to ident.color),
        onDismiss = { names = false }, icon = "edit", isNew = false,
        note = if (ident.main) "" else "這是你的另一個名字，不是另一個人。拿掉它，貼文和紀錄都還在。",
        onSave = { v ->
            val i = ident.copy(name = v.str("nickname").trim(), sign = v.str("signature").trim(), call = v.str("herCall").trim().ifBlank { v.str("nickname").trim() }, pronoun = v.str("pronoun").trim(), bio = v.str("bio").trim(), color = v.str("color").ifBlank { ident.color })
            val call = v.str("appCall").trim()
            vm.exec { saveIdent(i); if (i.main) database.playerStateDao().getPlayer()?.let { save(it.copy(appCall = call)) } }
            LifaMessenger.banner("收好了：${i.name}", "身份", "check"); null
        },
        onDelete = if (ident.main) null else ({ val id = ident.id; view = ""; vm.exec { dropIdent(id) } }),
    )
    if (newIdent) CrudSheet(
        "多一個身份",
        listOf(
            FieldSpec.Text("name", "名字", required = true), FieldSpec.Picture("pic", "頭像"), FieldSpec.Text("call", "霖蘅怎麼叫你", hint = "空白就用名字"), FieldSpec.Text("pronoun", "稱呼"), FieldSpec.Text("bio", "一句介紹", multiline = true),
            FieldSpec.ColorPick("color", "代表色", IDENT_COLORS), FieldSpec.Pick("oc", "是哪一個角色", listOf(Option("", "不對應角色")) + ocs.map { Option(it.id, it.name) }, hint = "選了之後，沒放頭像就用那張角色卡的圖"),
        ),
        mapOf("name" to "", "pic" to "", "call" to "", "pronoun" to "", "bio" to "", "color" to IDENT_COLORS[who.all.size % IDENT_COLORS.size], "oc" to ""),
        onDismiss = { newIdent = false }, icon = "person", note = "同一個你，換一個名字、頭像和聲音。鈴錢、任務和紀錄都是共用的。",
        onSave = { v ->
            val i = Ident(TimeUtil.newId("id"), v.str("name").trim(), v.str("pic"), color = v.str("color").ifBlank { IDENT_COLORS[0] }, pronoun = v.str("pronoun").trim(), bio = v.str("bio").trim(), call = v.str("call").trim(), oc = v.str("oc"))
            vm.exec { saveIdent(i) }; view = i.id
            LifaMessenger.banner("你好，${i.name}", "身份", "sparkle"); null
        },
    )
    editLook?.let { l ->
        val isNew = looks.none { it.id == l.id }
        CrudSheet(
            if (isNew) "存一個樣子" else "編輯樣子",
            listOf(
                FieldSpec.Picture("pic", "這個樣子的頭像"), FieldSpec.Text("title", "叫什麼", required = true, placeholder = "例如：月亮上的我"), FieldSpec.Text("tag", "稱呼"),
                FieldSpec.Pick("gi", "今日形象", listOf(Option("", "不指定")) + images.map { Option(it.id, it.name) }),
                FieldSpec.Text("temper", "氣質", placeholder = "安靜、俐落、軟軟的……"), FieldSpec.Text("hair", "頭髮"), FieldSpec.Text("outfit", "穿著"), FieldSpec.ColorPick("color", "顏色"), FieldSpec.Text("body", "想提醒自己的話", multiline = true),
            ),
            mapOf("pic" to l.images.firstOrNull().orEmpty(), "title" to l.title, "tag" to l.tag, "gi" to l.d("gi"), "temper" to l.d("temper"), "hair" to l.d("hair"), "outfit" to l.d("outfit"), "color" to l.d("color").ifBlank { "#F6C1D0" }, "body" to l.body),
            onDismiss = { editLook = null }, icon = "shirt", isNew = isNew,
            onSave = { v -> vm.save(l.copy(title = v.str("title").trim(), tag = v.str("tag").trim(), body = v.str("body"), images = listOf(v.str("pic")).filter { it.isNotBlank() }).with("gi" to v.str("gi"), "temper" to v.str("temper"), "hair" to v.str("hair"), "outfit" to v.str("outfit"), "color" to v.str("color")), v.str("title").trim()); null },
            onDelete = if (isNew) null else ({ vm.delete(l) }),
        )
    }
    openPast?.let { r ->
        StageOverlay({ openPast = null }) {
            Column(Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFFFFFDF4)).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Portrait(r.images.firstOrNull().orEmpty(), size = 250.dp, shape = RoundedCornerShape(10.dp), background = p.surface2) { LifaIcon("person", null, size = 120.dp) }
                Text(r.title, style = MaterialTheme.typography.titleLarge, color = Color(0xFF5B4636), modifier = Modifier.padding(top = 10.dp))
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("換回這張", { vm.changeAvatar(r.images.firstOrNull().orEmpty(), r.d("who")); vm.delete(r); openPast = null }, kind = ButtonKind.LEAF, icon = "refresh")
                    NookButton("不留了", { vm.delete(r); openPast = null }, kind = ButtonKind.GHOST, icon = "x")
                }
            }
        }
    }
    cropCover?.let { u -> CropDialog(u, 2.1f, false, { r -> vm.exec { save(raw.copy(cover = r)) }; cropCover = null }, { cropCover = null }) }
    if (card) CardStage(vm, player, title) { card = false }
}

private val IDENT_COLORS = listOf("#F49AB5", "#8B9DF2", "#3CC7B5", "#F5A44C", "#77C35B", "#B39CE6", "#5EB9E8", "#EF6F61", "#C98F4E", "#F2B23A")

/** 我的每一個身份排成一列，點了看那一張；最後面可以再加。 */
@Composable
private fun IdentRow(who: Who, now: Ident, onPick: (Ident) -> Unit, onAdd: () -> Unit) {
    val p = LifaTheme.colors
    Row(Modifier.fillMaxWidth().sideScroll(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        who.all.forEach { i ->
            val on = i.id == now.id
            val f = app.everley.lifaos.ui.screens.tea.faceOf(i)
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(if (on) p.mix(f.color, 0.42f) else p.surface).then(if (on) Modifier.border(3.dp, p.sel2, RoundedCornerShape(50)) else Modifier)
                    .clickable(role = androidx.compose.ui.semantics.Role.Tab) { SoundFx.step(who.all.indexOf(i) + 2); onPick(i) }.padding(start = 5.dp, end = 16.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                app.everley.lifaos.ui.screens.tea.FaceDot(f, 38.dp)
                Text(i.name, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 8.dp))
            }
        }
        Box(Modifier.size(46.dp).clip(CircleShape).background(p.surface).clickable(role = androidx.compose.ui.semantics.Role.Button) { SoundFx.play(Cue.SHEET_UP); onAdd() }, contentAlignment = Alignment.Center) { LifaIcon("plus", "多一個身份", size = 20.dp, tint = p.ink2) }
    }
}

/** 這個身份說話的聲音：六種挑一種，點了就說給你聽。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoicePick(vm: LifaViewModel, i: Ident) {
    val p = LifaTheme.colors
    val lines = listOf("今天也慢慢來。", "我在這裡喔。", "欸，你聽，是這個聲音。", "先喝一口水吧。")
    LifaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            app.everley.lifaos.ui.screens.tea.FaceDot(app.everley.lifaos.ui.screens.tea.faceOf(i), 36.dp)
            Text("${i.name} 的聲音", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 10.dp).weight(1f))
            Text("點一下就會說話", style = MaterialTheme.typography.labelSmall, color = p.ink3)
        }
        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            app.everley.lifaos.audio.Voices.mineAll.forEach { (id, n) ->
                Chip(n, i.voice == id, { app.everley.lifaos.audio.Voices.say("@v:$id", lines.random(), 12, from = 60); if (i.voice != id) vm.exec { saveIdent(i.copy(voice = id)) } })
            }
        }
    }
}

/** 換上這個樣子：稱呼、形象、頭像一起換。 */
private fun wear(vm: LifaViewModel, player: PlayerStateEntity, l: RecordEntity) {
    val pic = l.images.firstOrNull().orEmpty()
    vm.exec {
        if (pic.isNotBlank() && player.avatar.isNotBlank() && pic != player.avatar && database.recordDao().getKind(Rec.LOOK).none { it.images.firstOrNull() == player.avatar })
            save(RecordEntity(TimeUtil.newId("rc"), Rec.PAST, title = player.nickname, images = listOf(player.avatar), at = TimeUtil.nowIso()))
        save(player.copy(lookId = l.id, pronoun = l.tag.ifBlank { player.pronoun }, genderImageId = l.d("gi").ifBlank { player.genderImageId }, avatar = pic.ifBlank { player.avatar }))
    }
    LifaMessenger.banner("今天是「${l.title}」", "今天的我", "shirt")
}

/** 換頭像：相簿、內建圖案、頭像框。 */
@Composable
fun AvatarSheet(player: PlayerStateEntity, onDismiss: () -> Unit, onPick: (String) -> Unit, onFrame: (String) -> Unit) {
    val p = LifaTheme.colors
    var crop by remember { mutableStateOf<Uri?>(null) }
    var color by rememberSaveable { mutableStateOf(EMBLEM_COLORS.first()) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) crop = it }
    val shoot = app.everley.lifaos.ui.components.rememberPhotoShot(round = true) { onPick(it) }
    TeaSheet(onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            MeAvatar(player, 128.dp)
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("從相簿選", { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "image", big = true)
                NookButton("拍一張", { shoot() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "camera", big = true)
            }
            Text("或者用小圖案", style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp))
            Row(Modifier.fillMaxWidth().sideScroll(), horizontalArrangement = Arrangement.spacedBy(9.dp)) { EMBLEM_COLORS.forEach { c -> Box(Modifier.size(34.dp).clip(CircleShape).background(hexColor(c)).border(if (c == color) 3.dp else 1.dp, if (c == color) p.sel2 else p.line2, CircleShape).clickable { color = c }) } }
            EMBLEMS.chunked(6).forEach { row -> Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) { row.forEach { e -> Portrait("emblem:$e:$color", Modifier.clip(CircleShape).clickable { SoundFx.play(Cue.PICK); onPick("emblem:$e:$color") }, size = 48.dp, background = p.surface) {} }; repeat(6 - row.size) { Spacer(Modifier.size(48.dp)) } } }
            Text("頭像框", style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp))
            Row(Modifier.fillMaxWidth().sideScroll(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AVATAR_FRAMES.forEach { f ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (f.id == player.avatarFrame) p.sel else Color.Transparent).clickable { SoundFx.play(Cue.PICK); onFrame(f.id) }.padding(8.dp)) {
                        MeAvatar(player, 62.dp, frame = f.id); Text(f.name, style = MaterialTheme.typography.labelSmall, color = if (f.id == player.avatarFrame) p.onStar else p.ink2, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            if (player.avatar.isNotBlank()) NookButton("用名字的第一個字就好", { onPick("") }, Modifier.padding(top = 10.dp), kind = ButtonKind.GHOST)
        }
    }
    crop?.let { u -> CropDialog(u, 1f, true, { onPick(it); crop = null }, { crop = null }) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusSheet(player: PlayerStateEntity, onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
    val p = LifaTheme.colors
    var t by rememberSaveable { mutableStateOf(statusOf(player)) }
    var h by rememberSaveable { mutableStateOf(24) }
    TeaSheet(onDismiss) {
        Text("現在的狀態", style = MaterialTheme.typography.titleLarge, color = p.ink)
        TeaField(t, { t = it.take(24) }, "例如：在畫畫", Modifier.fillMaxWidth().padding(vertical = 10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { STATUS_IDEAS.forEach { s -> Chip(s, t == s, { t = s }) } }
        Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(1 to "1 小時", 4 to "4 小時", 24 to "一天").forEach { (k, n) -> Chip(n, h == k, { h = k }) } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (statusOf(player).isNotBlank()) NookButton("拿掉", { onSave("", 0) }, Modifier.weight(1f), kind = ButtonKind.SOFT)
            NookButton("放上去", { onSave(t.trim(), h) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check")
        }
    }
}

/** 名片：給自己看的、給別人看的，都能存成圖片。 */
@Composable
private fun CardStage(vm: LifaViewModel, player: PlayerStateEntity, title: String, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapper = rememberSnapper()
    val metas = vm.rows("rec_meta") { it.recordDao().observeKind("meta") }
    val tulpas = vm.rows("tulpas") { it.tulpaDao().observeAll() }
    val stamps = vm.rows("loginStamps") { it.loginStampDao().observeAll() }
    val skills by vm.skills.collectAsStateWithLifecycle()
    val c = metas.firstOrNull { it.id == ME_CARD } ?: RecordEntity(ME_CARD, "meta")
    var pub by rememberSaveable { mutableStateOf(false) }
    var edit by remember { mutableStateOf(false) }
    StageOverlay(onClose) {
        SegTabs(listOf(ChipOption("me", "給自己"), ChipOption("pub", "給別人看")), if (pub) "pub" else "me", { pub = it == "pub" }, Modifier.width(320.dp))
        Spacer(Modifier.height(14.dp))
        val ink = Color(0xFF5B4636); val soft = Color(0xFF86725E)
        Column(Modifier.snap(snapper).width(320.dp).background(hexColor(c.d("color").ifBlank { "#CDEBE4" })).padding(12.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0xFFFFFDF4))) {
                Box { Pic(player.cover.ifBlank { "art:meadow" }, Modifier.fillMaxWidth().aspectRatio(2.6f), edge = 820); Box(Modifier.align(Alignment.BottomStart).offset(x = 18.dp, y = 40.dp).clip(CircleShape).background(Color(0xFFFFFDF4)).padding(4.dp)) { MeAvatar(player, 84.dp) } }
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 46.dp, bottom = 20.dp)) {
                    Text(if (pub) c.d("name").ifBlank { player.nickname } else player.nickname, style = MaterialTheme.typography.headlineMedium, color = ink)
                    if (player.signature.isNotBlank()) Text(player.signature, style = MaterialTheme.typography.titleSmall, color = soft)
                    Text((if (pub) c.d("line") else player.bio).ifBlank { player.bio }.ifBlank { "很高興認識你。" }, style = MaterialTheme.typography.bodyMedium, color = ink, modifier = Modifier.padding(top = 10.dp))
                    if (pub) {
                        val open = c.d("open").ifBlank { "open" }
                        Row(Modifier.padding(top = 12.dp).clip(RoundedCornerShape(50)).background(Color(if (open == "open") 0xFFD8EFC2 else if (open == "queue") 0xFFFFE9A8 else 0xFFEFE6D2)).padding(horizontal = 12.dp, vertical = 6.dp)) { Text(when (open) { "open" -> "委託開放中"; "queue" -> "委託排隊中"; "none" -> "Hello"; else -> "委託暫停" }, style = MaterialTheme.typography.labelLarge, color = ink) }
                        c.d("style").lines().filter { it.isNotBlank() }.takeIf { it.isNotEmpty() }?.let { l -> Text(l.joinToString("・"), style = MaterialTheme.typography.bodyMedium, color = ink, modifier = Modifier.padding(top = 10.dp)) }
                        c.d("links").lines().filter { it.isNotBlank() }.forEach { l -> Text(l, style = MaterialTheme.typography.bodySmall, color = soft, modifier = Modifier.padding(top = 4.dp)) }
                    } else {
                        val her = tulpas.firstOrNull { app.everley.lifaos.ui.screens.tulpa.RainneDay.isRainne(it.name) }
                        val best = skills.sortedByDescending { it.level }.take(3)
                        listOfNotNull(if (player.pronoun.isNotBlank()) "稱呼" to player.pronoun else null, if (title.isNotBlank()) "稱號" to title else null, "登島" to "${stamps.size} 天", "拿手" to best.joinToString("、") { it.name }, her?.let { "一起生活的人" to it.name.substringBefore(' ') }).forEach { (k, v) -> Row(Modifier.padding(top = 8.dp)) { Text(k, style = MaterialTheme.typography.labelLarge, color = soft, modifier = Modifier.width(92.dp)); Text(v, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = ink) } }
                    }
                }
            }
        }
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton(if (pub) "編輯內容" else "換底色", { edit = true }, kind = ButtonKind.SOFT, icon = "edit")
            NookButton("存成圖", { scope.launch { snapper.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "名片_${player.nickname}"), "image/png", "名片") } } }, kind = ButtonKind.STAR, icon = "send")
        }
    }
    if (edit) CrudSheet(
        "給別人看的名片",
        listOf(
            FieldSpec.Text("name", "名片上的名字", hint = "空白就用暱稱"), FieldSpec.Text("line", "一句話", multiline = true), FieldSpec.Pick("open", "接案狀態", listOf(Option("open", "開放中"), Option("queue", "排隊中"), Option("pause", "暫停"), Option("none", "不顯示"))),
            FieldSpec.Lines("style", "擅長的類型"), FieldSpec.Lines("links", "聯絡方式", hint = "一行一個。只放你願意公開的"), FieldSpec.ColorPick("color", "底色"),
        ),
        mapOf("name" to c.d("name"), "line" to c.d("line"), "open" to c.d("open").ifBlank { "open" }, "style" to c.d("style").lines().filter { it.isNotBlank() }, "links" to c.d("links").lines().filter { it.isNotBlank() }, "color" to c.d("color").ifBlank { "#CDEBE4" }),
        onDismiss = { edit = false }, icon = "cards", isNew = false,
        onSave = { v -> vm.save(c.with("name" to v.str("name").trim(), "line" to v.str("line").trim(), "open" to v.str("open"), "style" to v.list("style").joinToString("\n"), "links" to v.list("links").joinToString("\n"), "color" to v.str("color"))); null },
    )
}
