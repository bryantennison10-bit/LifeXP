package com.example.lifexp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        SubtaskEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        JournalEntryEntity::class,
        FocusSessionEntity::class,
        UserStatsEntity::class,
        DailyBonusEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class LifeXPDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun journalDao(): JournalDao
    abstract fun focusDao(): FocusDao
    abstract fun statsDao(): StatsDao

    companion object {
        /**
         * Version 2 is the first release schema. From now on, every schema change must:
         *  1. raise `version` in @Database, and
         *  2. add a Migration here, e.g.
         *
         *     val MIGRATION_2_3 = object : Migration(2, 3) {
         *         override fun migrate(db: SupportSQLiteDatabase) {
         *             db.execSQL("ALTER TABLE tasks ADD COLUMN color INTEGER NOT NULL DEFAULT 0")
         *         }
         *     }
         *
         * and list it below. Users keep their data this way.
         */
        val MIGRATIONS: Array<Migration> = arrayOf()

        fun build(context: Context): LifeXPDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                LifeXPDatabase::class.java,
                "lifexp.db"
            )
                .addMigrations(*MIGRATIONS)
                // Only the old development schema (version 1) may be wiped. Any later
                // version must be upgraded with a Migration so user data is kept.
                .fallbackToDestructiveMigrationFrom(true, 1)
                .fallbackToDestructiveMigrationOnDowngrade(true)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // The single stats row every XP update relies on.
                        db.execSQL("INSERT OR IGNORE INTO user_stats (id, totalXp) VALUES (1, 0)")
                    }
                })
                .build()
    }
}
