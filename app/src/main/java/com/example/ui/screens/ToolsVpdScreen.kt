package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CuringBatchEntity
import com.example.data.model.FeedRecipeEntity
import com.example.data.model.FeedRecipeStepEntity
import com.example.data.model.NutrientRecipeEntity
import com.example.data.model.ReservoirEntity
import com.example.data.model.SubstrateConditioningBatchEntity
import com.example.data.model.SubstrateMediumType
import com.example.data.model.VolumeUnit
import com.example.domain.GrowScienceMath
import com.example.ui.components.CostRoiTrackerCard
import com.example.ui.components.CuringBurpTrackerCard
import com.example.ui.components.LeafDoctorLaunchCard
import com.example.ui.components.LifecycleTelemetryChart
import com.example.ui.components.MinimalMetricPill
import com.example.ui.components.ObsidianCard
import com.example.ui.components.PhStockCalculatorCard
import com.example.ui.components.ReservoirBatchMixerCard
import com.example.ui.components.SubstratesLabCard
import com.example.ui.components.VpdHeatmapAndDliCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import com.example.ui.viewmodel.CanopyUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsVpdScreen(
    uiState: CanopyUiState,
    // Legacy Quick-Mix Nutrient Recipes (for existing saved recipes)
    onCreateRecipe: () -> Unit,
    onEditRecipe: (NutrientRecipeEntity) -> Unit,
    onDeleteRecipe: (Long) -> Unit,
    onLogFeedFromTools: () -> Unit,
    // VPD Heatmap & DLI
    onLeafTempOffsetChange: (Double) -> Unit,
    onLogEnvironmentFromVpd: (tempC: Double, rhPct: Double, ppfd: Int, schedule: String) -> Unit,
    // AI Vision Doctor
    onOpenLeafDoctor: () -> Unit,
    // Curing Burp Tracker
    onAddCuringBatch: () -> Unit,
    onBurpCuringBatch: (CuringBatchEntity) -> Unit,
    onMarkJarClosed: (CuringBatchEntity) -> Unit,
    onToggleCuringComplete: (CuringBatchEntity) -> Unit,
    onDeleteCuringBatch: (Long) -> Unit,
    // Reservoir & AutoPot Batch Mixer + Normalized Feed Recipes
    onCreateFeedRecipe: () -> Unit,
    onEditFeedRecipe: (FeedRecipeEntity, List<FeedRecipeStepEntity>) -> Unit,
    onDeleteFeedRecipe: (Long) -> Unit,
    onAddReservoir: () -> Unit,
    onCheckReservoirPh: (ReservoirEntity) -> Unit,
    onMarkReservoirFlushed: (ReservoirEntity) -> Unit,
    onLogReservoirToSpace: (ReservoirEntity) -> Unit,
    onDeleteReservoir: (Long) -> Unit,
    // pH Stock Dilution & Dosing
    onOpenLogPhDose: () -> Unit,
    onDeletePhLog: (Long) -> Unit,
    // Substrates Lab
    onSaveMixAsSubstrateProfile: (SubstrateMediumType, String, String) -> Unit,
    onCreateSubstrateProfile: () -> Unit,
    onDeleteSubstrateProfile: (Long) -> Unit,
    onAddConditioningBatch: () -> Unit,
    onToggleConditioningDone: (SubstrateConditioningBatchEntity) -> Unit,
    onDeleteConditioningBatch: (Long) -> Unit,
    // Grow Cost & Yield ROI
    onAddExpense: () -> Unit,
    onDeleteExpense: (Long) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val prefs = uiState.preferences

    // Plant Telemetry Explorer State
    val activePlants = remember(uiState.plants) { uiState.plants.filter { !it.isArchived } }
    var selectedChartPlantId by remember(activePlants) { mutableStateOf(activePlants.firstOrNull()?.id) }
    val chartPlant = activePlants.firstOrNull { it.id == selectedChartPlantId } ?: activePlants.firstOrNull()

    // Legacy Quick-Mix state (shown only if user already has legacy NutrientRecipeEntity items)
    var selectedLegacyRecipeId by remember(uiState.recipes) { mutableStateOf(uiState.recipes.firstOrNull()?.id) }
    var legacyVolText by remember(prefs.volumeUnit) {
        mutableStateOf(if (prefs.volumeUnit == VolumeUnit.LITERS) "10.0" else "3.0")
    }
    val selectedLegacyRecipe = uiState.recipes.firstOrNull { it.id == selectedLegacyRecipeId } ?: uiState.recipes.firstOrNull()
    val enteredLegacyLiters = (legacyVolText.toDoubleOrNull() ?: 0.0).let {
        if (prefs.volumeUnit == VolumeUnit.LITERS) it else GrowScienceMath.gallonsToLiters(it)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tools_screen_list"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Daily Grower Suite",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "AI Vision, VPD heatmap, curing burps, AutoPot mixer, pH lab, substrates & ROI",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        // 1. AI Vision Doctor (Leaf Photo + Trichome Harvest Window)
        item(key = "tools_vision_doctor") {
            LeafDoctorLaunchCard(onOpenLeafDoctor = onOpenLeafDoctor)
        }

        // 2. Interactive VPD Heatmap & DLI Photoperiod Helper
        item(key = "tools_vpd_heatmap") {
            VpdHeatmapAndDliCard(
                tents = uiState.tents,
                environmentLogs = uiState.environmentLogs,
                phaseOverrides = uiState.phaseOverrides,
                tempUnit = prefs.tempUnit,
                leafTempOffsetCelsius = prefs.leafTempOffsetCelsius,
                onLeafOffsetChange = onLeafTempOffsetChange,
                onLogEnvironment = onLogEnvironmentFromVpd
            )
        }

        // 3. Drying & Curing Burp Tracker (with 15m Open-Jar Lid Close Alerts)
        item(key = "tools_curing_burp") {
            CuringBurpTrackerCard(
                batches = uiState.curingBatches,
                onAddBatch = onAddCuringBatch,
                onBurpBatch = onBurpCuringBatch,
                onMarkJarClosed = onMarkJarClosed,
                onToggleComplete = onToggleCuringComplete,
                onDeleteBatch = onDeleteCuringBatch
            )
        }

        // 4. Reservoir & AutoPot Batch Mixer + Saved Feed Recipes
        item(key = "tools_reservoir_mixer") {
            ReservoirBatchMixerCard(
                feedRecipes = uiState.feedRecipes,
                stepsByRecipeId = uiState.stepsByRecipeId,
                reservoirs = uiState.reservoirs,
                tents = uiState.tents,
                volumeUnit = prefs.volumeUnit,
                onCreateFeedRecipe = onCreateFeedRecipe,
                onEditFeedRecipe = onEditFeedRecipe,
                onDeleteFeedRecipe = onDeleteFeedRecipe,
                onAddReservoir = onAddReservoir,
                onCheckReservoirPh = onCheckReservoirPh,
                onMarkReservoirFlushed = onMarkReservoirFlushed,
                onLogReservoirToSpace = onLogReservoirToSpace,
                onDeleteReservoir = onDeleteReservoir
            )
        }

        // 5. pH Stock Dilution & Dosing Lab
        item(key = "tools_ph_lab") {
            PhStockCalculatorCard(
                phDosingLogs = uiState.phDosingLogs,
                phDosingAverages = uiState.phDosingAverages,
                volumeUnit = prefs.volumeUnit,
                onOpenLogPhDose = onOpenLogPhDose,
                onDeletePhLog = onDeletePhLog
            )
        }

        // 6. Substrates Lab (Mix & Volume Calc, Profiles, Conditioning/Reuse)
        item(key = "tools_substrates_lab") {
            SubstratesLabCard(
                profiles = uiState.substrateProfiles,
                conditioningBatches = uiState.conditioningBatches,
                volumeUnit = prefs.volumeUnit,
                onSaveMixAsProfile = onSaveMixAsSubstrateProfile,
                onCreateProfile = onCreateSubstrateProfile,
                onDeleteProfile = onDeleteSubstrateProfile,
                onAddConditioningBatch = onAddConditioningBatch,
                onToggleConditioningDone = onToggleConditioningDone,
                onDeleteConditioningBatch = onDeleteConditioningBatch
            )
        }

        // 7. Grow Cost & Yield ROI Tracker (Amortized Equipment + Space Filter)
        item(key = "tools_cost_roi") {
            CostRoiTrackerCard(
                expenses = uiState.expenses,
                harvestRecords = uiState.harvestRecords,
                tents = uiState.tents,
                plants = uiState.plants,
                weightUnit = prefs.weightUnit,
                onAddExpense = onAddExpense,
                onDeleteExpense = onDeleteExpense
            )
        }

        // Preserved Quick-Log Nutrient Recipes (so existing saved recipes stay editable)
        if (uiState.recipes.isNotEmpty()) {
            item(key = "tools_legacy_recipes") {
                val scaledAdditives = remember(selectedLegacyRecipe, enteredLegacyLiters) {
                    val list = selectedLegacyRecipe?.let { GrowScienceMath.parseRecipeAdditives(it.additivesJson) }.orEmpty()
                    GrowScienceMath.scaleAdditivesForVolume(list, enteredLegacyLiters)
                }
                val scaledPhDoseMl = (selectedLegacyRecipe?.phAdjustMlPerLiter ?: 0.0) * enteredLegacyLiters

                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Quick-Log Feed Presets", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Used directly in Quick Log Feed mode", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        OutlinedButton(
                            onClick = onCreateRecipe,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("new_recipe_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Preset", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        uiState.recipes.forEach { recipe ->
                            FilterChip(
                                selected = selectedLegacyRecipe?.id == recipe.id,
                                onClick = { selectedLegacyRecipeId = recipe.id },
                                label = { Text(recipe.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primary.copy(alpha = 0.16f),
                                    selectedLabelColor = primary
                                )
                            )
                        }
                    }
                    if (selectedLegacyRecipe != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = legacyVolText,
                                onValueChange = { legacyVolText = it },
                                label = { Text("Tank (${prefs.volumeUnit.symbol})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onEditRecipe(selectedLegacyRecipe) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit preset", tint = primary)
                            }
                            IconButton(onClick = { onDeleteRecipe(selectedLegacyRecipe.id) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete preset", tint = colors.textMuted)
                            }
                        }
                        if (scaledAdditives.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.subtleSurface)
                                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                scaledAdditives.forEach { item ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(item.name, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                        Text(
                                            String.format(Locale.US, "%.1f ml", item.totalMl),
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                                if (scaledPhDoseMl > 0.0) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(selectedLegacyRecipe.phAdjustDirection, style = MaterialTheme.typography.bodySmall, color = colors.warning)
                                        Text(
                                            String.format(Locale.US, "%.1f ml", scaledPhDoseMl),
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.warning
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onLogFeedFromTools,
                            colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open Quick Log Feed")
                        }
                    }
                }
            }
        }

        // 8. Plant Telemetry Explorer
        if (chartPlant != null) {
            item(key = "tools_telemetry_explorer") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Telemetry Explorer", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activePlants.forEach { p ->
                            FilterChip(
                                selected = p.id == chartPlant.id,
                                onClick = { selectedChartPlantId = p.id },
                                label = { Text("${p.name} · ${p.strainName}") }
                            )
                        }
                    }
                    LifecycleTelemetryChart(
                        plant = chartPlant,
                        environmentLogs = uiState.environmentLogs.filter {
                            it.plantId == chartPlant.id ||
                                (chartPlant.tentId != null && it.plantId == null && it.tentId == chartPlant.tentId)
                        },
                        feedingLogs = uiState.feedingLogs.filter { it.plantId == chartPlant.id },
                        phaseOverride = uiState.phaseOverrides[chartPlant.currentPhase]
                    )
                }
            }
        }
    }
}
