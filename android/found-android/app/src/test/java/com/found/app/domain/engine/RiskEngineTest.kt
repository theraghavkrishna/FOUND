package com.found.app.domain.engine

import com.found.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class RiskEngineTest {

    private val engine = RiskEngine()

    private fun baseParts(rightRisk: RiskLevel = RiskLevel.SAFE) = mapOf(
        PartId.LEFT to ObjectCustody(PartId.LEFT, CustodyState.IN_USE, ConfidenceLevel.CONFIRMED, RiskLevel.SAFE),
        PartId.RIGHT to ObjectCustody(PartId.RIGHT, CustodyState.AT_RISK, ConfidenceLevel.LAST_KNOWN, rightRisk, lastSeenPlaceLabel = "Study Desk"),
        PartId.CASE to ObjectCustody(PartId.CASE, CustodyState.NEARBY, ConfidenceLevel.CONFIRMED, RiskLevel.SAFE)
    )

    private fun telemetry(motion: OwnerMotion, displacement: Float) = TelemetrySnapshot(
        nowMillis = 100_000L,
        device = DeviceProfile("d1", "Daily TWS", "AA:BB", true),
        classicConnected = false,
        audioRouted = false,
        ownerMotion = motion,
        displacementMetersFromAnchor = displacement,
        disconnectDurationSeconds = 55L,
        health = ProtectionHealth(ProtectionHealthStatus.ACTIVE, true, true, true, true, true)
    )

    @Test
    fun walkingAwayTriggersAtRiskInBalancedMode() {
        val res = engine.assess(
            baseParts(RiskLevel.AT_RISK),
            telemetry(OwnerMotion.WALKING, 50f),
            ProtectionMode.BALANCED
        )
        assertEquals(RiskLevel.AT_RISK, res.overallRisk)
        assertEquals(listOf(PartId.RIGHT), res.atRiskParts)
    }

    @Test
    fun vehicleTransitDampensSpuriousAtRisk() {
        val res = engine.assess(
            baseParts(RiskLevel.AT_RISK),
            telemetry(OwnerMotion.IN_VEHICLE, 20f),
            ProtectionMode.QUIET
        )
        assertEquals(RiskLevel.SAFE, res.overallRisk)
    }
}
