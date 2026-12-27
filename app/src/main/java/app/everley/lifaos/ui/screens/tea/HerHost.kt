// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/HerHost.kt
package app.everley.lifaos.ui.screens.tea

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
import app.everley.lifaos.LifaApp
import app.everley.lifaos.data.content.LifeBook
import app.everley.lifaos.data.repository.HerRec
import app.everley.lifaos.data.content.HerMind
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.worker.HerAlarm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDateTime
import kotlin.random.Random

/** 私訊開著嗎（開著就不用跳通知） */
object ChatOpen { @Volatile var on = false }

/** App 開著的時候，每半分鐘讓她的時間往前走一點；有電話就整個畫面響起來。放在最外層，不管你在哪一頁都接得到。 */
@Composable
fun HerHost(vm: LifaViewModel, open: (String) -> Unit) {
    val c = LocalContext.current.applicationContext
    LaunchedEffect(Unit) { while (true) { delay(4000); HerAlarm.run(c); delay(26_000) } }
    val calls = vm.recs(HerRec.CALL)
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val now = rememberNow(calls.any { it.state == "ring" }, 2000)
    val ring = calls.firstOrNull { it.state == "ring" && now - (TimeUtil.parse(it.at)?.toEpochMilli() ?: 0L) < 58_000 }
    if (ring != null && !HerAlarm.quiet(prefs.dndStartMin, prefs.dndEndMin)) RingStage(vm, ring, onYes = { vm.exec { save(ring.copy(state = "talk", at = TimeUtil.nowIso())) }; open("tea/talk/${ring.id}") }) { vm.exec { herMissed(ring.id) } }
}

/**
 * 她怎麼回訊息：先已讀、停一下、開始打字（有時候打到一半停住再重打）、分幾段傳。
 * 忙的時候就等她有手了再回。放在 ViewModel 的範圍裡跑，你離開這一頁她還是會打完。
 */
object HerTyping {
    private val _typing = MutableStateFlow(false)
    val typing: StateFlow<Boolean> = _typing
    private val gate = Mutex()
    private var latest = ""

    fun answer(vm: LifaViewModel, scope: CoroutineScope, c: android.content.Context, m: SocialMessageEntity) {
        latest = m.id
        scope.launch {
            val rnd = Random(System.nanoTime())
            // 你一口氣傳好幾句，她等你說完再回最後那幾句
            delay(1300L + rnd.nextInt(900)); if (latest != m.id) return@launch
            gate.withLock {
                val repo = vm.repo
                val now = HerClock.at(LocalDateTime.now(), repo.db.recordDao().getKind(HerRec.DATE))
                val a = repo.herAnswer(m)
                val urgent = a.kind == "crisis" || a.kind in setOf("sad", "anxious", "selfblame", "sick", "vet", "alcohol", "conflict", "insomnia")
                if (now.busy == 2 && !urgent || now.asleep && !urgent) { later(repo, a, now, rnd); HerAlarm.schedule(c); return@withLock }
                if (now.busy == 1 && !urgent && rnd.nextInt(100) < 30) { delay(1500); say(vm, LifeBook.pack.talk["busy"].orEmpty().random(rnd), "life"); delay(9000L + rnd.nextInt(16_000)) }
                repo.herSet("readAt" to TimeUtil.nowIso())
                if (a.react.isNotBlank()) { delay(500L + rnd.nextInt(900)); repo.db.socialMessageDao().getById(m.id)?.let { repo.save(it.copy(reaction = a.react)) }; SoundFx.play(Cue.LIKE, gain = 0.6f) }
                a.lines.forEachIndexed { i, t ->
                    delay(if (i == 0) 500L + rnd.nextInt(1400) else 350L + rnd.nextInt(700))
                    _typing.value = true
                    val ms = HerMind.typing(t, rnd)
                    if (ms > 2600 && rnd.nextInt(100) < 26) { delay(ms / 2); _typing.value = false; delay(700L + rnd.nextInt(1100)); _typing.value = true; delay(ms / 2) } else delay(ms)
                    _typing.value = false
                    say(vm, t, if (a.kind == "crisis") "care" else "life")
                }
                a.cards.forEach { k -> delay(500); repo.db.socialMessageDao().upsert(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, "", postId = k, source = "life", seen = ChatOpen.on, at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.POP) }
                a.next?.let { n -> val q = app.everley.lifaos.data.content.TeaMore.cond(n.q).second; delay(700L + rnd.nextInt(900)); _typing.value = true; delay(HerMind.typing(q, rnd)); _typing.value = false; say(vm, q, "chain:${n.id}") }
                a.invite?.let { i -> val r = repo.askHer(i, null); repo.db.socialMessageDao().upsert(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, "", postId = "date:${r.id}", source = "life", at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso())); HerAlarm.schedule(c) }
                repo.teaCompany(1)
            }
        }
    }

    private suspend fun say(vm: LifaViewModel, t: String, source: String) {
        vm.repo.save(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, t, source = source, seen = ChatOpen.on, at = TimeUtil.nowIso()))
        SoundFx.play(Cue.MSG_IN); app.everley.lifaos.audio.Voices.say("霖蘅", t, from = 190)
        if (!ChatOpen.on) LifaMessenger.banner(t, "霖蘅", "chat")
    }

    /** 她在忙或睡著了：把話排在她有空的時候 */
    private suspend fun later(repo: LifaRepository, a: HerMind.Answer, now: HerNow, rnd: Random) {
        val dao = repo.db.socialMessageDao()
        val base = now.until.plusMinutes(2L + rnd.nextInt(6)).plusSeconds(rnd.nextLong(50))
        fun iso(t: LocalDateTime) = t.atZone(TimeUtil.zone).toOffsetDateTime().toString()
        // 已經排好的那一句留著，只換成回你最新說的
        dao.getAll().filter { it.source == "late" && (TimeUtil.parse(it.at)?.toEpochMilli() ?: 0L) > System.currentTimeMillis() }.forEach { dao.delete(it) }
        val head = if (now.asleep) "早。我睡著了，剛剛才看到。" else LifeBook.pack.talk["sorry_late"].orEmpty().random(rnd)
        (listOf(head) + a.lines).forEachIndexed { i, t -> dao.upsert(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, t, source = "late", seen = false, at = iso(base.plusSeconds(i * 6L)), updatedAt = TimeUtil.nowIso())) }
        a.cards.forEachIndexed { i, k -> dao.upsert(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, "", postId = k, source = "late", seen = false, at = iso(base.plusSeconds((a.lines.size + 1 + i) * 6L)), updatedAt = TimeUtil.nowIso())) }
        a.next?.let { n -> dao.upsert(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, app.everley.lifaos.data.content.TeaMore.cond(n.q).second, source = "chain:${n.id}", seen = false, at = iso(base.plusSeconds(a.lines.size * 6L + 14)), updatedAt = TimeUtil.nowIso())) }
    }
}
