package com.belonozhko.notetakingapp.data.local

import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers


fun buildAppDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase {
    return builder
        .addMigrations(MIGRATION_1_2)
        // Локальная база — только кэш облака: при смене схемы без миграции
        // её проще пересоздать, данные подтянутся синхронизацией.
        .fallbackToDestructiveMigration(dropAllTables = true)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `note_blocks` (
                `id` TEXT NOT NULL, 
                `noteId` INTEGER NOT NULL, 
                `type` TEXT NOT NULL, 
                `content` TEXT NOT NULL, 
                `orderIndex` REAL NOT NULL, 
                PRIMARY KEY(`id`),
                FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )

        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_note_blocks_noteId` ON `note_blocks` (`noteId`)"
        )

        connection.execSQL(
            """
            INSERT INTO `note_blocks` (`id`, `noteId`, `type`, `content`, `orderIndex`)
            SELECT 
                CAST(`id` AS TEXT) || '_text', 
                `id`, 
                'TEXT', 
                `content`, 
                0.0 
            FROM `notes` 
            WHERE `content` IS NOT NULL AND `content` != ''
            """.trimIndent()
        )

        connection.execSQL("ALTER TABLE `notes` DROP COLUMN `content`")
    }
}


expect fun createPlatformDatabaseBuilder(): RoomDatabase.Builder<AppDatabase>

fun createAppDatabase(): AppDatabase = buildAppDatabase(createPlatformDatabaseBuilder())