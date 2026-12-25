// File: app/src/main/java/app/everley/lifaos/data/backup/WebStateConverter.kt
package app.everley.lifaos.data.backup

import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.util.TimeUtil
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/**
 * 網頁版 Lifa OS（v1–v6）的存檔 → 原生版資料表。
 * 同一套對照同時用在兩個地方：
 *  1. 內建內容包（assets/web_default.json，網頁版 v6 的完整初始內容）：第一次啟動或升級時補上缺的項目。
 *  2. 「設定 → 備份 → 匯入」網頁版匯出的 JSON：把你在網頁版的進度整個搬過來。
 */
class WebData {
    // ── 內容（任務、商店、扭蛋……）──
    val quests = mutableListOf<QuestEntity>()
    val chains = mutableListOf<QuestChainEntity>()
    val shop = mutableListOf<ShopItemEntity>()
    val machines = mutableListOf<GachaMachineEntity>()
    val prizes = mutableListOf<GachaPrizeEntity>()
    val recipes = mutableListOf<CraftRecipeEntity>()
    val fragments = mutableListOf<FragmentEntity>()
    val items = mutableListOf<ItemDefEntity>()
    val skills = mutableListOf<LifeSkillEntity>()
    val expeditions = mutableListOf<ExpeditionLocationEntity>()
    val fates = mutableListOf<FateEntity>()
    val bosses = mutableListOf<BossEntity>()
    val wheels = mutableListOf<WheelEntity>()
    val slips = mutableListOf<OmikujiSlipEntity>()
    val titles = mutableListOf<TitlePartEntity>()
    val affFolders = mutableListOf<AffirmationFolderEntity>()
    val affirmations = mutableListOf<AffirmationEntity>()
    val chest = mutableListOf<ChestRewardEntity>()
    val passLevels = mutableListOf<PassLevelEntity>()
    val festivals = mutableListOf<FestivalEntity>()
    val milestones = mutableListOf<StampMilestoneEntity>()
    val achievements = mutableListOf<AchievementEntity>()
    val mailRules = mutableListOf<MailRuleEntity>()
    val npcs = mutableListOf<MailNpcEntity>()
    val theater = mutableListOf<TheaterLineEntity>()
    val letters = mutableListOf<MailLetterEntity>()
    val tulpas = mutableListOf<TulpaEntity>()
    val wonderland = mutableListOf<WonderlandCardEntity>()
    val duo = mutableListOf<DuoJournalEntity>()
    val scripts = mutableListOf<ShiftScriptEntity>()
    val anchors = mutableListOf<ShiftAnchorEntity>()
    val methods = mutableListOf<ShiftMethodEntity>()
    val rituals = mutableListOf<RitualTemplateEntity>()
    val domains = mutableListOf<RealityDomainEntity>()
    val overrides = mutableListOf<RealityOverrideEntity>()
    val crystals = mutableListOf<CrystalEntity>()
    val pets = mutableListOf<PetEntity>()
    val calCategories = mutableListOf<CalCategoryEntity>()
    val events = mutableListOf<CalendarEventEntity>()
    val calTemplates = mutableListOf<CalTemplateEntity>()
    val ledgerCategories = mutableListOf<LedgerCategoryEntity>()
    val bounties = mutableListOf<BountyEntity>()
    val selfCare = mutableListOf<SelfCareItemEntity>()
    val genderImages = mutableListOf<GenderImageEntity>()
    val traitPools = mutableListOf<OcTraitPoolEntity>()
    val ocIdeas = mutableListOf<OcIdeaEntity>()
    val lifeTimers = mutableListOf<TimerPresetEntity>()
    val tarot = mutableListOf<TarotCardEntity>()

    // ── 個人進度（只在匯入網頁版存檔時使用）──
    val accounts = mutableListOf<AccountEntity>()
    val transactions = mutableListOf<TransactionEntity>()
    val redemptions = mutableListOf<RedemptionEntity>()
    val vault = mutableListOf<CoolingVaultEntity>()
    val pulls = mutableListOf<GachaPullEntity>()
    val readings = mutableListOf<TarotReadingEntity>()
    val shiftLogs = mutableListOf<ShiftLogEntity>()
    val tkLogs = mutableListOf<TkLogEntity>()
    val manifestLogs = mutableListOf<ManifestLogEntity>()
    val stickers = mutableListOf<MoodStickerEntity>()
    val journals = mutableListOf<JournalEntity>()
    val stamps = mutableListOf<LoginStampEntity>()
    val chronicles = mutableListOf<ChronicleEntity>()
    val bag = mutableListOf<BagEntity>()

    /** 玩家與規則的差異（匯入時套用；內容包只取名稱類設定） */
    var player: ((PlayerStateEntity) -> PlayerStateEntity)? = null
    var rules: ((GameRulesEntity) -> GameRulesEntity)? = null
}

object WebStateConverter {
    /** 網頁版存檔的特徵：有 quests、profile 與 shopItems。 */
    fun looksLikeWeb(root: JsonObject): Boolean =
        root["quests"] is JsonArray && root["profile"] is JsonObject && (root["shopItems"] is JsonArray || root["realityOverrides"] is JsonArray)

    /** 網頁版的帳戶 id → 原生版 */
    private val ACCOUNT = mapOf("acc_safe" to "acc_survival", "acc_dream" to "acc_hotel", "acc_joy" to "acc_fun")
    /** 網頁版的扭蛋機 id → 原生版 */
    private val MACHINE = mapOf("universe_hint" to "gm_hint", "reality_reward" to "gm_reward")
    private val PRIZE_KIND = mapOf(
        "hint" to "affirmation", "english" to "affirmation", "tarot" to "affirmation", "oc_spark" to "affirmation",
        "reward" to "reward", "joy" to "reward", "loot" to "loot", "title" to "loot", "memory" to "memory",
        "oc_new" to "oc", "shift_new" to "shift_new", "fragment" to "fragment", "word" to "word", "oc" to "oc",
    )
    private val PACK_FRAGS = listOf("fr_ink", "fr_coin", "fr_page", "fr_moss", "fr_mint", "fr_moon", "fr_shell", "fr_thread")

    fun acc(id: String?): String = id?.let { ACCOUNT[it] ?: it }.orEmpty()

    fun convert(root: JsonObject): WebData {
        val d = WebData()
        val now = TimeUtil.nowIso()
        val links = root.obj("links")
        val bagObj = root.obj("bag")

        // ── 任務 ──
        root.arr("quests")?.objs()?.forEachIndexed { n, q ->
            val id = q.str("id") ?: return@forEachIndexed
            val tier = q.str("tier") ?: QuestTier.DAILY
            val tags = q.arr("tags")?.strings().orEmpty()
            val fit = q.arr("energyFit")?.strings().orEmpty()
            val energy = when {
                tier == QuestTier.LOW || ("low" in fit && fit.size <= 2 && tier == QuestTier.DAILY) -> "low"
                tags.any { it in setOf("art", "write", "commission") } && tier in setOf(QuestTier.WEEKLY, QuestTier.MAIN, QuestTier.MONTHLY) -> "surge"
                else -> "steady"
            }
            val track = q.obj("track")
            val reveal = q.obj("reveal")
            d.quests += QuestEntity(
                id = id, title = q.str("title") ?: "任務", tier = tier, category = q.str("category").orEmpty(), note = q.str("note").orEmpty(),
                durationMin = q.int("durationMin") ?: 5, rewardBells = q.int("rewardBells") ?: 60, rewardTickets = q.int("rewardTickets") ?: 0,
                rewardSeals = q.int("rewardSeals") ?: 0, energy = energy, status = q.str("status") ?: QuestStatus.OPEN, doneAt = q.str("doneAt").orEmpty(),
                subtasks = q.arr("subtasks")?.objs()?.map { s -> Subtask(s.str("id") ?: TimeUtil.newId("st"), s.str("text").orEmpty(), s.bool("done") ?: false) }.orEmpty(),
                target = (q.int("target") ?: 1).coerceAtLeast(1), progress = q.int("progress") ?: 0, carried = q.int("carried") ?: 0,
                moon = q.str("moon") ?: "any", season = q.str("season").orEmpty(), rolling = q.bool("rolling") ?: false,
                skillId = q.str("skillId").orEmpty(), dropFragmentId = q.str("dropFragmentId").orEmpty(), dropQty = q.int("dropQty") ?: 1,
                linkedOverrideId = q.str("linkedOverrideId").orEmpty(), sortOrder = 100 + n, createdAt = now, updatedAt = now,
                tags = tags, chainId = q.str("chain").orEmpty(), chainStep = q.int("chainStep") ?: 0, afterId = q.str("after").orEmpty(),
                needSkill = q.str("needSkill").orEmpty(), trackStat = track?.str("stat").orEmpty(), trackPer = track?.int("per") ?: 1,
                doneCount = q.int("doneCount") ?: 0, hidden = q.bool("hidden") ?: false, revealStat = reveal?.str("stat").orEmpty(),
                revealGte = reveal?.int("gte") ?: 0, revealHint = q.str("revealHint").orEmpty(),
            )
        }
        root.arr("questChains")?.objs()?.forEach { c ->
            val id = c.str("id") ?: return@forEach
            val done = links?.arr("chainsDone")?.strings().orEmpty()
            d.chains += QuestChainEntity(id = id, name = c.str("name") ?: "主線", icon = c.str("icon") ?: "flag", colorHex = c.str("color") ?: "#F2B23A",
                doneText = c.str("done").orEmpty(), rewards = c.arr("rewards")?.objs()?.mapNotNull { reward(it) }.orEmpty(),
                completedAt = if (id in done) now else "", updatedAt = now)
        }

        // ── 商城與扭蛋 ──
        root.arr("shopItems")?.objs()?.forEachIndexed { n, o ->
            val id = o.str("id") ?: return@forEachIndexed
            val cat = o.str("category") ?: "日常快樂券"
            d.shop += ShopItemEntity(id = id, title = o.str("title") ?: "獎勵", category = cat, description = o.str("description").orEmpty(),
                costBells = o.int("costBells") ?: 300, costSeals = o.int("costSeals") ?: 0, realMoneyTwd = o.int("realMoneyCostTWD") ?: 0,
                requiresDepositTwd = o.int("requiresDepositGoalTWD") ?: 0, needsCooling = o.bool("needsCoolingLock") ?: false,
                coolingHours = o.int("coolingHours") ?: 24, isFood = cat == "日常快樂券" || cat == "美食與收藏券", sortOrder = 100 + n, updatedAt = now)
        }
        root.arr("gachaMachines")?.objs()?.forEach { m ->
            val wid = m.str("id") ?: return@forEach
            val id = MACHINE[wid] ?: wid
            d.machines += GachaMachineEntity(id = id, name = m.str("name") ?: "扭蛋機", track = if (wid == "small_joys" || wid == "reality_reward") "reward" else "hint",
                costType = m.str("costType") ?: "ticket", cost = m.int("cost") ?: 1, freeDaily = m.int("freeDaily") ?: 0,
                freeUsedDate = m.str("freeUsedDate").orEmpty(), freeUsedCount = m.int("freeUsedCount") ?: 0, pityEvery = m.int("pityEvery") ?: 10,
                pityRarity = m.str("pityRarity") ?: "SR", pityCounter = m.int("pityCounter") ?: 0, colorHex = m.str("color") ?: "#8B9DF2",
                updatedAt = now, shortName = m.str("short").orEmpty(), icon = m.str("icon") ?: "gacha", desc = m.str("desc").orEmpty())
            m.arr("pool")?.objs()?.forEach { p ->
                val pid = p.str("id") ?: return@forEach
                val rw = p.obj("reward")
                val rewards = when {
                    rw == null -> emptyList()
                    rw.str("type") == "pack" -> PACK_FRAGS.map { f -> RewardSpec(type = RewardType.FRAGMENT, amount = rw.int("amount") ?: 2, fragmentId = f) }
                    else -> listOfNotNull(reward(rw))
                }
                d.prizes += GachaPrizeEntity(id = pid, machineId = id, title = p.str("title") ?: "獎品", detail = p.str("detail").orEmpty(),
                    rarity = p.str("rarity") ?: "N", weight = p.int("weight") ?: 10, kind = PRIZE_KIND[p.str("kind")] ?: "affirmation",
                    budgetTwd = p.int("budgetTWD") ?: 0, enabled = p.bool("enabled") ?: true, updatedAt = now, rewards = rewards,
                    memorySrc = p.str("src").orEmpty(), noDup = p.bool("noDup") ?: false)
            }
        }
        root.arr("craftingRecipes")?.objs()?.forEach { r ->
            val id = r.str("id") ?: return@forEach
            val inputs = r.arr("inputs")?.objs()?.mapNotNull { i -> i.str("fragmentId")?.let { RecipeInput(it, i.int("qty") ?: 1) } }
                ?: listOf("A", "B", "C").mapNotNull { k -> r.str("frag$k")?.takeIf { it.isNotBlank() }?.let { RecipeInput(it, r.int("qty$k") ?: 1) } }
            d.recipes += CraftRecipeEntity(id = id, name = r.str("name") ?: "配方", desc = r.str("desc").orEmpty(), inputs = inputs,
                outType = r.str("outType") ?: RecipeOut.REAL, outTitle = r.str("outTitle").orEmpty(), outAmount = r.int("outAmount") ?: 1,
                outFragmentId = r.str("outFragmentId").orEmpty(), crafted = r.int("crafted") ?: 0, updatedAt = now,
                outItemId = r.str("outItemId").orEmpty(), needSkill = r.str("needSkill").orEmpty(), skillId = r.str("skillId").orEmpty())
        }
        root.arr("fragments")?.objs()?.forEach { f ->
            val id = f.str("id") ?: return@forEach
            d.fragments += FragmentEntity(id = id, name = f.str("name") ?: "碎片", icon = f.str("icon") ?: "gem", colorHex = f.str("color") ?: "#B39CE6",
                count = f.int("count") ?: 0, desc = f.str("desc").orEmpty(), updatedAt = now)
        }
        root.arr("itemDefs")?.objs()?.forEachIndexed { n, i ->
            val id = i.str("id") ?: return@forEachIndexed
            d.items += ItemDefEntity(id = id, name = i.str("name") ?: "道具", icon = i.str("icon") ?: "gift", colorHex = i.str("color") ?: "#E0A048",
                fx = i.str("fx").orEmpty(), v = i.dbl("v") ?: 0.0, hours = i.int("hours") ?: 0, uses = i.int("uses") ?: -1,
                desc = i.str("desc").orEmpty(), npcId = i.str("npc").orEmpty(), sortOrder = n, updatedAt = now)
        }
        bagObj?.forEach { (k, v) -> (v as? JsonPrimitive)?.intOrNull?.let { d.bag += BagEntity(k, it, now) } }
        root.arr("lifeSkills")?.objs()?.forEachIndexed { n, s ->
            val id = s.str("id") ?: return@forEachIndexed
            d.skills += LifeSkillEntity(id = id, name = s.str("name") ?: "技能", icon = s.str("icon") ?: "star", colorHex = s.str("color") ?: "#56BA5A",
                level = s.int("level") ?: 1, exp = s.int("exp") ?: 0, desc = s.str("desc").orEmpty(), perk = s.str("perk").orEmpty(),
                linkedOverrideId = s.str("linkedOverrideId").orEmpty(), keywords = s.arr("keywords")?.strings().orEmpty(), sortOrder = n, updatedAt = now,
                tags = s.arr("tags")?.strings().orEmpty(),
                perks = s.arr("perks")?.objs()?.map { p ->
                    PerkSpec(p.int("lv") ?: 1, p.str("name").orEmpty(), p.str("fx").orEmpty(), p.dbl("v") ?: 1.0, p.str("text").orEmpty(), p.str("tag").orEmpty(), p.obj("reward")?.let { reward(it) })
                }.orEmpty())
        }

        // ── 冒險 ──
        root.arr("expeditions")?.objs()?.forEach { e ->
            val id = e.str("id") ?: return@forEach
            d.expeditions += ExpeditionLocationEntity(id = id, name = e.str("name") ?: "地點", place = e.str("place").orEmpty(), minutes = e.int("minutes") ?: 30,
                colorHex = e.str("color") ?: "#81F1F7", postcards = e.arr("postcards")?.strings().orEmpty(), ocPrompts = e.arr("ocPrompts")?.strings().orEmpty(),
                words = e.arr("words")?.strings().orEmpty(), fragmentId = e.str("fragId").orEmpty(), fragMin = e.int("fragMin") ?: 1, fragMax = e.int("fragMax") ?: 2,
                fragChance = e.int("fragChance") ?: 70, updatedAt = now, skillId = e.str("skillId").orEmpty())
        }
        root.arr("fates")?.objs()?.forEach { f ->
            val id = f.str("id") ?: return@forEach
            d.fates += FateEntity(id = id, title = f.str("title") ?: "奇遇", kind = f.str("kind") ?: "balloon", note = f.str("note").orEmpty(),
                minutes = f.int("minutes") ?: 1, rewardBells = f.int("rewardBells") ?: 60, rewardTickets = f.int("rewardTickets") ?: 0,
                dropFragmentId = f.str("dropFragmentId").orEmpty(), dropQty = f.int("dropQty") ?: 1, enabled = f.bool("enabled") ?: true, updatedAt = now,
                tags = f.arr("tags")?.strings().orEmpty(), season = f.str("season").orEmpty(), energy = f.arr("energy")?.strings().orEmpty(), needSkill = f.str("needSkill").orEmpty())
        }
        root.arr("bosses")?.objs()?.forEach { b ->
            val id = b.str("id") ?: return@forEach
            d.bosses += BossEntity(id = id, name = b.str("name") ?: "Boss", shape = b.str("shape") ?: "slime", colorHex = b.str("color") ?: "#8FD66B",
                desc = b.str("desc").orEmpty(), unit = b.str("unit") ?: BossUnit.MINUTES, hpMax = b.int("hpMax") ?: 30, hp = b.int("hp") ?: (b.int("hpMax") ?: 30),
                steps = b.arr("steps")?.objs()?.map { s -> BossStep(s.str("id") ?: TimeUtil.newId("bs"), s.str("text").orEmpty(), s.bool("done") ?: false) }.orEmpty(),
                rewardBells = b.int("rewardBells") ?: 300, rewardTickets = b.int("rewardTickets") ?: 1, rewardSeals = b.int("rewardSeals") ?: 0,
                dropFragmentId = b.str("dropFragmentId").orEmpty(), dropQty = b.int("dropQty") ?: 1, realReward = b.str("realReward").orEmpty(),
                status = b.str("status") ?: "active", defeatCount = b.int("defeatCount") ?: 0, defeatedAt = b.str("defeatedAt").orEmpty(), updatedAt = now,
                weak = b.str("weak").orEmpty(), phaseLine = b.str("phaseLine").orEmpty(), phase2 = b.bool("phase2") ?: false, elite = b.bool("elite") ?: false)
        }
        root.obj("fortuneWheel")?.let { fw ->
            fw.arr("wheels")?.objs()?.forEach { w ->
                val id = w.str("id") ?: return@forEach
                val name = w.str("name") ?: "轉盤"
                d.wheels += WheelEntity(id = id, name = name, items = w.arr("items")?.strings().orEmpty(),
                    filterFoods = w.bool("filterFoods") ?: (name.contains("吃") || name.contains("喝")), spins = w.int("spins") ?: 0, updatedAt = now)
            }
            fw.obj("omikuji")?.arr("slips")?.objs()?.forEach { s ->
                val id = s.str("id") ?: return@forEach
                d.slips += OmikujiSlipEntity(id = id, rank = s.str("rank") ?: "小吉", text = s.str("text").orEmpty(), advice = s.str("advice").orEmpty(),
                    colorHex = s.str("color") ?: "#FFF563", updatedAt = now)
            }
        }
        root.obj("titleParts")?.let { tp ->
            tp.arr("prefixes")?.objs()?.forEach { t -> t.str("id")?.let { d.titles += TitlePartEntity(id = it, kind = "prefix", text = t.str("text").orEmpty(), icon = t.str("icon") ?: "star", locked = t.bool("locked") ?: false, hint = t.str("hint").orEmpty(), updatedAt = now) } }
            tp.arr("suffixes")?.objs()?.forEach { t -> t.str("id")?.let { d.titles += TitlePartEntity(id = it, kind = "suffix", text = t.str("text").orEmpty(), icon = t.str("icon") ?: "star", locked = t.bool("locked") ?: false, hint = t.str("hint").orEmpty(), updatedAt = now) } }
            tp.arr("subJobs")?.objs()?.forEach { t -> t.str("id")?.let { d.titles += TitlePartEntity(id = it, kind = "subjob", text = t.str("name") ?: t.str("text").orEmpty(), icon = t.str("icon") ?: "star", locked = t.bool("locked") ?: false, hint = t.str("hint").orEmpty(), updatedAt = now) } }
        }
        root.arr("guildBounties")?.objs()?.forEach { g ->
            val id = g.str("id") ?: return@forEach
            if (!g.str("commissionId").isNullOrBlank()) return@forEach // 已經用「委託」那一筆代表
            val status = g.str("status")
            d.bounties += BountyEntity(id = id, title = g.str("title") ?: "委託", client = g.str("client").orEmpty(), kind = g.str("kind") ?: "commission",
                priceTwd = g.long("amountTWD") ?: 0L, stage = when (status) { "sealed", "delivered" -> BountyStage.DELIVERED; "accepted" -> BountyStage.ACCEPTED; else -> BountyStage.POSTED },
                due = g.str("deadline").orEmpty(), accountId = acc(g.str("accountId")).ifBlank { "acc_hotel" }, rewardBells = g.int("rewardBells") ?: 200,
                rewardTickets = g.int("rewardTickets") ?: 0, rewardSeals = g.int("rewardSeals") ?: 1, acceptedAt = g.str("acceptedAt").orEmpty(),
                sealedAt = g.str("sealedAt").orEmpty(), note = g.str("note").orEmpty(), updatedAt = now)
        }
        root.arr("commissions")?.objs()?.forEach { o ->
            val id = o.str("id") ?: return@forEach
            val stage = when (o.str("stage")) {
                "已交稿", "完成", "結案" -> BountyStage.DELIVERED
                "草稿", "線稿", "上色", "完稿" -> BountyStage.DRAWING
                else -> if (o.bool("depositPaid") == true) BountyStage.DEPOSIT else BountyStage.ACCEPTED
            }
            d.bounties += BountyEntity(id = id, title = o.str("title") ?: "委託", client = o.str("client").orEmpty(), kind = "commission",
                priceTwd = o.long("priceTWD") ?: 0L, depositTwd = o.long("depositTWD") ?: 0L, depositPaid = o.bool("depositPaid") ?: false,
                finalPaid = o.bool("finalPaid") ?: false, stage = stage, due = o.str("due").orEmpty(), accountId = "acc_hotel", note = o.str("note").orEmpty(),
                sealedAt = if (stage == BountyStage.DELIVERED) (o.str("updatedAt") ?: now) else "", updatedAt = now)
        }

        // ── 成長：通行證、集章、印章、稱號 ──
        root.obj("seasonPass")?.let { sp ->
            sp.arr("levels")?.objs()?.forEach { l ->
                val id = l.str("id") ?: return@forEach
                d.passLevels += PassLevelEntity(id = id, lv = l.int("lv") ?: 1, type = l.str("type") ?: RewardType.BELLS, amount = l.int("amount") ?: 0,
                    fragmentId = l.str("fragmentId").orEmpty(), text = l.str("text").orEmpty(), label = l.str("label").orEmpty(),
                    partKind = l.str("partKind")?.ifBlank { null } ?: "prefix", updatedAt = now)
            }
            sp.arr("festivals")?.objs()?.forEach { f ->
                val id = f.str("id") ?: return@forEach
                d.festivals += FestivalEntity(id = id, name = f.str("name") ?: "慶典", desc = f.str("desc").orEmpty(), colorHex = f.str("color") ?: "#56BA5A",
                    expBonus = f.int("expBonus") ?: 0, updatedAt = now)
            }
        }
        root.obj("loginStamp")?.let { ls ->
            ls.arr("milestones")?.objs()?.forEach { m ->
                val id = m.str("id") ?: return@forEach
                d.milestones += StampMilestoneEntity(id = id, atDays = m.int("at") ?: 7, rewardType = m.str("rewardType") ?: RewardType.BELLS,
                    amount = m.int("amount") ?: 0, text = m.str("text").orEmpty(), claimed = m.bool("claimed") ?: false, updatedAt = now)
            }
            ls.arr("days")?.strings()?.filter { it.length >= 10 }?.forEach { d.stamps += LoginStampEntity(it.take(10), now) }
        }
        root.arr("achievements")?.objs()?.forEachIndexed { n, a ->
            val id = a.str("id") ?: return@forEachIndexed
            val rule = a.obj("rule")
            d.achievements += AchievementEntity(id = id, title = a.str("title") ?: "印章", desc = a.str("desc").orEmpty(), icon = a.str("icon") ?: "stamp",
                colorHex = a.str("color") ?: "#C98F4E", stat = rule?.str("stat").orEmpty(), gte = rule?.int("gte") ?: 0,
                unlockedAt = a.str("unlockedAt").orEmpty(), seen = !a.str("unlockedAt").isNullOrBlank(), sortOrder = n, updatedAt = now)
        }
        val chest = root.obj("rules")
        chest?.arr("dailyChest")?.objs()?.forEach { c ->
            val id = c.str("id") ?: return@forEach
            d.chest += ChestRewardEntity(id = id, pool = "daily", weight = c.int("weight") ?: 10, type = c.str("type") ?: RewardType.BELLS,
                amount = c.int("amount") ?: 0, fragmentId = c.str("fragmentId").orEmpty(), text = c.str("text").orEmpty(), label = c.str("label").orEmpty(), updatedAt = now)
        }
        chest?.arr("weeklyChests")?.objs()?.forEach { c ->
            val id = c.str("id") ?: return@forEach
            d.chest += ChestRewardEntity(id = id, pool = "weekly", pct = c.int("pct") ?: 100, type = c.str("type") ?: RewardType.BELLS,
                amount = c.int("amount") ?: 0, fragmentId = c.str("fragmentId").orEmpty(), text = c.str("text").orEmpty(), label = c.str("label").orEmpty(), updatedAt = now)
        }

        // ── 信箱 ──
        root.obj("mailbox")?.let { mb ->
            mb.arr("npcs")?.objs()?.forEach { n ->
                val id = n.str("id") ?: return@forEach
                d.npcs += MailNpcEntity(id = id, name = n.str("name") ?: "居民", kind = n.str("kind") ?: "custom", tulpaId = n.str("tulpaId").orEmpty(),
                    colorHex = n.str("color") ?: "#B39CE6", icon = n.str("icon") ?: "star", affinity = n.int("affinity") ?: 0, autoLetters = n.bool("autoLetters") ?: true,
                    lastLetterDate = n.str("lastLetterDate").orEmpty(), lastChatDate = n.str("lastChatDate").orEmpty(), pool = n.arr("pool")?.strings().orEmpty(), updatedAt = now)
                n.arr("theater")?.objs()?.forEach { t -> t.str("id")?.let { tid -> d.theater += TheaterLineEntity(id = tid, npcId = id, need = t.int("need") ?: 0, text = t.str("text").orEmpty(), updatedAt = now) } }
            }
            mb.arr("letters")?.objs()?.forEach { l ->
                val id = l.str("id") ?: return@forEach
                d.letters += MailLetterEntity(id = id, npcId = l.str("npcId").orEmpty(), fromName = l.str("fromName").orEmpty(), kind = l.str("kind") ?: "letter",
                    subject = l.str("subject") ?: "來信", body = l.str("body").orEmpty(), at = l.str("at") ?: now, read = l.bool("read") ?: false, reply = l.str("reply").orEmpty(), updatedAt = now)
            }
        }
        val sent = links?.arr("mailSent")?.strings().orEmpty().toSet()
        root.arr("mailRules")?.objs()?.forEach { r ->
            val id = r.str("id") ?: return@forEach
            d.mailRules += MailRuleEntity(id = id, npcId = r.str("npcId").orEmpty(), stat = r.str("stat").orEmpty(), gte = r.int("gte") ?: 1,
                subject = r.str("subject") ?: "來信", body = r.str("body").orEmpty(), kind = r.str("kind") ?: "letter", sentAt = if (id in sent) now else "", updatedAt = now)
        }

        // ── 顯化 ──
        root.arr("tulpas")?.objs()?.forEach { o ->
            val id = o.str("id") ?: return@forEach
            d.tulpas += TulpaEntity(id = id, imageUri = o.str("image")?.takeIf { it.startsWith("data:image") }.orEmpty(), name = o.str("name") ?: "夥伴", appearance = o.str("appearance").orEmpty(), personality = o.str("personality").orEmpty(),
                voice = o.str("voice").orEmpty(), likes = o.str("likes").orEmpty(), colorHex = o.str("color") ?: "#81F1F7", intimacy = o.int("intimacy") ?: 0,
                birthDate = o.str("birthDate").orEmpty(), note = o.str("note").orEmpty(), updatedAt = now)
        }
        root.obj("wonderland")?.let { w ->
            w.arr("scenes")?.objs()?.forEach { s -> s.str("id")?.let { d.wonderland += WonderlandCardEntity(id = it, title = s.str("title") ?: "場景", description = s.str("desc").orEmpty(), colorHex = s.str("color") ?: "#9DFFB0", updatedAt = now, mood = s.str("mood").orEmpty()) } }
            w.arr("dialogues")?.objs()?.forEach { g -> g.str("id")?.let { d.duo += DuoJournalEntity(id = it, tulpaId = g.str("tulpaId").orEmpty(), author = if (g.str("speaker") == "me") "me" else "tulpa", text = g.str("text").orEmpty(), at = g.str("at") ?: now, updatedAt = now) } }
        }
        root.arr("shiftingScripts")?.objs()?.forEach { s ->
            val id = s.str("id") ?: return@forEach
            d.scripts += ShiftScriptEntity(id = id, kind = "DR", title = s.str("title") ?: "劇本", body = s.str("details").orEmpty(), updatedAt = now,
                folder = s.str("folder").orEmpty(), world = s.str("world").orEmpty(), identity = s.str("identity").orEmpty())
        }
        root.arr("shiftingAnchors")?.objs()?.forEach { a -> a.str("id")?.let { d.anchors += ShiftAnchorEntity(it, a.str("title") ?: "錨點", a.str("detail").orEmpty(), now) } }
        root.arr("shiftingMethods")?.objs()?.forEach { m -> m.str("id")?.let { d.methods += ShiftMethodEntity(id = it, name = m.str("name") ?: "方法", steps = m.arr("steps")?.strings().orEmpty(), defaultMinutes = m.int("minutes") ?: 20, updatedAt = now) } }
        root.arr("shiftingLogs")?.objs()?.forEach { l ->
            val id = l.str("id") ?: return@forEach
            d.shiftLogs += ShiftLogEntity(id = id, methodId = l.str("methodId").orEmpty(), scriptId = l.str("scriptId").orEmpty(), minutes = l.int("minutes") ?: 20,
                signs = l.arr("symptoms")?.strings().orEmpty(), depth = ((l.int("closeness") ?: 0) / 10).coerceIn(0, 10), note = l.str("note").orEmpty(), at = l.str("at") ?: now, updatedAt = now)
        }
        root.arr("telekinesisLogs")?.objs()?.forEach { l ->
            val id = l.str("id") ?: return@forEach
            d.tkLogs += TkLogEntity(id = id, tool = l.str("tool") ?: "紙風車", minutes = ((l.int("durationSec") ?: 600) / 60).coerceAtLeast(1),
                result = if ((l.str("note") ?: "").contains("轉")) "moved" else "subtle", note = l.str("note").orEmpty(), at = l.str("at") ?: now, updatedAt = now,
                direction = l.str("direction").orEmpty(), feeling = l.str("feeling").orEmpty())
        }
        root.arr("rituals")?.objs()?.forEach { r -> r.str("id")?.let { d.rituals += RitualTemplateEntity(it, r.str("name") ?: "儀式", r.str("moon") ?: "任何月相", now) } }
        root.arr("realityDomains")?.objs()?.forEachIndexed { i, o ->
            o.str("id")?.let { d.domains += RealityDomainEntity(id = it, name = o.str("name") ?: "領域", icon = o.str("icon") ?: "sparkle", colorHex = o.str("color") ?: "#0CC6B8", sortOrder = i, updatedAt = now) }
        }
        root.arr("realityOverrides")?.objs()?.forEachIndexed { i, o ->
            val id = o.str("id") ?: return@forEachIndexed
            val cur = o.dbl("currentValue") ?: 0.0
            d.overrides += RealityOverrideEntity(id = id, anchorDate = o.str("anchorDate").orEmpty(), domainId = o.str("domainId") ?: "d_look", label = o.str("label") ?: "參數", unit = o.str("unit") ?: "%",
                min = o.dbl("min") ?: 0.0, max = o.dbl("max") ?: 100.0, step = o.dbl("step") ?: 1.0, baseline = o.dbl("baseline") ?: cur, current = cur,
                target = o.dbl("targetValue") ?: 100.0, story3d = o.str("oldStory3D").orEmpty(), story4d = o.str("assumed4D").orEmpty(),
                affirmation = o.str("affirmation").orEmpty(), showSide = o.str("view") ?: "4D", sortOrder = 100 + i, updatedAt = now)
        }
        root.arr("manifestLogs")?.objs()?.forEach { l ->
            val id = l.str("id") ?: return@forEach
            d.manifestLogs += ManifestLogEntity(id = id, overrideId = l.str("overrideId").orEmpty(), label = l.str("label").orEmpty(), fromValue = "",
                toValue = (l.dbl("value")?.let { v -> if (v % 1.0 == 0.0) v.toLong().toString() else v.toString() } ?: "") + l.str("unit").orEmpty(),
                note = l.str("statement").orEmpty(), at = l.str("at") ?: now, updatedAt = now)
        }
        root.arr("crystals")?.objs()?.forEach { o ->
            val id = o.str("id") ?: return@forEach
            d.crystals += CrystalEntity(id = id, name = o.str("name") ?: "水晶", meaning = o.str("meaning").orEmpty(), colorHex = o.str("color") ?: "#EAF4F8",
                size = o.str("size").orEmpty(), note = o.str("note").orEmpty(), acquiredAt = o.str("acquiredAt").orEmpty(), updatedAt = now, linkedDomainId = o.str("linkedDomainId").orEmpty())
        }
        root.arr("ocIdeas")?.objs()?.forEach { o ->
            val id = o.str("id") ?: return@forEach
            val extra = listOfNotNull(o.str("species"), o.str("hair"), o.str("contrast"), o.str("accessory"), o.str("note")).filter { it.isNotBlank() }
            d.ocIdeas += OcIdeaEntity(id = id, title = o.str("title") ?: "OC 靈感", source = "manual", note = extra.joinToString("／"), fav = o.bool("fav") ?: false, at = o.str("at") ?: now, updatedAt = now)
        }
        root.obj("ocTraitPools")?.let { pools ->
            val names = mapOf("hair" to "髮型", "species" to "物種", "contrast" to "反差", "accessory" to "配件", "palette" to "配色", "scene" to "場景")
            var n = 0
            pools.forEach { (k, v) -> (v as? JsonArray)?.let { d.traitPools += OcTraitPoolEntity(k, names[k] ?: k, it.strings(), n++, now) } }
        }
        val tarotIds = mutableMapOf<Int, String>()
        root.arr("tarot")?.objs()?.forEach { c ->
            val n = c.int("n") ?: return@forEach
            val id = "tc_%02d".format(n)
            tarotIds[n] = id
            d.tarot += TarotCardEntity(id = id, number = n, name = c.str("zh") ?: "牌", nameEn = c.str("en").orEmpty(),
                keywords = (c.str("up") ?: "").split('、', '，', ',').map { it.trim() }.filter { it.isNotEmpty() }.take(3),
                upright = c.str("up").orEmpty(), reversed = c.str("rv").orEmpty(), updatedAt = now, tag = c.str("tag").orEmpty(), art = c.str("art").orEmpty(), minor = c.bool("minor") ?: false)
        }

        // ── 生活 ──
        root.arr("pets")?.objs()?.forEach { o ->
            val id = o.str("id") ?: return@forEach
            val kind = o.str("kind").orEmpty()
            d.pets += PetEntity(id = id, name = o.str("name") ?: "毛孩", species = when { kind.contains("貓") -> "cat"; kind.contains("狗") -> "dog"; kind.contains("兔") -> "rabbit"; else -> "other" },
                isGroup = (o.str("name") ?: "").endsWith("們"), note = o.str("note").orEmpty(), colorHex = o.str("color") ?: "#C48D3F", updatedAt = now,
                careActs = o.arr("acts")?.strings() ?: listOf("feed", "water", "clean", "play"), icon = o.str("icon") ?: "paw")
        }
        val catKind = mutableMapOf<String, String>()
        root.arr("calendarCategories")?.objs()?.forEachIndexed { i, c ->
            val id = c.str("id") ?: return@forEachIndexed
            val name = c.str("name") ?: "分類"
            catKind[id] = when { name.contains("毛孩") -> "pet"; name.contains("接案") || name.contains("委託") -> "commission"; name.contains("社交") -> "social"; name.contains("月") -> "moon"; name.contains("照顧") || name.contains("身心") -> "care"; else -> "custom" }
            d.calCategories += CalCategoryEntity(id, name, c.str("color") ?: "#0CC6B8", i, now)
        }
        val catColor = d.calCategories.associate { it.id to it.colorHex }
        fun repeatDays(o: JsonObject): Int = when (o.str("repeat")) { "daily" -> 1; "weekly" -> 7; "monthly" -> 30; "yearly" -> 365; "custom" -> o.int("repeatN") ?: 0; else -> 0 }
        root.arr("calendarEvents")?.objs()?.forEach { o ->
            val id = o.str("id") ?: return@forEach
            val cat = o.str("categoryId").orEmpty()
            d.events += CalendarEventEntity(id = id, title = o.str("title") ?: "事件", kind = catKind[cat] ?: "custom", date = o.str("date") ?: TimeUtil.todayKey(),
                time = if (o.bool("allDay") == true) "" else o.str("start").orEmpty(), repeatDays = repeatDays(o), note = o.str("note").orEmpty(),
                colorHex = catColor[cat] ?: "#0CC6B8", updatedAt = now, categoryId = cat, endTime = o.str("end").orEmpty(), allDay = o.bool("allDay") ?: false)
        }
        root.arr("calTemplates")?.objs()?.forEachIndexed { i, t ->
            val p = t.obj("preset") ?: return@forEachIndexed
            d.calTemplates += CalTemplateEntity(id = t.str("id") ?: "ct_%02d".format(i), name = t.str("name") ?: "範本", icon = t.str("icon") ?: "calendar",
                title = p.str("title").orEmpty(), categoryId = p.str("categoryId").orEmpty(), allDay = p.bool("allDay") ?: false, startTime = p.str("start").orEmpty(),
                endTime = p.str("end").orEmpty(), repeatDays = repeatDays(p), sortOrder = i, updatedAt = now)
        }
        root.obj("ledgerCategories")?.let { lc ->
            lc.arr("expense")?.strings()?.forEachIndexed { i, s -> d.ledgerCategories += LedgerCategoryEntity("lc_e_%02d".format(i), "expense", s, i, now) }
            lc.arr("income")?.strings()?.forEachIndexed { i, s -> d.ledgerCategories += LedgerCategoryEntity("lc_i_%02d".format(i), "income", s, i, now) }
        }
        root.arr("selfCareTiers")?.objs()?.forEach { t ->
            val lv = t.int("level") ?: 1
            t.arr("steps")?.objs()?.forEachIndexed { i, s -> s.str("id")?.let { d.selfCare += SelfCareItemEntity(id = it, level = lv, text = s.str("text").orEmpty(), sortOrder = i, updatedAt = now) } }
        }
        val profile = root.obj("profile")
        profile?.arr("genderImages")?.objs()?.forEachIndexed { i, g -> g.str("id")?.let { d.genderImages += GenderImageEntity(it, g.str("name") ?: "形象", g.str("color") ?: "#FDC0C7", i, now) } }
        root.obj("timers")?.arr("life")?.objs()?.forEachIndexed { i, t ->
            val id = t.str("id") ?: return@forEachIndexed
            d.lifeTimers += TimerPresetEntity(id = id, name = t.str("name") ?: "計時", kind = "life", workMin = t.int("minutes") ?: 10, breakMin = 0, rounds = 1,
                icon = "timer", colorHex = t.str("color") ?: "#0CC6B8", sortOrder = 50 + i, updatedAt = now)
        }
        root.arr("affirmationFolders")?.objs()?.forEachIndexed { i, f ->
            val fid = f.str("id") ?: return@forEachIndexed
            d.affFolders += AffirmationFolderEntity(id = fid, name = f.str("name") ?: "肯定語", icon = f.str("icon") ?: "sparkle", colorHex = f.str("color") ?: "#FDC0C7", pushEnabled = true, sortOrder = 10 + i, updatedAt = now)
            f.arr("items")?.objs()?.forEach { a -> a.str("id")?.let { d.affirmations += AffirmationEntity(id = it, folderId = fid, text = a.str("text").orEmpty(), fav = a.bool("fav") ?: false, updatedAt = now) } }
        }

        // ── 個人進度 ──
        root.arr("accounts")?.objs()?.forEachIndexed { i, o ->
            val id = acc(o.str("id")).ifBlank { return@forEachIndexed }
            val kind = when (id) { "acc_survival" -> "survival"; "acc_hotel" -> "hotel"; "acc_fun" -> "fun"; else -> "custom" }
            d.accounts += AccountEntity(id = id, name = o.str("name") ?: "帳戶", kind = kind, ratio = o.int("percent") ?: 0, colorHex = o.str("color") ?: "#56BA5A",
                openingBalance = 0, goalTwd = 0, protectedFloor = o.bool("locked") ?: (kind == "survival"), sortOrder = i, updatedAt = now)
        }
        root.arr("transactions")?.objs()?.forEach { o ->
            val id = o.str("id") ?: return@forEach
            d.transactions += TransactionEntity(id = id, type = o.str("type") ?: TxType.EXPENSE, amount = o.long("amount") ?: 0L, category = o.str("category").orEmpty(),
                accountId = acc(o.str("accountId")), toAccountId = acc(o.str("toAccountId")), mood = o.str("mood") ?: "平穩", platform = o.str("platform").orEmpty(),
                note = o.str("note").orEmpty(), tags = o.arr("tags")?.strings().orEmpty(), at = o.str("at") ?: now, updatedAt = now)
        }
        root.arr("redemptions")?.objs()?.forEach { o ->
            val id = o.str("id") ?: return@forEach
            d.redemptions += RedemptionEntity(id = id, itemId = o.str("itemId").orEmpty(), title = o.str("title") ?: "兌換券", source = o.str("source") ?: "shop",
                costBells = o.int("costBells") ?: 0, realMoneyTwd = o.int("realMoneyCostTWD") ?: 0, redeemedAt = o.str("redeemedAt") ?: now, usedAt = o.str("usedAt").orEmpty(), updatedAt = now)
        }
        root.arr("coolingVault")?.objs()?.forEach { o ->
            val id = o.str("id") ?: return@forEach
            d.vault += CoolingVaultEntity(id = id, itemId = o.str("itemId").orEmpty(), title = o.str("title") ?: "願望", costBells = o.int("costBells") ?: 0,
                realMoneyTwd = o.int("realMoneyCostTWD") ?: 0, lockedAt = o.str("lockedAt").orEmpty(), unlockAt = o.str("unlockAt").orEmpty(),
                status = o.str("status") ?: VaultStatus.COOLING, reason = if ((o.str("reason") ?: "").contains("預算")) "budget" else "item", resolvedAt = o.str("resolvedAt").orEmpty(), updatedAt = now)
        }
        root.arr("gachaHistory")?.objs()?.forEach { o ->
            val id = o.str("id") ?: return@forEach
            d.pulls += GachaPullEntity(id = id, machineId = MACHINE[o.str("machineId")] ?: o.str("machineId").orEmpty(), prizeId = o.str("itemId").orEmpty(),
                title = o.str("title").orEmpty(), rarity = o.str("rarity") ?: "N", at = o.str("at") ?: now, updatedAt = now)
        }
        root.arr("tarotHistory")?.objs()?.forEach { h ->
            val hid = h.str("id") ?: return@forEach
            h.arr("cards")?.objs()?.forEachIndexed { i, c ->
                val n = c.int("n") ?: return@forEachIndexed
                d.readings += TarotReadingEntity(id = if (i == 0) hid else "${hid}_$i", deckId = "", cardId = tarotIds[n] ?: "tc_%02d".format(n), reversed = c.bool("rev") ?: false,
                    question = if (h.str("spread") == "three") "三張牌：${listOf("過去", "現在", "未來").getOrElse(i) { "" }}" else "", note = h.str("note").orEmpty(), at = h.str("at") ?: now, updatedAt = now)
            }
        }
        root.arr("moodLogs")?.objs()?.forEach { o ->
            val date = o.str("date") ?: o.str("at")?.take(10) ?: return@forEach
            val sticker = when (o.str("weather")) { "rain" -> "rainy"; "cloud" -> "cloudy"; "storm" -> "storm"; "moon" -> "moon"; "rainbow" -> "rainbow"; else -> "sunny" }
            d.stickers += MoodStickerEntity(date, sticker, o.str("note").orEmpty(), now)
            val state = o.str("state")
            if (!state.isNullOrBlank()) {
                val level = when (state) { "鬱期" -> 1; "平穩" -> 2; "輕躁" -> 3; "高張力" -> 4; else -> 2 }
                d.journals += JournalEntity(id = o.str("id") ?: TimeUtil.newId("jn"), at = o.str("at") ?: now, mood = state, moodLevel = level, genderFlow = "neutral", text = o.str("note").orEmpty(), bodyKindness = "", updatedAt = now)
            }
        }
        root.arr("privateDiary")?.objs()?.forEach { o ->
            val id = o.str("id") ?: return@forEach
            val title = o.str("title").orEmpty()
            val body = o.str("body").orEmpty()
            d.journals += JournalEntity(id = id, at = o.str("at") ?: now, mood = o.str("mood") ?: "平穩", moodLevel = 2, genderFlow = "neutral", text = if (title.isBlank()) body else "$title\n$body", bodyKindness = "", updatedAt = now)
        }
        root.arr("chronicles")?.objs()?.forEach { c ->
            val id = c.str("id") ?: return@forEach
            d.chronicles += ChronicleEntity(id = id, kind = c.str("kind") ?: "week", periodKey = c.str("periodKey").orEmpty(), title = c.str("title").orEmpty(),
                best = c.str("best").orEmpty(), highlights = c.arr("highlights")?.strings().orEmpty(), poem = c.str("poem").orEmpty(), at = c.str("at") ?: now, updatedAt = now)
        }

        // ── 玩家與規則 ──
        val cur = root.obj("currencies")
        val settings = root.obj("settings")
        val pass = root.obj("seasonPass")
        val stats = root.obj("stats")
        val tier = root.obj("tierState")
        d.player = { p ->
            val merged = p.stats.toMutableMap()
            stats?.forEach { (k, v) -> (v as? JsonPrimitive)?.intOrNull?.let { if (it > (merged[k] ?: 0)) merged[k] = it } }
            p.copy(
                nickname = profile?.str("nickname")?.ifBlank { null } ?: p.nickname, avatar = profile?.str("avatar")?.takeIf { it.startsWith("data:image") } ?: p.avatar,
                bells = profile?.int("bells") ?: p.bells, tickets = profile?.int("tickets") ?: p.tickets,
                starSeals = cur?.obj("starSeals")?.int("count") ?: p.starSeals, passExp = pass?.int("exp") ?: p.passExp,
                socialBattery = profile?.int("socialBattery") ?: p.socialBattery, savingsGoalTwd = profile?.long("savingsGoalTWD") ?: p.savingsGoalTwd,
                genderSpectrum = profile?.int("genderSpectrum") ?: p.genderSpectrum, genderImageId = profile?.str("genderImage") ?: p.genderImageId,
                mainQuestId = profile?.str("mainQuestId") ?: p.mainQuestId, carryCrystalId = links?.str("carry") ?: p.carryCrystalId,
                targetBossId = tier?.str("targetBossId") ?: p.targetBossId, stats = merged,
            )
        }
        d.rules = { r ->
            r.copy(
                bellsName = cur?.obj("bells")?.str("name") ?: r.bellsName, sealsName = cur?.obj("starSeals")?.str("name") ?: r.sealsName,
                weeklyBudgetTwd = settings?.int("rewardBudgetWeekTWD") ?: r.weeklyBudgetTwd, weeklySpendLimitTwd = settings?.int("weeklySpendLimitTWD") ?: r.weeklySpendLimitTwd,
                defaultCoolingHours = settings?.int("defaultCoolingHours") ?: r.defaultCoolingHours, autoCoolRatio = settings?.dbl("coolingWarnRatio") ?: r.autoCoolRatio,
            )
        }
        return d
    }

    private fun reward(r: JsonObject): RewardSpec? {
        val type = r.str("type") ?: return null
        return RewardSpec(type = type, amount = r.int("amount") ?: 0, fragmentId = r.str("fragmentId").orEmpty(), text = r.str("text").orEmpty(),
            label = r.str("label").orEmpty(), partKind = r.str("partKind")?.ifBlank { null } ?: "prefix", itemId = r.str("itemId").orEmpty())
    }

    // ── JSON 小工具 ──
    private fun JsonObject.obj(k: String): JsonObject? = this[k] as? JsonObject
    private fun JsonObject.arr(k: String): JsonArray? = this[k] as? JsonArray
    private fun JsonObject.prim(k: String): JsonPrimitive? = this[k] as? JsonPrimitive
    private fun JsonObject.str(k: String): String? = prim(k)?.let { if (it.isString) it.content else it.content.takeIf { c -> c != "null" } }
    private fun JsonObject.int(k: String): Int? = prim(k)?.let { it.intOrNull ?: it.doubleOrNull?.toInt() ?: it.content.toIntOrNull() }
    private fun JsonObject.long(k: String): Long? = prim(k)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() ?: it.content.toLongOrNull() }
    private fun JsonObject.dbl(k: String): Double? = prim(k)?.let { it.doubleOrNull ?: it.content.toDoubleOrNull() }
    private fun JsonObject.bool(k: String): Boolean? = prim(k)?.booleanOrNull
    private fun JsonArray.objs(): List<JsonObject> = mapNotNull { it as? JsonObject }
    private fun JsonArray.strings(): List<String> = mapNotNull { (it as? JsonPrimitive)?.content }
}
