package com.simran.tallys.theme

import androidx.compose.ui.graphics.Color

data class BandColorOption(
    val name: String,
    val hex: String,
    val prefersLightInk: Boolean
)

object Palette {
    // Primary calm sage canvas (exact match to iOS Tallys)
    val Canvas = Color(0xFFC2C6BA)
    val CanvasElevated = Color(0xFFCDD1C5)
    val CanvasSubtle = Color(0xFFB5B9AC)

    // Ink & neutral hierarchy
    val Ink = Color(0xFF171A16)
    val InkSecondary = Color(0xFF4A4F46)
    val InkMuted = Color(0xFF676D62)
    val Hairline = Color(0x29171A16) // 0.16 alpha
    val LightInk = Color(0xFFF0F1EB)
    val LightInkMuted = Color(0xADF0F1EB) // 0.68 alpha

    // Signature flat accent bands (reserved: Butter = Add, Terracotta = All/Today, Plum = Loans & Bills)
    val Butter = Color(0xFFE8D462)
    val Terracotta = Color(0xFFD2764F)
    val Plum = Color(0xFF5D5461)
    val DeleteRed = Color(0xFFC44536)

    // Stacked olive-slate defaults
    val SlateDeep = Color(0xFF4B5248)
    val SlateMid = Color(0xFF5C6358)
    val SlateSoft = Color(0xFF6E7569)

    // Curated muted category colors (no yellow, no red)
    val BandOptions: List<BandColorOption> = listOf(
        BandColorOption("Deep Slate", "4B5248", true),
        BandColorOption("Mid Slate", "5C6358", true),
        BandColorOption("Soft Slate", "6E7569", true),
        BandColorOption("Moss", "54624C", true),
        BandColorOption("Muted Teal", "4E6160", true),
        BandColorOption("Dusk Blue", "4E5966", true),
        BandColorOption("Muted Plum", "5D5461", true),
        BandColorOption("Stone Taupe", "6B665D", true),
    )

    fun colorFromHex(hexString: String): Color {
        val cleaned = hexString.trim().removePrefix("#")
        if (cleaned.length != 6) return SlateMid
        val value = cleaned.toLongOrNull(16) ?: return SlateMid
        val r = ((value shr 16) and 0xFF).toInt()
        val g = ((value shr 8) and 0xFF).toInt()
        val b = (value and 0xFF).toInt()
        return Color(r, g, b)
    }

    fun prefersLightInk(hexString: String): Boolean {
        val cleaned = hexString.trim().removePrefix("#")
        if (cleaned.length != 6) return true
        val value = cleaned.toLongOrNull(16) ?: return true
        val r = ((value shr 16) and 0xFF) / 255.0
        val g = ((value shr 8) and 0xFF) / 255.0
        val b = (value and 0xFF) / 255.0
        val luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b
        return luminance < 0.56
    }
}
