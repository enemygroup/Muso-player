package com.musoplayer.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** App theme. Follows the Dark or Light choice from Appearance settings. */
@Composable
fun MusoTheme(content: @Composable () -> Unit) {
    val scheme = if (MusoPalette.isDark) {
        darkColorScheme(
            primary = MusoColors.Highlight,
            onPrimary = MusoColors.Background,
            background = MusoColors.Background,
            onBackground = MusoColors.TextPrimary,
            surface = MusoColors.CardBackground,
            onSurface = MusoColors.TextPrimary,
            surfaceVariant = MusoColors.BackgroundSecondary,
            onSurfaceVariant = MusoColors.TextSecondary,
            outline = MusoColors.Border,
        )
    } else {
        lightColorScheme(
            primary = MusoColors.Highlight,
            onPrimary = MusoColors.Background,
            background = MusoColors.Background,
            onBackground = MusoColors.TextPrimary,
            surface = MusoColors.CardBackground,
            onSurface = MusoColors.TextPrimary,
            surfaceVariant = MusoColors.BackgroundSecondary,
            onSurfaceVariant = MusoColors.TextSecondary,
            outline = MusoColors.Border,
        )
    }
    // Status and navigation bar icons follow the app theme, not the phone's system theme.
    val view = LocalView.current
    val isDark = MusoPalette.isDark
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
