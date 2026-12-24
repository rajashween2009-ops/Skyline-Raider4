package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Unified Hand-Made Cartoon Palette — "Sunbleached Comic-Ink Desert"
val InkEspresso = Color(0xFF2A1A14)        // Consistent bold comic outline (never pure black)
val InkEspressoSoft = Color(0xFF4A3127)    // Subtle secondary linework / inner bevel

val CreamHighlight = Color(0xFFFFF6E3)     // Paper cream text & glossy highlights
val CreamPanel = Color(0xFFFDF0D5)         // Warm bright panel fill
val CreamShadow = Color(0xFFE7CEAA)        // Consistent cel shadow on cream surfaces

val SunbeamGold = Color(0xFFFFC845)        // Coins, stars, combos, primary pops
val SunbeamGoldDeep = Color(0xFFD98F14)    // Extruded shadow lip for gold

val TangerinePop = Color(0xFFFF7A3D)       // Play CTA, canyon accents
val TangerineDeep = Color(0xFFC94918)      // Extruded shadow lip for tangerine

val SkyTeal = Color(0xFF45C7D8)            // Cartoon sky, boost, player lasers
val SkyTealDeep = Color(0xFF1D8EA1)        // Extruded shadow lip for teal

val BerryCoral = Color(0xFFFF5E66)         // Enemy accents, danger, pause close
val BerryCoralDeep = Color(0xFFC4313C)     // Extruded shadow lip for coral

val SageGreen = Color(0xFF56D67E)          // Healthy hull, cacti, positive state
val SageGreenDeep = Color(0xFF2B9C50)      // Extruded shadow lip for green

val CloudLavender = Color(0xFFD7E2EC)      // Soft cel shadow on clouds
val CanyonWarmBg = Color(0xFF241712)       // Dark espresso backdrop for secondary screens
val CanyonSurface = Color(0xFF3A241C)      // Secondary card surface
val CanyonSurfaceHigh = Color(0xFF4D3126)  // Highlighted secondary surface
val CanyonBorder = InkEspresso

// Compatibility aliases keeping existing screens working smoothly during staged restyle
val CanyonVoid = CanyonWarmBg
val SolarAmber = SunbeamGold
val SolarAmberBright = CreamHighlight
val SkyCyan = SkyTeal
val SkyCyanDim = SkyTealDeep
val HostileCoral = BerryCoral
val ShieldEmerald = SageGreen
val SandTextPrimary = CreamHighlight
val SandTextSecondary = CreamShadow
