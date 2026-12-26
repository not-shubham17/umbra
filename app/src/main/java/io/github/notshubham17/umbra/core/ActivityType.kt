package io.github.notshubham17.umbra.core

/**
 * Five explicit visual states for the Dynamic Island state machine.
 */
enum class IslandVisualState {
    /** No active activity — overlay view is detached from WindowManager. */
    HIDDEN,
    /** Single activity wrapped tightly around the physical camera cutout. */
    COMPACT,
    /** Two or more simultaneous activities shown with minimal indicators. */
    MINIMAL,
    /** Fully interactive expanded card panel. */
    EXPANDED,
    /** Smooth contraction exit animation right before detaching the overlay. */
    DISMISSING
}

/**
 * Supported activity types ordered by default priority (lower rank wins).
 */
enum class ActivityType(val label: String, val defaultRank: Int) {
    INCOMING_CALL("Incoming Call", 0),
    ONGOING_CALL("Ongoing Call", 1),
    URGENT_NAVIGATION("Active Navigation", 2),
    URGENT_TIMER("Timer Nearing End", 3),
    RECORDING("Recording", 4),
    MUSIC("Music & Media", 5),
    TIMER("Timer / Stopwatch", 6),
    CHARGING("Battery & Charging", 7),
    NOTIFICATION("Notifications", 8),
    SYSTEM_EVENT("Other Live Alerts", 9)
}

/**
 * Battery & animation profile.
 */
enum class BatteryMode(val label: String, val description: String) {
    MAXIMUM_EFFICIENCY("Maximum Efficiency", "Minimal transitions, static waveform, fastest settle"),
    BALANCED("Balanced", "Smooth spring morphs, subtle playback indicator (Default)"),
    PREMIUM_ANIMATION("Premium Animation", "Richer springs and live playback waveform while screen is on")
}

/**
 * Navigation maneuver direction parsed best-effort from ongoing notifications.
 */
enum class TurnDirection {
    STRAIGHT,
    LEFT,
    RIGHT,
    SLIGHT_LEFT,
    SLIGHT_RIGHT,
    U_TURN,
    ARRIVE
}

/**
 * User-configurable island gesture actions.
 */
enum class GestureAction(val label: String) {
    NONE("None"),
    OPEN_APP("Open App"),
    EXPAND("Expand"),
    COLLAPSE("Collapse"),
    NEXT_ACTIVITY("Next Activity"),
    PREVIOUS_ACTIVITY("Previous Activity"),
    DISMISS("Dismiss")
}

/**
 * How the island handles device landscape rotation.
 */
enum class LandscapeBehavior(val label: String) {
    ANCHOR_CUTOUT("Align to Camera"),
    HIDE("Hide in Landscape")
}
