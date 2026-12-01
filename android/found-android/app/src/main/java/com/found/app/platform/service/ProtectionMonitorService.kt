package com.found.app.platform.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.found.app.data.repository.FoundRepository
import com.found.app.domain.engine.*
import com.found.app.domain.model.*
import com.found.app.platform.bluetooth.BluetoothEngine
import com.found.app.platform.location.LocationProvider
import com.found.app.platform.notifications.AndroidNotifier
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Foreground monitoring service for real-world protection survival.
 * Reconciles stale states on startup/process-restart rather than blindly trusting old SAFE flags.
 */
@AndroidEntryPoint
class ProtectionMonitorService : Service() {

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, ProtectionMonitorService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ProtectionMonitorService::class.java))
        }
    }

    @Inject lateinit var repository: FoundRepository
    @Inject lateinit var bluetoothEngine: BluetoothEngine
    @Inject lateinit var locationProvider: LocationProvider
    @Inject lateinit var notifier: AndroidNotifier

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateEngine = StateEngine()
    private val riskEngine = RiskEngine()
    private val notificationEngine = NotificationEngine()
    private val memoryEngine = MemoryEngine()

    private var lastConnectedAtMillis: Long = 0L
    private var lastAnchorPoint: LocationPoint? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val initialHealth = buildHealth(deviceSelected = true)
        val foreground = notifier.buildForegroundNotification(
            deviceName = "FOUND",
            health = initialHealth,
            summaryLine = "Checking your earbuds..."
        )
        startForeground(AndroidNotifier.FOREGROUND_NOTIFICATION_ID, foreground)

        scope.launch {
            runMonitoringLoop()
        }
        return START_STICKY
    }

    private suspend fun runMonitoringLoop() {
        while (scope.isActive) {
            runCatching { evaluateCycle() }
            delay(20_000L)
        }
    }

    private suspend fun evaluateCycle() {
        val activeDevice = repository.getActiveDevice()
        val pausedByUser = repository.protectionPaused.first()
        val mode = repository.protectionMode.first()
        val health = buildHealth(deviceSelected = activeDevice != null, userPaused = pausedByUser)

        if (activeDevice == null || pausedByUser) {
            val fg = notifier.buildForegroundNotification(
                deviceName = activeDevice?.name,
                health = health,
                summaryLine = if (pausedByUser) "Protection paused by user" else "Select earbuds to start protection"
            )
            startForeground(AndroidNotifier.FOREGROUND_NOTIFICATION_ID, fg)
            return
        }

        val now = System.currentTimeMillis()
        val connected = bluetoothEngine.isDeviceConnectedByAddress(activeDevice.macAddress)
        val routed = bluetoothEngine.isBluetoothAudioRouted()
        val battery = bluetoothEngine.readBatteryForAddress(activeDevice.macAddress)
        val loc = locationProvider.getCurrentLocationPoint()

        if (connected) {
            lastConnectedAtMillis = now
            if (loc != null) lastAnchorPoint = loc
        }

        val displacement = if (loc != null && lastAnchorPoint != null) {
            locationProvider.distanceMeters(
                lastAnchorPoint!!.lat,
                lastAnchorPoint!!.lng,
                loc.lat,
                loc.lng
            )
        } else 0f

        val disconnectSec = if (connected || lastConnectedAtMillis == 0L) 0L else (now - lastConnectedAtMillis) / 1000L

        val telemetry = TelemetrySnapshot(
            nowMillis = now,
            device = activeDevice,
            classicConnected = connected,
            audioRouted = routed,
            classicBatteryPercent = battery,
            bleSighting = bluetoothEngine.latestTargetBle.value,
            ownerLocation = loc,
            ownerMotion = if (displacement >= 20f) OwnerMotion.WALKING else OwnerMotion.STATIONARY,
            displacementMetersFromAnchor = displacement,
            lastDisconnectWasStationary = displacement < 12f,
            disconnectDurationSeconds = disconnectSec,
            health = health
        )

        val prevCustody = repository.getCustodySnapshot()
        val nextCustody = stateEngine.evaluate(prevCustody, telemetry)
        val assessment = riskEngine.assess(nextCustody, telemetry, mode)
        val decision = notificationEngine.evaluate(assessment, nextCustody, health, now)

        repository.saveCustodyMap(nextCustody)

        if (decision.intent != NotificationIntent.SILENT) {
            notifier.dispatch(decision)
            val kind = when (decision.intent) {
                NotificationIntent.RECOVERY_CONFIRMED -> TimelineKind.RECOVERED
                NotificationIntent.DEGRADED_HEALTH -> TimelineKind.HEALTH
                NotificationIntent.URGENT_ALERT -> TimelineKind.LOST
                else -> TimelineKind.WARNING
            }
            repository.recordEvent(
                memoryEngine.buildTransitionEvent(
                    partId = decision.affectedParts.firstOrNull(),
                    kind = kind,
                    title = decision.title,
                    detail = decision.body,
                    placeLabel = loc?.label ?: prevCustody[PartId.RIGHT]?.lastSeenPlaceLabel ?: "Recent location",
                    lat = loc?.lat,
                    lng = loc?.lng,
                    confidence = ConfidenceLevel.LIKELY,
                    nowMillis = now
                )
            )
        }

        val fg = notifier.buildForegroundNotification(
            deviceName = activeDevice.name,
            health = health,
            summaryLine = assessment.heroSubtitle
        )
        startForeground(AndroidNotifier.FOREGROUND_NOTIFICATION_ID, fg)
    }

    private fun buildHealth(deviceSelected: Boolean, userPaused: Boolean = false): ProtectionHealth {
        val btOk = bluetoothEngine.isBluetoothEnabled()
        val airplane = bluetoothEngine.isAirplaneModeOn()
        val notifOk = notifier.hasNotificationPermission()
        val locOk = locationProvider.hasLocationPermission()
        val pm = getSystemService(PowerManager::class.java)
        val bgUnrestricted = pm?.isIgnoringBatteryOptimizations(packageName) == true

        val status = when {
            userPaused || !btOk || airplane || !deviceSelected -> ProtectionHealthStatus.PAUSED
            !notifOk || !locOk || !bgUnrestricted -> ProtectionHealthStatus.LIMITED
            else -> ProtectionHealthStatus.ACTIVE
        }

        return ProtectionHealth(
            status = status,
            bluetoothEnabled = btOk,
            deviceSelected = deviceSelected,
            notificationsEnabled = notifOk,
            locationGranted = locOk,
            backgroundUnrestricted = bgUnrestricted,
            airplaneModeOn = airplane
        )
    }

    override fun onDestroy() {
        scope.cancel()
        bluetoothEngine.stopBleScan()
        super.onDestroy()
    }
}
