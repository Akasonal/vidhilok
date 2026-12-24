package com.vidhilok.feature.home

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.TiroFamily
import com.vidhilok.core.designsystem.formatRupees
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Home (design home-cosmos-v6, "v17"): one dark sky with the day's moon, then calm ivory.
 * One accent (gold), ink for the main action; colour only where it means something.
 * All dates and times come from the Mithila Panchang and all prices from the server's price list.
 * Calls, questions and samuhik pujas have no server side yet: their buttons say so ([onSoon]).
 */

internal object HC {
    val ink = Color(0xFF1C1A26); val ink2 = Color(0xFF6B6577); val ink3 = Color(0xFF7F7889)
    val line = Color(0xFFEEE7DC); val ivory = Color(0xFFF8F4EC)
    val gold = Color(0xFFC79A45); val gold2 = Color(0xFF8E611A); val goldBg = Color(0xFFFBF3E4)
    val moonGold = Color(0xFFF6D990); val saffron = Color(0xFFF4C06A); val orange = Color(0xFFE8742B)
    val haze = Color(0xFFA9A6D6); val night = Color(0xFF2A1406)
    val good = Color(0xFF2E7D4F); val goodBg = Color(0xFFEDF5EF); val bad = Color(0xFFB5462A); val badBg = Color(0xFFFBEFEA)
    val whats = Color(0xFF1E8E4A)
}

private object HcTx {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    val tagline = L("विधिसँ, श्रद्धासँ", "विधि से, श्रद्धा से", "Rooted in ritual, guided by faith")
    val readToday = L("आइ पढ़ू", "आज पढ़ें", "Read today")
    val readThat = L("एहि दिन पढ़ू", "इस दिन पढ़ें", "Read that day")
    val min = L("मि", "मि", "min")
    val full = L("पूर्ण चन्द्र", "पूर्ण चन्द्र", "Full moon")
    val new = L("नव चन्द्र", "नव चन्द्र", "New moon")
    val wax = L("बढ़ैत चान", "बढ़ता चाँद", "Waxing moon")
    val wane = L("घटैत चान", "घटता चाँद", "Waning moon")
    val planets = listOf(
        L("सूर्य", "सूर्य", "Surya"), L("चन्द्र", "चन्द्र", "Chandra"), L("मंगल", "मंगल", "Mangal"), L("बुध", "बुध", "Budh"),
        L("बृहस्पति", "गुरु", "Guru"), L("शुक्र", "शुक्र", "Shukra"), L("शनि", "शनि", "Shani"),
    )
    fun dayOf(w: Int, lang: String) = planets[w].pick(lang) + when (lang) { "en" -> "’s day"; "mai" -> "क दिन"; else -> " का दिन" }
    fun nak(name: String, lang: String) = if (lang == "en") "$name nakshatra" else "$name नक्षत्र"
    val fullPanchang = L("पूरा पंचांग ›", "पूरा पंचांग ›", "Full panchang ›")
    val rahu = L("राहु काल", "राहु काल", "Rahu kaal")
    val abhijit = L("अभिजित मुहूर्त", "अभिजित मुहूर्त", "Abhijit muhurat")
    val send = L("पंचांग परिवारकेँ पठाउ", "पंचांग परिवार को भेजें", "Send the panchang to family")
    val puja = L("पंडित जीसँ पूजा", "पंडित जी से पूजा", "Puja with a Panditji")
    val pujaSub = L("अहाँक नाम आ गोत्रसँ संकल्प", "आपके नाम और गोत्र से संकल्प", "Sankalp in your name and gotra")
    val all = L("सभ ›", "सब ›", "All ›")
    val atHome = L("🏠 घरपर पूजा", "🏠 घर पर पूजा", "🏠 Puja at home")
    val onCall = L("📞 कॉलपर पूजा", "📞 कॉल पर पूजा", "📞 Puja on call")
    val video = L("📞 वीडियो कॉल", "📞 वीडियो कॉल", "📞 Video call")
    val from = L("सँ", "से", "from")
    val book = L("बुक करू", "बुक करें", "Book")
    val soon = L("जल्दी", "जल्द", "Soon")
    val ask = L("पंडित जीसँ पूछू", "पंडित जी से पूछें", "Ask a Panditji")
    val askSub = L("मुहूर्त, व्रत, विधि: कोनो प्रश्न", "मुहूर्त, व्रत, विधि: कोई भी सवाल", "Muhurat, fasting, rituals: any question")
    val call = L("कॉलक अनुरोध", "कॉल का अनुरोध", "Request a call")
    val callSub = L("पंडित जी अहाँकेँ कॉल करताह", "पंडित जी आपको कॉल करेंगे", "Panditji calls you back")
    val callDo = L("अनुरोध करू ›", "अनुरोध करें ›", "Request ›")
    val msg = L("प्रश्न पठाउ", "सवाल भेजें", "Message a question")
    val msgSub = L("लिखि कऽ वा बाजि कऽ", "लिखकर या बोलकर", "Type or speak")
    val msgDo = L("लिखू ›", "लिखें ›", "Write ›")
    val sam = L("सामूहिक पूजा", "सामूहिक पूजा", "Samuhik puja")
    val samSub = L("पंचांगक अगिला पाबनि · मिलि कऽ कराउ", "पंचांग के अगले पर्व · मिलकर करवाएँ", "Next festivals from the Panchang · done together")
    val samLine = L("कएक परिवार मिलि कऽ, एक्के संकल्पमे", "कई परिवार मिलकर, एक ही संकल्प में", "Many families together, in one sankalp")
    val request = L("🙏 अनुरोध", "🙏 अनुरोध", "🙏 Request")
    val share = L("शेयर", "शेयर", "Share")
    val cont = L("जारी राखू", "जारी रखें", "Continue")
}

/** Lights the status bar's clock and icons while a dark screen is showing. */
@Composable
internal fun LightStatusIcons(light: Boolean = true) {
    val view = LocalView.current
    DisposableEffect(light) {
        val window = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = bars?.isAppearanceLightStatusBars
        bars?.isAppearanceLightStatusBars = !light
        onDispose { if (before != null) bars.isAppearanceLightStatusBars = before }
    }
}

/** The day's 8 equal parts of sunlight: Rahu kaal's part for Sunday … Saturday. */
private val RAHU = intArrayOf(8, 2, 7, 5, 6, 4, 3)

internal val PDay.rahu: IntRange
    get() {
        val part = (sunset - sunrise) / 8f
        val i = RAHU[date.sundayIndex()] - 1
        return (sunrise + part * i).toInt()..(sunrise + part * (i + 1)).toInt()
    }

/** The eighth of the day's fifteen muhurtas, around true midday. */
internal val PDay.abhijit: IntRange
    get() {
        val mid = (sunrise + sunset) / 2f
        val half = (sunset - sunrise) / 30f
        return (mid - half).toInt()..(mid + half).toInt()
    }

/** "1:40", without the part of the day. */
internal fun hm(m: Int): String = "${(m / 60 + 11) % 12 + 1}:${(m % 60).toString().padStart(2, '0')}"
internal fun hmRange(r: IntRange) = "${hm(r.first)}–${hm(r.last)}"

/** "पौष कृष्ण द्वितीया"; the month and paksha drop out for Purnima and Amavasya. */
internal fun PDay.title(lang: String): String {
    val m = month.pick(lang).short(); val t = tithi.pick(lang)
    if (tithiN == 15 || tithiN == 30) return "$m $t"
    val pk = paksha.pick(lang).short().removeSuffix("पक्ष").removeSuffix("paksha").trim()
    return "$m $pk $t"
}

/** What the day is known for, or null. */
internal fun PDay.headline(p: Panchang, lang: String): String? =
    (p.festsOn(date).map { it.name.pick(lang) }.ifEmpty { events.filter { it.major || it.c == "puja" }.map { it.t.pick(lang) } }).firstOrNull()?.short()

/** The book for a day: the festival's own, else the weekday's. */
internal fun bookFor(x: PDay): String {
    val t = x.events.filter { it.major || it.c == "puja" }.joinToString(" ") { it.t.hi.orEmpty() }
    return when {
        "एकादशी" in t -> "vishnu-sahasranama"
        "चतुर्थी" in t || "गणेश" in t -> "ganesh-stuti"
        "शिव" in t || "प्रदोष त्रयोदशी" in t -> "shiv-chalisa"
        "दुर्गा" in t || "देवी" in t || "नवरात्र" in t -> "durga-saptashati"
        "पूर्णिमा" in t -> "satyanarayan-katha"
        "संक्रान्ति" in t || "संक्रांति" in t || "छठ" in t -> "aditya-hridayam"
        else -> listOf("aditya-hridayam", "shiv-chalisa", "hanuman-chalisa", "ganesh-stuti", "vishnu-sahasranama", "durga-saptashati", "hanuman-chalisa")[x.date.sundayIndex()]
    }
}

private val BOOK_MIN = mapOf("hanuman-chalisa" to 7, "shiv-chalisa" to 8, "ganesh-stuti" to 5, "vishnu-sahasranama" to 22, "satyanarayan-katha" to 35, "durga-saptashati" to 150, "aditya-hridayam" to 10)

@Composable
internal fun CosmosHome(
    user: HomeUser,
    library: Load<List<BookSummary>>,
    services: ServicesState,
    onLoad: () -> Unit,
    onOpenBook: (String) -> Unit,
    onOpenPujas: () -> Unit,
    onOpenPuja: (String) -> Unit,
    onOpenPanchang: () -> Unit,
    onSearch: () -> Unit,
    onSoon: () -> Unit,
    lastBook: String?,
    lastChapterOf: (String) -> Int,
    today: LocalDate = LocalDate.now(),
) {
    val lang = appLanguage()
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { onLoad() }
    val p by produceState<Panchang?>(null) { value = withContext(Dispatchers.IO) { Panchang.get(ctx) } }
    val books = (library as? Load.Ready)?.value.orEmpty()
    var sel by remember(today) { mutableStateOf(today) }
    var share by remember { mutableStateOf<ShareReq?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(toast) { if (toast != null) { delay(2200); toast = null } }

    Box(Modifier.fillMaxSize().background(HC.ivory)) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 110.dp)) {
            item(key = "sky") {
                val x = p?.day(p!!.clamp(sel))
                val cardHeight = 204.dp * LocalDensity.current.fontScale.coerceAtLeast(1f) // grows with the phone's text size
                Box {
                    Hero(cardHeight, user, p, x, today, lang, books, onSearch, onOpenBook) { sel = it }
                    if (x != null) PanchangCard(x, lang, Modifier.align(Alignment.BottomCenter).padding(horizontal = 14.dp).height(cardHeight), onOpenPanchang) { share = ShareReq.Day(x, false) }
                }
            }
            item(key = "puja") { Pujas(user, services, lang, onOpenPujas, onOpenPuja, onSoon) }
            item(key = "ask") { Ask(lang, onSoon) }
            p?.let { item(key = "sam") { Samuhik(it, today, lang, user.cityName, onSoon) } }
            books.firstOrNull { it.id == lastBook }?.let { b ->
                item(key = "cont") { ContinueLine(b, lastChapterOf(b.id), lang) { onOpenBook(b.id) } }
            }
        }
        p?.let { Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = if (share != null) BAR_SPACE else 0.dp)) { ShareSheet(share, lang, it, sourceOf = { null }, onClose = { share = null }, onToast = { t -> toast = t }, wholeGraphic = false) } }
        toast?.let {
            Text(
                it, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 110.dp).clip(CircleShape).background(HC.ink).padding(horizontal = 16.dp, vertical = 9.dp),
            )
        }
    }
}

// ───────────────────────── the sky ─────────────────────────

@Composable
private fun Hero(
    cardHeight: Dp,
    user: HomeUser, p: Panchang?, x: PDay?, today: LocalDate, lang: String, books: List<BookSummary>,
    onSearch: () -> Unit, onOpenBook: (String) -> Unit, onSelect: (LocalDate) -> Unit,
) {
    val shape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)
    // The card below floats over the edge of the sky; it is taller than the part it covers.
    Box(Modifier.fillMaxWidth().padding(bottom = cardHeight - 54.dp).shadow(16.dp, shape, spotColor = Color(0xFF0B0926)).clip(shape)) {
        Sky(Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().padding(bottom = 66.dp)) {
            HeroBar(user, lang, onSearch)
            if (x == null || p == null) {
                Spacer(Modifier.height(390.dp))
            } else {
                Stage(x, lang)
                DayTitle(p, x, today, lang)
                ReadRow(x, today, lang, books, onOpenBook)
                MonthRow(x, today, p, lang) { onSelect(p.clamp(today)) }
                MoonArc(p, x.date, today, lang, onSelect)
            }
        }
    }
}

/** Stars, a slow galaxy and small far planets. Everything still is drawn once and kept. */
@Composable
private fun Sky(modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "sky")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(240_000, easing = LinearEasing)), label = "galaxy")
    val twinkle by t.animateFloat(1f, .3f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "stars")
    val shoot by t.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "shoot")
    Box(
        modifier.drawWithCache {
            val w = size.width; val h = size.height
            val base = Brush.verticalGradient(0f to Color(0xFF04051A), .55f to Color(0xFF0B0926), 1f to Color(0xFF150F36))
            val violet = Brush.radialGradient(listOf(Color(0xFF2A1656), Color.Transparent), Offset(w * .8f, h * .3f), w * .95f)
            val blue = Brush.radialGradient(listOf(Color(0xFF0F2A5A), Color.Transparent), Offset(w * .1f, h * .8f), w * .8f)
            val stars = starField(70, 7, w, h)
            onDrawBehind {
                drawRect(base); drawRect(violet); drawRect(blue)
                stars.forEach { drawCircle(Color.White.copy(alpha = it.third), it.second, it.first) }
                rotate(-18f, Offset(w / 2, h * .62f)) { // the Milky Way
                    drawOval(Brush.verticalGradient(listOf(Color.Transparent, Color(0x14C9C2FF), Color.Transparent), h * .5f, h * .74f), Offset(-w * .25f, h * .5f), Size(w * 1.5f, h * .24f))
                }
            }
        },
    ) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = twinkle }) {
            starField(34, 31, size.width, size.height).forEach { drawCircle(Color.White.copy(alpha = it.third), it.second, it.first) }
        }
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / 360f
            val c = Offset(300 * u, 128 * u)
            rotate(-28f, c) {
                scale(1f, .34f, c) { rotate(spin, c) { galaxy(c, u) } }
                drawCircle(Color.White, 2.2f * u, c)
            }
            // a small ringed planet and a red one
            val s = Offset(252 * u, 52 * u)
            drawCircle(Color(0xFFC7A970), 7 * u, s)
            rotate(-18f, s) { drawOval(Color(0xFFEAD8AE), Offset(s.x - 13 * u, s.y - 3 * u), Size(26 * u, 6 * u), style = Stroke(u)) }
            drawCircle(Color(0x2EFF8A66), 6 * u, Offset(56 * u, 132 * u)); drawCircle(Color(0xFFFF8A66), 2.6f * u, Offset(56 * u, 132 * u))
            if (shoot > .88f) {
                val k = (shoot - .88f) / .12f
                val head = Offset(320 * u - 220 * u * k, 74 * u + 96 * u * k)
                val tail = head + Offset(73 * u, -32 * u)
                drawLine(Brush.linearGradient(listOf(Color.White.copy(alpha = 1f - k), Color.Transparent), head, tail), head, tail, 1.6f * u, StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.galaxy(c: Offset, u: Float) {
    drawCircle(Brush.radialGradient(0f to Color(0xD9FFF1D6), .25f to Color(0x73E7B8FF), 1f to Color(0x006A4BD8), center = c, radius = 88 * u), 88 * u, c)
    for (arm in 0..1) {
        val path = Path()
        for (i in 0..36) {
            val a = i / 36f * 1.5f * PI.toFloat() + arm * PI.toFloat()
            val r = (10 + i * 1.9f) * u
            val q = Offset(c.x + cos(a) * r, c.y + sin(a) * r)
            if (i == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y)
        }
        val color = if (arm == 0) Color(0xFFCDB6FF) else Color(0xFF9FB6FF)
        drawPath(path, color.copy(alpha = .10f), style = Stroke(16 * u, cap = StrokeCap.Round))
        drawPath(path, color.copy(alpha = .16f), style = Stroke(8 * u, cap = StrokeCap.Round))
    }
}

/** The same stars every time: place, size, brightness. */
private fun starField(n: Int, seed: Int, w: Float, h: Float): List<Triple<Offset, Float, Float>> {
    var s = seed.toLong()
    fun rnd(): Float { s = (s * 9301 + 49297) % 233280; return s / 233280f }
    val u = w / 360f
    return List(n) { Triple(Offset(rnd() * w, rnd() * h), (if (rnd() < .12f) 1.5f else .8f) * u, .3f + rnd() * .7f) }
}

@Composable
private fun HeroBar(user: HomeUser, lang: String, onSearch: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(start = 16.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(HC.saffron, HC.orange))), contentAlignment = Alignment.Center) {
            EmblemIcon(Emblem.KALASH, HC.night, Modifier.size(22.dp), strokeWidth = 3f)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(Tx.brand.pick(lang), fontFamily = TiroFamily, fontSize = 20.sp, lineHeight = 24.sp, color = Color(0xFFFFF4DE), maxLines = 1)
            Text(HcTx.tagline.pick(lang), fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, color = HC.haze, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (user.cityName != null) {
            Text(
                "◉ " + user.cityName, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFD9D6FF), maxLines = 1,
                modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = .08f)).border(1.dp, Color.White.copy(alpha = .11f), CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        Box(
            Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onSearch).semantics { contentDescription = "Search" },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = .08f)).border(1.dp, Color.White.copy(alpha = .11f), CircleShape), contentAlignment = Alignment.Center) {
                LineIconView(LineIcon.SEARCH, Color(0xFFECE9FF), Modifier.size(18.dp))
            }
        }
    }
}

private val CRATERS = listOf(Triple(-16f, -14f, 8f), Triple(14f, 10f, 11f), Triple(-6f, 24f, 6f), Triple(20f, -20f, 5f), Triple(-26f, 8f, 4f), Triple(4f, -4f, 3.5f), Triple(-12f, 34f, 3f))

/** The day's planet by weekday, Sunday first. */
private val PLANETS = listOf(
    Color(0xFFFFE08A) to Color(0xFFE8742B), Color(0xFFF7F5EC) to Color(0xFF9C9AA8), Color(0xFFFF9B73) to Color(0xFF9B2A14), Color(0xFFA8E6B4) to Color(0xFF2E7D4F),
    Color(0xFFF7DDB0) to Color(0xFFB07A3A), Color(0xFFFFF6E2) to Color(0xFFD9AE6A), Color(0xFFE3D3AE) to Color(0xFF6E5E3E),
)

/** The moon as it stands that day; the weekday's planet goes round it; the nakshatra on the left. */
@Composable
private fun Stage(x: PDay, lang: String) {
    val t = rememberInfiniteTransition(label = "stage")
    val turn by t.animateFloat(0f, 1f, infiniteRepeatable(tween(18_000, easing = LinearEasing)), label = "orbit")
    val glow by t.animateFloat(1f, .6f, infiniteRepeatable(tween(3000), RepeatMode.Reverse), label = "halo")
    Box(Modifier.fillMaxWidth().height(150.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val u = 1.dp.toPx()
            val c = Offset(size.width / 2, size.height / 2)
            drawCircle(Brush.radialGradient(0f to Color(0x55F3EED9), .35f to Color(0x18B9B4FF), .65f to Color.Transparent, center = c, radius = 110 * u), 110 * u, c, alpha = glow)
            moon(c, 48 * u, x.lit, x.shukla)
            // the orbit passes behind the upper half of the moon
            val behind = Path().apply { arcTo(Rect(c, 50 * u), 180f, 180f, true); close() }
            val oval = Size(248 * u, 56 * u)
            val at = Offset(c.x - oval.width / 2, c.y - oval.height / 2)
            clipPath(behind, ClipOp.Difference) {
                rotate(-10f, c) {
                    drawOval(HC.moonGold.copy(alpha = .33f), at, oval, style = Stroke(u))
                    drawOval(HC.moonGold.copy(alpha = .5f), at, oval, style = Stroke(2 * u, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(u, 9 * u))))
                    val a = turn * 2 * PI.toFloat()
                    val q = Offset(c.x + cos(a) * oval.width / 2, c.y + sin(a) * oval.height / 2)
                    val (light, deep) = PLANETS[x.date.sundayIndex()]
                    drawCircle(deep.copy(alpha = .25f), 13 * u, q)
                    drawCircle(Brush.radialGradient(listOf(light, deep), q + Offset(-2.4f * u, -3 * u), 9 * u), 7.5f * u, q)
                }
            }
            constellation(x.nakshatra.hi.hashCode(), u)
        }
        Text(
            "✦ " + HcTx.nak(x.nakshatra.pick(lang), lang), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFA9C4FF),
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 4.dp),
        )
        val phase = when { x.tithiN == 15 -> HcTx.full; x.tithiN == 30 -> HcTx.new; x.shukla -> HcTx.wax; else -> HcTx.wane }
        Text(
            phase.pick(lang) + "\n" + HcTx.dayOf(x.date.sundayIndex(), lang), fontSize = 10.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFC9C5F5), textAlign = TextAlign.End,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 4.dp),
        )
    }
}

internal fun DrawScope.moon(c: Offset, r: Float, lit: Float, wax: Boolean) {
    val k = r / 48f
    drawCircle(Brush.radialGradient(listOf(Color(0xFF2E3160), Color(0xFF151735)), c + Offset(-r * .2f, -r * .3f), r * 1.3f), r, c)
    fun craters(color: Color) = CRATERS.forEach { (dx, dy, s) -> drawCircle(color, s * k, c + Offset(dx * k, dy * k)) }
    craters(Color(0x800E1030))
    val path = moonLitPath(c, r, lit, wax)
    drawPath(path, Brush.radialGradient(0f to Color(0xFFFFFDF5), .7f to Color(0xFFE4DDC4), 1f to Color(0xFFBDB496), center = c + Offset(-r * .24f, -r * .36f), radius = r * 1.5f))
    clipPath(path) { craters(Color(0x61A79E80)) }
    drawCircle(Color.White.copy(alpha = .13f), r, c, style = Stroke(k))
}

/** Five joined stars, a different figure for each nakshatra. */
private fun DrawScope.constellation(seed: Int, u: Float) {
    var s = (abs(seed.toLong()) % 27 + 1) * 97 + 13
    fun rnd(): Float { s = (s * 9301 + 49297) % 233280; return s / 233280f }
    var px = 14f; var py = 102f
    val pts = List(5) { px += 8 + rnd() * 12; py = (py + (rnd() - .5f) * 30).coerceIn(78f, 118f); Offset(px * u, py * u) }
    pts.zipWithNext { a, b -> drawLine(Color(0x8CA9C4FF), a, b, .8f * u) }
    pts.forEachIndexed { i, q -> drawCircle(Color(0x1FA9C4FF), 5 * u, q); drawCircle(Color(0xFFE6EEFF), (if (i == 2) 1.9f else 1.3f) * u, q) }
}

@Composable
private fun DayTitle(p: Panchang, x: PDay, today: LocalDate, lang: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val date = "${Tx.daysFull[x.date.dayOfWeek.value - 1].pick(lang)}, ${dateLabel(x.date, if (lang == "en") "enFull" else lang)}"
        Text((if (x.date == today) PTx.today.pick(lang) + " · " else "") + date, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .5.sp, color = HC.haze)
        Text(x.title(lang), fontFamily = TiroFamily, fontSize = 23.sp, lineHeight = 31.sp, color = HC.moonGold, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val ev = x.headline(p, lang)
        Text(
            if (ev != null) "✦ $ev" else "", fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = HC.night, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 5.dp).alpha(if (ev == null) 0f else 1f).clip(CircleShape).background(Brush.horizontalGradient(listOf(HC.saffron, HC.orange))).padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun ReadRow(x: PDay, today: LocalDate, lang: String, books: List<BookSummary>, onOpen: (String) -> Unit) {
    val book = books.firstOrNull { it.id == bookFor(x) } ?: books.firstOrNull { it.id == "hanuman-chalisa" } ?: return Spacer(Modifier.height(56.dp))
    val shape = RoundedCornerShape(16.dp)
    val d = lookOf(book.id).deity
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).fillMaxWidth().heightIn(min = 48.dp).clip(shape).background(Color.White.copy(alpha = .065f)).border(1.dp, Color.White.copy(alpha = .11f), shape)
            .clickable { onOpen(book.id) }.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(22.dp, 29.dp).clip(RoundedCornerShape(3.dp, 6.dp, 6.dp, 3.dp)).background(Brush.linearGradient(listOf(d.c2, d.c3))))
        Spacer(Modifier.width(9.dp))
        Text(
            buildAnnotatedString {
                append((if (x.date == today) HcTx.readToday else HcTx.readThat).pick(lang) + ": " + book.title.pick(lang))
                BOOK_MIN[book.id]?.let { withStyle(androidx.compose.ui.text.SpanStyle(color = HC.haze, fontWeight = FontWeight.SemiBold)) { append(" · ${num(it, lang)} ${HcTx.min.pick(lang)}") } }
            },
            fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE2DFFF), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        Text(
            Tx.read.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = HC.night,
            modifier = Modifier.clip(CircleShape).background(Brush.horizontalGradient(listOf(HC.moonGold, HC.saffron))).padding(horizontal = 14.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun MonthRow(x: PDay, today: LocalDate, p: Panchang, lang: String, onToday: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp).height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            buildAnnotatedString {
                append("${monthName(x.date.monthValue, if (lang == "en") "enFull" else lang)} ${x.date.year}")
                withStyle(androidx.compose.ui.text.SpanStyle(color = HC.haze)) { append("  ${x.month.pick(lang).short()}") }
            },
            fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE2DFFF), modifier = Modifier.weight(1f),
        )
        if (x.date != p.clamp(today)) {
            Box(Modifier.clip(CircleShape).clickable(onClick = onToday).padding(4.dp)) {
                Text(PTx.today.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = HC.night, modifier = Modifier.clip(CircleShape).background(HC.saffron).padding(horizontal = 14.dp, vertical = 5.dp))
            }
        }
    }
}

/** The year's days on an arc of moons. The one in the middle is the day shown. */
@Composable
private fun MoonArc(p: Panchang, sel: LocalDate, today: LocalDate, lang: String, onSelect: (LocalDate) -> Unit) {
    val days = remember(p) { p.days.values.sortedBy { it.date } }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = daysBetween(p.first, sel).coerceIn(0, days.lastIndex))
    val scope = rememberCoroutineScope()
    LaunchedEffect(sel) {
        val i = daysBetween(p.first, sel).coerceIn(0, days.lastIndex)
        if (state.firstVisibleItemIndex != i && !state.isScrollInProgress) state.animateScrollToItem(i)
    }
    // Letting go of the arc chooses the day that came to rest in the middle.
    LaunchedEffect(state, days) {
        snapshotFlow { state.isScrollInProgress }.filter { !it }.collect {
            val info = state.layoutInfo
            val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - mid) }?.let { onSelect(days[it.index].date) }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(100.dp)) {
        val side = (maxWidth - 44.dp) / 2
        Canvas(Modifier.fillMaxSize()) {
            val u = 1.dp.toPx()
            drawOval(Brush.radialGradient(listOf(HC.moonGold.copy(alpha = .35f), Color.Transparent), Offset(size.width / 2, 30 * u), 46 * u), Offset(size.width / 2 - 46 * u, 0f), Size(92 * u, 60 * u))
            val arc = Path().apply { moveTo(-10 * u, 66 * u); quadraticTo(size.width / 2, -4 * u, size.width + 10 * u, 66 * u) }
            val fade = Brush.horizontalGradient(listOf(Color.Transparent, HC.moonGold.copy(alpha = .9f), Color.Transparent))
            drawPath(arc, fade, alpha = .18f, style = Stroke(5 * u))
            drawPath(arc, fade, style = Stroke(u, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(u, 5 * u))))
        }
        LazyRow(state = state, flingBehavior = rememberSnapFlingBehavior(state), contentPadding = PaddingValues(horizontal = side), modifier = Modifier.fillMaxSize()) {
            itemsIndexed(days, key = { _, d -> d.date.toEpochDay() }) { i, d ->
                val on by remember { derivedStateOf { d.date == sel } }
                Column(
                    Modifier.width(44.dp).graphicsLayer {
                        val info = state.layoutInfo
                        val it = info.visibleItemsInfo.firstOrNull { v -> v.index == i }
                        val half = (info.viewportEndOffset - info.viewportStartOffset) / 2f
                        val mid = (info.viewportEndOffset + info.viewportStartOffset) / 2f
                        val q = if (it == null || half <= 0) 0f else ((it.offset + it.size / 2f - mid) / half).coerceIn(-1.25f, 1.25f)
                        translationY = 34.dp.toPx() * q * q
                        val s = 1.22f - .42f * abs(q)
                        scaleX = s; scaleY = s; alpha = 1f - .6f * abs(q)
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, .4f)
                    }.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { scope.launch { state.animateScrollToItem(i) }; onSelect(d.date) }
                        .semantics { selected = on }.padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val color = if (d.date == sel) HC.moonGold else HC.haze
                    Text(weekShort(lang)[d.date.sundayIndex()], fontSize = 9.sp, lineHeight = 12.sp, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1)
                    Box(Modifier.padding(vertical = 4.dp).size(24.dp, 18.dp)) {
                        Canvas(Modifier.align(Alignment.Center).size(18.dp)) {
                            val r = size.minDimension / 2 * .86f
                            drawCircle(Color(0xFF2A2D58), r, center)
                            drawPath(moonLitPath(center, r, d.lit, d.shukla), Color(0xFFF3EED9))
                        }
                        if (d.events.any { it.major }) Text("✦", fontSize = 8.sp, lineHeight = 9.sp, color = HC.saffron, modifier = Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-4).dp))
                    }
                    Text(d.date.dayOfMonth.toString(), fontSize = 13.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = if (d.date == sel || d.date == today) HC.moonGold else Color.White)
                }
            }
        }
    }
}

// ───────────────────────── the panchang card ─────────────────────────

@Composable
private fun PanchangCard(x: PDay, lang: String, modifier: Modifier, onOpen: () -> Unit, onSend: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier.fillMaxWidth().shadow(14.dp, shape, spotColor = Color(0xFF2A1F44), ambientColor = Color(0x332A1F44)).clip(shape).background(Color.White)
            .clickable(onClick = onOpen).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${PTx.title.pick(lang)} · ${dateLabel(x.date, if (lang == "en") "enFull" else lang)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = HC.ink, modifier = Modifier.weight(1f), maxLines = 1)
            Text(HcTx.fullPanchang.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = HC.gold2)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Cell(PTx.sunrise.pick(lang), "☀ " + hm(x.sunrise), HC.ink, HC.ivory, Modifier.weight(1f))
            Cell(PTx.sunset.pick(lang), "☾ " + hm(x.sunset), HC.ink, HC.ivory, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Cell(HcTx.rahu.pick(lang), hmRange(x.rahu), HC.bad, HC.badBg, Modifier.weight(1f))
            Cell(HcTx.abhijit.pick(lang), hmRange(x.abhijit), HC.good, HC.goodBg, Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(HcTx.send.pick(lang), fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = HC.ink2, modifier = Modifier.weight(1f))
            WhatsPill("WhatsApp", onSend)
        }
    }
}

@Composable
private fun Cell(label: String, value: String, color: Color, bg: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(label, fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (color == HC.ink) HC.ink3 else color.copy(alpha = .85f), maxLines = 1)
        Text(value, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

@Composable
internal fun WhatsPill(text: String, onClick: () -> Unit) {
    Box(Modifier.clip(CircleShape).clickable(onClick = onClick).padding(vertical = 3.dp)) {
        Text("✆ $text", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.clip(CircleShape).background(HC.whats).padding(horizontal = 14.dp, vertical = 6.dp))
    }
}

/** A section's heading: its name, a thin gold thread, and a link where there is more to see. */
@Composable
private fun Heading(title: String, sub: String, link: String? = null, onLink: () -> Unit = {}) {
    Column(Modifier.padding(start = 18.dp, end = 10.dp, top = 24.dp)) {
        Row(Modifier.heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 16.5.sp, fontWeight = FontWeight.Bold, color = HC.ink)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(Color(0xFFD9B26A), Color.Transparent))))
            if (link != null) Text(link, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = HC.gold2, modifier = Modifier.clip(CircleShape).clickable(onClick = onLink).padding(horizontal = 10.dp, vertical = 8.dp))
        }
        Text(sub, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = HC.ink3)
    }
}

private fun Modifier.card(radius: Int = 22): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    return shadow(5.dp, shape, spotColor = Color(0xFF2A1F44), ambientColor = Color(0x222A1F44)).clip(shape).background(Color.White)
}

// ───────────────────────── pujas ─────────────────────────

private class PujaCard(val id: String, val name: Localized, val sub: Localized, val sign: PujaSign, val tint: Color, val onCall: Boolean = true)

private val PUJA_CARDS = listOf(
    PujaCard("satyanarayan-katha", Localized("सत्यनारायण कथा", "सत्यनारायण कथा", "Satyanarayan Katha"), Localized("पूर्णिमा, नव काज", "पूर्णिमा, नया काम", "Purnima, new beginnings"), PujaSign.KALASH, Color(0xFFFBEBD2)),
    PujaCard("rudrabhishek", Localized("रुद्राभिषेक", "रुद्राभिषेक", "Rudrabhishek"), Localized("सोम दिन, प्रदोष", "सोमवार, प्रदोष", "Mondays, Pradosh"), PujaSign.SHIV, Color(0xFFE6E9F8)),
    PujaCard("lakshmi-ganesh-puja", Localized("लक्ष्मी–गणेश पूजा", "लक्ष्मी–गणेश पूजा", "Lakshmi–Ganesh Puja"), Localized("हर शुभ शुरुआत", "हर शुभ शुरुआत", "Every good start"), PujaSign.MODAK, Color(0xFFE3F2E8)),
    PujaCard("sundarkand-path", Localized("सुन्दरकाण्ड पाठ", "सुंदरकांड पाठ", "Sundarkand Paath"), Localized("मंगल, शनि", "मंगलवार, शनिवार", "Tuesdays, Saturdays"), PujaSign.GADA, Color(0xFFFBE5DC)),
    PujaCard("durga-saptashati-path", Localized("दुर्गा सप्तशती पाठ", "दुर्गा सप्तशती पाठ", "Durga Saptashati"), Localized("नवरात्र, शुक्र", "नवरात्रि, शुक्रवार", "Navratri, Fridays"), PujaSign.TRISHUL, Color(0xFFF9E3EA)),
    PujaCard("griha-pravesh", Localized("गृह प्रवेश", "गृह प्रवेश", "Griha Pravesh"), Localized("नव घरमे", "नए घर में", "A new home"), PujaSign.HOME, Color(0xFFF7EDD2), onCall = false),
    PujaCard("navgraha-shanti", Localized("नवग्रह शांति", "नवग्रह शांति", "Navagraha Shanti"), Localized("ग्रह शांति", "ग्रह शांति", "Planetary peace"), PujaSign.NAVA, Color(0xFFECE7F8)),
    PujaCard("barsi-shraddh", Localized("बरखी / श्राद्ध", "बरसी / श्राद्ध", "Barsi / Shraddh"), Localized("पितरक स्मरण", "पितरों का स्मरण", "In memory of ancestors"), PujaSign.LOTA, Color(0xFFE3EEF5)),
)

@Composable
private fun Pujas(user: HomeUser, services: ServicesState, lang: String, onAll: () -> Unit, onOpen: (String) -> Unit, onSoon: () -> Unit) {
    var call by remember { mutableStateOf(false) }
    val prices = (services as? ServicesState.Ready)?.services?.associate { it.id to it.dakshinaPaise + it.kitPaise }.orEmpty()
    val cards = PUJA_CARDS.filter { if (call) it.onCall else prices.isEmpty() || it.id in prices }
    Column {
        Heading(HcTx.puja.pick(lang), HcTx.pujaSub.pick(lang), HcTx.all.pick(lang), onAll)
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFEFE8DC)).padding(4.dp)) {
            for ((k, text) in listOf(false to HcTx.atHome, true to HcTx.onCall)) {
                val on = k == call
                val shape = RoundedCornerShape(12.dp)
                Box(
                    Modifier.weight(1f).heightIn(min = 44.dp).then(if (on) Modifier.shadow(2.dp, shape) else Modifier).clip(shape).background(if (on) Color.White else Color.Transparent)
                        .clickable { call = k }.semantics { selected = on },
                    contentAlignment = Alignment.Center,
                ) { Text(text.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (on) HC.ink else Color(0xFF6B6275)) }
            }
        }
        val state = rememberLazyListState()
        LazyRow(state = state, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), flingBehavior = rememberSnapFlingBehavior(state)) {
            itemsIndexed(cards, key = { _, c -> c.id }) { _, c ->
                val open = { if (call) onSoon() else if (c.id in prices) onOpen(c.id) else onAll() }
                Column(Modifier.width(196.dp).card().clickable(onClick = open)) {
                    Box(Modifier.fillMaxWidth().height(136.dp)) {
                        PujaArt(c.sign, c.tint, Modifier.fillMaxSize())
                        if (call) Text(HcTx.video.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = HC.ink, modifier = Modifier.padding(10.dp).clip(CircleShape).background(Color.White.copy(alpha = .85f)).padding(horizontal = 9.dp, vertical = 2.dp))
                    }
                    Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)) {
                        Text(c.name.pick(lang), fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = HC.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(c.sub.pick(lang), fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = HC.ink3, maxLines = 1)
                        Row(Modifier.padding(top = 8.dp).heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) {
                            val price = if (call) null else prices[c.id]
                            Text(
                                if (price == null) AnnotatedPlain(if (call) HcTx.soon.pick(lang) else "") else buildAnnotatedString {
                                    val small = androidx.compose.ui.text.SpanStyle(fontSize = 11.sp, color = HC.ink3, fontWeight = FontWeight.Bold)
                                    if (lang == "en") withStyle(small) { append("from ") }
                                    append(formatRupees(price))
                                    if (lang != "en") withStyle(small) { append(" " + HcTx.from.pick(lang)) }
                                },
                                fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = if (price == null) HC.ink3 else HC.ink, modifier = Modifier.weight(1f),
                            )
                            Text(
                                HcTx.book.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = HC.gold2,
                                modifier = Modifier.clip(CircleShape).background(HC.goldBg).border(1.dp, Color(0xFFEBD9B5), CircleShape).padding(horizontal = 13.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
        Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            val at by remember { derivedStateOf { state.firstVisibleItemIndex } }
            repeat(cards.size) { Box(Modifier.height(5.dp).width(if (it == at) 14.dp else 5.dp).clip(CircleShape).background(if (it == at) HC.gold else Color(0xFFE3DACB))) }
        }
        if (user.cityTier == null || user.cityTier == "other") {
            Text(androidx.compose.ui.res.stringResource(R.string.not_in_city_short), fontSize = 12.5.sp, lineHeight = 18.sp, color = HC.ink2, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
        }
    }
}

private fun AnnotatedPlain(s: String) = androidx.compose.ui.text.AnnotatedString(s)

// ───────────────────────── ask, together, continue ─────────────────────────

@Composable
private fun Ask(lang: String, onSoon: () -> Unit) {
    Column {
        Heading(HcTx.ask.pick(lang), HcTx.askSub.pick(lang))
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AskCard(Emblem.CALL, Color(0xFFEAF5EE), HC.good, HcTx.call.pick(lang), HcTx.callSub.pick(lang), HcTx.callDo.pick(lang), Modifier.weight(1f), onSoon)
            AskCard(Emblem.ASK, Color(0xFFFBF0E3), Color(0xFFB25519), HcTx.msg.pick(lang), HcTx.msgSub.pick(lang), HcTx.msgDo.pick(lang), Modifier.weight(1f), onSoon)
        }
    }
}

@Composable
private fun AskCard(icon: Emblem, tint: Color, color: Color, title: String, sub: String, action: String, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.card().clickable(onClick = onClick).padding(14.dp)) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(tint), contentAlignment = Alignment.Center) { EmblemIcon(icon, color, Modifier.size(26.dp), strokeWidth = 3f) }
        Text(title, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = HC.ink, modifier = Modifier.padding(top = 10.dp))
        Text(sub, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = HC.ink3)
        Text(action, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = color, modifier = Modifier.padding(top = 10.dp))
    }
}

private fun signFor(name: String): Pair<PujaSign, Color> = when {
    "गणेश" in name || "चतुर्थी" in name || "चौठ" in name -> PujaSign.MODAK to Color(0xFFF9EBCB)
    "एकादशी" in name || "गीता" in name -> PujaSign.SHANKH to Color(0xFFE6EBF7)
    "शिव" in name || "प्रदोष" in name || "नरक" in name -> PujaSign.SHIV to Color(0xFFE6E9F8)
    "दुर्गा" in name || "सरस्वती" in name || "काली" in name || "देवी" in name -> PujaSign.TRISHUL to Color(0xFFF9E3EA)
    "राम" in name || "हनुमान" in name -> PujaSign.GADA to Color(0xFFFBE5DC)
    else -> PujaSign.KALASH to Color(0xFFFBE6D2)
}

/** The next festivals, for families to have a puja done together. No numbers are shown until there are real ones. */
@Composable
private fun Samuhik(p: Panchang, today: LocalDate, lang: String, city: String?, onSoon: () -> Unit) {
    val next = remember(p, today) { p.upcoming(today.plusDays(1), 5) }
    if (next.isEmpty()) return
    val state = rememberLazyListState()
    Column {
        Heading(HcTx.sam.pick(lang), HcTx.samSub.pick(lang))
        LazyRow(state = state, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), flingBehavior = rememberSnapFlingBehavior(state)) {
            itemsIndexed(next, key = { _, f -> f.date.toEpochDay() }) { _, f ->
                val (sign, tint) = signFor(f.name.hi.orEmpty())
                Column(Modifier.width(268.dp).card(24)) {
                    Box(Modifier.fillMaxWidth().height(112.dp)) {
                        PujaArt(sign, tint, Modifier.fillMaxSize(), signScale = .8f)
                        Column(Modifier.padding(10.dp).shadow(3.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(horizontal = 10.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(f.date.dayOfMonth.toString(), fontSize = 17.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = HC.ink)
                            Text(monthName(f.date.monthValue, lang).take(if (lang == "en") 3 else 5), fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFB25519))
                        }
                        Text(
                            PTx.inDays(daysBetween(today, f.date), lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = HC.ink2,
                            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).clip(CircleShape).background(Color.White.copy(alpha = .85f)).padding(horizontal = 9.dp, vertical = 2.dp),
                        )
                    }
                    Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)) {
                        Text(f.name.pick(lang).short(), fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = HC.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull(Tx.daysFull[f.date.dayOfWeek.value - 1].pick(lang), city).joinToString(" · "), fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = HC.ink3)
                        Text(HcTx.samLine.pick(lang), fontSize = 12.sp, lineHeight = 17.sp, color = HC.ink2, modifier = Modifier.padding(top = 4.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmButton(HcTx.request.pick(lang), Color.White, HC.ink, null, Modifier.weight(1f), onSoon)
                            SmButton("✆ " + HcTx.share.pick(lang), HC.whats, Color.White, HC.line, Modifier.weight(1f), onSoon)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmButton(text: String, color: Color, bg: Color, edge: Color?, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.heightIn(min = 44.dp).clip(shape).background(bg).then(if (edge != null) Modifier.border(1.dp, edge, shape) else Modifier).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = color) }
}

@Composable
private fun ContinueLine(b: BookSummary, chapter: Int, lang: String, onOpen: () -> Unit) {
    val spot = readingSpot(b.id, chapter, lang)
    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().card(16).clickable(onClick = onOpen).heightIn(min = 52.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        val d = lookOf(b.id).deity
        Box(Modifier.size(22.dp, 29.dp).clip(RoundedCornerShape(3.dp, 6.dp, 6.dp, 3.dp)).background(Brush.linearGradient(listOf(d.c2, d.c3))))
        Spacer(Modifier.width(10.dp))
        Text(
            buildAnnotatedString {
                append(HcTx.cont.pick(lang) + ": ")
                withStyle(androidx.compose.ui.text.SpanStyle(color = HC.ink, fontWeight = FontWeight.ExtraBold)) { append(b.title.pick(lang)) }
                spot?.let { append(" · " + it.first) }
            },
            fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = HC.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        Text("›", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB25519))
    }
}
