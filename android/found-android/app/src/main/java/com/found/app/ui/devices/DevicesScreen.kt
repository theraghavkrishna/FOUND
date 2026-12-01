package com.found.app.ui.devices

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.found.app.domain.model.CapabilitySupport
import com.found.app.domain.model.DeviceProfile
import com.found.app.platform.bluetooth.PairedAudioCandidate
import com.found.app.ui.FoundUiState
import com.found.app.ui.components.FoundCard
import com.found.app.ui.components.StatusPill
import com.found.app.ui.theme.LocalFoundColors

@Composable
fun DevicesScreen(
    state: FoundUiState,
    onBack: () -> Unit,
    onOpenLab: () -> Unit,
    onRefreshBonded: () -> Unit,
    onAddCandidate: (PairedAudioCandidate) -> Unit,
    onActivateDevice: (String) -> Unit,
    onDeleteDevice: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    val colors = LocalFoundColors.current
    var confirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.ink)
                }
                Column {
                    Text("DEVICE MANAGEMENT", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    Text("My Earbuds", style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                }
            }
        }

        // Hardware Reality Lab entry point
        item {
            FoundCard(borderColor = colors.hunt.copy(alpha = 0.45f), onClick = onOpenLab) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill("PHASE 1 DIAGNOSTIC", colors.hunt, colors.huntTint)
                        Spacer(Modifier.height(6.dp))
                        Text("Hardware Reality Lab", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        Text(
                            "Inspect live BLE beacons, RSSI stability, and export a capability report for your exact earbuds.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                    Icon(Icons.Rounded.Science, contentDescription = null, tint = colors.hunt)
                }
            }
        }

        if (state.devices.isNotEmpty()) {
            item { Text("SAVED PROFILES", style = MaterialTheme.typography.labelMedium, color = colors.muted) }
            items(state.devices, key = { it.id }) { dev ->
                DeviceProfileCard(
                    profile = dev,
                    onActivate = { onActivateDevice(dev.id) },
                    onDelete = { onDeleteDevice(dev.id) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PAIRED BLUETOOTH AUDIO", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                TextButton(onClick = onRefreshBonded) { Text("Refresh") }
            }
        }

        items(state.bondedCandidates, key = { it.address }) { cand ->
            FoundCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cand.name, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        Text(
                            if (cand.isCurrentlyConnected) "Connected · ${cand.address}" else "Paired · ${cand.address}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                    Button(onClick = { onAddCandidate(cand) }) {
                        Text("Protect")
                    }
                }
            }
        }

        item {
            FoundCard(containerColor = colors.elevated) {
                Text("Privacy & Local Data", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "All location anchors and timelines live only in your local Room database.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { confirmClear = true }) {
                    Text("Delete event history", color = colors.lost)
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Delete local history?") },
            text = { Text("This permanently deletes locally stored location memories and event history.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    confirmClear = false
                }) { Text("Delete", color = colors.lost) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DeviceProfileCard(
    profile: DeviceProfile,
    onActivate: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalFoundColors.current
    FoundCard(borderColor = if (profile.isActive) colors.safe.copy(alpha = 0.5f) else colors.border) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                StatusPill(
                    label = if (profile.isActive) "ACTIVE · ${profile.capabilities.tier.title}" else "PAUSED · ${profile.capabilities.tier.title}",
                    tint = if (profile.isActive) colors.safe else colors.muted,
                    background = if (profile.isActive) colors.safeTint else colors.elevated
                )
                Spacer(Modifier.height(6.dp))
                Text(profile.name, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Text(profile.capabilities.notes, style = MaterialTheme.typography.bodySmall, color = colors.muted)
            }
        }
        Spacer(Modifier.height(10.dp))
        CapabilityRow("Per-bud separation", profile.capabilities.separateBudDetection)
        CapabilityRow("Case radio detection", profile.capabilities.caseDetection)
        CapabilityRow("Live BLE Hunt", profile.capabilities.bleLiveScan)
        CapabilityRow("Audible ring", profile.capabilities.ringSupported)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!profile.isActive) {
                Button(onClick = onActivate) { Text("Set active") }
            }
            OutlinedButton(onClick = onDelete) { Text("Remove") }
        }
    }
}

@Composable
private fun CapabilityRow(label: String, support: CapabilitySupport) {
    val colors = LocalFoundColors.current
    val tint = when (support) {
        CapabilitySupport.SUPPORTED -> colors.safe
        CapabilitySupport.PARTIALLY_SUPPORTED -> colors.signal
        CapabilitySupport.UNSUPPORTED -> colors.muted
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.muted)
        Text(support.label, style = MaterialTheme.typography.labelMedium, color = tint)
    }
}
