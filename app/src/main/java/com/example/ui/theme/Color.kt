package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Corporate Banking Header & Instant Save Accents
val NavyHeader = Color(0xFF0F2537)
val NavyHeaderSurface = Color(0xFF1A364F)
val NavyHeaderOn = Color(0xFFFFFFFF)
val EmeraldSaveBanner = Color(0xFF0D9468)

// Light Palette — Corporate Banking & Ledger Theme
val LightPrimary = Color(0xFF0F2537)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFF1E3A5F)
val LightOnPrimaryContainer = Color(0xFFE2EEF8)
val LightSecondary = Color(0xFF0D9468)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFD1FAE5)
val LightOnSecondaryContainer = Color(0xFF065F46)
val LightTertiary = Color(0xFF1D4ED8)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFDBEAFE)
val LightOnTertiaryContainer = Color(0xFF1E3A8A)
val LightError = Color(0xFFDC2626)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFEE2E2)
val LightOnErrorContainer = Color(0xFF991B1B)
val LightBackground = Color(0xFFF4F7FA)
val LightOnBackground = Color(0xFF0F172A)
val LightSurface = Color(0xFFF4F7FA)
val LightSurfaceDim = Color(0xFFE2E8F0)
val LightSurfaceBright = Color(0xFFFFFFFF)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFEEF3F8)
val LightSurfaceContainer = Color(0xFFE2EAF2)
val LightSurfaceContainerHigh = Color(0xFFD7E2EC)
val LightSurfaceContainerHighest = Color(0xFFCBD5E1)
val LightOnSurface = Color(0xFF0F172A)
val LightSurfaceVariant = Color(0xFFE2E8F0)
val LightOnSurfaceVariant = Color(0xFF475569)
val LightOutline = Color(0xFF94A3B8)
val LightOutlineVariant = Color(0xFFCBD5E1)
val LightInverseSurface = Color(0xFF0F2537)
val LightInverseOnSurface = Color(0xFFF8FAFC)
val LightInversePrimary = Color(0xFF93C5FD)

// Dark Palette — Deep Slate & Emerald Finance Theme
val DarkPrimary = Color(0xFF60A5FA)
val DarkOnPrimary = Color(0xFF0B192C)
val DarkPrimaryContainer = Color(0xFF1E3A5F)
val DarkOnPrimaryContainer = Color(0xFFE2EEF8)
val DarkSecondary = Color(0xFF34D399)
val DarkOnSecondary = Color(0xFF022C22)
val DarkSecondaryContainer = Color(0xFF065F46)
val DarkOnSecondaryContainer = Color(0xFFD1FAE5)
val DarkTertiary = Color(0xFF93C5FD)
val DarkOnTertiary = Color(0xFF1E3A8A)
val DarkTertiaryContainer = Color(0xFF1E40AF)
val DarkOnTertiaryContainer = Color(0xFFDBEAFE)
val DarkError = Color(0xFFFCA5A5)
val DarkOnError = Color(0xFF7F1D1D)
val DarkErrorContainer = Color(0xFF991B1B)
val DarkOnErrorContainer = Color(0xFFFEE2E2)
val DarkBackground = Color(0xFF0B1220)
val DarkOnBackground = Color(0xFFF1F5F9)
val DarkSurface = Color(0xFF0B1220)
val DarkSurfaceDim = Color(0xFF0B1220)
val DarkSurfaceBright = Color(0xFF1E293B)
val DarkSurfaceContainerLowest = Color(0xFF111B2E)
val DarkSurfaceContainerLow = Color(0xFF162238)
val DarkSurfaceContainer = Color(0xFF1E2D47)
val DarkSurfaceContainerHigh = Color(0xFF263856)
val DarkSurfaceContainerHighest = Color(0xFF334155)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkSurfaceVariant = Color(0xFF334155)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF64748B)
val DarkOutlineVariant = Color(0xFF334155)
val DarkInverseSurface = Color(0xFFF1F5F9)
val DarkInverseOnSurface = Color(0xFF0F172A)
val DarkInversePrimary = Color(0xFF1E3A5F)

@Immutable
data class SiteKhataExtendedColors(
  val warning: Color,
  val onWarning: Color,
  val warningContainer: Color,
  val onWarningContainer: Color,
  val success: Color,
  val onSuccess: Color,
  val successContainer: Color,
  val onSuccessContainer: Color,
  val cashIn: Color,
  val cashOut: Color,
)

val LightExtendedColors =
  SiteKhataExtendedColors(
    warning = Color(0xFFC2410C),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFFEDD5),
    onWarningContainer = Color(0xFF9A3412),
    success = Color(0xFF0D9468),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFD1FAE5),
    onSuccessContainer = Color(0xFF065F46),
    cashIn = Color(0xFF15803D),
    cashOut = Color(0xFFB91C1C),
  )

val DarkExtendedColors =
  SiteKhataExtendedColors(
    warning = Color(0xFFFB923C),
    onWarning = Color(0xFF431407),
    warningContainer = Color(0xFF7C2D12),
    onWarningContainer = Color(0xFFFFEDD5),
    success = Color(0xFF34D399),
    onSuccess = Color(0xFF022C22),
    successContainer = Color(0xFF065F46),
    onSuccessContainer = Color(0xFFD1FAE5),
    cashIn = Color(0xFF4ADE80),
    cashOut = Color(0xFFF87171),
  )

val LocalSiteKhataColors = staticCompositionLocalOf { LightExtendedColors }