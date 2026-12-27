package com.northfield.pielab.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PieLabDao {
    @Query("SELECT * FROM dough_formulas ORDER BY updatedAtEpochMs DESC")
    fun observeFormulas(): Flow<List<DoughFormulaEntity>>

    @Query("SELECT * FROM dough_formulas ORDER BY updatedAtEpochMs DESC")
    suspend fun getFormulasOnce(): List<DoughFormulaEntity>

    @Query("SELECT COUNT(*) FROM dough_formulas")
    suspend fun countFormulas(): Int

    @Upsert
    suspend fun upsertFormula(formula: DoughFormulaEntity)

    @Query("DELETE FROM dough_formulas WHERE id = :id")
    suspend fun deleteFormula(id: String)

    @Query("SELECT * FROM flour_pantry ORDER BY isCustom DESC, wStrength ASC")
    fun observeCustomFlours(): Flow<List<FlourPantryEntity>>

    @Query("SELECT * FROM flour_pantry ORDER BY isCustom DESC, wStrength ASC")
    suspend fun getCustomFloursOnce(): List<FlourPantryEntity>

    @Upsert
    suspend fun upsertFlour(flour: FlourPantryEntity)

    @Query("DELETE FROM flour_pantry WHERE id = :id")
    suspend fun deleteFlour(id: String)

    @Query("SELECT * FROM bake_logs ORDER BY createdAtEpochMs DESC")
    fun observeBakeLogs(): Flow<List<BakeLogEntity>>

    @Query("SELECT * FROM bake_logs ORDER BY createdAtEpochMs DESC")
    suspend fun getBakeLogsOnce(): List<BakeLogEntity>

    @Upsert
    suspend fun upsertBakeLog(log: BakeLogEntity)

    @Query("DELETE FROM bake_logs WHERE id = :id")
    suspend fun deleteBakeLog(id: String)

    @Query("SELECT * FROM ai_diagnostics ORDER BY createdAtEpochMs DESC LIMIT 10")
    fun observeAiDiagnostics(): Flow<List<AiDiagnosticEntity>>

    @Upsert
    suspend fun upsertAiDiagnostic(diagnostic: AiDiagnosticEntity)
}
