package io.github.notshubham17.umbra.core

/**
 * Pure-Kotlin central state machine managing the 5 Dynamic Island states:
 * HIDDEN -> COMPACT -> MINIMAL -> EXPANDED -> DISMISSING -> HIDDEN.
 *
 * Zero Android dependencies so every edge case runs cleanly in JVM unit tests.
 */
object IslandStateReducer {

    const val DISMISS_ANIMATION_MS = 220L

    fun reduce(current: IslandUiState, event: IslandEvent): ReductionOutput {
        val effects = mutableListOf<IslandSideEffect>()
        var next = current

        when (event) {
            is IslandEvent.Upsert -> {
                val incoming = event.activity
                if (!shouldAccept(incoming, next.config)) {
                    return ReductionOutput(current)
                }

                effects += IslandSideEffect.CancelDismissFinish

                val previousId = next.primary?.id
                val existingIdx = next.activities.indexOfFirst { it.id == incoming.id }
                val updatedList = if (existingIdx >= 0) {
                    next.activities.toMutableList().apply { set(existingIdx, incoming) }
                } else {
                    next.activities + incoming
                }
                val sorted = sortActivities(updatedList, next.config)

                // Preserve user's focused card when EXPANDED; otherwise surface highest priority.
                val targetIndex = if (next.visualState == IslandVisualState.EXPANDED && previousId != null) {
                    val idx = sorted.indexOfFirst { it.id == previousId }
                    if (idx >= 0) idx else 0
                } else {
                    0
                }

                // Schedule transient auto-dismiss for ordinary notifications & battery events
                when (incoming) {
                    is IslandActivity.Notification -> {
                        if (next.config.notificationAutoDismissMs > 0L) {
                            effects += IslandSideEffect.ScheduleAutoDismiss(
                                incoming.id,
                                next.config.notificationAutoDismissMs
                            )
                        }
                    }
                    is IslandActivity.Battery -> {
                        if (!incoming.isLow && next.config.batteryAutoDismissMs > 0L) {
                            effects += IslandSideEffect.ScheduleAutoDismiss(
                                incoming.id,
                                next.config.batteryAutoDismissMs
                            )
                        }
                    }
                    else -> Unit
                }

                val nextVisual = if (
                    event.autoExpandBriefly &&
                    next.isScreenOn &&
                    incoming !is IslandActivity.Call
                ) {
                    effects += IslandSideEffect.ScheduleAutoCollapse(next.config.autoCollapseMs.coerceAtLeast(2_500L))
                    IslandVisualState.EXPANDED
                } else if (next.visualState == IslandVisualState.EXPANDED) {
                    IslandVisualState.EXPANDED
                } else if (sorted.size >= 2) {
                    IslandVisualState.MINIMAL
                } else {
                    IslandVisualState.COMPACT
                }

                next = recomputePresentation(
                    next.copy(
                        activities = sorted,
                        activeIndex = targetIndex,
                        visualState = nextVisual
                    )
                )
            }

            is IslandEvent.Remove -> {
                val removed = next.activities.firstOrNull { it.id == event.id }
                    ?: return ReductionOutput(current)
                effects += IslandSideEffect.CancelAutoDismiss(removed.id)

                val remaining = sortActivities(next.activities.filterNot { it.id == event.id }, next.config)
                if (remaining.isEmpty()) {
                    effects += IslandSideEffect.CancelAutoCollapse
                    return if (next.visualState != IslandVisualState.HIDDEN && next.isScreenOn) {
                        effects += IslandSideEffect.ScheduleDismissFinish(DISMISS_ANIMATION_MS)
                        ReductionOutput(
                            state = next.copy(
                                activities = emptyList(),
                                activeIndex = 0,
                                secondary = null,
                                isReplyFocused = false,
                                visualState = IslandVisualState.DISMISSING
                            ),
                            effects = effects
                        )
                    } else {
                        ReductionOutput(
                            state = next.copy(
                                activities = emptyList(),
                                primary = null,
                                secondary = null,
                                activeIndex = 0,
                                isReplyFocused = false,
                                visualState = IslandVisualState.HIDDEN
                            ),
                            effects = effects
                        )
                    }
                }

                val safeIdx = next.activeIndex.coerceIn(0, remaining.lastIndex)
                next = recomputePresentation(
                    next.copy(
                        activities = remaining,
                        activeIndex = safeIdx,
                        isReplyFocused = if (next.primary?.id == event.id) false else next.isReplyFocused
                    )
                )
            }

            is IslandEvent.RemoveByPackage -> {
                val toRemove = next.activities.filter { it.packageName == event.packageName }.map { it.id }
                if (toRemove.isEmpty()) return ReductionOutput(current)
                var acc = next
                val accEffects = mutableListOf<IslandSideEffect>()
                toRemove.forEach { id ->
                    val out = reduce(acc, IslandEvent.Remove(id))
                    acc = out.state
                    accEffects += out.effects
                }
                return ReductionOutput(acc, accEffects)
            }

            IslandEvent.DismissActive -> {
                val active = next.primary ?: return ReductionOutput(current)
                if (!active.isDismissible) {
                    return reduce(next, IslandEvent.Collapse)
                }
                effects += IslandSideEffect.ActivityDismissed(active)
                val removed = reduce(next, IslandEvent.Remove(active.id))
                return ReductionOutput(removed.state, effects + removed.effects)
            }

            IslandEvent.ClearAll -> {
                effects += IslandSideEffect.CancelAutoDismiss(null)
                effects += IslandSideEffect.CancelAutoCollapse
                effects += IslandSideEffect.CancelDismissFinish
                next = next.copy(
                    activities = emptyList(),
                    primary = null,
                    secondary = null,
                    activeIndex = 0,
                    isReplyFocused = false,
                    visualState = IslandVisualState.HIDDEN
                )
            }

            IslandEvent.Expand -> {
                if (next.primary != null && next.isScreenOn) {
                    effects += IslandSideEffect.CancelDismissFinish
                    if (!next.isReplyFocused && next.config.autoCollapseMs > 0L) {
                        effects += IslandSideEffect.ScheduleAutoCollapse(next.config.autoCollapseMs)
                    }
                    next = next.copy(visualState = IslandVisualState.EXPANDED)
                }
            }

            IslandEvent.Collapse -> {
                effects += IslandSideEffect.CancelAutoCollapse
                next = recomputePresentation(
                    next.copy(
                        isReplyFocused = false,
                        visualState = if (next.activities.size >= 2) IslandVisualState.MINIMAL else IslandVisualState.COMPACT
                    )
                )
            }

            IslandEvent.ToggleExpand -> {
                return if (next.visualState == IslandVisualState.EXPANDED) {
                    reduce(next, IslandEvent.Collapse)
                } else {
                    reduce(next, IslandEvent.Expand)
                }
            }

            IslandEvent.NextActivity -> {
                if (next.activities.size > 1) {
                    val idx = (next.activeIndex + 1) % next.activities.size
                    if (next.visualState == IslandVisualState.EXPANDED && !next.isReplyFocused && next.config.autoCollapseMs > 0L) {
                        effects += IslandSideEffect.ScheduleAutoCollapse(next.config.autoCollapseMs)
                    }
                    next = recomputePresentation(next.copy(activeIndex = idx, isReplyFocused = false))
                }
            }

            IslandEvent.PreviousActivity -> {
                if (next.activities.size > 1) {
                    val size = next.activities.size
                    val idx = (next.activeIndex - 1 + size) % size
                    if (next.visualState == IslandVisualState.EXPANDED && !next.isReplyFocused && next.config.autoCollapseMs > 0L) {
                        effects += IslandSideEffect.ScheduleAutoCollapse(next.config.autoCollapseMs)
                    }
                    next = recomputePresentation(next.copy(activeIndex = idx, isReplyFocused = false))
                }
            }

            is IslandEvent.AutoDismissExpired -> {
                // Do not auto-dismiss while the user is actively reading or replying to that card
                if (next.visualState == IslandVisualState.EXPANDED && next.primary?.id == event.activityId) {
                    effects += IslandSideEffect.ScheduleAutoDismiss(event.activityId, 3_000L)
                } else {
                    return reduce(next, IslandEvent.Remove(event.activityId))
                }
            }

            IslandEvent.AutoCollapseExpired -> {
                if (next.visualState == IslandVisualState.EXPANDED && !next.isReplyFocused) {
                    return reduce(next, IslandEvent.Collapse)
                }
            }

            IslandEvent.DismissAnimationFinished -> {
                if (next.visualState == IslandVisualState.DISMISSING && next.activities.isEmpty()) {
                    next = next.copy(
                        primary = null,
                        secondary = null,
                        visualState = IslandVisualState.HIDDEN
                    )
                }
            }

            is IslandEvent.ScreenStateChanged -> {
                if (!event.isScreenOn) {
                    effects += IslandSideEffect.CancelAutoCollapse
                    effects += IslandSideEffect.CancelDismissFinish
                }
                next = recomputePresentation(
                    next.copy(
                        isScreenOn = event.isScreenOn,
                        isReplyFocused = if (!event.isScreenOn) false else next.isReplyFocused,
                        visualState = if (!event.isScreenOn) IslandVisualState.HIDDEN else next.visualState
                    )
                )
            }

            is IslandEvent.KeyguardStateChanged -> {
                next = recomputePresentation(
                    next.copy(
                        isKeyguardLocked = event.isLocked,
                        isReplyFocused = if (event.isLocked) false else next.isReplyFocused
                    )
                )
            }

            is IslandEvent.OrientationChanged -> {
                next = recomputePresentation(next.copy(isLandscape = event.isLandscape))
            }

            is IslandEvent.ReplyFocusChanged -> {
                if (event.isFocused) {
                    effects += IslandSideEffect.CancelAutoCollapse
                } else if (next.visualState == IslandVisualState.EXPANDED && next.config.autoCollapseMs > 0L) {
                    effects += IslandSideEffect.ScheduleAutoCollapse(next.config.autoCollapseMs)
                }
                next = next.copy(isReplyFocused = event.isFocused)
            }

            is IslandEvent.MemoryPressureChanged -> {
                next = next.copy(isLowMemory = event.isLowMemory)
            }

            is IslandEvent.ConfigUpdated -> {
                val filtered = sortActivities(
                    next.activities.filter { shouldAccept(it, event.config) },
                    event.config
                )
                val safeIdx = if (filtered.isEmpty()) 0 else next.activeIndex.coerceIn(0, filtered.lastIndex)
                next = recomputePresentation(
                    next.copy(
                        config = event.config,
                        activities = filtered,
                        activeIndex = safeIdx
                    )
                )
            }
        }

        return ReductionOutput(next, effects)
    }

    private fun shouldAccept(activity: IslandActivity, config: IslandConfig): Boolean {
        if (!config.isActivityTypeEnabled(activity.type)) return false
        return when (activity) {
            is IslandActivity.Notification -> config.isPackageAllowed(activity.packageName)
            else -> true
        }
    }

    private fun sortActivities(items: List<IslandActivity>, config: IslandConfig): List<IslandActivity> {
        val rankMap = config.priorityOrder
            .ifEmpty { ActivityType.entries.sortedBy { it.defaultRank } }
            .withIndex()
            .associate { (idx, type) -> type to idx }
        return items.sortedWith(
            compareBy<IslandActivity> { rankMap[it.type] ?: it.type.defaultRank }
                .thenByDescending { it.timestampMs }
        )
    }

    private fun recomputePresentation(state: IslandUiState): IslandUiState {
        if (!state.isScreenOn ||
            (state.isLandscape && state.config.hideInLandscape) ||
            (state.isKeyguardLocked && state.config.hideOnLockScreen)
        ) {
            return state.copy(
                visualState = IslandVisualState.HIDDEN,
                primary = state.activities.getOrNull(state.activeIndex),
                secondary = null
            )
        }

        if (state.activities.isEmpty()) {
            return if (state.visualState == IslandVisualState.DISMISSING) {
                state
            } else {
                state.copy(
                    primary = null,
                    secondary = null,
                    activeIndex = 0,
                    visualState = IslandVisualState.HIDDEN
                )
            }
        }

        val safeIdx = state.activeIndex.coerceIn(0, state.activities.lastIndex)
        val primary = state.activities[safeIdx]
        val secondary = if (state.activities.size >= 2) {
            state.activities.firstOrNull { it.id != primary.id }
        } else {
            null
        }

        val visual = when {
            state.visualState == IslandVisualState.EXPANDED -> IslandVisualState.EXPANDED
            secondary != null -> IslandVisualState.MINIMAL
            else -> IslandVisualState.COMPACT
        }

        return state.copy(
            primary = primary,
            secondary = secondary,
            activeIndex = safeIdx,
            visualState = visual
        )
    }
}
