package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.data.model.DashboardMetric
import com.example.data.model.DashboardSection
import com.example.data.model.GrowReminderEntity
import com.example.data.model.PhaseTargetOverrideEntity
import com.example.data.model.RangeStatus
import com.example.domain.GrowScienceMath
import com.example.domain.QuietHoursEvaluator
import com.example.ui.components.MinimalMetricPill
import com.example.ui.components.ObsidianCard
import com.example.ui.components.PhaseProgressStepper
import com.example.ui.components.StatusPill
import com.example.ui.components.accentColor
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatRelativeDays
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import com.example.ui.viewmodel.CanopyUiState
import com.example.ui.viewmodel.PlantDashboardItem
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    uiState: CanopyUiState,
    onSelectTentFilter: (Long?) -> Unit,
    onOpenPlantDetail: (Long) -> Unit,
    onQuickLogGlobal: () -> Unit,
    onLogEnvironmentClick: () -> Unit,
    onQuickLogPlant: (Long) -> Unit,
    onAddPlantClick: () -> Unit,
    onAddTentClick: () -> Unit,
    onOpenArchivedPlants: () -> Unit,
    onToggleReminderDone: (GrowReminderEntity) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenTools: () -> Unit,
    onToggleDarkCycleSafeMode: (Boolean) -> Unit = {}
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val prefs = uiState.preferences
    val activeItems = uiState.dashboardItems
    val archivedCount = remember(uiState.plants) { uiState.plants.count { it.isArchived } }
    val tentMap = remember(uiState.tents) { uiState.tents.associateBy { it.id } }
    val latestStandaloneEnv = remember(uiState.environmentLogs, uiState.selectedTentFilterId) {
        uiState.environmentLogs.firstOrNull { env ->
            uiState.selectedTentFilterId == null || env.tentId == uiState.selectedTentFilterId
        }
    }
    val pendingReminders = uiState.reminders
        .filter { !it.isCompleted }
        .sortedBy { it.dueAt }

    val orderedVisibleSections = prefs.dashboardSectionOrder.filterNot { it in prefs.hiddenDashboardSections }

    val isQuietNow = prefs.quietHoursEnabled &&
        QuietHoursEvaluator.isCurrentlyQuiet(prefs.quietStartMinutes, prefs.quietEndMinutes)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            orderedVisibleSections.forEach { section ->
                when (section) {
                    DashboardSection.SUMMARY -> {
                        item(key = "section_summary") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "CanopyLog",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${activeItems.size} active · ${uiState.tents.size} spaces",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (archivedCount > 0) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(colors.subtleSurface)
                                                    .border(1.dp, colors.border, RoundedCornerShape(50))
                                                    .clickable(onClick = onOpenArchivedPlants)
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                                    .testTag("dashboard_archive_chip"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Archive,
                                                    contentDescription = "Open archived plants",
                                                    tint = colors.textSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Archive ($archivedCount)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textSecondary
                                                )
                                            }
                                        }

                                        // Dark-Cycle Safe Mode quick toggle
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(if (prefs.darkCycleSafeMode) colors.alert.copy(alpha = 0.18f) else colors.subtleSurface)
                                                .border(
                                                    width = 1.dp,
                                                    color = if (prefs.darkCycleSafeMode) colors.alert.copy(alpha = 0.55f) else colors.border,
                                                    shape = RoundedCornerShape(50)
                                                )
                                                .clickable { onToggleDarkCycleSafeMode(!prefs.darkCycleSafeMode) }
                                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                                .testTag("dashboard_night_safe_toggle"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.NightsStay,
                                                contentDescription = if (prefs.darkCycleSafeMode) "Disable Dark-Cycle Safe Mode" else "Enable Dark-Cycle Safe Mode",
                                                tint = if (prefs.darkCycleSafeMode) colors.alert else colors.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            if (prefs.darkCycleSafeMode) {
                                                Text(
                                                    text = "Night",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.alert,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        if (prefs.notificationsEnabled) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(colors.subtleSurface)
                                                    .border(1.dp, colors.border, RoundedCornerShape(50))
                                                    .clickable(onClick = onOpenCalendar)
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isQuietNow) Icons.Outlined.NotificationsOff else Icons.Outlined.NotificationsActive,
                                                    contentDescription = if (isQuietNow) "Quiet hours active" else "Reminders active",
                                                    tint = if (isQuietNow) colors.textMuted else primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (isQuietNow) "Quiet" else "${pendingReminders.size} due",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isQuietNow) colors.textMuted else colors.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }

                                // Fast, unmistakable Quick Actions Strip
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onLogEnvironmentClick,
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .testTag("dashboard_log_environment_button"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Thermostat,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Log Environment",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (uiState.plants.any { !it.isArchived }) {
                                                onQuickLogGlobal()
                                            } else {
                                                onAddPlantClick()
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("dashboard_quick_feed_button"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.plants.any { !it.isArchived }) Icons.Outlined.WaterDrop else Icons.Outlined.Add,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (uiState.plants.any { !it.isArchived }) "Water / Feed" else "Add Plant",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (uiState.tents.isNotEmpty()) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        item {
                                            FilterChip(
                                                selected = uiState.selectedTentFilterId == null,
                                                onClick = { onSelectTentFilter(null) },
                                                label = { Text("All Spaces") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = primary.copy(alpha = 0.16f),
                                                    selectedLabelColor = primary
                                                )
                                            )
                                        }
                                        items(uiState.tents, key = { it.id }) { tent ->
                                            FilterChip(
                                                selected = uiState.selectedTentFilterId == tent.id,
                                                onClick = { onSelectTentFilter(tent.id) },
                                                label = { Text(tent.name) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = primary.copy(alpha = 0.16f),
                                                    selectedLabelColor = primary
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DashboardSection.WEEKLY_SUMMARY -> {
                        item(key = "section_weekly_summary") {
                            val digest = uiState.weeklyDigest
                            ObsidianCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("weekly_summary_card")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoGraph,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "7-Day Grow Summary",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (digest.curingJarsDue > 0) {
                                        StatusPill(
                                            text = "${digest.curingJarsDue} jar${if (digest.curingJarsDue == 1) "" else "s"} to burp",
                                            color = colors.warning,
                                            modifier = Modifier.clickable(onClick = onOpenTools)
                                        )
                                    } else {
                                        Text(
                                            text = "Last 7 days",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                if (digest.totalActivities == 0 && digest.curingJarsDue == 0) {
                                    Text(
                                        text = "No activity logged in the last 7 days. Tap + below to log a feed, environment reading, or care note.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                } else {
                                    val dominantPhase = activeItems.firstOrNull()?.plant?.currentPhase
                                        ?: com.example.data.model.GrowthPhase.VEGETATIVE
                                    val avgVpdStatus = digest.avgVpdKpa?.let {
                                        GrowScienceMath.evaluateVpdStatus(it, dominantPhase, uiState.phaseOverrides[dominantPhase])
                                    } ?: RangeStatus.UNKNOWN

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(modifier = Modifier.clickable(onClick = onQuickLogGlobal)) {
                                            MinimalMetricPill(
                                                label = "Feeds",
                                                value = digest.feedingCount.toString()
                                            )
                                        }
                                        Box(modifier = Modifier.clickable(onClick = onLogEnvironmentClick)) {
                                            MinimalMetricPill(
                                                label = "Avg VPD",
                                                value = digest.avgVpdKpa?.let { String.format(Locale.US, "%.2f kPa", it) } ?: "—",
                                                alertStatus = avgVpdStatus
                                            )
                                        }
                                        Box(modifier = Modifier.clickable(onClick = onQuickLogGlobal)) {
                                            MinimalMetricPill(
                                                label = "Care & Photos",
                                                value = "${digest.careCount + digest.photoCount}"
                                            )
                                        }
                                        Box(modifier = Modifier.clickable(onClick = onOpenCalendar)) {
                                            MinimalMetricPill(
                                                label = "Tasks Done",
                                                value = digest.completedRemindersCount.toString()
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    val insightLine = when {
                                        avgVpdStatus == RangeStatus.HIGH -> "7-day VPD trending high (${String.format(Locale.US, "%.2f", digest.avgVpdKpa)} kPa) — check RH or exhaust."
                                        avgVpdStatus == RangeStatus.LOW -> "7-day VPD trending low (${String.format(Locale.US, "%.2f", digest.avgVpdKpa)} kPa) — monitor airflow & dehumidification."
                                        digest.curingJarsDue > 0 -> "${digest.curingJarsDue} curing jar${if (digest.curingJarsDue == 1) "" else "s"} ready for fresh air exchange."
                                        else -> "${digest.totalActivities} logged actions this week · tap any metric to add an entry."
                                    }
                                    Text(
                                        text = insightLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    DashboardSection.ACTIVE_CANOPY -> {
                        if (activeItems.isEmpty() && latestStandaloneEnv != null) {
                            item(key = "section_latest_room_env") {
                                val spaceLabel = latestStandaloneEnv.tentId?.let { tentMap[it]?.name } ?: "Grow Room"
                                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Latest Environment · $spaceLabel",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${formatDateTime(latestStandaloneEnv.loggedAt)} · ${latestStandaloneEnv.lightSchedule}",
                                                fontFamily = JetBrainsMonoFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textMuted
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = onLogEnvironmentClick,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("Log New", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MinimalMetricPill(
                                            label = "Temp",
                                            value = GrowScienceMath.formatTemp(latestStandaloneEnv.tempCelsius, prefs.tempUnit)
                                        )
                                        MinimalMetricPill(
                                            label = "RH",
                                            value = "${latestStandaloneEnv.humidityPct.toInt()}%"
                                        )
                                        MinimalMetricPill(
                                            label = "VPD",
                                            value = String.format(Locale.US, "%.2f kPa", latestStandaloneEnv.vpdKpa)
                                        )
                                        latestStandaloneEnv.dli?.let {
                                            MinimalMetricPill(
                                                label = "DLI",
                                                value = String.format(Locale.US, "%.1f", it)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "section_canopy_header") {
                            Text(
                                text = "Active Canopy",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary
                            )
                        }

                        if (activeItems.isEmpty()) {
                            item(key = "section_canopy_empty") {
                                val hasAnyPlants = uiState.plants.any { !it.isArchived }
                                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(primary.copy(alpha = 0.10f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Eco,
                                                contentDescription = null,
                                                tint = primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Text(
                                            text = if (hasAnyPlants) "No plants in this space" else "Your grow journal is ready",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = if (hasAnyPlants) {
                                                "Select another space or add a plant here."
                                            } else {
                                                "Add your grow spaces and plants, or log room environment measurements right away."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = onAddTentClick,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("empty_add_space_button")
                                            ) {
                                                Text("+ Grow Space")
                                            }
                                            Button(
                                                onClick = onAddPlantClick,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("empty_add_plant_button")
                                            ) {
                                                Text("+ Add Plant", fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            items(activeItems, key = { "dash_plant_${it.plant.id}" }) { item ->
                                MinimalPlantDashboardCard(
                                    item = item,
                                    preferences = prefs,
                                    phaseOverride = uiState.phaseOverrides[item.plant.currentPhase],
                                    onClick = { onOpenPlantDetail(item.plant.id) },
                                    onQuickLog = { onQuickLogPlant(item.plant.id) }
                                )
                            }
                        }
                    }

                    DashboardSection.UPCOMING_CARE -> {
                        if (pendingReminders.isNotEmpty()) {
                            item(key = "section_reminders") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Upcoming Care",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.textSecondary
                                        )
                                        Text(
                                            text = "See all",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = primary,
                                            modifier = Modifier
                                                .clickable(onClick = onOpenCalendar)
                                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                        )
                                    }
                                    val plantMap = uiState.plants.associateBy { it.id }
                                    ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            pendingReminders.take(3).forEach { rem ->
                                                val p = plantMap[rem.plantId]
                                                val isOverdue = rem.dueAt < System.currentTimeMillis()
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = rem.title,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = colors.textPrimary,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${p?.name ?: "Canopy"} · ${formatDateTime(rem.dueAt)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isOverdue) colors.alert else colors.textMuted
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onToggleReminderDone(rem) },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.CheckCircle,
                                                            contentDescription = "Mark ${rem.title} completed",
                                                            tint = primary,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MinimalPlantDashboardCard(
    item: PlantDashboardItem,
    preferences: UserPreferences,
    phaseOverride: PhaseTargetOverrideEntity?,
    onClick: () -> Unit,
    onQuickLog: () -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val plant = item.plant
    val visible = preferences.visibleCardMetrics
    val age = GrowScienceMath.formatAge(plant.plantedAt)

    val phStatus = GrowScienceMath.evaluatePhStatus(
        item.latestFeeding?.inputPh,
        plant.substrate,
        phaseOverride
    )
    val ecStatus = GrowScienceMath.evaluateEcStatus(
        item.latestFeeding?.inputEc,
        plant.currentPhase,
        plant.substrate,
        phaseOverride
    )
    val vpdStatus = item.latestEnv?.let {
        GrowScienceMath.evaluateVpdStatus(it.vpdKpa, plant.currentPhase, phaseOverride)
    } ?: RangeStatus.UNKNOWN

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_plant_card_${plant.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = plant.strainName,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StatusPill(
                        text = plant.currentPhase.shortLabel,
                        color = plant.currentPhase.accentColor()
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val subtitleParts = buildList {
                    add(plant.name)
                    if (DashboardMetric.AGE in visible) add(age.compactLabel)
                    add(item.tentName)
                }
                Text(
                    text = subtitleParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Clean single-tap Quick Log button
            IconButton(
                onClick = onQuickLog,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.subtleSurface)
                    .border(1.dp, colors.border, CircleShape)
                    .testTag("card_quick_log_${plant.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Quick log for ${plant.strainName}",
                    tint = primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (DashboardMetric.PHASE_PROGRESS in visible) {
            Spacer(modifier = Modifier.height(12.dp))
            PhaseProgressStepper(currentPhase = plant.currentPhase, compact = true)
        }

        val hasMetricPills = DashboardMetric.LAST_WATERED in visible ||
            DashboardMetric.INPUT_PH in visible ||
            DashboardMetric.EC_PPM in visible ||
            DashboardMetric.VPD in visible ||
            DashboardMetric.DLI in visible

        if (hasMetricPills) {
            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (DashboardMetric.LAST_WATERED in visible) {
                    MinimalMetricPill(
                        label = "Water",
                        value = item.latestFeeding?.let { formatRelativeDays(it.loggedAt) } ?: "—"
                    )
                }
                if (DashboardMetric.INPUT_PH in visible) {
                    MinimalMetricPill(
                        label = "pH",
                        value = item.latestFeeding?.inputPh?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                        alertStatus = phStatus
                    )
                }
                if (DashboardMetric.EC_PPM in visible) {
                    MinimalMetricPill(
                        label = preferences.conductivityScale.shortLabel,
                        value = item.latestFeeding?.inputEc?.let {
                            GrowScienceMath.formatConductivity(it, preferences.conductivityScale)
                        } ?: "—",
                        alertStatus = ecStatus
                    )
                }
                if (DashboardMetric.VPD in visible) {
                    MinimalMetricPill(
                        label = "VPD",
                        value = item.latestEnv?.let { String.format(Locale.US, "%.2f", it.vpdKpa) } ?: "—",
                        alertStatus = vpdStatus
                    )
                }
                if (DashboardMetric.DLI in visible) {
                    MinimalMetricPill(
                        label = "DLI",
                        value = item.latestEnv?.dli?.let { String.format(Locale.US, "%.0f", it) } ?: "—"
                    )
                }
            }
        }
    }
}
