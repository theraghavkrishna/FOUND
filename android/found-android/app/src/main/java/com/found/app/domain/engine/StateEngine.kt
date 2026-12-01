package com.found.app.domain.engine

import com.found.app.domain.model.*
import kotlin.math.abs

/**
 * Pure state machine for Left earbud, Right earbud, and Charging case.
 * Enforces anti-oscillation hysteresis, transient Bluetooth blip debouncing,
 * stale-data honesty, and case-closure vs. true-drop transition heuristics.
 */
class StateEngine {

    companion object {
        const val TRANSIENT_BLIP_DEBOUNCE_SEC = 20L
        const val STALE_DETECTION_MS = 10 * 60 * 1000L // 10 minutes
        const val CASE_CLOSED_GRACE_SEC = 180L
    }

    fun evaluate(
        previous: Map<PartId, ObjectCustody>,
        telemetry: TelemetrySnapshot
    ): Map<PartId, ObjectCustody> {
        val device = telemetry.device
        val now = telemetry.nowMillis

        if (device == null) {
            return PartId.entries.associateWith { partId ->
                ObjectCustody(
                    partId = partId,
                    state = CustodyState.UNKNOWN,
                    confidence = ConfidenceLevel.UNKNOWN,
                    risk = RiskLevel.PAUSED,
                    statusDetail = "No earbuds selected yet."
                )
            }
        }

        if (!telemetry.health.bluetoothEnabled || telemetry.health.airplaneModeOn) {
            return PartId.entries.associateWith { partId ->
                val prev = previous[partId] ?: ObjectCustody(partId)
                prev.copy(
                    state = if (prev.lastSeenMillis > 0L) CustodyState.LAST_SEEN else CustodyState.UNKNOWN,
                    confidence = if (prev.lastSeenMillis > 0L) ConfidenceLevel.LAST_KNOWN else ConfidenceLevel.UNKNOWN,
                    risk = RiskLevel.PAUSED,
                    isDetectable = false,
                    rssi = null,
                    statusDetail = if (telemetry.health.airplaneModeOn) {
                        "Airplane mode active · Protection paused"
                    } else {
                        "Bluetooth is off · Protection paused"
                    }
                )
            }
        }

        val bleFresh = telemetry.bleSighting != null &&
            (now - telemetry.bleSighting.timestampMillis) <= 15_000L
        val activePlace = telemetry.ownerLocation?.label
            ?: previous[PartId.LEFT]?.lastSeenPlaceLabel
            ?: "Last phone location"
        val lat = telemetry.ownerLocation?.lat
        val lng = telemetry.ownerLocation?.lng
        val approx = (telemetry.ownerLocation?.accuracyMeters ?: 999f) > 50f

        val left = evaluateEarbud(
            partId = PartId.LEFT,
            prev = previous[PartId.LEFT] ?: ObjectCustody(PartId.LEFT),
            inEarHint = telemetry.leftInEarHint,
            inCaseHint = telemetry.leftInCaseHint,
            bleFresh = bleFresh,
            activePlace = activePlace,
            lat = lat,
            lng = lng,
            approx = approx,
            telemetry = telemetry
        )

        val right = evaluateEarbud(
            partId = PartId.RIGHT,
            prev = previous[PartId.RIGHT] ?: ObjectCustody(PartId.RIGHT),
            inEarHint = telemetry.rightInEarHint,
            inCaseHint = telemetry.rightInCaseHint,
            bleFresh = bleFresh,
            activePlace = activePlace,
            lat = lat,
            lng = lng,
            approx = approx,
            telemetry = telemetry
        )

        val casePart = evaluateCase(
            prev = previous[PartId.CASE] ?: ObjectCustody(PartId.CASE),
            left = left,
            right = right,
            bleFresh = bleFresh,
            activePlace = activePlace,
            lat = lat,
            lng = lng,
            approx = approx,
            telemetry = telemetry
        )

        return mapOf(
            PartId.LEFT to left,
            PartId.RIGHT to right,
            PartId.CASE to casePart
        )
    }

    private fun evaluateEarbud(
        partId: PartId,
        prev: ObjectCustody,
        inEarHint: Boolean?,
        inCaseHint: Boolean?,
        bleFresh: Boolean,
        activePlace: String,
        lat: Double?,
        lng: Double?,
        approx: Boolean,
        telemetry: TelemetrySnapshot
    ): ObjectCustody {
        val now = telemetry.nowMillis
        val exceptionActive = prev.exception.isActiveAt(now)
        val rssi = if (bleFresh) telemetry.bleSighting?.smoothedRssi else null

        // 1. Intentional exception override (e.g., "I'm leaving it here", "Single-ear mode")
        if (exceptionActive) {
            return prev.copy(
                state = if (prev.exception.type == IntentionalExceptionType.STORED_MANUALLY) {
                    CustodyState.STORED
                } else {
                    CustodyState.LAST_SEEN
                },
                confidence = ConfidenceLevel.CONFIRMED,
                risk = RiskLevel.SAFE,
                isDetectable = bleFresh,
                rssi = rssi,
                statusDetail = "${prev.exception.type.label} · Alerts silenced"
            )
        }

        // 2. Confirmed in case via vendor/telemetry
        if (inCaseHint == true) {
            return prev.copy(
                state = CustodyState.STORED,
                confidence = ConfidenceLevel.CONFIRMED,
                risk = RiskLevel.SAFE,
                batteryPercent = telemetry.classicBatteryPercent ?: prev.batteryPercent,
                isDetectable = bleFresh,
                rssi = rssi,
                lastSeenMillis = now,
                lastSeenPlaceLabel = activePlace,
                lastSeenLat = lat ?: prev.lastSeenLat,
                lastSeenLng = lng ?: prev.lastSeenLng,
                isLocationApproximate = approx,
                statusDetail = "Inside charging case · Safe"
            )
        }

        // 3. Connected via Classic BT (and either confirmed in-ear or general active session)
        if (telemetry.classicConnected && (inEarHint != false)) {
            val detail = if (telemetry.audioRouted) {
                "In use · Audio active"
            } else {
                "Connected with you"
            }
            return prev.copy(
                state = CustodyState.IN_USE,
                confidence = ConfidenceLevel.CONFIRMED,
                risk = RiskLevel.SAFE,
                batteryPercent = telemetry.classicBatteryPercent ?: prev.batteryPercent,
                isDetectable = true,
                rssi = rssi,
                lastSeenMillis = now,
                lastSeenPlaceLabel = activePlace,
                lastSeenLat = lat ?: prev.lastSeenLat,
                lastSeenLng = lng ?: prev.lastSeenLng,
                isLocationApproximate = approx,
                statusDetail = detail
            )
        }

        // 4. Live BLE signal nearby (even if audio not routed)
        if (bleFresh && rssi != null) {
            val movingAway = telemetry.ownerMotion == OwnerMotion.WALKING &&
                rssi < -82 &&
                telemetry.displacementMetersFromAnchor > 25f
            return prev.copy(
                state = if (movingAway) CustodyState.AT_RISK else CustodyState.NEARBY,
                confidence = ConfidenceLevel.CONFIRMED,
                risk = if (movingAway) RiskLevel.AT_RISK else RiskLevel.SAFE,
                isDetectable = true,
                rssi = rssi,
                lastSeenMillis = now,
                lastSeenPlaceLabel = activePlace,
                lastSeenLat = lat ?: prev.lastSeenLat,
                lastSeenLng = lng ?: prev.lastSeenLng,
                isLocationApproximate = approx,
                statusDetail = if (movingAway) {
                    "Signal weakening as you move away"
                } else {
                    "Detected nearby"
                }
            )
        }

        // 5. Disconnected: Debounce transient Bluetooth blips (< 20s) -> maintain previous safe/nearby state
        if (telemetry.disconnectDurationSeconds in 1 until TRANSIENT_BLIP_DEBOUNCE_SEC &&
            prev.state in setOf(CustodyState.IN_USE, CustodyState.NEARBY, CustodyState.STORED)
        ) {
            return prev.copy(
                isDetectable = false,
                rssi = null,
                statusDetail = "Checking signal stability..."
            )
        }

        // 6. Case-closure vs True-Drop heuristic:
        // If user was stationary when both buds disconnected cleanly and hasn't walked away, infer likely stored.
        if (!telemetry.classicConnected &&
            telemetry.lastDisconnectWasStationary &&
            telemetry.ownerMotion == OwnerMotion.STATIONARY &&
            telemetry.displacementMetersFromAnchor < 15f &&
            telemetry.disconnectDurationSeconds <= CASE_CLOSED_GRACE_SEC &&
            prev.lastSeenMillis > 0L
        ) {
            return prev.copy(
                state = CustodyState.STORED,
                confidence = ConfidenceLevel.LIKELY,
                risk = RiskLevel.SAFE,
                isDetectable = false,
                rssi = null,
                statusDetail = "Likely stored in case (stationary disconnect)"
            )
        }

        // 7. Separation / walk-away or stale detection
        if (prev.lastSeenMillis > 0L) {
            val separated = telemetry.displacementMetersFromAnchor >= 35f ||
                (telemetry.ownerMotion == OwnerMotion.WALKING && telemetry.disconnectDurationSeconds >= TRANSIENT_BLIP_DEBOUNCE_SEC)
            val stale = (now - prev.lastSeenMillis) > STALE_DETECTION_MS
            val nextState = when {
                separated && telemetry.displacementMetersFromAnchor >= 80f -> CustodyState.LEFT_BEHIND
                separated -> CustodyState.AT_RISK
                stale -> CustodyState.LAST_SEEN
                else -> CustodyState.UNAVAILABLE
            }
            val nextRisk = when (nextState) {
                CustodyState.LEFT_BEHIND -> RiskLevel.LOST
                CustodyState.AT_RISK -> RiskLevel.AT_RISK
                else -> if (prev.risk == RiskLevel.LOST) RiskLevel.LOST else RiskLevel.SAFE
            }
            val ageMin = ((now - prev.lastSeenMillis) / 60_000L).coerceAtLeast(0L)
            return prev.copy(
                state = nextState,
                confidence = ConfidenceLevel.LAST_KNOWN,
                risk = nextRisk,
                isDetectable = false,
                rssi = null,
                statusDetail = if (ageMin == 0L) {
                    "Last detected moments ago near ${prev.lastSeenPlaceLabel}"
                } else {
                    "Last detected ${ageMin}m ago near ${prev.lastSeenPlaceLabel}"
                }
            )
        }

        // 8. Never observed yet -> Unknown (never fake Safe!)
        return prev.copy(
            state = CustodyState.UNKNOWN,
            confidence = ConfidenceLevel.UNKNOWN,
            risk = RiskLevel.SAFE,
            isDetectable = false,
            rssi = null,
            statusDetail = "Not yet detected in this session"
        )
    }

    private fun evaluateCase(
        prev: ObjectCustody,
        left: ObjectCustody,
        right: ObjectCustody,
        bleFresh: Boolean,
        activePlace: String,
        lat: Double?,
        lng: Double?,
        approx: Boolean,
        telemetry: TelemetrySnapshot
    ): ObjectCustody {
        val now = telemetry.nowMillis
        val exceptionActive = prev.exception.isActiveAt(now)
        if (exceptionActive) {
            return prev.copy(
                state = CustodyState.LAST_SEEN,
                confidence = ConfidenceLevel.CONFIRMED,
                risk = RiskLevel.SAFE,
                isDetectable = telemetry.caseVisibleViaBle,
                statusDetail = "${prev.exception.type.label} · Alerts silenced"
            )
        }

        // Case explicitly advertising via BLE (e.g. open lid / standalone beacon)
        if (telemetry.caseVisibleViaBle && bleFresh) {
            return prev.copy(
                state = CustodyState.NEARBY,
                confidence = ConfidenceLevel.CONFIRMED,
                risk = RiskLevel.SAFE,
                isDetectable = true,
                rssi = telemetry.bleSighting?.smoothedRssi,
                lastSeenMillis = now,
                lastSeenPlaceLabel = activePlace,
                lastSeenLat = lat ?: prev.lastSeenLat,
                lastSeenLng = lng ?: prev.lastSeenLng,
                isLocationApproximate = approx,
                statusDetail = "With you · Detected nearby"
            )
        }

        // If at least one bud is confirmed stored inside the case, the case and that bud are co-located
        if (left.state == CustodyState.STORED || right.state == CustodyState.STORED) {
            val confidence = if (left.confidence == ConfidenceLevel.CONFIRMED || right.confidence == ConfidenceLevel.CONFIRMED) {
                ConfidenceLevel.CONFIRMED
            } else {
                ConfidenceLevel.LIKELY
            }
            return prev.copy(
                state = CustodyState.NEARBY,
                confidence = confidence,
                risk = RiskLevel.SAFE,
                isDetectable = false,
                lastSeenMillis = if (confidence == ConfidenceLevel.CONFIRMED) now else prev.lastSeenMillis.coerceAtLeast(now),
                lastSeenPlaceLabel = activePlace,
                lastSeenLat = lat ?: prev.lastSeenLat,
                lastSeenLng = lng ?: prev.lastSeenLng,
                isLocationApproximate = approx,
                statusDetail = "Co-located with stored earbud"
            )
        }

        // Both buds are IN_USE and case has no radio -> honest last-known co-location check
        if (left.state == CustodyState.IN_USE && right.state == CustodyState.IN_USE) {
            val caseSeparationSuspected =
                telemetry.device?.capabilities?.caseDetection != CapabilitySupport.UNSUPPORTED &&
                    telemetry.displacementMetersFromAnchor >= 45f &&
                    telemetry.ownerMotion == OwnerMotion.WALKING
            return prev.copy(
                state = if (caseSeparationSuspected) CustodyState.AT_RISK else CustodyState.LAST_SEEN,
                confidence = ConfidenceLevel.LAST_KNOWN,
                risk = if (caseSeparationSuspected) RiskLevel.AT_RISK else RiskLevel.SAFE,
                isDetectable = false,
                statusDetail = if (caseSeparationSuspected) {
                    "Case hasn't been detected since ${prev.lastSeenPlaceLabel}"
                } else {
                    "Last co-located near ${prev.lastSeenPlaceLabel} (closed case has no radio)"
                }
            )
        }

        if (prev.lastSeenMillis > 0L) {
            val separated = telemetry.displacementMetersFromAnchor >= 55f &&
                telemetry.ownerMotion == OwnerMotion.WALKING &&
                abs(now - prev.lastSeenMillis) > 60_000L
            return prev.copy(
                state = if (separated) CustodyState.AT_RISK else CustodyState.LAST_SEEN,
                confidence = ConfidenceLevel.LAST_KNOWN,
                risk = if (separated) RiskLevel.AT_RISK else RiskLevel.SAFE,
                isDetectable = false,
                statusDetail = "Last detected near ${prev.lastSeenPlaceLabel}"
            )
        }

        return prev.copy(
            state = CustodyState.UNKNOWN,
            confidence = ConfidenceLevel.UNKNOWN,
            risk = RiskLevel.SAFE,
            isDetectable = false,
            statusDetail = "Case radio not detected yet"
        )
    }
}
