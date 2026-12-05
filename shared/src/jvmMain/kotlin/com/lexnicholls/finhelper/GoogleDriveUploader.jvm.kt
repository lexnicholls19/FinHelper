package com.lexnicholls.finhelper

import androidx.compose.runtime.Composable
import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import javax.swing.SwingUtilities

actual suspend fun exportAndUploadToDrive(
    fileName: String,
    bytes: ByteArray,
    year: String
): Result<String> {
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
        return try {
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

    return try {
        var result: Result<String> = Result.failure(Exception("Operación cancelada"))
        if (SwingUtilities.isEventDispatchThread()) {
            result = showSaveFileChooser(fileName, bytes)
        } else {
            SwingUtilities.invokeAndWait {
                result = showSaveFileChooser(fileName, bytes)
            }
        }
        result
    } catch (e: Exception) {
        Result.failure(Exception("Error al seleccionar archivo: ${e.message}"))
    }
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

private fun showSaveFileChooser(fileName: String, bytes: ByteArray): Result<String> {
    val chooser = JFileChooser().apply {
        dialogTitle = "Guardar Respaldo Excel"
        selectedFile = File(fileName)
        fileFilter = FileNameExtensionFilter("Archivos de Excel (*.xlsx)", "xlsx")
    }
    val option = chooser.showSaveDialog(null)
    return if (option == JFileChooser.APPROVE_OPTION) {
        var targetFile = chooser.selectedFile
        if (!targetFile.name.lowercase().endsWith(".xlsx")) {
            targetFile = File(targetFile.parentFile, "${targetFile.name}.xlsx")
        }
        targetFile.writeBytes(bytes)
        Result.success("Guardado exitosamente en: ${targetFile.absolutePath}")
    } else {
        Result.failure(Exception("Operación cancelada por el usuario"))
    }
}
