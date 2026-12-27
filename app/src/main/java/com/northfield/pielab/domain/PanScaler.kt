package com.northfield.pielab.domain

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure-Kotlin pan-area dough ball scaler and baker's percentage solver.
 */
object PanScaler {
    private const val MIN_DIAMETER_CM = 15.0
    private const val MAX_DIAMETER_CM = 55.0
    private const val MIN_EDGE_CM = 15.0
    private const val MAX_EDGE_CM = 60.0
    private const val MIN_THICKNESS = 0.32
    private const val MAX_THICKNESS = 0.90
    private const val MIN_BALLS = 1
    private const val MAX_BALLS = 24
    private const val PREFERMENT_FLOUR_SHARE = 0.30

    fun presetSpec(presetKey: String): DoughFormulaSpec =
        when (presetKey) {
            "DETROIT_PAN" -> forStyle(PizzaStyle.DETROIT).copy(name = "Detroit Deep Pan", ballCount = 2)
            "NY_SAMEDAY" ->
                forStyle(PizzaStyle.NEW_YORK).copy(
                    name = "Same-Day NY Slice",
                    roomHours = 6,
                    coldHours = 0,
                    ballCount = 4,
                )
            else -> forStyle(PizzaStyle.NEAPOLITAN).copy(name = "Neapolitan 24h", ballCount = 4)
        }

    fun forStyle(style: PizzaStyle): DoughFormulaSpec =
        DoughFormulaSpec(
            name = "${style.name.lowercase().replaceFirstChar { it.uppercase() }} Bench",
            style = style,
            panShape = style.defaultPanShape,
            diameterCm = style.defaultDiameterCm,
            lengthCm = style.defaultLengthCm,
            widthCm = style.defaultWidthCm,
            thicknessFactor = style.defaultThicknessFactor,
            hydrationPct = style.defaultHydrationPct,
            saltPct = style.defaultSaltPct,
            oilPct = style.defaultOilPct,
            sugarPct = style.defaultSugarPct,
            targetW = style.defaultTargetW,
            roomHours = style.defaultRoomHours,
            coldHours = style.defaultColdHours,
        )

    fun computePanAreaCm2(spec: DoughFormulaSpec): Double =
        when (spec.panShape) {
            PanShape.ROUND -> {
                val r = spec.diameterCm.coerceIn(MIN_DIAMETER_CM, MAX_DIAMETER_CM) / 2.0
                PI * r.pow(2.0)
            }
            PanShape.RECTANGULAR -> {
                val l = spec.lengthCm.coerceIn(MIN_EDGE_CM, MAX_EDGE_CM)
                val w = spec.widthCm.coerceIn(MIN_EDGE_CM, MAX_EDGE_CM)
                l * w
            }
        }

    fun classifyCrustProfile(thicknessFactor: Double): CrustProfile =
        when {
            thicknessFactor < 0.41 -> CrustProfile.ULTRA_THIN
            thicknessFactor < 0.48 -> CrustProfile.NEAPOLITAN_CORNICIONE
            thicknessFactor < 0.56 -> CrustProfile.NY_FOLD
            thicknessFactor < 0.67 -> CrustProfile.ROMAN_TEGLIA
            else -> CrustProfile.DETROIT_PAN
        }

    fun calculate(
        spec: DoughFormulaSpec,
        availableFlours: List<FlourItem> = FlourBlendSolver.defaultFlours,
    ): DoughCalculationResult {
        val clampedThickness = spec.thicknessFactor.coerceIn(MIN_THICKNESS, MAX_THICKNESS)
        val clampedBalls = spec.ballCount.coerceIn(MIN_BALLS, MAX_BALLS)
        val areaCm2 = computePanAreaCm2(spec)
        val ballWeightG = (areaCm2 * clampedThickness).roundToInt().coerceIn(80, 2500)
        val totalDoughG = ballWeightG * clampedBalls

        val hydration = spec.hydrationPct.coerceIn(50.0, 90.0)
        val salt = spec.saltPct.coerceIn(1.5, 3.8)
        val oil = spec.oilPct.coerceIn(0.0, 8.0)
        val sugar = spec.sugarPct.coerceIn(0.0, 4.0)

        val preliminaryYeastPct = YeastFermentationEngine.calculateYeastPct(spec)
        val totalBakersPct = 100.0 + hydration + salt + oil + sugar + preliminaryYeastPct

        val totalFlourG = (totalDoughG * 100.0 / totalBakersPct).roundToInt().coerceAtLeast(1)
        val waterG = (totalFlourG * hydration / 100.0).roundToInt()
        val saltG = ((totalFlourG * salt / 100.0) * 10.0).roundToInt() / 10.0
        val oilG = ((totalFlourG * oil / 100.0) * 10.0).roundToInt() / 10.0
        val sugarG = ((totalFlourG * sugar / 100.0) * 10.0).roundToInt() / 10.0
        val yeastG = YeastFermentationEngine.calculateYeastGrams(totalFlourG, preliminaryYeastPct)

        val (prefFlour, prefWater) = computePrefermentSplit(spec.yeastType, totalFlourG, waterG)
        val finalFlour = (totalFlourG - prefFlour).coerceAtLeast(0)
        val finalWater = (waterG - prefWater).coerceAtLeast(0)

        val blend =
            FlourBlendSolver.solve(
                targetW = spec.targetW,
                totalFlourGrams = totalFlourG,
                flourAId = spec.flourAId,
                flourBId = spec.flourBId,
                pantry = availableFlours,
            )

        val curve = YeastFermentationEngine.generateCurve(spec, totalFlourG)
        val schedule = YeastFermentationEngine.buildSchedule(spec, prefFlour > 0)

        return DoughCalculationResult(
            panAreaCm2 = areaCm2,
            ballWeightGrams = ballWeightG,
            totalDoughWeightGrams = totalDoughG,
            totalFlourGrams = totalFlourG,
            waterGrams = waterG,
            saltGrams = saltG,
            oilGrams = oilG,
            sugarGrams = sugarG,
            yeastPct = preliminaryYeastPct,
            yeastGrams = yeastG,
            prefermentFlourGrams = prefFlour,
            prefermentWaterGrams = prefWater,
            finalMixFlourGrams = finalFlour,
            finalMixWaterGrams = finalWater,
            crustProfile = classifyCrustProfile(clampedThickness),
            blendResult = blend,
            fermentCurve = curve,
            scheduleSteps = schedule,
        )
    }

    private fun computePrefermentSplit(
        yeastType: YeastType,
        totalFlourG: Int,
        totalWaterG: Int,
    ): Pair<Int, Int> {
        if (!yeastType.isPreferment) return 0 to 0
        val prefFlour = (totalFlourG * PREFERMENT_FLOUR_SHARE).roundToInt().coerceAtLeast(1)
        val prefWater =
            (prefFlour * yeastType.prefermentHydrationRatio)
                .roundToInt()
                .coerceAtMost(totalWaterG)
        return prefFlour to prefWater
    }
}
