package com.vidhilok.feature.onboarding

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** NEW: first login, the account is made from this sheet. MISSING: a later login, only what is still empty. */
enum class BasicsMode { NEW, MISSING }

sealed interface BasicsUiState {
    data object Idle : BasicsUiState
    data object Saving : BasicsUiState
    data object Saved : BasicsUiState
    data class Error(val result: SaveResult) : BasicsUiState
}

private val Ink = Color(0xFF1C1A26)
private val Ink2 = Color(0xFF6B6577)
private val Gold = Color(0xFFC79A45)
private val Gold2 = Color(0xFF9A6B1F)
private val Line = Color(0xFFE8DFCE)
private val Field = Color(0xFFFBF8F2)

private class Tx(private val lang: String) {
    fun t(mai: String, hi: String, en: String) = when (lang) { "mai" -> mai; "hi" -> hi; else -> en }
}

/**
 * The pop-up over Home after login (design: onboarding-v1). Step 1 asks for the name (filled from the
 * Google account) and a mobile number; step 2 for the city, by the phone's approximate location or
 * from the list. Every step has "Later". On a first login, Save or Later on step 1 makes the account,
 * after the short notice shown there.
 */
@Composable
fun BasicsSheet(
    mode: BasicsMode,
    suggestedName: String?,
    account: Account?,
    cities: CitiesUiState,
    state: BasicsUiState,
    /** Times "Later" may still be pressed before the app stops asking; shown as "Later (2 of 3)". */
    laterCount: Int,
    onLoadCities: () -> Unit,
    onStart: (name: String?, phone: String?, reminders: Boolean) -> Unit,
    onSave: (name: String?, phone: String?, cityId: String?) -> Unit,
    onConsumed: () -> Unit,
    onClose: (completed: Boolean) -> Unit,
) {
    val lang = LocalConfiguration.current.locales[0].language.let { if (it == "hi" || it == "mai") it else "en" }
    val x = remember(lang) { Tx(lang) }
    val needAbout = mode == BasicsMode.NEW || account?.name.isNullOrBlank() || account?.phone.isNullOrBlank()
    val needCity = mode == BasicsMode.NEW || account?.cityId.isNullOrBlank()
    var step by rememberSaveable { mutableStateOf(if (needAbout) 1 else 2) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { onLoadCities(); delay(700); shown = true }

    var name by rememberSaveable { mutableStateOf(account?.name?.ifBlank { null } ?: suggestedName.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(account?.phone.orEmpty()) }
    var reminders by rememberSaveable { mutableStateOf(false) }
    var tried by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var cityId by rememberSaveable { mutableStateOf<String?>(null) }
    var locating by remember { mutableStateOf(false) }
    var locNote by remember { mutableStateOf<String?>(null) }
    // Step 1 on a first login: the account does not exist yet, so Back does nothing until a choice.
    var pendingStep by remember { mutableStateOf(0) }

    fun next() { if (step == 1 && needCity) step = 2 else onClose(true) }
    LaunchedEffect(state) {
        if (state == BasicsUiState.Saved) {
            onConsumed()
            when (pendingStep) { 1 -> next(); 3 -> step = 2; 2 -> onClose(true) }
            pendingStep = 0
        }
    }
    BackHandler(enabled = true) {
        when {
            picking -> picking = false
            step == 1 && mode == BasicsMode.NEW -> {}
            step == 1 && needCity -> step = 2
            else -> onClose(false)
        }
    }

    val ctx = LocalContext.current
    val list = (cities as? CitiesUiState.Ready)?.cities.orEmpty()
    fun useCity(id: String) { cityId = id; pendingStep = 2; onSave(null, null, id) }
    fun locate() {
        locating = true; locNote = null
        findLocation(ctx) { loc ->
            locating = false
            val id = loc?.let { CityLocator.nearest(it.latitude, it.longitude) }
            if (id == null) locNote = x.t("लोकेशन नहि भेटल। सूचीसँ चुनू।", "लोकेशन नहीं मिली। सूची से चुनें।", "Could not find your location. Please choose from the list.")
            else useCity(id)
        }
    }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) locate() else { locNote = x.t("ठीक अछि, सूचीसँ चुनू।", "कोई बात नहीं, सूची से चुनें।", "No problem, choose from the list."); picking = true }
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(shown, enter = fadeIn(tween(300))) {
            Box(Modifier.fillMaxSize().background(Color(0x661C1A26)).clickable(remember { MutableInteractionSource() }, null) {})
        }
        AnimatedVisibility(shown, Modifier.align(Alignment.BottomCenter), enter = slideInVertically(tween(450)) { it }) {
            val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Column(
                Modifier.fillMaxWidth().shadow(20.dp, shape).clip(shape).background(Color.White)
                    .windowInsetsPadding(WindowInsets.navigationBars).windowInsetsPadding(WindowInsets.ime)
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 20.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).clip(CircleShape).background(Color(0xFFE4DCCD)))
                Spacer(Modifier.height(14.dp))
                val saving = state == BasicsUiState.Saving
                val error = (state as? BasicsUiState.Error)?.result
                if (step == 1) {
                    Steps(1, if (needCity) 2 else 1, x.t("अहाँक विषयमे", "आपके बारे में", "About you"))
                    Title(if (mode == BasicsMode.MISSING && !account?.name.isNullOrBlank()) x.t("फेर स्वागत, ${account?.name} जी", "फिर से स्वागत, ${account?.name} जी", "Welcome back, ${account?.name} ji") else x.t("प्रणाम! 🙏", "प्रणाम! 🙏", "Pranam! 🙏"))
                    Sub(x.t("दू टा छोट बात — दुनू जरूरी नहि।", "दो छोटी बातें — दोनों ज़रूरी नहीं।", "Two small things. Both optional."))
                    val nameOk = name.trim().length in 2..60
                    val phoneOk = phone.isBlank() || cleanPhone(phone) != null
                    Input(name, { name = it }, x.t("अहाँक नाम", "आपका नाम", "Your name"), KeyboardType.Text,
                        note = if (!suggestedName.isNullOrBlank() && name == suggestedName) "✓ " + x.t("Google खातासँ लेल · बदलि सकैत छी", "आपके Google खाते से लिया · बदल सकते हैं", "Taken from your Google account · you can edit it") else null,
                        error = if (tried && name.isNotBlank() && !nameOk) x.t("नाम 2 सँ 60 अक्षरक हो", "नाम 2 से 60 अक्षर का हो", "Name should be 2 to 60 letters") else null)
                    Input(phone, { phone = it.filter { c -> c.isDigit() }.take(12) }, x.t("मोबाइल नंबर", "मोबाइल नंबर", "Mobile number"), KeyboardType.Phone, prefix = "+91 ",
                        note = x.t("जाहिसँ बुकिंग पर पंडित जी फोन कऽ सकथि", "ताकि बुकिंग पर पंडित जी आपको कॉल कर सकें", "So Panditji can call you about a booking"),
                        error = if (tried && !phoneOk) x.t("10 अंकक सही नंबर लिखू", "10 अंकों का सही नंबर लिखें", "Enter a valid 10-digit number") else if (error is SaveResult.Rejected && error.code == "invalid_phone") x.t("नंबर सही नहि अछि", "नंबर सही नहीं है", "This number is not valid") else null)
                    if (mode == BasicsMode.NEW) {
                        // The notice comes before the account is made (DPDP); reminders are opt-in.
                        Text(
                            x.t("हम केवल जरूरी जानकारी रखैत छी: नाम, ईमेल, शहर आ (देलापर) मोबाइल। नंबर एन्क्रिप्टेड रहैत अछि, ककरोसँ साझा नहि।",
                                "हम सिर्फ़ ज़रूरी जानकारी रखते हैं: नाम, ईमेल, शहर और (देने पर) मोबाइल। नंबर एन्क्रिप्टेड रहता है, किसी से साझा नहीं।",
                                "We keep only what we need: your name, email, city and (if given) mobile. The number is stored encrypted and never shared."),
                            fontSize = 11.sp, lineHeight = 16.sp, color = Ink2, modifier = Modifier.padding(top = 10.dp),
                        )
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { reminders = !reminders }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(reminders, null)
                            Text(x.t("पाबनि आ व्रतक याद दिआउ", "पर्व और व्रत की याद दिलाएँ", "Remind me of festivals and vrat"), fontSize = 13.sp, color = Ink)
                        }
                    } else {
                        Text("🔒 " + x.t("नंबर एन्क्रिप्टेड रहैत अछि आ ककरोसँ साझा नहि होइत अछि।", "नंबर एन्क्रिप्टेड रहता है और किसी से साझा नहीं होता।", "Your number is stored encrypted and never shared."), fontSize = 11.sp, lineHeight = 16.sp, color = Ink2, modifier = Modifier.padding(top = 10.dp))
                    }
                    if (error != null && !(error is SaveResult.Rejected && error.code == "invalid_phone")) ErrorLine(error, x)
                    Buttons(
                        later = laterText(x, mode, laterCount), save = x.t("सहेजू", "सहेजें", "Save"), saving = saving,
                        onLater = {
                            if (mode == BasicsMode.NEW) { pendingStep = 3; onStart(null, null, reminders) } else if (needCity) step = 2 else onClose(false)
                        },
                        onSave = {
                            tried = true
                            if (nameOk && phoneOk) {
                                val ph = cleanPhone(phone)
                                pendingStep = 1
                                if (mode == BasicsMode.NEW) onStart(name.trim(), ph, reminders)
                                else onSave(name.trim().takeIf { it != account?.name }, ph?.takeIf { it != account?.phone }, null)
                            }
                        },
                    )
                } else {
                    Steps(if (needAbout) 2 else 1, if (needAbout) 2 else 1, x.t("अहाँक शहर", "आपका शहर", "Your city"))
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📍", fontSize = 40.sp, modifier = Modifier.padding(top = 4.dp))
                        Title(x.t("अहाँ कतय छी?", "आप कहाँ हैं?", "Where are you?"), center = true)
                        Sub(x.t("पंचांगक सही समय आ लगक पंडित जी लेल", "पंचांग के सही समय और पास के पंडित जी के लिए", "For correct Panchang times and nearby Panditji"), center = true)
                    }
                    Option(
                        x.t("हमर लोकेशन लिअ", "मेरी लोकेशन लें", "Use my location"),
                        if (locating) x.t("खोजि रहल छी…", "ढूँढ रहे हैं…", "Finding…") else x.t("केवल अनुमानित · खाली शहर राखल जाइत अछि", "केवल अनुमानित · सिर्फ़ शहर सहेजा जाता है", "Approximate only · we save just the city"),
                        main = true,
                    ) {
                        if (locating || saving) return@Option
                        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) locate()
                        else askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                    Option(x.t("अपने चुनू", "खुद चुनें", "Choose manually"), x.t("बिहार, दिल्ली-NCR वा आन शहर", "बिहार, दिल्ली-NCR या अन्य शहर", "Bihar, Delhi NCR or another city"), main = false) { if (!saving) picking = true }
                    locNote?.let { Text(it, fontSize = 12.sp, color = Gold2, modifier = Modifier.padding(top = 8.dp)) }
                    if (error != null) ErrorLine(error, x)
                    Text(
                        laterText(x, mode, laterCount), fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = Ink2, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).clickable { onClose(false) }.padding(12.dp),
                    )
                }
            }
        }
        if (picking && list.isNotEmpty()) CityPicker(list, onPick = { picking = false; useCity(it.id) }, onDismiss = { picking = false })
    }
}

private fun laterText(x: Tx, mode: BasicsMode, count: Int): String {
    val base = x.t("बादमे", "बाद में", "Later")
    return if (mode == BasicsMode.MISSING && count in 1..3) "$base ($count/3)" else base
}

@Composable
private fun Steps(at: Int, of: Int, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(of) { Box(Modifier.padding(end = 4.dp).width(18.dp).height(4.dp).clip(CircleShape).background(if (it < at) Gold else Color(0xFFEDE3CF))) }
        Text(" $at / $of · ${label.uppercase()}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Gold2, letterSpacing = 1.sp)
    }
}

@Composable
private fun Title(text: String, center: Boolean = false) =
    Text(text, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = if (center) TextAlign.Center else TextAlign.Start, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))

@Composable
private fun Sub(text: String, center: Boolean = false) =
    Text(text, fontSize = 13.sp, color = Ink2, fontWeight = FontWeight.SemiBold, textAlign = if (center) TextAlign.Center else TextAlign.Start, modifier = Modifier.padding(bottom = 6.dp))

@Composable
private fun Input(value: String, onChange: (String) -> Unit, label: String, type: KeyboardType, prefix: String? = null, note: String? = null, error: String? = null) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true, isError = error != null,
        prefix = prefix?.let { { Text(it) } },
        supportingText = (error ?: note)?.let { { Text(it, color = if (error != null) Color(0xFFB0402F) else if (it.startsWith("✓")) Color(0xFF2F7D4F) else Ink2) } },
        keyboardOptions = KeyboardOptions(keyboardType = type),
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
    )
}

@Composable
private fun Buttons(later: String, save: String, saving: Boolean, onLater: () -> Unit, onSave: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier.heightIn(min = 50.dp).clip(RoundedCornerShape(15.dp)).border(1.dp, Color(0xFFE6DDCC), RoundedCornerShape(15.dp)).clickable(enabled = !saving, onClick = onLater).padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) { Text(later, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Ink2) }
        Box(
            Modifier.weight(1f).heightIn(min = 50.dp).clip(RoundedCornerShape(15.dp)).background(Ink).clickable(enabled = !saving, onClick = onSave),
            contentAlignment = Alignment.Center,
        ) { Text(if (saving) "…" else save, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) }
    }
}

@Composable
private fun Option(title: String, sub: String, main: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(shape).background(if (main) Ink else Color.White)
            .then(if (main) Modifier else Modifier.border(1.dp, Line, shape)).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(if (main) Color(0x1FFFFFFF) else Color(0xFFF6F2EB)), contentAlignment = Alignment.Center) {
            Text(if (main) "◎" else "🗺", fontSize = 18.sp, color = if (main) Color(0xFFF2C14E) else Gold2)
        }
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = if (main) Color.White else Ink)
            Text(sub, fontSize = 11.5.sp, color = if (main) Color.White.copy(alpha = .7f) else Ink2)
        }
    }
}

@Composable
private fun ErrorLine(error: SaveResult, x: Tx) {
    val text = when (error) {
        SaveResult.NoNetwork -> x.t("इंटरनेट नहि अछि। फेर कोशिश करू।", "इंटरनेट नहीं है। फिर कोशिश करें।", "No internet. Please try again.")
        else -> x.t("सहेजल नहि भेल। फेर कोशिश करू।", "सहेजा नहीं जा सका। फिर कोशिश करें।", "Could not save. Please try again.")
    }
    Text(text, fontSize = 12.sp, color = Color(0xFFB0402F), modifier = Modifier.padding(top = 8.dp))
}

/** Approximate location, once: a recent known fix if there is one, otherwise one fresh reading (up to 12 s). */
@SuppressLint("MissingPermission")
internal fun findLocation(ctx: Context, onResult: (Location?) -> Unit) {
    val lm = ctx.getSystemService(LocationManager::class.java) ?: return onResult(null)
    var done = false
    val main = Handler(Looper.getMainLooper())
    fun finish(l: Location?) { if (!done) { done = true; onResult(l) } }
    val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    val recent = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
    if (recent != null && System.currentTimeMillis() - recent.time < 6 * 3600_000L) return finish(recent)
    val provider = providers.firstOrNull { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) } ?: return finish(recent)
    main.postDelayed({ finish(recent) }, 12_000)
    runCatching {
        if (Build.VERSION.SDK_INT >= 30) {
            lm.getCurrentLocation(provider, null, ctx.mainExecutor) { main.post { finish(it ?: recent) } }
        } else {
            @Suppress("DEPRECATION")
            lm.requestSingleUpdate(provider, object : LocationListener {
                override fun onLocationChanged(location: Location) { finish(location) }
                @Deprecated("old API") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
                override fun onProviderEnabled(p: String) {}
                override fun onProviderDisabled(p: String) { finish(recent) }
            }, Looper.getMainLooper())
        }
    }.onFailure { finish(recent) }
}

/** The nearest city we serve (district HQ points); farther than 80 km from all of them is "other". */
internal object CityLocator {
    private val SPOTS = mapOf(
        "patna" to (25.594 to 85.137), "darbhanga" to (26.152 to 85.897), "madhubani" to (26.353 to 86.072), "muzaffarpur" to (26.120 to 85.364),
        "sitamarhi" to (26.593 to 85.490), "samastipur" to (25.863 to 85.781), "begusarai" to (25.418 to 86.134), "saharsa" to (25.880 to 86.597),
        "supaul" to (26.123 to 86.605), "madhepura" to (25.921 to 86.792), "purnia" to (25.778 to 87.475), "katihar" to (25.539 to 87.584),
        "araria" to (26.148 to 87.457), "kishanganj" to (26.098 to 87.945), "sheohar" to (26.512 to 85.294), "vaishali" to (25.686 to 85.221),
        "khagaria" to (25.502 to 86.467), "bhagalpur" to (25.244 to 86.972), "munger" to (25.375 to 86.473), "lakhisarai" to (25.157 to 86.095),
        "sheikhpura" to (25.140 to 85.853), "jamui" to (24.926 to 86.224), "banka" to (24.888 to 86.925), "gaya" to (24.796 to 85.008),
        "nalanda" to (25.197 to 85.523), "nawada" to (24.886 to 85.543), "jehanabad" to (25.213 to 84.986), "arwal" to (25.254 to 84.680),
        "aurangabad" to (24.752 to 84.374), "rohtas" to (24.953 to 84.011), "kaimur" to (25.040 to 83.607), "buxar" to (25.565 to 83.978),
        "bhojpur" to (25.556 to 84.663), "saran" to (25.780 to 84.728), "siwan" to (26.220 to 84.356), "gopalganj" to (26.468 to 84.443),
        "east_champaran" to (26.648 to 84.917), "west_champaran" to (26.802 to 84.503),
        "delhi" to (28.614 to 77.209), "noida" to (28.535 to 77.391), "greater_noida" to (28.474 to 77.504), "ghaziabad" to (28.669 to 77.454),
        "gurugram" to (28.459 to 77.027), "faridabad" to (28.408 to 77.318),
    )

    fun nearest(lat: Double, lon: Double): String {
        val (id, km) = SPOTS.map { (id, p) -> id to distanceKm(lat, lon, p.first, p.second) }.minBy { it.second }
        return if (km <= 80) id else "other"
    }

    private fun distanceKm(a1: Double, o1: Double, a2: Double, o2: Double): Double {
        val r = Math.PI / 180
        val h = sin((a2 - a1) * r / 2).pow(2) + cos(a1 * r) * cos(a2 * r) * sin((o2 - o1) * r / 2).pow(2)
        return 2 * 6371 * asin(sqrt(h))
    }
}
