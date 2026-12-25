package com.vidhilok.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily
import kotlin.math.sin

/**
 * The end of a paath (design granth-v4): the verses have become a garland; offering it, it rises on
 * to the deity and petals fall. Then on to the next part, or home.
 */
@Composable
internal fun GranthFinish(
    book: Book, nav: ChapterNav?, verses: Int, t: RT, lang: String, still: Boolean,
    onAgain: () -> Unit, onShare: () -> Unit, onHome: () -> Unit,
) {
    var given by rememberSaveable { mutableStateOf(false) }
    val rise = remember { Animatable(if (given) 1f else 0f) }
    val fall = remember { Animatable(if (given) 1f else 0f) }
    LaunchedEffect(given) {
        if (!given) return@LaunchedEffect
        if (still) { rise.snapTo(1f); fall.snapTo(1f) } else {
            rise.animateTo(1f, tween(1100, easing = CubicBezierEasing(.3f, .9f, .3f, 1f)))
            fall.animateTo(1f, tween(4200, easing = LinearEasing))
        }
    }
    Box(Modifier.fillMaxSize().background(t.bg).background(Brush.radialGradient(listOf(t.card, t.bg))).pointerInput(Unit) { detectTapGestures { } }) {
        LightRays(t.gd.copy(alpha = .3f), still, Modifier.align(Alignment.TopCenter).offset(y = (-120).dp).requiredSize(680.dp))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(36.dp))
            Box(Modifier.size(308.dp, 398.dp)) {
                DeityArch(book.id, 230.dp, Modifier.align(Alignment.TopCenter).width(230.dp))
                LotusBase(Modifier.align(Alignment.TopCenter).padding(top = 224.dp).width(240.dp))
                Canvas(Modifier.fillMaxSize()) {
                    val q = rise.value
                    fun mix(a: Float, b: Float) = a + (b - a) * q
                    // From below the lotus to round the deity's neck.
                    val half = mix(148f, 74f).dp.toPx(); val y = mix(318f, 118f).dp.toPx(); val sag = mix(48f, 96f).dp.toPx()
                    val a = Offset(center.x - half, y); val b = Offset(center.x + half, y)
                    drawPath(threadPath(a, b, sag), t.gd, style = Stroke(1.5.dp.toPx()))
                    val r = mix(8.6f, 7.4f).dp.toPx()
                    threadPoints(31, a, b, sag).forEachIndexed { i, c -> marigold(c, r, second = i % 2 == 1) }
                }
            }
            val katha = granthOf(book.id).katha
            if (!given) {
                val head = when {
                    nav != null && nav.next == null -> RdTx.fullDone.pick(lang)
                    nav != null -> "${nav.long.numberText(nav.part, lang).ifEmpty { nav.title }} ${RdTx.partDone.pick(lang)}"
                    katha -> GTx.kathaDone.pick(lang)
                    else -> GTx.paathDone.pick(lang)
                }
                FinishHead(head, t)
                Text(GTx.became(verses, lang), fontSize = 15.5.sp, lineHeight = 22.sp, color = t.mu, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
                GButton(GTx.offer(deityOf(book.id)?.takeIf { it.id != "mit" }?.name?.pick(lang), lang), t.ac, ink = if (t.dark) t.bg else t.card) { given = true }
                FinishLink(RdTx.reread.pick(lang), t, onAgain)
            } else {
                FinishHead(GTx.offered.pick(lang), t)
                if (nav != null) {
                    val done = nav.read + nav.part.id
                    Text("${num(nav.long.path.count { it.id in done }, lang)} / ${num(nav.long.path.size, lang)} ${Tx.readCount.pick(lang)}", fontSize = 15.sp, lineHeight = 21.sp, color = t.mu, modifier = Modifier.padding(top = 4.dp))
                }
                Spacer(Modifier.height(16.dp))
                val ink = if (t.dark) t.bg else t.card
                when {
                    nav == null -> GButton(GTx.home.pick(lang), t.ac, ink = ink, onClick = onHome)
                    nav.next == null -> GButton(RdTx.finish.pick(lang), t.ac, ink = ink, onClick = nav.onDone)
                    else -> {
                        GButton(GTx.next(nav.next.first, lang), t.ac, ink = ink, onClick = nav.onDone)
                        FinishLink("${RdTx.stopHere.pick(lang)} · ${RdTx.saved.pick(lang)}", t, nav.onStop)
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    FinishLink(RdTx.family.pick(lang), t, onShare, Modifier.weight(1f))
                    FinishLink(RdTx.reread.pick(lang), t, onAgain, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        // Petals.
        Canvas(Modifier.fillMaxSize()) {
            val q = fall.value
            if (q <= 0f || q >= 1f) return@Canvas
            for (i in 0 until 34) {
                val own = (q * 1.5f - (i % 9) * .055f).coerceIn(0f, 1f)
                if (own <= 0f || own >= 1f) continue
                val x = size.width * ((i * .618f) % 1f) + sin(own * 7f + i) * 18.dp.toPx()
                val c = Offset(x, -20.dp.toPx() + own * (size.height + 40.dp.toPx()))
                rotate(own * 340f + i * 47f, c) {
                    drawOval((if (i % 3 == 0) Color(0xFFD84C77) else if (i % 3 == 1) Color(0xFFE07A1F) else Color(0xFFEDAA2B)).copy(alpha = .9f), Offset(c.x - 5.dp.toPx(), c.y - 3.dp.toPx()), Size(10.dp.toPx(), 6.dp.toPx()))
                }
            }
        }
    }
}

@Composable
private fun FinishHead(text: String, t: RT) =
    Text(text, fontFamily = TiroFamily, fontSize = 26.sp, lineHeight = 34.sp, color = t.ac, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp).semantics { heading(); liveRegion = LiveRegionMode.Polite })

@Composable
private fun FinishLink(text: String, t: RT, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 6.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = t.tx, textAlign = TextAlign.Center)
    }
}
