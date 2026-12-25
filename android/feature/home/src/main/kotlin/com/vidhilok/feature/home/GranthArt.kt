package com.vidhilok.feature.home

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.os.Build
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ───────────────────────── pictures ─────────────────────────

/** Painted pictures, decoded once, off the main thread, and no larger than they are shown. */
internal object GranthArt {
    const val COVER = 480
    const val GOD = 380
    const val WIDE = 1080

    /** Screenshot tests stop the clock, so there the picture must be ready at once. */
    private val atOnce = Build.FINGERPRINT == "robolectric"

    private val cache = object : LruCache<Long, ImageBitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: Long, value: ImageBitmap) = value.width * value.height * 4
    }
    private fun key(res: Int, sample: Int) = res.toLong() * 16 + sample

    /** The largest halving that still fills [px] of a picture [source] wide. */
    fun sampleFor(source: Int, px: Int): Int {
        var s = 1
        while (s < 8 && source / (s * 2) >= px * .85f) s *= 2
        return s
    }

    fun ready(r: Resources, res: Int, sample: Int): ImageBitmap? = cache.get(key(res, sample)) ?: if (atOnce) load(r, res, sample) else null

    fun load(r: Resources, res: Int, sample: Int): ImageBitmap? = cache.get(key(res, sample)) ?: runCatching {
        BitmapFactory.decodeResource(r, res, BitmapFactory.Options().apply { inSampleSize = sample; inScaled = false })?.asImageBitmap()
    }.getOrNull()?.also { cache.put(key(res, sample), it) }
}

/** The picture [res], [source] pixels wide in the app, shown [width] wide; null until it is ready. */
@Composable
internal fun rememberArt(@DrawableRes res: Int, source: Int, width: Dp): ImageBitmap? {
    if (res == 0) return null
    val r = LocalContext.current.resources
    val sample = GranthArt.sampleFor(source, with(LocalDensity.current) { width.roundToPx() })
    var img by remember(res, sample) { mutableStateOf(GranthArt.ready(r, res, sample)) }
    LaunchedEffect(res, sample) { if (img == null) img = withContext(Dispatchers.IO) { GranthArt.load(r, res, sample) } }
    return img
}

internal val GranthCoverShape = RoundedCornerShape(topStartPercent = 2, bottomStartPercent = 2, topEndPercent = 4, bottomEndPercent = 4)

/** A book's painted cover, bound edge and all; the drawn cover for a book without a picture. */
@Composable
internal fun GranthCover(id: String, width: Dp, modifier: Modifier = Modifier) {
    val b = granthOf(id)
    if (b.cover == 0) { DrawnCover(id, modifier); return }
    val img = rememberArt(b.cover, GranthArt.COVER, width)
    Box(
        modifier.clip(GranthCoverShape).background(Brush.verticalGradient(listOf(b.color, lerp(b.color, Color.Black, .35f)))).drawWithContent {
            drawContent()
            // The groove by the spine, and its light.
            val s = size.width * .05f
            drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = .42f), Color.Transparent), 0f, s), size = Size(s, size.height))
            drawRect(Color.White.copy(alpha = .22f), Offset(s, 0f), Size(size.width * .008f, size.height))
        },
    ) { if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
}

// ───────────────────────── the deity in the arch ─────────────────────────

private const val ARCH_D = "M110 556V270C110 206 160 186 212 160C252 140 282 124 300 92C318 124 348 140 388 160C440 186 490 206 490 270V556Z"
private val archPath by lazy { PathParser().parsePathString(ARCH_D).toPath() }

/** The deity of [bookId] in a gold arch, [width] wide (its height follows). */
@Composable
internal fun DeityArch(bookId: String, width: Dp, modifier: Modifier = Modifier) {
    val b = granthOf(bookId)
    val img = rememberArt(b.god, GranthArt.GOD, width)
    val emblem = remember(bookId) { PathParser().parsePathString(lookOf(bookId).emblem.d).toPath() }
    Canvas(modifier.aspectRatio(432f / 514f)) {
        val k = size.width / 432f
        scale(k, k, Offset.Zero) {
            translate(-84f, -58f) {
                fun line(color: Color, w: Float) = drawPath(archPath, color, style = Stroke(w, join = StrokeJoin.Round))
                line(Color(0xFFFFF3CF), 42f); line(Color(0xFFC48A2C), 34f); line(Color(0xFFF3CF7A), 24f)
                drawPath(archPath, b.color)
                clipPath(archPath) {
                    if (img != null) drawImage(img, dstOffset = IntOffset(110, 92), dstSize = IntSize(380, 464))
                    else if (b.god == 0) {
                        translate(300f - 24 * 4.6f, 330f - 24 * 4.6f) { scale(4.6f, 4.6f, Offset.Zero) { drawPath(emblem, Color(0xFFFFF3CF), style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
                    }
                }
                drawPath(archPath, Color(0xFF8A5A14), style = Stroke(3f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 11f))))
            }
        }
    }
}

private val petal by lazy { PathParser().parsePathString("M0 0C-24 -14 -22 -48 0 -70C22 -48 24 -14 0 0Z").toPath() }
private val PETALS = floatArrayOf(-78f, 78f, -58f, 58f, -38f, 38f, -19f, 19f, 0f)

/** The lotus a deity stands on; drawn 230 × 70 and scaled to the width. */
@Composable
internal fun LotusBase(modifier: Modifier) = Canvas(modifier.aspectRatio(230f / 74f)) {
    val k = size.width / 230f
    val fill = Brush.verticalGradient(listOf(Color(0xFFFBD3DB), Color(0xFFD84C77)), -70f, 0f)
    scale(k, k, Offset.Zero) {
        PETALS.forEach { a ->
            translate(115f + a * 1.05f, 72f) { rotate(a * .62f, Offset.Zero) { drawPath(petal, fill); drawPath(petal, Color(0xFFA92F58), style = Stroke(1.4f)) } }
        }
    }
}

/** Slow rays of light behind a deity. */
@Composable
internal fun LightRays(color: Color, still: Boolean, modifier: Modifier) {
    val turn = if (still) null else rememberInfiniteTransition(label = "rays").animateFloat(0f, 360f, infiniteRepeatable(tween(90_000, easing = LinearEasing)), label = "turn")
    Canvas(modifier.aspectRatio(1f).graphicsLayer { rotationZ = turn?.value ?: 0f }) {
        val r = size.width / 2
        val brush = Brush.radialGradient(0f to Color.Transparent, .1f to color, .62f to color.copy(alpha = 0f), 1f to color.copy(alpha = 0f), center = center, radius = r)
        for (i in 0 until 24) drawArc(brush, i * 15f, 5f, useCenter = true)
    }
}

// ───────────────────────── marigolds ─────────────────────────

/** A marigold; [open] below 1: a bud still opening. */
internal fun DrawScope.marigold(c: Offset, r: Float, open: Float = 1f, second: Boolean = false) {
    if (open <= 0f) return
    val k = r * open
    val outer = if (second) Color(0xFFEDAA2B) else Color(0xFFE07A1F)
    val inner = if (second) Color(0xFFE07A1F) else Color(0xFFF6C24C)
    for (i in 0 until 8) {
        val a = i * Math.PI.toFloat() / 4
        drawCircle(outer, k * .46f, Offset(c.x + cos(a) * k * .58f, c.y + sin(a) * k * .58f))
    }
    drawCircle(inner, k * .46f, c)
    drawCircle(Color(0xFF9A4A10).copy(alpha = .35f), k * .16f, c)
}

/** [n] places along a hanging thread from [a] to [b] that sags by [sag]. */
internal fun threadPoints(n: Int, a: Offset, b: Offset, sag: Float): List<Offset> = List(n) { i ->
    val t = if (n == 1) .5f else i / (n - 1f); val u = 1 - t
    val m = Offset((a.x + b.x) / 2, (a.y + b.y) / 2 + sag * 2)
    Offset(u * u * a.x + 2 * u * t * m.x + t * t * b.x, u * u * a.y + 2 * u * t * m.y + t * t * b.y)
}

internal fun threadPath(a: Offset, b: Offset, sag: Float) = Path().apply { moveTo(a.x, a.y); quadraticTo((a.x + b.x) / 2, (a.y + b.y) / 2 + sag * 2, b.x, b.y) }

// ───────────────────────── tapping a book ─────────────────────────

/** Where on the screen the book was that is being opened, so that it can fly from there. */
internal object OpenFrom { var rect: Rect? = null }

/** A book that opens when tapped: [label] is read out, and its place is remembered for the opening. */
@Composable
internal fun Modifier.bookTap(label: String, onClick: () -> Unit): Modifier {
    val at = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return this
        .onGloballyPositioned { at[0] = it }
        .clickable(role = Role.Button) { OpenFrom.rect = at[0]?.takeIf { it.isAttached }?.boundsInRoot(); onClick() }
        .semantics { contentDescription = label }
}

/** The shortest way round a ring of [n] from [pos] to [i]: -n/2 … n/2. */
internal fun ringGap(i: Int, pos: Float, n: Int): Float {
    var d = (i - pos) % n
    if (d > n / 2f) d -= n
    if (d < -n / 2f) d += n
    return if (abs(d) < .0005f) 0f else d
}

internal fun ringIndex(pos: Float, n: Int): Int = Math.floorMod(pos.roundToInt(), n)
