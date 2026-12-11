package com.belonozhko.notetakingapp.domain.exceptions

/**
 * Заметки больше нет в облаке или к ней пропал доступ (её удалил другой участник,
 * владелец убрал пользователя из папки). Новая заметка вместо неё не создаётся.
 */
class NoteUnavailableException : Exception()
