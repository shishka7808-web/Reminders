package com.reminders.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.reminders.app.R

/**
 * Google Stitch «Reminders Liquid Glass» typography.
 *
 * The Stitch export specifies Red Hat Text (display/headline) and Instrument
 * Sans (title/body/label), but neither ships Cyrillic glyphs — the app UI is
 * Russian. Per the redesign brief both families are replaced by Inter, which
 * covers Cyrillic and matches the geometric character of the originals.
 * Weights map 1:1 to the Stitch fontSize tokens.
 */
val InterFontFamily = FontFamily(
    Font(R.font.inter_400, FontWeight.W400),
    Font(R.font.inter_500, FontWeight.W500),
    Font(R.font.inter_600, FontWeight.W600),
    Font(R.font.inter_700, FontWeight.W700)
)

/** Legacy aliases kept so older call sites keep compiling. */
val RedHatText: FontFamily = InterFontFamily
val InstrumentSans: FontFamily = InterFontFamily

/** Stitch type scale as named styles (data-design-text-token values). */
object StitchText {
    val displayLg = TextStyle(
        fontFamily = RedHatText, fontWeight = FontWeight.W700,
        fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.5).sp
    )
    val displayLgMobile = TextStyle(
        fontFamily = RedHatText, fontWeight = FontWeight.W700,
        fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp
    )
    val headlineLg = TextStyle(
        fontFamily = RedHatText, fontWeight = FontWeight.W700,
        fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.3).sp
    )
    val headlineMd = TextStyle(
        fontFamily = RedHatText, fontWeight = FontWeight.W600,
        fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp
    )
    val titleLg = TextStyle(
        fontFamily = InstrumentSans, fontWeight = FontWeight.W600,
        fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.1).sp
    )
    val titleMd = TextStyle(
        fontFamily = InstrumentSans, fontWeight = FontWeight.W600,
        fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp
    )
    val bodyLg = TextStyle(
        fontFamily = InstrumentSans, fontWeight = FontWeight.W400,
        fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.sp
    )
    val bodyMd = TextStyle(
        fontFamily = InstrumentSans, fontWeight = FontWeight.W400,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp
    )
    val labelLg = TextStyle(
        fontFamily = InstrumentSans, fontWeight = FontWeight.W600,
        fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp
    )
    val labelMd = TextStyle(
        fontFamily = InstrumentSans, fontWeight = FontWeight.W500,
        fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp
    )
    val labelSm = TextStyle(
        fontFamily = InstrumentSans, fontWeight = FontWeight.W600,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.6.sp
    )
}

/**
 * Material3 typography mapped onto the Stitch scale. Slots the app actually
 * uses keep their Stitch family/weight/size; untouched slots fall back to
 * Material3 defaults.
 */
val AppTypography = Typography(
    displayLarge = StitchText.displayLg,
    headlineLarge = StitchText.headlineLg,
    headlineMedium = StitchText.headlineMd,
    headlineSmall = StitchText.headlineMd,
    titleLarge = StitchText.titleLg,
    titleMedium = StitchText.titleMd,
    titleSmall = TextStyle(
        fontFamily = InstrumentSans, fontWeight = FontWeight.W600,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp
    ),
    bodyLarge = StitchText.bodyLg,
    bodyMedium = StitchText.bodyMd,
    bodySmall = StitchText.labelMd,
    labelLarge = StitchText.labelLg,
    labelMedium = StitchText.labelSm,
    labelSmall = StitchText.labelSm
)