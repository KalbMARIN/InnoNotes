package com.belonozhko.notetakingapp.data.local

import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File


actual fun createPlatformDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    val dbFile = File(System.getProperty("user.home"), ".notetakingapp/$DATABASE_NAME")
    dbFile.parentFile?.mkdirs()
    return Room.databaseBuilder<AppDatabase>(
        name = dbFile.absolutePath,
    )
}
