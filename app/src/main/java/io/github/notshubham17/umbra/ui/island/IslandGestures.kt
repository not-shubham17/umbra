package io.github.notshubham17.umbra.ui.island

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import io.github.notshubham17.umbra.core.IslandConfig
import kotlin.math.abs

/**
 * Unified Dynamic Island gesture recognizer:
 * - Single tap -> open source app / activity
 * - Long press -> expand panel (when enabled)
 * - Swipe down -> expand
 * - Swipe up -> collapse (when expanded) or dismiss (when compact/minimal)
 * - Horizontal swipe -> switch between simultaneous activities
 */
fun Modifier.islandGestures(
    config: IslandConfig,
    isExpanded: Boolean,
    hasMultipleActivities: Boolean,
    view: View?,
    onSingleTap: () -> Unit,
    onLongPressExpand: () -> Unit,
    onSwipeDownExpand: () -> Unit,
    onSwipeUpCollapseOrDismiss: () -> Unit,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit
): Modifier {
    val haptic: () -> Unit = {
        if (config.enableHaptics && view != null) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        }
    }

    return this
        .pointerInput(config.enableLongPressExpand, config.enableHaptics) {
            detectTapGestures(
                onTap = {
                    haptic()
                    onSingleTap()
                },
                onLongPress = {
                    if (config.enableLongPressExpand) {
                        haptic()
                        onLongPressExpand()
                    }
                }
            )
        }
        .then(
            if (!config.enableGestures) {
                Modifier
            } else {
                Modifier.pointerInput(isExpanded, hasMultipleActivities, config.enableHaptics) {
                    var totalX = 0f
                    var totalY = 0f
                    detectDragGestures(
                        onDragStart = {
                            totalX = 0f
                            totalY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalX += dragAmount.x
                            totalY += dragAmount.y
                        },
                        onDragEnd = {
                            val threshold = 42f
                            if (abs(totalX) > abs(totalY) && abs(totalX) > threshold) {
                                haptic()
                                if (hasMultipleActivities) {
                                    if (totalX < 0f) onSwipeNext() else onSwipePrevious()
                                } else if (totalX < 0f) {
                                    onSwipeUpCollapseOrDismiss()
                                }
                            } else if (abs(totalY) > threshold) {
                                haptic()
                                if (totalY > 0f) {
                                    onSwipeDownExpand()
                                } else {
                                    onSwipeUpCollapseOrDismiss()
                                }
                            }
                        }
                    )
                }
            }
        )
}
