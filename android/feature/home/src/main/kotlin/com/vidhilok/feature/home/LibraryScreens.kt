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
import androidx.compose.runtime.key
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
 * A book: small books on one page (with the पाठ-माला to jump anywhere when over 80 verses); books
 * with chapters open on their index, then one part at a time (see [longBook]).
 * [readParts]: the finished parts of such a book, null if never recorded.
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
    readParts: Set<Int>? = null,
    onReadPartsChange: (Set<Int>) -> Unit = {},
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
    val long = remember(book) { longBook(book) }
    if (long == null) {
        Reader(book, book.chapters.indices.toList(), onBack, showMeaning, onShowMeaningChange, mala = hasMala(book.chapters.sumOf { it.verses.size }))
    } else {
        LongBookScreen(book, long, onBack, showMeaning, onShowMeaningChange, lastChapter, onChapterOpened, readParts, onReadPartsChange)
    }
}

/** A long book: its index, and one part at a time in the reader, led through the paath in order. */
@Composable
private fun LongBookScreen(
    book: Book, long: LongBook, onBack: () -> Unit,
    showMeaning: Boolean, onShowMeaningChange: (Boolean) -> Unit,
    lastChapter: Int, onChapterOpened: (Int) -> Unit,
    readParts: Set<Int>?, onReadPartsChange: (Set<Int>) -> Unit,
) {
    val lang = appLanguage()
    // The last section opened and the finished parts, kept here too so the index shows them at once on return.
    var last by rememberSaveable(book.id) { mutableIntStateOf(lastChapter) }
    var read by remember(book.id) { mutableStateOf(readParts ?: long.readBefore(lastChapter)) }
    val opened: (Int) -> Unit = { last = it; onChapterOpened(it) }
    val setRead: (Set<Int>) -> Unit = { read = it; onReadPartsChange(it) }
    var reading by rememberSaveable(book.id) { mutableIntStateOf(-1) } // the section reading started at
    var doorsOpen by rememberSaveable(book.id) { mutableStateOf(false) }
    val open: (Int) -> Unit = { reading = it; opened(it) }
    BackHandler(enabled = reading >= 0) { reading = -1 }

    val part = if (reading >= 0) long.partOf(reading) else null
    if (part == null) {
        LongBookIndex(
            book, long, last, read, doorsOpen, onDoorsOpened = { doorsOpen = true }, onBack = onBack, onOpen = open,
            onRestart = { setRead(emptySet()); open(long.path.first().id) },
        )
        return
    }
    val next = long.after(part)
    key(part.id) {
        Reader(
            book, part.sections.toList(), onBack = { reading = -1 }, showMeaning = showMeaning, onShowMeaningChange = onShowMeaningChange,
            startAt = reading, onVisibleChapter = opened,
            mala = book.id != DURGA && hasMala(part.sections.sumOf { book.chapters[it].verses.size }),
            chapterNav = ChapterNav(
                title = long.fullTitle(part, lang),
                next = next?.let { long.sideText(it, lang) to long.fullTitle(it, lang) },
                steps = long.path.map { if (it === part) Step.HERE else if (it.id in read) Step.READ else Step.AHEAD },
                color = colorOf(long, part),
                onList = { reading = -1 },
                onDone = {
                    setRead(read + part.id)
                    if (next != null) open(next.id) else reading = -1
                },
            ),
        )
    }
}

internal enum class Step { READ, HERE, AHEAD }

/** One part of a long book in the reader: [next] is where "done" leads (its place in the paath, its name), null at the end. */
internal class ChapterNav(
    val title: String,
    val next: Pair<String, String>?,
    /** The whole paath, a step for each part. */
    val steps: List<Step>,
    val color: Color,
    val onList: () -> Unit,
    val onDone: () -> Unit,
)

/** One row of the reader list. */
internal sealed interface Row_ {
    data class Head(val ch: Int) : Row_
    data class V(val ch: Int, val verse: Verse, val firstProse: Boolean) : Row_
    data object End : Row_
}

internal fun chapterTitle(book: Book, i: Int, lang: String): String =
    if (lang == "en" && book.id == DURGA && i in DURGA_ADHYAYS) "Chapter ${i - DURGA_ADHYAYS.first + 1}" else book.chapters[i].title.pick(lang)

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
                    BookObject(book.id, 52.dp, 70.dp, elevation = 8.dp)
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

/** पाठ-माला for long books: dohas (Sundarkand) or every tenth shloka as beads; tap and read from there. */
@Composable
internal fun MalaDialog(book: Book, rows: List<Row_>, accent: Color, onDismiss: () -> Unit, onGo: (Int) -> Unit) {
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
internal fun AboutText(text: String, modifier: Modifier = Modifier) {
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
