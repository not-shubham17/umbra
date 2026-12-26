package io.github.notshubham17.umbra.ui.island

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.notshubham17.umbra.core.IslandActivity
import io.github.notshubham17.umbra.core.IslandUiState
import io.github.notshubham17.umbra.core.IslandVisualState

/**
 * Master 5-state Dynamic Island composable:
 * HIDDEN | COMPACT | MINIMAL | EXPANDED | DISMISSING
 *
 * Pure #000000 continuous capsule with zero unnecessary borders or shadows.
 */
@Composable
fun DynamicIsland(
    state: IslandUiState,
    expandedMaxWidthDp: Dp,
    artworkProvider: (String?) -> Bitmap?,
    appIconProvider: (String) -> Bitmap?,
    callbacks: IslandInteractionCallbacks,
    onRequestExpand: () -> Unit,
    onRequestCollapse: () -> Unit,
    onRequestNext: () -> Unit,
    onRequestPrevious: () -> Unit,
    onRequestDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.visualState == IslandVisualState.HIDDEN) return

    val cfg = state.config
    val view = LocalView.current
    val isExpanded = state.visualState == IslandVisualState.EXPANDED
    val isDismissing = state.visualState == IslandVisualState.DISMISSING
    val bgColor = Color(cfg.backgroundColorArgb)

    val sizeSpec = IslandAnimations.sizeSpec(cfg, state.isLowMemory)
    val fadeSpec = IslandAnimations.fadeSpec(cfg, state.isLowMemory)

    val exitScale by animateFloatAsState(
        targetValue = if (isDismissing) 0.55f else 1f,
        animationSpec = fadeSpec,
        label = "islandExitScale"
    )
    val exitAlpha by animateFloatAsState(
        targetValue = if (isDismissing) 0f else 1f,
        animationSpec = fadeSpec,
        label = "islandExitAlpha"
    )

    val cornerRadius = if (isExpanded) {
        (cfg.cornerRadiusDp + 4f).coerceIn(22f, 36f).dp
    } else {
        cfg.cornerRadiusDp.coerceIn(16f, 32f).dp
    }

    val gestureMod = Modifier.islandGestures(
        config = cfg,
        isExpanded = isExpanded,
        hasMultipleActivities = state.activities.size > 1,
        view = view,
        onSingleTap = {
            state.primary?.let { callbacks.onOpenActivity(it) }
        },
        onLongPressExpand = {
            if (!isExpanded) onRequestExpand() else onRequestCollapse()
        },
        onSwipeDownExpand = {
            if (!isExpanded) onRequestExpand()
        },
        onSwipeUpCollapseOrDismiss = {
            if (isExpanded) onRequestCollapse() else onRequestDismiss()
        },
        onSwipeNext = onRequestNext,
        onSwipePrevious = onRequestPrevious
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = exitScale
                scaleY = exitScale
                alpha = exitAlpha
            }
            .then(gestureMod),
        contentAlignment = Alignment.Center
    ) {
        val primary = state.primary
        val secondary = state.secondary

        when {
            isDismissing || primary == null -> {
                // Smoothly contract back into the punch-hole camera cutout before detach
                Box(
                    Modifier
                        .width(cfg.compactWidthDp.dp * 0.6f)
                        .height(cfg.compactHeightDp.dp * 0.85f)
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(bgColor)
                )
            }

            state.visualState == IslandVisualState.MINIMAL && secondary != null -> {
                MinimalIsland(
                    primary = primary,
                    secondary = secondary,
                    state = state,
                    artworkProvider = artworkProvider,
                    appIconProvider = appIconProvider,
                    onSwitchToSecondary = onRequestNext
                )
            }

            else -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(bgColor)
                        .animateContentSize(animationSpec = sizeSpec)
                ) {
                    AnimatedContent(
                        targetState = (state.visualState to primary.id),
                        transitionSpec = {
                            (fadeIn(fadeSpec) + scaleIn(initialScale = 0.94f, animationSpec = fadeSpec)) togetherWith
                                (fadeOut(fadeSpec) + scaleOut(targetScale = 0.96f, animationSpec = fadeSpec))
                        },
                        label = "islandContent"
                    ) { (mode, _) ->
                        val active: IslandActivity = state.primary ?: primary
                        if (mode == IslandVisualState.EXPANDED) {
                            ExpandedIsland(
                                activity = active,
                                state = state,
                                maxWidthDp = expandedMaxWidthDp,
                                artworkProvider = artworkProvider,
                                appIconProvider = appIconProvider,
                                callbacks = callbacks
                            )
                        } else {
                            CompactIsland(
                                activity = active,
                                state = state,
                                artworkProvider = artworkProvider,
                                appIconProvider = appIconProvider
                            )
                        }
                    }
                }
            }
        }
    }
}
