package com.vidhilok.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Vidhilok brand colours: sindoor, turmeric and cream, with Mithila-art accents. */
object VidhilokColors {
    val Sindoor = Color(0xFFB3201F)
    val SindoorDark = Color(0xFF7A1414)
    val Turmeric = Color(0xFFF2B10A)
    val Cream = Color(0xFFFFF8EC)
    val Ink = Color(0xFF2B1B12)
    val Clay = Color(0xFF5A4636)
    val Leaf = Color(0xFF2E6B3A)
}

private val LightColors = lightColorScheme(
    primary = VidhilokColors.Sindoor,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD5),
    onPrimaryContainer = VidhilokColors.SindoorDark,
    secondary = VidhilokColors.Turmeric,
    onSecondary = VidhilokColors.Ink,
    secondaryContainer = Color(0xFFFFEAB8),
    onSecondaryContainer = VidhilokColors.Ink,
    tertiary = VidhilokColors.Leaf,
    background = VidhilokColors.Cream,
    onBackground = VidhilokColors.Ink,
    surface = Color.White,
    onSurface = VidhilokColors.Ink,
    surfaceVariant = Color(0xFFF6E7D3),
    onSurfaceVariant = VidhilokColors.Clay,
    outline = Color(0xFFB89B7E),
    error = Color(0xFFBA1A1A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB4A9),
    onPrimary = Color(0xFF5F0F0C),
    primaryContainer = VidhilokColors.SindoorDark,
    onPrimaryContainer = Color(0xFFFFDAD5),
    secondary = VidhilokColors.Turmeric,
    onSecondary = VidhilokColors.Ink,
    background = Color(0xFF1C130E),
    onBackground = Color(0xFFF3E6D8),
    surface = Color(0xFF251A14),
    onSurface = Color(0xFFF3E6D8),
    surfaceVariant = Color(0xFF3A2C22),
    onSurfaceVariant = Color(0xFFD9C3AE),
    outline = Color(0xFF9F8C79),
)

/** Slightly larger body text than Material defaults: many users are elders on small screens. */
private val base = Typography()
val VidhilokTypography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    labelLarge = base.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun VidhilokTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = VidhilokTypography,
        content = content,
    )
}
