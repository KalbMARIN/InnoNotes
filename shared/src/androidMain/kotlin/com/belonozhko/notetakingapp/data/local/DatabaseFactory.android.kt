package com.belonozhko.notetakingapp.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

object DatabaseContextHolder {
    lateinit var applicationContext: Context
        private set

    val isInitialized: Boolean
        get() = ::applicationContext.isInitialized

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
