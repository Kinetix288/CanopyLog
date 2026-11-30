package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CuringBatchEntity
import com.example.data.model.ExpenseCategory
import com.example.data.model.GrowExpenseEntity
import com.example.data.model.GrowTentEntity
import com.example.data.model.HarvestRecordEntity
import com.example.data.model.PlantEntity
import com.example.data.model.WeightUnit
import com.example.domain.GrowScienceMath
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import java.util.Locale

@Composable
fun LeafDoctorLaunchCard(
    onOpenLeafDoctor: () -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tools_leaf_doctor_card"),
        onClick = onOpenLeafDoctor
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.MedicalServices,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI Vision Doctor",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Telemetry-aware leaf diagnostics & trichome harvest window check",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            OutlinedButton(
                onClick = onOpenLeafDoctor,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Scan", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CuringBurpTrackerCard(
    batches: List<CuringBatchEntity>,
    onAddBatch: () -> Unit,
    onBurpBatch: (CuringBatchEntity) -> Unit,
    onMarkJarClosed: (CuringBatchEntity) -> Unit = {},
    onToggleComplete: (CuringBatchEntity) -> Unit,
    onDeleteBatch: (Long) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val now = System.currentTimeMillis()

    val sortedBatches = remember(batches, now) {
        batches.sortedWith(
            compareBy<CuringBatchEntity> { it.isCompleted }
                .thenBy { it.lastBurpedAt + it.burpIntervalHours * 3_600_000L }
        )
    }

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("curing_burp_tracker_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Drying & Curing Burp Tracker",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = "Jar hygrometer RH%, burp countdowns & 15m lid-close alerts",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            OutlinedButton(
                onClick = onAddBatch,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("new_curing_batch_button")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Jar", style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (sortedBatches.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.Air,
                title = "No curing batches active",
                subtitle = "Add a jar or drying rack to track RH%, daily burp intervals, and 15-min close alerts."
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                sortedBatches.forEach { batch ->
                    val intervalMs = batch.burpIntervalHours * 3_600_000L
                    val nextDueMs = batch.lastBurpedAt + intervalMs
                    val remainingMs = nextDueMs - now
                    val isDue = !batch.isCompleted && remainingMs <= 0L
                    val dayCount = GrowScienceMath.computeAgeDays(batch.startedAt, now).coerceAtLeast(1)
                    val openEnd = batch.openTimerEndAt
                    val hasOpenTimer = !batch.isCompleted && openEnd != null
                    val openRemainingMin = openEnd?.let { ((it - now) / 60_000L).toInt() }

                    val countdownText = when {
                        batch.isCompleted -> "Cure complete"
                        isDue -> "Burp due now"
                        remainingMs < 3_600_000L -> "Burp in ${(remainingMs / 60_000L).coerceAtLeast(1)}m"
                        else -> "Burp in ${(remainingMs / 3_600_000L)}h"
                    }

                    val rhColor = when (val rh = batch.currentHumidityPct) {
                        null -> colors.textMuted
                        in batch.targetMinHumidityPct..batch.targetMaxHumidityPct -> primary
                        else -> if (rh > batch.targetMaxHumidityPct + 3.0) colors.alert else colors.warning
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.subtleSurface)
                            .border(
                                width = 1.dp,
                                color = when {
                                    hasOpenTimer -> colors.alert.copy(alpha = 0.65f)
                                    isDue -> colors.warning.copy(alpha = 0.6f)
                                    else -> colors.border
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = batch.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    StatusPill(
                                        text = countdownText,
                                        color = when {
                                            batch.isCompleted -> primary
                                            isDue -> colors.warning
                                            else -> colors.hydro
                                        }
                                    )
                                }
                                Text(
                                    text = buildList {
                                        if (batch.strainName.isNotBlank()) add(batch.strainName)
                                        add("Day $dayCount")
                                        add("${batch.burpCount} burps")
                                        add("every ${batch.burpIntervalHours}h")
                                    }.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { onDeleteBatch(batch.id) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete ${batch.label}",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (hasOpenTimer) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.alert.copy(alpha = 0.12f))
                                    .border(1.dp, colors.alert.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if ((openRemainingMin ?: 0) <= 0) "Jar open · Close lid now!"
                                    else "Jar open · Close in ${openRemainingMin}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.alert,
                                    fontWeight = FontWeight.SemiBold
                                )
                                OutlinedButton(
                                    onClick = { onMarkJarClosed(batch) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("close_jar_${batch.id}")
                                ) {
                                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Jar Closed", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            batch.currentHumidityPct?.let { rh ->
                                StatusPill(
                                    text = "Jar ${rh.toInt()}% RH" + when {
                                        rh > batch.targetMaxHumidityPct + 3.0 -> " · Mold Risk"
                                        rh < batch.targetMinHumidityPct - 3.0 -> " · Dry"
                                        rh in batch.targetMinHumidityPct..batch.targetMaxHumidityPct -> " · Ideal"
                                        else -> ""
                                    },
                                    color = rhColor
                                )
                            }
                            StatusPill(
                                text = "Target ${batch.targetMinHumidityPct.toInt()}–${batch.targetMaxHumidityPct.toInt()}%",
                                color = colors.textMuted
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!batch.isCompleted) {
                                Button(
                                    onClick = { onBurpBatch(batch) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isDue) colors.warning else primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("burp_batch_${batch.id}")
                                ) {
                                    Icon(Icons.Outlined.Air, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Burp Now", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            OutlinedButton(
                                onClick = { onToggleComplete(batch) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(if (batch.isCompleted) 1f else 0.75f)
                            ) {
                                Icon(
                                    imageVector = if (batch.isCompleted) Icons.Outlined.Replay else Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (batch.isCompleted) "Reopen" else "Finish",
                                    style = MaterialTheme.typography.labelMedium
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
fun CostRoiTrackerCard(
    expenses: List<GrowExpenseEntity>,
    harvestRecords: List<HarvestRecordEntity>,
    tents: List<GrowTentEntity> = emptyList(),
    plants: List<PlantEntity> = emptyList(),
    weightUnit: WeightUnit,
    onAddExpense: () -> Unit,
    onDeleteExpense: (Long) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    var selectedTentFilterId by remember { mutableStateOf<Long?>(null) }

    val plantTentLookup = remember(plants) { plants.associate { it.id to it.tentId } }
    val filteredExpenses = remember(expenses, selectedTentFilterId, plantTentLookup) {
        if (selectedTentFilterId == null) expenses
        else expenses.filter { ex ->
            ex.tentId == selectedTentFilterId || (ex.plantId != null && plantTentLookup[ex.plantId] == selectedTentFilterId)
        }
    }
    val filteredHarvests = remember(harvestRecords, selectedTentFilterId, plantTentLookup) {
        if (selectedTentFilterId == null) harvestRecords
        else harvestRecords.filter { h -> plantTentLookup[h.plantId] == selectedTentFilterId }
    }

    val rawTotalSpend = remember(filteredExpenses) { filteredExpenses.sumOf { it.amount } }
    val amortizedSpend = remember(filteredExpenses) {
        filteredExpenses.sumOf { ex ->
            if (ex.isCapitalEquipment) ex.amount / ex.amortizeGrows.coerceAtLeast(1) else ex.amount
        }
    }
    val hasCapitalEquipment = remember(filteredExpenses) { filteredExpenses.any { it.isCapitalEquipment && it.amortizeGrows > 1 } }
    val totalDryGrams = remember(filteredHarvests) { filteredHarvests.sumOf { it.dryYieldGrams } }
    val displayYield = if (weightUnit == WeightUnit.GRAMS) {
        totalDryGrams
    } else {
        GrowScienceMath.gramsToOunces(totalDryGrams)
    }
    val costPerUnit = if (displayYield > 0.0 && amortizedSpend > 0.0) amortizedSpend / displayYield else null

    val categoryTotals = remember(filteredExpenses) {
        ExpenseCategory.entries
            .map { cat ->
                val sum = filteredExpenses.filter { it.category == cat }.sumOf { ex ->
                    if (ex.isCapitalEquipment) ex.amount / ex.amortizeGrows.coerceAtLeast(1) else ex.amount
                }
                cat to sum
            }
            .filter { it.second > 0.0 }
            .sortedByDescending { it.second }
    }

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cost_roi_tracker_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Grow Cost & Yield ROI",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = "Amortized gear, power, nutrients & cost per ${weightUnit.symbol}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            OutlinedButton(
                onClick = onAddExpense,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("new_expense_button")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Expense", style = MaterialTheme.typography.labelMedium)
            }
        }

        if (tents.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = selectedTentFilterId == null,
                    onClick = { selectedTentFilterId = null },
                    label = { Text("All Time") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = primary.copy(alpha = 0.16f),
                        selectedLabelColor = primary
                    )
                )
                tents.forEach { tent ->
                    FilterChip(
                        selected = selectedTentFilterId == tent.id,
                        onClick = { selectedTentFilterId = tent.id },
                        label = { Text(tent.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.16f),
                            selectedLabelColor = primary
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredExpenses.isEmpty() && totalDryGrams <= 0.0) {
            EmptyStateCard(
                icon = Icons.Outlined.AttachMoney,
                title = if (selectedTentFilterId == null) "No expenses logged yet" else "No expenses for this space",
                subtitle = "Log electricity, nutrients, or amortized gear to calculate cost per ${weightUnit.symbol} at harvest."
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MinimalMetricPill(
                    label = if (hasCapitalEquipment) "Run Spend (Amort.)" else "Total Spend",
                    value = String.format(Locale.US, "$%.2f", amortizedSpend)
                )
                if (hasCapitalEquipment) {
                    MinimalMetricPill(
                        label = "Total Outlay",
                        value = String.format(Locale.US, "$%.2f", rawTotalSpend)
                    )
                }
                MinimalMetricPill(
                    label = "Dry Yield",
                    value = if (displayYield > 0.0) {
                        String.format(Locale.US, "%.1f %s", displayYield, weightUnit.symbol)
                    } else "—"
                )
                MinimalMetricPill(
                    label = "Cost / ${weightUnit.symbol}",
                    value = costPerUnit?.let { String.format(Locale.US, "$%.2f", it) } ?: "—"
                )
            }

            if (categoryTotals.isNotEmpty() && amortizedSpend > 0.0) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    categoryTotals.forEach { (cat, amt) ->
                        val fraction = (amt / amortizedSpend).toFloat().coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat.label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                Text(
                                    text = String.format(Locale.US, "$%.2f (%.0f%%)", amt, fraction * 100f),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textPrimary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { fraction },
                                color = primary,
                                trackColor = colors.subtleSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }

            if (filteredExpenses.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Recent Expenses", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filteredExpenses.take(6).forEach { ex ->
                        val perGrow = if (ex.isCapitalEquipment) ex.amount / ex.amortizeGrows.coerceAtLeast(1) else ex.amount
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.subtleSurface)
                                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.description.ifBlank { ex.category.label },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append("${ex.category.label} · ${formatShortDate(ex.incurredAt)}")
                                        if (ex.isCapitalEquipment && ex.amortizeGrows > 1) {
                                            append(" · Amortized ÷${ex.amortizeGrows} ($${String.format(Locale.US, "%.2f", perGrow)}/run)")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = String.format(Locale.US, "$%.2f", ex.amount),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                IconButton(
                                    onClick = { onDeleteExpense(ex.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete expense",
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(16.dp)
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
