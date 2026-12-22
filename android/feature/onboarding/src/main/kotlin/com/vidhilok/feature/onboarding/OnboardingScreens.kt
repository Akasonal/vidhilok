package com.vidhilok.feature.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vidhilok.core.designsystem.Aripan
import com.vidhilok.core.designsystem.AripanFloor
import com.vidhilok.core.designsystem.AripanRule
import com.vidhilok.core.designsystem.ChoiceCard
import com.vidhilok.core.designsystem.OPENING_FULL_SECONDS
import com.vidhilok.core.designsystem.PrimaryButton
import com.vidhilok.core.designsystem.Vidhilok
import com.vidhilok.core.designsystem.VidhilokColors

/** Language tags: Maithili first (PRD principle 1). */
val SupportedLanguages = listOf("mai" to "मैथिली", "hi" to "हिन्दी", "en" to "English")

// ───────────────────────── Welcome: the only screen before the profile ─────────────────────────

/**
 * The first screen: the aripan draws itself on the earth floor (once, while the person can already
 * act), with the language choice and "Continue with Google" on the same page. No separate splash,
 * language, role or consent pages: role and consent are asked together with the profile.
 *
 * @param reduceMotion show the finished picture without movement.
 */
@Composable
fun WelcomeScreen(
    currentTag: String,
    onLanguage: (String) -> Unit,
    state: SignInUiState,
    onSignIn: (android.content.Context) -> Unit,
    onDone: () -> Unit,
    reduceMotion: Boolean,
) {
    val context = LocalContext.current
    LaunchedEffect(state) { if (state == SignInUiState.Done) onDone() }

    // The drawing plays once; a language change (which restarts the screen) keeps it finished.
    var drawn by rememberSaveable { mutableStateOf(reduceMotion) }
    val clock = remember { Animatable(if (drawn) OPENING_FULL_SECONDS else 0f) }
    LaunchedEffect(Unit) {
        if (!drawn) {
            clock.animateTo(OPENING_FULL_SECONDS, tween((OPENING_FULL_SECONDS * 1000).toInt(), easing = LinearEasing))
            drawn = true
        }
    }
    val flicker = if (reduceMotion) {
        0f
    } else {
        rememberInfiniteTransition(label = "diya")
            .animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "flicker").value
    }

    Box(Modifier.fillMaxSize().background(VidhilokColors.GeruDeep)) {
        AripanFloor(clock.value, Modifier.fillMaxSize(), centerYFraction = 0.30f)
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Aripan(
                    t = clock.value,
                    flicker = flicker,
                    modifier = Modifier.fillMaxWidth(0.74f).aspectRatio(1f),
                    description = stringResource(R.string.splash_scene_description),
                )
                Text(stringResource(R.string.brand_name), style = MaterialTheme.typography.displaySmall, color = VidhilokColors.GoldLight)
                Spacer(Modifier.height(6.dp))
                AripanRule(color = VidhilokColors.Gold)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.tagline),
                    style = MaterialTheme.typography.titleMedium,
                    color = VidhilokColors.Rice,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Vidhilok.palette.paper,
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    LanguageChips(currentTag, onLanguage)
                    Text(
                        stringResource(R.string.signin_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Vidhilok.palette.muted,
                    )
                    PrimaryButton(
                        text = stringResource(R.string.signin_google),
                        loading = state == SignInUiState.Loading,
                        onClick = { onSignIn(context) },
                    )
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
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(
                        stringResource(R.string.promise_line),
                        style = MaterialTheme.typography.labelMedium,
                        color = Vidhilok.palette.gold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** Three pills: मैथिली · हिन्दी · English, each in its own script so anyone can find theirs. */
@Composable
private fun LanguageChips(currentTag: String, onLanguage: (String) -> Unit) {
    val p = Vidhilok.palette
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SupportedLanguages.forEach { (tag, label) ->
            val on = tag == currentTag
            Surface(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .selectable(selected = on, role = SemanticsRole.RadioButton, onClick = { onLanguage(tag) }),
                shape = CircleShape,
                color = if (on) p.agni.deep else p.paper,
                border = if (on) null else BorderStroke(1.dp, p.line),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                    Text(label, style = MaterialTheme.typography.labelLarge, color = if (on) p.agni.onDeep else p.ink)
                }
            }
        }
    }
}

// ───────────────────────── Language (from Profile → Change language) ─────────────────────────

@Composable
fun LanguageScreen(currentTag: String?, onChoose: (String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(currentTag ?: "mai") }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Shown in all three languages: the person may not read the app's current language.
            Text("भाषा चुनू · भाषा चुनें · Choose language", style = MaterialTheme.typography.headlineSmall, color = Vidhilok.palette.ink)
            AripanRule()
            Spacer(Modifier.height(8.dp))
            SupportedLanguages.forEach { (tag, label) ->
                ChoiceCard(
                    title = label,
                    subtitle = when (tag) { "mai" -> "Maithili"; "hi" -> "Hindi"; else -> null },
                    selected = selected == tag,
                    onClick = { selected = tag },
                )
            }
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            PrimaryButton(text = "आगाँ बढ़ू · आगे बढ़ें · Continue", onClick = { onChoose(selected) })
        }
    }
}
