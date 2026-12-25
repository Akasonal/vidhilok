package com.vidhilok.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.TiroFamily
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/*
 * Granthalaya (design granth-v4): the stage with its books, the deities, the book in hand, the
 * wooden case and "My reading".
 */

internal val GPage = Color(0xFFF6F2EB)
internal val GInk = Color(0xFF2B1B14)
internal val GQuiet = Color(0xFF6B574B)
private val GRust = Color(0xFF5C1F0E)

@Composable
internal fun GranthHome(
    books: List<BookSummary>, lang: String, lastChapterOf: (String) -> Int, started: (String) -> Boolean,
    onOpen: (String) -> Unit, onOpenMithila: () -> Unit, onSearch: () -> Unit, onDeity: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val still = remember { stillPhone(ctx) }
    val today = remember { LocalDate.now() }
    val history = remember { GranthHistory.get(ctx) }
    Column(Modifier.fillMaxSize().background(GPage).verticalScroll(rememberScrollState())) {
        if (books.isNotEmpty()) GranthStage(stageOrder(books), bookOfDay(books, today), today, lang, still, onOpen, onSearch)
        GHead(GTx.choose.pick(lang), Modifier.padding(top = 26.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GDEITIES.filter { d -> d.books.any { id -> books.any { it.id == id } } }.forEach { DeityTile(it, lang) { onDeity(it.id) } }
        }
        inHand(books, lastChapterOf, started, history, ReaderPrefs.get(ctx))?.let { (book, progress) ->
            ContinueCard(book, progress, lang) { onOpen(book.id) }
        }
        GHead(GTx.all.pick(lang), Modifier.padding(top = 26.dp))
        WoodenCase(shelvesOf(books), lang, onOpen)
        MithilaEntry(onOpenMithila, Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp))
        MyReading(history.week(today), books, lang, still)
        Spacer(Modifier.height(26.dp))
    }
}

/** The book to go on with: the one read last among those begun and not finished. */
internal fun inHand(
    books: List<BookSummary>, lastChapterOf: (String) -> Int, started: (String) -> Boolean, history: GranthHistory, prefs: ReaderPrefs,
): Pair<BookSummary, GProgress>? = books
    .map { it to granthProgress(it.id, lastChapterOf(it.id)) }
    .filter { (b, p) -> !p.complete && (p.chapter != null || prefs.place(b.id) != null || (p.total != null && started(b.id))) }
    .maxWithOrNull(compareBy<Pair<BookSummary, GProgress>>({ history.lastRead(it.first.id) }, { it.second.chapter ?: 0 }))

@Composable
private fun GHead(text: String, modifier: Modifier) =
    Text(text, fontFamily = TiroFamily, fontSize = 21.sp, lineHeight = 28.sp, color = GInk, modifier = modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp).semantics { heading() })

// ───────────────────────── the stage ─────────────────────────

private val spinEase = CubicBezierEasing(.2f, .8f, .2f, 1f)

@Composable
private fun GranthStage(books: List<BookSummary>, dayBook: String?, today: LocalDate, lang: String, still: Boolean, onOpen: (String) -> Unit, onSearch: () -> Unit) {
    val n = books.size
    val scope = rememberCoroutineScope()
    var kept by rememberSaveable(n) { mutableIntStateOf(books.indexOfFirst { it.id == dayBook }.coerceAtLeast(0)) }
    val pos = remember(n) { Animatable(kept.toFloat()) }
    val at by remember(n) { derivedStateOf { ringIndex(pos.value, n) } }
    LaunchedEffect(at) { kept = at }
    val book = books[at]
    val look = granthOf(book.id)
    val color by animateColorAsState(look.color, tween(if (still) 0 else 450), label = "stage")
    fun spin(to: Float) { scope.launch { if (still) pos.snapTo(to) else pos.animateTo(to, tween(550, easing = spinEase)) } }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(Modifier.fillMaxWidth().height(354.dp + top).background(Color(0xFFE9BD85)).clip(RoundedCornerShape(0.dp))) {
        rememberArt(R.drawable.granth_stage, GranthArt.WIDE, 360.dp)?.let {
            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter)
        }
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, top.toPx() + 160.dp.toPx())
            drawCircle(Brush.radialGradient(0f to Color(0xFFFFF3C8).copy(alpha = .7f), .42f to color.copy(alpha = .26f), .8f to Color.Transparent, center = c, radius = 190.dp.toPx()), 190.dp.toPx(), c)
            drawRect(Brush.verticalGradient(listOf(GPage.copy(alpha = 0f), GPage), size.height - 46.dp.toPx(), size.height), Offset(0f, size.height - 46.dp.toPx()), Size(size.width, 46.dp.toPx()))
        }
        val breath = if (still) null else rememberInfiniteTransition(label = "breath").animateFloat(0f, 1f, infiniteRepeatable(tween(2250, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")
        Box(
            Modifier.fillMaxSize().pointerInput(n, still) {
                var to = 0f
                detectHorizontalDragGestures(
                    onDragStart = { to = pos.value },
                    onDragEnd = { spin(to.roundToInt().toFloat()) }, onDragCancel = { spin(pos.value.roundToInt().toFloat()) },
                ) { change, dx ->
                    change.consume(); to -= dx / 48.dp.toPx()
                    val v = to
                    scope.launch { pos.snapTo(v) }
                }
            },
        ) {
            books.forEachIndexed { i, b ->
                // Only the five books near the middle are there at all.
                val near by remember(i, n) { derivedStateOf { abs(ringGap(i, pos.value, n)) < 2.6f } }
                if (near) key(b.id) {
                    val order by remember(i, n) { derivedStateOf { -abs(ringGap(i, pos.value, n)).roundToInt() } }
                    val title = b.title.pick(lang)
                    Box(
                        Modifier.align(Alignment.BottomCenter).zIndex(order.toFloat()).padding(bottom = 71.dp).graphicsLayer {
                            val d = ringGap(i, pos.value, n); val side = d.coerceIn(-1f, 1f); val far = abs(d)
                            val z = abs(side) * 70f + 42f * far
                            val s = 820f / (820f + z)
                            scaleX = s; scaleY = s
                            translationX = (side * 78f + 30f * d) * density * s
                            translationY = if (far < .5f) -4.dp.toPx() * (breath?.value ?: 0f) else 0f
                            rotationY = -9f * (1 - abs(side)) - 48f * side
                            cameraDistance = 11f * density
                            alpha = ((2.6f - far) / .5f).coerceIn(0f, 1f)
                        }.bookTap(if (i == at) "$title. ${GTx.open.pick(lang)}" else title) {
                            val d = ringGap(i, pos.value, n)
                            if (abs(d) < .5f) onOpen(b.id) else spin((pos.value + d).roundToInt().toFloat())
                        },
                    ) {
                        // The pages' edge on the side that is turned to us.
                        Canvas(Modifier.size(142.dp, 199.dp)) {
                            val d = ringGap(i, pos.value, n)
                            drawOval(Brush.radialGradient(listOf(Color(0xB02A0F05), Color.Transparent), Offset(size.width / 2, size.height), size.width * .56f), Offset(-6.dp.toPx(), size.height - 7.dp.toPx()), Size(size.width + 12.dp.toPx(), 14.dp.toPx()))
                            val w = (3 + 7 * d.coerceIn(0f, 1f)).dp.toPx()
                            val right = size.width - 1.dp.toPx()
                            drawRect(Color(0xFFEAD9B4), Offset(right, 3.dp.toPx()), Size(w, size.height - 6.dp.toPx()))
                            var x = right + 1.5.dp.toPx()
                            while (x < right + w) { drawLine(Color(0xFFCDB483), Offset(x, 3.dp.toPx()), Offset(x, size.height - 3.dp.toPx()), 1f); x += 2.dp.toPx() }
                        }
                        GranthCover(
                            b.id, 142.dp,
                            Modifier.size(142.dp, 199.dp).drawWithContent {
                                drawContent()
                                drawRect(Color.Black.copy(alpha = (.1f * abs(ringGap(i, pos.value, n))).coerceIn(0f, .3f)))
                            },
                        )
                    }
                }
            }
        }
        Row(Modifier.padding(top = top + 10.dp, start = 14.dp, end = 14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                GTx.title.pick(lang), fontFamily = TiroFamily, fontSize = 21.sp, lineHeight = 28.sp, color = GRust,
                modifier = Modifier.clip(CircleShape).background(Color(0xF2FFFAF0)).padding(horizontal = 16.dp, vertical = 6.dp).semantics { heading() },
            )
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xF2FFFAF0)).clickable(role = Role.Button, onClick = onSearch).semantics { contentDescription = GTx.search.pick(lang) }, contentAlignment = Alignment.Center) {
                LineIconView(LineIcon.SEARCH, GRust, Modifier.size(22.dp), strokeWidth = 2f)
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val small = if (book.id == dayBook) GTx.today(today.dayOfWeek.value - 1, lang) else deityOf(book.id)?.name?.pick(lang)
        if (small != null) Text(small, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = color, textAlign = TextAlign.Center)
        Text(book.title.pick(lang), fontFamily = TiroFamily, fontSize = 25.sp, lineHeight = 33.sp, color = GInk, textAlign = TextAlign.Center)
        Text(listOfNotNull(look.line?.pick(lang), look.facts.firstOrNull()?.pick(lang) ?: bookMeta(book, lang)).joinToString(" · "), fontSize = 14.5.sp, lineHeight = 20.sp, color = GQuiet, textAlign = TextAlign.Center)
        GButton(GTx.open.pick(lang), color, Modifier.padding(top = 12.dp)) { onOpen(book.id) }
    }
}

/** The one full-width button of a page. */
@Composable
internal fun GButton(text: String, color: Color, modifier: Modifier = Modifier, ink: Color = Color.White, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 50.dp).clip(RoundedCornerShape(16.dp)).background(color).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = ink, textAlign = TextAlign.Center) }
}

// ───────────────────────── deities ─────────────────────────

@Composable
private fun DeityTile(d: GDeity, lang: String, onClick: () -> Unit) {
    val img = rememberArt(granthOf(d.picture).god, GranthArt.GOD, 96.dp)
    Column(Modifier.width(80.dp).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 2.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val arch = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
        Box(Modifier.size(76.dp, 82.dp).clip(arch).background(Brush.verticalGradient(listOf(Color(0xFFE9C36B), Color(0xFFB27A24)))).padding(3.dp)) {
            val inner = RoundedCornerShape(topStart = 35.dp, topEnd = 35.dp, bottomStart = 9.dp, bottomEnd = 9.dp)
            Box(Modifier.fillMaxSize().clip(inner).background(granthOf(d.picture).color)) {
                if (img != null) Image(img, null, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.1f; scaleY = 1.1f }, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
                Box(Modifier.fillMaxSize().border(2.dp, Color(0xFFFFF6DF), inner))
            }
        }
        Text(d.name.pick(lang), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = GInk, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 5.dp))
    }
}

// ───────────────────────── the book in hand ─────────────────────────

@Composable
private fun ContinueCard(book: BookSummary, p: GProgress, lang: String, onClick: () -> Unit) {
    val color = granthOf(book.id).color
    val shape = RoundedCornerShape(18.dp)
    val head = p.chapter?.let { GTx.fromChapter(it, book.id == SUNDARKAND, lang) } ?: GTx.goOn.pick(lang)
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp).fillMaxWidth().shadow(6.dp, shape, spotColor = Color(0x883B1A45)).clip(shape).background(Color.White)
            .bookTap("$head, ${book.title.pick(lang)}", onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            GranthCover(book.id, 50.dp, Modifier.size(50.dp, 70.dp))
            Canvas(Modifier.align(Alignment.TopEnd).padding(end = 7.dp).size(9.dp, 26.dp)) {
                drawPath(Path().apply { lineTo(size.width, 0f); lineTo(size.width, size.height); lineTo(size.width / 2, size.height * .78f); lineTo(0f, size.height); close() }, Color(0xFFE23B2E))
            }
        }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(head, fontSize = 15.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = GInk)
            Text(listOfNotNull(book.title.pick(lang), p.total?.let { GTx.doneOf(p.done, it, lang) }).joinToString(" · "), fontSize = 13.sp, lineHeight = 18.sp, color = GQuiet)
            if (p.total != null) Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(5.dp).clip(CircleShape).background(Color(0xFFEFE4D4))) {
                Box(Modifier.fillMaxWidth(p.done / p.total.toFloat()).fillMaxHeight().clip(CircleShape).background(color))
            }
        }
        Text("›", fontSize = 24.sp, color = GQuiet, modifier = Modifier.padding(start = 10.dp))
    }
}

// ───────────────────────── the wooden case ─────────────────────────

@Composable
private fun WoodenCase(shelves: List<GShelf>, lang: String, onOpen: (String) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val wood = rememberArt(R.drawable.granth_shelf, GranthArt.WIDE, 340.dp)
    Column(Modifier.padding(horizontal = 12.dp).fillMaxWidth().shadow(10.dp, shape, spotColor = Color(0xFF3B1A0A)).clip(shape).background(Color(0xFFA9692F)).padding(3.dp).clip(RoundedCornerShape(11.dp))) {
        shelves.forEach { shelf ->
            Box(Modifier.fillMaxWidth().height(178.dp).background(Color(0xFFD9A566))) {
                if (wood != null) Image(wood, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                Row(Modifier.align(Alignment.BottomStart).horizontalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                    shelf.books.forEach { b ->
                        Box(Modifier.bookTap(b.title.pick(lang)) { onOpen(b.id) }) {
                            GranthCover(b.id, 74.dp, Modifier.shadow(5.dp, GranthCoverShape, spotColor = Color(0xFF2A0F05)).size(74.dp, 104.dp))
                        }
                    }
                }
                Text(
                    shelf.name.pick(lang), fontFamily = TiroFamily, fontSize = 14.sp, lineHeight = 19.sp, color = GRust,
                    modifier = Modifier.padding(start = 12.dp, top = 12.dp).clip(CircleShape).background(Color(0xE8FFF3DC)).padding(horizontal = 11.dp, vertical = 3.dp).semantics { heading() },
                )
            }
        }
    }
}

// ───────────────────────── my reading ─────────────────────────

@Composable
private fun MyReading(week: List<DayRead>, books: List<BookSummary>, lang: String, still: Boolean) {
    val shape = RoundedCornerShape(20.dp)
    val any = week.any { it.lit }
    var sel by rememberSaveable { mutableIntStateOf(6) }
    val minutes = week.sumOf { it.minutes }
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp).fillMaxWidth().shadow(5.dp, shape, spotColor = Color(0x883B1A0A)).clip(shape).background(Color(0xFFFFFAEF)).border(1.dp, Color(0xFFEAD9B8), shape).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(GTx.my.pick(lang), fontFamily = TiroFamily, fontSize = 21.sp, lineHeight = 28.sp, color = GInk, modifier = Modifier.weight(1f).semantics { heading() })
            Text(GTx.week.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = GQuiet)
        }
        Text(if (any) GTx.gave(minutes, lang) else GTx.none.pick(lang), fontSize = 14.5.sp, lineHeight = 21.sp, color = GQuiet, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp))
        val flick = if (still) null else rememberInfiniteTransition(label = "flick").animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "f")
        Row(Modifier.fillMaxWidth()) {
            week.forEachIndexed { i, d ->
                val name = Tx.daysShort[d.date.dayOfWeek.value - 1].pick(lang)
                val full = Tx.daysFull[d.date.dayOfWeek.value - 1].pick(lang)
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (sel == i) Color(0xFFF6E6C5) else Color.Transparent).clickable(role = Role.Tab) { sel = i }
                        .semantics { selected = sel == i; contentDescription = "$full, ${num(d.minutes, lang)} ${Tx.minutes.pick(lang)}" }.padding(bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Canvas(Modifier.size(40.dp, 78.dp)) { weekDiya(d.minutes, if (d.lit) flick?.value ?: 0f else 0f, i) }
                    Text(name, fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = if (sel == i) GRust else GQuiet, maxLines = 1)
                }
            }
        }
        if (!any) {
            Text(GTx.kept.pick(lang), fontSize = 12.5.sp, lineHeight = 17.sp, color = GQuiet, modifier = Modifier.padding(top = 8.dp))
            return@Column
        }
        val day = week[sel.coerceIn(0, 6)]
        Row(Modifier.padding(top = 10.dp).fillMaxWidth().heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically) {
            val id = day.book
            if (id == null) Text(GTx.rest.pick(lang), fontSize = 14.sp, lineHeight = 20.sp, color = GQuiet)
            else {
                GranthCover(id, 40.dp, Modifier.size(40.dp, 56.dp))
                Column(Modifier.padding(start = 12.dp)) {
                    Text("${Tx.daysFull[day.date.dayOfWeek.value - 1].pick(lang)}: ${num(day.minutes, lang)} ${Tx.minutes.pick(lang)}", fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = GInk)
                    val longest = week.count { it.lit } > 1 && week.maxOf { it.seconds } == day.seconds
                    Text(listOfNotNull(books.firstOrNull { it.id == id }?.title?.pick(lang), GTx.longest.pick(lang).takeIf { longest }).joinToString(" · "), fontSize = 13.5.sp, lineHeight = 18.sp, color = GQuiet)
                }
            }
        }
        Box(Modifier.padding(vertical = 10.dp).fillMaxWidth().height(1.dp).background(Color(0xFFEAD9B8)))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                week.sumOf { it.verses } to GTx.versesRead,
                week.flatMap { d -> d.books.filter { it.value.verses > 0 || it.value.seconds >= 20 }.keys }.toSet().size to GTx.granths,
                week.count { it.lit } to GTx.lit,
            ).forEach { (n, what) ->
                Column(Modifier.weight(1f)) {
                    Text(num(n, lang), fontFamily = TiroFamily, fontSize = 25.sp, lineHeight = 31.sp, color = Color(0xFF97391F))
                    Text(what.pick(lang), fontSize = 13.sp, lineHeight = 17.sp, color = GQuiet)
                }
            }
        }
    }
}

/** How tall a day's flame stands, in the design's units. */
internal fun flameHeight(minutes: Int): Float = if (minutes <= 0) 0f else 14f + minOf(1f, minutes / 26f) * 38f

/** A clay lamp, 40 × 78; its flame grows with the minutes read, and it stays dark on a day of rest. */
private fun DrawScope.weekDiya(minutes: Int, flick: Float, i: Int) {
    val u = size.width / 40f
    val h = flameHeight(minutes) * u * (1f + .06f * flick * (if (i % 2 == 0) 1 else -1))
    val base = Offset(20 * u, 61 * u)
    if (h > 0f) {
        drawCircle(Brush.radialGradient(listOf(Color(0x66FFC46B), Color.Transparent), Offset(base.x, base.y - h / 2), h * .8f + 6 * u), h * .8f + 6 * u, Offset(base.x, base.y - h / 2))
        fun flame(k: Float, color: Color) = drawPath(
            Path().apply {
                val t = h * k; val w = (4f + h / u * .13f) * u * k
                moveTo(base.x, base.y - t); cubicTo(base.x + w * .7f, base.y - t * .62f, base.x + w * 1.2f, base.y - t * .3f, base.x, base.y)
                cubicTo(base.x - w * 1.2f, base.y - t * .3f, base.x - w * .7f, base.y - t * .62f, base.x, base.y - t); close()
            }, color,
        )
        flame(1f, Color(0xFFF29A2E)); flame(.6f, Color(0xFFFFE9A8))
    }
    val lit = h > 0f
    drawLine(Color(0xFF5A3A22), Offset(base.x, base.y - 3 * u), Offset(base.x, base.y + 3 * u), 1.6f * u)
    drawPath(
        Path().apply { moveTo(5 * u, 62 * u); quadraticTo(20 * u, 67 * u, 35 * u, 62 * u); quadraticTo(33 * u, 75 * u, 20 * u, 75.5f * u); quadraticTo(7 * u, 75 * u, 5 * u, 62 * u); close() },
        if (lit) Color(0xFFB8602C) else Color(0xFFD3B99A),
    )
    drawOval(if (lit) Color(0xFF7A3A18) else Color(0xFFB89A7C), Offset(6 * u, 59.6f * u), Size(28 * u, 5 * u), style = Stroke(1.2f * u))
}
