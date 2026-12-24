package com.vidhilok.feature.home

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The "mandir" placard at the top of the Panchang (design v13): behind today's deity a lotus ring
 * turns slowly one way (70 s) and a ring of tinted petals the other (45 s), rays turn, a halo
 * breathes, an aarti diya circles the deity (7 s) and marigold petals fall. With animations
 * switched off on the phone it is a still picture, the diya parked at the lower right.
 */

/** True when the person has switched animations off (Settings › Accessibility › Remove animations). */
@Composable
internal fun reducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember { runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false) }
}

private fun svg(d: String): Path = PathParser().parsePathString(d).toPath()

private val BOWL by lazy { svg("M-11 0h22c-2 6-6 8-11 8S-9 6-11 0z") }
private val FLAME by lazy { svg("M0-13c4.6 5.6 4.6 8.6 0 12-4.6-3.4-4.6-6.4 0-12z") }
private val FLAME_IN by lazy { svg("M0-8c2 2.6 2 4.4 0 6-2-1.6-2-3.4 0-6z") }
private val PETAL_COLORS = listOf(0xFFF29A2E, 0xFFF7C548, 0xFFE8742B, 0xFFF29A2E, 0xFFF7C548, 0xFFC0392B, 0xFFF29A2E).map { Color(it) }

/** A petal between radii [r1] and [r2] of the centre (160, 104), [w] wide, pointing up. */
private fun petal(r1: Float, r2: Float, w: Float) = Path().apply {
    val m = 104 - (r1 + r2) / 2
    moveTo(160f, 104 - r1)
    quadraticTo(160 + w, m, 160f, 104 - r2)
    quadraticTo(160 - w, m, 160f, 104 - r1)
    close()
}

private val OUTER by lazy { petal(64f, 88f, 12f) }
private val INNER by lazy { petal(38f, 58f, 11f) }

private class Motion(
    val outer: State<Float>, val inner: State<Float>, val rays: State<Float>, val breathe: State<Float>,
    val orbit: State<Float>, val flame: State<Float>, val fall: State<Float>, val still: Boolean,
)

@Composable
private fun rememberMotion(still: Boolean): Motion {
    if (still) {
        val z = remember { mutableFloatStateOf(0f) }
        return remember { Motion(z, z, z, z, z, z, z, true) }
    }
    val t = rememberInfiniteTransition(label = "mandir")
    fun lin(ms: Int) = infiniteRepeatable<Float>(tween(ms, easing = LinearEasing))
    return Motion(
        outer = t.animateFloat(0f, 360f, lin(70_000), label = "outer"),
        inner = t.animateFloat(0f, -360f, lin(45_000), label = "inner"),
        rays = t.animateFloat(0f, 360f, lin(110_000), label = "rays"),
        breathe = t.animateFloat(0f, 1f, infiniteRepeatable(tween(2_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "halo"),
        orbit = t.animateFloat(0f, 1f, lin(7_000), label = "orbit"),
        flame = t.animateFloat(0f, 1f, infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "flame"),
        fall = t.animateFloat(0f, 6f, lin(6_000), label = "fall"),
        still = false,
    )
}

/** The art: 320 × 200 units, drawn to the width it is given. The moving values are read only while drawing. */
@Composable
private fun MandirArt(d: Devta, still: Boolean, modifier: Modifier = Modifier) {
    val mo = rememberMotion(still)
    Canvas(modifier.fillMaxWidth().aspectRatio(320f / 200f)) {
        val k = size.width / 320f
        scale(k, Offset.Zero) { drawMandir(d, mo) }
        if (!mo.still) drawPetals(mo.fall.value)
    }
}

private fun DrawScope.drawMandir(d: Devta, mo: Motion) {
    val c = Offset(160f, 104f)
    drawCircle(
        Brush.radialGradient(0f to Color(0xFFFFF4D6), .5f to d.tint.copy(alpha = .9f), 1f to d.tint.copy(alpha = 0f), center = Offset(160f, 113.6f), radius = 132f),
        120f, c,
    )
    rotate(mo.rays.value, c) {
        for (i in 0 until 24) {
            val a = i * PI / 12
            drawLine(
                Color(0xFFE8C27A).copy(alpha = if (i % 2 == 1) .35f else .55f), c,
                Offset(160f + cos(a).toFloat() * 150f, 104f + sin(a).toFloat() * 150f), if (i % 2 == 1) .6f else 1.4f,
            )
        }
    }
    rotate(mo.outer.value, c) {
        for (i in 0 until 16) rotate(i * 22.5f, c) { drawPath(OUTER, Color(0xFFD9B26A), style = Stroke(1f)) }
    }
    drawCircle(Color(0xFFD9B26A), 62f, c, style = Stroke(.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 4f))))
    rotate(mo.inner.value, c) {
        for (i in 0 until 12) rotate(i * 30f, c) {
            drawPath(INNER, d.c.copy(alpha = .16f))
            drawPath(INNER, d.c.copy(alpha = .7f), style = Stroke(.8f))
        }
    }
    val b = mo.breathe.value
    scale(1f + .08f * b, c) {
        drawCircle(Brush.radialGradient(listOf(Color(0xF2FFE29A), Color(0x00FFE29A)), c, 48f), 48f, c, alpha = 1f - .45f * b)
    }
    drawCircle(Color.White, 32f, c)
    drawCircle(Color(0xFFE2C78E), 32f, c, style = Stroke(1.2f))
    drawCircle(d.c, 27f, c, style = Stroke(.7f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5f, 2.5f))))
    translate(141f, 85f) { scale(1.6f, Offset.Zero) { drawGlyph(d.glyph, d.c) } }
    // the aarti diya on its ellipse around the deity, or parked when still
    val pos = if (mo.still) Offset(214f, 128f) else {
        val th = -PI / 2 + 2 * PI * mo.orbit.value
        Offset(160f + 62f * cos(th).toFloat(), 104f + 46f * sin(th).toFloat())
    }
    translate(pos.x, pos.y) {
        drawCircle(Color(0xFFFFD36B).copy(alpha = .35f), 14f, Offset.Zero)
        drawPath(BOWL, Color(0xFFD9A441))
        drawPath(BOWL, Color(0xFF9A6B1F), style = Stroke(.8f))
        val f = mo.flame.value
        scale(1f - .14f * f, 1f + .12f * f, Offset(0f, -1f)) {
            drawPath(FLAME, Color(0xFFFFC94D))
            drawPath(FLAME_IN, Color(0xFFFFF6D8))
        }
    }
}

/** Seven marigold petals falling over the art, one every 0.9 s, each for 6 s. */
private fun DrawScope.drawPetals(clock: Float) {
    val u = size.width / 332f
    val w = 8f * u; val h = 11f * u
    for (i in 0 until 7) {
        val q = (((clock - i * .9f) % 6f) + 6f) % 6f / 6f
        val a = if (q < .12f) q / .12f * .95f else .95f * (1f - (q - .12f) / .88f)
        val x = (30 + i * 44) * u + (if (i % 2 == 1) -26f else 26f) * u * q
        val y = (-10 + 210 * q) * u
        rotate(300f * q, Offset(x + w / 2, y + h / 2)) {
            drawPath(
                Path().apply { addRoundRect(RoundRect(x, y, x + w, y + h, CornerRadius(w * .6f, h * .6f), CornerRadius.Zero, CornerRadius(w * .6f, h * .6f), CornerRadius.Zero)) },
                PETAL_COLORS[i].copy(alpha = a.coerceIn(0f, 1f)),
            )
        }
    }
}

/** The whole placard: the art, today's deity and tithi, and the "About today" card. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MandirCard(
    x: PDay, about: About, kh: ClosedRange<LocalDate>?, lang: String, still: Boolean, isToday: Boolean, modifier: Modifier = Modifier,
) {
    val d = DEVTA[x.date.sundayIndex()]
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .padding(horizontal = 14.dp)
            .fillMaxWidth()
            .shadow(14.dp, shape, spotColor = Color(0x667A4A1A))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF6E6), Color(0xFFF8E9CF))))
            .border(1.dp, Color(0xFFEFDDBE), shape),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MandirArt(d, still)
        Text(
            "${P13.devta.pick(lang)} · ${x.weekday.pick(lang)}".let { if (lang == "en") it.uppercase() else it },
            fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.3.sp, color = Color(0xFFA0522D),
        )
        Text(d.name.pick(lang), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = H.ink, modifier = Modifier.padding(top = 2.dp))
        Text(
            x.title(lang), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF7A3B12),
            modifier = Modifier.padding(top = 7.dp).clip(CircleShape).background(Color.White)
                .border(1.dp, Color(0xFFEBD3AE), CircleShape).padding(horizontal = 14.dp, vertical = 5.dp),
        )
        Text(
            "${P13.offer.pick(lang)}: ${d.offer.pick(lang)}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7A6545),
            textAlign = TextAlign.Center, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 7.dp),
        )
        Column(
            Modifier.padding(10.dp).padding(top = 2.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White)
                .border(1.dp, Color(0xFFF0E2C6), RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                (if (isToday) P13.about else P13.aboutDay).pick(lang).let { if (lang == "en") it.uppercase() else it },
                fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, color = Color(0xFF9A6B1F),
            )
            Text(about.title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = H.ink, modifier = Modifier.padding(top = 2.dp))
            Text(about.text, fontSize = 12.5.sp, lineHeight = 19.sp, color = Color(0xFF4F4A58), modifier = Modifier.padding(top = 5.dp))
            FlowRow(Modifier.padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip13("✓ ${about.good}", H.goodBg, H.good)
                Chip13("✕ ${about.avoid}", H.badBg, H.bad)
            }
            if (kh != null) {
                val n = daysBetween(kh.start, x.date) + 1
                val total = daysBetween(kh.start, kh.endInclusive) + 1
                Row(Modifier.padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(P13.kharmas.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = H.muted)
                    Box(Modifier.padding(horizontal = 8.dp).weight(1f).height(5.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFFF0E8D8))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth((n.toFloat() / total).coerceIn(0f, 1f)).background(Color(0xFFC79A45)))
                    }
                    Text(P13.kharmasDay(n, total, dateLabel(kh.endInclusive, lang), lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = H.muted)
                }
            }
        }
    }
}

@Composable
internal fun Chip13(text: String, bg: Color, fg: Color) {
    Text(text, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = fg, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(bg).padding(horizontal = 9.dp, vertical = 5.dp))
}

/** The colours of design v13. */
internal object H {
    val ivory = Color(0xFFF6F2EB)
    val ink = Color(0xFF1C1A26)
    val ink2 = Color(0xFF4F4A58)
    val muted = Color(0xFF8F889A)
    val soft = Color(0xFF6B6577)
    val line = Color(0xFFEFE6D6)
    val rule = Color(0xFFF3EDE2)
    val gold = Color(0xFFC79A45)
    val brown = Color(0xFF9A6B1F)
    val cream = Color(0xFFFBF0DA)
    val good = Color(0xFF2F7D4F)
    val goodBg = Color(0xFFEEF6EF)
    val bad = Color(0xFFB0402F)
    val badBg = Color(0xFFFBEFEC)
}
