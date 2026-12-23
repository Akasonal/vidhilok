package com.vidhilok.feature.home

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate as dsRotate
import androidx.compose.ui.graphics.drawscope.scale as dsScale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Panchang, design v10 (the Panchang part of design/vidhilok-final-design.html), on the Mithila
 * Panchang 1434 data:
 *  1. the day: one vine runs down from the moon, every event of the day hangs off it left and right
 *     on its own coloured card with a big time; the diya on the vine is "now" (drag it or press ▶
 *     and the day plays), the amber stripes are Bhadra/Panchak;
 *  2. the calendar: tap a date and its festival card comes to the top of
 *  3. the festival deck: big cards, the next two peeking behind; swipe left for the next;
 *  4. the muhurat tree: each ceremony a coloured card; tap it and the months grow out on a vine
 *     with every good date written out;
 *  and "send to family" for any of them: a neat card, or the whole graphic as it looks on screen.
 * The v3 chat "Ask the Panchang" stays, behind the pill at the top.
 */

private val PGold2 = Color(0xFFE2A93B)
private val Night10 = Color(0xFF14123A)
private val PageBg = Color(0xFFF7F8FC)

/** Three shades (light, middle, deep) of a card. */
internal data class Tri3(val c1: Color, val c2: Color, val c3: Color)

private fun tri(a: Long, b: Long, c: Long) = Tri3(Color(a), Color(b), Color(c))

private val SUNRISE_C = tri(0xFFFFD06E, 0xFFE2502C, 0xFF7E1E10)
private val SUNSET_C = tri(0xFFFFB46A, 0xFFD9541C, 0xFF8A2E0C)
private val TITHI_C = tri(0xFFE7D8FF, 0xFF7A3FC0, 0xFF3E1C70)
private val CAUT_C = tri(0xFFFFD978, 0xFFD0921E, 0xFF6E4508)
private val CLEAR_C = tri(0xFFA6E09A, 0xFF2C9459, 0xFF0F4D2C)
private val PARANA_C = tri(0xFF9FE3D8, 0xFF1E9A8A, 0xFF0C4D45)
internal val TY = mapOf("fest" to tri(0xFFFFC6A8, 0xFFE8541C, 0xFF7A2408), "vrat" to tri(0xFFD9C6FF, 0xFF7A3FC0, 0xFF3E1C70), "snan" to tri(0xFFA8E0F0, 0xFF1C8FB8, 0xFF0B4A60))

/** A clock time without its part of day, "10:25"; [partOf] gives "सुबह". */
internal fun clk(m: Int): String {
    val m0 = ((m % 1440) + 1440) % 1440
    val h = m0 / 60
    return "${if (h % 12 == 0) 12 else h % 12}:${(m0 % 60).toString().padStart(2, '0')}"
}

internal fun partOf(m: Int, lang: String): String {
    val h = (((m % 1440) + 1440) % 1440) / 60
    return when (lang) {
        "en" -> if (h < 12) "am" else "pm"
        "mai" -> when { h < 4 -> "राति"; h < 12 -> "भोर"; h < 16 -> "दुपहरिया"; h < 19 -> "साँझ"; else -> "राति" }
        else -> when { h < 4 -> "रात"; h < 12 -> "सुबह"; h < 16 -> "दोपहर"; h < 19 -> "शाम"; else -> "रात" }
    }
}

/** The words of the v10 screens. */
internal object P10 {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    val ask = L("पंचांगसँ पुछू", "पंचांग से पूछें", "Ask the Panchang")
    val send = L("पठाउ", "भेजें", "Send")
    val sunrise = L("सूर्योदय", "सूर्योदय", "Sunrise")
    val sunriseX = L("दिनक शुरुआत · सूर्यकेँ जल दिअ", "दिन की शुरुआत · सूर्य को जल दें", "The day begins · offer water to the sun")
    val sunset = L("सूर्यास्त", "सूर्यास्त", "Sunset")
    val sunsetX = L("सन्ध्या दीप लेसू", "संध्या दीप जलाएँ", "Light the evening lamp")
    fun starts(t: String, lang: String) = when (lang) { "en" -> "$t begins"; "mai" -> "$t शुरू"; else -> "$t शुरू" }
    fun ends(t: String, lang: String) = when (lang) { "en" -> "$t ends"; "mai" -> "$t समाप्त"; else -> "$t समाप्त" }
    fun tithiX(a: String, b: String, lang: String) = when (lang) { "en" -> "$a ends, $b begins"; "mai" -> "$a समाप्त, आब $b"; else -> "$a समाप्त, अब $b" }
    val cautX = L("आबसँ विवाह, गृह-प्रवेश, नव कीनबाक सन शुभ काज शुरू नहि करू", "अब से विवाह, गृह-प्रवेश, नई ख़रीद जैसे शुभ काम न शुरू करें", "From now, don't begin auspicious work like weddings, griha pravesh, new purchases")
    val clearX = L("आब शुभ काज कऽ सकैत छी", "अब शुभ काम कर सकते हैं", "Auspicious work is fine again")
    val parana = L("पारण", "पारण", "Parana")
    val paranaX = L("व्रत खोलबाक समय", "व्रत खोलने का समय", "Time to break the fast")
    fun inMin(d: Int, lang: String) = if (d < 60) when (lang) { "en" -> "in $d min"; "mai" -> "$d मिनटमे"; else -> "$d मिनट में" }
        else when (lang) { "en" -> "in ${d / 60}h ${d % 60}m"; "mai" -> "${d / 60} घं ${d % 60} मि मे"; else -> "${d / 60} घं ${d % 60} मि में" }
    val inCaution = L("भद्रामे", "भद्रा में", "in Bhadra")
    val now = L("अखन", "अभी", "Now")
    val time = L("समय", "समय", "Time")
    val good = L("शुभ समय", "शुभ समय", "good time")
    fun on(n: String, lang: String) = when (lang) { "en" -> "$n is on"; "mai" -> "$n चलि रहल अछि"; else -> "$n चल रही है" }
    val play = L("दिन चलाउ", "दिन चलाएँ", "Play the day")
    val gone = L("बीतल समय", "बीता समय", "time gone")
    val bhadraLegend = L("भद्रा — शुभ काज टारू", "भद्रा — शुभ काम टालें", "Bhadra — put off auspicious work")
    val diyaLegend = L("= अखन, घुसकाउ", "= अभी, खिसकाएँ", "= now, drag it")
    fun tillTmrw(t: String, lang: String) = when (lang) { "en" -> "till $t tmrw"; "mai" -> "काल्हि $t धरि"; else -> "कल $t तक" }
    val backToday = L("आइ पर", "आज पर", "Back to today")
    val calendar = L("कैलेंडर", "कैलेंडर", "Calendar")
    val calHint = L("तारीख छुऊ — ओहि पावनिक कार्ड ऊपर आबि जायत", "तारीख़ छुएँ — उस पर्व का कार्ड ऊपर आ जाता है", "tap a date — its festival card comes to the top")
    val coming = L("आबऽ वला पावनि", "आने वाले पर्व", "Coming festivals")
    val swipe = L("कार्ड घुसकाउ", "कार्ड खिसकाएँ", "swipe the cards")
    val all = L("सब", "सब", "All")
    val fest = L("पावनि", "पर्व", "Festival")
    val vrat = L("व्रत", "व्रत", "Vrat")
    val snan = L("स्नान-दान", "स्नान-दान", "Holy bath")
    val prev = L("पछिला", "पिछला", "Previous")
    val next = L("अगिला", "अगला", "Next")
    val today = L("आइ", "आज", "Today")
    fun inDays(n: Int, lang: String) = when (n) {
        0 -> today.pick(lang)
        1 -> L("काल्हि", "कल", "tomorrow").pick(lang)
        else -> when (lang) { "en" -> "in $n days"; "mai" -> "$n दिन बाद"; else -> "$n दिन बाद" }
    }
    val celebrated = L("मनौलहुँ", "मैंने मनाया", "I celebrated")
    val litDone = L("दीप लेसल · मनाओल", "दीप जला · मनाया", "Diya lit · celebrated")
    val remind = L("मोन पाड़ू", "याद दिलाएँ", "Remind me")
    val reminded = L("मोन रहत", "याद रहेगा", "Reminder on")
    val family = L("परिवारकेँ पठाउ", "परिवार को भेजें", "Send to family")
    val muhurat = L("शुभ मुहूर्त", "शुभ मुहूर्त", "Auspicious muhurat")
    val muhHint = L("संस्कार छुऊ — शुभ दिन निकलि आओत", "संस्कार छुएँ — शुभ दिन निकल आएँगे", "tap a ceremony — its good days grow out")
    fun goodDays(n: Int, m: Int, lang: String) = when (lang) { "en" -> "$n good days · $m months"; "mai" -> "$n शुभ दिन · $m मास"; else -> "$n शुभ दिन · $m महीने" }
    fun days(n: Int, lang: String) = when (lang) { "en" -> "$n days"; else -> "$n दिन" }
    val nextLbl = L("अगिला", "अगला", "next")
    val tithiDays = L("तिथि", "तिथि", "tithi")
    val panchakLegend = L("पंचक", "पंचक", "Panchak")
}

// ───────────────────────── the day's events, from the data ─────────────────────────

internal enum class EvIcon { SUN, MOON, CAUTION, CHECK, PARANA }

internal data class VEv(val m: Int, val icon: EvIcon, val c: Tri3, val title: String, val sub: String, val main: Boolean = false)

/** A stretch of the day under a caution (Bhadra, Panchak), in minutes of the day. */
internal data class VBand(val start: Int, val end: Int, val name: String)

internal fun dayEvents(p: Panchang, x: PDay, lang: String): Pair<List<VEv>, List<VBand>> {
    val out = mutableListOf<VEv>()
    out += VEv(x.sunrise, EvIcon.SUN, SUNRISE_C, P10.sunrise.pick(lang), P10.sunriseX.pick(lang))
    val next = p.day(x.date.plusDays(1))
    x.tithiEndAbs?.takeIf { it in 0 until 1440 }?.let { en ->
        val nt = next?.tithi?.pick(lang).orEmpty()
        val big = next != null && (next.tithiN == 15 || next.tithiN == 30) || x.events.any { it.major }
        out += VEv(en, EvIcon.MOON, TITHI_C, P10.starts(nt, lang), P10.tithiX(x.tithi.pick(lang), nt, lang), main = big)
    }
    val bands = mutableListOf<VBand>()
    x.cautions().forEach { c ->
        val name = c.e.n?.pick(lang)?.short().orEmpty().ifEmpty { P10.inCaution.pick(lang) }
        val s = c.start; val e = c.end
        if (s in 0 until 1440) out += VEv(s, EvIcon.CAUTION, CAUT_C, P10.starts(name, lang), P10.cautX.pick(lang))
        if (e in 1 until 1440) out += VEv(e, EvIcon.CHECK, CLEAR_C, P10.ends(name, lang), P10.clearX.pick(lang))
        val a = max(0, s); val b = min(1440, e)
        if (b > a) bands += VBand(a, b, name)
    }
    x.events.filter { it.c == "parana" && it.at.isNotEmpty() }.forEach { e ->
        val m = e.at[0]
        if (m in 0 until 1440) out += VEv(m, EvIcon.PARANA, PARANA_C, P10.parana.pick(lang), e.t.pick(lang).ifEmpty { P10.paranaX.pick(lang) })
    }
    out += VEv(x.sunset, EvIcon.SUN, SUNSET_C, P10.sunset.pick(lang), P10.sunsetX.pick(lang))
    return out.sortedBy { it.m } to bands
}

// ───────────────────────── the festival deck, from the data ─────────────────────────

internal data class FEntry(val date: LocalDate, val cat: String, val title: String, val steps: List<String>, val motif: String)

private fun motifOf(t: String, cat: String): String = when {
    t.contains("पूर्णिमा") -> "full"
    t.contains("अमावस्या") || t.contains("अमावास्या") -> "newm"
    t.contains("एकादशी") -> "lotus"
    t.contains("चतुर्थी") || t.contains("गणेश") -> "modak"
    t.contains("प्रदोष") || t.contains("शिव") -> "trishul"
    t.contains("विश्वकर्मा") -> "gear"
    t.contains("गणतंत्र") || t.contains("स्वतंत्रता") -> "flag"
    t.contains("संक्रान्ति") || t.contains("संक्रांति") || t.contains("छठ") || t.contains("सूर्य") -> "sun"
    cat == "snan" -> "wave"
    cat == "vrat" -> "lotus"
    else -> "sun"
}

/** Every day from [from] with a festival, a vrat or a holy bath, as one card each. */
internal fun deckEntries(p: Panchang, from: LocalDate, lang: String): List<FEntry> =
    p.days.values.filter { !it.date.isBefore(from) }.sortedBy { it.date }.mapNotNull { x ->
        val cat = listOf("fest", "vrat", "snan").firstOrNull { c -> x.events.any { it.c == c } } ?: return@mapNotNull null
        val heads = x.events.filter { it.c == cat }
        // "संक्रान्ति" alone says little when its own name is there too: keep the longest names first.
        val names = heads.map { it.t.pick(lang).short() }.distinct().sortedByDescending { it.length }.take(2)
        val title = names.joinToString(" · ")
        val info = FEST_INFO[x.date]
        val steps = info?.steps?.map { it.first.pick(lang) + " — " + it.second.pick(lang) }
            ?: (x.events.filter { it !in heads && it.c in setOf("vrat", "puja", "snan", "fest", "parana", "info") }.map { it.t.pick(lang).short() } +
                heads.drop(2).map { it.t.pick(lang).short() }).distinct().take(3).ifEmpty { listOf("${x.tithi.pick(lang)} · ${x.paksha.pick(lang).short()}") }
        FEntry(x.date, cat, title, steps.take(3), motifOf(heads.joinToString(" ") { it.t.hi.orEmpty() }, cat))
    }

private fun catsOf(x: PDay?): Set<String> = x?.events?.map { it.c }?.filter { it in setOf("fest", "vrat", "snan") }?.toSet() ?: emptySet()

// ───────────────────────── the tab ─────────────────────────

/** The Panchang tab. [today] and [nowMinutes] can be fixed for screen checks; [start] opens a part. */
@Composable
fun PanchangTab(
    onOpenPujas: () -> Unit,
    onOpenBook: (String) -> Unit,
    onAskPandit: () -> Unit,
    today: LocalDate = LocalDate.now(),
    nowMinutes: Int? = null,
    start: String? = null,
) {
    val ctx = LocalContext.current
    val data by produceState<Panchang?>(null) { value = withContext(Dispatchers.IO) { Panchang.get(ctx) } }
    Box(Modifier.fillMaxSize().background(PageBg)) {
        val p = data ?: return@Box
        val lang = appLanguage()
        val day0 = p.clamp(today)
        val realNow by produceState(nowMinutes ?: LocalTime.now().let { it.hour * 60 + it.minute }, nowMinutes) {
            while (nowMinutes == null) { delay(30_000); value = LocalTime.now().let { it.hour * 60 + it.minute } }
        }
        val jan15 = LocalDate.of(2027, 1, 15)
        var sel by remember { mutableStateOf(day0) }
        val entries = remember(p, day0, lang) { deckEntries(p, day0, lang) }
        var flt by remember { mutableStateOf("all") }
        var deckDate by remember { mutableStateOf(if (start == "cal" || start == "deck") jan15 else entries.firstOrNull()?.date ?: day0) }
        var cm by remember { mutableStateOf(YearMonth.from(deckDate)) }
        var muhOpen by remember { mutableStateOf(if (start == "muhurat" || start == "sharemu") "विवाह" else null) }
        val muhPick = remember { mutableStateMapOf<String, LocalDate>().apply { if (start == "muhurat" || start == "sharemu") put("विवाह", LocalDate.of(2027, 2, 11)) } }
        var chatOpen by remember { mutableStateOf(start == "ask") }
        var toast by remember { mutableStateOf<String?>(null) }
        var share by remember { mutableStateOf<ShareReq?>(null) }
        var bells by remember { mutableStateOf(PanchangPrefs.bells(ctx)) }
        var lit by remember { mutableStateOf(PanchangPrefs.lit(ctx)) }
        var asked by remember { mutableStateOf(false) }
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        val toggleBell: (LocalDate) -> Unit = { d ->
            val adding = d !in bells
            bells = if (adding) bells + d else bells - d
            PanchangPrefs.setBells(ctx, bells)
            PanchangAlarms.schedule(ctx)
            if (adding && Build.VERSION.SDK_INT >= 33 && !PanchangAlarms.canNotify(ctx) && !asked) {
                asked = true
                runCatching { permission.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
        LaunchedEffect(lang) { PanchangPrefs.setLang(ctx, lang) }
        LaunchedEffect(toast) { if (toast != null) { delay(2100); toast = null } }

        val list = rememberLazyListState(
            initialFirstVisibleItemIndex = when (start) { "cal" -> 2; "deck" -> 4; "muhurat", "sharemu" -> 6; else -> 0 },
        )
        val scope = rememberCoroutineScope()
        // The graphics on screen, kept as layers so "the whole graphic" can be sent as a picture.
        val dayLayer = rememberGraphicsLayer()
        val deckLayer = rememberGraphicsLayer()
        val muhLayers = remember { mutableStateMapOf<String, GraphicsLayer>() }

        // A tapped notification opens its day.
        val link = PanchangLink.date.value
        LaunchedEffect(link) {
            if (link != null) { sel = p.clamp(link); chatOpen = false; list.scrollToItem(0); PanchangLink.date.value = null }
        }
        if (chatOpen || share != null) BackHandler { if (share != null) share = null else chatOpen = false }

        val dayX = p.day(sel) ?: p.day(day0)!!
        LaunchedEffect(start) {
            if (start == "share") share = ShareReq.Day(dayX, full = true)
            if (start == "sharemu") { delay(300); share = ShareReq.Muh(p.muhurat.first { it.key == "विवाह" }, LocalDate.of(2027, 2, 11), "all") }
        }
        val pickDate: (LocalDate) -> Unit = { k ->
            val i = entries.indexOfFirst { !it.date.isBefore(k) }
            if (i >= 0) {
                val e = entries[i]
                if (flt != "all" && e.cat != flt) flt = "all"
                deckDate = e.date
                cm = YearMonth.from(e.date)
            }
        }

        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 26.dp)) {
            item { TopBar10(lang) { chatOpen = true } }
            item {
                DayVine(
                    p, dayX, lang, isToday = sel == day0, realNow = realNow, layer = dayLayer,
                    onSend = { share = ShareReq.Day(dayX, full = false) },
                    onToday = { sel = day0 },
                )
            }
            item { Sec10(P10.calendar.pick(lang), P10.calHint.pick(lang)) }
            item {
                Calendar10(
                    p, lang, day0, cm, deckDate,
                    onMonth = { m -> if (p.days.keys.any { YearMonth.from(it) == m }) cm = m },
                    onPick = pickDate,
                )
            }
            item { Sec10(P10.coming.pick(lang), P10.swipe.pick(lang)) { DiyaCount(lit.count { d -> entries.any { it.date == d } }, entries.size.coerceAtMost(99), lang) } }
            item {
                Deck(
                    entries, lang, day0, flt, deckDate, bells, lit, deckLayer,
                    onFilter = { f ->
                        flt = f
                        val l = entries.filter { f == "all" || it.cat == f }
                        if (l.none { it.date == deckDate }) (l.firstOrNull { it.date.isAfter(deckDate) } ?: l.lastOrNull())?.let { deckDate = it.date; cm = YearMonth.from(it.date) }
                    },
                    onShow = { d -> deckDate = d; cm = YearMonth.from(d) },
                    onBell = toggleBell,
                    onLit = { d -> lit = lit + d; PanchangPrefs.setLit(ctx, lit) },
                    onSend = { e -> share = ShareReq.Fest(e) },
                )
            }
            item { Sec10(P10.muhurat.pick(lang), P10.muhHint.pick(lang)) }
            item {
                Column {
                    val keys = listOf("विवाह", "उपनयन", "द्विरागमन", "मुण्डन", "गृहप्रवेश")
                    val ms = keys.mapNotNull { k -> p.muhurat.firstOrNull { it.key == k } } + p.muhurat.filter { it.key !in keys }
                    ms.forEachIndexed { i, m ->
                        val layer = rememberGraphicsLayer()
                        SideEffect { muhLayers[m.key] = layer }
                        CeremonyCard(
                            m, lang, day0, down = i % 2 == 0, open = muhOpen == m.key, picked = muhPick[m.key], bells = bells, layer = layer,
                            onToggle = { muhOpen = if (muhOpen == m.key) null else m.key },
                            onPick = { d -> muhPick[m.key] = d },
                            onBell = toggleBell,
                            onSend = { d, scope0 -> share = ShareReq.Muh(m, d, scope0) },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            toast != null, enter = fadeIn() + slideInVertically { it }, exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
        ) {
            Text(
                toast.orEmpty(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp).clip(CircleShape).background(PDeep).padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }

        ShareSheet(
            share, lang, p,
            sourceOf = { r ->
                when (r) {
                    is ShareReq.Day -> dayLayer
                    is ShareReq.Fest -> deckLayer
                    is ShareReq.Muh -> muhLayers[r.m.key]
                }
            },
            onClose = { share = null },
            onToast = { toast = it },
        )

        AnimatedVisibility(chatOpen, enter = slideInVertically(tween(450)) { it }, exit = slideOutVertically(tween(350)) { it }) {
            ChatSheet(
                p, lang, day0, bells, toggleBell,
                preset = if (start == "ask") listOf(P4.sg[1].first.pick(lang), P4.fu[PKind.VRAT]!![0].pick(lang), "holli kab hai") else emptyList(),
                onClose = { chatOpen = false }, onAskPandit = onAskPandit,
                onCalendar = { d ->
                    chatOpen = false; pickDate(d); cm = YearMonth.from(d)
                    scope.launch { delay(300); list.animateScrollToItem(2) }
                },
            )
        }
    }
}

@Composable
private fun TopBar10(lang: String, onAsk: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(PTx.title.pick(lang), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = PInk, modifier = Modifier.weight(1f))
        Row(
            Modifier.shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White).clickable(onClick = onAsk).padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlyphView(Glyph.DIYA, Color(0xFFE8941C), 16.dp)
            Spacer(Modifier.width(6.dp))
            Text(P10.ask.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PInk2)
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(24.dp).clip(CircleShape).background(PDeep), contentAlignment = Alignment.Center) { GlyphView(Glyph.MIC, PGold, 13.dp) }
        }
    }
}

@Composable
private fun Sec10(title: String, small: String, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = PInk)
        Spacer(Modifier.width(8.dp))
        Text(small, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PMuted, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing()
    }
}

@Composable
private fun DiyaCount(n: Int, total: Int, lang: String) {
    Row(
        Modifier.clip(CircleShape).background(Color(0xFFFFF3C4)).padding(start = 4.dp, end = 8.dp, top = 1.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(13.dp, 15.dp)) { drawDiya(n > 0) }
        Text(" $n/$total", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF7A4A00))
    }
}

/** The small diya of the deck: lit (flame) or not (a wick). In a 16 × 18 box. */
internal fun DrawScope.drawDiya(lit: Boolean) {
    dsScale(size.width / 16f, size.height / 18f, Offset.Zero) {
        drawPath(Path().apply { moveTo(1f, 10f); quadraticTo(8f, 18f, 15f, 10f); close() }, if (lit) Color(0xFFE07A2B) else Color(0xFFB9BFCC))
        if (lit) {
            drawPath(Path().apply { moveTo(8f, 1f); cubicTo(11f, 5f, 11f, 8f, 8f, 9.5f); cubicTo(5f, 8f, 5f, 5f, 8f, 1f); close() }, Color(0xFFFFC93C))
            drawPath(Path().apply { moveTo(8f, 4.5f); cubicTo(9f, 6f, 9f, 7.5f, 8f, 8.2f); cubicTo(7f, 7.5f, 7f, 6f, 8f, 4.5f); close() }, Color(0xFFFFF3B0))
        } else drawLine(Color(0xFF8A93A8), Offset(8f, 6.5f), Offset(8f, 9.5f), 1.2f)
    }
}

/** Records what a composable draws into [layer] (to send it as a picture later) and draws it. */
internal fun Modifier.recordInto(layer: GraphicsLayer) = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

/** A colour with most of its colour taken out (the passed events of the day). */
private fun Color.faded(): Color {
    val l = luminance()
    val g = Color(l, l, l, alpha)
    return lerp(g, this, .35f)
}

// ───────────────────────── 1 · the day: one vine ─────────────────────────

/** The lit part of a moon of radius [r] at [c], [f] 0…1 lit, growing on the right when [wax]. */
internal fun moonLitPath(c: Offset, r: Float, f: Float, wax: Boolean): Path {
    val p = Path()
    if (f >= .995f) { p.addOval(Rect(c, r)); return p }
    if (f <= .005f) return p
    val rx = abs(2 * f - 1) * r
    val outer = Rect(c.x - r, c.y - r, c.x + r, c.y + r)
    val inner = Rect(c.x - rx, c.y - r, c.x + rx, c.y + r)
    // the lit half of the rim, then back along the terminator (an ellipse)
    if (wax) {
        p.arcTo(outer, -90f, 180f, true)
        p.arcTo(inner, 90f, if (f > .5f) 180f else -180f, false)
    } else {
        p.arcTo(outer, -90f, -180f, true)
        p.arcTo(inner, 90f, if (f > .5f) -180f else 180f, false)
    }
    p.close()
    return p
}

@Composable
private fun DayVine(
    p: Panchang, x: PDay, lang: String, isToday: Boolean, realNow: Int, layer: GraphicsLayer,
    onSend: () -> Unit, onToday: () -> Unit,
) {
    val (evs, bands) = remember(x, lang) { dayEvents(p, x, lang) }
    var now by remember(x) { mutableIntStateOf(if (isToday) realNow else max(0, x.sunrise - 60)) }
    var scrub by remember(x) { mutableStateOf(false) }
    var playing by remember(x) { mutableStateOf(false) }
    LaunchedEffect(realNow, isToday) { if (isToday && !scrub && !playing) now = realNow }
    val open = remember(x) { mutableStateMapOf<Int, Boolean>() }
    val hits = remember(x) { evs.map { Animatable(1f) } }
    val scope = rememberCoroutineScope()
    fun setNow(m: Int, fromPlay: Boolean) {
        val was = now
        now = m
        if (fromPlay) evs.forEachIndexed { i, e -> if (was < e.m && m >= e.m) scope.launch { hits[i].snapTo(.9f); hits[i].animateTo(1f, spring(dampingRatio = .35f, stiffness = 500f)) } }
    }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        val t0 = withFrameMillis { it }
        while (playing) {
            val k = min(1f, (withFrameMillis { it } - t0) / 8000f)
            setNow(((360 + k * 1060) / 5).roundToInt() * 5, true)
            if (k >= 1f) playing = false
        }
    }

    val next = p.day(x.date.plusDays(1))
    val changeAt = x.tithiEndAbs?.takeIf { it in 0 until 1440 }
    val after = changeAt != null && now >= changeAt
    val tName = if (after) next?.tithi?.pick(lang).orEmpty() else x.tithi.pick(lang)
    val tEm = when {
        changeAt != null && !after -> if (lang == "en") "→ ${next?.tithi?.pick(lang)} ${clk(changeAt)}" else "→ ${clk(changeAt)} ${next?.tithi?.pick(lang)}"
        after -> next?.tithiEndAbs?.let { P10.tillTmrw(clk(it), lang) } ?: ""
        else -> x.tithiEndAbs?.let { P10.tillTmrw(clk(it), lang) } ?: ""
    }
    val lit = if (after) next?.lit ?: x.lit else x.lit
    val wax = if (after) next?.shukla ?: x.shukla else x.shukla
    val mainEv = x.events.firstOrNull { it.major }

    val anim = rememberInfiniteTransition(label = "vine")
    val clock by anim.animateFloat(0f, 3600f, infiniteRepeatable(tween(3_600_000, easing = LinearEasing)), label = "clock")

    Column(
        Modifier
            .padding(horizontal = 12.dp)
            .fillMaxWidth()
            .shadow(20.dp, RoundedCornerShape(28.dp), spotColor = Color(0xFF2A1F6E))
            .recordInto(layer)
            .clip(RoundedCornerShape(28.dp))
            .background(Color.White),
    ) {
        // ── the night header: date, tithi, the day's vrat, the moon ──
        Box(
            Modifier
                .fillMaxWidth()
                .background(Brush.radialGradient(0f to Color(0xFF3B2F8F), .45f to Color(0xFF1F1A5C), 1f to Night10, center = Offset(900f, 0f), radius = 1100f))
                .drawBehind {
                    // the dashed gold and saffron edge
                    val h = 6.dp.toPx(); val y = size.height - h
                    var xx = 0f; var k = 0
                    val u = 4.dp.toPx() / 4f
                    while (xx < size.width) {
                        drawRect((if (k % 2 == 0) PGold2 else Color(0xFFF07B2B)).copy(alpha = .9f), Offset(xx, y), Size(8 * u, h))
                        xx += 12 * u; k++
                    }
                }
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${x.weekday.pick(lang)} · ${dateLabel(x.date, lang, true)}", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = .75f), letterSpacing = .3.sp,
                    )
                    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)) {
                        Text(
                            tName, fontFamily = TiroFamily, fontSize = 31.sp, lineHeight = 36.sp, maxLines = 1,
                            style = TextStyle(brush = Brush.horizontalGradient(listOf(Color.White, Color(0xFFFFE3A3)))),
                        )
                        Text(tEm, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = PGold, maxLines = 1, modifier = Modifier.padding(start = 4.dp, bottom = 5.dp))
                    }
                    if (mainEv != null) {
                        Text(
                            "★ " + (if (isToday) "${P10.today.pick(lang)} " else "") + mainEv.t.pick(lang).short(),
                            fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF3A2600), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.shadow(6.dp, CircleShape, spotColor = Color(0xFFF2B544)).clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(PGold, Color(0xFFF2B544)))).padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
                Canvas(Modifier.size(84.dp)) {
                    val k = size.width / 84f
                    val c = Offset(42 * k, 42 * k)
                    dsRotate(clock * 12f % 360f, c) {
                        for (i in 0 until 16) dsRotate(i * 22.5f, c) {
                            drawPath(Path().apply { moveTo(42 * k, 4 * k); lineTo(44 * k, 14 * k); lineTo(40 * k, 14 * k); close() }, Color(0xFFF2B544).copy(alpha = if (i % 2 == 1) .45f else .8f))
                        }
                    }
                    drawCircle(Color(0xFFFFE3A3).copy(alpha = .18f), 27 * k, c)
                    drawCircle(Color(0xFF3A3474), 22 * k, c)
                    drawPath(moonLitPath(c, 22 * k, lit, wax), Color(0xFFFFE9A8))
                    if (lit > .5f) {
                        drawCircle(Color(0xFFF2D27A).copy(alpha = .7f), 3.2f * k, Offset(35 * k, 37 * k))
                        drawCircle(Color(0xFFF2D27A).copy(alpha = .7f), 2.4f * k, Offset(48 * k, 48 * k))
                        drawCircle(Color(0xFFF2D27A).copy(alpha = .7f), 1.6f * k, Offset(46 * k, 33 * k))
                    }
                }
            }
            Row(Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-6).dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!isToday) Chip10("‹ " + P10.backToday.pick(lang), onToday)
                Chip10("📷 " + P10.send.pick(lang), onSend)
            }
        }

        // ── the vine ──
        val ys = remember(x) { mutableStateMapOf<Int, Float>() }
        var vineCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        var vineH by remember { mutableFloatStateOf(0f) }
        val density = LocalDensity.current
        fun yOf(m: Int): Float {
            val t = evs.map { it.m }
            val y = t.indices.map { ys[it] ?: return 0f }
            val top = with(density) { 4.dp.toPx() }
            if (m <= t[0]) return max(top, y[0] - (t[0] - m).toFloat() / max(1, t[0] - 300) * (y[0] - top))
            for (i in 0 until t.size - 1) if (m <= t[i + 1]) return y[i] + (y[i + 1] - y[i]) * (m - t[i]) / max(1, t[i + 1] - t[i]).toFloat()
            return min(vineH - with(density) { 6.dp.toPx() }, y.last() + (m - t.last()).toFloat() / max(1, 1440 - t.last()) * with(density) { 28.dp.toPx() })
        }
        val ni = evs.indexOfFirst { it.m > now }
        Box(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { vineCoords = it; vineH = it.size.height.toFloat() }
                .drawBehind { drawVine(evs, bands, ys, now, clock, ::yOf) },
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp)) {
                evs.forEachIndexed { i, e ->
                    val done = e.m <= now
                    val inB = bands.any { e.m > it.start && e.m < it.end }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp)
                            .onGloballyPositioned { lc -> vineCoords?.let { vc -> ys[i] = vc.localPositionOf(lc, Offset.Zero).y + lc.size.height / 2f } },
                        horizontalArrangement = if (i % 2 == 1) Arrangement.End else Arrangement.Start,
                    ) {
                        EvCard(
                            e, lang, done = done, next = i == ni, inBand = inB, bandName = bands.firstOrNull { e.m > it.start && e.m < it.end }?.name,
                            tag = when { done -> "✓"; i == ni -> P10.inMin(e.m - now, lang); else -> null },
                            open = open[i] == true, hit = hits[i].value,
                        ) { open[i] = open[i] != true }
                    }
                }
            }
            // the diya can be dragged along the vine
            Box(
                Modifier.align(Alignment.Center).width(46.dp).fillMaxHeight().pointerInput(evs) {
                    fun mAt(y: Float): Int {
                        var best = 300; var bd = Float.MAX_VALUE
                        var m = 300
                        while (m <= 1440) { val d = abs(yOf(m) - y); if (d < bd) { bd = d; best = m }; m += 5 }
                        return best
                    }
                    detectVerticalDragGestures(
                        onDragStart = { o -> playing = false; scrub = true; setNow(mAt(o.y), true) },
                        onDragEnd = { scrub = false },
                        onDragCancel = { scrub = false },
                    ) { change, _ -> change.consume(); setNow(mAt(change.position.y), true) }
                },
            )
        }

        // ── now, play, back to now ──
        val inBand = bands.firstOrNull { now >= it.start && now < it.end }
        FlowRow2(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)) {
            Row(Modifier.weight(1f, fill = false).padding(end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(16.dp, 18.dp)) { drawDiya(true) }
                Text(
                    androidx.compose.ui.text.buildAnnotatedString {
                        append(" ${if (now == realNow && isToday) P10.now.pick(lang) else P10.time.pick(lang)} ")
                        withStyle2(Color(0xFFF07B2B)) { append("${clk(now)} ${partOf(now, lang)}") }
                        append(" · ")
                        if (inBand != null) withStyle2(Color(0xFFB7791F)) { append(P10.on(inBand.name, lang)) } else withStyle2(Color(0xFF1F9A55)) { append(P10.good.pick(lang)) }
                    },
                    fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = PInk,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "▶ " + P10.play.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                    modifier = Modifier.clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFF3B2F8F), Color(0xFF5B45C8)))).clickable { playing = true }.padding(horizontal = 10.dp, vertical = 5.dp),
                )
                Text(
                    "↺ " + P10.now.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF3B2F8F),
                    modifier = Modifier.clip(CircleShape).background(Color(0xFFF1EEFF)).clickable { playing = false; now = if (isToday) realNow else max(0, x.sunrise - 60) }.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
        Row(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Legend(P10.gone.pick(lang)) { drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFF2B544), PGold)), cornerRadius = CornerRadius(3.dp.toPx())) }
            Legend(P10.bhadraLegend.pick(lang)) {
                var xx = 0f; var k = 0
                while (xx < size.width) { drawRect(if (k % 2 == 0) Color(0xFFF2A007) else Color(0xFFFFE08A), Offset(xx, 0f), Size(3.dp.toPx(), size.height)); xx += 3.dp.toPx(); k++ }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(11.dp, 12.dp)) { drawDiya(true) }
                Text(" " + P10.diyaLegend.pick(lang), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PMuted, maxLines = 1)
            }
        }
    }
}

private inline fun androidx.compose.ui.text.AnnotatedString.Builder.withStyle2(c: Color, block: androidx.compose.ui.text.AnnotatedString.Builder.() -> Unit) {
    val i = pushStyle(androidx.compose.ui.text.SpanStyle(color = c))
    block()
    pop(i)
}

/** A row that puts its second part on the next line when there is no room. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRow2(modifier: Modifier, content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(modifier, verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
private fun Legend(text: String, swatch: DrawScope.() -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(18.dp, 5.dp).clip(RoundedCornerShape(3.dp))) { swatch() }
        Text(" $text", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PMuted, maxLines = 1)
    }
}

@Composable
internal fun Chip10(text: String, onClick: () -> Unit) {
    Text(
        text, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
        modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = .13f)).border(1.dp, Color.White.copy(alpha = .27f), CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

private fun DrawScope.drawVine(evs: List<VEv>, bands: List<VBand>, ys: Map<Int, Float>, now: Int, clock: Float, yOf: (Int) -> Float) {
    if (evs.indices.any { ys[it] == null }) return
    val x = size.width / 2
    val end = size.height - 4.dp.toPx()
    drawLine(Color(0xFFE3E6F0), Offset(x, 0f), Offset(x, end), 4.dp.toPx(), cap = StrokeCap.Round)
    for (b in bands) {
        val y0 = yOf(b.start); val y1 = yOf(b.end)
        if (y1 <= y0) continue
        val r = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(x - 6.dp.toPx(), y0, x + 6.dp.toPx(), y1, CornerRadius(6.dp.toPx()))) }
        clipPath(r) {
            drawRect(Color(0xFFFFE08A), Offset(x - 6.dp.toPx(), y0), Size(12.dp.toPx(), y1 - y0))
            val step = 8.dp.toPx()
            var yy = y0 - 12.dp.toPx()
            while (yy < y1 + 12.dp.toPx()) {
                drawLine(Color(0xFFF2A007), Offset(x - 8.dp.toPx(), yy), Offset(x + 8.dp.toPx(), yy + 16.dp.toPx()), 3.5.dp.toPx())
                yy += step
            }
        }
    }
    val yN = yOf(now)
    drawLine(Color(0xFFF2B544).copy(alpha = .3f), Offset(x, 0f), Offset(x, yN), 9.dp.toPx(), cap = StrokeCap.Round)
    drawLine(Brush.verticalGradient(listOf(Color(0xFFFFE3A3), PGold2), 0f, max(1f, yN)), Offset(x, 0f), Offset(x, yN), 4.dp.toPx(), cap = StrokeCap.Round)
    drawLine(
        Color.White, Offset(x, 0f), Offset(x, yN), 1.6.dp.toPx(), cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5.dp.toPx(), 8.dp.toPx()), -(clock * 23f % 9.5f).dp.toPx()),
    )
    // a branch from the vine to each card, and a bead on the vine
    val cardW = 142.dp.toPx(); val pad = 10.dp.toPx()
    evs.forEachIndexed { i, e ->
        val y = ys[i]!!
        val done = e.m <= now
        val cx = if (i % 2 == 1) size.width - pad - cardW else pad + cardW
        drawLine(
            e.c.c2.copy(alpha = if (done) 1f else .7f), Offset(x, y), Offset(cx, y), 2.6.dp.toPx(), cap = StrokeCap.Round,
            pathEffect = if (done) null else PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx())),
        )
        val r = (if (e.main) 8 else 6.5f).toFloat().dp.toPx()
        drawCircle(if (done) e.c.c2 else Color.White, r, Offset(x, y))
        drawCircle(e.c.c2, r, Offset(x, y), style = Stroke(2.6.dp.toPx()))
        if (e.main) {
            val q = (clock % 2f) / 2f
            val rr = (9 + 7 * sin(q * PI).toFloat()).dp.toPx()
            drawCircle(PGold2.copy(alpha = 1 - sin(q * PI).toFloat()), rr, Offset(x, y), style = Stroke(2.dp.toPx()))
        }
    }
    // a comet running from the moon down to "now"
    if (yN > 20.dp.toPx()) {
        for ((r, o, lag) in listOf(Triple(4.5f, 1f, 0f), Triple(3f, .6f, .08f), Triple(2f, .35f, .16f))) {
            val q = (((clock - lag) % 1.8f) + 1.8f) % 1.8f / 1.8f
            val e = q * q * (3 - 2 * q)
            val a = o * when { q < .1f -> q / .1f; q > .85f -> (1 - q) / .15f; else -> 1f }
            val c = Offset(x, yN * e)
            drawCircle(if (lag == 0f) Color.White.copy(alpha = a) else PGold.copy(alpha = a), r.dp.toPx(), c)
            if (lag == 0f) drawCircle(PGold2.copy(alpha = a), r.dp.toPx(), c, style = Stroke(1.6.dp.toPx()))
        }
    }
    // the diya = now
    val inB = bands.any { now >= it.start && now < it.end }
    translate(x, yN) {
        val d = 1.dp.toPx()
        val pulse = (12 + 5 * sin((clock % 1.6f) / 1.6f * PI).toFloat()) * d
        drawCircle((if (inB) Color(0xFFFFB020) else Color(0xFFFFD23F)).copy(alpha = .3f), pulse, Offset.Zero)
        val bowl = Path().apply { moveTo(-10 * d, 2 * d); quadraticTo(0f, 12 * d, 10 * d, 2 * d); close() }
        drawPath(bowl, Color(0xFFB8502A)); drawPath(bowl, Color(0xFF7A2E10), style = Stroke(d))
        val fl = 1f + .1f * sin((clock % .8f) / .8f * 2 * PI).toFloat()
        dsScale(1f / fl * 1.0f, fl, Offset(0f, d)) {
            drawPath(Path().apply { moveTo(0f, -12 * d); cubicTo(4 * d, -6 * d, 4 * d, -d, 0f, d); cubicTo(-4 * d, -d, -4 * d, -6 * d, 0f, -12 * d); close() }, Color(0xFFFFB020))
            drawPath(Path().apply { moveTo(0f, -7 * d); cubicTo(1.6f * d, -4 * d, 1.6f * d, -1.5f * d, 0f, 0f); cubicTo(-1.6f * d, -1.5f * d, -1.6f * d, -4 * d, 0f, -7 * d); close() }, Color(0xFFFFF3B0))
        }
    }
}

@Composable
private fun EvCard(
    e: VEv, lang: String, done: Boolean, next: Boolean, inBand: Boolean, bandName: String?, tag: String?, open: Boolean, hit: Float,
    onClick: () -> Unit,
) {
    val c1 = if (done) e.c.c1.faded() else e.c.c1
    val c2 = if (done) e.c.c2.faded() else e.c.c2
    val c3 = if (done) e.c.c3.faded() else e.c.c3
    val shape = RoundedCornerShape(16.dp)
    val bob = if (next) rememberInfiniteTransition(label = "tg").animateFloat(0f, -2f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "b").value else 0f
    Box(Modifier.width(142.dp).graphicsLayer { scaleX = hit; scaleY = hit }) {
        Column(
            Modifier
                .padding(top = 2.dp)
                .fillMaxWidth()
                .graphicsLayer { alpha = if (done) .72f else 1f }
                .then(if (next) Modifier.drawBehind { drawRoundRect(c2.copy(alpha = .3f), Offset(-3.dp.toPx(), -3.dp.toPx()), Size(size.width + 6.dp.toPx(), size.height + 6.dp.toPx()), CornerRadius(19.dp.toPx())) } else Modifier)
                .shadow(5.dp, shape, spotColor = c3)
                .clip(shape)
                .background(if (e.main && !done) Brush.linearGradient(listOf(Color(0xFFFFE9A8), Color(0xFFFFF6DC))) else Brush.linearGradient(listOf(mix(c1, .45f), mix(c1, .14f))))
                .border(if (e.main && !done) 2.dp else 1.5.dp, if (e.main && !done) PGold2 else mix(c2, .4f), shape)
                .clickable(onClick = onClick)
                .padding(start = 9.dp, end = 9.dp, top = 7.dp, bottom = 7.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(24.dp).shadow(2.dp, CircleShape, spotColor = c3).clip(CircleShape).background(c2), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(13.dp)) { drawEvIcon(e.icon) }
                }
                Spacer(Modifier.width(6.dp))
                Text(clk(e.m), fontSize = 18.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, color = c3, letterSpacing = (-.3).sp)
                Spacer(Modifier.width(5.dp))
                Text(partOf(e.m, lang), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = c2)
            }
            Text(e.title, fontSize = 12.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold, color = PInk, modifier = Modifier.padding(top = 4.dp, end = if (e.main) 12.dp else 0.dp))
            if (open) {
                Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(1.dp).drawBehind {
                    drawLine(mix(c2, .4f), Offset.Zero, Offset(size.width, 0f), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
                })
                Text(e.sub, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = PInk2, modifier = Modifier.padding(top = 4.dp))
            }
        }
        if (e.main) Text("★", fontSize = 14.sp, color = PGold2, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 4.dp))
        if (tag != null) {
            Text(
                tag, fontSize = 9.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = (-8).dp, y = (-6).dp + bob.dp).clip(CircleShape)
                    .background(if (done) Color(0xFF8A93A8) else c2).padding(horizontal = 7.dp, vertical = 1.dp),
            )
        }
        if (inBand && bandName != null) {
            Text(
                "⚠ ${if (lang == "en") "in $bandName" else "$bandName में"}", fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF6E4508),
                modifier = Modifier.align(Alignment.BottomStart).offset(x = (-6).dp, y = 6.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFFFE08A))
                    .border(1.dp, Color(0xFFE9A80C), RoundedCornerShape(8.dp)).padding(horizontal = 5.dp),
            )
        }
    }
}

/** The white sign in an event's circle, in a 24 box. */
private fun DrawScope.drawEvIcon(i: EvIcon) {
    val k = size.width / 24f
    val w = Color.White
    when (i) {
        EvIcon.SUN -> {
            drawCircle(w, 5 * k, center)
            for (a in 0 until 8) {
                val t = a * PI / 4
                drawLine(w, Offset((12 + 8.5 * cos(t)).toFloat() * k, (12 + 8.5 * sin(t)).toFloat() * k), Offset((12 + 11.5 * cos(t)).toFloat() * k, (12 + 11.5 * sin(t)).toFloat() * k), 2.4f * k, cap = StrokeCap.Round)
            }
        }
        EvIcon.MOON -> {
            drawCircle(w, 9 * k, center, style = Stroke(2f * k))
            drawPath(moonLitPath(center, 9 * k, .5f, true), w)
        }
        EvIcon.CAUTION -> {
            drawPath(Path().apply { moveTo(12 * k, 3 * k); lineTo(22 * k, 20 * k); lineTo(2 * k, 20 * k); close() }, w, style = Stroke(2.2f * k))
            drawLine(w, Offset(12 * k, 9 * k), Offset(12 * k, 14 * k), 2.4f * k, cap = StrokeCap.Round)
            drawCircle(w, 1.4f * k, Offset(12 * k, 17 * k))
        }
        EvIcon.CHECK -> drawPath(Path().apply { moveTo(5 * k, 12.5f * k); lineTo(10 * k, 17.5f * k); lineTo(19 * k, 7 * k) }, w, style = Stroke(3f * k, cap = StrokeCap.Round))
        EvIcon.PARANA -> {
            drawPath(Path().apply { moveTo(4 * k, 11 * k); lineTo(20 * k, 11 * k); quadraticTo(19 * k, 19 * k, 12 * k, 19 * k); quadraticTo(5 * k, 19 * k, 4 * k, 11 * k); close() }, w)
            drawLine(w, Offset(9 * k, 4 * k), Offset(10 * k, 8 * k), 2f * k, cap = StrokeCap.Round)
            drawLine(w, Offset(14 * k, 4 * k), Offset(14 * k, 8 * k), 2f * k, cap = StrokeCap.Round)
        }
    }
}
