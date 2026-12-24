package com.vidhilok.feature.home

import android.Manifest
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * The reading page (design reader-v3, with durga-reader-v2 for long books). One verse at a time is
 * lifted; the bars step away while you read; the dock at the foot holds the four things people
 * need: meaning, reading along by voice, text size and page colour.
 */

internal object RdTx {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    val meaning = L("अर्थ", "अर्थ", "Meaning"); val showing = L("देखा रहल", "दिख रहा", "showing"); val hidden = L("नुकाएल", "छिपा", "hidden")
    val along = L("संग पढ़ू", "साथ पढ़ें", "Read along"); val byVoice = L("बाजि कऽ", "बोलकर", "by voice")
    val sizeT = L("अक्षर", "अक्षर", "Text size"); val colour = L("रंग", "रंग", "Colour")
    val original = L("मूल", "मूल", "Original"); val both = L("मूल + अर्थ", "मूल + अर्थ", "With meaning")
    val simple = L("सरल अर्थ", "सरल अर्थ", "SIMPLE MEANING")
    val sizeHead = L("अक्षर छोट-पैघ करू", "अक्षर छोटे-बड़े करें", "Make the text smaller or bigger")
    val pinch = L("दू आंगुरसँ सेहो: पसारू तँ पैघ, समेटू तँ छोट", "दो उँगलियों से भी: फैलाएँ तो बड़ा, सिकोड़ें तो छोटा", "Pinch works too: spread for bigger, pinch for smaller")
    val colourHead = L("पन्नाक रंग चुनू", "पन्ने का रंग चुनें", "Choose the page colour")
    val own = L("एहि पोथीक अपन रंग · सिंदूरी", "इस पोथी का अपना रंग · सिंदूरी", "This pothi’s own colour · Sindoori")
    val what = L("की करी?", "क्या करें?", "what would you like?")
    val highlight = L("रंग लगाउ", "रंग लगाएँ", "Highlight"); val close = L("बंद", "बंद", "Close")
    val listening = L("सुनि रहल छी… अहाँ बाजि कऽ पढ़ू", "सुन रहा हूँ… आप बोलकर पढ़ें", "Listening… read aloud")
    val paused = L("अहाँ रुकल छी · जगह एतहि अछि", "आप रुके हैं · जगह यहीं है", "You paused · your place is kept")
    val listenSub = L("जहिना अहाँ बाजब, अगिला शब्द अपने आओत। आवाज फोनक स्पीच सेवा सुनैत अछि; विधिलोक नहि रखैत अछि।", "जैसे-जैसे आप बोलेंगे, अगला शब्द अपने आप आएगा। आवाज़ फ़ोन की स्पीच सेवा सुनती है; विधिलोक नहीं रखता।", "The next word follows as you speak. Your phone’s speech service listens; Vidhilok keeps no sound.")
    val pausedSub = L("जखन चाही आगाँ बाजू, पाठ ओतहिसँ चलत", "जब चाहें आगे बोलें, पाठ वहीं से चलेगा", "Carry on whenever you like; it moves on from here")
    val noService = L("एहि फोनमे आवाज चिन्हबाक सेवा नहि अछि। शब्द छुबि कऽ आगाँ बढ़ू।", "इस फ़ोन में आवाज़ पहचानने की सेवा नहीं है। शब्द छूकर आगे बढ़ें।", "This phone has no speech service. Tap a word to move on.")
    val noNet = L("आवाज चिन्हबा लेल इन्टरनेट चाही। माइक दबा कऽ फेर देखू।", "आवाज़ पहचानने के लिए इंटरनेट चाहिए। माइक दबाकर फिर कोशिश करें।", "Hearing you needs the internet. Tap the mic to try again.")
    val stopped = L("माइक नहि चलि सकल। दबा कऽ फेर देखू।", "माइक नहीं चल सका। दबाकर फिर कोशिश करें।", "The mic could not run. Tap it to try again.")
    val denied = L("माइकक अनुमति नहि भेटल। फोनक सेटिंगमे अनुमति दऽ सकैत छी।", "माइक की अनुमति नहीं मिली। फ़ोन की सेटिंग में अनुमति दे सकते हैं।", "The microphone is not allowed. You can allow it in the phone’s settings.")
    val heard = L("सुनल:", "सुना:", "Heard:"); val again = L("↺ एहि पदसँ", "↺ इस पद से", "↺ This verse again")
    val cont = L("जारी राखू", "जारी रखें", "Continue")
    val coachHead = L("नीचाँक चारि बटन", "नीचे के चार बटन", "The four buttons below")
    val coach = listOf(
        L("हर पदक सरल अर्थ देखू वा नुकाउ", "हर पद का सरल अर्थ दिखाएँ या छिपाएँ", "Show or hide the simple meaning"),
        L("अहाँ बाजू, पाठ संगे चलत", "आप बोलें, पाठ साथ चलेगा", "Read aloud and the page follows"),
        L("अक्षर छोट-पैघ करू", "अक्षर छोटे-बड़े करें", "Make the letters bigger or smaller"),
        L("पन्नाक रंग बदलू", "पन्ने का रंग बदलें", "Change the page colour"),
    )
    val coachTap = L("कोनो शब्दकेँ दू बेर छुबू: ओकर अर्थ · पदकेँ एक बेर: अर्थ आ रंग", "किसी शब्द को दो बार छुएँ: उसका अर्थ · पद को एक बार: अर्थ और रंग", "Double-tap a word for its meaning · tap a verse for its meaning or a highlight")
    val noWord = L("एहि शब्दक अर्थ एखन शब्दकोशमे नहि अछि।", "इस शब्द का अर्थ अभी शब्दकोश में नहीं है।", "This word is not in our dictionary yet.")
    val verseMeans = L("पदक अर्थ:", "पद का अर्थ:", "The verse means:")
    val ok = L("बुझलहुँ", "समझ गए", "Got it")
    val done = L("पाठ पूरा", "पाठ पूरा", "Paath complete"); val family = L("✆ परिवारकेँ पठाउ", "✆ परिवार को भेजें", "✆ Share with family"); val reread = L("↺ फेरसँ पढ़ू", "↺ फिर से पढ़ें", "↺ Read again")
    val partDone = L("पूरा", "पूरा", "complete")
    val stopHere = L("एतहि रुकू", "यहीं रुकें", "Stop here"); val saved = L("जगह राखल रहत", "जगह सहेजी जाएगी", "your place is saved")
    val next = L("आगाँ", "आगे", "Next"); val fullDone = L("सम्पूर्ण पाठ पूरा", "सम्पूर्ण पाठ पूरा", "Full paath complete"); val finish = L("🙏 पाठ पूरा करू", "🙏 पाठ पूरा करें", "🙏 Finish the paath")
    val where = L("कतय जाउ?", "कहाँ जाएँ?", "go to…"); val before = L("पाठसँ पहिने", "पाठ से पहले", "Before the paath"); val after = L("पाठक बाद", "पाठ के बाद", "After the paath")
    val marks = L("अहाँक निशान", "आपके निशान", "Your bookmarks"); val now = L("अखन", "अभी", "now"); val index = L("पोथीक पहिल पन्ना", "पोथी का पहला पन्ना", "The book’s first page")
    val samput = L("सम्पुट मंत्र", "सम्पुट मंत्र", "Samput mantra"); val samputSub = L("हर श्लोकक पहिने आ बाद एक मंत्र (अपन इच्छासँ)", "हर श्लोक के पहले और बाद एक मंत्र (अपनी इच्छा से)", "A mantra before and after each verse (if you wish)")
    val on = L("चालू", "चालू", "On"); val off = L("बंद", "बंद", "Off"); val samputOn = L("⟲ सम्पुट चालू: हर श्लोकक पहिने आ बाद", "⟲ सम्पुट चालू: हर श्लोक के पहले और बाद", "⟲ Samput on: before and after every verse"); val turnOff = L("बंद करू", "बंद करें", "Turn off")
    val fold = L("विनियोग · ध्यान", "विनियोग · ध्यान", "Viniyoga · Dhyana"); val full = L("पूरा पढ़ू ▾", "पूरा पढ़ें ▾", "Read in full ▾")
    val about = L("पोथीक परिचय", "पोथी का परिचय", "About this pothi"); val hideAbout = L("परिचय बंद करू", "परिचय बंद करें", "Close")
}

private val HL = mapOf("k" to Color(0xFFE8742B), "h" to Color(0xFFE9B530), "t" to Color(0xFF3FA56C))
private val HL_NAME = mapOf("k" to Localized("कुमकुम", "कुमकुम", "Kumkum"), "h" to Localized("हरदि", "हल्दी", "Haldi"), "t" to Localized("तुलसी", "तुलसी", "Tulsi"))

private enum class Pop { SIZE, COLOUR }

/**
 * The reading page: [chapters] one under another. [chapterNav]: one part of a long book; [mala]:
 * long texts get the पाठ-माला to jump anywhere; opens at [startVerse], or the chapter [startAt];
 * [onVisibleChapter] hears which chapter is being read.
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
    startVerse: String? = null,
    onVisibleChapter: ((Int) -> Unit)? = null,
    senderName: String? = null,
) {
    val ctx = LocalContext.current
    val lang = appLanguage()
    val prefs = remember { ReaderPrefs.get(ctx) }
    val t = prefs.theme(book.id)
    val words = remember(book.id) { Words.of(ctx, book.id) }
    val hasMeaning = remember(book.id) { book.chapters.any { ch -> ch.verses.any { it.meaning != null } } }
    val meanings = showMeaning && hasMeaning
    val scope = rememberCoroutineScope()

    var opening by rememberSaveable { mutableStateOf(PothiOpening.wanted(ctx, book.id)) }
    var pop by remember { mutableStateOf<Pop?>(null) }
    var act by rememberSaveable { mutableStateOf<String?>(null) }
    var peek by rememberSaveable { mutableStateOf<String?>(null) }
    var word by remember { mutableStateOf<Pair<String, IntRange>?>(null) } // verse id, letters
    var share by rememberSaveable { mutableStateOf<String?>(null) }
    var sheet by rememberSaveable { mutableStateOf(false) }
    var malaOpen by rememberSaveable { mutableStateOf(false) }
    var samput by rememberSaveable { mutableStateOf(false) }
    var about by rememberSaveable { mutableStateOf(false) }
    var unfolded by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    var voice by remember { mutableStateOf<VoiceFollow?>(null) }
    var micDenied by remember { mutableStateOf(false) }

    val rows: List<Row_> = remember(book.id, chapters, unfolded) {
        buildList {
            add(Row_.Top)
            chapters.forEach { ci ->
                if (book.chapters.size > 1) add(Row_.Head(ci))
                val (folded, rest) = foldOpening(book, ci)
                if (folded.isNotEmpty() && ci !in unfolded) add(Row_.Fold(ci, folded)) else folded.forEach { add(Row_.V(ci, it)) }
                rest.forEach { add(Row_.V(ci, it)) }
            }
            add(Row_.End)
        }
    }
    val rowOf = remember(rows) { rows.withIndex().mapNotNull { (i, r) -> (r as? Row_.V)?.let { it.verse.id to i } }.toMap() }
    val verses = remember(rows) { rows.filterIsInstance<Row_.V>() }

    // Every word of the text in order, and where each verse's words begin.
    val text = remember(verses) {
        val first = HashMap<String, Int>(); val all = ArrayList<String>()
        verses.forEach { v -> first[v.verse.id] = all.size; WORD.findAll(shown(v.verse)).forEach { all += it.value } }
        first to all
    }
    val firstWord = text.first

    val startRow = remember(book.id) {
        (startVerse?.let { rowOf[it] }) ?: rows.indexOfFirst { it is Row_.Head && it.ch == startAt }.takeIf { it > 1 } ?: 0
    }
    val list = rememberLazyListState(startRow)
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // The verse nearest the reading line, a little above the middle of the screen.
    val focus by remember(rows) {
        derivedStateOf {
            val info = list.layoutInfo
            val line = info.viewportStartOffset + (info.viewportEndOffset - info.viewportStartOffset) * .42f
            info.visibleItemsInfo.filter { rows.getOrNull(it.index) is Row_.V }
                .minByOrNull { if (line >= it.offset && line <= it.offset + it.size) 0f else minOf(abs(it.offset - line), abs(it.offset + it.size - line)) }?.index ?: -1
        }
    }
    val progress by remember(rows) {
        derivedStateOf {
            val info = list.layoutInfo
            val top = info.visibleItemsInfo.firstOrNull()
            if (!list.canScrollForward && info.visibleItemsInfo.isNotEmpty()) 1f
            else if (top == null) 0f else ((top.index + (-top.offset.toFloat() / top.size.coerceAtLeast(1)).coerceIn(0f, 1f)) / rows.size).coerceIn(0f, 1f)
        }
    }

    // The bars step away on the way down and come back on the way up.
    var bars by remember { mutableStateOf(true) }
    LaunchedEffect(list) {
        var last = list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset
        snapshotFlow { list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset }.collect { now ->
            val down = now.first > last.first || (now.first == last.first && now.second > last.second + 6)
            val up = now.first < last.first || (now.first == last.first && now.second < last.second - 6)
            if (now.first == 0 && now.second < 100) bars = true else if (down) { bars = false; pop = null; word = null } else if (up) bars = true
            if (up || down) last = now
        }
    }

    if (onVisibleChapter != null) {
        LaunchedEffect(rows) {
            snapshotFlow { focus }.map { (rows.getOrNull(it) as? Row_.V)?.ch }.filterNotNull().distinctUntilChanged().collect { onVisibleChapter(it) }
        }
    }
    // The place is kept as you read; it starts afresh once the end is reached.
    val savedPlace = remember(book.id) { prefs.place(book.id) }
    val resumeRow = savedPlace?.let { rowOf[it] }?.takeIf { startVerse == null && it > startRow + 3 }
    var offerResume by rememberSaveable { mutableStateOf(resumeRow != null) }
    LaunchedEffect(rows) {
        snapshotFlow { focus to list.canScrollForward }.collectLatest { (i, more) ->
            delay(700)
            val v = (rows.getOrNull(i) as? Row_.V)?.verse ?: return@collectLatest
            if (list.firstVisibleItemIndex > startRow + 2) offerResume = false
            if (!more) prefs.setPlace(book.id, null) else if (i > startRow + 3 || startRow > 1) prefs.setPlace(book.id, v.id)
        }
    }

    // ── voice ──
    fun beginVoice() {
        pop = null; act = null; word = null; offerResume = false; micDenied = false
        val at = (rows.getOrNull(focus) as? Row_.V)?.let { firstWord[it.verse.id] } ?: 0
        voice = VoiceFollow(ctx, text.second, at).also { it.start() }
    }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) beginVoice() else micDenied = true }
    fun voiceTapped() {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) beginVoice() else askMic.launch(Manifest.permission.RECORD_AUDIO)
    }
    fun endVoice() { voice?.stop(); voice = null }
    val view = LocalView.current
    DisposableEffect(voice) {
        view.keepScreenOn = voice != null
        val v = voice
        onDispose { v?.stop(); view.keepScreenOn = false }
    }
    // Leaving the app ends the listening: the mic is never on out of sight.
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) { endVoice() }
    val spokenRow by remember(voice, rows) {
        derivedStateOf { voice?.let { vo -> verses.lastOrNull { (firstWord[it.verse.id] ?: 0) <= vo.at }?.let { rowOf[it.verse.id] } } ?: -1 }
    }
    LaunchedEffect(spokenRow) { if (spokenRow >= 0) list.animateScrollToItem(spokenRow, -(list.layoutInfo.viewportSize.height * .28f).roundToInt()) }

    BackHandler(enabled = opening || voice != null || share != null || sheet || act != null || pop != null) {
        when {
            opening -> opening = false
            share != null -> share = null
            sheet -> sheet = false
            act != null -> act = null
            pop != null -> pop = null
            else -> endVoice()
        }
    }
    LightStatusIcons(t.dark || opening || share != null)

    fun jump(row: Int) { scope.launch { list.scrollToItem(row, -120) } }

    val bg by animateColorAsState(t.bg, tween(400), label = "bg")
    val glow by animateColorAsState(t.glow, tween(400), label = "glow")
    Box(
        Modifier.fillMaxSize().background(bg).drawBehind {
            drawRect(Brush.radialGradient(0f to glow, 1f to glow.copy(alpha = 0f), center = Offset(size.width / 2, 0f), radius = size.width * 1.1f))
        }.pointerInput(Unit) {
            // Two fingers change the text size; one finger scrolls as usual.
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                do {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    if (e.changes.count { it.pressed } > 1) {
                        val z = e.calculateZoom()
                        if (z != 1f) prefs.size = prefs.size * z
                        e.changes.forEach { it.consume() }
                    }
                } while (e.changes.any { it.pressed })
            }
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(top = statusTop + 66.dp, bottom = if (voice != null) 260.dp else 130.dp)) {
            itemsIndexed(rows, key = { i, r -> if (r is Row_.V) r.verse.id else "r$i-${r::class.simpleName}" }, contentType = { _, r -> r::class }) { i, r ->
                when (r) {
                    Row_.Top -> TopLines(book, t, lang, meanings, prefs, about, { about = !about }, samput) { samput = false }
                    is Row_.Head -> if (chapterNav != null && book.id == DURGA && r.ch in DURGA_ADHYAYS) AdhyayHead(book, chapterNav, r.ch, t, lang) else PlainHead(chapterTitle(book, r.ch, lang), t)
                    is Row_.Fold -> FoldCard(r, t, lang, prefs.size) { unfolded = unfolded + r.ch }
                    is Row_.V -> {
                        val v = r.verse
                        val inSamput = samput && v.kind == "shloka" && speakerOf(v.text) == null && r.ch in DURGA_ADHYAYS
                        Column {
                            if (inSamput) SamputStrip(t, lang)
                            VerseCard(
                                book.id, v, t, lang, prefs, words,
                                layer = if (meanings) prefs.layer else "mool",
                                peek = peek == v.id && !(meanings && prefs.layer != "mool"),
                                focused = { if (voice != null) spokenRow == i else focus == i },
                                voice = voice, wordsFrom = firstWord[v.id] ?: 0,
                                open = word?.takeIf { it.first == v.id }?.second,
                                onWord = { range -> word = if (word == v.id to range) null else v.id to range; act = null },
                                onTap = { if (voice == null) { word = null; pop = null; act = if (act == v.id) null else v.id } },
                            )
                            // Between two verses the mantra stands once.
                            if (inSamput && (rows.getOrNull(i + 1) as? Row_.V)?.verse?.let { it.kind == "shloka" && speakerOf(it.text) == null } != true) SamputStrip(t, lang)
                        }
                    }
                    Row_.End -> Column {
                        EndCard(book, chapterNav, verses.size, t, lang, onShare = { share = (rows.getOrNull(focus) as? Row_.V)?.verse?.id ?: verses.firstOrNull()?.verse?.id }, onAgain = { jump(0) })
                        book.credit?.let { Text(it.pick(lang), fontSize = 12.sp, lineHeight = 17.sp, color = t.mu, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 10.dp)) }
                    }
                }
            }
        }

        Thread(t, { progress }, Modifier.align(Alignment.CenterEnd).padding(top = statusTop + 76.dp, bottom = 130.dp, end = 5.dp))

        // ── top bar ──
        val barShift by animateFloatAsState(if (bars || voice != null) 0f else -1f, tween(300), label = "bar")
        val total = verses.size
        val at = verses.indexOfFirst { rowOf[it.verse.id] == focus } + 1
        val canGo = chapterNav != null || mala || prefs.marksOf(book.id).isNotEmpty()
        Row(
            Modifier.fillMaxWidth().graphicsLayer { translationY = size.height * barShift; alpha = 1f + barShift }
                .background(Brush.verticalGradient(0f to t.bg, .86f to t.bg, 1f to t.bg.copy(alpha = 0f)))
                .padding(top = statusTop).padding(start = 6.dp, end = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onBack).semantics { contentDescription = "Back" }, contentAlignment = Alignment.Center) {
                LineIconView(LineIcon.BACK, t.tx, Modifier.size(24.dp), strokeWidth = 2.2f)
            }
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).then(if (canGo) Modifier.clickable { sheet = true } else Modifier).padding(horizontal = 6.dp, vertical = 4.dp)) {
                Text(book.title.pick(lang) + if (canGo) " ▾" else "", fontFamily = TiroFamily, fontSize = 18.sp, lineHeight = 24.sp, color = t.ac, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val unit = (if (book.id == "vishnu-sahasranama") Tx.shlokas else Tx.verses).pick(lang)
                val count = "${num(at.coerceAtLeast(1), lang)} / ${num(total, lang)}"
                Text(
                    if (voice != null) "${RdTx.along.pick(lang)} · ${RdTx.byVoice.pick(lang)}" else if (chapterNav != null) "${chapterNav.title} · $count" else "$count $unit",
                    fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = t.mu, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // ── foot ──
        val foot = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
        val acting = act?.let { id -> verses.firstOrNull { it.verse.id == id }?.verse }
        val vo = voice
        when {
            vo != null -> VoicePanel(vo, t, lang, foot, onVerse = { verses.firstOrNull { rowOf[it.verse.id] == spokenRow }?.let { vo.moveTo(firstWord[it.verse.id] ?: 0) } }, onClose = { endVoice() })
            acting != null -> Actions(
                book.id, acting, t, lang, prefs, foot,
                meaningOn = meanings && prefs.layer != "mool",
                onMeaning = { peek = if (peek == acting.id) null else acting.id; act = null },
                onShare = { share = acting.id; act = null }, onClose = { act = null },
            )
            else -> {
                val dockShift by animateFloatAsState(if (bars || pop != null) 0f else 1.4f, tween(300), label = "dock")
                Column(foot, horizontalAlignment = Alignment.CenterHorizontally) {
                    if (micDenied) Text(RdTx.denied.pick(lang), fontSize = 12.sp, lineHeight = 17.sp, color = t.tx, modifier = Modifier.padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(t.card).border(1.dp, t.line, RoundedCornerShape(14.dp)).clickable { micDenied = false }.padding(12.dp))
                    if (offerResume && resumeRow != null && pop == null) {
                        Text(
                            "${RdTx.cont.pick(lang)} · ${num(verses.indexOfFirst { rowOf[it.verse.id] == resumeRow } + 1, lang)} ↓", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = t.bg,
                            modifier = Modifier.padding(bottom = 10.dp).shadow(8.dp, CircleShape).clip(CircleShape).background(t.tx).clickable { offerResume = false; jump(resumeRow) }.padding(horizontal = 16.dp, vertical = 11.dp),
                        )
                    }
                    when (pop) {
                        Pop.SIZE -> SizePop(prefs, t, lang)
                        Pop.COLOUR -> ColourPop(book.id, prefs, t, lang)
                        null -> {}
                    }
                    Dock(t, lang, prefs.size, meanings, hasMeaning, pop, Modifier.graphicsLayer { translationY = size.height * dockShift }, onMeaning = { pop = null; peek = null; onShowMeaningChange(!showMeaning) }, onVoice = { voiceTapped() }) { pop = if (pop == it) null else it }
                }
            }
        }

        if (!prefs.coachSeen && !opening && voice == null) Coach(t, lang, hasMeaning) { prefs.coachSeen = true }
        if (sheet) {
            GoSheet(
                book, chapterNav, prefs, t, lang, mala, samput, { samput = !samput }, onClose = { sheet = false }, onMala = { sheet = false; malaOpen = true },
                onVerse = { ch, id -> sheet = false; rowOf[id]?.let { jump(it) } ?: chapterNav?.onGo?.invoke(ch, id) },
            )
        }
        share?.let { id -> verses.firstOrNull { it.verse.id == id }?.let { VerseShare(book, it, chapterNav?.title, senderName, lang) { share = null } } }
        if (opening) PothiOpening(book, lang) { opening = false }
    }

    if (malaOpen) MalaDialog(book, rows, if (t.dark) Color(0xFF9E3B24) else t.ac, onDismiss = { malaOpen = false }) { row -> malaOpen = false; jump(row) }
}

/** A chapter's viniyoga and dhyana (before the first speaker), and the rest. Only Durga Saptashati's chapters have them. */
internal fun foldOpening(book: Book, ch: Int): Pair<List<Verse>, List<Verse>> {
    val v = book.chapters[ch].verses
    if (book.id != DURGA || ch !in DURGA_ADHYAYS) return emptyList<Verse>() to v
    val n = v.indexOfFirst { "उवाच" in it.text || "ऊचु" in it.text || "रुवाच" in it.text }
    val opens = v.firstOrNull()?.text.orEmpty().let { "विनियोग" in it || "ध्यान" in it || "चरित्र" in it }
    return if (n > 0 && opens) v.take(n) to v.drop(n) else emptyList<Verse>() to v
}

// ───────────────────────── the page ─────────────────────────

@Composable
private fun TopLines(book: Book, t: RT, lang: String, meanings: Boolean, prefs: ReaderPrefs, about: Boolean, onAbout: () -> Unit, samput: Boolean, onSamputOff: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("॥ " + (if (book.id == DURGA) "ॐ नमश्चण्डिकायै" else book.title.pick(lang)) + " ॥", fontFamily = TiroFamily, fontSize = 16.sp, lineHeight = 24.sp, color = t.ac, textAlign = TextAlign.Center)
        Ornament(t, Modifier.padding(vertical = 6.dp))
        if (!book.checked) Text(androidx.compose.ui.res.stringResource(R.string.text_not_checked), fontSize = 12.sp, lineHeight = 17.sp, color = t.mu, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 8.dp))
        if (book.about != null) {
            Text(
                "ⓘ " + (if (about) RdTx.hideAbout else RdTx.about).pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = t.ac,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onAbout).padding(horizontal = 14.dp, vertical = 10.dp),
            )
            // The About text is set in dark ink, so it keeps a light leaf on every page colour.
            if (about) AboutText(book.about.pick(lang), Modifier.padding(bottom = 14.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFFFFF9EE)).padding(18.dp))
        }
        if (meanings) {
            Row(Modifier.padding(vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(t.gd.copy(alpha = .14f)).padding(3.dp)) {
                listOf("mool" to RdTx.original, "both" to RdTx.both).forEach { (id, name) ->
                    val on = prefs.layer == id
                    Box(
                        Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(11.dp)).background(if (on) t.card else Color.Transparent).clickable { prefs.layer = id }.semantics { selected = on },
                        contentAlignment = Alignment.Center,
                    ) { Text(name.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = if (on) t.ac else t.mu) }
                }
            }
        }
        if (samput) {
            Row(Modifier.padding(vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(t.gd.copy(alpha = .14f)).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(RdTx.samputOn.pick(lang), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = t.tx, modifier = Modifier.weight(1f))
                Text(RdTx.turnOff.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = t.ac, modifier = Modifier.clickable(onClick = onSamputOff).padding(14.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Ornament(t: RT, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(60.dp, 1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, t.gd))))
        Text("✦", fontSize = 10.sp, color = t.gd)
        Box(Modifier.size(60.dp, 1.dp).background(Brush.horizontalGradient(listOf(t.gd, Color.Transparent))))
    }
}

@Composable
private fun PlainHead(title: String, t: RT) {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontFamily = TiroFamily, fontSize = 20.sp, lineHeight = 28.sp, color = t.ac, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 28.dp))
        Ornament(t, Modifier.padding(top = 4.dp))
    }
}

/** A chapter of Durga Saptashati: its episode, name and story, its length, and where it stands among the thirteen. */
@Composable
private fun AdhyayHead(book: Book, nav: ChapterNav, ch: Int, t: RT, lang: String) {
    val n = ch - DURGA_ADHYAYS.first
    val part = nav.long.partOf(ch) ?: return
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.padding(horizontal = 18.dp, vertical = 8.dp).fillMaxWidth().clip(shape)
            .background(Brush.verticalGradient(listOf(t.gd.copy(alpha = .16f).compositeOver(t.card), t.card))).border(1.dp, t.line, shape).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("${nav.long.sideText(part, lang)} · ${DURGA_FORMS[part.group].pick(lang)}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = t.gd)
        Text(book.chapters[ch].title.hi.orEmpty().substringBefore(" — "), fontFamily = TiroFamily, fontSize = 25.sp, lineHeight = 34.sp, color = t.ac, textAlign = TextAlign.Center)
        Text(nav.long.fullTitle(part, lang), fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = t.tx, textAlign = TextAlign.Center)
        Text(DURGA_STORY[n].pick(lang), fontSize = 13.sp, lineHeight = 20.sp, color = t.tx.copy(alpha = .86f), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        Text(
            "${num(book.chapters[ch].verses.size, lang)} ${Tx.shlokas.pick(lang)} · ${timeText(minutesOf(book, ch..ch), lang)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = t.mu,
            modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            nav.long.parts.filter { it.side == Side.MAIN }.groupBy { it.group }.forEach { (g, parts) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { parts.forEach { Dot(it.id in nav.read, it === part, t) } }
                    Text(DURGA_FORMS[g].pick(lang), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = t.mu, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun Dot(read: Boolean, here: Boolean, t: RT) {
    Box(Modifier.size(if (here) 9.dp else 7.dp).clip(CircleShape).background(if (here) t.ac else if (read) t.gd else t.line))
}

@Composable
private fun FoldCard(r: Row_.Fold, t: RT, lang: String, size: Float, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.padding(horizontal = 18.dp, vertical = 7.dp).fillMaxWidth().clip(shape).border(1.dp, t.line, shape).clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(RdTx.fold.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = t.gd)
        val line = r.verses.map { it.text.trim() }.firstOrNull { it.length > 34 } ?: r.verses.last().text.trim()
        Text(line.lines().first(), fontFamily = TiroFamily, fontSize = (size - 2).sp, lineHeight = (size * 1.6f).sp, color = t.tx.copy(alpha = .7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(RdTx.full.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = t.ac, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SamputStrip(t: RT, lang: String) {
    Column(Modifier.padding(horizontal = 26.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.gd.copy(alpha = .1f)).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(RdTx.samput.pick(lang), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = t.gd)
        Text(SAMPUT, fontFamily = TiroFamily, fontSize = 14.5.sp, lineHeight = 23.sp, color = t.gd)
    }
}

/** How far through the text: a gold thread at the right edge with one bead. */
@Composable
private fun Thread(t: RT, progress: () -> Float, modifier: Modifier) {
    Canvas(modifier.width(11.dp).fillMaxHeight()) {
        val w = 3.dp.toPx(); val x = (size.width - w) / 2
        val y = size.height * progress().coerceIn(.02f, 1f)
        drawRoundRect(t.line, Offset(x, 0f), Size(w, size.height), androidx.compose.ui.geometry.CornerRadius(w / 2))
        drawRoundRect(Brush.verticalGradient(listOf(t.gd, t.ac)), Offset(x, 0f), Size(w, y), androidx.compose.ui.geometry.CornerRadius(w / 2))
        drawCircle(t.bg, 7.dp.toPx(), Offset(size.width / 2, y)); drawCircle(t.gd, 5.dp.toPx(), Offset(size.width / 2, y))
    }
}

// ───────────────────────── verses ─────────────────────────

private val NUMBERED = Regex("[॥।]\\s*[०-९\\d]")
private val END_NUMBER = Regex("[॥।]{1,2}\\s*([०-९\\d]+)\\s*[॥।]{1,2}\\s*$")
private val SPEAKS = Regex("[ुउ]वाच|ऊचुः")

/** The verse's own number when the text ends with one (॥ १० ॥), else its place in the chapter. */
internal fun verseNumber(v: Verse): Int =
    END_NUMBER.find(v.text.trim())?.groupValues?.get(1)?.map { ch -> "०१२३४५६७८९".indexOf(ch).takeIf { it >= 0 } ?: (ch - '0') }
        ?.fold(0) { acc, d -> acc * 10 + d } ?: v.n

private fun shown(v: Verse) = v.text.trim()
private fun speaks(v: Verse) = SPEAKS.containsMatchIn(v.text) && v.text.trim().length < 44
private fun rubric(v: Verse): Boolean {
    val tx = v.text.trim()
    if ('\n' in tx || speaks(v)) return false
    return (tx.startsWith("॥") && tx.endsWith("॥")) || (tx.length < 34 && !NUMBERED.containsMatchIn(tx) && (v.kind == "prose" || v.kind == "shloka"))
}

@Composable
private fun VerseCard(
    bookId: String, v: Verse, t: RT, lang: String, prefs: ReaderPrefs, words: Map<String, WordMeaning>,
    layer: String, peek: Boolean, focused: () -> Boolean, voice: VoiceFollow?, wordsFrom: Int,
    open: IntRange?, onWord: (IntRange) -> Unit, onTap: () -> Unit,
) {
    val size = prefs.size
    if (rubric(v)) {
        Text("❖  ${shown(v)}  ❖", fontFamily = TiroFamily, fontSize = (size * .84f).sp, lineHeight = (size * 1.5f).sp, color = t.gd, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp))
        return
    }
    val on = focused()
    val speech = speaks(v)
    val speaker = if (speech) speakerOf(v.text) else null
    val hl = prefs.colorOf(bookId, v.id)?.let { HL[it] }
    val card = if (hl != null) hl.copy(alpha = .18f).compositeOver(t.bg) else t.card
    val bg by animateColorAsState(if (on || hl != null) card else card.copy(alpha = 0f), tween(350), label = "card")
    val alpha by animateFloatAsState(if (on) 1f else .7f, tween(350), label = "dim")
    val lift by animateFloatAsState(if (on) 1.01f else 1f, tween(350), label = "lift")
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.padding(horizontal = 18.dp, vertical = 7.dp).fillMaxWidth().graphicsLayer { this.alpha = alpha; scaleX = lift; scaleY = lift }
            .clip(shape).background(bg).then(if (on) Modifier.border(1.dp, t.line, shape) else Modifier)
            .drawBehind { if (on) drawRoundRect(Brush.verticalGradient(listOf(t.gd, t.ac)), Offset(0f, 16.dp.toPx()), Size(3.dp.toPx(), this.size.height - 32.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())) }
            .clickable(interactionSource = null, indication = null, onClick = onTap)
            .padding(start = 18.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
    ) {
        val meaning = v.meaning
        val tint = speaker?.color ?: t.gd
        if (speech) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = .14f)).padding(horizontal = 14.dp, vertical = 8.dp)) {
                VerseText(v, size * .9f, tint, t, words, voice, wordsFrom, open, onWord, onTap)
                speaker?.let { Text(it.who.pick(lang), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = t.mu) }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                val kind = Tx.kinds[v.kind]?.pick(lang) ?: ""
                Text(kind.uppercase(), fontSize = 10.5.sp, letterSpacing = if (lang == "en") 1.sp else 0.sp, fontWeight = FontWeight.ExtraBold, color = t.gd, modifier = Modifier.weight(1f))
                if (prefs.marked(bookId, v.id)) Text("🔖", fontSize = 13.sp, modifier = Modifier.padding(end = 8.dp))
                val n = verseNumber(v)
                if (n > 0) Box(Modifier.size(24.dp).clip(CircleShape).background(t.line), contentAlignment = Alignment.Center) { Text(num(n, lang), fontSize = if (n > 99) 9.sp else 11.sp, fontWeight = FontWeight.Bold, color = t.tx) }
            }
            VerseText(v, if (v.kind == "prose") size * .92f else size, t.tx, t, words, voice, wordsFrom, open, onWord, onTap)
        }
        if (open != null && open.last < shown(v).length) {
            val w = shown(v).substring(open.first, open.last + 1)
            WordBubble(w, words[w], v.meaning?.takeIf { layer == "mool" && !peek }, lang)
        }
        if (meaning != null && voice == null) {
            AnimatedVisibility(layer == "both" || peek, enter = expandVertically(tween(300)) + fadeIn(tween(300))) {
                Column(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.gd.copy(alpha = .12f).compositeOver(t.bg)).padding(horizontal = 12.dp, vertical = 10.dp)) {
                    val own = when (lang) { "mai" -> meaning.mai; "hi" -> meaning.hi; else -> meaning.en }
                    Text(if (own != null) RdTx.simple.pick(lang) else Tx.meaningInHindi.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = t.gd, modifier = Modifier.padding(bottom = 2.dp))
                    MeaningText(bookId, meaning, t, lang, size * .74f)
                }
            }
        }
    }
}

/** The verse itself: hard words carry a dotted line and open their meaning; with [voice], words light up as they are read. */
@Composable
private fun VerseText(v: Verse, size: Float, color: Color, t: RT, words: Map<String, WordMeaning>, voice: VoiceFollow?, wordsFrom: Int, open: IntRange?, onWord: (IntRange) -> Unit, onTap: () -> Unit) {
    val text = shown(v)
    val found = remember(text) { WORD.findAll(text).map { it.range }.toList() }
    val hard = remember(text, words) { if (words.isEmpty()) emptyList() else found.filter { text.substring(it.first, it.last + 1) in words } }
    // Only the verse being read redraws for each word.
    val at by remember(voice, wordsFrom) { derivedStateOf { voice?.let { (it.at - wordsFrom).coerceIn(-1, found.size) } } }
    val resting = voice?.paused == true
    val styled: AnnotatedString = buildAnnotatedString {
        append(text)
        val now = at
        if (now != null) {
            addStyle(SpanStyle(color = t.tx.copy(alpha = .45f)), 0, text.length)
            if (now > 0) addStyle(SpanStyle(color = t.tx), 0, found[now - 1].last + 1)
            found.getOrNull(now)?.let { addStyle(SpanStyle(color = t.tx, background = (if (resting) t.ac else t.gd).copy(alpha = .34f)), it.first, it.last + 1) }
        } else {
            // The refrain ("नमस्तस्यै…") in gold.
            var i = 0
            text.lines().forEach { l -> if (l.startsWith("नमस्तस्यै")) addStyle(SpanStyle(color = t.gd), i, i + l.length); i += l.length + 1 }
            open?.let { addStyle(SpanStyle(background = t.gd.copy(alpha = .3f)), it.first, it.last + 1) }
        }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        styled, fontFamily = TiroFamily, fontSize = size.sp, lineHeight = (size * 1.8f).sp, color = color, onTextLayout = { layout = it },
        modifier = Modifier.fillMaxWidth().drawBehind {
            val l = layout ?: return@drawBehind
            if (voice != null || l.layoutInput.text.length != text.length) return@drawBehind
            hard.forEach { r ->
                val a = l.getBoundingBox(r.first); val b = l.getBoundingBox(r.last)
                val y = l.getLineBaseline(l.getLineForOffset(r.first)) + 7.dp.toPx()
                drawLine(t.gd.copy(alpha = .8f), Offset(a.left, y), Offset(maxOf(b.right, a.right), y), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.5.dp.toPx())))
            }
        }.pointerInput(voice, words, text) {
            fun hitAt(p: Offset): Pair<Int, IntRange?> {
                val o = layout?.getOffsetForPosition(p) ?: return -1 to null
                val i = found.indexOfFirst { o in it.first..it.last + 1 }
                return i to found.getOrNull(i)
            }
            detectTapGestures(
                // Double tap on any word opens its meaning.
                onDoubleTap = { p -> val (i, hit) = hitAt(p); if (voice != null) { if (hit != null) voice.moveTo(wordsFrom + i) } else if (hit != null) onWord(hit) else onTap() },
                onTap = { p ->
                    val (i, hit) = hitAt(p)
                    when {
                        voice != null -> if (hit != null) voice.moveTo(wordsFrom + i)
                        hit != null && hit in hard -> onWord(hit)
                        else -> onTap()
                    }
                },
            )
        }.semantics { onClick { onTap(); true } },
    )
}

/** A word's meaning, right under its verse. */
@Composable
private fun WordBubble(word: String, m: WordMeaning?, verseMeaning: Localized?, lang: String) {
    val shape = RoundedCornerShape(16.dp)
    val soft = Color(0xFFFBEBD0)
    Column(Modifier.padding(top = 8.dp).fillMaxWidth().shadow(10.dp, shape).clip(shape).background(Color(0xFF2A1406)).border(1.dp, Color(0x66E0B455), shape).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(word, fontFamily = TiroFamily, fontSize = 22.sp, color = Color(0xFFFCE7B2))
            if (m != null) Text(m.say, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = soft.copy(alpha = .75f), modifier = Modifier.padding(start = 8.dp))
        }
        if (m != null) Text(if (lang == "en") m.en else m.hi, fontSize = 14.sp, lineHeight = 21.sp, color = soft)
        else {
            // Not in the word list yet: say so, and give the verse's own meaning when there is one.
            Text(RdTx.noWord.pick(lang), fontSize = 12.5.sp, lineHeight = 18.sp, color = soft.copy(alpha = .75f))
            verseMeaning?.let { Text("${RdTx.verseMeans.pick(lang)} ${it.pick(lang)}", fontSize = 14.sp, lineHeight = 21.sp, color = soft, modifier = Modifier.padding(top = 4.dp)) }
        }
    }
}

/** A meaning; Vishnu Sahasranama's are lists of "name — meaning", one row for each name. */
@Composable
private fun MeaningText(bookId: String, m: Localized, t: RT, lang: String, size: Float) {
    val text = m.pick(lang)
    if (bookId != "vishnu-sahasranama" || text.split(" — ").size <= 2) {
        Text(text, fontSize = size.sp, lineHeight = (size * 1.65f).sp, color = t.tx)
        return
    }
    Regex("^\\(([^)]*)\\)\\s*").find(text)?.groupValues?.get(1)?.let { Text(it, fontSize = 12.sp, color = t.mu) }
    text.replace(Regex("^\\([^)]*\\)\\s*"), "").trimEnd('।').split(Regex(";\\s*")).forEach { part ->
        val bits = part.split(" — ", limit = 2)
        Row(Modifier.padding(top = 3.dp)) {
            Text(bits[0], fontFamily = TiroFamily, fontSize = (size * 1.05f).sp, color = t.ac, modifier = Modifier.width(110.dp))
            Text(bits.getOrElse(1) { "" }, fontSize = size.sp, lineHeight = (size * 1.5f).sp, color = t.tx)
        }
    }
}

// ───────────────────────── the foot: dock, popups, actions, voice ─────────────────────────

private fun Modifier.panel(t: RT): Modifier {
    val shape = RoundedCornerShape(22.dp)
    return fillMaxWidth().shadow(14.dp, shape).clip(shape).background(t.card).border(1.dp, t.line, shape)
        .pointerInput(Unit) { detectTapGestures { } } // taps on the panel are not taps on the page
}

@Composable
private fun Dock(t: RT, lang: String, size: Float, meanings: Boolean, hasMeaning: Boolean, pop: Pop?, modifier: Modifier, onMeaning: () -> Unit, onVoice: () -> Unit, onPop: (Pop) -> Unit) {
    Row(modifier.panel(t).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (hasMeaning) DockCell(RdTx.meaning.pick(lang), (if (meanings) RdTx.showing else RdTx.hidden).pick(lang), meanings, t, Modifier.weight(1f), onMeaning) { Text("📜", fontSize = 17.sp) }
        DockCell(RdTx.along.pick(lang), RdTx.byVoice.pick(lang), false, t, Modifier.weight(1f), onVoice) { Text("🎤", fontSize = 17.sp) }
        DockCell(RdTx.sizeT.pick(lang), num(size.roundToInt(), lang), pop == Pop.SIZE, t, Modifier.weight(1f), { onPop(Pop.SIZE) }) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("अ", fontFamily = TiroFamily, fontSize = 13.sp, color = t.tx); Text("अ", fontFamily = TiroFamily, fontSize = 19.sp, color = t.tx)
            }
        }
        DockCell(RdTx.colour.pick(lang), t.name.pick(lang), pop == Pop.COLOUR, t, Modifier.weight(1f), { onPop(Pop.COLOUR) }) {
            Box(
                Modifier.size(20.dp).clip(CircleShape).background(Brush.sweepGradient(listOf(Color(0xFFE8742B), Color(0xFF2C3A7A), Color(0xFF2D6146), Color(0xFFF3E3C6), Color(0xFF9E3B24), Color(0xFFE8742B)))).border(1.5.dp, t.gd, CircleShape),
            )
        }
    }
}

@Composable
private fun DockCell(label: String, sub: String, on: Boolean, t: RT, modifier: Modifier, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(if (on) t.gd.copy(alpha = .16f) else Color.Transparent).clickable(role = Role.Button, onClick = onClick).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) { icon() }
        Text(label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = if (on) t.ac else t.tx, maxLines = 1)
        Text(sub, fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = if (on) t.ac else t.mu, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SizePop(prefs: ReaderPrefs, t: RT, lang: String) {
    Column(Modifier.padding(bottom = 8.dp).panel(t).padding(14.dp)) {
        Text(RdTx.sizeHead.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = t.mu)
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            for ((label, d) in listOf("A−" to -1, "" to 0, "A+" to 1)) {
                if (d == 0) Text("अक्षर", fontFamily = TiroFamily, fontSize = (prefs.size + 4).sp, lineHeight = 46.sp, color = t.tx, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                else Box(Modifier.size(58.dp, 48.dp).clip(RoundedCornerShape(14.dp)).background(t.gd.copy(alpha = .16f)).clickable { prefs.size = prefs.size.roundToInt() + d.toFloat() }, contentAlignment = Alignment.Center) { Text(label, fontSize = 17.sp, fontWeight = FontWeight.Black, color = t.tx) }
            }
        }
        Slider(prefs.size, { prefs.size = it }, valueRange = 15f..30f, colors = SliderDefaults.colors(thumbColor = Color(0xFFE8742B), activeTrackColor = Color(0xFFE8742B), inactiveTrackColor = t.line))
        Text(RdTx.pinch.pick(lang), fontSize = 11.5.sp, lineHeight = 16.sp, color = t.mu, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ColourPop(bookId: String, prefs: ReaderPrefs, t: RT, lang: String) {
    Column(Modifier.padding(bottom = 8.dp).panel(t).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(RdTx.colourHead.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = t.mu)
        if (bookId == DURGA) Swatch(SINDOOR, RdTx.own.pick(lang), t.id == SINDOOR.id, Modifier.fillMaxWidth()) { prefs.setTheme(SINDOOR.id) }
        THEMES.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { x -> Swatch(x, x.name.pick(lang), t.id == x.id, Modifier.weight(1f)) { prefs.setTheme(x.id) } } }
        }
    }
}

@Composable
private fun Swatch(x: RT, name: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.height(58.dp).clip(shape).background(Brush.verticalGradient(listOf(x.glow, x.bg))).border(if (on) 2.dp else 1.dp, if (on) Color(0xFFF2B45C) else x.line, shape).clickable(onClick = onClick).semantics { selected = on }
            .padding(horizontal = 9.dp, vertical = 6.dp),
    ) {
        Text("ॐ", fontFamily = TiroFamily, fontSize = 15.sp, color = x.tx)
        if (on) Text("✓", fontSize = 12.sp, color = x.tx, modifier = Modifier.align(Alignment.TopEnd))
        Text(name, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold, color = x.tx, maxLines = 1, modifier = Modifier.align(Alignment.BottomStart))
    }
}

/** What to do with the verse that was tapped. */
@Composable
private fun Actions(bookId: String, v: Verse, t: RT, lang: String, prefs: ReaderPrefs, modifier: Modifier, meaningOn: Boolean, onMeaning: () -> Unit, onShare: () -> Unit, onClose: () -> Unit) {
    Column(modifier.panel(t).padding(12.dp)) {
        Text("${Tx.kinds[v.kind]?.pick(lang).orEmpty()} ${num(verseNumber(v), lang)} · ${RdTx.what.pick(lang)}", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = t.mu)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val cell = @Composable { icon: String, label: String, onClick: () -> Unit ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(t.gd.copy(alpha = .12f)).clickable(onClick = onClick).padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(icon, fontSize = 19.sp); Text(label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = t.tx, textAlign = TextAlign.Center)
                }
            }
            if (v.meaning != null && !meaningOn) cell("📜", RdTx.meaning.pick(lang), onMeaning)
        }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(RdTx.highlight.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = t.mu, modifier = Modifier.padding(end = 4.dp))
            val now = prefs.colorOf(bookId, v.id)
            HL.forEach { (k, color) ->
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { prefs.setColor(bookId, v.id, if (now == k) null else k); onClose() }.semantics { contentDescription = HL_NAME.getValue(k).pick(lang); selected = now == k }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(color).border(2.dp, if (now == k) t.tx else t.line, CircleShape))
                }
            }
            Spacer(Modifier.weight(1f))
            Text(RdTx.close.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = t.mu, modifier = Modifier.clip(CircleShape).clickable(onClick = onClose).padding(horizontal = 14.dp, vertical = 12.dp))
        }
    }
}

@Composable
private fun VoicePanel(vo: VoiceFollow, t: RT, lang: String, modifier: Modifier, onVerse: () -> Unit, onClose: () -> Unit) {
    val ring by rememberInfiniteTransition(label = "mic").animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "ring")
    Column(modifier.panel(t).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).drawBehind {
                    if (!vo.paused) for (k in 0..1) { val q = (ring + k * .5f) % 1f; drawCircle(t.gd.copy(alpha = .5f * (1 - q)), size.minDimension / 2 * (1 + q * .8f), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx())) }
                }.clip(CircleShape).background(if (vo.paused) Brush.linearGradient(listOf(t.line, t.line)) else Brush.linearGradient(listOf(t.gd, t.ac))).clickable(role = Role.Button) { vo.toggle() }.semantics { contentDescription = "Mic" },
                contentAlignment = Alignment.Center,
            ) { Text(if (vo.paused) "▶" else "🎤", fontSize = 21.sp, color = t.tx) }
            Column(Modifier.padding(start = 14.dp)) {
                Text((if (vo.paused) RdTx.paused else RdTx.listening).pick(lang), fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = t.tx)
                val sub = when (vo.problem) {
                    VoiceFollow.Problem.NO_SERVICE -> RdTx.noService
                    VoiceFollow.Problem.NO_NETWORK -> RdTx.noNet
                    VoiceFollow.Problem.STOPPED -> RdTx.stopped
                    null -> if (vo.paused) RdTx.pausedSub else RdTx.listenSub
                }
                Text(sub.pick(lang), fontSize = 12.sp, lineHeight = 17.sp, color = t.mu)
            }
        }
        Text(
            buildAnnotatedString { append(RdTx.heard.pick(lang) + "  "); pushStyle(SpanStyle(color = t.tx, fontFamily = TiroFamily, fontSize = 14.sp)); append(vo.heard.ifEmpty { "…" }); pop() },
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = t.mu, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.gd.copy(alpha = .1f)).padding(horizontal = 10.dp, vertical = 8.dp),
        )
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SoftButton(RdTx.again.pick(lang), t, Modifier.weight(1f), onVerse)
            SoftButton("✕ " + RdTx.close.pick(lang), t, Modifier.weight(1f), onClose)
        }
    }
}

@Composable
private fun SoftButton(text: String, t: RT, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.heightIn(min = 46.dp).clip(RoundedCornerShape(12.dp)).background(t.gd.copy(alpha = .14f)).clickable(onClick = onClick).padding(6.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, color = t.tx, textAlign = TextAlign.Center)
    }
}

/** Shown once: what the dock's buttons do. */
@Composable
private fun Coach(t: RT, lang: String, hasMeaning: Boolean, onOk: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xB3000000)).clickable(interactionSource = null, indication = null, onClick = onOk), contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(start = 12.dp, end = 12.dp, bottom = 96.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.card).border(1.dp, t.line, RoundedCornerShape(20.dp)).padding(14.dp)) {
            Text(RdTx.coachHead.pick(lang).let { if (hasMeaning) it else it.replace("चारि", "तीन").replace("चार", "तीन").replace("four", "three") }, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = t.tx)
            val names = listOf("📜" to RdTx.meaning, "🎤" to RdTx.along, "अ" to RdTx.sizeT, "◐" to RdTx.colour)
            names.forEachIndexed { i, (icon, name) ->
                if (i == 0 && !hasMeaning) return@forEachIndexed
                CoachRow(icon, name.pick(lang), RdTx.coach[i].pick(lang), t)
            }
            CoachRow("👆", RdTx.coachTap.pick(lang), null, t)
            Box(Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(t.ac).clickable(onClick = onOk), contentAlignment = Alignment.Center) { Text(RdTx.ok.pick(lang), fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = t.bg) }
        }
    }
}

@Composable
private fun CoachRow(icon: String, title: String, sub: String?, t: RT) {
    Row(Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(t.gd.copy(alpha = .16f)), contentAlignment = Alignment.Center) { Text(icon, fontFamily = TiroFamily, fontSize = 18.sp, color = t.tx) }
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = t.tx)
            if (sub != null) Text(sub, fontSize = 12.5.sp, lineHeight = 17.sp, color = t.mu)
        }
    }
}

// ───────────────────────── the end ─────────────────────────

@Composable
internal fun Diya(modifier: Modifier) {
    val f by rememberInfiniteTransition(label = "diya").animateFloat(1f, 1.1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "flame")
    Canvas(modifier) {
        val s = size.width / 120f
        drawCircle(Color(0xFFFFC46B).copy(alpha = .16f), 56 * s, Offset(60 * s, 60 * s))
        drawPath(Path().apply { moveTo(22 * s, 70 * s); lineTo(98 * s, 70 * s); cubicTo(94 * s, 90 * s, 78 * s, 100 * s, 60 * s, 100 * s); cubicTo(42 * s, 100 * s, 26 * s, 90 * s, 22 * s, 70 * s); close() }, Color(0xFFC9A24E))
        scale(2f - f, f, Offset(60 * s, 66 * s)) {
            drawPath(Path().apply { moveTo(60 * s, 22 * s); cubicTo(72 * s, 38 * s, 72 * s, 50 * s, 60 * s, 66 * s); cubicTo(48 * s, 50 * s, 48 * s, 38 * s, 60 * s, 22 * s); close() }, Color(0xFFF2B45C))
            drawPath(Path().apply { moveTo(60 * s, 40 * s); cubicTo(65 * s, 48 * s, 65 * s, 54 * s, 60 * s, 62 * s); cubicTo(55 * s, 54 * s, 55 * s, 48 * s, 60 * s, 40 * s); close() }, Color(0xFFFFF2D2))
        }
    }
}

@Composable
private fun EndCard(book: Book, nav: ChapterNav?, verses: Int, t: RT, lang: String, onShare: () -> Unit, onAgain: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.padding(horizontal = 18.dp, vertical = 10.dp).fillMaxWidth().clip(shape).background(Brush.verticalGradient(listOf(t.ac.copy(alpha = .24f).compositeOver(t.card), t.card))).border(1.dp, t.line, shape).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Diya(Modifier.size(58.dp))
        val head = when { nav == null -> RdTx.done.pick(lang); nav.next == null -> RdTx.fullDone.pick(lang); else -> "${nav.long.numberText(nav.part, lang).ifEmpty { nav.title }} ${RdTx.partDone.pick(lang)}" }
        Text(head, fontFamily = TiroFamily, fontSize = 22.sp, lineHeight = 30.sp, color = t.ac, textAlign = TextAlign.Center)
        if (nav == null) {
            Text("${book.title.pick(lang)} · ${num(verses, lang)} ${(if (book.id == "vishnu-sahasranama") Tx.shlokas else Tx.verses).pick(lang)}", fontSize = 12.5.sp, color = t.mu, textAlign = TextAlign.Center)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftButton(RdTx.family.pick(lang), t, Modifier.weight(1f), onShare)
                MainButton(RdTx.reread.pick(lang), null, t, Modifier.weight(1f), onAgain)
            }
            return@Column
        }
        val done = nav.read + nav.part.id
        Text("${num(nav.long.path.count { it.id in done }, lang)} / ${num(nav.long.path.size, lang)} ${Tx.readCount.pick(lang)}", fontSize = 12.5.sp, color = t.mu)
        Row(Modifier.padding(vertical = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            nav.long.path.forEach { Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(if (it.id in done) t.gd else t.line)) }
        }
        if (nav.next == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftButton(RdTx.family.pick(lang), t, Modifier.weight(1f), onShare)
                MainButton(RdTx.finish.pick(lang), null, t, Modifier.weight(1f), nav.onDone)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f).heightIn(min = 56.dp).clip(RoundedCornerShape(12.dp)).background(t.gd.copy(alpha = .14f)).clickable(onClick = nav.onStop).padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(RdTx.stopHere.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = t.tx)
                    Text(RdTx.saved.pick(lang), fontSize = 11.sp, lineHeight = 14.sp, color = t.mu, textAlign = TextAlign.Center)
                }
                MainButton("${RdTx.next.pick(lang)} ›", nav.next.first, t, Modifier.weight(1.25f), nav.onDone)
            }
        }
    }
}

@Composable
private fun MainButton(text: String, sub: String?, t: RT, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.heightIn(min = 46.dp).clip(RoundedCornerShape(12.dp)).background(t.ac).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = t.bg, textAlign = TextAlign.Center)
        if (sub != null) Text(sub, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, color = t.bg.copy(alpha = .85f), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

// ───────────────────────── go to… ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoSheet(
    book: Book, nav: ChapterNav?, prefs: ReaderPrefs, t: RT, lang: String, mala: Boolean, samput: Boolean, onSamput: () -> Unit,
    onClose: () -> Unit, onMala: () -> Unit, onVerse: (Int, String) -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(interactionSource = null, indication = null, onClick = onClose), contentAlignment = Alignment.BottomCenter) {
        androidx.compose.animation.AnimatedVisibility(remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } }, enter = slideInVertically { it }) {
            Column(
                Modifier.fillMaxWidth().padding(top = 90.dp).clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(t.card).pointerInput(Unit) { detectTapGestures { } }
                    .verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars).padding(16.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(CircleShape).background(t.line))
                Text("${book.title.pick(lang)} · ${RdTx.where.pick(lang)}", fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = t.tx, modifier = Modifier.padding(top = 10.dp))
                if (mala) Box(Modifier.padding(top = 10.dp)) { SoftButton("◎ " + Tx.mala.pick(lang), t, Modifier.fillMaxWidth(), onMala) }
                if (nav != null) {
                    Row(Modifier.padding(vertical = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        nav.long.path.forEach { Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(if (it === nav.part) t.ac else if (it.id in nav.read) t.gd else t.line)) }
                    }
                }
                val marks = prefs.marksOf(book.id)
                if (marks.isNotEmpty()) {
                    SheetHead("🔖 " + RdTx.marks.pick(lang), t)
                    book.chapters.forEachIndexed { ch, c -> c.verses.filter { it.id in marks }.forEach { v ->
                        Text(
                            "${num(verseNumber(v), lang)} · ${shown(v).lines().first()}", fontFamily = TiroFamily, fontSize = 14.5.sp, color = t.tx, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onVerse(ch, v.id) }.padding(horizontal = 8.dp, vertical = 12.dp),
                        )
                    } }
                }
                if (nav == null) return@Column
                SheetHead(nav.long.mainTitle.pick(lang), t)
                nav.long.parts.filter { it.side == Side.MAIN }.groupBy { it.group }.forEach { (g, parts) ->
                    nav.long.groups.getOrNull(g)?.let { Text(it.name.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = t.gd, modifier = Modifier.padding(top = 6.dp)) }
                    parts.forEach { part ->
                        val here = part === nav.part; val read = part.id in nav.read
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (here) t.gd.copy(alpha = .16f) else Color.Transparent).clickable { onClose(); if (!here) nav.onGo(part.sections.first, null) }.heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(if (here) t.ac else t.line), contentAlignment = Alignment.Center) {
                                Text(if (read && !here) "✓" else part.numbers?.let { num(it.first, lang) } ?: "✦", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (here) t.bg else t.tx)
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(nav.long.fullTitle(part, lang), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = t.tx)
                                Text(timeText(minutesOf(book, part.sections), lang), fontSize = 12.sp, lineHeight = 15.sp, color = t.mu)
                            }
                            if (here) Text(RdTx.now.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = t.ac)
                        }
                    }
                }
                for ((side, head) in listOf(Side.BEFORE to RdTx.before, Side.AFTER to RdTx.after)) {
                    val parts = nav.long.parts.filter { it.side == side }.ifEmpty { null } ?: continue
                    SheetHead(head.pick(lang), t)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        parts.forEach { part ->
                            Text(
                                (if (part.id in nav.read) "✓ " else "") + part.title.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (part === nav.part) t.ac else t.tx,
                                modifier = Modifier.padding(vertical = 3.dp).clip(CircleShape).background(t.gd.copy(alpha = .13f)).clickable { onClose(); if (part !== nav.part) nav.onGo(part.sections.first, null) }.padding(horizontal = 13.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
                if (book.id == DURGA) {
                    Row(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(t.gd.copy(alpha = .1f)).clickable(onClick = onSamput).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(RdTx.samput.pick(lang), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = t.tx)
                            Text(RdTx.samputSub.pick(lang), fontSize = 12.sp, lineHeight = 16.sp, color = t.mu)
                        }
                        Text((if (samput) RdTx.on else RdTx.off).pick(lang), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = t.ac)
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetHead(text: String, t: RT) = Text(text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = t.ac, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))

/** Off when the phone's animations are off. */
internal fun stillPhone(ctx: android.content.Context) = Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
