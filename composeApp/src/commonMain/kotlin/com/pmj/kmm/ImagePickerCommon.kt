package com.pmj.kmm

import androidx.compose.runtime.Composable

typealias ImagePickerCallback = (String?) -> Unit

interface ImagePickerLauncher {
    fun launchGallery()
    fun launchCamera()
}

@Composable
expect fun rememberImagePicker(callback: ImagePickerCallback): ImagePickerLauncher
