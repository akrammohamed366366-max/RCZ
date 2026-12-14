package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val BrandBlue = Color(0xFF4E8EF7)
val OnBrandBlue = Color(0xFF292929)
val PremiumViolet = Color(0xFF8B5CF6)
val OnPremiumViolet = Color(0xFF0F0F0F)
val SuccessGreen = Color(0xFF22C55E)
val StreakOrange = Color(0xFFF97316)
val CoinGold = Color(0xFFEAB308)
val DangerRed = Color(0xFFEF4444)
val ExamSurface = Color(0xFF12121A)
val PremiumDeepPurple = Color(0xFF1A0A2E)

// Light tokens
val LightPrimary = Color(0xFF2563EB)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFF8F9FC)
val LightSurfaceSubtle = Color(0xFFEEF2F7)
val LightOnSurface = Color(0xFF111827)
val LightOnSurfaceMuted = Color(0xFF6B7280)
val LightBorder = Color(0xFFD1D5DB)

// Dark tokens
val DarkPrimary = Color(0xFF4E8EF7)
val DarkOnPrimary = Color(0xFF001A40)
val DarkSurface = Color(0xFF0F0F14)
val DarkSurfaceSubtle = Color(0xFF161822)
val DarkOnSurface = Color(0xFFFFFFFF)
val DarkOnSurfaceMuted = Color(0xFF9CA3AF)
val DarkBorder = Color(0xFF374151)

@Immutable
data class RczColorTokens(
    val isDark: Boolean,
    val primary: Color,
    val onPrimary: Color,
    val brandBlue: Color,
    val onBrandBlue: Color,
    val premiumViolet: Color,
    val onPremiumViolet: Color,
    val successGreen: Color,
    val streakOrange: Color,
    val coinGold: Color,
    val dangerRed: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val border: Color,
    val examSurface: Color,
)

val DarkRczColors = RczColorTokens(
    isDark = true,
    primary = DarkPrimary,
    onPrimary = OnBrandBlue,
    brandBlue = BrandBlue,
    onBrandBlue = OnBrandBlue,
    premiumViolet = PremiumViolet,
    onPremiumViolet = OnPremiumViolet,
    successGreen = SuccessGreen,
    streakOrange = StreakOrange,
    coinGold = CoinGold,
    dangerRed = DangerRed,
    surface = DarkSurface,
    surfaceSubtle = DarkSurfaceSubtle,
    onSurface = DarkOnSurface,
    onSurfaceMuted = DarkOnSurfaceMuted,
    border = DarkBorder,
    examSurface = ExamSurface,
)

val LightRczColors = RczColorTokens(
    isDark = false,
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    brandBlue = BrandBlue,
    onBrandBlue = OnBrandBlue,
    premiumViolet = PremiumViolet,
    onPremiumViolet = OnPremiumViolet,
    successGreen = SuccessGreen,
    streakOrange = StreakOrange,
    coinGold = CoinGold,
    dangerRed = DangerRed,
    surface = LightSurface,
    surfaceSubtle = LightSurfaceSubtle,
    onSurface = LightOnSurface,
    onSurfaceMuted = LightOnSurfaceMuted,
    border = LightBorder,
    examSurface = ExamSurface,
)

val LocalRczColors = staticCompositionLocalOf { DarkRczColors }
