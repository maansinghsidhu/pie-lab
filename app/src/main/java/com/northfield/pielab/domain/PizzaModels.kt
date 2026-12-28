package com.northfield.pielab.domain

import kotlinx.serialization.Serializable

enum class AppTier {
    FREE,
    PRO,
}

enum class PizzaStyle(
    val defaultHydrationPct: Double,
    val defaultSaltPct: Double,
    val defaultOilPct: Double,
    val defaultSugarPct: Double,
    val defaultTargetW: Int,
    val defaultPanShape: PanShape,
    val defaultDiameterCm: Double,
    val defaultLengthCm: Double,
    val defaultWidthCm: Double,
    val defaultThicknessFactor: Double,
    val defaultRoomHours: Int,
    val defaultColdHours: Int,
    val recommendedHydrationRange: ClosedFloatingPointRange<Double>,
    val recommendedWRange: IntRange,
) {
    NEAPOLITAN(
        defaultHydrationPct = 62.0,
        defaultSaltPct = 2.8,
        defaultOilPct = 0.0,
        defaultSugarPct = 0.0,
        defaultTargetW = 280,
        defaultPanShape = PanShape.ROUND,
        defaultDiameterCm = 30.0,
        defaultLengthCm = 30.0,
        defaultWidthCm = 30.0,
        defaultThicknessFactor = 0.45,
        defaultRoomHours = 4,
        defaultColdHours = 24,
        recommendedHydrationRange = 58.0..68.0,
        recommendedWRange = 250..310,
    ),
    NEW_YORK(
        defaultHydrationPct = 63.0,
        defaultSaltPct = 2.3,
        defaultOilPct = 2.5,
        defaultSugarPct = 1.5,
        defaultTargetW = 300,
        defaultPanShape = PanShape.ROUND,
        defaultDiameterCm = 40.0,
        defaultLengthCm = 35.0,
        defaultWidthCm = 35.0,
        defaultThicknessFactor = 0.50,
        defaultRoomHours = 2,
        defaultColdHours = 48,
        recommendedHydrationRange = 59.0..66.0,
        recommendedWRange = 280..330,
    ),
    DETROIT(
        defaultHydrationPct = 72.0,
        defaultSaltPct = 2.4,
        defaultOilPct = 3.0,
        defaultSugarPct = 1.0,
        defaultTargetW = 310,
        defaultPanShape = PanShape.RECTANGULAR,
        defaultDiameterCm = 32.0,
        defaultLengthCm = 35.0,
        defaultWidthCm = 25.0,
        defaultThicknessFactor = 0.72,
        defaultRoomHours = 3,
        defaultColdHours = 18,
        recommendedHydrationRange = 68.0..76.0,
        recommendedWRange = 290..350,
    ),
    ROMAN(
        defaultHydrationPct = 78.0,
        defaultSaltPct = 2.5,
        defaultOilPct = 3.5,
        defaultSugarPct = 0.5,
        defaultTargetW = 330,
        defaultPanShape = PanShape.RECTANGULAR,
        defaultDiameterCm = 32.0,
        defaultLengthCm = 40.0,
        defaultWidthCm = 30.0,
        defaultThicknessFactor = 0.62,
        defaultRoomHours = 2,
        defaultColdHours = 48,
        recommendedHydrationRange = 74.0..85.0,
        recommendedWRange = 310..380,
    ),
}

enum class PanShape {
    ROUND,
    RECTANGULAR,
}

enum class YeastType(
    val conversionFromIdy: Double,
    val isPreferment: Boolean,
    val prefermentHydrationRatio: Double,
) {
    IDY(conversionFromIdy = 1.0, isPreferment = false, prefermentHydrationRatio = 0.0),
    ADY(conversionFromIdy = 1.25, isPreferment = false, prefermentHydrationRatio = 0.0),
    FRESH(conversionFromIdy = 3.0, isPreferment = false, prefermentHydrationRatio = 0.0),
    BIGA(conversionFromIdy = 0.65, isPreferment = true, prefermentHydrationRatio = 0.50),
    POOLISH(conversionFromIdy = 0.55, isPreferment = true, prefermentHydrationRatio = 1.00),
}

enum class CrustProfile {
    ULTRA_THIN,
    NEAPOLITAN_CORNICIONE,
    NY_FOLD,
    ROMAN_TEGLIA,
    DETROIT_PAN,
}

@Serializable
data class DoughFormulaSpec(
    val id: String = "active",
    val name: String = "House Neapolitan 24h",
    val style: PizzaStyle = PizzaStyle.NEAPOLITAN,
    val panShape: PanShape = PizzaStyle.NEAPOLITAN.defaultPanShape,
    val diameterCm: Double = PizzaStyle.NEAPOLITAN.defaultDiameterCm,
    val lengthCm: Double = PizzaStyle.NEAPOLITAN.defaultLengthCm,
    val widthCm: Double = PizzaStyle.NEAPOLITAN.defaultWidthCm,
    val thicknessFactor: Double = PizzaStyle.NEAPOLITAN.defaultThicknessFactor,
    val ballCount: Int = 4,
    val hydrationPct: Double = PizzaStyle.NEAPOLITAN.defaultHydrationPct,
    val saltPct: Double = PizzaStyle.NEAPOLITAN.defaultSaltPct,
    val oilPct: Double = PizzaStyle.NEAPOLITAN.defaultOilPct,
    val sugarPct: Double = PizzaStyle.NEAPOLITAN.defaultSugarPct,
    val targetW: Int = PizzaStyle.NEAPOLITAN.defaultTargetW,
    val flourAId: String = "caputo_pizzeria",
    val flourBId: String = "caputo_nuvola_super",
    val roomTempC: Double = 22.0,
    val roomHours: Int = PizzaStyle.NEAPOLITAN.defaultRoomHours,
    val coldHours: Int = PizzaStyle.NEAPOLITAN.defaultColdHours,
    val yeastType: YeastType = YeastType.IDY,
)

@Serializable
data class FlourItem(
    val id: String,
    val name: String,
    val wStrength: Int,
    val proteinPct: Double,
    val absorptionMaxPct: Double,
    val isCustom: Boolean = false,
)

data class FlourBlendResult(
    val flourA: FlourItem,
    val flourB: FlourItem,
    val ratioA: Double,
    val ratioB: Double,
    val flourAGrams: Int,
    val flourBGrams: Int,
    val achievedW: Int,
    val blendedProteinPct: Double,
    val recommendedMaxHydrationPct: Double,
    val isTargetReachable: Boolean,
)

data class FermentCurvePoint(
    val coldHours: Int,
    val yeastPct: Double,
    val yeastGrams: Double,
)

data class ScheduleStep(
    val offsetHours: Double,
    val title: String,
    val detail: String,
)

data class DoughCalculationResult(
    val panAreaCm2: Double,
    val ballWeightGrams: Int,
    val totalDoughWeightGrams: Int,
    val totalFlourGrams: Int,
    val waterGrams: Int,
    val saltGrams: Double,
    val oilGrams: Double,
    val sugarGrams: Double,
    val yeastPct: Double,
    val yeastGrams: Double,
    val prefermentFlourGrams: Int,
    val prefermentWaterGrams: Int,
    val finalMixFlourGrams: Int,
    val finalMixWaterGrams: Int,
    val crustProfile: CrustProfile,
    val blendResult: FlourBlendResult,
    val fermentCurve: List<FermentCurvePoint>,
    val scheduleSteps: List<ScheduleStep>,
)
