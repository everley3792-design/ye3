// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/OverrideParts.kt
package app.everley.lifaos.ui.screens.manifest

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.OverrideBook
import app.everley.lifaos.data.local.entity.RealityOverrideEntity
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.OverrideMath
import app.everley.lifaos.data.repository.todoAdd
import app.everley.lifaos.data.repository.todoDone
import app.everley.lifaos.ui.art.SealArt
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.HoldOrb
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.QuickItem
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.Sparkles
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.quickHold
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.tea.TextEditSheet
import app.everley.lifaos.ui.screens.tea.VoicePill
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay

/** 自己錄的那句話存成「voice:檔名#秒數」。 */
internal val RealityOverrideEntity.voiceRef: String get() = voice.substringBefore('#')
internal val RealityOverrideEntity.voiceSec: Int get() = voice.substringAfter('#', "0").toIntOrNull() ?: 0

/** 組合裡有哪幾格（還在、沒收起來的）。 */
internal fun OverrideRoom.cellsOf(c: RecordEntity): List<RealityOverrideEntity> = c.d("ids").split(',').mapNotNull { id -> all.firstOrNull { it.id == id && !it.archived } }

/** 天快亮的那種顏色：上面偏紫，下面偏水藍。 */
@Composable
internal fun dawn(): Brush {
    val p = LifaTheme.colors
    return Brush.verticalGradient(listOf(p.mix(p.indigo, if (p.isDark) 0.40f else 0.34f), p.mix(p.ice, if (p.isDark) 0.30f else 0.44f), p.mix(p.mint, 0.24f)))
}

/** 那句話：字大一點、置中，斷行的地方讓它自己排得好看。 */
@Composable
internal fun BigLine(text: String, modifier: Modifier = Modifier, big: Boolean = true) {
    val style = if (big) MaterialTheme.typography.headlineMedium.copy(lineHeight = 40.sp) else MaterialTheme.typography.headlineSmall.copy(lineHeight = 34.sp)
    Text(text, style = style.copy(lineBreak = LineBreak.Heading), color = LifaTheme.colors.ink, textAlign = TextAlign.Center, modifier = modifier.fillMaxWidth())
}

@Composable
internal fun GlassPill(text: String, icon: String? = null, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val p = LifaTheme.colors
    Row(
        modifier.defaultMinSize(minHeight = 42.dp).clip(RoundedCornerShape(50)).background(p.surface.copy(alpha = if (p.isDark) 0.5f else 0.62f)).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { LifaIcon(icon, null, size = 24.dp); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1)
    }
}

/** 蓋好的章和「這是第幾天」。剛寫完的那一次，章會從上面落下來。 */
@Composable
internal fun SealedMark(n: Int, just: Boolean, modifier: Modifier = Modifier, size: Int = 128) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion.enabled
    val k = remember { Animatable(if (just && motion) 2.1f else 1f) }
    LaunchedEffect(Unit) { k.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 330f)) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size((size + 50).dp), contentAlignment = Alignment.Center) {
            if (just && motion) Sparkles(Modifier.fillMaxSize())
            SealArt(size.dp, Modifier.graphicsLayer { scaleX = k.value; scaleY = k.value; alpha = (2.4f - k.value).coerceIn(0f, 1f) })
        }
        Text(if (n <= 1) "寫進現實了" else "寫進現實，第 $n 天", style = MaterialTheme.typography.titleLarge, color = p.ink)
    }
}

/** 今天這一格：一句話、一顆按住的圓鈕。寫完就是章，和「這是第幾天」。 */
@Composable
internal fun TodayCell(room: OverrideRoom, o: RealityOverrideEntity, onNext: () -> Unit, onOpen: () -> Unit) {
    val p = LifaTheme.colors
    var old by rememberSaveable(o.id) { mutableStateOf(false) }
    var just by remember(o.id) { mutableStateOf(false) }
    val done = room.written(o)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(dawn()).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            GlassPill(room.domain(o)?.name.orEmpty().ifBlank { "現實覆寫" }, room.domain(o)?.icon ?: "wand", Modifier.weight(1f, fill = false).padding(end = 10.dp))
            GlassPill("換一格", onClick = onNext)
        }
        BigLine(OverrideMath.headline(o), Modifier.padding(top = 14.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = onOpen).padding(horizontal = 8.dp, vertical = 6.dp))
        if (o.story3d.isNotBlank()) {
            Text(
                if (old) "以前：${o.story3d}" else "舊故事收起來了・點一下看", style = MaterialTheme.typography.bodyMedium, color = if (old) p.ink3 else p.ink2, textAlign = TextAlign.Center,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { SoundFx.play(Cue.FLIP); old = !old }.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        if (o.voiceRef.isNotBlank()) Box(Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).background(p.surface.copy(alpha = 0.6f))) { VoicePill(o.voiceRef, o.voiceSec, p.indigo) }
        AnimatedContent(done, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) }, label = "sealed", modifier = Modifier.padding(top = 12.dp)) { on ->
            if (on) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SealedMark(room.track(o.id).days.size, just)
                Row(Modifier.padding(top = 12.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPill("打開看", "eye", onClick = onOpen)
                    GlassPill("收一件證據", "sparkle") { room.scope.open("evidence/new:${o.id}") }
                }
            } else HoldOrb(if (app.everley.lifaos.ui.i18n.Lang.en) "Hold to\nmake it real" else "按住\n寫進現實", { just = true; room.vm.writeDown(o) }, Modifier.padding(bottom = 8.dp), size = 188.dp)
        }
    }
}

/** 三件不用花錢的小事：按「＋」放進今天，做完在這裡或首頁打勾都可以。 */
@Composable
internal fun ActsCard(room: OverrideRoom, o: RealityOverrideEntity) {
    val vm = room.vm
    val p = LifaTheme.colors
    var turn by rememberSaveable(o.id) { mutableIntStateOf(0) }
    var more by rememberSaveable(o.id) { mutableStateOf(false) }
    var write by remember { mutableStateOf(false) }
    val mine = room.todos.filter { it.refId == o.id && (if (it.state == "done") TimeUtil.nightOf(it.until) == room.night else it.d("day") == room.night.toString()) }.sortedBy { it.at }
    val ideas = OverrideMath.acts(o, room.cells[o.id], turn, room.night).filter { a -> mine.none { it.title == a.text } }.take(if (more) 3 else (3 - mine.size).coerceAtLeast(0))
    fun put(a: OverrideBook.Act) { SoundFx.play(Cue.DROP); vm.exec { todoAdd(a.text, a.icon, refId = o.id) } }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(p.mix(p.leaf, if (p.isDark) 0.24f else 0.17f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("已經是真的話，今天會順手做什麼？", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 8.dp, top = 2.dp))
        mine.forEach { t ->
            val fin = t.state == "done"
            ActRow(t.tag.ifBlank { "check" }, t.title, fin, listOf(QuickItem("今天不放了", "x", p.coral) { vm.delete(t) })) { TickRing(fin, t.title) { SoundFx.play(if (fin) Cue.UNCHECK else Cue.CHECK); vm.act("順手做好了", "check") { todoDone(t.id) } } }
        }
        ideas.forEach { a ->
            ActRow(a.icon, a.text, false, emptyList()) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(p.mint).clickable(role = Role.Button) { put(a) }.semantics { contentDescription = "把「${a.text}」放進今天" }, contentAlignment = Alignment.Center) { LifaIcon("plus", null, size = 20.dp, tint = p.onMint) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            NookButton(if (ideas.isEmpty()) "再想三件" else "換三件", { SoundFx.play(Cue.TURN); if (ideas.isEmpty()) more = true; turn++ }, kind = ButtonKind.GHOST, icon = "refresh", small = true)
            NookButton("自己寫一件", { write = true }, kind = ButtonKind.GHOST, icon = "edit", small = true)
        }
    }
    if (write) TextEditSheet("已經是真的話，今天會……", "", "放進今天", { write = false }, lines = 1) { t ->
        val a = "check|${t.trim()}"
        vm.exec { save(o.copy(acts = (listOf(a) + o.acts).distinct(), updatedAt = TimeUtil.nowIso())); todoAdd(t, "check", refId = o.id) }
        SoundFx.play(Cue.DROP); write = false
    }
}

@Composable
private fun ActRow(icon: String, text: String, done: Boolean, menu: List<QuickItem>, end: @Composable RowScope.() -> Unit) {
    val p = LifaTheme.colors
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 58.dp).clip(RoundedCornerShape(29.dp)).background(p.surface).then(if (menu.isNotEmpty()) Modifier.quickHold(text, menu) else Modifier).padding(start = 16.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LifaIcon(icon, null, Modifier.graphicsLayer { alpha = if (done) 0.45f else 1f }, size = 30.dp)
        Spacer(Modifier.width(13.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = if (done) p.ink3 else p.ink, textDecoration = if (done) TextDecoration.LineThrough else null, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        end()
    }
}

/** 打勾的圈：空的是還沒，綠的是做好了。 */
@Composable
fun TickRing(done: Boolean, label: String, size: Int = 44, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val pop = remember { Animatable(1f) }
    LaunchedEffect(done) { if (done) { pop.snapTo(0.72f); pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 520f)) } }
    Box(
        Modifier.size(size.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }.clip(CircleShape).background(if (done) p.leaf else p.cream2).then(if (done) Modifier else Modifier.border(3.dp, p.line2, CircleShape))
            .clickable(role = Role.Checkbox, onClick = onClick).semantics { contentDescription = if (done) "$label，做好了，點一下取消" else "$label，打勾" },
        contentAlignment = Alignment.Center,
    ) { if (done) LifaIcon("check", null, size = (size * 0.48f).dp, tint = Color.White) }
}

// ───────────────────────────── 組合 ─────────────────────────────

@Composable
internal fun ComboRow(room: OverrideRoom, combos: List<RecordEntity>, onRun: (RecordEntity) -> Unit, onEdit: (RecordEntity) -> Unit, onNew: () -> Unit) {
    val p = LifaTheme.colors
    Column {
        SectionHeader("一次走一組")
        Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            combos.forEach { c ->
                val cells = room.cellsOf(c)
                val n = cells.count(room::written)
                Row(
                    Modifier.defaultMinSize(minHeight = 66.dp).clip(RoundedCornerShape(33.dp)).background(if (cells.isNotEmpty() && n == cells.size) p.mix(p.indigo, 0.18f) else p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); if (cells.isEmpty()) onEdit(c) else onRun(c) }
                        .quickHold(c.title, listOf(QuickItem("改這一組", "edit", p.ice) { onEdit(c) }, QuickItem("拿掉", "x", p.coral) { room.vm.delete(c) }), common = false).padding(start = 12.dp, end = 20.dp, top = 9.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(p.mix(p.indigo, 0.18f)), contentAlignment = Alignment.Center) { LifaIcon(c.tag.ifBlank { "sparkle" }, null, size = 30.dp) }
                    Spacer(Modifier.width(11.dp))
                    Column {
                        Text(c.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Text(when { cells.isEmpty() -> "還是空的"; n == cells.size -> "今天都寫好了"; n > 0 -> "$n／${cells.size} 格"; else -> "${cells.size} 格" }, style = MaterialTheme.typography.labelMedium, color = p.ink2)
                    }
                }
            }
            Box(Modifier.size(66.dp).clip(CircleShape).background(p.surface.copy(alpha = 0.6f)).clickable(role = Role.Button, onClick = onNew).semantics { contentDescription = "新的組合" }, contentAlignment = Alignment.Center) { LifaIcon("plus", null, size = 22.dp, tint = p.ink2) }
        }
    }
}

@Composable
internal fun ComboEditor(room: OverrideRoom, c: RecordEntity, new: Boolean, onClose: () -> Unit) {
    val order = room.domains.associate { it.id to it.sortOrder }
    CrudSheet(
        title = if (new) "新的組合" else "改這一組", icon = "sparkle", isNew = new, onDismiss = onClose, note = "會照你點的順序走。",
        fields = listOf(
            FieldSpec.Text("title", "叫什麼", required = true, placeholder = "例如：洗澡的時候"), FieldSpec.Pick("tag", "圖示", Opts.icons),
            FieldSpec.Chips("ids", "放哪幾格", room.all.filter { !it.archived }.sortedWith(compareBy({ order[it.domainId] ?: 99 }, { it.sortOrder })).map { Option(it.id, it.label) }),
        ),
        initial = mapOf("title" to c.title, "tag" to c.tag, "ids" to room.cellsOf(c).map { it.id }),
        onSave = { v ->
            if (v.list("ids").isEmpty()) return@CrudSheet "至少放一格"
            room.vm.save(c.with("ids" to v.list("ids").joinToString(",")).copy(title = v.str("title").trim(), tag = v.str("tag").ifBlank { "sparkle" }, updatedAt = TimeUtil.nowIso()), v.str("title").trim()); null
        },
        onDelete = if (new) null else ({ room.vm.delete(c) }),
    )
}

/** 一組走一遍：一格一個畫面，按住三秒就到下一格；中間想停就停，寫過的都算。 */
@Composable
internal fun ComboRun(room: OverrideRoom, c: RecordEntity, onClose: () -> Unit) {
    val list = remember(c.id) { room.cellsOf(c) }
    if (list.isEmpty()) { LaunchedEffect(Unit) { onClose() }; return }
    val vm = room.vm
    val p = LifaTheme.colors
    var at by rememberSaveable(c.id) { mutableIntStateOf(list.indexOfFirst { !room.written(it) }.coerceAtLeast(0)) }
    var day by remember(at) { mutableIntStateOf(0) }
    var sealed by remember { mutableStateOf(setOf<Int>()) }
    LaunchedEffect(at, day) { if (day > 0) { delay(1500); at++ } }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        app.everley.lifaos.ui.components.BarsTone(p.isDark)
        app.everley.lifaos.ui.components.HoldPopups()
        BackHandler { onClose() }
        Box(Modifier.fillMaxSize().background(p.surface).background(dawn())) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    GlassPill(c.title, c.tag.ifBlank { "sparkle" })
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { list.forEachIndexed { i, _ -> Box(Modifier.size(if (i == at) 22.dp else 11.dp, 11.dp).clip(CircleShape).background(if (i < at) p.indigo else if (i == at) p.star else p.surface.copy(alpha = 0.7f))) } }
                    Spacer(Modifier.width(12.dp))
                    app.everley.lifaos.ui.components.IconCircleButton("x", "先到這裡", onClose, background = p.surface.copy(alpha = 0.7f))
                }
                AnimatedContent(
                    at, Modifier.weight(1f).fillMaxWidth(), label = "cell",
                    transitionSpec = { (slideInHorizontally(spring(dampingRatio = 0.86f, stiffness = 260f)) { it / 2 } + fadeIn(tween(260))) togetherWith (slideOutHorizontally(tween(240)) { -it / 2 } + fadeOut(tween(180))) },
                ) { i ->
                    val o = list.getOrNull(i)
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        if (o == null) {
                            SealArt(150.dp)
                            BigLine("這一組都在現實裡了。", Modifier.padding(top = 22.dp))
                            Text(list.joinToString("、") { it.label }, style = MaterialTheme.typography.bodyLarge, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp, start = 24.dp, end = 24.dp))
                            NookButton("好", onClose, Modifier.padding(top = 26.dp).width(220.dp), kind = ButtonKind.INDIGO, icon = "check", big = true)
                        } else {
                            LifaIcon(room.icon(o), null, size = 60.dp)
                            BigLine(OverrideMath.headline(o), Modifier.padding(top = 16.dp))
                            if (o.story4d.isNotBlank()) Text(o.story4d, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 27.sp), color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp, start = 14.dp, end = 14.dp))
                            Spacer(Modifier.height(26.dp))
                            // 剛寫完的那一格先留在畫面上看一眼
                            if (i == at && day > 0) SealedMark(day, true)
                            else if (i == at) HoldOrb(if (app.everley.lifaos.ui.i18n.Lang.en) "Hold to\nmake it real" else "按住\n寫進現實", { sealed = sealed + i; vm.writeDown(o) { day = it.coerceAtLeast(1) } }, size = 196.dp)
                            else if (i in sealed) SealArt(128.dp, Modifier.padding(25.dp))
                            else Spacer(Modifier.height(196.dp))
                        }
                    }
                }
                if (at < list.size) Text(
                    if (day > 0) " " else "先跳過這格", style = MaterialTheme.typography.labelLarge, color = p.ink2,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(enabled = day == 0, role = Role.Button) { SoundFx.play(Cue.TURN); at++ }.padding(horizontal = 22.dp, vertical = 14.dp),
                )
            }
        }
    }
}
