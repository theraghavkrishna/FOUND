package com.found.app.domain.engine

import com.found.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class StateEngineTest {

    private val engine = StateEngine()

    private fun healthySnapshot(
        now: Long = 100_000L,
        classicConnected: Boolean = true,
        motion: OwnerMotion = OwnerMotion.STATIONARY,
        displacement: Float = 0f,
        disconnectSec: Long = 0L,
        stationaryDisconnect: Boolean = true,
        btEnabled: Boolean = true
    ) = TelemetrySnapshot(
        nowMillis = now,
        device = DeviceProfile("d1", "Daily TWS", "AA:BB:CC:DD:EE:FF", true),
        classicConnected = classicConnected,
        audioRouted = classicConnected,
        ownerLocation = LocationPoint(12.9, 77.6, "Study Desk", 12f, now),
        ownerMotion = motion,
        displacementMetersFromAnchor = displacement,
        lastDisconnectWasStationary = stationaryDisconnect,
        disconnectDurationSeconds = disconnectSec,
        health = ProtectionHealth(
            status = if (btEnabled) ProtectionHealthStatus.ACTIVE else ProtectionHealthStatus.PAUSED,
            bluetoothEnabled = btEnabled,
            deviceSelected = true,
            notificationsEnabled = true,
            locationGranted = true,
            backgroundUnrestricted = true
        )
    )

    @Test
    fun transientBlipDoesNotFlipSafeToLost() {
        val initial = engine.evaluate(emptyMap(), healthySnapshot(now = 10_000L, classicConnected = true))
        assertEquals(CustodyState.IN_USE, initial[PartId.RIGHT]?.state)

        // 8-second Bluetooth blip -> stays Safe/checking, no false loss
        val afterBlip = engine.evaluate(
            initial,
            healthySnapshot(now = 18_000L, classicConnected = false, motion = OwnerMotion.WALKING, disconnectSec = 8L)
        )
        assertEquals(RiskLevel.SAFE, afterBlip[PartId.RIGHT]?.risk)
    }

    @Test
    fun stationaryDisconnectInfersLikelyStoredInCase() {
        val initial = engine.evaluate(emptyMap(), healthySnapshot(now = 10_000L, classicConnected = true))
        val afterCaseClose = engine.evaluate(
            initial,
            healthySnapshot(
                now = 55_000L,
                classicConnected = false,
                motion = OwnerMotion.STATIONARY,
                displacement = 2f,
                disconnectSec = 45L,
                stationaryDisconnect = true
            )
        )
        assertEquals(CustodyState.STORED, afterCaseClose[PartId.RIGHT]?.state)
        assertEquals(ConfidenceLevel.LIKELY, afterCaseClose[PartId.RIGHT]?.confidence)
        assertEquals(RiskLevel.SAFE, afterCaseClose[PartId.RIGHT]?.risk)
    }

    @Test
    fun walkingAwayAfterDisconnectEscalatesToAtRiskAndLeftBehind() {
        val initial = engine.evaluate(emptyMap(), healthySnapshot(now = 10_000L, classicConnected = true))
        val atRisk = engine.evaluate(
            initial,
            healthySnapshot(
                now = 60_000L,
                classicConnected = false,
                motion = OwnerMotion.WALKING,
                displacement = 45f,
                disconnectSec = 50L,
                stationaryDisconnect = false
            )
        )
        assertEquals(CustodyState.AT_RISK, atRisk[PartId.RIGHT]?.state)
        assertEquals(RiskLevel.AT_RISK, atRisk[PartId.RIGHT]?.risk)

        val lost = engine.evaluate(
            atRisk,
            healthySnapshot(
                now = 120_000L,
                classicConnected = false,
                motion = OwnerMotion.WALKING,
                displacement = 95f,
                disconnectSec = 110L,
                stationaryDisconnect = false
            )
        )
        assertEquals(CustodyState.LEFT_BEHIND, lost[PartId.RIGHT]?.state)
        assertEquals(RiskLevel.LOST, lost[PartId.RIGHT]?.risk)
    }

    @Test
    fun bluetoothOffPausesProtectionWithoutFalseLost() {
        val initial = engine.evaluate(emptyMap(), healthySnapshot(now = 10_000L, classicConnected = true))
        val btOff = engine.evaluate(initial, healthySnapshot(now = 20_000L, btEnabled = false))
        assertEquals(RiskLevel.PAUSED, btOff[PartId.LEFT]?.risk)
        assertEquals(CustodyState.LAST_SEEN, btOff[PartId.LEFT]?.state)
    }
}
