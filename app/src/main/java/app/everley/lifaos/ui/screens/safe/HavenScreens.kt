// File: app/src/main/java/app/everley/lifaos/ui/screens/safe/HavenScreens.kt
package app.everley.lifaos.ui.screens.safe

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.NoisePlayer
import app.everley.lifaos.data.local.entity.JournalEntity
import app.everley.lifaos.data.local.entity.SelfCareItemEntity
import app.everley.lifaos.data.preferences.NoiseKind
import app.everley.lifaos.data.repository.completeEscape
import app.everley.lifaos.data.repository.logSelfCare
import app.everley.lifaos.data.repository.setGenderImageId
import app.everley.lifaos.data.repository.setGenderSpectrum
import app.everley.lifaos.data.repository.setSocialBattery
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.BarChart
import app.everley.lifaos.ui.components.BarDatum
import app.everley.lifaos.ui.components.BreathingHalo
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 情緒狀態：(名稱, 圖示, 顏色, 高度 1–4) */
private val MOOD_STATES = listOf(
    listOf("鬱期", "cloud", "#8B9DF2", "1"), listOf("平穩", "leaf", "#56BA5A", "2"),
    listOf("輕躁", "sun", "#FFB84D", "3"), listOf("高張力", "bolt", "#F7A48B", "4"),
)
private val BODY_PEACE = listOf(
    "這個身體今天也載著我走了好遠，謝謝它。",
    "我不用喜歡身體的每一處，只要對它溫柔一點。",
    "身體不是作品，是家。",
    "累了就休息，這是身體在說話，我聽見了。",
    "今天穿得舒服就好，舒服就是好看。",
)

// ───────────────────────────── 鎖 ─────────────────────────────

/** 手機本來的解鎖方式都可以：指紋、臉，或手機的圖形、密碼。 */
private const val PHONE_LOCK = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

private fun Context.findActivity(): FragmentActivity? {
    var c: Context? = this
    while (c is ContextWrapper) { if (c is FragmentActivity) return c; c = c.baseContext }
    return null
}

/** 私密的地方還鎖著嗎？鎖著的時候，茶話、日記、安全屋的內容也不能出現在首頁、搜尋和別的頁面。 */
@Composable
fun sealedNow(vm: LifaViewModel): Boolean {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val open by vm.havenUnlocked.collectAsStateWithLifecycle()
    return prefs.lockEnabled && prefs.hasPin && !open
}

/** 頁面裡的一小塊私密內容：鎖著就只放一行字，按「打開」才問 PIN。 */
@Composable
fun SealedNote(vm: LifaViewModel, text: String, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    var ask by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon("lock", null, Modifier.padding(horizontal = 10.dp), size = 22.dp)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.weight(1f))
        NookButton("打開", { ask = true }, Modifier.padding(start = 8.dp), kind = ButtonKind.SOFT, small = true)
    }
    if (ask) androidx.compose.ui.window.Dialog({ ask = false }, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        app.everley.lifaos.ui.components.BarsTone(p.isDark)
        Box(Modifier.fillMaxSize().background(p.paper)) { PinGate(vm) { LaunchedEffect(Unit) { ask = false } } }
    }
}

/** 安全屋的門：有設 PIN 時要先輸入（或用生物辨識），解開後這次開啟 App 都不用再輸入。 */
@Composable
fun PinGate(vm: LifaViewModel, content: @Composable () -> Unit) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val unlocked by vm.havenUnlocked.collectAsStateWithLifecycle()
    if (!prefs.lockEnabled || !prefs.hasPin || unlocked) { content(); return }
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var buf by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    val canBio = remember(prefs.biometricEnabled) {
        prefs.biometricEnabled && BiometricManager.from(ctx).canAuthenticate(PHONE_LOCK) == BiometricManager.BIOMETRIC_SUCCESS
    }
    fun bio() {
        val act = ctx.findActivity() ?: return
        val prompt = BiometricPrompt(act, ContextCompat.getMainExecutor(act), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { vm.unlockHaven() }
        })
        prompt.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle("打開 Lifa").setAllowedAuthenticators(PHONE_LOCK).build())
    }
    LaunchedEffect(canBio) { if (canBio) bio() }
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        LifaIcon("lock", null, size = 40.dp, tint = p.inkOf(p.leaf))
        Text("這裡是你的私密空間", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp))
        Hint("輸入 PIN 碼", Modifier.padding(top = 4.dp))
        Row(Modifier.padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(maxOf(4, buf.length)) { i -> Box(Modifier.size(16.dp).clip(CircleShape).background(if (i < buf.length) p.leaf else p.surface2)) }
        }
        if (msg.isNotEmpty()) Text(msg, style = MaterialTheme.typography.bodySmall, color = p.ink2)
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "bio", "0", "del")
        keys.chunked(3).forEach { row ->
            Row(Modifier.widthIn(max = 300.dp).fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { k ->
                    Box(
                        Modifier.weight(1f).aspectRatio(1.4f).clip(RoundedCornerShape(22.dp)).background(if (k == "bio" && !canBio) p.paper else p.surface)
                            .clickable(role = Role.Button, enabled = k != "bio" || canBio) {
                                when (k) {
                                    "del" -> buf = buf.dropLast(1)
                                    "bio" -> bio()
                                    else -> if (buf.length < 8) {
                                        buf += k
                                        if (buf.length >= 4) {
                                            val tryPin = buf
                                            scope.launch {
                                                if (vm.verifyPin(tryPin)) msg = "" else if (tryPin.length >= 8) { msg = "好像不對，慢慢再試一次"; buf = "" } else msg = "還沒對上，可以繼續輸入或清除重打"
                                            }
                                        }
                                    }
                                }
                            }
                            .semantics { contentDescription = when (k) { "del" -> "刪除"; "bio" -> "生物辨識"; else -> k } },
                        contentAlignment = Alignment.Center,
                    ) {
                        when (k) {
                            "del" -> LifaIcon("back", null, size = 22.dp, tint = p.ink2)
                            "bio" -> if (canBio) LifaIcon("eye", null, size = 22.dp, tint = p.ink2)
                            else -> Text(k, fontSize = 24.sp, color = p.ink)
                        }
                    }
                }
            }
        }
        NookButton("清除重打", { buf = ""; msg = "" }, kind = ButtonKind.GHOST)
    }
}

// ───────────────────────────── 安全屋 ─────────────────────────────

/** 身心安全屋：社交電量、心情、性別光譜、環境再差也能完成的自我照顧、私密日記。 */
@Composable
fun SanctuaryScreen(scope: AppScope) {
    val vm = scope.vm
    PinGate(vm) { SanctuaryContent(scope) }
}

@Composable
private fun SanctuaryContent(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val player by vm.player.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val items = vm.rows("selfCareItems") { it.selfCareItemDao().observeAll() }
    val careLogs = vm.rows("selfCareLogs") { it.selfCareLogDao().observeAll() }
    val journals = vm.rows("journals") { it.journalDao().observeAll() }
    var bat by remember(player.socialBattery) { mutableFloatStateOf(player.socialBattery.toFloat()) }
    var checked by rememberSaveable { mutableStateOf(listOf<String>()) }
    var peace by rememberSaveable { mutableStateOf(BODY_PEACE.random()) }
    val genderImages = vm.rows("genderImages") { it.genderImageDao().observeAll() }
    var spectrum by remember(player.genderSpectrum) { mutableFloatStateOf(player.genderSpectrum.toFloat()) }
    var editImages by remember { mutableStateOf(false) }
    var editImage by remember { mutableStateOf<app.everley.lifaos.data.local.entity.GenderImageEntity?>(null) }
    var editItem by remember { mutableStateOf<SelfCareItemEntity?>(null) }
    var newItemLv by remember { mutableStateOf<Int?>(null) }
    var editJournal by remember { mutableStateOf<JournalEntity?>(null) }
    var newJournal by remember { mutableStateOf(false) }
    val today = TimeUtil.todayKey()
    val todayMood = journals.filter { TimeUtil.dateOf(it.at)?.toString() == today }.maxByOrNull { it.at }
    val batColor = when { bat < 20 -> p.indigo; bat < 50 -> p.ice; else -> p.leaf }

    ScreenList {
        item {
            LifaCard(accent = batColor) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("社交電量", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                    Text(if (bat < 20) "宇宙核准閉關中" else "${bat.toInt()}%", style = MaterialTheme.typography.labelLarge, color = p.inkOf(batColor))
                }
                Slider(bat, { bat = it; app.everley.lifaos.audio.SoundFx.slide(it / 100f) }, valueRange = 0f..100f, onValueChangeFinished = { val v = bat.toInt(); vm.exec { setSocialBattery(v) } }, colors = SliderDefaults.colors(thumbColor = batColor, activeTrackColor = batColor))
                Hint(when { bat < 20 -> "電量很低的時候，不回訊息、不出門、不解釋，都是被允許的。"; bat < 50 -> "留一點電給自己就好，邀約可以溫柔地延後。"; else -> "電量還不錯，想見誰就去見，累了隨時回來。" })
            }
        }
        item {
            LifaCard {
                Text("現在的情緒", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Spacer(Modifier.height(6.dp))
                MOOD_STATES.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                        pair.forEach { m ->
                            PillToggle(m[0], todayMood?.mood == m[0], {
                                val now = TimeUtil.nowIso()
                                vm.save(JournalEntity(id = TimeUtil.newId("jn"), at = now, mood = m[0], moodLevel = m[3].toInt(), genderFlow = player.genderImageId, updatedAt = now), "情緒：${m[0]}")
                                val e = vm.prefs.value.energy
                                if (m[3] == "1" && e != app.everley.lifaos.data.preferences.EnergyMode.LOW) LifaMessenger.ask("記下來了。今天只要照顧最基本的就好，Lv.1 清潔也是滿分。\n要切到低電量模式嗎？任務會只推薦 1～5 分鐘的，做到還有加碼。", listOf("切到低電量", "維持現在"), who = "Lifa") { k -> if (k == 0) vm.setEnergy(app.everley.lifaos.data.preferences.EnergyMode.LOW) }
                                if (m[3].toInt() >= 3 && e != app.everley.lifaos.data.preferences.EnergyMode.SURGE) LifaMessenger.ask("能量多的日子，記得喝水。\n要切到能量導流嗎？推薦會換成創作任務，花台幣的獎勵會先進冷靜箱。", listOf("切到導流", "維持現在"), who = "Lifa") { k -> if (k == 0) vm.setEnergy(app.everley.lifaos.data.preferences.EnergyMode.SURGE) }
                            }, Modifier.weight(1f), icon = m[1], accent = hexColor(m[2]))
                        }
                    }
                }
                Hint("只是記下來，沒有好壞。高張力的時候，記得冷靜箱會幫你擋住衝動購物。", Modifier.padding(top = 6.dp))
                NookButton("全部紀錄", { scope.open("moodHistory") }, kind = ButtonKind.GHOST, icon = "list")
            }
        }
        item {
            LifaCard(accent = p.sakura) {
                val img = genderImages.firstOrNull { it.id == player.genderImageId }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("今天的我：${img?.name ?: "流動中"}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                    Text("${spectrum.toInt()}", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                }
                Slider(spectrum, { spectrum = it; app.everley.lifaos.audio.SoundFx.slide(it / 100f) }, valueRange = 0f..100f, onValueChangeFinished = { val v = spectrum.toInt(); vm.exec { setGenderSpectrum(v) } },
                    colors = SliderDefaults.colors(thumbColor = img?.colorHex?.let { hexColor(it) } ?: p.sakura, activeTrackColor = p.sakura))
                Row(Modifier.fillMaxWidth()) {
                    listOf("柔和陰性", "中性流動", "俐落陽性").forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.weight(1f), textAlign = TextAlign.Center) }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    genderImages.forEach { g -> PillToggle(g.name, player.genderImageId == g.id, { val id = g.id; vm.exec { setGenderImageId(id) } }, accent = hexColor(g.colorHex)) }
                    PillToggle("編輯", false, { editImages = true }, icon = "edit")
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface).clickable(role = Role.Button) { peace = BODY_PEACE.filter { it != peace }.random() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("heart", null, size = 20.dp, tint = p.inkOf(p.sakura))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(peace, style = MaterialTheme.typography.bodyMedium, color = p.ink)
                        Text("身體和解肯定語・點一下換一句", style = MaterialTheme.typography.labelSmall, color = p.ink3)
                    }
                }
            }
        }
        item { SectionHeader("環境再差也能完成") }
        listOf(1 to "Lv.1 極簡救急", 2 to "Lv.2 完整洗護").forEach { (lv, label) ->
            val list = items.filter { it.level == lv }.sortedBy { it.sortOrder }
            val doneToday = careLogs.any { it.date == today && it.level == lv }
            item(key = "care_$lv") {
                LifaCard(accent = if (lv == 1) p.ice else null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                        NookButton("新增步驟", { newItemLv = lv }, kind = ButtonKind.GHOST, icon = "plus")
                    }
                    list.forEach { it2 ->
                        val on = it2.id in checked
                        Row(
                            Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Checkbox) { checked = if (on) checked - it2.id else checked + it2.id }.padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(24.dp).clip(CircleShape).background(if (on) p.leaf else p.surface2), contentAlignment = Alignment.Center) { if (on) LifaIcon("check", null, size = 16.dp, tint = p.surface) }
                            Spacer(Modifier.width(10.dp))
                            Text(it2.text, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f))
                            IconCircleButton("edit", "編輯步驟", { editItem = it2 }, size = 36.dp, background = p.surface)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (doneToday) Text("今天已經完成了，真的很棒。", style = MaterialTheme.typography.bodyMedium, color = p.inkOf(p.leaf))
                    else NookButton("完成 $label", {
                        val ids = checked.filter { id -> list.any { it.id == id } }
                        vm.act("照顧自己", "drop", popup = true, title = "$label 完成") { logSelfCare(lv, ids) }
                        checked = checked - ids.toSet()
                    }, Modifier.fillMaxWidth(), kind = if (lv == 1) ButtonKind.PRIMARY else ButtonKind.LEAF, icon = "check")
                    if (lv == 1) Hint("Lv.1 和 Lv.2 一樣算數、一樣有獎勵。", Modifier.padding(top = 4.dp))
                }
            }
        }
        item { AddHeader("私密日記", { newJournal = true }, "寫一篇") }
        val diary = journals.filter { it.text.isNotBlank() }.sortedByDescending { it.at }
        if (diary.isEmpty()) item { Hint("寫給自己看的，誰都看不到。") }
        diary.take(30).forEach { j -> item(key = j.id) { ListRow(j.text.lines().first().take(30), subtitle = "${TimeUtil.friendly(j.at)}・${j.mood}", icon = "book", iconTint = p.wood, onClick = { editJournal = j }) } }
        item { NookButton("我的平安卡", { scope.open("safety") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "buoy", big = true) }
        item { NookButton("逃離現實 3 分鐘", { scope.open("escape") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "umbrella", big = true) }
        if (prefs.lockEnabled && prefs.hasPin) item { NookButton("重新上鎖", { vm.lockHaven() }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "lock") }
    }

    val lv = newItemLv
    if (lv != null || editItem != null) {
        val base = editItem ?: SelfCareItemEntity(id = TimeUtil.newId("sc"), level = lv ?: 1, text = "", sortOrder = items.size)
        CrudSheet(
            title = if (editItem == null) "新增步驟" else "編輯步驟",
            fields = listOf(FieldSpec.Text("text", "步驟", required = true), FieldSpec.Pick("level", "放在哪一級", listOf(Option("1", "Lv.1 極簡救急"), Option("2", "Lv.2 完整洗護")))),
            initial = mapOf("text" to base.text, "level" to base.level.toString()),
            onDismiss = { newItemLv = null; editItem = null }, icon = "drop", isNew = editItem == null,
            onSave = { v -> vm.save(base.copy(text = v.str("text").trim(), level = v.str("level").toIntOrNull() ?: 1)); null },
            onDelete = editItem?.let { e -> { vm.delete(e) } },
        )
    }
    if (newJournal || editJournal != null) JournalEditor(vm, editJournal, player.genderImageId, scope.open) { newJournal = false; editJournal = null }
    if (editImages) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { editImages = false }) {
            Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().clip(app.everley.lifaos.ui.theme.LifaShape.card).background(p.paper).padding(16.dp)) {
                Text("心理性別形象", style = MaterialTheme.typography.titleMedium, color = p.ink)
                genderImages.forEach { g -> ListRow(g.name, icon = "heart", iconTint = hexColor(g.colorHex), onClick = { editImage = g }, modifier = Modifier.padding(top = 6.dp)) }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("新增", { editImage = app.everley.lifaos.data.local.entity.GenderImageEntity(id = TimeUtil.newId("gi"), name = "", sortOrder = genderImages.size) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "plus")
                    NookButton("關閉", { editImages = false }, Modifier.weight(1f), kind = ButtonKind.SOFT)
                }
            }
        }
    }
    editImage?.let { g ->
        CrudSheet(
            title = if (g.name.isBlank()) "新增形象" else "編輯形象", fields = listOf(FieldSpec.Text("name", "名稱", required = true), FieldSpec.ColorPick("colorHex", "顏色")),
            initial = mapOf("name" to g.name, "colorHex" to g.colorHex), onDismiss = { editImage = null }, icon = "heart", isNew = g.name.isBlank(),
            onSave = { v -> vm.save(g.copy(name = v.str("name").trim(), colorHex = v.str("colorHex").ifBlank { g.colorHex }), v.str("name").trim()); null },
            onDelete = if (g.name.isBlank()) null else ({ vm.delete(g) }),
        )
    }
}

@Composable
private fun JournalEditor(vm: LifaViewModel, j: JournalEntity?, gender: String, open: (String) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val base = j ?: JournalEntity(id = TimeUtil.newId("jn"), at = TimeUtil.nowIso(), genderFlow = gender)
    CrudSheet(
        title = if (j == null) "寫一篇" else "日記",
        fields = listOf(
            FieldSpec.Text("text", "想寫什麼都可以", multiline = true),
            FieldSpec.Pick("mood", "當時的情緒", MOOD_STATES.map { Option(it[0], it[0]) }),
            FieldSpec.Text("bodyKindness", "今天對身體溫柔的一件事"),
        ),
        initial = mapOf("text" to base.text, "mood" to base.mood, "bodyKindness" to base.bodyKindness),
        onDismiss = onClose, icon = "book", isNew = j == null,
        onSave = { v ->
            val mood = v.str("mood").ifBlank { "平穩" }
            vm.save(base.copy(text = v.str("text"), mood = mood, moodLevel = MOOD_STATES.firstOrNull { it[0] == mood }?.get(3)?.toInt() ?: 2, bodyKindness = v.str("bodyKindness")))
            if (app.everley.lifaos.data.repository.TeaBook.needsCare(v.str("text"))) app.everley.lifaos.ui.screens.tea.careAsk(ctx, open)
            null
        },
        onDelete = j?.let { e -> { vm.delete(e) } },
    )
}

// ───────────────────────────── 心情紀錄 ─────────────────────────────

@Composable
fun MoodHistoryScreen(scope: AppScope) {
    val vm = scope.vm
    PinGate(vm) {
        val p = LifaTheme.colors
        val journals = vm.rows("journals") { it.journalDao().observeAll() }
        val player by vm.player.collectAsStateWithLifecycle()
        var editing by remember { mutableStateOf<JournalEntity?>(null) }
        var creating by remember { mutableStateOf(false) }
        val recent = journals.sortedBy { it.at }.takeLast(14)
        ScreenList {
            item {
                LifaCard {
                    Text("最近的情緒", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    if (recent.isEmpty()) Hint("還沒有紀錄。")
                    else BarChart(recent.map { j -> BarDatum(TimeUtil.dateOf(j.at)?.let { "${it.monthValue}/${it.dayOfMonth}" } ?: "", j.moodLevel.toDouble(), MOOD_STATES.firstOrNull { it[0] == j.mood }?.let { hexColor(it[2]) }) }, height = 120.dp)
                    Hint("高度只是情緒的起伏，不是分數。")
                }
            }
            item { AddHeader("紀錄 ${journals.size}", { creating = true }, "補一筆") }
            if (journals.isEmpty()) item { EmptyState("還沒有紀錄。", icon = "heart") }
            journals.sortedByDescending { it.at }.take(80).forEach { j ->
                item(key = j.id) {
                    val m = MOOD_STATES.firstOrNull { it[0] == j.mood }
                    ListRow(j.mood, subtitle = TimeUtil.friendly(j.at) + if (j.text.isNotBlank()) "・${j.text.lines().first().take(24)}" else "", icon = m?.get(1) ?: "leaf", iconTint = m?.get(2)?.let { hexColor(it) } ?: p.leaf, onClick = { editing = j })
                }
            }
        }
        if (creating || editing != null) JournalEditor(vm, editing, player.genderImageId, scope.open) { creating = false; editing = null }
    }
}

// ───────────────────────────── 避難小島 ─────────────────────────────

/** 逃離現實 3 分鐘：永遠 23°C、乾淨又安靜。跟著光圈呼吸，待滿 3 分鐘有一點鈴錢。 */
@Composable
fun EscapeScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val noise by NoisePlayer.playing.collectAsStateWithLifecycle()
    var start by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var rewarded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(start) { while (true) { now = System.currentTimeMillis(); delay(250) } }
    val el = now - start
    val left = (180_000 - el).coerceAtLeast(0)
    LaunchedEffect(left == 0L) {
        if (left == 0L && !rewarded) { rewarded = true; vm.act("避難小島", "umbrella", popup = true, title = "歡迎回來") { completeEscape() } }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("逃離現實 3 分鐘", style = MaterialTheme.typography.titleLarge, color = p.ink)
        Spacer(Modifier.height(8.dp))
        app.everley.lifaos.ui.art.DreamRoomArt(Modifier.fillMaxWidth().widthIn(max = 420.dp).aspectRatio(340f / 230f).clip(RoundedCornerShape(24.dp)))
        Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
            BreathingHalo(color = p.ice, size = 180.dp)
        }
        Text(TimeUtil.mmss(left), fontSize = 30.sp, color = p.ink)
        Text("這裡永遠是 23°C、乾淨又安靜。\n跟著光圈呼吸就好，什麼都不用做。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(12.dp))
        Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NoiseKind.entries.forEach { n ->
                PillToggle(if (n == NoiseKind.OFF) "安靜" else n.label, noise == n, { if (n == NoiseKind.OFF) NoisePlayer.stop() else NoisePlayer.play(n) }, icon = when (n) {
                    NoiseKind.OFF -> "mute"; NoiseKind.RAIN -> "rain"; NoiseKind.BREEZE -> "wind"; NoiseKind.STREAM -> "drop"; NoiseKind.FOREST -> "tree"; NoiseKind.FIRE -> "flame"; NoiseKind.BROWN -> "cloud"
                })
            }
        }
        Spacer(Modifier.height(16.dp))
        if (left == 0L) Text("剛剛那 3 分鐘的安靜，也是你的現實。", style = MaterialTheme.typography.bodyMedium, color = p.inkOf(p.leaf))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            NookButton("再待 3 分鐘", { start = System.currentTimeMillis(); rewarded = false }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh")
            NookButton("回到島上", { scope.home() }, Modifier.weight(1f), kind = ButtonKind.PRIMARY, icon = "home")
        }
        Spacer(Modifier.height(160.dp))
    }
}
