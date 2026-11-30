package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.WaterDrop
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FeedRecipeEntity
import com.example.data.model.FeedRecipeStepEntity
import com.example.data.model.GrowTentEntity
import com.example.data.model.ReservoirEntity
import com.example.data.model.VolumeUnit
import com.example.domain.GrowScienceMath
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReservoirBatchMixerCard(
    feedRecipes: List<FeedRecipeEntity>,
    stepsByRecipeId: Map<Long, List<FeedRecipeStepEntity>>,
    reservoirs: List<ReservoirEntity>,
    tents: List<GrowTentEntity>,
    volumeUnit: VolumeUnit,
    onCreateFeedRecipe: () -> Unit,
    onEditFeedRecipe: (FeedRecipeEntity, List<FeedRecipeStepEntity>) -> Unit,
    onDeleteFeedRecipe: (Long) -> Unit,
    onAddReservoir: () -> Unit,
    onCheckReservoirPh: (ReservoirEntity) -> Unit,
    onMarkReservoirFlushed: (ReservoirEntity) -> Unit,
    onLogReservoirToSpace: (ReservoirEntity) -> Unit,
    onDeleteReservoir: (Long) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val tentMap = remember(tents) { tents.associateBy { it.id } }
    val recipeMap = remember(feedRecipes) { feedRecipes.associateBy { it.id } }

    var selectedRecipeId by remember(feedRecipes) { mutableStateOf(feedRecipes.firstOrNull()?.id) }
    val selectedRecipe = feedRecipes.firstOrNull { it.id == selectedRecipeId } ?: feedRecipes.firstOrNull()
    val selectedSteps = selectedRecipe?.let { stepsByRecipeId[it.id].orEmpty() }.orEmpty()

    var batchVolText by remember(volumeUnit) {
        mutableStateOf(if (volumeUnit == VolumeUnit.LITERS) "47" else "12.4")
    }
    val checkedSteps = remember(selectedRecipe?.id, batchVolText) { mutableStateMapOf<Long, Boolean>() }

    val batchLiters = (batchVolText.toDoubleOrNull() ?: 0.0).let {
        if (volumeUnit == VolumeUnit.LITERS) it else GrowScienceMath.gallonsToLiters(it)
    }

    val presets = remember(volumeUnit) {
        if (volumeUnit == VolumeUnit.LITERS) {
            listOf("5" to "5 L", "10" to "10 L", "20" to "20 L", "47" to "47 L", "100" to "100 L")
        } else {
            listOf("1.3" to "1.3 gal", "2.6" to "2.6 gal", "5" to "5 gal", "12.4" to "12.4 gal", "25" to "25 gal")
        }
    }

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reservoir_batch_mixer_card")
    ) {
        // Section 1: Saved Feed Recipes & AutoPot Auto-Scaler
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
                Icon(Icons.Outlined.Science, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = "Reservoir & AutoPot Batch Mixer",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Ordered feed schedules, batch scaling & tank drift",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
            OutlinedButton(
                onClick = onCreateFeedRecipe,
                modifier = Modifier.testTag("new_feed_recipe_button")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Recipe")
            }
        }

        Spacer(Modifier.height(12.dp))

        if (feedRecipes.isEmpty()) {
            Text(
                text = "Create a multi-part feed recipe (e.g. Veg Base, Mid-Flower A+B) with ordered mixing notes to auto-scale for 5 L – 100 L batches.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                feedRecipes.forEach { r ->
                    FilterChip(
                        selected = selectedRecipe?.id == r.id,
                        onClick = { selectedRecipeId = r.id },
                        label = { Text("${r.name} · ${r.stageTag}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.16f),
                            selectedLabelColor = primary
                        )
                    )
                }
            }

            if (selectedRecipe != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Batch Volume (${volumeUnit.symbol})",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Row {
                        IconButton(
                            onClick = { onEditFeedRecipe(selectedRecipe, selectedSteps) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit recipe", tint = colors.textSecondary, modifier = Modifier.size(17.dp))
                        }
                        IconButton(
                            onClick = { onDeleteFeedRecipe(selectedRecipe.id) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete recipe", tint = colors.textMuted, modifier = Modifier.size(17.dp))
                        }
                    }
                }

                // Quick AutoPot / Big Batch Presets
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presets.forEach { (raw, label) ->
                        FilterChip(
                            selected = batchVolText == raw,
                            onClick = { batchVolText = raw },
                            label = { Text(label, fontFamily = JetBrainsMonoFamily) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary.copy(alpha = 0.16f),
                                selectedLabelColor = primary
                            )
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = batchVolText,
                    onValueChange = { batchVolText = it },
                    label = { Text("Target Batch Volume (${volumeUnit.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))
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
                        Text(
                            text = "Mixing Checklist (${selectedRecipe.unitMode.label})",
                            style = MaterialTheme.typography.labelLarge,
                            color = primary
                        )
                        val doneCount = selectedSteps.count { checkedSteps[it.id] == true }
                        Text(
                            text = "$doneCount/${selectedSteps.size} added",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                    selectedSteps.forEachIndexed { idx, step ->
                        val isDone = checkedSteps[step.id] == true
                        val totalDose = GrowScienceMath.scaleFeedStepDose(
                            step.dosePerUnit,
                            selectedRecipe.unitMode,
                            batchLiters
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { checkedSteps[step.id] = !isDone }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isDone) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                contentDescription = if (isDone) "Checked" else "Unchecked",
                                tint = if (isDone) primary else colors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${step.productName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isDone) colors.textMuted else colors.textPrimary,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                    fontWeight = FontWeight.Medium
                                )
                                if (step.mixNote.isNotBlank()) {
                                    Text(
                                        text = step.mixNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            Text(
                                text = String.format(Locale.US, "%.1f %s", totalDose, selectedRecipe.unitMode.doseUnit),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isDone) colors.textMuted else primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (selectedRecipe.notes.isNotBlank()) {
                        Text(
                            text = selectedRecipe.notes,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = colors.border)
        Spacer(Modifier.height(12.dp))

        // Section 2: Active Reservoirs Tracker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.Opacity, contentDescription = null, tint = colors.hydro, modifier = Modifier.size(17.dp))
                Text(
                    text = "Active Reservoirs",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            OutlinedButton(
                onClick = onAddReservoir,
                modifier = Modifier.testTag("add_reservoir_button")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Tank")
            }
        }

        Spacer(Modifier.height(10.dp))

        if (reservoirs.isEmpty()) {
            Text(
                text = "Track AutoPot or bottom-feed tanks: monitor daily pH drift, line-flush intervals, and log a tank mix across an entire Grow Space in one tap.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        } else {
            val now = System.currentTimeMillis()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                reservoirs.forEach { res ->
                    val tentName = res.tentId?.let { tentMap[it]?.name } ?: "Unassigned"
                    val recipeName = res.activeRecipeId?.let { recipeMap[it]?.name } ?: "Custom Mix"
                    val daysSinceFlush = ((now - res.lastFlushedAt).coerceAtLeast(0L) / 86_400_000L).toInt()
                    val daysUntilFlush = res.flushIntervalDays - daysSinceFlush
                    val flushDue = daysUntilFlush <= 0
                    val phDrift = if (res.initialPh != null && res.lastCheckedPh != null) {
                        res.lastCheckedPh - res.initialPh
                    } else null

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.subtleSurface)
                            .border(
                                1.dp,
                                if (flushDue) colors.warning.copy(alpha = 0.6f) else colors.border,
                                RoundedCornerShape(12.dp)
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
                                        text = res.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    StatusPill(
                                        text = res.waterSource.shortLabel,
                                        color = colors.hydro
                                    )
                                }
                                Text(
                                    text = "$tentName · $recipeName · ${GrowScienceMath.formatVolume(res.capacityLiters, volumeUnit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            IconButton(onClick = { onDeleteReservoir(res.id) }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete reservoir", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            res.initialPh?.let {
                                MinimalMetricPill(label = "Start pH", value = String.format(Locale.US, "%.2f", it))
                            }
                            res.lastCheckedPh?.let {
                                val driftText = phDrift?.let { d ->
                                    if (kotlin.math.abs(d) >= 0.05) {
                                        " (${if (d > 0) "+" else ""}${String.format(Locale.US, "%.2f", d)})"
                                    } else ""
                                }.orEmpty()
                                MinimalMetricPill(
                                    label = "Check pH",
                                    value = "${String.format(Locale.US, "%.2f", it)}$driftText"
                                )
                            }
                            res.initialEc?.let {
                                MinimalMetricPill(label = "EC", value = String.format(Locale.US, "%.2f", it))
                            }
                            StatusPill(
                                text = if (flushDue) "Line flush due" else "Flush in ${daysUntilFlush}d",
                                color = if (flushDue) colors.warning else primary
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(onClick = { onCheckReservoirPh(res) }) {
                                Text("pH Drift Check")
                            }
                            OutlinedButton(onClick = { onMarkReservoirFlushed(res) }) {
                                Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Flushed")
                            }
                            if (res.tentId != null) {
                                Button(
                                    onClick = { onLogReservoirToSpace(res) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Icon(Icons.Outlined.WaterDrop, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Log Mix to Space")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
