package com.scriptcam.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Design tokens for ScriptCam. Values follow the v2 design canvas:
 * Light uses Soft White, Ice Blue and #3478C5. Dark uses true black
 * with #4B91E2 and #A9D2FF accents.
 */
data class ScriptCamPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceStrong: Color,
    val prompterSurface: Color,
    val border: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val highlight: Color,
    val recDot: Color,
)

val LightPalette = ScriptCamPalette(
    isDark = false,
    background = Color(0xFFF4F8FF),
    surface = Color.White.copy(alpha = 0.6f),
    surfaceStrong = Color.White.copy(alpha = 0.85f),
    prompterSurface = Color.White.copy(alpha = 0.88f),
    border = Color.White.copy(alpha = 0.9f),
    text = Color(0xFF14243A),
    muted = Color(0xFF5B6B82),
    accent = Color(0xFF3478C5),
    accentSoft = Color(0xFFDCEBFF),
    onAccent = Color.White,
    highlight = Color(0xFF3478C5),
    recDot = Color(0xFFC98A82),
)

val DarkPalette = ScriptCamPalette(
    isDark = true,
    background = Color(0xFF05080E),
    surface = Color.White.copy(alpha = 0.07f),
    surfaceStrong = Color(0xFF111827),
    prompterSurface = Color.Black.copy(alpha = 0.5f),
    border = Color.White.copy(alpha = 0.12f),
    text = Color(0xFFFFFFFF),
    muted = Color(0xFFAAB7C8),
    accent = Color(0xFF5EA8FF),
    accentSoft = Color(0xFFA9D2FF).copy(alpha = 0.16f),
    onAccent = Color(0xFF000000),
    highlight = Color(0xFFA9D2FF),
    recDot = Color(0xFFC98A82),
)
