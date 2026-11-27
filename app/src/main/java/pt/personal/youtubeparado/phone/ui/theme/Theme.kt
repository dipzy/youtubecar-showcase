package pt.personal.youtubeparado.phone.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColors =
    darkColorScheme(
        primary = BrandRedDark,
        onPrimary = Color(0xFF3E0010),
        primaryContainer = Color(0xFF6A0018),
        onPrimaryContainer = Color(0xFFFFD9DE),
        secondary = BrandTeal,
        onSecondary = Color(0xFF00201D),
        tertiary = Color(0xFF3A2A6B),
        background = SurfaceDim,
        onBackground = Color(0xFFF2F2F2),
        surface = SurfaceDark,
        onSurface = Color(0xFFF0F0F0),
        surfaceVariant = SurfaceContainerDark,
        onSurfaceVariant = Color(0xFFC8C8C8),
        surfaceContainerLowest = Color(0xFF08090C),
        surfaceContainerLow = Color(0xFF16181F),
        surfaceContainer = Color(0xFF1C1F27),
        surfaceContainerHigh = Color(0xFF252831),
        surfaceContainerHighest = Color(0xFF2F333D),
        outline = Color(0xFF454A57),
        outlineVariant = Color(0xFF2C303A),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
    )

private val LightColors =
    lightColorScheme(
        primary = BrandRed,
        onPrimary = BrandOnRed,
        primaryContainer = Color(0xFFFFD9DE),
        onPrimaryContainer = Color(0xFF5C0012),
        secondary = Color(0xFF00897B),
        onSecondary = Color.White,
        tertiary = Color(0xFFF4E6E8),
        background = Color(0xFFF8F8F8),
        onBackground = Color(0xFF1C1B1F),
        surface = Color.White,
        onSurface = Color(0xFF1C1B1F),
        surfaceVariant = Color(0xFFF3ECEE),
        onSurfaceVariant = Color(0xFF524345),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF5F5F5),
        surfaceContainer = Color(0xFFEFEFEF),
        surfaceContainerHigh = Color(0xFFE8E8E8),
        surfaceContainerHighest = Color(0xFFE0E0E0),
        outline = Color(0xFFDDD6D8),
        outlineVariant = Color(0xFFECE6E8),
    )

@Composable
fun YouTubeParadoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.surface.toArgb()
            window.navigationBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}