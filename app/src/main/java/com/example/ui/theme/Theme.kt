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

private val DarkColorScheme =
  darkColorScheme(
    primary = Color(0xFF9ECAFF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = Color(0xFFBBC7DB),
    onSecondary = Color(0xFF253140),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = Color(0xFFD7E3F7),
    tertiary = Color(0xFFD6BEE5),
    onTertiary = Color(0xFF3B294C),
    tertiaryContainer = Color(0xFF533F64),
    onTertiaryContainer = Color(0xFFF0DBFF),
    background = Color(0xFF1A1C1E),
    onBackground = Color(0xFFE2E2E6),
    surface = Color(0xFF1A1C1E),
    onSurface = Color(0xFFE2E2E6),
    surfaceVariant = Color(0xFF43474E),
    onSurfaceVariant = Color(0xFFC3C7D0),
    outline = Color(0xFF8D9199)
  )

private val LightColorScheme =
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

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Set to false to prioritize our beautiful hand-curated High Density palette
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
