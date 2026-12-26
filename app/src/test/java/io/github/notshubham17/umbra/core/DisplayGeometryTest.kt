package io.github.notshubham17.umbra.core

import android.view.Surface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayGeometryTest {

    @Test
    fun `centered Phone 4a cutout produces zero horizontal offset`() {
        val geo = DisplayGeometry(
            windowWidthPx = 1224,
            windowHeightPx = 2720,
            density = 3.0f,
            rotation = Surface.ROTATION_0,
            hasCutoutRect = true,
            cutoutLeftPx = 576,
            cutoutTopPx = 24,
            cutoutRightPx = 648,
            cutoutBottomPx = 96,
            safeInsetTopPx = 114,
            statusBarHeightPx = 114
        )
        val anchor = geo.computeOverlayAnchor(
            compactHeightDp = 36f, // 108 px
            manualOffsetXDp = 0f,
            manualOffsetYDp = 0f,
            autoAlignCutout = true
        )
        assertTrue(anchor.isCutoutMeasured)
        assertEquals(0, anchor.xPx)
        // Cutout center Y = 60, half compact height = 54 => top = 6 px
        assertEquals(6, anchor.yPx)
    }

    @Test
    fun `missing cutout falls back cleanly inside status bar`() {
        val geo = DisplayGeometry(
            windowWidthPx = 1224,
            windowHeightPx = 2720,
            density = 3.0f,
            hasCutoutRect = false,
            statusBarHeightPx = 120
        )
        val anchor = geo.computeOverlayAnchor(
            compactHeightDp = 36f, // 108 px
            manualOffsetXDp = 4f,
            manualOffsetYDp = 2f,
            autoAlignCutout = true
        )
        assertFalse(anchor.isCutoutMeasured)
        assertEquals(12, anchor.xPx)
        // Base top = (120 - 108) / 2 = 6 + 6 manual = 12
        assertEquals(12, anchor.yPx)
    }

    @Test
    fun `expanded width clamps safely to leave horizontal margins`() {
        val geo = DisplayGeometry(windowWidthPx = 1080, density = 3.0f) // 360 dp wide
        assertEquals(328f, geo.safeExpandedMaxWidthDp(360f), 0.1f)
    }
}
