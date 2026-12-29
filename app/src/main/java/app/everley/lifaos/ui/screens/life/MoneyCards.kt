// File: app/src/main/java/app/everley/lifaos/ui/screens/life/MoneyCards.kt
package app.everley.lifaos.ui.screens.life

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.AccountEntity
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.rememberLoop
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import kotlin.math.PI
import kotlin.math.sin

/** 這週還能花：一個數字就好。點一下可以改固定支出、看算法。 */
@Composable
fun SafeSpendCard(vm: LifaViewModel, modifier: Modifier = Modifier, compact: Boolean = false) {
    val p = LifaTheme.colors
    val s by vm.safe.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    var edit by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.mix(p.star, 0.24f)).clickable(role = Role.Button) {
            LifaMessenger.ask(
                "能花的帳戶裡有 ${GameMath.formatNt(s.pot)}，這個月還沒付的固定支出是 ${GameMath.formatNt(s.fixedLeft)}，剩下的平均分到這個月剩下的幾週。\n這週一共 ${GameMath.formatNt(s.week)}，已經用了 ${GameMath.formatNt(s.spent)}。",
                listOf("知道了", "改固定支出"), who = "這週還能花",
            ) { if (it == 1) edit = true }
        }.padding(horizontal = 18.dp, vertical = if (compact) 12.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LifaIcon("bells", null, size = if (compact) 34.dp else 44.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("這週還能花", style = MaterialTheme.typography.labelLarge, color = p.ink2)
            Text(GameMath.formatNt(s.left), style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displaySmall, color = p.ink)
        }
        LifaIcon("chev", null, size = 18.dp, tint = p.ink3)
    }
    if (edit) CrudSheet(
        "每個月的固定支出", listOf(FieldSpec.Number("fixed", "加起來大約多少", hint = "手機費、房租、飼料這些一定要付的", max = 500_000.0)), mapOf("fixed" to rules.fixedMonthlyTwd),
        onDismiss = { edit = false }, icon = "wallet", isNew = false, onSave = { v -> vm.save(rules.copy(fixedMonthlyTwd = v.int("fixed")), "固定支出"); null },
    )
}

/** 玻璃罐：裡面的高度是目前餘額和目標的比例，水面會輕輕晃。 */
@Composable
fun JarArt(level: Float, color: Color, size: Dp, modifier: Modifier = Modifier) {
    val lv by animateFloatAsState(level.coerceIn(0.04f, 1f), tween(LifaTheme.motion.ms(900)), label = "jar")
    val wave = rememberLoop(0f, 1f, 3600, reverse = false, linear = true)
    Canvas(modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val body = Path().apply { addRoundRect(RoundRect(Rect(w * 0.12f, h * 0.2f, w * 0.88f, h * 0.96f), CornerRadius(w * 0.22f))) }
        drawPath(body, Color.White.copy(alpha = 0.75f))
        clipPath(body) {
            val top = h * (0.96f - 0.68f * lv)
            val water = Path().apply {
                moveTo(0f, h); lineTo(0f, top)
                for (i in 0..24) { val x = w * i / 24f; lineTo(x, top + sin((i / 24f * 2 + wave.value * 2) * PI).toFloat() * h * 0.014f) }
                lineTo(w, h); close()
            }
            drawPath(water, color)
            for (i in 0 until 6) { val x = w * (0.24f + i * 0.105f); val y = h * 0.93f - (i % 3) * h * 0.12f; if (y > top + h * 0.05f) { drawCircle(Color(0xFFFFE08A), w * 0.052f, Offset(x, y)); drawCircle(Color(0x55B9822C), w * 0.052f, Offset(x, y), style = Stroke(w * 0.012f)) } }
            drawRoundRect(Color.White.copy(alpha = 0.45f), Offset(w * 0.2f, h * 0.32f), Size(w * 0.07f, h * 0.42f), CornerRadius(w * 0.04f))
        }
        drawPath(body, Color(0x665B4636), style = Stroke(w * 0.022f))
        drawRoundRect(Color(0xFFD9A55A), Offset(w * 0.24f, h * 0.07f), Size(w * 0.52f, h * 0.13f), CornerRadius(w * 0.05f))
    }
}

@Composable
fun JarTile(a: AccountEntity, balance: Long, spent: Long, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val c = hexColor(a.colorHex)
    Column(Modifier.width(126.dp).clip(RoundedCornerShape(28.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.TAP); onClick() }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box { JarArt(if (a.goalTwd > 0) balance.toFloat() / a.goalTwd else if (balance > 0) 0.5f else 0f, c, 86.dp); if (a.protectedFloor) LifaIcon("shield", "受保護", Modifier.align(Alignment.TopEnd), size = 22.dp) }
        Text(a.name, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1, softWrap = false, autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = androidx.compose.ui.unit.TextUnit(10f / androidx.compose.ui.platform.LocalDensity.current.fontScale, androidx.compose.ui.unit.TextUnitType.Sp), maxFontSize = MaterialTheme.typography.labelLarge.fontSize), overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        Text(GameMath.formatNt(balance), style = MaterialTheme.typography.titleMedium, color = p.ink)
        Text(if (a.goalTwd > 0) "目標 ${GameMath.formatNt(a.goalTwd)}" else if (spent > 0) "本月 −${GameMath.formatNt(spent)}" else "收入的 ${a.ratio}%", style = MaterialTheme.typography.labelSmall, color = p.ink3, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** 還在用原本三個帳戶名稱的話，問一次要不要換成「生活、毛孩、夢想」。錢都留在原本的罐子裡。 */
@Composable
fun JarsHint(vm: LifaViewModel, accounts: List<AccountEntity>) {
    val p = LifaTheme.colors
    val old = listOf("acc_survival", "acc_hotel", "acc_fun").mapNotNull { id -> accounts.firstOrNull { it.id == id } }
    if (old.size < 3 || old.any { it.name in setOf("毛孩", "夢想", "生活") }) return
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.mix(p.leaf, 0.18f)).clickable {
        LifaMessenger.ask("換成三個小罐子嗎？\n・${old[2].name} → 生活（收入的 50%）\n・${old[0].name} → 毛孩（30%，受保護）\n・${old[1].name} → 夢想（20%）\n裡面的錢都不會動，比例之後可以自己調。", listOf("換成小罐子", "維持原本的"), who = "記帳本") { i ->
            if (i == 0) vm.exec {
                save(old[2].copy(name = "生活", ratio = 50, kind = "fun")); save(old[0].copy(name = "毛孩", ratio = 30)); save(old[1].copy(name = "夢想", ratio = 20))
                LifaMessenger.banner("三個小罐子放好了", "記帳本", "jar")
            }
        }
    }.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LifaIcon("jar", null, size = 34.dp)
        Column(Modifier.weight(1f)) { Text("三個小罐子", style = MaterialTheme.typography.titleSmall, color = p.ink); Text("生活、毛孩、夢想。收到錢的時候，會自動幫你分好。", style = MaterialTheme.typography.bodySmall, color = p.ink2) }
        LifaIcon("chev", null, size = 18.dp, tint = p.ink3)
    }
}

/** 家裡的錢：這個月幫家裡記的，和自己的分開。 */
@Composable
fun HomeMoneyCard(total: Long, onShow: () -> Unit) {
    val p = LifaTheme.colors
    if (total <= 0) return
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface).clickable(onClick = onShow).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon("home", null, size = 32.dp); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text("家裡的錢　${GameMath.formatNt(total)}", style = MaterialTheme.typography.titleSmall, color = p.ink); Text("這個月幫家裡記的，不算在你的帳上。", style = MaterialTheme.typography.bodySmall, color = p.ink2) }
        LifaIcon("chev", null, size = 18.dp, tint = p.ink3)
    }
}
