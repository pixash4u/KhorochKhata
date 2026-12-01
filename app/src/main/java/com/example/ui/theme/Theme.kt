package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class SemanticExpenseColors(
  val neededContent: Color,
  val neededContainer: Color,
  val unneededContent: Color,
  val unneededContainer: Color,
  val warningContent: Color,
  val warningContainer: Color,
  val isDark: Boolean,
)

val LocalSemanticColors = staticCompositionLocalOf {
  SemanticExpenseColors(
    neededContent = NeededGreenLight,
    neededContainer = NeededContainerLight,
    unneededContent = UnneededRedLight,
    unneededContainer = UnneededContainerLight,
    warningContent = WarningAmberLight,
    warningContainer = WarningContainerLight,
    isDark = false,
  )
}

private val LightColorScheme =
  lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = OnEmeraldLight,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = OnEmeraldContainerLight,
    secondary = MarigoldSecondaryLight,
    onSecondary = OnMarigoldLight,
    secondaryContainer = MarigoldContainerLight,
    onSecondaryContainer = OnMarigoldContainerLight,
    tertiary = TerracottaTertiaryLight,
    onTertiary = OnTerracottaLight,
    tertiaryContainer = TerracottaContainerLight,
    onTertiaryContainer = OnTerracottaContainerLight,
    background = WarmPaperBgLight,
    onBackground = OnWarmPaperLight,
    surface = WarmPaperSurfaceLight,
    onSurface = OnWarmPaperLight,
    surfaceVariant = WarmPaperVariantLight,
    onSurfaceVariant = OnWarmPaperVariantLight,
    surfaceContainerLow = Color(0xFFFDFBF6),
    surfaceContainer = Color(0xFFF3EFE6),
    surfaceContainerHigh = Color(0xFFEBE5D8),
    outline = OutlineWarmLight,
    outlineVariant = Color(0xFFDDD7C9),
    error = UnneededRedLight,
    onError = Color.White,
    errorContainer = UnneededContainerLight,
    onErrorContainer = Color(0xFF54110B),
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = OnEmeraldDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = OnEmeraldContainerDark,
    secondary = MarigoldSecondaryDark,
    onSecondary = OnMarigoldDark,
    secondaryContainer = MarigoldContainerDark,
    onSecondaryContainer = OnMarigoldContainerDark,
    tertiary = TerracottaTertiaryDark,
    onTertiary = OnTerracottaDark,
    tertiaryContainer = TerracottaContainerDark,
    onTertiaryContainer = OnTerracottaContainerDark,
    background = DeepForestBgDark,
    onBackground = OnDeepForestDark,
    surface = DeepForestSurfaceDark,
    onSurface = OnDeepForestDark,
    surfaceVariant = DeepForestVariantDark,
    onSurfaceVariant = OnDeepForestVariantDark,
    surfaceContainerLow = Color(0xFF131D1A),
    surfaceContainer = Color(0xFF182421),
    surfaceContainerHigh = Color(0xFF202E2A),
    outline = OutlineDeepDark,
    outlineVariant = Color(0xFF2B3A35),
    error = UnneededRedDark,
    onError = Color(0xFF450B09),
    errorContainer = UnneededContainerDark,
    onErrorContainer = Color(0xFFFFDAD6),
  )

private val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun KhorochKhataTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  language: AppLanguage = AppLanguage.BENGALI,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val strings = if (language == AppLanguage.ENGLISH) EnglishStrings else BengaliStrings
  val semanticColors =
    if (darkTheme) {
      SemanticExpenseColors(
        neededContent = NeededGreenDark,
        neededContainer = NeededContainerDark,
        unneededContent = UnneededRedDark,
        unneededContainer = UnneededContainerDark,
        warningContent = WarningAmberDark,
        warningContainer = WarningContainerDark,
        isDark = true,
      )
    } else {
      SemanticExpenseColors(
        neededContent = NeededGreenLight,
        neededContainer = NeededContainerLight,
        unneededContent = UnneededRedLight,
        unneededContainer = UnneededContainerLight,
        warningContent = WarningAmberLight,
        warningContainer = WarningContainerLight,
        isDark = false,
      )
    }

  CompositionLocalProvider(
    LocalSemanticColors provides semanticColors,
    LocalAppLanguage provides language,
    LocalAppStrings provides strings,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content,
    )
  }
}
