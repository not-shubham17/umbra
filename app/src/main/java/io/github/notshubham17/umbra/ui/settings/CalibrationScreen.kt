package io.github.notshubham17.umbra.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.notshubham17.umbra.core.DisplayGeometry
import io.github.notshubham17.umbra.core.IslandConfig
import io.github.notshubham17.umbra.ui.theme.UmbraPalette
import kotlin.math.roundToInt

@Composable
fun CalibrationScreen(
    config: IslandConfig,
    geometry: DisplayGeometry?,
    onUpdate: ((IslandConfig) -> IslandConfig) -> Unit,
    onResetToDetected: () -> Unit,
    onTestRealOverlay: () -> Unit
) {
    val activeGeo = geometry ?: config.savedGeometry

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live camera-cutout alignment stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF1A1A20))
                .border(1.dp, UmbraPalette.Divider, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.TopCenter
        ) {
            // Reference centered camera cutout marker
            Box(
                modifier = Modifier
                    .padding(top = 14.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0A0A0D))
                    .border(1.5.dp, Color(0x66FFFFFF), CircleShape)
            )

            // Live black capsule representation shifted by manual X/Y offsets
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .offset {
                        IntOffset(
                            x = (config.manualOffsetXDp * density).roundToInt(),
                            y = (config.manualOffsetYDp * density).roundToInt()
                        )
                    }
                    .size(width = config.compactWidthDp.dp, height = config.compactHeightDp.dp)
                    .clip(RoundedCornerShape(config.cornerRadiusDp.dp))
                    .background(Color(config.backgroundColorArgb))
                    .border(0.75.dp, Color(0x33FFFFFF), RoundedCornerShape(config.cornerRadiusDp.dp))
            )

            Text(
                text = "PREVIEW · ${config.compactWidthDp.toInt()}×${config.compactHeightDp.toInt()}dp · (${config.manualOffsetXDp.toInt()}, ${config.manualOffsetYDp.toInt()})dp",
                color = UmbraPalette.TextMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            )
        }

        SettingsCard("Cutout Alignment") {
            ConfigToggle("Auto-Align Using DisplayCutout", config.autoAlignCutout) { v ->
                onUpdate { it.copy(autoAlignCutout = v) }
            }
            ConfigSlider("Horizontal Offset (X)", config.manualOffsetXDp, -60f..60f, "${config.manualOffsetXDp.toInt()} dp") { v ->
                onUpdate { it.copy(manualOffsetXDp = v) }
            }
            ConfigSlider("Vertical Offset (Y)", config.manualOffsetYDp, -16f..48f, "${config.manualOffsetYDp.toInt()} dp") { v ->
                onUpdate { it.copy(manualOffsetYDp = v) }
            }
            ConfigSlider("Compact Width", config.compactWidthDp, 96f..200f, "${config.compactWidthDp.toInt()} dp") { v ->
                onUpdate { it.copy(compactWidthDp = v) }
            }
            ConfigSlider("Compact Height", config.compactHeightDp, 30f..48f, "${config.compactHeightDp.toInt()} dp") { v ->
                onUpdate { it.copy(compactHeightDp = v) }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallPill("Reset to Detected", onClick = onResetToDetected)
                SmallPill("Test Live Overlay", highlighted = true, onClick = onTestRealOverlay)
            }
        }

        SettingsCard("Detected Display Geometry (Runtime)") {
            val summary = if (activeGeo != null) {
                buildString {
                    appendLine("Window: ${activeGeo.windowWidthPx} × ${activeGeo.windowHeightPx} px")
                    appendLine("Density: ${"%.2f".format(activeGeo.density)}x  ·  Font Scale: ${"%.2f".format(activeGeo.fontScale)}x")
                    appendLine("Status Bar: ${activeGeo.statusBarHeightPx} px  ·  Safe Top: ${activeGeo.safeInsetTopPx} px")
                    appendLine("Cutout Rect Measured: ${if (activeGeo.hasCutoutRect) "YES" else "NO (using fallback)"}")
                    if (activeGeo.hasCutoutRect) {
                        append("Bounds: [${activeGeo.cutoutLeftPx}, ${activeGeo.cutoutTopPx}] → [${activeGeo.cutoutRightPx}, ${activeGeo.cutoutBottomPx}] px")
                    }
                }
            } else {
                "Waiting for MainActivity WindowInsets measurement…"
            }
            Text(
                text = summary,
                color = UmbraPalette.TextSecondary,
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 18.sp
            )
        }
    }
}
