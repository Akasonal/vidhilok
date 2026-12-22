package com.vidhilok.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vidhilok.core.designsystem.AripanRule
import com.vidhilok.core.designsystem.ChoiceCard
import com.vidhilok.core.designsystem.PrimaryButton
import com.vidhilok.core.designsystem.SecondaryButton
import com.vidhilok.core.designsystem.Tattva
import com.vidhilok.core.designsystem.Vidhilok
import java.util.Calendar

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

fun genderLabel(id: String): Int = when (id) {
    "female" -> R.string.gender_female
    "male" -> R.string.gender_male
    else -> R.string.gender_other
}

/** The 10 digits of an Indian mobile number, or null. Accepts +91, a leading 0, spaces and dashes. */
fun cleanPhone(text: String): String? {
    var d = text.filter { it.isDigit() }
    if (d.length == 12 && d.startsWith("91")) d = d.drop(2)
    if (d.length == 11 && d.startsWith("0")) d = d.drop(1)
    return d.takeIf { it.length == 10 && it[0] in '6'..'9' }
}

private val thisYear get() = Calendar.getInstance().get(Calendar.YEAR)

// ───────────────────────── Profile (create, complete and edit) ─────────────────────────

/**
 * One screen for everything we need to know, asked once: role (first time only), name, mobile,
 * gender, birth year, native place, current city; gotra and profession are optional.
 * The first time it also shows the consent choices, so there are no separate role/consent pages.
 *
 * @param initial the saved profile when editing or completing; null on first setup.
 * @param isNew first setup: asks the role and consent.
 * @param email the Google account the person signed in with (shown, not editable).
 * @param onSkip "Skip for now": gets whatever was filled in correctly (blank where not), plus the
 *   role and consent the first time. Null hides the button (editing from the profile tab).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    initial: ProfileInput?,
    isNew: Boolean,
    isDevotee: Boolean,
    suggestedName: String?,
    email: String?,
    cities: CitiesUiState,
    save: SaveUiState,
    onLoadCities: () -> Unit,
    onSave: (ProfileInput, Role?, ConsentChoices?) -> Unit,
    onSaved: () -> Unit,
    onBack: (() -> Unit)? = null,
    onSkip: ((ProfileInput, Role?, ConsentChoices?) -> Unit)? = null,
) {
    LaunchedEffect(Unit) { onLoadCities() }
    LaunchedEffect(save) { if (save == SaveUiState.Saved) onSaved() }

    var role by rememberSaveable { mutableStateOf(if (isNew) null else if (isDevotee) Role.DEVOTEE else Role.PANDITJI) }
    var name by rememberSaveable { mutableStateOf(initial?.name?.ifBlank { null } ?: suggestedName.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(initial?.phone.orEmpty()) }
    var gender by rememberSaveable { mutableStateOf(initial?.gender) }
    var birthYear by rememberSaveable { mutableStateOf(initial?.birthYear?.toString().orEmpty()) }
    var nativePlace by rememberSaveable { mutableStateOf(initial?.nativePlace.orEmpty()) }
    var cityId by rememberSaveable { mutableStateOf(initial?.cityId?.ifBlank { null }) }
    var gotra by rememberSaveable { mutableStateOf(initial?.gotra.orEmpty()) }
    var profession by rememberSaveable { mutableStateOf(initial?.profession) }
    var reminders by rememberSaveable { mutableStateOf(true) }
    var analytics by rememberSaveable { mutableStateOf(false) }
    var tried by rememberSaveable { mutableStateOf(false) }
    var pickingCity by rememberSaveable { mutableStateOf(false) }
    var skipTried by rememberSaveable { mutableStateOf(false) }

    val nameOk = name.trim().length in 2..60
    val phoneOk = cleanPhone(phone) != null
    val year = birthYear.toIntOrNull()
    val yearOk = year != null && year in 1920..(thisYear - 10)
    val minor = yearOk && thisYear - year!! <= 18
    val adultOk = !(role == Role.PANDITJI && minor)
    val nativeOk = nativePlace.trim().length in 2..80
    val gotraOk = gotra.isBlank() || gotra.trim().length in 2..40
    val allOk = role != null && nameOk && phoneOk && gender != null && yearOk && adultOk && nativeOk && cityId != null && gotraOk
    val city = (cities as? CitiesUiState.Ready)?.cities?.firstOrNull { it.id == cityId }
    val p = Vidhilok.palette

    fun consentChoices() = if (isNew) {
        ConsentChoices(
            reminders = reminders,
            professionAnalytics = role == Role.DEVOTEE && profession != null,
            appAnalytics = analytics,
            noticeVersion = OnboardingViewModel.CONSENT_NOTICE_VERSION,
            acceptedAtMillis = System.currentTimeMillis(),
        )
    } else {
        null
    }

    Column(Modifier.fillMaxSize().background(p.ivory)) {
        // Header: who is signed in.
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(Brush.verticalGradient(p.sky)),
        ) {
            Column(
                Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 22.dp),
            ) {
                if (onBack != null) {
                    Text(
                        "‹  " + stringResource(R.string.back),
                        style = MaterialTheme.typography.labelLarge,
                        color = p.akash.onDeep,
                        modifier = Modifier.clip(CircleShape).clickable(onClick = onBack).padding(vertical = 8.dp, horizontal = 4.dp),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(name, 56)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.profile_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = p.akash.onDeep,
                        )
                        if (email != null) {
                            Text(
                                stringResource(R.string.profile_email_line, email),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.akash.onDeep.copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!isNew && initial != null && !allOk) {
                Note(stringResource(R.string.profile_complete_note))
            }
            if (isNew) {
                Section(stringResource(R.string.role_title)) {
                    ChoiceCard(
                        title = stringResource(R.string.role_devotee),
                        subtitle = stringResource(R.string.role_devotee_desc),
                        tattva = Tattva.JAL,
                        selected = role == Role.DEVOTEE,
                        onClick = { role = Role.DEVOTEE },
                    )
                    ChoiceCard(
                        title = stringResource(R.string.role_panditji),
                        subtitle = stringResource(R.string.role_panditji_desc),
                        tattva = Tattva.AGNI,
                        selected = role == Role.PANDITJI,
                        onClick = { role = Role.PANDITJI },
                    )
                    Text(stringResource(R.string.role_one_per_account), style = MaterialTheme.typography.bodySmall, color = p.muted)
                    if (skipTried && role == null) ErrorText(stringResource(R.string.profile_skip_role_needed))
                }
            }

            Section(stringResource(R.string.profile_section_about)) {
                Field(name, { name = it.take(60) }, R.string.profile_name, tried && !nameOk, R.string.profile_name_error,
                    KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next))
                Field(phone, { phone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16) }, R.string.profile_phone,
                    tried && !phoneOk, R.string.profile_phone_error,
                    KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                    prefix = "+91 ", note = R.string.profile_phone_note)
                Label(stringResource(R.string.profile_gender))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Genders.forEach { id ->
                        FilterChip(selected = gender == id, onClick = { gender = id }, label = { Text(stringResource(genderLabel(id))) })
                    }
                }
                if (tried && gender == null) ErrorText(stringResource(R.string.profile_gender_error))
                Field(birthYear, { birthYear = it.filter(Char::isDigit).take(4) }, R.string.profile_birth_year,
                    tried && (!yearOk || !adultOk), if (!adultOk) R.string.age_panditji_adult else R.string.profile_birth_year_error,
                    KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next))
                if (minor && role == Role.DEVOTEE) {
                    Text(stringResource(R.string.age_minor_note), style = MaterialTheme.typography.bodySmall, color = p.agni.deep)
                }
            }

            Section(stringResource(R.string.profile_section_place)) {
                Field(nativePlace, { nativePlace = it.take(80) }, R.string.profile_native, tried && !nativeOk, R.string.profile_native_error,
                    KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    note = R.string.profile_native_hint)
                Label(stringResource(R.string.profile_city))
                when (cities) {
                    CitiesUiState.Loading -> Text(stringResource(R.string.loading), color = p.muted)
                    CitiesUiState.Error -> {
                        ErrorText(stringResource(R.string.profile_cities_error))
                        SecondaryButton(stringResource(R.string.retry), onClick = onLoadCities)
                    }
                    is CitiesUiState.Ready -> PickerButton(
                        text = city?.label() ?: stringResource(R.string.profile_city_choose),
                        chosen = city != null,
                        onClick = { pickingCity = true },
                    )
                }
                if (tried && cityId == null) ErrorText(stringResource(R.string.profile_city_choose))
                if (city?.group == "other") {
                    Text(stringResource(R.string.profile_other_city_note), style = MaterialTheme.typography.bodySmall, color = p.agni.deep)
                }
            }

            Section(stringResource(R.string.profile_section_optional)) {
                Field(gotra, { gotra = it.take(40) }, R.string.profile_gotra, tried && !gotraOk, R.string.profile_gotra_error,
                    KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    note = R.string.profile_gotra_hint)
                if (role == Role.DEVOTEE) {
                    Label(stringResource(R.string.profile_profession))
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
            }

            if (isNew) {
                Section(stringResource(R.string.consent_title)) {
                    Text(stringResource(R.string.consent_intro), style = MaterialTheme.typography.bodySmall, color = p.muted)
                    Bullet(stringResource(R.string.consent_account))
                    Bullet(stringResource(R.string.consent_bookings))
                    if (role == Role.PANDITJI) Bullet(stringResource(R.string.consent_aadhaar))
                    HorizontalDivider(color = p.line)
                    ConsentLine(stringResource(R.string.consent_reminders), reminders) { reminders = it }
                    ConsentLine(stringResource(R.string.consent_analytics), analytics) { analytics = it }
                }
            }

            if (save is SaveUiState.Error) {
                val message = when (val r = save.result) {
                    SaveResult.NoNetwork -> R.string.error_no_network
                    is SaveResult.Rejected -> when (r.code) {
                        "invalid_name" -> R.string.profile_name_error
                        "invalid_phone" -> R.string.profile_phone_error
                        "invalid_birth_year" -> R.string.profile_birth_year_error
                        "invalid_native_place" -> R.string.profile_native_error
                        "panditji_must_be_adult" -> R.string.age_panditji_adult
                        else -> R.string.error_generic
                    }
                    else -> R.string.error_generic
                }
                ErrorText(stringResource(message))
            }
            if (tried && !allOk) ErrorText(stringResource(R.string.profile_fill_all))
        }

        Surface(color = p.paper) {
            Column(Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 20.dp, vertical = 12.dp)) {
                PrimaryButton(
                    text = stringResource(if (isNew) R.string.consent_agree else R.string.profile_save_edit),
                    loading = save == SaveUiState.Saving,
                    onClick = {
                        tried = true
                        if (!allOk) return@PrimaryButton
                        val input = ProfileInput(
                            name = name.trim(),
                            cityId = cityId!!,
                            profession = if (role == Role.DEVOTEE) profession else null,
                            phone = cleanPhone(phone)!!,
                            gender = gender,
                            birthYear = year,
                            nativePlace = nativePlace.trim(),
                            gotra = gotra.trim(),
                        )
                        onSave(input, if (isNew) role else null, consentChoices())
                    },
                )
                if (onSkip != null) {
                    // Lets people in without the details; they can fill them later from their profile.
                    // A new account still needs the role (one per account) and the consent below.
                    TextButton(
                        onClick = {
                            skipTried = true
                            if (isNew && role == null) return@TextButton
                            val partial = ProfileInput(
                                name = if (nameOk) name.trim() else "",
                                cityId = cityId.orEmpty(),
                                profession = if (role == Role.DEVOTEE) profession else null,
                                phone = cleanPhone(phone).orEmpty(),
                                gender = gender,
                                birthYear = if (yearOk && adultOk) year else null,
                                nativePlace = if (nativeOk) nativePlace.trim() else "",
                                gotra = if (gotraOk) gotra.trim() else "",
                            )
                            onSkip(partial, if (isNew) role else null, consentChoices())
                        },
                        enabled = save != SaveUiState.Saving,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.profile_skip), style = MaterialTheme.typography.labelLarge, color = p.muted)
                    }
                    if (isNew) {
                        Text(
                            stringResource(R.string.profile_skip_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.muted,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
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

/** Round initial of the name, in saffron. */
@Composable
fun Avatar(name: String?, size: Int) {
    val p = Vidhilok.palette
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0xFFF4A261), p.agni.deep))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name?.trim()?.firstOrNull()?.uppercase() ?: "॰",
            style = if (size >= 56) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
            color = androidx.compose.ui.graphics.Color.White,
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    val p = Vidhilok.palette
    Surface(shape = RoundedCornerShape(20.dp), color = p.paper, border = BorderStroke(1.dp, p.line)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = p.agni.deep)
            AripanRule()
            content()
        }
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: Int,
    isError: Boolean,
    error: Int,
    keyboard: KeyboardOptions,
    prefix: String? = null,
    note: Int? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        isError = isError,
        prefix = prefix?.let { { Text(it) } },
        supportingText = when {
            isError -> { { Text(stringResource(error)) } }
            note != null -> { { Text(stringResource(note)) } }
            else -> null
        },
        keyboardOptions = keyboard,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PickerButton(text: String, chosen: Boolean, onClick: () -> Unit) {
    val p = Vidhilok.palette
    Surface(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = p.paper,
        border = BorderStroke(1.dp, if (chosen) p.agni.deep else p.line),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = if (chosen) p.ink else p.muted, modifier = Modifier.weight(1f))
            Text("›", style = MaterialTheme.typography.titleLarge, color = p.muted)
        }
    }
}

@Composable
private fun Label(text: String) = Text(text, style = MaterialTheme.typography.labelLarge, color = Vidhilok.palette.ink)

@Composable
private fun ErrorText(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)

@Composable
private fun Note(text: String) {
    val p = Vidhilok.palette
    Surface(shape = RoundedCornerShape(16.dp), color = p.agni.tint) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = p.agni.deep, modifier = Modifier.padding(14.dp))
    }
}

@Composable
private fun Bullet(text: String) {
    Row {
        Text("✓", color = Vidhilok.palette.jal.deep, modifier = Modifier.width(22.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = Vidhilok.palette.ink)
    }
}

@Composable
private fun ConsentLine(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = SemanticsRole.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Vidhilok.palette.ink)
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
