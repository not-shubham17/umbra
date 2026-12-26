package io.github.notshubham17.umbra.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.notshubham17.umbra.core.IslandConfig
import io.github.notshubham17.umbra.ui.theme.UmbraPalette

@Composable
fun AppearanceSettingsScreen(
    config: IslandConfig,
    onUpdate: ((IslandConfig) -> IslandConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsCard("Capsule Geometry") {
            ConfigSlider("Compact Width", config.compactWidthDp, 96f..200f, "${config.compactWidthDp.toInt()} dp") { v ->
                onUpdate { it.copy(compactWidthDp = v) }
            }
            ConfigSlider("Compact Height", config.compactHeightDp, 30f..48f, "${config.compactHeightDp.toInt()} dp") { v ->
                onUpdate { it.copy(compactHeightDp = v) }
            }
            ConfigSlider("Expanded Width", config.expandedWidthDp, 270f..370f, "${config.expandedWidthDp.toInt()} dp") { v ->
                onUpdate { it.copy(expandedWidthDp = v) }
            }
            ConfigSlider("Corner Radius", config.cornerRadiusDp, 16f..36f, "${config.cornerRadiusDp.toInt()} dp") { v ->
                onUpdate { it.copy(cornerRadiusDp = v) }
            }
        }

        SettingsCard("Position Offsets") {
            ConfigSlider("Horizontal Offset", config.manualOffsetXDp, -80f..80f, "${config.manualOffsetXDp.toInt()} dp") { v ->
                onUpdate { it.copy(manualOffsetXDp = v) }
            }
            ConfigSlider("Vertical Offset", config.manualOffsetYDp, -16f..48f, "${config.manualOffsetYDp.toInt()} dp") { v ->
                onUpdate { it.copy(manualOffsetYDp = v) }
            }
        }

        SettingsCard("Scale & Motion") {
            ConfigSlider("Text Size", config.textScale, 0.85f..1.25f, "%.2fx".format(config.textScale)) { v ->
                onUpdate { it.copy(textScale = v) }
            }
            ConfigSlider("Icon Size", config.iconScale, 0.8f..1.25f, "%.2fx".format(config.iconScale)) { v ->
                onUpdate { it.copy(iconScale = v) }
            }
            ConfigSlider("Artwork Size", config.artworkScale, 0.8f..1.25f, "%.2fx".format(config.artworkScale)) { v ->
                onUpdate { it.copy(artworkScale = v) }
            }
            ConfigSlider("Animation Speed", config.animationSpeed, 0.6f..1.8f, "%.1fx".format(config.animationSpeed)) { v ->
                onUpdate { it.copy(animationSpeed = v) }
            }
            ConfigSlider("Spring Intensity", config.animationIntensity, 0.6f..1.3f, "%.1fx".format(config.animationIntensity)) { v ->
                onUpdate { it.copy(animationIntensity = v) }
            }
        }

        SettingsCard("Palette (AMOLED Pure Black Default)") {
            Text("Background", color = UmbraPalette.TextSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(0xFF000000L, 0xFF0B0B0EL, 0xFF141419L).forEach { col ->
                    ColorDot(col, config.backgroundColorArgb == col) {
                        onUpdate { it.copy(backgroundColorArgb = col) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Primary Text", color = UmbraPalette.TextSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(0xFFFFFFFFL, 0xFFE5E5EAL, 0xFFD1D1D6L).forEach { col ->
                    ColorDot(col, config.primaryTextColorArgb == col) {
                        onUpdate { it.copy(primaryTextColorArgb = col) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Accent", color = UmbraPalette.TextSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(0xFFFFFFFFL, 0xFF30D158L, 0xFF0A84FFL, 0xFFFF9F0AL, 0xFFFF453AL).forEach { col ->
                    ColorDot(col, config.accentColorArgb == col) {
                        onUpdate { it.copy(accentColorArgb = col) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorDot(colorArgb: Long, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(colorArgb))
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color.White else Color(0x44FFFFFF),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}
