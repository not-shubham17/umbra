package io.github.notshubham17.umbra.core

/**
 * Pure descriptor for an action exposed by an originating Android notification or media session.
 * Actual `PendingIntent` / `RemoteInput` objects stay strictly inside RAM maps in the service layer.
 */
data class ActivityAction(
    val actionId: String,
    val label: String,
    val supportsReply: Boolean = false,
    val isDestructive: Boolean = false
)

/**
 * Immutable representation of every activity UMBRA can display in its single Dynamic Island.
 */
sealed interface IslandActivity {
    val id: String
    val packageName: String
    val type: ActivityType
    val timestampMs: Long
    val isDismissible: Boolean

    data class Music(
        override val id: String,
        override val packageName: String,
        val appLabel: String,
        val title: String,
        val artist: String,
        val album: String = "",
        val isPlaying: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val lastPositionUpdateElapsedMs: Long,
        val playbackSpeed: Float = 1f,
        val canSeek: Boolean = false,
        val canSkipNext: Boolean = false,
        val canSkipPrevious: Boolean = false,
        val accentColorArgb: Long? = null,
        val artworkKey: String? = null,
        override val timestampMs: Long
    ) : IslandActivity {
        override val type: ActivityType = ActivityType.MUSIC
        override val isDismissible: Boolean = true
    }

    data class Notification(
        override val id: String,
        override val packageName: String,
        val appLabel: String,
        val sender: String? = null,
        val title: String,
        val preview: String,
        val categoryLabel: String? = null,
        val isSensitiveRedacted: Boolean = false,
        val isPrivateOnLockScreen: Boolean = false,
        val canReply: Boolean = false,
        val replyActionId: String? = null,
        val actions: List<ActivityAction> = emptyList(),
        val messageCount: Int = 1,
        val isClearable: Boolean = true,
        override val timestampMs: Long
    ) : IslandActivity {
        override val type: ActivityType = ActivityType.NOTIFICATION
        override val isDismissible: Boolean = isClearable
    }

    data class Call(
        override val id: String,
        override val packageName: String,
        val appLabel: String,
        val callerName: String,
        val statusText: String,
        val isIncoming: Boolean,
        val startedElapsedMs: Long? = null,
        val actions: List<ActivityAction> = emptyList(),
        override val timestampMs: Long
    ) : IslandActivity {
        override val type: ActivityType =
            if (isIncoming) ActivityType.INCOMING_CALL else ActivityType.ONGOING_CALL
        override val isDismissible: Boolean = false
    }

    data class Timer(
        override val id: String,
        override val packageName: String,
        val label: String,
        val isCountdown: Boolean,
        /** For countdowns: `SystemClock.elapsedRealtime()` deadline. For stopwatches: start elapsedRealtime. */
        val referenceElapsedMs: Long,
        val snapshotDurationMs: Long,
        val isPaused: Boolean = false,
        val isNearingEnd: Boolean = false,
        val isInApp: Boolean = false,
        val actions: List<ActivityAction> = emptyList(),
        override val timestampMs: Long
    ) : IslandActivity {
        override val type: ActivityType =
            if (isCountdown && isNearingEnd) ActivityType.URGENT_TIMER else ActivityType.TIMER
        override val isDismissible: Boolean = true
    }

    data class Battery(
        override val id: String = "system:battery",
        override val packageName: String = "android",
        val percentage: Int,
        val isCharging: Boolean,
        val isFull: Boolean = false,
        val isLow: Boolean = false,
        val isDisconnectedEvent: Boolean = false,
        /** Strictly null unless the device kernel exposes a reliable non-zero reading. */
        val estimatedWatts: Float? = null,
        override val timestampMs: Long
    ) : IslandActivity {
        override val type: ActivityType = ActivityType.CHARGING
        override val isDismissible: Boolean = true
    }

    data class Navigation(
        override val id: String,
        override val packageName: String,
        val appLabel: String,
        val instruction: String,
        val distanceText: String,
        val etaText: String? = null,
        val direction: TurnDirection = TurnDirection.STRAIGHT,
        val isUrgentTurn: Boolean = false,
        override val timestampMs: Long
    ) : IslandActivity {
        override val type: ActivityType =
            if (isUrgentTurn) ActivityType.URGENT_NAVIGATION else ActivityType.SYSTEM_EVENT
        override val isDismissible: Boolean = true
    }

    data class Recording(
        override val id: String,
        override val packageName: String,
        val appLabel: String,
        val isScreenRecording: Boolean,
        val startedElapsedMs: Long?,
        val statusText: String,
        val actions: List<ActivityAction> = emptyList(),
        override val timestampMs: Long
    ) : IslandActivity {
        override val type: ActivityType = ActivityType.RECORDING
        override val isDismissible: Boolean = false
    }

    data class MiscLiveEvent(
        override val id: String,
        override val packageName: String,
        val appLabel: String,
        val tag: String,
        val title: String,
        val subtitle: String,
        val actions: List<ActivityAction> = emptyList(),
        override val timestampMs: Long
    ) : IslandActivity {
        override val type: ActivityType = ActivityType.SYSTEM_EVENT
        override val isDismissible: Boolean = true
    }
}

/**
 * Persistent configuration stored in Preferences DataStore.
 */
data class IslandConfig(
    val enabled: Boolean = false,
    // Calibration & geometry
    val autoAlignCutout: Boolean = true,
    val compactWidthDp: Float = 122f,
    val compactHeightDp: Float = 36f,
    val expandedWidthDp: Float = 340f,
    val expandedMaxHeightDp: Float = 210f,
    val manualOffsetXDp: Float = 0f,
    val manualOffsetYDp: Float = 0f,
    val cornerRadiusDp: Float = 26f,
    // Visual styling (pure iPhone black & white by default)
    val backgroundColorArgb: Long = 0xFF000000L,
    val primaryTextColorArgb: Long = 0xFFFFFFFFL,
    val accentColorArgb: Long = 0xFFFFFFFFL,
    val textScale: Float = 1.0f,
    val iconScale: Float = 1.0f,
    val artworkScale: Float = 1.0f,
    val animationSpeed: Float = 1.0f,
    val animationIntensity: Float = 1.0f,
    // Battery & motion
    val batteryMode: BatteryMode = BatteryMode.BALANCED,
    // Behaviour
    val enableLongPressExpand: Boolean = true,
    val enableGestures: Boolean = true,
    val enableHaptics: Boolean = false,
    val hideInLandscape: Boolean = false,
    val hideOnLockScreen: Boolean = true,
    val hideNotificationPreviews: Boolean = false,
    val autoCollapseMs: Long = 6_000L,
    val notificationAutoDismissMs: Long = 5_000L,
    val batteryAutoDismissMs: Long = 3_800L,
    // Activity toggles
    val enableMusic: Boolean = true,
    val enableNotifications: Boolean = true,
    val enableCalls: Boolean = true,
    val enableTimers: Boolean = true,
    val enableBattery: Boolean = true,
    val enableNavigation: Boolean = true,
    val enableRecordings: Boolean = true,
    val enableOtherEvents: Boolean = true,
    // Filtering
    val allowListMode: Boolean = false,
    val allowedPackages: Set<String> = emptySet(),
    val blockedPackages: Set<String> = emptySet(),
    // Priority ordering
    val priorityOrder: List<ActivityType> = ActivityType.entries.sortedBy { it.defaultRank },
    // Stored geometry from last MainActivity measurement (used when overlay starts before UI)
    val savedGeometry: DisplayGeometry? = null
) {
    fun isPackageAllowed(packageName: String): Boolean {
        if (packageName.isBlank()) return false
        return if (allowListMode) {
            packageName in allowedPackages
        } else {
            packageName !in blockedPackages
        }
    }

    fun isActivityTypeEnabled(type: ActivityType): Boolean = when (type) {
        ActivityType.MUSIC -> enableMusic
        ActivityType.NOTIFICATION -> enableNotifications
        ActivityType.INCOMING_CALL, ActivityType.ONGOING_CALL -> enableCalls
        ActivityType.TIMER, ActivityType.URGENT_TIMER -> enableTimers
        ActivityType.CHARGING -> enableBattery
        ActivityType.URGENT_NAVIGATION -> enableNavigation
        ActivityType.RECORDING -> enableRecordings
        ActivityType.SYSTEM_EVENT -> enableOtherEvents
    }
}

sealed interface IslandEvent {
    data class Upsert(val activity: IslandActivity, val autoExpandBriefly: Boolean = false) : IslandEvent
    data class Remove(val id: String) : IslandEvent
    data class RemoveByPackage(val packageName: String) : IslandEvent
    data object DismissActive : IslandEvent
    data object ClearAll : IslandEvent
    data object Expand : IslandEvent
    data object Collapse : IslandEvent
    data object ToggleExpand : IslandEvent
    data object NextActivity : IslandEvent
    data object PreviousActivity : IslandEvent
    data class AutoDismissExpired(val activityId: String) : IslandEvent
    data object AutoCollapseExpired : IslandEvent
    data object DismissAnimationFinished : IslandEvent
    data class ScreenStateChanged(val isScreenOn: Boolean) : IslandEvent
    data class KeyguardStateChanged(val isLocked: Boolean) : IslandEvent
    data class OrientationChanged(val isLandscape: Boolean) : IslandEvent
    data class ReplyFocusChanged(val isFocused: Boolean) : IslandEvent
    data class MemoryPressureChanged(val isLowMemory: Boolean) : IslandEvent
    data class ConfigUpdated(val config: IslandConfig) : IslandEvent
}

data class IslandUiState(
    val visualState: IslandVisualState = IslandVisualState.HIDDEN,
    val primary: IslandActivity? = null,
    val secondary: IslandActivity? = null,
    val activities: List<IslandActivity> = emptyList(),
    val activeIndex: Int = 0,
    val isScreenOn: Boolean = true,
    val isKeyguardLocked: Boolean = false,
    val isLandscape: Boolean = false,
    val isReplyFocused: Boolean = false,
    val isLowMemory: Boolean = false,
    val config: IslandConfig = IslandConfig()
) {
    /** True ONLY when non-static animations (e.g. music waveform) are allowed to run. */
    val shouldAnimateContinuous: Boolean
        get() = isScreenOn &&
            !isLowMemory &&
            config.batteryMode == BatteryMode.PREMIUM_ANIMATION &&
            (visualState == IslandVisualState.COMPACT ||
                visualState == IslandVisualState.MINIMAL ||
                visualState == IslandVisualState.EXPANDED)

    /** True if the overlay window should be attached in WindowManager. */
    val shouldAttachOverlay: Boolean
        get() = isScreenOn &&
            config.enabled &&
            !(isLandscape && config.hideInLandscape) &&
            !(isKeyguardLocked && config.hideOnLockScreen) &&
            visualState != IslandVisualState.HIDDEN

    val shouldRedactPreviews: Boolean
        get() = config.hideNotificationPreviews || isKeyguardLocked
}

sealed interface IslandSideEffect {
    data class ScheduleAutoDismiss(val activityId: String, val delayMs: Long) : IslandSideEffect
    data class CancelAutoDismiss(val activityId: String? = null) : IslandSideEffect
    data class ScheduleAutoCollapse(val delayMs: Long) : IslandSideEffect
    data object CancelAutoCollapse : IslandSideEffect
    data class ScheduleDismissFinish(val delayMs: Long) : IslandSideEffect
    data object CancelDismissFinish : IslandSideEffect
    data class ActivityDismissed(val activity: IslandActivity) : IslandSideEffect
}

data class ReductionOutput(
    val state: IslandUiState,
    val effects: List<IslandSideEffect> = emptyList()
)
