package com.vidhilok.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.Vidhilok
import kotlin.math.roundToInt

/*
 * Long books on one screen (design v6). Durga Saptashati in three steps: before the paath, the 13
 * adhyays as one small grid, after the paath. Sundarkand: its 60 dohas as a 10 × 6 grid.
 * Chapter positions are the books' section order in the content (see the content migrations).
 */

const val DURGA = "durga-saptashati"
const val SUNDARKAND = "sundarkand"

/** Durga Saptashati: sections 0–10 come before the paath, 11–23 are adhyay 1–13, the rest after. */
val DURGA_ADHYAYS = 11..23

/** Sundarkand: sections 4–63 are doha 1–60; before them the opening, after them the closing. */
val SUNDAR_DOHAS = 4..63

private val NAV_PLAN = listOf(listOf(1), listOf(2, 3), listOf(4), listOf(5, 6, 7, 8), listOf(9, 10), listOf(11), listOf(12, 13))

/** The three charitras: the adhyays in each, their colour and its light tint. */
private class Charitra(val adhyays: IntRange, val color: Color, val tint: Color)

private val CHARITRAS = listOf(
    Charitra(1..1, Color(0xFFD99A1C), Color(0xFFFFF3D9)),
    Charitra(2..4, Color(0xFFC23B5A), Color(0xFFFCE3E8)),
    Charitra(5..13, Color(0xFF6E3FB0), Color(0xFFEEE6FA)),
)

private fun charitraOf(adhyay: Int) = CHARITRAS.indexOfFirst { adhyay in it.adhyays }

/** Minutes to read [verses] shlokas or padas, roughly. */
private fun minutesFor(verses: Int, perMinute: Float = 4f) = maxOf(1, (verses / perMinute).roundToInt())

private fun rangeText(plan: List<Int>, lang: String) =
    if (plan.size > 1) "${num(plan.first(), lang)}–${num(plan.last(), lang)}" else num(plan.first(), lang)

// ───────────────────────── Durga Saptashati ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DurgaHome(book: Book, onBack: () -> Unit, lastChapter: Int, onOpen: (Int) -> Unit) {
    val p = Vidhilok.palette
    val lang = appLanguage()
    val look = lookOf(book.id)
    val n = book.chapters.size
    val accent = look.deity.c2
    var day by rememberSaveable { mutableIntStateOf(-1) } // -1 my paath, 0..6 a Navratri day, 7 the full paath
    var sheet by rememberSaveable { mutableIntStateOf(0) } // 0 none, 1 before, 2 after
    val current = lastChapter.takeIf { it in 0 until n } ?: DURGA_ADHYAYS.first
    // Adhyays before the one being read count as read; past the last adhyay, all 13 are read.
    val curAdhyay = when {
        current in DURGA_ADHYAYS -> current - DURGA_ADHYAYS.first + 1
        current > DURGA_ADHYAYS.last -> 14
        else -> 1
    }
    val done = curAdhyay - 1
    fun count(i: Int) = book.chapters.getOrNull(i)?.verses?.size ?: 0
    fun indexOf(adhyay: Int) = DURGA_ADHYAYS.first + adhyay - 1
    val lit: Set<Int>? = when (day) {
        -1 -> null
        7 -> (1..13).toSet()
        else -> NAV_PLAN[day].toSet()
    }
    val before = (0 until minOf(DURGA_ADHYAYS.first, n)).toList()
    val after = (DURGA_ADHYAYS.last + 1 until n).toList()

    Column(Modifier.fillMaxSize().background(p.ivory).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        BookHeader(book, bookMeta(BookSummary(book.id, book.title, 0), lang), onBack)

        // Continue, or the chosen day's adhyays.
        val (label, title, sub, startAt) = when (day) {
            -1 -> Quad(
                Tx.continueAt.pick(lang),
                chapterTitle(book, current, lang),
                "${num(count(current), lang)} ${Tx.shlokas.pick(lang)} · ~${num(minutesFor(count(current)), lang)} ${Tx.minutes.pick(lang)}" +
                    (if (current in DURGA_ADHYAYS) " · " + Tx.charitra[charitraOf(curAdhyay)].pick(lang) else ""),
                current,
            )
            else -> {
                val plan = lit!!.sorted()
                val verses = plan.sumOf { count(indexOf(it)) }
                Quad(
                    if (day == 7) Tx.fullPaath.pick(lang) else "${Tx.plan.pick(lang)} · ${Tx.day.pick(lang)} ${num(day + 1, lang)}",
                    "${Tx.chapter.pick(lang)} ${rangeText(plan, lang)}",
                    "${num(verses, lang)} ${Tx.shlokas.pick(lang)} · ~${num(minutesFor(verses), lang)} ${Tx.minutes.pick(lang)} · ${Tx.firstKavach.pick(lang)}",
                    indexOf(plan.first()),
                )
            }
        }
        ContinueCard(label, title, sub) { onOpen(startAt) }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DayChip(Tx.myPaath.pick(lang), "${num(done.coerceAtMost(13), lang)}/${num(13, lang)}", day == -1, accent) { day = -1 }
            NAV_PLAN.forEachIndexed { k, plan -> DayChip("${Tx.day.pick(lang)} ${num(k + 1, lang)}", rangeText(plan, lang), day == k, accent) { day = k } }
            DayChip(Tx.fullPaath.pick(lang), "${num(1, lang)}–${num(13, lang)}", day == 7, accent) { day = 7 }
        }

        StepCard(1, Tx.before.pick(lang), "${num(before.size, lang)} · ~${num(minutesFor(before.sumOf { count(it) }), lang)} ${Tx.minutes.pick(lang)}") {
            KeyChips(listOf(3, 4, 5).filter { it < n }.zip(Tx.keyBefore), before.size - 3, accent, lang, onOpen) { sheet = 1 }
        }

        StepCard(2, Tx.thirteen.pick(lang), "${num(done.coerceAtMost(13), lang)} ${Tx.readCount.pick(lang)}") {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CHARITRAS.forEachIndexed { k, c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(RoundedCornerShape(3.dp)).background(c.color))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "${Tx.charitra[k].pick(lang)} ${rangeText(c.adhyays.toList().let { listOf(it.first(), it.last()).distinct() }, lang)}",
                            fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = c.color, maxLines = 1,
                        )
                    }
                }
            }
            (1..13).chunked(7).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { a ->
                        val c = CHARITRAS[charitraOf(a)]
                        val isDone = a <= done
                        val isCur = a == curAdhyay && day == -1
                        val faded = lit != null && a !in lit
                        val shape = RoundedCornerShape(11.dp)
                        Box(
                            Modifier
                                .weight(1f)
                                .then(if (isCur) Modifier.border(2.dp, p.ink, shape).padding(2.dp) else Modifier)
                                .clip(shape)
                                .background(if (isDone) c.color else c.tint)
                                .clickable { onOpen(indexOf(a)) }
                                .padding(vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val fg = (if (isDone) Color.White else c.color).copy(alpha = if (faded) 0.3f else 1f)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(num(a, lang), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = fg)
                                Text(num(count(indexOf(a)), lang), fontSize = 9.5.sp, color = fg.copy(alpha = fg.alpha * 0.85f))
                            }
                            if (isDone) Text("✓", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(end = 4.dp))
                        }
                    }
                    repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        StepCard(3, Tx.after.pick(lang), "${num(after.size, lang)} · ~${num(minutesFor(after.sumOf { count(it) }), lang)} ${Tx.minutes.pick(lang)}") {
            KeyChips(listOf(24, 30, 36).filter { it < n }.zip(Tx.keyAfter), after.size - 3, accent, lang, onOpen) { sheet = 2 }
        }
        Text(
            Tx.legend.pick(lang), style = MaterialTheme.typography.labelSmall, color = p.muted, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }

    if (sheet != 0) {
        val groups = if (sheet == 1) {
            listOf(0..2, 3..5, 6..10).zip(Tx.beforeGroups)
        } else {
            listOf(24..26, 27..29, 30..35, 36 until n).zip(Tx.afterGroups)
        }.map { (r, name) -> name to r.filter { it < n } }.filter { it.second.isNotEmpty() }
        SectionSheet(
            title = (if (sheet == 1) Tx.before else Tx.after).pick(lang),
            groups = groups,
            keyGroup = if (sheet == 1) 1 else 0,
            book = book,
            accent = accent,
            onDismiss = { sheet = 0 },
            onOpen = { sheet = 0; onOpen(it) },
        )
    }
}

private data class Quad(val a: String, val b: String, val c: String, val d: Int)

/** The few most-read sections as filled chips, and "+ N more" for the rest in a sheet. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeyChips(keys: List<Pair<Int, Localized>>, more: Int, accent: Color, lang: String, onOpen: (Int) -> Unit, onMore: () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        keys.forEach { (i, name) ->
            Text(
                name.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(accent).clickable { onOpen(i) }.padding(horizontal = 11.dp, vertical = 7.dp),
            )
        }
        if (more > 0) {
            val line = Vidhilok.palette.akash.deep
            Text(
                "+ ${Tx.more.pick(lang)} ${num(more, lang)}", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = line,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .drawBehind {
                        drawRoundRect(
                            line.copy(alpha = 0.35f), cornerRadius = CornerRadius(12.dp.toPx()),
                            style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                        )
                    }
                    .clickable(onClick = onMore)
                    .padding(horizontal = 11.dp, vertical = 7.dp),
            )
        }
    }
}

/** A sheet listing one part of the book in groups, two to a row, and one button to read it all in order. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SectionSheet(
    title: String, groups: List<Pair<Localized, List<Int>>>, keyGroup: Int, book: Book, accent: Color,
    onDismiss: () -> Unit, onOpen: (Int) -> Unit,
) {
    val p = Vidhilok.palette
    val lang = appLanguage()
    val all = groups.flatMap { it.second }
    val verses = all.sumOf { book.chapters[it].verses.size }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = p.paper) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 20.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink)
            Text("${num(all.size, lang)} · ${Tx.pickOrAll.pick(lang)}", style = MaterialTheme.typography.bodySmall, color = p.muted)
            groups.forEachIndexed { g, (name, items) ->
                Text(
                    name.pick(lang).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp, color = accent,
                    modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
                )
                items.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 7.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        pair.forEach { i ->
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (g == keyGroup) accent.copy(alpha = 0.12f) else p.ivory)
                                    .clickable { onOpen(i) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Text(chapterTitle(book, i, lang), style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 2)
                                Text("${num(book.chapters[i].verses.size, lang)} ${Tx.shlokas.pick(lang)}", style = MaterialTheme.typography.labelSmall, color = p.muted)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Text(
                "${Tx.readAll.pick(lang)} · ~${num(minutesFor(verses), lang)} ${Tx.minutes.pick(lang)}",
                style = MaterialTheme.typography.labelLarge, color = Color.White, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp).fillMaxWidth().clip(CircleShape).background(accent).clickable { onOpen(all.first()) }.padding(vertical = 12.dp),
            )
        }
    }
}

// ───────────────────────── Sundarkand ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SundarHome(book: Book, onBack: () -> Unit, lastChapter: Int, onOpen: (Int) -> Unit) {
    val p = Vidhilok.palette
    val lang = appLanguage()
    val look = lookOf(book.id)
    val n = book.chapters.size
    val first = SUNDAR_DOHAS.first
    val current = lastChapter.takeIf { it in 0 until n } ?: (first - 1)
    val curDoha = when {
        current in SUNDAR_DOHAS -> current - first + 1
        current > SUNDAR_DOHAS.last -> 61
        else -> 0
    }
    val doneDohas = (curDoha - 1).coerceIn(0, 60)
    fun count(i: Int) = book.chapters.getOrNull(i)?.verses?.size ?: 0
    val leftVerses = (maxOf(current, 0) until n).sumOf { count(it) }

    Column(Modifier.fillMaxSize().background(p.ivory).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        BookHeader(book, bookMeta(BookSummary(book.id, book.title, 0), lang), onBack)
        ContinueCard(
            Tx.continueAt.pick(lang),
            chapterTitle(book, current, lang),
            "${num(doneDohas, lang)} ${Tx.dohasRead.pick(lang)} · ~${num(minutesFor(leftVerses, 5.5f), lang)} ${Tx.minutes.pick(lang)} ${Tx.left.pick(lang)}",
        ) { onOpen(current) }

        StepCard(1, Tx.opening.pick(lang), num(first, lang)) {
            SectionChips((0 until first).toList(), keyIndex = first - 1, book, look.accent, lang, onOpen)
        }
        StepCard(2, Tx.dohas60.pick(lang), Tx.tapAny.pick(lang)) {
            (1..60).chunked(10).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { d ->
                        val isDone = d <= doneDohas
                        val isCur = d == curDoha
                        val shape = RoundedCornerShape(7.dp)
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .then(if (isCur) Modifier.border(2.dp, Saffron, shape).padding(2.dp) else Modifier)
                                .clip(shape)
                                .background(if (isCur) Saffron else if (isDone) look.accent else look.accent.copy(alpha = 0.1f))
                                .then(if (d % 10 == 0 && !isDone && !isCur) Modifier.border(1.dp, look.accent.copy(alpha = 0.4f), shape) else Modifier)
                                .clickable { onOpen(first + d - 1) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(num(d, lang), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isDone || isCur) Color.White else look.accent)
                        }
                    }
                }
            }
        }
        StepCard(3, Tx.closing.pick(lang), num(n - SUNDAR_DOHAS.last - 1, lang)) {
            SectionChips((SUNDAR_DOHAS.last + 1 until n).toList(), keyIndex = SUNDAR_DOHAS.last + 2, book, look.accent, lang, onOpen)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectionChips(indices: List<Int>, keyIndex: Int, book: Book, accent: Color, lang: String, onOpen: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        indices.forEach { i ->
            val key = i == keyIndex
            Text(
                chapterTitle(book, i, lang), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = if (key) Color.White else accent,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (key) accent else accent.copy(alpha = 0.1f)).clickable { onOpen(i) }.padding(horizontal = 11.dp, vertical = 7.dp),
            )
        }
    }
}

// ───────────────────────── shared parts ─────────────────────────

/** "Continue": what to read next, how long it takes, and a ▶ button. */
@Composable
private fun ContinueCard(label: String, title: String, sub: String, onPlay: () -> Unit) {
    val p = Vidhilok.palette
    Surface(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp)
            .shadow(12.dp, RoundedCornerShape(22.dp), spotColor = Color(0xFF0F1E4A).copy(alpha = 0.3f))
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(22.dp),
        color = p.paper,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.muted)
                Text(title, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1)
                Text(sub, style = MaterialTheme.typography.labelSmall, color = p.muted, maxLines = 2)
            }
            Spacer(Modifier.width(10.dp))
            PageTurnIcon(Saffron)
        }
    }
}

/** One numbered step of a book: ① title … note, then its content. */
@Composable
private fun StepCard(no: Int, title: String, note: String, content: @Composable ColumnScope.() -> Unit) {
    val p = Vidhilok.palette
    val lang = appLanguage()
    Surface(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp),
        shape = RoundedCornerShape(20.dp),
        color = p.paper,
        border = BorderStroke(1.dp, p.line),
    ) {
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp)) {
            Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(Color(0xFF0F1E4A)), contentAlignment = Alignment.Center) {
                    Text(num(no, lang), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f), maxLines = 1)
                Text(note, style = MaterialTheme.typography.labelSmall, color = p.muted, maxLines = 1)
            }
            content()
        }
    }
}

@Composable
private fun DayChip(title: String, sub: String, on: Boolean, accent: Color, onClick: () -> Unit) {
    val p = Vidhilok.palette
    Column(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (on) accent else p.paper)
            .border(1.dp, if (on) accent else p.line, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else p.ink, maxLines = 1)
        Text(sub, fontSize = 9.5.sp, color = if (on) Color.White.copy(alpha = 0.9f) else p.muted, maxLines = 1)
    }
}
