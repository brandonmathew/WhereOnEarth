package com.makoallc.whereonearth.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * WhereOnEarth's dark, game-first theme (issue #16, GeoGuessr-style
 * presentation): near-black blue-tinted surfaces, white text, and one
 * bright green accent reserved for the primary action on each screen
 * (Play, Make your guess, Next).
 */
val WoeBackground = Color(0xFF12121C)
val WoeSurface = Color(0xFF1E1E2C)
val WoeSurfaceVariant = Color(0xFF2A2A3C)
val WoeAccent = Color(0xFF00C853)
val WoeOnAccent = Color(0xFFFFFFFF)
val WoeTextDim = Color(0xFFB8B8C8)

/** Translucent dark fill for pills floating over the panorama/map. */
val WoePillBackground = Color(0xCC14141F)

private val WoeColorScheme = darkColorScheme(
    primary = WoeAccent,
    onPrimary = WoeOnAccent,
    background = WoeBackground,
    onBackground = Color.White,
    surface = WoeSurface,
    onSurface = Color.White,
    surfaceVariant = WoeSurfaceVariant,
    onSurfaceVariant = WoeTextDim,
)

@Composable
fun WhereOnEarthTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WoeColorScheme,
        content = content,
    )
}
