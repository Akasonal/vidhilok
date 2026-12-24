package com.vidhilok.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser

/*
 * The puja pictures of design home-cosmos-v6: a temple arch with the puja's sign inside it and a
 * lit diya on each side. Everything is drawn (208 × 150 units), nothing is a bitmap.
 */

internal class PMark(d: String, val fill: Long?, val line: Long?, val width: Float, val dashed: Boolean = false) {
    val path by lazy { PathParser().parsePathString(d).toPath() }
}

internal enum class PujaSign(val marks: List<PMark>) {
    KALASH(listOf(
        PMark("M84 74h40c0 24-8 40-20 40S84 98 84 74z", 0xFFFFF3D6, 0xFF5A2A0A, 2f),
        PMark("M90 74c0-6 6-9 14-9s14 3 14 9", 0xFFF4C06A, 0xFF5A2A0A, 2f),
        PMark("M94 64c-10-2-16-10-16-16 8 0 14 6 18 12M114 64c10-2 16-10 16-16-8 0-14 6-18 12", 0xFF3FA56C, 0xFF5A2A0A, 1.5f),
        PMark("M94 54a10 12 0 1 0 20 0a10 12 0 1 0 -20 0Z", 0xFFB5793A, 0xFF5A2A0A, 2f),
        PMark("M90 90h28", null, 0xFFE8742B, 3f),
        PMark("M98 98l6 6 6-6", null, 0xFFE8742B, 2f),
    )),
    SHIV(listOf(
        PMark("M64 108a40 10 0 1 0 80 0a40 10 0 1 0 -80 0Z", 0xFFF4C06A, 0xFF5A2A0A, 2f),
        PMark("M140 108h16", null, 0xFF5A2A0A, 5f),
        PMark("M84 106V76c0-14 9-24 20-24s20 10 20 24v30", 0xFFFFF3D6, 0xFF5A2A0A, 2f),
        PMark("M90 74h28M90 80h28M90 86h28", null, 0xFF9EA8D4, 2.5f),
        PMark("M101 66a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", 0xFFC0392B, null, 1f),
        PMark("M100 40c-6 4-6 10 0 12 6-2 6-8 0-12zM108 40c6 4 6 10 0 12", 0xFF3FA56C, 0xFF5A2A0A, 1.2f),
        PMark("M104 22v18", null, 0xFF8FD6DA, 2f, dashed = true),
    )),
    MODAK(listOf(
        PMark("M104 40c14 16 26 30 26 46a26 26 0 0 1-52 0c0-16 12-30 26-46z", 0xFFFFF3D6, 0xFF5A2A0A, 2f),
        PMark("M104 40v72M92 58c-4 16-4 34 2 52M116 58c4 16 4 34-2 52", null, 0xFF5A2A0A, 1.5f),
        PMark("M70 114a34 6 0 1 0 68 0a34 6 0 1 0 -68 0Z", 0xFFF4C06A, 0xFF5A2A0A, 2f),
        PMark("M73 58a5 5 0 1 0 10 0a5 5 0 1 0 -10 0Z", 0xFF3FA56C, null, 1f),
        PMark("M127 58a5 5 0 1 0 10 0a5 5 0 1 0 -10 0Z", 0xFF3FA56C, null, 1f),
    )),
    GADA(listOf(
        PMark("M84 60a20 20 0 1 0 40 0a20 20 0 1 0 -40 0Z", 0xFFF4C06A, 0xFF5A2A0A, 2f),
        PMark("M88 52h32M88 66h32M104 40v40", null, 0xFF5A2A0A, 1.5f),
        PMark("M100 38a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z", 0xFFF4C06A, 0xFF5A2A0A, 1.5f),
        PMark("M103 80h2a3 3 0 0 1 3 3v28a3 3 0 0 1 -3 3h-2a3 3 0 0 1 -3 -3v-28a3 3 0 0 1 3 -3z", 0xFFFFF3D6, 0xFF5A2A0A, 2f),
        PMark("M97 112h14a3 3 0 0 1 3 3v0a3 3 0 0 1 -3 3h-14a3 3 0 0 1 -3 -3v0a3 3 0 0 1 3 -3z", 0xFFE8742B, 0xFF5A2A0A, 1.5f),
    )),
    TRISHUL(listOf(
        PMark("M104 30v86", null, 0xFF5A2A0A, 7f),
        PMark("M104 30v86", null, 0xFFFFF3D6, 3f),
        PMark("M82 34c0 22 8 34 22 34s22-12 22-34", null, 0xFF5A2A0A, 6f),
        PMark("M82 34c0 22 8 34 22 34s22-12 22-34", null, 0xFFF4C06A, 3f),
        PMark("M104 24l-6 12h12z", 0xFFF4C06A, 0xFF5A2A0A, 1.5f),
        PMark("M96 84l8 6 8-6", 0xFFC0392B, 0xFF5A2A0A, 1.2f),
        PMark("M96 96h16a2 2 0 0 1 2 2v1a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-1a2 2 0 0 1 2 -2z", 0xFFE8742B, null, 1f),
    )),
    HOME(listOf(
        PMark("M66 74l38-30 38 30", null, 0xFF5A2A0A, 3f),
        PMark("M74 70v44h60V70l-30-22z", 0xFFFFF3D6, 0xFF5A2A0A, 2f),
        PMark("M96 114V92h16v22", 0xFFF4C06A, 0xFF5A2A0A, 2f),
        PMark("M78 76q26 12 52 0", null, 0xFF2E7D4F, 1.5f),
        PMark("M81.5 80a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0Z", 0xFFE8742B, null, 1f),
        PMark("M93.5 83a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0Z", 0xFFF4A62A, null, 1f),
        PMark("M109.5 83a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0Z", 0xFFF4A62A, null, 1f),
        PMark("M121.5 80a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0Z", 0xFFE8742B, null, 1f),
        PMark("M100 64l4-4 4 4-4 4z", 0xFFC0392B, null, 1f),
    )),
    NAVA(listOf(
        PMark("M90 76a14 14 0 1 0 28 0a14 14 0 1 0 -28 0Z", 0xFFFFD36B, 0xFF5A2A0A, 2f),
        PMark("M137.5 76a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0Z", 0xFFF7F5EC, 0xFF5A2A0A, 1.5f),
        PMark("M128.1 96.6a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0Z", 0xFFFF9B73, 0xFF5A2A0A, 1.5f),
        PMark("M104.4 107.5a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0Z", 0xFFA8E6B4, 0xFF5A2A0A, 1.5f),
        PMark("M77.5 103.7a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0Z", 0xFFF7DDB0, 0xFF5A2A0A, 1.5f),
        PMark("M59.9 86.9a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0Z", 0xFFFFF6E2, 0xFF5A2A0A, 1.5f),
        PMark("M59.9 65.1a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0Z", 0xFFC9B98E, 0xFF5A2A0A, 1.5f),
        PMark("M77.5 48.3a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0Z", 0xFF7F8CFF, 0xFF5A2A0A, 1.5f),
        PMark("M111.2 45.9a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0Z", 0xFFB7A3E8, 0xFF5A2A0A, 1.5f),
        PMark("M64 76a40 32 0 1 0 80 0a40 32 0 1 0 -80 0Z", null, 0x66FFFFFF, 1f, dashed = true),
    )),
    LOTA(listOf(
        PMark("M82 74c-8 8-10 18-10 24 0 14 14 18 32 18s32-4 32-18c0-6-2-16-10-24", 0xFFF4C06A, 0xFF5A2A0A, 2f),
        PMark("M86 62h36l-4 12H90z", 0xFFFFF3D6, 0xFF5A2A0A, 2f),
        PMark("M78 96h52", null, 0xFF5A2A0A, 1.2f),
        PMark("M144 48c0 6-4 10-8 10s-8-4-8-10 8-14 8-14 8 8 8 14z", 0xFF8FD6DA, 0xFF5A2A0A, 1.5f),
        PMark("M98 50c0-6 6-10 6-10s6 4 6 10", 0xFF3FA56C, 0xFF5A2A0A, 1.2f),
    )),
    SHANKH(listOf(
        PMark("M70 92c0-22 18-40 44-40 18 0 30 10 30 22 0 10-8 16-16 16 6 8 4 20-8 24-14 5-38 4-50-22z", 0xFFFFF3D6, 0xFF5A2A0A, 2f),
        PMark("M144 74c8 2 14 8 16 16-8 0-14-4-18-10", 0xFFF4C06A, 0xFF5A2A0A, 1.5f),
        PMark("M92 70c10-6 26-6 34 4M88 82c14-6 32-4 40 6M92 96c12-2 24 0 30 6", null, 0xFF5A2A0A, 1.4f),
        PMark("M70 118a34 5 0 1 0 68 0a34 5 0 1 0 -68 0Z", 0xFFF4C06A, 0xFF5A2A0A, 1.5f),
    )),
}

private val DIYA_MARKS = listOf(
    PMark("M-12 0h24c-2 7-7 10-12 10S-10 7-12 0z", 0xFFF4C06A, 0xFF5A2A0A, 1f),
    PMark("M0-14c5 6 5 10 0 14-5-4-5-8 0-14z", 0xFFFFD36B, null, 0f),
    PMark("M0-8c2 3 2 5 0 7-2-2-2-4 0-7z", 0xFFFFF6D8, null, 0f),
)

private fun DrawScope.draw(m: PMark) {
    if (m.fill != null) drawPath(m.path, Color(m.fill))
    if (m.line != null) {
        val dash = if (m.dashed) PathEffect.dashPathEffect(floatArrayOf(3f, 4f)) else null
        drawPath(m.path, Color(m.line), style = Stroke(m.width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
    }
}

/** The arch, the sign and two diyas, on a soft [tint]. Fills the space like a photo (centre crop). */
@Composable
internal fun PujaArt(sign: PujaSign, tint: Color, modifier: Modifier = Modifier, signScale: Float = 1f) {
    val arch = remember {
        listOf(
            PMark("M52 140V74a52 52 0 0 1 104 0V140", 0x8CFFFFFF, 0xFFD9B26A, 1.2f),
            PMark("M59 140V74a45 45 0 0 1 90 0V140", null, 0xCCD9B26A, .8f, dashed = true),
        )
    }
    Canvas(modifier.clipToBounds()) {
        drawRect(Brush.radialGradient(listOf(Color.White, tint), Offset(size.width / 2, size.height * .45f), size.maxDimension * .6f))
        // A wide picture shows the whole shrine; others are filled edge to edge.
        val k = if (size.width > size.height * 1.9f) size.height / 150f else maxOf(size.width / 208f, size.height / 150f)
        translate((size.width - 208 * k) / 2, (size.height - 150 * k) / 2) {
            scale(k, k, Offset.Zero) {
                arch.forEach { draw(it) }
                drawCircle(Color(0xFFD9B26A), 2.4f, Offset(104f, 18f))
                drawLine(Color(0xFFE6D3AC), Offset(20f, 140f), Offset(188f, 140f), 1f)
                scale(signScale, signScale, Offset(104f, 80f)) { sign.marks.forEach { draw(it) } }
                for (x in listOf(36f, 172f)) translate(x, 128f) { DIYA_MARKS.forEach { draw(it) } }
            }
        }
    }
}
