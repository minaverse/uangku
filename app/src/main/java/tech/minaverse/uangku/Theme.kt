package tech.minaverse.uangku

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class AppLanguage(val code: String, val nativeName: String) {
    ID("id", "Bahasa Indonesia"),
    EN("en", "English"),
    JA("ja", "日本語"),
    ZH("zh", "中文（简体）"),
    AR("ar", "العربية"),
    PT("pt", "Português"),
    ES("es", "Español"),
    JV("jv", "Basa Jawa");

    val isRtl: Boolean get() = this == AR

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ID
    }
}

enum class ThemeMode { LIGHT, DARK, SYSTEM }

/**
 * Gradient themes for the Total Saldo (Total Balance) card.
 * [metaValue] is the persisted value in the meta table
 * ("balance_card_theme") and in JSON backups; unknown values fall back
 * to [INDIGO], which is the original blue-purple gradient.
 * Colors are kept deep enough for white text at every stop.
 */
enum class BalanceCardTheme(val metaValue: String, val colors: List<Color>) {
    INDIGO(
        "indigo",
        listOf(Color(0xFF3E63DD), Color(0xFF5B5BD6), Color(0xFF8B5CF6))
    ),
    OCEAN(
        "ocean",
        listOf(Color(0xFF075985), Color(0xFF0284C7), Color(0xFF0891B2))
    ),
    EMERALD(
        "emerald",
        listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF0D9488))
    ),
    SUNSET(
        "sunset",
        listOf(Color(0xFF9A3412), Color(0xFFC2410C), Color(0xFFBE185D))
    ),
    ROSE(
        "rose",
        listOf(Color(0xFF9D174D), Color(0xFFDB2777), Color(0xFF9333EA))
    ),
    MIDNIGHT(
        "midnight",
        listOf(Color(0xFF111827), Color(0xFF1F2937), Color(0xFF3730A3))
    ),
    // Illustrated themes: same gradient card, plus vector artwork
    // drawn by CardThemeArt (CardArt.kt) over the gradient. Colors
    // mirror the approved tema-kartu-grafis mockup.
    FOREST(
        "forest",
        listOf(Color(0xFF052E16), Color(0xFF14532D), Color(0xFF166534))
    ),
    BEACH(
        "beach",
        listOf(Color(0xFF082F49), Color(0xFF0369A1), Color(0xFF0EA5E9))
    ),
    SAKURA(
        "sakura",
        listOf(Color(0xFF500724), Color(0xFF9D174D), Color(0xFFEC4899))
    ),
    NINJA(
        "ninja",
        listOf(Color(0xFF030712), Color(0xFF111827), Color(0xFF374151))
    ),
    CAR(
        "car",
        listOf(Color(0xFF450A0A), Color(0xFF991B1B), Color(0xFFDC2626))
    ),
    ROBOT(
        "robot",
        listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF155E75))
    ),
    // Custom wallpaper photo (filesDir/card_wallpaper.jpg) overlaid on
    // Home; colors are the Indigo fallback used for the card shadow and
    // the home-screen widget, which always stays on a gradient theme.
    CUSTOM(
        "custom",
        listOf(Color(0xFF3E63DD), Color(0xFF5B5BD6), Color(0xFF8B5CF6))
    );

    val brush: Brush get() = Brush.linearGradient(colors)

    /** True for the illustrated themes drawn by CardThemeArt. */
    val hasArt: Boolean
        get() = this == FOREST || this == BEACH || this == SAKURA ||
            this == NINJA || this == CAR || this == ROBOT

    companion object {
        fun fromMeta(value: String?): BalanceCardTheme =
            entries.firstOrNull { it.metaValue == value } ?: INDIGO
    }
}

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
    /**
     * Gradient Effect toggle: off = public flat solid cards;
     * on = translucent liquid-glass gradient cards + bubbles/sheen
     * on gradient cards + ambient gradient background.
     */
    var glassEnabled: Boolean = true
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

/**
 * Copy with the Gradient Effect flag set (palettes are shared
 * singletons). When enabled, secondary/muted text and dividers are
 * deepened (light) / lightened (dark) so they keep readable contrast
 * on the saturated glass gradient stops: light secondary #596078 is
 * >= 4.5:1 on every light glass stop, vs ~3.0:1 for the flat-mode
 * #7C8299. Always copies when enabling, because the singletons
 * default to glassEnabled = true.
 */
fun Palette.withGlass(enabled: Boolean): Palette {
    if (!enabled && !glassEnabled) return this
    val out = Palette()
    out.isDark = isDark
    out.bg = bg
    out.surface = surface
    out.surfaceVariant = surfaceVariant
    out.border = border
    out.divider = divider
    out.textPrimary = textPrimary
    out.textSecondary = textSecondary
    out.textMuted = textMuted
    out.primary = primary
    out.violet = violet
    out.success = success
    out.successSoft = successSoft
    out.danger = danger
    out.dangerSoft = dangerSoft
    out.warning = warning
    out.warningSoft = warningSoft
    out.chipBg = chipBg
    out.navBg = navBg
    out.navActive = navActive
    out.inputBg = inputBg
    out.inputBgFocused = inputBgFocused
    out.track = track
    out.lavender = lavender
    out.lavenderDeep = lavenderDeep
    out.glassEnabled = enabled
    if (enabled) {
        if (isDark) {
            out.textMuted = Color(0xFFA8AEC6)
            out.divider = Color(0xFF39406E)
        } else {
            out.textSecondary = Color(0xFF596078)
            out.textMuted = Color(0xFF767E99)
            out.divider = Color(0xFFB9C2EA)
        }
    }
    return out
}

val LocalPalette = compositionLocalOf { LightPalette }
val LocalLanguage = compositionLocalOf { AppLanguage.ID }
