package io.github.notshubham17.umbra.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.notshubham17.umbra.core.ActivityType
import io.github.notshubham17.umbra.core.BatteryMode
import io.github.notshubham17.umbra.core.DisplayGeometry
import io.github.notshubham17.umbra.core.IslandConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.umbraPreferences: DataStore<Preferences> by preferencesDataStore(
    name = "umbra_dynamic_island_prefs"
)

/**
 * Local-only DataStore persistence for calibration, appearance, behavior, and battery settings.
 * Never stores notification contents, message text, or personal data.
 */
class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ENABLED = booleanPreferencesKey("enabled")
        val AUTO_ALIGN_CUTOUT = booleanPreferencesKey("auto_align_cutout")
        val COMPACT_W = floatPreferencesKey("compact_w_dp")
        val COMPACT_H = floatPreferencesKey("compact_h_dp")
        val EXPANDED_W = floatPreferencesKey("expanded_w_dp")
        val EXPANDED_MAX_H = floatPreferencesKey("expanded_max_h_dp")
        val OFFSET_X = floatPreferencesKey("offset_x_dp")
        val OFFSET_Y = floatPreferencesKey("offset_y_dp")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius_dp")

        val BG_COLOR = longPreferencesKey("bg_color")
        val TEXT_COLOR = longPreferencesKey("text_color")
        val ACCENT_COLOR = longPreferencesKey("accent_color")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val ICON_SCALE = floatPreferencesKey("icon_scale")
        val ARTWORK_SCALE = floatPreferencesKey("artwork_scale")
        val ANIM_SPEED = floatPreferencesKey("anim_speed")
        val ANIM_INTENSITY = floatPreferencesKey("anim_intensity")

        val BATTERY_MODE = stringPreferencesKey("battery_mode")
        val LONG_PRESS_EXPAND = booleanPreferencesKey("long_press_expand")
        val ENABLE_GESTURES = booleanPreferencesKey("enable_gestures")
        val ENABLE_HAPTICS = booleanPreferencesKey("enable_haptics")
        val HIDE_LANDSCAPE = booleanPreferencesKey("hide_landscape")
        val HIDE_LOCKSCREEN = booleanPreferencesKey("hide_lockscreen")
        val HIDE_PREVIEWS = booleanPreferencesKey("hide_previews")
        val AUTO_COLLAPSE_MS = longPreferencesKey("auto_collapse_ms")
        val NOTIF_DISMISS_MS = longPreferencesKey("notif_dismiss_ms")
        val BATTERY_DISMISS_MS = longPreferencesKey("battery_dismiss_ms")

        val EN_MUSIC = booleanPreferencesKey("en_music")
        val EN_NOTIF = booleanPreferencesKey("en_notif")
        val EN_CALLS = booleanPreferencesKey("en_calls")
        val EN_TIMERS = booleanPreferencesKey("en_timers")
        val EN_BATTERY = booleanPreferencesKey("en_battery")
        val EN_NAV = booleanPreferencesKey("en_nav")
        val EN_REC = booleanPreferencesKey("en_rec")
        val EN_OTHER = booleanPreferencesKey("en_other")

        val ALLOW_LIST_MODE = booleanPreferencesKey("allow_list_mode")
        val ALLOWED_PKGS = stringSetPreferencesKey("allowed_pkgs")
        val BLOCKED_PKGS = stringSetPreferencesKey("blocked_pkgs")
        val PRIORITY_ORDER = stringPreferencesKey("priority_order")

        // Cached DisplayGeometry measured from MainActivity
        val GEO_W = intPreferencesKey("geo_w")
        val GEO_H = intPreferencesKey("geo_h")
        val GEO_DENSITY = floatPreferencesKey("geo_density")
        val GEO_FONT_SCALE = floatPreferencesKey("geo_font_scale")
        val GEO_ROT = intPreferencesKey("geo_rot")
        val GEO_HAS_CUTOUT = booleanPreferencesKey("geo_has_cutout")
        val GEO_CUT_L = intPreferencesKey("geo_cut_l")
        val GEO_CUT_T = intPreferencesKey("geo_cut_t")
        val GEO_CUT_R = intPreferencesKey("geo_cut_r")
        val GEO_CUT_B = intPreferencesKey("geo_cut_b")
        val GEO_SAFE_TOP = intPreferencesKey("geo_safe_top")
        val GEO_STATUS_H = intPreferencesKey("geo_status_h")
        val GEO_NAV_B = intPreferencesKey("geo_nav_b")

        // Optional in-app timer/stopwatch persistence
        val INAPP_TIMER_DEADLINE = longPreferencesKey("inapp_timer_deadline_elapsed")
        val INAPP_TIMER_LABEL = stringPreferencesKey("inapp_timer_label")
    }

    val configFlow: Flow<IslandConfig> = context.umbraPreferences.data
        .catch { ex -> if (ex is IOException) emit(emptyPreferences()) else throw ex }
        .map { it.toIslandConfig() }

    suspend fun update(transform: (IslandConfig) -> IslandConfig) {
        context.umbraPreferences.edit { prefs ->
            val updated = transform(prefs.toIslandConfig())
            prefs[Keys.ENABLED] = updated.enabled
            prefs[Keys.AUTO_ALIGN_CUTOUT] = updated.autoAlignCutout
            prefs[Keys.COMPACT_W] = updated.compactWidthDp
            prefs[Keys.COMPACT_H] = updated.compactHeightDp
            prefs[Keys.EXPANDED_W] = updated.expandedWidthDp
            prefs[Keys.EXPANDED_MAX_H] = updated.expandedMaxHeightDp
            prefs[Keys.OFFSET_X] = updated.manualOffsetXDp
            prefs[Keys.OFFSET_Y] = updated.manualOffsetYDp
            prefs[Keys.CORNER_RADIUS] = updated.cornerRadiusDp

            prefs[Keys.BG_COLOR] = updated.backgroundColorArgb
            prefs[Keys.TEXT_COLOR] = updated.primaryTextColorArgb
            prefs[Keys.ACCENT_COLOR] = updated.accentColorArgb
            prefs[Keys.TEXT_SCALE] = updated.textScale
            prefs[Keys.ICON_SCALE] = updated.iconScale
            prefs[Keys.ARTWORK_SCALE] = updated.artworkScale
            prefs[Keys.ANIM_SPEED] = updated.animationSpeed
            prefs[Keys.ANIM_INTENSITY] = updated.animationIntensity

            prefs[Keys.BATTERY_MODE] = updated.batteryMode.name
            prefs[Keys.LONG_PRESS_EXPAND] = updated.enableLongPressExpand
            prefs[Keys.ENABLE_GESTURES] = updated.enableGestures
            prefs[Keys.ENABLE_HAPTICS] = updated.enableHaptics
            prefs[Keys.HIDE_LANDSCAPE] = updated.hideInLandscape
            prefs[Keys.HIDE_LOCKSCREEN] = updated.hideOnLockScreen
            prefs[Keys.HIDE_PREVIEWS] = updated.hideNotificationPreviews
            prefs[Keys.AUTO_COLLAPSE_MS] = updated.autoCollapseMs
            prefs[Keys.NOTIF_DISMISS_MS] = updated.notificationAutoDismissMs
            prefs[Keys.BATTERY_DISMISS_MS] = updated.batteryAutoDismissMs

            prefs[Keys.EN_MUSIC] = updated.enableMusic
            prefs[Keys.EN_NOTIF] = updated.enableNotifications
            prefs[Keys.EN_CALLS] = updated.enableCalls
            prefs[Keys.EN_TIMERS] = updated.enableTimers
            prefs[Keys.EN_BATTERY] = updated.enableBattery
            prefs[Keys.EN_NAV] = updated.enableNavigation
            prefs[Keys.EN_REC] = updated.enableRecordings
            prefs[Keys.EN_OTHER] = updated.enableOtherEvents

            prefs[Keys.ALLOW_LIST_MODE] = updated.allowListMode
            prefs[Keys.ALLOWED_PKGS] = updated.allowedPackages
            prefs[Keys.BLOCKED_PKGS] = updated.blockedPackages
            prefs[Keys.PRIORITY_ORDER] = updated.priorityOrder.joinToString(",") { it.name }

            updated.savedGeometry?.let { g ->
                prefs[Keys.GEO_W] = g.windowWidthPx
                prefs[Keys.GEO_H] = g.windowHeightPx
                prefs[Keys.GEO_DENSITY] = g.density
                prefs[Keys.GEO_FONT_SCALE] = g.fontScale
                prefs[Keys.GEO_ROT] = g.rotation
                prefs[Keys.GEO_HAS_CUTOUT] = g.hasCutoutRect
                prefs[Keys.GEO_CUT_L] = g.cutoutLeftPx
                prefs[Keys.GEO_CUT_T] = g.cutoutTopPx
                prefs[Keys.GEO_CUT_R] = g.cutoutRightPx
                prefs[Keys.GEO_CUT_B] = g.cutoutBottomPx
                prefs[Keys.GEO_SAFE_TOP] = g.safeInsetTopPx
                prefs[Keys.GEO_STATUS_H] = g.statusBarHeightPx
                prefs[Keys.GEO_NAV_B] = g.navigationBarBottomPx
            }
        }
    }

    suspend fun saveGeometry(geometry: DisplayGeometry) {
        update { it.copy(savedGeometry = geometry) }
    }

    suspend fun resetCalibrationToGeometry(geometry: DisplayGeometry?) {
        val (w, h) = geometry?.suggestedCompactDimensionsDp() ?: (122f to 36f)
        update {
            it.copy(
                autoAlignCutout = true,
                compactWidthDp = w,
                compactHeightDp = h,
                expandedWidthDp = geometry?.safeExpandedMaxWidthDp(340f) ?: 340f,
                manualOffsetXDp = 0f,
                manualOffsetYDp = 0f,
                cornerRadiusDp = 26f,
                savedGeometry = geometry ?: it.savedGeometry
            )
        }
    }

    private fun Preferences.toIslandConfig(): IslandConfig {
        val def = IslandConfig()
        val geoW = this[Keys.GEO_W] ?: 0
        val savedGeo = if (geoW > 0) {
            DisplayGeometry(
                windowWidthPx = geoW,
                windowHeightPx = this[Keys.GEO_H] ?: 0,
                density = this[Keys.GEO_DENSITY] ?: 1f,
                fontScale = this[Keys.GEO_FONT_SCALE] ?: 1f,
                rotation = this[Keys.GEO_ROT] ?: 0,
                hasCutoutRect = this[Keys.GEO_HAS_CUTOUT] ?: false,
                cutoutLeftPx = this[Keys.GEO_CUT_L] ?: 0,
                cutoutTopPx = this[Keys.GEO_CUT_T] ?: 0,
                cutoutRightPx = this[Keys.GEO_CUT_R] ?: 0,
                cutoutBottomPx = this[Keys.GEO_CUT_B] ?: 0,
                safeInsetTopPx = this[Keys.GEO_SAFE_TOP] ?: 0,
                statusBarHeightPx = this[Keys.GEO_STATUS_H] ?: 0,
                navigationBarBottomPx = this[Keys.GEO_NAV_B] ?: 0
            )
        } else {
            null
        }

        val parsedPriority = this[Keys.PRIORITY_ORDER]
            ?.split(",")
            ?.mapNotNull { raw -> runCatching { ActivityType.valueOf(raw) }.getOrNull() }
            ?.takeIf { it.size == ActivityType.entries.size }
            ?: def.priorityOrder

        return IslandConfig(
            enabled = this[Keys.ENABLED] ?: def.enabled,
            autoAlignCutout = this[Keys.AUTO_ALIGN_CUTOUT] ?: def.autoAlignCutout,
            compactWidthDp = (this[Keys.COMPACT_W] ?: def.compactWidthDp).coerceIn(96f, 220f),
            compactHeightDp = (this[Keys.COMPACT_H] ?: def.compactHeightDp).coerceIn(30f, 52f),
            expandedWidthDp = (this[Keys.EXPANDED_W] ?: def.expandedWidthDp).coerceIn(260f, 390f),
            expandedMaxHeightDp = (this[Keys.EXPANDED_MAX_H] ?: def.expandedMaxHeightDp).coerceIn(140f, 300f),
            manualOffsetXDp = (this[Keys.OFFSET_X] ?: def.manualOffsetXDp).coerceIn(-120f, 120f),
            manualOffsetYDp = (this[Keys.OFFSET_Y] ?: def.manualOffsetYDp).coerceIn(-24f, 64f),
            cornerRadiusDp = (this[Keys.CORNER_RADIUS] ?: def.cornerRadiusDp).coerceIn(14f, 40f),
            backgroundColorArgb = this[Keys.BG_COLOR] ?: def.backgroundColorArgb,
            primaryTextColorArgb = this[Keys.TEXT_COLOR] ?: def.primaryTextColorArgb,
            accentColorArgb = this[Keys.ACCENT_COLOR] ?: def.accentColorArgb,
            textScale = (this[Keys.TEXT_SCALE] ?: def.textScale).coerceIn(0.85f, 1.3f),
            iconScale = (this[Keys.ICON_SCALE] ?: def.iconScale).coerceIn(0.8f, 1.3f),
            artworkScale = (this[Keys.ARTWORK_SCALE] ?: def.artworkScale).coerceIn(0.8f, 1.3f),
            animationSpeed = (this[Keys.ANIM_SPEED] ?: def.animationSpeed).coerceIn(0.6f, 1.8f),
            animationIntensity = (this[Keys.ANIM_INTENSITY] ?: def.animationIntensity).coerceIn(0.3f, 1.5f),
            batteryMode = this[Keys.BATTERY_MODE]?.let { runCatching { BatteryMode.valueOf(it) }.getOrNull() } ?: def.batteryMode,
            enableLongPressExpand = this[Keys.LONG_PRESS_EXPAND] ?: def.enableLongPressExpand,
            enableGestures = this[Keys.ENABLE_GESTURES] ?: def.enableGestures,
            enableHaptics = this[Keys.ENABLE_HAPTICS] ?: def.enableHaptics,
            hideInLandscape = this[Keys.HIDE_LANDSCAPE] ?: def.hideInLandscape,
            hideOnLockScreen = this[Keys.HIDE_LOCKSCREEN] ?: def.hideOnLockScreen,
            hideNotificationPreviews = this[Keys.HIDE_PREVIEWS] ?: def.hideNotificationPreviews,
            autoCollapseMs = (this[Keys.AUTO_COLLAPSE_MS] ?: def.autoCollapseMs).coerceIn(0L, 20_000L),
            notificationAutoDismissMs = (this[Keys.NOTIF_DISMISS_MS] ?: def.notificationAutoDismissMs).coerceIn(0L, 15_000L),
            batteryAutoDismissMs = (this[Keys.BATTERY_DISMISS_MS] ?: def.batteryAutoDismissMs).coerceIn(0L, 10_000L),
            enableMusic = this[Keys.EN_MUSIC] ?: def.enableMusic,
            enableNotifications = this[Keys.EN_NOTIF] ?: def.enableNotifications,
            enableCalls = this[Keys.EN_CALLS] ?: def.enableCalls,
            enableTimers = this[Keys.EN_TIMERS] ?: def.enableTimers,
            enableBattery = this[Keys.EN_BATTERY] ?: def.enableBattery,
            enableNavigation = this[Keys.EN_NAV] ?: def.enableNavigation,
            enableRecordings = this[Keys.EN_REC] ?: def.enableRecordings,
            enableOtherEvents = this[Keys.EN_OTHER] ?: def.enableOtherEvents,
            allowListMode = this[Keys.ALLOW_LIST_MODE] ?: def.allowListMode,
            allowedPackages = this[Keys.ALLOWED_PKGS] ?: emptySet(),
            blockedPackages = this[Keys.BLOCKED_PKGS] ?: emptySet(),
            priorityOrder = parsedPriority,
            savedGeometry = savedGeo
        )
    }
}
