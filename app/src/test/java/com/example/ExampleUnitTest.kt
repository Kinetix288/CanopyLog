package com.example

import com.example.data.model.ConductivityScale
import com.example.data.model.GrowthPhase
import com.example.data.model.PhDirection
import com.example.data.model.PhDosingLogEntity
import com.example.data.model.PhaseTargetOverrideEntity
import com.example.data.model.RangeStatus
import com.example.data.model.RecipeAdditive
import com.example.data.model.RecipeUnitMode
import com.example.data.model.SubstrateType
import com.example.data.model.WaterSource
import com.example.domain.GrowScienceMath
import com.example.domain.QuietHoursEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `vpd math computes optimal vegetative kPa`() {
        val vpd = GrowScienceMath.calculateVpdKpa(
            airTempCelsius = 25.0,
            relativeHumidityPct = 60.0,
            leafOffsetCelsius = -1.5
        )
        assertTrue("Expected VPD around 0.99 kPa, got $vpd", vpd in 0.85..1.15)
        assertEquals(RangeStatus.OPTIMAL, GrowScienceMath.evaluateVpdStatus(vpd, GrowthPhase.VEGETATIVE))
    }

    @Test
    fun `substrate ph validation flags out-of-range coco vs soil`() {
        assertEquals(RangeStatus.OPTIMAL, GrowScienceMath.evaluatePhStatus(5.9, SubstrateType.COCO_COIR))
        assertEquals(RangeStatus.LOW, GrowScienceMath.evaluatePhStatus(5.9, SubstrateType.SOIL))
        assertEquals(RangeStatus.HIGH, GrowScienceMath.evaluatePhStatus(6.8, SubstrateType.HYDRO))
    }

    @Test
    fun `custom phase override takes precedence over default ranges`() {
        val override = PhaseTargetOverrideEntity(
            phase = GrowthPhase.FLOWERING,
            phMin = 5.7,
            phMax = 6.1,
            ecMin = 1.8,
            ecMax = 2.2,
            vpdMin = 1.3,
            vpdMax = 1.5
        )
        assertEquals(RangeStatus.HIGH, GrowScienceMath.evaluatePhStatus(6.3, SubstrateType.COCO_COIR, override))
        assertEquals(RangeStatus.LOW, GrowScienceMath.evaluateEcStatus(1.6, GrowthPhase.FLOWERING, SubstrateType.COCO_COIR, override))
        assertEquals(RangeStatus.OPTIMAL, GrowScienceMath.evaluateVpdStatus(1.4, GrowthPhase.FLOWERING, override))
    }

    @Test
    fun `reservoir recipe scaler computes exact ml totals`() {
        val additives = listOf(
            RecipeAdditive("Base A", 2.5),
            RecipeAdditive("CalMag", 1.0)
        )
        val scaled = GrowScienceMath.scaleAdditivesForVolume(additives, totalLiters = 12.0)
        assertEquals(2, scaled.size)
        assertEquals(30.0, scaled[0].totalMl, 0.001)
        assertEquals(12.0, scaled[1].totalMl, 0.001)
    }

    @Test
    fun `conductivity scale converts between EC, PPM 500, and PPM 700`() {
        assertEquals(1.6, GrowScienceMath.ecToDisplayValue(1.6, ConductivityScale.EC), 0.001)
        assertEquals(800.0, GrowScienceMath.ecToDisplayValue(1.6, ConductivityScale.PPM_500), 0.001)
        assertEquals(1120.0, GrowScienceMath.ecToDisplayValue(1.6, ConductivityScale.PPM_700), 0.001)
        assertEquals(1.6, GrowScienceMath.displayValueToEc(800.0, ConductivityScale.PPM_500), 0.001)
        assertEquals(1.6, GrowScienceMath.displayValueToEc(1120.0, ConductivityScale.PPM_700), 0.001)
    }

    @Test
    fun `dli calculation scales accurately with ppfd and photoperiod`() {
        val dli = GrowScienceMath.calculateDli(ppfd = 600, lightHoursPerDay = 18.0)
        assertEquals(38.88, dli, 0.05)
        assertEquals(RangeStatus.OPTIMAL, GrowScienceMath.evaluateDliStatus(36.0, GrowthPhase.VEGETATIVE))
        assertEquals(RangeStatus.HIGH, GrowScienceMath.evaluateDliStatus(50.0, GrowthPhase.FLOWERING))
    }

    @Test
    fun `quiet hours evaluator handles overnight range crossing midnight`() {
        val start = 22 * 60 // 22:00
        val end = 7 * 60    // 07:00
        assertTrue(QuietHoursEvaluator.isInQuietHours(23 * 60 + 30, start, end))
        assertTrue(QuietHoursEvaluator.isInQuietHours(2 * 60 + 15, start, end))
        assertFalse(QuietHoursEvaluator.isInQuietHours(14 * 60, start, end))
        assertFalse(QuietHoursEvaluator.isInQuietHours(7 * 60, start, end))
    }

    @Test
    fun `runoff delta alerts flag salt buildup and substrate acidification`() {
        val alerts = GrowScienceMath.evaluateRunoffAlerts(
            inputPh = 6.0,
            runoffPh = 5.3,
            inputEc = 1.6,
            runoffEc = 2.3
        )
        assertEquals(2, alerts.size)
        assertTrue(alerts.any { it.title.contains("Salt buildup") })
        assertTrue(alerts.any { it.title.contains("acidification") })

        val clean = GrowScienceMath.evaluateRunoffAlerts(6.0, 5.9, 1.6, 1.8)
        assertTrue(clean.isEmpty())
    }

    @Test
    fun `wet to dry retention percentage calculates accurately`() {
        val retention = GrowScienceMath.wetToDryRetentionPct(wetGrams = 400.0, dryGrams = 92.0)
        assertNotNull(retention)
        assertEquals(23.0, retention!!, 0.01)
    }

    @Test
    fun `liquid dilution and dry chemical stock calculations follow exact chemistry`() {
        val liquid = GrowScienceMath.calculateLiquidDilution(
            concentratePct = 75.0,
            desiredWorkingPct = 15.0,
            targetBottleMl = 500.0
        )
        assertTrue(liquid.isValid)
        assertEquals(100.0, liquid.concentrateMl, 0.01)
        assertEquals(400.0, liquid.waterMl, 0.01)

        val dry = GrowScienceMath.calculateDryChemicalStock(targetPctWv = 5.0, targetBottleMl = 500.0)
        assertTrue(dry.isValid)
        assertEquals(25.0, dry.dryGrams, 0.01)
    }

    @Test
    fun `ph dosing averages normalize to ml per 10L per 0_1 pH shift and scale safely`() {
        val logs = listOf(
            PhDosingLogEntity(
                waterSource = WaterSource.RO,
                direction = PhDirection.DOWN,
                stockLabel = "10% Phosphoric",
                volumeLiters = 20.0,
                startPh = 6.8,
                endPh = 5.8, // 1.0 pH shift (10 x 0.1)
                doseMl = 4.0 // 4mL / 20L * 10L * (0.1/1.0) = 0.2 mL per 10L per 0.1 pH
            )
        )
        val averages = GrowScienceMath.computePhDosingAverages(logs)
        val rate = averages[WaterSource.RO to PhDirection.DOWN]
        assertNotNull(rate)
        assertEquals(0.2, rate!!, 0.001)

        // Safe estimate for 10L shifting 0.5 pH on RO water (80% conservative factor): 0.2 * 1 * 5 * 0.8 = 0.8 mL
        val safeMl = GrowScienceMath.estimateSafePhDoseMl(rate, targetVolumeLiters = 10.0, desiredDeltaPh = 0.5, isRoWater = true)
        assertEquals(0.8, safeMl, 0.001)
    }

    @Test
    fun `autopot feed step scaling and raised bed volume math work across units`() {
        assertEquals(94.0, GrowScienceMath.scaleFeedStepDose(2.0, RecipeUnitMode.ML_PER_L, 47.0), 0.01)
        assertEquals(432.0, GrowScienceMath.raisedBedVolumeLiters(120.0, 120.0, 30.0), 0.01)
    }
}
