package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.i18n.stringsFor
import com.example.model.AppLanguage

private val IndustrialDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = SlateTextPrimary,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = ElectricBlueBright,
    secondary = InfoCyan,
    onSecondary = IndustrialBg,
    secondaryContainer = InfoCyanContainer,
    onSecondaryContainer = InfoCyan,
    tertiary = CautionAmber,
    onTertiary = IndustrialBg,
    tertiaryContainer = CautionAmberContainer,
    onTertiaryContainer = CautionAmber,
    background = IndustrialBg,
    onBackground = SlateTextPrimary,
    surface = IndustrialSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = IndustrialSurfaceElevated,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLowest = IndustrialBg,
    surfaceContainerLow = IndustrialSurface,
    surfaceContainer = IndustrialSurfaceElevated,
    surfaceContainerHigh = IndustrialSurfaceBright,
    outline = IndustrialBorder,
    outlineVariant = IndustrialBorder,
    error = HazardRed,
    onError = SlateTextPrimary,
    errorContainer = HazardRedContainer,
    onErrorContainer = HazardRedBright
)

private val IndustrialShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val LocalAppStrings = staticCompositionLocalOf { stringsFor(AppLanguage.EN) }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.EN }

@Composable
fun FactoryElectricalTheme(
    language: AppLanguage = AppLanguage.EN,
    content: @Composable () -> Unit
) {
    val strings = stringsFor(language)
    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalAppLanguage provides language
    ) {
        MaterialTheme(
            colorScheme = IndustrialDarkColorScheme,
            typography = buildAppTypography(language),
            shapes = IndustrialShapes,
            content = content
        )
    }
}
