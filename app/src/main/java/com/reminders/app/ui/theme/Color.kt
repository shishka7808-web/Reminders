package com.reminders.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * ColorOS 17 «Living Flow» palette — violet identity.
 *
 * Kept for backwards compatibility (star gold, aurora orbs, legacy surfaces).
 * The authoritative palette for the UI is the Google Stitch export below.
 */

// ---- Dark theme (legacy) ----
val InkBackground = Color(0xFF141318)
val InkSurface = Color(0xFF25242B)
val GlassHighlight = Color(0xFF35343D)
val AccentBlue = Color(0xFFB49AFF)          // restrained lavender accent
val AccentViolet = Color(0xFFA88BEE)        // soft violet
val AccentCoral = Color(0xFFFF8A64)         // warm orb accent (rare glow)
val StarGold = Color(0xFFFFC93C)
val TextPrimary = Color(0xFFF8F2FF)
val TextSecondary = Color(0xFFBDB9C6)
val GlassBorderLight = Color(0x20FFFFFF)
val GlassBorderStrong = Color(0x35FFFFFF)

// ---- Light theme (legacy) ----
val LightBackground = Color(0xFFF2F2F5)
val LightSurface = Color(0xFFFFFFFF)
val LightTextPrimary = Color(0xFF242229)
val LightTextSecondary = Color(0xFF716E78)
val LightAccentBlue = Color(0xFF6C4BC9)    // deep violet primary (light)
val Color_LightBorder = Color(0x1F000000)

// ---- Aurora orbs (background glow, both themes) ----
val OrbViolet = Color(0xFF7C4DFF)
val OrbLavender = Color(0xFFB388FF)
val OrbCoral = Color(0xFFFF7A59)
val OrbPink = Color(0xFFFF6FB9)

// =====================================================================
// Google Stitch — «Reminders Liquid Glass» design system (source of truth).
// Extracted verbatim from the Stitch project export (30 roles per theme).
// =====================================================================

/** Stitch light theme palette (30 roles). */
object StitchLight {
    val primary = Color(0xFF431DC1)
    val onPrimary = Color(0xFFFFFFFF)
    val primaryContainer = Color(0xFF5B3FD9)
    val onPrimaryContainer = Color(0xFFFFFFFF)
    val secondary = Color(0xFF5F5697)
    val onSecondary = Color(0xFFFFFFFF)
    val secondaryContainer = Color(0xFFE5DEFF)
    val onSecondaryContainer = Color(0xFF1B0E4F)
    val tertiary = Color(0xFF743100)
    val onTertiary = Color(0xFFFFFFFF)
    val tertiaryContainer = Color(0xFF994300)
    val onTertiaryContainer = Color(0xFFFFFFFF)
    val error = Color(0xFFBA1A1A)
    val onError = Color(0xFFFFFFFF)
    val errorContainer = Color(0xFFFFDAD6)
    val onErrorContainer = Color(0xFF93000A)
    val background = Color(0xFFF4EEFC)
    val onBackground = Color(0xFF1C1A23)
    val surface = Color(0xFFFDF8FF)
    val surfaceDim = Color(0xFFDDD8E5)
    val surfaceBright = Color(0xFFFFFFFF)
    val surfaceContainerLowest = Color(0xFFFFFFFF)
    val surfaceContainerLow = Color(0xFFF7F1FF)
    val surfaceContainer = Color(0xFFF1ECF9)
    val surfaceContainerHigh = Color(0xFFEBE6F3)
    val surfaceContainerHighest = Color(0xFFE5E0ED)
    val onSurface = Color(0xFF1C1A23)
    val surfaceVariant = Color(0xFFE5E0F4)
    val onSurfaceVariant = Color(0xFF484555)
    val outline = Color(0xFF787586)
    val outlineVariant = Color(0xFFC9C4D7)
    val inverseSurface = Color(0xFF312F39)
    val inverseOnSurface = Color(0xFFF4EEFC)
    val inversePrimary = Color(0xFFC8BFFF)
    val shadow = Color(0xFF1C1A23)
    val scrim = Color(0xFF1C1A23)

    // Ambient backdrop (CSS .liquid-ambient-bg): base + 5 radial gradients.
    val ambientBase = Color(0xFFDCD6F7)
    val ambientIndigo = Color(0x7A6366F1)   // rgba(99,102,241,0.48)
    val ambientSky = Color(0x8538BDF8)      // rgba(56,189,248,0.52)
    val ambientViolet = Color(0x80C084FC)   // rgba(192,132,252,0.50)
    val ambientPink = Color(0x5CF472B6)     // rgba(244,114,182,0.36)
    val ambientPearl = Color(0xA6FFFFFF)    // rgba(255,255,255,0.65)
}

/** Stitch dark theme palette (30 roles). */
object StitchDark {
    val primary = Color(0xFFC8BFFF)
    val onPrimary = Color(0xFF2E009C)
    val primaryContainer = Color(0xFF5B3FD9)
    val onPrimaryContainer = Color(0xFFFFFFFF)
    val secondary = Color(0xFFC8BFFF)
    val onSecondary = Color(0xFF302765)
    val secondaryContainer = Color(0xFF494080)
    val onSecondaryContainer = Color(0xFFE5DEFF)
    val tertiary = Color(0xFFFFB68E)
    val onTertiary = Color(0xFF542200)
    val tertiaryContainer = Color(0xFF994300)
    val onTertiaryContainer = Color(0xFFFFFFFF)
    val error = Color(0xFFFFB4AB)
    val onError = Color(0xFF690005)
    val errorContainer = Color(0xFF93000A)
    val onErrorContainer = Color(0xFFFFDAD6)
    val background = Color(0xFF14121B)
    val onBackground = Color(0xFFE5E0ED)
    val surface = Color(0xFF14121B)
    val surfaceDim = Color(0xFF14121B)
    val surfaceBright = Color(0xFF3A3842)
    val surfaceContainerLowest = Color(0xFF0E0D16)
    val surfaceContainerLow = Color(0xFF1C1A23)
    val surfaceContainer = Color(0xFF201E28)
    val surfaceContainerHigh = Color(0xFF2B2932)
    val surfaceContainerHighest = Color(0xFF35333D)
    val onSurface = Color(0xFFE5E0ED)
    val surfaceVariant = Color(0xFF484555)
    val onSurfaceVariant = Color(0xFFC9C4D7)
    val outline = Color(0xFF928EA0)
    val outlineVariant = Color(0xFF484555)
    val inverseSurface = Color(0xFFE5E0ED)
    val inverseOnSurface = Color(0xFF312F39)
    val inversePrimary = Color(0xFF5D41DB)
    val shadow = Color(0xFF000000)
    val scrim = Color(0xFF000000)

    // Ambient backdrop (CSS .liquid-ambient-dark-bg): base + radial gradients.
    val ambientBase = Color(0xFF0D0B18)
    val ambientIndigo = Color(0x706366F1)   // rgba(99,102,241,0.44)
    val ambientSky = Color(0x5C0EA5E9)      // rgba(14,165,233,0.36)
    val ambientViolet = Color(0x668B5CF6)   // rgba(139,92,246,0.40)
    val ambientFuchsia = Color(0x3DD946EF)  // rgba(217,70,239,0.24)
    val ambientInk = Color(0x8C1E1B3A)      // rgba(30,27,58,0.55)
}