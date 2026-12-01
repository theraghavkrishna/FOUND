package com.found.app.domain.engine

import com.found.app.domain.model.*

/**
 * Evaluates contextual separation risk across all 3 objects without panicking on transient
 * Bluetooth interruptions, stationary desk usage, or vehicle travel.
 */
class RiskEngine {

    data class RiskAssessment(
        val overallRisk: RiskLevel,
        val riskScore: Int, // 0..100
        val atRiskParts: List<PartId>,
        val heroTitle: String,
        val heroSubtitle: String,
        val reasoning: String
    )

    fun assess(
        parts: Map<PartId, ObjectCustody>,
        telemetry: TelemetrySnapshot,
        mode: ProtectionMode
    ): RiskAssessment {
        if (!telemetry.health.bluetoothEnabled || telemetry.health.airplaneModeOn || telemetry.device == null) {
            return RiskAssessment(
                overallRisk = RiskLevel.PAUSED,
                riskScore = 0,
                atRiskParts = emptyList(),
                heroTitle = "Protection paused",
                heroSubtitle = when {
                    telemetry.device == null -> "Select your earbuds to activate protection."
                    telemetry.health.airplaneModeOn -> "Airplane mode is on. Local memory remains safe."
                    else -> "Bluetooth is off. Turn Bluetooth on to resume monitoring."
                },
                reasoning = "System precondition unavailable"
            )
        }

        val left = parts[PartId.LEFT] ?: ObjectCustody(PartId.LEFT)
        val right = parts[PartId.RIGHT] ?: ObjectCustody(PartId.RIGHT)
        val casePart = parts[PartId.CASE] ?: ObjectCustody(PartId.CASE)

        val now = telemetry.nowMillis
        val activeAtRisk = parts.values.filter { part ->
            !part.exception.isActiveAt(now) &&
                (part.risk == RiskLevel.AT_RISK || part.risk == RiskLevel.LOST)
        }.map { it.partId }

        if (activeAtRisk.isEmpty()) {
            val subtitle = buildSafeSubtitle(left, right, casePart)
            return RiskAssessment(
                overallRisk = RiskLevel.SAFE,
                riskScore = 5,
                atRiskParts = emptyList(),
                heroTitle = "Everything is accounted for.",
                heroSubtitle = subtitle,
                reasoning = "All un-suppressed parts accounted for or stationary"
            )
        }

        var score = 35
        if (telemetry.ownerMotion == OwnerMotion.WALKING) score += 25
        if (telemetry.ownerMotion == OwnerMotion.IN_VEHICLE) score -= 18 // travel dampening
        if (telemetry.displacementMetersFromAnchor >= 40f) score += 20
        if (telemetry.displacementMetersFromAnchor >= 80f) score += 15
        if (telemetry.disconnectDurationSeconds >= 45L) score += 10
        if (activeAtRisk.size >= 2) score += 10

        score += when (mode) {
            ProtectionMode.QUIET -> -15
            ProtectionMode.BALANCED -> 0
            ProtectionMode.PROTECTIVE -> +15
        }
        score = score.coerceIn(0, 100)

        val anyLost = parts.values.any { it.risk == RiskLevel.LOST && !it.exception.isActiveAt(now) }
        val threshold = when (mode) {
            ProtectionMode.QUIET -> 65
            ProtectionMode.BALANCED -> 45
            ProtectionMode.PROTECTIVE -> 30
        }

        val overall = when {
            anyLost && score >= threshold -> RiskLevel.LOST
            score >= threshold -> RiskLevel.AT_RISK
            else -> RiskLevel.SAFE
        }

        val heroTitle = when {
            overall == RiskLevel.SAFE -> "Monitoring nearby separation"
            activeAtRisk.size >= 2 -> "${activeAtRisk.size} items may be left behind"
            else -> "${activeAtRisk.first().displayName} may be left behind"
        }

        val primary = parts[activeAtRisk.first()]
        val heroSubtitle = if (overall == RiskLevel.SAFE) {
            "Staying quiet while context settles."
        } else {
            "${primary?.partId?.displayName} · Last detected near ${primary?.lastSeenPlaceLabel}"
        }

        return RiskAssessment(
            overallRisk = overall,
            riskScore = score,
            atRiskParts = if (overall == RiskLevel.SAFE) emptyList() else activeAtRisk,
            heroTitle = heroTitle,
            heroSubtitle = heroSubtitle,
            reasoning = "Mode=${mode.name}, Motion=${telemetry.ownerMotion.name}, Displacement=${telemetry.displacementMetersFromAnchor.toInt()}m, Score=$score"
        )
    }

    private fun buildSafeSubtitle(
        left: ObjectCustody,
        right: ObjectCustody,
        casePart: ObjectCustody
    ): String {
        return when {
            left.state == CustodyState.IN_USE && right.state == CustodyState.IN_USE ->
                "Both earbuds in use. Nothing needs your attention."
            left.state == CustodyState.IN_USE && right.state == CustodyState.STORED ->
                "Left in use · Right in charging case."
            right.state == CustodyState.IN_USE && left.state == CustodyState.STORED ->
                "Right in use · Left in charging case."
            left.state == CustodyState.STORED && right.state == CustodyState.STORED ->
                "Both earbuds safely stored in charging case."
            left.state == CustodyState.UNKNOWN && right.state == CustodyState.UNKNOWN ->
                "Connect or test your earbuds to calibrate live status."
            else ->
                "Your earbuds are safe. Nothing needs your attention."
        }
    }
}
