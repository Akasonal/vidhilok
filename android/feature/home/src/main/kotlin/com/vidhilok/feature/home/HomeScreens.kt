package com.vidhilok.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.Aripan
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.PaperCard
import com.vidhilok.core.designsystem.PrimaryButton
import com.vidhilok.core.designsystem.SecondaryButton
import com.vidhilok.core.designsystem.Tattva
import com.vidhilok.core.designsystem.Vidhilok
import kotlinx.coroutines.launch

enum class MainTab(val icon: LineIcon, val label: Int) {
    HOME(LineIcon.HOME, R.string.tab_home),
    PANCHANG(LineIcon.CALENDAR, R.string.tab_panchang),
    BOOKINGS(LineIcon.BOOKINGS, R.string.tab_bookings),
    LIBRARY(LineIcon.BOOK, R.string.tab_library),
    AUDIO(LineIcon.AUDIO, R.string.tab_audio),
    /** The account page: opened from the header of Home, not from the bar. */
    PROFILE(LineIcon.PROFILE, R.string.tab_profile),
    ;

    companion object { val BAR = entries - PROFILE }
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
    initialTab: MainTab = MainTab.HOME,
    lastBook: String? = null,
    lastChapterOf: (String) -> Int = { -1 },
    services: ServicesState = ServicesState.Loading,
    onOpenPuja: (String, PujaMode) -> Unit = { _, _ -> },
    /** The page for a puja today, with a puja already picked or none. */
    onOpenSameDay: (String?) -> Unit = {},
    /** The language button on Home. */
    onSetLanguage: (String) -> Unit = {},
    /** Shown on the account page to the few people who are a devotee and a Panditji. */
    onSwitchRole: () -> Unit = {},
    today: java.time.LocalDate = java.time.LocalDate.now(),
) {
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    // Back on any other tab goes to Home; only Back on Home leaves the app. Declared before the tab
    // content, so a tab's own Back (an open search, sheet or book) is handled first.
    androidx.activity.compose.BackHandler(enabled = tab != MainTab.HOME) { tab = MainTab.HOME }
    var chatOpen by remember { mutableStateOf(false) }
    var searchNext by remember { mutableStateOf(false) }

    val titles = (library as? Load.Ready)?.value.orEmpty().associate { it.id to it.title }
    val lang = appLanguage()
    val started: (String) -> Boolean = { lastChapterOf(it) >= 0 || it == lastBook }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // Panchang messages are set up on the phone each time the app opens; a tapped one opens its day.
    androidx.compose.runtime.LaunchedEffect(Unit) { PanchangAlarms.schedule(ctx); HomeChat.get(ctx).prune() }
    val panchangLink = PanchangLink.date.value
    androidx.compose.runtime.LaunchedEffect(panchangLink) { if (panchangLink != null) tab = MainTab.PANCHANG }
    BookOpenerHost(titleOf = { titles[it]?.pick(lang).orEmpty() }, onOpenBook = onOpenBook) { open ->
        Box(Modifier.fillMaxSize().background(Vidhilok.palette.ivory)) {
            // The bar floats: Home runs on underneath it, the other tabs stop above it.
            Box(if (tab == MainTab.HOME) Modifier.fillMaxSize() else Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = BAR_SPACE)) {
                when (tab) {
                    MainTab.HOME -> {
                        LightStatusIcons()
                        CosmosHome(
                            user, library, services, onLoadLibrary, open, onOpenPujas, onOpenPuja,
                            onOpenPanchang = { tab = MainTab.PANCHANG }, onOpenDay = { PanchangLink.date.value = it }, onSearch = { searchNext = true; tab = MainTab.LIBRARY },
                            onOpenAccount = { tab = MainTab.PROFILE }, onOpenSameDay = { onOpenSameDay(null) }, onSetLanguage = onSetLanguage, onChat = { chatOpen = it },
                            lastBook = lastBook, lastChapterOf = lastChapterOf, today = today,
                        )
                    }
                    MainTab.PANCHANG -> PanchangTab(onBook = { d, id -> if (d == today) onOpenSameDay(id) else if (id != null) onOpenPuja(id, PujaMode.HOME) else onOpenPujas() }, today = today)
                    MainTab.BOOKINGS -> BookingsTab(user, services, onOpenPujas, onOpenPuja, onOpenDay = { PanchangLink.date.value = it }, onOpenSameDay = { onOpenSameDay(null) }, today = today)
                    MainTab.LIBRARY -> LibraryTab(
                        library, onLoadLibrary, open, lastChapterOf, started,
                        startSearch = searchNext, onSearchStarted = { searchNext = false },
                    )
                    MainTab.AUDIO -> AudioTab(library, onLoadLibrary, lang, open)
                    MainTab.PROFILE -> ProfileTab(user, { tab = MainTab.HOME }, onEditProfile, onChangeLanguage, { HomeChat.get(ctx).clear(); onSignOut() }, appVersion, onSwitchRole)
                }
                }
            if (!chatOpen) FloatingBar(MainTab.BAR.map { it.icon to stringResource(it.label) }, MainTab.BAR.indexOf(tab), Modifier.align(Alignment.BottomCenter)) { tab = MainTab.BAR[it] }
        }
    }
}

/** Room the floating bar takes at the foot of a tab. */
internal val BAR_SPACE = 84.dp

/** The rounded bar that floats over the foot of the page. [badge]: small counts by tab. */
@Composable
internal fun FloatingBar(tabs: List<Pair<LineIcon, String>>, selected: Int, modifier: Modifier = Modifier, badge: Map<Int, Int> = emptyMap(), onSelect: (Int) -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(start = 10.dp, end = 10.dp, bottom = 10.dp).fillMaxWidth()
            .shadow(10.dp, shape, spotColor = Color(0xFF3A2A1A), ambientColor = Color(0x333A2A1A)).clip(shape).background(Color(0xFFFFFDFA)).padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        tabs.forEachIndexed { i, (icon, label) ->
            val on = i == selected
            val color = if (on) Color(0xFFB25519) else Color(0xFF7D7264)
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (on) Color(0xFFFBEADB) else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(i) }).padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box {
                    LineIconView(icon, color, Modifier.size(23.dp), strokeWidth = 2f)
                    badge[i]?.takeIf { it > 0 }?.let {
                        Text(
                            it.toString(), fontSize = 9.sp, lineHeight = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center,
                            modifier = Modifier.align(Alignment.TopEnd).offset(x = 9.dp, y = (-4).dp).defaultMinSize(minWidth = 15.dp).clip(CircleShape).background(Color(0xFFE8742B)).padding(horizontal = 3.dp),
                        )
                    }
                }
                Text(label, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
    }
}

private val HeaderText = Color(0xFFF2EBDD)

// ───────────────────────── Other tabs ─────────────────────────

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
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onChangeLanguage: () -> Unit,
    onSignOut: () -> Unit,
    appVersion: String,
    onSwitchRole: () -> Unit,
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
            Column(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            val back = HcTx.back.pick(appLanguage())
            Row(Modifier.padding(start = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onBack).semantics { contentDescription = back }, contentAlignment = Alignment.Center) { LineIconView(LineIcon.BACK, HeaderText, Modifier.size(24.dp), strokeWidth = 2.2f) }
                Text(HcTx.account.pick(appLanguage()), style = MaterialTheme.typography.titleLarge, color = HeaderText)
            }
            Row(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 26.dp),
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
            if (user.bothRoles) ProfileRow(SWITCH_TO_PANDITJI.pick(appLanguage()), onSwitchRole)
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

private val SWITCH_TO_PANDITJI = Localized("🕉 पंडित जीक ऐपपर जाउ", "🕉 पंडित जी वाले ऐप पर जाएँ", "🕉 Switch to the Panditji app")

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
