package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.model.DarkMoonPreset

private val StandardDarkColorScheme = darkColorScheme(
    primary = RoyalPurple,
    onPrimary = Color(0xFF140928),
    primaryContainer = RoyalPurpleDeep,
    onPrimaryContainer = LavenderGlow,
    secondary = SoftLavender,
    onSecondary = Color(0xFF1A0F33),
    secondaryContainer = Color(0xFF2B2045),
    onSecondaryContainer = LavenderGlow,
    tertiary = CrimsonAccent,
    onTertiary = Color.White,
    tertiaryContainer = CrimsonContainer,
    onTertiaryContainer = CrimsonOnContainer,
    background = ObsidianVoid,
    onBackground = Color(0xFFF3EEFF),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF3EEFF),
    surfaceVariant = ObsidianContainer,
    onSurfaceVariant = MutedViolet,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianContainerLow,
    surfaceContainer = ObsidianContainer,
    surfaceContainerHigh = ObsidianContainerHigh,
    outline = OutlineViolet,
    outlineVariant = Color(0xFF2B2142),
    error = CrimsonAccent,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonOnContainer
)

private val DeepVoidColorScheme = StandardDarkColorScheme.copy(
    background = DeepVoidBg,
    surface = DeepVoidSurface,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = DeepVoidSurface,
    surfaceContainer = DeepVoidContainer,
    surfaceContainerHigh = Color(0xFF1C162E),
    primary = Color(0xFF8E63F5),
    onBackground = Color(0xFFE5DEFA),
    onSurface = Color(0xFFE5DEFA)
)

private val CrimsonEclipseColorScheme = StandardDarkColorScheme.copy(
    background = CrimsonEclipseBg,
    surface = CrimsonEclipseSurface,
    surfaceContainerLowest = Color(0xFF070306),
    surfaceContainerLow = CrimsonEclipseSurface,
    surfaceContainer = CrimsonEclipseContainer,
    surfaceContainerHigh = Color(0xFF2D1625),
    primary = Color(0xFFA974FF),
    tertiary = CrimsonAccent,
    outline = Color(0xFF4F263B)
)

@Composable
fun LeitorWordTheme(
    darkMoonEnabled: Boolean = false,
    darkMoonPreset: DarkMoonPreset = DarkMoonPreset.AMETHYST_NIGHT,
    content: @Composable () -> Unit
) {
    val scheme = if (!darkMoonEnabled) {
        StandardDarkColorScheme
    } else {
        when (darkMoonPreset) {
            DarkMoonPreset.DEEP_VOID -> DeepVoidColorScheme
            DarkMoonPreset.AMETHYST_NIGHT -> StandardDarkColorScheme
            DarkMoonPreset.CRIMSON_ECLIPSE -> CrimsonEclipseColorScheme
        }
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = LeitorWordTypography,
        content = content
    )
}
