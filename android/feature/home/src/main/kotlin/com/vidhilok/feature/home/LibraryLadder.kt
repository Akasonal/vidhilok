package com.vidhilok.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.SecondaryButton
import com.vidhilok.core.designsystem.TiroFamily
import com.vidhilok.core.designsystem.Vidhilok
import kotlinx.coroutines.launch

/*
 * Granth Sangrah (design v11): a search box, then one card per deity stacked like a ladder: as you
 * scroll, the cards already passed stay at the top as steps; tap a step to go back to it.
 * Search finds a book by its name in Hindi or English letters, by other common names, by deity or
 * by day, and forgives small spelling mistakes.
 */

private object LibTx {
    val search = Localized("ग्रन्थ, देवता वा दिन खोजू · Hindi / English", "ग्रंथ, देवता या दिन खोजें · Hindi / English", "Search a book, deity or day")
    val books = Localized("ग्रन्थ", "ग्रंथ", "books")
    val found = Localized("ग्रन्थ भेटल", "ग्रंथ मिले", "found")
    val resultsFor = Localized("लेल परिणाम:", "के लिए नतीजे:", "→")
    val notFound = Localized("नहि भेटल", "नहीं मिला", "— nothing found")
    val tryOther = Localized("दोसर नाम वा देवताक नाम लिखि कऽ देखू", "दूसरा नाम या देवता का नाम लिखकर देखें", "Try another name, or the deity's name")
    val recent = Localized("हालमे खोजल", "हाल में खोजा", "RECENT")
    val popular = Localized("सब पढ़ैत छथि", "सब पढ़ते हैं", "POPULAR")
    val read = Localized("पढ़ू", "पढ़ें", "Read")
    val popularList = listOf(
        Localized("hanuman chalisa", "hanuman chalisa", "hanuman chalisa"),
        Localized("दुर्गा सप्तशती", "दुर्गा सप्तशती", "durga saptashati"),
        Localized("सत्यनारायण कथा", "सत्यनारायण कथा", "satyanarayan katha"),
        Localized("मधुश्रावणी", "मधुश्रावणी", "madhushravani"),
    )
}

/** Other names and English-letter spellings, so a search for any of them finds the book. */
private val ALIASES = mapOf(
    "hanuman-chalisa" to "hanuman chalisa hanumaan chaleesa",
    "bajrang-baan" to "bajrang baan bajrangbaan bajrang ban",
    "sundarkand" to "sundarkand sunderkand sundar kand ramayan सुन्दरकाण्ड",
    "shiv-chalisa" to "shiv chalisa shiva chaleesa",
    "shiv-stuti" to "shiv stuti shiva stuti ashutosh",
    "durga-saptashati" to "durga saptashati durga path chandi path devi mahatmya चंडी पाठ चण्डी दुर्गा पाठ",
    "ganesh-stuti" to "ganesh stuti ganpati vinayak गणपति",
    "aditya-hridayam" to "aditya hridayam surya hriday",
    "vishnu-sahasranama" to "vishnu sahasranam sahasranamam sahastranam",
    "satyanarayan-katha" to "satyanarayan katha satyanarayan vrat satya narayan",
    "sama-chakeva" to "sama chakeva chakewa mithila",
    "jitiya-vrat-katha" to "jitiya vrat katha jivitputrika jiutia mithila",
    "madhushravani" to "madhushravani madhusravani madhushrawani madhu shravani vrat katha mithila nag",
)

/** The cards of the ladder, in order. */
private val LADDER = listOf(Deity.HANUMAN, Deity.SHIV, Deity.DEVI, Deity.GANESH, Deity.SURYA, Deity.VISHNU, Deity.SATYA, Deity.MITHILA)

/** One line about books that are alone on their card. */
private val BLURBS = mapOf(
    "durga-saptashati" to Localized("माँ दुर्गाक महिमा, नवरात्रिक पाठ", "माँ दुर्गा की महिमा, नवरात्रि का पाठ", "Maa Durga's glory, the Navratri paath"),
    "ganesh-stuti" to Localized("सब शुभ काजसँ पहिने", "हर शुभ काम से पहले", "Before every auspicious work"),
    "aditya-hridayam" to Localized("श्री रामकेँ अगस्त्य मुनिक उपदेश", "श्री राम को अगस्त्य मुनि का उपदेश", "Sage Agastya's teaching to Shri Ram"),
    "vishnu-sahasranama" to Localized("भगवान विष्णुक हजार नाम", "भगवान विष्णु के हज़ार नाम", "The thousand names of Lord Vishnu"),
    "satyanarayan-katha" to Localized("पूर्णिमा पर घर-घरक कथा", "पूर्णिमा पर घर-घर की कथा", "The katha of every home on Purnima"),
)

/** "Tuesday's paath" in each language. */
internal fun dayPaathOf(day: Int, lang: String): String {
    val d = Tx.daysFull[day].pick(lang)
    return when (lang) { "hi" -> "$d का पाठ"; "mai" -> "${d}क पाठ"; else -> "$d's paath" }
}

private fun daysOf(id: String) = DAY_BOOKS.indices.filter { id in DAY_BOOKS[it] }

private fun Localized.all() = listOfNotNull(mai, hi, en)

/** Edit distance: how many letters must change to turn one word into the other. */
private fun lev(a: String, b: String): Int {
    val m = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        var prev = m[0]
        m[0] = i
        for (j in 1..b.length) {
            val tmp = m[j]
            m[j] = minOf(m[j] + 1, m[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
            prev = tmp
        }
    }
    return m[b.length]
}

/** A search result: [why] says what matched when it was not the name (a deity or a day); [fixed]: found despite a spelling slip. */
data class Hit(val book: BookSummary, val score: Int, val why: String?, val fixed: Boolean)

fun searchBooks(query: String, books: List<BookSummary>, lang: String): List<Hit> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    val qs = q.replace(" ", "")
    return books.mapNotNull { b ->
        val titles = b.title.all().map { it.lowercase() }
        val alias = ALIASES[b.id].orEmpty()
        val words = (titles.joinToString(" ") + " " + alias).split(Regex("\\s+")).filter { it.isNotBlank() }
        val deity = lookOf(b.id).deity
        val deityNames = deity.title.all() + daysOf(b.id).flatMap { Tx.gods[it].all() }
        val days = daysOf(b.id)
        var why: String? = null
        var fixed = false
        val score = when {
            titles.any { it.startsWith(q) } || alias.startsWith(q) -> 100
            words.any { it.startsWith(q) } -> 85
            titles.any { it.contains(q) } || alias.replace(" ", "").contains(qs) || titles.any { it.replace(" ", "").contains(qs) } -> 70
            deityNames.any { it.lowercase().startsWith(q) || it.lowercase().contains(q) } -> { why = deity.title.pick(lang); 50 }
            days.any { d -> (Tx.daysFull[d].all() + Tx.daysShort[d].all()).any { it.lowercase().startsWith(q) } } -> {
                why = days.first { d -> (Tx.daysFull[d].all() + Tx.daysShort[d].all()).any { it.lowercase().startsWith(q) } }.let { dayPaathOf(it, lang) }
                45
            }
            q.length >= 4 && words.any { w -> lev(q, w.take(q.length + 1)) <= 2 || lev(q, w) <= 2 } -> { fixed = true; 30 }
            else -> 0
        }
        if (score > 0) Hit(b, score, why, fixed) else null
    }.sortedByDescending { it.score }
}

@Composable
fun LibraryTab(
    state: Load<List<BookSummary>>,
    onLoad: () -> Unit,
    onOpen: (String) -> Unit,
    onOpenMithila: () -> Unit,
    lastChapterOf: (String) -> Int = { -1 },
    started: (String) -> Boolean = { false },
    startSearch: Boolean = false,
    onSearchStarted: () -> Unit = {},
    initialQuery: String = "",
) {
    LaunchedEffect(Unit) { onLoad() }
    val lang = appLanguage()
    val p = Vidhilok.palette
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var focused by remember { mutableStateOf(false) }
    val recent = remember { mutableStateListOf<String>() }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val searching = focused || query.isNotEmpty()
    BackHandler(enabled = searching) { query = ""; focusManager.clearFocus() }
    LaunchedEffect(startSearch) {
        if (startSearch) { runCatching { focus.requestFocus() }; onSearchStarted() }
    }
    val scroll = rememberScrollState()
    var headH by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().background(p.ivory).windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Column(Modifier.onSizeChanged { headH = it.height }) {
                Text(Tx.title.pick(lang), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = p.ink, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp))
                SearchBox(query, { query = it }, focused, lang, Modifier.focusRequester(focus).onFocusChanged { focused = it.isFocused }) {
                    query = ""
                }
            }
            when {
                state == Load.Loading -> Note(stringResource(R.string.please_wait))
                state == Load.NoNetwork || state == Load.Error -> Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Note(stringResource(if (state == Load.NoNetwork) R.string.no_network_body else R.string.error_body))
                    SecondaryButton(stringResource(R.string.retry), onClick = onLoad)
                }
                state is Load.Ready && searching -> SearchResults(
                    query, state.value, lang, recent,
                    onPick = { query = it },
                    onOpen = { id ->
                        val q = query.trim()
                        if (q.isNotEmpty()) { recent.remove(q); recent.add(0, q); if (recent.size > 4) recent.removeAt(4) }
                        onOpen(id)
                    },
                )
                state is Load.Ready -> {
                    val books = state.value
                    val cards = LADDER.mapNotNull { d -> books.filter { lookOf(it.id).deity == d }.takeIf { it.isNotEmpty() }?.let { d to it } } +
                        // Books whose deity has no card yet go on a card of their own at the end.
                        books.filter { lookOf(it.id).deity !in LADDER }.groupBy { lookOf(it.id).deity }.toList()
                    val stepPx = with(density) { STEP_DP.dp.toPx() }
                    val cardPx = with(density) { (CARD_DP + GAP_DP).dp.toPx() }
                    Box {
                        Column {
                            cards.forEachIndexed { i, (deity, list) ->
                                LadderCard(
                                    deity, list, lang, started, onOpen,
                                    wheel = deity == Deity.MITHILA,
                                    onHeader = {
                                        // A card stacked as a step: go back to it. Otherwise the Mithila card opens the festival wheel.
                                        val back = (headH + i * cardPx - i * stepPx).toInt().coerceAtLeast(0)
                                        if (scroll.value > back + 4) scope.launch { scroll.animateScrollTo(back) }
                                        else if (deity == Deity.MITHILA) onOpenMithila()
                                    },
                                    modifier = Modifier
                                        .padding(start = 12.dp, end = 12.dp, bottom = GAP_DP.dp)
                                        .zIndex(i.toFloat())
                                        .graphicsLayer {
                                            // Stick at step i once scrolled past; shrink a little as the next card covers it.
                                            fun top(k: Int) = headH + k * cardPx
                                            fun lift(k: Int) = maxOf(0f, scroll.value + k * stepPx - top(k))
                                            translationY = lift(i)
                                            if (i + 1 < cards.size) {
                                                val gap = (top(i + 1) + lift(i + 1)) - (top(i) + lift(i))
                                                val k = (1 - (gap - stepPx) / (cardPx - stepPx)).coerceIn(0f, 1f)
                                                scaleX = 1 - k * 0.05f; scaleY = scaleX
                                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                                            }
                                        },
                                    dim = {
                                        if (i + 1 >= cards.size) 0f else {
                                            fun top(k: Int) = headH + k * cardPx
                                            fun lift(k: Int) = maxOf(0f, scroll.value + k * stepPx - top(k))
                                            val gap = (top(i + 1) + lift(i + 1)) - (top(i) + lift(i))
                                            (1 - (gap - stepPx) / (cardPx - stepPx)).coerceIn(0f, 1f) * 0.18f
                                        }
                                    },
                                )
                            }
                            // Room for the last card to rise to its step.
                            Spacer(Modifier.height(((cards.size - 1) * STEP_DP + 60).dp.coerceAtMost(330.dp)))
                        }
                    }
                }
            }
        }
    }
}

private const val CARD_DP = 176
private const val GAP_DP = 12
private const val STEP_DP = 42

@Composable
private fun SearchBox(value: String, onChange: (String) -> Unit, on: Boolean, lang: String, modifier: Modifier, onClear: () -> Unit) {
    val p = Vidhilok.palette
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)
            .fillMaxWidth()
            .shadow(if (on) 8.dp else 1.dp, RoundedCornerShape(16.dp), spotColor = if (on) Saffron else Color(0xFF0F1E4A))
            .clip(RoundedCornerShape(16.dp))
            .background(p.paper)
            .border(1.5.dp, if (on) Saffron else Color.Transparent, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LineIconView(LineIcon.SEARCH, p.muted, Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(LibTx.search.pick(lang), fontSize = 14.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(
                value, onChange, singleLine = true, cursorBrush = SolidColor(Saffron),
                textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.ink),
                modifier = modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Box(Modifier.size(20.dp).clip(CircleShape).background(Color(0xFFEEF1F6)).clickable(onClick = onClear), contentAlignment = Alignment.Center) {
                Text("✕", fontSize = 11.sp, color = Color(0xFF454E6A))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchResults(query: String, books: List<BookSummary>, lang: String, recent: List<String>, onPick: (String) -> Unit, onOpen: (String) -> Unit) {
    val p = Vidhilok.palette
    Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 24.dp)) {
        if (query.isBlank()) {
            if (recent.isNotEmpty()) {
                Label(LibTx.recent.pick(lang))
                FlowRow(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    recent.forEach { Suggestion(it) { onPick(it) } }
                }
            }
            Label(LibTx.popular.pick(lang))
            FlowRow(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (LibTx.popularList.map { it.pick(lang) } + Tx.daysFull[1].pick(lang)).forEach { s -> Suggestion(s) { onPick(s) } }
            }
            return@Column
        }
        val hits = remember(query, books, lang) { searchBooks(query, books, lang) }
        if (hits.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("\"${query.trim()}\" ${LibTx.notFound.pick(lang)}", fontSize = 13.sp, color = p.muted)
                Text(LibTx.tryOther.pick(lang), fontSize = 12.sp, color = p.muted)
            }
            return@Column
        }
        if (hits.first().fixed) {
            Text(
                buildAnnotatedString {
                    append("\"${query.trim()}\" ${LibTx.resultsFor.pick(lang)} ")
                    withStyle(SpanStyle(color = SaffronDeep, fontWeight = FontWeight.Bold)) { append(hits.first().book.title.pick(lang)) }
                },
                fontSize = 12.sp, color = p.ink, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 4.dp),
            )
        }
        Label("${num(hits.size, lang)} ${LibTx.found.pick(lang)}")
        hits.forEach { h -> ResultRow(h, query, lang) { onOpen(h.book.id) } }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.4.sp, color = Vidhilok.palette.muted, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 6.dp))
}

@Composable
private fun Suggestion(text: String, onClick: () -> Unit) {
    val p = Vidhilok.palette
    Text(
        text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.ink, maxLines = 1,
        modifier = Modifier.shadow(1.dp, CircleShape).clip(CircleShape).background(p.paper).clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 4.dp),
    )
}

private val Mark = Color(0xFFFFE2BE)

/** [text] with the part matching [q] highlighted. */
private fun marked(text: String, q: String) = buildAnnotatedString {
    val i = text.lowercase().indexOf(q.trim().lowercase())
    if (q.isBlank() || i < 0) { append(text); return@buildAnnotatedString }
    append(text.substring(0, i))
    withStyle(SpanStyle(background = Mark)) { append(text.substring(i, i + q.trim().length)) }
    append(text.substring(i + q.trim().length))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultRow(h: Hit, q: String, lang: String, onClick: () -> Unit) {
    val p = Vidhilok.palette
    val b = h.book
    val d = lookOf(b.id).deity
    val day = daysOf(b.id).firstOrNull()
    Row(
        Modifier
            .padding(bottom = 8.dp)
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(p.paper)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookObject(b.id, 36.dp, 48.dp, elevation = 4.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(marked(b.title.pick(lang), q), fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(bookMeta(b, lang), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = p.muted, maxLines = 1)
            Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Tag(d.title.pick(lang), lerp2(d), d.c3, marked = h.why == d.title.pick(lang))
                if (day != null) Tag(Tx.daysFull[day].pick(lang), Color(0xFFEEF2F7), Color(0xFF454E6A), marked = h.why == dayPaathOf(day, lang))
            }
        }
        Text(
            LibTx.read.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
            modifier = Modifier.clip(CircleShape).background(d.c2).padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

private fun lerp2(d: Deity) = androidx.compose.ui.graphics.lerp(d.c1, Color.White, 0.78f)

@Composable
private fun Tag(text: String, bg: Color, fg: Color, marked: Boolean) {
    Text(
        text, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1,
        modifier = Modifier.clip(CircleShape).background(if (marked) Mark else bg).padding(horizontal = 8.dp, vertical = 1.dp),
    )
}

/** One deity's card on the ladder. [wheel]: the Mithila card, whose header opens the festival wheel. */
@Composable
private fun LadderCard(
    deity: Deity,
    books: List<BookSummary>,
    lang: String,
    started: (String) -> Boolean,
    onOpen: (String) -> Unit,
    wheel: Boolean,
    onHeader: () -> Unit,
    modifier: Modifier,
    dim: () -> Float,
) {
    val shape = RoundedCornerShape(22.dp)
    val emblem = lookOf(books.first().id).emblem
    Box(
        modifier
            .fillMaxWidth()
            .height(CARD_DP.dp)
            .shadow(10.dp, shape, spotColor = Color.Black)
            .clip(shape)
            .background(Brush.linearGradient(listOf(deity.c3, deity.c2, deity.c1), start = androidx.compose.ui.geometry.Offset(-200f, 0f), end = androidx.compose.ui.geometry.Offset(1400f, 700f)))
            .drawWithContent { drawContent(); drawRect(Color.Black.copy(alpha = dim())) },
    ) {
        EmblemIcon(emblem, Color.White.copy(alpha = 0.16f), Modifier.align(Alignment.BottomEnd).padding().size(150.dp).graphicsLayer { translationX = 18 * density; translationY = 22 * density }, strokeWidth = 2.6f)
        Column {
            Row(
                Modifier.fillMaxWidth().height(44.dp).clickable(onClick = onHeader).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = 0.17f)), contentAlignment = Alignment.Center) {
                    EmblemIcon(emblem, Color.White, Modifier.size(17.dp), strokeWidth = 3.4f)
                }
                Spacer(Modifier.width(10.dp))
                Text(deity.title.pick(lang), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                Text(
                    if (wheel) "${Tx.wheel.pick(lang)} ›" else "${num(books.size, lang)} ${LibTx.books.pick(lang)}",
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White,
                    modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.17f)).padding(horizontal = 9.dp, vertical = 1.dp),
                )
            }
            if (books.size > 1) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    books.forEach { b ->
                        Column(Modifier.width(62.dp).clickable(interactionSource = null, indication = null) { onOpen(b.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            BookObject(b.id, 58.dp, 78.dp, ribbon = started(b.id), elevation = 6.dp)
                            Text(
                                b.title.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 9.dp),
                            )
                        }
                    }
                }
            } else {
                val b = books.first()
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(b.id) }.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookObject(b.id, 62.dp, 84.dp, ribbon = started(b.id), elevation = 6.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(b.title.pick(lang), fontFamily = TiroFamily, fontSize = 16.sp, lineHeight = 22.sp, color = Color.White)
                        Text(
                            listOfNotNull(BLURBS[b.id]?.pick(lang), bookMeta(b, lang)).joinToString(" · "),
                            fontSize = 12.sp, lineHeight = 17.sp, color = Color.White.copy(alpha = 0.92f), maxLines = 3,
                        )
                        Text(
                            LibTx.read.pick(lang) + " ›", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = deity.c3,
                            modifier = Modifier.padding(top = 8.dp).clip(CircleShape).background(Color.White).padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
