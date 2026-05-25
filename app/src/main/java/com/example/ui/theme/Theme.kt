package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class AppThemeStyle {
    LIGHT_OCEAN,    // Disney/Luca Vibrant Light Ocean Theme (Sky blue backdrop, turquoise, clear cards)
    DARK_TWILIGHT,  // Deep Sea Dark Navy Theme (Luca deep indigo, glowing elements)
    PREMIUM_SUNSET  // Magical Sunset & Violet Gold Theme (Frosted glass effects, warm warm coral violet)
}

private val OceanLightColorScheme =
  lightColorScheme(
    primary = PrimaryHighDensity,
    onPrimary = OnPrimaryHighDensity,
    primaryContainer = PrimaryContainerHighDensity,
    onPrimaryContainer = OnPrimaryContainerHighDensity,
    secondary = SecondaryHighDensity,
    onSecondary = OnSecondaryHighDensity,
    secondaryContainer = SecondaryContainerHighDensity,
    onSecondaryContainer = OnSecondaryContainerHighDensity,
    tertiary = TertiaryHighDensity,
    onTertiary = OnTertiaryHighDensity,
    tertiaryContainer = TertiaryContainerHighDensity,
    onTertiaryContainer = OnTertiaryContainerHighDensity,
    background = BackgroundHighDensity,
    onBackground = OnBackgroundHighDensity,
    surface = SurfaceHighDensity,
    onSurface = OnSurfaceHighDensity,
    surfaceVariant = SurfaceVariantHighDensity,
    onSurfaceVariant = OnSurfaceVariantHighDensity,
    outline = OutlineHighDensity,
    error = ErrorRedHighDensity,
    errorContainer = ErrorContainerHighDensity,
    onErrorContainer = OnErrorContainerHighDensity
  )

private val TwilightDarkColorScheme =
  darkColorScheme(
    primary = Color(0xFF64FFDA),       // Luminous tropical sea turquoise
    onPrimary = Color(0xFF00251A),
    primaryContainer = Color(0xFF004D40),
    onPrimaryContainer = Color(0xFFE0F2F1),
    secondary = Color(0xFF4FC3F7),     // Luminous clear summer sky
    onSecondary = Color(0xFF002F4C),
    secondaryContainer = Color(0xFF004C6D),
    onSecondaryContainer = Color(0xFFB3E5FC),
    tertiary = Color(0xFFFFB74D),      // Magical sandy sunset gold
    onTertiary = Color(0xFF5D4037),
    tertiaryContainer = Color(0xFF8D6E63),
    onTertiaryContainer = Color(0xFFFFE0B2),
    background = Color(0xFF0A192F),    // Intense deep sea dark navy (Luca twilight)
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF112240),       // Polished navy deep-sea card paper
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF233554), // Subtle variant layout slate
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155)
  )

private val SunsetPremiumColorScheme =
  lightColorScheme(
    primary = Color(0xFFFF6E40),       // Warm sunset orange
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE0B2), // Cozy warm sunset glow
    onPrimaryContainer = Color(0xFFE65100),
    secondary = Color(0xFF7C4DFF),     // Disney magical Royal Violet
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDE7F6),
    onSecondaryContainer = Color(0xFF311B92),
    tertiary = Color(0xFFFFB74D),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFFF8E1),    // Soft golden sand/cream background
    onBackground = Color(0xFF4E342E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF4E342E),
    surfaceVariant = Color(0xFFFBE9E7),
    onSurfaceVariant = Color(0xFF704F4F),
    outline = Color(0xFFFFCC80),
    error = Color(0xFFE53935),
    errorContainer = Color(0xFFFFEBEE),
    onErrorContainer = Color(0xFFC62828)
  )

@Composable
fun MyApplicationTheme(
  themeStyle: AppThemeStyle = AppThemeStyle.LIGHT_OCEAN,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when (themeStyle) {
      AppThemeStyle.LIGHT_OCEAN -> OceanLightColorScheme
      AppThemeStyle.DARK_TWILIGHT -> TwilightDarkColorScheme
      AppThemeStyle.PREMIUM_SUNSET -> SunsetPremiumColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}

