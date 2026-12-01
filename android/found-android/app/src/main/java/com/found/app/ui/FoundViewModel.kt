package com.found.app.ui

import android.content.Context
import android.os.PowerManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.found.app.data.repository.FoundRepository
import com.found.app.domain.engine.*
import com.found.app.domain.model.*
import com.found.app.platform.bluetooth.BluetoothEngine
import com.found.app.platform.bluetooth.PairedAudioCandidate
import com.found.app.platform.location.LocationProvider
import com.found.app.platform.notifications.AndroidNotifier
import com.found.app.platform.service.ProtectionMonitorService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class AppDestination {
    PROTECT,
    FIND,
    HISTORY,
    DEVICES,
    LAB
}

data class FoundUiState(
    val onboardingDone: Boolean = false,
    val activeDevice: DeviceProfile? = null,
    val devices: List<DeviceProfile> = emptyList(),
    val bondedCandidates: List<PairedAudioCandidate> = emptyList(),
    val parts: Map<PartId, ObjectCustody> = PartId.entries.associateWith { ObjectCustody(it) },
    val overallRisk: RiskLevel = RiskLevel.SAFE,
    val heroTitle: String = "Everything is accounted for.",
    val heroSubtitle: String = "Checking your earbuds...",
    val protectionMode: ProtectionMode = ProtectionMode.BALANCED,
    val protectionPaused: Boolean = false,
    val preferDarkTheme: Boolean? = null,
    val health: ProtectionHealth = ProtectionHealth(
        status = ProtectionHealthStatus.LIMITED,
        bluetoothEnabled = true,
        deviceSelected = false,
        notificationsEnabled = false,
        locationGranted = false,
        backgroundUnrestricted = false
    ),
    val selectedFindTarget: FindTarget? = null,
    val recoveryPlan: RecoveryPlan? = null,
    val huntScanning: Boolean = false,
    val previousHuntRssi: Int? = null,
    val checklistState: Map<String, Boolean> = emptyMap(),
    val timeline: List<MemoryEvent> = emptyList(),
    val labReadings: List<HardwareLabReading> = emptyList(),
    val labScanning: Boolean = false,
    val ringFeedbackMessage: String? = null
)

sealed interface FoundNavEvent {
    data class OpenTab(val destination: AppDestination) : FoundNavEvent
}

@HiltViewModel
class FoundViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: FoundRepository,
    private val bluetoothEngine: BluetoothEngine,
    private val locationProvider: LocationProvider,
    private val notifier: AndroidNotifier
) : ViewModel() {

    private val stateEngine = StateEngine()
    private val riskEngine = RiskEngine()
    private val memoryEngine = MemoryEngine()
    private val recoveryEngine = RecoveryEngine(memoryEngine)

    private val _selectedFindTarget = MutableStateFlow<FindTarget?>(null)
    private val _huntScanning = MutableStateFlow(false)
    private val _labScanning = MutableStateFlow(false)
    private val _previousHuntRssi = MutableStateFlow<Int?>(null)
    private val _bondedCandidates = MutableStateFlow<List<PairedAudioCandidate>>(emptyList())
    private val _ringFeedback = MutableStateFlow<String?>(null)

    private val _navEvents = Channel<FoundNavEvent>(Channel.BUFFERED)
    val navEvents = _navEvents.receiveAsFlow()

    val uiState: StateFlow<FoundUiState> = combine(
        repository.onboardingDone,
        repository.devices,
        repository.custodyMap,
        repository.timeline,
        repository.checklistState,
        repository.protectionMode,
        repository.protectionPaused,
        repository.preferDarkTheme,
        bluetoothEngine.labReadings,
        bluetoothEngine.latestTargetBle,
        _selectedFindTarget,
        _huntScanning,
        _labScanning,
        _previousHuntRssi,
        _bondedCandidates,
        _ringFeedback
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val onboardingDone = values[0] as Boolean
        val devices = values[1] as List<DeviceProfile>
        val custody = values[2] as Map<PartId, ObjectCustody>
        val timeline = values[3] as List<MemoryEvent>
        val checklist = values[4] as Map<String, Boolean>
        val mode = values[5] as ProtectionMode
        val paused = values[6] as Boolean
        val darkPref = values[7] as Boolean?
        val labReadings = values[8] as List<HardwareLabReading>
        val targetBle = values[9] as BleSighting?
        val findTarget = values[10] as FindTarget?
        val huntScanning = values[11] as Boolean
        val labScanning = values[12] as Boolean
        val prevHuntRssi = values[13] as Int?
        val bonded = values[14] as List<PairedAudioCandidate>
        val ringFeedback = values[15] as String?

        val activeDevice = devices.firstOrNull { it.isActive } ?: devices.firstOrNull()
        val health = computeHealth(activeDevice != null, paused)

        val telemetry = TelemetrySnapshot(
            nowMillis = System.currentTimeMillis(),
            device = activeDevice,
            classicConnected = activeDevice?.let { bluetoothEngine.isDeviceConnectedByAddress(it.macAddress) } ?: false,
            audioRouted = bluetoothEngine.isBluetoothAudioRouted(),
            classicBatteryPercent = activeDevice?.let { bluetoothEngine.readBatteryForAddress(it.macAddress) },
            bleSighting = targetBle,
            health = health
        )

        val assessment = riskEngine.assess(custody, telemetry, mode)

        val plan = findTarget?.let { target ->
            recoveryEngine.buildPlan(
                target = target,
                parts = custody,
                capabilities = activeDevice?.capabilities ?: DeviceCapabilities(),
                recentHistory = timeline,
                previousRssi = prevHuntRssi,
                currentRssi = targetBle?.smoothedRssi
            )
        }

        FoundUiState(
            onboardingDone = onboardingDone,
            activeDevice = activeDevice,
            devices = devices,
            bondedCandidates = bonded,
            parts = custody,
            overallRisk = assessment.overallRisk,
            heroTitle = assessment.heroTitle,
            heroSubtitle = assessment.heroSubtitle,
            protectionMode = mode,
            protectionPaused = paused,
            preferDarkTheme = darkPref,
            health = health,
            selectedFindTarget = findTarget,
            recoveryPlan = plan,
            huntScanning = huntScanning,
            previousHuntRssi = prevHuntRssi,
            checklistState = checklist,
            timeline = timeline,
            labReadings = labReadings,
            labScanning = labScanning,
            ringFeedbackMessage = ringFeedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FoundUiState()
    )

    init {
        refreshBondedDevices()
        viewModelScope.launch {
            bluetoothEngine.observeAdapterAndAclChanges().collect {
                refreshBondedDevices()
                reconcileNow()
            }
        }
        viewModelScope.launch {
            bluetoothEngine.latestTargetBle.collect { sighting ->
                if (sighting != null) {
                    _previousHuntRssi.value = uiState.value.parts[PartId.RIGHT]?.rssi ?: sighting.smoothedRssi
                }
            }
        }
    }

    fun refreshBondedDevices() {
        _bondedCandidates.value = bluetoothEngine.getBondedAudioCandidates()
    }

    fun reconcileNow() {
        viewModelScope.launch {
            val active = repository.getActiveDevice() ?: return@launch
            val paused = repository.protectionPaused.first()
            val health = computeHealth(deviceSelected = true, userPaused = paused)
            val loc = locationProvider.getCurrentLocationPoint()
            val now = System.currentTimeMillis()
            val connected = bluetoothEngine.isDeviceConnectedByAddress(active.macAddress)
            val telemetry = TelemetrySnapshot(
                nowMillis = now,
                device = active,
                classicConnected = connected,
                audioRouted = bluetoothEngine.isBluetoothAudioRouted(),
                classicBatteryPercent = bluetoothEngine.readBatteryForAddress(active.macAddress),
                bleSighting = bluetoothEngine.latestTargetBle.value,
                ownerLocation = loc,
                health = health
            )
            val prev = repository.getCustodySnapshot()
            val next = stateEngine.evaluate(prev, telemetry)
            repository.saveCustodyMap(next)
        }
    }

    fun completeOnboarding(
        selectedCandidate: PairedAudioCandidate?,
        customName: String,
        mode: ProtectionMode
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val name = customName.ifBlank { selectedCandidate?.name ?: "My Earbuds" }
            val mac = selectedCandidate?.address ?: "00:00:00:00:00:00"
            val bleSeen = bluetoothEngine.latestTargetBle.value != null
            val capabilities = bluetoothEngine.profileDeviceCapabilities(mac, bleSeen)

            val profile = DeviceProfile(
                id = UUID.randomUUID().toString(),
                name = name,
                macAddress = mac,
                isActive = true,
                capabilities = capabilities,
                createdAtMillis = now
            )

            repository.saveDevice(profile)
            repository.setProtectionMode(mode)
            repository.setOnboardingDone(true)

            val loc = locationProvider.getCurrentLocationPoint()
            val place = loc?.label ?: "Current location"
            val connected = selectedCandidate?.isCurrentlyConnected == true

            val initialCustody = mapOf(
                PartId.LEFT to ObjectCustody(
                    partId = PartId.LEFT,
                    state = if (connected) CustodyState.IN_USE else CustodyState.LAST_SEEN,
                    confidence = if (connected) ConfidenceLevel.CONFIRMED else ConfidenceLevel.LAST_KNOWN,
                    risk = RiskLevel.SAFE,
                    batteryPercent = selectedCandidate?.batteryPercent,
                    isDetectable = connected,
                    lastSeenMillis = now,
                    lastSeenPlaceLabel = place,
                    lastSeenLat = loc?.lat,
                    lastSeenLng = loc?.lng,
                    statusDetail = if (connected) "Connected with you" else "Calibrated · Ready to monitor"
                ),
                PartId.RIGHT to ObjectCustody(
                    partId = PartId.RIGHT,
                    state = if (connected) CustodyState.IN_USE else CustodyState.LAST_SEEN,
                    confidence = if (connected) ConfidenceLevel.CONFIRMED else ConfidenceLevel.LAST_KNOWN,
                    risk = RiskLevel.SAFE,
                    batteryPercent = selectedCandidate?.batteryPercent,
                    isDetectable = connected,
                    lastSeenMillis = now,
                    lastSeenPlaceLabel = place,
                    lastSeenLat = loc?.lat,
                    lastSeenLng = loc?.lng,
                    statusDetail = if (connected) "Connected with you" else "Calibrated · Ready to monitor"
                ),
                PartId.CASE to ObjectCustody(
                    partId = PartId.CASE,
                    state = CustodyState.NEARBY,
                    confidence = ConfidenceLevel.LIKELY,
                    risk = RiskLevel.SAFE,
                    lastSeenMillis = now,
                    lastSeenPlaceLabel = place,
                    lastSeenLat = loc?.lat,
                    lastSeenLng = loc?.lng,
                    statusDetail = "Co-located at setup"
                )
            )
            repository.saveCustodyMap(initialCustody)
            repository.recordEvent(
                memoryEngine.buildTransitionEvent(
                    partId = null,
                    kind = TimelineKind.SAFE,
                    title = "Protection calibrated for $name",
                    detail = capabilities.notes,
                    placeLabel = place,
                    lat = loc?.lat,
                    lng = loc?.lng,
                    confidence = ConfidenceLevel.CONFIRMED,
                    nowMillis = now
                )
            )

            ProtectionMonitorService.start(context)
        }
    }

    fun addOrActivateDevice(candidate: PairedAudioCandidate) {
        viewModelScope.launch {
            val profile = DeviceProfile(
                id = UUID.randomUUID().toString(),
                name = candidate.name,
                macAddress = candidate.address,
                isActive = true,
                capabilities = bluetoothEngine.profileDeviceCapabilities(
                    candidate.address,
                    bluetoothEngine.latestTargetBle.value != null
                )
            )
            repository.saveDevice(profile)
            reconcileNow()
        }
    }

    fun activateDevice(deviceId: String) {
        viewModelScope.launch {
            repository.setActiveDevice(deviceId)
            reconcileNow()
        }
    }

    fun renameDevice(deviceId: String, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { repository.renameDevice(deviceId, newName.trim()) }
    }

    fun deleteDevice(deviceId: String) {
        viewModelScope.launch { repository.deleteDevice(deviceId) }
    }

    fun setProtectionMode(mode: ProtectionMode) {
        viewModelScope.launch { repository.setProtectionMode(mode) }
    }

    fun toggleProtectionPaused() {
        viewModelScope.launch {
            val next = !uiState.value.protectionPaused
            repository.setProtectionPaused(next)
            if (next) ProtectionMonitorService.stop(context)
            else ProtectionMonitorService.start(context)
        }
    }

    fun toggleThemePreference() {
        viewModelScope.launch {
            val curr = uiState.value.preferDarkTheme ?: false
            repository.setPreferDarkTheme(!curr)
        }
    }

    fun applyIntentionalException(partId: PartId?, type: IntentionalExceptionType) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val expires = when (type) {
                IntentionalExceptionType.NONE -> 0L
                IntentionalExceptionType.TRAVEL_MODE -> now + 8 * 60 * 60 * 1000L
                else -> now + 4 * 60 * 60 * 1000L
            }
            val current = repository.getCustodySnapshot().toMutableMap()
            val targets = if (partId != null) listOf(partId) else PartId.entries
            targets.forEach { id ->
                val prev = current[id] ?: ObjectCustody(id)
                current[id] = prev.copy(
                    risk = RiskLevel.SAFE,
                    state = if (type == IntentionalExceptionType.STORED_MANUALLY) CustodyState.STORED else prev.state,
                    exception = IntentionalException(type, expires, prev.lastSeenPlaceLabel),
                    statusDetail = if (type == IntentionalExceptionType.NONE) {
                        "Monitoring resumed"
                    } else {
                        "${type.label} · Temporary exception"
                    }
                )
            }
            repository.saveCustodyMap(current)
            repository.recordEvent(
                memoryEngine.buildTransitionEvent(
                    partId = partId,
                    kind = TimelineKind.SUPPRESSED,
                    title = type.label,
                    detail = "Temporary exception set (auto-expires so no permanent blind spots are created).",
                    placeLabel = current[targets.first()]?.lastSeenPlaceLabel ?: "Current location",
                    lat = current[targets.first()]?.lastSeenLat,
                    lng = current[targets.first()]?.lastSeenLng,
                    confidence = ConfidenceLevel.CONFIRMED,
                    nowMillis = now
                )
            )
            notifier.cancelSeparationAlert()
        }
    }

    fun selectFindTarget(target: FindTarget?) {
        _selectedFindTarget.value = target
        if (target != null) {
            startHuntScan()
        } else {
            stopHuntScan()
        }
    }

    fun openFindFor(target: FindTarget) {
        selectFindTarget(target)
        viewModelScope.launch {
            _navEvents.send(FoundNavEvent.OpenTab(AppDestination.FIND))
        }
    }

    fun startHuntScan() {
        val active = uiState.value.activeDevice
        _huntScanning.value = true
        bluetoothEngine.startBleScan(
            targetAddress = active?.macAddress,
            targetNameHint = active?.name,
            lowLatency = true
        )
    }

    fun stopHuntScan() {
        _huntScanning.value = false
        bluetoothEngine.stopBleScan()
    }

    fun toggleLabScan() {
        if (_labScanning.value) {
            _labScanning.value = false
            bluetoothEngine.stopBleScan()
        } else {
            val active = uiState.value.activeDevice
            _labScanning.value = true
            bluetoothEngine.startBleScan(
                targetAddress = active?.macAddress,
                targetNameHint = active?.name,
                lowLatency = true
            )
        }
    }

    fun ringTarget() {
        val played = bluetoothEngine.playSafeLocatorChime()
        _ringFeedback.value = if (played) {
            "Played gentle locator chime via Bluetooth audio route."
        } else {
            "Audio route isn't connected right now — use Hunt Mode or Last Known Location instead."
        }
    }

    fun clearRingFeedback() {
        _ringFeedback.value = null
    }

    fun toggleChecklist(item: String) {
        viewModelScope.launch {
            val next = !(uiState.value.checklistState[item] ?: false)
            repository.toggleChecklistItem(item, next)
        }
    }

    fun markRecovered(target: FindTarget) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val loc = locationProvider.getCurrentLocationPoint()
            val place = loc?.label ?: "Current location"
            val current = repository.getCustodySnapshot().toMutableMap()
            val targets = when (target) {
                FindTarget.LEFT -> listOf(PartId.LEFT)
                FindTarget.RIGHT -> listOf(PartId.RIGHT)
                FindTarget.CASE -> listOf(PartId.CASE)
                FindTarget.EVERYTHING -> PartId.entries
            }
            targets.forEach { id ->
                val prev = current[id] ?: ObjectCustody(id)
                current[id] = prev.copy(
                    state = if (id == PartId.CASE) CustodyState.NEARBY else CustodyState.STORED,
                    confidence = ConfidenceLevel.CONFIRMED,
                    risk = RiskLevel.SAFE,
                    lastSeenMillis = now,
                    lastSeenPlaceLabel = place,
                    lastSeenLat = loc?.lat ?: prev.lastSeenLat,
                    lastSeenLng = loc?.lng ?: prev.lastSeenLng,
                    exception = IntentionalException(),
                    statusDetail = "Recovered · Accounted for"
                )
            }
            repository.saveCustodyMap(current)
            repository.recordEvent(
                memoryEngine.buildTransitionEvent(
                    partId = if (targets.size == 1) targets.first() else null,
                    kind = TimelineKind.RECOVERED,
                    title = "${target.displayName} recovered",
                    detail = "Confirmed back with you. Protection restored.",
                    placeLabel = place,
                    lat = loc?.lat,
                    lng = loc?.lng,
                    confidence = ConfidenceLevel.CONFIRMED,
                    nowMillis = now
                )
            )
            stopHuntScan()
            _selectedFindTarget.value = null
            _navEvents.send(FoundNavEvent.OpenTab(AppDestination.PROTECT))
        }
    }

    fun exportHardwareReport(): String = bluetoothEngine.exportHardwareReport(uiState.value.activeDevice)

    fun clearAllHistory() {
        viewModelScope.launch { repository.deleteAllUserData() }
    }

    private fun computeHealth(deviceSelected: Boolean, userPaused: Boolean): ProtectionHealth {
        val btOk = bluetoothEngine.isBluetoothEnabled()
        val airplane = bluetoothEngine.isAirplaneModeOn()
        val notifOk = notifier.hasNotificationPermission()
        val locOk = locationProvider.hasLocationPermission()
        val pm = context.getSystemService(PowerManager::class.java)
        val bgUnrestricted = pm?.isIgnoringBatteryOptimizations(context.packageName) == true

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
}
