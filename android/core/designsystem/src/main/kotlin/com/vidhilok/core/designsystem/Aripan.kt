package com.vidhilok.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Aripan: the rice-paste floor drawing made before every puja in Mithila (Design System section 1).
 * Drawn in a 360 × 360 box, centre (180, 180), scaled to fit.
 *
 * Opening timeline (seconds): lines 0.3–2.1 · elements 1.6–3.0 · diya 2.8–3.6 · glow 3.15–4.7.
 * [OPENING_FULL_SECONDS] is when everything is in place.
 */
const val OPENING_FULL_SECONDS = 4.4f

/** Order of awakening: heaviest to subtlest. Angle (degrees) on the outer ring. */
private val TattvaRing = listOf(
    Tattva.PRITHVI to 198f,
    Tattva.JAL to 126f,
    Tattva.AGNI to 54f,
    Tattva.VAYU to -18f,
    Tattva.AKASH to -90f,
)

private const val C = 180f

private class Stroke2(val path: Path, val start: Float, val dur: Float, val width: Float)

private fun circlePath(r: Float) = Path().apply { addOval(Rect(Offset(C, C), r)) }

private fun buildStrokes(): List<Stroke2> {
    val list = mutableListOf<Stroke2>()
    list += Stroke2(circlePath(30f), 0.3f, 0.5f, 2.4f)
    list += Stroke2(circlePath(36f), 0.45f, 0.5f, 1.4f)
    for (i in 0 until 8) {
        val a = i * PI / 4 - PI / 2
        fun p(r: Float, t: Double) = Offset(C + r * cos(t).toFloat(), C + r * sin(t).toFloat())
        val base = p(38f, a); val c1 = p(80f, a - 0.36); val c2 = p(80f, a + 0.36); val tip = p(104f, a)
        val petal = Path().apply {
            moveTo(base.x, base.y)
            quadraticTo(c1.x, c1.y, tip.x, tip.y)
            quadraticTo(c2.x, c2.y, base.x, base.y)
        }
        list += Stroke2(petal, 0.7f + i * 0.06f, 0.7f, 2.4f)
        val v0 = p(50f, a); val v1 = p(86f, a)
        list += Stroke2(Path().apply { moveTo(v0.x, v0.y); lineTo(v1.x, v1.y) }, 1.0f + i * 0.05f, 0.4f, 1.3f)
    }
    list += Stroke2(circlePath(116f), 1.1f, 0.8f, 1.6f)
    list += Stroke2(circlePath(132f), 1.3f, 0.8f, 1.2f)
    return list
}

private fun progress(t: Float, start: Float, dur: Float) = ((t - start) / dur).coerceIn(0f, 1f)

/** Draws one tattva yantra sign as an outline. [s] is the half-size. */
fun DrawScope.drawTattvaSign(kind: Tattva, center: Offset, s: Float, color: Color, width: Float, fill: Color? = null) {
    val stroke = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val (x, y) = center
    fun tri(up: Boolean, k: Float = 1.1f, w: Float = 1.1f, b: Float = 0.8f) = Path().apply {
        if (up) { moveTo(x, y - s * k); lineTo(x + s * w, y + s * b); lineTo(x - s * w, y + s * b) }
        else { moveTo(x, y + s * k); lineTo(x + s * w, y - s * b); lineTo(x - s * w, y - s * b) }
        close()
    }
    when (kind) {
        Tattva.PRITHVI -> {
            val r = Rect(Offset(x - s, y - s), Offset(x + s, y + s))
            if (fill != null) drawRect(fill, r.topLeft, r.size)
            drawRect(color, r.topLeft, r.size, style = stroke)
        }
        Tattva.JAL -> {
            val moon = Path().apply {
                moveTo(x - s, y - s * 0.2f)
                // lower arc of the crescent
                arcTo(Rect(Offset(x, y - s * 0.2f), s), 180f, -180f, false)
                // inner arc back
                arcTo(Rect(Offset(x, y - s * 0.2f), s * 1.0f, s * 0.55f), 0f, 180f, false)
                close()
            }
            if (fill != null) drawPath(moon, fill)
            drawPath(moon, color, style = stroke)
        }
        Tattva.AGNI -> {
            val t = tri(true)
            if (fill != null) drawPath(t, fill)
            drawPath(t, color, style = stroke)
        }
        Tattva.VAYU -> {
            val a = tri(true, 1.1f, 0.95f, 0.55f); val b = tri(false, 1.1f, 0.95f, 0.55f)
            if (fill != null) { drawPath(a, fill); drawPath(b, fill) }
            drawPath(a, color, style = stroke); drawPath(b, color, style = stroke)
        }
        Tattva.AKASH -> {
            if (fill != null) drawCircle(fill, s, center)
            drawCircle(color, s, center, style = stroke)
            drawCircle(color, s * 0.28f, center)
        }
    }
}

private fun Rect(center: Offset, rx: Float, ry: Float) = Rect(center.x - rx, center.y - ry, center.x + rx, center.y + ry)

/**
 * The aripan at time [t] (seconds into the opening). Pass a large [t] for the finished drawing.
 * @param line colour of the rice lines (rice-white on dark floors, geru on light backgrounds)
 * @param showTattvas draw the five element signs around the aripan
 * @param flicker 0..1 phase for the diya flame
 */
@Composable
fun Aripan(
    t: Float,
    modifier: Modifier = Modifier,
    line: Color = VidhilokColors.Rice,
    showTattvas: Boolean = true,
    showDiya: Boolean = true,
    flicker: Float = 0f,
    tattvaColors: Map<Tattva, Color> = VidhilokColors.OnFloor,
    description: String? = null,
) {
    val strokes = remember { buildStrokes() }
    val measure = remember { PathMeasure() }
    Canvas(modifier.then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)) {
        // Fit the 360 box (plus room for the tattva ring) into the canvas.
        val box = if (showTattvas) 380f else 280f
        val k = size.minDimension / box
        translate(size.width / 2 - C * k, size.height / 2 - C * k) {
            scale(k, k, pivot = Offset.Zero) {
                // Lines
                for (s in strokes) {
                    val p = progress(t, s.start, s.dur)
                    if (p <= 0f) continue
                    val style = Stroke(width = s.width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    if (p >= 1f) {
                        drawPath(s.path, line, style = style)
                    } else {
                        measure.setPath(s.path, false)
                        val part = Path()
                        measure.getSegment(0f, measure.length * p, part, true)
                        drawPath(part, line, style = style)
                    }
                }
                // Dots between petals and the dotted ring
                val dots = progress(t, 1.2f, 0.6f)
                if (dots > 0f) {
                    for (i in 0 until 8) {
                        val a = i * PI / 4 - PI / 2 + PI / 8
                        drawCircle(line.copy(alpha = line.alpha * dots), 3f, Offset(C + 100f * cos(a).toFloat(), C + 100f * sin(a).toFloat()))
                    }
                    val n = 80
                    for (i in 0 until n) {
                        val a = 2 * PI * i / n
                        drawCircle(line.copy(alpha = line.alpha * dots), 1.6f, Offset(C + 124f * cos(a).toFloat(), C + 124f * sin(a).toFloat()))
                    }
                }
                // Five elements
                if (showTattvas) {
                    TattvaRing.forEachIndexed { i, (kind, deg) ->
                        val p = progress(t, 1.6f + i * 0.28f, 0.8f)
                        if (p <= 0f) return@forEachIndexed
                        val rad = deg * PI / 180
                        val center = Offset(C + 160f * cos(rad).toFloat(), C + 160f * sin(rad).toFloat())
                        val pop = if (p < 0.6f) 0.4f + p / 0.6f * 0.75f else 1.15f - (p - 0.6f) / 0.4f * 0.15f
                        val color = tattvaColors.getValue(kind)
                        drawCircle(
                            Brush.radialGradient(listOf(Color(0xFFFFD79A).copy(alpha = 0.35f * p), Color.Transparent), center, 28f),
                            28f, center,
                        )
                        drawTattvaSign(kind, center, 11f * pop, color.copy(alpha = p), 2.6f)
                    }
                }
                // Diya at the centre
                if (showDiya) {
                    val body = progress(t, 2.8f, 0.4f)
                    if (body > 0f) {
                        val diya = Path().apply {
                            moveTo(C - 17f, C + 4f); lineTo(C + 17f, C + 4f)
                            cubicTo(C + 15f, C + 16f, C + 8f, C + 20f, C, C + 20f)
                            cubicTo(C - 8f, C + 20f, C - 15f, C + 16f, C - 17f, C + 4f); close()
                        }
                        drawPath(diya, VidhilokColors.DiyaBody.copy(alpha = body))
                    }
                    val lit = progress(t, 3.0f, 0.6f)
                    if (lit > 0f) {
                        val f = lit * (1f + 0.06f * sin(flicker * 2 * PI).toFloat())
                        scale(0.95f + 0.05f * f, f, pivot = Offset(C, C + 3f)) {
                            val outer = Path().apply {
                                moveTo(C, C - 22f); cubicTo(C + 8f, C - 10f, C + 8f, C - 2f, C, C + 3f)
                                cubicTo(C - 8f, C - 2f, C - 8f, C - 10f, C, C - 22f); close()
                            }
                            val inner = Path().apply {
                                moveTo(C, C - 11f); cubicTo(C + 3.5f, C - 5f, C + 3.5f, C - 1f, C, C + 2f)
                                cubicTo(C - 3.5f, C - 1f, C - 3.5f, C - 5f, C, C - 11f); close()
                            }
                            drawPath(outer, VidhilokColors.Flame.copy(alpha = lit))
                            drawPath(inner, VidhilokColors.FlameCore.copy(alpha = lit))
                        }
                    }
                }
            }
        }
    }
}

/** Opening background: the warm earth-red floor, with the diya's glow spreading from 3.15 s. */
@Composable
fun AripanFloor(t: Float, modifier: Modifier = Modifier, centerYFraction: Float = 0.41f) {
    Canvas(modifier) {
        drawRect(
            Brush.radialGradient(
                listOf(VidhilokColors.GeruLight, VidhilokColors.Geru, VidhilokColors.GeruDeep),
                center = Offset(size.width / 2, size.height * 0.45f),
                radius = size.maxDimension * 0.75f,
            ),
        )
        val glow = progress(t, 3.15f, 1.6f)
        if (glow > 0f) {
            val r = size.minDimension * (0.08f + 0.9f * glow)
            val c = Offset(size.width / 2, size.height * centerYFraction)
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0x8CFFC878), Color(0x26FFAA5A), Color.Transparent),
                    center = c, radius = r,
                ),
                r, c,
            )
        }
    }
}

/** A tattva sign as an icon (Design System section 5). */
@Composable
fun TattvaIcon(kind: Tattva, color: Color, modifier: Modifier = Modifier, fill: Color? = color.copy(alpha = 0.13f)) {
    Canvas(modifier) {
        val s = size.minDimension * 0.27f
        drawTattvaSign(kind, Offset(size.width / 2, size.height / 2 + s * 0.05f), s, color, size.minDimension * 0.065f, fill)
    }
}
