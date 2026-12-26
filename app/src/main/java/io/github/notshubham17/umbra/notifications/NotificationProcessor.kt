package io.github.notshubham17.umbra.notifications

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.service.notification.StatusBarNotification
import android.util.LruCache
import androidx.core.app.NotificationCompat
import io.github.notshubham17.umbra.core.ActivityAction
import io.github.notshubham17.umbra.core.IslandActivity
import java.util.concurrent.ConcurrentHashMap

/**
 * Defensive notification processor.
 * - Never persists or logs personal notification content.
 * - Holds PendingIntent / RemoteInput strictly in RAM while the notification is active.
 * - Respects Android 15/16 OTP-redacted placeholders gracefully.
 */
class NotificationProcessor(private val context: Context) {

    private val pendingContentIntents = ConcurrentHashMap<String, PendingIntent>()
    private val pendingActions = ConcurrentHashMap<String, Pair<PendingIntent, Array<RemoteInput>?>>()
    private val recentFingerprints = ConcurrentHashMap<String, Triple<String, String, Long>>()
    private var appIconCache = LruCache<String, Bitmap>(16)

    private val redactedPlaceholders = listOf(
        "sensitive notification content hidden",
        "content hidden"
    )

    fun resizeCaches(maxEntries: Int) {
        val safe = maxEntries.coerceIn(4, 24)
        appIconCache.resize(safe)
    }

    fun clearTransientCaches() {
        appIconCache.evictAll()
    }

    fun clearAll() {
        pendingContentIntents.clear()
        pendingActions.clear()
        recentFingerprints.clear()
        appIconCache.evictAll()
    }

    fun registerIntents(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        notification.contentIntent?.let { pendingContentIntents[sbn.key] = it }
        // Remove stale actions for this key before registering new ones
        pendingActions.keys.removeIf { it.startsWith("${sbn.key}::") }
        notification.actions?.forEachIndexed { idx, action ->
            val intent = action.actionIntent ?: return@forEachIndexed
            pendingActions["${sbn.key}::$idx"] = intent to action.remoteInputs
        }
    }

    fun removeKey(key: String) {
        pendingContentIntents.remove(key)
        pendingActions.keys.removeIf { it.startsWith("$key::") }
        recentFingerprints.remove(key)
    }

    fun getAppIcon(packageName: String): Bitmap? {
        appIconCache.get(packageName)?.let { return it }
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bmp = drawableToSmallBitmap(drawable, 72)
            appIconCache.put(packageName, bmp)
            bmp
        }.getOrNull()
    }

    fun parseNotification(sbn: StatusBarNotification): IslandActivity.Notification? {
        val notification = sbn.notification ?: return null
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null
        if (notification.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true) return null
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 &&
            notification.category != Notification.CATEGORY_MESSAGE &&
            notification.category != Notification.CATEGORY_EMAIL
        ) {
            return null
        }

        val extras = notification.extras ?: Bundle.EMPTY
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawText = (
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
            )?.toString()?.trim().orEmpty()

        val isRedacted = redactedPlaceholders.any { hint ->
            rawText.equals(hint, ignoreCase = true) || rawTitle.equals(hint, ignoreCase = true)
        }

        val messages = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
            ?.messages
            .orEmpty()
        val latestMsg = messages.lastOrNull()

        val appLabel = resolveAppLabel(sbn.packageName)
        val sender = latestMsg?.person?.name?.toString()?.takeIf { it.isNotBlank() }
        val title = if (isRedacted) "Sensitive notification" else (sender ?: rawTitle.ifBlank { appLabel })
        val preview = if (isRedacted) "Content hidden — tap to open" else (latestMsg?.text?.toString()?.trim().orEmpty().ifBlank { rawText })

        if (title.isBlank() && preview.isBlank()) return null

        val prev = recentFingerprints[sbn.key]
        if (NotificationFilter.isDuplicate(prev?.first, prev?.second, prev?.third ?: -1L, title, preview, sbn.postTime)) {
            return null
        }
        recentFingerprints[sbn.key] = Triple(title, preview, sbn.postTime)

        var replyActionId: String? = null
        val actions = mutableListOf<ActivityAction>()
        notification.actions?.forEachIndexed { idx, action ->
            val id = "${sbn.key}::$idx"
            val label = action.title?.toString()?.trim().orEmpty()
            val hasRemoteInput = !action.remoteInputs.isNullOrEmpty()
            if (hasRemoteInput && replyActionId == null && !isRedacted) {
                replyActionId = id
            } else if (label.isNotEmpty() && actions.size < 3) {
                actions += ActivityAction(id, label, supportsReply = false)
            }
        }

        val isPrivate = notification.visibility == Notification.VISIBILITY_PRIVATE ||
            notification.visibility == Notification.VISIBILITY_SECRET

        return IslandActivity.Notification(
            id = sbn.key,
            packageName = sbn.packageName,
            appLabel = appLabel,
            sender = if (isRedacted) null else sender,
            title = title,
            preview = preview,
            categoryLabel = categoryLabel(notification.category),
            isSensitiveRedacted = isRedacted,
            isPrivateOnLockScreen = isPrivate || isRedacted,
            canReply = replyActionId != null,
            replyActionId = replyActionId,
            actions = actions,
            messageCount = messages.size.coerceAtLeast(1),
            isClearable = sbn.isClearable,
            timestampMs = sbn.postTime
        )
    }

    fun openContentIntent(key: String): Boolean {
        val intent = pendingContentIntents[key] ?: return false
        return sendPendingIntent(intent)
    }

    fun triggerAction(actionId: String): Boolean {
        val pair = pendingActions[actionId] ?: return false
        return sendPendingIntent(pair.first)
    }

    fun sendQuickReply(actionId: String, text: String): Boolean {
        val pair = pendingActions[actionId] ?: return false
        val remoteInputs = pair.second ?: return false
        val first = remoteInputs.firstOrNull() ?: return false
        return runCatching {
            val fill = Intent()
            val bundle = Bundle().apply {
                putCharSequence(first.resultKey, text)
            }
            RemoteInput.addResultsToIntent(remoteInputs, fill, bundle)
            pair.first.send(context, 0, fill)
            true
        }.getOrDefault(false)
    }

    fun resolveAppLabel(packageName: String): String = runCatching {
        val info = context.packageManager.getApplicationInfo(packageName, 0)
        context.packageManager.getApplicationLabel(info).toString()
    }.getOrDefault(packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() })

    private fun categoryLabel(category: String?): String? = when (category) {
        Notification.CATEGORY_MESSAGE -> "Message"
        Notification.CATEGORY_EMAIL -> "Email"
        Notification.CATEGORY_SOCIAL -> "Social"
        Notification.CATEGORY_REMINDER -> "Reminder"
        Notification.CATEGORY_EVENT -> "Event"
        else -> null
    }

    @Suppress("DEPRECATION")
    private fun sendPendingIntent(intent: PendingIntent): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val options = ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
            intent.send(options.toBundle())
        } else {
            intent.send()
        }
        true
    }.getOrDefault(false)

    private fun drawableToSmallBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bmp
    }
}
