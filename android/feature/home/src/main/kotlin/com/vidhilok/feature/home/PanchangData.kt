package com.vidhilok.feature.home

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.min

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
    /** Minutes from this day's midnight when the tithi ends (over 1440 when it ends the next day), or null. */
    val tithiEndAbs: Int?,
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

    /** The printed rules (good and quiet days, Bhadra, hours to avoid) applied to this edition. */
    internal val book: PanBook by lazy { PanBook(this) }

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
                    clockOf(t.optString("end"))?.let { m -> ChronoUnit.DAYS.between(d, LocalDate.parse(t.getString("end").substring(0, 10))).toInt() * 1440 + m },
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
    "enFull" to listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"),
)

/** [lang] is "mai", "hi", "en" (short) or "enFull"; anything else falls back to Hindi rather than failing. */
internal fun monthName(m: Int, lang: String) = (P_MONTHS[lang] ?: P_MONTHS.getValue("hi"))[m - 1]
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
    val sunrise = Localized("सूर्योदय", "सूर्योदय", "Sunrise")
    val sunset = Localized("सूर्यास्त", "सूर्यास्त", "Sunset")
    val remind = Localized("मोन पाड़ू", "याद दिलाएँ", "Remind me")
    val reminded = Localized("मोन पाड़ि देब", "याद दिलाएँगे", "Reminder on")
    val src = Localized("स्रोत: मिथिला पंचांग १४३४", "स्रोत: मिथिला पंचांग १४३४", "Source: Mithila Panchang 1434")
    val bhadraToday = Localized("आइ भद्रा", "आज भद्रा", "Bhadra today")

    fun inDays(n: Int, lang: String) = when (lang) {
        "en" -> if (n == 0) "today" else if (n == 1) "tomorrow" else "in $n days"
        "mai" -> if (n == 0) "आइ" else if (n == 1) "काल्हि" else "$n दिन बाद"
        else -> if (n == 0) "आज" else if (n == 1) "कल" else "$n दिन बाद"
    }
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
internal data class FestInfo(val steps: List<Pair<Localized, Localized>>, val mithila: Localized, val bookId: String?)

internal val FEST_INFO: Map<LocalDate, FestInfo> = mapOf(
    LocalDate.of(2027, 1, 15) to FestInfo(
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

// ───────────────────────── Notifications (section 9.1) ─────────────────────────

/** One notification: [date] is the day the tap opens. */
data class PNotice(val title: String, val body: String, val date: LocalDate, val festival: Boolean)

/**
 * The 6 am message for [today], or null. It is sent only on days with a festival or vrat. When
 * tomorrow has a belled festival as well, it carries a "कल: …" line and the 7 pm reminder is skipped,
 * so there is never more than one message a day.
 */
fun Panchang.morningNotice(today: LocalDate, bells: Set<LocalDate>, lang: String, everyDay: Boolean = false): PNotice? {
    val x = day(today) ?: return null
    val big = x.events.filter { it.major }
    if (big.isEmpty() && !everyDay) return null
    val cau = x.events.filter { it.c == "caution" }
    val title = if (big.isEmpty()) "${PTx.today.pick(lang)}: ${x.tithi.pick(lang)} · ${x.paksha.pick(lang).short()}" else "${PTx.today.pick(lang)}: ${big.joinToString(" · ") { it.t.pick(lang) }}"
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
fun Panchang.eveningNotice(today: LocalDate, bells: Set<LocalDate>, lang: String, force: Boolean = false, everyDay: Boolean = false): PNotice? {
    val tm = today.plusDays(1)
    if (tm !in bells) return null
    if (!force && morningSentFor(today, bells, everyDay)) return null
    val name = festName(tm, lang).ifEmpty { return null }
    val info = FEST_INFO[tm]
    val body = info?.steps?.joinToString(" · ") { it.first.pick(lang) } ?: "${day(tm)?.weekday?.pick(lang).orEmpty()}, ${dateLabel(tm, lang, true)} · ${day(tm)?.tithi?.pick(lang).orEmpty()}"
    return PNotice("${PTx.tomorrow.pick(lang)}: $name 🪔", body, tm, true)
}

/** True when the 6 am message of [today] is sent and already carries tomorrow's festival. */
private fun Panchang.morningSentFor(today: LocalDate, bells: Set<LocalDate>, everyDay: Boolean): Boolean =
    (everyDay || day(today)?.events?.any { it.major } == true) && today.plusDays(1) in bells

/**
 * Caution windows (भद्रा, पंचक) of a day as minutes from its midnight: a window that runs past
 * midnight ends after 1440, one carried over from yesterday starts before 0.
 */
data class PCaution(val e: PEvent, val start: Int, val end: Int)

fun PDay.cautions(): List<PCaution> = events.filter { it.c == "caution" }.mapNotNull { e ->
    val a = e.at
    when {
        e.k == "range" && a.size >= 2 -> PCaution(e, a[0], if (a[1] < a[0]) a[1] + 1440 else a[1])
        e.k == "from" && a.isNotEmpty() -> PCaution(e, a[0], 1440 + 600)
        e.k == "to" && a.isNotEmpty() -> PCaution(e, -600, a[0])
        else -> null
    }
}

/** How full the moon is on this tithi: 0 at अमावस्या, 1 at पूर्णिमा. */
val PDay.lit: Float get() = if (tithiN == 30) 0f else if (shukla) min(tithiN, 15) / 15f else 1f - min(tithiN, 15) / 15f
