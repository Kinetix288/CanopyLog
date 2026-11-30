package com.example.ui.components

import android.net.Uri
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.AiLookupState
import com.example.ai.LeafDiagnosisResult
import com.example.ai.TrichomeAnalysisResult
import com.example.data.model.PlantEntity
import com.example.ui.theme.LocalCanopyColors

enum class VisionDoctorMode(val label: String) {
    LEAF("Leaf Photo Doctor"),
    TRICHOME("Trichome / Harvest")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LeafDoctorSheet(
    plants: List<PlantEntity>,
    initialPlantId: Long? = null,
    darkCycleSafeMode: Boolean = false,
    leafDoctorState: AiLookupState<LeafDiagnosisResult>,
    trichomeState: AiLookupState<TrichomeAnalysisResult> = AiLookupState.Idle,
    telemetryPreviewForPlant: (PlantEntity?) -> String = { "" },
    onAnalyzePhoto: (Uri, PlantEntity?, String) -> Unit,
    onAnalyzeTrichome: (Uri, PlantEntity?, String) -> Unit = { _, _, _ -> },
    onSaveToHealthLog: (Long, LeafDiagnosisResult) -> Unit,
    onSaveTrichomeToPlant: (Long, TrichomeAnalysisResult) -> Unit = { _, _ -> },
    onClearState: () -> Unit,
    onClearTrichomeState: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val activePlants = remember(plants) { plants.filter { !it.isArchived } }
    var visionMode by remember { mutableStateOf(VisionDoctorMode.LEAF) }
    var selectedPlantId by remember(initialPlantId, activePlants) {
        mutableStateOf(initialPlantId ?: activePlants.firstOrNull()?.id)
    }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var notesInput by remember { mutableStateOf("") }
    var savedToLog by remember { mutableStateOf(false) }

    val selectedPlant = activePlants.firstOrNull { it.id == selectedPlantId }
    val telemetryContextPreview = remember(selectedPlant) { telemetryPreviewForPlant(selectedPlant) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoUri = uri
            savedToLog = false
            onClearState()
            onClearTrichomeState()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onClearState()
            onClearTrichomeState()
        }
    }

    val isLoading = (visionMode == VisionDoctorMode.LEAF && leafDoctorState is AiLookupState.Loading) ||
        (visionMode == VisionDoctorMode.TRICHOME && trichomeState is AiLookupState.Loading)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (visionMode == VisionDoctorMode.LEAF) Icons.Outlined.MedicalServices else Icons.Outlined.Biotech,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "AI Vision Doctor",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (visionMode == VisionDoctorMode.LEAF)
                            "Telemetry-aware foliage diagnostics for deficiencies, pests & stress"
                        else
                            "Macro trichome maturity & harvest window estimator",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            // Mode selector chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VisionDoctorMode.entries.forEach { m ->
                    FilterChip(
                        selected = visionMode == m,
                        onClick = {
                            visionMode = m
                            savedToLog = false
                        },
                        label = { Text(m.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.18f),
                            selectedLabelColor = primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("vision_mode_${m.name.lowercase()}")
                    )
                }
            }

            if (darkCycleSafeMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.alert.copy(alpha = 0.14f))
                        .border(1.dp, colors.alert.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FlashOff,
                        contentDescription = null,
                        tint = colors.alert,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Lights-out reminder: disable camera flash",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.alert,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Optional plant selector to supply phase, substrate & telemetry context
            if (activePlants.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Plant Context (auto-injects telemetry)",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedPlantId == null,
                            onClick = { selectedPlantId = null },
                            label = { Text("General") }
                        )
                        activePlants.forEach { plant ->
                            FilterChip(
                                selected = selectedPlantId == plant.id,
                                onClick = { selectedPlantId = plant.id },
                                label = { Text("${plant.name} · ${plant.currentPhase.shortLabel}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primary.copy(alpha = 0.16f),
                                    selectedLabelColor = primary
                                )
                            )
                        }
                    }
                }
            }

            // Telemetry Auto-Injection preview badge in Leaf Doctor mode
            if (visionMode == VisionDoctorMode.LEAF && selectedPlant != null && telemetryContextPreview.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.subtleSurface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Telemetry Context Auto-Injected",
                        style = MaterialTheme.typography.labelSmall,
                        color = primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = telemetryContextPreview,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }

            // Photo Picker & Preview
            if (selectedPhotoUri != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                ) {
                    AsyncImage(
                        model = selectedPhotoUri,
                        contentDescription = if (visionMode == VisionDoctorMode.LEAF)
                            "Selected leaf photo for diagnosis"
                        else
                            "Selected macro bud photo for trichome check",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("leaf_doctor_change_photo_button")
                ) {
                    Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Change Photo")
                }
            } else {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("leaf_doctor_pick_photo_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Outlined.AddAPhoto, contentDescription = null, tint = primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (visionMode == VisionDoctorMode.LEAF) "Select Leaf Photo" else "Select Macro Bud Photo",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }

            OutlinedTextField(
                value = notesInput,
                onValueChange = { notesInput = it },
                label = {
                    Text(
                        if (visionMode == VisionDoctorMode.LEAF) "Symptom notes (optional)"
                        else "Target effect / notes (optional)"
                    )
                },
                placeholder = {
                    Text(
                        if (visionMode == VisionDoctorMode.LEAF) "e.g. Yellowing lower leaves, brown spots, curled tips"
                        else "e.g. Looking for peak cloudy with ~15% amber on upper colas"
                    )
                },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    selectedPhotoUri?.let { uri ->
                        savedToLog = false
                        if (visionMode == VisionDoctorMode.LEAF) {
                            onAnalyzePhoto(uri, selectedPlant, notesInput)
                        } else {
                            onAnalyzeTrichome(uri, selectedPlant, notesInput)
                        }
                    }
                },
                enabled = selectedPhotoUri != null && !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("leaf_doctor_analyze_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (visionMode == VisionDoctorMode.LEAF) "Analyzing foliage..." else "Inspecting trichomes...")
                } else {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (visionMode == VisionDoctorMode.LEAF) "Analyze Leaf" else "Analyze Trichomes",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (visionMode == VisionDoctorMode.LEAF) {
                when (leafDoctorState) {
                    is AiLookupState.Error -> {
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = leafDoctorState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.alert
                            )
                        }
                    }

                    is AiLookupState.Success -> {
                        val diagnosis = leafDoctorState.data
                        val severityColor = when (diagnosis.severity.lowercase()) {
                            "high" -> colors.alert
                            "medium" -> colors.warning
                            else -> primary
                        }

                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = diagnosis.likelyIssue,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                StatusPill(text = "${diagnosis.severity} Risk", color = severityColor)
                            }

                            if (diagnosis.summary.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = diagnosis.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                            }

                            if (diagnosis.confidenceNote.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Observed: ${diagnosis.confidenceNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }

                            if (diagnosis.environmentCheck.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.subtleSurface)
                                        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "Root-Zone & Climate Check",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = diagnosis.environmentCheck,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary
                                    )
                                }
                            }

                            if (diagnosis.recommendedSteps.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Corrective Steps",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    diagnosis.recommendedSteps.forEachIndexed { idx, step ->
                                        Text(
                                            text = "${idx + 1}. $step",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }

                            if (selectedPlant != null) {
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        onSaveToHealthLog(selectedPlant.id, diagnosis)
                                        savedToLog = true
                                    },
                                    enabled = !savedToLog,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("leaf_doctor_save_log_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (savedToLog) "Saved to ${selectedPlant.name} Health Log"
                                        else "Save to ${selectedPlant.name} Health Log"
                                    )
                                }
                            }
                        }
                    }

                    else -> Unit
                }
            } else {
                when (trichomeState) {
                    is AiLookupState.Error -> {
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = trichomeState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.alert
                            )
                        }
                    }

                    is AiLookupState.Success -> {
                        val trich = trichomeState.data
                        ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = trich.maturityStage,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                StatusPill(text = "Harvest Window", color = primary)
                            }

                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MinimalMetricPill(label = "Clear", value = trich.clearRangePct)
                                MinimalMetricPill(label = "Milky", value = trich.milkyRangePct)
                                MinimalMetricPill(label = "Amber", value = trich.amberRangePct)
                            }

                            Spacer(Modifier.height(10.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.subtleSurface)
                                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Suggested Harvest Window",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = trich.harvestWindow,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                            }

                            if (trich.visualCues.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Visual Cues: ${trich.visualCues}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }

                            if (trich.summary.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = trich.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                            }

                            if (selectedPlant != null) {
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        onSaveTrichomeToPlant(selectedPlant.id, trich)
                                        savedToLog = true
                                    },
                                    enabled = !savedToLog,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("trichome_save_notes_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (savedToLog) "Saved to ${selectedPlant.name} Notes"
                                        else "Save to ${selectedPlant.name} Notes"
                                    )
                                }
                            }
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}
