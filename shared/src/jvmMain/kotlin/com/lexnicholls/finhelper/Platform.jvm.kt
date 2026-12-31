package com.lexnicholls.finhelper

class JVMPlatform: Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()

actual fun todayDateString(): String {
    return java.time.LocalDate.now().toString()
}

actual fun isNotificationListenerEnabled(): Boolean = true

actual fun openNotificationListenerSettings() {}

actual fun isDesktopPlatform(): Boolean = true

private val preferences: java.util.prefs.Preferences by lazy {
    java.util.prefs.Preferences.userRoot().node("com.lexnicholls.finhelper")
}

actual fun savePreference(key: String, value: String) {
    preferences.put(key, value)
    preferences.flush()
}

actual fun getPreference(key: String, defaultValue: String): String {
    return preferences.get(key, defaultValue)
}

actual fun savePreference(key: String, value: Boolean) {
    preferences.putBoolean(key, value)
    preferences.flush()
}

actual fun getPreference(key: String, defaultValue: Boolean): Boolean {
    return preferences.getBoolean(key, defaultValue)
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
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {}

actual fun generateUuid(): String = java.util.UUID.randomUUID().toString()

@androidx.compose.runtime.Composable
actual fun ResponsiveAppWrapper(content: @androidx.compose.runtime.Composable () -> Unit) {
    content()
}


