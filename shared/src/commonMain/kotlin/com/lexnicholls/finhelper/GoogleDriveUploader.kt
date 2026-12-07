package com.lexnicholls.finhelper

import androidx.compose.runtime.Composable

class DriveConsentRequiredException(
    val consentIntent: Any? = null,
    val intentSender: Any? = null
) : Exception("Se requiere autorización interactiva de Google Drive")

data class DriveFolder(
    val id: String,
    val name: String
)

expect suspend fun exportAndUploadToDrive(
    fileName: String,
    bytes: ByteArray,
    year: String = "",
    folderId: String = "",
    folderName: String = ""
): Result<String>

expect suspend fun listDriveFolders(parentId: String = "root"): Result<List<DriveFolder>>

expect suspend fun createDriveFolder(name: String, parentId: String = "root"): Result<DriveFolder>

@Composable
expect fun rememberDriveConsentLauncher(onApproved: () -> Unit): (DriveConsentRequiredException) -> Boolean
