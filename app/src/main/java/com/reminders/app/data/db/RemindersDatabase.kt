package com.reminders.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ReminderEntity::class, CompletedReminderEntity::class, ReminderListEntity::class],
    version = 3,
    exportSchema = false
)
abstract class RemindersDatabase : RoomDatabase() {
    abstract fun reminderDao(): ReminderDao
    abstract fun reminderListDao(): ReminderListDao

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

        /**
         * v2 -> v3 migration (reminder lists + flexible repeat intervals):
         * - Create the `reminder_lists` table and insert the protected main system
         *   list ("Основные", fixed id `system-main`, check icon).
         * - Link every existing reminder (and completed occurrence) to that list,
         *   so nothing is deleted or rescheduled.
         * - Add the `repeatUnit` / `repeatIntervalCount` / `repeatAnchorEpoch`
         *   columns. Legacy repeating rows (repeatIntervalHours > 0) are mapped
         *   onto the flexible interval model: whole weeks -> every N weeks,
         *   whole days -> every N days, 1..23 h -> every N hours; one-shot rows
         *   stay non-repeating.
         * The migration runs exactly once per database, and the list insert uses
         * INSERT OR IGNORE, so it is safe and idempotent.
         */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE reminder_lists (" +
                        "id TEXT NOT NULL PRIMARY KEY, " +
                        "name TEXT NOT NULL, " +
                        "nameColorArgb INTEGER NOT NULL, " +
                        "iconKey TEXT NOT NULL, " +
                        "isSystem INTEGER NOT NULL, " +
                        "createdAtEpoch INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT OR IGNORE INTO reminder_lists " +
                        "(id, name, nameColorArgb, iconKey, isSystem, createdAtEpoch) VALUES (" +
                        "'system-main', 'Основные', 0, 'check', 1, " +
                        "CAST(strftime('%s','now') AS INTEGER) * 1000)"
                )
                db.execSQL(
                    "ALTER TABLE reminders ADD COLUMN listId TEXT NOT NULL DEFAULT 'system-main'"
                )
                db.execSQL(
                    "ALTER TABLE reminders ADD COLUMN repeatUnit INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE reminders ADD COLUMN repeatIntervalCount INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE reminders ADD COLUMN repeatAnchorEpoch INTEGER NOT NULL DEFAULT 0"
                )
                // Whole weeks first (168 h = 1 week), then whole days, then hours.
                db.execSQL(
                    "UPDATE reminders SET repeatUnit = 3, repeatIntervalCount = repeatIntervalHours / 168 " +
                        "WHERE repeatIntervalHours >= 168 AND repeatIntervalHours % 168 = 0"
                )
                db.execSQL(
                    "UPDATE reminders SET repeatUnit = 2, repeatIntervalCount = repeatIntervalHours / 24 " +
                        "WHERE repeatUnit = 0 AND repeatIntervalHours >= 24 AND repeatIntervalHours % 24 = 0"
                )
                db.execSQL(
                    "UPDATE reminders SET repeatUnit = 2, repeatIntervalCount = 1 " +
                        "WHERE repeatUnit = 0 AND repeatIntervalHours >= 24"
                )
                db.execSQL(
                    "UPDATE reminders SET repeatUnit = 1, repeatIntervalCount = repeatIntervalHours " +
                        "WHERE repeatUnit = 0 AND repeatIntervalHours > 0"
                )
                db.execSQL(
                    "UPDATE reminders SET repeatAnchorEpoch = triggerAtEpoch WHERE repeatUnit > 0"
                )
                db.execSQL(
                    "ALTER TABLE completed_reminders ADD COLUMN listId TEXT NOT NULL DEFAULT 'system-main'"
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
