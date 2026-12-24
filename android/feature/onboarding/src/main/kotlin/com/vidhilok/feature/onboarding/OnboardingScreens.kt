package com.vidhilok.feature.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.Aripan
import com.vidhilok.core.designsystem.AripanRule
import com.vidhilok.core.designsystem.ChoiceCard
import com.vidhilok.core.designsystem.OPENING_FULL_SECONDS
import com.vidhilok.core.designsystem.PrimaryButton
import com.vidhilok.core.designsystem.Vidhilok

/** Language tags: Maithili first (PRD principle 1). */
val SupportedLanguages = listOf("mai" to "मैथिली", "hi" to "हिन्दी", "en" to "English")

// ───────────────────────── Welcome: the only screen before the profile ─────────────────────────

/**
 * The first screen (design panditji-v5): who is coming in, a devotee or a Panditji, on top; the aripan
 * draws itself once while the person can already act; then the language and Google sign-in.
 * One email has one role, so the choice is made here, before signing in.
 *
 * @param onLookAround "Look around first", for a Panditji who wants to see the app before joining.
 * @param reduceMotion show the finished picture without movement.
 */
@Composable
fun WelcomeScreen(
    currentTag: String,
    onLanguage: (String) -> Unit,
    initialRole: Role,
    state: SignInUiState,
    onSignIn: (android.content.Context, Role) -> Unit,
    onDone: () -> Unit,
    onLookAround: () -> Unit,
    reduceMotion: Boolean,
) {
    val context = LocalContext.current
    LaunchedEffect(state) { if (state == SignInUiState.Done) onDone() }
    var role by rememberSaveable { mutableStateOf(initialRole) }
    val panditji = role == Role.PANDITJI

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

    Column(
        Modifier.fillMaxSize().floor().safeDrawingPadding().padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RoleSwitch(role) { role = it }
        Aripan(
            t = clock.value,
            flicker = flicker,
            modifier = Modifier.weight(1f).fillMaxWidth(0.72f).padding(vertical = 8.dp),
            description = stringResource(R.string.splash_scene_description),
        )
        Text(stringResource(R.string.brand_name), style = MaterialTheme.typography.displaySmall, color = GoldPale)
        Text(stringResource(R.string.tagline), style = MaterialTheme.typography.bodyMedium, color = CreamText, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        LanguageChips(currentTag, onLanguage)
        Spacer(Modifier.height(14.dp))
        Text(
            JoinTx.greeting(panditji).say(),
            style = MaterialTheme.typography.bodyMedium, color = CreamText, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp).heightIn(min = 44.dp),
        )
        Spacer(Modifier.height(12.dp))
        CreamButton(
            JoinTx.google(panditji).say(), if (panditji) JoinTx.googleSub.say() else null,
            loading = state == SignInUiState.Loading, google = true,
        ) { onSignIn(context, role) }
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
                style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFFC9A8), textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (panditji) {
            Spacer(Modifier.height(8.dp))
            OutlineButton(JoinTx.lookAround.say(), onLookAround)
        }
        Text(
            stringResource(R.string.role_one_per_account),
            style = MaterialTheme.typography.bodySmall, color = CreamText.copy(alpha = .75f), textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

internal val GoldPale = Color(0xFFFCE7B2)
internal val CreamText = Color(0xFFFBEBD0)

/** The deep geru floor of the Panditji design. */
internal fun Modifier.floor() = background(Brush.verticalGradient(0f to Color(0xFF3A140C), .45f to Color(0xFF561C11), 1f to Color(0xFF2A0F0A)))
    .drawBehind {
        drawRect(Brush.radialGradient(listOf(Color(0xFFB5462A), Color.Transparent), Offset(size.width / 2, size.height * .3f), size.width * .9f))
    }

@Composable
private fun RoleSwitch(role: Role, onRole: (Role) -> Unit) {
    val at by animateFloatAsState(if (role == Role.PANDITJI) 1f else 0f, tween(300), label = "role")
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(Color.White.copy(alpha = .08f)).border(1.dp, Color.White.copy(alpha = .13f), CircleShape)
            .drawBehind {
                val pad = 4.dp.toPx(); val w = size.width / 2 - pad; val h = size.height - 2 * pad
                drawRoundRect(
                    Brush.linearGradient(listOf(Color(0xFFF2B45C), Color(0xFFE8742B)), Offset(pad + at * w, 0f), Offset(pad + at * w + w, h)),
                    Offset(pad + at * w, pad), Size(w, h), CornerRadius(h / 2),
                )
            },
    ) {
        for ((r, text) in listOf(Role.DEVOTEE to JoinTx.devotee, Role.PANDITJI to JoinTx.panditji)) {
            val on = r == role
            Box(
                Modifier.weight(1f).heightIn(min = 52.dp).clip(CircleShape).selectable(selected = on, role = SemanticsRole.Tab) { onRole(r) },
                contentAlignment = Alignment.Center,
            ) {
                Text(text.say(), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = if (on) Color(0xFF2A1406) else CreamText)
            }
        }
    }
}

@Composable
internal fun CreamButton(text: String, sub: String? = null, loading: Boolean = false, google: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(RoundedCornerShape(16.dp)).background(CreamText).clickable(enabled = !loading, onClick = onClick).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(24.dp), color = Color(0xFF9E3B24), strokeWidth = 2.5.dp)
        } else {
            if (google) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                    Text("G", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color(0xFF4285F4))
                }
                Spacer(Modifier.width(10.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF5A1E12), textAlign = TextAlign.Center)
                if (sub != null) Text(sub, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF5A1E12).copy(alpha = .85f))
            }
        }
    }
}

@Composable
internal fun OutlineButton(text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(shape).border(1.5.dp, Color.White.copy(alpha = .27f), shape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = CreamText) }
}

/** मैथिली · हिन्दी · English, each in its own script so anyone can find theirs. */
@Composable
private fun LanguageChips(currentTag: String, onLanguage: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SupportedLanguages.forEach { (tag, label) ->
            val on = tag == currentTag
            Box(
                Modifier.heightIn(min = 44.dp).clip(CircleShape).background(if (on) CreamText else Color.White.copy(alpha = .08f))
                    .selectable(selected = on, role = SemanticsRole.RadioButton, onClick = { onLanguage(tag) }).padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = if (on) Color(0xFF5A1E12) else CreamText) }
        }
    }
}

// ───────────────────────── one email, one role ─────────────────────────

/** The email already belongs to the other role: say so, and offer the two ways on. */
@Composable
fun OtherRoleScreen(account: Account, onOpenAccount: () -> Unit, onOtherEmail: () -> Unit) {
    val panditji = account.asRole == Role.PANDITJI
    Column(
        Modifier.fillMaxSize().floor().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Aripan(t = OPENING_FULL_SECONDS, modifier = Modifier.padding(top = 20.dp).size(150.dp))
        Text(JoinTx.already(panditji).say(), style = MaterialTheme.typography.headlineSmall, color = GoldPale, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
        account.email?.let { Text(it, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CreamText, modifier = Modifier.padding(top = 6.dp)) }
        Text(JoinTx.oneRole(panditji).say(), fontSize = 15.sp, lineHeight = 23.sp, color = CreamText, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 18.dp))
        CreamButton(JoinTx.openAs(panditji).say(), onClick = onOpenAccount)
        Spacer(Modifier.height(10.dp))
        OutlineButton(JoinTx.otherEmail.say(), onOtherEmail)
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
