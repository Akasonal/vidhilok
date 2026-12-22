package com.vidhilok.feature.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vidhilok.core.designsystem.Aripan
import com.vidhilok.core.designsystem.AripanFloor
import com.vidhilok.core.designsystem.AripanRule
import com.vidhilok.core.designsystem.OPENING_FULL_SECONDS
import com.vidhilok.core.designsystem.Tattva
import com.vidhilok.core.designsystem.Vidhilok
import com.vidhilok.core.designsystem.ChoiceCard
import com.vidhilok.core.designsystem.PrimaryButton
import com.vidhilok.core.designsystem.VidhilokColors
import kotlinx.coroutines.delay

// ───────────────────────── Opening screen ─────────────────────────

/**
 * The opening: an aripan is drawn on the earth floor, the five elements awaken around it,
 * the diya is lit, then the name appears (Design System section 6).
 *
 * @param full the whole ~4 s drawing (first open). Otherwise a short version (< 1 s).
 * @param reduceMotion show the finished picture without movement.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit, full: Boolean, reduceMotion: Boolean) {
    val haptics = LocalHapticFeedback.current
    val startAt = if (full && !reduceMotion) 0f else OPENING_FULL_SECONDS
    val clock = remember { Animatable(startAt) }
    var finished by remember { mutableStateOf(false) }
    val finish = { if (!finished) { finished = true; onFinished() } }

    LaunchedEffect(Unit) {
        if (full && !reduceMotion) {
            var buzzed = false
            clock.animateTo(OPENING_FULL_SECONDS, tween((OPENING_FULL_SECONDS * 1000).toInt(), easing = LinearEasing)) {
                if (!buzzed && value >= 3.0f) {
                    buzzed = true
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
            delay(700)
        } else {
            delay(if (reduceMotion) 1200 else 800)
        }
        finish()
    }

    val flicker = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "diya")
        transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "flicker").value
    }

    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = finish),
    ) {
        SplashContent(t = clock.value, flicker = flicker, showSkipHint = full && !reduceMotion)
    }
}

/** The opening at time [t] seconds (also used by previews and tests). */
@Composable
fun SplashContent(t: Float, flicker: Float = 0f, showSkipHint: Boolean = false) {
    Box(Modifier.fillMaxSize()) {
        AripanFloor(t, Modifier.fillMaxSize(), centerYFraction = 0.40f)
        Column(
            Modifier.fillMaxSize().safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(0.6f))
            Aripan(
                t = t,
                flicker = flicker,
                modifier = Modifier.fillMaxWidth(0.92f).aspectRatio(1f),
                description = stringResource(R.string.splash_scene_description),
            )
            val words = ((t - 3.6f) / 0.6f).coerceIn(0f, 1f)
            Column(
                Modifier.padding(horizontal = 24.dp).alpha(words),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.brand_name),
                    style = MaterialTheme.typography.displayMedium,
                    color = VidhilokColors.GoldLight,
                )
                Spacer(Modifier.height(6.dp))
                AripanRule(color = VidhilokColors.Gold)
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.tagline),
                    style = MaterialTheme.typography.titleMedium,
                    color = VidhilokColors.Rice,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.weight(1f))
            if (showSkipHint) {
                Text(
                    stringResource(R.string.splash_skip_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = VidhilokColors.Rice.copy(alpha = 0.45f),
                    modifier = Modifier.padding(bottom = 20.dp),
                )
            }
        }
    }
}

// ───────────────────────── Shared layout ─────────────────────────

@Composable
private fun OnboardingScaffold(
    title: String,
    subtitle: String? = null,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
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
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Vidhilok.palette.ink)
            AripanRule()
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            content()
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            bottom()
        }
    }
}

// ───────────────────────── Language ─────────────────────────

/** Language tags: Maithili first (PRD principle 1). */
val SupportedLanguages = listOf("mai" to "मैथिली", "hi" to "हिन्दी", "en" to "English")

@Composable
fun LanguageScreen(currentTag: String?, onChoose: (String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(currentTag ?: "mai") }
    OnboardingScaffold(
        // Shown in all three languages: the person may not read the phone's current language.
        title = "भाषा चुनू · भाषा चुनें · Choose language",
        bottom = { PrimaryButton(text = "आगाँ बढ़ू · आगे बढ़ें · Continue", onClick = { onChoose(selected) }) },
    ) {
        SupportedLanguages.forEach { (tag, label) ->
            ChoiceCard(
                title = label,
                subtitle = when (tag) { "mai" -> "Maithili"; "hi" -> "Hindi"; else -> null },
                selected = selected == tag,
                onClick = { selected = tag },
            )
        }
    }
}

// ───────────────────────── Role ─────────────────────────

@Composable
fun RoleScreen(initial: Role?, onContinue: (Role) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(initial) }
    OnboardingScaffold(
        title = stringResource(R.string.role_title),
        subtitle = stringResource(R.string.promise_line),
        bottom = {
            Text(
                stringResource(R.string.role_one_per_account),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PrimaryButton(
                text = stringResource(R.string.action_continue),
                enabled = selected != null,
                onClick = { selected?.let(onContinue) },
            )
        },
    ) {
        ChoiceCard(
            title = stringResource(R.string.role_devotee),
            subtitle = stringResource(R.string.role_devotee_desc),
            tattva = Tattva.JAL,
            selected = selected == Role.DEVOTEE,
            onClick = { selected = Role.DEVOTEE },
        )
        ChoiceCard(
            title = stringResource(R.string.role_panditji),
            subtitle = stringResource(R.string.role_panditji_desc),
            tattva = Tattva.AGNI,
            selected = selected == Role.PANDITJI,
            onClick = { selected = Role.PANDITJI },
        )
    }
}

// ───────────────────────── Consent ─────────────────────────

@Composable
fun ConsentScreen(role: Role, onAccept: (ConsentChoices) -> Unit) {
    var reminders by rememberSaveable { mutableStateOf(false) }
    var profession by rememberSaveable { mutableStateOf(false) }
    var analytics by rememberSaveable { mutableStateOf(false) }
    var isAdult by rememberSaveable { mutableStateOf<Boolean?>(null) }

    OnboardingScaffold(
        title = stringResource(R.string.consent_title),
        subtitle = stringResource(R.string.consent_intro),
        bottom = {
            PrimaryButton(
                text = stringResource(R.string.consent_agree),
                enabled = isAdult == true || (isAdult == false && role == Role.DEVOTEE),
                onClick = {
                    onAccept(
                        ConsentChoices(
                            reminders = reminders,
                            professionAnalytics = profession,
                            appAnalytics = analytics,
                            isAdult = isAdult == true,
                            noticeVersion = OnboardingViewModel.CONSENT_NOTICE_VERSION,
                            acceptedAtMillis = System.currentTimeMillis(),
                        ),
                    )
                },
            )
        },
    ) {
        SectionLabel(stringResource(R.string.consent_required))
        ConsentLine(stringResource(R.string.consent_account), checked = true, enabled = false, onChange = {})
        ConsentLine(stringResource(R.string.consent_bookings), checked = true, enabled = false, onChange = {})
        if (role == Role.PANDITJI) {
            ConsentLine(stringResource(R.string.consent_aadhaar), checked = true, enabled = false, onChange = {})
        }
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        SectionLabel(stringResource(R.string.consent_optional))
        ConsentLine(stringResource(R.string.consent_reminders), reminders, onChange = { reminders = it })
        if (role == Role.DEVOTEE) {
            ConsentLine(stringResource(R.string.consent_profession), profession, onChange = { profession = it })
        }
        ConsentLine(stringResource(R.string.consent_analytics), analytics, onChange = { analytics = it })
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        SectionLabel(stringResource(R.string.age_question))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChoiceCard(stringResource(R.string.yes), selected = isAdult == true, onClick = { isAdult = true }, modifier = Modifier.weight(1f))
            ChoiceCard(stringResource(R.string.no), selected = isAdult == false, onClick = { isAdult = false }, modifier = Modifier.weight(1f))
        }
        if (isAdult == false) {
            Text(
                stringResource(if (role == Role.PANDITJI) R.string.age_panditji_adult else R.string.age_minor_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = Vidhilok.palette.agni.deep)
}

@Composable
private fun ConsentLine(text: String, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, enabled = enabled, role = SemanticsRole.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
    }
}

// ───────────────────────── Google sign-in ─────────────────────────

@Composable
fun SignInScreen(state: SignInUiState, onSignIn: (android.content.Context) -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(state) { if (state == SignInUiState.Done) onDone() }
    OnboardingScaffold(
        title = stringResource(R.string.signin_title),
        subtitle = stringResource(R.string.signin_body),
        bottom = {
            PrimaryButton(
                text = stringResource(R.string.signin_google),
                loading = state == SignInUiState.Loading,
                onClick = { onSignIn(context) },
            )
        },
    ) {
        if (state is SignInUiState.Error) {
            Text(
                stringResource(
                    when (state.result) {
                        SignInResult.Cancelled -> R.string.signin_cancelled
                        SignInResult.NotConfigured -> R.string.signin_not_configured
                        SignInResult.NoGoogleAccount -> R.string.signin_no_account
                        SignInResult.NoNetwork -> R.string.error_no_network
                        else -> R.string.error_generic
                    },
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
