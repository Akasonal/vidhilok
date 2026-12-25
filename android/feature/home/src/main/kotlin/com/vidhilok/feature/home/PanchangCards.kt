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
import androidx.compose.ui.semantics.heading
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
import java.time.YearMonth
import kotlin.math.max

/*
 * Sharing from the Panchang tab (design v23): the day's advice, the coming festivals, the good dates and the
 * month, each as its own 1080 × 1350 picture, and the apps to send them with.
 */

internal enum class PanCard(val title: Localized) {
    ADVICE(Localized("दिनक सलाह", "दिन की सलाह", "The day’s advice")),
    FEST(Localized("आबयवाला पाबनि", "आने वाले पर्व", "Festivals")),
    DATES(Localized("शुभ तारीख", "शुभ तारीख़ें", "Good dates")),
    MONTH(Localized("चानक मास", "चाँद का महीना", "Moon month")),
}

private const val W = 1080f
private const val H = 1350f
private val CREAM = Color(0xFFFFF6DF)
private val PALE = Color(0xFFFFE3A2)
private val WINE = Color(0xFF7A1F33)

/** Paints the cards of [day]; [real] is today. Off the main thread; one painter is for one thread at a time. */
internal class PanPainter(private val art: PanArt, private val book: PanBook, val day: LocalDate, private val real: LocalDate, private val t: PanTx, fonts: FontFamily.Resolver) {
    private val tm = TextMeasurer(fonts, Density(1f), LayoutDirection.Ltr, 0)
    private val x = book.day(day)!!

    /** The day's main event, if it has one, and the next ones. */
    private val coming = (listOfNotNull(book.main(day)?.let { day to it }) + book.ahead(day, 3)).take(3)

    /** False when some text of the last card had to be cut or run over. */
    var fits = true
        private set

    val cards: List<PanCard> = PanCard.entries.filter { it != PanCard.FEST || coming.isNotEmpty() }

    fun paint(card: PanCard, k: Float = 1f): ImageBitmap {
        fits = true
        val bmp = ImageBitmap((W * k).toInt(), (H * k).toInt())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, BitmapCanvas(bmp), Size(bmp.width.toFloat(), bmp.height.toFloat())) {
            withTransform({ scale(k, k, Offset.Zero) }) {
                when (card) {
                    PanCard.ADVICE -> advice()
                    PanCard.FEST -> fests()
                    PanCard.DATES -> dates()
                    PanCard.MONTH -> month()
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

    private fun DrawScope.advice() {
        val a = book.advice(x, t)
        back(a.god.c)
        txt(t.full(day), 540f, 100f, 50f, CREAM, true)
        drawCircle(Brush.radialGradient(listOf(Color(0x99FFE7AE), Color(0x00FFE7AE)), Offset(540f, 380f), 320f), 320f, Offset(540f, 380f))
        panArch(art, a.god, 342f, 136f, 396f)
        panMoon(art, x.t, Offset(880f, 300f), 84f)
        txt(a.name, 540f, 700f, 70f, CREAM, true)
        txt(t.lunarDate(x), 540f, 754f, 36f, PALE)
        para(book.gist(x, t), 540f, 814f, 38f, CREAM, 920f, 3, center = true)
        box(50f, 972f, 980f, 280f, 38f)
        listOf(Triple(2, t("करू", "करें", "Do"), a.does), Triple(0, t("नहि करू", "न करें", "Avoid"), a.avoids)).forEachIndexed { i, (v, name, list) ->
            val y = 1044f + i * 132
            drawCircle(if (v == 2) Pan.good else Pan.bad, 32f, Offset(112f, y))
            panIcon(PanIcon.VERDICT[v], Color.White, Offset(112f, y), 44f, 3.4f)
            txt(name, 168f, y + 15, 42f, Pan.say3[v], true, TextAlign.Left, 150f)
            para(list.inShort(3), 330f, y + (if (t.en) 12 else 4), 35f, Pan.ink, 670f, 2)
        }
        foot(Pan.plum)
    }

    private fun DrawScope.workIcon(w: PanWork, c: Offset, r: Float) {
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3C8), Color(0xFFE0A53C)), c - Offset(r * .3f, r * .4f), r * 1.4f), r, c)
        panIcon(PanIcon.of(w), Color(0xFF4A1D0A), c, r * 1.16f, 1.7f)
    }

    /** The good dates of a work, the page's day first when it is one. */
    private fun goodDates(w: PanWork): List<LocalDate> = book.answer(w, day).let { a -> (if (a.v == 2) listOf(day) else emptyList()) + a.next }

    private fun away(d: LocalDate): String = when (val n = daysBetween(day, d)) {
        0 -> if (d == real) t("आइ", "आज", "today") else t("एहि दिन", "इसी दिन", "this day")
        else -> t.days(n).let { t("$it बाद", "$it बाद", "in $it") }
    }

    private fun DrawScope.dates() {
        night()
        head(t("अगिला शुभ दिन", "अगले शुभ दिन", "Next good days"), t.full(day).let { t("$it सँ", "$it से", "From $it") })
        PanWork.entries.forEachIndexed { i, q ->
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
        foot(Pan.moonlight)
    }

    private fun DrawScope.month() {
        night()
        val m = YearMonth.from(day)
        val days = (1..m.lengthOfMonth()).mapNotNull { book.day(m.atDay(it)) }
        head("${t.month(m.monthValue)} ${t.n(m.year)}", days.map { t.lunarMonth(it) }.distinct().joinToString(" · "))
        box(40f, 204f, 1000f, 1052f, 44f)
        weekShort(t.lang).forEachIndexed { i, s -> txt(s, 112f + i * 142.5f, 262f, 30f, Pan.brown, max = 136f) }
        val lead = m.atDay(1).sundayIndex()
        val rows = (lead + m.lengthOfMonth() + 6) / 7
        val ch = 930f / max(5, rows)
        for (x in days) {
            val n = lead + x.date.dayOfMonth - 1
            val c = 112f + n % 7 * 142.5f
            val y = 284f + n / 7 * ch
            val god = book.main(x.date)?.god
            val hit = god != null
            val r = if (ch > 170) 48f else 42f
            if (hit) box(c - 66, y + 2, 132f, ch - 10, 24f, Pan.hit, Pan.gold) else if (x.khar != null) box(c - 66, y + 2, 132f, ch - 10, 24f, Pan.khar)
            if (god != null) panCoin(art, god, Offset(c, y + r + 14), r * .88f) else panMoon(art, x.t, Offset(c, y + r + 14), r)
            txt(t.n(x.date.dayOfMonth), c, y + 2 * r + 47, 34f, Pan.ink)
            if (x.good) drawCircle(Pan.verdict[2], 6f, Offset(c + 40, y + 2 * r + 36))
        }
        drawCircle(Pan.verdict[2], 8f, Offset(392f, 1229f))
        txt(t("शुभ दिन", "शुभ दिन", "Good day"), 412f, 1239f, 28f, Pan.ink2, false, TextAlign.Left, 160f)
        if (days.any { it.khar != null }) {
            box(590f, 1214f, 38f, 28f, 8f, Color(0xFFEBDDBF))
            txt(t("खरमास", "खरमास", "Kharmas"), 640f, 1239f, 28f, Pan.ink2, false, TextAlign.Left, 160f)
        }
        foot(Pan.moonlight)
    }

    private fun DrawScope.fests() {
        val (d, s) = coming.firstOrNull() ?: return
        fun date(q: LocalDate) = "${t.weekday(q)}, ${t.n(q.dayOfMonth)} ${t.month(q.monthValue)}"
        val god = s.god!!
        drawRect(Brush.radialGradient(0f to Color(0xFFFFDFA0), .42f to god.c, 1f to god.c, center = Offset(540f, 450f), radius = 900f), Offset.Zero, whole)
        panArch(art, god, 288f, 56f, 504f)
        txt(t.name(s), 540f, 752f, 72f, Color(0xFFFFF4DA), true)
        txt(date(d), 540f, 814f, 42f, PALE)
        s.kind?.let { para(t(it.todo), 540f, 876f, 34f, Color(0xFFFFF4DA), 880f, 2, center = true) }
        coming.drop(1).forEachIndexed { i, (q, e) ->
            val x = 60f + i * 490
            box(x, 972f, 470f, 270f, 36f)
            panArch(art, e.god!!, x + 20, 1000f, 180f)
            val y = para(t.name(e), x + 220, 1066f, 36f, Pan.ink, 232f, 3, tiro = true)
            txt(date(q), x + 220, y + 8, 27f, Pan.brown, false, TextAlign.Left, 232f)
        }
        foot(Color(0xFFFFF4DA))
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
internal fun PanShare(art: PanArt, book: PanBook, day: LocalDate, real: LocalDate, t: PanTx) {
    val ctx = LocalContext.current
    val fonts = LocalFontFamilyResolver.current
    fun new() = PanPainter(art, book, day, real, t, fonts)
    val painter = remember(day, t) { new() }
    val cards = painter.cards
    var picked by remember { mutableStateOf(setOf(PanCard.ADVICE)) }
    val thumbs = remember(painter) { mutableStateMapOf<PanCard, ImageBitmap>() }
    LaunchedEffect(painter) {
        // its own painter, so that a card being sent is never painted at the same time by the same one
        val small = new()
        cards.forEach { c -> thumbs[c] = withContext(Dispatchers.Default) { small.paint(c, .36f) } }
    }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var said by remember { mutableStateOf<String?>(null) }

    PanTitle(t("पंचांग पठाउ", "पंचांग भेजें", "Share the Panchang"), 23, modifier = Modifier.fillMaxWidth().padding(horizontal = 44.dp).semantics { heading() }, align = TextAlign.Center)
    Text(t("चित्र चुनू, फेर ऐप चुनू", "चित्र चुनें, फिर ऐप चुनें", "Choose pictures, then an app"), fontSize = 14.sp, color = Pan.soft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    val gallery = rememberScrollState()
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
                            said = try { send(ctx, app, painter, cards.filter { it in picked }, book.tell(book.day(day)!!, t), t) } finally { busy = false }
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
    Box(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) { said?.let { Text(it, fontSize = 14.5.sp, lineHeight = 20.sp, color = Pan.ink2, modifier = Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(15.dp)).background(Pan.cream).padding(horizontal = 14.dp, vertical = 11.dp)) } }
}

/** Paints and sends the cards; returns what to tell the person, or null when another app has opened. */
private suspend fun send(ctx: Context, app: PanApp, painter: PanPainter, cards: List<PanCard>, text: String, t: PanTx): String? {
    val failed = t("चित्र नहि बनल। फेरसँ करू।", "चित्र नहीं बने। फिर से करें।", "The pictures could not be made. Please try again.")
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
                val f = File(dir, "panchang-${painter.day}-${c.name.lowercase()}.jpg")
                f.outputStream().use { painter.paint(c).asAndroidBitmap().compress(Bitmap.CompressFormat.JPEG, 92, it) }
                FileProvider.getUriForFile(ctx, ctx.packageName + ".share", f)
            }
        }
    } catch (e: CancellationException) { throw e } catch (_: Exception) { return failed }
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
