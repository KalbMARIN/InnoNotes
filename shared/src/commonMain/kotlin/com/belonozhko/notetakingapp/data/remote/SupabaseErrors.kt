package com.belonozhko.notetakingapp.data.remote

import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException

/**
 * Код ошибки, который функция Supabase передала через `raise exception … using hint = '<код>'`.
 *
 * supabase-kt 3.0.0 не хранит поле `hint` ответа PostgREST отдельно: оно попадает
 * в [RestException.description] как `details ?: hint`. Наши функции не заполняют `details`,
 * поэтому там оказывается ровно код. Для остальных исключений кода нет.
 */
internal val Throwable.serverErrorCode: String?
    get() = (this as? RestException)?.description

/**
 * Запрос не дошёл до сервера: нет сети, не нашёлся хост, истёк таймаут.
 * supabase-kt оборачивает такие сбои в [HttpRequestException], а таймаут пробрасывает как есть.
 */
internal val Throwable.isNetworkFailure: Boolean
    get() = this is HttpRequestException || this is HttpRequestTimeoutException
