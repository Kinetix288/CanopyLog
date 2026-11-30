package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAlert
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.GrowReminderEntity
import com.example.domain.GrowScienceMath
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ObsidianCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import com.example.ui.viewmodel.CanopyUiState
import java.util.Locale

private data class TimelineEvent(
    val id: String,
    val timestamp: Long,
    val plantName: String,
    val category: String,
    val title: String,
    val details: String
)

@Composable
fun CalendarScreen(
    uiState: CanopyUiState,
    onAddReminderClick: () -> Unit,
    onToggleReminderCompleted: (GrowReminderEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val prefs = uiState.preferences
    var showCompleted by remember { mutableStateOf(false) }

    val plantMap = remember(uiState.plants) { uiState.plants.associateBy { it.id } }
    val tentMap = remember(uiState.tents) { uiState.tents.associateBy { it.id } }

    val reminders = remember(uiState.reminders, showCompleted) {
        uiState.reminders
            .filter { if (showCompleted) true else !it.isCompleted }
            .sortedBy { it.dueAt }
    }

    val history = remember(uiState.feedingLogs, uiState.environmentLogs, uiState.careHealthLogs, prefs, plantMap, tentMap) {
        val events = mutableListOf<TimelineEvent>()
        uiState.feedingLogs.forEach { f ->
            val pName = plantMap[f.plantId]?.let { "${it.name} · ${it.strainName}" } ?: "Plant"
            val parts = buildList {
                add(GrowScienceMath.formatVolume(f.waterVolumeLiters, prefs.volumeUnit))
                f.inputPh?.let { add("pH ${String.format(Locale.US, "%.1f", it)}") }
                f.inputEc?.let { add(GrowScienceMath.formatConductivity(it, prefs.conductivityScale)) }
                if (f.additivesSummary.isNotBlank()) add(f.additivesSummary)
            }
            events += TimelineEvent(
                id = "feed_${f.id}",
                timestamp = f.loggedAt,
                plantName = pName,
                category = if (f.isFlush) "Water" else "Feed",
                title = f.nutrientBrand.ifBlank { if (f.isFlush) "Plain Water" else "Feeding" },
                details = parts.joinToString(" · ")
            )
        }
        uiState.environmentLogs.forEach { e ->
            val pName = e.plantId?.let { plantMap[it] }?.let { "${it.name} · ${it.strainName}" }
                ?: e.tentId?.let { tentMap[it]?.name }
                ?: "Grow Room"
            events += TimelineEvent(
                id = "env_${e.id}",
                timestamp = e.loggedAt,
                plantName = pName,
                category = "Environment",
                title = "${GrowScienceMath.formatTemp(e.tempCelsius, prefs.tempUnit)} · ${e.humidityPct.toInt()}% RH",
                details = buildList {
                    add(String.format(Locale.US, "VPD %.2f kPa", e.vpdKpa))
                    e.dli?.let { add(String.format(Locale.US, "DLI %.1f", it)) }
                    e.co2Ppm?.let { add("${it} ppm CO₂") }
                }.joinToString(" · ")
            )
        }
        uiState.careHealthLogs.forEach { c ->
            val pName = plantMap[c.plantId]?.let { "${it.name} · ${it.strainName}" } ?: "Plant"
            val label = when {
                c.isHealthIssue -> c.healthIssueType.label
                c.customActionLabel.isNotBlank() -> c.customActionLabel
                c.trainingType != null -> c.trainingType.label
                else -> "Journal Note"
            }
            events += TimelineEvent(
                id = "care_${c.id}",
                timestamp = c.loggedAt,
                plantName = pName,
                category = if (c.isHealthIssue) "Health" else "Care",
                title = label,
                details = c.treatmentNotes.ifBlank { c.severity }
            )
        }
        events.sortedByDescending { it.timestamp }.take(40)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("calendar_screen_list"),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Schedule & Logs",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Reminders and recent journal history",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = showCompleted,
                            onClick = { showCompleted = !showCompleted },
                            label = { Text(if (showCompleted) "All" else "Pending") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary.copy(alpha = 0.16f),
                                selectedLabelColor = primary
                            )
                        )
                        OutlinedButton(
                            onClick = onAddReminderClick,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("add_reminder_header_button")
                        ) {
                            Icon(Icons.Outlined.AddAlert, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Reminders",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
            }

            if (reminders.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.CalendarMonth,
                        title = "All caught up",
                        subtitle = "Schedule watering, feeding, or phase check reminders below."
                    )
                }
            } else {
                items(reminders, key = { "rem_${it.id}" }) { rem ->
                    val plant = plantMap[rem.plantId]
                    val isOverdue = !rem.isCompleted && rem.dueAt < System.currentTimeMillis()
                    ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { onToggleReminderCompleted(rem) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (rem.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = if (rem.isCompleted) "Reopen reminder" else "Complete reminder",
                                    tint = if (rem.isCompleted) primary else colors.textMuted
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rem.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (rem.isCompleted) colors.textMuted else colors.textPrimary,
                                    textDecoration = if (rem.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text(
                                    text = buildString {
                                        append(plant?.name ?: "Canopy")
                                        append(" · ")
                                        append(formatDateTime(rem.dueAt))
                                        if (rem.repeatIntervalDays > 0) append(" · every ${rem.repeatIntervalDays}d")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOverdue) colors.alert else colors.textSecondary
                                )
                                if (rem.notes.isNotBlank()) {
                                    Text(
                                        text = rem.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteReminder(rem.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete reminder",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Recent Journal Timeline",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
            }

            if (history.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = "No logs recorded yet",
                        subtitle = "Use Quick Log to record watering, feeds, environment, or care."
                    )
                }
            } else {
                items(history, key = { it.id }) { event ->
                    val badgeColor = when (event.category) {
                        "Feed", "Water" -> colors.hydro
                        "Environment" -> primary
                        "Health" -> colors.alert
                        else -> colors.warning
                    }
                    ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(text = event.category, color = badgeColor)
                            Text(
                                text = formatDateTime(event.timestamp),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${event.plantName} · ${event.details}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}
