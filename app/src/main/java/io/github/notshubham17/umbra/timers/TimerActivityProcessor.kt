package io.github.notshubham17.umbra.timers

import android.app.Notification
import android.os.Bundle
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import io.github.notshubham17.umbra.core.ActivityAction
import io.github.notshubham17.umbra.core.IslandActivity

/**
 * Parses system timer & stopwatch notifications using `when` + `EXTRA_CHRONOMETER_COUNT_DOWN`
 * (zero polling!). Also provides helpers for the optional in-app countdown timer & stopwatch.
 */
object TimerActivityProcessor {

    private val timerWords = listOf("timer", "countdown")
    private val stopwatchWords = listOf("stopwatch")
    private val recorderWords = listOf("record", "voice memo", "essential voice")

    fun tryParse(sbn: StatusBarNotification): IslandActivity.Timer? {
        val n = sbn.notification ?: return null
        if ((n.flags and Notification.FLAG_ONGOING_EVENT) == 0) return null
        if (n.category == Notification.CATEGORY_CALL || n.category == Notification.CATEGORY_NAVIGATION) return null

        val extras = n.extras ?: Bundle.EMPTY
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val combined = "$title $text ${sbn.packageName}".lowercase()

        // Skip voice/screen recorders (handled by RecordingActivityProcessor)
        if (recorderWords.any { combined.contains(it) }) return null

        val usesChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val looksLikeTimer = timerWords.any { combined.contains(it) }
        val looksLikeStopwatch = stopwatchWords.any { combined.contains(it) }
        if (!usesChronometer && !looksLikeTimer && !looksLikeStopwatch) return null

        val isCountdown = extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, looksLikeTimer)
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val baseWhen = if (n.`when` > 0L) n.`when` else nowWall

        val refElapsed = nowElapsed + (baseWhen - nowWall)
        val snapshot = if (isCountdown) {
            (baseWhen - nowWall).coerceAtLeast(0L)
        } else {
            (nowWall - baseWhen).coerceAtLeast(0L)
        }

        val actions = n.actions.orEmpty().take(2).mapIndexedNotNull { idx, action ->
            val label = action.title?.toString()?.trim().orEmpty()
            if (label.isEmpty()) return@mapIndexedNotNull null
            ActivityAction("${sbn.key}::$idx", label)
        }

        return IslandActivity.Timer(
            id = "timer:${sbn.key}",
            packageName = sbn.packageName,
            label = title.ifBlank { if (isCountdown) "Timer" else "Stopwatch" },
            isCountdown = isCountdown,
            referenceElapsedMs = refElapsed,
            snapshotDurationMs = snapshot,
            isPaused = text.contains("paused", ignoreCase = true),
            isNearingEnd = isCountdown && snapshot in 1L..10_000L,
            actions = actions,
            timestampMs = sbn.postTime
        )
    }

    fun createInAppTimer(label: String, durationMs: Long, ownPackageName: String): IslandActivity.Timer {
        val nowElapsed = SystemClock.elapsedRealtime()
        return IslandActivity.Timer(
            id = "inapp:timer",
            packageName = ownPackageName,
            label = label.ifBlank { "Timer" },
            isCountdown = true,
            referenceElapsedMs = nowElapsed + durationMs.coerceAtLeast(1_000L),
            snapshotDurationMs = durationMs.coerceAtLeast(1_000L),
            isInApp = true,
            actions = listOf(ActivityAction("inapp:timer_cancel", "Cancel", isDestructive = true)),
            timestampMs = System.currentTimeMillis()
        )
    }

    fun createInAppStopwatch(ownPackageName: String): IslandActivity.Timer {
        val nowElapsed = SystemClock.elapsedRealtime()
        return IslandActivity.Timer(
            id = "inapp:stopwatch",
            packageName = ownPackageName,
            label = "Stopwatch",
            isCountdown = false,
            referenceElapsedMs = nowElapsed,
            snapshotDurationMs = 0L,
            isInApp = true,
            actions = listOf(ActivityAction("inapp:stopwatch_stop", "Stop", isDestructive = true)),
            timestampMs = System.currentTimeMillis()
        )
    }
}
