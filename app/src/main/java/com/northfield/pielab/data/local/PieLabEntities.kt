package com.northfield.pielab.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.northfield.pielab.domain.DoughFormulaSpec
import com.northfield.pielab.domain.FlourItem
import com.northfield.pielab.domain.PanShape
import com.northfield.pielab.domain.PizzaStyle
import com.northfield.pielab.domain.YeastType

@Entity(tableName = "dough_formulas")
data class DoughFormulaEntity(
    @PrimaryKey val id: String,
    val name: String,
    val styleName: String,
    val panShape: String,
    val diameterCm: Double,
    val lengthCm: Double,
    val widthCm: Double,
    val thicknessFactor: Double,
    val ballCount: Int,
    val hydrationPct: Double,
    val saltPct: Double,
    val oilPct: Double,
    val sugarPct: Double,
    val targetW: Int,
    val flourAId: String,
    val flourBId: String,
    val roomTempC: Double,
    val roomHours: Int,
    val coldHours: Int,
    val yeastType: String,
    val updatedAtEpochMs: Long,
) {
    fun toSpec(): DoughFormulaSpec =
        DoughFormulaSpec(
            id = id,
            name = name,
            style = PizzaStyle.entries.firstOrNull { it.name == styleName } ?: PizzaStyle.NEAPOLITAN,
            panShape = PanShape.entries.firstOrNull { it.name == panShape } ?: PanShape.ROUND,
            diameterCm = diameterCm,
            lengthCm = lengthCm,
            widthCm = widthCm,
            thicknessFactor = thicknessFactor,
            ballCount = ballCount,
            hydrationPct = hydrationPct,
            saltPct = saltPct,
            oilPct = oilPct,
            sugarPct = sugarPct,
            targetW = targetW,
            flourAId = flourAId,
            flourBId = flourBId,
            roomTempC = roomTempC,
            roomHours = roomHours,
            coldHours = coldHours,
            yeastType = YeastType.entries.firstOrNull { it.name == yeastType } ?: YeastType.IDY,
        )

    companion object {
        fun fromSpec(
            spec: DoughFormulaSpec,
            idOverride: String,
            nowMs: Long,
        ): DoughFormulaEntity =
            DoughFormulaEntity(
                id = idOverride,
                name = spec.name,
                styleName = spec.style.name,
                panShape = spec.panShape.name,
                diameterCm = spec.diameterCm,
                lengthCm = spec.lengthCm,
                widthCm = spec.widthCm,
                thicknessFactor = spec.thicknessFactor,
                ballCount = spec.ballCount,
                hydrationPct = spec.hydrationPct,
                saltPct = spec.saltPct,
                oilPct = spec.oilPct,
                sugarPct = spec.sugarPct,
                targetW = spec.targetW,
                flourAId = spec.flourAId,
                flourBId = spec.flourBId,
                roomTempC = spec.roomTempC,
                roomHours = spec.roomHours,
                coldHours = spec.coldHours,
                yeastType = spec.yeastType.name,
                updatedAtEpochMs = nowMs,
            )
    }
}

@Entity(tableName = "flour_pantry")
data class FlourPantryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val wStrength: Int,
    val proteinPct: Double,
    val absorptionMaxPct: Double,
    val isCustom: Boolean,
    val updatedAtEpochMs: Long,
) {
    fun toFlourItem(): FlourItem =
        FlourItem(
            id = id,
            name = name,
            wStrength = wStrength,
            proteinPct = proteinPct,
            absorptionMaxPct = absorptionMaxPct,
            isCustom = isCustom,
        )
}

@Entity(tableName = "bake_logs")
data class BakeLogEntity(
    @PrimaryKey val id: String,
    val formulaName: String,
    val styleName: String,
    val hydrationPct: Double,
    val targetW: Int,
    val totalFermentHours: Int,
    val ovenTempC: Int,
    val crumbScore: Int,
    val leopardingScore: Int,
    val notes: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "ai_diagnostics")
data class AiDiagnosticEntity(
    @PrimaryKey val id: String,
    val fermentationState: String,
    val heatBalance: String,
    val summary: String,
    val hydrationDeltaPct: Double,
    val coldHoursDelta: Int,
    val sourceMode: String,
    val createdAtEpochMs: Long,
)
