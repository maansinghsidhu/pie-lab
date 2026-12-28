package com.northfield.pielab.domain

import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Exponential temperature-compensated yeast-dosing model across room-temp and cold-ferment windows.
 */
object YeastFermentationEngine {
    private const val REFERENCE_TEMP_C = 22.0
    private const val COLD_FRIDGE_TEMP_C = 4.0
    private const val Q10_FACTOR = 2.2

    fun calculateEffectiveHours(
        roomTempC: Double,
        roomHours: Int,
        coldHours: Int,
    ): Double {
        val clampedRoomTemp = roomTempC.coerceIn(14.0, 34.0)
        val safeRoomHours = roomHours.coerceIn(0, 48)
        val safeColdHours = coldHours.coerceIn(0, 120)

        val rtRate = Q10_FACTOR.pow((clampedRoomTemp - REFERENCE_TEMP_C) / 10.0)
        val ctRate = Q10_FACTOR.pow((COLD_FRIDGE_TEMP_C - REFERENCE_TEMP_C) / 10.0)
        return max(0.5, safeRoomHours * rtRate + safeColdHours * ctRate)
    }

    fun calculateYeastPct(spec: DoughFormulaSpec): Double {
        val effectiveHours =
            calculateEffectiveHours(
                roomTempC = spec.roomTempC,
                roomHours = spec.roomHours,
                coldHours = spec.coldHours,
            )
        var baseIdyPct = (1.65 / effectiveHours.pow(0.88)).coerceIn(0.03, 2.20)
        if (spec.saltPct > 2.6) {
            baseIdyPct *= 1.05
        }
        if (spec.hydrationPct > 72.0) {
            baseIdyPct *= 0.95
        }
        val converted = baseIdyPct * spec.yeastType.conversionFromIdy
        return (converted * 1000.0).roundToInt() / 1000.0
    }

    fun calculateYeastGrams(
        totalFlourGrams: Int,
        yeastPct: Double,
    ): Double {
        val raw = totalFlourGrams * yeastPct / 100.0
        return (raw * 100.0).roundToInt() / 100.0
    }

    fun generateCurve(
        spec: DoughFormulaSpec,
        totalFlourGrams: Int,
    ): List<FermentCurvePoint> {
        val checkpoints = listOf(0, 6, 12, 18, 24, 36, 48, 72, 96)
        return checkpoints.map { coldH ->
            val pct = calculateYeastPct(spec.copy(coldHours = coldH))
            FermentCurvePoint(
                coldHours = coldH,
                yeastPct = pct,
                yeastGrams = calculateYeastGrams(totalFlourGrams, pct),
            )
        }
    }

    fun buildSchedule(
        spec: DoughFormulaSpec,
        hasPreferment: Boolean,
    ): List<ScheduleStep> {
        val steps = mutableListOf<ScheduleStep>()
        var cursor = 0.0
        if (hasPreferment) {
            steps +=
                ScheduleStep(
                    offsetHours = cursor,
                    title = "Ferment ${spec.yeastType.name.lowercase().replaceFirstChar { it.uppercase() }}",
                    detail = "Mix 30% flour pre-ferment and hold 12h before final dough.",
                )
            cursor += 12.0
        }
        steps +=
            ScheduleStep(
                offsetHours = cursor,
                title = "Final Mix & Autolyse",
                detail = "Hydration ${spec.hydrationPct.roundToInt()}% · Target W${spec.targetW} blend.",
            )
        val bulkHours = max(1, spec.roomHours / 2)
        if (spec.coldHours > 0) {
            cursor += bulkHours
            steps +=
                ScheduleStep(
                    offsetHours = cursor,
                    title = "Cold Retard (4°C)",
                    detail = "Chill dough for ${spec.coldHours}h at 4°C.",
                )
            cursor += spec.coldHours
        } else {
            cursor += spec.roomHours
        }
        val temperHours = max(1, spec.roomHours - bulkHours)
        steps +=
            ScheduleStep(
                offsetHours = cursor,
                title = "Ball & Ambient Temper",
                detail = "Divide ${spec.ballCount} balls; rest ${temperHours}h at ${spec.roomTempC.roundToInt()}°C.",
            )
        cursor += temperHours
        steps +=
            ScheduleStep(
                offsetHours = cursor,
                title = "Stretch & Deck Bake",
                detail = "Bake ${spec.style.name} pies at peak gluten relaxation.",
            )
        return steps
    }
}
