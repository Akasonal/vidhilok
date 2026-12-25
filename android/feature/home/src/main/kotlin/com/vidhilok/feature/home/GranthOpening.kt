package com.vidhilok.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.TiroFamily
import kotlin.math.max
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The opening moment, a deity's own page, and "about this granth" (design granth-v4).
 */

/** The wall behind a deity: the book's colour, lit from the middle. */
internal fun Modifier.granthWall(color: Color, lightAt: Float = .3f): Modifier = drawBehind {
    drawRect(lerp(color, Color.Black, .62f))
    drawRect(Brush.radialGradient(0f to lerp(color, Color(0xFFFFE0A0), .34f), .45f to color, 1f to color.copy(alpha = 0f), center = Offset(size.width / 2, size.height * lightAt), radius = max(size.width, size.height) * .75f))
}

private const val FULL = 3300f
private const val SHORT = 1350f

/**
 * Wraps a screen that opens books: [content] gets `open(id)`. The book flies up from where it was
 * tapped and opens, its deity stands up out of it, and then [onOpenBook] is called. A tap goes on at
 * once; a book already opened since the app was started opens more quickly. Coming back to this
 * screen, the book closes and returns to its place.
 */
@Composable
fun BookOpenerHost(titleOf: (String) -> String, onOpenBook: (String) -> Unit, content: @Composable BoxScope.(open: (String) -> Unit) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var opening by remember { mutableStateOf<String?>(null) }
    var closing by rememberSaveable { mutableStateOf<String?>(null) }
    val time = remember { Animatable(if (closing != null) SHORT else 0f) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var run by remember { mutableStateOf<Job?>(null) }

    fun land(id: String) {
        run?.cancel()
        run = scope.launch {
            closing = id // saved: when we come back to this screen, the book closes
            onOpenBook(id)
            // If nothing navigated away (a preview), close it here.
            delay(700)
            if (time.value > SHORT) time.snapTo(SHORT)
            time.animateTo(0f, tween(420, easing = LinearEasing))
            closing = null; opening = null; OpenFrom.rect = null
        }
    }
    fun open(id: String) {
        if (opening != null || closing != null) return
        if (stillPhone(ctx)) { PothiOpening.seen += id; OpenFrom.rect = null; onOpenBook(id); return }
        opening = id
        val end = if (id in PothiOpening.seen) SHORT else FULL
        PothiOpening.seen += id
        run = scope.launch {
            time.snapTo(0f)
            time.animateTo(end, tween(end.toInt(), easing = LinearEasing))
            land(id)
        }
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        content { id -> open(id) }
        (opening ?: closing)?.let { id ->
            OpeningMoment(id, titleOf(id), appLanguage(), { time.value }, OpenFrom.rect?.translate(-origin.x, -origin.y)) { if (opening != null && closing == null) land(id) }
        }
    }
    LaunchedEffect(Unit) {
        if (closing != null) {
            delay(100)
            time.animateTo(0f, tween(600, easing = LinearEasing))
            closing = null; OpenFrom.rect = null
        }
    }
}

private val stand = CubicBezierEasing(.2f, 1.25f, .4f, 1f)

@Composable
private fun OpeningMoment(id: String, title: String, lang: String, time: () -> Float, from: Rect?, onSkip: () -> Unit) {
    val b = granthOf(id)
    fun part(start: Float, length: Float) = ((time() - start) / length).coerceIn(0f, 1f)
    fun ease(start: Float, length: Float) = FastOutSlowInEasing.transform(part(start, length))
    BoxWithConstraints(
        Modifier.fillMaxSize().graphicsLayer { alpha = part(0f, 220f) }.granthWall(b.color)
            .pointerInput(id) { detectTapGestures { onSkip() } }
            .semantics { contentDescription = "$title. ${GTx.skip.pick(lang)}"; onClick { onSkip(); true } },
    ) {
        // On a low screen the whole picture is a little smaller, so that the title stays in view.
        val fit = (maxHeight / 700.dp).coerceIn(.6f, 1.15f)
        val middle = constraints.maxWidth / 2f
        LightRays(Color(0x55FFF1C0), false, Modifier.align(Alignment.TopCenter).offset(y = (-160).dp * fit).requiredSize(720.dp).graphicsLayer { alpha = ease(1250f, 800f) })
        Box(
            Modifier.align(Alignment.TopCenter).padding(top = 148.dp * fit).size(150.dp * fit, 210.dp * fit).graphicsLayer {
                val fly = ease(20f, 640f)
                val open = ease(720f, 640f)
                val start = from?.center ?: Offset(middle, 148.dp.toPx() * fit + size.height / 2)
                val small = from?.let { (it.height / size.height).coerceIn(.3f, 1.2f) } ?: .7f
                val s = (small + (1 - small) * fly) * (1 + .08f * open)
                scaleX = s; scaleY = s
                translationX = (start.x - middle) * (1 - fly) + 81.dp.toPx() * fit * open // open, the spine stands in the middle
                translationY = (start.y - (148.dp.toPx() * fit + size.height / 2)) * (1 - fly) + 50.dp.toPx() * fit * open
                rotationX = 58f * open; cameraDistance = 12f * density
            },
        ) {
            // The first page.
            Column(
                Modifier.fillMaxSize().padding(top = 3.dp, end = 4.dp, bottom = 3.dp).shadow(12.dp, GranthCoverShape).clip(GranthCoverShape)
                    .background(Brush.horizontalGradient(0f to Color(0xFFCDB07A), .12f to Color(0xFFF8EBCB), 1f to Color(0xFFFBF1D8))).padding(start = 18.dp, end = 10.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                b.opening.take(2).forEach { Text(it, fontFamily = TiroFamily, fontSize = 11.sp, lineHeight = 17.sp, color = Color(0xFF6A1F10), textAlign = TextAlign.Center, maxLines = 5) }
                if (b.opening.isEmpty()) Text(title, fontFamily = TiroFamily, fontSize = 17.sp, lineHeight = 24.sp, color = Color(0xFF6A1F10), textAlign = TextAlign.Center)
            }
            // The cover, turning over on its left edge; past halfway its inside is seen.
            Box(Modifier.fillMaxSize().graphicsLayer { transformOrigin = TransformOrigin(0f, .5f); rotationY = -179f * ease(720f, 640f); cameraDistance = 14f * density }) {
                val turned by remember { derivedStateOf { ease(720f, 640f) > .5f } }
                if (!turned) GranthCover(id, 150.dp, Modifier.fillMaxSize())
                else Box(
                    Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }.clip(GranthCoverShape).background(Brush.horizontalGradient(0f to Color(0xFFFBF1D8), .88f to Color(0xFFF8EBCB), 1f to Color(0xFFCDB07A)))
                        .border(4.dp, lerp(b.color, Color.Black, .25f), GranthCoverShape),
                    contentAlignment = Alignment.Center,
                ) { Text("ॐ", fontFamily = TiroFamily, fontSize = 56.sp, color = b.color) }
            }
        }
        Box(
            Modifier.align(Alignment.TopCenter).padding(top = 70.dp * fit).size(230.dp * fit, 270.dp * fit).graphicsLayer {
                val up = stand.transform(part(1350f, 850f))
                transformOrigin = TransformOrigin(.5f, 1f); rotationX = -92f * (1 - up); cameraDistance = 14f * density
                alpha = part(1350f, 150f)
            },
        ) {
            DeityArch(id, 200.dp * fit, Modifier.align(Alignment.TopCenter).width(200.dp * fit))
            LotusBase(Modifier.align(Alignment.BottomCenter).fillMaxWidth())
        }
        Column(
            Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 372.dp * fit).graphicsLayer { val q = ease(1650f, 500f); alpha = q; translationY = (1 - q) * 18.dp.toPx() },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, fontFamily = TiroFamily, fontSize = 33.sp, lineHeight = 43.sp, color = Color(0xFFFFF3CF), textAlign = TextAlign.Center)
            b.line?.let { Text(it.pick(lang), fontSize = 15.sp, lineHeight = 21.sp, color = Color(0xFFFFF3CF).copy(alpha = .86f), textAlign = TextAlign.Center) }
            Text(b.opening.take(2).joinToString("\n"), fontFamily = TiroFamily, fontSize = 18.sp, lineHeight = 30.sp, color = Color(0xFFFFE9B0), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 18.dp).graphicsLayer { alpha = ease(2000f, 600f) })
        }
    }
}

@Composable
internal fun RoundBack(color: Color, lang: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = GTx.back.pick(lang) }, contentAlignment = Alignment.Center) {
        LineIconView(LineIcon.BACK, color, Modifier.size(24.dp), strokeWidth = 2.2f)
    }
}

/** A deity's page: the arch, the mantra, and the deity's one to three books. */
@Composable
internal fun DeityPage(d: GDeity, books: List<BookSummary>, lang: String, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val still = remember { stillPhone(ctx) }
    val color = granthOf(d.picture).color
    val mine = d.books.mapNotNull { id -> books.firstOrNull { it.id == id } }
    val up = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { up.animateTo(1f, tween(850, easing = LinearEasing)) }
    LightStatusIcons()
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }.granthWall(color)) {
        LightRays(Color(0x44FFF1C0), still, Modifier.align(Alignment.TopCenter).offset(y = (-150).dp).requiredSize(720.dp))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(36.dp))
            Box(Modifier.size(276.dp, 316.dp).graphicsLayer { val q = stand.transform(up.value); transformOrigin = TransformOrigin(.5f, 1f); rotationX = -70f * (1 - q); cameraDistance = 14f * density; alpha = (up.value * 4).coerceAtMost(1f) }) {
                DeityArch(d.picture, 240.dp, Modifier.align(Alignment.TopCenter).width(240.dp))
                LotusBase(Modifier.align(Alignment.BottomCenter).fillMaxWidth())
            }
            Text(d.name.pick(lang), fontFamily = TiroFamily, fontSize = 31.sp, lineHeight = 41.sp, color = Color(0xFFFFF3CF), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
            Text(d.mantra.pick(lang), fontFamily = TiroFamily, fontSize = 19.sp, lineHeight = 28.sp, color = Color(0xFFFFE0A0), textAlign = TextAlign.Center)
            val leaf = RoundedCornerShape(24.dp)
            Column(Modifier.padding(top = 18.dp, bottom = 26.dp).fillMaxWidth().clip(leaf).background(Color(0xFFFBF5E9)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (mine.size == 1) {
                    val b = mine.first(); val g = granthOf(b.id)
                    Row(Modifier.fillMaxWidth().bookTap("${b.title.pick(lang)}. ${GTx.open.pick(lang)}") { onOpen(b.id) }, verticalAlignment = Alignment.CenterVertically) {
                        GranthCover(b.id, 76.dp, Modifier.size(76.dp, 106.dp))
                        Column(Modifier.padding(start = 16.dp)) {
                            Text(b.title.pick(lang), fontFamily = TiroFamily, fontSize = 19.sp, lineHeight = 26.sp, color = GInk)
                            Text((g.about ?: g.line)?.pick(lang) ?: bookMeta(b, lang), fontSize = 14.sp, lineHeight = 20.sp, color = GQuiet)
                        }
                    }
                    if (g.opening.isNotEmpty()) OpeningVerse(g.opening)
                    GButton(GTx.open.pick(lang), color) { onOpen(b.id) }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
                        mine.forEach { b ->
                            Column(Modifier.weight(1f, fill = false).width(96.dp).bookTap("${b.title.pick(lang)}. ${GTx.open.pick(lang)}") { onOpen(b.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                                GranthCover(b.id, 96.dp, Modifier.fillMaxWidth().height(134.dp))
                                Text(b.title.pick(lang), fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = GInk, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 9.dp))
                            }
                        }
                    }
                }
            }
        }
        RoundBack(Color(0xFFFFF3CF), lang, Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(6.dp).background(Color(0x33000000), CircleShape), onBack)
    }
}

@Composable
private fun OpeningVerse(lines: List<String>) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFDFC48C)))
        Text(lines.joinToString("\n"), fontFamily = TiroFamily, fontSize = 17.5.sp, lineHeight = 28.5.sp, color = Color(0xFF6A1F10), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFDFC48C)))
    }
}

/** "About this granth", over the reader: what it is, its first words, where it comes from, and its parts. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GranthInfo(book: Book, sections: List<Int>, lang: String, onClose: () -> Unit, onSection: (Int) -> Unit) {
    val b = granthOf(book.id)
    BackHandler(onBack = onClose)
    LightStatusIcons()
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }.granthWall(b.color, .2f)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.windowInsetsPadding(WindowInsets.statusBars).height(30.dp))
            Box(Modifier.size(230.dp, 268.dp)) {
                DeityArch(book.id, 200.dp, Modifier.align(Alignment.TopCenter).width(200.dp))
                LotusBase(Modifier.align(Alignment.BottomCenter).fillMaxWidth())
            }
            Column(
                Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Color(0xFFFBF5E9)).padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(book.title.pick(lang), fontFamily = TiroFamily, fontSize = 27.sp, lineHeight = 36.sp, color = GInk, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().semantics { heading() })
                b.line?.let { Text(it.pick(lang), fontSize = 14.5.sp, lineHeight = 20.sp, color = GQuiet, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                if (b.opening.isNotEmpty()) OpeningVerse(b.opening)
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (b.facts + GTx.free).forEach {
                        Text(it.pick(lang), fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = b.color, modifier = Modifier.clip(CircleShape).background(b.color.copy(alpha = .1f)).padding(horizontal = 13.dp, vertical = 6.dp))
                    }
                }
                if (!book.checked) Text(stringResource(R.string.text_not_checked), fontSize = 13.sp, lineHeight = 18.sp, color = GQuiet, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                if (book.about != null) AboutText(book.about.pick(lang)) else b.about?.let { Text(it.pick(lang), fontSize = 15.5.sp, lineHeight = 23.sp, color = GInk) }
                if (sections.size > 1) {
                    Text(GTx.inside.pick(lang), fontFamily = TiroFamily, fontSize = 20.sp, lineHeight = 27.sp, color = GInk, modifier = Modifier.padding(top = 6.dp).semantics { heading() })
                    Column {
                        sections.forEachIndexed { i, ch ->
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFEBDFC9)))
                            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { onSection(ch) }.heightIn(min = 48.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(num(i + 1, lang), fontFamily = TiroFamily, fontSize = 16.sp, color = b.color, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                                Text(chapterTitle(book, ch, lang), fontSize = 14.5.sp, lineHeight = 20.sp, color = GInk)
                            }
                        }
                    }
                }
                book.credit?.let { Text(it.pick(lang), fontSize = 12.5.sp, lineHeight = 18.sp, color = GQuiet, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) }
            }
        }
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(0f to Color(0x00FBF5E9), .34f to Color(0xFFFBF5E9))).windowInsetsPadding(WindowInsets.navigationBars).padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 16.dp),
        ) { GButton(GTx.read.pick(lang), b.color, onClick = onClose) }
        RoundBack(Color(0xFFFFF3CF), lang, Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(6.dp).background(Color(0x33000000), CircleShape), onClose)
    }
}
