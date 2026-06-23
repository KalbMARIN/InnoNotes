package com.belonozhko.notetakingapp.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Android: Room нужен Context для пути к файлу БД в internal storage.
 * Context передаётся через DatabaseContextHolder — вызывается в MainActivity до init().
 */
object DatabaseContextHolder {
    lateinit var applicationContext: Context
        private set

    fun init(context: Context) {
        applicationContext = context.applicationContext
    }
}

actual fun createPlatformDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    val context = DatabaseContextHolder.applicationContext
    val dbPath = context.getDatabasePath(DATABASE_NAME).absolutePath
    return Room.databaseBuilder<AppDatabase>(
        context = context,
        name = dbPath,
    )
}
