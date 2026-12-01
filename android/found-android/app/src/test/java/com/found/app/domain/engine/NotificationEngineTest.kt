package com.found.app.domain.engine

import com.found.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class NotificationEngineTest {

    private val health = ProtectionHealth(ProtectionHealthStatus.ACTIVE, true, true, true, true, true)

    @Test
    fun duplicateIncidentsRespectCooldown() {
        val engine = NotificationEngine()
        val parts = mapOf(
            PartId.LEFT to ObjectCustody(PartId.LEFT, CustodyState.IN_USE, risk = RiskLevel.SAFE),
            PartId.RIGHT to ObjectCustody(PartId.RIGHT, CustodyState.AT_RISK, risk = RiskLevel.AT_RISK, lastSeenPlaceLabel = "Cafe"),
            PartId.CASE to ObjectCustody(PartId.CASE, CustodyState.NEARBY, risk = RiskLevel.SAFE)
        )
        val assessment = RiskEngine.RiskAssessment(
            overallRisk = RiskLevel.AT_RISK,
            riskScore = 70,
            atRiskParts = listOf(PartId.RIGHT),
            heroTitle = "Right earbud may be left behind",
            heroSubtitle = "Cafe",
            reasoning = "test"
        )

        val first = engine.evaluate(assessment, parts, health, 100_000L)
        assertEquals(NotificationIntent.WALK_AWAY_ALERT, first.intent)

        // 2 minutes later -> suppressed by cooldown
        val second = engine.evaluate(assessment, parts, health, 220_000L)
        assertEquals(NotificationIntent.SILENT, second.intent)
    }

    @Test
    fun multipleUnsecuredPartsProduceSingleCombinedAlert() {
        val engine = NotificationEngine()
        val parts = mapOf(
            PartId.LEFT to ObjectCustody(PartId.LEFT, CustodyState.IN_USE, risk = RiskLevel.SAFE),
            PartId.RIGHT to ObjectCustody(PartId.RIGHT, CustodyState.AT_RISK, risk = RiskLevel.AT_RISK, lastSeenPlaceLabel = "Desk"),
            PartId.CASE to ObjectCustody(PartId.CASE, CustodyState.AT_RISK, risk = RiskLevel.AT_RISK, lastSeenPlaceLabel = "Desk")
        )
        val assessment = RiskEngine.RiskAssessment(
            overallRisk = RiskLevel.AT_RISK,
            riskScore = 82,
            atRiskParts = listOf(PartId.RIGHT, PartId.CASE),
            heroTitle = "2 items",
            heroSubtitle = "Desk",
            reasoning = "test"
        )

        val decision = engine.evaluate(assessment, parts, health, 100_000L)
        assertEquals(NotificationIntent.COMBINED_ALERT, decision.intent)
        assertEquals(2, decision.affectedParts.size)
    }
}
