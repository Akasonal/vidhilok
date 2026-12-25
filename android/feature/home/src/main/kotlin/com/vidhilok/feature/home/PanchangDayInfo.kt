package com.vidhilok.feature.home

import java.time.LocalDate

/**
 * Kharmas: the solar months of Dhanu (mid-December to mid-January) and Meen (mid-March to mid-April).
 * Each starts on its Sankranti day (solar day 1 in the panchang) and lasts till the day before the next Sankranti.
 */
internal fun Panchang.kharmas(): List<ClosedRange<LocalDate>> {
    val sank = days.values.filter { it.solarDay == 1 }.map { it.date }.sorted()
    return sank.zipWithNext().filter { (a, _) -> a.monthValue == 12 || a.monthValue == 3 }.map { (a, b) -> a..b.minusDays(1) }
}

internal fun List<ClosedRange<LocalDate>>.on(d: LocalDate) = firstOrNull { d in it }

/** "सुबह 10:25 तक"; [abs] counts from the day's midnight, tomorrow's times are marked. */
internal fun tillText(abs: Int, lang: String): String {
    val next = abs >= 1440
    val t = clockText(if (next) abs - 1440 else abs, lang)
    return when (lang) {
        "en" -> if (next) "till $t tmrw" else "till $t"
        "mai" -> if (next) "काल्हि $t धरि" else "$t धरि"
        else -> if (next) "कल $t तक" else "$t तक"
    }
}
