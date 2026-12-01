package com.found.app.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.found.app.domain.model.ProtectionMode
import com.found.app.platform.bluetooth.PairedAudioCandidate
import com.found.app.ui.FoundUiState
import com.found.app.ui.components.FoundCard
import com.found.app.ui.components.StatusPill
import com.found.app.ui.theme.LocalFoundColors

@Composable
fun OnboardingScreen(
    state: FoundUiState,
    onRefreshDevices: () -> Unit,
    onStartCapabilityProbe: () -> Unit,
    onComplete: (PairedAudioCandidate?, String, ProtectionMode) -> Unit
) {
    val colors = LocalFoundColors.current
    var step by remember { mutableIntStateOf(0) }
    var selectedCandidate by remember { mutableStateOf<PairedAudioCandidate?>(null) }
    var customName by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(ProtectionMode.BALANCED) }

    val btPermsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshDevices()
    }

    val contextPermsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onComplete(selectedCandidate, customName, selectedMode)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .systemBarsPadding()
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal step progress bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(4) { idx ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (idx <= step) colors.signal else colors.border)
                )
            }
        }

        AnimatedContent(
            targetState = step,
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 24.dp),
            label = "onboardingStep"
        ) { currentStep ->
            when (currentStep) {
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        StatusPill(
                            label = "FOUND · PROTECT · REMEMBER · FIND",
                            tint = colors.signal,
                            background = colors.signalTint
                        )
                        Text(
                            text = "Never lose your earbuds again.",
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.ink
                        )
                        Text(
                            text = "FOUND remembers where you last had each earbud and charging case, warns you before you leave them behind, and guides you back when they go missing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted
                        )
                        FoundCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                FeatureRow(Icons.Rounded.Headphones, "3-Object Tracking", "Left earbud, Right earbud, and Charging case tracked independently.")
                                FeatureRow(Icons.Rounded.NotificationsActive, "Smart Prevention", "Alerts only when you walk away — never for 2-second Bluetooth blips.")
                                FeatureRow(Icons.Rounded.Lock, "Local-First Privacy", "No account required. Your location memories stay on your phone.")
                            }
                        }
                    }
                }

                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Select your earbuds",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.ink
                        )
                        Text(
                            text = "Pick your paired Bluetooth earbuds so FOUND monitors only what you care about.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted
                        )

                        OutlinedButton(
                            onClick = {
                                val perms = buildList {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        add(Manifest.permission.BLUETOOTH_CONNECT)
                                        add(Manifest.permission.BLUETOOTH_SCAN)
                                    }
                                }
                                if (perms.isNotEmpty()) btPermsLauncher.launch(perms.toTypedArray())
                                else onRefreshDevices()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.BluetoothSearching, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Grant Bluetooth & Scan Paired Devices")
                        }

                        state.bondedCandidates.forEach { dev ->
                            val isSelected = selectedCandidate?.address == dev.address
                            FoundCard(
                                borderColor = if (isSelected) colors.signal else colors.border,
                                onClick = {
                                    selectedCandidate = dev
                                    customName = dev.name
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(dev.name, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                        Text(
                                            text = if (dev.isCurrentlyConnected) "Currently connected" else "Paired · ${dev.address.takeLast(5)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (dev.isCurrentlyConnected) colors.safe else colors.muted
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.signal)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("Earbuds nickname (optional)") },
                            placeholder = { Text("e.g., Daily TWS") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                2 -> {
                    LaunchedEffect(Unit) { onStartCapabilityProbe() }
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = "Test what your earbuds expose",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.ink
                        )
                        Text(
                            text = "Every brand behaves differently. FOUND probes your hardware honestly rather than faking features.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted
                        )
                        FoundCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Quick check (optional):", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                Text("1. Keep your earbuds connected or open the case lid.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                Text("2. Remove one earbud briefly, then place it back.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                Text(
                                    text = if (state.labReadings.isNotEmpty()) {
                                        "Live BLE signals observed (${state.labReadings.size} nearby). Proximity & Hunt Mode ready if your earbuds advertise."
                                    } else {
                                        "Universal Level 1 Memory & Walk-Away Protection is always ready, even if your earbuds don't broadcast BLE."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.safe
                                )
                            }
                        }
                    }
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Choose protection sensitivity",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.ink
                        )
                        Text(
                            text = "Balanced works best for everyday carry. You can change this anytime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted
                        )
                        ProtectionMode.entries.forEach { mode ->
                            val selected = selectedMode == mode
                            FoundCard(
                                borderColor = if (selected) colors.signal else colors.border,
                                onClick = { selectedMode = mode }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(mode.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                            if (mode == ProtectionMode.BALANCED) {
                                                StatusPill("Recommended", colors.safe, colors.safeTint)
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                    }
                                    RadioButton(selected = selected, onClick = { selectedMode = mode })
                                }
                            }
                        }

                        FoundCard(containerColor = colors.elevated) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Permissions we'll ask next", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                Text("• Location: Remember where an earbud was last detected.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                Text("• Notifications: Warn you before you leave something behind.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step -= 1 },
                    modifier = Modifier.height(52.dp),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text("Back")
                }
            }
            Button(
                onClick = {
                    if (step < 3) {
                        step += 1
                    } else {
                        val perms = buildList {
                            add(Manifest.permission.ACCESS_FINE_LOCATION)
                            add(Manifest.permission.ACCESS_COARSE_LOCATION)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        contextPermsLauncher.launch(perms.toTypedArray())
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.signal)
            ) {
                Text(
                    text = when (step) {
                        0 -> "Protect My Earbuds"
                        3 -> "Activate Protection"
                        else -> "Continue"
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String) {
    val colors = LocalFoundColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = colors.signal, modifier = Modifier.size(20.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.muted)
        }
    }
}
