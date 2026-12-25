package com.vidhilok.feature.home

import java.time.LocalDate

/*
 * What the Panchang tells a family in plain words (design v23): the day's name, what to do, what to
 * avoid, the day in two sentences, and the five limbs as five steps. Everything is read from
 * [PanBook]; the wording is our own and a Panditji is to check it.
 */

/** One thing to do or to avoid: a picture, the sentence, its reason, and two or three words for a card. */
internal class PanTip(val icon: PanIcon, val say: String, val why: String, val short: String)

/** A day in plain words. */
internal class PanAdvice(val god: PanGod, val name: String, val does: List<PanTip>, val avoids: List<PanTip>)

/** One time on a step; [v] 2 good · 1 plain · 0 avoid. */
internal class PanTime(val v: Int, val label: String, val value: String)

/** One of the five limbs as a step of the ghat. */
internal class PanStep(val head: String, val value: String, val till: String, val what: String, val times: List<PanTime>, val you: String)

private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)

/** The puja of the shared puja list that belongs to a deity's day; null when none fits. */
internal fun pujaFor(g: PanGod): String? = when (g) {
    PanGod.VISHNU, PanGod.SATYA, PanGod.KRISHNA -> "satyanarayan-katha"
    PanGod.RAM, PanGod.HANUMAN -> "sundarkand-path"
    PanGod.SHIV -> "rudrabhishek"
    PanGod.DURGA -> "durga-saptashati-path"
    PanGod.LAKSHMI, PanGod.GANESH -> "lakshmi-ganesh-puja"
    PanGod.SURYA -> "navgraha-shanti"
    PanGod.SARASWATI -> null
}

/** What each tithi is known for: Pratipada … Purnima, then Amavasya. */
private val TITHI_FOR = listOf(
    L("पखक पहिल तिथि, नव शुरुआत।", "नई शुरुआत की पहली तिथि।", "The first step of the fortnight."),
    L("संबंध आ मेल-जोलक तिथि। भरदुतिया एही पर होइत अछि।", "रिश्ते और मेल-जोल की तिथि। भाई दूज इसी पर होता है।", "A tithi for bonds. Bhai Dooj falls on it."),
    L("माँ गौरीक तिथि। तीज आ अक्षय तृतीया एही पर।", "माँ गौरी की तिथि। तीज और अक्षय तृतीया इसी पर।", "Maa Gauri’s tithi. Teej and Akshaya Tritiya fall on it."),
    L("गणेश जीक तिथि। चान देखि कऽ व्रत खोलल जाइत अछि।", "गणेश जी की तिथि। चाँद देखकर व्रत खोला जाता है।", "Ganesh ji’s tithi. The vrat ends on seeing the Moon."),
    L("नाग पंचमी, वसंत पंचमी आ विवाह पंचमी एही पर।", "नाग पंचमी, वसंत पंचमी और विवाह पंचमी इसी पर।", "Nag, Vasant and Vivah Panchami fall on it."),
    L("छठि मैयाक तिथि। छठिक मुख्य दिन।", "छठी मैया की तिथि। छठ का मुख्य दिन।", "Chhathi Maiya’s tithi, the main day of Chhath."),
    L("सूर्यदेवक तिथि।", "सूर्यदेव की तिथि।", "Suryadev’s tithi."),
    L("माँ दुर्गाक तिथि। जन्माष्टमी सेहो अष्टमीकेँ।", "माँ दुर्गा की तिथि। जन्माष्टमी भी अष्टमी को।", "Maa Durga’s tithi. Janmashtami is also an Ashtami."),
    L("माँ दुर्गा आ श्रीरामक तिथि। राम नवमी एही पर।", "माँ दुर्गा और श्रीराम की तिथि। राम नवमी इसी पर।", "Maa Durga’s and Shri Ram’s tithi. Ram Navami falls on it."),
    L("विजयक तिथि। दशहरा एही पर।", "विजय की तिथि। दशहरा इसी पर।", "The tithi of victory. Dussehra falls on it."),
    L("भगवान विष्णुक व्रत। चाउर नहि खाइत छथि।", "भगवान विष्णु का व्रत। चावल नहीं खाते।", "Vishnu ji’s vrat. Rice is not eaten."),
    L("एकादशीक व्रत खोलबाक (पारण) दिन।", "एकादशी का व्रत खोलने (पारण) का दिन।", "The day to end the Ekadashi fast (parana)."),
    L("प्रदोष: सूर्यास्तक बाद शिव पूजा। धनतेरस सेहो।", "प्रदोष: सूर्यास्त के बाद शिव पूजा। धनतेरस भी।", "Pradosh: Shiv puja after sunset. Dhanteras too."),
    L("शिव जीक तिथि। शिवरात्रि एही पर।", "शिव जी की तिथि। शिवरात्रि इसी पर।", "Shiv ji’s tithi. Shivratri falls on it."),
    L("पूर चान। स्नान, दान आ सत्यनारायण कथा।", "पूरा चाँद। स्नान, दान और सत्यनारायण कथा।", "The full Moon. Holy bath, daan and Satyanarayan katha."),
    L("बिना चानक राति। पितरक लेल तर्पण आ दान।", "बिना चाँद की रात। पितरों के लिए तर्पण और दान।", "The moonless night. Tarpan and daan for ancestors."),
)

private fun away(t: PanTx, n: Int) = when {
    n < 0 -> t("बीति गेल", "बीत गया", "gone by")
    n == 0 -> t("आइ", "आज", "today")
    n == 1 -> t("काल्हि", "कल", "tomorrow")
    else -> t("${t.n(n)} दिन बाद", "${t.n(n)} दिन बाद", "in $n days")
}

/** "in 9 days", "tomorrow", "gone by": how far [d] is from [from]. */
internal fun PanTx.awayFrom(from: LocalDate, d: LocalDate) = away(this, daysBetween(from, d))

/** The full or no Moon as the day's event, for a day with no festival of its own: its name and what it is for. */
internal fun PanTx.moonDay(x: PanDay): Pair<String, String>? = when (x.t) {
    15 -> "${lunarMonth(x)} ${tithi(x)}" to this("पूर चानक दिन। स्नान, दान आ सत्यनारायण पूजा करू।", "पूरे चाँद का दिन। स्नान, दान और सत्यनारायण पूजा करें।", "The full Moon day. For a holy bath, daan and Satyanarayan puja.")
    30 -> "${lunarMonth(x)} ${tithi(x)}" to this("बिना चानक राति। पितरकेँ मोन पाड़ू आ दान दिअ।", "बिना चाँद की रात। पितरों को याद करें और दान दें।", "The night without a Moon. Remember your ancestors and give daan.")
    else -> null
}

/** What a Panditji would say about the day, at most three things each way. */
internal fun PanBook.advice(x: PanDay, t: PanTx): PanAdvice {
    val d = x.date
    val big = main(d)
    val all = special(d)
    val f = big ?: all.firstOrNull { it.god != null } ?: all.firstOrNull()
    val god = f?.god ?: godOf(d)
    val gn = t(god.title)
    val name = (if (big == null) t.moonDay(x)?.first else null) ?: f?.let { t.name(it) } ?: t("${gn}क दिन", "$gn का दिन", "$gn’s day")
    val naya = answer(PanWork.NAYA, d).v
    val buy = answer(PanWork.BUY, d).v
    val day = t.weekday(d)
    val way = t.dir(x.dik).let { if (t.en) it.lowercase() else it }
    val offering = t(PanWords.VAAR[x.w]).split('।', '.')[0]
    val puja = t("${gn}क पूजा", "$gn की पूजा", "$gn puja")

    val does = mutableListOf(PanTip(PanIcon.PUJA, puja, f?.kind?.let { t(it.todo) } ?: offering, puja))
    does += when {
        naya == 2 -> PanTip(PanIcon.NAYA, t("नव काज शुरू करू", "नया काम शुरू करें", "Start new work"), t("कीनब सेहो शुभ अछि", "ख़रीदारी भी शुभ है", "Buying is good too"), t("नव काज", "नया काम", "new work"))
        buy == 2 -> PanTip(PanIcon.BUY, t("जे चाही से कीनू", "ख़रीदारी करें", "Buy what you need"), t("एहि दिन कीनब शुभ अछि", "इस दिन ख़रीदना शुभ है", "A good day for buying"), t("कीनब", "ख़रीदारी", "buying"))
        else -> PanTip(PanIcon.OLD, t("पुरान काज पूरा करू", "पुराने काम पूरे करें", "Finish old work"), t("रोजक काज आरामसँ करू", "रोज़ के काम आराम से करें", "Daily work is fine"), t("पुरान काज", "पुराने काम", "old work"))
    }
    if (x.travel > 0) does += PanTip(PanIcon.TRAVEL, t("यात्रा कऽ सकैत छी", "यात्रा कर सकते हैं", "You can travel"), t("$way छोड़ि कऽ कतहु", "$way छोड़कर कहीं भी", "Any way except $way"), t("यात्रा", "यात्रा", "travel"))

    val avoids = mutableListOf<PanTip>()
    if (all.any { "एकादशी" in it.hi }) avoids += PanTip(PanIcon.RICE, t("चाउर नहि खाउ", "चावल न खाएँ", "Don’t eat rice"), t("एकादशीक नियम", "एकादशी का नियम", "The rule for Ekadashi"), t("चाउर", "चावल", "rice"))
    if (naya < 2 && buy != 2) avoids += PanTip(
        PanIcon.NAYA, t("नव काज शुरू नहि करू", "नया काम शुरू न करें", "Don’t start new work"),
        when {
            x.level == 0 -> t("$day केँ ई तिथि टारल जाइत अछि", "$day को यह तिथि टाली जाती है", "This tithi on a $day is avoided")
            !x.yogaOk -> t.yoga(x).let { y -> t("एहि दिनक योग $y अछि", "इस दिन का योग $y है", "The day’s yoga is $y") }
            x.khar != null -> t("खरमास चलि रहल अछि", "खरमास चल रहा है", "Kharmas is on")
            else -> t("जरूरी हो तँ हरियर समयमे करू", "ज़रूरी हो तो हरे समय में करें", "If you must, use the green time")
        },
        t("नव काज", "नया काम", "new work"),
    )
    x.khar?.let { k -> avoids += t.date(k.endInclusive).let { e -> PanTip(PanIcon.VIVAH, t("विवाह, गृह प्रवेश नहि", "विवाह, गृह प्रवेश नहीं", "No wedding or new home"), t("खरमास $e धरि अछि", "खरमास $e तक है", "Kharmas lasts till $e"), t("विवाह", "विवाह", "weddings")) } }
    x.bhadra.firstOrNull { it.z > x.sr && it.a < x.ss }?.let { b ->
        avoids += PanTip(PanIcon.CLOCK, t("भद्रामे शुभ काज नहि", "भद्रा में शुभ काम नहीं", "No rites during Bhadra"), t.span(PanSpan(maxOf(x.sr, b.a), minOf(x.ss, b.z))), t("भद्रामे शुभ काज", "भद्रा में शुभ काम", "rites in Bhadra"))
    }
    avoids += if (x.travel > 0) PanTip(PanIcon.TRAVEL, t("$way दिस नहि जाउ", "$way की ओर न जाएँ", "Don’t travel $way"), t("$day केँ ई दिशा टारल जाइत अछि", "$day को यह दिशा टालते हैं", "Avoided on a $day"), t("$way दिसक यात्रा", "$way की यात्रा", "going $way"))
    else PanTip(PanIcon.TRAVEL, t("नमहर यात्रा टारू", "लंबी यात्रा टालें", "Put off long journeys"), t.nak(x).let { n -> t("चान $n मे अछि", "चाँद $n में है", "The Moon is in $n") }, t("नमहर यात्रा", "लंबी यात्रा", "long journeys"))
    return PanAdvice(god, name, does.take(3), avoids.take(3))
}

/** "Maa Durga puja, old work": the first [n] tips in a few words. */
internal fun List<PanTip>.inShort(n: Int = 2) = take(n).joinToString(", ") { it.short }.replaceFirstChar { it.uppercase() }

/** Two short sentences: what kind of day it is, and so what. */
internal fun PanBook.gist(x: PanDay, t: PanTx): String {
    val naya = answer(PanWork.NAYA, x.date).v
    val big = main(x.date)
    val lead = big?.kind?.let { t(it.line) + t.stop } ?: if (big == null) t.moonDay(x)?.second else null
    val day = t.weekday(x.date)
    val tithi = t.tithi(x)
    return when {
        lead != null -> "$lead " + when {
            naya == 2 -> t("नव काज सेहो शुभ अछि।", "नया काम भी शुभ है।", "Good for new work too.")
            x.level == 0 -> t("नव काज कोनो आन दिन करू।", "नया काम किसी और दिन करें।", "Keep new work for another day.")
            else -> t("रोजक काज सेहो करू।", "रोज़ के काम भी करें।", "Daily work is fine too.")
        }
        naya == 2 -> t("$day आ $tithi क मेल बहुत शुभ अछि। नव काज शुरू कऽ सकैत छी।", "$day और $tithi का मेल बहुत शुभ है। नया काम शुरू कर सकते हैं।", "$tithi on a $day is a very good match. You can start something new.")
        x.level == 0 -> t("$day आ $tithi क मेलमे नव काज टारल जाइत अछि। पूजा आ पुरान काजक लेल नीक दिन अछि।", "$day और $tithi के मेल में नया काम टालते हैं। पूजा और पुराने काम के लिए अच्छा दिन है।", "$tithi on a $day is not for new work. It is a good day for puja and old work.")
        answer(PanWork.BUY, x.date).v == 2 -> t("दिन शुभ अछि, मुदा खरमास चलि रहल अछि। कीनब नीक, पैघ काज बादमे।", "दिन शुभ है, पर खरमास चल रहा है। ख़रीदारी करें, बड़े काम बाद में।", "The day is good, but Kharmas is on. Buy what you need, keep big events for later.")
        else -> t("साधारण नीक दिन अछि। रोजक काज करू, पैघ काजक लेल शुभ दिन चुनू।", "साधारण अच्छा दिन है। रोज़ के काम करें, बड़े काम के लिए शुभ दिन चुनें।", "An ordinary, good day. Do your daily work and pick a better day for big things.")
    }
}

/** The small line over the day's name in the hero. */
internal fun PanBook.tagOf(x: PanDay, today: Boolean, t: PanTx) =
    if (main(x.date) != null || t.moonDay(x) != null) (if (today) t("आइक मुख्य पाबनि", "आज का मुख्य पर्व", "Today’s main event") else t("एहि दिनक मुख्य पाबनि", "इस दिन का मुख्य पर्व", "The day’s main event"))
    else if (today) t("आइक दिन", "आज का दिन", "Today is") else t("ई दिन", "यह दिन", "This is")

/** The five limbs, each with what it is, its times and what it means for the family. */
internal fun PanTx.steps(x: PanDay): List<PanStep> {
    val t = this
    val none = t("नहि", "नहीं", "none")
    val god = PAN_VAAR[x.w]
    val day = weekday(x.date)
    fun good(l: String, v: String) = PanTime(2, l, v)
    fun plain(l: String, v: String) = PanTime(1, l, v)
    fun bad(l: String, v: String) = PanTime(0, l, v)
    val bhadra = x.bhadra.filter { it.a < 1440 && it.z >= 0 }.joinToString("\n") { span(PanSpan(maxOf(0, it.a), minOf(1439, it.z))) }
    val vaar = t(PanWords.VAAR[x.w]).split(Regex("(?<=[।.])\\s"))
    val yogaMeans = t(PanWords.YOGA_NATURE[x.yoga])
    fun head(i: Int) = PanWords.LIMB[i].let { "${n(i + 1)}. ${t(it.name)} · ${t(it.what)}" }
    return listOf(
        PanStep(
            head(0), tithi(x), till(x.tithiEnd),
            t("चानक मासमे ३० तिथि होइत अछि। एकर संख्या ${n(x.t)} अछि। व्रत आ पाबनि तिथिसँ तय होइत अछि।", "चाँद के महीने में ३० तिथियाँ होती हैं। इसकी संख्या ${n(x.t)} है। व्रत और पर्व तिथि से तय होते हैं।", "The Moon’s month has 30 tithis. This is number ${x.t}. Fasts and festivals are fixed by the tithi."),
            listOf(plain(t("चान उगत", "चाँद निकलेगा", "Moonrise"), x.sky.moonrise?.let { clock(it) } ?: none), plain(t("चान डूबत", "चाँद डूबेगा", "Moonset"), x.sky.moonset?.let { clock(it) } ?: none)),
            t(TITHI_FOR[if (x.t == 30) 15 else x.n - 1]),
        ),
        PanStep(
            head(1), day, "",
            t("हर वार एक देवताक थिक। $day केँ ${t(god.title)}क पूजा होइत अछि।", "हर वार एक देवता का है। $day को ${t(god.title)} की पूजा होती है।", "Every weekday belongs to a deity. $day is for ${t(god.title)}."),
            listOfNotNull(
                plain(t(PTx.sunrise), clock(x.sr)), plain(t(PTx.sunset), clock(x.ss)),
                x.abhijit?.let { good(t("अभिजित, शुभ समय", "अभिजीत, शुभ समय", "Abhijit, good time"), span(it)) },
                bad(t("राहु काल, नव काज नहि", "राहु काल, नया काम नहीं", "Rahu Kaal, no new work"), span(x.rahu)),
                bad(t("अधपहरा, टारू", "अधपहरा, टालें", "Adhpahara, avoid"), x.adh.joinToString("\n") { span(it) }),
                bad(t("दिशाशूल, एम्हर यात्रा नहि", "दिशाशूल, इधर यात्रा नहीं", "Dishashool, don’t travel"), dir(x.dik)),
            ),
            vaar.getOrElse(1) { vaar[0] },
        ),
        PanStep(
            head(2), nak(x), till(x.sky.nakEnd),
            t("आकाशमे ताराक २७ घर अछि। चान लगभग एक दिन एक घरमे रहैत अछि। यात्रा एहीसँ देखल जाइत अछि।", "आकाश में तारों के २७ घर हैं। चाँद रोज़ लगभग एक घर में रहता है। यात्रा इसी से देखते हैं।", "The sky has 27 houses of stars. The Moon stays about a day in each. Journeys are chosen by it."),
            listOf(plain(t("चन्द्र राशि", "चंद्र राशि", "Moon sign"), t(x.x.moonRashi).short())),
            t(PanWords.TRAVEL[x.travel]) + stop,
        ),
        PanStep(
            head(3), yoga(x), till(x.sky.yogaEnd),
            t("सूर्य आ चानक स्थान जोड़ि कऽ २७ योग बनैत अछि। नव काजसँ पहिने एकरा देखल जाइत अछि।", "सूर्य और चाँद की जगह जोड़कर २७ योग बनते हैं। नया काम शुरू करने से पहले इसे देखते हैं।", "The places of the Sun and Moon, added together, make 27 yogas. People check it before starting new work."),
            emptyList(),
            if (x.yogaOk) t("मतलब $yogaMeans। शुभ अछि।", "मतलब $yogaMeans। शुभ है।", "It means $yogaMeans. A good sign.")
            else t("मतलब $yogaMeans। एकर बाद नव काज करू।", "मतलब $yogaMeans। इसके बाद नया काम करें।", "It means $yogaMeans. Start new work after it."),
        ),
        PanStep(
            head(4), karana(x), till(x.karana.end),
            t("आधा तिथिकेँ करण कहल जाइत अछि। एहिमे एक भद्रा थिक, जाहिमे शुभ काज नहि कएल जाइत अछि।", "आधी तिथि को करण कहते हैं। इनमें से एक भद्रा है, जिसमें शुभ काम नहीं करते।", "Half a tithi is a karana. One of them is Bhadra, when auspicious work is avoided."),
            listOf(bad(t("भद्रा, शुभ काज नहि", "भद्रा, शुभ काम नहीं", "Bhadra, no rites"), bhadra.ifEmpty { t("एहि दिन नहि", "इस दिन नहीं", "Not on this day") })),
            t(PanWords.KARANA_FOR[x.karana.index]),
        ),
    )
}

/** Why the answer for [w] is what it is, in one sentence. */
internal fun PanTx.reason(w: PanWork, a: PanAnswer, x: PanDay): String {
    val t = this
    if (w.printed != null && a.v == 2) return t("ई पंचांगक छपल शुभ तारीख अछि। लग्न पंडित जीसँ पुछू।", "यह पंचांग की छपी शुभ तारीख़ है। लग्न पंडित जी से पूछें।", "It is one of the Panchang’s printed dates. Ask Panditji for the hour.")
    if (w == PanWork.TRAVEL && a.v == 2) return dir(x.dik).let { t("बस $it दिस नहि जाउ।", "बस $it दिशा की ओर न जाएँ।", "Just don’t go ${it.lowercase()}.") }
    val all = a.why.map { why(it, x) }
    return (all.firstOrNull { it.first == a.v } ?: all.firstOrNull())?.second.orEmpty()
}

/** The words sent with a shared picture. */
internal fun PanBook.tell(x: PanDay, t: PanTx): String {
    val a = advice(x, t)
    val hours = x.hours.joinToString(", ") { t.span(it) }.ifEmpty { t("नहि", "नहीं", "none") }
    return listOf(
        t.full(x.date), a.name,
        "✓ ${t("करू", "करें", "Do")}: ${a.does.joinToString(", ") { it.say }}",
        "✗ ${t("नहि करू", "न करें", "Avoid")}: ${a.avoids.joinToString(", ") { it.say }}",
        "${t("शुभ समय", "शुभ समय", "Good time")}: $hours",
    ).joinToString("\n")
}
