package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FeedRecipeEntity
import com.example.data.model.FeedRecipeStepEntity
import com.example.data.model.GrowTentEntity
import com.example.data.model.PhDirection
import com.example.data.model.RecipeUnitMode
import com.example.data.model.ReservoirEntity
import com.example.data.model.SubstrateMediumType
import com.example.data.model.SubstrateProfileEntity
import com.example.data.model.VolumeUnit
import com.example.data.model.WaterSource
import com.example.domain.GrowScienceMath
import com.example.ui.theme.LocalCanopyColors
import java.util.Locale

private data class EditableFeedStep(
    val productName: String,
    val doseText: String,
    val mixNote: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FeedRecipeEditorSheet(
    initialRecipe: FeedRecipeEntity? = null,
    initialSteps: List<FeedRecipeStepEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        name: String,
        stageTag: String,
        unitMode: RecipeUnitMode,
        notes: String,
        steps: List<FeedRecipeStepEntity>
    ) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    var name by remember { mutableStateOf(initialRecipe?.name ?: "") }
    var stageTag by remember { mutableStateOf(initialRecipe?.stageTag ?: "Veg") }
    var unitMode by remember { mutableStateOf(initialRecipe?.unitMode ?: RecipeUnitMode.ML_PER_L) }
    var notes by remember { mutableStateOf(initialRecipe?.notes ?: "") }
    val steps = remember {
        mutableStateListOf<EditableFeedStep>().apply {
            if (initialSteps.isNotEmpty()) {
                initialSteps.forEach {
                    add(EditableFeedStep(it.productName, it.dosePerUnit.toString(), it.mixNote))
                }
            } else {
                add(EditableFeedStep("Part A", "2.0", "Mix thoroughly into water before adding Part B"))
                add(EditableFeedStep("Part B", "2.0", ""))
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (initialRecipe == null) "New Feed Recipe" else "Edit Feed Recipe",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Recipe Name") },
                placeholder = { Text("e.g. Mid-Flower A+B") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Stage Tag", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Seedling", "Veg", "Transition", "Mid-Flower", "Late Flower", "Flush").forEach { tag ->
                    FilterChip(
                        selected = stageTag == tag,
                        onClick = { stageTag = tag },
                        label = { Text(tag) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.16f),
                            selectedLabelColor = primary
                        )
                    )
                }
            }

            Text("Dosage Unit", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecipeUnitMode.entries.forEach { mode ->
                    FilterChip(
                        selected = unitMode == mode,
                        onClick = { unitMode = mode },
                        label = { Text(mode.label) }
                    )
                }
            }

            Text("Ordered Mixing Steps", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            steps.forEachIndexed { idx, step ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = step.productName,
                            onValueChange = { steps[idx] = step.copy(productName = it) },
                            label = { Text("Step ${idx + 1} Product") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = step.doseText,
                            onValueChange = { steps[idx] = step.copy(doseText = it) },
                            label = { Text(unitMode.label) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                        if (steps.size > 1) {
                            IconButton(onClick = { steps.removeAt(idx) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove step", tint = colors.textMuted)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = step.mixNote,
                        onValueChange = { steps[idx] = step.copy(mixNote = it) },
                        label = { Text("Mixing note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedButton(
                onClick = { steps.add(EditableFeedStep("", "1.0", "")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Mixing Step")
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("General Recipe Notes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val entitySteps = steps.mapIndexedNotNull { idx, s ->
                        val dose = s.doseText.toDoubleOrNull() ?: 0.0
                        if (s.productName.isBlank() || dose <= 0.0) null
                        else FeedRecipeStepEntity(
                            recipeId = initialRecipe?.id ?: 0L,
                            sortOrder = idx,
                            productName = s.productName.trim(),
                            dosePerUnit = dose,
                            mixNote = s.mixNote.trim()
                        )
                    }
                    onSave(initialRecipe?.id ?: 0L, name.ifBlank { "Feed Recipe" }, stageTag, unitMode, notes, entitySteps)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Feed Recipe", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReservoirEditorSheet(
    tents: List<GrowTentEntity>,
    feedRecipes: List<FeedRecipeEntity>,
    volumeUnit: VolumeUnit,
    onDismiss: () -> Unit,
    onSave: (
        tentId: Long?,
        label: String,
        capacityLiters: Double,
        waterSource: WaterSource,
        activeRecipeId: Long?,
        initialPh: Double?,
        initialEc: Double?,
        flushIntervalDays: Int,
        notes: String
    ) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    var label by remember { mutableStateOf("AutoPot 47L Tank") }
    var selectedTentId by remember { mutableStateOf(tents.firstOrNull()?.id) }
    var selectedRecipeId by remember { mutableStateOf(feedRecipes.firstOrNull()?.id) }
    var capacityText by remember { mutableStateOf(if (volumeUnit == VolumeUnit.LITERS) "47" else "12.4") }
    var waterSource by remember { mutableStateOf(WaterSource.RO) }
    var initialPhText by remember { mutableStateOf("5.8") }
    var initialEcText by remember { mutableStateOf("1.6") }
    var flushDaysText by remember { mutableStateOf("14") }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Add Active Reservoir", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Reservoir Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (tents.isNotEmpty()) {
                Text("Linked Grow Space", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedTentId == null, onClick = { selectedTentId = null }, label = { Text("Unassigned") })
                    tents.forEach { t ->
                        FilterChip(selected = selectedTentId == t.id, onClick = { selectedTentId = t.id }, label = { Text(t.name) })
                    }
                }
            }

            if (feedRecipes.isNotEmpty()) {
                Text("Active Feed Recipe", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedRecipeId == null, onClick = { selectedRecipeId = null }, label = { Text("Custom") })
                    feedRecipes.forEach { r ->
                        FilterChip(selected = selectedRecipeId == r.id, onClick = { selectedRecipeId = r.id }, label = { Text(r.name) })
                    }
                }
            }

            Text("Water Source", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WaterSource.entries.forEach { src ->
                    FilterChip(selected = waterSource == src, onClick = { waterSource = src }, label = { Text(src.label) })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = capacityText,
                    onValueChange = { capacityText = it },
                    label = { Text("Tank (${volumeUnit.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = flushDaysText,
                    onValueChange = { flushDaysText = it.filter(Char::isDigit) },
                    label = { Text("Flush every (d)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = initialPhText,
                    onValueChange = { initialPhText = it },
                    label = { Text("Starting pH") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = initialEcText,
                    onValueChange = { initialEcText = it },
                    label = { Text("Starting EC") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (airstone, wave maker, etc.)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val rawCap = capacityText.toDoubleOrNull() ?: 47.0
                    val capL = if (volumeUnit == VolumeUnit.LITERS) rawCap else GrowScienceMath.gallonsToLiters(rawCap)
                    onSave(
                        selectedTentId,
                        label,
                        capL,
                        waterSource,
                        selectedRecipeId,
                        initialPhText.toDoubleOrNull(),
                        initialEcText.toDoubleOrNull(),
                        flushDaysText.toIntOrNull() ?: 14,
                        notes
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Reservoir", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun ReservoirDriftDialog(
    reservoir: ReservoirEntity,
    onDismiss: () -> Unit,
    onConfirmPh: (Double) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    var phText by remember(reservoir) {
        val prev = reservoir.lastCheckedPh ?: reservoir.initialPh ?: 5.8
        mutableStateOf(String.format(Locale.US, "%.2f", prev))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("pH Drift Check · ${reservoir.label}") },
        text = {
            OutlinedTextField(
                value = phText,
                onValueChange = { phText = it },
                label = { Text("Current Tank pH") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    phText.toDoubleOrNull()?.let { onConfirmPh(it) }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary)
            ) { Text("Log Check-In") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogPhDoseSheet(
    volumeUnit: VolumeUnit,
    onDismiss: () -> Unit,
    onSave: (
        waterSource: WaterSource,
        direction: PhDirection,
        stockLabel: String,
        volumeLiters: Double,
        startPh: Double,
        endPh: Double,
        doseMl: Double
    ) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    var waterSource by remember { mutableStateOf(WaterSource.RO) }
    var direction by remember { mutableStateOf(PhDirection.DOWN) }
    var stockLabel by remember { mutableStateOf("10% Phosphoric Stock") }
    var volText by remember { mutableStateOf(if (volumeUnit == VolumeUnit.LITERS) "20" else "5") }
    var startPhText by remember { mutableStateOf("6.8") }
    var endPhText by remember { mutableStateOf("5.8") }
    var doseMlText by remember { mutableStateOf("2.5") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Log Reservoir pH Adjustment", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WaterSource.entries.forEach { src ->
                    FilterChip(selected = waterSource == src, onClick = { waterSource = src }, label = { Text(src.label) })
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PhDirection.entries.forEach { dir ->
                    FilterChip(selected = direction == dir, onClick = { direction = dir }, label = { Text(dir.label) })
                }
            }

            OutlinedTextField(
                value = stockLabel,
                onValueChange = { stockLabel = it },
                label = { Text("Stock Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = volText,
                    onValueChange = { volText = it },
                    label = { Text("Batch (${volumeUnit.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = doseMlText,
                    onValueChange = { doseMlText = it },
                    label = { Text("Dose (mL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = startPhText,
                    onValueChange = { startPhText = it },
                    label = { Text("Start pH") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endPhText,
                    onValueChange = { endPhText = it },
                    label = { Text("End pH") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    val rawV = volText.toDoubleOrNull() ?: 0.0
                    val volL = if (volumeUnit == VolumeUnit.LITERS) rawV else GrowScienceMath.gallonsToLiters(rawV)
                    val sPh = startPhText.toDoubleOrNull() ?: 0.0
                    val ePh = endPhText.toDoubleOrNull() ?: 0.0
                    val dose = doseMlText.toDoubleOrNull() ?: 0.0
                    if (volL > 0.0 && dose > 0.0 && sPh > 0.0 && ePh > 0.0) {
                        onSave(waterSource, direction, stockLabel, volL, sPh, ePh, dose)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save pH Dosing Log", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubstrateProfileEditorSheet(
    prefillMedium: SubstrateMediumType = SubstrateMediumType.COCO_PERLITE,
    prefillComponentsJson: String = "[]",
    prefillAmendmentsJson: String = "[]",
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        mediumType: SubstrateMediumType,
        componentsJson: String,
        amendmentsJson: String,
        targetPhMin: Double,
        targetPhMax: Double,
        ecGuidance: String,
        notes: String
    ) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    var name by remember { mutableStateOf("${prefillMedium.label} Profile") }
    var medium by remember { mutableStateOf(prefillMedium) }
    var phMinText by remember(medium) { mutableStateOf(medium.defaultPhMin.toString()) }
    var phMaxText by remember(medium) { mutableStateOf(medium.defaultPhMax.toString()) }
    var ecGuidance by remember(medium) { mutableStateOf(medium.defaultEcGuidance) }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Save Substrate Profile", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Profile Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SubstrateMediumType.entries.forEach { m ->
                    FilterChip(
                        selected = medium == m,
                        onClick = { medium = m },
                        label = { Text(m.label) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = phMinText,
                    onValueChange = { phMinText = it },
                    label = { Text("Target pH Min") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = phMaxText,
                    onValueChange = { phMaxText = it },
                    label = { Text("Target pH Max") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = ecGuidance,
                onValueChange = { ecGuidance = it },
                label = { Text("EC / Runoff Guidance") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Buffering / Amendment Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val minPh = phMinText.toDoubleOrNull() ?: medium.defaultPhMin
                    val maxPh = phMaxText.toDoubleOrNull() ?: medium.defaultPhMax
                    onSave(name, medium, prefillComponentsJson, prefillAmendmentsJson, minPh, maxPh, ecGuidance, notes)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Substrate Profile", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConditioningBatchSheet(
    profiles: List<SubstrateProfileEntity>,
    onDismiss: () -> Unit,
    onSave: (profileId: Long?, label: String, restDays: Int, amendmentNotes: String, notes: String) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    var label by remember { mutableStateOf("Re-amended Soil Tote #1") }
    var selectedProfileId by remember { mutableStateOf(profiles.firstOrNull()?.id) }
    var restDaysText by remember { mutableStateOf("14") }
    var amendmentNotes by remember { mutableStateOf("Double-buffered Cal-Mag / Top-dressed castings & kelp") }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Track Conditioning / Reuse Batch", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Batch Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (profiles.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedProfileId == null, onClick = { selectedProfileId = null }, label = { Text("Standalone") })
                    profiles.forEach { p ->
                        FilterChip(selected = selectedProfileId == p.id, onClick = { selectedProfileId = p.id }, label = { Text(p.name) })
                    }
                }
            }

            OutlinedTextField(
                value = restDaysText,
                onValueChange = { restDaysText = it.filter(Char::isDigit) },
                label = { Text("Target Rest / Cook Days") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amendmentNotes,
                onValueChange = { amendmentNotes = it },
                label = { Text("Amendments / Cal-Mag Buffer Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Moisture / Extra Notes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSave(selectedProfileId, label, restDaysText.toIntOrNull() ?: 14, amendmentNotes, notes)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Start Tracking Batch", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
