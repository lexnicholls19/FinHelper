package com.lexnicholls.finhelper

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

expect fun todayDateString(): String

expect fun isNotificationListenerEnabled(): Boolean

expect fun openNotificationListenerSettings()

expect fun isDesktopPlatform(): Boolean

expect fun savePreference(key: String, value: String)

expect fun getPreference(key: String, defaultValue: String): String

expect fun savePreference(key: String, value: Boolean)

expect fun getPreference(key: String, defaultValue: Boolean): Boolean

expect fun zipBytes(entries: Map<String, ByteArray>): ByteArray

@androidx.compose.runtime.Composable
expect fun BackHandler(enabled: Boolean = true, onBack: () -> Unit)

expect fun generateUuid(): String

@androidx.compose.runtime.Composable
expect fun ResponsiveAppWrapper(content: @androidx.compose.runtime.Composable () -> Unit)

