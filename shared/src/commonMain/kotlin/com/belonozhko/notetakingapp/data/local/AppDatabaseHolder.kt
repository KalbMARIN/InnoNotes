package com.belonozhko.notetakingapp.data.local


object AppDatabaseHolder {
    private var database: AppDatabase? = null

    val instance: AppDatabase
        get() = requireNotNull(database) {
            "База не инициализирована. Вызови AppDatabaseHolder.init() при старте приложения."
        }

    fun init(database: AppDatabase) {
        this.database = database
    }
}
