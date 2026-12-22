package com.pwojtowicz.buybuddies.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// background is the teal canvas behind headers and bars; surface is the sheet that holds content.
// surfaceTint equals surface so raised components keep the surface colour.
private val LightColorPalette = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealOnContainer,
    secondary = TealPrimary,
    onSecondary = Color.White,
    secondaryContainer = TealContainer,
    onSecondaryContainer = TealOnContainer,
    background = TealCanvas,
    onBackground = Color.White,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = InkMuted,
    surfaceTint = Color.White,
    outline = InkMuted,
    outlineVariant = Hairline,
    inverseSurface = SnackbarDark,
    inverseOnSurface = InkDark,
    inversePrimary = SnackbarAction,
    error = ErrorRed,
    onError = Color.White
)

private val DarkColorPalette = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = TealOnContainer,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealContainer,
    secondary = TealPrimaryDark,
    onSecondary = TealOnContainer,
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = TealContainer,
    background = TealCanvasDark,
    onBackground = Color.White,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = SurfaceMutedDark,
    onSurfaceVariant = InkMutedDark,
    surfaceTint = SurfaceDark,
    outline = InkMutedDark,
    outlineVariant = HairlineDark,
    inverseSurface = InkDark,
    inverseOnSurface = Ink,
    inversePrimary = TealPrimary,
    error = ErrorRedDark,
    onError = Color(0xFF690005)
)

@Composable
fun BuyBuddiesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorPalette else LightColorPalette
    val view = LocalView.current

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        // The app draws behind both bars: the top is always teal, the bottom is the surface colour
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = !darkTheme
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
