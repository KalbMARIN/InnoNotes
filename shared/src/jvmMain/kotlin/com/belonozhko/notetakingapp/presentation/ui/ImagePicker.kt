package com.belonozhko.notetakingapp.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.image_picker_title
import org.jetbrains.compose.resources.stringResource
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
    val title = stringResource(Res.string.image_picker_title)
    return remember(title) {
        ImagePickerLauncher(
            onLaunch = {
                val dialog = FileDialog(
                    null as Frame?,
                    title,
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