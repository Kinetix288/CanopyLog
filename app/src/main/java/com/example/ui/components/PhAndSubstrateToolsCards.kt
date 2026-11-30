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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.PhDirection
import com.example.data.model.PhDosingLogEntity
import com.example.data.model.SubstrateAmendment
import com.example.data.model.SubstrateComponent
import com.example.data.model.SubstrateConditioningBatchEntity
import com.example.data.model.SubstrateMediumType
import com.example.data.model.SubstrateProfileEntity
import com.example.data.model.VolumeUnit
import com.example.data.model.WaterSource
import com.example.domain.GrowScienceMath
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhStockCalculatorCard(
    phDosingLogs: List<PhDosingLogEntity>,
    phDosingAverages: Map<Pair<WaterSource, PhDirection>, Double>,
    volumeUnit: VolumeUnit,
    onOpenLogPhDose: () -> Unit,
    onDeletePhLog: (Long) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    // Mode 0 = Liquid Concentrate Dilution (C1*V1 = C2*V2), Mode 1 = Dry Chemical Stock (% w/v)
    var builderMode by remember { mutableIntStateOf(0) }
    var concPctText by remember { mutableStateOf("75") }
    var targetPctText by remember { mutableStateOf("10") }
    var bottleMlText by remember { mutableStateOf("500") }
    var dryPctText by remember { mutableStateOf("5") }
    var dryBottleMlText by remember { mutableStateOf("500") }

    // Safe Starting Dose Estimator State
    var estSource by remember { mutableStateOf(WaterSource.RO) }
    var estDirection by remember { mutableStateOf(PhDirection.DOWN) }
    var estVolText by remember(volumeUnit) {
        mutableStateOf(if (volumeUnit == VolumeUnit.LITERS) "20" else "5")
    }
    var estDeltaPhText by remember { mutableStateOf("0.5") }

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ph_stock_calculator_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Science, contentDescription = null, tint = colors.hydro, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = "pH Stock Dilution & Dosing Lab",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Working stock math & water-source pH dose memory",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Mandatory Safety Callout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.alert.copy(alpha = 0.12f))
                .border(1.dp, colors.alert.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.alert, modifier = Modifier.size(18.dp))
            Text(
                text = "Always add concentrated acid or base slowly into water—never add water to acid.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.alert,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(Modifier.height(10.dp))

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = builderMode == 0,
                onClick = { builderMode = 0 },
                label = { Text("Liquid Dilution (C₁V₁=C₂V₂)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = primary.copy(alpha = 0.16f),
                    selectedLabelColor = primary
                )
            )
            FilterChip(
                selected = builderMode == 1,
                onClick = { builderMode = 1 },
                label = { Text("Dry Chemical (% w/v)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = primary.copy(alpha = 0.16f),
                    selectedLabelColor = primary
                )
            )
        }

        Spacer(Modifier.height(8.dp))

        if (builderMode == 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = concPctText,
                    onValueChange = { concPctText = it },
                    label = { Text("Stock %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetPctText,
                    onValueChange = { targetPctText = it },
                    label = { Text("Target %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bottleMlText,
                    onValueChange = { bottleMlText = it },
                    label = { Text("Bottle mL") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            val result = GrowScienceMath.calculateLiquidDilution(
                concentratePct = concPctText.toDoubleOrNull() ?: 0.0,
                desiredWorkingPct = targetPctText.toDoubleOrNull() ?: 0.0,
                targetBottleMl = bottleMlText.toDoubleOrNull() ?: 0.0
            )
            Spacer(Modifier.height(8.dp))
            if (result.isValid) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MinimalMetricPill(
                        label = "RO / Distilled Water",
                        value = String.format(Locale.US, "%.1f mL", result.waterMl)
                    )
                    MinimalMetricPill(
                        label = "Add Concentrate",
                        value = String.format(Locale.US, "%.1f mL", result.concentrateMl)
                    )
                }
            } else {
                Text(
                    text = "Target % must be lower than concentrate %.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.warning
                )
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dryPctText,
                    onValueChange = { dryPctText = it },
                    label = { Text("Target % w/v") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dryBottleMlText,
                    onValueChange = { dryBottleMlText = it },
                    label = { Text("Target Vol (mL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            val result = GrowScienceMath.calculateDryChemicalStock(
                targetPctWv = dryPctText.toDoubleOrNull() ?: 0.0,
                targetBottleMl = dryBottleMlText.toDoubleOrNull() ?: 0.0
            )
            Spacer(Modifier.height(8.dp))
            if (result.isValid) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MinimalMetricPill(
                        label = "Dry Reagent",
                        value = String.format(Locale.US, "%.1f g", result.dryGrams)
                    )
                    MinimalMetricPill(
                        label = "Dissolve to Volume",
                        value = String.format(Locale.US, "%.0f mL water", result.waterMl)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = colors.border)
        Spacer(Modifier.height(12.dp))

        // Reservoir pH Dosing Log & Estimator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Reservoir pH Dosing Estimator",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedButton(
                onClick = onOpenLogPhDose,
                modifier = Modifier.testTag("log_ph_dose_button")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Log Shift")
            }
        }

        Spacer(Modifier.height(8.dp))

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            WaterSource.entries.forEach { src ->
                FilterChip(
                    selected = estSource == src,
                    onClick = { estSource = src },
                    label = { Text(src.shortLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = primary.copy(alpha = 0.16f),
                        selectedLabelColor = primary
                    )
                )
            }
            PhDirection.entries.forEach { dir ->
                FilterChip(
                    selected = estDirection == dir,
                    onClick = { estDirection = dir },
                    label = { Text(dir.label) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        val avgRate = phDosingAverages[estSource to estDirection]
        val estLiters = (estVolText.toDoubleOrNull() ?: 0.0).let {
            if (volumeUnit == VolumeUnit.LITERS) it else GrowScienceMath.gallonsToLiters(it)
        }
        val desiredDelta = estDeltaPhText.toDoubleOrNull() ?: 0.0

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = estVolText,
                onValueChange = { estVolText = it },
                label = { Text("Batch (${volumeUnit.symbol})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = estDeltaPhText,
                onValueChange = { estDeltaPhText = it },
                label = { Text("Target Δ pH") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))

        if (avgRate != null) {
            val safeDose = GrowScienceMath.estimateSafePhDoseMl(
                mlPer10LPer01Ph = avgRate,
                targetVolumeLiters = estLiters,
                desiredDeltaPh = desiredDelta,
                isRoWater = estSource == WaterSource.RO
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.subtleSurface)
                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = String.format(
                        Locale.US,
                        "Rolling avg (%s %s): %.2f mL / 10L per 0.1 pH",
                        estSource.shortLabel,
                        estDirection.label,
                        avgRate
                    ),
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                Text(
                    text = String.format(Locale.US, "Safe starting dose: %.1f mL", safeDose),
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.titleSmall,
                    color = primary,
                    fontWeight = FontWeight.SemiBold
                )
                if (estSource == WaterSource.RO) {
                    Text(
                        text = "Unbuffered RO water shifts rapidly—dose conservatively (80% factor applied) and stir before re-testing.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.warning
                    )
                }
            }
        } else {
            Text(
                text = "Log a ${estSource.label} ${estDirection.label} adjustment to build your personal rolling average (mL / 10 L / 0.1 pH).",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        }

        if (phDosingLogs.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            phDosingLogs.take(4).forEach { log ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "%s · %s · %.1f mL in %s (%.2f→%.2f)",
                            log.waterSource.shortLabel,
                            log.direction.label,
                            log.doseMl,
                            GrowScienceMath.formatVolume(log.volumeLiters, volumeUnit),
                            log.startPh,
                            log.endPh
                        ),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onDeletePhLog(log.id) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete pH log", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubstratesLabCard(
    profiles: List<SubstrateProfileEntity>,
    conditioningBatches: List<SubstrateConditioningBatchEntity>,
    volumeUnit: VolumeUnit,
    onSaveMixAsProfile: (
        suggestedMedium: SubstrateMediumType,
        componentsJson: String,
        amendmentsJson: String
    ) -> Unit,
    onCreateProfile: () -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onAddConditioningBatch: () -> Unit,
    onToggleConditioningDone: (SubstrateConditioningBatchEntity) -> Unit,
    onDeleteConditioningBatch: (Long) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    // Mix & Volume Calculator State
    var calcMode by remember { mutableIntStateOf(0) } // 0 = Pots, 1 = Raised Bed
    var potSizeText by remember(volumeUnit) { mutableStateOf(if (volumeUnit == VolumeUnit.LITERS) "15" else "4") }
    var potCountText by remember { mutableStateOf("4") }
    var bedLenCm by remember { mutableStateOf("120") }
    var bedWidCm by remember { mutableStateOf("120") }
    var bedDepthCm by remember { mutableStateOf("30") }

    // Default editable mix %
    var cocoPct by remember { mutableStateOf("70") }
    var perlitePct by remember { mutableStateOf("30") }
    var soilPct by remember { mutableStateOf("0") }
    var castingsPct by remember { mutableStateOf("0") }
    var amendmentName by remember { mutableStateOf("Dolomite / Cal-Mag / Dry Amend") }
    var amendmentRate by remember { mutableStateOf("3") } // g/L

    val totalLiters = if (calcMode == 0) {
        val rawSize = potSizeText.toDoubleOrNull() ?: 0.0
        val sizeL = if (volumeUnit == VolumeUnit.LITERS) rawSize else GrowScienceMath.gallonsToLiters(rawSize)
        sizeL * (potCountText.toIntOrNull() ?: 0).coerceAtLeast(0)
    } else {
        GrowScienceMath.raisedBedVolumeLiters(
            bedLenCm.toDoubleOrNull() ?: 0.0,
            bedWidCm.toDoubleOrNull() ?: 0.0,
            bedDepthCm.toDoubleOrNull() ?: 0.0
        )
    }

    val rawComponents = listOf(
        SubstrateComponent("Coco Coir", cocoPct.toDoubleOrNull() ?: 0.0),
        SubstrateComponent("Perlite", perlitePct.toDoubleOrNull() ?: 0.0),
        SubstrateComponent("Peat / Base Soil", soilPct.toDoubleOrNull() ?: 0.0),
        SubstrateComponent("Vermicompost", castingsPct.toDoubleOrNull() ?: 0.0)
    ).filter { it.percent > 0.0 }

    val pctSum = rawComponents.sumOf { it.percent }
    val amendGramsPerL = amendmentRate.toDoubleOrNull() ?: 0.0
    val totalAmendGrams = amendGramsPerL * totalLiters

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("substrates_lab_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Landscape, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = "Substrates Lab",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Mix volume math, target pH profiles & soil conditioning",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
            OutlinedButton(onClick = onCreateProfile) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Profile")
            }
        }

        Spacer(Modifier.height(10.dp))

        // Mode Toggle: Pots vs Raised Bed
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = calcMode == 0,
                onClick = { calcMode = 0 },
                label = { Text("Pot Size × Count") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = primary.copy(alpha = 0.16f),
                    selectedLabelColor = primary
                )
            )
            FilterChip(
                selected = calcMode == 1,
                onClick = { calcMode = 1 },
                label = { Text("Raised Bed (L×W×D)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = primary.copy(alpha = 0.16f),
                    selectedLabelColor = primary
                )
            )
        }

        Spacer(Modifier.height(8.dp))

        if (calcMode == 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = potSizeText,
                    onValueChange = { potSizeText = it },
                    label = { Text("Pot Size (${volumeUnit.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = potCountText,
                    onValueChange = { potCountText = it.filter(Char::isDigit) },
                    label = { Text("Pot Count") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = bedLenCm,
                    onValueChange = { bedLenCm = it },
                    label = { Text("L (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bedWidCm,
                    onValueChange = { bedWidCm = it },
                    label = { Text("W (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bedDepthCm,
                    onValueChange = { bedDepthCm = it },
                    label = { Text("Depth (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = cocoPct,
                onValueChange = { cocoPct = it },
                label = { Text("Coco %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = perlitePct,
                onValueChange = { perlitePct = it },
                label = { Text("Perlite %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = soilPct,
                onValueChange = { soilPct = it },
                label = { Text("Soil %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = castingsPct,
                onValueChange = { castingsPct = it },
                label = { Text("Cast. %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = amendmentName,
                onValueChange = { amendmentName = it },
                label = { Text("Dry Amendment") },
                singleLine = true,
                modifier = Modifier.weight(1.6f)
            )
            OutlinedTextField(
                value = amendmentRate,
                onValueChange = { amendmentRate = it },
                label = { Text("g / L") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(0.8f)
            )
        }

        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.subtleSurface)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Mix: ${GrowScienceMath.formatVolume(totalLiters, volumeUnit)}",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.titleSmall,
                    color = primary,
                    fontWeight = FontWeight.SemiBold
                )
                if (pctSum != 100.0 && pctSum > 0.0) {
                    StatusPill(text = "Sum ${pctSum.toInt()}%", color = colors.warning)
                }
            }
            rawComponents.forEach { comp ->
                val share = if (pctSum > 0.0) comp.percent / pctSum else 0.0
                val volL = totalLiters * share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${comp.name} (${comp.percent.toInt()}%)", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    Text(
                        text = GrowScienceMath.formatVolume(volL, volumeUnit),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary
                    )
                }
            }
            if (totalAmendGrams > 0.0 && amendmentName.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(amendmentName, style = MaterialTheme.typography.bodySmall, color = colors.warning)
                    Text(
                        text = String.format(Locale.US, "%.0f g", totalAmendGrams),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.warning
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val suggested = when {
                        (soilPct.toDoubleOrNull() ?: 0.0) > 0.0 && (castingsPct.toDoubleOrNull() ?: 0.0) > 0.0 -> SubstrateMediumType.LIVING_SOIL
                        (soilPct.toDoubleOrNull() ?: 0.0) > 0.0 -> SubstrateMediumType.SOIL
                        else -> SubstrateMediumType.COCO_PERLITE
                    }
                    val compsJson = GrowScienceMath.serializeSubstrateComponents(rawComponents)
                    val amends = if (amendGramsPerL > 0.0 && amendmentName.isNotBlank()) {
                        listOf(SubstrateAmendment(amendmentName, amendGramsPerL, "g/L"))
                    } else emptyList()
                    onSaveMixAsProfile(suggested, compsJson, GrowScienceMath.serializeSubstrateAmendments(amends))
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Mix as Substrate Profile", fontWeight = FontWeight.SemiBold)
            }
        }

        // Saved Substrate Profiles
        if (profiles.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("Saved Substrate Profiles", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                profiles.forEach { prof ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.subtleSurface)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(prof.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                                StatusPill(
                                    text = String.format(Locale.US, "pH %.1f–%.1f", prof.targetPhMin, prof.targetPhMax),
                                    color = primary
                                )
                            }
                            Text(
                                text = "${prof.mediumType.label} · ${prof.ecGuidance}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            if (prof.notes.isNotBlank()) {
                                Text(prof.notes, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                        IconButton(onClick = { onDeleteProfile(prof.id) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete profile", tint = colors.textMuted, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = colors.border)
        Spacer(Modifier.height(12.dp))

        // Conditioning & Reuse Tracker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Conditioning & Reuse Tracker",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedButton(onClick = onAddConditioningBatch) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Batch")
            }
        }

        Spacer(Modifier.height(8.dp))
        if (conditioningBatches.isEmpty()) {
            Text(
                text = "Track re-amended living soil cooking or cal-mag buffered coco batches until target ready date.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        } else {
            val now = System.currentTimeMillis()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                conditioningBatches.forEach { batch ->
                    val remainingDays = ((batch.targetReadyAt - now) / 86_400_000L).toInt()
                    val isReady = batch.isCompleted || remainingDays <= 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.subtleSurface)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(batch.label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                                StatusPill(
                                    text = if (batch.isCompleted) "Ready" else if (isReady) "Target reached" else "${remainingDays}d left",
                                    color = if (isReady) primary else colors.warning
                                )
                            }
                            if (batch.amendmentNotes.isNotBlank()) {
                                Text(batch.amendmentNotes, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                        }
                        Row {
                            IconButton(onClick = { onToggleConditioningDone(batch) }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = "Mark ready",
                                    tint = if (batch.isCompleted) primary else colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteConditioningBatch(batch.id) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete batch", tint = colors.textMuted, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
