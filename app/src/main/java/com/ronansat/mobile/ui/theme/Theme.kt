package com.ronansat.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Warm Studio app theme. Maps brand tokens to Material 3 roles with no purple baseline
 * and no white text on gold. Supports complete light and dark palettes.
 * Syllabus: Ch6 Material Design theming in Compose
 */

private val LightColorScheme = lightColorScheme(
    primary = Brand,
    onPrimary = OnBrand,
    primaryContainer = BrandTintLight,
    onPrimaryContainer = InkLight,
    secondary = InkLight,
    onSecondary = SurfaceLight,
    secondaryContainer = SurfaceInsetLight,
    onSecondaryContainer = InkLight,
    tertiary = InfoLight,
    onTertiary = SurfaceLight,
    tertiaryContainer = PastelSkyLight,
    onTertiaryContainer = InkLight,
    background = PaperBgLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = SurfaceInsetLight,
    onSurfaceVariant = InkMutedLight,
    surfaceContainer = SurfaceInsetLight,
    surfaceContainerHigh = SurfaceRaisedLight,
    surfaceContainerLow = PaperBgLight,
    outline = BorderStrongLight,
    outlineVariant = BorderLight,
    error = DangerLight,
    onError = SurfaceLight,
    errorContainer = PastelRoseLight,
    onErrorContainer = InkLight,
    scrim = ScrimLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = Brand,
    onPrimary = OnBrand,
    primaryContainer = BrandTintDark,
    onPrimaryContainer = InkDark,
    secondary = InkDark,
    onSecondary = SurfaceDark,
    secondaryContainer = SurfaceInsetDark,
    onSecondaryContainer = InkDark,
    tertiary = InfoDark,
    onTertiary = SurfaceDark,
    tertiaryContainer = PastelSkyDark,
    onTertiaryContainer = InkDark,
    background = PaperBgDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = SurfaceInsetDark,
    onSurfaceVariant = InkMutedDark,
    surfaceContainer = SurfaceInsetDark,
    surfaceContainerHigh = SurfaceRaisedDark,
    surfaceContainerLow = PaperBgDark,
    outline = BorderStrongDark,
    outlineVariant = BorderDark,
    error = DangerDark,
    onError = SurfaceDark,
    errorContainer = PastelRoseDark,
    onErrorContainer = InkDark,
    scrim = ScrimDark,
)

/**
 * Extra Warm Studio roles that have no direct Material 3 slot.
 * Syllabus: Ch6 Material Design theming in Compose
 */
@Immutable
data class RonanSatExtraColors(
    val brandStrong: Color,
    val success: Color,
    val info: Color,
    val pastelSky: Color,
    val pastelMint: Color,
    val pastelLavender: Color,
    val pastelPeach: Color,
    val pastelButter: Color,
    val pastelRose: Color,
)

private val LightExtraColors = RonanSatExtraColors(
    brandStrong = BrandStrongLight,
    success = SuccessLight,
    info = InfoLight,
    pastelSky = PastelSkyLight,
    pastelMint = PastelMintLight,
    pastelLavender = PastelLavenderLight,
    pastelPeach = PastelPeachLight,
    pastelButter = PastelButterLight,
    pastelRose = PastelRoseLight,
)

private val DarkExtraColors = RonanSatExtraColors(
    brandStrong = BrandStrongDark,
    success = SuccessDark,
    info = InfoDark,
    pastelSky = PastelSkyDark,
    pastelMint = PastelMintDark,
    pastelLavender = PastelLavenderDark,
    pastelPeach = PastelPeachDark,
    pastelButter = PastelButterDark,
    pastelRose = PastelRoseDark,
)

private val LocalRonanSatExtraColors = compositionLocalOf { LightExtraColors }

/** Extra Warm Studio colors for the current theme. */
val MaterialTheme.ronanSatExtra: RonanSatExtraColors
    @Composable
    @ReadOnlyComposable
    get() = LocalRonanSatExtraColors.current

/**
 * Applies the Warm Studio theme around [content].
 *
 * @param darkTheme whether to use the dark palette; defaults to the system setting.
 */
@Composable
fun RonanSatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors
    CompositionLocalProvider(LocalRonanSatExtraColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RonanSatTypography,
            shapes = RonanSatShapes,
            content = content,
        )
    }
}
