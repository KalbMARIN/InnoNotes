package com.belonozhko.notetakingapp.domain.model

/** Участник общей папки. Владелец сюда не входит: он хранится в самой папке. */
data class FolderMember(val userId: String, val email: String)
