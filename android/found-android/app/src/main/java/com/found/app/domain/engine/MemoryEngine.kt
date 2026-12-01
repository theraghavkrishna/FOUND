package com.found.app.domain.engine

import com.found.app.domain.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Generates concise, human-meaningful memory events and contextual search checklists.
 */
class MemoryEngine {

    private val timeFormatter = SimpleDateFormat("h:mm a", Locale.getDefault())

    fun buildTransitionEvent(
        partId: PartId?,
        kind: TimelineKind,
        title: String,
        detail: String,
        placeLabel: String,
        lat: Double?,
        lng: Double?,
        confidence: ConfidenceLevel,
        nowMillis: Long
    ): MemoryEvent = MemoryEvent(
        id = UUID.randomUUID().toString(),
        timestampMillis = nowMillis,
        part = partId,
        kind = kind,
        title = title,
        detail = detail,
        placeLabel = placeLabel,
        lat = lat,
        lng = lng,
        confidence = confidence
    )

    fun buildAdaptiveChecklist(lastPlaceLabel: String, target: FindTarget): List<String> {
        val normalized = lastPlaceLabel.lowercase(Locale.getDefault())
        val list = mutableListOf<String>()

        if (target != FindTarget.CASE) {
            list += "Open your charging case and verify both earbud slots"
        }

        when {
            "bed" in normalized || "hostel" in normalized || "home" in normalized || "room" in normalized -> {
                list += "Shake out bedsheets, pillowcases, and blanket folds"
                list += "Check nightstand, mattress edge, and floor beside the bed"
                list += "Check jacket, hoodie, and jeans pockets worn recently"
            }
            "cafe" in normalized || "desk" in normalized || "library" in normalized || "class" in normalized -> {
                list += "Look around your desk surface, under notebooks, and laptop sleeve"
                list += "Check chair seat, floor under the table, and bag side pockets"
                list += "Ask the counter or lost-and-found near $lastPlaceLabel"
            }
            else -> {
                list += "Check jacket & pant pockets"
                list += "Inspect inner backpack & laptop sleeve compartments"
                list += "Check sofa cushions, car seats, or the ground near $lastPlaceLabel"
            }
        }

        list += "Return to $lastPlaceLabel and scan nearby again"
        return list.distinct()
    }

    fun buildLikelySearchAreas(
        lastPlaceLabel: String,
        lastSeenMillis: Long,
        recentHistory: List<MemoryEvent>
    ): List<LikelySearchArea> {
        val areas = mutableListOf<LikelySearchArea>()
        val timeText = if (lastSeenMillis > 0L) timeFormatter.format(Date(lastSeenMillis)) else "Recently"

        areas += LikelySearchArea(
            placeLabel = lastPlaceLabel,
            likelihoodLabel = "Strong possibility",
            reason = "Last confirmed detection anchor before signal became unreachable.",
            timeWindow = timeText
        )

        recentHistory
            .asSequence()
            .filter { it.placeLabel.isNotBlank() && it.placeLabel != lastPlaceLabel }
            .distinctBy { it.placeLabel }
            .take(2)
            .forEachIndexed { idx, ev ->
                areas += LikelySearchArea(
                    placeLabel = ev.placeLabel,
                    likelihoodLabel = if (idx == 0) "Possible" else "Check next",
                    reason = ev.title,
                    timeWindow = timeFormatter.format(Date(ev.timestampMillis))
                )
            }

        return areas
    }
}
