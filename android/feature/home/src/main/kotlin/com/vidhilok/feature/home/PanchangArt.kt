package com.vidhilok.feature.home

import android.content.Context
import android.graphics.BitmapFactory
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The pictures and drawing of the Panchang tab (design v15). The screen and the share cards are drawn
 * with the same functions, so a shared picture is what the screen shows.
 */

/** The colours of design v15. */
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

    /** 0 not good · 1 with care · 2 good. */
    val verdict = listOf(Color(0xFFA9482C), Color(0xFFB98016), Color(0xFF4B7A3E))
}

/** The tab's pictures, decoded once off the main thread and let go when memory is short. */
internal class PanArt private constructor(val sky: ImageBitmap, val moons: ImageBitmap, private val gods: Map<PanGod, ImageBitmap>) {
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
            return PanArt(read(R.drawable.pan_sky), read(R.drawable.pan_moons), PanGod.entries.associateWith { read(it.pic) })
        }
    }
}

private fun p(d: String): Path = PathParser().parsePathString(d).toPath()

/** The mandir arch around a deity's picture, on the design's 432 × 514 field that starts at (84, 58). */
private val ARCH by lazy { p("M110 556V270C110 206 160 186 212 160C252 140 282 124 300 92C318 124 348 140 388 160C440 186 490 206 490 270V556Z") }
internal const val PAN_ARCH_RATIO = 514f / 432f
internal val PAN_STAR by lazy { p("M0 -10L2.9 -3.6L9.8 -3.1L4.6 1.5L6.2 8.3L0 4.7L-6.2 8.3L-4.6 1.5L-9.8 -3.1L-2.9 -3.6Z") }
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
    SAVE("M12 4v11M7.5 11l4.5 4.5 4.5-4.5M5 20h14");

    val path: Path by lazy { p(d) }

    companion object {
        /** By verdict: 0 no · 1 with care · 2 yes. */
        val VERDICT = listOf(NO, MID, OK)
        fun of(w: PanWork) = when (w) {
            PanWork.PUJA -> PUJA; PanWork.TRAVEL -> TRAVEL; PanWork.BUY -> BUY; PanWork.NAYA -> NAYA; PanWork.VIVAH -> VIVAH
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

/** One of the day's five stars: [v] 2 full · 1 pale · 0 empty with a broken edge. [s] is the size of one of the design's units. */
internal fun DrawScope.panStar(v: Int, c: Offset, s: Float) = withTransform({ translate(c.x, c.y); scale(s, s, Offset.Zero) }) {
    drawPath(PAN_STAR, listOf(Color(0xFFE6DCCB), Color(0xFFF7D98C), Color(0xFFEFA527))[v])
    drawPath(
        PAN_STAR, listOf(Color(0xFFA9482C), Color(0xFFC48A2C), Color(0xFFB36E0E))[v],
        style = Stroke(1.3f, join = StrokeJoin.Round, pathEffect = if (v == 0) PathEffect.dashPathEffect(floatArrayOf(2.5f, 2f)) else null),
    )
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

/** A nakshatra on the map of "my sky": bright once its star is won ([has]), ringed when the Moon is there ([now]). */
internal fun DrawScope.panNakOnMap(n: Int, c: Offset, k: Float, has: Boolean, now: Boolean) = withTransform({ translate(c.x, c.y); scale(k, k, Offset.Zero) }) {
    val dim = Color(0xFFC9C3EE)
    if (has) drawCircle(Pan.moonGold, 21f, Offset.Zero, alpha = .22f)
    drawCircle(if (has) Color(0xFF2D2768) else Color(0x1CFFFFFF), 15.5f, Offset.Zero)
    drawCircle(if (has) Pan.moonGold else dim, 15.5f, Offset.Zero, alpha = if (has) 1f else .55f, style = Stroke(if (has) 2f else .8f))
    val pts = NAK_STARS[n].map { it * .3f }
    joined(pts, if (has) Pan.moonGold else dim, 1f, if (has) .9f else .45f)
    pts.forEach { drawCircle(if (has) Color(0xFFFFF3CF) else dim, if (has) 1.9f else 1.3f, it, alpha = if (has) 1f else .8f) }
    if (now) drawCircle(Pan.moonGold, 19.5f, Offset.Zero, style = Stroke(1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f))))
}

private val RAY by lazy { p("M-3.2 -12L0 -19L3.2 -12Z") }

/** A small sun; at [k] 1 its disc has a radius of 11. */
internal fun DrawScope.panSun(c: Offset, k: Float) = withTransform({ translate(c.x, c.y); scale(k, k, Offset.Zero) }) {
    repeat(12) { i -> withTransform({ rotate(i * 30f, Offset.Zero) }) { drawPath(RAY, Color(0xFFE8932C)) } }
    drawCircle(Color(0xFFF7B733), 11f, Offset.Zero)
    drawCircle(Color(0xFFD07F1B), 11f, Offset.Zero, style = Stroke(1.5f))
}

/** What each day shows in the sky: its moon, or, through a lens, one of the five limbs. */
internal fun DrawScope.panFace(art: PanArt, book: PanBook, x: PanDay, lens: Int?, front: Boolean, c: Offset, r: Float, alpha: Float = 1f) {
    fun plate() { drawCircle(Color(0xFFF6E6C5), r, c); drawCircle(Pan.gold, r, c, style = Stroke(r / 23f)) }
    when (lens) {
        1 -> panCoin(art, PAN_VAAR[x.w], c, r * .9f, alpha)
        2 -> panNak(x.nak, c, r)
        3 -> { plate(); panSun(c + Offset(-r * .3f, 0f), r / 34f); panMoon(art, x.t, c + Offset(r * .36f, 0f), r * .37f) }
        4 -> {
            plate()
            panMoon(art, x.t, c, r * .74f)
            // the half of the tithi that is not this karana is veiled
            val m = r * .76f
            drawArc(Color(0xC7F6E6C5), if (x.karana.firstHalf) -90f else 90f, 180f, true, c - Offset(m, m), Size(2 * m, 2 * m))
            drawLine(Color(0xFF97391F), c - Offset(0f, r * .87f), c + Offset(0f, r * .87f), r / 23f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(r / 15f, r / 11f)))
        }
        else -> {
            val god = if (front || lens != null) null else book.special(x.date).firstOrNull { it.pictured }?.god
            if (god != null) panCoin(art, god, c, r * .9f, alpha) else panMoon(art, x.t, c, r, alpha)
        }
    }
}

/** A day's place on the orbit, in the design's 360 × 430 field; [z] is 1 in front and 0 behind the deity. */
internal class PanPlace(val c: Offset, val r: Float, val z: Float, val alpha: Float)

/** [q] is how many days the moon stands from the front. */
internal fun panPlace(q: Float): PanPlace {
    val far = abs(q)
    val a = (if (q < 0) -1f else 1f) * min(180f, 10.2f * far + 27f * (1 - exp(-.9f * far))) * PI.toFloat() / 180f
    val z = (cos(a) + 1) / 2
    return PanPlace(Offset(180 + 162 * sin(a), 262 + 58 * cos(a)), (10 + 31 * z * z + 50 * exp(-2.9f * q * q)) / 2, z, .5f + .5f * z)
}

/** The days around [pos] circling [god]: far moons, the deity, then the near moons. Drawn on the design's field. */
internal fun DrawScope.panOrbit(art: PanArt, book: PanBook, pos: Float, lens: Int?, god: PanGod) {
    val c = pos.roundToInt()
    val days = (max(0, c - 14)..min(book.size - 1, c + 15)).mapNotNull { i -> book.day(book.p.first.plusDays(i.toLong()))?.let { Triple(it, panPlace(i - pos), i == c) } }
        .sortedBy { it.second.z }
    fun draw(d: Triple<PanDay, PanPlace, Boolean>) {
        val at = d.second
        if (d.third) drawCircle(Brush.radialGradient(listOf(Color(0xCCFFE7AE), Color(0x00FFE7AE)), at.c, at.r * 1.4f), at.r * 1.4f, at.c)
        panFace(art, book, d.first, lens, d.third, at.c, at.r, at.alpha)
    }
    val box = Offset(18f, 204f) to Size(324f, 116f)
    drawArc(Color(0xFFF3CF7A), 180f, 180f, false, box.first, box.second, alpha = .6f, style = Stroke(1.5f))
    days.filter { it.second.z <= .5f }.forEach(::draw)
    panArch(art, god, 105f, 78f, 150f)
    drawArc(Color(0xFFFFE3A2), 0f, 180f, false, box.first, box.second, alpha = .85f, style = Stroke(2f))
    days.filter { it.second.z > .5f }.forEach(::draw)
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

/** The clock times around the lotus, on a field [k] times the design's. */
internal fun DrawScope.panLotusTimes(tm: TextMeasurer, t: PanTx, x: PanDay, topLeft: Offset, k: Float, ends: Color, others: Color) {
    for (i in 0..8) {
        val m = if (i < 8) x.petals[i].span.a else x.ss
        val at = panLotusPoint(-90f + 22.5f * i, 151f)
        val time = t.digits("${(m / 60 + 11) % 12 + 1}:${(m % 60).toString().padStart(2, '0')}")
        val end = i == 0 || i == 8
        panText(tm, time, topLeft.x + at.x.coerceIn(18f, 318f) * k, topLeft.y + (if (end) 214f else at.y + 4f) * k, 12.5f * k, if (end) ends else others)
    }
}

/** A petal of the lotus, [len] long and [w] wide, pointing up from the flower's heart. */
private fun petalPath(len: Float, w: Float) = Path().apply {
    moveTo(0f, -14f)
    cubicTo(-w, -len * .42f, -w * .86f, -len * .8f, 0f, -len)
    cubicTo(w * .86f, -len * .8f, w, -len * .42f, 0f, -14f)
    close()
}

private val OPEN_PETAL by lazy { petalPath(126f, 31f) }
private val OPEN_PICKED by lazy { petalPath(134f, 31f) }
private val SHUT_PETAL by lazy { petalPath(92f, 17f) }
private val SHUT_PICKED by lazy { petalPath(100f, 17f) }
private val PETAL_FILL = listOf(
    listOf(Color(0xFF7A6A9C), Color(0xFF3F3568)), listOf(Color(0xFFFFE9B8), Color(0xFFC98F6A)), listOf(Color(0xFFFFF9E2), Color(0xFFEFA93A)),
)

/** The heart of the lotus on its 336 × 222 field, and the angle of part [i] of the day (up is 0). */
internal val PAN_LOTUS_HEART = Offset(168f, 196f)
internal fun panPetalAngle(i: Int) = -78.75f + 22.5f * i
internal fun panLotusPoint(angle: Float, r: Float) = (angle * PI.toFloat() / 180f).let { PAN_LOTUS_HEART + Offset(r * sin(it), -r * cos(it)) }

/** The day's eight parts as petals, open where the time is good. [picked] stands out; the sun is at [now]. */
internal fun DrawScope.panLotus(petals: List<PanPetal>, picked: Int?, now: Int?) {
    drawOval(Color(0xFF17143F), Offset(18f, 187f), Size(300f, 26f), alpha = .28f)
    for (i in listOf(0, 7, 1, 6, 2, 5, 3, 4)) {
        val p = petals[i]
        val on = i == picked
        val open = p.v > 0
        val len = (if (open) 126f else 92f) + if (on) 8f else 0f
        withTransform({ translate(PAN_LOTUS_HEART.x, PAN_LOTUS_HEART.y); rotate(panPetalAngle(i), Offset.Zero) }) {
            val path = if (open) (if (on) OPEN_PICKED else OPEN_PETAL) else if (on) SHUT_PICKED else SHUT_PETAL
            drawPath(path, Brush.verticalGradient(PETAL_FILL[p.v], -len, -14f))
            drawPath(path, if (on) Color.White else if (open) Color(0xFFB9761C) else Color(0xFFA79BC6), style = Stroke(if (on) 2.5f else 1.2f))
            drawLine(if (open) Color(0xFFD58F2A) else Color(0xFFA79BC6), Offset(0f, -24f), Offset(0f, -len * .8f), 1f, alpha = .5f)
        }
    }
    if (now != null) panSun(panLotusPoint(panPetalAngle(now), (if (petals[now].v > 0) 126f else 92f) + 17f), .62f)
    val heart = Offset(168f, 194f)
    drawCircle(Color(0xFFF7C95C), 17f, heart)
    drawCircle(Color(0xFFA8661A), 17f, heart, style = Stroke(1.5f))
    repeat(7) { k ->
        val a = k * PI.toFloat() / 3
        drawCircle(Color(0xFFA8661A), 1.7f, if (k == 0) heart else heart + Offset(9 * cos(a), 9 * sin(a)))
    }
}

/** The seal of an answer: a scalloped disc with a tick, a dash or a cross. */
internal fun DrawScope.panSeal(v: Int, c: Offset, r: Float) = withTransform({ translate(c.x, c.y); scale(r / 38f, r / 38f, Offset.Zero) }) {
    val edge = Path()
    repeat(36) { i ->
        val a = i * PI.toFloat() / 18
        val q = if (i % 2 == 0) 38f else 33f
        if (i == 0) edge.moveTo(q * cos(a), q * sin(a)) else edge.lineTo(q * cos(a), q * sin(a))
    }
    edge.close()
    drawPath(edge, Pan.verdict[v])
    drawCircle(Color(0xFFFFF1CF), 27f, Offset.Zero, style = Stroke(1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 3.5f))))
    panIcon(PanIcon.VERDICT[v], Color(0xFFFFF7E4), Offset.Zero, 36f, 3f)
}

/** "My sky" lays the 27 star houses out in rows of seven, the path winding back and forth, on a 336 × 248 field. */
internal const val PAN_MAP_W = 336f
internal const val PAN_MAP_H = 248f
internal fun panMapPoint(i: Int): Offset {
    val row = i / 7
    val col = i % 7
    return Offset(24f + (if (row % 2 == 1) 6 - col else col) * 48f, 34f + row * 59f + sin(col * .9f + row) * 7f)
}

internal fun DrawScope.panMap(won: Set<Int>, moonAt: Int?, picked: Int?) {
    for (i in 1..26) drawLine(Color(0xFFFFE7AE), panMapPoint(i - 1), panMapPoint(i), 1f, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(1f, 6f)), alpha = .5f)
    for (i in 0..26) {
        val c = panMapPoint(i)
        if (i == picked) drawRoundRect(Color(0x2BFFFFFF), c - Offset(23f, 27f), Size(46f, 54f), androidx.compose.ui.geometry.CornerRadius(14f))
        panNakOnMap(i, c, 1.1f, i in won, i == moonAt)
    }
}
