package com.vidhilok.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.Vidhilok
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

// ───────────────────────── पाठ-माला: a ring of beads ─────────────────────────

/** One bead: [big] beads are the main stops (adhyay, doha); [done] are filled. */
data class Bead(val color: Color, val big: Boolean = false, val done: Boolean = false, val faded: Boolean = false, val label: String? = null)

/**
 * A mala of beads around a circle, starting at the top and going clockwise.
 * Tap a bead, or drag a finger around the ring, to select; [center] shows what is selected.
 */
@Composable
fun MalaRing(
    beads: List<Bead>,
    selected: Int,
    onSelect: (Int) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
    current: Int? = null,
    center: @Composable () -> Unit,
) {
    val p = Vidhilok.palette
    var size by remember { mutableStateOf(IntSize.Zero) }
    // Bead positions follow their weights: big beads take more room.
    val weights = beads.map { if (it.big) 2.4f else 1f }
    val total = weights.sum()
    val angles = remember(beads) {
        var acc = 0f
        weights.map { w -> val mid = acc + w / 2; acc += w; (mid / total) * 2 * PI.toFloat() - PI.toFloat() / 2 }
    }
    fun pick(pos: Offset): Int {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val a = atan2(pos.y - cy, pos.x - cx)
        return angles.indices.minBy { i ->
            val d = abs(((angles[i] - a + 3 * PI.toFloat()) % (2 * PI.toFloat())) - PI.toFloat())
            d
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .onSizeChanged { size = it }
            .pointerInput(beads) {
                detectTapGestures { pos ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    // Taps in the centre belong to the centre's own buttons.
                    if (hypot(pos.x - cx, pos.y - cy) > size.width * 0.30f) onSelect(pick(pos))
                }
            }
            .pointerInput(beads) {
                detectDragGestures { change, _ -> change.consume(); onSelect(pick(change.position)) }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = this.size.width / 2
            val cy = this.size.height / 2
            val r = this.size.minDimension * 0.41f
            drawCircle(Color(0xFFE9DCC8), r, Offset(cx, cy), style = Stroke(2.dp.toPx()))
            beads.forEachIndexed { i, b ->
                val a = angles[i]
                val pos = Offset(cx + r * cos(a), cy + r * sin(a))
                val base = if (b.big) 10.dp.toPx() else 4.5.dp.toPx()
                val rad = if (i == selected) base * 1.45f else base
                val alpha = if (b.faded) 0.28f else 1f
                if (b.done || i == selected) {
                    drawCircle(b.color.copy(alpha = alpha), rad, pos)
                } else {
                    drawCircle(p.paper, rad, pos)
                    drawCircle(b.color.copy(alpha = alpha), rad, pos, style = Stroke(if (b.big) 2.5.dp.toPx() else 1.8.dp.toPx()))
                }
                if (i == selected) drawCircle(accent, rad + 4.dp.toPx(), pos, style = Stroke(2.dp.toPx()))
                if (current == i) drawCircle(p.ink, 2.5.dp.toPx(), Offset(cx + (r - rad - 8.dp.toPx()) * cos(a), cy + (r - rad - 8.dp.toPx()) * sin(a)))
            }
        }
        Box(Modifier.fillMaxWidth(0.56f), contentAlignment = Alignment.Center) { center() }
        // Numbers on the big beads.
        beads.forEachIndexed { i, b ->
            if (b.big && b.label != null && size.width > 0) {
                val r = size.width * 0.41f
                val a = angles[i]
                val x = size.width / 2f + r * cos(a)
                val y = size.height / 2f + r * sin(a)
                Text(
                    b.label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (b.done || i == selected) Color.White else b.color,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset { IntOffset((x - 6.dp.toPx()).roundToInt(), (y - 7.dp.toPx()).roundToInt()) },
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}
