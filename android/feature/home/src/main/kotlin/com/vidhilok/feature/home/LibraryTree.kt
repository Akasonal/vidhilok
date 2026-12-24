package com.vidhilok.feature.home

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.SecondaryButton
import com.vidhilok.core.designsystem.Vidhilok
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The Library (design/library-tree-v2.html, locked): a Kalpavriksha that grows a leaf for every
 * chapter or paath read and a flower for every book finished, then eight deity buttons. Tapping a
 * deity (or its branch on the tree) opens a lotus, and that deity's books rise out of it like
 * petals, each card showing its leaves and Start / Continue / Done. Today's deity starts open.
 * The search button turns the screen into the book search (LibrarySearch.kt).
 */

// ───────────────────────── words ─────────────────────────

private object TreeTx {
    val yourTree = Localized("अहाँक कल्पवृक्ष", "आपका कल्पवृक्ष", "Your Kalpavriksha")
    val leaves = Localized("पात", "पत्ते", "leaves")
    val flowers = Localized("फूल", "फूल", "flowers")
    val share = Localized("पठाउ", "शेयर", "Share")
    val nextLeaf = Localized("अगिला पात", "अगला पत्ता", "Next leaf")
    val tapDeity = Localized("देवताकेँ छुऊ, ग्रन्थ फुलायत", "देवता छुएँ, ग्रंथ खिलेंगे", "Tap a deity")
    val today = Localized("आइ", "आज", "Today")
    val start = Localized("शुरू करू", "शुरू करें", "Start")
    val done = Localized("✿ पूर्ण", "✿ पूर्ण", "✿ Done")
    val wheel = Localized("पावनि-चक्र देखू", "पर्व-चक्र देखें", "See the festival wheel")
    val stages = listOf(
        Localized("अंकुर", "अंकुर", "Ankur · sprout"),
        Localized("पौधा", "पौधा", "Paudha · sapling"),
        Localized("तरुवर", "तरुवर", "Taruvar · young tree"),
        Localized("वृक्ष", "वृक्ष", "Vriksha · tree"),
        Localized("कल्पवृक्ष", "कल्पवृक्ष", "Kalpavriksha"),
    )

    fun toNext(left: String, stage: String, lang: String) = when (lang) {
        "mai" -> "$stage धरि आओर $left पात"
        "hi" -> "$stage तक $left पत्ते और"
        else -> "$left more leaves to $stage"
    }

    fun shareText(n: String, f: String, lang: String) = when (lang) {
        "mai" -> "हमर कल्पवृक्ष पर $n पात आ $f फूल खिलल अछि · विधिलोक"
        "hi" -> "मेरे कल्पवृक्ष पर $n पत्ते और $f फूल खिले हैं · विधिलोक"
        else -> "My Kalpavriksha has $n leaves and $f flowers · Vidhilok"
    }
}

/** Leaves needed for each stage of the tree. */
private val STAGE_AT = listOf(0, 10, 30, 80, 200)

private fun stageOf(n: Int) = STAGE_AT.indexOfLast { n >= it }.coerceAtLeast(0)

// ───────────────────────── colours (from the design) ─────────────────────────

private val TInk = Color(0xFF1C1A26)
private val TMuted = Color(0xFF8F889A)
private val TGrey = Color(0xFF6B6577)
private val TLine = Color(0xFFEFE6D6)
private val TGold = Color(0xFF9A6B1F)
private val TGoldBg = Color(0xFFFBF0DA)
private val TGoldLine = Color(0xFFEBD8B0)
private val TGoldWarm = Color(0xFFD9B26A)
private val TLeafGreen = Color(0xFF4F7A52)
private val TLeaf = Color(0xFF7FA67A)
private val TBud = Color(0xFFCDBA92)
private val TYellow = Color(0xFFF2C14E)
private val TYellowEdge = Color(0xFFB8862B)
private val LEAF_TONES = listOf(Color(0xFF7FA67A), Color(0xFF94B98A), Color(0xFF6A976C), Color(0xFFA5C497))

/** A deity on the tree: its button and branch. Deity colours are only for medallions, petals and flowers. */
private class Branch(val name: Localized, val why: Localized, val tint: Color, val c1: Color, val c2: Color, val at: Offset, val y0: Float)

private val BRANCHES = linkedMapOf(
    Deity.HANUMAN to Branch(
        Localized("हनुमान जी", "हनुमान जी", "Hanuman ji"), Localized("संकटमोचन · मंगल आ शनि दिन", "संकटमोचन · मंगल, शनि", "Sankatmochan · Tue, Sat"),
        Color(0xFFFBE5D3), Color(0xFFF7B98A), Color(0xFFC2551E), Offset(60f, 130f), 184f,
    ),
    Deity.SHIV to Branch(
        Localized("महादेव", "शिव जी", "Shiv ji"), Localized("भोलेनाथ · सोम दिन", "भोलेनाथ · सोमवार", "Bholenath · Monday"),
        Color(0xFFE6E9F8), Color(0xFFAFC3EE), Color(0xFF3E5DA8), Offset(86f, 84f), 164f,
    ),
    Deity.DEVI to Branch(
        Localized("देवी", "देवी", "Devi"), Localized("माँ दुर्गा · शुक्र दिन, नवरात्रि", "माँ दुर्गा · शुक्रवार, नवरात्रि", "Maa Durga · Friday, Navratri"),
        Color(0xFFF9E3EA), Color(0xFFF2AFBD), Color(0xFFB23A58), Offset(136f, 52f), 152f,
    ),
    Deity.GANESH to Branch(
        Localized("गणेश जी", "गणेश जी", "Ganesh ji"), Localized("विघ्नहर्ता · बुध दिन", "विघ्नहर्ता · बुधवार", "Vighnaharta · Wednesday"),
        Color(0xFFE3F2E8), Color(0xFFF6C77E), Color(0xFF2F8A57), Offset(186f, 50f), 152f,
    ),
    Deity.SURYA to Branch(
        Localized("सूर्य देव", "सूर्य देव", "Surya Dev"), Localized("रवि दिन · भोरक अर्घ्य", "रविवार · सुबह का अर्घ्य", "Sunday · morning arghya"),
        Color(0xFFFBEBD2), Color(0xFFF8CF7A), Color(0xFFC76A1E), Offset(234f, 80f), 162f,
    ),
    Deity.VISHNU to Branch(
        Localized("विष्णु भगवान", "विष्णु भगवान", "Lord Vishnu"), Localized("श्री हरि · बृहस्पति दिन, एकादशी", "श्री हरि · गुरुवार, एकादशी", "Shri Hari · Thursday, Ekadashi"),
        Color(0xFFE5EAF8), Color(0xFFF3D27E), Color(0xFF3B55A8), Offset(262f, 126f), 182f,
    ),
    Deity.SATYA to Branch(
        Localized("सत्यनारायण", "सत्यनारायण", "Satyanarayan"), Localized("पूर्णिमाक कथा", "पूर्णिमा की कथा", "The Purnima katha"),
        Color(0xFFF7EDD2), Color(0xFFF6D98C), Color(0xFFA9761A), Offset(214f, 128f), 174f,
    ),
    Deity.MITHILA to Branch(
        Localized("मिथिला", "मिथिला", "Mithila"), Localized("अपन परम्पराक कथा", "अपनी परंपरा की कथाएँ", "Katha of our own tradition"),
        Color(0xFFFBE6DF), Color(0xFFF2A99A), Color(0xFFB0402F), Offset(106f, 128f), 176f,
    ),
)

/** The buttons' order: Hanuman, Shiv, Devi, Ganesh / Surya, Vishnu, Satyanarayan, Mithila. */
private val TREE_ORDER = BRANCHES.keys.toList()

/** Today's deity: the deity of the day's first paath (Thursday → Vishnu). */
private fun deityOfToday(date: LocalDate = LocalDate.now()): Deity = lookOf(DAY_BOOKS[date.dayOfWeek.value - 1].first()).deity

// ───────────────────────── reading progress ─────────────────────────

/**
 * How far a book is read. [total] is known only for books whose chapters we can count from the
 * saved last chapter (Durga Saptashati: 13 adhyay, Sundarkand: 60 doha); for the others one
 * opened paath is one leaf and the card says Start or Continue.
 */
private class Progress(val done: Int, val total: Int?, val started: Boolean = done > 0) {
    val complete get() = total != null && done >= total
    val slots get() = total ?: maxOf(done, 1)
}

private fun progressOf(id: String, last: Int, started: Boolean): Progress {
    fun counted(range: IntRange) = Progress(
        when { last > range.last -> range.count(); last in range -> last - range.first; else -> 0 },
        range.count(),
        started || last >= 0,
    )
    return when (id) {
        DURGA -> counted(DURGA_ADHYAYS)
        SUNDARKAND -> counted(SUNDAR_DOHAS)
        else -> Progress(if (started || last >= 0) 1 else 0, null)
    }
}

// ───────────────────────── the tab ─────────────────────────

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
    var searchOpen by rememberSaveable { mutableStateOf(initialQuery.isNotEmpty()) }
    var focused by remember { mutableStateOf(false) }
    val recent = remember { mutableStateListOf<String>() }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val closeSearch = { query = ""; searchOpen = false; focusManager.clearFocus() }
    BackHandler(enabled = searchOpen) { closeSearch() }
    LaunchedEffect(startSearch) {
        if (startSearch) { searchOpen = true; onSearchStarted() }
    }
    LaunchedEffect(searchOpen) {
        if (searchOpen && initialQuery.isEmpty()) { delay(60); runCatching { focus.requestFocus() } }
    }
    val scroll = rememberScrollState()

    Column(Modifier.fillMaxSize().background(p.ivory).windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            // The bar: title and the search button (✕ while searching).
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(Tx.title.pick(lang), fontSize = 21.sp, fontWeight = FontWeight.Bold, color = p.ink, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, Color(0xFFEEE7DC), RoundedCornerShape(12.dp))
                        .clickable { if (searchOpen) closeSearch() else searchOpen = true },
                    contentAlignment = Alignment.Center,
                ) {
                    if (searchOpen) Text("✕", fontSize = 15.sp, color = TGrey) else LineIconView(LineIcon.SEARCH, TGrey, Modifier.size(18.dp))
                }
            }
            if (searchOpen) {
                SearchBox(query, { query = it }, focused, lang, Modifier.focusRequester(focus).onFocusChanged { focused = it.isFocused }) { query = "" }
            }
            when {
                state == Load.Loading -> Note(stringResource(R.string.please_wait))
                state == Load.NoNetwork || state == Load.Error -> Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Note(stringResource(if (state == Load.NoNetwork) R.string.no_network_body else R.string.error_body))
                    SecondaryButton(stringResource(R.string.retry), onClick = onLoad)
                }
                state is Load.Ready && searchOpen -> SearchResults(
                    query, state.value, lang, recent,
                    onPick = { query = it },
                    onOpen = { id ->
                        val q = query.trim()
                        if (q.isNotEmpty()) { recent.remove(q); recent.add(0, q); if (recent.size > 4) recent.removeAt(4) }
                        onOpen(id)
                    },
                )
                state is Load.Ready -> TreeLibrary(state.value, lang, lastChapterOf, started, onOpen, onOpenMithila)
            }
        }
    }
}

// ───────────────────────── the page ─────────────────────────

@Composable
private fun TreeLibrary(
    books: List<BookSummary>,
    lang: String,
    lastChapterOf: (String) -> Int,
    started: (String) -> Boolean,
    onOpen: (String) -> Unit,
    onOpenMithila: () -> Unit,
) {
    val ctx = LocalContext.current
    val still = remember { stillPhone(ctx) }
    val today = remember { deityOfToday() }
    var sel by rememberSaveable { mutableStateOf(today) }
    val shelves = remember(books) {
        val ordered = books.sortedBy { BOOK_ORDER.indexOf(it.id).let { i -> if (i < 0) Int.MAX_VALUE else i } }
        TREE_ORDER.associateWith { d -> ordered.filter { lookOf(it.id).deity == d } }
    }
    val prog = books.associate { it.id to progressOf(it.id, lastChapterOf(it.id), started(it.id)) }
    val leavesOf: (Deity) -> Int = { d -> shelves[d].orEmpty().sumOf { prog[it.id]?.done ?: 0 } }
    val leaves = prog.values.sumOf { it.done }
    val flowers = prog.values.count { it.complete }
    val blossomInView = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    // One clock for the tree's sway and the buds' breathing (stopped when the phone's animations are off).
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(still) {
        if (still) return@LaunchedEffect
        val t0 = withFrameMillis { it }
        while (true) withFrameMillis { time = (it - t0) / 1000f }
    }

    TreeCard(
        shelves, prog, leaves, flowers, lang, { time }, still,
        next = nextLeaf(books, prog, started, today, shelves),
        lastChapterOf = lastChapterOf,
        onOpen = onOpen,
        onShare = {
            val text = TreeTx.shareText(num(leaves, lang), num(flowers, lang), lang)
            runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null)) }
        },
        onBranch = { d ->
            sel = d
            scope.launch { delay(80); runCatching { blossomInView.bringIntoView() } }
        },
    )

    // "Tap a deity" with a gold line running out to the right.
    Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(TreeTx.tapDeity.pick(lang), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = TInk)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(TGoldWarm, TGoldWarm.copy(alpha = 0f)))))
    }

    Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TREE_ORDER.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { d ->
                    DeityButton(d, lang, leavesOf(d), on = d == sel, isToday = d == today, Modifier.weight(1f)) { sel = d }
                }
            }
        }
    }

    Box(Modifier.bringIntoViewRequester(blossomInView)) {
        key(sel) {
            Blossom(sel, shelves[sel].orEmpty(), prog, leavesOf(sel), lang, still, onOpen, if (sel == Deity.MITHILA) onOpenMithila else null)
        }
    }
    Spacer(Modifier.height(20.dp))
}

/** The book to read next: one in progress (counted books first), else today's first book. */
private fun nextLeaf(books: List<BookSummary>, prog: Map<String, Progress>, started: (String) -> Boolean, today: Deity, shelves: Map<Deity, List<BookSummary>>): BookSummary? =
    books.filter { started(it.id) && prog[it.id]?.complete != true }.sortedByDescending { prog[it.id]?.total != null }.firstOrNull()
        ?: shelves[today]?.firstOrNull()

// ───────────────────────── the tree card ─────────────────────────

@Composable
private fun TreeCard(
    shelves: Map<Deity, List<BookSummary>>,
    prog: Map<String, Progress>,
    leaves: Int,
    flowers: Int,
    lang: String,
    time: () -> Float,
    still: Boolean,
    next: BookSummary?,
    lastChapterOf: (String) -> Int,
    onOpen: (String) -> Unit,
    onShare: () -> Unit,
    onBranch: (Deity) -> Unit,
) {
    val shape = RoundedCornerShape(26.dp)
    val stage = stageOf(leaves)
    Column(
        Modifier
            .padding(start = 14.dp, end = 14.dp, top = 4.dp)
            .fillMaxWidth()
            .shadow(10.dp, shape, spotColor = Color(0x666B4A22), ambientColor = Color.Transparent)
            .clip(shape)
            .drawBehind {
                drawRect(Color.White)
                drawRect(
                    Brush.radialGradient(
                        0f to Color(0xFFFFF6E0), .55f to Color(0xFFFCF6EA), 1f to Color.White,
                        center = Offset(size.width / 2, size.height * .36f), radius = size.width * .7f,
                    ),
                )
            }
            .border(1.dp, TLine, shape)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(TreeTx.yourTree.pick(lang).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, color = TGold, modifier = Modifier.weight(1f))
            Pill(TreeTx.stages[stage].pick(lang))
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(320f / 250f)
                .pointerInput(shelves) {
                    detectTapGestures { pos ->
                        val k = size.width / 320f
                        val x = pos.x / k; val y = pos.y / k
                        BRANCHES.entries
                            .filter { shelves[it.key].orEmpty().isNotEmpty() }
                            .minByOrNull { hypot(it.value.at.x - x, it.value.at.y - y) }
                            ?.takeIf { hypot(it.value.at.x - x, it.value.at.y - y) < 36f }
                            ?.let { onBranch(it.key) }
                    }
                },
        ) {
            scale(size.width / 320f, size.width / 320f, Offset.Zero) { drawKalpavriksha(shelves, prog, if (still) 0f else time(), still) }
        }
        // leaves · flowers · share
        Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(15.dp)) { drawLeafIcon(TLeaf, null) }
            Spacer(Modifier.width(5.dp))
            Text(num(leaves, lang), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TInk)
            Text(" " + TreeTx.leaves.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TGrey)
            Spacer(Modifier.width(16.dp))
            Canvas(Modifier.size(15.dp)) { drawFlowerIcon() }
            Spacer(Modifier.width(5.dp))
            Text(num(flowers, lang), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TInk)
            Text(" " + TreeTx.flowers.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TGrey)
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.clip(CircleShape).background(Color.White).border(1.dp, Color(0xFFDCEBDF), CircleShape).clickable(onClick = onShare)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(15.dp)) { drawChatIcon(Color(0xFF1F8A4C)) }
                Spacer(Modifier.width(5.dp))
                Text(TreeTx.share.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1F8A4C))
            }
        }
        // progress to the next stage
        if (stage < STAGE_AT.lastIndex) {
            val from = STAGE_AT[stage]; val to = STAGE_AT[stage + 1]
            val frac = (leaves - from).toFloat() / (to - from)
            Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFFF0E8D8))) {
                Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(9.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF9DBB8E), Color(0xFF6E9B6C)))))
            }
            Text(
                TreeTx.toNext(num(to - leaves, lang), TreeTx.stages[stage + 1].pick(lang), lang),
                fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TMuted, modifier = Modifier.padding(top = 5.dp),
            )
        }
        // the next leaf
        if (next != null) {
            Row(
                Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).border(1.dp, TLine, RoundedCornerShape(18.dp))
                    .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(TreeTx.nextLeaf.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = TMuted)
                    val spot = readingSpot(next.id, lastChapterOf(next.id), lang)?.first
                    Text(
                        next.title.pick(lang) + (spot?.let { " · $it" } ?: ""),
                        fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TInk, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    Tx.read.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(TInk).clickable { onOpen(next.id) }.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun Pill(text: String) {
    Text(
        text, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = TGold, maxLines = 1,
        modifier = Modifier.clip(CircleShape).background(TGoldBg).border(1.dp, TGoldLine, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

// ───────────────────────── drawing: the tree ─────────────────────────

private val LeafPath = Path().apply {
    moveTo(0f, 1.5f); quadraticTo(4.8f, -3f, 0f, -10.5f); quadraticTo(-4.8f, -3f, 0f, 1.5f); close()
}

private val TrunkPath = Path().apply {
    moveTo(145f, 237f); cubicTo(150f, 212f, 153f, 190f, 154f, 150f); lineTo(166f, 150f); cubicTo(167f, 190f, 170f, 212f, 175f, 237f); close()
}
private val parsedPaths = HashMap<String, Path>()
private fun svgPath(d: String): Path = parsedPaths.getOrPut(d) { PathParser().parsePathString(d).toPath() }

private const val TRUNK_LINES = "M153 236C154 214 156 196 157.5 170M166 232C165 214 164 200 163 184"
private const val THREAD_RED = "M151.2 197q8.8 4.2 17.6 0"
private const val THREAD_GOLD = "M151.5 201.5q8.5 4 17 0"
private const val DIYA = "M-9 0h18c-1.6 5-5 7-9 7s-7.4-2-9-7z"
private const val DIYA_FLAME = "M0-10c3.6 4.4 3.6 7.4 0 10-3.6-2.6-3.6-5.6 0-10z"

private fun bark(x0: Float, x1: Float) = Brush.horizontalGradient(
    0f to Color(0xFF76563A), .55f to Color(0xFFA07D57), 1f to Color(0xFF6A4C31), startX = x0, endX = maxOf(x1, x0 + 1f),
)

/** The whole tree in the design's 320 × 250 box. */
private fun DrawScope.drawKalpavriksha(shelves: Map<Deity, List<BookSummary>>, prog: Map<String, Progress>, time: Float, still: Boolean) {
    val halo = Color(0xFFF6D58E)
    drawCircle(Brush.radialGradient(listOf(halo.copy(alpha = .5f), halo.copy(alpha = 0f)), Offset(160f, 98f), 118f), 118f, Offset(160f, 98f))
    drawOval(Color(0xFFEFE3CC), Offset(160f - 118f, 237f - 11f), Size(236f, 22f))
    drawLine(TGoldWarm, Offset(56f, 237f), Offset(264f, 237f), .8f)
    BRANCHES.values.forEach { b -> drawOval(Color(0xFFE4EDD9).copy(alpha = .55f), Offset(b.at.x - 34f, b.at.y + 2f - 29f), Size(68f, 58f)) }
    BRANCHES.values.forEach { b ->
        val cx = b.at.x; val cy = b.at.y
        val qx = 160f + (cx - 160f) * .22f
        val path = Path().apply { moveTo(160f, b.y0); quadraticTo(qx, cy + 36f, cx, cy) }
        drawPath(path, bark(min(160f, cx), maxOf(160f, cx)), style = Stroke(5f, cap = StrokeCap.Round))
    }
    drawPath(TrunkPath, bark(145f, 175f))
    drawPath(svgPath(TRUNK_LINES), Color(0xFF5A3E26).copy(alpha = .45f), style = Stroke(.8f))
    drawPath(svgPath(THREAD_RED), Color(0xFFC0392B), style = Stroke(2.2f))
    drawPath(svgPath(THREAD_GOLD), TGoldWarm, style = Stroke(1.4f))
    translate(206f, 230f) {
        drawPath(svgPath(DIYA), Color(0xFFD9A441))
        drawPath(svgPath(DIYA), Color(0xFF9A6B1F), style = Stroke(.8f))
        drawPath(svgPath(DIYA_FLAME), Color(0xFFFFC94D))
    }
    TREE_ORDER.forEachIndexed { di, d ->
        val b = BRANCHES.getValue(d)
        val books = shelves[d].orEmpty()
        val done = books.sumOf { prog[it.id]?.done ?: 0 }
        val tot = books.sumOf { prog[it.id]?.slots ?: 1 }
        val show = min(done, 24)
        val buds = min(tot - done, 5).coerceAtLeast(0)
        val pts = (0 until show + buds).map { i ->
            val a = i * 2.39996f + di * .8f
            val r = 4f + 5.6f * sqrt(i.toFloat())
            Triple(b.at.x + r * cos(a), b.at.y + r * sin(a) * .86f, a * 57.2958f + 90f)
        }
        // Each cluster sways from the foot of its own box, out of step with the others.
        val bottom = (pts.maxOfOrNull { it.second } ?: b.at.y) + 2f
        val sway = if (still) 0f else 1.4f * sin(PI.toFloat() * (time + di * .9f) / 7f).let { it * it }
        rotate(sway, Offset(b.at.x, bottom)) {
            pts.forEachIndexed { i, (x, y, deg) ->
                if (i < show) {
                    withTransform({ translate(x, y); rotate(deg, Offset.Zero); scale(1.35f, 1.35f, Offset.Zero) }) {
                        drawPath(LeafPath, LEAF_TONES[(i + di) % 4])
                    }
                } else {
                    val breath = if (still) 1f else 1f - .75f * sin(PI.toFloat() * (time - i * .3f) / 2.4f).let { it * it }
                    drawCircle(Color.White, 1.8f, Offset(x, y))
                    drawCircle(TBud.copy(alpha = breath), 1.8f, Offset(x, y), style = Stroke(.8f))
                }
            }
            books.filter { prog[it.id]?.complete == true }.forEachIndexed { k, _ ->
                translate(b.at.x - 6f + k * 12f, b.at.y - 10f + (k % 2) * 12f) { drawFlower(b.c1, b.c2, 1f) }
            }
        }
    }
}

/** Five petals around a gold heart, at the origin (petal ellipse rx 3.1, ry 4.8 × [k]). */
private fun DrawScope.drawFlower(c1: Color, c2: Color, k: Float) {
    for (p in 0 until 5) {
        rotate(p * 72f, Offset.Zero) {
            val tl = Offset(-3.1f * k, (-4.4f - 4.8f) * k); val sz = Size(6.2f * k, 9.6f * k)
            drawOval(c1, tl, sz)
            drawOval(c2, tl, sz, style = Stroke(.6f * k))
        }
    }
    drawCircle(TYellow, 2.5f * k, Offset.Zero)
    drawCircle(TYellowEdge, 2.5f * k, Offset.Zero, style = Stroke(.5f * k))
}

/** A leaf in a 12 × 15 box (the design's "-6 -12 12 15"); [outline] draws an empty, dashed-free slot instead. */
private fun DrawScope.drawLeafIcon(fill: Color, outline: Color?) {
    val k = min(size.width / 12f, size.height / 15f)
    translate(size.width / 2, size.height / 2 + 4.5f * k) {
        scale(k, k, Offset.Zero) {
            if (outline == null) drawPath(LeafPath, fill) else drawPath(LeafPath, outline, style = Stroke(1f))
        }
    }
}

private fun DrawScope.drawFlowerIcon() {
    val k = size.minDimension / 16f
    translate(size.width / 2, size.height / 2) {
        scale(k, k, Offset.Zero) {
            for (p in 0 until 5) rotate(p * 72f, Offset.Zero) {
                val tl = Offset(-2.5f, -3.6f - 3.8f); val sz = Size(5f, 7.6f)
                drawOval(Color(0xFFF2AFBD), tl, sz); drawOval(Color(0xFFB23A58), tl, sz, style = Stroke(.5f))
            }
            drawCircle(TYellow, 2f, Offset.Zero)
        }
    }
}

/** A chat bubble for "Share". */
private const val CHAT =
    "M12 2a10 10 0 0 0-8.6 15.1L2 22l5-1.3A10 10 0 1 0 12 2zm5.3 14.1c-.2.6-1.3 1.2-1.8 1.2-.5.1-1 .2-3.3-.7-2.8-1.1-4.5-4-4.7-4.2-.1-.2-1.1-1.5-1.1-2.9s.7-2 1-2.3c.3-.3.6-.3.8-.3h.6c.2 0 .4 0 .6.5l.9 2.1c.1.2.1.4 0 .6l-.8 1.1c-.1.1-.3.3-.1.6.2.3.8 1.3 1.7 2.1 1.2 1 2.1 1.3 2.4 1.5.3.1.5.1.6-.1l.9-1.1c.2-.3.4-.2.7-.1l2 1c.3.1.5.2.5.3.1.1.1.6-.1 1.2z"

private fun DrawScope.drawChatIcon(color: Color) {
    scale(size.width / 24f, size.height / 24f, Offset.Zero) { drawPath(svgPath(CHAT), color) }
}

// ───────────────────────── the deity's symbol in a 24 box ─────────────────────────

private class Stroke24(val d: String, val fill: Boolean, val w: Float = 0f, val round: Boolean = true)

private fun circle24(cx: Float, cy: Float, r: Float) = "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0Z"

private val GLYPHS: Map<Deity, List<Stroke24>> by lazy {
    mapOf(
        Deity.HANUMAN to listOf(Stroke24(circle24(12f, 8f, 4.5f), true), Stroke24("M12 12.5V21M9 21h6", false, 2.4f)),
        Deity.SHIV to listOf(Stroke24("M12 3v18M6.5 5c0 4 2.2 6.5 5.5 6.5S17.5 9 17.5 5M12 3l-1.5 2.5h3z", false, 2.2f)),
        Deity.DEVI to listOf(
            Stroke24("M12 4.5c2.3 2.6 2.3 6.4 0 9.6-2.3-3.2-2.3-7 0-9.6z", true),
            Stroke24("M4.5 9.5c3.3 0 6 2 7.5 5-3.8.6-6.6-1.4-7.5-5zM19.5 9.5c-3.3 0-6 2-7.5 5 3.8.6 6.6-1.4 7.5-5zM3.5 16.5c2.6 2 5.5 2.8 8.5 2.8s5.9-.8 8.5-2.8", false, 1.8f, round = false),
        ),
        Deity.GANESH to listOf(Stroke24("M12 3c3 4 6.5 7 6.5 11a6.5 6.5 0 0 1-13 0C5.5 10 9 7 12 3z", true)),
        Deity.SURYA to listOf(
            Stroke24(circle24(12f, 12f, 4.5f), true),
            Stroke24("M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.3 5.3l2.1 2.1M16.6 16.6l2.1 2.1M5.3 18.7l2.1-2.1M16.6 7.4l2.1-2.1", false, 2f),
        ),
        Deity.VISHNU to listOf(
            Stroke24(circle24(12f, 12f, 7.5f), false, 2.2f), Stroke24(circle24(12f, 12f, 2f), true),
            Stroke24("M12 4.5v15M4.5 12h15M6.7 6.7l10.6 10.6M17.3 6.7L6.7 17.3", false, 1.3f, round = false),
        ),
        Deity.SATYA to listOf(
            Stroke24("M7 10h10l-1.5 10h-7z", true),
            Stroke24("M9.5 10V7.5h5V10M12 7.5c0-2.5 1.5-4 3.5-4.5M12 7.5c0-2.5-1.5-4-3.5-4.5", false, 1.8f),
        ),
        Deity.MITHILA to listOf(Stroke24("M3 12c4-5.5 10-5.5 14 0-4 5.5-10 5.5-14 0zM17 12l4.5-3.5v7z", true)),
    )
}

private fun DrawScope.drawGlyph(d: Deity, color: Color) {
    scale(size.width / 24f, size.height / 24f, Offset.Zero) {
        for (g in GLYPHS[d].orEmpty()) {
            if (g.fill) drawPath(svgPath(g.d), color)
            else drawPath(svgPath(g.d), color, style = Stroke(g.w, cap = if (g.round) StrokeCap.Round else StrokeCap.Butt))
        }
    }
}

@Composable
private fun Glyph(d: Deity, color: Color, size: Dp) {
    Canvas(Modifier.size(size)) { drawGlyph(d, color) }
}

// ───────────────────────── the deity buttons ─────────────────────────

@Composable
private fun DeityButton(d: Deity, lang: String, leaves: Int, on: Boolean, isToday: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val b = BRANCHES.getValue(d)
    val grow by animateFloatAsState(if (on) 1.08f else 1f, tween(250), label = "deity")
    Box(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
                .padding(top = 6.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .graphicsLayer { scaleX = grow; scaleY = grow }
                    .drawBehind {
                        val r = size.minDimension / 2
                        if (on) {
                            drawCircle(Color(0xFFD9A441), r + 3.5.dp.toPx())
                            drawCircle(Color.White, r + 2.dp.toPx())
                        }
                    }
                    .size(52.dp)
                    .shadow(if (on) 8.dp else 4.dp, CircleShape, spotColor = if (on) Color(0x889A6B1F) else Color(0x666B4A22), ambientColor = Color.Transparent)
                    .clip(CircleShape)
                    .background(b.tint)
                    .border(1.dp, TLine, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Glyph(d, b.c2, 24.dp) }
            Spacer(Modifier.height(4.dp))
            Text(
                b.name.pick(lang), fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold, color = TInk, textAlign = TextAlign.Center,
                maxLines = 2, modifier = Modifier.widthIn(max = 76.dp),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(10.dp)) { drawLeafIcon(TLeaf, null) }
                Spacer(Modifier.width(2.dp))
                Text(num(leaves, lang), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = TLeafGreen)
            }
        }
        if (isToday) {
            Text(
                TreeTx.today.pick(lang), fontSize = 8.5.sp, lineHeight = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 8.dp).clip(CircleShape).background(Color(0xFFC79A45)).padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
        if (on) {
            // the little point joining the chosen deity to its lotus below
            Canvas(Modifier.align(Alignment.BottomCenter).offset(y = 9.dp).size(14.dp, 7.dp)) {
                drawPath(Path().apply { moveTo(size.width / 2, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }, Color(0xFFFFF8EA))
            }
        }
    }
}

// ───────────────────────── the lotus and its books ─────────────────────────

private val PetalEase = CubicBezierEasing(.3f, 1.3f, .5f, 1f)
private val RiseEase = CubicBezierEasing(.3f, 1.35f, .5f, 1f)
private const val PETAL = "M160 156C138 120 140 60 160 22C180 60 182 120 160 156Z"
private val PETAL_TURNS = listOf(-78f, -56f, -34f, -12f, 12f, 34f, 56f, 78f)
private val SPARKS = listOf(30 to 60, 190 to 40, 60 to 20, 170 to 110, 110 to 6)

private fun eased(t: Float, ease: CubicBezierEasing) = if (t <= 0f) 0f else if (t >= 1f) 1f else ease.transform(t)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Blossom(
    d: Deity,
    books: List<BookSummary>,
    prog: Map<String, Progress>,
    leaves: Int,
    lang: String,
    still: Boolean,
    onOpen: (String) -> Unit,
    onMithila: (() -> Unit)?,
) {
    val b = BRANCHES.getValue(d)
    val shape = RoundedCornerShape(26.dp)
    // Seconds since this deity was opened: drives the petals unfolding, the books rising and the sparks.
    var clock by remember { mutableFloatStateOf(if (still) 10f else 0f) }
    LaunchedEffect(Unit) {
        if (still) return@LaunchedEffect
        val t0 = withFrameMillis { it }
        while (clock < 3f) withFrameMillis { clock = (it - t0) / 1000f }
    }
    Column(
        Modifier
            .padding(start = 12.dp, end = 12.dp, top = 8.dp)
            .fillMaxWidth()
            .shadow(10.dp, shape, spotColor = Color(0x666B4A22), ambientColor = Color.Transparent)
            .clip(shape)
            .drawBehind {
                drawRect(Color.White)
                drawRect(
                    Brush.radialGradient(
                        0f to b.tint, .6f to Color(0xFFFFF8EA), 1f to Color.White,
                        center = Offset(size.width / 2, size.height * .7f), radius = size.width * .8f,
                    ),
                )
            }
            .border(1.dp, TLine, shape)
            .padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 14.dp),
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color.White).border(1.dp, Color(0xFFEFE2C8), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                Glyph(d, b.c2, 22.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(b.name.pick(lang), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TInk)
                Text(b.why.pick(lang), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(
                Modifier.clip(CircleShape).background(TGoldBg).border(1.dp, TGoldLine, CircleShape).padding(horizontal = 9.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(10.dp)) { drawLeafIcon(TLeaf, null) }
                Text(" " + num(leaves, lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = TGold)
            }
        }
        BoxWithConstraints(Modifier.padding(top = 2.dp).fillMaxWidth().height(214.dp)) {
            val n = books.size
            // The lotus: eight petals open out from the heart, one after another.
            Canvas(Modifier.align(Alignment.BottomCenter).size(320.dp, 162.dp)) {
                scale(size.width / 320f, size.height / 162f, Offset.Zero) {
                    PETAL_TURNS.forEachIndexed { i, turn ->
                        val t = (clock - i * .04f) / .9f
                        val e = eased(t, PetalEase)
                        val a = t.coerceIn(0f, 1f)
                        if (a <= 0f) return@forEachIndexed
                        val sc = .2f + .8f * e
                        withTransform({ rotate(turn * e, Offset(160f, 156f)); scale(sc, sc, Offset(160f, 156f)) }) {
                            val odd = i % 2 == 1
                            val alpha = a * if (odd) .55f else .9f
                            drawPath(svgPath(PETAL), (if (odd) b.c1 else Color(0xFFFFF3DE)).copy(alpha = alpha))
                            drawPath(svgPath(PETAL), b.c2.copy(alpha = alpha), style = Stroke(.8f))
                        }
                    }
                    drawOval(b.c2.copy(alpha = .18f), Offset(100f, 153f), Size(120f, 10f))
                    drawCircle(TYellow, 8f, Offset(160f, 154f))
                    drawCircle(TYellowEdge, 8f, Offset(160f, 154f), style = Stroke(.7f))
                }
            }
            // The books rise out of it like petals.
            val one = n == 1
            val turns = when (n) { 1 -> listOf(0f); 2 -> listOf(-5f, 5f); 3 -> listOf(-7f, 0f, 7f); else -> List(n) { i -> -7f + 14f * i / (n - 1) } }
            val xs = when (n) {
                1 -> listOf(0f); 2 -> listOf(-56f, 56f); 3 -> listOf(-102f, 0f, 102f)
                else -> { val span = min(102f * 2, maxWidth.value - 98f); List(n) { i -> -span / 2 + span * i / (n - 1) } }
            }
            val ys = List(n) { i -> if (n >= 3) -14f * sin(PI.toFloat() * i / (n - 1)) else 0f }
            books.forEachIndexed { i, book ->
                BookPetal(
                    book, prog[book.id] ?: Progress(0, null), b, d, lang, one,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                    rise = { eased((clock - (.35f + i * .14f)) / .8f, RiseEase) to ((clock - (.35f + i * .14f)) / .8f).coerceIn(0f, 1f) },
                    x = xs[i].dp, y = ys[i].dp, turn = turns[i],
                ) { onOpen(book.id) }
            }
            // a few gold sparks as it opens
            if (!still) SPARKS.forEachIndexed { i, (l, t) ->
                Canvas(Modifier.offset((l + 40).dp, t.dp).size(5.dp)) {
                    val q = ((clock - (.9f + i * .15f)) / 1.4f)
                    if (q <= 0f || q >= 1f) return@Canvas
                    val a = if (q < .4f) q / .4f else 1f - (q - .4f) / .6f
                    val s = if (q < .4f) .4f + .6f * q / .4f * 1f else 1f + .6f * (q - .4f) / .6f
                    drawCircle(TYellow.copy(alpha = a), size.minDimension / 2 * s)
                }
            }
        }
        if (onMithila != null) {
            Text(
                TreeTx.wheel.pick(lang) + " ›", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = TGold,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp).clip(CircleShape).background(TGoldBg)
                    .border(1.dp, TGoldLine, CircleShape).clickable(onClick = onMithila).padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}

/** One book's card, shaped like a petal: symbol, name, its leaves and Start / Continue / Done. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookPetal(
    book: BookSummary,
    pr: Progress,
    b: Branch,
    d: Deity,
    lang: String,
    one: Boolean,
    modifier: Modifier,
    rise: () -> Pair<Float, Float>,
    x: Dp,
    y: Dp,
    turn: Float,
    onClick: () -> Unit,
) {
    val w = if (one) 118.dp else 98.dp
    val h = if (one) 168.dp else 158.dp
    val shape = RoundedCornerShape(topStart = 49.dp, topEnd = 49.dp, bottomEnd = 12.dp, bottomStart = 12.dp)
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val lift by animateFloatAsState(if (pressed) -10f else 0f, tween(250), label = "lift")
    Box(
        modifier
            .size(w, h)
            .graphicsLayer {
                val (e, a) = rise()
                transformOrigin = TransformOrigin(.5f, 1f)
                translationX = x.toPx() * e
                translationY = (70.dp.toPx() + (y.toPx() - 70.dp.toPx()) * e)
                rotationZ = turn * e
                val sc = .3f + .7f * e
                scaleX = sc; scaleY = sc
                alpha = a
            },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = lift.dp.toPx() }
                .shadow(10.dp, shape, spotColor = Color(0x885A3E26), ambientColor = Color.Transparent)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color.White, b.tint)))
                .border(1.dp, Color(0xFFE9DCC2), shape)
                .drawBehind {
                    val i = 5.dp.toPx()
                    val big = CornerRadius(44.dp.toPx()); val small = CornerRadius(9.dp.toPx())
                    val rr = RoundRect(i, i, size.width - i, size.height - i, big, big, small, small)
                    drawPath(
                        Path().apply { addRoundRect(rr) }, TGoldWarm.copy(alpha = .8f),
                        style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
                    )
                }
                .clickable(interactionSource = press, indication = null, onClick = onClick)
                .padding(start = 7.dp, end = 7.dp, top = 12.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.padding(top = 4.dp).size(40.dp).clip(CircleShape).background(Color.White).border(1.dp, Color(0xFFEFE2C8), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Glyph(d, b.c2, 24.dp) }
            Box(Modifier.padding(top = 7.dp).heightIn(min = 40.dp), contentAlignment = Alignment.Center) {
                Text(
                    book.title.pick(lang), fontSize = 11.sp, lineHeight = 13.5.sp, fontWeight = FontWeight.Bold, color = TInk,
                    textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
            }
            FlowRow(
                Modifier.padding(top = 4.dp).widthIn(max = 80.dp),
                horizontalArrangement = Arrangement.spacedBy(1.5.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                repeat(min(pr.slots, 15)) { k ->
                    Canvas(Modifier.size(7.dp, 9.dp)) { if (k < pr.done) drawLeafIcon(TLeaf, null) else drawLeafIcon(TLeaf, TBud) }
                }
            }
            Spacer(Modifier.weight(1f))
            val (label, bg, fg, ring) = when {
                pr.complete -> Quad(TreeTx.done.pick(lang), TGoldBg, TGold, TGoldLine)
                pr.started -> Quad(Tx.resume.pick(lang), TInk, Color.White, null)
                else -> Quad(TreeTx.start.pick(lang), Color.White, TInk, Color(0xFFE6DDCC))
            }
            Text(
                label, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1,
                modifier = Modifier.clip(CircleShape).background(bg).then(if (ring != null) Modifier.border(1.dp, ring, CircleShape) else Modifier)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
    }
}

private data class Quad(val label: String, val bg: Color, val fg: Color, val ring: Color?)

// ───────────────────────── shared with other screens ─────────────────────────

/** [c] mixed into white at [k] (CSS color-mix). */
internal fun tint(c: Color, k: Float) = lerp(Color.White, c, k)

/** A springy 0 → 1 with a little overshoot. */
internal fun sprout(s: Float): Float {
    if (s <= 0f) return 0f
    if (s >= 1f) return 1f
    val c = 1.9f
    val x = s - 1
    return 1 + (c + 1) * x * x * x + c * x * x
}
