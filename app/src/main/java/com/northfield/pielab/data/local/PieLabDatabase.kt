package com.northfield.pielab.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DoughFormulaEntity::class,
        FlourPantryEntity::class,
        BakeLogEntity::class,
        AiDiagnosticEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class PieLabDatabase : RoomDatabase() {
    abstract fun pieLabDao(): PieLabDao

    companion object {
        @Volatile
        private var instance: PieLabDatabase? = null

        fun getInstance(context: Context): PieLabDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PieLabDatabase::class.java,
                    "pielab.db",
                ).build().also { instance = it }
            }
    }
}
