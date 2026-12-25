package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.ControlMode

private val IshoraColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianBg,
    primaryContainer = ElectricCyanDim,
    onPrimaryContainer = ElectricCyan,
    secondary = OpticalViolet,
    onSecondary = Color.White,
    secondaryContainer = OpticalVioletDim,
    onSecondaryContainer = OpticalViolet,
    tertiary = SignalEmerald,
    onTertiary = ObsidianBg,
    tertiaryContainer = SignalEmeraldDim,
    onTertiaryContainer = SignalEmerald,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorder,
    outlineVariant = SlateSurfaceHighest,
    error = CoralStop,
    onError = Color.White,
    errorContainer = CoralStopDim,
    onErrorContainer = CoralStop,
)

private val IshoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun modeAccentColor(mode: ControlMode): Color = when (mode) {
    ControlMode.AUTO -> SignalEmerald
    ControlMode.HAND -> ElectricCyan
    ControlMode.EYE -> OpticalViolet
    ControlMode.HEAD -> SignalEmerald
}

@Composable
fun modeContainerColor(mode: ControlMode): Color = when (mode) {
    ControlMode.AUTO -> SignalEmeraldDim
    ControlMode.HAND -> ElectricCyanDim
    ControlMode.EYE -> OpticalVioletDim
    ControlMode.HEAD -> SignalEmeraldDim
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = IshoraColorScheme,
        typography = Typography,
        shapes = IshoraShapes,
        content = content,
    )
}
