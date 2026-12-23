package com.vidhilok.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

/*
 * One deity's row in the library (design/vidhilok-final-design.html, part 1): a medal in the
 * deity's colours, the name and why one reads them, and a little run of book spines with the count.
 * Tap it and the books grow out of the medal on a vine with a comet running along each branch.
 */

/** [c] mixed into white at [k] (CSS color-mix). */
internal fun tint(c: Color, k: Float) = lerp(Color.White, c, k)

/** The row's name and one line about the deity. */
private val ROW_NAMES = mapOf(
    Deity.HANUMAN to Localized("हनुमान जी", "हनुमान जी", "Hanuman ji"),
    Deity.SHIV to Localized("महादेव", "शिव जी", "Shiv ji"),
    Deity.DEVI to Localized("देवी", "देवी", "Devi"),
    Deity.GANESH to Localized("गणेश जी", "गणेश जी", "Ganesh ji"),
    Deity.SURYA to Localized("सूर्य देव", "सूर्य देव", "Surya Dev"),
    Deity.VISHNU to Localized("विष्णु भगवान", "विष्णु भगवान", "Lord Vishnu"),
    Deity.SATYA to Localized("सत्यनारायण", "सत्यनारायण", "Satyanarayan"),
    Deity.MITHILA to Localized("मिथिलाक व्रत-पावनि", "मिथिला के व्रत-पर्व", "Mithila vrat & festivals"),
)
private val ROW_WHY = mapOf(
    Deity.HANUMAN to Localized("संकटमोचन · मंगल आ शनि दिन", "संकटमोचन · मंगल और शनिवार", "Sankatmochan · Tuesday & Saturday"),
    Deity.SHIV to Localized("भोलेनाथ · सोम दिन", "भोलेनाथ · सोमवार", "Bholenath · Monday"),
    Deity.DEVI to Localized("माँ दुर्गा · शुक्र दिन, नवरात्रि", "माँ दुर्गा · शुक्रवार, नवरात्रि", "Maa Durga · Friday, Navratri"),
    Deity.GANESH to Localized("विघ्नहर्ता · बुध दिन", "विघ्नहर्ता · बुधवार", "Vighnaharta · Wednesday"),
    Deity.SURYA to Localized("रवि दिन · भोरक अर्घ्य", "रविवार · सुबह का अर्घ्य", "Sunday · morning arghya"),
    Deity.VISHNU to Localized("श्री हरि · बृहस्पति दिन, एकादशी", "श्री हरि · गुरुवार, एकादशी", "Shri Hari · Thursday, Ekadashi"),
    Deity.SATYA to Localized("पूर्णिमाक कथा", "पूर्णिमा की कथा", "The Purnima katha"),
    Deity.MITHILA to Localized("अपन परम्पराक कथा", "अपनी परंपरा की कथाएँ", "Katha of our own tradition"),
)

internal fun rowName(d: Deity, lang: String) = (ROW_NAMES[d] ?: d.title).pick(lang)

/** One line under each book's name. */
private val LEAF_LINES = mapOf(
    "hanuman-chalisa" to Localized("४० चौपाई · २ दोहा", "40 चौपाई · 2 दोहे", "40 chaupai · 2 dohas"),
    "bajrang-baan" to Localized("संकटक समयक पाठ", "संकट के समय का पाठ", "The paath for hard times"),
    "sundarkand" to Localized("६० दोहा · रामचरितमानससँ", "60 दोहे · रामचरितमानस से", "60 dohas · from Ramcharitmanas"),
    "shiv-chalisa" to Localized("४० चौपाई", "40 चौपाई", "40 chaupai"),
    "shiv-stuti" to Localized("आशुतोषक स्तुति", "आशुतोष की स्तुति", "Praise of Ashutosh"),
    "durga-saptashati" to Localized("१३ अध्याय · नवरात्रिक पाठ", "13 अध्याय · नवरात्रि का पाठ", "13 chapters · the Navratri paath"),
    "ganesh-stuti" to Localized("सब शुभ काजसँ पहिने", "हर शुभ काम से पहले", "Before every auspicious work"),
    "aditya-hridayam" to Localized("अगस्त्य मुनिक श्री रामकेँ उपदेश", "अगस्त्य मुनि का श्री राम को उपदेश", "Sage Agastya's teaching to Shri Ram"),
    "vishnu-sahasranama" to Localized("भगवान विष्णुक हजार नाम", "भगवान विष्णु के हज़ार नाम", "The thousand names of Lord Vishnu"),
    "satyanarayan-katha" to Localized("५ अध्याय · पूर्णिमा पर", "5 अध्याय · पूर्णिमा पर", "5 chapters · on Purnima"),
    "madhushravani" to Localized("नवविवाहिताक साओन व्रत", "नवविवाहिता का सावन व्रत", "The new bride's Sawan vrat"),
    "jitiya-vrat-katha" to Localized("सन्तानक लेल माँक व्रत", "संतान के लिए माँ का व्रत", "A mother's vrat for her children"),
    "sama-chakeva" to Localized("भाइ-बहिनक कातिक पावनि", "भाई-बहन का कार्तिक पर्व", "The Kartik festival of brother and sister"),
)

internal fun leafLine(b: BookSummary, lang: String) = LEAF_LINES[b.id]?.pick(lang) ?: bookMeta(b, lang)

// ───────────────────────── the deity's symbol, white, in a 24 box ─────────────────────────

private class GPart(val d: String, val fill: Boolean, val w: Float = 0f, val color: Color = Color.White)

private fun gc(cx: Float, cy: Float, r: Float) = "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0Z"

private val DEITY_GLYPH: Map<Deity, List<GPart>> by lazy {
    mapOf(
        Deity.HANUMAN to listOf(GPart(gc(12f, 8f, 4.5f), true), GPart("M12 12.5V21M9 21h6", false, 2.4f)),
        Deity.SHIV to listOf(GPart("M12 3v18M6.5 5c0 4 2.2 6.5 5.5 6.5S17.5 9 17.5 5M12 3l-1.5 2.5h3z", false, 2.2f)),
        Deity.DEVI to listOf(
            GPart("M12 4.5c2.3 2.6 2.3 6.4 0 9.6-2.3-3.2-2.3-7 0-9.6z", true),
            GPart("M4.5 9.5c3.3 0 6 2 7.5 5-3.8.6-6.6-1.4-7.5-5zM19.5 9.5c-3.3 0-6 2-7.5 5 3.8.6 6.6-1.4 7.5-5zM3.5 16.5c2.6 2 5.5 2.8 8.5 2.8s5.9-.8 8.5-2.8", false, 1.8f),
        ),
        Deity.GANESH to listOf(
            GPart("M12 3c3 4 6.5 7 6.5 11a6.5 6.5 0 0 1-13 0C5.5 10 9 7 12 3z", true),
            GPart("M12 6v13M9 9.5c0 4 1 7 3 9.5M15 9.5c0 4-1 7-3 9.5", false, 1.2f, Color.Black.copy(alpha = .13f)),
        ),
        Deity.SURYA to listOf(
            GPart(gc(12f, 12f, 4.5f), true),
            GPart("M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.3 5.3l2.1 2.1M16.6 16.6l2.1 2.1M5.3 18.7l2.1-2.1M16.6 7.4l2.1-2.1", false, 2f),
        ),
        Deity.VISHNU to listOf(
            GPart(gc(12f, 12f, 7.5f), false, 2.2f), GPart(gc(12f, 12f, 2f), true),
            GPart("M12 4.5v15M4.5 12h15M6.7 6.7l10.6 10.6M17.3 6.7L6.7 17.3", false, 1.3f),
        ),
        Deity.SATYA to listOf(
            GPart("M7 10h10l-1.5 10h-7z", true),
            GPart("M9.5 10V7.5h5V10M12 7.5c0-2.5 1.5-4 3.5-4.5M12 7.5c0-2.5-1.5-4-3.5-4.5", false, 1.8f),
        ),
        Deity.MITHILA to listOf(
            GPart("M3 12c4-5.5 10-5.5 14 0-4 5.5-10 5.5-14 0zM17 12l4.5-3.5v7z", true),
            GPart(gc(7.5f, 11f, 1f), true, color = Color.Black.copy(alpha = .27f)),
        ),
    )
}

private val glyphPaths = HashMap<String, Path>()

internal fun DrawScope.drawDeityGlyph(d: Deity) {
    scale(size.width / 24f, size.height / 24f, Offset.Zero) {
        for (g in DEITY_GLYPH[d].orEmpty()) {
            val path = glyphPaths.getOrPut(g.d) { PathParser().parsePathString(g.d).toPath() }
            if (g.fill) drawPath(path, g.color) else drawPath(path, g.color, style = Stroke(g.w, cap = StrokeCap.Round))
        }
    }
}

/** The deity's round medal: its colours in a ball with a white rim and its symbol. */
@Composable
internal fun DeityBall(d: Deity, dia: Dp, glyph: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(dia)
            .shadow(6.dp, CircleShape, spotColor = d.c3)
            .clip(CircleShape)
            .drawBehind {
                drawRect(Brush.radialGradient(0f to d.c1, 0.6f to d.c2, 1f to d.c3, center = Offset(size.width * .35f, size.height * .3f), radius = size.width * .9f))
                drawCircle(Color.White.copy(alpha = .6f), size.width / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(glyph)) { drawDeityGlyph(d) }
    }
}

// ───────────────────────── the row ─────────────────────────

/** Book spines in the row: heights and colours as in the design. */
private val SPINE_H = listOf(16, 20, 14, 18)

@Composable
internal fun DeityRow(
    deity: Deity,
    books: List<BookSummary>,
    lang: String,
    started: (String) -> Boolean,
    onOpen: (String) -> Unit,
    down: Boolean,
    open: Boolean,
    onToggle: () -> Unit,
    onMithila: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(22.dp)
    val c1 = deity.c1; val c2 = deity.c2; val c3 = deity.c3
    val into = remember { BringIntoViewRequester() }
    // One clock (seconds since the row opened) drives the vine, the comets and the books sprouting.
    var clock by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(open) {
        if (!open) { clock = 0f; return@LaunchedEffect }
        val t0 = withFrameMillis { it }
        launch { delay(650); runCatching { into.bringIntoView() } }
        while (true) withFrameMillis { clock = (it - t0) / 1000f }
    }
    val leafY = remember { mutableStateMapOf<Int, Float>() }
    var cardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var medalY by remember { mutableFloatStateOf(0f) }
    // Nearest book first: for "up" the list is shown reversed, so the first book sits just above the name.
    val shown = if (down) books else books.reversed()
    val spin = rememberInfiniteTransition(label = "row")
    val turn by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = androidx.compose.animation.core.LinearEasing)), label = "turn")
    val caret by animateFloatAsState(if (!open) 0f else if (down) 90f else -90f, label = "caret")

    Column(
        Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
            .bringIntoViewRequester(into)
            .fillMaxWidth()
            .shadow(if (open) 14.dp else 4.dp, shape, spotColor = c3)
            .clip(shape)
            .background(
                if (open) Brush.verticalGradient(listOf(tint(c1, .30f), tint(c1, .10f)))
                else Brush.linearGradient(0f to tint(c1, .38f), .72f to tint(c1, .13f), 1f to tint(c1, .13f), start = Offset.Zero, end = Offset(900f, 500f)),
            )
            .border(1.5.dp, tint(c2, .32f), shape)
            .onGloballyPositioned { cardCoords = it }
            .drawBehind {
                if (!open) return@drawBehind
                val n = shown.size
                val x = 36.dp.toPx()
                val x2 = 84.dp.toPx()
                val y0 = medalY + (if (down) 24.dp.toPx() else -24.dp.toPx())
                val r18 = 18.dp.toPx()
                // Draw nearest leaf first so its branch is the first to grow.
                for (k in 0 until n) {
                    val y = leafY[k] ?: continue
                    val del = .25f + k * .22f
                    val grow = ((clock - del) / .5f).coerceIn(0f, 1f)
                    if (grow <= 0f) continue
                    val path = Path().apply {
                        moveTo(x, y0)
                        lineTo(x, if (down) y - r18 else y + r18)
                        quadraticTo(x, y, x + r18, y)
                        lineTo(x2 - 4.dp.toPx(), y)
                    }
                    val pm = PathMeasure().apply { setPath(path, false) }
                    val len = pm.length
                    val part = Path().also { pm.getSegment(0f, len * grow, it, true) }
                    drawPath(part, c1.copy(alpha = .28f), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(part, Brush.verticalGradient(listOf(c3, c2, c1), startY = if (down) y else y0, endY = if (down) y0 else y), style = Stroke(3.2.dp.toPx(), cap = StrokeCap.Round))
                    val done = clock - del - .5f
                    if (grow >= 1f) {
                        // white light flowing along, the petal tip, the comet and a ripple where it lands
                        val ph = (clock * 23f) % 9.5f
                        drawPath(path, Color.White, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5.dp.toPx(), 8.dp.toPx()), -ph.dp.toPx())))
                        val tip = Path().apply {
                            val px = x2; val d1 = 1.dp.toPx()
                            moveTo(px - 13 * d1, y - 7 * d1); quadraticTo(px - 4 * d1, y - 6 * d1, px + d1, y)
                            quadraticTo(px - 4 * d1, y + 6 * d1, px - 13 * d1, y + 7 * d1); quadraticTo(px - 8 * d1, y, px - 13 * d1, y - 7 * d1); close()
                        }
                        drawPath(tip, c2); drawPath(tip, c3, style = Stroke(.8.dp.toPx()))
                        val dur = 1.5f + k * .2f
                        for ((r, o, lag) in listOf(Triple(5.5f, 1f, 0f), Triple(3.6f, .55f, .07f), Triple(2.4f, .3f, .14f))) {
                            val q = (((done - lag) % dur + dur) % dur) / dur
                            val e = easeComet(q)
                            val pos = pm.getPosition(len * e)
                            val a = o * when { q < .1f -> q / .1f; q > .85f -> (1 - q) / .15f; else -> 1f }
                            if (lag == 0f) {
                                drawCircle(Color.White.copy(alpha = a), r.dp.toPx(), pos)
                                drawCircle(c2.copy(alpha = a), r.dp.toPx(), pos, style = Stroke(2.dp.toPx()))
                            } else drawCircle(c1.copy(alpha = a), r.dp.toPx(), pos)
                        }
                        val q = (done % dur) / dur
                        if (q > .8f) {
                            val rr = (3 + 9 * q).dp.toPx()
                            val a = if (q < .86f) (q - .8f) / .06f * .8f else (1 - q) / .14f * .8f
                            drawCircle(c2.copy(alpha = a), rr, Offset(x2 + 1.dp.toPx(), y), style = Stroke(1.6.dp.toPx()))
                        }
                    }
                }
            },
    ) {
        val tree: @Composable () -> Unit = {
            AnimatedVisibility(open, enter = expandVertically(tween(550)), exit = shrinkVertically(tween(300)) + fadeOut()) {
                Column(Modifier.fillMaxWidth().padding(top = if (down) 0.dp else 12.dp, bottom = if (down) 12.dp else 2.dp)) {
                    val order = if (down) shown.indices.toList() else shown.indices.reversed().toList()
                    order.forEach { k ->
                        val b = shown[k]
                        val del = .25f + k * .22f + .25f
                        val s = ((clock - del) / .5f).coerceIn(0f, 1f)
                        val pop = sprout(s)
                        Leaf(
                            b, lang, started(b.id), c1, c2, c3,
                            Modifier
                                .onGloballyPositioned { lc -> cardCoords?.let { cc -> leafY[k] = cc.localPositionOf(lc, Offset.Zero).y + lc.size.height / 2f } }
                                .graphicsLayer {
                                    alpha = min(1f, s * 2f)
                                    val sc = .4f + .6f * pop
                                    scaleX = sc; scaleY = sc
                                    translationX = -30.dp.toPx() * (1 - pop)
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, .5f)
                                },
                        ) { onOpen(b.id) }
                    }
                    if (onMithila != null && down) {
                        Text(
                            LibTx2.wheel.pick(lang) + " ›", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = c3,
                            modifier = Modifier.padding(start = 86.dp, top = 2.dp).clip(CircleShape).background(Color.White.copy(alpha = .8f))
                                .clickable(onClick = onMithila).padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
        if (!down) tree()
        Row(
            Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onToggle).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).onGloballyPositioned { lc -> cardCoords?.let { cc -> medalY = cc.localPositionOf(lc, Offset.Zero).y + lc.size.height / 2f } },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(58.dp)) {
                    rotate(turn) {
                        drawCircle(c1.copy(alpha = .9f), size.width / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
                    }
                    if (open) {
                        val q = (clock % 1.8f) / 1.8f
                        drawCircle(c1.copy(alpha = .9f * (1 - q)), (size.width / 2 + 1.dp.toPx()) * (.9f + .45f * q), style = Stroke(2.dp.toPx()))
                    }
                }
                DeityBall(deity, 48.dp, 26.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(rowName(deity, lang), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = c3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text((ROW_WHY[deity] ?: deity.title).pick(lang), fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = lerp(Color.White, c3, .62f), maxLines = 2)
            }
            val gone by animateFloatAsState(if (open) 0f else 1f, tween(300), label = "play")
            if (gone > 0.01f) Spines(books.size, c1, c2, c3, Modifier.graphicsLayer { alpha = gone; scaleX = .6f + .4f * gone; scaleY = scaleX })
            Text("›", fontSize = 18.sp, color = c3, modifier = Modifier.padding(start = 4.dp).graphicsLayer { rotationZ = caret })
        }
        if (down) tree()
    }
}

private object LibTx2 {
    val reading = Localized("जारी", "जारी", "reading")
    val read = Localized("पढ़ू", "पढ़ें", "Read")
    val wheel = Localized("पावनि-चक्र देखू", "पर्व-चक्र देखें", "See the festival wheel")
}

/** The comet's ease: slow start, quick middle, soft landing (cubic-bezier .5 0 .3 1, close enough). */
private fun easeComet(t: Float): Float {
    val a = t * t * (3 - 2 * t)
    return min(1f, max(0f, a * a * (3 - 2 * a) * .3f + a * .7f))
}

/** A springy 0 → 1 with a little overshoot, for the books sprouting. */
internal fun sprout(s: Float): Float {
    if (s <= 0f) return 0f
    if (s >= 1f) return 1f
    val c = 1.9f
    val x = s - 1
    return 1 + (c + 1) * x * x * x + c * x * x
}

@Composable
private fun Spines(n: Int, c1: Color, c2: Color, c3: Color, modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "spines")
    val ph by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = androidx.compose.animation.core.LinearEasing)), label = "ph")
    Row(
        modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .69f)).padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // three chevrons that light up in turn, running towards the books
        Canvas(Modifier.size(20.dp, 20.dp).align(Alignment.CenterVertically)) {
            for (i in 0 until 3) {
                val q = ((ph * 1.6f - i * .15f) % 1f + 1f) % 1f
                val a = .15f + .85f * (if (q < .4f) q / .4f else (1 - q) / .6f)
                val x = (3 + i * 5.5f).dp.toPx(); val y = size.height / 2
                val d = 3.dp.toPx()
                drawPath(Path().apply { moveTo(x - d / 2, y - d); lineTo(x + d / 2, y); lineTo(x - d / 2, y + d) }, c2.copy(alpha = a), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        for (k in 0 until n) {
            val bob = kotlin.math.sin(((ph - k * .125f) * 2 * Math.PI)).toFloat() * 1.5f
            val c = listOf(c2, c3, c1, c2)[k % 4]
            Canvas(Modifier.size(10.dp, SPINE_H[k % 4].dp).graphicsLayer { translationY = bob * density }) {
                drawRoundRect(c, cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5.dp.toPx()))
                drawRect(Color.Black.copy(alpha = .13f), size = androidx.compose.ui.geometry.Size(2.dp.toPx(), size.height))
                drawRect(Color(0xFFFFD98A), Offset(0f, size.height * .22f), androidx.compose.ui.geometry.Size(size.width, size.height * .08f))
            }
        }
        Box(
            Modifier.padding(start = 4.dp).size(20.dp).align(Alignment.CenterVertically).shadow(3.dp, CircleShape, spotColor = c3).clip(CircleShape).background(c2),
            contentAlignment = Alignment.Center,
        ) { Text(num(n, "en"), fontSize = 12.sp, lineHeight = 12.sp, fontWeight = FontWeight.Black, color = Color.White) }
    }
}

@Composable
private fun Leaf(b: BookSummary, lang: String, started: Boolean, c1: Color, c2: Color, c3: Color, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .padding(start = 86.dp, end = 12.dp, bottom = 10.dp)
            .fillMaxWidth()
            .shadow(5.dp, RoundedCornerShape(16.dp), spotColor = c3)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.5.dp, tint(c2, .28f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MithilaCover(b.id, 42.dp, 56.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(b.title.pick(lang), fontSize = 13.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF141C38), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (started) {
                Text(
                    LibTx2.reading.pick(lang), fontSize = 9.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                    modifier = Modifier.padding(vertical = 1.dp).clip(RoundedCornerShape(4.dp)).background(Saffron).padding(horizontal = 5.dp),
                )
            }
            Text(leafLine(b, lang), fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7D869C), maxLines = 2)
        }
        Spacer(Modifier.width(6.dp))
        Text(
            LibTx2.read.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
            modifier = Modifier.clip(CircleShape).background(c2).padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
