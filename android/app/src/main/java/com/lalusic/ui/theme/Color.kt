package com.lalusic.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

val Background = Color(0xFF09090D)
val Surface = Color(0xFF12121A)
val Card = Color(0xFF191923)
val Accent = Color(0xFFA855F7)
val AccentSecondary = Color(0xFF7C3AED)
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFA1A1AA)
val Danger = Color(0xFFF87171)
val Success = Color(0xFF34D399)

val AccentPresets = listOf(
    "#A855F7" to "Purple",
    "#7C3AED" to "Violet",
    "#EC4899" to "Pink",
    "#3B82F6" to "Blue",
    "#06B6D4" to "Cyan",
    "#10B981" to "Emerald",
    "#F59E0B" to "Amber",
    "#EF4444" to "Red"
)

fun accentFromHex(hex: String): Color = runCatching {
    val cleaned = hex.removePrefix("#")
    val value = cleaned.toLong(16)
    when (cleaned.length) {
        6 -> Color(0xFF000000 or value)
        8 -> Color(value)
        else -> Accent
    }
}.getOrDefault(Accent)

fun hexFromColor(color: Color): String {
    val argb = color.toArgb().toLong() and 0xFFFFFFFFL
    return "#%06X".format(argb and 0xFFFFFF)
}
