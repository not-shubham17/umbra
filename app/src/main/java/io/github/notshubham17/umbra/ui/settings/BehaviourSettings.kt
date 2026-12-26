package io.github.notshubham17.umbra.ui.settings

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.notshubham17.umbra.core.ActivityType
import io.github.notshubham17.umbra.core.IslandConfig
import io.github.notshubham17.umbra.ui.theme.UmbraPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class InstalledAppItem(val packageName: String, val label: String)

@Composable
fun BehaviourSettingsScreen(
    config: IslandConfig,
    onUpdate: ((IslandConfig) -> IslandConfig) -> Unit
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var showAppPicker by remember { mutableStateOf(false) }

    LaunchedEffect(showAppPicker) {
        if (showAppPicker && apps.isEmpty()) {
            apps = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                pm.queryIntentActivities(intent, 0)
                    .mapNotNull { info ->
                        val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                        if (pkg == context.packageName) return@mapNotNull null
                        InstalledAppItem(pkg, info.loadLabel(pm).toString())
                    }
                    .distinctBy { it.packageName }
                    .sortedBy { it.label.lowercase() }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsCard("Activity Types") {
            ConfigToggle("Music & Media Sessions", config.enableMusic) { v -> onUpdate { it.copy(enableMusic = v) } }
            ConfigToggle("App Notifications", config.enableNotifications) { v -> onUpdate { it.copy(enableNotifications = v) } }
            ConfigToggle("Incoming & Ongoing Calls", config.enableCalls) { v -> onUpdate { it.copy(enableCalls = v) } }
            ConfigToggle("Timers & Stopwatches", config.enableTimers) { v -> onUpdate { it.copy(enableTimers = v) } }
            ConfigToggle("Battery & Charging Events", config.enableBattery) { v -> onUpdate { it.copy(enableBattery = v) } }
            ConfigToggle("Maps Navigation (Best Effort)", config.enableNavigation) { v -> onUpdate { it.copy(enableNavigation = v) } }
            ConfigToggle("Voice & Screen Recording Alerts", config.enableRecordings) { v -> onUpdate { it.copy(enableRecordings = v) } }
            ConfigToggle("Other Ongoing Alerts (Delivery/Ride)", config.enableOtherEvents) { v -> onUpdate { it.copy(enableOtherEvents = v) } }
        }

        SettingsCard("Interactions & Privacy") {
            ConfigToggle("Long Press to Expand", config.enableLongPressExpand) { v -> onUpdate { it.copy(enableLongPressExpand = v) } }
            ConfigToggle("Swipe Gestures (Switch / Dismiss)", config.enableGestures) { v -> onUpdate { it.copy(enableGestures = v) } }
            ConfigToggle("Optional Haptic Feedback", config.enableHaptics) { v -> onUpdate { it.copy(enableHaptics = v) } }
            ConfigToggle("Hide in Landscape Mode", config.hideInLandscape) { v -> onUpdate { it.copy(hideInLandscape = v) } }
            ConfigToggle("Hide on Lock Screen", config.hideOnLockScreen) { v -> onUpdate { it.copy(hideOnLockScreen = v) } }
            ConfigToggle("Hide Notification Previews (Privacy)", config.hideNotificationPreviews) { v -> onUpdate { it.copy(hideNotificationPreviews = v) } }
            ConfigSlider(
                "Expanded Auto-Collapse",
                config.autoCollapseMs / 1000f,
                0f..15f,
                if (config.autoCollapseMs == 0L) "Manual" else "${config.autoCollapseMs / 1000}s"
            ) { v -> onUpdate { it.copy(autoCollapseMs = v.toLong() * 1_000L) } }
            ConfigSlider(
                "Notification Auto-Dismiss",
                config.notificationAutoDismissMs / 1000f,
                0f..12f,
                if (config.notificationAutoDismissMs == 0L) "Manual" else "${config.notificationAutoDismissMs / 1000}s"
            ) { v -> onUpdate { it.copy(notificationAutoDismissMs = v.toLong() * 1_000L) } }
        }

        SettingsCard("Activity Priority Order") {
            val order = config.priorityOrder.ifEmpty { ActivityType.entries.sortedBy { it.defaultRank } }
            order.forEachIndexed { idx, type ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${idx + 1}. ${type.label}",
                        color = UmbraPalette.TextPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallPill("↑") {
                            if (idx > 0) {
                                val next = order.toMutableList().apply {
                                    val tmp = this[idx - 1]
                                    this[idx - 1] = this[idx]
                                    this[idx] = tmp
                                }
                                onUpdate { it.copy(priorityOrder = next) }
                            }
                        }
                        SmallPill("↓") {
                            if (idx < order.lastIndex) {
                                val next = order.toMutableList().apply {
                                    val tmp = this[idx + 1]
                                    this[idx + 1] = this[idx]
                                    this[idx] = tmp
                                }
                                onUpdate { it.copy(priorityOrder = next) }
                            }
                        }
                    }
                }
            }
        }

        SettingsCard("App Filtering (Allowlist / Blocklist)") {
            ConfigToggle(
                if (config.allowListMode) "Allowlist Mode (Only Selected Apps)" else "Blocklist Mode (All Except Blocked)",
                config.allowListMode
            ) { v -> onUpdate { it.copy(allowListMode = v) } }
            Spacer(Modifier.height(6.dp))
            SmallPill(if (showAppPicker) "Hide App List" else "Choose Apps") { showAppPicker = !showAppPicker }

            if (showAppPicker) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Filter apps…", color = UmbraPalette.TextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = UmbraPalette.Divider,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                val filtered = if (search.isBlank()) apps else apps.filter {
                    it.label.contains(search, true) || it.packageName.contains(search, true)
                }
                filtered.take(40).forEach { app ->
                    val enabled = config.isPackageAllowed(app.packageName)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(app.label, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.packageName, color = UmbraPalette.TextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = enabled,
                            onCheckedChange = { checked ->
                                onUpdate { c ->
                                    if (c.allowListMode) {
                                        val set = if (checked) c.allowedPackages + app.packageName else c.allowedPackages - app.packageName
                                        c.copy(allowedPackages = set)
                                    } else {
                                        val set = if (checked) c.blockedPackages - app.packageName else c.blockedPackages + app.packageName
                                        c.copy(blockedPackages = set)
                                    }
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color.White)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SmallPill(label: String, highlighted: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlighted) Color.White else UmbraPalette.CardElevated)
            .border(1.dp, if (highlighted) Color.White else UmbraPalette.Divider, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (highlighted) Color.Black else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.SansSerif
        )
    }
}
