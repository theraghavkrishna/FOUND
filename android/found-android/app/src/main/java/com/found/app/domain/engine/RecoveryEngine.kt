package com.found.app.domain.engine

import com.found.app.domain.model.*

/**
 * Selects the best honest recovery strategy for a target object:
 * - Hunt Mode when live BLE signal is genuinely reachable
 * - Last-Known Detective + Adaptive Checklist when offline/unreachable
 * Never fabricates meter distances or compass arrows.
 */
class RecoveryEngine(
    private val memoryEngine: MemoryEngine = MemoryEngine()
) {

    fun buildPlan(
        target: FindTarget,
        parts: Map<PartId, ObjectCustody>,
        capabilities: DeviceCapabilities,
        recentHistory: List<MemoryEvent>,
        previousRssi: Int?,
        currentRssi: Int?
    ): RecoveryPlan {
        val primaryPart = when (target) {
            FindTarget.LEFT -> parts[PartId.LEFT]
            FindTarget.RIGHT -> parts[PartId.RIGHT]
            FindTarget.CASE -> parts[PartId.CASE]
            FindTarget.EVERYTHING -> {
                parts.values.firstOrNull { it.risk != RiskLevel.SAFE }
                    ?: parts[PartId.RIGHT]
                    ?: parts[PartId.LEFT]
            }
        } ?: ObjectCustody(PartId.RIGHT)

        val liveRssi = currentRssi ?: primaryPart.rssi
        val isDetectable = (primaryPart.isDetectable || liveRssi != null) &&
            capabilities.tier.level >= CapabilityTier.LEVEL_2_PROXIMITY.level

        val signalTier = toSignalTier(isDetectable, liveRssi)
        val signalTrend = toSignalTrend(isDetectable, previousRssi, liveRssi)
        val canRing = isDetectable &&
            capabilities.ringSupported == CapabilitySupport.SUPPORTED &&
            primaryPart.state != CustodyState.IN_USE &&
            target != FindTarget.CASE

        val areas = memoryEngine.buildLikelySearchAreas(
            lastPlaceLabel = primaryPart.lastSeenPlaceLabel,
            lastSeenMillis = primaryPart.lastSeenMillis,
            recentHistory = recentHistory
        )
        val checklist = memoryEngine.buildAdaptiveChecklist(primaryPart.lastSeenPlaceLabel, target)

        val headline = if (isDetectable) {
            "Searching nearby for ${target.displayName.lowercase()}"
        } else {
            "We can't reach ${target.displayName.lowercase()} right now"
        }

        val guidance = if (isDetectable) {
            signalTrend.guidance
        } else {
            "It may be out of battery, inside its closed case, or out of Bluetooth range. Use its last confirmed detection below."
        }

        return RecoveryPlan(
            target = target,
            useHuntMode = isDetectable,
            canRing = canRing,
            signalTier = signalTier,
            signalTrend = signalTrend,
            headline = headline,
            guidance = guidance,
            lastSeenPlace = primaryPart.lastSeenPlaceLabel,
            lastSeenMillis = primaryPart.lastSeenMillis,
            lastSeenLat = primaryPart.lastSeenLat,
            lastSeenLng = primaryPart.lastSeenLng,
            confidence = primaryPart.confidence,
            likelyAreas = areas,
            adaptiveChecklist = checklist
        )
    }

    private fun toSignalTier(detectable: Boolean, rssi: Int?): SignalTier {
        if (!detectable || rssi == null) return SignalTier.OFFLINE
        return when {
            rssi >= -55 -> SignalTier.VERY_CLOSE
            rssi >= -68 -> SignalTier.STRONG
            rssi >= -80 -> SignalTier.MODERATE
            else -> SignalTier.WEAK
        }
    }

    private fun toSignalTrend(detectable: Boolean, prevRssi: Int?, currRssi: Int?): SignalTrend {
        if (!detectable || currRssi == null) return SignalTrend.LOST
        if (prevRssi == null) {
            return if (currRssi >= -64) SignalTrend.STABLE_STRONG else SignalTrend.FLUCTUATING
        }
        val delta = currRssi - prevRssi
        return when {
            currRssi >= -60 && kotlin.math.abs(delta) <= 4 -> SignalTrend.STABLE_STRONG
            delta >= 4 -> SignalTrend.IMPROVING
            delta <= -5 -> SignalTrend.WORSENING
            else -> SignalTrend.FLUCTUATING
        }
    }
}
