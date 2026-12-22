package com.vidhilok.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vidhilok.core.designsystem.PrimaryButton
import com.vidhilok.core.designsystem.SecondaryButton

/** City names: English for the English app, Devanagari for Hindi and Maithili. */
@Composable
private fun City.label(): String =
    if (LocalConfiguration.current.locales[0].language == "en") nameEn else nameHi

@Composable
private fun groupLabel(group: String): String = stringResource(
    when (group) {
        "bihar" -> R.string.city_group_bihar
        "delhi_ncr" -> R.string.city_group_delhi_ncr
        else -> R.string.city_group_other
    },
)

private fun professionLabel(id: String): Int = when (id) {
    "job" -> R.string.profession_job
    "business" -> R.string.profession_business
    "farming" -> R.string.profession_farming
    "student" -> R.string.profession_student
    "homemaker" -> R.string.profession_homemaker
    "retired" -> R.string.profession_retired
    else -> R.string.profession_other
}

// ───────────────────────── Profile (create and edit) ─────────────────────────

/**
 * @param initial the saved profile when editing, or null on first setup.
 * @param suggestedName the name from Google, offered on first setup.
 * @param askProfession true only for devotees who agreed to share their profession.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    initial: ProfileInput?,
    suggestedName: String?,
    askProfession: Boolean,
    cities: CitiesUiState,
    save: SaveUiState,
    onLoadCities: () -> Unit,
    onSave: (ProfileInput) -> Unit,
    onSaved: () -> Unit,
) {
    LaunchedEffect(Unit) { onLoadCities() }
    LaunchedEffect(save) { if (save == SaveUiState.Saved) onSaved() }

    var name by rememberSaveable { mutableStateOf(initial?.name ?: suggestedName.orEmpty()) }
    var cityId by rememberSaveable { mutableStateOf(initial?.cityId) }
    var profession by rememberSaveable { mutableStateOf(initial?.profession) }
    var nameTouched by rememberSaveable { mutableStateOf(false) }
    var pickingCity by rememberSaveable { mutableStateOf(false) }

    val nameOk = name.trim().length in 2..60
    val city = (cities as? CitiesUiState.Ready)?.cities?.firstOrNull { it.id == cityId }
    val isEdit = initial != null

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.profile_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60); nameTouched = true },
                label = { Text(stringResource(R.string.profile_name)) },
                singleLine = true,
                isError = nameTouched && !nameOk,
                supportingText = if (nameTouched && !nameOk) {
                    { Text(stringResource(R.string.profile_name_error)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Text(stringResource(R.string.profile_city), style = MaterialTheme.typography.titleMedium)
            when (cities) {
                CitiesUiState.Loading -> Text(stringResource(R.string.loading))
                CitiesUiState.Error -> {
                    Text(stringResource(R.string.profile_cities_error), color = MaterialTheme.colorScheme.error)
                    SecondaryButton(stringResource(R.string.retry), onClick = onLoadCities)
                }
                is CitiesUiState.Ready -> SecondaryButton(
                    text = city?.label() ?: stringResource(R.string.profile_city_choose),
                    onClick = { pickingCity = true },
                )
            }
            if (city?.group == "other") {
                Text(
                    stringResource(R.string.profile_other_city_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (askProfession) {
                Text(stringResource(R.string.profile_profession), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Professions.forEach { id ->
                        FilterChip(
                            selected = profession == id,
                            onClick = { profession = if (profession == id) null else id },
                            label = { Text(stringResource(professionLabel(id))) },
                        )
                    }
                }
            }

            if (save is SaveUiState.Error) {
                val message = when (val r = save.result) {
                    SaveResult.NoNetwork -> R.string.error_no_network
                    is SaveResult.Rejected -> if (r.code == "invalid_name") R.string.profile_name_error else R.string.error_generic
                    else -> R.string.error_generic
                }
                Text(stringResource(message), color = MaterialTheme.colorScheme.error)
            }
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            PrimaryButton(
                text = stringResource(if (isEdit) R.string.profile_save_edit else R.string.profile_save),
                enabled = nameOk && cityId != null,
                loading = save == SaveUiState.Saving,
                onClick = {
                    val id = cityId ?: return@PrimaryButton
                    onSave(ProfileInput(name.trim(), id, if (askProfession) profession else null))
                },
            )
        }
    }

    if (pickingCity && cities is CitiesUiState.Ready) {
        CityPicker(
            cities = cities.cities,
            onPick = { cityId = it.id; pickingCity = false },
            onDismiss = { pickingCity = false },
        )
    }
}

/** Full-screen list of cities, grouped by Bihar / Delhi NCR / elsewhere, with search. */
@Composable
private fun CityPicker(cities: List<City>, onPick: (City) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.safeDrawingPadding().padding(16.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.profile_city_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                val q = query.trim()
                val shown = cities.filter {
                    q.isEmpty() || it.nameEn.contains(q, ignoreCase = true) || it.nameHi.contains(q)
                }
                LazyColumn(Modifier.weight(1f)) {
                    shown.groupBy { it.group }.forEach { (group, list) ->
                        item(key = "h_$group") {
                            Text(
                                groupLabel(group),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                            )
                        }
                        items(list, key = { it.id }) { city ->
                            Text(
                                city.label(),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onPick(city) }
                                    .padding(vertical = 12.dp),
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────── Home (signed in) ─────────────────────────

@Composable
fun HomeScreen(
    state: WelcomeUiState,
    cities: CitiesUiState,
    onLoad: () -> Unit,
    onLoadCities: () -> Unit,
    onNeedsProfile: () -> Unit,
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit,
) {
    LaunchedEffect(Unit) { onLoad(); onLoadCities() }
    val account = ((state as? WelcomeUiState.Ready)?.account as? AccountStatus.Registered)?.account
    LaunchedEffect(state) {
        if (state is WelcomeUiState.Ready && state.account is AccountStatus.NotRegistered) onNeedsProfile()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                state == WelcomeUiState.Loading ||
                    (state as? WelcomeUiState.Ready)?.account is AccountStatus.NotRegistered ->
                    Text(stringResource(R.string.loading), style = MaterialTheme.typography.bodyLarge)

                account != null -> {
                    Text(
                        if (account.name != null) stringResource(R.string.welcome_named, account.name) else stringResource(R.string.welcome),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        stringResource(R.string.tagline),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(if (account.role == "panditji") R.string.home_role_panditji else R.string.home_role_devotee),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    val cityName = (cities as? CitiesUiState.Ready)?.cities?.firstOrNull { it.id == account.cityId }?.label()
                    if (cityName != null) {
                        Text(stringResource(R.string.home_city, cityName), style = MaterialTheme.typography.bodyLarge)
                    }
                    if (account.role == "panditji" && account.status == "pending") {
                        Text(
                            stringResource(R.string.home_panditji_pending),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.home_coming_soon),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                else -> {
                    val noNetwork = (state as? WelcomeUiState.Ready)?.account == AccountStatus.NoNetwork
                    Text(
                        stringResource(if (noNetwork) R.string.error_no_network else R.string.error_generic),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    SecondaryButton(stringResource(R.string.retry), onClick = onLoad)
                }
            }
        }
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (account != null) PrimaryButton(stringResource(R.string.edit_profile), onClick = onEditProfile)
            SecondaryButton(stringResource(R.string.sign_out), onClick = onSignOut)
        }
    }
}
