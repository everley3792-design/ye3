// File: app/src/main/java/app/everley/lifaos/ui/screens/settings/SettingsScreen.kt
package app.everley.lifaos.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.ChestRewardEntity
import app.everley.lifaos.data.local.entity.ExcludedFoodEntity
import app.everley.lifaos.data.local.entity.RewardType
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.rewardIcon
import app.everley.lifaos.ui.screens.common.rewardText
import app.everley.lifaos.data.preferences.ThemeMode
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.navigation.AppIntro
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.ScreenHeader
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.ToggleRow
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.num
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.hmToMin
import app.everley.lifaos.ui.screens.common.minToHm
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch

/**
 * 設定：主題（永遠免費）、低刺激、音效震動、肯定語推播時段、提醒、安全屋 PIN、
 * 忌口清單、備份與匯入，以及「創世調校」（遊戲數值）。
 * sub：從通知或其他畫面直接打開某一段（backup、affirm、genesis）。
 */
@Composable
fun SettingsScreen(vm: LifaViewModel, sub: String, open: (String) -> Unit, onBack: () -> Unit) {
    if (sub == "sound") { SoundScreen(vm, open, onBack); return }
    if (sub == "storage") { StorageScreen(vm, onBack); return }
    if (sub == "trash") { TrashScreen(vm, onBack); return }
    if (sub == "try") { TryScreen(vm, open, onBack); return }
    if (sub == "genesis") { Column(Modifier.fillMaxSize()) { ScreenHeader("創世調校", "sliders", onBack = onBack); GenesisScreen(app.everley.lifaos.ui.navigation.AppScope(vm, open, { open("home") })) }; return }
    if (sub == "links") { Column(Modifier.fillMaxSize()) { ScreenHeader("連接中心", "globe", onBack = onBack); LinksScreen(vm, open) }; return }
    var locks by remember { mutableStateOf(false) }; if (locks) app.everley.lifaos.ui.navigation.LockSheet(vm) { locks = false }
    var joins by remember { mutableStateOf(false) }; if (joins) JoinSheet { joins = false }
    var night by remember { mutableStateOf(false) }
    val p = LifaTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val foods = vm.rows("excludedFoods") { it.excludedFoodDao().observeAll() }
    var affSheet by remember { mutableStateOf(sub == "affirm") }
    var genesis by remember { mutableStateOf(false) }
    var pinSheet by remember { mutableStateOf(false) }
    var editFood by remember { mutableStateOf<ExcludedFoodEntity?>(null) }
    var newFood by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var snapTick by remember { mutableIntStateOf(0) }
    var restoreAsk by remember { mutableStateOf<String?>(null) }
    var genesisNames by remember { mutableStateOf(false) }
    var resetAsk by remember { mutableStateOf(false) }
    var chestsOpen by remember { mutableStateOf(false) }
    var editChest by remember { mutableStateOf<ChestRewardEntity?>(null) }
    val chestRows by vm.chests.collectAsStateWithLifecycle()
    val fragments = vm.rows("fragments") { it.fragmentDao().observeAll() }
    val snaps by produceState(emptyList<app.everley.lifaos.data.backup.BackupManager.Snapshot>(), snapTick, busy) { value = runCatching { vm.backup.snapshots() }.getOrDefault(emptyList()) }
    val store = vm.prefsStore

    val templateExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching { vm.backup.exportTemplateTo(uri) }
                .onSuccess { LifaMessenger.banner("分享用的檔案做好了，私人紀錄都拿掉了", "備份", "upload") }
                .onFailure { LifaMessenger.banner("沒有成功：${it.message ?: "請換個位置再試一次"}", "備份", "upload") }
        }
    }
    var wipeAsk by remember { mutableStateOf(false) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            runCatching { vm.backup.exportTo(uri) }
                .onSuccess { LifaMessenger.banner("備份好了，$it 張資料表都在檔案裡", "備份", "download") }
                .onFailure { LifaMessenger.banner("備份沒有成功：${it.message ?: "請換個位置再試一次"}", "備份", "download") }
            busy = false
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            runCatching { vm.backup.importFrom(uri) }
                .onSuccess { r -> LifaMessenger.banner("匯入完成（${if (r.kind == "stage1") "網頁版資料" else "Lifa OS 備份"}）：${r.tables} 張表、${r.rows} 筆", "備份", "upload"); vm.afterImport() }
                .onFailure { LifaMessenger.banner("匯入沒有成功：${it.message ?: "檔案格式看起來不對"}", "備份", "upload") }
            busy = false
        }
    }

    // 自動備份的資料夾：記住系統給的權限，換手機時整包帶走
    val folderPick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                store.setBackupTree(uri.toString())
                vm.backup.folderBackupIfNeeded(force = true)
            }.onSuccess { LifaMessenger.banner("放進去了。之後每天會自動放一份，最多留 7 份", "自動備份", "folder") }
                .onFailure { store.setBackupTree(""); LifaMessenger.banner("這個資料夾寫不進去，換一個試試", "自動備份", "folder") }
            busy = false
        }
    }

    val mute = app.everley.lifaos.ui.screens.care.rememberNotifyOff()
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("設定", "sliders", onBack = onBack)
        ScreenList {
            item { SectionHeader("我") }
            item {
                val who by vm.who.collectAsStateWithLifecycle()
                ListRow(who.all.joinToString("、") { it.name }, subtitle = "名字、頭像、說話的聲音。每一個都是你", icon = "person", onClick = { open("passport") })
            }
            item { ListRow("換成我的", subtitle = "吃藥時間、毛孩的下一次、固定支出、三個帳戶，五分鐘填好", icon = "edit", onClick = { app.everley.lifaos.ui.screens.today.FillBox.open.value = true }) }

            item { SectionHeader("外觀（全部免費）") }
            item {
                LifaCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { t -> PillToggle(t.label.substringBefore(' '), prefs.theme == t, { vm.setTheme(t) }, Modifier.weight(1f), icon = if (prefs.fontScale > 1.1f) null else when (t) { ThemeMode.NOOK -> "sun"; ThemeMode.SWITCH -> "cup"; ThemeMode.TWILIGHT -> "moon" }) }
                    }
                    Text("語言 Language", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(false to "中文", true to "English").forEach { (v, l) -> PillToggle(l, app.everley.lifaos.ui.i18n.Lang.en == v, { app.everley.lifaos.ui.i18n.Lang.set(context, v); app.everley.lifaos.widget.LifaWidgets.refreshAll(context) }, Modifier.weight(1f)) }
                    }
                    Hint("你自己寫的字、作品名和暱稱會照原文顯示。只想讓校園用英文，到學院的學生證打開 English Only。", Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp))
                    ToggleRow("低刺激模式", prefs.lowStim, { vm.setLowStim(it) }, subtitle = "顏色變柔和、按鈕變大，動畫、音效、震動先一起關掉", icon = "leaf")
                    ToggleRow("季節佈置", app.everley.lifaos.ui.art.Dress.on(context), { app.everley.lifaos.ui.art.Dress.set(context, it) }, subtitle = "首頁和小屋掛一條應景的，現在是${app.everley.lifaos.ui.art.Dress.of(TimeUtil.today()).label}", icon = "sparkle")
                    ToggleRow("晚上自己變暗", app.everley.lifaos.ui.navigation.NavMemory.dim(context), { app.everley.lifaos.ui.navigation.NavMemory.setDim(context, it) }, subtitle = "十點以後畫面暗一點、暖一點，早上五點恢復", icon = "moon")
                    Text("字級", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1f to "標準", 1.15f to "大", 1.3f to "特大").forEach { (v, l) -> PillToggle(l, kotlin.math.abs(prefs.fontScale - v) < 0.01f, { vm.exec { store.setFontScale(v) } }, Modifier.weight(1f)) }
                    }
                }
            }

            item { SectionHeader("聲音") }
            item {
                val now by app.everley.lifaos.audio.Soundscape.now.collectAsStateWithLifecycle()
                ListRow(
                    "聲音", subtitle = if (!prefs.sound) "App 的喇叭關著" else app.everley.lifaos.audio.SoundFx.tones.firstOrNull { it.first == prefs.sndTone }?.second.orEmpty() + (now?.let { "・現在是「${it.name}」" } ?: "") + "・音量、音色、聽不到的時候",
                    icon = "sound", onClick = { open("settings/sound") },
                )
            }

            item { SectionHeader("手感") }
            item {
                LifaCard {
                    if (prefs.lowStim) Hint("低刺激模式開著，下面每一項還是可以單獨打開。", Modifier.padding(start = 12.dp, bottom = 4.dp))
                    ToggleRow("動畫", prefs.anim, { v -> vm.exec { store.setAnim(v) } }, icon = "sparkle")
                    ToggleRow("震動", prefs.haptics, { v -> vm.exec { store.setHaptics(v) } }, icon = "bolt")
                    ToggleRow("任天堂手把", prefs.padSwap, { v -> vm.exec { store.setPadSwap(v) } }, subtitle = "打開後，右邊的 A 是確認、下面的 B 是返回", icon = "gamepad")
                    Hint("手把：方向鍵移動、A 確認（按住是選單）、B 返回、X 避難、Y 工具輪、L／R 換分頁。手機橫放會變成左右兩欄。", Modifier.padding(start = 12.dp, top = 6.dp))
                }
            }

            item { SectionHeader("桌面小工具") }
            item {
                LifaCard {
                    listOf(
                        Triple("霖蘅", "她現在在做什麼，可以直接倒一杯茶", "fan" to app.everley.lifaos.widget.HerWidget::class.java),
                        Triple("今天", "行程、藥、毛孩和任務，點圈圈就打勾", "sun" to app.everley.lifaos.widget.TodayWidget::class.java),
                        Triple("今天這一格", "現實覆寫的那句話，和 App 裡是同一格", "wand" to app.everley.lifaos.widget.OverrideWidget::class.java),
                        Triple("毛孩清單", "水、飼料、貓砂，做了就勾", "paw" to app.everley.lifaos.widget.PetsWidget::class.java),
                        Triple("今日牌", "今天抽到的那一張", "cards" to app.everley.lifaos.widget.CardWidget::class.java),
                        Triple("單字卡", "路過看一眼，按一下看中文", "feather" to app.everley.lifaos.widget.WordWidget::class.java),
                        Triple("截稿倒數", "委託和倒數，最近的一件還有幾天", "hourglass" to app.everley.lifaos.widget.DueWidget::class.java),
                        Triple("快速鍵", "肯定語、鈴錢、起步鐘、記一筆", "bolt" to app.everley.lifaos.widget.LifaQuickWidgetProvider::class.java),
                    ).forEach { (n, d, w) ->
                        ListRow(n, subtitle = d, icon = w.first, onClick = {
                            if (!app.everley.lifaos.widget.LifaWidgets.pin(context, w.second)) LifaMessenger.banner("這支手機要自己放：長按桌面空白處，選「小工具」，找 Lifa OS", "桌面小工具", "phone")
                        }, modifier = Modifier.padding(top = 4.dp), trailing = { app.everley.lifaos.ui.components.TagChip("放到桌面", icon = "plus", accent = p.mint) })
                    }
                }
            }

            item { SectionHeader("通知與提醒") }
            if (mute) item(key = "mute") { app.everley.lifaos.ui.screens.care.NotifyOffCard() }
            item {
                LifaCard {
                    ListRow(
                        "肯定語推播", subtitle = if (prefs.affEnabled) "每 ${prefs.affIntervalMin} 分鐘・清醒 ${minToHm(prefs.wakeStartMin)}–${minToHm(prefs.wakeEndMin)}" + if (prefs.dndStartMin != prefs.dndEndMin) "・勿擾 ${minToHm(prefs.dndStartMin)}–${minToHm(prefs.dndEndMin)}" else "" else "關閉中",
                        icon = "bubble", onClick = { affSheet = true },
                    )
                    ListRow("安靜時段", subtitle = if (prefs.dndStartMin == prefs.dndEndMin) "沒有設。設了之後，不急的先收著，時間到再合成一則" else "${minToHm(prefs.dndStartMin)}–${minToHm(prefs.dndEndMin)}・藥、回診和有時間的行程照常響", icon = "moon", onClick = { night = true })
                    ToggleRow("毛孩和日曆的提醒", prefs.petReminders, { v -> vm.exec { store.setPetReminders(v); app.everley.lifaos.worker.Reminders.reschedule(context) } }, subtitle = "有寫時間的：毛孩和照顧自己準時叫，其他行程提早一小時", icon = "paw")
                    val jt = app.everley.lifaos.data.repository.Joins.tick.intValue
                    listOf(Triple("digest_am", "早上合成一則", "十點一次說完：今天幾件、要繳的、快到期的"), Triple("digest_pm", "晚上合成一則", "放學後說明天第一件是什麼")).forEach { (k, n, s) -> ToggleRow(n, jt >= 0 && app.everley.lifaos.data.repository.Joins.on(k), { v -> app.everley.lifaos.data.repository.Joins.set(k, v); vm.exec { app.everley.lifaos.worker.Reminders.reschedule(context) } }, subtitle = s, icon = if (k == "digest_am") "sun" else "moon") }
                    ToggleRow("備份提醒", prefs.backupReminder, { v -> vm.exec { store.setBackupReminder(v) }; vm.reschedule() }, icon = "download")
                }
            }

            item { SectionHeader("花錢的保護") }
            item {
                LifaCard {
                    ToggleRow("所有花台幣的兌換都先冷靜", prefs.coolingLock, { v -> vm.exec { store.setCoolingLock(v) } }, subtitle = "打開後，每一項真實獎勵都會先進冷靜箱", icon = "lock")
                    val bud by vm.budget.collectAsStateWithLifecycle()
                    ToggleRow("獎勵額度跟著收入走", rules.budgetMode == "income", { on -> vm.save(rules.copy(budgetMode = if (on) "income" else "fixed")) }, subtitle = if (rules.budgetMode == "income") "最近 30 天收入的一成，平均到每週。沒有收入的那週，只出現免費獎勵" else "固定每週 NT\$${rules.weeklyBudgetTwd}", icon = "bells")
                    Hint(when { bud.limit < 0 -> "目前沒有設上限。"; bud.freeOnly -> "這週是免費獎勵週。"; else -> "這週的額度：NT\$${bud.limit}。超過就自動等到下週一。" })
                }
            }

            item { SectionHeader("鎖與隱私") }
            item {
                LifaCard {
                    ListRow(if (prefs.hasPin) "已設定 PIN" else "還沒設定 PIN", subtitle = "安全屋、日記、茶話會先問 PIN；其他地方不用", icon = "lock", onClick = { pinSheet = true })
                    ListRow("單獨上鎖的地方", subtitle = "接案收入、筆記、Tulpa……想鎖哪個就鎖哪個", icon = "shield", onClick = { locks = true })
                    ListRow("自動連動", subtitle = "讀完一章打勾任務、跑團寫進 OC……每一條都能單獨關", icon = "yarn", onClick = { joins = true })
                    if (prefs.hasPin) {
                        ToggleRow("也可以用手機的解鎖方式", prefs.biometricEnabled, { v -> vm.exec { store.setBiometric(v) } }, subtitle = "指紋、臉，或手機的圖形鎖", icon = "eye")
                        ToggleRow("整個 App 都上鎖", prefs.lockAll, { v -> vm.exec { store.setLockAll(v) } }, subtitle = "關著的時候，只鎖茶話、日記和安全屋", icon = "shield")
                        Text("離開多久之後重新上鎖", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(0 to "馬上", 5 to "5 分鐘", 60 to "1 小時").forEach { (m, l) -> PillToggle(l, prefs.relockMin == m, { vm.exec { store.setRelockMin(m) } }, Modifier.weight(1f)) } }
                        NookButton("拿掉 PIN", { vm.exec { store.setPin(""); LifaMessenger.banner("PIN 拿掉了，安全屋不再上鎖", "設定", "unlock") } }, kind = ButtonKind.GHOST, icon = "unlock")
                    }
                }
            }

            item {
                LifaCard {
                    ToggleRow("最近使用裡不顯示畫面", prefs.hideRecents, { v -> vm.exec { store.setHideRecents(v) } }, subtitle = "切換 App 的時候，別人看不到你開著什麼", icon = "eye")
                    ToggleRow("私密的通知不寫內容", prefs.privateNotify, { v -> vm.exec { store.setPrivateNotify(v) } }, subtitle = "茶話、回診和吃藥提醒，只寫「有一封信」", icon = "mail")
                    ToggleRow("所有通知都不寫內容", prefs.quietNotify, { v -> vm.exec { store.setQuietNotify(v) } }, subtitle = "肯定語、行程、計時器也一樣，只寫「有新消息」", icon = "bell")
                    Text("快速藏起來", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("off" to "不用", "flip" to "翻面蓋住", "shake" to "搖一搖").forEach { (m, l) -> PillToggle(l, prefs.quickHide == m, { vm.exec { store.setQuickHide(m) } }, Modifier.weight(1f)) } }
                    Hint("動作做了就會回到手機桌面，並且重新上鎖。", Modifier.padding(top = 6.dp))
                }
            }

            item(key = "online_h") { SectionHeader("連網") }
            item(key = "links") { ListRow("連接中心", subtitle = "每一條線通不通、上次什麼時候、一鍵斷開", icon = "globe", onClick = { open("settings/links") }) }
            item(key = "online") { OnlineCard(open) }
            item(key = "calset") { ListRow("日曆上的節日和手機日曆", subtitle = "農曆、連假、國際日、Google 日曆", icon = "calendar", onClick = { open("calendar") }) }

            item { AddHeader("忌口清單 ${foods.size}", { newFood = true }) }
            item { Hint("轉盤和扭蛋會自動避開這些食物（也會比對別名）。") }
            item {
                LifaCard {
                    foods.sortedBy { it.name }.forEach { f -> ListRow(f.name, subtitle = f.aliases.joinToString("、"), onClick = { editFood = f }) }
                }
            }

            item(key = "try") { ListRow("請幫我試這幾個", subtitle = "要在你的手機上摸過才知道的，試完按好或怪怪的", icon = "check", onClick = { open("settings/try") }) }
            item { SectionHeader("備份") }
            item(key = "trash") { ListRow("最近刪除", subtitle = "刪掉的留三十天，可以放回去", icon = "trash", onClick = { open("settings/trash") }) }
            item(key = "storage") { ListRow("儲存空間", subtitle = "什麼佔了多少、清掉用不到的、備份要不要連書一起", icon = "folder", onClick = { open("settings/storage") }) }
            item {
                LifaCard(accent = if (sub == "backup") p.star else null) {
                    Text(if (prefs.lastBackupAt.isBlank()) "還沒備份過" else "上次備份：${TimeUtil.friendly(prefs.lastBackupAt)}", style = MaterialTheme.typography.bodyMedium, color = p.ink)
                    Hint("備份是一個 .zip 檔，照片和錄音都在裡面，存到雲端硬碟或傳給自己都可以。舊的 .json 備份、網頁版 Lifa OS 的資料也能匯入。")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("匯出備份", { exporter.launch(vm.backup.suggestedFileName()) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "download", enabled = !busy)
                        NookButton("匯入", { importer.launch(arrayOf("application/zip", "application/json", "text/plain", "*/*")) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "upload", enabled = !busy)
                    }
                    Hint("匯入會用檔案裡的資料取代目前的資料，先匯出一份比較安心。", Modifier.padding(top = 6.dp))
                }
            }
            item(key = "trynum") { var say by remember { mutableStateOf("") }
                LifaCard { Text("這份備份救得回來嗎", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(say.ifBlank { "把現在的資料還原到一個暫時的地方，一筆一筆數，確認備份真的能用。你的資料不會動。" }, Modifier.padding(top = 2.dp))
                    NookButton("試著還原", { scope.launch { busy = true; say = "檢查中……"; say = runCatching { vm.backup.tryRestore() }.fold({ t -> if (t.ok) "沒問題。${t.tables} 張表、${"%,d".format(t.rows)} 筆，全部救得回來，還有 ${t.pics} 個圖檔會一起帶走。" else "有些東西對不上：${t.want} 筆裡救回 ${t.rows} 筆。${t.bad.take(2).joinToString("；")}。用「哪裡怪怪的」回報一下。" }, { "沒有跑完：${it.message ?: "不知道原因"}。資料沒有受影響。" }); busy = false } }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "shield", enabled = !busy) }
            }
            item {
                LifaCard {
                    Text("每天自動備份到資料夾", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    if (prefs.backupTree.isBlank()) Hint("選一個資料夾，每天第一次打開就放一份完整備份進去，照片和錄音都在。選雲端硬碟同步的資料夾，換手機時就不怕。")
                    else {
                        val place = runCatching { android.net.Uri.decode(prefs.backupTree).substringAfterLast("/tree/").substringAfterLast(':').ifBlank { "手機儲存空間" } }.getOrDefault("選好的資料夾")
                        val late = prefs.backupTreeAt.isBlank() || TimeUtil.dateOf(prefs.backupTreeAt)?.isBefore(TimeUtil.today().minusDays(3)) == true
                        Hint(if (prefs.backupTreeAt.isBlank()) "資料夾：$place" else "資料夾：$place・上次放進去：${TimeUtil.friendly(prefs.backupTreeAt)}")
                        if (late) Hint("好幾天沒有放成功，資料夾可能搬走了，重新選一次就好。")
                    }
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton(if (prefs.backupTree.isBlank()) "選資料夾" else "換一個", { folderPick.launch(null) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "folder", enabled = !busy)
                        if (prefs.backupTree.isNotBlank()) {
                            NookButton("現在放一份", { scope.launch { busy = true; val ok = runCatching { vm.backup.folderBackupIfNeeded(force = true) }.isSuccess; LifaMessenger.banner(if (ok) "放好了" else "沒有放成功，重新選一次資料夾試試", "自動備份", "folder"); busy = false } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "download", enabled = !busy)
                            NookButton("停掉", { scope.launch { runCatching { context.contentResolver.releasePersistableUriPermission(android.net.Uri.parse(prefs.backupTree), android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }; store.setBackupTree("") } }, kind = ButtonKind.GHOST, small = true)
                        }
                    }
                }
            }
            item {
                LifaCard {
                    ToggleRow("照片留大一點", prefs.bigPhotos, { v -> vm.exec { store.setBigPhotos(v) } }, subtitle = "平常會縮成適合手機看的大小；打開後，新放的照片會比較清楚，也比較佔空間。相簿裡的原圖都不會動", icon = "image")
                }
            }
            item {
                LifaCard {
                    Text("自動快照", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Hint("每天第一次打開會自動存一份在手機裡，保留最近 7 天。還原前會先把現況另存，按錯也找得回來。")
                    snaps.forEach { sn ->
                        ListRow(sn.day, subtitle = "${sn.bytes / 1024} KB", icon = "clock", onClick = { restoreAsk = sn.name }, modifier = Modifier.padding(top = 6.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    NookButton("現在存一份", { scope.launch { runCatching { vm.backup.snapshotIfNeeded(force = true) }; snapTick++; LifaMessenger.banner("快照存好了", "備份", "download") } }, kind = ButtonKind.GHOST, icon = "download", enabled = !busy)
                }
            }

            item {
                LifaCard {
                    Text("分享與重新開始", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Hint("「分享用匯出」只留下任務、商城、扭蛋、規則這些模板，日記、心情、帳本、角色等私人內容都會拿掉；任務名稱會原樣保留，分享前可以先看一眼。「清空紀錄」會先自動存一份快照，再把進度歸零。")
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("分享用匯出", { templateExporter.launch("LifaOS-template.json") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "upload", small = true)
                        NookButton("清空紀錄重新開始", { wipeAsk = true }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "refresh", small = true)
                    }
                }
            }

            item { SectionHeader("創世調校") }
            item { ListRow("創世調校", subtitle = "扭蛋機率、經驗曲線、貨幣，全部能調", icon = "sliders", onClick = { open("genesis") }) }
            item { ListRow("遊戲數值", subtitle = "倍率、每週額度、奇遇頻率、技能成長……", icon = "sliders", onClick = { genesis = true }) }
            item { ListRow("貨幣與獎勵命名", subtitle = "${rules.bellsName}・${rules.ticketsName}・${rules.sealsName}・每枚印章 ${rules.stampBells}", icon = "bells", onClick = { genesisNames = true }) }
            item { ListRow("寶箱獎池", subtitle = "每日三選一 ${chestRows.count { it.pool == "daily" }} 種・每週里程碑 ${chestRows.count { it.pool == "weekly" }} 個", icon = "chest", onClick = { chestsOpen = !chestsOpen }) }
            if (chestsOpen) {
                item {
                    LifaCard {
                        listOf("daily" to "每日寶箱（權重越大越常出現）", "weekly" to "每週里程碑（達到百分比可領）").forEach { (pool, title) ->
                            Text(title, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
                            chestRows.filter { it.pool == pool }.sortedWith(compareBy({ it.pct }, { it.id })).forEach { c ->
                                ListRow(rewardText(c.toSpec(), fragments), subtitle = if (pool == "weekly") "${c.pct}%" else "權重 ${c.weight}", icon = rewardIcon(c.type), onClick = { editChest = c }, modifier = Modifier.padding(top = 4.dp))
                            }
                            NookButton("新增", { editChest = ChestRewardEntity(id = TimeUtil.newId("cr"), pool = pool, pct = if (pool == "weekly") 100 else 0, amount = 50) }, kind = ButtonKind.GHOST, icon = "plus")
                        }
                    }
                }
            }
            item { ListRow("數值回到預設", subtitle = "只重設倍率與額度，不動任何紀錄", icon = "refresh", onClick = { resetAsk = true }) }

            item { SectionHeader("關於") }
            item {
                val ver = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
                LifaCard {
                    Text("Lifa OS $ver", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Hint("Everley 專屬版。所有資料只存在這支手機裡，離線也能用。零懲罰：沒有扣分、沒有斷簽、沒有過期。")
                    val view = androidx.compose.ui.platform.LocalView.current
                    ListRow("哪裡怪怪的", subtitle = "每一頁長按最上面的標題也叫得出來。自動附上頁名、版本和截圖，由你按分享", icon = "wrench", onClick = { app.everley.lifaos.ui.components.Wrong.ask(view, "設定") })
                    NookButton("這一版多了什麼", { app.everley.lifaos.ui.screens.home.News.put(context, 0); LifaMessenger.banner("放在首頁了，一次看一個。", "設定", "sparkle"); onBack() }, kind = ButtonKind.GHOST, icon = "sparkle")
                    NookButton("重看一次新手導覽", { vm.exec { store.setOnboarded(false) }; onBack() }, kind = ButtonKind.GHOST, icon = "book")
                    NookButton("重新開始島嶼導覽", { vm.guideRestart(); onBack() }, kind = ButtonKind.GHOST, icon = "compass")
                    NookButton("每個 App 的說明再出現一次", { AppIntro.reset(context); LifaMessenger.banner("每個 App 的說明會再出現一次。", "設定", "bulb") }, kind = ButtonKind.GHOST, icon = "bulb")
                }
            }
        }
    }

    if (night) CrudSheet("安靜時段", listOf(FieldSpec.Time("a", "從"), FieldSpec.Time("b", "到")), mapOf("a" to minToHm(if (prefs.dndStartMin == prefs.dndEndMin) 23 * 60 else prefs.dndStartMin), "b" to minToHm(if (prefs.dndStartMin == prefs.dndEndMin) 8 * 60 else prefs.dndEndMin)), { night = false }, { v -> vm.exec { store.setAffirmationSchedule(prefs.affEnabled, prefs.affIntervalMin, prefs.wakeStartMin, prefs.wakeEndMin, hmToMin(v.str("a"), 0), hmToMin(v.str("b"), 0)) }; vm.reschedule(); LifaMessenger.banner("這段時間會很安靜", "設定", "moon"); null }, icon = "moon", isNew = false, note = "兩個設成一樣就是不用。吃藥、回診、計時器和有寫時間的行程不會被擋。")
    if (affSheet) {
        CrudSheet(
            title = "肯定語推播",
            fields = listOf(
                FieldSpec.Toggle("enabled", "開啟推播"),
                FieldSpec.Number("interval", "每幾分鐘一句", min = 1.0, max = 1440.0, hint = "小於 15 分鐘會改用鬧鐘鏈，比較耗電"),
                FieldSpec.Time("wakeStart", "清醒時段開始"), FieldSpec.Time("wakeEnd", "清醒時段結束"),
                FieldSpec.Time("dndStart", "勿擾開始"), FieldSpec.Time("dndEnd", "勿擾結束"),
            ),
            initial = mapOf(
                "enabled" to prefs.affEnabled, "interval" to prefs.affIntervalMin, "wakeStart" to minToHm(prefs.wakeStartMin), "wakeEnd" to minToHm(prefs.wakeEndMin),
                "dndStart" to minToHm(prefs.dndStartMin), "dndEnd" to minToHm(prefs.dndEndMin),
            ),
            onDismiss = { affSheet = false }, icon = "bubble", isNew = false,
            note = "勿擾開始和結束設成一樣，就是不設勿擾。",
            onSave = { v ->
                val iv = v.int("interval").coerceIn(1, 1440)
                vm.exec {
                    store.setAffirmationSchedule(v.bool("enabled"), iv, hmToMin(v.str("wakeStart"), prefs.wakeStartMin), hmToMin(v.str("wakeEnd"), prefs.wakeEndMin), hmToMin(v.str("dndStart"), prefs.dndStartMin), hmToMin(v.str("dndEnd"), prefs.dndEndMin))
                }
                vm.reschedule()
                LifaMessenger.banner("推播時段更新了", "設定", "bell")
                null
            },
        )
    }
    if (pinSheet) {
        CrudSheet(
            title = if (prefs.hasPin) "更換 PIN" else "設定 PIN",
            fields = listOf(FieldSpec.Text("pin", "新的 PIN（4–8 位數字）", required = true), FieldSpec.Text("again", "再輸入一次", required = true)),
            initial = mapOf("pin" to "", "again" to ""),
            onDismiss = { pinSheet = false }, icon = "lock", isNew = false, keep = false,
            note = "忘記 PIN 的話，只能清除 App 資料（記得先備份）。",
            onSave = { v ->
                val pin = v.str("pin").trim()
                if (!Regex("^\\d{4,8}$").matches(pin)) return@CrudSheet "PIN 要是 4 到 8 位數字"
                if (pin != v.str("again").trim()) return@CrudSheet "兩次輸入的不一樣"
                vm.exec { store.setPin(pin); LifaMessenger.banner("PIN 設好了", "設定", "lock") }
                vm.unlockHaven()
                null
            },
        )
    }
    if (newFood || editFood != null) {
        val base = editFood ?: ExcludedFoodEntity(id = TimeUtil.newId("ef"), name = "")
        CrudSheet(
            title = if (editFood == null) "新增忌口" else "編輯忌口",
            fields = listOf(FieldSpec.Text("name", "食物", required = true), FieldSpec.Lines("aliases", "別名", hint = "一行一個，例如「豆漿」「豆花」")),
            initial = mapOf("name" to base.name, "aliases" to base.aliases),
            onDismiss = { newFood = false; editFood = null }, icon = "noodle", isNew = editFood == null,
            onSave = { v -> vm.save(base.copy(name = v.str("name").trim(), aliases = v.list("aliases")), v.str("name").trim()); null },
            onDelete = editFood?.let { e -> { vm.delete(e) } },
        )
    }
    if (genesis) {
        CrudSheet(
            title = "創世調校",
            fields = listOf(
                FieldSpec.Number("weeklyBudgetTwd", "每週真實獎勵額度（台幣）", max = 100_000.0),
                FieldSpec.Number("autoCoolRatio", "本週支出達額度幾成時自動冷靜（0–1）", max = 1.0, decimals = 2),
                FieldSpec.Number("bellsMult", "鈴錢倍率", max = 10.0, decimals = 2),
                FieldSpec.Number("ticketMult", "扭蛋券倍率", max = 10.0, decimals = 2),
                FieldSpec.Number("expMult", "經驗倍率", max = 10.0, decimals = 2),
                FieldSpec.Number("dropMult", "掉落倍率", max = 10.0, decimals = 2),
                FieldSpec.Number("critChance", "Boss 會心機率（0–1）", max = 1.0, decimals = 2),
                FieldSpec.Number("dmgPerMin", "每分鐘專注傷害", max = 20.0, decimals = 1),
                FieldSpec.Number("skillBase", "技能升級基礎經驗", min = 10.0, max = 10_000.0),
                FieldSpec.Number("skillStep", "每級多需要的經驗", max = 10_000.0),
                FieldSpec.Number("comebackDays", "幾天沒來算「休養歸來」", min = 1.0, max = 60.0),
                FieldSpec.Number("comebackMult", "休養歸來獎勵倍率", min = 1.0, max = 5.0, decimals = 1),
                FieldSpec.Toggle("fateEnabled", "突發奇遇"),
                FieldSpec.Number("fateMinMin", "奇遇最短間隔（分鐘）", min = 10.0, max = 1440.0),
                FieldSpec.Number("fateMaxMin", "奇遇最長間隔（分鐘）", min = 10.0, max = 1440.0),
                FieldSpec.Number("wheelMin", "轉盤最少鈴錢", max = 1000.0),
                FieldSpec.Number("wheelMax", "轉盤最多鈴錢", max = 1000.0),
                FieldSpec.Number("omikujiRetry", "重抽籤詩的鈴錢", max = 1000.0),
            ),
            initial = mapOf(
                "weeklyBudgetTwd" to rules.weeklyBudgetTwd, "autoCoolRatio" to rules.autoCoolRatio, "bellsMult" to rules.bellsMult, "ticketMult" to rules.ticketMult,
                "expMult" to rules.expMult, "dropMult" to rules.dropMult, "critChance" to rules.critChance, "dmgPerMin" to rules.dmgPerMin, "skillBase" to rules.skillBase,
                "skillStep" to rules.skillStep, "comebackDays" to rules.comebackDays, "comebackMult" to rules.comebackMult, "fateEnabled" to rules.fateEnabled,
                "fateMinMin" to rules.fateMinMin, "fateMaxMin" to rules.fateMaxMin, "wheelMin" to rules.wheelMin, "wheelMax" to rules.wheelMax, "omikujiRetry" to rules.omikujiRetry,
            ),
            onDismiss = { genesis = false }, icon = "sliders", isNew = false,
            note = "改壞了也沒關係，隨時可以調回來。預設：額度 500、倍率 1、會心 0.15。",
            onSave = { v ->
                val fMin = v.int("fateMinMin").coerceAtLeast(10)
                val fMax = v.int("fateMaxMin").coerceAtLeast(fMin)
                val wMin = v.int("wheelMin")
                vm.save(
                    rules.copy(
                        weeklyBudgetTwd = v.int("weeklyBudgetTwd"), autoCoolRatio = v.num("autoCoolRatio").coerceIn(0.0, 1.0), bellsMult = v.num("bellsMult").coerceAtLeast(0.0),
                        ticketMult = v.num("ticketMult").coerceAtLeast(0.0), expMult = v.num("expMult").coerceAtLeast(0.0), dropMult = v.num("dropMult").coerceAtLeast(0.0),
                        critChance = v.num("critChance").coerceIn(0.0, 1.0), dmgPerMin = v.num("dmgPerMin").coerceAtLeast(0.1), skillBase = v.int("skillBase").coerceAtLeast(10),
                        skillStep = v.int("skillStep"), comebackDays = v.int("comebackDays").coerceAtLeast(1), comebackMult = v.num("comebackMult").coerceAtLeast(1.0),
                        fateEnabled = v.bool("fateEnabled"), fateMinMin = fMin, fateMaxMin = fMax, wheelMin = wMin, wheelMax = v.int("wheelMax").coerceAtLeast(wMin),
                        omikujiRetry = v.int("omikujiRetry"),
                    ),
                    "遊戲數值",
                )
                null
            },
        )
    }
    if (genesisNames) {
        CrudSheet(
            title = "貨幣與獎勵命名",
            fields = listOf(
                FieldSpec.Text("bellsName", "主要貨幣", required = true), FieldSpec.Text("ticketsName", "扭蛋貨幣", required = true), FieldSpec.Text("sealsName", "稀有印章", required = true),
                FieldSpec.Number("stampBells", "每蓋一枚護照章給多少", max = 1000.0),
            ),
            initial = mapOf("bellsName" to rules.bellsName, "ticketsName" to rules.ticketsName, "sealsName" to rules.sealsName, "stampBells" to rules.stampBells),
            onDismiss = { genesisNames = false }, icon = "bells", isNew = false,
            onSave = { v -> vm.save(rules.copy(bellsName = v.str("bellsName").trim(), ticketsName = v.str("ticketsName").trim(), sealsName = v.str("sealsName").trim(), stampBells = v.int("stampBells")), "命名"); null },
        )
    }
    editChest?.let { c ->
        val isNew = chestRows.none { it.id == c.id }
        CrudSheet(
            title = if (isNew) "新增寶箱獎品" else "編輯寶箱獎品",
            fields = listOf(
                FieldSpec.Pick("pool", "放在哪個寶箱", listOf(Option("daily", "每日三選一"), Option("weekly", "每週里程碑"))),
                FieldSpec.Pick("type", "獎品種類", Opts.rewardTypes.filter { it.value !in setOf(RewardType.TITLE, RewardType.ITEM, RewardType.ROOM) }),
                FieldSpec.Number("amount", "數量", max = 99_999.0),
                FieldSpec.Pick("fragmentId", "碎片（種類是碎片時）", Opts.fragments(fragments)),
                FieldSpec.Text("text", "真實獎勵內容（種類是真實獎勵時）"),
                FieldSpec.Text("label", "顯示名稱（可空白）"),
                FieldSpec.Number("weight", "權重（每日寶箱）", max = 1000.0),
                FieldSpec.Number("pct", "達成百分比（每週里程碑）", max = 100.0),
            ),
            initial = mapOf("pool" to c.pool, "type" to c.type, "amount" to c.amount, "fragmentId" to c.fragmentId, "text" to c.text, "label" to c.label, "weight" to c.weight, "pct" to c.pct),
            onDismiss = { editChest = null }, icon = "chest", isNew = isNew,
            note = "真實獎勵一樣會核對每週額度，不會繞過冷靜箱。",
            onSave = { v ->
                vm.save(c.copy(pool = v.str("pool").ifBlank { "daily" }, type = v.str("type").ifBlank { RewardType.BELLS }, amount = v.int("amount"), fragmentId = v.str("fragmentId"), text = v.str("text"), label = v.str("label"), weight = v.int("weight").coerceAtLeast(1), pct = v.int("pct").coerceIn(0, 100)), "寶箱獎品"); null
            },
            onDelete = if (isNew) null else ({ vm.delete(c) }),
        )
    }
    if (wipeAsk) {
        ConfirmDialog("清空紀錄，重新開始？", "所有紀錄、進度與貨幣會歸零，任務、商城、扭蛋、角色、毛孩與帳戶設定都會留著。會先自動存一份快照，後悔了隨時能還原。", "清空並重新開始", { wipeAsk = false }) {
            wipeAsk = false
            scope.launch { runCatching { vm.backup.resetRecords() }.onSuccess { snapTick++; LifaMessenger.say("全新的島嶼準備好了。", "你還是你，只是行李變輕了。", who = "Lifa") }.onFailure { LifaMessenger.banner("沒有成功：${it.message}", "設定", "refresh") } }
        }
    }
    if (resetAsk) {
        ConfirmDialog("數值回到預設？", "倍率、每週額度、奇遇與技能成長回到出廠值。貨幣名稱、任務、紀錄都不會變。", "回到預設", { resetAsk = false }) {
            val r = rules
            vm.save(app.everley.lifaos.data.local.entity.GameRulesEntity(bellsName = r.bellsName, ticketsName = r.ticketsName, sealsName = r.sealsName, passExp = r.passExp), "遊戲數值")
            resetAsk = false
        }
    }
    restoreAsk?.let { name ->
        ConfirmDialog("還原這份快照？", "目前的資料會被 ${name.removePrefix("snap-").removeSuffix(".json")} 的內容取代。還原前會先另存現況。", "還原", { restoreAsk = null }) {
            restoreAsk = null
            scope.launch {
                busy = true
                runCatching { vm.backup.restoreSnapshot(name) }
                    .onSuccess { r -> LifaMessenger.banner("還原好了：${r.tables} 張表", "備份", "refresh"); vm.afterImport() }
                    .onFailure { LifaMessenger.banner("還原沒有成功：${it.message ?: ""}", "備份", "refresh") }
                busy = false
            }
        }
    }
    LaunchedEffect(sub) { if (sub == "backup") LifaMessenger.banner("備份一下，資料會更安心", "設定", "download") }
}

@Composable
internal fun ConfirmDialog(title: String, body: String, ok: String, onDismiss: () -> Unit, onOk: () -> Unit) {
    val p = LifaTheme.colors
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss, containerColor = p.paper,
        title = { Text(title, color = p.ink) }, text = { Text(body, color = p.ink2) },
        confirmButton = { NookButton(ok, onOk, kind = ButtonKind.LEAF) },
        dismissButton = { NookButton("先不要", onDismiss, kind = ButtonKind.GHOST) },
    )
}

/** 每一條自動連動的開關 */
@Composable
private fun JoinSheet(onClose: () -> Unit) {
    val p = LifaTheme.colors; app.everley.lifaos.data.repository.Joins.tick.intValue
    app.everley.lifaos.ui.screens.tea.TeaSheet(onClose) { Text("自動連動", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("關掉之後，那兩個地方就各做各的，已經記下來的不會消失。", Modifier.padding(top = 4.dp, bottom = 8.dp))
        androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 520.dp)) { items(app.everley.lifaos.data.repository.Joins.all.size) { i -> val j = app.everley.lifaos.data.repository.Joins.all[i]; ToggleRow(j.name, app.everley.lifaos.data.repository.Joins.on(j.id), { app.everley.lifaos.data.repository.Joins.set(j.id, it) }, subtitle = j.about, icon = j.icon) } } }
}
