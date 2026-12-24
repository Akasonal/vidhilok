package com.vidhilok.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The reading page (design v9 / v11): a bright header with a slowly turning mandala and a mala
 * whose beads light up as you read; the text on a leaf with a gold double border; the verse you
 * tapped glows and its simple meaning unrolls; a dock at the foot for text size, meanings and
 * night; and a small celebration when the paath is complete.
 */

/** The page's colours by day ("sindoori") and by night (warm black and gold). */
private class Ink(
    val h1: Color, val h2: Color, val acc: Color, val gold: Color, val page: Color, val leaf: Color,
    val ink: Color, val mean: Color, val meanInk: Color,
)

private val DAY = Ink(
    h1 = Color(0xFFE8361C), h2 = Color(0xFFFF8A00), acc = Color(0xFFE0301A), gold = Color(0xFFD49A1E), page = Color(0xFFFFF4E2),
    leaf = Color(0xFFFFFDF6), ink = Color(0xFF3A1A08), mean = Color(0xFFFFF0D2), meanInk = Color(0xFF5A2A06),
)
private val NIGHT = Ink(
    h1 = Color(0xFF2A0A02), h2 = Color(0xFF7A1D0C), acc = Color(0xFFFFB547), gold = Color(0xFFE2B04A), page = Color(0xFF0C0905),
    leaf = Color(0xFF16100A), ink = Color(0xFFF6E2BC), mean = Color(0xFF1C1A2A), meanInk = Color(0xFFE4DAF8),
)

/** Night reading, kept for every book while the app is open. */
private val readerNight = mutableStateOf(false)

private object RdTx {
    val simple = Localized("सरल अर्थ", "सरल अर्थ", "SIMPLE MEANING")
    val tap = Localized("✦ छुबि कऽ अर्थ देखू", "✦ छूकर अर्थ देखें", "✦ Tap for the meaning")
    val meaning = Localized("अर्थ", "अर्थ", "Meaning")
    val night = Localized("राति", "रात", "Night")
    val minutesLeft = Localized("मिनट बाँकी", "मिनट बाकी", "min left")
    val about = Localized("लगभग", "लगभग", "about")
    val partDone = Localized("ई भाग पूरा", "यह भाग पूरा", "Part complete")
    val doneNext = Localized("पूरा ✓ · आगाँ", "पूरा ✓ · आगे", "Done ✓ · next")
    val finish = Localized("पाठ पूरा", "पाठ पूरा", "Paath complete")
}

@Composable
internal fun HeaderChip(text: String, onClick: () -> Unit) {
    Text(
        text, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White,
        modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.22f)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/**
 * The reading page: [chapters] one under another. [chapterNav]: one part of a long book, with
 * "done, next"; [mala]: long texts get the पाठ-माला to jump anywhere; [startAt] opens at that
 * chapter, and [onVisibleChapter] hears which chapter is being read.
 */
@Composable
internal fun Reader(
    book: Book,
    chapters: List<Int>,
    onBack: () -> Unit,
    showMeaning: Boolean,
    onShowMeaningChange: (Boolean) -> Unit,
    chapterNav: ChapterNav? = null,
    mala: Boolean = false,
    startAt: Int = -1,
    onVisibleChapter: ((Int) -> Unit)? = null,
) {
    val lang = appLanguage()
    var night by readerNight
    val c = if (night) NIGHT else DAY
    val page by animateColorAsState(c.page, tween(500), label = "page")
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    var malaOpen by rememberSaveable { mutableStateOf(false) }
    var focus by rememberSaveable { mutableStateOf<String?>(null) }
    val peeked = remember { mutableStateMapOf<String, Boolean>() }
    val hasMeaning = book.chapters.any { ch -> ch.verses.any { it.meaning != null } }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val rows: List<Row_> = remember(book.id, chapters) {
        buildList {
            chapters.forEach { ci ->
                if (book.chapters.size > 1) add(Row_.Head(ci))
                var firstProse = true
                book.chapters[ci].verses.forEach { v ->
                    add(Row_.V(ci, v, firstProse && v.kind == "prose"))
                    if (v.kind == "prose") firstProse = false
                }
            }
            add(Row_.End)
        }
    }
    // Rows before the verses: the pills, the leaf's top (and the not-checked note).
    val lead = if (book.checked) 2 else 3
    val verseCount = rows.count { it is Row_.V }
    LaunchedEffect(book.id, startAt) {
        val at = rows.indexOfFirst { it is Row_.Head && it.ch == startAt }
        // The first chapter opens from the top of the leaf, with the book's name.
        if (at > 0) listState.scrollToItem(at + lead)
    }
    if (onVisibleChapter != null) {
        LaunchedEffect(book.id, showAbout) {
            if (showAbout) return@LaunchedEffect
            snapshotFlow { listState.firstVisibleItemIndex }
                .map { i -> when (val r = rows.getOrNull(i - lead)) { is Row_.Head -> r.ch; is Row_.V -> r.ch; else -> null } }
                .filterNotNull()
                .distinctUntilChanged()
                .collect { onVisibleChapter(it) }
        }
    }
    // How far through: the share of verse rows above the screen's top.
    val progress by remember(rows) {
        derivedStateOf {
            if (verseCount == 0) 0f else {
                val i = (listState.firstVisibleItemIndex - lead).coerceIn(0, rows.size)
                if (!listState.canScrollForward) 1f else rows.take(i).count { it is Row_.V }.toFloat() / verseCount
            }
        }
    }

    Box(Modifier.fillMaxSize().background(page)) {
        Column(Modifier.fillMaxSize()) {
            val meta = if (chapterNav != null) chapterNav.title else {
                val done = (progress * verseCount).roundToInt().coerceIn(0, verseCount)
                val unit = (if (book.id == "vishnu-sahasranama") Tx.shlokas else Tx.verses).pick(lang)
                "${num(done, lang)} / ${num(verseCount, lang)} $unit"
            }
            ReaderTop(book, meta, c, progress, onBack, longBook = chapterNav != null && !night) {
                when {
                    mala -> HeaderChip("◎ " + Tx.mala.pick(lang)) { malaOpen = true }
                    chapterNav != null -> HeaderChip(Tx.chapters.pick(lang), chapterNav.onList)
                }
            }
            if (chapterNav != null) PathStrip(chapterNav, c)
            LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(top = 6.dp, bottom = 120.dp)) {
                item {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (book.about != null) {
                            ReaderPill(stringResource(R.string.reader_text), !showAbout, c) { showAbout = false }
                            ReaderPill(stringResource(R.string.reader_about), showAbout, c) { showAbout = true }
                        }
                    }
                }
                if (showAbout && book.about != null) {
                    item {
                        Box(Modifier.padding(horizontal = 12.dp).leaf(DAY, LeafPart.WHOLE).padding(horizontal = 22.dp, vertical = 22.dp)) {
                            AboutText(book.about.pick(lang))
                        }
                    }
                } else {
                    item {
                        Column(Modifier.padding(horizontal = 12.dp).fillMaxWidth().leaf(c, LeafPart.TOP).padding(top = 22.dp, bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("॥ ${book.title.pick(lang)} ॥", fontFamily = TiroFamily, fontSize = 17.sp, color = c.acc, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
                            Divider(c.gold, Modifier.padding(top = 4.dp).size(120.dp, 10.dp))
                        }
                    }
                    if (!book.checked) {
                        item {
                            Text(
                                stringResource(R.string.text_not_checked), fontSize = 12.sp, color = c.ink.copy(alpha = 0.6f), textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp).leaf(c, LeafPart.MID).fillMaxWidth().padding(horizontal = 28.dp, vertical = 4.dp),
                            )
                        }
                    }
                    itemsIndexed(rows, key = { i, r -> if (r is Row_.V) r.verse.id else "r$i" }) { _, r ->
                        when (r) {
                            is Row_.Head -> Box(Modifier.padding(horizontal = 12.dp).leaf(c, LeafPart.MID)) { ChapterHead(chapterTitle(book, r.ch, lang), c) }
                            is Row_.V -> Box(Modifier.padding(horizontal = 12.dp).leaf(c, LeafPart.MID).padding(start = 12.dp, end = 12.dp)) {
                                val id = r.verse.id
                                VerseView(
                                    book.id, r.verse, c, scale, r.firstProse,
                                    focused = focus == id,
                                    open = showMeaning || peeked[id] == true,
                                    onTap = {
                                        focus = id
                                        if (!showMeaning) peeked[id] = peeked[id] != true
                                    },
                                )
                            }
                            Row_.End -> Column {
                                Box(Modifier.padding(horizontal = 12.dp).leaf(c, LeafPart.BOTTOM).height(18.dp).fillMaxWidth())
                                PaathDone(book, verseCount, chapterNav, c)
                            }
                        }
                    }
                    book.credit?.let { credit ->
                        item(key = "credit") {
                            Text(
                                credit.pick(lang), fontSize = 12.sp, color = c.ink.copy(alpha = 0.6f), textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 16.dp),
                            )
                        }
                    }
                }
            }
        }
        if (!showAbout) {
            Dock(
                scale, { scale = it }, hasMeaning, showMeaning, onShowMeaningChange, night, { night = it }, lang,
                Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp),
            )
        }
    }

    if (malaOpen) {
        MalaDialog(book, rows, c.acc, onDismiss = { malaOpen = false }) { rowIndex ->
            malaOpen = false
            scope.launch { listState.scrollToItem(rowIndex + lead) }
        }
    }
}

// ───────────────────────── header ─────────────────────────

@Composable
private fun ReaderTop(book: Book, meta: String, c: Ink, progress: Float, onBack: () -> Unit, longBook: Boolean, trailing: @Composable () -> Unit) {
    val lang = appLanguage()
    val t = rememberInfiniteTransition(label = "top")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(60000, easing = LinearEasing)), label = "mandala")
    val sweep by t.animateFloat(1.5f, -0.6f, infiniteRepeatable(tween(5000)), label = "sweep")
    // Books with an index keep its maroon while reading.
    val h1 by animateColorAsState(if (longBook) Color(0xFF3A0B1D) else c.h1, tween(500), label = "h1")
    val h2 by animateColorAsState(if (longBook) Color(0xFF8E2340) else c.h2, tween(500), label = "h2")
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(h1, h2)))
            .drawBehind {
                val cx = size.width * sweep
                drawRect(
                    Brush.linearGradient(
                        0f to Color.Transparent, 0.5f to Color.White.copy(alpha = 0.25f), 1f to Color.Transparent,
                        start = Offset(cx - size.width * 0.2f, 0f), end = Offset(cx + size.width * 0.2f, size.height),
                    ),
                )
                // A large mandala turning slowly behind the top-right corner.
                val m = 170.dp.toPx()
                val o = Offset(size.width - m / 2 + 46.dp.toPx(), m / 2 - 50.dp.toPx())
                rotate(spin, o) { translate(o.x - m / 2, o.y - m / 2) { mandala(this, Color.White.copy(alpha = 0.22f), m) } }
            },
    ) {
        Column(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = 8.dp, end = 14.dp, top = 4.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                    LineIconView(LineIcon.BACK, Color.White, Modifier.size(24.dp), strokeWidth = 2.2f)
                }
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(book.title.pick(lang), fontFamily = TiroFamily, fontSize = 20.sp, lineHeight = 26.sp, color = Color.White, maxLines = 1)
                    Text(meta, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.92f), maxLines = 1)
                }
                trailing()
                Spacer(Modifier.width(8.dp))
                Lamp(Modifier.size(30.dp))
            }
            MalaBeads(progress, Modifier.padding(start = 6.dp, top = 8.dp))
        }
    }
}

/** Where this part is in the whole paath: finished parts filled, this one saffron. */
@Composable
private fun PathStrip(nav: ChapterNav, c: Ink) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        nav.steps.forEach { step ->
            val color = when (step) {
                Step.READ -> nav.color
                Step.HERE -> Color(0xFFE8742B)
                Step.AHEAD -> c.gold.copy(alpha = 0.25f)
            }
            Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(color))
        }
    }
}

/** A row of beads: each is a part of the text; read ones glow, the current one pulses. */
@Composable
private fun MalaBeads(progress: Float, modifier: Modifier) {
    val beads = 20
    val lit = (progress * beads).toInt().coerceIn(0, beads)
    val t = rememberInfiniteTransition(label = "bead")
    val pulse by t.animateFloat(0.3f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "pulse")
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(beads) { i ->
            val color = when {
                i < lit -> Color(0xFFFFE7A0)
                i == lit -> Color.White
                else -> Color.White.copy(alpha = 0.22f)
            }
            Box(
                Modifier.weight(1f).height(6.dp)
                    .then(if (i == lit) Modifier.shadow((4 * pulse).dp, CircleShape, ambientColor = Color.White, spotColor = Color.White) else Modifier)
                    .clip(CircleShape).background(color),
            )
        }
    }
}

private fun mandala(s: DrawScope, color: Color, side: Float) = with(s) {
    val c = Offset(side / 2, side / 2)
    val k = side / 100f
    for (i in 0 until 16) rotate(i * 22.5f, c) { drawOval(color, Offset(c.x - 7 * k, c.y - 46 * k), Size(14 * k, 44 * k), style = Stroke(1 * k)) }
    drawCircle(color, 12 * k, c, style = Stroke(1 * k))
    drawCircle(color, 40 * k, c, style = Stroke(1 * k))
}

/** A diya with a flickering flame. */
@Composable
private fun Lamp(modifier: Modifier, base: Color = Color(0xFFFFE2A0), flame: Color = Color(0xFFFFF3C4)) {
    val t = rememberInfiniteTransition(label = "lamp")
    val f by t.animateFloat(1f, 1.25f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "flame")
    Canvas(modifier) {
        val s = size.width / 24f
        drawPath(Path().apply { moveTo(3 * s, 14 * s); cubicTo(5 * s, 19 * s, 19 * s, 19 * s, 21 * s, 14 * s); close() }, base)
        scale(1f / f * 1.1f, f, Offset(12 * s, 10.5f * s)) {
            drawPath(Path().apply { moveTo(12 * s, 3 * s); cubicTo(14.4f * s, 5.8f * s, 14.4f * s, 8.2f * s, 12 * s, 10.5f * s); cubicTo(9.6f * s, 8.2f * s, 9.6f * s, 5.8f * s, 12 * s, 3 * s); close() }, flame)
        }
    }
}

@Composable
private fun Divider(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val k = size.width / 120f
        val y = size.height / 2
        drawLine(color, Offset(4 * k, y), Offset(48 * k, y), 1 * k)
        drawLine(color, Offset(72 * k, y), Offset(116 * k, y), 1 * k)
        drawPath(Path().apply { moveTo(60 * k, y - 4 * k); lineTo(64 * k, y); lineTo(60 * k, y + 4 * k); lineTo(56 * k, y); close() }, color)
        drawCircle(color, 1.4f * k, Offset(52 * k, y)); drawCircle(color, 1.4f * k, Offset(68 * k, y))
    }
}

@Composable
private fun ReaderPill(text: String, on: Boolean, c: Ink, onClick: () -> Unit) {
    Text(
        text, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else c.ink, maxLines = 1,
        modifier = Modifier.clip(CircleShape).background(if (on) c.acc else c.leaf).border(1.dp, c.gold.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

// ───────────────────────── the leaf ─────────────────────────

private enum class LeafPart { TOP, MID, BOTTOM, WHOLE }

/**
 * One slice of the page, so a long text in a scrolling list still reads as one leaf with a gold
 * double border: the top slice draws the border's top and corners, the bottom slice its foot.
 * A slice draws its border beyond its own edges; the next slice paints over it.
 */
private fun Modifier.leaf(c: Ink, part: LeafPart): Modifier = this
    .drawBehind {
        val r = 8.dp.toPx()
        val top = part == LeafPart.TOP || part == LeafPart.WHOLE
        val bottom = part == LeafPart.BOTTOM || part == LeafPart.WHOLE
        clipRect(0f, if (top) 0f else -1f, size.width, size.height + if (bottom) 0f else 1f) {
            when {
                top && bottom -> drawRoundRect(c.leaf, cornerRadius = CornerRadius(r))
                top -> drawRoundRect(c.leaf, Offset.Zero, Size(size.width, size.height + r), CornerRadius(r))
                bottom -> drawRoundRect(c.leaf, Offset(0f, -r - 1f), Size(size.width, size.height + r + 1f), CornerRadius(r))
                else -> drawRect(c.leaf, Offset(0f, -1f), Size(size.width, size.height + 2f))
            }
        }
        fun frame(inset: Float, width: Float, alpha: Float, rad: Float) {
            val col = c.gold.copy(alpha = alpha)
            val st = Stroke(width)
            val l = inset; val rr = size.width - inset
            val t = if (top) inset + rad else -1f
            val btm = if (bottom) size.height - inset - rad else size.height + 1f
            drawLine(col, Offset(l, t), Offset(l, btm), width)
            drawLine(col, Offset(rr, t), Offset(rr, btm), width)
            val d = Size(2 * rad, 2 * rad)
            if (top) {
                drawLine(col, Offset(l + rad, inset), Offset(rr - rad, inset), width)
                drawArc(col, 180f, 90f, false, Offset(l, inset), d, style = st)
                drawArc(col, 270f, 90f, false, Offset(rr - 2 * rad, inset), d, style = st)
            }
            if (bottom) {
                val y = size.height - inset
                drawLine(col, Offset(l + rad, y), Offset(rr - rad, y), width)
                drawArc(col, 90f, 90f, false, Offset(l, y - 2 * rad), d, style = st)
                drawArc(col, 0f, 90f, false, Offset(rr - 2 * rad, y - 2 * rad), d, style = st)
            }
        }
        // Keep the overflow inside the slice's own band, apart from the border lines themselves.
        clipRect(0f, if (top) 0f else -1f, size.width, size.height + if (bottom) 0f else 1f) {
            frame(6.dp.toPx(), 1.5.dp.toPx(), 0.8f, 5.dp.toPx())
            frame(10.dp.toPx(), 0.8.dp.toPx(), 0.45f, 3.dp.toPx())
            val cn = 6.dp.toPx()
            if (top) { drawCircle(c.gold, 2.dp.toPx(), Offset(cn + 6.dp.toPx(), cn + 6.dp.toPx())); drawCircle(c.gold, 2.dp.toPx(), Offset(size.width - cn - 6.dp.toPx(), cn + 6.dp.toPx())) }
            if (bottom) { drawCircle(c.gold, 2.dp.toPx(), Offset(cn + 6.dp.toPx(), size.height - cn - 6.dp.toPx())); drawCircle(c.gold, 2.dp.toPx(), Offset(size.width - cn - 6.dp.toPx(), size.height - cn - 6.dp.toPx())) }
        }
    }

@Composable
private fun ChapterHead(title: String, c: Ink) {
    Column(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontFamily = TiroFamily, fontSize = 20.sp, color = c.acc, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 28.dp))
        Divider(c.gold, Modifier.padding(top = 4.dp).size(120.dp, 10.dp))
    }
}

// ───────────────────────── verses ─────────────────────────

private enum class VStyle { CHAUPAI, DOHA, SORTHA, VERSE, SHLOKA, SPEAKER, RUBRIC, PROSE }

private val SPEAKER = Regex("[ुउ]वाच|ऊचुः")
private val NUMBERED = Regex("[॥।]\\s*[०-९\\d]")
private val END_NUMBER = Regex("[॥।]{1,2}\\s*([०-९\\d]+)\\s*[॥।]{1,2}\\s*$")

private fun styleOf(v: Verse): VStyle {
    val tx = v.text.trim()
    val one = '\n' !in tx
    if (SPEAKER.containsMatchIn(tx) && tx.length < 44) return VStyle.SPEAKER
    if (one && tx.startsWith("॥") && tx.endsWith("॥")) return VStyle.RUBRIC
    if (one && tx.length < 34 && !NUMBERED.containsMatchIn(tx) && (v.kind == "prose" || v.kind == "shloka")) return VStyle.RUBRIC
    return when (v.kind) {
        "doha" -> VStyle.DOHA
        "sortha" -> VStyle.SORTHA
        "verse" -> VStyle.VERSE
        "shloka" -> VStyle.SHLOKA
        "prose" -> VStyle.PROSE
        else -> VStyle.CHAUPAI
    }
}

/** The verse's own number when the text ends with one (॥ १० ॥), else its place in the chapter. */
internal fun verseNumber(v: Verse): Int =
    END_NUMBER.find(v.text.trim())?.groupValues?.get(1)?.map { ch -> "०१२३४५६७८९".indexOf(ch).takeIf { it >= 0 } ?: (ch - '0') }
        ?.fold(0) { acc, d -> acc * 10 + d } ?: v.n

/** A verse on the leaf: tap it to focus it and unroll its meaning. */
@Composable
private fun VerseView(bookId: String, v: Verse, c: Ink, scale: Float, firstProse: Boolean, focused: Boolean, open: Boolean, onTap: () -> Unit) {
    val lang = appLanguage()
    val style = styleOf(v)
    val meaning = v.meaning
    when (style) {
        VStyle.SPEAKER -> Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val name = v.text.trim().replace(Regex("[॥।]+\\s*[०-९\\d]*\\s*[॥।]*\\s*$"), "").replace(Regex("[—–-]+\\s*$"), "")
            Text(
                name, fontFamily = TiroFamily, fontSize = (16 * scale).sp, color = c.acc,
                modifier = Modifier.clip(CircleShape).background(c.gold.copy(alpha = 0.16f)).padding(horizontal = 16.dp, vertical = 4.dp),
            )
            if (meaning != null && open) MeaningCard(bookId, meaning, c, scale, Modifier.padding(top = 6.dp))
        }
        VStyle.RUBRIC -> Text(
            "❖  ${v.text.trim()}  ❖", fontFamily = TiroFamily, fontSize = (15.5f * scale).sp, color = c.acc.copy(alpha = 0.9f),
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
        )
        else -> {
            val doha = style == VStyle.DOHA || style == VStyle.SORTHA
            val shape = RoundedCornerShape(12.dp)
            val glow by animateColorAsState(if (focused) c.acc.copy(alpha = 0.12f) else Color.Transparent, tween(350), label = "glow")
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(shape)
                    .then(
                        if (doha) Modifier.background(Brush.verticalGradient(listOf(c.gold.copy(alpha = 0.14f), Color.Transparent))).border(1.dp, c.gold.copy(alpha = 0.4f), shape)
                        else Modifier.background(Brush.horizontalGradient(0f to glow, 0.85f to Color.Transparent))
                            .drawBehind { if (focused) drawRect(c.acc, size = Size(3.dp.toPx(), size.height)) },
                    )
                    .clickable(interactionSource = null, indication = null, onClick = onTap)
                    .padding(start = if (doha) 10.dp else 8.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                horizontalAlignment = if (doha) Alignment.CenterHorizontally else Alignment.Start,
            ) {
                if (style == VStyle.PROSE) {
                    val text = v.text.trim()
                    val dropCap = firstProse && text.firstOrNull()?.let { it in 'अ'..'ह' } == true
                    Text(
                        buildAnnotatedString {
                            if (dropCap) {
                                withStyle(SpanStyle(fontSize = (34 * scale).sp, color = c.acc)) { append(text.take(1)) }
                                append(text.drop(1))
                            } else append(text)
                        },
                        fontFamily = TiroFamily, fontSize = (17.5f * scale).sp, lineHeight = (31 * scale).sp, color = c.ink,
                    )
                } else {
                    val kindKey = when (style) { VStyle.DOHA -> "doha"; VStyle.SORTHA -> "sortha"; VStyle.VERSE -> "verse"; VStyle.SHLOKA -> "shloka"; else -> "chaupai" }
                    if (doha) Text("❁ ❁ ❁", fontSize = 12.sp, letterSpacing = 6.sp, color = c.gold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Medal(num(verseNumber(v), lang), c)
                        Spacer(Modifier.width(8.dp))
                        Text(Tx.kinds[kindKey]?.pick(lang).orEmpty().uppercase(), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, color = c.gold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        v.text.trim(), fontFamily = TiroFamily,
                        fontSize = ((if (style == VStyle.SHLOKA || style == VStyle.VERSE) 17.5f else 19f) * scale).sp,
                        lineHeight = ((if (style == VStyle.SHLOKA) 33f else 34f) * scale).sp,
                        color = c.ink, textAlign = if (doha) TextAlign.Center else TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (meaning != null) {
                    AnimatedVisibility(open, enter = expandVertically(tween(450)) + fadeIn(tween(450))) {
                        MeaningCard(bookId, meaning, c, scale, Modifier.padding(top = 8.dp))
                    }
                    if (!open) Text(RdTx.tap.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = c.gold, modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
    }
}

/** The verse number in a small round medal with a gold rim. */
@Composable
private fun Medal(text: String, c: Ink) {
    Box(
        Modifier.size(26.dp).clip(CircleShape).background(c.acc).border(1.5.dp, c.gold, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontFamily = TiroFamily, fontSize = 12.sp, color = if (c === NIGHT) Color(0xFF2A1406) else Color.White) }
}

/** "Simple meaning", with a small diya: in the app's language when we have it, else in Hindi. */
@Composable
private fun MeaningCard(bookId: String, m: Localized, c: Ink, scale: Float, modifier: Modifier = Modifier) {
    val lang = appLanguage()
    val own = when (lang) { "mai" -> m.mai; "hi" -> m.hi; else -> m.en }
    val text = m.pick(lang)
    val label = if (own != null) RdTx.simple.pick(lang) else Tx.meaningInHindi.pick(lang).uppercase()
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.mean).border(1.dp, c.gold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Lamp(Modifier.size(20.dp), base = Saffron, flame = Color(0xFFF5A623))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.ExtraBold, color = c.gold)
            val names = bookId == "vishnu-sahasranama" && text.split(" — ").size > 2
            if (names) {
                // "(head) name — meaning; name — meaning" → one row per name.
                val head = Regex("^\\(([^)]*)\\)\\s*").find(text)?.groupValues?.get(1)
                if (head != null) Text(head, fontSize = 12.sp, color = c.meanInk.copy(alpha = 0.75f))
                text.replace(Regex("^\\([^)]*\\)\\s*"), "").trimEnd('।').split(Regex(";\\s*")).forEach { part ->
                    val bits = part.split(" — ", limit = 2)
                    Row(Modifier.padding(top = 3.dp)) {
                        Text(bits[0], fontFamily = TiroFamily, fontSize = (15.5f * scale).sp, color = c.acc, modifier = Modifier.width(110.dp))
                        Text(bits.getOrElse(1) { "" }, fontSize = (14 * scale).sp, lineHeight = (21 * scale).sp, color = c.meanInk)
                    }
                }
            } else {
                Text(text, fontSize = (14.5f * scale).sp, lineHeight = (23 * scale).sp, color = c.meanInk)
            }
        }
    }
}

// ───────────────────────── the dock ─────────────────────────

@Composable
private fun Dock(
    scale: Float, onScale: (Float) -> Unit,
    hasMeaning: Boolean, showMeaning: Boolean, onShowMeaning: (Boolean) -> Unit,
    night: Boolean, onNight: (Boolean) -> Unit,
    lang: String, modifier: Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .fillMaxWidth()
            .shadow(16.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xF22A1A0C), Color(0xF21A0F06))))
            .border(1.dp, Color(0x55D49A1E), shape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("अ", fontFamily = TiroFamily, fontSize = 13.sp, color = Color(0xFFFCEBD0))
        Slider(
            scale, onScale, valueRange = 0.8f..1.5f, modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            colors = SliderDefaults.colors(thumbColor = Color(0xFFFFB547), activeTrackColor = Color(0xFFFFB547), inactiveTrackColor = Color(0x40FFFFFF)),
        )
        Text("अ", fontFamily = TiroFamily, fontSize = 22.sp, color = Color(0xFFFCEBD0))
        Spacer(Modifier.width(8.dp))
        if (hasMeaning) {
            DockToggle(RdTx.meaning.pick(lang), showMeaning, { onShowMeaning(!showMeaning) }) { tint ->
                Lamp(Modifier.size(22.dp), base = tint, flame = tint)
            }
        }
        DockToggle(RdTx.night.pick(lang), night, { onNight(!night) }) { tint ->
            Canvas(Modifier.size(22.dp)) {
                val s = size.width / 24f
                drawPath(
                    Path().apply { moveTo(16 * s, 3 * s); cubicTo(9 * s, 3 * s, 4 * s, 9 * s, 5 * s, 15 * s); cubicTo(7 * s, 21 * s, 16 * s, 23 * s, 21 * s, 16 * s); cubicTo(15 * s, 17 * s, 11 * s, 9 * s, 16 * s, 3 * s); close() },
                    tint, style = Stroke(1.8f * s),
                )
            }
        }
    }
}

@Composable
private fun DockToggle(label: String, on: Boolean, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val tint = if (on) Color(0xFFFFC872) else Color(0xFFFCEBD0)
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) Color(0x2EFFB547) else Color.Transparent).clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        icon(tint)
        Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = tint)
    }
}

// ───────────────────────── paath complete ─────────────────────────

/** At the end: falling petals, a glowing diya and "paath complete"; in a long book, "done, next". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaathDone(book: Book, verses: Int, nav: ChapterNav?, c: Ink) {
    val lang = appLanguage()
    val t = rememberInfiniteTransition(label = "done")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(40000, easing = LinearEasing)), label = "rays")
    val breathe by t.animateFloat(1f, 1.08f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "breathe")
    val fall by t.animateFloat(0f, 1f, infiniteRepeatable(tween(5000, easing = LinearEasing)), label = "fall")
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier
            .padding(horizontal = 12.dp, vertical = 16.dp)
            .fillMaxWidth()
            .shadow(14.dp, shape, spotColor = Color(0xFF7A1206))
            .clip(shape)
            .background(Brush.radialGradient(0f to Color(0xFFFF9A3C), 0.45f to Color(0xFFE8361C), 1f to Color(0xFF7A1206)))
            .drawBehind {
                rotate(spin, Offset(size.width / 2, size.height * 0.35f)) {
                    val o = Offset(size.width / 2, size.height * 0.35f)
                    for (i in 0 until 20) {
                        val a = Math.toRadians(i * 18.0)
                        val b = Math.toRadians(i * 18.0 + 6)
                        val r = size.maxDimension
                        drawPath(
                            Path().apply { moveTo(o.x, o.y); lineTo(o.x + r * cos(a).toFloat(), o.y + r * sin(a).toFloat()); lineTo(o.x + r * cos(b).toFloat(), o.y + r * sin(b).toFloat()); close() },
                            Color.White.copy(alpha = 0.08f),
                        )
                    }
                }
                val cols = listOf(Color(0xFFFFD24D), Color(0xFFFF8A3D), Color(0xFFFFF3C4), Color(0xFFF05A7E), Color(0xFFFFB547))
                for (i in 0 until 14) {
                    val ph = (fall + i * 0.37f) % 1f
                    val x = size.width * ((i * 0.137f + 0.05f) % 1f) + (if (i % 2 == 0) 1 else -1) * ph * 24.dp.toPx()
                    val y = -20.dp.toPx() + ph * (size.height + 40.dp.toPx())
                    rotate(ph * 540f, Offset(x, y)) { drawOval(cols[i % 5], Offset(x - 5.dp.toPx(), y - 7.dp.toPx()), Size(10.dp.toPx(), 14.dp.toPx())) }
                }
            }
            .padding(vertical = 26.dp, horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(110.dp).graphicsLayer { scaleX = breathe; scaleY = breathe }
                    .background(Brush.radialGradient(0f to Color(0xFFFFE9A8), 0.6f to Color(0xFFFFB547), 0.72f to Color(0x00FFB547)), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Lamp(Modifier.size(56.dp), base = Color(0xFFC8321A), flame = Color(0xFFFFF7D6)) }
            Text(
                (if (nav?.next != null) RdTx.partDone else Tx.paathDone).pick(lang).replace(" 🙏", ""),
                fontFamily = TiroFamily, fontSize = 32.sp, lineHeight = 40.sp, color = Color.White, modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                if (nav != null) nav.title else "${book.title.pick(lang)} · ${num(verses, lang)} ${(if (book.id == "vishnu-sahasranama") Tx.shlokas else Tx.verses).pick(lang)}",
                fontSize = 13.sp, color = Color.White.copy(alpha = 0.95f), textAlign = TextAlign.Center,
            )
            if (nav != null) {
                Column(
                    Modifier.padding(top = 16.dp).clip(RoundedCornerShape(22.dp)).background(Color.White).clickable(onClick = nav.onDone).padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (nav.next != null) {
                        Text("${RdTx.doneNext.pick(lang)} · ${nav.next.first}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7A1206).copy(alpha = 0.7f), textAlign = TextAlign.Center)
                        Text("${nav.next.second}  ›", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFC8321A), textAlign = TextAlign.Center)
                    } else {
                        Text("🙏 ${RdTx.finish.pick(lang)}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFC8321A), textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
