package com.vidhilok.feature.home

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.vidhilok.core.designsystem.MuktaFamily
import com.vidhilok.core.designsystem.TiroFamily
import java.lang.ref.SoftReference
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * The pictures and drawing of the Panchang tab (design v23). The screen and the share cards are drawn
 * with the same functions, so a shared picture is what the screen shows.
 */

/** The colours of design v23. */
internal object Pan {
    val paper = Color(0xFFF8F2E7)
    val card = Color(0xFFFFFDF7)
    val sheet = Color(0xFFFBF5E9)
    val line = Color(0xFFE9DAC0)
    val edge = Color(0xFFE3D2B4)
    val rule = Color(0xFFEFE3CD)
    val cream = Color(0xFFF6EBD3)
    val button = Color(0xFFF3E6CB)
    val ink = Color(0xFF2B1B14)
    val ink2 = Color(0xFF4D3A30)
    val soft = Color(0xFF6B574B)
    val brown = Color(0xFF7A5C44)
    val gold = Color(0xFFD7A548)
    val hit = Color(0xFFFBE3A6)
    val khar = Color(0xFFF6EDDB)
    val night = Color(0xFF1E1C55)
    val moonlight = Color(0xFFFFF1CF)
    val moonGold = Color(0xFFFFD88A)
    val plum = Color(0xFF3A1230)
    val good = Color(0xFF3F8F38)
    val bad = Color(0xFFC4432B)
    val book = Color(0xFFE8751A)
    val bookFoot = Color(0xFFA94A08)

    /** Behind an icon and its colour, by verdict. */
    val soft3 = listOf(Color(0xFFFBE0D3) to Color(0xFF8F351C), Color(0xFFFBEFD0) to Color(0xFF8A5A0C), Color(0xFFE2EFD6) to Color(0xFF2F5D24))

    /** A verdict in words. */
    val say3 = listOf(Color(0xFFA02F19), Color(0xFF8A5A0C), Color(0xFF27641F))

    /** 0 not good · 1 with care · 2 good. */
    val verdict = listOf(Color(0xFFA9482C), Color(0xFFB98016), Color(0xFF4B7A3E))
}

/** The tab's pictures, decoded once off the main thread and let go when memory is short. */
internal class PanArt private constructor(val sky: ImageBitmap, val moons: ImageBitmap, val road: ImageBitmap, val trees: ImageBitmap, private val gods: Map<PanGod, ImageBitmap>) {
    fun god(g: PanGod): ImageBitmap = gods.getValue(g)

    companion object {
        @Volatile private var kept: SoftReference<PanArt>? = null

        /** The pictures if they are in memory. */
        fun ready(): PanArt? = kept?.get()

        /** Reads the pictures; call it off the main thread. */
        fun get(c: Context): PanArt = kept?.get() ?: synchronized(this) {
            kept?.get() ?: load(c).also { kept = SoftReference(it) }
        }

        private fun load(c: Context): PanArt {
            fun read(id: Int) = BitmapFactory.decodeResource(c.resources, id, BitmapFactory.Options().apply { inScaled = false }).asImageBitmap()
            return PanArt(read(R.drawable.pan_sky), read(R.drawable.pan_moons), read(R.drawable.pan_raah), read(R.drawable.pan_ped), PanGod.entries.associateWith { read(it.pic) })
        }
    }
}

private fun p(d: String): Path = PathParser().parsePathString(d).toPath()

/** The mandir arch around a deity's picture, on the design's 432 × 514 field that starts at (84, 58). */
private val ARCH by lazy { p("M110 556V270C110 206 160 186 212 160C252 140 282 124 300 92C318 124 348 140 388 160C440 186 490 206 490 270V556Z") }
internal const val PAN_ARCH_RATIO = 514f / 432f
private val SPARK by lazy { p("M0 -7L1.7 -1.7L7 0L1.7 1.7L0 7L-1.7 1.7L-7 0L-1.7 -1.7Z") }

/** Line icons in a 24 box. */
internal enum class PanIcon(d: String) {
    LEFT("M15 5l-7 7 7 7"), RIGHT("M9 5l7 7-7 7"), CLOSE("M6 6l12 12M18 6L6 18"),
    NO("M7 7l10 10M17 7L7 17"), MID("M7 12h10"), OK("M5 12.5l4.5 4.5L19 7.5"),
    SHARE("M15.3 5a2.7 2.7 0 1 0 5.4 0a2.7 2.7 0 1 0-5.4 0M3.3 12a2.7 2.7 0 1 0 5.4 0a2.7 2.7 0 1 0-5.4 0M15.3 19a2.7 2.7 0 1 0 5.4 0a2.7 2.7 0 1 0-5.4 0M8.4 10.6l7.2-4.2M8.4 13.4l7.2 4.2"),
    PUJA("M12 11c-3-2.5-1.7-5.5 0-8.5 1.7 3 3 6 0 8.5zM4 14h16c-1 4-4 6.5-8 6.5S5 18 4 14z"),
    TRAVEL("M2.5 12a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0-19 0M15.5 8.5l-2 5-5 2 2-5z"),
    BUY("M5 8.5h14l1 12H4zM8.5 8.5a3.5 3.5 0 0 1 7 0"),
    NAYA("M12 21v-9M12 14c-6 0-7-4-7-7 5 0 7 2.5 7 7zM12 12c0-5 2.5-7.5 7-8 0 5-2 8-7 8z"),
    VIVAH("M3 14a5.5 5.5 0 1 0 11 0a5.5 5.5 0 1 0-11 0M10 14a5.5 5.5 0 1 0 11 0a5.5 5.5 0 1 0-11 0M12 7l-1.5-2L12 3l1.5 2z"),
    GRIHA("M3.5 11.5L12 4l8.5 7.5M6 10v10h12V10M10 20v-6h4v6"),
    MUNDAN("M4.5 18a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0M14.5 18a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0M8.5 16L16 4M15.5 16L8 4"),
    JANEU("M5 4c9 1 13 7 14 16M5 4c1 9 5 15 14 16M10.7 12a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0-3.6 0"),
    GAUNA("M4 10c4-5 12-5 16 0v6H4zM2 13h20M8 16v3M16 16v3M12 7v9"),
    WHATSAPP("M4 20l1.2-4A8.2 8.2 0 1 1 8.2 19zM9 8.5c-.3 3.5 3 6.7 6.5 6.5l.7-1.7-2-1-1 .9c-1.2-.5-2-1.3-2.5-2.5l.9-1-1-2z"),
    INSTAGRAM("M9 4h6a5 5 0 0 1 5 5v6a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5V9a5 5 0 0 1 5-5zM8.2 12a3.8 3.8 0 1 0 7.6 0a3.8 3.8 0 1 0-7.6 0M16.6 7.4v.01"),
    FACEBOOK("M13 21v-8h3l.5-3.5H13V7.5c0-1.2.6-2 2-2h1.8M10 13h3"),
    TELEGRAM("M20.5 4.5L3.5 11l5 2 2 6 3-3.5 4.5 3.5zM8.5 13l8-5.5-6 7"),
    X("M5 4.5l14 15M19 4.5l-14 15"),
    MESSAGES("M4 5h16v11H11l-4 4v-4H4z"),
    MORE("M6 12h.01M12 12h.01M18 12h.01"),
    OLD("M5 12.5l4 4L19 6.5M4 20h16"),
    RICE("M3 12h18c-.5 5-4 8-9 8s-8.5-3-9-8zM6 12c1-4 3.5-6 6-6s5 2 6 6"),
    CLOCK("M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0M12 7v5.5l3.5 2"),
    BELL("M6 10a6 6 0 0 1 12 0c0 5 2 6 2 7H4c0-1 2-2 2-7zM10 20.5h4"),
    TAP("M9 11V5a1.6 1.6 0 0 1 3.2 0v5.5l4.8 1c1.500.3 2.200 1.300 2 2.800l-.6 3.700c-.3 1.800-1.400 3-3.400 3h-2.500c-1.300 0-2.300-.5-3.100-1.500L5.500 15a1.500 1.500 0 0 1 2.300-1.900z"),
    SAVE("M12 4v11M7.5 11l4.5 4.5 4.5-4.5M5 20h14");

    val path: Path by lazy { p(d) }

    companion object {
        /** By verdict: 0 no · 1 with care · 2 yes. */
        val VERDICT = listOf(NO, MID, OK)
        fun of(w: PanWork) = when (w) {
            PanWork.TRAVEL -> TRAVEL; PanWork.BUY -> BUY; PanWork.NAYA -> NAYA; PanWork.VIVAH -> VIVAH
            PanWork.GRIHA -> GRIHA; PanWork.MUNDAN -> MUNDAN; PanWork.JANEU -> JANEU; PanWork.GAUNA -> GAUNA
        }
    }
}

internal fun DrawScope.panIcon(i: PanIcon, color: Color, center: Offset, size: Float, width: Float = 2f) = withTransform({
    translate(center.x - size / 2, center.y - size / 2)
    scale(size / 24f, size / 24f, Offset.Zero)
}) { drawPath(i.path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)) }

/** The Moon as it looks on tithi [t] (1–30), from the sheet of thirty. */
internal fun DrawScope.panMoon(art: PanArt, t: Int, c: Offset, r: Float, alpha: Float = 1f) = withTransform({
    translate(c.x - r, c.y - r)
    scale(r / 120f, r / 120f, Offset.Zero)
}) {
    drawImage(
        art.moons, IntOffset((t - 1) % 6 * 240, (t - 1) / 6 * 240), IntSize(240, 240), IntOffset.Zero, IntSize(240, 240),
        alpha = alpha, filterQuality = FilterQuality.Medium,
    )
}

private val UNIT_CIRCLE by lazy { Path().apply { addOval(Rect(Offset.Zero, 1f)) } }

/** A deity's face in a gold ring. */
internal fun DrawScope.panCoin(art: PanArt, g: PanGod, c: Offset, r: Float, alpha: Float = 1f) {
    drawCircle(Color(0xFF8A5A14), r * 1.14f, c, alpha = alpha)
    drawCircle(Color(0xFFE9B95A), r * 1.1f, c, alpha = alpha)
    withTransform({ translate(c.x, c.y); scale(r, r, Offset.Zero) }) {
        clipPath(UNIT_CIRCLE) {
            withTransform({ scale(1f / 190f, 1f / 190f, Offset.Zero) }) {
                drawImage(art.god(g), IntOffset(0, 30), IntSize(380, 380), IntOffset(-190, -190), IntSize(380, 380), alpha = alpha, filterQuality = FilterQuality.Medium)
            }
        }
    }
}

/** The deity in the mandir arch, [width] wide and [PAN_ARCH_RATIO] times as high. */
internal fun DrawScope.panArch(art: PanArt, g: PanGod, left: Float, top: Float, width: Float) = withTransform({
    translate(left, top)
    scale(width / 432f, width / 432f, Offset.Zero)
    translate(-84f, -58f)
}) {
    fun edge(c: Color, w: Float) = drawPath(ARCH, c, style = Stroke(w, join = StrokeJoin.Round))
    drawPath(ARCH, Color(0xFFFFF3CF))
    edge(Color(0xFFFFF3CF), 42f); edge(Color(0xFFC48A2C), 34f); edge(Color(0xFFF3CF7A), 24f)
    withTransform({ scale(1.045f, 1.035f, Offset(300f, 330f)) }) {
        drawPath(ARCH, Color(0xFF8A5A14), style = Stroke(6f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 13f))))
    }
    clipPath(ARCH) { drawImage(art.god(g), IntOffset.Zero, IntSize(380, 464), IntOffset(110, 92), IntSize(380, 464), filterQuality = FilterQuality.Medium) }
    edge(Color(0xFF8A5A14), 3f)
}

/** Where the stars of nakshatra [n] stand in a disc of radius 46: always the same for a nakshatra. */
private val NAK_STARS: List<List<Offset>> by lazy {
    val r = 46.0
    PanWords.NAK.mapIndexed { n, nak ->
        var s = n * 97L + 13
        fun rnd(): Double { s = (s * 9301 + 49297) % 233280; return s / 233280.0 }
        val out = mutableListOf<Pair<Double, Double>>()
        repeat(nak.stars) {
            var x: Double
            var y: Double
            var tries = 0
            do {
                x = (rnd() - .5) * r * 1.25; y = (rnd() - .5) * r * 1.25; tries++
            } while (tries < 40 && (hypot(x, y) > r * .72 || out.any { hypot(it.first - x, it.second - y) < r * .3 }))
            out += x to y
        }
        out.sortedBy { it.first }.map { Offset(it.first.toFloat(), it.second.toFloat()) }
    }
}

private fun DrawScope.joined(pts: List<Offset>, color: Color, width: Float, alpha: Float) {
    for (i in 1 until pts.size) drawLine(color, pts[i - 1], pts[i], width, StrokeCap.Round, alpha = alpha)
}

/** The stars of nakshatra [n] on a disc of night sky. */
internal fun DrawScope.panNak(n: Int, c: Offset, r: Float) = withTransform({ translate(c.x, c.y); scale(r / 46f, r / 46f, Offset.Zero) }) {
    drawCircle(Brush.radialGradient(listOf(Color(0xFF3E4C8C), Color(0xFF1D2452)), Offset.Zero, 45f), 45f, Offset.Zero)
    drawCircle(Pan.gold, 45f, Offset.Zero, style = Stroke(2f))
    val pts = NAK_STARS[n]
    joined(pts, Color(0xFFF3CF7A), 1f, .65f)
    pts.forEach { withTransform({ translate(it.x, it.y) }) { drawPath(SPARK, Color(0xFFFFF3CF)) } }
}

/**
 * The night-to-dawn picture, filling [size]. [upTo] is how much of it, from the top, may be used (the dawn is
 * at its foot); [bottom] keeps its foot instead of its top when some must be cut.
 */
internal fun DrawScope.panSkyBack(art: PanArt, size: Size = this.size, topLeft: Offset = Offset.Zero, upTo: Float = 1f, bottom: Boolean = false) {
    val rows = art.sky.height * upTo
    val k = max(size.width / art.sky.width, size.height / rows)
    if (k <= 0f) return
    val w = (size.width / k).roundToInt().coerceIn(1, art.sky.width)
    val h = (size.height / k).roundToInt().coerceIn(1, rows.roundToInt())
    drawImage(
        art.sky, IntOffset((art.sky.width - w) / 2, if (bottom) rows.roundToInt() - h else 0), IntSize(w, h),
        IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()), IntSize(size.width.roundToInt() + 1, size.height.roundToInt() + 1),
    )
}

/**
 * One line of text in pixels, its baseline at [y] and [x] its middle (or its start or end, by [align]). It is
 * made smaller until it fits [max]; false when even the smallest does not.
 */
internal fun DrawScope.panText(
    tm: TextMeasurer, s: String, x: Float, y: Float, size: Float, color: Color,
    tiro: Boolean = false, align: TextAlign = TextAlign.Center, max: Float = Float.MAX_VALUE,
): Boolean {
    var px = size
    var l: TextLayoutResult
    do {
        l = tm.measure(
            s, TextStyle(fontFamily = if (tiro) TiroFamily else MuktaFamily, fontWeight = if (tiro) FontWeight.Normal else FontWeight.SemiBold, fontSize = px.toSp()),
            softWrap = false, maxLines = 1, density = this, layoutDirection = layoutDirection,
        )
        px *= .94f
    } while (l.size.width > max && px > size * .4f)
    val left = when (align) { TextAlign.Left -> x; TextAlign.Right -> x - l.size.width; else -> x - l.size.width / 2f }
    drawText(l, color, Offset(left, y - l.firstBaseline))
    return l.size.width <= max
}

/** The deity in the arch as a picture of its own, [PAN_ARCH_RATIO] times as high as it is wide. */
@Composable
internal fun PanArch(art: PanArt, g: PanGod, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1 / PAN_ARCH_RATIO)) { panArch(art, g, 0f, 0f, size.width) }
}
