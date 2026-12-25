package com.vidhilok.feature.home

import java.time.LocalDate

/*
 * Every word the Panchang tab (design v23) says, in Maithili, Hindi and English. Our own plain
 * wording; a Panditji is to check it. Names of tithis, nakshatras and festivals come from the data.
 */

private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)

/** Words and numbers in one language: `t("मैथिली", "हिन्दी", "English")`. */
internal class PanTx(val lang: String) {
    val en = lang == "en"
    operator fun invoke(mai: String, hi: String, en: String) = when (lang) { "en" -> en; "mai" -> mai; else -> hi }
    operator fun invoke(l: Localized) = l.pick(lang)

    /** The full stop. */
    val stop = if (en) "." else "।"
    fun n(v: Int) = digits(v.toString())
    fun digits(s: String) = if (en) s else buildString { s.forEach { append(if (it in '0'..'9') "०१२३४५६७८९"[it - '0'] else it) } }

    fun clock(m: Int) = digits(clockText(m, lang))
    fun span(s: PanSpan): String {
        val a = clock(s.a)
        // "9:10 – 10:25 am": the half of the day is said once
        return if (en && Math.floorMod(s.a, 1440) / 720 == Math.floorMod(s.z, 1440) / 720) "${a.dropLast(3)} – ${clock(s.z)}"
        else { val z = clock(s.z); if (!en && a.substringBefore(' ') == z.substringBefore(' ')) "$a – ${z.substringAfter(' ')}" else "$a – $z" }
    }

    /** "till 9:10 am", "till 2:40 am tomorrow"; empty when not known. */
    fun till(m: Int?): String = when {
        m == null -> ""
        m >= 1440 -> clock(m - 1440).let { invoke("काल्हि $it धरि", "कल $it तक", "till $it tomorrow") }
        else -> clock(m).let { invoke("$it धरि", "$it तक", "till $it") }
    }

    fun date(d: LocalDate) = digits(dateLabel(d, lang))
    fun month(m: Int) = monthName(m, if (en) "enFull" else lang)
    fun weekday(d: LocalDate) = PanWords.WEEK[d.sundayIndex()].pick(lang)
    fun week(d: LocalDate) = weekShort(lang)[d.sundayIndex()]

    /** "शुक्रवार, २५ दिसंबर २०२६". */
    fun full(d: LocalDate) = "${weekday(d)}, ${n(d.dayOfMonth)} ${month(d.monthValue)} ${n(d.year)}"

    fun tithi(x: PanDay) = x.x.tithi.pick(lang)
    fun nak(x: PanDay) = PanWords.NAK[x.nak].name.pick(lang)
    fun yoga(x: PanDay) = Sky.YOGA[x.yoga].pick(lang)
    fun karana(x: PanDay) = Sky.KARANA[x.karana.index].pick(lang)
    fun lunarMonth(x: PanDay) = x.x.month.pick(lang).short()
    private fun paksha(x: PanDay) = if (x.x.shukla) invoke("शुक्ल", "शुक्ल", "Shukla") else invoke("कृष्ण", "कृष्ण", "Krishna")

    /** "शुक्ल एकादशी", or just "पूर्णिमा". */
    fun tithiFull(x: PanDay) = if (x.t == 15 || x.t == 30) tithi(x) else "${paksha(x)} ${tithi(x)}"
    fun lunarDate(x: PanDay) = "${lunarMonth(x)} ${tithiFull(x)}"
    fun name(s: PanSpecial) = s.name.pick(lang)
    fun dir(d: PanDir) = PanWords.DIR.getValue(d).pick(lang)
    fun days(n: Int) = if (n == 1) invoke("१ दिन", "१ दिन", "1 day") else invoke("${n(n)} दिन", "${n(n)} दिन", "$n days")
}

/** Whose a festival or vrat is, in a line, and what to do. */
internal class PanKind(val key: Regex, val god: PanGod, val line: Localized, val todo: Localized)

/** A nakshatra: its name, its sign and how many stars it is drawn with. */
internal class PanNak(val name: Localized, val sign: Localized, val stars: Int)

private fun K(key: String, god: PanGod, line: Localized, todo: Localized) = PanKind(Regex(key), god, line, todo)

/** Looked through in order; the first match is the festival's kind. */
private val PAN_KINDS = listOf(
    K("सरस्वती|वसंत", PanGod.SARASWATI, L("विद्याक देवीक पूजा", "विद्या की देवी की पूजा", "Puja of the goddess of learning"), L("पीयर वस्त्र, किताब-कलमक पूजा", "पीले वस्त्र, किताब-कलम की पूजा", "Yellow clothes, puja of books and pens")),
    K("संक्रांति|संक्रान्ति|सतुआन", PanGod.SURYA, L("सूर्य नव राशिमे", "सूर्य नई राशि में", "The Sun enters a new sign"), L("स्नान, सूर्यकेँ अर्घ्य, तिल आ गुड़क दान", "स्नान, सूर्य को अर्घ्य, तिल और गुड़ का दान", "Bath, arghya to the Sun, daan of sesame and jaggery")),
    K("छठ|रवि ?व्रत|सप्तमी|सूर्य", PanGod.SURYA, L("सूर्यक उपासना", "सूर्य उपासना", "Worship of the Sun"), L("सूर्यकेँ अर्घ्य, फल आ ठकुआ", "सूर्य को अर्घ्य, फल और ठेकुआ", "Arghya to the Sun, fruit and thekua")),
    K("शिवरात्रि|प्रदोष|नरक निवारण|श्रावण सोम", PanGod.SHIV, L("शिव पूजा", "शिव पूजा", "Shiv puja"), L("सूर्यास्तक बाद जल आ बेलपत्र, दीप जराउ", "सूर्यास्त के बाद जल और बेलपत्र, दीपक जलाएँ", "After sunset, water and bel leaves; light a diya")),
    K("एकादशी", PanGod.VISHNU, L("भगवान विष्णुक व्रत", "भगवान विष्णु का व्रत", "Vishnu ji’s vrat"), L("उपवास वा फलाहार, चाउर नहि; तुलसीसँ पूजा", "उपवास या फलाहार, चावल नहीं; तुलसी से पूजा", "Fast or take fruit, no rice; puja with tulsi")),
    K("अक्षय नवमी|अनन्त चतुर्दशी|अनंत चतुर्दशी", PanGod.VISHNU, L("भगवान विष्णुक पूजा", "भगवान विष्णु की पूजा", "Puja of Vishnu ji"), L("तुलसी, पीयर फूल आ दान", "तुलसी, पीले फूल और दान", "Tulsi, yellow flowers and daan")),
    K("चतुर्थी|गणेश|चौरचन|चौठ", PanGod.GANESH, L("गणेश जीक व्रत", "गणेश जी का व्रत", "Ganesh ji’s vrat"), L("दूबि आ मोदक; चानकेँ अर्घ्य", "दूर्वा और मोदक; चाँद को अर्घ्य", "Durva and modak; arghya to the Moon")),
    K("जन्माष्टमी|होली|होलिका|इन्द्र|गीता|गोवर्धन", PanGod.KRISHNA, L("श्रीकृष्णक पाबनि", "श्रीकृष्ण का पर्व", "Shri Krishna’s festival"), L("माखन-मिश्रीक भोग, भजन", "माखन-मिश्री का भोग, भजन", "Butter and mishri as bhog, bhajans")),
    K("राम ?नवमी|विवाह पंचमी|जानकी", PanGod.RAM, L("श्रीराम आ सीता जीक पाबनि", "श्रीराम और सीता जी का पर्व", "Festival of Shri Ram and Sita ji"), L("रामचरितमानसक पाठ, मन्दिर दर्शन", "रामचरितमानस का पाठ, मंदिर दर्शन", "Read the Ramcharitmanas, visit a temple")),
    K("दीपावली|दियाबाती|दीयाबाती|धनतेरस|कोजागरा", PanGod.LAKSHMI, L("माँ लक्ष्मीक पूजा", "माँ लक्ष्मी की पूजा", "Puja of Maa Lakshmi"), L("घरक सफाइ, दीप, लक्ष्मी पूजा", "घर की सफ़ाई, दीपक, लक्ष्मी पूजा", "Clean the home, light diyas, Lakshmi puja")),
    K("नवरात्र|दुर्गा|अष्टमी|नवमी|दशमी|काली|कलश|निशा|बेल ?नौती|देवी", PanGod.DURGA, L("भगवतीक पूजा", "देवी की पूजा", "Puja of the Devi"), L("लाल फूल, चुनरी आ दीपसँ भगवतीक पूजा", "लाल फूल, चुनरी और दीपक से देवी पूजा", "Devi puja with red flowers, chunri and a diya")),
    K("पूर्णिमा", PanGod.SATYA, L("स्नान, दान आ कथा", "स्नान, दान और कथा", "Holy bath, daan and katha"), L("भोरमे स्नान, दान, साँझमे सत्यनारायण कथा", "सुबह स्नान, दान, शाम को सत्यनारायण कथा", "Morning bath, daan, Satyanarayan katha at dusk")),
    K("अमावस्या|अमावास्या|पितृ", PanGod.SHIV, L("पितरक लेल", "पितरों के लिए", "For the ancestors"), L("जल आ तिलसँ तर्पण, दान, साँझमे दीप", "जल और तिल से तर्पण, दान, शाम को दीपक", "Tarpan with water and sesame, daan, a diya at dusk")),
    K("हनुमान", PanGod.HANUMAN, L("हनुमान जीक पूजा", "हनुमान जी की पूजा", "Puja of Hanuman ji"), L("सिन्दूर, बुनिया, हनुमान चालीसा", "सिंदूर, बूंदी, हनुमान चालीसा", "Sindoor, boondi, Hanuman Chalisa")),
    K("विष्णु|अनंत|अनन्त|अक्षय|जगन्नाथ", PanGod.VISHNU, L("भगवान विष्णुक पूजा", "भगवान विष्णु की पूजा", "Puja of Vishnu ji"), L("तुलसी, पीयर फूल आ दान", "तुलसी, पीले फूल और दान", "Tulsi, yellow flowers and daan")),
)

internal fun panKind(hi: String): PanKind? = PAN_KINDS.firstOrNull { it.key.containsMatchIn(hi) }

internal object PanWords {
    /** Weekdays, Sunday first. */
    val WEEK = listOf(
        L("रवि दिन", "रविवार", "Sunday"), L("सोम दिन", "सोमवार", "Monday"), L("मंगल दिन", "मंगलवार", "Tuesday"), L("बुध दिन", "बुधवार", "Wednesday"),
        L("बृहस्पति दिन", "गुरुवार", "Thursday"), L("शुक्र दिन", "शुक्रवार", "Friday"), L("शनि दिन", "शनिवार", "Saturday"),
    )

    /** What each weekday is for. */
    val VAAR = listOf(
        L("जलक अर्घ्य दिअ। स्वास्थ्य आ नव ऊर्जाक दिन।", "जल का अर्घ्य दें। सेहत और नई ऊर्जा का दिन।", "Offer water to the Sun. A day for health and energy."),
        L("शिवलिंग पर जल आ बेलपत्र। मनक शान्तिक दिन।", "शिवलिंग पर जल और बेलपत्र। मन की शांति का दिन।", "Water and bel leaves for Shiv ji. A day for peace of mind."),
        L("हनुमान चालीसा आ सिन्दूर। साहसक दिन। मुंडन आ विवाह नहि होइत अछि।", "हनुमान चालीसा और सिंदूर। साहस का दिन। मुंडन और विवाह नहीं होते।", "Hanuman Chalisa and sindoor. A day for courage. Not for mundan or weddings."),
        L("दूबि आ मोदक। पढ़ाइ, हिसाब आ व्यापारक दिन।", "दूर्वा और मोदक। पढ़ाई, हिसाब और व्यापार का दिन।", "Durva grass and modak. A day for study, accounts and trade."),
        L("पीयर फूल आ चनाक दालि। गुरु, विद्या आ दानक दिन।", "पीले फूल और चने की दाल। गुरु, विद्या और दान का दिन।", "Yellow flowers and chana dal. A day for teachers, learning and daan."),
        L("लाल चुनरी, अड़हुल आ खीर। भगवतीक पूजा आ घरक सुख-शान्तिक दिन।", "लाल चुनरी, गुड़हल और खीर। देवी पूजा और घर की सुख-शांति का दिन।", "Red chunri, hibiscus and kheer. A day for Devi puja and the home."),
        L("शनि देवकेँ सरिसोक तेल, हनुमान जीसँ प्रार्थना। सेवा आ दानक दिन।", "शनि देव को सरसों का तेल, हनुमान जी से प्रार्थना। सेवा और दान का दिन।", "Mustard oil for Shani dev, prayer to Hanuman ji. A day for service and daan."),
    )

    class Limb(val name: Localized, val what: Localized)

    val LIMB = listOf(
        Limb(L("तिथि", "तिथि", "Tithi"), L("चानक दिन", "चाँद का दिन", "The Moon’s day")),
        Limb(L("वार", "वार", "Vaar"), L("सप्ताहक दिन", "सप्ताह का दिन", "The weekday")),
        Limb(L("नक्षत्र", "नक्षत्र", "Nakshatra"), L("चानक घर", "चाँद का घर", "The Moon’s house")),
        Limb(L("योग", "योग", "Yoga"), L("सूर्य आ चानक मेल", "सूर्य और चाँद का मेल", "Sun and Moon together")),
        Limb(L("करण", "करण", "Karana"), L("आधा तिथि", "आधी तिथि", "Half a tithi")),
    )

    private fun N(hi: String, en: String, mai: String, sHi: String, sEn: String, n: Int) = PanNak(L(hi, hi, en), L(mai, sHi, sEn), n)
    val NAK = listOf(
        N("अश्विनी", "Ashwini", "घोड़ाक मुँह", "घोड़े का मुख", "a horse’s head", 3), N("भरणी", "Bharani", "पात्र", "पात्र", "a vessel", 3),
        N("कृत्तिका", "Krittika", "आगिक लौ", "अग्नि की लौ", "a flame", 6), N("रोहिणी", "Rohini", "रथ", "रथ", "a chariot", 5),
        N("मृगशिरा", "Mrigashira", "हरिणक माथ", "हिरण का सिर", "a deer’s head", 3), N("आर्द्रा", "Ardra", "बुन्न", "बूँद", "a drop", 1),
        N("पुनर्वसु", "Punarvasu", "तरकस", "तरकश", "a quiver of arrows", 4), N("पुष्य", "Pushya", "फूल", "फूल", "a flower", 3),
        N("आश्लेषा", "Ashlesha", "कुंडली मारने साँप", "कुंडली मारे सर्प", "a coiled serpent", 5), N("मघा", "Magha", "सिंहासन", "सिंहासन", "a throne", 5),
        N("पूर्वा फाल्गुनी", "Purva Phalguni", "झूला", "झूला", "a swing bed", 2), N("उत्तरा फाल्गुनी", "Uttara Phalguni", "पलंग", "पलंग", "a bed", 2),
        N("हस्त", "Hasta", "हाथ", "हाथ", "an open hand", 5), N("चित्रा", "Chitra", "मोती", "मोती", "a pearl", 1),
        N("स्वाती", "Swati", "नव कोंपल", "नई कोंपल", "a young shoot", 1), N("विशाखा", "Vishakha", "तोरण", "तोरण", "a decorated gateway", 4),
        N("अनुराधा", "Anuradha", "कमल", "कमल", "a lotus", 4), N("ज्येष्ठा", "Jyeshtha", "छत्र", "छत्र", "an umbrella", 3),
        N("मूल", "Mula", "जड़ि", "जड़ें", "roots", 9), N("पूर्वाषाढ़ा", "Purva Ashadha", "पंखा", "पंखा", "a fan", 4),
        N("उत्तराषाढ़ा", "Uttara Ashadha", "हाथीक दाँत", "हाथी दाँत", "an elephant’s tusk", 4), N("श्रवण", "Shravana", "कान", "कान", "an ear", 3),
        N("धनिष्ठा", "Dhanishtha", "मृदंग", "मृदंग", "a drum", 4), N("शतभिषा", "Shatabhisha", "घेरा", "घेरा", "a circle", 9),
        N("पूर्वा भाद्रपद", "Purva Bhadrapada", "तरुआरि", "तलवार", "a sword", 2), N("उत्तरा भाद्रपद", "Uttara Bhadrapada", "जौआँ", "युगल", "twins", 2),
        N("रेवती", "Revati", "माछ", "मछली", "a fish", 7),
    )

    /** By [PanDay.travel]. */
    val TRAVEL = listOf(
        L("यात्रा टारू", "यात्रा टालें", "Put off journeys"), L("यात्राक लेल सामान्य", "यात्रा के लिए सामान्य", "Fair for a journey"),
        L("यात्राक लेल बहुत नीक", "यात्रा के लिए बहुत अच्छा", "Very good for a journey"),
    )

    /** The nature of each yoga. */
    val YOGA_NATURE = listOf(
        L("सहारा", "सहारा", "support"), L("प्रेम", "प्रेम", "affection"), L("दीर्घ आयु", "लम्बी आयु", "long life"), L("सौभाग्य", "सौभाग्य", "good fortune"),
        L("शोभा", "शोभा", "beauty"), L("पैघ बाधा", "बड़ी बाधा", "a great knot"), L("नीक कर्म", "अच्छे कर्म", "good deeds"), L("धैर्य", "धैर्य", "patience"),
        L("काँट", "काँटा", "a thorn"), L("गेंठ", "गाँठ", "a knot"), L("बढ़ोतरी", "बढ़त", "growth"), L("अटल", "अटल", "steadiness"),
        L("रुकावट", "रुकावट", "a setback"), L("आनन्द", "आनन्द", "joy"), L("कठोरता", "कठोरता", "hardness"), L("सफलता", "सफलता", "success"),
        L("उलट-फेर", "उलट-फेर", "upset"), L("सुख", "सुख", "comfort"), L("रोक", "रोक", "a bar"), L("कल्याण", "कल्याण", "well-being"),
        L("पूर्णता", "पूर्णता", "completion"), L("साध्य काज", "साध्य काम", "the achievable"), L("शुभ", "शुभ", "goodness"), L("इजोत", "उजाला", "brightness"),
        L("ज्ञान", "ज्ञान", "wisdom"), L("नेतृत्व", "नेतृत्व", "leadership"), L("बिखराव", "बिखराव", "scattering"),
    )

    /** What each karana is for, by [Sky.KARANA] index. */
    val KARANA_FOR = listOf(
        L("मासमे एक बेर। शान्त काज आ पूजा।", "महीने में एक बार। शांत काम और पूजा।", "Once a month. For calm work and puja."),
        L("स्वास्थ्य आ रोजक काज।", "सेहत और रोज़ के काम।", "For health and daily work."),
        L("पढ़ाइ आ पूजा-पाठ।", "पढ़ाई और पूजा-पाठ।", "For study and prayer."),
        L("मित्रता आ मेल-जोल।", "मित्रता और मेल-जोल।", "For friendship and meeting people."),
        L("घर आ परिवारक काज।", "घर और परिवार के काम।", "For work at home and with family."),
        L("खेती, बीया आ नींवक काज।", "खेती, बीज और नींव के काम।", "For farming, sowing and foundations."),
        L("कीन-बेच आ व्यापार।", "ख़रीद-बिक्री और व्यापार।", "For buying, selling and trade."),
        L("यैह भद्रा थिक। शुभ काज एकर बाद करू।", "यही भद्रा है। शुभ काम इसके बाद करें।", "This is Bhadra. Do auspicious work after it ends."),
        L("मासमे एक बेर। दबाइ आ उपचार।", "महीने में एक बार। दवा और उपचार।", "Once a month. For medicine and healing."),
        L("मासमे एक बेर। गौ सेवा आ पितरक काज।", "महीने में एक बार। गौ सेवा और पितरों का काम।", "Once a month. For serving cows and ancestors."),
        L("मासमे एक बेर। नव शुरुआत नहि।", "महीने में एक बार। नई शुरुआत नहीं।", "Once a month. Not for beginnings."),
    )

    val WORK = mapOf(
        PanWork.TRAVEL to L("यात्रा", "यात्रा", "Journey"), PanWork.BUY to L("कीनब", "ख़रीदारी", "Buying"),
        PanWork.NAYA to L("नव काज", "नया काम", "New work"), PanWork.VIVAH to L("विवाह", "विवाह", "Wedding"), PanWork.GRIHA to L("गृह प्रवेश", "गृह प्रवेश", "New home"),
        PanWork.MUNDAN to L("मुंडन", "मुंडन", "Mundan"), PanWork.JANEU to L("उपनयन", "जनेऊ", "Janeu"), PanWork.GAUNA to L("द्विरागमन", "द्विरागमन", "Gauna"),
    )

    val DIR = mapOf(
        PanDir.N to L("उत्तर", "उत्तर", "North"), PanDir.E to L("पूब", "पूर्व", "East"), PanDir.S to L("दक्षिण", "दक्षिण", "South"), PanDir.W to L("पच्छिम", "पश्चिम", "West"),
    )
}

internal fun PanTx.why(y: PanWhy, x: PanDay): Pair<Int, String> {
    val t = this
    val day = weekday(x.date)
    return when (y) {
        PanWhy.KHAR -> {
            val end = x.khar?.endInclusive?.let { date(it) }.orEmpty()
            0 to t("खरमास $end धरि अछि। एहिमे पैघ शुभ काज नहि होइत अछि।", "खरमास $end तक है। इसमें बड़े शुभ काम नहीं होते।", "Kharmas runs till $end. Big auspicious events wait till it ends.")
        }
        PanWhy.LIST -> 0 to t("मिथिला पंचांगक शुभ तारीखमे ई दिन नहि अछि।", "मिथिला पंचांग की शुभ तारीख़ों में यह दिन नहीं है।", "This day is not among the Mithila Panchang’s dates for it.")
        PanWhy.QUIET -> 0 to t("$day आ ${tithi(x)}क मेल नव काजक लेल टारल जाइत अछि।", "$day और ${tithi(x)} का मेल नए काम के लिए टाला जाता है।", "${tithi(x)} on a $day is avoided for new things.")
        PanWhy.PLAIN -> 1 to t("तिथि आ वार सामान्य अछि।", "तिथि और वार सामान्य हैं।", "The tithi and weekday are ordinary together.")
        PanWhy.SIDDHA -> 2 to t("$day आ ${tithi(x)}: सिद्ध योग।", "$day और ${tithi(x)}: सिद्ध योग।", "${tithi(x)} on a $day makes a Siddha day.")
        PanWhy.AMRIT -> 2 to t("$day आ ${tithi(x)}: अमृत योग।", "$day और ${tithi(x)}: अमृत योग।", "${tithi(x)} on a $day makes an Amrit day.")
        PanWhy.YOGA -> {
            val end = till(x.sky.yogaEnd)
            0 to t("${yoga(x)} योग $end अछि। तकर बाद करू।", "${yoga(x)} योग $end है। उसके बाद करें।", "${yoga(x)} yoga runs $end. Do it after that.")
        }
        PanWhy.BHADRA -> 1 to t("एहि दिन भद्रा अछि। नीचाँक समयमे ओ हटा देल गेल अछि।", "इस दिन भद्रा है। नीचे के समय में वह हटा दी गई है।", "There is Bhadra on this day. The hours below leave it out.")
        PanWhy.NAK_YES -> 2 to t("${nak(x)} नक्षत्र यात्राक लेल बहुत नीक अछि।", "${nak(x)} नक्षत्र यात्रा के लिए बहुत अच्छा है।", "${nak(x)} nakshatra is very good for a journey.")
        PanWhy.NAK_MID -> 1 to t("${nak(x)} नक्षत्र यात्राक लेल सामान्य अछि।", "${nak(x)} नक्षत्र यात्रा के लिए सामान्य है।", "${nak(x)} nakshatra is fair for a journey.")
        PanWhy.NAK_NO -> 0 to t("${nak(x)} नक्षत्रमे यात्रा टारल जाइत अछि। जरूरी हो तँ शुभ समयमे निकलू।", "${nak(x)} नक्षत्र में यात्रा टाली जाती है। ज़रूरी हो तो शुभ समय में निकलें।", "Journeys are usually put off in ${nak(x)} nakshatra. If you must go, leave in a good hour.")
    }
}
