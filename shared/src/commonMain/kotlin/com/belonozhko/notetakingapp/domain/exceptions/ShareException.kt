package com.belonozhko.notetakingapp.domain.exceptions

/** Причина, по которой не удалось поделиться папкой или прочитать/изменить её участников. */
enum class ShareError { NOT_OWNER, USER_NOT_FOUND, CANNOT_SHARE_WITH_SELF, ALREADY_MEMBER, NETWORK }

/** Ошибка совместного доступа. Каждая [ShareError] показывается пользователю своим текстом. */
class ShareException(val error: ShareError, cause: Throwable? = null) : Exception(cause)
