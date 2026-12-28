// File: app/src/main/java/app/everley/lifaos/ui/screens/quests/BossScreen.kt
package app.everley.lifaos.ui.screens.quests

import app.everley.lifaos.ui.components.num
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.data.repository.bossFromGoal
import app.everley.lifaos.data.repository.bossFromJob
import app.everley.lifaos.data.repository.real
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.BossEntity
import app.everley.lifaos.data.local.entity.BossStep
import app.everley.lifaos.data.local.entity.BossUnit
import app.everley.lifaos.data.repository.LifaTags
import app.everley.lifaos.data.repository.manualBossHit
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/**
 * Boss 討伐：多天磨血、永不回血。專注分鐘或拆好的小步驟都會打牠；
 * 弱點標籤的任務傷害更高，半血進入第二階段。
 */
@Composable
fun BossScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val bosses by vm.bosses.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<BossEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }
    val target = bosses.firstOrNull { it.id == player.targetBossId && it.status == "active" } ?: bosses.firstOrNull { it.status == "active" }
    val hits = vm.rows("bossHits") { it.bossHitDao().observeAll() }
    val rules by vm.rules.collectAsStateWithLifecycle()
    val links = vm.recs(app.everley.lifaos.data.repository.BossLink.KIND).associate { it.id.removePrefix("bl_") to it.refId }
    val defeated = bosses.filter { it.status != "active" }

    ScreenList {
        if (target == null) item {
            LifaCard(accent = p.star) {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    app.everley.lifaos.ui.art.ChestArt(size = 84.dp)
                    Text(if (bosses.isEmpty()) "還沒有 Boss" else "所有 Boss 都已被擊敗", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp))
                    Text("召喚下一隻，或重新挑戰以前的 Boss。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                }
            }
        }
        target?.let { b ->
            item(key = "target_" + b.id) {
                val c = hexColor(b.colorHex)
                LifaCard(accent = c) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TagChip("永不回血", accent = p.leaf)
                        if (b.elite) TagChip("菁英", Modifier.padding(start = 4.dp), icon = "crown", accent = p.star)
                        Spacer(Modifier.weight(1f))
                        TagChip("${b.rewardBells}", icon = "bells", accent = p.wood)
                        if (b.rewardTickets > 0) TagChip("${b.rewardTickets}", Modifier.padding(start = 4.dp), icon = "ticket", accent = p.indigo)
                        if (b.rewardSeals > 0) TagChip("${b.rewardSeals}", Modifier.padding(start = 4.dp), icon = "star", accent = p.star)
                        Spacer(Modifier.width(6.dp))
                        IconCircleButton("edit", "編輯 ${b.name}", { editing = b }, size = 36.dp, background = p.surface)
                    }
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        BossGlyph(b, Modifier.size(150.dp))
                        Text(b.name + if (b.elite) "・菁英" else "", style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        if (b.desc.isNotBlank()) Text(b.desc, style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = p.ink2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    LifaProgressBar(b.hp.toFloat() / b.hpMax.coerceAtLeast(1), color = p.coral, height = 14.dp, marks = listOf(0.5f))
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        Text("HP ${b.hp} / ${b.hpMax}${if (b.unit == BossUnit.MINUTES) " 專注分鐘" else " 步"}", style = MaterialTheme.typography.labelSmall, color = p.ink, modifier = Modifier.weight(1f))
                        Text("${((1f - b.hp.toFloat() / b.hpMax.coerceAtLeast(1)) * 100).toInt()}% 已削減", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                    }
                    if (b.phase2) Text(b.phaseLine.ifBlank { "第二階段：牠開始認真了，但你也是。" }, style = MaterialTheme.typography.bodySmall, color = p.ink, modifier = Modifier.padding(top = 6.dp))
                    links[b.id]?.let { k -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).background(p.mix(p.star, 0.3f)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("target", null, size = 20.dp); Text(if (k == "on:exam") "複習到哪個單元，牠就少哪一格" else "只有為了這件事的專注打得到牠", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(start = 8.dp)) } }
                    if (b.weak.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("弱點：", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                            b.weak.split(',', '，').map { it.trim() }.filter { it.isNotEmpty() }.forEach { w -> TagChip(w, Modifier.padding(end = 4.dp), icon = LifaTags.all.firstOrNull { it.name == w }?.icon ?: "tag") }
                        }
                        Text("帶有弱點標籤的任務也會打到牠。", style = MaterialTheme.typography.bodySmall, color = p.ink3)
                    }
                    if (b.unit == BossUnit.STEPS && b.steps.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        b.steps.forEach { s -> BossStepRow(s) { if (!s.done) { if (s.id.startsWith("u:")) scope.open("academy/course") else vm.bossStep(b.id, s.id) } } }
                    } else {
                        Text("每次專注有 ${(rules.critChance * 100).toInt()}% 機率「靈感爆擊」（傷害 ×${fmtNum(rules.critMult)}）。", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 8.dp))
                        Spacer(Modifier.height(8.dp))
                        NookButton("5 分鐘起步鐘（5 傷害）", { vm.startStarter(links[b.id].orEmpty(), if (links[b.id] != null) b.name else ""); scope.open("timers") }, Modifier.fillMaxWidth(), kind = ButtonKind.PRIMARY, icon = "bolt")
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NookButton("番茄鐘（整輪專注）", { scope.open("timers" + links[b.id]?.let { "/$it" }.orEmpty()) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "timer", small = true)
                            NookButton("我專注過了", { manual = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "edit", small = true)
                        }
                    }
                    AllyRow(vm, b)
                    if (b.realReward.isNotBlank()) TagChip("擊敗後：${b.realReward}", Modifier.padding(top = 8.dp), icon = "gift", accent = p.sakura)
                    // 最近的打擊紀錄
                    val log = hits.filter { it.bossId == b.id }.take(4)
                    if (log.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        log.forEach { h -> TagChip((if (h.crit) "爆擊 " else "") + "-${h.dmg}・${TimeUtil.friendly(h.at)}", icon = if (h.crit) "bolt" else "sword", accent = if (h.crit) p.star else p.coral) }
                    }
                }
            }
        }
        item(key = "real") { RealBoss(vm, bosses) }
        item { SectionHeader("討伐名單") { NookButton("召喚新 Boss", { creating = true }, kind = ButtonKind.SOFT, icon = "plus", small = true) } }
        val active = bosses.filter { it.status == "active" }
        if (active.isEmpty()) item { EmptyState("目前沒有討伐中的 Boss。把一件拖很久的大事變成 Boss，用專注慢慢磨牠。", icon = "sword", starter = "boss", action = { NookButton("變一隻出來", { creating = true }, icon = "sword") }) }
        active.forEach { b ->
            item(key = b.id) {
                val on = b.id == target?.id
                LifaCard(accent = if (on) p.star else null, padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BossGlyph(b, Modifier.size(50.dp), still = true)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(b.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                            Text("HP ${b.hp}/${b.hpMax}${if (b.unit == BossUnit.MINUTES) " 分" else " 步"}", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                            LifaProgressBar(b.hp.toFloat() / b.hpMax.coerceAtLeast(1), Modifier.padding(top = 4.dp, end = 8.dp), color = p.coral, height = 6.dp)
                        }
                        if (on) TagChip("出戰中", icon = "sword", accent = p.star) else NookButton("設為目標", { vm.setTargetBoss(b.id) }, kind = ButtonKind.SOFT, small = true)
                        IconCircleButton("edit", "編輯 ${b.name}", { editing = b }, size = 38.dp, background = Color.Transparent)
                    }
                }
            }
        }
        if (defeated.isNotEmpty()) {
            item { SectionHeader("戰勝紀念") { Text("累計擊敗 ${player.stats["bossesDefeated"] ?: 0} 次", style = MaterialTheme.typography.labelSmall, color = p.ink3) } }
            defeated.forEach { b ->
                item(key = b.id) {
                    LifaCard(onClick = { editing = b }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BossGlyph(b, Modifier.size(44.dp), still = true, asleep = true)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(b.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                                Text((if (b.defeatedAt.isNotBlank()) "${TimeUtil.friendly(b.defeatedAt)}・" else "") + "第 ${b.defeatCount} 次擊敗", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                            }
                            NookButton("再挑戰", { vm.rematchBoss(b.id); LifaMessenger.banner("「${b.name}」又出現了，這次你更強了", "Boss 討伐", "sword") }, kind = ButtonKind.SOFT, icon = "refresh", small = true)
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) BossEditor(vm, editing) { creating = false; editing = null }
    if (manual) {
        CrudSheet(
            title = "手動補記專注", fields = listOf(FieldSpec.Number("min", "專注了幾分鐘", min = 1.0, max = 600.0), FieldSpec.Text("note", "做了什麼（可空白）")),
            initial = mapOf("min" to 25, "note" to ""), onDismiss = { manual = false }, icon = "sword", isNew = false,
            note = "一樣會打到目前的 Boss，也可能會心一擊。",
            onSave = { v ->
                val m = v.int("min"); val n = v.str("note")
                vm.exec {
                    val hit = manualBossHit(m, n)
                    if (hit != null) app.everley.lifaos.audio.SoundFx.play(if (hit.defeated) app.everley.lifaos.audio.Cue.BOSS_DOWN else if (hit.crit) app.everley.lifaos.audio.Cue.HIT_BIG else app.everley.lifaos.audio.Cue.HIT)
                    if (hit != null) LifaMessenger.banner(if (hit.defeated) "擊敗了 ${hit.bossName}！" else "${hit.bossName} 受到 ${hit.damage} 點傷害${if (hit.crit) "（會心一擊！）" else ""}", "Boss 討伐", "sword")
                }
                null
            },
        )
    }
}

private fun fmtNum(d: Double): String = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()

@Composable
private fun BossStepRow(s: BossStep, onHit: () -> Unit) {
    val p = LifaTheme.colors
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, enabled = !s.done, onClick = onHit).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(26.dp).clip(CircleShape).background(if (s.done) p.coral else p.surface2), contentAlignment = Alignment.Center) {
            LifaIcon(if (s.done) "check" else "sword", null, size = 15.dp, tint = if (s.done) p.surface else p.ink2)
        }
        Spacer(Modifier.width(10.dp))
        Text(s.text, style = MaterialTheme.typography.bodyMedium, color = if (s.done) p.ink3 else p.ink)
    }
}

/** 原創 Q 版怪物（與網頁版同一套）：史萊姆、悶熱霧、雜亂迷宮、小幽靈、雲朵。受傷時會皺眉一下。 */
@Composable
fun BossGlyph(b: BossEntity, modifier: Modifier = Modifier, still: Boolean = false, asleep: Boolean = false) {
    var hit by remember(b.id) { mutableStateOf(false) }
    var lastHp by remember(b.id) { androidx.compose.runtime.mutableIntStateOf(b.hp) }
    LaunchedEffect(b.hp) {
        if (b.hp < lastHp) { hit = true; kotlinx.coroutines.delay(650); hit = false }
        lastHp = b.hp
    }
    val mood = when { asleep || b.status != "active" -> "dead"; hit -> "hit"; else -> "idle" }
    val svg = remember(b.shape, b.colorHex, mood) { app.everley.lifaos.ui.art.Art.monster(b.shape, b.colorHex, mood) }
    val shake = if (hit && LifaTheme.motion.enabled) {
        rememberInfiniteTransition(label = "shake").animateFloat(-4f, 4f, infiniteRepeatable(tween(70), RepeatMode.Reverse), label = "s").value
    } else 0f
    app.everley.lifaos.ui.art.SvgArt(svg, modifier.graphicsLayer { translationX = shake * density }, description = b.name, animated = !still && mood == "idle")
}

@Composable
private fun BossEditor(vm: LifaViewModel, b: BossEntity?, onClose: () -> Unit) {
    val base = b ?: BossEntity(id = TimeUtil.newId("boss"), name = "")
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val fields = listOf(
        FieldSpec.Text("name", "Boss 名稱", required = true, placeholder = "例如：拖延史萊姆"),
        FieldSpec.Text("desc", "牠代表的那件事", multiline = true),
        FieldSpec.Pick("shape", "長相", listOf(Option("slime", "史萊姆"), Option("fog", "悶熱霧"), Option("maze", "雜亂迷宮"), Option("ghost", "小幽靈"), Option("cloud", "雲朵"))),
        FieldSpec.ColorPick("colorHex", "顏色"),
        FieldSpec.Pick("unit", "怎麼打牠", listOf(Option(BossUnit.MINUTES, "專注分鐘"), Option(BossUnit.STEPS, "拆成小步驟"))),
        FieldSpec.Number("hpMax", "總血量（分鐘）", min = 1.0, max = 10_000.0, hint = "選「小步驟」時，血量就是步驟數"),
        FieldSpec.Lines("steps", "小步驟", hint = "一行一步"),
        FieldSpec.Text("weak", "弱點（分類或標籤名稱，用逗號分開）", placeholder = "例如：畫畫,文字"),
        FieldSpec.Number("rewardBells", "鈴錢", max = 99_999.0),
        FieldSpec.Number("rewardTickets", "扭蛋券", max = 99.0),
        FieldSpec.Number("rewardSeals", "星輝印章", max = 99.0),
        FieldSpec.Pick("dropFragmentId", "掉落碎片", Opts.fragments(fragments)),
        FieldSpec.Number("dropQty", "碎片數量", min = 1.0, max = 99.0),
        FieldSpec.Text("realReward", "真實獎勵（可空白）"),
        FieldSpec.Text("phaseLine", "第二階段台詞（可空白）"),
        FieldSpec.Toggle("elite", "菁英 Boss"),
    )
    val initial = mapOf(
        "name" to base.name, "desc" to base.desc, "colorHex" to base.colorHex, "shape" to base.shape, "unit" to base.unit, "hpMax" to base.hpMax,
        "steps" to base.steps.map { it.text }, "weak" to base.weak,
        "rewardBells" to base.rewardBells, "rewardTickets" to base.rewardTickets, "rewardSeals" to base.rewardSeals,
        "dropFragmentId" to base.dropFragmentId, "dropQty" to base.dropQty, "realReward" to base.realReward, "phaseLine" to base.phaseLine, "elite" to base.elite,
    )
    CrudSheet(
        title = if (b == null) "召喚新 Boss" else "編輯 Boss",
        fields = fields, initial = initial, onDismiss = onClose, icon = "sword", isNew = b == null,
        note = "Boss 永遠不會回血。打不動的日子，牠也只是在原地等你。",
        onSave = { v ->
            val unit = v.str("unit").ifBlank { BossUnit.MINUTES }
            val old = base.steps.associateBy { it.text }
            val steps = v.list("steps").mapIndexed { i, t -> old[t] ?: BossStep("bs_${System.currentTimeMillis()}_$i", t) }
            if (unit == BossUnit.STEPS && steps.isEmpty()) return@CrudSheet "選了「小步驟」就至少寫一步"
            val hpMax = if (unit == BossUnit.STEPS) steps.size else v.int("hpMax").coerceAtLeast(1)
            val hp = if (b == null) (if (unit == BossUnit.STEPS) steps.count { !it.done } else hpMax) else
                if (unit == BossUnit.STEPS) steps.count { !it.done } else base.hp.coerceAtMost(hpMax)
            vm.save(
                base.copy(
                    name = v.str("name").trim(), desc = v.str("desc"), colorHex = v.str("colorHex").ifBlank { base.colorHex }, shape = v.str("shape").ifBlank { base.shape }, unit = unit,
                    hpMax = hpMax, hp = hp, steps = steps, weak = v.str("weak").split(',', '，').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(","),
                    rewardBells = v.int("rewardBells"), rewardTickets = v.int("rewardTickets"), rewardSeals = v.int("rewardSeals"),
                    dropFragmentId = v.str("dropFragmentId"), dropQty = v.int("dropQty").coerceAtLeast(1), realReward = v.str("realReward"), phaseLine = v.str("phaseLine"), elite = v.bool("elite"),
                ),
                v.str("name").trim(),
            )
            null
        },
        onDelete = b?.let { { vm.delete(it) } },
    )
}

/** 把真的大事變成 Boss：手上的委託、大目標。考試的那隻考前兩週會自己出現。 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun RealBoss(vm: LifaViewModel, bosses: List<BossEntity>) {
    val p = LifaTheme.colors; val ids = bosses.map { it.id }.toSet(); val extra = vm.recs(app.everley.lifaos.data.local.entity.Rec.COMMX).associateBy { it.id }
    val jobs = vm.rows("bounties") { it.bountyDao().observeAll() }.filter { it.real && it.sealedAt.isBlank() && it.stage != app.everley.lifaos.data.local.entity.BountyStage.POSTED && "boss_job_${it.id}" !in ids }.take(5)
    val goals = vm.recs(app.everley.lifaos.data.local.entity.Rec.GOAL).filter { it.state != "done" && it.state != "off" && "boss_goal_${it.id}" !in ids }.take(3)
    var job by remember { mutableStateOf<app.everley.lifaos.data.local.entity.BountyEntity?>(null) }; var goal by remember { mutableStateOf<app.everley.lifaos.data.local.entity.RecordEntity?>(null) }
    LifaCard {
        Text("把真的大事變成 Boss", style = MaterialTheme.typography.titleLarge, color = p.ink)
        Text("選一件，為它花的每一分鐘都會打到牠。事情做完，牠就倒下。", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
        if (jobs.isEmpty() && goals.isEmpty()) Text("接下委託或寫一個大目標，這裡就能選。期中考和期末考的 Boss 會在考前兩週自己出現。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 8.dp))
        else androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            jobs.forEach { b -> app.everley.lifaos.ui.components.Chip(b.title.take(14), false, { job = b }, icon = "pin") }; goals.forEach { g -> app.everley.lifaos.ui.components.Chip(g.title.take(14), false, { goal = g }, icon = "target") }
        }
    }
    val name = job?.title ?: goal?.title
    if (name != null) CrudSheet("「${name.take(14)}」大概要多久", listOf(FieldSpec.Number("h", "幾小時", min = 1.0, max = 500.0, hint = "抓個大概就好，之後能改")), mapOf("h" to if (job != null) 8 else 20), onDismiss = { job = null; goal = null }, icon = "sword", isNew = true, onSave = { v ->
        val b = job; val g = goal; val h = v.num("h"); job = null; goal = null
        vm.exec { val x = if (b != null) bossFromJob(b, (h - (extra["cx_${b.id}"]?.num ?: 0.0)).coerceAtLeast(1.0)) else bossFromGoal(g!!, h.toInt()); setTargetBoss(x.id); LifaMessenger.banner("「${x.name}」站到你面前了", "Boss 討伐", "sword") }; null })
}
