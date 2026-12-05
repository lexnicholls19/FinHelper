package com.lexnicholls.finhelper.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// OLED Dark Theme Palette
val OLED_BG = Color(0xFF0B0B0D)
val OLED_NAV_BG = Color(0xFF111114)
val OLED_SURFACE = Color(0xFF16161A)
val OLED_INPUT_BG = Color(0xFF222228)
val OLED_BORDER = Color(0xFF26262C)
val OLED_TEXT_PRIMARY = Color(0xFFFFFFFF)
val OLED_TEXT_MUTED = Color(0xFFA1A1AA)
val OLED_NAV_INACTIVE = Color(0xFF71717A)
val OLED_GREEN = Color(0xFF22C55E)
val OLED_RED = Color(0xFFEF4444)
val OLED_AMBER = Color(0xFFF59E0B)
val OLED_BLUE = Color(0xFF3B82F6)

val OledColorScheme = darkColorScheme(
    background = OLED_BG,
    surface = OLED_SURFACE,
    surfaceVariant = OLED_SURFACE,
    onBackground = OLED_TEXT_PRIMARY,
    onSurface = OLED_TEXT_PRIMARY,
    onSurfaceVariant = OLED_TEXT_MUTED,
    primary = OLED_GREEN,
    secondary = OLED_BLUE,
    tertiary = OLED_AMBER,
    error = OLED_RED,
    outline = OLED_BORDER
)

val CATEGORY_COLORS = listOf(
    Color(0xFFE57373), Color(0xFF81C784), Color(0xFF64B5F6), Color(0xFFFFD54F),
    Color(0xFFBA68C8), Color(0xFF4DB6AC), Color(0xFFFF8A65), Color(0xFFA1887F),
    Color(0xFF90A4AE), Color(0xFFF06292), Color(0xFFAED581), Color(0xFFFFB74D)
)
