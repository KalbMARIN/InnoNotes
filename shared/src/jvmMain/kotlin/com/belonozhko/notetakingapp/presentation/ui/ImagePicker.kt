package com.belonozhko.notetakingapp.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

actual class ImagePickerLauncher(
    private val onLaunch: () -> Unit
) {
    actual fun launch() {
        onLaunch()
    }
}

@Composable
actual fun rememberImagePicker(onImagePicked: (String?) -> Unit): ImagePickerLauncher {
    return remember {
        ImagePickerLauncher(
            onLaunch = {
                val dialog = FileDialog(
                    null as Frame?,
                    "Выберите картинку",
                    FileDialog.LOAD
                ).apply {
                    file = "*.jpg;*.jpeg;*.png;*.webp"
                    isVisible = true
                }

                val file = dialog.file
                val directory = dialog.directory

                if (file != null && directory != null) {
                    val path = File(directory, file).absolutePath
                    onImagePicked("file://$path")
                } else {
                    onImagePicked(null)
                }
            }
        )
    }
}