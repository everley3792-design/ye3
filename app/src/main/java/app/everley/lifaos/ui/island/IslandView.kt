package app.everley.lifaos.ui.island

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.CritterCatalog
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.repository.IslandFind
import app.everley.lifaos.data.repository.catchCritter
import app.everley.lifaos.data.repository.chatNpc
import app.everley.lifaos.data.repository.islandFind
import app.everley.lifaos.data.repository.islandMask
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.navigation.AppRegistry
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.navigation.Hubs
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** 島的狀態放在記憶體裡：離開首頁再回來，大家還在原本的地方。 */
object IslandHolder { val sim = IslandSim() }

private class Item(val slot: Int, val x: Float, val y: Float)

private fun mul(a: Color, b: Color) = Color(a.red * b.red, a.green * b.green, a.blue * b.blue, a.alpha)

/** 依時刻慢慢變化的光線：清晨微粉、白天原色、黃昏偏橘、夜晚藍紫。 */
private fun lightAt(h: Float): Color {
    val stops = listOf(0f to Color(0xFF7C86C9), 4.8f to Color(0xFF7C86C9), 6.2f to Color(0xFFFFDCCB), 8f to Color.White, 16.2f to Color.White, 17.6f to Color(0xFFFFCFAE), 18.6f to Color(0xFFC79ABF), 19.5f to Color(0xFF7C86C9), 24f to Color(0xFF7C86C9))
    for (i in 1 until stops.size) if (h <= stops[i].first) { val (a, ca) = stops[i - 1]; val (b, cb) = stops[i]; return lerp(ca, cb, (h - a) / (b - a)) }
    return stops.last().second
}

private fun skyAt(h: Float): Pair<Color, Color> {
    val stops = listOf(
        Triple(0f, Color(0xFF262A56), Color(0xFF515A9E)), Triple(4.8f, Color(0xFF2E3366), Color(0xFF6A6FB0)), Triple(6.2f, Color(0xFFF7B7B2), Color(0xFFFFE9C7)), Triple(8f, Color(0xFF8ED7F4), Color(0xFFDDF6FB)),
        Triple(16.2f, Color(0xFF8ED7F4), Color(0xFFE4F7F6)), Triple(17.6f, Color(0xFFF79B7F), Color(0xFFFFD99E)), Triple(18.6f, Color(0xFF7E69A8), Color(0xFFF2A48F)), Triple(19.5f, Color(0xFF2E3366), Color(0xFF6A6FB0)), Triple(24f, Color(0xFF262A56), Color(0xFF515A9E)),
    )
    for (i in 1 until stops.size) if (h <= stops[i].first) { val a = stops[i - 1]; val b = stops[i]; val f = (h - a.first) / (b.first - a.first); return lerp(a.second, b.second, f) to lerp(a.third, b.third, f) }
    return stops.last().second to stops.last().third
}

private val HUB_OF_PLACE = setOf("adventure", "market", "workshop", "growth", "manifest", "life", "letters", "haven", "museum")

/**
 * 活的小島。拖曳看風景、點地面走過去、點建築走進去；
 * 點居民聊天、點樹搖一搖、撿貝殼、抓蟲、點水邊釣魚。
 * [onEnter] 收到（收納區或 App id、門口在螢幕上的位置）。
 */
@Composable
fun IslandView(scope: AppScope, full: Boolean, modifier: Modifier = Modifier, onEnter: (String, Offset) -> Unit, overlay: @Composable BoxScope.() -> Unit = {}) {
    val vm = scope.vm
    val ctx = LocalContext.current
    val p = LifaTheme.colors
    val motion = LifaTheme.motion.enabled
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val badges by vm.badges.collectAsStateWithLifecycle()
    val npcs = vm.rows("mailNpcs") { it.mailNpcDao().observeAll() }
    val pets = vm.rows("pets") { it.petDao().observeAll() }
    val sim = remember { IslandHolder.sim }
    var pack by remember { mutableStateOf(IslandArt.current) }
    var frame by remember { mutableLongStateOf(0L) }
    var viewH by remember { mutableStateOf(1f) }
    var viewW by remember { mutableStateOf(1f) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var dragUntil by remember { mutableLongStateOf(0L) }
    var caught by remember { mutableStateOf<IslandFind?>(null) }
    var fishing by remember { mutableStateOf<String?>(null) }
    val vh = if (full) IslandArt.H else 900f
    val y0 = if (full) 0f else 50f

    val nowT = LocalDateTime.now()
    val hour = nowT.hour + nowT.minute / 60f
    val night = hour < 5.6f || hour >= 18.4f
    val season = TimeUtil.seasonOf().id
    val xmas = nowT.monthValue == 12 && nowT.dayOfMonth in 1..31
    val look = Look.of(player.stats)

    LaunchedEffect(season, night, xmas) { pack = IslandArt.pack(ctx, season, night, xmas) }
    LaunchedEffect(look) {
        val sheet = IslandArt.player(look)
        val old = sim.player
        sim.player = Actor("me", player.nickname, sheet, old?.x ?: 1400f, old?.y ?: 712f).also { it.face = old?.face ?: 1f }
        frame++
    }
    LaunchedEffect(npcs.size, pets.size, night) {
        val want = Residents.all.filter { r -> (r.npcId.isEmpty() || npcs.any { it.id == r.npcId }) && (!night || r.nightOwl || (hour in 18f..22f)) }
        sim.actors.removeAll { a -> !a.pet && want.none { it.id == a.id } }
        want.filter { r -> sim.actors.none { it.id == r.id } }.forEach { r ->
            sim.actors += Actor(r.id, npcs.firstOrNull { it.id == r.npcId }?.name ?: r.name, IslandArt.resident(r.id), r.x, r.y, r.npcId)
        }
        var i = 0
        val coat = mapOf("cat" to listOf("#F0A860", "#5A5160"), "dog" to listOf("#E8C79A"), "rabbit" to listOf("#FFFFFF", "#C9A58A"), "other" to listOf("#C9B6A0"))
        val home = listOf(300f to 770f, 420f to 820f, 1300f to 760f, 240f to 800f, 640f to 790f, 1540f to 720f)
        pets.take(6).forEach { pet ->
            val kind = if (pet.species in coat) pet.species else "other"
            val list = coat.getValue(kind).take(if (pet.isGroup) 2 else 1)
            list.forEachIndexed { k, c ->
                val id = "pet_${pet.id}_$k"
                if (i < home.size && sim.actors.none { it.id == id }) sim.actors += Actor(id, pet.name, IslandArt.pet(kind, if (pet.isGroup) c else pet.colorHex.takeIf { it.length == 7 } ?: c), home[i].first, home[i].second, kind, true)
                i++
            }
        }
        frame++
    }
    if (motion) LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { ns ->
            // 約 30 格就很順，省一半電
            if (ns - last >= 30_000_000L) {
                val dt = if (last == 0L) 0.03f else ((ns - last) / 1e9f).coerceAtMost(0.06f)
                last = ns
                sim.update(dt, viewW / (viewH / vh), ns < dragUntil, LocalDateTime.now())
                frame = ns
            }
        }
    }

    val day = TimeUtil.todayKey()
    val items = remember(day) {
        val r = Random(day.hashCode())
        listOf(
            Item(6, 260f + r.nextInt(300), 912f + r.nextInt(16)), Item(7, 1300f + r.nextInt(320), 914f + r.nextInt(14)), Item(8, 1840f + r.nextInt(400), 908f + r.nextInt(16)),
            listOf(480f to 880f, 1330f to 860f, 1660f to 720f, 2300f to 620f, 90f to 590f, 1080f to 520f).random(r).let { Item(9, it.first, it.second) }, Item(10, 760f + r.nextInt(240), 940f),
        )
    }
    val mask = player.islandMask()
    val tm = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(fontSize = if (full) 13.sp else 11.sp)
    val labels = remember(labelStyle, p) { HashMap<String, TextLayoutResult>() }
    fun label(s: String) = labels.getOrPut(s) { tm.measure(s, labelStyle.copy(color = p.ink)) }
    val badgeStyle = labelStyle.copy(color = Color.White, fontSize = if (full) 11.sp else 9.5.sp)

    fun result(f: IslandFind?, x: Float, y: Float, who: String) {
        f ?: return
        SoundFx.play(Cue.COIN); Haptics.success(ctx)
        sim.player?.happy = 1.2f
        sim.burst(x, y - 20f, listOf(0xFFFFE07A, 0xFFFFFFFF, 0xFF9DE8C4))
        val c = CritterCatalog.get(f.critterId)
        if (c != null && (f.first || c.id == "s_bottle")) caught = f
        else LifaMessenger.banner(listOfNotNull(c?.name, f.gain.lines().joinToString("、").ifBlank { null }).joinToString("・").ifBlank { "收進小博物館了" }, who, if (c == null) "leaf" else "sparkle")
    }

    fun talk(a: Actor) {
        a.route.clear(); a.wait = 8f; a.happy = 2f
        sim.player?.let { me -> a.face = if (me.x >= a.x) 1f else -1f; me.face = if (a.x >= me.x) 1f else -1f }
        if (a.pet) { SoundFx.play(Cue.POP); Haptics.tap(ctx); LifaMessenger.say(Residents.petLine(a.npcId, a.name), who = a.name); return }
        val r = Residents.get(a.id) ?: return
        LifaMessenger.ask(Residents.line(a.id, prefs.energy, LocalDateTime.now(), season == "winter"), listOf("再聊聊", "帶我去${r.placeName}", "掰掰"), who = a.name) { k ->
            when (k) {
                0 -> if (a.npcId.isNotEmpty()) vm.exec { val t = chatNpc(a.npcId); if (t.isNotBlank()) LifaMessenger.say(t, who = a.name) }
                else LifaMessenger.say(Residents.line(a.id, prefs.energy, LocalDateTime.now(), season == "winter"), who = a.name)
                1 -> scope.open(r.place)
            }
        }
    }

    val onTap by rememberUpdatedState<(Offset) -> Unit> { at ->
        val s = viewH / vh
        val w = Offset(at.x / s + sim.cam, at.y / s + y0)
        val pk = pack
        val m = player.islandMask()
        val bug = sim.bugs.firstOrNull { val b = sim.bugPos(it); hypot(b.x - w.x, b.y - w.y) < 46f }
        val item = items.firstOrNull { (m and (1 shl it.slot)) == 0 && hypot(it.x - w.x, it.y - 10f - w.y) < 44f }
        val actor = (sim.actors + listOfNotNull(sim.player)).filter { a -> if (a.pet) abs(a.x - w.x) < 36f && w.y in a.y - 60f..a.y + 12f else abs(a.x - w.x) < 38f && w.y in a.y - 125f..a.y + 12f }.maxByOrNull { it.y }
        val place = pk?.places?.filter { it.id.isNotEmpty() || it.sprite.startsWith("tree") }?.filter { pl ->
            val sp = pk.sprites.getValue(pl.sprite)
            if (pl.id in HUB_OF_PLACE) abs(pl.x - w.x) < sp.w * 0.42f && w.y in pl.y - sp.h * 0.86f..pl.y + 40f else abs(pl.x - w.x) < 48f && w.y in pl.y - 145f..pl.y + 6f
        }?.maxByOrNull { it.y }
        when {
            bug != null -> {
                val b = sim.bugPos(bug)
                val go = { sim.bugs.remove(bug); vm.exec { val f = catchCritter(bug.def.id); result(f, b.x, b.y, "抓到了") } }
                SoundFx.play(Cue.TAP)
                if (motion) sim.walkTo(Offset(b.x, b.y + 40f), fast = true, arrive = go) else go()
            }
            item != null -> {
                val go = { vm.exec { val f = islandFind(item.slot); result(f, item.x, item.y, if (item.slot == 9) "發光的地面" else "沙灘") } }
                if (motion) sim.walkTo(Offset(item.x, item.y + 6f), fast = true, arrive = go) else go()
            }
            actor != null && actor === sim.player -> scope.open("wardrobe")
            actor != null -> { SoundFx.play(Cue.POP); if (motion && !actor.pet) sim.walkTo(Offset(actor.x + if ((sim.player?.x ?: 0f) < actor.x) -70f else 70f, actor.y + 4f), fast = true); talk(actor) }
            place != null && place.id in HUB_OF_PLACE -> {
                SoundFx.play(Cue.OPEN); Haptics.tap(ctx)
                val go = { onEnter(place.id, origin + Offset((place.x - sim.cam) * s, (place.y - 40f - y0) * s)) }
                if (motion) sim.walkTo(Offset(place.x, place.y + 14f), fast = true, arrive = go) else go()
            }
            place != null && place.id == "event" -> LifaMessenger.say("聖誕快樂。樹下的禮物都是空盒子，因為真正的已經送到你家了。", "……好啦，做完三件小事，那棵小樹也會搬進你的小屋。", who = "Lifa")
            place != null -> {
                val slot = place.id.removePrefix("shake").toIntOrNull()?.minus(1)
                val go = {
                    sim.shake("${place.x}"); SoundFx.play(Cue.SOFT); Haptics.tap(ctx)
                    sim.burst(place.x, place.y - 100f, if (season == "winter") listOf(0xFFFFFFFF, 0xFFE4F1F5) else listOf(0xFF8AD067, 0xFF6FC457, 0xFFF9BFD0), 10, 40f)
                    if (slot != null && (player.islandMask() and (1 shl slot)) == 0) vm.exec { val f = islandFind(slot); result(f, place.x, place.y - 40f, "樹上掉下來的") }
                }
                if (motion) sim.walkTo(Offset(place.x + 34f, place.y + 8f), fast = true, arrive = go) else go()
            }
            IslandSim.isSea(w) || IslandSim.isRiver(w) -> {
                val kind = if (IslandSim.isRiver(w) && w.y < 900f) "river" else "sea"
                SoundFx.play(Cue.SOFT)
                if (motion) sim.walkTo(w, fast = true) { fishing = kind } else fishing = kind
            }
            else -> { SoundFx.play(Cue.TAP); sim.walkTo(w) }
        }
        if (!motion) frame++
    }

    Box(modifier.background(skyAt(hour).second)) {
        Canvas(
            Modifier.fillMaxSize()
                .semantics { contentDescription = "你的小島：左右拖曳看風景，點建築可以走進去" }
                .onSizeChanged { viewH = it.height.toFloat().coerceAtLeast(1f); viewW = it.width.toFloat().coerceAtLeast(1f) }
                .onGloballyPositioned { origin = it.positionInRoot() }
                .scrollable(rememberScrollableState { d ->
                    val s = viewH / vh; val before = sim.cam
                    dragUntil = System.nanoTime() + 400_000_000L
                    sim.follow = 0f
                    sim.cam = (sim.cam - d / s).coerceIn(0f, (IslandArt.W - viewW / s).coerceAtLeast(0f))
                    frame++
                    (before - sim.cam) * s
                }, Orientation.Horizontal)
                .pointerInput(Unit) { detectTapGestures { onTap(it) } },
        ) {
            frame // 每一格重畫
            val pk = pack
            val s = size.height / vh
            val cam = sim.cam.coerceIn(0f, (IslandArt.W - size.width / s).coerceAtLeast(0f))
            val t = sim.t
            val light = lightAt(hour)
            val cf = if (light == Color.White) null else ColorFilter.tint(light, BlendMode.Modulate)
            drawSky(hour, night, cam, s, y0, t, prefs.energy)
            if (pk == null) return@Canvas
            val vw = size.width / s
            // 後面的海
            val sea = mul(Color(0xFF7FD6DC), light)
            drawRect(sea, Offset(0f, (196f - y0) * s), Size(size.width, 240f * s))
            for (i in 0 until 9) { val gx = ((i * 271f - cam * 0.5f) % 2400f + 2400f) % 2400f; drawLine(Color.White.copy(alpha = 0.35f + 0.25f * sin(t * 1.3f + i)), Offset(gx * s, (206f + (i % 3) * 7f - y0) * s), Offset((gx + 34f) * s, (206f + (i % 3) * 7f - y0) * s), 2.4f * s, StrokeCap.Round) }

            fun sprite(sp: Sprite, x: Float, y: Float, rot: Float = 0f) {
                val k = sp.w / sp.img.width * s
                withTransform({ translate((x - cam) * s, (y - y0) * s); if (rot != 0f) rotate(rot, Offset.Zero); translate(-sp.ax * s, -sp.ay * s); scale(k, k, Offset.Zero) }) { drawImage(sp.img, colorFilter = cf) }
            }
            sprite(pk.ground, 0f, 0f)
            // 河面的光
            for (i in 0 until 7) { val ry = 500f + ((t * 34f + i * 63f) % 440f); if (ry in 594f..694f) continue; val rx = IslandSim.riverX(ry) + sin(i * 2.1f) * 22f; drawLine(Color.White.copy(alpha = 0.55f), Offset((rx - cam) * s, (ry - y0) * s), Offset((rx + 2f - cam) * s, (ry + 16f - y0) * s), 3.4f * s, StrokeCap.Round) }
            drawFrontSea(cam, s, y0, t, light)
            // 魚影
            for (i in 0 until 5) {
                val river = i == 4
                val fx = if (river) IslandSim.riverX(800f) + sin(t * 0.5f) * 16f else 260f + i * 560f + sin(t * 0.22f + i * 2f) * 170f
                val fy = if (river) 800f + sin(t * 0.3f) * 40f else 974f + sin(t * 0.4f + i) * 7f
                val dir = if (cos(t * 0.22f + i * 2f) > 0) 1f else -1f
                val c = Color(0xFF1F5E73).copy(alpha = 0.38f)
                drawOval(c, Offset((fx - 17f - cam) * s, (fy - 6f - y0) * s), Size(34f * s, 12f * s))
                drawPath(Path().apply { moveTo((fx - 14f * dir - cam) * s, (fy - y0) * s); lineTo((fx - 27f * dir - cam) * s, (fy - 7f - y0) * s); lineTo((fx - 27f * dir - cam) * s, (fy + 7f - y0) * s); close() }, c)
            }
            // 沙灘上的東西
            items.forEach { it0 -> if ((mask and (1 shl it0.slot)) == 0 && it0.x in cam - 40f..cam + vw + 40f) drawItem(it0, cam, s, y0, t, light) }

            // 依腳底高低排序：後面的先畫
            val folk = (sim.actors + listOfNotNull(sim.player)).sortedBy { it.y }
            var fi = 0
            fun actor(a: Actor) {
                if (a.x < cam - 80f || a.x > cam + vw + 80f) return
                val img = a.sheet.frames[a.frame(t).coerceAtMost(a.sheet.frames.lastIndex)]
                val k = a.sheet.w / img.width * s
                val hop = if (a.moving) abs(sin(a.step / 16f * PI.toFloat() / 2f)) * 4f else if (a.happy > 0) abs(sin(t * 9f)) * 9f else 0f
                withTransform({ translate((a.x - cam) * s, (a.y - hop - y0) * s); scale(a.face * k, k, Offset.Zero); translate(-a.sheet.ax / a.sheet.w * img.width, -a.sheet.ay / a.sheet.h * img.height) }) { drawImage(img, colorFilter = cf) }
            }
            pk.places.sortedBy { it.y }.forEach { pl ->
                while (fi < folk.size && folk[fi].y <= pl.y) actor(folk[fi++])
                val sp = pk.sprites.getValue(pl.sprite)
                if (pl.x + sp.w < cam || pl.x - sp.w > cam + vw) return@forEach
                val tree = pl.sprite.startsWith("tree") || pl.sprite == "palm" || pl.sprite == "cedar"
                val rot = if (sim.shakeT > 0 && sim.shakeId == "${pl.x}") sin(sim.shakeT * 38f) * 5f else if (tree && motion) sin(t * 0.9f + pl.x) * 0.7f else 0f
                sprite(sp, pl.x, pl.y, rot)
            }
            while (fi < folk.size) actor(folk[fi++])

            // 煙囪的煙
            if (motion) listOf(391f to 482f, 2121f to 460f).forEach { (cx, cy) -> for (i in 0 until 3) { val f = (t * 0.28f + i / 3f) % 1f; drawCircle(Color.White.copy(alpha = 0.55f * (1 - f)), (7f + f * 13f) * s, Offset((cx + sin(f * 5f + i) * 9f - cam) * s, (cy - f * 80f - y0) * s)) } }
            // 夜晚的燈
            if (night) {
                fun glow(x: Float, y: Float, r: Float, a: Float) { val c = Offset((x - cam) * s, (y - y0) * s); drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD774).copy(alpha = a), Color(0x00FFD774)), c, r * s), r * s, c, blendMode = BlendMode.Plus) }
                pk.places.forEach { pl -> if (pl.sprite == "lamp") glow(pl.x, pl.y - 84f, 105f, 0.55f) else if (pl.id in HUB_OF_PLACE) glow(pl.x, pl.y - 60f, 150f, 0.34f) else if (pl.sprite == "xmas") glow(pl.x, pl.y - 80f, 130f, 0.5f) }
                // 燈塔的光束
                val a = sin(t * 0.5f) * 0.5f
                val lx = (2218f - cam) * s; val ly = (250f - y0) * s
                drawPath(Path().apply { moveTo(lx, ly); lineTo(lx - 900f * s, ly - (120f + a * 200f) * s); lineTo(lx - 900f * s, ly + (40f - a * 200f) * s); close() }, Brush.horizontalGradient(listOf(Color(0x00FFF3B0), Color(0x66FFF3B0)), lx - 900f * s, lx), blendMode = BlendMode.Plus)
            }
            // 蟲
            sim.bugs.forEach { b -> drawBug(b, sim, cam, s, y0, t, night) }
            sim.bits.forEach { b -> drawCircle(Color(b.color).copy(alpha = b.life.coerceIn(0f, 1f)), b.size * s, Offset((b.x - cam) * s, (b.y - y0) * s)) }
            if (motion) drawWeather(prefs.energy, season, night, t, s)

            // 建築名牌
            pk.places.forEach { pl ->
                if (pl.id !in HUB_OF_PLACE || pl.x < cam - 150f || pl.x > cam + vw + 150f) return@forEach
                val name = if (pl.id == "museum") "小博物館" else Hubs.get(pl.id)?.name ?: return@forEach
                val l = label(name)
                val cx = (pl.x - cam) * s; val cy = (pl.y + 26f - y0) * s
                val w = l.size.width + 22.dp2(this); val h = l.size.height + 7.dp2(this)
                drawRoundRect(Color(0x33352A1C), Offset(cx - w / 2, cy - h / 2 + 3.dp2(this)), Size(w, h), CornerRadius(h / 2))
                drawRoundRect(p.surface, Offset(cx - w / 2, cy - h / 2), Size(w, h), CornerRadius(h / 2))
                drawText(l, topLeft = Offset(cx - l.size.width / 2f, cy - l.size.height / 2f))
                val n = if (pl.id == "museum") 0 else AppRegistry.hubApps(pl.id).sumOf { badges[it.id] ?: 0 }
                if (n > 0) {
                    val bl = labels.getOrPut("#$n") { tm.measure(if (n > 99) "99" else "$n", badgeStyle) }
                    val r = maxOf(bl.size.width, bl.size.height) / 2f + 2.dp2(this)
                    val bc = Offset(cx + w / 2 - 2.dp2(this), cy - h / 2 + 1.dp2(this))
                    drawCircle(p.surface, r + 2.dp2(this), bc); drawCircle(p.dot, r, bc)
                    drawText(bl, topLeft = Offset(bc.x - bl.size.width / 2f, bc.y - bl.size.height / 2f))
                }
            }
        }
        overlay()
    }

    fishing?.let { place -> FishingDialog(vm, place, onClose = { fishing = null }) }
    caught?.let { f -> CatchDialog(f, onClose = { caught = null }) }
}

private fun Int.dp2(d: DrawScope): Float = this * d.density

private fun DrawScope.drawSky(hour: Float, night: Boolean, cam: Float, s: Float, y0: Float, t: Float, energy: EnergyMode) {
    val (top, bottom) = skyAt(hour)
    val gray = if (energy == EnergyMode.LOW) 0.45f else 0f
    val g = if (night) Color(0xFF4A4F78) else Color(0xFFC3D3DC)
    drawRect(Brush.verticalGradient(listOf(lerp(top, g, gray), lerp(bottom, g, gray)), 0f, 230f * s))
    if (night) for (i in 0 until 46) {
        val x = ((i * 137.5f) % 1000f) / 1000f * size.width; val y = ((i * 71.3f) % 180f) * s
        drawCircle(Color.White.copy(alpha = 0.35f + 0.5f * (sin(t * 1.4f + i) * 0.5f + 0.5f)), (1.1f + i % 3 * 0.6f) * s * 1.3f, Offset(x, y))
    }
    val f = if (night) ((hour + 24f - 18.4f) % 24f) / 11.2f else (hour - 5.6f) / 12.8f
    val c = Offset(size.width * (0.12f + 0.76f * f.coerceIn(0f, 1f)), (150f - y0 - sin(f.coerceIn(0f, 1f) * PI).toFloat() * 72f).coerceAtLeast(30f) * s)
    if (night) { drawCircle(Color(0x33FFF3C9), 44f * s, c); drawCircle(Color(0xFFFFF3C9), 24f * s, c); drawCircle(lerp(top, bottom, 0.3f), 20f * s, c + Offset(11f * s, -5f * s)) }
    else { drawCircle(Color(0x55FFE9A0), (42f + sin(t) * 3f) * s, c); drawCircle(Color(0xFFFFD95E), 26f * s, c) }
    val cloud = Color.White.copy(alpha = if (night) 0.20f else 0.92f)
    for (i in 0 until 6) {
        val span = 2700f
        val x = ((i * 470f + t * (5f + i % 3 * 2.5f) - cam * 0.35f) % span + span) % span - 200f
        val y = 46f + (i * 53f) % 108f - y0 * 0.4f
        val k = 0.8f + (i % 3) * 0.25f
        listOf(Triple(0f, 0f, 24f), Triple(26f, -10f, 30f), Triple(56f, 0f, 22f)).forEach { (dx, dy, r) -> drawCircle(cloud, r * k * s, Offset((x + dx * k) * s, (y + dy * k) * s)) }
        drawRoundRect(cloud, Offset((x - 24f * k) * s, y * s), Size(102f * k * s, 24f * k * s), CornerRadius(12f * k * s))
    }
}

private fun DrawScope.drawFrontSea(cam: Float, s: Float, y0: Float, t: Float, light: Color) {
    fun edge(off: Float, amp: Float) = Path().apply {
        var first = true
        var x = cam - 20f
        while (x <= cam + size.width / s + 40f) {
            val y = 956f + off + 9f * sin(x / 152f) + amp * sin(t * 0.9f + x / 210f)
            if (first) { moveTo((x - cam) * s, (y - y0) * s); first = false } else lineTo((x - cam) * s, (y - y0) * s)
            x += 24f
        }
    }
    fun fill(e: Path) = Path().apply { addPath(e); lineTo(size.width + 60f, size.height + 10f); lineTo(-60f, size.height + 10f); close() }
    val a = edge(-8f, 7f)
    drawPath(fill(a), mul(Color(0xFFBDEFEA), light))
    drawPath(a, Color.White.copy(alpha = 0.9f), style = Stroke(5f * s, cap = StrokeCap.Round))
    drawPath(fill(edge(6f, 6f)), mul(Color(0xFF7FD6DC), light))
    drawPath(fill(edge(26f, 5f)), mul(Color(0xFF5CC3D2), light))
    for (i in 0 until 14) { val gx = (i * 181f + 40f) - cam; if (gx * s in -40f..size.width) drawLine(Color.White.copy(alpha = 0.3f + 0.3f * sin(t * 1.6f + i * 1.7f)), Offset(gx * s, (978f + i % 3 * 7f - y0) * s), Offset((gx + 26f) * s, (978f + i % 3 * 7f - y0) * s), 2.6f * s, StrokeCap.Round) }
}

private fun DrawScope.drawItem(it0: Item, cam: Float, s: Float, y0: Float, t: Float, light: Color) {
    val c = Offset((it0.x - cam) * s, (it0.y - y0) * s)
    val tw = 0.5f + 0.5f * sin(t * 2.6f + it0.slot)
    when (it0.slot) {
        9 -> { // 發光的地面
            drawOval(Color(0xFFFFE07A).copy(alpha = 0.35f + 0.35f * tw), c - Offset(30f * s, 11f * s), Size(60f * s, 22f * s))
            for (i in 0 until 5) { val f = (t * 0.5f + i / 5f) % 1f; val (dx, _) = Folk.ring(i, 5, 18f); drawCircle(Color(0xFFFFF3B0).copy(alpha = 1 - f), 3.6f * s, c + Offset(dx * s, -f * 46f * s)) }
            drawLine(Color(0xFF8A5E33), c + Offset(-9f * s, -4f * s), c + Offset(9f * s, 4f * s), 4f * s, StrokeCap.Round); drawLine(Color(0xFF8A5E33), c + Offset(9f * s, -4f * s), c + Offset(-9f * s, 4f * s), 4f * s, StrokeCap.Round)
        }
        10 -> withTransform({ translate(c.x, c.y + sin(t * 1.5f) * 3f * s); rotate(-28f + sin(t * 1.1f) * 7f, Offset.Zero) }) {
            drawRoundRect(mul(Color(0xFFA8E0D6), light), Offset(-20f * s, -9f * s), Size(34f * s, 18f * s), CornerRadius(8f * s)); drawRect(mul(Color(0xFFA8E0D6), light), Offset(12f * s, -5f * s), Size(10f * s, 10f * s)); drawRect(mul(Color(0xFFC98F5B), light), Offset(20f * s, -5f * s), Size(7f * s, 10f * s)); drawRect(mul(Color(0xFFFFF6E0), light), Offset(-13f * s, -5f * s), Size(20f * s, 10f * s))
        }
        else -> {
            val col = listOf(Color(0xFFFFC4D2), Color(0xFFF2C49A), Color(0xFFB9A6D8))[it0.slot % 3]
            drawOval(Color(0x33705030), c + Offset(-15f * s, 4f * s), Size(30f * s, 8f * s))
            drawArc(mul(col, light), 180f, 180f, true, c + Offset(-15f * s, -14f * s), Size(30f * s, 34f * s))
            for (k in -1..1) drawLine(Color.White.copy(alpha = 0.7f), c + Offset(0f, 2f * s), c + Offset(k * 8f * s, -10f * s), 2.2f * s, StrokeCap.Round)
        }
    }
    // 小閃光：提示「這裡有東西」
    val g = c + Offset(15f * s, -20f * s); val r = (3f + 5f * tw) * s
    drawLine(Color.White, g - Offset(r, 0f), g + Offset(r, 0f), 2.2f * s, StrokeCap.Round); drawLine(Color.White, g - Offset(0f, r), g + Offset(0f, r), 2.2f * s, StrokeCap.Round)
}

private fun DrawScope.drawBug(b: Bug, sim: IslandSim, cam: Float, s: Float, y0: Float, t: Float, night: Boolean) {
    val at = sim.bugPos(b)
    val c = Offset((at.x - cam) * s, (at.y - y0) * s)
    if (c.x < -60f || c.x > size.width + 60f) return
    val tint = when (b.def.id) {
        "b_white" -> Color.White; "b_lime" -> Color(0xFFF7E7A8); "b_memnon" -> Color(0xFF6E86D8); "b_crow" -> Color(0xFF8E7BE0); "b_birdwing" -> Color(0xFFFFC83D); "b_swallow" -> Color(0xFF8E4A5A)
        "b_moth" -> Color(0xFFE5DECB); "b_atlas" -> Color(0xFFE08A4A); "b_bee" -> Color(0xFFFFD04A); "b_lady" -> Color(0xFFEF5B4F); "b_dragon" -> Color(0xFFE8574A); "b_damsel" -> Color(0xFF3FB8C8); "b_firefly" -> Color(0xFFF9FF8F); "b_snail" -> Color(0xFFC98F5B); else -> Color(0xFF7A5A40)
    }
    when (b.def.id) {
        "b_firefly" -> { val a = 0.4f + 0.6f * (sin(t * 2.4f + b.seed) * 0.5f + 0.5f); drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = a), tint.copy(alpha = 0f)), c, 26f * s), 26f * s, c); drawCircle(tint.copy(alpha = a), 4.5f * s, c) }
        "b_white", "b_lime", "b_memnon", "b_crow", "b_birdwing", "b_swallow", "b_moth", "b_atlas" -> {
            val f = abs(sin(t * 9f + b.seed)) * 0.75f + 0.25f
            val big = if (b.def.id == "b_atlas") 1.6f else 1f
            for (k in listOf(-1f, 1f)) { drawOval(tint, Offset(c.x + (if (k < 0) -17f * f else 0f) * big * s, c.y - 13f * big * s), Size(17f * f * big * s, 17f * big * s)); drawOval(lerp(tint, Color.Black, 0.18f), Offset(c.x + (if (k < 0) -13f * f else 0f) * big * s, c.y + 2f * big * s), Size(13f * f * big * s, 12f * big * s)) }
            drawLine(Color(0xFF4A3B4A), c - Offset(0f, 9f * s), c + Offset(0f, 10f * s), 3.4f * s, StrokeCap.Round)
        }
        "b_bee", "b_dragon", "b_damsel", "b_cicada" -> {
            val f = abs(sin(t * 26f)); drawOval(Color.White.copy(alpha = 0.75f), c - Offset(14f * s, (8f + 5f * f) * s), Size(14f * s, 9f * s)); drawOval(Color.White.copy(alpha = 0.75f), c - Offset(0f, (8f + 5f * f) * s), Size(14f * s, 9f * s))
            drawLine(tint, c - Offset(9f * s, 0f), c + Offset(9f * s, 2f * s), 9f * s, StrokeCap.Round); drawCircle(Color(0xFF3B3036), 2.4f * s, c + Offset(9f * s, 0f))
        }
        else -> { drawOval(Color(0x33352A1C), c + Offset(-12f * s, 5f * s), Size(24f * s, 7f * s)); drawOval(tint, c - Offset(11f * s, 9f * s), Size(22f * s, 17f * s)); drawCircle(Color(0xFF3B3036), 6f * s, c + Offset(11f * s, 0f)); drawOval(Color.White.copy(alpha = 0.4f), c - Offset(7f * s, 7f * s), Size(8f * s, 5f * s)) }
    }
    if (!night || b.def.rarity == 3) { val a = 0.4f + 0.4f * sin(t * 3f + b.seed); if (b.def.rarity >= 2) drawCircle(Color(0xFFFFF3B0).copy(alpha = a * 0.5f), 24f * s, c, style = Stroke(2.4f * s)) }
}

private fun DrawScope.drawWeather(energy: EnergyMode, season: String, night: Boolean, t: Float, s: Float) {
    val w = size.width; val h = size.height
    when {
        energy == EnergyMode.LOW -> for (i in 0 until 40) { val x = (i * 97.3f % 1000f) / 1000f * w; val y = ((t * 0.9f + i * 0.137f) % 1f) * (h + 40f) - 20f; drawLine(Color.White.copy(alpha = 0.5f), Offset(x, y), Offset(x - 5f * s, y + 20f * s), 2.2f * s, StrokeCap.Round) }
        season == "winter" -> for (i in 0 until 34) { val y = ((t * (0.05f + i % 4 * 0.012f) + i * 0.137f) % 1f) * (h + 30f) - 15f; val x = (i * 97.3f % 1000f) / 1000f * w + sin(t * 0.8f + i) * 18f * s; drawCircle(Color.White.copy(alpha = 0.85f), (2.4f + i % 3 * 1.5f) * s, Offset(x, y)) }
        season == "spring" || season == "autumn" -> { val c = if (season == "spring") Color(0xFFFFC7D8) else Color(0xFFF0A24E); for (i in 0 until 18) { val f = (t * (0.05f + i % 3 * 0.012f) + i * 0.137f) % 1f; val x = ((i * 97.3f % 1000f) / 1000f + f * 0.25f) % 1f * w; withTransform({ translate(x, f * (h + 30f) - 15f); rotate(t * 60f + i * 40f, Offset.Zero) }) { drawOval(c.copy(alpha = 0.9f), Offset(-7f * s, -3.6f * s), Size(14f * s, 7.2f * s)) } } }
        night -> Unit
        else -> for (i in 0 until 8) { val x = (i * 137f % 1000f) / 1000f * w + sin(t * 0.4f + i) * 30f * s; val y = h * 0.4f + (i * 71f % 500f) / 1000f * h + cos(t * 0.5f + i) * 16f * s; drawCircle(Color.White.copy(alpha = 0.25f + 0.25f * sin(t + i)), 3.4f * s, Offset(x, y)) }
    }
}
