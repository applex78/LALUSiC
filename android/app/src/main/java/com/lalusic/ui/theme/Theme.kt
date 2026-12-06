package com.lalusic.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun LALUSiCTheme(
    accentHex: String = "#A855F7",
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val accent = accentFromHex(accentHex)
    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = Color.White,
        secondary = AccentSecondary,
        background = Background,
        onBackground = TextPrimary,
        surface = Surface,
        onSurface = TextPrimary,
        surfaceVariant = Card,
        onSurfaceVariant = TextSecondary,
        error = Danger
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = LALUSiCTypography,
        content = content
    )
}
