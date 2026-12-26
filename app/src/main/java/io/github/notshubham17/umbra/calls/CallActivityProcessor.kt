package io.github.notshubham17.umbra.calls

import android.app.Notification
import android.os.Bundle
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import io.github.notshubham17.umbra.core.ActivityAction
import io.github.notshubham17.umbra.core.IslandActivity

/**
 * Parses supported incoming/ongoing call notifications using ONLY real notification actions.
 * Never requests READ_CONTACTS, READ_CALL_LOG, or phone role privileges.
 */
object CallActivityProcessor {

    fun tryParse(sbn: StatusBarNotification, appLabel: String): IslandActivity.Call? {
        val n = sbn.notification ?: return null
        if (n.category != Notification.CATEGORY_CALL) return null

        val extras = n.extras ?: Bundle.EMPTY
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val combined = "$title $text".lowercase()

        val isIncoming = combined.contains("incoming") ||
            (n.fullScreenIntent != null && !combined.contains("ongoing") && !combined.contains("active"))

        val actions = n.actions.orEmpty().take(2).mapIndexedNotNull { idx, action ->
            val label = action.title?.toString()?.trim().orEmpty()
            if (label.isEmpty()) return@mapIndexedNotNull null
            ActivityAction(
                actionId = "${sbn.key}::$idx",
                label = label,
                isDestructive = label.contains("decline", true) ||
                    label.contains("hang", true) ||
                    label.contains("end", true)
            )
        }

        val usesChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val startedElapsed = if (!isIncoming && usesChronometer && n.`when` > 0L) {
            val age = (System.currentTimeMillis() - n.`when`).coerceAtLeast(0L)
            SystemClock.elapsedRealtime() - age
        } else {
            null
        }

        return IslandActivity.Call(
            id = "call:${sbn.key}",
            packageName = sbn.packageName,
            appLabel = appLabel,
            callerName = title.ifBlank { "Call" },
            statusText = text.ifBlank { if (isIncoming) "Incoming call" else "Ongoing call" },
            isIncoming = isIncoming,
            startedElapsedMs = startedElapsed,
            actions = actions,
            timestampMs = sbn.postTime
        )
    }
}
