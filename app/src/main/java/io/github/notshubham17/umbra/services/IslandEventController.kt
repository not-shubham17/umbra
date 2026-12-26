package io.github.notshubham17.umbra.services

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.service.notification.StatusBarNotification
import io.github.notshubham17.umbra.battery.BatteryEventReceiver
import io.github.notshubham17.umbra.calls.CallActivityProcessor
import io.github.notshubham17.umbra.core.ActivityAction
import io.github.notshubham17.umbra.core.DeviceInfo
import io.github.notshubham17.umbra.core.DisplayGeometry
import io.github.notshubham17.umbra.core.IslandActivity
import io.github.notshubham17.umbra.core.IslandConfig
import io.github.notshubham17.umbra.core.IslandEvent
import io.github.notshubham17.umbra.core.IslandSideEffect
import io.github.notshubham17.umbra.core.IslandStateReducer
import io.github.notshubham17.umbra.core.IslandUiState
import io.github.notshubham17.umbra.data.PreferencesRepository
import io.github.notshubham17.umbra.media.MediaSessionController
import io.github.notshubham17.umbra.navigation.NavigationActivityProcessor
import io.github.notshubham17.umbra.notifications.NotificationFilter
import io.github.notshubham17.umbra.notifications.NotificationProcessor
import io.github.notshubham17.umbra.other.MiscActivityProcessor
import io.github.notshubham17.umbra.recordings.RecordingActivityProcessor
import io.github.notshubham17.umbra.timers.TimerActivityProcessor
import io.github.notshubham17.umbra.ui.island.IslandInteractionCallbacks
import io.github.notshubham17.umbra.util.PermissionUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/**
 * Central event-driven coordinator wiring all Android sources -> [IslandStateReducer] -> [IslandOverlayManager].
 *
 * - Zero polling.
 * - Zero permanent foreground service.
 * - Zero wake locks.
 * - Detaches overlay automatically when idle or when the screen turns off.
 */
class IslandEventController(private val context: Context) {

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val preferences = PreferencesRepository(context)
    val notificationProcessor = NotificationProcessor(context)

    private val mutex = Mutex()
    private val autoDismissJobs = ConcurrentHashMap<String, Job>()
    private var autoCollapseJob: Job? = null
    private var dismissFinishJob: Job? = null

    private val _uiState = MutableStateFlow(IslandUiState())
    val uiState: StateFlow<IslandUiState> = _uiState.asStateFlow()

    private val _geometry = MutableStateFlow<DisplayGeometry?>(null)
    val geometry: StateFlow<DisplayGeometry?> = _geometry.asStateFlow()

    private val listenerComponent = ComponentName(context, IslandNotificationListener::class.java)

    val mediaController = MediaSessionController(
        context = context,
        listenerComponent = listenerComponent
    ) { music ->
        if (!_uiState.value.config.enabled) return@MediaSessionController
        if (music != null) {
            dispatch(IslandEvent.Upsert(music))
        } else {
            _uiState.value.activities
                .filterIsInstance<IslandActivity.Music>()
                .forEach { dispatch(IslandEvent.Remove(it.id)) }
        }
    }

    private val batteryReceiver = BatteryEventReceiver(
        context = context,
        onBatteryEvent = { battery ->
            if (_uiState.value.config.enabled) {
                dispatch(IslandEvent.Upsert(battery, autoExpandBriefly = battery.isCharging || battery.isLow))
            }
        },
        onScreenStateChanged = { isOn ->
            dispatch(IslandEvent.ScreenStateChanged(isOn))
        },
        onKeyguardChanged = { locked ->
            dispatch(IslandEvent.KeyguardStateChanged(locked))
        }
    )

    val interactionCallbacks = IslandInteractionCallbacks(
        onOpenActivity = ::openActivity,
        onPlayPause = { mediaController.togglePlayPause() },
        onSkipNext = { mediaController.skipNext() },
        onSkipPrevious = { mediaController.skipPrevious() },
        onSeekTo = { mediaController.seekTo(it) },
        onTriggerAction = ::handleAction,
        onSendReply = ::sendQuickReply,
        onReplyFocusChanged = { dispatch(IslandEvent.ReplyFocusChanged(it)) },
        onDismiss = { activity ->
            if (activity is IslandActivity.Notification && activity.isClearable) {
                ListenerBridge.cancelNotification(activity.id)
            }
            dispatch(IslandEvent.Remove(activity.id))
        }
    )

    val overlayManager = IslandOverlayManager(
        context = context,
        uiState = _uiState.asStateFlow(),
        artworkProvider = { key -> mediaController.getArtwork(key) },
        appIconProvider = { pkg -> notificationProcessor.getAppIcon(pkg) },
        callbacks = interactionCallbacks,
        onRequestExpand = { dispatch(IslandEvent.Expand) },
        onRequestCollapse = { dispatch(IslandEvent.Collapse) },
        onRequestNext = { dispatch(IslandEvent.NextActivity) },
        onRequestPrevious = { dispatch(IslandEvent.PreviousActivity) },
        onRequestDismiss = { dispatch(IslandEvent.DismissActive) },
        onOutsideTap = { dispatch(IslandEvent.Collapse) }
    )

    init {
        val snap = DeviceInfo.capture(context)
        mediaController.resizeArtworkCache(snap.recommendedArtCacheEntries)
        notificationProcessor.resizeCaches(snap.recommendedArtCacheEntries * 2)

        scope.launch {
            val initial = preferences.configFlow.first()
            _geometry.value = initial.savedGeometry
            dispatchSuspend(IslandEvent.ConfigUpdated(initial))
            syncSystemSources(initial)

            preferences.configFlow.collectLatest { cfg ->
                dispatchSuspend(IslandEvent.ConfigUpdated(cfg))
                syncSystemSources(cfg)
            }
        }

        scope.launch {
            _uiState.collectLatest { state ->
                overlayManager.sync(state)
            }
        }

        scope.launch {
            ListenerBridge.events.collect { event ->
                when (event) {
                    is ListenerBridgeEvent.Connected -> {
                        if (_uiState.value.config.enabled) {
                            mediaController.start()
                            reconstructFromActive(event.activeNotifications)
                        }
                    }
                    ListenerBridgeEvent.Disconnected -> {
                        mediaController.stop()
                    }
                    is ListenerBridgeEvent.Posted -> {
                        if (_uiState.value.config.enabled) {
                            handlePostedNotification(event.sbn, isReconnectSnapshot = false)
                        }
                    }
                    is ListenerBridgeEvent.Removed -> {
                        notificationProcessor.removeKey(event.key)
                        dispatch(IslandEvent.Remove(event.key))
                        dispatch(IslandEvent.Remove("call:${event.key}"))
                        dispatch(IslandEvent.Remove("timer:${event.key}"))
                        dispatch(IslandEvent.Remove("nav:${event.key}"))
                        dispatch(IslandEvent.Remove("rec:${event.key}"))
                        dispatch(IslandEvent.Remove("misc:${event.key}"))
                    }
                }
            }
        }

        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        dispatch(IslandEvent.OrientationChanged(landscape))
    }

    fun dispatch(event: IslandEvent) {
        scope.launch { dispatchSuspend(event) }
    }

    suspend fun dispatchSuspend(event: IslandEvent) {
        val effects = mutex.withLock {
            val out = IslandStateReducer.reduce(_uiState.value, event)
            _uiState.value = out.state
            out.effects
        }
        effects.forEach(::executeSideEffect)
    }

    fun onGeometryMeasured(geo: DisplayGeometry) {
        val current = _geometry.value
        if (current != null && current.isSameGeometryAs(geo)) return
        _geometry.value = geo
        overlayManager.updateGeometry(geo)
        dispatch(IslandEvent.OrientationChanged(geo.isLandscape))
        scope.launch {
            preferences.saveGeometry(geo)
        }
    }

    fun onConfigurationChanged(newConfig: Configuration) {
        val isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        dispatch(IslandEvent.OrientationChanged(isLandscape))
    }

    fun onMemoryPressure(isSevere: Boolean) {
        dispatch(IslandEvent.MemoryPressureChanged(isSevere))
        if (isSevere) {
            mediaController.trimMemory()
            notificationProcessor.clearTransientCaches()
        }
    }

    fun refreshPermissionsAndSync() {
        syncSystemSources(_uiState.value.config)
        overlayManager.sync(_uiState.value)
    }

    fun startInAppTimer(label: String, durationMs: Long) {
        val item = TimerActivityProcessor.createInAppTimer(label, durationMs, context.packageName)
        dispatch(IslandEvent.Upsert(item))
    }

    fun startInAppStopwatch() {
        val item = TimerActivityProcessor.createInAppStopwatch(context.packageName)
        dispatch(IslandEvent.Upsert(item))
    }

    private fun syncSystemSources(config: IslandConfig) {
        if (config.enabled) {
            batteryReceiver.start()
            if (PermissionUtils.hasNotificationAccess(context)) {
                mediaController.start()
            }
        } else {
            batteryReceiver.stop()
            mediaController.stop()
            notificationProcessor.clearAll()
            cancelAllJobs()
            overlayManager.detach()
            dispatch(IslandEvent.ClearAll)
        }
    }

    private fun reconstructFromActive(list: List<StatusBarNotification>) {
        // Reconstruct ONLY ongoing activities on reconnect — never replay old notifications!
        list.forEach { sbn ->
            handlePostedNotification(sbn, isReconnectSnapshot = true)
        }
    }

    private fun handlePostedNotification(sbn: StatusBarNotification, isReconnectSnapshot: Boolean) {
        val cfg = _uiState.value.config
        if (sbn.packageName == context.packageName) return

        notificationProcessor.registerIntents(sbn)
        val appLabel = notificationProcessor.resolveAppLabel(sbn.packageName)

        // Priority-ordered specialized processors first
        CallActivityProcessor.tryParse(sbn, appLabel)?.let {
            dispatch(IslandEvent.Upsert(it))
            return
        }
        RecordingActivityProcessor.tryParse(sbn, appLabel)?.let {
            dispatch(IslandEvent.Upsert(it))
            return
        }
        NavigationActivityProcessor.tryParse(sbn, appLabel)?.let {
            dispatch(IslandEvent.Upsert(it))
            return
        }
        TimerActivityProcessor.tryParse(sbn)?.let {
            dispatch(IslandEvent.Upsert(it))
            return
        }
        MiscActivityProcessor.tryParse(sbn, appLabel)?.let {
            dispatch(IslandEvent.Upsert(it))
            return
        }

        // Skip stale regular notifications during listener reconnect
        if (isReconnectSnapshot) return

        if (!NotificationFilter.shouldProcessPackage(sbn.packageName, cfg, context.packageName)) return
        notificationProcessor.parseNotification(sbn)?.let { parsed ->
            dispatch(IslandEvent.Upsert(parsed))
        }
    }

    private fun executeSideEffect(effect: IslandSideEffect) {
        when (effect) {
            is IslandSideEffect.ScheduleAutoDismiss -> {
                autoDismissJobs.remove(effect.activityId)?.cancel()
                autoDismissJobs[effect.activityId] = scope.launch {
                    delay(effect.delayMs)
                    autoDismissJobs.remove(effect.activityId)
                    dispatchSuspend(IslandEvent.AutoDismissExpired(effect.activityId))
                }
            }
            is IslandSideEffect.CancelAutoDismiss -> {
                val id = effect.activityId
                if (id == null) {
                    autoDismissJobs.values.forEach { it.cancel() }
                    autoDismissJobs.clear()
                } else {
                    autoDismissJobs.remove(id)?.cancel()
                }
            }
            is IslandSideEffect.ScheduleAutoCollapse -> {
                autoCollapseJob?.cancel()
                autoCollapseJob = scope.launch {
                    delay(effect.delayMs)
                    dispatchSuspend(IslandEvent.AutoCollapseExpired)
                }
            }
            IslandSideEffect.CancelAutoCollapse -> {
                autoCollapseJob?.cancel()
                autoCollapseJob = null
            }
            is IslandSideEffect.ScheduleDismissFinish -> {
                dismissFinishJob?.cancel()
                dismissFinishJob = scope.launch {
                    delay(effect.delayMs)
                    dispatchSuspend(IslandEvent.DismissAnimationFinished)
                }
            }
            IslandSideEffect.CancelDismissFinish -> {
                dismissFinishJob?.cancel()
                dismissFinishJob = null
            }
            is IslandSideEffect.ActivityDismissed -> {
                if (effect.activity is IslandActivity.Notification && effect.activity.isClearable) {
                    ListenerBridge.cancelNotification(effect.activity.id)
                }
            }
        }
    }

    private fun openActivity(activity: IslandActivity) {
        when (activity) {
            is IslandActivity.Music -> mediaController.openActiveMediaApp()
            is IslandActivity.Notification -> {
                if (!notificationProcessor.openContentIntent(activity.id)) {
                    launchPackage(activity.packageName)
                }
            }
            is IslandActivity.Call -> {
                val key = activity.id.removePrefix("call:")
                if (!notificationProcessor.openContentIntent(key)) {
                    launchPackage(activity.packageName)
                }
            }
            is IslandActivity.Navigation -> {
                val key = activity.id.removePrefix("nav:")
                if (!notificationProcessor.openContentIntent(key)) {
                    launchPackage(activity.packageName)
                }
            }
            is IslandActivity.Recording -> {
                val key = activity.id.removePrefix("rec:")
                if (!notificationProcessor.openContentIntent(key)) {
                    launchPackage(activity.packageName)
                }
            }
            is IslandActivity.Timer -> {
                if (!activity.isInApp) {
                    val key = activity.id.removePrefix("timer:")
                    if (!notificationProcessor.openContentIntent(key)) {
                        launchPackage(activity.packageName)
                    }
                } else {
                    dispatch(IslandEvent.ToggleExpand)
                    return
                }
            }
            is IslandActivity.MiscLiveEvent -> {
                val key = activity.id.removePrefix("misc:")
                if (!notificationProcessor.openContentIntent(key)) {
                    launchPackage(activity.packageName)
                }
            }
            is IslandActivity.Battery -> {
                dispatch(IslandEvent.ToggleExpand)
                return
            }
        }
        dispatch(IslandEvent.Collapse)
    }

    private fun handleAction(activity: IslandActivity, action: ActivityAction) {
        when (action.actionId) {
            "inapp:timer_cancel" -> dispatch(IslandEvent.Remove("inapp:timer"))
            "inapp:stopwatch_stop" -> dispatch(IslandEvent.Remove("inapp:stopwatch"))
            else -> {
                notificationProcessor.triggerAction(action.actionId)
                if (activity is IslandActivity.Notification) {
                    dispatch(IslandEvent.Remove(activity.id))
                }
            }
        }
    }

    private fun sendQuickReply(notif: IslandActivity.Notification, text: String) {
        val id = notif.replyActionId ?: return
        if (notificationProcessor.sendQuickReply(id, text)) {
            dispatch(IslandEvent.ReplyFocusChanged(false))
            dispatch(IslandEvent.Remove(notif.id))
        }
    }

    private fun launchPackage(packageName: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun cancelAllJobs() {
        autoDismissJobs.values.forEach { it.cancel() }
        autoDismissJobs.clear()
        autoCollapseJob?.cancel()
        autoCollapseJob = null
        dismissFinishJob?.cancel()
        dismissFinishJob = null
    }
}
