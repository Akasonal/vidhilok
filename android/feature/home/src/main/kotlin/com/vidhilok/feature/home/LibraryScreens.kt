package com.vidhilok.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.AripanRule
import com.vidhilok.core.designsystem.ElementHeader
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.SecondaryButton
import com.vidhilok.core.designsystem.Tattva
import com.vidhilok.core.designsystem.TattvaBadge
import com.vidhilok.core.designsystem.TiroFamily
import com.vidhilok.core.designsystem.Vidhilok

// ───────────────────────── Library tab ─────────────────────────

@Composable
fun LibraryTab(state: Load<List<BookSummary>>, onLoad: () -> Unit, onOpen: (String) -> Unit) {
    LaunchedEffect(Unit) { onLoad() }
    val p = Vidhilok.palette
    val language = appLanguage()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ElementHeader(
                tattva = Tattva.AKASH,
                title = stringResource(R.string.tab_library),
                subtitle = stringResource(R.string.library_intro),
                top = { Spacer(Modifier.windowInsetsPadding(WindowInsets.statusBars).height(8.dp)) },
            )
        }
        when (state) {
            Load.Loading -> item { Note(stringResource(R.string.please_wait)) }
            Load.NoNetwork, Load.Error -> item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Note(stringResource(if (state == Load.NoNetwork) R.string.no_network_body else R.string.error_body))
                    SecondaryButton(stringResource(R.string.retry), onClick = onLoad)
                }
            }
            is Load.Ready -> {
                val (mithila, general) = state.value.partition { it.mithila }
                if (mithila.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.library_mithila), stringResource(R.string.library_mithila_note)) }
                    items(mithila, key = { it.id }) { b -> BookRow(b, language, Tattva.PRITHVI, onOpen) }
                }
                if (general.isNotEmpty()) {
                    if (mithila.isNotEmpty()) item { SectionTitle(stringResource(R.string.library_general), null) }
                    items(general, key = { it.id }) { b -> BookRow(b, language, Tattva.AKASH, onOpen) }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, note: String?) {
    val p = Vidhilok.palette
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = p.akash.deep)
        if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = p.muted)
    }
}

@Composable
private fun BookRow(b: BookSummary, language: String, tattva: Tattva, onOpen: (String) -> Unit) {
    val p = Vidhilok.palette
                Surface(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(MaterialTheme.shapes.large).clickable { onOpen(b.id) },
                    shape = MaterialTheme.shapes.large,
                    color = p.paper,
                    border = BorderStroke(1.dp, p.line),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        TattvaBadge(tattva, size = 52)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(b.title.pick(language), style = MaterialTheme.typography.titleLarge, color = p.ink)
                            Text(stringResource(R.string.verse_count, b.verseCount), style = MaterialTheme.typography.bodySmall, color = p.muted)
                        }
                        Text("›", style = MaterialTheme.typography.titleLarge, color = p.muted)
                    }
                }
}

// ───────────────────────── Reader ─────────────────────────

/**
 * Reader: the text (Devanagari, in the classical heading font) and an "About" page, with text size.
 * [showMeaning] is one app-wide choice: the caller keeps it, so it holds for every book and page.
 */
@Composable
fun BookScreen(
    state: Load<Book>,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    showMeaning: Boolean = true,
    onShowMeaningChange: (Boolean) -> Unit = {},
) {
    val p = Vidhilok.palette
    val language = appLanguage()
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    val book = (state as? Load.Ready)?.value

    LazyColumn(
        Modifier.fillMaxSize().background(p.ivory),
        contentPadding = PaddingValues(bottom = 40.dp),
    ) {
        item {
            ElementHeader(
                tattva = Tattva.AKASH,
                title = book?.title?.pick(language) ?: stringResource(R.string.tab_library),
                subtitle = null,
                top = { ReaderBack(onBack, Modifier.windowInsetsPadding(WindowInsets.statusBars)) },
            )
        }
        when {
            state == Load.Loading -> item { Note(stringResource(R.string.please_wait)) }
            book == null -> item {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Note(stringResource(if (state == Load.NoNetwork) R.string.no_network_body else R.string.error_body))
                    SecondaryButton(stringResource(R.string.retry), onClick = onRetry)
                }
            }
            else -> {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Pill(stringResource(R.string.reader_text), !showAbout) { showAbout = false }
                        if (book.about != null) Pill(stringResource(R.string.reader_about), showAbout) { showAbout = true }
                        Spacer(Modifier.weight(1f))
                        if (!showAbout) {
                            if (book.chapters.any { ch -> ch.verses.any { it.meaning != null } }) {
                                Pill(stringResource(R.string.reader_meaning), showMeaning) { onShowMeaningChange(!showMeaning) }
                            }
                            Pill("A−", false) { scale = (scale - 0.15f).coerceAtLeast(0.85f) }
                            Pill("A+", false) { scale = (scale + 0.15f).coerceAtMost(1.9f) }
                        }
                    }
                }
                if (showAbout && book.about != null) {
                    item { AboutText(book.about.pick(language), Modifier.padding(horizontal = 20.dp)) }
                } else {
                    if (!book.checked) {
                        item {
                            Text(
                                stringResource(R.string.text_not_checked),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.muted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 4.dp),
                            )
                        }
                    }
                    book.chapters.forEach { ch ->
                        item(key = "ch${ch.n}") {
                            Column(
                                Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(ch.title.pick(language), style = MaterialTheme.typography.titleLarge, color = p.akash.deep)
                                Spacer(Modifier.height(4.dp))
                                AripanRule(color = p.gold)
                            }
                        }
                        items(ch.verses, key = { it.id }) { v ->
                            VerseBlock(
                                v,
                                showNumber = ch.verses.size > 1,
                                scale = scale,
                                meaning = if (showMeaning) v.meaning?.pick(language) else null,
                            )
                        }
                    }
                }
                book.credit?.let { credit ->
                    item(key = "credit") {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AripanRule(color = p.gold)
                            Text(
                                credit.pick(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.muted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerseBlock(v: Verse, showNumber: Boolean, scale: Float, meaning: String?) {
    val p = Vidhilok.palette
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            v.text,
            fontFamily = TiroFamily,
            fontSize = (20 * scale).sp,
            lineHeight = (34 * scale).sp,
            color = p.ink,
            textAlign = TextAlign.Center,
        )
        if (showNumber) {
            Text("${v.n}", style = MaterialTheme.typography.labelSmall, color = p.gold, modifier = Modifier.padding(top = 2.dp))
        }
        if (meaning != null) {
            Text(
                meaning,
                fontSize = (15 * scale).sp,
                lineHeight = (24 * scale).sp,
                color = p.akash.deep,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** Renders the simple "about" format: "## " heading, "### " question, "- " point, else paragraph. */
@Composable
private fun AboutText(text: String, modifier: Modifier = Modifier) {
    val p = Vidhilok.palette
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
            when {
                line.startsWith("### ") -> Text(
                    line.removePrefix("### "),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = p.akash.deep,
                    modifier = Modifier.padding(top = 6.dp),
                )
                line.startsWith("## ") -> Text(
                    line.removePrefix("## "),
                    style = MaterialTheme.typography.titleLarge,
                    color = p.ink,
                    modifier = Modifier.padding(top = 14.dp),
                )
                line.startsWith("- ") -> Row {
                    Text("•", style = MaterialTheme.typography.bodyLarge, color = p.gold, modifier = Modifier.width(18.dp))
                    Text(line.removePrefix("- "), style = MaterialTheme.typography.bodyLarge, color = p.ink)
                }
                else -> Text(line, style = MaterialTheme.typography.bodyLarge, color = p.ink)
            }
        }
    }
}

@Composable
private fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = Vidhilok.palette
    Surface(
        Modifier.clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) p.akash.deep else p.paper,
        border = if (selected) null else BorderStroke(1.dp, p.line),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) p.akash.onDeep else p.ink,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ReaderBack(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val c = Vidhilok.palette.akash.onDeep
    Row(
        modifier.padding(top = 8.dp).clip(CircleShape).clickable(onClick = onBack).padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LineIconView(LineIcon.BACK, c, Modifier.size(24.dp), strokeWidth = 2.2f)
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.back), style = MaterialTheme.typography.labelLarge, color = c)
    }
}

@Composable
private fun Note(text: String) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = Vidhilok.palette.muted, textAlign = TextAlign.Center)
    }
}
