@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.vidhilok.feature.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.vidhilok.core.designsystem.TiroFamily
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The reading page (design granth-v4): a paper book whose leaves turn under the finger. One verse at
 * a time is lit by the lamp; a tap on it goes on to the next, and each verse read is a marigold on
 * the garland above. At the end the garland is offered (GranthFinish).
 */

private const val SLOTS = 26

/**
 * The reading page: [chapters] one after another. [chapterNav]: one part of a long book; [mala]:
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
    val still = remember { stillPhone(ctx) }
    val prefs = remember { ReaderPrefs.get(ctx) }
    val history = remember { GranthHistory.get(ctx) }
    val t = prefs.theme(book.id)
    val words = remember(book.id) { Words.of(ctx, book.id) }
    val hasMeaning = remember(book.id) { book.chapters.any { ch -> ch.verses.any { it.meaning != null } } }
    val meanings = showMeaning && hasMeaning

    var unfolded by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    var peek by rememberSaveable { mutableStateOf<String?>(null) }
    var act by rememberSaveable { mutableStateOf<String?>(null) }
    var word by remember { mutableStateOf<HeldWord?>(null) }
    var share by rememberSaveable { mutableStateOf<String?>(null) }
    var sheet by rememberSaveable { mutableStateOf(false) }
    var info by rememberSaveable { mutableStateOf(false) }
    var colours by rememberSaveable { mutableStateOf(false) }
    var malaOpen by rememberSaveable { mutableStateOf(false) }
    var samput by rememberSaveable { mutableStateOf(false) }
    var finished by rememberSaveable { mutableStateOf(false) }
    var voice by remember { mutableStateOf<VoiceFollow?>(null) }
    var micDenied by remember { mutableStateOf(false) }

    val bits = remember(book.id, chapters, unfolded) { bitsOf(book, chapters, chapterNav != null, unfolded) }
    // Where each verse is first met.
    val stepOf = remember(bits) {
        val m = HashMap<String, Int>()
        bits.forEachIndexed { i, b ->
            when (b) {
                is Bit.Text -> { b.lead.forEach { m.putIfAbsent(it.id, i) }; m.putIfAbsent(b.verse.id, i) }
                is Bit.Fold -> b.verses.forEach { m.putIfAbsent(it.id, i) }
                else -> {}
            }
        }
        m
    }
    // The flowers: one for every verse; a long verse in pieces is one.
    val total = remember(bits) { bits.count { it is Bit.Text && it.last } }
    val doneBefore = remember(bits) { var n = 0; IntArray(bits.size) { i -> n.also { if ((bits[i] as? Bit.Text)?.last == true) n++ } } }
    val firstStop = remember(bits) { bits.indexOfFirst { it.stop }.coerceAtLeast(0) }

    val begin = remember(book.id) {
        startVerse?.let { stepOf[it] } ?: chapterStop(bits, startAt) ?: firstStop
    }
    var cur by rememberSaveable { mutableIntStateOf(begin) }
    LaunchedEffect(bits) { if (cur > bits.lastIndex) cur = firstStop }
    val here = bits.getOrNull(cur) ?: bits[firstStop.coerceIn(0, bits.lastIndex)]
    val ch = chapterOf(here) ?: chapters.firstOrNull() ?: 0

    // Every word of the text in order, and where each verse's or piece's words begin.
    val (firstWord, allWords) = remember(bits) {
        val first = HashMap<String, Int>(); val all = ArrayList<String>()
        bits.forEach { b ->
            if (b is Bit.Text) (b.lead + b.piece).forEach { v -> first[v.id] = all.size; WORD.findAll(shown(v)).forEach { all += it.value } }
        }
        first to all
    }

    // ── what is kept on the phone ──
    val counted = remember(book.id) { HashSet<String>() }
    val lastTouch = remember { longArrayOf(System.currentTimeMillis()) }
    fun count(steps: IntRange) {
        val new = steps.mapNotNull { (bits.getOrNull(it) as? Bit.Text)?.takeIf { b -> b.last }?.verse?.id }.count { counted.add(it) }
        if (new > 0) history.add(book.id, 0, new)
    }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(book.id, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(15_000)
                // A phone left lying open is not reading.
                if (voice != null || System.currentTimeMillis() - lastTouch[0] < 150_000) history.add(book.id, 15, 0)
            }
        }
    }
    if (onVisibleChapter != null) {
        val hear by rememberUpdatedState<(Int) -> Unit>(onVisibleChapter)
        LaunchedEffect(ch) { if (here.stop) hear(ch) }
    }
    val savedPlace = remember(book.id) { prefs.place(book.id) }
    val resumeAt = savedPlace?.let { stepOf[it] }?.takeIf { startVerse == null && it > begin + 2 }
    var offerResume by rememberSaveable { mutableStateOf(resumeAt != null) }
    LaunchedEffect(cur, finished) {
        if (finished) return@LaunchedEffect
        delay(500)
        if (cur > begin + 2) offerResume = false
        val v = (bits.getOrNull(cur) as? Bit.Text)?.verse ?: return@LaunchedEffect
        // The first verses do not wipe out an old place: it is still being offered.
        if (cur > begin + 2 || !offerResume && (cur > firstStop || begin > firstStop)) prefs.setPlace(book.id, v.id)
    }

    // ── voice ──
    fun endVoice() { voice?.stop(); voice = null }
    fun beginVoice() {
        act = null; word = null; colours = false; offerResume = false; micDenied = false
        val from = (bits.getOrNull(cur) as? Bit.Text)?.let { firstWord[(it.lead.firstOrNull() ?: it.piece).id] } ?: 0
        voice = VoiceFollow(ctx, allWords, from).also { it.start() }
    }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) beginVoice() else micDenied = true }
    fun voiceTapped() {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) beginVoice() else askMic.launch(Manifest.permission.RECORD_AUDIO)
    }
    val view = LocalView.current
    DisposableEffect(voice) {
        view.keepScreenOn = voice != null
        val v = voice
        onDispose { v?.stop(); view.keepScreenOn = false }
    }
    // Leaving the app ends the listening: the mic is never on out of sight.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { endVoice() }

    fun finish() { endVoice(); act = null; word = null; colours = false; prefs.setPlace(book.id, null); finished = true }
    fun goTo(step: Int) { word = null; act = null; cur = step; lastTouch[0] = System.currentTimeMillis() }
    fun advance() {
        count(cur..cur)
        val next = (cur + 1..bits.lastIndex).firstOrNull { bits[it].stop }
        if (next == null) finish() else goTo(next)
    }
    val spoken by remember(voice, bits) {
        derivedStateOf {
            voice?.let { vo ->
                if (vo.at >= allWords.size) bits.size
                else bits.indexOfLast { b -> b is Bit.Text && (firstWord[(b.lead.firstOrNull() ?: b.piece).id] ?: 0) <= vo.at }
            } ?: -1
        }
    }
    LaunchedEffect(spoken) {
        if (spoken >= bits.size) { count(cur..bits.lastIndex); delay(700); finish() }
        else if (spoken >= 0 && spoken != cur) { if (spoken > cur) count(cur until spoken); goTo(spoken) }
    }

    val canGo = chapterNav != null || mala || prefs.marksOf(book.id).isNotEmpty()
    BackHandler(enabled = voice != null || share != null || sheet || act != null || word != null || colours || finished) {
        when {
            share != null -> share = null
            finished -> finished = false
            sheet -> sheet = false
            colours -> colours = false
            act != null || word != null -> { act = null; word = null }
            else -> endVoice()
        }
    }
    LightStatusIcons(t.dark || share != null)

    val bg by animateColorAsState(t.bg, tween(400), label = "bg")
    Box(
        Modifier.fillMaxSize().background(bg).pointerInput(Unit) {
            // Two fingers change the text size, a step at a time.
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val from = prefs.size; var zoom = 1f
                do {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    lastTouch[0] = System.currentTimeMillis()
                    if (e.changes.count { it.pressed } > 1) {
                        zoom *= e.calculateZoom()
                        val want = stepSize(from * zoom)
                        if (want != stepSize(prefs.size)) prefs.size = want
                        e.changes.forEach { it.consume() }
                    }
                } while (e.changes.any { it.pressed })
            }
        },
    ) {
        if (!still) Motes(t)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars)) {
            // ── top bar ──
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundBack(t.tx, lang, onClick = onBack)
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { if (canGo) sheet = true else info = true }.heightIn(min = 48.dp).padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(book.title.pick(lang) + if (canGo) " ▾" else "", fontFamily = TiroFamily, fontSize = 18.sp, lineHeight = 24.sp, color = t.ac, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub =
                        if (voice != null) "${RdTx.along.pick(lang)} · ${RdTx.byVoice.pick(lang)}" else if (chapterNav != null) "${chapterNav.title} · ${num((doneBefore.getOrElse(cur) { 0 } + 1).coerceAtMost(total.coerceAtLeast(1)), lang)} / ${num(total, lang)}"
                        else if (book.chapters.size > 1) chapterTitle(book, ch, lang) else null
                    if (sub != null) Text(sub, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = t.mu, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { info = true }.semantics { contentDescription = GTx.info.pick(lang) }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(25.dp).border(1.8.dp, t.tx, CircleShape), contentAlignment = Alignment.Center) { Text("i", fontFamily = TiroFamily, fontSize = 16.sp, lineHeight = 18.sp, color = t.tx) }
                }
            }
            GarlandThread(doneBefore.getOrElse(cur) { 0 }, total, t, lang, still)

            // ── the book ──
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(start = 12.dp, end = 16.dp, top = 4.dp, bottom = 16.dp)) {
                val density = LocalDensity.current
                val measurer = rememberTextMeasurer(cacheSize = 0)
                val base = LocalTextStyle.current
                val look = remember(prefs.size, base) { ReadStyles(base, prefs.size) }
                val gauge = remember(constraints.maxWidth, density) { Gauge(measurer, density, constraints.maxWidth - with(density) { INSET_W.toPx() }.roundToInt()) }
                val pages = remember(bits, constraints, density, look, meanings, peek, samput, lang) {
                    val room = constraints.maxHeight - with(density) { INSET_H.toPx() }
                    leavesOf(
                        bits.map { gauge.height(it, book, look, lang, samput, peek, meanings) },
                        bits.map { it is Bit.Title || it is Bit.Head || it is Bit.Fold }, bits.map { it is Bit.Adhyay }, room,
                    )
                }
                Pile(
                    pages, cur, t, lang, still,
                    onStep = { p -> goTo(pages[p].firstOrNull { bits[it].stop } ?: pages[p].first) },
                    onRead = { p -> pages.getOrNull(p)?.let { if (cur in it) count(cur..it.last) } },
                    onEnd = { finish() },
                ) { p, lampAt ->
                    pages[p].forEach { i ->
                        when (val b = bits[i]) {
                            Bit.Title -> TitleBit(book, t, lang, look)
                            is Bit.Head -> Text(chapterTitle(book, b.ch, lang), style = look.head, color = t.ac, modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 8.dp))
                            is Bit.Adhyay -> Column(Modifier.underLamp(cur == i, lampAt).clickable(interactionSource = null, indication = null) { advance() }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("॥ ॐ नमश्चण्डिकायै ॥", style = look.head, color = t.ac)
                                if (chapterNav != null) AdhyayHead(book, chapterNav, b.ch, t, lang)
                                if (!book.checked) Text(stringResource(R.string.text_not_checked), style = look.note, color = t.mu)
                            }
                            is Bit.Fold -> FoldBit(b, t, lang, look) { unfolded = unfolded + b.ch; cur = i }
                            is Bit.Text -> TextBit(
                                book.id, b, cur == i, t, lang, prefs, look, words, voice, firstWord, lampAt,
                                meaning = b.verse.meaning?.takeIf { b.last && voice == null && (meanings || peek == b.verse.id) },
                                samput = samput && inSamput(b), closeSamput = samput && inSamput(b) && (bits.getOrNull(i + 1) as? Bit.Text)?.let { inSamput(it) } != true,
                                held = word,
                                onTap = { if (voice == null) { if (word != null || act != null) { word = null; act = null } else if (cur == i) advance() else goTo(i) } },
                                onWord = { w -> act = null; word = if (word == w) null else w; if (cur != i) cur = i },
                                onHold = { w -> if (voice == null) { cur = i; word = w; act = b.verse.id } },
                            )
                        }
                    }
                }
                word?.let { w ->
                    // Over the half of the page the lamp is not on.
                    val low = pages.firstOrNull { cur in it }?.let { r -> cur - r.first >= (r.last - r.first + 1) / 2f && r.last > r.first } == true
                    Box(Modifier.align(if (low) Alignment.TopCenter else Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 14.dp).clickable(interactionSource = null, indication = null) { word = null }) {
                        WordBubble(w.text, words[w.text], if (meanings) null else (here as? Bit.Text)?.verse?.meaning, lang)
                    }
                }
            }

            // ── foot ──
            val vo = voice
            if (vo != null) {
                VoicePanel(
                    vo, t, lang, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    onVerse = { (here as? Bit.Text)?.let { vo.moveTo(firstWord[(it.lead.firstOrNull() ?: it.piece).id] ?: 0) } }, onClose = { endVoice() },
                )
            } else {
                GranthDock(
                    t, lang, prefs, if (hasMeaning) meanings else null, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    onMeaning = { peek = null; onShowMeaningChange(!showMeaning) }, onVoice = { voiceTapped() }, onColour = { act = null; word = null; colours = true },
                )
            }
        }

        // ── over the page ──
        val foot = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
        val acting = act?.let { id -> bits.firstNotNullOfOrNull { b -> (b as? Bit.Text)?.verse?.takeIf { it.id == id } } }
        if (voice == null && acting != null) {
            Actions(
                book.id, acting, t, lang, prefs, foot, meaningOn = meanings || peek == acting.id,
                onMeaning = { peek = acting.id; act = null; word = null }, onShare = { share = acting.id; act = null; word = null }, onClose = { act = null; word = null },
            )
        } else if (micDenied || offerResume && resumeAt != null) {
            Column(foot.padding(bottom = 84.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (micDenied) Text(RdTx.denied.pick(lang), fontSize = 13.sp, lineHeight = 18.sp, color = t.tx, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(t.card).border(1.dp, t.line, RoundedCornerShape(14.dp)).clickable { micDenied = false }.padding(12.dp))
                else if (resumeAt != null) Box(
                    Modifier.shadow(8.dp, CircleShape).clip(CircleShape).background(t.tx).clickable(role = Role.Button) { offerResume = false; goTo(resumeAt) }.heightIn(min = 48.dp).padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("${GTx.goOn.pick(lang)} · ${num(doneBefore[resumeAt] + 1, lang)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = t.bg) }
            }
        }
        if (colours) ColourSheet(t, lang, onPick = { prefs.setTheme(it) }) { colours = false }
        if (finished) {
            GranthFinish(
                book, chapterNav, total, t, lang, still,
                onAgain = { finished = false; counted.clear(); goTo(firstStop) },
                onShare = { share = (bits.getOrNull(cur) as? Bit.Text)?.verse?.id ?: bits.firstNotNullOfOrNull { (it as? Bit.Text)?.verse?.id } }, onHome = onBack,
            )
        }
        if (!prefs.coachSeen && voice == null && !finished) ReadCoach(t, lang) { prefs.coachSeen = true }
        if (sheet) {
            GoSheet(
                book, chapterNav, prefs, t, lang, mala, samput, { samput = !samput }, onClose = { sheet = false }, onMala = { sheet = false; malaOpen = true },
                onVerse = { c, id -> sheet = false; stepOf[id]?.let { goTo(it) } ?: chapterNav?.onGo?.invoke(c, id) },
            )
        }
        if (info) GranthInfo(book, if (chapterNav == null && book.chapters.size > 1) chapters else emptyList(), lang, onClose = { info = false }) { c -> info = false; chapterStop(bits, c)?.let { goTo(it) } }
        share?.let { id ->
            bits.firstNotNullOfOrNull { b -> (b as? Bit.Text)?.takeIf { it.verse.id == id } }?.let { VerseShare(book, Row_.V(it.ch, it.verse), chapterNav?.title, senderName, lang) { share = null } }
        }
    }

    if (malaOpen) {
        val steps = remember(bits) { bits.indices.filter { i -> (bits[i] as? Bit.Text)?.let { stepOf[it.verse.id] == i } == true } }
        val rows = remember(steps) { steps.map { i -> (bits[i] as Bit.Text).let { Row_.V(it.ch, it.verse) } } }
        MalaDialog(book, rows, if (t.dark) Color(0xFF9E3B24) else t.ac, onDismiss = { malaOpen = false }) { row -> malaOpen = false; goTo(steps[row]) }
    }
}

/** A word being looked at: in which verse or piece, and its letters there. */
internal data class HeldWord(val verse: String, val range: IntRange, val text: String)

private fun stepSize(size: Float) = (((size.coerceIn(ReaderPrefs.MIN_SIZE, ReaderPrefs.MAX_SIZE) - ReaderPrefs.MIN_SIZE) / 2f).roundToInt() * 2 + ReaderPrefs.MIN_SIZE)

private fun chapterOf(b: Bit): Int? = when (b) { is Bit.Text -> b.ch; is Bit.Adhyay -> b.ch; is Bit.Head -> b.ch; is Bit.Fold -> b.ch; Bit.Title -> null }
private fun chapterStop(bits: List<Bit>, ch: Int): Int? = bits.indexOfFirst { it.stop && chapterOf(it) == ch }.takeIf { it >= 0 }
private fun inSamput(b: Bit.Text) = b.ch in DURGA_ADHYAYS && b.verse.kind == "shloka" && speakerOf(b.verse.text) == null

// ───────────────────────── the measure of things ─────────────────────────

private val INSET_L = 20.dp
private val INSET_R = 14.dp
private val INSET_T = 20.dp
private val INSET_B = 26.dp
private val INSET_W = INSET_L + INSET_R + 10.dp // and 5 dp either side of a verse
private val INSET_H = INSET_T + INSET_B

/** The type of the page. The same styles are measured and drawn, so a page holds just what fits. */
internal class ReadStyles(base: TextStyle, val size: Float) {
    private val tiro = base.merge(TextStyle(fontFamily = TiroFamily, textAlign = TextAlign.Center, lineBreak = LineBreak.Heading))
    val verse = tiro.merge(TextStyle(fontSize = size.sp, lineHeight = (size * 1.62f).sp))
    val prose = tiro.merge(TextStyle(fontSize = (size * .94f).sp, lineHeight = (size * 1.58f).sp, textAlign = TextAlign.Start, lineBreak = LineBreak.Paragraph))
    val lead = tiro.merge(TextStyle(fontSize = (size * .86f).sp, lineHeight = (size * 1.4f).sp))
    val head = tiro.merge(TextStyle(fontSize = 21.sp, lineHeight = 29.sp))
    val meaning = base.merge(TextStyle(fontSize = (size * .74f).coerceAtLeast(14f).sp, lineHeight = (size * .74f).coerceAtLeast(14f).times(1.48f).sp, textAlign = TextAlign.Center))
    val name = base.merge(TextStyle(fontFamily = TiroFamily, fontSize = (size * .78f).sp, lineHeight = (size * 1.14f).sp))
    val gloss = meaning.merge(TextStyle(textAlign = TextAlign.Start))
    val note = base.merge(TextStyle(fontSize = 12.5.sp, lineHeight = 17.sp, textAlign = TextAlign.Center))
    val mantra = tiro.merge(TextStyle(fontSize = 14.5.sp, lineHeight = 23.sp))
    fun of(v: Verse) = if (v.kind == "prose") prose else verse
}

/** Vishnu Sahasranama's meanings are lists of "name — meaning"; null for any other text. */
internal fun nameMeanings(bookId: String, text: String): Pair<String?, List<Pair<String, String>>>? {
    if (bookId != "vishnu-sahasranama" || text.split(" — ").size <= 2) return null
    val head = Regex("^\\(([^)]*)\\)\\s*").find(text)
    val rows = text.substring(head?.range?.last?.plus(1) ?: 0).trimEnd('।').split(Regex(";\\s*")).map { it.split(" — ", limit = 2).let { b -> b[0] to b.getOrElse(1) { "" } } }
    return head?.groupValues?.get(1) to rows
}

private val NAME_W = 104.dp

/** Heights of the bits, from the very texts and styles they are drawn with. */
private class Gauge(val m: TextMeasurer, val d: Density, val width: Int) {
    private val seen = HashMap<Triple<String, TextStyle, Int>, Int>()
    private fun text(s: String, style: TextStyle, w: Int = width) =
        seen.getOrPut(Triple(s, style, w)) { m.measure(s, style, constraints = Constraints(maxWidth = w.coerceAtLeast(1)), density = d).size.height }.toFloat()

    fun height(b: Bit, book: Book, look: ReadStyles, lang: String, samput: Boolean, peek: String?, meanings: Boolean): Float = with(d) {
        val gap = 2.dp.toPx()
        gap + when (b) {
            Bit.Title -> 134.dp.toPx() + text("॥ ${book.title.pick(lang)} ॥", look.head) + if (book.checked) 0f else text(NOT_CHECKED_MEASURE, look.note) * 1.2f + 6.dp.toPx()
            is Bit.Head -> 16.dp.toPx() + text(chapterTitle(book, b.ch, lang), look.head)
            is Bit.Adhyay -> 0f
            is Bit.Fold -> 24.dp.toPx() + text(RdTx.fold.pick(lang), look.note) * 2 + text("अ", look.lead)
            is Bit.Text -> {
                var h = 18.dp.toPx() + text(shown(b.piece), look.of(b.piece))
                b.lead.forEach { v ->
                    h += 6.dp.toPx() + if (speaks(v)) 12.dp.toPx() + text(shown(v), look.lead, width - 28.dp.roundToPx()) + (speakerOf(v.text)?.let { text(it.who.pick(lang), look.note) } ?: 0f)
                    else text("❖  ${shown(v)}  ❖", look.lead)
                }
                if (samput && inSamput(b)) h += 2 * (24.dp.toPx() + text(SAMPUT, look.mantra, width - 24.dp.roundToPx()) + text(RdTx.samput.pick(lang), look.note))
                val meaning = b.verse.meaning
                if (meaning != null && b.last && (meanings || peek == b.verse.id)) {
                    val s = meaning.pick(lang)
                    val rows = nameMeanings(book.id, s)
                    h += 6.dp.toPx() + if (rows == null) text(s, look.meaning) else {
                        (rows.first?.let { text(it, look.note) } ?: 0f) + rows.second.map { (name, what) -> 3.dp.toPx() + maxOf(text(name, look.name, NAME_W.roundToPx()), text(what, look.gloss, width - (NAME_W + 8.dp).roundToPx())) }.sum()
                    }
                }
                h
            }
        }
    }
}

/** As long as the longest of the three notes: only its height is wanted. */
private const val NOT_CHECKED_MEASURE = "यह पाठ अभी किसी पंडित जी ने नहीं जाँचा है। कोई भूल दिखे तो हमें ज़रूर बताएँ।"

// ───────────────────────── the leaves ─────────────────────────

private val noLamp: (Float) -> Unit = { }
private val turnEase = CubicBezierEasing(.45f, .05f, .3f, 1f)

/**
 * The book and its turning leaves. [cur]'s page is on top; when it changes, the leaf turns over.
 * A finger drawing sideways carries the leaf with it: [onRead] a page gone past, [onStep] the page
 * now open, [onEnd] past the last.
 */
@Composable
private fun Pile(
    pages: List<IntRange>, cur: Int, t: RT, lang: String, still: Boolean,
    onStep: (Int) -> Unit, onRead: (Int) -> Unit, onEnd: () -> Unit,
    content: @Composable (page: Int, lampAt: (Float) -> Unit) -> Unit,
) {
    fun pageOf(step: Int) = pages.indexOfFirst { step in it }.coerceAtLeast(0)
    var shown by remember(pages) { mutableIntStateOf(pageOf(cur)) }
    var to by remember(pages) { mutableIntStateOf(-1) }
    var p by remember(pages) { mutableFloatStateOf(0f) }
    var held by remember(pages) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val step by rememberUpdatedState(onStep); val read by rememberUpdatedState(onRead); val end by rememberUpdatedState(onEnd)
    LaunchedEffect(pages, cur) {
        val goal = pageOf(cur)
        if (goal == shown) return@LaunchedEffect
        held = false
        if (still) { shown = goal; to = -1; p = 0f; return@LaunchedEffect }
        if (to != goal) { p = 0f; to = goal }
        animate(p, 1f, animationSpec = tween(((1 - p) * 720).toInt().coerceAtLeast(120), easing = turnEase)) { v, _ -> p = v }
        shown = goal; to = -1; p = 0f
    }
    val lamp = remember { Animatable(-1f) }
    val lampAt: (Float) -> Unit = remember(still) { { y -> if (abs(lamp.targetValue - y) > 1f) scope.launch { if (still || lamp.value < 0f) lamp.snapTo(y) else lamp.animateTo(y, tween(600)) } } }

    val name = GTx.page(shown + 1, pages.size, lang)
    val nextName = GTx.pages.pick(lang); val backName = GTx.back.pick(lang)
    Box(
        Modifier.fillMaxSize()
            .drawBehind {
                // The other leaves, under this one.
                drawRoundRect(Color.Black.copy(alpha = .16f), Offset(5.dp.toPx(), 10.dp.toPx()), Size(size.width, size.height), CornerRadius(12.dp.toPx()))
                for (i in 4 downTo 1) {
                    val o = i * 1.3f * density
                    drawRoundRect(if (i % 2 == 0) t.line else lerp(t.line, t.card, .7f), Offset(o, 3.dp.toPx() + o), Size(size.width, size.height - 3.dp.toPx()), CornerRadius(11.dp.toPx()))
                }
            }
            .semantics {
                stateDescription = name
                customActions = listOf(
                    CustomAccessibilityAction(nextName) { if (shown < pages.lastIndex) { read(shown); step(shown + 1) } else end(); true },
                    CustomAccessibilityAction(backName) { if (shown > 0) step(shown - 1); shown > 0 },
                )
            }
            .pointerInput(pages, still) {
                val way = 250.dp.toPx()
                var dx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dx = 0f; if (to < 0) held = true },
                    onDragCancel = { if (held) { held = false; to = -1; p = 0f } },
                    onDragEnd = {
                        if (!held) return@detectHorizontalDragGestures
                        val goal = to
                        when {
                            goal < 0 -> { held = false; if (dx < -70.dp.toPx() && shown == pages.lastIndex) { read(shown); end() } }
                            abs(dx) / way > .22f -> { held = false; if (goal > shown) read(shown); step(goal) }
                            else -> scope.launch {
                                animate(p, 0f, animationSpec = tween(260)) { v, _ -> p = v }
                                held = false; to = -1
                            }
                        }
                    },
                ) { change, d ->
                    if (!held) return@detectHorizontalDragGestures
                    change.consume(); dx += d
                    val goal = if (dx < 0) shown + 1 else shown - 1
                    if (goal in pages.indices && !still) { to = goal; p = (abs(dx) / way).coerceIn(0f, .96f) }
                    else if (goal in pages.indices) to = goal
                    else { to = -1; p = 0f }
                }
            },
    ) {
        val top = if (to < 0) -1 else minOf(shown, to)
        val under = if (to < 0) shown else maxOf(shown, to)
        for (page in listOf(under, top)) if (page in pages.indices) key(page) {
            // The upper leaf hangs by its left edge; past upright its bare back is seen.
            fun angle() = if (page != top || still) 0f else -176f * (if (to > shown) p else 1 - p)
            Leaf(
                page, pages.size, t, lang, { lamp.value }, active = page == shown,
                Modifier.graphicsLayer {
                    if (page == top) { transformOrigin = TransformOrigin(0f, .5f); rotationY = angle(); cameraDistance = 16f * density; if (still) alpha = if (to < 0 || page == shown) 1f else 0f }
                }.drawWithContent {
                    val a = abs(angle())
                    if (a > 90f) drawRoundRect(Brush.horizontalGradient(listOf(lerp(t.card, Color.Black, .16f), t.card)), cornerRadius = CornerRadius(8.dp.toPx()))
                    else {
                        drawContent()
                        if (a > 0f) drawRoundRect(Brush.horizontalGradient(0f to Color.Transparent, .5f to Color.Black.copy(alpha = .2f * a / 90f), .88f to Color.White.copy(alpha = .2f * a / 90f), 1f to Color.Black.copy(alpha = .1f)), cornerRadius = CornerRadius(8.dp.toPx()))
                    }
                },
            ) { content(page, if (page == shown || page == to) lampAt else noLamp) }
        }
    }
}

private val LeafShape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 11.dp, bottomEnd = 11.dp)

@Composable
private fun Leaf(page: Int, of: Int, t: RT, lang: String, lamp: () -> Float, active: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxSize().clip(LeafShape).background(t.card).drawBehind {
            // The gutter, the gold rules, and the lamplight round the verse being read.
            drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = .16f), Color.Transparent), 0f, 18.dp.toPx()))
            val y = lamp().let { if (it < 0f || !active) size.height * .4f else it }
            val r = size.width * .95f
            if (t.dark) {
                drawRect(Brush.radialGradient(0f to t.gd.copy(alpha = .15f), .45f to Color.Transparent, 1f to Color.Black.copy(alpha = .36f), center = Offset(size.width / 2, y), radius = r))
            } else drawRect(Brush.radialGradient(.36f to Color.Transparent, .85f to Color(0xFFD2A968).copy(alpha = .2f), 1f to Color(0xFFB9884A).copy(alpha = .28f), center = Offset(size.width / 2, y), radius = r))
            fun rule(inset: Float, alpha: Float) = drawRoundRect(
                t.gd.copy(alpha = alpha), Offset((INSET_L - 6.dp).toPx() + inset, 9.dp.toPx() + inset), Size(size.width - (INSET_L + 3.dp).toPx() - 2 * inset, size.height - 18.dp.toPx() - 2 * inset),
                CornerRadius(3.dp.toPx()), style = Stroke(1.dp.toPx()),
            )
            rule(0f, .75f); rule(-3.5.dp.toPx(), .4f)
        },
    ) {
        Column(
            Modifier.fillMaxSize().padding(start = INSET_L, end = INSET_R, top = INSET_T, bottom = INSET_B).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) { content() }
        Text(
            num(page + 1, lang), fontFamily = TiroFamily, fontSize = 13.sp, lineHeight = 16.sp, color = t.mu,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).background(t.card).padding(horizontal = 9.dp).clearAndSetSemantics { contentDescription = GTx.page(page + 1, of, lang) },
        )
    }
}

/** Tells the lamp where the verse being read stands on its leaf. */
@Composable
private fun Modifier.underLamp(on: Boolean, report: (Float) -> Unit): Modifier {
    if (!on) return this
    return onGloballyPositioned { c ->
        // The leaf is the scrolling column's parent; its padding is the inset at the top.
        val column = c.parentLayoutCoordinates ?: return@onGloballyPositioned
        val view: LayoutCoordinates = column.parentLayoutCoordinates ?: column
        if (c.isAttached && view.isAttached) report(view.localPositionOf(c, Offset(0f, c.size.height / 2f)).y.coerceAtLeast(0f))
    }
}

// ───────────────────────── what stands on a leaf ─────────────────────────

@Composable
private fun TitleBit(book: Book, t: RT, lang: String, look: ReadStyles) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        DeityArch(book.id, 104.dp, Modifier.width(104.dp))
        Text("॥ ${book.title.pick(lang)} ॥", style = look.head, color = t.ac)
        if (!book.checked) Text(stringResource(R.string.text_not_checked), style = look.note, color = t.mu, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun FoldBit(b: Bit.Fold, t: RT, lang: String, look: ReadStyles, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.padding(vertical = 4.dp).fillMaxWidth().clip(shape).border(1.dp, t.line, shape).clickable(role = Role.Button, onClick = onOpen).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(RdTx.fold.pick(lang), style = look.note, fontWeight = FontWeight.Bold, color = t.ac)
        val line = b.verses.map { it.text.trim() }.firstOrNull { it.length > 34 } ?: b.verses.last().text.trim()
        Text(line.lines().first(), style = look.lead, color = t.tx.copy(alpha = .72f), textAlign = TextAlign.Start, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(RdTx.full.pick(lang), style = look.note, fontWeight = FontWeight.Bold, color = t.ac)
    }
}

@Composable
private fun TextBit(
    bookId: String, b: Bit.Text, on: Boolean, t: RT, lang: String, prefs: ReaderPrefs, look: ReadStyles, words: Map<String, WordMeaning>,
    voice: VoiceFollow?, firstWord: Map<String, Int>, lampAt: (Float) -> Unit, meaning: Localized?, samput: Boolean, closeSamput: Boolean, held: HeldWord?,
    onTap: () -> Unit, onWord: (HeldWord) -> Unit, onHold: (HeldWord?) -> Unit,
) {
    val alpha by animateFloatAsState(if (on) 1f else .74f, tween(450), label = "dim")
    val hl = prefs.colorOf(bookId, b.verse.id)?.let { HL[it] }
    val bring = remember { BringIntoViewRequester() }
    LaunchedEffect(on) { if (on) runCatching { bring.bringIntoView() } }
    val next = GTx.nextVerse.pick(lang); val menu = GTx.verseMenu.pick(lang)
    Column(
        Modifier.fillMaxWidth().bringIntoViewRequester(bring).underLamp(on, lampAt).graphicsLayer { this.alpha = alpha }
            .clip(RoundedCornerShape(12.dp)).background(if (hl != null) hl.copy(alpha = .2f).compositeOver(t.card) else Color.Transparent)
            .combinedClickable(interactionSource = null, indication = null, onClickLabel = next, onLongClickLabel = menu, onLongClick = { onHold(null) }, onClick = onTap)
            .semantics { selected = on }
            .padding(horizontal = 5.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (samput) SamputBit(t, lang, look)
        val line: @Composable (Verse, TextStyle, Color, String, String) -> Unit = { v, style, color, before, after ->
            VerseLine(v, before, after, style, color, t, words, voice, firstWord[v.id] ?: 0, held?.takeIf { it.verse == v.id }?.range, onTap, onWord, onHold)
        }
        b.lead.forEach { v ->
            if (speaks(v)) {
                val who = speakerOf(v.text)
                val tint = who?.color?.let { if (t.dark) it else lerp(it, Color.Black, .5f) } ?: t.ac
                Column(Modifier.padding(bottom = 6.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = .12f)).padding(horizontal = 14.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    line(v, look.lead, tint, "", "")
                    who?.let { Text(it.who.pick(lang), style = look.note, color = t.mu) }
                }
            } else Box(Modifier.padding(bottom = 6.dp)) { line(v, look.lead, t.ac, "❖  ", "  ❖") }
        }
        line(b.piece, look.of(b.piece), t.tx, "", "")
        if (meaning != null) {
            val s = meaning.pick(lang)
            val rows = nameMeanings(bookId, s)
            Column(Modifier.padding(top = 6.dp).fillMaxWidth()) {
                if (rows == null) Text(s, style = look.meaning, color = t.mu, modifier = Modifier.fillMaxWidth())
                else {
                    rows.first?.let { Text(it, style = look.note, color = t.mu, modifier = Modifier.fillMaxWidth()) }
                    rows.second.forEach { (name, what) ->
                        Row(Modifier.padding(top = 3.dp).fillMaxWidth()) {
                            Text(name, style = look.name, color = t.ac, modifier = Modifier.width(NAME_W))
                            Spacer(Modifier.width(8.dp))
                            Text(what, style = look.gloss, color = t.mu, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        if (closeSamput) SamputBit(t, lang, look)
    }
}

@Composable
private fun SamputBit(t: RT, lang: String, look: ReadStyles) {
    Column(Modifier.padding(vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.gd.copy(alpha = .12f)).padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(RdTx.samput.pick(lang), style = look.note, fontWeight = FontWeight.Bold, color = t.ac)
        Text(SAMPUT, style = look.mantra, color = t.ac)
    }
}

/** A verse's words: hard ones carry a dotted line and open their meaning; with [voice], they light up as they are read. */
@Composable
private fun VerseLine(
    v: Verse, before: String, after: String, style: TextStyle, color: Color, t: RT, words: Map<String, WordMeaning>, voice: VoiceFollow?, wordsFrom: Int, open: IntRange?,
    onTap: () -> Unit, onWord: (HeldWord) -> Unit, onHold: (HeldWord?) -> Unit,
) {
    val own = shown(v)
    val text = before + own + after
    val shift = before.length
    val found = remember(text) { WORD.findAll(text).map { it.range }.toList() }
    val hard = remember(text, words) { if (words.isEmpty()) emptyList() else found.filter { text.substring(it.first, it.last + 1) in words } }
    // Only the verse being read redraws for each word.
    val at by remember(voice, wordsFrom, found) { derivedStateOf { voice?.let { (it.at - wordsFrom).coerceIn(-1, found.size) } } }
    val resting = voice?.paused == true
    val styled: AnnotatedString = buildAnnotatedString {
        append(text)
        val now = at
        if (now != null) {
            addStyle(SpanStyle(color = color.copy(alpha = .58f)), 0, text.length)
            if (now > 0) addStyle(SpanStyle(color = t.ac), 0, found[now - 1].last + 1)
            found.getOrNull(now)?.let { addStyle(SpanStyle(color = t.tx, background = (if (resting) t.ac else t.gd).copy(alpha = .34f)), it.first, it.last + 1) }
        } else {
            // The refrain ("नमस्तस्यै…") in the accent.
            var i = 0
            text.lines().forEach { l -> if (l.startsWith("नमस्तस्यै")) addStyle(SpanStyle(color = t.ac), i, i + l.length); i += l.length + 1 }
            open?.let { if (it.last + shift < text.length) addStyle(SpanStyle(background = t.gd.copy(alpha = .3f)), it.first + shift, it.last + shift + 1) }
        }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val tap by rememberUpdatedState(onTap); val word by rememberUpdatedState(onWord); val hold by rememberUpdatedState(onHold)
    Text(
        styled, style = style, color = color, onTextLayout = { layout = it },
        modifier = Modifier.fillMaxWidth().drawBehind {
            val l = layout ?: return@drawBehind
            if (voice != null || l.layoutInput.text.length != text.length) return@drawBehind
            hard.forEach { r ->
                val a = l.getBoundingBox(r.first); val b = l.getBoundingBox(r.last)
                val y = l.getLineBaseline(l.getLineForOffset(r.first)) + 6.dp.toPx()
                drawLine(t.gd, Offset(a.left, y), Offset(maxOf(b.right, a.right), y), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.5.dp.toPx())))
            }
        }.pointerInput(voice, words, text) {
            fun hitAt(p: Offset): Pair<Int, IntRange?> {
                val l = layout ?: return -1 to null
                val line = l.getLineForVerticalPosition(p.y)
                if (p.x < l.getLineLeft(line) || p.x > l.getLineRight(line)) return -1 to null
                val o = l.getOffsetForPosition(p)
                val i = found.indexOfFirst { o in it.first..it.last + 1 }
                return i to found.getOrNull(i)
            }
            fun heldWord(r: IntRange) = HeldWord(v.id, r.first - shift..r.last - shift, text.substring(r.first, r.last + 1))
            detectTapGestures(
                onLongPress = { p -> if (voice == null) hold(hitAt(p).second?.let { heldWord(it) }) },
                onTap = { p ->
                    val (i, hit) = hitAt(p)
                    when {
                        voice != null -> if (hit != null) voice.moveTo(wordsFrom + i)
                        hit != null && hit in hard -> word(heldWord(hit))
                        else -> tap()
                    }
                },
            )
        },
    )
}

// ───────────────────────── the garland, the light, the dock ─────────────────────────

/** The thread over the book: it fills with marigolds as the verses are read. */
@Composable
private fun GarlandThread(done: Int, total: Int, t: RT, lang: String, still: Boolean) {
    val full by animateFloatAsState(if (total == 0) 0f else done * SLOTS / total.toFloat(), tween(if (still) 0 else 700), label = "flowers")
    Box(Modifier.fillMaxWidth().padding(horizontal = 17.dp).semantics(mergeDescendants = true) {}, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxWidth().height(36.dp)) {
            val a = Offset(8.dp.toPx(), 7.dp.toPx()); val b = Offset(size.width - 8.dp.toPx(), 7.dp.toPx()); val sag = 20.dp.toPx()
            drawPath(threadPath(a, b, sag), t.gd, style = Stroke(1.4.dp.toPx()))
            drawCircle(t.gd, 3.dp.toPx(), a); drawCircle(t.gd, 3.dp.toPx(), b)
            threadPoints(SLOTS, a, b, sag).forEachIndexed { i, c ->
                val open = (full - i).coerceIn(0f, 1f)
                if (open > 0f) marigold(c, 6.4.dp.toPx(), open, second = i % 2 == 1) else drawCircle(t.gd.copy(alpha = .5f), 1.5.dp.toPx(), c)
            }
        }
        Text(GTx.flowers(done, total, lang), fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = t.mu, maxLines = 1)
    }
}

/** A few specks of lamplight drifting behind the book. */
@Composable
private fun Motes(t: RT) {
    val time by rememberInfiniteTransition(label = "motes").animateFloat(0f, 1f, infiniteRepeatable(tween(26_000, easing = LinearEasing)), label = "m")
    Canvas(Modifier.fillMaxSize()) {
        for (i in 0 until 9) {
            val q = (time + i * .137f) % 1f
            val x = size.width * ((i * .29f + .08f) % 1f) + sin(q * 6.28f + i) * 14.dp.toPx()
            drawCircle(t.gd.copy(alpha = .34f * sin(q * 3.1416f)), (1.4f + i % 3 * .6f).dp.toPx(), Offset(x, size.height * (1 - q)))
        }
    }
}

@Composable
private fun GranthDock(t: RT, lang: String, prefs: ReaderPrefs, meanings: Boolean?, modifier: Modifier, onMeaning: () -> Unit, onVoice: () -> Unit, onColour: () -> Unit) {
    Row(modifier.panel(t).padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
        val cell = Modifier.weight(1f)
        if (meanings != null) DockButton(RdTx.meaning.pick(lang), meanings, true, t, cell, onMeaning) { Text("📜", fontSize = 17.sp) }
        DockButton(RdTx.along.pick(lang), false, true, t, cell, onVoice) { Text("🎤", fontSize = 17.sp) }
        DockButton(GTx.smaller.pick(lang), false, prefs.size > ReaderPrefs.MIN_SIZE, t, cell, { prefs.size = stepSize(prefs.size - 2) }) { Text("अ−", fontFamily = TiroFamily, fontSize = 16.sp, color = t.ac) }
        DockButton(GTx.bigger.pick(lang), false, prefs.size < ReaderPrefs.MAX_SIZE, t, cell, { prefs.size = stepSize(prefs.size + 2) }) { Text("अ+", fontFamily = TiroFamily, fontSize = 21.sp, color = t.ac) }
        DockButton(RdTx.colour.pick(lang), false, true, t, cell, onColour) {
            Box(Modifier.size(21.dp).clip(CircleShape).background(Brush.sweepGradient(listOf(Color(0xFFE8742B), Color(0xFF2C3A7A), Color(0xFF2D6146), Color(0xFFF3E3C6), Color(0xFFA32B4B), Color(0xFFE8742B)))).border(1.5.dp, t.gd, CircleShape))
        }
    }
}

@Composable
private fun DockButton(label: String, on: Boolean, enabled: Boolean, t: RT, modifier: Modifier, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(if (on) t.gd.copy(alpha = .2f) else Color.Transparent).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (on) selected = true }.graphicsLayer { alpha = if (enabled) 1f else .4f }.heightIn(min = 58.dp).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.heightIn(min = 27.dp), contentAlignment = Alignment.Center) { icon() }
        Text(label, fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = if (on) t.ac else t.tx, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ColourSheet(t: RT, lang: String, onPick: (String) -> Unit, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable(interactionSource = null, indication = null, onClickLabel = GTx.close.pick(lang), onClick = onClose), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(t.card).pointerInput(Unit) { detectTapGestures { } }
                .verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(RdTx.colourHead.pick(lang), fontFamily = TiroFamily, fontSize = 20.sp, lineHeight = 27.sp, color = t.tx)
            THEMES.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    row.forEach { x ->
                        val on = x.id == t.id
                        val shape = RoundedCornerShape(15.dp)
                        Column(
                            Modifier.weight(1f).heightIn(min = 80.dp).clip(shape).background(Brush.verticalGradient(listOf(x.card, x.bg))).border(if (on) 3.dp else 1.dp, if (on) t.gd else x.line, shape)
                                .clickable(role = Role.RadioButton) { onPick(x.id) }.semantics { selected = on }.padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            Text("ॐ", fontFamily = TiroFamily, fontSize = 25.sp, lineHeight = 32.sp, color = x.ac)
                            Text(x.name.pick(lang), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = x.tx, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            GButton(GTx.close.pick(lang), t.ac, Modifier.padding(top = 6.dp), ink = if (t.dark) t.bg else t.card, onClick = onClose)
        }
    }
}

/** Shown once: how the page is read. */
@Composable
private fun ReadCoach(t: RT, lang: String, onOk: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xB3000000)).clickable(interactionSource = null, indication = null, onClick = onOk), contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(22.dp)
        Column(
            Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(18.dp).fillMaxWidth().clip(shape).background(t.card).border(1.dp, t.line, shape).verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(RdTx.coachHead.pick(lang), fontFamily = TiroFamily, fontSize = 21.sp, lineHeight = 28.sp, color = t.tx)
            RdTx.coach.forEach { (icon, words) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(t.gd.copy(alpha = .18f)), contentAlignment = Alignment.Center) { Text(icon, fontFamily = TiroFamily, fontSize = 19.sp, color = t.tx) }
                    Text(words.pick(lang), fontSize = 15.sp, lineHeight = 21.sp, color = t.tx, modifier = Modifier.padding(start = 12.dp))
                }
            }
            GButton(RdTx.ok.pick(lang), t.ac, ink = if (t.dark) t.bg else t.card, onClick = onOk)
        }
    }
}
