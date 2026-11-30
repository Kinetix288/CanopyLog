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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.model.CuringBatchEntity
import com.example.data.model.ExpenseCategory
import com.example.data.model.GrowTentEntity
import com.example.data.model.PlantEntity
import com.example.domain.GrowScienceMath
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CuringBatchSheet(
    plants: List<PlantEntity>,
    initialPlantId: Long? = null,
    initialLabel: String = "",
    initialStrain: String = "",
    onDismiss: () -> Unit,
    onSave: (
        plantId: Long?,
        label: String,
        strainName: String,
        burpIntervalHours: Int,
        initialHumidityPct: Double?,
        targetMinRh: Double,
        targetMaxRh: Double,
        startedAt: Long,
        notes: String
    ) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedPlantId by remember(initialPlantId) { mutableStateOf(initialPlantId) }
    var label by remember(initialLabel) { mutableStateOf(initialLabel) }
    var strainName by remember(initialStrain) { mutableStateOf(initialStrain) }
    var burpIntervalText by remember { mutableStateOf("24") }
    var daysAgoStarted by remember { mutableIntStateOf(0) }
    var humidityText by remember { mutableStateOf("62") }
    var targetMinText by remember { mutableStateOf("58") }
    var targetMaxText by remember { mutableStateOf("62") }
    var notes by remember { mutableStateOf("") }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "New Drying / Curing Batch",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )

            if (plants.isNotEmpty()) {
                Text("Link to Plant (optional)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedPlantId == null,
                        onClick = { selectedPlantId = null },
                        label = { Text("Standalone") }
                    )
                    plants.take(8).forEach { plant ->
                        FilterChip(
                            selected = selectedPlantId == plant.id,
                            onClick = {
                                selectedPlantId = plant.id
                                if (strainName.isBlank()) strainName = plant.strainName
                                if (label.isBlank()) label = "${plant.name} Jar #1"
                            },
                            label = { Text("${plant.name} · ${plant.strainName}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary.copy(alpha = 0.16f),
                                selectedLabelColor = primary
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Jar / Batch Label") },
                placeholder = { Text("e.g. Mason Jar #1 or Dry Tent Rack A") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("curing_label_input")
            )

            OutlinedTextField(
                value = strainName,
                onValueChange = { strainName = it },
                label = { Text("Strain Name (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Burp Interval (hours)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(12, 24, 48).forEach { hrs ->
                    FilterChip(
                        selected = burpIntervalText == hrs.toString(),
                        onClick = { burpIntervalText = hrs.toString() },
                        label = { Text("${hrs}h") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.16f),
                            selectedLabelColor = primary
                        )
                    )
                }
                OutlinedTextField(
                    value = burpIntervalText,
                    onValueChange = { burpIntervalText = it.filter(Char::isDigit) },
                    label = { Text("Custom h") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Cure Start Date", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to "Today", 1 to "1d ago", 2 to "2d ago", 3 to "3d ago", 7 to "1w ago").forEach { (d, text) ->
                    FilterChip(
                        selected = daysAgoStarted == d,
                        onClick = { daysAgoStarted = d },
                        label = { Text(text) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.16f),
                            selectedLabelColor = primary
                        )
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = humidityText,
                    onValueChange = { humidityText = it },
                    label = { Text("Current RH%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetMinText,
                    onValueChange = { targetMinText = it },
                    label = { Text("Min RH%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetMaxText,
                    onValueChange = { targetMaxText = it },
                    label = { Text("Max RH%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Aroma / Cure Notes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val minRh = targetMinText.toDoubleOrNull() ?: 58.0
                    val maxRh = (targetMaxText.toDoubleOrNull() ?: 62.0).coerceAtLeast(minRh)
                    val intervalHrs = (burpIntervalText.toIntOrNull() ?: 24).coerceIn(4, 168)
                    val startedAt = System.currentTimeMillis() - daysAgoStarted * 86_400_000L
                    onSave(
                        selectedPlantId,
                        label.ifBlank { "Curing Jar #1" },
                        strainName,
                        intervalHrs,
                        humidityText.toDoubleOrNull(),
                        minRh,
                        maxRh,
                        startedAt,
                        notes
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_curing_batch_button")
            ) {
                Text("Start Tracking Batch", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun BurpJarDialog(
    batch: CuringBatchEntity,
    onDismiss: () -> Unit,
    onConfirmBurp: (humidityPct: Double?, start15MinCloseTimer: Boolean) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    var rhText by remember(batch) {
        mutableStateOf(batch.currentHumidityPct?.let { String.format(Locale.US, "%.0f", it) } ?: "62")
    }
    var start15MinTimer by remember(batch) { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Burp ${batch.label}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Log fresh air exchange and optional hygrometer reading (target ${batch.targetMinHumidityPct.toInt()}–${batch.targetMaxHumidityPct.toInt()}% RH).",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = rhText,
                    onValueChange = { rhText = it },
                    label = { Text("Current Jar RH%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("burp_rh_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = start15MinTimer,
                        onCheckedChange = { start15MinTimer = it },
                        modifier = Modifier.testTag("burp_15m_timer_checkbox")
                    )
                    Column {
                        Text(
                            text = "15-min Jar Open — Close Reminder",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Sends a local alert in 15 min so jars don't over-dry",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmBurp(rhText.toDoubleOrNull(), start15MinTimer)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("confirm_burp_button")
            ) {
                Text("Log Burp")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddExpenseSheet(
    tents: List<GrowTentEntity>,
    plants: List<PlantEntity>,
    onDismiss: () -> Unit,
    onSave: (
        plantId: Long?,
        tentId: Long?,
        category: ExpenseCategory,
        amount: Double,
        description: String,
        isCapitalEquipment: Boolean,
        amortizeGrows: Int
    ) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var category by remember { mutableStateOf(ExpenseCategory.NUTRIENTS) }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedTentId by remember { mutableStateOf<Long?>(null) }
    var selectedPlantId by remember { mutableStateOf<Long?>(null) }
    var isCapitalEquipment by remember { mutableStateOf(false) }
    var amortizeGrowsText by remember { mutableStateOf("4") }

    // Built-in electricity power cost estimator
    var showPowerEstimator by remember { mutableStateOf(false) }
    var wattsText by remember { mutableStateOf((tents.firstOrNull()?.lightWattage ?: 480).toString()) }
    var hoursText by remember {
        val defaultHrs = tents.firstOrNull()?.let { GrowScienceMath.parseLightHours(it.lightSchedule) } ?: 18.0
        mutableStateOf(defaultHrs.toInt().toString())
    }
    var daysText by remember { mutableStateOf("30") }
    var rateText by remember { mutableStateOf("0.18") }

    val estWatts = wattsText.toDoubleOrNull() ?: 0.0
    val estHours = hoursText.toDoubleOrNull() ?: 0.0
    val estDays = daysText.toDoubleOrNull() ?: 0.0
    val estRate = rateText.toDoubleOrNull() ?: 0.0
    val estKwh = (estWatts / 1000.0) * estHours * estDays
    val estCost = estKwh * estRate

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Log Grow Expense",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                FilterChip(
                    selected = showPowerEstimator,
                    onClick = { showPowerEstimator = !showPowerEstimator },
                    leadingIcon = { Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Power Calc") }
                )
            }

            if (showPowerEstimator) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.subtleSurface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Electricity Cost Estimator",
                        style = MaterialTheme.typography.labelLarge,
                        color = primary
                    )
                    if (tents.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tents.forEach { tent ->
                                FilterChip(
                                    selected = selectedTentId == tent.id,
                                    onClick = {
                                        selectedTentId = tent.id
                                        wattsText = tent.lightWattage.toString()
                                        hoursText = GrowScienceMath.parseLightHours(tent.lightSchedule).toInt().toString()
                                    },
                                    label = { Text("${tent.name} (${tent.lightWattage}W)") }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wattsText,
                            onValueChange = { wattsText = it },
                            label = { Text("Watts") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = hoursText,
                            onValueChange = { hoursText = it },
                            label = { Text("Hrs/day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = daysText,
                            onValueChange = { daysText = it },
                            label = { Text("Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = rateText,
                            onValueChange = { rateText = it },
                            label = { Text("Rate / kWh") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f kWh · $%.2f", estKwh, estCost),
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        OutlinedButton(
                            onClick = {
                                category = ExpenseCategory.ELECTRICITY
                                amountText = String.format(Locale.US, "%.2f", estCost)
                                description = "${estWatts.toInt()}W · ${estHours.toInt()}h/d × ${estDays.toInt()}d (${String.format(Locale.US, "%.0f", estKwh)} kWh)"
                                showPowerEstimator = false
                            },
                            enabled = estCost > 0.0
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }

            Text("Category", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            if (cat == ExpenseCategory.EQUIPMENT) isCapitalEquipment = true
                        },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.16f),
                            selectedLabelColor = primary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount ($)") },
                placeholder = { Text("0.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                placeholder = { Text("e.g. Base A+B Nutrients, LED Fixture, Coco bricks") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Equipment Amortization toggle
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.subtleSurface)
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Capital Equipment Amortization",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Spread lights, tents, or fans across multiple grows",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = isCapitalEquipment,
                        onCheckedChange = { isCapitalEquipment = it },
                        modifier = Modifier.testTag("expense_amortize_switch")
                    )
                }
                if (isCapitalEquipment) {
                    val parsedAmt = amountText.toDoubleOrNull() ?: 0.0
                    val growsCount = (amortizeGrowsText.toIntOrNull() ?: 1).coerceIn(1, 50)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = amortizeGrowsText,
                            onValueChange = { amortizeGrowsText = it.filter(Char::isDigit) },
                            label = { Text("Spread over (grows)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (parsedAmt > 0.0) {
                            MinimalMetricPill(
                                label = "Per Grow",
                                value = String.format(Locale.US, "$%.2f", parsedAmt / growsCount)
                            )
                        }
                    }
                }
            }

            if (tents.isNotEmpty()) {
                Text("Grow Space (optional)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedTentId == null,
                        onClick = { selectedTentId = null },
                        label = { Text("All Spaces") }
                    )
                    tents.forEach { t ->
                        FilterChip(
                            selected = selectedTentId == t.id,
                            onClick = { selectedTentId = t.id },
                            label = { Text(t.name) }
                        )
                    }
                }
            }

            if (plants.isNotEmpty()) {
                Text("Link to Plant (optional)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedPlantId == null,
                        onClick = { selectedPlantId = null },
                        label = { Text("All / General") }
                    )
                    plants.filter { !it.isArchived }.take(6).forEach { p ->
                        FilterChip(
                            selected = selectedPlantId == p.id,
                            onClick = { selectedPlantId = p.id },
                            label = { Text(p.name) }
                        )
                    }
                }
            }

            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    if (parsedAmount > 0.0) {
                        val amort = if (isCapitalEquipment) (amortizeGrowsText.toIntOrNull() ?: 4).coerceIn(1, 50) else 1
                        onSave(selectedPlantId, selectedTentId, category, parsedAmount, description, isCapitalEquipment, amort)
                        onDismiss()
                    }
                },
                enabled = parsedAmount > 0.0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_expense_button")
            ) {
                Text("Save Expense", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
