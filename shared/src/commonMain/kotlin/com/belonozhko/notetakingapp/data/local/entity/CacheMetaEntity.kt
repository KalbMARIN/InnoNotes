package com.belonozhko.notetakingapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Служебные пары «ключ — значение» про сам кэш, например чей он. */
@Entity(tableName = "cache_meta")
data class CacheMetaEntity(
    @PrimaryKey val key: String,
    val value: String
)
