package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class TradeSutraColors(
    val profit: Color,
    val profitContainer: Color,
    val loss: Color,
    val lossContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val cardBorder: Color,
    val elevatedSurface: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val heatmapZero: Color
)

private val LightSemanticColors = TradeSutraColors(
    profit = EmeraldProfit,
    profitContainer = EmeraldSoft,
    loss = CrimsonLoss,
    lossContainer = CrimsonSoft,
    warning = AmberWarn,
    warningContainer = AmberSoft,
    info = IndigoInfo,
    infoContainer = IndigoSoft,
    cardBorder = HairlineLight,
    elevatedSurface = LightElevated,
    textMuted = InkSecondary,
    textSubtle = InkTertiary,
    heatmapZero = Color(0xFFE9EEF4)
)

val LocalTradeColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = TealAccent,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = OnTealContainer,
    secondary = IndigoInfo,
    onSecondary = Color.White,
    secondaryContainer = IndigoSoft,
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = EmeraldProfit,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldSoft,
    onTertiaryContainer = Color(0xFF065F46),
    background = AlabasterBg,
    onBackground = InkPrimary,
    surface = PureWhiteSurface,
    onSurface = InkPrimary,
    surfaceVariant = LightElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhiteSurface,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = LightElevated,
    surfaceContainerHigh = LightHighest,
    surfaceContainerHighest = Color(0xFFD5DCE6),
    outline = HairlineLight,
    outlineVariant = Color(0xFFE5EAF1),
    error = CrimsonLoss,
    onError = Color.White,
    errorContainer = CrimsonSoft,
    onErrorContainer = Color(0xFF881337)
)

val TradeSutraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun TradeSutraTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = true
                controller.isAppearanceLightNavigationBars = true
            }
        }
    }

    CompositionLocalProvider(LocalTradeColors provides LightSemanticColors) {
        MaterialTheme(
            colorScheme = LightColorScheme,
            typography = TradeSutraTypography,
            shapes = TradeSutraShapes,
            content = content
        )
    }
}
