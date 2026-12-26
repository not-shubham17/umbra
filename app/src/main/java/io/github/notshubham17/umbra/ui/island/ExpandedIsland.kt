package io.github.notshubham17.umbra.ui.island

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.notshubham17.umbra.core.ActivityAction
import io.github.notshubham17.umbra.core.IslandActivity
import io.github.notshubham17.umbra.core.IslandUiState
import io.github.notshubham17.umbra.ui.theme.UmbraPalette
import io.github.notshubham17.umbra.util.TimeUtils
import kotlinx.coroutines.delay

data class IslandInteractionCallbacks(
    val onOpenActivity: (IslandActivity) -> Unit = {},
    val onPlayPause: () -> Unit = {},
    val onSkipNext: () -> Unit = {},
    val onSkipPrevious: () -> Unit = {},
    val onSeekTo: (Long) -> Unit = {},
    val onTriggerAction: (IslandActivity, ActivityAction) -> Unit = { _, _ -> },
    val onSendReply: (IslandActivity.Notification, String) -> Unit = { _, _ -> },
    val onReplyFocusChanged: (Boolean) -> Unit = {},
    val onDismiss: (IslandActivity) -> Unit = {}
)

@Composable
fun ExpandedIsland(
    activity: IslandActivity,
    state: IslandUiState,
    maxWidthDp: Dp,
    artworkProvider: (String?) -> Bitmap?,
    appIconProvider: (String) -> Bitmap?,
    callbacks: IslandInteractionCallbacks
) {
    val cfg = state.config
    val textColor = Color(cfg.primaryTextColorArgb)
    val accent = Color(cfg.accentColorArgb)

    Column(
        modifier = Modifier
            .widthIn(min = 280.dp, max = maxWidthDp)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        when (activity) {
            is IslandActivity.Music -> ExpandedMusicPanel(activity, state, textColor, accent, artworkProvider, appIconProvider, callbacks)
            is IslandActivity.Notification -> ExpandedNotificationPanel(activity, state, textColor, appIconProvider, callbacks)
            is IslandActivity.Call -> ExpandedCallPanel(activity, state, textColor, callbacks)
            is IslandActivity.Timer -> ExpandedTimerPanel(activity, state, textColor, callbacks)
            is IslandActivity.Battery -> ExpandedBatteryPanel(activity, textColor)
            is IslandActivity.Navigation -> ExpandedNavigationPanel(activity, textColor, callbacks)
            is IslandActivity.Recording -> ExpandedRecordingPanel(activity, state, textColor, callbacks)
            is IslandActivity.MiscLiveEvent -> ExpandedMiscPanel(activity, textColor, appIconProvider, callbacks)
        }

        // Minimal activity switcher indicator dots when 2+ activities exist
        if (state.activities.size > 1) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.activities.take(6).forEachIndexed { idx, _ ->
                    val selected = idx == state.activeIndex
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = if (selected) 14.dp else 5.dp, height = 5.dp)
                            .clip(CircleShape)
                            .background(if (selected) textColor else UmbraPalette.TextMuted)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedMusicPanel(
    item: IslandActivity.Music,
    state: IslandUiState,
    textColor: Color,
    accent: Color,
    artworkProvider: (String?) -> Bitmap?,
    appIconProvider: (String) -> Bitmap?,
    callbacks: IslandInteractionCallbacks
) {
    val artSize = (48f * state.config.artworkScale).coerceIn(38f, 60f).dp
    val scale = state.config.textScale

    // Update seek position once per second ONLY while expanded, playing, and screen is on
    var posMs by remember(item.id, item.positionMs, item.lastPositionUpdateElapsedMs, item.isPlaying) {
        mutableLongStateOf(
            TimeUtils.extrapolateMediaPositionMs(
                item.positionMs,
                item.durationMs,
                item.lastPositionUpdateElapsedMs,
                SystemClock.elapsedRealtime(),
                item.isPlaying,
                item.playbackSpeed
            )
        )
    }
    LaunchedEffect(item.id, item.positionMs, item.isPlaying, state.isScreenOn) {
        if (item.isPlaying && state.isScreenOn && item.durationMs > 0L) {
            while (true) {
                delay(1_000L)
                posMs = TimeUtils.extrapolateMediaPositionMs(
                    item.positionMs,
                    item.durationMs,
                    item.lastPositionUpdateElapsedMs,
                    SystemClock.elapsedRealtime(),
                    true,
                    item.playbackSpeed
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { callbacks.onOpenActivity(item) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        val art = remember(item.artworkKey) { artworkProvider(item.artworkKey) }
        val icon = remember(item.packageName) { appIconProvider(item.packageName) }
        SmallVisualBadge(art ?: icon, item.title.firstOrNull()?.toString() ?: "♪", accent, artSize, isCircle = false)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = textColor,
                fontSize = (15f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(item.artist.takeIf { it.isNotBlank() }, item.album.takeIf { it.isNotBlank() })
                    .joinToString(" · ")
                    .ifBlank { item.appLabel },
                color = UmbraPalette.TextSecondary,
                fontSize = (12.5f * scale).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        MusicWaveform(item.isPlaying, state.shouldAnimateContinuous, textColor, barCount = 5)
    }

    if (item.durationMs > 0L) {
        Spacer(Modifier.height(10.dp))
        val fraction = (posMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
        if (item.canSeek) {
            Slider(
                value = fraction,
                onValueChange = { posMs = (it * item.durationMs).toLong() },
                onValueChangeFinished = { callbacks.onSeekTo(posMs) },
                colors = SliderDefaults.colors(
                    thumbColor = textColor,
                    activeTrackColor = textColor,
                    inactiveTrackColor = Color(0x38FFFFFF)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            )
        } else {
            LinearProgressIndicator(
                progress = { fraction },
                color = textColor,
                trackColor = Color(0x38FFFFFF),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(TimeUtils.formatDuration(posMs), color = UmbraPalette.TextMuted, fontSize = 10.sp)
            Text("-${TimeUtils.formatDuration((item.durationMs - posMs).coerceAtLeast(0L))}", color = UmbraPalette.TextMuted, fontSize = 10.sp)
        }
    }

    Spacer(Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(enabled = item.canSkipPrevious) { callbacks.onSkipPrevious() },
            contentAlignment = Alignment.Center
        ) {
            PrevGlyph(if (item.canSkipPrevious) textColor else UmbraPalette.TextMuted, size = 20.dp)
        }
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0x26FFFFFF))
                .clickable { callbacks.onPlayPause() },
            contentAlignment = Alignment.Center
        ) {
            if (item.isPlaying) PauseGlyph(textColor, size = 20.dp) else PlayGlyph(textColor, size = 20.dp)
        }
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(enabled = item.canSkipNext) { callbacks.onSkipNext() },
            contentAlignment = Alignment.Center
        ) {
            NextGlyph(if (item.canSkipNext) textColor else UmbraPalette.TextMuted, size = 20.dp)
        }
    }
}

@Composable
private fun ExpandedNotificationPanel(
    item: IslandActivity.Notification,
    state: IslandUiState,
    textColor: Color,
    appIconProvider: (String) -> Bitmap?,
    callbacks: IslandInteractionCallbacks
) {
    val scale = state.config.textScale
    val hideBody = item.isSensitiveRedacted || (state.shouldRedactPreviews && item.isPrivateOnLockScreen)
    var replyOpen by remember(item.id) { mutableStateOf(false) }
    var replyText by remember(item.id) { mutableStateOf("") }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { callbacks.onOpenActivity(item) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = remember(item.packageName) { appIconProvider(item.packageName) }
        SmallVisualBadge(icon, item.appLabel.firstOrNull()?.toString() ?: "•", Color.White, 38.dp, isCircle = true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.appLabel.uppercase(), color = UmbraPalette.TextMuted, fontSize = 10.sp, letterSpacing = 0.7.sp)
                item.categoryLabel?.let {
                    Spacer(Modifier.width(6.dp))
                    Text(it, color = UmbraPalette.TextSecondary, fontSize = 10.sp)
                }
                if (item.messageCount > 1) {
                    Spacer(Modifier.width(6.dp))
                    Text("${item.messageCount} msgs", color = UmbraPalette.LiveGreen, fontSize = 10.sp)
                }
            }
            Text(
                text = if (hideBody && item.isSensitiveRedacted) "Sensitive notification" else item.title,
                color = textColor,
                fontSize = (14.5f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.preview.isNotBlank() || hideBody) {
                Text(
                    text = if (hideBody) "Preview hidden — tap to open" else item.preview,
                    color = UmbraPalette.TextSecondary,
                    fontSize = (12.5f * scale).sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    if (replyOpen && item.canReply && !hideBody) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0x26FFFFFF))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = replyText,
                onValueChange = { replyText = it },
                textStyle = TextStyle(color = textColor, fontSize = 13.sp),
                cursorBrush = SolidColor(textColor),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { callbacks.onReplyFocusChanged(it.isFocused) },
                decorationBox = { inner ->
                    if (replyText.isEmpty()) Text("Reply…", color = UmbraPalette.TextMuted, fontSize = 13.sp)
                    inner()
                }
            )
            Spacer(Modifier.width(8.dp))
            IslandButton("Send", primary = true) {
                val trimmed = replyText.trim()
                if (trimmed.isNotEmpty()) {
                    callbacks.onSendReply(item, trimmed)
                    replyText = ""
                    replyOpen = false
                    callbacks.onReplyFocusChanged(false)
                }
            }
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (item.canReply && !hideBody && !state.isKeyguardLocked) {
                IslandButton("Reply", primary = true) { replyOpen = true }
            }
            item.actions.take(2).forEach { act ->
                IslandButton(act.label) { callbacks.onTriggerAction(item, act) }
            }
            Spacer(Modifier.weight(1f))
            if (item.isDismissible) {
                IslandButton("Dismiss") { callbacks.onDismiss(item) }
            }
        }
    }
}

@Composable
private fun ExpandedCallPanel(
    item: IslandActivity.Call,
    state: IslandUiState,
    textColor: Color,
    callbacks: IslandInteractionCallbacks
) {
    var elapsedMs by remember(item.id, item.startedElapsedMs) { mutableLongStateOf(0L) }
    LaunchedEffect(item.id, item.startedElapsedMs, state.isScreenOn) {
        val start = item.startedElapsedMs
        if (start != null && state.isScreenOn) {
            while (true) {
                elapsedMs = TimeUtils.stopwatchElapsedMs(start, SystemClock.elapsedRealtime())
                delay(1_000L)
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { callbacks.onOpenActivity(item) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(UmbraPalette.LiveGreen.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            PhoneGlyph(UmbraPalette.LiveGreen, size = 18.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = if (item.isIncoming) "INCOMING CALL" else "ONGOING CALL",
                color = UmbraPalette.LiveGreen,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp
            )
            Text(item.callerName, color = textColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(
                text = if (item.startedElapsedMs != null) TimeUtils.formatDuration(elapsedMs) else item.statusText,
                color = UmbraPalette.TextSecondary,
                fontSize = 12.sp
            )
        }
    }

    if (item.actions.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item.actions.take(2).forEach { act ->
                val bg = if (act.isDestructive) UmbraPalette.AlertRed else UmbraPalette.LiveGreen
                IslandButton(act.label, background = bg, foreground = Color.White) {
                    callbacks.onTriggerAction(item, act)
                }
            }
        }
    }
}

@Composable
private fun ExpandedTimerPanel(
    item: IslandActivity.Timer,
    state: IslandUiState,
    textColor: Color,
    callbacks: IslandInteractionCallbacks
) {
    var displayMs by remember(item.id, item.referenceElapsedMs, item.isPaused) {
        mutableLongStateOf(item.snapshotDurationMs)
    }
    LaunchedEffect(item.id, item.referenceElapsedMs, item.isPaused, state.isScreenOn) {
        if (!item.isPaused && state.isScreenOn) {
            while (true) {
                val now = SystemClock.elapsedRealtime()
                displayMs = if (item.isCountdown) {
                    TimeUtils.remainingCountdownMs(item.referenceElapsedMs, now)
                } else {
                    TimeUtils.stopwatchElapsedMs(item.referenceElapsedMs, now)
                }
                delay(1_000L)
            }
        }
    }

    val tint = if (item.isNearingEnd) UmbraPalette.AlertRed else UmbraPalette.TimerOrange
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { callbacks.onOpenActivity(item) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TimerGlyph(tint, size = 20.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(if (item.isCountdown) "TIMER" else "STOPWATCH", color = tint, fontSize = 10.sp, letterSpacing = 0.8.sp)
                Text(item.label, color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
        Text(TimeUtils.formatDuration(displayMs), color = tint, fontSize = 26.sp, fontWeight = FontWeight.Light)
    }

    if (item.actions.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item.actions.take(2).forEach { act ->
                IslandButton(act.label) { callbacks.onTriggerAction(item, act) }
            }
        }
    }
}

@Composable
private fun ExpandedBatteryPanel(item: IslandActivity.Battery, textColor: Color) {
    val tint = when {
        item.isCharging || item.isFull -> UmbraPalette.LiveGreen
        item.isLow -> UmbraPalette.AlertRed
        else -> UmbraPalette.TextSecondary
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = when {
                    item.isCharging -> "CHARGING"
                    item.isFull -> "CHARGED"
                    item.isLow -> "LOW BATTERY"
                    else -> "UNPLUGGED"
                },
                color = tint,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp
            )
            val subtitle = when {
                item.estimatedWatts != null -> "${item.estimatedWatts.toInt()}W input reported"
                item.isCharging -> "Power connected"
                item.isLow -> "Connect charger soon"
                item.isFull -> "Battery full"
                else -> "On battery"
            }
            Text(subtitle, color = UmbraPalette.TextSecondary, fontSize = 13.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${item.percentage}%", color = textColor, fontSize = 24.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.width(8.dp))
            BatteryGlyph(item.percentage, item.isCharging, tint, size = 22.dp)
        }
    }
}

@Composable
private fun ExpandedNavigationPanel(
    item: IslandActivity.Navigation,
    textColor: Color,
    callbacks: IslandInteractionCallbacks
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { callbacks.onOpenActivity(item) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(UmbraPalette.NavBlue.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            TurnArrowGlyph(item.direction, UmbraPalette.NavBlue, size = 22.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.distanceText, color = textColor, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(item.instruction, color = UmbraPalette.TextSecondary, fontSize = 12.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        item.etaText?.let {
            Text(it, color = UmbraPalette.LiveGreen, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ExpandedRecordingPanel(
    item: IslandActivity.Recording,
    state: IslandUiState,
    textColor: Color,
    callbacks: IslandInteractionCallbacks
) {
    var elapsedMs by remember(item.id, item.startedElapsedMs) { mutableLongStateOf(0L) }
    LaunchedEffect(item.id, item.startedElapsedMs, state.isScreenOn) {
        val start = item.startedElapsedMs
        if (start != null && state.isScreenOn) {
            while (true) {
                elapsedMs = TimeUtils.stopwatchElapsedMs(start, SystemClock.elapsedRealtime())
                delay(1_000L)
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { callbacks.onOpenActivity(item) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RecordingGlyph(UmbraPalette.AlertRed, size = 18.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(if (item.isScreenRecording) "SCREEN RECORDING" else "VOICE RECORDING", color = UmbraPalette.AlertRed, fontSize = 10.sp)
                Text(item.statusText, color = textColor, fontSize = 14.sp)
            }
        }
        if (item.startedElapsedMs != null) {
            Text(TimeUtils.formatDuration(elapsedMs), color = textColor, fontSize = 20.sp, fontWeight = FontWeight.Light)
        }
    }
    if (item.actions.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item.actions.take(2).forEach { act ->
                IslandButton(act.label) { callbacks.onTriggerAction(item, act) }
            }
        }
    }
}

@Composable
private fun ExpandedMiscPanel(
    item: IslandActivity.MiscLiveEvent,
    textColor: Color,
    appIconProvider: (String) -> Bitmap?,
    callbacks: IslandInteractionCallbacks
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { callbacks.onOpenActivity(item) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = remember(item.packageName) { appIconProvider(item.packageName) }
        SmallVisualBadge(icon, item.appLabel.firstOrNull()?.toString() ?: "•", Color.White, 36.dp, true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.tag, color = UmbraPalette.TextMuted, fontSize = 10.sp, letterSpacing = 0.8.sp)
            Text(item.title, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            if (item.subtitle.isNotBlank()) {
                Text(item.subtitle, color = UmbraPalette.TextSecondary, fontSize = 12.sp, maxLines = 2)
            }
        }
    }
}

@Composable
private fun IslandButton(
    label: String,
    primary: Boolean = false,
    background: Color = if (primary) Color.White else Color(0x28FFFFFF),
    foreground: Color = if (primary) Color.Black else Color.White,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = foreground, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}
