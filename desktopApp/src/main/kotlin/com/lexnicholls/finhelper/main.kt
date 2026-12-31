package com.lexnicholls.finhelper

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dimension

fun main() = application {
    val windowState = rememberWindowState(width = 1280.dp, height = 850.dp)
    Window(
        onCloseRequest = ::exitApplication,
        title = "FinHelper",
        icon = painterResource("icon.png"),
        state = windowState,
        undecorated = false,
        resizable = true
    ) {
        window.minimumSize = Dimension(480, 600)
        LaunchedEffect(window) {
            applyWindowsNativeTitleBarTheme(window)
        }
        App()
    }
}

fun applyWindowsNativeTitleBarTheme(window: java.awt.Window) {
    if (!System.getProperty("os.name").lowercase().contains("win")) return
    runCatching {
        val keyPath = "Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize"
        val appsUseLightTheme = try {
            com.sun.jna.platform.win32.Advapi32Util.registryGetIntValue(
                com.sun.jna.platform.win32.WinReg.HKEY_CURRENT_USER,
                keyPath,
                "AppsUseLightTheme"
            )
        } catch (_: Exception) {
            0
        }
        val isDarkMode = (appsUseLightTheme == 0)

        val hwnd = com.sun.jna.platform.win32.WinDef.HWND(com.sun.jna.Native.getComponentPointer(window))
        val dwm = com.sun.jna.NativeLibrary.getInstance("dwmapi")
        val dwmSetWindowAttribute = dwm.getFunction("DwmSetWindowAttribute")

        val darkModeBool = com.sun.jna.platform.win32.WinDef.BOOLByReference(
            com.sun.jna.platform.win32.WinDef.BOOL(isDarkMode)
        )

        val res = dwmSetWindowAttribute.invokeInt(arrayOf(
            hwnd,
            20,
            darkModeBool,
            com.sun.jna.platform.win32.WinDef.DWORD(4L)
        ))

        if (res != 0) {
            dwmSetWindowAttribute.invokeInt(arrayOf(
                hwnd,
                19,
                darkModeBool,
                com.sun.jna.platform.win32.WinDef.DWORD(4L)
            ))
        }
    }
}
