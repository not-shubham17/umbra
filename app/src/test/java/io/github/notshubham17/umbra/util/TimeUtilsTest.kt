package io.github.notshubham17.umbra.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeUtilsTest {

    @Test
    fun `formatDuration handles seconds minutes hours and negative values`() {
        assertEquals("00:00", TimeUtils.formatDuration(-5_000L))
        assertEquals("00:42", TimeUtils.formatDuration(42_000L))
        assertEquals("03:05", TimeUtils.formatDuration(185_000L))
        assertEquals("1:02:03", TimeUtils.formatDuration(3_723_000L))
    }

    @Test
    fun `media position extrapolates only while playing and clamps to duration`() {
        assertEquals(
            15_000L,
            TimeUtils.extrapolateMediaPositionMs(10_000L, 100_000L, 1_000L, 6_000L, isPlaying = true, playbackSpeed = 1f)
        )
        assertEquals(
            10_000L,
            TimeUtils.extrapolateMediaPositionMs(10_000L, 100_000L, 1_000L, 6_000L, isPlaying = false, playbackSpeed = 1f)
        )
        assertEquals(
            100_000L,
            TimeUtils.extrapolateMediaPositionMs(95_000L, 100_000L, 1_000L, 20_000L, isPlaying = true, playbackSpeed = 1f)
        )
    }
}
