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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import kotlin.math.abs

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
    BELL(S("M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 20a2 2 0 0 0 4 0")),
    MIC(S("M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11a7 7 0 0 0 14 0M12 18v3")),
    BACK(S("m15 5-7 7 7 7")),
    CALENDAR(S("M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3 10h18M8 3v4M16 3v4")),
    GADA(F(c(12f, 8f, 4.5f)), S("M12 12.5V21M9 21h6", width = 2.4f)),
    CHAKRA(S(c(12f, 12f, 7.5f), width = 2.2f), F(c(12f, 12f, 2f)), S("M12 4.5v15M4.5 12h15M6.7 6.7l10.6 10.6M17.3 6.7L6.7 17.3", width = 1.3f)),
    VEENA(S("M5 19l12-12", width = 2f), F(c(7f, 17f, 3.5f) + c(17.5f, 6.5f, 2f)), S("M9 13l2 2M12 10l2 2", width = 1.2f)),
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

/** The lit part of a moon of radius [r] at [c], [f] 0…1 lit, growing on the right when [wax]. */
internal fun moonLitPath(c: Offset, r: Float, f: Float, wax: Boolean): androidx.compose.ui.graphics.Path {
    val p = androidx.compose.ui.graphics.Path()
    if (f >= .995f) { p.addOval(androidx.compose.ui.geometry.Rect(c, r)); return p }
    if (f <= .005f) return p
    val rx = abs(2 * f - 1) * r
    val outer = androidx.compose.ui.geometry.Rect(c.x - r, c.y - r, c.x + r, c.y + r)
    val inner = androidx.compose.ui.geometry.Rect(c.x - rx, c.y - r, c.x + rx, c.y + r)
    // the lit half of the rim, then back along the terminator (an ellipse)
    if (wax) {
        p.arcTo(outer, -90f, 180f, true)
        p.arcTo(inner, 90f, if (f > .5f) 180f else -180f, false)
    } else {
        p.arcTo(outer, -90f, -180f, true)
        p.arcTo(inner, 90f, if (f > .5f) -180f else 180f, false)
    }
    p.close()
    return p
}
