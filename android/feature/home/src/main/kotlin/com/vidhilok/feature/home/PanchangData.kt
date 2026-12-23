package com.vidhilok.feature.home

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/*
 * The Mithila Panchang 1434 (30 Jul 2026 – 18 Jul 2027), bundled in assets/panchang. Everything
 * the Panchang screens, "Ask the Panchang" and the notifications show is built from this data on
 * the phone, offline. Ghati times were converted to clock minutes when the data was built.
 */

/** One line of a day. [c]: fest, vrat, puja, snan, caution, travel, parana, muhurat or info. */
data class PEvent(val c: String, val t: Localized, val n: Localized? = null, val k: String? = null, val at: List<Int> = emptyList()) {
    val major get() = c == "fest" || c == "vrat"
}

data class PDay(
    val date: LocalDate,
    val weekday: Localized,
    val month: Localized,
    val paksha: Localized,
    val tithiN: Int,
    val tithi: Localized,
    /** Clock minutes when the tithi ends, or null. */
    val tithiEnd: Int?,
    val nakshatra: Localized,
    val moonRashi: Localized,
    val solarDay: Int,
    val sunrise: Int,
    val sunset: Int,
    val events: List<PEvent>,
) {
    val shukla get() = paksha.hi.orEmpty().contains("शुक्ल")
}

data class PFest(val date: LocalDate, val name: Localized, val tithi: Localized)

data class PMuhurat(val key: String, val name: Localized, val dates: List<LocalDate>)

/** An entry of "coming festivals": a festival (several on one day are joined) or a big vrat. */
data class PUpcoming(val date: LocalDate, val name: Localized, val vrat: Boolean)

class Panchang(val days: Map<LocalDate, PDay>, val fests: List<PFest>, val muhurat: List<PMuhurat>) {
    val first: LocalDate = days.keys.min()
    val last: LocalDate = days.keys.max()

    fun day(d: LocalDate): PDay? = days[d]
    fun festsOn(d: LocalDate) = fests.filter { it.date == d }

    /** Today inside the edition, or the nearest end of it. */
    fun clamp(d: LocalDate): LocalDate = if (d.isBefore(first)) first else if (d.isAfter(last)) last else d

    fun upcoming(from: LocalDate, n: Int = 6): List<PUpcoming> {
        val out = mutableListOf<PUpcoming>()
        for (f in fests) {
            if (f.date.isBefore(from)) continue
            val i = out.indexOfFirst { it.date == f.date }
            if (i >= 0) {
                val o = out[i].name
                out[i] = out[i].copy(name = Localized("${o.mai} · ${f.name.mai}", "${o.hi} · ${f.name.hi}", "${o.en} · ${f.name.en}"))
            } else out += PUpcoming(f.date, f.name, false)
        }
        // The big monthly vrats too (Ekadashi, Purnima).
        days.values.sortedBy { it.date }.forEach { x ->
            if (x.date.isBefore(from)) return@forEach
            x.events.forEach { e ->
                val hi = e.t.hi.orEmpty()
                if (e.c == "vrat" && (hi.contains("एकादशी") || hi.contains("पूर्णिमा व्रत")) && out.none { it.date == x.date }) out += PUpcoming(x.date, e.t, true)
            }
        }
        return out.sortedBy { it.date }.take(n)
    }

    companion object {
        @Volatile private var cached: Panchang? = null

        fun get(context: Context): Panchang = cached ?: synchronized(this) {
            cached ?: context.applicationContext.assets.open("panchang/mithila-1434.json")
                .bufferedReader(Charsets.UTF_8).use { parse(it.readText()) }.also { cached = it }
        }

        private fun loc(o: JSONObject?): Localized {
            if (o == null) return Localized(null, null, null)
            val mai = o.optString("mai").ifEmpty { null }
            val hi = o.optString("hi").ifEmpty { null } ?: mai
            return Localized(mai, hi, o.optString("en").ifEmpty { null })
        }

        private fun clockOf(iso: String?): Int? {
            if (iso.isNullOrEmpty() || iso.length < 16) return null
            return iso.substring(11, 13).toInt() * 60 + iso.substring(14, 16).toInt()
        }

        private fun ints(a: JSONArray?): List<Int> = if (a == null) emptyList() else List(a.length()) { a.getInt(it) }

        fun parse(text: String): Panchang {
            val root = JSONObject(text)
            val days = LinkedHashMap<LocalDate, PDay>()
            val ds = root.getJSONArray("days")
            for (i in 0 until ds.length()) {
                val x = ds.getJSONObject(i)
                val t = x.getJSONObject("t")
                val evs = x.getJSONArray("ev")
                val events = List(evs.length()) { j ->
                    val e = evs.getJSONObject(j)
                    PEvent(e.getString("c"), loc(e.optJSONObject("t")), e.optJSONObject("n")?.let { loc(it) }, e.optString("k").ifEmpty { null }, ints(e.optJSONArray("at")))
                }
                val d = LocalDate.parse(x.getString("d"))
                days[d] = PDay(
                    d, loc(x.getJSONObject("w")), loc(x.getJSONObject("m")), loc(x.getJSONObject("p")),
                    t.getInt("n"), loc(t.getJSONObject("name")), clockOf(t.optString("end")),
                    loc(x.optJSONObject("nk")), loc(x.optJSONObject("mr")), x.optInt("sd"),
                    x.getInt("sr"), x.getInt("ss"), events,
                )
            }
            val fa = root.getJSONArray("fests")
            val fests = List(fa.length()) { i ->
                val f = fa.getJSONObject(i)
                PFest(LocalDate.parse(f.getString("d")), loc(f.getJSONObject("n")), loc(f.optJSONObject("tithi")))
            }.sortedBy { it.date }
            val mo = root.getJSONObject("muh")
            val muh = mo.keys().asSequence().map { k ->
                val m = mo.getJSONObject(k)
                val da = m.getJSONArray("dates")
                PMuhurat(k, loc(m.getJSONObject("n")), List(da.length()) { LocalDate.parse(da.getString(it)) })
            }.toList()
            return Panchang(days, fests, muh)
        }
    }
}

/** Drops a bracketed English gloss: "Shukla paksha (waxing)" → "Shukla paksha". */
internal fun String.short() = replace(Regex("\\s*\\(.*\\)"), "")

internal fun daysBetween(a: LocalDate, b: LocalDate) = ChronoUnit.DAYS.between(a, b).toInt()

/** Clock minutes as words people use: "सुबह 10:25", "भोर 10:25", "10:25 am". */
fun clockText(minutes: Int, lang: String): String {
    val m0 = ((minutes % 1440) + 1440) % 1440
    val h = m0 / 60
    val mm = (m0 % 60).toString().padStart(2, '0')
    val h12 = if (h % 12 == 0) 12 else h % 12
    if (lang == "en") return "$h12:$mm ${if (h < 12) "am" else "pm"}"
    val part = if (lang == "hi") when { h < 4 -> "रात"; h < 12 -> "सुबह"; h < 16 -> "दोपहर"; h < 19 -> "शाम"; else -> "रात" }
    else when { h < 4 -> "राति"; h < 12 -> "भोर"; h < 16 -> "दुपहरिया"; h < 19 -> "साँझ"; else -> "राति" }
    return "$part $h12:$mm"
}

private val P_MONTHS = mapOf(
    "hi" to listOf("जनवरी", "फ़रवरी", "मार्च", "अप्रैल", "मई", "जून", "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर"),
    "mai" to listOf("जनवरी", "फरबरी", "मार्च", "अप्रैल", "मई", "जून", "जुलाई", "अगस्त", "सितम्बर", "अक्टूबर", "नवम्बर", "दिसम्बर"),
    "en" to listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
)

internal fun monthName(m: Int, lang: String) = P_MONTHS[lang]!![m - 1]
internal fun dateLabel(d: LocalDate, lang: String, year: Boolean = false) = "${d.dayOfMonth} ${monthName(d.monthValue, lang)}${if (year) " ${d.year}" else ""}"

/** Sunday first, as the calendar shows them. */
internal fun weekShort(lang: String) = when (lang) {
    "en" -> listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    "mai" -> listOf("रवि", "सोम", "मंगल", "बुध", "बृहस्पति", "शुक्र", "शनि")
    else -> listOf("रवि", "सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि")
}

internal fun LocalDate.sundayIndex() = dayOfWeek.value % 7

/** The words of the Panchang itself, in three languages. */
internal object PTx {
    val title = Localized("पंचांग", "पंचांग", "Panchang")
    val today = Localized("आइ", "आज", "Today")
    val tomorrow = Localized("काल्हि", "कल", "Tomorrow")
    val till = Localized("धरि", "तक", "until")
    val then = Localized("तखन", "फिर", "then")
    val from = Localized("सँ", "से", "from")
    val begins = Localized("शुरू", "शुरू", "begins")
    val upcoming = Localized("आबय बला पाबनि", "आने वाले पर्व", "Coming festivals")
    val todayIs = Localized("आइ की अछि", "आज क्या है", "What today is")
    val calm = Localized("आइ कोनो पैघ पाबनि वा व्रत नहि अछि।", "आज कोई बड़ा पर्व या व्रत नहीं है।", "No major festival or vrat today.")
    val next = Localized("अगिला पाबनि", "अगला पर्व", "Next festival")
    val avoid = Localized("एहि समयमे शुभ काज शुरू नहि करू", "इस समय शुभ काम शुरू न करें", "Avoid starting auspicious work in this time")
    val muhurat = Localized("शुभ मुहूर्त", "शुभ मुहूर्त", "Muhurat")
    val muhSub = Localized("अगिला शुभ दिन", "अगले शुभ दिन", "Next auspicious days")
    val details = Localized("पूरा पंचांग", "पूरा पंचांग", "Full panchang")
    val tithi = Localized("तिथि", "तिथि", "Tithi")
    val paksha = Localized("पक्ष", "पक्ष", "Paksha")
    val month = Localized("मास", "मास", "Month")
    val nakshatra = Localized("नक्षत्र", "नक्षत्र", "Nakshatra")
    val moonRashi = Localized("चन्द्र राशि", "चंद्र राशि", "Moon sign")
    val sunrise = Localized("सूर्योदय", "सूर्योदय", "Sunrise")
    val sunset = Localized("सूर्यास्त", "सूर्यास्त", "Sunset")
    val solar = Localized("मिथिला सौर दिन", "मिथिला सौर दिन", "Mithila solar day")
    val ask = Localized("पंचांग सँ पुछू…", "पंचांग से पूछें…", "Ask the Panchang…")
    val askRot = listOf(
        Localized("आइ कोन पाबनि अछि?", "आज कौन सा पर्व है?", "Which festival is today?"),
        Localized("अगिला एकादशी कहिया?", "अगली एकादशी कब है?", "When is the next Ekadashi?"),
        Localized("विवाहक मुहूर्त?", "शादी का मुहूर्त?", "Wedding muhurat?"),
    )
    val dayLeft = Localized("दिन बाँकी", "दिन बाकी", "days left")
    val night = Localized("राति अछि · सूर्योदय", "रात है · सूर्योदय", "Night · sunrise")
    val seeAll = Localized("सभ देखू ›", "सब देखें ›", "See all ›")
    val year = Localized("मिथिला वर्ष १४३४", "मिथिला वर्ष १४३४", "Mithila year 1434")
    val remind = Localized("मोन पाड़ू", "याद दिलाएँ", "Remind me")
    val reminded = Localized("मोन पाड़ि देब", "याद दिलाएँगे", "Reminder on")
    val pandit = Localized("पंडित जी बजाउ", "पंडित जी बुलाएँ", "Call Panditji")
    val read = Localized("पाठ पढ़ू", "पाठ पढ़ें", "Read paath")
    val steps = Localized("की करी", "क्या करें", "What to do")
    val mith = Localized("मिथिलामे", "मिथिला में", "In Mithila")
    val nextDate = Localized("अगिला तिथि", "अगली तारीख", "Next date")
    val book = Localized("पंडित जी बुक करू ›", "पंडित जी बुक करें ›", "Book Panditji ›")
    val noMore = Localized("एहि सालक तिथि पूरा भ गेल", "इस साल की तारीखें पूरी हो गईं", "No more dates this year")
    val legend = listOf(Localized("पाबनि", "पर्व", "Festival"), Localized("व्रत", "व्रत", "Vrat"), Localized("मुहूर्त", "मुहूर्त", "Muhurat"), Localized("सावधानी", "सावधानी", "Caution"))
    val src = Localized("स्रोत: मिथिला पंचांग १४३४", "स्रोत: मिथिला पंचांग १४३४", "Source: Mithila Panchang 1434")
    val askPandit = Localized("पंडित जी सँ पुछू ›", "पंडित जी से पूछें ›", "Ask Panditji ›")
    val hello = Localized(
        "प्रणाम! पंचांग सँ किछु पुछू: आइक पाबनि, अगिला एकादशी, कोनो पाबनिक तिथि, वा विवाह-मुंडनक मुहूर्त।",
        "प्रणाम! पंचांग से कुछ भी पूछिए: आज का पर्व, अगली एकादशी, किसी त्योहार की तारीख, या शादी-मुंडन का मुहूर्त।",
        "Pranam! Ask the Panchang anything: today's festival, the next Ekadashi, the date of a festival, or a wedding or mundan muhurat.",
    )
    val sugg = listOf(
        Localized("आइ कोन पाबनि अछि?", "आज कौन सा पर्व है?", "Which festival is today?"),
        Localized("काल्हि की अछि?", "कल क्या है?", "What is tomorrow?"),
        Localized("अगिला एकादशी कहिया?", "अगली एकादशी कब है?", "Next Ekadashi?"),
        Localized("मकर संक्रांति कहिया?", "मकर संक्रांति कब है?", "When is Makar Sankranti?"),
        Localized("विवाहक मुहूर्त", "शादी का मुहूर्त", "Wedding muhurat"),
        Localized("आइ भद्रा कखन?", "आज भद्रा कब है?", "Bhadra today?"),
        Localized("पूर्णिमा कहिया?", "पूर्णिमा कब है?", "When is Purnima?"),
    )
    val noToday = Localized("आइ कोनो पैघ पाबनि नहि अछि। अगिला पाबनि:", "आज कोई बड़ा पर्व नहीं है। अगला पर्व:", "No major festival today. Next festival:")
    val notFound = Localized(
        "ई बात पंचांगमे नहि भेटल। की पंडित जी सँ पुछी? ओ समय भेटिते जवाब देताह।",
        "यह बात पंचांग में नहीं मिली। क्या पंडित जी से पूछें? वे समय मिलते ही जवाब देंगे।",
        "I couldn't find that in the panchang. Shall I send it to Panditji? They will answer when free.",
    )
    val noBhadra = Localized("आइ भद्रा नहि अछि।", "आज भद्रा नहीं है।", "No Bhadra today.")
    val bhadraToday = Localized("आइ भद्रा", "आज भद्रा", "Bhadra today")
    val morning = Localized("भोरक संदेश", "सुबह का संदेश", "Morning message")
    val evening = Localized("काल्हि पाबनि", "कल पर्व", "Festival tomorrow")
    val ex = mapOf(
        "tithi" to Localized("चानक हिसाबसँ दिन। व्रत आ पाबनि तिथिसँ तय होइत अछि।", "चाँद के हिसाब से दिन। व्रत और त्योहार तिथि से तय होते हैं।", "The lunar day. Vrats and festivals are fixed by the tithi."),
        "nakshatra" to Localized("आइ चान जाहि नक्षत्रमे छथि। मुहूर्त देखबामे काज अबैत अछि।", "आज चाँद जिस तारे-समूह में है। मुहूर्त देखने में काम आता है।", "The star group the moon is in today. Used for muhurat."),
        "moonRashi" to Localized("आइ चान जाहि राशिमे छथि।", "आज चाँद जिस राशि में है।", "The zodiac sign the moon is in today."),
        "paksha" to Localized("शुक्लपक्षमे चान बढ़ैत छथि, कृष्णपक्षमे घटैत।", "शुक्ल पक्ष में चाँद बढ़ता है, कृष्ण पक्ष में घटता है।", "Shukla: the moon grows. Krishna: the moon wanes."),
        "month" to Localized("चानक हिसाबसँ मास। मिथिलामे मास पूर्णिमा पर पूरा होइत अछि।", "चाँद के हिसाब से महीना। मिथिला में महीना पूर्णिमा पर खत्म होता है।", "The lunar month. In Mithila a month ends on Purnima."),
        "solar" to Localized("सूर्यक मासक कोन दिन अछि।", "सूर्य के महीने का कौन-सा दिन है।", "Day of the solar month."),
    )

    fun inDays(n: Int, lang: String) = when (lang) {
        "en" -> if (n == 0) "today" else if (n == 1) "tomorrow" else "in $n days"
        "mai" -> if (n == 0) "आइ" else if (n == 1) "काल्हि" else "$n दिन बाद"
        else -> if (n == 0) "आज" else if (n == 1) "कल" else "$n दिन बाद"
    }

    fun toSunset(h: Int, m: Int, lang: String) = when (lang) {
        "en" -> "$h h $m m to sunset"
        "mai" -> "सूर्यास्तमे $h घं $m मि"
        else -> "सूर्यास्त में $h घं $m मि"
    }

    fun nextOf(w: String, lang: String) = when (lang) { "en" -> "Next $w"; "mai" -> "अगिला $w"; else -> "अगली $w" }
    fun muhNext(t: String, lang: String) = when (lang) { "en" -> "Next $t muhurats:"; "mai" -> "${t}क अगिला मुहूर्त:"; else -> "$t के अगले मुहूर्त:" }
}

/** A caution window (भद्रा, पंचक) in clock time: "सुबह 10:21 से रात 9:13 तक". */
internal fun cautionText(e: PEvent, lang: String): String {
    val a = e.at
    return when {
        e.k == "range" && a.size >= 2 -> "${clockText(a[0], lang)} ${PTx.from.pick(lang)} ${clockText(a[1], lang)} ${PTx.till.pick(lang)}"
        e.k == "from" && a.isNotEmpty() -> "${clockText(a[0], lang)} ${PTx.from.pick(lang)} ${PTx.begins.pick(lang)}"
        e.k == "to" && a.isNotEmpty() -> "${clockText(a[0], lang)} ${PTx.till.pick(lang)}"
        else -> e.t.pick(lang)
    }
}

/** Short notes for the festivals that have their own page text. Others show their day's events. */
internal data class FestInfo(val alt: Localized, val steps: List<Pair<Localized, Localized>>, val mithila: Localized, val bookId: String?)

internal val FEST_INFO: Map<LocalDate, FestInfo> = mapOf(
    LocalDate.of(2027, 1, 15) to FestInfo(
        Localized("तिला संक्राइत", "तिला संक्रांति", "Tila Sankranti"),
        listOf(
            Localized("भोरमे स्नान", "सुबह स्नान", "Morning bath") to Localized("सूर्योदयसँ पहिने नदी वा घरमे स्नान, तखन सूर्यदेवकें अर्घ्य।", "सूर्योदय से पहले नदी या घर पर स्नान, फिर सूर्य देव को जल दें।", "Bathe before sunrise in a river or at home, then offer water to the Sun."),
            Localized("तिलक दान", "तिल का दान", "Give sesame") to Localized("तिल, गुड़, चूड़ा आ कम्बलक दान करू।", "तिल, गुड़, चूड़ा और कंबल का दान करें।", "Donate sesame, jaggery, chura and blankets."),
            Localized("चूड़ा-दही", "चूड़ा-दही", "Chura-dahi") to Localized("परिवारक संग चूड़ा-दही, तिलकुट आ लाइ खाउ।", "परिवार के साथ चूड़ा-दही, तिलकुट और लाई खाएँ।", "Eat chura-dahi, tilkut and lai with the family."),
        ),
        Localized(
            "माय धिया-पुताकें तिल-चाउर दैत पुछैत छथि \"तिल बहबें?\" — धिया-पुता कहैत छथि \"हँ, बहब\"। ई बड़ सभक सेवाक वचन थिक।",
            "माँ बच्चों को तिल-चावल देती हैं और पूछती हैं \"तिल बहबें?\" — बच्चे कहते हैं \"हाँ, बहब\"। यह बड़ों की सेवा का वचन है।",
            "Mothers give children sesame and rice and ask \"Tila bahbe?\" (\"will you carry this?\"); the child answers \"Haan, bahab\": a promise to care for the elders.",
        ),
        "aditya-hridayam",
    ),
)

// ───────────────────────── Ask the Panchang ─────────────────────────

/** An answer: text with **bold** parts, an optional day card, and whether it offers Panditji. */
data class PAnswer(val text: String, val day: LocalDate? = null, val source: Boolean = true, val offerPandit: Boolean = false)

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
    Regex("vivah|शादी|विवाह|marriage|wedding|biyah|बियाह", RegexOption.IGNORE_CASE) to "विवाह",
    Regex("mundan|मुंडन|मुण्डन", RegexOption.IGNORE_CASE) to "मुण्डन",
    Regex("upanayan|जनेऊ|उपनयन|janeu", RegexOption.IGNORE_CASE) to "उपनयन",
    Regex("gauna|गौना|द्विरागमन|dwiragaman", RegexOption.IGNORE_CASE) to "द्विरागमन",
    Regex("griha|गृह|housewarming|grih", RegexOption.IGNORE_CASE) to "गृहप्रवेश",
)

/** Answers a question from the panchang data alone (section 9.2 of the engineering plan). */
fun Panchang.answer(question: String, today: LocalDate, lang: String): PAnswer {
    val s = question.lowercase().trim()
    val x = day(today) ?: return PAnswer(PTx.notFound.pick(lang), source = false, offerPandit = true)
    val w = { d: LocalDate -> day(d)?.weekday?.pick(lang).orEmpty() }

    if (Regex("bhadra|भद्रा|panchak|पंचक|भदवा").containsMatchIn(s)) {
        val c = x.events.filter { it.c == "caution" }
        return if (c.isNotEmpty()) PAnswer("${PTx.bhadraToday.pick(lang)}: " + c.joinToString(", ") { "**${it.n?.pick(lang)}** ${cautionText(it, lang)}" } + ".")
        else PAnswer(PTx.noBhadra.pick(lang))
    }
    for ((re, k) in MUHW) if (re.containsMatchIn(s)) {
        val m = muhurat.firstOrNull { it.key == k } ?: continue
        val ds = m.dates.filter { !it.isBefore(today) }.take(5)
        if (ds.isEmpty()) return PAnswer(PTx.noMore.pick(lang))
        return PAnswer(PTx.muhNext(m.name.pick(lang), lang) + "\n" + ds.joinToString(", ") { "**${dateLabel(it, lang)}** (${w(it)})" }, ds.first())
    }
    for (v in VRATW) if (v.re.containsMatchIn(s)) {
        val d = days.values.sortedBy { it.date }.firstOrNull { y ->
            y.date.isAfter(today) && when (v.key) {
                "पूर्णिमा" -> y.tithiN == 15
                "अमावस्या" -> y.tithiN == 30
                else -> y.events.any { it.t.hi.orEmpty().contains(v.key) }
            }
        }
        if (d != null) {
            val e = d.events.firstOrNull { it.t.hi.orEmpty().contains(v.key) }
            return PAnswer("${PTx.nextOf(v.name.pick(lang), lang)}: **${dateLabel(d.date, lang)}**${if (e != null) " · " + e.t.pick(lang) else ""}", d.date)
        }
    }
    var k2 = s
    ALIASES.forEach { (a, b) -> if (s.contains(a)) k2 = b }
    val bare = s.replace(Regex("kab|hai|when|is|\\?|कब|है|कहिया|अछि"), "").trim().ifEmpty { "@@" }
    val fe = fests.firstOrNull { f ->
        !f.date.isBefore(today) && (f.name.hi.orEmpty().contains(k2) || f.name.mai.orEmpty().contains(k2) || f.name.en.orEmpty().lowercase().contains(bare))
    }
    if (fe != null && k2.length > 1) return PAnswer("**${fe.name.pick(lang)}**: ${w(fe.date)}, ${dateLabel(fe.date, lang, true)}", fe.date)

    if (Regex("kal|tomorrow|कल|काल्हि").containsMatchIn(s)) {
        val y = day(today.plusDays(1)) ?: return PAnswer(PTx.noMore.pick(lang))
        val ev = y.events.filter { it.c != "info" && it.c != "travel" }
        return PAnswer(
            "${PTx.tomorrow.pick(lang)}: **${y.tithi.pick(lang)}**" + (if (ev.isNotEmpty()) " · " + ev.joinToString(" · ") { if (it.c == "caution") "${it.n?.pick(lang)} ${cautionText(it, lang)}" else it.t.pick(lang) } else ""),
            y.date,
        )
    }
    if (Regex("aaj|today|आज|आइ|tithi|तिथि|पर्व|त्योहार|festival|पाबनि").containsMatchIn(s)) {
        val ev = x.events.filter { it.major || it.c == "puja" || it.c == "snan" }
        if (ev.isNotEmpty()) return PAnswer("${PTx.today.pick(lang)} (${dateLabel(today, lang)}): **${ev.joinToString(" · ") { it.t.pick(lang) }}**\n${PTx.tithi.pick(lang)}: ${x.tithi.pick(lang)}", today)
        val u = upcoming(today.plusDays(1), 1).firstOrNull() ?: return PAnswer(PTx.calm.pick(lang))
        return PAnswer("${PTx.noToday.pick(lang)} **${u.name.pick(lang)}**, ${dateLabel(u.date, lang)}", u.date)
    }
    return PAnswer(PTx.notFound.pick(lang), source = false, offerPandit = true)
}

// ───────────────────────── Notifications (section 9.1) ─────────────────────────

/** One notification: [date] is the day the tap opens. */
data class PNotice(val title: String, val body: String, val date: LocalDate, val festival: Boolean)

/**
 * The 6 am message for [today], or null. It is sent only on days with a festival or vrat. When
 * tomorrow has a belled festival as well, it carries a "कल: …" line and the 7 pm reminder is skipped,
 * so there is never more than one message a day.
 */
fun Panchang.morningNotice(today: LocalDate, bells: Set<LocalDate>, lang: String): PNotice? {
    val x = day(today) ?: return null
    val big = x.events.filter { it.major }
    if (big.isEmpty()) return null
    val cau = x.events.filter { it.c == "caution" }
    val title = "${PTx.today.pick(lang)}: ${big.joinToString(" · ") { it.t.pick(lang) }}"
    val next = day(today.plusDays(1))
    val tend = x.tithiEnd
    var body = x.tithi.pick(lang) + (if (tend != null && next != null) " ${clockText(tend, lang)} ${PTx.till.pick(lang)}, ${PTx.then.pick(lang)} ${next.tithi.pick(lang)}" else "") + "."
    if (cau.isNotEmpty()) body += " " + cau.joinToString(". ") { "${it.n?.pick(lang)}: ${cautionText(it, lang)}" } + "."
    val tm = today.plusDays(1)
    if (tm in bells) eveningNotice(today, bells, lang, force = true)?.let { body += "\n${PTx.tomorrow.pick(lang)}: ${festName(tm, lang)}" }
    return PNotice(title, body, today, false)
}

private fun Panchang.festName(d: LocalDate, lang: String): String =
    festsOn(d).joinToString(" · ") { it.name.pick(lang) }.ifEmpty { day(d)?.events?.firstOrNull { it.major }?.t?.pick(lang).orEmpty() }

/** The 7 pm reminder the evening before a belled festival, or null (also null when the morning message already said it). */
fun Panchang.eveningNotice(today: LocalDate, bells: Set<LocalDate>, lang: String, force: Boolean = false): PNotice? {
    val tm = today.plusDays(1)
    if (tm !in bells) return null
    if (!force && day(today)?.events?.any { it.major } == true) return null
    val name = festName(tm, lang).ifEmpty { return null }
    val info = FEST_INFO[tm]
    val body = info?.steps?.joinToString(" · ") { it.first.pick(lang) } ?: "${day(tm)?.weekday?.pick(lang).orEmpty()}, ${dateLabel(tm, lang, true)} · ${day(tm)?.tithi?.pick(lang).orEmpty()}"
    return PNotice("${PTx.tomorrow.pick(lang)}: $name 🪔", body, tm, true)
}
