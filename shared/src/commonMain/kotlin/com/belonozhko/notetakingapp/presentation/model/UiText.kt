package com.belonozhko.notetakingapp.presentation.model

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Текст для экрана, который мапперы собирают без чтения ресурсов: ключ строки и аргументы.
 * Сама строка на языке устройства получается в Composable через [asString].
 * Аргумент может быть другим [UiText] — например, название месяца внутри шаблона даты.
 */
sealed interface UiText {
    data class Resource(val resource: StringResource, val args: List<Any> = emptyList()) : UiText

    data class Plural(
        val resource: PluralStringResource,
        val quantity: Int,
        val args: List<Any> = emptyList()
    ) : UiText
}

@Composable
fun UiText.asString(): String {
    val resolvedArgs = when (this) {
        is UiText.Resource -> args
        is UiText.Plural -> args
    }.map { if (it is UiText) it.asString() else it }.toTypedArray()

    return when (this) {
        is UiText.Resource -> stringResource(resource, *resolvedArgs)
        is UiText.Plural -> pluralStringResource(resource, quantity, *resolvedArgs)
    }
}

/** Та же строка вне Composable: язык берётся из системного окружения. */
suspend fun UiText.resolve(): String {
    val resolvedArgs = when (this) {
        is UiText.Resource -> args
        is UiText.Plural -> args
    }.map { if (it is UiText) it.resolve() else it }.toTypedArray()

    return when (this) {
        is UiText.Resource -> getString(resource, *resolvedArgs)
        is UiText.Plural -> getPluralString(resource, quantity, *resolvedArgs)
    }
}
