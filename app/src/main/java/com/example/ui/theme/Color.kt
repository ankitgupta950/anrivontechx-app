package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ============================================================================
// ANRIVONTECHX Premium SaaS Design System
// Royal Blue (#2563EB) • Electric Purple (#7C3AED) • Cyan (#06B6D4) • Soft Light (#F8FAFC)
// ============================================================================

val SaasRoyalBlue = Color(0xFF2563EB)
val SaasRoyalBlueDark = Color(0xFF1D4ED8)
val SaasRoyalBlueDeep = Color(0xFF1E3A8A)
val SaasRoyalBlueSoft = Color(0xFFEFF6FF)

val SaasPurple = Color(0xFF7C3AED)
val SaasPurpleDark = Color(0xFF6D28D9)
val SaasPurpleSoft = Color(0xFFF5F3FF)

val SaasCyan = Color(0xFF06B6D4)
val SaasCyanDeep = Color(0xFF0891B2)
val SaasCyanLight = Color(0xFFA5F3FC)
val SaasCyanSoft = Color(0xFFECFEFF)

// Light Mode Surfaces (Clean SaaS #F8FAFC + Pure White Cards)
val SaasBgLight = Color(0xFFF8FAFC)
val SaasSurfaceLight = Color(0xFFFFFFFF)
val SaasSurfaceMuted = Color(0xFFF1F5F9)
val SaasBorderLight = Color(0xFFE2E8F0)
val SaasTextPrimary = Color(0xFF0F172A)
val SaasTextSecondary = Color(0xFF475569)

// Deep Ink for Dark Hero/Footer Accents
val SaasSlate950 = Color(0xFF090D1F)
val SaasSlate900 = Color(0xFF0F172A)
val SaasSlate800 = Color(0xFF1E293B)

// Dark Mode Surfaces (Rich Midnight Indigo-Slate)
val AnrivonDarkBg = Color(0xFF090D1F)
val AnrivonDarkSurface = Color(0xFF11182F)
val AnrivonDarkSurfaceVariant = Color(0xFF1A2444)
val AnrivonDarkBorder = Color(0xFF28355C)
val AnrivonDarkTextPrimary = Color(0xFFF8FAFC)
val AnrivonDarkTextSecondary = Color(0xFF94A3B8)

// Semantic Brand Token Aliases (keeps all existing screen references seamlessly aligned)
val AnrivonNavy = SaasRoyalBlue
val AnrivonNavyLight = SaasRoyalBlueDark
val AnrivonSlateNavy = SaasPurple
val AnrivonCyan = SaasCyan
val AnrivonCyanDeep = SaasCyanDeep
val AnrivonCyanSoft = SaasCyanSoft

val AnrivonBackground = SaasBgLight
val AnrivonSurface = SaasSurfaceLight
val AnrivonSurfaceVariant = SaasSurfaceMuted
val AnrivonBorder = SaasBorderLight
val AnrivonTextPrimary = SaasTextPrimary
val AnrivonTextSecondary = SaasTextSecondary

// Semantic Status Tokens
val StatusEmerald = Color(0xFF059669)
val StatusEmeraldBg = Color(0xFFECFDF5)
val StatusAmber = Color(0xFFD97706)
val StatusAmberBg = Color(0xFFFFFBEB)
val StatusRose = Color(0xFFE11D48)
val StatusRoseBg = Color(0xFFFFF1F2)
val StatusIndigo = Color(0xFF4F46E5)
val StatusIndigoBg = Color(0xFFEEF2FF)

// Signature Premium SaaS Gradient Brushes
object SaasGradients {
    val primaryButton = Brush.linearGradient(
        colors = listOf(SaasRoyalBlue, SaasPurple)
    )
    val brandTri = Brush.linearGradient(
        colors = listOf(SaasRoyalBlue, SaasPurple, SaasCyan)
    )
    val heroCard = Brush.linearGradient(
        colors = listOf(SaasRoyalBlueDeep, SaasRoyalBlue, SaasPurple)
    )
    val darkHeroBackdrop = Brush.verticalGradient(
        colors = listOf(SaasSlate950, Color(0xFF131D47), Color(0xFF1E1B4B))
    )
    val footerCard = Brush.linearGradient(
        colors = listOf(SaasSlate900, Color(0xFF172554), Color(0xFF2E1065))
    )
    val cyanBlue = Brush.linearGradient(
        colors = listOf(SaasCyan, SaasRoyalBlue)
    )
    val purpleCyan = Brush.linearGradient(
        colors = listOf(SaasPurple, SaasCyan)
    )
    val softSurfaceTint = Brush.linearGradient(
        colors = listOf(SaasRoyalBlueSoft, SaasPurpleSoft, SaasCyanSoft)
    )
}
