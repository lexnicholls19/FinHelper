package com.lexnicholls.finhelper

import androidx.compose.runtime.Composable

class DriveConsentRequiredException(
    val consentIntent: Any? = null,
    val intentSender: Any? = null
) : Exception("Se requiere autorización interactiva de Google Drive")

expect suspend fun exportAndUploadToDrive(
    fileName: String,
    bytes: ByteArray,
    year: String = ""
): Result<String>

@Composable
expect fun rememberDriveConsentLauncher(onApproved: () -> Unit): (DriveConsentRequiredException) -> Boolean
