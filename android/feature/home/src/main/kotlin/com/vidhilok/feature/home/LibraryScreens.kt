package com.vidhilok.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.vidhilok.core.designsystem.AripanRule
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.SecondaryButton
import com.vidhilok.core.designsystem.TiroFamily
import com.vidhilok.core.designsystem.Vidhilok
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

// ───────────────────────── Library tab ─────────────────────────

/** Library books in the designed order (Mithila collection books live on the Mithila page). */
private fun generalBooks(all: List<BookSummary>): List<BookSummary> =
    all.filter { !it.mithila }.sortedBy { BOOK_ORDER.indexOf(it.id).let { i -> if (i < 0) 99 else i } }

@Composable
fun LibraryTab(state: Load<List<BookSummary>>, onLoad: () -> Unit, onOpen: (String) -> Unit, onOpenMithila: () -> Unit) {
    LaunchedEffect(Unit) { onLoad() }
    val lang = appLanguage()
    val p = Vidhilok.palette
    var cat by rememberSaveable { mutableIntStateOf(0) }
    LazyColumn(Modifier.fillMaxSize().background(p.ivory), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFF3E3), p.ivory)))
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp),
            ) {
                Text(Tx.title.pick(lang), style = MaterialTheme.typography.headlineMedium, color = p.ink)
                Text(todayText(), style = MaterialTheme.typography.bodyMedium, color = p.muted)
            }
        }
        when (state) {
            Load.Loading -> item { Note(stringResource(R.string.please_wait)) }
            Load.NoNetwork, Load.Error -> item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Note(stringResource(if (state == Load.NoNetwork) R.string.no_network_body else R.string.error_body))
                    SecondaryButton(stringResource(R.string.retry), onClick = onLoad)
                }
            }
            is Load.Ready -> {
                val books = generalBooks(state.value)
                item { SecHead(Tx.forToday.pick(lang), Tx.swipe.pick(lang)) }
                item { TodayPaath(state.value, onOpen, dial = true) }
                item { SecHead(Tx.all.pick(lang)) }
                item {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Tx.cats.forEachIndexed { j, c -> Pill(c.pick(lang), cat == j) { cat = j } }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                val shown = books.filter { cat == 0 || lookOf(it.id).cat == cat }
                shown.chunked(2).forEach { pair ->
                    item(key = "row_" + pair.first().id) {
                        Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { BookTile(it, lang, onOpen, Modifier.weight(1f)) }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                item { MithilaEntry(onOpenMithila, Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp)) }
            }
        }
    }
}

@Composable
private fun SecHead(title: String, note: String? = null) {
    val p = Vidhilok.palette
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f))
        if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = p.muted)
    }
}

/** Gradient square with the book's emblem. */
@Composable
fun BookArt(id: String, modifier: Modifier, corner: Int = 18) {
    val look = lookOf(id)
    Box(
        modifier.clip(RoundedCornerShape(corner.dp)).background(Brush.linearGradient(listOf(look.c1, look.c2))),
        contentAlignment = Alignment.Center,
    ) {
        EmblemIcon(look.emblem, Color.White, Modifier.fillMaxSize(0.5f))
    }
}

@Composable
private fun BookTile(b: BookSummary, lang: String, onOpen: (String) -> Unit, modifier: Modifier) {
    val p = Vidhilok.palette
    Surface(
        modifier.clip(RoundedCornerShape(22.dp)).clickable { onOpen(b.id) },
        shape = RoundedCornerShape(22.dp),
        color = p.paper,
        border = BorderStroke(1.dp, p.line),
    ) {
        Column {
            BookArt(b.id, Modifier.fillMaxWidth().aspectRatio(1.35f), corner = 0)
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(b.title.pick(lang), style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 2)
                Text(bookMeta(b, lang), style = MaterialTheme.typography.bodySmall, color = p.muted, maxLines = 1)
            }
        }
    }
}

/** Today's god and the paath for the day. [dial]: the turning weekday dial; else a compact card for Home. */
@Composable
fun TodayPaath(books: List<BookSummary>, onOpen: (String) -> Unit, dial: Boolean, modifier: Modifier = Modifier) {
    val lang = appLanguage()
    val p = Vidhilok.palette
    val today = LocalDate.now().dayOfWeek.value - 1
    var sel by rememberSaveable { mutableIntStateOf(today) }
    val byId = books.associateBy { it.id }
    Column(modifier) {
        if (dial) WeekdayDial(selected = sel, today = today, onSelect = { sel = it })
        Surface(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = p.paper,
            border = BorderStroke(1.dp, p.line),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(DAY_COLORS[sel]))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${Tx.daysFull[sel].pick(lang)} · ${Tx.gods[sel].pick(lang)}", style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Text((if (sel == today) Tx.todayPaath else Tx.dayPaath).pick(lang), style = MaterialTheme.typography.bodySmall, color = p.muted)
                    }
                }
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DAY_BOOKS[sel].mapNotNull { byId[it] }.forEach { b ->
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(lookOf(b.id).accent)
                                .clickable { onOpen(b.id) }
                                .padding(start = 12.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("▶", fontSize = 11.sp, color = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text(b.title.pick(lang), style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

/** Entry to the Mithila page: a small festival wheel, and the next festival. */
@Composable
fun MithilaEntry(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val lang = appLanguage()
    val p = Vidhilok.palette
    val now = approxMonthIndex(LocalDate.now())
    val next = (1..12).map { (now + it) % 12 }.first { MONTHS[it].festivals.isNotEmpty() }
    Surface(
        modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClick = onOpen),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFFFFF4EC),
        border = BorderStroke(1.dp, Color(0xFFF3D5C4)),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            MiniWheel(now, Modifier.size(52.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(Tx.mithila.pick(lang), style = MaterialTheme.typography.titleMedium, color = Color(0xFFB8322A))
                Text(
                    "${Tx.nextFestival.pick(lang)}: ${MONTHS[next].festivals.first().title.pick(lang)} · ${MONTHS[next].name.pick(lang)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.muted,
                )
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = p.muted)
        }
    }
}

/** The twelve months as a little ring, the current one raised. */
@Composable
fun MiniWheel(now: Int, modifier: Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2
        for (j in 0 until 12) {
            val start = (j - now) * 30f - 90f - 15f
            val ritu = RITUS[MONTHS[j].ritu]
            val outer = if (j == now) r else r * 0.86f
            drawArc(
                if (j == now) ritu.strong else ritu.tint, start + 1f, 28f, useCenter = true,
                topLeft = Offset(c.x - outer, c.y - outer), size = androidx.compose.ui.geometry.Size(2 * outer, 2 * outer),
            )
        }
        drawCircle(Color.White, r * 0.32f, c)
        drawCircle(Color(0xFFB8322A), r * 0.32f, c, style = Stroke(1.5.dp.toPx()))
        drawCircle(Color(0xFFB8322A), r * 0.1f, c)
    }
}

// ───────────────────────── Reader ─────────────────────────

/**
 * A book: small books on one page; long ones (more than 80 verses) on one page with the पाठ-माला
 * to jump anywhere; Durga Saptashati as a book home with the Navratri plan and one chapter at a time.
 * [showMeaning] is one app-wide choice kept by the caller, so it holds for every book and page.
 */
@Composable
fun BookScreen(
    state: Load<Book>,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    showMeaning: Boolean = true,
    onShowMeaningChange: (Boolean) -> Unit = {},
    lastChapter: Int = -1,
    onChapterOpened: (Int) -> Unit = {},
) {
    val p = Vidhilok.palette
    val book = (state as? Load.Ready)?.value
    if (book == null) {
        Column(Modifier.fillMaxSize().background(p.ivory)) {
            BookHeader(null, null, onBack)
            if (state == Load.Loading) {
                Note(stringResource(R.string.please_wait))
            } else {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Note(stringResource(if (state == Load.NoNetwork) R.string.no_network_body else R.string.error_body))
                    SecondaryButton(stringResource(R.string.retry), onClick = onRetry)
                }
            }
        }
        return
    }
    val verseCount = book.chapters.sumOf { it.verses.size }
    val layout = layoutOf(book.id, verseCount).let { if (it == Layout.CHAPTERS && book.chapters.size < 24) Layout.MAP else it }
    if (layout == Layout.CHAPTERS) {
        var chapter by rememberSaveable(book.id) { mutableIntStateOf(-1) }
        BackHandler(enabled = chapter >= 0) { chapter = -1 }
        if (chapter < 0) {
            DurgaHome(book, onBack, lastChapter) { chapter = it; onChapterOpened(it) }
        } else {
            Reader(
                book, listOf(chapter), Layout.CHAPTERS, onBack = { chapter = -1 },
                showMeaning = showMeaning, onShowMeaningChange = onShowMeaningChange,
                chapterNav = ChapterNav(chapter, onList = { chapter = -1 }, onNext = { chapter = it; onChapterOpened(it) }),
            )
        }
    } else {
        Reader(book, book.chapters.indices.toList(), layout, onBack, showMeaning, onShowMeaningChange, null)
    }
}

private class ChapterNav(val index: Int, val onList: () -> Unit, val onNext: (Int) -> Unit)

/** One row of the reader list. */
private sealed interface Row_ {
    data class Head(val ch: Int) : Row_
    data class V(val ch: Int, val verse: Verse, val firstProse: Boolean) : Row_
    data object End : Row_
}

// Durga Saptashati: chapters 12–24 in the book are adhyay 1–13.
private fun isAdhyay(i: Int) = i in 11..23
private fun adhyayOf(i: Int) = i - 10
private fun charitraOf(adhyay: Int) = if (adhyay == 1) 0 else if (adhyay <= 4) 1 else 2
private val CHARITRA_COLORS = listOf(Color(0xFFE0A526), Color(0xFFC94C64), Color(0xFF7B4BB0))
private val NAV_PLAN = listOf(listOf(1), listOf(2, 3), listOf(4), listOf(5, 6, 7, 8), listOf(9, 10), listOf(11), listOf(12, 13))

private fun chapterTitle(book: Book, i: Int, lang: String): String =
    if (lang == "en" && book.id == "durga-saptashati" && isAdhyay(i)) "Chapter ${adhyayOf(i)}" else book.chapters[i].title.pick(lang)

@Composable
private fun BookHeader(book: Book?, meta: String?, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    val lang = appLanguage()
    val look = book?.let { lookOf(it.id) }
    val bg = if (look != null) Brush.linearGradient(listOf(look.c1, look.c2)) else Brush.verticalGradient(Vidhilok.palette.sky)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)).background(bg)) {
        if (look != null) {
            EmblemIcon(look.emblem, Color.White.copy(alpha = 0.18f), Modifier.size(150.dp).align(Alignment.TopEnd).offset(x = 24.dp, y = 6.dp))
        }
        Column(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = 12.dp, end = 16.dp, top = 4.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(CircleShape).clickable(onClick = onBack).padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LineIconView(LineIcon.BACK, Color.White, Modifier.size(24.dp), strokeWidth = 2.2f)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.back), style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
                Spacer(Modifier.weight(1f))
                trailing()
            }
            Column(Modifier.padding(start = 8.dp)) {
                Text(book?.title?.pick(lang) ?: stringResource(R.string.tab_library), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                if (meta != null) Text(meta, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
            }
        }
    }
}

@Composable
private fun Reader(
    book: Book,
    chapters: List<Int>,
    layout: Layout,
    onBack: () -> Unit,
    showMeaning: Boolean,
    onShowMeaningChange: (Boolean) -> Unit,
    chapterNav: ChapterNav?,
) {
    val p = Vidhilok.palette
    val lang = appLanguage()
    val look = lookOf(book.id)
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    var malaOpen by rememberSaveable { mutableStateOf(false) }
    val peeked = remember { mutableStateMapOf<String, Boolean>() }
    val hasMeaning = book.chapters.any { ch -> ch.verses.any { it.meaning != null } }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val rows: List<Row_> = remember(book.id, chapters) {
        buildList {
            chapters.forEach { ci ->
                // A one-chapter book needs no chapter heading.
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
    // Header and control rows come before the verse rows in the list.
    val lead = 2
    val verseCount = rows.count { it is Row_.V }

    Box(Modifier.fillMaxSize().background(p.ivory)) {
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 48.dp)) {
            item {
                val meta = if (chapterNav != null) {
                    val i = chapterNav.index
                    if (isAdhyay(i)) "${Tx.chapter.pick(lang)} ${num(adhyayOf(i), lang)} / ${num(13, lang)} · ${Tx.charitra[charitraOf(adhyayOf(i))].pick(lang)}"
                    else chapterTitle(book, i, lang)
                } else {
                    "${num(verseCount, lang)} ${(if (book.id == "vishnu-sahasranama") Tx.shlokas else Tx.verses).pick(lang)}"
                }
                BookHeader(book, meta, onBack) {
                    if (chapterNav != null) HeaderChip(Tx.chapters.pick(lang), chapterNav.onList)
                    else if (layout == Layout.MAP) HeaderChip("◎ " + Tx.mala.pick(lang)) { malaOpen = true }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Pill(stringResource(R.string.reader_text), !showAbout, look.accent) { showAbout = false }
                    if (book.about != null) Pill(stringResource(R.string.reader_about), showAbout, look.accent) { showAbout = true }
                    if (!showAbout) {
                        if (hasMeaning) MeaningSwitch(showMeaning, look.accent, onShowMeaningChange)
                        Pill("A−", false, look.accent) { scale = (scale - 0.12f).coerceAtLeast(0.82f) }
                        Pill("A+", false, look.accent) { scale = (scale + 0.12f).coerceAtMost(1.8f) }
                    }
                }
            }
            if (showAbout && book.about != null) {
                item { AboutText(book.about.pick(lang), Modifier.padding(horizontal = 20.dp)) }
            } else {
                if (!book.checked) {
                    item {
                        Text(
                            stringResource(R.string.text_not_checked),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 4.dp),
                        )
                    }
                }
                itemsIndexed(rows, key = { i, r -> if (r is Row_.V) r.verse.id else "r$i" }) { _, r ->
                    when (r) {
                        is Row_.Head -> ChapterHead(chapterTitle(book, r.ch, lang), look.accent)
                        is Row_.V -> VerseView(
                            book.id, r.verse, look.accent, scale, r.firstProse,
                            meaning = r.verse.meaning,
                            open = showMeaning || peeked[r.verse.id] == true,
                            onPeek = { peeked[r.verse.id] = true },
                        )
                        Row_.End -> EndCard(book, chapterNav, look.accent)
                    }
                }
                book.credit?.let { credit ->
                    item(key = "credit") {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            AripanRule(color = p.gold)
                            Text(credit.pick(lang), style = MaterialTheme.typography.bodySmall, color = p.muted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
                        }
                    }
                }
            }
        }
        if (!showAbout && rows.size > 30) {
            Scrubber(
                listState = listState,
                total = rows.size + lead,
                accent = look.accent,
                label = { idx ->
                    val r = rows.getOrNull(idx - lead)
                    val ch = when (r) { is Row_.Head -> r.ch; is Row_.V -> r.ch; else -> null }
                    ch?.let { chapterTitle(book, it, lang) }
                },
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }

    if (malaOpen) {
        MalaDialog(book, rows, look.accent, onDismiss = { malaOpen = false }) { rowIndex ->
            malaOpen = false
            scope.launch { listState.scrollToItem(rowIndex + lead + if (book.checked) 0 else 1) }
        }
    }
}

@Composable
private fun HeaderChip(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = Color.White,
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/** "अर्थ  [देखाउ | नुकाउ]": one switch for every book and page. */
@Composable
private fun MeaningSwitch(on: Boolean, accent: Color, onChange: (Boolean) -> Unit) {
    val lang = appLanguage()
    val p = Vidhilok.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(Tx.meaning.pick(lang), style = MaterialTheme.typography.labelMedium, color = p.muted)
        Spacer(Modifier.width(6.dp))
        Row(Modifier.clip(CircleShape).background(p.paper).padding(2.dp)) {
            listOf(true to Tx.show, false to Tx.hide).forEach { (v, label) ->
                Text(
                    label.pick(lang),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (on == v) Color.White else p.ink,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (on == v) accent else Color.Transparent)
                        .clickable { onChange(v) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Composable
private fun ChapterHead(title: String, accent: Color) {
    Column(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontFamily = TiroFamily, fontSize = 21.sp, color = accent, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
        Spacer(Modifier.height(4.dp))
        AripanRule(color = Vidhilok.palette.gold)
    }
}

// ───────────────────────── verse styles ─────────────────────────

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
private fun verseNumber(v: Verse): Int =
    END_NUMBER.find(v.text.trim())?.groupValues?.get(1)?.map { ch -> "०१२३४५६७८९".indexOf(ch).takeIf { it >= 0 } ?: (ch - '0') }
        ?.fold(0) { acc, d -> acc * 10 + d } ?: v.n

@Composable
private fun VerseView(bookId: String, v: Verse, accent: Color, scale: Float, firstProse: Boolean, meaning: Localized?, open: Boolean, onPeek: () -> Unit) {
    val p = Vidhilok.palette
    val lang = appLanguage()
    val style = styleOf(v)
    val pad = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
    when (style) {
        VStyle.SPEAKER -> Column(pad, horizontalAlignment = Alignment.CenterHorizontally) {
            val name = v.text.trim().replace(Regex("[॥।]+\\s*[०-९\\d]*\\s*[॥।]*\\s*$"), "").replace(Regex("[—–-]+\\s*$"), "")
            Text(
                name,
                fontFamily = TiroFamily,
                fontSize = (16 * scale).sp,
                color = Color(0xFFB5541A),
                modifier = Modifier.clip(CircleShape).background(Color(0xFFFCE6D2)).padding(horizontal = 16.dp, vertical = 4.dp),
            )
            if (meaning != null && open) MeaningBand(bookId, meaning, scale, Modifier.padding(top = 6.dp))
        }
        VStyle.RUBRIC -> Text(
            "❖  ${v.text.trim()}  ❖",
            fontFamily = TiroFamily,
            fontSize = (15.5f * scale).sp,
            color = accent.copy(alpha = 0.9f),
            textAlign = TextAlign.Center,
            modifier = pad.padding(vertical = 6.dp),
        )
        VStyle.PROSE -> Column(pad) {
            val text = v.text.trim()
            val dropCap = firstProse && text.firstOrNull()?.let { it in 'अ'..'ह' } == true
            Text(
                buildAnnotatedString {
                    if (dropCap) {
                        withStyle(SpanStyle(fontSize = (34 * scale).sp, color = accent)) { append(text.take(1)) }
                        append(text.drop(1))
                    } else {
                        append(text)
                    }
                },
                fontFamily = TiroFamily,
                fontSize = (17.5f * scale).sp,
                lineHeight = (31 * scale).sp,
                color = p.ink,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            if (meaning != null) {
                if (open) MeaningBand(bookId, meaning, scale, Modifier.padding(top = 6.dp)) else PeekButton(onPeek)
            }
        }
        else -> VerseCard(bookId, v, style, accent, scale, meaning, open, onPeek, pad)
    }
}

@Composable
private fun VerseCard(
    bookId: String, v: Verse, style: VStyle, accent: Color, scale: Float,
    meaning: Localized?, open: Boolean, onPeek: () -> Unit, modifier: Modifier,
) {
    val p = Vidhilok.palette
    val lang = appLanguage()
    val doha = style == VStyle.DOHA || style == VStyle.SORTHA
    val shape = RoundedCornerShape(18.dp)
    val haldi = Color(0xFFA87C0E)
    val box = when (style) {
        VStyle.DOHA, VStyle.SORTHA -> Modifier.clip(shape).background(Brush.verticalGradient(listOf(Color(0xFFFFFAEE), Color(0xFFFFF3D6))))
            .drawBehind { drawRoundRect(Color(0xFFF0DBA4), cornerRadius = CornerRadius(18.dp.toPx()), style = Stroke(1.dp.toPx())) }
        VStyle.VERSE -> Modifier.clip(shape).background(p.paper)
            .drawBehind {
                drawRoundRect(
                    Color(0xFFD9C6A6), cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))),
                )
            }
        VStyle.SHLOKA -> Modifier.clip(shape).background(p.paper)
            .drawBehind {
                drawRoundRect(p.line, cornerRadius = CornerRadius(18.dp.toPx()), style = Stroke(1.dp.toPx()))
                drawRect(accent, size = androidx.compose.ui.geometry.Size(4.dp.toPx(), size.height))
            }
        else -> Modifier.clip(shape).background(p.paper)
            .drawBehind { drawRoundRect(p.line, cornerRadius = CornerRadius(18.dp.toPx()), style = Stroke(1.dp.toPx())) }
    }
    val kindKey = when (style) { VStyle.DOHA -> "doha"; VStyle.SORTHA -> "sortha"; VStyle.VERSE -> "verse"; VStyle.SHLOKA -> "shloka"; else -> "chaupai" }
    Column(modifier.then(box).padding(start = if (style == VStyle.SHLOKA) 18.dp else 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (doha) Arrangement.Center else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(24.dp).clip(CircleShape).background(if (doha) Color(0xFFE0A526) else accent), contentAlignment = Alignment.Center) {
                Text(num(verseNumber(v), lang), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.width(8.dp))
            Text(Tx.kinds[kindKey]?.pick(lang).orEmpty(), style = MaterialTheme.typography.labelMedium, color = if (doha) haldi else p.muted)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            v.text.trim(),
            fontFamily = TiroFamily,
            fontSize = ((if (style == VStyle.SHLOKA || style == VStyle.VERSE) 17.5f else 19f) * scale).sp,
            lineHeight = ((if (style == VStyle.SHLOKA) 33f else 32f) * scale).sp,
            color = p.ink,
            textAlign = if (doha) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )
        if (meaning != null) {
            Spacer(Modifier.height(8.dp))
            if (open) MeaningBand(bookId, meaning, scale) else PeekButton(onPeek)
        }
    }
}

@Composable
private fun PeekButton(onPeek: () -> Unit) {
    val lang = appLanguage()
    Text(
        Tx.peek.pick(lang),
        style = MaterialTheme.typography.labelMedium,
        color = Vidhilok.palette.akash.deep,
        modifier = Modifier.clip(CircleShape).background(Vidhilok.palette.akash.tint).clickable(onClick = onPeek).padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** The meaning in the app's language when we have it, else in Hindi with a small label saying so. */
@Composable
private fun MeaningBand(bookId: String, m: Localized, scale: Float, modifier: Modifier = Modifier) {
    val p = Vidhilok.palette
    val lang = appLanguage()
    val own = when (lang) { "mai" -> m.mai; "hi" -> m.hi; else -> m.en }
    val text = m.pick(lang)
    val label = if (own != null) Tx.meaning.pick(lang) else Tx.meaningInHindi.pick(lang)
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.akash.tint).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(label.uppercase(), fontSize = 10.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.SemiBold, color = p.akash.deep.copy(alpha = 0.7f))
        val names = bookId == "vishnu-sahasranama" && text.split(" — ").size > 2
        if (names) {
            // "(head) name — meaning; name — meaning" → one row per name.
            val head = Regex("^\\(([^)]*)\\)\\s*").find(text)?.groupValues?.get(1)
            if (head != null) Text(head, fontSize = 12.sp, color = p.muted)
            text.replace(Regex("^\\([^)]*\\)\\s*"), "").trimEnd('।').split(Regex(";\\s*")).forEach { part ->
                val bits = part.split(" — ", limit = 2)
                Row(Modifier.padding(top = 3.dp)) {
                    Text(bits[0], fontFamily = TiroFamily, fontSize = (15.5f * scale).sp, color = p.ink, modifier = Modifier.width(110.dp))
                    Text(bits.getOrElse(1) { "" }, fontSize = (14 * scale).sp, lineHeight = (21 * scale).sp, color = p.akash.deep)
                }
            }
        } else {
            Text(text, fontSize = (15 * scale).sp, lineHeight = (24 * scale).sp, color = p.akash.deep)
        }
    }
}

@Composable
private fun EndCard(book: Book, nav: ChapterNav?, accent: Color) {
    val p = Vidhilok.palette
    val lang = appLanguage()
    val next = nav?.index?.plus(1)?.takeIf { it < book.chapters.size }
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
        shape = RoundedCornerShape(22.dp),
        color = accent.copy(alpha = 0.10f),
    ) {
        Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text((if (nav != null) Tx.chapterDone else Tx.paathDone).pick(lang), style = MaterialTheme.typography.titleMedium, color = accent)
            if (nav != null && next != null) {
                Text(
                    "${Tx.next.pick(lang)}: ${chapterTitle(book, next, lang)}  ›",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.clip(CircleShape).background(accent).clickable { nav.onNext(next) }.padding(horizontal = 18.dp, vertical = 11.dp),
                )
            }
        }
    }
}

/** A thumb on the right edge: shows where you are, and dragging it moves through the whole book. */
@Composable
private fun Scrubber(listState: androidx.compose.foundation.lazy.LazyListState, total: Int, accent: Color, label: (Int) -> String?, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val fraction by remember { derivedStateOf { listState.firstVisibleItemIndex.toFloat() / (total - 1).coerceAtLeast(1) } }
    BoxWithConstraints(modifier.fillMaxHeight().width(64.dp).padding(top = 140.dp, bottom = 40.dp)) {
        val trackPx = constraints.maxHeight.toFloat()
        val f = if (dragging) dragFraction else fraction
        Box(
            Modifier
                .fillMaxHeight()
                .width(28.dp)
                .align(Alignment.TopEnd)
                .pointerInput(total) {
                    detectVerticalDragGestures(
                        onDragStart = { o -> dragging = true; dragFraction = (o.y / trackPx).coerceIn(0f, 1f) },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, _ ->
                        change.consume()
                        dragFraction = (change.position.y / trackPx).coerceIn(0f, 1f)
                        scope.launch { listState.scrollToItem((dragFraction * (total - 1)).roundToInt()) }
                    }
                },
        ) {
            Box(Modifier.align(Alignment.TopCenter).width(3.dp).fillMaxHeight().clip(CircleShape).background(accent.copy(alpha = 0.15f)))
            Box(
                Modifier
                    .offset { IntOffset(0, ((trackPx - 44.dp.toPx()) * f).roundToInt()) }
                    .align(Alignment.TopCenter)
                    .size(width = 8.dp, height = 44.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
        }
        if (dragging) {
            val text = label((dragFraction * (total - 1)).roundToInt())
            if (text != null) {
                Text(
                    text,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier
                        .offset { IntOffset(-150.dp.roundToPx(), ((trackPx - 44.dp.toPx()) * dragFraction).roundToInt()) }
                        .width(180.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** पाठ-माला for long books: dohas (Sundarkand) or every tenth shloka as beads; tap and read from there. */
@Composable
private fun MalaDialog(book: Book, rows: List<Row_>, accent: Color, onDismiss: () -> Unit, onGo: (Int) -> Unit) {
    val lang = appLanguage()
    val p = Vidhilok.palette
    // Stops: (row index, label, big?)
    val stops: List<Triple<Int, String, Boolean>> = remember(book.id) {
        val verseRows = rows.withIndex().filter { it.value is Row_.V }
        val dohas = verseRows.filter { (it.value as Row_.V).verse.kind in setOf("doha", "sortha") }
        if (dohas.size >= 12) {
            dohas.mapIndexed { k, iv ->
                val v = (iv.value as Row_.V).verse
                val n = verseNumber(v).takeIf { it > 0 } ?: (k + 1)
                Triple(iv.index, "${Tx.kinds["doha"]!!.pick(lang)} ${num(n, lang)}", n % 10 == 0)
            }
        } else {
            verseRows.chunked(10).mapIndexed { k, chunk ->
                Triple(chunk.first().index, "${Tx.shlokas.pick(lang)} ${num(k * 10 + 1, lang)}–${num(k * 10 + chunk.size, lang)}", true)
            }
        }
    }
    var sel by remember { mutableIntStateOf(0) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = p.paper) {
            Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Tx.mala.pick(lang), style = MaterialTheme.typography.titleLarge, color = accent)
                Text(Tx.malaHint.pick(lang), style = MaterialTheme.typography.bodySmall, color = p.muted)
                MalaRing(
                    beads = stops.map { (_, label, big) -> Bead(accent, big = big, label = if (big) label.filter { it.isDigit() }.takeLast(3) else null) },
                    selected = sel,
                    onSelect = { sel = it },
                    accent = accent,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val r = rows.getOrNull(stops[sel].first) as? Row_.V
                        if (r != null && book.chapters.size > 1) {
                            Text(chapterTitle(book, r.ch, lang), style = MaterialTheme.typography.bodySmall, color = p.muted, textAlign = TextAlign.Center, maxLines = 2)
                        }
                        Text(stops[sel].second, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            Tx.read.pick(lang) + " ›",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.clip(CircleShape).background(accent).clickable { onGo(stops[sel].first) }.padding(horizontal = 18.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }
    }
}

// ───────────────────────── Durga Saptashati: book home ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurgaHome(book: Book, onBack: () -> Unit, lastChapter: Int, onOpen: (Int) -> Unit) {
    val p = Vidhilok.palette
    val lang = appLanguage()
    val look = lookOf(book.id)
    var day by rememberSaveable { mutableIntStateOf(-1) } // -1 none, 0..6 plan day, 7 full
    val current = lastChapter.takeIf { it in book.chapters.indices } ?: 11
    var sel by rememberSaveable { mutableIntStateOf(current) }
    val n = book.chapters.size
    val daySet: Set<Int>? = when (day) {
        -1 -> null
        7 -> (11..23).toSet()
        else -> NAV_PLAN[day].map { it + 10 }.toSet()
    }
    fun count(i: Int) = book.chapters[i].verses.size
    fun mins(v: Int) = maxOf(5, (v / 4f).roundToInt())

    LazyColumn(Modifier.fillMaxSize().background(p.ivory), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { BookHeader(book, bookMeta(BookSummary(book.id, book.title, 0), lang), onBack) }
        item {
            val beads = (0 until n).map { i ->
                val col = if (isAdhyay(i)) CHARITRA_COLORS[charitraOf(adhyayOf(i))] else if (i < 11) Color(0xFFC9A9B0) else Color(0xFFC7B08A)
                Bead(col, big = isAdhyay(i), faded = daySet != null && i !in daySet, label = if (isAdhyay(i)) num(adhyayOf(i), lang) else null)
            }
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                MalaRing(beads, sel, { sel = it }, look.accent, current = current) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val group = if (isAdhyay(sel)) Tx.charitra[charitraOf(adhyayOf(sel))] else if (sel < 11) Tx.before else Tx.after
                        Text(group.pick(lang), style = MaterialTheme.typography.labelMedium, color = p.muted)
                        Text(chapterTitle(book, sel, lang), fontFamily = TiroFamily, fontSize = 17.sp, color = p.ink, textAlign = TextAlign.Center, maxLines = 2)
                        Text("${num(count(sel), lang)} ${Tx.shlokas.pick(lang)}", style = MaterialTheme.typography.bodySmall, color = p.muted)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            Tx.read.pick(lang) + " ›",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.clip(CircleShape).background(look.accent).clickable { onOpen(sel) }.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Tx.charitra.forEachIndexed { k, c ->
                        Box(Modifier.padding(top = 5.dp).size(10.dp).clip(CircleShape).background(CHARITRA_COLORS[k]))
                        Text(" " + c.pick(lang) + "   ", style = MaterialTheme.typography.labelSmall, color = p.muted)
                    }
                }
            }
        }
        item { SecHead(Tx.plan.pick(lang)) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NAV_PLAN.forEachIndexed { k, plan ->
                    DayChip("${Tx.day.pick(lang)} ${num(k + 1, lang)}", "${Tx.chapter.pick(lang)} ${rangeText(plan, lang)}", day == k, look.accent) {
                        day = if (day == k) -1 else k
                        if (day >= 0) sel = NAV_PLAN[k].first() + 10
                    }
                }
                DayChip(Tx.fullPaath.pick(lang), "1–13", day == 7, look.accent) { day = if (day == 7) -1 else 7 }
            }
        }
        item {
            val (titleText, startAt, verses) = when (day) {
                -1 -> Triple("${Tx.continueAt.pick(lang)}: ${chapterTitle(book, current, lang)}", current, count(current))
                7 -> Triple("${Tx.fullPaath.pick(lang)} · ${Tx.chapter.pick(lang)} 1–13", 11, (11..23).sumOf { count(it) })
                else -> Triple(
                    "${Tx.day.pick(lang)} ${num(day + 1, lang)} · ${Tx.chapter.pick(lang)} ${rangeText(NAV_PLAN[day], lang)}",
                    NAV_PLAN[day].first() + 10,
                    NAV_PLAN[day].sumOf { count(it + 10) },
                )
            }
            Surface(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), shape = RoundedCornerShape(20.dp), color = look.accent.copy(alpha = 0.10f)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(titleText, style = MaterialTheme.typography.titleSmall, color = p.ink)
                        Text("${num(verses, lang)} ${Tx.shlokas.pick(lang)} · ~${num(mins(verses), lang)} ${Tx.minutes.pick(lang)}", style = MaterialTheme.typography.bodySmall, color = p.muted)
                    }
                    Text(
                        "▶ " + Tx.start.pick(lang),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.clip(CircleShape).background(look.accent).clickable { onOpen(startAt) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
            if (day >= 0) Text(Tx.daily.pick(lang), style = MaterialTheme.typography.bodySmall, color = p.muted, modifier = Modifier.padding(horizontal = 24.dp))
        }
        item { SecHead(Tx.thirteen.pick(lang)) }
        (11..23).forEach { i ->
            item(key = "adh$i") {
                val c = charitraOf(adhyayOf(i))
                val col = CHARITRA_COLORS[c]
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(i) }.padding(horizontal = 20.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(if (i == current) col else p.paper)
                            .drawBehind { drawCircle(col, style = Stroke(2.dp.toPx())) },
                        contentAlignment = Alignment.Center,
                    ) { Text(num(adhyayOf(i), lang), fontWeight = FontWeight.Bold, color = if (i == current) Color.White else col) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(chapterTitle(book, i, lang), fontFamily = TiroFamily, fontSize = 16.sp, color = p.ink)
                        Text("${num(count(i), lang)} ${Tx.shlokas.pick(lang)}", style = MaterialTheme.typography.bodySmall, color = p.muted)
                    }
                    Text(
                        Tx.charitra[c].pick(lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = col,
                        modifier = Modifier.clip(CircleShape).background(col.copy(alpha = 0.13f)).padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        item { SecHead(Tx.before.pick(lang)) }
        item { ChipFlow((0 until minOf(11, n)).toList(), book, lang, onOpen) }
        item { SecHead(Tx.after.pick(lang)) }
        item { ChipFlow((24 until n).toList(), book, lang, onOpen) }
    }
}

private fun rangeText(plan: List<Int>, lang: String) =
    if (plan.size > 1) "${num(plan.first(), lang)}–${num(plan.last(), lang)}" else num(plan.first(), lang)

@Composable
private fun DayChip(title: String, sub: String, on: Boolean, accent: Color, onClick: () -> Unit) {
    val p = Vidhilok.palette
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (on) accent else p.paper)
            .drawBehind { if (!on) drawRoundRect(p.line, cornerRadius = CornerRadius(16.dp.toPx()), style = Stroke(1.dp.toPx())) }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = if (on) Color.White else p.ink)
        Text(sub, style = MaterialTheme.typography.labelSmall, color = if (on) Color.White.copy(alpha = 0.85f) else p.muted)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipFlow(indices: List<Int>, book: Book, lang: String, onOpen: (Int) -> Unit) {
    FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        indices.forEach { i -> Pill(chapterTitle(book, i, lang), false) { onOpen(i) } }
    }
}

// ───────────────────────── small parts ─────────────────────────

/** Renders the simple "about" format: "## " heading, "### " question, "- " point, else paragraph. */
@Composable
private fun AboutText(text: String, modifier: Modifier = Modifier) {
    val p = Vidhilok.palette
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
            when {
                line.startsWith("### ") -> Text(
                    line.removePrefix("### "),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = p.akash.deep,
                    modifier = Modifier.padding(top = 6.dp),
                )
                line.startsWith("## ") -> Text(line.removePrefix("## "), style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 14.dp))
                line.startsWith("- ") -> Row {
                    Text("•", style = MaterialTheme.typography.bodyLarge, color = p.gold, modifier = Modifier.width(18.dp))
                    Text(line.removePrefix("- "), style = MaterialTheme.typography.bodyLarge, color = p.ink)
                }
                else -> Text(line, style = MaterialTheme.typography.bodyLarge, color = p.ink)
            }
        }
    }
}

@Composable
fun Pill(text: String, selected: Boolean, accent: Color = Vidhilok.palette.akash.deep, onClick: () -> Unit) {
    val p = Vidhilok.palette
    Surface(
        Modifier.clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) accent else p.paper,
        border = if (selected) null else BorderStroke(1.dp, p.line),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else p.ink,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun Note(text: String) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = Vidhilok.palette.muted, textAlign = TextAlign.Center)
    }
}
