// File: app/src/main/java/app/everley/lifaos/ui/screens/home/HomeTools.kt
package app.everley.lifaos.ui.screens.home

import app.everley.lifaos.data.repository.sayWorld
import app.everley.lifaos.data.repository.dayOff
import app.everley.lifaos.data.repository.stStart
import app.everley.lifaos.ui.screens.daily.recs
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.TeaState
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Portrait
import app.everley.lifaos.ui.components.squish
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppRegistry
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.navigation.Hubs
import app.everley.lifaos.ui.navigation.NavMemory
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.safe.SealedNote
import app.everley.lifaos.ui.screens.safe.sealedNow
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.screens.tulpa.RainneDay
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 打得出來的別名：想到哪個詞都找得到。 */
private val ALIAS = mapOf(
    "lists" to "買菜 採買 打包 搬家 清單 例行 固定 家事 倒垃圾 收在哪裡 東西放哪", "goals" to "目標 願望 夢想 計畫 一年後", "papers" to "證件 護照 身分證 合約 租約 保固 收據 到期",
    "guild" to "任務 待辦 今天 清單 todo", "timers" to "番茄鐘 起步 專注 計時 timer", "clients" to "客戶 客人 付款", "income" to "收入 報表 時薪", "witch" to "巫術 魔法 小魔法 儀式 配方 影子書 香草", "insight" to "分析 統計 洞察 規律 報告 為什麼", "bounty" to "看板 截稿 委託 接案 commission 稿子 客人", "boss" to "怪物 討伐 共鬥", "shop" to "商店 獎勵 兌換 買",
    "almanac" to "年曆 半年曆 生日 期中考 期末考 節日 活動 作業 霖蘅", "tiny" to "小習慣 抽籤 小籤 暖身 無聊", "gacha" to "抽獎 轉蛋", "vault" to "冷靜 想買 購物 慢慢買", "pockets" to "兌換券 口袋", "fortune" to "抽籤 占卜 御神籤 轉盤", "inbox" to "收件匣 語音 錄音 截圖 靈感 雜事 分類 記一下", "food" to "吃什麼 午餐 晚餐 宵夜 冰箱 過期 食物 菜單", "outing" to "出門 圖書館 冷氣 美術館 飯店 旅行 散步 台中", "kit" to "配色 顏色 色票 漫畫 四格 小說 進度 年度 畫冊 工具", "craft" to "合成 碎片", "bag" to "道具 增益", "expedition" to "遠征 睡覺",
    "art" to "畫畫 速寫 圖 作品 上傳 插畫", "batch" to "角色設計 販售 adopt duidui 賣貨便", "desk" to "報價 定價 催款 貼文 作品集 英文 海外 句子", "skills" to "等級 經驗 exp", "pass" to "賽季 通行證 獎勵", "dex" to "百科 大百科 動物 植物 神話 巫術 香草 花園 季節桌 自然筆記 收藏 圖鑑 手札 鳥 羽毛 葉子 茶 天氣 貼紙 紀念屋 節日 活動", "school" to "學堂 霖蘅 重建 材料 木料", "body" to "洗澡 洗頭 擦澡 刷牙 洗牙 溫水 熱天 運動 伸展", "closet" to "衣服 穿搭 鏡子 造型", "house" to "整理 打掃 修繕 漏水 房東 搬家 押金 媽媽 阿姨 弟弟", "people" to "朋友 回訊息 社交 拒絕 界線", "evidence" to "證據 成真 顯化", "sats" to "睡覺 睡前 冥想 呼吸 sats 蘑菇 小燈 失眠", "dreamhome" to "夢想家 房間 理想 家", "stamps" to "簽到 登入", "titles" to "稱號", "genesis" to "數值 調整 倍率", "vocab" to "字典 查字 查過的字 英文 單字 english 學習", "books" to "閱讀 看書 小說",
    "override" to "顯化 假設 LOA 4D 3D", "shifting" to "穿梭 DR 腳本 reality", "telekinesis" to "念力 psi 風車", "tarot" to "牌 占卜 儀式 月相 魔法 巫術", "tulpa" to "霖蘅 夥伴 forcing 仙境", "tea" to "匯入 OCircle 霖蘅 貼文 社群 限時 私訊 ig",
    "crystals" to "水晶 礦石", "oc" to "角色 物種 創作 靈感 關係圖 護照 規則", "calendar" to "行程 看診 回診 預約", "wallet" to "錢 存款 帳 收入 支出 收據 發票", "pets" to "貓 兔 狗 momo 藥 飼料", "garden" to "種花 花園", "room" to "小屋 房間 裝潢",
    "affirm" to "肯定語 暗示", "mailbox" to "信 居民 明信片", "chronicle" to "故事 紀錄 詩", "passport" to "頭像 名字 個人檔案 名片 印章", "slipList" to "籤", "sanctuary" to "心情 身體 日記 照顧 清潔", "safety" to "危險 難受 撐不下去 想死 求助 家人 電話 平安", "weekly" to "睡眠 週報 看診 醫師 紀錄 心情", "remind" to "吃藥 藥 回診 看醫生 鬧鐘", "boat" to "酒 喝酒 想喝 戒酒", "help" to "1925 1957 補助 諮商 急難 電話 學歷 高中 專線", "moodHistory" to "日記 情緒 週報", "escape" to "呼吸 休息 雨聲 白噪音",
)

/** 打英文也找得到。 */
private val ALIAS_EN = mapOf(
    "lists" to "list grocery shopping packing chore routine where", "goals" to "goal dream plan", "papers" to "passport contract warranty document",
    "guild" to "quest task", "timers" to "timer pomodoro focus", "bounty" to "commission order", "shop" to "store reward", "vault" to "wish cooldown", "pockets" to "coupon ticket", "fortune" to "wheel omikuji lucky",
    "inbox" to "capture note voice memo screenshot", "food" to "eat meal lunch dinner fridge recipe", "outing" to "place travel library hotel staycation", "art" to "draw sketch artwork gallery", "batch" to "adoptable design",
    "almanac" to "calendar events birthday exam assignment wonderland", "tiny" to "small habit draw warm up", "desk" to "price quote portfolio caption template", "kit" to "palette color colour comic novel writing album yearbook", "craft" to "recipe alchemy", "bag" to "item", "expedition" to "trip adventure", "skills" to "skill tree level", "pass" to "season battle pass",
    "dex" to "collection bird feather leaf tea sticker wiki encyclopedia animals plants myth witchcraft herbs", "stamps" to "login stamp", "titles" to "title", "genesis" to "rules balance", "vocab" to "english word flashcard", "books" to "book reading", "override" to "manifest assumption", "evidence" to "proof success",
    "sats" to "sleep night lamp mushroom", "dreamhome" to "dream house room", "telekinesis" to "pk psi wheel", "tarot" to "card spread spell magic moon", "tea" to "instagram post story chat dm", "tulpa" to "companion wonderland", "crystals" to "crystal moon",
    "oc" to "character species relationship", "calendar" to "schedule event", "wallet" to "money budget income expense receipt", "pets" to "cat dog rabbit vet", "house" to "home repair clean moving", "people" to "friend reply social battery boundary",
    "closet" to "clothes outfit mirror", "garden" to "plant flower", "room" to "furniture", "school" to "academy", "affirm" to "affirmation", "mailbox" to "letter mail", "chronicle" to "story bard", "passport" to "profile avatar card", "sanctuary" to "mood diary safe",
    "body" to "wash shower skin teeth stretch", "safety" to "crisis plan help", "weekly" to "report sleep chart doctor", "remind" to "reminder medicine appointment", "boat" to "urge drink", "help" to "hotline support resource", "moodHistory" to "mood log", "escape" to "breathe calm panic",
)

/** 門後面的紀錄：茶話裡的都算，還有週報。 */
private fun behindDoor(kind: String) = ROUTE_OF[kind].orEmpty().let { it.startsWith("tea/") || it == "weekly" }

/** 首頁搜尋：找 App、任務、貼文、設定，打一兩個字就好。 */
@Composable
fun HomeSearch(scope: AppScope, onClose: () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    var q by rememberSaveable { mutableStateOf("") }
    val quests by vm.quests.collectAsStateWithLifecycle()
    val posts = vm.rows("tea_posts") { it.socialPostDao().observeAll() }
    val recs = vm.rows("records_all") { it.recordDao().observeAll() }
    val sealed = sealedNow(vm); val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }; val books = vm.rows("books") { it.bookDao().observeAll() }; val ocs = vm.rows("ocs") { it.ocDao().observeAll() }; val events = vm.rows("events_all") { it.calendarEventDao().observeAll() }
    val locked = app.everley.lifaos.ui.navigation.LockBook.all(ctx); var kind by rememberSaveable { mutableStateOf("") }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(220); runCatching { fr.requestFocus() } }
    val k = q.trim().lowercase()
    val apps = remember(k) { if (k.isEmpty()) NavMemory.often(ctx, 8).mapNotNull { AppRegistry.get(it) }.ifEmpty { AppRegistry.apps.take(8) } else AppRegistry.apps.filter { a -> k in a.name.lowercase() || k in a.title.lowercase() || k in ALIAS[a.id].orEmpty().lowercase() || k in a.id.lowercase() || k in ALIAS_EN[a.id].orEmpty() || (app.everley.lifaos.ui.i18n.Lang.en && k in app.everley.lifaos.ui.i18n.Lang.t(a.title).lowercase()) || Hubs.get(a.hubId)?.name?.contains(k) == true } }
    var world by remember { mutableStateOf(app.everley.lifaos.util.SayWorld()) }; LaunchedEffect(Unit) { world = vm.repo.sayWorld() }
    val said = remember(q, world, sealed) { if (sealed||q.trim().length < 3) emptyList() else runCatching { app.everley.lifaos.util.SayMore.many(q.trim(), world) }.getOrDefault(emptyList()) }
    fun go(id: String) { onClose(); scope.open(id) }
    TeaSheet(onClose) {
        TeaField(q, { q = it }, "想找什麼？", Modifier.fillMaxWidth().focusRequester(fr), onSend = { apps.firstOrNull()?.let { go(it.id) } })
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
            // 直接做：打「開工」「請假」就做，打一整句就幫你記
            val acts = if (k.isEmpty()) emptyList() else quickActs(k, vm)
            items(acts, key = { "act_" + it.title }) { a -> ListRow(a.title, subtitle = a.sub, icon = a.icon, iconTint = p.leaf, onClick = { a.run(); if (a.route.isBlank()) onClose() else go(a.route) }) }
            if (k.length >= 3 && acts.isEmpty()) said.firstOrNull()?.let { s -> item(key = "say") { ListRow("記下來：${s.title.ifBlank { q.trim() }}", subtitle = lineOf(s), icon = "feather", iconTint = p.leaf, onClick = { vm.say(said); onClose() }) } }
            if (k.isEmpty()) item { Text("常用", style = MaterialTheme.typography.labelLarge, color = p.ink2) }
            items(apps, key = { it.id }) { a -> ListRow(a.name, subtitle = Hubs.get(a.hubId)?.name ?: "設定", icon = a.icon, iconTint = hexColor(a.colorHex), onClick = { go(a.id) }) }
            if (k.isNotEmpty()) {
                val qs = quests.filter { app.everley.lifaos.ui.navigation.NavigationPolicy.previewAllowed("guild",sealed,locked)&&it.status == QuestStatus.OPEN && !it.hidden && k in it.title.lowercase() }.take(6)
                if (qs.isNotEmpty()) item { Text("任務", style = MaterialTheme.typography.labelLarge, color = p.ink2) }
                items(qs, key = { "q_" + it.id }) { x -> ListRow(x.title, icon = "flag", onClick = { go("guild") }) }
                val ps = posts.filter { app.everley.lifaos.ui.navigation.NavigationPolicy.previewAllowed("tea",sealed,locked) && it.state == TeaState.LIVE && k in it.text.lowercase() }.take(5)
                if (ps.isNotEmpty()) item { Text("茶話", style = MaterialTheme.typography.labelLarge, color = p.ink2) }
                items(ps, key = { "p_" + it.id }) { x -> ListRow(x.text, icon = "teacup", onClick = { go("tea/post/${x.id}") }) }
                // 依類型分開：單字、書、角色、行程、筆記、巫術、紀錄……
                fun shut(route: String) = !app.everley.lifaos.ui.navigation.NavigationPolicy.previewAllowed(route,sealed,locked)
                class Hit(val id: String, val title: String, val sub: String, val icon: String, val go: String)
                val groups = LinkedHashMap<String, List<Hit>>()
                if (!shut("notes")||!shut("books")) groups["筆記"] = recs.filter { it.kind in setOf("nb_book", "nb_page", "bk_mark")&&!shut(if(it.kind=="bk_mark")"books" else "notes") && (k in it.title.lowercase() || k in it.body.lowercase() || k in it.tag.lowercase() || it.data.values.any { v -> v.length < 400 && k in v.lowercase() }) }.map { Hit(it.id, it.title.ifBlank { it.body }.ifBlank { "沒有名字的一頁" }, when (it.kind) { "nb_book" -> "筆記本"; "nb_page" -> "筆記頁"; else -> "書裡畫的線" }, if (it.kind == "bk_mark") "pencil" else "feather", when (it.kind) { "nb_book" -> "notes/b/${it.id}"; "nb_page" -> "notes/b/${it.refId}"; else -> "books" }) }
                if(!shut("vocab")) groups["單字"] = cards.filter { it.word.lowercase().startsWith(k) || k in it.zh }.map { Hit(it.id, it.word, it.zh, "cards", "vocab/cards") }
                if(!shut("books")) groups["書"] = books.filter { k in it.title.lowercase() || k in it.author.lowercase() }.map { Hit(it.id, it.title, it.author, "book", "books") }
                if (!shut("oc")) groups["角色"] = ocs.filter { k in it.name.lowercase() }.map { Hit(it.id, it.name, "OC", "bulb", "oc") }
                if(!shut("academy")) groups["課和作業"] = app.everley.lifaos.data.content.Academy.courses.flatMap { c -> c.lessons.filter { k in it.zh.lowercase() || k in it.en.lowercase() }.map { Hit("l" + it.id, it.zh, c.zh, c.icon, "academy/lesson-${it.id}") } } + (app.everley.lifaos.data.content.School.CORE + app.everley.lifaos.data.content.School.ELECT).flatMap { app.everley.lifaos.data.content.School.extra(it).tasks }.filter { k in it.zh.lowercase() || k in it.en.lowercase() || k in "作業" }.map { Hit("h" + it.id, it.zh, "作業・" + app.everley.lifaos.data.content.Campus.name(it.course).first, "feather", "academy/hw-${it.id}") }
                if(!shut("almanac")) groups["年曆"] = app.everley.lifaos.data.content.Almanac.all.filter { k in it.zh.lowercase() || k in it.en.lowercase() }.map { Hit("a" + it.key, it.zh, "${it.from.monthValue}/${it.from.dayOfMonth}", it.icon, "almanac/${it.key}") }
                if(!shut("calendar")) groups["校曆"] = app.everley.lifaos.data.content.Campus.around(TimeUtil.today()).filter { it.to >= TimeUtil.today() && (k in it.zh.lowercase() || k in it.en.lowercase()) }.sortedBy { it.from }.map { Hit("c" + it.from + it.en, it.zh, "${it.from.toString().replace("-", "/")}", it.icon, "calendar") }
                if(!shut("calendar")) groups["行程"] = events.filter { k in it.title.lowercase() || k in it.note.lowercase() }.sortedByDescending { it.date }.map { Hit(it.id, it.title, it.date.replace("-", "/"), "calendar", "calendar") }
                if (!shut("tulpa")&&!shut("tea")) groups["霖蘅"] = recs.filter { it.kind == "tulpa_reply" && k in it.body.lowercase() }.map { Hit(it.id, it.body, TimeUtil.friendly(it.at), "companion", "tulpa/past") }
                groups["紀錄"] = recs.filter { it.kind in ROUTE_OF && it.kind !in setOf("nb_book", "bk_mark") && !(sealed && behindDoor(it.kind)) && !shut(ROUTE_OF.getValue(it.kind)) && (k in it.title.lowercase() || k in it.body.lowercase()) }.map { x -> Hit(x.id, x.title.ifBlank { x.body }, AppRegistry.get(ROUTE_OF.getValue(x.kind).substringBefore('/'))?.name.orEmpty(), "memo", when (x.kind) { "oc_wiki" -> "oc/w/${x.id}"; "trpg_pc" -> "dice/pc/${x.id}"; "trpg_camp" -> "dice/camp/${x.id}"; "tarot_read" -> "tarot/read/${x.id}"; else -> ROUTE_OF.getValue(x.kind) }) }
                val some = groups.filterValues { it.isNotEmpty() }
                if (some.size > 1) item(key = "kinds") { Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("全部", kind.isBlank(), { kind = "" }); some.forEach { (n, l) -> Chip(n, kind == n, { kind = if (kind == n) "" else n }, count = l.size) } } }
                some.filter { kind.isBlank() || kind !in some || it.key == kind }.forEach { (n, l) -> item(key = "h_$n") { Text(n, style = MaterialTheme.typography.labelLarge, color = p.ink2) }; items(l.take(if (kind == n) 60 else 4), key = { "${n}_${it.id}" }) { x -> ListRow(x.title, subtitle = x.sub, icon = x.icon, onClick = { go(x.go) }) } }
                val rs = some.values.flatten()
                if (sealed) item { SealedNote(vm, "茶話和安全屋還鎖著，裡面的字沒有列出來") }
                if (app.everley.lifaos.net.Online.on(ctx, app.everley.lifaos.net.Wire.WEB)) item(key = "web") { ListRow("上網找「${q.trim()}」", subtitle = "Google", icon = "globe", onClick = { app.everley.lifaos.net.Online.open(ctx, "https://www.google.com/search?q=" + android.net.Uri.encode(q.trim())) }) }
                if (acts.isEmpty() && said.isEmpty() && apps.isEmpty() && qs.isEmpty() && ps.isEmpty() && rs.isEmpty()) item { Text("沒找到「$q」。換一個字試試？", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(14.dp)) }
            }
        }
    }
}

/** 搜尋到一筆紀錄時，要打開哪個畫面。 */
internal val ROUTE_OF = mapOf("listitem" to "lists", "routine" to "lists/fixed", "stash" to "lists/stash", "goal" to "goals", "quote" to "books", "bill" to "wallet", "form" to "tea/forms", "look" to "passport", "remind" to "remind", "capture" to "weekly", "voice" to "tea/voices", "artwork" to "art", "batch" to "batch", "design" to "batch", "phrase" to "desk/say", "dex" to "dex", "wish" to "room", "school" to "school", "evidence" to "evidence", "dreamhome" to "dreamhome", "outfit" to "closet", "mirror" to "closet/mirror", "repair" to "house/repair", "mombox" to "house/box", "duotask" to "house/duo", "friend" to "people/friends", "replylater" to "people/later", "petrec" to "pets/cards", "spell" to "tarot/spell", "spread" to "tarot/spread", "inbox" to "inbox", "fridge" to "food/fridge", "dish" to "food/menu", "place" to "outing", "stay" to "outing/stay", "comic" to "kit/comic", "novel" to "kit/novel", "palette" to "kit/color", "oclink" to "oc/map", "conote" to "tea/corner/notes", "herwear" to "tea/corner/closet", "receipt" to "wallet",
    "ac_work" to "academy/works", "recall" to "academy/mine", "stuck" to "academy/stuck", "tiny_item" to "tiny", "tiny_draw" to "tiny", "ac_club" to "academy/life", "ac_media" to "academy/videos", "deed" to "today/page", "nb_book" to "notes", "oc_wiki" to "oc/world", "oc_talk" to "oc", "trpg_pc" to "dice/pc", "trpg_camp" to "dice/camp", "trpg_bit" to "dice/camp", "tarot_read" to "tarot/log", "tarot_note" to "tarot", "spelllog" to "witch/book", "spell" to "witch", "client" to "clients", "meet" to "people/friends", "trip" to "outing", "countdown" to "calendar", "trpg_log" to "dice/camp", "nv_ch" to "kit/novel", "en_talk" to "vocab/speak", "capsule" to "mailbox", "en_write" to "vocab/write", "bk_mark" to "books", "herdate" to "tea")

/** 整理首頁：每一區的 App 可以往前移、收起來。收起來只是不顯示，資料都在，搜尋也找得到。 */
@Composable
fun ArrangeSheet(vm: app.everley.lifaos.ui.LifaViewModel, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    var hub by rememberSaveable { mutableStateOf(Hubs.all.first().id) }
    var tab by rememberSaveable { mutableStateOf("order") }
    NavMemory.watch(ctx)
    TeaSheet(onClose) {
        Text("整理 App", style = MaterialTheme.typography.titleLarge, color = p.ink)
        app.everley.lifaos.ui.components.SegTabs(listOf(app.everley.lifaos.ui.components.ChipOption("order", "順序"), app.everley.lifaos.ui.components.ChipOption("folder", "資料夾")), tab, { tab = it })
        if (tab == "folder") { FolderShelf(vm); return@TeaSheet }
        Text("按住右邊的把手上下拖就能換順序；收起來的不會不見，搜尋還是找得到。", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(vertical = 6.dp))
        Row(Modifier.sideScroll().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Hubs.all.forEach { h -> Chip(h.name, hub == h.id, { hub = h.id }) } }
        val list = NavMemory.ordered(ctx, hub, includeHidden = true)
        var drag by remember { mutableStateOf("") }
        var dy by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        val rowPx = with(androidx.compose.ui.platform.LocalDensity.current) { 66.dp.toPx() }
        fun moveBy(id:String,delta:Int):Boolean {val ids=NavMemory.ordered(ctx,hub,includeHidden=true).map{it.id}.toMutableList();val i=ids.indexOf(id);val j=i+delta;if(i<0||j !in ids.indices)return false;ids.removeAt(i);ids.add(j,id);NavMemory.setOrder(ctx,hub,ids);return true}
        Column(Modifier.heightIn(max = 430.dp).fillMaxHeight(0.62f)) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), userScrollEnabled = drag.isEmpty()) {
                items(list, key = { it.id }) { a ->
                    val hid = NavMemory.isHidden(ctx, a.id)
                    val mine = drag == a.id
                    Row(
                        (if (mine) Modifier else Modifier.animateItem()).fillMaxWidth().height(58.dp).graphicsLayer { alpha = if (hid) 0.5f else 1f; if (mine) { translationY = dy; scaleX = 1.03f; scaleY = 1.03f; shadowElevation = 10f; shape = RoundedCornerShape(24.dp); clip = true } }
                            .clip(RoundedCornerShape(24.dp)).background(if (mine) p.note else p.surface).padding(start = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LifaIcon(a.icon, null, size = 32.dp, tint = hexColor(a.colorHex)); Spacer(Modifier.width(12.dp))
                        Text(a.name, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f))
                        NookButton(if (hid) "放回來" else "收起來", { NavMemory.setHidden(ctx, a.id, !hid) }, kind = if (hid) ButtonKind.LEAF else ButtonKind.SOFT, small = true)
                        Box(
                            Modifier.size(48.dp).pointerInput(a.id, hub) {
                                detectVerticalDragGestures(
                                    onDragStart = { drag = a.id; dy = 0f; app.everley.lifaos.audio.Haptics.tap(ctx) },
                                    onDragEnd = { drag = ""; dy = 0f; app.everley.lifaos.audio.Haptics.tick(ctx) }, onDragCancel = { drag = ""; dy = 0f },
                                ) { ch, d ->
                                    ch.consume(); dy += d
                                    val ids = NavMemory.ordered(ctx, hub, includeHidden = true).map { it.id }.toMutableList()
                                    val i = ids.indexOf(a.id)
                                    val to = if (dy > rowPx * 0.55f) i + 1 else if (dy < -rowPx * 0.55f) i - 1 else i
                                    if (to != i && to in ids.indices) { ids.removeAt(i); ids.add(to, a.id); NavMemory.setOrder(ctx, hub, ids); dy -= (to - i) * rowPx; app.everley.lifaos.audio.Haptics.tick(ctx); SoundFx.step(to) }
                                }
                            }.semantics { contentDescription = "調整${a.name}順序";customActions=listOf(CustomAccessibilityAction("向上移動"){moveBy(a.id,-1)},CustomAccessibilityAction("向下移動"){moveBy(a.id,1)}) },
                            contentAlignment = Alignment.Center,
                        ) { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { repeat(3) { Box(Modifier.size(20.dp, 3.dp).clip(RoundedCornerShape(2.dp)).background(p.ink3)) } } }
                    }
                }
            }
        }
        NookButton("恢復原本的順序", { NavMemory.resetLayout(ctx) }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST)
    }
}

/** 首頁的霖蘅小卡：此刻她在做什麼、最新的一則、還有幾則等你看。 */
@Composable
fun TeaHomeCard(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val tulpas = vm.rows("tulpas") { it.tulpaDao().observeAll() }
    val posts = vm.rows("tea_posts") { it.socialPostDao().observeAll() }
    val her = tulpas.firstOrNull { RainneDay.isRainne(it.name) } ?: tulpas.firstOrNull() ?: return
    val c = hexColor(her.colorHex)
    val drafts = posts.count { it.state == TeaState.DRAFT }
    val sealed = sealedNow(vm)
    val last = if (sealed) null else posts.firstOrNull { it.author == TeaWho.HER && it.state == TeaState.LIVE && it.kind != "story" }
    val hour = remember { java.time.LocalTime.now().hour }
    val name = her.name.substringBefore(' ')
    val line = when { drafts > 0 -> "想貼 $drafts 則，等你看過"; last != null && TimeUtil.dateOf(last.at) == TimeUtil.today() -> last.text; RainneDay.isRainne(her.name) -> app.everley.lifaos.data.repository.HerClock.at(java.time.LocalDateTime.now(), vm.recs(app.everley.lifaos.data.repository.HerRec.DATE)).line; sealed -> "門還鎖著，點一下進去"; else -> last?.text ?: "一起貼第一則吧" }
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 72.dp).squish(src, 0.97f).clip(RoundedCornerShape(topStart = 34.dp, topEnd = 30.dp, bottomEnd = 36.dp, bottomStart = 30.dp)).background(p.mix(c, 0.2f))
            .clickable(src, null, role = Role.Button) { SoundFx.play(Cue.OPEN); scope.open(if (drafts > 0) "tea/feed+drafts" else "tea") }.padding(start = 12.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Portrait(her.imageUri, size = 52.dp, background = p.mix(c, 0.35f)) { LifaIcon(if (RainneDay.isRainne(her.name)) "fan" else "companion", null, size = 36.dp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("$name・茶話", style = MaterialTheme.typography.titleSmall, color = p.ink)
            Text(line, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (drafts > 0) Box(Modifier.size(30.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) { Text("$drafts", style = MaterialTheme.typography.labelLarge, color = androidx.compose.ui.graphics.Color.White) }
        else LifaIcon("teacup", null, size = 34.dp)
    }
}

/** 常用列：照打開的次數排，右邊是搜尋、整理、設定。 */
@Composable
fun OftenRow(scope: AppScope, onSearch: () -> Unit, onArrange: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val quests by scope.vm.quests.collectAsStateWithLifecycle()
    val apps = remember(quests.size) { (NavMemory.often(ctx, 6) + NavMemory.recent(ctx)).distinct().filter { !NavMemory.isHidden(ctx, it) }.mapNotNull { AppRegistry.get(it) }.take(6) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).sideScroll(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (apps.isEmpty()) Text("常用的 App 會出現在這裡。", style = MaterialTheme.typography.labelSmall, color = p.ink3)
            apps.forEach { a ->
                val c = hexColor(a.colorHex)
                Row(Modifier.clip(RoundedCornerShape(50)).background(p.mix(c, 0.16f)).clickable(role = Role.Button) { SoundFx.play(Cue.TAP); scope.open(a.id) }.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon(a.icon, null, size = 18.dp, tint = p.mix(c, 0.7f, p.ink)); Spacer(Modifier.width(5.dp))
                    Text(a.name, style = MaterialTheme.typography.labelSmall, color = p.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
        }
        IconCircleButton("search", "搜尋", onSearch, size = 40.dp)
        Spacer(Modifier.width(4.dp))
        IconCircleButton("grid", "整理 App", onArrange, size = 40.dp, background = androidx.compose.ui.graphics.Color.Transparent)
        IconCircleButton("sliders", "設定", { scope.open("settings") }, size = 40.dp, background = androidx.compose.ui.graphics.Color.Transparent)
    }
    Spacer(Modifier.height(2.dp))
}

private class QuickAct(val title: String, val sub: String, val icon: String, val route: String = "", val run: () -> Unit = {})
/** 搜尋框裡打得出來的動作 */
private fun quickActs(k: String, vm: app.everley.lifaos.ui.LifaViewModel): List<QuickAct> {
    val all = listOf(
        "開工 上班 start" to QuickAct("開工", "工作室開始計時", "play", "atelier") { vm.exec { stStart(app.everley.lifaos.data.repository.St.mode(vm.prefs.value.energy).key) } },
        "五分鐘 5分鐘 起步" to QuickAct("起步鐘，先五分鐘", "", "bolt", "timers") { vm.startStarter("", "") },
        "請假 休息 今天不行" to QuickAct("今天請假", "課、工作和小事都順延，提醒收到最少", "bed") { vm.exec { dayOff(true) }; vm.reschedule() },
        "最近刪除 刪掉 找回 救回 垃圾桶 復原 undo trash deleted" to QuickAct("最近刪除", "刪掉的留三十天", "trash", "settings/trash"), "今日一頁 今天做了什麼 日報 today page" to QuickAct("今日一頁", "已經自己排好了", "scroll", "today/page"),
        "眼睛圖書館 卡住 沒靈感 畫什麼 審美 stuck" to QuickAct("眼睛圖書館", "抽三張來畫", "eye", "kit/eye"), "測試 試試看 哪裡怪怪 回報 bug report" to QuickAct("請幫我試這幾個", "", "check", "settings/try"),
        "睡覺 睡前 晚安" to QuickAct("睡前流程", "大約五分鐘", "moon", "sats"), "吃什麼 肚子餓 吃飯" to QuickAct("這一餐怎麼配", "", "rice", "food"),
        "出價 得標 競標" to QuickAct("打開競標台", "", "flag", "atelier/sell"), "抽牌 塔羅" to QuickAct("抽一張牌", "", "cards", "tarot"), "備份" to QuickAct("備份", "", "folder", "settings/backup"),
    )
    return all.filter { (w, _) -> w.split(' ').any { it.startsWith(k) || k.startsWith(it) } }.map { it.second }
}
