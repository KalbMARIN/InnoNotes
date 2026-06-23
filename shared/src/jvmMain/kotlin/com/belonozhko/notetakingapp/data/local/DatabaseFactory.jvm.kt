package com.belonozhko.notetakingapp.data.local

import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File

/**
 * Desktop (JVM): Context нет — файл кладём в домашнюю директорию пользователя.
 * При первом запуске папка создаётся автоматически.
 */
actual fun createPlatformDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    val dbFile = File(System.getProperty("user.home"), ".notetakingapp/$DATABASE_NAME")
    dbFile.parentFile?.mkdirs()
    return Room.databaseBuilder<AppDatabase>(
        name = dbFile.absolutePath,
    )
}
