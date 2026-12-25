package com.vidhilok.feature.onboarding

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/*
 * Joining as a Panditji (design panditji-v5): three short steps with big buttons.
 * Papers are not photographed yet: there is no safe place on the server to keep them, so step 1
 * only says which one to keep ready for the call. The photo stays on the phone for the same reason.
 */

/** A line in Maithili, Hindi and English side by side, so a reviewer sees them together. */
internal class Say(val mai: String, val hi: String, val en: String) {
    @Composable
    fun say(): String = when (LocalConfiguration.current.locales[0].language) {
        "mai" -> mai
        "hi" -> hi
        else -> en
    }
}

internal object JoinTx {
    val devotee = Say("🙏 भक्त", "🙏 भक्त", "🙏 Devotee")
    val panditji = Say("🕉 पंडित जी", "🕉 पंडित जी", "🕉 Panditji")
    fun greeting(p: Boolean) = if (p) {
        Say("पंडित जी, प्रणाम। Vidhilok सँ जुड़ि अपन शहरक परिवारक पूजा कराउ।", "पंडित जी, प्रणाम। Vidhilok से जुड़कर अपने शहर के परिवारों की पूजा कराएँ।", "Pranam, Panditji. Join Vidhilok and perform pujas for families in your city.")
    } else {
        Say("पूजा, पंचांग आ किताब, एक्के ठाम।", "पूजा, पंचांग और किताब, एक जगह।", "Puja, Panchang and Books in one place.")
    }
    fun google(p: Boolean) = if (p) Say("Google सँ जुड़ू", "Google से जुड़ें", "Join with Google") else Say("Google सँ शुरू करू", "Google से शुरू करें", "Continue with Google")
    val googleSub = Say("3 छोट डेग · 5 मिनट", "3 छोटे क़दम · 5 मिनट", "3 short steps · 5 minutes")
    val lookAround = Say("पहिने ऐप देखू", "पहले ऐप देखें", "Look around first")

    fun already(p: Boolean) = if (p) {
        Say("ई ईमेल पहिनेसँ पंडित जीक खाता अछि", "यह ईमेल पहले से पंडित जी का खाता है", "This email is already a Panditji account")
    } else {
        Say("ई ईमेल पहिनेसँ भक्तक खाता अछि", "यह ईमेल पहले से भक्त का खाता है", "This email is already a Devotee account")
    }
    fun oneRole(p: Boolean) = if (p) {
        Say("एक ईमेलसँ एक्के भूमिका भऽ सकैत अछि। भक्त बनबाक लेल दोसर Google ईमेलसँ आउ।", "एक ईमेल से एक ही भूमिका हो सकती है। भक्त के रूप में आने के लिए दूसरे Google ईमेल से आएँ।", "One email can have only one role. To come in as a Devotee, use another Google email.")
    } else {
        Say("एक ईमेलसँ एक्के भूमिका भऽ सकैत अछि। पंडित जीक रूपमे जुड़बाक लेल दोसर Google ईमेलसँ आउ।", "एक ईमेल से एक ही भूमिका हो सकती है। पंडित जी के रूप में जुड़ने के लिए दूसरे Google ईमेल से आएँ।", "One email can have only one role. To join as a Panditji, use another Google email.")
    }
    fun openAs(p: Boolean) = if (p) Say("पंडित जीक खाता खोलू", "पंडित जी का खाता खोलें", "Open my Panditji account") else Say("भक्तक खाता खोलू", "भक्त का खाता खोलें", "Open my Devotee account")
    val otherEmail = Say("दोसर ईमेलसँ आउ", "दूसरे ईमेल से आएँ", "Use another email")

    val step = listOf(Say("डेग 1 / 3", "क़दम 1 / 3", "Step 1 of 3"), Say("डेग 2 / 3", "क़दम 2 / 3", "Step 2 of 3"), Say("डेग 3 / 3", "क़दम 3 / 3", "Step 3 of 3"))
    val next = Say("आगाँ →", "आगे →", "Next →")
    val back = Say("पाछाँ", "पीछे", "Back")

    val idTitle = Say("अहाँक परिचय", "आपका परिचय", "About you")
    val idSub = Say("नाम आ जन्मक साल ओहिना लिखू जेना पहचान पत्रमे अछि।", "नाम और जन्म का साल वैसे ही लिखें जैसे पहचान पत्र में है।", "Write your name and year of birth as they are on your ID.")
    val idWhich = Say("कोन पहचान पत्र तैयार रखब?", "कौन-सा पहचान पत्र तैयार रखेंगे?", "Which ID will you keep ready?")
    val idNote = Say("🔒 एखन कोनो पहचान पत्रक फोटो नहि लेल जाइत अछि। जाँचक कॉलपर हमर पंडित जी एकरा देखबाक लेल कहताह।", "🔒 अभी पहचान पत्र की कोई फ़ोटो नहीं ली जाती। जाँच की कॉल पर हमारे पंडित जी इसे दिखाने को कहेंगे।", "🔒 No photo of your ID is taken now. On the review call, our Panditji will ask to see it.")
    val docs = listOf(Say("आधार", "आधार", "Aadhaar"), Say("PAN", "PAN", "PAN"), Say("वोटर ID", "वोटर ID", "Voter ID"), Say("ड्राइविंग लाइसेंस", "ड्राइविंग लाइसेंस", "Driving licence"))

    val photoTitle = Say("अपन एक फोटो", "अपनी एक फ़ोटो", "A photo of you")
    val photoSub = Say("ई अहाँक प्रोफाइलमे देखाएत।", "यह आपकी प्रोफ़ाइल में दिखेगी।", "It shows on your profile.")
    val photoTake = Say("फोटो चुनू", "फ़ोटो चुनें", "Choose a photo")
    val photoAgain = Say("↺ दोसर चुनू", "↺ दूसरी चुनें", "↺ Choose another")
    val photoLater = Say("बादमे", "बाद में", "Later")
    val photoNote = Say("तिलक, पाग, गमछा: सब ठीक। फोटो एखन अहींक फोनमे रहैत अछि।", "तिलक, पगड़ी, गमछा: सब ठीक है। फ़ोटो अभी आपके फ़ोन में ही रहती है।", "Tilak, pagdi, gamchha: all fine. For now the photo stays on your phone.")
    val tips = listOf("💡" to Say("रोशनीमे", "रोशनी में", "Good light"), "🙂" to Say("मुँह सामने", "चेहरा सामने", "Face forward"), "🕶" to Say("कारी चश्मा नहि", "काला चश्मा नहीं", "No dark glasses"))

    val phoneTitle = Say("अहाँक फोन नम्बर", "आपका फ़ोन नंबर", "Your phone number")
    val phoneSub = Say("हमर जानकार पंडित जी एहि नम्बरपर कॉल करताह।", "हमारे जानकार पंडित जी इसी नंबर पर कॉल करेंगे।", "Our senior Panditji will call you on this number.")
    val afterTitle = Say("पठेलाक बाद की हेत?", "भेजने के बाद क्या होगा?", "What happens after you send?")
    val after = Say(
        "① हमर टीम अहाँक जानकारी देखत\n② एक जानकार पंडित जी 10 मिनट गप करताह\n③ सब ठीक तँ अहाँ जुड़ि गेलहुँ",
        "① हमारी टीम आपकी जानकारी देखेगी\n② एक जानकार पंडित जी 10 मिनट बात करेंगे\n③ सब ठीक तो आप जुड़ गए",
        "① Our team checks your details\n② A senior Panditji talks with you for 10 minutes\n③ If all is well, you are in",
    )
    val send = Say("सहमत छी · जाँच लेल पठाउ", "सहमत हूँ · जाँच के लिए भेजें", "I agree · Send for review")
}

private val Page = Color(0xFFFBF3E4)
private val Ink = Color(0xFF2A1A12)
private val Soft = Color(0xFF6B5E55)
private val Muted = Color(0xFF8A7462)
private val Edge = Color(0xFFEADBC2)
private val Maroon = Color(0xFF9E3B24)
private val Orange = Color(0xFFE8742B)

/** The Panditji's own photo: one small file on this phone. */
object PanditjiPhoto {
    private fun file(ctx: Context) = File(ctx.filesDir, "panditji/photo.jpg")

    fun load(ctx: Context): Bitmap? = file(ctx).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    fun delete(ctx: Context) { file(ctx).delete() }

    /** Copies the chosen picture, made small. False when it could not be read. */
    fun save(ctx: Context, uri: Uri): Boolean = runCatching {
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, size) }
        var sample = 1
        while (minOf(size.outWidth, size.outHeight) / (sample * 2) >= 480) sample *= 2
        val turn = ctx.contentResolver.openInputStream(uri)!!.use {
            when (android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) { 3 -> 180f; 6 -> 90f; 8 -> 270f; else -> 0f }
        }
        val raw = ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }!!
        val side = minOf(raw.width, raw.height)
        val square = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side, android.graphics.Matrix().apply { postRotate(turn) }, true)
        file(ctx).apply { parentFile!!.mkdirs() }.outputStream().use { square.compress(Bitmap.CompressFormat.JPEG, 88, it) }
    }.getOrDefault(false)
}

/**
 * The three steps. [onSend] registers the Panditji (role, consent and these details); the account
 * then waits for the team ("pending"). [onLeave]: Back on the first step.
 */
@Composable
fun PanditjiJoinScreen(
    suggestedName: String?,
    email: String?,
    cities: CitiesUiState,
    save: SaveUiState,
    onLoadCities: () -> Unit,
    onSend: (ProfileInput, ConsentChoices) -> Unit,
    onSaved: () -> Unit,
    onLeave: () -> Unit,
    initialStep: Int = 0,
) {
    LaunchedEffect(Unit) { onLoadCities() }
    LaunchedEffect(save) { if (save == SaveUiState.Saved) onSaved() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by rememberSaveable { mutableIntStateOf(initialStep) }
    var name by rememberSaveable { mutableStateOf(suggestedName.orEmpty()) }
    var birthYear by rememberSaveable { mutableStateOf("") }
    var doc by rememberSaveable { mutableIntStateOf(0) }
    var phone by rememberSaveable { mutableStateOf("") }
    var cityId by rememberSaveable { mutableStateOf<String?>(null) }
    var pickingCity by rememberSaveable { mutableStateOf(false) }
    var tried by rememberSaveable { mutableStateOf(false) }
    var reminders by rememberSaveable { mutableStateOf(true) }
    var analytics by rememberSaveable { mutableStateOf(false) }
    var photoVersion by rememberSaveable { mutableIntStateOf(0) }
    val photo by produceState<ImageBitmap?>(null, photoVersion) {
        value = withContext(Dispatchers.IO) { PanditjiPhoto.load(context) }?.asImageBitmap()
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { if (withContext(Dispatchers.IO) { PanditjiPhoto.save(context, uri) }) photoVersion++ }
    }

    val nameOk = name.trim().length in 2..60
    val year = birthYear.toIntOrNull()
    val yearOk = year != null && year in 1920..(thisYear - 10)
    val adult = yearOk && thisYear - year!! > 18
    val phoneOk = cleanPhone(phone) != null
    val city = (cities as? CitiesUiState.Ready)?.cities?.firstOrNull { it.id == cityId }

    fun back() { tried = false; if (step > 0) step-- else onLeave() }
    BackHandler { back() }

    Column(Modifier.fillMaxSize().background(Page).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "←  " + JoinTx.back.say(), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink,
                modifier = Modifier.clip(CircleShape).clickable { back() }.padding(horizontal = 12.dp, vertical = 12.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(JoinTx.step[step].say(), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Muted, modifier = Modifier.padding(end = 10.dp))
        }
        Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(if (it <= step) Orange else Edge)) }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (step) {
                0 -> {
                    Head(JoinTx.idTitle.say(), JoinTx.idSub.say())
                    WhiteCard {
                        Field(name, { name = it.take(60) }, R.string.profile_name, tried && !nameOk, R.string.profile_name_error,
                            KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next))
                        Field(birthYear, { birthYear = it.filter(Char::isDigit).take(4) }, R.string.profile_birth_year,
                            tried && !adult, if (yearOk) R.string.age_panditji_adult else R.string.profile_birth_year_error,
                            KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done))
                    }
                    Small(JoinTx.idWhich.say())
                    BigChips(JoinTx.docs.map { it.say() }, doc) { doc = it }
                    SoftNote(JoinTx.idNote.say())
                }
                1 -> {
                    Head(JoinTx.photoTitle.say(), JoinTx.photoSub.say())
                    Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                        val shot = photo
                        Box(
                            Modifier.size(170.dp).clip(CircleShape).background(Color(0xFFE9DCC6)).border(4.dp, if (shot != null) Color(0xFF3FA56C) else Edge, CircleShape)
                                .clickable { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (shot != null) Image(shot, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            else Text("📷", fontSize = 52.sp)
                        }
                    }
                    PlainButton((if (photo == null) JoinTx.photoTake else JoinTx.photoAgain).say()) { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        JoinTx.tips.forEach { (icon, text) ->
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, Edge, RoundedCornerShape(12.dp)).padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(icon, fontSize = 18.sp)
                                Text(text.say(), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center)
                            }
                        }
                    }
                    SoftNote(JoinTx.photoNote.say())
                }
                else -> {
                    Head(JoinTx.phoneTitle.say(), JoinTx.phoneSub.say())
                    WhiteCard {
                        Field(phone, { phone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16) }, R.string.profile_phone,
                            tried && !phoneOk, R.string.profile_phone_error, KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done), prefix = "+91 ")
                        Label(stringResource(R.string.profile_city))
                        when (cities) {
                            CitiesUiState.Loading -> Text(stringResource(R.string.loading), color = Muted)
                            CitiesUiState.Error -> {
                                ErrorText(stringResource(R.string.profile_cities_error))
                                PlainButton(stringResource(R.string.retry), onLoadCities)
                            }
                            is CitiesUiState.Ready -> PickerButton(city?.label() ?: stringResource(R.string.profile_city_choose), city != null) { pickingCity = true }
                        }
                        if (tried && city == null) ErrorText(stringResource(R.string.profile_city_choose))
                    }
                    WhiteCard {
                        Text(JoinTx.afterTitle.say(), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                        Text(JoinTx.after.say(), fontSize = 13.5.sp, lineHeight = 22.sp, color = Soft)
                    }
                    WhiteCard {
                        Text(stringResource(R.string.consent_title), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                        Bullet(stringResource(R.string.consent_account))
                        Bullet(stringResource(R.string.consent_bookings))
                        HorizontalDivider(color = Edge)
                        ConsentLine(stringResource(R.string.consent_reminders), reminders) { reminders = it }
                        ConsentLine(stringResource(R.string.consent_analytics), analytics) { analytics = it }
                        if (email != null) Text(stringResource(R.string.profile_email_line, email), fontSize = 12.sp, color = Muted)
                    }
                    if (save is SaveUiState.Error) {
                        val r = save.result
                        ErrorText(
                            stringResource(
                                when {
                                    r == SaveResult.NoNetwork -> R.string.error_no_network
                                    r is SaveResult.Rejected && r.code == "invalid_phone" -> R.string.profile_phone_error
                                    r is SaveResult.Rejected && r.code == "invalid_name" -> R.string.profile_name_error
                                    r is SaveResult.Rejected && r.code == "invalid_birth_year" -> R.string.profile_birth_year_error
                                    r is SaveResult.Rejected && r.code == "panditji_must_be_adult" -> R.string.age_panditji_adult
                                    else -> R.string.error_generic
                                },
                            ),
                        )
                    }
                }
            }
        }
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp)) {
            val text = if (step == 2) JoinTx.send else if (step == 1 && photo == null) JoinTx.photoLater else JoinTx.next
            MaroonButton(text.say(), loading = save == SaveUiState.Saving) {
                tried = true
                when (step) {
                    0 -> if (nameOk && adult) { tried = false; step = 1 }
                    1 -> { tried = false; step = 2 }
                    else -> if (phoneOk && city != null) {
                        onSend(
                            ProfileInput(name.trim(), city.id, null, cleanPhone(phone)!!, null, year, "", ""),
                            ConsentChoices(reminders, false, analytics, OnboardingViewModel.CONSENT_NOTICE_VERSION, System.currentTimeMillis()),
                        )
                    }
                }
            }
        }
    }
    if (pickingCity && cities is CitiesUiState.Ready) {
        CityPicker(cities.cities, onPick = { cityId = it.id; pickingCity = false }, onDismiss = { pickingCity = false })
    }
}

@Composable
private fun Head(title: String, sub: String) {
    Column {
        Text(title, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        Text(sub, fontSize = 15.sp, lineHeight = 22.sp, color = Soft, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Small(text: String) = Text(text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Muted)

@Composable
private fun WhiteCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Color.White).border(1.dp, Edge, shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content,
    )
}

@Composable
private fun SoftNote(text: String) = Text(
    text, fontSize = 13.sp, lineHeight = 19.sp, color = Soft,
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFF6EEDD)).padding(12.dp),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BigChips(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEachIndexed { i, text ->
            val on = i == selected
            val shape = RoundedCornerShape(14.dp)
            Box(
                Modifier.heightIn(min = 48.dp).clip(shape).background(if (on) Color(0xFFFFF1E4) else Color.White).border(if (on) 2.dp else 1.5.dp, if (on) Orange else Edge, shape)
                    .selectable(on, role = SemanticsRole.RadioButton) { onSelect(i) }.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { Text(text, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = if (on) Maroon else Ink) }
        }
    }
}

@Composable
private fun PlainButton(text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(shape).background(Color.White).border(1.5.dp, Edge, shape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = Ink) }
}

@Composable
private fun MaroonButton(text: String, loading: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(RoundedCornerShape(16.dp)).background(Maroon).clickable(enabled = !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.5.dp)
        else Text(text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}
