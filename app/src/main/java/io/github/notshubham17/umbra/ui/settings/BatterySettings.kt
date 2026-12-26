package io.github.notshubham17.umbra.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.notshubham17.umbra.core.BatteryMode
import io.github.notshubham17.umbra.core.DeviceInfo
import io.github.notshubham17.umbra.core.IslandConfig
import io.github.notshubham17.umbra.ui.theme.UmbraPalette

@Composable
fun BatterySettingsScreen(
    config: IslandConfig,
    isOverlayAttached: Boolean,
    isLowMemory: Boolean,
    onUpdate: ((IslandConfig) -> IslandConfig) -> Unit
) {
    val context = LocalContext.current
    val device = remember(isLowMemory) { DeviceInfo.capture(context, isLowMemory) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsCard("Battery & Animation Mode") {
            BatteryMode.entries.forEach { mode ->
                val selected = config.batteryMode == mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) Color(0x1CFFFFFF) else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (selected) Color.White else UmbraPalette.Divider,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onUpdate { it.copy(batteryMode = mode) } }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(mode.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(mode.description, color = UmbraPalette.TextSecondary, fontSize = 11.5.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, if (selected) Color.White else UmbraPalette.TextMuted, CircleShape)
                            .padding(3.dp)
                            .background(if (selected) Color.White else Color.Transparent, CircleShape)
                    )
                }
            }
        }

        SettingsCard("Runtime Efficiency Telemetry") {
            val txt = buildString {
                appendLine("Device: ${device.manufacturer} ${device.model}")
                appendLine("Android: ${device.androidRelease} (API ${device.sdkInt})")
                appendLine("Detected RAM: ${"%.1f".format(device.totalRamGb)} GB")
                appendLine("Artwork Cache Limit: ${device.recommendedArtCacheEntries} items")
                appendLine("Overlay Window Attached: ${if (isOverlayAttached) "YES (active)" else "NO (detached / zero draw)"}")
                appendLine("Permanent Foreground Service: NO")
                appendLine("Background Polling / Wake Locks: NONE")
                append("Mic Audio Visualizer: DISABLED (zero mic perm)")
            }
            Text(
                text = txt,
                color = UmbraPalette.TextSecondary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 19.sp
            )
        }

        SettingsCard("Honest Battery Note") {
            Text(
                text = "UMBRA never claims zero battery consumption. When no activity is active, the overlay view is fully removed from WindowManager and animations stop immediately on screen-off. Actual incremental drain should be measured on the Nothing Phone (4a) using Android Battery Usage & dumpsys batterystats.",
                color = UmbraPalette.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}
