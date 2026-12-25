package com.vidhilok.feature.home

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.style.LineBreak
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Home (design home-premium-v8): the sky with the day's moon, a compact Panchang, pujas with the
 * deities' pictures, ask a Panditji, coming soon, and where the reading stopped.
 * All dates and times come from the Mithila Panchang and all prices from the server's price list.
 * Community pujas are not shown: the design hides them until a Panditji is available for one.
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

internal object HcTx {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    /** The same line in every language, as on the first screen. */
    val tagline = "Rooted in ritual, guided by faith".let { L(it, it, it) }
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
    val rahu = L("राहु काल", "राहु काल", "Rahu kaal")
    val contHead = L("पढ़ब जारी राखू", "पढ़ना जारी रखें", "Continue reading")
    val coming = L("आगामी पाबनि", "आने वाले पर्व", "Coming festivals")
    val comingSub = L("घंटी दबाउ, एक दिन पहिने साँझमे याद दियाएब", "घंटी दबाएँ, एक दिन पहले शाम को याद दिलाएँगे", "Tap a bell and we remind you the evening before")
    val remind = L("याद दियाउ", "याद दिलाएँ", "Remind me")
    val account = L("अहाँक खाता", "आपका खाता", "Your account")
    val back = L("वापस", "वापस", "Back")
    val left = L("जतय छोड़ने छलहुँ", "जहाँ छोड़ा था", "Where you left off")
    fun inRow(n: Int, lang: String) = when (lang) { "en" -> "$n days of reading in a row"; else -> "लगातार $n दिन पाठ" }
    fun kharmas(n: String, lang: String) = when (lang) { "en" -> "Kharmas · day $n"; else -> "खरमास · दिन $n" }
    val searchBooks = L("ग्रंथ ताकू", "ग्रंथ खोजें", "Search granths")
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
    onOpenPuja: (String, PujaMode) -> Unit,
    onOpenPanchang: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onSearch: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenSameDay: () -> Unit,
    onSetLanguage: (String) -> Unit,
    /** The chat is open over the whole screen, or closed again. */
    onChat: (Boolean) -> Unit,
    lastBook: String?,
    lastChapterOf: (String) -> Int,
    today: LocalDate = LocalDate.now(),
) {
    val lang = appLanguage()
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { onLoad() }
    val p by produceState<Panchang?>(null) { value = withContext(Dispatchers.IO) { Panchang.get(ctx).also { it.book } } }
    val books = (library as? Load.Ready)?.value.orEmpty()
    var sel by remember(today) { mutableStateOf(today) }
    var share by remember { mutableStateOf<ShareReq?>(null) }
    var coming by rememberSaveable { mutableStateOf(false) }
    var asking by rememberSaveable { mutableStateOf(false) }
    val list = rememberLazyListState()
    var mode by rememberSaveable { mutableStateOf(PujaMode.HOME) }
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(toast) { if (toast != null) { delay(2200); toast = null } }

    Box(Modifier.fillMaxSize().background(HC.ivory)) {
        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 170.dp)) {
            item(key = "sky") {
                val x = p?.day(p!!.clamp(sel))
                Hero(user, p, x, today, lang, books, onSearch, onOpenBook, onComing = { coming = true }, onAccount = onOpenAccount, onSetLanguage, lastChapterOf) { sel = it }
            }
            item(key = "panchang") {
                val pan = p; val x = pan?.day(pan.clamp(sel))
                if (pan != null && x != null) JourneyCard(pan.book, x, today, lang, onOpen = { if (x.date == pan.clamp(today)) onOpenPanchang() else onOpenDay(x.date) }, onSend = { share = ShareReq.Day(x, false) }) else Spacer(Modifier.height(170.dp))
            }
            item(key = "puja") {
                Column {
                    SectionHead(PjC.title.pick(lang), PjC.sub.pick(lang), PjC.all.pick(lang), onOpenPujas)
                    Spacer(Modifier.height(10.dp))
                    ModeSwitch(listOf(PujaMode.HOME to PjC.home.pick(lang), PujaMode.CALL to PjC.call.pick(lang), PujaMode.SAME_DAY to PjC.same.pick(lang)), mode, Modifier.padding(horizontal = 14.dp)) { mode = it }
                    Spacer(Modifier.height(6.dp))
                    if (mode == PujaMode.SAME_DAY) SameDayCard(lang, Modifier.padding(top = 6.dp), onOpenSameDay) else PujaRow(mode, services, p, today, lang, onOpenPuja)
                }
            }
            item(key = "ask") { AskPanditji(lang) }
            item(key = "soon") { ComingSoon(lang) }
            books.firstOrNull { it.id == lastBook }?.let { b ->
                item(key = "cont") {
                    Column {
                        SectionHead(HcTx.contHead.pick(lang))
                        ContinueCard(b, lastChapterOf(b.id), lang) { onOpenBook(b.id) }
                    }
                }
            }
        }
        p?.let { pan ->
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = if (share != null) BAR_SPACE else 0.dp)) { ShareSheet(share, lang, pan, sourceOf = { null }, onClose = { share = null }, onToast = { t -> toast = t }, wholeGraphic = false) }
        }
        if (p != null && !coming && !asking && share == null) ChatButton(lang, Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.navigationBars).padding(end = 16.dp, bottom = BAR_SPACE + 6.dp)) { asking = true }
        if (coming) p?.let { pan ->
            BackHandler { coming = false }
            LightStatusIcons(false)
            ComingPage(pan, today, lang, onBack = { coming = false }) { coming = false; onOpenDay(it) }
        }
        val chat = p.takeIf { asking }
        DisposableEffect(chat != null) { onChat(chat != null); onDispose { onChat(false) } }
        if (chat != null) {
            LightStatusIcons(false)
            ChatPage(chat, chat.clamp(today), lang, onClose = { asking = false }, onOpenDay = { asking = false; onOpenDay(it) })
        }
        toast?.let {
            Text(
                it, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 110.dp).clip(CircleShape).background(HC.ink).padding(horizontal = 16.dp, vertical = 9.dp),
            )
        }
    }
}

/** The festivals belled on this phone, and a tap on one bell: it plans the evening-before reminder and asks to show notifications if needed. */
@Composable
internal fun rememberBells(): Pair<Set<LocalDate>, (LocalDate) -> Unit> {
    val ctx = LocalContext.current
    var bells by remember { mutableStateOf(PanchangPrefs.bells(ctx)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    return bells to { d ->
        val adding = d !in bells
        bells = if (adding) bells + d else bells - d
        PanchangPrefs.setBells(ctx, bells)
        PanchangAlarms.schedule(ctx)
        if (adding && Build.VERSION.SDK_INT >= 33 && !PanchangAlarms.canNotify(ctx)) runCatching { permission.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
    }
}

/** The bell's page: the coming festivals and vrats, each with its own reminder; a tap on the name opens the day. */
@Composable
private fun ComingPage(p: Panchang, today: LocalDate, lang: String, onBack: () -> Unit, onOpen: (LocalDate) -> Unit) {
    val (bells, onBell) = rememberBells()
    val list = remember(p, today) { p.upcoming(today, 20) }
    LazyColumn(
        Modifier.fillMaxSize().background(HC.ivory).clickable(remember { MutableInteractionSource() }, null) {}.windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { PageHead(HcTx.coming.pick(lang), lang, onBack); Text(HcTx.comingSub.pick(lang), fontSize = 14.sp, lineHeight = 19.sp, color = HC.ink2, modifier = Modifier.padding(horizontal = 4.dp)) }
        items(list, key = { it.date.toEpochDay() }) { f ->
            val on = f.date in bells
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).clickable { onOpen(f.date) }.heightIn(min = 60.dp).padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(f.name.pick(lang).short(), fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = HC.ink)
                    Text("${dateLabel(f.date, lang)} · ${PTx.inDays(daysBetween(today, f.date), lang)}", fontSize = 13.sp, lineHeight = 18.sp, color = HC.ink2)
                }
                val label = HcTx.remind.pick(lang) + ": " + f.name.pick(lang).short()
                Box(Modifier.size(48.dp).clip(CircleShape).toggleable(on, role = Role.Switch) { onBell(f.date) }.semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(if (on) HC.gold else Color.White).border(1.dp, HC.gold, CircleShape), contentAlignment = Alignment.Center) { StrokeIcon(BELL, if (on) Color.White else HC.gold2) }
                }
            }
        }
    }
}

/** The top of a page inside Home and Bookings: back and its name. */
@Composable
internal fun PageHead(title: String, lang: String, onBack: () -> Unit) {
    val back = HcTx.back.pick(lang)
    Row(Modifier.padding(top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White).border(1.dp, Color(0xFFE8DFD0), CircleShape).clickable(role = Role.Button, onClick = onBack).semantics { contentDescription = back }, contentAlignment = Alignment.Center) { LineIconView(LineIcon.BACK, HC.ink, Modifier.size(22.dp), strokeWidth = 2.2f) }
        Text(title, fontFamily = TiroFamily, fontSize = 23.sp, lineHeight = 30.sp, color = HC.ink, modifier = Modifier.padding(start = 12.dp).semantics { heading() })
    }
}

// ───────────────────────── the sky ─────────────────────────

@Composable
private fun Hero(
    user: HomeUser, p: Panchang?, x: PDay?, today: LocalDate, lang: String, books: List<BookSummary>,
    onSearch: () -> Unit, onOpenBook: (String) -> Unit, onComing: () -> Unit, onAccount: () -> Unit, onSetLanguage: (String) -> Unit, lastChapterOf: (String) -> Int, onSelect: (LocalDate) -> Unit,
) {
    val shape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)
    Box(Modifier.fillMaxWidth().shadow(16.dp, shape, spotColor = Color(0xFF0B0926)).clip(shape)) {
        Sky(Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
            HeroBar(user, lang, onSearch, onComing, onAccount, onSetLanguage)
            if (x == null || p == null) {
                Spacer(Modifier.height(390.dp))
            } else {
                Stage(x, lang)
                DayTitle(p, x, today, lang)
                ReadRow(x, today, lang, books, lastChapterOf, onOpenBook)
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
            val s = Offset(334 * u, 268 * u) // clear of the buttons and the title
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
private fun HeroBar(user: HomeUser, lang: String, onSearch: () -> Unit, onComing: () -> Unit, onAccount: () -> Unit, onSetLanguage: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(start = 16.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(HC.saffron, HC.orange))), contentAlignment = Alignment.Center) {
            EmblemIcon(Emblem.KALASH, HC.night, Modifier.size(22.dp), strokeWidth = 3f)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(Tx.brand.pick(lang), fontFamily = TiroFamily, fontSize = 20.sp, lineHeight = 24.sp, color = Color(0xFFFFF4DE), maxLines = 1, softWrap = false, overflow = TextOverflow.Visible)
            Text(HcTx.tagline.pick(lang), style = LocalTextStyle.current.copy(lineBreak = LineBreak.Heading), fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = HC.haze, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (user.cityName != null) Text(
                "📍 " + user.cityName, fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE2DEFF), maxLines = 1,
                modifier = Modifier.padding(top = 3.dp).clip(CircleShape).background(Color.White.copy(alpha = .08f)).padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        HeroButton(HcTx.searchBooks.pick(lang), onSearch) { LineIconView(LineIcon.SEARCH, Color(0xFFECE9FF), Modifier.size(18.dp)) }
        HeroButton(HcTx.coming.pick(lang), onComing) { StrokeIcon(BELL) }
        HeroButton(HcTx.account.pick(lang), onAccount) { LineIconView(LineIcon.PROFILE, Color(0xFFECE9FF), Modifier.size(20.dp), strokeWidth = 2f) }
        // English and Hindi change places at one tap; Maithili is chosen on the account page
        val other = if (lang == "en") "hi" else "en"
        val change = if (lang == "en") "भाषा हिन्दी करें" else "Change language to English"
        Box(Modifier.padding(start = 2.dp).size(44.dp, 48.dp).clip(CircleShape).clickable(role = Role.Button) { onSetLanguage(other) }.semantics { contentDescription = change }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFFF6D990)), contentAlignment = Alignment.Center) { Text(if (lang == "en") "हिं" else "EN", fontSize = 13.dp.fixedSp(), fontWeight = FontWeight.ExtraBold, color = Color(0xFF2A1406), modifier = Modifier.clearAndSetSemantics {}) }
        }
    }
}

internal const val BELL = "M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 21h4"

@Composable
private fun HeroButton(label: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(Modifier.size(width = 42.dp, height = 48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = .08f)).border(1.dp, Color.White.copy(alpha = .11f), CircleShape), contentAlignment = Alignment.Center) { icon() }
    }
}

/** A 24-unit outline icon. */
@Composable
internal fun StrokeIcon(d: String, color: Color = Color(0xFFECE9FF)) {
    val path = remember(d) { PathParser().parsePathString(d).toPath() }
    Canvas(Modifier.size(18.dp)) { val k = size.width / 24f; scale(k, k, Offset.Zero) { drawPath(path, color, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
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
        val khar = p.book.khar(x.date)?.let { HcTx.kharmas(num(daysBetween(it.start, x.date) + 1, lang), lang) }
        FlowRow(Modifier.padding(top = 5.dp).heightIn(min = 26.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (ev != null) Text("✦ $ev", fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = HC.night, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clip(CircleShape).background(Brush.horizontalGradient(listOf(HC.saffron, HC.orange))).padding(horizontal = 12.dp, vertical = 4.dp))
            if (khar != null) Text(khar, fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE2DFFF), maxLines = 1, modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = .1f)).border(1.dp, Color.White.copy(alpha = .16f), CircleShape).padding(horizontal = 12.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun ReadRow(x: PDay, today: LocalDate, lang: String, books: List<BookSummary>, lastChapterOf: (String) -> Int, onOpen: (String) -> Unit) {
    val book = books.firstOrNull { it.id == bookFor(x) } ?: books.firstOrNull { it.id == "hanuman-chalisa" } ?: return Spacer(Modifier.height(56.dp))
    val shape = RoundedCornerShape(16.dp)
    val d = lookOf(book.id).deity
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).fillMaxWidth().heightIn(min = 58.dp).clip(shape).background(Color.White.copy(alpha = .065f)).border(1.dp, Color.White.copy(alpha = .11f), shape)
            .clickable { onOpen(book.id) }.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ctx = LocalContext.current
        val days = remember { GranthHistory.get(ctx) }.streak(today)
        Box(Modifier.size(36.dp, 40.dp)) {
            Box(Modifier.align(Alignment.BottomStart).size(25.dp, 33.dp).clip(RoundedCornerShape(3.dp, 6.dp, 6.dp, 3.dp)).background(Brush.linearGradient(listOf(d.c2, d.c3))))
            // days read in a row, from the reader's own history on this phone
            val said = HcTx.inRow(days, lang)
            if (days >= 2) Text("🪔${num(days, lang)}", fontSize = 9.dp.fixedSp(), lineHeight = 13.dp.fixedSp(), fontWeight = FontWeight.ExtraBold, color = HC.night, modifier = Modifier.align(Alignment.TopEnd).clip(CircleShape).background(HC.saffron).padding(horizontal = 3.dp).clearAndSetSemantics { contentDescription = said })
        }
        Spacer(Modifier.width(7.dp))
        val spot = readingSpot(book.id, lastChapterOf(book.id), lang)?.first
        Text(
            buildAnnotatedString {
                append((if (x.date == today) HcTx.readToday else HcTx.readThat).pick(lang) + ": " + book.title.pick(lang))
                // a long book is read a chapter at a time, so its place says more than its length
                if (spot != null) withStyle(androidx.compose.ui.text.SpanStyle(color = HC.haze, fontWeight = FontWeight.SemiBold)) { append(" · " + spot.replace(' ', '\u00a0')) }
                else BOOK_MIN[book.id]?.let { withStyle(androidx.compose.ui.text.SpanStyle(color = HC.haze, fontWeight = FontWeight.SemiBold)) { append(" · ${num(it, lang)} ${HcTx.min.pick(lang)}") } }
            },
            fontSize = 12.5.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp, color = Color(0xFFE2DFFF), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        Box(Modifier.padding(start = 6.dp).defaultMinSize(46.dp, 46.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(HC.moonGold, HC.saffron))).padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
            Text(Tx.read.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = HC.night)
        }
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

private fun Modifier.card(radius: Int = 22): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    return shadow(5.dp, shape, spotColor = Color(0xFF2A1F44), ambientColor = Color(0x222A1F44)).clip(shape).background(Color.White)
}

/** Where the reading was left: the cover, the place, how far, and on. */
@Composable
private fun ContinueCard(b: BookSummary, chapter: Int, lang: String, onOpen: () -> Unit) {
    val spot = readingSpot(b.id, chapter, lang)
    Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp).fillMaxWidth().card(20).clickable(role = Role.Button, onClick = onOpen).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        GranthCover(b.id, 54.dp, Modifier.size(54.dp, 76.dp))
        Column(Modifier.padding(start = 12.dp, end = 8.dp).weight(1f)) {
            Text(HcTx.left.pick(lang), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = HC.ink3)
            Text(b.title.pick(lang), fontFamily = TiroFamily, fontSize = 17.sp, lineHeight = 23.sp, color = HC.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            spot?.let { (where, far) ->
                Text(where, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = HC.ink2)
                Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(5.dp).clip(CircleShape).background(Color(0xFFEFE6D6))) { Box(Modifier.fillMaxWidth(far.coerceIn(.03f, 1f)).fillMaxHeight().clip(CircleShape).background(HC.orange)) }
            }
        }
        Text(HcTx.cont.pick(lang), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.clip(CircleShape).background(HC.ink).padding(horizontal = 13.dp, vertical = 9.dp))
    }
}

/** The lit part of a moon of radius [r] at [c], [f] 0…1 lit, growing on the right when [wax]. */
private fun moonLitPath(c: Offset, r: Float, f: Float, wax: Boolean): Path {
    val p = Path()
    if (f >= .995f) { p.addOval(Rect(c, r)); return p }
    if (f <= .005f) return p
    val rx = abs(2 * f - 1) * r
    val side = if (wax) 1f else -1f
    // the lit half of the rim, then back along the terminator (an ellipse)
    p.arcTo(Rect(c, r), -90f, 180f * side, true)
    p.arcTo(Rect(c.x - rx, c.y - r, c.x + rx, c.y + r), 90f, if (f > .5f) 180f * side else -180f * side, false)
    p.close()
    return p
}
