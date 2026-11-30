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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EnvironmentLogEntity
import com.example.data.model.GrowTentEntity
import com.example.data.model.GrowthPhase
import com.example.data.model.PhaseTargetOverrideEntity
import com.example.data.model.TempUnit
import com.example.domain.GrowScienceMath
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VpdHeatmapAndDliCard(
    tents: List<GrowTentEntity>,
    environmentLogs: List<EnvironmentLogEntity>,
    phaseOverrides: Map<GrowthPhase, PhaseTargetOverrideEntity>,
    tempUnit: TempUnit,
    leafTempOffsetCelsius: Double,
    onLeafOffsetChange: (Double) -> Unit,
    onLogEnvironment: (tempC: Double, rhPct: Double, ppfd: Int, schedule: String) -> Unit
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    var selectedTentId by remember(tents) { mutableStateOf(tents.firstOrNull()?.id) }
    val selectedTent = tents.firstOrNull { it.id == selectedTentId }
    val latestEnv = remember(environmentLogs, selectedTentId) {
        if (selectedTentId != null) {
            environmentLogs.firstOrNull { it.tentId == selectedTentId } ?: environmentLogs.firstOrNull()
        } else {
            environmentLogs.firstOrNull()
        }
    }

    var tempCelsius by remember { mutableFloatStateOf((latestEnv?.tempCelsius ?: 25.0).toFloat().coerceIn(18f, 32f)) }
    var rhPct by remember { mutableFloatStateOf((latestEnv?.humidityPct ?: 58.0).toFloat().coerceIn(35f, 80f)) }
    var leafOffset by remember(leafTempOffsetCelsius) { mutableFloatStateOf(leafTempOffsetCelsius.toFloat().coerceIn(-4f, 0f)) }
    var selectedPhase by remember { mutableStateOf(GrowthPhase.VEGETATIVE) }

    // DLI State synced with selected Grow Space schedule
    var ppfdInput by remember { mutableFloatStateOf((latestEnv?.ppfd ?: 650).toFloat().coerceIn(100f, 1400f)) }
    var lightHours by remember(selectedTent?.lightSchedule) {
        val defaultHrs = selectedTent?.let { GrowScienceMath.parseLightHours(it.lightSchedule) } ?: 18.0
        mutableFloatStateOf(defaultHrs.toFloat().coerceIn(10f, 24f))
    }

    val vpdOverride = phaseOverrides[selectedPhase]
    val liveVpd = GrowScienceMath.calculateVpdKpa(tempCelsius.toDouble(), rhPct.toDouble(), leafOffset.toDouble())
    val vpdStatus = GrowScienceMath.evaluateVpdStatus(liveVpd, selectedPhase, vpdOverride)
    val dli = GrowScienceMath.calculateDli(ppfdInput.toInt(), lightHours.toDouble())
    val dliStatus = GrowScienceMath.evaluateDliStatus(dli, selectedPhase)
    val (dliMin, dliMax) = GrowScienceMath.dliTargetRange(selectedPhase)

    // Compact Matrix Axes: 6 Temp rows × 6 RH% cols
    val tempRows = remember { listOf(20, 22, 24, 26, 28, 30) }
    val rhCols = remember { listOf(40, 50, 55, 60, 65, 75) }

    // Find closest cell to latest logged environment reading for the live crosshair
    val liveCrosshair = remember(latestEnv) {
        if (latestEnv == null) null
        else {
            val closestRow = tempRows.minByOrNull { abs(it - latestEnv.tempCelsius) }
            val closestCol = rhCols.minByOrNull { abs(it - latestEnv.humidityPct) }
            if (closestRow != null && closestCol != null) closestRow to closestCol else null
        }
    }

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vpd_heatmap_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "VPD Heatmap & DLI Helper",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Tap any cell to inspect · crosshair shows live space reading",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            StatusPill(
                text = String.format(Locale.US, "%.2f kPa", liveVpd),
                color = vpdStatus.toColor()
            )
        }

        if (tents.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tents.forEach { tent ->
                    FilterChip(
                        selected = selectedTentId == tent.id,
                        onClick = { selectedTentId = tent.id },
                        label = { Text("${tent.name} (${tent.lightSchedule})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.16f),
                            selectedLabelColor = primary
                        )
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Stage Target Selector
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                GrowthPhase.SEEDLING to "Prop 0.4–0.8",
                GrowthPhase.VEGETATIVE to "Veg 0.8–1.2",
                GrowthPhase.FLOWERING to "Flower 1.2–1.6"
            ).forEach { (phase, label) ->
                FilterChip(
                    selected = selectedPhase == phase,
                    onClick = { selectedPhase = phase },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = primary.copy(alpha = 0.16f),
                        selectedLabelColor = primary
                    )
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Leaf Temperature Offset Slider (-4°C to 0°C, default -2°C)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Leaf Temp Offset", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Text(
                text = String.format(Locale.US, "%.1f°C", leafOffset),
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelMedium,
                color = primary
            )
        }
        Slider(
            value = leafOffset,
            onValueChange = { leafOffset = it },
            onValueChangeFinished = { onLeafOffsetChange(leafOffset.toDouble()) },
            valueRange = -4.0f..0.0f,
            steps = 7
        )

        // Interactive VPD Matrix
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.subtleSurface)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Header Row (RH%)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (tempUnit == TempUnit.CELSIUS) "°C\\RH" else "°F\\RH",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = colors.textMuted,
                    modifier = Modifier.width(38.dp)
                )
                rhCols.forEach { rh ->
                    Text(
                        text = "$rh%",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            tempRows.forEach { tC ->
                val tLabel = if (tempUnit == TempUnit.CELSIUS) {
                    "${tC}°"
                } else {
                    "${GrowScienceMath.cToF(tC.toDouble()).toInt()}°"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tLabel,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.width(38.dp)
                    )
                    rhCols.forEach { rh ->
                        val cellVpd = GrowScienceMath.calculateVpdKpa(tC.toDouble(), rh.toDouble(), leafOffset.toDouble())
                        val isTargetZone = cellVpd in (vpdOverride?.vpdMin ?: selectedPhase.vpdMin)..(vpdOverride?.vpdMax ?: selectedPhase.vpdMax)
                        val isLive = liveCrosshair?.first == tC && liveCrosshair.second == rh
                        val isSelected = abs(tempCelsius - tC) <= 1f && abs(rhPct - rh) <= 3f

                        val cellColor = when {
                            isTargetZone -> primary.copy(alpha = 0.28f)
                            cellVpd < 0.4 -> colors.hydro.copy(alpha = 0.22f)
                            cellVpd in 0.4..0.8 -> colors.hydro.copy(alpha = 0.14f)
                            cellVpd in 0.8..1.2 -> primary.copy(alpha = 0.14f)
                            cellVpd in 1.2..1.6 -> colors.warning.copy(alpha = 0.16f)
                            else -> colors.alert.copy(alpha = 0.24f)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(cellColor)
                                .border(
                                    width = if (isLive) 2.dp else if (isSelected) 1.5.dp else 0.5.dp,
                                    color = when {
                                        isLive -> colors.alert
                                        isSelected -> colors.textPrimary
                                        else -> colors.border.copy(alpha = 0.5f)
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    tempCelsius = tC.toFloat()
                                    rhPct = rh.toFloat()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f", cellVpd),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = if (isLive || isTargetZone) FontWeight.Bold else FontWeight.Normal,
                                color = if (isLive) colors.textPrimary else colors.textSecondary
                            )
                        }
                    }
                }
            }

            if (latestEnv != null) {
                Text(
                    text = "Live crosshair (${selectedTent?.name ?: "Latest"}): ${GrowScienceMath.formatTemp(latestEnv.tempCelsius, tempUnit)} · ${latestEnv.humidityPct.toInt()}% RH · ${String.format(Locale.US, "%.2f kPa", latestEnv.vpdKpa)}",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Fine Sliders for exact Temp & RH
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Air Temp", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Text(
                GrowScienceMath.formatTemp(tempCelsius.toDouble(), tempUnit),
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary
            )
        }
        Slider(value = tempCelsius, onValueChange = { tempCelsius = it }, valueRange = 16f..34f)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Relative Humidity", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Text(
                "${rhPct.toInt()}%",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary
            )
        }
        Slider(value = rhPct, onValueChange = { rhPct = it }, valueRange = 25f..85f)

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = colors.border)
        Spacer(Modifier.height(10.dp))

        // DLI Photoperiod Helper
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.WbSunny, contentDescription = null, tint = colors.warning, modifier = Modifier.size(16.dp))
                Text("DLI Photoperiod Helper", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            }
            StatusPill(
                text = String.format(Locale.US, "%.1f mol/m²/d", dli),
                color = dliStatus.toColor()
            )
        }

        if (dliMax > 0.0) {
            Text(
                text = "Non-CO₂ ${selectedPhase.label} target: ${dliMin.toInt()}–${dliMax.toInt()} mol/m²/d",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Canopy PPFD", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text("${ppfdInput.toInt()} µmol/m²/s", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
        }
        Slider(value = ppfdInput, onValueChange = { ppfdInput = it }, valueRange = 100f..1400f)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Photoperiod", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text("${lightHours.toInt()}h on / ${(24 - lightHours.toInt())}h off", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
        }
        Slider(value = lightHours, onValueChange = { lightHours = it }, valueRange = 10f..24f, steps = 13)

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val hrsOn = lightHours.toInt().coerceIn(1, 24)
                val schedule = "$hrsOn/${(24 - hrsOn).coerceAtLeast(0)}"
                onLogEnvironment(tempCelsius.toDouble(), rhPct.toDouble(), ppfdInput.toInt(), schedule)
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tools_log_environment_button")
        ) {
            Icon(Icons.Outlined.Thermostat, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Log Environment Reading", fontWeight = FontWeight.SemiBold)
        }
    }
}
