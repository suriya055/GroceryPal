package com.grocerypal.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = BrandOnPrimary,
    primaryContainer = BrandPrimaryContainer,
    onPrimaryContainer = BrandOnPrimaryContainer,
    secondary = BrandSage,
    onSecondary = BrandOnSage,
    secondaryContainer = BrandSageContainer,
    onSecondaryContainer = BrandOnSageContainer,
    tertiary = BrandAccent,
    onTertiary = BrandOnAccent,
    tertiaryContainer = BrandAccentContainer,
    onTertiaryContainer = BrandOnAccentContainer,
    background = NeutralBackground,
    onBackground = NeutralOnBackground,
    surface = NeutralSurface,
    onSurface = NeutralOnSurface,
    surfaceVariant = NeutralSurfaceVariant,
    onSurfaceVariant = NeutralOnSurfaceVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkBrandPrimary,
    onPrimary = DarkBrandOnPrimary,
    primaryContainer = DarkBrandPrimaryContainer,
    onPrimaryContainer = DarkBrandOnPrimaryContainer,
    secondary = DarkBrandSecondary,
    onSecondary = DarkBrandOnSecondary,
    background = DarkNeutralBackground,
    onBackground = DarkNeutralOnBackground,
    surface = DarkNeutralSurface,
    onSurface = DarkNeutralOnSurface,
    surfaceVariant = DarkNeutralSurfaceVariant,
    onSurfaceVariant = DarkNeutralOnSurfaceVariant
)

@Composable
fun GroceryPalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Disabled by default so app stays brand green on Android 12+
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
