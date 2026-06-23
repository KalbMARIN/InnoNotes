package com.belonozhko.notetakingapp.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import com.belonozhko.notetakingapp.data.local.dao.NoteDao
import com.belonozhko.notetakingapp.data.local.entity.NoteEntity

const val DATABASE_NAME = "notes.db"

/**
 * Главный класс БД. Версию увеличиваешь при изменении схемы и добавляешь Migration.
 * @ConstructedBy — обязателен для Room в KMP: компилятор генерирует платформенный код.
 */
@Database(
    entities = [NoteEntity::class],
    version = 1,
    exportSchema = false, // JSON-схема не нужна, пока version = 1 и нет миграций
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
