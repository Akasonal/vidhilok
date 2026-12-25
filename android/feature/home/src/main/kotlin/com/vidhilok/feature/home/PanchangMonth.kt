package com.vidhilok.feature.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

/*
 * "When is it good?" of the Panchang tab (design v15): pick a kind of work, see the way to its next good
 * day, and the month calendar with its filters; and the coming festivals.
 */

/** What the calendar can light up. */
internal enum class PanFilter(val title: Localized, val test: (PanBook, PanDay) -> Boolean) {
    ALL(Localized("सब", "सभी", "All"), { _, _ -> true }),
    FEST(Localized("पाबनि", "पर्व", "Festivals"), { b, x -> b.p.festsOn(x.date).isNotEmpty() }),
    GOOD(Localized("शुभ दिन", "शुभ दिन", "Good days"), { _, x -> x.good }),
    EKADASHI(Localized("एकादशी", "एकादशी", "Ekadashi"), { _, x -> x.x.events.any { it.c == "vrat" && "एकादशी" in it.t.hi.orEmpty() } }),
    PURNIMA(Localized("पूर्णिमा", "पूर्णिमा", "Purnima"), { _, x -> x.t == 15 }),
    AMAVASYA(Localized("अमावस्या", "अमावस्या", "Amavasya"), { _, x -> x.t == 30 }),
    VIVAH(Localized("विवाह", "विवाह", "Weddings"), { b, x -> b.goodFor(PanWork.VIVAH, x.date, null) }),
    GRIHA(Localized("गृह प्रवेश", "गृह प्रवेश", "New home"), { b, x -> b.goodFor(PanWork.GRIHA, x.date, null) }),
}

/** Which days of the month are lit, by the picked work (from today on) or else the filter. */
internal fun PanUi.lit(d: PanDay): Boolean = work.let { w ->
    if (w != null) !d.date.isBefore(anchor) && book.goodFor(w, d.date, if (w == PanWork.TRAVEL) dir else null) else filter.test(book, d)
}

/** "today" or the date, for the picked day. */
internal fun PanUi.onDay(t: PanTx) = if (day == real) t("आइ", "आज", "today") else t.date(day)

// ───────────────────────── pick the work ─────────────────────────

@Composable
internal fun PanWorks(ui: PanUi, t: PanTx) {
    val verdicts = remember(ui, ui.day, ui.dir) { PanWork.entries.associateWith { ui.answer(it).v } }
    val big = panBigText()
    Column {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PanWork.entries.forEach { w ->
                val on = ui.work == w
                val v = verdicts.getValue(w)
                val name = t(PanWords.WORK.getValue(w))
                Column(
                    Modifier.width(if (big) 116.dp else 76.dp).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { ui.choose(if (on) null else w) }.padding(vertical = 6.dp)
                        .semantics(mergeDescendants = true) { selected = on; contentDescription = "$name, ${verdictWords(ui, t, v)}" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(66.dp)) {
                        Canvas(Modifier.fillMaxSize()) {
                            val r = if (on) 30.dp.toPx() else 29.dp.toPx()
                            val tone = if (on) listOf(Color(0xFFFFF3C8), Color(0xFFF0BE55), Color(0xFFB97A1C)) else listOf(Color(0xFF6A5BB0), Color(0xFF2D2768), Color(0xFF17143F))
                            drawCircle(Brush.radialGradient(0f to tone[0], .55f to tone[1], 1f to tone[2], center = center - Offset(r * .32f, r * .44f), radius = r * 1.6f), r)
                            drawCircle(if (on) Color(0xFFC48A2C) else Color(0x80E9B95A), r + (if (on) 2.dp.toPx() else 0f), style = Stroke(if (on) 2.dp.toPx() else 1.5.dp.toPx()))
                            panIcon(PanIcon.of(w), if (on) Color(0xFF4A1D0A) else Pan.moonGold, center, 30.dp.toPx(), 1.7f)
                        }
                        PanTick(v, Modifier.align(Alignment.TopEnd), Pan.paper)
                    }
                    Text(name, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = Pan.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
        ui.work?.let { PanJourney(ui, it, t) }
    }
}

/** "today is good", "not on 27 Dec". */
internal fun verdictWords(ui: PanUi, t: PanTx, v: Int): String {
    val on = ui.onDay(t)
    val today = ui.day == ui.real
    return when (v) {
        2 -> t("$on शुभ अछि", "$on शुभ है", "$on is good")
        1 -> t("$on सोचि कऽ करू", "$on सोचकर करें", "$on, with care")
        else -> t("$on नहि", "$on नहीं", if (today) "not today" else "not on $on")
    }
}

/** The way from this day's moon to the next good one. */
@Composable
private fun PanJourney(ui: PanUi, w: PanWork, t: PanTx) {
    val a = remember(ui, ui.day, ui.dir, w) { ui.answer(w) }
    val next = a.next.firstOrNull()
    val still = reducedMotion()
    PanNightCard(ui.art, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            PanTitle("${t(PanWords.WORK.getValue(w))}: ${verdictWords(ui, t, a.v)}", 20, Pan.moonlight, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                PanStop(ui, ui.x, a.v, t)
                Column(Modifier.weight(1f).padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val far = next?.let { daysBetween(ui.day, it) }
                    if (far != null) PanHop(still)
                    Text(
                        if (far == null) t("एहि पंचांगमे आगू तारीख नहि अछि", "इस पंचांग में आगे तारीख़ नहीं है", "No later date in this Panchang")
                        else t("चानक ${t.n(far)} डेग", "चाँद के ${t.n(far)} कदम", if (far == 1) "1 step of the Moon" else "$far steps of the Moon"),
                        fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Pan.moonlight, textAlign = TextAlign.Center,
                    )
                }
                next?.let { d -> ui.book.day(d)?.let { PanStop(ui, it, 2, t) } }
            }
            val stack = panBigText()
            @Composable
            fun buttons(m: Modifier) {
                PanButton(t("किएक?", "क्यों?", "Why?"), m.border(1.dp, Color(0x66FFE7AE), RoundedCornerShape(14.dp)), Color(0x24FFFDF7), Pan.moonlight) { ui.sheet = PanSheet.Answer(w) }
                if (next != null) t.date(next).let { d -> PanButton(t("$d देखू", "$d देखें", "Go to $d"), m, Color(0xFFF3CF7A), Pan.plum) { ui.go(next) } }
            }
            if (stack) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { buttons(Modifier.fillMaxWidth()) }
            else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun PanStop(ui: PanUi, x: PanDay, v: Int, t: PanTx) {
    Column(Modifier.widthIn(min = 74.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(54.dp)) {
            Canvas(Modifier.fillMaxSize()) { panMoon(ui.art, x.t, center, 24.dp.toPx()) }
            PanTick(v, Modifier.align(Alignment.BottomEnd))
        }
        Text(t.date(x.date), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Pan.moonlight, textAlign = TextAlign.Center)
    }
}

/** A light travelling along the dotted way. */
@Composable
private fun PanHop(still: Boolean) {
    val at = if (still) null else rememberInfiniteTransition(label = "hop").animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing)), label = "at")
    Canvas(Modifier.fillMaxWidth().height(46.dp)) {
        val a = Offset(4.dp.toPx(), 40.dp.toPx())
        val b = Offset(size.width - a.x, a.y)
        val top = Offset(size.width / 2, -18.dp.toPx())
        drawPath(Path().apply { moveTo(a.x, a.y); quadraticTo(top.x, top.y, b.x, b.y) }, Color(0xFFFFE7AE), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(.1f, 7.dp.toPx()))))
        val k = at?.value ?: .5f
        val c = a * ((1 - k) * (1 - k)) + top * (2 * k * (1 - k)) + b * (k * k)
        drawCircle(Color(0x4DFFE7AE), 10.dp.toPx(), c)
        drawCircle(Color(0xFFFFF3CF), 5.5.dp.toPx(), c)
    }
}

// ───────────────────────── the month ─────────────────────────

@Composable
internal fun PanChips(ui: PanUi, t: PanTx, c: Color) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        PanFilter.entries.forEach { f ->
            val on = ui.work == null && ui.filter == f
            Box(
                Modifier.heightIn(min = 48.dp).clip(CircleShape).background(if (on) c else Pan.card).then(if (on) Modifier else Modifier.border(1.dp, Pan.edge, CircleShape))
                    .clickable(role = Role.Button) { ui.filter = f; ui.work = null }.semantics { selected = on }.padding(horizontal = 15.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) { Text(t(f.title), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (on) Color.White else Pan.ink, maxLines = 1) }
        }
    }
}

@Composable
internal fun PanCalendar(ui: PanUi, t: PanTx, c: Color) {
    val m = ui.month
    val days = remember(ui, m) { (1..m.lengthOfMonth()).mapNotNull { ui.book.day(m.atDay(it)) } }
    val shown = remember(days, ui.work, ui.dir, ui.filter) { days.filter { ui.lit(it) }.map { it.date }.toSet() }
    val golden = ui.work != null && ui.work != PanWork.PUJA
    Column(Modifier.panCard().padding(top = 10.dp, bottom = 10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            PanRound(PanIcon.LEFT, t("पछिला मास", "पिछला महीना", "Previous month"), bg = Pan.cream, enabled = m > YearMonth.from(ui.p.first)) { ui.month = m.minusMonths(1) }
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) {
                PanTitle("${t.month(m.monthValue)} ${t.n(m.year)}", 20, align = TextAlign.Center)
                Text(days.map { t.lunarMonth(it) }.distinct().joinToString(" · "), fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = Pan.brown, textAlign = TextAlign.Center)
            }
            PanRound(PanIcon.RIGHT, t("अगिला मास", "अगला महीना", "Next month"), bg = Pan.cream, enabled = m < YearMonth.from(ui.p.last)) { ui.month = m.plusMonths(1) }
        }
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            weekShort(t.lang).forEach { Text(if (t.lang == "mai" && it.length > 5) "गुरु" else it, fontSize = 12.dp.fixedSp(), fontWeight = FontWeight.SemiBold, color = Pan.brown, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f).padding(bottom = 3.dp)) }
        }
        val lead = m.atDay(1).sundayIndex()
        for (row in 0 until (lead + m.lengthOfMonth() + 6) / 7) Row(Modifier.fillMaxWidth().padding(vertical = 1.5.dp)) {
            for (col in 0 until 7) {
                val n = row * 7 + col - lead + 1
                Box(Modifier.weight(1f)) {
                    if (n in 1..m.lengthOfMonth()) ui.book.day(m.atDay(n))?.let { x -> PanCell(ui, x, t, c, x.date in shown, golden) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            PanKey(Color(0xFF4B7A3E), 7, 7, t("शुभ दिन", "शुभ दिन", "Good day"))
            if (days.any { it.khar != null }) PanKey(Color(0xFFEBDDBF), 14, 11, t("खरमास", "खरमास", "Kharmas"))
        }
    }
}

@Composable
private fun PanKey(c: Color, w: Int, h: Int, s: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(w.dp, h.dp).clip(RoundedCornerShape(4.dp)).background(c))
        Text(s, fontSize = 12.5.sp, color = Pan.soft, modifier = Modifier.padding(start = 5.dp))
    }
}

@Composable
private fun PanCell(ui: PanUi, x: PanDay, t: PanTx, c: Color, lit: Boolean, golden: Boolean) {
    val on = x.date == ui.day
    val shape = RoundedCornerShape(13.dp)
    val god = remember(x) { ui.book.special(x.date).firstOrNull { it.pictured }?.god }
    val hit = lit && golden
    val say = remember(x, t, lit, golden) {
        listOfNotNull(
            t.date(x.date), t.tithiFull(x), ui.book.head(x.date)?.let { t.name(it) },
            if (x.good) t("शुभ दिन", "शुभ दिन", "good day") else null,
            if (hit) t("एहि काजक लेल शुभ", "इस काम के लिए शुभ", "good for this work") else null,
            if (x.date == ui.real) t("आइ", "आज", "today") else null,
        ).joinToString(", ")
    }
    Column(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).alpha(if (lit || on) 1f else .3f).clip(shape)
            .background(if (on) c else if (hit) Pan.hit else if (x.khar != null) Pan.khar else Color.Transparent)
            .then(if (on) Modifier else if (hit) Modifier.border(1.5.dp, Pan.gold, shape) else if (x.date == ui.real) Modifier.border(1.5.dp, c, shape) else Modifier)
            .clickable { ui.go(x.date) }.padding(top = 4.dp, bottom = 3.dp)
            .clearAndSetSemantics { contentDescription = say; selected = on; role = Role.Button; onClick { ui.go(x.date); true } },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(32.dp)) { if (god != null) panCoin(ui.art, god, center, size.width * .43f) else panMoon(ui.art, x.t, center, size.width / 2) }
        Text(t.n(x.date.dayOfMonth), fontSize = 12.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = if (on) Color.White else Pan.ink)
        if (x.good) Box(Modifier.size(5.dp).clip(CircleShape).background(if (on) Color.White else Pan.verdict[2]))
    }
}

// ───────────────────────── coming festivals ─────────────────────────

@Composable
internal fun PanFestHead(ui: PanUi, t: PanTx) {
    val first = remember(ui, ui.day) { ui.book.festsFrom(ui.day, 1).firstOrNull() }
    PanHead(t("आबयवाला पाबनि", "आने वाले पर्व", "Coming festivals"), first?.let { t.name(it.second) }?.let { t("सबसँ लग: $it", "सबसे पास: $it", "Next: $it") }, t) {
        ui.sheet = PanSheet.Share(if (first == null) PanCard.DAY else PanCard.FEST)
    }
}

/** The deity shown for a festival: its own, else the weekday's. */
internal fun festGod(d: LocalDate, s: PanSpecial) = s.god ?: PAN_VAAR[d.sundayIndex()]

@Composable
internal fun PanFests(ui: PanUi, t: PanTx, onPick: (LocalDate) -> Unit) {
    val list = remember(ui, ui.day) { ui.book.festsFrom(ui.day) }
    if (list.isEmpty()) {
        Text(t("एहि पंचांगमे आगू कोनो पाबनि नहि अछि।", "इस पंचांग में आगे कोई पर्व नहीं है।", "No later festival in this Panchang."), fontSize = 14.sp, color = Pan.soft, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
        return
    }
    val wide = if (panBigText()) 220.dp else 156.dp
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(IntrinsicSize.Min).padding(start = 12.dp, end = 12.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        list.forEach { (d, s) ->
            val god = festGod(d, s)
            Column(
                Modifier.width(wide).heightIn(min = 236.dp).fillMaxHeight().clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(0f to god.c, .32f to mix(god.c, .45f, Color(0xFFFFDFA0)), .62f to god.c, 1f to god.c))
                    .clickable(role = Role.Button) { onPick(d) }.padding(start = 10.dp, end = 10.dp, top = 13.dp, bottom = 13.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(Modifier.size(98.dp, (98 * PAN_ARCH_RATIO).dp)) { panArch(ui.art, god, 0f, 0f, size.width) }
                Box(Modifier.weight(1f).padding(vertical = 5.dp), contentAlignment = Alignment.Center) { PanTitle(t.name(s), 17, Color(0xFFFFF4DA), align = TextAlign.Center) }
                val n = daysBetween(ui.day, d)
                val away = if (n > 0) t.days(n) else if (d == ui.real) t("आइ", "आज", "today") else t("एहि दिन", "इसी दिन", "this day")
                Text("${t.date(d)} · $away", fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFFF4DA), textAlign = TextAlign.Center)
            }
        }
    }
}
