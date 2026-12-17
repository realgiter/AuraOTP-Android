package com.totpvault.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class AuraGlassPalette(
    val isDark: Boolean,
    val bgBase: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val glassSurfaceTop: Color,
    val glassSurfaceBottom: Color,
    val glassDialogSurface: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val glassPillBg: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentBlue: Color,
    val accentEmerald: Color,
    val accentAmber: Color,
    val accentRed: Color,
    val inputFill: Color,
    val divider: Color
)

private val LightGlassPalette = AuraGlassPalette(
    isDark = false,
    bgBase = Color(0xFFEEF2F9),
    orbPrimary = Color(0x667CB8FF),
    orbSecondary = Color(0x55C7A4FF),
    orbTertiary = Color(0x4D8CE7E1),
    glassSurfaceTop = Color(0xCCFFFFFF),
    glassSurfaceBottom = Color(0x99F7FAFF),
    glassDialogSurface = Color(0xEBFAFCFF),
    glassBorderTop = Color(0xF2FFFFFF),
    glassBorderBottom = Color(0x59B8C8E0),
    glassPillBg = Color(0xA6FFFFFF),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textTertiary = Color(0xFF8392A7),
    accentBlue = Color(0xFF007AFF),
    accentEmerald = Color(0xFF28B463),
    accentAmber = Color(0xFFFF9500),
    accentRed = Color(0xFFFF3B30),
    inputFill = Color(0x8CE8EEF7),
    divider = Color(0x260F172A)
)

private val DarkGlassPalette = AuraGlassPalette(
    isDark = true,
    bgBase = Color(0xFF070C18),
    orbPrimary = Color(0x4D1E5AFF),
    orbSecondary = Color(0x406F3CE8),
    orbTertiary = Color(0x380EA5E9),
    glassSurfaceTop = Color(0x36FFFFFF),
    glassSurfaceBottom = Color(0x18FFFFFF),
    glassDialogSurface = Color(0xE8101828),
    glassBorderTop = Color(0x59FFFFFF),
    glassBorderBottom = Color(0x1AFFFFFF),
    glassPillBg = Color(0x29FFFFFF),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFA7B4C9),
    textTertiary = Color(0xFF6B7B93),
    accentBlue = Color(0xFF0A84FF),
    accentEmerald = Color(0xFF30D158),
    accentAmber = Color(0xFFFF9F0A),
    accentRed = Color(0xFFFF453A),
    inputFill = Color(0x24FFFFFF),
    divider = Color(0x24FFFFFF)
)

val LocalAuraGlass = staticCompositionLocalOf { LightGlassPalette }

private val AuraTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp
    )
)

@Composable
fun AuraOtpTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkGlassPalette else LightGlassPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accentBlue,
            onPrimary = Color.White,
            background = palette.bgBase,
            surface = palette.glassDialogSurface,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            error = palette.accentRed
        )
    } else {
        lightColorScheme(
            primary = palette.accentBlue,
            onPrimary = Color.White,
            background = palette.bgBase,
            surface = palette.glassDialogSurface,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            error = palette.accentRed
        )
    }

    CompositionLocalProvider(LocalAuraGlass provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AuraTypography,
            content = content
        )
    }
}
