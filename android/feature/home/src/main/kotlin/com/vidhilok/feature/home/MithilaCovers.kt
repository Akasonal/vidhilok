package com.vidhilok.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/*
 * Book covers in the Mithila (Madhubani) manner, as in design/vidhilok-final-design.html: a cream
 * panel inside a border band of fine diagonal lines (kachni), a double outline, a row of dots, and
 * the book's symbol in double lines with hatched fills. Drawn in a 40 × 54 box.
 */

/** What a part is filled or stroked with: the deity's deep colour, its middle colour, the hatch, or a colour. */
private enum class CInk { K, A, H, CREAM, WHITE8, GREEN, WOOD, RED, GOLD, NONE }

private class CP(val d: String, val fill: CInk, val stroke: CInk = CInk.NONE, val w: Float = 0f, val dash: FloatArray? = null, val round: Boolean = false)

private fun circ(cx: Float, cy: Float, r: Float) = "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0Z"
private fun ell(cx: Float, cy: Float, rx: Float, ry: Float) = "M${cx - rx} ${cy}a$rx $ry 0 1 0 ${2 * rx} 0a$rx $ry 0 1 0 ${-2 * rx} 0Z"

private fun s(d: String, ink: CInk, w: Float, dash: FloatArray? = null, round: Boolean = false) = CP(d, CInk.NONE, ink, w, dash, round)
private fun f(d: String, fill: CInk, stroke: CInk = CInk.NONE, w: Float = 0f) = CP(d, fill, stroke, w)

private val MOTIFS: Map<String, List<CP>> by lazy {
    mapOf(
        "ring" to listOf(
            s(circ(20f, 31f, 8f), CInk.K, 2.2f), s(circ(20f, 31f, 5.6f), CInk.K, .8f),
            f("M16 22.5L20 17l4 5.5-4 2.5z", CInk.A, CInk.K, 1f), s("M18 21.5h4", CInk.WHITE8, .8f),
            f(circ(11f, 20f, .9f) + circ(29f, 20f, .9f) + circ(9f, 31f, .9f) + circ(31f, 31f, .9f), CInk.K),
        ),
        "bow" to listOf(
            s("M14 15c11 6 11 26 0 32", CInk.K, 2.4f, round = true), s("M14 15c8 6 8 26 0 32", CInk.A, 1f),
            s("M14 15v32", CInk.K, .8f), s("M9 31h22", CInk.K, 1.6f), f("M31 31l-5-3.2v6.4z", CInk.A, CInk.K, .9f),
            s("M9 31l-2.5-3M9 31l-2.5 3M11.5 31l-2.5-3M11.5 31l-2.5 3", CInk.K, .9f),
        ),
        "gada" to listOf(
            f(circ(20f, 23f, 7.5f), CInk.H, CInk.K, 1.8f), s(circ(20f, 23f, 9.5f), CInk.K, .7f, floatArrayOf(1.6f, 1.6f)),
            s("M20 15.5v-3", CInk.K, 1.6f), f(circ(20f, 11.5f, 1.4f), CInk.A, CInk.K, .8f),
            f("M19.5 30.5h1a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1h-1a1 1 0 0 1-1-1v-12a1 1 0 0 1 1-1z", CInk.A, CInk.K, 1f), s("M17.5 34h5M17.5 41h5", CInk.K, 1.3f),
        ),
        "trishul" to listOf(
            s("M20 12v33", CInk.K, 2f), s("M13 15c0 6 3 9 7 9s7-3 7-9", CInk.K, 1.8f),
            f("M20 12l-2 3h4z", CInk.A, CInk.K, 1.2f), s("M13 15l-1.6 2.6M27 15l1.6 2.6", CInk.K, 1.2f),
            f("M16 33l8 0-8 6h8z", CInk.H, CInk.K, 1.1f), s("M15 33h10M15 39h10", CInk.A, 1.2f),
        ),
        "bel" to listOf(
            s("M20 44V30", CInk.K, 1.6f),
            f("M20 31c-1-8-1-12 0-17 1 5 1 9 0 17z", CInk.H, CInk.K, 1.2f),
            f("M20 31c-6-2-9-6-10-11 4 1 8 5 10 11z", CInk.A, CInk.K, 1.2f),
            f("M20 31c6-2 9-6 10-11-4 1-8 5-10 11z", CInk.A, CInk.K, 1.2f),
            s("M20 16v13M12.5 22l6 7M27.5 22l-6 7", CInk.WHITE8, .7f),
        ),
        "lotus" to listOf(
            f("M20 15c3.5 4 3.5 10 0 15-3.5-5-3.5-11 0-15z", CInk.H, CInk.K, 1.3f),
            f("M20 30c-2-6-6-9-11-9 1 6 5 9 11 9zM20 30c2-6 6-9 11-9-1 6-5 9-11 9z", CInk.A, CInk.K, 1.3f),
            s("M8 34c4 3 8 4 12 4s8-1 12-4", CInk.K, 1.6f), s("M10 37c3 2 6 3 10 3s7-1 10-3", CInk.K, .8f),
            f(circ(20f, 43f, 1f) + circ(15f, 42.5f, .8f) + circ(25f, 42.5f, .8f), CInk.K),
        ),
        "modak" to listOf(
            f("M20 14c4 5 8 9 8 15a8 8 0 0 1-16 0c0-6 4-10 8-15z", CInk.H, CInk.K, 1.6f),
            s("M20 16v19M16.5 21c-1 5 0 10 3.5 14M23.5 21c1 5 0 10-3.5 14", CInk.K, .9f),
            s("M9 40c4 3 18 3 22 0", CInk.K, 1.8f), s("M11 43c4 1.6 14 1.6 18 0", CInk.A, 1.2f),
        ),
        "sunface" to buildList {
            val rays = StringBuilder()
            for (i in 0 until 12) {
                val t = i * 30 * Math.PI / 180
                fun pt(r: Double, a: Double) = "${(20 + r * sin(a)).toFloat()} ${(30 - r * cos(a)).toFloat()}"
                rays.append("M${pt(8.5, t - .22)}L${pt(13.0, t)}L${pt(8.5, t + .22)}z")
            }
            add(f(rays.toString(), CInk.A, CInk.K, .9f))
            add(f(circ(20f, 30f, 8f), CInk.H, CInk.K, 1.6f)); add(f(circ(20f, 30f, 5.6f), CInk.CREAM, CInk.K, .8f))
            add(s("M16.6 29c.8-1 1.8-1 2.4 0M21 29c.8-1 1.8-1 2.4 0", CInk.K, .9f))
            add(f(circ(17.8f, 29.4f, .6f) + circ(22.2f, 29.4f, .6f), CInk.K)); add(s("M18 32.4c1.2 1 2.8 1 4 0", CInk.K, .9f))
        },
        "shankh" to listOf(
            f("M27 18c-6-3-14 1-15 9-1 7 4 13 10 15l2 3 2-3c3-2 5-6 4-11-1-4-4-6-7-5-3 1-4 5-2 7", CInk.H, CInk.K, 1.6f),
            s("M27 18l3-3M27 18c2 1 3 3 3 5", CInk.K, 1.3f), s("M14 25c3 1 6 4 7 9", CInk.A, 1f),
        ),
        "kalash" to listOf(
            f("M12 28c0-4 3-6 8-6s8 2 8 6c0 7-3 13-8 13s-8-6-8-13z", CInk.H, CInk.K, 1.6f),
            f("M15 22v-3h10v3", CInk.A, CInk.K, 1.2f),
            f("M20 19c-3-2-6-2-8 0 3 1 5 1 8 0zM20 19c3-2 6-2 8 0-3 1-5 1-8 0zM20 19c-1-3-1-5 0-7 1 2 1 4 0 7z", CInk.GREEN, CInk.K, .8f),
            f(circ(20f, 12f, 2.6f), CInk.WOOD, CInk.K, .9f), s("M13 31h14", CInk.CREAM, 1.6f), s("M15 44h10", CInk.K, 1.8f),
        ),
        "naag" to listOf(
            s("M20 44c-8 0-11-4-11-7s4-6 11-6 9-2 9-5-3-5-7-5", CInk.K, 5f, round = true),
            s("M20 44c-8 0-11-4-11-7s4-6 11-6 9-2 9-5-3-5-7-5", CInk.A, 2.6f, floatArrayOf(1.6f, 1.2f), round = true),
            f("M22 21c-1-4-4-7-4-9 0-3 3-4 5-4s5 1 5 4c0 2-3 5-4 9z", CInk.H, CInk.K, 1.4f),
            f(circ(21.3f, 12.5f, .9f) + circ(24.7f, 12.5f, .9f), CInk.K), s("M23 16v3l-1 1.4M23 19l1 1.4", CInk.RED, .8f),
        ),
        "cheel" to listOf(
            f("M20 28c-4-6-10-8-15-7 3 2 6 5 7 9 3 0 6-1 8-2zM20 28c4-6 10-8 15-7-3 2-6 5-7 9-3 0-6-1-8-2z", CInk.H, CInk.K, 1.3f),
            s("M7 22.5l4 3M10 21.6l3 3.6M30 22.5l-4 3M33 21.6l-3 3.6", CInk.K, .7f),
            f(ell(20f, 31f, 3.6f, 6f), CInk.A, CInk.K, 1.3f), f(circ(20f, 24f, 2.8f), CInk.A, CInk.K, 1.2f),
            f(circ(20.6f, 23.6f, .8f), CInk.CREAM), f("M21.8 24.4l2 .8-2 .6", CInk.GOLD, CInk.K, .5f),
            s("M18 37l-2 6M20 37v7M22 37l2 6", CInk.K, 1.4f, round = true),
        ),
        "chakeva" to listOf(
            f("M9 33c0-5 4-8 8-7l2-3 1 3c-1 6-5 9-11 7z", CInk.H, CInk.K, 1.2f), f("M31 33c0-5-4-8-8-7l-2-3-1 3c1 6 5 9 11 7z", CInk.A, CInk.K, 1.2f),
            f(circ(17f, 27.5f, .8f) + circ(23f, 27.5f, .8f), CInk.K),
            f("M20 17c-3-1-4-3-4-5 3 0 4 2 4 5zM20 17c3-1 4-3 4-5-3 0-4 2-4 5z", CInk.GREEN, CInk.K, 1f), s("M20 23v-8", CInk.K, 1f),
            s("M8 38c4 2 20 2 24 0", CInk.K, 1.6f), s("M11 41h18", CInk.A, 1.2f),
        ),
        "fish" to listOf(
            f("M7 30c6-8 16-8 22 0-6 8-16 8-22 0z", CInk.H, CInk.K, 1.5f), f("M29 30l5-4v8z", CInk.A, CInk.K, 1.1f), f(circ(12f, 29f, 1.6f), CInk.CREAM, CInk.K, .8f),
        ),
    )
}

private val BOOK_MOTIF = mapOf(
    "hanuman-chalisa" to "gada", "bajrang-baan" to "bow", "sundarkand" to "ring", "shiv-chalisa" to "trishul", "shiv-stuti" to "bel",
    "durga-saptashati" to "lotus", "ganesh-stuti" to "modak", "aditya-hridayam" to "sunface", "vishnu-sahasranama" to "shankh",
    "satyanarayan-katha" to "kalash", "madhushravani" to "naag", "jitiya-vrat-katha" to "cheel", "sama-chakeva" to "chakeva",
)

private val parsed = HashMap<String, Path>()
private fun pathOf(d: String): Path = parsed.getOrPut(d) { PathParser().parsePathString(d).toPath() }

private val Cream = Color(0xFFFFF4DC)

/** Fills [path] with diagonal stripes: [bg] with [fg] lines [lw] wide every [period] units, at 45° ([up]) or −45°. */
private fun DrawScope.hatch(path: Path, bg: Color, fg: Color, period: Float, lw: Float, up: Boolean) {
    clipPath(path) {
        drawRect(bg)
        val n = ((54 + 40) / period).toInt() + 2
        for (i in -n..n) {
            val x = i * period * 1.4142f
            if (up) drawLine(fg, Offset(x, 0f), Offset(x + 60f, 60f), lw)
            else drawLine(fg, Offset(x, 60f), Offset(x + 60f, 0f), lw)
        }
    }
}

/** A cover in the Mithila manner for book [id], in its deity's colours. */
@Composable
fun MithilaCover(id: String, w: Dp, h: Dp, modifier: Modifier = Modifier) {
    val d = lookOf(id).deity
    val shape = RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 5.dp, bottomEnd = 5.dp)
    Canvas(modifier.size(w, h).shadow(4.dp, shape, spotColor = Color.Black).clip(shape)) {
        scale(size.width / 40f, size.height / 54f, Offset.Zero) { drawCover(id, d) }
        drawRect(Color.Black.copy(alpha = 0.2f), size = Size(3.dp.toPx(), size.height))
    }
}

private fun DrawScope.drawCover(id: String, d: Deity) {
    val k = d.c3
    val a = d.c2
    hatch(Path().apply { addRect(androidx.compose.ui.geometry.Rect(0f, 0f, 40f, 54f)) }, a, Cream, 2.6f, .9f, up = false)
    drawRoundRect(Cream, Offset(3.5f, 3.5f), Size(33f, 47f), CornerRadius(1.5f))
    drawRoundRect(k, Offset(3.5f, 3.5f), Size(33f, 47f), CornerRadius(1.5f), style = Stroke(1.2f))
    drawRoundRect(k, Offset(5.5f, 5.5f), Size(29f, 43f), CornerRadius(1f), style = Stroke(.6f))
    for (x in listOf(9f, 15f, 21f, 27f, 33f)) drawCircle(k, .7f, Offset(x + .5f, 8.5f))
    val parts = MOTIFS[BOOK_MOTIF[id]] ?: MOTIFS.getValue("fish")
    fun col(i: CInk) = when (i) {
        CInk.K -> k; CInk.A -> a; CInk.CREAM -> Cream; CInk.WHITE8 -> Color.White.copy(alpha = .53f); CInk.GREEN -> Color(0xFF2C9459)
        CInk.WOOD -> Color(0xFFB07A3A); CInk.RED -> Color(0xFFC8321A); CInk.GOLD -> Color(0xFFE0A72E); else -> Color.Transparent
    }
    for (p in parts) {
        val path = pathOf(p.d)
        when (p.fill) {
            CInk.NONE -> {}
            CInk.H -> hatch(path, d.c1, a, 3f, 1.1f, up = true)
            else -> drawPath(path, col(p.fill))
        }
        if (p.stroke != CInk.NONE) {
            drawPath(
                path, col(p.stroke),
                style = Stroke(
                    p.w, cap = if (p.round) StrokeCap.Round else StrokeCap.Butt, join = StrokeJoin.Round,
                    pathEffect = p.dash?.let { PathEffect.dashPathEffect(it) },
                ),
            )
        }
    }
}
