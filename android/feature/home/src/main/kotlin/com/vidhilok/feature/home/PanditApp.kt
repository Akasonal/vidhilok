package com.vidhilok.feature.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

/*
 * The Panditji's app (design panditji-v5): big buttons, few taps. Today, Requests, Panchang, Pothi, Me.
 * The server has no bookings, calls, messages or payments yet, so those places say plainly that they
 * are empty. Sample bookings appear only while looking around, and always say that they are samples.
 */

private object PC {
    val page = Color(0xFFFBF3E4); val maroon = Color(0xFF9E3B24); val orange = Color(0xFFE8742B); val ink = Color(0xFF2A1A12)
    val soft = Color(0xFF6B5E55); val muted = Color(0xFF7C6755); val line = Color(0xFFEADBC2); val green = Color(0xFF2E7D4F); val dark = Color(0xFF5A1E12)
}

private object PjTx {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    val tabs = listOf(L("आइ", "आज", "Today"), L("अनुरोध", "अनुरोध", "Requests"), L("पंचांग", "पंचांग", "Panchang"), L("पोथी", "पोथी", "Pothi"), L("हम", "मैं", "Me"))
    fun pranam(name: String?, lang: String) = when (lang) { "en" -> "Pranam, ${name ?: "Panditji"}"; else -> "प्रणाम, ${name?.let { "$it जी" } ?: "पंडित जी"}" }
    val exploring = L("👀 अहाँ ऐप देखि रहल छी। ई नमूना बुकिंग अछि।", "👀 आप ऐप देख रहे हैं। ये नमूना बुकिंग हैं।", "👀 You are looking around. These are sample bookings.")
    val join = L("जुड़ू", "जुड़ें", "Join")
    val sampleHead = L("अहाँ लेल बुकिंग (नमूना)", "आपके लिए बुकिंग (नमूना)", "Bookings for you (sample)")
    val accept = L("स्वीकार", "स्वीकार", "Accept"); val no = L("नहि", "नहीं", "No")
    val openNote = L("पंचांग आ पोथी पूरा खुजल अछि। बुकिंग लेबा लेल जुड़ए पड़त।", "पंचांग और पोथी पूरी खुली हैं। बुकिंग लेने के लिए जुड़ना होगा।", "Panchang and Pothi are fully open. Taking bookings needs you to join.")
    val openNotePending = L("पंचांग आ पोथी पूरा खुजल अछि। जाँच पूरा भेला पर असली बुकिंग एतय आओत।", "पंचांग और पोथी पूरी खुली हैं। जाँच पूरी होने पर असली बुकिंग यहाँ आएँगी।", "Panchang and Pothi are fully open. Real bookings come here once your review is done.")
    val joinHead = L("बुकिंग लेबा लेल जुड़ू", "बुकिंग लेने के लिए जुड़ें", "Join to take bookings")
    val joinBody = L("3 छोट डेग: अहाँक विवरण, फोटो, फोन।", "3 छोटे क़दम: आपका विवरण, फ़ोटो, फ़ोन।", "3 short steps: your details, photo, phone.")
    val joinDo = L("Google सँ जुड़ू", "Google से जुड़ें", "Join with Google"); val notNow = L("अखन नहि", "अभी नहीं", "Not now")

    val review = L("अहाँक जाँच", "आपकी जाँच", "Your review"); val sent = L("पठा देल, धन्यवाद 🙏", "भेज दिया, धन्यवाद 🙏", "Sent, thank you 🙏")
    val reviewSub = L("हमर टीम अहाँसँ फोन पर गप करत। अपन पहचान पत्र तैयार राखू।", "हमारी टीम आपसे फ़ोन पर बात करेगी। अपना पहचान पत्र तैयार रखें।", "Our team will talk with you on the phone. Please keep your ID ready.")
    val steps = listOf(
        L("विवरण पठाओल गेल", "विवरण भेजा", "Details sent") to null,
        L("टीम जाँचि रहल अछि", "टीम जाँच रही है", "Team is checking") to L("नाम, शहर आ फोन", "नाम, शहर और फ़ोन", "Name, city and phone"),
        L("जानकार पंडित जीक कॉल", "जानकार पंडित जी का कॉल", "Call from a senior Panditji") to L("लगभग 10 मिनट · किछु पूजा-विधिक प्रश्न", "लगभग 10 मिनट · कुछ पूजा-विधि के सवाल", "About 10 minutes · a few puja questions"),
        L("अहाँ जुड़ि गेलहुँ", "आप जुड़ गए", "You are in") to L("एतहि बधाई देखाएत", "यहीं बधाई दिखेगी", "You will see a welcome here"),
    )
    val missed = L("कॉल छूटि जाए तँ चिन्ता नहि, हम फेर करब।", "कॉल छूट जाए तो चिंता नहीं, हम दोबारा करेंगे।", "Missed the call? No worry, we will call again.")
    val look = L("👀 ताधरि ऐप देखू", "👀 तब तक ऐप देखें", "👀 Look around meanwhile"); val back = L("← हमर जाँच", "← मेरी जाँच", "← My review")
    val lookingPending = L("👀 ई नमूना बुकिंग अछि, असली नहि।", "👀 ये नमूना बुकिंग हैं, असली नहीं।", "👀 These are sample bookings, not real ones.")

    fun welcome(name: String?, lang: String) = when (lang) { "en" -> "Welcome, ${name ?: "Panditji"}"; else -> "स्वागत ${if (lang == "mai") "अछि" else "है"}, ${name?.let { "पं. $it" } ?: "पंडित"} जी" }
    val inNow = L("अहाँ विधिलोक पर जुड़ि गेलहुँ।", "आप विधिलोक पर जुड़ गए।", "You are now on Vidhilok.")
    val later = L("बुकिंग शुरू होइत काल हम तीन बात पूछब: कोन पूजा करबैत छी, कॉलक समय, आ UPI।", "बुकिंग शुरू होते समय हम तीन बातें पूछेंगे: कौन-सी पूजा कराते हैं, कॉल का समय, और UPI।", "When bookings begin we will ask three things: the pujas you perform, your call hours, and your UPI.")
    val begin = L("शुरू करू", "शुरू करें", "Get started")

    val noPuja = L("अखन कोनो पूजा नहि", "अभी कोई पूजा नहीं", "No pujas yet")
    val noPujaSub = L("बुकिंग अगिला अपडेटमे शुरू होएत। तखन अहाँक पूजा, समय आ रास्ता एतय देखाएत।", "बुकिंग अगले अपडेट में शुरू होगी। तब आपकी पूजा, समय और रास्ता यहाँ दिखेगा।", "Bookings begin in a coming update. Your pujas, times and routes will show here.")
    val req = listOf(L("नव बुकिंग", "नई बुकिंग", "New bookings"), L("कॉल", "कॉल", "Calls"), L("संदेश", "संदेश", "Messages"))
    val reqEmpty = listOf(
        L("अखन कोनो नव बुकिंग नहि", "अभी कोई नई बुकिंग नहीं", "No new bookings yet") to L("टीम अहाँक पूजा आ इलाका देखि कऽ बुकिंग पठाओत।", "टीम आपकी पूजा और इलाक़ा देखकर बुकिंग भेजेगी।", "The team will send bookings that match your pujas and area."),
        L("अखन कोनो कॉल नहि", "अभी कोई कॉल नहीं", "No calls yet") to L("सलाह चाहनिहार परिवार एतय देखाएत।", "सलाह चाहने वाले परिवार यहाँ दिखेंगे।", "Families asking for advice will show here."),
        L("अखन कोनो संदेश नहि", "अभी कोई संदेश नहीं", "No messages yet") to L("भक्तक प्रश्न एतय आओत।", "भक्तों के सवाल यहाँ आएँगे।", "Questions from devotees will come here."),
    )
    val today = L("आजुक पत्रा की कहैत अछि", "आज का पत्रा क्या कहता है", "What today’s patra says"); val thatDay = L("एहि दिनक पत्रा की कहैत अछि", "इस दिन का पत्रा क्या कहता है", "What this day’s patra says")
    val ordinary = L("सामान्य दिन। रोजक पूजा आ छोट शुभ काज कऽ सकैत छी।", "सामान्य दिन। रोज़ की पूजा और छोटे शुभ काम कर सकते हैं।", "An ordinary day. Daily puja and small good work are fine.")
    val good = L("पूजा-पाठ, दान: नीक", "पूजा-पाठ, दान: अच्छा", "Puja and charity: good")
    fun avoid(t: String, lang: String) = when (lang) { "en" -> "avoid Rahu kaal $t"; "mai" -> "राहु काल $t छोड़ि कऽ"; else -> "राहु काल $t छोड़कर" }
    val muhuratYes = L("मुहूर्त अछि", "मुहूर्त है", "muhurat: yes")
    val none = L("विवाह, गृहप्रवेश, मुण्डन: मुहूर्त नहि", "विवाह, गृह प्रवेश, मुंडन: मुहूर्त नहीं", "Weddings, griha pravesh, mundan: no muhurat")
    val nextIs = L("अगिला", "अगला", "next")
    val whats = L("✆ WhatsApp पर पठाउ", "✆ WhatsApp पर भेजें", "✆ Send on WhatsApp"); val remind = L("🔔 मोन पाड़ू", "🔔 याद दिलाएँ", "🔔 Remind me"); val reminded = L("✓ मोन पाड़ब", "✓ याद दिलाएँगे", "✓ Reminder set")
    val coming = L("अबैत पाबनि आ मुहूर्त", "आने वाले पर्व और मुहूर्त", "Coming events and muhurats")
    val cats = listOf(L("सभ", "सब", "All"), L("पाबनि-व्रत", "पर्व-व्रत", "Festivals, vrat"), L("विवाह", "विवाह", "Weddings"), L("गृहप्रवेश, मुण्डन", "गृह प्रवेश, मुंडन", "Griha pravesh, mundan"))
    val nothing = L("एहि मासमे एहन किछु नहि", "इस महीने ऐसा कुछ नहीं", "Nothing of this kind this month")
    val fest = L("पाबनि / व्रत", "पर्व / व्रत", "festival / vrat"); val muhurat = L("मुहूर्त", "मुहूर्त", "muhurat")
    val notice = L("रोज भोरे पंचांगक सूचना", "रोज़ सुबह पंचांग की सूचना", "The panchang every morning"); val noticeSub = L("भोर 6 बजे · पूरा साल", "सुबह 6 बजे · पूरे साल", "At 6 am · all year")
    val calendar = L("📅 पूरा पंचांग", "📅 पूरा पंचांग", "📅 Full panchang"); val toDay = L("← दिनक पत्रा", "← दिन का पत्रा", "← The day’s patra")

    val earn = L("💰 हमर कमाइ", "💰 मेरी कमाई", "💰 My earnings"); val earnNone = L("पहिल पूजाक बाद एतय देखाएत", "पहली पूजा के बाद यहाँ दिखेगी", "Shows here after your first puja")
    val profile = L("हमर प्रोफाइल", "मेरी प्रोफ़ाइल", "My profile"); val work = L("काज", "काम", "Work"); val app = L("ऐप", "ऐप", "App")
    val edit = L("प्रोफाइल बदलू", "प्रोफ़ाइल बदलें", "Update profile"); val pujas = L("पूजा आ भाषा", "पूजाएँ और भाषा", "Pujas and languages"); val hours = L("कॉलक समय", "कॉल का समय", "Call hours")
    val suggest = L("पूजाक दाम सुझाउ", "पूजा का दाम सुझाएँ", "Suggest a puja price"); val reviews = L("हमर समीक्षा", "मेरी समीक्षाएँ", "My reviews")
    val language = L("ऐपक भाषा", "ऐप की भाषा", "App language"); val out = L("साइन आउट", "साइन आउट", "Sign out"); val soon = L("जल्दी", "जल्द", "soon")
    val devotee = L("🙏 भक्त वला ऐप पर जाउ", "🙏 भक्त वाले ऐप पर जाएँ", "🙏 Switch to the devotee app")
}

private class SampleBooking(val puja: Localized, val at: Localized, val rupees: Int)
private val SAMPLES = listOf(
    SampleBooking(Localized("गृह प्रवेश", "गृह प्रवेश", "Griha Pravesh"), Localized("रवि · लहेरियासराय", "रवि · लहेरियासराय", "Sunday · Laheriasarai"), 3100),
    SampleBooking(Localized("सत्यनारायण कथा", "सत्यनारायण कथा", "Satyanarayan Katha"), Localized("बुध भोर · दरभंगा", "बुध सुबह · दरभंगा", "Wednesday morning · Darbhanga"), 2100),
    SampleBooking(Localized("मुण्डन", "मुंडन", "Mundan"), Localized("शुक्र · मधुबनी", "शुक्र · मधुबनी", "Friday · Madhubani"), 1500),
)

/**
 * [user] null: someone looking around before joining; [onJoin] takes them to sign in.
 * [welcomed]: an approved Panditji has seen the welcome; [photo]: their own picture, kept on this phone.
 */
@Composable
fun PanditApp(
    user: HomeUser?,
    library: Load<List<BookSummary>>,
    onLoadLibrary: () -> Unit,
    onOpenBook: (String) -> Unit,
    onOpenMithila: () -> Unit,
    onJoin: () -> Unit,
    onEditProfile: () -> Unit,
    onChangeLanguage: () -> Unit,
    onSignOut: () -> Unit,
    appVersion: String,
    photo: ImageBitmap? = null,
    welcomed: Boolean = true,
    onWelcomed: () -> Unit = {},
    onSwitchRole: () -> Unit = {},
    lastBook: String? = null,
    lastChapterOf: (String) -> Int = { -1 },
    initialTab: Int = 0,
    today: LocalDate = LocalDate.now(),
) {
    val lang = appLanguage()
    val ctx = LocalContext.current
    if (user != null && !user.pendingVerification && !welcomed) {
        Approved(user.name, lang, onWelcomed)
        return
    }
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    var looking by rememberSaveable { mutableStateOf(user == null) }
    var joinSheet by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val soonText = stringResource(R.string.opening_soon_message)
    val soon: () -> Unit = { scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(soonText) } }
    val titles = (library as? Load.Ready)?.value.orEmpty().associate { it.id to it.title }

    LaunchedEffect(Unit) { PanchangAlarms.schedule(ctx) }
    val link = PanchangLink.date.value
    LaunchedEffect(link) { if (link != null) tab = 2 }
    BackHandler(enabled = joinSheet || tab != 0) { if (joinSheet) joinSheet = false else tab = 0 }

    BookOpenerHost(titleOf = { titles[it]?.pick(lang).orEmpty() }, onOpenBook = onOpenBook) { open ->
        Box(Modifier.fillMaxSize().background(PC.page)) {
            LightStatusIcons(tab == 0 || tab == 4)
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = BAR_SPACE)) {
                when (tab) {
                    0 -> when {
                        user == null || (user.pendingVerification && looking) -> Exploring(user, today, lang, onJoin = { joinSheet = true }, onBack = { looking = false }, onAnswer = { if (user == null) joinSheet = true else soon() })
                        user.pendingVerification -> Review(user, lang) { looking = true }
                        else -> TodayTab(user, photo, today, lang) { tab = 2 }
                    }
                    1 -> Requests(lang)
                    2 -> PanditPanchang(today, lang, open, soon)
                    3 -> LibraryTab(library, onLoadLibrary, open, onOpenMithila, lastChapterOf, { lastChapterOf(it) >= 0 || it == lastBook })
                    else -> Me(user, photo, lang, soon, { joinSheet = true }, onEditProfile, onChangeLanguage, onSignOut, onSwitchRole, appVersion)
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = BAR_SPACE))
            FloatingBar(listOf(LineIcon.HOME, LineIcon.BOOKINGS, LineIcon.CALENDAR, LineIcon.BOOK, LineIcon.PROFILE).mapIndexed { i, icon -> icon to PjTx.tabs[i].pick(lang) }, tab, Modifier.align(Alignment.BottomCenter)) { tab = it }
            if (joinSheet) JoinSheet(lang, onJoin) { joinSheet = false }
        }
    }
}

// ───────────────────────── small parts ─────────────────────────

private fun Modifier.sheet(radius: Int = 18): Modifier = RoundedCornerShape(radius.dp).let { fillMaxWidth().clip(it).background(Color.White).border(1.dp, PC.line, it) }

@Composable
private fun Big(text: String, modifier: Modifier = Modifier, light: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.fillMaxWidth().heightIn(min = 54.dp).clip(shape).background(if (light) Color.White else PC.maroon).then(if (light) Modifier.border(1.5.dp, PC.line, shape) else Modifier).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 16.5.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold, color = if (light) PC.maroon else Color.White, textAlign = TextAlign.Center) }
}

@Composable
private fun Label(text: String) = Text(text, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = PC.muted, modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 8.dp))

@Composable
private fun Hint(text: String) = Text(text, fontSize = 13.5.sp, lineHeight = 20.sp, color = PC.soft, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFF6EAD2)).padding(12.dp).fillMaxWidth())

@Composable
private fun PageHead(text: String, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 10.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, fontFamily = TiroFamily, fontSize = 25.sp, lineHeight = 33.sp, color = PC.ink, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
private fun Top(user: HomeUser?, photo: ImageBitmap?, line: String, lang: String, greet: Boolean) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)).background(Brush.linearGradient(listOf(PC.dark, PC.maroon)))
            .windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0xFFF2D5A0)).border(2.dp, Color(0x99F2D5A0), CircleShape), contentAlignment = Alignment.Center) {
            if (photo != null) Image(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Text(user?.name?.trim()?.take(1)?.uppercase() ?: "ॐ", fontFamily = TiroFamily, fontSize = 23.sp, color = PC.dark)
        }
        Column(Modifier.padding(start = 12.dp)) {
            Text(if (greet) PjTx.pranam(user?.name, lang) else user?.name ?: PjTx.pranam(null, lang), fontFamily = TiroFamily, fontSize = 21.sp, lineHeight = 29.sp, color = Color(0xFFFFF4DE), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(line, fontSize = 13.sp, lineHeight = 18.sp, color = Color(0xFFF3D9B8))
        }
    }
}

@Composable
private fun Empty(title: String, sub: String) {
    Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp).sheet().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Diya(Modifier.size(64.dp))
        Text(title, fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = PC.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
        Text(sub, fontSize = 14.sp, lineHeight = 21.sp, color = PC.soft, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun rememberPanchang(): Panchang? {
    val ctx = LocalContext.current
    val p by produceState<Panchang?>(null) { value = withContext(Dispatchers.IO) { runCatching { Panchang.get(ctx) }.getOrNull() } }
    return p
}

private fun dayLine(x: PDay?, d: LocalDate, lang: String) = listOfNotNull("${Tx.daysFull[d.dayOfWeek.value - 1].pick(lang)}, ${dateLabel(d, lang)}", x?.title(lang)).joinToString(" · ")

// ───────────────────────── today ─────────────────────────

@Composable
private fun TodayTab(user: HomeUser, photo: ImageBitmap?, today: LocalDate, lang: String, onPanchang: () -> Unit) {
    val p = rememberPanchang()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Top(user, photo, dayLine(p?.day(today), today, lang), lang, greet = true)
        Spacer(Modifier.height(10.dp))
        Empty(PjTx.noPuja.pick(lang), PjTx.noPujaSub.pick(lang))
        p?.day(today)?.let { x -> Patra(p, x, today, lang, Modifier.clickable(onClick = onPanchang)) }
    }
}

@Composable
private fun Exploring(user: HomeUser?, today: LocalDate, lang: String, onJoin: () -> Unit, onBack: () -> Unit, onAnswer: () -> Unit) {
    val p = rememberPanchang()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Top(user, null, dayLine(p?.day(today), today, lang), lang, greet = true)
        Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFFCE3C4)).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text((if (user == null) PjTx.exploring else PjTx.lookingPending).pick(lang), fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = PC.dark, modifier = Modifier.weight(1f))
            Text((if (user == null) PjTx.join else PjTx.back).pick(lang), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.clip(CircleShape).background(PC.maroon).clickable(onClick = if (user == null) onJoin else onBack).padding(horizontal = 16.dp, vertical = 12.dp))
        }
        Label(PjTx.sampleHead.pick(lang))
        Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SAMPLES.forEach { s ->
                Column(Modifier.sheet().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🪔", fontSize = 22.sp)
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(s.puja.pick(lang), fontSize = 16.5.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, color = PC.ink)
                            Text(s.at.pick(lang), fontSize = 13.5.sp, lineHeight = 19.sp, color = PC.soft)
                        }
                        Text("₹" + "%,d".format(java.util.Locale.ENGLISH, s.rupees), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = PC.maroon)
                    }
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Big(PjTx.accept.pick(lang), Modifier.weight(1f), onClick = onAnswer); Big(PjTx.no.pick(lang), Modifier.weight(1f), light = true, onClick = onAnswer)
                    }
                }
            }
        }
        Hint((if (user == null) PjTx.openNote else PjTx.openNotePending).pick(lang))
    }
}

@Composable
private fun JoinSheet(lang: String, onJoin: () -> Unit, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(interactionSource = null, indication = null, onClick = onClose), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(PC.page).pointerInput(Unit) { detectTapGestures { } }.windowInsetsPadding(WindowInsets.navigationBars).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("🙏", fontSize = 34.sp)
            Text(PjTx.joinHead.pick(lang), fontFamily = TiroFamily, fontSize = 22.sp, lineHeight = 31.sp, color = PC.ink, textAlign = TextAlign.Center)
            Text(PjTx.joinBody.pick(lang), fontSize = 14.5.sp, lineHeight = 21.sp, color = PC.soft, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))
            Big(PjTx.joinDo.pick(lang), onClick = onJoin)
            Text(PjTx.notNow.pick(lang), fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = PC.muted, modifier = Modifier.padding(top = 4.dp).clip(CircleShape).clickable(onClick = onClose).padding(horizontal = 24.dp, vertical = 14.dp))
        }
    }
}

// ───────────────────────── joining: under review, then in ─────────────────────────

@Composable
private fun Review(user: HomeUser, lang: String, onLook: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Top(user, null, PjTx.review.pick(lang), lang, greet = true)
        Text(PjTx.sent.pick(lang), fontFamily = TiroFamily, fontSize = 25.sp, lineHeight = 34.sp, color = PC.ink, modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp))
        Text(PjTx.reviewSub.pick(lang), fontSize = 14.5.sp, lineHeight = 22.sp, color = PC.soft, modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp))
        Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp).sheet().padding(16.dp)) {
            PjTx.steps.forEachIndexed { i, (title, sub) ->
                Row(verticalAlignment = Alignment.Top) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(when (i) { 0 -> PC.green; 1 -> PC.orange; else -> PC.line }), contentAlignment = Alignment.Center) { Text(if (i == 0) "✓" else num(i + 1, lang), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (i < 2) Color.White else PC.soft) }
                        if (i < 3) Box(Modifier.size(2.dp, 30.dp).background(if (i == 0) PC.green else PC.line))
                    }
                    Column(Modifier.padding(start = 12.dp, top = 3.dp)) {
                        Text(title.pick(lang), fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = if (i < 2) PC.ink else PC.soft)
                        if (sub != null) Text(sub.pick(lang), fontSize = 13.sp, lineHeight = 18.sp, color = PC.muted)
                    }
                }
            }
        }
        // Without a phone number nobody can call.
        user.phone?.let { Text("📞 +91 $it", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PC.ink, modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)) }
        Hint(PjTx.missed.pick(lang))
        Big(PjTx.look.pick(lang), Modifier.padding(horizontal = 18.dp).padding(bottom = 16.dp), light = true, onClick = onLook)
    }
}

@Composable
private fun Approved(name: String?, lang: String, onStart: () -> Unit) {
    LightStatusIcons()
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF7A2A18), Color(0xFF2A0F0A)))).verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(50.dp))
        Diya(Modifier.size(140.dp))
        Text(PjTx.welcome(name, lang), fontFamily = TiroFamily, fontSize = 29.sp, lineHeight = 40.sp, color = Color(0xFFFCE7B2), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
        Text(PjTx.inNow.pick(lang), fontSize = 17.sp, lineHeight = 25.sp, color = Color(0xFFFBEBD0), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        Text(PjTx.later.pick(lang), fontSize = 14.5.sp, lineHeight = 22.sp, color = Color(0xFFFBEBD0).copy(alpha = .85f), textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 22.dp).clip(RoundedCornerShape(18.dp)).background(Color(0x1FFFFFFF)).padding(16.dp))
        Big(PjTx.begin.pick(lang), onClick = onStart, light = true)
    }
}

// ───────────────────────── requests ─────────────────────────

@Composable
private fun Requests(lang: String) {
    var at by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        PageHead(PjTx.tabs[1].pick(lang))
        Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFF1E3CB)).padding(4.dp)) {
            PjTx.req.forEachIndexed { i, x ->
                val on = i == at
                Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Color.White else Color.Transparent).clickable { at = i }.semantics { selected = on }, contentAlignment = Alignment.Center) {
                    Text(x.pick(lang), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (on) PC.maroon else PC.muted, textAlign = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        PjTx.reqEmpty[at].let { (title, sub) -> Empty(title.pick(lang), sub.pick(lang)) }
        Hint(stringResource(R.string.opening_soon_message))
    }
}

// ───────────────────────── panchang ─────────────────────────

private const val VIVAH = "विवाह"; private const val GRIHA = "गृहप्रवेश"; private const val MUNDAN = "मुण्डन"

/** What the day is good for, straight from the Panchang: true, a line, and a smaller line. */
internal fun verdicts(p: Panchang, x: PDay, lang: String): List<Triple<Boolean, String, String>> = buildList {
    add(Triple(true, PjTx.good.pick(lang), PjTx.avoid(hmRange(x.rahu), lang)))
    p.muhurat.filter { x.date in it.dates }.forEach { add(Triple(true, "${it.name.pick(lang)} ${PjTx.muhuratYes.pick(lang)}", "")) }
    x.events.filter { it.c == "caution" }.forEach { add(Triple(false, it.n?.pick(lang) ?: it.t.pick(lang), cautionText(it, lang))) }
    val main = p.muhurat.filter { it.key in setOf(VIVAH, GRIHA, MUNDAN) }
    if (main.isNotEmpty() && main.none { x.date in it.dates }) {
        val next = main.mapNotNull { m -> m.dates.filter { it > x.date }.minOrNull()?.let { m.name.pick(lang) to it } }.minByOrNull { it.second }
        add(Triple(false, PjTx.none.pick(lang), next?.let { "${PjTx.nextIs.pick(lang)}: ${it.first} · ${dateLabel(it.second, lang)}" }.orEmpty()))
    }
}

@Composable
private fun Patra(p: Panchang, x: PDay, today: LocalDate, lang: String, modifier: Modifier = Modifier, foot: @Composable () -> Unit = {}) {
    Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp).sheet().then(modifier).padding(16.dp)) {
        Text((if (x.date == today) PjTx.today else PjTx.thatDay).pick(lang), fontSize = 16.5.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, color = PC.maroon)
        val about = x.events.filter { it.major || it.c == "puja" }.mapNotNull { e -> e.n?.pick(lang)?.takeIf { it.isNotBlank() } }.firstOrNull()
        val head = x.headline(p, lang)
        Text(listOfNotNull(head, about).distinct().joinToString(": ").ifEmpty { PjTx.ordinary.pick(lang) }, fontSize = 14.5.sp, lineHeight = 22.sp, color = PC.soft, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
        verdicts(p, x, lang).forEach { (ok, line, sub) ->
            Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(if (ok) Color(0xFFE2F1E6) else Color(0xFFFBE6D6)), contentAlignment = Alignment.Center) { Text(if (ok) "✓" else "!", fontSize = 14.sp, fontWeight = FontWeight.Black, color = if (ok) PC.green else Color(0xFFB5462A)) }
                Column(Modifier.padding(start = 10.dp, top = 2.dp)) {
                    Text(line, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = PC.ink)
                    if (sub.isNotEmpty()) Text(sub, fontSize = 13.sp, lineHeight = 18.sp, color = PC.muted)
                }
            }
        }
        foot()
    }
}

private class Coming(val date: LocalDate, val name: String, val kind: String, val cat: Int)

private fun comingIn(p: Panchang, m: YearMonth, from: LocalDate, lang: String): List<Coming> {
    val days = p.days.values.filter { YearMonth.from(it.date) == m && !it.date.isBefore(from) }.sortedBy { it.date }
    return days.flatMap { x ->
        val names = p.festsOn(x.date).map { it.name.pick(lang).short() }.ifEmpty { x.events.filter { it.major }.map { it.t.pick(lang).short() } }
        names.distinct().map { Coming(x.date, it, PjTx.fest.pick(lang), 1) } +
            p.muhurat.filter { x.date in it.dates }.map { Coming(x.date, it.name.pick(lang), PjTx.muhurat.pick(lang), when (it.key) { VIVAH -> 2; GRIHA, MUNDAN -> 3; else -> 0 }) }
    }
}

@Composable
private fun PanditPanchang(today: LocalDate, lang: String, onOpenBook: (String) -> Unit, onSoon: () -> Unit) {
    val ctx = LocalContext.current
    val p = rememberPanchang() ?: return
    val link = PanchangLink.date.value
    var full by rememberSaveable { mutableStateOf(link != null) }
    LaunchedEffect(link) { if (link != null) full = true }
    if (full) {
        BackHandler { full = false }
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) { PanchangTab(onOpenPujas = onSoon, onOpenBook = onOpenBook, onAskPandit = onSoon) }
            Big(PjTx.toDay.pick(lang), Modifier.padding(horizontal = 18.dp, vertical = 8.dp), light = true) { full = false }
        }
        return
    }
    var sel by rememberSaveable { mutableStateOf(p.clamp(today).toString()) }
    val day = LocalDate.parse(sel)
    val x = p.day(day) ?: return
    var cat by rememberSaveable { mutableIntStateOf(0) }
    var month by rememberSaveable { mutableStateOf(YearMonth.from(day).toString()) }
    var bells by remember { mutableStateOf(PanchangPrefs.bells(ctx)) }
    var daily by remember { mutableStateOf(PanchangPrefs.dailyUntil(ctx)?.let { !today.isAfter(it) } == true) }
    var share by remember { mutableStateOf<ShareReq?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(toast) { if (toast != null) { delay(2200); toast = null } }
    LaunchedEffect(lang) { PanchangPrefs.setLang(ctx, lang) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val allow = { PanchangAlarms.schedule(ctx); if (Build.VERSION.SDK_INT >= 33 && !PanchangAlarms.canNotify(ctx)) runCatching { permission.launch(Manifest.permission.POST_NOTIFICATIONS) } }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val pick: (LocalDate) -> Unit = { sel = it.toString() }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 14.dp)) {
            item {
                PageHead(PjTx.tabs[2].pick(lang)) {
                    Text(PjTx.calendar.pick(lang), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = PC.maroon, modifier = Modifier.clip(CircleShape).background(Color.White).border(1.dp, PC.line, CircleShape).clickable { full = true }.padding(horizontal = 14.dp, vertical = 11.dp))
                }
            }
            item {
                val strip = remember(p, today) { val a = p.clamp(today); (0..29L).map { a.plusDays(it) }.filter { p.day(it) != null } }
                val shown = if (day in strip) strip else listOf(day) + strip
                LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(shown, key = { it.toEpochDay() }) { d ->
                        val on = d == day
                        Column(
                            Modifier.width(56.dp).clip(RoundedCornerShape(16.dp)).background(if (on) PC.maroon else Color.White).border(1.dp, if (on) PC.maroon else PC.line, RoundedCornerShape(16.dp)).clickable { pick(d) }.semantics { selected = on }.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(weekShort(lang)[d.sundayIndex()], fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = if (on) Color(0xFFF3D9B8) else PC.muted)
                            Text(d.dayOfMonth.toString(), fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = if (on) Color.White else PC.ink)
                            Box(Modifier.size(6.dp).clip(CircleShape).background(if (p.day(d)!!.events.any { it.major } || p.muhurat.any { d in it.dates }) PC.orange else Color.Transparent))
                        }
                    }
                }
            }
            item {
                Column(
                    Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 6.dp).fillMaxWidth().shadow(8.dp, RoundedCornerShape(22.dp), spotColor = PC.dark).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(PC.dark, PC.maroon, Color(0xFFD9692C)))).padding(18.dp),
                ) {
                    Text("${Tx.daysFull[day.dayOfWeek.value - 1].pick(lang)} · ${dateLabel(day, if (lang == "en") "enFull" else lang)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF3D9B8))
                    Text(x.title(lang), fontFamily = TiroFamily, fontSize = 25.sp, lineHeight = 35.sp, color = Color(0xFFFFF4DE))
                    Text("${PTx.sunrise.pick(lang)} ${hm(x.sunrise)} · ${PTx.sunset.pick(lang)} ${hm(x.sunset)}", fontSize = 14.sp, lineHeight = 20.sp, color = Color(0xFFFBEBD0))
                    x.headline(p, lang)?.let { Text("✦ $it", fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, color = PC.dark, modifier = Modifier.padding(top = 8.dp).clip(CircleShape).background(Color(0xFFF6D990)).padding(horizontal = 12.dp, vertical = 5.dp)) }
                }
            }
            item {
                Patra(p, x, today, lang) {
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1.3f).heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp)).background(HC.whats).clickable { share = ShareReq.Day(x, false) }, contentAlignment = Alignment.Center) { Text(PjTx.whats.pick(lang), fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) }
                        // Only festivals and vrats have an evening-before message.
                        if (x.events.any { it.major } && day > today) {
                            val on = day in bells
                            Box(Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFF6EAD2)).clickable { bells = if (on) bells - day else bells + day; PanchangPrefs.setBells(ctx, bells); if (!on) allow() }, contentAlignment = Alignment.Center) {
                                Text((if (on) PjTx.reminded else PjTx.remind).pick(lang), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = PC.maroon, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp).sheet().padding(vertical = 14.dp)) {
                    Text(PjTx.coming.pick(lang), fontSize = 16.5.sp, fontWeight = FontWeight.Bold, color = PC.ink, modifier = Modifier.padding(horizontal = 16.dp))
                    val months = remember(p, today) { generateSequence(YearMonth.from(p.clamp(today))) { it.plusMonths(1) }.takeWhile { it <= YearMonth.from(p.last) }.toList() }
                    Chips(months.map { monthName(it.monthValue, if (lang == "en") "enFull" else lang) }, months.indexOfFirst { it.toString() == month }.coerceAtLeast(0)) { month = months[it].toString() }
                    Chips(PjTx.cats.map { it.pick(lang) }, cat) { cat = it }
                    val events = remember(p, month, cat, lang) { comingIn(p, YearMonth.parse(month), today, lang).filter { cat == 0 || it.cat == cat } }
                    if (events.isEmpty()) Text(PjTx.nothing.pick(lang), fontSize = 14.sp, color = PC.muted, modifier = Modifier.padding(16.dp))
                    events.forEach { e ->
                        Row(Modifier.fillMaxWidth().background(if (e.date == day) Color(0xFFFCF0DC) else Color.Transparent).clickable { pick(e.date); scope.launch { list.animateScrollToItem(0) } }.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(e.date.dayOfMonth.toString(), fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold, color = PC.maroon)
                                Text(weekShort(lang)[e.date.sundayIndex()], fontSize = 12.sp, lineHeight = 15.sp, color = PC.muted)
                            }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(e.name, fontSize = 15.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = PC.ink)
                                Text(e.kind, fontSize = 12.5.sp, lineHeight = 17.sp, color = PC.muted)
                            }
                            Text("›", fontSize = 20.sp, color = PC.muted)
                        }
                    }
                }
            }
            item {
                Row(Modifier.padding(horizontal = 18.dp, vertical = 8.dp).sheet().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🔔", fontSize = 20.sp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(PjTx.notice.pick(lang), fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = PC.ink)
                        Text(PjTx.noticeSub.pick(lang), fontSize = 13.sp, lineHeight = 18.sp, color = PC.muted)
                    }
                    Switch(daily, { on -> daily = on; PanchangPrefs.setDailyUntil(ctx, if (on) p.last else null); if (on) allow() }, colors = SwitchDefaults.colors(checkedTrackColor = PC.green))
                }
            }
        }
        ShareSheet(share, lang, p, sourceOf = { null }, onClose = { share = null }, onToast = { toast = it }, wholeGraphic = false)
        toast?.let { Text(it, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).clip(CircleShape).background(PC.ink).padding(horizontal = 16.dp, vertical = 10.dp)) }
    }
}

@Composable
private fun Chips(names: List<String>, at: Int, onPick: (Int) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(names.size) { i ->
            val on = i == at
            Text(names[i], fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else PC.soft, modifier = Modifier.clip(CircleShape).background(if (on) PC.maroon else Color(0xFFF6EAD2)).clickable { onPick(i) }.semantics { selected = on }.padding(horizontal = 16.dp, vertical = 11.dp))
        }
    }
}

// ───────────────────────── me ─────────────────────────

@Composable
private fun Me(user: HomeUser?, photo: ImageBitmap?, lang: String, onSoon: () -> Unit, onJoin: () -> Unit, onEdit: () -> Unit, onLanguage: () -> Unit, onSignOut: () -> Unit, onSwitchRole: () -> Unit, appVersion: String) {
    val soon = PjTx.soon.pick(lang)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Top(user, photo, listOfNotNull(user?.cityName, user?.phone?.let { "+91 $it" }).joinToString(" · ").ifEmpty { Tx.brand.pick(lang) }, lang, greet = false)
        if (user == null) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) { Big(PjTx.joinHead.pick(lang), onClick = onJoin) }
        } else {
            Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color(0xFF1F5A39), PC.green))).padding(16.dp)) {
                Column {
                    Text(PjTx.earn.pick(lang), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDDF0E3))
                    Text(PjTx.earnNone.pick(lang), fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(top = 2.dp))
                }
            }
            Label(PjTx.profile.pick(lang))
            Rows(listOf(MeRow("👤", PjTx.edit.pick(lang), "", onEdit), MeRow("🪔", PjTx.pujas.pick(lang), soon, onSoon), MeRow("☎", PjTx.hours.pick(lang), soon, onSoon), MeRow("🏦", "UPI", soon, onSoon)))
            Label(PjTx.work.pick(lang))
            Rows(listOf(MeRow("₹", PjTx.suggest.pick(lang), soon, onSoon), MeRow("★", PjTx.reviews.pick(lang), soon, onSoon)))
        }
        Label(PjTx.app.pick(lang))
        Rows(
            listOfNotNull(
                MeRow("अ", PjTx.language.pick(lang), when (lang) { "en" -> "English"; "mai" -> "मैथिली"; else -> "हिन्दी" }, onLanguage),
                if (user?.bothRoles == true) MeRow("⇄", PjTx.devotee.pick(lang), "", onSwitchRole) else null,
                if (user != null) MeRow("⏻", PjTx.out.pick(lang), "", onSignOut) else null,
            ),
        )
        Text(stringResource(R.string.app_version, appVersion), fontSize = 12.5.sp, color = PC.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
}

private class MeRow(val icon: String, val text: String, val value: String, val onClick: () -> Unit)

@Composable
private fun Rows(rows: List<MeRow>) {
    Column(Modifier.padding(horizontal = 18.dp).sheet()) {
        rows.forEachIndexed { i, r ->
            if (i > 0) Box(Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(1.dp).background(PC.line))
            Row(Modifier.fillMaxWidth().clickable(onClick = r.onClick).heightIn(min = 58.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(r.icon, fontSize = 18.sp, color = PC.maroon, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                Text(r.text, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = PC.ink, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                Text(r.value + " ›", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = PC.muted)
            }
        }
    }
}
