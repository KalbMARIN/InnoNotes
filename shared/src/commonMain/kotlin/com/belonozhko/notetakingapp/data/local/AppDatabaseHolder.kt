package com.belonozhko.notetakingapp.data.local

/**
 * Простой синглтон для доступа к БД из common-кода (репозитории, ViewModel).
 *
 * Как работать дальше:
 * 1. В MainActivity / desktop main() вызови AppDatabaseHolder.init(createAppDatabase()).
 * 2. В репозитории: AppDatabaseHolder.instance.noteDao().
 * 3. Позже можно заменить на Koin/DI — структура модулей менять не нужно.
 */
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
