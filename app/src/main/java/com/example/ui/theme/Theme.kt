package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    secondary = ElectricGreen,
    tertiary = EnergyVolt,
    background = DeepDarkSlate,
    surface = SurfaceDarkSlate,
    surfaceVariant = ElevatedDarkSlate,
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = OnBackgroundWhite,
    onSurface = OnBackgroundWhite,
    onSurfaceVariant = TextSecondaryMuted,
    error = ErrorCrimson
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00ACC1), // Deep Teal
    secondary = Color(0xFF43A047), // Deep Green
    tertiary = Color(0xFFC0CA33), // Volt Olive
    background = LightBackground,
    surface = LightSurface,
    surfaceVariant = Color(0xFFECEFF1),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF212121),
    onSurface = Color(0xFF212121),
    onSurfaceVariant = Color(0xFF546E7A),
    error = Color(0xFFD32F2F)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Disable dynamic colors to preserve our beautiful hand-crafted EV brand identity
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
