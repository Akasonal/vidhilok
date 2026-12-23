package com.vidhilok.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.vidhilok.core.designsystem.AripanRule
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.SecondaryButton
import com.vidhilok.core.designsystem.TiroFamily
import com.vidhilok.core.designsystem.Vidhilok
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate

// ───────────────────────── Library tab ─────────────────────────

/** Books in the designed order; books not listed follow in the server's order. */
private fun ordered(all: List<BookSummary>): List<BookSummary> =
    all.sortedBy { BOOK_ORDER.indexOf(it.id).let { i -> if (i < 0) 99 else i } }

/** "Tuesday's paath" in each language. */
private fun dayPaathOf(day: Int, lang: String): String {
    val d = Tx.daysFull[day].pick(lang)
    return when (lang) { "hi" -> "$d का पाठ"; "mai" -> "${d}क पाठ"; else -> "$d's paath" }
}

/**
 * Granth Sangrah (design v6): today's book as a large cover, deity tabs, and every book as a cover
 * in a grid of three.
 */
@Composable
fun LibraryTab(
    state: Load<List<BookSummary>>,
    onLoad: () -> Unit,
    onOpen: (String) -> Unit,
    onOpenMithila: () -> Unit,
    lastChapterOf: (String) -> Int = { -1 },
) {
    LaunchedEffect(Unit) { onLoad() }
    val lang = appLanguage()
    val p = Vidhilok.palette
    var deity by rememberSaveable { mutableStateOf<Deity?>(null) }
    LazyColumn(Modifier.fillMaxSize().background(p.ivory), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp)) {
                Text(Tx.title.pick(lang), style = MaterialTheme.typography.headlineMedium, color = p.ink)
                Text(todayText(), style = MaterialTheme.typography.bodySmall, color = p.muted)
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
                val books = ordered(state.value)
                val today = LocalDate.now().dayOfWeek.value - 1
                books.firstOrNull { it.id == DAY_BOOKS[today].first() }?.let { b ->
                    item { FeatureBook(b, dayPaathOf(today, lang), lastChapterOf(b.id), onOpen) }
                }
                item {
                    val deities = Deity.entries.filter { d -> books.any { lookOf(it.id).deity == d } }
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DeityTab(Tx.all.pick(lang), null, deity == null) { deity = null }
                        deities.forEach { d -> DeityTab(d.title.pick(lang), d, deity == d) { deity = d } }
                    }
                }
                val shown = books.filter { deity == null || lookOf(it.id).deity == deity }
                shown.chunked(3).forEach { row ->
                    item(key = "row_" + row.first().id) {
                        Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { b ->
                                Column(Modifier.weight(1f).clickable { onOpen(b.id) }) {
                                    BookCover(
                                        b.id, Modifier.fillMaxWidth().aspectRatio(0.75f),
                                        progress = readingSpot(b.id, lastChapterOf(b.id), lang)?.second, elevation = 9.dp,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(b.title.pick(lang), style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1)
                                    Text(bookMeta(b, lang), style = MaterialTheme.typography.labelSmall, color = p.muted, maxLines = 1)
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                item { MithilaEntry(onOpenMithila, Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp)) }
            }
        }
    }
}

/** Today's book: a large cover on its deity's colours, and read / continue. */
@Composable
private fun FeatureBook(b: BookSummary, label: String, lastChapter: Int, onOpen: (String) -> Unit) {
    val lang = appLanguage()
    val d = lookOf(b.id).deity
    val spot = readingSpot(b.id, lastChapter, lang)
    Row(
        Modifier
            .padding(start = 12.dp, end = 12.dp, top = 12.dp)
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(26.dp), spotColor = d.c3)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(d.c3, d.c2, d.c1)))
            .clickable { onOpen(b.id) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(b.id, Modifier.size(104.dp, 140.dp), ribbon = Tx.today.pick(lang), progress = spot?.second, elevation = 14.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp, color = Color.White.copy(alpha = 0.9f))
            Text(b.title.pick(lang), fontFamily = TiroFamily, fontSize = 22.sp, lineHeight = 28.sp, color = Color.White, modifier = Modifier.padding(vertical = 4.dp))
            Text(bookMeta(b, lang) + (spot?.let { " · " + it.first } ?: ""), fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.92f))
            Text(
                "▶  " + (if (spot != null) Tx.continueAt else Tx.read).pick(lang),
                fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F1E4A),
                modifier = Modifier.padding(top = 10.dp).clip(CircleShape).background(Color.White).padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun DeityTab(text: String, deity: Deity?, on: Boolean, onClick: () -> Unit) {
    val p = Vidhilok.palette
    val dot = if (deity == null) {
        Brush.sweepGradient(Deity.entries.map { it.c1 } + Deity.entries.first().c1)
    } else {
        Brush.radialGradient(listOf(deity.c1, deity.c2))
    }
    Row(
        Modifier
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .background(if (on) Color(0xFF0F1E4A) else p.paper)
            .clickable(onClick = onClick)
            .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else p.ink, maxLines = 1)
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
    // The last section opened, kept here too so the book's home shows it at once on return.
    var last by rememberSaveable(book.id) { mutableIntStateOf(lastChapter) }
    val opened: (Int) -> Unit = { last = it; onChapterOpened(it) }
    var reading by rememberSaveable(book.id) { mutableIntStateOf(-1) }
    BackHandler(enabled = reading >= 0) { reading = -1 }
    val all = book.chapters.indices.toList()
    when {
        book.id == DURGA && book.chapters.size > DURGA_ADHYAYS.last ->
            if (reading < 0) {
                DurgaHome(book, onBack, last) { reading = it; opened(it) }
            } else {
                Reader(
                    book, listOf(reading), onBack = { reading = -1 },
                    showMeaning = showMeaning, onShowMeaningChange = onShowMeaningChange,
                    chapterNav = ChapterNav(reading, onList = { reading = -1 }, onNext = { reading = it; opened(it) }),
                )
            }
        book.id == SUNDARKAND && book.chapters.size > SUNDAR_DOHAS.last ->
            if (reading < 0) {
                SundarHome(book, onBack, last) { reading = it; opened(it) }
            } else {
                Reader(
                    book, all, onBack = { reading = -1 }, showMeaning = showMeaning, onShowMeaningChange = onShowMeaningChange,
                    startAt = reading, onVisibleChapter = opened, onMap = { reading = -1 },
                )
            }
        else -> {
            Reader(book, all, onBack, showMeaning, onShowMeaningChange, mala = hasMala(book.chapters.sumOf { it.verses.size }))
        }
    }
}

private class ChapterNav(val index: Int, val onList: () -> Unit, val onNext: (Int) -> Unit)

/** One row of the reader list. */
private sealed interface Row_ {
    data class Head(val ch: Int) : Row_
    data class V(val ch: Int, val verse: Verse, val firstProse: Boolean) : Row_
    data object End : Row_
}

private fun isAdhyay(book: Book, i: Int) = book.id == DURGA && i in DURGA_ADHYAYS
private fun adhyayOf(i: Int) = i - DURGA_ADHYAYS.first + 1

internal fun chapterTitle(book: Book, i: Int, lang: String): String =
    if (lang == "en" && isAdhyay(book, i)) "Chapter ${adhyayOf(i)}" else book.chapters[i].title.pick(lang)

/** The book's colours behind its small cover, title and line; back on the left, [trailing] on the right. */
@Composable
internal fun BookHeader(book: Book?, meta: String?, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    val lang = appLanguage()
    val d = book?.let { lookOf(it.id).deity }
    val bg = if (d != null) Brush.linearGradient(listOf(d.c3, d.c2, lerp(d.c2, d.c1, 0.5f))) else Brush.verticalGradient(Vidhilok.palette.sky)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)).background(bg)) {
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
            Row(Modifier.padding(start = 6.dp, top = 2.dp), verticalAlignment = Alignment.Bottom) {
                if (book != null) {
                    BookCover(book.id, Modifier.size(52.dp, 70.dp), elevation = 8.dp)
                    Spacer(Modifier.width(14.dp))
                }
                Column {
                    Text(book?.title?.pick(lang) ?: stringResource(R.string.tab_library), fontFamily = TiroFamily, fontSize = 23.sp, lineHeight = 29.sp, color = Color.White)
                    if (meta != null) Text(meta, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                }
            }
        }
    }
}

/**
 * The reading page: [chapters] one under another. [chapterNav]: one Durga chapter with "next";
 * [mala]: long books get the पाठ-माला to jump anywhere; [startAt] opens at that chapter, and
 * [onVisibleChapter] hears which chapter is being read; [onMap] goes back to the book's map.
 */
@Composable
private fun Reader(
    book: Book,
    chapters: List<Int>,
    onBack: () -> Unit,
    showMeaning: Boolean,
    onShowMeaningChange: (Boolean) -> Unit,
    chapterNav: ChapterNav? = null,
    mala: Boolean = false,
    startAt: Int = -1,
    onVisibleChapter: ((Int) -> Unit)? = null,
    onMap: (() -> Unit)? = null,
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
    // Header and control rows (and the not-checked note) come before the verse rows in the list.
    val lead = if (book.checked) 2 else 3
    val verseCount = rows.count { it is Row_.V }
    LaunchedEffect(book.id, startAt) {
        val at = rows.indexOfFirst { it is Row_.Head && it.ch == startAt }
        if (at >= 0) listState.scrollToItem(at + lead)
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

    Box(Modifier.fillMaxSize().background(p.ivory)) {
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 48.dp)) {
            item {
                val meta = if (chapterNav != null) {
                    val i = chapterNav.index
                    if (isAdhyay(book, i)) "${Tx.chapter.pick(lang)} ${num(adhyayOf(i), lang)} / ${num(13, lang)}"
                    else chapterTitle(book, i, lang)
                } else {
                    "${num(verseCount, lang)} ${(if (book.id == "vishnu-sahasranama") Tx.shlokas else Tx.verses).pick(lang)}"
                }
                BookHeader(book, meta, onBack) {
                    when {
                        chapterNav != null -> HeaderChip(Tx.chapters.pick(lang), chapterNav.onList)
                        onMap != null -> HeaderChip(Tx.chapters.pick(lang), onMap)
                        mala -> HeaderChip("◎ " + Tx.mala.pick(lang)) { malaOpen = true }
                    }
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
    }

    if (malaOpen) {
        MalaDialog(book, rows, look.accent, onDismiss = { malaOpen = false }) { rowIndex ->
            malaOpen = false
            scope.launch { listState.scrollToItem(rowIndex + lead) }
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
