package com.belonozhko.notetakingapp

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.belonozhko.notetakingapp.data.local.AppDatabaseHolder
import com.belonozhko.notetakingapp.data.local.createAppDatabase
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    // Desktop: та же фабрика из shared, но actual для JVM кладёт БД в ~/.notetakingapp/
    AppDatabaseHolder.init(createAppDatabase())

    val state = rememberWindowState(
        size = DpSize(600.dp, 1200.dp)
    )
    Window(
        onCloseRequest = ::exitApplication,
        title = "NoteTakingApp",
        state = state
    ) {
        App()
    }
}