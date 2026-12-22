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
import androidx.compose.foundation.lazy.LazyRow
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
import com.vidhilok.core.designsystem.ServiceTile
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
) {
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val soonText = stringResource(R.string.opening_soon_message)
    val showSoon: () -> Unit = { scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(soonText) } }

    Column(Modifier.fillMaxSize().background(Vidhilok.palette.ivory)) {
        Box(Modifier.weight(1f)) {
            when (tab) {
                MainTab.HOME -> HomeTab(user, onOpenPujas, showSoon, library, onLoadLibrary, onOpenBook, onOpenMithila)
                MainTab.PANCHANG -> ComingSoonTab(Tattva.AKASH, R.string.tab_panchang, R.string.panchang_soon, onOpenPujas.takeIf { !user.isPanditji })
                MainTab.BOOKINGS -> BookingsTab(user, onOpenPujas)
                MainTab.LIBRARY -> LibraryTab(library, onLoadLibrary, onOpenBook, onOpenMithila)
                MainTab.PROFILE -> ProfileTab(user, onEditProfile, onChangeLanguage, onSignOut, appVersion)
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(12.dp))
        }
        BottomBar(tab) { tab = it }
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

@Composable
private fun HomeTab(
    user: HomeUser,
    onOpenPujas: () -> Unit,
    showSoon: () -> Unit,
    library: Load<List<BookSummary>>,
    onLoadLibrary: () -> Unit,
    onOpenBook: (String) -> Unit,
    onOpenMithila: () -> Unit,
) {
    androidx.compose.runtime.LaunchedEffect(Unit) { onLoadLibrary() }
    val language = appLanguage()
    val bookable = user.cityTier != null && user.cityTier != "other"
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { SkyHeader(user) }

        if (user.isPanditji) {
            item {
                PaperCard(Modifier.padding(horizontal = 20.dp), color = Vidhilok.palette.agni.tint) {
                    Text(stringResource(R.string.panditji_pending_title), style = MaterialTheme.typography.titleMedium, color = Vidhilok.palette.agni.deep)
                    Text(
                        stringResource(if (user.pendingVerification) R.string.panditji_pending_body else R.string.panditji_active_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Vidhilok.palette.ink,
                    )
                }
            }
        } else {
            item { HelpCard(Modifier.padding(horizontal = 20.dp), onAsk = showSoon) }
        }

        item { SectionHeader(stringResource(R.string.section_need_panditji), Modifier.padding(horizontal = 20.dp)) }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    ServiceTile(
                        title = stringResource(R.string.service_home_puja),
                        line = stringResource(R.string.service_home_puja_line),
                        tattva = Tattva.AGNI,
                        onClick = onOpenPujas,
                    )
                }
                item {
                    ServiceTile(
                        title = stringResource(R.string.service_consult),
                        line = stringResource(R.string.service_consult_line),
                        tattva = Tattva.VAYU,
                        badge = stringResource(R.string.badge_soon),
                        onClick = showSoon,
                    )
                }
                item {
                    ServiceTile(
                        title = stringResource(R.string.service_group_puja),
                        line = stringResource(R.string.service_group_puja_line),
                        tattva = Tattva.JAL,
                        badge = stringResource(R.string.badge_soon),
                        onClick = showSoon,
                    )
                }
                item {
                    ServiceTile(
                        title = stringResource(R.string.service_brahman_bhoj),
                        line = stringResource(R.string.service_brahman_bhoj_line),
                        tattva = Tattva.PRITHVI,
                        badge = stringResource(R.string.badge_soon),
                        onClick = showSoon,
                    )
                }
            }
        }
        if (!bookable) {
            item {
                Text(
                    stringResource(R.string.not_in_city_short),
                    style = MaterialTheme.typography.bodySmall,
                    color = Vidhilok.palette.muted,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }

        val books = (library as? Load.Ready)?.value.orEmpty()
        if (books.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.section_read), Modifier.padding(horizontal = 20.dp)) }
            item { TodayPaath(books, onOpenBook, dial = false) }
            item { MithilaEntry(onOpenMithila, Modifier.padding(horizontal = 20.dp)) }
        }

        item {
            PaperCard(Modifier.padding(horizontal = 20.dp), color = Vidhilok.palette.akash.tint) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TattvaBadge(Tattva.AKASH, size = 44)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.coming_title), style = MaterialTheme.typography.titleMedium, color = Vidhilok.palette.akash.deep)
                        Text(stringResource(R.string.coming_body), style = MaterialTheme.typography.bodySmall, color = Vidhilok.palette.ink)
                    }
                }
            }
        }
    }
}

/** Indigo sky band: greeting, today's date, city. Panchang will join it once built. */
@Composable
private fun SkyHeader(user: HomeUser) {
    val p = Vidhilok.palette
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.verticalGradient(p.sky)),
    ) {
        Aripan(
            t = 99f,
            modifier = Modifier.size(240.dp).align(Alignment.TopEnd).padding(start = 60.dp, bottom = 20.dp),
            line = p.akash.onDeep.copy(alpha = 0.09f),
            showTattvas = false,
            showDiya = false,
        )
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
        ) {
            Text(
                if (user.name != null) stringResource(R.string.greeting_named, user.name) else stringResource(R.string.greeting),
                style = MaterialTheme.typography.headlineMedium,
                color = HeaderText,
            )
            Spacer(Modifier.height(6.dp))
            AripanRule(color = p.goldLight)
            Spacer(Modifier.height(10.dp))
            val today = todayText()
            Text(
                if (user.cityName != null) "$today · ${user.cityName}" else today,
                style = MaterialTheme.typography.bodyMedium,
                color = HeaderText.copy(alpha = 0.85f),
            )
        }
    }
}

private val HeaderText = androidx.compose.ui.graphics.Color(0xFFF2EBDD)

@Composable
private fun HelpCard(modifier: Modifier = Modifier, onAsk: () -> Unit) {
    val p = Vidhilok.palette
    Surface(
        modifier = modifier.fillMaxWidth().shadow(10.dp, MaterialTheme.shapes.large, ambientColor = p.agni.deep, spotColor = p.agni.deep),
        shape = MaterialTheme.shapes.large,
        color = p.paper,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TattvaBadge(Tattva.VAYU, size = 48)
                Spacer(Modifier.width(14.dp))
                Text(stringResource(R.string.help_title), style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f))
            }
            Text(stringResource(R.string.help_body), style = MaterialTheme.typography.bodyMedium, color = p.muted)
            PrimaryButton(stringResource(R.string.help_action), onClick = onAsk)
        }
    }
}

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
