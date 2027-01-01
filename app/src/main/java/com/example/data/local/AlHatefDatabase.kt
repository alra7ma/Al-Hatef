package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BlockedRuleEntity::class,
        ContactMetaEntity::class,
        CallNoteEntity::class,
        ReminderEntity::class,
        SpeedDialEntity::class,
        QuickReplyEntity::class,
        UssdCodeEntity::class,
        AutomationRuleEntity::class,
        CallLogFlagEntity::class,
        CampaignItemEntity::class,
        EmergencyCardEntity::class,
        LocalContactEntity::class,
        BlockedEventEntity::class,
        CustomGroupEntity::class,
        CallScriptEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class AlHatefDatabase : RoomDatabase() {
    abstract fun dao(): AlHatefDao

    companion object {
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_groups` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `colorHex` TEXT NOT NULL,
                        `preferredSim` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `call_scripts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_call_notes_createdAt` ON `call_notes` (`createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_isDone_dueAt` ON `reminders` (`isDone`, `dueAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_blocked_events_timestamp` ON `blocked_events` (`timestamp`)")
            }
        }

        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_blocked_rules_isEnabled` ON `blocked_rules` (`isEnabled`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_call_notes_normalizedNumber` ON `call_notes` (`normalizedNumber`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_automation_rules_isEnabled` ON `automation_rules` (`isEnabled`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_local_contacts_expiresAt` ON `local_contacts` (`expiresAt`)")
            }
        }

        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `reminders` ADD COLUMN `repeatRule` TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE `reminders` ADD COLUMN `preferredSim` INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: AlHatefDatabase? = null

        fun getInstance(context: Context): AlHatefDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlHatefDatabase::class.java,
                    "alhatef_database.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
