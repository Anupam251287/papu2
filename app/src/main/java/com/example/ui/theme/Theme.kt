package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = CyberGreen,
    onPrimary = Slate100,
    primaryContainer = CyberGreenVariant,
    onPrimaryContainer = Slate100,
    secondary = ElectricBlue,
    onSecondary = Slate100,
    secondaryContainer = ElectricBlueVariant,
    onSecondaryContainer = Slate100,
    background = Slate900,
    onBackground = Slate100,
    surface = Slate800,
    onSurface = Slate100,
    surfaceVariant = Slate700,
    onSurfaceVariant = Slate100,
    error = CrimsonRed,
    onError = Slate100
)

private val LightColorScheme = lightColorScheme(
    primary = CyberGreen,
    onPrimary = Slate900,
    primaryContainer = PastelSage,
    onPrimaryContainer = CyberGreenVariant,
    secondary = ElectricBlue,
    onSecondary = Slate100,
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFFDBEAFE),
    onSecondaryContainer = ElectricBlueVariant,
    background = Slate100,
    onBackground = Slate900,
    surface = androidx.compose.ui.graphics.Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate700,
    error = CrimsonRed,
    onError = androidx.compose.ui.graphics.Color.White
)

private val ColorSchemeBackgroundDefaults = androidx.compose.ui.graphics.Color(0xFFDBEAFE)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Set to false to enforce our beautiful custom Cyber branding!
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
