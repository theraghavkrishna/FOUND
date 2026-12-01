package com.found.app.data.repository

import com.found.app.data.local.*
import com.found.app.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FoundRepository @Inject constructor(
    private val deviceDao: DeviceProfileDao,
    private val custodyDao: ObjectCustodyDao,
    private val memoryDao: MemoryEventDao,
    private val checklistDao: ChecklistDao,
    private val prefs: PreferencesStore
) {
    val devices: Flow<List<DeviceProfile>> = deviceDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val custodyMap: Flow<Map<PartId, ObjectCustody>> = custodyDao.observeAll().map { list ->
        val byId = list.map { it.toDomain() }.associateBy { it.partId }
        PartId.entries.associateWith { byId[it] ?: ObjectCustody(it) }
    }

    val timeline: Flow<List<MemoryEvent>> = memoryDao.observeRecent().map { list ->
        list.map { it.toDomain() }
    }

    val checklistState: Flow<Map<String, Boolean>> = checklistDao.observeAll().map { list ->
        list.associate { it.itemKey to it.checked }
    }

    val onboardingDone: Flow<Boolean> = prefs.onboardingDone
    val protectionMode: Flow<ProtectionMode> = prefs.protectionMode
    val protectionPaused: Flow<Boolean> = prefs.protectionPaused
    val preferDarkTheme: Flow<Boolean?> = prefs.preferDarkTheme

    suspend fun getActiveDevice(): DeviceProfile? = deviceDao.getActive()?.toDomain()

    suspend fun getCustodySnapshot(): Map<PartId, ObjectCustody> {
        val byId = custodyDao.getAllOnce().associate {
            val domain = it.toDomain()
            domain.partId to domain
        }
        return PartId.entries.associateWith { byId[it] ?: ObjectCustody(it) }
    }

    suspend fun getRecentTimelineOnce(): List<MemoryEvent> =
        memoryDao.getRecentOnce().map { it.toDomain() }

    suspend fun saveDevice(profile: DeviceProfile) {
        deviceDao.upsert(profile.toEntity())
        if (profile.isActive) {
            deviceDao.setActiveDevice(profile.id)
        }
    }

    suspend fun setActiveDevice(deviceId: String) = deviceDao.setActiveDevice(deviceId)

    suspend fun renameDevice(deviceId: String, newName: String) = deviceDao.rename(deviceId, newName)

    suspend fun deleteDevice(deviceId: String) = deviceDao.deleteById(deviceId)

    suspend fun saveCustodyMap(map: Map<PartId, ObjectCustody>) {
        custodyDao.upsertAll(map.values.map { it.toEntity() })
    }

    suspend fun recordEvent(event: MemoryEvent) {
        memoryDao.insert(event.toEntity())
    }

    suspend fun toggleChecklistItem(itemKey: String, checked: Boolean) {
        checklistDao.upsert(ChecklistProgressEntity(itemKey, checked, System.currentTimeMillis()))
    }

    suspend fun setOnboardingDone(done: Boolean) = prefs.setOnboardingDone(done)
    suspend fun setProtectionMode(mode: ProtectionMode) = prefs.setProtectionMode(mode)
    suspend fun setProtectionPaused(paused: Boolean) = prefs.setProtectionPaused(paused)
    suspend fun setPreferDarkTheme(dark: Boolean) = prefs.setPreferDarkTheme(dark)

    suspend fun deleteAllUserData() {
        custodyDao.clearAll()
        memoryDao.clearAll()
        checklistDao.clearAll()
    }
}

private fun DeviceProfileEntity.toDomain() = DeviceProfile(
    id = id,
    name = name,
    macAddress = macAddress,
    isActive = isActive,
    capabilities = DeviceCapabilities(
        tier = CapabilityTier.entries.firstOrNull { it.level == capabilityTierLevel }
            ?: CapabilityTier.LEVEL_1_MEMORY,
        separateBudDetection = CapabilitySupport.valueOf(separateBudDetection),
        caseDetection = CapabilitySupport.valueOf(caseDetection),
        bleLiveScan = CapabilitySupport.valueOf(bleLiveScan),
        batteryReporting = CapabilitySupport.valueOf(batteryReporting),
        ringSupported = CapabilitySupport.valueOf(ringSupported),
        notes = capabilityNotes
    ),
    createdAtMillis = createdAtMillis
)

private fun DeviceProfile.toEntity() = DeviceProfileEntity(
    id = id,
    name = name,
    macAddress = macAddress,
    isActive = isActive,
    capabilityTierLevel = capabilities.tier.level,
    separateBudDetection = capabilities.separateBudDetection.name,
    caseDetection = capabilities.caseDetection.name,
    bleLiveScan = capabilities.bleLiveScan.name,
    batteryReporting = capabilities.batteryReporting.name,
    ringSupported = capabilities.ringSupported.name,
    capabilityNotes = capabilities.notes,
    createdAtMillis = createdAtMillis
)

private fun ObjectCustodyEntity.toDomain(): ObjectCustody {
    val pId = PartId.valueOf(partId)
    return ObjectCustody(
        partId = pId,
        state = CustodyState.valueOf(state),
        confidence = ConfidenceLevel.valueOf(confidence),
        risk = RiskLevel.valueOf(risk),
        batteryPercent = batteryPercent,
        rssi = rssi,
        isDetectable = isDetectable,
        lastSeenMillis = lastSeenMillis,
        lastSeenPlaceLabel = lastSeenPlaceLabel,
        lastSeenLat = lastSeenLat,
        lastSeenLng = lastSeenLng,
        isLocationApproximate = isLocationApproximate,
        exception = IntentionalException(
            type = IntentionalExceptionType.valueOf(exceptionType),
            expiresAtMillis = exceptionExpiresAtMillis,
            anchorPlaceLabel = exceptionAnchorPlace
        ),
        statusDetail = statusDetail
    )
}

private fun ObjectCustody.toEntity() = ObjectCustodyEntity(
    partId = partId.name,
    state = state.name,
    confidence = confidence.name,
    risk = risk.name,
    batteryPercent = batteryPercent,
    rssi = rssi,
    isDetectable = isDetectable,
    lastSeenMillis = lastSeenMillis,
    lastSeenPlaceLabel = lastSeenPlaceLabel,
    lastSeenLat = lastSeenLat,
    lastSeenLng = lastSeenLng,
    isLocationApproximate = isLocationApproximate,
    exceptionType = exception.type.name,
    exceptionExpiresAtMillis = exception.expiresAtMillis,
    exceptionAnchorPlace = exception.anchorPlaceLabel,
    statusDetail = statusDetail
)

private fun MemoryEventEntity.toDomain() = MemoryEvent(
    id = id,
    timestampMillis = timestampMillis,
    part = partId?.let { runCatching { PartId.valueOf(it) }.getOrNull() },
    kind = TimelineKind.valueOf(kind),
    title = title,
    detail = detail,
    placeLabel = placeLabel,
    lat = lat,
    lng = lng,
    confidence = ConfidenceLevel.valueOf(confidence)
)

private fun MemoryEvent.toEntity() = MemoryEventEntity(
    id = id,
    timestampMillis = timestampMillis,
    partId = part?.name,
    kind = kind.name,
    title = title,
    detail = detail,
    placeLabel = placeLabel,
    lat = lat,
    lng = lng,
    confidence = confidence.name
)
