package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.ai.AiLookupState
import com.example.ai.DiagnosticLookupResult
import com.example.ai.StrainLookupResult
import com.example.data.local.UserPreferences
import com.example.data.model.GrowTentEntity
import com.example.data.model.GrowthPhase
import com.example.data.model.HealthIssueType
import com.example.data.model.NutrientRecipeEntity
import com.example.data.model.PhotoperiodType
import com.example.data.model.PlantEntity
import com.example.data.model.PlantGenetics
import com.example.data.model.PlantOrigin
import com.example.data.model.RecipeAdditive
import com.example.data.model.ReminderType
import com.example.data.model.SubstrateProfileEntity
import com.example.data.model.SubstrateType
import com.example.data.model.TrainingAndCareType
import com.example.data.model.VolumeUnit
import com.example.domain.GrowScienceMath
import com.example.ui.theme.LocalCanopyColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddPlantSheet(
    tents: List<GrowTentEntity>,
    substrateProfiles: List<SubstrateProfileEntity> = emptyList(),
    preferences: UserPreferences,
    strainLookupState: AiLookupState<StrainLookupResult>,
    onLookupStrain: (String) -> Unit,
    onClearLookup: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        tentId: Long?,
        name: String,
        strainName: String,
        breeder: String,
        genetics: PlantGenetics,
        photoperiodType: PhotoperiodType,
        origin: PlantOrigin,
        substrate: SubstrateType,
        customSubstrateLabel: String,
        expectedFloweringWeeks: Int?,
        initialPhase: GrowthPhase,
        daysAgoStarted: Int,
        notes: String,
        substrateProfileId: Long?
    ) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    var selectedTentId by remember { mutableStateOf(tents.firstOrNull()?.id) }
    var name by remember { mutableStateOf("") }
    var strain by remember { mutableStateOf("") }
    var breeder by remember { mutableStateOf("") }
    var genetics by remember { mutableStateOf(PlantGenetics.HYBRID) }
    var photoperiod by remember { mutableStateOf(PhotoperiodType.PHOTOPERIOD) }
    var origin by remember { mutableStateOf(PlantOrigin.SEED) }
    var substrate by remember { mutableStateOf(tents.firstOrNull()?.defaultSubstrate ?: SubstrateType.COCO_COIR) }
    var selectedProfileId by remember { mutableStateOf(tents.firstOrNull()?.substrateProfileId) }
    var customSubstrate by remember { mutableStateOf("") }
    var floweringWeeks by remember { mutableStateOf("") }
    var phase by remember { mutableStateOf(GrowthPhase.SEEDLING) }
    var daysAgo by remember { mutableStateOf("1") }
    var notes by remember { mutableStateOf("") }

    // Autofill form when Strain Lookup returns cultivar specifications
    LaunchedEffect(strainLookupState) {
        if (strainLookupState is AiLookupState.Success) {
            val data = strainLookupState.data
            if (data.breederSuggestion.isNotBlank()) breeder = data.breederSuggestion
            genetics = data.genetics
            photoperiod = data.photoperiodType
            data.floweringWeeks?.let { floweringWeeks = it.toString() }
            if (data.summaryNotes.isNotBlank()) notes = data.summaryNotes
        }
    }

    DisposableEffect(Unit) {
        onDispose { onClearLookup() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("New Plant", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)

            if (tents.isNotEmpty()) {
                Text("Grow Space", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tents.forEach { tent ->
                        FilterChip(
                            selected = selectedTentId == tent.id,
                            onClick = { selectedTentId = tent.id },
                            label = { Text(tent.name) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = strain,
                onValueChange = { strain = it },
                label = { Text("Strain Name *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        if (strain.isNotBlank() && strainLookupState !is AiLookupState.Loading) {
                            onLookupStrain(strain)
                        }
                    }
                ),
                modifier = Modifier.fillMaxWidth().testTag("plant_strain_input")
            )

            // Clean, reliable Strain & Grow Lookup button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    enabled = strain.isNotBlank() && strainLookupState !is AiLookupState.Loading,
                    onClick = { onLookupStrain(strain) },
                    modifier = Modifier.testTag("strain_lookup_button")
                ) {
                    if (strainLookupState is AiLookupState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Looking up strain...")
                    } else {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Strain & Grow Lookup")
                    }
                }
                if (strainLookupState is AiLookupState.Success) {
                    StatusPill(text = "Autofilled", color = primary)
                }
            }

            when (strainLookupState) {
                is AiLookupState.Error -> {
                    Text(
                        text = strainLookupState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.alert
                    )
                }
                is AiLookupState.Success -> {
                    val data = strainLookupState.data
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.subtleSurface)
                            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = buildList {
                                add(data.genetics.label)
                                add(data.photoperiodType.label)
                                data.floweringWeeks?.let { add("${it}w flower") }
                                if (data.breederSuggestion.isNotBlank()) add(data.breederSuggestion)
                            }.joinToString(" · "),
                            style = MaterialTheme.typography.labelLarge,
                            color = primary
                        )
                        if (data.summaryNotes.isNotBlank()) {
                            Text(
                                text = data.summaryNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        if (data.sources.isNotEmpty()) {
                            Text(
                                text = "Sources: ${data.sources.joinToString(" · ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }
                }
                else -> Unit
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tag (e.g. NL-02)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("plant_name_input")
                )
                OutlinedTextField(
                    value = daysAgo,
                    onValueChange = { daysAgo = it.filter(Char::isDigit) },
                    label = { Text("Age (days)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.65f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = breeder,
                    onValueChange = { breeder = it },
                    label = { Text("Breeder") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = floweringWeeks,
                    onValueChange = { floweringWeeks = it.filter(Char::isDigit) },
                    label = { Text("Flower (wks)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.7f)
                )
            }

            Text("Genetics & Type", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PlantGenetics.entries.forEach { g ->
                    FilterChip(selected = genetics == g, onClick = { genetics = g }, label = { Text(g.label) })
                }
                PhotoperiodType.entries.forEach { p ->
                    FilterChip(selected = photoperiod == p, onClick = { photoperiod = p }, label = { Text(p.label) })
                }
                PlantOrigin.entries.forEach { o ->
                    FilterChip(selected = origin == o, onClick = { origin = o }, label = { Text(o.label) })
                }
            }

            Text("Substrate", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SubstrateType.entries.forEach { s ->
                    FilterChip(
                        selected = substrate == s && customSubstrate.isBlank(),
                        onClick = { substrate = s; customSubstrate = "" },
                        label = { Text(s.label) }
                    )
                }
                preferences.customSubstrates.forEach { cs ->
                    FilterChip(
                        selected = customSubstrate == cs,
                        onClick = { customSubstrate = cs },
                        label = { Text(cs) }
                    )
                }
            }

            if (substrateProfiles.isNotEmpty()) {
                Text("Saved Substrate Profile (optional)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedProfileId == null,
                        onClick = { selectedProfileId = null },
                        label = { Text("Default") }
                    )
                    substrateProfiles.forEach { profile ->
                        FilterChip(
                            selected = selectedProfileId == profile.id,
                            onClick = { selectedProfileId = profile.id },
                            label = { Text("${profile.name} (pH ${profile.targetPhMin}–${profile.targetPhMax})") }
                        )
                    }
                }
            }

            Text("Starting Phase", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GrowthPhase.entries.take(6).forEach { gp ->
                    FilterChip(selected = phase == gp, onClick = { phase = gp }, label = { Text(gp.shortLabel) })
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Grow Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    enabled = strain.isNotBlank(),
                    onClick = {
                        val tag = name.ifBlank { strain.take(4).uppercase(Locale.US) }
                        onSave(
                            selectedTentId,
                            tag,
                            strain,
                            breeder,
                            genetics,
                            photoperiod,
                            origin,
                            substrate,
                            customSubstrate,
                            floweringWeeks.toIntOrNull(),
                            phase,
                            daysAgo.toIntOrNull() ?: 1,
                            notes,
                            selectedProfileId
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                    modifier = Modifier.testTag("save_plant_button")
                ) {
                    Text("Save Plant")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTentSheet(
    initialTent: GrowTentEntity? = null,
    substrateProfiles: List<SubstrateProfileEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (id: Long, name: String, dimensions: String, wattage: Int, substrate: SubstrateType, schedule: String, substrateProfileId: Long?) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    var name by remember { mutableStateOf(initialTent?.name ?: "") }
    var dimensions by remember { mutableStateOf(initialTent?.dimensionsLabel ?: "120×120×200 cm") }
    var wattage by remember { mutableStateOf((initialTent?.lightWattage ?: 480).toString()) }
    var substrate by remember { mutableStateOf(initialTent?.defaultSubstrate ?: SubstrateType.COCO_COIR) }
    var selectedProfileId by remember { mutableStateOf(initialTent?.substrateProfileId) }
    var schedule by remember { mutableStateOf(initialTent?.lightSchedule ?: "18/6") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (initialTent == null) "New Grow Space" else "Edit Grow Space",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tent or Room Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tent_name_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dimensions,
                    onValueChange = { dimensions = it },
                    label = { Text("Dimensions") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = wattage,
                    onValueChange = { wattage = it.filter(Char::isDigit) },
                    label = { Text("Light (W)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.8f)
                )
            }
            Text("Default Substrate", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SubstrateType.entries.forEach { s ->
                    FilterChip(selected = substrate == s, onClick = { substrate = s }, label = { Text(s.label) })
                }
            }
            Text("Light Schedule", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("18/6", "20/4", "12/12", "24/0").forEach { sched ->
                    FilterChip(selected = schedule == sched, onClick = { schedule = sched }, label = { Text(sched) })
                }
            }
            if (substrateProfiles.isNotEmpty()) {
                Text("Linked Substrate Profile (optional)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedProfileId == null,
                        onClick = { selectedProfileId = null },
                        label = { Text("None") }
                    )
                    substrateProfiles.forEach { profile ->
                        FilterChip(
                            selected = selectedProfileId == profile.id,
                            onClick = { selectedProfileId = profile.id },
                            label = { Text(profile.name) }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSave(
                            initialTent?.id ?: 0L,
                            name,
                            dimensions,
                            wattage.toIntOrNull() ?: 480,
                            substrate,
                            schedule,
                            selectedProfileId
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                ) {
                    Text("Save Space")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogCareHealthSheet(
    plant: PlantEntity,
    preferences: UserPreferences,
    diagnosticLookupState: AiLookupState<DiagnosticLookupResult>,
    onLookupDiagnostic: (symptoms: String, substrate: String, phase: String) -> Unit,
    onClearDiagnosticLookup: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        isHealthIssue: Boolean,
        trainingType: TrainingAndCareType?,
        customActionLabel: String,
        healthIssueType: HealthIssueType,
        severity: String,
        treatmentNotes: String
    ) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    var isHealth by remember { mutableStateOf(false) }
    var trainingType by remember { mutableStateOf<TrainingAndCareType?>(TrainingAndCareType.LST) }
    var customTag by remember { mutableStateOf("") }
    var healthType by remember { mutableStateOf(HealthIssueType.NUTRIENT_DEFICIENCY) }
    var severity by remember { mutableStateOf("Medium") }
    var notes by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose { onClearDiagnosticLookup() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Training & Diagnostics", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
            Text("${plant.name} · ${plant.strainName}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !isHealth, onClick = { isHealth = false }, label = { Text("Training & Care") })
                FilterChip(selected = isHealth, onClick = { isHealth = true }, label = { Text("Health Diagnostic") })
            }

            if (!isHealth) {
                Text("Action / Tag", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TrainingAndCareType.entries.forEach { t ->
                        FilterChip(
                            selected = trainingType == t && customTag.isBlank(),
                            onClick = { trainingType = t; customTag = "" },
                            label = { Text(t.label) }
                        )
                    }
                    preferences.customTrainingTags.forEach { tag ->
                        FilterChip(
                            selected = customTag == tag,
                            onClick = { customTag = tag; trainingType = null },
                            label = { Text(tag) }
                        )
                    }
                }
            } else {
                Text("Diagnosis", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HealthIssueType.entries.filter { it != HealthIssueType.NONE }.forEach { h ->
                        FilterChip(selected = healthType == h, onClick = { healthType = h }, label = { Text(h.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Low", "Medium", "High").forEach { sev ->
                        FilterChip(selected = severity == sev, onClick = { severity = sev }, label = { Text(sev) })
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(if (isHealth) "Symptoms & Corrective Plan" else "Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Optional Google Search Grounding button inside Diagnostics
            if (isHealth) {
                OutlinedButton(
                    enabled = (notes.isNotBlank() || healthType != HealthIssueType.NONE) && diagnosticLookupState !is AiLookupState.Loading,
                    onClick = {
                        val query = notes.ifBlank { healthType.label }
                        onLookupDiagnostic(query, plant.substrate.label, plant.currentPhase.label)
                    },
                    modifier = Modifier.testTag("diagnostic_lookup_button")
                ) {
                    if (diagnosticLookupState is AiLookupState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Searching guidance...")
                    } else {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Grow Diagnostics Lookup")
                    }
                }

                when (diagnosticLookupState) {
                    is AiLookupState.Error -> {
                        Text(diagnosticLookupState.message, style = MaterialTheme.typography.bodySmall, color = colors.alert)
                    }
                    is AiLookupState.Success -> {
                        val data = diagnosticLookupState.data
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.subtleSurface)
                                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Likely Cause: ${data.likelyCause}", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                            Text("Action: ${data.recommendedAction}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            if (data.sources.isNotEmpty()) {
                                Text("Sources: ${data.sources.joinToString(" · ")}", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                            TextButton(
                                onClick = {
                                    notes = "${data.likelyCause} — ${data.recommendedAction}"
                                }
                            ) {
                                Text("Use in Notes")
                            }
                        }
                    }
                    else -> Unit
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(
                            isHealth,
                            if (isHealth) null else trainingType,
                            if (isHealth) "" else customTag,
                            if (isHealth) healthType else HealthIssueType.NONE,
                            if (isHealth) severity else "Routine",
                            notes
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isHealth) colors.alert else primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("save_care_button")
                ) {
                    Text("Save Entry")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecipeEditorSheet(
    initialRecipe: NutrientRecipeEntity? = null,
    volumeUnit: VolumeUnit,
    customBrands: List<String>,
    onDismiss: () -> Unit,
    onSave: (NutrientRecipeEntity) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val doseLabel = if (volumeUnit == VolumeUnit.LITERS) "ml/L" else "ml/gal"

    var name by remember { mutableStateOf(initialRecipe?.name ?: "") }
    var brand by remember { mutableStateOf(initialRecipe?.nutrientBrand ?: customBrands.firstOrNull().orEmpty()) }
    var phDirection by remember { mutableStateOf(initialRecipe?.phAdjustDirection ?: "pH Down") }
    var phDoseText by remember {
        mutableStateOf(
            initialRecipe?.phAdjustMlPerLiter?.let { mlPerL ->
                val v = if (volumeUnit == VolumeUnit.LITERS) mlPerL else GrowScienceMath.mlPerLiterToMlPerGal(mlPerL)
                String.format(Locale.US, "%.2f", v)
            } ?: "0.2"
        )
    }
    var targetPh by remember { mutableStateOf(initialRecipe?.targetPh?.toString() ?: "6.0") }
    var targetEc by remember { mutableStateOf(initialRecipe?.targetEc?.toString() ?: "1.6") }
    var notes by remember { mutableStateOf(initialRecipe?.notes ?: "") }

    val additiveRows = remember {
        mutableStateListOf<Pair<String, String>>().apply {
            val existing = initialRecipe?.let { GrowScienceMath.parseRecipeAdditives(it.additivesJson) }.orEmpty()
            if (existing.isEmpty()) {
                add("Base A" to "2.0")
                add("Base B" to "2.0")
            } else {
                existing.forEach { a ->
                    val displayDose = if (volumeUnit == VolumeUnit.LITERS) a.mlPerLiter else GrowScienceMath.mlPerLiterToMlPerGal(a.mlPerLiter)
                    add(a.name to String.format(Locale.US, "%.2f", displayDose))
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (initialRecipe == null) "New Nutrient Recipe" else "Edit Nutrient Recipe",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Recipe Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("recipe_name_input")
            )

            OutlinedTextField(
                value = brand,
                onValueChange = { brand = it },
                label = { Text("Nutrient Brand / Lineup") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (customBrands.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    customBrands.take(5).forEach { b ->
                        FilterChip(selected = brand == b, onClick = { brand = b }, label = { Text(b) })
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Additives ($doseLabel)", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                TextButton(onClick = { additiveRows.add("" to "1.0") }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Row")
                }
            }

            additiveRows.forEachIndexed { idx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = pair.first,
                        onValueChange = { additiveRows[idx] = it to pair.second },
                        label = { Text("Additive") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = pair.second,
                        onValueChange = { additiveRows[idx] = pair.first to it },
                        label = { Text(doseLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                    if (additiveRows.size > 1) {
                        IconButton(onClick = { additiveRows.removeAt(idx) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Remove additive", tint = colors.textMuted)
                        }
                    }
                }
            }

            Text("Typical pH Adjustment Dose", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = phDirection == "pH Down", onClick = { phDirection = "pH Down" }, label = { Text("pH Down") })
                FilterChip(selected = phDirection == "pH Up", onClick = { phDirection = "pH Up" }, label = { Text("pH Up") })
                OutlinedTextField(
                    value = phDoseText,
                    onValueChange = { phDoseText = it },
                    label = { Text(doseLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = targetPh,
                    onValueChange = { targetPh = it },
                    label = { Text("Target pH") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetEc,
                    onValueChange = { targetEc = it },
                    label = { Text("Target EC") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Mixing Notes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val normalizedAdditives = additiveRows.mapNotNull { (aName, doseStr) ->
                            val rawDose = doseStr.toDoubleOrNull() ?: return@mapNotNull null
                            if (aName.isBlank()) return@mapNotNull null
                            val mlPerL = if (volumeUnit == VolumeUnit.LITERS) rawDose else GrowScienceMath.mlPerGalToMlPerLiter(rawDose)
                            RecipeAdditive(aName.trim(), mlPerL)
                        }
                        val rawPhDose = phDoseText.toDoubleOrNull() ?: 0.0
                        val phMlPerL = if (volumeUnit == VolumeUnit.LITERS) rawPhDose else GrowScienceMath.mlPerGalToMlPerLiter(rawPhDose)

                        onSave(
                            NutrientRecipeEntity(
                                id = initialRecipe?.id ?: 0L,
                                name = name.trim(),
                                nutrientBrand = brand.trim(),
                                additivesJson = GrowScienceMath.serializeRecipeAdditives(normalizedAdditives),
                                phAdjustDirection = phDirection,
                                phAdjustMlPerLiter = phMlPerL.coerceAtLeast(0.0),
                                targetPh = targetPh.toDoubleOrNull(),
                                targetEc = targetEc.toDoubleOrNull(),
                                notes = notes.trim()
                            )
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                    modifier = Modifier.testTag("save_recipe_button")
                ) {
                    Text("Save Recipe", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddReminderSheet(
    plants: List<PlantEntity>,
    initialPlantId: Long? = null,
    onDismiss: () -> Unit,
    onSave: (
        plantId: Long,
        type: ReminderType,
        title: String,
        notes: String,
        dueInHours: Int,
        repeatDays: Int
    ) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    var selectedPlantId by remember { mutableStateOf(initialPlantId ?: plants.firstOrNull()?.id ?: 0L) }
    var type by remember { mutableStateOf(ReminderType.WATERING) }
    var title by remember { mutableStateOf("Plain pH Watering") }
    var notes by remember { mutableStateOf("") }
    var dueInHours by remember { mutableStateOf("24") }
    var repeatDays by remember { mutableStateOf("2") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Schedule Reminder", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)

            if (plants.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    plants.filter { !it.isArchived }.forEach { p ->
                        FilterChip(
                            selected = selectedPlantId == p.id,
                            onClick = { selectedPlantId = p.id },
                            label = { Text("${p.name} · ${p.strainName}") }
                        )
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ReminderType.entries.forEach { r ->
                    FilterChip(
                        selected = type == r,
                        onClick = {
                            type = r
                            title = when (r) {
                                ReminderType.WATERING -> "Plain pH Watering"
                                ReminderType.FEEDING -> "Nutrient Feeding"
                                ReminderType.PHASE_CHECK -> "Phase Transition Check"
                                ReminderType.TRAINING -> "Canopy Training"
                            }
                        },
                        label = { Text(r.label) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dueInHours,
                    onValueChange = { dueInHours = it.filter(Char::isDigit) },
                    label = { Text("Due in (hours)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = repeatDays,
                    onValueChange = { repeatDays = it.filter(Char::isDigit) },
                    label = { Text("Repeat (days, 0=once)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    enabled = selectedPlantId > 0L && title.isNotBlank(),
                    onClick = {
                        onSave(
                            selectedPlantId,
                            type,
                            title,
                            notes,
                            dueInHours.toIntOrNull() ?: 24,
                            repeatDays.toIntOrNull() ?: 0
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                    modifier = Modifier.testTag("save_reminder_button")
                ) {
                    Text("Schedule")
                }
            }
        }
    }
}
