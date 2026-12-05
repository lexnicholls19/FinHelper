package com.lexnicholls.finhelper

import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val BASE_FOLDER_ID = "" // Replace with your Google Drive root folder ID

actual suspend fun exportAndUploadToDrive(
    fileName: String,
    bytes: ByteArray,
    year: String
): Result<String> = withContext(Dispatchers.IO) {
    var lastError: String? = null
    val extractedYear = year.ifBlank { extractYearFromFileName(fileName) }

    // 1. Obtención de token OAuth con Scope("https://www.googleapis.com/auth/drive")
    var accessToken = getPreference("google_drive_oauth_token", "")
    val activity = getCurrentActivity()
    val userEmail = Backend.currentUserEmail() ?: ""

    if (accessToken.isBlank() && activity != null) {
        try {
            val requestedScopes = listOf(Scope("https://www.googleapis.com/auth/drive"))
            val authorizationRequest = AuthorizationRequest.builder()
                .setRequestedScopes(requestedScopes)
                .build()

            val authorizationResult = Identity.getAuthorizationClient(activity)
                .authorize(authorizationRequest)
                .awaitTask()

            if (authorizationResult.hasResolution()) {
                val pendingIntent = authorizationResult.pendingIntent
                if (pendingIntent != null) {
                    return@withContext Result.failure(
                        DriveConsentRequiredException(
                            consentIntent = null,
                            intentSender = pendingIntent.intentSender
                        )
                    )
                }
            } else if (authorizationResult.accessToken != null) {
                accessToken = authorizationResult.accessToken!!
                savePreference("google_drive_oauth_token", accessToken)
            }
        } catch (e: Exception) {
            lastError = e.message
        }
    }

    if (accessToken.isBlank() && userEmail.isNotBlank()) {
        val ctx = getAppContext()
        if (ctx != null) {
            try {
                accessToken = GoogleAuthUtil.getToken(ctx, userEmail, "oauth2:https://www.googleapis.com/auth/drive")
                if (accessToken.isNotBlank()) {
                    savePreference("google_drive_oauth_token", accessToken)
                }
            } catch (e: UserRecoverableAuthException) {
                return@withContext Result.failure(
                    DriveConsentRequiredException(
                        consentIntent = e.intent
                    )
                )
            } catch (e: Exception) {
                lastError = e.message
            }
        }
    }

    // 2. Subida o Actualización en Google Drive si tenemos accessToken
    if (accessToken.isNotBlank()) {
        try {
            val targetFolderId = fetchYearFolderId(extractedYear, accessToken)
                ?: createYearFolder(extractedYear, accessToken)
                ?: BASE_FOLDER_ID

            val existingFileId = fetchExistingFileId(fileName, targetFolderId, accessToken)

            val uploadResult = if (existingFileId != null) {
                patchFileMedia(existingFileId, bytes, accessToken)
            } else {
                postMultipartFile(fileName, bytes, targetFolderId, accessToken)
            }

            if (uploadResult.isSuccess) {
                return@withContext Result.success("Subido a Google Drive: $fileName")
            } else {
                lastError = uploadResult.exceptionOrNull()?.message ?: "Error al subir archivo a Drive"
            }
        } catch (e: Exception) {
            lastError = e.message ?: "Error de red conectando con Google Drive"
        }
    }

    // 3. Fallback: Guarda copia local en Documentos/Presupuestos Mensuales/$extractedYear/
    return@withContext try {
        val docsFolder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val targetFolder = File(docsFolder, "Presupuestos Mensuales/$extractedYear").apply { if (!exists()) mkdirs() }
        val targetFile = File(targetFolder, fileName)
        targetFile.writeBytes(bytes)
        val reason = lastError?.let { " ($it)" } ?: ""
        Result.failure(Exception("Guardado en Documentos/Presupuestos Mensuales/$extractedYear/$fileName$reason"))
    } catch (e: Exception) {
        Result.failure(Exception("Error al guardar respaldo local: ${e.message}"))
    }
}

@Composable
actual fun rememberDriveConsentLauncher(onApproved: () -> Unit): (DriveConsentRequiredException) -> Boolean {
    val activityResultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onApproved()
        }
    }

    val intentSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onApproved()
        }
    }

    return { exception ->
        val intentSender = exception.intentSender as? IntentSender
        val intent = exception.consentIntent as? Intent

        if (intentSender != null) {
            intentSenderLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            true
        } else if (intent != null) {
            activityResultLauncher.launch(intent)
            true
        } else {
            false
        }
    }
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

private fun fetchYearFolderId(year: String, accessToken: String): String? {
    return try {
        val q = "name = '$year' and mimeType = 'application/vnd.google-apps.folder' and '$BASE_FOLDER_ID' in parents and trashed = false"
        val encodedQ = URLEncoder.encode(q, "UTF-8")
        val url = URL("https://www.googleapis.com/drive/v3/files?q=$encodedQ&fields=files(id)")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("Authorization", "Bearer $accessToken")

        if (conn.responseCode in 200..299) {
            val responseText = conn.inputStream.bufferedReader().use { it.readText() }
            extractIdFromJson(responseText)
        } else null
    } catch (_: Exception) {
        null
    }
}

private fun createYearFolder(year: String, accessToken: String): String? {
    return try {
        val url = URL("https://www.googleapis.com/drive/v3/files")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.setRequestProperty("Authorization", "Bearer $accessToken")
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")

        val jsonBody = "{\"name\":\"$year\",\"mimeType\":\"application/vnd.google-apps.folder\",\"parents\":[\"$BASE_FOLDER_ID\"]}"
        conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }

        if (conn.responseCode in 200..299) {
            val responseText = conn.inputStream.bufferedReader().use { it.readText() }
            extractIdFromJson(responseText)
        } else null
    } catch (_: Exception) {
        null
    }
}

private fun fetchExistingFileId(fileName: String, targetFolderId: String, accessToken: String): String? {
    return try {
        val q = "name = '$fileName' and '$targetFolderId' in parents and trashed = false"
        val encodedQ = URLEncoder.encode(q, "UTF-8")
        val url = URL("https://www.googleapis.com/drive/v3/files?q=$encodedQ&fields=files(id)")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("Authorization", "Bearer $accessToken")

        if (conn.responseCode in 200..299) {
            val responseText = conn.inputStream.bufferedReader().use { it.readText() }
            extractIdFromJson(responseText)
        } else null
    } catch (_: Exception) {
        null
    }
}

private fun patchFileMedia(fileId: String, bytes: ByteArray, accessToken: String): Result<String> {
    return try {
        val url = URL("https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=media")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "PATCH"
        conn.doOutput = true
        conn.setRequestProperty("Authorization", "Bearer $accessToken")
        conn.setRequestProperty("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")

        conn.outputStream.use { it.write(bytes) }

        if (conn.responseCode in 200..299) {
            Result.success("Actualizado en Google Drive ($fileId)")
        } else {
            Result.failure(Exception("Error HTTP ${conn.responseCode} en PATCH"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun postMultipartFile(fileName: String, bytes: ByteArray, targetFolderId: String, accessToken: String): Result<String> {
    return try {
        val boundary = "=====FinHelperBoundary${System.currentTimeMillis()}"
        val url = URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.setRequestProperty("Authorization", "Bearer $accessToken")
        conn.setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")

        val metadataJson = "{\"name\":\"$fileName\",\"mimeType\":\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet\",\"parents\":[\"$targetFolderId\"]}"

        val baos = java.io.ByteArrayOutputStream()

        val p1 = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadataJson\r\n"
        baos.write(p1.toByteArray(Charsets.UTF_8))

        val p2 = "--$boundary\r\nContent-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet\r\n\r\n"
        baos.write(p2.toByteArray(Charsets.UTF_8))

        baos.write(bytes)

        val p3 = "\r\n--$boundary--\r\n"
        baos.write(p3.toByteArray(Charsets.UTF_8))

        val bodyBytes = baos.toByteArray()
        conn.setRequestProperty("Content-Length", bodyBytes.size.toString())

        conn.outputStream.use { out ->
            out.write(bodyBytes)
            out.flush()
        }

        if (conn.responseCode in 200..299) {
            Result.success("Subido a Google Drive ($fileName)")
        } else {
            Result.failure(Exception("Error HTTP ${conn.responseCode} en POST"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun extractIdFromJson(json: String): String? {
    val idIndex = json.indexOf("\"id\"")
    if (idIndex < 0) return null
    val colonIndex = json.indexOf(":", idIndex)
    if (colonIndex < 0) return null
    val startQuote = json.indexOf("\"", colonIndex)
    if (startQuote < 0) return null
    val endQuote = json.indexOf("\"", startQuote + 1)
    if (endQuote < 0) return null
    return json.substring(startQuote + 1, endQuote)
}

private suspend fun <T> Task<T>.awaitTask(): T = suspendCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWith(Result.failure(it)) }
}
