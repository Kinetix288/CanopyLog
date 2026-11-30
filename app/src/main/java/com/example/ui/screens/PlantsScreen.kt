package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.GrowTentEntity
import com.example.data.model.PlantEntity
import com.example.domain.GrowScienceMath
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ObsidianCard
import com.example.ui.components.PhaseProgressStepper
import com.example.ui.components.StatusPill
import com.example.ui.components.accentColor
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import com.example.ui.viewmodel.CanopyUiState

@Composable
fun PlantsScreen(
    uiState: CanopyUiState,
    showArchived: Boolean,
    onShowArchivedChange: (Boolean) -> Unit,
    onSelectTentFilter: (Long?) -> Unit,
    onOpenPlantDetail: (Long) -> Unit,
    onAddPlantClick: () -> Unit,
    onAddTentClick: () -> Unit,
    onEditTentClick: (GrowTentEntity) -> Unit,
    onToggleArchive: (PlantEntity) -> Unit,
    onDeletePlant: (Long) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    var pendingDeletePlant by remember { mutableStateOf<PlantEntity?>(null) }

    val tentMap = remember(uiState.tents) { uiState.tents.associateBy { it.id } }
    val selectedTent = uiState.selectedTentFilterId?.let { tentMap[it] }

    val activeCount = remember(uiState.plants) { uiState.plants.count { !it.isArchived } }
    val archivedCount = remember(uiState.plants) { uiState.plants.count { it.isArchived } }

    val filteredPlants = remember(uiState.plants, uiState.selectedTentFilterId, showArchived) {
        uiState.plants
            .filter { it.isArchived == showArchived }
            .filter { uiState.selectedTentFilterId == null || it.tentId == uiState.selectedTentFilterId }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("plants_screen_list"),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Plants",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$activeCount active · $archivedCount archived · ${uiState.tents.size} spaces",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        if (!showArchived) {
                            OutlinedButton(
                                onClick = onAddPlantClick,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("add_plant_header_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Plant", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // Prominent Active / Archived Segmented Control
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.subtleSurface)
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val activeSelected = !showArchived
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (activeSelected) primary.copy(alpha = 0.16f) else colors.subtleSurface)
                                .clickable { onShowArchivedChange(false) }
                                .padding(vertical = 10.dp, horizontal = 10.dp)
                                .testTag("plants_tab_active"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Eco,
                                contentDescription = null,
                                tint = if (activeSelected) primary else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Active ($activeCount)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (activeSelected) primary else colors.textSecondary,
                                fontWeight = if (activeSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }

                        val archivedSelected = showArchived
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (archivedSelected) primary.copy(alpha = 0.16f) else colors.subtleSurface)
                                .clickable { onShowArchivedChange(true) }
                                .padding(vertical = 10.dp, horizontal = 10.dp)
                                .testTag("plants_tab_archived"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Archive,
                                contentDescription = null,
                                tint = if (archivedSelected) primary else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Archived ($archivedCount)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (archivedSelected) primary else colors.textSecondary,
                                fontWeight = if (archivedSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = uiState.selectedTentFilterId == null,
                            onClick = { onSelectTentFilter(null) },
                            label = { Text("All Spaces") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary.copy(alpha = 0.16f),
                                selectedLabelColor = primary
                            )
                        )
                    }
                    items(uiState.tents, key = { it.id }) { tent ->
                        FilterChip(
                            selected = uiState.selectedTentFilterId == tent.id,
                            onClick = { onSelectTentFilter(tent.id) },
                            label = { Text(tent.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary.copy(alpha = 0.16f),
                                selectedLabelColor = primary
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = onAddTentClick,
                            label = { Text("+ Space") },
                            modifier = Modifier.testTag("add_tent_chip")
                        )
                    }
                }
            }

            if (selectedTent != null) {
                item {
                    ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedTent.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "${selectedTent.dimensionsLabel} · ${selectedTent.lightWattage}W · ${selectedTent.lightSchedule} · ${selectedTent.defaultSubstrate.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { onEditTentClick(selectedTent) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit ${selectedTent.name}",
                                    tint = primary
                                )
                            }
                        }
                    }
                }
            }

            if (filteredPlants.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = if (showArchived) Icons.Outlined.Archive else Icons.Outlined.Eco,
                        title = if (showArchived) "No archived plants" else "No active plants yet",
                        subtitle = if (showArchived) {
                            "Archive completed harvests from any plant card or profile to store them here for reference."
                        } else {
                            "Tap New Plant below to start tracking a strain."
                        }
                    )
                }
            } else {
                items(filteredPlants, key = { it.id }) { plant ->
                    val age = GrowScienceMath.formatAge(plant.plantedAt)
                    val stageDays = GrowScienceMath.computeAgeDays(plant.phaseChangedAt)
                    val substrateDisplay = plant.customSubstrateLabel.ifBlank { plant.substrate.label }
                    val tentName = tentMap[plant.tentId]?.name ?: "Unassigned"

                    ObsidianCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("plant_row_${plant.id}"),
                        onClick = { onOpenPlantDetail(plant.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = plant.strainName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StatusPill(
                                        text = plant.currentPhase.shortLabel,
                                        color = plant.currentPhase.accentColor()
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = buildList {
                                        add(plant.name)
                                        if (plant.breeder.isNotBlank()) add(plant.breeder)
                                        add(plant.genetics.label)
                                        add(plant.photoperiodType.label)
                                    }.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!plant.isArchived) {
                                IconButton(
                                    onClick = { onToggleArchive(plant) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("archive_plant_${plant.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Archive,
                                        contentDescription = "Archive ${plant.strainName}",
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        PhaseProgressStepper(currentPhase = plant.currentPhase, compact = true)
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$tentName · $substrateDisplay",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = buildString {
                                    append("${age.compactLabel} (${stageDays}d in stage)")
                                    plant.expectedFloweringWeeks?.let { append(" · ${it}w") }
                                },
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }

                        if (plant.isArchived) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onToggleArchive(plant) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("restore_plant_${plant.id}"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Unarchive,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Restore", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { pendingDeletePlant = plant },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("delete_archived_plant_${plant.id}"),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.alert),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Delete", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeletePlant?.let { plant ->
        AlertDialog(
            onDismissRequest = { pendingDeletePlant = null },
            title = { Text("Delete ${plant.strainName}?") },
            text = {
                Text("This permanently deletes ${plant.name} and all its feeding, environment, care, photo, and harvest logs.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePlant(plant.id)
                        pendingDeletePlant = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.alert,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePlant = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
