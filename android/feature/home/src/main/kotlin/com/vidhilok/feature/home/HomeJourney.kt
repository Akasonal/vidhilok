package com.vidhilok.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

/* "Today's journey" on Home (design home-premium-v8): the day's times as steps up to a temple. */

/** One step: when it begins, its name, and [v] 2 good · 1 plain · 0 wait. */
internal class JourneyStep(val at: Int, val name: Localized, val v: Int = 1)

private object JyTx {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    val today = L("आइक यात्रा", "आज की यात्रा", "Today’s journey")
    val that = L("दिनक यात्रा", "दिन की यात्रा", "The day’s journey")
    val rahu = L("राहु काल", "राहु काल", "Rahu kaal")
    val abhijit = L("अभिजित", "अभिजीत", "Abhijit")
    val moon = L("चन्द्रोदय", "चंद्रोदय", "Moonrise")
    val rise = L("सूर्योदय", "सूर्योदय", "Sunrise")
    val set = L("सूर्यास्त", "सूर्यास्त", "Sunset")
    val full = L("पूरा\nपंचांग ›", "पूरा\nपंचांग ›", "See\nfull day ›")
    val open = L("पूरा पंचांग खोलू", "पूरा पंचांग खोलें", "Open the full Panchang")
    val send = L("WhatsApp पर पठाउ", "WhatsApp पर भेजें", "Share on WhatsApp")
}

/** The day's times in the order they come. Abhijit is missing on a Wednesday, moonrise on a few days. */
internal fun PanDay.journey(): List<JourneyStep> = listOfNotNull(
    JourneyStep(sr, JyTx.rise), JourneyStep(rahu.a, JyTx.rahu, 0), abhijit?.let { JourneyStep(it.a, JyTx.abhijit, 2) }, JourneyStep(ss, JyTx.set),
    sky.moonrise?.takeIf { it in 0 until 1440 }?.let { JourneyStep(it, JyTx.moon) },
).sortedBy { it.at }

/** The one thing about now worth saying, and whether it is good (2), plain (1) or to wait for (0). */
internal fun PanTx.nowLine(x: PanDay, now: Int?): Pair<String, Int> {
    val t = this
    val ab = x.abhijit
    val rahu = t(JyTx.rahu)
    return when {
        now != null && now in x.rahu -> t.clock(x.rahu.z).let { t("एखन $rahu, $it धरि", "अभी $rahu, $it तक", "Now $rahu, till $it") } to 0
        now != null && ab != null && now in ab -> t.clock(ab.z).let { t("एखन अभिजित, $it धरि", "अभी अभिजीत, $it तक", "Now Abhijit, till $it") } to 2
        now != null && now < x.rahu.a -> t.clock(x.rahu.a).let { t("$rahu $it सँ", "$rahu $it से", "$rahu from $it") } to 0
        else -> "$rahu ${t.span(x.rahu)}" to if (now == null) 0 else 1
    }
}

private fun path(d: String) = PathParser().parsePathString(d).toPath()
private val BOWL by lazy { path("M3 14h20c-1 6-5 9-10 9S4 20 3 14z") }
private val FIRE by lazy { path("M13 1c4 5 4 9 0 13-4-4-4-8 0-13z") }

@Composable
internal fun JourneyCard(book: PanBook, d: PDay, today: LocalDate, lang: String, onOpen: () -> Unit, onSend: () -> Unit, clock: () -> Int = { LocalTime.now().let { it.hour * 60 + it.minute } }) {
    val x = book.day(d.date) ?: return
    val t = remember(lang) { PanTx(lang) }
    val isToday = d.date == today
    var now by remember { mutableIntStateOf(clock()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = clock() } }
    val steps = remember(d.date) { x.journey() }
    val at = if (isToday) steps.indexOfLast { it.at <= now } else -1
    val (line, v) = t.nowLine(x, now.takeIf { isToday })
    val tithi = t.tithi(x) + (x.tithiEnd?.let { " · " + t.till(it) } ?: "")
    val title = t(if (isToday) JyTx.today else JyTx.that)
    // a short clock on a step, as there is little room; the spoken words carry the part of the day
    val spoken = "$title. $tithi. $line. " + steps.joinToString(", ") { "${t(it.name)} ${t.clock(it.at)}" } + ". " + t(JyTx.open)
    val shape = RoundedCornerShape(24.dp)
    val grow = ((LocalDensity.current.fontScale - 1f).coerceAtLeast(0f) * 80).dp
    val stairs = steps.size + 1
    Box(
        Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp).fillMaxWidth().height(156.dp + grow).shadow(6.dp, shape, spotColor = Color(0xFF3B1A45)).clip(shape)
            .background(Brush.verticalGradient(0f to Color(0xFFBBD9F0), .72f to Color(0xFFFBE6C6), 1f to Color(0xFFFBE6C6))).border(1.dp, Color(0xFFE9D9BC), shape),
    ) {
        Box(Modifier.matchParentSize().clickable(role = Role.Button, onClick = onOpen).clearAndSetSemantics { contentDescription = spoken; role = Role.Button; onClick { onOpen(); true } })
        Column(Modifier.padding(start = 14.dp, top = 8.dp, end = 104.dp).clearAndSetSemantics {}) {
            Text(title, fontFamily = TiroFamily, fontSize = 19.sp, lineHeight = 24.sp, color = Color(0xFF2A1A3A))
            Text(tithi, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A3A2A))
            Text(line, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = listOf(Color(0xFFA32A1C), Color(0xFF4A3A2A), Color(0xFF1F6B38))[v])
        }
        Image(painterResource(R.drawable.pan_mandir), null, Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 61.dp).height(90.dp), contentScale = ContentScale.Fit)
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().clearAndSetSemantics {}, verticalAlignment = Alignment.Bottom) {
            for (i in 0 until stairs) {
                val s = steps.getOrNull(i)
                val edge = when (s?.v) { 0 -> Color(0xFFC8402C); 2 -> Color(0xFF2F8A4A); else -> Color(0xFFC99B55) }
                val high = if (s == null) 64 else 42 + 4 * i
                Box(Modifier.weight(if (s == null) 1.15f else 1f), contentAlignment = Alignment.BottomCenter) {
                    Column(
                        Modifier.fillMaxWidth().height(high.dp).drawBehind {
                            drawRect(Brush.verticalGradient(listOf(Color(0xFFF6E3BC), Color(0xFFE3C48C))))
                            drawRect(Color(0x66C99B55), Offset.Zero, Size(1.5.dp.toPx(), size.height))
                            drawRect(edge, Offset.Zero, Size(size.width, 4.dp.toPx()))
                        }.padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = if (s == null) Arrangement.Center else Arrangement.Top,
                    ) {
                        if (s == null) Text(t(JyTx.full), fontSize = 11.dp.fixedSp(), lineHeight = 14.dp.fixedSp(), fontWeight = FontWeight.ExtraBold, color = Color(0xFF80430F), textAlign = TextAlign.Center)
                        else Text(
                            // one text of two lines: only the space between lines of one text can be tighter than the letters' own
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontSize = 13.dp.fixedSp(), fontWeight = FontWeight.ExtraBold, color = Color(0xFF3A2410))) { append(t.digits(hm(s.at))) }
                                append("\n" + t(s.name))
                            },
                            fontSize = 11.dp.fixedSp(), lineHeight = 15.dp.fixedSp(), fontWeight = FontWeight.Bold, color = when (s.v) { 0 -> Color(0xFFA32A1C); 2 -> Color(0xFF1F6B38); else -> Color(0xFF3A2410) },
                            textAlign = TextAlign.Center, softWrap = false, overflow = TextOverflow.Visible,
                        )
                    }
                    if (i == at) Canvas(Modifier.padding(bottom = (high - 1).dp).size(26.dp, 24.dp)) {
                        withTransform({ scale(size.width / 26f, size.width / 26f, Offset.Zero) }) { drawCircle(Color(0x55FFC95A), 12f, Offset(13f, 9f)); drawPath(BOWL, Color(0xFFB5561B)); drawPath(FIRE, Color(0xFFFFB52E)) }
                    }
                }
            }
        }
        val send = t(JyTx.send)
        Box(Modifier.align(Alignment.TopEnd).padding(end = 55.dp, top = 1.dp).size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onSend).semantics { contentDescription = send }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(34.dp)) { drawCircle(Color(0xFFDDF3E2)); panIcon(PanIcon.WHATSAPP, Color(0xFF1C8A46), center, 20.dp.toPx(), 2.1f) }
        }
    }
}
