package com.found.app.ui.lab

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.found.app.ui.FoundUiState
import com.found.app.ui.components.FoundCard
import com.found.app.ui.components.StatusPill
import com.found.app.ui.theme.LocalFoundColors

@Composable
fun HardwareLabScreen(
    state: FoundUiState,
    onBack: () -> Unit,
    onToggleScan: () -> Unit,
    onExportReport: () -> String
) {
    val colors = LocalFoundColors.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.ink)
                    }
                    Column {
                        Text("HARDWARE REALITY LAB", style = MaterialTheme.typography.labelMedium, color = colors.hunt)
                        Text("Live BLE & Profile Probe", style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                    }
                }
                IconButton(onClick = {
                    val report = onExportReport()
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(share, "Share Hardware Report"))
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Export capability report", tint = colors.ink)
                }
            }
        }

        item {
            FoundCard {
                Text(
                    "Test your earbuds across real states: in-ear, on desk, open case, closed case, and inside a bag. FOUND uses real observations rather than guessing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onToggleScan,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.labScanning) colors.signal else colors.hunt
                    )
                ) {
                    Text(if (state.labScanning) "Stop BLE Lab Scan" else "Start Live BLE Lab Scan")
                }
            }
        }

        items(state.labReadings, key = { it.address }) { reading ->
            FoundCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(reading.deviceName, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        Text(reading.address, style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    }
                    StatusPill(
                        label = "${reading.rssi} dBm",
                        tint = if (reading.rssi >= -68) colors.safe else colors.signal,
                        background = colors.elevated
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Mfg: ${reading.manufacturerId ?: "—"} · Classic: ${reading.classicConnected} · Services: ${reading.serviceUuids.ifEmpty { listOf("None") }.joinToString(",")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
                if (reading.payloadPreview.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Payload: ${reading.payloadPreview}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.muted
                    )
                }
            }
        }
    }
}
