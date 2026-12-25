package com.vidhilok.feature.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/* What opens over the Panchang (design v23): what to do, what to avoid, one work's answer, one date's card, sharing. */

@Composable
internal fun BoxScope.PanPops(ui: PanUi, t: PanTx, still: Boolean, book: ((LocalDate) -> Unit)?) {
    val pop = ui.pop ?: return
    val close = { ui.pop = null }
    Box(Modifier.matchParentSize().background(Color(0x802A0F05)).clickable(remember { MutableInteractionSource() }, null, onClick = close))
    val grow = remember(pop) { Animatable(if (still) 1f else .6f) }
    LaunchedEffect(pop) { grow.animateTo(1f, spring(.62f, 420f)) }
    Box(
        Modifier.align(Alignment.Center).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp, vertical = 10.dp).widthIn(max = 480.dp).fillMaxWidth()
            .graphicsLayer { scaleX = grow.value; scaleY = grow.value; alpha = ((grow.value - .6f) * 5).coerceIn(if (still) 1f else 0f, 1f) }
            .clip(RoundedCornerShape(30.dp)).background(Pan.sheet).clickable(remember { MutableInteractionSource() }, null) {}
            .semantics { paneTitle = t("पंचांग", "पंचांग", "Panchang") },
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            when (pop) {
                is PanPop.Tips -> Tips(ui, pop.good, t)
                is PanPop.Ask -> Answer(ui, pop.work, t)
                is PanPop.Day -> DayCard(ui, pop.date, t, book)
                is PanPop.Share -> Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 20.dp)) { PanShare(ui.art, ui.book, pop.date, ui.real, t) }
            }
        }
        PanRound(PanIcon.CLOSE, t("बन्द करू", "बंद करें", "Close"), Modifier.align(Alignment.TopEnd).padding(8.dp), bg = Color(0xD8FFFFFF), onClick = close)
    }
}

/** What to do, or what to avoid, with its reasons and the works it is good (or not good) for. */
@Composable
private fun Tips(ui: PanUi, good: Boolean, t: PanTx) {
    val a = remember(ui.day, t) { ui.book.advice(ui.x, t) }
    val now = ui.isToday
    Column(
        Modifier.fillMaxWidth().background(Brush.radialGradient(if (good) listOf(Color(0xFF6DB863), Pan.good) else listOf(Color(0xFFE37A5C), Pan.bad), Offset(520f, 0f), 620f)).padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(58.dp)) { drawCircle(Color(0x33FFFFFF)); panIcon(if (good) PanIcon.OK else PanIcon.NO, Color.White, center, 30.dp.toPx(), 3.2f) }
        PanTitle(
            if (good) (if (now) t("आइ की करी", "आज क्या करें", "What to do today") else t("की करी", "क्या करें", "What to do"))
            else if (now) t("आइ की नहि करी", "आज क्या न करें", "What to avoid today") else t("की नहि करी", "क्या न करें", "What to avoid"),
            24, Color.White, Modifier.padding(top = 6.dp).semantics { heading() }, TextAlign.Center,
        )
    }
    Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
        val (bg, fg) = Pan.soft3[if (good) 2 else 0]
        (if (good) a.does else a.avoids).forEachIndexed { i, q ->
            if (i > 0) Spacer(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF1E6D0)))
            Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(38.dp)) { drawCircle(bg); panIcon(q.icon, fg, center, 23.dp.toPx(), 1.9f) }
                Column(Modifier.padding(start = 12.dp)) {
                    Text(q.say, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = Pan.ink)
                    Text(q.why, fontSize = 14.sp, lineHeight = 19.sp, color = Color(0xFF5D4A3F))
                }
            }
        }
        val works = remember(ui.day, good) { PanWork.entries.map { it to ui.book.answer(it, ui.day) }.filter { (_, q) -> (q.v > 0) == good } }
        if (works.isNotEmpty()) PanTitle(if (good) t("ई काज सेहो कऽ सकैत छी", "ये काम भी कर सकते हैं", "You can also do") else t("एहि काजक अगिला शुभ दिन", "इन कामों का अगला शुभ दिन", "Next good day for these"), 18, modifier = Modifier.padding(top = 10.dp, bottom = 8.dp).semantics { heading() })
        works.chunked(if (panBigText()) 2 else 4).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                row.forEach { (w, q) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) { ui.pop = PanPop.Ask(w) }.padding(2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.size(54.dp)) { drawCircle(Pan.soft3[q.v].first); panIcon(PanIcon.of(w), Pan.soft3[q.v].second, center, 25.dp.toPx(), 1.8f) }
                        Text(t(PanWords.WORK.getValue(w)), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Pan.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                        Text(
                            when (q.v) { 2 -> t("शुभ", "शुभ", "Good"); 1 -> t("सोचि कऽ", "सोचकर", "With care"); else -> q.next.firstOrNull()?.let { t.date(it) } ?: t("नहि", "नहीं", "No") },
                            fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = Pan.say3[q.v], textAlign = TextAlign.Center,
                        )
                    }
                }
                repeat((if (panBigText()) 2 else 4) - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Can this be done on the day: a gate that opens, half opens or stays shut. */
@Composable
private fun Answer(ui: PanUi, w: PanWork, t: PanTx) {
    val a = remember(w, ui.day) { ui.book.answer(w, ui.day) }
    val on = if (ui.isToday) t("आइ", "आज", "today") else t("एहि दिन", "इस दिन", "this day")
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PanTitle("${t(PanWords.WORK.getValue(w))}, ${if (ui.isToday) on else t.date(ui.day)}", 23, modifier = Modifier.padding(horizontal = 44.dp).semantics { heading() }, align = TextAlign.Center)
        Column(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Pan.card).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(216.dp, 147.dp)) { withTransform({ scale(size.width / 220f, size.width / 220f, Offset.Zero) }) { gate(a.v) } }
            PanTitle(
                when (a.v) {
                    2 -> t("हँ, $on शुभ अछि", "हाँ, $on शुभ है", "Yes, $on is good")
                    1 -> t("चलि सकैत अछि, सोचि कऽ करू", "चल सकता है, सोचकर करें", "Possible, with care")
                    else -> t("नहि, $on नहि", "नहीं, $on नहीं", "No, not $on")
                },
                25, Pan.say3[a.v], Modifier.padding(top = 8.dp), TextAlign.Center,
            )
            Text(t.reason(w, a, ui.x), fontSize = 16.sp, lineHeight = 22.sp, color = Pan.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            if (a.hours.isNotEmpty()) Text("${t("शुभ समय", "शुभ समय", "Good time")}: ${a.hours.joinToString("\n") { t.span(it) }}", fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = Pan.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
            val next = a.next.firstOrNull()
            if (a.v < 2 && next != null) PanButton(t.date(next).let { t("अगिला शुभ दिन: $it", "अगला शुभ दिन: $it", "Next good day: $it") }, Modifier.padding(top = 14.dp).fillMaxWidth(), ui.book.godOf(ui.day).c, Color.White) { ui.pop = PanPop.Day(next) }
        }
    }
}

/** Any date, from anywhere: its event and deity, a line to do, a line to avoid, and its puja. */
@Composable
private fun DayCard(ui: PanUi, d: LocalDate, t: PanTx, book: ((LocalDate) -> Unit)?) {
    val x = ui.book.day(d) ?: return
    val a = remember(d, t) { ui.book.advice(x, t) }
    val n = daysBetween(ui.real, d)
    val light = Color(0xFFFFF6DF)
    Column(
        Modifier.fillMaxWidth().background(Brush.radialGradient(0f to lerp(Color(0xFFFFDFA0), a.god.c, .4f), .78f to a.god.c, 1f to a.god.c, center = Offset.Unspecified, radius = 560f)).padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("${t.weekday(d)}, ${t.date(d)} · ${t.awayFrom(ui.real, d)}", fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = light, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 36.dp))
        PanArch(ui.art, a.god, Modifier.padding(vertical = 8.dp).width(168.dp))
        PanTitle(a.name, 26, light, Modifier.semantics { heading() }, TextAlign.Center)
        if (ui.book.main(d) == null && t.moonDay(x) == null) Text(t.lunarDate(x), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = light, textAlign = TextAlign.Center)
    }
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 18.dp)) {
        listOf(Triple(2, t("करू", "करें", "Do"), a.does), Triple(0, t("नहि करू", "न करें", "Avoid"), a.avoids)).forEach { (v, name, list) ->
            Row(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(if (v == 2) Color(0xFFE6F2DC) else Color(0xFFFBE5DA)).semantics(mergeDescendants = true) {}.padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(28.dp)) { drawCircle(if (v == 2) Pan.good else Pan.bad); panIcon(PanIcon.VERDICT[v], Color.White, center, 15.dp.toPx(), 3.6f) }
                Text(name, fontSize = 16.5.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = Pan.say3[v], modifier = Modifier.padding(start = 11.dp, end = 6.dp))
                Text(list.inShort(), fontSize = 16.5.sp, lineHeight = 22.sp, color = Pan.ink)
            }
        }
        if (book != null && n >= 0) PanSlab(
            if (n == 0) t("आइक पूजाक अनुरोध", "आज की पूजा का अनुरोध", "Request puja for today") else t.bookPuja, Pan.book, Pan.bookFoot,
            Modifier.padding(top = 14.dp).fillMaxWidth(), 54.dp, size = 18, sub = pujaFor(a.god)?.let { pujaInfo(it) }?.let { t(it.name) },
        ) { book(d) }
    }
}

// ── the gate, on the design's 220 × 150 field ──

private fun path(d: String): Path = PathParser().parsePathString(d).toPath()
private val INSIDE by lazy { path("M62 146V66a48 44 0 0 1 96 0v80z") }
private val WAY by lazy { path("M100 146l6-42h8l6 42z") }
private val SHRINE by lazy { path("M96 104h28l-4-16-10-14-10 14z") }
private val FLAG by lazy { path("M110 74V64l9 3.5-9 3.5") }
private val OPEN_DOOR by lazy { listOf(path("M62 146V50L77 62V152Z"), path("M158 146V50L143 62V152Z")) }
private val SHUT_DOOR by lazy { listOf(path("M62 146V66a48 44 0 0 1 48 -44V146Z"), path("M158 146V66a48 44 0 0 0 -48 -44V146Z")) }
private val PILLARS by lazy { path("M40 148V44h20v104zM160 148V44h20v104z") }
private val ROOF by lazy { path("M28 46c30-6 40-34 82-34s52 28 82 34v-14C166 26 152 2 110 2S54 26 28 32z") }

private fun DrawScope.gate(v: Int) {
    if (v > 0) {
        drawPath(INSIDE, Brush.radialGradient(listOf(Color(0xFFFFF6CF), Color(0xFFF5B95A)), Offset(110f, 121f), 90f))
        drawPath(WAY, Color(0xFFD79A4A))
        drawPath(SHRINE, Color(0xFFFBF0DF)); drawPath(SHRINE, Color(0xFFC48A2C), style = Stroke(1.5f))
        drawPath(FLAG, Color(0xFFE8641B)); drawPath(FLAG, Color(0xFFB9701F), style = Stroke(1.2f))
    } else drawPath(INSIDE, Color(0xFF5A2A16))
    for (i in 0..1) {
        val open = v == 2 || v == 1 && i == 0
        val door = (if (open) OPEN_DOOR else SHUT_DOOR)[i]
        drawPath(door, Color(0xFF9B4A22)); drawPath(door, Color(0xFF6E2F12), style = Stroke(2f))
        if (!open) listOf(14 to 78, 14 to 104, 14 to 130, 34 to 56, 34 to 78, 34 to 104, 34 to 130).forEach { (a, y) -> drawCircle(Color(0xFFE9B95A), 3.2f, Offset(if (i == 0) 62f + a else 158f - a, y.toFloat())) }
    }
    if (v == 0) {
        drawLine(Color(0xFF4A1F0D), Offset(110f, 22f), Offset(110f, 146f), 2f)
        for (cx in listOf(103f, 117f)) drawCircle(Color(0xFFE9B95A), 6f, Offset(cx, 92f), style = Stroke(3f))
    }
    for (q in listOf(PILLARS, ROOF)) { drawPath(q, Color(0xFFF6E3C0)); drawPath(q, Color(0xFFC79C5C), style = Stroke(2f)) }
    for (i in 0..12) {
        val a = i / 12f
        drawCircle(if (i % 2 == 1) Color(0xFFF6A21E) else Color(0xFFE8751A), 5.5f, Offset(50 + 120 * a, 46 + 17 * sin(a * PI.toFloat() * 3).pow(2)))
    }
}
