package com.example.core

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Manages the optional custom app logo selected from the Admin Panel via Android Photo Picker.
 * Stores the image locally in internal app storage so the temporary Nexora AI logo can be
 * swapped with the owner's personal photo at any time and restored cleanly.
 */
object LogoStorageManager {
    private const val LOGO_FILENAME = "nexora_custom_logo.jpg"

    private val _customLogoFile = MutableStateFlow<File?>(null)
    val customLogoFile: StateFlow<File?> = _customLogoFile.asStateFlow()

    private val _logoVersion = MutableStateFlow(0L)
    val logoVersion: StateFlow<Long> = _logoVersion.asStateFlow()

    fun initialize(context: Context) {
        val file = File(context.applicationContext.filesDir, LOGO_FILENAME)
        _customLogoFile.value = if (file.exists() && file.length() > 0L) file else null
    }

    suspend fun saveCustomLogo(context: Context, sourceUri: Uri): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val target = File(context.applicationContext.filesDir, LOGO_FILENAME)
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    target.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Unable to read selected image.")
                _customLogoFile.value = target
                _logoVersion.value = System.currentTimeMillis()
                target
            }
        }

    suspend fun resetToDefaultLogo(context: Context): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val target = File(context.applicationContext.filesDir, LOGO_FILENAME)
                if (target.exists()) {
                    target.delete()
                }
                _customLogoFile.value = null
                _logoVersion.value = System.currentTimeMillis()
            }
        }
}
