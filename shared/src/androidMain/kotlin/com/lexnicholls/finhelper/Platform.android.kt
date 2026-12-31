package com.lexnicholls.finhelper

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

private var appContext: Context? = null
private var currentActivity: android.app.Activity? = null

fun initPlatformContext(context: Context) {
    appContext = context.applicationContext
}

fun initPlatformActivity(activity: android.app.Activity) {
    currentActivity = activity
    appContext = activity.applicationContext
}

fun getCurrentActivity(): android.app.Activity? = currentActivity
fun getAppContext(): Context? = appContext

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

actual fun todayDateString(): String {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        java.time.LocalDate.now().toString()
    } else {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        sdf.format(java.util.Date())
    }
}

actual fun isNotificationListenerEnabled(): Boolean {
    val ctx = appContext ?: return false
    val flat = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners")
    return flat != null && flat.contains(ctx.packageName)
}

actual fun openNotificationListenerSettings() {
    val ctx = appContext ?: return
    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    ctx.startActivity(intent)
}

actual fun isDesktopPlatform(): Boolean = false

actual fun savePreference(key: String, value: String) {
    val ctx = appContext ?: return
    val sp = ctx.getSharedPreferences("finhelper_settings", Context.MODE_PRIVATE)
    sp.edit().putString(key, value).apply()
}

actual fun getPreference(key: String, defaultValue: String): String {
    val ctx = appContext ?: return defaultValue
    val sp = ctx.getSharedPreferences("finhelper_settings", Context.MODE_PRIVATE)
    return sp.getString(key, defaultValue) ?: defaultValue
}

actual fun savePreference(key: String, value: Boolean) {
    val ctx = appContext ?: return
    val sp = ctx.getSharedPreferences("finhelper_settings", Context.MODE_PRIVATE)
    sp.edit().putBoolean(key, value).apply()
}

actual fun getPreference(key: String, defaultValue: Boolean): Boolean {
    val ctx = appContext ?: return defaultValue
    val sp = ctx.getSharedPreferences("finhelper_settings", Context.MODE_PRIVATE)
    return sp.getBoolean(key, defaultValue)
}

actual fun zipBytes(entries: Map<String, ByteArray>): ByteArray {
    val baos = java.io.ByteArrayOutputStream()
    val zos = java.util.zip.ZipOutputStream(baos)
    for ((name, data) in entries) {
        val entry = java.util.zip.ZipEntry(name).apply {
            method = java.util.zip.ZipEntry.DEFLATED
        }
        zos.putNextEntry(entry)
        zos.write(data)
        zos.closeEntry()
    }
    zos.finish()
    zos.flush()
    return baos.toByteArray()
}

@androidx.compose.runtime.Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
    androidx.activity.compose.BackHandler(enabled = enabled, onBack = onBack)
}

actual fun generateUuid(): String = java.util.UUID.randomUUID().toString()

@androidx.compose.runtime.Composable
actual fun ResponsiveAppWrapper(content: @androidx.compose.runtime.Composable () -> Unit) {
    val currentDensity = androidx.compose.ui.platform.LocalDensity.current
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp

    val fontScale = currentDensity.fontScale.coerceAtMost(1.0f)
    val scaleFactor = if (screenWidthDp < 380) {
        (screenWidthDp / 390f).coerceIn(0.85f, 1.0f)
    } else {
        1.0f
    }
    val adjustedDensity = currentDensity.density * scaleFactor

    val responsiveDensity = androidx.compose.ui.unit.Density(
        density = adjustedDensity,
        fontScale = fontScale
    )

    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides responsiveDensity
    ) {
        content()
    }
}


