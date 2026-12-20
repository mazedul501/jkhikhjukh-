package com.example.ui.theme

import android.app.Activity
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val key: String, val label: String) {
    DARK("dark", "Obsidian Dark"),
    LIGHT("light", "Frosted Light"),
    SYSTEM("system", "Follow System");

    companion object {
        fun fromKey(key: String): ThemeMode = entries.firstOrNull { it.key == key } ?: DARK
    }
}

val LocalSonoraIsDark = staticCompositionLocalOf { true }

val SonoraShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SonoraTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentId: String = "crimson",
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val accent = findAccentPreset(accentId)
    val context = LocalContext.current

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> darkColorScheme(
            primary = accent.primaryDark,
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = lerp(Color(0xFF1B0C10), accent.primaryDark, 0.38f),
            onPrimaryContainer = Color(0xFFFFE5EA),
            secondary = accent.secondaryDark,
            onSecondary = Color(0xFF1A070B),
            secondaryContainer = lerp(Color(0xFF1F1116), accent.primaryDark, 0.44f),
            onSecondaryContainer = Color(0xFFFFFFFF),
            tertiary = SonoraSuccess,
            onTertiary = Color(0xFF0A1F16),
            background = SonoraDarkBg,
            onBackground = SonoraDarkTextPrimary,
            surface = SonoraDarkBgSecondary,
            onSurface = SonoraDarkTextPrimary,
            surfaceVariant = SonoraDarkSurface,
            onSurfaceVariant = SonoraDarkTextSecondary,
            surfaceContainerLowest = SonoraDarkBg,
            surfaceContainerLow = SonoraDarkBgSecondary,
            surfaceContainer = SonoraDarkSurface,
            surfaceContainerHigh = SonoraDarkSurfaceElevated,
            surfaceContainerHighest = Color(0xFF422A32),
            outline = SonoraDarkOutline,
            outlineVariant = Color(0xFF4F343D),
            error = SonoraErrorDark,
            onError = Color(0xFF2A050A)
        )
        else -> lightColorScheme(
            primary = accent.primaryLight,
            onPrimary = Color.White,
            primaryContainer = lerp(Color.White, accent.primaryLight, 0.16f),
            onPrimaryContainer = Color(0xFF5A0010),
            secondary = accent.secondaryLight,
            onSecondary = Color.White,
            secondaryContainer = lerp(Color.White, accent.primaryLight, 0.22f),
            onSecondaryContainer = Color(0xFF3E0410),
            tertiary = Color(0xFF0E9F6E),
            onTertiary = Color.White,
            background = SonoraLightBg,
            onBackground = SonoraLightTextPrimary,
            surface = SonoraLightBgSecondary,
            onSurface = SonoraLightTextPrimary,
            surfaceVariant = SonoraLightSurface,
            onSurfaceVariant = SonoraLightTextSecondary,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = SonoraLightBg,
            surfaceContainer = SonoraLightSurface,
            surfaceContainerHigh = SonoraLightSurfaceElevated,
            surfaceContainerHighest = Color(0xFFDCC8CF),
            outline = SonoraLightOutline,
            outlineVariant = Color(0xFFD9C6CC),
            error = SonoraErrorLight,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalSonoraIsDark provides isDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SonoraTypography,
            shapes = SonoraShapes,
            content = content
        )
    }
}
