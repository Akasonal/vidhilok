package com.vidhilok.feature.home

import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.YearMonth

/*
 * The words and the festival list of the Panchang tab (design v13), built from the Mithila Panchang
 * data. Every explanation here is Vidhilok's own wording.
 */

private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)

/** The words of the v13 screen. */
internal object P13 {
    val city = L("मिथिला", "मिथिला", "Mithila")
    val devta = L("आइक देवता", "आज के देवता", "Aaj ke Devta")
    val offer = L("चढ़ाउ", "चढ़ाएँ", "Offer")
    val about = L("आइक दिन", "आज का दिन", "About today")
    val aboutDay = L("एहि दिनक बात", "इस दिन की बात", "About this day")
    val kharmas = L("खरमास", "खरमास", "Kharmas")
    fun kharmasDay(n: Int, total: Int, till: String, lang: String) = when (lang) {
        "en" -> "day $n/$total · till $till"; "mai" -> "दिन $n/$total · $till धरि"; else -> "दिन $n/$total · $till तक"
    }
    val todayPanchang = L("आइक पंचांग", "आज का पंचांग", "Today's panchang")
    val tapI = L("“i” छुऊ = अर्थ", "“i” छुएँ = अर्थ", "tap “i” for meaning")
    val tithi = L("तिथि", "तिथि", "Tithi")
    val nakshatra = L("नक्षत्र", "नक्षत्र", "Nakshatra")
    val yoga = L("योग", "योग", "Yoga")
    val karana = L("करण", "करण", "Karana")
    val vaar = L("वार", "वार", "Vaar")
    fun till(t: String, lang: String) = when (lang) { "en" -> "till $t"; "mai" -> "$t धरि"; else -> "$t तक" }
    fun tillNext(t: String, lang: String) = when (lang) { "en" -> "till $t tmrw"; "mai" -> "काल्हि $t धरि"; else -> "कल $t तक" }
    val sunrise = L("सूर्योदय", "सूर्योदय", "Sunrise")
    val sunset = L("सूर्यास्त", "सूर्यास्त", "Sunset")
    val moonrise = L("चन्द्रोदय", "चंद्रोदय", "Moonrise")
    val moonset = L("चन्द्रास्त", "चंद्रास्त", "Moonset")
    val abhijit = L("अभिजित मुहूर्त", "अभिजीत मुहूर्त", "Abhijit muhurat")
    val abhijitS = L("अभिजित", "अभिजीत", "Abhijit")
    val brahma = L("ब्रह्म मुहूर्त", "ब्रह्म मुहूर्त", "Brahma muhurat")
    val rahu = L("राहु काल", "राहु काल", "Rahu kaal")
    val yama = L("यमगण्ड", "यमगण्ड", "Yamaganda")
    val hint = L("कोनो तारीख छुऊ: ओहि दिनक पूरा पंचांग", "किसी भी तारीख़ को छुएँ: उस दिन का पूरा पंचांग", "Tap any date for that day's panchang")
    val calendar = L("कैलेंडर", "कैलेंडर", "Calendar")
    val festivals = L("पाबनि आ व्रत", "पर्व और व्रत", "Festivals & vrat")
    val muhurat = L("शुभ मुहूर्त", "शुभ मुहूर्त", "Shubh muhurat")
    val passed = L("बीति गेल", "बीत चुके", "Already passed")
    val nothing = L("एहि मासमे एहन किछु नहि", "इस महीने इसमें कुछ नहीं", "Nothing of this kind this month")
    val todayT = L("आइ", "आज", "Today")
    fun daysLeft(n: Int, lang: String) = when (lang) { "en" -> "$n d"; else -> "$n दिन" }
    val muhuratK = L("मुहूर्त", "मुहूर्त", "Muhurat")
    val vratK = L("व्रत", "व्रत", "Vrat")
    val todoK = L("की करी", "क्या करें", "What to do")
    val mithK = L("मिथिलामे", "मिथिला में", "In Mithila")
    val remind = L("मोन पाड़ू", "याद", "Remind")
    val reminded = L("मोन रहत", "याद रहेगा", "Reminder on")
    val bookPuja = L("पूजा बुक", "पूजा बुक", "Book puja")
    val katha = L("कथा", "कथा", "Katha")
    val noFest = L("एहि दिन कोनो पाबनि नहि।", "इस दिन कोई पर्व नहीं।", "No festival on this day.")
    val shareDay = L("ई दिन WhatsApp पर पठाउ ›", "यह दिन WhatsApp पर भेजें ›", "Send this day on WhatsApp ›")
    val noMuh = L("आगू कोनो तारीख नहि", "आगे कोई तारीख़ नहीं", "No dates ahead")
    val ask = L("पंचांगसँ पुछू", "पंचांग से पूछें", "Ask the Panchang")
    val calendarIcon = L("कैलेंडर पर जाउ", "कैलेंडर पर जाएँ", "Go to calendar")
    val share = L("WhatsApp पर पठाउ", "WhatsApp पर भेजें", "Send on WhatsApp")
    val sky = L("≈ फोन पर गणना", "≈ फ़ोन पर गणना", "≈ worked out on the phone")

    val filters = listOf(
        "all" to L("सब", "सभी", "All"), "f" to L("पाबनि", "पर्व", "Festival"), "v" to L("व्रत", "व्रत", "Vrat"),
        "e" to L("एकादशी", "एकादशी", "Ekadashi"), "p" to L("पूर्णिमा", "पूर्णिमा", "Purnima"), "a" to L("अमावस्या", "अमावस्या", "Amavasya"),
        "k" to L("खरमास", "खरमास", "Kharmas"), "c" to L("आन", "अन्य", "Other"),
    )

    val mean = mapOf(
        "tithi" to L("चानक दिन। व्रत आ पाबनिक तारीख एहीसँ तय होइत अछि।", "चंद्रमा का दिन। व्रत और पर्व की तारीख़ इसी से तय होती है।", "The lunar day. Vrat and festival dates are set by it."),
        "nak" to L("चान जाहि तारा-समूहमे छथि। मुहूर्त चुनबामे काज अबैत अछि।", "चंद्रमा जिस तारा-समूह में है। मुहूर्त चुनने में काम आता है।", "The star group the Moon is in. Used to pick a muhurat."),
        "yog" to L("सूर्य आ चानक मेल। व्यतीपात आ वैधृतिमे नव काज नहि शुरू करी।", "सूर्य और चंद्रमा का मेल। व्यतीपात और वैधृति में नया काम शुरू नहीं करते।", "A Sun–Moon pairing. New work is not begun in Vyatipata or Vaidhriti."),
        "kar" to L("तिथिक आधा भाग। विष्टि (भद्रा)मे शुभ काज टारल जाइत अछि।", "तिथि का आधा भाग। विष्टि (भद्रा) में शुभ काम टाले जाते हैं।", "Half of a tithi. Good work is put off in Vishti (Bhadra)."),
        "abh" to L("दुपहरियाक आसपासक मुहूर्त: प्रायः सब शुभ काज लेल नीक।", "दोपहर के आसपास का मुहूर्त: लगभग हर शुभ काम के लिए अच्छा।", "The muhurta around midday: good for almost any good work."),
        "bra" to L("सूर्योदयसँ पहिने: पूजा, ध्यान आ पढ़ाइ लेल सबसँ नीक।", "सूर्योदय से पहले: पूजा, ध्यान और पढ़ाई के लिए सबसे अच्छा।", "Before sunrise: best for prayer, meditation and study."),
        "rahu" to L("एहि समयमे नव काज वा यात्रा शुरू नहि करू।", "इस समय नया काम या यात्रा शुरू न करें।", "Don't start new work or a journey in this time."),
        "yama" to L("शुरुआत लेल अशुभ समय।", "शुरुआत के लिए अशुभ समय।", "An unlucky time for beginnings."),
    )

    /** What each weekday is kept for, Sunday first. */
    val vaarMean = listOf(
        L("रवि सूर्यक दिन: अर्घ्य आ स्वास्थ्य लेल नीक।", "रविवार सूर्य का दिन है: अर्घ्य और सेहत के लिए अच्छा।", "Sunday is the Sun's day: good for arghya and for health."),
        L("सोम चानक दिन, शिव पूजाक लेल।", "सोमवार चंद्रमा का दिन है, शिव पूजा के लिए।", "Monday is the Moon's day, kept for Shiv puja."),
        L("मंगल मंगल ग्रहक दिन, हनुमान जीक लेल।", "मंगलवार मंगल का दिन है, हनुमान जी के लिए।", "Tuesday is Mangal's day, kept for Hanuman ji."),
        L("बुध बुध ग्रहक दिन: पढ़ाइ, व्यापार आ गणेश पूजा लेल नीक।", "बुधवार बुध का दिन है: पढ़ाई, व्यापार और गणेश पूजा के लिए अच्छा।", "Wednesday is Budh's day: good for study, trade and Ganesh puja."),
        L("बृहस्पति गुरुक दिन: विद्या आ विष्णु पूजा लेल नीक।", "गुरुवार बृहस्पति का दिन है: विद्या और विष्णु पूजा के लिए अच्छा।", "Thursday is Brihaspati's day: good for learning and Vishnu puja."),
        L("शुक्र शुक्र ग्रहक दिन, भगवती आ लक्ष्मीक लेल।", "शुक्रवार शुक्र का दिन है, देवी और लक्ष्मी के लिए।", "Friday is Shukra's day, kept for the Devi and Lakshmi."),
        L("शनि शनि देवक दिन: दान करू आ हनुमान जीकेँ गोहराउ।", "शनिवार शनि देव का दिन है: दान करें और हनुमान जी से प्रार्थना करें।", "Saturday is Shani's day: give daan and pray to Hanuman ji."),
    )
}

/** Today's deity by weekday (Sunday first): name, symbol, colour, light tint, what to offer. */
internal data class Devta(val name: Localized, val glyph: Glyph, val c: Color, val tint: Color, val offer: Localized)

internal val DEVTA = listOf(
    Devta(L("सूर्य देव", "सूर्य देव", "Surya Dev"), Glyph.SUN, Color(0xFFC76A1E), Color(0xFFFBE3C4), L("जलक अर्घ्य · लाल फूल · गुड़", "जल का अर्घ्य · लाल फूल · गुड़", "Water arghya · red flowers · jaggery")),
    Devta(L("भगवान शिव", "भगवान शिव", "Lord Shiv"), Glyph.TRISHUL, Color(0xFF3E5DA8), Color(0xFFE3E8F8), L("जल, दूध · बेलपत्र", "जल, दूध · बेलपत्र", "Water, milk · bel leaves")),
    Devta(L("हनुमान जी", "हनुमान जी", "Hanuman ji"), Glyph.GADA, Color(0xFFC2451E), Color(0xFFFBE0D2), L("सिन्दूर · लाल फूल · बुनिया", "सिंदूर · लाल फूल · बूंदी", "Sindoor · red flowers · boondi")),
    Devta(L("गणेश जी", "गणेश जी", "Ganesh ji"), Glyph.MODAK, Color(0xFF2F8A57), Color(0xFFE1F1E6), L("दूबि · मोदक", "दूर्वा · मोदक", "Durva grass · modak")),
    Devta(L("श्री विष्णु", "श्री विष्णु", "Shri Vishnu"), Glyph.CHAKRA, Color(0xFFB8860B), Color(0xFFFBEFC8), L("पीयर फूल · चनाक दालि · केरा", "पीले फूल · चने की दाल · केला", "Yellow flowers · chana dal · banana")),
    Devta(L("माँ भगवती", "माँ दुर्गा", "Maa Durga"), Glyph.LOTUS, Color(0xFFB23A58), Color(0xFFF9E0E8), L("लाल चुनरी · अड़हुल · खीर", "लाल चुनरी · गुड़हल · खीर", "Red chunri · hibiscus · kheer")),
    Devta(L("शनि देव · हनुमान जी", "शनि देव · हनुमान जी", "Shani Dev · Hanuman ji"), Glyph.GADA, Color(0xFF4A4A6A), Color(0xFFE6E4EE), L("सरिसोक तेल · कारी तिल", "सरसों का तेल · काले तिल", "Mustard oil · black sesame")),
)

// ───────────────────────── Kharmas ─────────────────────────

/**
 * Kharmas: the solar months of Dhanu (mid-December to mid-January) and Meen (mid-March to mid-April).
 * Each starts on its Sankranti day (solar day 1 in the panchang) and lasts till the day before the next Sankranti.
 */
internal fun Panchang.kharmas(): List<ClosedRange<LocalDate>> {
    val sank = days.values.filter { it.solarDay == 1 }.map { it.date }.sorted()
    return sank.zipWithNext().filter { (a, _) -> a.monthValue == 12 || a.monthValue == 3 }.map { (a, b) -> a..b.minusDays(1) }
}

internal fun List<ClosedRange<LocalDate>>.on(d: LocalDate) = firstOrNull { d in it }

// ───────────────────────── the festival list ─────────────────────────

/** One festival or vrat day. [ty] f festival · v vrat · c other; [tags] add e Ekadashi · p Purnima · a Amavasya · k Kharmas. */
internal data class FItem(
    val date: LocalDate, val ty: Char, val tags: Set<Char>, val title: String, val line: String,
    val glyph: Glyph, val c: Color, val tint: Color,
    val muhurat: String, val vrat: String, val todo: String, val book: String?,
    /** The calendar's dots: one per kind of event on the day. */
    val dots: List<Char>,
    /** How Mithila keeps the day, where the panchang notes have it. */
    val mithila: String? = null,
)

internal fun FItem.passes(f: String) = f == "all" || f.first() in tags

internal fun tyColor(ty: Char) = when (ty) { 'f' -> Color(0xFFC0392B); 'v' -> Color(0xFFC79A45); else -> Color(0xFF8C8FA8) }

/** What a kind of day is: its symbol and colours, a line, the vrat, what to do and its book. */
private class Kind(
    val keys: List<String>, val glyph: Glyph, val c: Long, val tint: Long,
    val line: Localized, val vrat: Localized, val todo: Localized, val book: String?,
    val krishna: Boolean? = null,
)

private val KINDS = listOf(
    Kind(
        listOf("एकादशी"), Glyph.CHAKRA, 0xFFB8860B, 0xFFFBEFC8,
        L("विष्णु भगवानक व्रत; चाउर नहि खाइ", "भगवान विष्णु का व्रत; चावल नहीं खाते", "Vishnu vrat; rice is not eaten"),
        L("दिन भरि उपवास वा फलाहार · चाउर नहि", "दिन भर उपवास या फलाहार · चावल नहीं", "Fast all day or take only fruit and milk · no rice"),
        L("तुलसी, पीयर फूल आ दीपसँ विष्णु पूजा; पारणक समय व्रत खोलू", "तुलसी, पीले फूल और दीपक से विष्णु पूजा; पारण के समय व्रत खोलें", "Vishnu puja with tulsi, yellow flowers and a diya; break the fast at parana time"),
        "vishnu-sahasranama",
    ),
    Kind(
        listOf("प्रदोष"), Glyph.TRISHUL, 0xFF3E5DA8, 0xFFE3E8F8,
        L("साँझमे शिव पूजा", "शाम को शिव पूजा", "Shiv puja at dusk"),
        L("साँझक पूजा धरि व्रत", "शाम की पूजा तक व्रत", "Vrat till the evening puja"),
        L("सूर्यास्तक बाद शिवलिंग पर जल आ बेलपत्र, दीप लेसू", "सूर्यास्त के बाद शिवलिंग पर जल और बेलपत्र, दीपक जलाएँ", "After sunset, water and bel leaves on the Shivling; light a diya"),
        "shiv-chalisa",
    ),
    Kind(
        listOf("चतुर्थी", "चौठ", "गणेश"), Glyph.MODAK, 0xFF2F8A57, 0xFFE1F1E6,
        L("गणेश जीक व्रत; चान देखि कऽ खोलल जाइत अछि", "गणेश जी का व्रत; चाँद देखकर खोला जाता है", "Ganesh ji's vrat, broken after seeing the moon"),
        L("दिन भरि उपवास · चानकेँ अर्घ्य दऽ कऽ भोजन", "दिन भर उपवास · चाँद को अर्घ्य देकर भोजन", "Fast all day · eat after arghya to the moon"),
        L("गणेश जीकेँ दूबि आ मोदक; चान उगलाक बाद अर्घ्य", "गणेश जी को दूर्वा और मोदक; चाँद निकलने के बाद अर्घ्य", "Durva and modak to Ganesh ji; arghya once the moon rises"),
        "ganesh-stuti", krishna = true,
    ),
    Kind(
        listOf("चतुर्थी", "गणेश"), Glyph.MODAK, 0xFF2F8A57, 0xFFE1F1E6,
        L("गणेश जीक पूजाक दिन", "गणेश जी की पूजा का दिन", "A day for Ganesh puja"),
        L("परिवारक परम्परा अनुसार व्रत", "परिवार की परंपरा के अनुसार व्रत", "Vrat as the family keeps it"),
        L("दूबि, लाल फूल आ मोदकसँ गणेश पूजा", "दूर्वा, लाल फूल और मोदक से गणेश पूजा", "Ganesh puja with durva, red flowers and modak"),
        "ganesh-stuti",
    ),
    Kind(
        listOf("पूर्णिमा"), Glyph.KALASH, 0xFFA9761A, 0xFFF7EDD2,
        L("स्नान, दान आ सत्यनारायण कथा", "स्नान, दान और सत्यनारायण कथा", "Holy bath, daan and Satyanarayan katha"),
        L("हल्लुक व्रत अपन इच्छासँ", "हल्का व्रत अपनी इच्छा से", "A light vrat, if one wishes"),
        L("भोरमे स्नान, अन्न वा वस्त्रक दान, साँझमे सत्यनारायण कथा", "सुबह स्नान, अन्न या वस्त्र का दान, शाम को सत्यनारायण कथा", "Morning bath, daan of grain or clothes, Satyanarayan katha in the evening"),
        "satyanarayan-katha",
    ),
    Kind(
        listOf("अमावस्या", "अमावास्या"), Glyph.DIYA, 0xFF6B4FA0, 0xFFECE6F6,
        L("पितरक लेल तर्पण आ दान", "पितरों के लिए तर्पण और दान", "Tarpan and daan for the ancestors"),
        L("व्रत नहि · सात्विक भोजन", "व्रत नहीं · सात्विक भोजन", "No vrat · a simple sattvik meal"),
        L("पितरकेँ जल आ तिल (तर्पण), दान, साँझमे दीप", "पितरों को जल और तिल (तर्पण), दान, शाम को दीपक", "Water and sesame for the ancestors (tarpan), daan, a diya at dusk"),
        null,
    ),
    Kind(
        listOf("संक्रान्ति", "संक्रांति"), Glyph.SUN, 0xFFC76A1E, 0xFFFBE3C4,
        L("सूर्य नव राशिमे; स्नान आ दान", "सूर्य नई राशि में; स्नान और दान", "The Sun moves into a new sign; bath and daan"),
        L("व्रत नहि · स्नान आ दान", "व्रत नहीं · स्नान और दान", "No vrat · holy bath and daan"),
        L("स्नान, सूर्यकेँ अर्घ्य, तिल आ गुड़क दान", "स्नान, सूर्य को अर्घ्य, तिल और गुड़ का दान", "A bath, arghya to the Sun, daan of sesame and jaggery"),
        "aditya-hridayam",
    ),
    Kind(
        listOf("छठ", "सूर्य"), Glyph.SUN, 0xFFC76A1E, 0xFFFBE3C4,
        L("सूर्य उपासनाक पाबनि", "सूर्य उपासना का पर्व", "A festival of Surya worship"),
        L("परिवारक परम्परा अनुसार व्रत", "परिवार की परंपरा के अनुसार व्रत", "Vrat as the family keeps it"),
        L("सूर्यकेँ अर्घ्य, फल आ ठेकुआक प्रसाद", "सूर्य को अर्घ्य, फल और ठेकुआ का प्रसाद", "Arghya to the Sun, fruit and thekua as prasad"),
        "aditya-hridayam",
    ),
    Kind(
        listOf("शिव", "महादेव"), Glyph.TRISHUL, 0xFF3E5DA8, 0xFFE3E8F8,
        L("शिव पूजाक दिन", "शिव पूजा का दिन", "A day for Shiv puja"),
        L("परिवारक परम्परा अनुसार व्रत", "परिवार की परंपरा के अनुसार व्रत", "Vrat as the family keeps it"),
        L("शिवलिंग पर जल, दूध आ बेलपत्र", "शिवलिंग पर जल, दूध और बेलपत्र", "Water, milk and bel leaves on the Shivling"),
        "shiv-chalisa",
    ),
    Kind(
        listOf("दुर्गा", "देवी", "नवरात्र", "भगवती"), Glyph.LOTUS, 0xFFB23A58, 0xFFF9E0E8,
        L("भगवतीक पूजा", "देवी की पूजा", "Puja of the Devi"),
        L("परिवारक परम्परा अनुसार व्रत", "परिवार की परंपरा के अनुसार व्रत", "Vrat as the family keeps it"),
        L("लाल फूल, चुनरी आ दीपसँ देवी पूजा", "लाल फूल, चुनरी और दीपक से देवी पूजा", "Devi puja with red flowers, a chunri and a diya"),
        "durga-saptashati",
    ),
    Kind(
        listOf("सरस्वती", "वसंत"), Glyph.VEENA, 0xFF5A6A9A, 0xFFECEFF7,
        L("विद्याक देवीक पूजा", "विद्या की देवी की पूजा", "Puja of the goddess of learning"),
        L("व्रत नहि", "व्रत नहीं", "No vrat"),
        L("पीयर वस्त्र, पोथी-कलमक पूजा, बैरक भोग", "पीले वस्त्र, किताब-कलम की पूजा, बेर का भोग", "Yellow clothes, puja of books and pens, ber as bhog"),
        null,
    ),
    Kind(
        listOf("हनुमान"), Glyph.GADA, 0xFFC2451E, 0xFFFBE0D2,
        L("हनुमान जीक पूजा", "हनुमान जी की पूजा", "Puja of Hanuman ji"),
        L("परिवारक परम्परा अनुसार व्रत", "परिवार की परंपरा के अनुसार व्रत", "Vrat as the family keeps it"),
        L("सिन्दूर, लाल फूल आ बुनियाक भोग", "सिंदूर, लाल फूल और बूंदी का भोग", "Sindoor, red flowers and boondi as bhog"),
        "hanuman-chalisa",
    ),
)

private val K_BEGIN = L("खरमास शुरू", "खरमास शुरू", "Kharmas begins")
private val K_BEGIN_LINE = L("एक मास धरि विवाह, गृह प्रवेश नहि", "एक महीने विवाह, गृह प्रवेश नहीं", "No weddings or griha pravesh for a month")
private val K_BEGIN_TODO = L("पूजा, दान आ सूर्य उपासना होइत रहत", "पूजा, दान और सूर्य उपासना होती रहती है", "Puja, daan and Surya worship go on as usual")
private val K_END = L("खरमास खतम", "खरमास खत्म", "Kharmas ends")
private val K_END_LINE = L("विवाह सन शुभ काज फेर शुरू", "विवाह जैसे शुभ काम फिर शुरू", "Weddings and other good work can begin again")
private val NO_VRAT = L("व्रत नहि", "व्रत नहीं", "No vrat")
private val FAMILY = L("परिवारक परम्परा अनुसार व्रत", "परिवार की परंपरा के अनुसार व्रत", "Vrat as the family keeps it")
private val HOME_PUJA = L("घरमे दीप, फूल आ प्रसादसँ पूजा", "घर पर दीपक, फूल और प्रसाद से पूजा", "Puja at home with a diya, flowers and prasad")
private val OTHER_ART = Triple(Glyph.DIYA, 0xFFA0522D, 0xFFF8E9CF)

private fun pujaWorthy(e: PEvent): Boolean {
    val h = e.t.hi.orEmpty()
    return e.c == "puja" && listOf("पूर्णिमा", "अमावस्या", "अमावास्या", "संक्रान्ति", "संक्रांति", "पूजा", "जयंती", "जयन्ती").any { it in h }
}

private fun kindOf(x: PDay, hi: String): Kind? = KINDS.firstOrNull { k -> k.keys.any { it in hi } && (k.krishna == null || k.krishna == !x.shukla) }

/** "सुबह 10:25", tomorrow's times marked. */
internal fun tillText(abs: Int, lang: String): String =
    if (abs >= 1440) P13.tillNext(clockText(abs - 1440, lang), lang) else P13.till(clockText(abs, lang), lang)

/** The muhurat line of a festival: moonrise for a Sankashti, sunset for Pradosh, parana for an Ekadashi, else the tithi's span. */
private fun muhuratOf(p: Panchang, x: PDay, kind: Kind?, sky: (PDay) -> SkyDay, lang: String): String {
    val hi = kind?.keys?.firstOrNull().orEmpty()
    if (kind?.krishna == true) sky(x).moonrise?.let { mr ->
        return when (lang) { "en" -> "Moonrise ${clockText(mr, lang)}; arghya after it"; "mai" -> "चन्द्रोदय ${clockText(mr, lang)}, तकर बाद अर्घ्य"; else -> "चंद्रोदय ${clockText(mr, lang)}, इसके बाद अर्घ्य" }
    }
    if (hi == "प्रदोष") return when (lang) { "en" -> "Puja after sunset (${clockText(x.sunset, lang)})"; "mai" -> "सूर्यास्त (${clockText(x.sunset, lang)}) क बाद पूजा"; else -> "सूर्यास्त (${clockText(x.sunset, lang)}) के बाद पूजा" }
    if (hi == "एकादशी") {
        (1..2).firstNotNullOfOrNull { n -> p.day(x.date.plusDays(n.toLong()))?.takeIf { d -> d.events.any { it.c == "parana" } } }?.let { pd ->
            val at = pd.events.first { it.c == "parana" }.at.firstOrNull()
            val w = dateLabel(pd.date, lang)
            val t = clockText(at ?: pd.sunrise, lang)
            return when (lang) { "en" -> "Parana ${w}, after $t"; "mai" -> "पारण $w, $t क बाद"; else -> "पारण $w, $t के बाद" }
        }
    }
    if (hi == "पूर्णिमा" || hi == "संक्रान्ति" || hi == "अमावस्या") return when (lang) {
        "en" -> "Bath and daan from sunrise (${clockText(x.sunrise, lang)})"; "mai" -> "सूर्योदय (${clockText(x.sunrise, lang)}) सँ स्नान-दान"; else -> "सूर्योदय (${clockText(x.sunrise, lang)}) से स्नान-दान"
    }
    val end = x.tithiEndAbs
    return if (end != null) "${x.tithi.pick(lang)} ${tillText(end, lang)}" else "${x.tithi.pick(lang)} · ${P13.abhijitS.pick(lang)} ${hmRange(x.abhijit)}"
}

/**
 * Every day of the edition with a festival, a vrat, a notable puja, or the start or end of Kharmas,
 * written out in [lang]. [sky] gives the worked-out times of a day (moonrise for a Sankashti).
 */
internal fun festItems(p: Panchang, kh: List<ClosedRange<LocalDate>>, lang: String, sky: (PDay) -> SkyDay): List<FItem> =
    p.days.values.sortedBy { it.date }.mapNotNull { x ->
        val fest = x.events.filter { it.c == "fest" }
        val vrat = x.events.filter { it.c == "vrat" }
        val puja = x.events.filter { pujaWorthy(it) }
        val kBegin = kh.any { it.start == x.date }
        val kEnd = kh.any { it.endInclusive.plusDays(1) == x.date }
        val heads = fest.ifEmpty { vrat }.ifEmpty { puja }
        if (heads.isEmpty() && !kBegin && !kEnd) return@mapNotNull null
        val ty = if (fest.isNotEmpty()) 'f' else if (vrat.isNotEmpty()) 'v' else 'c'
        val allHi = (fest + vrat + puja).joinToString(" ") { it.t.hi.orEmpty() }
        val kind = kindOf(x, allHi)
        val tags = mutableSetOf(ty)
        if ("एकादशी" in allHi) tags += 'e'
        if (x.tithiN == 15 || "पूर्णिमा" in allHi) tags += 'p'
        if (x.tithiN == 30 || "अमावस्या" in allHi || "अमावास्या" in allHi) tags += 'a'
        if (kBegin || kEnd) tags += 'k'
        val names = (heads.map { it.t.pick(lang).short() } + listOfNotNull(if (kBegin) K_BEGIN.pick(lang) else null, if (kEnd) K_END.pick(lang) else null))
            .distinct().sortedByDescending { it.length }.take(2)
        // "Sankranti" alone says little when the festival's own name is there: the longer names come first, then the kharmas note last
        val title = names.sortedBy { if (it == K_BEGIN.pick(lang) || it == K_END.pick(lang)) 1 else 0 }.joinToString(" · ")
        val info = FEST_INFO[x.date]
        val others = (fest + vrat + puja + x.events.filter { it.c == "snan" }).map { it.t.pick(lang).short() }.distinct().filter { it !in names }
        val line = when {
            kBegin && kind == null -> K_BEGIN_LINE.pick(lang)
            kEnd -> (kind?.line?.pick(lang)?.let { "$it · " }.orEmpty()) + K_END_LINE.pick(lang)
            kind != null -> kind.line.pick(lang) + if (kBegin) " · " + K_BEGIN_LINE.pick(lang) else ""
            others.isNotEmpty() -> others.take(2).joinToString(" · ")
            else -> x.title(lang)
        }
        val art = kind?.let { Triple(it.glyph, it.c, it.tint) } ?: OTHER_ART
        FItem(
            date = x.date, ty = ty, tags = tags, title = title.ifEmpty { x.title(lang) }, line = line,
            glyph = art.first, c = Color(art.second), tint = Color(art.third),
            muhurat = muhuratOf(p, x, kind, sky, lang),
            vrat = (kind?.vrat ?: if (vrat.isNotEmpty()) FAMILY else NO_VRAT).pick(lang),
            todo = info?.steps?.joinToString(" · ") { it.second.pick(lang).removeSuffix("।").removeSuffix(".") }
                ?: kind?.todo?.pick(lang)
                ?: (if (kBegin) K_BEGIN_TODO.pick(lang) else others.take(3).joinToString(" · ").ifEmpty { HOME_PUJA.pick(lang) }),
            book = info?.bookId ?: kind?.book,
            mithila = info?.mithila?.pick(lang),
            dots = listOfNotNull(if (fest.isNotEmpty()) 'f' else null, if (vrat.isNotEmpty()) 'v' else null, if (puja.isNotEmpty() || kBegin || kEnd) 'c' else null),
        )
    }

/** The months the festival tabs offer: this month and the next two that the edition covers. */
internal fun festMonths(p: Panchang, today: LocalDate): List<YearMonth> {
    val m0 = YearMonth.from(today)
    return (0L..2L).map { m0.plusMonths(it) }.filter { m -> p.days.keys.any { YearMonth.from(it) == m } }
}

// ───────────────────────── about the day ─────────────────────────

internal data class About(val title: String, val text: String, val good: String, val avoid: String)

/** The "About today" card: what the day is, in a few plain sentences, and what is good or best avoided. */
internal fun aboutDay(p: Panchang, x: PDay, item: FItem?, kh: ClosedRange<LocalDate>?, lang: String): About {
    val s = mutableListOf<String>()
    item?.let { s += it.line }
    val next = p.day(x.date.plusDays(1))
    val end = x.tithiEndAbs
    s += when {
        end != null && next != null && end < 1440 -> when (lang) {
            "en" -> "${x.tithi.pick(lang)} runs till ${clockText(end, lang)}, then ${next.tithi.pick(lang)} begins"
            "mai" -> "${x.tithi.pick(lang)} ${clockText(end, lang)} धरि, तकर बाद ${next.tithi.pick(lang)}"
            else -> "${x.tithi.pick(lang)} ${clockText(end, lang)} तक है, फिर ${next.tithi.pick(lang)} शुरू"
        }
        else -> when (lang) {
            "en" -> "${x.tithi.pick(lang)} of ${x.paksha.pick(lang).short()} holds all day"
            "mai" -> "${x.paksha.pick(lang).short()}क ${x.tithi.pick(lang)} भरि दिन"
            else -> "${x.paksha.pick(lang).short()} की ${x.tithi.pick(lang)} पूरे दिन है"
        }
    }
    if (kh != null) s += when (lang) {
        "en" -> "Kharmas is on, so weddings, griha pravesh and mundan are not done; puja and daan are good"
        "mai" -> "खरमास चलि रहल अछि, तैँ विवाह, गृह प्रवेश आ मुंडन नहि होइत अछि; पूजा आ दान शुभ"
        else -> "खरमास चल रहा है, इसलिए विवाह, गृह प्रवेश और मुंडन नहीं होते; पूजा और दान शुभ हैं"
    }
    x.cautions().forEach { c ->
        val n = c.e.n?.pick(lang)?.short().orEmpty()
        s += when (lang) {
            "en" -> "$n ${cautionText(c.e, lang)}: don't begin good work then"
            "mai" -> "$n ${cautionText(c.e, lang)}: ओहि बीच शुभ काज शुरू नहि करू"
            else -> "$n ${cautionText(c.e, lang)}: उस बीच शुभ काम शुरू न करें"
        }
    }
    val muh = x.events.filter { it.c == "muhurat" }.map { it.t.pick(lang).short().replace(Regex("(?i)\\s*muhurat|\\s*मुहूर्त"), "") }
    if (muh.isNotEmpty()) s += when (lang) {
        "en" -> "A good day for: ${muh.joinToString(", ")}"
        "mai" -> "एहि लेल शुभ दिन: ${muh.joinToString(", ")}"
        else -> "इनके लिए शुभ दिन: ${muh.joinToString(", ")}"
    }
    val stop = if (lang == "en") "." else "।"
    val good = when {
        muh.isNotEmpty() -> muh.take(2).joinToString(" · ")
        kh != null || item?.tags?.any { it == 'p' || it == 'a' } == true -> L("पूजा · दान · अर्घ्य", "पूजा · दान · अर्घ्य", "Puja · daan · arghya").pick(lang)
        else -> L("पूजा · दान", "पूजा · दान", "Puja · daan").pick(lang)
    }
    val avoid = when {
        kh != null -> L("विवाह · गृह प्रवेश", "विवाह · गृह प्रवेश", "Wedding · griha pravesh").pick(lang)
        x.cautions().isNotEmpty() -> L("${x.cautions().first().e.n?.pick("mai")?.short().orEmpty()}मे नव काज", "${x.cautions().first().e.n?.pick("hi")?.short().orEmpty()} में नया काम", "New work in ${x.cautions().first().e.n?.pick("en")?.short().orEmpty()}").pick(lang)
        else -> L("राहु कालमे नव काज", "राहु काल में नया काम", "New work in Rahu kaal").pick(lang)
    }
    return About(item?.title ?: x.title(lang), s.joinToString("$stop ") + stop, good, avoid)
}
