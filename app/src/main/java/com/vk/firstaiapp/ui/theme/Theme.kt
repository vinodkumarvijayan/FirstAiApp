package com.vk.firstaiapp.ui.theme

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
    primary = IndigoPrimaryDark,
    onPrimary = OnIndigoPrimaryDark,
    primaryContainer = IndigoContainerDark,
    onPrimaryContainer = OnIndigoContainerDark,

    secondary = AndroidGreenDark,
    onSecondary = OnAndroidGreenDark,
    secondaryContainer = AndroidGreenContainerDark,
    onSecondaryContainer = OnAndroidGreenContainerDark,

    tertiary = GeminiGoldDark,
    onTertiary = OnGeminiGoldDark,
    tertiaryContainer = GeminiGoldContainerDark,
    onTertiaryContainer = OnGeminiGoldContainerDark,

    background = BackgroundDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark
)

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimaryLight,
    onPrimary = OnIndigoPrimaryLight,
    primaryContainer = IndigoContainerLight,
    onPrimaryContainer = OnIndigoContainerLight,

    secondary = AndroidGreenLight,
    onSecondary = OnAndroidGreenLight,
    secondaryContainer = AndroidGreenContainerLight,
    onSecondaryContainer = OnAndroidGreenContainerLight,

    tertiary = GeminiRedLight,
    onTertiary = OnGeminiRedLight,
    tertiaryContainer = GeminiRedContainerLight,
    onTertiaryContainer = OnGeminiRedContainerLight,

    background = BackgroundLight,
    surface = SurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight
)

@Composable
fun FirstAiAppTheme(
    // Respect the user's system theme, but default to dark if we can't tell
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false, // Disabled dynamic colors to enforce our custom soothing AI theme
    content: @Composable () -> Unit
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
