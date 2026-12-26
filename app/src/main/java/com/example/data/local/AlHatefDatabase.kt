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
    version = 2,
    exportSchema = false,
)
abstract class AlHatefDatabase : RoomDatabase() {
    abstract fun dao(): AlHatefDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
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

        @Volatile
        private var INSTANCE: AlHatefDatabase? = null

        fun getInstance(context: Context): AlHatefDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlHatefDatabase::class.java,
                    "alhatef_database.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
