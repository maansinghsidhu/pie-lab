package com.northfield.pielab.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.northfield.pielab.domain.DoughFormulaSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CrustDiagnosisResult(
    val fermentationState: String,
    val heatBalance: String,
    val summary: String,
    val hydrationDeltaPct: Double,
    val coldHoursDelta: Int,
    val isLiveGemini: Boolean,
)

class CrustDiagnosticService(context: Context) {
    private val appContext = context.applicationContext

    suspend fun analyzeCrustFromUri(
        spec: DoughFormulaSpec,
        photoUri: Uri?,
        symptomNotes: String,
    ): CrustDiagnosisResult =
        withContext(Dispatchers.IO) {
            val bitmap = photoUri?.let { decodeDownsampledBitmap(it) }
            analyzeCrust(spec, bitmap, symptomNotes)
        }

    private fun decodeDownsampledBitmap(uri: Uri): Bitmap? =
        runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
            var sample = 1
            val maxDim = maxOf(opts.outWidth, opts.outHeight)
            while (maxDim / sample > 1024) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull()

    suspend fun analyzeCrust(
        spec: DoughFormulaSpec,
        bitmap: Bitmap?,
        symptomNotes: String,
    ): CrustDiagnosisResult =
        withContext(Dispatchers.IO) {
            val firebaseReady =
                runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)

            if (firebaseReady) {
                val liveResult = runCatching { queryGemini(spec, bitmap, symptomNotes) }.getOrNull()
                if (liveResult != null) {
                    return@withContext liveResult
                }
            }
            buildOfflineDiagnostic(spec, symptomNotes)
        }

    private suspend fun queryGemini(
        spec: DoughFormulaSpec,
        bitmap: Bitmap?,
        symptomNotes: String,
    ): CrustDiagnosisResult {
        val model = Firebase.ai.generativeModel(modelName = "gemini-2.5-flash")
        val prompt =
            """
            You are a master Neapolitan & artisanal pizzaiolo coach. Analyze this pizza bake.
            Style: ${spec.style.name}, Hydration: ${spec.hydrationPct}%, Target W: ${spec.targetW},
            Room bulk: ${spec.roomHours}h @ ${spec.roomTempC}C, Cold retard: ${spec.coldHours}h @ 4C,
            Yeast: ${spec.yeastType.name}.
            Baker notes: ${symptomNotes.ifBlank { "Standard bake check" }}.
            Reply strictly in 5 labeled lines:
            FERMENT: <Under-proofed | Optimal | Over-proofed>
            HEAT: <Deck Hot / Dome Cool | Balanced | Dome Hot / Deck Cool>
            HYDRATION_DELTA: <signed number e.g. +2.0 or -1.5 or 0.0>
            COLD_HOURS_DELTA: <signed integer e.g. +12 or -6 or 0>
            ADVICE: <concise 1-2 sentence actionable correction>
            """.trimIndent()

        val response =
            model.generateContent(
                content {
                    if (bitmap != null) {
                        image(bitmap)
                    }
                    text(prompt)
                },
            )
        val raw = response.text.orEmpty()
        return parseGeminiReply(raw, spec, symptomNotes)
    }

    internal fun parseGeminiReply(
        raw: String,
        spec: DoughFormulaSpec,
        symptomNotes: String,
    ): CrustDiagnosisResult {
        if (raw.isBlank()) return buildOfflineDiagnostic(spec, symptomNotes)
        val lines = raw.lines().associate { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                line.substring(0, idx).trim().uppercase() to line.substring(idx + 1).trim()
            } else {
                "" to ""
            }
        }
        val ferment = lines["FERMENT"].orEmpty().ifBlank { "Optimal" }
        val heat = lines["HEAT"].orEmpty().ifBlank { "Balanced" }
        val hydrationDelta = lines["HYDRATION_DELTA"]?.toDoubleOrNull()?.coerceIn(-6.0, 6.0) ?: 0.0
        val coldDelta = lines["COLD_HOURS_DELTA"]?.toIntOrNull()?.coerceIn(-24, 24) ?: 0
        val advice = lines["ADVICE"].orEmpty().ifBlank { raw.take(240) }
        return CrustDiagnosisResult(
            fermentationState = ferment,
            heatBalance = heat,
            summary = advice,
            hydrationDeltaPct = hydrationDelta,
            coldHoursDelta = coldDelta,
            isLiveGemini = true,
        )
    }

    internal fun buildOfflineDiagnostic(
        spec: DoughFormulaSpec,
        symptomNotes: String,
    ): CrustDiagnosisResult {
        val lower = symptomNotes.lowercase()
        val underProofed =
            spec.coldHours < 6 || listOf("dense", "tight", "spring back").any { it in lower }
        val overProofed =
            spec.coldHours > 72 || listOf("flat", "collapse", "tear").any { it in lower }
        val paleBottom = listOf("pale", "soggy", "undercooked").any { it in lower }
        val scorchedTop = listOf("burn", "char", "dome").any { it in lower }

        val fermentState =
            when {
                underProofed -> "Under-proofed"
                overProofed -> "Over-proofed"
                else -> "Optimal Window"
            }
        val heatBalance =
            when {
                paleBottom -> "Dome Hot / Deck Cool"
                scorchedTop -> "Deck Cool / Top Sear High"
                else -> "Balanced Deck & Dome"
            }
        val hydrationDelta =
            when {
                underProofed && spec.hydrationPct < 66.0 -> 2.0
                overProofed && spec.hydrationPct > 70.0 -> -2.0
                else -> 1.0
            }
        val coldDelta =
            when {
                underProofed -> 12
                overProofed -> -12
                else -> 0
            }
        val advice =
            buildString {
                append(
                    "Diagnostic preview for ${spec.style.name} " +
                        "(${spec.hydrationPct.toInt()}% hydr, W${spec.targetW}): ",
                )
                when {
                    underProofed ->
                        append("Extend cold retard by +12h at 4°C and raise hydration slightly for open cornicione.")
                    overProofed ->
                        append("Shorten cold retard by 12h or trim hydration by 2% to preserve dough tensile strength.")
                    paleBottom ->
                        append("Preheat baking steel/deck 15 min longer before launch to boost bottom leoparding.")
                    else ->
                        append(
                            "Crumb tension and yeast curve look well balanced; " +
                                "fine-tune +1% hydration for extra crispness.",
                        )
                }
            }
        return CrustDiagnosisResult(
            fermentationState = fermentState,
            heatBalance = heatBalance,
            summary = advice,
            hydrationDeltaPct = hydrationDelta,
            coldHoursDelta = coldDelta,
            isLiveGemini = false,
        )
    }
}
