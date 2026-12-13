package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class SchoolColors(
  val present: Color,
  val presentContainer: Color,
  val onPresentContainer: Color,
  val absent: Color,
  val absentContainer: Color,
  val onAbsentContainer: Color,
  val late: Color,
  val lateContainer: Color,
  val onLateContainer: Color,
  val navyBannerStart: Color,
  val navyBannerEnd: Color,
)

private val LightSchoolColors =
  SchoolColors(
    present = EmeraldAction,
    presentContainer = Color(0xFFD1FAE5),
    onPresentContainer = Color(0xFF064E3B),
    absent = RoseAction,
    absentContainer = Color(0xFFFFE4E6),
    onAbsentContainer = Color(0xFF881337),
    late = AmberWarm,
    lateContainer = Color(0xFFFEF3C7),
    onLateContainer = Color(0xFF78350F),
    navyBannerStart = NavyPrimary,
    navyBannerEnd = IndigoAccent,
  )

private val DarkSchoolColors =
  SchoolColors(
    present = Color(0xFF34D399),
    presentContainer = Color(0xFF064E3B),
    onPresentContainer = Color(0xFFA7F3D0),
    absent = Color(0xFFFB7185),
    absentContainer = Color(0xFF881337),
    onAbsentContainer = Color(0xFFFFE4E6),
    late = Color(0xFFFBBF24),
    lateContainer = Color(0xFF78350F),
    onLateContainer = Color(0xFFFEF3C7),
    navyBannerStart = Color(0xFF0B3B66),
    navyBannerEnd = Color(0xFF312E81),
  )

val LocalSchoolColors = staticCompositionLocalOf { LightSchoolColors }

private val DarkColorScheme = darkColorScheme(
  primary = NavyDarkPrimary,
  onPrimary = NavyDarkOnPrimary,
  primaryContainer = NavyDarkContainer,
  onPrimaryContainer = NavyDarkOnContainer,
  secondary = Color(0xFF5EEAD4),
  onSecondary = Color(0xFF003731),
  secondaryContainer = Color(0xFF0F4F48),
  onSecondaryContainer = Color(0xFFCCFBF1),
  tertiary = Color(0xFFA5B4FC),
  background = DarkSurface,
  onBackground = DarkOnSurface,
  surface = DarkSurfaceVariant,
  onSurface = DarkOnSurface,
  surfaceVariant = Color(0xFF283548),
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = DarkOutline,
  error = Color(0xFFFCA5A5),
)

private val LightColorScheme = lightColorScheme(
  primary = NavyPrimary,
  onPrimary = Color.White,
  primaryContainer = NavyContainer,
  onPrimaryContainer = OnNavyContainer,
  secondary = TealAccent,
  onSecondary = Color.White,
  secondaryContainer = TealContainer,
  onSecondaryContainer = OnTealContainer,
  tertiary = IndigoAccent,
  onTertiary = Color.White,
  background = SurfaceSlate,
  onBackground = InkDark,
  surface = SurfaceCard,
  onSurface = InkDark,
  surfaceVariant = SurfaceVariantLight,
  onSurfaceVariant = InkMuted,
  outline = OutlineLight,
  error = RoseAction,
  onError = Color.White,
)

private val AppShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SchoolTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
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
  val schoolColors = if (darkTheme) DarkSchoolColors else LightSchoolColors

  CompositionLocalProvider(LocalSchoolColors provides schoolColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content,
    )
  }
}
