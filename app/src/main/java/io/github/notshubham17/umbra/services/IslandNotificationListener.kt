package io.github.notshubham17.umbra.services

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface ListenerBridgeEvent {
    data class Posted(val sbn: StatusBarNotification) : ListenerBridgeEvent
    data class Removed(val key: String, val packageName: String) : ListenerBridgeEvent
    data class Connected(val activeNotifications: List<StatusBarNotification>) : ListenerBridgeEvent
    data object Disconnected : ListenerBridgeEvent
}

object ListenerBridge {
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _events = MutableSharedFlow<ListenerBridgeEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<ListenerBridgeEvent> = _events.asSharedFlow()

    @Volatile
    private var serviceRef: IslandNotificationListener? = null

    internal fun attach(service: IslandNotificationListener) {
        serviceRef = service
        _isConnected.value = true
        val snapshot = runCatching { service.activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
        _events.tryEmit(ListenerBridgeEvent.Connected(snapshot))
    }

    internal fun detach() {
        serviceRef = null
        _isConnected.value = false
        _events.tryEmit(ListenerBridgeEvent.Disconnected)
    }

    internal fun posted(sbn: StatusBarNotification) {
        _events.tryEmit(ListenerBridgeEvent.Posted(sbn))
    }

    internal fun removed(key: String, packageName: String) {
        _events.tryEmit(ListenerBridgeEvent.Removed(key, packageName))
    }

    fun cancelNotification(key: String) {
        runCatching { serviceRef?.cancelNotification(key) }
    }
}

/**
 * System-bound NotificationListenerService.
 * Zero permanent foreground service needed — Android manages its lifecycle directly.
 */
class IslandNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        ListenerBridge.attach(this)
    }

    override fun onListenerDisconnected() {
        ListenerBridge.detach()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        if (posted.packageName == packageName) return
        ListenerBridge.posted(posted)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val removed = sbn ?: return
        ListenerBridge.removed(removed.key, removed.packageName)
    }
}
