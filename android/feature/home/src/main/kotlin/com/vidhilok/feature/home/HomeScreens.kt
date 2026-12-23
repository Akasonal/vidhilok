package com.vidhilok.feature.home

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vidhilok.core.designsystem.Aripan
import com.vidhilok.core.designsystem.AripanRule
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.PaperCard
import com.vidhilok.core.designsystem.PrimaryButton
import com.vidhilok.core.designsystem.SecondaryButton
import com.vidhilok.core.designsystem.SectionHeader
import com.vidhilok.core.designsystem.Tattva
import com.vidhilok.core.designsystem.TattvaBadge
import com.vidhilok.core.designsystem.Vidhilok
import kotlinx.coroutines.launch

enum class MainTab(val icon: LineIcon, val label: Int) {
    HOME(LineIcon.HOME, R.string.tab_home),
    PANCHANG(LineIcon.CALENDAR, R.string.tab_panchang),
    BOOKINGS(LineIcon.BOOKINGS, R.string.tab_bookings),
    LIBRARY(LineIcon.BOOK, R.string.tab_library),
    PROFILE(LineIcon.PROFILE, R.string.tab_profile),
}

/** The signed-in app: five tabs with the bottom bar. */
@Composable
fun MainScreen(
    user: HomeUser,
    onOpenPujas: () -> Unit,
    onEditProfile: () -> Unit,
    onChangeLanguage: () -> Unit,
    onSignOut: () -> Unit,
    appVersion: String,
    library: Load<List<BookSummary>>,
    onLoadLibrary: () -> Unit,
    onOpenBook: (String) -> Unit,
    onOpenMithila: () -> Unit,
    initialTab: MainTab = MainTab.HOME,
    lastBook: String? = null,
    lastChapterOf: (String) -> Int = { -1 },
) {
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var searchNext by remember { mutableStateOf(false) }
    var libDeity by remember { mutableStateOf<Deity?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val soonText = stringResource(R.string.opening_soon_message)
    val showSoon: () -> Unit = { scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(soonText) } }

    val titles = (library as? Load.Ready)?.value.orEmpty().associate { it.id to it.title }
    val lang = appLanguage()
    val started: (String) -> Boolean = { lastChapterOf(it) >= 0 || it == lastBook }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // Panchang messages are set up on the phone each time the app opens; a tapped one opens its day.
    androidx.compose.runtime.LaunchedEffect(Unit) { PanchangAlarms.schedule(ctx) }
    val panchangLink = PanchangLink.date.value
    androidx.compose.runtime.LaunchedEffect(panchangLink) { if (panchangLink != null) tab = MainTab.PANCHANG }
    BookOpenerHost(titleOf = { titles[it]?.pick(lang).orEmpty() }, onOpenBook = onOpenBook) { open ->
        Column(Modifier.fillMaxSize().background(Vidhilok.palette.ivory)) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    MainTab.HOME -> HomeTab(
                        user, onOpenPujas, showSoon, library, onLoadLibrary, open, onOpenMithila,
                        lastBook, lastChapterOf, onSearch = { searchNext = true; tab = MainTab.LIBRARY },
                        onOpenPanchang = { tab = MainTab.PANCHANG },
                        onOpenLibrary = { d -> libDeity = d; tab = MainTab.LIBRARY },
                    )
                    MainTab.PANCHANG -> PanchangTab(onOpenPujas = onOpenPujas, onOpenBook = open, onAskPandit = showSoon)
                    MainTab.BOOKINGS -> BookingsTab(user, onOpenPujas)
                    MainTab.LIBRARY -> LibraryTab(
                        library, onLoadLibrary, open, onOpenMithila, lastChapterOf, started,
                        startSearch = searchNext, onSearchStarted = { searchNext = false },
                        openDeity = libDeity, onDeityOpened = { libDeity = null },
                    )
                    MainTab.PROFILE -> ProfileTab(user, onEditProfile, onChangeLanguage, onSignOut, appVersion)
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(12.dp))
            }
            BottomBar(tab) { tab = it }
        }
    }
}

@Composable
private fun BottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val p = Vidhilok.palette
    Surface(color = p.paper) {
        Column {
            HorizontalDivider(color = p.line)
            Row(
                Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MainTab.entries.forEach { tab ->
                    val on = tab == selected
                    val color = if (on) p.agni.deep else p.muted
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .selectable(selected = on, role = Role.Tab, onClick = { onSelect(tab) })
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(if (on) p.agni.tint else p.paper)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        ) { LineIconView(tab.icon, color, Modifier.size(24.dp)) }
                        Spacer(Modifier.height(2.dp))
                        Text(stringResource(tab.label), style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
                    }
                }
            }
        }
    }
}

// ───────────────────────── Home tab ─────────────────────────

/**
 * Home (design v11): a slim top bar with search; the day dial; continue reading; then the
 * Panditji services, booking a puja at home first; and the Mithila festival wheel.
 */
@Composable
private fun HomeTab(
    user: HomeUser,
    onOpenPujas: () -> Unit,
    showSoon: () -> Unit,
    library: Load<List<BookSummary>>,
    onLoadLibrary: () -> Unit,
    onOpenBook: (String) -> Unit,
    onOpenMithila: () -> Unit,
    lastBook: String?,
    lastChapterOf: (String) -> Int,
    onSearch: () -> Unit,
    onOpenPanchang: () -> Unit = {},
    onOpenLibrary: (Deity) -> Unit = {},
) {
    androidx.compose.runtime.LaunchedEffect(Unit) { onLoadLibrary() }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var coach by remember { mutableStateOf(!HomePrefs.swiped(ctx)) }
    val lang = appLanguage()
    val p = Vidhilok.palette
    val bookable = user.cityTier != null && user.cityTier != "other"
    val books = (library as? Load.Ready)?.value.orEmpty()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { TopBar(user, onSearch) }
        item { PanchangStrip(onOpenPanchang, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)) }
        if (books.isNotEmpty()) {
            item {
                androidx.compose.animation.AnimatedVisibility(coach, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(450)) + androidx.compose.animation.fadeOut()) {
                    SwipeCoach(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp))
                }
            }
            item {
                DayDial(
                    books, onOpenBook, Modifier.padding(horizontal = 12.dp), onLibrary = onOpenLibrary, coach = coach,
                    onLearned = { HomePrefs.setSwiped(ctx); scopeDelay { coach = false } },
                )
            }
            books.firstOrNull { it.id == lastBook }?.let { b ->
                item { ResumeCard(b, lastChapterOf(b.id), { onOpenBook(b.id) }, Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp)) }
            }
        }

        item { SectionRow(HomeTx.services.pick(lang), HomeTx.allPujas.pick(lang), onOpenPujas) }
        if (user.isPanditji) {
            item {
                PaperCard(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp), color = p.agni.tint) {
                    Text(stringResource(R.string.panditji_pending_title), style = MaterialTheme.typography.titleMedium, color = p.agni.deep)
                    Text(
                        stringResource(if (user.pendingVerification) R.string.panditji_pending_body else R.string.panditji_active_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.ink,
                    )
                }
            }
        }
        item { PanditServices(onBook = onOpenPujas, onSoon = showSoon) }
        if (!bookable) {
            item {
                Text(
                    stringResource(R.string.not_in_city_short),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.muted,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
        item { MithilaEntry(onOpenMithila, Modifier.padding(start = 12.dp, end = 12.dp, top = 16.dp)) }
    }
}

private object HomeTx {
    val services = Localized("पंडित जी सेवा", "पंडित जी सेवा", "Panditji services")
    val allPujas = Localized("सब पूजा ›", "सब पूजा ›", "All pujas ›")
}

/** Slim top bar: the name of the app and the person's city. */
@Composable
private fun TopBar(user: HomeUser, onSearch: () -> Unit) {
    val p = Vidhilok.palette
    val lang = appLanguage()
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).shadow(6.dp, RoundedCornerShape(11.dp), spotColor = SaffronDeep).clip(RoundedCornerShape(11.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFF9C4A), Color(0xFFE86014)))),
            contentAlignment = Alignment.Center,
        ) { EmblemIcon(Emblem.KALASH, Color.White, Modifier.size(22.dp), strokeWidth = 3f) }
        Spacer(Modifier.width(8.dp))
        Text(Tx.brand.pick(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = p.ink, modifier = Modifier.weight(1f))
        if (user.cityName != null) Text("◉ " + user.cityName, style = MaterialTheme.typography.labelLarge, color = p.muted, maxLines = 1)
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(34.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(p.paper).clickable(onClick = onSearch),
            contentAlignment = Alignment.Center,
        ) { LineIconView(LineIcon.SEARCH, p.muted, Modifier.size(18.dp)) }
    }
}

private val HeaderText = Color(0xFFF2EBDD)

// ───────────────────────── Other tabs ─────────────────────────

/** Small aripan, one plain sentence, and what the person can do now (Design System 7.5). */
@Composable
private fun ComingSoonTab(tattva: Tattva, title: Int, body: Int, onOpenPujas: (() -> Unit)?) {
    EmptyState(tattva, stringResource(title), stringResource(body)) {
        if (onOpenPujas != null) SecondaryButton(stringResource(R.string.see_pujas), onClick = onOpenPujas)
    }
}

@Composable
private fun BookingsTab(user: HomeUser, onOpenPujas: () -> Unit) {
    EmptyState(
        Tattva.AGNI,
        stringResource(R.string.bookings_empty_title),
        stringResource(if (user.isPanditji) R.string.bookings_empty_panditji else R.string.bookings_empty_body),
    ) {
        if (!user.isPanditji) PrimaryButton(stringResource(R.string.see_pujas), onClick = onOpenPujas)
    }
}

@Composable
fun EmptyState(tattva: Tattva, title: String, body: String, actions: @Composable () -> Unit = {}) {
    val p = Vidhilok.palette
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Aripan(
            t = 99f,
            modifier = Modifier.size(132.dp),
            line = p.of(tattva).deep.copy(alpha = 0.55f),
            showTattvas = false,
            showDiya = false,
        )
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, color = p.muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        actions()
    }
}

@Composable
private fun ProfileTab(
    user: HomeUser,
    onEditProfile: () -> Unit,
    onChangeLanguage: () -> Unit,
    onSignOut: () -> Unit,
    appVersion: String,
) {
    val p = Vidhilok.palette
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header: initial, name, role, Google email.
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(Brush.verticalGradient(p.sky)),
        ) {
            Row(
                Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(64.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0xFFF4A261), p.agni.deep))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(user.name?.trim()?.firstOrNull()?.uppercase() ?: "॰", style = MaterialTheme.typography.headlineMedium, color = androidx.compose.ui.graphics.Color.White)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(user.name ?: "—", style = MaterialTheme.typography.titleLarge, color = HeaderText)
                    Text(
                        stringResource(if (user.isPanditji) R.string.role_panditji else R.string.role_devotee),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HeaderText.copy(alpha = 0.85f),
                    )
                    if (user.email != null) Text(user.email, style = MaterialTheme.typography.bodySmall, color = HeaderText.copy(alpha = 0.75f))
                }
            }
        }
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PaperCard {
                InfoLine(stringResource(R.string.info_phone), user.phone?.let { "+91 $it" })
                InfoLine(stringResource(R.string.info_city), user.cityName)
                InfoLine(stringResource(R.string.info_native), user.nativePlace)
                InfoLine(stringResource(R.string.info_gender), user.gender?.let { stringResource(genderText(it)) })
                InfoLine(stringResource(R.string.info_birth_year), user.birthYear?.toString())
                InfoLine(stringResource(R.string.info_gotra), user.gotra, last = true)
            }
            ProfileRow(stringResource(R.string.edit_profile), onEditProfile)
            ProfileRow(stringResource(R.string.change_language), onChangeLanguage)
            Spacer(Modifier.height(8.dp))
            SecondaryButton(stringResource(R.string.sign_out), onClick = onSignOut)
            Text(
                stringResource(R.string.app_version, appVersion),
                style = MaterialTheme.typography.bodySmall,
                color = p.muted,
                modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun genderText(id: String) = when (id) {
    "female" -> R.string.gender_female
    "male" -> R.string.gender_male
    else -> R.string.gender_other
}

/** One "label — value" line of the profile card; a missing value shows a dash. */
@Composable
private fun InfoLine(label: String, value: String?, last: Boolean = false) {
    val p = Vidhilok.palette
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = p.muted, modifier = Modifier.width(120.dp))
        Text(value?.ifBlank { null } ?: "—", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f))
    }
    if (!last) HorizontalDivider(color = p.line)
}

@Composable
private fun ProfileRow(text: String, onClick: () -> Unit) {
    val p = Vidhilok.palette
    Surface(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(MaterialTheme.shapes.medium).clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = p.paper,
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f))
            Text("›", style = MaterialTheme.typography.titleLarge, color = p.muted)
        }
    }
}

// ───────────────────────── Loading and errors ─────────────────────────

@Composable
fun HomeLoading() {
    val p = Vidhilok.palette
    Column(
        Modifier.fillMaxSize().background(p.ivory),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Aripan(t = 99f, modifier = Modifier.size(120.dp), line = p.agni.deep.copy(alpha = 0.5f), showTattvas = false, showDiya = true)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.please_wait), style = MaterialTheme.typography.bodyLarge, color = p.muted)
    }
}

@Composable
fun HomeError(noNetwork: Boolean, onRetry: () -> Unit, onSignOut: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Vidhilok.palette.ivory)) {
        EmptyState(
            Tattva.VAYU,
            stringResource(if (noNetwork) R.string.no_network_title else R.string.error_title),
            stringResource(if (noNetwork) R.string.no_network_body else R.string.error_body),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(stringResource(R.string.retry), onClick = onRetry)
                SecondaryButton(stringResource(R.string.sign_out), onClick = onSignOut)
            }
        }
    }
}

/** Runs [block] a little later (the hint fades once the swipe has settled). */
private fun scopeDelay(block: () -> Unit) {
    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(block, 600)
}
