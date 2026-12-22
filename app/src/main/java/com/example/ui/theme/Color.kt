package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Prismatic Aurora & Midnight Velvet Indigo — Base Canvas & Glass Surfaces
val VelvetDeep = Color(0xFF080415)          // Deepest cosmic indigo floor
val VelvetIndigo = Color(0xFF0C071E)        // Midnight Velvet Indigo canvas start
val VelvetSurface = Color(0xFF140E2D)       // Midnight Velvet Indigo canvas mid / card base
val VelvetSurfaceElevated = Color(0xFF1E1542)

// Semantic aliases preserving full compatibility across all components
val ObsidianDeep = VelvetDeep
val ObsidianBg = VelvetIndigo
val ObsidianSurface = Color(0xFF110B28)
val ObsidianSurfaceElevated = VelvetSurface
val ObsidianGlass = Color(0xC2171035)       // Multi-layered translucent velvet glass
val ObsidianGlassBright = Color(0xD4211748) // Illuminated upper glass facet
val ObsidianGlassModal = Color(0xF5110B28)

// Prismatic Aurora Core Accents
val AuroraCyan = Color(0xFF00F5D4)          // High-visibility Neon Turquoise
val AuroraViolet = Color(0xFFA855F7)        // Electric Violet-Purple
val AuroraCoral = Color(0xFFFF5E7E)         // Neon Coral / Soft Rose
val AuroraGold = Color(0xFFFBBF24)          // Radiant Molten Gold

// Iridescent Bevels & Holographic Specular Highlights
val BevelTopHighlight = Color(0x5500F5D4)   // Cyan light-catcher top rim
val BevelBorderMint = Color(0x4DA855F7)     // Violet iridescent bevel edge
val BevelBorderSubtle = Color(0x2EFF5E7E)   // Subtle neon coral edge shimmer
val BevelBottomShade = Color(0xBB050210)
val SpecularWhite = Color(0x30FFFFFF)

// Primary Neon Turquoise scale (mapped cleanly onto existing Emerald tokens)
val Emerald50 = Color(0xFFECFEFF)
val Emerald100 = Color(0xFFCCFFF7)
val Emerald200 = Color(0xFF99FFEF)
val Emerald300 = Color(0xFF5CFCE6)
val Emerald400 = Color(0xFF28F8DD)
val Emerald500 = AuroraCyan                 // #00F5D4 Neon Turquoise
val Emerald600 = Color(0xFF00D4B8)
val Emerald700 = Color(0xFF00A896)
val Emerald800 = Color(0xFF0E6E78)
val Emerald900 = Color(0xFF1A2B54)          // Deep aurora indigo-cyan container

// Radiant Molten Gold, Neon Coral & Electric Violet
val Amber500 = AuroraGold                   // #FBBF24 Molten Gold
val Amber300 = Color(0xFFFDE68A)
val Amber700 = Color(0xFFD97706)
val FlameOrange = Color(0xFFFF7A45)
val Rose500 = AuroraCoral                   // #FF5E7E Neon Coral
val Rose400 = Color(0xFFFF85A1)
val Rose600 = Color(0xFFF43F5E)
val Indigo500 = Color(0xFF8B5CF6)
val Cyan500 = Color(0xFF06B6D4)
val Teal400 = AuroraViolet                  // #A855F7 Electric Violet

// Crisp Velvet Text Neutrals
val MintTextPrimary = Color(0xFFF5F3FF)     // Luminous soft white-lavender
val MintTextSecondary = Color(0xFFC2B9E0)   // Clear silver-lavender
val MintTextMuted = Color(0xFF8478B0)

// Legacy slate aliases kept for compatibility
val Slate50 = Color(0xFFF8FAFC)
val Slate100 = Color(0xFFF1F5F9)
val Slate200 = Color(0xFFE2E8F0)
val Slate300 = Color(0xFFCBD5E1)
val Slate400 = Color(0xFF94A3B8)
val Slate500 = Color(0xFF64748B)
val Slate600 = Color(0xFF475569)
val Slate700 = Color(0xFF281F52)
val Slate800 = Color(0xFF1A1238)
val Slate900 = Color(0xFF110B28)
val Slate950 = Color(0xFF0C071E)
