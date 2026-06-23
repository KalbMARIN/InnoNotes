package com.belonozhko.notetakingapp.data.local

import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/**
 * Общая сборка RoomDatabase.Builder в готовую БД.
 * BundledSQLiteDriver — единый SQLite-драйвер для всех KMP-таргетов (Android + JVM).
 */
fun buildAppDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}

/**
 * expect/actual: путь к файлу БД разный на Android (files dir) и Desktop (user.home).
 * Фабрики create*Database() вызываются один раз при старте приложения.
 */
expect fun createPlatformDatabaseBuilder(): RoomDatabase.Builder<AppDatabase>

fun createAppDatabase(): AppDatabase = buildAppDatabase(createPlatformDatabaseBuilder())
