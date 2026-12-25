package com.vidhilok.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.atan2

/*
 * The sheets that rise over the Panchang tab (design v15): what a limb is, the answer for a kind of work
 * with its wheel of directions, the daily question, the star won, and sharing.
 */

@Composable
internal fun BoxScope.PanSheets(
    ui: PanUi, t: PanTx, c: Color, still: Boolean,
    onPuja: () -> Unit, onAskPandit: () -> Unit, onDay: (LocalDate) -> Unit, onSky: () -> Unit,
) {
    // the sheet keeps its last content while it slides away
    var last by remember { mutableStateOf(ui.sheet) }
    LaunchedEffect(ui.sheet) { if (ui.sheet != null) last = ui.sheet }
    val open = ui.sheet != null
    val close = { ui.sheet = null }
    val ms = if (still) 0 else 400
    AnimatedVisibility(open, enter = fadeIn(tween(ms)), exit = fadeOut(tween(ms)), modifier = Modifier.matchParentSize()) {
        Box(Modifier.fillMaxSize().background(Color(0x802A0F05)).clickable(remember { MutableInteractionSource() }, null, onClick = close).clearAndSetSemantics {})
    }
    AnimatedVisibility(open, enter = slideInVertically(tween(ms)) { it }, exit = slideOutVertically(tween(ms)) { it }, modifier = Modifier.align(Alignment.BottomCenter)) {
        val s = ui.sheet ?: last ?: return@AnimatedVisibility
        val name = when (s) {
            is PanSheet.Learn -> t(PanWords.LIMB[s.limb].name)
            is PanSheet.Answer -> t(PanWords.WORK.getValue(s.work))
            PanSheet.Quiz, PanSheet.Won -> t("आइक प्रश्न", "आज का प्रश्न", "Today’s question")
            is PanSheet.Share -> t("पंचांग पठाउ", "पंचांग भेजें", "Share the Panchang")
        }
        Box(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().fillMaxHeight(.94f).wrapContentHeight(Alignment.Bottom)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Pan.sheet)
                .clickable(remember { MutableInteractionSource() }, null) {}.semantics { paneTitle = name },
        ) {
            key(s) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    if (s == PanSheet.Won) PanWonSheet(ui, t, c, onSky)
                    else Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 20.dp)) {
                        when (s) {
                            is PanSheet.Learn -> PanLearn(ui, s.limb, t, c, close)
                            is PanSheet.Answer -> PanAnswerSheet(ui, s.work, t, c, onPuja, onAskPandit, onDay)
                            is PanSheet.Share -> PanShareSheet(ui, s.first, t)
                            else -> PanQuizSheet(ui, t, c)
                        }
                    }
                }
                if (s == PanSheet.Won && !still) PanShower(Modifier.matchParentSize())
            }
            PanRound(PanIcon.CLOSE, t("बन्द करू", "बंद करें", "Close"), Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp), onClick = close)
        }
    }
}

@Composable
internal fun PanSheetTitle(small: String?, title: String, center: Boolean = true) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 44.dp).padding(top = 4.dp), horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start) {
        if (small != null) Text(small, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = Pan.soft, textAlign = TextAlign.Center)
        PanTitle(title, 23, modifier = Modifier.padding(top = 4.dp).semantics { heading() }, align = if (center) TextAlign.Center else TextAlign.Start)
    }
}

@Composable
internal fun PanNote(s: String, modifier: Modifier = Modifier, head: String? = null) {
    Text(
        bold(if (head != null) "**$head**\n$s" else s, Pan.ink), fontSize = 14.5.sp, lineHeight = 20.5.sp, color = Pan.ink2,
        modifier = modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(15.dp)).background(Pan.cream).padding(horizontal = 14.dp, vertical = 11.dp),
    )
}

@Composable
private fun PanSub(s: String) = PanTitle(s, 17, modifier = Modifier.padding(top = 16.dp, bottom = 7.dp).semantics { heading() })

// ───────────────────────── what a limb is ─────────────────────────

@Composable
private fun PanLearn(ui: PanUi, i: Int, t: PanTx, c: Color, close: () -> Unit) {
    val l = PanWords.LIMB[i]
    val x = ui.x
    PanSheetTitle(t(l.what), t(l.name))
    Canvas(Modifier.align1().padding(top = 14.dp).size(104.dp)) { panFace(ui.art, ui.book, x, if (i == 0) null else i, true, center, size.width / 2) }
    Text(t(l.about), fontSize = 15.5.sp, lineHeight = 23.sp, color = Pan.ink, modifier = Modifier.padding(top = 16.dp))
    val (name, what) = t.limb(x, i)
    PanNote(what, head = name)
    PanButton(t("बूझि गेलहुँ", "समझ गए", "Got it"), Modifier.padding(top = 14.dp).fillMaxWidth(), c, Color.White, close)
}

private fun Modifier.align1() = this.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally)

// ───────────────────────── the answer ─────────────────────────

@Composable
private fun PanAnswerSheet(ui: PanUi, w: PanWork, t: PanTx, c: Color, onPuja: () -> Unit, onAskPandit: () -> Unit, onDay: (LocalDate) -> Unit) {
    val x = ui.x
    val a = remember(ui.day, w, ui.dir) { ui.answer(w) }
    val on = ui.onDay(t)
    val today = ui.day == ui.real
    val enOn = if (today) "today" else "on $on"
    val puja = w == PanWork.PUJA
    val head = when {
        puja -> t("हँ, पूजा सब दिन शुभ अछि", "हाँ, पूजा हर दिन शुभ है", "Yes, every day is good for puja")
        a.v == 2 -> t("हँ, $on शुभ अछि", "हाँ, $on शुभ है", "Yes, $on is good")
        a.v == 1 -> t("$on भऽ सकैत अछि", "$on हो सकता है", "Possible $enOn")
        else -> t("$on नहि", "$on नहीं", "Not $enOn")
    }
    val next = a.next.firstOrNull()
    val sub = when {
        puja -> t(ui.book.godOf(ui.day).title).let { g -> t("$on ${g}क पूजाक दिन अछि।", "$on $g की पूजा का दिन है।", if (today) "Today, worship $g." else "On $on, worship $g.") }
        w.printed != null && a.v > 0 -> t("ई मिथिला पंचांगक छपल शुभ तारीख अछि। ठीक घड़ी (लग्न) पंडित जी कहताह।", "यह मिथिला पंचांग की छपी शुभ तारीख़ है। सही घड़ी (लग्न) पंडितजी बताते हैं।", "A printed date in the Mithila Panchang. Panditji fixes the exact hour (lagna).")
        a.v > 0 -> t("नीचाँ देल समयमे करू।", "नीचे दिए समय में करें।", "Choose one of the hours below.")
        next != null -> {
            val n = daysBetween(ui.day, next)
            t("अगिला शुभ दिन: ${t.date(next)}, ${t.days(n)} बाद", "अगला शुभ दिन: ${t.date(next)}, ${t.days(n)} बाद", "Next good day: ${t.date(next)}, in ${t.days(n)}")
        }
        else -> t("एहि पंचांगमे आगू तारीख नहि अछि।", "इस पंचांग में आगे तारीख़ नहीं है।", "No later date in this Panchang.")
    }
    Row(Modifier.fillMaxWidth().padding(end = 48.dp).heightIn(min = 78.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(78.dp)) { panSeal(a.v, center, size.width / 2) }
        Column(Modifier.padding(start = 14.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Text(t(PanWords.WORK.getValue(w)), fontSize = 14.5.sp, lineHeight = 19.sp, color = Pan.ink2)
            PanTitle(head, 23)
            Text(sub, fontSize = 14.5.sp, lineHeight = 19.5.sp, color = Pan.ink2, modifier = Modifier.padding(top = 2.dp))
        }
    }
    if (w == PanWork.TRAVEL) PanWheel(ui, x, t)
    if (a.why.isNotEmpty()) {
        PanSub(t("किएक?", "क्यों?", "Why?"))
        a.why.forEach { y ->
            val (v, s) = t.why(y, x)
            Row(Modifier.padding(vertical = 4.dp)) {
                Box(Modifier.padding(top = 6.dp).size(9.dp).clip(CircleShape).background(Pan.verdict[v]))
                Text(s, fontSize = 14.5.sp, lineHeight = 20.sp, color = Pan.ink, modifier = Modifier.padding(start = 9.dp))
            }
        }
    }
    if (a.hours.isNotEmpty()) {
        PanSub(t("शुभ समय", "शुभ समय", "Good hours"))
        if (!puja) {
            Canvas(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFEFE0C6))) {
                val k = size.width / (x.ss - x.sr)
                a.hours.forEach { drawRect(Color(0xFF6E9A58), Offset((it.a - x.sr) * k, 0f), Size(it.len * k, size.height)) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${t(PTx.sunrise)} ${t.clock(x.sr)}", fontSize = 12.5.sp, lineHeight = 16.sp, color = Pan.soft, modifier = Modifier.weight(1f))
                Text("${t(PTx.sunset)} ${t.clock(x.ss)}", fontSize = 12.5.sp, lineHeight = 16.sp, color = Pan.soft, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            }
        }
        val names = listOf(t(PanWords.HOUR.getValue(PanHour.BRAHMA).first), t("भोरक पूजा", "सुबह की पूजा", "Morning puja"), t(PanWords.AARTI))
        a.hours.forEachIndexed { i, s -> Text(t.span(s) + if (puja) " · ${names[i]}" else "", fontSize = 14.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, color = Pan.ink, modifier = Modifier.padding(top = 2.dp)) }
    }
    if (a.next.isNotEmpty()) {
        PanSub(if (puja) t("रुद्राभिषेकक शुभ दिन", "रुद्राभिषेक के शुभ दिन", "Good days for Rudrabhishek") else t("अगिला शुभ दिन", "अगले शुभ दिन", "Next good days"))
        a.next.chunked(if (panBigText()) 2 else 4).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 7.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { d ->
                    Column(
                        Modifier.weight(1f).heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).border(1.dp, Pan.edge, RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) { onDay(d) }.padding(horizontal = 2.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PanTitle(t.n(d.dayOfMonth), 21, c)
                        Text("${monthName(d.monthValue, t.lang)}\n${t.week(d)}", fontSize = 12.5.sp, lineHeight = 15.sp, color = Pan.ink, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
    PanButton(if (puja) t("पंडित जीसँ पूजा बुक करू", "पंडितजी से पूजा बुक करें", "Book a puja") else t("पंडित जीसँ पक्का करू", "पंडितजी से पक्का करें", "Confirm with Panditji"), Modifier.padding(top = 14.dp).fillMaxWidth(), c, Color.White, if (puja) onPuja else onAskPandit)
    Text(
        if (puja || w.printed != null) t("स्रोत: मिथिला पंचांग १४३४ क छपल तारीख आ तिथि।", "स्रोत: मिथिला पंचांग १४३४ की छपी तारीख़ें और तिथियाँ।", "Source: dates and tithis printed in the Mithila Panchang 1434.")
        else t("स्रोत: मिथिला पंचांग १४३४। राहु काल आ योग सामान्य परम्परासँ।", "स्रोत: मिथिला पंचांग १४३४। राहु काल और योग सामान्य परंपरा से।", "Source: Mithila Panchang 1434. Rahu kaal and yoga follow general tradition."),
        fontSize = 12.5.sp, lineHeight = 17.5.sp, color = Pan.brown, modifier = Modifier.padding(top = 12.dp),
    )
}

/** Clockwise from the top. */
private val WHEEL = listOf(PanDir.N, PanDir.E, PanDir.S, PanDir.W)

/** The wheel of directions: tap where you are going. The barred direction (Dishashool) is tinted red. */
@Composable
private fun PanWheel(ui: PanUi, x: PanDay, t: PanTx) {
    val tm = rememberTextMeasurer()
    @Composable
    fun wheel() = Box(Modifier.size(168.dp)) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(ui) {
                detectTapGestures { o ->
                    val a = atan2(o.x - size.width / 2f, size.height / 2f - o.y) * 180f / PI.toFloat()
                    ui.dir = WHEEL[Math.floorMod(((a + 45f) / 90f).let { kotlin.math.floor(it).toInt() }, 4)]
                }
            },
        ) {
            val k = size.width / 150f
            withTransform({ translate(center.x, center.y); scale(k, k, Offset.Zero) }) {
                drawCircle(Color(0xFFFFFDF7), 72f, Offset.Zero)
                drawCircle(Pan.gold, 72f, Offset.Zero, style = Stroke(3f))
                WHEEL.forEachIndexed { i, d ->
                    val fill = if (x.dik == d) Color(0xFFF3CDB9) else if (ui.dir == d) Color(0xFFCFE0BE) else Pan.cream
                    drawArc(fill, i * 90f - 135f, 90f, true, Offset(-66.5f, -66.5f), Size(133f, 133f))
                    drawArc(Color(0xFFFFFDF7), i * 90f - 135f, 90f, true, Offset(-66.5f, -66.5f), Size(133f, 133f), style = Stroke(3f))
                }
                drawCircle(Color(0xFFA9702F), 15f, Offset.Zero)
                ui.dir?.let { d ->
                    withTransform({ rotate(WHEEL.indexOf(d) * 90f, Offset.Zero) }) {
                        drawPath(Path().apply { moveTo(0f, -28f); lineTo(7f, -3f); lineTo(-7f, -3f); close() }, Color(0xFF97391F))
                    }
                }
                drawCircle(Pan.moonlight, 5f, Offset.Zero)
            }
            WHEEL.forEachIndexed { i, d ->
                val at = listOf(Offset(0f, -45f), Offset(43f, 0f), Offset(0f, 45f), Offset(-43f, 0f))[i]
                panText(tm, t.dir(d), center.x + at.x * k, center.y + (at.y + 5) * k, 14f * k, Pan.ink, max = 44f * k)
            }
        }
        WHEEL.forEachIndexed { i, d ->
            val barred = if (x.dik == d) ", " + t("दिशाशूल", "दिशाशूल", "Dishashool") else ""
            Box(Modifier.align(listOf(Alignment.TopCenter, Alignment.CenterEnd, Alignment.BottomCenter, Alignment.CenterStart)[i]).size(56.dp).panNode(t.dir(d) + barred, ui.dir == d) { ui.dir = d })
        }
    }
    @Composable
    fun words(m: Modifier) = Text(
        ui.dir?.let { d -> t("अहाँ ${t.dir(d)} जा रहल छी।", "आप ${t.dir(d)} जा रहे हैं।", "You are going ${t.dir(d).lowercase()}.") }
            ?: t("अहाँ कोन दिशामे जा रहल छी? दिशाकेँ छुऊ।", "आप किस दिशा में जा रहे हैं? दिशा को छुएँ।", "Which way are you going? Tap a direction."),
        fontSize = 14.5.sp, lineHeight = 20.5.sp, color = Pan.ink, modifier = m.semantics { liveRegion = LiveRegionMode.Polite },
    )
    if (panBigText()) Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) { wheel(); words(Modifier.padding(top = 8.dp)) }
    else Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { wheel(); words(Modifier.weight(1f).padding(start = 14.dp)) }
}

// ───────────────────────── one question a day ─────────────────────────

@Composable
private fun PanQuizSheet(ui: PanUi, t: PanTx, c: Color) {
    val ctx = LocalContext.current
    val q = remember(ui, t) { ui.p.panQuiz(ui.real, t.lang) } ?: return
    val x = ui.book.day(ui.real) ?: return
    val got = QuizPrefs.answered(ctx)[ui.real]
    val told = got == -1
    val won = got == q.quiz.right
    PanSheetTitle(t("आइक तारा: ${t.nak(x)}", "आज का तारा: ${t.nak(x)}", "Today’s star: ${t.nak(x)}"), q.quiz.question)
    q.art?.let { art ->
        Canvas(Modifier.align1().padding(top = 14.dp).size(104.dp)) {
            when (art) {
                PanQuizArt.MOON -> panMoon(ui.art, x.t, center, size.width / 2)
                PanQuizArt.STARS -> panNak(x.nak, center, size.width / 2)
                PanQuizArt.COMPASS -> panIcon(PanIcon.TRAVEL, Color(0xFF97591C), center, size.width, 1.2f)
            }
        }
    }
    @Composable
    fun option(i: Int, m: Modifier) {
        val right = (won || told) && i == q.quiz.right
        val wrong = got == i && !right
        val shape = RoundedCornerShape(18.dp)
        val state = if (right) t("सही", "सही", "Right") else if (wrong) t("ई नहि", "यह नहीं", "Not this one") else null
        Column(
            m.heightIn(min = 56.dp).clip(shape).background(if (right) Color(0xFFE8F0DC) else if (wrong) Color(0xFFFAE3D5) else Color.White)
                .border(if (right || wrong) 2.5.dp else 1.5.dp, if (right) Pan.verdict[2] else if (wrong) Pan.verdict[0] else Pan.edge, shape)
                .clickable(enabled = !won && !told && !wrong, role = Role.Button) { QuizPrefs.answer(ctx, ui.real, i) }
                .semantics(mergeDescendants = true) { if (state != null) stateDescription = state }.padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            q.gods?.getOrNull(i)?.let { g -> Canvas(Modifier.padding(bottom = 6.dp).size(80.dp, (80 * PAN_ARCH_RATIO).dp)) { panArch(ui.art, g, 0f, 0f, size.width) } }
            Text(q.quiz.options[i], fontSize = 14.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = Pan.ink, textAlign = TextAlign.Center)
        }
    }
    val n = q.quiz.options.indices
    if (panBigText()) Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) { n.forEach { option(it, Modifier.fillMaxWidth()) } }
    else Row(Modifier.padding(top = 14.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(9.dp)) { n.forEach { option(it, Modifier.weight(1f).fillMaxHeight()) } }
    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        if (won || told) PanNote(q.quiz.why)
        else if (got != null) PanNote(t("ई नहि। फेरसँ चुनू, तारा एतहि अछि।", "यह नहीं। फिर से चुनें, तारा यहीं है।", "Not this one. Try again, the star is still here."))
    }
    if (won) PanButton(t("तारा लिअ", "तारा लें", "Take the star"), Modifier.padding(top = 11.dp).fillMaxWidth(), c, Color.White) { ui.sheet = PanSheet.Won }
}

@Composable
private fun PanWonSheet(ui: PanUi, t: PanTx, c: Color, onSky: () -> Unit) {
    val x = ui.book.day(ui.real) ?: return
    val have = QuizPrefs.sky(LocalContext.current).size
    PanNightCard(ui.art, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(170.dp)) {
                drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x99FFE7AE), Color(0x00FFE7AE))))
                panNak(x.nak, center, size.width * .43f)
            }
            PanTitle(t("${t.nak(x)} अहाँक भेल", "${t.nak(x)} आपका हुआ", "${t.nak(x)} is yours"), 25, Pan.moonlight, Modifier.padding(top = 8.dp).semantics { heading() }, TextAlign.Center)
            val sign = t(PanWords.NAK[x.nak].sign)
            Text(
                t("चिह्न: $sign। आकाशमे ${t.n(have)} तारा, ${t.n(27 - have)} बाँकी।", "चिह्न: $sign। आकाश में ${t.n(have)} तारे, ${t.n(27 - have)} बाकी।", "Its sign is $sign. Stars in your sky: $have, ${27 - have} to go."),
                fontSize = 15.sp, lineHeight = 21.sp, color = Pan.moonlight, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
    Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PanButton(t("पठाउ", "भेजें", "Share"), Modifier.weight(1f)) { ui.sheet = PanSheet.Share(PanCard.SKY) }
        PanButton(t("हमर आकाश देखू", "मेरा आकाश देखें", "See my sky"), Modifier.weight(1f), c, Color.White, onSky)
    }
}
