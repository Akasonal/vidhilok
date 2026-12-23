package com.vidhilok.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Hand-drawn symbols of the Panchang (design v3/v4), on a 24 × 24 grid: the tithi deities,
 * ceremony medallions and event pictures. Each is a few strokes and filled shapes.
 */

private fun c(cx: Float, cy: Float, r: Float) = "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"
private fun e(cx: Float, cy: Float, rx: Float, ry: Float) = "M${cx - rx} ${cy}a$rx $ry 0 1 0 ${2 * rx} 0a$rx $ry 0 1 0 ${-2 * rx} 0"

/** One part of a symbol: stroked, or filled with [alpha]; [color] overrides the symbol's colour. */
private class GP(val d: String, val fill: Boolean = false, val alpha: Float = 1f, val color: Color? = null, val width: Float? = null, val dash: Boolean = false) {
    val path: Path by lazy { PathParser().parsePathString(d).toPath() }
}

private fun S(d: String, color: Color? = null, width: Float? = null, dash: Boolean = false) = GP(d, color = color, width = width, dash = dash)
private fun F(d: String, alpha: Float = 1f, color: Color? = null) = GP(d, fill = true, alpha = alpha, color = color)

enum class Glyph(internal vararg val parts: Any) {
    SEND(S("M4 12l16-8-6 16-2.5-6.5z")),
    FLAME(
        F("M12 2.5c3.2 4 5.3 6.6 5.3 10.4a5.3 5.3 0 0 1-10.6 0c0-2.3 1.1-3.9 2.2-5 0 2.1.9 3.3 2.1 3.4-.3-3 .2-5.8 1-8.8z"),
        F("M12 12c1.3 1.5 2 2.5 2 3.6a2 2 0 0 1-4 0c0-1.1.7-2.1 2-3.6z", color = Color(0xFFFFE9A8)),
    ),
    LOTUS(
        F("M12 4.5c2.3 2.6 2.3 6.4 0 9.6-2.3-3.2-2.3-7 0-9.6z"),
        S("M4.5 9.5c3.3 0 6 2 7.5 5-3.8.6-6.6-1.4-7.5-5zM19.5 9.5c-3.3 0-6 2-7.5 5 3.8.6 6.6-1.4 7.5-5z"),
        S("M3.5 16.5c2.6 2 5.5 2.8 8.5 2.8s5.9-.8 8.5-2.8"),
    ),
    BANGLES(S(e(12f, 8.5f, 7f, 2.8f) + e(12f, 12.5f, 7f, 2.8f) + e(12f, 16.5f, 7f, 2.8f)), F(c(12f, 5.8f, 1.2f))),
    MODAK(
        F("M12 3.5c1.5 2.5 6.5 6 6.5 11a6.5 3.4 0 0 1-13 0c0-5 5-8.5 6.5-11z", 0.25f),
        S("M12 3.5c1.5 2.5 6.5 6 6.5 11a6.5 3.4 0 0 1-13 0c0-5 5-8.5 6.5-11zM9 10.5l2 7.4M15 10.5l-2 7.4M12 8.5v9.8"),
    ),
    SNAKE(
        S("M16.5 5.5c-2.8-1.2-6 .3-4.5 2.6 1.3 2 3.8 2.5 1.5 4.6-2.2 2-6 1.6-4.6 4.2 1.2 2.1 5 2.2 7.6 1"),
        F(c(17f, 5.6f, 1.6f)), S("M18.5 5.2l2-.8M18.5 6l2 .8"),
    ),
    FEATHER(
        S("M12 21.5V10"), F("M12 2.5c3 2 4.6 4.6 4.6 7.4S14.5 15 12 15.5C9.5 15 7.4 12.7 7.4 9.9S9 4.5 12 2.5z", 0.3f),
        F(c(12f, 9f, 2.6f)), F(c(12f, 9f, 1.2f), color = Color(0xFF1F5FBF)),
    ),
    SUN(F(c(12f, 12f, 4.2f)), S("M12 2.5v2.6M12 18.9v2.6M2.5 12h2.6M18.9 12h2.6M5.3 5.3l1.8 1.8M16.9 16.9l1.8 1.8M5.3 18.7l1.8-1.8M16.9 7.1l1.8-1.8")),
    DAMRU(F("M6.5 4h11L13 12l4.5 8h-11L11 12z", 0.3f), S("M6.5 4h11L13 12l4.5 8h-11L11 12zM12 12h6.5"), F(c(19.5f, 10f, 1.2f) + c(19.5f, 14f, 1.2f))),
    SWORD(F("M12 2.5l2.2 3.2V15h-4.4V5.7z", 0.3f), S("M12 2.5l2.2 3.2V15h-4.4V5.7zM7.5 15h9M12 15v6"), F(c(12f, 21f, 1.1f))),
    DANDA(S("M12 7v14.5"), F(c(12f, 5f, 2.6f)), S("M9.2 10.5h5.6M9.8 13.5h4.4")),
    TULSI(
        S("M12 21.5V7"),
        F("M12 9.5C8.7 9.5 6.6 7.3 6.6 4.2c3.2 0 5.4 2.1 5.4 5.3zM12 13.5c3.3 0 5.4-2.2 5.4-5.3-3.2 0-5.4 2.1-5.4 5.3zM12 17.6c-3 0-5-1.8-5-4.4 3 0 5 1.6 5 4.4z"),
        F(c(12f, 5.6f, 1.3f)),
    ),
    SHANKH(
        F("M5.5 14.5c0-5.2 4.2-9.5 9.4-9.5 2.1 0 3.4 1.2 3.4 3.1 0 4.4-4.3 9.4-9.4 11.5-2.2.9-3.4-.9-3.4-5.1z", 0.3f),
        S("M5.5 14.5c0-5.2 4.2-9.5 9.4-9.5 2.1 0 3.4 1.2 3.4 3.1 0 4.4-4.3 9.4-9.4 11.5-2.2.9-3.4-.9-3.4-5.1zM9 11c2-1 4.2-1 6.2 0M9.6 14.2c1.5-.6 3.1-.6 4.6 0M5.8 18.5l-2 2"),
    ),
    BOW(S("M6.5 3.5c6.5 3.4 6.5 13.6 0 17M6.5 3.5v17M5 12h11.5"), F(c(18.5f, 12f, 2.4f)), F(c(18.5f, 12f, 0.9f), color = Color(0xFFFFE9A8))),
    TRISHUL(
        S("M12 6.5v15M6.5 5.5c0 4.4 2.3 6.6 5.5 6.6s5.5-2.2 5.5-6.6"),
        F("M12 2.2l1.8 3.3h-3.6zM6.5 3.3l1 2.4h-2zM17.5 3.3l1 2.4h-2z"), S("M10 15.5h4"),
    ),
    FULLMOON(
        F(c(12f, 12f, 6.5f)), S(c(12f, 12f, 9.5f), dash = true),
        F(c(10f, 10.5f, 1.4f) + c(14f, 14f, 1f), color = Color(0x22000000)),
    ),
    DIYA(F("M3.5 13h17c-1 4.2-4.3 6.5-8.5 6.5S4.5 17.2 3.5 13z"), F("M12 3.5c1.6 2.1 2.6 3.4 2.6 5a2.6 2.6 0 0 1-5.2 0c0-1.6 1-2.9 2.6-5z")),
    KALASH(
        F("M8.5 9.5c-3 2-4 5-3 7.8 1 2.2 3.3 3.2 6.5 3.2s5.5-1 6.5-3.2c1-2.8 0-5.8-3-7.8z", 0.3f),
        S("M8.5 9.5c-3 2-4 5-3 7.8 1 2.2 3.3 3.2 6.5 3.2s5.5-1 6.5-3.2c1-2.8 0-5.8-3-7.8zM8 9.5h8M9.3 9.5l-.8-2.6h7l-.8 2.6M8 14.5h8"),
        F("M12 2.5c1 1 1.4 2.2 1 3.6h-2c-.4-1.4 0-2.6 1-3.6zM8 4.2c1.3-.2 2.5.4 3 1.8H9.3C8.6 5.6 8.2 5 8 4.2zM16 4.2c-1.3-.2-2.5.4-3 1.8h1.7c.7-.4 1.1-1 1.3-1.8z"),
    ),
    RINGS(S(c(9f, 13.5f, 5.2f) + c(15f, 13.5f, 5.2f)), F("M9 5.2l1.3 1.8L9 8.4 7.7 7zM15 5.2l1.3 1.8L15 8.4 13.7 7z")),
    CAUTION(F("M12 3.5l9 16H3z", 0.25f), S("M12 3.5l9 16H3zM12 9.5v4.5"), F(c(12f, 16.8f, 1.1f))),
    RIVER(
        F(c(16.5f, 6.5f, 3f)),
        S("M2.5 12.5c2 0 2-1.5 4-1.5s2 1.5 4 1.5 2-1.5 4-1.5 2 1.5 4 1.5 2-1.5 3-1.5M2.5 16.5c2 0 2-1.5 4-1.5s2 1.5 4 1.5 2-1.5 4-1.5 2 1.5 4 1.5 2-1.5 3-1.5M2.5 20.5c2 0 2-1.5 4-1.5s2 1.5 4 1.5 2-1.5 4-1.5 2 1.5 4 1.5"),
    ),
    KITE(F("M12 2.5l6.5 7.5L12 17.5 5.5 10z", 0.35f), S("M12 2.5l6.5 7.5L12 17.5 5.5 10zM12 2.5v15M5.5 10h13M12 17.5c-1 2 1 2.5 0 4.5")),
    HOUSE(
        F("M4.5 11L12 4.5l7.5 6.5V20h-15z", 0.25f), S("M4.5 11L12 4.5l7.5 6.5V20h-15zM10 20v-5h4v5M3 12l9-8 9 8"),
        S("M7 11.5c1.2 1 2.2 1 3 0 .8 1 2 1 3 0 .8 1 2 1 3 0"),
    ),
    DOLI(F("M6 10c0-3.3 2.7-5.5 6-5.5s6 2.2 6 5.5v7H6z", 0.3f), S("M6 10c0-3.3 2.7-5.5 6-5.5s6 2.2 6 5.5v7H6zM1.5 10h21M9.5 17v-4.5h5V17"), F(c(12f, 3.3f, 1f))),
    JANEU(
        F(c(12f, 6.5f, 3.2f), 0.3f), S(c(12f, 6.5f, 3.2f)), S("M5.5 21.5c0-6 2.9-9.5 6.5-9.5s6.5 3.5 6.5 9.5"),
        S("M8.6 12.8l7.6 8.4", color = Color(0xFFFFD98A), width = 2f),
    ),
    MUNDAN(
        F(c(11f, 12.5f, 6.3f), 0.3f), S(c(11f, 12.5f, 6.3f)), S("M11 6.2c0-2 .8-3 2.4-3.4"),
        F(c(9f, 12f, 0.9f) + c(13f, 12f, 0.9f)), S("M9.5 15c1 .8 2 .8 3 0M17.5 17.5l4 4M21.5 17.5l-4 4"),
    ),
    BELL(S("M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 20a2 2 0 0 0 4 0")),
    MIC(S("M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11a7 7 0 0 0 14 0M12 18v3")),
    BACK(S("m15 5-7 7 7 7")),
    CALENDAR(S("M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3 10h18M8 3v4M16 3v4")),
}

@Composable
fun GlyphView(g: Glyph, color: Color, size: Dp, modifier: Modifier = Modifier, width: Float = 1.7f) {
    Canvas(modifier.size(size)) {
        scale(this.size.minDimension / 24f, Offset.Zero) { drawGlyph(g, color, width) }
    }
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGlyph(g: Glyph, color: Color, width: Float = 1.7f) {
    g.parts.forEach { any ->
        val p = any as GP
        val col = p.color ?: color
        if (p.fill) drawPath(p.path, col.copy(alpha = col.alpha * p.alpha), style = Fill)
        else drawPath(
            p.path, col,
            style = Stroke(p.width ?: width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = if (p.dash) PathEffect.dashPathEffect(floatArrayOf(1.5f, 2.4f)) else null),
        )
    }
}

/** An aripan medallion: white petals and dots around a coloured disc with a symbol. */
@Composable
fun Medal(g: Glyph, color: Color, size: Dp, modifier: Modifier = Modifier, petals: Color = Color.White) {
    Canvas(modifier.size(size)) {
        scale(this.size.minDimension / 96f, Offset.Zero) {
            val ctr = Offset(48f, 48f)
            for (i in 0 until 16) {
                val a = i * 22.5 * PI / 180
                drawCircle(petals.copy(alpha = 0.8f), 2f, Offset(48f + 43f * cos(a).toFloat(), 48f + 43f * sin(a).toFloat()))
            }
            for (i in 0 until 8) rotate(i * 45f, ctr) {
                drawOval(petals.copy(alpha = 0.9f), Offset(41f, 4f), androidx.compose.ui.geometry.Size(14f, 26f))
            }
            drawCircle(color, 25f, ctr)
            drawCircle(Color.White, 25f, ctr, style = Stroke(3f))
            translate(33f, 33f) { scale(1.25f, Offset.Zero) { drawGlyph(g, Color.White, 1.8f) } }
        }
    }
}

/** Each tithi's deity and symbol (traditional list; a pandit is to confirm). */
internal data class TithiLord(val glyph: Glyph, val color: Color, val name: Localized)

internal val TITHI_LORD: Map<Int, TithiLord> by lazy { mapOf(
    1 to TithiLord(Glyph.FLAME, Color(0xFFE8541C), Localized("अग्नि", "अग्नि", "Agni")),
    2 to TithiLord(Glyph.LOTUS, Color(0xFFD9467E), Localized("ब्रह्मा", "ब्रह्मा", "Brahma")),
    3 to TithiLord(Glyph.BANGLES, Color(0xFFE0457B), Localized("गौरी", "गौरी", "Gauri")),
    4 to TithiLord(Glyph.MODAK, Color(0xFFF08A24), Localized("गणेश", "गणेश", "Ganesha")),
    5 to TithiLord(Glyph.SNAKE, Color(0xFF2E9E6B), Localized("नाग", "नाग", "Naga")),
    6 to TithiLord(Glyph.FEATHER, Color(0xFF2F6FD6), Localized("कार्तिकेय", "कार्तिकेय", "Kartikeya")),
    7 to TithiLord(Glyph.SUN, Color(0xFFF2A007), Localized("सूर्य", "सूर्य", "Surya")),
    8 to TithiLord(Glyph.DAMRU, Color(0xFF5D6BC9), Localized("रुद्र", "रुद्र", "Rudra")),
    9 to TithiLord(Glyph.SWORD, Color(0xFFD23A3A), Localized("दुर्गा", "दुर्गा", "Durga")),
    10 to TithiLord(Glyph.DANDA, Color(0xFF4E5D78), Localized("यम", "यम", "Yama")),
    11 to TithiLord(Glyph.TULSI, Color(0xFF1F9A55), Localized("विश्वेदेव · विष्णु व्रत", "विश्वेदेव · विष्णु व्रत", "Vishvedevas · Vishnu vrat")),
    12 to TithiLord(Glyph.SHANKH, Color(0xFF2C7FB8), Localized("विष्णु", "विष्णु", "Vishnu")),
    13 to TithiLord(Glyph.BOW, Color(0xFFE05BA8), Localized("कामदेव", "कामदेव", "Kamadeva")),
    14 to TithiLord(Glyph.TRISHUL, Color(0xFF5A55C8), Localized("शिव", "शिव", "Shiva")),
    15 to TithiLord(Glyph.FULLMOON, Color(0xFFC9A227), Localized("चन्द्र", "चंद्र", "Chandra")),
    30 to TithiLord(Glyph.DIYA, Color(0xFF6B4FA0), Localized("पितर", "पितर", "Pitr (ancestors)")),
) }

internal val PDay.lord: TithiLord get() = TITHI_LORD[if (tithiN == 30) 30 else minOf(tithiN, 15)] ?: TITHI_LORD[1]!!

/** A picture for an event: its symbol and two colours. */
internal data class EvArt(val glyph: Glyph, val c1: Color, val c2: Color)

internal fun evArt(e: PEvent): EvArt {
    val h = e.t.hi.orEmpty()
    var k = Glyph.DIYA
    var c1 = Color(0xFFFF9A3C)
    var c2 = Color(0xFFE8541C)
    when (e.c) {
        "vrat" -> { k = Glyph.KALASH; c1 = Color(0xFFA86BEA); c2 = Color(0xFF5B2A9E) }
        "snan" -> { k = Glyph.RIVER; c1 = Color(0xFF4FC3F7); c2 = Color(0xFF1C6FB8) }
        "puja" -> { k = Glyph.FLAME; c1 = Color(0xFFFFB648); c2 = Color(0xFFE8761C) }
    }
    if (h.contains("पूर्णिमा")) { k = if (e.c == "snan") Glyph.RIVER else Glyph.FULLMOON; if (e.c != "snan") { c1 = Color(0xFFF4C95D); c2 = Color(0xFFB7791F) } }
    if (h.contains("एकादशी")) { k = Glyph.TULSI; c1 = Color(0xFF4CC38A); c2 = Color(0xFF13784A) }
    if (h.contains("संक्रान्ति") || h.contains("संक्रांति")) { k = Glyph.KITE; c1 = Color(0xFFFFB648); c2 = Color(0xFFE8541C) }
    if (h.contains("छठ") || h.contains("सूर्य")) k = Glyph.SUN
    if (h.contains("शिव")) k = Glyph.TRISHUL
    if (h.contains("चतुर्थी") || h.contains("गणेश")) k = Glyph.MODAK
    if (h.contains("अमावस्या") || h.contains("पितृ")) { k = Glyph.DIYA; c1 = Color(0xFF8C6BC8); c2 = Color(0xFF4B2F86) }
    return EvArt(k, c1, c2)
}

/** The ceremonies of the muhurat section: key in the data, symbol, two colours. */
internal data class Ceremony(val key: String, val glyph: Glyph, val c1: Color, val c2: Color)

internal val CEREMONIES: List<Ceremony> by lazy { listOf(
    Ceremony("विवाह", Glyph.RINGS, Color(0xFFF0668E), Color(0xFFB8304F)),
    Ceremony("उपनयन", Glyph.JANEU, Color(0xFFF6B24A), Color(0xFFD2691E)),
    Ceremony("मुण्डन", Glyph.MUNDAN, Color(0xFF34C6B4), Color(0xFF0A7A70)),
    Ceremony("द्विरागमन", Glyph.DOLI, Color(0xFF9B7BFF), Color(0xFF5B3BC9)),
    Ceremony("गृहप्रवेश", Glyph.HOUSE, Color(0xFF5AA8F0), Color(0xFF245FB0)),
) }

/** A light moon (design v4): pale disc, golden lit part, [lit] 0…1, growing when [wax]. */
@Composable
fun LightMoon(lit: Float, wax: Boolean, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f * (40f / 46f)
        val ctr = center
        drawCircle(Color(0xFFE2E5F0), r, ctr)
        drawCircle(Color(0xFFC9CEDF), r, ctr, style = Stroke(r / 20f))
        val brush = Brush.radialGradient(
            0f to Color(0xFFFFFDF0), 0.65f to Color(0xFFFFE7A0), 1f to Color(0xFFF1C25B),
            center = Offset(ctr.x - r * 0.2f, ctr.y - r * 0.3f), radius = r * 1.4f,
        )
        when {
            lit <= 0.01f -> Unit
            lit >= 0.99f -> drawCircle(brush, r, ctr)
            else -> {
                val rx = r * abs(1 - 2 * lit)
                val s1 = if (wax) 1 else 0
                val s2 = if ((lit > 0.5f) == wax) 1 else 0
                val path = PathParser().parsePathString("M0 ${-r} A$r $r 0 0 $s1 0 $r A$rx $r 0 0 $s2 0 ${-r}Z").toPath()
                translate(ctr.x, ctr.y) { drawPath(path, brush) }
            }
        }
    }
}
