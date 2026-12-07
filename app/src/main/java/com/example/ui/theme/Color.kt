package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Palette — Exact SiteKhata Stitch Design Tokens
val LightPrimary = Color(0xFF973311)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFB84A27)
val LightOnPrimaryContainer = Color(0xFFFFECE7)
val LightSecondary = Color(0xFF884F3E)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFFB59F)
val LightOnSecondaryContainer = Color(0xFF7A4434)
val LightTertiary = Color(0xFF005C7A)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFF00769B)
val LightOnTertiaryContainer = Color(0xFFE1F3FF)
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF93000A)
val LightBackground = Color(0xFFFFF8F6)
val LightOnBackground = Color(0xFF241916)
val LightSurface = Color(0xFFFFF8F6)
val LightSurfaceDim = Color(0xFFEBD5D0)
val LightSurfaceBright = Color(0xFFFFF8F6)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFFFF1ED)
val LightSurfaceContainer = Color(0xFFFFE9E4)
val LightSurfaceContainerHigh = Color(0xFFF9E4DE)
val LightSurfaceContainerHighest = Color(0xFFF4DED8)
val LightOnSurface = Color(0xFF241916)
val LightSurfaceVariant = Color(0xFFFCDCD3)
val LightOnSurfaceVariant = Color(0xFF57423C)
val LightOutline = Color(0xFF8B716A)
val LightOutlineVariant = Color(0xFFDEC0B8)
val LightInverseSurface = Color(0xFF3A2D2A)
val LightInverseOnSurface = Color(0xFFFFEDE8)
val LightInversePrimary = Color(0xFFFFB59F)

// Dark Palette — Exact SiteKhata Stitch Design Tokens
val DarkPrimary = Color(0xFFFFB59F)
val DarkOnPrimary = Color(0xFF5E1600)
val DarkPrimaryContainer = Color(0xFFB84A27)
val DarkOnPrimaryContainer = Color(0xFFFFECE7)
val DarkSecondary = Color(0xFFFFB59F)
val DarkOnSecondary = Color(0xFF512315)
val DarkSecondaryContainer = Color(0xFF6F3B2B)
val DarkOnSecondaryContainer = Color(0xFFEFA792)
val DarkTertiary = Color(0xFF7DD1FA)
val DarkOnTertiary = Color(0xFF003547)
val DarkTertiaryContainer = Color(0xFF00769B)
val DarkOnTertiaryContainer = Color(0xFFE1F3FF)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)
val DarkBackground = Color(0xFF1B110E)
val DarkOnBackground = Color(0xFFF4DED8)
val DarkSurface = Color(0xFF1B110E)
val DarkSurfaceDim = Color(0xFF1B110E)
val DarkSurfaceBright = Color(0xFF443632)
val DarkSurfaceContainerLowest = Color(0xFF160C09)
val DarkSurfaceContainerLow = Color(0xFF241916)
val DarkSurfaceContainer = Color(0xFF281D1A)
val DarkSurfaceContainerHigh = Color(0xFF332724)
val DarkSurfaceContainerHighest = Color(0xFF3F322E)
val DarkOnSurface = Color(0xFFF4DED8)
val DarkSurfaceVariant = Color(0xFF57423C)
val DarkOnSurfaceVariant = Color(0xFFDEC0B8)
val DarkOutline = Color(0xFFA68B83)
val DarkOutlineVariant = Color(0xFF57423C)
val DarkInverseSurface = Color(0xFFF4DED8)
val DarkInverseOnSurface = Color(0xFF3A2D2A)
val DarkInversePrimary = Color(0xFFA53C1A)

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
)

val LightExtendedColors =
  SiteKhataExtendedColors(
    warning = Color(0xFFB45309),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF78350F),
    success = Color(0xFF15803D),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFDCFCE7),
    onSuccessContainer = Color(0xFF14532D),
  )

val DarkExtendedColors =
  SiteKhataExtendedColors(
    warning = Color(0xFFFBBF24),
    onWarning = Color(0xFF451A03),
    warningContainer = Color(0xFF78350F),
    onWarningContainer = Color(0xFFFEF3C7),
    success = Color(0xFF4ADE80),
    onSuccess = Color(0xFF052E16),
    successContainer = Color(0xFF14532D),
    onSuccessContainer = Color(0xFFDCFCE7),
  )

val LocalSiteKhataColors = staticCompositionLocalOf { LightExtendedColors }
