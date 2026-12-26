package io.github.notshubham17.umbra.ui.island

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.notshubham17.umbra.core.IslandActivity
import io.github.notshubham17.umbra.core.IslandUiState
import io.github.notshubham17.umbra.ui.theme.UmbraPalette

/**
 * Apple-style minimal dual-activity indicator rendered when 2+ activities coexist.
 * The primary pill hugs the camera cutout; the secondary mini circle sits beside it.
 */
@Composable
fun MinimalIsland(
    primary: IslandActivity,
    secondary: IslandActivity,
    state: IslandUiState,
    artworkProvider: (String?) -> Bitmap?,
    appIconProvider: (String) -> Bitmap?,
    onSwitchToSecondary: () -> Unit
) {
    val cfg = state.config
    val bgColor = Color(cfg.backgroundColorArgb)
    val bubbleSize = cfg.compactHeightDp.dp.coerceIn(30f.dp, 42f.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(bgColor)
        ) {
            CompactIsland(
                activity = primary,
                state = state,
                artworkProvider = artworkProvider,
                appIconProvider = appIconProvider
            )
        }

        Box(
            modifier = Modifier
                .size(bubbleSize)
                .clip(CircleShape)
                .background(bgColor)
                .clickable(onClick = onSwitchToSecondary),
            contentAlignment = Alignment.Center
        ) {
            MinimalActivityIcon(secondary, state, artworkProvider, appIconProvider)
        }
    }
}

@Composable
private fun MinimalActivityIcon(
    activity: IslandActivity,
    state: IslandUiState,
    artworkProvider: (String?) -> Bitmap?,
    appIconProvider: (String) -> Bitmap?
) {
    when (activity) {
        is IslandActivity.Music -> MusicWaveform(
            isPlaying = activity.isPlaying,
            animate = state.shouldAnimateContinuous,
            color = Color(state.config.primaryTextColorArgb),
            barCount = 3,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        is IslandActivity.Call -> PhoneGlyph(UmbraPalette.LiveGreen, size = 15.dp)
        is IslandActivity.Timer -> TimerGlyph(
            color = if (activity.isNearingEnd) UmbraPalette.AlertRed else UmbraPalette.TimerOrange,
            size = 15.dp
        )
        is IslandActivity.Recording -> RecordingGlyph(UmbraPalette.AlertRed, size = 12.dp)
        is IslandActivity.Navigation -> TurnArrowGlyph(activity.direction, UmbraPalette.NavBlue, size = 15.dp)
        is IslandActivity.Battery -> BatteryGlyph(
            activity.percentage,
            activity.isCharging,
            if (activity.isLow) UmbraPalette.AlertRed else UmbraPalette.LiveGreen,
            size = 12.dp
        )
        else -> {
            val icon = remember(activity.packageName) { appIconProvider(activity.packageName) }
            SmallVisualBadge(
                bitmap = icon,
                fallbackLetter = activity.packageName.substringAfterLast('.').firstOrNull()?.uppercase() ?: "•",
                tint = Color(state.config.accentColorArgb),
                size = 20.dp,
                isCircle = true
            )
        }
    }
}
