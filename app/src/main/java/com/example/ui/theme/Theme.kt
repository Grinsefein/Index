package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = M3LightPrimary,
    onPrimary = M3LightOnPrimary,
    primaryContainer = M3LightPrimaryContainer,
    onPrimaryContainer = M3LightOnPrimaryContainer,
    secondary = M3LightPrimary,
    onSecondary = M3LightOnPrimary,
    secondaryContainer = M3LightSecondaryContainer,
    onSecondaryContainer = M3LightOnSecondaryContainer,
    tertiary = AccentGreen,
    onTertiary = M3LightOnPrimary,
    tertiaryContainer = AccentGreenLight,
    onTertiaryContainer = AccentGreen,
    background = M3LightCanvas,
    onBackground = M3LightText,
    surface = M3LightSurface,
    onSurface = M3LightText,
    surfaceVariant = M3LightSurfaceLow,
    onSurfaceVariant = M3LightMuted,
    surfaceContainerLowest = M3LightSurface,
    surfaceContainerLow = M3LightSurfaceLow,
    surfaceContainer = M3LightContainer,
    surfaceContainerHigh = M3LightContainerHigh,
    surfaceContainerHighest = M3LightContainerHigh,
    outline = M3LightOutline,
    outlineVariant = M3LightOutlineVariant,
    error = M3LightError,
    errorContainer = M3LightErrorContainer,
    onErrorContainer = M3LightOnErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = M3DarkPrimary,
    onPrimary = M3DarkOnPrimary,
    primaryContainer = M3DarkPrimaryContainer,
    onPrimaryContainer = M3DarkOnPrimaryContainer,
    secondary = M3DarkPrimary,
    onSecondary = M3DarkOnPrimary,
    secondaryContainer = M3DarkSecondaryContainer,
    onSecondaryContainer = M3DarkOnSecondaryContainer,
    tertiary = AccentGreenDarkText,
    onTertiary = M3DarkCanvas,
    tertiaryContainer = AccentGreenDarkBg,
    onTertiaryContainer = AccentGreenLight,
    background = M3DarkCanvas,
    onBackground = M3DarkText,
    surface = M3DarkSurface,
    onSurface = M3DarkText,
    surfaceVariant = M3DarkContainer,
    onSurfaceVariant = M3DarkMuted,
    surfaceContainerLowest = M3DarkCanvas,
    surfaceContainerLow = M3DarkSurfaceLow,
    surfaceContainer = M3DarkContainer,
    surfaceContainerHigh = M3DarkContainerHigh,
    surfaceContainerHighest = M3DarkContainerHigh,
    outline = M3DarkOutline,
    outlineVariant = M3DarkOutlineVariant,
    error = M3DarkError,
    errorContainer = M3DarkErrorContainer,
    onErrorContainer = M3DarkOnErrorContainer,
)

private val KinbookShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KinbookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = KinbookTypography,
        shapes = KinbookShapes,
        content = content,
    )
}
