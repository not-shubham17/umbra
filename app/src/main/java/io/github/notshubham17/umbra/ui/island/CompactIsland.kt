package io.github.notshubham17.umbra.ui.island

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.notshubham17.umbra.core.IslandActivity
import io.github.notshubham17.umbra.core.IslandUiState
import io.github.notshubham17.umbra.ui.theme.UmbraPalette
import io.github.notshubham17.umbra.util.TimeUtils
import kotlinx.coroutines.delay

/**
 * Compact Apple-inspired capsule wrapping cleanly around the centered front-camera cutout.
 * Leading slot sits LEFT of the camera hole; trailing slot sits RIGHT of the camera hole.
 */
@Composable
fun CompactIsland(
    activity: IslandActivity,
    state: IslandUiState,
    artworkProvider: (String?) -> Bitmap?,
    appIconProvider: (String) -> Bitmap?
) {
    val cfg = state.config
    val textColor = Color(cfg.primaryTextColorArgb)
    val accent = Color(cfg.accentColorArgb)
    val iconSize = (19f * cfg.iconScale).coerceIn(15f, 24f).dp
    val artSize = (20f * cfg.artworkScale).coerceIn(16f, 26f).dp
    val fontSize = (11.5f * cfg.textScale).coerceIn(10f, 14f).sp

    Row(
        modifier = Modifier
            .widthIn(min = cfg.compactWidthDp.dp, max = (cfg.compactWidthDp + 90f).coerceAtMost(236f).dp)
            .height(cfg.compactHeightDp.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        when (activity) {
            is IslandActivity.Music -> {
                val art = remember(activity.artworkKey) { artworkProvider(activity.artworkKey) }
                val icon = remember(activity.packageName) { appIconProvider(activity.packageName) }
                SmallVisualBadge(
                    bitmap = art ?: icon,
                    fallbackLetter = activity.appLabel.firstOrNull()?.toString() ?: "♪",
                    tint = accent,
                    size = artSize,
                    isCircle = false
                )
                // Clean black spacer keeping the center camera cutout unobstructed
                Spacer(Modifier.width(34.dp))
                MusicWaveform(
                    isPlaying = activity.isPlaying,
                    animate = state.shouldAnimateContinuous,
                    color = textColor,
                    barCount = 4
                )
            }

            is IslandActivity.Notification -> {
                val icon = remember(activity.packageName) { appIconProvider(activity.packageName) }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                    SmallVisualBadge(icon, activity.appLabel.firstOrNull()?.toString() ?: "•", accent, iconSize, true)
                    Spacer(Modifier.width(6.dp))
                    val label = if (state.shouldRedactPreviews || activity.isSensitiveRedacted) {
                        activity.appLabel
                    } else {
                        activity.sender ?: activity.title
                    }
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = fontSize,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (activity.isSensitiveRedacted) UmbraPalette.WarningAmber else UmbraPalette.LiveGreen)
                )
            }

            is IslandActivity.Call -> {
                PhoneGlyph(
                    color = if (activity.isIncoming) UmbraPalette.LiveGreen else UmbraPalette.LiveGreen,
                    size = iconSize
                )
                Spacer(Modifier.width(26.dp))
                Text(
                    text = if (activity.isIncoming) "Call" else activity.callerName.take(10),
                    color = if (activity.isIncoming) UmbraPalette.LiveGreen else textColor,
                    fontSize = fontSize,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            is IslandActivity.Timer -> {
                var liveMs by remember(activity.id, activity.referenceElapsedMs, activity.isPaused) {
                    mutableLongStateOf(activity.snapshotDurationMs)
                }
                LaunchedEffect(activity.id, activity.referenceElapsedMs, activity.isPaused, state.isScreenOn) {
                    if (!activity.isPaused && state.isScreenOn) {
                        while (true) {
                            val now = android.os.SystemClock.elapsedRealtime()
                            liveMs = if (activity.isCountdown) {
                                TimeUtils.remainingCountdownMs(activity.referenceElapsedMs, now)
                            } else {
                                TimeUtils.stopwatchElapsedMs(activity.referenceElapsedMs, now)
                            }
                            delay(1_000L)
                        }
                    }
                }
                TimerGlyph(color = if (activity.isNearingEnd) UmbraPalette.AlertRed else UmbraPalette.TimerOrange, size = iconSize * 0.85f)
                Spacer(Modifier.width(28.dp))
                Text(
                    text = TimeUtils.formatDuration(liveMs),
                    color = if (activity.isNearingEnd) UmbraPalette.AlertRed else UmbraPalette.TimerOrange,
                    fontSize = fontSize,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            is IslandActivity.Battery -> {
                val tint = when {
                    activity.isCharging -> UmbraPalette.LiveGreen
                    activity.isLow -> UmbraPalette.AlertRed
                    activity.isFull -> UmbraPalette.LiveGreen
                    else -> UmbraPalette.TextSecondary
                }
                Text(
                    text = when {
                        activity.isCharging -> "Charging"
                        activity.isLow -> "Low"
                        activity.isFull -> "Full"
                        else -> "Unplugged"
                    },
                    color = UmbraPalette.TextSecondary,
                    fontSize = (fontSize.value - 0.5f).sp,
                    maxLines = 1
                )
                Spacer(Modifier.width(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${activity.percentage}%",
                        color = tint,
                        fontSize = fontSize,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(4.dp))
                    BatteryGlyph(activity.percentage, activity.isCharging, tint, size = iconSize * 0.85f)
                }
            }

            is IslandActivity.Navigation -> {
                TurnArrowGlyph(activity.direction, UmbraPalette.NavBlue, size = iconSize * 0.9f)
                Spacer(Modifier.width(28.dp))
                Text(
                    text = activity.distanceText,
                    color = textColor,
                    fontSize = fontSize,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            is IslandActivity.Recording -> {
                RecordingGlyph(UmbraPalette.AlertRed, size = iconSize * 0.72f)
                Spacer(Modifier.width(28.dp))
                Text(
                    text = if (activity.isScreenRecording) "SCR" else "REC",
                    color = UmbraPalette.AlertRed,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            is IslandActivity.MiscLiveEvent -> {
                val icon = remember(activity.packageName) { appIconProvider(activity.packageName) }
                SmallVisualBadge(icon, activity.appLabel.firstOrNull()?.toString() ?: "•", accent, iconSize, true)
                Spacer(Modifier.width(24.dp))
                Text(
                    text = activity.tag.lowercase().replaceFirstChar { it.uppercase() },
                    color = textColor,
                    fontSize = fontSize,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun SmallVisualBadge(
    bitmap: Bitmap?,
    fallbackLetter: String,
    tint: Color,
    size: androidx.compose.ui.unit.Dp,
    isCircle: Boolean
) {
    val shape = if (isCircle) CircleShape else RoundedCornerShape(size * 0.28f)
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(shape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(tint.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = fallbackLetter,
                color = tint,
                fontSize = (size.value * 0.52f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
