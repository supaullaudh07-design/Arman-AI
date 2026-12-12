package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Obsidian & AMOLED Dark Surfaces
val NexoraObsidian = Color(0xFF06070F)
val NexoraPureBlack = Color(0xFF000000)
val NexoraSurface = Color(0xFF0C0F1D)
val NexoraSurfaceElevated = Color(0xFF13182D)
val NexoraSurfaceCard = Color(0xFF171D35)
val NexoraSurfaceGlass = Color(0xCC12172B)
val NexoraBorderSubtle = Color(0xFF252D4D)
val NexoraBorderGlow = Color(0xFF4F6DF5)

// Electric Blue & Radiant Amethyst Purple Brand Accents
val NexoraElectricBlue = Color(0xFF3B82F6)
val NexoraCyanGlow = Color(0xFF38BDF8)
val NexoraIndigo = Color(0xFF6366F1)
val NexoraPurple = Color(0xFF8B5CF6)
val NexoraVioletGlow = Color(0xFFA855F7)
val NexoraMagentaAccent = Color(0xFFD946EF)

// Semantic Status Colors
val NexoraEmerald = Color(0xFF10B981)
val NexoraAmber = Color(0xFFF59E0B)
val NexoraRoseError = Color(0xFFF43F5E)

// High-Contrast Text Tokens
val NexoraTextPrimary = Color(0xFFF8FAFC)
val NexoraTextSecondary = Color(0xFF94A3B8)
val NexoraTextMuted = Color(0xFF64748B)

// Reusable Brand Gradient Brushes
val NexoraPrimaryGradient = Brush.linearGradient(
    colors = listOf(NexoraElectricBlue, NexoraIndigo, NexoraPurple)
)

val NexoraVibrantGradient = Brush.linearGradient(
    colors = listOf(NexoraCyanGlow, NexoraElectricBlue, NexoraVioletGlow)
)

val NexoraCardGlowBorder = Brush.linearGradient(
    colors = listOf(
        NexoraElectricBlue.copy(alpha = 0.65f),
        NexoraPurple.copy(alpha = 0.55f),
        NexoraCyanGlow.copy(alpha = 0.35f)
    )
)
