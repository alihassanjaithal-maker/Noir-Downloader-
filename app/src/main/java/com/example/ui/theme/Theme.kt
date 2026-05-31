package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = NoirBlack,
    primaryContainer = CardBlack,
    onPrimaryContainer = PureWhite,
    secondary = TextGray,
    onSecondary = PureWhite,
    background = DeepBlack,
    onBackground = PureWhite,
    surface = DarkGray,
    onSurface = PureWhite,
    surfaceVariant = CardBlack,
    onSurfaceVariant = TextGray,
    outline = BorderDark,
    error = PureWhite,
    onError = NoirBlack
)

private val LightColorScheme = lightColorScheme(
    primary = NoirBlack,
    onPrimary = PureWhite,
    primaryContainer = LightGray,
    onPrimaryContainer = NoirBlack,
    secondary = TextGray,
    onSecondary = NoirBlack,
    background = PureWhite,
    onBackground = NoirBlack,
    surface = SuperLightGray,
    onSurface = NoirBlack,
    surfaceVariant = LightGray,
    onSurfaceVariant = TextGray,
    outline = BorderLight,
    error = NoirBlack,
    onError = PureWhite
)

@Composable
fun NoirTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // We enforce our premium monochrome theme instead of Android 12+ dynamic color to respect the B&W requirement.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
