package com.lexnicholls.finhelper

import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import android.os.Environment
import android.util.Log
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

private const val BASE_FOLDER_ID = "" // Replace with your Google Drive root folder ID if needed

actual suspend fun exportAndUploadToDrive(
    fileName: String,
    bytes: ByteArray,
    year: String
): Result<String> = withContext(Dispatchers.IO) {
    val extractedYear = year.ifBlank { extractYearFromFileName(fileName) }
    var lastErrorReason: String? = null

    try {
        var accessToken = obtainAccessToken(forceRefresh = false)
        if (accessToken.isBlank()) {
            accessToken = obtainAccessToken(forceRefresh = true)
        }

        if (accessToken.isNotBlank()) {
            val targetFolderId = fetchYearFolderId(extractedYear, accessToken)
                ?: createYearFolder(extractedYear, accessToken)
                ?: BASE_FOLDER_ID

            val existingFileId = fetchExistingFileId(fileName, targetFolderId, accessToken)

            val uploadResult = executeWithRetry(fileName, bytes, targetFolderId, existingFileId, accessToken)

            if (uploadResult.isSuccess) {
                return@withContext Result.success("Subido a Google Drive: $fileName")
            } else {
                lastErrorReason = uploadResult.exceptionOrNull()?.message ?: "Error al subir archivo a Drive"
            }
        } else {
            lastErrorReason = "No se obtuvo token de autorización para Google Drive"
        }
    } catch (e: DriveConsentRequiredException) {
        return@withContext Result.failure(e)
    } catch (e: Exception) {
        lastErrorReason = e.message ?: "Error al conectar con Google Drive"
    }

    // Fallback: Guarda copia local en Documentos/Presupuestos Mensuales/$extractedYear/
    return@withContext try {
        val docsFolder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val targetFolder = File(docsFolder, "Presupuestos Mensuales/$extractedYear").apply { if (!exists()) mkdirs() }
        val targetFile = File(targetFolder, fileName)
        targetFile.writeBytes(bytes)
        val reason = lastErrorReason?.let { " ($it)" } ?: ""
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

private suspend fun obtainAccessToken(forceRefresh: Boolean = false): String {
    val ctx = getAppContext() ?: return ""
    val userEmail = Backend.currentUserEmail() ?: ""
    var cachedToken = getPreference("google_drive_oauth_token", "")

    if (forceRefresh && cachedToken.isNotBlank()) {
        try {
            GoogleAuthUtil.clearToken(ctx, cachedToken)
            Log.i("FinHelperExport", "Cleared cached expired token from GoogleAuthUtil")
        } catch (e: Exception) {
            Log.w("FinHelperExport", "Failed to clear token: ${e.message}")
        }
        cachedToken = ""
        savePreference("google_drive_oauth_token", "")
    }

    if (!forceRefresh && cachedToken.isNotBlank()) {
        return cachedToken
    }

    // 1. GoogleAuthUtil
    if (userEmail.isNotBlank()) {
        try {
            val scopeStr = "oauth2:https://www.googleapis.com/auth/drive.file https://www.googleapis.com/auth/drive"
            val token = GoogleAuthUtil.getToken(ctx, userEmail, scopeStr)
            if (token.isNotBlank()) {
                savePreference("google_drive_oauth_token", token)
                return token
            }
        } catch (e: UserRecoverableAuthException) {
            throw DriveConsentRequiredException(consentIntent = e.intent)
        } catch (e: Exception) {
            Log.e("FinHelperExport", "GoogleAuthUtil.getToken error: ${e.message}")
        }
    }

    // 2. Identity AuthorizationClient (Google Play Services)
    val activity = getCurrentActivity()
    if (activity != null) {
        try {
            val requestedScopes = listOf(
                Scope("https://www.googleapis.com/auth/drive.file"),
                Scope("https://www.googleapis.com/auth/drive")
            )
            val authorizationRequest = AuthorizationRequest.builder()
                .setRequestedScopes(requestedScopes)
                .build()

            val authorizationResult = Identity.getAuthorizationClient(activity)
                .authorize(authorizationRequest)
                .awaitTask()

            if (authorizationResult.hasResolution() && authorizationResult.pendingIntent != null) {
                throw DriveConsentRequiredException(
                    intentSender = authorizationResult.pendingIntent!!.intentSender
                )
            } else if (authorizationResult.accessToken != null) {
                val token = authorizationResult.accessToken!!
                savePreference("google_drive_oauth_token", token)
                return token
            }
        } catch (e: DriveConsentRequiredException) {
            throw e
        } catch (e: Exception) {
            Log.e("FinHelperExport", "Identity authorize error: ${e.message}")
        }
    }

    return ""
}

private suspend fun executeWithRetry(
    fileName: String,
    bytes: ByteArray,
    targetFolderId: String,
    existingFileId: String?,
    initialToken: String
): Result<String> {
    val token = initialToken

    var result = if (existingFileId != null) {
        patchFileMedia(existingFileId, bytes, token)
    } else {
        postMultipartFile(fileName, bytes, targetFolderId, token)
    }

    // Automatic refresh on 401 Unauthorized
    if (result.isFailure && result.exceptionOrNull()?.message?.contains("401") == true) {
        Log.w("FinHelperExport", "HTTP 401 Unauthorized encountered. Refreshing token and retrying request...")
        val freshToken = obtainAccessToken(forceRefresh = true)
        if (freshToken.isNotBlank()) {
            val targetFolder = fetchYearFolderId(extractYearFromFileName(fileName), freshToken) ?: targetFolderId
            val existingId = fetchExistingFileId(fileName, targetFolder, freshToken)
            result = if (existingId != null) {
                patchFileMedia(existingId, bytes, freshToken)
            } else {
                postMultipartFile(fileName, bytes, targetFolder, freshToken)
            }
        }
    }

    return result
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
        val parentsClause = if (BASE_FOLDER_ID.isNotBlank()) " and '$BASE_FOLDER_ID' in parents" else ""
        val q = "name = '$year' and mimeType = 'application/vnd.google-apps.folder'$parentsClause and trashed = false"
        val encodedQ = URLEncoder.encode(q, "UTF-8")
        val url = URL("https://www.googleapis.com/drive/v3/files?q=$encodedQ&fields=files(id)")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("Authorization", "Bearer $accessToken")

        if (conn.responseCode in 200..299) {
            val responseText = conn.inputStream.bufferedReader().use { it.readText() }
            extractIdFromJson(responseText)
        } else {
            val errorBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Sin detalle de error"
            Log.e("FinHelperExport", "fetchYearFolderId HTTP ${conn.responseCode}: $errorBody")
            null
        }
    } catch (e: Exception) {
        Log.e("FinHelperExport", "fetchYearFolderId exception: ${e.message}")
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

        val parentsJson = if (BASE_FOLDER_ID.isNotBlank()) ",\"parents\":[\"$BASE_FOLDER_ID\"]" else ""
        val jsonBody = "{\"name\":\"$year\",\"mimeType\":\"application/vnd.google-apps.folder\"$parentsJson}"
        conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }

        if (conn.responseCode in 200..299) {
            val responseText = conn.inputStream.bufferedReader().use { it.readText() }
            extractIdFromJson(responseText)
        } else {
            val errorBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Sin detalle de error"
            Log.e("FinHelperExport", "createYearFolder HTTP ${conn.responseCode}: $errorBody")
            null
        }
    } catch (e: Exception) {
        Log.e("FinHelperExport", "createYearFolder exception: ${e.message}")
        null
    }
}

private fun fetchExistingFileId(fileName: String, targetFolderId: String, accessToken: String): String? {
    return try {
        val parentsClause = if (targetFolderId.isNotBlank()) " and '$targetFolderId' in parents" else ""
        val q = "name = '$fileName'$parentsClause and trashed = false"
        val encodedQ = URLEncoder.encode(q, "UTF-8")
        val url = URL("https://www.googleapis.com/drive/v3/files?q=$encodedQ&fields=files(id)")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("Authorization", "Bearer $accessToken")

        if (conn.responseCode in 200..299) {
            val responseText = conn.inputStream.bufferedReader().use { it.readText() }
            extractIdFromJson(responseText)
        } else {
            val errorBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Sin detalle de error"
            Log.e("FinHelperExport", "fetchExistingFileId HTTP ${conn.responseCode}: $errorBody")
            null
        }
    } catch (e: Exception) {
        Log.e("FinHelperExport", "fetchExistingFileId exception: ${e.message}")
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
            val responseText = conn.inputStream.bufferedReader().use { it.readText() }
            Log.d("FinHelperExport", "PATCH success: $responseText")
            Result.success("Actualizado en Google Drive ($fileId)")
        } else {
            val errorBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Sin detalle de error"
            Log.e("FinHelperExport", "PATCH HTTP ${conn.responseCode}: $errorBody")
            Result.failure(Exception("HTTP ${conn.responseCode}: $errorBody"))
        }
    } catch (e: Exception) {
        Log.e("FinHelperExport", "PATCH exception: ${e.message}", e)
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

        val parentsJson = if (targetFolderId.isNotBlank()) ",\"parents\":[\"$targetFolderId\"]" else ""
        val metadataJson = "{\"name\":\"$fileName\",\"mimeType\":\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet\"$parentsJson}"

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
            val responseText = conn.inputStream.bufferedReader().use { it.readText() }
            Log.d("FinHelperExport", "POST success: $responseText")
            Result.success("Subido a Google Drive ($fileName)")
        } else {
            val errorBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Sin detalle de error"
            Log.e("FinHelperExport", "POST HTTP ${conn.responseCode}: $errorBody")
            Result.failure(Exception("HTTP ${conn.responseCode}: $errorBody"))
        }
    } catch (e: Exception) {
        Log.e("FinHelperExport", "POST exception: ${e.message}", e)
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
