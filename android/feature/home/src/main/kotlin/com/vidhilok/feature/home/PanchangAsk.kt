package com.vidhilok.feature.home

import java.time.LocalDate

/*
 * "Ask the Panchang" (design v3, kept in v4): every answer comes from the bundled panchang on the
 * phone. The question is cleaned, its intent found (parana, "after that", bhadra, muhurat, vrat,
 * festival, a day), a festival name is matched even when misspelt, and the last answer is kept as
 * context so "उसका पारण कब?" and "उसके बाद वाली?" work.
 */

/** What an answer is about; it decides the card and the follow-up chips. */
enum class PKind { NONE, DAY, CAUT, MUH, VRAT, FEST }

/** One "understood" tag; [fixed] marks a spelling the engine corrected. */
data class PTag(val text: String, val fixed: Boolean = false)

data class PReply(
    val kind: PKind,
    val tags: List<PTag> = emptyList(),
    val date: LocalDate? = null,
    val title: String = "",
    val sub: String = "",
    val cautions: List<PCaution> = emptyList(),
    val muhKey: String? = null,
    val muhDates: List<LocalDate> = emptyList(),
    /** The question to ask again for "the one after that". */
    val q: String? = null,
)

/** The conversation's memory: the day of the last answer and the question behind it. */
data class PAskCtx(val date: LocalDate?, val q: String?, val kind: PKind?)

private val ALIASES = listOf(
    "makar" to "मकर", "sankranti" to "संक्रान्ति", "संक्रांति" to "संक्रान्ति", "holi" to "होली", "chhath" to "छठ",
    "diwali" to "दीपावली", "deepawali" to "दीपावली", "दिवाली" to "दीपावली", "saraswati" to "सरस्वती", "shivratri" to "शिवरात्रि",
    "shivaratri" to "शिवरात्रि", "ram navami" to "रामनवमी", "navratri" to "नवरात्र", "janmashtami" to "जन्माष्टमी", "jitiya" to "जितिया",
    "teej" to "तीज", "chaurchan" to "चौरचन", "durga" to "विजयादशमी", "dussehra" to "विजयादशमी", "dashara" to "विजयादशमी",
    "rakhi" to "रक्षाबंधन", "raksha" to "रक्षाबंधन", "sama" to "सामा", "vat" to "वट", "ganga" to "गंगा दशहरा", "akshay" to "अक्षय तृतीया",
    "janaki" to "जानकी", "guru purnima" to "गुरु पूर्णिमा", "satuan" to "सतुआन", "jur" to "जुड़ शीतल", "basant" to "सरस्वती", "vasant" to "सरस्वती",
)

private data class VratWord(val re: Regex, val key: String, val name: Localized)

private val VRATW = listOf(
    VratWord(Regex("ekadashi|एकादशी", RegexOption.IGNORE_CASE), "एकादशी", Localized("एकादशी", "एकादशी", "Ekadashi")),
    VratWord(Regex("purnima|पूर्णिमा|poonam", RegexOption.IGNORE_CASE), "पूर्णिमा", Localized("पूर्णिमा", "पूर्णिमा", "Purnima")),
    VratWord(Regex("amavas|अमावस्या|अमावस", RegexOption.IGNORE_CASE), "अमावस्या", Localized("अमावस्या", "अमावस्या", "Amavasya")),
    VratWord(Regex("chaturthi|चतुर्थी|chauth", RegexOption.IGNORE_CASE), "चतुर्थी व्रत", Localized("चतुर्थी", "चतुर्थी", "Chaturthi")),
    VratWord(Regex("pradosh|प्रदोष", RegexOption.IGNORE_CASE), "प्रदोष", Localized("प्रदोष", "प्रदोष", "Pradosh")),
)

private val MUHW = listOf(
    Regex("vivah|shaadi|shadi|शादी|विवाह|marriage|wedding|biyah|बियाह", RegexOption.IGNORE_CASE) to "विवाह",
    Regex("mundan|मुंडन|मुण्डन", RegexOption.IGNORE_CASE) to "मुण्डन",
    Regex("upanayan|जनेऊ|उपनयन|janeu", RegexOption.IGNORE_CASE) to "उपनयन",
    Regex("gauna|गौना|द्विरागमन|dwiragaman", RegexOption.IGNORE_CASE) to "द्विरागमन",
    Regex("griha|गृह|housewarming|grih", RegexOption.IGNORE_CASE) to "गृहप्रवेश",
)

private val MONW = listOf(
    "\\bjan|जनवरी", "\\bfeb|फ़रवरी|फरवरी|फरबरी", "\\bmar|मार्च", "\\bapr|अप्रैल", "\\bmay\\b|मई", "\\bjun|जून",
    "\\bjul|जुलाई", "\\baug|अगस्त", "\\bsep|सितंबर|सितम्बर", "\\boct|अक्टूबर", "\\bnov|नवंबर|नवम्बर", "\\bdec|दिसंबर|दिसम्बर",
).map { Regex(it) }

private val STOPW = setOf(
    "kab", "hai", "when", "is", "the", "next", "kya", "ka", "ki", "ke", "me", "mein", "in", "what", "of", "कब", "है", "क्या",
    "कहिया", "अछि", "अगली", "अगला", "अगिला", "का", "की", "के", "में", "मे", "को", "vrat", "व्रत", "day", "for", "puja", "पूजा", "and", "tithi",
)

/** Edit distance, for misspelt festival names. */
internal fun editDistance(a: String, b: String): Int {
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    var p = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val c = IntArray(b.length + 1)
        c[0] = i
        for (j in 1..b.length) c[j] = minOf(p[j] + 1, c[j - 1] + 1, p[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
        p = c
    }
    return p[b.length]
}

private val SPLIT = Regex("[\\s·()\\-]+")

private fun Panchang.fuzzyFest(s: String, today: LocalDate): Pair<PFest, Boolean>? {
    var key: String? = null
    var said = ""
    var fixed = false
    for ((a, b) in ALIASES) if (s.contains(a) && a.length > said.length) { key = b; said = a }
    if (key == null) {
        val words = s.replace(Regex("[?।,.!]"), " ").split(Regex("\\s+")).filter { it.length > 2 && it !in STOPW }
        val cands = ALIASES + fests.flatMap { f -> f.name.hi.orEmpty().split(SPLIT) + f.name.en.orEmpty().lowercase().split(SPLIT) }
            .filter { it.length > 2 && it !in STOPW }.map { it to it }
        var best = 9
        for (w in words) for ((a, b) in cands) {
            if (kotlin.math.abs(a.length - w.length) > 2) continue
            val d = editDistance(w, a)
            val tol = if (a.length > 6) 2 else 1
            if (d <= tol && d < best) { best = d; key = b }
        }
        if (key != null) fixed = best > 0
    }
    val k = key ?: return null
    val f = fests.firstOrNull { !it.date.isBefore(today) && (it.name.hi.orEmpty().contains(k) || it.name.mai.orEmpty().contains(k) || it.name.en.orEmpty().lowercase().contains(k)) }
    return f?.let { it to fixed }
}

private fun has(s: String, re: String) = Regex(re).containsMatchIn(s)

/** Answers [question] as of [today]; [ctx] is the last answer, for follow-ups. */
fun Panchang.ask(question: String, today: LocalDate, lang: String, ctx: PAskCtx? = null): PReply {
    val s = question.lowercase().trim()
    val x = day(today) ?: return PReply(PKind.NONE)
    val w = { d: PDay -> d.weekday.pick(lang) }
    var mon: Int? = null
    MONW.forEachIndexed { i, re -> if (re.containsMatchIn(s)) mon = i + 1 }
    val from = ctx?.date ?: today
    val sorted = days.values.sortedBy { it.date }

    if (has(s, "पारण|parana|paran")) {
        val y = sorted.firstOrNull { it.date.isAfter(from) && it.events.any { e -> e.c == "parana" } }
            ?: sorted.firstOrNull { !it.date.isBefore(from) && it.events.any { e -> e.c == "parana" } }
        if (y != null) {
            val e = y.events.first { it.c == "parana" }
            return PReply(PKind.DAY, listOf(PTag(P4.parana.pick(lang)), PTag(if (ctx?.date != null) dateLabel(ctx.date, lang) else P4.next.pick(lang))),
                y.date, e.t.pick(lang), "${w(y)} · ${y.tithi.pick(lang)}")
        }
    }
    if (has(s, "उसके बाद|after that|ओकर बाद|बाद वाली|बाद बला") && ctx?.q != null && ctx.date != null) {
        val r = ask(ctx.q, ctx.date.plusDays(1), lang, ctx)
        return r.copy(tags = r.tags + PTag(P4.after.pick(lang)))
    }
    if (has(s, "bhadra|भद्रा|panchak|पंचक|भदवा")) {
        val d = if (has(s, "kal|tomorrow|कल|काल्हि")) day(today.plusDays(1)) ?: x else x
        val c = d.cautions()
        return PReply(
            PKind.CAUT, listOf(PTag(c.firstOrNull()?.e?.n?.pick(lang) ?: "भद्रा"), PTag(if (d.date == today) PTx.today.pick(lang) else PTx.tomorrow.pick(lang))),
            d.date, if (c.isNotEmpty()) c.joinToString(", ") { "${it.e.n?.pick(lang).orEmpty()} ${cautionText(it.e, lang)}" } else P4.noBh.pick(lang), cautions = c,
        )
    }
    for ((re, k) in MUHW) if (re.containsMatchIn(s)) {
        val m = muhurat.firstOrNull { it.key == k } ?: continue
        var ds = m.dates.filter { !it.isBefore(today) }
        mon?.let { mm -> ds = ds.filter { it.monthValue == mm } }
        return PReply(PKind.MUH, listOf(PTag(m.name.pick(lang).short()), PTag(mon?.let { monthName(it, lang) } ?: P4.next.pick(lang))),
            ds.firstOrNull(), muhKey = k, muhDates = ds.take(8), q = question)
    }
    for (v in VRATW) if (v.re.containsMatchIn(s)) {
        val d = sorted.firstOrNull {
            it.date.isAfter(today) && when (v.key) {
                "पूर्णिमा" -> it.tithiN == 15
                "अमावस्या" -> it.tithiN == 30
                else -> it.events.any { e -> e.t.hi.orEmpty().contains(v.key) }
            }
        }
        if (d != null) {
            val e = d.events.firstOrNull { it.t.hi.orEmpty().contains(v.key) }
            return PReply(PKind.VRAT, listOf(PTag(v.name.pick(lang)), PTag(P4.next.pick(lang))), d.date, e?.t?.pick(lang) ?: v.name.pick(lang),
                "${w(d)} · ${d.tithi.pick(lang)} · ${d.paksha.pick(lang).short()}", q = question)
        }
    }
    fuzzyFest(s, today)?.let { (f, fixed) ->
        val y = day(f.date)
        val tags = listOf(PTag(f.name.pick(lang).split(" · ")[0])) + if (fixed) listOf(PTag("✓ " + P4.fixed.pick(lang), true)) else emptyList()
        return PReply(PKind.FEST, tags, f.date, f.name.pick(lang), y?.let { "${w(it)} · ${it.tithi.pick(lang)}" }.orEmpty(), q = question)
    }
    val tm = when {
        has(s, "parso|परसों|परसू") -> 2L
        has(s, "kal|tomorrow|कल|काल्हि") -> 1L
        has(s, "aaj|today|आज|आइ|tithi|तिथि|पर्व|त्योहार|festival|पाबनि") -> 0L
        else -> null
    }
    if (tm != null) {
        val y = day(today.plusDays(tm)) ?: return PReply(PKind.NONE)
        val ev = y.events.filter { it.major || it.c == "puja" || it.c == "snan" }
        val tag = when (tm) { 0L -> PTx.today.pick(lang); 1L -> PTx.tomorrow.pick(lang); else -> "+2" }
        return PReply(PKind.DAY, listOf(PTag(tag)), y.date, y.tithi.pick(lang) + ev.joinToString("") { " · " + it.t.pick(lang) }, "${w(y)} · ${y.paksha.pick(lang).short()}")
    }
    return PReply(PKind.NONE)
}

/** The context to keep after [r]. */
fun nextCtx(r: PReply, prev: PAskCtx?, q: String): PAskCtx? = when {
    r.kind != PKind.NONE && r.kind != PKind.DAY && r.kind != PKind.CAUT -> PAskCtx(r.date, r.q ?: q, r.kind)
    r.date != null -> PAskCtx(r.date, prev?.q, prev?.kind)
    else -> prev
}

/** Words of the v3/v4 Panchang screen. */
internal object P4 {
    val lordOf = Localized("स्वामी", "स्वामी", "Deity")
    fun grow(n: Int, lang: String) = when (lang) {
        "en" -> if (n == 15) "**Full moon** today · the month ends" else "Moon is growing · full moon in **${15 - n} day${if (15 - n == 1) "" else "s"}**"
        "mai" -> if (n == 15) "आइ **पूर्ण चान** · मास पूरा होइत अछि" else "चान बढ़ि रहल छथि · पूर्णिमा **${15 - n} दिन**मे"
        else -> if (n == 15) "आज **पूरा चाँद** · मास पूरा होता है" else "चाँद बढ़ रहा है · पूर्णिमा **${15 - n} दिन** में"
    }
    fun wane(n: Int, lang: String) = when (lang) {
        "en" -> if (n == 30) "**No moon** tonight · day of the ancestors" else "Moon is waning · new moon in **${15 - n} day${if (15 - n == 1) "" else "s"}**"
        "mai" -> if (n == 30) "आइ **चान नहि देखेताह** · पितरक दिन" else "चान घटि रहल छथि · अमावस्या **${15 - n} दिन**मे"
        else -> if (n == 30) "आज **चाँद नहीं दिखेगा** · पितरों का दिन" else "चाँद घट रहा है · अमावस्या **${15 - n} दिन** में"
    }
    val allDay = Localized("भरि दिन एहे तिथि", "पूरे दिन यही तिथि", "Same tithi all day")
    val cat = mapOf(
        "fest" to Localized("पाबनि", "पर्व", "Festival"), "vrat" to Localized("व्रत", "व्रत", "Vrat"),
        "snan" to Localized("स्नान-दान", "स्नान-दान", "Holy bath & charity"), "puja" to Localized("पूजा", "पूजा", "Puja"),
    )
    val glance = Localized("महिना एक नजरिमे", "महीना एक नज़र में", "Month at a glance")
    val swipeM = Localized("बाम-दहिन घसकाउ", "बाएँ-दाएँ खिसकाएँ", "swipe for months")
    val muhDay = Localized("शुभ मुहूर्त", "शुभ मुहूर्त", "Muhurat")
    val all1 = Localized("बाँचल सभ पाबनि-व्रत पर मोन पाड़ू", "हर बचे पर्व-व्रत पर याद दिलाएँ", "Remind me before every festival & vrat")
    val all2 = Localized("रोज भोरक पंचांग", "रोज़ सुबह का पंचांग", "Morning panchang every day")
    val nothingLeft = Localized("एहि महिना कोनो पाबनि बाँकी नहि", "इस महीने कोई पर्व बाकी नहीं", "Nothing left this month")
    fun toastR(m: String, lang: String) = when (lang) {
        "en" -> "🔔 $m: reminder at 7 pm the evening before"
        "mai" -> "🔔 $m: एक दिन पहिने साँझ 7 बजे मोन पाड़ि देब"
        else -> "🔔 $m: एक दिन पहले शाम 7 बजे याद दिलाएँगे"
    }
    val toastDaily = Localized("☀ एहि महिना सभ दिन भोर 6 बजे", "☀ इस महीने हर दिन सुबह 6 बजे", "☀ 6 am, every day this month")
    val sanskar = Localized("संस्कार मुहूर्त", "संस्कार मुहूर्त", "Ceremony muhurats")
    val pick = Localized("चुनू", "चुनें", "Pick one")
    val book = Localized("पंडित जी बुक करू", "पंडित जी बुक करें", "Book Panditji")
    val share = Localized("परिवारकें पठाउ", "परिवार को भेजें", "Send to family")
    val none = Localized("कोनो तिथि नहि", "कोई तिथि नहीं", "No dates")
    val chatT = Localized("पंचांग सँ पुछू", "पंचांग से पूछें", "Ask the Panchang")
    val chatS = Localized("मिथिला पंचांग सँ जवाब · बिना इंटरनेट", "मिथिला पंचांग से जवाब · बिना इंटरनेट", "Answers from the Mithila Panchang · works offline")
    val hello = Localized(
        "प्रणाम! 🙏 हम पंचांग देखि कहैत छी: पाबनिक तिथि, व्रत, भद्रा, विवाह-मुंडनक मुहूर्त। लिखू वा बाजू।",
        "प्रणाम! 🙏 मैं पंचांग देखकर बताती हूँ: पर्व की तारीख, व्रत, भद्रा, शादी-मुंडन का मुहूर्त। लिखिए या बोलिए।",
        "Pranam! 🙏 I read the panchang for you: festival dates, vrats, Bhadra, wedding and mundan muhurats. Type or speak.",
    )
    val understood = Localized("बुझलहुँ:", "समझा:", "Understood:")
    val fixed = Localized("वर्तनी ठीक कयल", "स्पेलिंग ठीक की", "spelling fixed")
    val next = Localized("अगिला", "अगली", "next")
    val typeQ = Localized("एतय लिखू…", "यहाँ लिखें…", "Type here…")
    val listening = Localized("सुनि रहल छी…", "सुन रही हूँ…", "Listening…")
    val inCal = Localized("कैलेंडरमे देखू", "कैलेंडर में देखें", "See in calendar")
    val parana = Localized("पारणा", "पारण", "Parana")
    val after = Localized("ओकर बाद", "उसके बाद", "after that")
    val sendP = Localized("पंडित जीकें पठाउ", "पंडित जी को भेजें", "Send to Panditji")
    val sentP = Localized("पठाओल गेल · जवाब अबिते सूचना भेटत", "भेजा गया · जवाब आते ही सूचना मिलेगी", "Sent · you'll be notified when Panditji answers")
    val notFound = Localized("ई बात पंचांगमे नहि भेटल। हम अनुमान नहि लगायब।", "यह बात पंचांग में नहीं मिली। मैं अंदाज़ा नहीं लगाऊँगी।", "I couldn't find that in the panchang, and I won't guess.")
    val noBh = Localized("आइ भद्रा नहि अछि 🙂", "आज भद्रा नहीं है 🙂", "No Bhadra today 🙂")
    val sg = listOf(
        Triple(Localized("आइ की अछि?", "आज क्या है?", "What is today?"), Glyph.FLAME, 0xFFE8541C),
        Triple(Localized("अगिला एकादशी कहिया?", "अगली एकादशी कब है?", "Next Ekadashi?"), Glyph.TULSI, 0xFF1F9A55),
        Triple(Localized("होली कहिया?", "होली कब है?", "When is Holi?"), Glyph.KALASH, 0xFFE0457B),
        Triple(Localized("विवाहक मुहूर्त", "शादी का मुहूर्त", "Wedding muhurat"), Glyph.RINGS, 0xFFB8304F),
        Triple(Localized("आइ भद्रा कखन?", "आज भद्रा कब है?", "Bhadra today?"), Glyph.CAUTION, 0xFFC98A0B),
        Triple(Localized("पूर्णिमा कहिया?", "पूर्णिमा कब है?", "When is Purnima?"), Glyph.FULLMOON, 0xFFC9A227),
    )
    val fu: Map<PKind, List<Localized>> = mapOf(
        PKind.VRAT to listOf(Localized("ओकर पारणा कहिया?", "उसका पारण कब?", "When is its parana?"), Localized("ओकर बाद बला?", "उसके बाद वाली?", "The one after that?")),
        PKind.FEST to listOf(Localized("काल्हि की अछि?", "कल क्या है?", "What is tomorrow?"), Localized("विवाहक मुहूर्त", "शादी का मुहूर्त", "Wedding muhurat")),
        PKind.MUH to listOf(Localized("मुंडनक मुहूर्त", "मुंडन का मुहूर्त", "Mundan muhurat"), Localized("गृह प्रवेश कहिया?", "गृह प्रवेश कब?", "Griha pravesh when?")),
        PKind.DAY to listOf(Localized("काल्हि की अछि?", "कल क्या है?", "What is tomorrow?"), Localized("अगिला एकादशी कहिया?", "अगली एकादशी कब है?", "Next Ekadashi?")),
        PKind.CAUT to listOf(Localized("काल्हि भद्रा अछि?", "कल भद्रा है?", "Bhadra tomorrow?"), Localized("आइ की अछि?", "आज क्या है?", "What is today?")),
    )
    val newM = Localized("अमावस्या", "अमावस्या", "New moon")
    val fullM = Localized("पूर्णिमा", "पूर्णिमा", "Full moon")
    val timesT = Localized("आइक समय", "आज के समय", "Today's timings")
    val dayT = Localized("एहि दिनक समय", "इस दिन के समय", "Timings")
    val nowL = Localized("एखन", "अभी", "now")
    val nowBh = Localized("एखन भद्रा अछि · शुभ काज नहि करू", "अभी भद्रा है · शुभ काम न करें", "Bhadra now · avoid auspicious work")
    fun tStart(n: String, lang: String) = if (lang == "en") "$n begins" else "$n शुरू"
    val exSr = Localized("सूर्य उगबाक समय", "सूर्य उगने का समय", "Sunrise")
    val exSs = Localized("सूर्य डुबबाक समय", "सूर्य डूबने का समय", "Sunset")
    fun exT(n: String, lang: String) = when (lang) { "en" -> "$n begins at this time"; "mai" -> "एहि समयसँ $n लगैत अछि"; else -> "इस समय से $n लगती है" }
    val exC = Localized("शुभ काज शुरू नहि करू", "शुभ काम शुरू न करें", "Avoid starting auspicious work")
    val thisMonth = Localized("एहि महिना", "इस महीने", "This month")
    val nextShubh = Localized("अगिला शुभ दिन", "अगला शुभ दिन", "Next good day")
    val tapGreen = Localized("रंगीन दिन शुभ अछि · छूबि चुनू", "रंगीन दिन शुभ हैं · छूकर चुनें", "Coloured days are auspicious · tap to choose")
    val seeDay = Localized("दिन देखू", "दिन देखें", "See day")
    val fA = Localized("सभ", "सब", "All")
    val fF = Localized("पाबनि", "पर्व", "Festival")
    val fV = Localized("व्रत", "व्रत", "Vrat")
    val fM = Localized("पूर्णिमा · अमावस्या", "पूर्णिमा · अमावस्या", "Purnima · Amavasya")
    val lgT = Localized("आइ", "आज", "Today")
    val avoid = Localized("एहि समयमे शुभ काज शुरू नहि करू", "इस समय शुभ काम शुरू न करें", "Avoid starting auspicious work in this window")
    fun muhNext(t: String, lang: String) = when (lang) { "en" -> "Next $t days:"; "mai" -> "${t}क अगिला शुभ दिन:"; else -> "$t के अगले शुभ दिन:" }
}
