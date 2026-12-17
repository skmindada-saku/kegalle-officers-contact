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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.config.SeasonalThemePolicy

@Immutable
data class NeoExtendedColors(
  val isDark: Boolean,
  val isFestive: Boolean = false,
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
  val accentPrimary: Color = PoliceRoyalBlue,
  val headerGradientStart: Color = PoliceAzure,
  val headerGradientEnd: Color = PoliceAzureEnd,
  val festiveGold: Color = PoliceGold,
  val festivePine: Color = FestivePine,
  val festiveCrimson: Color = FestiveCrimson,
  val festiveSilver: Color = FestiveSilver,
)

@Immutable
data class FestiveUiState(
  val isFestive: Boolean = false,
  val animateEffects: Boolean = false,
)

private val LightNeoColors =
  NeoExtendedColors(
    isDark = false,
    isFestive = false,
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
    accentPrimary = PoliceRoyalBlue,
    headerGradientStart = PoliceAzure,
    headerGradientEnd = PoliceAzureEnd,
    festiveGold = PoliceGold,
  )

private val DarkNeoColors =
  NeoExtendedColors(
    isDark = true,
    isFestive = false,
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
    accentPrimary = PoliceAzure,
    headerGradientStart = PoliceAzure,
    headerGradientEnd = PoliceAzureEnd,
    festiveGold = PoliceGold,
  )

private val FestiveLightNeoColors =
  NeoExtendedColors(
    isDark = false,
    isFestive = true,
    bgTop = FestiveLightBgTop,
    bgMid = FestiveLightBgMid,
    bgBottom = FestiveLightBgBottom,
    neoSurface = FestiveLightSurface,
    neoCard = FestiveLightCard,
    neoWell = FestiveLightWell,
    shadowDark = FestiveLightShadowDark,
    shadowLight = FestiveLightShadowLight,
    orbSoft = FestiveLightOrbSoft,
    orbAccent = FestiveLightOrbAccent,
    hairline = FestiveBorderHairline,
    textPrimary = PoliceNavy,
    textSecondary = Color(0xFF535D6B),
    statusSuccessBg = StatusSuccessBg,
    statusWarningBg = StatusWarningBg,
    statusErrorBg = StatusErrorBg,
    statusInfoBg = Color(0xFFECFDF5),
    accentPrimary = FestiveCrimson,
    headerGradientStart = FestiveCrimson,
    headerGradientEnd = FestivePineDark,
    festiveGold = FestiveGold,
    festivePine = FestivePine,
    festiveCrimson = FestiveCrimson,
    festiveSilver = FestiveSilver,
  )

private val FestiveDarkNeoColors =
  NeoExtendedColors(
    isDark = true,
    isFestive = true,
    bgTop = FestiveDarkBgTop,
    bgMid = FestiveDarkBgMid,
    bgBottom = FestiveDarkBgBottom,
    neoSurface = FestiveDarkSurface,
    neoCard = FestiveDarkCard,
    neoWell = FestiveDarkWell,
    shadowDark = FestiveDarkShadowDark,
    shadowLight = FestiveDarkShadowLight,
    orbSoft = FestiveDarkOrbSoft,
    orbAccent = FestiveDarkOrbAccent,
    hairline = FestiveBorderHairlineDark,
    textPrimary = FestiveIvory,
    textSecondary = Color(0xFFB5C7BE),
    statusSuccessBg = StatusSuccessBgDark,
    statusWarningBg = StatusWarningBgDark,
    statusErrorBg = StatusErrorBgDark,
    statusInfoBg = Color(0xFF103528),
    accentPrimary = FestiveGold,
    headerGradientStart = FestiveCrimsonDeep,
    headerGradientEnd = FestivePineDark,
    festiveGold = FestiveGold,
    festivePine = FestivePine,
    festiveCrimson = FestiveCrimson,
    festiveSilver = FestiveSilver,
  )

val LocalNeoColors = staticCompositionLocalOf { LightNeoColors }
val LocalFestiveUiState = staticCompositionLocalOf { FestiveUiState() }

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

private val FestiveLightColorScheme =
  lightColorScheme(
    primary = FestiveCrimson,
    onPrimary = Color.White,
    primaryContainer = FestiveCrimsonLight,
    onPrimaryContainer = FestiveCrimsonDeep,
    secondary = FestivePine,
    onSecondary = Color.White,
    secondaryContainer = FestivePineLight,
    onSecondaryContainer = FestivePineDark,
    tertiary = FestiveGold,
    onTertiary = PoliceNavy,
    tertiaryContainer = PoliceGoldContainer,
    onTertiaryContainer = PoliceNavy,
    background = FestiveLightBgMid,
    onBackground = PoliceNavy,
    surface = FestiveLightCard,
    onSurface = PoliceNavy,
    surfaceVariant = FestiveLightWell,
    onSurfaceVariant = Color(0xFF535D6B),
    outline = FestiveBorderHairline,
    error = StatusError,
    onError = Color.White,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusError,
  )

private val FestiveDarkColorScheme =
  darkColorScheme(
    primary = FestiveGold,
    onPrimary = PoliceNavyDark,
    primaryContainer = Color(0xFF3E1818),
    onPrimaryContainer = FestiveIvory,
    secondary = Color(0xFF34D399),
    onSecondary = FestivePineDark,
    secondaryContainer = FestiveDarkSurface,
    onSecondaryContainer = FestiveIvory,
    tertiary = FestiveCrimson,
    onTertiary = Color.White,
    tertiaryContainer = StatusWarningBgDark,
    onTertiaryContainer = FestiveIvory,
    background = FestiveDarkBgMid,
    onBackground = FestiveIvory,
    surface = FestiveDarkCard,
    onSurface = FestiveIvory,
    surfaceVariant = FestiveDarkWell,
    onSurfaceVariant = Color(0xFFB5C7BE),
    outline = FestiveBorderHairlineDark,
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
  isFestive: Boolean = SeasonalThemePolicy.isFestiveSeasonActive(),
  animationsEnabled: Boolean? = null,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val effectiveAnimations =
    animationsEnabled ?: SeasonalThemePolicy.shouldAnimateFestiveEffects(context, isFestive)

  val colorScheme =
    when {
      isFestive && darkTheme -> FestiveDarkColorScheme
      isFestive && !darkTheme -> FestiveLightColorScheme
      darkTheme -> PoliceDarkColorScheme
      else -> PoliceLightColorScheme
    }
  val neoColors =
    when {
      isFestive && darkTheme -> FestiveDarkNeoColors
      isFestive && !darkTheme -> FestiveLightNeoColors
      darkTheme -> DarkNeoColors
      else -> LightNeoColors
    }

  CompositionLocalProvider(
    LocalNeoColors provides neoColors,
    LocalFestiveUiState provides FestiveUiState(isFestive = isFestive, animateEffects = effectiveAnimations),
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = PoliceShapes,
      content = content,
    )
  }
}
