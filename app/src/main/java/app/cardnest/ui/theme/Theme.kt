package app.cardnest.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val DefaultTypography = Typography()

private val CardNestTypography = Typography(
  displayLarge = DefaultTypography.displayLarge.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.sp,
  ),
  displayMedium = DefaultTypography.displayMedium.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.sp,
  ),
  displaySmall = DefaultTypography.displaySmall.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.sp,
  ),
  headlineLarge = DefaultTypography.headlineLarge.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.sp,
  ),
  headlineMedium = DefaultTypography.headlineMedium.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.sp,
  ),
  headlineSmall = DefaultTypography.headlineSmall.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.sp,
  ),
  titleLarge = DefaultTypography.titleLarge.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.sp,
  ),
  titleMedium = DefaultTypography.titleMedium.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.sp,
  ),
  titleSmall = DefaultTypography.titleSmall.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = CardFonts.UI_ACTIVE_WEIGHT,
    letterSpacing = 0.sp,
  ),
  bodyLarge = DefaultTypography.bodyLarge.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.005.em,
  ),
  bodyMedium = DefaultTypography.bodyMedium.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.005.em,
  ),
  bodySmall = DefaultTypography.bodySmall.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.005.em,
  ),
  labelLarge = DefaultTypography.labelLarge.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = CardFonts.UI_ACTIVE_WEIGHT,
    letterSpacing = 0.015.em,
  ),
  labelMedium = DefaultTypography.labelMedium.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.015.em,
  ),
  labelSmall = DefaultTypography.labelSmall.copy(
    fontFamily = CardFonts.appUi,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.02.em,
  ),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CardNestTheme(darkTheme: Boolean = isSystemInDarkTheme(), dynamicColor: Boolean = true, content: @Composable () -> Unit) {
  val context = LocalContext.current

  val colorScheme = when {
    dynamicColor && darkTheme -> dynamicDarkColorScheme(context)
    dynamicColor -> dynamicLightColorScheme(context)
    darkTheme -> darkColorScheme()
    else -> lightColorScheme()
  }

  MaterialExpressiveTheme(
    colorScheme = colorScheme,
    typography = CardNestTypography,
    motionScheme = MotionScheme.expressive(),
    content = content,
  )
}
