package com.vidhilok.feature.home

import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * The Panchang's reckoning for design v15. First source: the printed Mithila Panchang 1434 (the app's
 * bundled data) and its printed rules (pages 3 and 33: siddha, amrit, mrityu and adham days, adhpahara,
 * dikshool, travel nakshatras). Yoga, nakshatra change and moonrise come from [Sky]. Rahu kaal, Abhijit
 * and which yogas to avoid follow general tradition.
 */

/** A stretch of a day in minutes from its midnight, [a] up to (not including) [z]; below 0 or over 1440 it lies in the next or previous day. */
internal data class PanSpan(val a: Int, val z: Int) {
    val len get() = z - a
    operator fun contains(m: Int) = m in a until z
    fun meets(o: PanSpan) = a < o.z && z > o.a
}

/** The deities with a picture; [c] is the page's accent on their day. */
internal enum class PanGod(val pic: Int, val c: Color, val title: Localized) {
    DURGA(R.drawable.god_durga, Color(0xFFA31F3A), Localized("माँ दुर्गा", "माँ दुर्गा", "Maa Durga")),
    HANUMAN(R.drawable.god_hanuman, Color(0xFFB8451A), Localized("हनुमान जी", "हनुमान जी", "Hanuman ji")),
    SHIV(R.drawable.god_shiv, Color(0xFF3A5796), Localized("शिव जी", "शिव जी", "Shiv ji")),
    GANESH(R.drawable.god_ganesh, Color(0xFF23794A), Localized("गणेश जी", "गणेश जी", "Ganesh ji")),
    SURYA(R.drawable.god_surya, Color(0xFFB8560F), Localized("सूर्यदेव", "सूर्यदेव", "Suryadev")),
    VISHNU(R.drawable.god_vishnu, Color(0xFF2F4BA0), Localized("विष्णु जी", "विष्णु जी", "Vishnu ji")),
    RAM(R.drawable.god_ram, Color(0xFF1F6F68), Localized("श्रीराम", "श्रीराम", "Shri Ram")),
    KRISHNA(R.drawable.god_krishna, Color(0xFF2E6A86), Localized("श्रीकृष्ण", "श्रीकृष्ण", "Shri Krishna")),
    LAKSHMI(R.drawable.god_lakshmi, Color(0xFFA23260), Localized("माँ लक्ष्मी", "माँ लक्ष्मी", "Maa Lakshmi")),
    SARASWATI(R.drawable.god_saraswati, Color(0xFF53649A), Localized("माँ सरस्वती", "माँ सरस्वती", "Maa Saraswati")),
    SATYA(R.drawable.god_satya, Color(0xFF8A5F0C), Localized("सत्यनारायण", "सत्यनारायण", "Satyanarayan")),
}

/** The deity of each weekday, Sunday first. */
internal val PAN_VAAR = listOf(PanGod.SURYA, PanGod.SHIV, PanGod.HANUMAN, PanGod.GANESH, PanGod.VISHNU, PanGod.DURGA, PanGod.HANUMAN)

internal enum class PanDir { N, E, S, W }

/** What people ask a Panditji about. [printed] is the panchang's own list of dates for it. */
internal enum class PanWork(val printed: String? = null) {
    PUJA, TRAVEL, BUY, NAYA, VIVAH("विवाह"), GRIHA("गृहप्रवेश"), MUNDAN("मुण्डन"), JANEU("उपनयन"), GAUNA("द्विरागमन"),
}

internal enum class PanWhy { KHAR, LIST, QUIET, PLAIN, SIDDHA, AMRIT, YOGA, BHADRA, DIK, DIK_FREE, NAK_NO, NAK_MID, NAK_YES, MOON }

/** [v]: 2 good · 1 with care · 0 not on this day. */
internal data class PanAnswer(val v: Int, val why: List<PanWhy>, val next: List<LocalDate>, val hours: List<PanSpan>)

/** What a moment of the day is; [v] 2 good · 1 neutral · 0 avoid. */
internal enum class PanHour(val v: Int) { BHADRA(0), ADH_RAHU(0), ADH(0), RAHU(0), BRAHMA(2), ABHIJIT(2), SANDHYA(2), GOOD(2), REST(1) }

/** One of the eight parts of daylight. [v]: 2 good · 1 partly (Bhadra in it) · 0 avoid. */
internal data class PanPetal(val span: PanSpan, val v: Int, val hour: PanHour, val bhadra: PanSpan?, val abhijit: Boolean)

/** A festival or vrat of a day; [kind] says whose it is and what to do, where we know it. */
internal data class PanSpecial(val hi: String, val name: Localized, val fest: Boolean, val kind: PanKind?) {
    val god get() = kind?.god

    /** Shown with the deity's picture instead of the moon. */
    val pictured get() = god != null && (fest || "एकादशी" in hi)
}

private val SIDDHA = listOf(listOf(3, 8, 13), listOf(1, 6, 11), listOf(3, 8, 13), listOf(2, 7, 12), listOf(5, 10, 15), listOf(1, 6, 11), listOf(4, 9, 14))
private val AMRIT = listOf(listOf(5, 10, 15), listOf(5, 10, 15), listOf(2, 7, 12), listOf(1, 6, 11), listOf(3, 8, 13), listOf(4, 9, 14), listOf(1, 6, 11))
private val MRITYU = listOf(listOf(1, 6, 11), listOf(2, 7, 12), listOf(1, 6, 11), listOf(3, 8, 13), listOf(4, 9, 14), listOf(2, 7, 12), listOf(5, 10, 15))
private val ADHAM = listOf(12, 11, 10, 3, 6, 2, 7)
private val ADHPAHARA = listOf(listOf(4, 5), listOf(2, 7), listOf(2, 6), listOf(3, 5), listOf(7, 8), listOf(3, 4), listOf(1, 6, 8))
private val DIKSHOOL = listOf(PanDir.W, PanDir.E, PanDir.N, PanDir.N, PanDir.S, PanDir.W, PanDir.E)
private val RAHU_PART = listOf(8, 2, 7, 5, 6, 4, 3)
private val TRAVEL_GOOD = setOf(0, 4, 7, 12, 16, 21, 26)
private val TRAVEL_AVOID = setOf(1, 2, 5, 8, 9, 11, 15, 20, 25)
private val RASHI_DIR = mapOf(
    "Aries" to PanDir.E, "Leo" to PanDir.E, "Sagittarius" to PanDir.E, "Virgo" to PanDir.S, "Taurus" to PanDir.S, "Capricorn" to PanDir.S,
    "Gemini" to PanDir.W, "Libra" to PanDir.W, "Aquarius" to PanDir.W, "Cancer" to PanDir.N, "Scorpio" to PanDir.N, "Pisces" to PanDir.N,
)
private val SHIV_SHUKLA = setOf(2, 5, 6, 9, 12, 13)
private val SHIV_KRISHNA = setOf(1, 4, 5, 8, 11, 30)
private val YOGA_AVOID = setOf(0, 5, 8, 9, 12, 14, 16, 18, 26)

/** Bhadra is a fixed half of eight tithis a month: tithi index 1…30 to its half (0 first, 1 second). */
private val BHADRA_HALF = mapOf(4 to 1, 8 to 0, 11 to 1, 15 to 0, 18 to 1, 22 to 0, 25 to 1, 29 to 0)

/** A day read by the printed rules. The costly parts (sky, Bhadra) are worked out when first asked for. */
internal class PanDay(private val book: PanBook, val x: PDay) {
    val date: LocalDate = x.date

    /** Weekday, Sunday 0. */
    val w = date.sundayIndex()
    val n = x.tithiN

    /** Tithi of the lunar month: 1–15 Shukla, 16–30 Krishna. */
    val t = Sky.tithiIndex(x)
    val sr = x.sunrise
    val ss = x.sunset
    val quiet = n in MRITYU[w] || ADHAM[w] == n

    /** 0 quiet · 1 even · 2 Siddha · 3 Amrit. */
    val level = (n in AMRIT[w]).let { amrit ->
        val siddha = n in SIDDHA[w]
        if (quiet) (if (amrit || siddha) 1 else 0) else if (amrit) 3 else if (siddha) 2 else 1
    }

    /** The panchang's nakshatra, 0 Ashwini … 26 Revati. */
    val nak = max(0, Sky.nakIndex(x))
    val travel = if (nak in TRAVEL_GOOD) 2 else if (nak in TRAVEL_AVOID) 0 else 1
    val dik = DIKSHOOL[w]
    val moonDir: PanDir? = RASHI_DIR[x.moonRashi.en.orEmpty().substringBefore(' ')]
    val shiv = n in if (x.shukla) SHIV_SHUKLA else SHIV_KRISHNA
    val khar: ClosedRange<LocalDate>? get() = book.khar(date)

    val yoga by lazy { Sky.yogaAt(Sky.jd(date, sr.toDouble())) }
    val yogaOk get() = yoga !in YOGA_AVOID

    /** A day to begin things: Siddha or Amrit, with a good yoga. */
    val good get() = level >= 2 && yogaOk

    val karana by lazy { Sky.karana(book.p, x) }
    val sky by lazy { Sky.day(book.p, x) }
    val tithiEnd by lazy { Sky.tithiEnd(book.p, x) }

    /** Bhadra touching this day, in this day's minutes. */
    val bhadra: List<PanSpan> by lazy { book.bhadraOn(date) }

    private fun part(i: Int) = ((ss - sr) / 8f).let { g -> PanSpan((sr + g * (i - 1)).roundToInt(), (sr + g * i).roundToInt()) }
    val adh = ADHPAHARA[w].map { part(it) }
    val rahu = part(RAHU_PART[w])

    /** Abhijit, the muhurta around midday; not counted on a Wednesday. */
    val abhijit: PanSpan? = if (w == 3) null else ((sr + ss) / 2f).let { PanSpan((it - 24).roundToInt(), (it + 24).roundToInt()) }
    val brahma = PanSpan(sr - 96, sr - 48)
    val sandhya = PanSpan(ss, ss + 72)

    /** Bhadra during daylight. */
    val dayBhadra get() = bhadra.any { it.z > sr && it.a < ss }

    /** Open daylight: adhpahara, Rahu kaal and Bhadra taken out, pieces of 25 minutes or more. */
    val hours: List<PanSpan> by lazy {
        (adh + rahu + bhadra).fold(listOf(PanSpan(sr, ss))) { open, cut ->
            open.flatMap { s -> if (!s.meets(cut)) listOf(s) else listOf(PanSpan(s.a, cut.a), PanSpan(cut.z, s.z)).filter { it.len >= 25 } }
        }
    }

    /** Abhijit where it is clear, else the longest open stretch, else the evening aarti. */
    val best: PanSpan by lazy {
        val ab = abhijit
        val h = ab?.let { hours.firstOrNull { q -> q.z > ab.a + 10 && q.a < ab.z - 10 } }
        if (ab != null && h != null) PanSpan(max(h.a, ab.a), min(h.z, ab.z)) else hours.maxByOrNull { it.len } ?: sandhya
    }

    /** How the five limbs (tithi, vaar, nakshatra, yoga, karana) stand: 2 good · 1 fair · 0 take care. */
    val stars: List<Int> by lazy {
        val kar = karana.index
        listOf(
            if (quiet && level == 0) 0 else if (level >= 2) 2 else if (n in setOf(4, 9, 14, 30)) 1 else 2,
            if (w == 2 || w == 6) 1 else 2,
            travel,
            if (yogaOk) 2 else 0,
            if (kar == 7) 0 else if (kar == 0 || kar > 7 || dayBhadra) 1 else 2,
        )
    }

    fun hourAt(m: Int): PanHour {
        val a = adh.any { m in it }
        val r = m in rahu
        return when {
            bhadra.any { m in it } -> PanHour.BHADRA
            a && r -> PanHour.ADH_RAHU
            a -> PanHour.ADH
            r -> PanHour.RAHU
            m in brahma -> PanHour.BRAHMA
            abhijit?.contains(m) == true -> PanHour.ABHIJIT
            m in sandhya -> PanHour.SANDHYA
            m in sr until ss -> PanHour.GOOD
            else -> PanHour.REST
        }
    }

    val petals: List<PanPetal> by lazy {
        (1..8).map { i ->
            val s = part(i)
            val h = hourAt((s.a + s.z) / 2)
            val b = bhadra.firstOrNull { it.meets(s) }
            PanPetal(s, if (h.v == 0) 0 else if (b != null) 1 else 2, h, b, abhijit?.meets(s) == true)
        }
    }
}

/** The whole edition read by the printed rules. Safe to use from any thread. */
internal class PanBook(val p: Panchang) {
    private val memo = ConcurrentHashMap<LocalDate, PanDay>()
    private val specials = ConcurrentHashMap<LocalDate, List<PanSpecial>>()
    private val sorted = p.days.values.sortedBy { it.date }
    private val kharmas = p.kharmas()

    fun day(d: LocalDate): PanDay? = memo[d] ?: p.day(d)?.let { x -> PanDay(this, x).also { memo[d] = it } }
    fun khar(d: LocalDate) = kharmas.on(d)
    fun index(d: LocalDate) = daysBetween(p.first, d)
    val size = daysBetween(p.first, p.last) + 1

    /**
     * Bhadra in minutes from the edition's first midnight. The panchang prints only some of them; the rest
     * are worked out from its own tithi times.
     */
    private val bhadra: List<PanSpan> by lazy {
        val printed = mutableListOf<PanSpan>()
        var open: Int? = null
        for (x in sorted) {
            val b = index(x.date) * 1440
            for (e in x.events) {
                val en = e.t.en.orEmpty()
                if (e.c != "caution" || !en.startsWith("Bhadra") || e.at.isEmpty()) continue
                val nextDay = if ("(+1d)" in en) 1440 else 0
                when (e.k) {
                    "range" -> if (e.at.size >= 2) printed += PanSpan(b + e.at[0], b + e.at[1] + if (e.at[1] < e.at[0]) 1440 else 0)
                    "from" -> open = b + nextDay + e.at[0]
                    "to" -> {
                        val z = b + nextDay + e.at[0]
                        open?.let { if (z > it && z - it < 900) printed += PanSpan(it, z) }
                        open = null
                    }
                }
            }
        }
        // each tithi with the minute it ends; a tithi that no sunrise saw is spread between its neighbours
        val ends = mutableListOf<Pair<Int, Int>>()
        for (x in sorted) {
            val t = Sky.tithiIndex(x)
            val z = index(x.date) * 1440 + (x.tithiEndAbs ?: continue)
            val last = ends.lastOrNull()
            if (last?.first == t) { ends[ends.lastIndex] = t to z; continue }
            if (last != null) {
                val miss = (t - last.first + 30) % 30 - 1
                if (miss in 1..3) for (k in 1..miss) ends += (last.first + k - 1) % 30 + 1 to (last.second + (z - last.second) * k / (miss + 1f)).roundToInt()
            }
            ends += t to z
        }
        val worked = ends.mapIndexedNotNull { i, (t, z) ->
            val half = BHADRA_HALF[t] ?: return@mapIndexedNotNull null
            val s = if (i > 0) ends[i - 1].second else z - 1417
            val m = (s + z) / 2
            if (half == 1) PanSpan(m, z) else PanSpan(s, m)
        }
        (printed + worked.filter { w -> printed.none { it.meets(w) } }).sortedBy { it.a }
    }

    fun bhadraOn(d: LocalDate): List<PanSpan> {
        val b = index(d) * 1440
        return bhadra.filter { it.z > b && it.a < b + 1440 }.map { PanSpan(it.a - b, it.z - b) }
    }

    private fun datesOf(w: PanWork): List<LocalDate> = p.muhurat.firstOrNull { it.key == w.printed }?.dates.orEmpty()

    private fun after(d: LocalDate, test: (PanDay) -> Boolean): List<LocalDate> {
        val out = mutableListOf<LocalDate>()
        var q = d.plusDays(1)
        while (!q.isAfter(p.last) && out.size < 4) { if (day(q)?.let(test) == true) out += q; q = q.plusDays(1) }
        return out
    }

    private fun fits(work: PanWork, q: PanDay, dir: PanDir?): Boolean = when (work) {
        PanWork.PUJA -> true
        PanWork.TRAVEL -> q.dik != dir && q.travel == 2
        PanWork.BUY -> q.level >= 2 && q.yogaOk
        PanWork.NAYA -> q.level >= 2 && q.yogaOk && q.khar == null
        else -> q.date in datesOf(work)
    }

    /** Is [d] good for the work: the calendar's question, without the reasons. */
    fun goodFor(work: PanWork, d: LocalDate, dir: PanDir?): Boolean = day(d)?.let { fits(work, it, dir) } == true

    /** The answer for [work] on [d], with its reasons, the next good days and the hours. */
    fun answer(work: PanWork, d: LocalDate, dir: PanDir? = null): PanAnswer {
        val x = day(d) ?: return PanAnswer(0, emptyList(), emptyList(), emptyList())
        if (work == PanWork.PUJA) return PanAnswer(2, emptyList(), after(d) { it.shiv }, listOf(x.brahma, PanSpan(x.sr, x.sr + 120), x.sandhya))
        if (work.printed != null) {
            val dates = datesOf(work)
            val ok = d in dates
            return PanAnswer(if (ok) 2 else 0, if (ok) emptyList() else listOf(if (x.khar != null) PanWhy.KHAR else PanWhy.LIST), dates.filter { it.isAfter(d) }.sorted().take(4), emptyList())
        }
        val why = mutableListOf<PanWhy>()
        val v: Int
        if (work == PanWork.TRAVEL) {
            val barred = dir != null && x.dik == dir
            v = if (barred) 0 else if (x.travel == 0) 1 else 2
            why += if (barred) PanWhy.DIK else PanWhy.DIK_FREE
            why += listOf(PanWhy.NAK_NO, PanWhy.NAK_MID, PanWhy.NAK_YES)[x.travel]
            if (dir != null && !barred && x.moonDir == dir) why += PanWhy.MOON
        } else {
            val kharmas = work == PanWork.NAYA && x.khar != null
            v = if (x.level == 0 || kharmas) 0 else if (x.good) 2 else 1
            if (kharmas) why += PanWhy.KHAR
            why += listOf(PanWhy.QUIET, PanWhy.PLAIN, PanWhy.SIDDHA, PanWhy.AMRIT)[x.level]
            if (!x.yogaOk) why += PanWhy.YOGA
            if (x.dayBhadra) why += PanWhy.BHADRA
        }
        return PanAnswer(v, why, after(d) { fits(work, it, dir) }, if (v > 0) x.hours else emptyList())
    }

    /** The day's festivals first, then its vrats; Purnima and Amavasya stand in when there is neither. */
    fun special(d: LocalDate): List<PanSpecial> = specials.getOrPut(d) {
        val x = p.day(d) ?: return@getOrPut emptyList()
        val out = LinkedHashMap<String, PanSpecial>()
        fun put(n: Localized, fest: Boolean) {
            val hi = n.hi ?: n.mai ?: return
            out.getOrPut(hi) { PanSpecial(hi, Localized(n.mai?.short(), hi.short(), (n.en ?: hi).short()), fest, panKind(hi)) }
        }
        p.festsOn(d).forEach { put(it.name, true) }
        x.events.filter { it.c == "vrat" }.forEach { put(it.t, false) }
        if (out.isEmpty() && (x.tithiN == 15 || x.tithiN == 30)) {
            val word = if (x.tithiN == 15) "Purnima" else "Amavasya"
            x.events.filter { word in it.t.en.orEmpty() }.forEach { put(it.t, false) }
        }
        out.values.toList()
    }

    /** The festival or vrat the day is named after. */
    fun head(d: LocalDate): PanSpecial? = special(d).let { s -> s.firstOrNull { it.fest } ?: s.firstOrNull() }

    /** The deity at the centre of the day: its festival's or vrat's, else the weekday's. */
    fun godOf(d: LocalDate): PanGod =
        special(d).firstOrNull { it.god != null && (it.fest || VRAT_GOD.containsMatchIn(it.hi)) }?.god ?: PAN_VAAR[d.sundayIndex()]

    /** The next festivals from [d], one a day. */
    fun festsFrom(d: LocalDate, n: Int = 9): List<Pair<LocalDate, PanSpecial>> {
        val out = mutableListOf<Pair<LocalDate, PanSpecial>>()
        var q = d
        while (!q.isAfter(p.last) && out.size < n) {
            val s = special(q).filter { (it.fest && !MINOR.containsMatchIn(it.hi)) || "एकादशी" in it.hi || "शिवरात्रि" in it.hi }
            (s.firstOrNull { "मकर" in it.hi } ?: s.firstOrNull())?.let { out += q to it }
            q = q.plusDays(1)
        }
        return out
    }

    /** The first day from [from] on which the Moon is in nakshatra [nak]. */
    fun visit(nak: Int, from: LocalDate): LocalDate? = (0L..40L).firstNotNullOfOrNull { k -> from.plusDays(k).takeIf { day(it)?.nak == nak } }

    companion object {
        /** Days that only open or close a longer observance. */
        val MINOR = Regex("आरम्भ|आरंभ|समाप्त|अंत|दशतारक|शुरू")
        private val VRAT_GOD = Regex("एकादशी|चतुर्थी|पूर्णिमा|प्रदोष")
    }
}
