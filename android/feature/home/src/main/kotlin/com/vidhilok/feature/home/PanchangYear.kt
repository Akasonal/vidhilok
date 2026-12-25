package com.vidhilok.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * The year as one long road, and a month's calendar standing on a piece of it (design v23). Each row of
 * the road is an item of a list and draws its own piece of the curve, so a year scrolls smoothly.
 */

/** What stands along the year's road. */
internal enum class PanFilter(val title: Localized) {
    FEST(Localized("पाबनि", "पर्व", "Festivals")), VIVAH(Localized("विवाह", "विवाह", "Weddings")), GRIHA(Localized("गृह प्रवेश", "गृह प्रवेश", "New home")),
    GOOD(Localized("शुभ दिन", "शुभ दिन", "Good days")), EKADASHI(Localized("एकादशी", "एकादशी", "Ekadashi")), PURNIMA(Localized("पूर्णिमा", "पूर्णिमा", "Purnima")),
    AMAVASYA(Localized("अमावस्या", "अमावस्या", "Amavasya"));

    fun hit(book: PanBook, d: LocalDate): Boolean = when (this) {
        FEST -> book.main(d) != null
        VIVAH -> book.goodFor(PanWork.VIVAH, d)
        GRIHA -> book.goodFor(PanWork.GRIHA, d)
        GOOD -> book.day(d)?.good == true
        EKADASHI -> book.p.day(d)?.events?.any { it.c == "vrat" && "एकादशी" in it.t.hi.orEmpty() } == true
        PURNIMA -> book.day(d)?.t == 15
        AMAVASYA -> book.day(d)?.t == 30
    }
}

/** One piece of the road, [h] high on the design's field. [x] is how far its stop stands from the middle: a month's sign, Kharmas, or a day. */
internal class PanMile(val h: Float, val x: Float = 0f, val month: YearMonth? = null, val khar: LocalDate? = null, val day: LocalDate? = null, val hit: Boolean = false, val fog: LocalDate? = null, val top: Float = 0f)

/** The road through [months]; [sel] is always on it. [near] keeps only what comes from [from] on, for one month under its calendar. */
internal fun PanBook.road(months: List<YearMonth>, filter: PanFilter, sel: LocalDate?, near: Boolean = false, from: LocalDate? = null): List<PanMile> {
    val out = mutableListOf<PanMile>()
    var top = 0f
    var side = 1
    var fog: LocalDate? = null
    fun put(m: PanMile) { out += PanMile(m.h, m.x, m.month, m.khar, m.day, m.hit, m.fog, top); top += m.h }
    for (m in months) {
        if (!near) put(PanMile(96f, month = m))
        for (i in 1..m.lengthOfMonth()) {
            val d = m.atDay(i)
            val x = day(d) ?: continue
            val k = x.khar
            if (k != null && fog != k.start) { fog = k.start; put(PanMile(92f, khar = k.endInclusive, fog = k.start)) }
            val hit = filter.hit(this, d)
            if (hit && (from == null || !d.isBefore(from)) || d == sel) {
                side = -side
                put(PanMile(if (hit) (if (filter == PanFilter.FEST) 112f else 96f) else 84f, side * (if (near) 52f else 62f), day = d, hit = hit, fog = k?.start))
            }
        }
    }
    return out
}

private val GREEN = Color(0xFFA9BE6B)
private val FOG = Color(0xC8EFEDE8)

/** This row's piece of the road: the curve from the row before it and the one to the row after it. [u] is one unit of the design in pixels. */
private fun DrawScope.roadPiece(road: List<PanMile>, i: Int, u: Float, plain: Boolean) {
    val m = road[i]
    if (!plain) drawRect(Brush.verticalGradient(listOf(GREEN, Color(0xFF9DB55F)), -m.top * u, (260 - m.top) * u, TileMode.Mirror))
    val c = size.width / 2
    val here = Offset(c + m.x * u, size.height / 2)
    fun curve(a: Offset, b: Offset) = Path().apply { moveTo(a.x, a.y); ((a.y + b.y) / 2).let { cubicTo(a.x, it, b.x, it, b.x, b.y) } }
    val before = road.getOrNull(i - 1)
    val after = road.getOrNull(i + 1)
    val parts = listOf(
        curve(if (before != null) Offset(c + before.x * u, -before.h * u / 2) else Offset(c, -30 * u), here),
        curve(here, if (after != null) Offset(c + after.x * u, size.height + after.h * u / 2) else Offset(here.x, size.height + 60 * u)),
    )
    parts.forEach { drawPath(it, Color(0xFFC99C62), style = Stroke(35 * u)) }
    parts.forEach { drawPath(it, Color(0xFFF3E0BB), style = Stroke(28 * u)) }
    parts.forEach { drawPath(it, Color.White, style = Stroke(2 * u, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2 * u, 13 * u)))) }
    if (m.fog != null) {
        val soft = 46 * u
        val first = before?.fog != m.fog
        val last = after?.fog != m.fog
        val h = size.height
        drawRect(Brush.verticalGradient(0f to (if (first) Color.Transparent else FOG), (soft / h).coerceAtMost(.5f) to FOG, 1 - (soft / h).coerceAtMost(.5f) to FOG, 1f to (if (last) Color.Transparent else FOG)))
    }
}

/** One row of the road with what stands on it. */
@Composable
private fun PanMileRow(ui: PanUi, road: List<PanMile>, i: Int, t: PanTx, still: Boolean, filter: PanFilter, sel: LocalDate?, plain: Boolean = false) {
    val m = road[i]
    val grown = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    Box(Modifier.fillMaxWidth().height((m.h * grown).dp).clipToBounds().drawBehind { roadPiece(road, i, grown.dp.toPx(), plain) }) {
        when {
            m.month != null -> {
                val pop = remember { Animatable(if (still) 1f else .3f) }
                LaunchedEffect(Unit) { pop.animateTo(1f, spring(.5f, 300f)) }
                PanSign("${t.month(m.month.monthValue)} ${t.n(m.month.year)}", 25, Modifier.align(Alignment.Center).graphicsLayer { scaleX = pop.value; scaleY = pop.value })
            }
            m.khar != null -> Column(
                Modifier.align(Alignment.Center).widthIn(max = 290.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xE8FFFFFF)).padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PanTitle(t("खरमास", "खरमास", "Kharmas"), 18, align = TextAlign.Center)
                Text(t.date(m.khar).let { t("$it धरि विवाह, गृह प्रवेश नहि", "$it तक विवाह, गृह प्रवेश नहीं", "No weddings or new home till $it") }, fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = Pan.ink2, textAlign = TextAlign.Center)
            }
            m.day != null -> PanStop(ui, m, i, m.day, t, filter, m.day == sel, grown)
        }
    }
}

/** A wooden sign with a month's name. */
@Composable
private fun PanSign(s: String, size: Int, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(if (size > 20) 13.dp else 9.dp)
    PanTitle(s, size, Color(0xFFFFF1CF), modifier.shadow(5.dp, shape).clip(shape).background(Color(0xFF7A3F1B)).border(2.dp, Color(0xFFC98F4E), shape).padding(horizontal = if (size > 20) 28.dp else 20.dp, vertical = if (size > 20) 9.dp else 6.dp).semantics { heading() }, TextAlign.Center)
}

/** A day on the road: its deity or moon on the curve, its words beside it. */
@Composable
private fun BoxScope.PanStop(ui: PanUi, m: PanMile, i: Int, d: LocalDate, t: PanTx, filter: PanFilter, me: Boolean, grown: Float) {
    val book = ui.book
    val right = m.x > 0
    val n = daysBetween(ui.real, d)
    val fest = if (m.hit && (filter == PanFilter.FEST || filter == PanFilter.EKADASHI)) book.main(d) else null
    val name = fest?.let { t.name(it) } ?: if (me && !m.hit) (if (n == 0) t("अहाँ एतय छी", "आप यहाँ हैं", "You are here") else t("ई दिन", "यह दिन", "This day")) else t.date(d)
    val x = book.day(d) ?: return
    // trees, people and lamps on the empty side
    if (grown < 1.2f) Canvas(Modifier.align(if (right) Alignment.CenterStart else Alignment.CenterEnd).padding(horizontal = 6.dp).size(62.dp, 82.dp)) {
        val im = ui.art.trees; val w = im.width / 4
        drawImage(im, IntOffset(i % 4 * w, 0), IntSize(w, im.height), IntOffset.Zero, IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Medium)
    }
    Layout2(right, (m.x * grown).dp, Modifier.fillMaxSize()) {
        Row(
            Modifier.alpha(if (n < 0 && !me) .62f else 1f).clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button) { ui.pop = PanPop.Day(d) }.semantics(mergeDescendants = true) { selected = me },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val picture: @Composable () -> Unit = {
                if (fest != null) PanArch(ui.art, fest.god!!, Modifier.width(68.dp))
                else Canvas(Modifier.padding(horizontal = 3.dp).size(62.dp)) { drawCircle(Color(0xFFFFF3CF)); drawCircle(Color(0xFFC48A2C), size.width / 2 - 1.dp.toPx(), style = Stroke(2.5.dp.toPx())); panMoon(ui.art, x.t, center, 25.dp.toPx()) }
            }
            val words: @Composable () -> Unit = {
                Column(
                    Modifier.widthIn(max = if (grown > 1.2f) 190.dp else 164.dp).clip(RoundedCornerShape(15.dp)).background(if (me) Color(0xFF1F6FE5) else Pan.card).padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = if (right) Alignment.End else Alignment.Start,
                ) {
                    val side = if (right) TextAlign.End else TextAlign.Start
                    PanTitle(name, 17, if (me) Color.White else Pan.ink, align = side)
                    Text(if (fest != null) "${t.date(d)}, ${t.week(d)}" else t.weekday(d), fontSize = 13.5.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.SemiBold, color = if (me) Color.White else Pan.ink2, textAlign = side)
                    Text(t.awayFrom(ui.real, d), fontSize = 13.5.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.Bold, color = if (me) Color.White else Color(0xFFA31F3A), textAlign = side)
                }
            }
            if (right) { words(); Spacer(Modifier.width(8.dp)); picture() } else { picture(); Spacer(Modifier.width(8.dp)); words() }
        }
    }
}

/** Puts a stop so that its picture (68 wide, at its outer end) stands [x] from the middle, centred up and down. */
@Composable
private fun Layout2(right: Boolean, x: androidx.compose.ui.unit.Dp, modifier: Modifier, content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content, modifier) { l, c ->
        val half = 34.dp.roundToPx()
        val at = c.maxWidth / 2 + x.roundToPx()
        val room = if (right) at + half else c.maxWidth - at + half
        val p = l.first().measure(c.copy(minWidth = 0, minHeight = 0, maxWidth = room.coerceAtLeast(0)))
        layout(c.maxWidth, c.maxHeight) { p.place(if (right) at + half - p.width else at - half, (c.maxHeight - p.height) / 2) }
    }
}

// ───────────────────────── the month ─────────────────────────

/** The month as a board on the road, then what is still to come in it. */
@Composable
internal fun PanCalendar(ui: PanUi, t: PanTx) {
    val first = YearMonth.from(ui.p.first)
    val last = YearMonth.from(ui.p.last)
    val m = ui.month
    val road = remember(m, ui.real) { ui.book.road(listOf(m), PanFilter.FEST, null, near = true, from = ui.real) }
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.padding(horizontal = 12.dp).padding(top = 8.dp).fillMaxWidth().clip(shape).background(Pan.card).border(1.dp, Color(0xFFEDE0C8), shape)) {
        PanTitle(t("सालक कैलेंडर", "साल का कैलेंडर", "The year’s calendar"), 19, modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 6.dp).semantics { heading() })
        Row(Modifier.fillMaxWidth().background(GREEN).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            PanRound(PanIcon.LEFT, t("पछिला मास", "पिछला महीना", "Previous month"), bg = Color(0xFFFFFAF0), enabled = m > first) { ui.month = m.minusMonths(1) }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { PanSign("${t.month(m.monthValue)} ${t.n(m.year)}", 18) }
            PanRound(PanIcon.RIGHT, t("अगिला मास", "अगला महीना", "Next month"), bg = Color(0xFFFFFAF0), enabled = m < last) { ui.month = m.plusMonths(1) }
        }
        Column(Modifier.fillMaxWidth().background(GREEN)) {
            Box(Modifier.fillMaxWidth().clipToBounds().drawBehind { roadPiece(listOf(PanMile(size.height / 1.dp.toPx())), 0, 1.dp.toPx(), true) }.padding(horizontal = 12.dp).padding(top = 12.dp, bottom = 14.dp)) { PanBoard(ui, m, t) }
            CompositionLocalProvider(LocalDensity provides LocalDensity.current.let { Density(it.density, it.fontScale.coerceAtMost(1.6f)) }) {
                road.indices.forEach { PanMileRow(ui, road, it, t, true, PanFilter.FEST, ui.day, plain = true) }
            }
        }
    }
}

@Composable
private fun PanBoard(ui: PanUi, m: YearMonth, t: PanTx) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().shadow(6.dp, shape).clip(shape).background(Pan.card).border(5.dp, Color(0xFF7A3F1B), shape).padding(2.dp).border(3.dp, Color(0xFFA8703A), RoundedCornerShape(16.dp)).padding(horizontal = 6.dp, vertical = 7.dp)) {
        Row(Modifier.clearAndSetSemantics {}) { weekShort(t.lang).forEach { Text(it, fontSize = 12.dp.fixedSp(), lineHeight = 22.dp.fixedSp(), fontWeight = FontWeight.Bold, color = Pan.brown, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f)) } }
        val lead = m.atDay(1).sundayIndex()
        for (r in 0 until (lead + m.lengthOfMonth() + 6) / 7) Row(Modifier.padding(top = 2.dp)) {
            for (k in 0..6) {
                val n = r * 7 + k - lead + 1
                val x = if (n in 1..m.lengthOfMonth()) ui.book.day(m.atDay(n)) else null
                if (x == null) { Spacer(Modifier.weight(1f)); continue }
                val main = ui.book.main(x.date)
                val sel = x.date == ui.day
                val cell = RoundedCornerShape(12.dp)
                Column(
                    Modifier.weight(1f).heightIn(min = 53.dp).padding(horizontal = .5.dp).clip(cell)
                        .background(if (sel) Color(0xFF1F6FE5) else if (main != null) Pan.hit else if (x.khar != null) Color(0xFFF1ECE1) else Color.Transparent)
                        .then(if (main != null && !sel) Modifier.border(1.5.dp, Pan.gold, cell) else Modifier)
                        .clickable(role = Role.Button) { ui.pop = PanPop.Day(x.date) }
                        .clearAndSetSemantics { contentDescription = t.date(x.date) + (main?.let { ", ${t.name(it)}" } ?: ""); role = Role.Button; selected = sel; onClick { ui.pop = PanPop.Day(x.date); true } }
                        .padding(top = 4.dp, bottom = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Canvas(Modifier.size(29.dp)) { if (main != null) panCoin(ui.art, main.god!!, center, size.width / 2 * .88f) else panMoon(ui.art, x.t, center, size.width / 2) }
                    Text(t.n(n), fontSize = 13.5.dp.fixedSp(), lineHeight = 16.dp.fixedSp(), fontWeight = FontWeight.Bold, color = if (sel) Color.White else Pan.ink)
                }
            }
        }
    }
}

// ───────────────────────── the year ─────────────────────────

@Composable
internal fun PanYear(ui: PanUi, t: PanTx, still: Boolean, modifier: Modifier = Modifier) {
    val months = remember(ui.p) { generateSequence(YearMonth.from(ui.p.first)) { it.plusMonths(1) }.takeWhile { !it.isAfter(YearMonth.from(ui.p.last)) }.toList() }
    val road = remember(ui.filter, ui.day) { ui.book.road(months, ui.filter, ui.day) }
    val signs = remember(road) { months.associateWith { m -> road.indexOfFirst { it.month == m } } }
    val list = rememberLazyListState(signs[YearMonth.from(ui.day)] ?: 0)
    val scope = rememberCoroutineScope()
    val now by remember(road) { derivedStateOf { val at = list.firstVisibleItemIndex; months.lastOrNull { (signs[it] ?: 0) <= at } ?: months.first() } }
    fun to(m: YearMonth) { scope.launch { list.scrollToItem(signs[m] ?: 0) } }
    fun pick(f: PanFilter) {
        val m = now
        ui.filter = f
        scope.launch { list.scrollToItem(ui.book.road(months, f, ui.day).indexOfFirst { it.month == m }.coerceAtLeast(0)) }
    }
    val grown = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    val ending = max(90f, 640f - road.drop(signs[months.last()] ?: 0).fold(0f) { a, q -> a + q.h })
    val light = Color(0xFFFFF6DF)
    Column(modifier.fillMaxSize().background(GREEN)) {
        Column(Modifier.fillMaxWidth().drawBehind { panSkyBack(ui.art, upTo = .5f) }.windowInsetsPadding(WindowInsets.statusBars).padding(top = 8.dp)) {
            Row(Modifier.padding(start = 8.dp, end = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PanRound(PanIcon.LEFT, t("वापस", "वापस", "Back"), bg = Color(0x24FFF6DF), fg = light) { ui.year = false }
                PanTitle(t("सालक बाट", "साल का रास्ता", "The year’s road"), 24, light, Modifier.padding(start = 10.dp).semantics { heading() })
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                PanFilter.entries.forEach { f ->
                    val on = f == ui.filter
                    Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).background(if (on) Color(0xFFF3CF7A) else Pan.card).clickable(role = Role.Tab) { pick(f) }.semantics { selected = on }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        Text(t(f.title), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold, color = Pan.ink)
                    }
                }
            }
        }
        CompositionLocalProvider(LocalDensity provides LocalDensity.current.let { Density(it.density, it.fontScale.coerceAtMost(1.6f)) }) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list) {
                itemsIndexed(road, key = { i, m -> m.day?.toString() ?: m.month?.toString() ?: "k$i" }) { i, _ -> PanMileRow(ui, road, i, t, still, ui.filter, ui.day) }
                item(key = "end") {
                    Spacer(Modifier.fillMaxWidth().height((ending * grown).dp).drawBehind {
                        val u = grown * 1.dp.toPx(); val c = size.width / 2; val x = c + (road.last().x) * u
                        drawLine(Color(0xFFC99C62), Offset(x, 0f), Offset(x, size.height), 35 * u); drawLine(Color(0xFFF3E0BB), Offset(x, 0f), Offset(x, size.height), 28 * u)
                    })
                }
            }
        }
        MonthBar(months, now, t, ::to)
    }
}

@Composable
private fun MonthBar(months: List<YearMonth>, now: YearMonth, t: PanTx, onPick: (YearMonth) -> Unit) {
    val bar: LazyListState = rememberLazyListState()
    LaunchedEffect(now) { bar.scrollToItem((months.indexOf(now) - 2).coerceAtLeast(0)) }
    LazyRow(Modifier.fillMaxWidth().background(Color(0xFFFFFCF7)), state = bar, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        itemsIndexed(months) { _, m ->
            val on = m == now
            Box(Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Pan.ink else Color.Transparent).clickable(role = Role.Tab) { onPick(m) }.semantics { selected = on }.padding(horizontal = 13.dp), contentAlignment = Alignment.Center) {
                Text(t.month(m.monthValue).let { if (t.en) it.take(3) else it }, fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = if (on) Color.White else Pan.soft, maxLines = 1, overflow = TextOverflow.Clip)
            }
        }
    }
}
