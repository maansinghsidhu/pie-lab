package com.northfield.pielab.domain

import kotlin.math.roundToInt

/**
 * Linear W-strength dual-flour blend solver and multi-style comparison matrix.
 */
object FlourBlendSolver {
    val defaultFlours: List<FlourItem> =
        listOf(
            FlourItem(
                id = "caputo_pizzeria",
                name = "Caputo Pizzeria Tipo 00",
                wStrength = 260,
                proteinPct = 12.5,
                absorptionMaxPct = 65.0,
            ),
            FlourItem(
                id = "caputo_nuvola_super",
                name = "Caputo Nuvola Super",
                wStrength = 320,
                proteinPct = 13.2,
                absorptionMaxPct = 76.0,
            ),
            FlourItem(
                id = "manitoba_oro",
                name = "Manitoba Oro",
                wStrength = 380,
                proteinPct = 14.5,
                absorptionMaxPct = 82.0,
            ),
            FlourItem(
                id = "ka_bread",
                name = "High-Gluten Bread Flour",
                wStrength = 310,
                proteinPct = 12.7,
                absorptionMaxPct = 74.0,
            ),
            FlourItem(
                id = "all_purpose",
                name = "Classic All-Purpose",
                wStrength = 195,
                proteinPct = 10.5,
                absorptionMaxPct = 62.0,
            ),
            FlourItem(
                id = "semola_rimacinata",
                name = "Semola Rimacinata",
                wStrength = 235,
                proteinPct = 12.0,
                absorptionMaxPct = 66.0,
            ),
        )

    fun solve(
        targetW: Int,
        totalFlourGrams: Int,
        flourAId: String,
        flourBId: String,
        pantry: List<FlourItem> = defaultFlours,
    ): FlourBlendResult {
        val safePantry = pantry.ifEmpty { defaultFlours }
        val flourA = safePantry.firstOrNull { it.id == flourAId } ?: safePantry.first()
        val flourB =
            safePantry.firstOrNull { it.id == flourBId }
                ?: safePantry.getOrElse(1) { flourA }

        val wA = flourA.wStrength
        val wB = flourB.wStrength

        val ratioA: Double
        val reachable: Boolean
        if (wA == wB) {
            ratioA = 1.0
            reachable = targetW == wA
        } else {
            val raw = (targetW - wB).toDouble() / (wA - wB).toDouble()
            reachable = raw in 0.0..1.0
            ratioA = raw.coerceIn(0.0, 1.0)
        }
        val ratioB = 1.0 - ratioA

        val gramsA = (totalFlourGrams * ratioA).roundToInt().coerceIn(0, totalFlourGrams)
        val gramsB = (totalFlourGrams - gramsA).coerceAtLeast(0)
        val achievedW = (ratioA * wA + ratioB * wB).roundToInt()
        val protein = ratioA * flourA.proteinPct + ratioB * flourB.proteinPct
        val maxHydration = ratioA * flourA.absorptionMaxPct + ratioB * flourB.absorptionMaxPct

        return FlourBlendResult(
            flourA = flourA,
            flourB = flourB,
            ratioA = ratioA,
            ratioB = ratioB,
            flourAGrams = gramsA,
            flourBGrams = gramsB,
            achievedW = achievedW,
            blendedProteinPct = protein,
            recommendedMaxHydrationPct = maxHydration,
            isTargetReachable = reachable,
        )
    }

    data class StyleMatrixRow(
        val style: PizzaStyle,
        val wRange: IntRange,
        val hydrationRange: ClosedFloatingPointRange<Double>,
        val typicalColdHours: Int,
        val thicknessFactor: Double,
    )

    fun styleComparisonMatrix(): List<StyleMatrixRow> =
        PizzaStyle.entries.map { style ->
            StyleMatrixRow(
                style = style,
                wRange = style.recommendedWRange,
                hydrationRange = style.recommendedHydrationRange,
                typicalColdHours = style.defaultColdHours,
                thicknessFactor = style.defaultThicknessFactor,
            )
        }
}
