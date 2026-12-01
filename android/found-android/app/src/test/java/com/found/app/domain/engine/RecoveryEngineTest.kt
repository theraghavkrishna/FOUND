package com.found.app.domain.engine

import com.found.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class RecoveryEngineTest {

    private val engine = RecoveryEngine()

    @Test
    fun unreachableObjectFallsBackToDetectiveChecklist() {
        val parts = mapOf(
            PartId.RIGHT to ObjectCustody(
                partId = PartId.RIGHT,
                state = CustodyState.LAST_SEEN,
                confidence = ConfidenceLevel.LAST_KNOWN,
                risk = RiskLevel.LOST,
                isDetectable = false,
                lastSeenMillis = 50_000L,
                lastSeenPlaceLabel = "Library"
            )
        )
        val plan = engine.buildPlan(
            target = FindTarget.RIGHT,
            parts = parts,
            capabilities = DeviceCapabilities(tier = CapabilityTier.LEVEL_3_LIVE_HUNT),
            recentHistory = emptyList(),
            previousRssi = null,
            currentRssi = null
        )

        assertFalse(plan.useHuntMode)
        assertEquals(SignalTier.OFFLINE, plan.signalTier)
        assertTrue(plan.adaptiveChecklist.isNotEmpty())
        assertTrue(plan.likelyAreas.any { it.placeLabel == "Library" })
    }

    @Test
    fun reachableBleObjectLaunchesHuntModeWithQualitativeTrend() {
        val parts = mapOf(
            PartId.RIGHT to ObjectCustody(
                partId = PartId.RIGHT,
                state = CustodyState.NEARBY,
                confidence = ConfidenceLevel.CONFIRMED,
                risk = RiskLevel.AT_RISK,
                isDetectable = true,
                rssi = -58,
                lastSeenMillis = 50_000L,
                lastSeenPlaceLabel = "Hostel Room"
            )
        )
        val plan = engine.buildPlan(
            target = FindTarget.RIGHT,
            parts = parts,
            capabilities = DeviceCapabilities(tier = CapabilityTier.LEVEL_3_LIVE_HUNT),
            recentHistory = emptyList(),
            previousRssi = -72,
            currentRssi = -58
        )

        assertTrue(plan.useHuntMode)
        assertEquals(SignalTier.STRONG, plan.signalTier)
        assertEquals(SignalTrend.IMPROVING, plan.signalTrend)
    }
}
