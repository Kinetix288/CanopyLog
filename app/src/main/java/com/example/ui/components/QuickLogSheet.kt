package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.LiveVoiceState
import com.example.ai.ParsedVoiceLog
import com.example.data.local.UserPreferences
import com.example.data.model.ConductivityScale
import com.example.data.model.GrowTentEntity
import com.example.data.model.GrowthPhase
import com.example.data.model.HealthIssueType
import com.example.data.model.NutrientRecipeEntity
import com.example.data.model.PhaseTargetOverrideEntity
import com.example.data.model.PlantEntity
import com.example.data.model.RangeStatus
import com.example.data.model.SubstrateProfileEntity
import com.example.data.model.TempUnit
import com.example.data.model.TrainingAndCareType
import com.example.data.model.VolumeUnit
import com.example.domain.GrowScienceMath
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import java.util.Locale

enum class QuickLogMode(val label: String) {
    WATER("Water"),
    FEED("Feed"),
    ENV("Environment"),
    TRAINING("Training"),
    NOTE("Note"),
    PHOTO("Photo")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickLogBottomSheet(
    plants: List<PlantEntity>,
    tents: List<GrowTentEntity>,
    recipes: List<NutrientRecipeEntity>,
    phaseOverrides: Map<GrowthPhase, PhaseTargetOverrideEntity>,
    substrateProfiles: Map<Long, SubstrateProfileEntity> = emptyMap(),
    preferences: UserPreferences,
    initialPlantId: Long? = null,
    initialMode: QuickLogMode = QuickLogMode.WATER,
    initialTempCelsius: Double? = null,
    initialHumidityPct: Double? = null,
    initialPpfd: Int? = null,
    initialSchedule: String? = null,
    liveVoiceState: LiveVoiceState,
    parsedVoiceLog: ParsedVoiceLog?,
    onStartVoiceCapture: () -> Unit,
    onStopVoiceCapture: () -> Unit,
    onToggleLiveConversation: () -> Unit,
    onStopLiveConversation: () -> Unit,
    onClearVoiceState: () -> Unit,
    onLogFeeding: (
        plantId: Long?,
        batchTentId: Long?,
        waterVolumeLiters: Double,
        nutrientBrand: String,
        additivesSummary: String,
        inputPh: Double?,
        runoffPh: Double?,
        inputEc: Double?,
        runoffEc: Double?,
        inputPpm: Int?,
        runoffPpm: Int?,
        isFlush: Boolean,
        notes: String
    ) -> Unit,
    onLogEnvironment: (
        plantId: Long?,
        tentId: Long?,
        batchTentId: Long?,
        tempCelsius: Double,
        humidityPct: Double,
        co2Ppm: Int?,
        lightSchedule: String,
        lightDistanceCm: Double?,
        ppfd: Int?,
        notes: String
    ) -> Unit,
    onLogCareOrNote: (
        plantId: Long?,
        batchTentId: Long?,
        isHealthIssue: Boolean,
        trainingType: TrainingAndCareType?,
        customActionLabel: String,
        healthIssueType: HealthIssueType,
        severity: String,
        notes: String
    ) -> Unit,
    onAttachPhoto: (PlantEntity, Uri, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    val activePlants = remember(plants) { plants.filter { !it.isArchived } }
    var isBatchMode by remember {
        mutableStateOf(activePlants.isEmpty() && tents.isNotEmpty() && initialMode == QuickLogMode.ENV)
    }
    var selectedPlantId by remember { mutableStateOf(initialPlantId ?: activePlants.firstOrNull()?.id) }
    var selectedTentId by remember { mutableStateOf(tents.firstOrNull()?.id) }
    var mode by remember { mutableStateOf(initialMode) }

    // Voice UI state
    var showVoicePanel by remember { mutableStateOf(false) }
    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPerm = granted
        if (granted) showVoicePanel = true
    }

    // Form fields
    val volUnit = preferences.volumeUnit
    val tempUnit = preferences.tempUnit
    val condScale = preferences.conductivityScale

    var volumeText by remember { mutableStateOf(if (volUnit == VolumeUnit.LITERS) "2.5" else "0.7") }
    var selectedRecipeId by remember { mutableStateOf(recipes.firstOrNull()?.id) }
    var nutrientBrand by remember { mutableStateOf(recipes.firstOrNull()?.nutrientBrand ?: preferences.customNutrientBrands.firstOrNull().orEmpty()) }
    var inputPhText by remember { mutableStateOf("6.0") }
    var runoffPhText by remember { mutableStateOf("") }
    var inputCondText by remember {
        mutableStateOf(
            when (condScale) {
                ConductivityScale.EC -> "1.5"
                ConductivityScale.PPM_500 -> "750"
                ConductivityScale.PPM_700 -> "1050"
            }
        )
    }
    var runoffCondText by remember { mutableStateOf("") }
    var showRunoffRow by remember { mutableStateOf(false) }
    var tempText by remember {
        val baseC = initialTempCelsius ?: 25.0
        val display = if (tempUnit == TempUnit.CELSIUS) baseC else GrowScienceMath.cToF(baseC)
        mutableStateOf(String.format(Locale.US, "%.1f", display))
    }
    var rhText by remember { mutableStateOf((initialHumidityPct?.toInt() ?: 58).toString()) }
    var ppfdText by remember { mutableStateOf((initialPpfd ?: 650).toString()) }
    var co2Text by remember { mutableStateOf("") }
    var lightDistText by remember { mutableStateOf("") }
    var scheduleText by remember { mutableStateOf(initialSchedule ?: "18/6") }
    var selectedTraining by remember { mutableStateOf<TrainingAndCareType?>(TrainingAndCareType.LST) }
    var selectedCustomTag by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    // Apply structured voice parse results directly into form fields
    LaunchedEffect(parsedVoiceLog) {
        val parsed = parsedVoiceLog ?: return@LaunchedEffect
        mode = when (parsed.category.lowercase()) {
            "water" -> QuickLogMode.WATER
            "feed" -> QuickLogMode.FEED
            "env" -> QuickLogMode.ENV
            "training" -> QuickLogMode.TRAINING
            else -> QuickLogMode.NOTE
        }
        parsed.waterVolumeLiters?.let { l ->
            val v = if (volUnit == VolumeUnit.LITERS) l else GrowScienceMath.litersToGallons(l)
            volumeText = String.format(Locale.US, "%.2f", v)
        }
        parsed.inputPh?.let { inputPhText = String.format(Locale.US, "%.2f", it) }
        parsed.inputEc?.let { ec ->
            val v = GrowScienceMath.ecToDisplayValue(ec, condScale)
            inputCondText = if (condScale == ConductivityScale.EC) String.format(Locale.US, "%.2f", v) else v.toInt().toString()
        }
        parsed.tempCelsius?.let { c ->
            val t = if (tempUnit == TempUnit.CELSIUS) c else GrowScienceMath.cToF(c)
            tempText = String.format(Locale.US, "%.1f", t)
        }
        parsed.humidityPct?.let { rhText = it.toInt().toString() }
        parsed.trainingAction?.let { act ->
            val matched = TrainingAndCareType.entries.firstOrNull { it.label.equals(act, ignoreCase = true) }
            if (matched != null) {
                selectedTraining = matched
                selectedCustomTag = ""
            } else {
                selectedTraining = null
                selectedCustomTag = act
            }
        }
        if (parsed.notes.isNotBlank()) notes = parsed.notes
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopLiveConversation()
            onClearVoiceState()
        }
    }

    val selectedPlant = activePlants.firstOrNull { it.id == selectedPlantId }
    val selectedRecipe = recipes.firstOrNull { it.id == selectedRecipeId }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && selectedPlant != null) {
            onAttachPhoto(selectedPlant, uri, notes)
            onDismiss()
        }
    }

    // Live scaled recipe preview
    val enteredLiters = (volumeText.toDoubleOrNull() ?: 0.0).let {
        if (volUnit == VolumeUnit.LITERS) it else GrowScienceMath.gallonsToLiters(it)
    }
    val scaledAdditives = remember(selectedRecipe, enteredLiters) {
        val list = selectedRecipe?.let { GrowScienceMath.parseRecipeAdditives(it.additivesJson) }.orEmpty()
        GrowScienceMath.scaleAdditivesForVolume(list, enteredLiters)
    }
    val scaledPhDoseMl = (selectedRecipe?.phAdjustMlPerLiter ?: 0.0) * enteredLiters

    // Gentle validation status
    val refPhase = selectedPlant?.currentPhase ?: GrowthPhase.VEGETATIVE
    val refSub = selectedPlant?.substrate ?: com.example.data.model.SubstrateType.COCO_COIR
    val linkedProfile = selectedPlant?.let { p ->
        val tid = p.tentId
        val pid = p.substrateProfileId ?: tents.firstOrNull { it.id == tid }?.substrateProfileId
        pid?.let { substrateProfiles[it] }
    }
    val phaseOverride = phaseOverrides[refPhase]

    val parsedInPh = inputPhText.toDoubleOrNull()
    val parsedRunoffPh = runoffPhText.toDoubleOrNull()
    val parsedInEc = inputCondText.toDoubleOrNull()?.let { GrowScienceMath.displayValueToEc(it, condScale) }
    val parsedRunoffEc = runoffCondText.toDoubleOrNull()?.let { GrowScienceMath.displayValueToEc(it, condScale) }
    val phMinTarget = linkedProfile?.targetPhMin ?: phaseOverride?.phMin ?: refSub.phMin
    val phMaxTarget = linkedProfile?.targetPhMax ?: phaseOverride?.phMax ?: refSub.phMax
    val phStatus = when {
        parsedInPh == null -> RangeStatus.UNKNOWN
        parsedInPh < phMinTarget -> RangeStatus.LOW
        parsedInPh > phMaxTarget -> RangeStatus.HIGH
        else -> RangeStatus.OPTIMAL
    }
    val ecStatus = GrowScienceMath.evaluateEcStatus(parsedInEc, refPhase, refSub, phaseOverride)
    val runoffAlerts = remember(parsedInPh, parsedRunoffPh, parsedInEc, parsedRunoffEc, mode) {
        GrowScienceMath.evaluateRunoffAlerts(
            inputPh = parsedInPh,
            runoffPh = parsedRunoffPh,
            inputEc = if (mode == QuickLogMode.FEED) parsedInEc else null,
            runoffEc = parsedRunoffEc
        )
    }

    val tempC = (tempText.toDoubleOrNull() ?: 25.0).let {
        if (tempUnit == TempUnit.CELSIUS) it else GrowScienceMath.fToC(it)
    }
    val rh = (rhText.toDoubleOrNull() ?: 58.0).coerceIn(1.0, 100.0)
    val liveVpd = GrowScienceMath.calculateVpdKpa(tempC, rh, preferences.leafTempOffsetCelsius)
    val vpdStatus = GrowScienceMath.evaluateVpdStatus(liveVpd, refPhase, phaseOverride)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Minimalist header + discreet Mic icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        if (mode == QuickLogMode.ENV) "Log Environment" else "Quick Log",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        when {
                            isBatchMode -> tents.firstOrNull { it.id == selectedTentId }?.name?.let { "Grow space: $it" }
                                ?: "Batch apply to grow space"
                            selectedPlant != null -> "${selectedPlant.name} · ${selectedPlant.strainName}"
                            mode == QuickLogMode.ENV -> "General grow room reading"
                            else -> "Add a plant first to attach plant logs"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                IconButton(
                    onClick = {
                        if (!hasMicPerm) {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            showVoicePanel = !showVoicePanel
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (showVoicePanel) primary.copy(alpha = 0.18f) else colors.subtleSurface)
                        .border(1.dp, if (showVoicePanel) primary else colors.border, CircleShape)
                        .testTag("quick_log_mic_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = "Hands-free voice logging",
                        tint = if (showVoicePanel) primary else colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Discreet Voice Logging & Gemini Live Panel
            if (showVoicePanel) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.subtleSurface)
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Hands-Free Voice Log", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                        when (liveVoiceState) {
                            LiveVoiceState.RecordingForParse -> StatusPill("Listening...", colors.alert)
                            LiveVoiceState.Parsing -> StatusPill("Parsing...", primary)
                            LiveVoiceState.Connecting -> StatusPill("Connecting Live...", colors.warning)
                            LiveVoiceState.ConnectedListening -> StatusPill("Live Active", primary)
                            else -> {}
                        }
                    }
                    Text(
                        "Speak naturally (e.g. \"Fed 3 liters, pH 5.9, EC 1.6\") to fill fields, or start a live voice conversation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    if (liveVoiceState is LiveVoiceState.Error) {
                        Text(
                            liveVoiceState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.alert
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val isRec = liveVoiceState == LiveVoiceState.RecordingForParse
                        Button(
                            onClick = { if (isRec) onStopVoiceCapture() else onStartVoiceCapture() },
                            enabled = liveVoiceState != LiveVoiceState.Parsing && liveVoiceState != LiveVoiceState.Connecting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRec) colors.alert else primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.weight(1f).testTag("voice_dictate_button")
                        ) {
                            if (liveVoiceState == LiveVoiceState.Parsing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(if (isRec) Icons.Outlined.Stop else Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isRec) "Stop & Fill" else "Voice Fill")
                            }
                        }

                        val isLive = liveVoiceState == LiveVoiceState.ConnectedListening
                        OutlinedButton(
                            onClick = onToggleLiveConversation,
                            enabled = liveVoiceState != LiveVoiceState.RecordingForParse && liveVoiceState != LiveVoiceState.Parsing,
                            modifier = Modifier.weight(1f).testTag("voice_live_button")
                        ) {
                            Icon(
                                imageVector = if (isLive) Icons.Outlined.Stop else Icons.Outlined.GraphicEq,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isLive) "End Live" else "Gemini Live")
                        }
                    }
                }
            }

            // Space-Wide Batch Logging toggle across Water/Feed, Environment, Training, and Note
            if (mode != QuickLogMode.PHOTO && tents.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.subtleSurface)
                        .border(
                            width = 1.dp,
                            color = if (isBatchMode) primary.copy(alpha = 0.55f) else colors.border,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Apply to entire Grow Space",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (isBatchMode) "Logs across all active plants in selected space" else "Log to a single plant",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = isBatchMode,
                        onCheckedChange = { isBatchMode = it },
                        modifier = Modifier.testTag("batch_tent_toggle")
                    )
                }
            }

            // Plant or Tent Picker Chips
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isBatchMode && mode != QuickLogMode.PHOTO) {
                    tents.forEach { tent ->
                        val count = activePlants.count { it.tentId == tent.id }
                        FilterChip(
                            selected = selectedTentId == tent.id,
                            onClick = { selectedTentId = tent.id },
                            label = { Text("${tent.name} ($count)") }
                        )
                    }
                } else {
                    activePlants.forEach { p ->
                        FilterChip(
                            selected = selectedPlantId == p.id,
                            onClick = { selectedPlantId = p.id },
                            label = { Text("${p.name} · ${p.strainName}") }
                        )
                    }
                }
            }

            // One-Tap Action Chips
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                QuickLogMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m },
                        label = { Text(m.label) },
                        modifier = Modifier.testTag("quick_chip_${m.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.18f),
                            selectedLabelColor = primary
                        )
                    )
                }
            }

            when (mode) {
                QuickLogMode.WATER, QuickLogMode.FEED -> {
                    if (mode == QuickLogMode.FEED && recipes.isNotEmpty()) {
                        Text("Saved Recipes (auto-scales to volume)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedRecipeId == null,
                                onClick = { selectedRecipeId = null },
                                label = { Text("Custom Mix") }
                            )
                            recipes.forEach { recipe ->
                                FilterChip(
                                    selected = selectedRecipeId == recipe.id,
                                    onClick = {
                                        selectedRecipeId = recipe.id
                                        nutrientBrand = recipe.nutrientBrand
                                        recipe.targetPh?.let { inputPhText = String.format(Locale.US, "%.2f", it) }
                                        recipe.targetEc?.let { ec ->
                                            val v = GrowScienceMath.ecToDisplayValue(ec, condScale)
                                            inputCondText = if (condScale == ConductivityScale.EC) String.format(Locale.US, "%.2f", v) else v.toInt().toString()
                                        }
                                    },
                                    label = { Text(recipe.name) }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = volumeText,
                            onValueChange = { volumeText = it },
                            label = { Text(if (isBatchMode) "Total Tank (${volUnit.symbol})" else "Volume (${volUnit.symbol})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("quick_volume_input")
                        )
                        OutlinedTextField(
                            value = inputPhText,
                            onValueChange = { inputPhText = it },
                            label = { Text("Input pH") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (mode == QuickLogMode.FEED) {
                        OutlinedTextField(
                            value = inputCondText,
                            onValueChange = { inputCondText = it },
                            label = { Text("Inflow ${condScale.label}") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (selectedRecipe != null && scaledAdditives.isNotEmpty()) {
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
                                    "${selectedRecipe.name} · Scaled for ${GrowScienceMath.formatVolume(enteredLiters, volUnit)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = primary
                                )
                                scaledAdditives.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(selectedRecipe.phAdjustDirection, style = MaterialTheme.typography.bodySmall, color = colors.warning)
                                        Text(
                                            String.format(Locale.US, "%.1f ml", scaledPhDoseMl),
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.warning
                                        )
                                    }
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = nutrientBrand,
                                onValueChange = { nutrientBrand = it },
                                label = { Text("Nutrient Brand / Mix") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Collapsible Runoff (pH & EC) row with live Root-Zone Drift Alerts
                    TextButton(
                        onClick = { showRunoffRow = !showRunoffRow },
                        modifier = Modifier.testTag("toggle_runoff_row")
                    ) {
                        Icon(
                            imageVector = if (showRunoffRow) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (showRunoffRow) "Hide Runoff (pH & EC)" else "Add Runoff (pH & EC)")
                    }

                    if (showRunoffRow) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = runoffPhText,
                                onValueChange = { runoffPhText = it },
                                label = { Text("Runoff pH") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("runoff_ph_input")
                            )
                            OutlinedTextField(
                                value = runoffCondText,
                                onValueChange = { runoffCondText = it },
                                label = { Text("Runoff ${condScale.label}") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("runoff_ec_input")
                            )
                        }
                    }

                    // Inline Runoff Delta Alerts
                    if (runoffAlerts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            runoffAlerts.forEach { alert ->
                                val tint = if (alert.isSevere) colors.alert else colors.warning
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tint.copy(alpha = 0.12f))
                                        .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = alert.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = tint,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = alert.detail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Subtle out-of-range check pills (only highlighted if out of range)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (phStatus == RangeStatus.LOW || phStatus == RangeStatus.HIGH) {
                            MinimalMetricPill(
                                label = "pH ${phStatus.label}",
                                value = "${String.format(Locale.US, "%.1f", phMinTarget)}–${String.format(Locale.US, "%.1f", phMaxTarget)}",
                                alertStatus = phStatus
                            )
                        }
                        if (mode == QuickLogMode.FEED && (ecStatus == RangeStatus.LOW || ecStatus == RangeStatus.HIGH)) {
                            MinimalMetricPill(label = "EC ${ecStatus.label}", value = "${refPhase.ecMin}–${refPhase.ecMax}", alertStatus = ecStatus)
                        }
                    }
                }

                QuickLogMode.ENV -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = tempText,
                            onValueChange = { tempText = it },
                            label = { Text("Air Temp (${tempUnit.symbol})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("env_temp_input")
                        )
                        OutlinedTextField(
                            value = rhText,
                            onValueChange = { rhText = it },
                            label = { Text("Humidity (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("env_rh_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = ppfdText,
                            onValueChange = { ppfdText = it.filter(Char::isDigit) },
                            label = { Text("PPFD (µmol)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = co2Text,
                            onValueChange = { co2Text = it.filter(Char::isDigit) },
                            label = { Text("CO₂ (ppm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = lightDistText,
                            onValueChange = { lightDistText = it },
                            label = { Text(if (volUnit == VolumeUnit.LITERS) "Light Dist (cm)" else "Light Dist (in)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = scheduleText,
                            onValueChange = { scheduleText = it },
                            label = { Text("Light Cycle") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("18/6", "12/12", "20/4", "24/0").forEach { sched ->
                            FilterChip(
                                selected = scheduleText == sched,
                                onClick = { scheduleText = sched },
                                label = { Text(sched) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        MinimalMetricPill(
                            label = "Live VPD",
                            value = String.format(Locale.US, "%.2f kPa", liveVpd),
                            alertStatus = vpdStatus
                        )
                        ppfdText.toIntOrNull()?.let { p ->
                            val dli = GrowScienceMath.calculateDli(p, GrowScienceMath.parseLightHours(scheduleText))
                            MinimalMetricPill(label = "DLI", value = String.format(Locale.US, "%.1f", dli))
                        }
                    }
                }

                QuickLogMode.TRAINING -> {
                    Text("Built-in & Custom Tags", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TrainingAndCareType.entries.forEach { t ->
                            FilterChip(
                                selected = selectedTraining == t && selectedCustomTag.isBlank(),
                                onClick = {
                                    selectedTraining = t
                                    selectedCustomTag = ""
                                },
                                label = { Text(t.label) }
                            )
                        }
                        preferences.customTrainingTags.forEach { custom ->
                            FilterChip(
                                selected = selectedCustomTag == custom,
                                onClick = {
                                    selectedCustomTag = custom
                                    selectedTraining = null
                                },
                                label = { Text(custom) }
                            )
                        }
                    }
                }

                QuickLogMode.NOTE -> {
                    Text("Quick observation or journal note", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }

                QuickLogMode.PHOTO -> {
                    if (preferences.darkCycleSafeMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.alert.copy(alpha = 0.14f))
                                .border(1.dp, colors.alert.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.FlashOff, contentDescription = null, tint = colors.alert, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Lights-out reminder: disable camera flash",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.alert,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Caption (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = selectedPlant != null,
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)
                    ) {
                        Icon(Icons.Outlined.AddAPhoto, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Pick Photo for ${selectedPlant?.name ?: "Plant"}")
                    }
                }
            }

            if (mode != QuickLogMode.PHOTO) {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (mode == QuickLogMode.NOTE) "Journal Note *" else "Note (optional)") },
                    minLines = if (mode == QuickLogMode.NOTE) 2 else 1,
                    modifier = Modifier.fillMaxWidth()
                )

                val canSave = mode == QuickLogMode.ENV ||
                    (isBatchMode && selectedTentId != null) ||
                    (!isBatchMode && selectedPlantId != null)

                if (!canSave) {
                    Text(
                        text = "Add a plant first from the Plants tab to attach ${mode.label.lowercase()} logs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warning
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        enabled = canSave,
                        onClick = {
                            val targetBatchTent = if (isBatchMode) selectedTentId else null
                            val targetPlant = if (isBatchMode) null else selectedPlantId
                            when (mode) {
                                QuickLogMode.WATER -> {
                                    onLogFeeding(
                                        targetPlant, targetBatchTent,
                                        enteredLiters.coerceAtLeast(0.1),
                                        "Plain pH Water", "",
                                        parsedInPh, parsedRunoffPh,
                                        null, parsedRunoffEc,
                                        null, parsedRunoffEc?.let { (it * 500).toInt() },
                                        true, notes
                                    )
                                }
                                QuickLogMode.FEED -> {
                                    val additivesText = if (selectedRecipe != null && scaledAdditives.isNotEmpty()) {
                                        GrowScienceMath.formatScaledAdditivesSummary(
                                            scaledAdditives,
                                            selectedRecipe.phAdjustDirection,
                                            scaledPhDoseMl
                                        )
                                    } else ""
                                    val outEc = runoffCondText.toDoubleOrNull()?.let { GrowScienceMath.displayValueToEc(it, condScale) }
                                    onLogFeeding(
                                        targetPlant, targetBatchTent,
                                        enteredLiters.coerceAtLeast(0.1),
                                        nutrientBrand, additivesText,
                                        parsedInPh, runoffPhText.toDoubleOrNull(),
                                        parsedInEc, outEc,
                                        parsedInEc?.let { (it * 500).toInt() },
                                        outEc?.let { (it * 500).toInt() },
                                        false, notes
                                    )
                                }
                                QuickLogMode.ENV -> {
                                    val distCm = lightDistText.toDoubleOrNull()?.let { d ->
                                        if (volUnit == VolumeUnit.LITERS) d else GrowScienceMath.inchesToCm(d)
                                    }
                                    onLogEnvironment(
                                        targetPlant, selectedPlant?.tentId ?: selectedTentId, targetBatchTent,
                                        tempC, rh, co2Text.toIntOrNull(),
                                        scheduleText, distCm, ppfdText.toIntOrNull(), notes
                                    )
                                }
                                QuickLogMode.TRAINING -> {
                                    onLogCareOrNote(
                                        targetPlant, targetBatchTent,
                                        false, selectedTraining, selectedCustomTag,
                                        HealthIssueType.NONE, "Routine", notes
                                    )
                                }
                                QuickLogMode.NOTE -> {
                                    onLogCareOrNote(
                                        targetPlant, targetBatchTent,
                                        false, null, "Note",
                                        HealthIssueType.NONE, "Routine", notes
                                    )
                                }
                                QuickLogMode.PHOTO -> Unit
                            }
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("quick_log_confirm_button")
                    ) {
                        Text(
                            when {
                                isBatchMode -> "Batch Log"
                                mode == QuickLogMode.ENV -> "Save Environment"
                                else -> "Save Log"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
