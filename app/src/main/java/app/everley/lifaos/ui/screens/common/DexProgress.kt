// File: app/src/main/java/app/everley/lifaos/ui/screens/common/DexProgress.kt
package app.everley.lifaos.ui.screens.common

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor

/** 紀錄型 App 頂端的收藏進度（網頁版 dexCard）：離下一枚印章還有多少、會練到哪個技能。 */
@Composable
fun DexProgress(vm: LifaViewModel, label: String, unit: String, n: Int, skillId: String, marks: List<Int>, tip: String, total: Int = 0) {
    val p = LifaTheme.colors
    val skills by vm.skills.collectAsStateWithLifecycle()
    val sk = skills.firstOrNull { it.id == skillId }
    val next = marks.firstOrNull { it > n }
    val target = (next ?: if (total > 0) total else n).coerceAtLeast(1)
    LifaCard(padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
            Text("$n" + (if (total > 0) " / $total" else "") + " $unit", style = MaterialTheme.typography.labelLarge.copy(fontFamily = Fredoka), color = p.ink2)
        }
        LifaProgressBar(n.toFloat() / target, Modifier.padding(vertical = 7.dp), color = p.star, height = 10.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Hint(when { next != null -> "再 ${next - n} $unit，就能蓋下新的印章。"; total in 1..n -> "全部收集完成了！"; else -> "印章都蓋滿了，接下來是純粹的收藏。" }, Modifier.weight(1f))
            if (sk != null) TagChip("${sk.name} Lv.${sk.level}", icon = sk.icon, accent = hexColor(sk.colorHex))
        }
        Hint(tip, Modifier.padding(top = 4.dp))
    }
}
