package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// NexVerse AI Core Dark Glassmorphism Palette
val NexObsidian = Color(0xFF08090E)
val NexDeepSpace = Color(0xFF10121A)
val NexCardSurface = Color(0xFF171923)
val NexCardGlass = Color(0xCC171923)
val NexElevatedSurface = Color(0xFF1F2230)

val NexPurple = Color(0xFF8B5CF6)
val NexElectricViolet = Color(0xFFA78BFA)
val NexCyan = Color(0xFF06B6D4)
val NexCyanBright = Color(0xFF22D3EE)

val NexTextPrimary = Color(0xFFF5F5F7)
val NexTextSecondary = Color(0xFF9295A5)
val NexBorderSubtle = Color(0x17FFFFFF) // rgba(255,255,255,0.09)
val NexBorderGlow = Color(0x4D8B5CF6)

val NexSuccess = Color(0xFF10B981)
val NexWarning = Color(0xFFF59E0B)
val NexError = Color(0xFFEF4444)
val NexRose = Color(0xFFF43F5E)

enum class ThemeAccent(val label: String, val primary: Color, val secondary: Color) {
    VIOLET("Electric Violet", NexPurple, NexCyan),
    CYAN("Cyber Cyan", NexCyan, NexElectricViolet),
    AURORA("Aurora Prism", Color(0xFF6366F1), Color(0xFF14B8A6))
}
