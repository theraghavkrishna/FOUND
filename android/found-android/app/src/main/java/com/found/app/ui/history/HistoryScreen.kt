package com.found.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.found.app.domain.model.MemoryEvent
import com.found.app.domain.model.PartId
import com.found.app.domain.model.TimelineKind
import com.found.app.ui.FoundUiState
import com.found.app.ui.components.FoundCard
import com.found.app.ui.components.StatusPill
import com.found.app.ui.theme.LocalFoundColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    ALERTS("Alerts"),
    LEFT("Left"),
    RIGHT("Right"),
    CASE("Case")
}

@Composable
fun HistoryScreen(state: FoundUiState) {
    val colors = LocalFoundColors.current
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(state.timeline, filter, query) {
        state.timeline.filter { ev ->
            val matchesFilter = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.ALERTS -> ev.kind == TimelineKind.WARNING || ev.kind == TimelineKind.LOST
                HistoryFilter.LEFT -> ev.part == PartId.LEFT || ev.part == null
                HistoryFilter.RIGHT -> ev.part == PartId.RIGHT || ev.part == null
                HistoryFilter.CASE -> ev.part == PartId.CASE || ev.part == null
            }
            val matchesQuery = query.isBlank() ||
                ev.title.contains(query, ignoreCase = true) ||
                ev.detail.contains(query, ignoreCase = true) ||
                ev.placeLabel.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("EVENT MEMORY", style = MaterialTheme.typography.labelMedium, color = colors.muted)
            Spacer(Modifier.height(4.dp))
            Text("Where did I last have it?", style = MaterialTheme.typography.displaySmall, color = colors.ink)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search places, alerts, or parts...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HistoryFilter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                FoundCard {
                    Text("No memory events yet", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Meaningful detections, separations, and recoveries are saved locally on your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { ev ->
                TimelineRow(ev)
            }
        }
    }
}

@Composable
private fun TimelineRow(ev: MemoryEvent) {
    val colors = LocalFoundColors.current
    val timeText = remember(ev.timestampMillis) {
        SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(ev.timestampMillis))
    }
    val tint = when (ev.kind) {
        TimelineKind.SAFE, TimelineKind.RECOVERED -> colors.safe
        TimelineKind.WARNING, TimelineKind.HEALTH -> colors.signal
        TimelineKind.LOST -> colors.lost
        TimelineKind.SUPPRESSED, TimelineKind.TRANSITION -> colors.hunt
    }

    FoundCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(timeText, style = MaterialTheme.typography.labelMedium, color = colors.muted)
            StatusPill(
                label = ev.part?.shortName?.uppercase() ?: "SET",
                tint = tint,
                background = tint.copy(alpha = 0.14f)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(ev.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
        Spacer(Modifier.height(2.dp))
        Text(ev.detail, style = MaterialTheme.typography.bodySmall, color = colors.muted)
        Spacer(Modifier.height(6.dp))
        Text("${ev.placeLabel} · ${ev.confidence.label}", style = MaterialTheme.typography.labelMedium, color = colors.muted)
    }
}
