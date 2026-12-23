package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Aura Liquid Gold — Official Dark Luxury Palette
val ObsidianCanvas = Color(0xFF0E0E10)   // surface-lowest
val SurfaceObsidian = Color(0xFF131315)  // surface (primary deep background)
val GraphiteElevated = Color(0xFF18181B) // surface-low (standard cards)
val SurfaceMid = Color(0xFF212124)       // surface-mid (inputs & secondary containers)
val SurfaceBright = Color(0xFF39393B)    // surface-bright (subtle borders & dividers)

val SurfaceLowest = ObsidianCanvas
val SurfaceLow = GraphiteElevated
val SurfaceBase = Color(0xFF201F21)
val SurfaceSecondary = Color(0xFF181820)
val SurfaceHigh = Color(0xFF2A2A2C)
val SurfaceHighest = Color(0xFF353437)

// Translucent Dark Glass Planes (bg-[#18181b]/80, border-white/5)
val GlassLow = Color(0xCC18181B)       // bg-[#18181b]/80
val GlassMedium = Color(0x14FFFFFF)    // subtle glass layer
val GlassHigh = Color(0x22FFFFFF)      // pressed / active glass highlight
val GlassInput = Color(0xE6212124)     // surface-mid dark glass input
val GlassFloatingBar = Color(0xE6131315)

// Specular Rim Borders
val RimLightStart = Color(0x28FFFFFF)
val RimLightEnd = Color(0x0DFFFFFF)    // border-white/5
val InputBorderIdle = Color(0x18FFFFFF)

// Liquid Gold Metallic Spectrum (gold-500, gold-400, gold-300)
val ImperialGold = Color(0xFFD4AF37)   // gold-500
val ChampagneGold = Color(0xFFE5C54F)  // gold-400
val LightGold = Color(0xFFF5E27A)      // gold-300
val PrimaryGold = Color(0xFFE5C54F)
val OnPrimaryObsidian = Color(0xFF0E0E10)
val OnPrimaryDarkGold = Color(0xFF3C2F00)
val GoldAmbientGlow = Color(0x3CD4AF37)
val GoldBorderSubtle = Color(0x55D4AF37)

// Semantic Accent Colors
val EmeraldActive = Color(0xFF22C55E)  // Verde Sucesso
val EmeraldSecondary = Color(0xFF4EDEA3)
val OnEmerald = Color(0xFF003824)
val EmeraldContainer = Color(0xFF00A572)
val EmeraldGlow = Color(0x3822C55E)

val AmberWarning = Color(0xFFF59E0B)   // Âmbar Atenção
val AmberGlow = Color(0x38F59E0B)

val CrimsonAlert = Color(0xFFEF4444)   // Vermelho Alerta
val CrimsonSoft = Color(0xFFFFBFBA)
val CrimsonGlow = Color(0x40EF4444)
val CrimsonBorder = Color(0x55EF4444)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerLight = Color(0xFFFFDAD6)

// Text Tiers
val TextPrimary = Color(0xFFFFFFFF)
val TextOnSurface = Color(0xFFE5E1E4)
val TextSecondary = Color(0xFFA1A1AA)
val TextWarmVariant = Color(0xFFD0C5AF)
val OutlineMuted = Color(0xFF99907C)
val OutlineVariantDark = Color(0xFF4D4635)

// Liquid Gold Gradients
val GoldFlowBrush = Brush.linearGradient(
    colors = listOf(LightGold, ChampagneGold, ImperialGold)
)

val SpecularRimBrush = Brush.linearGradient(
    colors = listOf(RimLightStart, RimLightEnd)
)

val VipGoldBorderBrush = Brush.linearGradient(
    colors = listOf(LightGold, ImperialGold.copy(alpha = 0.35f))
)
