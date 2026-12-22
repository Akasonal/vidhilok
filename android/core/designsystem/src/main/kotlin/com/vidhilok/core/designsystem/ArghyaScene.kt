package com.vidhilok.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * The opening scene: dawn over a Mithila temple, a devotee offering arghya (water) from a lota
 * towards the rising sun, framed by a Madhubani-style border.
 *
 * Drawn entirely in code (no image files), so it costs almost nothing in app size.
 * [progress] runs 0 → 1: the sky brightens, the sun rises and the water stream flows.
 */
@Composable
fun ArghyaScene(progress: Float, modifier: Modifier = Modifier, description: String? = null) {
    val p = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.semantics { if (description != null) contentDescription = description }) {
        val horizon = size.height * 0.64f
        drawSky(p, horizon)
        drawSun(p, horizon)
        drawGround(horizon)
        drawTemple(horizon)
        drawDevotee(p, horizon)
        drawMadhubaniBorder()
    }
}

private val Silhouette = Color(0xFF2A0E0A)
private val Water = Color(0xFFFFE6A3)

private fun DrawScope.drawSky(p: Float, horizon: Float) {
    val top = lerp(Color(0xFF2B1640), Color(0xFF6A2C5A), p)
    val mid = lerp(Color(0xFF8A3B4A), Color(0xFFE8743B), p)
    val low = lerp(Color(0xFFD98A4E), Color(0xFFFFD58A), p)
    drawRect(Brush.verticalGradient(listOf(top, mid, low), startY = 0f, endY = horizon), size = Size(size.width, horizon))
}

private fun DrawScope.drawSun(p: Float, horizon: Float) {
    val r = size.minDimension * 0.13f
    val eased = 1f - (1f - p) * (1f - p)
    val cy = horizon + r * 0.6f - (r * 2.4f) * eased
    val center = Offset(size.width * 0.5f, cy)
    drawCircle(
        Brush.radialGradient(listOf(Color(0x66FFE9A8), Color.Transparent), center = center, radius = r * 3f),
        radius = r * 3f,
        center = center,
    )
    drawCircle(VidhilokColors.Turmeric, radius = r, center = center)
    drawCircle(Color(0xFFFFE08A), radius = r * 0.72f, center = center)
}

private fun DrawScope.drawGround(horizon: Float) {
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF7A2A16), Color(0xFF3B140C)), startY = horizon, endY = size.height),
        topLeft = Offset(0f, horizon),
        size = Size(size.width, size.height - horizon),
    )
    // Gentle river shimmer lines under the sun
    val cx = size.width * 0.5f
    for (i in 0 until 4) {
        val y = horizon + size.height * (0.025f + i * 0.03f)
        val half = size.width * (0.16f - i * 0.03f)
        drawLine(Color(0x55FFD58A), Offset(cx - half, y), Offset(cx + half, y), strokeWidth = 3f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawTemple(horizon: Float) {
    val w = size.width
    val left = w * 0.66f
    val right = w * 0.92f
    val cx = (left + right) / 2f
    val baseTop = horizon - size.height * 0.08f
    val spireTop = horizon - size.height * 0.30f

    // Plinth and sanctum
    drawRect(Silhouette, topLeft = Offset(left, baseTop), size = Size(right - left, horizon - baseTop))
    // Shikhara (curved spire)
    val spire = Path().apply {
        moveTo(left + w * 0.02f, baseTop)
        cubicTo(left + w * 0.02f, baseTop - size.height * 0.10f, cx - w * 0.03f, spireTop + size.height * 0.04f, cx, spireTop)
        cubicTo(cx + w * 0.03f, spireTop + size.height * 0.04f, right - w * 0.02f, baseTop - size.height * 0.10f, right - w * 0.02f, baseTop)
        close()
    }
    drawPath(spire, Silhouette)
    // Kalash and flag
    drawCircle(Silhouette, radius = w * 0.012f, center = Offset(cx, spireTop - w * 0.008f))
    drawLine(Silhouette, Offset(cx, spireTop - w * 0.02f), Offset(cx, spireTop - size.height * 0.07f), strokeWidth = 4f)
    val flag = Path().apply {
        moveTo(cx, spireTop - size.height * 0.07f)
        lineTo(cx + w * 0.06f, spireTop - size.height * 0.055f)
        lineTo(cx, spireTop - size.height * 0.04f)
        close()
    }
    drawPath(flag, VidhilokColors.Sindoor)
    // Door arch with a warm lamp glow
    val doorW = (right - left) * 0.22f
    drawRoundRect(
        Color(0xFFFFB347),
        topLeft = Offset(cx - doorW / 2, horizon - size.height * 0.055f),
        size = Size(doorW, size.height * 0.055f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(doorW / 2, doorW / 2),
    )
}

private fun DrawScope.drawDevotee(p: Float, horizon: Float) {
    val w = size.width
    val h = size.height
    val x = w * 0.30f
    val headR = w * 0.028f
    val headC = Offset(x, horizon - h * 0.205f)
    val shoulderY = headC.y + headR * 1.6f
    val waistY = horizon - h * 0.10f

    // Head
    drawCircle(Silhouette, radius = headR, center = headC)
    // Body (torso + dhoti/saree)
    val body = Path().apply {
        moveTo(x - w * 0.035f, shoulderY)
        lineTo(x + w * 0.035f, shoulderY)
        lineTo(x + w * 0.03f, waistY)
        lineTo(x + w * 0.055f, horizon)
        lineTo(x - w * 0.055f, horizon)
        lineTo(x - w * 0.03f, waistY)
        close()
    }
    drawPath(body, Silhouette)
    // Both arms raised, hands together holding the lota above the head, towards the sun
    val hands = Offset(x + w * 0.055f, headC.y - headR * 2.1f)
    val arm = Stroke(width = w * 0.016f, cap = StrokeCap.Round)
    drawPath(Path().apply { moveTo(x - w * 0.03f, shoulderY + 4f); quadraticTo(x - w * 0.02f, headC.y - headR, hands.x, hands.y) }, Silhouette, style = arm)
    drawPath(Path().apply { moveTo(x + w * 0.03f, shoulderY + 4f); quadraticTo(x + w * 0.05f, headC.y, hands.x, hands.y) }, Silhouette, style = arm)
    // Lota (copper vessel), tilted to pour
    val lotaC = Offset(hands.x + w * 0.018f, hands.y - w * 0.01f)
    drawCircle(Color(0xFFB8572A), radius = w * 0.022f, center = lotaC)
    drawCircle(Color(0xFFD9864F), radius = w * 0.009f, center = Offset(lotaC.x - w * 0.006f, lotaC.y - w * 0.006f))
    val mouth = Offset(lotaC.x + w * 0.022f, lotaC.y - w * 0.004f)

    // The water stream: an arc falling to the river; dashes move to show flow
    if (p > 0.15f) {
        val flow = ((p - 0.15f) / 0.85f).coerceIn(0f, 1f)
        val end = Offset(x + w * 0.16f, horizon + h * 0.015f)
        val stream = Path().apply {
            moveTo(mouth.x, mouth.y)
            quadraticTo(mouth.x + w * 0.09f, mouth.y - h * 0.01f, end.x, end.y)
        }
        drawPath(
            stream,
            Water.copy(alpha = 0.35f + 0.55f * flow),
            style = Stroke(
                width = w * 0.010f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.03f, w * 0.015f), phase = -flow * w * 0.6f),
            ),
        )
        // Ripple where the water meets the river
        drawCircle(Water.copy(alpha = 0.4f * flow), radius = w * 0.02f * (0.5f + flow), center = end, style = Stroke(width = 3f))
    }
}

/** Madhubani-style frame: double lines with a row of small triangles, top and bottom. */
private fun DrawScope.drawMadhubaniBorder() {
    val w = size.width
    val band = w * 0.045f
    for (edgeTop in listOf(true, false)) {
        val y0 = if (edgeTop) 0f else size.height - band
        drawRect(VidhilokColors.Sindoor, topLeft = Offset(0f, y0), size = Size(w, band))
        val lineY1 = if (edgeTop) band * 0.22f else y0 + band * 0.78f
        drawLine(VidhilokColors.Turmeric, Offset(0f, lineY1), Offset(w, lineY1), strokeWidth = 3f)
        val step = band * 0.9f
        var x = step / 2
        while (x < w) {
            val tri = Path().apply {
                if (edgeTop) {
                    moveTo(x - step * 0.3f, band * 0.42f); lineTo(x + step * 0.3f, band * 0.42f); lineTo(x, band * 0.9f)
                } else {
                    moveTo(x - step * 0.3f, y0 + band * 0.58f); lineTo(x + step * 0.3f, y0 + band * 0.58f); lineTo(x, y0 + band * 0.1f)
                }
                close()
            }
            drawPath(tri, VidhilokColors.Cream)
            x += step
        }
    }
}
