package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ============================================================================
// ANRIVONTECHX International Tech Platform Design System
// Purple (#7C3AED) • Royal Blue (#2563EB) • Neon Cyan (#06B6D4)
// Deep Indigo (#4F46E5) • Hot Pink (#EC4899) • Electric Magenta (#D946EF)
// Zero Plain White Theme — Cosmic Aurora Dark & Aurora Prism Modes
// ============================================================================

val SaasRoyalBlue = Color(0xFF2563EB)
val SaasRoyalBlueDark = Color(0xFF1D4ED8)
val SaasRoyalBlueDeep = Color(0xFF1E3A8A)
val SaasRoyalBlueSoft = Color(0xFFDBEAFE)

val SaasIndigo = Color(0xFF4F46E5)
val SaasIndigoDeep = Color(0xFF1E1B4B)
val SaasIndigoSoft = Color(0xFFE0E7FF)

val SaasPurple = Color(0xFF7C3AED)
val SaasPurpleDark = Color(0xFF6D28D9)
val SaasViolet = Color(0xFF9333EA)
val SaasPurpleSoft = Color(0xFFEDE9FE)

val SaasCyan = Color(0xFF06B6D4)
val SaasCyanDeep = Color(0xFF0891B2)
val SaasCyanGlow = Color(0xFF22D3EE)
val SaasCyanLight = Color(0xFFA5F3FC)
val SaasCyanSoft = Color(0xFFCFFAFE)

val SaasPink = Color(0xFFEC4899)
val SaasPinkDeep = Color(0xFFDB2777)
val SaasPinkSoft = Color(0xFFFCE7F3)

val SaasMagenta = Color(0xFFD946EF)
val SaasMagentaDeep = Color(0xFFA21CAF)
val SaasMagentaSoft = Color(0xFFFAE8FF)

// Aurora Prism Surfaces (Vibrant Iridescent Lavender-Indigo Glass — Zero Plain White)
val SaasBgLight = Color(0xFFE6E2FF)
val SaasSurfaceLight = Color(0xFFF2ECFF)
val SaasSurfaceMuted = Color(0xFFE0D7FF)
val SaasBorderLight = Color(0xFFC4B5FD)
val SaasTextPrimary = Color(0xFF130F3A)
val SaasTextSecondary = Color(0xFF433878)

// Deep Cosmic Ink for Hero / Sidebar / Footer Accents
val SaasSlate950 = Color(0xFF07071E)
val SaasSlate900 = Color(0xFF0E0D2E)
val SaasSlate800 = Color(0xFF1A174A)

// Cosmic Aurora Dark Surfaces (Default International Tech Theme)
val AnrivonDarkBg = Color(0xFF07071E)
val AnrivonDarkSurface = Color(0xFF121138)
val AnrivonDarkSurfaceVariant = Color(0xFF1D1A52)
val AnrivonDarkBorder = Color(0xFF3E388C)
val AnrivonDarkTextPrimary = Color(0xFFF5F3FF)
val AnrivonDarkTextSecondary = Color(0xFFC4B5FD)

// Semantic Brand Token Aliases (keeps all existing screen references aligned)
val AnrivonNavy = SaasIndigo
val AnrivonNavyLight = SaasRoyalBlue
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
val StatusEmerald = Color(0xFF10B981)
val StatusEmeraldBg = Color(0xFF064E3B)
val StatusAmber = Color(0xFFF59E0B)
val StatusAmberBg = Color(0xFF78350F)
val StatusRose = Color(0xFFF43F5E)
val StatusRoseBg = Color(0xFF881337)
val StatusIndigo = Color(0xFF818CF8)
val StatusIndigoBg = Color(0xFF312E81)

// Signature International Tech Gradient Brushes
object SaasGradients {
    val primaryButton = Brush.linearGradient(
        colors = listOf(SaasIndigo, SaasPurple, SaasPink)
    )
    val brandTri = Brush.linearGradient(
        colors = listOf(SaasCyan, SaasRoyalBlue, SaasPurple, SaasMagenta)
    )
    val heroCard = Brush.linearGradient(
        colors = listOf(Color(0xFF1E1B4B), SaasIndigo, SaasPurple, SaasMagentaDeep)
    )
    val darkHeroBackdrop = Brush.verticalGradient(
        colors = listOf(Color(0xFF06061C), Color(0xFF120D3C), Color(0xFF230E4D))
    )
    val auroraDarkBackdrop = Brush.verticalGradient(
        colors = listOf(Color(0xFF06061B), Color(0xFF0E0B2F), Color(0xFF180C3D))
    )
    val auroraPrismBackdrop = Brush.verticalGradient(
        colors = listOf(Color(0xFFDBD6FF), Color(0xFFE7DAFF), Color(0xFFF7DCFC), Color(0xFFD6EEFF))
    )
    val sidebarGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFF0C092A), Color(0xFF19104F), Color(0xFF2D125E), Color(0xFF170B3D))
    )
    val footerCard = Brush.linearGradient(
        colors = listOf(Color(0xFF120B38), Color(0xFF241362), Color(0xFF4A1259))
    )
    val cyanBlue = Brush.linearGradient(
        colors = listOf(SaasCyan, SaasRoyalBlue, SaasIndigo)
    )
    val purpleCyan = Brush.linearGradient(
        colors = listOf(SaasPurple, SaasMagenta, SaasCyan)
    )
    val pinkMagenta = Brush.linearGradient(
        colors = listOf(SaasPurple, SaasMagenta, SaasPink)
    )
    val cyanIndigo = Brush.linearGradient(
        colors = listOf(SaasCyanGlow, SaasRoyalBlue, SaasIndigo)
    )
    val softSurfaceTint = Brush.linearGradient(
        colors = listOf(SaasIndigoSoft, SaasPurpleSoft, SaasPinkSoft, SaasCyanSoft)
    )
}
