package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

enum class KitTheme(val title: String, val ink: Color) {
    VOLT("Volt", AccentPrimary), ICE("Buz", Color(0xFF64E5FF)), SOLAR("Güneş", Color(0xFFFFBC59))
}

val LocalLiteMotion = staticCompositionLocalOf { false }

private val FootballLifeColorScheme = darkColorScheme(
    primary = AccentPrimary,
    onPrimary = BackgroundPrimary,
    primaryContainer = SurfaceElevated,
    onPrimaryContainer = TextPrimary,
    secondary = GoldPrimary,
    onSecondary = BackgroundPrimary,
    secondaryContainer = SurfacePrimary,
    onSecondaryContainer = TextPrimary,
    tertiary = AccentBright,
    onTertiary = BackgroundPrimary,
    background = BackgroundPrimary,
    onBackground = TextPrimary,
    surface = SurfacePrimary,
    surfaceContainer = SurfacePrimary,
    surfaceContainerLow = BackgroundSecondary,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceElevated,
    surfaceContainerLowest = BackgroundPrimary,
    surfaceTint = Color.Transparent,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = Negative,
    onError = TextPrimary,
    outline = StrokePremium,
    outlineVariant = StrokePremiumStrong
)

@Composable
fun FootballLifeTheme(
    kit: KitTheme = KitTheme.VOLT,
    lite: Boolean = false,
    content: @Composable () -> Unit
) {
    val ink = animateColorAsState(kit.ink, tween(if (lite) 0 else 240), label = "kit").value
    CompositionLocalProvider(LocalLiteMotion provides lite) {
        MaterialTheme(
            colorScheme = FootballLifeColorScheme.copy(primary = ink, tertiary = ink),
            typography = Typography,
            content = content
        )
    }
}
