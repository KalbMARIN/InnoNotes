package com.belonozhko.notetakingapp.presentation.ui

import androidx.compose.runtime.Composable

expect class ImagePickerLauncher {
    fun launch()
}

@Composable
expect fun rememberImagePicker(onImagePicked: (String?) -> Unit): ImagePickerLauncher