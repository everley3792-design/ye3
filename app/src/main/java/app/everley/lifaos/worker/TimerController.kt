// File: app/src/main/java/app/everley/lifaos/worker/TimerController.kt
package app.everley.lifaos.worker

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import app.everley.lifaos.LifaApp
import app.everley.lifaos.data.local.LifaJson
import app.everley.lifaos.data.repository.FocusResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/**
 * 正在跑的計時器（同一時間只跑一個：起步鐘、番茄鐘、生活計時卡或睡眠遠征）。
 * 存在 SharedPreferences，App 被系統關掉、手機重開機都能接回來。
 */
@Serializable
data class TimerSnapshot(
    val kind: String = "",
    val label: String = "",
    /** 這一段（專注或休息）的總長度 */
    val totalMs: Long = 0,
    val endAtMs: Long = 0,
    /** 暫停時剩下的毫秒；-1 代表正在跑 */
    val pausedLeftMs: Long = -1,
    val startedAtMs: Long = 0,
    val questId: String = "",
    val runId: String = "",
    /** 番茄鐘：work｜break */
    val phase: String = PHASE_WORK,
    val round: Int = 1,
    val rounds: Int = 1,
    val workMin: Int = 0,
    val breakMin: Int = 0,
) {
    val active: Boolean get() = kind.isNotEmpty()
    val running: Boolean get() = active && pausedLeftMs < 0
    fun leftMs(now: Long = System.currentTimeMillis()): Long = when {
        !active -> 0
        pausedLeftMs >= 0 -> pausedLeftMs
        else -> (endAtMs - now).coerceAtLeast(0)
    }
    fun progress(now: Long = System.currentTimeMillis()): Float =
        if (totalMs <= 0) 0f else (1f - leftMs(now).toFloat() / totalMs).coerceIn(0f, 1f)

    fun title(): String = when (kind) {
        KIND_STARTER -> "5 分鐘起步鐘"
        KIND_POMODORO -> if (phase == PHASE_WORK) "番茄鐘 · 第 $round/$rounds 輪專注" else "番茄鐘 · 休息一下"
        KIND_EXPEDITION -> "睡眠遠征 · $label"
        else -> label.ifBlank { "計時器" }
    }
    fun subtitle(): String = when (kind) {
        KIND_STARTER -> if (label.isNotBlank()) label else "只要開始就已經贏了，時間到想停就停"
        KIND_POMODORO -> if (phase == PHASE_WORK) (if (label.isNotBlank()) label else "專注一下下") else "喝口水、看看遠方"
        KIND_EXPEDITION -> "夥伴在外面旅行，你可以安心睡"
        else -> "時間到會提醒你"
    }
    fun route(): String = if (kind == KIND_EXPEDITION) "expedition" else "timers"

    companion object {
        const val KIND_STARTER = "starter"
        const val KIND_POMODORO = "pomodoro"
        const val KIND_LIFE = "life"
        const val KIND_EXPEDITION = "expedition"
        const val PHASE_WORK = "work"
        const val PHASE_BREAK = "break"
        fun mmss(ms: Long): String {
            val s = (ms + 999) / 1000
            val h = s / 3600
            return if (h > 0) "%d:%02d:%02d".format(h, (s % 3600) / 60, s % 60) else "%02d:%02d".format(s / 60, s % 60)
        }
    }
}

/** 計時器結束後要讓畫面顯示的結果（獲得物品彈窗、Boss 傷害）。 */
sealed interface TimerEvent {
    data class FocusDone(val minutes: Int, val source: String, val result: FocusResult, val questId: String = "") : TimerEvent
    data class PhaseChanged(val snapshot: TimerSnapshot) : TimerEvent
    data class Finished(val title: String, val text: String) : TimerEvent
}

object TimerController {
    private const val PREFS = "lifa_timer"
    private const val KEY = "snapshot"
    private val _state = MutableStateFlow(TimerSnapshot())
    val state: StateFlow<TimerSnapshot> = _state.asStateFlow()
    private val _events = MutableSharedFlow<TimerEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<TimerEvent> = _events.asSharedFlow()
    @Volatile private var loaded = false

    fun load(context: Context): TimerSnapshot {
        if (!loaded) {
            val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            _state.value = raw?.let { runCatching { LifaJson.decodeFromString(TimerSnapshot.serializer(), it) }.getOrNull() } ?: TimerSnapshot()
            loaded = true
        }
        return _state.value
    }

    private fun store(context: Context, snap: TimerSnapshot) {
        _state.value = snap
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, LifaJson.encodeToString(TimerSnapshot.serializer(), snap)).apply()
        // 螢幕關著的時候處理器會睡著，每秒看一次的迴圈也跟著睡；時間到的那一下交給準時的鬧鐘
        if (snap.running) Sharp.set(context, snap.endAtMs + 250, TimerTickReceiver.intent(context)) else Sharp.cancel(context, TimerTickReceiver.intent(context))
    }

    private fun begin(context: Context, snap: TimerSnapshot) {
        store(context, snap)
        startService(context)
    }

    fun startStarter(context: Context, questId: String = "", label: String = "") {
        val now = System.currentTimeMillis()
        begin(context, TimerSnapshot(kind = TimerSnapshot.KIND_STARTER, label = label, totalMs = 5 * 60_000L, endAtMs = now + 5 * 60_000L, startedAtMs = now, questId = questId))
    }

    fun startPomodoro(context: Context, workMin: Int, breakMin: Int, rounds: Int, questId: String = "", label: String = "") {
        val now = System.currentTimeMillis()
        val w = workMin.coerceIn(1, 240)
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("last", listOf(w, breakMin.coerceIn(0, 120), rounds.coerceIn(1, 12), questId, label.replace("|", " ")).joinToString("|")).apply()
        begin(context, TimerSnapshot(kind = TimerSnapshot.KIND_POMODORO, label = label, totalMs = w * 60_000L, endAtMs = now + w * 60_000L, startedAtMs = now,
            questId = questId, workMin = w, breakMin = breakMin.coerceIn(0, 120), rounds = rounds.coerceIn(1, 12)))
    }

    /** 上一次專注用的那一組。 */
    class Last(val work: Int, val rest: Int, val rounds: Int, val quest: String, val label: String)
    fun last(context: Context): Last? = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("last", null)?.split("|", limit = 5)?.let { l ->
        if (l.size < 5) null else Last(l[0].toIntOrNull() ?: return null, l[1].toIntOrNull() ?: 5, l[2].toIntOrNull() ?: 1, l[3], l[4])
    }

    fun startLife(context: Context, label: String, minutes: Int) {
        val now = System.currentTimeMillis()
        val m = minutes.coerceIn(1, 24 * 60)
        begin(context, TimerSnapshot(kind = TimerSnapshot.KIND_LIFE, label = label, totalMs = m * 60_000L, endAtMs = now + m * 60_000L, startedAtMs = now))
    }

    /** 睡眠遠征：只負責在鎖定畫面顯示倒數，真正的歸來由 ExpeditionWorker 處理。 */
    fun startSleepExpedition(context: Context, runId: String, label: String, endAtMs: Long) {
        val now = System.currentTimeMillis()
        begin(context, TimerSnapshot(kind = TimerSnapshot.KIND_EXPEDITION, label = label, totalMs = (endAtMs - now).coerceAtLeast(60_000L), endAtMs = endAtMs, startedAtMs = now, runId = runId))
    }

    /** 開機、App 被重新啟動之後，把還在跑的計時器通知接回來。 */
    fun reattach(context: Context) {
        val s = load(context)
        if (!s.active) return
        if (s.running && s.leftMs() <= 0) onTick(context) else startService(context)
    }

    @Synchronized
    fun pause(context: Context) {
        val s = load(context); if (!s.running) return
        store(context, s.copy(pausedLeftMs = s.leftMs()))
        refreshService(context)
    }

    @Synchronized
    fun resume(context: Context) {
        val s = load(context); if (!s.active || s.running) return
        store(context, s.copy(endAtMs = System.currentTimeMillis() + s.pausedLeftMs, pausedLeftMs = -1))
        startService(context)
    }

    /** 直接停下來：零懲罰，什麼都不扣。起步鐘跑超過 1 分鐘照樣有獎勵。 */
    @Synchronized
    fun stop(context: Context) {
        val s = load(context)
        if (s.kind == TimerSnapshot.KIND_STARTER) {
            val elapsedMin = ((System.currentTimeMillis() - s.startedAtMs) / 60_000L).toInt()
            if (elapsedMin >= 1) recordFocus(context, elapsedMin.coerceAtMost(5), "starter", s.questId)
        }
        clear(context)
    }

    /** 「完成領獎」：提早結束也照實際分鐘數記錄。 */
    @Synchronized
    fun complete(context: Context) {
        val s = load(context); if (!s.active) return
        when (s.kind) {
            TimerSnapshot.KIND_EXPEDITION -> clear(context)
            TimerSnapshot.KIND_POMODORO -> {
                if (s.phase == TimerSnapshot.PHASE_WORK) {
                    val done = ((s.totalMs - s.leftMs()) / 60_000L).toInt().coerceAtLeast(1)
                    recordFocus(context, done, "pomodoro", s.questId)
                }
                clear(context)
            }
            TimerSnapshot.KIND_STARTER -> {
                val done = ((System.currentTimeMillis() - s.startedAtMs) / 60_000L).toInt().coerceIn(1, 5)
                recordFocus(context, done, "starter", s.questId)
                clear(context)
            }
            else -> clear(context)
        }
    }

    /** 由前景服務每秒呼叫，時間到的鬧鐘也會叫一次：進入下一段或收尾。兩邊同時到也只算一次。 */
    @Synchronized
    fun onTick(context: Context) {
        val s = load(context)
        if (!s.running || s.leftMs() > 0) return
        when (s.kind) {
            TimerSnapshot.KIND_STARTER -> {
                recordFocus(context, 5, "starter", s.questId)
                LifaNotifications.postTimerDone(context, "5 分鐘到了", "你已經開始了，這就是最難的一步。想繼續就繼續，想停也完全可以。", "timers")
                emit(TimerEvent.Finished("5 分鐘到了", "開始本身就值得獎勵。"))
                clear(context)
            }
            TimerSnapshot.KIND_POMODORO -> pomodoroAdvance(context, s)
            TimerSnapshot.KIND_EXPEDITION -> {
                LifaNotifications.postTimerDone(context, "早安", "${s.label} 快回來了，打開遠征迎接牠吧。", "expedition")
                clear(context)
            }
            else -> {
                LifaNotifications.postTimerDone(context, "${s.label.ifBlank { "計時" }} 時間到", "做得很好，可以收尾了。", "timers")
                emit(TimerEvent.Finished("${s.label.ifBlank { "計時" }} 時間到", "做得很好。"))
                clear(context)
            }
        }
    }

    /** 跳過這一段：專注中會先把已經專注的分鐘記下來，再直接進下一段。 */
    @Synchronized
    fun skip(context: Context) {
        val s = _state.value
        if (!s.active || s.kind != TimerSnapshot.KIND_POMODORO) return
        val done = if (s.phase == TimerSnapshot.PHASE_WORK) ((s.totalMs - s.leftMs()) / 60_000L).toInt() else 0
        pomodoroAdvance(context, s, done)
    }

    private fun pomodoroAdvance(context: Context, s: TimerSnapshot, minutes: Int = s.workMin) {
        val now = System.currentTimeMillis()
        if (s.phase == TimerSnapshot.PHASE_WORK) {
            if (minutes > 0) recordFocus(context, minutes, "pomodoro", s.questId)
            if (s.breakMin <= 0 && s.round >= s.rounds) {
                LifaNotifications.postTimerDone(context, "番茄鐘全部完成", "${s.rounds} 輪專注都完成了，辛苦了。", "timers")
                clear(context); return
            }
            if (s.breakMin <= 0) {
                val next = s.copy(round = s.round + 1, totalMs = s.workMin * 60_000L, endAtMs = now + s.workMin * 60_000L)
                store(context, next); emit(TimerEvent.PhaseChanged(next)); refreshService(context); return
            }
            val next = s.copy(phase = TimerSnapshot.PHASE_BREAK, totalMs = s.breakMin * 60_000L, endAtMs = now + s.breakMin * 60_000L)
            LifaNotifications.postTimerDone(context, "第 ${s.round} 輪專注完成", "休息 ${s.breakMin} 分鐘，喝口水、看看遠方。", "timers")
            store(context, next); emit(TimerEvent.PhaseChanged(next)); refreshService(context)
        } else {
            if (s.round >= s.rounds) {
                LifaNotifications.postTimerDone(context, "番茄鐘全部完成", "${s.rounds} 輪都完成了，今天的你很棒。", "timers")
                emit(TimerEvent.Finished("番茄鐘全部完成", "${s.rounds} 輪都完成了。"))
                clear(context); return
            }
            val next = s.copy(phase = TimerSnapshot.PHASE_WORK, round = s.round + 1, totalMs = s.workMin * 60_000L, endAtMs = now + s.workMin * 60_000L)
            LifaNotifications.postTimerDone(context, "休息結束", "第 ${next.round} 輪專注開始，慢慢來。", "timers")
            store(context, next); emit(TimerEvent.PhaseChanged(next)); refreshService(context)
        }
    }

    private fun recordFocus(context: Context, minutes: Int, source: String, questId: String) {
        if (minutes <= 0) return
        val c = LifaApp.container(context)
        c.appScope.launch {
            val r = c.repository.recordFocus(minutes, source, questId)
            emit(TimerEvent.FocusDone(minutes, source, r, questId))
        }
    }

    private fun emit(e: TimerEvent) { _events.tryEmit(e) }

    private fun clear(context: Context) {
        store(context, TimerSnapshot())
        context.applicationContext.stopService(Intent(context.applicationContext, TimerForegroundService::class.java))
        LifaNotifications.cancel(context, LifaNotifications.ID_TIMER)
    }

    private fun startService(context: Context) {
        val i = Intent(context.applicationContext, TimerForegroundService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ContextCompat.startForegroundService(context.applicationContext, i)
            else context.applicationContext.startService(i)
        } catch (_: Exception) {
            // 系統不允許在背景啟動前景服務時（例如部分開機情境），計時狀態仍保存在本機，下次打開 App 會接回來
        }
    }

    private fun refreshService(context: Context) {
        val s = _state.value
        if (!s.active) return
        if (LifaNotifications.canPost(context)) {
            try {
                androidx.core.app.NotificationManagerCompat.from(context).notify(LifaNotifications.ID_TIMER, LifaNotifications.timerOngoing(context, s).build())
            } catch (_: SecurityException) { }
        }
    }
}
