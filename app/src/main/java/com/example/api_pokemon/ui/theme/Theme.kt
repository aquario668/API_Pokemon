package com.example.api_pokemon.ui.theme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = PokeGreenPrimary,
    onPrimary = PokeOnPrimary,
    primaryContainer = PokePrimaryContainer,
    onPrimaryContainer = PokeOnPrimaryContainer,
    secondary = PokeBlueSecondary,
    onSecondary = PokeOnSecondary,
    secondaryContainer = PokeSecondaryContainer,
    onSecondaryContainer = PokeOnSecondaryContainer,
    tertiaryContainer = PokeTertiaryContainer,
    onTertiaryContainer = PokeOnTertiaryContainer,
    background = PokeSurfaceLight,
    surface = PokeSurfaceLight,
    surfaceContainerLow = PokeSurfaceContainerLowLight,
    surfaceContainer = PokeSurfaceContainerLight,
    outline = PokeOutlineLight,
    outlineVariant = PokeOutlineVariantLight,
    error = PokeErrorLight,
    onError = PokeOnErrorLight,
    errorContainer = PokeErrorContainerLight,
    onErrorContainer = PokeOnErrorContainerLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = PokePrimaryDark,
    onPrimary = PokeOnPrimaryDark,
    primaryContainer = PokePrimaryContainerDark,
    onPrimaryContainer = PokeOnPrimaryContainerDark,
    secondary = PokeSecondaryDark,
    onSecondary = PokeOnSecondaryDark,
    secondaryContainer = PokeSecondaryContainerDark,
    onSecondaryContainer = PokeOnSecondaryContainerDark,
    tertiaryContainer = PokeTertiaryContainer,
    onTertiaryContainer = PokeOnTertiaryContainer,
    background = PokeSurfaceDark,
    surface = PokeSurfaceDark,
    surfaceContainerLow = PokeSurfaceContainerLowDark,
    surfaceContainer = PokeSurfaceContainerDark,
    outline = PokeOutlineDark,
    outlineVariant = PokeOutlineVariantDark,
    error = PokeErrorLight,
    onError = PokeOnErrorLight,
    errorContainer = PokeErrorContainerLight,
    onErrorContainer = PokeOnErrorContainerLight,
)

@Composable
fun PokeTrainerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PokeTypography,
        shapes = PokeShapes,
        content = content,
    )
}