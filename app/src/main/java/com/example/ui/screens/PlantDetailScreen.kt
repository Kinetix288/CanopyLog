package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.UserPreferences
import com.example.data.model.GrowthPhase
import com.example.data.model.HarvestRecordEntity
import com.example.data.model.PhaseTargetOverrideEntity
import com.example.data.model.PlantEntity
import com.example.data.model.PlantPhotoEntity
import com.example.data.model.SubstrateProfileEntity
import com.example.data.model.WeightUnit
import com.example.domain.GrowScienceMath
import com.example.ui.components.BeforeAfterPhotoSlider
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LifecycleTelemetryChart
import com.example.ui.components.MinimalMetricPill
import com.example.ui.components.ObsidianCard
import com.example.ui.components.PhaseProgressStepper
import com.example.ui.components.QuickLogMode
import com.example.ui.components.StatusPill
import com.example.ui.components.accentColor
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatShortDate
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import com.example.ui.viewmodel.PlantDetailBundle
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlantDetailScreen(
    bundle: PlantDetailBundle,
    preferences: UserPreferences,
    phaseOverride: PhaseTargetOverrideEntity?,
    substrateProfiles: List<SubstrateProfileEntity> = emptyList(),
    onBack: () -> Unit,
    onToggleDarkCycleSafeMode: (Boolean) -> Unit = {},
    onLinkSubstrateProfile: (PlantEntity, Long?) -> Unit = { _, _ -> },
    onStartCuringFromHarvest: (PlantEntity) -> Unit = {},
    onToggleArchive: (PlantEntity) -> Unit,
    onDeletePlant: (Long) -> Unit,
    onTransitionPhase: (PlantEntity, GrowthPhase, String) -> Unit,
    onQuickLogMode: (Long, QuickLogMode) -> Unit,
    onOpenCareDiagnostics: (PlantEntity) -> Unit,
    onOpenLeafDoctor: (PlantEntity) -> Unit,
    onOpenReminder: (Long) -> Unit,
    onAttachPhoto: (PlantEntity, Uri, String) -> Unit,
    onDeletePhoto: (PlantPhotoEntity) -> Unit,
    onSaveHarvest: (HarvestRecordEntity) -> Unit,
    onDeleteFeeding: (Long) -> Unit,
    onDeleteEnv: (Long) -> Unit,
    onDeleteCare: (Long) -> Unit
) {
    BackHandler { onBack() }

    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val plant = bundle.plant

    var selectedTab by remember { mutableIntStateOf(0) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val tabs = listOf("Overview", "Logs", "Photos & Harvest")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = colors.textPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary
                        )
                    }
                },
                title = {
                    if (plant != null) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = plant.strainName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                if (plant.isArchived) {
                                    StatusPill(text = "Archived", color = colors.textMuted)
                                }
                            }
                            Text(
                                text = "${plant.name} · ${bundle.tent?.name ?: "Unassigned"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    } else {
                        Text("Plant Profile", style = MaterialTheme.typography.titleMedium)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onToggleDarkCycleSafeMode(!preferences.darkCycleSafeMode) },
                        modifier = Modifier.testTag("detail_night_safe_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NightsStay,
                            contentDescription = if (preferences.darkCycleSafeMode) "Disable Dark-Cycle Safe Mode" else "Enable Dark-Cycle Safe Mode",
                            tint = if (preferences.darkCycleSafeMode) colors.alert else colors.textSecondary
                        )
                    }
                    if (plant != null) {
                        IconButton(
                            onClick = { onToggleArchive(plant) },
                            modifier = Modifier.testTag("detail_archive_button")
                        ) {
                            Icon(
                                imageVector = if (plant.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = if (plant.isArchived) "Restore plant" else "Archive plant",
                                tint = if (plant.isArchived) primary else colors.textSecondary
                            )
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("detail_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete plant",
                                tint = colors.textMuted
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (plant == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Outlined.Eco,
                    title = "Plant not found",
                    subtitle = "It may have been removed.",
                    modifier = Modifier.padding(20.dp)
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = primary
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == idx) primary else colors.textSecondary
                            )
                        },
                        modifier = Modifier.testTag("detail_tab_$idx")
                    )
                }
            }

            when (selectedTab) {
                0 -> OverviewTab(
                    plant = plant,
                    bundle = bundle,
                    preferences = preferences,
                    phaseOverride = phaseOverride,
                    substrateProfiles = substrateProfiles,
                    onLinkSubstrateProfile = onLinkSubstrateProfile,
                    onTransitionPhase = onTransitionPhase,
                    onQuickLogMode = onQuickLogMode,
                    onOpenCareDiagnostics = onOpenCareDiagnostics,
                    onOpenLeafDoctor = onOpenLeafDoctor,
                    onOpenReminder = onOpenReminder
                )
                1 -> LogsTab(
                    plant = plant,
                    bundle = bundle,
                    preferences = preferences,
                    phaseOverride = phaseOverride,
                    onQuickLogMode = onQuickLogMode,
                    onDeleteFeeding = onDeleteFeeding,
                    onDeleteEnv = onDeleteEnv,
                    onDeleteCare = onDeleteCare
                )
                2 -> PhotosAndHarvestTab(
                    plant = plant,
                    bundle = bundle,
                    preferences = preferences,
                    onAttachPhoto = onAttachPhoto,
                    onDeletePhoto = onDeletePhoto,
                    onSaveHarvest = onSaveHarvest,
                    onStartCuringFromHarvest = onStartCuringFromHarvest
                )
            }
        }
    }

    if (showDeleteDialog && plant != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete ${plant.strainName}?") },
            text = {
                Text("This permanently deletes ${plant.name} and all its feeding, environment, care, photo, and harvest logs.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeletePlant(plant.id)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.alert,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverviewTab(
    plant: PlantEntity,
    bundle: PlantDetailBundle,
    preferences: UserPreferences,
    phaseOverride: PhaseTargetOverrideEntity?,
    substrateProfiles: List<SubstrateProfileEntity>,
    onLinkSubstrateProfile: (PlantEntity, Long?) -> Unit,
    onTransitionPhase: (PlantEntity, GrowthPhase, String) -> Unit,
    onQuickLogMode: (Long, QuickLogMode) -> Unit,
    onOpenCareDiagnostics: (PlantEntity) -> Unit,
    onOpenLeafDoctor: (PlantEntity) -> Unit,
    onOpenReminder: (Long) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val age = GrowScienceMath.formatAge(plant.plantedAt)
    val stageDays = GrowScienceMath.computeAgeDays(plant.phaseChangedAt)
    val nextPhase = plant.currentPhase.nextPhase()
    val substrateLabel = plant.customSubstrateLabel.ifBlank { plant.substrate.label }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Quick Actions (2x2 clean grid + AI Leaf Doctor shortcut)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onQuickLogMode(plant.id, QuickLogMode.FEED) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_action_feed"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Outlined.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Water / Feed", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onQuickLogMode(plant.id, QuickLogMode.ENV) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_action_environment"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Outlined.Thermostat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Environment", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenCareDiagnostics(plant) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_action_care"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Outlined.Healing, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Care & Health", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onOpenReminder(plant.id) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_action_reminder"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reminder", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = { onOpenLeafDoctor(plant) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_action_leaf_doctor"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Outlined.MedicalServices, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Vision Doctor (Leaf & Trichomes)", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Lifecycle Phase & Identity Card
        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${age.compactLabel} · ${stageDays}d in ${plant.currentPhase.label}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = buildList {
                                if (plant.breeder.isNotBlank()) add(plant.breeder)
                                add(plant.genetics.label)
                                add(plant.photoperiodType.label)
                                add(plant.origin.label)
                                add(substrateLabel)
                                plant.expectedFloweringWeeks?.let { add("${it}w flower") }
                            }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    StatusPill(text = plant.currentPhase.shortLabel, color = plant.currentPhase.accentColor())
                }

                Spacer(modifier = Modifier.height(14.dp))
                PhaseProgressStepper(currentPhase = plant.currentPhase)

                if (nextPhase != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onTransitionPhase(plant, nextPhase, "Advanced to ${nextPhase.label}") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("advance_phase_button")
                    ) {
                        Text("Advance to ${nextPhase.label}", fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GrowthPhase.entries.forEach { phase ->
                        FilterChip(
                            selected = phase == plant.currentPhase,
                            onClick = {
                                if (phase != plant.currentPhase) {
                                    onTransitionPhase(plant, phase, "Set to ${phase.label}")
                                }
                            },
                            label = { Text(phase.shortLabel, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary.copy(alpha = 0.16f),
                                selectedLabelColor = primary
                            )
                        )
                    }
                }

                if (substrateProfiles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Substrate Profile", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = plant.substrateProfileId == null,
                            onClick = { onLinkSubstrateProfile(plant, null) },
                            label = { Text("Default (${plant.substrate.label})", style = MaterialTheme.typography.labelSmall) }
                        )
                        substrateProfiles.forEach { prof ->
                            FilterChip(
                                selected = plant.substrateProfileId == prof.id,
                                onClick = { onLinkSubstrateProfile(plant, prof.id) },
                                label = { Text("${prof.name} (pH ${prof.targetPhMin}–${prof.targetPhMax})", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primary.copy(alpha = 0.16f),
                                    selectedLabelColor = primary
                                )
                            )
                        }
                    }
                }

                if (plant.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = plant.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // Lifecycle MPAndroidChart
        item {
            LifecycleTelemetryChart(
                plant = plant,
                environmentLogs = bundle.environmentLogs,
                feedingLogs = bundle.feedingLogs,
                phaseOverride = phaseOverride
            )
        }

        // Phase Transition History
        if (bundle.transitions.isNotEmpty()) {
            item {
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Phase Milestones",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        bundle.transitions.forEach { t ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildString {
                                        append(t.phase.label)
                                        if (t.notes.isNotBlank()) append(" · ${t.notes}")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatShortDate(t.transitionedAt),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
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
private fun LogsTab(
    plant: PlantEntity,
    bundle: PlantDetailBundle,
    preferences: UserPreferences,
    phaseOverride: PhaseTargetOverrideEntity?,
    onQuickLogMode: (Long, QuickLogMode) -> Unit,
    onDeleteFeeding: (Long) -> Unit,
    onDeleteEnv: (Long) -> Unit,
    onDeleteCare: (Long) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    var filterIdx by remember { mutableIntStateOf(0) }
    val filters = listOf(
        "Feedings (${bundle.feedingLogs.size})",
        "Environment (${bundle.environmentLogs.size})",
        "Care (${bundle.careHealthLogs.size})"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = filterIdx == idx,
                        onClick = { filterIdx = idx },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (filterIdx) {
            0 -> {
                if (bundle.feedingLogs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.WaterDrop,
                            title = "No feedings logged",
                            subtitle = "Use Feed or Quick Log to track water, pH, and EC."
                        )
                    }
                } else {
                    items(bundle.feedingLogs, key = { "feed_${it.id}" }) { log ->
                        val phStatus = GrowScienceMath.evaluatePhStatus(log.inputPh, plant.substrate, phaseOverride)
                        val ecStatus = GrowScienceMath.evaluateEcStatus(log.inputEc, plant.currentPhase, plant.substrate, phaseOverride)
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = log.nutrientBrand.ifBlank { if (log.isFlush) "Plain pH Water" else "Feeding" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = formatDateTime(log.loggedAt),
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                                IconButton(onClick = { onDeleteFeeding(log.id) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete feeding", tint = colors.textMuted, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MinimalMetricPill(
                                    label = "Vol",
                                    value = GrowScienceMath.formatVolume(log.waterVolumeLiters, preferences.volumeUnit)
                                )
                                log.inputPh?.let {
                                    MinimalMetricPill(
                                        label = "pH",
                                        value = String.format(Locale.US, "%.2f", it),
                                        alertStatus = phStatus
                                    )
                                }
                                log.inputEc?.let {
                                    MinimalMetricPill(
                                        label = preferences.conductivityScale.shortLabel,
                                        value = GrowScienceMath.formatConductivity(it, preferences.conductivityScale),
                                        alertStatus = ecStatus
                                    )
                                }
                                log.runoffPh?.let {
                                    MinimalMetricPill(label = "Runoff pH", value = String.format(Locale.US, "%.2f", it))
                                }
                                log.runoffEc?.let {
                                    MinimalMetricPill(
                                        label = "Runoff ${preferences.conductivityScale.shortLabel}",
                                        value = GrowScienceMath.formatConductivity(it, preferences.conductivityScale)
                                    )
                                }
                            }
                            val runoffAlerts = GrowScienceMath.evaluateRunoffAlerts(
                                inputPh = log.inputPh,
                                runoffPh = log.runoffPh,
                                inputEc = log.inputEc,
                                runoffEc = log.runoffEc
                            )
                            if (runoffAlerts.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    runoffAlerts.forEach { alert ->
                                        val tint = if (alert.isSevere) colors.alert else colors.warning
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.WarningAmber,
                                                contentDescription = null,
                                                tint = tint,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = alert.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tint,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                            if (log.additivesSummary.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(log.additivesSummary, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            if (log.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(log.notes, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    OutlinedButton(
                        onClick = { onQuickLogMode(plant.id, QuickLogMode.ENV) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("logs_tab_add_env_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Log Environment Measurement")
                    }
                }
                if (bundle.environmentLogs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Thermostat,
                            title = "No environment readings yet",
                            subtitle = "Tap above to log temperature, humidity, PPFD/DLI, CO₂, and auto-calculated VPD."
                        )
                    }
                } else {
                    items(bundle.environmentLogs, key = { "env_${it.id}" }) { env ->
                        val vpdStatus = GrowScienceMath.evaluateVpdStatus(env.vpdKpa, plant.currentPhase, phaseOverride)
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${GrowScienceMath.formatTemp(env.tempCelsius, preferences.tempUnit)} · ${env.humidityPct.toInt()}% RH",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                IconButton(onClick = { onDeleteEnv(env.id) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete environment log", tint = colors.textMuted, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text(
                                text = "${formatDateTime(env.loggedAt)} · ${env.lightSchedule}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MinimalMetricPill(
                                    label = "VPD",
                                    value = String.format(Locale.US, "%.2f kPa", env.vpdKpa),
                                    alertStatus = vpdStatus
                                )
                                env.ppfd?.let { MinimalMetricPill(label = "PPFD", value = "$it") }
                                env.dli?.let { MinimalMetricPill(label = "DLI", value = String.format(Locale.US, "%.1f", it)) }
                                env.co2Ppm?.let { MinimalMetricPill(label = "CO₂", value = "$it ppm") }
                            }
                            if (env.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(env.notes, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            2 -> {
                if (bundle.careHealthLogs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Healing,
                            title = "No care or diagnostic notes",
                            subtitle = "Track training tags, defoliation, or health diagnostics."
                        )
                    }
                } else {
                    items(bundle.careHealthLogs, key = { "care_${it.id}" }) { care ->
                        val title = when {
                            care.isHealthIssue -> care.healthIssueType.label
                            care.customActionLabel.isNotBlank() -> care.customActionLabel
                            care.trainingType != null -> care.trainingType.label
                            else -> "Journal Note"
                        }
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(
                                        text = if (care.isHealthIssue) care.severity else "Care",
                                        color = if (care.isHealthIssue) colors.alert else MaterialTheme.colorScheme.primary
                                    )
                                    Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                }
                                IconButton(onClick = { onDeleteCare(care.id) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete care log", tint = colors.textMuted, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text(
                                text = formatDateTime(care.loggedAt),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                            if (care.treatmentNotes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(care.treatmentNotes, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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
private fun PhotosAndHarvestTab(
    plant: PlantEntity,
    bundle: PlantDetailBundle,
    preferences: UserPreferences,
    onAttachPhoto: (PlantEntity, Uri, String) -> Unit,
    onDeletePhoto: (PlantPhotoEntity) -> Unit,
    onSaveHarvest: (HarvestRecordEntity) -> Unit,
    onStartCuringFromHarvest: (PlantEntity) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val weightUnit = preferences.weightUnit

    var photoCaption by remember { mutableStateOf("") }
    var showCompare by remember { mutableStateOf(false) }

    val sortedPhotos = remember(bundle.photos) { bundle.photos.sortedBy { it.capturedAt } }
    var beforePhotoId by remember(sortedPhotos) { mutableStateOf(sortedPhotos.firstOrNull()?.id) }
    var afterPhotoId by remember(sortedPhotos) { mutableStateOf(sortedPhotos.lastOrNull()?.id) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachPhoto(plant, uri, photoCaption)
            photoCaption = ""
        }
    }

    // Harvest state
    val rec = bundle.harvestRecord
    var clearPct by remember(rec) { mutableStateOf((rec?.clearPct ?: 15).toString()) }
    var cloudyPct by remember(rec) { mutableStateOf((rec?.cloudyPct ?: 70).toString()) }
    var amberPct by remember(rec) { mutableStateOf((rec?.amberPct ?: 15).toString()) }
    var wetWeightText by remember(rec, weightUnit) {
        val g = rec?.wetTrimGrams ?: 0.0
        val display = if (weightUnit == WeightUnit.GRAMS) g else GrowScienceMath.gramsToOunces(g)
        mutableStateOf(if (g > 0.0) String.format(Locale.US, "%.1f", display) else "")
    }
    var dryWeightText by remember(rec, weightUnit) {
        val g = rec?.dryYieldGrams ?: 0.0
        val display = if (weightUnit == WeightUnit.GRAMS) g else GrowScienceMath.gramsToOunces(g)
        mutableStateOf(if (g > 0.0) String.format(Locale.US, "%.1f", display) else "")
    }
    var curingRhText by remember(rec) { mutableStateOf((rec?.curingHumidityPct ?: 62.0).toString()) }
    var harvestNotes by remember(rec) { mutableStateOf(rec?.notes ?: "") }

    LaunchedEffect(sortedPhotos.size) {
        if (sortedPhotos.size >= 2 && (beforePhotoId == null || afterPhotoId == null || beforePhotoId == afterPhotoId)) {
            beforePhotoId = sortedPhotos.first().id
            afterPhotoId = sortedPhotos.last().id
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Photo Capture & Compare Controls
        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Photo Journal", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            "Auto-tagged with plant age and phase",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    if (sortedPhotos.size >= 2) {
                        FilterChip(
                            selected = showCompare,
                            onClick = { showCompare = !showCompare },
                            leadingIcon = { Icon(Icons.Outlined.Compare, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Compare") },
                            modifier = Modifier.testTag("toggle_photo_compare"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary.copy(alpha = 0.16f),
                                selectedLabelColor = primary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (preferences.darkCycleSafeMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.alert.copy(alpha = 0.14f))
                            .border(1.dp, colors.alert.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.FlashOff, contentDescription = null, tint = colors.alert, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Lights-out reminder: disable camera flash",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.alert,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedTextField(
                    value = photoCaption,
                    onValueChange = { photoCaption = it },
                    label = { Text("Caption (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_plant_photo_button")
                ) {
                    Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add Photo")
                }

                // Interactive Before/After Split-Screen Comparison Slider
                if (showCompare && sortedPhotos.size >= 2) {
                    val before = sortedPhotos.firstOrNull { it.id == beforePhotoId } ?: sortedPhotos.first()
                    val after = sortedPhotos.firstOrNull { it.id == afterPhotoId } ?: sortedPhotos.last()

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Before Photo", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sortedPhotos.forEach { p ->
                            FilterChip(
                                selected = p.id == before.id,
                                onClick = { beforePhotoId = p.id },
                                label = { Text("D${p.ageDaysAtCapture} · ${p.phaseAtCapture.shortLabel}") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("After Photo", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sortedPhotos.forEach { p ->
                            FilterChip(
                                selected = p.id == after.id,
                                onClick = { afterPhotoId = p.id },
                                label = { Text("D${p.ageDaysAtCapture} · ${p.phaseAtCapture.shortLabel}") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    BeforeAfterPhotoSlider(beforePhoto = before, afterPhoto = after)
                }
            }
        }

        if (bundle.photos.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.PhotoLibrary,
                    title = "No photos yet",
                    subtitle = "Add at least two dated photos to unlock the Before/After comparison slider."
                )
            }
        } else {
            items(bundle.photos, key = { "photo_${it.id}" }) { photo ->
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = File(photo.filePath),
                        contentDescription = photo.caption.ifBlank { "Day ${photo.ageDaysAtCapture} photo" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Day ${photo.ageDaysAtCapture} · ${photo.phaseAtCapture.label}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = primary
                            )
                            Text(
                                text = photo.caption.ifBlank { formatDateTime(photo.capturedAt) },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        IconButton(onClick = { onDeletePhoto(photo) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete photo", tint = colors.textMuted)
                        }
                    }
                }
            }
        }

        // Harvest & Post-Harvest Analytics
        item {
            val dryGrams = (dryWeightText.toDoubleOrNull() ?: 0.0).let {
                if (weightUnit == WeightUnit.GRAMS) it else GrowScienceMath.ouncesToGrams(it)
            }
            val watt = bundle.tent?.lightWattage ?: 0
            val gpw = GrowScienceMath.gramsPerWatt(dryGrams, watt)

            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Text("Harvest & Curing Analytics", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))

                Text("Trichome Ratio (%)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = clearPct,
                        onValueChange = { clearPct = it.filter(Char::isDigit) },
                        label = { Text("Clear") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cloudyPct,
                        onValueChange = { cloudyPct = it.filter(Char::isDigit) },
                        label = { Text("Cloudy") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = amberPct,
                        onValueChange = { amberPct = it.filter(Char::isDigit) },
                        label = { Text("Amber") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wetWeightText,
                        onValueChange = { wetWeightText = it },
                        label = { Text("Wet (${weightUnit.symbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dryWeightText,
                        onValueChange = { dryWeightText = it },
                        label = { Text("Dry (${weightUnit.symbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = curingRhText,
                        onValueChange = { curingRhText = it },
                        label = { Text("Jar RH%") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }

                val wetGramsNow = (wetWeightText.toDoubleOrNull() ?: 0.0).let {
                    if (weightUnit == WeightUnit.GRAMS) it else GrowScienceMath.ouncesToGrams(it)
                }
                val retentionPct = GrowScienceMath.wetToDryRetentionPct(wetGramsNow, dryGrams)

                if (gpw > 0.0 || retentionPct != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (gpw > 0.0) {
                            MinimalMetricPill(
                                label = "Efficiency (${watt}W)",
                                value = String.format(Locale.US, "%.2f g/W", gpw)
                            )
                        }
                        if (retentionPct != null) {
                            MinimalMetricPill(
                                label = "Wet→Dry Retention",
                                value = String.format(Locale.US, "%.1f%%", retentionPct)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = harvestNotes,
                    onValueChange = { harvestNotes = it },
                    label = { Text("Aroma, Dry & Cure Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        val wetGrams = (wetWeightText.toDoubleOrNull() ?: 0.0).let {
                            if (weightUnit == WeightUnit.GRAMS) it else GrowScienceMath.ouncesToGrams(it)
                        }
                        onSaveHarvest(
                            HarvestRecordEntity(
                                id = rec?.id ?: 0L,
                                plantId = plant.id,
                                harvestedAt = rec?.harvestedAt ?: System.currentTimeMillis(),
                                clearPct = clearPct.toIntOrNull() ?: 0,
                                cloudyPct = cloudyPct.toIntOrNull() ?: 0,
                                amberPct = amberPct.toIntOrNull() ?: 0,
                                wetTrimGrams = wetGrams,
                                dryYieldGrams = dryGrams,
                                lightWattage = bundle.tent?.lightWattage ?: rec?.lightWattage ?: 480,
                                curingHumidityPct = curingRhText.toDoubleOrNull(),
                                notes = harvestNotes.trim()
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Harvest Record", fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onStartCuringFromHarvest(plant) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("start_curing_from_harvest_button")
                ) {
                    Icon(Icons.Outlined.Air, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Start Drying / Curing Batch", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
