package com.griffith.smoothdrive.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// The brand: a deep emerald and a fresh green, used for hero areas and gradients.
val BrandDeep = Color(0xFF0B5E46)
val BrandBright = Color(0xFF17A67A)

// One warm accent, used only for harsh events, so they stand out from the greens.
val Amber = Color(0xFFE8A33D)

// A diagonal gradient from deep to bright green. Hero cards use it as a background.
val BrandGradient = Brush.linearGradient(listOf(BrandDeep, BrandBright))

// Light theme: a soft mint-white page with white cards on top.
val LightPrimary = Color(0xFF0F7B5F)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFC4F0DE)
val LightOnPrimaryContainer = Color(0xFF00382A)
val LightSecondary = Color(0xFF3F6F7D)
val LightSecondaryContainer = Color(0xFFD3EBE0)
val LightOnSecondaryContainer = Color(0xFF0B3B2D)
val LightTertiary = Color(0xFFB87A12)
val LightTertiaryContainer = Color(0xFFFFE6BA)
val LightOnTertiaryContainer = Color(0xFF3D2800)
val LightBackground = Color(0xFFF3F9F5)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE2EEE8)
val LightOnSurface = Color(0xFF14201A)
val LightOnSurfaceVariant = Color(0xFF4A5A52)
val LightOutline = Color(0xFF7C8D84)
val LightOutlineVariant = Color(0xFFC9D9D0)
val LightError = Color(0xFFBA3B3B)
val LightErrorContainer = Color(0xFFFFDAD6)

// Dark theme: a deep green-black page with slightly lighter cards.
val DarkPrimary = Color(0xFF6FDBB4)
val DarkOnPrimary = Color(0xFF00382A)
val DarkPrimaryContainer = Color(0xFF005140)
val DarkOnPrimaryContainer = Color(0xFFC4F0DE)
val DarkSecondary = Color(0xFF9BCFDD)
val DarkSecondaryContainer = Color(0xFF1F4A3C)
val DarkOnSecondaryContainer = Color(0xFFD3EBE0)
val DarkTertiary = Color(0xFFF2BE6B)
val DarkTertiaryContainer = Color(0xFF5A3C00)
val DarkOnTertiaryContainer = Color(0xFFFFE6BA)
val DarkBackground = Color(0xFF0D1511)
val DarkSurface = Color(0xFF16201B)
val DarkSurfaceVariant = Color(0xFF2C3A33)
val DarkOnSurface = Color(0xFFDDE6E0)
val DarkOnSurfaceVariant = Color(0xFFBBCAC1)
val DarkOutline = Color(0xFF85948B)
val DarkOutlineVariant = Color(0xFF3A4A42)
val DarkError = Color(0xFFFFB4AB)
val DarkErrorContainer = Color(0xFF7A1F1F)