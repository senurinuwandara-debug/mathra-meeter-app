package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TripEntity::class],
    version = 3,
    exportSchema = false
)
abstract class MathraDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao

    companion object {
        @Volatile
        private var INSTANCE: MathraDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN additionalChargesLkr REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE trips ADD COLUMN minimumFareApplied INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN tripDate TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "UPDATE trips SET tripDate = strftime('%Y-%m-%d', startTimeMillis / 1000, 'unixepoch', 'localtime') WHERE tripDate = '' AND startTimeMillis > 0"
                )
            }
        }

        fun getInstance(context: Context): MathraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MathraDatabase::class.java,
                    "mathra_meter.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
