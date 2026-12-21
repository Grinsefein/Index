package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Light Material 3 Expressive tonal palette matching Kinbook web theme
val M3LightCanvas = Color(0xFFF8FAFD)
val M3LightSurface = Color(0xFFFFFFFF)
val M3LightSurfaceLow = Color(0xFFF0F4F9)
val M3LightContainer = Color(0xFFE9EEF6)
val M3LightContainerHigh = Color(0xFFDDE3EA)
val M3LightPrimary = Color(0xFF0B57D0)
val M3LightOnPrimary = Color(0xFFFFFFFF)
val M3LightPrimaryContainer = Color(0xFFD3E3FD)
val M3LightOnPrimaryContainer = Color(0xFF041E49)
val M3LightSecondaryContainer = Color(0xFFC2E7FF)
val M3LightOnSecondaryContainer = Color(0xFF001D35)
val M3LightOutline = Color(0xFFC4C7C5)
val M3LightOutlineVariant = Color(0xFFE1E3E1)
val M3LightText = Color(0xFF1F1F1F)
val M3LightMuted = Color(0xFF444746)
val M3LightSubtle = Color(0xFF5E6368)
val M3LightError = Color(0xFFB3261E)
val M3LightErrorContainer = Color(0xFFF9DEDC)
val M3LightOnErrorContainer = Color(0xFF410E0B)

// Dark Material 3 Expressive tonal palette
val M3DarkCanvas = Color(0xFF131314)
val M3DarkSurface = Color(0xFF1E1F20)
val M3DarkSurfaceLow = Color(0xFF1B1C1E)
val M3DarkContainer = Color(0xFF282A2C)
val M3DarkContainerHigh = Color(0xFF333537)
val M3DarkPrimary = Color(0xFFA8C7FA)
val M3DarkOnPrimary = Color(0xFF062E6F)
val M3DarkPrimaryContainer = Color(0xFF0842A0)
val M3DarkOnPrimaryContainer = Color(0xFFD3E3FD)
val M3DarkSecondaryContainer = Color(0xFF004A77)
val M3DarkOnSecondaryContainer = Color(0xFFC2E7FF)
val M3DarkOutline = Color(0xFF444746)
val M3DarkOutlineVariant = Color(0xFF2E3033)
val M3DarkText = Color(0xFFE3E3E3)
val M3DarkMuted = Color(0xFFC4C7C5)
val M3DarkSubtle = Color(0xFF9AA0A6)
val M3DarkError = Color(0xFFF2B8B5)
val M3DarkErrorContainer = Color(0xFF601410)
val M3DarkOnErrorContainer = Color(0xFFF9DEDC)

// Semantic Kinbook accent colors
val AccentGreen = Color(0xFF146C2E)
val AccentGreenLight = Color(0xFFC4EED0)
val AccentGreenDarkText = Color(0xFF6DD58C)
val AccentGreenDarkBg = Color(0xFF0F3D1E)

val AccentAmber = Color(0xFFB06000)
val AccentAmberLight = Color(0xFFFEEFC3)
val AccentAmberDarkText = Color(0xFFFDD663)
val AccentAmberDarkBg = Color(0xFF4A3000)

val AccentViolet = Color(0xFF6D28D9)
val AccentVioletLight = Color(0xFFE8DEF8)
val AccentVioletDarkBg = Color(0xFF4A4458)

val AvatarPalette = listOf(
    "#0B57D0",
    "#0F766E",
    "#146C2E",
    "#B06000",
    "#6D28D9",
    "#BE185D",
    "#0369A1",
    "#374151",
)

val LabelPalette = listOf(
    "#0B57D0",
    "#146C2E",
    "#B06000",
    "#6D28D9",
    "#BE185D",
    "#0F766E",
)

fun parseHexColor(hex: String, fallback: Color = M3LightPrimary): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex.trim()))
}.getOrDefault(fallback)
