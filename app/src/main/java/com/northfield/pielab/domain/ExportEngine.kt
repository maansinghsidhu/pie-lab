package com.northfield.pielab.domain

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import kotlin.math.roundToInt

/**
 * Pure-Kotlin export helpers for CSV (formula-injection hardened), share text, and Pro PDF prep sheets.
 */
object ExportEngine {
    const val MAX_IMPORT_BYTES = 512 * 1024
    const val MAX_IMPORT_RECORDS = 500

    private val DANGEROUS_CSV_PREFIXES = setOf('=', '+', '-', '@', '\t', '\r')

    fun sanitizeCsvCell(raw: String): String {
        val trimmed = raw.trimStart()
        val guarded =
            if (trimmed.isNotEmpty() && trimmed.first() in DANGEROUS_CSV_PREFIXES) {
                "'$raw"
            } else if (raw.isNotEmpty() && raw.first() in DANGEROUS_CSV_PREFIXES) {
                "'$raw"
            } else {
                raw
            }
        val escaped = guarded.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun formatShareSummary(
        spec: DoughFormulaSpec,
        calc: DoughCalculationResult,
    ): String =
        buildString {
            appendLine("PieLab — ${spec.name} (${spec.style.name})")
            appendLine(
                "Batch: ${spec.ballCount} x ${calc.ballWeightGrams} g = ${calc.totalDoughWeightGrams} g",
            )
            appendLine(
                "Flour Blend (W${calc.blendResult.achievedW}): " +
                    "${calc.blendResult.flourAGrams} g ${calc.blendResult.flourA.name} + " +
                    "${calc.blendResult.flourBGrams} g ${calc.blendResult.flourB.name}",
            )
            appendLine(
                "Water (${spec.hydrationPct.roundToInt()}%): ${calc.waterGrams} g | " +
                    "Salt: ${calc.saltGrams} g | Oil: ${calc.oilGrams} g | Sugar: ${calc.sugarGrams} g",
            )
            appendLine(
                "Yeast (${spec.yeastType.name}): ${calc.yeastGrams} g (${calc.yeastPct}%) | " +
                    "Ferment: ${spec.roomHours}h @ ${spec.roomTempC.roundToInt()}C + ${spec.coldHours}h @ 4C",
            )
        }.trim()

    fun buildCsvSchedule(
        spec: DoughFormulaSpec,
        calc: DoughCalculationResult,
    ): String {
        val rows = mutableListOf<List<String>>()
        rows += listOf("Section", "Item", "Quantity", "Unit", "Notes")
        rows += listOf("Meta", "Formula", spec.name, "-", spec.style.name)
        rows +=
            listOf(
                "Pan",
                spec.panShape.name,
                "${calc.ballWeightGrams}",
                "g/ball",
                "${spec.ballCount} balls (${calc.totalDoughWeightGrams}g)",
            )
        rows +=
            listOf(
                "Flour A",
                calc.blendResult.flourA.name,
                "${calc.blendResult.flourAGrams}",
                "g",
                "W${calc.blendResult.flourA.wStrength}",
            )
        rows +=
            listOf(
                "Flour B",
                calc.blendResult.flourB.name,
                "${calc.blendResult.flourBGrams}",
                "g",
                "W${calc.blendResult.flourB.wStrength}",
            )
        rows += listOf("Ingredient", "Water", "${calc.waterGrams}", "g", "${spec.hydrationPct}%")
        rows += listOf("Ingredient", "Sea Salt", "${calc.saltGrams}", "g", "${spec.saltPct}%")
        rows += listOf("Ingredient", "Olive Oil", "${calc.oilGrams}", "g", "${spec.oilPct}%")
        rows += listOf("Ingredient", "Malt/Sugar", "${calc.sugarGrams}", "g", "${spec.sugarPct}%")
        rows +=
            listOf(
                "Ingredient",
                "Yeast (${spec.yeastType.name})",
                "${calc.yeastGrams}",
                "g",
                "${calc.yeastPct}%",
            )
        for (step in calc.scheduleSteps) {
            rows += listOf("Schedule", "+${step.offsetHours}h", step.title, "-", step.detail)
        }
        return rows.joinToString("\n") { cols -> cols.joinToString(",") { sanitizeCsvCell(it) } }
    }

    fun writePrepSheetPdf(
        spec: DoughFormulaSpec,
        calc: DoughCalculationResult,
        output: OutputStream,
    ) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        drawPrepPage(page.canvas, spec, calc)
        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    private fun drawPrepPage(
        canvas: Canvas,
        spec: DoughFormulaSpec,
        calc: DoughCalculationResult,
    ) {
        val titlePaint =
            Paint().apply {
                color = Color.parseColor("#C23B22")
                textSize = 22f
                isFakeBoldText = true
            }
        val headerPaint =
            Paint().apply {
                color = Color.parseColor("#1E1713")
                textSize = 14f
                isFakeBoldText = true
            }
        val bodyPaint =
            Paint().apply {
                color = Color.parseColor("#3B312B")
                textSize = 12f
            }
        val linePaint =
            Paint().apply {
                color = Color.parseColor("#DED1C3")
                strokeWidth = 1.5f
            }

        var y = 52f
        canvas.drawText("PieLab Pizzeria Prep Sheet", 40f, y, titlePaint)
        y += 22f
        canvas.drawText(
            "${spec.name} · ${spec.style.name} · Target W${calc.blendResult.achievedW}",
            40f,
            y,
            headerPaint,
        )
        y += 14f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 24f

        val lines =
            listOf(
                "Batch Yield: ${spec.ballCount} balls × ${calc.ballWeightGrams} g = ${calc.totalDoughWeightGrams} g",
                "Pan Area: ${calc.panAreaCm2.roundToInt()} cm² · Thickness Factor: ${spec.thicknessFactor}",
                "Flour A: ${calc.blendResult.flourAGrams} g ${calc.blendResult.flourA.name}",
                "Flour B: ${calc.blendResult.flourBGrams} g ${calc.blendResult.flourB.name}",
                "Water (${spec.hydrationPct.roundToInt()}%): ${calc.waterGrams} g",
                "Sea Salt: ${calc.saltGrams} g · Olive Oil: ${calc.oilGrams} g · Malt/Sugar: ${calc.sugarGrams} g",
                "Yeast (${spec.yeastType.name}): ${calc.yeastGrams} g (${calc.yeastPct}%)",
            )
        for (line in lines) {
            canvas.drawText(line, 40f, y, bodyPaint)
            y += 20f
        }
        y += 12f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 24f
        canvas.drawText("Hourly Proof & Bake Timetable", 40f, y, headerPaint)
        y += 20f
        for (step in calc.scheduleSteps) {
            canvas.drawText("+${step.offsetHours}h  ${step.title} — ${step.detail}", 40f, y, bodyPaint)
            y += 18f
        }
    }
}
