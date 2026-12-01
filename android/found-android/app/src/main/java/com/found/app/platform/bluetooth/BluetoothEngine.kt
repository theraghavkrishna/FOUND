package com.found.app.platform.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.found.app.domain.model.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class PairedAudioCandidate(
    val name: String,
    val address: String,
    val isCurrentlyConnected: Boolean,
    val batteryPercent: Int?
)

/**
 * Hardware-honest Bluetooth & BLE adapter abstraction.
 * Handles Classic BT profiles (A2DP/Headset), bonded audio discovery,
 * rolling EMA-smoothed BLE RSSI scanning, Hardware Lab raw packet telemetry,
 * and safe audible chime fallback when earbuds are outside the ear.
 */
@Singleton
class BluetoothEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter
    private val audioManager: AudioManager? =
        context.getSystemService(AudioManager::class.java)

    private val _labReadings = MutableStateFlow<List<HardwareLabReading>>(emptyList())
    val labReadings: StateFlow<List<HardwareLabReading>> = _labReadings.asStateFlow()

    private val _latestTargetBle = MutableStateFlow<BleSighting?>(null)
    val latestTargetBle: StateFlow<BleSighting?> = _latestTargetBle.asStateFlow()

    private var activeScanCallback: ScanCallback? = null
    private var smoothedRssi: Double? = null

    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    fun isAirplaneModeOn(): Boolean =
        Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun getBondedAudioCandidates(): List<PairedAudioCandidate> {
        if (!hasConnectPermission() || !isBluetoothEnabled()) return emptyList()
        val bonded = adapter?.bondedDevices ?: emptySet()
        return bonded
            .filter { dev ->
                val major = dev.bluetoothClass?.majorDeviceClass
                major == BluetoothClass.Device.Major.AUDIO_VIDEO ||
                    major == BluetoothClass.Device.Major.UNCATEGORIZED ||
                    dev.name?.isNotBlank() == true
            }
            .map { dev ->
                PairedAudioCandidate(
                    name = dev.name ?: "Bluetooth Audio (${dev.address.takeLast(5)})",
                    address = dev.address,
                    isCurrentlyConnected = isDeviceConnected(dev),
                    batteryPercent = readBatteryPercent(dev)
                )
            }
            .sortedByDescending { it.isCurrentlyConnected }
    }

    @SuppressLint("MissingPermission")
    fun isDeviceConnectedByAddress(macAddress: String): Boolean {
        if (!hasConnectPermission() || !isBluetoothEnabled()) return false
        val device = adapter?.bondedDevices?.firstOrNull { it.address.equals(macAddress, ignoreCase = true) }
            ?: return false
        return isDeviceConnected(device)
    }

    @SuppressLint("MissingPermission")
    fun readBatteryForAddress(macAddress: String): Int? {
        if (!hasConnectPermission() || !isBluetoothEnabled()) return null
        val device = adapter?.bondedDevices?.firstOrNull { it.address.equals(macAddress, ignoreCase = true) }
            ?: return null
        return readBatteryPercent(device)
    }

    fun isBluetoothAudioRouted(): Boolean {
        val devices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS) ?: return false
        return devices.any {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
    }

    @SuppressLint("MissingPermission")
    fun profileDeviceCapabilities(macAddress: String, bleObserved: Boolean): DeviceCapabilities {
        val battery = readBatteryForAddress(macAddress)
        val tier = when {
            bleObserved -> CapabilityTier.LEVEL_3_LIVE_HUNT
            else -> CapabilityTier.LEVEL_1_MEMORY
        }
        return DeviceCapabilities(
            tier = tier,
            separateBudDetection = CapabilitySupport.PARTIALLY_SUPPORTED,
            caseDetection = if (bleObserved) CapabilitySupport.PARTIALLY_SUPPORTED else CapabilitySupport.UNSUPPORTED,
            bleLiveScan = if (bleObserved) CapabilitySupport.SUPPORTED else CapabilitySupport.PARTIALLY_SUPPORTED,
            batteryReporting = if (battery != null) CapabilitySupport.SUPPORTED else CapabilitySupport.UNSUPPORTED,
            ringSupported = if (isDeviceConnectedByAddress(macAddress)) CapabilitySupport.PARTIALLY_SUPPORTED else CapabilitySupport.UNSUPPORTED,
            notes = buildString {
                append("Classic ACL profile active. ")
                if (bleObserved) append("BLE advertisements detected for proximity/Hunt Mode. ")
                else append("No steady BLE beacon seen during quick probe — Memory & Walk-Away active. ")
                if (battery != null) append("Battery telemetry reported ($battery%).")
                else append("Battery level not exposed by Android BT stack.")
            }
        )
    }

    fun observeAdapterAndAclChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        trySend(Unit)
        awaitClose { runCatching { context.unregisterReceiver(receiver) } }
    }

    @SuppressLint("MissingPermission")
    fun startBleScan(targetAddress: String?, targetNameHint: String?, lowLatency: Boolean) {
        stopBleScan()
        if (!isBluetoothEnabled() || !hasScanPermission()) return
        val scanner: BluetoothLeScanner = adapter?.bluetoothLeScanner ?: return

        val settings = ScanSettings.Builder()
            .setScanMode(
                if (lowLatency) ScanSettings.SCAN_MODE_LOW_LATENCY
                else ScanSettings.SCAN_MODE_LOW_POWER
            )
            .build()

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                recordScanResult(result, targetAddress, targetNameHint)
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach { recordScanResult(it, targetAddress, targetNameHint) }
            }
        }

        activeScanCallback = callback
        runCatching { scanner.startScan(null, settings, callback) }
    }

    @SuppressLint("MissingPermission")
    fun stopBleScan() {
        val cb = activeScanCallback ?: return
        activeScanCallback = null
        runCatching { adapter?.bluetoothLeScanner?.stopScan(cb) }
    }

    @SuppressLint("MissingPermission")
    private fun recordScanResult(
        result: ScanResult,
        targetAddress: String?,
        targetNameHint: String?
    ) {
        val dev = result.device ?: return
        val devName = runCatching {
            if (hasConnectPermission()) dev.name else result.scanRecord?.deviceName
        }.getOrNull() ?: result.scanRecord?.deviceName ?: "Unknown BLE"

        val mfgData = result.scanRecord?.manufacturerSpecificData
        val mfgId = if (mfgData != null && mfgData.size() > 0) mfgData.keyAt(0) else null
        val payloadBytes = if (mfgId != null) mfgData?.get(mfgId) else result.scanRecord?.bytes
        val previewHex = payloadBytes?.take(10)?.joinToString(" ") { "%02X".format(it) } ?: ""

        val serviceUuids = result.scanRecord?.serviceUuids?.map { it.uuid.toString().take(8) } ?: emptyList()

        val reading = HardwareLabReading(
            id = UUID.randomUUID().toString(),
            timestampMillis = System.currentTimeMillis(),
            deviceName = devName,
            address = dev.address,
            rssi = result.rssi,
            manufacturerId = mfgId,
            serviceUuids = serviceUuids,
            classicConnected = targetAddress != null && dev.address.equals(targetAddress, ignoreCase = true) && isDeviceConnectedByAddress(targetAddress),
            batteryPercent = if (hasConnectPermission()) readBatteryPercent(dev) else null,
            payloadPreview = previewHex
        )

        _labReadings.update { current ->
            val updated = (listOf(reading) + current.filterNot { it.address == reading.address }).take(35)
            updated
        }

        val matchesTarget = (targetAddress != null && dev.address.equals(targetAddress, ignoreCase = true)) ||
            (!targetNameHint.isNullOrBlank() && devName.contains(targetNameHint, ignoreCase = true))

        if (matchesTarget) {
            val prev = smoothedRssi
            val ema = if (prev == null) result.rssi.toDouble() else (prev * 0.68 + result.rssi * 0.32)
            smoothedRssi = ema
            _latestTargetBle.value = BleSighting(
                address = dev.address,
                name = devName,
                rssi = result.rssi,
                smoothedRssi = ema.toInt(),
                timestampMillis = System.currentTimeMillis(),
                manufacturerId = mfgId,
                payloadHex = previewHex
            )
        }
    }

    /**
     * Plays a gentle locator chime through the media route only if audio is currently routed
     * to the Bluetooth headset (safe fallback when vendor ring isn't available).
     */
    fun playSafeLocatorChime(): Boolean {
        if (!isBluetoothAudioRouted()) return false
        return runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 650)
            true
        }.getOrDefault(false)
    }

    private fun isDeviceConnected(device: BluetoothDevice): Boolean {
        return runCatching {
            val method = device.javaClass.getMethod("isConnected")
            method.invoke(device) as? Boolean ?: false
        }.getOrDefault(false)
    }

    private fun readBatteryPercent(device: BluetoothDevice): Int? {
        return runCatching {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val level = method.invoke(device) as? Int ?: -1
            if (level in 0..100) level else null
        }.getOrNull()
    }

    fun exportHardwareReport(activeDevice: DeviceProfile?): String {
        val readings = labReadings.value
        return buildString {
            appendLine("FOUND Hardware Reality Lab Report")
            appendLine("Android API: ${Build.VERSION.SDK_INT} (${Build.MODEL})")
            appendLine("Bluetooth Enabled: ${isBluetoothEnabled()}")
            appendLine("Active Device: ${activeDevice?.name ?: "None"} (${activeDevice?.macAddress ?: "-"})")
            appendLine("Capability Tier: ${activeDevice?.capabilities?.tier?.title ?: "Unprofiled"}")
            appendLine("Observed BLE Devices (${readings.size}):")
            readings.forEach { r ->
                appendLine("- ${r.deviceName} [${r.address}] RSSI=${r.rssi} dBm Mfg=$r.manufacturerId Services=${r.serviceUuids.joinToString(",")}")
            }
        }
    }
}
