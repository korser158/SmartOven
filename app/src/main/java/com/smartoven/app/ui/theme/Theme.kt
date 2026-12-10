package com.smartoven.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val OvenDarkColors = darkColorScheme(
    primary = Ember,
    onPrimary = Color(0xFF1C0D05),
    primaryContainer = EmberContainer,
    onPrimaryContainer = OnEmberContainer,

    secondary = Amber,
    onSecondary = Color(0xFF231703),
    secondaryContainer = AmberContainer,
    onSecondaryContainer = Amber,

    tertiary = Frost,
    onTertiary = Color(0xFF04121F),
    tertiaryContainer = FrostContainer,
    onTertiaryContainer = Frost,

    background = Graphite950,
    onBackground = TextPrimary,
    surface = Graphite950,
    onSurface = TextPrimary,
    surfaceVariant = Graphite800,
    onSurfaceVariant = TextSecondary,
    surfaceTint = Color.Transparent,
    inverseSurface = TextPrimary,
    inverseOnSurface = Graphite900,

    outline = Graphite600,
    outlineVariant = Graphite700,

    error = Danger,
    onError = Color(0xFF2A0608),
    errorContainer = DangerContainer,
    onErrorContainer = Color(0xFFFFB4B6),
    scrim = Color(0xCC000000)
)

val OvenShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SmartOvenTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = Graphite950.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = Graphite900.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = OvenDarkColors,
        typography = Typography,
        shapes = OvenShapes,
        content = content
    )
}
