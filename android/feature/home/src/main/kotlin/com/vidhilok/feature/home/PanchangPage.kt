package com.vidhilok.feature.home

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/*
 * Panchang, design v23 (design/panchang-v23.html): the day's main event and its advice, what to do and
 * what to avoid, the five limbs as five steps down a ghat, the coming festivals, the month's calendar on
 * a road, and the door to the year's road. Everything comes from the Mithila Panchang 1434 through [PanBook].
 */

/** What is open over the page. */
internal sealed interface PanPop {
    data class Tips(val good: Boolean) : PanPop
    data class Ask(val work: PanWork) : PanPop
    data class Day(val date: LocalDate) : PanPop
    data class Share(val date: LocalDate) : PanPop
}

/** The page's state. [real] is today; [anchor] is today, or the nearest day the edition covers. */
@Stable
internal class PanUi(val p: Panchang, val art: PanArt, val real: LocalDate) {
    val book = p.book
    val anchor: LocalDate = p.clamp(real)
    var day by mutableStateOf(anchor)
        private set
    var month: YearMonth by mutableStateOf(YearMonth.from(anchor))
    var pop by mutableStateOf<PanPop?>(null)
    var year by mutableStateOf(false)
    var filter by mutableStateOf(PanFilter.FEST)

    val x: PanDay get() = book.day(day)!!
    val isToday get() = day == real

    fun go(d: LocalDate) {
        day = p.clamp(d)
        month = YearMonth.from(day)
        pop = null
        year = false
    }
}

/**
 * The Panchang tab. [onBook] opens the puja for a day (its id, or null for the whole list); without it nothing
 * offers a booking. [today] can be fixed for screen checks; [start] opens a part ("do", "avoid", "steps", "fests",
 * "cal", "year", "day", "ask", "share").
 */
@Composable
fun PanchangTab(onBook: ((LocalDate, String?) -> Unit)?, today: LocalDate = LocalDate.now(), start: String? = null) {
    val ctx = LocalContext.current
    // coming back to the tab, both are still in memory and it opens at once
    val stage by produceState<Pair<Panchang, PanArt>?>(remember { PanArt.ready()?.let { Panchang.get(ctx) to it } }) {
        if (value == null) value = withContext(Dispatchers.IO) { Panchang.get(ctx).also { it.book } to PanArt.get(ctx) }
    }
    Box(Modifier.fillMaxSize().background(Pan.paper)) {
        val (p, art) = stage ?: return@Box
        val lang = appLanguage()
        val t = remember(lang) { PanTx(lang) }
        val still = reducedMotion()
        val scope = rememberCoroutineScope()
        val ui = remember(p, today) { PanUi(p, art, today) }
        val list = rememberLazyListState(when (start) { "steps" -> 3; "fests" -> 4; "cal" -> 5; else -> 0 })
        val book: ((LocalDate) -> Unit)? = onBook?.let { f -> { d -> ui.pop = null; f(d, pujaFor(ui.book.advice(ui.book.day(d)!!, t).god)) } }
        val (bells, onBell) = rememberBells()
        LaunchedEffect(lang) { PanchangPrefs.setLang(ctx, lang) }
        LaunchedEffect(start) {
            when (start) {
                "do", "avoid" -> ui.pop = PanPop.Tips(start == "do")
                "ask" -> ui.pop = PanPop.Ask(PanWork.BUY)
                "day" -> ui.book.ahead(ui.day, 1).firstOrNull()?.let { ui.pop = PanPop.Day(it.first) }
                "share" -> ui.pop = PanPop.Share(ui.day)
                "year" -> ui.year = true
            }
        }

        // a day opened from Home, Bookings or a notification, also while this tab is already showing
        val link = PanchangLink.date.value
        LaunchedEffect(link, ui) {
            if (link != null) {
                ui.go(link)
                list.scrollToItem(0)
                val act = PanchangLink.act.value
                PanchangLink.act.value = null
                if (act == PanchangLink.SHARE) ui.pop = PanPop.Share(ui.day) else if (act == PanchangLink.BOOK) book?.invoke(ui.day)
                // cleared last: clearing it ends this effect
                PanchangLink.date.value = null
            }
        }
        val move: (Int) -> Unit = { by -> ui.go(ui.day.plusDays(by.toLong())); scope.launch { list.scrollToItem(0) } }
        val heroShown by remember { derivedStateOf { list.firstVisibleItemIndex == 0 } }
        LightStatusIcons(heroShown || ui.year)

        // while something is open over the page, the page is not read out
        val covered = if (ui.pop != null || ui.year) Modifier.clearAndSetSemantics {} else Modifier
        val advice = remember(ui.day, t) { ui.book.advice(ui.x, t) }
        LazyColumn(
            Modifier.fillMaxSize().then(covered).pointerInput(ui) {
                var by = 0f
                detectHorizontalDragGestures(onDragStart = { by = 0f }, onDragEnd = { if (by > 60.dp.toPx()) move(-1) else if (by < -60.dp.toPx()) move(1) }) { _, dx -> by += dx }
            },
            state = list, contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            item(key = "hero") { PanHero(ui, advice, t, move) }
            item(key = "next") { ui.book.ahead(ui.day, 1).firstOrNull()?.let { (d, s) -> PanNextBar(ui, d, s, t, d in bells, onBell, book) } }
            item(key = "two") {
                Row(Modifier.padding(horizontal = 12.dp).padding(top = 12.dp, bottom = 6.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PanSlab(t("की करी", "क्या करें", "What to do"), Pan.good, Color(0xFF28631F), Modifier.weight(1f).fillMaxHeight(), 52.dp, 18.dp, 6.dp, 17, PanIcon.OK) { ui.pop = PanPop.Tips(true) }
                    PanSlab(t("की नहि करी", "क्या न करें", "What to avoid"), Pan.bad, Color(0xFF86260F), Modifier.weight(1f).fillMaxHeight(), 52.dp, 18.dp, 6.dp, 17, PanIcon.NO) { ui.pop = PanPop.Tips(false) }
                }
            }
            item(key = "steps") { PanGhat(ui, t, still) }
            item(key = "fests") { PanComing(ui, t, still, book) }
            item(key = "cal") { PanCalendar(ui, t) }
            item(key = "door") { PanDoor(ui, t, still) }
        }
        // the page's text does not run under the clock
        if (!heroShown) Spacer(Modifier.fillMaxWidth().background(Pan.paper).windowInsetsTopHeight(WindowInsets.statusBars))

        if (ui.year) {
            BackHandler { ui.year = false }
            PanYear(ui, t, still, if (ui.pop != null) Modifier.clearAndSetSemantics {} else Modifier)
        }
        if (ui.pop != null) BackHandler { ui.pop = null }
        PanPops(ui, t, still, book)
    }
}

// ───────────────────────── shared small parts ─────────────────────────

/** True when the person has switched animations off (Settings › Accessibility › Remove animations). */
@Composable
internal fun reducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember { runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false) }
}

/** [s] with the parts between ** in bold. */
internal fun bold(s: String): AnnotatedString = buildAnnotatedString {
    s.split("**").forEachIndexed { i, part -> if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) } else append(part) }
}

/** A size that does not follow the font scale, for figures inside a drawing. */
@Composable
internal fun Dp.fixedSp(): TextUnit = with(LocalDensity.current) { toSp() }

/** Large text: rows that would squeeze their words scroll or stack instead. */
@Composable
internal fun panBigText() = LocalDensity.current.fontScale > 1.3f

/** Goes from 0 to 1 and back for ever; stands at [rest] when the person wants no motion. */
@Composable
internal fun panBreath(ms: Int, still: Boolean, rest: Float = .5f): State<Float> =
    if (still) remember { mutableFloatStateOf(rest) }
    else rememberInfiniteTransition(label = "breath").animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breath")

@Composable
internal fun PanRound(icon: PanIcon, label: String, modifier: Modifier = Modifier, bg: Color = Pan.button, fg: Color = Color(0xFF5C1F0E), enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.size(48.dp).alpha(if (enabled) 1f else .35f).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
    ) { Canvas(Modifier.fillMaxSize()) { drawCircle(bg, 22.dp.toPx()); panIcon(icon, fg, center, 21.dp.toPx()) } }
}

@Composable
internal fun PanTitle(s: String, size: Int = 20, color: Color = Pan.ink, modifier: Modifier = Modifier, align: TextAlign? = null) {
    Text(s, fontFamily = TiroFamily, fontSize = size.sp, lineHeight = (size * 1.25f).sp, color = color, modifier = modifier, textAlign = align)
}

@Composable
internal fun PanButton(s: String, modifier: Modifier = Modifier, bg: Color = Pan.button, fg: Color = Pan.ink, onClick: () -> Unit) {
    Box(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(bg).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(s, fontSize = 14.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = fg, textAlign = TextAlign.Center) }
}

/** A raised button that goes down when pressed. [sub] is a smaller second line. */
@Composable
internal fun PanSlab(
    s: String, bg: Color, foot: Color, modifier: Modifier = Modifier, height: Dp = 44.dp, radius: Dp = 14.dp, depth: Dp = 4.dp, size: Int = 15,
    icon: PanIcon? = null, sub: String? = null, onClick: () -> Unit,
) {
    val touch = remember { MutableInteractionSource() }
    val down by touch.collectIsPressedAsState()
    val shape = RoundedCornerShape(radius)
    Box(
        modifier.clip(shape).drawBehind { drawRect(foot, Offset(0f, this.size.height / 2), Size(this.size.width, this.size.height / 2)) }
            .clickable(touch, null, role = Role.Button, onClick = onClick),
        propagateMinConstraints = true,
    ) {
        Row(
            Modifier.padding(top = if (down) depth - 1.dp else 0.dp, bottom = if (down) 1.dp else depth).heightIn(min = height).clip(shape).background(bg).padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Canvas(Modifier.padding(end = 9.dp).size(30.dp)) { drawCircle(Color(0x30FFFFFF)); panIcon(icon, Color.White, center, 20.dp.toPx(), 3.4f) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(s, fontSize = size.sp, lineHeight = (size * 1.2f).sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                if (sub != null) Text(sub, fontSize = 13.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White, textAlign = TextAlign.Center)
            }
        }
    }
}

/** The small disc on a picture that says yes, with care or no. */
@Composable
internal fun PanTick(v: Int, modifier: Modifier = Modifier, ring: Color? = null) {
    Canvas(modifier.size(22.dp)) {
        if (ring != null) drawCircle(ring)
        drawCircle(Pan.verdict[v], size.minDimension / 2 - (if (ring != null) 2.dp.toPx() else 0f))
        panIcon(PanIcon.VERDICT[v], Color.White, center, 13.dp.toPx(), 3.6f)
    }
}

/** One cream part of the page. */
@Composable
private fun PanCard(title: String, padding: PaddingValues = PaddingValues(start = 14.dp, end = 14.dp, bottom = 10.dp), content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.padding(horizontal = 12.dp).padding(top = 8.dp).fillMaxWidth().clip(shape).background(Pan.card).border(1.dp, Color(0xFFEDE0C8), shape)) {
        PanTitle(title, 19, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 11.dp).semantics { heading() })
        Column(Modifier.fillMaxWidth().padding(padding), content = content)
    }
}

// ───────────────────────── the day ─────────────────────────

@Composable
private fun PanHero(ui: PanUi, a: PanAdvice, t: PanTx, move: (Int) -> Unit) {
    val d = ui.day
    val glass = Color(0x24FFF6DF)
    val cream = Color(0xFFFFF6DF)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).drawBehind { panSkyBack(ui.art, upTo = .8f) }
            .windowInsetsPadding(WindowInsets.statusBars).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PanRound(PanIcon.LEFT, t("पछिला दिन", "पिछला दिन", "Previous day"), bg = glass, fg = cream, enabled = d > ui.p.first) { move(-1) }
            val date = "${t.week(d)} ${t.date(d)}"
            PanTitle(if (ui.isToday) "${t("आइ", "आज", "Today")}, $date" else date, 21, cream, Modifier.weight(1f).semantics { heading() }, TextAlign.Center)
            PanRound(PanIcon.RIGHT, t("अगिला दिन", "अगला दिन", "Next day"), bg = glass, fg = cream, enabled = d < ui.p.last) { move(1) }
            PanRound(PanIcon.SHARE, t("सबकेँ बताउ", "सबको बताएँ", "Tell family"), bg = glass, fg = cream) { ui.pop = PanPop.Share(d) }
        }
        Row(Modifier.padding(start = 6.dp, end = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.drawBehind { drawCircle(Brush.radialGradient(listOf(Color(0x70FFDFA0), Color(0x00FFDFA0)), center, size.height * .72f), size.height * .72f) }) { PanArch(ui.art, a.god, Modifier.width(86.dp)) }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(ui.book.tagOf(ui.x, ui.isToday, t), fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF3CF7A))
                PanTitle(a.name, if (a.name.length > 34) 18 else 22, cream)
                Text(t.lunarDate(ui.x), fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFFE3A2), modifier = Modifier.padding(top = 1.dp, bottom = 4.dp))
                Text(ui.book.gist(ui.x, t), fontSize = 15.sp, lineHeight = 21.sp, color = cream)
            }
        }
    }
}

/** The next important day, always in sight: open it, be reminded, share it or book its puja. */
@Composable
private fun PanNextBar(ui: PanUi, d: LocalDate, s: PanSpecial, t: PanTx, on: Boolean, onBell: (LocalDate) -> Unit, book: ((LocalDate) -> Unit)?) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.padding(horizontal = 12.dp).padding(top = 10.dp).fillMaxWidth().clip(shape).background(Brush.horizontalGradient(listOf(Color(0xFFFFE9B0), Color(0xFFFFF6DF)))).border(1.5.dp, Color(0xFFE3B04B), shape)
            .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { ui.pop = PanPop.Day(d) }, verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(38.dp)) { drawCircle(Color(0xFFD9861A)); panIcon(PanIcon.BELL, Color.White, center, 22.dp.toPx()) }
                Column(Modifier.padding(start = 9.dp)) {
                    Text("${t.awayFrom(ui.day, d).replaceFirstChar { it.uppercase() }}, ${t.date(d)}", fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8A4A0C))
                    PanTitle(t.name(s), 17)
                }
            }
            PanRound(PanIcon.SHARE, t("ई पाबनि पठाउ", "यह पर्व भेजें", "Share this festival"), bg = Color(0xFFFFFAF0)) { ui.pop = PanPop.Share(d) }
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(
                Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Color(0xFFDDF1E0) else Color(0xFF7A1F33))
                    .clickable(role = Role.Switch) { onBell(d) }.semantics { toggleableState = if (on) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off }.padding(horizontal = 6.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) { Text(if (on) t("मोन रहत", "याद रहेगा", "Reminder on") else t("मोन पाड़ू", "याद दिलाएँ", "Remind me"), fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = if (on) Color(0xFF125C36) else Color.White, textAlign = TextAlign.Center) }
            if (book != null) PanSlab(t.bookPuja, Pan.book, Pan.bookFoot, Modifier.weight(1f).fillMaxHeight()) { book(d) }
        }
    }
}

internal val PanTx.bookPuja get() = this("पूजा बुक करू", "पूजा बुक करें", "Book puja")

// ───────────────────────── five steps down to the river ─────────────────────────

private fun path(d: String) = PathParser().parsePathString(d).toPath()
private val LOTUS_LEAF by lazy { path("M8 42q8-10 16-2 8-12 16 0 8-12 16 0 8-8 16 2-8 16-32 16T8 42z") }
private val LAMP by lazy { path("M20 38h40c-2 12-10 16-20 16s-18-4-20-16z") }
private val FLAME by lazy { path("M40 38c-9-7-5-17 0-27 5 10 9 20 0 27z") }
private val FLAME_IN by lazy { path("M40 37c-4-4-2-9 0-14 2 5 4 10 0 14z") }

@Composable
private fun PanGhat(ui: PanUi, t: PanTx, still: Boolean) {
    val steps = remember(ui.day, t) { t.steps(ui.x) }
    PanCard(if (ui.isToday) t("आइक पंचांग, आसान भाषामे", "आज का पंचांग, आसान भाषा में", "Today’s Panchang, made simple") else t("पंचांग, आसान भाषामे", "पंचांग, आसान भाषा में", "The Panchang, made simple"), PaddingValues(0.dp)) {
        Text(
            t("पंचांग माने पाँच अंग। पाँच सीढ़ी उतरू, नीचाँ दिनक सलाह भेटत।", "पंचांग यानी पाँच अंग। पाँच सीढ़ियाँ उतरिए, नीचे दिन की सलाह मिलेगी।", "Panchang means “five parts”. Go down five steps to reach the day’s advice."),
            fontSize = 15.sp, lineHeight = 21.sp, color = Pan.ink2, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 10.dp),
        )
        steps.forEachIndexed { i, s -> PanStepRow(ui, i, s, t) }
        val bob by panBreath(3000, still, 0f)
        Box(Modifier.fillMaxWidth().clipToBounds().drawBehind {
            val u = size.width / 336f
            drawRect(Color(0xFFF3D9AC))
            drawRect(Color(0xFF2C6C88), Offset(0f, 34.dp.toPx()))
            fun wave(y: Float, a: Float, c: Color) = drawPath(Path().apply {
                moveTo(0f, y.dp.toPx())
                for (k in 0 until 8) relativeQuadraticTo(21 * u, (if (k % 2 == 0) -a else a).dp.toPx(), 42 * u, 0f)
                lineTo(size.width, 66.dp.toPx()); lineTo(0f, 66.dp.toPx()); close()
            }, c)
            wave(16f, 14f, Color(0xFF3E86A0)); wave(30f, 12f, Color(0xFF2C6C88))
        }.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
            Canvas(Modifier.align(Alignment.TopCenter).size(84.dp, 67.dp).offset { IntOffset(0, (bob * 5.dp.toPx() - 14.dp.toPx()).roundToInt()) }) {
                rotate(bob * 2) {
                    withTransform({ scale(size.width / 80f, size.width / 80f, Offset.Zero) }) {
                        drawCircle(Color(0x55FFD978), 23f, Offset(40f, 24f))
                        drawPath(LOTUS_LEAF, Color(0xFFE0637F)); drawPath(LAMP, Color(0xFFC9702A)); drawPath(FLAME, Color(0xFFFFC043)); drawPath(FLAME_IN, Color(0xFFFFF6D0))
                    }
                }
            }
            Column(Modifier.padding(top = 50.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Pan.card).padding(horizontal = 14.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PanTitle(if (ui.isToday) t("तँ आइक सलाह", "तो आज की सलाह", "So, today’s advice") else t("तँ सलाह ई अछि", "तो सलाह यह है", "So the advice is"), 20, align = TextAlign.Center)
                Text(ui.book.gist(ui.x, t), fontSize = 16.sp, lineHeight = 22.5.sp, color = Pan.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
}

@Composable
private fun PanStepRow(ui: PanUi, i: Int, s: PanStep, t: PanTx) {
    val x = ui.x
    Row(
        Modifier.fillMaxWidth().drawBehind {
            val left = (7 * i).dp.toPx()
            if (i > 0) drawRect(Brush.horizontalGradient(listOf(Color(0xFFCFA66C), Color(0xFFE0BD88)), 0f, left), Offset.Zero, Size(left, size.height))
            drawRect(Brush.verticalGradient(listOf(Color(0xFFFFF8E8), Color(0xFFFBEBCB))), Offset(left, 0f))
            drawRect(Color(0xFFB98C50), Offset(left, size.height - 11.dp.toPx()), Size(size.width - left, 2.dp.toPx()))
            drawRect(Color(0xFFD3AC73), Offset(left, size.height - 9.dp.toPx()), Size(size.width - left, 9.dp.toPx()))
        }.padding(start = (10 + 7 * i).dp, end = 12.dp, top = 12.dp, bottom = 21.dp),
    ) {
        Canvas(Modifier.size(50.dp)) {
            val r = size.width / 2
            when (i) {
                0 -> panMoon(ui.art, x.t, center, r)
                1 -> panCoin(ui.art, PAN_VAAR[x.w], center, r * .87f)
                2 -> panNak(x.nak, center, r)
                3 -> Pan.soft3[if (x.yogaOk) 2 else 0].let { (bg, fg) -> drawCircle(bg); panIcon(if (x.yogaOk) PanIcon.OK else PanIcon.MID, fg, center, 22.dp.toPx(), 3f) }
                else -> {
                    drawCircle(Pan.soft3[1].first)
                    // half a tithi: half a disc
                    drawCircle(Pan.soft3[1].second, r * .5f, style = Stroke(1.6f.dp.toPx()))
                    drawArc(Pan.soft3[1].second, if (x.karana.firstHalf) 90f else -90f, 180f, true, center - Offset(r * .5f, r * .5f), Size(r, r))
                }
            }
        }
        Column(Modifier.padding(start = 11.dp).weight(1f)) {
            Text(s.head, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Pan.brown)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                PanTitle(s.value, 20)
                if (s.till.isNotEmpty()) Text(s.till, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFFA02F19))
            }
            Text(s.what, fontSize = 15.sp, lineHeight = 21.sp, color = Pan.ink, modifier = Modifier.padding(top = 2.dp, bottom = 5.dp))
            s.times.forEach { q ->
                Row(
                    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.drawBehind {
                        drawLine(Color(0xFFDDBF8E), Offset.Zero, Offset(size.width, 0f), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
                        drawCircle(listOf(Pan.bad, Color(0xFFCDAF80), Pan.good)[q.v], 3.5.dp.toPx(), Offset(3.5.dp.toPx(), 13.dp.toPx()))
                    }.padding(start = 14.dp, top = 4.dp, bottom = 4.dp),
                ) {
                    Text(q.label, fontSize = 13.5.sp, lineHeight = 18.sp, color = Pan.ink2, modifier = Modifier.weight(1f).padding(end = 8.dp))
                    Text(q.value, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = Pan.ink, textAlign = TextAlign.End, modifier = Modifier.weight(1.05f, fill = false))
                }
            }
            Text(
                bold("**${if (ui.isToday) t("आइ अहाँ लेल:", "आज आपके लिए:", "For you today:") else t("अहाँ लेल:", "आपके लिए:", "For you:")}** ${s.you}"),
                fontSize = 15.sp, lineHeight = 21.sp, color = Pan.ink, modifier = Modifier.padding(top = 5.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

// ───────────────────────── the coming festivals and the year ─────────────────────────

@Composable
private fun PanComing(ui: PanUi, t: PanTx, still: Boolean, book: ((LocalDate) -> Unit)?) {
    val next = remember(ui.day) { ui.book.ahead(ui.day, 3) }
    if (next.isEmpty()) return
    PanCard(t("आगूक पाबनि", "आगे के पर्व", "Coming festivals"), PaddingValues(start = 8.dp, end = 8.dp, bottom = 10.dp)) {
        val glow by panBreath(1800, still, 1f)
        val big = panBigText()
        Row(
            Modifier.fillMaxWidth().then(if (big) Modifier.horizontalScroll(rememberScrollState()) else Modifier.height(IntrinsicSize.Min)).drawBehind {
                val u = size.width / 328f; val v = 56.dp.toPx() / 60f; val y = 30.dp.toPx()
                val road = Path().apply {
                    moveTo(-10 * u, y + 34 * v); cubicTo(50 * u, y + 4 * v, 80 * u, y + 62 * v, 164 * u, y + 32 * v); cubicTo(248 * u, y + 2 * v, 280 * u, y + 6 * v, 340 * u, y + 34 * v)
                }
                drawPath(road, Color(0xFFC99C62), style = Stroke(21.dp.toPx())); drawPath(road, Color(0xFFF3E0BB), style = Stroke(16.dp.toPx()))
            }.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            next.forEachIndexed { i, (d, s) ->
                Column(if (big) Modifier.width(150.dp) else Modifier.weight(1f).fillMaxHeight()) {
                    Column(
                        (if (big) Modifier else Modifier.weight(1f)).fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) { ui.pop = PanPop.Day(d) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(if (i > 0) Modifier else Modifier.offset { IntOffset(0, (-3 * glow).dp.roundToPx()) }.drawBehind { drawCircle(Brush.radialGradient(listOf(Color(0xFFF5A623).copy(alpha = .3f + .5f * glow), Color(0x00F5A623)), center, size.height * .66f), size.height * .66f) }) {
                            PanArch(ui.art, s.god!!, Modifier.width(72.dp))
                        }
                        PanTitle(t.name(s), 16, modifier = Modifier.padding(top = 5.dp), align = TextAlign.Center)
                        Text(t.date(d), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Pan.ink2, textAlign = TextAlign.Center)
                        Text(t.awayFrom(ui.day, d), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = s.god!!.c, textAlign = TextAlign.Center)
                    }
                    if (book != null) PanSlab(t.bookPuja, Pan.book, Pan.bookFoot, Modifier.padding(start = 2.dp, end = 2.dp, top = 8.dp).fillMaxWidth(), size = 14) { book(d) }
                }
            }
        }
    }
}

/** The path walked up to the temple in the picture on the door, in its 336 × 252 field. */
private const val DOOR_PATH = "M164.6 273.6L152.4 264L141.7 254.1L133.3 244.9L127.7 236.8L125.2 230L125.8 224.3L129.5 219.7L135.8 215.8L144.1 212.5L153.9 209.1L164.2 205L174.5 199.7L184 193.4L192 186.5L198.1 179.9L201.9 174.1L203 169.3L201.6 165.5L197.8 162.5L192.1 159.7L184.8 156.6L176.5 152.7L172.2 150.4"

/** The door to the year: a picture that asks to be tapped. */
@Composable
private fun PanDoor(ui: PanUi, t: PanTx, still: Boolean) {
    val n = remember(ui.day) { ui.book.ahead(ui.day, 400).size }
    val glow by panBreath(1800, still, .5f)
    val walk by if (still) remember { mutableFloatStateOf(.55f) } else rememberInfiniteTransition(label = "walk").animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "walk")
    val way = remember { path(DOOR_PATH) }
    val measure = remember(way) { PathMeasure().apply { setPath(way, false) } }
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier.padding(horizontal = 14.dp, vertical = 14.dp).fillMaxWidth().heightIn(min = 252.dp)
            .drawBehind { for (k in 1..3) drawRoundRect(Color(0xFFF5A623).copy(alpha = (.1f + .14f * glow) / k), Offset(-4f * k * 2, -4f * k * 2), Size(size.width + 16f * k, size.height + 16f * k), androidx.compose.ui.geometry.CornerRadius(22.dp.toPx() + 8f * k)) }
            .clip(shape).clickable(role = Role.Button) { ui.year = true }
            .drawBehind {
                panSkyBack(ui.art, upTo = .9f, bottom = true)
                val w = size.width; val im = ui.art.road
                drawImage(im, IntOffset.Zero, IntSize(im.width, im.height), IntOffset(0, 8.dp.roundToPx()), IntSize(w.roundToInt(), (w * im.height / im.width).roundToInt()), filterQuality = FilterQuality.Medium)
                val u = w / 336f
                withTransform({ scale(u, u, Offset.Zero) }) {
                    drawPath(way, Color(0xFFFFB52E), style = Stroke(6f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 11f))))
                    val c = measure.getPosition(measure.length * walk)
                    drawCircle(Color(0x70FFD978), 13f, c); drawCircle(Color.White, 6.5f, c); drawCircle(Color(0xFFF5A623), 6.5f, c, style = Stroke(3f))
                }
            }.border((2.5f + glow).dp, Color(0xFFF3CF7A), shape),
    ) {
        Canvas(Modifier.align(Alignment.TopEnd).padding(18.dp).size(58.dp)) {
            drawCircle(Color(0xFFFFF6DF).copy(alpha = .45f * (1 - glow)), size.width / 2 + 16.dp.toPx() * glow)
            drawCircle(Color(0xFFFFF6DF)); panIcon(PanIcon.TAP, Color(0xFF5C1F0E), center, 30.dp.toPx(), 1.9f)
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(0f to Color(0x001D0F2E), .62f to Color(0xE61D0F2E), 1f to Color(0xE61D0F2E))).padding(start = 14.dp, end = 14.dp, top = 46.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PanTitle(t("सालक बाट पर चलू", "साल के रास्ते पर चलिए", "Walk the year’s road"), 23, Color(0xFFFFF6DF), align = TextAlign.Center)
            Text(
                if (n > 0) t("${t.n(n)} पाबनि आगू अछि, छूबि कऽ देखू", "${t.n(n)} पर्व आगे हैं, छूकर देखें", "$n festival days ahead. Tap to begin") else t("छूबि कऽ देखू", "छूकर देखें", "Tap to begin"),
                fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFFF6DF), textAlign = TextAlign.Center,
            )
        }
    }
}
