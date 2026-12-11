package com.belonozhko.notetakingapp.domain.exceptions

/** Папку не удалось создать в облаке, поэтому локально она тоже не сохранена. */
class FolderSaveException(cause: Throwable) : Exception(cause)
