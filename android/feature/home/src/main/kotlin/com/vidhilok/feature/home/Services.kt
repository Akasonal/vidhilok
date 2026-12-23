package com.vidhilok.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/*
 * Panditji services (design v11): no Panditji names, counts, "online" or prices. Book a puja at
 * home, ask a question, request a free call, and the next group puja. Everything can be tapped.
 * Asking, call requests and reminders need the server side that is not built yet: those buttons
 * say so ([onSoon]) instead of pretending to send.
 */

private object SvcTx {
    val atHome = Localized("घरपर करबाउ", "घर पर करवाएँ", "Have it done at home")
    val atHomeLine = Localized("जाँचल पंडित जी · पूरा सामग्री संग", "सत्यापित पंडित जी · पूरी सामग्री साथ", "Verified Panditji · all samagri included")
    val book = Localized("बुक करू ›", "बुक करें ›", "Book ›")
    val pujas = listOf(
        Localized("सत्यनारायण कथा", "सत्यनारायण कथा", "Satyanarayan Katha"),
        Localized("गृह प्रवेश", "गृह प्रवेश", "Griha Pravesh"),
        Localized("रुद्राभिषेक", "रुद्राभिषेक", "Rudrabhishek"),
        Localized("मुण्डन संस्कार", "मुंडन संस्कार", "Mundan Sanskar"),
        Localized("नवग्रह शान्ति", "नवग्रह शांति", "Navgraha Shanti"),
    )
    val ask = Localized("पंडित जीसँ पूछू", "पंडित जी से पूछें", "Ask Panditji")
    val askLine = Localized("अपन प्रश्न लिखू, पंडित जी समय भेटिते उत्तर देताह", "अपना सवाल लिखिए, पंडित जी समय मिलते ही जवाब देंगे", "Write your question; Panditji answers when free")
    val free = Localized("निःशुल्क", "मुफ़्त", "Free")
    val questions = listOf(
        Localized("आजुक शुभ मुहूर्त?", "आज का शुभ मुहूर्त?", "Today's shubh muhurat?"),
        Localized("सत्यनारायणक सामग्री", "सत्यनारायण की सामग्री", "Satyanarayan samagri"),
        Localized("एकादशी व्रत कोना करी?", "एकादशी व्रत कैसे करें?", "How to keep Ekadashi?"),
    )
    val write = Localized("अपन प्रश्न लिखू…", "अपना सवाल लिखें…", "Write your question…")
    val consult = Localized("परामर्श", "परामर्श", "Consultation")
    val consultLine = Localized("कुण्डली, वास्तु, संस्कार पर पंडित जीसँ बात करू", "कुंडली, वास्तु, संस्कार पर पंडित जी से बात करें", "Talk to Panditji on kundli, vastu, sanskar")
    val phone = Localized("फ़ोन", "फ़ोन", "Phone")
    val video = Localized("वीडियो", "वीडियो", "Video")
    val times = listOf(Localized("भोर", "सुबह", "Morning"), Localized("दुपहर", "दोपहर", "Noon"), Localized("साँझ", "शाम", "Evening"))
    val requestCall = Localized("कॉलक अनुरोध करू", "कॉल का अनुरोध करें", "Request a call")
    val group = Localized("सामूहिक पूजा", "सामूहिक पूजा", "Group puja")
    val groupLine = Localized("मिलि कऽ पूजा, संकल्पमे अहाँक परिवारक नाम", "मिलकर पूजा, संकल्प में आपके परिवार का नाम", "Puja together, your family's name in the sankalp")
    val soon = Localized("जल्दी", "जल्द", "Soon")
    val daysLeft = Localized("दिन बाद", "दिन बाद", "days to")
    val today = Localized("आइ", "आज", "Today")
    val sankranti = Localized("मकर संक्रान्ति", "मकर संक्रांति", "Makar Sankranti")
    val remind = Localized("🔔 हमरा मोन पाड़ू", "🔔 मुझे याद दिलाएँ", "🔔 Remind me")
}

private val Teal = Color(0xFF0A6E6B)
private val Violet = Color(0xFF4A33B0)
private val GroupGreen = Color(0xFF0E5E33)

/** Days until the next Makar Sankranti (14 January). */
fun daysToSankranti(today: LocalDate = LocalDate.now()): Long {
    var next = LocalDate.of(today.year, 1, 14)
    if (today.isAfter(next)) next = next.plusYears(1)
    return ChronoUnit.DAYS.between(today, next)
}

@Composable
fun PanditServices(onBook: () -> Unit, onSoon: () -> Unit, modifier: Modifier = Modifier) {
    val lang = appLanguage()
    Column(modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomePujaCard(lang, onBook)
        AskCard(lang, onSoon)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ConsultCard(lang, onSoon, Modifier.weight(1f).fillMaxHeight())
            GroupCard(lang, onSoon, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** A bright card with a slow shine sweeping across it. */
@Composable
private fun ShineCard(colors: List<Color>, shadow: Color, modifier: Modifier, vertical: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "shine")
    val x by t.animateFloat(
        1.5f, -0.6f,
        infiniteRepeatable(keyframes { durationMillis = 6000; 1.5f at 0; -0.6f at 3600; -0.6f at 6000 }),
        label = "sweep",
    )
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier
            .shadow(14.dp, shape, spotColor = shadow)
            .clip(shape)
            .background(if (vertical) Brush.linearGradient(colors, start = Offset(0f, 0f), end = Offset(300f, 900f)) else Brush.linearGradient(colors))
            .drawWithContent {
                drawContent()
                val cx = size.width * x
                drawRect(
                    Brush.linearGradient(
                        0f to Color.Transparent, 0.5f to Color.White.copy(alpha = 0.19f), 1f to Color.Transparent,
                        start = Offset(cx - size.width * 0.18f, 0f), end = Offset(cx + size.width * 0.18f, size.height * 0.3f),
                    ),
                )
            },
        content = content,
    )
}

@Composable
private fun Chip(text: String, on: Boolean, onColor: Color, onClick: () -> Unit) {
    Text(
        text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (on) onColor else Color.White, maxLines = 1,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (on) Color.White else Color.White.copy(alpha = 0.14f))
            .border(1.dp, if (on) Color.White else Color.White.copy(alpha = 0.38f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomePujaCard(lang: String, onBook: () -> Unit) {
    var shown by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable { mutableStateOf(-1) }
    // The puja name rolls through the common pujas until one is chosen.
    LaunchedEffect(picked) {
        while (picked < 0) {
            delay(2200)
            shown = (shown + 1) % SvcTx.pujas.size
        }
    }
    val t = rememberInfiniteTransition(label = "kalash")
    val bob by t.animateFloat(0f, -5f, infiniteRepeatable(tween(2000), RepeatMode.Reverse), label = "bob")
    ShineCard(listOf(Color(0xFFD8420E), Saffron, Color(0xFFFFB547)), SaffronDeep, Modifier.fillMaxWidth()) {
        EmblemIcon(
            Emblem.KALASH, Color.White.copy(alpha = 0.9f),
            Modifier.align(Alignment.TopEnd).padding(top = 6.dp).size(108.dp).graphicsLayer { translationY = bob * density },
            strokeWidth = 1.6f,
        )
        Column(Modifier.padding(16.dp)) {
            Text(SvcTx.atHome.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.95f))
            AnimatedContent(
                shown,
                transitionSpec = { (slideInVertically(spring(dampingRatio = 0.55f)) { it } + fadeIn()) togetherWith fadeOut(tween(150)) },
                label = "puja",
            ) { i ->
                Text(SvcTx.pujas[i].pick(lang), fontFamily = TiroFamily, fontSize = 24.sp, lineHeight = 32.sp, color = Color.White, maxLines = 1)
            }
            Text(SvcTx.atHomeLine.pick(lang), fontSize = 12.sp, color = Color.White.copy(alpha = 0.95f), modifier = Modifier.padding(top = 2.dp, end = 70.dp))
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SvcTx.pujas.take(4).forEachIndexed { i, pj ->
                    Chip(pj.pick(lang), picked == i, Color(0xFFC8420E)) { picked = i; shown = i }
                }
            }
            Text(
                SvcTx.book.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = SaffronDeep,
                modifier = Modifier.padding(top = 12.dp).clip(CircleShape).background(Color.White).clickable(onClick = onBook).padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AskCard(lang: String, onSoon: () -> Unit) {
    var question by rememberSaveable { mutableStateOf("") }
    ShineCard(listOf(Teal, Color(0xFF14A394), Color(0xFF3CC7A8)), Teal, Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    EmblemIcon(Emblem.ASK, Color.White, Modifier.size(24.dp), strokeWidth = 3.2f)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(SvcTx.ask.pick(lang), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(SvcTx.askLine.pick(lang), fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.95f))
                }
                Text(
                    SvcTx.free.pick(lang), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Teal,
                    modifier = Modifier.align(Alignment.Top).clip(CircleShape).background(Color.White).padding(horizontal = 9.dp, vertical = 2.dp),
                )
            }
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SvcTx.questions.forEach { q -> Chip(q.pick(lang), question == q.pick(lang), Teal) { question = q.pick(lang) } }
            }
            Row(
                Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.15f))
                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (question.isEmpty()) Text(SvcTx.write.pick(lang), fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.85f))
                    BasicTextField(
                        question, { question = it }, singleLine = true, cursorBrush = SolidColor(Color.White),
                        textStyle = TextStyle(fontSize = 12.5.sp, color = Color.White, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(Color.White).clickable(onClick = onSoon),
                    contentAlignment = Alignment.Center,
                ) { Text("➤", fontSize = 12.sp, color = Teal) }
            }
        }
    }
}

/** A choice of two or three, as a small pill track. */
@Composable
private fun Segments(options: List<String>, selected: Int, onColor: Color, onSelect: (Int) -> Unit) {
    Row(Modifier.padding(top = 8.dp).fillMaxWidth().clip(CircleShape).background(Color.Black.copy(alpha = 0.19f)).padding(2.dp)) {
        options.forEachIndexed { i, o ->
            Box(
                Modifier.weight(1f).clip(CircleShape).background(if (i == selected) Color.White else Color.Transparent).clickable { onSelect(i) }.padding(vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) { Text(o, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = if (i == selected) onColor else Color.White, maxLines = 1) }
        }
    }
}

/** A round icon with rings going out from it, like a phone ringing. */
@Composable
private fun RingIcon(emblem: Emblem, wiggle: Boolean) {
    val t = rememberInfiniteTransition(label = "ring")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "a")
    val b by t.animateFloat(
        0f, 0f,
        infiniteRepeatable(keyframes { durationMillis = 2000; 0f at 1200; -14f at 1300; 14f at 1400; -14f at 1500; 14f at 1600; -14f at 1700; 14f at 1800; 0f at 1900 }),
        label = "wig",
    )
    Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(42.dp)) {
            listOf(a, (a + 0.5f) % 1f).forEach { k ->
                drawCircle(Color.White.copy(alpha = 0.5f * (1 - k)), size.minDimension / 2 * (1 + k * 0.9f), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
            }
            drawCircle(Color.White.copy(alpha = 0.18f))
        }
        EmblemIcon(emblem, Color.White, Modifier.size(22.dp).graphicsLayer { rotationZ = if (wiggle) b else 0f }, strokeWidth = 3.2f)
    }
}

@Composable
private fun SmallBadge(text: String, modifier: Modifier) {
    Text(
        text, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
        modifier = modifier.padding(12.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))
            .border(1.dp, Color.White.copy(alpha = 0.38f), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun CardButton(text: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1) }
}

@Composable
private fun ConsultCard(lang: String, onSoon: () -> Unit, modifier: Modifier) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var time by rememberSaveable { mutableIntStateOf(1) }
    ShineCard(listOf(Color(0xFF2E2380), Color(0xFF5B3FCB), Color(0xFF9A6BF0)), Color(0xFF2E2380), modifier.heightIn(min = 226.dp), vertical = true) {
        SmallBadge(SvcTx.free.pick(lang), Modifier.align(Alignment.TopEnd))
        Column(Modifier.fillMaxSize().padding(13.dp)) {
            RingIcon(Emblem.CALL, wiggle = true)
            Text(SvcTx.consult.pick(lang), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(top = 8.dp))
            Text(SvcTx.consultLine.pick(lang), fontSize = 11.sp, lineHeight = 15.sp, color = Color.White.copy(alpha = 0.92f))
            Segments(listOf(SvcTx.phone.pick(lang), SvcTx.video.pick(lang)), mode, Violet) { mode = it }
            Segments(SvcTx.times.map { it.pick(lang) }, time, Violet) { time = it }
            Spacer(Modifier.weight(1f))
            CardButton(SvcTx.requestCall.pick(lang), Violet, onSoon)
        }
    }
}

@Composable
private fun GroupCard(lang: String, onSoon: () -> Unit, modifier: Modifier) {
    val days = daysToSankranti()
    val t = rememberInfiniteTransition(label = "lamps")
    val flick by t.animateFloat(1f, 1.25f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "flick")
    ShineCard(listOf(GroupGreen, Color(0xFF23934D), Color(0xFFC9A227)), GroupGreen, modifier.heightIn(min = 226.dp), vertical = true) {
        SmallBadge(SvcTx.soon.pick(lang), Modifier.align(Alignment.TopEnd))
        Column(Modifier.fillMaxSize().padding(13.dp)) {
            RingIcon(Emblem.GROUP, wiggle = false)
            Text(SvcTx.group.pick(lang), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(top = 8.dp))
            Text(SvcTx.groupLine.pick(lang), fontSize = 11.sp, lineHeight = 15.sp, color = Color.White.copy(alpha = 0.92f))
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (days == 0L) SvcTx.today.pick(lang) else num(days.toInt(), lang),
                    fontSize = 30.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFFE38A),
                )
                Spacer(Modifier.width(6.dp))
                Column {
                    if (days > 0) Text(SvcTx.daysLeft.pick(lang), fontSize = 11.sp, lineHeight = 13.sp, color = Color.White.copy(alpha = 0.92f))
                    Text(SvcTx.sankranti.pick(lang), fontSize = 12.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                repeat(6) { k ->
                    Canvas(Modifier.size(16.dp)) {
                        val s = size.width / 24f
                        drawPath(Path().apply { moveTo(3 * s, 14 * s); cubicTo(5 * s, 19 * s, 19 * s, 19 * s, 21 * s, 14 * s); close() }, Color(0xFFFFD9A0))
                        val f = if (k % 2 == 0) flick else 2.25f - flick
                        scale(1f, f, Offset(12 * s, 11 * s)) {
                            drawPath(
                                Path().apply { moveTo(12 * s, 3 * s); cubicTo(14.4f * s, 5.8f * s, 14.4f * s, 8.2f * s, 12 * s, 10.5f * s); cubicTo(9.6f * s, 8.2f * s, 9.6f * s, 5.8f * s, 12 * s, 3 * s); close() },
                                Color(0xFFFFE38A),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            CardButton(SvcTx.remind.pick(lang), GroupGreen, onSoon)
        }
    }
}
