package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class NeoExtendedColors(
  val isDark: Boolean,
  val bgTop: Color,
  val bgMid: Color,
  val bgBottom: Color,
  val neoSurface: Color,
  val neoCard: Color,
  val neoWell: Color,
  val shadowDark: Color,
  val shadowLight: Color,
  val orbSoft: Color,
  val orbAccent: Color,
  val hairline: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val statusSuccessBg: Color,
  val statusWarningBg: Color,
  val statusErrorBg: Color,
  val statusInfoBg: Color,
)

private val LightNeoColors =
  NeoExtendedColors(
    isDark = false,
    bgTop = NeoLightBgTop,
    bgMid = NeoLightBgMid,
    bgBottom = NeoLightBgBottom,
    neoSurface = NeoLightSurface,
    neoCard = NeoLightCard,
    neoWell = NeoLightWell,
    shadowDark = NeoLightShadowDark,
    shadowLight = NeoLightShadowLight,
    orbSoft = NeoLightOrbSoft,
    orbAccent = NeoLightOrbAccent,
    hairline = BorderHairline,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    statusSuccessBg = StatusSuccessBg,
    statusWarningBg = StatusWarningBg,
    statusErrorBg = StatusErrorBg,
    statusInfoBg = StatusInfoBg,
  )

private val DarkNeoColors =
  NeoExtendedColors(
    isDark = true,
    bgTop = NeoDarkBgTop,
    bgMid = NeoDarkBgMid,
    bgBottom = NeoDarkBgBottom,
    neoSurface = NeoDarkSurface,
    neoCard = NeoDarkCard,
    neoWell = NeoDarkWell,
    shadowDark = NeoDarkShadowDark,
    shadowLight = NeoDarkShadowLight,
    orbSoft = NeoDarkOrbSoft,
    orbAccent = NeoDarkOrbAccent,
    hairline = BorderHairlineDark,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    statusSuccessBg = StatusSuccessBgDark,
    statusWarningBg = StatusWarningBgDark,
    statusErrorBg = StatusErrorBgDark,
    statusInfoBg = StatusInfoBgDark,
  )

val LocalNeoColors = staticCompositionLocalOf { LightNeoColors }

private val PoliceLightColorScheme =
  lightColorScheme(
    primary = PoliceRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = PoliceSkyContainer,
    onPrimaryContainer = PoliceOnSkyContainer,
    secondary = PoliceAzure,
    onSecondary = Color.White,
    secondaryContainer = SurfaceVariantCool,
    onSecondaryContainer = PoliceNavy,
    tertiary = PoliceGold,
    onTertiary = Color.White,
    tertiaryContainer = PoliceGoldContainer,
    onTertiaryContainer = TextPrimary,
    background = NeoLightBgMid,
    onBackground = TextPrimary,
    surface = NeoLightCard,
    onSurface = TextPrimary,
    surfaceVariant = NeoLightWell,
    onSurfaceVariant = TextSecondary,
    outline = BorderHairline,
    error = StatusError,
    onError = Color.White,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusError,
  )

private val PoliceDarkColorScheme =
  darkColorScheme(
    primary = PoliceAzure,
    onPrimary = Color.White,
    primaryContainer = StatusInfoBgDark,
    onPrimaryContainer = TextPrimaryDark,
    secondary = PoliceRoyalBlue,
    onSecondary = Color.White,
    secondaryContainer = NeoDarkSurface,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = PoliceGold,
    onTertiary = Color.White,
    tertiaryContainer = StatusWarningBgDark,
    onTertiaryContainer = TextPrimaryDark,
    background = NeoDarkBgMid,
    onBackground = TextPrimaryDark,
    surface = NeoDarkCard,
    onSurface = TextPrimaryDark,
    surfaceVariant = NeoDarkWell,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderHairlineDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = StatusErrorBgDark,
    onErrorContainer = Color(0xFFFCA5A5),
  )

private val PoliceShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
  )

@Composable
fun KegalleContactsTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) PoliceDarkColorScheme else PoliceLightColorScheme
  val neoColors = if (darkTheme) DarkNeoColors else LightNeoColors

  CompositionLocalProvider(LocalNeoColors provides neoColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = PoliceShapes,
      content = content,
    )
  }
}
