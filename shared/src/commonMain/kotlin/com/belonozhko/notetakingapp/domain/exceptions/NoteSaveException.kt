package com.belonozhko.notetakingapp.domain.exceptions

/** Заметку не удалось сохранить в облаке, поэтому локальная копия не изменена. */
class NoteSaveException(cause: Throwable) : Exception(cause)
