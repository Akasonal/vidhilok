package com.vidhilok.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

/*
 * Home's compact Panchang (design home-premium-v7): the day as a bar the sun slides along, a road of
 * the next festivals, and one question a day. All of it is computed from the bundled Panchang.
 */

/** What an eighth of the daylight is good for. */
internal enum class PartKind { GOOD, HOLD, PLAIN }

internal data class DayPart(val name: Localized, val line: Localized, val kind: PartKind, val from: Int, val to: Int)

private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)

private class Chau(val name: Localized, val line: Localized, val kind: PartKind)

/** The seven choghadiyas in the order they follow each other through the day. */
private val CHAU = listOf(
    Chau(L("उद्वेग", "उद्वेग", "Udveg"), L("रोजक काज मात्र करू", "रोज़ के काम ही करें", "daily work only"), PartKind.PLAIN),
    Chau(L("चर", "चर", "Char"), L("यात्रा लेल ठीक", "यात्रा के लिए ठीक", "fine for travel"), PartKind.GOOD),
    Chau(L("लाभ", "लाभ", "Labh"), L("पढ़ाई, व्यापार लेल नीक", "पढ़ाई, व्यापार के लिए अच्छा", "good for study, trade"), PartKind.GOOD),
    Chau(L("अमृत", "अमृत", "Amrit"), L("पूजा, दान लेल उत्तम", "पूजा, दान के लिए उत्तम", "best for puja, daan"), PartKind.GOOD),
    Chau(L("काल", "काल", "Kaal"), L("नव काज रोकू", "नया काम रोकें", "hold new work"), PartKind.HOLD),
    Chau(L("शुभ", "शुभ", "Shubh"), L("पूजा, दान लेल नीक", "पूजा, दान के लिए अच्छा", "good for puja, daan"), PartKind.GOOD),
    Chau(L("रोग", "रोग", "Rog"), L("रोजक काज मात्र करू", "रोज़ के काम ही करें", "daily work only"), PartKind.PLAIN),
)

/** The first choghadiya of the day, Sunday first. */
private val FIRST = intArrayOf(0, 3, 6, 2, 5, 1, 4)
private val RAHU_LINE = L("नव काज रोकू", "नया काम रोकें", "hold new work")

/** Sunrise to sunset in eight equal parts. The part of Rahu kaal is named so, whatever its choghadiya. */
internal fun PDay.dayParts(): List<DayPart> {
    val len = (sunset - sunrise) / 8f
    val start = FIRST[date.sundayIndex()]
    val rahuFrom = rahu.first
    return List(8) { i ->
        val c = CHAU[(start + i) % 7]
        val a = (sunrise + len * i).toInt(); val b = (sunrise + len * (i + 1)).toInt()
        if (kotlin.math.abs(a - rahuFrom) <= 1) DayPart(HcTx.rahu, RAHU_LINE, PartKind.HOLD, a, b) else DayPart(c.name, c.line, c.kind, a, b)
    }
}

private object HdTx {
    val now = L("अखन", "अभी", "Now")
    val slide = L("दिनक समय", "दिन का समय", "Time of day")
    val learn = L("आइ जानू", "आज जानें", "Learn today")
    val tell = L("सीधे उत्तर बताउ", "सीधे उत्तर बताएँ", "Just tell me")
    val right = L("सही!", "सही!", "Right!")
    val again = L("ई नहि। फेर प्रयास करू।", "यह नहीं। फिर कोशिश कीजिए।", "Not that one. Try again.")
    val answer = L("उत्तर:", "उत्तर:", "Answer:")
    fun goodFrom(t: String, n: String, lang: String) = when (lang) { "en" -> "$n from $t"; else -> "$t से $n" }
}

private fun PartKind.color() = when (this) { PartKind.GOOD -> Color(0xFFDDB565); PartKind.HOLD -> Color(0xFFC4806A); PartKind.PLAIN -> Color(0xFFD8CFBF) }

@Composable
internal fun HomePanchangCard(p: Panchang, x: PDay, today: LocalDate, lang: String, onOpen: () -> Unit, onOpenDay: (LocalDate) -> Unit, onSend: () -> Unit, clock: () -> Int = { LocalTime.now().let { it.hour * 60 + it.minute } }) {
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.padding(horizontal = 14.dp).fillMaxWidth().shadow(8.dp, shape, spotColor = Color(0xFF3B1A45), ambientColor = Color(0x223B1A45)).clip(shape).background(Color.White).padding(bottom = 12.dp)) {
        Row(Modifier.clickable(onClick = onOpen).padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (x.date == today) PTx.title.pick(lang) else "${PTx.title.pick(lang)} · ${dateLabel(x.date, lang)}", fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = HC.ink)
                val tithi = x.tithi.pick(lang) + (x.tithiEndAbs?.let { " " + tillText(it, lang) } ?: "")
                Text(tithi + " · " + HcTx.nak(x.nakshatra.pick(lang), lang), fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = HC.ink3)
            }
            Text(HcTx.fullPanchang.pick(lang), fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, color = HC.gold2, modifier = Modifier.width(76.dp), textAlign = TextAlign.End)
        }
        DayBar(x, x.date == today, lang, clock)
        FestivalRoad(p, x, lang, onOpenDay)
        Question(p, today, lang)
        Row(Modifier.padding(start = 16.dp, end = 14.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(HcTx.send.pick(lang), fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = HC.ink2, modifier = Modifier.weight(1f))
            WhatsPill("WhatsApp", onSend)
        }
    }
}

/** The sun on the day's eight parts. It stands at the present time; sliding it tells about another. */
@Composable
private fun DayBar(x: PDay, isToday: Boolean, lang: String, clock: () -> Int) {
    val parts = remember(x) { x.dayParts() }
    var now by remember { mutableIntStateOf(clock()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = clock() } }
    val live = isToday && now in x.sunrise until x.sunset
    var picked by remember(x) { mutableStateOf<Int?>(null) }
    val at = picked ?: if (live) now else x.sunrise
    fun partAt(m: Int) = parts.lastOrNull { m >= it.from } ?: parts.first()
    val part = partAt(at)
    val span = (x.sunset - x.sunrise).toFloat()
    Row(Modifier.padding(start = 16.dp, end = 10.dp).heightIn(min = 36.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(part.kind.color()))
        Spacer(Modifier.width(7.dp))
        Text("${if (picked == null && live) HdTx.now.pick(lang) else hm(at)} · ${part.name.pick(lang)}", fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, color = HC.ink)
        Text(" " + part.line.pick(lang), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF5A5563), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (picked != null && live) {
            Box(Modifier.heightIn(min = 36.dp).clip(CircleShape).clickable { picked = null }.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                Text("↺ " + HdTx.now.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF80590F), modifier = Modifier.clip(CircleShape).background(Color(0xFFF8EFD9)).padding(horizontal = 10.dp, vertical = 4.dp))
            }
        } else if (part.kind != PartKind.GOOD) parts.firstOrNull { it.from > at && it.kind == PartKind.GOOD }?.let {
            Text(HdTx.goodFrom(hm(it.from), it.name.pick(lang), lang), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF80590F), modifier = Modifier.padding(end = 6.dp))
        }
    }
    Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(hm(x.sunrise), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = HC.ink2)
        val label = HdTx.slide.pick(lang); val state = "${hm(at)} ${part.name.pick(lang)}"
        Canvas(
            Modifier.weight(1f).height(48.dp).padding(horizontal = 16.dp)
                .pointerInput(x) { detectTapGestures { o -> picked = (x.sunrise + span * (o.x / size.width).coerceIn(0f, 1f)).toInt().coerceAtMost(x.sunset - 1) } }
                .pointerInput(x) { detectHorizontalDragGestures { c, _ -> c.consume(); picked = (x.sunrise + span * (c.position.x / size.width).coerceIn(0f, 1f)).toInt().coerceAtMost(x.sunset - 1) } }
                .semantics {
                    contentDescription = label; stateDescription = state
                    progressBarRangeInfo = ProgressBarRangeInfo(at.toFloat(), x.sunrise.toFloat()..x.sunset.toFloat(), 7)
                    setProgress { v -> picked = v.toInt().coerceIn(x.sunrise, x.sunset - 1); true }
                },
        ) {
            val gap = 2.dp.toPx(); val h = 7.dp.toPx(); val w = (size.width - gap * 7) / 8; val cy = size.height / 2
            parts.forEachIndexed { i, q -> drawRoundRect(q.kind.color(), Offset(i * (w + gap), cy - h / 2), Size(w, h), CornerRadius(h / 2)) }
            val c = Offset(size.width * (at - x.sunrise) / span, cy)
            drawCircle(Color(0x338A5A12), 12.dp.toPx(), c); drawCircle(Color.White, 10.dp.toPx(), c); drawCircle(Color(0xFFE9A93C), 7.dp.toPx(), c)
        }
        Text(hm(x.sunset), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = HC.ink2)
    }
}

/** The day and its next four festivals as stops on a road; a tap tells about the stop, a second tap opens its day. */
@Composable
private fun FestivalRoad(p: Panchang, x: PDay, lang: String, onOpenDay: (LocalDate) -> Unit) {
    val next = remember(p, x) { p.upcoming(x.date.plusDays(1), 4) }
    if (next.isEmpty()) return
    var sel by remember(x) { mutableIntStateOf(0) }
    val dy = floatArrayOf(9f, 0f, 11f, 0f, 9f)
    Box(Modifier.padding(horizontal = 12.dp).fillMaxWidth()) {
        val n = next.size + 1
        Canvas(Modifier.matchParentSize()) {
            val u = 1.dp.toPx(); val step = size.width / n
            val pts = List(n) { Offset(step * (it + .5f), (16 + dy[it]) * u) }
            val path = Path().apply { moveTo(pts[0].x, pts[0].y); for (i in 1 until n) { val m = (pts[i - 1].x + pts[i].x) / 2; cubicTo(m, pts[i - 1].y, m, pts[i].y, pts[i].x, pts[i].y) } }
            drawPath(path, Color(0xFFE6D3A8), style = Stroke(3 * u, cap = StrokeCap.Round))
            drawPath(path, Color(0xFFC79A45), style = Stroke(1.5f * u, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * u, 6 * u))))
        }
        Row(Modifier.fillMaxWidth()) {
            repeat(n) { i ->
                val f = if (i == 0) null else next[i - 1]
                val on = i - 1 == sel
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { if (f == null) onOpenDay(x.date) else if (on) onOpenDay(f.date) else sel = i - 1 }.semantics { selected = on }.padding(vertical = 4.dp, horizontal = 1.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.height(38.dp).padding(top = (6 + dy[i]).dp), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.size(13.dp).clip(CircleShape).background(if (on) Color(0xFFC79A45) else Color.White).border(2.5.dp, Color(0xFFC79A45), CircleShape))
                    }
                    Text(dateShort(f?.date ?: x.date, lang), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = HC.ink, maxLines = 1)
                    Text(f?.name?.pick(lang)?.short()?.substringBefore(" · ") ?: x.tithi.pick(lang), fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, color = if (on) Color(0xFF80590F) else Color(0xFF5A5563), maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }
    }
    val f = next[sel.coerceIn(next.indices)]
    Text(
        "${f.name.pick(lang).short()} · ${PTx.inDays(daysBetween(x.date, f.date), lang)} ›", fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A4553), textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().clickable { onOpenDay(f.date) }.padding(horizontal = 16.dp, vertical = 9.dp).semantics { liveRegion = LiveRegionMode.Polite },
    )
}

private fun dateShort(d: LocalDate, lang: String) = "${d.dayOfMonth} ${monthName(d.monthValue, lang).let { if (lang == "en") it.take(3) else it }}"

/** One question a day; a petal of the lotus fills for each day answered this week. The same question is on the Panchang page. */
@Composable
private fun Question(p: Panchang, today: LocalDate, lang: String) {
    val ctx = LocalContext.current
    val q = remember(p, today, lang) { p.quizFor(today, lang) } ?: return
    val answers = QuizPrefs.answered(ctx)
    var open by remember { mutableStateOf(false) }
    val mine = answers[today]
    val over = mine == q.right || mine == -1 // a wrong answer may be tried again
    val sunday = today.minusDays(today.sundayIndex().toLong())
    val done = (0..6).map { answers.containsKey(sunday.plusDays(it.toLong())) }
    val shape = RoundedCornerShape(16.dp)
    fun choose(i: Int) = QuizPrefs.answer(ctx, today, i)
    Column(Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(shape).background(Color(0xFFF7F4FC)).border(1.dp, Color(0xFFE6DFF3), shape)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { open = !open }.padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(40.dp, 30.dp)) {
                val k = size.width / 46f
                for (i in intArrayOf(0, 6, 1, 5, 2, 4, 3)) rotate((i - 3) * 25f, Offset(23 * k, 31 * k)) {
                    val petal = Path().apply { moveTo(23 * k, 31 * k); cubicTo(16 * k, 24 * k, 17 * k, 14 * k, 23 * k, 5 * k); cubicTo(29 * k, 14 * k, 30 * k, 24 * k, 23 * k, 31 * k) }
                    drawPath(petal, if (done[i]) Color(0xFFE9B9C8) else Color.White)
                    drawPath(petal, if (done[i]) Color(0xFFCF8FA5) else Color(0xFFCFC4E4), style = Stroke(1.4f * k))
                }
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text("${HdTx.learn.pick(lang)} · ${num(done.count { it }, lang)}/${num(7, lang)}", fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B5FA0))
                Text(q.question, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E2658))
            }
            Text("›", fontSize = 20.sp, color = Color(0xFF6B5FA0), modifier = Modifier.padding(start = 6.dp))
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(start = 11.dp, end = 11.dp, bottom = 11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!over) {
                    q.options.forEachIndexed { i, o ->
                        val s = RoundedCornerShape(12.dp)
                        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(s).background(if (mine == i) Color(0xFFFBE9E3) else Color.White).border(1.dp, Color(0xFFE3DCEF), s).clickable { choose(i) }.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                            Text(o, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF3A3350))
                        }
                    }
                    if (mine != null) Text(HdTx.again.pick(lang), fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8A3A22), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    Box(Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp).clip(CircleShape).clickable { choose(-1) }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        Text(HdTx.tell.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B5FA0), textDecoration = TextDecoration.Underline)
                    }
                } else {
                    Text((if (mine == q.right) HdTx.right else HdTx.answer).pick(lang) + " " + q.options[q.right], fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E2658))
                    Text(q.why, fontSize = 14.sp, lineHeight = 21.sp, color = Color(0xFF4A4553))
                }
            }
        }
    }
}
