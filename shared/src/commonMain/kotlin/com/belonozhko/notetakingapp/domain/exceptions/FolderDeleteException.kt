package com.belonozhko.notetakingapp.domain.exceptions

/** Папку не удалось удалить в облаке, поэтому локально она (и её заметки) тоже остались. */
class FolderDeleteException(cause: Throwable) : Exception(cause)
