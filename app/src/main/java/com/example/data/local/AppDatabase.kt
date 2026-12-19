package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent

@Database(entities = [Individual::class, StrikeEvent::class], version = 11, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun individualDao(): IndividualDao
    abstract fun strikeEventDao(): StrikeEventDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
            db.query("PRAGMA table_info(`$table`)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                if (nameIndex == -1) return false
                while (cursor.moveToNext()) {
                    if (cursor.getString(nameIndex).equals(column, ignoreCase = true)) {
                        return true
                    }
                }
            }
            return false
        }

        private fun addColumnIfMissing(
            db: SupportSQLiteDatabase,
            table: String,
            column: String,
            definition: String
        ) {
            if (!hasColumn(db, table, column)) {
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $definition")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "individuals", "phoneNumber", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "individuals", "firstStrikeLat", "REAL")
                addColumnIfMissing(db, "individuals", "firstStrikeLng", "REAL")
                addColumnIfMissing(db, "individuals", "firstStrikePlaceName", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "strike_events", "lat", "REAL")
                addColumnIfMissing(db, "strike_events", "lng", "REAL")
                addColumnIfMissing(db, "strike_events", "placeName", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "strike_events", "isFirstStrike", "INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "individuals", "sTags", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "individuals", "cTags", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "individuals", "fTags", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "individuals", "dType", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "strike_events", "regionName", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "individuals", "syncId", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "strike_events", "syncId", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "strike_events", "individualSyncId", "TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "strikepulse_database"
                )
                    .addMigrations(
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11
                    )
                    .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            runCatching { db.execSQL("PRAGMA foreign_keys=ON;") }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
