package io.github.notshubham17.umbra.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.notshubham17.umbra.core.IslandConfig
import io.github.notshubham17.umbra.core.IslandEvent
import io.github.notshubham17.umbra.core.IslandUiState
import io.github.notshubham17.umbra.services.IslandEventController
import io.github.notshubham17.umbra.services.ListenerBridge
import io.github.notshubham17.umbra.testing.DebugEventSimulator
import io.github.notshubham17.umbra.ui.island.DynamicIsland
import io.github.notshubham17.umbra.ui.island.IslandInteractionCallbacks
import io.github.notshubham17.umbra.ui.theme.UmbraPalette
import io.github.notshubham17.umbra.util.PermissionUtils
import kotlinx.coroutines.launch

private enum class SettingsTab(val title: String) {
    HOME("Home"),
    CALIBRATE("Calibrate"),
    STYLE("Style"),
    BEHAVIOUR("Rules"),
    BATTERY("Battery")
}

@Composable
fun SettingsRootScreen(controller: IslandEventController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val state by controller.uiState.collectAsState()
    val geo by controller.geometry.collectAsState()
    val listenerConnected by ListenerBridge.isConnected.collectAsState()

    var tab by remember { mutableStateOf(SettingsTab.HOME) }
    var resumeTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
                controller.refreshPermissionsAndSync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val overlayOk = remember(resumeTick) { PermissionUtils.hasOverlayPermission(context) }
    val notifOk = remember(resumeTick) { PermissionUtils.hasNotificationAccess(context) }
    val updateConfig: ((IslandConfig) -> IslandConfig) -> Unit = { transform ->
        scope.launch { controller.preferences.update(transform) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UmbraPalette.PureBlack)
            .safeDrawingPadding()
    ) {
        // Minimal monochrome header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "UMBRA",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.sp
                )
                Text(
                    text = "Nothing Phone (4a) · Dynamic Island",
                    color = UmbraPalette.TextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            val active = state.config.enabled
            val dotColor = if (active && overlayOk && notifOk) UmbraPalette.LiveGreen else UmbraPalette.TextMuted
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (active) Color(0x1EFFFFFF) else UmbraPalette.Card)
                    .border(1.dp, if (active) Color.White else UmbraPalette.Divider, RoundedCornerShape(20.dp))
                    .clickable { updateConfig { it.copy(enabled = !it.enabled) } }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (active) "ON" else "OFF",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Pill tab bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsTab.entries.forEach { t ->
                val selected = t == tab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) Color.White else UmbraPalette.Card)
                        .clickable { tab = t }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = t.title.uppercase(),
                        color = if (selected) Color.Black else UmbraPalette.TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when (tab) {
            SettingsTab.HOME -> DashboardScreen(
                state = state,
                overlayOk = overlayOk,
                notifOk = notifOk,
                listenerConnected = listenerConnected,
                isOverlayAttached = controller.overlayManager.isOverlayAttached(),
                onUpdate = updateConfig,
                onGrantOverlay = { PermissionUtils.openOverlaySettings(context) },
                onGrantNotif = { PermissionUtils.openNotificationListenerSettings(context) },
                onOpenCalibrate = { tab = SettingsTab.CALIBRATE },
                onDispatch = { controller.dispatch(it) },
                onStartTimer = { controller.startInAppTimer("Quick Timer", 60_000L) },
                onStartStopwatch = { controller.startInAppStopwatch() }
            )
            SettingsTab.CALIBRATE -> CalibrationScreen(
                config = state.config,
                geometry = geo,
                onUpdate = updateConfig,
                onResetToDetected = { scope.launch { controller.preferences.resetCalibrationToGeometry(geo) } },
                onTestRealOverlay = {
                    if (!state.config.enabled) updateConfig { it.copy(enabled = true) }
                    controller.dispatch(IslandEvent.Upsert(DebugEventSimulator.music()))
                }
            )
            SettingsTab.STYLE -> AppearanceSettingsScreen(state.config, updateConfig)
            SettingsTab.BEHAVIOUR -> BehaviourSettingsScreen(state.config, updateConfig)
            SettingsTab.BATTERY -> BatterySettingsScreen(
                config = state.config,
                isOverlayAttached = controller.overlayManager.isOverlayAttached(),
                isLowMemory = state.isLowMemory,
                onUpdate = updateConfig
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DashboardScreen(
    state: IslandUiState,
    overlayOk: Boolean,
    notifOk: Boolean,
    listenerConnected: Boolean,
    isOverlayAttached: Boolean,
    onUpdate: ((IslandConfig) -> IslandConfig) -> Unit,
    onGrantOverlay: () -> Unit,
    onGrantNotif: () -> Unit,
    onOpenCalibrate: () -> Unit,
    onDispatch: (IslandEvent) -> Unit,
    onStartTimer: () -> Unit,
    onStartStopwatch: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Inline live preview card (pure black pill over dark stage)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF17171C))
                .border(1.dp, UmbraPalette.Divider, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (state.primary != null) {
                DynamicIsland(
                    state = state,
                    expandedMaxWidthDp = 324.dp,
                    artworkProvider = { null },
                    appIconProvider = { null },
                    callbacks = IslandInteractionCallbacks(),
                    onRequestExpand = { onDispatch(IslandEvent.Expand) },
                    onRequestCollapse = { onDispatch(IslandEvent.Collapse) },
                    onRequestNext = { onDispatch(IslandEvent.NextActivity) },
                    onRequestPrevious = { onDispatch(IslandEvent.PreviousActivity) },
                    onRequestDismiss = { onDispatch(IslandEvent.DismissActive) }
                )
            } else {
                Text(
                    text = "IDLE · ${state.visualState.name} · OVERLAY ${if (isOverlayAttached) "ATTACHED" else "DETACHED"}",
                    color = UmbraPalette.TextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        SettingsCard("Permissions") {
            StatusRow(
                title = "Display Over Other Apps",
                subtitle = if (overlayOk) "Granted" else "Required for floating capsule",
                ok = overlayOk,
                buttonLabel = if (overlayOk) "Manage" else "Grant",
                onClick = onGrantOverlay
            )
            Spacer(Modifier.height(8.dp))
            StatusRow(
                title = "Notification Access",
                subtitle = when {
                    notifOk && listenerConnected -> "Active & bound by Android"
                    notifOk -> "Granted — awaiting bind"
                    else -> "Android 13+: App Info → ⋮ → Allow restricted settings"
                },
                ok = notifOk,
                buttonLabel = if (notifOk) "Manage" else "Grant",
                onClick = onGrantNotif
            )
        }

        SettingsCard("Test Dynamic Island") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallPill("Music") { onDispatch(IslandEvent.Upsert(DebugEventSimulator.music())) }
                SmallPill("Notification") { onDispatch(IslandEvent.Upsert(DebugEventSimulator.notification(), autoExpandBriefly = true)) }
                SmallPill("Call") { onDispatch(IslandEvent.Upsert(DebugEventSimulator.incomingCall())) }
                SmallPill("Timer") { onDispatch(IslandEvent.Upsert(DebugEventSimulator.timer())) }
                SmallPill("Charging") { onDispatch(IslandEvent.Upsert(DebugEventSimulator.charging(), autoExpandBriefly = true)) }
                SmallPill("Maps Nav") { onDispatch(IslandEvent.Upsert(DebugEventSimulator.navigation())) }
                SmallPill("Recording") { onDispatch(IslandEvent.Upsert(DebugEventSimulator.recording())) }
                SmallPill("Expand / Collapse") { onDispatch(IslandEvent.ToggleExpand) }
                SmallPill("Next") { onDispatch(IslandEvent.NextActivity) }
                SmallPill("Clear All") { onDispatch(IslandEvent.ClearAll) }
            }
        }

        SettingsCard("In-App Tools") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallPill("Start 1m Timer", onClick = onStartTimer)
                SmallPill("Start Stopwatch", onClick = onStartStopwatch)
                SmallPill("Calibrate Cutout", onClick = onOpenCalibrate)
            }
        }

        SettingsCard("Quick Status") {
            Text(
                text = "State: ${state.visualState}  ·  Activities: ${state.activities.size}\n" +
                    "Battery Mode: ${state.config.batteryMode.label}\n" +
                    "Privacy: Zero Internet · Zero Mic · Zero Accessibility",
                color = UmbraPalette.TextSecondary,
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(6.dp))
            ConfigToggle("Enable Dynamic Island", state.config.enabled) { v ->
                onUpdate { it.copy(enabled = v) }
            }
        }
    }
}

@Composable
internal fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(UmbraPalette.Card)
            .border(1.dp, UmbraPalette.Divider, RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title.uppercase(),
            color = UmbraPalette.TextMuted,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.2.sp
        )
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
internal fun ConfigToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color.White)
        )
    }
}

@Composable
internal fun ConfigSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    formatted: String,
    onChange: (Float) -> Unit
) {
    Column(Modifier.padding(vertical = 2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White, fontSize = 13.sp)
            Text(formatted, color = UmbraPalette.TextSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color(0x33FFFFFF)
            )
        )
    }
}

@Composable
private fun StatusRow(
    title: String,
    subtitle: String,
    ok: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = if (ok) UmbraPalette.LiveGreen else UmbraPalette.TextSecondary, fontSize = 11.5.sp)
        }
        Spacer(Modifier.width(8.dp))
        SmallPill(buttonLabel, highlighted = !ok, onClick = onClick)
    }
}
