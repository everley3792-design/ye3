// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/FanParts.kt
package app.everley.lifaos.ui.screens.tea

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.screens.daily.recs
import kotlin.math.max

/** 茶話外面的人：粉絲數、葉子、留言。關掉「有人在看」就全部收起來，只剩你們兩個。 */
val LocalFans = compositionLocalOf<HerMeta?> { null }

internal fun minutesSince(iso: String): Long = TimeUtil.parse(iso)?.let { (System.currentTimeMillis() - it.toEpochMilli()) / 60_000 } ?: 0L
internal fun fanKind(x: SocialPostEntity): String {
    if (x.lineId.startsWith("life:")) LifeBook.pack.byId[x.lineId.removePrefix("life:")]?.let { return it.kind }
    return when (teaKind(x)) { "low" -> "low"; "art", "oc", "commission", "look" -> "art"; "food" -> "food"; "pet" -> "bird"; "scenery" -> "walk"; "study" -> "study"; "magic" -> "magic"; "game" -> "game"; "clean" -> "clean"; "write" -> "letter"; "live" -> "cp"; else -> "any" }
}
@Composable
internal fun rememberFanLikes(x: SocialPostEntity): Int { val m = LocalFans.current; val t = rememberMinute(); return remember(x.id, m?.fans, m?.myFans, t) { if (m == null || !m.crowd) 0 else FanSim.likes(x.id, if (x.author == TeaWho.ME) m.myFans else m.fans, minutesSince(x.at), x.author == TeaWho.ME) + (if (x.likedMe) 1 else 0) + (if (x.likedHer) 1 else 0) } }
@Composable
internal fun rememberFanSaid(x: SocialPostEntity): List<FanSim.Said> { val m = LocalFans.current; val t = rememberMinute(); return remember(x.id, m?.crowd, t) { if (m == null || !m.crowd) emptyList() else FanSim.comments(x.id, fanKind(x), minutesSince(x.at), LifeBook.pack, x.author == TeaWho.ME, x.people.isNotEmpty() || "你" in x.text || x.kind == "live") } }

internal fun fanFace(f: Fan) = Face("fan:${f.id}", f.id, "", hexColor(f.color), f.icon, if (f.icon.isBlank()) app.everley.lifaos.ui.i18n.Lang.t(f.name).take(1) else "", f.name)

/** 幾片葉子 */
@Composable
internal fun FanLineTop(x: SocialPostEntity) {
    val m = LocalFans.current ?: return; val p = LifaTheme.colors
    if (!m.crowd || !m.showFans) return
    val n = rememberFanLikes(x); if (n <= 0) return
    val show by animateIntAsState(n, tween(600), label = "likes")
    Text("${FanSim.short(show)} 片葉子", style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(bottom = 3.dp))
}
/** 大家說的：最上面一則，和總共幾則 */
@Composable
internal fun FanTalk(x: SocialPostEntity, onOpen: () -> Unit) {
    val p = LifaTheme.colors; val said = rememberFanSaid(x); if (said.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = 6.dp).clickable(onClick = onOpen)) {
        if (said.size > 1) Text("看大家說的 ${said.size} 則", style = MaterialTheme.typography.labelLarge, color = p.ink3)
        val s = said.first(); Row(Modifier.padding(top = 3.dp)) { Text(s.fan.id, style = MaterialTheme.typography.labelLarge, color = p.ink); Text("　${s.text}", style = MaterialTheme.typography.bodyMedium, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

/** 貼文頁裡大家的留言；你可以喜歡，也可以回 */
@Composable
internal fun FanThread(x: SocialPostEntity, likes: Map<String, Boolean>, onLike: (String) -> Unit, onReply: (String) -> Unit) {
    val p = LifaTheme.colors; val said = rememberFanSaid(x); val cast = LocalCast.current
    if (said.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("大家說的 ${said.size}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 8.dp, start = 6.dp))
        said.asReversed().forEachIndexed { i, s ->
            val k = "${x.id}#${s.fan.id}"; val on = likes[k] == true
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.Top) {
                FaceDot(fanFace(s.fan), 34.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row { Text(s.fan.id, style = MaterialTheme.typography.labelLarge, color = p.ink); if (LifeBook.pack.fans.any { it.id == s.fan.id }) Text("　常來", style = MaterialTheme.typography.labelSmall, color = p.inkOf(p.sakura)) }
                    Text(s.text, style = MaterialTheme.typography.bodyLarge, color = p.ink)
                    Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) { Text(ago(minutesSince(x.at) - s.min), style = MaterialTheme.typography.labelSmall, color = p.ink3); Text("回覆", style = MaterialTheme.typography.labelSmall, color = p.ink2, modifier = Modifier.clickable { onReply(s.fan.id) }) }
                    s.by?.let { b -> Row(Modifier.padding(top = 8.dp)) { FaceDot(fanFace(b), 26.dp); Spacer(Modifier.width(8.dp)); Column { Text(b.id, style = MaterialTheme.typography.labelMedium, color = p.ink2); Text(s.byText, style = MaterialTheme.typography.bodyMedium, color = p.ink) } } }
                    if (s.reply.isNotBlank()) Row(Modifier.padding(top = 8.dp)) { FaceDot(cast.her, 26.dp); Spacer(Modifier.width(8.dp)); Text(s.reply, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.clip(RoundedCornerShape(topStart = 5.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)).background(p.mix(cast.her.color, 0.2f)).padding(horizontal = 12.dp, vertical = 7.dp)) }
                }
                TeaIcon("leaf", if (on) "收回喜歡" else "喜歡", dim = !on, size = 20.dp) { SoundFx.play(if (on) Cue.UNLIKE else Cue.LIKE); onLike(k) }
            }
        }
    }
}
private fun ago(m: Long): String = if (m < 2) "剛剛" else if (m < 60) "$m 分鐘" else if (m < 1440) "${m / 60} 小時" else "${m / 1440} 天"

/** 粉絲頁：這陣子的曲線、里程碑、熟面孔 */
@Composable
internal fun FansPage(d: TeaData, who: String) {
    val p = LifaTheme.colors; val m = LocalFans.current ?: return; val mine = who == TeaWho.ME
    val f = if (mine) LocalCast.current.me else LocalCast.current.her
    val rows = d.vm.recs(HerRec.FANS).sortedBy { it.id }.takeLast(30)
    val pts = rows.map { if (mine) it.num2 else it.num }
    val now = if (mine) m.myFans else m.fans
    val next = FanSim.MARKS.firstOrNull { it > now } ?: now
    val likes = d.feed.filter { it.author == who && it.kind != "story" }.take(40).map { it to FanSim.likes(it.id, now, minutesSince(it.at), mine) }.sortedByDescending { it.second }.take(3)
    Column(Modifier.fillMaxSize()) {
        TeaTop("${f.name}的粉絲", d, icon = "heart")
        androidx.compose.foundation.lazy.LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                LifaCard(accent = f.color) {
                    Row(verticalAlignment = Alignment.CenterVertically) { FaceDot(f, 58.dp); Spacer(Modifier.width(14.dp)); Column { BigNumber(FanSim.short(now)); Hint(if (pts.size > 1) (pts.last() - pts[pts.size - 2]).toInt().let { if (it >= 0) "昨天多了 $it 個人" else "昨天有 ${-it} 個人整理了名單" } else "從今天開始記") } }
                    if (pts.size > 2) Canvas(Modifier.fillMaxWidth().height(110.dp).padding(top = 14.dp)) {
                        val lo = pts.min(); val hi = max(pts.max(), lo + 10); val w = size.width / (pts.size - 1)
                        val o = pts.mapIndexed { i, v -> Offset(i * w, (size.height - 10) * (1 - ((v - lo) / (hi - lo)).toFloat()) + 5) }
                        val line = Path().apply { moveTo(o[0].x, o[0].y); for (i in 1 until o.size) { val c = (o[i - 1].x + o[i].x) / 2; cubicTo(c, o[i - 1].y, c, o[i].y, o[i].x, o[i].y) } }
                        drawPath(Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }, Brush.verticalGradient(listOf(f.color.copy(alpha = 0.35f), Color.Transparent))); drawPath(line, f.color, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); drawCircle(p.surface, 7.dp.toPx(), o.last()); drawCircle(f.color, 5.dp.toPx(), o.last())
                    }
                    Text("離 ${FanSim.short(next)} 還有 ${next - now}", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp)); LifaProgressBar(now.toFloat() / next, Modifier.padding(top = 6.dp), color = f.color)
                }
            }
            if (likes.isNotEmpty()) { item { SectionHeader("最多葉子的") }; items(likes.size) { i -> val (x, n) = likes[i]; Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface).clickable { d.nav.go("post/${x.id}") }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) { PostThumb(x, 58.dp); Text(x.text.ifBlank { "一張照片" }, style = MaterialTheme.typography.bodyMedium, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 12.dp)); LifaIcon("leaf", null, size = 18.dp); Text(" ${FanSim.short(n)}", style = MaterialTheme.typography.labelLarge, color = p.ink) } } }
            item { SectionHeader("常來的人") }
            items(LifeBook.pack.fans.size) { i -> val x = LifeBook.pack.fans[i]; ListRowFan(x) }
            item { Hint("這些人都是 App 裡寫好的角色。人數只跟貼文有關，你休息多久都不會因此變少。不想看數字，可以到茶話設定收起來。") }
        }
    }
}
@Composable
private fun ListRowFan(x: Fan) { val p = LifaTheme.colors; Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) { FaceDot(fanFace(x), 42.dp); Spacer(Modifier.width(12.dp)); Column { Text(x.id, style = MaterialTheme.typography.titleSmall, color = p.ink); Hint(x.name + when (x.tone) { "cp" -> ""; "funny" -> "・總是在講笑話"; "warm" -> "・每篇都會來"; "artist" -> "・也在畫畫"; "cat" -> "・養了很多貓"; else -> "・安靜地按葉子" }) } } }

/** 她的檔案：帳號、自介、人數、口癖、絕對不會說的話。全部可以改。 */
@Composable
internal fun HerEditSheet(d: TeaData, onClose: () -> Unit) {
    val m = LocalFans.current ?: return
    val t = d.vm.rows("tulpas") { it.tulpaDao().observeAll() }.let { l -> l.firstOrNull { "霖蘅" in it.name } ?: l.firstOrNull() }
    CrudSheet(
        "${LocalCast.current.her.name}的檔案",
        listOf(
            FieldSpec.Picture("pic", "頭像"), FieldSpec.Text("name", "名字", required = true), FieldSpec.Text("handle", "帳號"), FieldSpec.ColorPick("color", "她的顏色"),
            FieldSpec.Text("bio", "自我介紹", multiline = true), FieldSpec.Text("link", "連結（顯示用）"),
            FieldSpec.Number("fans", "粉絲", max = 99_999_999.0), FieldSpec.Number("following", "追蹤中", max = 99_999.0), FieldSpec.Number("myFans", "你的粉絲", max = 99_999_999.0),
            FieldSpec.Lines("own", "她會主動跟你說的話", hint = "一行一句，會混在她平常的私訊裡"), FieldSpec.Lines("never", "她絕對不會說的話", hint = "一行一句，整句一樣的就不會再出現；長按訊息選「這不像她」也會加進來"),
        ),
        mapOf("pic" to t?.imageUri.orEmpty(), "name" to (t?.name ?: "霖蘅"), "handle" to m.handle, "color" to (t?.colorHex ?: "#4FB3A5"), "bio" to d.meta.r.d("herBio").ifBlank { "本體是白鷺。一把青竹折扇，一封用苔蘚寫的信。" }, "link" to m.link, "fans" to m.fans.toDouble(), "following" to m.following.toDouble(), "myFans" to m.myFans.toDouble(), "own" to m.own, "never" to m.never),
        onClose, { v ->
            d.vm.exec {
                teaSet("herBio" to v.str("bio").trim())
                herSet("handle" to v.str("handle").trim().removePrefix("@"), "link" to v.str("link").trim(), "fans" to "${v.int("fans")}", "following" to "${v.int("following")}", "myFans" to "${v.int("myFans")}", "own" to v.list("own").joinToString("\n"), "never" to v.list("never").joinToString("\n"))
                if (t != null) save(t.copy(name = v.str("name").trim(), imageUri = v.str("pic"), colorHex = v.str("color").ifBlank { t.colorHex }))
            }; null
        }, icon = "fan", isNew = false, note = "作息和活動在「她的一天」。照片換了，貼文和通話畫面會一起換。",
    )
}
