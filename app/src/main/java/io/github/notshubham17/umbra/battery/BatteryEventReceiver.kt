package io.github.notshubham17.umbra.battery

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import androidx.core.content.ContextCompat
import io.github.notshubham17.umbra.core.IslandActivity
import kotlin.math.abs

/**
 * Pure event-driven battery & screen-state receiver.
 * Never polls, never fabricates charging wattage or remaining charge time when unavailable.
 */
class BatteryEventReceiver(
    private val context: Context,
    private val onBatteryEvent: (IslandActivity.Battery) -> Unit,
    private val onScreenStateChanged: (Boolean) -> Unit,
    private val onKeyguardChanged: (Boolean) -> Unit
) {
    private val batteryManager = context.getSystemService(BatteryManager::class.java)
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val keyguardManager = context.getSystemService(KeyguardManager::class.java)

    private var registered = false
    private var lastReportedFullPercent = -1

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_POWER_CONNECTED -> {
                    lastReportedFullPercent = -1
                    emitBattery(forceCharging = true, isLow = false, isDisconnected = false)
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    lastReportedFullPercent = -1
                    emitBattery(forceCharging = false, isLow = false, isDisconnected = true)
                }
                Intent.ACTION_BATTERY_LOW -> {
                    emitBattery(forceCharging = null, isLow = true, isDisconnected = false)
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                    val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
                    if (status == BatteryManager.BATTERY_STATUS_FULL && pct >= 99 && lastReportedFullPercent != pct) {
                        lastReportedFullPercent = pct
                        emitBattery(forceCharging = false, isLow = false, isDisconnected = false, isFull = true)
                    }
                }
                Intent.ACTION_SCREEN_OFF -> {
                    onScreenStateChanged(false)
                    onKeyguardChanged(true)
                }
                Intent.ACTION_SCREEN_ON -> {
                    onScreenStateChanged(true)
                    onKeyguardChanged(keyguardManager?.isKeyguardLocked == true)
                }
                Intent.ACTION_USER_PRESENT -> {
                    onKeyguardChanged(false)
                }
            }
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_LOW)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            registered = true
        }
        onScreenStateChanged(powerManager?.isInteractive != false)
        onKeyguardChanged(keyguardManager?.isKeyguardLocked == true)
    }

    fun stop() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
    }

    private fun emitBattery(
        forceCharging: Boolean?,
        isLow: Boolean,
        isDisconnected: Boolean,
        isFull: Boolean = false
    ) {
        val statusIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = statusIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = statusIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percentage = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val status = statusIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = forceCharging
            ?: (status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL)

        // Only attach wattage when the kernel exposes a plausible real current & voltage
        val voltageMv = statusIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val currentUa = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
        val realWatts = if (charging && !isDisconnected && voltageMv > 0 && currentUa != 0) {
            val computed = (abs(currentUa.toDouble()) / 1_000_000.0) * (voltageMv / 1_000.0)
            computed.toFloat().takeIf { it in 2f..65f }
        } else {
            null
        }

        onBatteryEvent(
            IslandActivity.Battery(
                percentage = percentage,
                isCharging = charging && !isDisconnected,
                isFull = isFull,
                isLow = isLow,
                isDisconnectedEvent = isDisconnected,
                estimatedWatts = realWatts,
                timestampMs = System.currentTimeMillis()
            )
        )
    }
}
