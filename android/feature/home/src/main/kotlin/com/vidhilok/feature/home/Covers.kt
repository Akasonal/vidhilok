package com.vidhilok.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.delay
import kotlin.math.max

/** A book's cover shape: a narrow bound edge on the left, rounder on the open side. */
val CoverShape = RoundedCornerShape(topStartPercent = 5, bottomStartPercent = 5, topEndPercent = 11, bottomEndPercent = 11)

/**
 * A book's cover (design v7): the deity's colours, a ring of petals, a frame, an arch holding the
 * book's emblem (the deity picture will go there), a band at the foot, a spine and a gloss.
 * Drawn on a 120 × 160 grid; other sizes are filled from the centre.
 */
@Composable
fun BookCover(id: String, modifier: Modifier) {
    val look = lookOf(id)
    val d = look.deity
    val emblem = remember(look.emblem) { PathParser().parsePathString(look.emblem.d).toPath() }
    Box(
        modifier
            .clip(CoverShape)
            .drawWithCache {
                val k = max(size.width / 120f, size.height / 160f)
                val ox = (size.width - 120f * k) / 2
                val oy = (size.height - 160f * k) / 2
                fun at(x: Float, y: Float) = Offset(ox + x * k, oy + y * k)
                val bg = Brush.radialGradient(0f to d.c1, 0.6f to d.c2, 1f to d.c3, center = at(60f, 64f), radius = 120f * k)
                val glow = Brush.radialGradient(0f to Color.White.copy(alpha = 0.9f), 1f to Color.White.copy(alpha = 0f), center = at(60f, 72f), radius = 46f * k)
                val archLine = Path().apply {
                    at(28f, 112f).let { moveTo(it.x, it.y) }
                    at(28f, 62f).let { lineTo(it.x, it.y) }
                    arcTo(Rect(at(28f, 30f), at(92f, 94f)), 180f, 180f, false)
                    at(92f, 112f).let { lineTo(it.x, it.y) }
                }
                val arch = Path().apply { addPath(archLine); close() }
                val spineW = size.width * 0.045f
                val gloss = Brush.linearGradient(0f to Color.White.copy(alpha = 0.25f), 0.4f to Color.Transparent, start = Offset.Zero, end = Offset(size.width * 0.45f, size.height))
                val dash = PathEffect.dashPathEffect(floatArrayOf(3f * k, 3f * k))
                onDrawBehind {
                    drawRect(bg)
                    for (i in 0 until 12) {
                        rotate(i * 30f, at(60f, 70f)) { drawOval(Color.White.copy(alpha = 0.18f), at(53f, 16f), Size(14f * k, 40f * k), style = Stroke(1.4f * k)) }
                    }
                    drawRoundRect(Color.White.copy(alpha = 0.5f), at(7f, 7f), Size(106f * k, 146f * k), CornerRadius(5f * k), style = Stroke(2f * k))
                    drawPath(arch, glow)
                    drawPath(archLine, Color.White, style = Stroke(2.4f * k))
                    val e = at(33f, 46f)
                    translate(e.x, e.y) {
                        scale(1.12f * k, 1.12f * k, pivot = Offset.Zero) {
                            drawPath(emblem, d.c3, style = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                    drawRect(d.c3.copy(alpha = 0.55f), at(0f, 124f), Size(size.width, size.height))
                    drawLine(Color.White.copy(alpha = 0.5f), at(14f, 132f), at(106f, 132f), 1.2f * k, pathEffect = dash)
                    drawLine(Color.White.copy(alpha = 0.5f), at(14f, 152f), at(106f, 152f), 1.2f * k, pathEffect = dash)
                    drawRect(Color.Black.copy(alpha = 0.22f), size = Size(spineW, size.height))
                    drawRect(Color.White.copy(alpha = 0.18f), Offset(spineW, 0f), Size(size.width * 0.015f, size.height))
                    drawRect(gloss)
                }
            },
    )
}

private val PageCream = Color(0xFFFFFDF6)
private val PageLine = Color(0xFFE9DFC9)
private val Ribbon = Color(0xFFC8322A)

/**
 * A book as an object: the cover, cream page edges on the open side, a shadow, and a red ribbon
 * bookmark when the book has been started. [onShelf] adds the soft shadow it casts on a plank.
 * The page edge and ribbon reach a few dp outside [w] × [h].
 */
@Composable
fun BookObject(id: String, w: Dp, h: Dp, modifier: Modifier = Modifier, ribbon: Boolean = false, onShelf: Boolean = false, elevation: Dp = 5.dp) {
    val d = lookOf(id).deity
    Box(
        modifier
            .size(w, h)
            .drawBehind {
                if (onShelf) {
                    drawOval(
                        Brush.radialGradient(listOf(Color(0xFF3C1E08).copy(alpha = 0.45f), Color.Transparent), center = Offset(size.width * 0.55f, size.height), radius = size.width * 0.6f),
                        topLeft = Offset(size.width * 0.05f, size.height - 3.dp.toPx()), size = Size(size.width * 1.05f, 6.dp.toPx()),
                    )
                }
                // Page edges: cream with fine lines, peeking out on the right.
                val top = size.height * 0.03f
                val pw = 6.dp.toPx()
                val left = size.width - 2.dp.toPx()
                drawRoundRect(PageCream, Offset(left, top), Size(pw, size.height * 0.95f), CornerRadius(3.dp.toPx()))
                var x = left + 1.dp.toPx()
                while (x < left + pw - 1f) {
                    drawLine(PageLine, Offset(x, top + 1f), Offset(x, top + size.height * 0.95f - 1f), 1f)
                    x += 2.dp.toPx()
                }
            },
    ) {
        BookCover(id, Modifier.fillMaxSize().shadow(elevation, CoverShape, ambientColor = d.c3, spotColor = d.c3))
        if (ribbon) {
            Canvas(Modifier.align(Alignment.BottomEnd).padding(end = (w * 0.14f)).size(5.dp, 12.dp).graphicsLayer { translationY = 7.dp.toPx() }) {
                drawPath(
                    Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height); lineTo(size.width / 2, size.height * 0.75f); lineTo(0f, size.height); close() },
                    Ribbon,
                )
            }
        }
    }
}

private val bookIcon = Triple(
    PathParser().parsePathString("M17 6C12 3 7 3 3 5v18c4-2 9-2 14 1").toPath(),
    PathParser().parsePathString("M17 6c5-3 10-3 14-1v18c-4-2-9-2-14 1z").toPath(),
    PathParser().parsePathString("M17 6c4-2.5 8-3 11-2v17c-3-1-7-.5-11 2z").toPath(),
)

/** "Read": a small open book whose page keeps turning. Used in place of a ▶ button. */
@Composable
fun PageTurnIcon(color: Color, modifier: Modifier = Modifier) {
    val t by rememberInfiniteTransition(label = "page").animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "turn")
    // Rest, turn over, rest.
    val s = when {
        t < 0.25f -> 1f
        t < 0.6f -> 1f - 2f * FastOutSlowInEasing.transform((t - 0.25f) / 0.35f)
        else -> -1f
    }
    Canvas(modifier.size(34.dp, 28.dp)) {
        val k = size.width / 34f
        val (left, right, page) = bookIcon
        scale(k, k, pivot = Offset.Zero) {
            val st = Stroke(1.8f, join = StrokeJoin.Round)
            drawPath(left, color.copy(alpha = 0.13f)); drawPath(left, color, style = st)
            drawPath(right, color.copy(alpha = 0.13f)); drawPath(right, color, style = st)
            scale(s, 1f, pivot = Offset(17f, 0f)) {
                drawPath(page, color); drawPath(page, color, style = st)
            }
        }
    }
}

/**
 * Wraps a screen that opens books: [content] gets `open(id)`. Opening lifts the book to the middle
 * and swings its cover open on the first page (title and ॐ), then calls [onOpenBook]. Coming back
 * to this screen plays it in reverse: the book closes and sinks away.
 */
@Composable
fun BookOpenerHost(titleOf: (String) -> String, onOpenBook: (String) -> Unit, content: @Composable BoxScope.(open: (String) -> Unit) -> Unit) {
    var opening by remember { mutableStateOf<String?>(null) }
    var closing by rememberSaveable { mutableStateOf<String?>(null) }
    val start = if (closing != null) 1f else 0f
    val lid = remember { Animatable(start) }
    val lift = remember { Animatable(start) }

    Box(Modifier.fillMaxSize()) {
        content { id -> if (opening == null && closing == null) opening = id }
        (opening ?: closing)?.let { id -> OpeningBook(id, titleOf(id), lid.value, lift.value) }
    }
    LaunchedEffect(Unit) {
        if (closing != null) {
            delay(120)
            lid.animateTo(0f, tween(480, easing = FastOutSlowInEasing))
            lift.animateTo(0f, tween(240))
            closing = null
        }
    }
    LaunchedEffect(opening) {
        val id = opening ?: return@LaunchedEffect
        lid.snapTo(0f)
        lift.animateTo(1f, tween(240))
        lid.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
        delay(80)
        closing = id // saved: when we come back to this screen, the book closes
        onOpenBook(id)
        // If nothing navigated away (a preview), close it here.
        delay(700)
        lid.animateTo(0f, tween(400)); lift.animateTo(0f, tween(200))
        closing = null
        opening = null
    }
}

@Composable
private fun OpeningBook(id: String, title: String, lid: Float, lift: Float) {
    val shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 8.dp, bottomEnd = 8.dp)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0A1028).copy(alpha = 0.55f * lift))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(150.dp, 200.dp)
                .graphicsLayer {
                    val s = 0.7f + 0.3f * lift
                    scaleX = s; scaleY = s; alpha = lift
                    translationX = lid * 40.dp.toPx() // keep the open spread centred
                },
        ) {
            // The first page.
            Column(
                Modifier
                    .fillMaxSize()
                    .shadow(20.dp, shape)
                    .clip(shape)
                    .background(Brush.horizontalGradient(0f to Color(0xFFEFE4CC), 0.12f to Color(0xFFFFFCF4)))
                    .drawBehind { drawRoundRect(Color(0xFFE2CFA6), Offset(8.dp.toPx(), 8.dp.toPx()), Size(size.width - 16.dp.toPx(), size.height - 16.dp.toPx()), CornerRadius(4.dp.toPx()), style = Stroke(1.dp.toPx())) }
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("ॐ", fontFamily = TiroFamily, fontSize = 28.sp, color = Color(0xFFC8322A))
                Text(title, fontFamily = TiroFamily, fontSize = 18.sp, lineHeight = 24.sp, color = Color(0xFF6B3A12), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
            }
            // The cover, swinging open on its left edge; past halfway we see its inside.
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        rotationY = -165f * lid
                        cameraDistance = 14f * density
                    },
            ) {
                if (lid < 0.55f) {
                    BookCover(id, Modifier.fillMaxSize())
                } else {
                    Box(Modifier.fillMaxSize().clip(shape).background(Brush.horizontalGradient(listOf(Color(0xFFEADFC6), Color(0xFFFFFCF4)))))
                }
            }
        }
    }
}
