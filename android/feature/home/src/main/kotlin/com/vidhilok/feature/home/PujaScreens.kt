package com.vidhilok.feature.home

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import com.vidhilok.core.designsystem.BillLine
import com.vidhilok.core.designsystem.ElementHeader
import com.vidhilok.core.designsystem.LineIcon
import com.vidhilok.core.designsystem.LineIconView
import com.vidhilok.core.designsystem.PaperCard
import com.vidhilok.core.designsystem.PrimaryButton
import com.vidhilok.core.designsystem.SecondaryButton
import com.vidhilok.core.designsystem.Tattva
import com.vidhilok.core.designsystem.TattvaBadge
import com.vidhilok.core.designsystem.Vidhilok
import com.vidhilok.core.designsystem.TiroFamily
import com.vidhilok.core.designsystem.formatRupees

/** All pujas (design bookings-v5): every puja as a card, at home with its full price for the person's city, or on call. */
@Composable
fun PujaListScreen(
    state: ServicesState,
    cityName: String?,
    onLoad: () -> Unit,
    onBack: () -> Unit,
    onOpen: (String, PujaMode) -> Unit,
) {
    LaunchedEffect(Unit) { onLoad() }
    val lang = appLanguage()
    val ctx = LocalContext.current
    val today = remember { LocalDate.now() }
    val pan by produceState<Panchang?>(null) { value = withContext(Dispatchers.IO) { Panchang.get(ctx) } }
    var mode by rememberSaveable { mutableStateOf(PujaMode.HOME) }
    val all = (state as? ServicesState.Ready)?.services?.filter { it.kind == "home_puja" }.orEmpty()
    val prices = all.associateBy { it.id }
    val list = PUJAS.filter { if (mode == PujaMode.CALL) it.call != null else prices.isEmpty() || it.id in prices }
    val across = GridItemSpan(2)
    LazyVerticalGrid(
        GridCells.Fixed(2), Modifier.fillMaxSize().background(HC.ivory).windowInsetsPadding(WindowInsets.safeDrawing),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 28.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { across }) {
            Column {
                PageHead(PdTx.allPujas.pick(lang), lang, onBack)
                ModeSwitch(listOf(PujaMode.HOME to PjC.home.pick(lang), PujaMode.CALL to PjC.call.pick(lang)), mode, on = Color.White, onText = HC.ink) { mode = it }
                val note = when (state) {
                    ServicesState.NoNetwork -> stringResource(R.string.no_network_body)
                    ServicesState.Error -> stringResource(R.string.error_body)
                    ServicesState.NotInYourCity -> stringResource(R.string.not_in_city_body)
                    is ServicesState.Ready -> if (mode == PujaMode.HOME && cityName != null) stringResource(R.string.prices_for_city, cityName) else null
                    ServicesState.Loading -> null
                }
                if (note != null) Text(note, fontSize = 13.5.sp, lineHeight = 19.sp, color = HC.ink2, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp))
                if (state == ServicesState.NoNetwork || state == ServicesState.Error) SecondaryButton(stringResource(R.string.retry), onClick = onLoad, modifier = Modifier.padding(top = 8.dp))
            }
        }
        items(list, key = { it.id }) { c -> PujaPicCard(c, mode, prices[c.id], pan, today, lang, Modifier.fillMaxWidth()) { onOpen(c.id, mode) } }
        // a puja the server offers that has no picture card yet
        if (mode == PujaMode.HOME) items(all.filter { pujaInfo(it.id) == null }, key = { it.id }, span = { across }) { s -> PujaCard(s, lang) { onOpen(s.id, mode) } }
    }
}

/**
 * A puja for today (design same-day.js): how it works and which puja. It takes no request yet, because nothing
 * on the server would receive it; the person can ask to be told when it opens.
 */
@Composable
fun SameDayScreen(id: String?, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val lang = appLanguage()
    val ctx = LocalContext.current
    val list = PUJAS.filter { it.sameDay }
    var picked by rememberSaveable { mutableStateOf(list.firstOrNull { it.id == id }?.id ?: list.first().id) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    var wanted by remember { mutableStateOf("sameday" in SoonPrefs.wanted(ctx)) }
    val puja = pujaInfo(picked)!!
    LazyVerticalGrid(
        GridCells.Fixed(2), Modifier.fillMaxSize().background(HC.ivory).windowInsetsPadding(WindowInsets.safeDrawing),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 28.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val across = GridItemSpan(2)
        item(span = { across }) { PageHead(PdTx.today.pick(lang), lang, onBack) }
        item(span = { across }) { Text(PdTx.opens.pick(lang), fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B3A08), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFE9B0)).padding(horizontal = 14.dp, vertical = 11.dp)) }
        item(span = { across }) {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PjC.sdSteps.forEachIndexed { i, s ->
                    Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFE2B4)).padding(9.dp)) {
                        Text(num(i + 1, lang), fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFA94A08))
                        Text(s.pick(lang), fontSize = 13.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF4A2608))
                    }
                }
            }
        }
        item(span = { across }) {
            Column {
                Text(PdTx.which.pick(lang), fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = HC.ink, modifier = Modifier.padding(bottom = 8.dp))
                val shape = RoundedCornerShape(20.dp)
                Row(Modifier.fillMaxWidth().clip(shape).background(puja.god.tint).border(1.dp, puja.god.accent.copy(alpha = .28f), shape).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { onOpen(puja.id) }, verticalAlignment = Alignment.CenterVertically) {
                        GodPicture(puja.god, Modifier.size(60.dp, 70.dp).clip(RoundedCornerShape(12.dp)))
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(puja.name.pick(lang), fontFamily = TiroFamily, fontSize = 18.sp, lineHeight = 24.sp, color = puja.god.text)
                            Text(PdTx.about.pick(lang), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = puja.god.text)
                        }
                    }
                    PanButton((if (choosing) PdTx.done else PdTx.change).pick(lang), bg = Color.White, fg = puja.god.text) { choosing = !choosing }
                }
            }
        }
        if (choosing) items(list, key = { it.id }) { c ->
            val on = c.id == picked
            val shape = RoundedCornerShape(16.dp)
            Row(Modifier.fillMaxWidth().clip(shape).background(if (on) c.god.tint else Color.White).border(if (on) 2.dp else 1.dp, if (on) c.god.accent else Color(0xFFEBE2D3), shape).clickable { picked = c.id; choosing = false }.padding(7.dp), verticalAlignment = Alignment.CenterVertically) {
                GodPicture(c.god, Modifier.size(42.dp, 50.dp).clip(RoundedCornerShape(10.dp)))
                Text(c.name.pick(lang), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = c.god.text, modifier = Modifier.padding(start = 9.dp))
            }
        }
        item(span = { across }) { Text(PjC.sdFine.pick(lang), fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1B5A36), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFE3F1E6)).padding(horizontal = 14.dp, vertical = 11.dp)) }
        item(span = { across }) { NotifyButton(wanted, lang) { wanted = "sameday" in SoonPrefs.toggle(ctx, "sameday") } }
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
            val god = pujaInfo(s.id)?.god
            if (god != null) GodPicture(god, Modifier.size(56.dp, 66.dp).clip(RoundedCornerShape(28.dp, 28.dp, 10.dp, 10.dp))) else TattvaBadge(Tattva.AGNI, size = 52)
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

private object PdTx {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    val allPujas = L("सभ पूजा", "सब पूजाएँ", "All pujas")
    val today = L("आइ लेल पूजा", "आज के लिए पूजा", "A puja for today")
    val opens = L("आइए पूजाक अनुरोध जल्दी खुजत। ई एना होएत:", "आज ही पूजा का अनुरोध जल्द खुलेगा। यह ऐसे होगा:", "Same-day requests open soon. This is how it will work:")
    val which = L("कोन पूजा?", "कौन-सी पूजा?", "Which puja?")
    val about = L("एहि पूजाक बारेमे ›", "इस पूजा के बारे में ›", "About this puja ›")
    val change = L("बदलू", "बदलें", "Change")
    val done = L("भऽ गेल", "हो गया", "Done")
    val why = L("किएक करी", "क्यों करें", "Why do it")
    val what = L("पूजामे की होइत अछि", "पूजा में क्या होता है", "What happens")
    val how = L("कोना होएत, हर डेग", "कैसे होगा, हर क़दम", "How it works, step by step")
    val cancel = L("रद्द करब", "रद्द करना", "Cancellation")
    val nextMuhurat = L("अगिला मुहूर्त", "अगले मुहूर्त", "Next muhurats")
    val callPrice = L("कॉलपर पूजाक कीमत एतय बुकिंग खुजलापर देखाएत।", "कॉल पर पूजा की कीमत बुकिंग खुलने पर यहाँ दिखेगी।", "The price for a puja on call will show here when booking opens.")
    val noCash = L("नकद वा पंडित जीक निजी UPI पर पाइ नहि दिअ।", "नकद या पंडित जी के निजी UPI पर पैसा न दें।", "Don’t pay cash or to Panditji’s personal UPI.")

    fun steps(token: String?, later: String?, call: Boolean) = listOf(
        L("तारीख चुनू, टोकन दिअ", "तारीख़ चुनें, टोकन दें", "Pick a date, pay the token") to L(
            "${token?.let { "$it " }.orEmpty()}UPI सँ विधिलोककेँ। दू बेर समयपर भुगतानक बाद टोकन माफ (विश्वसनीय परिवार)।",
            "${token?.let { "$it " }.orEmpty()}UPI से विधिलोक को। दो बार समय पर भुगतान के बाद टोकन माफ़ (विश्वसनीय परिवार)।",
            "${token?.let { "$it by" } ?: "By"} UPI to Vidhilok. After two on-time bookings the token is waived (Vishwasniya Parivar).",
        ),
        L("24 घंटामे पंडित जी तय", "24 घंटे में पंडित जी तय", "Panditji assigned within 24 hours") to L(
            "हुनक फोटो, नाम आ अनुभव ऐपमे देखाएत। कियो नहि भेटथि तँ पूरा टोकन वापस।",
            "उनकी फ़ोटो, नाम और अनुभव ऐप में दिखेगा। कोई न मिले तो पूरा टोकन वापस।",
            "You see his photo, name and experience in the app. If none is found, the full token comes back.",
        ),
        L("एक दिन पहिने", "एक दिन पहले", "The day before") to if (call) L(
            "पंडित जी कॉल कऽ समय, परिवारक नाम आ गोत्र पक्का करताह।",
            "पंडित जी कॉल करके समय, परिवार के नाम और गोत्र पक्के करेंगे।",
            "Panditji calls to confirm the time, family names and gotra.",
        ) else L(
            "पंडित जी कॉल कऽ कहताह जे घरपर की-की तैयार राखब, आ परिवारक नाम आ गोत्र पुछताह।",
            "पंडित जी कॉल करके बताएँगे कि घर पर क्या-क्या तैयार रखना है, और परिवार के नाम और गोत्र पूछेंगे।",
            "Panditji calls to tell you what to keep ready at home, and to ask for family names and gotra.",
        ),
        L("शुरू होएबासँ पहिने बाकी भुगतान", "शुरू होने से पहले बाक़ी भुगतान", "Pay the balance before it starts") to if (call) L(
            "ऐपमे UPI सँ दिअ, फेर कॉलपर संकल्प लऽ कऽ जुड़ू।",
            "ऐप में UPI से दें, फिर कॉल पर संकल्प लेकर जुड़ें।",
            "Pay by UPI in the app, then join the call and take the sankalp.",
        ) else L(
            "पंडित जीक ऐपमे विधिलोकक QR स्कैन कऽ ${later.orEmpty()} दिअ।".replace("  ", " "),
            "पंडित जी के ऐप में विधिलोक का QR स्कैन करके ${later.orEmpty()} दें।".replace("  ", " "),
            "Scan Vidhilok’s QR in Panditji’s app and pay ${later ?: "the balance"}.",
        ),
        L("पूजाक बाद", "पूजा के बाद", "After the puja") to L(
            "बिल ऐपमे भेटत। पंडित जीकेँ रेटिंग दिअ।", "बिल ऐप में मिलेगा। पंडित जी को रेटिंग दें।", "The bill comes in the app. Rate your Panditji.",
        ),
    )

    fun rules(tenth: String?) = listOf(
        L("पूजासँ एक दिन पहिने राति 11:59 धरि रद्द कऽ सकैत छी। पूजाक दिन नहि।", "पूजा से एक दिन पहले रात 11:59 तक रद्द कर सकते हैं। पूजा के दिन नहीं।", "Cancel until 11:59 pm the day before. Not on the puja day."),
        tenth.let { val t = it?.let { x -> " ($x)" }.orEmpty(); L("कुल कीमतक 10%$t कटैत अछि, मात्र देल गेल पाइसँ। कारण जरूरी।", "कुल कीमत का 10%$t कटता है, सिर्फ़ दिए गए पैसे से। कारण ज़रूरी।", "10% of the total$t is kept, only from what you paid. A reason is needed.") },
        L("बुकिंगक बाद तारीख नहि बदलैत अछि। रद्द कऽ नव बुकिंग करू।", "बुकिंग के बाद तारीख़ नहीं बदलती। रद्द करके नई बुकिंग करें।", "The date can’t change after booking. Cancel and book again."),
        L("पंडित जी नहि भेटथि वा विधिलोक रद्द करए तँ पूरा पाइ वापस।", "पंडित जी न मिलें या विधिलोक रद्द करे तो पूरा पैसा वापस।", "If no Panditji is found or Vidhilok cancels, you get everything back."),
    )
}

/** One puja (design puja-shared.js): its deity, why it is done, what happens, the full price and the rules. */
@Composable
fun PujaDetailScreen(service: PujaService?, cityName: String?, onBack: () -> Unit, id: String? = service?.id, initialMode: PujaMode = PujaMode.HOME) {
    val info = pujaInfo(id.orEmpty())
    if (service == null && info == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val lang = appLanguage()
    val ctx = LocalContext.current
    val today = remember { LocalDate.now() }
    val pan by produceState<Panchang?>(null) { value = withContext(Dispatchers.IO) { Panchang.get(ctx) } }
    var mode by rememberSaveable { mutableStateOf(initialMode) }
    val god = info?.god ?: God.GANESH
    val call = mode == PujaMode.CALL
    val priced = service?.takeIf { !call }
    val total = priced?.let { it.dakshinaPaise + it.kitPaise }
    val now = priced?.let { it.tokenPaise + it.kitPaise }
    val later = if (total != null && now != null) (total - now).coerceAtLeast(0) else null

    Column(Modifier.fillMaxSize().background(HC.ivory)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val foot = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)
            Column(
                Modifier.fillMaxWidth().clip(foot).background(god.tint).background(Brush.radialGradient(listOf(Color.White, Color.Transparent)))
                    .windowInsetsPadding(WindowInsets.statusBars).padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BackRow(onBack, god.text, Modifier.align(Alignment.Start))
                val arch = RoundedCornerShape(75.dp, 75.dp, 16.dp, 16.dp)
                GodPicture(
                    god, Modifier.size(158.dp, 194.dp).shadow(12.dp, arch, spotColor = god.text).background(Color(0xFFD9A94E), arch).padding(1.5.dp).background(Color.White, arch).padding(4.dp).clip(arch),
                    info?.deity?.pick(lang),
                )
                if (info != null) Text(
                    info.deity.pick(lang) + " · " + if (call) info.call!!.pick(lang) else info.bestTime(pan, today, lang),
                    fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = god.text, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp),
                )
                Text(info?.name?.pick(lang) ?: service!!.name(lang), fontFamily = TiroFamily, fontSize = 27.sp, lineHeight = 35.sp, color = god.text, textAlign = TextAlign.Center)
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val white = Color.White.copy(alpha = .75f)
                    if (service != null) { Tag("⏱ " + durationText(service.durationMin), white, god.text); Tag(sizeText(service), white, god.text) }
                    info?.facts?.firstOrNull()?.let { Tag(it.pick(lang), white, god.text) }
                }
            }
            if (info != null && (info.call != null || info.sameDay)) {
                val options = listOfNotNull(PujaMode.HOME to PjC.home.pick(lang), (PujaMode.CALL to PjC.call.pick(lang)).takeIf { info.call != null }, (PujaMode.SAME_DAY to PjC.same.pick(lang)).takeIf { info.sameDay })
                ModeSwitch(options, mode, Modifier.padding(horizontal = 14.dp), on = god.accent, onText = Color.White) { mode = it }
                if (mode == PujaMode.SAME_DAY) SameDayCard(lang)
            }
            if (info != null) {
                Block(PdTx.why.pick(lang), god) {
                    Body(info.why.pick(lang))
                    FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { info.facts.forEach { Tag(it.pick(lang), god.tint, god.text) } }
                }
                val dates = info.muhurat?.let { k -> pan?.muhurat?.firstOrNull { it.key == k }?.dates?.filter { !it.isBefore(today) }?.sorted()?.take(6) }.orEmpty()
                if (dates.isNotEmpty()) Block(PdTx.nextMuhurat.pick(lang), god) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { dates.forEach { Tag(dateLabel(it, lang), god.tint, god.text) } }
                }
                Block(PdTx.what.pick(lang), god) { Body(info.steps.pick(lang)) }
            }
            Block(stringResource(R.string.bill_title), god) {
                if (priced != null && total != null && now != null && later != null) {
                    if (cityName != null) Text(stringResource(R.string.prices_for_city, cityName), fontSize = 12.5.sp, lineHeight = 17.sp, color = HC.ink3)
                    BillLine(stringResource(R.string.bill_dakshina), formatRupees(priced.dakshinaPaise), note = stringResource(R.string.bill_dakshina_note))
                    if (priced.kitPaise > 0) BillLine(stringResource(R.string.bill_kit), formatRupees(priced.kitPaise))
                    HorizontalDivider(color = HC.ink, thickness = 1.5.dp, modifier = Modifier.padding(vertical = 6.dp))
                    BillLine(stringResource(R.string.bill_total), formatRupees(total), strong = true)
                    Row(Modifier.padding(top = 10.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PayBox(stringResource(R.string.bill_now), formatRupees(now), stringResource(R.string.bill_now_note), god.tint, god.text, Modifier.weight(1f))
                        PayBox(stringResource(R.string.bill_later), formatRupees(later), stringResource(R.string.bill_later_note), HC.ivory, HC.ink, Modifier.weight(1f))
                    }
                } else Body(if (call) PdTx.callPrice.pick(lang) else stringResource(R.string.not_in_city_body))
            }
            Block(PdTx.how.pick(lang), god) {
                PdTx.steps(now?.let(::formatRupees), later?.let(::formatRupees), call).forEachIndexed { i, (t, s) ->
                    Row(Modifier.padding(vertical = 6.dp)) {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(god.accent), contentAlignment = Alignment.Center) { Text(num(i + 1, lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.pick(lang), fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = HC.ink)
                            Text(s.pick(lang), fontSize = 14.sp, lineHeight = 20.sp, color = HC.ink2)
                            if (i == 3) Text(
                                PdTx.noCash.pick(lang), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8A3A22),
                                modifier = Modifier.padding(top = 5.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFBE9E3)).padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
            Block(PdTx.cancel.pick(lang), god) {
                PdTx.rules(total?.let { formatRupees(it / 10) }).forEach { r ->
                    Row(Modifier.padding(vertical = 2.dp)) { Text("•  ", color = god.accent, fontSize = 14.sp); Text(r.pick(lang), fontSize = 14.sp, lineHeight = 20.sp, color = HC.ink2) }
                }
            }
        }
        Column(
            Modifier.background(Color(0xFFFFFCF6)).windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PrimaryButton(stringResource(R.string.request_soon), onClick = {}, enabled = false)
            Text(stringResource(R.string.request_soon_note), fontSize = 13.sp, lineHeight = 18.sp, color = HC.ink2, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Block(title: String, god: God, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(shape).background(Color.White).border(1.dp, Color(0xFFEBE2D3), shape).padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(4.dp, 17.dp).clip(CircleShape).background(god.accent))
            Spacer(Modifier.width(8.dp))
            Text(title, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = HC.ink)
        }
        content()
    }
}

@Composable
private fun Body(text: String) = Text(text, fontSize = 15.sp, lineHeight = 24.sp, color = Color(0xFF4A4553))

@Composable
private fun Tag(text: String, bg: Color, fg: Color) =
    Text(text, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = fg, modifier = Modifier.clip(CircleShape).background(bg).padding(horizontal = 11.dp, vertical = 4.dp))

@Composable
private fun PayBox(label: String, amount: String, note: String, bg: Color, fg: Color, modifier: Modifier) {
    Column(modifier.fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(bg).padding(10.dp)) {
        Text(label, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = fg)
        Text(amount, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = fg)
        Text(note, fontSize = 12.sp, lineHeight = 16.sp, color = fg.copy(alpha = .85f))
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
        textAlign = TextAlign.Center,
    )
}
