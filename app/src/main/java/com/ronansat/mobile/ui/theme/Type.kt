package com.ronansat.mobile.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ronansat.mobile.R

/**
 * Warm Studio typography built from the bundled DM Sans and Bricolage Grotesque fonts.
 * Reading text uses the platform serif family for long passages.
 * Syllabus: Ch6 Material Design theming in Compose
 */

/** Body and UI text. */
private val DmSans = FontFamily(
    Font(R.font.dm_sans_400, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.dm_sans_500, FontWeight.Medium, FontStyle.Normal),
    Font(R.font.dm_sans_600, FontWeight.SemiBold, FontStyle.Normal),
    Font(R.font.dm_sans_700, FontWeight.Bold, FontStyle.Normal),
)

/** Display and headings. */
private val BricolageGrotesque = FontFamily(
    Font(R.font.bricolage_grotesque_600, FontWeight.SemiBold, FontStyle.Normal),
    Font(R.font.bricolage_grotesque_700, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.bricolage_grotesque_800, FontWeight.ExtraBold, FontStyle.Normal),
)

/** Question and passage reading surface. */
val RonanSatReadingStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontWeight = FontWeight.Normal,
    fontSize = 17.sp,
    lineHeight = 25.5.sp,
    letterSpacing = 0.sp,
)

/** Shared [Typography] mapping Warm Studio text appearances to Material 3 roles. */
val RonanSatTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = BricolageGrotesque,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = BricolageGrotesque,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = 0.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = BricolageGrotesque,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
    ),
)
