package com.vidhilok.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.vidhilok.core.designsystem.TiroFamily
import com.vidhilok.core.designsystem.Vidhilok
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max

private val Night = Color(0xFF0F1E4A)
private val Gold = Color(0xFFE8C46A)
private val Leaf = Color(0xFF3E9A5A)
val Saffron = Color(0xFFF07B2B)
val SaffronDeep = Color(0xFFD25E17)

/** The first book of each day (Monday = 0) gives the day its god, colours and emblem. */
private fun dayBook(day: Int) = DAY_BOOKS[day].first()

// ───────────────────────── Home: the toran of days ─────────────────────────

/**
 * Home's top (design v7): the seven days hang from a toran (door garland); the chosen day swings
 * down and lights up in its god's colour. Below, that day's book floats in slowly turning rays
 * with water flowing at the foot, and its paath as small book chips. Swipe the panel to change day.
 */
@Composable
fun DayStage(books: List<BookSummary>, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    val lang = appLanguage()
    val today = LocalDate.now().dayOfWeek.value - 1
    var sel by rememberSaveable { mutableIntStateOf(today) }
    val byId = books.associateBy { it.id }
    val deity = lookOf(dayBook(sel)).deity
    val glow by animateColorAsState(deity.c1.copy(alpha = 0.6f), tween(500), label = "glow")
    val flow = rememberInfiniteTransition(label = "stage")
    val water by flow.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "water")
    val twinkle by flow.animateFloat(1f, 0.5f, infiniteRepeatable(tween(4000), RepeatMode.Reverse), label = "twinkle")

    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(Night, Color(0xFF1D4699), Color(0xFF1677A8))))
            .drawBehind {
                drawRect(Brush.radialGradient(listOf(glow, Color.Transparent), center = Offset(size.width * 0.22f, size.height * 0.72f), radius = size.width * 0.55f))
                listOf(0.10f to 0.30f, 0.35f to 0.12f, 0.82f to 0.18f, 0.60f to 0.40f).forEach { (x, y) ->
                    drawCircle(Color.White.copy(alpha = 0.6f * twinkle), 1.2.dp.toPx(), Offset(size.width * x, size.height * y))
                }
                // Ripples drifting along the foot.
                val gap = 60.dp.toPx()
                listOf(10.dp to 0.16f, 22.dp to 0.11f).forEachIndexed { row, (dy, a) ->
                    val y = size.height - dy.toPx()
                    val shift = (water * (if (row == 0) 1f else 0.7f) * gap) % gap
                    var x = -gap + shift + row * gap / 2
                    while (x < size.width + gap) {
                        drawOval(Color.White.copy(alpha = a), Offset(x, y - 2.dp.toPx()), Size(22.dp.toPx(), 4.dp.toPx()))
                        x += gap
                    }
                }
            },
    ) {
        Column {
            Toran(sel, today) { sel = it }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp)
                    .pointerInput(Unit) {
                        var dx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { dx = 0f },
                            onDragEnd = { if (abs(dx) > 60f) sel = (sel + if (dx < 0) 1 else -1).coerceIn(0, 6) },
                        ) { _, d -> dx += d }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FloatingBook(dayBook(sel)) { onOpen(dayBook(sel)) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        Tx.daysFull[sel].pick(lang) + " · " + (if (sel == today) Tx.todayPaath else Tx.dayPaath).pick(lang),
                        fontSize = 11.5.sp, color = Color.White.copy(alpha = 0.85f), maxLines = 1,
                    )
                    Text(Tx.gods[sel].pick(lang), fontFamily = TiroFamily, fontSize = 24.sp, lineHeight = 30.sp, color = Color.White, modifier = Modifier.padding(bottom = 6.dp))
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DAY_BOOKS[sel].mapNotNull { byId[it] }.forEach { b -> MiniBookChip(b.id, b.title.pick(lang)) { onOpen(b.id) } }
                    }
                }
            }
        }
    }
}

/** The garland: a gold cord with mango leaves, and a tab hanging for each day. */
@Composable
private fun Toran(selected: Int, today: Int, onSelect: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(86.dp)) {
        val w = maxWidth
        Canvas(Modifier.fillMaxWidth().height(32.dp)) {
            // The cord: y = y0 + 2·sag·t(1−t), lowest (y0 + sag/2) in the middle.
            val y0 = 6.dp.toPx()
            val sag = 24.dp.toPx()
            drawPath(Path().apply { moveTo(0f, y0); quadraticTo(size.width / 2, y0 + sag, size.width, y0) }, Gold, style = Stroke(2.dp.toPx()))
            for (i in 0 until 15) {
                val t = (i + 0.5f) / 15f
                val x = size.width * t
                val y = y0 + sag * 2 * t * (1 - t)
                drawPath(
                    Path().apply { moveTo(x, y); quadraticTo(x + 4.dp.toPx(), y + 6.dp.toPx(), x, y + 11.dp.toPx()); quadraticTo(x - 4.dp.toPx(), y + 6.dp.toPx(), x, y) },
                    Leaf.copy(alpha = 0.9f),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            for (j in 0 until 7) {
                val center = 8.dp + 20.dp + (w - 16.dp - 40.dp) * (j / 6f)
                val t = center / w
                val cordY = 6.dp + 24.dp * (2 * t * (1 - t))
                ToranTab(j, selected == j, today == j, Modifier.padding(top = cordY - 2.dp)) { onSelect(j) }
            }
        }
    }
}

@Composable
private fun ToranTab(day: Int, on: Boolean, isToday: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val lang = appLanguage()
    val look = lookOf(dayBook(day))
    val d = look.deity
    val swing = remember { Animatable(0f) }
    LaunchedEffect(on) {
        if (on) {
            swing.snapTo(14f)
            swing.animateTo(0f, spring(dampingRatio = 0.22f, stiffness = 90f))
        }
    }
    val drop by animateDpAsState(if (on) 6.dp else 0.dp, spring(dampingRatio = 0.45f), label = "drop")
    val grow by animateFloatAsState(if (on) 1.14f else 1f, spring(dampingRatio = 0.5f), label = "grow")
    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 7.dp, bottomEnd = 7.dp)
    Column(
        modifier
            .width(40.dp)
            .offset(y = drop)
            .graphicsLayer { rotationZ = swing.value; transformOrigin = TransformOrigin(0.5f, 0f) }
            .clickable(interactionSource = null, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.width(1.5.dp).height(10.dp).background(Gold))
        Box(contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .graphicsLayer { scaleX = grow; scaleY = grow; transformOrigin = TransformOrigin(0.5f, 0f) }
                    .then(if (on) Modifier.shadow(12.dp, shape, ambientColor = d.c1, spotColor = d.c1) else Modifier)
                    .clip(shape)
                    .background(if (on) Brush.verticalGradient(listOf(d.c1, d.c2)) else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f))))
                    .border(1.dp, if (on) Color.White else Color.White.copy(alpha = 0.28f), shape)
                    .width(40.dp)
                    .height(50.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                EmblemIcon(look.emblem, Color.White.copy(alpha = if (on) 1f else 0.85f), Modifier.size(17.dp), strokeWidth = 3f)
                Text(Tx.daysShort[day].pick(lang), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Clip)
            }
            if (isToday) {
                Text(
                    Tx.today.pick(lang), fontSize = 8.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                    modifier = Modifier.offset(y = (-6).dp).clip(CircleShape).background(Saffron).padding(horizontal = 5.dp),
                )
            }
        }
        Box(Modifier.padding(top = 2.dp).size(6.dp).clip(CircleShape).background(Gold.copy(alpha = 0.8f)))
    }
}

/** The day's book, bobbing gently in slowly turning rays; it changes with a soft rise. */
@Composable
private fun FloatingBook(id: String, onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "float")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(26000, easing = LinearEasing)), label = "spin")
    val bob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "bob")
    Box(Modifier.size(78.dp, 100.dp).clickable(interactionSource = null, indication = null, onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(130.dp).rotate(spin)) {
            val rays = Brush.radialGradient(0.2f to Color.White.copy(alpha = 0.14f), 0.68f to Color.Transparent, center = center, radius = size.minDimension / 2)
            for (i in 0 until 20) drawArc(rays, i * 18f, 6f, useCenter = true)
        }
        AnimatedContent(
            id,
            transitionSpec = { (fadeIn(tween(300)) + slideInVertically(tween(350)) { it / 5 }) togetherWith fadeOut(tween(200)) },
            label = "book",
        ) { book ->
            BookObject(
                book, 64.dp, 86.dp, elevation = 10.dp,
                modifier = Modifier.graphicsLayer { translationY = -5.dp.toPx() * bob; rotationZ = -1.5f * bob },
            )
        }
    }
}

/** A paath as a chip with a tiny book in front. */
@Composable
private fun MiniBookChip(id: String, title: String, onClick: () -> Unit) {
    val d = lookOf(id).deity
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.23f), shape)
            .clickable(onClick = onClick)
            .padding(start = 4.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(14.dp, 19.dp).clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 4.dp, bottomEnd = 4.dp))
                .background(Brush.linearGradient(listOf(d.c1, d.c2))),
        )
        Spacer(Modifier.width(6.dp))
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
    }
}

// ───────────────────────── the bookshelf ─────────────────────────

/** The light wall behind the shelves. */
@Composable
fun ShelfWall(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val dark = Vidhilok.palette.isDark
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(if (dark) listOf(Color(0xFF1D2238), Color(0xFF181C30)) else listOf(Color(0xFFEEF4FA), Color(0xFFE6EEF6))))
            .padding(bottom = 12.dp),
        content = content,
    )
}

/** One wooden shelf: up to four books standing on a plank, their names below. */
@Composable
fun Shelf(books: List<BookSummary>, started: (String) -> Boolean, onOpen: (String) -> Unit) {
    val lang = appLanguage()
    val p = Vidhilok.palette
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp).zIndex(1f), verticalAlignment = Alignment.Bottom) {
            repeat(4) { k ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                    books.getOrNull(k)?.let { b ->
                        BookObject(
                            b.id, 66.dp, 88.dp, ribbon = started(b.id), onShelf = true,
                            modifier = Modifier.clickable(interactionSource = null, indication = null) { onOpen(b.id) },
                        )
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .height(12.dp)
                .shadow(6.dp, RoundedCornerShape(3.dp), spotColor = Color(0xFF50280A))
                .clip(RoundedCornerShape(3.dp))
                .background(Brush.verticalGradient(0f to Color(0xFFD9A66B), 0.35f to Color(0xFFB77D45), 1f to Color(0xFF8E5A2C)))
                .drawBehind { drawRect(Color(0xFFF0C68E), size = Size(size.width, 2.dp.toPx())) },
        )
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp)) {
            repeat(4) { k ->
                Column(Modifier.weight(1f).padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    books.getOrNull(k)?.let { b ->
                        Text(b.title.pick(lang), fontSize = 11.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        Text(bookMeta(b, lang), fontSize = 10.sp, color = p.muted, maxLines = 1)
                    }
                }
            }
        }
    }
}

// ───────────────────────── continue reading ─────────────────────────

/** Where the reader stopped in a long book: a short line and how far through it is; null if not tracked. */
fun readingSpot(bookId: String, chapter: Int, lang: String): Pair<String, Float>? = when {
    bookId == DURGA && chapter in DURGA_ADHYAYS -> "${Tx.chapter.pick(lang)} ${num(chapter - DURGA_ADHYAYS.first + 1, lang)}" to (chapter - DURGA_ADHYAYS.first) / 13f
    bookId == SUNDARKAND && chapter in SUNDAR_DOHAS -> "${Tx.kinds.getValue("doha").pick(lang)} ${num(chapter - SUNDAR_DOHAS.first + 1, lang)}" to (chapter - SUNDAR_DOHAS.first) / 60f
    else -> null
}

/** "Continue": the last book opened, and where in it. */
@Composable
fun ResumeCard(book: BookSummary, chapter: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val lang = appLanguage()
    val p = Vidhilok.palette
    val spot = readingSpot(book.id, chapter, lang)
    Surface(
        modifier.fillMaxWidth().shadow(10.dp, RoundedCornerShape(18.dp), spotColor = Night.copy(alpha = 0.25f)).clip(RoundedCornerShape(18.dp)).clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        color = p.paper,
    ) {
        Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            BookObject(book.id, 30.dp, 40.dp, elevation = 3.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(Tx.resume.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = p.muted)
                Text(book.title.pick(lang) + (spot?.let { " · " + it.first } ?: ""), style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1)
                if (spot != null) {
                    Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(4.dp).clip(CircleShape).background(p.akash.tint)) {
                        Box(
                            Modifier.fillMaxWidth(max(0.04f, spot.second)).height(4.dp).clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(Color(0xFF0E97A3), Color(0xFF2F7FD0)))),
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            PageTurnIcon(Saffron)
        }
    }
}

// ───────────────────────── sections and services ─────────────────────────

/** Section title with an optional link on the right. */
@Composable
fun SectionRow(title: String, link: String? = null, onLink: () -> Unit = {}) {
    val p = Vidhilok.palette
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.ink, modifier = Modifier.weight(1f))
        if (link != null) Text(link, style = MaterialTheme.typography.labelLarge, color = p.akash.deep, modifier = Modifier.clip(CircleShape).clickable(onClick = onLink).padding(4.dp))
    }
}

/** The main service: book a Panditji at home. */
@Composable
fun MainServiceCard(title: String, line: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val lang = appLanguage()
    Box(
        modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(22.dp), spotColor = SaffronDeep)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFE8641C), Color(0xFFF39A3C))))
            .clickable(onClick = onClick),
    ) {
        EmblemIcon(Emblem.KALASH, Color.White.copy(alpha = 0.85f), Modifier.size(96.dp).align(Alignment.CenterEnd).padding(end = 8.dp), strokeWidth = 1.6f)
        Column(Modifier.padding(14.dp).fillMaxWidth(0.72f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(line, fontSize = 12.sp, lineHeight = 16.sp, color = Color.White.copy(alpha = 0.95f), modifier = Modifier.padding(top = 2.dp))
            Text(
                Tx.choosePuja.pick(lang),
                fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = SaffronDeep,
                modifier = Modifier.padding(top = 10.dp).clip(CircleShape).background(Color.White).padding(horizontal = 13.dp, vertical = 6.dp),
            )
        }
    }
}

/** A smaller service card: icon, title, one line, an optional badge. */
@Composable
fun SmallServiceCard(title: String, line: String, emblem: Emblem, tint: Color, deep: Color, badge: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = Vidhilok.palette
    Surface(
        modifier.shadow(5.dp, RoundedCornerShape(20.dp), spotColor = Night.copy(alpha = 0.2f)).clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = p.paper,
        border = BorderStroke(1.dp, p.line),
    ) {
        Box(Modifier.padding(12.dp)) {
            Column {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(tint), contentAlignment = Alignment.Center) {
                    EmblemIcon(emblem, deep, Modifier.size(24.dp), strokeWidth = 2.6f)
                }
                Text(title, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(top = 8.dp), maxLines = 1)
                Text(line, style = MaterialTheme.typography.bodySmall, color = p.muted, maxLines = 2)
            }
            if (badge != null) {
                Text(
                    badge, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = deep,
                    modifier = Modifier.align(Alignment.TopEnd).clip(CircleShape).background(tint).padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}
