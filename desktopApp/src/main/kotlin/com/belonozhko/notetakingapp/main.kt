package com.belonozhko.notetakingapp

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

/** Иконка окна и панели задач; исходник — desktopApp/icons/app_icon.svg. */
private fun appIcon(): BitmapPainter? =
    Thread.currentThread().contextClassLoader
        ?.getResourceAsStream("app_icon.png")
        ?.use { BitmapPainter(loadImageBitmap(it)) }

fun main() {
    val icon = appIcon()
    application { AppWindow(icon) }
}

@Composable
private fun ApplicationScope.AppWindow(icon: BitmapPainter?) {
    val state = rememberWindowState(
        size = DpSize(600.dp, 1200.dp)
    )
    Window(
        onCloseRequest = ::exitApplication,
        title = "NoteTakingApp",
        icon = icon,
        state = state
    ) {
        App()
    }
}