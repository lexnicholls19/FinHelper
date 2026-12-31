package com.lexnicholls.finhelper

import androidx.compose.runtime.Composable
import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import javax.swing.SwingUtilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

actual suspend fun exportAndUploadToDrive(
    fileName: String,
    bytes: ByteArray,
    year: String,
    folderId: String,
    folderName: String
): Result<String> = withContext(Dispatchers.IO) {
    val extractedYear = if (year.isNotBlank()) year else extractYearFromFileName(fileName)
    val userHome = System.getProperty("user.home") ?: ""

    val candidateDriveRoots = listOf(
        "G:\\Mi unidad",
        "G:\\My Drive",
        "G:\\",
        "$userHome/Google Drive/My Drive",
        "$userHome/Google Drive/Mi unidad",
        "$userHome/Google Drive",
        "$userHome/GoogleDrive"
    )

    val existingGDriveRoot = candidateDriveRoots.map { File(it) }.firstOrNull { it.exists() && it.isDirectory }

    if (existingGDriveRoot != null) {
        return@withContext try {
            val targetDir = File(existingGDriveRoot, "Documentos/Presupuestos Mensuales/$extractedYear").apply {
                if (!exists()) mkdirs()
            }
            val outputFile = File(targetDir, fileName)
            outputFile.writeBytes(bytes)
            Result.success("Guardado en Google Drive: ${outputFile.absolutePath}")
        } catch (e: Exception) {
            Result.failure(Exception("Error al guardar en Google Drive: ${e.message}"))
        }
    }

    return@withContext try {
        val selectedFile = showSaveFileChooser(fileName)
        if (selectedFile != null) {
            selectedFile.writeBytes(bytes)
            Result.success("Guardado exitosamente en: ${selectedFile.absolutePath}")
        } else {
            Result.failure(Exception("Operación cancelada por el usuario"))
        }
    } catch (e: Exception) {
        Result.failure(Exception("Error al seleccionar archivo: ${e.message}"))
    }
}

actual suspend fun listDriveFolders(parentId: String): Result<List<DriveFolder>> = withContext(Dispatchers.IO) {
    Result.success(emptyList())
}

actual suspend fun createDriveFolder(name: String, parentId: String): Result<DriveFolder> = withContext(Dispatchers.IO) {
    Result.failure(Exception("Creación de carpetas en Google Drive disponible en Android"))
}

@Composable
actual fun rememberDriveConsentLauncher(onApproved: () -> Unit): (DriveConsentRequiredException) -> Boolean {
    return { false }
}

private fun extractYearFromFileName(fileName: String): String {
    val withoutExt = fileName.substringBeforeLast(".")
    val parts = withoutExt.split("-")
    if (parts.size >= 2) {
        val possibleYear = parts.last().trim()
        if (possibleYear.length == 4 && possibleYear.all { it.isDigit() }) {
            return possibleYear
        }
    }
    return "2026"
}

private suspend fun showSaveFileChooser(fileName: String): File? = suspendCancellableCoroutine { continuation ->
    SwingUtilities.invokeLater {
        try {
            val chooser = JFileChooser().apply {
                dialogTitle = "Guardar Respaldo Excel"
                selectedFile = File(fileName)
                fileFilter = FileNameExtensionFilter("Archivos de Excel (*.xlsx)", "xlsx")
            }
            val option = chooser.showSaveDialog(null)
            if (option == JFileChooser.APPROVE_OPTION) {
                var targetFile = chooser.selectedFile
                if (!targetFile.name.lowercase().endsWith(".xlsx")) {
                    targetFile = File(targetFile.parentFile, "${targetFile.name}.xlsx")
                }
                continuation.resume(targetFile)
            } else {
                continuation.resume(null)
            }
        } catch (e: Exception) {
            continuation.resumeWithException(e)
        }
    }
}
