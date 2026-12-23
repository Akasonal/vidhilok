package com.vidhilok.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.Vidhilok
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val MITHILA_RED = Color(0xFFB8322A)

/**
 * Mithila Pothi: the festival wheel of the Maithil year. Turn it (or tap a month) to see that month's
 * festivals and their books; Mithila's own kathas are listed below.
 */
@Composable
fun MithilaScreen(library: Load<List<BookSummary>>, onLoadLibrary: () -> Unit, onOpenBook: (String) -> Unit, onBack: () -> Unit) {
    val lang = appLanguage()
    val titles = (library as? Load.Ready)?.value.orEmpty().associate { it.id to it.title }
    BookOpenerHost({ titles[it]?.pick(lang).orEmpty() }, onOpenBook) { open -> MithilaContent(library, onLoadLibrary, open, onBack) }
}

@Composable
private fun MithilaContent(library: Load<List<BookSummary>>, onLoadLibrary: () -> Unit, onOpenBook: (String) -> Unit, onBack: () -> Unit) {
    LaunchedEffect(Unit) { onLoadLibrary() }
    val lang = appLanguage()
    val p = Vidhilok.palette
    val now = remember { approxMonthIndex(LocalDate.now()) }
    var sel by rememberSaveable { mutableIntStateOf(now) }
    val books = (library as? Load.Ready)?.value.orEmpty()
    val byId = books.associateBy { it.id }
    val month = MONTHS[sel]
    val ritu = RITUS[month.ritu]

    LazyColumn(Modifier.fillMaxSize().background(Color(0xFFFFFBF5)), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFCE4DF), Color(0xFFFFFBF5))))
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 12.dp, end = 20.dp, top = 4.dp, bottom = 8.dp),
            ) {
                Row(
                    Modifier.clip(CircleShape).clickable(onClick = onBack).padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LineIconView(LineIcon.BACK, MITHILA_RED, Modifier.size(24.dp), strokeWidth = 2.2f)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.back), style = MaterialTheme.typography.labelLarge, color = MITHILA_RED)
                }
                Column(Modifier.padding(start = 8.dp)) {
                    Text(Tx.mithila.pick(lang), style = MaterialTheme.typography.headlineSmall, color = MITHILA_RED)
                    Text(Tx.wheelSub.pick(lang), style = MaterialTheme.typography.bodySmall, color = p.muted)
                }
            }
        }
        item { FestivalWheel(sel, now, onSelect = { sel = it }, modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp)) }
        item {
            Text(
                Tx.wheelHint.pick(lang) + " · " + Tx.approxNote.pick(lang),
                style = MaterialTheme.typography.labelSmall,
                color = p.muted,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        item {
            Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(month.name.pick(lang), style = MaterialTheme.typography.headlineSmall, color = ritu.strong)
                Spacer(Modifier.width(10.dp))
                Text(
                    ritu.name.pick(lang) + if (lang != "en") " " + Tx.ritu.pick(lang) else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = ritu.strong,
                    modifier = Modifier.clip(CircleShape).background(ritu.tint).padding(horizontal = 10.dp, vertical = 4.dp),
                )
                if (sel == now) {
                    Spacer(Modifier.width(8.dp))
                    Text(Tx.now.pick(lang), style = MaterialTheme.typography.labelMedium, color = Color.White,
                        modifier = Modifier.clip(CircleShape).background(MITHILA_RED).padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
        }
        if (month.festivals.isEmpty()) {
            item {
                val next = (1..12).map { (sel + it) % 12 }.first { MONTHS[it].festivals.isNotEmpty() }
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(Tx.quiet.pick(lang), style = MaterialTheme.typography.bodyMedium, color = p.muted)
                    Text(
                        "${Tx.nextFestival.pick(lang)}: ${MONTHS[next].festivals.first().title.pick(lang)} (${MONTHS[next].name.pick(lang)})  ›",
                        style = MaterialTheme.typography.labelLarge,
                        color = MITHILA_RED,
                        modifier = Modifier.clip(CircleShape).clickable { sel = next }.padding(vertical = 8.dp),
                    )
                }
            }
        } else {
            month.festivals.forEach { f ->
                item { FestivalCard(f, ritu, byId, lang, onOpenBook) }
            }
        }
        val mithilaBooks = books.filter { it.mithila }
        if (mithilaBooks.isNotEmpty()) {
            item {
                Text(Tx.mithilaBooks.pick(lang), style = MaterialTheme.typography.titleLarge, color = p.ink,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp))
            }
            mithilaBooks.forEach { b ->
                item(key = b.id) {
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenBook(b.id) }.padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BookObject(b.id, 42.dp, 56.dp, elevation = 4.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(b.title.pick(lang), style = MaterialTheme.typography.titleMedium, color = p.ink)
                            Text(bookMeta(b, lang), style = MaterialTheme.typography.bodySmall, color = p.muted)
                        }
                        Text("›", style = MaterialTheme.typography.titleLarge, color = p.muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun FestivalCard(f: Festival, ritu: Ritu, byId: Map<String, BookSummary>, lang: String, onOpenBook: (String) -> Unit) {
    val p = Vidhilok.palette
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        shape = RoundedCornerShape(22.dp),
        color = p.paper,
        border = BorderStroke(1.dp, ritu.tint),
    ) {
        Row(Modifier.padding(14.dp)) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(ritu.tint), contentAlignment = Alignment.Center) {
                EmblemIcon(f.emblem, ritu.strong, Modifier.size(40.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(f.title.pick(lang), style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text(f.about.pick(lang), style = MaterialTheme.typography.bodySmall, color = p.muted)
                Text(f.whenText.pick(lang), style = MaterialTheme.typography.labelSmall, color = ritu.strong)
                val bookId = f.book ?: f.recommend
                val book = bookId?.let { byId[it] }
                if (book != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "▶ ${Tx.read.pick(lang)}: ${book.title.pick(lang)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.clip(CircleShape).background(ritu.strong).clickable { onOpenBook(book.id) }.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                } else if (f.book != null) {
                    Text(Tx.bookSoon.pick(lang), style = MaterialTheme.typography.labelSmall, color = p.muted)
                }
            }
        }
    }
}

/** The year as a turning wheel: twelve months in their season's colours, the chosen one at the top. */
@Composable
private fun FestivalWheel(sel: Int, now: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    val lang = appLanguage()
    val scope = rememberCoroutineScope()
    val rot = remember { Animatable(-sel * 30f) }
    LaunchedEffect(sel) {
        // Turn the short way round to the chosen month.
        val target = -sel * 30f
        val current = rot.value
        val nearest = target + 360f * ((current - target) / 360f).roundToInt()
        rot.animateTo(nearest, spring(dampingRatio = 0.8f))
    }
    val measurer = rememberTextMeasurer()
    val ticks = listOf(MITHILA_RED, Color(0xFFE0A526), Color(0xFF3E7D4F), Color(0xFF27408B))
    fun monthAt(pos: Offset, w: Float, h: Float): Int {
        val a = Math.toDegrees(atan2((pos.y - h / 2).toDouble(), (pos.x - w / 2).toDouble())).toFloat() + 90f // 0 = top
        val rel = ((a - rot.value) % 360f + 360f) % 360f
        return ((rel / 30f).roundToInt()) % 12
    }
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val r = hypot(pos.x - size.width / 2f, pos.y - size.height / 2f)
                    if (r > size.width * 0.2f) onSelect(monthAt(pos, size.width.toFloat(), size.height.toFloat()))
                }
            }
            .pointerInput(Unit) {
                var last = 0f
                detectDragGestures(
                    onDragStart = { o -> last = Math.toDegrees(atan2((o.y - size.height / 2f).toDouble(), (o.x - size.width / 2f).toDouble())).toFloat() },
                    onDragEnd = {
                        val m = ((-(rot.value / 30f)).roundToInt() % 12 + 12) % 12
                        onSelect(m)
                        scope.launch { rot.animateTo(-30f * (-(rot.value / 30f)).roundToInt(), spring(dampingRatio = 0.8f)) }
                    },
                ) { change, _ ->
                    change.consume()
                    val a = Math.toDegrees(atan2((change.position.y - size.height / 2f).toDouble(), (change.position.x - size.width / 2f).toDouble())).toFloat()
                    var d = a - last
                    if (d > 180) d -= 360
                    if (d < -180) d += 360
                    last = a
                    scope.launch { rot.snapTo(rot.value + d) }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            val R = size.minDimension / 2
            // Outer border of small coloured ticks, like a painted Mithila frame.
            for (k in 0 until 48) {
                val start = k * 7.5f + rot.value
                drawArc(ticks[k % 4], start, 6.6f, useCenter = false, topLeft = Offset(c.x - R * 0.955f, c.y - R * 0.955f),
                    size = Size(R * 1.91f, R * 1.91f), style = Stroke(R * 0.05f))
            }
            for (j in 0 until 12) {
                val ritu = RITUS[MONTHS[j].ritu]
                val start = -90f + j * 30f + rot.value - 15f
                val chosen = j == sel
                val mid = R * 0.66f
                drawArc(
                    if (chosen) ritu.strong else ritu.tint, start + 0.8f, 28.4f, useCenter = false,
                    topLeft = Offset(c.x - mid, c.y - mid), size = Size(mid * 2, mid * 2), style = Stroke(R * (if (chosen) 0.44f else 0.40f)),
                )
                val a = Math.toRadians((start + 15f).toDouble())
                val tr = R * 0.66f
                val label = MONTHS[j].name.pick(lang)
                val layout = measurer.measure(label, TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (chosen) Color.White else ritu.strong))
                drawText(layout, topLeft = Offset(c.x + (tr * cos(a)).toFloat() - layout.size.width / 2, c.y + (tr * sin(a)).toFloat() - layout.size.height / 2))
                if (MONTHS[j].festivals.isNotEmpty()) {
                    val dr = R * 0.82f
                    drawCircle(if (chosen) Color.White else ritu.strong, R * 0.022f, Offset(c.x + (dr * cos(a)).toFloat(), c.y + (dr * sin(a)).toFloat()))
                }
                if (j == now) {
                    val nr = R * 0.49f
                    drawCircle(MITHILA_RED, R * 0.025f, Offset(c.x + (nr * cos(a)).toFloat(), c.y + (nr * sin(a)).toFloat()))
                }
            }
            // Hub.
            drawCircle(Color.White, R * 0.40f, c)
            drawCircle(MITHILA_RED, R * 0.40f, c, style = Stroke(2.dp.toPx()))
            drawCircle(Color(0xFFFBEFD6), R * 0.33f, c)
            // Pointer at the top.
            val tri = Path().apply {
                moveTo(c.x, c.y - R * 0.88f + R * 0.02f)
                lineTo(c.x - R * 0.05f, c.y - R * 0.99f)
                lineTo(c.x + R * 0.05f, c.y - R * 0.99f)
                close()
            }
            drawPath(tri, MITHILA_RED)
        }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Tx.wheel.pick(lang), style = MaterialTheme.typography.labelSmall, color = Vidhilok.palette.muted)
            Text(MONTHS[sel].name.pick(lang), style = MaterialTheme.typography.titleLarge, color = MITHILA_RED)
            val n = MONTHS[sel].festivals.size
            if (n > 0) Text("${num(n, lang)} ${if (lang == "en") "festival" + (if (n > 1) "s" else "") else if (lang == "mai") "पावनि" else "पर्व"}",
                style = MaterialTheme.typography.labelSmall, color = Vidhilok.palette.muted)
        }
    }
}
