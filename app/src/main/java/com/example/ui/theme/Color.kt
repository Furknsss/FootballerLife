package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val BackgroundPrimary = Color.Black
val BackgroundSecondary = Color(0xFF080A0D)
val SurfacePrimary = Color(0xFF101317)
val SurfaceElevated = Color(0xFF1C2129)
val SurfaceGlass = Color(0xED101317)

val AccentPrimary = Color(0xFFAAFF38)
val AccentBright = Color(0xFFD6FF99)
val AccentSubtle = Color(0x26AAFF38)

// Brushed Platinum / Warm Silver-Champagne (Replaces artificial yellow-gold)
val GoldPrimary = Color(0xFFE2D7C5)            // Brushed Platinum Champagne
val BrightGold = Color(0xFFF4EFE6)             // Crisp Warm Silver-White

// Typography Hierarchy Colors
val TextPrimary = Color(0xFFF7FAF8)            // Pure Broadcast White
val TextSecondary = Color(0xFFBEC9D1)          // Crisp Silver-Mint Metadata
val TextMuted = Color(0xFF8A9BA8)              // Muted Tactical Label
val MutedPitchGray = TextMuted

// Crisp White / Near-White Thin Borders & Dividers
val StrokePremium = Color(0x19FFFFFF)
val StrokePremiumStrong = Color(0x30FFFFFF)
val StrokeSpecular = Color(0x66FFFFFF)         // Top-edge 40% Specular Highlight

// Semantic Status Colors
val Negative = Color(0xFFFF4D5E)
val Warning = Color(0xFFFFB020)
val InfoSky = Color(0xFF38BDF8)

// Backward-compatible semantic aliases used across screens
val DeepStadiumGreen = SurfacePrimary
val DarkTurfGreen = SurfaceElevated
val VibrantFootballGreen = AccentPrimary
val BrightNeonGreen = AccentBright
val DarkPitchSurface = BackgroundPrimary
val ElevatedCardGreen = SurfacePrimary
val ElevatedCardDark = BackgroundSecondary

val PrimaryWhite = TextPrimary
val SecondaryMintGray = TextSecondary

val ChampionshipGold = GoldPrimary
val MatchWinGreen = AccentPrimary
val MatchDrawAmber = Warning
val MatchLossRed = Negative

val CrispWhiteBorder = StrokePremium
val CrispWhiteBorderStrong = StrokePremiumStrong
val GoldBorder = Color(0x36FFFFFF)             // Clean near-white frame border instead of yellow-gold
val GlassOverlayDark = Color(0xE6000000)
