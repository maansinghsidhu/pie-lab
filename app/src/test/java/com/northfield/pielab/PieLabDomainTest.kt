package com.northfield.pielab

import com.northfield.pielab.domain.DoughFormulaSpec
import com.northfield.pielab.domain.ExportEngine
import com.northfield.pielab.domain.FlourBlendSolver
import com.northfield.pielab.domain.PanScaler
import com.northfield.pielab.domain.PanShape
import com.northfield.pielab.domain.PizzaStyle
import com.northfield.pielab.domain.YeastFermentationEngine
import com.northfield.pielab.domain.YeastType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class PieLabDomainTest {
    @Test
    fun roundAndRectangularPanScalingMatchGeometry() {
        val roundSpec =
            DoughFormulaSpec(
                panShape = PanShape.ROUND,
                diameterCm = 30.0,
                thicknessFactor = 0.45,
                ballCount = 4,
            )
        val roundCalc = PanScaler.calculate(roundSpec)
        val expectedArea = PI * 15.0 * 15.0
        assertEquals(expectedArea, roundCalc.panAreaCm2, 0.01)
        assertEquals(expectedArea * 0.45, roundCalc.ballWeightGrams.toDouble(), 1.0)
        assertEquals(roundCalc.ballWeightGrams * 4, roundCalc.totalDoughWeightGrams)

        val detroitSpec =
            PanScaler.forStyle(PizzaStyle.DETROIT).copy(
                panShape = PanShape.RECTANGULAR,
                lengthCm = 35.0,
                widthCm = 25.0,
                thicknessFactor = 0.72,
                ballCount = 2,
            )
        val detroitCalc = PanScaler.calculate(detroitSpec)
        assertEquals(875.0, detroitCalc.panAreaCm2, 0.01)
        assertEquals(630, detroitCalc.ballWeightGrams)
        assertEquals(1260, detroitCalc.totalDoughWeightGrams)
    }

    @Test
    fun bigaPrefermentConservesTotalFlourAndWater() {
        val spec =
            PanScaler.forStyle(PizzaStyle.ROMAN).copy(
                yeastType = YeastType.BIGA,
                ballCount = 3,
            )
        val calc = PanScaler.calculate(spec)
        assertTrue(calc.prefermentFlourGrams > 0)
        assertEquals(
            calc.totalFlourGrams,
            calc.prefermentFlourGrams + calc.finalMixFlourGrams,
        )
        assertEquals(
            calc.waterGrams,
            calc.prefermentWaterGrams + calc.finalMixWaterGrams,
        )
    }

    @Test
    fun linearWStrengthSolverComputesExactBlendAndClampsOutOfRange() {
        val result =
            FlourBlendSolver.solve(
                targetW = 290,
                totalFlourGrams = 1000,
                flourAId = "caputo_pizzeria",
                flourBId = "caputo_nuvola_super",
            )
        assertTrue(result.isTargetReachable)
        assertEquals(290, result.achievedW)
        assertEquals(500, result.flourAGrams)
        assertEquals(500, result.flourBGrams)
        assertEquals(1000, result.flourAGrams + result.flourBGrams)

        val clamped =
            FlourBlendSolver.solve(
                targetW = 450,
                totalFlourGrams = 800,
                flourAId = "caputo_pizzeria",
                flourBId = "caputo_nuvola_super",
            )
        assertFalse(clamped.isTargetReachable)
        assertEquals(320, clamped.achievedW)
        assertEquals(800, clamped.flourAGrams + clamped.flourBGrams)
    }

    @Test
    fun yeastDecayModelCompensatesForColdHoursTempAndYeastType() {
        val shortCold =
            YeastFermentationEngine.calculateYeastPct(
                DoughFormulaSpec(roomTempC = 22.0, roomHours = 4, coldHours = 6),
            )
        val longCold =
            YeastFermentationEngine.calculateYeastPct(
                DoughFormulaSpec(roomTempC = 22.0, roomHours = 4, coldHours = 48),
            )
        assertTrue("Longer cold ferment must need less yeast", longCold < shortCold)

        val warmRoom =
            YeastFermentationEngine.calculateYeastPct(
                DoughFormulaSpec(roomTempC = 28.0, roomHours = 6, coldHours = 24),
            )
        val coolRoom =
            YeastFermentationEngine.calculateYeastPct(
                DoughFormulaSpec(roomTempC = 18.0, roomHours = 6, coldHours = 24),
            )
        assertTrue("Warmer room bulk must require less yeast", warmRoom < coolRoom)

        val idy = YeastFermentationEngine.calculateYeastPct(DoughFormulaSpec(yeastType = YeastType.IDY))
        val fresh = YeastFermentationEngine.calculateYeastPct(DoughFormulaSpec(yeastType = YeastType.FRESH))
        assertEquals(idy * 3.0, fresh, 0.01)
    }

    @Test
    fun csvSanitizerEscapesFormulaInjectionPrefixes() {
        assertEquals("\"'=CMD()\"", ExportEngine.sanitizeCsvCell("=CMD()"))
        assertEquals("\"'+123\"", ExportEngine.sanitizeCsvCell("+123"))
        assertEquals("\"'-123\"", ExportEngine.sanitizeCsvCell("-123"))
        assertEquals("\"'@SUM(A1)\"", ExportEngine.sanitizeCsvCell("@SUM(A1)"))
        assertEquals("\"'\tbad\"", ExportEngine.sanitizeCsvCell("\tbad"))
        assertEquals("\"Normal \"\"Pie\"\"\"", ExportEngine.sanitizeCsvCell("Normal \"Pie\""))
    }
}
