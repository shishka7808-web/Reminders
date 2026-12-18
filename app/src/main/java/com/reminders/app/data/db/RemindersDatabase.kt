package com.reminders.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ReminderEntity::class, CompletedReminderEntity::class],
    version = 2,
    exportSchema = false
)
abstract class RemindersDatabase : RoomDatabase() {
    abstract fun reminderDao(): ReminderDao

    companion object {
        @Volatile
        private var INSTANCE: RemindersDatabase? = null

        /**
         * v1 -> v2 migration:
         * - Add the `repeatIntervalHours` INTEGER column to `reminders`.
         * - Convert the legacy `repeatType` TEXT ("NONE" / "DAILY") into hours
         *   ("DAILY" -> 24, otherwise 0).
         * - Drop the now-unused `repeatType` column.
         * - Create the `completed_reminders` table.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE reminders ADD COLUMN repeatIntervalHours INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "UPDATE reminders SET repeatIntervalHours = " +
                        "CASE WHEN repeatType = 'DAILY' THEN 24 ELSE 0 END"
                )
                // Recreate the reminders table without repeatType.
                db.execSQL(
                    "CREATE TABLE reminders_new (" +
                        "id TEXT NOT NULL PRIMARY KEY, " +
                        "title TEXT NOT NULL, " +
                        "triggerAtEpoch INTEGER NOT NULL, " +
                        "isFavorite INTEGER NOT NULL, " +
                        "repeatIntervalHours INTEGER NOT NULL, " +
                        "repeatCount INTEGER NOT NULL, " +
                        "repeatLeft INTEGER NOT NULL, " +
                        "createdAtEpoch INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO reminders_new (id, title, triggerAtEpoch, isFavorite, " +
                        "repeatIntervalHours, repeatCount, repeatLeft, createdAtEpoch) " +
                        "SELECT id, title, triggerAtEpoch, isFavorite, repeatIntervalHours, " +
                        "repeatCount, repeatLeft, createdAtEpoch FROM reminders"
                )
                db.execSQL("DROP TABLE reminders")
                db.execSQL("ALTER TABLE reminders_new RENAME TO reminders")

                db.execSQL(
                    "CREATE TABLE completed_reminders (" +
                        "id TEXT NOT NULL PRIMARY KEY, " +
                        "title TEXT NOT NULL, " +
                        "triggerAtEpoch INTEGER NOT NULL, " +
                        "completedAtEpoch INTEGER NOT NULL, " +
                        "isFavorite INTEGER NOT NULL, " +
                        "createdAtEpoch INTEGER NOT NULL)"
                )
            }
        }

        fun getInstance(context: Context): RemindersDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RemindersDatabase::class.java,
                    "reminders.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
