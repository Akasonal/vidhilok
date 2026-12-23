package com.vidhilok.feature.home

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * Panchang (design v1, design/panchang-v1.html) on the Mithila Panchang 1434 data:
 * Today first (week strip, moon and tithi, sun path, what today is, coming festivals, muhurat,
 * the full panchang in tiles), then the month, one festival, muhurat dates and "Ask the Panchang".
 * Colours mean the same everywhere: orange पर्व, violet व्रत, green मुहूर्त, gold सावधानी.
 */

private val PNight = Color(0xFF0F1E4A)
private val PAkash = Color(0xFF1D4699)
private val Page = Color(0xFFF6F9FC)
private val PInk = Color(0xFF141C38)
private val PInk2 = Color(0xFF454E6A)
private val PMuted = Color(0xFF7D869C)
private val PLine = Color(0xFFE4EAF1)
private val PFestC = Color(0xFFE8541C)
private val PVrat = Color(0xFF7A3FC0)
private val PMuh = Color(0xFF1F9A55)
private val PCaut = Color(0xFFC98A0B)
private val PSnan = Color(0xFF1C8FB8)
private val PGold = Color(0xFFFFD98A)
private val PSky = Color(0xFF1A1550)

private sealed interface PScreen {
    data class Today(val sel: LocalDate) : PScreen
    data class Month(val ref: LocalDate, val sel: LocalDate? = null) : PScreen
    data class Fest(val d: LocalDate, val back: PScreen) : PScreen
    data class Muhurat(val type: String, val sel: LocalDate? = null) : PScreen
    data object Ask : PScreen
}

/** The Panchang tab. [today] and [nowMinutes] can be fixed for screen checks. */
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
    Box(Modifier.fillMaxSize().background(Page)) {
        val p = data ?: return@Box
        val lang = appLanguage()
        val day0 = p.clamp(today)
        var screen by remember {
            mutableStateOf<PScreen>(
                when (start) {
                    "month" -> PScreen.Month(LocalDate.of(2027, 1, 15), LocalDate.of(2027, 1, 15))
                    "fest" -> PScreen.Fest(LocalDate.of(2027, 1, 15), PScreen.Today(day0))
                    "muhurat" -> PScreen.Muhurat("विवाह")
                    "ask" -> PScreen.Ask
                    else -> PScreen.Today(day0)
                },
            )
        }
        // A tapped notification opens its day.
        val link = PanchangLink.date.value
        LaunchedEffect(link) {
            if (link != null) {
                screen = if (FEST_INFO.containsKey(link) || p.festsOn(link).isNotEmpty()) PScreen.Fest(link, PScreen.Today(day0)) else PScreen.Today(p.clamp(link))
                PanchangLink.date.value = null
            }
        }
        var bells by remember { mutableStateOf(PanchangPrefs.bells(ctx)) }
        var pendingBell by remember { mutableStateOf<LocalDate?>(null) }
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            pendingBell = null
        }
        val toggleBell: (LocalDate) -> Unit = { d ->
            val adding = d !in bells
            bells = if (adding) bells + d else bells - d
            PanchangPrefs.setBells(ctx, bells)
            PanchangAlarms.schedule(ctx)
            if (adding && Build.VERSION.SDK_INT >= 33 && !PanchangAlarms.canNotify(ctx) && pendingBell == null) {
                pendingBell = d
                runCatching { permission.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
        LaunchedEffect(lang) { PanchangPrefs.setLang(ctx, lang) }

        if (screen !is PScreen.Today) BackHandler {
            screen = when (val s = screen) {
                is PScreen.Fest -> s.back
                is PScreen.Month -> if (s.sel != null) s.copy(sel = null) else PScreen.Today(day0)
                else -> PScreen.Today(day0)
            }
        }

        when (val s = screen) {
            is PScreen.Today -> TodayScreen(
                p, lang, day0, s.sel, nowMinutes, bells, toggleBell,
                onDay = { screen = PScreen.Today(it) },
                onMonth = { screen = PScreen.Month(s.sel) },
                onFest = { screen = PScreen.Fest(it, s) },
                onMuhurat = { screen = PScreen.Muhurat("विवाह") },
                onAsk = { screen = PScreen.Ask },
            )
            is PScreen.Month -> MonthScreen(
                p, lang, day0, s.ref, s.sel, bells, toggleBell,
                onBack = { screen = PScreen.Today(day0) },
                onRef = { screen = PScreen.Month(it) },
                onSel = { screen = s.copy(sel = it) },
                onOpenDay = { screen = PScreen.Today(it) },
                onFest = { screen = PScreen.Fest(it, s.copy(sel = null)) },
            )
            is PScreen.Fest -> FestScreen(p, lang, day0, s.d, bells = bells, onBell = toggleBell, onBack = { screen = s.back }, onPandit = onOpenPujas, onBook = onOpenBook)
            is PScreen.Muhurat -> MuhuratScreen(p, lang, day0, s.type, s.sel, onBack = { screen = PScreen.Today(day0) }, onPick = { t, d -> screen = PScreen.Muhurat(t, d) }, onBookPandit = onOpenPujas)
            PScreen.Ask -> AskScreen(p, lang, day0, onBack = { screen = PScreen.Today(day0) }, onDay = { screen = PScreen.Today(it) }, onAskPandit = onAskPandit)
        }
    }
}

// ───────────────────────── small parts ─────────────────────────

private enum class PI_(val d: String) {
    BELL("M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 20a2 2 0 0 0 4 0"),
    DIYA("M3 13c2 5 16 5 18 0zM12 3c2.2 2.6 2.2 4.8 0 7-2.2-2.2-2.2-4.4 0-7z"),
    LOTUS("M12 20c-4-3-4-9 0-14 4 5 4 11 0 14zM12 20c-5 0-9-4-10-9 5 0 8 3 10 6M12 20c5 0 9-4 10-9-5 0-8 3-10 6"),
    WARN("M12 3 2 20h20zM12 10v4M12 17v.1"),
    DROP("M12 3c4 5 6 8 6 11a6 6 0 0 1-12 0c0-3 2-6 6-11z"),
    GRID("M5 4h14a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM3 9h18M8 2v4M16 2v4M7 13h2M11 13h2M15 13h2M7 17h2M11 17h2"),
    BACK("m15 5-7 7 7 7"),
    RING("M4 14a5 5 0 1 0 10 0a5 5 0 1 0-10 0M10 14a5 5 0 1 0 10 0a5 5 0 1 0-10 0M10 6l2-3 2 3"),
    MIC("M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11a7 7 0 0 0 14 0M12 18v3"),
    USER("M8 8a4 4 0 1 0 8 0a4 4 0 1 0-8 0M4 21c1.2-4 4.6-6 8-6s6.8 2 8 6"),
    BOOK("M4 4.5A1.5 1.5 0 0 1 5.5 3H20v15H5.5A1.5 1.5 0 0 0 4 19.5zM4 19.5A1.5 1.5 0 0 0 5.5 21H20"),
}

@Composable
private fun PIcon(icon: PI_, color: Color, size: Dp, modifier: Modifier = Modifier) {
    val path = remember(icon) { PathParser().parsePathString(icon.d).toPath() }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, Offset.Zero) { drawPath(path, color, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    }
}


private fun Modifier.card(r: Dp = 20.dp, color: Color = Color.White, elevation: Dp = 3.dp) =
    shadow(elevation, RoundedCornerShape(r), ambientColor = PNight.copy(alpha = 0.25f), spotColor = PNight.copy(alpha = 0.25f))
        .clip(RoundedCornerShape(r)).background(color)

/** The moon in the real phase of the tithi. */
@Composable
private fun Moon(x: PDay, size: Dp, modifier: Modifier = Modifier) {
    val n = x.tithiN
    val lit = if (n == 30) 0f else if (x.shukla) min(n, 15) / 15f else 1f - min(n, 15) / 15f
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

private fun dotColors(x: PDay): List<Color> {
    val s = linkedSetOf<Color>()
    x.events.forEach { e ->
        when (e.c) { "fest", "puja" -> s += PFestC; "vrat" -> s += PVrat; "muhurat" -> s += PMuh; "caution" -> s += PCaut }
    }
    return s.toList()
}

@Composable
private fun Dots(x: PDay) {
    Row(Modifier.height(5.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        dotColors(x).forEach { Box(Modifier.size(5.dp).clip(CircleShape).background(it)) }
    }
}

@Composable
private fun Header(title: String, onBack: (() -> Unit)?, trailing: (@Composable () -> Unit)? = null, bg: Color = Page) {
    Row(
        Modifier.fillMaxWidth().background(bg).windowInsetsPadding(WindowInsets.statusBars).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            RoundBtn(onBack) { PIcon(PI_.BACK, PInk2, 18.dp) }
            Spacer(Modifier.width(10.dp))
        }
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = PNight, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
private fun RoundBtn(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.size(34.dp).card(17.dp, elevation = 2.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun Sec(title: String, link: String? = null, onLink: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PNight, modifier = Modifier.weight(1f))
        if (link != null) Text(link, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PAkash, modifier = Modifier.clickable(onClick = onLink))
    }
}

/** A slow shine sweeping across a bright card. */
private fun Modifier.sweep(x: Float) = drawWithContent {
    drawContent()
    val cx = size.width * x
    drawRect(
        Brush.linearGradient(
            0f to Color.Transparent, 0.5f to Color.White.copy(alpha = 0.19f), 1f to Color.Transparent,
            start = Offset(cx - size.width * 0.15f, 0f), end = Offset(cx + size.width * 0.15f, size.height * 0.4f),
        ),
    )
}

@Composable
private fun sweepX(): Float {
    val t = rememberInfiniteTransition(label = "sweep")
    val x by t.animateFloat(1.5f, -0.6f, infiniteRepeatable(keyframes { durationMillis = 6000; 1.5f at 0; -0.6f at 3600; -0.6f at 6000 }), label = "x")
    return x
}

// ───────────────────────── what a day is ─────────────────────────

@Composable
private fun EventCards(p: Panchang, x: PDay, lang: String, belled: Boolean, onBell: () -> Unit) {
    val festNames = p.festsOn(x.date).mapNotNull { it.name.hi }
    val big = x.events.filter { it.major }.sortedByDescending { e -> if (festNames.any { e.t.hi.orEmpty().contains(it) }) 1 else 0 }
    val pj = x.events.filter { it.c == "puja" || it.c == "snan" }
    val cau = x.events.filter { it.c == "caution" }
    val minis = x.events.filter { it.c == "travel" || it.c == "parana" || it.c == "muhurat" }
    val m = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp).fillMaxWidth()

    if (big.isEmpty() && pj.isEmpty()) {
        val u = p.upcoming(x.date.plusDays(1), 1).firstOrNull()
        Column(m.card().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(PTx.calm.pick(lang), fontSize = 13.sp, color = PInk2, textAlign = TextAlign.Center)
            if (u != null) Text(
                "${PTx.next.pick(lang)}: ${u.name.pick(lang)} · ${PTx.inDays(daysBetween(x.date, u.date), lang)}",
                fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PFestC, textAlign = TextAlign.Center,
            )
        }
    }
    big.forEachIndexed { i, e ->
        val col = if (e.c == "vrat") PVrat else PFestC
        if (i == 0) {
            val colors = if (e.c == "vrat") listOf(Color(0xFF5B2A9E), Color(0xFF9A5BE0)) else listOf(PFestC, Color(0xFFFF9A3C))
            val sx = sweepX()
            Row(
                m.shadow(10.dp, RoundedCornerShape(20.dp), spotColor = col).clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(colors)).sweep(sx).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    PIcon(if (e.c == "vrat") PI_.DIYA else PI_.LOTUS, Color.White, 24.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.t.pick(lang), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, lineHeight = 19.sp)
                    Text("${x.month.pick(lang)} · ${x.tithi.pick(lang)}", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.92f), lineHeight = 15.sp)
                }
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(if (belled) Color.White else Color.White.copy(alpha = 0.18f)).clickable(onClick = onBell),
                    contentAlignment = Alignment.Center,
                ) { PIcon(PI_.BELL, if (belled) col else Color.White, 18.dp) }
            }
        } else {
            Row(
                m.card().drawWithContent { drawContent(); drawRect(col, size = Size(3.dp.toPx(), size.height)) }.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(if (e.c == "vrat") Color(0xFFF1E9FB) else Color(0xFFFFEFE4)), contentAlignment = Alignment.Center) {
                    PIcon(if (e.c == "vrat") PI_.DIYA else PI_.LOTUS, col, 22.dp)
                }
                Spacer(Modifier.width(12.dp))
                Text(e.t.pick(lang), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PInk, modifier = Modifier.weight(1f))
            }
        }
    }
    pj.forEach { e ->
        val snan = e.c == "snan"
        Row(m.card().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(if (snan) Color(0xFFE2F4FA) else Color(0xFFFFEFE4)), contentAlignment = Alignment.Center) {
                PIcon(if (snan) PI_.DROP else PI_.LOTUS, if (snan) PSnan else PFestC, 22.dp)
            }
            Spacer(Modifier.width(12.dp))
            Text(e.t.pick(lang), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PInk, modifier = Modifier.weight(1f))
        }
    }
    cau.forEach { e ->
        Row(
            m.clip(RoundedCornerShape(20.dp)).background(Color(0xFFFFF8E6)).border(1.dp, Color(0xFFF2D58A), RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFCE9B8)), contentAlignment = Alignment.Center) { PIcon(PI_.WARN, Color(0xFFB07A06), 22.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${e.n?.pick(lang).orEmpty()} · ${cautionText(e, lang)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PInk, lineHeight = 19.sp)
                Text(PTx.avoid.pick(lang), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = PMuted, lineHeight = 15.sp)
            }
        }
    }
    if (minis.isNotEmpty()) {
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            minis.forEach { e ->
                val c = when (e.c) { "muhurat" -> PMuh; "parana" -> PVrat; else -> Color(0xFF5A6680) }
                Row(Modifier.card(99.dp, elevation = 1.dp).padding(horizontal = 11.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(c))
                    Spacer(Modifier.width(6.dp))
                    Text(e.t.pick(lang), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PInk2, lineHeight = 15.sp)
                }
            }
        }
    }
}

// ───────────────────────── Today ─────────────────────────

@Composable
private fun TodayScreen(
    p: Panchang, lang: String, today: LocalDate, sel: LocalDate, nowMinutes: Int?, bells: Set<LocalDate>, onBell: (LocalDate) -> Unit,
    onDay: (LocalDate) -> Unit, onMonth: () -> Unit, onFest: (LocalDate) -> Unit, onMuhurat: () -> Unit, onAsk: () -> Unit,
) {
    val x = p.day(sel) ?: return
    val strip = (-5..9).map { sel.plusDays(it.toLong()) }.filter { p.day(it) != null }
    val tm = p.day(sel.plusDays(1))
    var open by remember(sel) { mutableStateOf(-1) }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Header(PTx.title.pick(lang), null, trailing = { RoundBtn(onMonth) { PIcon(PI_.GRID, PInk2, 18.dp) } })
            }
            item {
                val ls = rememberLazyListState(max(0, strip.indexOf(sel) - 3))
                LazyRow(state = ls, contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(strip, key = { it.toString() }) { d -> WeekDay(p.day(d)!!, lang, d == sel, d == today) { onDay(d) } }
                }
            }
            item { Hero(x, p.day(sel.plusDays(1)), lang, sel == today, if (sel == today) (nowMinutes ?: LocalTime.now().let { it.hour * 60 + it.minute }) else 12 * 60) }
            item { Sec(PTx.todayIs.pick(lang)) }
            item { Column { EventCards(p, x, lang, sel in bells) { onBell(sel) } } }
            if (tm != null) item {
                Row(
                    Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFFEEF2FB)).clickable { onDay(tm.date) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Moon(tm, 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${PTx.tomorrow.pick(lang)} · ${tm.tithi.pick(lang)}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PNight)
                        val ev = tm.events.filter { it.c !in setOf("info", "caution", "travel") }.take(2).joinToString(" · ") { it.t.pick(lang) }.ifEmpty { tm.paksha.pick(lang) }
                        Text(ev, fontSize = 12.5.sp, color = PInk2, lineHeight = 16.sp)
                    }
                }
            }
            item { Sec(PTx.upcoming.pick(lang), PTx.seeAll.pick(lang), onMonth) }
            item {
                Column(Modifier.padding(horizontal = 12.dp).card(22.dp).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    val ups = p.upcoming(sel.plusDays(1), 5)
                    ups.forEachIndexed { i, u -> UpcomingRow(p, u, lang, sel, u.date in bells, { onBell(u.date) }, { onFest(u.date) }, last = i == ups.lastIndex) }
                }
            }
            item { Sec(PTx.muhurat.pick(lang), PTx.seeAll.pick(lang), onMuhurat) }
            item {
                Column(
                    Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF0E7A47), Color(0xFF22A85E), Color(0xFF7CCB5A)))).clickable(onClick = onMuhurat).padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Text(PTx.muhSub.pick(lang), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("विवाह", "मुण्डन", "गृहप्रवेश").forEach { k ->
                            val m = p.muhurat.firstOrNull { it.key == k } ?: return@forEach
                            val d = m.dates.firstOrNull { !it.isBefore(sel) } ?: return@forEach
                            Text(
                                "${m.name.pick(lang).short()} · ${dateLabel(d, lang)}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White,
                                modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
            item { Sec(PTx.details.pick(lang)) }
            item { DetailTiles(x, lang, open) { open = if (open == it) -1 else it } }
        }
        AskBar(lang, onAsk, Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp, vertical = 10.dp))
    }
}

@Composable
private fun WeekDay(x: PDay, lang: String, sel: Boolean, today: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.width(44.dp).graphicsLayer { translationY = if (sel) -2.dp.toPx() else 0f }
            .then(if (sel) Modifier.shadow(8.dp, shape, spotColor = PFestC) else Modifier.shadow(1.dp, shape))
            .clip(shape)
            .background(if (sel) Brush.linearGradient(listOf(Color(0xFFFF9A3C), PFestC)) else Brush.linearGradient(listOf(Color.White, Color.White)))
            .then(if (today && !sel) Modifier.border(1.5.dp, Saffron, shape) else Modifier)
            .clickable(onClick = onClick).padding(top = 6.dp, bottom = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(weekShort(lang)[x.date.sundayIndex()], fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else PMuted, maxLines = 1, lineHeight = 12.sp)
        Text("${x.date.dayOfMonth}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else PInk, lineHeight = 20.sp)
        Spacer(Modifier.height(2.dp))
        Dots(x)
    }
}

@Composable
private fun Hero(x: PDay, next: PDay?, lang: String, isToday: Boolean, nowMin: Int) {
    val t = rememberInfiniteTransition(label = "sky")
    val tw by t.animateFloat(1f, 0.15f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "tw")
    val halo by t.animateFloat(1f, 1.08f, infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "halo")
    val pulse by t.animateFloat(11f, 15f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "pulse")
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier.padding(horizontal = 12.dp).fillMaxWidth().shadow(16.dp, shape, spotColor = PSky).clip(shape)
            .background(Brush.radialGradient(0f to Color(0xFF3A2F8F), 0.55f to PSky, 1f to Color(0xFF0E0B33), center = Offset(70f, 40f), radius = 1100f))
            .drawWithContent {
                // Stars twinkle in two groups.
                for (i in 0 until 18) {
                    val a = if (i % 2 == 0) tw else 1.15f - tw
                    drawCircle(Color.White.copy(alpha = a.coerceIn(0.1f, 1f)), 1.dp.toPx(), Offset(((i * 61) % 330).dp.toPx(), ((i * 29) % 110 + 6).dp.toPx()))
                }
                drawContent()
            },
    ) {
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(106.dp).graphicsLayer { scaleX = halo; scaleY = halo }
                        .background(Brush.radialGradient(listOf(Color(0x60FFF3C4), Color.Transparent)), CircleShape),
                )
                Moon(x, 86.dp)
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("${if (isToday) PTx.today.pick(lang) + " · " else ""}${x.weekday.pick(lang)}, ${dateLabel(x.date, lang, true)}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.85f))
                Text(x.tithi.pick(lang), fontFamily = TiroFamily, fontSize = 30.sp, lineHeight = 36.sp, color = Color.White)
                Text("${x.paksha.pick(lang)} · ${x.month.pick(lang)}", fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.95f), lineHeight = 16.sp)
                if (x.tithiEnd != null) Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = PGold, fontWeight = FontWeight.Bold)) { append("${clockText(x.tithiEnd, lang)} ${PTx.till.pick(lang)}") }
                        append(", ${PTx.then.pick(lang)} ${next?.tithi?.pick(lang).orEmpty()}")
                    },
                    fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.95f), lineHeight = 16.sp, modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
        SunPath(x, lang, nowMin, pulse)
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.12f)))
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)) {
            Text(PTx.year.pick(lang), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.92f), modifier = Modifier.weight(1f))
            Text("${PTx.nakshatra.pick(lang)}: ${x.nakshatra.pick(lang)}", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.92f))
        }
    }
}

/** The sun's path from sunrise to sunset, with the sun where it is now. */
@Composable
private fun SunPath(x: PDay, lang: String, nowMin: Int, pulse: Float) {
    val sr = x.sunrise
    val ss = x.sunset
    val f = ((nowMin - sr).toFloat() / (ss - sr)).coerceIn(0f, 1f)
    val day = nowMin in sr..ss
    Box(Modifier.padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 12.dp).fillMaxWidth().height(74.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / 332f
            val y0 = size.height * 62f / 74f
            val arc = Path().apply { moveTo(10 * k, y0); quadraticTo(166 * k, -42f / 74f * size.height, 322 * k, y0) }
            drawPath(arc, Color.White.copy(alpha = 0.19f), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx()))))
            drawLine(Color.White.copy(alpha = 0.15f), Offset(0f, y0), Offset(size.width, y0), 1f)
            if (day) {
                val pm = PathMeasure().apply { setPath(arc, false) }
                val done = Path()
                pm.getSegment(0f, pm.length * f, done, true)
                drawPath(done, PGold, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                val pos = pm.getPosition(pm.length * f)
                drawCircle(PGold.copy(alpha = 0.25f), pulse.dp.toPx(), pos)
                drawCircle(Color(0xFFFFC94D), 7.5.dp.toPx(), pos)
            }
        }
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(PTx.sunrise.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.9f), lineHeight = 12.sp)
            Text(clockText(sr, lang), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White, lineHeight = 15.sp)
        }
        Column(Modifier.align(Alignment.BottomEnd), horizontalAlignment = Alignment.End) {
            Text(PTx.sunset.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.9f), lineHeight = 12.sp)
            Text(clockText(ss, lang), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White, lineHeight = 15.sp)
        }
        val left = ss - nowMin
        Text(
            if (day) PTx.toSunset(left / 60, left % 60, lang) else "${PTx.night.pick(lang)} ${clockText(sr, lang)}",
            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PGold, maxLines = 1,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp),
        )
    }
}

@Composable
private fun UpcomingRow(p: Panchang, u: PUpcoming, lang: String, from: LocalDate, belled: Boolean, onBell: () -> Unit, onOpen: () -> Unit, last: Boolean) {
    val col = if (u.vrat) PVrat else PFestC
    val bg = if (u.vrat) Color(0xFFF1E9FB) else Color(0xFFFFEFE4)
    val y = p.day(u.date)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen)
            .drawWithContent {
                drawContent()
                if (!last) drawLine(PLine, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
            }
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(44.dp).clip(RoundedCornerShape(12.dp)).background(bg).padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${u.date.dayOfMonth}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = col, lineHeight = 20.sp)
            Text(monthName(u.date.monthValue, lang).take(if (lang == "en") 3 else 5), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = col, lineHeight = 12.sp, maxLines = 1)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(u.name.pick(lang), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (y != null) Text("${y.weekday.pick(lang)} · ${y.tithi.pick(lang)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = PMuted, lineHeight = 14.sp)
        }
        Text(
            PTx.inDays(daysBetween(from, u.date), lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = col, maxLines = 1,
            modifier = Modifier.clip(CircleShape).background(bg).padding(horizontal = 9.dp, vertical = 2.dp),
        )
        Spacer(Modifier.width(4.dp))
        Box(
            Modifier.size(30.dp).clip(CircleShape).background(if (belled) Saffron else Color.Transparent).clickable(onClick = onBell),
            contentAlignment = Alignment.Center,
        ) { PIcon(PI_.BELL, if (belled) Color.White else PMuted, 17.dp) }
    }
}

@Composable
private fun DetailTiles(x: PDay, lang: String, open: Int, onTap: (Int) -> Unit) {
    val tiles = listOf(
        "tithi" to x.tithi.pick(lang), "paksha" to x.paksha.pick(lang).short(), "month" to x.month.pick(lang).short(),
        "nakshatra" to x.nakshatra.pick(lang), "moonRashi" to x.moonRashi.pick(lang).short(), "solar" to "${x.solarDay}",
    )
    val label = mapOf("tithi" to PTx.tithi, "paksha" to PTx.paksha, "month" to PTx.month, "nakshatra" to PTx.nakshatra, "moonRashi" to PTx.moonRashi, "solar" to PTx.solar)
    // Rows of three; an opened tile takes a whole row of its own to explain itself.
    val rows = mutableListOf<List<Int>>()
    var cur = mutableListOf<Int>()
    tiles.indices.forEach { i ->
        if (i == open) {
            if (cur.isNotEmpty()) rows += cur
            rows += listOf(i); cur = mutableListOf()
        } else {
            cur += i
            if (cur.size == 3) { rows += cur; cur = mutableListOf() }
        }
    }
    if (cur.isNotEmpty()) rows += cur
    Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                r.forEach { i ->
                    val (k, v) = tiles[i]
                    val isOpen = i == open
                    Box(
                        Modifier.weight(if (isOpen) 3f else 1f).card(16.dp, if (isOpen) Color(0xFFFFF6EC) else Color.White, 1.dp).clickable { onTap(i) }.padding(horizontal = 10.dp, vertical = 9.dp),
                    ) {
                        Column {
                            Text(label[k]!!.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = PMuted, maxLines = 1, lineHeight = 13.sp)
                            Text(v, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = PInk, lineHeight = 17.sp)
                            if (isOpen) Text(PTx.ex[k]!!.pick(lang), fontSize = 12.sp, color = PInk2, lineHeight = 17.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                        Text(
                            "?", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = PMuted, textAlign = TextAlign.Center, lineHeight = 15.sp,
                            modifier = Modifier.align(Alignment.TopEnd).size(15.dp).clip(CircleShape).background(Color(0xFFEEF2F7)),
                        )
                    }
                }
                repeat(if (r.size < 3 && r.none { it == open }) 3 - r.size else 0) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun AskBar(lang: String, onAsk: () -> Unit, modifier: Modifier) {
    var i by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(2600); i = (i + 1) % PTx.askRot.size } }
    Row(
        modifier.fillMaxWidth().shadow(12.dp, RoundedCornerShape(18.dp), spotColor = PSky).clip(RoundedCornerShape(18.dp)).background(PSky)
            .clickable(onClick = onAsk).padding(start = 12.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { PIcon(PI_.DIYA, PGold, 17.dp) }
        Spacer(Modifier.width(10.dp))
        Text(PTx.ask.pick(lang) + " ", fontSize = 13.sp, color = Color.White.copy(alpha = 0.9f), maxLines = 1)
        AnimatedContent(i, transitionSpec = { (fadeIn() + slideInVertically { it / 2 }) togetherWith fadeOut() }, label = "rot", modifier = Modifier.weight(1f)) { k ->
            Text(PTx.askRot[k].pick(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.size(30.dp).clip(CircleShape).background(PGold), contentAlignment = Alignment.Center) { Text("➤", color = PSky, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp) }
    }
}

// ───────────────────────── Month ─────────────────────────

@Composable
private fun MonthScreen(
    p: Panchang, lang: String, today: LocalDate, ref: LocalDate, sel: LocalDate?, bells: Set<LocalDate>, onBell: (LocalDate) -> Unit,
    onBack: () -> Unit, onRef: (LocalDate) -> Unit, onSel: (LocalDate?) -> Unit, onOpenDay: (LocalDate) -> Unit, onFest: (LocalDate) -> Unit,
) {
    val first = ref.withDayOfMonth(1)
    val start = first.minusDays(first.sundayIndex().toLong())
    val cells = (0 until 42).map { start.plusDays(it.toLong()) }
    val inMonth = cells.filter { it.monthValue == ref.monthValue && p.day(it) != null }
    val lunar = inMonth.map { p.day(it)!!.month.pick(lang).short() }.distinct().joinToString(" – ")
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Header(PTx.title.pick(lang), onBack)
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                val prev = first.minusMonths(1)
                val next = first.plusMonths(1)
                Arrow("‹", p.day(prev.plusDays(27)) != null || p.day(prev.withDayOfMonth(prev.lengthOfMonth())) != null) { onRef(prev) }
                Text("${monthName(ref.monthValue, lang)} ${ref.year}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = PNight, modifier = Modifier.padding(horizontal = 8.dp))
                Arrow("›", p.day(next) != null) { onRef(next) }
                Spacer(Modifier.weight(1f))
                Text(lunar, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PMuted, maxLines = 1)
            }
            Column(Modifier.padding(horizontal = 10.dp).card(22.dp).padding(8.dp)) {
                Row {
                    weekShort(lang).forEach { Text(it, Modifier.weight(1f).padding(top = 2.dp, bottom = 6.dp), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = PMuted, textAlign = TextAlign.Center, maxLines = 1) }
                }
                cells.chunked(7).forEach { week ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(bottom = 3.dp)) {
                        week.forEach { d -> Cell(p.day(d), d, lang, out = d.monthValue != ref.monthValue, isToday = d == today, isSel = d == sel, Modifier.weight(1f)) { if (p.day(d) != null) onSel(d) } }
                    }
                }
            }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(PFestC, PVrat, PMuh, PCaut).forEachIndexed { i, c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(c))
                        Spacer(Modifier.width(4.dp))
                        Text(PTx.legend[i].pick(lang), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PInk2)
                    }
                }
            }
            Sec(PTx.upcoming.pick(lang))
            val fs = p.fests.filter { it.date.monthValue == ref.monthValue && it.date.year == ref.year }
            Column(Modifier.padding(horizontal = 12.dp).card(22.dp).padding(horizontal = 12.dp, vertical = 6.dp)) {
                if (fs.isEmpty()) Text("—", color = PMuted, modifier = Modifier.padding(10.dp))
                fs.forEachIndexed { i, f ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onFest(f.date) }.drawWithContent {
                            drawContent()
                            if (i < fs.lastIndex) drawLine(PLine, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
                        }.padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.width(44.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFEFE4)).padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${f.date.dayOfMonth}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PFestC, lineHeight = 20.sp)
                            Text(weekShort(lang)[f.date.sundayIndex()], fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = PFestC, lineHeight = 12.sp, maxLines = 1)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(f.name.pick(lang), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(f.tithi.pick(if (lang == "mai") "mai" else "en"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = PMuted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(if (sel != null) 340.dp else 20.dp))
        }
        val sx = sel?.let { p.day(it) }
        androidx.compose.animation.AnimatedVisibility(
            sx != null, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it }, exit = androidx.compose.animation.slideOutVertically { it },
        ) {
            val y = sx ?: return@AnimatedVisibility
            Column(
                Modifier.fillMaxWidth().heightIn(max = 460.dp).shadow(24.dp, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), spotColor = PNight)
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(Color.White).verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 12.dp),
            ) {
                Box(Modifier.fillMaxWidth().clickable { onSel(null) }.padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(40.dp, 4.dp).clip(CircleShape).background(Color(0xFFD5DCE7)))
                }
                Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Moon(y, 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("${y.weekday.pick(lang)}, ${dateLabel(y.date, lang, true)}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = PInk)
                        Text("${y.tithi.pick(lang)} · ${y.paksha.pick(lang).short()} · ${y.month.pick(lang).short()}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PMuted)
                    }
                }
                EventCards(p, y, lang, y.date in bells) { onBell(y.date) }
                Box(
                    Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFFEEF2FB)).clickable { onOpenDay(y.date) }.padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("${PTx.details.pick(lang)} ›", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PNight) }
            }
        }
    }
}

@Composable
private fun Arrow(t: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(30.dp).card(15.dp, elevation = 2.dp).graphicsLayer { alpha = if (enabled) 1f else 0.35f }.clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(t, fontWeight = FontWeight.ExtraBold, color = PInk2, fontSize = 16.sp) }
}

@Composable
private fun Cell(x: PDay?, d: LocalDate, lang: String, out: Boolean, isToday: Boolean, isSel: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.height(56.dp).clip(shape).background(if (isSel) Color(0xFFFFE9D6) else Color.Transparent)
            .then(if (isToday) Modifier.border(1.5.dp, Saffron, shape) else Modifier)
            .graphicsLayer { alpha = if (out || x == null) 0.3f else 1f }
            .clickable(enabled = x != null, onClick = onClick),
    ) {
        Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val fest = x?.events?.any { it.c == "fest" } == true
            Text("${d.dayOfMonth}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (fest) PFestC else PInk, lineHeight = 17.sp)
            if (x != null) {
                val en = lang == "en"
                val tl = when (x.tithiN) {
                    30 -> if (en) "Amavas" else "अमा"
                    15 -> if (en) "Purnima" else "पूर्णि"
                    else -> (if (x.shukla) (if (en) "S" else "शु") else (if (en) "K" else "कृ")) + x.tithiN
                }
                Text(tl, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = PMuted, maxLines = 1, lineHeight = 11.sp)
                Spacer(Modifier.height(2.dp))
                Dots(x)
            }
        }
        if (x != null && (x.tithiN == 15 || x.tithiN == 30)) {
            Canvas(Modifier.align(Alignment.TopEnd).padding(3.dp).size(10.dp)) {
                if (x.tithiN == 15) drawCircle(Color(0xFFF2C86A), size.minDimension / 2 * 0.9f) else drawCircle(Color(0xFF2B2668), size.minDimension / 2 * 0.8f)
            }
        }
    }
}

// ───────────────────────── Festival ─────────────────────────

@Composable
private fun FestScreen(
    p: Panchang, lang: String, today: LocalDate, d: LocalDate, bells: Set<LocalDate>, onBell: (LocalDate) -> Unit,
    onBack: () -> Unit, onPandit: () -> Unit, onBook: (String) -> Unit,
) {
    val x = p.day(d) ?: return
    val info = FEST_INFO[d]
    val f = p.festsOn(d).firstOrNull()
    val name = f?.name?.pick(lang) ?: (x.events.firstOrNull { e -> e.major } ?: x.events.firstOrNull())?.t?.pick(lang) ?: x.tithi.pick(lang)
    val n = daysBetween(today, d)
    val belled = d in bells
    val kite = rememberInfiniteTransition(label = "kite")
    val k by kite.animateFloat(0f, 1f, infiniteRepeatable(tween(2500), RepeatMode.Reverse), label = "k")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(
            Modifier.fillMaxWidth().background(Brush.linearGradient(0f to Color(0xFFFF8A3D), 0.55f to PFestC, 1f to Color(0xFF9C2A0C), start = Offset(0f, 0f), end = Offset(400f, 1100f)))
                .windowInsetsPadding(WindowInsets.statusBars).height(250.dp),
        ) {
            // Sun rays in the corner.
            Canvas(Modifier.align(Alignment.TopEnd).offset(x = 40.dp, y = (-30).dp).size(200.dp).graphicsLayer { alpha = 0.25f }) {
                val c = center
                drawCircle(Color(0xFFFFE38A), size.width * 0.22f, c)
                for (i in 0 until 16) rotate(i * 22.5f, c) { drawLine(Color(0xFFFFE38A), Offset(c.x, size.height * 0.1f), Offset(c.x, size.height * 0.24f), 3.dp.toPx()) }
            }
            if (d == LocalDate.of(2027, 1, 15)) {
                listOf(Triple(230, 30, Color(0xFFFFD24D)), Triple(290, 80, Color(0xFF4FC3F7)), Triple(190, 96, Color(0xFFF05A7E))).forEachIndexed { i, (l, tp, c) ->
                    val ph = if (i % 2 == 0) k else 1 - k
                    Canvas(
                        Modifier.offset(l.dp, tp.dp).size(40.dp, 64.dp).graphicsLayer { translationX = -10.dp.toPx() * ph; translationY = -8.dp.toPx() * ph; rotationZ = -6f * ph },
                    ) {
                        val s = size.width / 40f
                        val kp = Path().apply { moveTo(20 * s, 2 * s); lineTo(38 * s, 22 * s); lineTo(20 * s, 42 * s); lineTo(2 * s, 22 * s); close() }
                        drawPath(kp, c)
                        drawLine(Color.White.copy(alpha = 0.55f), Offset(20 * s, 2 * s), Offset(20 * s, 42 * s), 1.2f * s)
                        drawLine(Color.White.copy(alpha = 0.55f), Offset(2 * s, 22 * s), Offset(38 * s, 22 * s), 1.2f * s)
                        val tail = Path().apply { moveTo(20 * s, 42 * s); cubicTo(16 * s, 48 * s, 24 * s, 52 * s, 20 * s, 58 * s); quadraticTo(24 * s, 62 * s, 22 * s, 64 * s) }
                        drawPath(tail, Color.White, style = Stroke(1.2f * s))
                    }
                }
            }
            Box(Modifier.padding(start = 14.dp, top = 8.dp).size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                PIcon(PI_.BACK, Color.White, 18.dp)
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = 18.dp, end = 18.dp, bottom = 18.dp)) {
                Text("${x.weekday.pick(lang)}, ${dateLabel(d, lang, true)} · ${x.tithi.pick(lang)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.92f))
                Text(name, fontFamily = TiroFamily, fontSize = 30.sp, lineHeight = 36.sp, color = Color.White)
                if (info != null) Text(info.alt.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.92f))
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (n >= 0) CountBox("$n", PTx.dayLeft.pick(lang))
                    CountBox(x.month.pick(lang).short(), PTx.month.pick(lang))
                    CountBox(x.paksha.pick(lang).short().replace(" पक्ष", "").replace("पक्ष", "").replace(" paksha", ""), PTx.paksha.pick(lang))
                }
            }
        }
        if (info != null) {
            Sec(PTx.steps.pick(lang))
            Column(Modifier.padding(horizontal = 12.dp).card(22.dp).padding(horizontal = 14.dp, vertical = 6.dp)) {
                info.steps.forEachIndexed { i, (a, b) ->
                    Row(Modifier.padding(vertical = 10.dp)) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFFFE9D6)), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", fontWeight = FontWeight.ExtraBold, color = PFestC, fontSize = 14.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(a.pick(lang), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PInk)
                            Text(b.pick(lang), fontSize = 12.sp, color = PInk2, lineHeight = 17.sp)
                        }
                    }
                    if (i < info.steps.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(PLine))
                }
            }
            Column(
                Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFFFFF3EC))
                    .border(1.dp, Color(0xFFF3B48A), RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PIcon(PI_.LOTUS, PFestC, 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(PTx.mith.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7A2E0C))
                }
                Text(info.mithila.pick(lang), fontSize = 12.5.sp, color = Color(0xFF7A2E0C), lineHeight = 19.sp)
            }
        } else {
            Sec(PTx.todayIs.pick(lang))
            EventCards(p, x, lang, belled) { onBell(d) }
        }
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Act(PI_.BELL, if (belled) PTx.reminded.pick(lang) else PTx.remind.pick(lang), if (belled) PFestC else Color(0xFFFFEFE4), if (belled) Color.White else PFestC, Modifier.weight(1f)) { onBell(d) }
                Act(PI_.USER, PTx.pandit.pick(lang), Color(0xFFE3F6F4), Color(0xFF0A6E6B), Modifier.weight(1f), onPandit)
            }
            if (info?.bookId != null) Act(PI_.BOOK, "${PTx.read.pick(lang)}: ${if (lang == "en") "Aditya Hridayam" else "आदित्य हृदयम्"}", Color(0xFFFFF6DE), Color(0xFF8A5A06), Modifier.fillMaxWidth()) { onBook(info.bookId) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CountBox(big: String, small: String) {
    Column(Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(big, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, lineHeight = 22.sp, maxLines = 1)
        Text(small, fontSize = 10.sp, color = Color.White, lineHeight = 12.sp, maxLines = 1)
    }
}

@Composable
private fun Act(icon: PI_, text: String, bg: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Row(modifier.clip(RoundedCornerShape(18.dp)).background(bg).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, fg, 18.dp)
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ───────────────────────── Muhurat ─────────────────────────

@Composable
private fun MuhuratScreen(p: Panchang, lang: String, today: LocalDate, type: String, sel0: LocalDate?, onBack: () -> Unit, onPick: (String, LocalDate?) -> Unit, onBookPandit: () -> Unit) {
    val m = p.muhurat.firstOrNull { it.key == type } ?: p.muhurat.first()
    val up = m.dates.filter { !it.isBefore(today) }
    val sel = sel0 ?: up.firstOrNull()
    val x = sel?.let { p.day(it) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Header(PTx.muhurat.pick(lang), onBack)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 10.dp, top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            p.muhurat.forEach { mm ->
                val on = mm.key == m.key
                Text(
                    mm.name.pick(lang).short(), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = if (on) Color.White else PInk2,
                    modifier = Modifier.card(99.dp, if (on) PMuh else Color.White, 2.dp).clickable { onPick(mm.key, null) }.padding(horizontal = 13.dp, vertical = 6.dp),
                )
            }
        }
        if (x != null && sel != null) {
            Box(
                Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF0E7A47), Color(0xFF22A85E), Color(0xFF7CCB5A)))).padding(14.dp),
            ) {
                val ring = m.key == "विवाह" || m.key == "द्विरागमन"
                PIcon(if (ring) PI_.RING else PI_.LOTUS, Color.White.copy(alpha = 0.25f), 110.dp, Modifier.align(Alignment.BottomEnd).offset(x = 10.dp, y = 14.dp))
                Column {
                    Text("${if (sel == up.firstOrNull()) PTx.nextDate.pick(lang) + " · " else ""}${m.name.pick(lang)}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.9f))
                    Text("${x.weekday.pick(lang)}, ${dateLabel(sel, lang, true)}", fontFamily = TiroFamily, fontSize = 24.sp, lineHeight = 30.sp, color = Color.White)
                    Text(
                        "${x.tithi.pick(lang)} · ${x.paksha.pick(lang).short()} · ${PTx.nakshatra.pick(lang)}: ${x.nakshatra.pick(lang)} · ${PTx.inDays(daysBetween(today, sel), lang)}",
                        fontSize = 12.sp, color = Color.White.copy(alpha = 0.95f), lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp),
                    )
                    Text(
                        PTx.book.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0E6A38),
                        modifier = Modifier.padding(top = 10.dp).clip(CircleShape).background(Color.White).clickable(onClick = onBookPandit).padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        } else {
            Text(PTx.noMore.pick(lang), fontSize = 13.sp, color = PInk2, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 12.dp).fillMaxWidth().card().padding(14.dp))
        }
        up.groupBy { it.withDayOfMonth(1) }.forEach { (mon, ds) ->
            Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp).fillMaxWidth().card(20.dp).padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text("${monthName(mon.monthValue, lang)} ${mon.year}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PMuted)
                Spacer(Modifier.height(6.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ds.forEach { d ->
                        val on = d == sel
                        Column(
                            Modifier.width(52.dp).graphicsLayer { scaleX = if (on) 1.06f else 1f; scaleY = if (on) 1.06f else 1f }
                                .clip(RoundedCornerShape(14.dp)).background(if (on) PMuh else Color(0xFFEAF7EF)).clickable { onPick(m.key, d) }.padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("${d.dayOfMonth}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else Color(0xFF0E6A38), lineHeight = 19.sp)
                            Text(weekShort(lang)[d.sundayIndex()], fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else Color(0xFF3F7A57), lineHeight = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

// ───────────────────────── Ask the Panchang ─────────────────────────

private data class Msg(val me: Boolean, val text: String, val answer: PAnswer? = null)

/** The chat stays while the app is open. */
private val chatLog = mutableStateListOf<Msg>()

@Composable
private fun AskScreen(p: Panchang, lang: String, today: LocalDate, onBack: () -> Unit, onDay: (LocalDate) -> Unit, onAskPandit: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var typing by remember { mutableIntStateOf(0) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Each question is answered from the data at once; the answer shows after a short "typing" pause.
    val send: (String) -> Unit = { raw ->
        val q = raw.trim()
        if (q.isNotEmpty()) {
            chatLog += Msg(true, q)
            input = ""
            val a = p.answer(q, today, lang)
            scope.launch {
                typing++
                runCatching { list.animateScrollToItem(chatLog.size + 1) }
                delay(700)
                chatLog += Msg(false, "", a)
                typing--
                runCatching { list.animateScrollToItem(chatLog.size) }
            }
        }
    }
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(send)
    }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0xFFF1EEFF), 0.4f to Page)).imePadding()) {
        Header(PTx.ask.pick(lang).removeSuffix("…"), onBack, bg = Color(0xFFF1EEFF))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Bubble(false) { Text(PTx.hello.pick(lang), fontSize = 13.5.sp, color = PInk, lineHeight = 20.sp) } }
            itemsIndexed(chatLog) { _, m ->
                if (m.me) Bubble(true) { Text(m.text, fontSize = 13.5.sp, color = Color.White, lineHeight = 20.sp) }
                else m.answer?.let { a -> Bubble(false) { AnswerView(p, a, lang, today, onDay, onAskPandit) } }
            }
            if (typing > 0) item { Bubble(false) { TypingDots() } }
        }
        LazyRow(Modifier.background(Page), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PTx.sugg) { s ->
                Text(
                    s.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3A2F8F),
                    modifier = Modifier.card(99.dp, elevation = 2.dp).clickable { send(s.pick(lang)) }.padding(horizontal = 11.dp, vertical = 5.dp),
                )
            }
        }
        Row(Modifier.background(Page).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).card(20.dp, elevation = 2.dp).clickable {
                    val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (lang == "en") "en-IN" else "hi-IN")
                    try { speech.launch(i) } catch (_: ActivityNotFoundException) { onAskPandit() }
                },
                contentAlignment = Alignment.Center,
            ) { PIcon(PI_.MIC, PSky, 18.dp) }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f).card(16.dp, elevation = 2.dp).padding(horizontal = 14.dp, vertical = 11.dp)) {
                if (input.isEmpty()) Text(PTx.ask.pick(lang), fontSize = 14.sp, color = PMuted, maxLines = 1)
                BasicTextField(
                    input, { input = it }, singleLine = true,
                    textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = PInk, fontFamily = MuktaFamily),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(input) }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(40.dp).clip(CircleShape).background(PSky).clickable { send(input) }, contentAlignment = Alignment.Center) {
                Text("➤", color = PGold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun Bubble(me: Boolean, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (me) Alignment.CenterEnd else Alignment.CenterStart) {
        val shape = if (me) RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp) else RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp)
        Box(
            Modifier.fillMaxWidth(0.86f).wrapContentWidth(if (me) Alignment.End else Alignment.Start)
                .then(if (me) Modifier.clip(shape).background(PSky) else Modifier.shadow(2.dp, shape).clip(shape).background(Color.White))
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) { content() }
    }
}

private fun bold(s: String): AnnotatedString = buildAnnotatedString {
    s.split("**").forEachIndexed { i, part -> if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) } else append(part) }
}

@Composable
private fun AnswerView(p: Panchang, a: PAnswer, lang: String, today: LocalDate, onDay: (LocalDate) -> Unit, onAskPandit: () -> Unit) {
    Column {
        Text(bold(a.text), fontSize = 13.5.sp, color = PInk, lineHeight = 20.sp)
        a.day?.let { p.day(it) }?.let { y ->
            Row(
                Modifier.padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF3EC)).clickable { onDay(y.date) }.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Moon(y, 34.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("${y.weekday.pick(lang)}, ${dateLabel(y.date, lang, true)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PInk)
                    Text("${y.tithi.pick(lang)} · ${PTx.inDays(daysBetween(today, y.date), lang)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PMuted)
                }
            }
        }
        if (a.source) Text(PTx.src.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = PMuted, modifier = Modifier.padding(top = 6.dp))
        if (a.offerPandit) Text(
            PTx.askPandit.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
            modifier = Modifier.padding(top = 8.dp).clip(CircleShape).background(Color(0xFF0A6E6B)).clickable(onClick = onAskPandit).padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun TypingDots() {
    val t = rememberInfiniteTransition(label = "dots")
    Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (0..2).forEach { i ->
            val y by t.animateFloat(0f, 1f, infiniteRepeatable(tween(500, delayMillis = i * 150), RepeatMode.Reverse), label = "d$i")
            Box(Modifier.size(7.dp).graphicsLayer { translationY = -4.dp.toPx() * y; alpha = 1f - 0.6f * y }.clip(CircleShape).background(Color(0xFF8A7FD8)))
        }
    }
}

// ───────────────────────── Home strip ─────────────────────────

/** One line on Home: "आज: चतुर्दशी · पूर्णिमा व्रत". Tapping it opens the Panchang. */
@Composable
fun PanchangStrip(onOpen: () -> Unit, modifier: Modifier = Modifier, today: LocalDate = LocalDate.now()) {
    val ctx = LocalContext.current
    val data by produceState<Panchang?>(null) { value = withContext(Dispatchers.IO) { runCatching { Panchang.get(ctx) }.getOrNull() } }
    val x = data?.day(today) ?: return
    val lang = appLanguage()
    val ev = x.events.filter { it.major }.joinToString(" · ") { it.t.pick(lang) }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(Color(0xFF2A2170), PSky))).clickable(onClick = onOpen)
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
