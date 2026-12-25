// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaParts.kt
package app.everley.lifaos.ui.screens.tea

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.SocialCommentEntity
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.local.entity.TeaState
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.Portrait
import app.everley.lifaos.ui.components.rememberLoop
import app.everley.lifaos.ui.components.squish
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.sin

/** 茶話裡的一張臉。 */
data class Face(val id: String, val name: String, val pic: String, val color: Color, val icon: String, val letter: String = "", val bio: String = "")

class TeaCast(val me: Face, val her: Face, val arlo: Face, val morel: Face) {
    fun of(id: String): Face = when (id) { TeaWho.ME -> me; TeaWho.HER -> her; TeaWho.ARLO -> arlo; TeaWho.MOREL -> morel; else -> me }
}

val LocalCast = compositionLocalOf<TeaCast> { error("no cast") }

/** 圓形頭像；沒有照片就用底色加圖案。 */
@Composable
fun FaceDot(f: Face, size: Dp, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    Portrait(f.pic, modifier, size, background = p.mix(f.color, 0.34f)) {
        if (f.letter.isNotEmpty()) Text(f.letter, color = p.inkOf(f.color), fontSize = (size.value * 0.44f).sp, fontWeight = FontWeight.Black) else LifaIcon(f.icon, null, size = size * 0.68f)
    }
}

/** 限時動態的花環：沒看過的時候慢慢轉，看過就變淡。 */
@Composable
fun Wreath(size: Dp, color: Color, fresh: Boolean, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = LifaTheme.colors
    val spin = rememberLoop(0f, 360f, 26_000, reverse = false, linear = true, enabled = fresh)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = spin.value }) {
            val r = this.size.minDimension / 2 - 4.dp.toPx()
            val c = Offset(this.size.width / 2, this.size.height / 2)
            if (!fresh) { drawCircle(p.line2, r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx())); return@Canvas }
            drawCircle(p.mix(p.leaf, 0.7f), r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(2.4.dp.toPx()))
            for (i in 0 until 12) {
                val a = Math.toRadians(i * 30.0)
                val o = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
                if (i % 3 == 0) {
                    for (k in 0 until 5) { val b = Math.toRadians(k * 72.0 + i * 30); drawCircle(if (i % 2 == 0) color else p.sakura, 2.5.dp.toPx(), Offset(o.x + 2.7.dp.toPx() * cos(b).toFloat(), o.y + 2.7.dp.toPx() * sin(b).toFloat())) }
                    drawCircle(p.star, 1.7.dp.toPx(), o)
                } else rotate(i * 30f + 40f, o) { drawOval(p.leaf, Offset(o.x - 4.dp.toPx(), o.y - 2.dp.toPx()), Size(8.dp.toPx(), 4.dp.toPx())) }
            }
        }
        content()
    }
}

fun teaAgo(iso: String): String {
    val t = TimeUtil.parse(iso) ?: return ""
    val m = (System.currentTimeMillis() - t.toEpochMilli()) / 60_000
    val d = TimeUtil.dateOf(iso) ?: return ""
    val days = TimeUtil.daysBetween(d, TimeUtil.today())
    return when {
        m < 1 -> "剛剛"; m < 60 -> "$m 分鐘前"; m < 60 * 12 || days == 0L -> "${m / 60} 小時前"; days == 1L -> "昨天"; days < 7 -> "$days 天前"
        d.year == LocalDate.now().year -> "${d.monthValue} 月 ${d.dayOfMonth} 日"; else -> "${d.year} 年 ${d.monthValue} 月 ${d.dayOfMonth} 日"
    }
}

// ───────────────────────────── 貼圖 ─────────────────────────────

data class Sticker(val id: String, val icon: String, val word: String, val color: String)

object Stickers {
    val all = listOf(
        Sticker("tea", "teacup", "喝茶", "#CDEBE4"), Sticker("two", "two", "一起", "#FBD3DE"), Sticker("morning", "sun", "早安", "#FFE9A8"), Sticker("night", "moon", "晚安", "#D9D6FB"),
        Sticker("hug", "heart", "抱抱", "#FBD3DE"), Sticker("ok", "leaf", "好", "#D8EFC2"), Sticker("bird", "bird", "啾", "#CFE8F5"), Sticker("grant", "mushroom", "准奏", "#FFD6B8"),
        Sticker("cat", "cat", "……", "#E3DDEB"), Sticker("hop", "rabbit", "跳", "#FFE3E0"), Sticker("umb", "umbrella", "帶傘", "#CFE8F5"), Sticker("star", "star", "好棒", "#FFE9A8"),
        Sticker("flat", "sleep", "躺平", "#D9D6FB"), Sticker("eat", "noodle", "開飯", "#FFD6B8"), Sticker("flower", "flower", "送你", "#FBD3DE"), Sticker("rain", "rain", "陪你", "#CFE8F5"),
        Sticker("go", "flame", "加油", "#FFD6B8"), Sticker("shine", "gem", "閃亮", "#E3DDEB"), Sticker("read", "book", "讀書中", "#CDEBE4"), Sticker("draw", "palette", "畫畫中", "#FFE3A8"),
        Sticker("coin", "bells", "存到了", "#FFE9A8"), Sticker("tear", "drop", "嗚", "#CFE8F5"), Sticker("milk", "bubbletea", "奶茶", "#F3E6CC"), Sticker("gift", "gift", "驚喜", "#FBD3DE"),
    )
    fun get(id: String) = all.firstOrNull { it.id == id }
}

@Composable
fun StickerArt(id: String, size: Dp = 92.dp, modifier: Modifier = Modifier) {
    val s = Stickers.get(id) ?: return
    val p = LifaTheme.colors
    Column(modifier.width(size), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size * 0.82f).clip(RoundedCornerShape(size * 0.26f)).background(hexColor(s.color)).padding(size * 0.05f).clip(RoundedCornerShape(size * 0.22f)).background(Color.White.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) { LifaIcon(s.icon, null, size = size * 0.58f) }
        Text(
            s.word, Modifier.offset(y = -(size * 0.10f)).clip(RoundedCornerShape(50)).background(Color(0xFFFFFDF4)).padding(horizontal = size * 0.10f, vertical = 1.dp),
            color = Color(0xFF5B4636), fontSize = (size.value * 0.155f).sp, fontWeight = FontWeight.Black, maxLines = 1,
        )
    }
}

// ───────────────────────────── 貼文卡 ─────────────────────────────

/** 紙膠帶。 */
@Composable
fun Tape(color: Color, modifier: Modifier = Modifier, deg: Float = -6f, width: Dp = 64.dp) {
    Box(
        modifier.rotate(deg).width(width).height(18.dp).drawBehind {
            drawRect(color.copy(alpha = 0.78f))
            var x = 0f
            while (x < size.width) { drawRect(Color.White.copy(alpha = 0.32f), Offset(x, 0f), Size(5.dp.toPx(), size.height)); x += 12.dp.toPx() }
        },
    )
}

/** 雙擊愛心換成一片葉子：彈出來、停一下、飄走。 */
@Composable
private fun BoxScope.LeafPop(tick: Int) {
    val a = remember { Animatable(0f) }
    val motion = LifaTheme.motion.enabled
    LaunchedEffect(tick) {
        if (tick == 0) return@LaunchedEffect
        a.snapTo(0f)
        if (motion) { a.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)); delay(180); a.animateTo(2f, tween(340, easing = FastOutSlowInEasing)) }
        a.snapTo(0f)
    }
    if (a.value > 0.01f) Box(
        Modifier.align(Alignment.Center).graphicsLayer {
            val v = a.value
            val s = if (v <= 1f) v else 1f + (v - 1f) * 0.2f
            scaleX = s; scaleY = s; alpha = if (v <= 1f) 1f else 2f - v
            translationY = if (v > 1f) -(v - 1f) * 90.dp.toPx() else 0f; rotationZ = if (v > 1f) (v - 1f) * 34f else -10f + 10f * v
        },
    ) { LifaIcon("leaf", null, size = 108.dp) }
}

class PostActions(
    val open: (String) -> Unit, val profile: (String) -> Unit, val like: (SocialPostEntity) -> Unit, val save: (SocialPostEntity) -> Unit, val share: (SocialPostEntity) -> Unit,
    val menu: (SocialPostEntity) -> Unit, val tag: (String) -> Unit, val place: (String) -> Unit, val approve: (SocialCommentEntity) -> Unit, val reroll: (SocialCommentEntity) -> Unit,
    val edit: (SocialCommentEntity) -> Unit, val drop: (SocialCommentEntity) -> Unit, val vote: (SocialPostEntity, Int) -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostCard(post: SocialPostEntity, comments: List<SocialCommentEntity>, act: PostActions, modifier: Modifier = Modifier, full: Boolean = false) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    val f = cast.of(post.author)
    val ctx = LocalContext.current
    var pop by remember(post.id) { mutableIntStateOf(0) }
    val live = comments.filter { it.state == TeaState.LIVE && !isFuture(it.at) }
    val draft = comments.firstOrNull { it.state == TeaState.DRAFT }
    fun like(force: Boolean) {
        if (force && post.likedMe) { pop++; return }
        if (!post.likedMe) { pop++; SoundFx.play(Cue.POP); Haptics.stamp(ctx) } else SoundFx.play(Cue.BACK)
        act.like(post)
    }
    Box(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(p.surface).padding(bottom = 14.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                FaceDot(f, 42.dp, Modifier.clip(CircleShape).clickable(role = Role.Button) { act.profile(post.author) })
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(f.name, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.clickable(remember { MutableInteractionSource() }, null) { act.profile(post.author) })
                        if (post.mood.isNotBlank()) Text("　${post.mood}", style = MaterialTheme.typography.labelSmall, color = p.inkOf(f.color))
                        if (post.pinned) LifaIcon("pin", "置頂", Modifier.padding(start = 6.dp), size = 14.dp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (post.place.isNotBlank()) Text(post.place, style = MaterialTheme.typography.labelSmall, color = p.ink2, modifier = Modifier.clickable { act.place(post.place) })
                        Text((if (post.place.isNotBlank()) "・" else "") + teaAgo(post.at), style = MaterialTheme.typography.labelSmall, color = p.ink3)
                    }
                }
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button) { act.menu(post) }, contentAlignment = Alignment.Center) { LifaIcon("dots", "更多", size = 22.dp, tint = p.ink3) }
            }
            // 照片區：拍立得的白邊
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                PostMedia(post, Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)), onTap = { if (!full) act.open(post.id) }, onDouble = { like(true) })
                LeafPop(pop)
            }
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 10.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                TeaIcon(if (post.likedMe) "leaf" else "leaf", if (post.likedMe) "收回喜歡" else "喜歡", dim = !post.likedMe) { like(false) }
                TeaIcon("chat", "留言") { act.open(post.id) }
                TeaIcon("send", "傳給她看", mono = true) { act.share(post) }
                Spacer(Modifier.weight(1f))
                TeaIcon("basket", if (post.saved.isBlank()) "收藏" else "已收藏", dim = post.saved.isBlank()) { SoundFx.play(Cue.XYLO); act.save(post) }
            }
            Column(Modifier.padding(horizontal = 16.dp)) {
                val likers = listOfNotNull(cast.me.name.takeIf { post.likedMe && post.author != TeaWho.ME }, cast.her.name.takeIf { post.likedHer && post.author != TeaWho.HER })
                if (likers.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                    FaceDot(if (post.likedHer && post.author != TeaWho.HER) cast.her else cast.me, 20.dp)
                    Text("　${likers.joinToString("和")}喜歡這則", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                }
                if (post.text.isNotBlank() && !(post.images.isEmpty() && post.bg.isNotBlank())) Text(
                    buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Black)) { append(f.name) }; append("　"); append(post.text) },
                    style = MaterialTheme.typography.bodyLarge, color = p.ink, maxLines = if (full) Int.MAX_VALUE else 6, overflow = TextOverflow.Ellipsis,
                )
                PostExtras(post, act)
                if (post.tags.isNotEmpty() || post.people.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    post.people.forEach { Text("@$it", style = MaterialTheme.typography.labelLarge, color = p.inkOf(p.sakura)) }
                    post.tags.forEach { t -> Text("#$t", style = MaterialTheme.typography.labelLarge, color = p.inkOf(p.mint), modifier = Modifier.clickable { act.tag(t) }) }
                }
                if (!full) {
                    if (live.size > 2) Text("看全部 ${live.size} 則留言", style = MaterialTheme.typography.labelLarge, color = p.ink3, modifier = Modifier.padding(top = 6.dp).clickable { act.open(post.id) })
                    live.takeLast(2).forEach { c -> CommentLine(c, Modifier.padding(top = 5.dp)) }
                }
                if (draft != null) DraftBubble(draft, act, Modifier.padding(top = 10.dp))
                if (post.source == "draft" && post.author == TeaWho.HER && full) Text("這則是 App 照她的設定擬的，你點頭之後貼出。", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.padding(top = 8.dp))
                if (post.source == "proxy" && full) Text("你代她寫的。", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.padding(top = 8.dp))
            }
        }
        Tape(f.color, Modifier.align(Alignment.TopCenter).offset(y = (-7).dp), deg = if (post.id.hashCode() % 2 == 0) -4f else 3f)
    }
}

fun isFuture(iso: String): Boolean = (TimeUtil.parse(iso)?.toEpochMilli() ?: 0L) > System.currentTimeMillis()

/** 還沒按的時候是淡淡的線條色，按了才上色。 */
@Composable
fun TeaIcon(icon: String, label: String, dim: Boolean = false, mono: Boolean = false, size: Dp = 27.dp, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val src = remember { MutableInteractionSource() }
    val a by animateFloatAsState(if (dim) 0.38f else 1f, tween(180), label = "dim")
    Box(Modifier.size(46.dp).squish(src, 0.8f).clip(CircleShape).clickable(src, null, role = Role.Button, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        if (mono) LifaIcon(icon, null, size = size - 2.dp, tint = p.ink3) else LifaIcon(icon, null, Modifier.graphicsLayer { alpha = a }, size = size)
    }
}

/** 照片（多張可以左右滑）、只有文字的彩色紙、或「一起待著」的回憶。 */
@Composable
fun PostMedia(post: SocialPostEntity, modifier: Modifier = Modifier, onTap: () -> Unit = {}, onDouble: () -> Unit = {}, edge: Int = 820) {
    val p = LifaTheme.colors
    val tap = Modifier.pointerInput(post.id, post.likedMe) { detectTapGestures(onTap = { onTap() }, onDoubleTap = { onDouble() }) }
    if (post.images.isEmpty()) {
        val bg = hexColor(post.bg.ifBlank { "#FFE9A8" })
        val short = post.text.length <= 6
        Box(modifier.then(tap).aspectRatio(if (short) 1.25f else 1.1f).background(bg).padding(26.dp), contentAlignment = Alignment.Center) {
            Text(post.text, style = MaterialTheme.typography.headlineMedium.copy(fontSize = if (short) 58.sp else if (post.text.length < 40) 24.sp else 18.sp, lineHeight = if (short) 70.sp else if (post.text.length < 40) 36.sp else 29.sp), color = Color(0xFF5B4636), textAlign = TextAlign.Center)
        }
        return
    }
    val pager = rememberPagerState { post.images.size }
    Box(modifier.then(tap)) {
        HorizontalPager(pager, Modifier.fillMaxWidth().aspectRatio(1f)) { i -> Pic(post.images[i], Modifier.fillMaxSize(), edge = edge, description = post.text.take(30)) }
        if (post.kind == "live") Row(Modifier.align(Alignment.TopStart).padding(10.dp).clip(RoundedCornerShape(50)).background(Color(0xCC5B4636)).padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("two", null, size = 18.dp); Text("　一起待了 ${post.minutes} 分鐘", style = MaterialTheme.typography.labelMedium, color = Color(0xFFFFFDF4))
        }
        post.stickers.take(3).forEachIndexed { i, s -> StickerArt(s, 78.dp, Modifier.align(if (i == 0) Alignment.BottomEnd else if (i == 1) Alignment.BottomStart else Alignment.TopEnd).padding(8.dp).rotate(if (i % 2 == 0) 7f else -8f)) }
        if (post.images.size > 1) {
            Text("${pager.currentPage + 1}/${post.images.size}", Modifier.align(Alignment.TopEnd).padding(10.dp).clip(RoundedCornerShape(50)).background(Color(0x99503E24)).padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelMedium, color = Color.White)
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(post.images.size) { i ->
                    val on = i == pager.currentPage
                    Box(Modifier.size(if (on) 14.dp else 7.dp, 7.dp).rotate(if (on) -20f else 0f).clip(RoundedCornerShape(topStartPercent = 100, bottomEndPercent = 100, topEndPercent = if (on) 10 else 100, bottomStartPercent = if (on) 10 else 100)).background(if (on) p.leaf else Color.White.copy(alpha = 0.8f)))
                }
            }
        }
    }
}

/** 附卡與投票。 */
@Composable
fun PostExtras(post: SocialPostEntity, act: PostActions) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    if (post.card.isNotBlank()) {
        val c = post.card.split('|')
        val icon = when (c[0]) { "tarot" -> "cards"; "bounty" -> "seal"; "art" -> "palette"; "pet" -> "paw"; "quest" -> "stamp"; "travel" -> "compass"; "oc" -> "bulb"; else -> "star" }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(p.mix(p.star, 0.2f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LifaIcon(icon, null, size = 30.dp); Spacer(Modifier.width(10.dp))
            Column { Text(c.getOrElse(1) { "" }, style = MaterialTheme.typography.titleSmall, color = p.ink); if (c.getOrElse(2) { "" }.isNotBlank()) Text(c[2], style = MaterialTheme.typography.bodySmall, color = p.ink2) }
        }
    }
    if (post.poll.size >= 3) Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(post.poll[0], style = MaterialTheme.typography.titleSmall, color = p.ink)
        post.poll.drop(1).forEachIndexed { i, o ->
            val mine = post.pollMine == i; val hers = post.pollHers == i
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(if (mine || hers) p.mix(if (hers) cast.her.color else p.sakura, 0.34f) else p.surface2).clickable { act.vote(post, i) }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(o, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f))
                if (mine) FaceDot(cast.me, 22.dp); if (hers) { Spacer(Modifier.width(4.dp)); FaceDot(cast.her, 22.dp) }
            }
        }
    }
}

@Composable
fun CommentLine(c: SocialCommentEntity, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val f = LocalCast.current.of(c.author)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        FaceDot(f, 22.dp, Modifier.padding(top = 1.dp)); Spacer(Modifier.width(8.dp))
        Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Black)) { append(f.name) }; append("　"); append(if (c.sticker.isNotBlank()) "（${Stickers.get(c.sticker)?.word ?: "貼圖"}）" else c.text) }, style = MaterialTheme.typography.bodyMedium, color = p.ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** 霖蘅想說的話：虛線框，等你點頭。 */
@Composable
fun DraftBubble(c: SocialCommentEntity, act: PostActions, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    AnimatedVisibility(true, modifier) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.mix(her.color, 0.13f)).drawBehind {
            drawRoundRect(her.color.copy(alpha = 0.6f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(9f, 9f))))
        }.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FaceDot(her, 26.dp); Text("　${her.name}想說", style = MaterialTheme.typography.labelMedium, color = p.inkOf(her.color), modifier = Modifier.weight(1f))
                LifaIcon("x", "先不要", Modifier.clip(CircleShape).clickable { act.drop(c) }.padding(6.dp), size = 16.dp, tint = p.ink3)
            }
            Text(c.text, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(vertical = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("讓她說", { act.approve(c) }, kind = ButtonKind.LEAF, icon = "check", small = true)
                NookButton("換一句", { act.reroll(c) }, kind = ButtonKind.SOFT, icon = "refresh", small = true)
                NookButton("我來改", { act.edit(c) }, kind = ButtonKind.SOFT, icon = "edit", small = true)
            }
        }
    }
}

/** 誰在說話：點一下換人。 */
@Composable
fun SpeakerSwitch(asHer: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val cast = LocalCast.current
    val p = LifaTheme.colors
    val r by animateFloatAsState(if (asHer) 180f else 0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow), label = "flip")
    Box(
        modifier.size(size + 8.dp).clip(CircleShape).background(p.mix(if (asHer) cast.her.color else p.sakura, 0.4f)).clickable(role = Role.Button) { SoundFx.play(Cue.XYLO); onChange(!asHer) }
            .semantics { contentDescription = "現在是${if (asHer) cast.her.name else cast.me.name}在說話，點一下換人" }.graphicsLayer { rotationY = r; cameraDistance = 12f * density },
        contentAlignment = Alignment.Center,
    ) { Box(Modifier.graphicsLayer { rotationY = if (r > 90f) 180f else 0f }) { FaceDot(if (r > 90f) cast.her else cast.me, size) } }
}

@Composable
fun TeaSpacer(h: Dp) = Spacer(Modifier.height(h))
