package com.vidhilok.feature.home

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale as dsScale
import androidx.compose.ui.graphics.drawscope.rotate as dsRotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.MuktaFamily
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Panchang, design v4 (design/panchang-v4.html), on the Mithila Panchang 1434 data. One scrolling
 * screen: a light day card where the moon glides along its path from yesterday's place to today's
 * and a pop-up tells when the tithi changes, with a day bar of tappable timings; a calm calendar of
 * big dates (peach = पर्व, purple dot = व्रत, tiny moon = पूर्णिमा/अमावस्या) with a pop-up per date;
 * this month's events as slim cards; muhurat as "the next good day" plus a small calendar; and the
 * v3 chat "Ask the Panchang", which answers offline from the same data.
 */

private val PNight = Color(0xFF0F1E4A)
private val Page = Color(0xFFF6F9FC)
private val PInk = Color(0xFF141C38)
private val PInk2 = Color(0xFF454E6A)
private val PMuted = Color(0xFF7D869C)
private val PLine = Color(0xFFE4EAF1)
private val PFestC = Color(0xFFE8541C)
private val PVrat = Color(0xFF7A3FC0)
private val PMuh = Color(0xFF1F9A55)
private val PCaut = Color(0xFFC98A0B)
private val PSnan = Color(0xFF1C8FB8)
private val PGold = Color(0xFFFFD98A)
private val PDeep = Color(0xFF1A1550)
private val PSaffron = Color(0xFFF07B2B)
private val PSunday = Color(0xFFD9534F)

/** [c] mixed into white at [k] (CSS color-mix). */
private fun mix(c: Color, k: Float, base: Color = Color.White) = lerp(base, c, k)

private fun catColor(c: String) = when (c) {
    "fest", "puja" -> PFestC
    "vrat" -> PVrat
    "muhurat" -> PMuh
    "caution" -> PCaut
    "snan" -> PSnan
    else -> Color.White
}

private fun bold(s: String, color: Color? = null): AnnotatedString = buildAnnotatedString {
    s.split("**").forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = color ?: Color.Unspecified)) { append(part) } else append(part)
    }
}

/** Places a child at ([x], [y]) px of its parent, aligned by its own fractions; it takes no room. */
private fun Modifier.placeAt(x: Float, y: Float, ax: Float, ay: Float) = layout { m, _ ->
    val p = m.measure(Constraints())
    layout(0, 0) { p.place((x - p.width * ax).roundToInt(), (y - p.height * ay).roundToInt()) }
}

private fun Modifier.hScroll() = composed { horizontalScroll(rememberScrollState()) }

/** The chat stays while the app runs, as people move between tabs. */
private data class CMsg(val me: Boolean, val text: String = "", val reply: PReply? = null, val asked: Boolean = false)
private val chatLog = mutableStateListOf<CMsg>()
private var chatCtx: PAskCtx? = null

private const val I_CAL = 2
private const val I_MONTH = 4
private const val I_MUH = 5

/** The Panchang tab. [today] and [nowMinutes] can be fixed for screen checks; [start] opens a part. */
@Composable
fun PanchangTab(
    onOpenPujas: () -> Unit,
    onOpenBook: (String) -> Unit,
    onAskPandit: () -> Unit,
    today: LocalDate = LocalDate.now(),
    nowMinutes: Int? = null,
    start: String? = null,
) {
    val ctx = LocalContext.current
    val data by produceState<Panchang?>(null) { value = withContext(Dispatchers.IO) { Panchang.get(ctx) } }
    Box(Modifier.fillMaxSize().background(Page)) {
        val p = data ?: return@Box
        val lang = appLanguage()
        val day0 = p.clamp(today)
        val jan15 = LocalDate.of(2027, 1, 15)
        val nowMin by produceState(nowMinutes ?: LocalTime.now().let { it.hour * 60 + it.minute }, nowMinutes) {
            while (nowMinutes == null) { delay(30_000); value = LocalTime.now().let { it.hour * 60 + it.minute } }
        }

        var sel by remember { mutableStateOf(day0) }
        var selDir by remember { mutableIntStateOf(0) }
        var cm by remember { mutableStateOf(if (start == "cal" || start == "month") YearMonth.from(jan15) else YearMonth.from(day0)) }
        var flt by remember { mutableStateOf(if (start == "cal") "fest" else "all") }
        var pop by remember { mutableStateOf(if (start == "cal") jan15 else null) }
        var open by remember { mutableStateOf<LocalDate?>(if (start == "month") jan15 else null) }
        var muh by remember { mutableStateOf(if (start == "muhurat2") "मुण्डन" else "विवाह") }
        var chatOpen by remember { mutableStateOf(start == "ask") }
        var toast by remember { mutableStateOf<String?>(null) }
        var dailyUntil by remember { mutableStateOf(PanchangPrefs.dailyUntil(ctx)) }
        val list = rememberLazyListState(
            initialFirstVisibleItemIndex = when (start) { "cal" -> I_CAL; "month" -> I_MONTH; "muhurat", "muhurat2" -> I_MUH; else -> 0 },
        )
        val scope = rememberCoroutineScope()

        var bells by remember { mutableStateOf(PanchangPrefs.bells(ctx)) }
        var asked by remember { mutableStateOf(false) }
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        val askPermission = {
            if (Build.VERSION.SDK_INT >= 33 && !PanchangAlarms.canNotify(ctx) && !asked) {
                asked = true
                runCatching { permission.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
        val setBells: (Set<LocalDate>) -> Unit = { b ->
            val adding = b.size > bells.size
            bells = b
            PanchangPrefs.setBells(ctx, b)
            PanchangAlarms.schedule(ctx)
            if (adding) askPermission()
        }
        val toggleBell: (LocalDate) -> Unit = { d -> setBells(if (d in bells) bells - d else bells + d) }
        LaunchedEffect(lang) { PanchangPrefs.setLang(ctx, lang) }
        LaunchedEffect(toast) { if (toast != null) { delay(2100); toast = null } }

        // A tapped notification opens its day.
        val link = PanchangLink.date.value
        LaunchedEffect(link) {
            if (link != null) {
                sel = p.clamp(link); cm = YearMonth.from(sel); chatOpen = false
                list.scrollToItem(0)
                PanchangLink.date.value = null
            }
        }
        if (chatOpen || pop != null) BackHandler { if (chatOpen) chatOpen = false else pop = null }

        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 26.dp)) {
            item { TopBar(lang) { chatOpen = true } }
            item {
                AnimatedContent(
                    sel, label = "day",
                    transitionSpec = { (slideInHorizontally { w -> w / 3 * selDir } + fadeIn()) togetherWith fadeOut(tween(120)) },
                ) { d ->
                    p.day(d)?.let { x ->
                        DayCard(
                            p, x, lang, isToday = d == day0, nowMin = nowMin, belled = d in bells, onBell = { toggleBell(d) },
                            onStep = { dx -> val n = d.plusDays(dx.toLong()); if (p.day(n) != null) { selDir = dx; sel = n } },
                        )
                    }
                }
            }
            item { Sec2(P4.glance.pick(lang), P4.swipeM.pick(lang)) }
            item {
                Calendar(
                    p, lang, day0, cm, flt, pop, bells,
                    onMonth = { m -> if (p.days.keys.any { YearMonth.from(it) == m }) { cm = m; pop = null } },
                    onFilter = { flt = it }, onPop = { pop = if (pop == it) null else it },
                    onBell = { d -> if (d !in bells) setBells(bells + d) },
                    onSeeDay = { d -> selDir = 0; sel = d; pop = null; scope.launch { list.animateScrollToItem(0) } },
                )
            }
            item {
                ThisMonth(
                    p, lang, day0, cm, bells, open, daily = dailyUntil?.let { !it.isBefore(cm.atEndOfMonth()) } == true,
                    onOpen = { open = if (open == it) null else it }, onBell = toggleBell,
                    onAll = { items, on ->
                        setBells(if (on) bells + items else bells - items.toSet())
                        if (on) toast = P4.toastR(monthName(cm.monthValue, lang), lang)
                    },
                    onDaily = { on ->
                        val until = if (on) cm.atEndOfMonth() else null
                        dailyUntil = until
                        PanchangPrefs.setDailyUntil(ctx, until)
                        PanchangAlarms.schedule(ctx)
                        if (on) { toast = P4.toastDaily.pick(lang); askPermission() }
                    },
                )
            }
            item { Sec2(P4.sanskar.pick(lang), P4.pick.pick(lang)) }
            item { Ceremonies(p, lang, muh) { muh = it } }
            item { MuhuratPanel(p, lang, day0, muh, start == "muhurat2", onBook = onOpenPujas) }
        }

        AnimatedVisibility(
            toast != null, enter = fadeIn() + slideInVertically { it }, exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
        ) {
            Text(
                toast.orEmpty(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp).clip(CircleShape).background(PDeep).padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }

        AnimatedVisibility(chatOpen, enter = slideInVertically(tween(450)) { it }, exit = slideOutVertically(tween(350)) { it }) {
            ChatSheet(
                p, lang, day0, bells, toggleBell,
                preset = if (start == "ask") listOf(P4.sg[1].first.pick(lang), P4.fu[PKind.VRAT]!![0].pick(lang), "holli kab hai") else emptyList(),
                onClose = { chatOpen = false }, onAskPandit = onAskPandit,
                onCalendar = { d ->
                    chatOpen = false; cm = YearMonth.from(d); pop = d; flt = "all"
                    scope.launch { delay(300); list.animateScrollToItem(I_CAL) }
                },
            )
        }
    }
}

// ───────────────────────── top: title and the ask pill ─────────────────────────

@Composable
private fun TopBar(lang: String, onAsk: () -> Unit) {
    var i by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(2600); i = (i + 1) % PTx.askRot.size } }
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(PTx.title.pick(lang), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = PNight)
        Spacer(Modifier.width(10.dp))
        Row(
            Modifier.weight(1f).shadow(2.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(Color.White).clickable(onClick = onAsk)
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlyphView(Glyph.DIYA, Color(0xFFE8941C), 18.dp)
            Spacer(Modifier.width(8.dp))
            AnimatedContent(i, Modifier.weight(1f), label = "rot", transitionSpec = { (slideInVertically { it } + fadeIn()) togetherWith fadeOut() }) { k ->
                Text(PTx.askRot[k].pick(lang), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = PMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(28.dp).clip(CircleShape).background(PDeep), contentAlignment = Alignment.Center) { GlyphView(Glyph.MIC, PGold, 15.dp) }
        }
    }
}

@Composable
private fun Sec2(title: String, small: String) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = PNight, modifier = Modifier.weight(1f))
        Text(small, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PMuted)
    }
}

@Composable
private fun Arw(text: String, bg: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(30.dp).shadow(if (bg == Color.White) 1.dp else 0.dp, CircleShape).clip(CircleShape).background(bg).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 18.sp, color = PNight, lineHeight = 18.sp) }
}

// ───────────────────────── the day card ─────────────────────────

private const val SKY_W = 312f
private const val SKY_H = 150f
private fun skyPath(l: Float) = Offset(26f + l * 258f, 124f - 96f * sin(l * PI / 2).toFloat())
private val EaseOutCubic = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

private data class Tm(val k: String, val m: Int, val s: Int?, val f: Int?, val label: String, val glyph: Glyph, val c: Color, val ex: String)

private fun timings(p: Panchang, x: PDay, lang: String): List<Tm> {
    val next = p.day(x.date.plusDays(1))?.tithi?.pick(lang).orEmpty()
    val out = mutableListOf(Tm("sr", x.sunrise, null, null, "${PTx.sunrise.pick(lang)} ${clockText(x.sunrise, lang)}", Glyph.SUN, Color(0xFFE8941C), P4.exSr.pick(lang)))
    x.tithiEndAbs?.takeIf { it in 0 until 1440 }?.let { en ->
        out += Tm("t", en, null, null, "${P4.tStart(next, lang)} ${clockText(en, lang)}", Glyph.FULLMOON, Color(0xFF7A5AF0), P4.exT(next, lang))
    }
    x.cautions().filter { it.end > 0 && it.start < 1440 }.forEach { c ->
        val s = maxOf(0, c.start)
        val f = minOf(1440, c.end)
        out += Tm("c", (s + f) / 2, s, f, "${c.e.n?.pick(lang).orEmpty()} ${cautionText(c.e, lang)}", Glyph.CAUTION, PCaut, P4.exC.pick(lang))
    }
    out += Tm("ss", x.sunset, null, null, "${PTx.sunset.pick(lang)} ${clockText(x.sunset, lang)}", Glyph.SUN, Color(0xFFD2601A), P4.exSs.pick(lang))
    return out.sortedBy { it.s ?: it.m }
}

@Composable
private fun DayCard(p: Panchang, x: PDay, lang: String, isToday: Boolean, nowMin: Int, belled: Boolean, onBell: () -> Unit, onStep: (Int) -> Unit) {
    val lord = x.lord
    val tc = lord.color
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp).fillMaxWidth()
            .shadow(10.dp, shape, ambientColor = lerp(tc, PDeep, 0.4f), spotColor = lerp(tc, PDeep, 0.4f)).clip(shape)
            .background(Brush.verticalGradient(0f to mix(tc, 0.13f), 0.62f to Color(0xFFFFFDF9), 1f to Color.White))
            .border(1.dp, mix(tc, 0.18f), shape),
    ) {
        // Swipe left or right on the top part for another day.
        Column(
            Modifier.pointerInput(x.date) {
                var dx = 0f
                detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = { if (abs(dx) > 50.dp.toPx()) onStep(if (dx < 0) 1 else -1) }) { _, d -> dx += d }
            },
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Arw("‹", Color.White) { onStep(-1) }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    if (isToday) Text(
                        PTx.today.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White,
                        modifier = Modifier.padding(end = 5.dp).clip(CircleShape).background(PSaffron).padding(horizontal = 8.dp, vertical = 1.dp),
                    )
                    Text("${x.weekday.pick(lang)}, ${dateLabel(x.date, lang, true)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PInk2)
                }
                Arw("›", Color.White) { onStep(1) }
            }
            Sky(p, x, lang, tc)
            Column(Modifier.fillMaxWidth().offset(y = (-6).dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(x.tithi.pick(lang), fontFamily = TiroFamily, fontSize = 36.sp, lineHeight = 40.sp, color = PNight)
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(tc), contentAlignment = Alignment.Center) { GlyphView(lord.glyph, Color.White, 13.dp) }
                    Spacer(Modifier.width(6.dp))
                    Text("${x.paksha.pick(lang).short()} · ${P4.lordOf.pick(lang)}: ${lord.name.pick(lang)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PInk2)
                }
                val n = x.tithiN
                Text(
                    bold(if (x.shukla && n != 30) P4.grow(n, lang) else P4.wane(n, lang), tc), fontSize = 12.sp, color = PMuted,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 3.dp, start = 12.dp, end = 12.dp),
                )
            }
        }
        val order = listOf("fest", "vrat", "snan", "puja")
        x.events.filter { it.c in order }.sortedBy { order.indexOf(it.c) }.take(2).forEach { e ->
            val a = evArt(e)
            Row(
                Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp).fillMaxWidth()
                    .shadow(3.dp, RoundedCornerShape(16.dp), spotColor = a.c2).clip(RoundedCornerShape(16.dp)).background(Color.White)
                    .border(1.5.dp, mix(a.c2, 0.35f), RoundedCornerShape(16.dp)).padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(mix(a.c2, 0.14f)), contentAlignment = Alignment.Center) { GlyphView(a.glyph, a.c2, 18.dp) }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(P4.cat[e.c]?.pick(lang).orEmpty(), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = PMuted, lineHeight = 13.sp)
                    Text(e.t.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PInk, lineHeight = 17.sp)
                }
                BellBtn(belled, 30.dp, PFestC, onBell)
            }
        }
        Timings(p, x, lang, isToday, nowMin)
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
            listOf(PTx.nakshatra to x.nakshatra, PTx.moonRashi to x.moonRashi, PTx.month to x.month).forEach { (k, v) ->
                Text(
                    buildAnnotatedString { append(k.pick(lang) + " "); withStyle(SpanStyle(color = PInk2)) { append(v.pick(lang).short()) } },
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PMuted,
                )
            }
        }
    }
}

@Composable
private fun BellBtn(on: Boolean, size: Dp, onColor: Color, onClick: () -> Unit, filled: Boolean = false) {
    val ring = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(on) { if (on && !first) { ring.snapTo(0f); ring.animateTo(1f, tween(500)) }; first = false }
    val rot = 18f * sin(ring.value * 3 * PI).toFloat() * (1 - ring.value)
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(if (on) (if (filled) onColor else Color(0xFFFFEFE4)) else if (filled) Color.White else Color(0xFFF4F6FA)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { GlyphView(Glyph.BELL, if (on) (if (filled) Color.White else onColor) else PMuted, size * 0.5f, Modifier.rotate(rot)) }
}

/** The moon path from अमावस्या (left) to पूर्णिमा (right); the moon glides from yesterday's place to today's. */
@Composable
private fun Sky(p: Panchang, x: PDay, lang: String, tc: Color) {
    val l1 = x.lit
    val prev = p.day(x.date.minusDays(1))
    val l0 = if (prev != null && prev.shukla == x.shukla) prev.lit else if (x.shukla) 0f else 1f
    val anim = remember(x.date) { Animatable(l0) }
    var done by remember(x.date) { mutableStateOf(false) }
    var popOn by remember(x.date) { mutableStateOf(true) }
    LaunchedEffect(x.date) { anim.animateTo(l1, tween(1500, easing = EaseOutCubic)); done = true }
    val breathe by rememberInfiniteTransition(label = "br").animateFloat(1f, 1.1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "b")
    val popA by animateFloatAsState(if (done && popOn) 1f else 0f, tween(300), label = "pop")
    val next = p.day(x.date.plusDays(1))?.tithi?.pick(lang).orEmpty()
    val en = x.tithiEndAbs
    val popText = if (en != null && en < 1440) {
        if (lang == "en") "**$next** from ${clockText(en, lang)}" else "${clockText(en, lang)} ${PTx.from.pick(lang)} **$next**"
    } else P4.allDay.pick(lang)

    BoxWithConstraints(Modifier.padding(horizontal = 12.dp).fillMaxWidth().height(150.dp)) {
        val dens = LocalDensity.current
        val wPx = with(dens) { maxWidth.toPx() }
        val hPx = with(dens) { 150.dp.toPx() }
        val sx = wPx / SKY_W
        val sy = hPx / SKY_H
        Canvas(Modifier.fillMaxSize()) {
            val path = Path()
            for (i in 0..40) {
                val o = skyPath(i / 40f)
                if (i == 0) path.moveTo(o.x * sx, o.y * sy) else path.lineTo(o.x * sx, o.y * sy)
            }
            drawPath(path, mix(tc, 0.35f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * sx, 6f * sx))))
            // The trail behind the moon.
            var l = if (x.shukla) 0f else 1f
            while (if (x.shukla) l < l1 - 0.04f else l > l1 + 0.04f) {
                val o = skyPath(l)
                drawCircle(tc.copy(alpha = 0.45f), 2.6f * sx, Offset(o.x * sx, o.y * sy))
                l += if (x.shukla) 0.06f else -0.06f
            }
            val a0 = skyPath(0f)
            val a1 = skyPath(1f)
            drawCircle(Color(0xFFE2E5F0), 7f * sx, Offset(a0.x * sx, a0.y * sy))
            drawCircle(Color(0xFFC9CEDF), 7f * sx, Offset(a0.x * sx, a0.y * sy), style = Stroke(1.5f * sx))
            drawCircle(Color(0xFFFFE7A0), 7f * sx, Offset(a1.x * sx, a1.y * sy))
            drawCircle(Color(0xFFF1C25B), 7f * sx, Offset(a1.x * sx, a1.y * sy), style = Stroke(1.5f * sx))
        }
        val a0 = skyPath(0f)
        val a1 = skyPath(1f)
        Text(P4.newM.pick(lang), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF8A93A8), modifier = Modifier.placeAt(a0.x * sx, (a0.y + 10f) * sy, 0.5f, 0f))
        Text(P4.fullM.pick(lang), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFB7791F), modifier = Modifier.placeAt(a1.x * sx, (a1.y + 26f) * sy, 0.5f, 0f))

        val m = skyPath(anim.value)
        val mx = m.x * sx
        val my = m.y * sy
        Box(Modifier.placeAt(mx, my, 0.5f, 0.5f).size(80.dp).scale(breathe).background(Brush.radialGradient(listOf(Color(0x70FFE9A8), Color.Transparent))))
        Box(Modifier.placeAt(mx, my, 0.5f, 0.5f).clickable(remember { MutableInteractionSource() }, null) { popOn = !popOn }) {
            LightMoon(anim.value, x.shukla, 52.dp)
        }
        val right = m.x < 150f
        val gap = with(dens) { 32.dp.toPx() }
        Row(
            Modifier.placeAt(if (right) mx + gap else mx - gap, my, if (right) 0f else 1f, 0.5f).alpha(popA),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (right) Tri(PNight, left = true)
            Text(
                bold(popText, PGold), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(PNight).padding(horizontal = 10.dp, vertical = 5.dp),
            )
            if (!right) Tri(PNight, left = false)
        }
    }
}

/** A small pointer of a pop-up: left, right, or down when [down]. */
@Composable
private fun Tri(c: Color, left: Boolean = false, down: Boolean = false) {
    Canvas(Modifier.size(if (down) 10.dp else 5.dp, if (down) 5.dp else 10.dp)) {
        val p = Path()
        when {
            down -> { p.moveTo(0f, 0f); p.lineTo(size.width, 0f); p.lineTo(size.width / 2, size.height) }
            left -> { p.moveTo(size.width, 0f); p.lineTo(0f, size.height / 2); p.lineTo(size.width, size.height) }
            else -> { p.moveTo(0f, 0f); p.lineTo(size.width, size.height / 2); p.lineTo(0f, size.height) }
        }
        p.close()
        drawPath(p, c)
    }
}

/** The day bar: night, the sunlit hours, the caution band, the timing markers and "now", with chips below. */
@Composable
private fun Timings(p: Panchang, x: PDay, lang: String, isToday: Boolean, nowMin: Int) {
    val tm = remember(x.date, lang) { timings(p, x, lang) }
    val cs = remember(x.date) { x.cautions() }
    var act by remember(x.date) { mutableIntStateOf(if (isToday) -1 else tm.indexOfFirst { it.k == "t" }.let { if (it >= 0) it else 0 }) }
    val pulse by rememberInfiniteTransition(label = "now").animateFloat(0f, 1f, infiniteRepeatable(tween(1800)), label = "n")
    Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp)) {
        Text((if (isToday) P4.timesT else P4.dayT).pick(lang), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = PMuted)
        Spacer(Modifier.height(44.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().height(10.dp)) {
            val dens = LocalDensity.current
            val w = with(dens) { maxWidth.toPx() }
            val px = { m: Int -> m.coerceIn(0, 1440) / 1440f * w }
            val sr = x.sunrise / 1440f
            val ss = x.sunset / 1440f
            Canvas(Modifier.fillMaxSize()) {
                val night = Color(0xFFDCD9F2)
                drawRoundRect(
                    Brush.horizontalGradient(
                        0f to night, sr to night, (sr + 0.03f) to Color(0xFFFFE9B8), 0.5f to Color(0xFFFFF5D6), (ss - 0.03f) to Color(0xFFFFE2B8), ss to night, 1f to night,
                    ),
                    cornerRadius = CornerRadius(9.dp.toPx()),
                )
                tm.filter { it.k == "c" }.forEach { c ->
                    val l = px(c.s!!)
                    val r = px(c.f!!)
                    val top = -3.dp.toPx()
                    val h = size.height + 6.dp.toPx()
                    drawRoundRect(Color(0x33F2B234), Offset(l, top), Size(r - l, h), CornerRadius(6.dp.toPx()))
                    clipRect(l, top, r, top + h) {
                        var k = l - h
                        while (k < r) {
                            drawLine(Color(0x88F2B234), Offset(k, top + h), Offset(k + h, top), 2.dp.toPx())
                            k += 4.dp.toPx()
                        }
                    }
                    drawRoundRect(Color(0x88E9A80C), Offset(l, top), Size(r - l, h), CornerRadius(6.dp.toPx()), style = Stroke(1.dp.toPx()))
                }
                tm.forEachIndexed { i, o ->
                    if (o.k == "c") return@forEachIndexed
                    val on = i == act
                    val r = 6.dp.toPx() * if (on) 1.45f else 1f
                    val ctr = Offset(px(o.m), size.height / 2)
                    drawCircle(if (on) o.c else Color.White, r, ctr)
                    drawCircle(o.c, r - 1.25.dp.toPx(), ctr, style = Stroke(2.5.dp.toPx()))
                }
                if (isToday) {
                    val ctr = Offset(px(nowMin), size.height / 2)
                    drawCircle(PSaffron.copy(alpha = 0.55f * (1 - pulse)), 5.dp.toPx() + 8.dp.toPx() * pulse, ctr)
                    drawCircle(PSaffron, 5.dp.toPx(), ctr)
                }
            }
            // Tap targets on the markers and on "now".
            tm.forEachIndexed { i, o ->
                if (o.k != "c") Box(Modifier.placeAt(px(o.m), with(dens) { 5.dp.toPx() }, 0.5f, 0.5f).size(26.dp).clip(CircleShape).clickable { act = i })
            }
            if (isToday) Box(Modifier.placeAt(px(nowMin), with(dens) { 5.dp.toPx() }, 0.5f, 0.5f).size(22.dp).clip(CircleShape).clickable { act = -1 })
            // The pop-up on the bar.
            val isNow = act == -1
            val it0 = tm.getOrNull(act)
            val m = if (isNow) nowMin else it0?.m ?: 0
            val warn = if (isNow) cs.any { m >= it.start && m <= it.end } else it0?.k == "c"
            val txt = if (isNow) "**${P4.nowL.pick(lang)} ${clockText(m, lang)}** · ${if (warn) P4.nowBh.pick(lang) else x.tithi.pick(lang)}"
            else "**${it0?.label.orEmpty()}** · ${it0?.ex.orEmpty()}"
            BarBubble(txt, if (warn) Color(0xFF9A5B00) else PNight, px(m), w, with(dens) { (-10).dp.toPx() })
        }
        Row(Modifier.padding(top = 12.dp).fillMaxWidth().hScroll(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tm.forEachIndexed { i, o ->
                val on = i == act
                Row(
                    Modifier.clip(CircleShape).background(if (on) o.c else Color.White).border(1.5.dp, if (on) o.c else mix(o.c, 0.3f), CircleShape)
                        .clickable { act = i }.padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(20.dp).clip(CircleShape).background(if (on) Color.White.copy(alpha = 0.2f) else mix(o.c, 0.15f)), contentAlignment = Alignment.Center) {
                        GlyphView(o.glyph, if (on) Color.White else o.c, 13.dp)
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(o.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else PInk2, maxLines = 1)
                }
            }
        }
    }
}

/** A dark bubble above a bar, centred on [x] but kept inside [w]; its pointer stays on [x]. */
@Composable
private fun BarBubble(text: String, bg: Color, x: Float, w: Float, bottom: Float) {
    val dens = LocalDensity.current
    val six = with(dens) { 6.dp.toPx() }
    val five = with(dens) { 5.dp.toPx() }
    var bw by remember { mutableIntStateOf(0) }
    val left = (x - bw / 2f).coerceIn(-six, maxOf(-six, w - bw + six))
    Column(
        Modifier.layout { m, _ ->
            val pl = m.measure(Constraints())
            layout(0, 0) { pl.place(left.roundToInt(), (bottom - pl.height).roundToInt()) }
        },
    ) {
        Text(
            bold(text), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1,
            modifier = Modifier.layout { m, c -> val pl = m.measure(c); bw = pl.width; layout(pl.width, pl.height) { pl.place(0, 0) } }
                .clip(RoundedCornerShape(12.dp)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
        )
        Box(Modifier.offset { IntOffset((x - left - five).roundToInt(), 0) }) { Tri(bg, down = true) }
    }
}

// ───────────────────────── the calm calendar ─────────────────────────

private fun Panchang.cats4(x: PDay): Set<String> {
    val s = mutableSetOf<String>()
    if (festsOn(x.date).isNotEmpty() || x.events.any { it.c == "fest" }) s += "fest"
    if (x.events.any { it.c == "vrat" }) s += "vrat"
    if ((x.tithiN == 15 && x.shukla) || x.tithiN == 30) s += "moon"
    return s
}

private fun monthCells(m: YearMonth): List<LocalDate> {
    val first = m.atDay(1)
    val start = first.minusDays(first.sundayIndex().toLong())
    val cells = List(42) { start.plusDays(it.toLong()) }
    return if (cells.drop(35).all { YearMonth.from(it) != m }) cells.take(35) else cells
}

@Composable
private fun Calendar(
    p: Panchang, lang: String, today: LocalDate, cm: YearMonth, flt: String, pop: LocalDate?, bells: Set<LocalDate>,
    onMonth: (YearMonth) -> Unit, onFilter: (String) -> Unit, onPop: (LocalDate) -> Unit, onBell: (LocalDate) -> Unit, onSeeDay: (LocalDate) -> Unit,
) {
    val muhOn = remember(p) { p.muhurat.flatMap { m -> m.dates.map { it to m } }.groupBy({ it.first }, { it.second }) }
    Column(
        Modifier.padding(horizontal = 12.dp).fillMaxWidth().shadow(1.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(Color.White)
            .padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Arw("‹", Color(0xFFEEF2F8)) { onMonth(cm.minusMonths(1)) }
            Text("${monthName(cm.monthValue, lang)} ${cm.year}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = PNight, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Arw("›", Color(0xFFEEF2F8)) { onMonth(cm.plusMonths(1)) }
        }
        // The lunar months inside this month: "पौष 1–14 · माघ 15–31".
        val segs = remember(cm, lang) {
            val out = mutableListOf<Triple<String, LocalDate, LocalDate>>()
            p.days.values.filter { YearMonth.from(it.date) == cm }.sortedBy { it.date }.forEach { x ->
                val n = x.month.pick(lang).short()
                if (out.isNotEmpty() && out.last().first == n) out[out.size - 1] = out.last().copy(third = x.date) else out += Triple(n, x.date, x.date)
            }
            out
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            LightMoon(0.35f, true, 12.dp)
            Spacer(Modifier.width(4.dp))
            Text(segs.joinToString("  ·  ") { "${it.first} ${it.second.dayOfMonth}–${it.third.dayOfMonth}" }, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PMuted)
        }
        Row(Modifier.fillMaxWidth().hScroll().padding(start = 2.dp, end = 2.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(Triple("all", PDeep, P4.fA), Triple("fest", PFestC, P4.fF), Triple("vrat", PVrat, P4.fV), Triple("moon", Color(0xFFC9A227), P4.fM)).forEach { (k, c, l) ->
                val on = flt == k
                Row(
                    Modifier.clip(CircleShape).background(if (on) mix(c, 0.12f) else Color.White).border(1.5.dp, if (on) c else mix(c, 0.28f), CircleShape)
                        .clickable { onFilter(k) }.padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(c))
                    Spacer(Modifier.width(5.dp))
                    Text(l.pick(lang), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (on) PNight else PInk2)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            weekShort(lang).forEachIndexed { i, w ->
                Text(w, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = if (i == 0) PSunday else PMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f), maxLines = 1)
            }
        }
        val cells = remember(cm) { monthCells(cm) }
        Column(
            Modifier.pointerInput(cm) {
                var dx = 0f
                detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = { if (abs(dx) > 60.dp.toPx()) onMonth(if (dx < 0) cm.plusMonths(1) else cm.minusMonths(1)) }) { _, d -> dx += d }
            },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            cells.chunked(7).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEachIndexed { k, d ->
                        val x = p.day(d)
                        val out = YearMonth.from(d) != cm
                        val c = x?.let { p.cats4(it) } ?: emptySet()
                        val dim = flt != "all" && flt !in c
                        DateCell(d, x, k == 0, out, c, d == today, d == pop, dim, Modifier.weight(1f)) { if (x != null && !out) onPop(d) }
                    }
                }
                val popHere = pop?.takeIf { it in row && YearMonth.from(it) == cm }
                AnimatedVisibility(popHere != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    val d = popHere ?: return@AnimatedVisibility
                    val x = p.day(d) ?: return@AnimatedVisibility
                    DayPop(x, lang, row.indexOf(d), d in bells, muhOn[d].orEmpty(), onClose = { onPop(d) }, onBell = { onBell(d) }, onSee = { onSeeDay(d) })
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Legend({ Box(Modifier.size(14.dp).clip(CircleShape).background(Color(0xFFFFE6D6))) }, P4.fF.pick(lang))
            Legend({ Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF9A6BE0))) }, P4.fV.pick(lang))
            Legend({ LightMoon(1f, true, 12.dp) }, P4.fullM.pick(lang))
            Legend({ Box(Modifier.size(14.dp).clip(CircleShape).background(PSaffron)) }, P4.lgT.pick(lang))
        }
    }
}

@Composable
private fun Legend(mark: @Composable () -> Unit, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        mark()
        Spacer(Modifier.width(5.dp))
        Text(text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = PMuted)
    }
}

@Composable
private fun DateCell(d: LocalDate, x: PDay?, sunday: Boolean, out: Boolean, c: Set<String>, isToday: Boolean, isSel: Boolean, dim: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val a by animateFloatAsState(if (out) 0.25f else if (dim) 0.2f else 1f, tween(250), label = "a")
    Box(modifier.height(46.dp).alpha(a).clickable(remember { MutableInteractionSource() }, null, onClick = onClick), contentAlignment = Alignment.Center) {
        val fest = "fest" in c
        val bg = when { isToday -> PSaffron; fest -> Color(0xFFFFE6D6); else -> Color.Transparent }
        val fg = when { isToday -> Color.White; fest -> Color(0xFFC2410C); sunday -> PSunday; else -> PInk }
        Box(
            Modifier.size(38.dp)
                .then(if (isSel) Modifier.border(2.dp, PNight, CircleShape).padding(4.dp) else Modifier)
                .then(if (isToday) Modifier.shadow(4.dp, CircleShape, spotColor = PSaffron) else Modifier)
                .clip(CircleShape).background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Text("${d.dayOfMonth}", fontSize = if (isSel) 15.sp else 17.sp, fontWeight = if (fest || isToday) FontWeight.ExtraBold else FontWeight.Bold, color = fg)
        }
        if ("vrat" in c) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).size(5.dp).clip(CircleShape).background(Color(0xFF9A6BE0)))
        if ("moon" in c && x != null) LightMoon(x.lit, x.shukla, 11.dp, Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 3.dp))
    }
}

/** The dark pop-up under a tapped date. */
@Composable
private fun DayPop(x: PDay, lang: String, col: Int, belled: Boolean, muh: List<PMuhurat>, onClose: () -> Unit, onBell: () -> Unit, onSee: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp)) {
        val cellW = maxWidth / 7
        val cx = cellW * col + cellW / 2
        val cardW = min(250f, maxWidth.value).dp
        val left = (cx - cardW / 2).coerceIn(0.dp, maxWidth - cardW)
        Column(Modifier.padding(start = left).width(cardW)) {
            Box(Modifier.padding(start = cx - left - 6.dp)) {
                Canvas(Modifier.size(12.dp, 6.dp)) {
                    val t = Path(); t.moveTo(0f, size.height); t.lineTo(size.width / 2, 0f); t.lineTo(size.width, size.height); t.close(); drawPath(t, PNight)
                }
            }
            Column(Modifier.shadow(14.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(PNight).padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LightMoon(x.lit, x.shukla, 34.dp)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${x.weekday.pick(lang)}, ${dateLabel(x.date, lang, true)}", fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.8f))
                        Text(x.tithi.pick(lang), fontFamily = TiroFamily, fontSize = 19.sp, color = Color.White, lineHeight = 23.sp)
                    }
                    Box(Modifier.align(Alignment.Top).size(22.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                        Text("✕", fontSize = 10.sp, color = Color.White)
                    }
                }
                x.events.filter { it.c in setOf("fest", "vrat", "snan", "puja", "muhurat", "caution") }.take(4).forEach { e ->
                    PopLine(catColor(e.c), if (e.c == "caution") "${e.n?.pick(lang).orEmpty()} ${cautionText(e, lang)}" else e.t.pick(lang))
                }
                if (muh.isNotEmpty()) PopLine(PMuh, "${P4.muhDay.pick(lang)}: ${muh.joinToString(", ") { it.name.pick(lang).short() }}")
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.1f)).clickable(onClick = onBell).padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlyphView(Glyph.BELL, if (belled) PGold else Color.White, 13.dp)
                        Spacer(Modifier.width(4.dp))
                        Text((if (belled) PTx.reminded else PTx.remind).pick(lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                    Text(
                        "${P4.seeDay.pick(lang)} ↑", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = PNight, textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(PGold).clickable(onClick = onSee).padding(vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PopLine(c: Color, text: String) {
    Row(Modifier.padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 12.sp, color = Color.White, lineHeight = 16.sp)
    }
}

// ───────────────────────── this month: slim cards ─────────────────────────

@Composable
private fun ThisMonth(
    p: Panchang, lang: String, today: LocalDate, cm: YearMonth, bells: Set<LocalDate>, open: LocalDate?, daily: Boolean,
    onOpen: (LocalDate) -> Unit, onBell: (LocalDate) -> Unit, onAll: (List<LocalDate>, Boolean) -> Unit, onDaily: (Boolean) -> Unit,
) {
    val from = if (cm == YearMonth.from(today)) today else cm.atDay(1)
    val items = remember(cm, today) {
        p.days.values.filter { YearMonth.from(it.date) == cm && !it.date.isBefore(from) }.sortedBy { it.date }
            .map { it to it.events.filter { e -> e.major || e.c == "snan" } }.filter { it.second.isNotEmpty() }
    }
    val allOn = items.isNotEmpty() && items.all { it.first.date in bells }
    Column(Modifier.padding(top = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.Bottom) {
            Text("${P4.thisMonth.pick(lang)} · ${monthName(cm.monthValue, lang)}", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = PNight, modifier = Modifier.weight(1f))
            Text("${items.size}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PMuted)
        }
        FlowRow(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ToggleChip(Glyph.BELL, P4.all1.pick(lang), allOn) { onAll(items.map { it.first.date }, !allOn) }
            ToggleChip(Glyph.SUN, P4.all2.pick(lang), daily) { onDaily(!daily) }
        }
        if (items.isEmpty()) Text(P4.nothingLeft.pick(lang), fontSize = 12.sp, color = PMuted, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        else LazyRow(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.first.date.toString() }) { (x, evs) ->
                EventCard(x, evs, lang, today, x.date == open, x.date in bells, { onOpen(x.date) }, { onBell(x.date) })
            }
        }
    }
}

@Composable
private fun ToggleChip(g: Glyph, text: String, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(Color.White).border(1.5.dp, PLine, CircleShape).clickable(onClick = onClick).padding(start = 11.dp, end = 5.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphView(g, if (on) PMuh else PMuted, 14.dp)
        Spacer(Modifier.width(5.dp))
        Text(text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PInk2)
        Spacer(Modifier.width(7.dp))
        val k by animateFloatAsState(if (on) 1f else 0f, tween(250), label = "tg")
        Box(Modifier.size(34.dp, 20.dp).clip(CircleShape).background(lerp(Color(0xFFD5DCE7), PMuh, k)), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.padding(start = 3.dp).offset(x = 14.dp * k).size(14.dp).shadow(1.dp, CircleShape).clip(CircleShape).background(Color.White))
        }
    }
}

@Composable
private fun EventCard(x: PDay, evs: List<PEvent>, lang: String, today: LocalDate, open: Boolean, belled: Boolean, onOpen: () -> Unit, onBell: () -> Unit) {
    val a = evArt(evs[0])
    val ec = a.c2
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.animateContentSize().width(if (open) 220.dp else 136.dp).heightIn(min = 96.dp)
            .shadow(4.dp, shape, spotColor = ec).clip(shape).background(Brush.verticalGradient(listOf(Color.White, mix(ec, 0.08f))))
            .border(1.5.dp, mix(ec, 0.3f), shape).clickable(onClick = onOpen).padding(horizontal = 10.dp, vertical = 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${x.date.dayOfMonth}", fontSize = 20.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = ec)
            Spacer(Modifier.width(6.dp))
            Text(
                "${monthName(x.date.monthValue, lang).take(if (lang == "en") 3 else 5)}\n${weekShort(lang)[x.date.sundayIndex()]}",
                fontSize = 10.sp, lineHeight = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = PMuted, modifier = Modifier.weight(1f),
            )
            GlyphView(a.glyph, ec, 18.dp)
        }
        Text(
            evs.joinToString(" · ") { it.t.pick(lang) }, fontSize = 12.sp, lineHeight = 15.6.sp, fontWeight = FontWeight.Bold, color = PInk,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp),
        )
        if (open) {
            val info = FEST_INFO[x.date]
            Column(
                Modifier.padding(top = 5.dp).fillMaxWidth().drawBehind {
                    drawLine(mix(ec, 0.3f), Offset.Zero, Offset(size.width, 0f), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
                }.padding(top = 5.dp),
            ) {
                val lines = info?.steps?.mapIndexed { k, (t, d) -> "**${k + 1}.** ${t.pick(lang)}: ${d.pick(lang)}" }
                    ?: x.events.filter { it.c != "info" }.take(3).map { e -> "• " + if (e.c == "caution") "${e.n?.pick(lang).orEmpty()} ${cautionText(e, lang)}" else e.t.pick(lang) }
                lines.forEach { Text(bold(it), fontSize = 11.sp, lineHeight = 15.4.sp, color = PInk2) }
            }
        }
        Row(Modifier.padding(top = 6.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(PTx.inDays(daysBetween(today, x.date), lang), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = PMuted, modifier = Modifier.weight(1f))
            Box(Modifier.shadow(1.dp, CircleShape)) { BellBtn(belled, 26.dp, ec, onBell, filled = true) }
        }
    }
}

// ───────────────────────── muhurat: the next good day, then a small calendar ─────────────────────────

@Composable
private fun Ceremonies(p: Panchang, lang: String, sel: String, onPick: (String) -> Unit) {
    LazyRow(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(CEREMONIES) { c ->
            val on = c.key == sel
            val lift by animateFloatAsState(if (on) -3f else 0f, tween(300), label = "lift")
            val shape = RoundedCornerShape(22.dp)
            Column(
                Modifier.width(96.dp).offset(y = lift.dp)
                    .then(if (on) Modifier.shadow(8.dp, shape, spotColor = c.c2) else Modifier)
                    .clip(shape)
                    .background(if (on) Brush.linearGradient(listOf(c.c1, c.c2)) else Brush.linearGradient(listOf(Color.White, Color.White)))
                    .then(if (on) Modifier else Modifier.border(1.5.dp, mix(c.c2, 0.25f), shape))
                    .clickable { onPick(c.key) }.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Medal(c.glyph, c.c2, 58.dp, petals = if (on) Color.White else mix(c.c2, 0.35f))
                Text(
                    p.muhurat.firstOrNull { it.key == c.key }?.name?.pick(lang)?.short() ?: c.key, fontFamily = TiroFamily, fontSize = 15.sp, lineHeight = 18.sp,
                    color = if (on) Color.White else PNight, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun MuhuratPanel(p: Panchang, lang: String, today: LocalDate, key: String, pickFeb18: Boolean, onBook: () -> Unit) {
    val ctx = LocalContext.current
    val c = CEREMONIES.first { it.key == key }
    val m = p.muhurat.firstOrNull { it.key == key }
    val mc = c.c2
    val fut = remember(key, today) { m?.dates?.filter { !it.isBefore(today) }.orEmpty() }
    var pick by remember(key) { mutableStateOf(fut.firstOrNull { pickFeb18 && it == LocalDate.of(2027, 2, 18) } ?: fut.firstOrNull()) }
    var mm by remember(key) { mutableStateOf(pick?.let { YearMonth.from(it) }) }
    Column(
        Modifier.padding(horizontal = 12.dp).fillMaxWidth().shadow(1.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(Color.White).padding(12.dp),
    ) {
        val pk = pick
        if (pk == null || m == null) {
            Text(P4.none.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            return@Column
        }
        val x = p.day(pk)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(mix(mc, 0.12f), Color.White)))
                .border(1.5.dp, mix(mc, 0.3f), RoundedCornerShape(18.dp)).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier.width(62.dp).heightIn(min = 66.dp).shadow(6.dp, RoundedCornerShape(16.dp), spotColor = mc).clip(RoundedCornerShape(16.dp)).background(mc).padding(top = 6.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("${pk.dayOfMonth}", fontSize = 28.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(monthName(pk.monthValue, lang), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(if (pk == fut.first()) P4.nextShubh.pick(lang) else m.name.pick(lang).short(), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = mc)
                Text("${x?.weekday?.pick(lang).orEmpty()}, ${dateLabel(pk, lang, true)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PNight)
                if (x != null) Text("${x.tithi.pick(lang)} · ${x.nakshatra.pick(lang)}", fontSize = 11.5.sp, color = PInk2)
                Text(
                    PTx.inDays(daysBetween(today, pk), lang), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                    modifier = Modifier.padding(top = 3.dp).clip(CircleShape).background(mc).padding(horizontal = 8.dp, vertical = 1.dp),
                )
            }
        }
        val months = fut.map { YearMonth.from(it) }.distinct()
        Row(Modifier.padding(top = 12.dp, bottom = 6.dp).fillMaxWidth().hScroll(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            months.forEach { mo ->
                val on = mo == mm
                Text(
                    monthName(mo.monthValue, lang), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else PInk2,
                    modifier = Modifier.clip(CircleShape).background(if (on) mc else Color.White).border(1.5.dp, if (on) mc else mix(mc, 0.25f), CircleShape)
                        .clickable { mm = mo }.padding(horizontal = 11.dp, vertical = 4.dp),
                )
            }
        }
        mm?.let { ym ->
            val set = m.dates.toSet()
            Row(Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                weekShort(lang).forEach { w -> Text(w.take(if (lang == "en") 2 else 3), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = PMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                monthCells(ym).chunked(7).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { d ->
                            Box(Modifier.weight(1f).height(34.dp), contentAlignment = Alignment.Center) {
                                if (YearMonth.from(d) == ym) {
                                    val ok = d in set
                                    val past = d.isBefore(today)
                                    val isPick = d == pk
                                    Box(
                                        Modifier.size(30.dp).scale(if (isPick) 1.08f else 1f).clip(CircleShape)
                                            .background(if (isPick) mc else if (ok) mix(mc, 0.16f) else Color.Transparent)
                                            .then(if (ok && !isPick) Modifier.border(1.5.dp, mix(mc, 0.45f), CircleShape) else Modifier)
                                            .then(if (ok && !past) Modifier.clickable { pick = d } else Modifier),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "${d.dayOfMonth}", fontSize = 13.5.sp, fontWeight = if (ok) FontWeight.ExtraBold else FontWeight.Bold,
                                            color = if (isPick) Color.White else if (ok) mc else Color(0xFFB5BDCB),
                                            textDecoration = if (past) TextDecoration.LineThrough else null,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(P4.tapGreen.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                P4.book.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(mc).clickable(onClick = onBook).padding(vertical = 8.dp),
            )
            Text(
                P4.share.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = PNight, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFFF1F4F9)).clickable {
                    val text = "${m.name.pick(lang).short()}: ${x?.weekday?.pick(lang).orEmpty()}, ${dateLabel(pk, lang, true)}" +
                        (x?.let { " · ${it.tithi.pick(lang)} · ${it.nakshatra.pick(lang)}" } ?: "") + "\n${PTx.src.pick(lang)}"
                    runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null)) }
                }.padding(vertical = 8.dp),
            )
        }
    }
}

// ───────────────────────── chat: Ask the Panchang (as v3) ─────────────────────────

@Composable
private fun ChatSheet(
    p: Panchang, lang: String, today: LocalDate, bells: Set<LocalDate>, onBell: (LocalDate) -> Unit, preset: List<String>,
    onClose: () -> Unit, onAskPandit: () -> Unit, onCalendar: (LocalDate) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var typing by remember { mutableIntStateOf(0) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val send: (String, Boolean) -> Unit = { raw, instant ->
        val q = raw.trim()
        if (q.isNotEmpty()) {
            chatLog += CMsg(true, q)
            input = ""
            val r = p.ask(q, today, lang, chatCtx)
            chatCtx = nextCtx(r, chatCtx, q)
            if (instant) chatLog += CMsg(false, reply = r)
            else scope.launch {
                typing++
                runCatching { list.animateScrollToItem(chatLog.size + 1) }
                delay(750)
                chatLog += CMsg(false, reply = r)
                typing--
                runCatching { list.animateScrollToItem(chatLog.size) }
            }
        }
    }
    LaunchedEffect(Unit) { if (preset.isNotEmpty() && chatLog.isEmpty()) preset.forEach { send(it, true) } }
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { send(it, false) }
    }
    val shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    Column(
        Modifier.fillMaxSize().padding(top = 28.dp).shadow(16.dp, shape).clip(shape)
            .background(Brush.verticalGradient(0f to Color(0xFFFFF6EA), 0.6f to Color(0xFFF7F1FF), 1f to Color(0xFFEEF3FF)))
            .clickable(remember { MutableInteractionSource() }, null) {}.imePadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).shadow(1.dp, CircleShape).clip(CircleShape).background(Color.White).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                GlyphView(Glyph.BACK, PNight, 16.dp)
            }
            Spacer(Modifier.width(10.dp))
            DiyaAvatar()
            Spacer(Modifier.width(10.dp))
            Column {
                Text(P4.chatT.pick(lang), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PNight)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF22C06A)))
                    Spacer(Modifier.width(4.dp))
                    Text(P4.chatS.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = PMuted)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x10000000)))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Hello(lang) { send(it, false) } }
            itemsIndexed(chatLog) { i, m ->
                if (m.me) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    Text(
                        m.text, fontSize = 13.sp, lineHeight = 19.5.sp, color = Color.White,
                        modifier = Modifier.fillMaxWidth(0.88f).wrapContentWidth(Alignment.End).clip(RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp)).background(PDeep).padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                } else m.reply?.let { r ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotCard(p, r, lang, today, bells, onBell, onCalendar, asked = m.asked, onAskPandit = { chatLog[i] = m.copy(asked = true); onAskPandit() })
                        val fu = P4.fu[r.kind].orEmpty()
                        if (fu.isNotEmpty() && i == chatLog.lastIndex) FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            fu.forEach { q ->
                                Text(
                                    q.pick(lang), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3A2F8F),
                                    modifier = Modifier.clip(CircleShape).background(Color.White).border(1.5.dp, Color(0xFFCFC6FF), CircleShape)
                                        .clickable { send(q.pick(lang), false) }.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (typing > 0) item { TypingDots() }
        }
        Row(Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).shadow(3.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Color.White).padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (input.isEmpty()) Text(P4.typeQ.pick(lang), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = PMuted, maxLines = 1)
                    BasicTextField(
                        input, { input = it }, singleLine = true,
                        textStyle = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = PInk, fontFamily = MuktaFamily),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(input, false) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Box(Modifier.size(34.dp).clip(CircleShape).background(PSaffron).clickable { send(input, false) }, contentAlignment = Alignment.Center) {
                    GlyphView(Glyph.SEND, Color.White, 16.dp, width = 2f)
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(PDeep).clickable {
                    val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (lang == "en") "en-IN" else "hi-IN")
                        .putExtra(RecognizerIntent.EXTRA_PROMPT, P4.listening.pick(lang))
                    try { speech.launch(i) } catch (_: ActivityNotFoundException) { }
                },
                contentAlignment = Alignment.Center,
            ) { GlyphView(Glyph.MIC, PGold, 18.dp) }
        }
    }
}

@Composable
private fun DiyaAvatar() {
    val f by rememberInfiniteTransition(label = "flick").animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "f")
    val flame = remember { PathParser().parsePathString("M12 3c1.9 2.5 3 4 3 6a3 3 0 0 1-6 0c0-2 1.1-3.5 3-6z").toPath() }
    val core = remember { PathParser().parsePathString("M12 7c.8 1 1.2 1.7 1.2 2.4a1.2 1.2 0 0 1-2.4 0c0-.7.4-1.4 1.2-2.4z").toPath() }
    val bowl = remember { PathParser().parsePathString("M3.5 14h17c-1 4-4.3 6-8.5 6s-7.5-2-8.5-6z").toPath() }
    Box(
        Modifier.size(46.dp).border(3.dp, Color(0x55FFD98A), CircleShape).padding(3.dp).clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF3A2F8F), PDeep))),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(26.dp)) {
            dsScale(size.minDimension / 24f, Offset.Zero) {
                drawPath(bowl, Color(0xFFE8941C))
                dsRotate(-2f + 5f * f, Offset(12f, 12f)) {
                    dsScale(1f + 0.08f * f, 1f - 0.06f * f, Offset(12f, 12f)) {
                        drawPath(flame, Color(0xFFFFC94D))
                        drawPath(core, Color(0xFFFFF3C4))
                    }
                }
            }
        }
    }
}

@Composable
private fun Hello(lang: String, onAsk: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth(0.88f).clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp))
            .background(Brush.linearGradient(listOf(PDeep, Color(0xFF3A2F8F)))).padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        Text(P4.hello.pick(lang), fontSize = 13.sp, lineHeight = 19.5.sp, color = Color.White)
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            P4.sg.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (q, g, c) ->
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.1f)).clickable { onAsk(q.pick(lang)) }.padding(horizontal = 7.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(Color(c)), contentAlignment = Alignment.Center) { GlyphView(g, Color.White, 15.dp) }
                            Spacer(Modifier.width(6.dp))
                            Text(q.pick(lang), fontSize = 11.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BotCard(
    p: Panchang, r: PReply, lang: String, today: LocalDate, bells: Set<LocalDate>, onBell: (LocalDate) -> Unit, onCalendar: (LocalDate) -> Unit,
    asked: Boolean, onAskPandit: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(0.88f).shadow(3.dp, RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp)).clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp))
            .background(Color.White).padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        if (r.kind == PKind.NONE) {
            Text(P4.notFound.pick(lang), fontSize = 13.sp, lineHeight = 19.5.sp, color = PInk)
            if (!asked) ActBtn(P4.sendP.pick(lang) + " ›", Color(0xFFE3F6F4), Color(0xFF0A6E6B), Modifier.padding(top = 8.dp).fillMaxWidth(), null, onAskPandit)
            return@Column
        }
        FlowRow(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(P4.understood.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = PMuted)
            r.tags.forEach { t ->
                Text(
                    t.text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (t.fixed) Color(0xFF0E6A38) else Color(0xFF3A2F8F),
                    modifier = Modifier.clip(CircleShape).background(if (t.fixed) Color(0xFFE3F6EA) else Color(0xFFEFEBFF)).padding(horizontal = 8.dp, vertical = 1.dp),
                )
            }
        }
        when (r.kind) {
            PKind.MUH -> {
                val name = p.muhurat.firstOrNull { it.key == r.muhKey }?.name?.pick(lang)?.short().orEmpty()
                Text(P4.muhNext(name, lang), fontSize = 13.sp, color = PInk)
                if (r.muhDates.isEmpty()) Text(P4.none.pick(lang), fontSize = 12.sp, color = PMuted, modifier = Modifier.padding(top = 6.dp))
                FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    r.muhDates.forEachIndexed { i, d ->
                        Column(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(if (i == 0) PMuh else Color(0xFFE3F6EA)).padding(horizontal = 8.dp, vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val fg = if (i == 0) Color.White else Color(0xFF0E6A38)
                            Text("${d.dayOfMonth} ${monthName(d.monthValue, lang).take(if (lang == "en") 3 else 5)}", fontSize = 11.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, color = fg)
                            Text(p.day(d)?.weekday?.pick(lang).orEmpty(), fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, color = fg.copy(alpha = 0.8f))
                        }
                    }
                }
                r.date?.let { d -> ActBtn(P4.inCal.pick(lang), Color(0xFFF1F4F9), PNight, Modifier.padding(top = 8.dp).fillMaxWidth(), Glyph.CALENDAR) { onCalendar(d) } }
            }
            PKind.CAUT -> {
                Text(bold((if (r.cautions.isNotEmpty()) "**${PTx.bhadraToday.pick(lang)}** " else "") + r.title), fontSize = 13.sp, lineHeight = 19.sp, color = PInk)
                if (r.cautions.isNotEmpty()) {
                    val now = LocalTime.now().let { it.hour * 60 + it.minute }
                    Canvas(Modifier.padding(top = 8.dp, bottom = 2.dp).fillMaxWidth().height(16.dp)) {
                        val w = size.width
                        drawRoundRect(
                            Brush.horizontalGradient(0f to Color(0xFF2B2A78), 0.3f to Color(0xFF8EC5F0), 0.65f to Color(0xFF8EC5F0), 1f to Color(0xFF2B2A78)),
                            cornerRadius = CornerRadius(8.dp.toPx()),
                        )
                        r.cautions.forEach { c ->
                            val l = maxOf(0, c.start) / 1440f * w
                            val rr = minOf(1440, c.end) / 1440f * w
                            clipRect(l, 0f, rr, size.height) {
                                var k = l - size.height
                                while (k < rr) { drawLine(Color(0xFFFFC94D), Offset(k, size.height), Offset(k + size.height, 0f), 1.5.dp.toPx()); k += 3.dp.toPx() }
                            }
                        }
                        if (r.date == today) {
                            val x = now / 1440f * w
                            drawLine(PNight, Offset(x, -3f), Offset(x, size.height + 3f), 4f)
                            drawLine(Color.White, Offset(x, -3f), Offset(x, size.height + 3f), 2f)
                        }
                    }
                    Text(P4.avoid.pick(lang), fontSize = 11.sp, color = PMuted)
                }
            }
            else -> {
                val d = r.date ?: return@Column
                val y = p.day(d)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(Color(0xFFFFF4E8), Color(0xFFFFE6D2)))).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        Modifier.width(50.dp).shadow(3.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("${d.dayOfMonth}", fontSize = 22.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = PFestC)
                        Text(monthName(d.monthValue, lang), fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = PInk2, maxLines = 1)
                    }
                    Spacer(Modifier.width(10.dp))
                    if (y != null) { LightMoon(y.lit, y.shukla, 38.dp); Spacer(Modifier.width(10.dp)) }
                    Column {
                        Text(r.title, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = PInk)
                        if (r.sub.isNotEmpty()) Text(r.sub, fontSize = 11.sp, lineHeight = 15.sp, color = PInk2)
                        Text(
                            PTx.inDays(daysBetween(today, d), lang), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                            modifier = Modifier.padding(top = 3.dp).clip(CircleShape).background(PFestC).padding(horizontal = 8.dp, vertical = 1.dp),
                        )
                    }
                }
                val on = d in bells
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActBtn((if (on) PTx.reminded else PTx.remind).pick(lang), if (on) Color(0xFFFFEFE4) else Color(0xFFF1F4F9), if (on) PFestC else PNight, Modifier.weight(1f), Glyph.BELL) { onBell(d) }
                    ActBtn(P4.inCal.pick(lang), Color(0xFFF1F4F9), PNight, Modifier.weight(1f), Glyph.CALENDAR) { onCalendar(d) }
                }
            }
        }
    }
}

@Composable
private fun ActBtn(text: String, bg: Color, fg: Color, modifier: Modifier, glyph: Glyph?, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).background(bg).clickable(onClick = onClick).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (glyph != null) { GlyphView(glyph, fg, 13.dp); Spacer(Modifier.width(4.dp)) }
        Text(text, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1)
    }
}

@Composable
private fun TypingDots() {
    val t = rememberInfiniteTransition(label = "dots")
    Row(Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White).padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (0..2).forEach { i ->
            val y by t.animateFloat(0f, 1f, infiniteRepeatable(tween(500, delayMillis = i * 150), RepeatMode.Reverse), label = "d$i")
            Box(Modifier.size(7.dp).graphicsLayer { translationY = -4.dp.toPx() * y; alpha = 0.4f + 0.6f * y }.clip(CircleShape).background(Color(0xFF8A7FD8)))
        }
    }
}

// ───────────────────────── Home strip ─────────────────────────

/** The moon in the real phase of the tithi, on a night sky (Home strip). */
@Composable
private fun Moon(x: PDay, size: Dp, modifier: Modifier = Modifier) {
    val lit = x.lit
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f * (40f / 46f)
        val c = center
        drawCircle(Color(0xFF2B2668), r, c)
        drawCircle(Color.White.copy(alpha = 0.13f), r, c, style = Stroke(1f))
        val brush = Brush.radialGradient(
            0f to Color(0xFFFFFBEA), 0.7f to Color(0xFFFFE9A8), 1f to Color(0xFFF2C86A),
            center = Offset(c.x - r * 0.2f, c.y - r * 0.3f), radius = r * 1.4f,
        )
        when {
            lit <= 0.01f -> Unit
            lit >= 0.99f -> drawCircle(brush, r, c)
            else -> {
                val wax = x.shukla
                val rx = r * abs(1 - 2 * lit)
                val s1 = if (wax) 1 else 0
                val s2 = if ((lit > 0.5f) == wax) 1 else 0
                val path = PathParser().parsePathString("M0 ${-r} A$r $r 0 0 $s1 0 $r A$rx $r 0 0 $s2 0 ${-r}Z").toPath()
                translate(c.x, c.y) { drawPath(path, brush) }
            }
        }
    }
}

/** One line on Home: "आज: चतुर्दशी · पूर्णिमा व्रत". Tapping it opens the Panchang. */
@Composable
fun PanchangStrip(onOpen: () -> Unit, modifier: Modifier = Modifier, today: LocalDate = LocalDate.now()) {
    val ctx = LocalContext.current
    val data by produceState<Panchang?>(null) { value = withContext(Dispatchers.IO) { runCatching { Panchang.get(ctx) }.getOrNull() } }
    val x = data?.day(today) ?: return
    val lang = appLanguage()
    val ev = x.events.filter { it.major }.joinToString(" · ") { it.t.pick(lang) }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(Color(0xFF2A2170), PDeep))).clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Moon(x, 26.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = PGold, fontWeight = FontWeight.Bold)) { append("${PTx.today.pick(lang)}: ") }
                append(x.tithi.pick(lang))
                if (ev.isNotEmpty()) { append(" · "); withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(ev) } }
            },
            fontSize = 13.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        Text("${PTx.title.pick(lang)} ›", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PGold)
    }
}
