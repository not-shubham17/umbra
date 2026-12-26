package io.github.notshubham17.umbra.recordings

import android.app.Notification
import android.os.Bundle
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import io.github.notshubham17.umbra.core.ActivityAction
import io.github.notshubham17.umbra.core.IslandActivity

/**
 * Recognises ongoing voice recording or screen recording notifications.
 * Zero microphone, camera, or screen-capture access.
 */
object RecordingActivityProcessor {

    private val voiceKeywords = listOf("voice record", "sound record", "recording", "essential voice", "voice memo")
    private val screenKeywords = listOf("screen record", "recording screen", "capturing screen")

    fun tryParse(sbn: StatusBarNotification, appLabel: String): IslandActivity.Recording? {
        val n = sbn.notification ?: return null
        if ((n.flags and Notification.FLAG_ONGOING_EVENT) == 0) return null

        val extras = n.extras ?: Bundle.EMPTY
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val combined = "$title $text ${sbn.packageName}".lowercase()

        val isScreen = screenKeywords.any { combined.contains(it) }
        val isVoice = !isScreen && voiceKeywords.any { combined.contains(it) }
        if (!isScreen && !isVoice) return null

        val startedElapsed = if (n.`when` > 0L) {
            val age = (System.currentTimeMillis() - n.`when`).coerceAtLeast(0L)
            SystemClock.elapsedRealtime() - age
        } else {
            null
        }

        val actions = n.actions.orEmpty().take(2).mapIndexedNotNull { idx, action ->
            val label = action.title?.toString()?.trim().orEmpty()
            if (label.isEmpty()) return@mapIndexedNotNull null
            ActivityAction("${sbn.key}::$idx", label)
        }

        return IslandActivity.Recording(
            id = "rec:${sbn.key}",
            packageName = sbn.packageName,
            appLabel = appLabel,
            isScreenRecording = isScreen,
            startedElapsedMs = startedElapsed,
            statusText = text.ifBlank { if (isScreen) "Recording screen" else "Recording audio" },
            actions = actions,
            timestampMs = sbn.postTime
        )
    }
}
