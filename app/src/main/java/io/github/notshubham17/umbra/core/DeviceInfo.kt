package io.github.notshubham17.umbra.core

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/**
 * Runtime hardware snapshot — never assumes 8GB vs 12GB RAM or hardcoded resolution.
 */
data class DeviceSnapshot(
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val sdkInt: Int,
    val totalRamGb: Float,
    val isLowRamDevice: Boolean,
    val isMemoryConstrained: Boolean,
    val density: Float,
    val scaledDensity: Float,
    val widthPx: Int,
    val heightPx: Int
) {
    /** Limits artwork cache cleanly on both 8GB and 12GB LPDDR4x variants. */
    val recommendedArtCacheEntries: Int
        get() = when {
            isLowRamDevice || isMemoryConstrained -> 4
            totalRamGb >= 10f -> 12
            else -> 8
        }

    val isNothingPhone4aLikely: Boolean
        get() = manufacturer.equals("Nothing", ignoreCase = true) &&
            (model.contains("A059", ignoreCase = true) || model.contains("4a", ignoreCase = true))
}

object DeviceInfo {
    fun capture(context: Context, isMemoryConstrained: Boolean = false): DeviceSnapshot {
        val am = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamGb = (memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)).toFloat()
        val dm = context.resources.displayMetrics
        return DeviceSnapshot(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            totalRamGb = totalRamGb,
            isLowRamDevice = am?.isLowRamDevice == true,
            isMemoryConstrained = isMemoryConstrained || memInfo.lowMemory,
            density = dm.density,
            scaledDensity = dm.scaledDensity,
            widthPx = dm.widthPixels,
            heightPx = dm.heightPixels
        )
    }
}
