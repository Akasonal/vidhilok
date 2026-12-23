package com.vidhilok.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate as dsRotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/*
 * Panchang v10, parts 2–4: the calendar, the festival deck and the muhurat tree.
 */

// ───────────────────────── 2 · calendar ─────────────────────────

private fun cells(m: YearMonth): List<LocalDate> {
    val first = m.atDay(1)
    val start = first.minusDays(first.sundayIndex().toLong())
    return List(42) { start.plusDays(it.toLong()) }
}

@Composable
internal fun Calendar10(p: Panchang, lang: String, today: LocalDate, cm: YearMonth, sel: LocalDate, onMonth: (YearMonth) -> Unit, onPick: (LocalDate) -> Unit) {
    Column(
        Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White)
            .border(1.dp, PLine, RoundedCornerShape(22.dp)).padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundBtn("‹") { onMonth(cm.minusMonths(1)) }
            Text("${monthName(cm.monthValue, if (lang == "en") "enFull" else lang)} ${cm.year}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = PInk, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            RoundBtn("›") { onMonth(cm.plusMonths(1)) }
        }
        val wd = weekShort(lang)
        Row(Modifier.fillMaxWidth()) {
            wd.forEachIndexed { i, w -> Text(w, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (i == 0) PSunday else PMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).padding(vertical = 2.dp)) }
        }
        cells(cm).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { d ->
                    val x = p.day(d)
                    val c = x?.events?.map { it.c }?.toSet() ?: emptySet()
                    val out = YearMonth.from(d) != cm
                    val sun = d.sundayIndex() == 0
                    val sc by animateFloatAsState(if (d == sel) 1.08f else 1f, label = "sel")
                    Box(Modifier.weight(1f).height(38.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onPick(d) }, contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(32.dp).graphicsLayer { scaleX = sc; scaleY = sc }.clip(CircleShape)
                                .background(if (d == today) Color(0xFFF07B2B) else if ("fest" in c && !out) Color(0xFFFFE3D3) else Color.Transparent)
                                .then(if (d == sel) Modifier.border(2.5.dp, Night, CircleShape) else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                d.dayOfMonth.toString(), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                color = when { d == today -> Color.White; out -> Color(0xFFC9CFDB); sun -> PSunday; else -> PInk },
                            )
                        }
                        if (!out || true) Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            if ("vrat" in c) Box(Modifier.size(6.dp).clip(CircleShape).background(PVrat))
                            if ("snan" in c) Box(Modifier.size(6.dp).clip(CircleShape).background(PSnan))
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Dot(Color(0xFFFFE3D3), Color(0xFFF6B99A), P10.fest.pick(lang))
            Dot(PVrat, null, P10.vrat.pick(lang))
            Dot(PSnan, null, P10.snan.pick(lang))
        }
    }
}

private val Night = Color(0xFF14123A)

@Composable
private fun Dot(c: Color, ring: Color?, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(c).then(if (ring != null) Modifier.border(1.dp, ring, CircleShape) else Modifier))
        Text(" $text", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PMuted)
    }
}

@Composable
private fun RoundBtn(t: String, onClick: () -> Unit) {
    Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFFF4F6FA)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(t, fontSize = 16.sp, lineHeight = 16.sp, fontWeight = FontWeight.Black, color = PInk)
    }
}

// ───────────────────────── 3 · the festival deck ─────────────────────────

@Composable
internal fun Deck(
    all: List<FEntry>, lang: String, today: LocalDate, flt: String, sel: LocalDate, bells: Set<LocalDate>, lit: Set<LocalDate>, layer: GraphicsLayer,
    onFilter: (String) -> Unit, onShow: (LocalDate) -> Unit, onBell: (LocalDate) -> Unit, onLit: (LocalDate) -> Unit, onSend: (FEntry) -> Unit,
) {
    val list = all.filter { flt == "all" || it.cat == flt }
    if (list.isEmpty()) return
    val pos = list.indexOfFirst { it.date == sel }.coerceAtLeast(0)
    val off = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var widthPx by remember { mutableFloatStateOf(1000f) }
    val step: (Int) -> Unit = { dir ->
        val q = pos + dir
        if (q in list.indices) scope.launch {
            if (dir > 0) {
                off.animateTo(-widthPx * 1.2f, tween(330))
                onShow(list[q].date); off.snapTo(0f)
            } else {
                onShow(list[q].date); off.snapTo(-widthPx * 1.2f)
                off.animateTo(0f, spring(dampingRatio = .7f, stiffness = 400f))
            }
        }
    }
    Column(Modifier.padding(horizontal = 12.dp)) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for ((k, n, c) in listOf(Triple("all", P10.all, Night), Triple("vrat", P10.vrat, PVrat), Triple("snan", P10.snan, PSnan), Triple("fest", P10.fest, Color(0xFFE8541C)))) {
                Text(
                    n.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = if (flt == k) Color.White else PInk2,
                    modifier = Modifier.clip(CircleShape).background(if (flt == k) c else Color(0xFFF1F3F8)).clickable { onFilter(k) }.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(338.dp).onGloballyPositioned { widthPx = it.size.width.toFloat() }) {
            for (depth in 2 downTo 0) {
                val i = pos + depth
                if (i !in list.indices) continue
                val e = list[i]
                val top = depth == 0
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(312.dp)
                        .graphicsLayer {
                            translationY = depth * 13.dp.toPx()
                            val s = 1 - depth * .05f
                            scaleX = s; scaleY = s
                            transformOrigin = TransformOrigin(.5f, 1f)
                            if (top) { translationX = off.value; rotationZ = off.value / density / 18f }
                        }
                        .then(
                            if (top) Modifier.pointerInput(pos, list.size) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        val dx = off.value / density
                                        when {
                                            dx < -70 && pos < list.size - 1 -> step(1)
                                            dx > 70 && pos > 0 -> scope.launch { off.animateTo(0f, tween(150)); step(-1) }
                                            else -> scope.launch { off.animateTo(0f, spring(dampingRatio = .5f)) }
                                        }
                                    },
                                    onDragCancel = { scope.launch { off.animateTo(0f) } },
                                ) { ch, dx -> ch.consume(); scope.launch { off.snapTo(off.value + dx) } }
                            } else Modifier,
                        ),
                ) {
                    FestCard(
                        e, lang, today, list, i, show = top, belled = e.date in bells, lit = e.date in lit,
                        modifier = if (top) Modifier.recordInto(layer) else Modifier,
                        onBell = { onBell(e.date) }, onLit = { onLit(e.date) }, onSend = { onSend(e) },
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            NavBtn("‹ " + P10.prev.pick(lang), pos > 0) { step(-1) }
            Text("${pos + 1} / ${list.size}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = PMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            NavBtn(P10.next.pick(lang) + " ›", pos < list.size - 1) { step(1) }
        }
    }
}

@Composable
private fun NavBtn(t: String, on: Boolean, onClick: () -> Unit) {
    Text(
        t, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF3B2F8F),
        modifier = Modifier.graphicsLayer { alpha = if (on) 1f else .35f }.clip(CircleShape).background(Color(0xFFEEEAFE))
            .clickable(enabled = on, onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
internal fun FestCard(
    e: FEntry, lang: String, today: LocalDate, list: List<FEntry>, index: Int, show: Boolean, belled: Boolean, lit: Boolean,
    modifier: Modifier = Modifier, onBell: () -> Unit = {}, onLit: () -> Unit = {}, onSend: () -> Unit = {}, actions: Boolean = true,
) {
    val col = TY[e.cat] ?: TY.getValue("fest")
    val n = daysBetween(today, e.date)
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier
            .fillMaxSize()
            .shadow(if (show) 16.dp else 6.dp, shape, spotColor = col.c3)
            .clip(shape)
            .background(Brush.linearGradient(listOf(col.c2, col.c3), start = Offset(0f, 0f), end = Offset(700f, 1000f)))
            .drawBehind {
                drawRoundRect(
                    Color.White.copy(alpha = .3f), Offset(6.dp.toPx(), 6.dp.toPx()), Size(size.width - 12.dp.toPx(), size.height - 12.dp.toPx()), CornerRadius(19.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                )
                if (!show) drawRect(Color.Black.copy(alpha = .08f))
            },
    ) {
        if (!show) return@Box
        // the festival's symbol, large and faint
        Canvas(Modifier.align(Alignment.TopEnd).offset(x = 26.dp, y = 26.dp).size(150.dp).graphicsLayer { alpha = .16f }) { drawMotif(e.motif) }
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
            // where you are in the deck: up to 14 bars around this card
            val w0 = (index / 14) * 14
            val bars = (w0 until min(list.size, w0 + 14)).toList()
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                bars.forEach { j -> Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = if (j < index) .65f else if (j == index) 1f else .25f))) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.width(66.dp).shadow(6.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(top = 7.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(e.date.dayOfMonth.toString(), fontSize = 27.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, color = col.c3)
                    Text(monthName(e.date.monthValue, if (lang == "en") "enFull" else lang), fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.ExtraBold, color = col.c2, maxLines = 1)
                    Text(weekShort(lang)[e.date.sundayIndex()], fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, color = PMuted)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text((if (e.cat == "fest") P10.fest else if (e.cat == "vrat") P10.vrat else P10.snan).pick(lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White.copy(alpha = .85f))
                    Text(e.title, fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp, bottom = 6.dp))
                    Text(
                        P10.inDays(maxOf(0, n), lang), fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White,
                        modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = .18f)).border(1.dp, Color.White.copy(alpha = .35f), CircleShape).padding(horizontal = 10.dp, vertical = 2.dp),
                    )
                }
            }
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                e.steps.forEachIndexed { k, s ->
                    Row {
                        Box(Modifier.padding(top = 1.dp).size(19.dp).clip(CircleShape).background(Color.White.copy(alpha = .2f)), contentAlignment = Alignment.Center) {
                            Text(num(k + 1, lang), fontSize = 10.sp, lineHeight = 10.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(s, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = .95f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (actions) Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (n <= 0) {
                Act(
                    Modifier.weight(1f), if (lit) P10.litDone.pick(lang) else P10.celebrated.pick(lang),
                    if (lit) Brush.horizontalGradient(listOf(Color(0xFFFFF3C4), Color(0xFFFFF3C4))) else Brush.horizontalGradient(listOf(Color(0xFFFFE08A), Color(0xFFF2B544))),
                    if (lit) Color(0xFF7A4A00) else Color(0xFF3A2600), diya = true, onClick = onLit,
                )
            } else {
                Act(
                    Modifier.weight(1f), "🔔 " + (if (belled) P10.reminded else P10.remind).pick(lang),
                    Brush.horizontalGradient(if (belled) listOf(Color.White, Color.White) else listOf(Color.White.copy(alpha = .15f), Color.White.copy(alpha = .15f))),
                    if (belled) col.c3 else Color.White, onClick = onBell,
                )
            }
            Act(Modifier.weight(1f), "📷 " + P10.family.pick(lang), Brush.horizontalGradient(listOf(Color.White, Color.White)), Color(0xFF1F7A45), onClick = onSend)
        }
    }
}

@Composable
private fun Act(modifier: Modifier, text: String, bg: Brush, fg: Color, diya: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).background(bg).clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (diya) { Canvas(Modifier.size(13.dp, 14.dp)) { drawDiya(true) }; Spacer(Modifier.width(4.dp)) }
        Text(text, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The festival symbols of the deck, white, drawn in a 52 box around its centre. */
private fun DrawScope.drawMotif(m: String) {
    val k = size.width / 52f
    val w = Color.White
    translate(size.width / 2, size.height / 2) {
        when (m) {
            "full" -> { drawCircle(w, 11 * k, Offset.Zero) }
            "newm" -> { drawCircle(w, 11 * k, Offset.Zero, style = Stroke(2.4f * k)); drawCircle(w, 6 * k, Offset.Zero, style = Stroke(1.4f * k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5f * k, 2 * k)))) }
            "wave" -> for (y in listOf(-6f, 0f, 6f)) {
                val p = Path().apply { moveTo(-12 * k, y * k); for (i in 0 until 4) relativeQuadraticTo(1.5f * k, -4 * k, 3 * k, 0f).also { relativeQuadraticTo(1.5f * k, 4 * k, 3 * k, 0f) } }
                drawPath(p, w, style = Stroke(2.2f * k, cap = StrokeCap.Round))
            }
            "modak" -> drawPath(Path().apply { moveTo(0f, -12 * k); cubicTo(3 * k, -6 * k, 11 * k, -2 * k, 11 * k, 5 * k); quadraticTo(0f, 16 * k, -11 * k, 5 * k); cubicTo(-11 * k, -2 * k, -3 * k, -6 * k, 0f, -12 * k); close() }, w)
            "lotus" -> {
                drawPath(Path().apply { moveTo(0f, 8 * k); cubicTo(-4 * k, 2 * k, -4 * k, -6 * k, 0f, -12 * k); cubicTo(4 * k, -6 * k, 4 * k, 2 * k, 0f, 8 * k); close() }, w)
                drawPath(Path().apply { moveTo(0f, 8 * k); cubicTo(-8 * k, 6 * k, -12 * k, 0f, -12 * k, -5 * k); cubicTo(-6 * k, -4 * k, -2 * k, 2 * k, 0f, 8 * k); moveTo(0f, 8 * k); cubicTo(8 * k, 6 * k, 12 * k, 0f, 12 * k, -5 * k); cubicTo(6 * k, -4 * k, 2 * k, 2 * k, 0f, 8 * k) }, w.copy(alpha = .75f))
                drawLine(w, Offset(-12 * k, 10 * k), Offset(12 * k, 10 * k), 2 * k, cap = StrokeCap.Round)
            }
            "trishul" -> {
                val p = Path().apply { moveTo(0f, -12 * k); lineTo(0f, 12 * k); moveTo(-8 * k, -8 * k); cubicTo(-8 * k, 0f, 8 * k, 0f, 8 * k, -8 * k) }
                drawPath(p, w, style = Stroke(2.4f * k, cap = StrokeCap.Round))
            }
            "gear" -> { for (i in 0 until 8) dsRotate(i * 45f, Offset.Zero) { drawRoundRect(w, Offset(-2.2f * k, -12 * k), Size(4.4f * k, 6 * k), CornerRadius(k)) }; drawCircle(w, 8 * k, Offset.Zero) }
            "flag" -> { drawLine(w, Offset(-9 * k, -12 * k), Offset(-9 * k, 12 * k), 2 * k); drawRect(w, Offset(-8 * k, -11 * k), Size(18 * k, 13.8f * k)) }
            else -> { // sun
                drawCircle(w, 6 * k, Offset.Zero)
                for (i in 0 until 8) {
                    val t = i * PI / 4
                    drawLine(w, Offset((8.5 * cos(t)).toFloat() * k, (8.5 * sin(t)).toFloat() * k), Offset((12.5 * cos(t)).toFloat() * k, (12.5 * sin(t)).toFloat() * k), 2.4f * k, cap = StrokeCap.Round)
                }
            }
        }
    }
}

// ───────────────────────── 4 · the muhurat tree ─────────────────────────

private data class CerLook(val name: Localized, val glyph: Glyph, val c: Tri3)

private val CER_LOOK: Map<String, CerLook> by lazy {
    mapOf(
        "विवाह" to CerLook(Localized("विवाह", "विवाह", "Vivah (wedding)"), Glyph.RINGS, Tri3(Color(0xFFF6A291), Color(0xFFC8321A), Color(0xFF5C150F))),
        "उपनयन" to CerLook(Localized("उपनयन (जनेउ)", "उपनयन (जनेऊ)", "Upanayan (janeu)"), Glyph.JANEU, Tri3(Color(0xFFFFD978), Color(0xFFD0921E), Color(0xFF6E4508))),
        "द्विरागमन" to CerLook(Localized("द्विरागमन (गौना)", "द्विरागमन (गौना)", "Dviragaman (gauna)"), Glyph.DOLI, Tri3(Color(0xFFF7A0AE), Color(0xFFB8304F), Color(0xFF5E1430))),
        "मुण्डन" to CerLook(Localized("मुण्डन", "मुंडन", "Mundan"), Glyph.MUNDAN, Tri3(Color(0xFFA6E09A), Color(0xFF2C9459), Color(0xFF0F4D2C))),
        "गृहप्रवेश" to CerLook(Localized("गृहप्रवेश", "गृह प्रवेश", "Griha pravesh"), Glyph.HOUSE, Tri3(Color(0xFF9CC0F5), Color(0xFF3A5FB8), Color(0xFF1B2D6E))),
    )
}

internal fun cerName(m: PMuhurat, lang: String) = CER_LOOK[m.key]?.name?.pick(lang) ?: m.name.pick(lang)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CeremonyCard(
    m: PMuhurat, lang: String, today: LocalDate, down: Boolean, open: Boolean, picked: LocalDate?, bells: Set<LocalDate>, layer: GraphicsLayer,
    onToggle: () -> Unit, onPick: (LocalDate) -> Unit, onBell: (LocalDate) -> Unit, onSend: (LocalDate, String) -> Unit,
) {
    val look = CER_LOOK[m.key] ?: CerLook(m.name, Glyph.KALASH, Tri3(Color(0xFFFFD978), Color(0xFFD0921E), Color(0xFF6E4508)))
    val (c1, c2, c3) = look.c
    val dates = m.dates.filter { !it.isBefore(today) }.sorted()
    val months = dates.groupBy { YearMonth.from(it) }
    val px16 = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.toPx() }
    val nx = dates.firstOrNull()
    val shape = RoundedCornerShape(22.dp)
    var clock by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(open) {
        if (!open) { clock = 0f; return@LaunchedEffect }
        val t0 = withFrameMillis { it }
        while (true) withFrameMillis { clock = (it - t0) / 1000f }
    }
    var cardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val leafY = remember { mutableStateMapOf<Int, Float>() }
    var leafX by remember { mutableFloatStateOf(0f) }
    var headY by remember { mutableFloatStateOf(0f) }
    val caret by animateFloatAsState(if (!open) 0f else if (down) 90f else -90f, label = "caret")

    Column(
        Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
            .fillMaxWidth()
            .shadow(if (open) 14.dp else 4.dp, shape, spotColor = c3)
            .recordInto(layer)
            .clip(shape)
            .background(Brush.linearGradient(0f to tint(c1, .40f), .72f to tint(c1, .12f), 1f to tint(c1, .12f), start = Offset.Zero, end = Offset(900f, 500f)))
            .border(1.5.dp, tint(c2, .32f), shape)
            .onGloballyPositioned { cardCoords = it }
            .drawBehind {
                if (!open || months.isEmpty()) return@drawBehind
                val x = 38.dp.toPx()
                val y0 = headY + if (down) 24.dp.toPx() - 14.dp.toPx() + 14.dp.toPx() else -24.dp.toPx()
                val r14 = 14.dp.toPx()
                val n = months.size
                for (j in 0 until n) {
                    // nearest month first
                    val k = if (down) j else n - 1 - j
                    val y = leafY[k] ?: continue
                    val del = .2f + j * .16f
                    val g = ((clock - del) / .5f).coerceIn(0f, 1f)
                    if (g <= 0f) continue
                    val x2 = leafX
                    val path = Path().apply {
                        moveTo(x, y0); lineTo(x, if (down) y - r14 else y + r14); quadraticTo(x, y, x + r14, y); lineTo(x2 - 3.dp.toPx(), y)
                    }
                    val pm = PathMeasure().apply { setPath(path, false) }
                    val seg = Path().also { pm.getSegment(0f, pm.length * g, it, true) }
                    drawPath(seg, c1.copy(alpha = .28f), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(seg, c2, style = Stroke(3.4.dp.toPx(), cap = StrokeCap.Round))
                    if (g >= 1f) {
                        val done = clock - del - .5f
                        drawPath(path, Color.White, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5.dp.toPx(), 8.dp.toPx()), -(clock * 23f % 9.5f).dp.toPx())))
                        val d1 = 1.dp.toPx()
                        val tip = Path().apply {
                            moveTo(x2 - 12 * d1, y - 6 * d1); quadraticTo(x2 - 4 * d1, y - 5 * d1, x2, y); quadraticTo(x2 - 4 * d1, y + 5 * d1, x2 - 12 * d1, y + 6 * d1)
                            quadraticTo(x2 - 7 * d1, y, x2 - 12 * d1, y - 6 * d1); close()
                        }
                        drawPath(tip, c2); drawPath(tip, c3, style = Stroke(.8.dp.toPx()))
                        val dur = 1.4f + j * .18f
                        for ((r, o, lag) in listOf(Triple(5f, 1f, 0f), Triple(3.4f, .55f, .07f), Triple(2.2f, .3f, .14f))) {
                            val q = (((done - lag) % dur + dur) % dur) / dur
                            val e = q * q * (3 - 2 * q)
                            val a = o * when { q < .1f -> q / .1f; q > .85f -> (1 - q) / .15f; else -> 1f }
                            val pos = pm.getPosition(pm.length * e)
                            if (lag == 0f) { drawCircle(Color.White.copy(alpha = a), r.dp.toPx(), pos); drawCircle(c2.copy(alpha = a), r.dp.toPx(), pos, style = Stroke(2.dp.toPx())) }
                            else drawCircle(c1.copy(alpha = a), r.dp.toPx(), pos)
                        }
                    }
                }
            },
    ) {
        val bar: @Composable () -> Unit = {
            if (open && picked != null) {
                Row(
                    Modifier.padding(start = 70.dp, end = 12.dp, top = if (down) 0.dp else 12.dp, bottom = if (down) 12.dp else 0.dp).fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)).background(c3).padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "✓ ${weekShort(lang)[picked.sundayIndex()]}, ${dateLabel(picked, lang)} · ${P10.inDays(daysBetween(today, picked), lang)}",
                        fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.weight(1f), maxLines = 2,
                    )
                    Text(
                        if (picked in bells) "🔔 ✓" else "🔔", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                        modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = .15f)).clickable { onBell(picked) }.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "📷 " + P10.send.pick(lang), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                        modifier = Modifier.clip(CircleShape).background(Color(0xFF25A35A)).clickable { onSend(picked, "date") }.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }
        val tree: @Composable () -> Unit = {
            AnimatedVisibility(open, enter = expandVertically(tween(500)), exit = shrinkVertically(tween(300)) + fadeOut()) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 66.dp, end = 10.dp, top = if (down) 4.dp else 12.dp, bottom = if (down) 12.dp else 4.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    val n = months.size
                    months.entries.forEachIndexed { k, (ym, ds) ->
                        val j = if (down) k else n - 1 - k
                        val s = ((clock - (.2f + j * .16f + .2f)) / .5f).coerceIn(0f, 1f)
                        val pop = sprout(s)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { lc ->
                                    cardCoords?.let { cc ->
                                        val o = cc.localPositionOf(lc, Offset.Zero)
                                        leafY[k] = o.y + min(px16, lc.size.height / 2f)
                                        leafX = o.x
                                    }
                                }
                                .graphicsLayer {
                                    alpha = min(1f, s * 2); val sc = .4f + .6f * pop; scaleX = sc; scaleY = sc
                                    translationX = -30.dp.toPx() * (1 - pop); transformOrigin = TransformOrigin(0f, .5f)
                                }
                                .shadow(4.dp, RoundedCornerShape(14.dp), spotColor = c3)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .border(1.dp, tint(c2, .25f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Row {
                                Column(
                                    Modifier.width(60.dp).clip(RoundedCornerShape(9.dp)).background(c2).padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(monthName(ym.monthValue, if (lang == "en") "enFull" else lang), fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1)
                                    Text(P10.days(ds.size, lang), fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = .85f))
                                }
                                Spacer(Modifier.width(8.dp))
                                FlowRow(Modifier.weight(1f).padding(end = 34.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ds.forEach { d ->
                                        val isNx = d == nx; val pk = d == picked
                                        Column(
                                            Modifier.widthIn(min = 30.dp).graphicsLayer { if (pk) { scaleX = 1.08f; scaleY = 1.08f } }.clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    when {
                                                        pk -> Brush.linearGradient(listOf(c3, c3))
                                                        isNx -> Brush.linearGradient(listOf(Color(0xFFFFE08A), Color(0xFFF2B544)))
                                                        else -> Brush.linearGradient(listOf(tint(c1, .25f), tint(c1, .25f)))
                                                    },
                                                )
                                                .clickable { onPick(d) }.padding(horizontal = 5.dp, vertical = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(d.dayOfMonth.toString(), fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (pk) Color.White else if (isNx) Color(0xFF3A2600) else c3)
                                            Text(
                                                if (isNx && !pk) "★ " + P10.nextLbl.pick(lang) else weekShort(lang)[d.sundayIndex()], fontSize = 8.5.sp, lineHeight = 10.sp, fontWeight = FontWeight.Bold,
                                                color = if (pk) Color.White else if (isNx) Color(0xFF6E4508) else c2, maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                "📷", fontSize = 10.sp,
                                modifier = Modifier.align(Alignment.TopEnd).clip(CircleShape).background(tint(c1, .22f)).clickable { onSend(ds.first(), "month") }.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
        if (!down) { bar(); tree() }
        Row(
            Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onToggle).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).onGloballyPositioned { lc -> cardCoords?.let { cc -> headY = cc.localPositionOf(lc, Offset.Zero).y + lc.size.height / 2f } },
                contentAlignment = Alignment.Center,
            ) {
                if (open) Canvas(Modifier.size(60.dp)) {
                    val q = (clock % 1.8f) / 1.8f
                    drawCircle(c1.copy(alpha = .9f * (1 - q)), size.width / 2 * (.9f + .45f * q) - 6.dp.toPx(), style = Stroke(2.dp.toPx()))
                }
                Box(
                    Modifier.size(48.dp).shadow(5.dp, CircleShape, spotColor = c3).clip(CircleShape)
                        .drawBehind {
                            drawRect(Brush.radialGradient(listOf(c1, c2), center = Offset(size.width * .35f, size.height * .3f), radius = size.width * .8f))
                            drawCircle(Color.White.copy(alpha = .67f), size.width / 2 - 1.25.dp.toPx(), style = Stroke(2.5.dp.toPx()))
                        },
                    contentAlignment = Alignment.Center,
                ) { GlyphView(look.glyph, Color.White, 28.dp, width = 2f) }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(cerName(m, lang), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = c3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(P10.goodDays(dates.size, months.size, lang), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c2)
            }
            if (nx != null) {
                Column(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .69f)).padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(P10.nextLbl.pick(lang), fontSize = 9.5.sp, lineHeight = 11.sp, fontWeight = FontWeight.ExtraBold, color = c2)
                    Text(dateLabel(nx, if (lang == "en") "enFull" else lang), fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold, color = c3)
                }
            }
            if (!open) Chevrons(c2)
            Text("›", fontSize = 16.sp, fontWeight = FontWeight.Black, color = c2, modifier = Modifier.padding(start = 2.dp).graphicsLayer { rotationZ = caret })
        }
        if (down) { tree(); bar() }
    }
}

@Composable
private fun Chevrons(c: Color) {
    val t = rememberInfiniteTransition(label = "chev")
    val ph by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "ph")
    Row(Modifier.padding(start = 4.dp)) {
        for (i in 0 until 3) {
            val q = ((ph - i * .125f) % 1f + 1f) % 1f
            val a = .15f + .85f * (if (q < .4f) q / .4f else (1 - q) / .6f)
            Text("›", fontSize = 11.sp, fontWeight = FontWeight.Black, color = c.copy(alpha = a))
        }
    }
}
