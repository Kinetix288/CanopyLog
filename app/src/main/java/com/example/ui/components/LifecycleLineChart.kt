package com.example.ui.components

import android.content.Context
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.EnvironmentLogEntity
import com.example.data.model.FeedingLogEntity
import com.example.data.model.PhaseTargetOverrideEntity
import com.example.data.model.PlantEntity
import com.example.domain.GrowScienceMath
import com.example.ui.theme.LocalCanopyColors
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.utils.MPPointF
import java.util.Locale

private class ThemedChartMarkerView(
    context: Context,
    bgColor: Int,
    textColor: Int
) : MarkerView(context, android.R.layout.simple_list_item_1) {
    private val textView: TextView = findViewById(android.R.id.text1)

    init {
        setBackgroundColor(bgColor)
        setPadding(18, 10, 18, 10)
        textView.setTextColor(textColor)
        textView.textSize = 11.5f
    }

    override fun refreshContent(e: Entry?, highlight: Highlight?) {
        if (e != null) {
            val day = e.x.toInt()
            val label = (e.data as? String) ?: "Value"
            textView.text = String.format(Locale.US, "Day %d · %s: %.2f", day, label, e.y)
        }
        super.refreshContent(e, highlight)
    }

    override fun getOffset(): MPPointF = MPPointF(-(width / 2f), -height.toFloat() - 12f)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifecycleTelemetryChart(
    plant: PlantEntity,
    environmentLogs: List<EnvironmentLogEntity>,
    feedingLogs: List<FeedingLogEntity>,
    phaseOverride: PhaseTargetOverrideEntity? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val hydro = colors.hydro
    val warning = colors.warning

    var showVpd by remember { mutableStateOf(true) }
    var showPh by remember { mutableStateOf(true) }
    var showEc by remember { mutableStateOf(true) }

    val vpdEntries = remember(plant.id, environmentLogs) {
        environmentLogs
            .sortedBy { it.loggedAt }
            .map { log ->
                val day = GrowScienceMath.computeAgeDays(plant.plantedAt, log.loggedAt).toFloat()
                Entry(day, log.vpdKpa.toFloat(), "VPD (kPa)")
            }
    }

    val phEntries = remember(plant.id, feedingLogs) {
        feedingLogs
            .filter { it.inputPh != null }
            .sortedBy { it.loggedAt }
            .map { log ->
                val day = GrowScienceMath.computeAgeDays(plant.plantedAt, log.loggedAt).toFloat()
                Entry(day, log.inputPh!!.toFloat(), "pH")
            }
    }

    val ecEntries = remember(plant.id, feedingLogs) {
        feedingLogs
            .filter { it.inputEc != null }
            .sortedBy { it.loggedAt }
            .map { log ->
                val day = GrowScienceMath.computeAgeDays(plant.plantedAt, log.loggedAt).toFloat()
                Entry(day, log.inputEc!!.toFloat(), "EC")
            }
    }

    ObsidianCard(modifier = modifier.fillMaxWidth()) {
        Column {
            Text(
                text = "Lifecycle Trends",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = "VPD & EC (left) · Input pH (right)",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = showVpd,
                onClick = { showVpd = !showVpd },
                label = { Text("VPD", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("chart_toggle_vpd"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = primary.copy(alpha = 0.16f),
                    selectedLabelColor = primary
                )
            )
            FilterChip(
                selected = showPh,
                onClick = { showPh = !showPh },
                label = { Text("pH", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("chart_toggle_ph"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = warning.copy(alpha = 0.16f),
                    selectedLabelColor = warning
                )
            )
            FilterChip(
                selected = showEc,
                onClick = { showEc = !showEc },
                label = { Text("EC", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("chart_toggle_ec"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = hydro.copy(alpha = 0.16f),
                    selectedLabelColor = hydro
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val hasAnyData = (showVpd && vpdEntries.isNotEmpty()) ||
            (showPh && phEntries.isNotEmpty()) ||
            (showEc && ecEntries.isNotEmpty())

        if (!hasAnyData) {
            EmptyStateCard(
                icon = Icons.Outlined.ShowChart,
                title = "No telemetry yet",
                subtitle = "Log climate or feeding readings to plot lifecycle curves."
            )
        } else {
            val gridColorInt = colors.border.toArgb()
            val textColorInt = colors.textSecondary.toArgb()
            val primaryTextInt = colors.textPrimary.toArgb()
            val bgColorInt = colors.subtleSurface.toArgb()
            val cardBgInt = colors.cardSurface.toArgb()
            val vpdColorInt = primary.toArgb()
            val phColorInt = warning.toArgb()
            val ecColorInt = hydro.toArgb()
            val mutedInt = colors.textMuted.toArgb()

            val targetVpdMin = (phaseOverride?.vpdMin ?: plant.currentPhase.vpdMin).toFloat()
            val targetVpdMax = (phaseOverride?.vpdMax ?: plant.currentPhase.vpdMax).toFloat()

            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
                    .testTag("lifecycle_mp_line_chart"),
                factory = { ctx ->
                    LineChart(ctx).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.MATCH_PARENT
                        )
                        description.isEnabled = false
                        setTouchEnabled(true)
                        isDragEnabled = true
                        setScaleEnabled(true)
                        setPinchZoom(true)
                        setDrawGridBackground(false)
                        setExtraOffsets(8f, 10f, 8f, 10f)

                        xAxis.apply {
                            position = XAxis.XAxisPosition.BOTTOM
                            textSize = 10.5f
                            setDrawGridLines(true)
                            granularity = 1f
                            valueFormatter = object : ValueFormatter() {
                                override fun getFormattedValue(value: Float): String = "D${value.toInt()}"
                            }
                        }

                        axisLeft.apply {
                            textSize = 10.5f
                            axisMinimum = 0f
                            axisMaximum = 3.0f
                            setDrawGridLines(true)
                            valueFormatter = object : ValueFormatter() {
                                override fun getFormattedValue(value: Float): String =
                                    String.format(Locale.US, "%.1f", value)
                            }
                        }

                        axisRight.apply {
                            isEnabled = true
                            textSize = 10.5f
                            axisMinimum = 4.5f
                            axisMaximum = 8.0f
                            setDrawGridLines(false)
                            valueFormatter = object : ValueFormatter() {
                                override fun getFormattedValue(value: Float): String =
                                    String.format(Locale.US, "%.1f", value)
                            }
                        }

                        legend.apply {
                            isEnabled = true
                            textSize = 11f
                            form = Legend.LegendForm.LINE
                            verticalAlignment = Legend.LegendVerticalAlignment.TOP
                            horizontalAlignment = Legend.LegendHorizontalAlignment.LEFT
                            isWordWrapEnabled = true
                        }
                    }
                },
                update = { chart ->
                    chart.setBackgroundColor(bgColorInt)
                    chart.marker = ThemedChartMarkerView(chart.context, cardBgInt, primaryTextInt)
                    chart.xAxis.textColor = textColorInt
                    chart.xAxis.gridColor = gridColorInt
                    chart.xAxis.axisLineColor = gridColorInt
                    chart.axisLeft.textColor = textColorInt
                    chart.axisLeft.gridColor = gridColorInt
                    chart.axisLeft.axisLineColor = gridColorInt
                    chart.axisRight.textColor = phColorInt
                    chart.axisRight.axisLineColor = gridColorInt
                    chart.legend.textColor = primaryTextInt

                    val dataSets = mutableListOf<LineDataSet>()

                    if (showVpd && vpdEntries.isNotEmpty()) {
                        dataSets += LineDataSet(vpdEntries, "VPD (kPa)").apply {
                            axisDependency = YAxis.AxisDependency.LEFT
                            color = vpdColorInt
                            setCircleColor(vpdColorInt)
                            circleHoleColor = bgColorInt
                            lineWidth = 2.2f
                            circleRadius = 3.6f
                            setDrawValues(false)
                            mode = LineDataSet.Mode.CUBIC_BEZIER
                            highLightColor = vpdColorInt
                            setDrawFilled(true)
                            fillColor = vpdColorInt
                            fillAlpha = 28
                        }
                    }

                    if (showEc && ecEntries.isNotEmpty()) {
                        dataSets += LineDataSet(ecEntries, "EC (mS/cm)").apply {
                            axisDependency = YAxis.AxisDependency.LEFT
                            color = ecColorInt
                            setCircleColor(ecColorInt)
                            circleHoleColor = bgColorInt
                            lineWidth = 2.0f
                            circleRadius = 3.4f
                            setDrawValues(false)
                            mode = LineDataSet.Mode.LINEAR
                            highLightColor = ecColorInt
                        }
                    }

                    if (showPh && phEntries.isNotEmpty()) {
                        dataSets += LineDataSet(phEntries, "Input pH").apply {
                            axisDependency = YAxis.AxisDependency.RIGHT
                            color = phColorInt
                            setCircleColor(phColorInt)
                            circleHoleColor = bgColorInt
                            lineWidth = 2.0f
                            circleRadius = 3.4f
                            setDrawValues(false)
                            mode = LineDataSet.Mode.LINEAR
                            highLightColor = phColorInt
                        }
                    }

                    chart.axisLeft.removeAllLimitLines()
                    if (showVpd) {
                        val minLine = LimitLine(targetVpdMin, "Min").apply {
                            lineWidth = 1f
                            lineColor = vpdColorInt
                            enableDashedLine(10f, 8f, 0f)
                            textColor = mutedInt
                            textSize = 9f
                        }
                        val maxLine = LimitLine(targetVpdMax, "Max").apply {
                            lineWidth = 1f
                            lineColor = vpdColorInt
                            enableDashedLine(10f, 8f, 0f)
                            textColor = mutedInt
                            textSize = 9f
                        }
                        chart.axisLeft.addLimitLine(minLine)
                        chart.axisLeft.addLimitLine(maxLine)
                    }

                    chart.axisRight.isEnabled = showPh && phEntries.isNotEmpty()
                    chart.data = LineData(dataSets.toList())
                    chart.invalidate()
                }
            )
        }
    }
}
