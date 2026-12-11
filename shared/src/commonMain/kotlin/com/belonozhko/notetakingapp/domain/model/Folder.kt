package com.belonozhko.notetakingapp.domain.model

data class Folder(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val ownerId: String,
    val memberCount: Int,
    val noteCount: Int = 0
)