package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class MaxSemanticColors(
    val warning: Color,
    val warningContainer: Color,
    val success: Color,
    val successContainer: Color,
    val recording: Color,
    val border: Color,
    val textDisabled: Color,
    val summaryTint: Color,
    val onSummaryTint: Color,
    val waveformInactive: Color,
)

@Immutable
data class MaxSpacingTokens(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val screenHorizontal: Dp = 16.dp,
    val cardPadding: Dp = 16.dp,
)

private val LightSemanticColors = MaxSemanticColors(
    warning = StatusAmberLight,
    warningContainer = StatusAmberContainerLight,
    success = StatusEmeraldLight,
    successContainer = StatusEmeraldContainerLight,
    recording = StatusRecordingLight,
    border = MaxLightOutlineVariant,
    textDisabled = MaxLightTextDisabled,
    summaryTint = SummaryMintLight,
    onSummaryTint = SummaryOnMint,
    waveformInactive = WaveformInactiveLight,
)

private val DarkSemanticColors = MaxSemanticColors(
    warning = StatusAmberDark,
    warningContainer = StatusAmberContainerDark,
    success = StatusEmeraldDark,
    successContainer = StatusEmeraldContainerDark,
    recording = StatusRecordingDark,
    border = MaxDarkOutlineVariant,
    textDisabled = MaxDarkTextDisabled,
    summaryTint = SummaryMintDark,
    onSummaryTint = SummaryOnMint,
    waveformInactive = WaveformInactiveDark,
)

val LocalMaxSemanticColors = staticCompositionLocalOf { DarkSemanticColors }
val LocalMaxColorPalette = staticCompositionLocalOf { MaxColorPalette.DEFAULT }
val LocalMaxSpacing = staticCompositionLocalOf { MaxSpacingTokens() }

fun buildMaxColorScheme(
    palette: MaxColorPalette,
    darkTheme: Boolean,
): ColorScheme {
    val tokens = if (darkTheme) palette.dark else palette.light
    return if (darkTheme) {
        darkColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            primaryContainer = tokens.primaryContainer,
            onPrimaryContainer = tokens.onPrimaryContainer,
            secondary = tokens.secondary,
            onSecondary = tokens.onSecondary,
            secondaryContainer = tokens.secondaryContainer,
            onSecondaryContainer = tokens.onSecondaryContainer,
            tertiary = tokens.tertiary,
            onTertiary = tokens.onTertiary,
            tertiaryContainer = tokens.tertiaryContainer,
            onTertiaryContainer = tokens.onTertiaryContainer,
            error = MaxDarkError,
            onError = MaxDarkOnError,
            errorContainer = MaxDarkErrorContainer,
            onErrorContainer = MaxDarkOnErrorContainer,
            background = MaxDarkBackground,
            onBackground = MaxDarkTextPrimary,
            surface = MaxDarkSurface,
            onSurface = MaxDarkTextPrimary,
            surfaceVariant = MaxDarkSurfaceContainer,
            onSurfaceVariant = MaxDarkTextSecondary,
            surfaceContainerLowest = MaxDarkBackground,
            surfaceContainerLow = MaxDarkSurfaceContainerLow,
            surfaceContainer = MaxDarkSurfaceContainer,
            surfaceContainerHigh = MaxDarkSurfaceContainerHigh,
            surfaceContainerHighest = MaxDarkSurfaceContainerHighest,
            outline = MaxDarkOutline,
            outlineVariant = MaxDarkOutlineVariant,
        )
    } else {
        lightColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            primaryContainer = tokens.primaryContainer,
            onPrimaryContainer = tokens.onPrimaryContainer,
            secondary = tokens.secondary,
            onSecondary = tokens.onSecondary,
            secondaryContainer = tokens.secondaryContainer,
            onSecondaryContainer = tokens.onSecondaryContainer,
            tertiary = tokens.tertiary,
            onTertiary = tokens.onTertiary,
            tertiaryContainer = tokens.tertiaryContainer,
            onTertiaryContainer = tokens.onTertiaryContainer,
            error = MaxLightError,
            onError = MaxLightOnError,
            errorContainer = MaxLightErrorContainer,
            onErrorContainer = MaxLightOnErrorContainer,
            background = MaxLightBackground,
            onBackground = MaxLightTextPrimary,
            surface = MaxLightSurface,
            onSurface = MaxLightTextPrimary,
            surfaceVariant = MaxLightSurfaceContainerLow,
            onSurfaceVariant = MaxLightTextSecondary,
            surfaceContainerLowest = MaxLightSurface,
            surfaceContainerLow = MaxLightSurfaceContainerLow,
            surfaceContainer = MaxLightSurfaceContainer,
            surfaceContainerHigh = MaxLightSurfaceContainerHigh,
            surfaceContainerHighest = MaxLightSurfaceContainerHighest,
            outline = MaxLightOutline,
            outlineVariant = MaxLightOutlineVariant,
        )
    }
}

val MaxShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(10.dp),
)

@Composable
fun MaxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: MaxColorPalette = MaxColorPalette.DEFAULT,
    content: @Composable () -> Unit,
) {
    val colorScheme = buildMaxColorScheme(palette = palette, darkTheme = darkTheme)
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(
        LocalMaxSemanticColors provides semanticColors,
        LocalMaxColorPalette provides palette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MaxTypography,
            shapes = MaxShapes,
            content = content,
        )
    }
}

object MaxThemeDefaults {
    val semanticColors: MaxSemanticColors
        @Composable get() = LocalMaxSemanticColors.current

    val activePalette: MaxColorPalette
        @Composable get() = LocalMaxColorPalette.current

    val spacing: MaxSpacingTokens
        @Composable get() = LocalMaxSpacing.current
}
