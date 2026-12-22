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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vidhilok.core.designsystem.Aripan
import com.vidhilok.core.designsystem.BillLine
import com.vidhilok.core.designsystem.Chip
import com.vidhilok.core.designsystem.ElementHeader
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.PaperCard
import com.vidhilok.core.designsystem.PrimaryButton
import com.vidhilok.core.designsystem.SecondaryButton
import com.vidhilok.core.designsystem.Tattva
import com.vidhilok.core.designsystem.TattvaBadge
import com.vidhilok.core.designsystem.Vidhilok
import com.vidhilok.core.designsystem.VidhilokColors
import com.vidhilok.core.designsystem.formatRupees

private enum class SizeFilter { ALL, SMALL, LARGE }

/** "Panditji at Home": every home puja with its full price for the person's city. */
@Composable
fun PujaListScreen(
    state: ServicesState,
    cityName: String?,
    onLoad: () -> Unit,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    LaunchedEffect(Unit) { onLoad() }
    val p = Vidhilok.palette
    val language = appLanguage()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(SizeFilter.ALL) }

    LazyColumn(
        Modifier.fillMaxSize().background(p.ivory),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ElementHeader(
                tattva = Tattva.AGNI,
                title = stringResource(R.string.service_home_puja),
                subtitle = stringResource(R.string.pujas_promise),
                top = { BackRow(onBack, p.agni.onDeep, Modifier.windowInsetsPadding(WindowInsets.statusBars)) },
            )
        }
        when (state) {
            ServicesState.Loading -> item { CenterNote(stringResource(R.string.please_wait)) }
            ServicesState.NoNetwork, ServicesState.Error -> item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CenterNote(stringResource(if (state == ServicesState.NoNetwork) R.string.no_network_body else R.string.error_body))
                    SecondaryButton(stringResource(R.string.retry), onClick = onLoad)
                }
            }
            ServicesState.NotInYourCity -> item {
                PaperCard(Modifier.padding(horizontal = 20.dp), color = p.jal.tint) {
                    Text(stringResource(R.string.not_in_city_title), style = MaterialTheme.typography.titleMedium, color = p.jal.deep)
                    Text(stringResource(R.string.not_in_city_body), style = MaterialTheme.typography.bodyMedium, color = p.ink)
                }
            }
            is ServicesState.Ready -> {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        placeholder = { Text(stringResource(R.string.search_pujas)) },
                        leadingIcon = { LineIconView(LineIcon.SEARCH, p.muted, Modifier.size(22.dp)) },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = p.paper,
                            unfocusedContainerColor = p.paper,
                            unfocusedBorderColor = p.line,
                            focusedBorderColor = p.agni.deep,
                        ),
                    )
                }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SizeFilter.entries) { f ->
                            FilterPill(
                                text = stringResource(
                                    when (f) {
                                        SizeFilter.ALL -> R.string.filter_all
                                        SizeFilter.SMALL -> R.string.size_small
                                        SizeFilter.LARGE -> R.string.size_large
                                    },
                                ),
                                selected = filter == f,
                                onClick = { filter = f },
                            )
                        }
                    }
                }
                if (cityName != null) {
                    item {
                        Text(
                            stringResource(R.string.prices_for_city, cityName),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.muted,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
                val q = query.trim()
                val shown = state.services
                    .filter { it.kind == "home_puja" }
                    .filter { filter == SizeFilter.ALL || (filter == SizeFilter.LARGE) == it.isLarge }
                    .filter { q.isEmpty() || listOf(it.nameEn, it.nameHi, it.nameMai).any { n -> n.contains(q, ignoreCase = true) } }
                if (shown.isEmpty()) {
                    item { CenterNote(stringResource(R.string.no_match)) }
                }
                items(shown, key = { it.id }) { s ->
                    PujaCard(s, language, Modifier.padding(horizontal = 20.dp)) { onOpen(s.id) }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = Vidhilok.palette
    Surface(
        Modifier.clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) p.agni.deep else p.paper,
        border = if (selected) null else BorderStroke(1.dp, p.line),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) p.agni.onDeep else p.ink,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun PujaCard(s: PujaService, language: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = Vidhilok.palette
    Surface(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = p.paper,
        border = BorderStroke(1.dp, p.line),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            TattvaBadge(Tattva.AGNI, size = 52)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(s.name(language), style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text("${durationText(s.durationMin)} · ${sizeText(s)}", style = MaterialTheme.typography.bodySmall, color = p.muted)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(formatRupees(s.dakshinaPaise + s.kitPaise), style = MaterialTheme.typography.titleMedium, color = p.agni.deep)
                Text(stringResource(R.string.token_short, formatRupees(s.tokenPaise)), style = MaterialTheme.typography.labelSmall, color = p.muted)
            }
        }
    }
}

// ───────────────────────── Detail ─────────────────────────

/** One puja: what happens, and the full price with nothing hidden. */
@Composable
fun PujaDetailScreen(service: PujaService?, cityName: String?, onBack: () -> Unit) {
    val p = Vidhilok.palette
    if (service == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val language = appLanguage()
    val total = service.dakshinaPaise + service.kitPaise
    val now = service.tokenPaise + service.kitPaise
    val later = (total - now).coerceAtLeast(0)

    Column(Modifier.fillMaxSize().background(p.ivory)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            // Cover: the aripan with its lit diya, in the element colour.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(p.agni.deep),
            ) {
                Aripan(
                    t = 99f,
                    modifier = Modifier.size(250.dp).align(Alignment.Center).offset(y = (-10).dp),
                    line = VidhilokColors.Rice.copy(alpha = 0.30f),
                    showTattvas = false,
                    showDiya = true,
                )
                BackRow(onBack, p.agni.onDeep, Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = 12.dp, top = 4.dp))
            }
            // Floating title card.
            Surface(
                Modifier
                    .padding(horizontal = 20.dp)
                    .offset(y = (-36).dp)
                    .fillMaxWidth()
                    .shadow(8.dp, MaterialTheme.shapes.large, ambientColor = p.agni.deep, spotColor = p.agni.deep),
                shape = MaterialTheme.shapes.large,
                color = p.paper,
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(service.name(language), style = MaterialTheme.typography.headlineSmall, color = p.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Chip(durationText(service.durationMin), Tattva.AGNI)
                        Chip(sizeText(service), Tattva.PRITHVI)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LineIconView(LineIcon.CHECK, p.gold, Modifier.size(18.dp), strokeWidth = 2.4f)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.verified_line), style = MaterialTheme.typography.bodySmall, color = p.muted)
                    }
                }
            }
            Column(
                Modifier.padding(horizontal = 20.dp).offset(y = (-16).dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(stringResource(R.string.what_happens), style = MaterialTheme.typography.titleLarge, color = p.ink)
                Step(1, stringResource(R.string.step_1))
                Step(2, stringResource(R.string.step_2))
                Step(3, stringResource(R.string.step_3))

                Spacer(Modifier.height(4.dp))
                PaperCard {
                    Text(stringResource(R.string.bill_title), style = MaterialTheme.typography.titleLarge, color = p.ink)
                    if (cityName != null) Text(stringResource(R.string.prices_for_city, cityName), style = MaterialTheme.typography.bodySmall, color = p.muted)
                    Spacer(Modifier.height(4.dp))
                    BillLine(stringResource(R.string.bill_dakshina), formatRupees(service.dakshinaPaise), note = stringResource(R.string.bill_dakshina_note))
                    if (service.kitPaise > 0) BillLine(stringResource(R.string.bill_kit), formatRupees(service.kitPaise))
                    HorizontalDivider(color = p.line, modifier = Modifier.padding(vertical = 4.dp))
                    BillLine(stringResource(R.string.bill_total), formatRupees(total), strong = true)
                    Spacer(Modifier.height(6.dp))
                    BillLine(stringResource(R.string.bill_now), formatRupees(now), note = stringResource(R.string.bill_now_note))
                    BillLine(stringResource(R.string.bill_later), formatRupees(later), note = stringResource(R.string.bill_later_note))
                }
                Text(stringResource(R.string.cancel_rule, if (service.isLarge) stringResource(R.string.cancel_large) else stringResource(R.string.cancel_small)), style = MaterialTheme.typography.bodySmall, color = p.muted)
            }
        }
        Column(
            Modifier
                .background(p.paper)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PrimaryButton(stringResource(R.string.request_soon), onClick = {}, enabled = false)
            Text(
                stringResource(R.string.request_soon_note),
                style = MaterialTheme.typography.bodySmall,
                color = p.muted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Step(n: Int, text: String) {
    val p = Vidhilok.palette
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(p.agni.tint), contentAlignment = Alignment.Center) {
            Text("$n", style = MaterialTheme.typography.labelLarge, color = p.agni.deep)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun BackRow(onBack: () -> Unit, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .padding(top = 8.dp)
            .clip(CircleShape)
            .clickable(onClick = onBack)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LineIconView(LineIcon.BACK, color, Modifier.size(24.dp), strokeWidth = 2.2f)
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.back), style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
private fun CenterNote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = Vidhilok.palette.muted,
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}
