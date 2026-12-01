package com.found.app.platform.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.found.app.data.repository.FoundRepository
import com.found.app.domain.engine.MemoryEngine
import com.found.app.domain.model.*
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_LEAVE_HERE = "com.found.app.ACTION_LEAVE_HERE"
        const val ACTION_DISMISS = "com.found.app.ACTION_DISMISS"
        const val EXTRA_PARTS = "extra_parts"
    }

    @Inject lateinit var repository: FoundRepository
    @Inject lateinit var notifier: AndroidNotifier

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_LEAVE_HERE) return
        val pendingResult = goAsync()
        val rawParts = intent.getStringExtra(EXTRA_PARTS).orEmpty()
        val partIds = rawParts.split(",")
            .mapNotNull { runCatching { PartId.valueOf(it.trim()) }.getOrNull() }
            .ifEmpty { listOf(PartId.RIGHT) }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = System.currentTimeMillis()
                val expires = now + 4 * 60 * 60 * 1000L // 4 hours temporary exception
                val current = repository.getCustodySnapshot().toMutableMap()
                val memoryEngine = MemoryEngine()

                partIds.forEach { id ->
                    val existing = current[id] ?: ObjectCustody(id)
                    current[id] = existing.copy(
                        risk = RiskLevel.SAFE,
                        exception = IntentionalException(
                            type = IntentionalExceptionType.LEAVING_HERE,
                            expiresAtMillis = expires,
                            anchorPlaceLabel = existing.lastSeenPlaceLabel
                        ),
                        statusDetail = "Left intentionally · Alerts silenced for 4h"
                    )
                }

                repository.saveCustodyMap(current)
                repository.recordEvent(
                    memoryEngine.buildTransitionEvent(
                        partId = if (partIds.size == 1) partIds.first() else null,
                        kind = TimelineKind.SUPPRESSED,
                        title = "Intentional separation saved",
                        detail = "Silenced alerts for ${partIds.joinToString(" & ") { it.displayName }} for 4 hours.",
                        placeLabel = current[partIds.first()]?.lastSeenPlaceLabel ?: "Current place",
                        lat = current[partIds.first()]?.lastSeenLat,
                        lng = current[partIds.first()]?.lastSeenLng,
                        confidence = ConfidenceLevel.CONFIRMED,
                        nowMillis = now
                    )
                )
                notifier.cancelSeparationAlert()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
