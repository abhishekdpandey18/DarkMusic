package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.example.domain.model.ColorBlindPalette

/**
 * Applies color-vision-friendly accent & status palettes (Protanopia, Deuteranopia, Tritanopia)
 * while preserving WCAG AA contrast.
 */
fun ColorScheme.applyColorBlindPalette(palette: ColorBlindPalette): ColorScheme = when (palette) {
    ColorBlindPalette.OFF -> this
    ColorBlindPalette.PROTANOPIA -> copy(
        primary = Color(0xFF3B82F6),
        secondary = Color(0xFFFBBF24),
        tertiary = Color(0xFF60A5FA)
    )
    ColorBlindPalette.DEUTERANOPIA -> copy(
        primary = Color(0xFF2563EB),
        secondary = Color(0xFFEAB308),
        tertiary = Color(0xFF38BDF8)
    )
    ColorBlindPalette.TRITANOPIA -> copy(
        primary = Color(0xFFEC4899),
        secondary = Color(0xFF14B8A6),
        tertiary = Color(0xFFF43F5E)
    )
}
