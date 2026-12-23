package com.vidhilok.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Home (design v11): the seven days sit on a round dial. Drag sideways and the dial turns; the
 * chosen day comes to the top, the card takes that deity's colour, and the day's reason and
 * books are shown below it. Tap a day on the dial to turn straight to it.
 */

/** Why each day is that deity's day, and what to offer (Monday first). */
val DAY_REASONS = listOf(
    Localized("भोलेनाथक दिन · जल आ बेलपत्र चढ़ाउ", "भोलेनाथ का दिन · जल और बेलपत्र चढ़ाएँ", "Bholenath's day · offer water and bel leaves"),
    Localized("संकटमोचनक दिन · लाल फूल, सिन्दूर", "संकटमोचन का दिन · लाल फूल, सिंदूर", "Sankatmochan's day · red flowers, sindoor"),
    Localized("विघ्नहर्ताक दिन · दूभि आ मोदक", "विघ्नहर्ता का दिन · दूर्वा और मोदक", "Vighnaharta's day · durva and modak"),
    Localized("श्री हरिक दिन · पीयर फूल, चनाक दालि", "श्री हरि का दिन · पीले फूल, चने की दाल", "Shri Hari's day · yellow flowers, chana dal"),
    Localized("माँ दुर्गाक दिन · लाल चुनरी, दीप", "माँ दुर्गा का दिन · लाल चुनरी, दीप", "Maa Durga's day · red chunri, a lamp"),
    Localized("हनुमान जीक पूजासँ शनि शान्त · तेलक दीप", "हनुमान जी की पूजा से शनि शांत · तेल का दीप", "Hanuman ji's puja calms Shani · an oil lamp"),
    Localized("सूर्य देवक दिन · भोरमे जलक अर्घ्य", "सूर्य देव का दिन · सुबह जल का अर्घ्य", "Surya Dev's day · water to the rising sun"),
)

private val DialTx = object {
    val turn = Localized("घुमाउ", "घुमाएँ", "turn")
    val read = Localized("पढ़ू ›", "पढ़ें ›", "Read ›")
}

private fun dayDeity(day: Int) = lookOf(DAY_BOOKS[day].first()).deity

/** The soft background of a deity's card: its light colour, mostly white. */
private fun tintOf(d: Deity) = lerp(d.c1, Color.White, 0.78f)

// Colours blend through the colour wheel, so saffron to green passes through gold, not mud.
private fun hsl(c: Color): FloatArray {
    val r = c.red; val g = c.green; val b = c.blue
    val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); val l = (mx + mn) / 2
    var h = 0f; var s = 0f
    if (mx != mn) {
        val d = mx - mn
        s = if (l > 0.5f) d / (2 - mx - mn) else d / (mx + mn)
        h = when (mx) { r -> (g - b) / d + (if (g < b) 6 else 0); g -> (b - r) / d + 2; else -> (r - g) / d + 4 } * 60f
    }
    return floatArrayOf(h, s, l)
}

fun mixHsl(a: Color, b: Color, t: Float): Color {
    val x = hsl(a); val y = hsl(b)
    var dh = y[0] - x[0]
    if (dh > 180) dh -= 360
    if (dh < -180) dh += 360
    return Color.hsl(((x[0] + dh * t) % 360 + 360) % 360, (x[1] + (y[1] - x[1]) * t).coerceIn(0f, 1f), (x[2] + (y[2] - x[2]) * t).coerceIn(0f, 1f))
}

// Dial geometry in the design's units (a 336-wide card): the wheel's centre sits below the card.
private const val UW = 336f
private const val CX = 168f
private const val CY = 268f
private const val R = 200f
private const val STEP = 30f
private const val DIAL_H = 208f

@Composable
fun DayDial(
    books: List<BookSummary>,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    onLibrary: (Deity) -> Unit = {},
    coach: Boolean = false,
    onLearned: () -> Unit = {},
) {
    val lang = appLanguage()
    val today = LocalDate.now().dayOfWeek.value - 1
    var saved by rememberSaveable { mutableStateOf(today) }
    val pos = remember { Animatable(saved.toFloat()) }
    val tilt = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val byId = books.associateBy { it.id }
    // Until the card has been swiped once, it peeks at tomorrow and comes back (twice) while a ghost hand shows the move.
    val ghost = remember { Animatable(0f) }
    LaunchedEffect(coach) {
        if (!coach) return@LaunchedEffect
        delay(1100)
        repeat(2) {
            launch { ghost.snapTo(0f); ghost.animateTo(1f, tween(2400)) }
            pos.animateTo(today + 0.35f, tween(700)); pos.animateTo(today.toFloat(), tween(700))
            delay(1000)
        }
    }
    fun learned() { if (coach) onLearned() }
    val spin = rememberInfiniteTransition(label = "dial")
    val rays by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "rays")
    val flame by spin.animateFloat(1f, 1.22f, infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "flame")

    fun goTo(day: Int) {
        val target = day.coerceIn(0, 6)
        saved = target
        scope.launch { pos.animateTo(target.toFloat(), spring(dampingRatio = 0.8f, stiffness = 220f)) }
    }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(26.dp), spotColor = Color(0xFF0F1E4A))
            .clip(RoundedCornerShape(26.dp))
            .background(Color.White),
    ) {
        val wPx = with(LocalDensity.current) { maxWidth.toPx() }
        val u = wPx / UW
        val uDp = maxWidth.value / UW
        val p = pos.value.coerceIn(0f, 6f)
        val i0 = floor(p).toInt().coerceIn(0, 6)
        val i1 = min(6, i0 + 1)
        val t = p - i0
        val d0 = dayDeity(i0); val d1 = dayDeity(i1)
        val cc = mixHsl(d0.c2, d1.c2, t)
        val tint = mixHsl(tintOf(d0), tintOf(d1), t)
        val j = p.roundToInt().coerceIn(0, 6)
        val f = abs(p - j)

        // Drag anywhere on the card to turn the dial; one card width is one day.
        Column(
            Modifier
                .fillMaxWidth()
                .pointerInput(wPx) {
                    var last = 0L
                    var vel = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { vel = 0f; last = System.nanoTime() },
                        onDragEnd = {
                            learned()
                            val fling = (-vel / wPx * 0.18f).coerceIn(-1.2f, 1.2f)
                            goTo((pos.value + fling).roundToInt())
                            scope.launch { tilt.animateTo(0f, spring(dampingRatio = 0.4f)) }
                        },
                        onDragCancel = { goTo(pos.value.roundToInt()) },
                    ) { change, dx ->
                        change.consume()
                        val now = System.nanoTime()
                        val dt = max(1f, (now - last) / 1e9f * 1000f)
                        last = now
                        vel = vel * 0.7f + (dx / dt * 1000f) * 0.3f
                        scope.launch {
                            pos.snapTo((pos.value - dx / wPx).coerceIn(-0.3f, 6.3f))
                            tilt.snapTo((vel / 1500f).coerceIn(-1f, 1f) * 18f)
                        }
                    }
                },
        ) {
            // ── the dial ──
            Box(
                Modifier
                    .fillMaxWidth()
                    .height((DIAL_H * uDp).dp)
                    .background(Brush.verticalGradient(listOf(tint, Color(0xFFFFFDF9))))
                    .pointerInput(u) {
                        detectTapGestures { o ->
                            // The day nearest the tap, if it is on the dial.
                            val hit = (0..6).minByOrNull { k ->
                                val a = Math.toRadians(((k - pos.value) * STEP).toDouble())
                                val x = (CX + R * sin(a)) * u; val y = (CY - R * cos(a)) * u
                                (o.x - x) * (o.x - x) + (o.y - y) * (o.y - y).toFloat()
                            }
                            if (hit != null) {
                                val a = Math.toRadians(((hit - pos.value) * STEP).toDouble())
                                val dx = o.x - (CX + R * sin(a)).toFloat() * u
                                val dy = o.y - (CY - R * cos(a)).toFloat() * u
                                if (dx * dx + dy * dy < (34 * u) * (34 * u)) { learned(); goTo(hit) }
                            }
                        }
                    },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(CX * u, CY * u)
                    drawCircle(cc.copy(alpha = 0.18f), (R + 36) * u, c, style = Stroke(1.dp.toPx()))
                    rotate(-p * STEP, c) {
                        for (k in 0 until 120) {
                            val a = Math.toRadians(k * 3.0)
                            val big = k % 10 == 0
                            val r1 = (R + 20) * u; val r2 = (R + if (big) 32 else 26) * u
                            drawLine(
                                cc.copy(alpha = if (big) 0.55f else 0.22f),
                                Offset(c.x + r1 * sin(a).toFloat(), c.y - r1 * cos(a).toFloat()),
                                Offset(c.x + r2 * sin(a).toFloat(), c.y - r2 * cos(a).toFloat()),
                                strokeWidth = (if (big) 1.6f else 1f) * u,
                            )
                        }
                    }
                    drawCircle(cc.copy(alpha = 0.28f), R * u, c, style = Stroke(16 * u))
                    drawCircle(
                        Color.White.copy(alpha = 0.7f), R * u, c,
                        style = Stroke(1.2f * u, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2 * u, 5 * u))),
                    )
                    drawCircle(Color.White.copy(alpha = 0.72f), (R - 24) * u, c)
                    rotate(p * STEP * 0.5f, c) {
                        for (k in 0 until 24) {
                            rotate(k * 15f, c) {
                                drawOval(cc.copy(alpha = 0.07f), Offset(c.x - 9 * u, c.y - (R - 22) * u), Size(18 * u, 60 * u), style = Stroke(1.2f * u))
                            }
                        }
                        drawCircle(cc.copy(alpha = 0.07f), (R - 60) * u, c, style = Stroke(1.2f * u))
                    }
                }
                // The little diya at the top points at the chosen day and leans while turning.
                Canvas(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = (4 * uDp).dp)
                        .size((18 * uDp).dp, (22 * uDp).dp)
                        .zIndex(3f)
                        .graphicsLayer { rotationZ = -tilt.value; transformOrigin = TransformOrigin(0.5f, 1f) },
                ) {
                    val k = size.width / 18f
                    drawPath(Path().apply { moveTo(2 * k, 17 * k); quadraticTo(9 * k, 23 * k, 16 * k, 17 * k); close() }, Color(0xFFC8321A))
                    val fl = Path().apply {
                        moveTo(9 * k, 15 * k); cubicTo(6 * k, 12 * k, 6 * k, 8 * k, 9 * k, 3 * k); cubicTo(12 * k, 8 * k, 12 * k, 12 * k, 9 * k, 15 * k); close()
                    }
                    scale(1f / flame * 1.05f, flame, Offset(9 * k, 15 * k)) { drawPath(fl, Color(0xFFFFB000)) }
                }
                // The days on the rim.
                for (k in 0..6) {
                    val d = k - p
                    if (abs(d) > 2.4f) continue
                    val a = Math.toRadians((d * STEP).toDouble())
                    val n = max(0f, 1 - abs(d))
                    val x = CX + R * sin(a).toFloat()
                    val y = CY - R * cos(a).toFloat()
                    DayMedal(
                        day = k, isToday = k == today, current = n > 0.5f, rays = rays, label = Tx.daysShort[k].pick(lang),
                        modifier = Modifier
                            .offset(((x - 22) * uDp).dp, ((y - 22) * uDp).dp)
                            .zIndex(2f)
                            .graphicsLayer { val s = 1 + n * 0.45f; scaleX = s; scaleY = s; transformOrigin = TransformOrigin(0.5f, 22f / 64f) },
                        sizeDp = 44 * uDp,
                    )
                }
                // The chosen day in words.
                val shown = j
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = (70 * uDp).dp, end = (70 * uDp).dp, top = (110 * uDp).dp)
                        .graphicsLayer {
                            alpha = 1 - min(1f, f * 2.4f)
                            translationY = f * 14 * u
                            scaleX = 1 - f * 0.12f; scaleY = 1 - f * 0.12f
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        Tx.daysFull[shown].pick(lang) + if (shown == today) " · " + Tx.today.pick(lang) else "",
                        fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = dayDeity(shown).c3, maxLines = 1,
                    )
                    Text(Tx.gods[shown].pick(lang), fontFamily = TiroFamily, fontSize = 25.sp, lineHeight = 29.sp, color = Color(0xFF141C38), maxLines = 1)
                    Text(
                        DAY_REASONS[shown].pick(lang), fontSize = 10.5.sp, lineHeight = 14.sp, color = Color(0xFF454E6A),
                        textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.padding(top = 2.dp),
                    )
                }
                if (ghost.value in 0.01f..0.99f) {
                    val g = ghost.value
                    val k = (g * 2) % 1f
                    Text(
                        "\uD83D\uDC46", fontSize = 30.sp,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = (70 * uDp).dp).zIndex(7f).graphicsLayer {
                            translationX = (30 - 60 * k) * density
                            alpha = if (k < .15f) k / .15f else if (k > .85f) (1 - k) / .15f else 1f
                        },
                    )
                }
            }

            // ── seven coloured day dots: the chosen one grows into a pill with its name ──
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (k in 0..6) DayDot(k, on = k == j, isToday = k == today, label = Tx.daysShort[k].pick(lang)) { learned(); goTo(k) }
            }

            // ── the day's books: the leaving day turns away as the next turns in ──
            Box(Modifier.fillMaxWidth().height(70.dp)) {
            for (k in setOf(i0, i1)) {
                val d = k - p
                val ad = min(1f, abs(d))
                if (ad >= 1f) continue
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                        .zIndex(1 - ad)
                        .graphicsLayer {
                            translationX = d * 40 * u
                            rotationY = d.coerceIn(-1f, 1f) * -60f
                            scaleX = 1 - ad * 0.2f; scaleY = 1 - ad * 0.2f
                            alpha = 1 - ad * 0.85f
                            cameraDistance = 12 * density
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DAY_BOOKS[k].mapNotNull { byId[it] }.forEach { b ->
                        DayTile(b, lang, Modifier.weight(1f)) { if (ad < 0.5f) onOpen(b.id) }
                    }
                }
            }
            }

            // ── the way to the library, inside the card: the day's deity opens there ──
            Bridge(books.size, books.map { lookOf(it.id).deity }.distinct().size, lang) { onLibrary(dayDeity(j)) }
        }
    }
}

/** A day's dot under the dial, in its deity's colours; [on]: the chosen day, a pill with its short name. */
@Composable
private fun DayDot(day: Int, on: Boolean, isToday: Boolean, label: String, onClick: () -> Unit) {
    val d = dayDeity(day)
    val w by androidx.compose.animation.core.animateDpAsState(if (on) 58.dp else 16.dp, spring(dampingRatio = 0.55f), label = "w")
    val h by androidx.compose.animation.core.animateDpAsState(if (on) 22.dp else 16.dp, spring(dampingRatio = 0.55f), label = "h")
    Box(contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier
                .padding(bottom = 5.dp)
                .size(w, h)
                .shadow(2.dp, CircleShape, spotColor = d.c3)
                .clip(CircleShape)
                .drawBehind {
                    drawRect(Brush.radialGradient(0f to d.c1, .65f to d.c2, 1f to d.c3, center = Offset(size.width * .35f, size.height * .3f), radius = size.width * .8f))
                    drawRoundRect(Color.White.copy(alpha = .67f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2), style = Stroke(1.5.dp.toPx()))
                }
                .clickable(onClick = onClick),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(if (on) 13.dp else 10.dp)) { drawDeityGlyph(d) }
            if (on && w > 40.dp) Text(label, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, modifier = Modifier.padding(start = 3.dp))
        }
        if (isToday) Box(Modifier.size(4.dp).clip(CircleShape).background(Saffron))
    }
}

private object BridgeTx {
    val more = Localized("आर ग्रन्थ पढ़बाक अछि?", "और ग्रंथ पढ़ने हैं?", "Want to read more?")
    val books = Localized("ग्रन्थ", "ग्रंथ", "books")
    val gods = Localized("देवता", "देवता", "deities")
    val go = Localized("पुस्तकालय", "पुस्तकालय", "Library")
}

/** "और ग्रंथ पढ़ने हैं? 13 ग्रंथ · 8 देवता — पुस्तकालय →", with a little stack of books. */
@Composable
private fun Bridge(nBooks: Int, nGods: Int, lang: String, onClick: () -> Unit) {
    val nudge = rememberInfiniteTransition(label = "nudge")
    val dx by nudge.animateFloat(0f, 4f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "dx")
    Row(
        Modifier
            .padding(horizontal = 12.dp)
            .fillMaxWidth()
            .drawBehind {
                drawLine(Color(0xFFE4EAF1), Offset.Zero, Offset(size.width, 0f), 1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp, 28.dp)) {
            listOf(Deity.SHIV, Deity.DEVI, Deity.VISHNU, Deity.MITHILA).forEachIndexed { i, d ->
                Box(
                    Modifier.align(Alignment.BottomStart).offset(x = (i * 8).dp).size(13.dp, (20 + (i % 2) * 6).dp)
                        .shadow(1.dp, RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 3.dp, bottomEnd = 3.dp))
                        .background(Brush.verticalGradient(listOf(d.c2, d.c3)), RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 3.dp, bottomEnd = 3.dp)),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(BridgeTx.more.pick(lang), fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF454E6A))
            Text(
                "${num(nBooks, lang)} ${BridgeTx.books.pick(lang)} · ${num(nGods, lang)} ${BridgeTx.gods.pick(lang)}",
                fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF141C38),
            )
        }
        Row(
            Modifier.clip(CircleShape).background(Color(0xFF0F1E4A)).padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(BridgeTx.go.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text("→", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.padding(start = 6.dp).graphicsLayer { translationX = dx * density })
        }
    }
}

private object CoachTx {
    val title = Localized("कार्डकेँ दहिना-बामा घुसकाउ", "कार्ड को दाएँ-बाएँ सरकाएँ", "Swipe the card left or right")
    val sub = Localized("सब दिनक देवता आ ओहि दिनक पाठ देखाओत", "हर दिन का देवता और उस दिन का पाठ दिखेगा", "to see each day's deity and its paath")
}

/** The hint just above the day card, until it has been swiped once. */
@Composable
fun SwipeCoach(modifier: Modifier = Modifier) {
    val lang = appLanguage()
    val t = rememberInfiniteTransition(label = "coach")
    val ph by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "ph")
    val hand = sin(ph * 2 * Math.PI).toFloat() * 8f
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFFFFF1E4), Color(0xFFFFF8EF))))
            .drawBehind {
                drawRoundRect(
                    Color(0xFFF2B98C), cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("‹", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFFE36A1E).copy(alpha = if (ph < .5f) 1f else .25f))
        Spacer(Modifier.width(10.dp))
        Text("\uD83D\uDC46", fontSize = 22.sp, modifier = Modifier.graphicsLayer { translationX = hand * density })
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(CoachTx.title.pick(lang), fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8A3A0C))
            Text(CoachTx.sub.pick(lang), fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFB0632E))
        }
        Text("›", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFFE36A1E).copy(alpha = if (ph >= .5f) 1f else .25f))
    }
}

/** Whether the day card has been swiped once, so the hint is not shown again. */
object HomePrefs {
    private fun prefs(c: android.content.Context) = c.getSharedPreferences("home", android.content.Context.MODE_PRIVATE)
    fun swiped(c: android.content.Context) = prefs(c).getBoolean("swiped", false)
    fun setSwiped(c: android.content.Context) = prefs(c).edit().putBoolean("swiped", true).apply()
}

/** A day on the dial: a round medal in the deity's colours with the day's emblem, its name below. */
@Composable
private fun DayMedal(day: Int, isToday: Boolean, current: Boolean, rays: Float, label: String, modifier: Modifier, sizeDp: Float) {
    val d = dayDeity(day)
    val emblem = lookOf(DAY_BOOKS[day].first()).emblem
    val labelAlpha by animateFloatAsState(if (current) 0f else 1f, tween(200), label = "label")
    Column(modifier.width(sizeDp.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(sizeDp.dp), contentAlignment = Alignment.Center) {
            if (current) {
                // A ring of rays turning round the chosen day.
                Canvas(Modifier.size((sizeDp + 24).dp)) {
                    val r1 = size.minDimension / 2 * 0.74f
                    val r2 = size.minDimension / 2
                    rotate(rays) {
                        for (i in 0 until 16) {
                            val a = Math.toRadians(i * 22.5)
                            drawLine(
                                d.c1.copy(alpha = 0.9f),
                                Offset(center.x + r1 * cos(a).toFloat(), center.y + r1 * sin(a).toFloat()),
                                Offset(center.x + r2 * cos(a).toFloat(), center.y + r2 * sin(a).toFloat()),
                                strokeWidth = 3.dp.toPx(),
                            )
                        }
                    }
                }
            }
            Box(
                Modifier
                    .size(sizeDp.dp)
                    .shadow(6.dp, CircleShape, spotColor = d.c3)
                    .clip(CircleShape)
                    .drawBehind {
                        drawRect(Brush.radialGradient(0f to d.c1, 0.6f to d.c2, 1f to d.c3, center = Offset(size.width * 0.35f, size.height * 0.3f), radius = size.width * 0.8f))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) { drawCircle(Color.White.copy(alpha = 0.56f), size.minDimension / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx())) }
                EmblemIcon(emblem, Color.White, Modifier.size((sizeDp * 0.55f).dp), strokeWidth = 3.4f)
            }
        }
        Row(Modifier.padding(top = 3.dp).graphicsLayer { alpha = labelAlpha }, verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF454E6A), maxLines = 1, softWrap = false)
            if (isToday) {
                Spacer(Modifier.width(3.dp))
                Box(Modifier.size(4.dp).clip(CircleShape).background(Saffron))
            }
        }
    }
}

/** One of the day's books under the dial. */
@Composable
private fun DayTile(b: BookSummary, lang: String, modifier: Modifier, onClick: () -> Unit) {
    val d = lookOf(b.id).deity
    Row(
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(tintOf(d))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MithilaCover(b.id, 36.dp, 48.dp)
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(b.title.pick(lang), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF141C38), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(leafLine(b, lang), fontSize = 10.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF7D869C), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                DialTx.read.pick(lang), fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                modifier = Modifier.padding(top = 3.dp).clip(CircleShape).background(d.c2).padding(horizontal = 9.dp, vertical = 1.dp),
            )
        }
    }
}

