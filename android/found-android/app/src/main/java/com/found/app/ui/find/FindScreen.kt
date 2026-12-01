package com.found.app.ui.find

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.found.app.domain.model.*
import com.found.app.ui.FoundUiState
import com.found.app.ui.components.FoundCard
import com.found.app.ui.components.StatusPill
import com.found.app.ui.theme.LocalFoundColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FindScreen(
    state: FoundUiState,
    onSelectTarget: (FindTarget?) -> Unit,
    onToggleHuntScan: () -> Unit,
    onRingTarget: () -> Unit,
    onClearRingFeedback: () -> Unit,
    onToggleChecklist: (String) -> Unit,
    onMarkRecovered: (FindTarget) -> Unit
) {
    val colors = LocalFoundColors.current
    val context = LocalContext.current
    val plan = state.recoveryPlan

    if (state.selectedFindTarget == null || plan == null) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("TARGETED RECOVERY", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                Spacer(Modifier.height(4.dp))
                Text("What are you looking for?", style = MaterialTheme.typography.displaySmall, color = colors.ink)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Choose the missing object. FOUND automatically selects live Hunt Mode if reachable, or Last-Known Detective clues if offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            }

            items(FindTarget.entries) { target ->
                val part = when (target) {
                    FindTarget.LEFT -> state.parts[PartId.LEFT]
                    FindTarget.RIGHT -> state.parts[PartId.RIGHT]
                    FindTarget.CASE -> state.parts[PartId.CASE]
                    FindTarget.EVERYTHING -> state.parts.values.firstOrNull { it.risk != RiskLevel.SAFE } ?: state.parts[PartId.RIGHT]
                }
                val reachable = if (target == FindTarget.EVERYTHING) {
                    state.parts.values.any { it.isDetectable }
                } else {
                    part?.isDetectable == true
                }
                val lastTime = if ((part?.lastSeenMillis ?: 0L) > 0L) {
                    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(part!!.lastSeenMillis))
                } else "No detection yet"

                FoundCard(onClick = { onSelectTarget(target) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(
                                label = if (reachable) "Nearby signal" else "Offline · Last known",
                                tint = if (reachable) colors.hunt else colors.muted,
                                background = if (reachable) colors.huntTint else colors.elevated
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(target.displayName, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                            Text(
                                "${part?.lastSeenPlaceLabel ?: "Unknown"} · $lastTime",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.muted)
                    }
                }
            }
        }
        return
    }

    // Active Recovery Plan: Hunt Mode OR Last-Known Detective
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = { onSelectTarget(null) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.ink)
                }
                Column {
                    Text(plan.target.displayName.uppercase(), style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    Text(
                        text = if (plan.useHuntMode) "Hunt Mode · Nearby Search" else "Last-Known Detective",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                }
            }
        }

        if (plan.useHuntMode) {
            item {
                HuntModeCard(
                    plan = plan,
                    isScanning = state.huntScanning,
                    onToggleScan = onToggleHuntScan,
                    onRing = onRingTarget
                )
            }
        } else {
            item {
                FoundCard(borderColor = colors.signal.copy(alpha = 0.45f)) {
                    StatusPill(
                        label = "NOT CURRENTLY REACHABLE",
                        tint = colors.signal,
                        background = colors.signalTint,
                        icon = Icons.Rounded.WifiOff
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(plan.headline, style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                    Spacer(Modifier.height(6.dp))
                    Text(plan.guidance, style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                }
            }
        }

        state.ringFeedbackMessage?.let { msg ->
            item {
                FoundCard(containerColor = colors.elevated) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = colors.ink, modifier = Modifier.weight(1f))
                        TextButton(onClick = onClearRingFeedback) { Text("OK") }
                    }
                }
            }
        }

        // Last Known Anchor Card (Graceful degradation backbone)
        item {
            val timeStr = if (plan.lastSeenMillis > 0L) {
                SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(plan.lastSeenMillis))
            } else "Not recorded yet"

            FoundCard {
                Text("LAST KNOWN MEMORY", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                Spacer(Modifier.height(8.dp))
                Text(plan.lastSeenPlace, style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Last detected · $timeStr · Confidence: ${plan.confidence.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (plan.lastSeenLat != null && plan.lastSeenLng != null) {
                        Button(
                            onClick = {
                                val uri = Uri.parse("geo:${plan.lastSeenLat},${plan.lastSeenLng}?q=${plan.lastSeenLat},${plan.lastSeenLng}(${Uri.encode(plan.lastSeenPlace)})")
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.signal)
                        ) {
                            Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Navigate")
                        }
                    }
                    OutlinedButton(
                        onClick = onToggleHuntScan,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(if (state.huntScanning) "Scanning..." else "Scan nearby")
                    }
                }
            }
        }

        // Likely Search Areas
        if (plan.likelyAreas.isNotEmpty()) {
            item {
                Text("LIKELY SEARCH AREAS", style = MaterialTheme.typography.labelMedium, color = colors.muted)
            }
            items(plan.likelyAreas) { area ->
                FoundCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(area.placeLabel, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        Text(area.timeWindow, style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${area.likelihoodLabel} — ${area.reason}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                }
            }
        }

        // Adaptive Search Checklist
        item {
            FoundCard {
                Text("SEARCH CHECKLIST", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                Spacer(Modifier.height(8.dp))
                plan.adaptiveChecklist.forEach { itemText ->
                    val checked = state.checklistState[itemText] == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleChecklist(itemText) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { onToggleChecklist(itemText) })
                        Text(itemText, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                    }
                }
            }
        }

        // Recovery Confirmation CTA
        item {
            Button(
                onClick = { onMarkRecovered(plan.target) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.safe)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("I found it · Restore Protection", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun HuntModeCard(
    plan: RecoveryPlan,
    isScanning: Boolean,
    onToggleScan: () -> Unit,
    onRing: () -> Unit
) {
    val colors = LocalFoundColors.current
    val pulseFraction = when (plan.signalTier) {
        SignalTier.VERY_CLOSE -> 0.95f
        SignalTier.STRONG -> 0.74f
        SignalTier.MODERATE -> 0.52f
        SignalTier.WEAK -> 0.30f
        SignalTier.OFFLINE -> 0.16f
    }

    val animatedFraction by animateFloatAsState(
        targetValue = pulseFraction,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "huntPulse"
    )

    val ringColor by animateColorAsState(
        targetValue = when (plan.signalTier) {
            SignalTier.VERY_CLOSE -> colors.safe
            SignalTier.STRONG -> colors.hunt
            SignalTier.MODERATE -> colors.signal
            else -> colors.muted
        },
        label = "huntColor"
    )

    FoundCard(borderColor = ringColor.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(label = plan.signalTier.label.uppercase(), tint = ringColor, background = ringColor.copy(alpha = 0.15f))
            TextButton(onClick = onToggleScan) {
                Text(if (isScanning) "Pause scan" else "Resume scan")
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(160.dp)) {
                val maxR = size.minDimension / 2f
                drawCircle(color = ringColor.copy(alpha = 0.12f), radius = maxR)
                drawCircle(color = ringColor.copy(alpha = 0.25f), radius = maxR * animatedFraction)
                drawCircle(
                    color = ringColor,
                    radius = maxR * animatedFraction,
                    style = Stroke(width = 4f)
                )
            }
            Text(
                text = plan.signalTier.label,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
        }

        Text(
            text = plan.signalTrend.guidance,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Signal guidance is qualitative because walls, furniture, and bags distort Bluetooth strength.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted
        )

        if (plan.canRing) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onRing,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.signal)
            ) {
                Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Play gentle chime")
            }
        }
    }
}
