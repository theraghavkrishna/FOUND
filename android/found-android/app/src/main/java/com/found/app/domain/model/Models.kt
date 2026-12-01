package com.found.app.domain.model

enum class PartId(val displayName: String, val shortName: String) {
    LEFT("Left earbud", "Left"),
    RIGHT("Right earbud", "Right"),
    CASE("Charging case", "Case")
}

enum class FindTarget(val displayName: String) {
    LEFT("Left earbud"),
    RIGHT("Right earbud"),
    CASE("Charging case"),
    EVERYTHING("Everything")
}

enum class CustodyState(val label: String) {
    IN_USE("In use"),
    STORED("Stored"),
    NEARBY("Nearby"),
    AT_RISK("At risk"),
    LEFT_BEHIND("Left behind"),
    LAST_SEEN("Last seen"),
    UNAVAILABLE("Unavailable"),
    UNKNOWN("Unknown")
}

enum class ConfidenceLevel(val label: String) {
    CONFIRMED("Confirmed"),
    LIKELY("Likely"),
    LAST_KNOWN("Last known"),
    UNKNOWN("Unknown")
}

enum class RiskLevel {
    SAFE,
    AT_RISK,
    LOST,
    PAUSED
}

enum class CapabilityTier(val level: Int, val title: String, val badge: String, val summary: String) {
    LEVEL_1_MEMORY(
        level = 1,
        title = "Level 1 · Memory",
        badge = "Universal Baseline",
        summary = "Connection history, last-detected place & time, walk-away inference, and detective recovery."
    ),
    LEVEL_2_PROXIMITY(
        level = 2,
        title = "Level 2 · Proximity",
        badge = "Nearby Signals",
        summary = "Detects nearby BLE advertisements and guides search using qualitative signal tiers."
    ),
    LEVEL_3_LIVE_HUNT(
        level = 3,
        title = "Level 3 · Live Hunt",
        badge = "Continuous Scan",
        summary = "Continuous live scanning with rolling RSSI smoothing and getting-closer guidance."
    ),
    LEVEL_4_RING(
        level = 4,
        title = "Level 4 · Ring",
        badge = "Hardware Dependent",
        summary = "Supports safe audible ping on misplaced earbud outside the ear."
    )
}

enum class CapabilitySupport(val label: String) {
    SUPPORTED("Supported"),
    PARTIALLY_SUPPORTED("Partially supported"),
    UNSUPPORTED("Unsupported")
}

enum class ProtectionMode(val title: String, val subtitle: String) {
    QUIET("Quiet", "Minimal interruptions. Best if you separate parts often."),
    BALANCED("Balanced", "Recommended. Alerts only when separation risk is meaningful."),
    PROTECTIVE("Protective", "Earlier warnings when unsecured parts stay behind.")
}

enum class IntentionalExceptionType(val label: String) {
    NONE("None"),
    LEAVING_HERE("I'm leaving it here"),
    SINGLE_EAR("Taking only one earbud"),
    STORED_MANUALLY("Everything stored"),
    PAUSED("Protection paused"),
    TRAVEL_MODE("Travel mode")
}

enum class OwnerMotion {
    STATIONARY,
    WALKING,
    IN_VEHICLE
}

enum class ProtectionHealthStatus(val headline: String) {
    ACTIVE("Protection active"),
    LIMITED("Protection limited"),
    PAUSED("Protection paused")
}

enum class SignalTier(val label: String) {
    VERY_CLOSE("Very close"),
    STRONG("Strong"),
    MODERATE("Moderate"),
    WEAK("Weak"),
    OFFLINE("Not reachable")
}

enum class SignalTrend(val guidance: String) {
    IMPROVING("Signal getting stronger — keep moving this way."),
    STABLE_STRONG("Signal strong & stable — pause and check pockets, bags, or surfaces."),
    WORSENING("Signal weakened — step back toward where it was stronger."),
    FLUCTUATING("Signal fluctuating — move slowly and check inside bags or cushions."),
    LOST("Signal unreachable — switch to Last Known Location or check nearby.")
}

data class IntentionalException(
    val type: IntentionalExceptionType = IntentionalExceptionType.NONE,
    val expiresAtMillis: Long = 0L,
    val anchorPlaceLabel: String? = null
) {
    fun isActiveAt(nowMillis: Long): Boolean =
        type != IntentionalExceptionType.NONE && (expiresAtMillis == 0L || nowMillis < expiresAtMillis)
}

data class ObjectCustody(
    val partId: PartId,
    val state: CustodyState = CustodyState.UNKNOWN,
    val confidence: ConfidenceLevel = ConfidenceLevel.UNKNOWN,
    val risk: RiskLevel = RiskLevel.SAFE,
    val batteryPercent: Int? = null,
    val rssi: Int? = null,
    val isDetectable: Boolean = false,
    val lastSeenMillis: Long = 0L,
    val lastSeenPlaceLabel: String = "Unknown location",
    val lastSeenLat: Double? = null,
    val lastSeenLng: Double? = null,
    val isLocationApproximate: Boolean = true,
    val exception: IntentionalException = IntentionalException(),
    val statusDetail: String = "Checking recent telemetry..."
)

data class DeviceCapabilities(
    val tier: CapabilityTier = CapabilityTier.LEVEL_1_MEMORY,
    val separateBudDetection: CapabilitySupport = CapabilitySupport.PARTIALLY_SUPPORTED,
    val caseDetection: CapabilitySupport = CapabilitySupport.UNSUPPORTED,
    val bleLiveScan: CapabilitySupport = CapabilitySupport.PARTIALLY_SUPPORTED,
    val batteryReporting: CapabilitySupport = CapabilitySupport.UNSUPPORTED,
    val ringSupported: CapabilitySupport = CapabilitySupport.UNSUPPORTED,
    val notes: String = "Profiled from live Bluetooth capabilities."
)

data class DeviceProfile(
    val id: String,
    val name: String,
    val macAddress: String,
    val isActive: Boolean,
    val capabilities: DeviceCapabilities = DeviceCapabilities(),
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ProtectionHealth(
    val status: ProtectionHealthStatus,
    val bluetoothEnabled: Boolean,
    val deviceSelected: Boolean,
    val notificationsEnabled: Boolean,
    val locationGranted: Boolean,
    val backgroundUnrestricted: Boolean,
    val airplaneModeOn: Boolean = false,
    val lastCheckedMillis: Long = System.currentTimeMillis()
) {
    val summaryItems: List<Pair<String, Boolean>>
        get() = listOf(
            "Bluetooth available" to bluetoothEnabled,
            "Active earbuds selected" to deviceSelected,
            "Notifications enabled" to notificationsEnabled,
            "Location memory available" to locationGranted,
            "Background monitoring unrestricted" to backgroundUnrestricted
        )
}

data class LocationPoint(
    val lat: Double,
    val lng: Double,
    val label: String,
    val accuracyMeters: Float,
    val timestampMillis: Long
)

data class BleSighting(
    val address: String,
    val name: String?,
    val rssi: Int,
    val smoothedRssi: Int,
    val timestampMillis: Long,
    val manufacturerId: Int? = null,
    val payloadHex: String = ""
)

data class TelemetrySnapshot(
    val nowMillis: Long,
    val device: DeviceProfile?,
    val classicConnected: Boolean,
    val audioRouted: Boolean,
    val classicBatteryPercent: Int? = null,
    val leftInEarHint: Boolean? = null,
    val rightInEarHint: Boolean? = null,
    val leftInCaseHint: Boolean? = null,
    val rightInCaseHint: Boolean? = null,
    val caseVisibleViaBle: Boolean = false,
    val bleSighting: BleSighting? = null,
    val ownerLocation: LocationPoint? = null,
    val ownerMotion: OwnerMotion = OwnerMotion.STATIONARY,
    val displacementMetersFromAnchor: Float = 0f,
    val lastDisconnectWasStationary: Boolean = true,
    val disconnectDurationSeconds: Long = 0L,
    val health: ProtectionHealth
)

enum class TimelineKind {
    SAFE,
    TRANSITION,
    WARNING,
    LOST,
    SUPPRESSED,
    RECOVERED,
    HEALTH
}

data class MemoryEvent(
    val id: String,
    val timestampMillis: Long,
    val part: PartId?,
    val kind: TimelineKind,
    val title: String,
    val detail: String,
    val placeLabel: String,
    val lat: Double?,
    val lng: Double?,
    val confidence: ConfidenceLevel
)

enum class NotificationIntent {
    SILENT,
    GENTLE_REMINDER,
    WALK_AWAY_ALERT,
    URGENT_ALERT,
    COMBINED_ALERT,
    DEGRADED_HEALTH,
    RECOVERY_CONFIRMED
}

data class NotificationDecision(
    val intent: NotificationIntent,
    val incidentKey: String,
    val title: String,
    val body: String,
    val affectedParts: List<PartId> = emptyList(),
    val primaryActionLabel: String = "",
    val secondaryActionLabel: String? = null,
    val tertiaryActionLabel: String? = null,
    val riskScore: Int = 0,
    val reason: String = ""
)

data class RecoveryPlan(
    val target: FindTarget,
    val useHuntMode: Boolean,
    val canRing: Boolean,
    val signalTier: SignalTier,
    val signalTrend: SignalTrend,
    val headline: String,
    val guidance: String,
    val lastSeenPlace: String,
    val lastSeenMillis: Long,
    val lastSeenLat: Double?,
    val lastSeenLng: Double?,
    val confidence: ConfidenceLevel,
    val likelyAreas: List<LikelySearchArea>,
    val adaptiveChecklist: List<String>
)

data class LikelySearchArea(
    val placeLabel: String,
    val likelihoodLabel: String,
    val reason: String,
    val timeWindow: String
)

data class HardwareLabReading(
    val id: String,
    val timestampMillis: Long,
    val deviceName: String,
    val address: String,
    val rssi: Int,
    val manufacturerId: Int?,
    val serviceUuids: List<String>,
    val classicConnected: Boolean,
    val batteryPercent: Int?,
    val payloadPreview: String
)
