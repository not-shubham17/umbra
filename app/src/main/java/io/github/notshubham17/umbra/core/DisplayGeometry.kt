package io.github.notshubham17.umbra.core

import android.app.Activity
import android.os.Build
import android.view.Surface
import android.view.WindowInsets
import android.view.WindowMetrics
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure pixel & dp representation of the device display and front-camera cutout.
 * Captured from the real Android WindowMetrics + WindowInsets (never derived from 440 PPI).
 */
data class DisplayGeometry(
    val windowWidthPx: Int = 0,
    val windowHeightPx: Int = 0,
    val density: Float = 1f,
    val fontScale: Float = 1f,
    val rotation: Int = Surface.ROTATION_0,
    val hasCutoutRect: Boolean = false,
    val cutoutLeftPx: Int = 0,
    val cutoutTopPx: Int = 0,
    val cutoutRightPx: Int = 0,
    val cutoutBottomPx: Int = 0,
    val safeInsetTopPx: Int = 0,
    val statusBarHeightPx: Int = 0,
    val navigationBarBottomPx: Int = 0
) {
    val isLandscape: Boolean
        get() = rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270

    val cutoutWidthPx: Int
        get() = (cutoutRightPx - cutoutLeftPx).coerceAtLeast(0)

    val cutoutHeightPx: Int
        get() = (cutoutBottomPx - cutoutTopPx).coerceAtLeast(0)

    val cutoutCenterXPx: Int
        get() = if (hasCutoutRect && cutoutWidthPx > 0) {
            (cutoutLeftPx + cutoutRightPx) / 2
        } else {
            windowWidthPx / 2
        }

    val cutoutCenterYPx: Int
        get() = if (hasCutoutRect && cutoutHeightPx > 0) {
            (cutoutTopPx + cutoutBottomPx) / 2
        } else {
            statusBarHeightPx / 2
        }

    fun pxToDp(px: Int): Float = if (density > 0f) px / density else px.toFloat()

    fun dpToPx(dp: Float): Int = (dp * density).roundToInt()

    /**
     * Computes the exact WindowManager `x` offset (relative to TOP | CENTER_HORIZONTAL)
     * and `y` offset (from top edge of screen) so the compact capsule centers seamlessly
     * over the physical camera cutout without clipping system bars.
     */
    fun computeOverlayAnchor(
        compactHeightDp: Float,
        manualOffsetXDp: Float,
        manualOffsetYDp: Float,
        autoAlignCutout: Boolean
    ): OverlayAnchor {
        val compactHeightPx = dpToPx(compactHeightDp).coerceAtLeast(1)
        val screenCenterX = windowWidthPx / 2

        val baseOffsetXPx = if (autoAlignCutout && hasCutoutRect && windowWidthPx > 0) {
            cutoutCenterXPx - screenCenterX
        } else {
            0
        }

        val baseTopPx = when {
            autoAlignCutout && hasCutoutRect && cutoutHeightPx > 0 -> {
                // Vertically center the pill over the actual cutout hole
                (cutoutCenterYPx - compactHeightPx / 2).coerceAtLeast(0)
            }
            safeInsetTopPx > 0 -> {
                ((safeInsetTopPx - compactHeightPx) / 2).coerceAtLeast(0)
            }
            statusBarHeightPx > 0 -> {
                ((statusBarHeightPx - compactHeightPx) / 2).coerceAtLeast(0)
            }
            else -> dpToPx(10f)
        }

        val finalXPx = baseOffsetXPx + dpToPx(manualOffsetXDp)
        val finalYPx = (baseTopPx + dpToPx(manualOffsetYDp)).coerceAtLeast(0)

        return OverlayAnchor(
            xPx = finalXPx,
            yPx = finalYPx,
            isCutoutMeasured = hasCutoutRect && cutoutWidthPx > 0
        )
    }

    /**
     * Recommended initial compact dimensions scaled safely from the measured cutout
     * (stays near Apple's 34–40dp height and 110–135dp width reference without hardcoding).
     */
    fun suggestedCompactDimensionsDp(): Pair<Float, Float> {
        val heightDp = if (hasCutoutRect && cutoutHeightPx > 0) {
            (pxToDp(cutoutHeightPx) + 12f).coerceIn(34f, 42f)
        } else {
            36f
        }
        val minWidthForCutout = if (hasCutoutRect && cutoutWidthPx > 0) {
            pxToDp(cutoutWidthPx) + 84f
        } else {
            118f
        }
        val widthDp = minWidthForCutout.coerceIn(112f, 144f)
        return widthDp to heightDp
    }

    /** Safe expanded width bounded by screen width and ~16dp margins (target max ~340–370dp). */
    fun safeExpandedMaxWidthDp(preferredWidthDp: Float): Float {
        if (windowWidthPx <= 0 || density <= 0f) return preferredWidthDp.coerceIn(280f, 360f)
        val available = pxToDp(windowWidthPx) - 32f
        return preferredWidthDp.coerceAtMost(available).coerceAtLeast(260f)
    }

    fun isSameGeometryAs(other: DisplayGeometry): Boolean {
        return windowWidthPx == other.windowWidthPx &&
            windowHeightPx == other.windowHeightPx &&
            rotation == other.rotation &&
            hasCutoutRect == other.hasCutoutRect &&
            abs(cutoutLeftPx - other.cutoutLeftPx) <= 1 &&
            abs(cutoutTopPx - other.cutoutTopPx) <= 1 &&
            abs(cutoutRightPx - other.cutoutRightPx) <= 1 &&
            abs(cutoutBottomPx - other.cutoutBottomPx) <= 1 &&
            safeInsetTopPx == other.safeInsetTopPx &&
            statusBarHeightPx == other.statusBarHeightPx
    }

    companion object {
        fun fromActivity(activity: Activity, insets: WindowInsetsCompat? = null): DisplayGeometry {
            val metrics: WindowMetrics = activity.windowManager.currentWindowMetrics
            val bounds = metrics.bounds
            val dm = activity.resources.displayMetrics
            val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display?.rotation ?: Surface.ROTATION_0
            } else {
                Surface.ROTATION_0
            }

            val rootInsets = insets ?: ViewCompat.getRootWindowInsets(activity.window.decorView)
            val platformInsets: WindowInsets? = metrics.windowInsets
            val cutout = rootInsets?.displayCutout
            val platformCutout = platformInsets?.displayCutout

            val firstRect = cutout?.boundingRects?.firstOrNull()
                ?: platformCutout?.boundingRects?.firstOrNull()
            val statusBarHeight = rootInsets?.getInsets(WindowInsetsCompat.Type.statusBars())?.top
                ?: platformInsets?.getInsets(WindowInsets.Type.statusBars())?.top
                ?: 0
            val navBarBottom = rootInsets?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom
                ?: platformInsets?.getInsets(WindowInsets.Type.navigationBars())?.bottom
                ?: 0
            val safeTop = cutout?.safeInsetTop ?: platformCutout?.safeInsetTop ?: 0

            return DisplayGeometry(
                windowWidthPx = bounds.width(),
                windowHeightPx = bounds.height(),
                density = dm.density,
                fontScale = activity.resources.configuration.fontScale,
                rotation = rotation,
                hasCutoutRect = firstRect != null && !firstRect.isEmpty,
                cutoutLeftPx = firstRect?.left ?: 0,
                cutoutTopPx = firstRect?.top ?: 0,
                cutoutRightPx = firstRect?.right ?: 0,
                cutoutBottomPx = firstRect?.bottom ?: 0,
                safeInsetTopPx = safeTop,
                statusBarHeightPx = statusBarHeight,
                navigationBarBottomPx = navBarBottom
            )
        }
    }
}

data class OverlayAnchor(
    val xPx: Int,
    val yPx: Int,
    val isCutoutMeasured: Boolean
)
