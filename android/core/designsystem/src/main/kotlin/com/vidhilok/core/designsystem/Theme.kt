package com.vidhilok.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pancha Tattva: the five elements give Vidhilok its colours (Design System section 2).
 * Each element has a deep colour (icons, headers, its service's accents) and a soft tint (card backgrounds).
 */
enum class Tattva { PRITHVI, JAL, AGNI, VAYU, AKASH }

@Immutable
data class TattvaColors(val deep: Color, val tint: Color, val onDeep: Color)

@Immutable
data class VidhilokPalette(
    val prithvi: TattvaColors,
    val jal: TattvaColors,
    val agni: TattvaColors,
    val vayu: TattvaColors,
    val akash: TattvaColors,
    val ivory: Color,
    val paper: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val gold: Color,
    val goldLight: Color,
    val sky: List<Color>,
    val isDark: Boolean,
) {
    fun of(t: Tattva): TattvaColors = when (t) {
        Tattva.PRITHVI -> prithvi
        Tattva.JAL -> jal
        Tattva.AGNI -> agni
        Tattva.VAYU -> vayu
        Tattva.AKASH -> akash
    }
}

/** Fixed colours used by the opening scene and the icon (same in light and night mode). */
object VidhilokColors {
    val Geru = Color(0xFF4A2219)
    val GeruLight = Color(0xFF6A3122)
    val GeruDeep = Color(0xFF2A120C)
    val Rice = Color(0xFFF3EAD8)
    val Gold = Color(0xFFB48A36)
    val GoldLight = Color(0xFFD9BF7E)
    val Flame = Color(0xFFF2B45C)
    val FlameCore = Color(0xFFFFF2D2)
    val DiyaBody = Color(0xFFC9A24E)

    /** Lifted element colours that read well on the dark opening floor. */
    val OnFloor = mapOf(
        Tattva.PRITHVI to Color(0xFFC79A55),
        Tattva.JAL to Color(0xFF7FB2B5),
        Tattva.AGNI to Color(0xFFD9744E),
        Tattva.VAYU to Color(0xFF9BB3AE),
        Tattva.AKASH to Color(0xFF9EA8D4),
    )
}

private val LightPalette = VidhilokPalette(
    prithvi = TattvaColors(Color(0xFF7E5734), Color(0xFFEFE3D2), Color.White),
    jal = TattvaColors(Color(0xFF23616A), Color(0xFFDDEBEA), Color.White),
    agni = TattvaColors(Color(0xFF9E3B24), Color(0xFFF5E2D8), Color(0xFFFFF6EE)),
    vayu = TattvaColors(Color(0xFF5E7C78), Color(0xFFE5EDEA), Color.White),
    akash = TattvaColors(Color(0xFF232B47), Color(0xFFE6E8F0), Color(0xFFF2EBDD)),
    ivory = Color(0xFFF8F3EA),
    paper = Color(0xFFFFFCF6),
    ink = Color(0xFF231C18),
    muted = Color(0xFF6B5E55),
    line = Color(0xFFE6DAC6),
    gold = Color(0xFFB48A36),
    goldLight = Color(0xFFD9BF7E),
    sky = listOf(Color(0xFF232B47), Color(0xFF2E2F52), Color(0xFF43344F)),
    isDark = false,
)

/** Night mode "Sandhya": deep Akash indigo; element colours lifted for contrast. */
private val DarkPalette = VidhilokPalette(
    prithvi = TattvaColors(Color(0xFFD2A574), Color(0xFF2E271F), Color(0xFF231C18)),
    jal = TattvaColors(Color(0xFF7FB8BE), Color(0xFF1B2A30), Color(0xFF0F1A1C)),
    agni = TattvaColors(Color(0xFFE38C6C), Color(0xFF3A2329), Color(0xFF2A120C)),
    vayu = TattvaColors(Color(0xFFA3C0BA), Color(0xFF202B30), Color(0xFF13201E)),
    akash = TattvaColors(Color(0xFFAAB3DD), Color(0xFF232A44), Color(0xFF141829)),
    ivory = Color(0xFF141829),
    paper = Color(0xFF1D2238),
    ink = Color(0xFFF1E8D8),
    muted = Color(0xFFA9A3B8),
    line = Color(0xFF2C3250),
    gold = Color(0xFFD9BF7E),
    goldLight = Color(0xFFD9BF7E),
    sky = listOf(Color(0xFF0F1222), Color(0xFF151933), Color(0xFF1A1D35)),
    isDark = true,
)

private val LocalPalette = staticCompositionLocalOf { LightPalette }

/** Access the Vidhilok palette: `Vidhilok.palette.agni.deep`. */
object Vidhilok {
    val palette: VidhilokPalette
        @Composable @ReadOnlyComposable get() = LocalPalette.current
}

private fun scheme(p: VidhilokPalette) = if (p.isDark) {
    darkColorScheme(
        primary = p.agni.deep, onPrimary = p.agni.onDeep,
        primaryContainer = p.agni.tint, onPrimaryContainer = p.ink,
        secondary = p.akash.deep, onSecondary = p.akash.onDeep,
        secondaryContainer = p.akash.tint, onSecondaryContainer = p.ink,
        tertiary = p.jal.deep, onTertiary = p.jal.onDeep,
        background = p.ivory, onBackground = p.ink,
        surface = p.paper, onSurface = p.ink,
        surfaceVariant = p.akash.tint, onSurfaceVariant = p.muted,
        surfaceContainer = p.paper, surfaceContainerHigh = p.paper, surfaceContainerLow = p.ivory,
        outline = p.line, outlineVariant = p.line,
        error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    )
} else {
    lightColorScheme(
        primary = p.agni.deep, onPrimary = p.agni.onDeep,
        primaryContainer = p.agni.tint, onPrimaryContainer = p.ink,
        secondary = p.akash.deep, onSecondary = p.akash.onDeep,
        secondaryContainer = p.akash.tint, onSecondaryContainer = p.ink,
        tertiary = p.jal.deep, onTertiary = p.jal.onDeep,
        background = p.ivory, onBackground = p.ink,
        surface = p.paper, onSurface = p.ink,
        surfaceVariant = p.prithvi.tint, onSurfaceVariant = p.muted,
        surfaceContainer = p.paper, surfaceContainerHigh = p.paper, surfaceContainerLow = p.ivory,
        outline = p.line, outlineVariant = p.line,
        error = Color(0xFFB3261E), onError = Color.White,
    )
}

/** Headings: Tiro Devanagari Hindi (classical, made for Hindi/Sanskrit printing; has matching Latin). */
val TiroFamily = FontFamily(Font(R.font.tiro_devanagari_hindi, FontWeight.Normal))

/** Body: Mukta (Devanagari and Latin designed together; clear on small screens). */
val MuktaFamily = FontFamily(
    Font(R.font.mukta_regular, FontWeight.Normal),
    Font(R.font.mukta_medium, FontWeight.Medium),
    Font(R.font.mukta_semibold, FontWeight.SemiBold),
)

private fun tiro(size: Int, line: Int) = TextStyle(fontFamily = TiroFamily, fontSize = size.sp, lineHeight = line.sp)
private fun mukta(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = MuktaFamily, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

/** Type scale (Design System section 3). Body text is larger than usual: many users are elders. */
val VidhilokTypography = Typography(
    displayLarge = tiro(40, 48),
    displayMedium = tiro(36, 44),
    displaySmall = tiro(34, 42),
    headlineLarge = tiro(30, 38),
    headlineMedium = tiro(28, 36),
    headlineSmall = tiro(26, 34),
    titleLarge = tiro(21, 29),
    titleMedium = tiro(18, 26),
    titleSmall = mukta(16, 22, FontWeight.SemiBold),
    bodyLarge = mukta(18, 28),
    bodyMedium = mukta(16, 24),
    bodySmall = mukta(13, 18),
    labelLarge = mukta(16, 20, FontWeight.Medium),
    labelMedium = mukta(14, 18, FontWeight.Medium),
    labelSmall = mukta(12, 16, FontWeight.Medium),
)

/** Rounded everywhere: cards 24 dp, sheets 28 dp (Design System section 4). */
val VidhilokShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VidhilokTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme(palette),
            typography = VidhilokTypography,
            shapes = VidhilokShapes,
            content = content,
        )
    }
}
