package com.stridesync.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PrimaryGreen   = Color(0xFF4CAF50)
val PrimaryOrange  = Color(0xFFFF9800)
val PrimaryRed     = Color(0xFFF44336)
val BackgroundDark = Color(0xFF0D0D1A)
val SurfaceDark    = Color(0xFF1A1A2E)
val OnSurfaceDark  = Color(0xFFE8E8F0)

private val DarkColors = darkColorScheme(
    primary          = Color(0xFF82B1FF),
    onPrimary        = Color(0xFF001966),
    primaryContainer = Color(0xFF002391),
    background       = BackgroundDark,
    surface          = SurfaceDark,
    onBackground     = OnSurfaceDark,
    onSurface        = OnSurfaceDark,
    secondary        = Color(0xFF82D4E8),
    tertiary         = Color(0xFFA5D6A7)
)

private val LightColors = lightColorScheme(
    primary          = Color(0xFF1565C0),
    onPrimary        = Color.White,
    primaryContainer = Color(0xFFD1E4FF),
    background       = Color(0xFFF8F9FF),
    surface          = Color.White,
    onBackground     = Color(0xFF1A1C2E),
    onSurface        = Color(0xFF1A1C2E),
    secondary        = Color(0xFF0077A8),
    tertiary         = Color(0xFF2E7D32)
)

@Composable
fun StrideSyncTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography  = Typography(),
        content     = content
    )
}
