package com.vidhilok.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.TiroFamily
import com.vidhilok.core.designsystem.Vidhilok

/*
 * The index of a long book (design durga-chapters-v5): a maroon and gold top, search, "pick up where
 * you stopped", and three equal panels that are always open: before the paath, chapters, after it.
 * Temple doors swing open over the panels the first time the book is opened.
 */

internal val Maroon = Color(0xFF6E1530)
private val MaroonDeep = Color(0xFF3A0B1D)
private val MaroonLight = Color(0xFF8E2340)
private val GoldText = Color(0xFFF4D58A)
private val GoldLine = Color(0xFFE7C27A)
private val Cream = Color(0xFFF7E6C4)
private val Orange = Color(0xFFE8742B)

private class PanelLook(val page: Color, val accent: Color, val head1: Color, val head2: Color, val edge: Color, val read: Color)

private val LOOKS = mapOf(
    Side.BEFORE to PanelLook(Color(0xFFF7EEDC), Color(0xFF9A7430), Color(0xFFE2BE72), Color(0xFFA87A2C), Color(0xFFEAD9B4), Color(0xFFF1E2C2)),
    Side.MAIN to PanelLook(Color(0xFFFAEEF0), Color(0xFF8E2340), Color(0xFFB23A52), Color(0xFF6E1530), Color(0xFFF0D6DC), Color(0xFFF6DDE2)),
    Side.AFTER to PanelLook(Color(0xFFECF4E8), Color(0xFF4E8A4A), Color(0xFF8DBE7E), Color(0xFF3F7A3B), Color(0xFFD5E7CD), Color(0xFFDCEDD5)),
)

private object IxTx {
    val library = Localized("ग्रन्थ संग्रह", "ग्रंथ संग्रह", "Library")
    val beforeShort = Localized("पहिने", "पहले", "before")
    val afterShort = Localized("बाद", "बाद", "after")
    val stopped = Localized("जतय रुकल रही, ओतहिसँ", "जहाँ रुके थे, वहीं से", "Pick up where you stopped")
    val begin = Localized("पाठ शुरू करू", "पाठ शुरू करें", "Begin the paath")
    val again = Localized("पाठ पूर्ण · फेरसँ शुरू करू", "पाठ पूर्ण · फिर से शुरू करें", "Paath complete · begin again")
    val needed = Localized("जरूरी", "ज़रूरी", "needed")
    val optional = Localized("वैकल्पिक", "वैकल्पिक", "optional")
    val order = Localized("क्रम", "क्रम", "Order")
    val often = Localized("प्रायः खोजल गेल", "अक्सर खोजे गए", "Often searched")
    val found = Localized("भेटल", "मिला", "found")
    val nothing = Localized("किछु नहि भेटल। नाम वा संख्या लिखि कऽ देखू।", "कुछ नहीं मिला। नाम या संख्या लिखकर देखें।", "Nothing found. Try a name or a number.")
}

/** "Chapter 8", "Doha 9–17"; empty when the part has no number. */
internal fun LongBook.numberText(part: Part, lang: String): String =
    part.numbers?.let { "${unit.pick(lang)} ${rangeText(it, lang)}" }.orEmpty()

internal fun LongBook.fullTitle(part: Part, lang: String): String = titled(numberText(part, lang), part, lang)

/** "Chapter 8 · Raktabija slain"; just the title where it names its own number ("Chapter 1"). */
private fun LongBook.titled(number: String, part: Part, lang: String): String {
    val title = part.title.pick(lang)
    return if (number.isEmpty() || unit.pick(lang) in title) title else "$number · $title"
}

/** Which part of the paath: "Before the paath", the story group, "After the paath". */
internal fun LongBook.sideText(part: Part, lang: String): String = when (part.side) {
    Side.BEFORE -> Tx.before.pick(lang)
    Side.AFTER -> Tx.after.pick(lang)
    Side.MAIN -> (groups.getOrNull(part.group)?.name ?: mainTitle).pick(lang)
}

private fun rangeText(r: IntRange, lang: String) = if (r.first == r.last) num(r.first, lang) else "${num(r.first, lang)}–${num(r.last, lang)}"

/**
 * [read]: the finished parts' ids. [doorsOpen]: the doors have already opened for this visit.
 * [onOpen] gets the section to start at; [onRestart] begins a finished paath again.
 */
@Composable
internal fun LongBookIndex(
    book: Book, long: LongBook, last: Int, read: Set<Int>,
    doorsOpen: Boolean, onDoorsOpened: () -> Unit,
    onBack: () -> Unit, onOpen: (Int) -> Unit, onRestart: () -> Unit,
) {
    val lang = appLanguage()
    val focus = LocalFocusManager.current
    var query by rememberSaveable(book.id) { mutableStateOf("") }
    var searching by rememberSaveable(book.id) { mutableStateOf(false) }
    val closeSearch = { query = ""; searching = false; focus.clearFocus() }
    BackHandler(enabled = searching) { closeSearch() }
    val next = long.resume(last, read)

    Column(Modifier.fillMaxSize().background(Vidhilok.palette.ivory).imePadding().verticalScroll(rememberScrollState())) {
        // The search box sits half over the foot of the maroon top.
        Box {
            IndexTop(book, long, lang, onBack, Modifier.padding(bottom = 22.dp))
            SearchBox(
                query, { query = it }, long.searchHint.pick(lang), searching, { searching = true }, closeSearch,
                Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp),
            )
        }
        if (searching) {
            Results(book, long, query, lang, onQuery = { query = it }) { focus.clearFocus(); onOpen(it) }
        } else {
            ContinueRow(book, long, next, last, read.isNotEmpty() || last >= 0, lang) { section -> if (next == null) onRestart() else onOpen(section) }
            Panels(book, long, next, read, lang, doorsOpen, onDoorsOpened, onOpen)
            OrderLine(long, lang)
        }
        Spacer(Modifier.height(26.dp).navigationBarsPadding())
    }
}

// ───────────────────────── top ─────────────────────────

@Composable
private fun IndexTop(book: Book, long: LongBook, lang: String, onBack: () -> Unit, modifier: Modifier) {
    val spin by rememberInfiniteTransition(label = "top").animateFloat(0f, 360f, infiniteRepeatable(tween(60000, easing = LinearEasing)), label = "mandala")
    Box(
        modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(0f to MaroonDeep, 0.55f to Maroon, 1f to MaroonLight))
            .drawBehind {
                drawRect(Brush.radialGradient(listOf(Color(0xFFB23A52), Color.Transparent), Offset(size.width * 0.85f, 0f), size.width * 0.7f))
                val m = 150.dp.toPx()
                val o = Offset(size.width + 34.dp.toPx() - m / 2, 14.dp.toPx() + m / 2)
                rotate(spin, o) { lotusWheel(o, m / 100f, 12, 34f, GoldText.copy(alpha = 0.2f)) }
                val line = 3.dp.toPx()
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent, GoldLine, Color.Transparent)), Offset(0f, size.height - line), Size(size.width, line))
            },
    ) {
        Column(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = 10.dp, end = 18.dp, top = 4.dp, bottom = 34.dp)) {
            Row(
                Modifier.clip(CircleShape).clickable(onClick = onBack).padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LineIconView(LineIcon.BACK, GoldLine, Modifier.size(20.dp), strokeWidth = 2.2f)
                Spacer(Modifier.width(4.dp))
                Text(IxTx.library.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = GoldLine)
            }
            Text(book.title.pick(lang), fontFamily = TiroFamily, fontSize = 28.sp, lineHeight = 36.sp, color = GoldText, modifier = Modifier.padding(start = 8.dp))
            fun count(side: Side) = long.parts.count { it.side == side }
            val meta = listOfNotNull(
                "${num(count(Side.MAIN), lang)} ${long.countOf.pick(lang)}",
                count(Side.BEFORE).takeIf { it > 0 }?.let { "${IxTx.beforeShort.pick(lang)} ${num(it, lang)}" },
                count(Side.AFTER).takeIf { it > 0 }?.let { "${IxTx.afterShort.pick(lang)} ${num(it, lang)}" },
                "${Tx.fullPaath.pick(lang)} ${timeText(minutesOf(book, long.path), lang)}",
            ).joinToString(" · ")
            Text(meta, fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Cream.copy(alpha = 0.8f), modifier = Modifier.padding(start = 8.dp, top = 2.dp))
        }
    }
}

/** Two rings and [petals] petals around [o]; [k] is one hundredth of its side. */
private fun DrawScope.lotusWheel(o: Offset, k: Float, petals: Int, petal: Float, color: Color) {
    val line = Stroke(1.2f * k)
    drawCircle(color, 46 * k, o, style = line)
    drawCircle(color, 34 * k, o, style = line)
    drawCircle(color, 12 * k, o, style = line)
    for (i in 0 until petals) rotate(i * 360f / petals, o) { drawOval(color, Offset(o.x - 6 * k, o.y - petal * k), Size(12 * k, petal * k), style = line) }
}

@Composable
private fun SearchBox(query: String, onQuery: (String) -> Unit, hint: String, searching: Boolean, onFocus: () -> Unit, onClose: () -> Unit, modifier: Modifier) {
    val p = Vidhilok.palette
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier.fillMaxWidth().height(44.dp).shadow(8.dp, shape, spotColor = MaroonDeep).clip(shape).background(Color.White)
            .border(1.dp, GoldLine.copy(alpha = 0.5f), shape).padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LineIconView(LineIcon.SEARCH, p.muted, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            query, onQuery, singleLine = true, cursorBrush = SolidColor(Orange),
            textStyle = TextStyle(fontSize = 14.sp, color = Color(0xFF1E1B24)),
            modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) onFocus() },
        ) { field ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) Text(hint, fontSize = 14.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                field()
            }
        }
        if (searching) {
            Box(Modifier.size(44.dp).clickable(onClick = onClose), contentAlignment = Alignment.Center) { Text("✕", fontSize = 15.sp, color = p.muted) }
        }
    }
}

// ───────────────────────── continue ─────────────────────────

@Composable
private fun ContinueRow(book: Book, long: LongBook, next: Part?, last: Int, started: Boolean, lang: String, onGo: (Int) -> Unit) {
    val part = next ?: long.path.first()
    // Inside a part of several sections (dohas 9–17), go on from the very one.
    val section = if (next != null && last in part.sections) last else part.sections.first
    val shape = RoundedCornerShape(16.dp)
    val number = part.numbers?.let { it.first + section - part.sections.first }
    val color = colorOf(long, part)
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp).fillMaxWidth().clip(shape).background(Color.White)
            .border(1.dp, Color(0xFFF1E2CC), shape)
            .drawBehind { drawRect(Orange, size = Size(3.dp.toPx(), size.height)) }
            .clickable { onGo(section) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Text(number?.let { num(it, lang) } ?: "✦", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text((if (next == null) IxTx.again else if (started) IxTx.stopped else IxTx.begin).pick(lang), fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFB25519))
            val title = long.titled(number?.let { "${long.unit.pick(lang)} ${num(it, lang)}" }.orEmpty(), part, lang)
            Text(title, fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1B24), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            "▶ ${Tx.read.pick(lang)}", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = GoldText,
            modifier = Modifier.clip(CircleShape).background(Brush.linearGradient(listOf(Maroon, MaroonDeep))).padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

internal fun colorOf(long: LongBook, part: Part): Color =
    (if (part.side == Side.MAIN) long.groups.getOrNull(part.group)?.color else null) ?: LOOKS.getValue(part.side).accent

// ───────────────────────── the three panels ─────────────────────────

@Composable
private fun Panels(
    book: Book, long: LongBook, next: Part?, read: Set<Int>, lang: String,
    doorsOpen: Boolean, onDoorsOpened: () -> Unit, onOpen: (Int) -> Unit,
) {
    val doors = remember { Animatable(if (doorsOpen) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!doorsOpen) {
            doors.animateTo(1f, tween(1300, delayMillis = 350, easing = CubicBezierEasing(0.6f, 0f, 0.3f, 1f)))
            onDoorsOpened()
        }
    }
    val blink by rememberInfiniteTransition(label = "next").animateFloat(1f, 0.15f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "dot")
    // A book without a "before" (Satyanarayan) shows the panels it has, still in equal width.
    val sides = listOf(Side.MAIN, Side.BEFORE, Side.AFTER).filter { s -> long.parts.any { it.side == s } }
    Box(Modifier.padding(start = 8.dp, end = 8.dp, top = 14.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            sides.forEach { side ->
                val look = LOOKS.getValue(side)
                val parts = long.parts.filter { it.side == side }
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier.weight(1f).fillMaxHeight().shadow(6.dp, shape, spotColor = look.head2).clip(shape).background(look.page).border(1.dp, look.edge, shape),
                ) {
                    val (title, sub) = if (side == Side.MAIN) {
                        long.mainTitle to "${num(parts.size, lang)} · ${num(parts.count { it.id in read }, lang)} ${Tx.readCount.pick(lang)}"
                    } else {
                        (if (side == Side.BEFORE) Tx.before else Tx.after) to "${num(parts.count { it.needed }, lang)} ${IxTx.needed.pick(lang)} · ${num(parts.size, lang)}"
                    }
                    PanelHead(Side.entries.filter { it in sides }.indexOf(side) + 1, title.pick(lang), sub, look, lang)
                    Column(Modifier.padding(start = 4.dp, end = 4.dp, top = 5.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val card: @Composable (Part) -> Unit = { part ->
                            PartCard(part, timeText(minutesOf(book, part.sections), lang), look, colorOf(long, part), part.id in read, part === next, { blink }, lang) { onOpen(part.sections.first) }
                        }
                        if (side == Side.MAIN) {
                            parts.groupBy { it.group }.forEach { (g, items) ->
                                long.groups.getOrNull(g)?.let { GroupLine(it.name.pick(lang), it.color) }
                                items.forEach { card(it) }
                            }
                        } else {
                            val (needed, optional) = parts.partition { it.needed }
                            needed.forEach { card(it) }
                            if (optional.isNotEmpty()) {
                                Text(
                                    IxTx.optional.pick(lang), fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = Vidhilok.palette.muted, textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                )
                                optional.forEach { card(it) }
                            }
                        }
                    }
                }
            }
        }
        if (doors.value < 1f) Doors { doors.value }
    }
}

@Composable
private fun PanelHead(no: Int, title: String, sub: String, look: PanelLook, lang: String) {
    Column(
        Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(look.head1, look.head2))).padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(18.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            Text(num(no, lang), fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
        Text(title, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 2.dp))
        Text(sub, fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.88f), textAlign = TextAlign.Center)
    }
}

@Composable
private fun GroupLine(name: String, color: Color) {
    Row(Modifier.fillMaxWidth().padding(start = 3.dp, end = 3.dp, top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, fontSize = 9.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Spacer(Modifier.width(4.dp))
        Box(Modifier.weight(1f).height(1.dp).background(color.copy(alpha = 0.25f)))
    }
}

/** A coloured edge: needed. ✓: read. A saffron ring with a blinking dot: next. */
@Composable
private fun PartCard(
    part: Part, time: String, look: PanelLook, numberColor: Color, isRead: Boolean, isNext: Boolean, blink: () -> Float, lang: String, onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    val edge = part.needed && part.side != Side.MAIN
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isRead) look.read else Color.White)
            .then(if (isNext) Modifier.border(2.dp, Orange, shape) else Modifier)
            .clickable(onClick = onClick)
            .drawBehind {
                val inset = 7.dp.toPx()
                if (edge) drawRoundRect(look.head2, Offset(0f, inset), Size(3.dp.toPx(), size.height - 2 * inset), CornerRadius(2.dp.toPx()))
                if (isNext) drawCircle(Orange.copy(alpha = blink()), 3.5.dp.toPx(), Offset(size.width - 9.dp.toPx(), 9.dp.toPx()))
            },
    ) {
        val title: @Composable () -> Unit = {
            Text(part.title.pick(lang), fontSize = 11.sp, lineHeight = 14.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1B24))
            Text(time, fontSize = 9.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold, color = Vidhilok.palette.muted)
        }
        val inner = Modifier.fillMaxWidth().padding(start = 7.dp, end = 14.dp, top = 6.dp, bottom = 5.dp)
        val n = part.numbers
        if (n != null && n.first == n.last) {
            Row(inner) {
                Text(num(n.first, lang), fontFamily = TiroFamily, fontSize = 19.sp, lineHeight = 22.sp, color = numberColor, modifier = Modifier.defaultMinSize(minWidth = 14.dp))
                Spacer(Modifier.width(5.dp))
                Column(Modifier.weight(1f)) { title() }
            }
        } else {
            Column(inner) {
                if (n != null) Text(rangeText(n, lang), fontFamily = TiroFamily, fontSize = 15.sp, lineHeight = 19.sp, color = numberColor)
                title()
            }
        }
        if (isRead && !isNext) {
            Text("✓", fontSize = 9.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.ExtraBold, color = look.head2, modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 5.dp))
        }
    }
}

/** Two maroon doors over the panels, hinged on the outer edges; [open] goes from 0 to 1. */
@Composable
private fun BoxScope.Doors(open: () -> Float) {
    Row(Modifier.matchParentSize()) {
        for (left in listOf(true, false)) {
            val shape = if (left) RoundedCornerShape(16.dp, 6.dp, 6.dp, 16.dp) else RoundedCornerShape(6.dp, 16.dp, 16.dp, 6.dp)
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .graphicsLayer {
                        val v = open()
                        transformOrigin = TransformOrigin(if (left) 0f else 1f, 0.15f)
                        rotationY = (if (left) -100f else 100f) * v
                        cameraDistance = 14f * density
                        alpha = 1f - v
                    }
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(Color(0xFF9C2942), Color(0xFF5E1028))))
                    .drawBehind {
                        val w = 3.dp.toPx()
                        drawRect(GoldLine, Offset(if (left) size.width - w else 0f, 0f), Size(w, size.height))
                        lotusWheel(Offset(size.width / 2, minOf(size.height / 2, 170.dp.toPx())), 1.1.dp.toPx(), 8, 34f, GoldText.copy(alpha = 0.6f))
                    },
            )
        }
    }
}

@Composable
private fun OrderLine(long: LongBook, lang: String) {
    val p = Vidhilok.palette
    Text(
        buildAnnotatedString {
            append(IxTx.order.pick(lang) + ": ")
            Side.entries.mapNotNull { side ->
                val parts = long.path.filter { it.side == side }
                if (parts.isEmpty()) return@mapNotNull null
                val (name, what) = when (side) {
                    Side.MAIN -> parts.first().numbers?.let { "${long.mainTitle.pick(lang)} ${rangeText(it.first..parts.last().numbers!!.last, lang)}" }.let { (it ?: long.mainTitle.pick(lang)) to null }
                    else -> (if (side == Side.BEFORE) IxTx.beforeShort else IxTx.afterShort).pick(lang) to parts.joinToString(", ") { it.title.pick(lang) }
                }
                name to what
            }.forEachIndexed { i, (name, what) ->
                if (i > 0) append(" → ")
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = Color(0xFF5A5563))) { append(name) }
                if (what != null) append(" ($what)")
            }
        },
        fontSize = 11.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = p.muted, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp),
    )
}

// ───────────────────────── search results ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Results(book: Book, long: LongBook, query: String, lang: String, onQuery: (String) -> Unit, onOpen: (Int) -> Unit) {
    val p = Vidhilok.palette
    val hits = remember(book.id, query) { long.search(book, query) }
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp)) {
        Text(IxTx.often.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = p.muted)
        FlowRow(Modifier.padding(top = 6.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            long.suggestions.forEach { s ->
                val word = s.pick(lang)
                Text(
                    word, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1B24),
                    modifier = Modifier.clip(CircleShape).background(Color.White).border(1.dp, p.line, CircleShape).clickable { onQuery(word) }.padding(horizontal = 11.dp, vertical = 6.dp),
                )
            }
        }
        if (query.isNotBlank()) {
            if (hits.isEmpty()) {
                Text(IxTx.nothing.pick(lang), fontSize = 13.sp, color = p.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 26.dp))
            } else {
                Text("${num(hits.size, lang)} ${IxTx.found.pick(lang)}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = p.muted, modifier = Modifier.padding(bottom = 6.dp))
                hits.forEach { HitRow(book, long, it, query.trim(), lang) { onOpen(it.section) } }
            }
        }
    }
}

@Composable
private fun HitRow(book: Book, long: LongBook, hit: PartHit, query: String, lang: String, onClick: () -> Unit) {
    val p = Vidhilok.palette
    val part = hit.part
    val color = colorOf(long, part)
    val tint = (if (part.side == Side.MAIN) long.groups.getOrNull(part.group)?.tint else null) ?: LOOKS.getValue(part.side).page
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.padding(bottom = 6.dp).fillMaxWidth().clip(shape).background(Color.White).border(1.dp, p.line, shape).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val number = hit.number?.let { num(it, lang) } ?: part.numbers?.let { rangeText(it, lang) }
        Box(Modifier.defaultMinSize(minWidth = 34.dp).height(34.dp).clip(RoundedCornerShape(10.dp)).background(tint).padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
            Text(number ?: "✦", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = color)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            val title = part.title.pick(lang)
            Text(
                buildAnnotatedString {
                    val at = title.indexOf(query, ignoreCase = true)
                    if (at < 0) append(title) else {
                        append(title.substring(0, at))
                        withStyle(SpanStyle(background = Color(0xFFFFE2C7))) { append(title.substring(at, at + query.length)) }
                        append(title.substring(at + query.length))
                    }
                },
                fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1B24),
            )
            val sections = if (hit.number != null) hit.section..hit.section else part.sections
            val label = if (number != null) "${long.unit.pick(lang)} $number · " else ""
            Text(label + timeText(minutesOf(book, sections), lang), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
        }
        Spacer(Modifier.width(8.dp))
        Text(long.sideText(part, lang), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = color, modifier = Modifier.clip(CircleShape).background(tint).padding(horizontal = 7.dp, vertical = 2.dp))
    }
}
