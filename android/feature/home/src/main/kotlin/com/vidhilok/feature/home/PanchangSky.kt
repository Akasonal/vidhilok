package com.vidhilok.feature.home

import java.time.LocalDate
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/*
 * What the bundled Mithila Panchang does not carry, worked out on the phone:
 *  - yoga, and when the yoga and the nakshatra change: from the Sun and the Moon (shortened
 *    Meeus series, sidereal by the Lahiri ayanamsa), good to a few minutes;
 *  - moonrise and moonset, for Darbhanga, in Indian time;
 *  - karana, from the panchang's own tithi times (each tithi has two karanas, one per half);
 *  - Yamaganda and Brahma muhurat, from the panchang's sunrise and sunset.
 * The panchang's own values (tithi, its end, nakshatra name, sunrise, sunset) always come first.
 */

/** The parts of a day that are worked out, all in minutes from that day's midnight (over 1440 = next day). */
internal data class SkyDay(
    val yoga: Int,
    val yogaEnd: Int?,
    /** When the panchang's nakshatra ends, or null when our reckoning does not agree on the nakshatra. */
    val nakEnd: Int?,
    val moonrise: Int?,
    val moonset: Int?,
    val karana: Int,
    val karanaEnd: Int?,
)

internal object Sky {
    private const val LAT = 26.1542
    private const val LON = 85.8918
    private fun r(d: Double) = Math.toRadians(d)
    private fun norm(x: Double) = ((x % 360) + 360) % 360

    private val NAK_EN = listOf(
        "Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra", "Punarvasu", "Pushya", "Ashlesha", "Magha",
        "Purva Phalguni", "Uttara Phalguni", "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha", "Mula",
        "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishtha", "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati",
    )

    /** Julian day of [min] minutes (Indian time) after the midnight that starts [d]. */
    fun jd(d: LocalDate, min: Double) = d.toEpochDay() + 2440587.5 + (min - 330) / 1440.0

    fun sunLon(jd: Double): Double {
        val t = (jd - 2451545) / 36525
        val l0 = norm(280.46646 + 36000.76983 * t)
        val m = norm(357.52911 + 35999.05029 * t)
        val c = (1.914602 - 0.004817 * t) * sin(r(m)) + 0.019993 * sin(r(2 * m)) + 0.000289 * sin(r(3 * m))
        return norm(l0 + c - 0.00569 - 0.00478 * sin(r(125.04 - 1934.136 * t)))
    }

    // D, M, M', F multipliers and the coefficient (1e-6 degrees)
    private val LON_T = intArrayOf(
        0, 0, 1, 0, 6288774, 2, 0, -1, 0, 1274027, 2, 0, 0, 0, 658314, 0, 0, 2, 0, 213618, 0, 1, 0, 0, -185116,
        0, 0, 0, 2, -114332, 2, 0, -2, 0, 58793, 2, -1, -1, 0, 57066, 2, 0, 1, 0, 53322, 2, -1, 0, 0, 45758,
        0, 1, -1, 0, -40923, 1, 0, 0, 0, -34720, 0, 1, 1, 0, -30383, 2, 0, 0, -2, 15327, 0, 0, 1, 2, -12528,
        0, 0, 1, -2, 10980, 4, 0, -1, 0, 10675, 0, 0, 3, 0, 10034, 4, 0, -2, 0, 8548, 2, 1, -1, 0, -7888,
        2, 1, 0, 0, -6766, 1, 0, -1, 0, -5163, 1, 1, 0, 0, 4987, 2, -1, 1, 0, 4036, 2, 0, 2, 0, 3994,
        4, 0, 0, 0, 3861, 2, 0, -3, 0, 3665, 0, 1, -2, 0, -2689, 2, 0, -1, 2, -2602, 2, -1, -2, 0, 2390,
        1, 0, 1, 0, -2348, 2, -2, 0, 0, 2236, 0, 1, 2, 0, -2120, 0, 2, 0, 0, -2069,
    )
    private val LAT_T = intArrayOf(
        0, 0, 0, 1, 5128122, 0, 0, 1, 1, 280602, 0, 0, 1, -1, 277693, 2, 0, 0, -1, 173237, 2, 0, -1, 1, 55413,
        2, 0, -1, -1, 46271, 2, 0, 0, 1, 32573, 0, 0, 2, 1, 17198, 2, 0, 1, -1, 9266, 0, 0, 2, -1, 8822,
        2, -1, 0, -1, 8216, 2, 0, -2, -1, 4324, 2, 0, 1, 1, 4200,
    )

    /** The Moon's ecliptic longitude and latitude, degrees. */
    fun moon(jd: Double): Pair<Double, Double> {
        val t = (jd - 2451545) / 36525
        val lp = norm(218.3164477 + 481267.88123421 * t)
        val d = norm(297.8501921 + 445267.1114034 * t)
        val m = norm(357.5291092 + 35999.0502909 * t)
        val mp = norm(134.9633964 + 477198.8675055 * t)
        val f = norm(93.2720950 + 483202.0175233 * t)
        val e = 1 - 0.002516 * t
        fun sum(tab: IntArray): Double {
            var s = 0.0
            var i = 0
            while (i < tab.size) {
                var v = tab[i + 4] * sin(r(tab[i] * d + tab[i + 1] * m + tab[i + 2] * mp + tab[i + 3] * f))
                if (tab[i + 1] == 1 || tab[i + 1] == -1) v *= e
                if (tab[i + 1] == 2 || tab[i + 1] == -2) v *= e * e
                s += v
                i += 5
            }
            return s / 1e6
        }
        return norm(lp + sum(LON_T) - 0.00478 * sin(r(125.04 - 1934.136 * t))) to sum(LAT_T)
    }

    private fun ayanamsa(jd: Double) = 23.853 + (jd - 2451545) / 365.25 * 0.013969

    fun yogaAt(jd: Double) = floor(norm(sunLon(jd) + moon(jd).first - 2 * ayanamsa(jd)) / (360.0 / 27)).toInt()
    fun nakAt(jd: Double) = floor(norm(moon(jd).first - ayanamsa(jd)) / (360.0 / 27)).toInt()

    private fun moonAlt(jd: Double): Double {
        val (l, b) = moon(jd)
        val t = (jd - 2451545) / 36525
        val eps = r(23.439291 - 0.0130042 * t)
        val ra = atan2(sin(r(l)) * cos(eps) - tan(r(b)) * sin(eps), cos(r(l)))
        val dec = asin(sin(r(b)) * cos(eps) + cos(r(b)) * sin(eps) * sin(r(l)))
        val gmst = norm(280.46061837 + 360.98564736629 * (jd - 2451545) + 0.000387933 * t * t)
        val h = r(gmst + LON) - ra
        return Math.toDegrees(asin(sin(r(LAT)) * sin(dec) + cos(r(LAT)) * cos(dec) * cos(h)))
    }

    /** The first minute after [from] at which [f] changes, within a day and a half; null if it does not. */
    private fun change(d: LocalDate, from: Int, f: (Double) -> Int): Int? {
        val v0 = f(jd(d, from.toDouble()))
        var a = from
        var b = from + 20
        while (b < from + 2200) {
            if (f(jd(d, b.toDouble())) != v0) {
                while (b - a > 1) { val m = (a + b) / 2; if (f(jd(d, m.toDouble())) == v0) a = m else b = m }
                return b
            }
            a = b; b += 20
        }
        return null
    }

    /** Karana [k] 0…59 of the lunar month: 0 Kimstughna, 57 Shakuni, 58 Chatushpada, 59 Naga, else the seven movable ones in turn. */
    fun karanaName(k: Int): Int = when (k) { 0 -> 0; 57 -> 8; 58 -> 9; 59 -> 10; else -> 1 + (k - 1) % 7 }

    /** The tithi of the day 1…30 (Shukla 1–15, Krishna 16–30). */
    fun tithiIndex(x: PDay) = if (x.tithiN == 30) 30 else if (x.shukla) x.tithiN else 15 + x.tithiN

    /** The nakshatra the panchang prints for the day, 0 Ashwini … 26 Revati, or -1. */
    fun nakIndex(x: PDay) = NAK_EN.indexOf(x.nakshatra.en.orEmpty().trim())

    /** The karana at sunrise, when it ends, and whether it is the first half of the tithi. */
    data class Karana(val index: Int, val end: Int?, val firstHalf: Boolean)

    /** When the day's tithi ends, in minutes from the day's midnight; a tithi that runs through the whole day ends the next day. */
    fun tithiEnd(p: Panchang, x: PDay): Int? {
        val next = p.day(x.date.plusDays(1))
        return x.tithiEndAbs ?: next?.tithiEndAbs?.takeIf { next.tithiN == x.tithiN }?.plus(1440)
    }

    /** From the panchang's own tithi times: which half of the tithi sunrise falls in. */
    fun karana(p: Panchang, x: PDay): Karana {
        val t = tithiIndex(x)
        val end = tithiEnd(p, x)
        val prevDay = p.day(x.date.minusDays(1))
        val start = prevDay?.let { pd -> pd.tithiEndAbs?.takeIf { tithiIndex(pd) % 30 + 1 == t || tithiIndex(pd) == t - 1 }?.minus(1440) }
            ?: end?.minus(1417)
        val mid = if (start != null && end != null) (start + end) / 2 else null
        val firstHalf = mid != null && x.sunrise < mid
        val k = 2 * (t - 1) + if (firstHalf) 0 else 1
        return Karana(karanaName(k), if (firstHalf) mid else end, firstHalf)
    }

    fun day(p: Panchang, x: PDay): SkyDay {
        val d = x.date
        val sr = x.sunrise
        val j = jd(d, sr.toDouble())
        val yoga = yogaAt(j)
        val nakOk = nakIndex(x).let { it >= 0 && it == nakAt(j) }
        // moonrise and moonset: the Moon's centre at +0.125° (parallax, refraction and its size)
        var rise: Int? = null
        var set: Int? = null
        var prev = moonAlt(jd(d, 0.0)) - .125
        var m = 10
        while (m <= 1440) {
            val cur = moonAlt(jd(d, m.toDouble())) - .125
            if (prev < 0 && cur >= 0 && rise == null) rise = (m - 10 + 10 * (-prev) / (cur - prev)).toInt()
            if (prev >= 0 && cur < 0 && set == null) set = (m - 10 + 10 * prev / (prev - cur)).toInt()
            prev = cur; m += 10
        }
        val kar = karana(p, x)
        return SkyDay(
            yoga = yoga,
            yogaEnd = change(d, sr) { yogaAt(it) },
            nakEnd = if (nakOk) change(d, sr) { nakAt(it) } else null,
            moonrise = rise, moonset = set,
            karana = kar.index,
            karanaEnd = kar.end,
        )
    }

    val YOGA = listOf(
        "विष्कम्भ" to "Vishkambha", "प्रीति" to "Priti", "आयुष्मान" to "Ayushman", "सौभाग्य" to "Saubhagya", "शोभन" to "Shobhana",
        "अतिगण्ड" to "Atiganda", "सुकर्मा" to "Sukarma", "धृति" to "Dhriti", "शूल" to "Shula", "गण्ड" to "Ganda", "वृद्धि" to "Vriddhi",
        "ध्रुव" to "Dhruva", "व्याघात" to "Vyaghata", "हर्षण" to "Harshana", "वज्र" to "Vajra", "सिद्धि" to "Siddhi", "व्यतीपात" to "Vyatipata",
        "वरीयान" to "Variyan", "परिघ" to "Parigha", "शिव" to "Shiva", "सिद्ध" to "Siddha", "साध्य" to "Sadhya", "शुभ" to "Shubha",
        "शुक्ल" to "Shukla", "ब्रह्म" to "Brahma", "इन्द्र" to "Indra", "वैधृति" to "Vaidhriti",
    ).map { (h, e) -> Localized(h, h, e) }

    val KARANA = listOf(
        "किंस्तुघ्न" to "Kimstughna", "बव" to "Bava", "बालव" to "Balava", "कौलव" to "Kaulava", "तैतिल" to "Taitila", "गर" to "Gara",
        "वणिज" to "Vanija", "विष्टि (भद्रा)" to "Vishti (Bhadra)", "शकुनि" to "Shakuni", "चतुष्पद" to "Chatushpada", "नाग" to "Naga",
    ).map { (h, e) -> Localized(h, h, e) }
}

/** Yamaganda: one of the day's eight parts, by weekday (Sunday first). */
private val YAMA = intArrayOf(5, 4, 3, 2, 1, 7, 6)

internal val PDay.yamaganda: IntRange
    get() {
        val part = (sunset - sunrise) / 8f
        val i = YAMA[date.sundayIndex()] - 1
        return (sunrise + part * i).toInt()..(sunrise + part * (i + 1)).toInt()
    }

/** Brahma muhurat: the two muhurtas (96 to 48 minutes) before sunrise. */
internal val PDay.brahma: IntRange get() = (sunrise - 96)..(sunrise - 48)
