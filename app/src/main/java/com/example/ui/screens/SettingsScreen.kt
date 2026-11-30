package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentPalette
import com.example.data.model.ConductivityScale
import com.example.data.model.DashboardMetric
import com.example.data.model.DashboardSection
import com.example.data.model.GrowTentEntity
import com.example.data.model.GrowthPhase
import com.example.data.model.PhaseTargetOverrideEntity
import com.example.data.model.SubstrateType
import com.example.data.model.TempUnit
import com.example.data.model.ThemeMode
import com.example.data.model.VolumeUnit
import com.example.data.model.WeightUnit
import com.example.domain.QuietHoursEvaluator
import com.example.ui.components.ObsidianCard
import com.example.ui.theme.AmberAccentDark
import com.example.ui.theme.EmeraldAccentDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import com.example.ui.theme.MonoAccentDark
import com.example.ui.theme.SageAccentDark
import com.example.ui.theme.SlateAccentDark
import com.example.ui.viewmodel.CanopyUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: CanopyUiState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPalette: (AccentPalette) -> Unit,
    onDarkCycleSafeModeToggle: (Boolean) -> Unit = {},
    onSetTempUnit: (TempUnit) -> Unit,
    onSetVolumeUnit: (VolumeUnit) -> Unit,
    onSetConductivityScale: (ConductivityScale) -> Unit,
    onSetWeightUnit: (WeightUnit) -> Unit,
    onToggleCardMetric: (DashboardMetric) -> Unit,
    onMoveDashboardSection: (DashboardSection, Boolean) -> Unit,
    onToggleSectionVisibility: (DashboardSection) -> Unit,
    onAddTentClick: () -> Unit,
    onEditTentClick: (GrowTentEntity) -> Unit,
    onDeleteTent: (Long) -> Unit,
    onAddCustomTrainingTag: (String) -> Unit,
    onRemoveCustomTrainingTag: (String) -> Unit,
    onAddCustomNutrientBrand: (String) -> Unit,
    onRemoveCustomNutrientBrand: (String) -> Unit,
    onAddCustomSubstrate: (String) -> Unit,
    onRemoveCustomSubstrate: (String) -> Unit,
    onSavePhaseOverride: (PhaseTargetOverrideEntity) -> Unit,
    onResetPhaseOverride: (GrowthPhase) -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    onQuietHoursToggle: (Boolean) -> Unit,
    onQuietHoursWindowChange: (Int, Int) -> Unit,
    onTestNotification: () -> Unit,
    onExportJsonClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onFactoryReset: () -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val prefs = uiState.preferences
    var showFactoryResetDialog by remember { mutableStateOf(false) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onNotificationsToggle(true)
    }

    // Custom taxonomy input states
    var newTagInput by remember { mutableStateOf("") }
    var newBrandInput by remember { mutableStateOf("") }
    var newSubstrateInput by remember { mutableStateOf("") }

    // Custom Phase Target Editor State
    var editingPhase by remember { mutableStateOf(GrowthPhase.VEGETATIVE) }
    val currentOverride = uiState.phaseOverrides[editingPhase]
    var phMinText by remember { mutableStateOf("") }
    var phMaxText by remember { mutableStateOf("") }
    var ecMinText by remember { mutableStateOf("") }
    var ecMaxText by remember { mutableStateOf("") }
    var vpdMinText by remember { mutableStateOf("") }
    var vpdMaxText by remember { mutableStateOf("") }

    LaunchedEffect(editingPhase, currentOverride) {
        phMinText = (currentOverride?.phMin ?: SubstrateType.COCO_COIR.phMin).toString()
        phMaxText = (currentOverride?.phMax ?: SubstrateType.COCO_COIR.phMax).toString()
        ecMinText = (currentOverride?.ecMin ?: editingPhase.ecMin).toString()
        ecMaxText = (currentOverride?.ecMax ?: editingPhase.ecMax).toString()
        vpdMinText = (currentOverride?.vpdMin ?: editingPhase.vpdMin).toString()
        vpdMaxText = (currentOverride?.vpdMax ?: editingPhase.vpdMax).toString()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen_list"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Theme, units, dashboard layout, taxonomy & targets",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        // 1. Appearance (Theme Mode & Accent Palette)
        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))

                Text("Theme Mode", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary.copy(alpha = 0.16f),
                                selectedLabelColor = primary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Accent Palette", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AccentPalette.entries.forEach { pal ->
                        val swatch = when (pal) {
                            AccentPalette.SAGE -> SageAccentDark
                            AccentPalette.EMERALD -> EmeraldAccentDark
                            AccentPalette.SLATE -> SlateAccentDark
                            AccentPalette.AMBER -> AmberAccentDark
                            AccentPalette.MONOCHROME -> MonoAccentDark
                        }
                        FilterChip(
                            selected = prefs.accentPalette == pal,
                            onClick = { onSetAccentPalette(pal) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                )
                            },
                            label = { Text(pal.label) },
                            modifier = Modifier.testTag("accent_${pal.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dark-Cycle Safe Mode",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Low-luminance deep red night UI + lights-out flash reminder",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = prefs.darkCycleSafeMode,
                        onCheckedChange = onDarkCycleSafeModeToggle,
                        modifier = Modifier.testTag("settings_dark_cycle_safe_switch")
                    )
                }
            }
        }

        // 2. Dashboard Personalization
        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Text("Dashboard Personalization", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    "Choose metrics displayed on plant cards and arrange sections",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text("Visible Plant Card Metrics", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DashboardMetric.entries.forEach { metric ->
                        FilterChip(
                            selected = metric in prefs.visibleCardMetrics,
                            onClick = { onToggleCardMetric(metric) },
                            label = { Text(metric.label) },
                            modifier = Modifier.testTag("metric_toggle_${metric.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary.copy(alpha = 0.16f),
                                selectedLabelColor = primary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Section Order & Visibility", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    prefs.dashboardSectionOrder.forEachIndexed { idx, section ->
                        val isHidden = section in prefs.hiddenDashboardSections
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = section.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isHidden) colors.textMuted else colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Row {
                                IconButton(
                                    onClick = { onMoveDashboardSection(section, true) },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move ${section.label} up", tint = if (idx > 0) colors.textSecondary else colors.border)
                                }
                                IconButton(
                                    onClick = { onMoveDashboardSection(section, false) },
                                    enabled = idx < prefs.dashboardSectionOrder.lastIndex,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move ${section.label} down", tint = if (idx < prefs.dashboardSectionOrder.lastIndex) colors.textSecondary else colors.border)
                                }
                                IconButton(
                                    onClick = { onToggleSectionVisibility(section) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (isHidden) "Show ${section.label}" else "Hide ${section.label}",
                                        tint = if (isHidden) colors.textMuted else primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Units & Scales
        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Text("Units & Scales", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))

                Text("Temperature", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TempUnit.entries.forEach { u ->
                        FilterChip(selected = prefs.tempUnit == u, onClick = { onSetTempUnit(u) }, label = { Text(u.label) })
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                Text("Water / Tank Volume", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VolumeUnit.entries.forEach { u ->
                        FilterChip(selected = prefs.volumeUnit == u, onClick = { onSetVolumeUnit(u) }, label = { Text(u.label) })
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                Text("Conductivity Scale", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConductivityScale.entries.forEach { s ->
                        FilterChip(selected = prefs.conductivityScale == s, onClick = { onSetConductivityScale(s) }, label = { Text(s.label) })
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                Text("Harvest Weight", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeightUnit.entries.forEach { u ->
                        FilterChip(selected = prefs.weightUnit == u, onClick = { onSetWeightUnit(u) }, label = { Text(u.label) })
                    }
                }
            }
        }

        // 4. Custom Taxonomy (Grow Spaces, Tags, Brands, Substrates)
        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Grow Spaces & Custom Taxonomy", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    TextButton(onClick = onAddTentClick) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Space")
                    }
                }

                uiState.tents.forEach { tent ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tent.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text(
                                "${tent.dimensionsLabel} · ${tent.lightWattage}W · ${tent.lightSchedule}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                        Row {
                            IconButton(onClick = { onEditTentClick(tent) }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit ${tent.name}", tint = primary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteTent(tent.id) }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${tent.name}", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                TaxonomyEditorSection(
                    title = "Custom Training & Care Tags",
                    inputValue = newTagInput,
                    onInputChange = { newTagInput = it },
                    placeholder = "e.g. Mainlining, Compost Tea",
                    items = prefs.customTrainingTags,
                    onAdd = {
                        onAddCustomTrainingTag(newTagInput)
                        newTagInput = ""
                    },
                    onRemove = onRemoveCustomTrainingTag
                )

                Spacer(modifier = Modifier.height(12.dp))
                TaxonomyEditorSection(
                    title = "Nutrient Brands",
                    inputValue = newBrandInput,
                    onInputChange = { newBrandInput = it },
                    placeholder = "e.g. Plagron, Mills",
                    items = prefs.customNutrientBrands,
                    onAdd = {
                        onAddCustomNutrientBrand(newBrandInput)
                        newBrandInput = ""
                    },
                    onRemove = onRemoveCustomNutrientBrand
                )

                Spacer(modifier = Modifier.height(12.dp))
                TaxonomyEditorSection(
                    title = "Custom Substrates",
                    inputValue = newSubstrateInput,
                    onInputChange = { newSubstrateInput = it },
                    placeholder = "e.g. DWC Bucket, Peat Mix",
                    items = prefs.customSubstrates,
                    onAdd = {
                        onAddCustomSubstrate(newSubstrateInput)
                        newSubstrateInput = ""
                    },
                    onRemove = onRemoveCustomSubstrate
                )
            }
        }

        // 5. Custom Target Ranges per Growth Phase
        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Text("Target Ranges per Phase", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    "Customize pH, EC, and VPD thresholds for subtle out-of-range alerts",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        GrowthPhase.SEEDLING,
                        GrowthPhase.VEGETATIVE,
                        GrowthPhase.PRE_FLOWER,
                        GrowthPhase.FLOWERING,
                        GrowthPhase.FLUSHING
                    ).forEach { ph ->
                        FilterChip(
                            selected = editingPhase == ph,
                            onClick = { editingPhase = ph },
                            label = { Text(ph.shortLabel) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phMinText,
                        onValueChange = { phMinText = it },
                        label = { Text("pH Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = phMaxText,
                        onValueChange = { phMaxText = it },
                        label = { Text("pH Max") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ecMinText,
                        onValueChange = { ecMinText = it },
                        label = { Text("EC Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ecMaxText,
                        onValueChange = { ecMaxText = it },
                        label = { Text("EC Max") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = vpdMinText,
                        onValueChange = { vpdMinText = it },
                        label = { Text("VPD Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = vpdMaxText,
                        onValueChange = { vpdMaxText = it },
                        label = { Text("VPD Max") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { onResetPhaseOverride(editingPhase) }) {
                        Text("Reset Default")
                    }
                    Button(
                        onClick = {
                            onSavePhaseOverride(
                                PhaseTargetOverrideEntity(
                                    phase = editingPhase,
                                    phMin = phMinText.toDoubleOrNull() ?: SubstrateType.COCO_COIR.phMin,
                                    phMax = phMaxText.toDoubleOrNull() ?: SubstrateType.COCO_COIR.phMax,
                                    ecMin = ecMinText.toDoubleOrNull() ?: editingPhase.ecMin,
                                    ecMax = ecMaxText.toDoubleOrNull() ?: editingPhase.ecMax,
                                    vpdMin = vpdMinText.toDoubleOrNull() ?: editingPhase.vpdMin,
                                    vpdMax = vpdMaxText.toDoubleOrNull() ?: editingPhase.vpdMax
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) {
                        Text("Save Targets")
                    }
                }
            }
        }

        // 6. Notifications & Quiet Hours
        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Text("Reminders & Quiet Hours", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Care Notifications", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Text("Watering and feeding alerts", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onNotificationsToggle(enable)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Quiet Hours", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Text(
                            "${QuietHoursEvaluator.formatMinutesOfDay(prefs.quietStartMinutes)} – ${QuietHoursEvaluator.formatMinutesOfDay(prefs.quietEndMinutes)}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Switch(checked = prefs.quietHoursEnabled, onCheckedChange = onQuietHoursToggle)
                }

                if (prefs.quietHoursEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Triple("22:00–07:00", 22 * 60, 7 * 60),
                            Triple("21:00–08:00", 21 * 60, 8 * 60),
                            Triple("23:00–06:00", 23 * 60, 6 * 60)
                        ).forEach { (label, s, e) ->
                            FilterChip(
                                selected = prefs.quietStartMinutes == s && prefs.quietEndMinutes == e,
                                onClick = { onQuietHoursWindowChange(s, e) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onTestNotification,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Send Test Reminder")
                }
            }
        }

        // 7. Offline Backup & Export
        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Text("Offline Backup & Export", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    "All logs stay locally on your device. Export JSON backups or CSV sheets anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExportJsonClick, modifier = Modifier.weight(1f)) {
                        Text("Export JSON")
                    }
                    OutlinedButton(onClick = onExportCsvClick, modifier = Modifier.weight(1f)) {
                        Text("Export CSV")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onImportJsonClick,
                    colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Restore from JSON Backup")
                }
            }
        }

        // 8. Factory Reset
        item {
            ObsidianCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = colors.alert.copy(alpha = 0.35f)
            ) {
                Text("Reset Application", style = MaterialTheme.typography.titleMedium, color = colors.alert)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Erase all plants, grow spaces, logs, photos, nutrient recipes, reminders, and custom settings back to factory defaults.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showFactoryResetDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.alert),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("factory_reset_button")
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Factory Reset", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showFactoryResetDialog) {
        AlertDialog(
            onDismissRequest = { showFactoryResetDialog = false },
            containerColor = colors.cardSurface,
            title = {
                Text("Factory Reset CanopyLog?", color = colors.textPrimary)
            },
            text = {
                Text(
                    "This permanently deletes all plants, grow spaces, feeding and climate logs, photos, saved recipes, reminders, and resets every setting to default. Export a JSON backup first if you want to keep a copy.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFactoryResetDialog = false
                        onFactoryReset()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.alert,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_factory_reset_button")
                ) {
                    Text("Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFactoryResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaxonomyEditorSection(
    title: String,
    inputValue: String,
    onInputChange: (String) -> Unit,
    placeholder: String,
    items: List<String>,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputValue,
                onValueChange = onInputChange,
                placeholder = { Text(placeholder, style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                enabled = inputValue.isNotBlank(),
                onClick = onAdd,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add to $title",
                    tint = if (inputValue.isNotBlank()) primary else colors.textMuted
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items.forEach { item ->
                InputChip(
                    selected = false,
                    onClick = { onRemove(item) },
                    label = { Text(item, style = MaterialTheme.typography.labelSmall) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Remove $item",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                )
            }
        }
    }
}
