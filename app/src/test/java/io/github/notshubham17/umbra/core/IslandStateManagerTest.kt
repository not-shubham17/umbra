package io.github.notshubham17.umbra.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandStateManagerTest {

    private fun enabledState(
        batteryMode: BatteryMode = BatteryMode.BALANCED,
        hideInLandscape: Boolean = false,
        hideOnLockScreen: Boolean = true
    ) = IslandUiState(
        config = IslandConfig(
            enabled = true,
            batteryMode = batteryMode,
            hideInLandscape = hideInLandscape,
            hideOnLockScreen = hideOnLockScreen
        )
    )

    private fun music(id: String = "music:spotify", ts: Long = 10L) = IslandActivity.Music(
        id = id,
        packageName = "com.spotify.music",
        appLabel = "Spotify",
        title = "Track",
        artist = "Artist",
        isPlaying = true,
        positionMs = 1_000L,
        durationMs = 120_000L,
        lastPositionUpdateElapsedMs = 1_000L,
        timestampMs = ts
    )

    private fun timer(id: String = "timer:1", urgent: Boolean = false, ts: Long = 20L) = IslandActivity.Timer(
        id = id,
        packageName = "com.google.android.deskclock",
        label = "Tea",
        isCountdown = true,
        referenceElapsedMs = 60_000L,
        snapshotDurationMs = 59_000L,
        isNearingEnd = urgent,
        timestampMs = ts
    )

    private fun incomingCall(ts: Long = 30L) = IslandActivity.Call(
        id = "call:1",
        packageName = "com.google.android.dialer",
        appLabel = "Phone",
        callerName = "Maya",
        statusText = "Incoming call",
        isIncoming = true,
        timestampMs = ts
    )

    private fun notif(id: String = "n:1", pkg: String = "com.whatsapp", ts: Long = 40L) = IslandActivity.Notification(
        id = id,
        packageName = pkg,
        appLabel = "WhatsApp",
        title = "Alice",
        preview = "Hey!",
        timestampMs = ts
    )

    @Test
    fun `idle state is HIDDEN and overlay stays detached`() {
        val state = enabledState()
        assertEquals(IslandVisualState.HIDDEN, state.visualState)
        assertFalse(state.shouldAttachOverlay)
    }

    @Test
    fun `single activity transitions HIDDEN to COMPACT and attaches overlay`() {
        val out = IslandStateReducer.reduce(enabledState(), IslandEvent.Upsert(music()))
        assertEquals(IslandVisualState.COMPACT, out.state.visualState)
        assertTrue(out.state.shouldAttachOverlay)
        assertEquals("music:spotify", out.state.primary?.id)
        assertNull(out.state.secondary)
    }

    @Test
    fun `two simultaneous activities enter MINIMAL mode and switch cleanly`() {
        val s1 = IslandStateReducer.reduce(enabledState(), IslandEvent.Upsert(music())).state
        val s2 = IslandStateReducer.reduce(s1, IslandEvent.Upsert(timer())).state
        assertEquals(IslandVisualState.MINIMAL, s2.visualState)
        // Music has higher default priority than non-urgent timer
        assertEquals("music:spotify", s2.primary?.id)
        assertEquals("timer:1", s2.secondary?.id)

        val switched = IslandStateReducer.reduce(s2, IslandEvent.NextActivity).state
        assertEquals("timer:1", switched.primary?.id)
        assertEquals("music:spotify", switched.secondary?.id)
    }

    @Test
    fun `incoming call overrides music and is non-dismissible`() {
        val s1 = IslandStateReducer.reduce(enabledState(), IslandEvent.Upsert(music())).state
        val s2 = IslandStateReducer.reduce(s1, IslandEvent.Upsert(incomingCall())).state
        assertEquals("call:1", s2.primary?.id)

        val attemptDismiss = IslandStateReducer.reduce(s2, IslandEvent.DismissActive)
        // Must remain active, never remove ongoing/incoming call
        assertTrue(attemptDismiss.state.activities.any { it.id == "call:1" })
        assertTrue(attemptDismiss.effects.none { it is IslandSideEffect.ActivityDismissed })
    }

    @Test
    fun `removing last activity enters DISMISSING then HIDDEN`() {
        val s1 = IslandStateReducer.reduce(enabledState(), IslandEvent.Upsert(music())).state
        val removing = IslandStateReducer.reduce(s1, IslandEvent.Remove("music:spotify"))
        assertEquals(IslandVisualState.DISMISSING, removing.state.visualState)
        assertTrue(removing.effects.any { it is IslandSideEffect.ScheduleDismissFinish })

        val finished = IslandStateReducer.reduce(removing.state, IslandEvent.DismissAnimationFinished).state
        assertEquals(IslandVisualState.HIDDEN, finished.visualState)
        assertFalse(finished.shouldAttachOverlay)
        assertNull(finished.primary)
    }

    @Test
    fun `expanded reply focus prevents auto-collapse until unfocused`() {
        val s1 = IslandStateReducer.reduce(enabledState(), IslandEvent.Upsert(notif())).state
        val expanded = IslandStateReducer.reduce(s1, IslandEvent.Expand).state
        val typing = IslandStateReducer.reduce(expanded, IslandEvent.ReplyFocusChanged(true))
        assertTrue(typing.effects.contains(IslandSideEffect.CancelAutoCollapse))

        val expiredDuringTyping = IslandStateReducer.reduce(typing.state, IslandEvent.AutoCollapseExpired).state
        assertEquals(IslandVisualState.EXPANDED, expiredDuringTyping.visualState)

        val unfocused = IslandStateReducer.reduce(typing.state, IslandEvent.ReplyFocusChanged(false))
        assertTrue(unfocused.effects.any { it is IslandSideEffect.ScheduleAutoCollapse })
    }

    @Test
    fun `continuous animation only enabled in PREMIUM_ANIMATION when screen on and not low memory`() {
        val balanced = IslandStateReducer.reduce(
            enabledState(batteryMode = BatteryMode.BALANCED),
            IslandEvent.Upsert(music())
        ).state
        assertFalse(balanced.shouldAnimateContinuous)

        val premium = IslandStateReducer.reduce(
            enabledState(batteryMode = BatteryMode.PREMIUM_ANIMATION),
            IslandEvent.Upsert(music())
        ).state
        assertTrue(premium.shouldAnimateContinuous)

        val lowMem = IslandStateReducer.reduce(premium, IslandEvent.MemoryPressureChanged(true)).state
        assertFalse(lowMem.shouldAnimateContinuous)

        val screenOff = IslandStateReducer.reduce(premium, IslandEvent.ScreenStateChanged(false)).state
        assertFalse(screenOff.shouldAnimateContinuous)
        assertFalse(screenOff.shouldAttachOverlay)
    }

    @Test
    fun `lockscreen and landscape hide rules detach overlay`() {
        val s1 = IslandStateReducer.reduce(
            enabledState(hideInLandscape = true, hideOnLockScreen = true),
            IslandEvent.Upsert(music())
        ).state
        val locked = IslandStateReducer.reduce(s1, IslandEvent.KeyguardStateChanged(true)).state
        assertFalse(locked.shouldAttachOverlay)
        assertEquals(IslandVisualState.HIDDEN, locked.visualState)

        val unlocked = IslandStateReducer.reduce(locked, IslandEvent.KeyguardStateChanged(false)).state
        assertTrue(unlocked.shouldAttachOverlay)

        val land = IslandStateReducer.reduce(unlocked, IslandEvent.OrientationChanged(true)).state
        assertFalse(land.shouldAttachOverlay)
    }
}
