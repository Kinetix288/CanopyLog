package com.example.domain

import com.example.data.model.ConductivityScale
import com.example.data.model.GrowthPhase
import com.example.data.model.PhaseTargetOverrideEntity
import com.example.data.model.RangeStatus
import com.example.data.model.RecipeAdditive
import com.example.data.model.SubstrateType
import com.example.data.model.TempUnit
import com.example.data.model.UnitSystem
import com.example.data.model.VolumeUnit
import com.example.data.model.WeightUnit
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt

data class AgeBreakdown(
    val totalDays: Int,
    val weeks: Int,
    val remainingDays: Int
) {
    val compactLabel: String get() = "Day $totalDays · W$weeks"
    val shortCode: String get() = "D$totalDays · W${weeks}D$remainingDays"
}

data class ScaledAdditive(
    val name: String,
    val mlPerLiter: Double,
    val totalMl: Double
)

object GrowScienceMath {

    private const val MILLIS_PER_DAY = 86_400_000L

    fun calculateVpdKpa(
        airTempCelsius: Double,
        relativeHumidityPct: Double,
        leafOffsetCelsius: Double = -1.5
    ): Double {
        val clampedRh = relativeHumidityPct.coerceIn(1.0, 100.0)
        val leafTemp = airTempCelsius + leafOffsetCelsius
        val leafSvp = 0.61078 * exp((17.27 * leafTemp) / (leafTemp + 237.3))
        val airSvp = 0.61078 * exp((17.27 * airTempCelsius) / (airTempCelsius + 237.3))
        val airVp = airSvp * (clampedRh / 100.0)
        return max(0.0, leafSvp - airVp)
    }

    fun evaluateVpdStatus(
        vpdKpa: Double,
        phase: GrowthPhase,
        override: PhaseTargetOverrideEntity? = null
    ): RangeStatus {
        val min = override?.vpdMin ?: phase.vpdMin
        val max = override?.vpdMax ?: phase.vpdMax
        return when {
            vpdKpa < min -> RangeStatus.LOW
            vpdKpa > max -> RangeStatus.HIGH
            else -> RangeStatus.OPTIMAL
        }
    }

    fun evaluatePhStatus(
        ph: Double?,
        substrate: SubstrateType,
        override: PhaseTargetOverrideEntity? = null
    ): RangeStatus {
        if (ph == null) return RangeStatus.UNKNOWN
        val min = override?.phMin ?: substrate.phMin
        val max = override?.phMax ?: substrate.phMax
        return when {
            ph < min -> RangeStatus.LOW
            ph > max -> RangeStatus.HIGH
            else -> RangeStatus.OPTIMAL
        }
    }

    fun evaluateEcStatus(
        ec: Double?,
        phase: GrowthPhase,
        substrate: SubstrateType,
        override: PhaseTargetOverrideEntity? = null
    ): RangeStatus {
        if (ec == null) return RangeStatus.UNKNOWN
        val minEc = override?.ecMin ?: phase.ecMin
        val maxEc = override?.ecMax ?: (phase.ecMax * substrate.ecMaxMul)
        return when {
            ec < minEc -> RangeStatus.LOW
            ec > maxEc && maxEc > 0.0 -> RangeStatus.HIGH
            else -> RangeStatus.OPTIMAL
        }
    }

    fun calculateDli(ppfd: Int, lightHoursPerDay: Double): Double {
        return (ppfd.toDouble() * lightHoursPerDay * 3600.0) / 1_000_000.0
    }

    fun parseLightHours(schedule: String): Double {
        val firstPart = schedule.substringBefore("/").trim().toDoubleOrNull()
        return firstPart?.coerceIn(0.0, 24.0) ?: 18.0
    }

    fun computeAgeDays(startTimeMillis: Long, referenceMillis: Long = System.currentTimeMillis()): Int {
        val diff = (referenceMillis - startTimeMillis).coerceAtLeast(0L)
        return (diff / MILLIS_PER_DAY).toInt() + 1
    }

    fun formatAge(startTimeMillis: Long, referenceMillis: Long = System.currentTimeMillis()): AgeBreakdown {
        val days = computeAgeDays(startTimeMillis, referenceMillis)
        val weeks = ((days - 1) / 7) + 1
        val rem = (days - 1) % 7
        return AgeBreakdown(totalDays = days, weeks = weeks, remainingDays = rem)
    }

    fun gramsPerWatt(dryGrams: Double, lightWattage: Int): Double {
        if (lightWattage <= 0 || dryGrams <= 0.0) return 0.0
        return dryGrams / lightWattage.toDouble()
    }

    // Recipe JSON helpers & Reservoir Volume Scaling
    fun parseRecipeAdditives(json: String): List<RecipeAdditive> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                RecipeAdditive(
                    name = obj.optString("name", ""),
                    mlPerLiter = obj.optDouble("mlPerLiter", 0.0)
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun serializeRecipeAdditives(additives: List<RecipeAdditive>): String {
        val arr = JSONArray()
        additives.filter { it.name.isNotBlank() }.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("name", item.name.trim())
                    put("mlPerLiter", item.mlPerLiter)
                }
            )
        }
        return arr.toString()
    }

    fun scaleAdditivesForVolume(additives: List<RecipeAdditive>, totalLiters: Double): List<ScaledAdditive> {
        val safeVol = totalLiters.coerceAtLeast(0.0)
        return additives.map { a ->
            ScaledAdditive(
                name = a.name,
                mlPerLiter = a.mlPerLiter,
                totalMl = a.mlPerLiter * safeVol
            )
        }
    }

    fun formatScaledAdditivesSummary(
        scaled: List<ScaledAdditive>,
        phDirection: String,
        phDoseTotalMl: Double
    ): String {
        val parts = scaled.map {
            String.format(Locale.US, "%s %.1f ml", it.name, it.totalMl)
        }.toMutableList()
        if (phDoseTotalMl > 0.0) {
            parts += String.format(Locale.US, "%s %.1f ml", phDirection, phDoseTotalMl)
        }
        return parts.joinToString(", ")
    }

    // Conversions
    fun cToF(c: Double): Double = (c * 9.0 / 5.0) + 32.0
    fun fToC(f: Double): Double = (f - 32.0) * 5.0 / 9.0

    fun litersToGallons(l: Double): Double = l * 0.264172
    fun gallonsToLiters(gal: Double): Double = gal / 0.264172

    fun gramsToOunces(g: Double): Double = g * 0.035274
    fun ouncesToGrams(oz: Double): Double = oz / 0.035274

    fun cmToInches(cm: Double): Double = cm / 2.54
    fun inchesToCm(inches: Double): Double = inches * 2.54

    fun mlPerLiterToMlPerGal(mlPerL: Double): Double = mlPerL * 3.78541
    fun mlPerGalToMlPerLiter(mlPerGal: Double): Double = mlPerGal / 3.78541

    fun ecToDisplayValue(ec: Double, scale: ConductivityScale): Double = when (scale) {
        ConductivityScale.EC -> ec
        ConductivityScale.PPM_500 -> ec * 500.0
        ConductivityScale.PPM_700 -> ec * 700.0
    }

    fun displayValueToEc(value: Double, scale: ConductivityScale): Double = when (scale) {
        ConductivityScale.EC -> value
        ConductivityScale.PPM_500 -> value / 500.0
        ConductivityScale.PPM_700 -> value / 700.0
    }

    fun formatConductivity(ec: Double, scale: ConductivityScale): String = when (scale) {
        ConductivityScale.EC -> String.format(Locale.US, "%.2f EC", ec)
        ConductivityScale.PPM_500 -> "${(ec * 500.0).roundToInt()} ppm"
        ConductivityScale.PPM_700 -> "${(ec * 700.0).roundToInt()} ppm"
    }

    fun formatTemp(tempCelsius: Double, unit: TempUnit): String = when (unit) {
        TempUnit.CELSIUS -> String.format(Locale.US, "%.1f°C", tempCelsius)
        TempUnit.FAHRENHEIT -> String.format(Locale.US, "%.1f°F", cToF(tempCelsius))
    }

    fun formatVolume(liters: Double, unit: VolumeUnit): String = when (unit) {
        VolumeUnit.LITERS -> String.format(Locale.US, "%.2f L", liters)
        VolumeUnit.GALLONS -> String.format(Locale.US, "%.2f gal", litersToGallons(liters))
    }

    fun formatWeight(grams: Double, unit: WeightUnit): String = when (unit) {
        WeightUnit.GRAMS -> String.format(Locale.US, "%.1f g", grams)
        WeightUnit.OUNCES -> String.format(Locale.US, "%.2f oz", gramsToOunces(grams))
    }

    fun formatDistance(cm: Double, volumeUnit: VolumeUnit): String = when (volumeUnit) {
        VolumeUnit.LITERS -> "${cm.roundToInt()} cm"
        VolumeUnit.GALLONS -> String.format(Locale.US, "%.1f in", cmToInches(cm))
    }

    // Backwards-compatible overloads
    fun formatTemp(tempCelsius: Double, units: UnitSystem): String =
        formatTemp(tempCelsius, if (units == UnitSystem.METRIC) TempUnit.CELSIUS else TempUnit.FAHRENHEIT)

    fun formatVolume(liters: Double, units: UnitSystem): String =
        formatVolume(liters, if (units == UnitSystem.METRIC) VolumeUnit.LITERS else VolumeUnit.GALLONS)

    // --- Runoff Delta Alerts ---
    data class RunoffAlert(
        val title: String,
        val detail: String,
        val isSevere: Boolean
    )

    fun evaluateRunoffAlerts(
        inputPh: Double?,
        runoffPh: Double?,
        inputEc: Double?,
        runoffEc: Double?
    ): List<RunoffAlert> {
        val alerts = mutableListOf<RunoffAlert>()
        if (inputEc != null && runoffEc != null) {
            val deltaEc = runoffEc - inputEc
            if (deltaEc > 0.4) {
                alerts += RunoffAlert(
                    title = "Salt buildup (+${String.format(Locale.US, "%.2f", deltaEc)} EC)",
                    detail = "Runoff EC exceeds inflow by >0.4 mS/cm. Consider increasing runoff % or light flush.",
                    isSevere = deltaEc > 0.8
                )
            } else if (deltaEc < -0.5) {
                alerts += RunoffAlert(
                    title = "Hungry root zone (${String.format(Locale.US, "%.2f", deltaEc)} EC)",
                    detail = "Plant is consuming more salts than supplied; feed strength can step up slightly.",
                    isSevere = false
                )
            }
        }
        if (inputPh != null && runoffPh != null) {
            val deltaPh = runoffPh - inputPh
            if (deltaPh < -0.5) {
                alerts += RunoffAlert(
                    title = "Substrate acidification (${String.format(Locale.US, "%.2f", deltaPh)} pH)",
                    detail = "Runoff pH dropped >0.5 below inflow—watch for salt accumulation or root stress.",
                    isSevere = deltaPh < -0.8
                )
            } else if (deltaPh > 0.5) {
                alerts += RunoffAlert(
                    title = "Root-zone pH rise (+${String.format(Locale.US, "%.2f", deltaPh)} pH)",
                    detail = "Runoff pH climbed >0.5 above inflow.",
                    isSevere = false
                )
            }
        }
        return alerts
    }

    // --- Wet-to-Dry Retention % ---
    fun wetToDryRetentionPct(wetGrams: Double, dryGrams: Double): Double? {
        if (wetGrams <= 0.0 || dryGrams <= 0.0) return null
        return ((dryGrams / wetGrams) * 100.0).coerceIn(0.0, 100.0)
    }

    // --- pH Stock Dilution & Adjustment Calculations ---
    data class LiquidDilutionResult(
        val concentrateMl: Double,
        val waterMl: Double,
        val isValid: Boolean
    )

    fun calculateLiquidDilution(
        concentratePct: Double,
        desiredWorkingPct: Double,
        targetBottleMl: Double
    ): LiquidDilutionResult {
        if (concentratePct <= 0.0 || desiredWorkingPct <= 0.0 || desiredWorkingPct >= concentratePct || targetBottleMl <= 0.0) {
            return LiquidDilutionResult(0.0, 0.0, false)
        }
        val v1 = (desiredWorkingPct * targetBottleMl) / concentratePct
        val water = (targetBottleMl - v1).coerceAtLeast(0.0)
        return LiquidDilutionResult(concentrateMl = v1, waterMl = water, isValid = true)
    }

    data class DryStockResult(
        val dryGrams: Double,
        val waterMl: Double,
        val isValid: Boolean
    )

    fun calculateDryChemicalStock(
        targetPctWv: Double,
        targetBottleMl: Double
    ): DryStockResult {
        if (targetPctWv <= 0.0 || targetPctWv > 50.0 || targetBottleMl <= 0.0) {
            return DryStockResult(0.0, 0.0, false)
        }
        val grams = (targetPctWv / 100.0) * targetBottleMl
        return DryStockResult(dryGrams = grams, waterMl = targetBottleMl, isValid = true)
    }

    /**
     * Computes rolling average mL per 10 L per 0.1 pH shift for each (WaterSource, PhDirection).
     */
    fun computePhDosingAverages(
        logs: List<com.example.data.model.PhDosingLogEntity>
    ): Map<Pair<com.example.data.model.WaterSource, com.example.data.model.PhDirection>, Double> {
        val grouped = logs.groupBy { it.waterSource to it.direction }
        return grouped.mapNotNull { (key, entries) ->
            val normalizedRates = entries.mapNotNull { log ->
                val shift = kotlin.math.abs(log.endPh - log.startPh)
                if (shift < 0.05 || log.volumeLiters <= 0.0 || log.doseMl <= 0.0) {
                    null
                } else {
                    // Normalize to 10 L and 0.1 pH shift
                    (log.doseMl / log.volumeLiters) * 10.0 * (0.1 / shift)
                }
            }
            if (normalizedRates.isEmpty()) null else key to normalizedRates.average()
        }.toMap()
    }

    fun estimateSafePhDoseMl(
        mlPer10LPer01Ph: Double,
        targetVolumeLiters: Double,
        desiredDeltaPh: Double,
        isRoWater: Boolean
    ): Double {
        if (mlPer10LPer01Ph <= 0.0 || targetVolumeLiters <= 0.0 || desiredDeltaPh <= 0.0) return 0.0
        val raw = mlPer10LPer01Ph * (targetVolumeLiters / 10.0) * (desiredDeltaPh / 0.1)
        // Conservative 80% starting dose for unbuffered RO water so growers never overshoot
        return if (isRoWater) raw * 0.80 else raw * 0.90
    }

    // --- Feed Recipe Step Scaling ---
    fun scaleFeedStepDose(
        dosePerUnit: Double,
        unitMode: com.example.data.model.RecipeUnitMode,
        batchVolumeLiters: Double
    ): Double {
        val safeL = batchVolumeLiters.coerceAtLeast(0.0)
        return when (unitMode) {
            com.example.data.model.RecipeUnitMode.ML_PER_L -> dosePerUnit * safeL
            com.example.data.model.RecipeUnitMode.G_PER_L -> dosePerUnit * safeL
            com.example.data.model.RecipeUnitMode.ML_PER_GAL -> dosePerUnit * litersToGallons(safeL)
        }
    }

    // --- Substrate Mix & Volume Helpers ---
    fun raisedBedVolumeLiters(lengthCm: Double, widthCm: Double, depthCm: Double): Double {
        if (lengthCm <= 0.0 || widthCm <= 0.0 || depthCm <= 0.0) return 0.0
        return (lengthCm * widthCm * depthCm) / 1000.0
    }

    fun parseSubstrateComponents(json: String): List<com.example.data.model.SubstrateComponent> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                com.example.data.model.SubstrateComponent(
                    name = obj.optString("name", ""),
                    percent = obj.optDouble("percent", 0.0)
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun serializeSubstrateComponents(items: List<com.example.data.model.SubstrateComponent>): String {
        val arr = JSONArray()
        items.filter { it.name.isNotBlank() }.forEach { c ->
            arr.put(JSONObject().apply {
                put("name", c.name.trim())
                put("percent", c.percent)
            })
        }
        return arr.toString()
    }

    fun parseSubstrateAmendments(json: String): List<com.example.data.model.SubstrateAmendment> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                com.example.data.model.SubstrateAmendment(
                    name = obj.optString("name", ""),
                    amountPerLiter = obj.optDouble("amountPerLiter", 0.0),
                    unitLabel = obj.optString("unitLabel", "g/L")
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun serializeSubstrateAmendments(items: List<com.example.data.model.SubstrateAmendment>): String {
        val arr = JSONArray()
        items.filter { it.name.isNotBlank() }.forEach { a ->
            arr.put(JSONObject().apply {
                put("name", a.name.trim())
                put("amountPerLiter", a.amountPerLiter)
                put("unitLabel", a.unitLabel)
            })
        }
        return arr.toString()
    }

    // --- DLI Non-CO2 Target Guidance ---
    fun dliTargetRange(phase: GrowthPhase): Pair<Double, Double> = when (phase) {
        GrowthPhase.GERMINATION, GrowthPhase.SEEDLING -> 12.0 to 18.0
        GrowthPhase.VEGETATIVE -> 25.0 to 38.0
        GrowthPhase.PRE_FLOWER -> 32.0 to 42.0
        GrowthPhase.FLOWERING -> 35.0 to 45.0
        GrowthPhase.FLUSHING -> 28.0 to 38.0
        GrowthPhase.DRYING, GrowthPhase.CURING -> 0.0 to 0.0
    }

    fun evaluateDliStatus(dli: Double, phase: GrowthPhase): RangeStatus {
        val (min, max) = dliTargetRange(phase)
        if (max <= 0.0) return RangeStatus.UNKNOWN
        return when {
            dli < min -> RangeStatus.LOW
            dli > max -> RangeStatus.HIGH
            else -> RangeStatus.OPTIMAL
        }
    }
}
