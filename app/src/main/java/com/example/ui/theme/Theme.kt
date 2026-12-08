package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeMode

private val LightColorScheme = lightColorScheme(
    primary = EditorialCharcoal,
    onPrimary = EditorialSurface,
    primaryContainer = EditorialSurfaceVariant,
    onPrimaryContainer = EditorialCharcoal,
    secondary = EditorialTerracotta,
    onSecondary = EditorialSurface,
    secondaryContainer = EditorialTerracotta.copy(alpha = 0.14f),
    onSecondaryContainer = EditorialTerracotta,
    tertiary = EditorialOlive,
    onTertiary = EditorialSurface,
    background = EditorialPaper,
    onBackground = EditorialCharcoal,
    surface = EditorialSurface,
    onSurface = EditorialCharcoal,
    surfaceVariant = EditorialSurfaceVariant,
    onSurfaceVariant = EditorialMutedInk,
    outline = EditorialDivider,
    outlineVariant = EditorialDivider.copy(alpha = 0.6f),
    error = EditorialError
)

private val DarkColorScheme = darkColorScheme(
    primary = AtelierIvory,
    onPrimary = AtelierBlack,
    primaryContainer = AtelierSurfaceVariant,
    onPrimaryContainer = AtelierIvory,
    secondary = AtelierTerracotta,
    onSecondary = AtelierBlack,
    secondaryContainer = AtelierTerracotta.copy(alpha = 0.2f),
    onSecondaryContainer = AtelierTerracotta,
    tertiary = AtelierOlive,
    onTertiary = AtelierBlack,
    background = AtelierBlack,
    onBackground = AtelierIvory,
    surface = AtelierCharcoal,
    onSurface = AtelierIvory,
    surfaceVariant = AtelierSurfaceVariant,
    onSurfaceVariant = AtelierMutedIvory,
    outline = AtelierDivider,
    outlineVariant = AtelierDivider.copy(alpha = 0.6f)
)

val ThreadVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

@Composable
fun ThreadVaultTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (useDark) DarkColorScheme else LightColorScheme,
        typography = ThreadVaultTypography,
        shapes = ThreadVaultShapes,
        content = content
    )
}
