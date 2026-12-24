package com.vidhilok.feature.home

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.Vidhilok
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/*
 * Panchang, design v13 (design/panchang-v13.html), on the Mithila Panchang 1434 data, top to bottom:
 *  the week; the animated mandir placard with "About today"; the five limbs with their meanings;
 *  sun and moon times; good and avoid times; filters that drive both the month calendar and the
 *  festival list; the calendar (tap a date: that day's panchang slides up); festivals by month,
 *  the next one open; shubh muhurat. "Ask the Panchang" and "send on WhatsApp" sit in the top bar.
 */

private object Row13 { const val CAL = 8; const val FEST = 11; const val MUH = 14 }

/** The Panchang tab. [today] and [nowMinutes] can be fixed for screen checks; [start] opens a part ("cal", "deck", "muhurat", "share", "ask"). */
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
    val pal = Vidhilok.palette
    Box(Modifier.fillMaxSize().background(if (pal.isDark) H.ivory else pal.ivory)) {
        val p = data ?: return@Box
        val lang = appLanguage()
        val day0 = p.clamp(today)
        val still = reducedMotion()
        val kh = remember(p) { p.kharmas() }
        val skyCache = remember(p) { HashMap<LocalDate, SkyDay>() }
        val sky: (PDay) -> SkyDay = { x -> skyCache.getOrPut(x.date) { Sky.day(p, x) } }
        val items = remember(p, lang) { festItems(p, kh, lang, sky) }
        val byDate = remember(items) { items.associateBy { it.date } }
        val months = remember(p, day0) { festMonths(p, day0) }
        val now = nowMinutes ?: remember { LocalTime.now().let { it.hour * 60 + it.minute } }

        var sel by remember { mutableStateOf<LocalDate?>(null) }
        var fl by remember { mutableStateOf("all") }
        var cm by remember { mutableStateOf(YearMonth.from(day0)) }
        var ft by remember { mutableIntStateOf(0) }
        fun nextOpen(tab: Int, f: String): LocalDate? =
            items.firstOrNull { YearMonth.from(it.date) == months.getOrNull(tab) && !it.date.isBefore(day0) && it.passes(f) }?.date
        var fx by remember { mutableStateOf(nextOpen(0, "all")) }
        var ep by remember { mutableStateOf(false) }
        val om = remember { mutableStateListOf<String>() }
        var chatOpen by remember { mutableStateOf(start == "ask") }
        var toast by remember { mutableStateOf<String?>(null) }
        var share by remember { mutableStateOf<ShareReq?>(null) }
        var bells by remember { mutableStateOf(PanchangPrefs.bells(ctx)) }
        var asked by remember { mutableStateOf(false) }
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        val toggleBell: (LocalDate) -> Unit = { d ->
            val adding = d !in bells
            bells = if (adding) bells + d else bells - d
            PanchangPrefs.setBells(ctx, bells)
            PanchangAlarms.schedule(ctx)
            if (adding && Build.VERSION.SDK_INT >= 33 && !PanchangAlarms.canNotify(ctx) && !asked) {
                asked = true
                runCatching { permission.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
        LaunchedEffect(lang) { PanchangPrefs.setLang(ctx, lang) }
        LaunchedEffect(toast) { if (toast != null) { delay(2100); toast = null } }

        val list = rememberLazyListState(
            initialFirstVisibleItemIndex = when (start) { "cal" -> Row13.CAL; "deck", "fest" -> Row13.FEST; "muhurat", "sharemu" -> Row13.MUH; else -> 0 },
        )
        val scope = rememberCoroutineScope()
        val heroLayer = rememberGraphicsLayer()

        // A tapped notification opens its day.
        val link = PanchangLink.date.value
        LaunchedEffect(link) {
            if (link != null) { sel = p.clamp(link); chatOpen = false; PanchangLink.date.value = null }
        }
        val x0 = p.day(day0)!!
        LaunchedEffect(start) { if (start == "share" || start == "sharemu") share = ShareReq.Day(x0, full = true) }
        if (chatOpen || share != null || sel != null) BackHandler { if (share != null) share = null else if (sel != null) sel = null else chatOpen = false }

        val sky0 = remember(x0) { sky(x0) }
        val kh0 = kh.on(day0)
        val about = remember(x0, lang, items) { aboutDay(p, x0, byDate[day0], kh0, lang) }

        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 26.dp)) {
            item { TopBar13(lang, onCal = { scope.launch { list.animateScrollToItem(Row13.CAL) } }, onAsk = { chatOpen = true }, onShare = { share = ShareReq.Day(x0, full = false) }) }
            item { WeekStrip(p, day0, byDate, lang) { d -> sel = d } }
            item { MandirCard(x0, about, kh0, lang, still, isToday = true, modifier = Modifier.recordInto(heroLayer)) }
            item { SecHead(P13.todayPanchang.pick(lang), P13.tapI.pick(lang)) }
            item { LimbsCard(p, x0, sky0, lang, om) { k -> if (k in om) om.remove(k) else om.add(k) } }
            item { SunMoon(x0, sky0, lang) }
            item { TimesGrid(x0, lang, now, live = day0 == today, om) { k -> if (k in om) om.remove(k) else om.add(k) } }
            item { Text(P13.hint.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = H.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 8.dp)) }
            item { SecHead(P13.calendar.pick(lang), null) }
            item {
                Filters(fl, lang) { f ->
                    fl = f
                    fx = nextOpen(ft, f)
                }
            }
            item {
                Calendar13(
                    p, day0, cm, sel, fl, byDate, kh, lang,
                    onMonth = { m -> if (p.days.keys.any { YearMonth.from(it) == m }) cm = m },
                    onPick = { d -> sel = d },
                )
            }
            item { SecHead(P13.festivals.pick(lang), null) }
            item {
                MonthTabs(months, ft, lang) { i -> ft = i; ep = false; fx = nextOpen(i, fl) }
            }
            item {
                val inM = items.filter { YearMonth.from(it.date) == months.getOrNull(ft) && it.passes(fl) }
                FestList(
                    inM, day0, fx, ep, bells, lang,
                    onEarlier = { ep = !ep },
                    onToggle = { d -> fx = if (fx == d) null else d },
                    onRemind = { d ->
                        val adding = d !in bells
                        toggleBell(d)
                        toast = if (adding) P13.reminded.pick(lang) else null
                    },
                    onBook = onOpenPujas,
                    onKatha = onOpenBook,
                )
            }
            item { SecHead(P13.muhurat.pick(lang), null) }
            item { MuhuratCard(p, day0, kh0, lang) }
        }

        AnimatedVisibility(
            toast != null, enter = fadeIn() + slideInVertically { it }, exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
        ) {
            Text(
                toast.orEmpty(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp).clip(CircleShape).background(H.ink).padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }

        DaySheet(
            sel?.let { p.day(it) }, p, byDate, sky, kh, lang,
            onClose = { sel = null },
            onShare = { x -> sel = null; share = ShareReq.Day(x, full = false) },
        )

        ShareSheet(share, lang, p, sourceOf = { heroLayer }, onClose = { share = null }, onToast = { toast = it })

        AnimatedVisibility(chatOpen, enter = slideInVertically(tween(450)) { it }, exit = slideOutVertically(tween(350)) { it }) {
            ChatSheet(
                p, lang, day0, bells, toggleBell,
                preset = if (start == "ask") listOf(P4.sg[1].first.pick(lang), P4.fu[PKind.VRAT]!![0].pick(lang), "holli kab hai") else emptyList(),
                onClose = { chatOpen = false }, onAskPandit = onAskPandit,
                onCalendar = { d ->
                    chatOpen = false; cm = YearMonth.from(d)
                    scope.launch { delay(300); list.animateScrollToItem(Row13.CAL); sel = p.clamp(d) }
                },
            )
        }
    }
}

// ───────────────────────── small parts ─────────────────────────

private fun path(d: String): Path = PathParser().parsePathString(d).toPath()

/** Line icons of design v13, in a 24 box. */
private enum class Ic(val d: String) {
    BELL("M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15zM10 20a2 2 0 0 0 4 0"),
    BOOK("M4 5h6a2 2 0 0 1 2 2v12a2 2 0 0 0-2-2H4zM20 5h-6a2 2 0 0 0-2 2v12a2 2 0 0 1 2-2h6z"),
    PUJA("M5 14h14c-1 4-4 6-7 6s-6-2-7-6zM12 4c2 2.4 2 5 0 7-2-2-2-4.6 0-7z"),
    CLOCK("M12 3.5a8.5 8.5 0 1 0 0 17a8.5 8.5 0 1 0 0-17zM12 7v5l3 2"),
    LEAF("M5 19c0-8 5-13 14-14-1 9-6 14-14 14zM5 19l7-7"),
    HAND("M8 13V6a1.5 1.5 0 0 1 3 0v5M11 11V4.5a1.5 1.5 0 0 1 3 0V11M14 11V6a1.5 1.5 0 0 1 3 0v7c0 4-3 7-6.5 7S5 17 4.5 14l-.8-3a1.4 1.4 0 0 1 2.6-1L8 13"),
    CAL("M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM4 10h16M9 3v4M15 3v4"),
    INFO("M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18zM12 11v5M12 8h.01"),
    ASK("M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11a7 7 0 0 0 14 0M12 18v3");

    val path by lazy { path(d) }
}

private val WA by lazy {
    path("M12 2a10 10 0 0 0-8.6 15.1L2 22l5-1.3A10 10 0 1 0 12 2zm5.3 14.1c-.2.6-1.3 1.2-1.8 1.2-.5.1-1 .2-3.3-.7-2.8-1.1-4.5-4-4.7-4.2-.1-.2-1.1-1.5-1.1-2.9s.7-2 1-2.3c.3-.3.6-.3.8-.3h.6c.2 0 .4 0 .6.5l.9 2.1c.1.2.1.4 0 .6l-.8 1.1c-.1.1-.3.3-.1.6.2.3.8 1.3 1.7 2.1 1.2 1 2.1 1.3 2.4 1.5.3.1.5.1.6-.1l.9-1.1c.2-.3.4-.2.7-.1l2 1c.3.1.5.2.5.3.1.1.1.6-.1 1.2z")
}

@Composable
private fun Icon13(i: Ic, color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        scale(this.size.minDimension / 24f, Offset.Zero) { drawPath(i.path, color, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    }
}

@Composable
private fun IconBox(desc: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.padding(start = 6.dp).size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, Color(0xFFEEE7DC), RoundedCornerShape(12.dp))
            .clickable(onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun TopBar13(lang: String, onCal: () -> Unit, onAsk: () -> Unit, onShare: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(PTx.title.pick(lang), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = H.ink, modifier = Modifier.weight(1f))
        Text(
            "📍 " + P13.city.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = H.soft,
            modifier = Modifier.clip(CircleShape).background(Color.White).border(1.dp, Color(0xFFEEE7DC), CircleShape).padding(horizontal = 12.dp, vertical = 7.dp),
        )
        IconBox(P13.calendarIcon.pick(lang), onCal) { Icon13(Ic.CAL, H.soft, 17.dp) }
        IconBox(P13.ask.pick(lang), onAsk) { Icon13(Ic.ASK, H.soft, 17.dp) }
        IconBox(P13.share.pick(lang), onShare) {
            Canvas(Modifier.size(17.dp)) { scale(size.minDimension / 24f, Offset.Zero) { drawPath(WA, Color(0xFF1F8A4C)) } }
        }
    }
}

@Composable
private fun WeekStrip(p: Panchang, day0: LocalDate, byDate: Map<LocalDate, FItem>, lang: String, onPick: (LocalDate) -> Unit) {
    val first = p.clamp(day0.minusDays(3)).let { if (daysBetween(it, p.last) < 6) p.last.minusDays(6) else it }
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (i in 0L until 7L) {
            val d = first.plusDays(i)
            val on = d == day0
            val shape = RoundedCornerShape(14.dp)
            Column(
                Modifier.weight(1f).clip(shape).background(if (on) H.ink else Color.White)
                    .then(if (on) Modifier else Modifier.border(1.dp, H.line, shape))
                    .clickable { onPick(d) }.padding(top = 6.dp, bottom = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(weekShort(lang)[d.sundayIndex()], fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (on) Color.White.copy(alpha = .67f) else H.muted, maxLines = 1)
                Text("${d.dayOfMonth}", fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else H.ink)
                Box(Modifier.padding(top = 1.dp).size(5.dp).clip(CircleShape).background(byDate[d]?.let { tyColor(it.ty) } ?: Color.Transparent))
            }
        }
    }
}

@Composable
private fun SecHead(title: String, small: String?) {
    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = H.ink)
        Box(Modifier.padding(horizontal = 10.dp).weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(Color(0xFFD9B26A), Color(0x00D9B26A)))))
        if (small != null) Text(small, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = H.muted, maxLines = 1)
    }
}

private fun Modifier.card13() = this.padding(horizontal = 14.dp).fillMaxWidth()
    .shadow(6.dp, RoundedCornerShape(22.dp), spotColor = Color(0x446B4A22)).clip(RoundedCornerShape(22.dp))
    .background(Color.White).border(1.dp, H.line, RoundedCornerShape(22.dp))

/** "कृष्ण द्वितीया", or just "पूर्णिमा". */
private fun PDay.tithiShort(lang: String): String {
    if (tithiN == 15 || tithiN == 30) return tithi.pick(lang)
    return "${paksha.pick(lang).short().removeSuffix("पक्ष").removeSuffix("paksha").trim()} ${tithi.pick(lang)}"
}

// ───────────────────────── the five limbs ─────────────────────────

@Composable
private fun LimbsCard(p: Panchang, x: PDay, s: SkyDay, lang: String, open: List<String>, onToggle: (String) -> Unit) {
    val next = p.day(x.date.plusDays(1))
    val tEnd = x.tithiEndAbs ?: next?.tithiEndAbs?.takeIf { next.tithiN == x.tithiN }?.plus(1440)
    val rows = listOf(
        Triple("tithi", P13.tithi to x.tithiShort(lang), tEnd?.let { tillText(it, lang) }.orEmpty()),
        Triple("nak", P13.nakshatra to x.nakshatra.pick(lang), s.nakEnd?.let { "≈ " + tillText(it, lang) }.orEmpty()),
        Triple("yog", P13.yoga to Sky.YOGA[s.yoga].pick(lang), s.yogaEnd?.let { "≈ " + tillText(it, lang) }.orEmpty()),
        Triple("kar", P13.karana to Sky.KARANA[s.karana].pick(lang), s.karanaEnd?.let { tillText(it, lang) }.orEmpty()),
        Triple("vaar", P13.vaar to x.weekday.pick(lang), ""),
    )
    Column(Modifier.card13().padding(horizontal = 14.dp, vertical = 4.dp)) {
        rows.forEachIndexed { i, (k, lv, till) ->
            val on = k in open
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(H.rule))
            Column(Modifier.fillMaxWidth().clickable { onToggle(k) }) {
                Row(Modifier.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(lv.first.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = H.muted, modifier = Modifier.width(80.dp))
                    Text(lv.second, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = H.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(till, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = H.muted, maxLines = 1)
                    Box(
                        Modifier.padding(start = 8.dp).size(18.dp).clip(CircleShape).background(if (on) H.brown else H.cream),
                        contentAlignment = Alignment.Center,
                    ) { Text("i", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (on) Color.White else H.brown) }
                }
                AnimatedVisibility(on, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    val m = if (k == "vaar") P13.vaarMean[x.date.sundayIndex()] else P13.mean.getValue(k)
                    Text(
                        m.pick(lang) + if (k == "nak" || k == "yog") "  (${P13.sky.pick(lang)})" else "",
                        fontSize = 12.sp, lineHeight = 18.sp, color = H.soft, modifier = Modifier.padding(start = 80.dp, bottom = 10.dp),
                    )
                }
            }
        }
    }
}

// ───────────────────────── sun and moon ─────────────────────────

@Composable
private fun SunMoon(x: PDay, s: SkyDay, lang: String) {
    val tiles = listOf(
        Triple(0, x.sunrise, P13.sunrise), Triple(1, x.sunset, P13.sunset),
        Triple(2, s.moonrise, P13.moonrise), Triple(3, s.moonset, P13.moonset),
    )
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tiles.forEach { (k, m, label) ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color.White).border(1.dp, H.line, RoundedCornerShape(16.dp)).padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(Modifier.size(22.dp)) { scale(size.minDimension / 24f, Offset.Zero) { drawSkyIcon(k) } }
                Text(m?.let { hm(((it % 1440) + 1440) % 1440) } ?: "—", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = H.ink)
                Text(label.pick(lang), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = H.muted, maxLines = 1)
            }
        }
    }
}

private fun DrawScope.drawSkyIcon(k: Int) {
    val gold = Color(0xFFC79A45)
    when (k) {
        0, 1 -> {
            drawLine(gold, Offset(3f, 17f), Offset(21f, 17f), 1.4f)
            drawArc(if (k == 0) Color(0xFFF6B93B) else Color(0xFFE8742B), 180f, 180f, true, Offset(7f, 12f), Size(10f, 10f))
            if (k == 0) drawLine(Color(0xFFE8742B), Offset(12f, 6f), Offset(12f, 9f), 1.6f, cap = StrokeCap.Round)
            else drawLine(Color(0xFFB0402F), Offset(12f, 11f), Offset(12f, 6f), 1.6f, cap = StrokeCap.Round)
        }
        else -> {
            val cy = if (k == 2) 11f else 13f
            drawCircle(if (k == 2) Color(0xFFEFE3C4) else Color(0xFFE5DED0), 6f, Offset(12f, cy))
            drawCircle(if (k == 2) Color(0xFFC9B37E) else Color(0xFFB9AE96), 6f, Offset(12f, cy), style = Stroke(1f))
            drawLine(gold, Offset(3f, 19f), Offset(21f, 19f), 1.4f)
        }
    }
}

// ───────────────────────── good and avoid times ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimesGrid(x: PDay, lang: String, now: Int, live: Boolean, open: List<String>, onToggle: (String) -> Unit) {
    val tiles = listOf(
        Triple("abh", P13.abhijit, x.abhijit), Triple("bra", P13.brahma, x.brahma),
        Triple("rahu", P13.rahu, x.rahu), Triple("yama", P13.yama, x.yamaganda),
    )
    Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                pair.forEach { (k, label, r) ->
                    val good = k == "abh" || k == "bra"
                    val on = k in open
                    val shape = RoundedCornerShape(16.dp)
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(shape).background(if (good) H.goodBg else H.badBg)
                            .border(1.dp, if (good) Color(0xFFD5E8D8) else Color(0xFFF1D6CF), shape)
                            .clickable { onToggle(k) }.padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        val running = live && now in r
                        Text(
                            (if (good) "✓ " else "✕ ") + label.pick(lang) + if (running) " · " + P10Now.pick(lang) else "",
                            fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = if (good) H.good else H.bad, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text("${hm(((r.first % 1440) + 1440) % 1440)} – ${hm(r.last)}", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = H.ink)
                        AnimatedVisibility(on) {
                            Text(P13.mean.getValue(k).pick(lang), fontSize = 11.sp, lineHeight = 16.sp, color = H.soft, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

private val P10Now = Localized("अखन", "अभी", "now")

// ───────────────────────── filters and calendar ─────────────────────────

private val FDOT = mapOf('f' to Color(0xFFC0392B), 'v' to Color(0xFFC79A45), 'e' to Color(0xFFC79A45), 'p' to Color(0xFFEAD9A8), 'a' to Color(0xFF3A3450), 'c' to Color(0xFF8C8FA8))

@Composable
private fun Filters(fl: String, lang: String, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        P13.filters.forEach { (k, name) ->
            val on = fl == k
            Row(
                Modifier.clip(CircleShape).background(if (on) H.ink else Color.White).then(if (on) Modifier else Modifier.border(1.dp, Color(0xFFEEE7DC), CircleShape))
                    .clickable { onPick(k) }.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (k) {
                    "all" -> Unit
                    "k" -> Box(Modifier.padding(end = 5.dp).size(14.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFD9C08A)))
                    else -> Box(
                        Modifier.padding(end = 5.dp).size(8.dp).clip(CircleShape).background(FDOT.getValue(k.first()))
                            .then(if (k == "p") Modifier.border(1.dp, Color(0xFFC9B37E), CircleShape) else Modifier),
                    )
                }
                Text(name.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (on) Color.White else H.ink2, maxLines = 1)
            }
        }
    }
}

/** The short tithi of a calendar cell: "S7", "K2" (शु७ / कृ२ in Hindi and Maithili). */
private fun PDay.cellLabel(lang: String) = (if (shukla) (if (lang == "en") "S" else "शु") else (if (lang == "en") "K" else "कृ")) + tithiN

@Composable
private fun Calendar13(
    p: Panchang, day0: LocalDate, cm: YearMonth, sel: LocalDate?, fl: String, byDate: Map<LocalDate, FItem>,
    kh: List<ClosedRange<LocalDate>>, lang: String, onMonth: (YearMonth) -> Unit, onPick: (LocalDate) -> Unit,
) {
    val first = cm.atDay(1)
    val lead = first.sundayIndex()
    val hindu = (1..cm.lengthOfMonth()).mapNotNull { p.day(cm.atDay(it))?.month?.pick(lang)?.short() }.distinct().joinToString(" · ")
    Column(Modifier.card13().padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 10.dp)) {
        Row(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundBtn("‹") { onMonth(cm.minusMonths(1)) }
            Text(
                "${monthName(cm.monthValue, if (lang == "en") "enFull" else lang)} ${cm.year}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = H.ink,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            RoundBtn("›") { onMonth(cm.plusMonths(1)) }
            Text(hindu, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = H.brown, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 6.dp))
        }
        Row(Modifier.fillMaxWidth()) {
            weekShort(lang).forEach { Text(it, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = H.muted, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f).padding(top = 2.dp, bottom = 4.dp)) }
        }
        val cells = lead + cm.lengthOfMonth()
        for (row in 0 until (cells + 6) / 7) {
            Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (col in 0 until 7) {
                    val n = row * 7 + col - lead + 1
                    Box(Modifier.weight(1f)) {
                        if (n in 1..cm.lengthOfMonth()) {
                            val d = cm.atDay(n)
                            DayCell(d, p.day(d), d == day0, d == sel, fl, byDate[d], kh.on(d) != null, lang) { if (p.day(d) != null) onPick(d) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundBtn(t: String, onClick: () -> Unit) {
    Box(Modifier.size(30.dp).clip(CircleShape).background(H.ivory).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(t, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = H.soft)
    }
}

@Composable
private fun DayCell(d: LocalDate, x: PDay?, now: Boolean, picked: Boolean, fl: String, item: FItem?, inK: Boolean, lang: String, onClick: () -> Unit) {
    val passes = item?.passes(fl) == true
    val hit = when (fl) {
        "all" -> false
        "k" -> inK
        "p" -> x?.tithiN == 15 || passes
        "a" -> x?.tithiN == 30 || passes
        else -> passes
    }
    val dim = fl != "all" && !hit
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(shape)
            .background(if (now) H.ink else if (hit) Color(0xFFFBF3E2) else Color.Transparent)
            .drawBehind {
                if (inK && fl == "k") drawRect(Color(0xFFE8D9B8).copy(alpha = .45f))
                else if (inK && fl == "all") drawRect(Color(0xFFE8D9B8), Offset(0f, size.height - 3.dp.toPx()), Size(size.width, 3.dp.toPx()))
            }
            .then(if (picked) Modifier.border(2.dp, H.gold, shape) else Modifier)
            .clickable(onClick = onClick).padding(top = 4.dp, bottom = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val numC = when { now -> Color.White; dim -> Color(0xFFC9C3CF); d.sundayIndex() == 0 -> H.bad; x == null -> H.muted; else -> H.ink }
        Text("${d.dayOfMonth}", fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = numC)
        Box(Modifier.height(12.dp).alpha(if (dim) .5f else 1f), contentAlignment = Alignment.Center) {
            when {
                x == null -> Unit
                x.tithiN == 15 -> Box(Modifier.size(10.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFFFFF8E1), Color(0xFFEAD9A8)))).border(1.dp, Color(0xFFD9C48E), CircleShape))
                x.tithiN == 30 -> Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF3A3450)).then(if (now) Modifier.border(1.dp, Color.White.copy(alpha = .6f), CircleShape) else Modifier))
                else -> Text(x.cellLabel(lang), fontSize = 9.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, color = if (now) Color.White.copy(alpha = .67f) else Color(0xFF9C95A5), maxLines = 1)
            }
        }
        Row(Modifier.padding(top = 2.dp).height(5.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (item != null && (fl == "all" || passes)) item.dots.forEach { Box(Modifier.size(5.dp).clip(CircleShape).background(tyColor(it))) }
        }
    }
}

// ───────────────────────── festivals ─────────────────────────

@Composable
private fun MonthTabs(months: List<YearMonth>, ft: Int, lang: String, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        months.forEachIndexed { i, m ->
            val on = i == ft
            Text(
                monthName(m.monthValue, lang), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = if (on) Color.White else H.soft, textAlign = TextAlign.Center, maxLines = 1,
                modifier = Modifier.weight(1f).clip(CircleShape).background(if (on) H.ink else Color.White).then(if (on) Modifier else Modifier.border(1.dp, Color(0xFFEEE7DC), CircleShape))
                    .clickable { onPick(i) }.padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun FestList(
    inM: List<FItem>, day0: LocalDate, fx: LocalDate?, ep: Boolean, bells: Set<LocalDate>, lang: String,
    onEarlier: () -> Unit, onToggle: (LocalDate) -> Unit, onRemind: (LocalDate) -> Unit, onBook: () -> Unit, onKatha: (String) -> Unit,
) {
    val past = inM.filter { it.date.isBefore(day0) }
    val rest = inM.filter { !it.date.isBefore(day0) }
    // null stands for the "Already passed" row
    val shown: List<FItem?> = (if (past.isNotEmpty()) listOf(null) else emptyList<FItem?>()) + (if (ep) past else emptyList()) + rest
    Column(Modifier.card13()) {
        shown.forEachIndexed { i, f ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(H.rule))
            if (f == null) Row(Modifier.fillMaxWidth().clickable(onClick = onEarlier).padding(horizontal = 14.dp, vertical = 11.dp)) {
                Text("${P13.passed.pick(lang)} (${past.size})", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = H.muted, modifier = Modifier.weight(1f))
                Text(if (ep) "▴" else "▾", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = H.muted)
            } else FestRow(f, day0, fx == f.date, f.date in bells, lang, onToggle, onRemind, onBook, onKatha)
        }
        if (inM.isEmpty()) Text(P13.nothing.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = H.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
}

@Composable
private fun Medallion(g: Glyph, c: Color) {
    val shape = RoundedCornerShape(topStart = 19.dp, topEnd = 19.dp, bottomStart = 9.dp, bottomEnd = 9.dp)
    Box(Modifier.size(38.dp, 46.dp).clip(shape).background(Color.White).border(1.dp, Color(0xFFE9DCC2), shape), contentAlignment = Alignment.Center) {
        GlyphView(g, c, 20.dp)
    }
}

@Composable
private fun FestRow(
    f: FItem, day0: LocalDate, open: Boolean, belled: Boolean, lang: String,
    onToggle: (LocalDate) -> Unit, onRemind: (LocalDate) -> Unit, onBook: () -> Unit, onKatha: (String) -> Unit,
) {
    val past = f.date.isBefore(day0)
    val isToday = f.date == day0
    val left = daysBetween(day0, f.date)
    val grad = with(LocalDensity.current) { 90.dp.toPx() }
    Column(
        Modifier.fillMaxWidth().alpha(if (past) .5f else 1f)
            .then(if (open) Modifier.background(Brush.verticalGradient(listOf(f.tint, Color.White), 0f, grad)) else Modifier),
    ) {
        Row(Modifier.fillMaxWidth().clickable { onToggle(f.date) }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.width(50.dp).clip(RoundedCornerShape(12.dp)).background(if (isToday) H.ink else H.ivory).padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("${f.date.dayOfMonth}", fontSize = 16.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = if (isToday) Color.White else H.ink)
                Text(
                    "${monthName(f.date.monthValue, if (lang == "en") "en" else lang).take(if (lang == "en") 3 else 4)} · ${weekShort(lang)[f.date.sundayIndex()]}",
                    fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = if (isToday) Color.White.copy(alpha = .7f) else H.muted, maxLines = 1,
                )
            }
            Spacer(Modifier.width(11.dp))
            Medallion(f.glyph, f.c)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(f.title, fontSize = 13.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = H.ink)
                Text(f.line, fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF7E7788), modifier = Modifier.padding(top = 1.dp))
            }
            if (!past) Text(
                if (isToday) P13.todayT.pick(lang) else P13.daysLeft(left, lang), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = H.brown, maxLines = 1,
                modifier = Modifier.align(Alignment.Top).padding(start = 6.dp, top = 2.dp).clip(CircleShape).background(H.cream).padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.fillMaxWidth().padding(start = 73.dp, end = 12.dp, bottom = 12.dp)) {
                (listOf(Triple(Ic.CLOCK, P13.muhuratK, f.muhurat), Triple(Ic.LEAF, P13.vratK, f.vrat), Triple(Ic.HAND, P13.todoK, f.todo)) +
                    listOfNotNull(f.mithila?.let { Triple(Ic.PUJA, P13.mithK, it) })).forEachIndexed { i, (ic, k, v) ->
                    if (i > 0) DashedRule()
                    Row(Modifier.padding(vertical = 7.dp)) {
                        Icon13(ic, H.brown, 15.dp, Modifier.padding(top = 1.dp))
                        Spacer(Modifier.width(9.dp))
                        Column {
                            Text(k.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = H.muted)
                            Text(v, fontSize = 12.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = H.ink)
                        }
                    }
                }
                Row(Modifier.padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActBtn((if (belled) P13.reminded else P13.remind).pick(lang), Ic.BELL, ink = false, on = belled) { onRemind(f.date) }
                    ActBtn(P13.bookPuja.pick(lang), Ic.PUJA, ink = true, onClick = onBook)
                    f.book?.let { b -> ActBtn(P13.katha.pick(lang), Ic.BOOK, ink = false) { onKatha(b) } }
                }
            }
        }
    }
}

@Composable
private fun RowScope.ActBtn(text: String, ic: Ic, ink: Boolean, on: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val fg = if (ink) Color.White else if (on) H.good else H.ink
    Row(
        Modifier.weight(1f).clip(shape).background(if (ink) H.ink else if (on) H.goodBg else Color.White)
            .then(if (ink) Modifier else Modifier.border(1.dp, Color(0xFFE6DDCC), shape)).clickable(onClick = onClick).padding(vertical = 9.dp, horizontal = 2.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon13(ic, fg, 14.dp)
        Spacer(Modifier.width(4.dp))
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DashedRule() {
    Canvas(Modifier.fillMaxWidth().height(1.dp)) {
        drawLine(Color(0xFFEADFCB), Offset.Zero, Offset(size.width, 0f), 1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
    }
}

// ───────────────────────── shubh muhurat ─────────────────────────

private val MUH_ORDER = listOf("विवाह", "उपनयन", "द्विरागमन", "मुण्डन", "गृहप्रवेश")

/** "18, 21, 25 Jan · 2 Feb" */
private fun datesText(ds: List<LocalDate>, lang: String) =
    ds.groupBy { YearMonth.from(it) }.entries.joinToString(" · ") { (m, l) -> l.joinToString(", ") { "${it.dayOfMonth}" } + " " + monthName(m.monthValue, lang) }

@Composable
private fun MuhuratCard(p: Panchang, day0: LocalDate, kh: ClosedRange<LocalDate>?, lang: String) {
    val ms = MUH_ORDER.mapNotNull { k -> p.muhurat.firstOrNull { it.key == k } } + p.muhurat.filter { it.key !in MUH_ORDER }
    Column(Modifier.card13().padding(horizontal = 14.dp, vertical = 12.dp)) {
        if (kh != null) {
            val till = dateLabel(kh.endInclusive, if (lang == "en") "enFull" else lang)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(H.cream).padding(horizontal = 11.dp, vertical = 9.dp)) {
                Icon13(Ic.INFO, Color(0xFF7A5418), 16.dp, Modifier.padding(top = 1.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    when (lang) {
                        "en" -> "Kharmas runs till $till, so there are no wedding or griha pravesh muhurats until then."
                        "mai" -> "खरमास $till धरि अछि, तैँ ताधरि विवाह आ गृह प्रवेशक मुहूर्त नहि।"
                        else -> "खरमास $till तक है, इसलिए तब तक विवाह और गृह प्रवेश के मुहूर्त नहीं हैं।"
                    },
                    fontSize = 12.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7A5418),
                )
            }
        }
        ms.forEach { m ->
            val ds = m.dates.filter { !it.isBefore(day0) }.sorted().take(3)
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(m.name.pick(lang).short(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = H.ink, modifier = Modifier.weight(1f))
                Text(if (ds.isEmpty()) P13.noMuh.pick(lang) else datesText(ds, lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (ds.isEmpty()) H.muted else H.good)
            }
        }
    }
}

// ───────────────────────── the day sheet ─────────────────────────

@Composable
private fun DaySheet(
    x0: PDay?, p: Panchang, byDate: Map<LocalDate, FItem>, sky: (PDay) -> SkyDay, kh: List<ClosedRange<LocalDate>>, lang: String,
    onClose: () -> Unit, onShare: (PDay) -> Unit,
) {
    var last by remember { mutableStateOf(x0) }
    if (x0 != null) last = x0
    AnimatedVisibility(x0 != null, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color(0x661C1A26)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(x0 != null, enter = slideInVertically(tween(450)) { it }, exit = slideOutVertically(tween(300)) { it }) {
            val x = last ?: return@AnimatedVisibility
            val s = remember(x) { sky(x) }
            val item = byDate[x.date]
            val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Column(
                Modifier.fillMaxWidth().shadow(20.dp, shape).clip(shape).background(Color.White)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 22.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(CircleShape).background(Color(0xFFE4DCCD)))
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.size(56.dp, 60.dp).clip(RoundedCornerShape(16.dp)).background(H.ivory), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text("${x.date.dayOfMonth}", fontSize = 22.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = H.ink)
                        Text(monthName(x.date.monthValue, lang), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = H.muted, maxLines = 1)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("${x.weekday.pick(lang)} · ${x.title(lang)}", fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = H.ink)
                        Text(
                            "${P13.nakshatra.pick(lang)} ${x.nakshatra.pick(lang)} · ${P13.yoga.pick(lang)} ${Sky.YOGA[s.yoga].pick(lang)}",
                            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = H.soft,
                        )
                    }
                }
                Row(
                    Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(item?.tint ?: H.ivory).padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    if (item != null) {
                        Medallion(item.glyph, item.c)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = H.ink)
                            Text(item.line, fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = H.ink2)
                        }
                    } else Text(P13.noFest.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = H.ink2)
                }
                val kd = kh.on(x.date)
                val grid = listOf(
                    Triple(P13.sunrise.pick(lang), clockText(x.sunrise, lang), false),
                    Triple(P13.sunset.pick(lang), clockText(x.sunset, lang), false),
                    Triple("✕ " + P13.rahu.pick(lang), "${hm(x.rahu.first)} – ${hm(x.rahu.last)}", true),
                    Triple(P13.abhijitS.pick(lang), "${hm(x.abhijit.first)} – ${hm(x.abhijit.last)}", false),
                )
                Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    grid.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { (k, v, bad) ->
                                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (bad) H.badBg else Color(0xFFF8F5EF)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(k, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = if (bad) H.bad else H.muted)
                                    Text(v, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = H.ink)
                                }
                            }
                        }
                    }
                }
                val notes = x.cautions().map { "⚠ ${it.e.n?.pick(lang)?.short().orEmpty()}: ${cautionText(it.e, lang)}" } +
                    listOfNotNull(kd?.let { "${P13.kharmas.pick(lang)}: ${P13.kharmasDay(daysBetween(it.start, x.date) + 1, daysBetween(it.start, it.endInclusive) + 1, dateLabel(it.endInclusive, lang), lang)}" })
                notes.forEach { Text(it, fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7A5418), modifier = Modifier.padding(top = 8.dp)) }
                Text(
                    P13.shareDay.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = H.brown, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(10.dp)).clickable { onShare(x) }.padding(vertical = 6.dp),
                )
            }
        }
    }
}
