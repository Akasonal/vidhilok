package com.vidhilok.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily
import kotlin.math.max

/** A book's cover shape: a narrow bound edge on the left, rounder on the open side. */
val CoverShape = RoundedCornerShape(topStartPercent = 5, bottomStartPercent = 5, topEndPercent = 11, bottomEndPercent = 11)

/**
 * A book cover (design v6): the deity's colours, a mandala, a Mithila border, and an arched frame
 * holding the book's emblem (the deity picture will go there), with a spine, a gloss and a shadow
 * in the deity's deep colour. Drawn on a 120 × 160 grid; other sizes are filled from the centre.
 */
@Composable
fun BookCover(
    id: String,
    modifier: Modifier,
    title: String? = null,
    ribbon: String? = null,
    progress: Float? = null,
    elevation: Dp = 10.dp,
) {
    val look = lookOf(id)
    val d = look.deity
    val emblem = remember(look.emblem) { PathParser().parsePathString(look.emblem.d).toPath() }
    Box(
        modifier
            .shadow(elevation, CoverShape, ambientColor = d.c3, spotColor = d.c3)
            .clip(CoverShape)
            .drawWithCache {
                val k = max(size.width / 120f, size.height / 160f)
                val ox = (size.width - 120f * k) / 2
                val oy = (size.height - 160f * k) / 2
                fun at(x: Float, y: Float) = Offset(ox + x * k, oy + y * k)

                val bg = Brush.radialGradient(0f to d.c1, 0.6f to d.c2, 1f to d.c3, center = at(60f, 61f), radius = 120f * k)
                val glow = Brush.radialGradient(
                    0f to Color.White.copy(alpha = 0.95f), 0.55f to Color(0xFFFFF4DF).copy(alpha = 0.55f), 1f to Color.White.copy(alpha = 0f),
                    center = at(60f, 64f), radius = 44f * k,
                )
                val archRect = Rect(at(30f, 28f), at(90f, 88f))
                val archLine = Path().apply {
                    moveTo(at(30f, 108f).x, at(30f, 108f).y)
                    lineTo(at(30f, 58f).x, at(30f, 58f).y)
                    arcTo(archRect, 180f, 180f, false)
                    lineTo(at(90f, 108f).x, at(90f, 108f).y)
                }
                val arch = Path().apply { addPath(archLine); close() }
                val border = Path().apply {
                    for (i in 0 until 12) {
                        val x = 8f + i * 9f
                        moveTo(at(x, 8f).x, at(x, 8f).y); lineTo(at(x + 4.5f, 13f).x, at(x + 4.5f, 13f).y); lineTo(at(x + 9f, 8f).x, at(x + 9f, 8f).y); close()
                    }
                }
                val fade = Brush.verticalGradient(0.55f to Color.Transparent, 1f to d.c3.copy(alpha = 0.9f))
                val spineW = size.width / 120f * 7f
                val spine = Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 0.28f), 0.55f to Color.White.copy(alpha = 0.18f), 1f to Color.Black.copy(alpha = 0.08f),
                    startX = 0f, endX = spineW,
                )
                val gloss = Brush.linearGradient(0f to Color.White.copy(alpha = 0.22f), 0.35f to Color.Transparent, start = Offset.Zero, end = Offset(size.width * 0.35f, size.height))
                val line = Color.White
                val center = at(60f, 66f)

                onDrawBehind {
                    drawRect(bg)
                    for (i in 0 until 16) {
                        rotate(i * 22.5f, center) {
                            drawOval(line.copy(alpha = 0.16f), at(54f, 12f), Size(12f * k, 36f * k), style = Stroke(k))
                        }
                    }
                    drawCircle(line.copy(alpha = 0.16f), 44f * k, center, style = Stroke(k))
                    drawCircle(line.copy(alpha = 0.16f), 52f * k, center, style = Stroke(k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * k, 4f * k))))
                    drawPath(border, line.copy(alpha = 0.22f))
                    drawRoundRect(line.copy(alpha = 0.38f), at(5f, 5f), Size(110f * k, 150f * k), CornerRadius(6f * k), style = Stroke(k))
                    drawRoundRect(
                        line.copy(alpha = 0.2f), at(8f, 16f), Size(104f * k, 136f * k), CornerRadius(4f * k),
                        style = Stroke(0.8f * k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(k, 3f * k))),
                    )
                    drawPath(arch, glow)
                    drawPath(archLine, line.copy(alpha = 0.85f), style = Stroke(1.4f * k))
                    drawLine(line.copy(alpha = 0.7f), at(26f, 110f), at(94f, 110f), 1.4f * k)
                    drawCircle(line.copy(alpha = 0.9f), 2.2f * k, at(60f, 26f))
                    val e = at(40f, 52f)
                    translate(e.x, e.y) {
                        scale(0.84f * k, 0.84f * k, pivot = Offset.Zero) {
                            drawPath(emblem, d.c3, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                    drawRect(fade)
                    drawRect(spine, size = Size(spineW, size.height))
                    drawRect(gloss)
                }
            },
    ) {
        if (ribbon != null) {
            Text(
                ribbon,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = d.c2,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(topStart = 9.dp, bottomStart = 9.dp))
                    .background(Color.White)
                    .padding(start = 8.dp, end = 7.dp, top = 1.dp, bottom = 1.dp),
            )
        }
        if (title != null) {
            Text(
                title,
                style = TextStyle(
                    fontFamily = TiroFamily, fontSize = 13.sp, lineHeight = 16.sp, color = Color.White,
                    shadow = Shadow(Color.Black.copy(alpha = 0.45f), blurRadius = 8f),
                ),
                maxLines = 2,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, end = 8.dp, bottom = 10.dp),
            )
        }
        if (progress != null) {
            Box(
                Modifier.align(Alignment.BottomCenter).padding(start = 10.dp, end = 10.dp, bottom = 4.dp)
                    .fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)),
            ) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(3.dp).clip(CircleShape).background(Color.White))
            }
        }
    }
}
