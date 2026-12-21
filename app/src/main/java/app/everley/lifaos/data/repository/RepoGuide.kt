package app.everley.lifaos.data.repository

import androidx.room.withTransaction

/**
 * 島嶼導覽（與網頁版相同的 5 步）：由島上的「導覽員」帶著走一圈。
 * 每一步看的是「導覽開始後」有沒有多做一次，所以老玩家重新開始也會從頭算。
 * 進度存在 player.stats（g_ 開頭）與 guideStep／guideDone。
 */
data class GuideStep(val id: String, val title: String, val hint: String, val icon: String, val stat: String, val route: String, val npcLine: String)

object IslandGuide {
    val steps = listOf(
        GuideStep("stamp", "蓋下今天的第一個章", "到任務公會挑一個 1 分鐘的微任務，做完按完成。", "flag", "questsDone", "guild",
            "歡迎來到島上！先從最小的事開始吧——挑一件一分鐘就能做完的小任務，蓋下今天的第一個章。"),
        GuideStep("chest", "打開每日寶箱", "蓋過章之後，寶箱就會打開。三選一，每一個都是好東西。", "chest", "chestsOpened", "home",
            "看，寶箱亮起來了。三個選一個，不管選哪個都不會錯。"),
        GuideStep("gacha", "轉一次免費扭蛋", "宇宙暗示機每天有免費次數，轉出來的是小提示與靈感。", "gacha", "gachaPulls", "gacha",
            "市集那邊有一台宇宙暗示機，每天都有免費的次數。去轉轉看今天宇宙想說什麼。"),
        GuideStep("override", "做一次現實覆寫", "挑一個面板，按「立即覆寫」，把想要的樣子確認一次。", "wand", "overrides", "override",
            "接下來是島上最特別的地方。挑一個你想要的樣子，按下「立即覆寫」，確認它已經是真的。"),
        GuideStep("pass", "看看季節通行證", "你做的每件事都會累積賽季 EXP。這裡可以看到等級和獎勵。", "crown", "passSeen", "pass",
            "最後，去看看這一季的通行證。你做的每一件小事，都在這裡慢慢累積。"),
    )
    const val NPC = "導覽員 小汐"
}

/** 開始（或重新開始）導覽：記下各項統計的起點。 */
suspend fun LifaRepository.guideStart() = db.withTransaction {
    val p = loadPlayer()
    val st = StatReader(this, p)
    val base = IslandGuide.steps.associate { "g_" + it.stat to st.get(it.stat) }
    storePlayer(p.copy(guideStep = 0, guideDone = false, stats = p.stats + base + mapOf("g_init" to 1, "g_active" to 1)))
}

suspend fun LifaRepository.guideSkip() = db.withTransaction {
    val p = loadPlayer()
    storePlayer(p.copy(stats = p.stats + mapOf("g_init" to 1, "g_active" to 0)))
}

/** 老玩家第一次升到有導覽的版本：自動開始一次。 */
suspend fun LifaRepository.guideEnsureInit() {
    if (loadPlayer().stats["g_init"] == null) guideStart()
}

suspend fun LifaRepository.guideMarkPassSeen() {
    val p = loadPlayer()
    if ((p.stats["g_active"] ?: 0) == 1 && (p.stats["passSeen"] ?: 0) <= (p.stats["g_passSeen"] ?: 0)) storePlayer(p.bump("passSeen"))
}

/** 檢查導覽進度；有前進就回傳（新的步數, 完成時的獎勵）。 */
suspend fun LifaRepository.guideCheck(): Pair<Int, Gain?>? = db.withTransaction {
    var p = loadPlayer()
    if ((p.stats["g_active"] ?: 0) != 1 || p.guideDone) return@withTransaction null
    val st = StatReader(this, p)
    var step = p.guideStep
    while (step < IslandGuide.steps.size) {
        val s = IslandGuide.steps[step]
        if (st.get(s.stat) > (p.stats["g_" + s.stat] ?: 0)) step++ else break
    }
    if (step == p.guideStep) return@withTransaction null
    if (step >= IslandGuide.steps.size) {
        val g = Gain()
        val r = loadRules()
        p = award(p, r, 0, 3, g, raw = true)
        p = addSeals(p, r, 1, g, raw = true)
        unlockTitle("初來乍到的", "prefix", g)
        storePlayer(p.copy(guideStep = step, guideDone = true, stats = p.stats + ("g_active" to 0)))
        step to g
    } else {
        storePlayer(p.copy(guideStep = step))
        step to null
    }
}
