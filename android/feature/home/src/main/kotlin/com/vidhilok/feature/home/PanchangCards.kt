package com.vidhilok.feature.home

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Telephony
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as BitmapCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.vidhilok.core.designsystem.MuktaFamily
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import kotlin.math.max

/*
 * Sharing from the Panchang tab (design v15): each part of the page as its own 1080 × 1350 picture,
 * painted by the functions that draw the page, and the apps to send them with.
 */

internal enum class PanCard(val title: Localized) {
    DAY(Localized("दिनक पंचांग", "दिन का पंचांग", "The day")),
    FIVE(Localized("पाँच तारा", "पाँच तारे", "Five stars")),
    DATES(Localized("शुभ तारीख", "शुभ तारीख़ें", "Good dates")),
    MONTH(Localized("चानक मास", "चाँद का महीना", "Moon month")),
    LOTUS(Localized("शुभ समय", "शुभ समय", "Good hours")),
    FEST(Localized("आबयवाला पाबनि", "आने वाले पर्व", "Festivals")),
    SKY(Localized("हमर आकाश", "मेरा आकाश", "My sky")),
}

private const val W = 1080f
private const val H = 1350f
private val CREAM = Color(0xFFFFF6DF)
private val PALE = Color(0xFFFFE3A2)
private val WINE = Color(0xFF7A1F33)

/** Paints the cards of the page as it stands. Off the main thread; one painter is for one thread at a time. */
internal class PanPainter(private val ui: PanUi, private val t: PanTx, private val won: Set<Int>, fonts: FontFamily.Resolver) {
    private val tm = TextMeasurer(fonts, Density(1f), LayoutDirection.Ltr, 0)
    private val art = ui.art
    private val book = ui.book

    /** False when some text of the last card had to be cut or run over. */
    var fits = true
        private set

    val cards: List<PanCard> = PanCard.entries.filter { it != PanCard.FEST || book.festsFrom(ui.day, 1).isNotEmpty() }

    fun paint(card: PanCard, k: Float = 1f): ImageBitmap {
        fits = true
        val bmp = ImageBitmap((W * k).toInt(), (H * k).toInt())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, BitmapCanvas(bmp), Size(bmp.width.toFloat(), bmp.height.toFloat())) {
            withTransform({ scale(k, k, Offset.Zero) }) {
                when (card) {
                    PanCard.DAY -> day()
                    PanCard.FIVE -> five()
                    PanCard.DATES -> dates()
                    PanCard.MONTH -> month()
                    PanCard.LOTUS -> lotus()
                    PanCard.FEST -> fests()
                    PanCard.SKY -> sky()
                }
            }
        }
        return bmp
    }

    // ── small tools ──

    private fun DrawScope.txt(s: String, x: Float, y: Float, size: Float, c: Color, tiro: Boolean = false, align: TextAlign = TextAlign.Center, max: Float = 960f) {
        if (!panText(tm, s, x, y, size, c, tiro, align, max)) fits = false
    }

    /** Up to [lines] lines, the first one's baseline at [y]; returns where the next baseline would be. */
    private fun DrawScope.para(s: String, x: Float, y: Float, size: Float, c: Color, width: Float, lines: Int, tiro: Boolean = false, center: Boolean = false): Float {
        fun lay(px: Float): TextLayoutResult = tm.measure(
                s, TextStyle(fontFamily = if (tiro) TiroFamily else MuktaFamily, fontWeight = if (tiro || !center) FontWeight.Normal else FontWeight.SemiBold, fontSize = px.sp, lineHeight = (px * 1.28f).sp, textAlign = if (center) TextAlign.Center else TextAlign.Left),
                constraints = Constraints(minWidth = width.toInt(), maxWidth = width.toInt()), density = Density(1f), layoutDirection = LayoutDirection.Ltr,
            )
        var px = size
        var l = lay(px)
        while (l.lineCount > lines && px > size * .6f) { px -= 1.5f; l = lay(px) }
        if (l.lineCount > lines) fits = false
        drawText(l, c, Offset(if (center) x - width / 2 else x, y - l.firstBaseline))
        return y + l.size.height
    }

    private fun DrawScope.box(x: Float, y: Float, w: Float, h: Float, r: Float, fill: Color = Pan.card, edge: Color? = null) {
        drawRoundRect(fill, Offset(x, y), Size(w, h), CornerRadius(r))
        if (edge != null) drawRoundRect(edge, Offset(x, y), Size(w, h), CornerRadius(r), style = Stroke(3f))
    }

    private val whole = Size(W, H)
    private fun DrawScope.back(c: Color?) {
        panSkyBack(art, whole)
        if (c != null) drawRect(Brush.radialGradient(listOf(c.copy(alpha = .69f), c.copy(alpha = 0f)), Offset(540f, 440f), 640f), Offset.Zero, whole)
    }

    private fun DrawScope.night() = panSkyBack(art, whole, upTo = .64f)

    private fun DrawScope.foot(c: Color) {
        txt(t("विधिलोक पंचांग", "विधिलोक पंचांग", "Vidhilok Panchang"), 60f, 1312f, 36f, c, true, TextAlign.Left, 470f)
        txt(t("समय दरभंगाक अनुसार", "समय दरभंगा के अनुसार", "Times for Darbhanga"), 1020f, 1310f, 27f, c, false, TextAlign.Right, 470f)
    }

    private fun DrawScope.head(a: String, b: String) {
        txt(a, 540f, 112f, 62f, CREAM, true)
        txt(b, 540f, 168f, 34f, PALE)
    }

    // ── the cards ──

    private fun DrawScope.day() {
        val d = ui.day
        val god = book.godOf(d)
        back(god.c)
        val rays = Brush.radialGradient(listOf(Color(0x50FFF1C0), Color(0x00FFF1C0)), Offset(540f, 448f), 520f)
        for (i in 0 until 24) drawArc(rays, i * 15f, 5f, true, Offset(20f, -72f), Size(1040f, 1040f))
        withTransform({ translate(54f, -16f); scale(2.7f, 2.7f, Offset.Zero) }) { panOrbit(art, book, book.index(d).toFloat(), null, god) }
        txt(t.full(d), 540f, 112f, 58f, CREAM, true)
        txt(t.lunarDate(ui.x), 540f, 1046f, 60f, Pan.plum, true)
        val (name, use) = PanWords.LEVEL[ui.x.level]
        val s = book.head(d)
        box(60f, 1082f, 960f, 170f, 36f)
        txt(s?.let { t.name(it) } ?: t(name), 540f, 1146f, 46f, god.c, true, max = 900f)
        txt("${t(if (s != null) name else use)} · ${t("शुभ समय", "शुभ समय", "Best time")} ${t.span(ui.x.best)}", 540f, 1212f, 34f, Pan.ink2, max = 900f)
        foot(Pan.plum)
    }

    private fun DrawScope.five() {
        val c = book.godOf(ui.day).c
        back(c)
        head(t.full(ui.day), t.lunarDate(ui.x))
        PanWords.LIMB.forEachIndexed { i, l ->
            val y = 218f + i * 206
            val (name, what) = t.limb(ui.x, i)
            box(60f, y, 960f, 188f, 34f)
            panStar(ui.x.stars[i], Offset(142f, y + 94), 5f)
            txt("${t(l.name)} · ${t(l.what)}", 226f, y + 46, 28f, Pan.brown, false, TextAlign.Left, 770f)
            txt(name, 226f, y + 94, 42f, c, true, TextAlign.Left, 770f)
            para(what, 226f, y + 134, 29f, Pan.ink2, 770f, 2)
        }
        foot(Pan.plum)
    }

    private fun DrawScope.workIcon(w: PanWork, c: Offset, r: Float) {
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3C8), Color(0xFFE0A53C)), c - Offset(r * .3f, r * .4f), r * 1.4f), r, c)
        panIcon(PanIcon.of(w), Color(0xFF4A1D0A), c, r * 1.16f, 1.7f)
    }

    /** The good dates of a work, the page's day first when it is one. */
    private fun goodDates(w: PanWork): List<LocalDate> = ui.answer(w).let { a -> (if (w != PanWork.PUJA && a.v == 2) listOf(ui.day) else emptyList()) + a.next }

    private fun away(d: LocalDate): String = when (val n = daysBetween(ui.day, d)) {
        0 -> if (d == ui.real) t("आइ", "आज", "today") else t("एहि दिन", "इसी दिन", "this day")
        else -> t.days(n).let { t("$it बाद", "$it बाद", "in $it") }
    }

    private fun DrawScope.dates() {
        night()
        val w = ui.work
        if (w != null) {
            workIcon(w, Offset(540f, 150f), 86f)
            txt(if (w == PanWork.PUJA) t("रुद्राभिषेक", "रुद्राभिषेक", "Rudrabhishek") else t(PanWords.WORK.getValue(w)), 540f, 318f, 68f, CREAM, true)
            txt(t("आबयवाला शुभ दिन", "आने वाले शुभ दिन", "Coming good days"), 540f, 372f, 36f, PALE)
            val list = goodDates(w).take(4)
            list.forEachIndexed { i, d ->
                val x = 60f + i % 2 * 490
                val y = 420f + i / 2 * 416
                val q = book.day(d) ?: return@forEachIndexed
                box(x, y, 470f, 396f, 40f)
                panMoon(art, q.t, Offset(x + 235, y + 112), 86f)
                txt("${t.n(d.dayOfMonth)} ${t.month(d.monthValue)}", x + 235, y + 264, 52f, WINE, true, max = 430f)
                txt(t.weekday(d), x + 235, y + 312, 30f, Pan.ink2, max = 430f)
                txt(t.lunarDate(q), x + 235, y + 356, 28f, Pan.brown, max = 430f)
            }
            if (list.isEmpty()) txt(t("एहि पंचांगमे आगू तारीख नहि अछि", "इस पंचांग में आगे तारीख़ नहीं है", "No later date in this Panchang"), 540f, 640f, 40f, CREAM)
        } else {
            head(t("अगिला शुभ दिन", "अगले शुभ दिन", "Next good days"), t.full(ui.day).let { t("$it सँ", "$it से", "From $it") })
            PanWork.entries.filter { it != PanWork.PUJA }.forEachIndexed { i, q ->
                val y = 212f + i * 131
                val d = goodDates(q).firstOrNull()
                box(60f, y, 960f, 117f, 34f)
                workIcon(q, Offset(126f, y + 58), 42f)
                txt(t(PanWords.WORK.getValue(q)), 196f, y + 73, 42f, Pan.ink, true, TextAlign.Left, 360f)
                val x = d?.let { book.day(it) }
                if (d != null && x != null) {
                    panMoon(art, x.t, Offset(628f, y + 58), 38f)
                    txt("${t.date(d)}, ${t.week(d)}", 690f, y + 54, 36f, WINE, false, TextAlign.Left, 310f)
                    txt(away(d), 690f, y + 92, 28f, Pan.brown, false, TextAlign.Left, 310f)
                } else txt("–", 690f, y + 70, 36f, Pan.brown, false, TextAlign.Left)
            }
        }
        foot(Pan.moonlight)
    }

    private fun DrawScope.month() {
        night()
        val m = ui.month
        val w = ui.work
        val days = (1..m.lengthOfMonth()).mapNotNull { book.day(m.atDay(it)) }
        val marked = if (w != null) w != PanWork.PUJA else ui.filter != PanFilter.ALL
        head(
            "${t.month(m.monthValue)} ${t.n(m.year)}",
            if (marked) "${t(if (w != null) PanWords.WORK.getValue(w) else ui.filter.title)} · ${t("चिह्नित दिन", "चिह्नित दिन", "marked days")}" else days.map { t.lunarMonth(it) }.distinct().joinToString(" · "),
        )
        box(40f, 204f, 1000f, 1052f, 44f)
        weekShort(t.lang).forEachIndexed { i, s -> txt(s, 112f + i * 142.5f, 262f, 30f, Pan.brown, max = 136f) }
        val lead = m.atDay(1).sundayIndex()
        val rows = (lead + m.lengthOfMonth() + 6) / 7
        val ch = 930f / max(5, rows)
        for (x in days) {
            val n = lead + x.date.dayOfMonth - 1
            val c = 112f + n % 7 * 142.5f
            val y = 284f + n / 7 * ch
            val hit = marked && ui.lit(x)
            val r = if (ch > 170) 48f else 42f
            if (hit) box(c - 66, y + 2, 132f, ch - 10, 24f, Pan.hit, Pan.gold) else if (x.khar != null) box(c - 66, y + 2, 132f, ch - 10, 24f, Pan.khar)
            val a = if (marked && !hit) .3f else 1f
            val god = book.special(x.date).firstOrNull { it.pictured }?.god
            if (god != null) panCoin(art, god, Offset(c, y + r + 14), r * .88f, a) else panMoon(art, x.t, Offset(c, y + r + 14), r, a)
            txt(t.n(x.date.dayOfMonth), c, y + 2 * r + 47, 34f, Pan.ink.copy(alpha = a))
            if (x.good) drawCircle(Pan.verdict[2], 6f, Offset(c + 40, y + 2 * r + 36), alpha = a)
        }
        drawCircle(Pan.verdict[2], 8f, Offset(392f, 1229f))
        txt(t("शुभ दिन", "शुभ दिन", "Good day"), 412f, 1239f, 28f, Pan.ink2, false, TextAlign.Left, 160f)
        if (days.any { it.khar != null }) {
            box(590f, 1214f, 38f, 28f, 8f, Color(0xFFEBDDBF))
            txt(t("खरमास", "खरमास", "Kharmas"), 640f, 1239f, 28f, Pan.ink2, false, TextAlign.Left, 160f)
        }
        foot(Pan.moonlight)
    }

    private fun DrawScope.lotus() {
        back(null)
        val x = ui.x
        head(t("शुभ समय", "शुभ समय", "Good hours"), t.full(x.date))
        val k = 1000f / 336f
        withTransform({ translate(40f, 206f); scale(k, k, Offset.Zero) }) { panLotus(x.petals, null, null) }
        panLotusTimes(tm, t, x, Offset(40f, 206f), k, CREAM, CREAM)
        box(60f, 884f, 960f, 370f, 40f)
        val ab = x.abhijit?.takeIf { a -> x.hours.any { it.z > a.a + 10 && it.a < a.z - 10 } }
        val rows = listOfNotNull(
            Triple(2, t("शुभ समय", "शुभ समय", "Good"), x.hours.joinToString(", ") { t.span(it) }.ifEmpty { "–" }),
            ab?.let { Triple(2, t("अभिजित", "अभिजीत", "Abhijit"), t.span(it)) },
            Triple(0, t(PanWords.HOUR.getValue(PanHour.RAHU).first), t.span(x.rahu)),
            Triple(2, t(PanWords.AARTI), t.span(x.sandhya)),
        )
        val h = 342f / rows.size
        rows.forEachIndexed { i, (v, name, time) ->
            val y = 898 + h * (i + .5f)
            drawCircle(Pan.verdict[v], 12f, Offset(108f, y))
            txt(name, 142f, y + 13, 36f, Pan.ink, true, TextAlign.Left, 230f)
            if (time.count { it == ',' } > 1) para(time, 392f, y - 14, 30f, Pan.ink2, 604f, 2) else txt(time, 392f, y + 12, 36f, Pan.ink2, false, TextAlign.Left, 604f)
        }
        foot(Pan.plum)
    }

    private fun DrawScope.fests() {
        val list = book.festsFrom(ui.day, 3)
        val (d, s) = list.firstOrNull() ?: return
        fun date(q: LocalDate) = "${t.weekday(q)}, ${t.n(q.dayOfMonth)} ${t.month(q.monthValue)}"
        val god = festGod(d, s)
        drawRect(Brush.radialGradient(0f to Color(0xFFFFDFA0), .42f to god.c, 1f to god.c, center = Offset(540f, 450f), radius = 900f), Offset.Zero, whole)
        panArch(art, god, 288f, 56f, 504f)
        txt(t.name(s), 540f, 752f, 72f, Color(0xFFFFF4DA), true)
        txt(date(d), 540f, 814f, 42f, PALE)
        s.kind?.let { para(t(it.line), 540f, 876f, 34f, Color(0xFFFFF4DA), 880f, 2, center = true) }
        list.drop(1).forEachIndexed { i, (q, e) ->
            val x = 60f + i * 490
            box(x, 972f, 470f, 270f, 36f)
            panArch(art, festGod(q, e), x + 20, 1000f, 180f)
            val y = para(t.name(e), x + 220, 1066f, 36f, Pan.ink, 232f, 3, tiro = true)
            txt(date(q), x + 220, y + 8, 27f, Pan.brown, false, TextAlign.Left, 232f)
        }
        foot(Color(0xFFFFF4DA))
    }

    private fun DrawScope.sky() {
        night()
        val x = book.day(ui.anchor) ?: return
        head(t("हमर आकाश", "मेरा आकाश", "My sky"), t("${t.n(27)} मे सँ ${t.n(won.size)} तारा भेटल", "${t.n(27)} में से ${t.n(won.size)} तारे मिले", "${won.size} of 27 stars found"))
        val k = 960f / PAN_MAP_W
        withTransform({ translate(60f, 196f); scale(k, k, Offset.Zero) }) { panMap(won, x.nak, null) }
        panNak(x.nak, Offset(225f, 1075f), 128f)
        txt(t.date(x.date).let { t("$it केँ चान", "$it का चाँद", "The Moon on $it") }, 410f, 1010f, 34f, PALE, false, TextAlign.Left, 600f)
        txt(t.nak(x), 410f, 1084f, 70f, CREAM, true, TextAlign.Left, 600f)
        txt(t(PanWords.NAK[x.nak].sign).let { t("चिह्न: $it", "चिह्न: $it", "Its sign is $it") }, 410f, 1142f, 36f, CREAM, false, TextAlign.Left, 600f)
        foot(Pan.moonlight)
    }
}

// ───────────────────────── the gallery ─────────────────────────

private enum class PanApp(val title: Localized, val c: Color, val icon: PanIcon, vararg val pkg: String) {
    WHATSAPP(Localized("WhatsApp", "WhatsApp", "WhatsApp"), Color(0xFF1C8A46), PanIcon.WHATSAPP, "com.whatsapp", "com.whatsapp.w4b"),
    INSTAGRAM(Localized("Instagram", "Instagram", "Instagram"), Color(0xFFD6336C), PanIcon.INSTAGRAM, "com.instagram.android"),
    FACEBOOK(Localized("Facebook", "Facebook", "Facebook"), Color(0xFF1F6FE5), PanIcon.FACEBOOK, "com.facebook.katana"),
    TELEGRAM(Localized("Telegram", "Telegram", "Telegram"), Color(0xFF2388BA), PanIcon.TELEGRAM, "org.telegram.messenger"),
    X(Localized("X", "X", "X"), Color(0xFF17151C), PanIcon.X, "com.twitter.android"),
    MESSAGES(Localized("मैसेज", "मैसेज", "Messages"), Color(0xFF5B6B8C), PanIcon.MESSAGES),
    MORE(Localized("आर ऐप", "और ऐप", "More"), Color(0xFF8A5F0C), PanIcon.MORE),
    SAVE(Localized("सेव करू", "सेव करें", "Save"), Color(0xFF4B7A3E), PanIcon.SAVE),
}

@Composable
internal fun PanShareSheet(ui: PanUi, first: PanCard, t: PanTx) {
    val ctx = LocalContext.current
    val fonts = LocalFontFamilyResolver.current
    val won = QuizPrefs.sky(ctx)
    val painter = remember(ui, t, won) { PanPainter(ui, t, won, fonts) }
    val cards = painter.cards
    var picked by remember { mutableStateOf(setOf(if (first in cards) first else PanCard.DAY)) }
    val thumbs = remember(painter) { mutableStateMapOf<PanCard, ImageBitmap>() }
    LaunchedEffect(painter) {
        // its own painter, so that a card being sent is never painted at the same time by the same one
        val small = PanPainter(ui, t, won, fonts)
        cards.sortedByDescending { it in picked }.forEach { c -> thumbs[c] = withContext(Dispatchers.Default) { small.paint(c, .36f) } }
    }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var said by remember { mutableStateOf<String?>(null) }

    PanSheetTitle(null, t("पंचांग पठाउ", "पंचांग भेजें", "Share the Panchang"))
    Text(t("चित्र चुनू, फेर ऐप चुनू", "चित्र चुनें, फिर ऐप चुनें", "Choose pictures, then an app"), fontSize = 14.sp, color = Pan.soft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    val gallery = rememberScrollState()
    LaunchedEffect(gallery.maxValue) { if (gallery.maxValue in 1 until Int.MAX_VALUE) gallery.scrollTo(gallery.maxValue * cards.indexOf(first).coerceAtLeast(0) / (cards.size - 1).coerceAtLeast(1)) }
    Row(Modifier.padding(top = 12.dp).fillMaxWidth().horizontalScroll(gallery), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        cards.forEach { c ->
            val on = c in picked
            Column(
                Modifier.width(148.dp).clip(RoundedCornerShape(18.dp)).clickable(role = Role.Checkbox) { picked = if (on) picked - c else picked + c }.semantics(mergeDescendants = true) { selected = on }.padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val shape = RoundedCornerShape(15.dp)
                Box(Modifier.fillMaxWidth().aspectRatio(W / H).clip(shape).background(Pan.cream).border(if (on) 3.dp else 1.dp, if (on) Pan.verdict[2] else Pan.edge, shape)) {
                    thumbs[c]?.let { Image(it, null, Modifier.fillMaxSize()) }
                    if (on) PanTick(2, Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp), Color.White)
                }
                Text(t(c.title), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Pan.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 5.dp))
            }
        }
    }
    val all = picked.size == cards.size
    PanButton(
        if (all) t("केवल पहिल चित्र राखू", "केवल पहला चित्र रखें", "Keep only the first picture") else t("सब ${t.n(cards.size)} चित्र चुनू", "सभी ${t.n(cards.size)} चित्र चुनें", "Select all ${cards.size} pictures"),
        Modifier.padding(top = 10.dp).fillMaxWidth(),
    ) { picked = if (all) setOf(cards.first()) else cards.toSet() }

    val ready = picked.isNotEmpty() && !busy
    PanApp.entries.chunked(if (panBigText()) 2 else 4).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(top = 10.dp).alpha(if (ready) 1f else .4f)) {
            row.forEach { app ->
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(enabled = ready, role = Role.Button) {
                        busy = true
                        said = t("चित्र बनि रहल अछि…", "चित्र बन रहे हैं…", "Making the pictures…")
                        scope.launch {
                            said = try { send(ctx, app, painter, cards.filter { it in picked }, ui, t) } finally { busy = false }
                        }
                    }.padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Canvas(Modifier.size(50.dp)) {
                        drawRoundRect(app.c, cornerRadius = CornerRadius(16.dp.toPx()))
                        panIcon(app.icon, Color.White, center, 27.dp.toPx(), if (app == PanApp.MORE) 3.5f else 1.9f)
                    }
                    Text(t(app.title), fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = Pan.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
    Box(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) { said?.let { PanNote(it) } }
}

/** The words that go with the pictures. */
private fun words(ui: PanUi, t: PanTx): String {
    val (name, use) = PanWords.LEVEL[ui.x.level]
    return "${t.full(ui.day)}\n${t.lunarDate(ui.x)}\n${t(name)}: ${t(use)}\n${t("शुभ समय", "शुभ समय", "Best time")}: ${t.span(ui.x.best)}"
}

/** Paints and sends the cards; returns what to tell the person, or null when another app has opened. */
private suspend fun send(ctx: Context, app: PanApp, painter: PanPainter, cards: List<PanCard>, ui: PanUi, t: PanTx): String? {
    val failed = t("चित्र नहि बनल। फेरसँ करू।", "चित्र नहीं बने। फिर से करें।", "The pictures could not be made. Please try again.")
    val day = ui.day
    if (app == PanApp.SAVE) {
        val n = withContext(Dispatchers.Default) { cards.count { runCatching { savePicture(ctx, painter.paint(it)) }.getOrDefault(false) } }
        if (n == cards.size) return t("${t.n(n)} चित्र सेव भऽ गेल।", "${t.n(n)} चित्र सेव हो गए।", if (n == 1) "Picture saved." else "$n pictures saved.")
        // older phones cannot be written to without asking: another app can keep the pictures
    }
    val uris = try {
        withContext(Dispatchers.Default) {
            val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
            // cards sent on an earlier day are no longer being read
            dir.listFiles { f -> f.name.startsWith("panchang-") && f.lastModified() < System.currentTimeMillis() - 86_400_000 }?.forEach { it.delete() }
            cards.map { c ->
                val f = File(dir, "panchang-$day-${c.name.lowercase()}.jpg")
                f.outputStream().use { painter.paint(c).asAndroidBitmap().compress(Bitmap.CompressFormat.JPEG, 92, it) }
                FileProvider.getUriForFile(ctx, ctx.packageName + ".share", f)
            }
        }
    } catch (e: CancellationException) { throw e } catch (_: Exception) { return failed }
    val text = words(ui, t)
    val base = (if (uris.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0]) else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList<Uri>(uris)))
        .setType("image/jpeg").putExtra(Intent.EXTRA_TEXT, text).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    base.clipData = ClipData.newRawUri(null, uris[0]).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
    val sms = if (app == PanApp.MESSAGES) runCatching { Telephony.Sms.getDefaultSmsPackage(ctx) }.getOrNull() else null
    for (pkg in app.pkg.toList() + listOfNotNull(sms)) {
        try {
            ctx.startActivity(Intent(base).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return null
        } catch (_: ActivityNotFoundException) {}
    }
    return if (runCatching { ctx.startActivity(Intent.createChooser(base, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) null else failed
}
