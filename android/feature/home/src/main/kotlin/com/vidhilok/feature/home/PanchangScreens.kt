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
 * Panchang colours and helpers shared by the screens, the v3 chat "Ask the Panchang" (answered
 * offline from the same data) and the Home strip. The screens themselves (design v10, in
 * design/vidhilok-final-design.html) are in PanchangV10.kt.
 */

internal val PNight = Color(0xFF0F1E4A)
internal val Page = Color(0xFFF6F9FC)
internal val PInk = Color(0xFF141C38)
internal val PInk2 = Color(0xFF454E6A)
internal val PMuted = Color(0xFF7D869C)
internal val PLine = Color(0xFFE4EAF1)
internal val PFestC = Color(0xFFE8541C)
internal val PVrat = Color(0xFF7A3FC0)
internal val PMuh = Color(0xFF1F9A55)
internal val PCaut = Color(0xFFC98A0B)
internal val PSnan = Color(0xFF1C8FB8)
internal val PGold = Color(0xFFFFD98A)
internal val PDeep = Color(0xFF1A1550)
internal val PSaffron = Color(0xFFF07B2B)
internal val PSunday = Color(0xFFD9534F)

/** [c] mixed into white at [k] (CSS color-mix). */
internal fun mix(c: Color, k: Float, base: Color = Color.White) = lerp(base, c, k)

private fun catColor(c: String) = when (c) {
    "fest", "puja" -> PFestC
    "vrat" -> PVrat
    "muhurat" -> PMuh
    "caution" -> PCaut
    "snan" -> PSnan
    else -> Color.White
}

internal fun bold(s: String, color: Color? = null): AnnotatedString = buildAnnotatedString {
    s.split("**").forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = color ?: Color.Unspecified)) { append(part) } else append(part)
    }
}

/** Places a child at ([x], [y]) px of its parent, aligned by its own fractions; it takes no room. */
internal fun Modifier.placeAt(x: Float, y: Float, ax: Float, ay: Float) = layout { m, _ ->
    val p = m.measure(Constraints())
    layout(0, 0) { p.place((x - p.width * ax).roundToInt(), (y - p.height * ay).roundToInt()) }
}

internal fun Modifier.hScroll() = composed { horizontalScroll(rememberScrollState()) }

/** The chat stays while the app runs, as people move between tabs. */
internal data class CMsg(val me: Boolean, val text: String = "", val reply: PReply? = null, val asked: Boolean = false)
internal val chatLog = mutableStateListOf<CMsg>()
internal var chatCtx: PAskCtx? = null

// ───────────────────────── chat: Ask the Panchang (as v3) ─────────────────────────

@Composable
internal fun ChatSheet(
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
