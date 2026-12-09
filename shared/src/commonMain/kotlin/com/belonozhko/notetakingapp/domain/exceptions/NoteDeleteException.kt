package com.belonozhko.notetakingapp.domain.exceptions

/** Заметку не удалось удалить в облаке, поэтому локально она тоже осталась. */
class NoteDeleteException(cause: Throwable) : Exception(cause)
