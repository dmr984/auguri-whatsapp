package it.francesco.auguriwa.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = Color.White,
  primaryContainer = EmeraldContainerLight,
  onPrimaryContainer = OnEmeraldContainerLight,
  secondary = EmeraldSecondary,
  onSecondary = Color.White,
  secondaryContainer = SurfaceVariantLight,
  onSecondaryContainer = TextPrimaryLight,
  tertiary = FestiveGold,
  onTertiary = Color.White,
  background = SurfaceLight,
  onBackground = TextPrimaryLight,
  surface = SurfaceCardLight,
  onSurface = TextPrimaryLight,
  surfaceVariant = SurfaceVariantLight,
  onSurfaceVariant = TextSecondaryLight,
  outline = Color(0xFFD0DDD7),
)

private val DarkColorScheme = darkColorScheme(
  primary = EmeraldPrimaryDark,
  onPrimary = Color(0xFF04261B),
  primaryContainer = EmeraldContainerDark,
  onPrimaryContainer = OnEmeraldContainerDark,
  secondary = EmeraldSecondary,
  onSecondary = Color.White,
  secondaryContainer = SurfaceVariantDark,
  onSecondaryContainer = TextPrimaryDark,
  tertiary = FestiveGold,
  onTertiary = Color(0xFF241600),
  background = SurfaceDark,
  onBackground = TextPrimaryDark,
  surface = SurfaceCardDark,
  onSurface = TextPrimaryDark,
  surfaceVariant = SurfaceVariantDark,
  onSurfaceVariant = TextSecondaryDark,
  outline = Color(0xFF2A3942),
)

@Composable
fun AuguriWATheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colors = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colors,
    typography = Typography,
    content = content,
  )
}
