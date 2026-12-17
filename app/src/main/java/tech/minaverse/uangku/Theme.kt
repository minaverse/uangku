package tech.minaverse.uangku

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppLanguage { ID, EN }

enum class ThemeMode { LIGHT, DARK, SYSTEM }

/** Semantic color tokens; screens must use these instead of hardcoded neutrals. */
/** Plain class + apply{} (25-param constructor, mostly wide Color
 * registers, risks the same ART verifier limit as AppStrings). */
class Palette {
    var isDark: Boolean = false
    var bg: Color = Color.Unspecified
    var surface: Color = Color.Unspecified
    var surfaceVariant: Color = Color.Unspecified
    var border: Color = Color.Unspecified
    var divider: Color = Color.Unspecified
    var textPrimary: Color = Color.Unspecified
    var textSecondary: Color = Color.Unspecified
    var textMuted: Color = Color.Unspecified
    var primary: Color = Color.Unspecified
    var violet: Color = Color.Unspecified
    var success: Color = Color.Unspecified
    var successSoft: Color = Color.Unspecified
    var danger: Color = Color.Unspecified
    var dangerSoft: Color = Color.Unspecified
    var warning: Color = Color.Unspecified
    var warningSoft: Color = Color.Unspecified
    var chipBg: Color = Color.Unspecified
    var navBg: Color = Color.Unspecified
    var navActive: Color = Color.Unspecified
    var inputBg: Color = Color.Unspecified
    var inputBgFocused: Color = Color.Unspecified
    var track: Color = Color.Unspecified
    var lavender: Color = Color.Unspecified
    var lavenderDeep: Color = Color.Unspecified
}

val LightPalette = Palette().apply {
    isDark = false
    bg = Color(0xFFF7F8FC)
    surface = Color.White
    surfaceVariant = Color(0xFFF1F3FA)
    border = Color(0xFFE7E9F4)
    divider = Color(0xFFECEEF7)
    textPrimary = Color(0xFF171A2E)
    textSecondary = Color(0xFF7C8299)
    textMuted = Color(0xFFA6ABC0)
    primary = Color(0xFF5B5BD6)
    violet = Color(0xFF7C5CFF)
    success = Color(0xFF12A150)
    successSoft = Color(0xFFE4F6EC)
    danger = Color(0xFFE5484D)
    dangerSoft = Color(0xFFFDECEC)
    warning = Color(0xFFF59E0B)
    warningSoft = Color(0xFFFEF3DF)
    chipBg = Color.White
    navBg = Color.White
    navActive = Color(0xFFEEF0FF)
    inputBg = Color(0xFFFBFBFE)
    inputBgFocused = Color.White
    track = Color(0xFFEEF0F7)
    lavender = Color(0xFFEEF0FF)
    lavenderDeep = Color(0xFFDFE3FF)
}

val DarkPalette = Palette().apply {
    isDark = true
    bg = Color(0xFF0F1222)
    surface = Color(0xFF1A1E33)
    surfaceVariant = Color(0xFF222742)
    border = Color(0xFF262B47)
    divider = Color(0xFF262B47)
    textPrimary = Color(0xFFF4F5FB)
    textSecondary = Color(0xFFB9BED6)
    textMuted = Color(0xFF8B91AD)
    primary = Color(0xFF8B8BF0)
    violet = Color(0xFFA78BFA)
    success = Color(0xFF34D399)
    successSoft = Color(0xFF12352A)
    danger = Color(0xFFFB7185)
    dangerSoft = Color(0xFF3D1D2A)
    warning = Color(0xFFFBBF24)
    warningSoft = Color(0xFF3A2E14)
    chipBg = Color(0xFF1A1E33)
    navBg = Color(0xFF1A1E33)
    navActive = Color(0xFF2A2F52)
    inputBg = Color(0xFF141830)
    inputBgFocused = Color(0xFF1A1E33)
    track = Color(0xFF262B47)
    lavender = Color(0xFF232850)
    lavenderDeep = Color(0xFF2E3566)
}

val LocalPalette = compositionLocalOf { LightPalette }
val LocalLanguage = compositionLocalOf { AppLanguage.ID }
