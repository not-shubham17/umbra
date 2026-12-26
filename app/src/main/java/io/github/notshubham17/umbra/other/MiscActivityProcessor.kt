package io.github.notshubham17.umbra.other

import android.app.Notification
import android.os.Bundle
import android.service.notification.StatusBarNotification
import io.github.notshubham17.umbra.core.ActivityAction
import io.github.notshubham17.umbra.core.IslandActivity

/**
 * Priority-3 optional live activity recognizer for delivery, ride-hailing,
 * travel/flight, sports scores, and Bluetooth alerts exposed via ongoing notifications.
 */
object MiscActivityProcessor {

    private val tags = listOf(
        "DELIVERY" to listOf("delivery", "zomato", "swiggy", "doordash", "ubereats", "arriving"),
        "RIDE" to listOf("uber", "ola", "rapido", "lyft", "driver", "pickup"),
        "FLIGHT" to listOf("flight", "boarding", "gate", "departure"),
        "SCORE" to listOf("live score", "vs ", "inning", "quarter"),
        "AUDIO" to listOf("bluetooth", "connected", "earbuds", "headphones")
    )

    fun tryParse(sbn: StatusBarNotification, appLabel: String): IslandActivity.MiscLiveEvent? {
        val n = sbn.notification ?: return null
        if ((n.flags and Notification.FLAG_ONGOING_EVENT) == 0) return null

        val extras = n.extras ?: Bundle.EMPTY
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return null

        val haystack = "$title $text ${sbn.packageName}".lowercase()
        val matchedTag = tags.firstOrNull { (_, words) -> words.any { haystack.contains(it) } }?.first
            ?: return null

        val actions = n.actions.orEmpty().take(2).mapIndexedNotNull { idx, action ->
            val label = action.title?.toString()?.trim().orEmpty()
            if (label.isEmpty()) return@mapIndexedNotNull null
            ActivityAction("${sbn.key}::$idx", label)
        }

        return IslandActivity.MiscLiveEvent(
            id = "misc:${sbn.key}",
            packageName = sbn.packageName,
            appLabel = appLabel,
            tag = matchedTag,
            title = title.ifBlank { appLabel },
            subtitle = text,
            actions = actions,
            timestampMs = sbn.postTime
        )
    }
}
