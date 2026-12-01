package com.found.app.platform.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.found.app.data.repository.FoundRepository
import com.found.app.domain.model.ConfidenceLevel
import com.found.app.domain.model.CustodyState
import com.found.app.domain.model.RiskLevel
import com.found.app.platform.bluetooth.BluetoothEngine
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * Reconciles persisted state after reboot/process death so stale "Safe" flags
 * never masquerade as live telemetry.
 */
@HiltWorker
class ReconciliationWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val repository: FoundRepository,
    private val bluetoothEngine: BluetoothEngine
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val device = repository.getActiveDevice() ?: return Result.success()
        val paused = repository.protectionPaused.first()
        val current = repository.getCustodySnapshot().mapValues { (_, part) ->
            part.copy(
                state = if (part.lastSeenMillis > 0L) CustodyState.LAST_SEEN else CustodyState.UNKNOWN,
                confidence = if (part.lastSeenMillis > 0L) ConfidenceLevel.LAST_KNOWN else ConfidenceLevel.UNKNOWN,
                risk = if (bluetoothEngine.isBluetoothEnabled() && !paused) RiskLevel.SAFE else RiskLevel.PAUSED,
                isDetectable = false,
                statusDetail = "Reconciling after restart..."
            )
        }
        repository.saveCustodyMap(current)
        if (bluetoothEngine.isBluetoothEnabled() && !paused && bluetoothEngine.hasConnectPermission()) {
            ProtectionMonitorService.start(applicationContext)
        }
        return Result.success()
    }
}
