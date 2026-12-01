package com.found.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core FOUND visual identity tokens
val Porcelain = Color(0xFFF4F0E8)
val PorcelainElevated = Color(0xFFFAF8F3)
val PorcelainBorder = Color(0xFFE2DBCD)

val Carbon = Color(0xFF191817)
val CarbonCanvas = Color(0xFF11100F)
val CarbonElevated = Color(0xFF23211F)
val CarbonBorder = Color(0xFF33302D)
val CarbonMutedLight = Color(0xFF5E5A55)
val CarbonMutedDark = Color(0xFFA7A198)

val Signal = Color(0xFFC65D32)
val SignalBright = Color(0xFFE27345)

val SafeLight = Color(0xFF1D8A56)
val SafeDark = Color(0xFF34D38B)

val LostLight = Color(0xFFC23B3B)
val LostDark = Color(0xFFFF6467)

val HuntLight = Color(0xFF1E6FA8)
val HuntDark = Color(0xFF52A9E8)

@Immutable
data class FoundSemanticColors(
    val canvas: Color,
    val surface: Color,
    val elevated: Color,
    val border: Color,
    val ink: Color,
    val muted: Color,
    val signal: Color,
    val signalTint: Color,
    val safe: Color,
    val safeTint: Color,
    val lost: Color,
    val lostTint: Color,
    val hunt: Color,
    val huntTint: Color,
    val isDark: Boolean
)

private val LightSemantics = FoundSemanticColors(
    canvas = Porcelain,
    surface = PorcelainElevated,
    elevated = Color(0xFFECE6DA),
    border = PorcelainBorder,
    ink = Carbon,
    muted = CarbonMutedLight,
    signal = Signal,
    signalTint = Color(0x1EC65D32),
    safe = SafeLight,
    safeTint = Color(0x1C1D8A56),
    lost = LostLight,
    lostTint = Color(0x1CC23B3B),
    hunt = HuntLight,
    huntTint = Color(0x1C1E6FA8),
    isDark = false
)

private val DarkSemantics = FoundSemanticColors(
    canvas = CarbonCanvas,
    surface = Carbon,
    elevated = CarbonElevated,
    border = CarbonBorder,
    ink = Porcelain,
    muted = CarbonMutedDark,
    signal = SignalBright,
    signalTint = Color(0x26E27345),
    safe = SafeDark,
    safeTint = Color(0x2234D38B),
    lost = LostDark,
    lostTint = Color(0x24FF6467),
    hunt = HuntDark,
    huntTint = Color(0x2252A9E8),
    isDark = true
)

val LocalFoundColors = staticCompositionLocalOf { LightSemantics }

private val LightScheme = lightColorScheme(
    primary = Signal,
    onPrimary = PorcelainElevated,
    background = Porcelain,
    onBackground = Carbon,
    surface = PorcelainElevated,
    onSurface = Carbon,
    surfaceVariant = Color(0xFFECE6DA),
    onSurfaceVariant = CarbonMutedLight,
    outline = PorcelainBorder,
    error = LostLight
)

private val DarkScheme = darkColorScheme(
    primary = SignalBright,
    onPrimary = Carbon,
    background = CarbonCanvas,
    onBackground = Porcelain,
    surface = Carbon,
    onSurface = Porcelain,
    surfaceVariant = CarbonElevated,
    onSurfaceVariant = CarbonMutedDark,
    outline = CarbonBorder,
    error = LostDark
)

@Composable
fun FoundTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val semantics = if (darkTheme) DarkSemantics else LightSemantics
    val materialScheme = if (darkTheme) DarkScheme else LightScheme

    CompositionLocalProvider(LocalFoundColors provides semantics) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = FoundTypography,
            content = content
        )
    }
}
