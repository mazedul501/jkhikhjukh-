package com.example.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val HindSiliguriFontFamily = FontFamily(
    Font(R.font.hind_siliguri, FontWeight.Normal),
    Font(R.font.hind_siliguri, FontWeight.Medium),
    Font(R.font.hind_siliguri, FontWeight.SemiBold),
    Font(R.font.hind_siliguri, FontWeight.Bold)
)

val NotoSansBengaliFontFamily = FontFamily(
    Font(R.font.noto_sans_bengali, FontWeight.Normal),
    Font(R.font.noto_sans_bengali, FontWeight.Medium),
    Font(R.font.noto_sans_bengali, FontWeight.SemiBold),
    Font(R.font.noto_sans_bengali, FontWeight.Bold)
)

val PlayfairDisplayFontFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

/**
 * Bundled fonts selectable inside Creative Studio & Lyrics Video Maker.
 * Supports both Jetpack Compose preview and Android Canvas (MediaCodec export) rendering.
 */
enum class StudioFont(
    val key: String,
    val displayName: String,
    val bengaliReady: Boolean,
    val composeFontFamily: FontFamily,
    @FontRes val fontResId: Int
) {
    HIND_SILIGURI(
        key = "hind_siliguri",
        displayName = "Hind Siliguri (বাংলা + EN)",
        bengaliReady = true,
        composeFontFamily = HindSiliguriFontFamily,
        fontResId = R.font.hind_siliguri
    ),
    NOTO_BENGALI(
        key = "noto_bengali",
        displayName = "Noto Sans Bengali (বাংলা)",
        bengaliReady = true,
        composeFontFamily = NotoSansBengaliFontFamily,
        fontResId = R.font.noto_sans_bengali
    ),
    OUTFIT(
        key = "outfit",
        displayName = "Outfit Modern",
        bengaliReady = false,
        composeFontFamily = OutfitFontFamily,
        fontResId = R.font.outfit
    ),
    PLUS_JAKARTA(
        key = "plus_jakarta",
        displayName = "Plus Jakarta Sans",
        bengaliReady = false,
        composeFontFamily = PlusJakartaSansFontFamily,
        fontResId = R.font.plus_jakarta_sans
    ),
    PLAYFAIR(
        key = "playfair",
        displayName = "Playfair Editorial",
        bengaliReady = false,
        composeFontFamily = PlayfairDisplayFontFamily,
        fontResId = R.font.playfair_display
    ),
    JETBRAINS_MONO(
        key = "jetbrains_mono",
        displayName = "JetBrains Mono",
        bengaliReady = false,
        composeFontFamily = JetBrainsMonoFontFamily,
        fontResId = R.font.jetbrains_mono
    );

    fun loadAndroidTypeface(context: Context, bold: Boolean = false, italic: Boolean = false): Typeface {
        val base = runCatching {
            ResourcesCompat.getFont(context, fontResId)
        }.getOrNull() ?: Typeface.SANS_SERIF
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Typeface.create(base, style)
    }

    companion object {
        fun fromKey(key: String): StudioFont =
            entries.firstOrNull { it.key == key } ?: HIND_SILIGURI

        /**
         * Returns a Bengali-capable font when the text contains Bengali Unicode code points
         * (U+0980..U+09FF) so যুক্তাক্ষর and mixed Bengali-English always shape accurately.
         */
        fun resolveForText(key: String, text: String): StudioFont {
            val selected = fromKey(key)
            val hasBengali = text.any { it in '\u0980'..'\u09FF' }
            return if (hasBengali && !selected.bengaliReady) HIND_SILIGURI else selected
        }
    }
}

val SonoraTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.25.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)
