package io.github.notshubham17.umbra.navigation

import android.app.Notification
import android.os.Bundle
import android.service.notification.StatusBarNotification
import io.github.notshubham17.umbra.core.IslandActivity
import io.github.notshubham17.umbra.core.TurnDirection

/**
 * Best-effort parser for ongoing turn-by-turn navigation notifications (Google Maps, Waze, etc.).
 * Zero location permission requested.
 */
object NavigationActivityProcessor {

    fun tryParse(sbn: StatusBarNotification, appLabel: String): IslandActivity.Navigation? {
        val n = sbn.notification ?: return null
        if ((n.flags and Notification.FLAG_ONGOING_EVENT) == 0) return null

        val isNav = n.category == Notification.CATEGORY_NAVIGATION ||
            sbn.packageName.contains("apps.maps") ||
            sbn.packageName.contains("waze")
        if (!isNav) return null

        val extras = n.extras ?: Bundle.EMPTY
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val sub = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return null

        val lower = "$title $text".lowercase()
        val direction = when {
            lower.contains("u-turn") || lower.contains("uturn") -> TurnDirection.U_TURN
            lower.contains("slight left") -> TurnDirection.SLIGHT_LEFT
            lower.contains("slight right") -> TurnDirection.SLIGHT_RIGHT
            lower.contains("left") -> TurnDirection.LEFT
            lower.contains("right") -> TurnDirection.RIGHT
            lower.contains("arrive") -> TurnDirection.ARRIVE
            else -> TurnDirection.STRAIGHT
        }

        val urgent = direction != TurnDirection.STRAIGHT ||
            Regex("""\b([1-9]\d{0,2}\s*m|0\.[1-4]\s*km)\b""").containsMatchIn(lower)

        return IslandActivity.Navigation(
            id = "nav:${sbn.key}",
            packageName = sbn.packageName,
            appLabel = appLabel,
            instruction = text.ifBlank { title },
            distanceText = title.ifBlank { text }.take(18),
            etaText = sub.takeIf { it.isNotBlank() && it.length <= 22 },
            direction = direction,
            isUrgentTurn = urgent,
            timestampMs = sbn.postTime
        )
    }
}
