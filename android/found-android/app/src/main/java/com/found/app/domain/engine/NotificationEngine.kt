package com.found.app.domain.engine

import com.found.app.domain.model.*

/**
 * Decides whether a risk assessment warrants interrupting the user.
 * Enforces cooldowns, duplicate suppression, multi-object alert bundling,
 * dismissal learning, and recovery confirmations.
 */
class NotificationEngine {

    companion object {
        const val DEFAULT_COOLDOWN_MS = 15 * 60 * 1000L // 15 min per incident
        const val DEGRADED_COOLDOWN_MS = 60 * 60 * 1000L // 1 hour
    }

    private val sentIncidentTimestamps = mutableMapOf<String, Long>()
    private var previousOverallRisk: RiskLevel = RiskLevel.SAFE
    private var lastDegradedNoticeMillis: Long = 0L

    fun evaluate(
        assessment: RiskEngine.RiskAssessment,
        parts: Map<PartId, ObjectCustody>,
        health: ProtectionHealth,
        nowMillis: Long
    ): NotificationDecision {
        // 1. Degraded health alert (e.g., Bluetooth off / permissions missing)
        if (!health.bluetoothEnabled || !health.notificationsEnabled) {
            val canNotifyHealth = (nowMillis - lastDegradedNoticeMillis) > DEGRADED_COOLDOWN_MS
            previousOverallRisk = RiskLevel.PAUSED
            if (!health.bluetoothEnabled && health.notificationsEnabled && canNotifyHealth) {
                lastDegradedNoticeMillis = nowMillis
                return NotificationDecision(
                    intent = NotificationIntent.DEGRADED_HEALTH,
                    incidentKey = "health_bt_off",
                    title = "FOUND protection is paused",
                    body = "Bluetooth is off. Left-behind alerts cannot monitor your earbuds.",
                    primaryActionLabel = "Turn Bluetooth on",
                    riskScore = 0,
                    reason = "Bluetooth adapter disabled"
                )
            }
            return silent("Protection degraded or notifications disabled")
        }

        // 2. Recovery confirmation when returning from AT_RISK/LOST -> SAFE
        if ((previousOverallRisk == RiskLevel.AT_RISK || previousOverallRisk == RiskLevel.LOST) &&
            assessment.overallRisk == RiskLevel.SAFE
        ) {
            previousOverallRisk = RiskLevel.SAFE
            sentIncidentTimestamps.clear()
            return NotificationDecision(
                intent = NotificationIntent.RECOVERY_CONFIRMED,
                incidentKey = "recovery_$nowMillis",
                title = "Your earbuds are back",
                body = "Everything is accounted for. Protection restored.",
                primaryActionLabel = "Open FOUND",
                riskScore = 0,
                reason = "Transitioned back to SAFE"
            )
        }

        previousOverallRisk = assessment.overallRisk

        if (assessment.overallRisk == RiskLevel.SAFE || assessment.overallRisk == RiskLevel.PAUSED) {
            return silent(assessment.reasoning)
        }

        val affected = assessment.atRiskParts
        if (affected.isEmpty()) return silent("No un-suppressed parts at risk")

        // 3. Cooldown & duplicate suppression
        val incidentKey = affected.sortedBy { it.ordinal }.joinToString("_") { it.name }
        val lastSent = sentIncidentTimestamps[incidentKey]
        if (lastSent != null && (nowMillis - lastSent) < DEFAULT_COOLDOWN_MS) {
            return silent("Cooldown active for $incidentKey")
        }

        sentIncidentTimestamps[incidentKey] = nowMillis

        // 4. Combined multi-object alert (Scenario D)
        if (affected.size >= 2) {
            val names = affected.joinToString(" & ") { it.displayName }
            val place = parts[affected.first()]?.lastSeenPlaceLabel ?: "your last stop"
            return NotificationDecision(
                intent = NotificationIntent.COMBINED_ALERT,
                incidentKey = incidentKey,
                title = "${affected.size} items may be left behind",
                body = "$names · Last detected near $place.",
                affectedParts = affected,
                primaryActionLabel = "Find both",
                secondaryActionLabel = "Go back",
                tertiaryActionLabel = "I'm leaving them",
                riskScore = assessment.riskScore,
                reason = assessment.reasoning
            )
        }

        val targetPart = affected.first()
        val targetCustody = parts[targetPart] ?: ObjectCustody(targetPart)

        if (targetPart == PartId.CASE) {
            return NotificationDecision(
                intent = NotificationIntent.WALK_AWAY_ALERT,
                incidentKey = incidentKey,
                title = "Your charging case may be left behind",
                body = "Last detected near ${targetCustody.lastSeenPlaceLabel}.",
                affectedParts = listOf(PartId.CASE),
                primaryActionLabel = "Find case",
                secondaryActionLabel = "I'm leaving it here",
                riskScore = assessment.riskScore,
                reason = assessment.reasoning
            )
        }

        val isUrgent = assessment.overallRisk == RiskLevel.LOST || assessment.riskScore >= 75
        return NotificationDecision(
            intent = if (isUrgent) NotificationIntent.URGENT_ALERT else NotificationIntent.WALK_AWAY_ALERT,
            incidentKey = incidentKey,
            title = "Your ${targetPart.displayName.lowercase()} may be left behind",
            body = "Last detected near ${targetCustody.lastSeenPlaceLabel} and not in its charging case.",
            affectedParts = listOf(targetPart),
            primaryActionLabel = "Find it",
            secondaryActionLabel = "Go back",
            tertiaryActionLabel = "I'm leaving it here",
            riskScore = assessment.riskScore,
            reason = assessment.reasoning
        )
    }

    fun resetCooldownFor(partId: PartId) {
        sentIncidentTimestamps.keys.removeAll { it.contains(partId.name) }
    }

    fun clearAll() {
        sentIncidentTimestamps.clear()
        previousOverallRisk = RiskLevel.SAFE
    }

    private fun silent(reason: String) = NotificationDecision(
        intent = NotificationIntent.SILENT,
        incidentKey = "",
        title = "",
        body = "",
        reason = reason
    )
}
