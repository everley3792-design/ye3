// File: app/src/main/java/app/everley/lifaos/ui/components/Navigation.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.ui.theme.LifaTheme

data class TabItem(val route: String, val label: String, val icon: String, val badge: Int = 0)

/**
 * 底部膠囊分頁列：首頁／冒險／顯化／市集（與網頁版的 8 區相通，其他 4 區從首頁進）。
 * 留出右邊給閃電快捷鈕。每個分頁熱區 ≥ 56dp。
 */
@Composable
fun CapsuleTabBar(tabs: List<TabItem>, current: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val feedback = rememberTapFeedback(Cue.TAP)
    Row(
        modifier.navigationBarsPadding().padding(start = 12.dp, end = 84.dp, bottom = 10.dp).fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(50), ambientColor = p.shadow, spotColor = p.shadow)
            .clip(RoundedCornerShape(50)).background(p.surface).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { t ->
            val on = t.route == current
            val w by animateFloatAsState(if (on) 1.6f else 1f, if (LifaTheme.motion.enabled) spring(stiffness = 600f) else tween(0), label = "tabw")
            Row(
                Modifier.weight(w).defaultMinSize(minHeight = 52.dp).clip(RoundedCornerShape(50)).background(if (on) p.mint else Color.Transparent)
                    .clickable(role = Role.Tab) { feedback(); onSelect(t.route) }.semantics { selected = on; contentDescription = t.label }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box {
                    LifaIcon(t.icon, null, size = 22.dp, tint = if (on) p.onMint else p.ink2)
                    if (t.badge > 0) CountBadge(t.badge, Modifier.align(Alignment.TopEnd).padding(start = 14.dp).size(16.dp))
                }
                if (on) {
                    Spacer(Modifier.width(6.dp))
                    Text(t.label, style = MaterialTheme.typography.labelLarge, color = p.onMint, maxLines = 1, overflow = TextOverflow.Clip)
                }
            }
        }
    }
}

data class QuickAction(val label: String, val icon: String, val color: Color, val onClick: () -> Unit)

/**
 * 右下角閃電快捷鈕：一鍵展開「快速記帳／5 分鐘起步鐘／立即覆寫／抽一張籤」。
 * 展開後從下往上排成大按鈕，拇指不用移動太遠。
 */
@Composable
fun QuickFab(actions: List<QuickAction>, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    var open by remember { mutableStateOf(false) }
    val rot by animateFloatAsState(if (open) 135f else 0f, tween(LifaTheme.motion.ms(240)), label = "fab")
    val feedback = rememberTapFeedback(Cue.POP)
    Column(modifier.navigationBarsPadding().padding(end = 14.dp, bottom = 12.dp), horizontalAlignment = Alignment.End) {
        AnimatedVisibility(visible = open, enter = fadeIn() + scaleIn(initialScale = 0.8f), exit = fadeOut() + scaleOut(targetScale = 0.8f)) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                actions.forEach { a ->
                    Row(
                        Modifier.defaultMinSize(minHeight = 52.dp).shadow(6.dp, RoundedCornerShape(50), ambientColor = p.shadow, spotColor = p.shadow)
                            .clip(RoundedCornerShape(50)).background(p.surface).clickable(role = Role.Button) { open = false; feedback(); a.onClick() }
                            .padding(start = 8.dp, end = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(a.color), contentAlignment = Alignment.Center) { LifaIcon(a.icon, null, size = 20.dp, tint = p.ink) }
                        Spacer(Modifier.width(10.dp))
                        Text(a.label, style = MaterialTheme.typography.labelLarge, color = p.ink)
                    }
                }
            }
        }
        Box(
            Modifier.size(62.dp).shadow(10.dp, CircleShape, ambientColor = p.shadow, spotColor = p.shadow).clip(CircleShape).background(p.star)
                .border(3.dp, p.surface, CircleShape).clickable(role = Role.Button) { feedback(); open = !open }
                .semantics { contentDescription = if (open) "收起快捷鈕" else "展開快捷鈕：記帳、起步鐘、覆寫、抽籤" },
            contentAlignment = Alignment.Center,
        ) {
            LifaIcon(if (open) "plus" else "bolt", null, size = 30.dp, tint = p.onStar, modifier = Modifier.rotate(if (open) rot else 0f))
        }
    }
}

/** 頁首（網頁版 .page-head）：46dp 白色返回圓鈕＋App 色膠囊標題（白圓底的彩色圖示）。 */
@Composable
fun ScreenHeader(title: String, icon: String, onBack: (() -> Unit)?, modifier: Modifier = Modifier, accent: Color = LifaTheme.app, trailing: (@Composable () -> Unit)? = null) {
    val p = LifaTheme.colors
    Row(modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            IconCircleButton("back", "返回", onBack, size = 46.dp, background = p.surface, tint = p.ink)
            Spacer(Modifier.width(10.dp))
        }
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(50)).background(p.mix(accent, if (p.isDark) 0.38f else 0.52f)).dashedInner(p.surface.copy(alpha = if (p.isDark) 0.25f else 0.75f)).padding(start = 5.dp, end = 18.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(p.surface), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 30.dp, tint = accent) }
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) { Spacer(Modifier.width(8.dp)); trailing() }
    }
}

/**
 * 全域快速輸入：「奶茶 65」直接記一筆、「完成 喝水」新增並完成一個微任務。
 * 實際解析由 data 層的 QuickInputParser 負責，這裡只收文字。
 */
@Composable
fun QuickInputBar(onSubmit: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "試試：奶茶 65、完成 喝水、新增 洗一個杯子") {
    val p = LifaTheme.colors
    var text by remember { mutableStateOf("") }
    val submit = { if (text.isNotBlank()) { onSubmit(text.trim()); text = "" } }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = text, onValueChange = { text = it }, singleLine = true,
            placeholder = { Text(placeholder, color = p.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { LifaIcon("search", null, size = 20.dp, tint = p.ink2) },
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.mint, unfocusedBorderColor = p.line, focusedContainerColor = p.surface, unfocusedContainerColor = p.surface, focusedTextColor = p.ink, unfocusedTextColor = p.ink, cursorColor = p.mint),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        IconCircleButton("send", "送出快速輸入", { submit() }, background = p.mint, tint = p.onMint, size = 52.dp)
    }
}

/** 區域內的分頁列（例如「市集」裡的商城／扭蛋／冷靜箱／口袋／轉盤）。 */
@Composable
fun HubTabRow(tabs: List<TabItem>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier, menu: ((String) -> List<QuickItem>)? = null) {
    ChoiceChipRow(
        options = tabs.map { ChipOption(it.route, it.label, it.icon, it.badge) },
        selected = selected, onSelect = onSelect, modifier = modifier, menu = menu,
    )
}

/** 分隔線（網頁版 .divider：3dp 圓點虛線）。 */
@Composable
fun SoftDivider(modifier: Modifier = Modifier) {
    val c = LifaTheme.colors.line2
    androidx.compose.foundation.Canvas(modifier.fillMaxWidth().padding(vertical = 10.dp).height(3.dp)) {
        val r = size.height / 2; var x = r
        while (x < size.width) { drawCircle(c, r, androidx.compose.ui.geometry.Offset(x, r)); x += r * 4 }
    }
}
