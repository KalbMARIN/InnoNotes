package com.belonozhko.notetakingapp.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import com.belonozhko.notetakingapp.data.local.dao.CacheDao
import com.belonozhko.notetakingapp.data.local.dao.FolderDao
import com.belonozhko.notetakingapp.data.local.dao.NoteDao
import com.belonozhko.notetakingapp.data.local.entity.CacheMetaEntity
import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteBlockEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteEntity

const val DATABASE_NAME = "notes.db"

@Database(
    entities = [
        FolderEntity::class,
        NoteEntity::class,
        NoteBlockEntity::class,
        CacheMetaEntity::class
    ],
    version = 5,
    exportSchema = true
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun folderDao(): FolderDao
    abstract fun cacheDao(): CacheDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase>

