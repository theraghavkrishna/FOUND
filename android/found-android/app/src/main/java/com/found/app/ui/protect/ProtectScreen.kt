package com.found.app.ui.protect

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.found.app.domain.model.*
import com.found.app.ui.FoundUiState
import com.found.app.ui.components.*
import com.found.app.ui.theme.LocalFoundColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProtectScreen(
    state: FoundUiState,
    onOpenDevices: () -> Unit,
    onOpenFind: (FindTarget) -> Unit,
    onChangeMode: (ProtectionMode) -> Unit,
    onApplyException: (PartId?, IntentionalExceptionType) -> Unit,
    onTogglePaused: () -> Unit,
    onToggleTheme: () -> Unit,
    onRefreshNow: () -> Unit
) {
    val colors = LocalFoundColors.current
    val context = LocalContext.current
    var showHealthSheet by remember { mutableStateOf(false) }

    val left = state.parts[PartId.LEFT] ?: ObjectCustody(PartId.LEFT)
    val right = state.parts[PartId.RIGHT] ?: ObjectCustody(PartId.RIGHT)
    val casePart = state.parts[PartId.CASE] ?: ObjectCustody(PartId.CASE)

    val overallTint = when (state.overallRisk) {
        RiskLevel.SAFE -> colors.safe
        RiskLevel.AT_RISK -> colors.signal
        RiskLevel.LOST -> colors.lost
        RiskLevel.PAUSED -> colors.muted
    }
    val overallTintBg = when (state.overallRisk) {
        RiskLevel.SAFE -> colors.safeTint
        RiskLevel.AT_RISK -> colors.signalTint
        RiskLevel.LOST -> colors.lostTint
        RiskLevel.PAUSED -> colors.elevated
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header: Device selector + Health pill + Theme toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(colors.surface)
                        .clickable { onOpenDevices() }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = colors.signal, modifier = Modifier.size(16.dp))
                    Text(
                        text = state.activeDevice?.name ?: "Add earbuds",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.muted, modifier = Modifier.size(16.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val healthTint = when (state.health.status) {
                        ProtectionHealthStatus.ACTIVE -> colors.safe
                        ProtectionHealthStatus.LIMITED -> colors.signal
                        ProtectionHealthStatus.PAUSED -> colors.muted
                    }
                    StatusPill(
                        label = when (state.health.status) {
                            ProtectionHealthStatus.ACTIVE -> "ACTIVE"
                            ProtectionHealthStatus.LIMITED -> "LIMITED"
                            ProtectionHealthStatus.PAUSED -> "PAUSED"
                        },
                        tint = healthTint,
                        background = colors.surface,
                        icon = if (state.health.status == ProtectionHealthStatus.ACTIVE) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield
                    )
                    IconButton(onClick = { showHealthSheet = true }) {
                        Icon(Icons.Rounded.HealthAndSafety, contentDescription = "Protection health", tint = colors.ink)
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (colors.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Switch Porcelain/Carbon theme",
                            tint = colors.muted
                        )
                    }
                }
            }
        }

        // One-second Hero Status Card
        item {
            FoundCard(
                borderColor = if (state.overallRisk == RiskLevel.SAFE) colors.border else overallTint.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = when (state.overallRisk) {
                            RiskLevel.SAFE -> "PROTECTION ACTIVE"
                            RiskLevel.AT_RISK -> "POTENTIAL SEPARATION"
                            RiskLevel.LOST -> "LEFT BEHIND"
                            RiskLevel.PAUSED -> "PAUSED"
                        },
                        tint = overallTint,
                        background = overallTintBg,
                        icon = if (state.overallRisk == RiskLevel.SAFE) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber
                    )
                    TextButton(onClick = onRefreshNow, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text("Check now", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                    }
                }

                Spacer(Modifier.height(10.dp))
                ThreeObjectCustodyDiagram(left = left, right = right, casePart = casePart)
                Spacer(Modifier.height(10.dp))

                Text(
                    text = state.heroTitle,
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.ink
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = state.heroSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            }
        }

        // Actionable At-Risk / Lost Banner
        item {
            val atRisk = state.parts.values.firstOrNull {
                (it.risk == RiskLevel.AT_RISK || it.risk == RiskLevel.LOST) &&
                    !it.exception.isActiveAt(System.currentTimeMillis())
            }
            AnimatedVisibility(visible = atRisk != null) {
                if (atRisk != null) {
                    FoundCard(
                        borderColor = colors.signal,
                        containerColor = colors.signalTint
                    ) {
                        Text(
                            text = "${atRisk.partId.displayName} may be left behind",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = atRisk.statusDetail,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    val target = when (atRisk.partId) {
                                        PartId.LEFT -> FindTarget.LEFT
                                        PartId.RIGHT -> FindTarget.RIGHT
                                        PartId.CASE -> FindTarget.CASE
                                    }
                                    onOpenFind(target)
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.signal)
                            ) {
                                Text("Find it")
                            }
                            OutlinedButton(
                                onClick = { onApplyException(atRisk.partId, IntentionalExceptionType.LEAVING_HERE) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("I'm leaving it")
                            }
                        }
                    }
                }
            }
        }

        // Three Independent Objects: LEFT / RIGHT / CASE
        item {
            Text(
                text = "INDIVIDUAL OBJECTS",
                style = MaterialTheme.typography.labelMedium,
                color = colors.muted
            )
        }

        items(3) { index ->
            val part = listOf(left, right, casePart)[index]
            val target = when (part.partId) {
                PartId.LEFT -> FindTarget.LEFT
                PartId.RIGHT -> FindTarget.RIGHT
                PartId.CASE -> FindTarget.CASE
            }
            ObjectCustodyRow(
                part = part,
                onFindClick = { onOpenFind(target) }
            )
        }

        // Intentional Separation Controls ("Safe Mode" strip)
        item {
            Text(
                text = "INTENTIONAL SEPARATION",
                style = MaterialTheme.typography.labelMedium,
                color = colors.muted
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = false,
                    onClick = { onApplyException(null, IntentionalExceptionType.SINGLE_EAR) },
                    label = { Text("Single-ear") }
                )
                FilterChip(
                    selected = false,
                    onClick = { onApplyException(null, IntentionalExceptionType.STORED_MANUALLY) },
                    label = { Text("All stored") }
                )
                FilterChip(
                    selected = false,
                    onClick = { onApplyException(null, IntentionalExceptionType.TRAVEL_MODE) },
                    label = { Text("Travel mode") }
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.protectionPaused,
                    onClick = onTogglePaused,
                    label = { Text(if (state.protectionPaused) "Resume protection" else "Pause protection") }
                )
                FilterChip(
                    selected = false,
                    onClick = { onApplyException(null, IntentionalExceptionType.NONE) },
                    label = { Text("Clear exceptions") }
                )
            }
        }

        // Protection Mode Selector (3 modes only)
        item {
            FoundCard {
                Text("Protection Mode", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProtectionMode.entries.forEach { mode ->
                        val active = state.protectionMode == mode
                        FilterChip(
                            selected = active,
                            onClick = { onChangeMode(mode) },
                            label = { Text(mode.title) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = state.protectionMode.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
        }
    }

    if (showHealthSheet) {
        ProtectionHealthSheet(
            health = state.health,
            onDismiss = { showHealthSheet = false },
            onOpenBluetoothSettings = {
                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            },
            onOpenBatterySettings = {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                runCatching { context.startActivity(intent) }
            }
        )
    }
}

@Composable
private fun ObjectCustodyRow(
    part: ObjectCustody,
    onFindClick: () -> Unit
) {
    val colors = LocalFoundColors.current
    val timeText = remember(part.lastSeenMillis) {
        if (part.lastSeenMillis == 0L) "No detection yet"
        else SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(part.lastSeenMillis))
    }

    val stateTint = when (part.risk) {
        RiskLevel.SAFE -> if (part.state == CustodyState.UNKNOWN) colors.muted else colors.safe
        RiskLevel.AT_RISK -> colors.signal
        RiskLevel.LOST -> colors.lost
        RiskLevel.PAUSED -> colors.muted
    }

    FoundCard(onClick = onFindClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(part.partId.displayName, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    Text(
                        text = "• ${part.confidence.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }
                Text(part.statusDetail, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                Text(
                    text = "${part.lastSeenPlaceLabel} · $timeText",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.muted
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(
                    label = part.state.label,
                    tint = stateTint,
                    background = stateTint.copy(alpha = 0.14f)
                )
                part.batteryPercent?.let { pct ->
                    Text("$pct%", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                }
            }
        }
    }
}
