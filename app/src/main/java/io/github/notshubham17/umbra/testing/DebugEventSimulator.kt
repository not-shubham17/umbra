package io.github.notshubham17.umbra.testing

import android.os.SystemClock
import io.github.notshubham17.umbra.core.ActivityAction
import io.github.notshubham17.umbra.core.IslandActivity
import io.github.notshubham17.umbra.core.TurnDirection

/**
 * Clean built-in event simulator for calibrating & testing every Dynamic Island state
 * safely inside Settings or against the real overlay without waiting for external events.
 */
object DebugEventSimulator {

    fun music(isPlaying: Boolean = true): IslandActivity.Music = IslandActivity.Music(
        id = "sim:music",
        packageName = "com.spotify.music",
        appLabel = "Spotify",
        title = "Obsidian Echoes",
        artist = "Umbra Audio",
        album = "Nothing Sessions",
        isPlaying = isPlaying,
        positionMs = 68_000L,
        durationMs = 214_000L,
        lastPositionUpdateElapsedMs = SystemClock.elapsedRealtime(),
        canSeek = true,
        canSkipNext = true,
        canSkipPrevious = true,
        timestampMs = System.currentTimeMillis()
    )

    fun notification(): IslandActivity.Notification = IslandActivity.Notification(
        id = "sim:notif",
        packageName = "com.whatsapp",
        appLabel = "WhatsApp",
        sender = "Aarav",
        title = "Aarav",
        preview = "Check how seamless the capsule sits around the Phone (4a) cutout.",
        categoryLabel = "Message",
        canReply = true,
        replyActionId = "sim:reply",
        actions = listOf(ActivityAction("sim:mark_read", "Mark Read")),
        messageCount = 2,
        timestampMs = System.currentTimeMillis()
    )

    fun incomingCall(): IslandActivity.Call = IslandActivity.Call(
        id = "sim:call",
        packageName = "com.google.android.dialer",
        appLabel = "Phone",
        callerName = "Maya Kapoor",
        statusText = "Incoming call",
        isIncoming = true,
        actions = listOf(
            ActivityAction("sim:decline", "Decline", isDestructive = true),
            ActivityAction("sim:answer", "Answer")
        ),
        timestampMs = System.currentTimeMillis()
    )

    fun timer(): IslandActivity.Timer {
        val now = SystemClock.elapsedRealtime()
        return IslandActivity.Timer(
            id = "sim:timer",
            packageName = "com.google.android.deskclock",
            label = "Pour Over",
            isCountdown = true,
            referenceElapsedMs = now + 185_000L,
            snapshotDurationMs = 185_000L,
            actions = listOf(ActivityAction("sim:pause", "Pause")),
            timestampMs = System.currentTimeMillis()
        )
    }

    fun charging(): IslandActivity.Battery = IslandActivity.Battery(
        id = "sim:battery",
        percentage = 74,
        isCharging = true,
        estimatedWatts = null, // Never fabricate wattage in simulator either
        timestampMs = System.currentTimeMillis()
    )

    fun navigation(): IslandActivity.Navigation = IslandActivity.Navigation(
        id = "sim:nav",
        packageName = "com.google.android.apps.maps",
        appLabel = "Maps",
        instruction = "Turn right onto Residency Rd",
        distanceText = "250 m",
        etaText = "9 min",
        direction = TurnDirection.RIGHT,
        isUrgentTurn = true,
        timestampMs = System.currentTimeMillis()
    )

    fun recording(): IslandActivity.Recording = IslandActivity.Recording(
        id = "sim:rec",
        packageName = "com.nothing.soundrecorder",
        appLabel = "Recorder",
        isScreenRecording = false,
        startedElapsedMs = SystemClock.elapsedRealtime() - 42_000L,
        statusText = "Recording voice memo",
        actions = listOf(ActivityAction("sim:rec_stop", "Stop")),
        timestampMs = System.currentTimeMillis()
    )
}
