package com.vidhilok.feature.home

import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Panchang, design v15 (design/panchang-v15.html): the Moon's journey. Every day is a moon circling the
 * day's deity; drag them to change the day. Below: the day in five stars, today's question, "when is it
 * good?" with the month calendar, the day as a lotus of eight parts, coming festivals and "my sky".
 * All dates, times and verdicts come from the Mithila Panchang 1434 through [PanBook].
 */

/** Where each part starts in the page's list. */
private object PanRow { const val WHEN = 3; const val LOTUS = 7; const val FESTS = 9; const val SKY = 11 }

/** What is open over the page. */
internal sealed interface PanSheet {
    data class Learn(val limb: Int) : PanSheet
    data class Answer(val work: PanWork) : PanSheet
    data object Quiz : PanSheet
    data object Won : PanSheet
    data class Share(val first: PanCard) : PanSheet
}

/** The page's state. [real] is today; [anchor] is today, or the nearest day the edition covers. */
@Stable
internal class PanUi(val p: Panchang, val art: PanArt, val real: LocalDate, private val still: Boolean, private val scope: CoroutineScope) {
    val book = p.book
    val anchor: LocalDate = p.clamp(real)
    var day by mutableStateOf(anchor)
        private set

    /** Where the ring of moons stands, in days from the edition's first. */
    var pos by mutableFloatStateOf(book.index(anchor).toFloat())
    var lens by mutableStateOf<Int?>(null)
    var petal by mutableStateOf<Int?>(null)
    var work by mutableStateOf<PanWork?>(null)
    var dir by mutableStateOf<PanDir?>(null)
    var filter by mutableStateOf(PanFilter.ALL)
    var month: YearMonth by mutableStateOf(YearMonth.from(anchor))
    var nak by mutableStateOf<Int?>(null)
    var sheet by mutableStateOf<PanSheet?>(null)
    private var flight: Job? = null

    val x: PanDay get() = book.day(day)!!
    fun dayAt(i: Int): LocalDate = p.first.plusDays(i.coerceIn(0, book.size - 1).toLong())
    fun answer(w: PanWork) = book.answer(w, day, if (w == PanWork.TRAVEL) dir else null)

    fun hold() { flight?.cancel() }

    fun go(d: LocalDate) {
        val to = p.clamp(d)
        if (to != day) petal = null
        day = to
        month = YearMonth.from(to)
        sheet = null
        fly(book.index(to).toFloat())
    }

    private fun fly(to: Float) {
        flight?.cancel()
        if (still) { pos = to; return }
        val ms = minOf(1500, 380 + (abs(to - pos) * 45).toInt())
        flight = scope.launch { animate(pos, to, animationSpec = tween(ms, easing = EaseOutCubic)) { v, _ -> pos = v } }
    }

    /** Picking a work turns the calendar to the month of its next good day. */
    fun choose(w: PanWork?) {
        work = w
        filter = PanFilter.ALL
        month = YearMonth.from(day)
        if (w != null) answer(w).let { a -> if (a.v != 2) a.next.firstOrNull()?.let { month = YearMonth.from(it) } }
    }
}

/** The Panchang tab. [today] and [nowMinutes] can be fixed for screen checks; [start] opens a part ("cal", "lotus", "fest", "sky", "share", "quiz", "ask"). */
@Composable
fun PanchangTab(
    onOpenPujas: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenBook: (String) -> Unit,
    onAskPandit: () -> Unit,
    today: LocalDate = LocalDate.now(),
    nowMinutes: Int? = null,
    start: String? = null,
) {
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
        val ui = remember(p, today) { PanUi(p, art, today, still, scope) }
        val list = rememberLazyListState(
            initialFirstVisibleItemIndex = when (start) { "cal", "muhurat", "sharemu" -> PanRow.WHEN; "lotus" -> PanRow.LOTUS; "deck", "fest" -> PanRow.FESTS; "sky" -> PanRow.SKY; else -> 0 },
        )
        var now by remember(nowMinutes) { mutableIntStateOf(nowMinutes ?: minutesNow()) }
        if (nowMinutes == null) LaunchedEffect(Unit) { while (true) { delay(30_000); now = minutesNow() } }
        LaunchedEffect(lang) { PanchangPrefs.setLang(ctx, lang) }
        LaunchedEffect(start) { when (start) { "share", "sharemu" -> ui.sheet = PanSheet.Share(PanCard.DAY); "quiz" -> ui.sheet = PanSheet.Quiz } }

        // A day opened from Home, Bookings or a notification, also while this tab is already showing.
        var chatOpen by remember { mutableStateOf(start == "ask") }
        val link = PanchangLink.date.value
        LaunchedEffect(link, ui) {
            if (link != null) {
                chatOpen = false
                ui.lens = null
                ui.go(link)
                list.scrollToItem(0)
                // cleared last: clearing it ends this effect
                PanchangLink.date.value = null
            }
        }
        val toTop: () -> Unit = { scope.launch { if (still) list.scrollToItem(0) else list.animateScrollToItem(0) } }
        val skyShown by remember { derivedStateOf { list.firstVisibleItemIndex == 0 } }
        LightStatusIcons(skyShown)
        BackHandler(enabled = ui.sheet != null || chatOpen) { if (ui.sheet != null) ui.sheet = null else chatOpen = false }

        val c = ui.book.godOf(ui.day).c
        // while a sheet is open the page behind it is not read out
        val covered = if (ui.sheet != null || chatOpen) Modifier.clearAndSetSemantics {} else Modifier
        LazyColumn(Modifier.fillMaxSize().then(covered), state = list, contentPadding = PaddingValues(bottom = 26.dp)) {
            item { PanSkyView(ui, t, still) }
            item { PanDayCard(ui, t, c) }
            item { PanWinBar(ui, t) }
            item { PanHead(t("कहिया शुभ अछि?", "कब शुभ है?", "When is it good?"), t("अपन काज चुनू, शुभ दिन चमकि उठत।", "अपना काम चुनें, शुभ दिन चमक उठेंगे।", "Pick your work and the good days light up."), t) { ui.sheet = PanSheet.Share(if (ui.work == null) PanCard.MONTH else PanCard.DATES) } }
            item { PanWorks(ui, t) }
            item { PanChips(ui, t, c) }
            item { PanCalendar(ui, t, c) }
            item { PanHead(t("दिनक कमल", "दिन का कमल", "The day as a lotus"), t("दिनक आठ पहर, आठ पंखुड़ी। खिलल पंखुड़ी शुभ अछि।", "दिन के आठ पहर, आठ पंखुड़ियाँ। खिली पंखुड़ी शुभ है।", "Eight parts of the day, eight petals. Open petals are good."), t) { ui.sheet = PanSheet.Share(PanCard.LOTUS) } }
            item { PanLotusView(ui, t, now) }
            item { PanFestHead(ui, t) }
            item { PanFests(ui, t) { d -> ui.go(d); toTop() } }
            item { PanHead(t("हमर आकाश", "मेरा आकाश", "My sky"), t("चान २७ तारा-घरमे घुमैत छथि। हर घरक तारा जीतू।", "चाँद २७ तारा-घरों में घूमता है। हर घर का तारा जीतें।", "The Moon visits 27 star houses. Win the star of each."), t) { ui.sheet = PanSheet.Share(PanCard.SKY) } }
            item { PanMySky(ui, t) }
        }
        // the page's text does not run under the clock
        if (!skyShown) Spacer(Modifier.fillMaxWidth().background(Pan.paper).windowInsetsTopHeight(WindowInsets.statusBars))

        PanSheets(
            ui, t, c, still,
            onPuja = onOpenPujas, onAskPandit = onAskPandit,
            onDay = { d -> ui.go(d); toTop() },
            onSky = { ui.sheet = null; ui.nak = null; scope.launch { list.scrollToItem(PanRow.SKY) } },
        )

        // "Ask the Panchang", with its festival reminders
        AnimatedVisibility(chatOpen, enter = slideInVertically(tween(450)) { it }, exit = slideOutVertically(tween(350)) { it }) {
            var bells by remember { mutableStateOf(PanchangPrefs.bells(ctx)) }
            var asked by remember { mutableStateOf(false) }
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
            ChatSheet(
                p, lang, ui.anchor, bells,
                onBell = { d ->
                    val adding = d !in bells
                    bells = if (adding) bells + d else bells - d
                    PanchangPrefs.setBells(ctx, bells)
                    PanchangAlarms.schedule(ctx)
                    if (adding && Build.VERSION.SDK_INT >= 33 && !PanchangAlarms.canNotify(ctx) && !asked) {
                        asked = true
                        runCatching { permission.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
                    }
                },
                preset = listOf(P4.sg[1].first.pick(lang), P4.fu.getValue(PKind.VRAT)[0].pick(lang), "holli kab hai"),
                onClose = { chatOpen = false }, onAskPandit = onAskPandit,
                onCalendar = { d -> chatOpen = false; ui.go(d); toTop() },
            )
        }
    }
}

private fun minutesNow() = LocalTime.now().let { it.hour * 60 + it.minute }

// ───────────────────────── shared small parts ─────────────────────────

/** True when the person has switched animations off (Settings › Accessibility › Remove animations). */
@Composable
internal fun reducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember { runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false) }
}

/** A size that does not follow the font scale, for figures inside a drawing. */
@Composable
internal fun Dp.fixedSp(): TextUnit = with(LocalDensity.current) { toSp() }

/** Large text: rows that would squeeze their words scroll or stack instead. */
@Composable
internal fun panBigText() = LocalDensity.current.fontScale > 1.3f

/** Spoken and pressed as a button, for parts of a drawing whose touches the drawing itself reads. */
internal fun Modifier.panNode(label: String, on: Boolean, act: () -> Unit) = semantics {
    contentDescription = label
    role = Role.Button
    selected = on
    onClick { act(); true }
}

@Composable
internal fun PanRound(icon: PanIcon, label: String, modifier: Modifier = Modifier, bg: Color = Pan.button, fg: Color = Color(0xFF5C1F0E), enabled: Boolean = true, ring: Color? = null, onClick: () -> Unit) {
    Box(
        modifier.size(48.dp).alpha(if (enabled) 1f else .35f).clip(CircleShape).background(bg)
            .then(if (ring != null) Modifier.border(1.dp, ring, CircleShape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
    ) { Canvas(Modifier.fillMaxSize()) { panIcon(icon, fg, center, 21.dp.toPx()) } }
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

/** The small disc on a picture that says yes, with care or no. */
@Composable
internal fun PanTick(v: Int, modifier: Modifier = Modifier, ring: Color? = null) {
    Canvas(modifier.size(22.dp)) {
        if (ring != null) drawCircle(ring)
        drawCircle(Pan.verdict[v], size.minDimension / 2 - (if (ring != null) 2.dp.toPx() else 0f))
        panIcon(PanIcon.VERDICT[v], Color.White, center, 13.dp.toPx(), 3.6f)
    }
}

@Composable
internal fun PanHead(title: String, sub: String?, t: PanTx, onShare: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 20.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PanTitle(title, 21, modifier = Modifier.weight(1f).semantics { heading() })
            PanRound(PanIcon.SHARE, "$title: ${t("पठाउ", "भेजें", "Share")}", onClick = onShare)
        }
        if (sub != null) Text(sub, fontSize = 14.sp, lineHeight = 19.sp, color = Pan.soft)
    }
}

internal fun Modifier.panCard(shape: RoundedCornerShape = RoundedCornerShape(22.dp)) = this.padding(horizontal = 12.dp).fillMaxWidth()
    .shadow(5.dp, shape, spotColor = Color(0x663B1A0A), ambientColor = Color(0x223B1A0A)).clip(shape).background(Pan.card).border(1.dp, Pan.line, shape)

/** A card with the night sky behind it. */
@Composable
internal fun PanNightCard(art: PanArt, modifier: Modifier = Modifier, shape: RoundedCornerShape = RoundedCornerShape(22.dp), bottom: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxWidth().clip(shape).background(Pan.night)) {
        Canvas(Modifier.matchParentSize()) { panSkyBack(art, upTo = if (bottom) 1f else .62f, bottom = bottom) }
        content()
    }
}

// ───────────────────────── the sky ─────────────────────────

/** The design draws the sky on a field 360 wide; this much of its top is given to the date above it. */
private const val SKY_TOP = 72f
private const val SKY_FOOT = 368f
private const val RAYS = 116f

@Composable
private fun PanSkyView(ui: PanUi, t: PanTx, still: Boolean) {
    val density = LocalDensity.current
    val front by remember(ui) { derivedStateOf { ui.dayAt(ui.pos.roundToInt()) } }
    val x = ui.book.day(front) ?: return
    val god = ui.book.godOf(front)
    var head by remember { mutableIntStateOf(0) }
    BoxWithConstraints(Modifier.fillMaxWidth().clipToBounds().background(Pan.night)) {
        val k = (maxWidth / 360.dp).coerceIn(.6f, 1.35f)
        val unit = with(density) { k.dp.toPx() }
        val left = (constraints.maxWidth - 360 * unit) / 2
        fun field(o: Offset) = Offset((o.x - left) / unit, (o.y - head) / unit + SKY_TOP)
        Canvas(Modifier.matchParentSize()) {
            panSkyBack(ui.art)
            val c = Offset(size.width / 2, head + (172 - SKY_TOP) * unit)
            drawCircle(Brush.radialGradient(0f to Color(0xB0FFE3A2), .34f to god.c.copy(alpha = .55f), .66f to god.c.copy(alpha = 0f), center = c, radius = 200 * unit), 200 * unit, c)
            val fade = 46 * unit
            drawRect(Brush.verticalGradient(listOf(Pan.paper.copy(alpha = 0f), Pan.paper), size.height - fade, size.height), Offset(0f, size.height - fade), Size(size.width, fade))
        }
        PanRays(still, Modifier.align(Alignment.TopCenter).offset { IntOffset(0, (head + (172 - SKY_TOP - RAYS) * unit).roundToInt()) }.size((2 * RAYS * k).dp))
        Canvas(
            Modifier.matchParentSize()
                .pointerInput(ui, unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { ui.hold() },
                        onDragEnd = { ui.go(ui.dayAt(ui.pos.roundToInt())) },
                        onDragCancel = { ui.go(ui.dayAt(ui.pos.roundToInt())) },
                    ) { change, dx -> change.consume(); ui.pos = (ui.pos - dx / (46 * unit)).coerceIn(0f, ui.book.size - 1f) }
                }
                .pointerInput(ui, unit, left) {
                    detectTapGestures { at -> hitMoon(ui, field(at), 24 / k)?.let { ui.go(it) } }
                }
                .clearAndSetSemantics { contentDescription = "${t(god.title)}. ${t.full(front)}, ${t.lunarDate(x)}" },
        ) {
            withTransform({ translate(left, head - SKY_TOP * unit); scale(unit, unit, Offset.Zero) }) { panOrbit(ui.art, ui.book, ui.pos, ui.lens, god) }
        }
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().onSizeChanged { head = it.height }.windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(48.dp))
                Box(Modifier.weight(1f).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) { PanDatePill(ui, t, front) }
                PanRound(PanIcon.SHARE, t("पंचांग पठाउ", "पंचांग भेजें", "Share the Panchang"), bg = Color(0xB017154A), fg = Color(0xFFFFE3A2), ring = Color(0x70F3CF7A)) { ui.sheet = PanSheet.Share(PanCard.DAY) }
            }
            Spacer(Modifier.height(((SKY_FOOT - SKY_TOP) * k).dp))
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                PanRound(PanIcon.LEFT, t("पछिला दिन", "पिछला दिन", "Previous day"), bg = Color(0xE0FFFAF0), enabled = ui.day != ui.p.first) { ui.go(ui.day.minusDays(1)) }
                Column(Modifier.weight(1f).padding(horizontal = 4.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) {
                    val (name, line) = skyLabel(ui, t, x)
                    PanTitle(name, 21, Pan.plum, align = TextAlign.Center)
                    Text(line, fontSize = 13.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Pan.plum, textAlign = TextAlign.Center)
                }
                PanRound(PanIcon.RIGHT, t("अगिला दिन", "अगला दिन", "Next day"), bg = Color(0xE0FFFAF0), enabled = ui.day != ui.p.last) { ui.go(ui.day.plusDays(1)) }
            }
        }
    }
}

/** The nearest moon under a touch; those behind the deity do not count where the arch covers them. */
private fun hitMoon(ui: PanUi, at: Offset, reach: Float): LocalDate? {
    val c = ui.pos.roundToInt()
    val onArch = at.x in 105f..255f && at.y in 78f..256f
    return (c - 14..c + 15).filter { it in 0 until ui.book.size }.map { it to panPlace(it - ui.pos) }
        .filter { (_, m) -> (at - m.c).getDistance() <= maxOf(m.r, reach) && !(onArch && m.z <= .5f) }
        .maxByOrNull { (_, m) -> m.z - (at - m.c).getDistance() / 200f }?.let { ui.dayAt(it.first) }
}

/** The rays that turn slowly behind the deity. */
@Composable
private fun PanRays(still: Boolean, modifier: Modifier) {
    val turn = if (still) null else rememberInfiniteTransition(label = "rays").animateFloat(0f, 360f, infiniteRepeatable(tween(120_000, easing = LinearEasing)), label = "turn")
    Canvas(modifier.graphicsLayer { rotationZ = turn?.value ?: 0f }) {
        val r = size.minDimension / 2
        val brush = Brush.radialGradient(listOf(Color(0x40FFF1C0), Color(0x40FFF1C0), Color(0x00FFF1C0)), center, r)
        for (i in 0 until 24) drawArc(brush, i * 15f, 4f, true, center - Offset(r, r), Size(2 * r, 2 * r))
    }
}

@Composable
private fun PanDatePill(ui: PanUi, t: PanTx, d: LocalDate) {
    val isToday = d == ui.real
    val date = "${t.week(d)} ${t.date(d)}"
    Row(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xB017154A)).border(1.dp, Color(0x70F3CF7A), RoundedCornerShape(24.dp))
            .clickable(enabled = d != ui.anchor, role = Role.Button) { ui.go(ui.anchor) }.padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (isToday) t("आइ, $date", "आज, $date", "Today, $date") else date, fontFamily = TiroFamily, fontSize = 17.sp, lineHeight = 21.sp, color = Color(0xFFFFF6DF), textAlign = TextAlign.Center, modifier = Modifier.weight(1f, fill = false))
        if (d != ui.anchor && ui.anchor == ui.real) Text(
            t("आइ पर घुरू", "आज पर लौटें", "Back to today"), fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = Pan.moonGold,
            modifier = Modifier.padding(start = 9.dp).weight(1f, fill = false),
        )
    }
}

/** The two lines under the front moon: the tithi, or what the open limb is on that day. */
private fun skyLabel(ui: PanUi, t: PanTx, x: PanDay): Pair<String, String> = when (ui.lens) {
    1 -> t.weekday(x.date) to t(PAN_VAAR[x.w].title).let { t("${it}क दिन", "$it का दिन", "$it’s day") }
    2 -> t.nak(x) to t("चानक घर", "चाँद का घर", "The Moon’s house")
    3 -> t.yoga(x) to t(PanWords.YOGA_NATURE[x.yoga]).let { t("भाव: $it", "भाव: $it", "Nature: $it") }
    4 -> t.karana(x) to t("आधा तिथि", "आधी तिथि", "Half a tithi")
    else -> t.tithiFull(x) to t.lunarMonth(x) + " · " + when {
        x.t == 15 -> t("पूर चान", "पूरा चाँद", "full Moon")
        x.t == 30 -> t("चान नहि देखाइत छथि", "चाँद नहीं दिखता", "no Moon")
        x.t < 15 -> t("चान बढ़ि रहल छथि", "चाँद बढ़ रहा है", "Moon is growing")
        else -> t("चान घटि रहल छथि", "चाँद घट रहा है", "Moon is shrinking")
    }
}

// ───────────────────────── the day in five stars ─────────────────────────

/** What the day is and what to do: its festival or vrat, else the kind of day. */
internal fun PanUi.dayWords(t: PanTx): Pair<String, String> {
    val s = book.head(day)
    val (name, use) = PanWords.LEVEL[x.level]
    return (s?.let { t.name(it) } ?: t(name)) to (s?.kind?.let { t(it.todo) } ?: t(use))
}

@Composable
private fun PanDayCard(ui: PanUi, t: PanTx, c: Color) {
    val x = ui.x
    val lens = ui.lens
    val stars = x.stars
    Column(Modifier.panCard().padding(start = 8.dp, end = 8.dp, top = 13.dp, bottom = 8.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(start = 10.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 10.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                if (lens == null) {
                    val (name, what) = ui.dayWords(t)
                    PanTitle(name, 20, c)
                    Text(
                        bold("$what${t.stop} ${t("शुभ समय", "शुभ समय", "Best time")} **${t.span(x.best)}**", Pan.ink),
                        fontSize = 14.sp, lineHeight = 19.sp, color = Pan.ink2, modifier = Modifier.padding(top = 2.dp),
                    )
                } else {
                    val (name, what) = t.limb(x, lens)
                    PanTitle(name, 20, c)
                    Text(what, fontSize = 14.sp, lineHeight = 19.sp, color = Pan.ink2, modifier = Modifier.padding(top = 2.dp))
                }
            }
            if (lens == null) PanScore(stars.count { it == 2 }, t)
            else Box(
                Modifier.size(48.dp).clip(CircleShape).background(Pan.cream).clickable(role = Role.Button) { ui.sheet = PanSheet.Learn(lens) }
                    .semantics { contentDescription = t("आर जानू", "और जानें", "Learn more") },
                contentAlignment = Alignment.Center,
            ) { Text("?", fontFamily = TiroFamily, fontSize = 22.dp.fixedSp(), color = Color(0xFF5C1F0E), modifier = Modifier.clearAndSetSemantics {}) }
        }
        val big = panBigText()
        Row(Modifier.fillMaxWidth().padding(top = 6.dp).then(if (big) Modifier.horizontalScroll(rememberScrollState()) else Modifier), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            PanWords.LIMB.forEachIndexed { i, l ->
                val on = lens == i
                val shape = RoundedCornerShape(14.dp)
                Column(
                    (if (big) Modifier.widthIn(min = 84.dp) else Modifier.weight(1f)).heightIn(min = 52.dp).clip(shape).then(if (on) Modifier.background(Pan.cream).border(1.5.dp, c, shape) else Modifier)
                        .clickable(role = Role.Button) { ui.lens = if (on) null else i }.padding(horizontal = 2.dp, vertical = 6.dp)
                        .clearAndSetSemantics { contentDescription = "${t(l.name)}: ${t(PanWords.STAND[stars[i]])}"; selected = on; role = Role.Button },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Canvas(Modifier.size(26.dp)) { panStar(stars[i], center, size.width / 24f) }
                    Text(t(l.name), fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, softWrap = false, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, color = if (on) Pan.ink else Pan.soft)
                }
            }
        }
    }
}

/** How many of the five stars are with the day. */
@Composable
private fun PanScore(n: Int, t: PanTx) {
    Box(Modifier.size(54.dp).clearAndSetSemantics { contentDescription = t("पाँचमे सँ ${t.n(n)} तारा संग अछि", "पाँच में से ${t.n(n)} तारे साथ हैं", "$n of 5 stars are with you") }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 6.dp.toPx()
            repeat(5) { drawArc(if (it < n) Color(0xFFEFA527) else Color(0xFFE6DCCB), it * 72f - 86f, 64f, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w)) }
        }
        Text("${t.n(n)}/${t.n(5)}", fontSize = 17.dp.fixedSp(), fontWeight = FontWeight.SemiBold, color = Pan.ink)
    }
}

/** The way into today's question; hidden when today is outside the edition. */
@Composable
private fun PanWinBar(ui: PanUi, t: PanTx) {
    val ctx = LocalContext.current
    val quiz = remember(ui, t) { ui.p.quizFor(ui.real, t.lang) } ?: return
    val nak = ui.book.day(ui.real)?.let { t.nak(it) }.orEmpty()
    val got = QuizPrefs.answered(ctx)[ui.real]
    val won = got == quiz.right
    Row(
        Modifier.padding(start = 12.dp, end = 12.dp, top = 9.dp).fillMaxWidth().heightIn(min = 50.dp).clip(RoundedCornerShape(17.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF262263), Color(0xFF5A3A86)))).clickable(role = Role.Button) { ui.sheet = if (won) PanSheet.Won else PanSheet.Quiz }
            .padding(start = 9.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(32.dp)) { panStar(if (won) 2 else 1, center, size.width / 24f) }
        Text(
            when {
                won -> t("$nak अहाँक आकाशमे अछि", "$nak आपके आकाश में है", "$nak is in your sky")
                got == -1 -> t("आइक प्रश्नक उत्तर", "आज के प्रश्न का उत्तर", "The answer to today’s question")
                else -> t("आइक तारा जीतू", "आज का तारा जीतें", "Win today’s star")
            },
            fontSize = 14.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = Pan.moonlight, modifier = Modifier.weight(1f).padding(horizontal = 11.dp),
        )
        Text("${t.n(QuizPrefs.sky(ctx).size)}/${t.n(27)}", fontFamily = TiroFamily, fontSize = 16.sp, color = Pan.moonGold)
    }
}

// ───────────────────────── the day as a lotus ─────────────────────────

@Composable
private fun PanLotusView(ui: PanUi, t: PanTx, now: Int) {
    val x = ui.x
    val live = ui.day == ui.real
    val at = if (live) x.petals.indexOfFirst { now in it.span }.takeIf { it >= 0 } else null
    val picked = ui.petal ?: at ?: x.petals.indexOfFirst { it.v == 2 }.coerceAtLeast(0)
    val tm = rememberTextMeasurer()
    Column(Modifier.panCard()) {
        PanNightCard(ui.art, shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), bottom = true) {
            BoxWithConstraints(Modifier.align(Alignment.Center).widthIn(max = 480.dp).fillMaxWidth().aspectRatio(336f / 222f)) {
                val w = maxWidth
                Canvas(
                    Modifier.fillMaxSize().pointerInput(ui, x) {
                        detectTapGestures { o ->
                            val d = o / (size.width / 336f) - PAN_LOTUS_HEART
                            val angle = atan2(d.x, -d.y) * 180f / PI.toFloat()
                            if (d.getDistance() > 14f && angle in -100f..100f) ui.petal = ((angle + 90f) / 22.5f).toInt().coerceIn(0, 7)
                        }
                    },
                ) {
                    val k = size.width / 336f
                    withTransform({ scale(k, k, Offset.Zero) }) { panLotus(x.petals, picked, at) }
                    panLotusTimes(tm, t, x, Offset.Zero, k, Pan.plum, Pan.moonlight)
                }
                x.petals.forEachIndexed { i, p ->
                    val o = panLotusPoint(panPetalAngle(i), 95f)
                    Box(Modifier.offset(w * (o.x / 336f) - 24.dp, w * (o.y / 336f) - 24.dp).size(48.dp).panNode("${t.span(p.span)}, ${t.petal(x, p).first}", i == picked) { ui.petal = i })
                }
            }
        }
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 13.dp, bottom = 6.dp)) {
            val p = x.petals[picked]
            val (name, say) = t.petal(x, p)
            Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                PanTitle(t.span(p.span), 20, Pan.verdict[p.v])
                Text(bold("**$name${if (t.en) "." else ":"}** $say", Pan.ink), fontSize = 14.5.sp, lineHeight = 20.sp, color = Pan.ink2, modifier = Modifier.padding(top = 3.dp, bottom = 10.dp))
            }
            var open by remember { mutableStateOf(false) }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Pan.rule))
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { open = !open }
                    .semantics { stateDescription = if (open) t("खुजल", "खुला", "Open") else t("बन्द", "बंद", "Closed") },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t("ब्रह्म मुहूर्त, आरती आ सब समय", "ब्रह्म मुहूर्त, आरती और सभी समय", "Brahma muhurat, aarti and all timings"), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = Pan.soft, modifier = Modifier.weight(1f))
                Canvas(Modifier.size(22.dp).graphicsLayer { rotationZ = if (open) -90f else 90f }) { panIcon(PanIcon.RIGHT, Pan.soft, center, size.width) }
            }
            if (open) {
                val (past, next) = remember(x, t) { t.timings(x) }.partition { live && it.first.z < now }
                next.forEach { PanTiming(it, t, false) { m -> ui.petal = petalAt(x, m) ?: ui.petal } }
                if (past.isNotEmpty()) {
                    Text(t("बीति गेल (${t.n(past.size)})", "बीत चुके (${t.n(past.size)})", "Already passed (${past.size})"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Pan.soft, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                    past.forEach { PanTiming(it, t, true) { m -> ui.petal = petalAt(x, m) ?: ui.petal } }
                }
            }
        }
    }
}

private fun petalAt(x: PanDay, m: Int) = x.petals.indexOfFirst { m in it.span }.takeIf { it >= 0 }

@Composable
private fun PanTiming(r: Triple<PanSpan, Int, String>, t: PanTx, past: Boolean, onPick: (Int) -> Unit) {
    val (s, v, name) = r
    Box(Modifier.fillMaxWidth().height(1.dp).background(Pan.rule))
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).alpha(if (past) .7f else 1f).clickable(role = Role.Button) { onPick(s.a) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(Pan.verdict[v]))
        Text(name, fontSize = 14.5.sp, lineHeight = 18.sp, color = Pan.ink, modifier = Modifier.weight(1f).padding(horizontal = 11.dp))
        Text(if (s.a == s.z) t.clock(s.a) else t.span(s), fontSize = 13.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Pan.ink, textAlign = TextAlign.End, modifier = Modifier.weight(1.3f))
    }
}

// ───────────────────────── my sky ─────────────────────────

@Composable
private fun PanMySky(ui: PanUi, t: PanTx) {
    val won = QuizPrefs.sky(LocalContext.current)
    val here = ui.book.day(ui.real)?.nak
    val picked = ui.nak ?: here ?: 0
    PanNightCard(ui.art, Modifier.padding(horizontal = 12.dp)) {
        Column {
            BoxWithConstraints(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 480.dp).fillMaxWidth().aspectRatio(PAN_MAP_W / PAN_MAP_H)) {
                val w = maxWidth
                Canvas(Modifier.fillMaxSize()) { withTransform({ scale(size.width / PAN_MAP_W, size.width / PAN_MAP_W, Offset.Zero) }) { panMap(won, here, picked) } }
                for (i in 0..26) {
                    val o = panMapPoint(i)
                    val cell = w * (48f / PAN_MAP_W)
                    Box(
                        Modifier.offset(w * (o.x / PAN_MAP_W) - cell / 2, w * (o.y / PAN_MAP_W) - cell / 2).size(cell)
                            .clickable(remember { MutableInteractionSource() }, null, role = Role.Button) { ui.nak = i }
                            .semantics {
                                contentDescription = PanWords.NAK[i].name.pick(t.lang) + if (i in won) ", " + t("अहाँक आकाशमे", "आपके आकाश में", "in your sky") else ""
                                selected = i == picked
                            },
                    )
                }
            }
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 15.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                val n = PanWords.NAK[picked]
                PanTitle(t(n.name), 19, Pan.moonlight)
                val sign = t(n.sign).let { t("चिह्न: $it। ", "चिह्न: $it। ", "Its sign is $it. ") }
                val visit = remember(ui, picked) { ui.book.visit(picked, ui.anchor.plusDays(1)) }
                Text(
                    sign + when {
                        picked in won -> t("ई अहाँक आकाशमे अछि।", "यह आपके आकाश में है।", "It is in your sky.")
                        picked == here -> t("आइ चान एतहि छथि।", "चाँद आज यहीं है।", "The Moon is here today.")
                        visit != null -> t.date(visit).let { t("चान एतय $it केँ औताह।", "चाँद यहाँ $it को आएगा।", "The Moon comes here on $it.") }
                        else -> ""
                    },
                    fontSize = 14.sp, lineHeight = 19.sp, color = Pan.moonlight,
                )
            }
        }
    }
}

// ───────────────────────── stars falling after a win ─────────────────────────

/** Forty stars drifting down once. */
@Composable
internal fun PanShower(modifier: Modifier = Modifier) {
    var k by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { animate(0f, 1f, animationSpec = tween(4200, easing = LinearEasing)) { v, _ -> k = v } }
    val done by remember { derivedStateOf { k >= 1f } }
    if (done) return
    val seeds = remember { kotlin.random.Random(7).let { r -> List(40) { floatArrayOf(r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat()) } } }
    Canvas(modifier) {
        seeds.forEachIndexed { i, s ->
            val y = (k * (1.1f + s[1]) - s[2] * .5f) * size.height
            if (y < 0 || y > size.height) return@forEachIndexed
            val at = Offset(s[0] * size.width + sin(k * 9 + s[3] * 6) * 12.dp.toPx(), y)
            val z = (3 + s[1] * 4).dp.toPx() / 9f
            withTransform({ translate(at.x, at.y); rotate(k * 360 * (s[3] - .5f), Offset.Zero); scale(z, z, Offset.Zero) }) {
                drawPath(PAN_STAR, listOf(Pan.moonGold, Color(0xFFFFF3CF), Color(0xFFF0A53A))[i % 3], alpha = (1 - k).coerceIn(0f, 1f))
            }
        }
    }
}
