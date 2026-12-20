package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// SONORA Obsidian Black & Crimson Glass Dark Palette
val SonoraDarkBg = Color(0xFF060608)
val SonoraDarkBgSecondary = Color(0xFF0E0A0C)
val SonoraDarkSurface = Color(0xFF171014)
val SonoraDarkSurfaceElevated = Color(0xFF26181E)
val SonoraDarkTextPrimary = Color(0xFFFFFFFF)
val SonoraDarkTextSecondary = Color(0xFFD6C5CA)
val SonoraDarkOutline = Color(0xFF6B4C56)

// Glassmorphism Surface Tokens (Dark & Light)
val SonoraDarkGlassTop = Color(0x38321B24)
val SonoraDarkGlassBottom = Color(0xD9100A0D)
val SonoraDarkGlassBorderStart = Color(0x66FFFFFF)
val SonoraDarkGlassBorderEnd = Color(0x3DFF2442)

val SonoraLightGlassTop = Color(0xE6FFFFFF)
val SonoraLightGlassBottom = Color(0xCCF7EEF0)
val SonoraLightGlassBorderStart = Color(0xF2FFFFFF)
val SonoraLightGlassBorderEnd = Color(0x4DD61332)

// SONORA Refined Light Palette (Pearl & Crimson)
val SonoraLightBg = Color(0xFFF8F4F5)
val SonoraLightBgSecondary = Color(0xFFFFFFFF)
val SonoraLightSurface = Color(0xFFF1E8EA)
val SonoraLightSurfaceElevated = Color(0xFFE9DCE0)
val SonoraLightTextPrimary = Color(0xFF140B0E)
val SonoraLightTextSecondary = Color(0xFF524046)
val SonoraLightOutline = Color(0xFFBFA6AF)

// Semantic Status Colors
val SonoraErrorDark = Color(0xFFFF5C72)
val SonoraErrorLight = Color(0xFFC81E38)
val SonoraSuccess = Color(0xFF2CE69B)
val SonoraWarning = Color(0xFFFFB84D)

data class AccentPreset(
    val id: String,
    val name: String,
    val primaryDark: Color,
    val secondaryDark: Color,
    val primaryLight: Color,
    val secondaryLight: Color
)

val SonoraAccentPresets = listOf(
    AccentPreset(
        id = "crimson",
        name = "Obsidian Crimson",
        primaryDark = Color(0xFFFF2442),
        secondaryDark = Color(0xFFFF6E82),
        primaryLight = Color(0xFFD61332),
        secondaryLight = Color(0xFFFF3855)
    ),
    AccentPreset(
        id = "ruby_ember",
        name = "Ruby Ember",
        primaryDark = Color(0xFFFF4D4D),
        secondaryDark = Color(0xFFFF8F85),
        primaryLight = Color(0xFFC62828),
        secondaryLight = Color(0xFFEF5350)
    ),
    AccentPreset(
        id = "violet",
        name = "Sonora Violet",
        primaryDark = Color(0xFF8B75FF),
        secondaryDark = Color(0xFFB7A7FF),
        primaryLight = Color(0xFF6B52F2),
        secondaryLight = Color(0xFF8B75FF)
    ),
    AccentPreset(
        id = "emerald",
        name = "Emerald Wave",
        primaryDark = Color(0xFF2ED997),
        secondaryDark = Color(0xFF8BF0C7),
        primaryLight = Color(0xFF0E9F6E),
        secondaryLight = Color(0xFF2ED997)
    ),
    AccentPreset(
        id = "cyan",
        name = "Cyan Prism",
        primaryDark = Color(0xFF38D4F5),
        secondaryDark = Color(0xFF9BE9FA),
        primaryLight = Color(0xFF0891B2),
        secondaryLight = Color(0xFF38D4F5)
    ),
    AccentPreset(
        id = "amber",
        name = "Amber Glow",
        primaryDark = Color(0xFFFFB74D),
        secondaryDark = Color(0xFFFFDC9E),
        primaryLight = Color(0xFFD97706),
        secondaryLight = Color(0xFFFFB74D)
    )
)

fun findAccentPreset(id: String): AccentPreset =
    SonoraAccentPresets.firstOrNull { it.id == id } ?: SonoraAccentPresets.first()
