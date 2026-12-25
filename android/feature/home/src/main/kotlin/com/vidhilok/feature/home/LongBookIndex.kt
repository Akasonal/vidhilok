package com.vidhilok.feature.home

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
 * The chapters of a long book (design granth-v4): the deity in the book's own colour, search, "pick up
 * where you stopped", and three columns that are always open: chapters, before the paath, after it.
 */

internal val Maroon = Color(0xFF6E1530)
private val MaroonDeep = Color(0xFF3A0B1D)
private val GoldText = Color(0xFFF4D58A)
private val GoldLine = Color(0xFFE7C27A)
private val Cream = Color(0xFFF7E6C4)
private val Orange = Color(0xFFE8742B)

/** A column: its page, and the one strong colour of its head, numbers and ticks. */
private class PanelLook(val page: Color, val accent: Color)

private val LOOKS = mapOf(
    Side.BEFORE to PanelLook(Color(0xFFF1E6CB), Color(0xFF8A6418)),
    Side.MAIN to PanelLook(Color(0xFFF1E0C8), Color(0xFF97391F)),
    Side.AFTER to PanelLook(Color(0xFFE6EAD4), Color(0xFF4B7040)),
)

private object IxTx {
    val stopped = Localized("जतय रुकल रही, ओतहिसँ", "जहाँ रुके थे, वहीं से", "Pick up where you stopped")
    val begin = Localized("पाठ शुरू करू", "पाठ शुरू करें", "Begin the paath")
    val again = Localized("पाठ पूर्ण · फेरसँ शुरू करू", "पाठ पूर्ण · फिर से शुरू करें", "Paath complete · begin again")
    val done = Localized("पढ़ल", "पढ़ा हुआ", "Read")
    fun readOf(n: Int, of: Int, lang: String) = when (lang) { "mai" -> "${num(of, lang)} मे ${num(n, lang)} पढ़ल"; "hi" -> "${num(of, lang)} में से ${num(n, lang)} पढ़े"; else -> "$n of $of read" }
    fun partsOf(n: Int, lang: String) = when (lang) { "en" -> if (n == 1) "1 part" else "$n parts"; "hi" -> "${num(n, lang)} भाग"; else -> "${num(n, lang)} भाग" }
    val optional = Localized("वैकल्पिक", "वैकल्पिक", "optional")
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

/** [read]: the finished parts' ids. [onOpen] gets the section to start at; [onRestart] begins a finished paath again. */
@Composable
internal fun LongBookIndex(
    book: Book, long: LongBook, last: Int, read: Set<Int>,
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
        // The search box sits half over the foot of the top.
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
            Panels(book, long, next, read, lang, onOpen)
        }
        Spacer(Modifier.height(26.dp).navigationBarsPadding())
    }
}

// ───────────────────────── top ─────────────────────────

@Composable
private fun IndexTop(book: Book, long: LongBook, lang: String, onBack: () -> Unit, modifier: Modifier) {
    val color = granthOf(book.id).color
    LightStatusIcons()
    Box(
        modifier.fillMaxWidth().clipToBounds().background(Brush.linearGradient(0f to lerp(color, Color.Black, 0.62f), 0.6f to lerp(color, Color.Black, 0.2f), 1f to color))
            .drawBehind { drawRect(Brush.radialGradient(listOf(Color(0x66FFE0A0), Color.Transparent), Offset(size.width - 78.dp.toPx(), size.height * 0.55f), 130.dp.toPx())) },
    ) {
        DeityArch(book.id, 128.dp, Modifier.align(Alignment.BottomEnd).padding(end = 14.dp).offset(y = 6.dp).width(128.dp))
        Column(Modifier.fillMaxWidth().heightIn(min = 176.dp).windowInsetsPadding(WindowInsets.statusBars).padding(start = 6.dp, end = 150.dp, top = 4.dp, bottom = 34.dp)) {
            RoundBack(GoldText, lang, onClick = onBack)
            Text(book.title.pick(lang), fontFamily = TiroFamily, fontSize = 27.sp, lineHeight = 35.sp, color = GoldText, modifier = Modifier.padding(start = 12.dp).semantics { heading() })
            Text("${Tx.fullPaath.pick(lang)} · ${timeText(minutesOf(book, long.path), lang)}", fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = Cream.copy(alpha = 0.9f), modifier = Modifier.padding(start = 12.dp, top = 2.dp))
        }
    }
}

@Composable
private fun SearchBox(query: String, onQuery: (String) -> Unit, hint: String, searching: Boolean, onFocus: () -> Unit, onClose: () -> Unit, modifier: Modifier) {
    val p = Vidhilok.palette
    val lang = appLanguage()
    val shape = RoundedCornerShape(15.dp)
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp).shadow(8.dp, shape, spotColor = MaroonDeep).clip(shape).background(Color.White)
            .border(1.dp, GoldLine.copy(alpha = 0.5f), shape).padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LineIconView(LineIcon.SEARCH, p.muted, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            query, onQuery, singleLine = true, cursorBrush = SolidColor(Orange),
            textStyle = TextStyle(fontSize = 15.5.sp, color = Color(0xFF1E1B24)),
            modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) onFocus() },
        ) { field ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) Text(hint, fontSize = 15.5.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                field()
            }
        }
        if (searching) {
            Box(Modifier.size(48.dp).clickable(onClick = onClose).semantics { contentDescription = GTx.close.pick(lang) }, contentAlignment = Alignment.Center) { Text("✕", fontSize = 15.sp, color = p.muted) }
        }
    }
}

// ───────────────────────── continue ─────────────────────────

@Composable
private fun ContinueRow(book: Book, long: LongBook, next: Part?, last: Int, started: Boolean, lang: String, onGo: (Int) -> Unit) {
    val part = next ?: long.path.first()
    // Inside a part of several sections (dohas 9–17), go on from the very one.
    val section = if (next != null && last in part.sections) last else part.sections.first
    val shape = RoundedCornerShape(17.dp)
    val number = part.numbers?.let { it.first + section - part.sections.first }
    Row(
        Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp).fillMaxWidth().clip(shape).background(granthOf(book.id).color)
            .clickable(role = Role.Button) { onGo(section) }.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text((if (next == null) IxTx.again else if (started) IxTx.stopped else IxTx.begin).pick(lang), fontSize = 13.sp, lineHeight = 18.sp, color = Color.White)
            val title = long.titled(number?.let { "${long.unit.pick(lang)} ${num(it, lang)}" }.orEmpty(), part, lang)
            Text(title, fontSize = 16.5.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            "▶ ${Tx.read.pick(lang)}", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5C1F0E),
            modifier = Modifier.clip(CircleShape).background(Color(0xFFFFF3CF)).padding(horizontal = 15.dp, vertical = 9.dp),
        )
    }
}

internal fun colorOf(long: LongBook, part: Part): Color =
    (if (part.side == Side.MAIN) long.groups.getOrNull(part.group)?.color else null) ?: LOOKS.getValue(part.side).accent

// ───────────────────────── the three panels ─────────────────────────

@Composable
private fun Panels(
    book: Book, long: LongBook, next: Part?, read: Set<Int>, lang: String,
    onOpen: (Int) -> Unit,
) {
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
                    Modifier.weight(if (side == Side.MAIN && sides.size > 2) 1.12f else 1f).fillMaxHeight().clip(shape).background(look.page),
                ) {
                    val title = when (side) { Side.MAIN -> long.mainTitle; Side.BEFORE -> Tx.before; Side.AFTER -> Tx.after }
                    val done = parts.count { it.id in read }
                    PanelHead(title.pick(lang), if (done > 0) IxTx.readOf(done, parts.size, lang) else IxTx.partsOf(parts.size, lang), look)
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
                                    IxTx.optional.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Vidhilok.palette.muted, textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                )
                                optional.forEach { card(it) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelHead(title: String, sub: String, look: PanelLook) {
    Column(Modifier.fillMaxWidth().background(look.accent).padding(horizontal = 5.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Text(sub, fontSize = 12.sp, lineHeight = 16.sp, color = Color.White, textAlign = TextAlign.Center)
    }
}

@Composable
private fun GroupLine(name: String, color: Color) {
    Row(Modifier.fillMaxWidth().padding(start = 3.dp, end = 3.dp, top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = color)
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
            .heightIn(min = 52.dp)
            .background(if (isRead) lerp(Color(0xFFFFFBF2), look.page, 0.55f) else Color(0xFFFFFBF2))
            .then(if (isNext) Modifier.border(2.dp, Orange, shape) else Modifier)
            .semantics { if (isRead) stateDescription = IxTx.done.pick(lang) }
            .clickable(role = Role.Button, onClick = onClick)
            .drawBehind {
                val inset = 7.dp.toPx()
                if (edge) drawRoundRect(look.accent, Offset(0f, inset), Size(3.dp.toPx(), size.height - 2 * inset), CornerRadius(2.dp.toPx()))
                if (isNext) drawCircle(Orange.copy(alpha = blink()), 3.5.dp.toPx(), Offset(size.width - 9.dp.toPx(), 9.dp.toPx()))
            },
    ) {
        val title: @Composable () -> Unit = {
            Text(part.title.pick(lang), fontSize = 13.5.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF2B1B14))
            Text(time, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = Vidhilok.palette.muted)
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
            Text("✓", fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, color = look.accent, modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 5.dp))
        }
    }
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
