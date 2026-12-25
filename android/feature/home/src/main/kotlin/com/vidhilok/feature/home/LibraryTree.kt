package com.vidhilok.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.SecondaryButton
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.delay

/** The Library tab: Granthalaya (design granth-v4), its search, and a deity's page. */
@Composable
fun LibraryTab(
    state: Load<List<BookSummary>>,
    onLoad: () -> Unit,
    onOpen: (String) -> Unit,
    onOpenMithila: () -> Unit,
    lastChapterOf: (String) -> Int = { -1 },
    started: (String) -> Boolean = { false },
    startSearch: Boolean = false,
    onSearchStarted: () -> Unit = {},
    initialQuery: String = "",
) {
    LaunchedEffect(Unit) { onLoad() }
    val lang = appLanguage()
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var searchOpen by rememberSaveable { mutableStateOf(initialQuery.isNotEmpty()) }
    var deity by rememberSaveable { mutableStateOf<String?>(null) }
    var focused by remember { mutableStateOf(false) }
    val recent = remember { mutableStateListOf<String>() }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val closeSearch = { query = ""; searchOpen = false; focusManager.clearFocus() }
    BackHandler(enabled = searchOpen) { closeSearch() }
    LaunchedEffect(startSearch) {
        if (startSearch) { deity = null; searchOpen = true; onSearchStarted() }
    }
    LaunchedEffect(searchOpen) {
        if (searchOpen && initialQuery.isEmpty()) { delay(60); runCatching { focus.requestFocus() } }
    }

    if (state is Load.Ready && !searchOpen) {
        val god = GDEITIES.firstOrNull { it.id == deity }
        BackHandler(enabled = god != null) { deity = null }
        // The library stays under the deity's page, so it is where it was on coming back.
        Box(Modifier.fillMaxSize()) {
            Box(if (god != null) Modifier.clearAndSetSemantics { } else Modifier) {
                GranthHome(state.value, lang, lastChapterOf, started, onOpen, onOpenMithila, onSearch = { searchOpen = true }, onDeity = { deity = it })
            }
            if (god != null) DeityPage(god, state.value, lang, onBack = { deity = null }, onOpen = onOpen)
        }
        return
    }
    Column(Modifier.fillMaxSize().background(GPage).windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(GTx.title.pick(lang), fontFamily = TiroFamily, fontSize = 21.sp, lineHeight = 28.sp, color = GInk, modifier = Modifier.weight(1f))
            Box(
                Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { if (searchOpen) closeSearch() else searchOpen = true }
                    .semantics { contentDescription = (if (searchOpen) GTx.close else GTx.search).pick(lang) },
                contentAlignment = Alignment.Center,
            ) {
                if (searchOpen) Text("✕", fontSize = 16.sp, color = GQuiet) else LineIconView(LineIcon.SEARCH, GQuiet, Modifier.size(22.dp))
            }
        }
        if (searchOpen) {
            SearchBox(query, { query = it }, focused, lang, Modifier.focusRequester(focus).onFocusChanged { focused = it.isFocused }) { query = "" }
        }
        when (state) {
            Load.Loading -> Note(stringResource(R.string.please_wait))
            Load.NoNetwork, Load.Error -> Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Note(stringResource(if (state == Load.NoNetwork) R.string.no_network_body else R.string.error_body))
                SecondaryButton(stringResource(R.string.retry), onClick = onLoad)
            }
            is Load.Ready -> SearchResults(
                query, state.value, lang, recent,
                onPick = { query = it },
                onOpen = { id ->
                    val q = query.trim()
                    if (q.isNotEmpty()) { recent.remove(q); recent.add(0, q); if (recent.size > 4) recent.removeAt(4) }
                    OpenFrom.rect = null
                    onOpen(id)
                },
            )
        }
    }
}
