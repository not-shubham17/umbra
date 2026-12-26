package io.github.notshubham17.umbra.util

object TimeUtils {

    fun formatDuration(ms: Long): String {
        val totalSeconds = (ms / 1_000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }

    /**
     * Computes live countdown remaining using `elapsedRealtime` (never drifts when wall clock changes).
     */
    fun remainingCountdownMs(deadlineElapsedMs: Long, nowElapsedMs: Long): Long =
        (deadlineElapsedMs - nowElapsedMs).coerceAtLeast(0L)

    /**
     * Computes live stopwatch elapsed duration using `elapsedRealtime`.
     */
    fun stopwatchElapsedMs(startedElapsedMs: Long, nowElapsedMs: Long): Long =
        (nowElapsedMs - startedElapsedMs).coerceAtLeast(0L)

    /**
     * Extrapolates MediaSession playback position using `lastPositionUpdateTime` + `playbackSpeed`.
     */
    fun extrapolateMediaPositionMs(
        positionMs: Long,
        durationMs: Long,
        lastUpdateElapsedMs: Long,
        nowElapsedMs: Long,
        isPlaying: Boolean,
        playbackSpeed: Float
    ): Long {
        if (!isPlaying) return positionMs.coerceAtLeast(0L)
        val elapsedDelta = (nowElapsedMs - lastUpdateElapsedMs).coerceAtLeast(0L)
        val estimated = positionMs + (elapsedDelta * playbackSpeed).toLong()
        return if (durationMs > 0L) {
            estimated.coerceIn(0L, durationMs)
        } else {
            estimated.coerceAtLeast(0L)
        }
    }
}
