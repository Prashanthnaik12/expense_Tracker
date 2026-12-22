package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Cyber-Glass Midnight Navy, Cyan, Violet & Soft Pink — Base Canvas & Glass Surfaces
val VelvetDeep = Color(0xFF060B18)          // Deepest midnight navy floor
val VelvetIndigo = Color(0xFF091124)        // Midnight navy canvas start
val VelvetSurface = Color(0xFF111C36)       // Cyber-glass navy mid / card base
val VelvetSurfaceElevated = Color(0xFF1B2848)

// Semantic aliases preserving full compatibility across all components
val ObsidianDeep = VelvetDeep
val ObsidianBg = VelvetIndigo
val ObsidianSurface = Color(0xFF0D162B)
val ObsidianSurfaceElevated = VelvetSurface
val ObsidianGlass = Color(0xC8101A32)       // Translucent midnight cyber-glass
val ObsidianGlassBright = Color(0xD61A284A) // Illuminated upper glass facet
val ObsidianGlassModal = Color(0xF50B1224)

// Glowing Cyan, Violet, Soft Pink & Amber-Gold Accents
val AuroraCyan = Color(0xFF38F2FF)          // Luminous Sky Cyan
val AuroraViolet = Color(0xFF8B5CF6)        // Electric Violet
val AuroraCoral = Color(0xFFF472B6)         // Soft Neon Pink / Magenta
val AuroraGold = Color(0xFFFBBF24)          // Radiant Amber-Gold

// Iridescent Bevels & Neon Edge Lighting
val BevelTopHighlight = Color(0x8838F2FF)   // Sky cyan light-catcher top rim
val BevelBorderMint = Color(0x668B5CF6)     // Violet iridescent bevel edge
val BevelBorderSubtle = Color(0x55F472B6)   // Soft pink neon edge shimmer
val BevelBottomShade = Color(0xCC040812)
val SpecularWhite = Color(0x3DFFFFFF)

// Primary Sky-Cyan scale (mapped cleanly onto existing Emerald tokens)
val Emerald50 = Color(0xFFECFEFF)
val Emerald100 = Color(0xFFCFFAFE)
val Emerald200 = Color(0xFFA5F3FC)
val Emerald300 = Color(0xFF67E8F9)
val Emerald400 = Color(0xFF22D3EE)
val Emerald500 = AuroraCyan                 // #38F2FF Sky Cyan
val Emerald600 = Color(0xFF06B6D4)
val Emerald700 = Color(0xFF0891B2)
val Emerald800 = Color(0xFF155E75)
val Emerald900 = Color(0xFF142B4A)          // Deep cyan-navy container

// Amber-Gold, Soft Pink & Violet
val Amber500 = AuroraGold                   // #FBBF24 Amber-Gold
val Amber300 = Color(0xFFFDE68A)
val Amber700 = Color(0xFFD97706)
val FlameOrange = Color(0xFFFF7A45)
val Rose500 = AuroraCoral                   // #F472B6 Soft Neon Pink
val Rose400 = Color(0xFFF9A8D4)
val Rose600 = Color(0xFFDB2777)
val Indigo500 = Color(0xFF7C3AED)
val Cyan500 = Color(0xFF06B6D4)
val Teal400 = AuroraViolet                  // #8B5CF6 Electric Violet

// Crisp Ice-White & Cool Slate-Blue Text Neutrals
val MintTextPrimary = Color(0xFFF4F8FF)     // Crisp ice-white
val MintTextSecondary = Color(0xFF9FB4D6)   // Cool slate-blue
val MintTextMuted = Color(0xFF6B81A8)

// Legacy slate aliases kept for compatibility
val Slate50 = Color(0xFFF8FAFC)
val Slate100 = Color(0xFFF1F5F9)
val Slate200 = Color(0xFFE2E8F0)
val Slate300 = Color(0xFFCBD5E1)
val Slate400 = Color(0xFF94A3B8)
val Slate500 = Color(0xFF64748B)
val Slate600 = Color(0xFF475569)
val Slate700 = Color(0xFF1E2D4D)
val Slate800 = Color(0xFF111C36)
val Slate900 = Color(0xFF0B1224)
val Slate950 = Color(0xFF091124)
