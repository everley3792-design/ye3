// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/OcMore.kt
package app.everley.lifaos.ui.screens.manifest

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
import androidx.compose.ui.zIndex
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
import app.everley.lifaos.data.repository.setBirthday
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.ui.screens.tea.TeaSheet
import java.time.LocalDate

/** 角色檔案的欄位：[open] 是給別人看的設定圖上可以放的 */
internal class Pf(val key: String, val name: String, val hint: String = "", val open: Boolean = true)
internal val PROFILE = listOf(
    "基本" to listOf(Pf("age", "年紀", "例如：二十出頭、三百歲"), Pf("birth", "生日", "例如：3/14"), Pf("cm", "身高（公分）", "只填數字"), Pf("gender", "性別"), Pf("job", "在做什麼"), Pf("home", "住在哪裡"), Pf("voice", "聲音像什麼", "例如：剛睡醒的大提琴")),
    "喜好" to listOf(Pf("like", "喜歡"), Pf("hate", "不喜歡"), Pf("food", "愛吃的"), Pf("skill", "很會"), Pf("weak", "不太會"), Pf("habit", "小習慣")),
    "說話" to listOf(Pf("talk", "說話的方式", "例如：句子很短，生氣反而更有禮貌"), Pf("call", "怎麼叫別人"), Pf("tail", "口頭禪、語助詞"), Pf("lang", "會說什麼語言")),
    "心裡" to listOf(Pf("want", "想要的", open = false), Pf("fear", "害怕的", open = false), Pf("lie", "相信的謊話", "例如：不夠有用就會被丟掉", false), Pf("secret", "祕密", open = false), Pf("song", "他的歌")),
    "畫的時候" to listOf(Pf("must", "一定要畫到的", "例如：左耳缺一角、尾巴尖是白的"), Pf("ban", "不要畫成"), Pf("mat", "質感和材質")),
)

@Composable
internal fun ProfileCards(scope: AppScope, o: OcEntity, x: RecordEntity, ocs: List<OcEntity>, all: List<RecordEntity>) {
    val vm = scope.vm; val p = LifaTheme.colors; var edit by remember { mutableStateOf<Int?>(null) }; val c = o.palette.firstOrNull()?.let { hexColor(it) } ?: p.sakura
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PROFILE.forEachIndexed { i, (n, l) -> val got = l.filter { x.d("pf_" + it.key).isNotBlank() }
            LifaCard(onClick = { edit = i }) { Row(verticalAlignment = Alignment.CenterVertically) { Text(n, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); LifaIcon("edit", "改$n", size = 18.dp, tint = p.ink3) }
                if (got.isEmpty()) Hint(listOf("他幾歲、多高、住在哪裡？", "他看到什麼會停下腳步？", "他怎麼叫你？", "他最怕別人發現什麼？", "別人畫他的時候最常畫錯哪裡？")[i]) else got.forEach { f -> Row(Modifier.padding(top = 6.dp)) { Text(f.name, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.width(104.dp)); Text(x.d("pf_" + f.key), style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f)) } }
                if (i == 0) Regex("(\\d{1,2})\\s*[/月.-]\\s*(\\d{1,2})").find(x.d("pf_birth"))?.let { m -> val mo = m.groupValues[1].toInt(); val d = m.groupValues[2].toInt(); if (mo in 1..12 && d in 1..31) { val today = TimeUtil.today(); val next = listOf(today.year, today.year + 1).mapNotNull { y -> runCatching { LocalDate.of(y, mo, d) }.getOrNull() }.firstOrNull { !it.isBefore(today) }; if (next != null) Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { Hint("生日還有 ${TimeUtil.daysBetween(today, next)} 天", Modifier.weight(1f)); NookButton("放進倒數", { vm.save(RecordEntity("cd_oc_${o.id}", "countdown", "${o.name}的生日", until = next.toString(), tag = o.palette.firstOrNull() ?: "#F2B23A"), "倒數") }, kind = ButtonKind.GHOST, small = true) } } }
            } }
        val tall = ocs.mapNotNull { z -> val r = if (z.id == o.id) x else all.firstOrNull { it.refId == z.id }; Regex("\\d{2,3}").find(r?.d("pf_cm").orEmpty())?.value?.toIntOrNull()?.takeIf { it in 5..400 }?.let { z to it } }.sortedBy { it.second }
        if (tall.isNotEmpty()) LifaCard { Text("站在一起", style = MaterialTheme.typography.titleMedium, color = p.ink); HeightChart(tall, o.id, c) }
    }
    edit?.let { i -> val (n, l) = PROFILE[i]; CrudSheet("${o.name}・$n", l.map { FieldSpec.Text(it.key, it.name, placeholder = it.hint, multiline = i in 1..3 && it.key !in setOf("food", "song", "lang")) }, l.associate { it.key to x.d("pf_" + it.key) }, { edit = null }, { v -> var r = x; l.forEach { r = r.with("pf_" + it.key to v.str(it.key).trim()) }; vm.save(r); if (i == 0 && app.everley.lifaos.data.local.seed.RainneSetup.isRainne(o.name)) Regex("(\\d{1,2})\\s*[/月.-]\\s*(\\d{1,2})").find(r.d("pf_birth"))?.let { m -> vm.exec { setBirthday("her", m.groupValues[1].padStart(2, '0') + "-" + m.groupValues[2].padStart(2, '0')) } }; null }, icon = "person", isNew = false) }
}

/** 身高表：旁邊放一扇兩百公分的門當尺 */
@Composable
internal fun HeightChart(l: List<Pair<OcEntity, Int>>, me: String, tint: Color) {
    val p = LifaTheme.colors; val max = maxOf(210, l.maxOf { it.second } + 10)
    Row(Modifier.padding(top = 12.dp).sideScroll(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val H = 210.dp
        Column(horizontalAlignment = Alignment.CenterHorizontally) { Canvas(Modifier.width(54.dp).height(H * 200 / max)) { drawRoundRect(p.wood, cornerRadius = CornerRadius(8.dp.toPx()), alpha = 0.5f); drawRoundRect(p.wood, Offset(size.width * 0.14f, size.height * 0.06f), Size(size.width * 0.72f, size.height * 0.4f), CornerRadius(5.dp.toPx()), alpha = 0.5f); drawRoundRect(p.wood, Offset(size.width * 0.14f, size.height * 0.52f), Size(size.width * 0.72f, size.height * 0.42f), CornerRadius(5.dp.toPx()), alpha = 0.5f); drawCircle(p.star, 4.dp.toPx(), Offset(size.width * 0.84f, size.height * 0.52f)) }; Text("門", style = MaterialTheme.typography.labelMedium, color = p.ink2); Text("200", fontFamily = Fredoka, style = MaterialTheme.typography.labelSmall, color = p.ink3) }
        l.forEach { (o, cm) -> val c = o.palette.firstOrNull()?.let { hexColor(it) } ?: tint; Column(horizontalAlignment = Alignment.CenterHorizontally) { val hh = H * cm / max; val w = (hh * 0.36f).coerceIn(24.dp, 74.dp); Box(Modifier.width(w).height(hh), contentAlignment = Alignment.TopCenter) { Canvas(Modifier.fillMaxSize()) { val r = size.width * 0.5f; drawRoundRect(c, Offset(0f, minOf(r * 1.5f, size.height * 0.3f)), Size(size.width, size.height - minOf(r * 1.5f, size.height * 0.3f)), CornerRadius(size.width * 0.42f), alpha = if (o.id == me) 0.85f else 0.45f) }; Portrait(o.imageUri, Modifier, size = minOf(w, hh * 0.45f), background = p.mix(c, 0.6f)) { Text(app.everley.lifaos.ui.i18n.Lang.t(o.name).take(1), color = p.ink) } }; Text(o.name, style = MaterialTheme.typography.labelMedium, color = p.ink, maxLines = 1, modifier = Modifier.widthIn(max = 80.dp)); Text("$cm", fontFamily = Fredoka, style = MaterialTheme.typography.labelSmall, color = p.ink3) } }
    }
}
