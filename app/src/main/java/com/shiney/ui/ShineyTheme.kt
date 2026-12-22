package com.shiney.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ---- Lyra-inspired cosmic dark palette ----
val ShineyBackground = Color(0xFF05070A)   // deep near-black navy
val ShineySurface = Color(0xFF0B1120)     // deep navy surface
val ShineySurfaceHigh = Color(0xFF131B30) // slightly lighter navy
val ShineyCyan = Color(0xFF22D3EE)        // neon cyan
val ShineyBlue = Color(0xFF3B82F6)        // soft blue
val ShineyPurple = Color(0xFF8B5CF6)      // neon violet
val ShineyPink = Color(0xFFF472B6)        // soft pink
val ShineyEmerald = Color(0xFF10B981)     // emerald
val ShineyGold = Color(0xFFFBBF24)        // soft gold
val ShineyAmber = Color(0xFFF59E0B)       // amber
val ShineyRed = Color(0xFFF87171)         // soft red
val ShineyText = Color(0xFFF8FAFC)        // near-white text
val ShineyMuted = Color(0xFF94A3B8)       // slate muted

// Deep cosmic gradient for backgrounds
val ShineyCosmicGradient = listOf(
    Color(0xFF02040A),
    Color(0xFF0B1120),
    Color(0xFF0F172A)
)

private val ShineyColorScheme = darkColorScheme(
    primary = ShineyPurple,
    onPrimary = Color.White,
    secondary = ShineyCyan,
    tertiary = ShineyGold,
    background = ShineyBackground,
    onBackground = ShineyText,
    surface = ShineySurface,
    onSurface = ShineyText,
    surfaceVariant = ShineySurfaceHigh,
    onSurfaceVariant = ShineyMuted,
    outline = Color(0x40FFFFFF)
)

@Composable
fun ShineyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ShineyColorScheme, content = content)
}
