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

// ───────────────────────── वार-चक्र: weekday dial ─────────────────────────

/**
 * Seven days on an arc; the selected day sits on top, large. Swipe sideways to turn it, or tap a day.
 * [selected] is Monday = 0 … Sunday = 6.
 */
@Composable
fun WeekdayDial(selected: Int, today: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val lang = appLanguage()
    val p = Vidhilok.palette
    val scope = rememberCoroutineScope()
    val f = remember { Animatable(selected.toFloat()) }
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth().height(150.dp)) {
        val w = with(density) { maxWidth.toPx() }
        val r = w * 0.56f
        val cx = w / 2
        val cy = r + with(density) { 34.dp.toPx() }
        val step = (24 * PI / 180).toFloat()
        fun nearest(v: Float) = ((v.roundToInt() % 7) + 7) % 7
        Canvas(Modifier.fillMaxSize()) {
            val arcR = r
            drawArc(
                Color(0xFFE8DCCB), startAngle = -90f - 83f, sweepAngle = 166f, useCenter = false,
                topLeft = Offset(cx - arcR, cy - arcR), size = androidx.compose.ui.geometry.Size(2 * arcR, 2 * arcR),
                style = Stroke(2.dp.toPx()),
            )
            val r2 = arcR - 14.dp.toPx()
            drawArc(
                Color(0xFFD9C7AE), startAngle = -90f - 75f, sweepAngle = 150f, useCenter = false,
                topLeft = Offset(cx - r2, cy - r2), size = androidx.compose.ui.geometry.Size(2 * r2, 2 * r2),
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0f, 9.dp.toPx()))),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = { scope.launch { val t = f.value.roundToInt().toFloat(); f.animateTo(t, spring()); onSelect(nearest(t)) } },
                        onHorizontalDrag = { change, dx ->
                            change.consume()
                            scope.launch { f.snapTo(f.value - dx / 58.dp.toPx()) }
                        },
                    )
                },
        ) {
            for (j in 0 until 7) {
                var d = ((j - f.value) % 7 + 7) % 7
                if (d > 3.5f) d -= 7
                val a = d * step
                val ad = abs(d)
                val x = cx + r * sin(a)
                val y = cy - r * cos(a)
                val on = ad < 0.5f
                val col = DAY_COLORS[j]
                Box(
                    Modifier
                        .offset { IntOffset((x - 34.dp.toPx()).roundToInt(), (y - 22.dp.toPx()).roundToInt()) }
                        .scale(max(0.7f, 1.22f - ad * 0.18f))
                        .alpha(max(0f, 1f - ad * 0.28f))
                        .clip(CircleShape)
                        .background(if (on) col else p.paper)
                        .pointerInput(j) {
                            detectTapGestures {
                                var dd = ((j - f.value) % 7 + 7) % 7
                                if (dd > 3.5f) dd -= 7
                                scope.launch { f.animateTo(f.value + dd, spring()); onSelect(j) }
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            Tx.daysShort[j].pick(lang),
                            fontSize = if (lang == "mai" && j == 3) 11.sp else 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (on) Color.White else col,
                            maxLines = 1,
                        )
                        if (j == today) {
                            Text(Tx.today.pick(lang), fontSize = 9.sp, color = if (on) Color.White.copy(alpha = 0.85f) else p.muted)
                        }
                    }
                }
            }
        }
    }
}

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
