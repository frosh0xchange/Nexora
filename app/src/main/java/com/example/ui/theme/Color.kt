package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// NEXORA ONE Obsidian, Graphite, Silver & Electric-Blue Palette (Dark Default)
val NexoraObsidian = Color(0xFF07090D)
val NexoraAbyss = Color(0xFF0B0E14)
val NexoraGraphite = Color(0xFF121722)
val NexoraGraphiteElevated = Color(0xFF1A2130)
val NexoraSlateBorder = Color(0xFF283246)

val NexoraSilver = Color(0xFFE6ECF5)
val NexoraSilverMuted = Color(0xFF9AA7BC)
val NexoraSilverDim = Color(0xFF64748B)

val NexoraElectricBlue = Color(0xFF38BDF8)
val NexoraCobalt = Color(0xFF2563EB)
val NexoraBlueContainer = Color(0xFF102542)
val NexoraCyanGlow = Color(0xFF7DD3FC)

val NexoraEmerald = Color(0xFF10B981)
val NexoraAmber = Color(0xFFF59E0B)
val NexoraRose = Color(0xFFF43F5E)
val NexoraViolet = Color(0xFF818CF8)

// Light Mode Platinum & Slate Palette
val NexoraLightCanvas = Color(0xFFF3F6FA)
val NexoraLightSurface = Color(0xFFFFFFFF)
val NexoraLightCard = Color(0xFFF8FAFC)
val NexoraLightElevated = Color(0xFFE9EFF7)
val NexoraLightBorder = Color(0xFFCBD5E1)
val NexoraLightInk = Color(0xFF0F172A)
val NexoraLightMuted = Color(0xFF475569)
val NexoraLightElectricBlue = Color(0xFF0284C7)
val NexoraLightBlueContainer = Color(0xFFE0F2FE)
val NexoraLightCodeText = Color(0xFF0369A1)

@Immutable
data class NexoraPalette(
    val isDark: Boolean,
    val obsidian: Color,
    val abyss: Color,
    val graphite: Color,
    val graphiteElevated: Color,
    val slateBorder: Color,
    val silver: Color,
    val silverMuted: Color,
    val silverDim: Color,
    val electricBlue: Color,
    val cobalt: Color,
    val blueContainer: Color,
    val cyanGlow: Color,
    val emerald: Color,
    val amber: Color,
    val rose: Color,
    val violet: Color,
    val onAccent: Color
)

val DarkNexoraPalette = NexoraPalette(
    isDark = true,
    obsidian = NexoraObsidian,
    abyss = NexoraAbyss,
    graphite = NexoraGraphite,
    graphiteElevated = NexoraGraphiteElevated,
    slateBorder = NexoraSlateBorder,
    silver = NexoraSilver,
    silverMuted = NexoraSilverMuted,
    silverDim = NexoraSilverDim,
    electricBlue = NexoraElectricBlue,
    cobalt = NexoraCobalt,
    blueContainer = NexoraBlueContainer,
    cyanGlow = NexoraCyanGlow,
    emerald = NexoraEmerald,
    amber = NexoraAmber,
    rose = NexoraRose,
    violet = NexoraViolet,
    onAccent = NexoraObsidian
)

val LightNexoraPalette = NexoraPalette(
    isDark = false,
    obsidian = NexoraLightCanvas,
    abyss = NexoraLightCard,
    graphite = NexoraLightSurface,
    graphiteElevated = NexoraLightElevated,
    slateBorder = NexoraLightBorder,
    silver = NexoraLightInk,
    silverMuted = NexoraLightMuted,
    silverDim = NexoraSilverDim,
    electricBlue = NexoraLightElectricBlue,
    cobalt = NexoraCobalt,
    blueContainer = NexoraLightBlueContainer,
    cyanGlow = NexoraLightCodeText,
    emerald = Color(0xFF059669),
    amber = Color(0xFFD97706),
    rose = Color(0xFFE11D48),
    violet = Color(0xFF4F46E5),
    onAccent = Color.White
)

val LocalNexoraColors = staticCompositionLocalOf { DarkNexoraPalette }
